package com.chipoodle.devilrpg.entity.nav;

public final class NavStairRetryPolicyTest {
    private static int assertions;

    public static void main(String[] args) {
        comprobar(!NavStairRetryPolicy.shouldAttempt(119L, 120L, false, false, false),
                "same unchanged stair context waits for bounded retry");
        comprobar(NavStairRetryPolicy.shouldAttempt(120L, 120L, false, false, false),
                "stair retry becomes eligible at its deadline");
        comprobar(NavStairRetryPolicy.shouldAttempt(110L, 120L, true, false, false),
                "position or mission change bypasses backoff");
        comprobar(NavStairRetryPolicy.shouldAttempt(110L, 120L, false, true, false),
                "pending verified stair is always checked for traversal");
        comprobar(NavStairRetryPolicy.shouldAttempt(110L, 120L, false, false, true),
                "active cadence is always advanced");
        comprobar(NavStairRetryPolicy.nextRetryAt(100L, StairBuildResult.NO_PROGRESS, false, 0)
                        == 100L + NavStairRetryPolicy.NO_PROGRESS_RETRY_TICKS,
                "NO_PROGRESS schedules one bounded retry");
        comprobar(NavStairRetryPolicy.nextRetryAt(100L, StairBuildResult.NO_PROGRESS, true, 0) == 0L,
                "pending stair does not receive no-progress backoff");
        comprobar(NavStairRetryPolicy.nextRetryAt(100L, StairBuildResult.NO_PROGRESS, false, 5) == 0L,
                "active cadence owns its own retry timing");
        comprobar(NavStairRetryPolicy.nextRetryAt(100L, StairBuildResult.ACCESS_CLEARED, false, 0) == 0L,
                "verified terrain change retries immediately");
        comprobar(NavStairRetryPolicy.nextRetryAt(100L, StairBuildResult.STAIR_PLACED, true, 0) == 0L,
                "verified stair placement is never throttled");
        System.out.println("NAV_STAIR_RETRY_POLICY_TEST: OK (" + assertions + " assertions)");
    }

    private static void comprobar(boolean condition, String description) {
        assertions++;
        if (!condition) throw new AssertionError(description);
    }
}
