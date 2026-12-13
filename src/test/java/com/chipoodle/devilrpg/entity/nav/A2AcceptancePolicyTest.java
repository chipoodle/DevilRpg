package com.chipoodle.devilrpg.entity.nav;

import com.chipoodle.devilrpg.debug.A2AcceptancePolicy;

import java.util.List;

public final class A2AcceptancePolicyTest {
    private static int assertions;

    public static void main(String[] args) {
        var passing = A2AcceptancePolicy.evaluateNavigation(8, 6, 2, List.of(
                new A2AcceptancePolicy.AttackerProgress(true, true, false, false),
                new A2AcceptancePolicy.AttackerProgress(true, true, false, false),
                new A2AcceptancePolicy.AttackerProgress(true, false, false, true),
                new A2AcceptancePolicy.AttackerProgress(true, false, false, true),
                new A2AcceptancePolicy.AttackerProgress(true, false, false, true),
                new A2AcceptancePolicy.AttackerProgress(true, false, false, true),
                new A2AcceptancePolicy.AttackerProgress(false, false, false, false),
                new A2AcceptancePolicy.AttackerProgress(false, false, false, false)));
        comprobar(passing.accepted(), "all four navigation criteria pass with six entries and outside progress");
        comprobar(A2AcceptancePolicy.evaluateOverall(passing, true).accepted(),
                "overall A2 passes only when C4 also passes");
        comprobar(!A2AcceptancePolicy.evaluateOverall(passing, false).accepted(),
                "C4 failure fails the overall A2 contract");

        comprobar(!A2AcceptancePolicy.evaluateNavigation(7, 6, 1, List.of()).allRegistered(),
                "seven registered attackers fail criterion 1");
        comprobar(!A2AcceptancePolicy.evaluateNavigation(8, 5, 1, List.of()).enoughEntered(),
                "five entries fail criterion 2");
        comprobar(!A2AcceptancePolicy.evaluateNavigation(8, 6, 0, List.of()).atLeastOneAliveInside(),
                "zero living attackers inside fail criterion 3");

        var stalledOutside = A2AcceptancePolicy.evaluateNavigation(8, 6, 1, List.of(
                new A2AcceptancePolicy.AttackerProgress(true, true, false, false),
                new A2AcceptancePolicy.AttackerProgress(true, false, false, false)));
        comprobar(!stalledOutside.outsideProgress(),
                "a living attacker outside with no final-window progress fails criterion 4");

        var failedOutside = A2AcceptancePolicy.evaluateNavigation(8, 6, 1, List.of(
                new A2AcceptancePolicy.AttackerProgress(true, false, true, true)));
        comprobar(!failedOutside.noTerminalFailures(),
                "a living attacker in terminal FAILED state fails criterion 4 even if it moved");

        var failedInside = A2AcceptancePolicy.evaluateNavigation(8, 6, 1, List.of(
                new A2AcceptancePolicy.AttackerProgress(true, true, true, false)));
        comprobar(!failedInside.noTerminalFailures(),
                "a living attacker in terminal FAILED state fails even inside the enclosure");

        var allInside = A2AcceptancePolicy.evaluateNavigation(8, 8, 8, List.of(
                new A2AcceptancePolicy.AttackerProgress(true, true, false, false),
                new A2AcceptancePolicy.AttackerProgress(true, true, false, false)));
        comprobar(allInside.outsideProgress(),
                "no outside survivors means the final-window progress condition is satisfied");

        var missingObservation = A2AcceptancePolicy.evaluateNavigation(8, 6, 1, List.of(
                new A2AcceptancePolicy.AttackerProgress(true, false, false, true)));
        comprobar(!missingObservation.allRegistered(),
                "missing attacker observations cannot satisfy criterion 1");

        System.out.println("A2_ACCEPTANCE_POLICY_TEST: OK (" + assertions + " assertions)");
    }

    private static void comprobar(boolean condition, String description) {
        assertions++;
        if (!condition) throw new AssertionError(description);
    }
}
