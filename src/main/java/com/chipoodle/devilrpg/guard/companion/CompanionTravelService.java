package com.chipoodle.devilrpg.guard.companion;

import com.chipoodle.devilrpg.DevilRpg;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Server-side runtime for companion dimension travel (design section 11.3). Owns the pending flag
 * and the attempt counter that the pure {@link CompanionTravelPolicy} consumes. All logic runs on
 * the server thread: dimension change events, tick events, and join events. The travel policy is
 * stateless; this service owns the episode state (attempts, pending flag).
 *
 * <p>Travel rules (design 11.3):
 * <ul>
 *   <li>Only COMPANION records travel; garrison/lost/reserved are skipped.</li>
 *   <li>An offline or dead owner never triggers travel; the pending flag is preserved.</li>
 *   <li>A guard already loaded in the owner's dimension needs nothing: clear a stale pending flag.</li>
 *   <li>A guard loaded in another dimension travels now via {@code changeDimension}.</li>
 *   <li>A guard not loaded anywhere is marked pending; once the retry budget is exhausted the
 *       episode is given up (the flag is cleared) so the system never spins forever.</li>
 *   <li>No permanent chunk tickets. The guard entity is never duplicated or destroyed.</li>
 * </ul>
 *
 * <p>Design note: this is NOT a copy of the minion travel system. The guard is a Villager with
 * its own contract (single movement authority, no ITamableEntity, no soul binding). The minion
 * system uses EntityTravelToDimensionEvent + restoreStoredMinions + bringMinionsToPlayer; the
 * companion system uses a simpler policy-driven approach with a pending flag and retry budget.
 */
public final class CompanionTravelService {
    /** Attempt counter per guard UUID; cleared on success or give-up. Not persisted (episode-local). */
    private static final Map<UUID, Integer> ATTEMPTS = new HashMap<>();

    private CompanionTravelService() {
    }

    /**
     * Called when a player changes dimension (after the change, in the new level).
     * Resolves the companion record for the player and attempts to relocate the guard if needed.
     *
     * @param player    the player who just changed dimension (already in the target level)
     * @param targetDim the dimension key the player is now in
     * @return true when travel succeeded, pending was cleared, or nothing was needed
     */
    public static boolean onPlayerChangedDimension(ServerPlayer player, ResourceKey<Level> targetDim) {
        MinecraftServer server = player.getServer();
        if (server == null) {
            return false;
        }
        CompanionRegistry registry = CompanionRegistry.get(server);
        if (registry == null) {
            return false;
        }
        Optional<CompanionRecord> maybeRecord = registry.recordFor(player.getUUID())
                .filter(record -> record.state() == CompanionState.COMPANION);
        if (maybeRecord.isEmpty()) {
            return false;
        }
        CompanionRecord record = maybeRecord.get();
        UUID guardUUID = record.guard();
        ServerLevel targetLevel = server.getLevel(targetDim);
        if (targetLevel == null) {
            return false;
        }

        // Resolve the guard entity if loaded anywhere on this server.
        @Nullable Entity guardEntity = findGuardEntity(server, guardUUID);
        boolean guardLoaded = guardEntity != null;
        boolean guardWithOwner = guardLoaded && guardEntity.level() == targetLevel;
        boolean pendingSet = record.pendingTravelDimension() != null;
        int attemptsSoFar = ATTEMPTS.getOrDefault(guardUUID, 0);

        CompanionTravelPolicy.Action action = CompanionTravelPolicy.decide(
                true,  // recordIsCompanion (already filtered above)
                true,  // ownerOnline (player is online by definition here)
                player.isDeadOrDying(),
                guardLoaded,
                guardWithOwner,
                pendingSet,
                attemptsSoFar);

        return switch (action) {
            case SKIP -> false;
            case TRAVEL_NOW -> {
                boolean success = travelNow(guardEntity, player, targetLevel);
                if (success) {
                    ATTEMPTS.remove(guardUUID);
                    registry.setPendingTravel(guardUUID, null);
                }
                yield success;
            }
            case MARK_PENDING -> {
                String dimKey = targetDim.location().toString();
                registry.setPendingTravel(guardUUID, dimKey);
                ATTEMPTS.put(guardUUID, attemptsSoFar + 1);
                yield false;
            }
            case CLEAR_PENDING -> {
                registry.setPendingTravel(guardUUID, null);
                ATTEMPTS.remove(guardUUID);
                yield true;
            }
            case GIVE_UP -> {
                registry.setPendingTravel(guardUUID, null);
                ATTEMPTS.remove(guardUUID);
                DevilRpg.LOGGER.warn("[CompanionTravel] gave up for guard {} after {} attempts",
                        guardUUID, attemptsSoFar);
                yield false;
            }
        };
    }

    /**
     * Called on guard entity join (EntityJoinLevelEvent) to check if a pending travel can now
     * complete because the guard entity became loaded.
     */
    public static void onGuardJoin(ServerLevel level, Entity entity) {
        if (!(entity instanceof net.minecraft.world.entity.npc.Villager)) {
            return;
        }
        MinecraftServer server = level.getServer();
        if (server == null) {
            return;
        }
        CompanionRegistry registry = CompanionRegistry.get(server);
        if (registry == null) {
            return;
        }
        Optional<CompanionRecord> maybeRecord = registry.findByGuard(entity.getUUID())
                .filter(record -> record.state() == CompanionState.COMPANION
                        && record.pendingTravelDimension() != null);
        if (maybeRecord.isEmpty()) {
            return;
        }
        CompanionRecord record = maybeRecord.get();
        ServerPlayer owner = server.getPlayerList().getPlayer(record.owner());
        if (owner == null || owner.isDeadOrDying()) {
            return;
        }
        // Guard is now loaded and owner is online: attempt travel.
        int attemptsSoFar = ATTEMPTS.getOrDefault(entity.getUUID(), 0);
        boolean guardWithOwner = entity.level() == owner.level();
        if (guardWithOwner) {
            // Already with the owner: clear stale pending.
            registry.setPendingTravel(entity.getUUID(), null);
            ATTEMPTS.remove(entity.getUUID());
            return;
        }
        ServerLevel ownerLevel = owner.level() instanceof ServerLevel sl ? sl : null;
        if (ownerLevel == null) {
            return;
        }
        boolean success = travelNow(entity, owner, ownerLevel);
        if (success) {
            ATTEMPTS.remove(entity.getUUID());
            registry.setPendingTravel(entity.getUUID(), null);
        } else {
            ATTEMPTS.put(entity.getUUID(), attemptsSoFar + 1);
            if (attemptsSoFar + 1 >= CompanionTravelPolicy.MAX_ATTEMPTS) {
                registry.setPendingTravel(entity.getUUID(), null);
                ATTEMPTS.remove(entity.getUUID());
                DevilRpg.LOGGER.warn("[CompanionTravel] gave up on join for guard {} after {} attempts",
                        entity.getUUID(), attemptsSoFar + 1);
            }
        }
    }

    /**
     * Attempts to relocate a loaded guard to the target level using {@code changeDimension}.
     * Returns true on success. On failure the entity is left intact (no duplication, no destruction).
     */
    private static boolean travelNow(@Nullable Entity guardEntity, ServerPlayer player, ServerLevel targetLevel) {
        if (guardEntity == null) {
            return false;
        }
        Entity oldEntity = guardEntity;
        @Nullable Entity moved;
        try {
            moved = guardEntity.changeDimension(
                    new DimensionTransition(targetLevel, player, DimensionTransition.DO_NOTHING));
        } catch (Exception e) {
            DevilRpg.LOGGER.warn("[CompanionTravel] changeDimension threw for guard {}",
                    guardEntity.getUUID(), e);
            return false;
        }
        if (moved == null) {
            DevilRpg.LOGGER.warn("[CompanionTravel] changeDimension returned null for guard {}",
                    guardEntity.getUUID());
            return false;
        }
        // Defense against duplication: if the origin entity is still alive, discard it.
        if (oldEntity != moved && !oldEntity.isRemoved()) {
            DevilRpg.LOGGER.warn("[CompanionTravel] origin {} still alive after changeDimension; discarding",
                    oldEntity.getUUID());
            oldEntity.discard();
        }
        placeSafely(moved, targetLevel, player);
        return true;
    }

    /**
     * Places the entity safely near the player, avoiding portals, lava, fire, and collision issues.
     * Searches a spiral pattern (radius 0..3) around the player's feet position.
     * Design 11.3: "Validar suelo, espacio de colision, liquido peligroso, fuego y altura."
     */
    private static void placeSafely(Entity entity, ServerLevel level, ServerPlayer player) {
        entity.resetFallDistance();
        BlockPos base = player.blockPosition();
        for (int radius = 0; radius <= 3; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    // Only process the perimeter of each ring (skip interior).
                    if (radius > 0 && Math.max(Math.abs(dx), Math.abs(dz)) != radius) {
                        continue;
                    }
                    BlockPos pos = base.offset(dx, 0, dz);
                    if (isUnsafe(level, pos)) {
                        continue;
                    }
                    double tx = pos.getX() + 0.5D;
                    double ty = pos.getY();
                    double tz = pos.getZ() + 0.5D;
                    double ox = tx - entity.getX();
                    double oy = ty - entity.getY();
                    double oz = tz - entity.getZ();
                    if (level.noCollision(entity, entity.getBoundingBox().move(ox, oy, oz))) {
                        entity.teleportTo(tx, ty, tz);
                        entity.setDeltaMovement(Vec3.ZERO);
                        return;
                    }
                }
            }
        }
        // Fallback: teleport to the player's exact position if no safe spot found in radius 3.
        entity.teleportTo(player.getX(), player.getY(), player.getZ());
        entity.setDeltaMovement(Vec3.ZERO);
    }

    /**
     * Returns true when the position is unsafe: portal, lava, fire, or no solid floor below.
     * Design 11.3: "Validar suelo, espacio de colision, liquido peligroso, fuego y altura."
     */
    private static boolean isUnsafe(ServerLevel level, BlockPos pos) {
        BlockPos above = pos.above();
        BlockPos below = pos.below();
        // Portal check (feet and head level).
        if (level.getBlockState(pos).is(Blocks.NETHER_PORTAL)
                || level.getBlockState(above).is(Blocks.NETHER_PORTAL)) {
            return true;
        }
        // Dangerous liquid check (feet and below).
        if (level.getBlockState(pos).is(Blocks.LAVA)
                || level.getBlockState(below).is(Blocks.LAVA)) {
            return true;
        }
        // Fire check (feet and below).
        if (level.getBlockState(pos).is(Blocks.FIRE)
                || level.getBlockState(below).is(Blocks.FIRE)) {
            return true;
        }
        // Solid floor required below.
        if (!level.getBlockState(below).blocksMotion()) {
            return true;
        }
        return false;
    }

    /** Finds the guard entity by UUID in any loaded level on this server. */
    @Nullable
    private static Entity findGuardEntity(MinecraftServer server, UUID guardUUID) {
        for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(guardUUID);
            if (entity != null && !entity.isRemoved()) {
                return entity;
            }
        }
        return null;
    }

    /** Clears the attempt counter for a guard (call on successful travel or record removal). */
    public static void clearAttempts(UUID guardUUID) {
        ATTEMPTS.remove(guardUUID);
    }
}
