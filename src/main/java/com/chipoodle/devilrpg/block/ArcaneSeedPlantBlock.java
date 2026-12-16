package com.chipoodle.devilrpg.block;

import com.mojang.serialization.MapCodec;
import com.chipoodle.devilrpg.blockentity.ArcaneSeedPlantBlockEntity;
import com.chipoodle.devilrpg.init.ModEntityBlocks;
import com.chipoodle.devilrpg.init.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Mana Berry's growth/harvest cycle, with Arcane Seeds as its only harvest.
 * The dropped item is a plain item and has no planting behavior.
 */
public class ArcaneSeedPlantBlock extends BushBlock implements EntityBlock {
    public static final MapCodec<ArcaneSeedPlantBlock> CODEC = simpleCodec(ArcaneSeedPlantBlock::new);

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
    public static final IntegerProperty LEVEL = IntegerProperty.create("arcane_seed_level", 0, 30);
    public static final IntegerProperty DECAY_STAGE = IntegerProperty.create("decay_stage", 0, 3);

    private static final VoxelShape SAPLING_SHAPE = Block.box(3.0D, 0.0D, 3.0D, 13.0D, 8.0D, 13.0D);
    private static final VoxelShape MID_GROWTH_SHAPE = Block.box(1.0D, 0.0D, 1.0D, 15.0D, 16.0D, 15.0D);

    public ArcaneSeedPlantBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(AGE, 0)
                .setValue(LEVEL, 0)
                .setValue(DECAY_STAGE, 0));
    }

    @Override
    public @NotNull ItemStack getCloneItemStack(@NotNull LevelReader level,
                                                @NotNull BlockPos pos,
                                                @NotNull BlockState state) {
        return new ItemStack(ModItems.ARCANE_SEED.get());
    }

    @Override
    public @NotNull VoxelShape getShape(BlockState state, @NotNull BlockGetter level,
                                        @NotNull BlockPos pos, @NotNull CollisionContext context) {
        if (state.getValue(AGE) == 0) {
            return SAPLING_SHAPE;
        }
        return state.getValue(AGE) < 3
                ? MID_GROWTH_SHAPE
                : super.getShape(state, level, pos, context);
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return state.getValue(AGE) < 3;
    }

    @Override
    public @NotNull ItemInteractionResult useItemOn(@NotNull ItemStack heldItem,
                                                     @NotNull BlockState state,
                                                     @NotNull Level level,
                                                     @NotNull BlockPos pos,
                                                     @NotNull Player player,
                                                     @NotNull InteractionHand hand,
                                                     @NotNull BlockHitResult hit) {
        int age = state.getValue(AGE);
        if (age < 3 && player.getItemInHand(hand).is(Items.BONE_MEAL)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (age > 1) {
            int seeds = 1 + level.random.nextInt(2) + (age == 3 ? 1 : 0);
            popResource(level, pos, new ItemStack(ModItems.ARCANE_SEED.get(), seeds));
            BlockState regrowing = state.setValue(AGE, 1);
            level.setBlock(pos, regrowing, 2);
            level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES,
                    SoundSource.BLOCKS, 1.0F, 0.8F + level.random.nextFloat() * 0.4F);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, regrowing));
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useItemOn(heldItem, state, level, pos, player, hand, hit);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE, LEVEL, DECAY_STAGE);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return ModEntityBlocks.ARCANE_SEED_PLANT_ENTITY_BLOCK.get().create(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,
                                                                  @NotNull BlockState state,
                                                                  @NotNull BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return (serverLevel, pos, blockState, blockEntity) -> {
            if (blockEntity instanceof ArcaneSeedPlantBlockEntity plant && serverLevel.getGameTime() % 20 == 0) {
                plant.tick(blockState, (ServerLevel) serverLevel, pos, serverLevel.getRandom());
            }
        };
    }
}
