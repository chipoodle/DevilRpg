package com.chipoodle.devilrpg.entity.nav;

/** Separates exact waypoint goals from the stricter movement contract of physical DROP recovery. */
public final class NavExactSearchTransitionPolicy {
    private NavExactSearchTransitionPolicy() {
    }

    public static boolean allows(NavRoute.Transition transition, int feetFrom, int feetTo,
            boolean exactRecoveryRules) {
        if (!exactRecoveryRules) {
            return true;
        }
        return switch (transition) {
            case WALK, STEP_UP, JUMP_UP -> true;
            case DROP -> feetFrom - feetTo == 1;
            case DOOR, BREAK, BRIDGE, BUILD -> false;
        };
    }
}
