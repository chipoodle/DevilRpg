package com.chipoodle.devilrpg.world;

import com.chipoodle.devilrpg.DevilRpg;
import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Finishes starter-settlement generation shortly after a new world is created, once the player
 * login/chunk-entity event has returned to the normal server tick.
 */
@EventBusSubscriber(modid = DevilRpg.MODID)
public final class StarterSettlementRuntimeEvents {

    private StarterSettlementRuntimeEvents() {
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        StarterSettlementManager.tick(server.overworld(), server.getTickCount());
    }
}
