package com.chipoodle.devilrpg.entity.container;

import com.chipoodle.devilrpg.init.ModBlocks;
import com.chipoodle.devilrpg.init.ModContainers;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;

/**
 * Vanilla crafting menu behavior whose validity check accepts the temporary shelter table.
 * All slots, recipe handling, result handling and shift-click behavior remain inherited.
 */
public final class ShelterCraftingMenu extends CraftingMenu {
    private final ContainerLevelAccess shelterAccess;

    public ShelterCraftingMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, ContainerLevelAccess.NULL);
    }

    public ShelterCraftingMenu(int containerId, Inventory inventory, ContainerLevelAccess access) {
        super(containerId, inventory, access);
        this.shelterAccess = access;
    }

    @Override
    public MenuType<?> getType() {
        return ModContainers.SHELTER_CRAFTING_MENU.get();
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(shelterAccess, player, ModBlocks.SHELTER_CRAFTING_TABLE_BLOCK.get());
    }
}
