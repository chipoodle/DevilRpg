package com.chipoodle.devilrpg.entity.nav;

public final class NavCombatIntentPolicyTest {
    public static void main(String[] args) {
        comprobar("inside melee holds", NavCombatIntentPolicy.holdInMelee(6.25D));
        comprobar("outside melee does not hold", !NavCombatIntentPolicy.holdInMelee(6.26D));
        comprobar("new destination updates", NavCombatIntentPolicy.tacticalDestinationChanged(
                1, 2, 3, 1, 2, 4));
        comprobar("same destination is idempotent", !NavCombatIntentPolicy.tacticalDestinationChanged(
                1, 2, 3, 1, 2, 3));
        comprobar("near target inside tactical leash", NavCombatIntentPolicy.withinTacticalLeash(4.0D));
        comprobar("far target outside tactical leash", !NavCombatIntentPolicy.withinTacticalLeash(4.01D));
        comprobar("reached destination refreshes immediately",
                NavCombatIntentPolicy.worldDestinationNeedsRefresh(true, false, false));
        comprobar("unreached destination with still target is retained",
                !NavCombatIntentPolicy.worldDestinationNeedsRefresh(false, false, true));
        comprobar("moved target refreshes when the check is due",
                NavCombatIntentPolicy.worldDestinationNeedsRefresh(false, true, true));
        comprobar("moved target waits for the periodic check",
                !NavCombatIntentPolicy.worldDestinationNeedsRefresh(false, true, false));
        comprobar("waypoint at 14 blocks is still usable",
                !NavCombatIntentPolicy.worldDestinationTooFar(196.0D));
        comprobar("waypoint beyond 14 blocks is stale and refreshes",
                NavCombatIntentPolicy.worldDestinationTooFar(196.01D));
        System.out.println("NAV_COMBAT_INTENT_POLICY_TEST: OK (12 assertions)");
    }

    private static void comprobar(String name, boolean ok) {
        if (!ok) throw new AssertionError(name);
    }
}
