package com.chipoodle.devilrpg.world;

import com.chipoodle.devilrpg.DevilRpg;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.component.MapDecorations;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import java.util.Optional;

/**
 * Creates and grants the vanilla invocation map. The map is centered exactly on the nearest real
 * military settlement in the Overworld at zoom 4, so the settlement marker is always inside the
 * painted area even for structures at the edge of the starter annulus.
 */
public final class SettlementMapGrant {

    private static final String TARGET_DECORATION_KEY = "military_settlement";

    private SettlementMapGrant() {
    }

    public static void grantForFirstRead(ServerPlayer player, BlockPos invocationOrigin) {
        ServerLevel overworld = player.server.overworld();
        if (!StarterSettlementManager.structuresEnabled(overworld)) {
            DevilRpg.LOGGER.info("[SettlementMap] estructuras desactivadas en el mundo; no se entrega mapa");
            player.displayClientMessage(Component.literal(
                    "Las estructuras están desactivadas en este mundo: la piedra no puede señalar un asentamiento."), false);
            return;
        }
        StarterSettlementSavedData data = StarterSettlementSavedData.get(overworld);
        if (!data.isArmed() && !data.hasStarter()) {
            // Existing saves are explicitly outside this migration; new worlds are armed with the ritual.
            DevilRpg.LOGGER.debug("[SettlementMap] mundo sin asentamiento inicial armado; no se entrega mapa");
            return;
        }
        BlockPos anchor = data.getAnchor() != null ? data.getAnchor() : invocationOrigin;
        StarterSettlementManager.ensure(overworld, anchor);
        Optional<BlockPos> target = StarterSettlementManager.nearestSettlement(overworld, anchor);
        if (target.isEmpty()) {
            DevilRpg.LOGGER.error("[SettlementMap] no se encontró asentamiento con estructuras activas; no se entrega mapa");
            player.displayClientMessage(Component.literal(
                    "No se pudo localizar el asentamiento militar; se registrará el error para revisión."), false);
            return;
        }
        ItemStack map = createCenteredMap(overworld, target.get());
        if (!player.getInventory().add(map)) {
            player.drop(map, false);
        }
        player.inventoryMenu.broadcastChanges();
        player.displayClientMessage(Component.literal(
                "La piedra marca el asentamiento militar más cercano en tu mapa."), false);
    }

    private static ItemStack createCenteredMap(ServerLevel level, BlockPos target) {
        CompoundTag tag = new CompoundTag();
        tag.putString("dimension", Level.OVERWORLD.location().toString());
        tag.putInt("xCenter", target.getX());
        tag.putInt("zCenter", target.getZ());
        tag.putByte("scale", (byte) 4);
        tag.putByteArray("colors", new byte[16384]);
        tag.putBoolean("trackingPosition", true);
        tag.putBoolean("unlimitedTracking", true);
        tag.putBoolean("locked", false);
        tag.put("banners", new ListTag());
        tag.put("frames", new ListTag());
        MapItemSavedData mapData = MapItemSavedData.load(tag, level.registryAccess());
        MapId mapId = level.getFreeMapId();
        level.setMapData(mapId, mapData);
        ItemStack map = new ItemStack(Items.FILLED_MAP);
        map.set(DataComponents.MAP_ID, mapId);
        MapItem.renderBiomePreviewMap(level, map);
        MapItemSavedData.addTargetDecoration(map, target, TARGET_DECORATION_KEY, MapDecorationTypes.TARGET_X);
        boolean markerInside = map.getOrDefault(DataComponents.MAP_DECORATIONS, MapDecorations.EMPTY)
                .decorations().containsKey(TARGET_DECORATION_KEY);
        if (!markerInside) {
            throw new IllegalStateException("El mapa centrado no contiene el marcador del asentamiento");
        }
        map.set(DataComponents.CUSTOM_NAME,
                Component.literal("Mapa del asentamiento militar").withStyle(ChatFormatting.GOLD));
        return map;
    }
}
