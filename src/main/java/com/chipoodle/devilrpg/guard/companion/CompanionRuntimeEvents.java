package com.chipoodle.devilrpg.guard.companion;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.guard.GuardIdentity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.Villager;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Runtime event wiring for the companion system (Fase 3). Bridges Minecraft/NeoForge events to the
 * companion services:
 * <ul>
 *   <li>Guard entity join → attempt pending dimension travel if the guard became loaded.</li>
 *   <li>Player dimension change → relocate companion guard to the new dimension.</li>
 *   <li>Guard death → mark the companion record as LOST (no resurrection; design section 12
 *       blocks resurrection until explicit user confirmation).</li>
 *   <li>Periodic reconciliation → safety net for guards in unloaded chunks.</li>
 * </ul>
 * All handlers are server-side only. The companion follow logic lives in
 * {@link CompanionFollowService} and is invoked from {@code GuardCombatGoal.tick()}, not here.
 */
@EventBusSubscriber(modid = DevilRpg.MODID)
public final class CompanionRuntimeEvents {
    private static final int RECONCILE_TICKS = 100;

    private CompanionRuntimeEvents() {
    }

    /**
     * When a guard entity joins a level (loads from disk or spawns), check if it has a pending
     * dimension travel that can now complete because the entity became available.
     */
    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (!(event.getEntity() instanceof Villager villager)) {
            return;
        }
        if (!GuardIdentity.esGuardia(villager)) {
            return;
        }
        // The guard joined; attempt any pending travel.
        if (event.getLevel() instanceof ServerLevel serverLevel) {
            CompanionTravelService.onGuardJoin(serverLevel, villager);
        }
    }

    /**
     * When a player changes dimension, relocate their companion guard to the new dimension.
     * This fires after the player has already moved; the service will attempt to teleport the
     * guard if it is loaded, or mark the travel as pending if the guard is in an unloaded chunk.
     */
    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        // The player is already in the new dimension; resolve the target from the player's level.
        // serverLevel() is the ServerPlayer accessor (level() returns the Level base type).
        ServerLevel newLevel = player.serverLevel();
        var targetDim = newLevel.dimension();
        boolean success = CompanionTravelService.onPlayerChangedDimension(player, targetDim);
        if (success) {
            DevilRpg.LOGGER.info("[CompanionTravel] player {} changed dimension; companion relocated",
                    player.getStringUUID());
        }
    }

    /**
     * When a guard dies, mark the companion record as LOST. The guard UUID is no longer valid;
     * the player must recruit a new guard from a settlement. No resurrection is implemented
     * (design section 12 blocks it until explicit user confirmation of cost/mechanics).
     */
    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Villager villager)) {
            return;
        }
        if (!GuardIdentity.esGuardia(villager)) {
            return;
        }
        MinecraftServer server = villager.getServer();
        if (server == null) {
            return;
        }
        CompanionRegistry registry = CompanionRegistry.get(server);
        if (registry == null) {
            return;
        }
        // Find the companion record for this guard UUID.
        @Nullable CompanionRecord record = registry.findByGuard(villager.getUUID()).orElse(null);
        if (record == null) {
            // Not a companion (garrison guard or unrecruited); nothing to do.
            return;
        }
        if (record.state() != CompanionState.COMPANION) {
            // Already lost or in another state; nothing to do.
            return;
        }
        // Mark the record as LOST.
        boolean lost = registry.markLost(record.owner(), villager.getUUID());
        if (lost) {
            DevilRpg.LOGGER.info("[Companion] guard {} died; marked as LOST for owner {}",
                    villager.getUUID(), record.owner());
        }
        // Clear any pending travel or attempt counter for this guard.
        CompanionTravelService.clearAttempts(villager.getUUID());
    }

    /**
     * Periodic reconciliation: every N ticks, check if any companion guards have become loaded
     * and can complete a pending travel. This is a safety net for guards that were in unloaded
     * chunks when the player changed dimension; once the chunk loads naturally (no forcing),
     * the guard join event or this tick handler will complete the travel.
     */
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % RECONCILE_TICKS != 0) {
            return;
        }
        MinecraftServer server = event.getServer();
        CompanionRegistry registry = CompanionRegistry.get(server);
        if (registry == null) {
            return;
        }
        // For each COMPANION record with a pending travel, check if the guard is now loaded.
        for (CompanionRecord record : registry.records()) {
            if (record.state() != CompanionState.COMPANION) {
                continue;
            }
            if (record.pendingTravelDimension() == null) {
                continue;
            }
            // The guard has a pending travel; try to find it and complete the travel.
            @Nullable Entity guardEntity = findGuardEntity(server, record.guard());
            if (guardEntity == null) {
                // Guard still not loaded; wait for the next tick or join event.
                continue;
            }
            // Guard is loaded; attempt travel.
            ServerPlayer owner = server.getPlayerList().getPlayer(record.owner());
            if (owner == null) {
                // Owner offline; wait for them to log in.
                continue;
            }
            // Attempt to relocate the guard to the owner's current dimension.
            boolean success = CompanionTravelService.onPlayerChangedDimension(owner,
                    owner.serverLevel().dimension());
            if (success) {
                DevilRpg.LOGGER.info("[CompanionTravel] reconciled pending travel for guard {}",
                        record.guard());
            }
        }
    }

    /**
     * Find a guard entity by UUID anywhere on the server (all loaded levels).
     * Returns null if the guard is not loaded or not found.
     */
    @Nullable
    private static Entity findGuardEntity(MinecraftServer server, UUID guardUUID) {
        for (ServerLevel level : server.getAllLevels()) {
            // Villager extends LivingEntity extends Entity; search all entities by UUID.
            // This is O(n) per level but only runs on reconcile ticks (every 100 ticks) and
            // on join events (rare). For a small number of companions this is acceptable.
            @Nullable Entity entity = level.getEntity(guardUUID);
            if (entity != null && entity instanceof Villager villager && GuardIdentity.esGuardia(villager)) {
                return entity;
            }
        }
        return null;
    }
}
