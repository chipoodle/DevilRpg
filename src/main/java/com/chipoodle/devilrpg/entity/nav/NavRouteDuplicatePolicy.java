package com.chipoodle.devilrpg.entity.nav;

import net.minecraft.core.BlockPos;

/**
 * Rejects an identical route only while the entity is still at the same origin from which that
 * route was accepted. A matching path signature alone is insufficient: short incremental routes
 * can legitimately keep the same signature while the entity advances one block at a time.
 */
public final class NavRouteDuplicatePolicy {
    private NavRouteDuplicatePolicy() {
    }

    public static boolean shouldReject(int candidateSignature, int previousSignature,
            BlockPos previousStart, BlockPos currentStart) {
        return candidateSignature == previousSignature
                && previousStart != null
                && currentStart != null
                && previousStart.equals(currentStart);
    }
}
