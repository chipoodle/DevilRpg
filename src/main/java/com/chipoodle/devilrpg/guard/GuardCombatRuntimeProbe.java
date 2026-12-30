package com.chipoodle.devilrpg.guard;

import com.chipoodle.devilrpg.DevilRpg;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Opt-in runtime acceptance probe for the production garrison combat goal.
 *
 * Enable only in a disposable GameDir with:
 *   -Ddevilrpg.guardCombatProbe=true
 *   -Ddevilrpg.guardCombatProbe.root=<absolute-report-directory>
 *
 * A connected integrated-server player is required to keep both arenas entity-ticking.
 * The probe creates two isolated, roofed arenas: swordsman at melee reach and archer inside
 * GuardArcherRangePolicy's HOLD band. Targets are stationary Zombies so observed damage is
 * attributable to the guard rather than target navigation, sunlight, despawn or unrelated mobs.
 * For the kill-attribution acceptance, the archer target is deliberately reduced to 5/20 HP; this
 * is a fixture condition, not a production balance value or full-health DPS acceptance.
 * This probe does not alter GuardCombatGoal or any production combat constants.
 */
@EventBusSubscriber(modid = DevilRpg.MODID)
public final class GuardCombatRuntimeProbe {
    private static final boolean ENABLED = Boolean.getBoolean("devilrpg.guardCombatProbe");
    private static final int MAX_PLAYER_WAIT_TICKS = 1_200;
    private static final int OBSERVATION_TICKS = 520;
    private static final int SNAPSHOT_INTERVAL = 20;
    private static final int ROOM_MIN_X = -2;
    private static final int ROOM_MAX_X = 18;
    private static final int ROOM_MIN_Z = -4;
    private static final int ROOM_MAX_Z = 4;
    private static final int ROOM_HEIGHT = 6;
    private static final Field COMBAT_ENEMY_FIELD = findCombatEnemyField();

    private enum Phase {
        DISABLED,
        WAITING_FOR_PLAYER,
        OBSERVING,
        FINISHED
    }

    private static Phase phase = Phase.DISABLED;
    private static MinecraftServer server;
    private static ServerLevel level;
    private static Path outputDirectory;
    private static ServerPlayer probePlayer;
    private static int waitTicks;
    private static int observationTicks;

    private static Villager swordsman;
    private static Zombie swordsmanTarget;
    private static Villager archer;
    private static Zombie archerTarget;

    private static int swordsmanTargetHurtEvents;
    private static int swordsmanGuardDamageEvents;
    private static float swordsmanGuardDamage;
    private static boolean swordsmanDeathEvent;
    private static boolean swordsmanDeathByGuard;

    private static int archerTargetHurtEvents;
    private static int archerGuardDamageEvents;
    private static int archerGuardArrowDamageEvents;
    private static float archerGuardArrowDamage;
    private static int archerProjectilesSpawned;
    private static int archerInitialArrows;
    private static boolean archerDeathEvent;
    private static boolean archerDeathByGuardArrow;

    private static int unrelatedTargetDamageEvents;
    private static final List<String> eventTrace = new ArrayList<>();

    private GuardCombatRuntimeProbe() {
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        if (!ENABLED) {
            return;
        }
        server = event.getServer();
        level = server.overworld();
        outputDirectory = Path.of(System.getProperty("devilrpg.guardCombatProbe.root",
                "build/guard-combat-runtime-probe")).toAbsolutePath().normalize();
        phase = Phase.WAITING_FOR_PLAYER;
        waitTicks = 0;
        observationTicks = 0;
        resetCounters();
        server.setDifficulty(Difficulty.NORMAL, true);
        level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
        level.setDayTime(6_000L);
        DevilRpg.LOGGER.info("[GUARD_COMBAT_PROBE] waiting for a real connected ServerPlayer");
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
                        finish("BLOCKED", "No real ServerPlayer connected within " + MAX_PLAYER_WAIT_TICKS
                                + " server ticks");
                    }
                    return;
                }
                prepareCombatScenario(player);
                return;
            }

            if (phase == Phase.OBSERVING) {
                observationTicks++;
                if (observationTicks % SNAPSHOT_INTERVAL == 0) {
                    logSnapshot();
                }
                if (observationTicks >= OBSERVATION_TICKS) {
                    finish(classifyResult(), "observationTicks=" + observationTicks);
                }
            }
        } catch (Throwable error) {
            DevilRpg.LOGGER.error("[GUARD_COMBAT_PROBE] unhandled runtime error", error);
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
        if (owner != null && archer != null && owner.getUUID().equals(archer.getUUID())) {
            archerProjectilesSpawned++;
            trace("ARROW_SPAWN uuid=" + arrow.getUUID()
                    + " owner=" + owner.getUUID()
                    + " pos=" + arrow.position()
                    + " velocity=" + arrow.getDeltaMovement());
        }
    }

    @SubscribeEvent
    public static void onEntityLeave(EntityLeaveLevelEvent event) {
        if (!ENABLED || phase != Phase.OBSERVING || event.getLevel() != level) {
            return;
        }
        Entity entity = event.getEntity();
        if (isEntity(entity, swordsman) || isEntity(entity, archer)
                || isEntity(entity, swordsmanTarget) || isEntity(entity, archerTarget)) {
            trace("ENTITY_LEAVE type=" + entity.getType()
                    + " uuid=" + entity.getUUID()
                    + " pos=" + entity.position()
                    + " alive=" + entity.isAlive()
                    + " removed=" + entity.isRemoved()
                    + " reason=" + entity.getRemovalReason());
        }
    }

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent.Post event) {
        if (!ENABLED || phase != Phase.OBSERVING || event.getEntity().level() != level) {
            return;
        }
        UUID victim = event.getEntity().getUUID();
        DamageSource source = event.getSource();
        Entity causing = source.getEntity();
        Entity direct = source.getDirectEntity();

        if (swordsmanTarget != null && victim.equals(swordsmanTarget.getUUID())) {
            swordsmanTargetHurtEvents++;
            if (isEntity(causing, swordsman)) {
                swordsmanGuardDamageEvents++;
                swordsmanGuardDamage += event.getNewDamage();
            }
            trace("SWORD_TARGET_HURT amount=" + event.getNewDamage()
                    + " causing=" + describe(causing)
                    + " direct=" + describe(direct)
                    + " health=" + event.getEntity().getHealth());
        }

        if (archerTarget != null && victim.equals(archerTarget.getUUID())) {
            archerTargetHurtEvents++;
            if (isEntity(causing, archer)) {
                archerGuardDamageEvents++;
                if (direct instanceof Arrow arrow && archer != null
                        && arrow.getOwner() != null
                        && arrow.getOwner().getUUID().equals(archer.getUUID())) {
                    archerGuardArrowDamageEvents++;
                    archerGuardArrowDamage += event.getNewDamage();
                }
            }
            trace("ARCHER_TARGET_HURT amount=" + event.getNewDamage()
                    + " causing=" + describe(causing)
                    + " direct=" + describe(direct)
                    + " directArrowOwner=" + (direct instanceof Arrow arrow ? describe(arrow.getOwner()) : "n/a")
                    + " health=" + event.getEntity().getHealth());
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!ENABLED || phase != Phase.OBSERVING || event.getEntity().level() != level) {
            return;
        }
        UUID victim = event.getEntity().getUUID();
        DamageSource source = event.getSource();
        Entity causing = source.getEntity();
        Entity direct = source.getDirectEntity();

        if (swordsmanTarget != null && victim.equals(swordsmanTarget.getUUID())) {
            swordsmanDeathEvent = true;
            swordsmanDeathByGuard = isEntity(causing, swordsman);
            trace("SWORD_TARGET_DEATH causing=" + describe(causing) + " direct=" + describe(direct));
        }

        if (archerTarget != null && victim.equals(archerTarget.getUUID())) {
            archerDeathEvent = true;
            archerDeathByGuardArrow = isEntity(causing, archer)
                    && direct instanceof Arrow arrow
                    && arrow.getOwner() != null
                    && archer != null
                    && arrow.getOwner().getUUID().equals(archer.getUUID());
            trace("ARCHER_TARGET_DEATH causing=" + describe(causing)
                    + " direct=" + describe(direct)
                    + " directArrowOwner=" + (direct instanceof Arrow arrow ? describe(arrow.getOwner()) : "n/a"));
        }
    }

    private static void prepareCombatScenario(ServerPlayer player) {
        probePlayer = player;
        player.setGameMode(GameType.SURVIVAL);
        player.setInvulnerable(true);

        BlockPos origin = player.blockPosition();
        int arenaY = 80;
        if (arenaY <= level.getMinBuildHeight() + ROOM_HEIGHT + 2
                || arenaY + ROOM_HEIGHT + 2 >= level.getMaxBuildHeight()) {
            finish("BLOCKED", "fixed diagnostic arena Y is outside the dimension build limits: y="
                    + arenaY + " min=" + level.getMinBuildHeight()
                    + " max=" + level.getMaxBuildHeight());
            return;
        }

        BlockPos center = new BlockPos(origin.getX(), arenaY, origin.getZ());
        BlockPos swordsmanSurface = center.offset(-24, 0, 0);
        BlockPos archerSurface = center.offset(24, 0, 0);
        level.getChunkAt(center);
        level.getChunkAt(swordsmanSurface);
        level.getChunkAt(archerSurface);
        prepareCenterPlatform(center);
        player.teleportTo(level, center.getX() + 0.5D, center.getY(), center.getZ() + 0.5D,
                java.util.Set.of(), player.getYRot(), player.getXRot());

        prepareRoom(swordsmanSurface);
        prepareRoom(archerSurface);
        clearHostiles(swordsmanSurface);
        clearHostiles(archerSurface);

        swordsmanTarget = createTarget(swordsmanSurface, 4.5D);
        archerTarget = createTarget(archerSurface, 14.5D);
        if (archerTarget != null) {
            // Reduced-health acceptance target: one production arrow hit must be enough to verify
            // owner attribution and the existing onGuardiaMata -> GuardProgression.addKill path.
            archerTarget.setHealth(5.0F);
        }
        swordsman = createGuard(swordsmanSurface, 2.5D, GuardIdentity.ESPADACHIN);
        archer = createGuard(archerSurface, 2.5D, GuardIdentity.ARQUERO);
        archerInitialArrows = archer == null ? 0 : GuardLoadout.countArrows(archer);

        if (swordsmanTarget == null || archerTarget == null || swordsman == null || archer == null) {
            finish("ERROR", "Minecraft entity factory returned null for a guard or target");
            return;
        }

        eventTrace.clear();
        phase = Phase.OBSERVING;
        observationTicks = 0;
        trace("SETUP player=" + player.getGameProfile().getName()
                + " playerPos=" + player.blockPosition()
                + " swordsman=" + describe(swordsman)
                + " swordsmanTarget=" + describe(swordsmanTarget)
                + " swordsmanDistance=" + horizontalDistance(swordsman, swordsmanTarget)
                + " archer=" + describe(archer)
                + " archerTarget=" + describe(archerTarget)
                + " archerDistance=" + horizontalDistance(archer, archerTarget)
                + " archerArrowsInitial=" + archerInitialArrows
                + " archerTargetHealthAtSetup=" + (archerTarget == null ? Float.NaN : archerTarget.getHealth())
                + " difficulty=" + level.getDifficulty()
                + " doMobSpawning=" + level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING));
        logSnapshot();
    }

    private static Villager createGuard(BlockPos surface, double offsetX, int role) {
        Villager guard = EntityType.VILLAGER.create(level);
        if (guard == null) {
            return null;
        }
        guard.setPos(surface.getX() + offsetX, surface.getY(), surface.getZ() + 0.5D);
        guard.setPersistenceRequired();
        if (!level.addFreshEntity(guard)) {
            return null;
        }
        GuardService.recruit(guard, role);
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
        if (!level.addFreshEntity(zombie)) {
            return null;
        }
        return zombie;
    }

    private static void prepareCenterPlatform(BlockPos center) {
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                level.setBlock(center.offset(dx, -1, dz),
                        Blocks.STONE_BRICKS.defaultBlockState(), 3);
                for (int dy = 0; dy <= 3; dy++) {
                    level.setBlock(center.offset(dx, dy, dz),
                            Blocks.AIR.defaultBlockState(), 3);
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
                level.setBlock(new BlockPos(surface.getX() + dx, surface.getY() + ROOM_HEIGHT,
                                surface.getZ() + dz),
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

    private static void resetCounters() {
        swordsmanTargetHurtEvents = 0;
        swordsmanGuardDamageEvents = 0;
        swordsmanGuardDamage = 0.0F;
        swordsmanDeathEvent = false;
        swordsmanDeathByGuard = false;
        archerTargetHurtEvents = 0;
        archerGuardDamageEvents = 0;
        archerGuardArrowDamageEvents = 0;
        archerGuardArrowDamage = 0.0F;
        archerProjectilesSpawned = 0;
        archerInitialArrows = 0;
        archerDeathEvent = false;
        archerDeathByGuardArrow = false;
        unrelatedTargetDamageEvents = 0;
        eventTrace.clear();
    }

    private static void logSnapshot() {
        trace("SNAP tick=" + observationTicks
                + " player={pos:" + (probePlayer == null ? null : probePlayer.blockPosition())
                + ",creative:" + (probePlayer != null && probePlayer.isCreative()) + "}"
                + " swordsman={pos:" + (swordsman == null ? null : swordsman.blockPosition())
                + ",alive:" + alive(swordsman) + ",health:" + health(swordsman)
                + ",goalRunning:" + combatGoalRunning(swordsman)
                + ",goalEnemy:" + describe(combatGoalEnemy(swordsman))
                + ",targetHealth:" + health(swordsmanTarget)
                + ",targetAlive:" + alive(swordsmanTarget)
                + ",targetRemoved:" + removed(swordsmanTarget)
                + ",targetDamageSource:" + describe(lastDamageSourceEntity(swordsmanTarget))
                + "} archer={pos:" + (archer == null ? null : archer.blockPosition())
                + ",alive:" + alive(archer) + ",health:" + health(archer)
                + ",goalRunning:" + combatGoalRunning(archer)
                + ",goalEnemy:" + describe(combatGoalEnemy(archer))
                + ",targetHealth:" + health(archerTarget)
                + ",targetAlive:" + alive(archerTarget)
                + ",targetRemoved:" + removed(archerTarget)
                + ",targetDamageSource:" + describe(lastDamageSourceEntity(archerTarget))
                + ",arrowsRemaining:" + (archer == null ? -1 : GuardLoadout.countArrows(archer))
                + ",projectilesSpawned:" + archerProjectilesSpawned + "}");
    }

    private static String classifyResult() {
        boolean swordsmanDamage = swordsmanGuardDamageEvents > 0 && swordsmanGuardDamage > 0.0F;
        boolean archerProjectile = archerProjectilesSpawned > 0;
        boolean archerDamage = archerGuardArrowDamageEvents > 0 && archerGuardArrowDamage > 0.0F;
        boolean deathsAttributed = swordsmanDeathByGuard && archerDeathByGuardArrow;
        boolean swordsmanProgressed = swordsman != null && GuardProgression.kills(swordsman) > 0;
        boolean archerProgressed = archer != null && GuardProgression.kills(archer) > 0;
        if (swordsmanDamage && archerProjectile && archerDamage && deathsAttributed
                && swordsmanProgressed && archerProgressed) {
            return "PASS";
        }
        if (swordsmanDamage || archerProjectile || archerDamage || swordsmanDeathEvent || archerDeathEvent) {
            return "PARTIAL";
        }
        return "FAIL";
    }

    private static void finish(String verdict, String detail) {
        if (phase == Phase.FINISHED) {
            return;
        }
        phase = Phase.FINISHED;
        String report = report(verdict, detail);
        try {
            Files.createDirectories(outputDirectory == null
                    ? Path.of("build/guard-combat-runtime-probe") : outputDirectory);
            Path root = outputDirectory == null
                    ? Path.of("build/guard-combat-runtime-probe") : outputDirectory;
            Files.writeString(root.resolve("guard-combat-report.txt"), report, StandardCharsets.UTF_8);
            Files.writeString(root.resolve("guard-combat-event-trace.txt"),
                    String.join(System.lineSeparator(), eventTrace) + System.lineSeparator(),
                    StandardCharsets.UTF_8);
        } catch (IOException error) {
            DevilRpg.LOGGER.error("[GUARD_COMBAT_PROBE] failed writing report", error);
        }
        DevilRpg.LOGGER.info("[GUARD_COMBAT_PROBE] RESULT {}", report.replace('\n', ' '));
        if (server != null) {
            server.halt(false);
        }
    }

    private static String report(String verdict, String detail) {
        StringBuilder report = new StringBuilder("GUARD_COMBAT_RUNTIME ")
                .append(verdict).append('\n')
                .append("detail=").append(detail).append('\n')
                .append("observationTicks=").append(observationTicks).append('\n')
                .append("swordsmanUuid=").append(uuid(swordsman)).append('\n')
                .append("swordsmanTargetUuid=").append(uuid(swordsmanTarget)).append('\n')
                .append("swordsmanTargetHurtEvents=").append(swordsmanTargetHurtEvents).append('\n')
                .append("swordsmanGuardDamageEvents=").append(swordsmanGuardDamageEvents).append('\n')
                .append("swordsmanGuardDamage=").append(swordsmanGuardDamage).append('\n')
                .append("swordsmanDeathEvent=").append(swordsmanDeathEvent).append('\n')
                .append("swordsmanDeathByGuard=").append(swordsmanDeathByGuard).append('\n')
                .append("swordsmanKills=").append(swordsman == null ? -1 : GuardProgression.kills(swordsman)).append('\n')
                .append("swordsmanTargetAlive=").append(alive(swordsmanTarget)).append('\n')
                .append("swordsmanTargetRemoved=").append(removed(swordsmanTarget)).append('\n')
                .append("archerUuid=").append(uuid(archer)).append('\n')
                .append("archerTargetUuid=").append(uuid(archerTarget)).append('\n')
                .append("archerInitialArrows=").append(archerInitialArrows).append('\n')
                .append("archerRemainingArrows=").append(archer == null ? -1 : GuardLoadout.countArrows(archer)).append('\n')
                .append("archerTargetHurtEvents=").append(archerTargetHurtEvents).append('\n')
                .append("archerGuardDamageEvents=").append(archerGuardDamageEvents).append('\n')
                .append("archerGuardArrowDamageEvents=").append(archerGuardArrowDamageEvents).append('\n')
                .append("archerGuardArrowDamage=").append(archerGuardArrowDamage).append('\n')
                .append("archerProjectilesSpawned=").append(archerProjectilesSpawned).append('\n')
                .append("archerDeathEvent=").append(archerDeathEvent).append('\n')
                .append("archerDeathByGuardArrow=").append(archerDeathByGuardArrow).append('\n')
                .append("archerTargetHealthAtSetup=5.0").append('\n')
                .append("archerKills=").append(archer == null ? -1 : GuardProgression.kills(archer)).append('\n')
                .append("archerTargetAlive=").append(alive(archerTarget)).append('\n')
                .append("archerTargetRemoved=").append(removed(archerTarget)).append('\n')
                .append("unrelatedTargetDamageEvents=").append(unrelatedTargetDamageEvents).append('\n')
                .append("swordsmanPosition=").append(position(swordsman)).append('\n')
                .append("swordsmanTargetPosition=").append(position(swordsmanTarget)).append('\n')
                .append("archerPosition=").append(position(archer)).append('\n')
                .append("archerTargetPosition=").append(position(archerTarget)).append('\n');
        return report.toString();
    }

    private static boolean combatGoalRunning(Villager guard) {
        if (guard == null) {
            return false;
        }
        return guard.goalSelector.getAvailableGoals().stream()
                .anyMatch(wrapped -> wrapped.getGoal() instanceof GuardCombatGoal && wrapped.isRunning());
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

    private static Entity lastDamageSourceEntity(Zombie zombie) {
        if (zombie == null) {
            return null;
        }
        DamageSource source = zombie.getLastDamageSource();
        return source == null ? null : source.getEntity();
    }

    private static boolean isEntity(Entity actual, Entity expected) {
        return actual != null && expected != null && actual.getUUID().equals(expected.getUUID());
    }

    private static String describe(Entity entity) {
        return entity == null ? "null"
                : entity.getType() + "#" + entity.getUUID();
    }

    private static String uuid(Entity entity) {
        return entity == null ? "null" : entity.getUUID().toString();
    }

    private static String position(Entity entity) {
        return entity == null ? "null" : entity.blockPosition().toString();
    }

    private static double horizontalDistance(Villager guard, Zombie target) {
        if (guard == null || target == null) {
            return Double.NaN;
        }
        double dx = target.getX() - guard.getX();
        double dz = target.getZ() - guard.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    private static boolean alive(Entity entity) {
        return entity != null && entity.isAlive();
    }

    private static boolean removed(Entity entity) {
        return entity != null && entity.isRemoved();
    }

    private static float health(net.minecraft.world.entity.LivingEntity entity) {
        return entity == null ? Float.NaN : entity.getHealth();
    }

    private static String describe(DamageSource source) {
        if (source == null) {
            return "null";
        }
        return "source=" + describe(source.getEntity()) + ",direct=" + describe(source.getDirectEntity());
    }

    private static void trace(String line) {
        eventTrace.add(line);
        DevilRpg.LOGGER.info("[GUARD_COMBAT_PROBE] {}", line);
    }
}
