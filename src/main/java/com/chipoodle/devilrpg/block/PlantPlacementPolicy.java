package com.chipoodle.devilrpg.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Resuelve la celda donde debe colocarse una planta propia al usar una skill.
 *
 * El jugador de pie sobre farmland (15/16 de alto) tiene blockPosition() en el propio bloque
 * de farmland; el bloque de al lado a esa misma Y es otro farmland, no aire. Por eso las skills
 * fallaban sobre una parcela. Si el bloque base es suelo plantable y el de encima está libre,
 * la planta debe ir ENCIMA del suelo (donde iría cualquier cultivo), no dentro del farmland.
 */
public final class PlantPlacementPolicy {
    private PlantPlacementPolicy() {
    }

    /** @return la celda de la planta, o null si la columna no permite colocar. */
    public static @Nullable BlockPos resolvePlantingTarget(Level level, BlockPos base) {
        BlockState state = level.getBlockState(base);
        if (state.isAir() || state.canBeReplaced()) {
            return base;
        }
        BlockPos above = base.above();
        BlockState aboveState = level.getBlockState(above);
        if (PlantSoilPolicy.canPlantOn(state) && (aboveState.isAir() || aboveState.canBeReplaced())) {
            return above;
        }
        return null;
    }
}
