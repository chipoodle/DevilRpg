package com.chipoodle.devilrpg.guard;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;

/**
 * Independent guard equipment provisioning. Existing equipment is always preserved; only empty or
 * incompatible slots receive the same baseline the old warehouse remittance supplied (leather
 * armour, wooden sword + shield, or bow + arrows). No warehouse/barracks/container is queried.
 */
public final class GuardLoadout {
    private static final EquipmentSlot[] ARMOR = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private GuardLoadout() {
    }

    public static boolean ensureBaseline(Villager villager) {
        if (!GuardIdentity.esGuardia(villager)) {
            return false;
        }
        return ensureBaselineForRole(villager, GuardIdentity.tipoDe(villager));
    }

    /**
     * Applies the existing baseline for a known role. Package scope keeps this as an internal seam
     * for headless entity tests; production entry points still resolve the role through GuardIdentity.
     */
    static boolean ensureBaselineForRole(Villager villager, int role) {
        if (!GuardIdentity.esGuardia(villager)) {
            return false;
        }
        boolean changed = false;
        changed |= ensureArmor(villager);
        if (role == GuardIdentity.ARQUERO) {
            if (!(villager.getMainHandItem().getItem() instanceof BowItem)) {
                villager.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                changed = true;
            }
            boolean granted = villager.getPersistentData().getBoolean(GuardTags.LOADOUT_GRANTED);
            if (countArrows(villager) <= 0 && !granted) {
                giveArrows(villager, 16);
                changed = true;
            }
            if (!granted && countArrows(villager) > 0) {
                villager.getPersistentData().putBoolean(GuardTags.LOADOUT_GRANTED, true);
                changed = true;
            }
        } else {
            if (!(villager.getMainHandItem().getItem() instanceof SwordItem
                    || villager.getMainHandItem().getItem() instanceof AxeItem)) {
                villager.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.WOODEN_SWORD));
                changed = true;
            }
            if (!villager.getOffhandItem().is(Items.SHIELD)) {
                villager.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                changed = true;
            }
        }
        return changed;
    }
    /** New recruits get the initial warehouse kit: leather armour, role weapon and 64 arrows. */
    public static void provisionRecruit(Villager villager) {
        provisionRecruitForRole(villager, GuardIdentity.tipoDe(villager));
    }

    /**
     * Role-parameterised seam for headless entity tests; production entry points still resolve the
     * role through GuardIdentity. Reconciles arrows to 64 total without duplicating existing ones.
     */
    static void provisionRecruitForRole(Villager villager, int role) {
        ensureBaselineForRole(villager, role);
        if (role == GuardIdentity.ARQUERO && countArrows(villager) < 64) {
            giveArrows(villager, 64 - countArrows(villager));
        }
        villager.getPersistentData().putBoolean(GuardTags.LOADOUT_GRANTED, true);
    }

    private static boolean ensureArmor(Villager villager) {
        boolean changed = false;
        for (EquipmentSlot slot : ARMOR) {
            if (!villager.getItemBySlot(slot).isEmpty()
                    && villager.getItemBySlot(slot).getItem() instanceof ArmorItem) {
                continue;
            }
            ItemStack piece = switch (slot) {
                case HEAD -> new ItemStack(Items.LEATHER_HELMET);
                case CHEST -> new ItemStack(Items.LEATHER_CHESTPLATE);
                case LEGS -> new ItemStack(Items.LEATHER_LEGGINGS);
                default -> new ItemStack(Items.LEATHER_BOOTS);
            };
            villager.setItemSlot(slot, piece);
            changed = true;
        }
        return changed;
    }

    public static int countArrows(Villager villager) {
        int total = 0;
        for (int i = 0; i < villager.getInventory().getContainerSize(); i++) {
            ItemStack stack = villager.getInventory().getItem(i);
            if (stack.is(Items.ARROW)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    public static boolean consumeArrow(Villager villager) {
        for (int i = 0; i < villager.getInventory().getContainerSize(); i++) {
            ItemStack stack = villager.getInventory().getItem(i);
            if (stack.is(Items.ARROW) && !stack.isEmpty()) {
                stack.shrink(1);
                if (stack.isEmpty()) {
                    villager.getInventory().setItem(i, ItemStack.EMPTY);
                }
                return true;
            }
        }
        return false;
    }

    public static void giveArrows(Villager villager, int count) {
        int left = count;
        for (int i = 0; i < villager.getInventory().getContainerSize() && left > 0; i++) {
            ItemStack stack = villager.getInventory().getItem(i);
            if (stack.is(Items.ARROW) && stack.getCount() < 64) {
                int add = Math.min(left, 64 - stack.getCount());
                stack.grow(add);
                left -= add;
            }
        }
        for (int i = 0; i < villager.getInventory().getContainerSize() && left > 0; i++) {
            if (villager.getInventory().getItem(i).isEmpty()) {
                int add = Math.min(left, 64);
                villager.getInventory().setItem(i, new ItemStack(Items.ARROW, add));
                left -= add;
            }
        }
    }
}
