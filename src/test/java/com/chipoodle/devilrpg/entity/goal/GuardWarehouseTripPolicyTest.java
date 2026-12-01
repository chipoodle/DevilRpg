package com.chipoodle.devilrpg.entity.goal;

/**
 * Regresión de N5-B: el viaje al almacén no puede darse por "reciente" cuando el guardia todavía no ha ido nunca.
 * El estado inicial es {@link Long#MIN_VALUE}; restarlo del tiempo de juego desborda a negativo y bloquearía para
 * siempre el equipamiento del guardia (medido en runtime: {@code equipando} nunca pasaba a true con el cofre lleno).
 */
public final class GuardWarehouseTripPolicyTest {
    private static int assertions;

    public static void main(String[] args) {
        check("sin viaje previo el guardia puede ir al almacén", !reciente(10_000L, Long.MIN_VALUE));
        check("un viaje inmediato cuenta como reciente", reciente(10_000L, 10_000L));
        check("justo dentro del enfriamiento cuenta como reciente", reciente(10_000L, 10_000L - 2_399L));
        check("al cumplir el enfriamiento ya no es reciente", !reciente(10_000L, 10_000L - 2_400L));
        check("un viaje antiguo no bloquea", !reciente(10_000L, 10_000L - 20_000L));
        check("el centinela no produce un enfriamiento negativo", !reciente(0L, Long.MIN_VALUE));
        System.out.println("GUARD_WAREHOUSE_TRIP_POLICY_TEST: OK (" + assertions + " assertions)");
    }

    private static boolean reciente(long gameTime, long ultimoViaje) {
        return VillagerGuardGoal.viajeAlAlmacenReciente(gameTime, ultimoViaje);
    }

    private static void check(String name, boolean condition) {
        assertions++;
        if (!condition) {
            throw new AssertionError(name);
        }
    }
}
