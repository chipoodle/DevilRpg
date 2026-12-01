package com.chipoodle.devilrpg.entity.goal;

/** Policy gate called directly by VillagerGuardGoal.canContinueToUse(). */
public final class GuardWaterEscapePolicyTest {
    private static int assertions;

    public static void main(String[] args) {
        check("pending episode + water + awake adult guard", allows(true, true, true, false, false));
        check("no pending episode", !allows(false, true, true, false, false));
        check("out of water", !allows(true, false, true, false, false));
        check("exhausted episode", !allows(false, true, true, false, false));
        check("baby", !allows(true, true, true, true, false));
        check("non-guard", !allows(true, true, false, false, false));
        check("sleeping", !allows(true, true, true, false, true));
        System.out.println("GUARD_WATER_ESCAPE_POLICY_TEST: OK (" + assertions + " assertions)");
    }

    private static boolean allows(boolean pending, boolean inWater, boolean guard, boolean baby, boolean sleeping) {
        return GuardWaterEscapePolicy.shouldKeepOwnerActive(pending, inWater, guard, baby, sleeping);
    }

    private static void check(String name, boolean condition) {
        assertions++;
        if (!condition) {
            throw new AssertionError(name);
        }
    }
}
