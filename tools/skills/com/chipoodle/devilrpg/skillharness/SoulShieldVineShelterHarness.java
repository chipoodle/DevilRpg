package com.chipoodle.devilrpg.skillharness;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.blockentity.SoulShieldVineBlockEntity;
import com.chipoodle.devilrpg.blockentity.TemporaryShelterBlockEntity;
import com.chipoodle.devilrpg.capability.mana.PlayerManaCapability;
import com.chipoodle.devilrpg.capability.mana.PlayerManaCapabilityInterface;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapability;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapabilityInterface;
import com.chipoodle.devilrpg.init.ModBlocks;
import com.chipoodle.devilrpg.init.ModItems;
import com.chipoodle.devilrpg.skillsystem.skillinstance.SoulShieldVineShelterPolicy;
import com.chipoodle.devilrpg.util.PowerEnum;
import com.chipoodle.devilrpg.util.SkillEnum;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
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
 * Dedicated-server acceptance harness for SoulShieldVine's optional temporary shelter mode.
 * Uses a FakePlayer and a disposable world; it does not open or touch any player world.
 */
public final class SoulShieldVineShelterHarness {
    private static final List<String> FAILS = new ArrayList<>();
    private static int checks;

    private SoulShieldVineShelterHarness() {
    }

    public static void run(MinecraftServer server, Path outputDirectory) throws Exception {
        run(server, outputDirectory, false);
    }

    public static void run(MinecraftServer server, Path outputDirectory, boolean preserveForPersistence) throws Exception {
        FAILS.clear();
        checks = 0;
        ServerLevel level = server.overworld();
        BlockPos center = new BlockPos(128, 100, 128);
        level.getChunkAt(center);

        // A small, disposable stone pad gives the crafting table and both bed halves safe support.
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                level.setBlock(center.offset(x, -1, z), Blocks.STONE.defaultBlockState(), 3);
            }
        }

        // Both positions coincide with intended lights. One is a solid block and the other is
        // replaceable vegetation; neither may be overwritten by temporary shelter content.
        BlockPos protectedPlayerBlock = center.offset(0, 0, 3);
        BlockPos protectedPlant = center.offset(0, 0, -3);
        level.setBlock(protectedPlayerBlock, Blocks.GOLD_BLOCK.defaultBlockState(), 3);
        level.setBlock(center.offset(0, -1, -3), Blocks.DIRT.defaultBlockState(), 3);
        level.setBlock(protectedPlant, Blocks.SHORT_GRASS.defaultBlockState(), 3);
        check(level.getBlockState(protectedPlant).is(Blocks.SHORT_GRASS),
                "runtime fixture keeps pre-existing short grass alive on valid dirt support");

        FakePlayer player = FakePlayerFactory.get(level,
                new GameProfile(UUID.fromString("00000000-0000-0000-0000-00000000A51E"), "SoulShieldShelterHarness"));
        player.setPos(center.getX() + 0.5D, center.getY(), center.getZ() + 0.5D);
        level.addFreshEntity(player);

        PlayerSkillCapabilityInterface skills = player.getData(PlayerSkillCapability.INSTANCE);
        PlayerManaCapabilityInterface mana = player.getData(PlayerManaCapability.INSTANCE);
        check(skills != null, "server skill capability is available");
        check(mana != null, "server mana capability is available");
        if (skills == null || mana == null) {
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

        player.getInventory().add(new ItemStack(ModItems.ARCANE_SEED.get(), 1));
        mana.setMana(100.0F, player);
        float manaBefore = mana.getMana();

        skills.triggerAction(player, PowerEnum.POWER1);

        check(mana.getMana() < manaBefore, "active SoulShieldVine invocation consumes its configured mana");
        check(countInventoryItem(player, ModItems.ARCANE_SEED.get()) == 0,
                "active SoulShieldVine invocation consumes exactly one Arcane Seed");

        int domeBlocks = 0;
        int domeBlocksWithShelterLifetime = 0;
        int domeBlocksBeyondBaseRadius = 0;
        UUID invocationId = null;
        int invocationIdsConsistent = 0;
        BlockPos representativeDomePos = null;
        for (int x = -5; x <= 5; x++) {
            for (int y = -5; y <= 5; y++) {
                for (int z = -5; z <= 5; z++) {
                    BlockPos pos = center.offset(x, y, z);
                    if (!level.getBlockState(pos).is(ModBlocks.SOUL_SHIELD_VINE_BLOCK.get())) {
                        continue;
                    }
                    domeBlocks++;
                    if (x * x + y * y + z * z > 9) {
                        domeBlocksBeyondBaseRadius++;
                    }
                    if (level.getBlockEntity(pos) instanceof SoulShieldVineBlockEntity dome) {
                        if (dome.hasShelterLifetime()) {
                            domeBlocksWithShelterLifetime++;
                            if (invocationId == null) {
                                invocationId = dome.getShelterInvocationId();
                                representativeDomePos = pos;
                            }
                            if (invocationId != null && invocationId.equals(dome.getShelterInvocationId())
                                    && dome.getShelterDurationTicks() == SoulShieldVineShelterPolicy.DURATION_TICKS) {
                                invocationIdsConsistent++;
                            }
                        }
                    }
                }
            }
        }
        check(domeBlocks >= 100, "existing SoulShieldVine dome shell is generated with shelter mode enabled");
        check(domeBlocksBeyondBaseRadius > 0,
                "Vine Shelter expands the configured radius-three dome to its minimum effective radius of five");
        check(domeBlocksWithShelterLifetime == domeBlocks,
                "every generated dome block receives the shared shelter lifetime");
        check(invocationId != null && invocationIdsConsistent == domeBlocks,
                "dome BlockEntities share one invocation UUID and the half-day duration");

        BlockPos tablePos = center.offset(-1, 0, 0);
        BlockPos bedFoot = center.offset(1, 0, 0);
        BlockPos bedHead = center.offset(2, 0, 0);
        check(level.getBlockState(tablePos).is(ModBlocks.SHELTER_CRAFTING_TABLE_BLOCK.get()),
                "temporary vanilla crafting table is placed at the safe interior position");
        check(level.getBlockState(bedFoot).is(ModBlocks.SHELTER_BED_BLOCK.get())
                        && level.getBlockState(bedFoot).getValue(BedBlock.PART) == BedPart.FOOT,
                "temporary shelter bed foot is placed");
        check(level.getBlockState(bedHead).is(ModBlocks.SHELTER_BED_BLOCK.get())
                        && level.getBlockState(bedHead).getValue(BedBlock.PART) == BedPart.HEAD,
                "temporary shelter bed head is placed");
        check(level.getBlockState(bedFoot).getRenderShape() == RenderShape.MODEL
                        && level.getBlockState(bedHead).getRenderShape() == RenderShape.MODEL,
                "temporary bed uses its custom models with the lifetime BlockEntity");

        // Exercise the same BlockState interaction dispatch used by a normal right-click.
        level.setDayTime(18_000L);
        // Vanilla also permits sleeping during a thunderstorm; enable it as a robust fallback for the headless dedicated-server clock.
        level.setWeatherParameters(0, 12_000, true, true);
        BlockHitResult bedHit = new BlockHitResult(
                new net.minecraft.world.phys.Vec3(bedFoot.getX() + 0.5D, bedFoot.getY() + 0.5D,
                        bedFoot.getZ() + 0.5D),
                Direction.UP, bedFoot, false);
        net.minecraft.world.InteractionResult bedInteractionResult =
                level.getBlockState(bedFoot).useWithoutItem(level, player, bedHit);
        boolean interactionStartedSleeping = player.isSleeping();
        boolean interactionOccupiedBothHalves = level.getBlockState(bedFoot).getValue(BedBlock.OCCUPIED)
                && level.getBlockState(bedHead).getValue(BedBlock.OCCUPIED);
        String directSleepDiagnostic = "not-needed";
        if (!interactionStartedSleeping) {
            var directSleepResult = player.startSleepInBed(bedHead);
            directSleepDiagnostic = directSleepResult.map(
                    problem -> "rejected:" + problem,
                    ignored -> "accepted");
        }
        boolean sleepingStarted = player.isSleeping();
        boolean bothHalvesOccupied = level.getBlockState(bedFoot).getValue(BedBlock.OCCUPIED)
                && level.getBlockState(bedHead).getValue(BedBlock.OCCUPIED);
        boolean bedSleepPass = interactionStartedSleeping && interactionOccupiedBothHalves;
        check(bedSleepPass,
                "bedWorks=" + level.dimensionType().bedWorks()
                        + ",dayTime=" + level.getDayTime()
                        + ",isDay=" + level.isDay()
                        + ",isThundering=" + level.isThundering()
                        + ",interactionResult=" + bedInteractionResult
                        + ",interactionSleep=" + interactionStartedSleeping
                        + ",interactionOccupied=" + interactionOccupiedBothHalves
                        + ",directSleep=" + directSleepDiagnostic
                        + ",sleepingPos=" + player.getSleepingPos()
                        + ",playerPos=" + player.blockPosition()
                        + ",bedFoot=" + bedFoot
                        + ",bedHead=" + bedHead);
        if (player.isSleeping()) {
            player.stopSleeping();
        }
        level.setBlock(bedFoot, level.getBlockState(bedFoot).setValue(BedBlock.OCCUPIED, false), 3);
        level.setBlock(bedHead, level.getBlockState(bedHead).setValue(BedBlock.OCCUPIED, false), 3);

        List<BlockPos> temporaryPositions = new ArrayList<>();
        temporaryPositions.add(tablePos);
        temporaryPositions.add(bedFoot);
        temporaryPositions.add(bedHead);

        int lightCount = 0;
        BlockPos[] lightPositions = {
                center.offset(0, 0, 3), center.offset(0, 0, -3),
                center.offset(-3, 0, 0), center.above(3)
        };
        Direction[] supports = {Direction.SOUTH, Direction.NORTH, Direction.WEST, Direction.UP};
        boolean supportsValid = true;
        for (int i = 0; i < lightPositions.length; i++) {
            BlockPos lightPos = lightPositions[i];
            BlockPos supportPos = lightPos.relative(supports[i]);
            if (level.getBlockState(lightPos).is(ModBlocks.SHELTER_GLOW_VINE_BLOCK.get())) {
                lightCount++;
                temporaryPositions.add(lightPos);
            }
            if (!level.getBlockState(supportPos).is(ModBlocks.SOUL_SHIELD_VINE_BLOCK.get())) {
                supportsValid = false;
            }
        }
        check(lightCount == 2,
                "only empty positions receive glow-vine lights; solid and replaceable pre-existing blocks are skipped");

        boolean lightEmissionValid = true;
        for (BlockPos lightPos : lightPositions) {
            if (level.getBlockState(lightPos).is(ModBlocks.SHELTER_GLOW_VINE_BLOCK.get())
                    && level.getBlockState(lightPos).getLightEmission() != 14) {
                lightEmissionValid = false;
            }
        }
        check(lightEmissionValid, "each generated glow-vine block emits vanilla glow-berry light level 14");
        check(supportsValid, "every intended glow-vine anchor is part of the existing dome shell");
        check(level.getBlockState(protectedPlayerBlock).is(Blocks.GOLD_BLOCK)
                        && level.getBlockState(protectedPlant).is(Blocks.SHORT_GRASS),
                "solid and replaceable pre-existing blocks are both preserved instead of replaced");

        boolean temporaryOwnershipConsistent = invocationId != null;
        for (BlockPos pos : temporaryPositions) {
            if (!(level.getBlockEntity(pos) instanceof TemporaryShelterBlockEntity temporary)
                    || !invocationId.equals(temporary.getInvocationId())) {
                temporaryOwnershipConsistent = false;
            }
        }
        check(temporaryOwnershipConsistent,
                "crafting table, both bed halves and each placed light share the dome invocation UUID");

        if (preserveForPersistence) {
            boolean saved = server.saveEverything(false, true, true);
            check(saved, "dedicated server saves shelter blocks and their BlockEntity NBT before shutdown");
            Files.createDirectories(outputDirectory);
            Files.writeString(outputDirectory.resolve("shelter-persistence-seed.txt"),
                    center.getX() + "," + center.getY() + "," + center.getZ() + "\n"
                            + invocationId + "\n",
                    StandardCharsets.UTF_8);
            writeReport(outputDirectory);
            DevilRpg.LOGGER.info("[SoulShieldShelterHarness] persistence seed: {}",
                    reportText().replace('\n', ' '));
            return;
        }

        if (invocationId != null && representativeDomePos != null) {
            // Force the shared expiration clock just past its deadline. This exercises the same
            // server-side BE tick path without waiting ten real minutes.
            long expiredGameCreation = level.getGameTime()
                    - SoulShieldVineShelterPolicy.DURATION_TICKS - 1L;
            long realCreation = System.currentTimeMillis();
            for (BlockPos pos : temporaryPositions) {
                if (level.getBlockEntity(pos) instanceof TemporaryShelterBlockEntity temporary) {
                    temporary.initializeLifetime(invocationId, expiredGameCreation, realCreation,
                            SoulShieldVineShelterPolicy.DURATION_TICKS);
                    temporary.tick(level);
                }
            }

            int removedFurnitureAndLights = 0;
            for (BlockPos pos : temporaryPositions) {
                if (level.getBlockState(pos).isAir()) {
                    removedFurnitureAndLights++;
                }
            }
            check(removedFurnitureAndLights == temporaryPositions.size(),
                    "all shelter furniture and placed lights disappear together when the invocation expires");

            // Expire each remaining shell block through the original SoulShieldVine BE.
            for (int x = -5; x <= 5; x++) {
                for (int y = -5; y <= 5; y++) {
                    for (int z = -5; z <= 5; z++) {
                        BlockPos pos = center.offset(x, y, z);
                        if (level.getBlockEntity(pos) instanceof SoulShieldVineBlockEntity dome
                                && invocationId.equals(dome.getShelterInvocationId())) {
                            dome.setShelterLifetime(invocationId, expiredGameCreation, realCreation,
                                    SoulShieldVineShelterPolicy.DURATION_TICKS);
                            dome.tick(level.getBlockState(pos), level, pos, level.getRandom());
                        }
                    }
                }
            }
            check(level.getBlockState(representativeDomePos).isAir(),
                    "the existing dome shell also expires through its original BlockEntity");
        }

        check(level.getBlockState(protectedPlayerBlock).is(Blocks.GOLD_BLOCK)
                        && level.getBlockState(protectedPlant).is(Blocks.SHORT_GRASS),
                "solid and replaceable pre-existing blocks survive shelter expiration");
        check(level.getBlockState(center.below()).is(Blocks.STONE),
                "the player's pre-existing support floor is not removed");
        AABB dropsArea = new AABB(center).inflate(7.0D);
        check(level.getEntitiesOfClass(ItemEntity.class, dropsArea).isEmpty(),
                "expiration does not produce item drops from the temporary shelter");

        // Regression: with the new passive locked, only the original short-lived dome is generated.
        BlockPos legacyCenter = center.offset(24, 0, 0);
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                level.setBlock(legacyCenter.offset(x, -1, z), Blocks.STONE.defaultBlockState(), 3);
            }
        }
        FakePlayer legacyPlayer = FakePlayerFactory.get(level,
                new GameProfile(UUID.fromString("00000000-0000-0000-0000-00000000A52E"),
                        "SoulShieldLegacyHarness"));
        legacyPlayer.setPos(legacyCenter.getX() + 0.5D, legacyCenter.getY(),
                legacyCenter.getZ() + 0.5D);
        level.addFreshEntity(legacyPlayer);

        PlayerSkillCapabilityInterface legacySkills = legacyPlayer.getData(PlayerSkillCapability.INSTANCE);
        PlayerManaCapabilityInterface legacyMana = legacyPlayer.getData(PlayerManaCapability.INSTANCE);
        check(legacySkills != null && legacyMana != null,
                "legacy regression player receives skill and mana capabilities");
        if (legacySkills != null && legacyMana != null) {
            HashMap<SkillEnum, Integer> legacyPoints = legacySkills.getSkillsPoints();
            legacyPoints.put(SkillEnum.SOULSHIELDVINE, 1);
            legacyPoints.put(SkillEnum.SOULSHIELDVINE_RADIUS, 1);
            legacyPoints.put(SkillEnum.SOULSHIELDVINE_SHELTER, 0);
            legacySkills.setSkillsPoints(legacyPoints, legacyPlayer);
            HashMap<PowerEnum, SkillEnum> legacyPowers = legacySkills.getSkillsNameOfPowers();
            legacyPowers.put(PowerEnum.POWER1, SkillEnum.SOULSHIELDVINE);
            legacySkills.setSkillsNameOfPowers(legacyPowers, legacyPlayer);
            legacyPlayer.getInventory().add(new ItemStack(ModItems.ARCANE_SEED.get(), 1));
            legacyMana.setMana(100.0F, legacyPlayer);
            float legacyManaBefore = legacyMana.getMana();

            legacySkills.triggerAction(legacyPlayer, PowerEnum.POWER1);

            int legacyDomeBlocks = 0;
            int legacyDomeBlocksWithShelterLifetime = 0;
            int legacyFurnitureOrLights = 0;
            boolean legacyGeometryWithinConfiguredRadius = true;
            for (int x = -4; x <= 4; x++) {
                for (int y = -4; y <= 4; y++) {
                    for (int z = -4; z <= 4; z++) {
                        BlockPos pos = legacyCenter.offset(x, y, z);
                        BlockState state = level.getBlockState(pos);
                        if (state.is(ModBlocks.SOUL_SHIELD_VINE_BLOCK.get())) {
                            legacyDomeBlocks++;
                            if (x * x + y * y + z * z > 9) {
                                legacyGeometryWithinConfiguredRadius = false;
                            }
                            if (level.getBlockEntity(pos) instanceof SoulShieldVineBlockEntity dome
                                    && dome.hasShelterLifetime()) {
                                legacyDomeBlocksWithShelterLifetime++;
                            }
                        }
                        if (state.is(ModBlocks.SHELTER_CRAFTING_TABLE_BLOCK.get())
                                || state.is(ModBlocks.SHELTER_BED_BLOCK.get())
                                || state.is(ModBlocks.SHELTER_GLOW_VINE_BLOCK.get())
                                || level.getBlockEntity(pos) instanceof TemporaryShelterBlockEntity) {
                            legacyFurnitureOrLights++;
                        }
                    }
                }
            }
            check(legacyMana.getMana() < legacyManaBefore
                            && countInventoryItem(legacyPlayer, ModItems.ARCANE_SEED.get()) == 0,
                    "legacy dome invocation still consumes its normal mana and one seed");
            check(legacyDomeBlocks > 0 && legacyDomeBlocksWithShelterLifetime == 0,
                    "without Vine Shelter, the original dome is generated without extended lifetime metadata");
            check(legacyGeometryWithinConfiguredRadius,
                    "without Vine Shelter, the original configured radius-three dome geometry remains unchanged");
            check(legacyFurnitureOrLights == 0,
                    "without Vine Shelter, no bed, crafting table, glow lights or temporary shelter BEs are created");
        }

        writeReport(outputDirectory);
        DevilRpg.LOGGER.info("[SoulShieldShelterHarness] {}", reportText().replace('\n', ' '));
    }

    /**
     * Second-JVM acceptance phase. Opens the same disposable world, reloads the chunk from disk,
     * checks every persisted temporary furniture BlockEntity, then exercises expiry after reload.
     */
    public static void verifyPersistence(MinecraftServer server, Path outputDirectory) throws Exception {
        FAILS.clear();
        checks = 0;
        ServerLevel level = server.overworld();
        BlockPos center = new BlockPos(128, 100, 128);
        BlockPos tablePos = center.offset(-1, 0, 0);
        BlockPos bedFoot = center.offset(1, 0, 0);
        BlockPos bedHead = center.offset(2, 0, 0);

        List<BlockPos> furnitureAndLights = new ArrayList<>();
        List<TemporaryShelterBlockEntity> persistedEntities = new ArrayList<>();
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                level.getChunkAt(center.offset(x, 0, z));
            }
        }
        check(level.getBlockState(tablePos).is(ModBlocks.SHELTER_CRAFTING_TABLE_BLOCK.get()),
                "temporary crafting table block state survives dedicated-server shutdown and world reload");
        check(level.getBlockState(bedFoot).is(ModBlocks.SHELTER_BED_BLOCK.get())
                        && level.getBlockState(bedFoot).getValue(BedBlock.PART) == BedPart.FOOT,
                "temporary bed foot block state survives world reload");
        check(level.getBlockState(bedHead).is(ModBlocks.SHELTER_BED_BLOCK.get())
                        && level.getBlockState(bedHead).getValue(BedBlock.PART) == BedPart.HEAD,
                "temporary bed head block state survives world reload");

        UUID invocationId = null;
        long gameCreation = Long.MIN_VALUE;
        long realCreation = Long.MIN_VALUE;
        long durationTicks = Long.MIN_VALUE;
        boolean allMetadataMatches = true;
        for (int x = -5; x <= 5; x++) {
            for (int y = -5; y <= 5; y++) {
                for (int z = -5; z <= 5; z++) {
                    BlockPos pos = center.offset(x, y, z);
                    if (level.getBlockEntity(pos) instanceof TemporaryShelterBlockEntity temporary) {
                        furnitureAndLights.add(pos.immutable());
                        persistedEntities.add(temporary);
                        if (invocationId == null) {
                            invocationId = temporary.getInvocationId();
                            gameCreation = temporary.getGameCreation();
                            realCreation = temporary.getRealCreation();
                            durationTicks = temporary.getDurationTicks();
                        }
                        if (invocationId == null || !invocationId.equals(temporary.getInvocationId())
                                || gameCreation != temporary.getGameCreation()
                                || realCreation != temporary.getRealCreation()
                                || durationTicks != temporary.getDurationTicks()) {
                            allMetadataMatches = false;
                        }
                    }
                }
            }
        }
        List<String> seedMetadata = Files.readAllLines(
                outputDirectory.resolve("shelter-persistence-seed.txt"), StandardCharsets.UTF_8);
        UUID seedInvocationId = UUID.fromString(seedMetadata.get(1).trim());
        check(seedInvocationId.equals(invocationId),
                "reloaded BlockEntities preserve the exact invocation UUID written before the first server shutdown");
        check(furnitureAndLights.size() >= 5,
                "all temporary furniture and placed shelter lights reload as registered BlockEntities");
        check(invocationId != null && gameCreation != Long.MIN_VALUE && realCreation > 0L
                        && durationTicks == SoulShieldVineShelterPolicy.DURATION_TICKS && allMetadataMatches,
                "invocation UUID, game-time origin, real-time origin and duration persist consistently in NBT");
        check(level.getBlockEntity(tablePos) instanceof TemporaryShelterBlockEntity
                        && level.getBlockEntity(bedFoot) instanceof TemporaryShelterBlockEntity
                        && level.getBlockEntity(bedHead) instanceof TemporaryShelterBlockEntity,
                "crafting table and both halves of the bed restore their lifetime BlockEntities");

        boolean savedAfterReload = server.saveEverything(false, true, true);
        check(savedAfterReload, "reloaded shelter world can be saved again before expiry");

        long expiredGameCreation = level.getGameTime()
                - SoulShieldVineShelterPolicy.DURATION_TICKS - 1L;
        long now = System.currentTimeMillis();
        for (TemporaryShelterBlockEntity temporary : persistedEntities) {
            temporary.initializeLifetime(invocationId, expiredGameCreation, now,
                    SoulShieldVineShelterPolicy.DURATION_TICKS);
        }
        for (TemporaryShelterBlockEntity temporary : persistedEntities) {
            temporary.tick(level);
        }
        int removed = 0;
        for (BlockPos pos : furnitureAndLights) {
            if (level.getBlockState(pos).isAir()) {
                removed++;
            }
        }
        check(removed == furnitureAndLights.size(),
                "persisted table, bed pair and lights expire cleanly after world reload");
        check(level.getEntitiesOfClass(ItemEntity.class, new AABB(center).inflate(7.0D)).isEmpty(),
                "post-reload shelter expiry does not create item drops");
        check(server.saveEverything(false, true, true),
                "dedicated server persists the post-expiry state after reload");

        writeReport(outputDirectory);
        DevilRpg.LOGGER.info("[SoulShieldShelterHarness] reload verification: {}",
                reportText().replace('\n', ' '));
    }

    private static int countInventoryItem(FakePlayer player, net.minecraft.world.item.Item item) {
        int count = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(item)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private static void check(boolean condition, String description) {
        checks++;
        if (!condition) {
            FAILS.add(description);
            DevilRpg.LOGGER.error("[SoulShieldShelterHarness] FAIL: {}", description);
        } else {
            DevilRpg.LOGGER.info("[SoulShieldShelterHarness] PASS: {}", description);
        }
    }

    private static String reportText() {
        StringBuilder report = new StringBuilder();
        report.append("SOULSHIELDVINE_SHELTER_RUNTIME ")
                .append(FAILS.isEmpty() ? "PASS" : "FAIL")
                .append(" checks=").append(checks).append('\n');
        for (String failure : FAILS) {
            report.append("FAIL ").append(failure).append('\n');
        }
        return report.toString();
    }

    private static void writeReport(Path outputDirectory) throws Exception {
        Files.createDirectories(outputDirectory);
        Files.writeString(outputDirectory.resolve("soulshieldvine-shelter-report.txt"),
                reportText(), StandardCharsets.UTF_8);
    }
}
