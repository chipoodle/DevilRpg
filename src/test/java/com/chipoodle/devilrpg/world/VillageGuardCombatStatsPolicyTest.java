package com.chipoodle.devilrpg.world;

/** Prueba pura de la progresión de vida, armadura y daño de la milicia. */
public final class VillageGuardCombatStatsPolicyTest {

    private static int assertions;
    private static int failures;

    public static void main(String[] args) {
        check(close(VillageGuardCombatStatsPolicy.health(0.0D, 72.0D), 40.0D),
                "el guardia nuevo empieza con 40 de vida, no 20");
        check(close(VillageGuardCombatStatsPolicy.health(0.5D, 72.0D), 56.0D),
                "la vida progresa linealmente a mitad del entrenamiento");
        check(close(VillageGuardCombatStatsPolicy.health(1.0D, 72.0D), 72.0D),
                "la vida alcanza el tope derivado del atacante");
        check(close(VillageGuardCombatStatsPolicy.health(2.0D, 72.0D), 72.0D),
                "el progreso superior a uno queda limitado");
        check(close(VillageGuardCombatStatsPolicy.health(-1.0D, 72.0D), 40.0D),
                "el progreso negativo no debilita al guardia");
        check(close(VillageGuardCombatStatsPolicy.health(0.0D, 20.0D), 40.0D),
                "un perfil de atacante inferior no reduce la base defensiva");

        check(close(VillageGuardCombatStatsPolicy.armor(0.0D), 6.0D),
                "el guardia nuevo recibe seis puntos de armadura adicional");
        check(close(VillageGuardCombatStatsPolicy.armor(0.5D), 7.0D),
                "la armadura adicional progresa linealmente");
        check(close(VillageGuardCombatStatsPolicy.armor(1.0D), 8.0D),
                "la armadura adicional queda acotada en ocho puntos");

        check(close(VillageGuardCombatStatsPolicy.damage(0.0D, 5.04D), 4.0D),
                "el daño base coincide con el ataque inicial actual");
        check(close(VillageGuardCombatStatsPolicy.damage(0.5D, 5.04D), 4.52D),
                "el daño escala con matanzas y entrenamiento");
        check(close(VillageGuardCombatStatsPolicy.damage(1.0D, 5.04D), 5.04D),
                "el daño alcanza el perfil máximo");
        check(close(VillageGuardCombatStatsPolicy.damage(0.0D, 2.0D), 4.0D),
                "un tope externo inferior no reduce el daño base");

        if (failures > 0) {
            throw new IllegalStateException("VILLAGE_GUARD_COMBAT_STATS_POLICY_TEST: FAIL (" + failures + ")");
        }
        System.out.println("VILLAGE_GUARD_COMBAT_STATS_POLICY_TEST: OK (" + assertions + " assertions)");
    }

    private static boolean close(double actual, double expected) {
        return Math.abs(actual - expected) < 0.000001D;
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

    private VillageGuardCombatStatsPolicyTest() {
    }
}
