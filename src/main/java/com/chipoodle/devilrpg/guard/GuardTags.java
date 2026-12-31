package com.chipoodle.devilrpg.guard;

/**
 * Persistent NBT keys of the guard system. The strings are the historical ones written by
 * {@code VillageManager}; keeping them byte-for-byte preserves existing worlds.
 */
public final class GuardTags {
    public static final String GUARD = "DevilRpgGuardia";
    public static final String TYPE = "DevilRpgGuardiaTipo";
    public static final String POST = "DevilRpgGuardiaPuesto";
    public static final String RETURNING = "DevilRpgGuardiaRegresando";
    public static final String FOUNDING = "DevilRpgGuardiaFundadora";
    public static final String FOUNDING_VILLAGE = "DevilRpgGuardiaFundadoraAldea";
    public static final String KILLS = "DevilRpgGuardiaMatanzas";
    public static final String TRAINING = "DevilRpgGuardiaEntreno";
    /** One-time baseline loadout marker so arrows are never an infinite per-tick refill. */
    public static final String LOADOUT_GRANTED = "DevilRpgGuardiaDotacion";
    /** Persistent patrol home (feet block) so idle guards keep circling their own post. */
    public static final String HOME_X = "DevilRpgGuardiaHogarX";
    public static final String HOME_Y = "DevilRpgGuardiaHogarY";
    public static final String HOME_Z = "DevilRpgGuardiaHogarZ";

    private GuardTags() {
    }
}
