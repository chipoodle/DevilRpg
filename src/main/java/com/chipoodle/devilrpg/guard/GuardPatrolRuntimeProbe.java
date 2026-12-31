package com.chipoodle.devilrpg.guard;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.world.StarterSettlementSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Opt-in dedicated-server acceptance probe for the idle/patrol behaviour of the starter guards.
 *
 * <p>Enable only in a disposable GameDir with {@code -Ddevilrpg.guardPatrolProbe=true} and an
 * optional {@code -Ddevilrpg.guardPatrolProbe.root=<report-directory>}. The probe waits for the
 * guaranteed starter settlement, force-loads its five-by-five chunk area so the guards are
 * entity-ticking, removes nearby monsters and disables spawning, then records thirty seconds of
 * unforced movement. It never changes the production patrol constants.
 */
@EventBusSubscriber(modid = DevilRpg.MODID)
public final class GuardPatrolRuntimeProbe {
    private static final boolean ENABLED = Boolean.getBoolean("devilrpg.guardPatrolProbe");
    private static final int WARMUP_TICKS = 120;
    private static final int OBSERVATION_TICKS = 600;
    private static final int WAIT_STARTER_TICKS = 6_000;
    private static final int WAIT_GUARDS_TICKS = 2_400;

    private enum Phase {
        DISABLED,
        WAIT_STARTER,
        WARMUP,
        OBSERVE,
        DONE
    }

    private static final class Track {
        final Villager guard;
        final BlockPos home;
        final String role;
        final Set<Long> cells = new HashSet<>();
        double lastX;
        double lastY;
        double lastZ;
        double moved;
        double maxHomeDistance;
        int movingTicks;
        int idleTicks;
        int currentIdleTicks;
        int longestIdleTicks;
        int minY = Integer.MAX_VALUE;
        int maxY = Integer.MIN_VALUE;
        int samples;
        int missingTicks;
        int unsupportedTicks;
        int blockedTicks;
        int levelViolations;
        int homeMismatchTicks;
        int hostileTicks;

        Track(Villager guard, BlockPos home) {
            this.guard = guard;
            this.home = home;
            this.role = GuardIdentity.tipoDe(guard) == GuardIdentity.ARQUERO ? "archer" : "swordsman";
            this.lastX = guard.getX();
            this.lastY = guard.getY();
            this.lastZ = guard.getZ();
        }
    }

    private static Phase phase = Phase.DISABLED;
    private static MinecraftServer server;
    private static ServerLevel level;
    private static BlockPos starter;
    private static int stageTicks;
    private static int totalWaitTicks;
    private static final List<Track> tracks = new ArrayList<>();
    private static String failure;
    private static String summary = "";

    private GuardPatrolRuntimeProbe() {
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!ENABLED) {
            return;
        }
        try {
            MinecraftServer currentServer = event.getServer();
            if (server == null) {
                server = currentServer;
                level = server.overworld();
                phase = Phase.WAIT_STARTER;
            }
            if (server != currentServer || phase == Phase.DISABLED || phase == Phase.DONE) {
                return;
            }
            tickProbe();
        } catch (RuntimeException error) {
            fail("unexpected: " + error);
        }
    }

    private static void tickProbe() {
        if (phase == Phase.WAIT_STARTER) {
            totalWaitTicks++;
            StarterSettlementSavedData data = StarterSettlementSavedData.get(level);
            if (!data.hasStarter()) {
                if (totalWaitTicks >= WAIT_STARTER_TICKS) {
                    fail("starter settlement was not materialized within " + WAIT_STARTER_TICKS + " ticks");
                }
                return;
            }
            starter = data.getCenter();
            prepareArea();
            phase = Phase.WARMUP;
            stageTicks = 0;
            DevilRpg.LOGGER.info("[GUARD_PATROL_PROBE] starter={} forced chunks ready", starter);
            return;
        }
        if (phase == Phase.WARMUP) {
            stageTicks++;
            if (tracks.size() < 3) {
                discoverGuards();
            }
            boolean ready = tracks.size() == 3 && allGuardsHaveCombatGoal()
                    && stageTicks >= WARMUP_TICKS;
            if (ready) {
                phase = Phase.OBSERVE;
                stageTicks = 0;
                for (Track track : tracks) {
                    track.lastX = track.guard.getX();
                    track.lastY = track.guard.getY();
                    track.lastZ = track.guard.getZ();
                }
                DevilRpg.LOGGER.info("[GUARD_PATROL_PROBE] observing {} guards for {} ticks",
                        tracks.size(), OBSERVATION_TICKS);
            } else if (stageTicks >= WAIT_GUARDS_TICKS) {
                fail("expected 3 starter guards with runtime goals; found " + tracks.size()
                        + " (combatGoal=" + allGuardsHaveCombatGoal() + ")");
            }
            return;
        }
        if (phase == Phase.OBSERVE) {
            stageTicks++;
            sample();
            if (stageTicks >= OBSERVATION_TICKS) {
                finish();
            }
        }
    }

    private static void prepareArea() {
        level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
        level.setDayTime(6_000L);
        int centerChunkX = starter.getX() >> 4;
        int centerChunkZ = starter.getZ() >> 4;
        for (int cx = centerChunkX - 3; cx <= centerChunkX + 3; cx++) {
            for (int cz = centerChunkZ - 3; cz <= centerChunkZ + 3; cz++) {
                level.setChunkForced(cx, cz, true);
                level.getChunk(cx, cz);
            }
        }
        List<Monster> hostiles = level.getEntitiesOfClass(Monster.class,
                new AABB(starter).inflate(64.0D));
        int removed = 0;
        for (Monster monster : hostiles) {
            monster.discard();
            removed++;
        }
        DevilRpg.LOGGER.info("[GUARD_PATROL_PROBE] removed {} monsters near starter", removed);
    }

    private static void discoverGuards() {
        List<Villager> guards = level.getEntitiesOfClass(Villager.class,
                new AABB(starter).inflate(48.0D), GuardIdentity::esGuardia);
        for (Villager guard : guards) {
            if (tracks.size() >= 3) {
                break;
            }
            boolean known = tracks.stream().anyMatch(track -> track.guard == guard);
            if (known) {
                continue;
            }
            BlockPos home = GuardPatrolHome.homeOf(guard);
            if (home == null) {
                DevilRpg.LOGGER.warn("[GUARD_PATROL_PROBE] guard {} has no persisted home yet",
                        guard.blockPosition());
                continue;
            }
            tracks.add(new Track(guard, home));
        }
    }

    private static boolean allGuardsHaveCombatGoal() {
        if (tracks.size() != 3) {
            return false;
        }
        for (Track track : tracks) {
            boolean found = false;
            for (var wrapped : track.guard.goalSelector.getAvailableGoals()) {
                if (wrapped.getGoal() instanceof GuardCombatGoal) {
                    found = true;
                    break;
                }
            }
            if (!found) {
                return false;
            }
        }
        return true;
    }

    private static void sample() {
        for (Track track : tracks) {
            Villager guard = track.guard;
            if (guard == null || !guard.isAlive() || guard.isRemoved()) {
                track.missingTicks++;
                continue;
            }
            double dx = guard.getX() - track.lastX;
            double dz = guard.getZ() - track.lastZ;
            double moved = Math.hypot(dx, dz);
            if (moved > 0.01D) {
                track.moved += moved;
                track.movingTicks++;
                track.currentIdleTicks = 0;
            } else {
                track.idleTicks++;
                track.currentIdleTicks++;
                track.longestIdleTicks = Math.max(track.longestIdleTicks, track.currentIdleTicks);
            }
            track.lastX = guard.getX();
            track.lastY = guard.getY();
            track.lastZ = guard.getZ();

            BlockPos feet = guard.blockPosition();
            track.cells.add(feet.asLong());
            track.samples++;
            track.minY = Math.min(track.minY, feet.getY());
            track.maxY = Math.max(track.maxY, feet.getY());
            if (Math.abs(feet.getY() - track.home.getY()) > 1) {
                track.levelViolations++;
            }
            if (!track.home.equals(GuardPatrolHome.homeOf(guard))) {
                track.homeMismatchTicks++;
            }
            double homeDistance = Math.hypot(feet.getX() - track.home.getX(),
                    feet.getZ() - track.home.getZ());
            track.maxHomeDistance = Math.max(track.maxHomeDistance, homeDistance);

            BlockPos below = feet.below();
            BlockState support = level.getBlockState(below);
            boolean supported = support.blocksMotion() && support.getFluidState().isEmpty();
            if (!supported) {
                // A villager stepping down from a one-block obstacle (barrel, stair, crate) is
                // briefly in the air above the lower block. Accept support one block further down;
                // a guard truly floating two or more blocks is still reported.
                BlockState lower = level.getBlockState(feet.below(2));
                supported = lower.blocksMotion() && lower.getFluidState().isEmpty();
            }
            if (!supported) {
                track.unsupportedTicks++;
            }
            if (!passable(feet) || !passable(feet.above())) {
                track.blockedTicks++;
            }
            List<Monster> hostiles = level.getEntitiesOfClass(Monster.class,
                    new AABB(guard.blockPosition()).inflate(16.0D));
            if (!hostiles.isEmpty()) {
                track.hostileTicks++;
            }
        }
    }

    private static boolean passable(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getFluidState().isEmpty()
                && state.getCollisionShape(level, pos, CollisionContext.empty()).isEmpty();
    }

    private static void finish() {
        List<String> problems = new ArrayList<>();
        if (tracks.size() != 3) {
            problems.add("expected 3 guards, found " + tracks.size());
        }
        long swordsmen = tracks.stream().filter(track -> track.role.equals("swordsman")).count();
        long archers = tracks.stream().filter(track -> track.role.equals("archer")).count();
        if (swordsmen != 2 || archers != 1) {
            problems.add("expected two swordsmen and one archer, found "
                    + swordsmen + "/" + archers);
        }
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < tracks.size(); i++) {
            Track track = tracks.get(i);
            if (track.missingTicks > 0) {
                problems.add("guard " + i + " missing for " + track.missingTicks + " ticks");
            }
            if (track.moved < 0.75D || track.movingTicks == 0) {
                problems.add("guard " + i + " (" + track.role + ") did not walk during idle patrol");
            }
            if (track.longestIdleTicks < 10) {
                problems.add("guard " + i + " (" + track.role + ") showed no idle pause");
            }
            if (track.levelViolations > 0) {
                problems.add("guard " + i + " left its home level for " + track.levelViolations + " ticks");
            }
            if (track.homeMismatchTicks > 0) {
                problems.add("guard " + i + " home changed for " + track.homeMismatchTicks + " ticks");
            }
            if (track.unsupportedTicks > 0) {
                problems.add("guard " + i + " had no solid support for " + track.unsupportedTicks + " ticks");
            }
            if (track.blockedTicks > 0) {
                problems.add("guard " + i + " occupied a blocked cell for " + track.blockedTicks + " ticks");
            }
            if (track.maxHomeDistance > 16.5D) {
                problems.add("guard " + i + " strayed " + String.format(Locale.ROOT, "%.2f",
                        track.maxHomeDistance) + " blocks from home");
            }
            if (track.hostileTicks > 0) {
                problems.add("guard " + i + " had a hostile in awareness range for "
                        + track.hostileTicks + " ticks");
            }
            lines.add(String.format(Locale.ROOT,
                    "guard%d role=%s home=%s moved=%.2f blocks movingTicks=%d idleTicks=%d "
                            + "longestIdle=%d uniqueCells=%d y=%d..%d maxHome=%.2f "
                            + "unsupported=%d blocked=%d levelViolations=%d homeMismatch=%d "
                            + "hostileTicks=%d samples=%d",
                    i, track.role, track.home.toShortString(), track.moved, track.movingTicks,
                    track.idleTicks, track.longestIdleTicks, track.cells.size(), track.minY,
                    track.maxY, track.maxHomeDistance, track.unsupportedTicks, track.blockedTicks,
                    track.levelViolations, track.homeMismatchTicks, track.hostileTicks,
                    track.samples));
        }
        String verdict = problems.isEmpty() ? "PASS" : "FAIL";
        failure = problems.isEmpty() ? null : String.join("; ", problems);
        summary = String.join("\n", lines);
        writeReport(verdict, failure, summary);
        phase = Phase.DONE;
        DevilRpg.LOGGER.info("[GUARD_PATROL_PROBE] RESULT {} problems={} \n{}", verdict,
                failure == null ? "none" : failure, summary);
    }

    private static void fail(String detail) {
        if (phase == Phase.DONE) {
            return;
        }
        phase = Phase.DONE;
        failure = detail;
        summary = "";
        writeReport("BLOCKED", detail, "");
        DevilRpg.LOGGER.error("[GUARD_PATROL_PROBE] RESULT BLOCKED {}", detail);
    }

    private static void writeReport(String verdict, String detail, String body) {
        Path root = Path.of(System.getProperty("devilrpg.guardPatrolProbe.root",
                "build/guard-patrol-runtime-probe")).toAbsolutePath().normalize();
        String report = "GUARD_PATROL_RUNTIME " + verdict + "\n"
                + "starter=" + (starter == null ? "null" : starter.toShortString()) + "\n"
                + "detail=" + (detail == null ? "" : detail) + "\n"
                + "observationTicks=" + OBSERVATION_TICKS + "\n"
                + body + "\n";
        try {
            Files.createDirectories(root);
            Files.writeString(root.resolve("guard-patrol-probe-report.txt"), report,
                    StandardCharsets.UTF_8);
        } catch (IOException error) {
            DevilRpg.LOGGER.error("[GUARD_PATROL_PROBE] failed writing report", error);
        }
    }
}
