package com.chipoodle.devilrpg.world;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure ritual-layout contract: the legacy bone offsets, the vanilla amethyst/calcite obelisk
 * cells (same 24-cell composition as VillageObeliskLayout, without the functional core block) and
 * the guarded legend. World mutation lives in RitualCircleGenerator.
 */
public final class RitualLayoutPolicy {
    /** Exact x/z offsets of the three decorative BONE_BLOCK columns of the old ritual. */
    public static final int[][] LEGACY_BONE_XZ = {
            {2, 0}, {-2, 1}, {0, -2}
    };
    /** Obelisk sits beside the lore stone so neither replaces nor blocks it. */
    public static final int OBELISK_Z_OFFSET = 2;
    /** Same crown height as VillageObeliskLayout: y+7 is CALCITE, the rest AMETHYST_BLOCK. */
    public static final int CROWN_Y_OFFSET = 7;

    private RitualLayoutPolicy() {
    }

    public record ObeliskCell(int x, int y, int z, boolean calcite) {
    }

    /**
     * @param centerX ritual center x
     * @param baseY   ground/feet level of the obelisk column (first air cell above solid ground)
     * @param centerZ ritual center z; the obelisk is offset by {@link #OBELISK_Z_OFFSET}
     */
    public static List<ObeliskCell> obeliskCells(int centerX, int baseY, int ritualCenterZ) {
        int centerZ = ritualCenterZ + OBELISK_Z_OFFSET;
        List<ObeliskCell> cells = new ArrayList<>(24);
        for (int y = 1; y <= 2; y++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    cells.add(new ObeliskCell(centerX + dx, baseY + y, centerZ + dz, false));
                }
            }
        }
        for (int y = 3; y <= 6; y++) {
            cells.add(new ObeliskCell(centerX, baseY + y, centerZ, false));
        }
        cells.add(new ObeliskCell(centerX, baseY + CROWN_Y_OFFSET, centerZ, true));
        cells.add(new ObeliskCell(centerX, baseY + 8, centerZ, false));
        return List.copyOf(cells);
    }

    public static boolean isLegacyBoneColumn(int dx, int dz) {
        for (int[] offset : LEGACY_BONE_XZ) {
            if (offset[0] == dx && offset[1] == dz) {
                return true;
            }
        }
        return false;
    }
}
