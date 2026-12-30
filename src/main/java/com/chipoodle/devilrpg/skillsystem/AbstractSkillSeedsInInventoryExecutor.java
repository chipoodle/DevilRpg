package com.chipoodle.devilrpg.skillsystem;

import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapabilityInterface;
import com.chipoodle.devilrpg.init.ModItems;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

public abstract class AbstractSkillSeedsInInventoryExecutor extends AbstractSkillExecutor {
    public AbstractSkillSeedsInInventoryExecutor(PlayerSkillCapabilityInterface parentCapability) {
        super(parentCapability);
    }

    /**
     * Existing plant skills accept Arcane Seeds first and keep vanilla seeds as fallback.
     * This includes the Arcane Seed producer itself, which can use its own output to grow more.
     */
    protected boolean canConsumeArcaneSeed() {
        return true;
    }

    private Item findAvailableSeed(Player player) {
        List<Item> vanillaSeedsInInventoryOrder = new ArrayList<>();
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            Item item = player.getInventory().getItem(slot).getItem();
            if (item == Items.WHEAT_SEEDS || item == Items.BEETROOT_SEEDS
                    || item == Items.MELON_SEEDS || item == Items.PUMPKIN_SEEDS) {
                vanillaSeedsInInventoryOrder.add(item);
            }
        }

        return PlantSeedConsumptionPolicy.firstAvailable(
                canConsumeArcaneSeed(),
                ModItems.ARCANE_SEED.get(),
                vanillaSeedsInInventoryOrder,
                item -> player.getInventory().contains(new ItemStack(item))
        );
    }

    @Override
    public boolean arePreconditionsMetBeforeConsumingResource(Player player) {
        // En creativo las plantas no exigen ni consumen semillas.
        return player.isCreative() || findAvailableSeed(player) != null;
    }

    protected void consumeSeed(Player player) {
        if (player.isCreative()) {
            return;
        }
        if (canConsumeArcaneSeed()) {
            for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                ItemStack stack = player.getInventory().getItem(slot);
                if (stack.is(ModItems.ARCANE_SEED.get())) {
                    stack.shrink(1);
                    return;
                }
            }
        }
        // Recorrer el inventario para encontrar y consumir una semilla
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.getItem() == Items.WHEAT_SEEDS ||
                    stack.getItem() == Items.BEETROOT_SEEDS ||
                    stack.getItem() == Items.MELON_SEEDS ||
                    stack.getItem() == Items.PUMPKIN_SEEDS) {

                stack.shrink(1); // Reducir la cantidad de la semilla en 1
                break;
            }
        }
    }

    /** Cooldown key is independent from the icon shown in the skill tree/HUD. */
    protected Item cooldownItem() {
        return PlantSkillCooldownGroupPolicy.cooldownItemFor(getSkillEnum(), icon.getItem());
    }

    /** En creativo se pueden colocar plantas sin esperar el cooldown de la skill. */
    protected boolean isCooldownReady(Player player) {
        return player.isCreative() || !player.getCooldowns().isOnCooldown(cooldownItem());
    }

    protected void applyCooldown(Player player, int ticks) {
        if (!player.isCreative()) {
            player.getCooldowns().addCooldown(cooldownItem(), ticks);
        }
    }
}
