package com.chipoodle.devilrpg.eventsubscriber.client;

import com.chipoodle.devilrpg.DevilRpg;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Opt-in client visit used for the natural guard round-trip in a disposable world copy.
 *
 * <p>Properties:
 * <ul>
 *   <li>{@code -Ddevilrpg.guardRoundTripProbe=true} enables the probe;</li>
 *   <li>{@code -Ddevilrpg.guardRoundTripProbe.root=<directory>} report folder;</li>
 *   <li>{@code -Ddevilrpg.guardRoundTripProbe.x/y/z=<blocks>} spectator teleport target (near the
 *       settlement guards so their chunks become entity-ticking and their entities are persisted);</li>
 *   <li>{@code -Ddevilrpg.guardRoundTripProbe.settleTicks=<ticks>} wait before the flush (default 500);</li>
 *   <li>{@code -Ddevilrpg.guardRoundTripProbe.label=<text>} label written to the result file.</li>
 * </ul>
 * The probe never sends synthetic input. It runs the visit with the integrated server console, then
 * issues {@code save-all flush}, waits, writes a result and stops the client normally so the world
 * and its entity regions are saved. Guard join evidence comes from the opt-in
 * {@code -Ddevilrpg.guardJoinProbe=true} log in {@code logs/latest.log}.
 */
@EventBusSubscriber(modid = DevilRpg.MODID, value = Dist.CLIENT)
public final class SettlementGuardRoundTripClientProbe {
    private static final boolean ENABLED = Boolean.getBoolean("devilrpg.guardRoundTripProbe");
    private static final int WAIT_PLAYER_TIMEOUT_TICKS = 6000;
    private static final int SAVE_FLUSH_WAIT_TICKS = 100;

    private static int ticks;
    private static int settleTicks;
    private static int saveWaitTicks;
    private static boolean active;
    private static boolean saveSent;
    private static boolean done;
    private static String playerName;
    private static Path outputDirectory;

    private SettlementGuardRoundTripClientProbe() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!ENABLED || done) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ticks++;
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
            if (ticks >= WAIT_PLAYER_TIMEOUT_TICKS) {
                finish(mc, "FAIL", "player/world/integrated server not available after " + ticks + " ticks");
            }
            return;
        }
        MinecraftServer server = mc.getSingleplayerServer();
        if (!active) {
            ServerPlayer player = server.getPlayerList().getPlayer(mc.player.getUUID());
            if (player == null) {
                if (ticks >= WAIT_PLAYER_TIMEOUT_TICKS) {
                    finish(mc, "FAIL", "integrated server player not found");
                }
                return;
            }
            playerName = player.getName().getString();
            outputDirectory = Path.of(System.getProperty("devilrpg.guardRoundTripProbe.root",
                    "build/visual-tests/reports/guard-round-trip")).toAbsolutePath().normalize();
            double x = Double.parseDouble(System.getProperty("devilrpg.guardRoundTripProbe.x", "1836.5"));
            double y = Double.parseDouble(System.getProperty("devilrpg.guardRoundTripProbe.y", "86.0"));
            double z = Double.parseDouble(System.getProperty("devilrpg.guardRoundTripProbe.z", "1580.5"));
            try {
                Files.createDirectories(outputDirectory);
            } catch (Exception error) {
                finish(mc, "FAIL", "could not create output directory: " + error);
                return;
            }
            runCommands(server, List.of(
                    "gamerule sendCommandFeedback false",
                    "gamerule logAdminCommands false",
                    "gamerule doMobSpawning false",
                    "difficulty peaceful",
                    "time set 6000",
                    "weather clear",
                    "gamemode spectator " + playerName,
                    "tp " + playerName + " " + x + " " + y + " " + z + " 180 20"
            ));
            active = true;
            settleTicks = 0;
            return;
        }
        if (!saveSent) {
            settleTicks++;
            if (settleTicks % 40 == 0) {
                runCommands(server, List.of(
                        "kill @e[type=devilrpg:aggressive_zombie]",
                        "kill @e[type=devilrpg:frost_vex]"
                ));
            }
            int settleTarget = Integer.getInteger("devilrpg.guardRoundTripProbe.settleTicks", 500);
            if (settleTicks >= settleTarget) {
                runCommands(server, List.of("save-all flush"));
                saveSent = true;
                saveWaitTicks = 0;
            }
            return;
        }
        saveWaitTicks++;
        if (saveWaitTicks < SAVE_FLUSH_WAIT_TICKS) {
            return;
        }
        String label = System.getProperty("devilrpg.guardRoundTripProbe.label", "visit");
        finish(mc, "VISITED", "label=" + label + "; settleTicks=" + settleTicks + "; flushWait=" + saveWaitTicks);
    }

    private static void runCommands(MinecraftServer server, List<String> commands) {
        server.execute(() -> {
            CommandSourceStack source = server.createCommandSourceStack().withPermission(4);
            for (String command : commands) {
                server.getCommands().performPrefixedCommand(source, command);
            }
        });
    }

    private static void finish(Minecraft mc, String verdict, String detail) {
        if (done) {
            return;
        }
        done = true;
        String report = "verdict=" + verdict + "\ndetail=" + detail + "\nticks=" + ticks + "\n";
        try {
            if (outputDirectory != null) {
                Files.createDirectories(outputDirectory);
                Files.writeString(outputDirectory.resolve("client-result.txt"), report, StandardCharsets.UTF_8);
            }
        } catch (Exception error) {
            DevilRpg.LOGGER.error("[GUARD ROUND TRIP] could not write result", error);
        }
        DevilRpg.LOGGER.info("[GUARD ROUND TRIP] {} {}", verdict, detail);
        mc.execute(mc::stop);
        Thread watchdog = new Thread(() -> {
            try {
                Thread.sleep(15_000L);
                Runtime.getRuntime().halt(0);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        }, "guard-round-trip-watchdog");
        watchdog.setDaemon(true);
        watchdog.start();
    }
}
