package com.chipoodle.devilrpg.survival;

import com.chipoodle.devilrpg.config.ConfigHolder;
import net.minecraft.world.level.Level;

/**
 * Nivel de amenaza global del mundo, que aumenta con el tiempo de juego transcurrido.
 * <p>
 * Es la componente "tiempo" de la escalación del mod: a mayor amenaza, más fuertes y más frecuentes
 * serán los enemigos y las hordas. (La componente "distancia" la maneja {@code SpawnScaleProfile}.)
 * <p>
 * El tiempo global de maduración de sistemas legacy se configura en {@code devilrpg-server.toml}, sección
 * {@code [threat]} mediante {@code threatFullHours}. La intensidad temporal máxima de cada criatura pertenece
 * exclusivamente a su {@code SpawnScaleProfile}; no existe un multiplicador global.
 * <p>
 * Es puramente derivado del reloj del mundo, por lo que server y cliente calculan el mismo valor sin
 * necesidad de sincronizarlo.
 */
public final class ThreatLevel {

    /** Valor por defecto de {@code threatFullHours} (3 h jugadas). */
    public static final double DEFAULT_FULL_THREAT_HOURS = 3.0;

    /** Ticks en una hora de juego (20 ticks/s × 60 s × 60 min). */
    private static final double TICKS_PER_HOUR = 20.0 * 60.0 * 60.0;

    private ThreatLevel() {
    }

    /** Ticks jugados hasta la amenaza máxima, según la config ({@code threatFullHours}). */
    public static double fullThreatTicks() {
        return Math.max(1.0D, ConfigHolder.getThreatFullHours() * TICKS_PER_HOUR);
    }

    /** Amenaza actual en [0, 1] según el tiempo de mundo transcurrido desde el inicio del mundo. */
    public static double current(Level level) {
        if (level == null) {
            return 0.0;
        }
        double frac = level.getGameTime() / fullThreatTicks();
        return Math.max(0.0, Math.min(1.0, frac));
    }

    /**
     * Amenaza actual con un tiempo de maduración <b>por perfil</b>: {@code fullHours} horas jugadas
     * hasta 1. Si {@code fullHours <= 0} se usa la config global; así un perfil puede encoger su zona
     * protegida a su propio ritmo sin cambiar el resto del mundo.
     */
    public static double current(Level level, double fullHours) {
        if (level == null || fullHours <= 0.0D) {
            return current(level);
        }
        double ticks = Math.max(1.0D, fullHours * TICKS_PER_HOUR);
        return Math.max(0.0, Math.min(1.0, level.getGameTime() / ticks));
    }

}
