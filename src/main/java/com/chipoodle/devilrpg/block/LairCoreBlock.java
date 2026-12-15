package com.chipoodle.devilrpg.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

/**
 * Legacy lair core. Lairs are retired from the active game; old cores remain as inert physical
 * remnants and no longer notify any lair manager when broken.
 */
public class LairCoreBlock extends Block {

    public LairCoreBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void onRemove(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos,
                         @NotNull BlockState newState, boolean movedByPiston) {
        // Retired: no lair manager callback.
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
