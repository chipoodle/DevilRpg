package com.chipoodle.devilrpg.entity.nav;

import net.minecraft.core.BlockPos;

public final class NavTacticalObjectiveRequestPolicyTest {
    public static void main(String[] args) {
        BlockPos requested = new BlockPos(10, 64, 20);
        comprobar("reenvio de la misma mision conserva prioridad tactica",
                NavTacticalObjectivePolicy.preserveTacticalObjective(true, true));
        comprobar("mision distinta cancela prioridad tactica",
                !NavTacticalObjectivePolicy.preserveTacticalObjective(true, false));
        comprobar("sin prioridad no se conserva la mision",
                !NavTacticalObjectivePolicy.preserveTacticalObjective(false, true));
        comprobar("reenvio del mismo destino conserva el plan",
                NavTacticalObjectivePolicy.isSameRequestedTarget(true, requested, requested.immutable()));
        comprobar("un destino diferente requiere reemplazo",
                !NavTacticalObjectivePolicy.isSameRequestedTarget(true, requested,
                        new BlockPos(11, 64, 20)));
        comprobar("sin destino previo no existe reenvio idempotente",
                !NavTacticalObjectivePolicy.isSameRequestedTarget(true, null, requested));
        comprobar("una solicitud no tactica no conserva un destino anterior",
                !NavTacticalObjectivePolicy.isSameRequestedTarget(false, requested, requested));
        System.out.println("NAV_TACTICAL_OBJECTIVE_REQUEST_POLICY_TEST: OK (7 assertions)");
    }

    private static void comprobar(String nombre, boolean ok) {
        if (!ok) throw new AssertionError(nombre);
    }
}
