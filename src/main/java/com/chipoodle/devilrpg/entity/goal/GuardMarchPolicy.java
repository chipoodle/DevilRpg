package com.chipoodle.devilrpg.entity.goal;

/**
 * Resolves a guard's effective assignment while a village march is active.
 *
 * <p>A scheduled march is not an active assault assignment when the guard lacks
 * required equipment or is travelling to the warehouse first.
 */
public final class GuardMarchPolicy {

    public enum Assignment {
        PATROL,
        WAREHOUSE,
        LAIR
    }

    private GuardMarchPolicy() {
    }

    /**
     * Keeps an already-established return assignment across temporary water recovery.
     * Water alone must not create a persistent return assignment for an otherwise healthy guard.
     */
    public static boolean shouldPreserveReturn(boolean returnAlreadyMarked,
                                               boolean waterRescuePriority,
                                               boolean outsideGuardTerrain,
                                               boolean patrolPostUnavailable) {
        return returnAlreadyMarked
                || (!waterRescuePriority && outsideGuardTerrain && patrolPostUnavailable);
    }

    public static Assignment resolve(boolean marchAvailable,
                                     boolean hasRequiredEquipment,
                                     boolean equipping,
                                     boolean returningToVillage,
                                     boolean inWater) {
        // Water recovery temporarily owns movement before warehouse or assault navigation.
        if (inWater) {
            return Assignment.PATROL;
        }
        // An equipped guard already executing the assault keeps that strategic mission.
        if (marchAvailable && hasRequiredEquipment && !equipping) {
            return Assignment.LAIR;
        }
        // A stranded guard must be recovered before a warehouse trip or an unexecutable march.
        if (returningToVillage) {
            return Assignment.PATROL;
        }
        if (equipping) {
            return Assignment.WAREHOUSE;
        }
        return Assignment.PATROL;
    }
}
