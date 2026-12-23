package com.chipoodle.devilrpg.block;

import com.chipoodle.devilrpg.blockentity.TemporaryShelterBlockEntity;
import com.chipoodle.devilrpg.init.ModEntityBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CraftingTableBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class ShelterCraftingTableBlock extends CraftingTableBlock implements EntityBlock {
    public static final MapCodec<ShelterCraftingTableBlock> CODEC = simpleCodec(ShelterCraftingTableBlock::new);

    public ShelterCraftingTableBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<? extends CraftingTableBlock> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return ModEntityBlocks.TEMPORARY_SHELTER_ENTITY_BLOCK.get().create(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, @NotNull BlockState state,
                                                                  @NotNull BlockEntityType<T> type) {
        if (level.isClientSide || type != ModEntityBlocks.TEMPORARY_SHELTER_ENTITY_BLOCK.get()) {
            return null;
        }
        return (tickLevel, pos, blockState, blockEntity) -> {
            if (blockEntity instanceof TemporaryShelterBlockEntity shelter
                    && tickLevel instanceof ServerLevel serverLevel
                    && serverLevel.getGameTime() % 3L == 0L) {
                shelter.tick(serverLevel);
            }
        };
    }
}
