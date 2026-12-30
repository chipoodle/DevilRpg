package com.chipoodle.devilrpg.entity;

import com.chipoodle.devilrpg.util.WerewolfBlockInteractionPolicy;
import net.minecraft.resources.ResourceLocation;

public final class WerewolfBlockInteractionPolicyTest {
    private static int checks;

    public static void main(String[] args) {
        check("temporary shelter crafting table remains usable while transformed",
                allows("devilrpg", "shelter_crafting_table"));
        check("temporary shelter bed remains usable while transformed",
                allows("devilrpg", "shelter_bed"));
        check("shelter glow vine does not gain an interaction exception",
                !allows("devilrpg", "shelter_glow_vine"));
        check("vanilla crafting table remains blocked by the transformation rule",
                !allows("minecraft", "crafting_table"));
        check("ordinary blocks remain blocked by the transformation rule",
                !allows("minecraft", "stone"));
        check("a shelter table does not bypass item-use restrictions when the hand is occupied",
                !WerewolfBlockInteractionPolicy.allowsWhileTransformed(
                        ResourceLocation.fromNamespaceAndPath("devilrpg", "shelter_crafting_table"), false));
        check("unknown block ids remain blocked",
                !WerewolfBlockInteractionPolicy.allowsWhileTransformed(null, true));

        System.out.println("WEREWOLF_BLOCK_INTERACTION_POLICY_TEST PASS checks=" + checks);
    }

    private static boolean allows(String namespace, String path) {
        return WerewolfBlockInteractionPolicy.allowsWhileTransformed(
                ResourceLocation.fromNamespaceAndPath(namespace, path), true);
    }

    private static void check(String description, boolean condition) {
        checks++;
        if (!condition) {
            throw new AssertionError(description);
        }
    }
}
