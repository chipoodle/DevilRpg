package com.chipoodle.devilrpg.entity.nav;

import java.util.List;

/**
 * Acceptance contract for the wall-siege A2 campaign.
 *
 * The policy is deliberately independent from Minecraft entities so the approved
 * thresholds and final-window rule can be tested without a running game.
 */
public final class A2AcceptancePolicy {
    public static final int EXPECTED_ATTACKERS = 8;
    public static final int MIN_ATTACKERS_ENTERED = 6;

    private A2AcceptancePolicy() {
    }

    public record AttackerProgress(
            boolean alive,
            boolean inside,
            boolean terminalFailed,
            boolean finalWindowProgress) {
    }

    public record NavigationResult(
            int registered,
            int observed,
            int entered,
            int aliveInside,
            int aliveOutside,
            int outsideWithoutProgress,
            int terminalFailedAlive,
            boolean allRegistered,
            boolean enoughEntered,
            boolean atLeastOneAliveInside,
            boolean noTerminalFailures,
            boolean outsideProgress,
            boolean accepted) {

        public String summary() {
            return "registered=" + registered + "/" + EXPECTED_ATTACKERS
                    + " observed=" + observed + "/" + EXPECTED_ATTACKERS
                    + " allRegistered=" + allRegistered
                    + " entered=" + entered + "/" + MIN_ATTACKERS_ENTERED
                    + " enoughEntered=" + enoughEntered
                    + " aliveInside=" + aliveInside
                    + " atLeastOneAliveInside=" + atLeastOneAliveInside
                    + " aliveOutside=" + aliveOutside
                    + " outsideWithoutProgress=" + outsideWithoutProgress
                    + " outsideProgress=" + outsideProgress
                    + " terminalFailedAlive=" + terminalFailedAlive
                    + " noTerminalFailures=" + noTerminalFailures
                    + " navigationAccepted=" + accepted;
        }
    }

    public record Result(NavigationResult navigation, boolean c4Accepted, boolean accepted) {
        public String summary() {
            return navigation.summary()
                    + " c4Accepted=" + c4Accepted
                    + " overallAccepted=" + accepted;
        }

        public String report() {
            return "A2_ACCEPTANCE=" + (accepted ? "PASS" : "FAIL") + System.lineSeparator()
                    + "criterion1_registered=" + (navigation.allRegistered() ? "PASS" : "FAIL")
                    + " observed=" + navigation.observed() + "/" + EXPECTED_ATTACKERS + System.lineSeparator()
                    + "criterion2_entered=" + (navigation.enoughEntered() ? "PASS" : "FAIL")
                    + " entered=" + navigation.entered() + "/" + MIN_ATTACKERS_ENTERED + System.lineSeparator()
                    + "criterion3_alive_inside=" + (navigation.atLeastOneAliveInside() ? "PASS" : "FAIL")
                    + " aliveInside=" + navigation.aliveInside() + System.lineSeparator()
                    + "criterion4_final_progress=" + (navigation.outsideProgress()
                    && navigation.noTerminalFailures() ? "PASS" : "FAIL")
                    + " aliveOutside=" + navigation.aliveOutside()
                    + " outsideWithoutProgress=" + navigation.outsideWithoutProgress()
                    + " terminalFailedAlive=" + navigation.terminalFailedAlive() + System.lineSeparator()
                    + "criterion5_c4=" + (c4Accepted ? "PASS" : "FAIL") + System.lineSeparator()
                    + "overall=" + (accepted ? "PASS" : "FAIL") + System.lineSeparator();
        }
    }

    /**
     * The live-inside count is derived from the per-attacker observations so criterion 3 cannot
     * disagree with the same census used for criterion 4. The historical entered count remains a
     * separate input because it records first entry at any point in the raid, not final position.
     * The caller supplies the number of unique registered UUIDs; it must also provide one
     * non-null observation for every configured attacker slot.
     */
    public static NavigationResult evaluateNavigation(
            int registered,
            int entered,
            List<AttackerProgress> attackers) {
        List<AttackerProgress> observed = attackers == null ? List.of() : attackers;
        int validObservations = 0;
        int aliveInside = 0;
        int aliveOutside = 0;
        int outsideWithoutProgress = 0;
        int terminalFailedAlive = 0;

        for (AttackerProgress attacker : observed) {
            if (attacker == null) {
                continue;
            }
            validObservations++;
            if (!attacker.alive()) {
                continue;
            }
            if (attacker.terminalFailed()) {
                terminalFailedAlive++;
            }
            if (attacker.inside()) {
                aliveInside++;
            } else {
                aliveOutside++;
                if (!attacker.finalWindowProgress()) {
                    outsideWithoutProgress++;
                }
            }
        }

        boolean allRegistered = registered == EXPECTED_ATTACKERS
                && observed.size() == EXPECTED_ATTACKERS
                && validObservations == EXPECTED_ATTACKERS;
        // The harness' existing entry detector uses a radius at least as large as
        // its current inside-wall radius. Both are sampled in the same per-attacker
        // census, so an alive-inside observation must also appear in the historical
        // entry count. This consistency check does not prove a physical wall crossing.
        boolean enoughEntered = entered >= MIN_ATTACKERS_ENTERED
                && entered <= EXPECTED_ATTACKERS
                && entered >= aliveInside;
        boolean atLeastOneAliveInside = aliveInside >= 1;
        boolean noTerminalFailures = terminalFailedAlive == 0;
        boolean outsideProgress = outsideWithoutProgress == 0;
        boolean accepted = allRegistered && enoughEntered && atLeastOneAliveInside
                && noTerminalFailures && outsideProgress;

        return new NavigationResult(registered, validObservations, entered, aliveInside, aliveOutside,
                outsideWithoutProgress, terminalFailedAlive, allRegistered, enoughEntered,
                atLeastOneAliveInside, noTerminalFailures, outsideProgress, accepted);
    }

    public static Result evaluateOverall(NavigationResult navigation, boolean c4Accepted) {
        NavigationResult measured = navigation == null
                ? evaluateNavigation(0, 0, List.of())
                : navigation;
        return new Result(measured, c4Accepted, measured.accepted() && c4Accepted);
    }
}
