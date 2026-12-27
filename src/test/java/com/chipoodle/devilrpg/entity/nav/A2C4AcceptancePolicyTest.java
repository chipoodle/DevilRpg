package com.chipoodle.devilrpg.entity.nav;

import com.chipoodle.devilrpg.world.A2C4AcceptancePolicy;

public final class A2C4AcceptancePolicyTest {
    private static int assertions;

    public static void main(String[] args) {
        comprobar(aceptado(16, 4), "C4 passes at both approved minimum counts");
        comprobar(aceptado(17, 6), "C4 permits counts above both minimums");
        comprobar(!aceptado(15, 4), "15 adult villagers cannot satisfy the 16-survivor contract");
        comprobar(!aceptado(13, 6), "13 adult survivors fail the 16-villager minimum even with six attackers removed");
        comprobar(!aceptado(16, 3), "3 attackers removed cannot satisfy the recovery minimum");
        comprobar(!aceptado(16, 2), "2 attackers removed cannot satisfy the recovery minimum");
        comprobar(!A2C4AcceptancePolicy.accepted(false, 0, true, true, true, 16, 4),
                "invalid fixture cannot pass C4");
        comprobar(!A2C4AcceptancePolicy.accepted(true, 1, true, true, true, 16, 4),
                "instrumentation failures cannot pass C4");
        comprobar(!A2C4AcceptancePolicy.accepted(true, 0, false, true, true, 16, 4),
                "guard defense is mandatory");
        comprobar(!A2C4AcceptancePolicy.accepted(true, 0, true, false, true, 16, 4),
                "worker restoration is mandatory");
        comprobar(!A2C4AcceptancePolicy.accepted(true, 0, true, true, false, 16, 4),
                "clean job-site assignments are mandatory");

        comprobar(A2C4AcceptancePolicy.workersRestored(12, 12, 12, 0, 0, 12),
                "all 12 workers alive, resumed, and with professional goals pass");
        comprobar(!A2C4AcceptancePolicy.workersRestored(12, 11, 11, 1, 0, 11),
                "one worker death cannot be compensated by accounting");
        comprobar(!A2C4AcceptancePolicy.workersRestored(12, 12, 11, 0, 0, 12),
                "one worker not resumed fails the gate");
        comprobar(!A2C4AcceptancePolicy.workersRestored(12, 12, 12, 1, 0, 12),
                "any worker casualty fails the gate");
        comprobar(!A2C4AcceptancePolicy.workersRestored(12, 12, 12, 0, 1, 12),
                "any unresolved worker fails the gate");
        comprobar(!A2C4AcceptancePolicy.workersRestored(12, 12, 12, 0, 0, 11),
                "a missing professional goal fails the gate");
        comprobar(!A2C4AcceptancePolicy.workersRestored(0, 0, 0, 0, 0, 0),
                "an empty expected roster cannot pass");

        comprobar(A2C4AcceptancePolicy.safeRestCountsAsResumed(true, true, false, 0, true, true),
                "a worker with an installed professional goal may count during safe rest");
        comprobar(!A2C4AcceptancePolicy.safeRestCountsAsResumed(false, true, false, 0, true, true),
                "safe rest cannot replace a missing professional goal");
        comprobar(!A2C4AcceptancePolicy.safeRestCountsAsResumed(true, false, false, 0, true, true),
                "an active worker cannot use the safe-rest exception");
        comprobar(!A2C4AcceptancePolicy.safeRestCountsAsResumed(true, true, true, 0, true, true),
                "rest during a village attack is not accepted");
        comprobar(!A2C4AcceptancePolicy.safeRestCountsAsResumed(true, true, false, 1, true, true),
                "rest near a monster is not accepted");
        comprobar(!A2C4AcceptancePolicy.safeRestCountsAsResumed(true, true, false, 0, false, true),
                "rest outside the audit radius is not accepted");
        comprobar(!A2C4AcceptancePolicy.safeRestCountsAsResumed(true, true, false, 0, true, false),
                "rest without a job site is not accepted");

        comprobar(A2C4AcceptancePolicy.insideAuditedRadius(10.5D, 0.5D, 0.5D, 0.5D, 10.0D),
                "point exactly on the horizontal audit radius is inside");
        comprobar(!A2C4AcceptancePolicy.insideAuditedRadius(10.51D, 0.5D, 0.5D, 0.5D, 10.0D),
                "point outside the horizontal audit radius is rejected");
        comprobar(!A2C4AcceptancePolicy.insideAuditedRadius(10.5D, 10.5D, 0.5D, 0.5D, 10.0D),
                "AABB corner outside the circle is not counted");
        comprobar(A2C4AcceptancePolicy.insideAuditedRadius(0.5D, 0.5D, 0.5D, 0.5D, 0.0D),
                "zero radius includes its exact center");
        comprobar(!A2C4AcceptancePolicy.insideAuditedRadius(0.5D, 0.5D, 0.5D, 0.5D, -1.0D),
                "negative audit radius is rejected");
        comprobar(!A2C4AcceptancePolicy.insideAuditedRadius(Double.NaN, 0.5D, 0.5D, 0.5D, 10.0D),
                "non-finite coordinates are rejected");
        comprobar(!A2C4AcceptancePolicy.insideAuditedRadius(0.5D, 0.5D, 0.5D, 0.5D, Double.POSITIVE_INFINITY),
                "non-finite radius is rejected");

        System.out.println("A2_C4_ACCEPTANCE_POLICY_TEST: OK (" + assertions + " assertions)");
    }

    private static boolean aceptado(int survivors, int removed) {
        return A2C4AcceptancePolicy.accepted(true, 0, true, true, true, survivors, removed);
    }

    private static void comprobar(boolean condition, String description) {
        assertions++;
        if (!condition) throw new AssertionError(description);
    }
}
