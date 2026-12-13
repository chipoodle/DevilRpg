package com.chipoodle.devilrpg.world;

/**
 * Geometría mínima para soltar peces en la capa inferior de la pesquera.
 *
 * <p>En biomas fríos la capa superior del lago puede ser hielo mientras la inferior sigue siendo agua.
 * El pez debe nacer en agua líquida, pero puede tener agua o hielo encima: rechazar el hielo dejaba
 * la pesquera sin peces y al pescador sin posibilidad de reanudar su profesión.
 */
public final class VillageFishSpawnPolicy {

    public static boolean puedeSoltarPezEnCelda(boolean celdaEsAgua, boolean cubiertaEsAguaOHielo) {
        return celdaEsAgua && cubiertaEsAguaOHielo;
    }

    private VillageFishSpawnPolicy() {
    }
}
