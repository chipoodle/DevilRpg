package com.chipoodle.devilrpg.entity.nav;

/** Bounded retry policy for repeated stair scans that found no physically valid candidate. */
public final class NavStairRetryPolicy {
    public static final int NO_PROGRESS_RETRY_TICKS = 20;

    private NavStairRetryPolicy() {
    }

    public static boolean shouldAttempt(long now, long nextRetryAt, boolean contextChanged,
                                        boolean pendingStair, boolean cadenceActive) {
        return contextChanged || pendingStair || cadenceActive || now >= nextRetryAt;
    }

    public static long nextRetryAt(long now, StairBuildResult outcome,
                                   boolean pendingStair, int cooldownRemaining) {
        if (outcome == StairBuildResult.NO_PROGRESS && !pendingStair && cooldownRemaining <= 0) {
            return now + NO_PROGRESS_RETRY_TICKS;
        }
        return 0L;
    }
}
