package com.chipoodle.devilrpg.entity.nav;

import java.util.UUID;

public final class NavPlanningTickBudgetTest {
    private static int assertions;

    public static void main(String[] args) {
        NavPlanningTickBudget.resetForTests();
        UUID first = UUID.fromString("00000000-0000-0000-0000-000000000000");
        UUID second = UUID.fromString("00000000-0000-0000-0000-000000000001");

        // Register both owners in one tick; the next tick snapshots a stable eligible set.
        NavPlanningTickBudget.acquire(first, 99L);
        NavPlanningTickBudget.acquire(second, 99L);
        long firstSlice = NavPlanningTickBudget.acquire(first, 100L);
        comprobar(firstSlice > 0L && firstSlice <= NavPlanningTickBudget.MAX_EXECUTOR_SLICE_NANOS,
                "registered executor receives bounded slice");
        NavPlanningTickBudget.complete(first, 100L, firstSlice / 2L);
        comprobar(NavPlanningTickBudget.acquire(first, 100L) == 0L,
                "executor receives at most one slice per tick");

        long secondSlice = NavPlanningTickBudget.acquire(second, 100L);
        comprobar(secondSlice > 0L, "second registered UUID can use remaining global budget");
        NavPlanningTickBudget.complete(second, 100L, secondSlice);
        comprobar(NavPlanningTickBudget.remainingForTests() < NavPlanningTickBudget.GLOBAL_BUDGET_NANOS,
                "actual elapsed time is charged to global budget");

        long nextTickSlice = NavPlanningTickBudget.acquire(first, 101L);
        comprobar(nextTickSlice > 0L, "budget resets on next game tick");
        comprobar(nextTickSlice <= NavPlanningTickBudget.MAX_EXECUTOR_SLICE_NANOS,
                "next-tick slice remains bounded");

        NavPlanningTickBudget.resetForTests();
        NavPlanningTickBudget.acquire(first, 500L);
        NavPlanningTickBudget.acquire(second, 500L);
        long restartedServerSlice = NavPlanningTickBudget.acquire(first, 0L);
        comprobar(restartedServerSlice > 0L,
                "server tick counter reset starts a fresh coordinator epoch");
        NavPlanningTickBudget.complete(first, 0L, restartedServerSlice);
        comprobar(NavPlanningTickBudget.acquire(second, 1L) == 0L,
                "owners from the previous server epoch are not retained");

        NavPlanningTickBudget.resetForTests();
        for (int i = 0; i < 20; i++) {
            NavPlanningTickBudget.acquire(new UUID(0L, i), 199L);
        }
        long maximum = 0L;
        for (int i = 0; i < 20; i++) {
            UUID owner = new UUID(0L, i);
            long slice = NavPlanningTickBudget.acquire(owner, 200L);
            if (slice > 0L) {
                maximum += slice;
                NavPlanningTickBudget.complete(owner, 200L, slice);
            }
        }
        comprobar(NavPlanningTickBudget.servedCountForTests() == NavPlanningTickBudget.MAX_EXECUTORS_PER_TICK,
                "hard cap grants at most 17 distinct owners per tick");
        comprobar(maximum <= NavPlanningTickBudget.GLOBAL_BUDGET_NANOS,
                "grants never exceed global per-tick budget");
        // A small raid must use the fixed 6ms global budget instead of leaving it idle
        // behind the former fixed 350us per-owner ceiling.
        NavPlanningTickBudget.resetForTests();
        UUID[] smallRaid = new UUID[8];
        for (int i = 0; i < smallRaid.length; i++) {
            smallRaid[i] = new UUID(1L, i);
            NavPlanningTickBudget.acquire(smallRaid[i], 300L);
        }
        long allocated = 0L;
        long expectedShare = NavPlanningTickBudget.GLOBAL_BUDGET_NANOS / smallRaid.length;
        for (UUID owner : smallRaid) {
            long slice = NavPlanningTickBudget.acquire(owner, 301L);
            comprobar(slice == expectedShare, "8 active owners receive an equal adaptive share");
            allocated += slice;
            NavPlanningTickBudget.complete(owner, 301L, slice);
        }
        comprobar(allocated == NavPlanningTickBudget.GLOBAL_BUDGET_NANOS,
                "8-owner raid can consume the complete fixed global budget");
        System.out.println("NAV_PLANNING_TICK_BUDGET_TEST: " + assertions + " assertions");
    }

    private static void comprobar(boolean condition, String description) {
        assertions++;
        if (!condition) throw new AssertionError(description);
    }
}
