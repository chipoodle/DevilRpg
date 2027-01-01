package com.chipoodle.devilrpg.guard.companion;

/**
 * Pure decision policy for server-side companion dimension travel (design section 11.3).
 * Callers feed fresh facts (record state, owner availability, guard load status) and receive the
 * single action the runtime should take this tick. No state is stored here; the runtime
 * ({@code CompanionTravelService}) owns the attempt counter and the persisted pending flag.
 *
 * <p>Rules, in priority order:
 * <ol>
 *   <li>Only COMPANION records travel; garrison/lost/reserved records are skipped.</li>
 *   <li>An offline or dead owner never triggers travel; the pending flag (if any) is preserved.</li>
 *   <li>A guard already loaded in the owner's dimension needs nothing: clear a stale pending flag.</li>
 *   <li>A guard loaded in another dimension travels now.</li>
 *   <li>A guard not loaded anywhere is marked pending; once the retry budget is exhausted the
 *       episode is given up (the flag is cleared) so the system never spins forever. The guard
 *       entity is never duplicated or destroyed by a failed attempt.</li>
 * </ol>
 */
public final class CompanionTravelPolicy {
    /** Maximum failed relocation attempts of one pending episode before giving up. */
    public static final int MAX_ATTEMPTS = 10;

    private CompanionTravelPolicy() {
    }

    /** Action the travel runtime should execute for one companion link this tick. */
    public enum Action {
        /** Nothing to do: no active companion record, or owner unavailable. */
        SKIP,
        /** The guard entity is loaded in another dimension: relocate it to the owner now. */
        TRAVEL_NOW,
        /** The guard entity is not loaded: mark the record pending and retry on later joins. */
        MARK_PENDING,
        /** The guard is already with the owner: clear a stale pending flag. */
        CLEAR_PENDING,
        /** The retry budget is exhausted: clear the pending flag and log the give-up. */
        GIVE_UP
    }

    /**
     * Pure decision function.
     *
     * @param recordIsCompanion true when the registry record exists and its state is COMPANION
     * @param ownerOnline       true when the owner player is online and loaded on this server
     * @param ownerDead         true when the owner player is dead (respawn pending)
     * @param guardLoaded       true when the guard entity was found in a loaded level
     * @param guardWithOwner    true when the loaded guard stands in the owner's dimension
     * @param pendingSet        true when the record already carries a pending travel flag
     * @param attemptsSoFar     failed relocation attempts of the current pending episode
     * @return the single action to execute
     */
    public static Action decide(boolean recordIsCompanion, boolean ownerOnline, boolean ownerDead,
            boolean guardLoaded, boolean guardWithOwner, boolean pendingSet, int attemptsSoFar) {
        // Rule 1: only active companion links travel.
        if (!recordIsCompanion) {
            return Action.SKIP;
        }
        // Rule 2: an unavailable owner never moves the guard; keep any pending flag untouched.
        if (!ownerOnline || ownerDead) {
            return Action.SKIP;
        }
        // Rule 3: the guard is loaded with the owner; a pending flag is stale.
        if (guardLoaded && guardWithOwner) {
            return pendingSet ? Action.CLEAR_PENDING : Action.SKIP;
        }
        // Rule 4: the guard is loaded elsewhere; relocate now.
        if (guardLoaded) {
            return Action.TRAVEL_NOW;
        }
        // Rule 5: the guard is not loaded; mark pending within the retry budget.
        if (attemptsSoFar >= MAX_ATTEMPTS) {
            return Action.GIVE_UP;
        }
        return Action.MARK_PENDING;
    }

    /** Convenience: true only when the decision is TRAVEL_NOW. */
    public static boolean shouldTravelNow(boolean recordIsCompanion, boolean ownerOnline, boolean ownerDead,
            boolean guardLoaded, boolean guardWithOwner, boolean pendingSet, int attemptsSoFar) {
        return decide(recordIsCompanion, ownerOnline, ownerDead, guardLoaded, guardWithOwner,
                pendingSet, attemptsSoFar) == Action.TRAVEL_NOW;
    }
}
