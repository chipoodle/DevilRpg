package com.chipoodle.devilrpg.spawnprofile;

import com.chipoodle.devilrpg.survival.ThreatLevel;
import net.minecraft.world.level.Level;

/**
 * <h2>Patrón: entidad con spawnRule + atributos dinámicos según distancia</h2>
 * <p>
 * Un {@code SpawnScaleProfile} agrupa, en un único objeto neutro, toda la configuración que define cómo
 * una entidad pasa de "débil a fuerte" en función de la distancia del jugador a su punto de inicio:
 * los límites de distancia, la base/escala de sus atributos y el tiempo de amenaza propio del perfil.
 * <p>
 * Es el <b>origen único de verdad</b> de esos valores: lo comparten la entidad (para aplicar el
 * escalado de vida/velocidad/daño) y su {@code SpawnRule} (para calcular la probabilidad de spawn),
 * <b>sin que se acoplen entre sí</b> — ambos dependen solo de este perfil, no el uno del otro.
 * <p>
 * <b>La amenaza y su intensidad son por perfil:</b> {@link #threat(Level)} usa {@link #threatFullHours()} y
 * {@link #maxThreatExtraDifficulty()} pertenece a este mismo perfil. Solo el tiempo de maduración puede usar
 * {@code [threat].threatFullHours} como fallback cuando el perfil declara {@code threatFullHours <= 0}; la
 * intensidad máxima temporal ya no tiene una configuración global.
 * <p>
 * <b>Dos consumidores, dos semánticas (01-dic-2026):</b> el Vex usa {@link #minDistance()} como <b>puerta dura</b> de
 * spawn a través de {@link SpawnProtectionPolicy} (sin amenaza, sobre la posición real de aparición); el zombi
 * agresivo y el cultivador siguen usando {@link #effectiveMinDistance(double)} como suelo blando de
 * probabilidad/escalado. {@code minHardDistance} sólo interviene en esa rampa blanda y en el escalado de poder; no
 * abre la puerta de spawn del Vex.
 *
 * @param minDistance       distancia por debajo de la cual la probabilidad es 0 (zona protegida / sin spawn)
 * @param maxSpawnDistance  distancia a partir de la cual la <b>probabilidad de spawn</b> es 1
 * @param maxPowerDistance  distancia a partir de la cual el <b>escalado de atributos/XP</b> es 1
 * @param minHardDistance   a lo que se reduce la zona protegida con la amenaza máxima
 * @param maxScaleMultiplier incremento del factor de escala en la distancia máxima
 * @param maxThreatExtraDifficulty incremento de atributo adicional a amenaza temporal máxima (0.8 = +80%)
 * @param baseHealth        vida base sobre la que se aplica el factor de escala
 * @param baseSpeed         velocidad base sobre la que se aplica el factor de escala
 * @param baseDamage        daño base sobre el que se aplica el factor de escala
 * @param baseXp            experiencia base que da la entidad (sin escalar)
 * @param maxXpMultiplier   aumento de experiencia a la distancia máxima (0 = sin aumento)
 * @param threatFullHours   horas jugadas hasta que la amenaza del perfil llega a 1; {@code <= 0} usa la global
 */
public record SpawnScaleProfile(
        /** Distancia por debajo de la cual la probabilidad es 0 (zona protegida / sin spawn). */
        int minDistance,
        /** Distancia a partir de la cual la PROBABILIDAD DE SPAWN es 1. */
        int maxSpawnDistance,
        /** Distancia a partir de la cual el ESCALADO DE PODER/XP es 1. */
        int maxPowerDistance,
        /** Valor al que se reduce {@code minDistance} con la amenaza máxima (la zona protegida se encoge). */
        int minHardDistance,
        /** Incremento del factor de escala en la distancia máxima (ej. 1.5 = +50%). */
        double maxScaleMultiplier,
        /** Incremento adicional de atributos al alcanzar la amenaza temporal máxima (ej. 0.8 = +80%). */
        double maxThreatExtraDifficulty,
        /** Vida base sobre la que se aplica el factor de escala. */
        double baseHealth,
        /** Velocidad base sobre la que se aplica el factor de escala. */
        double baseSpeed,
        /** Daño base sobre el que se aplica el factor de escala. */
        double baseDamage,
        /** Experiencia base que da la entidad (en la zona protegida, sin escalar). */
        int baseXp,
        /** Multiplicador extra de experiencia a la distancia máxima (0 = sin aumento). */
        double maxXpMultiplier,
        /** Horas jugadas hasta la amenaza máxima de ESTE perfil (0 = usar la global). */
        double threatFullHours) {

    /** Amenaza de este perfil en [0, 1] según el tiempo de mundo (o la global si {@code threatFullHours <= 0}). */
    public double threat(Level level) {
        return threatFullHours > 0.0D
                ? ThreatLevel.current(level, threatFullHours)
                : ThreatLevel.current(level);
    }

    /**
     * Distancia mínima efectiva según la amenaza (0..1). Con amenaza 0 es {@code minDistance} y con
     * amenaza 1 se reduce a {@code minHardDistance}. Así la zona protegida se encoge con el tiempo.
     */
    public double effectiveMinDistance(double threat) {
        return minDistance + (minHardDistance - minDistance) * threat;
    }

    /** {@link #effectiveMinDistance(double)} con la amenaza y el tiempo de este perfil. */
    public double effectiveMinDistance(Level level) {
        return effectiveMinDistance(threat(level));
    }

    /**
     * Normaliza la distancia para la <b>probabilidad de spawn</b> en [0, 1], usando
     * {@link #maxSpawnDistance}. Devuelve 0 en o por debajo del mínimo efectivo y 1 a partir de
     * {@code maxSpawnDistance}.
     */
    public double normalizeSpawn(double distance, double threat) {
        double min = effectiveMinDistance(threat);
        if (distance <= min) return 0.0;
        if (distance >= maxSpawnDistance) return 1.0;
        return (distance - min) / (double) (maxSpawnDistance - min);
    }

    /** {@link #normalizeSpawn(double, double)} con amenaza 0. */
    public double normalizeSpawn(double distance) {
        return normalizeSpawn(distance, 0.0);
    }

    /**
     * Normaliza la distancia para el <b>escalado de poder/XP</b> en [0, 1], usando
     * {@link #maxPowerDistance}. Es independiente de {@link #maxSpawnDistance}.
     */
    public double normalizePower(double distance, double threat) {
        double min = effectiveMinDistance(threat);
        if (distance <= min) return 0.0;
        if (distance >= maxPowerDistance) return 1.0;
        return (distance - min) / (double) (maxPowerDistance - min);
    }

    /** {@link #normalizePower(double, double)} con amenaza 0. */
    public double normalizePower(double distance) {
        return normalizePower(distance, 0.0);
    }

    /**
     * Probabilidad de spawn teniendo en cuenta la amenaza (la zona protegida se encoge con el tiempo).
     * 0 en la zona protegida, 1 a {@code maxSpawnDistance}, lineal en el tramo intermedio.
     */
    public double probability(double distance, double threat) {
        return normalizeSpawn(distance, threat);
    }

    /** {@link #probability(double, double)} con amenaza 0. */
    public double probability(double distance) {
        return probability(distance, 0.0);
    }

    /**
     * Factor de escala de atributos teniendo en cuenta la amenaza: 1.0 en la zona protegida (efectiva) y
     * {@code 1.0 + maxScaleMultiplier} a partir de {@code maxPowerDistance}.
     */
    public double scaleFactor(double distance, double threat) {
        return 1.0 + normalizePower(distance, threat) * maxScaleMultiplier;
    }

    /** {@link #scaleFactor(double, double)} con amenaza 0. */
    public double scaleFactor(double distance) {
        return scaleFactor(distance, 0.0);
    }

    /** Multiplicador temporal propio de este perfil; la amenaza de entrada se limita al intervalo [0, 1]. */
    public double threatScaleFactor(double threat) {
        double boundedThreat = Math.max(0.0D, Math.min(1.0D, threat));
        return 1.0D + boundedThreat * maxThreatExtraDifficulty;
    }

    /** Combina el escalado geográfico y el multiplicador temporal configurado en este perfil. */
    public double combinedScaleFactor(double distance, double threat) {
        return scaleFactor(distance, threat) * threatScaleFactor(threat);
    }

    /** Escala total máxima de este perfil, alcanzada en la distancia y amenaza máximas. */
    public double maximumScaleFactor() {
        return (1.0D + maxScaleMultiplier) * (1.0D + maxThreatExtraDifficulty);
    }

    /**
     * Experiencia que da la entidad según la distancia y la amenaza: {@code baseXp} en la zona protegida y
     * {@code baseXp * (1 + maxXpMultiplier)} a partir de {@code maxPowerDistance} (0 = sin aumento).
     */
    public int experienceReward(double distance, double threat) {
        return (int) Math.round(baseXp * (1.0 + normalizePower(distance, threat) * maxXpMultiplier));
    }

    /** {@link #experienceReward(double, double)} con amenaza 0. */
    public int experienceReward(double distance) {
        return experienceReward(distance, 0.0);
    }
}
