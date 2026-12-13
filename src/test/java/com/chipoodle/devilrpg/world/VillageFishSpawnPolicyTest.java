package com.chipoodle.devilrpg.world;

/** Prueba pura de la geometría de peces bajo la capa de hielo de la pesquera. */
public final class VillageFishSpawnPolicyTest {

    private static int assertions;
    private static int failures;

    public static void main(String[] args) {
        check(VillageFishSpawnPolicy.puedeSoltarPezEnCelda(true, true),
                "agua líquida con agua encima permite soltar peces");
        check(VillageFishSpawnPolicy.puedeSoltarPezEnCelda(true, false) == false,
                "agua líquida con aire o bloque sólido encima no permite soltar peces");
        check(VillageFishSpawnPolicy.puedeSoltarPezEnCelda(false, true) == false,
                "no se crea un pez dentro de hielo aunque haya agua encima");
        check(VillageFishSpawnPolicy.puedeSoltarPezEnCelda(true, true),
                "agua líquida bajo hielo también permite peces en bioma frío");
        check(!VillageFishSpawnPolicy.puedeSoltarPezEnCelda(false, false),
                "dos capas sin agua líquida no permiten peces");

        if (failures > 0) {
            throw new IllegalStateException("VILLAGE_FISH_SPAWN_POLICY_TEST: FAIL (" + failures + ")");
        }
        System.out.println("VILLAGE_FISH_SPAWN_POLICY_TEST: OK (" + assertions + " assertions)");
    }

    private static void check(boolean ok, String description) {
        assertions++;
        if (!ok) {
            failures++;
            System.out.println("FAIL: " + description);
        } else {
            System.out.println("ok: " + description);
        }
    }

    private VillageFishSpawnPolicyTest() {
    }
}
