package com.chipoodle.devilrpg.entity;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.entity.container.MountablePetContainerMenu;
import com.chipoodle.devilrpg.init.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Opt-in runtime probe for the SoulBear MountBear right-click interaction regression.
 *
 * <p>Properties:
 * <ul>
 *   <li>{@code -Ddevilrpg.bearMountProbe=true} enables the probe;</li>
 *   <li>{@code -Ddevilrpg.bearMountProbe.root=<directory>} report directory.</li>
 * </ul>
 * Waits for a real connected ServerPlayer, builds a small stone platform at the player's current
 * X/Z (Y=160), puts the player in SURVIVAL with empty hands and creates an owned SoulBear through
 * {@code ModEntities.SOUL_BEAR.create}, calls {@code updateLevel(player)} and unlocks MountBear.
 * It then exercises the real right-click path {@code player.interactOn(bear, MAIN_HAND)} (which
 * fires PlayerInteractEvent.EntityInteract and runs the production policy + SoulBear.mobInteract):
 * <ol>
 *   <li>right click with MountBear unlocked must mount the player on the bear;</li>
 *   <li>secondary use (shift) must open {@link MountablePetContainerMenu};</li>
 *   <li>right click with MountBear locked must NOT mount the player and must not despawn the bear.</li>
 * </ol>
 * It writes the report and halts the server. No synthetic input is used.
 */
@EventBusSubscriber(modid = DevilRpg.MODID)
public final class SoulBearMountRuntimeProbe {
    private static final boolean ENABLED = Boolean.getBoolean("devilrpg.bearMountProbe");
    private static final int WAIT_PLAYER_TIMEOUT_TICKS = 1200;
    private static final int PLATFORM_Y = 160;
    private static final int PLATFORM_RADIUS = 5;

    private enum Phase { WAITING_PLAYER, SETTLING, TESTING, FINISHED }

    private static Phase phase = Phase.FINISHED;
    private static MinecraftServer server;
    private static ServerLevel level;
    private static ServerPlayer player;
    private static SoulBear bear;
    private static Path outputDirectory;
    private static int waitTicks;
    private static int settleTicks;
    private static boolean mountedWithPassive;
    private static boolean sneakOpenedMenu;
    private static boolean lockedDidNotMount;
    private static boolean bearAliveAfterLocked;
    private static String mountResultText = "NOT_RUN";
    private static String sneakResultText = "NOT_RUN";
    private static String lockedResultText = "NOT_RUN";
    private static String sneakMenuText = "NOT_RUN";
    private static String detail = "";

    private SoulBearMountRuntimeProbe() {
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        if (!ENABLED) {
            return;
        }
        server = event.getServer();
        level = server.overworld();
        outputDirectory = Path.of(System.getProperty("devilrpg.bearMountProbe.root",
                "build/bear-mount-probe")).toAbsolutePath().normalize();
        phase = Phase.WAITING_PLAYER;
        waitTicks = 0;
        settleTicks = 0;
        player = null;
        bear = null;
        mountedWithPassive = false;
        sneakOpenedMenu = false;
        lockedDidNotMount = false;
        bearAliveAfterLocked = false;
        DevilRpg.LOGGER.info("[BEAR_MOUNT_PROBE] waiting for a real connected ServerPlayer");
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!ENABLED || server == null || event.getServer() != server || phase == Phase.FINISHED) {
            return;
        }
        try {
            if (phase == Phase.WAITING_PLAYER) {
                waitTicks++;
                ServerPlayer candidate = level.players().stream().findFirst().orElse(null);
                if (candidate == null) {
                    if (waitTicks >= WAIT_PLAYER_TIMEOUT_TICKS) {
                        finish("BLOCKED", "no real ServerPlayer connected within " + WAIT_PLAYER_TIMEOUT_TICKS);
                    }
                    return;
                }
                setup(candidate);
                phase = Phase.SETTLING;
                settleTicks = 0;
                return;
            }
            if (phase == Phase.SETTLING) {
                settleTicks++;
                if (settleTicks >= 10) {
                    runInteractionTest();
                    phase = Phase.FINISHED;
                }
            }
        } catch (Throwable error) {
            DevilRpg.LOGGER.error("[BEAR_MOUNT_PROBE] unhandled runtime error", error);
            finish("ERROR", error.toString());
        }
    }

    private static void setup(ServerPlayer candidate) {
        player = candidate;
        player.setGameMode(GameType.SURVIVAL);
        player.setInvulnerable(false);
        player.getAbilities().invulnerable = false;
        player.getAbilities().instabuild = false;
        player.getAbilities().mayfly = false;
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        BlockPos center = new BlockPos(player.getBlockX(), PLATFORM_Y, player.getBlockZ());
        for (int dx = -PLATFORM_RADIUS; dx <= PLATFORM_RADIUS; dx++) {
            for (int dz = -PLATFORM_RADIUS; dz <= PLATFORM_RADIUS; dz++) {
                level.setBlock(center.offset(dx, -1, dz), Blocks.STONE_BRICKS.defaultBlockState(), 3);
                for (int dy = 0; dy <= 4; dy++) {
                    level.setBlock(center.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
        player.teleportTo(level, center.getX() + 0.5D, center.getY(), center.getZ() + 0.5D,
                java.util.Set.of(), 0.0F, 0.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(false);

        bear = ModEntities.SOUL_BEAR.get().create(level);
        if (bear != null) {
            bear.setPos(center.getX() + 2.5D, center.getY(), center.getZ() + 0.5D);
            bear.setPersistenceRequired();
            level.addFreshEntity(bear);
            bear.updateLevel(player);
            bear.setMountBear(1);
        }
        DevilRpg.LOGGER.info("[BEAR_MOUNT_PROBE] setup player={} bear={} mountBear=1",
                player.getGameProfile().getName(), bear == null ? "null" : bear.getUUID());
    }

    private static void runInteractionTest() {
        if (player == null || bear == null) {
            finish("FAIL", "player or bear unavailable");
            return;
        }
        if (!bear.isAlive()) {
            finish("FAIL", "bear was not alive at test start");
            return;
        }
        if (!bear.isMountInteractionEnabled()) {
            finish("FAIL", "MountBear passive did not report enabled");
            return;
        }
        InteractionResult mounted = player.interactOn(bear, InteractionHand.MAIN_HAND);
        mountResultText = String.valueOf(mounted);
        mountedWithPassive = player.getVehicle() == bear;
        if (mountedWithPassive) {
            player.stopRiding();
        }

        player.setShiftKeyDown(true);
        InteractionResult sneaked = player.interactOn(bear, InteractionHand.MAIN_HAND);
        sneakResultText = String.valueOf(sneaked);
        sneakMenuText = player.containerMenu == null ? "null" : player.containerMenu.getClass().getName();
        sneakOpenedMenu = player.containerMenu instanceof MountablePetContainerMenu;
        player.setShiftKeyDown(false);
        if (sneakOpenedMenu) {
            player.closeContainer();
        }

        bear.setMountBear(0);
        InteractionResult locked = player.interactOn(bear, InteractionHand.MAIN_HAND);
        lockedResultText = String.valueOf(locked);
        lockedDidNotMount = player.getVehicle() == null;
        bearAliveAfterLocked = bear.isAlive() && !bear.isRemoved();

        boolean pass = mountedWithPassive && sneakOpenedMenu && lockedDidNotMount && bearAliveAfterLocked;
        finish(pass ? "PASS" : "FAIL",
                "mountedWithPassive=" + mountedWithPassive
                        + "; sneakOpenedMenu=" + sneakOpenedMenu
                        + "; lockedDidNotMount=" + lockedDidNotMount
                        + "; bearAliveAfterLocked=" + bearAliveAfterLocked
                        + "; mountResult=" + mountResultText
                        + "; sneakResult=" + sneakResultText
                        + "; sneakMenu=" + sneakMenuText
                        + "; lockedResult=" + lockedResultText);
    }

    private static void finish(String verdict, String detailText) {
        if (phase == Phase.FINISHED) {
            return;
        }
        phase = Phase.FINISHED;
        detail = detailText;
        String report = "SOUL_BEAR_MOUNT_RUNTIME " + verdict + "\n"
                + "detail=" + detail + "\n"
                + "playerCreative=" + (player != null && player.isCreative()) + "\n"
                + "playerVehicle=" + (player == null || player.getVehicle() == null ? "none"
                : player.getVehicle().getType().toString()) + "\n";
        try {
            Path root = outputDirectory == null ? Path.of("build/bear-mount-probe") : outputDirectory;
            Files.createDirectories(root);
            Files.writeString(root.resolve("soul-bear-mount-report.txt"), report, StandardCharsets.UTF_8);
        } catch (IOException error) {
            DevilRpg.LOGGER.error("[BEAR_MOUNT_PROBE] failed writing report", error);
        }
        DevilRpg.LOGGER.info("[BEAR_MOUNT_PROBE] RESULT {}", report.replace('\n', ' '));
        if (server != null) {
            server.halt(false);
        }
    }
}
