package com.chipoodle.devilrpg.blockentity;

import com.chipoodle.devilrpg.init.ModEntityBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Non-authoritative anchor metadata; integrity lives in VillageSavedData. */
public final class VillageCoreBlockEntity extends BlockEntity {
    private int villageIndex = -1;
    private BlockPos basePos;

    public VillageCoreBlockEntity(BlockPos pos, BlockState state) {
        super(ModEntityBlocks.VILLAGE_CORE_ENTITY_BLOCK.get(), pos, state);
        this.basePos = pos.immutable();
    }

    public int getVillageIndex() { return villageIndex; }
    public BlockPos getBasePos() { return basePos; }

    public void setVillageReference(int index, BlockPos base) {
        villageIndex = Math.max(-1, index);
        basePos = base == null ? worldPosition.immutable() : base.immutable();
        setChanged();
    }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        villageIndex = tag.contains("VillageIndex") ? tag.getInt("VillageIndex") : -1;
        basePos = tag.contains("BasePos") ? BlockPos.of(tag.getLong("BasePos")) : worldPosition.immutable();
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("VillageIndex", villageIndex);
        tag.putLong("BasePos", basePos.asLong());
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
