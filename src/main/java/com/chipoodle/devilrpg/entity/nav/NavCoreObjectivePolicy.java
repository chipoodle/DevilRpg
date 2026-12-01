package com.chipoodle.devilrpg.entity.nav;

/**
 * Regla pura del objetivo de asedio: el <b>núcleo</b> de la aldea es la única autoridad de derrota (la campana ya
 * no decide nada). No toca Minecraft: la usa el asaltante para saber si el objetivo sigue vivo y si puede golpear.
 */
public final class NavCoreObjectivePolicy {
    private NavCoreObjectivePolicy() {
    }

    /**
     * El objetivo solo es válido mientras el bloque del núcleo exista y el núcleo no sea terminal (caído/ocupado).
     */
    public static boolean objectiveValid(final boolean corePresent, final boolean terminal) {
        return corePresent && !terminal;
    }

    /** Puerta del golpe en servidor: vivo, físicamente dentro del recinto y al alcance del centro del núcleo. */
    public static boolean canAttack(final boolean alive, final boolean insideEnclosure,
                                    final double distanceSqr, final double reachSqr) {
        return alive && insideEnclosure && distanceSqr <= reachSqr;
    }
}
