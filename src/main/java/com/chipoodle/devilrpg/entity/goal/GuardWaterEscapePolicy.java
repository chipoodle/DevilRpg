package com.chipoodle.devilrpg.entity.goal;

/** Pure priority gate for starting or continuing a guard's bounded water recovery. */
public final class GuardWaterEscapePolicy {
    private GuardWaterEscapePolicy() {}

    /**
     * Water recovery must be allowed to start before the controller has observed its first water tick.
     * An exhausted episode does not receive priority again until its owner is supported by dry ground.
     */
    public static boolean shouldPrioritizeRescue(boolean inWater, boolean recoveryAvailable, boolean guard,
                                                 boolean baby) {
        // Survival recovery also overrides the villager's sleep state; a sleeping guard must not remain
        // submerged because the Brain or another Goal considers it bedtime.
        return inWater && recoveryAvailable && guard && !baby;
    }

    /** An episode may be reset only after its owner is supported by dry, solid ground. */
    public static boolean shouldResetEpisode(boolean inWater, boolean groundedOnDrySupport, boolean tracking) {
        return !inWater && groundedOnDrySupport && tracking;
    }
}
