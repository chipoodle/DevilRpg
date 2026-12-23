package com.chipoodle.devilrpg.skillsystem.skillinstance;

/** Pure placement and lifetime rules for the optional SoulShieldVine shelter mode. */
public final class SoulShieldVineShelterPolicy {
    public static final int MINIMUM_DOME_RADIUS = 5;
    public static final long DURATION_TICKS = 12_000L; // Half a Minecraft day.

    private SoulShieldVineShelterPolicy() {
    }

    public static int effectiveRadius(int configuredRadius) {
        return Math.max(configuredRadius, MINIMUM_DOME_RADIUS);
    }

    /**
     * The dome is a hollow shell whose interior uses the same inner-radius ratio as the shell
     * generator. Furniture is accepted only when its block position remains strictly inside it.
     */
    public static boolean isInteriorOffset(int x, int y, int z, int radius) {
        double distanceSquared = (double) x * x + (double) y * y + (double) z * z;
        return distanceSquared < (radius * radius) / 2.1D;
    }

    /** Same hollow-sphere boundary used by the existing SoulShieldVine dome generator. */
    public static boolean isShellOffset(int x, int y, int z, int radius) {
        double distanceSquared = (double) x * x + (double) y * y + (double) z * z;
        double radiusSquared = (double) radius * radius;
        return distanceSquared <= radiusSquared && distanceSquared >= radiusSquared / 2.1D;
    }
}
