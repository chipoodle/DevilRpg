package com.chipoodle.devilrpg.eventsubscriber.common;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.capability.auxiliar.PlayerAuxiliaryCapability;
import com.chipoodle.devilrpg.capability.auxiliar.PlayerAuxiliaryCapabilityInterface;
import com.chipoodle.devilrpg.capability.mana.PlayerManaCapability;
import com.chipoodle.devilrpg.capability.mana.PlayerManaCapabilityInterface;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapability;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapabilityInterface;
import com.chipoodle.devilrpg.init.ModBlocks;
import com.chipoodle.devilrpg.init.ModItems;
import com.chipoodle.devilrpg.skillsystem.skillinstance.SoulShieldVineShelterPolicy;
import com.chipoodle.devilrpg.util.PowerEnum;
import com.chipoodle.devilrpg.util.SkillEnum;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Set;

/**
 * Opt-in integrated-server acceptance probe for Dome of Vines cooldown sync after a real dimension change.
 * The client must acknowledge the initial expiry before this probe teleports the same ServerPlayer to Nether.
 */
@EventBusSubscriber(modid = DevilRpg.MODID)
public final class DomeOfVinesDimensionSyncServerProbe {
    private static final boolean ON = Boolean.getBoolean("devilrpg.domeDimensionSyncProbe");
    private static final int TIMEOUT_TICKS = 1_200;

    private static MinecraftServer server;
    private static ServerPlayer player;
    private static Path root;
    private static int ticks;
    private static boolean castReady;
    private static boolean teleportRequested;
    private static boolean dimensionEventObserved;
    private static boolean dimensionResultPublished;
    private static boolean finished;
    private static long expectedExpiresAt;
    private static String sourceDimension;
    private static final String TARGET_DIMENSION = Level.NETHER.location().toString();

    private DomeOfVinesDimensionSyncServerProbe() {
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        if (!ON) {
            return;
        }
        server = event.getServer();
        root = Path.of(System.getProperty("devilrpg.domeDimensionSyncProbe.root",
                "build/visual-tests/dome-vines-dimension-sync-probe")).toAbsolutePath().normalize();
        ticks = 0;
        castReady = false;
        teleportRequested = false;
        dimensionEventObserved = false;
        dimensionResultPublished = false;
        finished = false;
        expectedExpiresAt = 0L;
        player = null;
        DevilRpg.LOGGER.info("[DOME_DIMENSION_SYNC_PROBE] waiting for connected ServerPlayer");
        write("server-result.txt", "verdict=WAITING\n");
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!ON || finished || server == null || event.getServer() != server) {
            return;
        }
        try {
            ticks++;
            if (ticks >= TIMEOUT_TICKS) {
                finishFailure("timeout waiting for dimension-sync handshake; castReady=" + castReady
                        + ", teleportRequested=" + teleportRequested
                        + ", dimensionEventObserved=" + dimensionEventObserved);
                return;
            }

            if (player == null) {
                player = server.getPlayerList().getPlayers().stream().findFirst().orElse(null);
                if (player == null) {
                    return;
                }
                castDome();
                return;
            }

            if (castReady && !teleportRequested) {
                String initialAck = read("initial-client-result.txt");
                if (initialAck.contains("verdict=FAIL")) {
                    finishFailure("client rejected initial cooldown sync: " + initialAck.replace('\n', ' '));
                    return;
                }
                if (initialAck.contains("verdict=PASS")) {
                    teleportToNether();
                    return;
                }
            }

            if (teleportRequested && player.serverLevel().dimension().equals(Level.NETHER)) {
                if (!dimensionEventObserved) {
                    finishFailure("player reached Nether but PlayerChangedDimensionEvent was not observed");
                    return;
                }
                PlayerAuxiliaryCapabilityInterface auxiliary =
                        player.getData(PlayerAuxiliaryCapability.INSTANCE);
                long serverExpiresAt = auxiliary.getDomeOfVinesCooldownExpiresAt();
                boolean cooldownStillActive = player.getCooldowns()
                        .isOnCooldown(ModItems.DOME_OF_VINES_COOLDOWN.get());
                boolean timestampPreserved = serverExpiresAt == expectedExpiresAt
                        && serverExpiresAt > System.currentTimeMillis();
                if (!timestampPreserved || !cooldownStillActive) {
                    finishFailure("server cooldown changed during dimension transfer: expected=" + expectedExpiresAt
                            + " actual=" + serverExpiresAt + " cooldownActive=" + cooldownStillActive);
                    return;
                }

                if (!dimensionResultPublished) {
                    String result = "verdict=READY\n"
                            + "expectedExpiresAt=" + expectedExpiresAt + "\n"
                            + "sourceDimension=" + sourceDimension + "\n"
                            + "targetDimension=" + player.serverLevel().dimension().location() + "\n"
                            + "dimensionEventObserved=true\n"
                            + "serverTimestampPreserved=true\n"
                            + "serverCooldownActive=true\n";
                    write("dimension-result.txt", result);
                    dimensionResultPublished = true;
                    DevilRpg.LOGGER.info("[DOME_DIMENSION_SYNC_PROBE] SERVER DIMENSION READY {}",
                            result.replace('\n', ' '));
                }

                String clientResult = read("client-result.txt");
                if (clientResult.contains("verdict=FAIL")) {
                    finishFailure("client rejected post-dimension timestamp: " + clientResult.replace('\n', ' '));
                } else if (clientResult.contains("verdict=PASS")) {
                    finished = true;
                    DevilRpg.LOGGER.info("[DOME_DIMENSION_SYNC_PROBE] SERVER PASS {}", clientResult.replace('\n', ' '));
                    server.halt(false);
                }
            }
        } catch (Throwable error) {
            DevilRpg.LOGGER.error("[DOME_DIMENSION_SYNC_PROBE] unexpected server failure", error);
            finishFailure(error.toString());
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!ON || player == null || event.getEntity() != player || !teleportRequested) {
            return;
        }
        if (player.serverLevel().dimension().equals(Level.NETHER)) {
            dimensionEventObserved = true;
            PlayerAuxiliaryCapabilityInterface auxiliary =
                    player.getData(PlayerAuxiliaryCapability.INSTANCE);
            DevilRpg.LOGGER.info("[DOME_DIMENSION_SYNC_PROBE] observed PlayerChangedDimensionEvent "
                            + "expiry={} target={}",
                    auxiliary.getDomeOfVinesCooldownExpiresAt(),
                    player.serverLevel().dimension().location());
        }
    }

    private static void castDome() {
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        ServerLevel level = player.serverLevel();
        BlockPos center = player.blockPosition();
        prepareArea(level, center);

        PlayerSkillCapabilityInterface skills = player.getData(PlayerSkillCapability.INSTANCE);
        PlayerManaCapabilityInterface mana = player.getData(PlayerManaCapability.INSTANCE);
        PlayerAuxiliaryCapabilityInterface auxiliary = player.getData(PlayerAuxiliaryCapability.INSTANCE);
        if (skills == null || mana == null || auxiliary == null) {
            finishFailure("required player capabilities were not attached");
            return;
        }

        HashMap<SkillEnum, Integer> points = skills.getSkillsPoints();
        points.put(SkillEnum.SOULSHIELDVINE, 1);
        points.put(SkillEnum.SOULSHIELDVINE_RADIUS, 1);
        points.put(SkillEnum.SOULSHIELDVINE_SHELTER, 1);
        skills.setSkillsPoints(points, player);

        HashMap<PowerEnum, SkillEnum> powers = skills.getSkillsNameOfPowers();
        powers.put(PowerEnum.POWER1, SkillEnum.SOULSHIELDVINE);
        skills.setSkillsNameOfPowers(powers, player);

        player.getInventory().add(new ItemStack(ModItems.ARCANE_SEED.get(), 2));
        mana.setMana(1_000.0F, player);
        long measuredBeforeCast = System.currentTimeMillis();
        skills.triggerAction(player, PowerEnum.POWER1);

        expectedExpiresAt = auxiliary.getDomeOfVinesCooldownExpiresAt();
        int domeBlocks = countDomeBlocks(level, center);
        boolean dedicatedCooldown = player.getCooldowns().isOnCooldown(ModItems.DOME_OF_VINES_COOLDOWN.get());
        boolean plantFamilyCooldown = player.getCooldowns().isOnCooldown(ModItems.ITEM_VINE.get());
        boolean validCast = expectedExpiresAt > measuredBeforeCast && domeBlocks > 0
                && dedicatedCooldown && !plantFamilyCooldown && !player.isCreative();
        if (!validCast) {
            finishFailure("production Dome of Vines cast invalid: expiry=" + expectedExpiresAt
                    + ", blocks=" + domeBlocks
                    + ", dedicatedCooldown=" + dedicatedCooldown
                    + ", plantFamilyCooldown=" + plantFamilyCooldown
                    + ", creative=" + player.isCreative());
            return;
        }

        sourceDimension = level.dimension().location().toString();
        String result = "verdict=READY\n"
                + "expectedExpiresAt=" + expectedExpiresAt + "\n"
                + "expectedLifetimeMillis=" + SoulShieldVineShelterPolicy.cooldownDurationMillis(1, true) + "\n"
                + "sourceDimension=" + sourceDimension + "\n"
                + "targetDimension=" + TARGET_DIMENSION + "\n"
                + "domeBlocks=" + domeBlocks + "\n"
                + "dedicatedCooldown=true\n"
                + "plantFamilyCooldown=false\n"
                + "creative=false\n";
        write("server-result.txt", result);
        castReady = true;
        DevilRpg.LOGGER.info("[DOME_DIMENSION_SYNC_PROBE] SERVER CAST READY {}", result.replace('\n', ' '));
    }

    private static void teleportToNether() {
        ServerLevel target = server.getLevel(Level.NETHER);
        if (target == null) {
            finishFailure("integrated server did not expose minecraft:the_nether");
            return;
        }

        BlockPos platformCenter = new BlockPos(0, 70, 0);
        target.getChunkAt(platformCenter);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                target.setBlock(platformCenter.offset(dx, 0, dz), Blocks.OBSIDIAN.defaultBlockState(), 3);
                for (int dy = 1; dy <= 3; dy++) {
                    target.setBlock(platformCenter.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }

        teleportRequested = true;
        player.teleportTo(target, 0.5D, 71.0D, 0.5D, Set.<RelativeMovement>of(),
                player.getYRot(), player.getXRot());
        DevilRpg.LOGGER.info("[DOME_DIMENSION_SYNC_PROBE] requested real teleport to {}",
                TARGET_DIMENSION);
    }

    private static void prepareArea(ServerLevel level, BlockPos center) {
        level.getChunkAt(center);
        for (int x = -7; x <= 7; x++) {
            for (int z = -7; z <= 7; z++) {
                level.setBlock(center.offset(x, -1, z), Blocks.STONE.defaultBlockState(), 3);
                for (int y = 0; y <= 9; y++) {
                    level.setBlock(center.offset(x, y, z), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
    }

    private static int countDomeBlocks(ServerLevel level, BlockPos center) {
        int count = 0;
        for (int x = -6; x <= 6; x++) {
            for (int y = -6; y <= 6; y++) {
                for (int z = -6; z <= 6; z++) {
                    if (level.getBlockState(center.offset(x, y, z)).is(ModBlocks.SOUL_SHIELD_VINE_BLOCK.get())) {
                        count++;
                    }
                }
            }
        }
        return count;
    }

    private static String read(String name) {
        try {
            return Files.readString(root.resolve(name), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
            return "";
        }
    }

    private static void finishFailure(String detail) {
        finished = true;
        write("server-result.txt", "verdict=FAIL\ndetail=" + detail + "\n");
        DevilRpg.LOGGER.error("[DOME_DIMENSION_SYNC_PROBE] SERVER FAIL {}", detail);
        if (server != null) {
            server.halt(false);
        }
    }

    private static void write(String name, String value) {
        try {
            Files.createDirectories(root);
            Files.writeString(root.resolve(name), value, StandardCharsets.UTF_8);
        } catch (Exception error) {
            DevilRpg.LOGGER.error("[DOME_DIMENSION_SYNC_PROBE] Could not write {}", name, error);
        }
    }
}
