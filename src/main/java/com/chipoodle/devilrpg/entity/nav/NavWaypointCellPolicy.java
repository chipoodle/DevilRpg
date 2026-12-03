package com.chipoodle.devilrpg.entity.nav;

import java.util.function.IntPredicate;

/**
 * Regla pura para elegir la celda de un waypoint de persecución: soporte sólido, pies y cabeza sin colisión
 * ni fluido, y búsqueda vertical acotada alrededor de la Y interpolada.
 */
public final class NavWaypointCellPolicy {

    public static final int NO_VALID_OFFSET = Integer.MIN_VALUE;

    private NavWaypointCellPolicy() {
    }

    /** Celda de pie válida: sin colisión en pies/cabeza, sin fluido y con una cara sólida debajo. */
    public static boolean isStandable(boolean feetCollision, boolean headCollision,
                                      boolean feetFluid, boolean headFluid, boolean support) {
        return !feetCollision && !headCollision && !feetFluid && !headFluid && support;
    }

    /**
     * Variante para consumidores con acceso al mundo. Es la misma regla que usa el waypoint y evita
     * que una orilla sumergida (suelo sólido con pies/cabeza en agua) se acepte como destino de escape.
     */
    public static boolean isStandable(net.minecraft.world.level.BlockGetter level,
                                      net.minecraft.core.BlockPos feet) {
        if (level == null || feet == null) {
            return false;
        }
        var head = feet.above();
        var feetState = level.getBlockState(feet);
        var headState = level.getBlockState(head);
        var ground = level.getBlockState(feet.below());
        return isStandable(
                !feetState.getCollisionShape(level, feet).isEmpty(),
                !headState.getCollisionShape(level, head).isEmpty(),
                !feetState.getFluidState().isEmpty(),
                !headState.getFluidState().isEmpty(),
                !ground.getCollisionShape(level, feet.below()).isEmpty());
    }

    /**
     * Busca el offset vertical válido más cercano a la Y base, primero hacia arriba y luego hacia abajo.
     * Sólo consulta {@code [baseY - maxDown, baseY + maxUp]}. Devuelve {@link #NO_VALID_OFFSET} si no hay.
     */
    public static int nearestVerticalOffset(int baseY, int maxUp, int maxDown, IntPredicate yIsStandable) {
        if (maxUp < 0 || maxDown < 0 || yIsStandable == null) {
            return NO_VALID_OFFSET;
        }
        for (int offset = 0; offset <= maxUp || offset <= maxDown; offset++) {
            if (offset <= maxUp && yIsStandable.test(baseY + offset)) {
                return offset;
            }
            if (offset > 0 && offset <= maxDown && yIsStandable.test(baseY - offset)) {
                return -offset;
            }
        }
        return NO_VALID_OFFSET;
    }
}
