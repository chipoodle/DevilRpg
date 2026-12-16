package com.chipoodle.devilrpg.skillsystem;

import java.util.List;
import java.util.function.Predicate;

/**
 * Shared selection rule for plant skills:
 * Arcane Seeds are preferred, while the existing vanilla seed order remains the fallback.
 */
public final class PlantSeedConsumptionPolicy {
    private PlantSeedConsumptionPolicy() {
    }

    public static <T> T firstAvailable(boolean allowArcaneSeed,
                                       T arcaneSeed,
                                       List<T> vanillaSeeds,
                                       Predicate<T> isAvailable) {
        if (allowArcaneSeed && arcaneSeed != null && isAvailable.test(arcaneSeed)) {
            return arcaneSeed;
        }
        for (T seed : vanillaSeeds) {
            if (seed != null && isAvailable.test(seed)) {
                return seed;
            }
        }
        return null;
    }
}
