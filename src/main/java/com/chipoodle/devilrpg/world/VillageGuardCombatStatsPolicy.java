package com.chipoodle.devilrpg.world;

/**
 * Progresión defensiva/ofensiva de la milicia.
 *
 * <p>La campaña A2/C4 del 12-dic-2026 confirmó que los cuatro guardias fundadores morían
 * durante el asedio con 20 de vida, 0 de armadura adicional y equipo inicial de cuero.
 * El nivel 1 necesita una base de guardia real; las matanzas y el entrenamiento siguen
 * elevándola gradualmente hasta el perfil del atacante agresivo más fuerte.
 */
public final class VillageGuardCombatStatsPolicy {

    /** Vida inicial de un guardia recién alistado (20 corazones). */
    public static final double BASE_HEALTH = 40.0D;

    /** Armadura adicional inicial; se suma a la que aportan las piezas equipadas. */
    public static final double BASE_ARMOR = 6.0D;

    /** Tope de armadura adicional al completar la progresión. */
    public static final double MAX_ARMOR = 8.0D;

    /** Daño inicial de los ataques propios de espada y flecha. */
    public static final double BASE_DAMAGE = 4.0D;

    public static double health(double progress, double maxHealth) {
        return interpolate(BASE_HEALTH, atLeast(BASE_HEALTH, maxHealth), progress);
    }

    public static double armor(double progress) {
        return interpolate(BASE_ARMOR, MAX_ARMOR, progress);
    }

    public static double damage(double progress, double maxDamage) {
        return interpolate(BASE_DAMAGE, atLeast(BASE_DAMAGE, maxDamage), progress);
    }

    private static double atLeast(double minimum, double candidate) {
        return Double.isFinite(candidate) ? Math.max(minimum, candidate) : minimum;
    }

    private static double interpolate(double from, double to, double progress) {
        double bounded = Double.isFinite(progress) ? Math.max(0.0D, Math.min(1.0D, progress)) : 0.0D;
        return from + (to - from) * bounded;
    }

    private VillageGuardCombatStatsPolicy() {
    }
}
