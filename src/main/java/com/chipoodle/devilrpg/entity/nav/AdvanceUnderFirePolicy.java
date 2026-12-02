package com.chipoodle.devilrpg.entity.nav;

/** Bounded movement rule: melee range does not stop the assault; distant targets do not own MOVE. */
public final class AdvanceUnderFirePolicy {
    public static final double MELEE_RANGE_SQR = 4.0D;
    public static final double COMBAT_LEASH_SQR = 36.0D;

    private AdvanceUnderFirePolicy() {
    }

    public static boolean executorMayAdvance(final boolean customNavigation,
                                             final boolean hasCombatTarget,
                                             final boolean targetInMeleeRange) {
        return customNavigation && (!hasCombatTarget || targetInMeleeRange);
    }

    public static boolean shouldChase(final boolean bellObjectiveActive,
                                      final double targetDistanceSqr) {
        return !bellObjectiveActive || targetDistanceSqr <= COMBAT_LEASH_SQR;
    }

    /**
     * Radio de persecución de un agresivo <b>del mundo</b> (sin asedio ni núcleo como objetivo): el combate puede
     * reclamar el movimiento para acercarse al objetivo, no solo a 2 bloques.
     *
     * <p><b>Defecto real (01-dic-2026):</b> el goal de persecución exigía estar a ≤2 bloques también para los
     * zombis sueltos del mundo. Como el lanzallamas (bola roja) alcanza 3–16 bloques, un agresivo normal se
     * quedaba <b>disparando inmóvil</b>: ningún goal reclamaba MOVE y el ejecutor de navegación no tenía objetivo.
     * Los asediadores SÍ seguían moviéndose porque su misión (aldea/núcleo) es dueña de la navegación.
     */
    public static final double WORLD_PURSUIT_LEASH = 48.0D; // 48 bloques de persecución y de detección visual
    public static final double WORLD_PURSUIT_LEASH_SQR = WORLD_PURSUIT_LEASH * WORLD_PURSUIT_LEASH; // 2304

    /**
     * ¿Puede el goal de persecución reclamar MOVE?
     * <ul>
     *   <li><b>En asedio</b> (contexto con misión estratégica): se conserva el leash corto histórico para que la
     *       misión de la aldea/núcleo siga siendo la autoridad del movimiento.</li>
     *   <li><b>Zombi del mundo</b>: persigue mientras el objetivo esté dentro del radio de persecución normal.</li>
     * </ul>
     */
    public static boolean shouldPursue(final boolean siegeContext, final double targetDistanceSqr) {
        return siegeContext ? targetDistanceSqr <= COMBAT_LEASH_SQR : targetDistanceSqr <= WORLD_PURSUIT_LEASH_SQR;
    }

    /** A distant target must not suppress both combat pursuit and the strategic village march. */
    public static boolean shouldMarchToVillage(final boolean bellObjectiveActive,
                                               final boolean hasLiveTarget,
                                               final double targetDistanceSqr) {
        return !hasLiveTarget || !shouldChase(bellObjectiveActive, targetDistanceSqr);
    }
}
