package com.chipoodle.devilrpg.eventsubscriber.client;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.entity.container.ShelterCraftingMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Opt-in client half: verifies the synchronized menu and vanilla screen without input simulation. */
@EventBusSubscriber(modid = DevilRpg.MODID, value = Dist.CLIENT)
public final class ShelterMenuClientProbe {
    private static final boolean ON = Boolean.getBoolean("devilrpg.shelterMenuProbe");
    private static final int OPEN_TIMEOUT_TICKS = 400;
    private static final int REQUIRED_STABLE_TICKS = 40;
    private static int ticks;
    private static int stableTicks;
    private static boolean finished;
    private static boolean sawMenu;
    private static int closedTicks;
    private static boolean closeRequested;

    private ShelterMenuClientProbe() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!ON || finished) return;
        Minecraft mc = Minecraft.getInstance();
        ticks++;

        if (mc.player != null && (mc.player.isDeadOrDying() || mc.screen instanceof DeathScreen)) {
            mc.player.connection.send(new ServerboundClientCommandPacket(
                    ServerboundClientCommandPacket.Action.PERFORM_RESPAWN));
            mc.setScreen(null);
            return;
        }
        if (mc.screen instanceof TitleScreen || mc.screen instanceof AccessibilityOnboardingScreen) {
            finish(mc, "BLOCKED", "unexpected title/onboarding screen");
            return;
        }
        if (mc.player != null && mc.level != null) {
            boolean correctMenu = mc.player.containerMenu instanceof ShelterCraftingMenu;
            boolean correctScreen = mc.screen instanceof CraftingScreen;
            boolean vanillaSlots = correctMenu && mc.player.containerMenu.slots.size() == 46;
            if (correctMenu && correctScreen && vanillaSlots) {
                sawMenu = true;
                stableTicks++;
                if (stableTicks >= REQUIRED_STABLE_TICKS && !closeRequested
                        && readServerResult().contains("closeReady=true")) {
                    closeRequested = true;
                    mc.player.closeContainer();
                }
                return;
            }
            if (sawMenu && mc.player.containerMenu == mc.player.inventoryMenu && mc.screen == null) {
                closedTicks++;
                if (stableTicks >= REQUIRED_STABLE_TICKS && closedTicks >= 5) {
                    String serverResult = readServerResult();
                    boolean serverPass = serverResult.contains("verdict=PASS");
                    finish(mc, serverPass ? "PASS" : "FAIL",
                            "CraftingScreen stable for " + stableTicks + " ticks; closed vanilla; server checks: "
                                    + serverResult.replace('\n', ' '));
                }
                return;
            }
            if (sawMenu && stableTicks < REQUIRED_STABLE_TICKS) {
                finish(mc, "FAIL", "menu/screen closed before stability window");
                return;
            }
        }
        if (ticks >= OPEN_TIMEOUT_TICKS) {
            finish(mc, "FAIL", "timed out waiting for ShelterCraftingMenu and CraftingScreen");
        }
    }

    private static String readServerResult() {
        try {
            Path root = Path.of(System.getProperty("devilrpg.shelterMenuProbe.root",
                    "build/visual-tests/shelter-menu-probe")).toAbsolutePath().normalize();
            return Files.readString(root.resolve("server-result.txt"), StandardCharsets.UTF_8);
        } catch (Exception error) {
            return "server-result-unavailable: " + error.getClass().getSimpleName();
        }
    }

    private static void finish(Minecraft mc, String verdict, String detail) {
        if (finished) return;
        finished = true;
        String result = "verdict=" + verdict + "\n"
                + "detail=" + detail + "\n"
                + "ticks=" + ticks + "\n"
                + "stableTicks=" + stableTicks + "\n";
        try {
            Path root = Path.of(System.getProperty("devilrpg.shelterMenuProbe.root",
                    "build/visual-tests/shelter-menu-probe")).toAbsolutePath().normalize();
            Files.createDirectories(root);
            Files.writeString(root.resolve("client-result.txt"), result, StandardCharsets.UTF_8);
        } catch (Exception error) {
            DevilRpg.LOGGER.error("[SHELTER_MENU_PROBE] Could not write client result", error);
        }
        DevilRpg.LOGGER.info("[SHELTER_MENU_PROBE] CLIENT {} {}", verdict, detail);
        mc.execute(mc::stop);
        Thread watchdog = new Thread(() -> {
            try {
                Thread.sleep(10_000L);
                Runtime.getRuntime().halt(0);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        }, "shelter-menu-probe-watchdog");
        watchdog.setDaemon(true);
        watchdog.start();
    }
}
