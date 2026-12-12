package com.chipoodle.devilrpg.entity;

/** Bounded multi-threat disengagement rule for siege attackers. */
public final class AttackerThreatPolicy {
    private AttackerThreatPolicy() {
    }

    public static int countNearbyThreats(final int adultVillagers, final int ironGolems) {
        return Math.max(0, adultVillagers) + Math.max(0, ironGolems);
    }

    public static boolean shouldDisengageFromGroup(final float health, final float maxHealth,
                                                   final int nearbyThreats, final double nearestDistance,
                                                   final int retreatsUsed, final long now,
                                                   final long lastRetreatTick) {
        return health > 0.0F && maxHealth > 0.0F
                && nearbyThreats >= 2
                && health < maxHealth * 0.95F
                && nearestDistance <= 8.0D
                && AttackerRetreatPolicy.canStartRetreat(retreatsUsed, now, lastRetreatTick);
    }

    /** A single iron golem can deal enough burst damage to make the 85% rule react too late. */
    public static boolean shouldDisengageFromHeavyThreat(final float health, final float maxHealth,
                                                         final boolean heavyThreat,
                                                         final double nearestDistance,
                                                         final int retreatsUsed, final long now,
                                                         final long lastRetreatTick) {
        return heavyThreat && health > 0.0F && maxHealth > 0.0F
                && health < maxHealth * 0.95F
                && nearestDistance <= 8.0D
                && AttackerRetreatPolicy.canStartRetreat(retreatsUsed, now, lastRetreatTick);
    }
}
