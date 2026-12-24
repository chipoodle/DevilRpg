package com.chipoodle.devilrpg.skillsystem.skillinstance;

/** Pure timing rules for the werewolf absorption shield. */
public final class WerewolfBlockingPolicy {
    public static final int BASE_ABSORPTION_TICKS = 160;
    public static final int COOLDOWN_TICKS = 40;

    private WerewolfBlockingPolicy() {
    }

    public static int absorptionDurationTicks(int skillPoints) {
        return BASE_ABSORPTION_TICKS + Math.max(0, skillPoints);
    }
}
