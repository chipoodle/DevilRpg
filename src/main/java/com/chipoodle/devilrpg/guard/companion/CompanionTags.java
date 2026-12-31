package com.chipoodle.devilrpg.guard.companion;

/**
 * Persistent NBT keys of the guard-companion layer (Fase 2-5 del contrato de asentamientos
 * militares). These keys are new and versioned; the historical guard keys (DevilRpgGuardia*)
 * are never overwritten or reinterpreted, so legacy garrison guards and old worlds keep loading.
 */
public final class CompanionTags {
    /** Schema version of the companion record; bump only with a migration path. */
    public static final int SCHEMA_VERSION = 1;
    /** Global schema marker of the companion block on the entity. */
    public static final String SCHEMA = "DevilRpgCompaneroEsquema";
    /** Owner player UUID (string form) of the recruited companion. */
    public static final String OWNER = "DevilRpgCompaneroDueno";
    /** {@link CompanionState} code of the companion. */
    public static final String STATE = "DevilRpgCompaneroEstado";
    /** {@link CompanionSpecialization} code chosen at recruitment; never overwrites DevilRpgGuardiaTipo. */
    public static final String SPECIALIZATION = "DevilRpgCompaneroEspec";
    /** Persisted initial strength (rolled once, never re-rolled). */
    public static final String STRENGTH = "DevilRpgCompaneroFuerza";
    /** Persisted initial dexterity (rolled once, never re-rolled). */
    public static final String DEXTERITY = "DevilRpgCompaneroDestreza";
    /** Persisted initial intellect (rolled once, never re-rolled). */
    public static final String INTELLECT = "DevilRpgCompaneroInteligencia";
    /** Accumulated combat experience; only real combat grants it. */
    public static final String XP = "DevilRpgCompaneroExperiencia";
    /** Unspent attribute points available to the owner. */
    public static final String ATTRIBUTE_POINTS = "DevilRpgCompaneroPuntos";
    /** Chosen skill per milestone: compound keyed by milestone level, value = skill code. */
    public static final String SKILL_CHOICES = "DevilRpgCompaneroElecciones";
    /** Server-side skill cooldown expiries: compound keyed by skill code, value = expiry tick. */
    public static final String COOLDOWNS = "DevilRpgCompaneroEnfriamientos";
    /** X of the settlement origin/post recorded at recruitment (world coordinates). */
    public static final String ORIGIN_X = "DevilRpgCompaneroOrigenX";
    /** Y of the settlement origin/post recorded at recruitment (world coordinates). */
    public static final String ORIGIN_Y = "DevilRpgCompaneroOrigenY";
    /** Z of the settlement origin/post recorded at recruitment (world coordinates). */
    public static final String ORIGIN_Z = "DevilRpgCompaneroOrigenZ";
    /** Mage personal mana reserve (float); never reads or writes the owner's mana. */
    public static final String MANA = "DevilRpgCompaneroMana";
    /** Server tick of the mage's last spell cast, used for the regeneration pause. */
    public static final String MANA_LAST_CAST = "DevilRpgCompaneroManaUltimoHechizo";

    private CompanionTags() {
    }
}
