package com.chipoodle.devilrpg.util;

import net.minecraft.resources.ResourceLocation;

/**
 * Narrow exceptions to the block-interaction restriction while the player is transformed.
 * The temporary shelter furniture remains usable; ordinary world blocks stay restricted.
 */
public final class WerewolfBlockInteractionPolicy {
    private static final ResourceLocation SHELTER_CRAFTING_TABLE =
            ResourceLocation.fromNamespaceAndPath("devilrpg", "shelter_crafting_table");
    private static final ResourceLocation SHELTER_BED =
            ResourceLocation.fromNamespaceAndPath("devilrpg", "shelter_bed");

    private WerewolfBlockInteractionPolicy() {
    }

    public static boolean allowsWhileTransformed(ResourceLocation blockId, boolean emptyHand) {
        return emptyHand && (SHELTER_CRAFTING_TABLE.equals(blockId) || SHELTER_BED.equals(blockId));
    }
}
