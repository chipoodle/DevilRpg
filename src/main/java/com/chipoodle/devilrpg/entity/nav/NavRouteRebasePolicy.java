package com.chipoodle.devilrpg.entity.nav;

import net.minecraft.core.BlockPos;

import java.util.List;

/**
 * Safely reconnects a route planned from a retained search anchor to the mob's current physical cell.
 * A route may only be reused when the mob is exactly at the anchor or exactly occupies a validated route node.
 * Adjacent/proximity matching is deliberately forbidden: it could skip a BREAK/BUILD/DROP transition.
 */
public final class NavRouteRebasePolicy {
    private NavRouteRebasePolicy() {}

    /**
     * Returns the original route at its anchor, or a suffix beginning at the exact occupied node.
     * The matching node is retained so the executor revalidates any action transition at that cell.
     * Returns {@code null} when the current cell is disconnected from the planned route.
     */
    public static NavRoute rebase(NavRoute route, BlockPos anchor, BlockPos current) {
        if (route == null || anchor == null || current == null) return null;
        if (anchor.equals(current)) return route;

        List<NavRoute.Node> nodes = route.nodes();
        for (int i = 0; i < nodes.size(); i++) {
            if (current.equals(nodes.get(i).pos())) {
                return new NavRoute(nodes.subList(i, nodes.size()), route.destination());
            }
        }
        return null;
    }
}
