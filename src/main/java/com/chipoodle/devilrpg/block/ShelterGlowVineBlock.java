package com.chipoodle.devilrpg.block;

import com.chipoodle.devilrpg.blockentity.TemporaryShelterBlockEntity;
import com.chipoodle.devilrpg.init.ModEntityBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.level.BlockGetter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Non-harvestable, luminous cave-vine decoration owned by a shelter invocation. */
public class ShelterGlowVineBlock extends Block implements EntityBlock {
    public static final MapCodec<ShelterGlowVineBlock> CODEC = simpleCodec(ShelterGlowVineBlock::new);
    private static final VoxelShape SHAPE = Block.box(5.0D, 0.0D, 5.0D, 11.0D, 16.0D, 11.0D);

    public ShelterGlowVineBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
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
