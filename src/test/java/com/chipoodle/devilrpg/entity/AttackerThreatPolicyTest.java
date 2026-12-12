package com.chipoodle.devilrpg.entity;

public final class AttackerThreatPolicyTest {
    public static void main(String[] args) {
        comprobar("one adult guard plus one iron golem count as two threats",
                AttackerThreatPolicy.countNearbyThreats(1, 1) == 2);
        comprobar("a lone iron golem still counts as one threat",
                AttackerThreatPolicy.countNearbyThreats(0, 1) == 1);
        comprobar("two nearby threats trigger group disengage at 90% health",
                AttackerThreatPolicy.shouldDisengageFromGroup(9.0F, 10.0F, 2, 5.0D,
                        0, 1000, -1000));
        comprobar("one threat does not trigger group rule",
                !AttackerThreatPolicy.shouldDisengageFromGroup(9.0F, 10.0F, 1, 5.0D,
                        0, 1000, -1000));
        comprobar("distant group does not trigger",
                !AttackerThreatPolicy.shouldDisengageFromGroup(9.0F, 10.0F, 3, 12.0D,
                        0, 1000, -1000));
        comprobar("the exact 95% health boundary does not trigger",
                !AttackerThreatPolicy.shouldDisengageFromGroup(9.5F, 10.0F, 3, 5.0D,
                        0, 1000, -1000));
        comprobar("full health does not trigger",
                !AttackerThreatPolicy.shouldDisengageFromGroup(10.0F, 10.0F, 3, 5.0D,
                        0, 1000, -1000));
        comprobar("dead does not trigger",
                !AttackerThreatPolicy.shouldDisengageFromGroup(0.0F, 10.0F, 3, 5.0D,
                        0, 1000, -1000));
        comprobar("exhausted retreat budget blocks group disengage",
                !AttackerThreatPolicy.shouldDisengageFromGroup(8.0F, 10.0F, 3, 5.0D,
                        AttackerRetreatPolicy.MAX_RETREATS, 1000, -1000));
        comprobar("cooldown blocks group disengage",
                !AttackerThreatPolicy.shouldDisengageFromGroup(8.0F, 10.0F, 3, 5.0D,
                        0, 1000, 900));
        comprobar("a single nearby iron golem triggers early disengage below 95% health",
                AttackerThreatPolicy.shouldDisengageFromHeavyThreat(18.8F, 20.0F, true,
                        5.0D, 0, 1000, -1000));
        comprobar("a single nearby villager does not use the heavy-threat rule",
                !AttackerThreatPolicy.shouldDisengageFromHeavyThreat(18.8F, 20.0F, false,
                        5.0D, 0, 1000, -1000));
        comprobar("heavy threat at exact 95% boundary does not trigger",
                !AttackerThreatPolicy.shouldDisengageFromHeavyThreat(19.0F, 20.0F, true,
                        5.0D, 0, 1000, -1000));
        comprobar("distant heavy threat does not trigger",
                !AttackerThreatPolicy.shouldDisengageFromHeavyThreat(18.0F, 20.0F, true,
                        8.1D, 0, 1000, -1000));
        comprobar("cooldown blocks heavy-threat disengage",
                !AttackerThreatPolicy.shouldDisengageFromHeavyThreat(18.0F, 20.0F, true,
                        5.0D, 0, 1000, 900));
        comprobar("exhausted retreat budget blocks heavy-threat disengage",
                !AttackerThreatPolicy.shouldDisengageFromHeavyThreat(18.0F, 20.0F, true,
                        5.0D, AttackerRetreatPolicy.MAX_RETREATS, 1000, -1000));
        comprobar("dead attacker does not disengage from heavy threat",
                !AttackerThreatPolicy.shouldDisengageFromHeavyThreat(0.0F, 20.0F, true,
                        5.0D, 0, 1000, -1000));
        comprobar("invalid max health does not trigger heavy-threat rule",
                !AttackerThreatPolicy.shouldDisengageFromHeavyThreat(10.0F, 0.0F, true,
                        5.0D, 0, 1000, -1000));
        System.out.println("ATTACKER_THREAT_POLICY_TEST: OK (18 assertions)");
    }

    private static void comprobar(String name, boolean ok) {
        if (!ok) throw new AssertionError(name);
    }
}
