package com.chipoodle.devilrpg.eventsubscriber.common;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.block.ShelterCraftingTableBlock;
import com.chipoodle.devilrpg.entity.container.ShelterCraftingMenu;
import com.chipoodle.devilrpg.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Opt-in server half of the unattended real-client crafting-menu probe. */
@EventBusSubscriber(modid = DevilRpg.MODID)
public final class ShelterMenuServerProbe {
    private static final boolean ON = Boolean.getBoolean("devilrpg.shelterMenuProbe");
    private static final int TIMEOUT_TICKS = 200;
    private static int ticks;
    private static boolean opened;

    private ShelterMenuServerProbe() {}

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!ON || opened) return;
        ticks++;
        if (ticks > TIMEOUT_TICKS) {
            write("server-result.txt", "BLOCKED: no real ServerPlayer joined within " + TIMEOUT_TICKS + " ticks\n");
            opened = true;
            return;
        }
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            BlockPos pos = findAdjacentAir(player);
            if (pos == null) {
                write("server-result.txt", "FAIL: no adjacent air position for temporary table\n");
                opened = true;
                return;
            }
            player.serverLevel().setBlock(pos, ModBlocks.SHELTER_CRAFTING_TABLE_BLOCK.get().defaultBlockState(), 3);
            if (!player.serverLevel().getBlockState(pos).is(ModBlocks.SHELTER_CRAFTING_TABLE_BLOCK.get())) {
                write("server-result.txt", "FAIL: temporary table fixture placement rejected\n");
                opened = true;
                return;
            }
            // Exact provider-opening method used by ShelterCraftingTableBlock.useWithoutItem.
            ShelterCraftingTableBlock.openCraftingMenu(player.serverLevel(), pos, player);
            opened = true;
            boolean valid = player.containerMenu instanceof ShelterCraftingMenu
                    && player.containerMenu.stillValid(player);
            String result = "serverMenuValid=" + valid + "\n"
                    + "container=" + player.containerMenu.getClass().getName() + "\n"
                    + "tablePos=" + pos.toShortString() + "\n";
            write("server-result.txt", result);
            DevilRpg.LOGGER.info("[SHELTER_MENU_PROBE] server opened valid={} pos={}", valid, pos);
            return;
        }
    }

    private static BlockPos findAdjacentAir(ServerPlayer player) {
        BlockPos base = player.blockPosition();
        for (var direction : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            BlockPos candidate = base.relative(direction);
            if (player.serverLevel().isLoaded(candidate)
                    && player.serverLevel().getBlockState(candidate).isAir()
                    && player.serverLevel().getBlockState(candidate.above()).isAir()) {
                return candidate;
            }
        }
        return null;
    }

    private static void write(String name, String value) {
        try {
            Path root = Path.of(System.getProperty("devilrpg.shelterMenuProbe.root",
                    "build/visual-tests/shelter-menu-probe")).toAbsolutePath().normalize();
            Files.createDirectories(root);
            Files.writeString(root.resolve(name), value, StandardCharsets.UTF_8);
        } catch (Exception error) {
            DevilRpg.LOGGER.error("[SHELTER_MENU_PROBE] Could not write server result", error);
        }
    }
}
