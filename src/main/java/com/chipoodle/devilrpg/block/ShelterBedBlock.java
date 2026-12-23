package com.chipoodle.devilrpg.block;

import com.chipoodle.devilrpg.blockentity.TemporaryShelterBlockEntity;
import com.chipoodle.devilrpg.init.ModEntityBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Vanilla bed interaction and state behavior, with unsafe dimension use disabled.
 * Its own block models render the bed because its lifetime BlockEntity is not BedBlockEntity.
 * Both bed halves carry a lifetime BE so the pair is removed with its shelter.
 */
public class ShelterBedBlock extends BedBlock implements EntityBlock {
    public static final MapCodec<ShelterBedBlock> CODEC = simpleCodec(ShelterBedBlock::new);

    public ShelterBedBlock(Properties properties) {
        super(DyeColor.GREEN, properties);
    }

    @Override
    @SuppressWarnings("unchecked")
    public MapCodec<BedBlock> codec() {
        return (MapCodec<BedBlock>) (MapCodec<?>) CODEC;
    }

    @Override
    public net.minecraft.world.level.block.RenderShape getRenderShape(BlockState state) {
        // BedBlock vanilla usa un renderer de BlockEntity. Este bloque temporal usa modelos de cama
        // propios para conservar su BlockEntity de expiración sin duplicar el renderer vanilla.
        return net.minecraft.world.level.block.RenderShape.MODEL;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.dimensionType().bedWorks()) {
            // Vanilla would explode the bed in dimensions where sleeping is forbidden.
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useWithoutItem(state, level, pos, player, hitResult);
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
