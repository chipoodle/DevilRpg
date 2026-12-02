package com.chipoodle.devilrpg.world;

import com.chipoodle.devilrpg.block.VillageCoreBlock;
import net.minecraft.core.BlockPos;

import java.util.HashSet;
import java.util.Set;

public final class VillageObeliskLayoutTest {
    private static int assertions;
    public static void main(String[] args) {
        BlockPos center = new BlockPos(123, 70, -45);
        var cells = VillageObeliskLayout.cells(center, 70);
        check(cells.size() == 24, "exactly 24 cells");
        Set<BlockPos> unique = new HashSet<>();
        for (var c : cells) { check(unique.add(c.pos()), "no overlaps " + c.pos()); }
        check(unique.size() == 24, "all cells unique");
        check(cells.get(4).pos().equals(new BlockPos(123, 71, -45)), "base center");
        check(cells.get(4).part() == VillageCoreBlock.Part.BASE, "only base center is base");
        int baseCount = 0, bodyCount = 0, crownCount = 0;
        for (var c : cells) {
            if (c.part() == VillageCoreBlock.Part.BASE) baseCount++;
            if (c.part() == VillageCoreBlock.Part.BODY) bodyCount++;
            if (c.part() == VillageCoreBlock.Part.CROWN) crownCount++;
            check(VillageObeliskLayout.isCoreCell(center, 70, c.pos()), "cell membership");
        }
        check(baseCount == 1, "one base BE cell");
        check(bodyCount == 22, "body cell count including amethyst cap");
        check(crownCount == 1, "calcite crown cell count");
        for (var c : cells) {
            int dx = c.pos().getX() - center.getX(), dz = c.pos().getZ() - center.getZ();
            check(VillageObeliskLayout.isCoreCell(center, 70, new BlockPos(center.getX() - dx, c.pos().getY(), center.getZ() + dz)), "x symmetry");
            check(VillageObeliskLayout.isCoreCell(center, 70, new BlockPos(center.getX() + dx, c.pos().getY(), center.getZ() - dz)), "z symmetry");
        }
        check(cells.stream().filter(c -> c.pos().getY() == 72).count() == 9, "upper 3x3 at y+2");
        check(cells.stream().filter(c -> c.pos().getY() >= 73 && c.pos().getY() <= 76).count() == 4, "shaft y+3..6");
        check(cells.stream().anyMatch(c -> c.pos().equals(new BlockPos(123, 77, -45))), "calcite level y+7");
        check(cells.stream().anyMatch(c -> c.pos().equals(new BlockPos(123, 78, -45)) && c.part() == VillageCoreBlock.Part.BODY), "amethyst cap y+8 uses amethyst appearance");
        check(cells.stream().anyMatch(c -> c.pos().equals(new BlockPos(123, 77, -45)) && c.part() == VillageCoreBlock.Part.CROWN), "calcite y+7 uses crown part");
        check(VillageObeliskLayout.roofCellsToOpen(center, 70).equals(java.util.List.of(new BlockPos(123, 75, -45))), "opens roof center y+5");
        check(VillageObeliskLayout.lanternPos(center, 70).equals(new BlockPos(126, 71, -45)), "lantern offset");
        check(VillageObeliskLayout.bellPos(center, 70).equals(new BlockPos(125, 71, -45)), "bell offset");
        check(!VillageObeliskLayout.isCoreCell(center, 70, new BlockPos(122, 70, -45)), "platform not core");
        check(VillageObeliskLayout.isCoreCell(center, 70, new BlockPos(123, 75, -45)), "shaft crosses opened roof at y+5");
        check(!VillageObeliskLayout.isCoreCell(center, 70, new BlockPos(126, 71, -45)), "lantern not core");
        check(!VillageObeliskLayout.isCoreCell(center, 70, new BlockPos(125, 71, -45)), "bell not core");
        check(VillageObeliskLayout.materialAt(center, 70, new BlockPos(123, 71, -45)) == VillageObeliskLayout.Material.AMETHYST_BLOCK, "base uses vanilla-equivalent amethyst");
        check(VillageObeliskLayout.materialAt(center, 70, new BlockPos(123, 76, -45)) == VillageObeliskLayout.Material.AMETHYST_BLOCK, "shaft uses vanilla-equivalent amethyst");
        check(VillageObeliskLayout.materialAt(center, 70, new BlockPos(123, 77, -45)) == VillageObeliskLayout.Material.CALCITE, "lower crown uses vanilla-equivalent calcite");
        check(VillageObeliskLayout.materialAt(center, 70, new BlockPos(123, 78, -45)) == VillageObeliskLayout.Material.AMETHYST_BLOCK, "crown cap uses vanilla-equivalent amethyst");
        System.out.println("VILLAGE_OBELISK_LAYOUT_TEST: OK (" + assertions + " assertions)");
    }
    private static void check(boolean ok, String message) { assertions++; if (!ok) throw new AssertionError(message); }
}
