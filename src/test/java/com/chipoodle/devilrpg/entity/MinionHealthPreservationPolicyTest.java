package com.chipoodle.devilrpg.entity;

/** Regresión: reaplicar atributos, adoptar o reconectar no debe curar al minion. */
public final class MinionHealthPreservationPolicyTest {

    private static int assertions;

    public static void main(String[] args) {
        // Escenario 1: minion lleno + actualización de atributos → sigue lleno.
        comprobar("lleno sigue lleno si el máximo no cambia", 20.0F,
                MinionHealthPreservationPolicy.healthAfterMaxHealthChange(20.0F, 20.0F, 20.0F));
        comprobar("lleno sigue lleno si aumenta el máximo", 25.0F,
                MinionHealthPreservationPolicy.healthAfterMaxHealthChange(20.0F, 20.0F, 25.0F));

        // Escenario 2: dañado + actualización → mismo déficit absoluto.
        comprobar("dañado conserva déficit con el mismo máximo", 6.0F,
                MinionHealthPreservationPolicy.healthAfterMaxHealthChange(6.0F, 20.0F, 20.0F));
        comprobar("dañado conserva déficit si aumenta el máximo", 11.0F,
                MinionHealthPreservationPolicy.healthAfterMaxHealthChange(6.0F, 20.0F, 25.0F));

        // Escenario 3 y 4: adopción periódica y reconexión usan la misma regla de déficit.
        comprobar("adopción de dañado conserva déficit", 8.0F,
                MinionHealthPreservationPolicy.healthAfterMaxHealthChange(4.0F, 16.0F, 20.0F));
        comprobar("reconexión de dañado conserva déficit", 13.0F,
                MinionHealthPreservationPolicy.healthAfterMaxHealthChange(4.0F, 16.0F, 25.0F));

        // Escenario 5: invocación nueva puede quedar a salud completa del nuevo máximo.
        comprobar("invocación nueva alcanza el máximo", 30.0F,
                MinionHealthPreservationPolicy.healthAfterMaxHealthChange(20.0F, 20.0F, 30.0F));

        // Escenario 7: nuevo máximo inferior a la salud actual → nunca supera el máximo.
        float clamped = MinionHealthPreservationPolicy.healthAfterMaxHealthChange(18.0F, 20.0F, 15.0F);
        comprobar("nuevo máximo inferior acota la salud", true, clamped <= 15.0F);
        comprobar("déficit mayor que el nuevo máximo no produce salud negativa", 0.0F,
                MinionHealthPreservationPolicy.healthAfterMaxHealthChange(1.0F, 20.0F, 10.0F));

        System.out.println("MINION_HEALTH_PRESERVATION_POLICY_TEST: OK (" + assertions + " assertions)");
    }

    private static void comprobar(String caso, float esperado, float real) {
        assertions++;
        if (Math.abs(esperado - real) > 0.0001F) {
            throw new AssertionError(caso + ": esperado=" + esperado + ", real=" + real);
        }
    }

    private static void comprobar(String caso, boolean ok, boolean ignorado) {
        assertions++;
        if (!ok) {
            throw new AssertionError(caso);
        }
    }
}
