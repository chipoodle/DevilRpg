package com.chipoodle.devilrpg.eventsubscriber.client;

import com.chipoodle.devilrpg.DevilRpg;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Opt-in client capture for the Phase 1 interior/circulation review of the natural settlement.
 *
 * <p>Properties:
 * <ul>
 *   <li>{@code -Ddevilrpg.interiorVisualProbe=true} enables the probe;</li>
 *   <li>{@code -Ddevilrpg.interiorVisualProbe.root=<directory>} selects the report/output folder.</li>
 * </ul>
 * The probe never sends synthetic input. It uses the integrated server console (permission 4) to put
 * the local player in spectator at ground-level stations, waits for chunks/render to settle, captures
 * the render target with {@link Screenshot#takeScreenshot}, writes PNGs and stops the client. The
 * world must be a disposable copy whose datapack does not teleport the player. Stations are authored
 * for the natural {@code core_dark_oak} settlement at (2912..2936, -3696..-3672) of seed 42.
 */
@EventBusSubscriber(modid = DevilRpg.MODID, value = Dist.CLIENT)
public final class SettlementInteriorCaptureProbe {
    private static final boolean ENABLED = Boolean.getBoolean("devilrpg.interiorVisualProbe");
    private static final int WAIT_PLAYER_TIMEOUT_TICKS = 6000;
    private static final int SETTLE_TICKS = 140;
    private static final int FIRST_SETTLE_EXTRA_TICKS = 200;
    private static final int CLEANUP_INTERVAL_TICKS = 20;

    private record Station(String name, double x, double y, double z, float yaw, float pitch) {
    }

    private static final List<Station> STATIONS = List.of(
            new Station("courtyard-north-wall", 2924.5D, 72.0D, -3689.5D, 0.0F, 8.0F),
            new Station("courtyard-north-oblique", 2926.5D, 72.0D, -3689.5D, 21.0F, 10.0F),
            new Station("courtyard-path", 2924.0D, 72.0D, -3675.5D, 180.0F, 6.0F),
            new Station("courtyard-east", 2928.5D, 72.0D, -3682.5D, 90.0F, 4.0F),
            new Station("courtyard-southwest", 2917.5D, 72.0D, -3674.5D, 217.0F, 8.0F),
            new Station("facade-left-door", 2918.5D, 72.0D, -3674.5D, 180.0F, 4.0F),
            new Station("facade-right-door", 2930.5D, 72.0D, -3674.5D, 180.0F, 4.0F),
            new Station("building-left-interior", 2918.5D, 72.0D, -3683.5D, 0.0F, 0.0F),
            new Station("building-right-interior", 2930.5D, 72.0D, -3683.5D, 0.0F, 0.0F),
            new Station("gate-from-inside", 2924.0D, 72.0D, -3674.5D, 0.0F, 2.0F)
    );

    private static final List<String> CAPTURED = new ArrayList<>();
    private static int ticks;
    private static int settleTicks;
    private static int stationIndex;
    private static boolean active;
    private static boolean done;
    private static String playerName;
    private static Path outputDirectory;

    private SettlementInteriorCaptureProbe() {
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
            UUID uuid = mc.player.getUUID();
            ServerPlayer player = server.getPlayerList().getPlayer(uuid);
            if (player == null) {
                if (ticks >= WAIT_PLAYER_TIMEOUT_TICKS) {
                    finish(mc, "FAIL", "integrated server player not found for " + uuid);
                }
                return;
            }
            playerName = player.getName().getString();
            outputDirectory = Path.of(System.getProperty("devilrpg.interiorVisualProbe.root",
                    "build/visual-tests/reports/phase1-interior")).toAbsolutePath().normalize();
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
                    "gamerule doDaylightCycle false",
                    "gamerule doWeatherCycle false",
                    "difficulty peaceful",
                    "time set 6000",
                    "weather clear",
                    "gamemode spectator " + playerName,
                    "kill @e[type=devilrpg:aggressive_zombie]",
                    "kill @e[type=devilrpg:frost_vex]"
            ));
            active = true;
            stationIndex = 0;
            settleTicks = 0;
            teleportTo(server, STATIONS.get(0));
            return;
        }
        settleTicks++;
        if (stationIndex == 0 && settleTicks == 60) {
            // Lab-only legibility tweak, executed once the settlement chunk is loaded: keep the
            // authored campfire block but unlit so its smoke column does not cover the courtyard.
            runCommands(server, List.of("setblock 2924 71 -3683 minecraft:campfire[lit=false]"));
        }
        if (settleTicks % CLEANUP_INTERVAL_TICKS == 0) {
            runCommands(server, List.of(
                    "kill @e[type=devilrpg:aggressive_zombie]",
                    "kill @e[type=devilrpg:frost_vex]"
            ));
        }
        if (settleTicks < SETTLE_TICKS + (stationIndex == 0 ? FIRST_SETTLE_EXTRA_TICKS : 0)) {
            return;
        }
        Station station = STATIONS.get(stationIndex);
        if (!capture(mc, station)) {
            finish(mc, "FAIL", "could not capture " + station.name());
            return;
        }
        stationIndex++;
        if (stationIndex >= STATIONS.size()) {
            finish(mc, "CAPTURED", "stations=" + STATIONS.size());
            return;
        }
        settleTicks = 0;
        teleportTo(server, STATIONS.get(stationIndex));
    }

    private static void teleportTo(MinecraftServer server, Station station) {
        runCommands(server, List.of(
                "gamemode spectator " + playerName,
                "tp " + playerName + " " + station.x() + " " + station.y() + " " + station.z()
                        + " " + station.yaw() + " " + station.pitch()
        ));
    }

    private static void runCommands(MinecraftServer server, List<String> commands) {
        server.execute(() -> {
            CommandSourceStack source = server.createCommandSourceStack().withPermission(4);
            for (String command : commands) {
                server.getCommands().performPrefixedCommand(source, command);
            }
        });
    }

    private static boolean capture(Minecraft mc, Station station) {
        try {
            NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());
            int width = image.getWidth();
            int height = image.getHeight();
            try {
                File out = outputDirectory.resolve(station.name() + ".png").toFile();
                image.writeToFile(out);
            } finally {
                image.close();
            }
            CAPTURED.add(station.name() + ".png");
            DevilRpg.LOGGER.info("[INTERIOR CAPTURE] captured {} ({}x{})", station.name(), width, height);
            return true;
        } catch (Exception error) {
            DevilRpg.LOGGER.error("[INTERIOR CAPTURE] failed for {}", station.name(), error);
            return false;
        }
    }

    private static void finish(Minecraft mc, String verdict, String detail) {
        if (done) {
            return;
        }
        done = true;
        StringBuilder report = new StringBuilder();
        report.append("verdict=").append(verdict).append('\n');
        report.append("detail=").append(detail).append('\n');
        report.append("ticks=").append(ticks).append('\n');
        report.append("stations=").append(STATIONS.size()).append('\n');
        for (String file : CAPTURED) {
            report.append("captured=").append(file).append('\n');
        }
        try {
            if (outputDirectory != null) {
                Files.createDirectories(outputDirectory);
                Files.writeString(outputDirectory.resolve("client-result.txt"), report.toString(),
                        StandardCharsets.UTF_8);
            }
        } catch (Exception error) {
            DevilRpg.LOGGER.error("[INTERIOR CAPTURE] could not write result", error);
        }
        DevilRpg.LOGGER.info("[INTERIOR CAPTURE] {} {}", verdict, detail);
        mc.execute(mc::stop);
        Thread watchdog = new Thread(() -> {
            try {
                Thread.sleep(15_000L);
                Runtime.getRuntime().halt(0);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        }, "interior-capture-watchdog");
        watchdog.setDaemon(true);
        watchdog.start();
    }
}
