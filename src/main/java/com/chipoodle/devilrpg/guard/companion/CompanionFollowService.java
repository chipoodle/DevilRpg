package com.chipoodle.devilrpg.guard.companion;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Server-side runtime bridge between {@link CompanionRegistry}, {@link CompanionFollowPolicy} and
 * the guard entity's movement goal. All logic runs on the server thread (ticks, join events,
 * dimension changes). The follow policy is pure and stateless; this service owns the facts that
 * feed it each tick: the registry record, the owner's availability and location, and the guard's
 * loaded level. Movement is executed through the guard's existing {@code GuardCombatGoal} which
 * respects the single-authority rule (section 6.3): combat wins over follow when an enemy is
 * present; otherwise the guard follows the owner at a safe distance.
 */
public final class CompanionFollowService {
    private CompanionFollowService() {
    }

    /**
     * Resolves the follow facts for a guard's owner. Returns a record with the owner's current
     * status (online, dead, dimension) and the guard's current status (loaded, dimension).
     * Callers use this with {@link CompanionFollowPolicy#decide} to choose the action.
     */
    public static FollowFacts resolve(MinecraftServer server, Villager guard) {
        CompanionRegistry registry = CompanionRegistry.get(server);
        if (registry == null) {
            return FollowFacts.noCompanion();
        }
        Optional<CompanionRecord> maybeRecord = registry.findByGuard(guard.getUUID())
                .filter(record -> record.state() == CompanionState.COMPANION);
        if (maybeRecord.isEmpty()) {
            return FollowFacts.noCompanion();
        }
        CompanionRecord record = maybeRecord.get();
        ServerPlayer owner = server.getPlayerList().getPlayer(record.owner());
        boolean ownerOnline = owner != null;
        boolean ownerDead = ownerOnline && owner.isDeadOrDying();
        ResourceKey<Level> guardDim = levelKey(guard.level());
        ResourceKey<Level> ownerDim = ownerOnline ? levelKey(owner.level()) : null;
        boolean guardLoaded = !guard.isRemoved() && guard.level() != null;
        boolean guardWithOwner = ownerOnline && guardLoaded && guardDim != null
                && guardDim.equals(ownerDim);
        return new FollowFacts(true, record, owner, ownerOnline, ownerDead,
                guardLoaded, guardWithOwner, ownerDim);
    }

    /** Immutable snapshot of the facts that feed the follow policy for one tick. */
    public record FollowFacts(
            boolean hasCompanion,
            @Nullable CompanionRecord record,
            @Nullable ServerPlayer owner,
            boolean ownerOnline,
            boolean ownerDead,
            boolean guardLoaded,
            boolean guardWithOwner,
            @Nullable ResourceKey<Level> ownerDimension) {

        public static FollowFacts noCompanion() {
            return new FollowFacts(false, null, null, false, false, false, false, null);
        }

        /**
         * True when the policy should return WALK_TO_OWNER (guard must move toward owner).
         * Callers supply fresh guard/owner positions each tick; the service holds no cached facts.
         */
        public CompanionFollowPolicy.Action decideAction(ResourceKey<Level> guardDimension,
                BlockPos guardPos, BlockPos ownerPos) {
            if (!hasCompanion || record == null) {
                return CompanionFollowPolicy.Action.IDLE;
            }
            return CompanionFollowPolicy.decide(ownerOnline, ownerDead,
                    ownerDimension, guardDimension, guardPos, ownerPos);
        }
    }

    @Nullable
    private static ResourceKey<Level> levelKey(@Nullable net.minecraft.world.level.Level level) {
        if (level == null) {
            return null;
        }
        return level.dimension();
    }
}
