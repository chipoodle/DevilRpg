package com.chipoodle.devilrpg.block;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Suelos válidos para las plantas propias del mod (Mana Berry Bush / Arcane Seed Plant).
 *
 * Además del suelo vanilla (BlockTags.DIRT y farmland), el usuario pidió que puedan plantarse
 * en netherrack, soul sand y en las variantes de arena (sand, red sand, suspicious sand).
 */
public final class PlantSoilPolicy {
    private PlantSoilPolicy() {
    }

    public static boolean canPlantOn(BlockState soil) {
        return soil.is(BlockTags.DIRT)
                || soil.is(Blocks.FARMLAND)
                || soil.is(Blocks.NETHERRACK)
                || soil.is(Blocks.SOUL_SAND)
                || soil.is(BlockTags.SAND)
                || soil.is(Blocks.SUSPICIOUS_SAND);
    }
}
