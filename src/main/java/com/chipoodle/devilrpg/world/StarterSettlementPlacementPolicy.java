package com.chipoodle.devilrpg.world;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Pure deterministic policy for the guaranteed starter military settlement.
 *
 * <p>Coordinates are horizontal offsets from the invocation anchor. The first stage only
 * constrains the ring; the world-aware manager later verifies the real structure center, biome,
 * terrain and overlaps. Water is only selected when no usable land candidate exists.
 */
public final class StarterSettlementPlacementPolicy {

    public static final int MIN_DISTANCE_BLOCKS = 200;
    public static final int MAX_DISTANCE_BLOCKS = 600;
    public static final int CANDIDATE_ATTEMPTS = 16;
    private static final long CANDIDATE_SALT = 0x9E3779B97F4A7C15L;

    public enum SiteKind {
        USABLE_LAND,
        FALLBACK_LAND,
        WATER,
        INVALID
    }

    public record Offset(int x, int z) {
        public double distance() {
            return Math.hypot(x, z);
        }
    }

    private StarterSettlementPlacementPolicy() {
    }

    /**
     * Deterministic candidate offsets in the [200, 600] block annulus. Different seeds vary the
     * radius and angle; the same seed always returns the same ordered list.
     */
    public static List<Offset> candidateOffsets(long worldSeed, int count) {
        if (count <= 0) {
            return List.of();
        }
        Random random = new Random(worldSeed ^ CANDIDATE_SALT);
        List<Offset> result = new ArrayList<>(count);
        Set<Long> seen = new LinkedHashSet<>();
        int safety = 0;
        int maxAttempts = count * 96;
        while (result.size() < count && safety < maxAttempts) {
            safety++;
            double angle = random.nextDouble() * Math.PI * 2.0;
            int radius = MIN_DISTANCE_BLOCKS
                    + random.nextInt(MAX_DISTANCE_BLOCKS - MIN_DISTANCE_BLOCKS + 1);
            int x = (int) Math.round(Math.cos(angle) * radius);
            int z = (int) Math.round(Math.sin(angle) * radius);
            if (!inRing(x, z)) {
                continue;
            }
            long key = ((long) x << 32) ^ (z & 0xFFFFFFFFL);
            if (seen.add(key)) {
                result.add(new Offset(x, z));
            }
        }
        return List.copyOf(result);
    }

    /** True when the horizontal offset lies within the agreed inclusive annulus. */
    public static boolean inRing(int x, int z) {
        double distance = Math.hypot(x, z);
        return distance >= MIN_DISTANCE_BLOCKS && distance <= MAX_DISTANCE_BLOCKS;
    }

    /**
     * First land in the preferred biome set wins. If none exists, dry land outside that set is
     * used before water. Water is the last resort and invalid candidates never trigger it.
     */
    public static int selectIndex(List<SiteKind> kinds) {
        int firstFallbackLand = -1;
        int firstWater = -1;
        for (int i = 0; i < kinds.size(); i++) {
            SiteKind kind = kinds.get(i);
            if (kind == SiteKind.USABLE_LAND) {
                return i;
            }
            if (kind == SiteKind.FALLBACK_LAND && firstFallbackLand < 0) {
                firstFallbackLand = i;
            }
            if (kind == SiteKind.WATER && firstWater < 0) {
                firstWater = i;
            }
        }
        return firstFallbackLand >= 0 ? firstFallbackLand : firstWater;
    }
}
