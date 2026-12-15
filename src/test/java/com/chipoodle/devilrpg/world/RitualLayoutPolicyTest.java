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
        check("composition sits beside the lore stone, not on it",
                RitualLayoutPolicy.OBELISK_Z_OFFSET == 2);
        check("no obelisk cell occupies the lore-stone column",
                cells.stream().noneMatch(cell -> cell.x() == 10 && cell.z() == 20));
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
