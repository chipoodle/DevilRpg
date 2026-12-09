package com.chipoodle.devilrpg.debug;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.entity.AggressiveZombieEntity;
import com.chipoodle.devilrpg.init.ModEntities;
import com.chipoodle.devilrpg.entity.nav.NavPlannerMetrics;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Disposable runtime probe for production AggressiveZombieEntity tactical pursuit.
 * Seventeen isolated lanes provide seventeen independent zombie/player pairs. Each
 * pair starts with LOS, then receives an unbreakable wall. This stresses the shared
 * 17-owner planning budget without allowing the mobs to block one another physically.
 *
 * FakePlayer targets are injected into the production target field because vanilla's
 * nearest-player selector does not naturally acquire FakePlayer instances in a
 * headless dedicated-server fixture. The production PursueTargetGoal and NavExecutor
 * still run normally after target injection.
 */
public final class TacticalPursuitRuntimeProbe {
    private static final int BASE_X = 30000;
    private static final int BASE_Z = 30000;
    private static final int FLOOR_Y = 200;
    private static final int ZOMBIE_COUNT = Math.max(1, Math.min(17,
            Integer.getInteger("devilrpg.tactical.probe.zombies", 17)));
    private static final int LANE_SPACING = 8;
    private static final int ACQUIRE_TIMEOUT_TICKS = 40;
    private static final int PURSUIT_TICKS = Math.max(40,
            Integer.getInteger("devilrpg.tactical.probe.ticks", 200));
    private static final int WALL_HALF_LENGTH = Math.max(6,
            Integer.getInteger("devilrpg.tactical.probe.wallHalfLength", 6));
    private static final double MIN_PROGRESS = 1.5D;

    private static MinecraftServer server;
    private static ServerLevel level;
    private static Path root;
    private static final List<FakePlayer> targets = new ArrayList<>();
    private static final List<Observation> zombies = new ArrayList<>();
    private static final List<Double> tickIntervalsMs = new ArrayList<>();
    private static boolean finished;
    private static int setupTicks;
    private static int occlusionTicks;
    private static int blockedAfterWall;
    private static int pursuitTicks;
    private static long lastTickNanos;
    private static String phase = "BOOT";

    private TacticalPursuitRuntimeProbe() {
    }

    static void onServerStarted(ServerStartedEvent event) {
        if (finished) return;
        server = event.getServer();
        level = server.overworld();
        try {
            root = Path.of(System.getProperty("devilrpg.tactical.probe.root",
                    "build/av/tactical-pursuit-runtime")).toAbsolutePath().normalize();
            Files.createDirectories(root);
            prepareWorld();
            spawnTargetsAndZombies();
            NavPlannerMetrics.reset();
            NavPlannerMetrics.setEnabled(true);
            phase = "ACQUIRE_VISIBLE_TARGET";
            record("BOOT", "zombies=" + zombies.size() + " fakePlayers=" + targets.size()
                    + " laneSpacing=" + LANE_SPACING);
            write("manifest.txt", "run=" + root.getFileName()
                    + "\nworld=disposable-superflat\nzombies=" + ZOMBIE_COUNT
                    + "\nfakePlayers=" + ZOMBIE_COUNT
                    + "\nlaneSpacing=" + LANE_SPACING
                    + "\nbase=" + BASE_X + "," + FLOOR_Y + "," + BASE_Z
                    + "\ntargetMode=manual-visible-target-injection (headless FakePlayer fixture)"
                    + "\nwallPerLane=BEDROCK x=" + BASE_X + " z=laneZ-3..laneZ+3 y=201..204\n");
        } catch (Throwable error) {
            finish("FAIL", "setup exception: " + error);
        }
    }

    static void onServerTick(ServerTickEvent.Pre event) {
        if (finished || level == null) return;
        long now = System.nanoTime();
        if ("PURSUIT".equals(phase) && lastTickNanos != 0L) {
            tickIntervalsMs.add((now - lastTickNanos) / 1_000_000.0D);
        }
        lastTickNanos = now;

        for (FakePlayer target : targets) {
            if (target.isAlive()) {
                target.setNoGravity(true);
                target.noPhysics = true;
                target.setDeltaMovement(Vec3.ZERO);
            }
        }

        if ("ACQUIRE_VISIBLE_TARGET".equals(phase)) {
            setupTicks++;
            int acquired = countTargeted();
            int visible = countVisible();
            int active = countPursuitActive();
            if (acquired == ZOMBIE_COUNT && visible == ZOMBIE_COUNT && active == ZOMBIE_COUNT) {
                placeOccludingWalls();
                phase = "VERIFY_OCCLUSION";
                occlusionTicks = 0;
                record("WALLS_INSERTED", "tick=" + setupTicks + " acquired=" + acquired
                        + " visible=" + visible + " active=" + active);
            } else if (setupTicks >= ACQUIRE_TIMEOUT_TICKS) {
                finish("FAIL", "visible target precondition timeout acquired=" + acquired
                        + " visible=" + visible + " pursueActive=" + active);
            }
            return;
        }

        if ("VERIFY_OCCLUSION".equals(phase)) {
            occlusionTicks++;
            int blocked = countWithoutLineOfSight();
            if (blocked == ZOMBIE_COUNT) {
                blockedAfterWall = blocked;
                for (Observation observation : zombies) observation.captureStart();
                phase = "PURSUIT";
                pursuitTicks = 0;
                lastTickNanos = System.nanoTime();
                record("LOS_BLOCKED", "blocked=" + blocked + " retained=" + countTargeted()
                        + " active=" + countPursuitActive());
                write("tick-trace.csv", "tick,retained,noLos,active,progressed,moved,maxIntervalMs\n");
            } else if (occlusionTicks > 3) {
                finish("FAIL", "walls did not block LOS for all lane pairs; blocked=" + blocked);
            }
            return;
        }

        if (!"PURSUIT".equals(phase)) return;

        pursuitTicks++;
        for (Observation observation : zombies) observation.sample();

        if (pursuitTicks % 10 == 0) {
            append("tick-trace.csv", pursuitTicks + "," + countTargeted() + ","
                    + countWithoutLineOfSight() + "," + countPursuitActive() + ","
                    + countProgressed() + "," + countMoved() + "," + fmt(maxTickIntervalMs()) + "\n");
            record("SAMPLE", "tick=" + pursuitTicks + " retained=" + countTargeted()
                    + " noLos=" + countWithoutLineOfSight() + " active=" + countPursuitActive()
                    + " progressed=" + countProgressed() + " moved=" + countMoved()
                    + " maxTickMs=" + fmt(maxTickIntervalMs()));
        }

        if (pursuitTicks >= PURSUIT_TICKS) evaluateAndFinish();
    }

    private static void prepareWorld() {
        var rules = server.getGameRules();
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, server);
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, server);
        rules.getRule(GameRules.RULE_RANDOMTICKING).set(0, server);
        rules.getRule(GameRules.RULE_MOBGRIEFING).set(false, server);
        rules.getRule(GameRules.RULE_DOFIRETICK).set(false, server);
        level.setDayTime(18000L);
        server.setDifficulty(Difficulty.NORMAL, true);

        int minChunkX = (BASE_X - 16) >> 4;
        int maxChunkX = (BASE_X + 16) >> 4;
        Set<Long> forcedChunks = new HashSet<>();
        for (int lane = 0; lane < ZOMBIE_COUNT; lane++) {
            int laneZ = BASE_Z + lane * LANE_SPACING;
            int minChunkZ = (laneZ - 4) >> 4;
            int maxChunkZ = (laneZ + 4) >> 4;
            for (int cx = minChunkX; cx <= maxChunkX; cx++) {
                for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                    long key = ((long) cx << 32) | (cz & 0xffffffffL);
                    if (forcedChunks.add(key)) {
                        level.setChunkForced(cx, cz, true);
                        level.getChunkAt(new BlockPos(cx << 4, FLOOR_Y, cz << 4));
                    }
                }
            }
            for (int x = BASE_X - 16; x <= BASE_X + 16; x++) {
                for (int z = laneZ - 4; z <= laneZ + 4; z++) {
                    level.setBlock(new BlockPos(x, FLOOR_Y, z), Blocks.STONE.defaultBlockState(), 3);
                }
            }
        }
    }

    private static void spawnTargetsAndZombies() {
        int[][] offsets = {
                {-8, -3}, {-8, -1}, {-8, 1}, {-8, 3},
                {-6, -3}, {-6, -1}, {-6, 1}, {-6, 3},
                {-4, -3}, {-4, -1}, {-4, 1}, {-4, 3},
                {-2, -3}, {-2, -1}, {-2, 1}, {-2, 3},
                {-10, 0}
        };

        for (int i = 0; i < ZOMBIE_COUNT; i++) {
            int laneZ = BASE_Z + i * LANE_SPACING;
            UUID profileId = UUID.nameUUIDFromBytes(
                    ("devilrpg-tactical-pursuit-" + i).getBytes(StandardCharsets.UTF_8));
            FakePlayer target = FakePlayerFactory.get(level, new GameProfile(profileId, "PursuitProbe" + i));
            target.setNoGravity(true);
            target.setInvulnerable(true);
            target.setSilent(true);
            target.noPhysics = true;
            target.moveTo(BASE_X + 8.5D, FLOOR_Y + 1.0D, laneZ + 0.5D, 180.0F, 0.0F);
            if (!level.players().contains(target)) level.addNewPlayer(target);
            if (!level.players().contains(target) || target.isRemoved()) {
                throw new IllegalStateException("FakePlayer target not registered for lane=" + i);
            }
            targets.add(target);

            int x = BASE_X + offsets[i][0];
            int z = laneZ + offsets[i][1];
            BlockPos spawn = new BlockPos(x, FLOOR_Y + 1, z);
            AggressiveZombieEntity mob = ModEntities.AGGRESSIVE_ZOMBIE.get()
                    .create(level, null, spawn, MobSpawnType.COMMAND, false, false);
            if (mob == null) throw new IllegalStateException("Could not create zombie lane=" + i);
            mob.moveTo(x + 0.5D, FLOOR_Y + 1.0D, z + 0.5D, 0.0F, 0.0F);
            if (!level.addFreshEntity(mob)) throw new IllegalStateException("Could not add zombie lane=" + i);
            mob.setHealth(mob.getMaxHealth());
            mob.setTarget(target);
            zombies.add(new Observation(mob, target));
        }

        if (zombies.size() != ZOMBIE_COUNT || targets.size() != ZOMBIE_COUNT) {
            throw new IllegalStateException("Expected exactly " + ZOMBIE_COUNT + " zombie/player pairs");
        }
    }

    private static void placeOccludingWalls() {
        for (int lane = 0; lane < ZOMBIE_COUNT; lane++) {
            int laneZ = BASE_Z + lane * LANE_SPACING;
            for (int z = laneZ - 2; z <= laneZ + 2; z++) {
                for (int y = FLOOR_Y + 1; y <= FLOOR_Y + 4; y++) {
                    level.setBlock(new BlockPos(BASE_X, y, z), Blocks.BEDROCK.defaultBlockState(), 3);
                }
            }
        }
    }

    private static void evaluateAndFinish() {
        int retained = countTargeted();
        int noLos = countWithoutLineOfSight();
        int visible = countVisible();
        int active = countPursuitActive();
        int progressed = countProgressed();
        int moved = countMoved();
        int alive = (int) zombies.stream().filter(o -> o.mob.isAlive() && !o.mob.isRemoved()).count();

        String metrics = NavPlannerMetrics.dumpCsv();
        write("metrics.csv", metrics);
        MetricsSummary metricSummary = summarizeMetrics(metrics);
        double maxTickMs = maxTickIntervalMs();
        double p95TickMs = percentile(tickIntervalsMs, 0.95D);

        boolean pass = blockedAfterWall == ZOMBIE_COUNT
                && retained == ZOMBIE_COUNT
                && active == ZOMBIE_COUNT
                && moved >= 15
                && progressed >= 15
                && alive == ZOMBIE_COUNT
                && metricSummary.globalOwners == ZOMBIE_COUNT
                && metricSummary.globalSearches >= ZOMBIE_COUNT
                && metricSummary.resumedGlobalSearches >= ZOMBIE_COUNT
                && metricSummary.failedGlobalSearches == 0
                && maxTickMs <= 500.0D
                && p95TickMs <= 250.0D;

        StringBuilder json = new StringBuilder();
        json.append("{\n")
                .append("\"schema\":\"devilrpg-tactical-pursuit/3\",\n")
                .append("\"targetMode\":\"manual-visible-target-injection\",\n")
                .append("\"verdict\":\"").append(pass ? "PASS" : "FAIL").append("\",\n")
                .append("\"run\":\"").append(escape(root.getFileName().toString())).append("\",\n")
                .append("\"zombies\":").append(ZOMBIE_COUNT).append(",\n")
                .append("\"fakePlayers\":").append(targets.size()).append(",\n")
                .append("\"pursuitTicks\":").append(pursuitTicks).append(",\n")
                .append("\"initialVisible\":").append(ZOMBIE_COUNT).append(",\n")
                .append("\"blockedAfterWall\":").append(blockedAfterWall).append(",\n")
                .append("\"noLosAtEnd\":").append(noLos).append(",\n")
                .append("\"losRegainedAtEnd\":").append(visible).append(",\n")
                .append("\"targetRetainedAtEnd\":").append(retained).append(",\n")
                .append("\"pursuitGoalActiveAtEnd\":").append(active).append(",\n")
                .append("\"physicalProgressAtLeast1Block\":").append(moved).append(",\n")
                .append("\"distanceProgressAtLeast1_5Blocks\":").append(progressed).append(",\n")
                .append("\"aliveAtEnd\":").append(alive).append(",\n")
                .append("\"globalSearchOwners\":").append(metricSummary.globalOwners).append(",\n")
                .append("\"globalSearches\":").append(metricSummary.globalSearches).append(",\n")
                .append("\"resumedGlobalSearches\":").append(metricSummary.resumedGlobalSearches).append(",\n")
                .append("\"failedGlobalSearches\":").append(metricSummary.failedGlobalSearches).append(",\n")
                .append("\"maxTickIntervalMs\":").append(fmt(maxTickMs)).append(",\n")
                .append("\"p95TickIntervalMs\":").append(fmt(p95TickMs)).append(",\n")
                .append("\"entities\":[");
        for (int i = 0; i < zombies.size(); i++) {
            Observation o = zombies.get(i);
            if (i > 0) json.append(',');
            json.append("{\"uuid\":\"").append(o.uuid)
                    .append("\",\"targetPos\":\"").append(escape(o.target.blockPosition().toShortString()))
                    .append("\",\"start\":\"").append(escape(o.startPos.toShortString()))
                    .append("\",\"end\":\"").append(escape(o.mob.blockPosition().toShortString()))
                    .append("\",\"startDistance\":").append(fmt(o.startDistance))
                    .append(",\"bestDistance\":").append(fmt(o.bestDistance))
                    .append(",\"progress\":").append(fmt(o.startDistance - o.bestDistance))
                    .append(",\"displacement\":").append(fmt(o.maxDisplacement))
                    .append(",\"retainedTicks\":").append(o.retainedTicks)
                    .append(",\"activeTicks\":").append(o.activeTicks)
                    .append(",\"noLosTicks\":").append(o.noLosTicks)
                    .append(",\"navState\":\"").append(escape(o.lastNavState)).append("\"}");
        }
        json.append("]\n}\n");
        write("summary.json", json.toString());
        write("fin.txt", (pass ? "TACTICAL_PASS" : "TACTICAL_FAIL")
                + " zombies=" + ZOMBIE_COUNT
                + " fakePlayers=" + targets.size()
                + " blockedAfterWall=" + blockedAfterWall
                + " noLosAtEnd=" + noLos
                + " losRegainedAtEnd=" + visible
                + " retained=" + retained
                + " active=" + active
                + " moved=" + moved
                + " progressed=" + progressed
                + " alive=" + alive
                + " globalOwners=" + metricSummary.globalOwners
                + " globalSearches=" + metricSummary.globalSearches
                + " resumedGlobalSearches=" + metricSummary.resumedGlobalSearches
                + " failedGlobalSearches=" + metricSummary.failedGlobalSearches
                + " maxTickMs=" + fmt(maxTickMs)
                + " p95TickMs=" + fmt(p95TickMs) + "\n");
        record("FINISH", "verdict=" + (pass ? "PASS" : "FAIL")
                + " blockedAfterWall=" + blockedAfterWall + " retained=" + retained
                + " noLosAtEnd=" + noLos + " losRegainedAtEnd=" + visible
                + " active=" + active + " moved=" + moved + " progressed=" + progressed
                + " alive=" + alive
                + " globalOwners=" + metricSummary.globalOwners
                + " globalSearches=" + metricSummary.globalSearches
                + " maxTickMs=" + fmt(maxTickMs));
        finishServer();
    }

    private static MetricsSummary summarizeMetrics(String csv) {
        var owners = new java.util.HashSet<String>();
        var globalOwners = new java.util.HashSet<String>();
        int globalSearches = 0;
        int resumed = 0;
        int failed = 0;
        for (String line : csv.split("\\R")) {
            if (line.startsWith("ENTIDAD,") && !line.startsWith("ENTIDAD,entidad,")) {
                String[] fields = line.split(",", -1);
                if (fields.length > 1) owners.add(fields[1]);
            } else if (line.startsWith("BUSQUEDA,")) {
                String[] fields = line.split(",", -1);
                if (fields.length > 3 && "GLOBAL".equals(fields[2])) {
                    globalSearches++;
                    globalOwners.add(fields[3]);
                    if (fields.length > 13 && "true".equals(fields[11])) resumed++;
                    if (fields.length > 13 && "true".equals(fields[13])) failed++;
                }
            }
        }
        return new MetricsSummary(owners.size(), globalOwners.size(), globalSearches, resumed, failed);
    }

    private static int countTargeted() {
        return (int) zombies.stream().filter(o -> o.mob.getTarget() == o.target).count();
    }

    private static int countVisible() {
        return (int) zombies.stream().filter(o -> o.mob.getTarget() == o.target
                && o.mob.getSensing().hasLineOfSight(o.target)).count();
    }

    private static int countWithoutLineOfSight() {
        return (int) zombies.stream().filter(o -> o.mob.getTarget() == o.target
                && !o.mob.getSensing().hasLineOfSight(o.target)).count();
    }

    private static int countPursuitActive() {
        return (int) zombies.stream().filter(o -> o.mob.pursueTargetActiveDiag()).count();
    }

    private static int countProgressed() {
        return (int) zombies.stream().filter(o -> o.startDistance > 0.0D
                && o.bestDistance <= o.startDistance - MIN_PROGRESS).count();
    }

    private static int countMoved() {
        return (int) zombies.stream().filter(o -> o.maxDisplacement >= 1.0D).count();
    }

    private static double maxTickIntervalMs() {
        return tickIntervalsMs.stream().mapToDouble(Double::doubleValue).max().orElse(0.0D);
    }

    private static double percentile(List<Double> values, double percentile) {
        if (values.isEmpty()) return 0.0D;
        List<Double> sorted = new ArrayList<>(values);
        sorted.sort(Comparator.naturalOrder());
        int index = Math.max(0, Math.min(sorted.size() - 1,
                (int) Math.ceil(percentile * sorted.size()) - 1));
        return sorted.get(index);
    }

    private static void record(String event, String detail) {
        append("events.log", event + " " + detail + "\n");
        DevilRpg.LOGGER.info("[TACTICAL_PROBE] {} {}", event, detail);
    }

    private static void write(String name, String value) {
        try {
            Files.writeString(root.resolve(name), value, StandardCharsets.UTF_8);
        } catch (Exception error) {
            DevilRpg.LOGGER.error("[TACTICAL_PROBE] Could not write {}: {}", name, error.toString());
        }
    }

    private static void append(String name, String value) {
        try {
            Files.writeString(root.resolve(name), value, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (Exception error) {
            DevilRpg.LOGGER.error("[TACTICAL_PROBE] Could not append {}: {}", name, error.toString());
        }
    }

    private static String fmt(double value) {
        return String.format(Locale.ROOT, "%.3f", value);
    }

    private static String escape(String value) {
        return value == null ? "" : value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static void finish(String verdict, String reason) {
        if (finished) return;
        finished = true;
        if (root != null) {
            write("fin.txt", "TACTICAL_" + verdict + " " + reason + "\n");
            record("FINISH", "verdict=" + verdict + " reason=" + reason);
        }
        finishServer();
    }

    private static void finishServer() {
        try {
            if (level != null) FakePlayerFactory.unloadLevel(level);
        } catch (Throwable ignored) {
        }
        if (server != null) server.halt(false);
    }

    private static final class Observation {
        final AggressiveZombieEntity mob;
        final FakePlayer target;
        final UUID uuid;
        BlockPos startPos;
        double startDistance;
        double currentDistance;
        double bestDistance;
        double maxDisplacement;
        int retainedTicks;
        int activeTicks;
        int noLosTicks;
        String lastNavState = "-";

        Observation(AggressiveZombieEntity mob, FakePlayer target) {
            this.mob = mob;
            this.target = target;
            this.uuid = mob.getUUID();
        }

        void captureStart() {
            startPos = mob.blockPosition().immutable();
            startDistance = Math.sqrt(mob.distanceToSqr(target));
            currentDistance = startDistance;
            bestDistance = startDistance;
        }

        void sample() {
            if (mob.getTarget() == target) retainedTicks++;
            boolean los = mob.getSensing().hasLineOfSight(target);
            if (!los) noLosTicks++;
            if (mob.pursueTargetActiveDiag()) activeTicks++;
            currentDistance = Math.sqrt(mob.distanceToSqr(target));
            bestDistance = Math.min(bestDistance, currentDistance);
            maxDisplacement = Math.max(maxDisplacement,
                    Math.sqrt(mob.blockPosition().distToCenterSqr(startPos.getX() + 0.5D,
                            startPos.getY() + 0.5D, startPos.getZ() + 0.5D)));
            lastNavState = mob.navExecutor().state().name();
        }
    }

    private record MetricsSummary(int entities, int globalOwners, int globalSearches,
                                  int resumedGlobalSearches, int failedGlobalSearches) {
    }
}
