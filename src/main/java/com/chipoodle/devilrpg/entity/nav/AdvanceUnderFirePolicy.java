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
    public static final double WORLD_PURSUIT_LEASH_SQR = 3600.0D; // 60 bloques
    /** World pursuit memory: 3 minutes so a detected target is not forgotten during a long ledge approach. */
    public static final int WORLD_TARGET_MEMORY_TICKS = 3600;
    /** Carga completa de la bola de fuego: 240 ticks (12 segundos) desde energía vacía. */
    public static final int FIREBALL_CHARGE_TICKS = 240;
    public static final double WORLD_WAYPOINT_DISTANCE = 12.0D;
    public static final int WORLD_DESTINATION_REFRESH_TICKS = 20;

    /** Avanza la carga un tick sin superar el máximo; la carga no se pierde al quedar fuera de tiro. */
    public static int advanceFireballCharge(final int chargeTicks) {
        return Math.min(FIREBALL_CHARGE_TICKS, Math.max(0, chargeTicks) + 1);
    }

    /** El disparo solo queda habilitado cuando la carga alcanza el 100 %. */
    public static boolean isFireballCharged(final int chargeTicks) {
        return chargeTicks >= FIREBALL_CHARGE_TICKS;
    }

    /** Deadline absoluto: no depende de cuántas veces el selector invoque canContinueToUse(). */
    public static long worldTargetMemoryExpiresAt(final long lastSeenGameTime) {
        return lastSeenGameTime + WORLD_TARGET_MEMORY_TICKS;
    }

    /** La memoria es válida estrictamente antes del deadline (expira al cumplir 3600 ticks). */
    public static boolean worldTargetMemoryActive(final long gameTime, final long expiresAt) {
        return expiresAt != Long.MIN_VALUE && gameTime < expiresAt;
    }

    /** Compatibilidad para las pruebas de política de decremento; la entidad usa deadline absoluto. */
    public static int updateWorldTargetMemory(final boolean hasLineOfSight, final int remainingTicks) {
        return hasLineOfSight ? WORLD_TARGET_MEMORY_TICKS : Math.max(0, remainingTicks - 1);
    }

    public static boolean shouldContinueWorldPursuit(final boolean hasLineOfSight,
                                                      final int remainingMemoryTicks) {
        return hasLineOfSight || remainingMemoryTicks > 0;
    }

    /**
     * ¿Puede el goal de persecución reclamar MOVE?
     * <ul>
     *   <li><b>En asedio</b> (contexto con misión estratégica): se conserva el leash corto histórico para que la
     *       misión de la aldea/núcleo siga siendo la autoridad del movimiento.</li>
     *   <li><b>Zombi del mundo</b>: persigue hasta 60 bloques; la memoria LOS/última posición se gestiona en el goal, no en esta política.</li>
     * </ul>
     */
    /**
     * Effective range passed to vanilla TargetingConditions for player acquisition.
     * Siege keeps the entity's configured FOLLOW_RANGE; world pursuit is capped at 60.
     */
    public static double playerAcquisitionRange(final boolean siegeContext, final double followRange) {
        return siegeContext ? followRange : Math.min(followRange, 60.0D);
    }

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
