package com.chipoodle.devilrpg.world;

import java.util.List;

public final class RitualLayoutPolicyTest {
    public static void main(String[] args) {
        List<RitualLayoutPolicy.ObeliskCell> cells = RitualLayoutPolicy.obeliskCells(10, 64, 20);
        check("24-cell composition", cells.size() == 24);
        long calcite = cells.stream().filter(RitualLayoutPolicy.ObeliskCell::calcite).count();
        check("exactly one calcite crown", calcite == 1);
        check("crown is at y+7", cells.stream().filter(RitualLayoutPolicy.ObeliskCell::calcite)
                .allMatch(cell -> cell.y() == 64 + 7));
        check("composition is centered over the hidden lore core",
                RitualLayoutPolicy.OBELISK_Z_OFFSET == 0);
        check("base is centered over the lore column",
                cells.stream().anyMatch(cell -> cell.x() == 10 && cell.y() == 65 && cell.z() == 20));
        check("all x cells stay inside the 3x3 centered base footprint",
                cells.stream().allMatch(cell -> cell.x() >= 9 && cell.x() <= 11));
        check("all z cells stay inside the 3x3 centered base footprint",
                cells.stream().allMatch(cell -> cell.z() >= 19 && cell.z() <= 21));
        check("legacy layout preserved at z+2 for migration",
                RitualLayoutPolicy.LEGACY_OBELISK_Z_OFFSET == 2
                        && RitualLayoutPolicy.obeliskCells(10, 64, 20, 2).stream()
                        .anyMatch(cell -> cell.x() == 10 && cell.z() == 22));
        check("base has 18 cells", cells.stream().filter(cell -> cell.y() == 65 || cell.y() == 66).count() == 18);
        check("body has 6 cells above base", cells.stream().filter(cell -> cell.y() >= 67 && cell.y() <= 72).count() == 6);
        check("crown and top are the last two cells", cells.stream().filter(cell -> cell.y() == 71 || cell.y() == 72).count() == 2);

        check("legacy bones exactly three columns", RitualLayoutPolicy.LEGACY_BONE_XZ.length == 3);
        check("legacy bone (2,0)", RitualLayoutPolicy.isLegacyBoneColumn(2, 0));
        check("legacy bone (-2,1)", RitualLayoutPolicy.isLegacyBoneColumn(-2, 1));
        check("legacy bone (0,-2)", RitualLayoutPolicy.isLegacyBoneColumn(0, -2));
        check("player bone column is not touched", !RitualLayoutPolicy.isLegacyBoneColumn(2, 2));
        check("obsolete bone offset from old text (0,2) is not legacy",
                !RitualLayoutPolicy.isLegacyBoneColumn(0, 2));
        System.out.println("RITUAL_LAYOUT_POLICY_TEST: OK (all assertions green)");
    }

    private static void check(String description, boolean ok) {
        if (!ok) {
            throw new AssertionError(description);
        }
    }
}
