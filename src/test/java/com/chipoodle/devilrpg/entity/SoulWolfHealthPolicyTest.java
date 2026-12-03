package com.chipoodle.devilrpg.entity;

/** Regresión: recalcular el nivel de un lobo recuperado nunca debe curarlo. */
public final class SoulWolfHealthPolicyTest {

    private static int assertions;

    public static void main(String[] args) {
        comprobar("conserva salud dañada", 6.0F,
                SoulWolfHealthPolicy.afterMaxHealthChange(6.0F, 20.0F));
        comprobar("conserva salud absoluta si aumenta el máximo", 6.0F,
                SoulWolfHealthPolicy.afterMaxHealthChange(6.0F, 25.0F));
        comprobar("limita salud si disminuye el máximo", 15.0F,
                SoulWolfHealthPolicy.afterMaxHealthChange(18.0F, 15.0F));
        comprobar("conserva salud completa", 20.0F,
                SoulWolfHealthPolicy.afterMaxHealthChange(20.0F, 20.0F));
        comprobar("no produce salud negativa", 0.0F,
                SoulWolfHealthPolicy.afterMaxHealthChange(-2.0F, 20.0F));

        System.out.println("SOUL_WOLF_HEALTH_POLICY_TEST: OK (" + assertions + " assertions)");
    }

    private static void comprobar(String caso, float esperado, float real) {
        assertions++;
        if (Math.abs(esperado - real) > 0.0001F) {
            throw new AssertionError(caso + ": esperado=" + esperado + ", real=" + real);
        }
    }
}
