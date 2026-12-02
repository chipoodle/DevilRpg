package com.chipoodle.devilrpg.world;

import com.chipoodle.devilrpg.block.VillageCoreBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** Canonical, world-independent coordinates for the 24-cell village obelisk. */
public final class VillageObeliskLayout {
    public record Cell(BlockPos pos, VillageCoreBlock.Part part) {}
    public enum Material { AMETHYST_BLOCK, CALCITE }

    private VillageObeliskLayout() {}

    public static List<Cell> cells(BlockPos center, int level) {
        List<Cell> out = new ArrayList<>(24);
        int bx = center.getX(), bz = center.getZ();
        for (int y = 1; y <= 2; y++) {
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                int x = bx + dx, z = bz + dz;
                VillageCoreBlock.Part part = y == 1 && dx == 0 && dz == 0
                        ? VillageCoreBlock.Part.BASE : VillageCoreBlock.Part.BODY;
                out.add(new Cell(new BlockPos(x, level + y, z), part));
            }
        }
        for (int y = 3; y <= 6; y++) out.add(new Cell(new BlockPos(bx, level + y, bz), VillageCoreBlock.Part.BODY));
        out.add(new Cell(new BlockPos(bx, level + 7, bz), VillageCoreBlock.Part.CROWN));
        out.add(new Cell(new BlockPos(bx, level + 8, bz), VillageCoreBlock.Part.BODY));
        return List.copyOf(out);
    }

    /** Stage-0 blockstates in the same order as {@link #cells}. */
    public static List<BlockState> stageZeroStates(BlockPos center, int level, VillageCoreBlock block) {
        return cells(center, level).stream().map(cell -> block.defaultBlockState()
                .setValue(VillageCoreBlock.STAGE, 0).setValue(VillageCoreBlock.PART, cell.part())).toList();
    }

    public static List<BlockPos> roofCellsToOpen(BlockPos center, int level) {
        return List.of(new BlockPos(center.getX(), level + 5, center.getZ()));
    }

    /**
     * Farol del monumento: <b>de pie</b> junto al obelisco, sobre el suelo de la plaza. Antes colgaba de la piedra
     * del tejado del kiosco; al retirarse el kiosco ya no hay de dónde colgarlo, así que se apoya en el suelo
     * (si quedara en el aire, el juego lo rompería al actualizar el bloque).
     */
    public static BlockPos lanternPos(BlockPos center, int level) {
        return new BlockPos(center.getX() + 3, level + 1, center.getZ());
    }

    public static BlockPos bellPos(BlockPos center, int level) {
        return new BlockPos(center.getX() + 2, level + 1, center.getZ());
    }

    /** Material specified by the audited vanilla-equivalent obelisk appearance, without registry access. */
    public static Material materialAt(BlockPos center, int level, BlockPos pos) {
        if (!isCoreCell(center, level, pos)) return null;
        return pos.getY() == level + 7 ? Material.CALCITE : Material.AMETHYST_BLOCK;
    }

    public static boolean isCoreCell(BlockPos center, int level, BlockPos pos) {
        return cells(center, level).stream().anyMatch(cell -> cell.pos().equals(pos));
    }
}
