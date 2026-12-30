package com.chipoodle.devilrpg.blockentity;

import com.chipoodle.devilrpg.init.ModBlocks;
import com.chipoodle.devilrpg.init.ModEntityBlocks;
import com.chipoodle.devilrpg.skillsystem.skillinstance.SoulShieldVineShelterPolicy;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;

/**
 * Shared lifetime owner for the temporary furniture and glow-vine blocks created by one
 * SoulShieldVine shelter invocation.
 */
public class TemporaryShelterBlockEntity extends BlockEntity {
    private static final String INVOCATION_ID = "shelterInvocationId";
    private static final String GAME_CREATION = "shelterGameCreation";
    private static final String REAL_CREATION = "shelterRealCreation";
    private static final String DURATION = "shelterDuration";

    private UUID invocationId;
    private long gameCreation = Long.MIN_VALUE;
    private long realCreation = Long.MIN_VALUE;
    private long durationTicks = 12_000L;

    public TemporaryShelterBlockEntity(BlockPos pos, BlockState state) {
        super(ModEntityBlocks.TEMPORARY_SHELTER_ENTITY_BLOCK.get(), pos, state);
    }

    public void initializeLifetime(UUID invocationId, long gameCreation, long realCreation, long durationTicks) {
        this.invocationId = invocationId;
        this.gameCreation = gameCreation;
        this.realCreation = realCreation;
        this.durationTicks = Math.max(1L, durationTicks);
        setChanged();
    }

    public UUID getInvocationId() {
        return invocationId;
    }

    public long getGameCreation() {
        return gameCreation;
    }

    public long getRealCreation() {
        return realCreation;
    }

    public long getDurationTicks() {
        return durationTicks;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (invocationId != null) {
            tag.putUUID(INVOCATION_ID, invocationId);
        }
        if (gameCreation != Long.MIN_VALUE) {
            tag.putLong(GAME_CREATION, gameCreation);
        }
        if (realCreation != Long.MIN_VALUE) {
            tag.putLong(REAL_CREATION, realCreation);
        }
        tag.putLong(DURATION, durationTicks);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        invocationId = tag.hasUUID(INVOCATION_ID) ? tag.getUUID(INVOCATION_ID) : null;
        gameCreation = tag.contains(GAME_CREATION) ? tag.getLong(GAME_CREATION) : Long.MIN_VALUE;
        realCreation = tag.contains(REAL_CREATION) ? tag.getLong(REAL_CREATION) : Long.MIN_VALUE;
        durationTicks = tag.contains(DURATION) ? Math.max(1L, tag.getLong(DURATION)) : 12_000L;
    }

    public void tick(ServerLevel level) {
        if (isRemoved() || level.getBlockEntity(worldPosition) != this) {
            return;
        }

        long gameNow = level.getGameTime();
        long realNow = System.currentTimeMillis();
        if (gameCreation == Long.MIN_VALUE) {
            gameCreation = gameNow;
            realCreation = realNow;
            setChanged();
        } else if (realCreation == Long.MIN_VALUE) {
            realCreation = PlantLifetimePolicy.baselineRealCreation(gameNow, gameCreation, realNow);
            setChanged();
        }

        long elapsed = PlantLifetimePolicy.elapsedTicks(gameNow, gameCreation, realNow, realCreation);
        if (SoulShieldVineShelterPolicy.lifetimeExpired(elapsed, durationTicks)) {
            BlockState current = level.getBlockState(worldPosition);
            if (current.is(ModBlocks.SHELTER_CRAFTING_TABLE_BLOCK.get())
                    || current.is(ModBlocks.SHELTER_GLOW_VINE_BLOCK.get())
                    || current.is(ModBlocks.SHELTER_BED_BLOCK.get())) {
                // Remove only the block still owned by this BE. No drops are generated.
                level.setBlock(worldPosition, Blocks.AIR.defaultBlockState(), 3);
            }
        }
    }
}
