package com.chipoodle.devilrpg.entity.nav;

public final class NavCoreObjectivePolicyTest {
    public static void main(String[] args) {
        comprobar("present core is a valid objective",
                NavCoreObjectivePolicy.objectiveValid(true, false));
        comprobar("terminal core is not valid",
                !NavCoreObjectivePolicy.objectiveValid(true, true));
        comprobar("missing core is not valid",
                !NavCoreObjectivePolicy.objectiveValid(false, false));
        comprobar("inside reach can attack",
                NavCoreObjectivePolicy.canAttack(true, true, 4.0, 25.0));
        comprobar("outside enclosure cannot attack",
                !NavCoreObjectivePolicy.canAttack(true, false, 4.0, 25.0));
        comprobar("out of reach cannot attack",
                !NavCoreObjectivePolicy.canAttack(true, true, 100.0, 25.0));
        System.out.println("NAV_CORE_OBJECTIVE_POLICY_TEST: OK (6 assertions)");
    }

    private static void comprobar(String name, boolean ok) {
        if (!ok) throw new AssertionError(name);
    }
}
