package com.chipoodle.devilrpg.guard;

import com.chipoodle.devilrpg.DevilRpg;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Opt-in server-authoritative accuracy/range measurement for the production archer GuardCombatGoal.
 *
 * Run only in a disposable GameDir with:
 *   -Ddevilrpg.guardArcherAccuracyProbe=true
 *   -Ddevilrpg.guardArcherAccuracyProbe.root=<absolute-report-directory>
 *
 * The 12 trials are 3 independent replicates at 7, 12, 15.5 and 18 horizontal blocks.
 * Targets have a large health pool to avoid death truncating the hit sample; they retain the
 * normal Zombie hitbox and no AI. The probe never changes GuardCombatGoal or its balance constants.
 */
@EventBusSubscriber(modid = DevilRpg.MODID)
public final class GuardArcherAccuracyRuntimeProbe {
    private static final boolean ENABLED = Boolean.getBoolean("devilrpg.guardArcherAccuracyProbe");
    private static final int MAX_PLAYER_WAIT_TICKS = 1_200;
    private static final int OBSERVATION_TICKS = Integer.getInteger(
            "devilrpg.guardArcherAccuracyProbe.observationTicks", 700);
    private static final int SETTLE_TICKS = 60;
    private static final int SNAPSHOT_INTERVAL = 100;
    private static final int ARENA_Y = 80;
    private static final int PLAYER_PLATFORM_Y = 160;
    private static final int ROOM_MIN_X = -2;
    private static final int ROOM_MAX_X = 23;
    private static final int ROOM_MIN_Z = -4;
    private static final int ROOM_MAX_Z = 4;
    private static final int ROOM_HEIGHT = 6;
    private static final double[] TEST_DISTANCES = parseDistances(
            System.getProperty("devilrpg.guardArcherAccuracyProbe.distances", "7.0,12.0,15.5,18.0"));
    private static final int REPLICATES = 3;
    private static final float TARGET_MAX_HEALTH = Float.parseFloat(
            System.getProperty("devilrpg.guardArcherAccuracyProbe.targetHealth", "1000.0"));
    private static final Field COMBAT_ENEMY_FIELD = findCombatEnemyField();

    private enum Phase {
        DISABLED,
        WAITING_FOR_PLAYER,
        OBSERVING,
        SETTLING,
        FINISHED
    }

    private static final class Trial {
        private final int distanceIndex;
        private final int replicate;
        private final double plannedDistance;
        private final Villager guard;
        private final Zombie target;
        private final int initialArrows;

        private int arrowsSpawned;
        private int attributedHits;
        private float attributedDamage;
        private int otherDamageEvents;
        private boolean deathEvent;
        private int deathTick = -1;
        private boolean deathByArcherArrow;
        private String targetRemovalReason = "NONE";

        private Trial(int distanceIndex, int replicate, double plannedDistance,
                      Villager guard, Zombie target) {
            this.distanceIndex = distanceIndex;
            this.replicate = replicate;
            this.plannedDistance = plannedDistance;
            this.guard = guard;
            this.target = target;
            this.initialArrows = GuardLoadout.countArrows(guard);
        }

        private String id() {
            return "range" + plannedDistance + "_rep" + replicate;
        }
    }

    private static Phase phase = Phase.DISABLED;
    private static MinecraftServer server;
    private static ServerLevel level;
    private static ServerPlayer probePlayer;
    private static Path outputDirectory;
    private static int waitTicks;
    private static int observationTicks;
    private static int settleTicks;
    private static final List<Trial> trials = new ArrayList<>();
    private static final Map<UUID, Trial> trialsByGuard = new HashMap<>();
    private static final Map<UUID, Trial> trialsByTarget = new HashMap<>();

    private GuardArcherAccuracyRuntimeProbe() {
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        if (!ENABLED) {
            return;
        }
        server = event.getServer();
        level = server.overworld();
        outputDirectory = Path.of(System.getProperty("devilrpg.guardArcherAccuracyProbe.root",
                "build/guard-archer-accuracy-runtime-probe")).toAbsolutePath().normalize();
        phase = Phase.WAITING_FOR_PLAYER;
        waitTicks = 0;
        observationTicks = 0;
        settleTicks = 0;
        trials.clear();
        traceLines.clear();
        trialsByGuard.clear();
        trialsByTarget.clear();
        server.setDifficulty(Difficulty.NORMAL, true);
        level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
        level.setDayTime(6_000L);
        DevilRpg.LOGGER.info("[GUARD_ARCHER_ACCURACY_PROBE] waiting for a real connected ServerPlayer");
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!ENABLED || phase == Phase.DISABLED || phase == Phase.FINISHED
                || server == null || event.getServer() != server) {
            return;
        }
        try {
            if (phase == Phase.WAITING_FOR_PLAYER) {
                waitTicks++;
                ServerPlayer player = server.getPlayerList().getPlayers().stream().findFirst().orElse(null);
                if (player == null) {
                    if (waitTicks >= MAX_PLAYER_WAIT_TICKS) {
                        finish("BLOCKED", "no real ServerPlayer connected within " + MAX_PLAYER_WAIT_TICKS);
                    }
                    return;
                }
                prepareTrials(player);
                return;
            }

            if (phase == Phase.OBSERVING) {
                observationTicks++;
                if (observationTicks % SNAPSHOT_INTERVAL == 0) {
                    logSnapshot();
                }
                if (observationTicks >= OBSERVATION_TICKS) {
                    // Freeze archer AI, but allow already-fired projectiles to finish their flight.
                    trials.forEach(trial -> trial.guard.setNoAi(true));
                    phase = Phase.SETTLING;
                    settleTicks = 0;
                    trace("OBSERVATION_COMPLETE ticks=" + observationTicks + "; archers frozen; projectile settling begins");
                }
                return;
            }

            if (phase == Phase.SETTLING) {
                settleTicks++;
                if (settleTicks >= SETTLE_TICKS) {
                    finish("MEASURED", "observationTicks=" + observationTicks
                            + "; settleTicks=" + settleTicks
                            + "; trials=" + trials.size());
                }
            }
        } catch (Throwable error) {
            DevilRpg.LOGGER.error("[GUARD_ARCHER_ACCURACY_PROBE] unhandled runtime error", error);
            finish("ERROR", error.toString());
        }
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (!ENABLED || phase != Phase.OBSERVING || event.getLevel() != level
                || !(event.getEntity() instanceof Arrow arrow)) {
            return;
        }
        Entity owner = arrow.getOwner();
        Trial trial = owner == null ? null : trialsByGuard.get(owner.getUUID());
        if (trial != null) {
            trial.arrowsSpawned++;
            trace("ARROW_SPAWN trial=" + trial.id()
                    + " arrow=" + arrow.getUUID()
                    + " owner=" + owner.getUUID()
                    + " velocity=" + arrow.getDeltaMovement());
        }
    }

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent.Post event) {
        if (!ENABLED || phase == Phase.DISABLED || phase == Phase.FINISHED
                || event.getEntity().level() != level) {
            return;
        }
        Trial trial = trialsByTarget.get(event.getEntity().getUUID());
        if (trial == null) {
            return;
        }
        DamageSource source = event.getSource();
        Entity causing = source.getEntity();
        Entity direct = source.getDirectEntity();
        boolean ownerMatches = causing != null && causing.getUUID().equals(trial.guard.getUUID());
        boolean arrowOwnerMatches = direct instanceof Arrow arrow
                && arrow.getOwner() != null
                && arrow.getOwner().getUUID().equals(trial.guard.getUUID());

        if (ownerMatches && arrowOwnerMatches) {
            trial.attributedHits++;
            trial.attributedDamage += event.getNewDamage();
        } else {
            trial.otherDamageEvents++;
        }

        trace("TARGET_HURT trial=" + trial.id()
                + " amount=" + event.getNewDamage()
                + " causing=" + describe(causing)
                + " direct=" + describe(direct)
                + " arrowOwnerMatches=" + arrowOwnerMatches
                + " targetHealth=" + event.getEntity().getHealth()
                + " attributedHits=" + trial.attributedHits);
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!ENABLED || event.getEntity().level() != level) {
            return;
        }
        Trial trial = trialsByTarget.get(event.getEntity().getUUID());
        if (trial != null) {
            trial.deathEvent = true;
            if (trial.deathTick < 0) {
                trial.deathTick = observationTicks;
            }
            Entity causing = event.getSource().getEntity();
            Entity direct = event.getSource().getDirectEntity();
            trial.deathByArcherArrow = causing != null && causing.getUUID().equals(trial.guard.getUUID())
                    && direct instanceof Arrow arrow && arrow.getOwner() != null
                    && arrow.getOwner().getUUID().equals(trial.guard.getUUID());
            trace("TARGET_DEATH trial=" + trial.id() + " tick=" + trial.deathTick
                    + " byArcherArrow=" + trial.deathByArcherArrow
                    + " source=" + describe(causing)
                    + " direct=" + describe(direct));
        }
    }

    @SubscribeEvent
    public static void onEntityLeave(EntityLeaveLevelEvent event) {
        if (!ENABLED || event.getLevel() != level) {
            return;
        }
        Trial trial = trialsByTarget.get(event.getEntity().getUUID());
        if (trial != null) {
            trial.targetRemovalReason = String.valueOf(event.getEntity().getRemovalReason());
            trace("TARGET_LEAVE trial=" + trial.id()
                    + " reason=" + trial.targetRemovalReason
                    + " alive=" + event.getEntity().isAlive()
                    + " removed=" + event.getEntity().isRemoved());
        }
    }

    private static void prepareTrials(ServerPlayer player) {
        probePlayer = player;
        player.setGameMode(GameType.SURVIVAL);
        player.setInvulnerable(true);

        BlockPos origin = player.blockPosition();
        if (ARENA_Y <= level.getMinBuildHeight() + ROOM_HEIGHT + 2
                || PLAYER_PLATFORM_Y + 4 >= level.getMaxBuildHeight()) {
            finish("BLOCKED", "diagnostic heights outside dimension limits");
            return;
        }

        BlockPos platformCenter = new BlockPos(origin.getX(), PLAYER_PLATFORM_Y, origin.getZ());
        preparePlayerPlatform(platformCenter);
        player.teleportTo(level, platformCenter.getX() + 0.5D, platformCenter.getY(),
                platformCenter.getZ() + 0.5D, java.util.Set.of(), player.getYRot(), player.getXRot());

        int trialIndex = 0;
        for (int replicate = 0; replicate < REPLICATES; replicate++) {
            int rowOffset = (replicate - 1) * 28;
            for (int distanceIndex = 0; distanceIndex < TEST_DISTANCES.length; distanceIndex++) {
                double plannedDistance = TEST_DISTANCES[distanceIndex];
                int columnOffset = (distanceIndex - 1) * 40 - 20;
                BlockPos surface = new BlockPos(origin.getX() + columnOffset,
                        ARENA_Y, origin.getZ() + rowOffset);
                level.getChunkAt(surface);
                prepareRoom(surface);
                clearHostiles(surface);

                Zombie target = createTarget(surface, 2.5D + plannedDistance);
                Villager guard = createArcher(surface, 2.5D);
                if (target == null || guard == null) {
                    finish("ERROR", "entity creation failed for trial index " + trialIndex);
                    return;
                }

                Trial trial = new Trial(distanceIndex, replicate + 1, plannedDistance, guard, target);
                trials.add(trial);
                trialsByGuard.put(guard.getUUID(), trial);
                trialsByTarget.put(target.getUUID(), trial);
                trace("TRIAL_SETUP id=" + trial.id()
                        + " distanceIndex=" + distanceIndex
                        + " replicate=" + (replicate + 1)
                        + " plannedDistance=" + plannedDistance
                        + " actualDistance=" + horizontalDistance(guard, target)
                        + " guard=" + describe(guard)
                        + " target=" + describe(target)
                        + " targetMaxHealth=" + target.getMaxHealth()
                        + " targetHealth=" + target.getHealth()
                        + " initialArrows=" + trial.initialArrows);
                trialIndex++;
            }
        }

        phase = Phase.OBSERVING;
        observationTicks = 0;
        trace("SETUP_COMPLETE player=" + player.getGameProfile().getName()
                + " playerCreative=" + player.isCreative()
                + " difficulty=" + level.getDifficulty()
                + " doMobSpawning=" + level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)
                + " trials=" + trials.size());
        logSnapshot();
    }

    private static Villager createArcher(BlockPos surface, double offsetX) {
        Villager guard = EntityType.VILLAGER.create(level);
        if (guard == null) {
            return null;
        }
        guard.setPos(surface.getX() + offsetX, surface.getY(), surface.getZ() + 0.5D);
        guard.setPersistenceRequired();
        if (!level.addFreshEntity(guard)) {
            return null;
        }
        GuardService.recruit(guard, GuardIdentity.ARQUERO);
        return guard;
    }

    private static Zombie createTarget(BlockPos surface, double offsetX) {
        Zombie zombie = EntityType.ZOMBIE.create(level);
        if (zombie == null) {
            return null;
        }
        zombie.setPos(surface.getX() + offsetX, surface.getY(), surface.getZ() + 0.5D);
        zombie.setNoAi(true);
        zombie.setPersistenceRequired();
        zombie.setCanPickUpLoot(false);
        var maxHealth = zombie.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth == null) {
            return null;
        }
        maxHealth.setBaseValue(TARGET_MAX_HEALTH);
        zombie.setHealth(TARGET_MAX_HEALTH);
        if (!level.addFreshEntity(zombie)) {
            return null;
        }
        return zombie;
    }

    private static void preparePlayerPlatform(BlockPos center) {
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                level.setBlock(center.offset(dx, -1, dz),
                        Blocks.STONE_BRICKS.defaultBlockState(), 3);
                for (int dy = 0; dy <= 3; dy++) {
                    level.setBlock(center.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
    }

    private static void prepareRoom(BlockPos surface) {
        int floorY = surface.getY() - 1;
        for (int dx = ROOM_MIN_X; dx <= ROOM_MAX_X; dx++) {
            for (int dz = ROOM_MIN_Z; dz <= ROOM_MAX_Z; dz++) {
                level.setBlock(new BlockPos(surface.getX() + dx, floorY, surface.getZ() + dz),
                        Blocks.STONE_BRICKS.defaultBlockState(), 3);
                boolean wall = dx == ROOM_MIN_X || dx == ROOM_MAX_X
                        || dz == ROOM_MIN_Z || dz == ROOM_MAX_Z;
                for (int dy = 0; dy < ROOM_HEIGHT; dy++) {
                    BlockPos position = new BlockPos(surface.getX() + dx, surface.getY() + dy,
                            surface.getZ() + dz);
                    level.setBlock(position, wall ? Blocks.STONE_BRICKS.defaultBlockState()
                            : Blocks.AIR.defaultBlockState(), 3);
                }
                level.setBlock(surface.offset(dx, ROOM_HEIGHT, dz),
                        Blocks.STONE_BRICKS.defaultBlockState(), 3);
            }
        }
    }

    private static void clearHostiles(BlockPos surface) {
        AABB room = new AABB(surface.getX() + ROOM_MIN_X - 2, surface.getY() - 1,
                surface.getZ() + ROOM_MIN_Z - 2, surface.getX() + ROOM_MAX_X + 2,
                surface.getY() + ROOM_HEIGHT + 2, surface.getZ() + ROOM_MAX_Z + 2);
        level.getEntitiesOfClass(Monster.class, room).forEach(Entity::discard);
    }

    private static void logSnapshot() {
        for (Trial trial : trials) {
            trace("SNAP tick=" + observationTicks
                    + " trial=" + trial.id()
                    + " creative=" + probePlayer.isCreative()
                    + " guardAlive=" + trial.guard.isAlive()
                    + " guardPos=" + trial.guard.blockPosition()
                    + " goalEnemyMatches=" + (combatGoalEnemy(trial.guard) == trial.target)
                    + " distance=" + horizontalDistance(trial.guard, trial.target)
                    + " targetAlive=" + trial.target.isAlive()
                    + " targetHealth=" + trial.target.getHealth()
                    + " targetRemoved=" + trial.target.isRemoved()
                    + " arrowsSpawned=" + trial.arrowsSpawned
                    + " arrowsRemaining=" + GuardLoadout.countArrows(trial.guard)
                    + " hits=" + trial.attributedHits
                    + " damage=" + trial.attributedDamage);
        }
    }

    private static void finish(String verdict, String detail) {
        if (phase == Phase.FINISHED) {
            return;
        }
        phase = Phase.FINISHED;
        String report = buildReport(verdict, detail);
        try {
            Files.createDirectories(outputDirectory == null
                    ? Path.of("build/guard-archer-accuracy-runtime-probe") : outputDirectory);
            Path root = outputDirectory == null
                    ? Path.of("build/guard-archer-accuracy-runtime-probe") : outputDirectory;
            Files.writeString(root.resolve("guard-archer-accuracy-report.txt"),
                    report, StandardCharsets.UTF_8);
            Files.writeString(root.resolve("guard-archer-accuracy-event-trace.txt"),
                    String.join(System.lineSeparator(), traceLines) + System.lineSeparator(),
                    StandardCharsets.UTF_8);
        } catch (IOException error) {
            DevilRpg.LOGGER.error("[GUARD_ARCHER_ACCURACY_PROBE] failed writing report", error);
        }
        DevilRpg.LOGGER.info("[GUARD_ARCHER_ACCURACY_PROBE] RESULT {}",
                report.replace('\n', ' '));
        if (server != null) {
            server.halt(false);
        }
    }

    private static final List<String> traceLines = new ArrayList<>();

    private static String buildReport(String verdict, String detail) {
        StringBuilder report = new StringBuilder("GUARD_ARCHER_ACCURACY_RUNTIME ")
                .append(verdict).append('\n')
                .append("detail=").append(detail).append('\n')
                .append("observationTicks=").append(observationTicks).append('\n')
                .append("settleTicks=").append(settleTicks).append('\n')
                .append("playerCreative=").append(probePlayer != null && probePlayer.isCreative()).append('\n')
                .append("difficulty=").append(level == null ? "null" : level.getDifficulty()).append('\n')
                .append("doMobSpawning=").append(level != null
                        && level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)).append('\n')
                .append("trialCount=").append(trials.size()).append('\n');
        for (Trial trial : trials) {
            int arrowsConsumed = trial.initialArrows - GuardLoadout.countArrows(trial.guard);
            double accuracy = trial.arrowsSpawned == 0
                    ? 0.0D : (double) trial.attributedHits / (double) trial.arrowsSpawned;
            report.append("trial=")
                    .append(trial.id())
                    .append(",plannedDistance=").append(trial.plannedDistance)
                    .append(",initialDistance=").append(trial.plannedDistance)
                    .append(",finalDistance=").append(horizontalDistance(trial.guard, trial.target))
                    .append(",guardUuid=").append(uuid(trial.guard))
                    .append(",targetUuid=").append(uuid(trial.target))
                    .append(",shots=").append(trial.arrowsSpawned)
                    .append(",arrowsConsumed=").append(arrowsConsumed)
                    .append(",arrowsRemaining=").append(GuardLoadout.countArrows(trial.guard))
                    .append(",hits=").append(trial.attributedHits)
                    .append(",damage=").append(trial.attributedDamage)
                    .append(",accuracy=").append(accuracy)
                    .append(",otherDamageEvents=").append(trial.otherDamageEvents)
                    .append(",targetAlive=").append(trial.target.isAlive())
                    .append(",targetHealth=").append(trial.target.getHealth())
                    .append(",targetRemoved=").append(trial.target.isRemoved())
                    .append(",targetRemovalReason=").append(trial.targetRemovalReason)
                    .append(",deathEvent=").append(trial.deathEvent)
                    .append(",deathTick=").append(trial.deathTick)
                    .append(",deathByArcherArrow=").append(trial.deathByArcherArrow)
                    .append(",targetMaxHealth=").append(trial.target.getMaxHealth())
                    .append(",goalEnemyMatches=").append(combatGoalEnemy(trial.guard) == trial.target)
                    .append('\n');
        }
        return report.toString();
    }

    private static double[] parseDistances(String raw) {
        String[] parts = raw.split(",");
        double[] parsed = new double[parts.length];
        int count = 0;
        for (String part : parts) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                parsed[count++] = Double.parseDouble(trimmed);
            }
        }
        double[] result = new double[count];
        System.arraycopy(parsed, 0, result, 0, count);
        return result.length == 0 ? new double[] {7.0D, 12.0D, 15.5D, 18.0D} : result;
    }

    private static Entity combatGoalEnemy(Villager guard) {
        if (guard == null || COMBAT_ENEMY_FIELD == null) {
            return null;
        }
        for (var wrapped : guard.goalSelector.getAvailableGoals()) {
            if (wrapped.getGoal() instanceof GuardCombatGoal goal) {
                try {
                    return (Entity) COMBAT_ENEMY_FIELD.get(goal);
                } catch (IllegalAccessException error) {
                    return null;
                }
            }
        }
        return null;
    }

    private static Field findCombatEnemyField() {
        try {
            Field field = GuardCombatGoal.class.getDeclaredField("enemy");
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException error) {
            return null;
        }
    }

    private static double horizontalDistance(Villager guard, Zombie target) {
        double dx = target.getX() - guard.getX();
        double dz = target.getZ() - guard.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    private static String describe(Entity entity) {
        return entity == null ? "null" : entity.getType() + "#" + entity.getUUID();
    }

    private static String uuid(Entity entity) {
        return entity == null ? "null" : entity.getUUID().toString();
    }

    private static void trace(String line) {
        traceLines.add(line);
        DevilRpg.LOGGER.info("[GUARD_ARCHER_ACCURACY_PROBE] {}", line);
    }
}
