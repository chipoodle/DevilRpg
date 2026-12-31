package com.chipoodle.devilrpg.guard.companion;

import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Authoritative server-side link between an owner player and one settlement guard
 * (design section 11.1). One record per player while the slot is occupied; the guard UUID is
 * unique across records that still hold a claim. {@code pendingTravelDimension} is non-null only
 * while a dimension relocation is retrying (section 11.3); it never duplicates the entity.
 */
public record CompanionRecord(
        UUID owner,
        UUID guard,
        int state,
        int specialization,
        @Nullable BlockPos origin,
        @Nullable String pendingTravelDimension) {

    public CompanionRecord(UUID owner, UUID guard, int state, int specialization,
            @Nullable BlockPos origin) {
        this(owner, guard, state, specialization, origin, null);
    }

    /** Returns a copy with a new lifecycle state. */
    public CompanionRecord withState(int newState) {
        return new CompanionRecord(owner, guard, newState, specialization, origin,
                pendingTravelDimension);
    }

    /** Returns a copy with the pending travel dimension set or cleared (null). */
    public CompanionRecord withPendingTravel(@Nullable String dimensionKey) {
        return new CompanionRecord(owner, guard, state, specialization, origin, dimensionKey);
    }
}
