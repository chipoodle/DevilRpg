package com.chipoodle.devilrpg.blockentity;


import com.chipoodle.devilrpg.init.ModEntityBlocks;
import com.chipoodle.devilrpg.init.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import org.jetbrains.annotations.NotNull;

import static com.chipoodle.devilrpg.block.ManaBerryBushBlock.AGE;
import static com.chipoodle.devilrpg.block.ManaBerryBushBlock.DECAY_STAGE;
import static com.chipoodle.devilrpg.block.ManaBerryBushBlock.LEVEL;

public class ManaBerryBlockEntity extends BlockEntity {

    public static final int TICK_FACTOR = 20;
    private Long timeOfCreation = null;
    private Long realTimeOfCreation = null;


    public ManaBerryBlockEntity(BlockPos pos, BlockState state) {
        super(ModEntityBlocks.MANA_BERRY_ENTITY_BLOCK.get(), pos, state);
    }

    public boolean tick(@NotNull BlockState state, @NotNull ServerLevel world, @NotNull BlockPos currentBlockPos, @NotNull RandomSource randomSource) {
        long gameNow = world.getGameTime();
        long realNow = System.currentTimeMillis();
        if (timeOfCreation == null) {
            timeOfCreation = gameNow;
            realTimeOfCreation = realNow;
        } else if (realTimeOfCreation == null) {
            realTimeOfCreation = PlantLifetimePolicy.baselineRealCreation(gameNow, timeOfCreation, realNow);
        }

        Integer currentAge = state.getValue(AGE);
        int skillLevel = state.getValue(LEVEL);
        int currentDecay = state.getValue(DECAY_STAGE);
        // Nivel 1: 195 ticks (9.75 s) -> 3 cosechas; nivel 20: 480 ticks (24 s) -> 8 cosechas.
        Integer duration = 180 + skillLevel * 15;
        /*boolean hasChildren = state.getValue(HAS_CHILDREN);*/

        //DevilRpg.LOGGER.info("-------->tick. Age {} ", currentAge);

        long timeElapsed = PlantLifetimePolicy.elapsedTicks(gameNow, timeOfCreation, realNow, realTimeOfCreation);
        int newDecayStage = PlantLifetimePolicy.decayStage(timeElapsed, duration); // 4 etapas de decadencia

        // Actualiza el estado de decadencia
        if (newDecayStage != currentDecay && newDecayStage <= 3) {
            state = state.setValue(DECAY_STAGE, newDecayStage);
            world.setBlockAndUpdate(currentBlockPos, state);
        }

        if (PlantLifetimePolicy.expired(timeElapsed, duration)) {
            world.destroyBlock(currentBlockPos, true);
            return false;
        }

        if (currentAge < 3 && newDecayStage < 4) {
            BlockState blockstate = state.setValue(AGE, currentAge + 1);
            world.setBlock(currentBlockPos, blockstate, 2);
            world.gameEvent(GameEvent.BLOCK_CHANGE, currentBlockPos, GameEvent.Context.of(blockstate));
        }
        if (currentAge == 3 && gameNow % 2 == 0) {
            Block.popResource(world, currentBlockPos, new ItemStack(ModItems.MANA_BERRY.get(), 1));
            BlockState blockstate = state.setValue(AGE, 1);
            world.setBlock(currentBlockPos, blockstate, 2);
            world.gameEvent(GameEvent.BLOCK_CHANGE, currentBlockPos, GameEvent.Context.of(blockstate));
            world.playSound(null, currentBlockPos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 0.8F + world.random.nextFloat() * 0.4F);
        }
        if (newDecayStage >= 4) {
            BlockState blockstate = state.setValue(AGE, 0);
            world.setBlock(currentBlockPos, blockstate, 2);
            world.gameEvent(GameEvent.BLOCK_CHANGE, currentBlockPos, GameEvent.Context.of(blockstate));
        }
        return true;
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (timeOfCreation != null) {
            tag.putLong(PlantLifetimePolicy.NBT_GAME_TIME, timeOfCreation);
        }
        if (realTimeOfCreation != null) {
            tag.putLong(PlantLifetimePolicy.NBT_REAL_TIME, realTimeOfCreation);
        }
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.timeOfCreation = tag.contains(PlantLifetimePolicy.NBT_GAME_TIME)
                ? tag.getLong(PlantLifetimePolicy.NBT_GAME_TIME) : null;
        this.realTimeOfCreation = tag.contains(PlantLifetimePolicy.NBT_REAL_TIME)
                ? tag.getLong(PlantLifetimePolicy.NBT_REAL_TIME) : null;
    }


}
