package com.chipoodle.devilrpg.guard.companion;

/**
 * Pure eligibility policy for recruiting a settlement guard (design section 7). The UI is only
 * presentation: the server re-validates every fact at confirmation time. The evaluation order is
 * deterministic so tests can freeze it: registry availability, guard validity, life, range,
 * garrison state, claims, then the player's single slot.
 *
 * <p>Pending product decisions are respected: recruitment has no cost (nothing to check here),
 * and no non-recruitable minimum is invented, so any garrison guard of a DevilRPG settlement is
 * eligible while the facts allow it.
 */
public final class CompanionRecruitmentPolicy {
    /**
     * Interaction range in squared blocks (8.0). Matches the vanilla-style interaction envelope
     * and is a starting point to be measured in runtime tests, not a final balance value.
     */
    public static final double INTERACTION_RANGE_SQR = 64.0D;

    private CompanionRecruitmentPolicy() {
    }

    /** Deterministic verdict of a recruitment attempt. */
    public enum Decision {
        ACCEPTED,
        REGISTRY_UNAVAILABLE,
        GUARD_NOT_SETTLEMENT_GUARD,
        GUARD_DEAD_OR_REMOVED,
        OUT_OF_RANGE,
        GUARD_NOT_IN_GARRISON,
        GUARD_ALREADY_CLAIMED,
        PLAYER_HAS_COMPANION,
        PLAYER_HAS_RESERVED
    }

    /**
     * Immutable facts gathered by the server at confirmation time. Every boolean is server
     * authority; the client never supplies any of them.
     */
    public record Facts(
            boolean guardIsSettlementGuard,
            boolean guardAliveAndPresent,
            int guardState,
            boolean guardHasOwnerTag,
            boolean guardClaimedByAnother,
            boolean playerHasActiveCompanion,
            boolean playerHasReservedCompanion,
            boolean withinRange) {

        /** Convenience for the common accepted case; tests may construct any combination. */
        public static Facts eligibleAndFree() {
            return new Facts(true, true, CompanionState.GARRISON, false, false, false, false, true);
        }
    }

    public static Decision evaluate(Facts facts) {
        if (!facts.guardIsSettlementGuard()) {
            return Decision.GUARD_NOT_SETTLEMENT_GUARD;
        }
        if (!facts.guardAliveAndPresent()) {
            return Decision.GUARD_DEAD_OR_REMOVED;
        }
        if (!facts.withinRange()) {
            return Decision.OUT_OF_RANGE;
        }
        if (facts.guardHasOwnerTag() || facts.guardClaimedByAnother()) {
            return Decision.GUARD_ALREADY_CLAIMED;
        }
        if (facts.guardState() != CompanionState.GARRISON) {
            return Decision.GUARD_NOT_IN_GARRISON;
        }
        if (facts.playerHasActiveCompanion()) {
            return Decision.PLAYER_HAS_COMPANION;
        }
        if (facts.playerHasReservedCompanion()) {
            return Decision.PLAYER_HAS_RESERVED;
        }
        return Decision.ACCEPTED;
    }

    /** True only for the accepted verdict; every other decision blocks the conversion. */
    public static boolean accepted(Decision decision) {
        return decision == Decision.ACCEPTED;
    }
}
