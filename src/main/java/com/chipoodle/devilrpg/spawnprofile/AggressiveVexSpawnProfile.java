package com.chipoodle.devilrpg.spawnprofile;

/**
 * Perfil de spawn del <b>vex</b> (la amenaza aérea de base, que reemplazó al zombie normal): respeta una
 * zona protegida de <b>{@code minDistance = 800}</b> bloques horizontales alrededor de la referencia de mundo
 * ({@code getSharedSpawnPos}) y spawnea de día y de noche. Sus atributos base están reducidos a un tercio y su
 * {@code maxXpMultiplier} es 450% (la XP crece mucho al alejarse del punto de inicio).
 * <p>
 * Contrato de la zona protegida (corregido 01-dic-2026): es una distancia mínima <b>dura</b> medida en la
 * <b>posición real de aparición</b> por {@link SpawnProtectionPolicy}; la amenaza ya no la encoge. El perfil sigue
 * aportando {@code minHardDistance} para la rampa heredada de {@link SpawnScaleProfile#effectiveMinDistance}, pero
 * esa rampa no abre la puerta de spawn: afecta al <b>escalado de poder/XP</b>. Consecuencia documentada: como la
 * rampa de poder arranca en el mínimo efectivo (13 con amenaza máxima), un Vex que aparece justo por fuera de los
 * 800 con amenaza 1 sale ya a ~26 % de la rampa de poder (~3× atributos base); con amenaza 0 sale a ~1×.
 * <p>
 * {@code baseXp} subió de 5 a <b>15</b>: con 5, matar un vex apenas se notaba (uno o dos orbes diminutos) y
 * parecía que no daba experiencia.
 */
public final class AggressiveVexSpawnProfile {

    public static final SpawnScaleProfile INSTANCE = new SpawnScaleProfile(
            800,      // minDistance: zona protegida DURA (bloques horizontales desde la referencia de mundo)
            3000,    // maxSpawnDistance: probabilidad de spawn 1 a partir de 3000
            3000,    // maxPowerDistance: atributos/XP máximos a partir de 3000
            13,      // minHardDistance: solo para la rampa heredada de effectiveMinDistance (no abre la puerta de spawn)
            2.5,    // maxScaleMultiplier: escala mas leve que el agresivo (+250%)
            0.8,    // maxThreatExtraDifficulty: +80% adicional a amenaza temporal máxima (valor previo global)
            2.5,   // baseHealth (un tercio de la base del vex)
            0.071,  // baseSpeed (un tercio de la base anterior)
            0.34,    // baseDamage (un tercio de la base anterior)
            15,     // baseXp: 5 -> 15 para que matar un vex se note (hasta 15*5.5 = 82 lejos de la base)
            4.5,    // maxXpMultiplier: +450% de XP en la distancia máxima
            3.0     // threatFullHours: 3 h de mundo para que la amenaza llegue a 1 (escala atributos, no la zona dura)
    );

    private AggressiveVexSpawnProfile() {
    }
}
