package com.chipoodle.devilrpg.guard.companion;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Pure policy deciding when a companion guard should move to follow its owner player. No state is
 * stored here; callers pass fresh facts every tick. The guard is kept at a useful follow distance
 * without constantly pushing the player, without chasing forever, and without competing with
 * combat (which has higher priority inside GuardCombatGoal).
 *
 * <p>Design section 6.2: "La distancia deseada de seguimiento de 3–5 bloques es una propuesta
 * inicial de UX." The guard walks when the owner is farther than {@link #FOLLOW_STOP_SQR} and
 * stops when within it. If the owner is offline, dead, or in another dimension, the guard waits
 * (IDLE) instead of chasing. A hard leash ({@link #FOLLOW_LEASH_SQR}) prevents infinite chasing.
 * Dimension relocation is owned exclusively by CompanionTravelService (section 11.3); follow never
 * crosses dimensions by itself.
 *
 * <p>Section 6.3 requires a single authority for movement; this policy is consulted from within
 * {@code GuardCombatGoal.tick()} only when {@code enemy == null}, so combat always wins.
 */
public final class CompanionFollowPolicy {
    /** Walk threshold: the guard walks toward the owner once farther than 3 blocks (squared). */
    public static final double FOLLOW_STOP_SQR = 9.0D;

    /**
     * Hard leash: beyond 64 blocks (squared) the guard gives up and waits. Prevents chasing
     * across unloaded chunks or into the void; the guard resumes when the owner returns in range.
     */
    public static final double FOLLOW_LEASH_SQR = 4096.0D;

    /** Follow walk speed; calm (matches patrol) so the guard does not bump the player. */
    public static final float FOLLOW_SPEED = 0.45F;

    private CompanionFollowPolicy() {
    }

    /** Decision returned by {@link #decide}; the goal maps each value to a navigation call. */
    public enum Action {
        /** Walk toward the owner's current position. */
        WALK_TO_OWNER,
        /** Stop navigation: already close enough, or owner beyond the hard leash. */
        STOP,
        /** Wait in place: owner offline, dead, or in another dimension. */
        IDLE
    }

    /**
     * Pure decision function over fresh facts.
     *
     * @param ownerOnline      true when the owner player is online and loaded on this server
     * @param ownerDead        true when the owner player is dead (respawn pending)
     * @param ownerDimension   dimension key of the owner (null when offline/unknown)
     * @param guardDimension   dimension key where the guard currently stands (never null)
     * @param guardPos         the guard's current block position
     * @param ownerPos         the owner's current block position (last known when offline)
     * @return WALK_TO_OWNER, STOP or IDLE
     */
    public static Action decide(boolean ownerOnline, boolean ownerDead,
            @Nullable ResourceKey<Level> ownerDimension, ResourceKey<Level> guardDimension,
            BlockPos guardPos, BlockPos ownerPos) {
        // Rule 1: owner unavailable (offline/dead) → wait.
        if (!ownerOnline || ownerDead) {
            return Action.IDLE;
        }
        // Rule 2: owner in another dimension → wait; travel is owned by CompanionTravelService.
        if (ownerDimension == null || !ownerDimension.equals(guardDimension)) {
            return Action.IDLE;
        }
        double dx = guardPos.getX() - ownerPos.getX();
        double dz = guardPos.getZ() - ownerPos.getZ();
        double distanceSqr = dx * dx + dz * dz;
        // Rule 3: beyond the hard leash → stop chasing (resume when the owner returns in range).
        if (distanceSqr > FOLLOW_LEASH_SQR) {
            return Action.STOP;
        }
        // Rule 4: already close enough → stop (no constant pushing of the player).
        if (distanceSqr <= FOLLOW_STOP_SQR) {
            return Action.STOP;
        }
        return Action.WALK_TO_OWNER;
    }

    /** Convenience: true only when the decision is WALK_TO_OWNER. */
    public static boolean shouldWalkToOwner(boolean ownerOnline, boolean ownerDead,
            @Nullable ResourceKey<Level> ownerDimension, ResourceKey<Level> guardDimension,
            BlockPos guardPos, BlockPos ownerPos) {
        return decide(ownerOnline, ownerDead, ownerDimension, guardDimension, guardPos, ownerPos)
                == Action.WALK_TO_OWNER;
    }
}
