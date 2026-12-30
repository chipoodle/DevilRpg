package com.chipoodle.devilrpg.skillsystem.skillinstance;

import com.chipoodle.devilrpg.blockentity.PlantLifetimePolicy;

/** Pure placement and lifetime rules for the optional SoulShieldVine shelter mode. */
public final class SoulShieldVineShelterPolicy {
    public static final int MINIMUM_DOME_RADIUS = 5;
    public static final long DURATION_TICKS = 12_000L; // 10 minutes at 20 TPS.
    public static final long COOLDOWN_DURATION_MILLIS = DURATION_TICKS * 50L;

    private SoulShieldVineShelterPolicy() {
    }

    /** Effective lifetime of a normal dome, or of its longer-lived shelter variant. */
    public static long domeLifetimeTicks(int domeSkillLevel, boolean shelterEnabled) {
        return shelterEnabled ? DURATION_TICKS : Math.max(1L, domeSkillLevel * 20L + 80L);
    }

    /** Cooldown duration in real milliseconds for the effective dome lifetime. */
    public static long cooldownDurationMillis(int domeSkillLevel, boolean shelterEnabled) {
        return domeLifetimeTicks(domeSkillLevel, shelterEnabled) * PlantLifetimePolicy.MILLIS_PER_TICK;
    }

    /** Persisted cooldown expiry uses the exact same duration as the created dome. */
    public static long cooldownExpiresAtMillis(long nowMillis, long durationTicks) {
        return nowMillis + Math.max(1L, durationTicks) * PlantLifetimePolicy.MILLIS_PER_TICK;
    }

    /** Backwards-compatible shelter-only overload. */
    public static long cooldownExpiresAtMillis(long nowMillis) {
        return cooldownExpiresAtMillis(nowMillis, DURATION_TICKS);
    }

    /** Dome shell and shelter furniture expire on the exact tick their shared cooldown ends. */
    public static boolean lifetimeExpired(long elapsedTicks, long durationTicks) {
        return elapsedTicks >= Math.max(1L, durationTicks);
    }

    public static boolean isCooldownReady(long nowMillis, long expiresAtMillis) {
        return nowMillis >= expiresAtMillis;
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
