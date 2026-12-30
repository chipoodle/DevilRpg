package com.chipoodle.devilrpg.eventsubscriber.client;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.capability.auxiliar.PlayerAuxiliaryCapability;
import com.chipoodle.devilrpg.capability.auxiliar.PlayerAuxiliaryCapabilityInterface;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapability;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapabilityInterface;
import com.chipoodle.devilrpg.util.PowerEnum;
import com.chipoodle.devilrpg.util.SkillEnum;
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

/** Client half: confirms PlayerAuxiliarPayload delivered the server's live dome expiry to LocalPlayer. */
@EventBusSubscriber(modid = DevilRpg.MODID, value = Dist.CLIENT)
public final class DomeOfVinesSyncClientProbe {
    private static final boolean ON = Boolean.getBoolean("devilrpg.domeSyncProbe");
    private static final int TIMEOUT_TICKS = 600;
    private static final Pattern EXPIRY = Pattern.compile("(?m)^expectedExpiresAt=(\\d+)$");
    private static int ticks;
    private static boolean finished;

    private DomeOfVinesSyncClientProbe() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!ON || finished) return;
        ticks++;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            if (ticks >= TIMEOUT_TICKS) finish("FAIL", "LocalPlayer was not available");
            return;
        }

        String serverResult = read("server-result.txt");
        if (serverResult.contains("verdict=FAIL")) {
            finish("FAIL", serverResult.replace('\n', ' '));
            return;
        }
        if (!serverResult.contains("verdict=READY")) {
            if (ticks >= TIMEOUT_TICKS) finish("FAIL", "Server probe did not publish READY");
            return;
        }

        Matcher matcher = EXPIRY.matcher(serverResult);
        if (!matcher.find()) {
            finish("FAIL", "Server report did not contain expectedExpiresAt");
            return;
        }

        long expectedExpiresAt = Long.parseLong(matcher.group(1));
        PlayerAuxiliaryCapabilityInterface auxiliary =
                player.getData(PlayerAuxiliaryCapability.INSTANCE);
        PlayerSkillCapabilityInterface skills = player.getData(PlayerSkillCapability.INSTANCE);
        long clientExpiresAt = auxiliary.getDomeOfVinesCooldownExpiresAt();
        boolean auxiliaryPayloadArrived = clientExpiresAt == expectedExpiresAt
                && clientExpiresAt > System.currentTimeMillis();
        boolean activeSkillReachedClient = skills.getSkillsPoints(SkillEnum.SOULSHIELDVINE) > 0
                && skills.getSkillsNameOfPowers().get(PowerEnum.POWER1) == SkillEnum.SOULSHIELDVINE;
        boolean hudContextReady = !player.isCreative()
                && activeSkillReachedClient
                && skills.getImagesOfSkills().containsKey(SkillEnum.SOULSHIELDVINE)
                && auxiliaryPayloadArrived;

        if (auxiliaryPayloadArrived && activeSkillReachedClient && hudContextReady) {
            String result = "verdict=PASS\n"
                    + "auxiliaryPayloadArrived=true\n"
                    + "serverExpiresAt=" + expectedExpiresAt + "\n"
                    + "clientExpiresAt=" + clientExpiresAt + "\n"
                    + "activeSkillReachedClient=true\n"
                    + "power1=SOULSHIELDVINE\n"
                    + "hudContextReady=true\n"
                    + "creative=false\n"
                    + "ticks=" + ticks + "\n";
            finish("PASS", result.replace('\n', ' '), result);
            return;
        }

        if (ticks >= TIMEOUT_TICKS) {
            finish("FAIL", "Client did not receive complete HUD state: serverExpiry=" + expectedExpiresAt
                    + " clientExpiry=" + clientExpiresAt
                    + " skillPoints=" + skills.getSkillsPoints(SkillEnum.SOULSHIELDVINE)
                    + " power1=" + skills.getSkillsNameOfPowers().get(PowerEnum.POWER1)
                    + " hudContextReady=" + hudContextReady);
        }
    }

    private static String read(String name) {
        try {
            return Files.readString(root().resolve(name), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
            return "";
        }
    }

    private static Path root() {
        return Path.of(System.getProperty("devilrpg.domeSyncProbe.root",
                "build/visual-tests/dome-vines-sync-probe")).toAbsolutePath().normalize();
    }

    private static void finish(String verdict, String detail) {
        finish(verdict, detail, "verdict=" + verdict + "\ndetail=" + detail + "\n");
    }

    private static void finish(String verdict, String detail, String fileContent) {
        finished = true;
        try {
            Files.createDirectories(root());
            Files.writeString(root().resolve("client-result.txt"), fileContent, StandardCharsets.UTF_8);
        } catch (Exception error) {
            DevilRpg.LOGGER.error("[DOME_SYNC_PROBE] Could not write client result", error);
        }
        DevilRpg.LOGGER.info("[DOME_SYNC_PROBE] CLIENT {} {}", verdict, detail);
    }
}
