package com.chipoodle.devilrpg.entity.nav;

/**
 * Bounded physical recovery for mobs whose DROP take-off search is waiting for onGround.
 * A short downward collision probe distinguishes a nearby solid landing from open air.
 */
public final class NavDropGroundingPolicy {
    public static final double PROBE_DISTANCE = 0.40D;
    public static final double MAX_VERTICAL_SPEED = 0.01D;
    public static final double NUDGE_VELOCITY = -0.08D;
    public static final long STABLE_TICKS_REQUIRED = 20L;

    private NavDropGroundingPolicy() {
    }

    /** MoveControl must target the support plane, not preserve an airborne fractional Y. */
    public static double groundingTargetY(final int feetBlockY) {
        return feetBlockY;
    }

    /** The impulse is applied after vanilla AI/move control so their tick cannot overwrite it. */
    public static boolean shouldApplyDeferredNudge(boolean pending, boolean alive,
                                                   boolean grounded, boolean sameTick,
                                                   boolean navigationOwnsMovement) {
        return pending && alive && !grounded && sameTick && navigationOwnsMovement;
    }

    public static boolean shouldNudge(boolean grounded, boolean feetValid, boolean supported,
                                      boolean fits, boolean inFluid, boolean downwardCollision,
                                      boolean verticalVelocityStable, long stableTicks) {
        return !grounded && feetValid && supported && fits && !inFluid && downwardCollision
                && verticalVelocityStable && stableTicks >= STABLE_TICKS_REQUIRED;
    }
}
