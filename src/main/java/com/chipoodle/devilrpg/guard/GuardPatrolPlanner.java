package com.chipoodle.devilrpg.guard;

import net.minecraft.core.BlockPos;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Pure horizontal patrol planner. A guard only considers cells on its own feet level, connected by
 * 4-neighbour steps to the anchor. That keeps a wall guard on the rampart and a courtyard guard on
 * the courtyard floor instead of letting either wander onto roofs or down staircases.
 */
public final class GuardPatrolPlanner {
    private static final int[][] STEPS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private GuardPatrolPlanner() {
    }

    /**
     * Returns every cell reachable from {@code anchor} inside a square radius, excluding the anchor
     * itself. {@code walkable} receives candidate feet positions at {@code anchor.getY()}; the
     * anchor is the BFS source only and does not need to pass the predicate.
     */
    public static List<BlockPos> reachableTargets(BlockPos anchor, int radius,
                                                  Predicate<BlockPos> walkable) {
        List<BlockPos> reached = new ArrayList<>();
        if (radius <= 0) {
            return reached;
        }
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<Long> seen = new HashSet<>();
        seen.add(pack(anchor.getX(), anchor.getZ()));
        queue.add(anchor);
        while (!queue.isEmpty()) {
            BlockPos cell = queue.removeFirst();
            for (int[] step : STEPS) {
                int nextX = cell.getX() + step[0];
                int nextZ = cell.getZ() + step[1];
                if (Math.abs(nextX - anchor.getX()) > radius
                        || Math.abs(nextZ - anchor.getZ()) > radius) {
                    continue;
                }
                long key = pack(nextX, nextZ);
                if (!seen.add(key)) {
                    continue;
                }
                BlockPos next = new BlockPos(nextX, anchor.getY(), nextZ);
                if (!walkable.test(next)) {
                    continue;
                }
                reached.add(next);
                queue.add(next);
            }
        }
        return reached;
    }

    private static long pack(int x, int z) {
        return (long) x * 100_000L + z;
    }
}
