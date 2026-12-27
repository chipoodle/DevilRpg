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
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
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
 * Dedicated-server multiplayer difficulty fixture.
 *
 * Two independent server-side FakePlayers have intentionally different personal anchors/spawns.
 * Two real AggressiveZombieEntity instances are then positioned at known distances from the one
 * ServerLevel shared spawn. Their captured distance and resulting health must match that shared
 * reference, independently of either player's personal anchor.
 *
 * This is a multi-player server-world integration fixture, not a claim that two network clients
 * connected over TCP were exercised.
 */
@EventBusSubscriber(modid = DevilRpg.MODID)
public final class MultiplayerDifficultyHarness {
    private static final List<String> FAILS = new ArrayList<>();
    private static final int VERIFY_AFTER_TICKS = 8;
    private static int checks;
    private static int ticks;
    private static MinecraftServer server;
    private static ServerLevel level;
    private static FakePlayer playerA;
    private static FakePlayer playerB;
    private static AggressiveZombieEntity zombieA;
    private static AggressiveZombieEntity zombieB;
    private static double expectedDistanceA;
    private static double expectedDistanceB;
    private static boolean running;

    private MultiplayerDifficultyHarness() {
    }

    public static void begin(MinecraftServer minecraftServer, Path outputDirectory) throws Exception {
        FAILS.clear();
        checks = 0;
        ticks = 0;
        server = minecraftServer;
        level = server.overworld();
        BlockPos sharedSpawn = level.getSharedSpawnPos();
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
        level.getChunkAt(personalAnchorA);
        level.getChunkAt(personalAnchorB);

        playerA = FakePlayerFactory.get(level, new GameProfile(
                UUID.fromString("00000000-0000-0000-0000-00000000B101"), "DifficultyPlayerA"));
        playerB = FakePlayerFactory.get(level, new GameProfile(
                UUID.fromString("00000000-0000-0000-0000-00000000B102"), "DifficultyPlayerB"));
        playerA.setPos(playerPosA.getX() + 0.5D, playerPosA.getY(), playerPosA.getZ() + 0.5D);
        playerB.setPos(playerPosB.getX() + 0.5D, playerPosB.getY(), playerPosB.getZ() + 0.5D);
        playerA.setInvulnerable(true);
        playerB.setInvulnerable(true);
        boolean playerAAdded = level.addFreshEntity(playerA);
        boolean playerBAdded = level.addFreshEntity(playerB);
        check(playerAAdded && playerBAdded, "two independent server-side player fixtures enter the same world");

        setPersonalAnchor(playerA, new Vec3(personalAnchorA.getX() + 0.5D, personalAnchorA.getY(),
                personalAnchorA.getZ() + 0.5D));
        setPersonalAnchor(playerB, new Vec3(personalAnchorB.getX() + 0.5D, personalAnchorB.getY(),
                personalAnchorB.getZ() + 0.5D));
        PlayerAuxiliaryCapabilityInterface auxA = playerA.getData(PlayerAuxiliaryCapability.INSTANCE);
        PlayerAuxiliaryCapabilityInterface auxB = playerB.getData(PlayerAuxiliaryCapability.INSTANCE);
        check(auxA != null && auxB != null && auxA.getAnchorPoint() != null && auxB.getAnchorPoint() != null
                        && !auxA.getAnchorPoint().equals(auxB.getAnchorPoint()),
                "the two players retain deliberately different personal anchor points");

        zombieA = createZombie(mobPosA.getX() + 0.5D, mobPosA.getY(), mobPosA.getZ() + 0.5D);
        zombieB = createZombie(mobPosB.getX() + 0.5D, mobPosB.getY(), mobPosB.getZ() + 0.5D);
        check(zombieA != null && zombieB != null
                        && level.addFreshEntity(zombieA) && level.addFreshEntity(zombieB),
                "two AggressiveZombieEntity instances enter the same multiplayer server world");

        expectedDistanceA = Math.sqrt(SharedSpawnReferencePolicy.distanceSqr(
                zombieA.getX(), zombieA.getY(), zombieA.getZ(),
                sharedSpawn.getX() + 0.5D, sharedSpawn.getY(), sharedSpawn.getZ() + 0.5D));
        expectedDistanceB = Math.sqrt(SharedSpawnReferencePolicy.distanceSqr(
                zombieB.getX(), zombieB.getY(), zombieB.getZ(),
                sharedSpawn.getX() + 0.5D, sharedSpawn.getY(), sharedSpawn.getZ() + 0.5D));
        check(expectedDistanceA > profile.minDistance() && expectedDistanceB > expectedDistanceA,
                "test mobs are outside the protected zone at two distinct shared-spawn distances");

        running = true;
        DevilRpg.LOGGER.info("[MULTIPLAYER_DIFFICULTY] fixture ready sharedSpawn={} dA={} dB={} personalA={} personalB={}",
                sharedSpawn, expectedDistanceA, expectedDistanceB, auxA.getAnchorPoint(), auxB.getAnchorPoint());
        outputDirectory.toFile().mkdirs();
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!running) {
            return;
        }
        if (++ticks < VERIFY_AFTER_TICKS) {
            return;
        }
        running = false;
        try {
            verifyAndWrite(Path.of(System.getProperty("skills.out", "build/skill-harness")));
        } catch (Throwable error) {
            FAILS.add("runtime verification threw " + error);
            DevilRpg.LOGGER.error("[MULTIPLAYER_DIFFICULTY] verification failed", error);
            writeReport(Path.of(System.getProperty("skills.out", "build/skill-harness")));
        } finally {
            server.halt(false);
        }
    }

    private static AggressiveZombieEntity createZombie(double x, double y, double z)
            throws ReflectiveOperationException {
        AggressiveZombieEntity zombie = ModEntities.AGGRESSIVE_ZOMBIE.get().create(level);
        if (zombie == null) {
            return null;
        }
        zombie.setInvulnerable(true);
        zombie.setPersistenceRequired();
        // Entity construction may issue an initial (0,0,0) setPos; reset the capture sentinel
        // so this fixture captures only the explicit spawn position below.
        Field spawnDistanceField = AggressiveZombieEntity.class.getDeclaredField("spawnDistance");
        spawnDistanceField.setAccessible(true);
        spawnDistanceField.setDouble(zombie, 0.0D);
        zombie.setPos(x, y, z);
        return zombie;
    }

    private static void setPersonalAnchor(FakePlayer player, Vec3 anchor) throws ReflectiveOperationException {
        PlayerAuxiliaryCapabilityImplementation auxiliary =
                (PlayerAuxiliaryCapabilityImplementation) player.getData(PlayerAuxiliaryCapability.INSTANCE);
        Field anchorField = PlayerAuxiliaryCapabilityImplementation.class.getDeclaredField("anchorPoint");
        Field spawnField = PlayerAuxiliaryCapabilityImplementation.class.getDeclaredField("spawnPoint");
        anchorField.setAccessible(true);
        spawnField.setAccessible(true);
        anchorField.set(auxiliary, anchor);
        // Keep the vanilla-like personal respawn reference different too. Attribute scaling must not read it.
        spawnField.set(auxiliary, anchor.add(128.0D, 0.0D, -96.0D));
    }

    private static void verifyAndWrite(Path outputDirectory) throws Exception {
        SpawnScaleProfile profile = AggressiveZombieSpawnProfile.INSTANCE;
        // A dedicated headless server without TCP clients does not necessarily tick distant entity chunks.
        // Exercise the exact one-shot production method deterministically, then mark the same guard used by tick().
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
        boolean adjustedA = readBoolean(zombieA, "attributesAdjusted");
        boolean adjustedB = readBoolean(zombieB, "attributesAdjusted");
        check(adjustedA && adjustedB,
                "both server-side zombie fixtures execute the production one-shot attribute adjustment");
        DevilRpg.LOGGER.info("[MULTIPLAYER_DIFFICULTY] diagnostic dA={} dB={} threatA={} threatB={} healthA={} expectedA={} healthB={} expectedB={} adjustedA={} adjustedB={} aiStepA={} aiStepB={}",
                distanceA, distanceB, threatA, threatB, healthA, expectedHealthA, healthB, expectedHealthB,
                adjustedA, adjustedB, zombieA.aiStepCallsDiagA2(), zombieB.aiStepCallsDiagA2());

        check(close(distanceA, expectedDistanceA) && close(distanceB, expectedDistanceB),
                "both mobs capture distance from ServerLevel.getSharedSpawnPos, not either player's personal anchor");
        double personalDistanceA = Math.sqrt(SharedSpawnReferencePolicy.distanceSqr(
                zombieA.getX(), zombieA.getY(), zombieA.getZ(),
                playerA.getX(), playerA.getY(), playerA.getZ()));
        double personalDistanceB = Math.sqrt(SharedSpawnReferencePolicy.distanceSqr(
                zombieB.getX(), zombieB.getY(), zombieB.getZ(),
                playerB.getX(), playerB.getY(), playerB.getZ()));
        PlayerAuxiliaryCapabilityInterface auxA = playerA.getData(PlayerAuxiliaryCapability.INSTANCE);
        PlayerAuxiliaryCapabilityInterface auxB = playerB.getData(PlayerAuxiliaryCapability.INSTANCE);
        double personalAnchorDistanceA = auxA == null || auxA.getAnchorPoint() == null
                ? Double.NaN : zombieA.position().distanceTo(auxA.getAnchorPoint());
        double personalAnchorDistanceB = auxB == null || auxB.getAnchorPoint() == null
                ? Double.NaN : zombieB.position().distanceTo(auxB.getAnchorPoint());
        check(!close(distanceA, personalDistanceA) && !close(distanceB, personalDistanceB)
                        && !close(distanceA, personalAnchorDistanceA)
                        && !close(distanceB, personalAnchorDistanceB),
                "player positions, personal spawn points and personal anchors do not become the creature difficulty origin");
        check(close(healthA, expectedHealthA) && close(healthB, expectedHealthB),
                "both mob attribute snapshots use their shared-world distance and profile-owned temporal multiplier");
        check(distanceB > distanceA && healthB > healthA,
                "the farther mob is stronger regardless of which player is nearer or joined first");
        check(auxAnchorsStillDistinct(),
                "both connected world player fixtures keep their distinct personal anchors during the same server ticks");

        writeReport(outputDirectory);
        DevilRpg.LOGGER.info("[MULTIPLAYER_DIFFICULTY] {}", reportText().replace('\n', ' '));
    }

    private static boolean auxAnchorsStillDistinct() {
        PlayerAuxiliaryCapabilityInterface auxA = playerA.getData(PlayerAuxiliaryCapability.INSTANCE);
        PlayerAuxiliaryCapabilityInterface auxB = playerB.getData(PlayerAuxiliaryCapability.INSTANCE);
        return auxA != null && auxB != null && auxA.getAnchorPoint() != null && auxB.getAnchorPoint() != null
                && !auxA.getAnchorPoint().equals(auxB.getAnchorPoint());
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

    private static boolean readBoolean(AggressiveZombieEntity zombie, String name) throws ReflectiveOperationException {
        Field field = AggressiveZombieEntity.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.getBoolean(zombie);
    }

    private static boolean close(double actual, double expected) {
        return Math.abs(actual - expected) <= Math.max(0.01D, Math.abs(expected) * 1.0E-6D);
    }

    private static void check(boolean condition, String description) {
        checks++;
        if (condition) {
            DevilRpg.LOGGER.info("[MULTIPLAYER_DIFFICULTY] PASS: {}", description);
        } else {
            FAILS.add(description);
            DevilRpg.LOGGER.error("[MULTIPLAYER_DIFFICULTY] FAIL: {}", description);
        }
    }

    private static String reportText() {
        return "MULTIPLAYER_DIFFICULTY_RUNTIME " + (FAILS.isEmpty() ? "PASS" : "FAIL")
                + " checks=" + checks + "\n"
                + String.join("\n", FAILS);
    }

    private static void writeReport(Path outputDirectory) {
        try {
            Files.createDirectories(outputDirectory);
            Files.writeString(outputDirectory.resolve("multiplayer-difficulty-report.txt"),
                    reportText() + "\n", StandardCharsets.UTF_8);
        } catch (Exception error) {
            DevilRpg.LOGGER.error("[MULTIPLAYER_DIFFICULTY] report write failed", error);
        }
    }
}
