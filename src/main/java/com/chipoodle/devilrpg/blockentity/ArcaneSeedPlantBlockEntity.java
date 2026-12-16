package com.chipoodle.devilrpg.blockentity;

import com.chipoodle.devilrpg.init.ModEntityBlocks;
import com.chipoodle.devilrpg.init.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import org.jetbrains.annotations.NotNull;

import static com.chipoodle.devilrpg.block.ArcaneSeedPlantBlock.*;

/**
 * Server-side growth, periodic seed production and seasonal decay for Arcane Seed Plant.
 * Timing deliberately matches ManaBerryBlockEntity.
 */
public class ArcaneSeedPlantBlockEntity extends BlockEntity {
    public static final int TICK_FACTOR = 20;
    private Long timeOfCreation;

    public ArcaneSeedPlantBlockEntity(BlockPos pos, BlockState state) {
        super(ModEntityBlocks.ARCANE_SEED_PLANT_ENTITY_BLOCK.get(), pos, state);
    }

    public boolean tick(@NotNull BlockState state,
                        @NotNull ServerLevel level,
                        @NotNull BlockPos pos,
                        @NotNull RandomSource random) {
        if (timeOfCreation == null) {
            timeOfCreation = level.getGameTime();
        }

        int age = state.getValue(AGE);
        int skillLevel = state.getValue(LEVEL);
        int currentDecay = state.getValue(DECAY_STAGE);
        int duration = skillLevel * TICK_FACTOR + 80;
        long elapsed = level.getGameTime() - timeOfCreation;
        int nextDecay = (int) ((elapsed * 4) / duration);

        if (nextDecay != currentDecay && nextDecay <= 3) {
            state = state.setValue(DECAY_STAGE, nextDecay);
            level.setBlockAndUpdate(pos, state);
        }

        if (timeOfCreation + duration < level.getGameTime()) {
            level.destroyBlock(pos, true);
            return false;
        }

        if (age < 3 && nextDecay < 4) {
            BlockState growing = state.setValue(AGE, age + 1);
            level.setBlock(pos, growing, 2);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(growing));
        }

        if (age == 3 && level.getGameTime() % 2 == 0) {
            popResource(level, pos, new ItemStack(ModItems.ARCANE_SEED.get(), 1));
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
}
