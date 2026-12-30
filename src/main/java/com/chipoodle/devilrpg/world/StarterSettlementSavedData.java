package com.chipoodle.devilrpg.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Persistent Overworld state for the guaranteed starter military settlement.
 *
 * <p>Only new worlds are armed (when their initial ritual is created). An armed world without a
 * recorded center is still pending and must be retried; a recorded center is the authoritative
 * position used by the invocation map and is never regenerated.
 */
public final class StarterSettlementSavedData extends SavedData {

    private static final String FILE_ID = "devilrpg_starter_settlement";

    private boolean armed;
    private BlockPos anchor;
    private BlockPos center;
    private boolean waterFallback;

    public static StarterSettlementSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(StarterSettlementSavedData::new, StarterSettlementSavedData::load),
                FILE_ID);
    }

    public static StarterSettlementSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        StarterSettlementSavedData data = new StarterSettlementSavedData();
        data.armed = tag.getBoolean("Armed");
        if (tag.contains("Anchor")) {
            data.anchor = NbtUtils.readBlockPos(tag, "Anchor").orElse(null);
        }
        if (tag.contains("Center")) {
            data.center = NbtUtils.readBlockPos(tag, "Center").orElse(null);
        }
        data.waterFallback = tag.getBoolean("WaterFallback");
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putBoolean("Armed", armed);
        if (anchor != null) {
            tag.put("Anchor", NbtUtils.writeBlockPos(anchor));
        }
        if (center != null) {
            tag.put("Center", NbtUtils.writeBlockPos(center));
        }
        tag.putBoolean("WaterFallback", waterFallback);
        return tag;
    }

    public boolean isArmed() {
        return armed;
    }

    public BlockPos getAnchor() {
        return anchor;
    }

    public BlockPos getCenter() {
        return center;
    }

    public boolean hasStarter() {
        return center != null;
    }

    public boolean isWaterFallback() {
        return waterFallback;
    }

    /** Marks a fresh world as eligible and remembers its invocation anchor. Idempotent. */
    public void arm(BlockPos invocationAnchor) {
        if (invocationAnchor == null) {
            return;
        }
        BlockPos immutable = invocationAnchor.immutable();
        boolean changed = false;
        if (!armed) {
            armed = true;
            changed = true;
        }
        if (!immutable.equals(anchor)) {
            anchor = immutable;
            changed = true;
        }
        if (changed) {
            setDirty();
        }
    }

    /** Records a successfully materialized starter. Idempotent; never moves a recorded starter. */
    public void setStarter(BlockPos starterCenter, boolean usedWaterFallback) {
        if (starterCenter == null || center != null) {
            return;
        }
        center = starterCenter.immutable();
        waterFallback = usedWaterFallback;
        setDirty();
    }
}
