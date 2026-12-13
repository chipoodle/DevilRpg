package com.chipoodle.devilrpg.entity.nav;

/**
 * Emergency ballistic leap for siege zombies when the bounded terrain actuators have no usable option.
 * The leap uses vanilla entity movement/fall physics; this policy only constrains when it is safe to start.
 */
public final class NavLeapPolicy {
    public static final double HORIZONTAL_SPEED = 0.58D;
    public static final double VERTICAL_SPEED = 0.68D;
    public static final double AIR_DRAG = 0.91D;
    public static final double GRAVITY = 0.08D;
    public static final double VERTICAL_DRAG = 0.98D;
    public static final double MAX_HORIZONTAL_DISTANCE = 5.25D;
    public static final double MIN_HORIZONTAL_DISTANCE = 1.75D;
    public static final int MAX_ASCENT = 2;
    public static final int MAX_DESCENT = 10;
    public static final double MAX_PREDICTED_FALL_DAMAGE = 10.0D;
    public static final double HEALTH_RESERVE = 16.0D;
    public static final int MAX_FLIGHT_TICKS = 36;
    public static final int COOLDOWN_TICKS = 100;
    public static final int MAX_ATTEMPTS_PER_MISSION = 4;
    public static final int MAX_AIRBORNE_TICKS = 40;

    private NavLeapPolicy() {
    }

    public static boolean mayStart(boolean alive, boolean grounded, boolean noTerrainActionAvailable,
                                   boolean cooldownReady, boolean loaded, boolean trajectoryClear,
                                   boolean landingSupported, boolean landingFits,
                                   double horizontalDistance, int verticalDelta,
                                   double health, double predictedFallDamage) {
        return alive && grounded && noTerrainActionAvailable && cooldownReady && loaded && trajectoryClear
                && landingSupported && landingFits
                && horizontalDistance >= MIN_HORIZONTAL_DISTANCE
                && horizontalDistance <= MAX_HORIZONTAL_DISTANCE
                && verticalDelta <= MAX_ASCENT && verticalDelta >= -MAX_DESCENT
                && predictedFallDamage >= 0.0D
                && predictedFallDamage <= MAX_PREDICTED_FALL_DAMAGE
                && health > predictedFallDamage + HEALTH_RESERVE;
    }

    /** Vanilla-style fall damage estimate: damage begins after three blocks of downward travel. */
    public static double predictedFallDamage(double apexHeight, double landingDelta) {
        return Math.max(0.0D, apexHeight - landingDelta - 3.0D);
    }

    /** Apex height for the configured initial vertical impulse under the same gravity/drag envelope. */
    public static double predictedApexHeight() {
        double velocity = VERTICAL_SPEED;
        double height = 0.0D;
        double apex = 0.0D;
        for (int tick = 0; tick < MAX_FLIGHT_TICKS && velocity > 0.0D; tick++) {
            height += velocity;
            apex = Math.max(apex, height);
            velocity = (velocity - GRAVITY) * VERTICAL_DRAG;
        }
        return apex;
    }
}
