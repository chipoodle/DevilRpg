package com.chipoodle.devilrpg.entity.nav;

import net.minecraft.core.BlockPos;

/** Preserves a temporary navigation objective while the same primary mission is re-submitted. */
public final class NavTacticalObjectivePolicy {
    private NavTacticalObjectivePolicy() {
    }

    public static boolean preserveTacticalObjective(final boolean tacticalActive, final boolean sameMission) {
        return tacticalActive && sameMission;
    }

    /**
     * The executor's {@code objective} is a mutable working waypoint, not the caller's requested
     * tactical destination. Re-sending the same request must not replace that waypoint or reset its route.
     */
    public static boolean isSameRequestedTarget(final boolean tacticalActive,
                                                final BlockPos currentTarget,
                                                final BlockPos requestedTarget) {
        return tacticalActive && currentTarget != null && currentTarget.equals(requestedTarget);
    }
}
