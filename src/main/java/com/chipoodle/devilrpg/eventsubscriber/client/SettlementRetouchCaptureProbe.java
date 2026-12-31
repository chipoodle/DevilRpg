package com.chipoodle.devilrpg.eventsubscriber.client;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.world.StarterSettlementManager;
import com.chipoodle.devilrpg.world.StarterSettlementSavedData;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.Vec3;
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
import java.util.Locale;
import java.util.UUID;

/**
 * Opt-in client capture of the enlarged starter settlement (no synthetic input).
 *
 * <p>Enable only on a disposable copy of a world containing a starter settlement:
 * {@code -Ddevilrpg.retouchVisualProbe=true} and optionally
 * {@code -Ddevilrpg.retouchVisualProbe.root=<directory>}. Stations are authored in template-local
 * coordinates and transformed with the actual piece origin/rotation, so the same probe works on
 * every generated variant. It uses the integrated server console to put the player in spectator at
 * each station, waits for the render to settle, writes PNGs with {@link Screenshot#takeScreenshot}
 * and stops the client with a watchdog.
 */
@EventBusSubscriber(modid = DevilRpg.MODID, value = Dist.CLIENT)
public final class SettlementRetouchCaptureProbe {
    private static final boolean ENABLED = Boolean.getBoolean("devilrpg.retouchVisualProbe");
    private static final int WAIT_PLAYER_TIMEOUT_TICKS = 6_000;
    private static final int SETTLE_TICKS = 100;
    private static final int FIRST_SETTLE_EXTRA_TICKS = 220;

    private record LocalStation(String name, double cameraX, double cameraY, double cameraZ,
                                double targetX, double targetY, double targetZ) {
    }

    private record Station(String name, double x, double y, double z, float yaw, float pitch) {
    }

    private static final List<LocalStation> LOCAL_STATIONS = List.of(
            new LocalStation("aerial-south", 24.5D, 36.0D, 60.5D, 24.5D, 9.0D, 24.5D),
            new LocalStation("aerial-north", 24.5D, 34.0D, -11.5D, 24.5D, 9.0D, 24.5D),
            new LocalStation("aerial-east", 60.5D, 32.0D, 24.5D, 24.5D, 9.0D, 24.5D),
            new LocalStation("aerial-west", -11.5D, 32.0D, 24.5D, 24.5D, 9.0D, 24.5D),
            new LocalStation("top-down", 24.5D, 50.0D, 24.5D, 24.5D, 2.0D, 24.5D),
            new LocalStation("gate-outside", 24.5D, 5.62D, 52.5D, 24.5D, 6.0D, 43.0D),
            new LocalStation("gate-courtyard", 24.5D, 5.62D, 41.5D, 24.5D, 5.5D, 24.5D),
            new LocalStation("plaza", 26.5D, 5.62D, 34.5D, 22.0D, 5.0D, 25.0D),
            new LocalStation("hall-courtyard", 24.5D, 5.62D, 21.5D, 24.5D, 6.0D, 9.0D),
            new LocalStation("stair-west", 8.5D, 5.62D, 38.5D, 8.5D, 9.5D, 29.0D),
            new LocalStation("rampart-west", 8.5D, 12.62D, 27.5D, 6.5D, 11.5D, 7.0D),
            new LocalStation("rampart-north", 24.5D, 12.62D, 5.5D, 9.0D, 11.5D, 5.5D),
            new LocalStation("gate-walkway", 24.5D, 12.62D, 45.5D, 24.5D, 11.5D, 30.0D),
            new LocalStation("hall-interior", 24.5D, 5.62D, 16.5D, 24.5D, 5.2D, 9.0D),
            new LocalStation("wing-west-interior", 12.5D, 5.62D, 28.5D, 19.0D, 5.2D, 29.0D),
            new LocalStation("wing-east-interior", 36.5D, 5.62D, 28.5D, 29.0D, 5.2D, 29.0D),
            new LocalStation("shed-west-interior", 12.5D, 5.62D, 38.5D, 17.5D, 5.2D, 38.0D)
    );

    private static final List<String> CAPTURED = new ArrayList<>();
    private static int ticks;
    private static int settleTicks;
    private static int stationIndex;
    private static boolean active;
    private static boolean done;
    private static String playerName;
    private static Path outputDirectory;
    private static BlockPos starter;
    private static BlockPos pieceOrigin;
    private static Rotation pieceRotation;
    private static List<Station> stations = List.of();
    private static String failure = "";

    private SettlementRetouchCaptureProbe() {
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
                fail(mc, "player/world/integrated server not available after " + ticks + " ticks");
            }
            return;
        }
        MinecraftServer server = mc.getSingleplayerServer();
        if (!active) {
            UUID uuid = mc.player.getUUID();
            ServerPlayer player = server.getPlayerList().getPlayer(uuid);
            if (player == null) {
                if (ticks >= WAIT_PLAYER_TIMEOUT_TICKS) {
                    fail(mc, "integrated server player not found for " + uuid);
                }
                return;
            }
            playerName = player.getName().getString();
            outputDirectory = Path.of(System.getProperty("devilrpg.retouchVisualProbe.root",
                    "build/visual-tests/reports/settlement-retouch")).toAbsolutePath().normalize();
            try {
                Files.createDirectories(outputDirectory);
            } catch (Exception error) {
                fail(mc, "could not create output directory: " + error);
                return;
            }
            try {
                prepareStations(server);
            } catch (RuntimeException error) {
                fail(mc, "could not resolve starter settlement: " + error);
                return;
            }
            if (stations.isEmpty()) {
                fail(mc, "starter settlement or its structure piece was not found");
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
                    "gamemode spectator " + playerName
            ));
            active = true;
            mc.options.hideGui = true;
            stationIndex = 0;
            settleTicks = 0;
            teleportTo(server, stations.get(0));
            return;
        }
        settleTicks++;
        if (settleTicks < SETTLE_TICKS + (stationIndex == 0 ? FIRST_SETTLE_EXTRA_TICKS : 0)) {
            return;
        }
        Station station = stations.get(stationIndex);
        if (!capture(mc, station)) {
            fail(mc, "could not capture " + station.name());
            return;
        }
        stationIndex++;
        if (stationIndex >= stations.size()) {
            finish(mc, "CAPTURED", "stations=" + stations.size());
            return;
        }
        settleTicks = 0;
        teleportTo(server, stations.get(stationIndex));
    }

    private static void prepareStations(MinecraftServer server) {
        ServerLevel level = server.overworld();
        starter = StarterSettlementSavedData.get(level).getCenter();
        if (starter == null) {
            return;
        }
        Structure structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE)
                .get(StarterSettlementManager.MILITARY_STRUCTURE_ID);
        if (structure == null) {
            return;
        }
        StructurePiece found = null;
        int centerChunkX = starter.getX() >> 4;
        int centerChunkZ = starter.getZ() >> 4;
        for (int cx = -3; cx <= 3 && found == null; cx++) {
            for (int cz = -3; cz <= 3 && found == null; cz++) {
                StructureStart start = level.getChunk(centerChunkX + cx, centerChunkZ + cz)
                        .getStartForStructure(structure);
                if (start == null || !start.isValid()) {
                    continue;
                }
                for (StructurePiece piece : start.getPieces()) {
                    if (piece instanceof PoolElementStructurePiece pool) {
                        found = pool;
                        break;
                    }
                }
            }
        }
        if (!(found instanceof PoolElementStructurePiece piece)) {
            return;
        }
        pieceOrigin = piece.getPosition();
        pieceRotation = piece.getRotation();
        List<Station> resolved = new ArrayList<>();
        for (LocalStation local : LOCAL_STATIONS) {
            Vec3 camera = toWorld(local.cameraX(), local.cameraY(), local.cameraZ());
            Vec3 target = toWorld(local.targetX(), local.targetY(), local.targetZ());
            double dx = target.x - camera.x;
            double dy = target.y - camera.y;
            double dz = target.z - camera.z;
            float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0D);
            float pitch = (float) (-Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
            resolved.add(new Station(local.name(), camera.x, camera.y, camera.z, yaw, pitch));
        }
        stations = List.copyOf(resolved);
    }

    private static Vec3 toWorld(double localX, double localY, double localZ) {
        Vec3 transformed = StructureTemplate.transform(new Vec3(localX, localY, localZ),
                Mirror.NONE, pieceRotation, BlockPos.ZERO);
        return Vec3.atLowerCornerOf(pieceOrigin).add(transformed);
    }

    private static void teleportTo(MinecraftServer server, Station station) {
        runCommands(server, List.of(
                "gamemode spectator " + playerName,
                "tp " + playerName + " "
                        + String.format(Locale.ROOT, "%.3f %.3f %.3f %.2f %.2f",
                        station.x(), station.y(), station.z(), station.yaw(), station.pitch())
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
            DevilRpg.LOGGER.info("[RETOUCH CAPTURE] captured {} ({}x{})", station.name(), width, height);
            return true;
        } catch (Exception error) {
            DevilRpg.LOGGER.error("[RETOUCH CAPTURE] failed for {}", station.name(), error);
            return false;
        }
    }

    private static void finish(Minecraft mc, String verdict, String detail) {
        if (done) {
            return;
        }
        done = true;
        mc.options.hideGui = false;
        StringBuilder report = new StringBuilder();
        report.append("verdict=").append(verdict).append('\n');
        report.append("detail=").append(detail).append('\n');
        report.append("ticks=").append(ticks).append('\n');
        report.append("starter=").append(starter == null ? "null" : starter.toShortString()).append('\n');
        report.append("pieceOrigin=").append(pieceOrigin == null ? "null" : pieceOrigin.toShortString())
                .append('\n');
        report.append("pieceRotation=").append(pieceRotation).append('\n');
        report.append("stations=").append(stations.size()).append('\n');
        for (Station station : stations) {
            report.append("station=").append(station.name())
                    .append(' ').append(String.format(Locale.ROOT, "%.2f %.2f %.2f yaw=%.1f pitch=%.1f",
                            station.x(), station.y(), station.z(), station.yaw(), station.pitch()))
                    .append('\n');
        }
        for (String file : CAPTURED) {
            report.append("captured=").append(file).append('\n');
        }
        report.append("failure=").append(failure).append('\n');
        try {
            if (outputDirectory != null) {
                Files.createDirectories(outputDirectory);
                Files.writeString(outputDirectory.resolve("capture-report.txt"), report.toString(),
                        StandardCharsets.UTF_8);
            }
        } catch (Exception error) {
            DevilRpg.LOGGER.error("[RETOUCH CAPTURE] could not write report", error);
        }
        DevilRpg.LOGGER.info("[RETOUCH CAPTURE] {} {}", verdict, detail);
        mc.execute(mc::stop);
        Thread watchdog = new Thread(() -> {
            try {
                Thread.sleep(15_000L);
                Runtime.getRuntime().halt(0);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        }, "retouch-capture-watchdog");
        watchdog.setDaemon(true);
        watchdog.start();
    }

    private static void fail(Minecraft mc, String detail) {
        failure = detail;
        finish(mc, "FAIL", detail);
    }
}
