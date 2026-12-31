package com.chipoodle.devilrpg.guard.companion;

/**
 * Companion specialization chosen at recruitment (design section 9). The class is a separate
 * persisted datum: the historical guard role integer (DevilRpgGuardiaTipo, espadachin/arquero)
 * is never overwritten to represent guerrero/arquero/mago. No multiclass in the first version
 * and no respec until the pending product decision is resolved.
 */
public final class CompanionSpecialization {
    /** Not chosen yet (garrison guards and records created before the choice). */
    public static final int NONE = 0;
    /** Frontline protector: durability, position and cooldowns; no mana, no ammunition. */
    public static final int GUERRERO = 1;
    /** Ranged sustained damage, accuracy and target selection; depends on ammunition. */
    public static final int ARQUERO = 2;
    /** Explosive magic damage, temporal control and defense; personal mana reserve. */
    public static final int MAGO = 3;

    private CompanionSpecialization() {
    }

    public static boolean isValid(int code) {
        return code >= NONE && code <= MAGO;
    }

    /** True for the three player choices offered at recruitment. */
    public static boolean isChoice(int code) {
        return code == GUERRERO || code == ARQUERO || code == MAGO;
    }

    public static String name(int code) {
        return switch (code) {
            case NONE -> "none";
            case GUERRERO -> "guerrero";
            case ARQUERO -> "arquero";
            case MAGO -> "mago";
            default -> "unknown(" + code + ")";
        };
    }

    /** Stable Spanish display label for screens and server messages. */
    public static String displayName(int code) {
        return switch (code) {
            case NONE -> "Ninguna";
            case GUERRERO -> "Guerrero";
            case ARQUERO -> "Arquero";
            case MAGO -> "Mago";
            default -> "Desconocida";
        };
    }
}
