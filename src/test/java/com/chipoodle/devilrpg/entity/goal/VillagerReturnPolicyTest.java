package com.chipoodle.devilrpg.entity.goal;

public final class VillagerReturnPolicyTest {
    public static void main(String[] args) {
        comprobar("inside profession range does not start",
                !VillagerReturnPolicy.shouldStart(70.0D * 70.0D));
        comprobar("beyond range starts",
                VillagerReturnPolicy.shouldStart(90.0D * 90.0D));
        comprobar("return continues until 64",
                VillagerReturnPolicy.shouldContinue(65.0D * 65.0D));
        comprobar("return stops at 64",
                !VillagerReturnPolicy.shouldContinue(64.0D * 64.0D));

        // El defecto medido en juego (01-dic-2026): el minero, a ~44 bloques en horizontal del centro pero ~60 de
        // profundidad, superaba el umbral de 72 por la distancia 3D y el retorno lo sacaba de la mina. La distancia
        // del retorno es HORIZONTAL: a 44 en XZ no arranca ni continúa, aunque esté 60 bloques abajo.
        net.minecraft.core.BlockPos center = new net.minecraft.core.BlockPos(661, 78, 533);
        double mineXzSqr = com.chipoodle.devilrpg.entity.goal.VillagerReturnGoal
                .distanciaHorizontalAlCuadrado(center.getX() + 33.0D, center.getZ() - 29.0D, center);
        comprobar("la distancia del retorno es horizontal (32.5 y 29.5 -> 1926.5)",
                Math.abs(mineXzSqr - (32.5D * 32.5D + 29.5D * 29.5D)) < 1.0E-6);
        comprobar("a 44 en XZ el retorno no arranca aunque este 60 abajo",
                !VillagerReturnPolicy.shouldStart(mineXzSqr)
                        && !VillagerReturnPolicy.shouldContinue(mineXzSqr));
        comprobar("con la distancia 3D vieja SI habria arrancado (defecto documentado)",
                VillagerReturnPolicy.shouldStart(mineXzSqr + 60.0D * 60.0D));
        System.out.println("VILLAGER_RETURN_POLICY_TEST: OK (7 assertions)");
    }

    private static void comprobar(String name, boolean ok) {
        if (!ok) throw new AssertionError(name);
    }
}
