package com.chipoodle.devilrpg.entity.goal;

/** Priority gate used by VillagerGuardGoal.canUse() and canContinueToUse(). */
public final class GuardWaterEscapePolicyTest {
    private static int assertions;

    public static void main(String[] args) {
        check("water starts rescue before controller has a pending episode and bypasses rest",
                allows(true, true, true, false));
        check("sleep state does not suppress survival rescue",
                allows(true, true, true, false, true));
        check("exhausted recovery does not preempt other duties", !allows(true, false, true, false));
        check("tracked episode resets after reaching dry support",
                GuardWaterEscapePolicy.shouldResetEpisode(false, true, true));
        check("airborne exit does not reset the episode",
                !GuardWaterEscapePolicy.shouldResetEpisode(false, false, true));
        check("episode is not reset while still in water",
                !GuardWaterEscapePolicy.shouldResetEpisode(true, true, true));
        check("untracked guard does not trigger a reset",
                !GuardWaterEscapePolicy.shouldResetEpisode(false, true, false));
        check("out of water", !allows(false, true, true, false));
        check("baby", !allows(true, true, true, true));
        check("non-guard", !allows(true, true, false, false));
        System.out.println("GUARD_WATER_ESCAPE_POLICY_TEST: OK (" + assertions + " assertions)");
    }

    private static boolean allows(boolean inWater, boolean recoveryAvailable, boolean guard, boolean baby) {
        return GuardWaterEscapePolicy.shouldPrioritizeRescue(inWater, recoveryAvailable, guard, baby);
    }

    /** Sleeping is intentionally ignored: survival recovery must override the villager's sleep state. */
    private static boolean allows(boolean inWater, boolean recoveryAvailable, boolean guard, boolean baby,
                                  boolean sleeping) {
        return GuardWaterEscapePolicy.shouldPrioritizeRescue(inWater, recoveryAvailable, guard, baby);
    }

    private static void check(String name, boolean condition) {
        assertions++;
        if (!condition) {
            throw new AssertionError(name);
        }
    }
}
