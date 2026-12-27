package com.chipoodle.devilrpg.skillharness;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.capability.auxiliar.PlayerAuxiliaryCapability;
import com.chipoodle.devilrpg.capability.auxiliar.PlayerAuxiliaryCapabilityImplementation;
import com.chipoodle.devilrpg.capability.auxiliar.PlayerAuxiliaryCapabilityInterface;
import com.chipoodle.devilrpg.entity.AggressiveZombieEntity;
import com.chipoodle.devilrpg.init.ModEntities;
import com.chipoodle.devilrpg.spawnprofile.AggressiveZombieSpawnProfile;
import com.chipoodle.devilrpg.spawnprofile.SharedSpawnReferencePolicy;
import com.chipoodle.devilrpg.spawnprofile.SpawnScaleProfile;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.Vec3;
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
import java.util.UUID;

/**
 * Two-client TCP multiplayer difficulty acceptance probe.
 *
 * A dedicated server waits for two real logged-in ServerPlayer connections, not FakePlayers.
 * It then gives the players distinct positions and personal anchors, creates two real
 * AggressiveZombieEntity objects at distinct distances from the shared world spawn, and invokes
 * the production one-shot attribute snapshot to validate the shared reference while both clients
 * remain connected. This isolates reference semantics from natural AI/chunk ticking.
 */
@EventBusSubscriber(modid = DevilRpg.MODID)
public final class TcpMultiplayerDifficultyHarness {
    private static final int MAX_WAIT_TICKS = 24_000;

    private static final List<String> FAILS = new ArrayList<>();
    private static MinecraftServer server;
    private static ServerLevel level;
    private static ServerPlayer playerA;
    private static ServerPlayer playerB;
    private static AggressiveZombieEntity zombieA;
    private static AggressiveZombieEntity zombieB;
    private static Path outputDirectory;
    private static BlockPos sharedSpawn;
    private static double expectedDistanceA;
    private static double expectedDistanceB;
    private static int ticks;
    private static int checks;
    private static boolean running;

    private TcpMultiplayerDifficultyHarness() {
    }

    public static void begin(MinecraftServer minecraftServer, Path output) {
        server = minecraftServer;
        level = server.overworld();
        outputDirectory = output;
        sharedSpawn = level.getSharedSpawnPos();
        server.setDifficulty(Difficulty.PEACEFUL, true);
        level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
        ticks = 0;
        checks = 0;
        FAILS.clear();
        running = true;
        DevilRpg.LOGGER.info("[TCP_MULTIPLAYER_DIFFICULTY] waiting for two real TCP-connected players");
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!running || event.getServer() != server) {
            return;
        }
        try {
            List<ServerPlayer> players = server.getPlayerList().getPlayers();
            if (players.size() < 2) {
                if (++ticks > MAX_WAIT_TICKS) {
                    fail("only " + players.size() + " connected ServerPlayer(s) arrived within "
                            + MAX_WAIT_TICKS + " ticks");
                    finish();
                }
                return;
            }
            playerA = players.get(0);
            playerB = players.get(1);
            running = false;
            runAcceptance();
        } catch (Throwable error) {
            FAILS.add("unhandled runtime exception: " + error);
            DevilRpg.LOGGER.error("[TCP_MULTIPLAYER_DIFFICULTY] acceptance failed", error);
            finish();
        }
    }

    private static void runAcceptance() throws Exception {
        check(playerA != playerB, "two distinct ServerPlayer instances are logged in simultaneously");
        check(isNetworkConnectionOpen(playerA) && isNetworkConnectionOpen(playerB),
                "both ServerPlayers have an open Netty TCP connection");

        SpawnScaleProfile profile = AggressiveZombieSpawnProfile.INSTANCE;

        BlockPos playerPosA = sharedSpawn.offset(1_500, 0, 0);
        BlockPos playerPosB = sharedSpawn.offset(3_000, 0, 0);
        BlockPos mobPosA = sharedSpawn.offset(1_000, 0, 0);
        BlockPos mobPosB = sharedSpawn.offset(2_000, 0, 0);
        BlockPos personalAnchorA = sharedSpawn.offset(8_000, 0, 3_000);
        BlockPos personalAnchorB = sharedSpawn.offset(-7_000, 0, -4_000);

        level.getChunkAt(playerPosA);
        level.getChunkAt(playerPosB);
        level.getChunkAt(mobPosA);
        level.getChunkAt(mobPosB);

        // Distinct server positions/anchors make a nearest-player or personal-anchor calculation observable.
        playerA.setPos(playerPosA.getX() + 0.5D, playerPosA.getY(), playerPosA.getZ() + 0.5D);
        playerB.setPos(playerPosB.getX() + 0.5D, playerPosB.getY(), playerPosB.getZ() + 0.5D);
        setPersonalAnchor(playerA, new Vec3(personalAnchorA.getX() + 0.5D,
                personalAnchorA.getY(), personalAnchorA.getZ() + 0.5D));
        setPersonalAnchor(playerB, new Vec3(personalAnchorB.getX() + 0.5D,
                personalAnchorB.getY(), personalAnchorB.getZ() + 0.5D));

        PlayerAuxiliaryCapabilityInterface auxA = playerA.getData(PlayerAuxiliaryCapability.INSTANCE);
        PlayerAuxiliaryCapabilityInterface auxB = playerB.getData(PlayerAuxiliaryCapability.INSTANCE);
        check(auxA != null && auxB != null && auxA.getAnchorPoint() != null && auxB.getAnchorPoint() != null
                        && !auxA.getAnchorPoint().equals(auxB.getAnchorPoint()),
                "the two connected players retain different personal anchor points");
        check(!playerA.blockPosition().equals(playerB.blockPosition()),
                "the two connected players have deliberately different current positions");

        zombieA = createZombie(mobPosA.getX() + 0.5D, mobPosA.getY(), mobPosA.getZ() + 0.5D);
        zombieB = createZombie(mobPosB.getX() + 0.5D, mobPosB.getY(), mobPosB.getZ() + 0.5D);
        check(zombieA != null && zombieB != null
                        && level.addFreshEntity(zombieA) && level.addFreshEntity(zombieB),
                "two real AggressiveZombieEntity instances enter the same dedicated server world");

        expectedDistanceA = Math.sqrt(SharedSpawnReferencePolicy.distanceSqr(
                zombieA.getX(), zombieA.getY(), zombieA.getZ(),
                sharedSpawn.getX() + 0.5D, sharedSpawn.getY(), sharedSpawn.getZ() + 0.5D));
        expectedDistanceB = Math.sqrt(SharedSpawnReferencePolicy.distanceSqr(
                zombieB.getX(), zombieB.getY(), zombieB.getZ(),
                sharedSpawn.getX() + 0.5D, sharedSpawn.getY(), sharedSpawn.getZ() + 0.5D));

        applyProductionAttributeSnapshot(zombieA);
        applyProductionAttributeSnapshot(zombieB);

        double distanceA = readDouble(zombieA, "spawnDistance");
        double distanceB = readDouble(zombieB, "spawnDistance");
        double threatA = readDouble(zombieA, "spawnThreat");
        double threatB = readDouble(zombieB, "spawnThreat");
        double healthA = zombieA.getAttribute(Attributes.MAX_HEALTH).getBaseValue();
        double healthB = zombieB.getAttribute(Attributes.MAX_HEALTH).getBaseValue();
        double expectedHealthA = profile.baseHealth() * profile.combinedScaleFactor(distanceA, threatA);
        double expectedHealthB = profile.baseHealth() * profile.combinedScaleFactor(distanceB, threatB);

        check(close(distanceA, expectedDistanceA) && close(distanceB, expectedDistanceB),
                "both TCP-session mobs capture distance from ServerLevel.getSharedSpawnPos");
        check(close(healthA, expectedHealthA) && close(healthB, expectedHealthB),
                "both TCP-session mobs use the profile-owned combined distance/temporal factor");
        check(distanceB > distanceA && healthB > healthA,
                "the farther shared-spawn mob receives stronger attributes");
        check(!close(distanceA, zombieA.position().distanceTo(playerA.position()))
                        && !close(distanceB, zombieB.position().distanceTo(playerB.position()))
                        && !close(distanceA, zombieA.position().distanceTo(auxA.getAnchorPoint()))
                        && !close(distanceB, zombieB.position().distanceTo(auxB.getAnchorPoint())),
                "mob scaling is independent of either real player's position or personal anchor");
        check(isNetworkConnectionOpen(playerA) && isNetworkConnectionOpen(playerB),
                "both TCP clients remain connected through the full difficulty assertion");

        DevilRpg.LOGGER.info("[TCP_MULTIPLAYER_DIFFICULTY] players={}@{} and {}@{} sharedSpawn={} "
                        + "dA={} dB={} healthA={} expectedA={} healthB={} expectedB={} aiStepA={} aiStepB={}",
                playerA.getGameProfile().getName(), playerA.blockPosition(),
                playerB.getGameProfile().getName(), playerB.blockPosition(), sharedSpawn,
                distanceA, distanceB, healthA, expectedHealthA, healthB, expectedHealthB,
                zombieA.aiStepCallsDiagA2(), zombieB.aiStepCallsDiagA2());
        finish();
    }

    private static AggressiveZombieEntity createZombie(double x, double y, double z)
            throws ReflectiveOperationException {
        AggressiveZombieEntity zombie = ModEntities.AGGRESSIVE_ZOMBIE.get().create(level);
        if (zombie == null) {
            return null;
        }
        zombie.setInvulnerable(true);
        zombie.setPersistenceRequired();
        Field spawnDistance = AggressiveZombieEntity.class.getDeclaredField("spawnDistance");
        spawnDistance.setAccessible(true);
        spawnDistance.setDouble(zombie, 0.0D);
        zombie.setPos(x, y, z);
        return zombie;
    }

    private static void setPersonalAnchor(ServerPlayer player, Vec3 anchor) throws ReflectiveOperationException {
        PlayerAuxiliaryCapabilityImplementation auxiliary =
                (PlayerAuxiliaryCapabilityImplementation) player.getData(PlayerAuxiliaryCapability.INSTANCE);
        Field anchorField = PlayerAuxiliaryCapabilityImplementation.class.getDeclaredField("anchorPoint");
        Field spawnField = PlayerAuxiliaryCapabilityImplementation.class.getDeclaredField("spawnPoint");
        anchorField.setAccessible(true);
        spawnField.setAccessible(true);
        anchorField.set(auxiliary, anchor);
        spawnField.set(auxiliary, anchor.add(128.0D, 0.0D, -96.0D));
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

    private static void applyProductionAttributeSnapshot(AggressiveZombieEntity zombie)
            throws ReflectiveOperationException {
        Method adjust = AggressiveZombieEntity.class.getDeclaredMethod("adjustAttributesBasedOnSpawnDistance");
        adjust.setAccessible(true);
        adjust.invoke(zombie);
        Field adjusted = AggressiveZombieEntity.class.getDeclaredField("attributesAdjusted");
        adjusted.setAccessible(true);
        adjusted.setBoolean(zombie, true);
    }

    private static double readDouble(AggressiveZombieEntity zombie, String name) throws ReflectiveOperationException {
        Field field = AggressiveZombieEntity.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.getDouble(zombie);
    }

    private static boolean close(double actual, double expected) {
        return Math.abs(actual - expected) <= Math.max(0.01D, Math.abs(expected) * 1.0E-6D);
    }

    private static void check(boolean condition, String description) {
        checks++;
        if (condition) {
            DevilRpg.LOGGER.info("[TCP_MULTIPLAYER_DIFFICULTY] PASS: {}", description);
        } else {
            fail(description);
        }
    }

    private static void fail(String description) {
        FAILS.add(description);
        DevilRpg.LOGGER.error("[TCP_MULTIPLAYER_DIFFICULTY] FAIL: {}", description);
    }

    private static void finish() {
        running = false;
        String report = "TCP_MULTIPLAYER_DIFFICULTY_RUNTIME " + (FAILS.isEmpty() ? "PASS" : "FAIL")
                + " checks=" + checks + "\n"
                + String.join("\n", FAILS) + "\n";
        try {
            Files.createDirectories(outputDirectory);
            Files.writeString(outputDirectory.resolve("tcp-multiplayer-difficulty-report.txt"),
                    report, StandardCharsets.UTF_8);
        } catch (Exception error) {
            DevilRpg.LOGGER.error("[TCP_MULTIPLAYER_DIFFICULTY] report write failed", error);
            FAILS.add("report write failed: " + error);
        }
        DevilRpg.LOGGER.info("[TCP_MULTIPLAYER_DIFFICULTY] {}", report.replace('\n', ' '));
        server.halt(false);
    }
}
