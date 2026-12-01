package com.chipoodle.devilrpg.entity.goal;

/** Pure continuation gate used by VillagerGuardGoal while a water episode is pending. */
public final class GuardWaterEscapePolicy {
    private GuardWaterEscapePolicy() {}

    public static boolean shouldKeepOwnerActive(boolean pendingEpisode, boolean inWater, boolean guard,
                                                boolean baby, boolean sleeping) {
        return pendingEpisode && inWater && guard && !baby && !sleeping;
    }
}
