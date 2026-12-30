package com.chipoodle.devilrpg.world;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.block.LoreStoneBlock;
import com.chipoodle.devilrpg.capability.IGenericCapability;
import com.chipoodle.devilrpg.capability.auxiliar.PlayerAuxiliaryCapability;
import com.chipoodle.devilrpg.capability.auxiliar.PlayerAuxiliaryCapabilityInterface;
import com.chipoodle.devilrpg.guard.GuardIdentity;
import com.chipoodle.devilrpg.init.ModBlocks;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.component.MapDecorations;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Opt-in dedicated-server probe for the guaranteed starter settlement and invocation map.
 *
 * <p>Enable with {@code -Ddevilrpg.starterSettlementProbe=true}; reports go under
 * {@code -Ddevilrpg.starterSettlementProbe.root=<dir>}. It uses a disposable world and a real
 * integrated {@link FakePlayer} registered through the normal player join/chunk path.
 */
@EventBusSubscriber(modid = DevilRpg.MODID)
public final class StarterSettlementRuntimeProbe {

    private static final int WAIT_TIMEOUT_TICKS = 2400;
    private static final String MAP_KEY = "military_settlement";

    private static boolean initialized;
    private static boolean done;
    private static int stageTicks;
    private static FakePlayer player;
    private static BlockPos spawn;
    private static BlockPos starter;
    private static boolean waterFallback;
    private static boolean armed;
    private static boolean stageOneDone;
    private static int mapsAfterFirstRead;
    private static boolean firstReadFlag;
    private static long pointAfterFirstRead;
    private static String failure;

    private StarterSettlementRuntimeProbe() {
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!Boolean.getBoolean("devilrpg.starterSettlementProbe") || done) {
            return;
        }
        try {
            MinecraftServer server = event.getServer();
            ServerLevel overworld = server.overworld();
            if (!initialized) {
                if (server.getTickCount() < 20) {
                    return;
                }
                spawn = overworld.getSharedSpawnPos();
                UUID id = UUID.nameUUIDFromBytes("devilrpg-starter-settlement-probe".getBytes(StandardCharsets.UTF_8));
                player = FakePlayerFactory.get(overworld, new GameProfile(id, "StarterProbe"));
                player.moveTo(spawn.getX() + 0.5D, spawn.getY(), spawn.getZ() + 0.5D, 0.0F, 0.0F);
                if (!overworld.players().contains(player)) {
                    overworld.addNewPlayer(player);
                }
                initialized = true;
                stageTicks = 0;
                DevilRpg.LOGGER.info("[STARTER_SETTLEMENT_PROBE] fake player registered at {}", spawn);
                return;
            }
            stageTicks++;
            StarterSettlementSavedData data = StarterSettlementSavedData.get(overworld);
            armed = data.isArmed();
            if ("disabled".equals(System.getProperty("devilrpg.starterSettlementProbe.mode", "normal"))) {
                if (stageTicks < 20) {
                    return;
                }
                verifyDisabledStructures(overworld, data);
                finish(failure == null ? "PASS" : "FAIL", failure == null ? "" : failure);
                return;
            }
            if (!stageOneDone) {
                if (!data.hasStarter()) {
                    if (stageTicks > WAIT_TIMEOUT_TICKS) {
                        finish("FAIL", "armed=" + armed + "; starter not materialized within timeout");
                    }
                    return;
                }
                starter = data.getCenter();
                waterFallback = data.isWaterFallback();
                stageOneDone = true;
                stageTicks = 0;
                verifyStarter(overworld, data);
                return;
            }
            if (failure != null) {
                finish("FAIL", failure);
                return;
            }
            if (stageTicks < 5) {
                return;
            }
            verifyMapGrant(overworld, data);
            if (failure != null) {
                finish("FAIL", failure);
                return;
            }
            finish("PASS", "");
        } catch (RuntimeException error) {
            DevilRpg.LOGGER.error("[STARTER_SETTLEMENT_PROBE] exception", error);
            finish("FAIL", error.getClass().getSimpleName() + ": " + error.getMessage());
        }
    }

    private static void verifyStarter(ServerLevel overworld, StarterSettlementSavedData data) {
        try {
            double distance = Math.sqrt(StarterSettlementManager.horizontalDistanceSqr(spawn, starter));
            if (!StarterSettlementPlacementPolicy.inRing(starter.getX() - spawn.getX(),
                    starter.getZ() - spawn.getZ())) {
                failure = "starter center outside 200-600 ring: " + starter + " distance=" + distance;
                return;
            }
            for (int cx = -2; cx <= 2; cx++) {
                for (int cz = -2; cz <= 2; cz++) {
                    overworld.getChunk((starter.getX() >> 4) + cx, (starter.getZ() >> 4) + cz);
                }
            }
            Structure structure = overworld.registryAccess().registryOrThrow(Registries.STRUCTURE)
                    .get(StarterSettlementManager.MILITARY_STRUCTURE_ID);
            if (structure == null) {
                failure = "military structure missing from registry";
                return;
            }
            StructureStart start = null;
            for (int cx = -2; cx <= 2 && start == null; cx++) {
                for (int cz = -2; cz <= 2 && start == null; cz++) {
                    StructureStart candidate = overworld.getChunk((starter.getX() >> 4) + cx,
                            (starter.getZ() >> 4) + cz).getStartForStructure(structure);
                    if (candidate != null && candidate.isValid()) {
                        start = candidate;
                    }
                }
            }
            boolean startPresent = start != null;
            int guards = overworld.getEntitiesOfClass(Villager.class,
                    new AABB(starter).inflate(48.0D), GuardIdentity::esGuardia).size();
            long guardsInBox = overworld.getEntitiesOfClass(Villager.class,
                    AABB.encapsulatingFullBlocks(starter.offset(-24, -4, -24), starter.offset(24, 20, 24)),
                    GuardIdentity::esGuardia).size();
            boolean skipGuardCount = Boolean.getBoolean(
                    "devilrpg.starterSettlementProbe.skipGuardCount");
            if (guards == 0 && !skipGuardCount) {
                failure = "no guards found around starter " + starter;
                return;
            }
            if (!startPresent) {
                failure = "StructureStart not stored in starter chunk";
                return;
            }
            lastStarterSummary = "distance=" + String.format(java.util.Locale.ROOT, "%.2f", distance)
                    + "; guardsNear=" + guards + "; guardsInBox=" + guardsInBox
                    + "; guardCountCheck=" + (skipGuardCount ? "skipped(reload-separate-MCA-audit)" : "required")
                    + "; startPresent=" + startPresent + "; bbox=" + start.getBoundingBox();
            DevilRpg.LOGGER.info("[STARTER_SETTLEMENT_PROBE] starter OK center={} water={} {}", starter,
                    waterFallback, lastStarterSummary);
        } catch (RuntimeException error) {
            failure = "verifyStarter: " + error;
        }
    }

    private static void verifyDisabledStructures(ServerLevel overworld, StarterSettlementSavedData data) {
        try {
            if (StarterSettlementManager.structuresEnabled(overworld)) {
                failure = "disabled-mode world still reports structures enabled";
                return;
            }
            if (!data.isArmed()) {
                failure = "new disabled-structures world was not armed";
                return;
            }
            if (data.hasStarter()) {
                failure = "starter must not be generated when structures are disabled: " + data.getCenter();
                return;
            }
            BlockPos lorePos = findLoreStone(overworld);
            if (lorePos == null) {
                failure = "lore stone core not found in disabled-structures world";
                return;
            }
            LoreStoneBlock.activateFromStructure(overworld, lorePos, player);
            List<ItemStack> afterFirst = mapStacks();
            mapsAfterFirstRead = afterFirst.size();
            PlayerAuxiliaryCapabilityInterface aux =
                    IGenericCapability.getUnwrappedPlayerCapability(player, PlayerAuxiliaryCapability.INSTANCE);
            firstReadFlag = aux != null && aux.isLoreStoneRead();
            pointAfterFirstRead = currentPoints();
            LoreStoneBlock.activateFromStructure(overworld, lorePos, player);
            int afterSecond = mapStacks().size();
            if (mapsAfterFirstRead != 0 || afterSecond != 0) {
                failure = "map was granted with structures disabled: first=" + mapsAfterFirstRead
                        + " second=" + afterSecond;
                return;
            }
            if (!firstReadFlag) {
                failure = "disabled-structures first read did not set loreStoneRead";
                return;
            }
            if (pointAfterFirstRead <= 0) {
                failure = "disabled-structures first read did not grant the skill point: " + pointAfterFirstRead;
                return;
            }
            lastStarterSummary = "mode=disabled; structuresEnabled=false; hasStarter=" + data.hasStarter();
            lastMapSummary = "mode=disabled; lorePos=" + lorePos.toShortString()
                    + "; mapsAfterFirst=" + mapsAfterFirstRead + "; mapsAfterSecond=" + afterSecond
                    + "; firstReadFlag=" + firstReadFlag + "; pointsAfterFirst=" + pointAfterFirstRead;
            DevilRpg.LOGGER.info("[STARTER_SETTLEMENT_PROBE] disabled structures OK: {}",
                    lastMapSummary);
        } catch (RuntimeException error) {
            failure = "verifyDisabledStructures: " + error;
        }
    }

    private static void verifyMapGrant(ServerLevel overworld, StarterSettlementSavedData data) {
        try {
            BlockPos lorePos = findLoreStone(overworld);
            if (lorePos == null) {
                failure = "lore stone core not found near spawn " + spawn;
                return;
            }
            List<ItemStack> before = mapStacks();
            int beforeCount = before.size();
            LoreStoneBlock.activateFromStructure(overworld, lorePos, player);
            List<ItemStack> afterFirst = mapStacks();
            mapsAfterFirstRead = afterFirst.size();
            PlayerAuxiliaryCapabilityInterface aux =
                    IGenericCapability.getUnwrappedPlayerCapability(player, PlayerAuxiliaryCapability.INSTANCE);
            firstReadFlag = aux != null && aux.isLoreStoneRead();
            pointAfterFirstRead = currentPoints();
            LoreStoneBlock.activateFromStructure(overworld, lorePos, player);
            List<ItemStack> afterSecond = mapStacks();
            int afterSecondCount = afterSecond.size();
            if (mapsAfterFirstRead != beforeCount + 1) {
                failure = "map grant count expected +1, before=" + beforeCount + " after=" + mapsAfterFirstRead;
                return;
            }
            if (afterSecondCount != mapsAfterFirstRead) {
                failure = "second read duplicated map: " + afterSecondCount;
                return;
            }
            if (!firstReadFlag) {
                failure = "loreStoneRead flag not set after first read";
                return;
            }
            ItemStack map = findSettlementMap(afterFirst);
            if (map == null) {
                failure = "new map stack not found or lacks custom name";
                return;
            }
            MapItemSavedData mapData = MapItem.getSavedData(map, overworld);
            if (mapData == null) {
                failure = "MapItemSavedData missing for granted map";
                return;
            }
            Optional<BlockPos> nearest = StarterSettlementManager.nearestSettlement(overworld, spawn);
            boolean matchesTarget = nearest.isPresent()
                    && mapData.centerX == nearest.get().getX()
                    && mapData.centerZ == nearest.get().getZ();
            boolean marker = map.getOrDefault(DataComponents.MAP_DECORATIONS, MapDecorations.EMPTY)
                    .decorations().containsKey(MAP_KEY);
            boolean dimensionOk = Level.OVERWORLD.equals(mapData.dimension);
            boolean zoomOk = mapData.scale == 4;
            if (!matchesTarget) {
                failure = "map center does not match nearest target: center=" + mapData.centerX + ","
                        + mapData.centerZ + " target=" + nearest;
                return;
            }
            if (!marker) {
                failure = "map target decoration missing";
                return;
            }
            if (!dimensionOk || !zoomOk) {
                failure = "map dimension/zoom wrong: dimension=" + mapData.dimension + " scale=" + mapData.scale;
                return;
            }
            lastMapSummary = "lorePos=" + lorePos.toShortString()
                    + "; mapsBefore=" + beforeCount + "; mapsAfterFirst=" + mapsAfterFirstRead
                    + "; mapsAfterSecond=" + afterSecondCount
                    + "; firstReadFlag=" + firstReadFlag + "; pointsAfterFirst=" + pointAfterFirstRead
                    + "; mapCenter=" + mapData.centerX + "," + mapData.centerZ
                    + "; target=" + nearest.get().getX() + "," + nearest.get().getZ()
                    + "; marker=" + marker + "; scale=" + mapData.scale + "; dimension=" + mapData.dimension
                    + "; targetDecoration=" + marker;
            DevilRpg.LOGGER.info("[STARTER_SETTLEMENT_PROBE] map OK: {}", lastMapSummary);
        } catch (RuntimeException error) {
            failure = "verifyMapGrant: " + error;
        }
    }

    private static BlockPos findLoreStone(ServerLevel level) {
        for (int y = spawn.getY() + 4; y >= spawn.getY() - 18; y--) {
            BlockPos pos = new BlockPos(spawn.getX(), y, spawn.getZ());
            BlockState state = level.getBlockState(pos);
            if (state.is(ModBlocks.LORE_STONE_BLOCK.get())) {
                return pos;
            }
        }
        return null;
    }

    private static List<ItemStack> mapStacks() {
        List<ItemStack> out = new ArrayList<>();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(Items.FILLED_MAP)) {
                out.add(stack);
            }
        }
        return out;
    }

    private static ItemStack findSettlementMap(List<ItemStack> stacks) {
        for (ItemStack stack : stacks) {
            if (stack.getHoverName().getString().contains("asentamiento militar")) {
                return stack;
            }
        }
        return null;
    }

    private static long currentPoints() {
        var exp = IGenericCapability.getUnwrappedPlayerCapability(player,
                com.chipoodle.devilrpg.capability.experience.PlayerExperienceCapability.INSTANCE);
        return exp == null ? -1L : exp.getUnspentPoints();
    }

    private static String lastStarterSummary = "";
    private static String lastMapSummary = "";

    private static void finish(String verdict, String detail) {
        if (done) {
            return;
        }
        done = true;
        String report = "STARTER_SETTLEMENT_RUNTIME " + verdict + "\n"
                + "mode=" + System.getProperty("devilrpg.starterSettlementProbe.mode", "normal") + "\n"
                + "detail=" + detail + "\n"
                + "armed=" + armed + "\n"
                + "spawn=" + spawn + "\n"
                + "starter=" + starter + "\n"
                + "waterFallback=" + waterFallback + "\n"
                + "starterSummary=" + lastStarterSummary + "\n"
                + "mapSummary=" + lastMapSummary + "\n"
                + "firstReadFlag=" + firstReadFlag + "\n"
                + "mapsAfterFirstRead=" + mapsAfterFirstRead + "\n"
                + "pointAfterFirstRead=" + pointAfterFirstRead + "\n";
        Path root = Path.of(System.getProperty("devilrpg.starterSettlementProbe.root", "build/tmp"));
        try {
            Files.createDirectories(root);
            Files.writeString(root.resolve("starter-settlement-probe-report.txt"), report, StandardCharsets.UTF_8);
        } catch (IOException error) {
            DevilRpg.LOGGER.error("[STARTER_SETTLEMENT_PROBE] failed writing report", error);
        }
        DevilRpg.LOGGER.info("[STARTER_SETTLEMENT_PROBE] RESULT {}\n{}", verdict, report);
    }
}
