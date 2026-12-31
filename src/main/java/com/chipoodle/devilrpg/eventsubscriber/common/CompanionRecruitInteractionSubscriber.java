package com.chipoodle.devilrpg.eventsubscriber.common;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.guard.GuardIdentity;
import com.chipoodle.devilrpg.guard.companion.CompanionNbt;
import com.chipoodle.devilrpg.guard.companion.CompanionRecruitmentService;
import com.chipoodle.devilrpg.guard.companion.CompanionState;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.Villager;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Right-click on a garrisoned settlement guard opens the companion recruitment flow (Fase 2b).
 * Server-authoritative: the client never decides eligibility and the service re-validates at
 * confirm time. Guards already recruited (state != GARRISON) are ignored so minion/vanilla
 * interactions keep their contract.
 */
@EventBusSubscriber(modid = DevilRpg.MODID)
public final class CompanionRecruitInteractionSubscriber {

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onGuardEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (!(event.getTarget() instanceof Villager villager)) {
            return;
        }
        if (!GuardIdentity.esGuardia(villager)) {
            return;
        }
        if (CompanionNbt.stateOf(villager.getPersistentData()) != CompanionState.GARRISON) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        event.setCanceled(true);
        CompanionRecruitmentService.requestRecruitment(player, villager);
    }

    private CompanionRecruitInteractionSubscriber() {
    }
}
