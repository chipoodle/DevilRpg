package com.chipoodle.devilrpg.guard.companion;

/**
 * Lifecycle states of a settlement guard in the companion layer. Codes are persisted as ints in
 * {@code DevilRpgCompaneroEstado} and in the server-wide registry; they must stay stable.
 *
 * <p>{@link #FALLEN_RESERVED} exists so the future resurrection decision can reserve the player
 * slot without a migration; nothing sets it yet. {@link #LOST} marks a record whose guard entity
 * is confirmed dead or gone; it frees the player slot because resurrection is not implemented.
 */
public final class CompanionState {
    /** Ordinary garrison guard; the state is implicit when no companion block exists. */
    public static final int GARRISON = 0;
    /** Recruited companion following an owner player. */
    public static final int COMPANION = 1;
    /** Reserved slot of a fallen companion (future resurrection; never set by current code). */
    public static final int FALLEN_RESERVED = 2;
    /** Record of a dead/gone guard; kept for audit, slot freed. */
    public static final int LOST = 3;

    private CompanionState() {
    }

    /** True when the state keeps the player's single companion slot occupied. */
    public static boolean occupiesPlayerSlot(int code) {
        return code == COMPANION || code == FALLEN_RESERVED;
    }

    public static boolean isValid(int code) {
        return code == GARRISON || code == COMPANION || code == FALLEN_RESERVED || code == LOST;
    }

    public static String name(int code) {
        return switch (code) {
            case GARRISON -> "garrison";
            case COMPANION -> "companion";
            case FALLEN_RESERVED -> "fallen_reserved";
            case LOST -> "lost";
            default -> "unknown(" + code + ")";
        };
    }
}
