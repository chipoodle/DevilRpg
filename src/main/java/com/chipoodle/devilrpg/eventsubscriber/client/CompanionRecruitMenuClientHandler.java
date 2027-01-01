package com.chipoodle.devilrpg.eventsubscriber.client;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.client.gui.screen.CompanionRecruitScreen;
import com.chipoodle.devilrpg.network.event.CloseCompanionRecruitScreenEvent;
import com.chipoodle.devilrpg.network.event.OpenCompanionRecruitScreenEvent;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/**
 * Physical-client handler for the guard-companion recruitment GUI (Fase 2b).
 *
 * <p>The S2C recruit payloads are registered on both dists, but their {@code handle} methods must
 * never touch {@code net.minecraft.client.*} at class-load time: the dedicated server rejects such
 * references during payload registration. Instead each payload handler posts a dist-safe event onto
 * {@code NeoForge.EVENT_BUS} and this client-only subscriber performs the actual
 * {@link net.minecraft.client.gui.screens.Screen} work. Because this class is annotated
 * {@code value = Dist.CLIENT}, a dedicated server never loads it, so referencing
 * {@link CompanionRecruitScreen} here is safe.
 */
@EventBusSubscriber(modid = DevilRpg.MODID, value = Dist.CLIENT)
public final class CompanionRecruitMenuClientHandler {

    private CompanionRecruitMenuClientHandler() {
    }

    @SubscribeEvent
    public static void onOpen(OpenCompanionRecruitScreenEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            minecraft.setScreen(new CompanionRecruitScreen(event.guardUuid(), event.guardName(),
                    event.role(), event.stats(), event.originX(), event.originY(), event.originZ()));
        }
    }

    @SubscribeEvent
    public static void onClose(CloseCompanionRecruitScreenEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof CompanionRecruitScreen screen
                && screen.matchesGuard(event.guardUuid())) {
            minecraft.setScreen(null);
        }
    }
}
