package com.chipoodle.devilrpg.entity.nav;

/**
 * Bounded per-tick work slice for an incremental global navigation search.
 *
 * The default is large enough to finish useful frontier searches inside the
 * A2 final-progress window while remaining capped independently of the total
 * search budget and the shared nanosecond planner budget.
 */
public final class NavGlobalSearchSlicePolicy {
    public static final int MIN_EXPANSIONS_PER_TICK = 8;
    public static final int DEFAULT_EXPANSIONS_PER_TICK = 32;
    public static final int MAX_EXPANSIONS_PER_TICK = 64;

    private NavGlobalSearchSlicePolicy() {
    }

    public static int clamp(final int requested) {
        return Math.max(MIN_EXPANSIONS_PER_TICK,
                Math.min(MAX_EXPANSIONS_PER_TICK, requested));
    }
}
