package com.chipoodle.devilrpg.spawnprofile;

/**
 * Perfil de spawn del {@code AggressiveZombieEntity}: el origen único de la configuración de distancia
 * y de la base/escala de atributos. Lo comparten la entidad (para escalar vida/velocidad/daño) y su
 * spawnRule (para calcular la probabilidad de spawn), sin que se acoplen entre sí.
 */
public final class AggressiveZombieSpawnProfile {

    public static final SpawnScaleProfile INSTANCE = new SpawnScaleProfile(
            40,     // minDistance: zona protegida hasta 40 bloques (se encoge hasta 13 a máxima amenaza)
            1500,   // maxSpawnDistance: probabilidad de spawn 1 a partir de 2500 bloques
            3000,   // maxPowerDistance: vida/daño/XP máximos a partir de 3000 bloques
            13,     // minHardDistance: la zona protegida se encoge hasta 13 bloques a máxima amenaza
            3.0,    // maxScaleMultiplier: +300% de atributos en la distancia máxima
            0.8,    // maxThreatExtraDifficulty: +80% adicional a amenaza temporal máxima (valor previo global)
            10,   // baseHealth
            0.23,  // baseSpeed: LA DEL ZOMBI DEL JUEGO (antes 0.071 = un 31 % de él: los asaltantes de la primera
                   //           aldea iban lentísimos y solo parecían normales con el ×4 del escalado. I165)
            0.7,    // baseDamage
            20,     // baseXp (experiencia base, como un mob normal)
            4.5,    // maxXpMultiplier: +450% de XP en la distancia máxima
            3.0     // threatFullHours: 3 h jugadas para que la zona protegida baje de 67 a 13
    );

    private AggressiveZombieSpawnProfile() {
    }
}
