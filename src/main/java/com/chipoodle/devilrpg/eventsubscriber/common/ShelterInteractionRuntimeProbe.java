package com.chipoodle.devilrpg.eventsubscriber.common;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.blockentity.TemporaryShelterBlockEntity;
import com.chipoodle.devilrpg.capability.auxiliar.PlayerAuxiliaryCapability;
import com.chipoodle.devilrpg.capability.auxiliar.PlayerAuxiliaryCapabilityInterface;
import com.chipoodle.devilrpg.capability.mana.PlayerManaCapability;
import com.chipoodle.devilrpg.capability.mana.PlayerManaCapabilityInterface;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapability;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapabilityInterface;
import com.chipoodle.devilrpg.entity.container.ShelterCraftingMenu;
import com.chipoodle.devilrpg.init.ModBlocks;
import com.chipoodle.devilrpg.init.ModItems;
import com.chipoodle.devilrpg.util.PowerEnum;
import com.chipoodle.devilrpg.util.SkillEnum;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;

/**
 * Opt-in integrated-client probe for the temporary shelter interaction allowlist.
 * It posts the real NeoForge RightClickBlock event while a connected ServerPlayer
 * is in werewolf transformation, then exercises the accepted crafting-table and bed blocks.
 */
@EventBusSubscriber(modid = DevilRpg.MODID)
public final class ShelterInteractionRuntimeProbe {
    private static final boolean ENABLED = Boolean.getBoolean("devilrpg.shelterInteractionProbe");
    private static final int MAX_WAIT_TICKS = 1_200;

    private static MinecraftServer server;
    private static ServerLevel level;
    private static ServerPlayer player;
    private static BlockPos center;
    private static BlockPos tablePos;
    private static BlockPos bedFoot;
    private static BlockPos bedHead;
    private static Path outputDirectory;
    private static int ticks;
    private static int checks;
    private static int failures;
    private static boolean prepared;
    private static boolean finished;
    private static boolean transformedDuringChecks;
    private static boolean tableRightClickAllowed;
    private static boolean tableMenuOpened;
    private static boolean bedRightClickAllowed;
    private static boolean ordinaryBlockRightClickBlocked;
    private static boolean occupiedHandBlocked;
    private static InteractionResult tableInteraction = InteractionResult.PASS;
    private static InteractionResult bedInteraction = InteractionResult.PASS;
    private static boolean startedSleeping;
    private static boolean bothBedHalvesOccupied;

    private ShelterInteractionRuntimeProbe() {
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        if (!ENABLED) {
            return;
        }
        server = event.getServer();
        outputDirectory = Path.of(System.getProperty(
                "devilrpg.shelterInteractionProbe.root",
                "build/visual-tests/shelter-interaction-probe"));
        ticks = 0;
        checks = 0;
        failures = 0;
        prepared = false;
        finished = false;
        DevilRpg.LOGGER.info("[SHELTER_INTERACTION_PROBE] waiting for a connected integrated-server player");
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!ENABLED || finished || server == null || event.getServer() != server) {
            return;
        }

        try {
            ticks++;
            if (player == null) {
                List<ServerPlayer> players = server.getPlayerList().getPlayers();
                if (players.isEmpty()) {
                    if (ticks >= MAX_WAIT_TICKS) {
                        finishFailure("no connected ServerPlayer joined within " + MAX_WAIT_TICKS + " ticks");
                    }
                    return;
                }
                player = players.get(0);
                prepareShelter();
                return;
            }

            if (!prepared) {
                return;
            }
            if (ticks >= MAX_WAIT_TICKS) {
                finishFailure("world did not reach a valid night state; dayTime=" + level.getDayTime()
                        + ", isDay=" + level.isDay() + ", thundering=" + level.isThundering());
                return;
            }
            if (!level.isDay() && !level.isThundering()) {
                verifyTransformedInteractions();
            }
        } catch (Throwable error) {
            DevilRpg.LOGGER.error("[SHELTER_INTERACTION_PROBE] unexpected runtime failure", error);
            finishFailure("unexpected exception: " + error);
        }
    }

    private static void prepareShelter() {
        level = player.serverLevel();
        center = player.blockPosition();
        level.getChunkAt(center);
        player.setGameMode(GameType.SURVIVAL);
        player.setInvulnerable(true);
        server.setDifficulty(Difficulty.PEACEFUL, true);
        level.setWeatherParameters(6_000, 0, false, false);

        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                level.setBlock(center.offset(x, -1, z), Blocks.STONE.defaultBlockState(), 3);
                for (int y = 0; y <= 7; y++) {
                    level.setBlock(center.offset(x, y, z), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
        level.getEntitiesOfClass(Monster.class, new AABB(center).inflate(16.0D))
                .forEach(Entity::discard);
        player.setPos(center.getX() + 0.5D, center.getY(), center.getZ() + 0.5D);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);

        PlayerSkillCapabilityInterface skills = player.getData(PlayerSkillCapability.INSTANCE);
        PlayerManaCapabilityInterface mana = player.getData(PlayerManaCapability.INSTANCE);
        PlayerAuxiliaryCapabilityInterface auxiliary = player.getData(PlayerAuxiliaryCapability.INSTANCE);
        require(skills != null, "connected ServerPlayer has the skill capability");
        require(mana != null, "connected ServerPlayer has the mana capability");
        require(auxiliary != null, "connected ServerPlayer has the auxiliary capability");
        if (skills == null || mana == null || auxiliary == null) {
            finishFailure("required player capability was unavailable");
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
        skills.triggerAction(player, PowerEnum.POWER1);

        tablePos = center.offset(-1, 0, 0);
        bedFoot = center.offset(1, 0, 0);
        bedHead = center.offset(2, 0, 0);
        require(level.getBlockState(tablePos).is(ModBlocks.SHELTER_CRAFTING_TABLE_BLOCK.get()),
                "production skill placed the temporary crafting table");
        require(level.getBlockState(bedFoot).is(ModBlocks.SHELTER_BED_BLOCK.get()),
                "production skill placed the temporary bed foot");
        require(level.getBlockState(bedHead).is(ModBlocks.SHELTER_BED_BLOCK.get()),
                "production skill placed the temporary bed head");
        require(level.getBlockEntity(tablePos) instanceof TemporaryShelterBlockEntity,
                "temporary crafting table retains its shelter lifetime BlockEntity");
        require(level.getBlockEntity(bedFoot) instanceof TemporaryShelterBlockEntity
                        && level.getBlockEntity(bedHead) instanceof TemporaryShelterBlockEntity,
                "both temporary bed halves retain shelter lifetime BlockEntities");

        if (failures > 0) {
            finishFailure("the production skill did not create the required shelter fixture");
            return;
        }

        level.setDayTime(18_000L);
        prepared = true;
        ticks = 0;
        DevilRpg.LOGGER.info("[SHELTER_INTERACTION_PROBE] fixture ready; waiting for night update at {}",
                level.getDayTime());
    }

    private static void verifyTransformedInteractions() throws Exception {
        finished = true;
        PlayerAuxiliaryCapabilityInterface auxiliary = player.getData(PlayerAuxiliaryCapability.INSTANCE);
        auxiliary.setWerewolfTransformation(true, player);
        transformedDuringChecks = auxiliary.isWerewolfTransformation();
        require(transformedDuringChecks,
                "server capability confirms transformation is active before interaction checks");

        BlockHitResult tableHit = createHit(tablePos);
        PlayerInteractEvent.RightClickBlock tableEvent =
                postRightClickBlock(tablePos, InteractionHand.MAIN_HAND, tableHit);
        tableRightClickAllowed = !tableEvent.isCanceled();
        require(tableRightClickAllowed,
                "empty-hand right-click on temporary crafting table is allowed while transformed");

        tableInteraction = tableRightClickAllowed
                ? level.getBlockState(tablePos).useWithoutItem(level, player, tableHit)
                : InteractionResult.PASS;
        require(tableInteraction.consumesAction(),
                "temporary crafting table consumes the right-click after the Forge event passes");
        tableMenuOpened = player.containerMenu instanceof ShelterCraftingMenu;
        require(tableMenuOpened,
                "temporary crafting table opens ShelterCraftingMenu while transformed");
        if (tableMenuOpened) {
            player.closeContainer();
        }

        BlockPos ordinaryBlockPos = center.offset(0, 0, -2);
        level.setBlock(ordinaryBlockPos, Blocks.STONE.defaultBlockState(), 3);
        PlayerInteractEvent.RightClickBlock ordinaryEvent =
                postRightClickBlock(ordinaryBlockPos, InteractionHand.MAIN_HAND, createHit(ordinaryBlockPos));
        ordinaryBlockRightClickBlocked = ordinaryEvent.isCanceled();
        require(ordinaryBlockRightClickBlocked,
                "ordinary stone block remains blocked during transformation");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        PlayerInteractEvent.RightClickBlock occupiedHandEvent =
                postRightClickBlock(tablePos, InteractionHand.MAIN_HAND, tableHit);
        occupiedHandBlocked = occupiedHandEvent.isCanceled();
        require(occupiedHandBlocked,
                "the temporary crafting table exception does not allow a held item");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

        BlockHitResult bedHit = createHit(bedFoot);
        PlayerInteractEvent.RightClickBlock bedEvent =
                postRightClickBlock(bedFoot, InteractionHand.MAIN_HAND, bedHit);
        bedRightClickAllowed = !bedEvent.isCanceled();
        require(bedRightClickAllowed,
                "empty-hand right-click on temporary bed is allowed while transformed");

        bedInteraction = bedRightClickAllowed
                ? level.getBlockState(bedFoot).useWithoutItem(level, player, bedHit)
                : InteractionResult.PASS;
        startedSleeping = player.isSleeping();
        bothBedHalvesOccupied = level.getBlockState(bedFoot).getValue(BedBlock.OCCUPIED)
                && level.getBlockState(bedHead).getValue(BedBlock.OCCUPIED);
        require(bedInteraction.consumesAction(), "vanilla bed interaction consumes the right-click");
        require(startedSleeping, "connected ServerPlayer enters sleeping state through the temporary bed");
        require(bothBedHalvesOccupied, "vanilla marks both temporary bed halves occupied");

        writeReport(failures == 0);
        DevilRpg.LOGGER.info("[SHELTER_INTERACTION_PROBE] {} checks={} tableAllowed={} menuOpened={} "
                        + "bedAllowed={} ordinaryBlocked={} occupiedHandBlocked={} sleeping={} occupiedBoth={}",
                failures == 0 ? "PASS" : "FAIL", checks, tableRightClickAllowed, tableMenuOpened,
                bedRightClickAllowed, ordinaryBlockRightClickBlocked, occupiedHandBlocked,
                startedSleeping, bothBedHalvesOccupied);

        auxiliary.setWerewolfTransformation(false, player);
        if (player.isSleeping()) {
            player.stopSleeping();
        }
        level.setBlock(bedFoot, level.getBlockState(bedFoot).setValue(BedBlock.OCCUPIED, false), 3);
        level.setBlock(bedHead, level.getBlockState(bedHead).setValue(BedBlock.OCCUPIED, false), 3);
        server.saveEverything(false, true, true);
        server.halt(false);
    }

    private static BlockHitResult createHit(BlockPos pos) {
        return new BlockHitResult(
                new Vec3(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D),
                Direction.UP, pos, false);
    }

    private static PlayerInteractEvent.RightClickBlock postRightClickBlock(
            BlockPos pos, InteractionHand hand, BlockHitResult hit) {
        PlayerInteractEvent.RightClickBlock event =
                new PlayerInteractEvent.RightClickBlock(player, hand, pos, hit);
        NeoForge.EVENT_BUS.post(event);
        return event;
    }

    private static void require(boolean condition, String message) {
        checks++;
        if (!condition) {
            failures++;
            DevilRpg.LOGGER.error("[SHELTER_INTERACTION_PROBE] FAIL: {}", message);
        } else {
            DevilRpg.LOGGER.info("[SHELTER_INTERACTION_PROBE] PASS: {}", message);
        }
    }

    private static void finishFailure(String detail) {
        finished = true;
        DevilRpg.LOGGER.error("[SHELTER_INTERACTION_PROBE] FAIL: {}", detail);
        try {
            Files.createDirectories(outputDirectory);
            Files.writeString(outputDirectory.resolve("shelter-interaction-report.txt"),
                    "SHELTER_INTERACTION_CLIENT_RUNTIME FAIL\n"
                            + "checks=" + checks + "\n"
                            + "failures=" + failures + "\n"
                            + "detail=" + detail + "\n",
                    StandardCharsets.UTF_8);
        } catch (Exception error) {
            DevilRpg.LOGGER.error("[SHELTER_INTERACTION_PROBE] report write failed", error);
        }
        if (server != null) {
            server.halt(false);
        }
    }

    private static void writeReport(boolean pass) throws Exception {
        Files.createDirectories(outputDirectory);
        String report = "SHELTER_INTERACTION_CLIENT_RUNTIME " + (pass ? "PASS" : "FAIL")
                + " checks=" + checks + "\n"
                + "failures=" + failures + "\n"
                + "connectedServerPlayer=" + player.getGameProfile().getName() + "\n"
                + "werewolfTransformationActiveDuringInteractions=" + transformedDuringChecks + "\n"
                + "tableRightClickAllowed=" + tableRightClickAllowed + "\n"
                + "tableInteraction=" + tableInteraction + "\n"
                + "tableMenuOpened=" + tableMenuOpened + "\n"
                + "bedRightClickAllowed=" + bedRightClickAllowed + "\n"
                + "bedInteraction=" + bedInteraction + "\n"
                + "ordinaryBlockRightClickBlocked=" + ordinaryBlockRightClickBlocked + "\n"
                + "occupiedHandBlocked=" + occupiedHandBlocked + "\n"
                + "startedSleeping=" + startedSleeping + "\n"
                + "bothBedHalvesOccupied=" + bothBedHalvesOccupied + "\n"
                + "dimension=" + level.dimension().location() + "\n"
                + "playerType=" + player.getClass().getSimpleName() + "\n";
        Files.writeString(outputDirectory.resolve("shelter-interaction-report.txt"),
                report, StandardCharsets.UTF_8);
    }
}
