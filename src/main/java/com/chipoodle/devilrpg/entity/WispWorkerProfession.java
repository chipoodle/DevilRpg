package com.chipoodle.devilrpg.entity;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;

/** Oficio del wisp trabajador, determinado únicamente por lo que lleva en la mano principal. */
public enum WispWorkerProfession {
    NONE,
    LUMBERJACK,
    MINER,
    FARMER,
    SWORD,
    TNT;

    public static WispWorkerProfession fromTool(ItemStack stack) {
        if (stack.isEmpty()) {
            return NONE;
        }
        if (stack.is(ItemTags.AXES)) {
            return LUMBERJACK;
        }
        if (stack.is(ItemTags.PICKAXES)) {
            return MINER;
        }
        if (stack.is(ItemTags.HOES)) {
            return FARMER;
        }
        if (stack.is(ItemTags.SWORDS)) {
            return SWORD;
        }
        if (stack.is(net.minecraft.world.item.Items.TNT)) {
            return TNT;
        }
        return NONE;
    }
}
