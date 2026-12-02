package com.chipoodle.devilrpg.entity.nav;

public final class AdvanceUnderFirePolicyTest {
    public static void main(String[] args) {
        comprobar("no target: executor advances",
                AdvanceUnderFirePolicy.executorMayAdvance(true, false, false));
        comprobar("guard outside reach: combat briefly owns movement",
                !AdvanceUnderFirePolicy.executorMayAdvance(true, true, false));
        comprobar("guard in melee: executor still advances while attacking",
                AdvanceUnderFirePolicy.executorMayAdvance(true, true, true));
        comprobar("custom navigation off: executor does not advance",
                !AdvanceUnderFirePolicy.executorMayAdvance(false, true, true));
        comprobar("bell objective does not chase distant guard",
                !AdvanceUnderFirePolicy.shouldChase(true, 100.0));
        comprobar("bell objective fights nearby guard",
                AdvanceUnderFirePolicy.shouldChase(true, 9.0));
        comprobar("no bell objective may chase",
                AdvanceUnderFirePolicy.shouldChase(false, 100.0));
        comprobar("no target: march toward village",
                AdvanceUnderFirePolicy.shouldMarchToVillage(true, false, 0.0));
        comprobar("distant guard does not freeze bell-bound attacker",
                AdvanceUnderFirePolicy.shouldMarchToVillage(true, true, 100.0));
        comprobar("near guard owns movement instead of march",
                !AdvanceUnderFirePolicy.shouldMarchToVillage(true, true, 9.0));
        comprobar("without bell objective, pursue even distant target",
                !AdvanceUnderFirePolicy.shouldMarchToVillage(false, true, 100.0));
        // Defecto 01-dic-2026: el agresivo del mundo se quedaba inmóvil disparando. Debe perseguir a distancia
        // normal (14 bloques = 196), pero un asediador conserva el leash corto para no abandonar su misión.
        comprobar("world zombie pursues at 14 blocks (196)",
                AdvanceUnderFirePolicy.shouldPursue(false, 196.0));
        comprobar("alcance de persecución del mundo = 48 bloques",
                AdvanceUnderFirePolicy.WORLD_PURSUIT_LEASH == 48.0D
                        && AdvanceUnderFirePolicy.WORLD_PURSUIT_LEASH_SQR == 2304.0D);
        comprobar("world zombie pursues a player at 25 blocks (625)",
                AdvanceUnderFirePolicy.shouldPursue(false, 25.0D * 25.0D));
        comprobar("world zombie pursues a player at 35 blocks (1225)",
                AdvanceUnderFirePolicy.shouldPursue(false, 35.0D * 35.0D));
        comprobar("world zombie pursues a player at 45 blocks (2025)",
                AdvanceUnderFirePolicy.shouldPursue(false, 45.0D * 45.0D));
        comprobar("world zombie pursues a player at exactly 48 blocks (2304)",
                AdvanceUnderFirePolicy.shouldPursue(false, AdvanceUnderFirePolicy.WORLD_PURSUIT_LEASH_SQR));
        comprobar("world zombie stops pursuing beyond 48 blocks (2305)",
                !AdvanceUnderFirePolicy.shouldPursue(false, 2305.0D));
        comprobar("siege attacker keeps the short leash at 14 blocks",
                !AdvanceUnderFirePolicy.shouldPursue(true, 196.0));
        comprobar("siege attacker still fights in melee",
                AdvanceUnderFirePolicy.shouldPursue(true, 4.0));
        System.out.println("ADVANCE_UNDER_FIRE_POLICY_TEST: OK (21 assertions)");
    }

    private static void comprobar(String name, boolean ok) {
        if (!ok) throw new AssertionError(name);
    }
}
