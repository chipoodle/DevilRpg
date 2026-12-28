package com.chipoodle.devilrpg.world;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.fml.loading.LoadingModList;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;

import java.util.HashSet;
import java.util.Set;

/**
 * Exercises Minecraft 1.21.1's actual random_spread implementation with the settlement's authored
 * spacing, separation, spread type and salt. This is an algorithm/seed contract; it deliberately does
 * not claim to generate terrain, validate biome suitability, or create StructureStarts.
 */
public final class MilitarySettlementPlacementDistributionTest {
    private static final int SPACING = 80;
    private static final int SEPARATION = 40;
    private static final int SALT = 14272635;
    private static final int REGION_RADIUS = 20;
    private static final long[] SEEDS = {
            1L, 2L, 3L, 42L, 123456789L, 8726948112533154197L, 20261228L, 20261229L
    };

    private static int assertions;

    public static void main(String[] args) {
        LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(),
                java.util.List.of(), java.util.Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();

        RandomSpreadStructurePlacement placement =
                new RandomSpreadStructurePlacement(SPACING, SEPARATION, RandomSpreadType.LINEAR, SALT);

        Set<ChunkPos> centerSeedCandidates = new HashSet<>();
        int totalCandidates = 0;
        int minimumNeighborDistanceSquared = Integer.MAX_VALUE;

        for (long seed : SEEDS) {
            Set<ChunkPos> positions = new HashSet<>();
            int[][] quadrants = new int[2][2];

            for (int regionX = -REGION_RADIUS; regionX <= REGION_RADIUS; regionX++) {
                for (int regionZ = -REGION_RADIUS; regionZ <= REGION_RADIUS; regionZ++) {
                    int regionChunkX = regionX * SPACING;
                    int regionChunkZ = regionZ * SPACING;
                    ChunkPos first = placement.getPotentialStructureChunk(seed, regionChunkX, regionChunkZ);
                    ChunkPos second = placement.getPotentialStructureChunk(seed, regionChunkX, regionChunkZ);

                    check(first.equals(second), "same seed and region must be deterministic");
                    check(first.x >= regionChunkX && first.x < regionChunkX + SPACING - SEPARATION,
                            "candidate X must stay inside its random_spread region");
                    check(first.z >= regionChunkZ && first.z < regionChunkZ + SPACING - SEPARATION,
                            "candidate Z must stay inside its random_spread region");

                    positions.add(first);
                    totalCandidates++;
                    int quadrantX = first.x - regionChunkX < (SPACING - SEPARATION) / 2 ? 0 : 1;
                    int quadrantZ = first.z - regionChunkZ < (SPACING - SEPARATION) / 2 ? 0 : 1;
                    quadrants[quadrantX][quadrantZ]++;
                }
            }

            int expected = (REGION_RADIUS * 2 + 1) * (REGION_RADIUS * 2 + 1);
            check(positions.size() == expected,
                    "one distinct placement candidate per region for seed " + seed);
            for (int x = 0; x < 2; x++) {
                for (int z = 0; z < 2; z++) {
                    check(quadrants[x][z] > 0,
                            "seed " + seed + " samples spread quadrant " + x + "/" + z);
                }
            }

            // Adjacent regions cannot produce candidates closer than separation + 1 chunks
            // along the separating axis. Measure the actual nearest neighbour across this map.
            for (ChunkPos candidate : positions) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dz == 0) continue;
                        ChunkPos neighbour = placement.getPotentialStructureChunk(
                                seed, candidate.x + dx * SPACING, candidate.z + dz * SPACING);
                        int deltaX = candidate.x - neighbour.x;
                        int deltaZ = candidate.z - neighbour.z;
                        minimumNeighborDistanceSquared = Math.min(
                                minimumNeighborDistanceSquared, deltaX * deltaX + deltaZ * deltaZ);
                    }
                }
            }

            centerSeedCandidates.add(placement.getPotentialStructureChunk(seed, 0, 0));

            System.out.println("SETTLEMENT_SPREAD_SEED seed=" + seed
                    + " regions=" + positions.size()
                    + " center=" + placement.getPotentialStructureChunk(seed, 0, 0)
                    + " quadrants=" + quadrants[0][0] + "," + quadrants[0][1]
                    + "," + quadrants[1][0] + "," + quadrants[1][1]);
        }

        check(centerSeedCandidates.size() >= 5,
                "different world seeds produce meaningful variation at the same region");
        check(minimumNeighborDistanceSquared >= (SEPARATION + 1) * (SEPARATION + 1),
                "nearest candidates in adjacent regions respect the configured exclusion gap");

        System.out.println("MILITARY_SETTLEMENT_PLACEMENT_DISTRIBUTION_TEST: OK ("
                + assertions + " assertions, " + totalCandidates + " real placement candidates, "
                + SEEDS.length + " seeds, minNeighborDistanceChunks="
                + Math.sqrt(minimumNeighborDistanceSquared) + ")");
    }

    private static void check(boolean condition, String message) {
        assertions++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
