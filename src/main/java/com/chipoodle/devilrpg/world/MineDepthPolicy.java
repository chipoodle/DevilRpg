package com.chipoodle.devilrpg.world;

/**
 * Política pura de <b>profundidad de la mina</b> de la aldea (01-dic-2026).
 *
 * <p><b>Fallo corregido:</b> {@code VillageGenerator.pasosHastaElFondo(int)} calculaba
 * {@code 2 * max(0, (nivel - 1) - MINA_FONDO)} con {@code MINA_FONDO = -58} <b>absoluto</b>. En un mundo con el
 * pueblo a cota {@code <= -57} (por ejemplo el mundo plano de las pruebas, cota -60) el resultado era {@code 0} y
 * {@code laMinaLlegoAlTope(..., paso=0)} daba {@code true} desde el primer tick: el minero creía la mina terminada y
 * no picaba ni una celda. Además el fondo podía quedar <b>fuera del mundo</b> (por debajo de {@code minBuildHeight}).
 *
 * <p><b>Contrato:</b> el fondo es el más profundo de (a) el fondo deseado del diseño, (b) {@code minBuildHeight + 2}
 * (nunca fuera del mundo), y si el pueblo está demasiado cerca del fondo se dejan al menos
 * {@link #PASOS_DE_SEGURIDAD} pasos de escalera (sin salir del mundo). Con el overworld normal
 * ({@code minBuildHeight = -64}, cota 63) el resultado es el de siempre: 240 pasos; cota 97 → 308. La sonda sólo
 * usa esta clase; no toca bloques.</p>
 */
public final class MineDepthPolicy {

    /** Bloques de margen sobre el fondo del mundo para no cavar sobre bedrock/void. */
    public static final int MARGEN_PISO = 2;
    /** Pasos de escalera mínimos cuando el pueblo está bajo y el fondo deseado quedaría por encima del suelo. */
    public static final int PASOS_DE_SEGURIDAD = 8;

    private MineDepthPolicy() {
    }

    /**
     * Cuántos pasos del caracol caben desde la capa del suelo hasta el fondo efectivo.
     *
     * @param nivel          cota del suelo de la aldea (la capa sobre la que se apoya el pueblo)
     * @param minBuildHeight altura mínima construible del mundo ({@code level.getMinBuildHeight()})
     * @param fondoDeseado   fondo de diseño ({@code VillageGenerator.MINA_FONDO})
     */
    public static int pasosHastaElFondo(int nivel, int minBuildHeight, int fondoDeseado) {
        int piso = minBuildHeight + MARGEN_PISO;
        int fondo = Math.max(fondoDeseado, piso);
        if (fondo >= nivel - 1) {
            // El pueblo está por debajo del fondo de diseño: dejamos una escalera mínima sin salir del mundo.
            fondo = nivel - 1 - PASOS_DE_SEGURIDAD;
        }
        fondo = Math.max(fondo, piso);
        return 2 * Math.max(0, (nivel - 1) - fondo);
    }

    /** Fondo efectivo (cota) que alcanza la mina con esa política; nunca por debajo de {@code minBuildHeight + 2}. */
    public static int fondoDeLaMina(int nivel, int minBuildHeight, int fondoDeseado) {
        int piso = minBuildHeight + MARGEN_PISO;
        int fondo = nivel - 1 - (pasosHastaElFondo(nivel, minBuildHeight, fondoDeseado) / 2);
        return Math.max(fondo, piso);
    }
}
