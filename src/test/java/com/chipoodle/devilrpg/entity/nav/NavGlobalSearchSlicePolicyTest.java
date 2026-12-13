package com.chipoodle.devilrpg.entity.nav;

public final class NavGlobalSearchSlicePolicyTest {
    public static void main(String[] args) {
        check("default slice is 32", NavGlobalSearchSlicePolicy.DEFAULT_EXPANSIONS_PER_TICK == 32);
        check("minimum request clamps to 8", NavGlobalSearchSlicePolicy.clamp(1) == 8);
        check("8 remains 8", NavGlobalSearchSlicePolicy.clamp(8) == 8);
        check("16 remains 16", NavGlobalSearchSlicePolicy.clamp(16) == 16);
        check("32 remains 32", NavGlobalSearchSlicePolicy.clamp(32) == 32);
        check("64 remains 64", NavGlobalSearchSlicePolicy.clamp(64) == 64);
        check("oversized request clamps to 64", NavGlobalSearchSlicePolicy.clamp(256) == 64);
        System.out.println("NAV_GLOBAL_SEARCH_SLICE_POLICY_TEST: OK (7 assertions)");
    }

    private static void check(String description, boolean condition) {
        if (!condition) throw new AssertionError(description);
    }
}
