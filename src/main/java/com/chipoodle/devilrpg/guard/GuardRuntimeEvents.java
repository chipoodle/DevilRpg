package com.chipoodle.devilrpg.guard;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.entity.SculkCultivatorEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.Villager;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Runtime wiring of the retained guards. Goals are not serialized, so every loaded guard gets its
 * independent goal/stats/loadout restored here. Also neutralizes any legacy lair guardian loaded
 * from an old world: those entities remain registered/loadable but are inert.
 */
@EventBusSubscriber(modid = DevilRpg.MODID)
public final class GuardRuntimeEvents {
    private static final int RESCAN_TICKS = 40;

    private GuardRuntimeEvents() {
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (event.getEntity() instanceof SculkCultivatorEntity guardian) {
            // Old lair guardians stay in old saves, but no longer run their lair AI.
            guardian.setNoAi(true);
            guardian.setSilent(true);
            return;
        }
        if (event.getEntity() instanceof Villager villager && GuardIdentity.esGuardia(villager)) {
            if (Boolean.getBoolean("devilrpg.guardJoinProbe")) {
                GuardService.installGuardRuntime(villager);
                long combatGoals = villager.goalSelector.getAvailableGoals().stream()
                        .filter(goal -> goal.getGoal() instanceof GuardCombatGoal).count();
                DevilRpg.LOGGER.info("[GUARD JOIN] uuid={} loadedFromDisk={} role={} post={} pos={} "
                                + "combatGoals={}",
                        villager.getUUID(), event.loadedFromDisk(), GuardIdentity.tipoDe(villager),
                        villager.getPersistentData().getInt(GuardTags.POST), villager.blockPosition(),
                        combatGoals);
                return;
            }
            GuardService.installGuardRuntime(villager);
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % RESCAN_TICKS != 0) {
            return;
        }
        for (ServerLevel level : event.getServer().getAllLevels()) {
            for (ServerPlayer player : level.players()) {
                for (Villager guard : level.getEntitiesOfClass(Villager.class,
                        player.getBoundingBox().inflate(64.0D), GuardIdentity::esGuardia)) {
                    GuardService.installGuardRuntime(guard);
                }
            }
        }
    }
}
