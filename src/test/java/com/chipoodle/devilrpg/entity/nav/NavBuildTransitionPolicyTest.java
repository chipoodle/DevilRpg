package com.chipoodle.devilrpg.entity.nav;

public final class NavBuildTransitionPolicyTest {
    public static void main(String[] args) {
        check("verified adjacent build feet cell can be nudged",
                NavBuildTransitionPolicy.shouldNudgeFeet(true, true, 1, true, true));
        check("verified flat diagonal build feet cell can be nudged",
                NavBuildTransitionPolicy.shouldNudgeFeet(true, true, 2, true, true));
        check("generic Manhattan distance three remains rejected",
                !NavBuildTransitionPolicy.shouldNudgeFeet(true, true, 3, true, true));
        check("exact one-up 3D corner can be nudged",
                NavBuildTransitionPolicy.shouldNudgeFeet(true, true, 1, 1, 1, true, true));
        check("three-block horizontal separation remains rejected",
                !NavBuildTransitionPolicy.shouldNudgeFeet(true, true, 3, 0, 0, true, true));
        check("two horizontal plus one vertical is not the exact corner exception",
                !NavBuildTransitionPolicy.shouldNudgeFeet(true, true, 2, 1, 0, true, true));
        check("unverified placement cannot use the corner nudge",
                !NavBuildTransitionPolicy.shouldNudgeFeet(false, true, 1, 1, 1, true, true));
        check("active navigation cannot use the corner nudge",
                !NavBuildTransitionPolicy.shouldNudgeFeet(true, false, 1, 1, 1, true, true));
        check("body must fit in target feet cell",
                !NavBuildTransitionPolicy.shouldNudgeFeet(true, true, 1, 1, 1, false, true));
        check("target feet cell must have support",
                !NavBuildTransitionPolicy.shouldNudgeFeet(true, true, 1, 1, 1, true, false));
        System.out.println("NAV_BUILD_TRANSITION_POLICY_TEST: OK (10 assertions)");
    }

    private static void check(String description, boolean condition) {
        if (!condition) throw new AssertionError(description);
    }
}
