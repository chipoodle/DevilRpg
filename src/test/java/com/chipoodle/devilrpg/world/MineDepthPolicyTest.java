package com.chipoodle.devilrpg.world;

/**
 * Regresión del minero (01-dic-2026): la profundidad de la mina debe ser <b>consciente del mundo</b>.
 * Con el overworld normal no cambia nada (cota 63 → 240 pasos, cota 97 → 308); con un pueblo bajo
 * (cota -60, mundo plano) la mina ya no se da por terminada en el paso 0: tiene 2 pasos reales y el fondo
 * queda dentro del mundo ({@code >= minBuildHeight + 2}).
 */
public final class MineDepthPolicyTest {
    private static int assertions;

    private static final int MIN_BUILD = -64;
    private static final int FONDO_DISENO = -58;

    public static void main(String[] args) {
        overworldIsUnchanged();
        lowWorldGetsARealMiniMine();
        floorIsRespected();
        propertyDepthIsPositiveWheneverThereIsRoom();
        System.out.println("MINE_DEPTH_POLICY_TEST: OK (" + assertions + " assertions)");
    }

    /** Cota normal: la fórmula debe ser idéntica a la anterior (240 y 308 pasos). */
    private static void overworldIsUnchanged() {
        check("cota 63 da 240 pasos (sin regresión)", pasos(63) == 240);
        check("cota 97 da 308 pasos (sin regresión)", pasos(97) == 308);
        check("cota 63 termina en -58", fondo(63) == -58);
        check("cota 97 termina en -58", fondo(97) == -58);
    }

    /** El fallo real: cota -60 (mundo plano de las pruebas) antes daba 0 pasos. */
    private static void lowWorldGetsARealMiniMine() {
        check("cota -60 ya no da 0 pasos", pasos(-60) > 0);
        check("cota -60 da una mini-mina de 2 pasos", pasos(-60) == 2);
        check("cota -60 termina en -62 (dentro del mundo)", fondo(-60) == -62);
        check("cota -59 da 4 pasos (2 por bloque)", pasos(-59) == 4);
        check("cota -58 da 6 pasos", pasos(-58) == 6);
    }

    private static void floorIsRespected() {
        for (int nivel = -62; nivel <= 320; nivel++) {
            int f = fondo(nivel);
            if (f < MIN_BUILD + MineDepthPolicy.MARGEN_PISO) {
                throw new AssertionError("fondo fuera del mundo con cota " + nivel + ": " + f);
            }
            assertions++;
        }
    }

    private static void propertyDepthIsPositiveWheneverThereIsRoom() {
        for (int nivel = -60; nivel <= 320; nivel++) {
            if (pasos(nivel) <= 0) {
                throw new AssertionError("cota " + nivel + " con sitio y sin pasos: " + pasos(nivel));
            }
            assertions++;
        }
        check("por debajo del piso no hay mina (0 pasos)", pasos(MIN_BUILD + 1) == 0);
    }

    private static int pasos(int nivel) {
        return MineDepthPolicy.pasosHastaElFondo(nivel, MIN_BUILD, FONDO_DISENO);
    }

    private static int fondo(int nivel) {
        return MineDepthPolicy.fondoDeLaMina(nivel, MIN_BUILD, FONDO_DISENO);
    }

    private static void check(String name, boolean condition) {
        assertions++;
        if (!condition) {
            throw new AssertionError(name);
        }
    }
}
