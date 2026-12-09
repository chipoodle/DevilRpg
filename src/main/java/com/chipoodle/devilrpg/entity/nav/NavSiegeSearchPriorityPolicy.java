package com.chipoodle.devilrpg.entity.nav;

/**
 * Prevents a retained strategic siege search from being starved by repeated local-planner retries.
 */
public final class NavSiegeSearchPriorityPolicy {
    private NavSiegeSearchPriorityPolicy() {
    }

    public static boolean shouldAdvanceGlobalBeforeLocal(boolean siegeAttacker, boolean globalSearchPending) {
        return siegeAttacker && globalSearchPending;
    }
}
