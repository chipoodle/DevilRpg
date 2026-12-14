package com.chipoodle.devilrpg.entity.goal;

/** Regression tests for the distinction between a scheduled march and an executable assault. */
public final class GuardMarchPolicyTest {

    private static int assertions;

    public static void main(String[] args) {
        comprobar("sin marcha conserva patrulla",
                GuardMarchPolicy.Assignment.PATROL,
                GuardMarchPolicy.resolve(false, true, false, false, false));
        comprobar("marcha equipada asigna guarida",
                GuardMarchPolicy.Assignment.LAIR,
                GuardMarchPolicy.resolve(true, true, false, false, false));
        comprobar("sin equipo no simula asalto",
                GuardMarchPolicy.Assignment.PATROL,
                GuardMarchPolicy.resolve(true, false, false, false, false));
        comprobar("sin equipo con equipo disponible va al almacen",
                GuardMarchPolicy.Assignment.WAREHOUSE,
                GuardMarchPolicy.resolve(true, false, true, false, false));
        comprobar("mejora diaria va al almacen antes de marchar",
                GuardMarchPolicy.Assignment.WAREHOUSE,
                GuardMarchPolicy.resolve(true, true, true, false, false));
        comprobar("mejora diaria sin marcha tambien va al almacen",
                GuardMarchPolicy.Assignment.WAREHOUSE,
                GuardMarchPolicy.resolve(false, true, true, false, false));
        comprobar("equipo sin marcha puede equiparse",
                GuardMarchPolicy.Assignment.WAREHOUSE,
                GuardMarchPolicy.resolve(false, false, true, false, false));
        comprobar("guardia varado sin equipo prioriza rescate",
                GuardMarchPolicy.Assignment.PATROL,
                GuardMarchPolicy.resolve(true, false, true, true, false));
        comprobar("guardia equipado conserva marcha activa",
                GuardMarchPolicy.Assignment.LAIR,
                GuardMarchPolicy.resolve(true, true, false, true, false));
        comprobar("agua prioriza rescate sobre marcha equipada",
                GuardMarchPolicy.Assignment.PATROL,
                GuardMarchPolicy.resolve(true, true, false, false, true));
        comprobar("agua prioriza rescate sobre viaje al almacen",
                GuardMarchPolicy.Assignment.PATROL,
                GuardMarchPolicy.resolve(true, false, true, false, true));

        comprobarRetorno("la marca de retorno sobrevive al reinicio del Goal en agua",
                true, true, false, false, true);
        comprobarRetorno("el agua por si sola no crea un retorno persistente",
                false, true, true, true, false);
        comprobarRetorno("fuera de la zona y sin puesto disponible inicia retorno al estar seco",
                false, false, true, true, true);
        comprobarRetorno("fuera de la zona con puesto disponible conserva la patrulla",
                false, false, true, false, false);
        comprobarRetorno("una marca existente se conserva aunque el guardia este dentro del pueblo",
                true, false, false, false, true);

        System.out.println("GUARD_MARCH_POLICY_TEST: OK (" + assertions + " assertions)");
    }

    private static void comprobarRetorno(String caso,
                                         boolean returnAlreadyMarked,
                                         boolean waterRescuePriority,
                                         boolean outsideGuardTerrain,
                                         boolean patrolPostUnavailable,
                                         boolean esperado) {
        assertions++;
        boolean real = GuardMarchPolicy.shouldPreserveReturn(returnAlreadyMarked, waterRescuePriority,
                outsideGuardTerrain, patrolPostUnavailable);
        if (esperado != real) {
            throw new AssertionError(caso + ": esperado=" + esperado + ", real=" + real);
        }
    }

    private static void comprobar(String caso,
                                  GuardMarchPolicy.Assignment esperado,
                                  GuardMarchPolicy.Assignment real) {
        assertions++;
        if (esperado != real) {
            throw new AssertionError(caso + ": esperado=" + esperado + ", real=" + real);
        }
    }
}
