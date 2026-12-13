package com.chipoodle.devilrpg.entity.goal;

/** Prueba pura de la banda de alcance del arquero de la aldea. */
public final class GuardArcherRangePolicyTest {

    private static int assertions;
    private static int failures;

    public static void main(String[] args) {
        check(GuardArcherRangePolicy.actionForDistance(0.0D) == GuardArcherRangePolicy.Action.RETREAT,
                "contacto cuerpo a cuerpo obliga al arquero a replegarse");
        check(GuardArcherRangePolicy.actionForDistance(7.99D) == GuardArcherRangePolicy.Action.RETREAT,
                "por debajo de ocho bloques se repliega");
        check(GuardArcherRangePolicy.actionForDistance(8.0D) == GuardArcherRangePolicy.Action.HOLD,
                "ocho bloques es el límite inferior estable");
        check(GuardArcherRangePolicy.actionForDistance(12.0D) == GuardArcherRangePolicy.Action.HOLD,
                "dentro de la banda conserva posición y dispara");
        check(GuardArcherRangePolicy.actionForDistance(15.0D) == GuardArcherRangePolicy.Action.HOLD,
                "quince bloques es el límite superior estable");
        check(GuardArcherRangePolicy.actionForDistance(15.01D) == GuardArcherRangePolicy.Action.APPROACH,
                "por encima de quince bloques avanza");
        check(GuardArcherRangePolicy.actionForDistance(Double.NaN) == GuardArcherRangePolicy.Action.HOLD,
                "una distancia no finita no dispara movimientos erráticos");
        check(GuardArcherRangePolicy.actionForDistance(-1.0D) == GuardArcherRangePolicy.Action.HOLD,
                "una distancia negativa no dispara movimientos erráticos");
        check(GuardArcherRangePolicy.RETREAT_STEP > 0.0D
                        && GuardArcherRangePolicy.RETREAT_STEP < GuardArcherRangePolicy.MIN_RANGE,
                "el paso de repliegue es corto y no provoca oscilación grande");

        if (failures > 0) {
            throw new IllegalStateException("GUARD_ARCHER_RANGE_POLICY_TEST: FAIL (" + failures + ")");
        }
        System.out.println("GUARD_ARCHER_RANGE_POLICY_TEST: OK (" + assertions + " assertions)");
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

    private GuardArcherRangePolicyTest() {
    }
}
