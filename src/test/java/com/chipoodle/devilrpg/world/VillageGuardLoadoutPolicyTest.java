package com.chipoodle.devilrpg.world;

/**
 * Prueba pura de la dotación inicial de la guardia: un escudo por puesto de guardia (4), que es lo que la remesa
 * del almacén entrega desde el 01-dic-2026. Antes eran 2 y la mitad de los espadachines no podía bloquear.
 */
public final class VillageGuardLoadoutPolicyTest {

    private static int fallos;

    public static void main(String[] args) {
        check(VillageGuardLoadoutPolicy.PUESTOS_DE_GUARDIA == 4,
                "hay cuatro puestos de guardia fundadores (slots 0..3)");
        check(VillageGuardLoadoutPolicy.ESCUDOS_POR_PUESTO == 1,
                "un escudo por puesto (cota superior: los arqueros no usan escudo)");
        check(VillageGuardLoadoutPolicy.escudosIniciales() == 4,
                "la remesa inicial entrega 4 escudos, no 2");
        check(VillageGuardLoadoutPolicy.escudosIniciales()
                        == VillageGuardLoadoutPolicy.PUESTOS_DE_GUARDIA * VillageGuardLoadoutPolicy.ESCUDOS_POR_PUESTO,
                "el numero sale de la regla, no de una constante suelta");
        check(VillageGuardLoadoutPolicy.escudosIniciales() > 0, "la dotacion nunca es cero");
        if (fallos > 0) {
            System.out.println("VILLAGE_GUARD_LOADOUT_POLICY_TEST: FAIL (" + fallos + ")");
            throw new IllegalStateException("fallos=" + fallos);
        }
        System.out.println("VILLAGE_GUARD_LOADOUT_POLICY_TEST: OK (5 assertions)");
    }

    private static void check(boolean ok, String que) {
        if (!ok) {
            fallos++;
            System.out.println("FAIL: " + que);
        } else {
            System.out.println("ok: " + que);
        }
    }

    private VillageGuardLoadoutPolicyTest() {
    }
}
