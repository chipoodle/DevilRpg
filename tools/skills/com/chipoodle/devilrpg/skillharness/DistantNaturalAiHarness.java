package com.chipoodle.devilrpg.skillharness;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.entity.AggressiveVexEntity;
import com.chipoodle.devilrpg.entity.AggressiveZombieEntity;
import com.chipoodle.devilrpg.init.ModEntities;
import com.chipoodle.devilrpg.spawnprofile.AggressiveVexSpawnProfile;
import com.chipoodle.devilrpg.spawnprofile.AggressiveZombieSpawnProfile;
import com.chipoodle.devilrpg.spawnprofile.SpawnScaleProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Verifies natural entity/AI ticking for the mod's aggressive mobs in distant player simulation areas.
 *
 * <p>Two independent TCP-connected players are teleported to separate regions more than 2,000 blocks
 * from shared world spawn. The test waits for player-owned entity-ticking chunks, then adds a zombie
 * and a Vex beside each player. It never invokes aiStep(), the production attribute-scaling method,
 * requests forced chunks, or adds chunk tickets. The server itself must tick the entities.</p>
 */
@EventBusSubscriber(modid = DevilRpg.MODID)
public final class DistantNaturalAiHarness {
    private static final int MAX_PLAYER_WAIT_TICKS = 24_000;
    private static final int MAX_CHUNK_WAIT_TICKS = 600;
    private static final int OBSERVATION_TICKS = 120;
    private static final int DISTANT_CHUNK_OFFSET = 192;
    private static final int VEX_INITIAL_COOLDOWN = 10_000;

    private enum Phase {
        WAITING_FOR_PLAYERS,
        WAITING_FOR_ENTITY_TICKING_CHUNKS,
        OBSERVING_NATURAL_AI,
        FINISHED
    }

    private static MinecraftServer server;
    private static ServerLevel level;
    private static Path outputDirectory;
    private static ServerPlayer playerA;
    private static ServerPlayer playerB;
    private static AggressiveZombieEntity zombieA;
    private static AggressiveZombieEntity zombieB;
    private static AggressiveVexEntity vexA;
    private static AggressiveVexEntity vexB;
    private static BlockPos zoneA;
    private static BlockPos zoneB;
    private static long startedGameTime;
    private static long zombieAStartAiSteps;
    private static long zombieBStartAiSteps;
    private static int vexAStartCooldown;
    private static int vexBStartCooldown;
    private static int phaseTicks;
    private static int checks;
    private static Phase phase = Phase.FINISHED;
    private static final List<String> FAILS = new ArrayList<>();
    private static final List<String> OBSERVATIONS = new ArrayList<>();

    private DistantNaturalAiHarness() {
    }

    public static void begin(MinecraftServer minecraftServer, Path output) {
        server = minecraftServer;
        level = server.overworld();
        outputDirectory = output;
        server.setDifficulty(Difficulty.NORMAL, true);
        level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
        playerA = null;
        playerB = null;
        zombieA = null;
        zombieB = null;
        vexA = null;
        vexB = null;
        checks = 0;
        phaseTicks = 0;
        FAILS.clear();
        OBSERVATIONS.clear();
        phase = Phase.WAITING_FOR_PLAYERS;
        DevilRpg.LOGGER.info("[DISTANT_NATURAL_AI] waiting for two real TCP-connected players");
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (phase == Phase.FINISHED || event.getServer() != server) {
            return;
        }
        phaseTicks++;
        try {
            switch (phase) {
                case WAITING_FOR_PLAYERS -> waitForPlayers();
                case WAITING_FOR_ENTITY_TICKING_CHUNKS -> waitForEntityTickingChunks();
                case OBSERVING_NATURAL_AI -> observeNaturalAi();
                case FINISHED -> {
                    // No-op.
                }
            }
        } catch (Throwable error) {
            FAILS.add("unhandled runtime exception: " + error);
            DevilRpg.LOGGER.error("[DISTANT_NATURAL_AI] harness failed", error);
            finish();
        }
    }

    private static void waitForPlayers() throws ReflectiveOperationException {
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        List<ServerPlayer> connected = new ArrayList<>();
        for (ServerPlayer player : players) {
            if (isNetworkConnectionOpen(player)) {
                connected.add(player);
            }
        }
        if (connected.size() < 2) {
            if (phaseTicks > MAX_PLAYER_WAIT_TICKS) {
                fail("only " + connected.size() + " TCP-connected ServerPlayer(s) joined within "
                        + MAX_PLAYER_WAIT_TICKS + " ticks");
                finish();
            }
            return;
        }

        playerA = connected.get(0);
        playerB = connected.get(1);
        check(playerA != playerB, "two distinct TCP-connected ServerPlayer instances are active");
        check(isNetworkConnectionOpen(playerA) && isNetworkConnectionOpen(playerB),
                "both player network connections are open before teleport");

        BlockPos sharedSpawn = level.getSharedSpawnPos();
        int spawnChunkX = Math.floorDiv(sharedSpawn.getX(), 16);
        int spawnChunkZ = Math.floorDiv(sharedSpawn.getZ(), 16);
        int zoneAX = (spawnChunkX + DISTANT_CHUNK_OFFSET) * 16 + 8;
        int zoneBX = (spawnChunkX - DISTANT_CHUNK_OFFSET) * 16 + 8;
        int zoneZ = spawnChunkZ * 16 + 8;
        // Generate the two destination terrain chunks before asking their heightmaps.
        // A heightmap query against an absent chunk returns minBuildHeight, which would place
        // a test player and every probe entity in the void and invalidate the natural-tick test.
        level.getChunk(Math.floorDiv(zoneAX, 16), Math.floorDiv(zoneZ, 16));
        level.getChunk(Math.floorDiv(zoneBX, 16), Math.floorDiv(zoneZ, 16));
        zoneA = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                new BlockPos(zoneAX, level.getMinBuildHeight(), zoneZ));
        zoneB = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                new BlockPos(zoneBX, level.getMinBuildHeight(), zoneZ));
        check(zoneA.getY() > level.getMinBuildHeight() + 16
                        && zoneB.getY() > level.getMinBuildHeight() + 16,
                "both distant terrain chunks are generated and expose a safe surface height");

        teleportPlayer(playerA, zoneA);
        teleportPlayer(playerB, zoneB);

        double distanceA = Math.sqrt(playerA.blockPosition().distToCenterSqr(sharedSpawn.getX(),
                sharedSpawn.getY(), sharedSpawn.getZ()));
        double distanceB = Math.sqrt(playerB.blockPosition().distToCenterSqr(sharedSpawn.getX(),
                sharedSpawn.getY(), sharedSpawn.getZ()));
        OBSERVATIONS.add("sharedSpawn=" + sharedSpawn + " playerA=" + playerA.blockPosition()
                + " playerB=" + playerB.blockPosition() + " playerSpawnDistances=" + distanceA + "/" + distanceB);
        check(distanceA > 2_000.0D && distanceB > 2_000.0D,
                "both real players are more than 2,000 blocks from shared world spawn");
        check(playerA.blockPosition().distToCenterSqr(playerB.blockPosition().getX(),
                        playerB.blockPosition().getY(), playerB.blockPosition().getZ()) > 4_000_000.0D,
                "the two players occupy separate distant regions");

        phaseTicks = 0;
        phase = Phase.WAITING_FOR_ENTITY_TICKING_CHUNKS;
        DevilRpg.LOGGER.info("[DISTANT_NATURAL_AI] teleported players to distant regions; waiting for natural player tickets");
    }

    private static void teleportPlayer(ServerPlayer player, BlockPos feet) {
        player.teleportTo(level, feet.getX() + 0.5D, feet.getY(), feet.getZ() + 0.5D,
                Set.of(), player.getYRot(), player.getXRot());
    }

    private static void waitForEntityTickingChunks() throws ReflectiveOperationException {
        boolean tickingA = level.isPositionEntityTicking(playerA.blockPosition());
        boolean tickingB = level.isPositionEntityTicking(playerB.blockPosition());
        if (!tickingA || !tickingB) {
            if (phaseTicks > MAX_CHUNK_WAIT_TICKS) {
                fail("player chunks did not become entity-ticking naturally within " + MAX_CHUNK_WAIT_TICKS
                        + " ticks (A=" + tickingA + ", B=" + tickingB + ")");
                finish();
            }
            return;
        }

        zombieA = createZombie(zoneA);
        zombieB = createZombie(zoneB);
        vexA = createVex(zoneA);
        vexB = createVex(zoneB);

        check(zombieA != null && zombieB != null && vexA != null && vexB != null,
                "both aggressive entity types are constructed in each distant player region");
        if (zombieA == null || zombieB == null || vexA == null || vexB == null) {
            finish();
            return;
        }

        boolean added = level.addFreshEntity(zombieA) && level.addFreshEntity(zombieB)
                && level.addFreshEntity(vexA) && level.addFreshEntity(vexB);
        check(added, "all four real production mobs are added without force-loading chunk tickets");
        if (!added) {
            finish();
            return;
        }

        // Production Vex spawn rules assign their player target; mirror that one-time spawn setup.
        vexA.setTarget(playerA);
        vexB.setTarget(playerB);
        vexA.setSnowballCooldown(VEX_INITIAL_COOLDOWN);
        vexB.setSnowballCooldown(VEX_INITIAL_COOLDOWN);

        // Capture counters after construction and before the observation window. No AI method is invoked here.
        zombieAStartAiSteps = zombieA.aiStepCallsDiagA2();
        zombieBStartAiSteps = zombieB.aiStepCallsDiagA2();
        vexAStartCooldown = vexA.getSnowballCooldown();
        vexBStartCooldown = vexB.getSnowballCooldown();
        startedGameTime = level.getGameTime();
        phaseTicks = 0;
        phase = Phase.OBSERVING_NATURAL_AI;

        OBSERVATIONS.add("mobA=" + zombieA.blockPosition() + "/" + vexA.blockPosition()
                + " mobB=" + zombieB.blockPosition() + "/" + vexB.blockPosition()
                + " initialAiSteps=" + zombieAStartAiSteps + "/" + zombieBStartAiSteps
                + " initialVexCooldowns=" + vexAStartCooldown + "/" + vexBStartCooldown
                + " playerChunksEntityTicking=" + tickingA + "/" + tickingB);
        DevilRpg.LOGGER.info("[DISTANT_NATURAL_AI] spawned four mobs near two real players; observing {} natural ticks",
                OBSERVATION_TICKS);
    }

    private static AggressiveZombieEntity createZombie(BlockPos feet)
            throws ReflectiveOperationException {
        AggressiveZombieEntity zombie = ModEntities.AGGRESSIVE_ZOMBIE.get().create(level);
        if (zombie == null) {
            return null;
        }
        resetSpawnDistance(zombie);
        zombie.setPos(feet.getX() + 3.5D, feet.getY(), feet.getZ() + 0.5D);
        zombie.setPersistenceRequired();
        zombie.setInvulnerable(true);
        return zombie;
    }

    private static AggressiveVexEntity createVex(BlockPos feet)
            throws ReflectiveOperationException {
        AggressiveVexEntity vex = ModEntities.AGGRESSIVE_VEX.get().create(level);
        if (vex == null) {
            return null;
        }
        resetSpawnDistance(vex);
        vex.setPos(feet.getX() + 0.5D, feet.getY() + 2.0D, feet.getZ() + 3.5D);
        vex.setPersistenceRequired();
        vex.setInvulnerable(true);
        return vex;
    }

    private static void resetSpawnDistance(Object mob) throws ReflectiveOperationException {
        Field field = mob.getClass().getDeclaredField("spawnDistance");
        field.setAccessible(true);
        field.setDouble(mob, 0.0D);
    }

    private static void observeNaturalAi() throws ReflectiveOperationException {
        keepPlayersAlive();
        if (phaseTicks < OBSERVATION_TICKS) {
            return;
        }

        long zombieADelta = zombieA.aiStepCallsDiagA2() - zombieAStartAiSteps;
        long zombieBDelta = zombieB.aiStepCallsDiagA2() - zombieBStartAiSteps;
        int vexADelta = vexAStartCooldown - vexA.getSnowballCooldown();
        int vexBDelta = vexBStartCooldown - vexB.getSnowballCooldown();
        boolean tickingZombieA = level.isPositionEntityTicking(zombieA.blockPosition());
        boolean tickingZombieB = level.isPositionEntityTicking(zombieB.blockPosition());
        boolean tickingVexA = level.isPositionEntityTicking(vexA.blockPosition());
        boolean tickingVexB = level.isPositionEntityTicking(vexB.blockPosition());

        check(phaseTicks >= OBSERVATION_TICKS, "server completed the full natural observation window");
        check(zombieADelta >= OBSERVATION_TICKS - 10L && zombieBDelta >= OBSERVATION_TICKS - 10L,
                "both AggressiveZombieEntity instances executed aiStep naturally for the observation window");
        check(vexADelta >= OBSERVATION_TICKS - 10 && vexBDelta >= OBSERVATION_TICKS - 10,
                "both AggressiveVexEntity cooldown counters advanced through natural aiStep execution");
        check(tickingZombieA && tickingZombieB && tickingVexA && tickingVexB,
                "all four mobs remained in entity-ticking chunks owned by nearby real players");
        check(zombieA.isAlive() && zombieB.isAlive() && vexA.isAlive() && vexB.isAlive(),
                "all four persistent mobs remained alive through the observation window");
        boolean zombieTargets = zombieA.getTarget() == playerA && zombieB.getTarget() == playerB;
        check(zombieTargets,
                "zombies acquired their nearby real players through the registered natural target goal");
        check(vexA.getTarget() == playerA && vexB.getTarget() == playerB,
                "Vex entities retained the player targets assigned by their production spawn setup");

        verifyNaturalAttributeScaling(zombieA, AggressiveZombieSpawnProfile.INSTANCE, "zombieA");
        verifyNaturalAttributeScaling(zombieB, AggressiveZombieSpawnProfile.INSTANCE, "zombieB");
        verifyNaturalAttributeScaling(vexA, AggressiveVexSpawnProfile.INSTANCE, "vexA");
        verifyNaturalAttributeScaling(vexB, AggressiveVexSpawnProfile.INSTANCE, "vexB");

        OBSERVATIONS.add("observedGameTime=" + startedGameTime + "->" + level.getGameTime()
                + " serverTicks=" + phaseTicks
                + " zombieAiStepDelta=" + zombieADelta + "/" + zombieBDelta
                + " vexCooldownDelta=" + vexADelta + "/" + vexBDelta
                + " mobChunksEntityTicking=" + tickingZombieA + "/" + tickingZombieB + "/"
                + tickingVexA + "/" + tickingVexB
                + " zombieTargets=" + nameOf(zombieA.getTarget()) + "/" + nameOf(zombieB.getTarget())
                + " vexTargets=" + nameOf(vexA.getTarget()) + "/" + nameOf(vexB.getTarget()));
        finish();
    }

    private static void verifyNaturalAttributeScaling(Object mob, SpawnScaleProfile profile, String label)
            throws ReflectiveOperationException {
        double distance = readDouble(mob, "spawnDistance");
        double threat = readDouble(mob, "spawnThreat");
        boolean adjusted = readBoolean(mob, "attributesAdjusted");
        double actualHealth = ((net.minecraft.world.entity.LivingEntity) mob)
                .getAttribute(Attributes.MAX_HEALTH).getBaseValue();
        double expectedHealth = profile.baseHealth() * profile.combinedScaleFactor(distance, threat);
        check(adjusted, label + " applied its production attribute snapshot during natural aiStep");
        check(distance > 2_000.0D && close(actualHealth, expectedHealth),
                label + " used its shared-spawn distance/profile values for natural attribute scaling"
                        + " (distance=" + distance + ", health=" + actualHealth + ", expected=" + expectedHealth + ")");
    }

    private static double readDouble(Object instance, String name) throws ReflectiveOperationException {
        Field field = instance.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.getDouble(instance);
    }

    private static boolean readBoolean(Object instance, String name) throws ReflectiveOperationException {
        Field field = instance.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.getBoolean(instance);
    }

    private static boolean isNetworkConnectionOpen(ServerPlayer player) throws ReflectiveOperationException {
        Class<?> listenerType = player.connection.getClass();
        Field listenerConnection = null;
        while (listenerType != null && listenerConnection == null) {
            try {
                listenerConnection = listenerType.getDeclaredField("connection");
            } catch (NoSuchFieldException ignored) {
                listenerType = listenerType.getSuperclass();
            }
        }
        if (listenerConnection == null) {
            return false;
        }
        listenerConnection.setAccessible(true);
        Object connection = listenerConnection.get(player.connection);
        Method isConnected = connection.getClass().getMethod("isConnected");
        return Boolean.TRUE.equals(isConnected.invoke(connection));
    }

    private static void keepPlayersAlive() {
        if (playerA != null && playerA.isAlive()) {
            playerA.setHealth(playerA.getMaxHealth());
            playerA.setAbsorptionAmount(1_000.0F);
        }
        if (playerB != null && playerB.isAlive()) {
            playerB.setHealth(playerB.getMaxHealth());
            playerB.setAbsorptionAmount(1_000.0F);
        }
    }

    private static String nameOf(Object entity) {
        if (entity instanceof ServerPlayer player) {
            return player.getGameProfile().getName();
        }
        return String.valueOf(entity);
    }

    private static boolean close(double actual, double expected) {
        return Math.abs(actual - expected) <= Math.max(0.01D, Math.abs(expected) * 1.0E-6D);
    }

    private static void check(boolean condition, String description) {
        checks++;
        if (condition) {
            DevilRpg.LOGGER.info("[DISTANT_NATURAL_AI] PASS: {}", description);
        } else {
            fail(description);
        }
    }

    private static void fail(String description) {
        FAILS.add(description);
        DevilRpg.LOGGER.error("[DISTANT_NATURAL_AI] FAIL: {}", description);
    }

    private static void finish() {
        if (phase == Phase.FINISHED) {
            return;
        }
        phase = Phase.FINISHED;
        StringBuilder report = new StringBuilder();
        report.append("DISTANT_NATURAL_AI_RUNTIME ")
                .append(FAILS.isEmpty() ? "PASS" : "FAIL")
                .append(" checks=").append(checks).append('\n');
        for (String observation : OBSERVATIONS) {
            report.append("OBSERVATION ").append(observation).append('\n');
        }
        for (String failure : FAILS) {
            report.append("FAIL ").append(failure).append('\n');
        }
        try {
            Files.createDirectories(outputDirectory);
            Files.writeString(outputDirectory.resolve("distant-natural-ai-report.txt"),
                    report.toString(), StandardCharsets.UTF_8);
        } catch (Exception error) {
            DevilRpg.LOGGER.error("[DISTANT_NATURAL_AI] report write failed", error);
            FAILS.add("report write failed: " + error);
        }
        DevilRpg.LOGGER.info("[DISTANT_NATURAL_AI] {}", report.toString().replace('\n', ' '));
        server.halt(false);
    }
}
