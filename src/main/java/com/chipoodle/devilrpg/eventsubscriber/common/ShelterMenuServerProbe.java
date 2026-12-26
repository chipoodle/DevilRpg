package com.chipoodle.devilrpg.eventsubscriber.common;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.block.ShelterCraftingTableBlock;
import com.chipoodle.devilrpg.entity.container.ShelterCraftingMenu;
import com.chipoodle.devilrpg.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.inventory.ClickType;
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
    private static final int CLIENT_STABILITY_TICKS = 50;
    private static int ticks;
    private static boolean opened;
    private static boolean verified;
    private static int openedAtTick;
    private static boolean craftingChecked;
    private static boolean stillValidCheck;
    private static boolean recipeResultCheck;
    private static boolean outputTransferredCheck;
    private static boolean inputConsumedCheck;
    private static boolean stillValidAfterCraftCheck;

    private ShelterMenuServerProbe() {}

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!ON || verified) return;
        ticks++;
        if (!opened) {
            if (ticks > TIMEOUT_TICKS) {
                write("server-result.txt", "verdict=BLOCKED\ndetail=no real ServerPlayer joined within " + TIMEOUT_TICKS + " ticks\n");
                verified = true;
                return;
            }
            for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
                BlockPos pos = findAdjacentAir(player);
                if (pos == null) {
                    write("server-result.txt", "verdict=FAIL\ndetail=no adjacent air position for temporary table\n");
                    verified = true;
                    return;
                }
                player.serverLevel().setBlock(pos, ModBlocks.SHELTER_CRAFTING_TABLE_BLOCK.get().defaultBlockState(), 3);
                if (!player.serverLevel().getBlockState(pos).is(ModBlocks.SHELTER_CRAFTING_TABLE_BLOCK.get())) {
                    write("server-result.txt", "verdict=FAIL\ndetail=temporary table fixture placement rejected\n");
                    verified = true;
                    return;
                }
                // Exact provider-opening method used by ShelterCraftingTableBlock.useWithoutItem.
                ShelterCraftingTableBlock.openCraftingMenu(player.serverLevel(), pos, player);
                opened = true;
                openedAtTick = ticks;
                DevilRpg.LOGGER.info("[SHELTER_MENU_PROBE] server opened menu={} valid={}",
                        player.containerMenu.getClass().getName(),
                        player.containerMenu instanceof ShelterCraftingMenu && player.containerMenu.stillValid(player));
                return;
            }
            return;
        }

        ServerPlayer player = event.getServer().getPlayerList().getPlayers().stream().findFirst().orElse(null);
        if (player == null) return;

        // Give the client enough real ticks to render and stabilize the vanilla screen.
        if (!craftingChecked) {
            if (ticks - openedAtTick < CLIENT_STABILITY_TICKS) return;
            if (!(player.containerMenu instanceof ShelterCraftingMenu menu)) {
                verified = true;
                write("server-result.txt", "verdict=FAIL\ndetail=menu was not open for recipe test\n");
                return;
            }

            stillValidCheck = menu.stillValid(player);
            // Place one oak log through the same inventory pickup + crafting-grid placement
            // path a player uses, then let vanilla CraftingMenu resolve the built-in recipe.
            player.getInventory().setItem(0, new ItemStack(Items.OAK_LOG));
            menu.clicked(37, 0, ClickType.PICKUP, player);
            menu.clicked(1, 0, ClickType.PICKUP, player);
            ItemStack resultBefore = menu.getSlot(0).getItem().copy();
            recipeResultCheck = resultBefore.is(Items.OAK_PLANKS) && resultBefore.getCount() == 4;

            // QUICK_MOVE on result slot 0 is the vanilla shift-click crafting path.
            menu.clicked(0, 0, ClickType.QUICK_MOVE, player);
            outputTransferredCheck = player.getInventory().countItem(Items.OAK_PLANKS) >= 4;
            inputConsumedCheck = !menu.getSlot(1).hasItem();
            stillValidAfterCraftCheck = menu.stillValid(player);
            craftingChecked = true;

            String pending = "verdict=PENDING\ncloseReady=true\n"
                    + "stillValid=" + stillValidCheck + "\n"
                    + "recipeResult=" + recipeResultCheck + "\n"
                    + "resultItem=" + resultBefore.getItem() + "\n"
                    + "resultCount=" + resultBefore.getCount() + "\n"
                    + "shiftClickTransferred=" + outputTransferredCheck + "\n"
                    + "craftingInputConsumed=" + inputConsumedCheck + "\n"
                    + "stillValidAfterCraft=" + stillValidAfterCraftCheck + "\n";
            write("server-result.txt", pending);
            DevilRpg.LOGGER.info("[SHELTER_MENU_PROBE] recipe/shift-click checks complete; awaiting vanilla client close");
            return;
        }

        // The client probe closes through LocalPlayer.closeContainer(), which sends the
        // normal ServerboundContainerClosePacket. Confirm the server received that close.
        if (player.containerMenu == player.inventoryMenu) {
            verified = true;
            boolean pass = stillValidCheck && recipeResultCheck && outputTransferredCheck
                    && inputConsumedCheck && stillValidAfterCraftCheck;
            String result = "verdict=" + (pass ? "PASS" : "FAIL") + "\n"
                    + "stillValid=" + stillValidCheck + "\n"
                    + "recipeResult=" + recipeResultCheck + "\n"
                    + "shiftClickTransferred=" + outputTransferredCheck + "\n"
                    + "craftingInputConsumed=" + inputConsumedCheck + "\n"
                    + "stillValidAfterCraft=" + stillValidAfterCraftCheck + "\n"
                    + "clientRequestedClose=true\n";
            write("server-result.txt", result);
            DevilRpg.LOGGER.info("[SHELTER_MENU_PROBE] crafting and client close verification: {}", result.replace('\n', ' '));
            return;
        }
        if (ticks - openedAtTick > CLIENT_STABILITY_TICKS + 120) {
            verified = true;
            write("server-result.txt", "verdict=FAIL\ndetail=client did not close crafting menu through vanilla close packet\n");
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
