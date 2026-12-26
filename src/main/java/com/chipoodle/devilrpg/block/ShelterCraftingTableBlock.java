package com.chipoodle.devilrpg.block;

import com.chipoodle.devilrpg.blockentity.TemporaryShelterBlockEntity;
import com.chipoodle.devilrpg.init.ModBlocks;
import com.chipoodle.devilrpg.init.ModEntityBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.phys.BlockHitResult;
import com.chipoodle.devilrpg.entity.container.ShelterCraftingMenu;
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

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                                   BlockHitResult hit) {
        if (!level.isClientSide) {
            openCraftingMenu(level, pos, player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * Shared server-side opening path used by the block interaction and the unattended
     * integration probe. The probe therefore exercises the same MenuProvider factory.
     */
    public static void openCraftingMenu(Level level, BlockPos pos, Player player) {
        if (level.isClientSide || !level.getBlockState(pos).is(ModBlocks.SHELTER_CRAFTING_TABLE_BLOCK.get())) {
            return;
        }
        player.openMenu(new SimpleMenuProvider(
                (containerId, inventory, user) -> new ShelterCraftingMenu(
                        containerId, inventory, ContainerLevelAccess.create(level, pos)),
                Component.translatable("container.crafting")));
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
