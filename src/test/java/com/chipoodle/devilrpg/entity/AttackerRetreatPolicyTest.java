package com.chipoodle.devilrpg.entity;

public final class AttackerRetreatPolicyTest {
    public static void main(String[] args) {
        comprobar("wounded attacker triggers short step-back",
                AttackerRetreatPolicy.shouldRetreat(8.4F, 10.0F, 5.0D, 0, 1000, -1000));
        comprobar("healthy attacker does not retreat",
                !AttackerRetreatPolicy.shouldRetreat(9.5F, 10.0F, 5.0D, 0, 1000, -1000));
        comprobar("zero health is not valid",
                !AttackerRetreatPolicy.shouldRetreat(0.0F, 10.0F, 5.0D, 0, 1000, -1000));
        comprobar("dead activation rejected", !AttackerRetreatPolicy.isValidActivation(0.0F, false));
        comprobar("no threat does not retreat",
                !AttackerRetreatPolicy.shouldRetreat(4.0F, 10.0F, 20.0D, 0, 1000, -1000));
        comprobar("remaining retreat budget stays available after two maneuvers",
                AttackerRetreatPolicy.shouldRetreat(4.0F, 10.0F, 5.0D, 2, 1000, -1000));
        comprobar("retreat budget is finite",
                !AttackerRetreatPolicy.shouldRetreat(4.0F, 10.0F, 5.0D,
                        AttackerRetreatPolicy.MAX_RETREATS, 1000, -1000));
        comprobar("cooldown prevents oscillation",
                !AttackerRetreatPolicy.shouldRetreat(4.0F, 10.0F, 5.0D, 0, 1000, 900));
        comprobar("no indefinite critical evasion",
                !AttackerRetreatPolicy.shouldRemainEvasive(2.0F, 10.0F, 1.0D));
        comprobar("recovery requires a prior retreat",
                AttackerRetreatPolicy.recoveryAmount(8.0F, 10.0F, 0, 1020L, 1000L) == 0.0F);
        comprobar("recovery waits for damage-free grace",
                AttackerRetreatPolicy.recoveryAmount(8.0F, 10.0F, 1, 1019L, 1000L) == 0.0F);
        comprobar("recovery starts after damage-free grace",
                Math.abs(AttackerRetreatPolicy.recoveryAmount(8.0F, 10.0F, 1, 1020L, 1000L)
                        - AttackerRetreatPolicy.RECOVERY_PER_TICK) < 0.0001F);
        comprobar("recovery is capped at retreat threshold",
                Math.abs(AttackerRetreatPolicy.recoveryAmount(8.49F, 10.0F, 1, 1020L, 1000L)
                        - 0.01F) < 0.0001F);
        comprobar("no recovery above cap",
                AttackerRetreatPolicy.recoveryAmount(8.6F, 10.0F, 1, 1020L, 1000L) == 0.0F);
        comprobar("dead attacker cannot recover",
                AttackerRetreatPolicy.recoveryAmount(0.0F, 10.0F, 1, 1020L, 1000L) == 0.0F);
        comprobar("invalid maximum health cannot recover",
                AttackerRetreatPolicy.recoveryAmount(1.0F, 0.0F, 1, 1020L, 1000L) == 0.0F);
        comprobar("bounded maneuver duration", AttackerRetreatPolicy.RETREAT_TICKS <= 60);
        comprobar("destination acquisition has a finite bounded grace",
                AttackerRetreatPolicy.DESTINATION_ACQUIRE_TICKS == 20);
        comprobar("destination grace does not expire before 20 ticks",
                !AttackerRetreatPolicy.destinationAcquireExpired(19)
                        && AttackerRetreatPolicy.destinationAcquireExpired(20));
        comprobar("retreat suppresses offensive goals while movement is exclusive",
                AttackerRetreatPolicy.shouldSuppressOffensiveGoals(1));
        comprobar("offensive goals resume after retreat completes",
                !AttackerRetreatPolicy.shouldSuppressOffensiveGoals(0));
        comprobar("local destination radius", AttackerRetreatPolicy.MAX_DISTANCE <= 7.0D);
        System.out.println("ATTACKER_RETREAT_POLICY_TEST: OK (22 assertions)");
    }

    private static void comprobar(String name, boolean ok) {
        if (!ok) throw new AssertionError(name);
    }
}
