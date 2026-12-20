package com.chipoodle.devilrpg.world;

/** The C4 gate mirrors the user-approved acceptance contract; telemetry labels cannot weaken it. */
public final class A2C4AcceptancePolicy {
    public static final int MIN_ADULT_VILLAGERS_ALIVE = 16;
    public static final int MIN_ATTACKERS_REMOVED_FOR_RECOVERY = 4;

    private A2C4AcceptancePolicy() {
    }

    /**
     * A worker recovery gate is exact: every expected professional must still be alive,
     * resumed, and have its professional goal; deaths and unresolved workers are forbidden.
     */
    public static boolean workersRestored(int expected, int alive, int resumed,
                                          int deaths, int unresolved, int professionalGoals) {
        return expected > 0
                && alive == expected
                && resumed == expected
                && deaths == 0
                && unresolved == 0
                && professionalGoals == expected;
    }

    /**
     * Safe rest is a legitimate resumed state only when the professional goal remains installed,
     * the worker has a job site, is inside the audit radius, and there is no village attack or nearby monster.
     */
    public static boolean safeRestCountsAsResumed(boolean professionalGoalInstalled, boolean resting,
                                                  boolean underAttack, int nearbyMonsters,
                                                  boolean insideAuditRadius, boolean hasJobSite) {
        return professionalGoalInstalled && resting && !underAttack && nearbyMonsters == 0
                && insideAuditRadius && hasJobSite;
    }

    /** Horizontal Euclidean audit radius; the AABB used by callers is only a broad-phase query. */
    public static boolean insideAuditedRadius(double x, double z, double centerX, double centerZ,
                                              double radius) {
        if (!Double.isFinite(x) || !Double.isFinite(z)
                || !Double.isFinite(centerX) || !Double.isFinite(centerZ)
                || !Double.isFinite(radius) || radius < 0.0D) {
            return false;
        }
        return Math.hypot(x - centerX, z - centerZ) <= radius;
    }

    public static boolean accepted(boolean fixtureOk, int instrumentationFailures,
                                   boolean guardsFought, boolean workersRestored,
                                   boolean assignmentsClean, int adultVillagersAlive,
                                   int attackersRemovedForRecovery) {
        return fixtureOk
                && instrumentationFailures == 0
                && guardsFought
                && workersRestored
                && assignmentsClean
                && adultVillagersAlive >= MIN_ADULT_VILLAGERS_ALIVE
                && attackersRemovedForRecovery >= MIN_ATTACKERS_REMOVED_FOR_RECOVERY;
    }
}
