package com.chipoodle.devilrpg.spawnprofile;

/**
 * Política única de la <b>zona protegida de spawn</b> ({@code minDistance}).
 *
 * <p><b>Contrato (corregido 01-dic-2026):</b> {@code minDistance} es una distancia mínima <b>dura</b>, en bloques y
 * <b>horizontal</b> (x,z), entre la <b>posición real de aparición</b> y la referencia de mundo
 * ({@code ServerLevel.getSharedSpawnPos()}, el mismo punto desde el que la entidad calcula su {@code spawnDistance}).
 * No se encoge con la amenaza: la amenaza sigue gobernando el escalado/probabilidad por encima del mínimo, pero no
 * puede abrir la zona protegida. Frontera documentada: {@code distancia == minDistance} <b>pasa</b> el filtro de
 * distancia (la probabilidad de spawn en ese punto exacto sigue siendo 0 porque la rampa empieza en el mínimo).</p>
 *
 * <p>Por qué existe esta clase: la comprobación anterior comparaba <i>el jugador</i> con su ancla y multiplicaba el
 * mínimo por la amenaza ({@code 800 -> 13}); la posición del candidato nunca se miraba y las rutas de guarida,
 * huevo y comando no consultaban el perfil. La puerta de spawn vive ahora aquí, en un solo sitio, y se aplica en el
 * punto donde se decide el spawn efectivo de cada ruta gobernada por el perfil.</p>
 *
 * <p><b>Alcance de la amenaza:</b> la amenaza NO afecta a esta puerta ni a la probabilidad de spawn del Vex (que usa
 * {@link #spawnProbability} con el mínimo duro). Sigue afectando al <b>escalado de poder/XP</b> de la entidad a través
 * de {@link SpawnScaleProfile#effectiveMinDistance(double)}; por eso un Vex que aparece justo por fuera de los 800 con
 * amenaza alta sale ya con una fracción de la rampa de poder (ver el javadoc del perfil de Vex).</p>
 */
public final class SpawnProtectionPolicy {
    private SpawnProtectionPolicy() {
    }

    /** Distancia horizontal en bloques (x,z). Es la métrica de la zona protegida: la altura no abre agujeros. */
    public static double horizontalDistance(double x1, double z1, double x2, double z2) {
        double dx = x2 - x1;
        double dz = z2 - z1;
        return Math.sqrt(dx * dx + dz * dz);
    }

    /** Distancia euclidiana 3D en bloques. Se documenta para comparaciones de escalado; no es la puerta de spawn. */
    public static double spatialDistance(double x1, double y1, double z1, double x2, double y2, double z2) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double dz = z2 - z1;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /**
     * ¿El candidato está fuera de la zona protegida? {@code false} (rechazo) si el perfil falta, la distancia no es
     * finita, el mínimo es negativo (perfil inválido) o la distancia queda por debajo de {@code minDistance}.
     * {@code true} en la frontera exacta y por encima. Un {@code minDistance == 0} se interpreta como zona
     * desactivada (permitido) y queda documentado en la prueba.
     */
    public static boolean isOutsideProtectedZone(SpawnScaleProfile profile, double horizontalDistanceToReference) {
        if (profile == null || !Double.isFinite(horizontalDistanceToReference) || profile.minDistance() < 0) {
            return false; // fail closed: sin perfil válido no se autoriza el spawn
        }
        return horizontalDistanceToReference >= profile.minDistance();
    }

    /**
     * Probabilidad de spawn por distancia, con arranque en el mínimo <b>duro</b> del perfil (sin amenaza) y techo en
     * {@code maxSpawnDistance}. 0 en o por debajo del mínimo, 1 en o por encima del máximo, lineal en el tramo.
     */
    public static double spawnProbability(SpawnScaleProfile profile, double horizontalDistanceToReference) {
        if (profile == null || !Double.isFinite(horizontalDistanceToReference)) {
            return 0.0D;
        }
        int min = profile.minDistance();
        int max = profile.maxSpawnDistance();
        if (horizontalDistanceToReference <= min) {
            return 0.0D;
        }
        if (horizontalDistanceToReference >= max) {
            return 1.0D;
        }
        return (horizontalDistanceToReference - min) / (double) (max - min);
    }
}
