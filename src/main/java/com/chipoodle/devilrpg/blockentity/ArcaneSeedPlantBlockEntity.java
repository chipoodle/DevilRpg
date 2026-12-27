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

import static com.chipoodle.devilrpg.block.ArcaneSeedPlantBlock.AGE;
import static com.chipoodle.devilrpg.block.ArcaneSeedPlantBlock.DECAY_STAGE;
import static com.chipoodle.devilrpg.block.ArcaneSeedPlantBlock.LEVEL;

/**
 * Server-side growth, periodic seed production and seasonal decay for Arcane Seed Plant.
 * Timing deliberately matches ManaBerryBlockEntity.
 */
public class ArcaneSeedPlantBlockEntity extends BlockEntity {
    public static final int TICK_FACTOR = 20;
    private Long timeOfCreation;
    private Long realTimeOfCreation;

    public ArcaneSeedPlantBlockEntity(BlockPos pos, BlockState state) {
        super(ModEntityBlocks.ARCANE_SEED_PLANT_ENTITY_BLOCK.get(), pos, state);
    }

    public boolean tick(@NotNull BlockState state,
                        @NotNull ServerLevel level,
                        @NotNull BlockPos pos,
                        @NotNull RandomSource random) {
        long gameNow = level.getGameTime();
        long realNow = System.currentTimeMillis();
        if (timeOfCreation == null) {
            timeOfCreation = gameNow;
            realTimeOfCreation = realNow;
        } else if (realTimeOfCreation == null) {
            realTimeOfCreation = PlantLifetimePolicy.baselineRealCreation(gameNow, timeOfCreation, realNow);
        }

        int age = state.getValue(AGE);
        int skillLevel = state.getValue(LEVEL);
        int currentDecay = state.getValue(DECAY_STAGE);
        // Nivel 1: 195 ticks (9.75 s) -> 3 cosechas; nivel 20: 480 ticks (24 s) -> 8 cosechas.
        int duration = 180 + skillLevel * 15;
        long elapsed = PlantLifetimePolicy.elapsedTicks(gameNow, timeOfCreation, realNow, realTimeOfCreation);
        int nextDecay = PlantLifetimePolicy.decayStage(elapsed, duration);

        if (nextDecay != currentDecay && nextDecay <= 3) {
            state = state.setValue(DECAY_STAGE, nextDecay);
            level.setBlockAndUpdate(pos, state);
        }

        if (PlantLifetimePolicy.expired(elapsed, duration)) {
            level.destroyBlock(pos, true);
            return false;
        }

        if (age < 3 && nextDecay < 4) {
            BlockState growing = state.setValue(AGE, age + 1);
            level.setBlock(pos, growing, 2);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(growing));
        }

        if (age == 3 && gameNow % 2 == 0) {
            Block.popResource(level, pos, new ItemStack(ModItems.ARCANE_SEED.get(), 1));
            BlockState regrowing = state.setValue(AGE, 1);
            level.setBlock(pos, regrowing, 2);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(regrowing));
            level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES,
                    SoundSource.BLOCKS, 1.0F, 0.8F + level.random.nextFloat() * 0.4F);
        }

        if (nextDecay >= 4) {
            BlockState dormant = state.setValue(AGE, 0);
            level.setBlock(pos, dormant, 2);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(dormant));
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
