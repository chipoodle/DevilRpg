package com.chipoodle.devilrpg.entity.nav;

import java.util.Collection;
import java.util.List;
import net.minecraft.core.BlockPos;

/** Route-scoped A->B->A oscillation window evaluation. */
public final class NavOscillationPolicy {
    private static final int MIN_WINDOW_SIZE = 8;
    private static final int MIN_OCCURRENCES = 3;

    private NavOscillationPolicy() {
    }

    public record Evaluation(boolean oscillating, int currentCellOccurrences) {
    }

    /**
     * Seeds a fresh movement history at the physical start of an accepted route. Prior route
     * oscillation must not abort a newly accepted route before that route has had a chance to move.
     */
    public static List<BlockPos> seedNewRoute(BlockPos physicalStart) {
        return physicalStart == null ? List.of() : List.of(physicalStart.immutable());
    }

    /**
     * Evaluates the number of times the most recently observed cell appears in the current
     * route-scoped window. The caller is responsible for bounding the window.
     */
    public static Evaluation evaluate(Collection<BlockPos> recentCells) {
        if (recentCells == null || recentCells.isEmpty()) {
            return new Evaluation(false, 0);
        }
        BlockPos current = null;
        for (BlockPos cell : recentCells) {
            current = cell;
        }
        if (current == null) {
            return new Evaluation(false, 0);
        }
        int occurrences = 0;
        for (BlockPos cell : recentCells) {
            if (current.equals(cell)) {
                occurrences++;
            }
        }
        return new Evaluation(recentCells.size() >= MIN_WINDOW_SIZE
                && occurrences >= MIN_OCCURRENCES, occurrences);
    }
}
