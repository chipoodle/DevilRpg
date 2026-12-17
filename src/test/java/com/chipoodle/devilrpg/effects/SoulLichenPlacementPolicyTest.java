package com.chipoodle.devilrpg.effects;

import net.minecraft.core.BlockPos;

public final class SoulLichenPlacementPolicyTest {
    private static int checks;

    public static void main(String[] args) {
        BlockPos death = new BlockPos(10, 64, -5);
        check("sin mushroom no se excluye ninguna celda",
                !SoulLichenPlacementPolicy.shouldSkip(death, null));
        check("con mushroom se excluye la celda del cadáver",
                SoulLichenPlacementPolicy.shouldSkip(death, death));
        check("con mushroom se excluye la celda justo encima",
                SoulLichenPlacementPolicy.shouldSkip(death.above(), death));
        check("se permite el lateral a ras del suelo",
                !SoulLichenPlacementPolicy.shouldSkip(death.east(), death));
        check("se permite el lateral en el otro eje",
                !SoulLichenPlacementPolicy.shouldSkip(death.north(), death));
        check("se permite una celda del suelo contigua",
                !SoulLichenPlacementPolicy.shouldSkip(death.east().below(), death));
        check("no se excluye una posición lejana",
                !SoulLichenPlacementPolicy.shouldSkip(death.offset(3, 0, 0), death));

        System.out.println("SOUL_LICHEN_PLACEMENT_POLICY_TEST PASS checks=" + checks);
    }

    private static void check(String description, boolean condition) {
        checks++;
        if (!condition) {
            throw new AssertionError(description);
        }
    }
}
