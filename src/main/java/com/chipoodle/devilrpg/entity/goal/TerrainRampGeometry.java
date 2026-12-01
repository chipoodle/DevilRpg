package com.chipoodle.devilrpg.entity.goal;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import java.util.ArrayList;
import java.util.List;

/**
 * Geometría pura de la rampa de recuperación de terreno.
 *
 * <p>La rampa recta original exige dos celdas libres por delante y el rellano en {@code +3}. Eso es imposible cuando el
 * guardia está <b>genuinamente atascado junto a un obstáculo</b>: su celda de avance ({@code +1}) es justamente el
 * obstáculo que lo detuvo, así que toda candidata alineada colisiona ({@code PLACEMENT_COLLISION}) y el plan se
 * rechaza siempre (defecto reproducido en N5-D, runtime 2026-12-01).</p>
 *
 * <p>Esta clase añade la <b>rampa paralela</b>: cuando el obstáculo es una pared de {@code rise} bloques de alto en
 * la dirección alineada con el destino, la escalera se construye <b>a lo largo de la pared</b> (columna 1 a 1 bloque
 * de altura, columna 2 a 2) y el rellano es la <b>cornisa de la propia pared</b>, justo delante de la última columna.
 * Cada tramo es un escalón cardinal de un bloque, de modo que la navegación posterior es un camino real:</p>
 *
 * <pre>
 *   pared:      [P][P]   &lt;- cornisa (rellano) en y+2
 *   rampa:   [C2][P]
 *            [C1][C2]
 *            [G ][C1]   &lt;- guardia (G) atascado, agua/aire en las celdas de la rampa
 * </pre>
 *
 * <p>No relaja ninguna validación: sólo coloca en celdas realmente libres (sin colisión, sin bloque-entidad, sin
 * fluidos distintos del agua), exige soporte natural dentro de {@link #MAX_SUPPORT_DEPTH}, espacio de cuerpo y una
 * cornisa seca, soportada y no protegida. Es pura (recibe un {@link Grid}) para poder probarla sin mundo.</p>
 */
final class TerrainRampGeometry {
    static final int MAX_SUPPORT_DEPTH = 4;
    static final int MAX_BLOCKS = 8;
    /**
     * Altura máxima de pared que sube la rampa paralela. Un banco de 2 bloques a veces se deja trepar por el propio
     * escape de agua (impulso + salto), así que el atasco real que hay que resolver es el de 3 bloques: con escalones
     * de 1 bloque son 1+2+3 = 6 bloques de obra, dentro del presupuesto de 8.
     */
    static final int MAX_PARALLEL_RISE = 3;

    /** Consultas de mundo que necesita la geometría. La producción las respalda con {@code ServerLevel}. */
    interface Grid {
        boolean chunkLoaded(BlockPos pos);

        /** Colisión de bloque no vacía (sólido para pies/cabeza). */
        boolean solid(BlockPos pos);

        boolean fluidEmpty(BlockPos pos);

        boolean waterFluid(BlockPos pos);

        boolean blockEntity(BlockPos pos);

        boolean protectedCell(BlockPos pos);
    }

    /** Rampa lista para construir: bloques en orden ascendente y rellano seco donde termina la navegación. */
    record Ramp(List<BlockPos> blocks, BlockPos landing) {}

    private TerrainRampGeometry() {}

    /**
     * Rampa paralela a un obstáculo de {@code rise} bloques de altura situado en {@code origin + direction}.
     *
     * @param grid      consultas de mundo (sin mutarlas)
     * @param origin    celda de los pies del guardia atascado
     * @param direction dirección alineada con el destino estratégico (la del obstáculo)
     * @param lateral   lado por el que se sube (perpendicular a {@code direction})
     * @param rise      altura del obstáculo; sólo tiene sentido a partir de 2 (con 1 el guardia no está atascado)
     * @return la rampa, o {@code null} si la geometría no es construible o el rellano no es válido
     */
    static Ramp parallelRamp(Grid grid, BlockPos origin, Direction direction, Direction lateral, int rise) {
        if (grid == null || origin == null || direction == null || lateral == null) {
            return null;
        }
        if (direction.getAxis().isVertical() || lateral.getAxis().isVertical()) {
            return null;
        }
        if (direction.getStepX() * lateral.getStepX() + direction.getStepZ() * lateral.getStepZ() != 0) {
            return null; // no son perpendiculares: no es una esquina cardinal
        }
        if (rise < 2 || rise > MAX_PARALLEL_RISE) {
            return null; // un obstáculo de un bloque se sube andando; más de tres no cabe en una rampa corta
        }
        BlockPos blocker = origin.relative(direction, 1);
        for (int dy = 0; dy < rise; dy++) {
            BlockPos cell = blocker.above(dy);
            if (!grid.chunkLoaded(cell) || !grid.solid(cell) || !grid.fluidEmpty(cell)) {
                return null; // no hay pared real: no se construye una rampa paralela "por si acaso"
            }
        }
        BlockPos topColumn = origin.relative(lateral, rise);
        BlockPos landing = topColumn.relative(direction, 1).above(rise);
        if (!landingValid(grid, landing)) {
            return null;
        }
        List<BlockPos> blocks = new ArrayList<>();
        for (int columnIndex = 1; columnIndex <= rise; columnIndex++) {
            BlockPos column = origin.relative(lateral, columnIndex);
            int topBlockY = origin.getY() + columnIndex - 1;
            int supportY = supportY(grid, column);
            if (supportY == Integer.MIN_VALUE || supportY >= topBlockY) {
                return null; // columna sin suelo natural dentro del presupuesto
            }
            for (int y = supportY + 1; y <= topBlockY; y++) {
                BlockPos place = new BlockPos(column.getX(), y, column.getZ());
                if (!placementAllowed(grid, place)
                        || !bodyFree(grid, place.above())
                        || !bodyFree(grid, place.above(2))) {
                    return null;
                }
                blocks.add(place);
            }
        }
        if (blocks.isEmpty() || blocks.size() > MAX_BLOCKS) {
            return null;
        }
        return new Ramp(List.copyOf(blocks), landing);
    }

    static boolean landingValid(Grid grid, BlockPos feet) {
        if (feet == null || !grid.chunkLoaded(feet) || grid.protectedCell(feet)) {
            return false;
        }
        BlockPos support = feet.below();
        // Conformidad estricta con esRellanoValido: esEspacioLibre exige celda Y cabeza sin colisión **y sin fluido**.
        // Omitir el fluido aceptaba una cornisa mojada (agua/lava sobre la pared) que el ejecutor rechaza al final,
        // dejando la escalera construida y un ciclo de recuperación perdido (defecto hallado en la auditoría N5).
        return grid.chunkLoaded(support)
                && grid.solid(support)
                && grid.fluidEmpty(support)
                && bodyFree(grid, feet)
                && grid.fluidEmpty(feet)
                && bodyFree(grid, feet.above())
                && grid.fluidEmpty(feet.above());
    }

    static boolean placementAllowed(Grid grid, BlockPos pos) {
        if (pos == null || !grid.chunkLoaded(pos) || grid.protectedCell(pos) || grid.blockEntity(pos)) {
            return false;
        }
        if (grid.solid(pos)) {
            return false;
        }
        return grid.fluidEmpty(pos) || grid.waterFluid(pos);
    }

    static boolean bodyFree(Grid grid, BlockPos pos) {
        return grid.chunkLoaded(pos) && !grid.solid(pos);
    }

    static int supportY(Grid grid, BlockPos column) {
        for (int depth = 1; depth <= MAX_SUPPORT_DEPTH; depth++) {
            BlockPos below = column.below(depth);
            if (!grid.chunkLoaded(below)) {
                return Integer.MIN_VALUE;
            }
            if (grid.solid(below) && grid.fluidEmpty(below)) {
                return below.getY();
            }
        }
        return Integer.MIN_VALUE;
    }
}
