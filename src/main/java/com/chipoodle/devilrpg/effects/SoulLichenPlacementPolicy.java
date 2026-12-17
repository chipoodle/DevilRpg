package com.chipoodle.devilrpg.effects;

import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

/**
 * Evita que el liquen que brota al morir un enemigo con el pasivo del hongo se coloque en la
 * posición del cadáver/mushroom o justo encima de él. En ese caso el hongo ocupa esa posición;
 * el liquen debe buscar solo alrededor, a ras del suelo.
 */
public final class SoulLichenPlacementPolicy {
    private SoulLichenPlacementPolicy() {
    }

    public static boolean shouldSkip(BlockPos candidate, @Nullable BlockPos mushroomPos) {
        if (mushroomPos == null) {
            return false;
        }
        return candidate.equals(mushroomPos) || candidate.equals(mushroomPos.above());
    }
}
