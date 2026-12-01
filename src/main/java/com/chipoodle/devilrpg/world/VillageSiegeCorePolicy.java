package com.chipoodle.devilrpg.world;

/**
 * <b>Condición de victoria del asedio por el núcleo.</b>
 * <p>
 * La autoridad de derrota es el <b>obelisco de amatista</b> del kiosco: su integridad vive en
 * {@link VillageSavedData} y solo {@link VillageSavedData#damageCore(int, int)} la baja. Cuando llega a
 * cero, esa misma llamada marca la aldea como {@code occupied}; la campana ya <b>no</b> es autoridad
 * (sigue siendo el POI de reunión y se reubica al lateral del monumento).
 * <p>
 * La regla es explícita para que la usen el asedio clásico, la horda del mundo y la reparación de
 * partidas viejas: mientras la aldea no esté ya caída y el núcleo conste derribado, la aldea cae.
 */
public final class VillageSiegeCorePolicy {

    private VillageSiegeCorePolicy() {
    }

    public static boolean laAldeaCaePorNucleo(boolean nucleoDerribado, boolean aldeaYaCaida) {
        return nucleoDerribado && !aldeaYaCaida;
    }
}
