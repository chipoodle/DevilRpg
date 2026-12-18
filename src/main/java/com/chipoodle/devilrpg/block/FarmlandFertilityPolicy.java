package com.chipoodle.devilrpg.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Reglas compartidas de fertilidad del suelo entre el Worker Wisp y Flora's Vigor (Blooming Sanctuary).
 *
 * “Fértil” = farmland con humedad; “infertil” = farmland seco o suelo que la azada vanilla puede labrar.
 * Para convertir se necesita agua a ≤4 bloques horizontales (mismo nivel o uno arriba) y al menos dos
 * vecinos fértiles ortogonales, o un vecino fértil horizontal (expansión de la parcela). Un cultivo
 * existente solo permite hidratar un farmland seco; nunca se convierte tierra con un cultivo encima.
 */
public final class FarmlandFertilityPolicy {
    private FarmlandFertilityPolicy() {
    }

    public static boolean isFertileFarmland(BlockState state) {
        return state.is(Blocks.FARMLAND) && state.getValue(FarmBlock.MOISTURE) > 0;
    }

    public static boolean isTillableSoil(BlockState state) {
        return state.is(Blocks.DIRT) || state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT_PATH)
                || state.is(Blocks.COARSE_DIRT) || state.is(Blocks.ROOTED_DIRT);
    }

    public static int countFertileNeighbors(ServerLevel level, BlockPos pos) {
        int count = 0;
        for (Direction dir : Direction.values()) {
            if (isFertileFarmland(level.getBlockState(pos.relative(dir)))) {
                count++;
            }
        }
        return count;
    }

    public static boolean hasHorizontalFertileNeighbor(ServerLevel level, BlockPos pos) {
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            if (isFertileFarmland(level.getBlockState(pos.relative(dir)))) {
                return true;
            }
        }
        return false;
    }

    public static boolean hasEnoughFertileNeighbors(ServerLevel level, BlockPos pos) {
        return countFertileNeighbors(level, pos) >= 2 || hasHorizontalFertileNeighbor(level, pos);
    }

    public static boolean isNearWater(ServerLevel level, BlockPos center) {
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                for (int dy = 0; dy <= 1; dy++) {
                    if (level.getFluidState(center.offset(dx, dy, dz)).is(FluidTags.WATER)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * @param allowUnderCrop true solo para Flora's Vigor: permite hidratar un farmland seco que ya
     *                       tiene un cultivo encima (sigue sin convertir tierra debajo de un cultivo).
     */
    public static boolean canFertilize(ServerLevel level, BlockPos pos, boolean allowUnderCrop) {
        BlockState state = level.getBlockState(pos);
        boolean dryFarmland = state.is(Blocks.FARMLAND) && state.getValue(FarmBlock.MOISTURE) == 0;
        boolean tillable = isTillableSoil(state);
        if (!dryFarmland && !tillable) {
            return false;
        }
        BlockState above = level.getBlockState(pos.above());
        if (!above.isAir() && !(allowUnderCrop && dryFarmland)) {
            return false;
        }
        return hasEnoughFertileNeighbors(level, pos) && isNearWater(level, pos);
    }

    /** Convierte el suelo a farmland hidratado (moisture=7). Devuelve true si cambió el bloque. */
    public static boolean fertilize(ServerLevel level, BlockPos pos, boolean allowUnderCrop) {
        if (!canFertilize(level, pos, allowUnderCrop)) {
            return false;
        }
        BlockState farmland = Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7);
        return level.setBlock(pos, farmland, 3);
    }
}
