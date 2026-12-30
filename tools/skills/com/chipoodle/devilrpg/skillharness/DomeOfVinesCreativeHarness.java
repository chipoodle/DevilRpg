package com.chipoodle.devilrpg.skillharness;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.capability.auxiliar.PlayerAuxiliaryCapability;
import com.chipoodle.devilrpg.capability.auxiliar.PlayerAuxiliaryCapabilityImplementation;
import com.chipoodle.devilrpg.capability.auxiliar.PlayerAuxiliaryCapabilityInterface;
import com.chipoodle.devilrpg.capability.mana.PlayerManaCapability;
import com.chipoodle.devilrpg.capability.mana.PlayerManaCapabilityInterface;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapability;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapabilityInterface;
import com.chipoodle.devilrpg.init.ModItems;
import com.chipoodle.devilrpg.skillsystem.skillinstance.SoulShieldVineShelterPolicy;
import com.chipoodle.devilrpg.util.PowerEnum;
import com.chipoodle.devilrpg.util.SkillEnum;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;

/**
 * Runtime acceptance probe for the Dome of Vines creative-mode exception.
 *
 * Runs only through the opt-in SkillsServerHarness scenario in a disposable dedicated-server
 * GameDir. It uses a FakePlayer, the production skill executor and real world block placement.
 */
public final class DomeOfVinesCreativeHarness {
    private static final List<String> FAILURES = new ArrayList<>();
    private static int checks;

    private DomeOfVinesCreativeHarness() {
    }

    public static void run(MinecraftServer server, Path outputDirectory) throws Exception {
        FAILURES.clear();
        checks = 0;
        try {
            ServerLevel level = server.overworld();
            BlockPos firstCenter = new BlockPos(128, 100, 128);
            prepareArea(level, firstCenter);

            FakePlayer player = FakePlayerFactory.get(level,
                    new GameProfile(UUID.fromString("00000000-0000-0000-0000-00000000A61E"),
                            "DomeOfVinesCreativeHarness"));
            player.setPos(firstCenter.getX() + 0.5D, firstCenter.getY(), firstCenter.getZ() + 0.5D);
            player.setGameMode(GameType.CREATIVE);
            player.getAbilities().mayfly = true;
            player.onUpdateAbilities();
            level.addFreshEntity(player);

            check(player.isCreative(), "runtime probe player is in creative mode");

            PlayerSkillCapabilityInterface skills = player.getData(PlayerSkillCapability.INSTANCE);
            PlayerManaCapabilityInterface mana = player.getData(PlayerManaCapability.INSTANCE);
            PlayerAuxiliaryCapabilityInterface auxiliary = player.getData(PlayerAuxiliaryCapability.INSTANCE);
            check(skills != null, "real server skill capability is attached to the probe player");
            check(mana != null, "real server mana capability is attached to the probe player");
            check(auxiliary != null, "real server auxiliary capability is attached to the probe player");
            if (skills == null || mana == null || auxiliary == null) {
                writeReport(outputDirectory);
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

            player.getInventory().clearContent();
            mana.setMana(0.0F, player);
            long invocationStartedAt = System.currentTimeMillis();

            skills.triggerAction(player, PowerEnum.POWER1);

            long expiresAt = auxiliary.getDomeOfVinesCooldownExpiresAt();
            int firstDomeBlocks = countDomeBlocks(level, firstCenter);
            check(firstDomeBlocks > 0,
                    "first creative cast creates the real Dome of Vines blocks");
            check(expiresAt > invocationStartedAt,
                    "first creative cast persists a future Dome of Vines expiry timestamp");
            long expectedCooldownMillis = SoulShieldVineShelterPolicy.cooldownDurationMillis(1, true);
            long observedCooldownMillis = expiresAt - invocationStartedAt;
            check(observedCooldownMillis >= expectedCooldownMillis
                            && observedCooldownMillis <= expectedCooldownMillis + 1_000L,
                    "creative Dome of Vines expiry matches the full shelter lifetime "
                            + "(observedMillis=" + observedCooldownMillis
                            + ", expectedMillis=" + expectedCooldownMillis + ")");
            check(player.getCooldowns().isOnCooldown(ModItems.DOME_OF_VINES_COOLDOWN.get()),
                    "Dome of Vines activates its dedicated item cooldown in creative");
            check(!player.getCooldowns().isOnCooldown(ModItems.ITEM_VINE.get()),
                    "Dome of Vines does not borrow the shared plant-family cooldown key");
            check(player.getInventory().isEmpty(),
                    "creative Dome of Vines requires and consumes no seed items");
            check(mana.getMana() == 0.0F,
                    "creative Dome of Vines executes without mana and leaves zero mana unchanged");

            BlockPos secondCenter = firstCenter.offset(24, 0, 0);
            prepareArea(level, secondCenter);
            player.setPos(secondCenter.getX() + 0.5D, secondCenter.getY(), secondCenter.getZ() + 0.5D);
            skills.triggerAction(player, PowerEnum.POWER1);

            int secondDomeBlocks = countDomeBlocks(level, secondCenter);
            check(secondDomeBlocks == 0,
                    "an immediate second creative cast at a different position is rejected");
            check(countDomeBlocks(level, firstCenter) == firstDomeBlocks,
                    "the rejected second cast leaves the first dome unchanged");
            check(auxiliary.getDomeOfVinesCooldownExpiresAt() == expiresAt,
                    "the rejected second cast does not reset the first dome expiry");

            CompoundTag currentNbt = auxiliary.serializeNBT(level.registryAccess());
            check(currentNbt.getLong("domeOfVinesCooldownExpiresAt") == expiresAt,
                    "current Dome of Vines cooldown timestamp is serialized to player NBT");
            check(currentNbt.getLong("soulShieldVineShelterCooldownExpiresAt") == expiresAt,
                    "legacy shelter cooldown NBT alias remains readable during migration");

            PlayerAuxiliaryCapabilityImplementation restored = new PlayerAuxiliaryCapabilityImplementation();
            restored.deserializeNBT(level.registryAccess(), currentNbt.copy());
            check(restored.getDomeOfVinesCooldownExpiresAt() == expiresAt,
                    "current Dome of Vines expiry survives an auxiliary capability NBT round-trip");

            CompoundTag legacyNbt = new CompoundTag();
            legacyNbt.putLong("soulShieldVineShelterCooldownExpiresAt", expiresAt);
            PlayerAuxiliaryCapabilityImplementation legacyRestored =
                    new PlayerAuxiliaryCapabilityImplementation();
            legacyRestored.deserializeNBT(level.registryAccess(), legacyNbt);
            check(legacyRestored.getDomeOfVinesCooldownExpiresAt() == expiresAt,
                    "legacy saved timestamp restores into the current Dome of Vines cooldown field");

            DevilRpg.LOGGER.info("[DOME_CREATIVE] firstDomeBlocks={} secondDomeBlocks={} " +
                            "cooldownKeyActive={} expiresAt={} checks={}",
                    firstDomeBlocks, secondDomeBlocks,
                    player.getCooldowns().isOnCooldown(ModItems.DOME_OF_VINES_COOLDOWN.get()),
                    expiresAt, checks);
        } catch (Throwable error) {
            FAILURES.add("unhandled runtime probe exception: " + error);
            DevilRpg.LOGGER.error("[DOME_CREATIVE] runtime probe failed", error);
        } finally {
            writeReport(outputDirectory);
            DevilRpg.LOGGER.info("[DOME_CREATIVE] {}", reportText().replace('\n', ' '));
        }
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
                    if (level.getBlockState(center.offset(x, y, z))
                            .is(com.chipoodle.devilrpg.init.ModBlocks.SOUL_SHIELD_VINE_BLOCK.get())) {
                        count++;
                    }
                }
            }
        }
        return count;
    }

    private static void check(boolean passed, String description) {
        checks++;
        if (!passed) {
            FAILURES.add(description);
            DevilRpg.LOGGER.error("[DOME_CREATIVE] FAIL: {}", description);
        } else {
            DevilRpg.LOGGER.info("[DOME_CREATIVE] PASS: {}", description);
        }
    }

    private static String reportText() {
        StringBuilder report = new StringBuilder("DOME_OF_VINES_CREATIVE_RUNTIME ")
                .append(FAILURES.isEmpty() ? "PASS" : "FAIL")
                .append(" checks=").append(checks).append('\n');
        for (String failure : FAILURES) {
            report.append("FAIL ").append(failure).append('\n');
        }
        return report.toString();
    }

    private static void writeReport(Path outputDirectory) throws Exception {
        Files.createDirectories(outputDirectory);
        Files.writeString(outputDirectory.resolve("dome-of-vines-creative-report.txt"),
                reportText(), StandardCharsets.UTF_8);
    }
}
