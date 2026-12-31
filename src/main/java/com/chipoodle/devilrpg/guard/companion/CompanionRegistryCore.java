package com.chipoodle.devilrpg.guard.companion;

import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Pure server-side index of companion links (design sections 7.3 and 11.1): one occupying record
 * per player and a unique claim per guard. All mutations happen on the server thread (packet
 * handling or ticks), which is what provides the mutual exclusion between two players recruiting
 * the same guard almost simultaneously; no locking is needed beyond that single-threaded rule.
 *
 * <p>This class is deliberately mechanical: the recruitment policy decides eligibility, the
 * registry SavedData persists the result, and this core only enforces the slot/claim invariants
 * so both can be tested headlessly.
 */
public final class CompanionRegistryCore {
    private final Map<UUID, CompanionRecord> byOwner = new LinkedHashMap<>();
    private final Map<UUID, UUID> ownerByGuard = new HashMap<>();

    /**
     * Atomically claims the guard for the player. Rejects invalid input, a player whose slot is
     * already occupied (companion or reserved), a guard already claimed by any record, and a
     * re-recruitment of the player's own current companion. A LOST record of the same player is
     * replaced, freeing the slot for a new guard.
     */
    public boolean tryAcquire(CompanionRecord candidate) {
        if (!isValidCandidate(candidate)) {
            return false;
        }
        CompanionRecord existingForOwner = byOwner.get(candidate.owner());
        if (existingForOwner != null && CompanionState.occupiesPlayerSlot(existingForOwner.state())) {
            return false;
        }
        UUID existingOwner = ownerByGuard.get(candidate.guard());
        if (existingOwner != null) {
            CompanionRecord existingForGuard = byOwner.get(existingOwner);
            if (existingForGuard == null || CompanionState.occupiesPlayerSlot(existingForGuard.state())) {
                return false;
            }
        }
        if (existingForOwner != null && existingForOwner.guard().equals(candidate.guard())
                && CompanionState.occupiesPlayerSlot(existingForOwner.state())) {
            return false;
        }
        byOwner.put(candidate.owner(), candidate);
        ownerByGuard.put(candidate.guard(), candidate.owner());
        return true;
    }

    /**
     * Restores previously persisted records during load; invalid entries are skipped. LOST records
     * are restored too so the audit trail survives reloads (they never occupy a slot or block a
     * new claim because their guard UUID is not reused).
     */
    public void loadFrom(Collection<CompanionRecord> records) {
        byOwner.clear();
        ownerByGuard.clear();
        for (CompanionRecord record : records) {
            if (!isPersistable(record)) {
                continue;
            }
            byOwner.put(record.owner(), record);
            ownerByGuard.put(record.guard(), record.owner());
        }
    }

    public Optional<CompanionRecord> recordFor(UUID owner) {
        return Optional.ofNullable(byOwner.get(owner));
    }

    public Optional<CompanionRecord> findByGuard(UUID guard) {
        UUID owner = ownerByGuard.get(guard);
        return owner == null ? Optional.empty() : Optional.ofNullable(byOwner.get(owner));
    }

    /**
     * Marks the record of the given guard for the given owner as LOST. Keeps both indexes for
     * audit; the player slot is freed because LOST does not occupy it. Returns false when the
     * record does not exist or does not match.
     */
    public boolean markLost(UUID owner, UUID guard) {
        CompanionRecord record = byOwner.get(owner);
        if (record == null || !record.guard().equals(guard)
                || !CompanionState.occupiesPlayerSlot(record.state())) {
            return false;
        }
        byOwner.put(owner, record.withState(CompanionState.LOST));
        return true;
    }

    /** Sets or clears (null) the pending dimension travel of a guard's record. */
    public boolean setPendingTravel(UUID guard, @Nullable String dimensionKey) {
        UUID owner = ownerByGuard.get(guard);
        if (owner == null) {
            return false;
        }
        CompanionRecord record = byOwner.get(owner);
        if (record == null) {
            return false;
        }
        byOwner.put(owner, record.withPendingTravel(dimensionKey));
        return true;
    }

    public Collection<CompanionRecord> records() {
        return List.copyOf(byOwner.values());
    }

    public int size() {
        return byOwner.size();
    }

    private boolean isValidCandidate(CompanionRecord candidate) {
        return isPersistable(candidate) && CompanionState.occupiesPlayerSlot(candidate.state());
    }

    private boolean isPersistable(CompanionRecord candidate) {
        if (candidate == null || candidate.owner() == null || candidate.guard() == null) {
            return false;
        }
        int state = candidate.state();
        if (state != CompanionState.COMPANION && state != CompanionState.FALLEN_RESERVED
                && state != CompanionState.LOST) {
            return false;
        }
        return CompanionSpecialization.isValid(candidate.specialization());
    }
}
