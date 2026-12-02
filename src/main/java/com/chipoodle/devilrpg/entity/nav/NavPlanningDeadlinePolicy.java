package com.chipoodle.devilrpg.entity.nav;

/**
 * Retry policy for local planner wall-clock deadline aborts.
 *
 * A deadline is transient CPU contention, not evidence that the graph expansion
 * budget was exhausted. Permit two next-tick retries before falling back to the
 * established expansion-budget recovery path.
 */
public final class NavPlanningDeadlinePolicy {
    public static final int MAX_RETRIES = 2;

    private NavPlanningDeadlinePolicy() {
    }

    public static boolean shouldRetry(int retriesAlreadyUsed) {
        return retriesAlreadyUsed < MAX_RETRIES;
    }

    public static int nextRetryCount(int retriesAlreadyUsed) {
        return Math.min(MAX_RETRIES, Math.max(0, retriesAlreadyUsed) + 1);
    }
}
