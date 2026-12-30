package com.chipoodle.devilrpg.world;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class StarterSettlementPlacementPolicyTest {
    private static int checks;

    public static void main(String[] args) {
        ringContract();
        candidatesAreDeterministicAndVaried();
        selectionPrefersLandAndFallsBackToWaterOnly();
        System.out.println("STARTER_SETTLEMENT_POLICY_TEST PASS checks=" + checks);
    }

    private static void ringContract() {
        check(StarterSettlementPlacementPolicy.inRing(200, 0),
                "exactly 200 blocks is inside the guaranteed annulus");
        check(StarterSettlementPlacementPolicy.inRing(0, 600),
                "exactly 600 blocks is inside the guaranteed annulus");
        check(!StarterSettlementPlacementPolicy.inRing(199, 0),
                "199 blocks is outside the guaranteed annulus");
        check(!StarterSettlementPlacementPolicy.inRing(0, 601),
                "601 blocks is outside the guaranteed annulus");
        check(!StarterSettlementPlacementPolicy.inRing(0, 0),
                "the invocation anchor itself is outside the annulus");
        check(!StarterSettlementPlacementPolicy.inRing(100, 100),
                "diagonal offsets use Euclidean distance, not one axis");
    }

    private static void candidatesAreDeterministicAndVaried() {
        for (long seed : new long[]{1L, 2L, 3L, 42L, 123456789L, 1000003L, 424242L, 20261231L}) {
            List<StarterSettlementPlacementPolicy.Offset> first =
                    StarterSettlementPlacementPolicy.candidateOffsets(seed, 16);
            List<StarterSettlementPlacementPolicy.Offset> second =
                    StarterSettlementPlacementPolicy.candidateOffsets(seed, 16);
            check(first.size() == 16, "seed " + seed + " yields 16 deterministic candidates");
            check(first.equals(second), "seed " + seed + " is stable across calls");
            Set<Long> unique = new HashSet<>();
            int firstQuadrant = -1;
            Set<Integer> quadrants = new HashSet<>();
            Set<Integer> roundedDistances = new HashSet<>();
            for (StarterSettlementPlacementPolicy.Offset offset : first) {
                check(offset.distance() >= 200.0D && offset.distance() <= 600.0D,
                        "candidate stays inside the 200-600 block annulus");
                check(unique.add(((long) offset.x() << 32) ^ (offset.z() & 0xFFFFFFFFL)),
                        "candidate offsets are unique");
                int quadrant = (offset.x() >= 0 ? 0 : 1) + (offset.z() >= 0 ? 0 : 2);
                quadrants.add(quadrant);
                roundedDistances.add((int) Math.round(offset.distance() / 10.0D));
                if (firstQuadrant < 0) {
                    firstQuadrant = quadrant;
                }
            }
            check(quadrants.size() >= 2, "seed " + seed + " varies direction");
            check(roundedDistances.size() >= 4, "seed " + seed + " varies distance");
            check(firstQuadrant >= 0, "seed " + seed + " has a first candidate");
        }
        List<StarterSettlementPlacementPolicy.Offset> seed42 =
                StarterSettlementPlacementPolicy.candidateOffsets(42L, 16);
        List<StarterSettlementPlacementPolicy.Offset> seed43 =
                StarterSettlementPlacementPolicy.candidateOffsets(43L, 16);
        check(!seed42.equals(seed43), "different seeds produce different candidate lists");
    }

    private static void selectionPrefersLandAndFallsBackToWaterOnly() {
        check(StarterSettlementPlacementPolicy.selectIndex(List.of(
                StarterSettlementPlacementPolicy.SiteKind.WATER)) == 0,
                "water is selected when it is the only candidate");
        check(StarterSettlementPlacementPolicy.selectIndex(List.of(
                StarterSettlementPlacementPolicy.SiteKind.INVALID,
                StarterSettlementPlacementPolicy.SiteKind.WATER)) == 1,
                "invalid candidates do not block a water fallback");
        check(StarterSettlementPlacementPolicy.selectIndex(List.of(
                StarterSettlementPlacementPolicy.SiteKind.WATER,
                StarterSettlementPlacementPolicy.SiteKind.USABLE_LAND)) == 1,
                "usable land wins over water even when water is earlier");
        check(StarterSettlementPlacementPolicy.selectIndex(List.of(
                StarterSettlementPlacementPolicy.SiteKind.USABLE_LAND,
                StarterSettlementPlacementPolicy.SiteKind.WATER)) == 0,
                "the first usable land is chosen");
        check(StarterSettlementPlacementPolicy.selectIndex(List.of(
                StarterSettlementPlacementPolicy.SiteKind.INVALID,
                StarterSettlementPlacementPolicy.SiteKind.INVALID)) == -1,
                "only invalid candidates do not trigger the water fallback");
        check(StarterSettlementPlacementPolicy.selectIndex(List.of(
                StarterSettlementPlacementPolicy.SiteKind.WATER,
                StarterSettlementPlacementPolicy.SiteKind.FALLBACK_LAND)) == 1,
                "dry land outside the preferred biomes wins over water");
        check(StarterSettlementPlacementPolicy.selectIndex(List.of(
                StarterSettlementPlacementPolicy.SiteKind.FALLBACK_LAND,
                StarterSettlementPlacementPolicy.SiteKind.USABLE_LAND)) == 1,
                "preferred-biome land wins over fallback dry land");
        check(StarterSettlementPlacementPolicy.selectIndex(List.of(
                StarterSettlementPlacementPolicy.SiteKind.FALLBACK_LAND,
                StarterSettlementPlacementPolicy.SiteKind.WATER)) == 0,
                "fallback dry land is chosen before water");
        check(StarterSettlementPlacementPolicy.selectIndex(List.of()) == -1,
                "an empty candidate list has no fallback");
    }

    private static void check(boolean condition, String description) {
        checks++;
        if (!condition) {
            throw new AssertionError(description);
        }
    }

    private StarterSettlementPlacementPolicyTest() {
    }
}
