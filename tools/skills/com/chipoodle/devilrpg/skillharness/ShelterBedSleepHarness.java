package com.chipoodle.devilrpg.skillharness;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.capability.auxiliar.PlayerAuxiliaryCapability;
import com.chipoodle.devilrpg.capability.auxiliar.PlayerAuxiliaryCapabilityInterface;
import com.chipoodle.devilrpg.entity.container.ShelterCraftingMenu;
import com.chipoodle.devilrpg.init.ModBlocks;
import com.chipoodle.devilrpg.blockentity.TemporaryShelterBlockEntity;
import com.chipoodle.devilrpg.capability.mana.PlayerManaCapability;
import com.chipoodle.devilrpg.capability.mana.PlayerManaCapabilityInterface;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapability;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapabilityInterface;
import com.chipoodle.devilrpg.init.ModItems;
import com.chipoodle.devilrpg.util.PowerEnum;
import com.chipoodle.devilrpg.util.SkillEnum;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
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
 * Client-backed shelter-bed acceptance probe.
 *
 * Runs only when -Dskills.scenario=shelter-bed-sleep is supplied to runClient.
 * It waits for the integrated server's real connected ServerPlayer, activates the
 * actual SoulShieldVine shelter skill, waits until vanilla's sky state is night,
 * posts real NeoForge RightClickBlock events while the player is transformed, and then
 * dispatches the accepted BlockState interactions to validate the crafting menu and sleep.
 */
@EventBusSubscriber(modid = DevilRpg.MODID)
public final class ShelterBedSleepHarness {
    private static final int MAX_WAIT_TICKS = 1_200;

    private static MinecraftServer server;
    private static ServerLevel level;
    private static ServerPlayer player;
    private static BlockPos center;
    private static BlockPos bedFoot;
    private static BlockPos bedHead;
    private static BlockPos tablePos;
    private static boolean werewolfTransformationActiveDuringInteraction;
    private static boolean tableRightClickAllowed;
    private static boolean tableMenuOpened;
    private static boolean bedRightClickAllowed;
    private static boolean ordinaryBlockRightClickBlocked;
    private static boolean occupiedHandBlocked;
    private static Path outputDirectory;
    private static int ticks;
    private static int checks;
    private static int failures;
    private static boolean running;

    private ShelterBedSleepHarness() {
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        if (!"shelter-bed-sleep".equals(System.getProperty("skills.scenario", ""))) {
            return;
        }
        server = event.getServer();
        outputDirectory = Path.of(System.getProperty("skills.out", "build/shelter-bed-sleep-client"));
        running = true;
        ticks = 0;
        checks = 0;
        failures = 0;
        DevilRpg.LOGGER.info("[SHELTER_BED_SLEEP] waiting for a connected integrated-server player");
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!running || event.getServer() != server) {
            return;
        }
        try {
            if (player == null) {
                List<ServerPlayer> players = server.getPlayerList().getPlayers();
                if (players.isEmpty()) {
                    if (++ticks > MAX_WAIT_TICKS) {
                        finishFailure("no real ServerPlayer joined the integrated server within "
                                + MAX_WAIT_TICKS + " ticks");
                    }
                    return;
                }
                player = players.get(0);
                prepareShelterAndWaitForNight();
                return;
            }

            if (++ticks > MAX_WAIT_TICKS) {
                finishFailure("vanilla sky state did not become night; dayTime=" + level.getDayTime()
                        + ", isDay=" + level.isDay() + ", thundering=" + level.isThundering());
                return;
            }
            if (!level.isDay() || level.isThundering()) {
                verifyBedInteraction();
            } else if (ticks % 100 == 0) {
                DevilRpg.LOGGER.info("[SHELTER_BED_SLEEP] waiting for vanilla night: dayTime={} isDay={} thundering={}",
                        level.getDayTime(), level.isDay(), level.isThundering());
            }
        } catch (Throwable error) {
            DevilRpg.LOGGER.error("[SHELTER_BED_SLEEP] probe crashed", error);
            finishFailure("probe threw " + error);
        }
    }

    private static void prepareShelterAndWaitForNight() {
        level = player.serverLevel();
        center = player.blockPosition();
        level.getChunkAt(center);

        // Isolate the test area in the disposable VisualWorld only.
        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                level.setBlock(center.offset(x, -1, z), Blocks.STONE.defaultBlockState(), 3);
                for (int y = 0; y <= 7; y++) {
                    level.setBlock(center.offset(x, y, z), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
        player.setPos(center.getX() + 0.5D, center.getY(), center.getZ() + 0.5D);
        player.setInvulnerable(true);

        // Remove nearby hostiles so vanilla's monster-near-bed rule cannot invalidate the test.
        level.getEntitiesOfClass(Monster.class, new AABB(center).inflate(16.0D))
                .forEach(Entity::discard);
        server.setDifficulty(Difficulty.PEACEFUL, true);

        PlayerSkillCapabilityInterface skills = player.getData(PlayerSkillCapability.INSTANCE);
        PlayerManaCapabilityInterface mana = player.getData(PlayerManaCapability.INSTANCE);
        require(skills != null, "connected ServerPlayer has the skill capability");
        require(mana != null, "connected ServerPlayer has the mana capability");
        if (skills == null || mana == null) {
            finishFailure("player capabilities were unavailable");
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
        require(level.getBlockEntity(bedFoot) instanceof TemporaryShelterBlockEntity
                        && level.getBlockEntity(bedHead) instanceof TemporaryShelterBlockEntity,
                "both temporary bed halves retain their shelter lifetime BlockEntities");
        if (failures > 0) {
            finishFailure("shelter setup did not produce a valid temporary bed");
            return;
        }

        level.setDayTime(18_000L);
        ticks = 0;
        DevilRpg.LOGGER.info("[SHELTER_BED_SLEEP] real ServerPlayer={} level={} bedFoot={} bedHead={} "
                        + "awaiting sky state: dayTime={} isDay={}",
                player.getGameProfile().getName(), level.dimension(), bedFoot, bedHead,
                level.getDayTime(), level.isDay());
    }

    private static void verifyBedInteraction() throws Exception {
        running = false;
        PlayerAuxiliaryCapabilityInterface auxiliary =
                player.getData(PlayerAuxiliaryCapability.INSTANCE);
        require(auxiliary != null, "connected ServerPlayer has the auxiliary capability");
        if (auxiliary == null) {
            finishFailure("auxiliary capability was unavailable");
            return;
        }

        // Exercise the production Forge handler, not only the pure allowlist policy.
        auxiliary.setWerewolfTransformation(true, player);
        werewolfTransformationActiveDuringInteraction = auxiliary.isWerewolfTransformation();
        require(werewolfTransformationActiveDuringInteraction,
                "server capability confirms the test player is transformed before interactions");

        BlockHitResult tableHit = createHit(tablePos);
        PlayerInteractEvent.RightClickBlock tableEvent =
                postRightClickBlock(tablePos, InteractionHand.MAIN_HAND, tableHit);
        tableRightClickAllowed = !tableEvent.isCanceled();
        require(tableRightClickAllowed,
                "empty-hand right-click on the temporary crafting table is not cancelled while transformed");

        InteractionResult tableInteraction = tableRightClickAllowed
                ? level.getBlockState(tablePos).useWithoutItem(level, player, tableHit)
                : InteractionResult.PASS;
        require(tableInteraction.consumesAction(),
                "temporary crafting table consumes the right-click after the Forge event passes");
        tableMenuOpened = player.containerMenu instanceof ShelterCraftingMenu;
        require(tableMenuOpened,
                "temporary crafting table opens ShelterCraftingMenu while the player is transformed");
        if (tableMenuOpened) {
            player.closeContainer();
        }

        BlockPos ordinaryBlockPos = center.offset(0, 0, 3);
        level.setBlock(ordinaryBlockPos, Blocks.STONE.defaultBlockState(), 3);
        PlayerInteractEvent.RightClickBlock ordinaryBlockEvent =
                postRightClickBlock(ordinaryBlockPos, InteractionHand.MAIN_HAND, createHit(ordinaryBlockPos));
        ordinaryBlockRightClickBlocked = ordinaryBlockEvent.isCanceled();
        require(ordinaryBlockRightClickBlocked,
                "ordinary block right-click remains cancelled while transformed");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        PlayerInteractEvent.RightClickBlock occupiedHandEvent =
                postRightClickBlock(tablePos, InteractionHand.MAIN_HAND, tableHit);
        occupiedHandBlocked = occupiedHandEvent.isCanceled();
        require(occupiedHandBlocked,
                "temporary crafting table exception does not bypass the occupied-hand restriction");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

        BlockHitResult bedHit = createHit(bedFoot);
        PlayerInteractEvent.RightClickBlock bedEvent =
                postRightClickBlock(bedFoot, InteractionHand.MAIN_HAND, bedHit);
        bedRightClickAllowed = !bedEvent.isCanceled();
        require(bedRightClickAllowed,
                "empty-hand right-click on the temporary bed is not cancelled while transformed");

        InteractionResult interaction = bedRightClickAllowed
                ? level.getBlockState(bedFoot).useWithoutItem(level, player, bedHit)
                : InteractionResult.PASS;
        boolean startedSleeping = player.isSleeping();
        boolean bothOccupied = level.getBlockState(bedFoot).getValue(BedBlock.OCCUPIED)
                && level.getBlockState(bedHead).getValue(BedBlock.OCCUPIED);
        require(interaction.consumesAction(), "vanilla right-click interaction consumes the bed action");
        require(startedSleeping, "the connected ServerPlayer enters sleeping state through the block interaction");
        require(bothOccupied, "vanilla marks both temporary bed halves occupied after the interaction");

        boolean pass = failures == 0;
        writeReport(pass, interaction, startedSleeping, bothOccupied);
        DevilRpg.LOGGER.info("[SHELTER_BED_SLEEP] {} checks={} interaction={} sleeping={} "
                        + "occupiedBoth={} tableAllowed={} tableMenu={} bedAllowed={} ordinaryBlocked={} "
                        + "occupiedHandBlocked={} playerType={}",
                pass ? "PASS" : "FAIL", checks, interaction, startedSleeping, bothOccupied,
                tableRightClickAllowed, tableMenuOpened, bedRightClickAllowed,
                ordinaryBlockRightClickBlocked, occupiedHandBlocked,
                player.getClass().getSimpleName());

        auxiliary.setWerewolfTransformation(false, player);
        if (player.isSleeping()) {
            player.stopSleeping();
        }
        if (level.getBlockState(bedFoot).hasProperty(BedBlock.OCCUPIED)) {
            level.setBlock(bedFoot, level.getBlockState(bedFoot).setValue(BedBlock.OCCUPIED, false), 3);
        }
        if (level.getBlockState(bedHead).hasProperty(BedBlock.OCCUPIED)) {
            level.setBlock(bedHead, level.getBlockState(bedHead).setValue(BedBlock.OCCUPIED, false), 3);
        }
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
            DevilRpg.LOGGER.error("[SHELTER_BED_SLEEP] FAIL: {}", message);
        } else {
            DevilRpg.LOGGER.info("[SHELTER_BED_SLEEP] PASS: {}", message);
        }
    }

    private static void finishFailure(String message) {
        running = false;
        DevilRpg.LOGGER.error("[SHELTER_BED_SLEEP] FAIL: {}", message);
        try {
            Files.createDirectories(outputDirectory);
            Files.writeString(outputDirectory.resolve("shelter-bed-sleep-report.txt"),
                    "SHELTER_BED_SLEEP_CLIENT_RUNTIME FAIL\n" + message + "\n", StandardCharsets.UTF_8);
        } catch (Exception writeError) {
            DevilRpg.LOGGER.error("[SHELTER_BED_SLEEP] report write failed", writeError);
        }
        if (server != null) {
            server.halt(false);
        }
    }

    private static void writeReport(boolean pass, InteractionResult interaction,
                                    boolean sleeping, boolean occupiedBoth) throws Exception {
        Files.createDirectories(outputDirectory);
        String report = "SHELTER_BED_SLEEP_CLIENT_RUNTIME " + (pass && failures == 0 ? "PASS" : "FAIL")
                + " checks=" + checks + "\n"
                + "connectedServerPlayer=" + player.getGameProfile().getName() + "\n"
                + "interaction=" + interaction + "\n"
                + "sleeping=" + sleeping + "\n"
                + "occupiedBoth=" + occupiedBoth + "\n"
                + "werewolfTransformationActiveDuringInteraction=" + werewolfTransformationActiveDuringInteraction + "\n"
                + "tableRightClickAllowed=" + tableRightClickAllowed + "\n"
                + "tableMenuOpened=" + tableMenuOpened + "\n"
                + "bedRightClickAllowed=" + bedRightClickAllowed + "\n"
                + "ordinaryBlockRightClickBlocked=" + ordinaryBlockRightClickBlocked + "\n"
                + "occupiedHandBlocked=" + occupiedHandBlocked + "\n"
                + "dayTime=" + level.getDayTime() + "\n"
                + "isDay=" + level.isDay() + "\n"
                + "thundering=" + level.isThundering() + "\n"
                + "playerType=" + player.getClass().getSimpleName() + "\n";
        Files.writeString(outputDirectory.resolve("shelter-bed-sleep-report.txt"), report, StandardCharsets.UTF_8);
    }
}
