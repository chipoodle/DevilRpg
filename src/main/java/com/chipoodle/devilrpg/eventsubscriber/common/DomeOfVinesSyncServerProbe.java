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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;

/** Opt-in integrated-server probe for the real player -> client auxiliary payload path. */
@EventBusSubscriber(modid = DevilRpg.MODID)
public final class DomeOfVinesSyncServerProbe {
    private static final boolean ON = Boolean.getBoolean("devilrpg.domeSyncProbe");
    private static final int TIMEOUT_TICKS = 600;
    private static int ticks;
    private static boolean finished;

    private DomeOfVinesSyncServerProbe() {}

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!ON || finished) return;
        ticks++;
        ServerPlayer player = event.getServer().getPlayerList().getPlayers().stream().findFirst().orElse(null);
        if (player == null) {
            if (ticks >= TIMEOUT_TICKS) {
                finish("FAIL", "No connected ServerPlayer after " + TIMEOUT_TICKS + " server ticks");
            }
            return;
        }

        try {
            player.setGameMode(GameType.SURVIVAL);
            BlockPos center = player.blockPosition();
            prepareArea(player.serverLevel(), center);

            PlayerSkillCapabilityInterface skills = player.getData(PlayerSkillCapability.INSTANCE);
            PlayerManaCapabilityInterface mana = player.getData(PlayerManaCapability.INSTANCE);
            PlayerAuxiliaryCapabilityInterface auxiliary = player.getData(PlayerAuxiliaryCapability.INSTANCE);
            if (skills == null || mana == null || auxiliary == null) {
                finish("FAIL", "Required player capabilities were not attached");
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

            long expiresAt = auxiliary.getDomeOfVinesCooldownExpiresAt();
            int domeBlocks = countDomeBlocks(player.serverLevel(), center);
            int remainingSeeds = player.getInventory().countItem(ModItems.ARCANE_SEED.get());
            boolean dedicatedCooldown = player.getCooldowns().isOnCooldown(ModItems.DOME_OF_VINES_COOLDOWN.get());
            boolean plantFamilyCooldown = player.getCooldowns().isOnCooldown(ModItems.ITEM_VINE.get());

            boolean passed = expiresAt > measuredBeforeCast
                    && domeBlocks > 0
                    && dedicatedCooldown
                    && !plantFamilyCooldown
                    && !player.isCreative();
            if (!passed) {
                finish("FAIL", "Server cast failed: expiresAt=" + expiresAt
                        + " blocks=" + domeBlocks
                        + " dedicatedCooldown=" + dedicatedCooldown
                        + " plantFamilyCooldown=" + plantFamilyCooldown
                        + " creative=" + player.isCreative());
                return;
            }

            long expectedLifetime = SoulShieldVineShelterPolicy.cooldownDurationMillis(1, true);
            String result = "verdict=READY\n"
                    + "expectedExpiresAt=" + expiresAt + "\n"
                    + "expectedLifetimeMillis=" + expectedLifetime + "\n"
                    + "domeBlocks=" + domeBlocks + "\n"
                    + "remainingArcaneSeeds=" + remainingSeeds + "\n"
                    + "dedicatedCooldown=" + dedicatedCooldown + "\n"
                    + "plantFamilyCooldown=" + plantFamilyCooldown + "\n"
                    + "creative=false\n";
            write("server-result.txt", result);
            DevilRpg.LOGGER.info("[DOME_SYNC_PROBE] SERVER READY {}", result.replace('\n', ' '));
            finished = true;
        } catch (Throwable error) {
            DevilRpg.LOGGER.error("[DOME_SYNC_PROBE] Server probe failed", error);
            finish("FAIL", error.toString());
        }
    }

    private static void prepareArea(net.minecraft.server.level.ServerLevel level, BlockPos center) {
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

    private static int countDomeBlocks(net.minecraft.server.level.ServerLevel level, BlockPos center) {
        int count = 0;
        for (int x = -6; x <= 6; x++) {
            for (int y = -6; y <= 6; y++) {
                for (int z = -6; z <= 6; z++) {
                    if (level.getBlockState(center.offset(x, y, z))
                            .is(ModBlocks.SOUL_SHIELD_VINE_BLOCK.get())) {
                        count++;
                    }
                }
            }
        }
        return count;
    }

    private static void finish(String verdict, String detail) {
        finished = true;
        write("server-result.txt", "verdict=" + verdict + "\ndetail=" + detail + "\n");
        DevilRpg.LOGGER.info("[DOME_SYNC_PROBE] SERVER {} {}", verdict, detail);
    }

    private static void write(String name, String value) {
        try {
            Path root = Path.of(System.getProperty("devilrpg.domeSyncProbe.root",
                    "build/visual-tests/dome-vines-sync-probe")).toAbsolutePath().normalize();
            Files.createDirectories(root);
            Files.writeString(root.resolve(name), value, StandardCharsets.UTF_8);
        } catch (Exception error) {
            DevilRpg.LOGGER.error("[DOME_SYNC_PROBE] Could not write {}", name, error);
        }
    }
}
