package com.chipoodle.devilrpg.eventsubscriber.client;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.capability.auxiliar.PlayerAuxiliaryCapability;
import com.chipoodle.devilrpg.capability.auxiliar.PlayerAuxiliaryCapabilityInterface;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Client half: acknowledges initial Dome cooldown sync and verifies it again after a real dimension change. */
@EventBusSubscriber(modid = DevilRpg.MODID, value = Dist.CLIENT)
public final class DomeOfVinesDimensionSyncClientProbe {
    private static final boolean ON = Boolean.getBoolean("devilrpg.domeDimensionSyncProbe");
    private static final int TIMEOUT_TICKS = 1_200;
    private static final int DIMENSION_SYNC_GRACE_TICKS = 100;
    private static final Pattern EXPIRY = Pattern.compile("(?m)^expectedExpiresAt=(\\d+)$");
    private static final Pattern SOURCE_DIMENSION = Pattern.compile("(?m)^sourceDimension=([^\\r\\n]+)$");
    private static final Pattern TARGET_DIMENSION = Pattern.compile("(?m)^targetDimension=([^\\r\\n]+)$");

    private static int ticks;
    private static int ticksSinceTargetDimension;
    private static boolean initialAcknowledged;
    private static boolean finished;
    private static long expectedExpiresAt;
    private static String sourceDimension;
    private static String targetDimension;

    private DomeOfVinesDimensionSyncClientProbe() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!ON || finished) {
            return;
        }
        ticks++;
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null) {
            timeoutIfNecessary("LocalPlayer or ClientLevel was not available");
            return;
        }

        String serverResult = read("server-result.txt");
        if (serverResult.contains("verdict=FAIL")) {
            finish("FAIL", "server probe failed: " + serverResult.replace('\n', ' '));
            return;
        }
        if (!serverResult.contains("verdict=READY")) {
            timeoutIfNecessary("server did not publish a valid Dome of Vines cooldown");
            return;
        }

        if (expectedExpiresAt == 0L) {
            Matcher expiryMatcher = EXPIRY.matcher(serverResult);
            Matcher sourceMatcher = SOURCE_DIMENSION.matcher(serverResult);
            Matcher targetMatcher = TARGET_DIMENSION.matcher(serverResult);
            if (!expiryMatcher.find() || !sourceMatcher.find() || !targetMatcher.find()) {
                finish("FAIL", "server cast report omitted expiry/source/target dimension");
                return;
            }
            expectedExpiresAt = Long.parseLong(expiryMatcher.group(1));
            sourceDimension = sourceMatcher.group(1);
            targetDimension = targetMatcher.group(1);
        }

        PlayerAuxiliaryCapabilityInterface auxiliary =
                player.getData(PlayerAuxiliaryCapability.INSTANCE);
        long clientExpiresAt = auxiliary.getDomeOfVinesCooldownExpiresAt();
        String clientDimension = minecraft.level.dimension().location().toString();

        if (!initialAcknowledged) {
            if (clientDimension.equals(sourceDimension)
                    && clientExpiresAt == expectedExpiresAt
                    && clientExpiresAt > System.currentTimeMillis()) {
                String ack = "verdict=PASS\n"
                        + "dimension=" + clientDimension + "\n"
                        + "clientExpiresAt=" + clientExpiresAt + "\n";
                write("initial-client-result.txt", ack);
                initialAcknowledged = true;
                DevilRpg.LOGGER.info("[DOME_DIMENSION_SYNC_PROBE] CLIENT initial sync acknowledged {}",
                        ack.replace('\n', ' '));
            } else {
                timeoutIfNecessary("initial client state mismatch: dimension=" + clientDimension
                        + " expectedDimension=" + sourceDimension
                        + " expiry=" + clientExpiresAt + " expectedExpiry=" + expectedExpiresAt);
            }
            return;
        }

        String dimensionResult = read("dimension-result.txt");
        if (dimensionResult.contains("verdict=FAIL")) {
            finish("FAIL", "server dimension transition failed: " + dimensionResult.replace('\n', ' '));
            return;
        }
        if (!dimensionResult.contains("verdict=READY")) {
            timeoutIfNecessary("server has not confirmed the dimension transition");
            return;
        }

        if (clientDimension.equals(targetDimension)) {
            ticksSinceTargetDimension++;
            if (clientExpiresAt == expectedExpiresAt
                    && clientExpiresAt > System.currentTimeMillis()) {
                String result = "verdict=PASS\n"
                        + "initialDimension=" + sourceDimension + "\n"
                        + "targetDimension=" + targetDimension + "\n"
                        + "serverExpiresAt=" + expectedExpiresAt + "\n"
                        + "clientExpiresAtAfterDimensionChange=" + clientExpiresAt + "\n"
                        + "timestampIdentical=true\n"
                        + "timestampStillFuture=true\n"
                        + "serverObservedPlayerChangedDimensionEvent=true\n"
                        + "clientInitialAck=true\n"
                        + "ticks=" + ticks + "\n";
                finish("PASS", result.replace('\n', ' '), result);
                return;
            }
            if (ticksSinceTargetDimension >= DIMENSION_SYNC_GRACE_TICKS) {
                finish("FAIL", "target dimension loaded but auxiliary payload did not restore timestamp: "
                        + "clientExpiry=" + clientExpiresAt + " expected=" + expectedExpiresAt);
            }
        } else {
            timeoutIfNecessary("client has not entered target dimension: current=" + clientDimension
                    + " target=" + targetDimension);
        }
    }

    private static void timeoutIfNecessary(String detail) {
        if (ticks >= TIMEOUT_TICKS) {
            finish("FAIL", detail);
        }
    }

    private static String read(String name) {
        try {
            return Files.readString(root().resolve(name), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
            return "";
        }
    }

    private static void write(String name, String value) {
        try {
            Files.createDirectories(root());
            Files.writeString(root().resolve(name), value, StandardCharsets.UTF_8);
        } catch (Exception error) {
            DevilRpg.LOGGER.error("[DOME_DIMENSION_SYNC_PROBE] Could not write {}", name, error);
        }
    }

    private static Path root() {
        return Path.of(System.getProperty("devilrpg.domeDimensionSyncProbe.root",
                "build/visual-tests/dome-vines-dimension-sync-probe")).toAbsolutePath().normalize();
    }

    private static void finish(String verdict, String detail) {
        finish(verdict, detail, "verdict=" + verdict + "\ndetail=" + detail + "\n");
    }

    private static void finish(String verdict, String detail, String result) {
        finished = true;
        write("client-result.txt", result);
        if ("PASS".equals(verdict)) {
            DevilRpg.LOGGER.info("[DOME_DIMENSION_SYNC_PROBE] CLIENT PASS {}", detail);
        } else {
            DevilRpg.LOGGER.error("[DOME_DIMENSION_SYNC_PROBE] CLIENT FAIL {}", detail);
        }
    }
}
