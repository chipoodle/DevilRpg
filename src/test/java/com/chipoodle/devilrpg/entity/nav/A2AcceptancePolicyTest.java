package com.chipoodle.devilrpg.entity.nav;

import java.util.ArrayList;
import java.util.List;

public final class A2AcceptancePolicyTest {
    private static int assertions;

    public static void main(String[] args) {
        List<A2AcceptancePolicy.AttackerProgress> passingAttackers = List.of(
                new A2AcceptancePolicy.AttackerProgress(true, true, false, false),
                new A2AcceptancePolicy.AttackerProgress(true, true, false, false),
                new A2AcceptancePolicy.AttackerProgress(true, false, false, true),
                new A2AcceptancePolicy.AttackerProgress(true, false, false, true),
                new A2AcceptancePolicy.AttackerProgress(true, false, false, true),
                new A2AcceptancePolicy.AttackerProgress(true, false, false, true),
                new A2AcceptancePolicy.AttackerProgress(false, false, false, false),
                new A2AcceptancePolicy.AttackerProgress(false, false, false, false));
        var passing = A2AcceptancePolicy.evaluateNavigation(8, 6, passingAttackers);
        comprobar(passing.accepted(), "all four navigation criteria pass with six entries and outside progress");
        comprobar(passing.aliveInside() == 2,
                "criterion 3 derives living attackers inside from the same per-attacker observations");
        comprobar(passing.observed() == 8, "all eight attacker slots are reported as observed");
        comprobar(passing.summary().contains("observed=8/8"),
                "summary reports observation count independently from registered UUIDs");
        comprobar(A2AcceptancePolicy.evaluateOverall(passing, true).accepted(),
                "overall A2 passes only when C4 also passes");
        comprobar(!A2AcceptancePolicy.evaluateOverall(passing, false).accepted(),
                "C4 failure fails the overall A2 contract");

        comprobar(!A2AcceptancePolicy.evaluateNavigation(7, 6, passingAttackers).allRegistered(),
                "seven registered attackers fail criterion 1");
        comprobar(!A2AcceptancePolicy.evaluateNavigation(8, 5, passingAttackers).enoughEntered(),
                "five entries fail criterion 2");
        comprobar(!A2AcceptancePolicy.evaluateNavigation(8, 9, passingAttackers).enoughEntered(),
                "more than eight entries indicates invalid telemetry and fails criterion 2");
        var inconsistentEntryTelemetry = A2AcceptancePolicy.evaluateNavigation(8, 6, List.of(
                new A2AcceptancePolicy.AttackerProgress(true, true, false, false),
                new A2AcceptancePolicy.AttackerProgress(true, true, false, false),
                new A2AcceptancePolicy.AttackerProgress(true, true, false, false),
                new A2AcceptancePolicy.AttackerProgress(true, true, false, false),
                new A2AcceptancePolicy.AttackerProgress(true, true, false, false),
                new A2AcceptancePolicy.AttackerProgress(true, true, false, false),
                new A2AcceptancePolicy.AttackerProgress(true, true, false, false),
                new A2AcceptancePolicy.AttackerProgress(false, false, false, false)));
        comprobar(!inconsistentEntryTelemetry.enoughEntered(),
                "the number ever entered cannot be lower than the living attackers currently inside");

        var noLivingInside = A2AcceptancePolicy.evaluateNavigation(8, 6, List.of(
                new A2AcceptancePolicy.AttackerProgress(false, true, false, false),
                new A2AcceptancePolicy.AttackerProgress(true, false, false, true),
                new A2AcceptancePolicy.AttackerProgress(true, false, false, true),
                new A2AcceptancePolicy.AttackerProgress(true, false, false, true),
                new A2AcceptancePolicy.AttackerProgress(true, false, false, true),
                new A2AcceptancePolicy.AttackerProgress(true, false, false, true),
                new A2AcceptancePolicy.AttackerProgress(true, false, false, true),
                new A2AcceptancePolicy.AttackerProgress(true, false, false, true)));
        comprobar(!noLivingInside.atLeastOneAliveInside(),
                "a dead attacker inside does not satisfy criterion 3");

        var stalledOutside = A2AcceptancePolicy.evaluateNavigation(8, 6, List.of(
                new A2AcceptancePolicy.AttackerProgress(true, true, false, false),
                new A2AcceptancePolicy.AttackerProgress(true, false, false, false)));
        comprobar(!stalledOutside.outsideProgress(),
                "a living attacker outside with no final-window progress fails criterion 4");

        var failedOutside = A2AcceptancePolicy.evaluateNavigation(8, 6, List.of(
                new A2AcceptancePolicy.AttackerProgress(true, false, true, true)));
        comprobar(!failedOutside.noTerminalFailures(),
                "a living attacker in terminal FAILED state fails criterion 4 even if it moved");

        var failedInside = A2AcceptancePolicy.evaluateNavigation(8, 6, List.of(
                new A2AcceptancePolicy.AttackerProgress(true, true, true, false)));
        comprobar(!failedInside.noTerminalFailures(),
                "a living attacker in terminal FAILED state fails even inside the enclosure");

        var allInside = A2AcceptancePolicy.evaluateNavigation(8, 8, List.of(
                new A2AcceptancePolicy.AttackerProgress(true, true, false, false),
                new A2AcceptancePolicy.AttackerProgress(true, true, false, false),
                new A2AcceptancePolicy.AttackerProgress(true, true, false, false),
                new A2AcceptancePolicy.AttackerProgress(true, true, false, false),
                new A2AcceptancePolicy.AttackerProgress(true, true, false, false),
                new A2AcceptancePolicy.AttackerProgress(true, true, false, false),
                new A2AcceptancePolicy.AttackerProgress(true, true, false, false),
                new A2AcceptancePolicy.AttackerProgress(true, true, false, false)));
        comprobar(allInside.aliveInside() == 8, "the final census counts all eight living attackers inside");
        comprobar(allInside.outsideProgress(),
                "no outside survivors means the final-window progress condition is satisfied");

        var missingObservation = A2AcceptancePolicy.evaluateNavigation(8, 6, List.of(
                new A2AcceptancePolicy.AttackerProgress(true, false, false, true)));
        comprobar(!missingObservation.allRegistered(),
                "missing attacker observations cannot satisfy criterion 1");
        comprobar(missingObservation.observed() == 1,
                "diagnostics report the actual number of available observations");
        comprobar(A2AcceptancePolicy.evaluateOverall(missingObservation, true).report().contains("observed=1/8"),
                "acceptance report does not substitute the registered UUID count for observations");

        List<A2AcceptancePolicy.AttackerProgress> nullSlot = new ArrayList<>(passingAttackers);
        nullSlot.set(7, null);
        var nullObservation = A2AcceptancePolicy.evaluateNavigation(8, 6, nullSlot);
        comprobar(!nullObservation.allRegistered(),
                "a null entry in an eight-slot list cannot satisfy criterion 1");
        comprobar(nullObservation.observed() == 7,
                "null attacker entries are excluded from the valid observation count");
        comprobar(A2AcceptancePolicy.evaluateOverall(nullObservation, true).report().contains("observed=7/8"),
                "diagnostics expose an invalid null slot");

        var nullNavigation = A2AcceptancePolicy.evaluateOverall(null, true);
        comprobar(!nullNavigation.accepted(), "missing navigation result fails closed");
        comprobar(nullNavigation.navigation().observed() == 0,
                "missing navigation result reports zero valid observations");

        System.out.println("A2_ACCEPTANCE_POLICY_TEST: OK (" + assertions + " assertions)");
    }

    private static void comprobar(boolean condition, String description) {
        assertions++;
        if (!condition) throw new AssertionError(description);
    }
}
