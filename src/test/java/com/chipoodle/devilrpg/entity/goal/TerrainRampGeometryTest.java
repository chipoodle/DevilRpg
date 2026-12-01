package com.chipoodle.devilrpg.entity.goal;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Regresión de N5-D: la rampa recta no puede empezar cuando el guardia está atascado junto a una pared de dos bloques
 * (la celda {@code +1} es el propio obstáculo). La rampa paralela debe subir por el lado de la pared hasta su cornisa.
 *
 * <p>Se prueba la geometría pura con un mundo falso: el test no inyecta resultados ni toca estado del planificador,
 * sólo describe bloques sólidos, agua, entidades de bloque, celdas protegidas y chunks descargados.</p>
 */
public final class TerrainRampGeometryTest {
    private static int assertions;

    public static void main(String[] args) {
        acceptsParallelRampAlongTwoHighWall();
        acceptsParallelRampAlongThreeHighWall();
        rejectsWhenThereIsNoTwoHighWall();
        rejectsWhenTheWallIsOnlyOneBlock();
        rejectsWhenTheCorniceIsNotSupported();
        rejectsWhenTheCorniceIsProtected();
        rejectsWhenTheCorniceIsWet();
        rejectsWhenAColumnHasABlockEntity();
        rejectsWhenAColumnIsSolid();
        rejectsWhenAColumnHasANonWaterFluid();
        rejectsWhenHeadSpaceIsBlocked();
        rejectsWhenTheColumnHasNoNaturalFloor();
        rejectsWhenDirectionsAreNotPerpendicular();
        rejectsWhenTheObstacleIsOnlyOneBlockHigh();
        System.out.println("TERRAIN_RAMP_GEOMETRY_TEST: OK (" + assertions + " assertions)");
    }

    private static void acceptsParallelRampAlongTwoHighWall() {
        FakeGrid grid = baseWorld();
        TerrainRampGeometry.Ramp ramp = TerrainRampGeometry.parallelRamp(grid, ORIGIN, Direction.SOUTH,
                Direction.EAST, 2);
        check("hay rampa junto a la pared de dos bloques", ramp != null);
        List<BlockPos> blocks = ramp.blocks();
        check("la rampa usa exactamente tres bloques", blocks.size() == 3);
        check("primer escalón lateral a un bloque de altura", blocks.contains(new BlockPos(1, 0, 0)));
        check("segundo escalón lateral a dos bloques de altura", blocks.contains(new BlockPos(2, 0, 0))
                && blocks.contains(new BlockPos(2, 1, 0)));
        check("la cornisa de la pared es el rellano", new BlockPos(2, 2, 1).equals(ramp.landing()));
        check("el rellano está dos bloques por encima de los pies", ramp.landing().getY() == ORIGIN.getY() + 2);
        check("ningún bloque invade la pared", !blocks.contains(new BlockPos(0, 0, 1))
                && !blocks.contains(new BlockPos(1, 0, 1)) && !blocks.contains(new BlockPos(2, 0, 1)));
        check("los escalones son cardinales y de un bloque",
                isStep(ORIGIN, blocks.get(0).above())
                        && isStep(blocks.get(0).above(), topOf(blocks).above())
                        && isStep(topOf(blocks).above(), ramp.landing()));
        check("ningún bloque supera el presupuesto de la rampa",
                blocks.size() <= TerrainRampGeometry.MAX_BLOCKS);

        TerrainRampGeometry.Ramp west = TerrainRampGeometry.parallelRamp(grid, ORIGIN, Direction.SOUTH,
                Direction.WEST, 2);
        check("la rampa también funciona por el lado oeste", west != null
                && west.blocks().contains(new BlockPos(-1, 0, 0))
                && new BlockPos(-2, 2, 1).equals(west.landing()));
    }

    private static void acceptsParallelRampAlongThreeHighWall() {
        FakeGrid grid = baseWorld();
        for (int x = -6; x <= 6; x++) {
            grid.solid.add(new BlockPos(x, 2, 1));
        }
        TerrainRampGeometry.Ramp ramp = TerrainRampGeometry.parallelRamp(grid, ORIGIN, Direction.SOUTH,
                Direction.EAST, 3);
        check("hay rampa junto a una pared de tres bloques", ramp != null);
        check("la rampa de tres escalones usa seis bloques", ramp.blocks().size() == 6);
        check("los tres escalones están donde toca",
                ramp.blocks().contains(new BlockPos(1, 0, 0))
                        && ramp.blocks().contains(new BlockPos(2, 0, 0))
                        && ramp.blocks().contains(new BlockPos(2, 1, 0))
                        && ramp.blocks().contains(new BlockPos(3, 0, 0))
                        && ramp.blocks().contains(new BlockPos(3, 1, 0))
                        && ramp.blocks().contains(new BlockPos(3, 2, 0)));
        check("el rellano es la cornisa de la pared de tres bloques",
                new BlockPos(3, 3, 1).equals(ramp.landing()));
        check("la subida de tres escalones no supera el presupuesto",
                ramp.blocks().size() <= TerrainRampGeometry.MAX_BLOCKS);
        check("cuatro bloques de banco quedan fuera del alcance de la rampa",
                TerrainRampGeometry.parallelRamp(grid, ORIGIN, Direction.SOUTH, Direction.EAST, 4) == null);
    }

    private static void rejectsWhenThereIsNoTwoHighWall() {
        FakeGrid grid = baseWorld();
        grid.solid.remove(new BlockPos(0, 1, 1));
        check("sin pared de dos bloques no hay rampa paralela",
                TerrainRampGeometry.parallelRamp(grid, ORIGIN, Direction.SOUTH, Direction.EAST, 2) == null);
    }

    private static void rejectsWhenTheWallIsOnlyOneBlock() {
        FakeGrid grid = baseWorld();
        for (int x = -6; x <= 6; x++) {
            grid.solid.remove(new BlockPos(x, 1, 1));
        }
        check("una pared de un bloque no es un atasco real",
                TerrainRampGeometry.parallelRamp(grid, ORIGIN, Direction.SOUTH, Direction.EAST, 2) == null);
    }

    private static void rejectsWhenTheCorniceIsNotSupported() {
        FakeGrid grid = baseWorld();
        grid.solid.remove(new BlockPos(2, 1, 1));
        check("sin cornisa soportada no se acepta el rellano",
                TerrainRampGeometry.parallelRamp(grid, ORIGIN, Direction.SOUTH, Direction.EAST, 2) == null);
    }

    private static void rejectsWhenTheCorniceIsWet() {
        FakeGrid feetWet = baseWorld();
        feetWet.water.add(new BlockPos(2, 2, 1));
        check("una cornisa con agua en los pies no se acepta",
                TerrainRampGeometry.parallelRamp(feetWet, ORIGIN, Direction.SOUTH, Direction.EAST, 2) == null);

        FakeGrid headWet = baseWorld();
        headWet.water.add(new BlockPos(2, 3, 1));
        check("una cornisa con agua a la altura de la cabeza no se acepta",
                TerrainRampGeometry.parallelRamp(headWet, ORIGIN, Direction.SOUTH, Direction.EAST, 2) == null);

        FakeGrid supportWet = baseWorld();
        supportWet.water.add(new BlockPos(2, 1, 1));
        check("un soporte inundado no se acepta como cornisa",
                TerrainRampGeometry.parallelRamp(supportWet, ORIGIN, Direction.SOUTH, Direction.EAST, 2) == null);
    }

    private static void rejectsWhenTheCorniceIsProtected() {
        FakeGrid grid = baseWorld();
        grid.protectedCells.add(new BlockPos(2, 2, 1));
        check("un rellano protegido no se acepta",
                TerrainRampGeometry.parallelRamp(grid, ORIGIN, Direction.SOUTH, Direction.EAST, 2) == null);
    }

    private static void rejectsWhenAColumnHasABlockEntity() {
        FakeGrid grid = baseWorld();
        grid.blockEntities.add(new BlockPos(1, 0, 0));
        check("una columna con bloque-entidad se rechaza",
                TerrainRampGeometry.parallelRamp(grid, ORIGIN, Direction.SOUTH, Direction.EAST, 2) == null);
    }

    private static void rejectsWhenAColumnIsSolid() {
        FakeGrid grid = baseWorld();
        grid.solid.add(new BlockPos(1, 0, 0));
        check("una columna ocupada por un sólido se rechaza",
                TerrainRampGeometry.parallelRamp(grid, ORIGIN, Direction.SOUTH, Direction.EAST, 2) == null);
    }

    private static void rejectsWhenAColumnHasANonWaterFluid() {
        FakeGrid grid = baseWorld();
        grid.water.remove(new BlockPos(2, 1, 0));
        grid.otherFluids.add(new BlockPos(2, 1, 0));
        check("un fluido que no es agua se rechaza",
                TerrainRampGeometry.parallelRamp(grid, ORIGIN, Direction.SOUTH, Direction.EAST, 2) == null);
    }

    private static void rejectsWhenHeadSpaceIsBlocked() {
        FakeGrid grid = baseWorld();
        grid.solid.add(new BlockPos(1, 1, 0));
        check("un techo sobre la columna se rechaza",
                TerrainRampGeometry.parallelRamp(grid, ORIGIN, Direction.SOUTH, Direction.EAST, 2) == null);
    }

    private static void rejectsWhenTheColumnHasNoNaturalFloor() {
        FakeGrid grid = baseWorld();
        for (int depth = 1; depth <= 4; depth++) {
            grid.solid.remove(new BlockPos(1, -depth, 0));
        }
        check("una columna sin suelo natural se rechaza",
                TerrainRampGeometry.parallelRamp(grid, ORIGIN, Direction.SOUTH, Direction.EAST, 2) == null);
    }

    private static void rejectsWhenDirectionsAreNotPerpendicular() {
        FakeGrid grid = baseWorld();
        check("una lateral no perpendicular se rechaza",
                TerrainRampGeometry.parallelRamp(grid, ORIGIN, Direction.SOUTH, Direction.SOUTH, 2) == null);
        check("una dirección vertical se rechaza",
                TerrainRampGeometry.parallelRamp(grid, ORIGIN, Direction.UP, Direction.EAST, 2) == null);
    }

    private static void rejectsWhenTheObstacleIsOnlyOneBlockHigh() {
        FakeGrid grid = baseWorld();
        check("rise=1 no construye rampa paralela",
                TerrainRampGeometry.parallelRamp(grid, ORIGIN, Direction.SOUTH, Direction.EAST, 1) == null);
    }

    // --- mundo falso --------------------------------------------------------------------------------

    private static final BlockPos ORIGIN = new BlockPos(0, 0, 0);

    private static boolean isStep(BlockPos from, BlockPos to) {
        int dx = Math.abs(from.getX() - to.getX());
        int dy = to.getY() - from.getY();
        int dz = Math.abs(from.getZ() - to.getZ());
        return dx + dz == 1 && dy >= 0 && dy <= 1;
    }

    /** Bloque más alto de la rampa: es la columna junto a la pared y sobre ella se pisa para entrar al rellano. */
    private static BlockPos topOf(List<BlockPos> blocks) {
        BlockPos top = blocks.get(0);
        for (BlockPos pos : blocks) {
            if (pos.getY() > top.getY()) {
                top = pos;
            }
        }
        return top;
    }

    /**
     * Suelo sólido en y=-1, pared de dos bloques en z=1 (x de -6 a 6), agua en las celdas de las dos rampas
     * (este y oeste) y cornisa sólida en y=1 sobre la pared.
     */
    private static FakeGrid baseWorld() {
        FakeGrid grid = new FakeGrid();
        for (int x = -8; x <= 8; x++) {
            for (int z = -2; z <= 3; z++) {
                grid.solid.add(new BlockPos(x, -1, z));
            }
        }
        for (int x = -6; x <= 6; x++) {
            grid.solid.add(new BlockPos(x, 0, 1));
            grid.solid.add(new BlockPos(x, 1, 1));
        }
        grid.water.add(new BlockPos(1, 0, 0));
        grid.water.add(new BlockPos(2, 0, 0));
        grid.water.add(new BlockPos(2, 1, 0));
        grid.water.add(new BlockPos(-1, 0, 0));
        grid.water.add(new BlockPos(-2, 0, 0));
        grid.water.add(new BlockPos(-2, 1, 0));
        return grid;
    }

    private static final class FakeGrid implements TerrainRampGeometry.Grid {
        private final Set<BlockPos> solid = new HashSet<>();
        private final Set<BlockPos> water = new HashSet<>();
        private final Set<BlockPos> otherFluids = new HashSet<>();
        private final Set<BlockPos> blockEntities = new HashSet<>();
        private final Set<BlockPos> protectedCells = new HashSet<>();
        private final Set<BlockPos> unloaded = new HashSet<>();

        @Override
        public boolean chunkLoaded(BlockPos pos) {
            return !unloaded.contains(pos);
        }

        @Override
        public boolean solid(BlockPos pos) {
            return solid.contains(pos);
        }

        @Override
        public boolean fluidEmpty(BlockPos pos) {
            return !water.contains(pos) && !otherFluids.contains(pos);
        }

        @Override
        public boolean waterFluid(BlockPos pos) {
            return water.contains(pos);
        }

        @Override
        public boolean blockEntity(BlockPos pos) {
            return blockEntities.contains(pos);
        }

        @Override
        public boolean protectedCell(BlockPos pos) {
            return protectedCells.contains(pos);
        }
    }

    private static void check(String name, boolean condition) {
        assertions++;
        if (!condition) {
            throw new AssertionError(name);
        }
    }
}
