package com.chipoodle.devilrpg.world;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.world.StarterSettlementPlacementPolicy.Offset;
import com.chipoodle.devilrpg.world.StarterSettlementPlacementPolicy.SiteKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

/**
 * Generates and locates the guaranteed starter military settlement for new Overworld worlds.
 *
 * <p>This is a server-side bootstrap, not a replacement for the normal {@code random_spread}
 * structure set. The candidate ring, land preference and water-only fallback are decided by
 * {@link StarterSettlementPlacementPolicy}; this class performs the world-aware validation and
 * materializes the real {@code devilrpg:military_settlement} structure (variant, rotation, guards
 * and NBT) through {@link Structure#generate} and {@link StructureStart#placeInChunk}.
 */
public final class StarterSettlementManager {

    public static final TagKey<Structure> MILITARY_STRUCTURE_TAG = TagKey.create(
            Registries.STRUCTURE,
            ResourceLocation.fromNamespaceAndPath(DevilRpg.MODID, "military_settlements"));
    public static final TagKey<Biome> MILITARY_BIOME_TAG = TagKey.create(
            Registries.BIOME,
            ResourceLocation.fromNamespaceAndPath(
                    DevilRpg.MODID, "has_structure/military_settlement"));

    public static final ResourceLocation MILITARY_STRUCTURE_ID =
            ResourceLocation.fromNamespaceAndPath(DevilRpg.MODID, "military_settlement");
    private static final int ROUTINE_SEARCH_RADIUS_REGIONS = 2;
    private static final int MAX_LAND_HEIGHT_VARIATION = 5;
    /**
     * The authored templates have their courtyard floor at local y=3 over a solid three-block
     * foundation and {@code start_height: {"absolute": -3}} in the structure JSON. Keeping the
     * offsets here aligned with that data keeps the starter floor on the world-surface heightmap.
     */
    private static final int SETTLEMENT_FLOOR_OFFSET = 3;
    /** Deep support skirt under the octagonal footprint for uneven land in the starter path. */
    private static final int LAND_FOUNDATION_DEPTH = 12;
    private static final int WALL_OUTER_INSET = 3;
    private static final int CORNER_CUT = 12;
    private static final int SETTLEMENT_SIDE = 49;
    /** Bbox margin that covers the enlarged island radius and its six-block pier. */
    private static final int WATER_ISLAND_MARGIN = 24;
    private static final int WATER_ISLAND_EXTRA_RADIUS = 4;
    private static final int WATER_ISLAND_DEPTH = 14;
    private static final int WATER_PIER_LENGTH = 6;
    private static final int RETRY_DELAY_TICKS = 100;

    /** Server-level retry cooldown; only touched on the server thread. */
    private static final Map<ServerLevel, Long> NEXT_ATTEMPT = new WeakHashMap<>();

    private StarterSettlementManager() {
    }

    /**
     * Marks a freshly generated world as eligible when its initial ritual is created.
     * Existing worlds whose ritual already existed are intentionally not armed again.
     */
    public static void onRitualGenerated(ServerLevel level, BlockPos invocationAnchor, boolean newRitual) {
        if (level == null || level.dimension() != Level.OVERWORLD) {
            return;
        }
        StarterSettlementSavedData data = StarterSettlementSavedData.get(level);
        if (newRitual) {
            data.arm(invocationAnchor);
            NEXT_ATTEMPT.remove(level);
            DevilRpg.LOGGER.info("[StarterSettlement] mundo nuevo armado; ancla={}",
                    invocationAnchor == null ? "null" : invocationAnchor.toShortString());
        }
    }

    /** Called from the server tick event to finish an armed starter after login. */
    public static void tick(ServerLevel overworld, long gameTime) {
        if (overworld == null || overworld.dimension() != Level.OVERWORLD) {
            return;
        }
        StarterSettlementSavedData data = StarterSettlementSavedData.get(overworld);
        if (!data.isArmed() || data.hasStarter() || !structuresEnabled(overworld)) {
            return;
        }
        long next = NEXT_ATTEMPT.getOrDefault(overworld, 0L);
        if (gameTime < next) {
            return;
        }
        NEXT_ATTEMPT.put(overworld, gameTime + RETRY_DELAY_TICKS);
        ensure(overworld, data.getAnchor());
    }

    public static boolean structuresEnabled(ServerLevel level) {
        return level.getServer().getWorldData().worldGenOptions().generateStructures();
    }

    /**
     * Ensures the armed world has its starter settlement. Returns its center once materialized.
     * Existing saves without an armed state, non-Overworld levels and explicitly disabled
     * structure generation are left untouched.
     */
    public static Optional<BlockPos> ensure(ServerLevel level, BlockPos fallbackAnchor) {
        if (level == null || level.dimension() != Level.OVERWORLD || !structuresEnabled(level)) {
            return Optional.empty();
        }
        StarterSettlementSavedData data = StarterSettlementSavedData.get(level);
        if (!data.isArmed()) {
            return Optional.empty();
        }
        if (data.hasStarter()) {
            return Optional.of(data.getCenter());
        }
        BlockPos anchor = data.getAnchor() != null ? data.getAnchor() : fallbackAnchor;
        if (anchor == null) {
            return Optional.empty();
        }
        if (data.getAnchor() == null) {
            data.arm(anchor);
        }
        Structure structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE)
                .get(MILITARY_STRUCTURE_ID);
        if (structure == null) {
            DevilRpg.LOGGER.error("[StarterSettlement] estructura {} no registrada", MILITARY_STRUCTURE_ID);
            return Optional.empty();
        }

        List<Offset> offsets = StarterSettlementPlacementPolicy.candidateOffsets(
                level.getSeed(), StarterSettlementPlacementPolicy.CANDIDATE_ATTEMPTS);
        List<SiteCandidate> fallbackLands = new ArrayList<>();
        List<SiteCandidate> waterCandidates = new ArrayList<>();
        for (Offset offset : offsets) {
            SiteCandidate candidate = evaluate(level, structure, anchor, offset);
            if (candidate == null) {
                continue;
            }
            if (candidate.kind() == SiteKind.USABLE_LAND) {
                if (place(level, structure, candidate.start(), candidate.bbox(), candidate.center(), false, anchor)) {
                    data.setStarter(candidate.center(), false);
                    DevilRpg.LOGGER.info("[StarterSettlement] inicial colocado en tierra: centro={} offset={} anillo={}",
                            candidate.center().toShortString(), offset, offsets.size());
                    return Optional.of(candidate.center());
                }
            } else if (candidate.kind() == SiteKind.WATER && waterCandidates.isEmpty()) {
                waterCandidates.add(candidate);
            } else if (candidate.kind() == SiteKind.FALLBACK_LAND && fallbackLands.isEmpty()) {
                fallbackLands.add(candidate);
            }
        }

        if (!fallbackLands.isEmpty()) {
            SiteCandidate candidate = fallbackLands.get(0);
            if (place(level, structure, candidate.start(), candidate.bbox(), candidate.center(), false, anchor)) {
                data.setStarter(candidate.center(), false);
                DevilRpg.LOGGER.info(
                        "[StarterSettlement] inicial colocado en tierra de reserva fuera del tag preferido: centro={}",
                        candidate.center().toShortString());
                return Optional.of(candidate.center());
            }
        }

        if (!waterCandidates.isEmpty()) {
            SiteCandidate candidate = waterCandidates.get(0);
            if (place(level, structure, candidate.start(), candidate.bbox(), candidate.center(), true, anchor)) {
                data.setStarter(candidate.center(), true);
                DevilRpg.LOGGER.info(
                        "[StarterSettlement] inicial colocado con fallback de agua: centro={}",
                        candidate.center().toShortString());
                return Optional.of(candidate.center());
            }
        }
        DevilRpg.LOGGER.error(
                "[StarterSettlement] no se pudo materializar el asentamiento inicial en el anillo de {} bloques; se reintentará",
                StarterSettlementPlacementPolicy.MAX_DISTANCE_BLOCKS);
        return Optional.empty();
    }

    public static Optional<BlockPos> nearestSettlement(ServerLevel overworld, BlockPos origin) {
        if (overworld == null || overworld.dimension() != Level.OVERWORLD
                || !structuresEnabled(overworld)) {
            return Optional.empty();
        }
        StarterSettlementSavedData data = StarterSettlementSavedData.get(overworld);
        BlockPos starter = data.getCenter();
        Structure structure = overworld.registryAccess().registryOrThrow(Registries.STRUCTURE)
                .get(MILITARY_STRUCTURE_ID);
        BlockPos regular = structure == null ? null
                : overworld.findNearestMapStructure(
                        MILITARY_STRUCTURE_TAG, origin, ROUTINE_SEARCH_RADIUS_REGIONS, false);
        if (starter == null) {
            return Optional.ofNullable(regular);
        }
        if (regular == null) {
            return Optional.of(starter);
        }
        return horizontalDistanceSqr(origin, regular) < horizontalDistanceSqr(origin, starter)
                ? Optional.of(regular) : Optional.of(starter);
    }

    private static SiteCandidate evaluate(ServerLevel level, Structure structure,
                                          BlockPos anchor, Offset offset) {
        int targetX = anchor.getX() + offset.x();
        int targetZ = anchor.getZ() + offset.z();
        ChunkPos requestedChunk = new ChunkPos(targetX >> 4, targetZ >> 4);
        StructureStart start = generateStart(level, structure, requestedChunk);
        if (start == null || !start.isValid()) {
            return null;
        }
        BoundingBox bbox = actualBoundingBox(start);
        BlockPos center = BlockPos.containing(
                (bbox.minX() + bbox.maxX()) / 2.0D,
                bbox.minY(),
                (bbox.minZ() + bbox.maxZ()) / 2.0D);
        double distance = Math.hypot(
                center.getX() - anchor.getX(),
                center.getZ() - anchor.getZ());
        if (distance < StarterSettlementPlacementPolicy.MIN_DISTANCE_BLOCKS
                || distance > StarterSettlementPlacementPolicy.MAX_DISTANCE_BLOCKS) {
            return null;
        }
        loadChunks(level, bbox);
        SiteKind kind = classify(level, bbox, center);
        if (kind == SiteKind.INVALID) {
            return null;
        }
        int margin = kind == SiteKind.WATER ? WATER_ISLAND_MARGIN : 2;
        if (overlapsExistingStructure(level, bbox.inflatedBy(margin))) {
            return null;
        }
        return new SiteCandidate(start, bbox, center, kind);
    }

    private static StructureStart generateStart(ServerLevel level, Structure structure, ChunkPos chunkPos) {
        try {
            return structure.generate(
                    level.registryAccess(),
                    level.getChunkSource().getGenerator(),
                    level.getChunkSource().getGenerator().getBiomeSource(),
                    level.getChunkSource().randomState(),
                    level.getStructureManager(),
                    level.getSeed(),
                    chunkPos,
                    0,
                    level,
                    biome -> true);
        } catch (RuntimeException error) {
            DevilRpg.LOGGER.debug("[StarterSettlement] candidato {} descartado al generar el start",
                    chunkPos, error);
            return null;
        }
    }

    private static SiteKind classify(ServerLevel level, BoundingBox bbox, BlockPos center) {
        int[][] samples = {
                {center.getX(), center.getZ()},
                {bbox.minX() + 2, bbox.minZ() + 2},
                {bbox.minX() + 2, bbox.maxZ() - 2},
                {bbox.maxX() - 2, bbox.minZ() + 2},
                {bbox.maxX() - 2, bbox.maxZ() - 2}
        };
        int waterSamples = 0;
        int minHeight = Integer.MAX_VALUE;
        int maxHeight = Integer.MIN_VALUE;
        for (int[] sample : samples) {
            int height = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sample[0], sample[1]);
            minHeight = Math.min(minHeight, height);
            maxHeight = Math.max(maxHeight, height);
            if (isWaterTop(level, sample[0], height, sample[1])) {
                waterSamples++;
            }
        }
        Holder<Biome> biome = level.getBiome(center);
        boolean allowedBiome = biome.is(MILITARY_BIOME_TAG);
        if (waterSamples == 0) {
            if (allowedBiome && (maxHeight - minHeight) <= MAX_LAND_HEIGHT_VARIATION) {
                return SiteKind.USABLE_LAND;
            }
            // Dry land is still land: outside the preferred biomes or with uneven relief it is
            // used before water, without terraforming. This keeps the guarantee in desert,
            // badlands or mountain starts; only water triggers the island fallback.
            return SiteKind.FALLBACK_LAND;
        }
        boolean waterBiome = biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_RIVER);
        if (waterSamples >= 3 || (waterBiome && waterSamples > 0)) {
            return SiteKind.WATER;
        }
        return SiteKind.INVALID;
    }

    private static boolean isWaterTop(ServerLevel level, int x, int height, int z) {
        for (int dy = 0; dy <= 2; dy++) {
            BlockPos pos = new BlockPos(x, height - 1 - dy, z);
            if (level.getFluidState(pos).is(FluidTags.WATER)) {
                return true;
            }
        }
        return false;
    }

    private static boolean overlapsExistingStructure(ServerLevel level, BoundingBox marginBox) {
        int minChunkX = Math.floorDiv(marginBox.minX(), 16) - 1;
        int maxChunkX = Math.floorDiv(marginBox.maxX(), 16) + 1;
        int minChunkZ = Math.floorDiv(marginBox.minZ(), 16) - 1;
        int maxChunkZ = Math.floorDiv(marginBox.maxZ(), 16) + 1;
        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                for (StructureStart existing
                        : level.structureManager().startsForStructure(new ChunkPos(cx, cz), s -> true)) {
                    if (existing.isValid() && existing.getBoundingBox().intersects(marginBox)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static void loadChunks(ServerLevel level, BoundingBox bbox) {
        ChunkPos.rangeClosed(
                new ChunkPos(bbox.minX() >> 4, bbox.minZ() >> 4),
                new ChunkPos(bbox.maxX() >> 4, bbox.maxZ() >> 4)
        ).forEach(chunkPos -> level.getChunk(chunkPos.x, chunkPos.z));
    }

    /**
     * StructureStart#getBoundingBox is inflated by terrain adaptation (beard_thin adds 12 on each
     * side). The actual template/floor box is the union of the piece boxes; use that for the ring,
     * terrain classification, island and chunk placement.
     */
    private static BoundingBox actualBoundingBox(StructureStart start) {
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        int maxZ = Integer.MIN_VALUE;
        for (StructurePiece piece : start.getPieces()) {
            BoundingBox box = piece.getBoundingBox();
            minX = Math.min(minX, box.minX());
            minY = Math.min(minY, box.minY());
            minZ = Math.min(minZ, box.minZ());
            maxX = Math.max(maxX, box.maxX());
            maxY = Math.max(maxY, box.maxY());
            maxZ = Math.max(maxZ, box.maxZ());
        }
        return new BoundingBox(minX, minY, minZ, maxX, maxY, maxZ);
    }

    private static boolean place(ServerLevel level, Structure structure, StructureStart start,
                                  BoundingBox bbox, BlockPos center, boolean water, BlockPos anchor) {
        loadChunks(level, bbox);
        if (water) {
            buildWaterIsland(level, bbox, anchor);
        } else {
            buildLandFoundation(level, bbox);
        }
        ChunkPos startChunkPos = start.getChunkPos();
        for (ChunkPos chunkPos : ChunkPos.rangeClosed(
                new ChunkPos(bbox.minX() >> 4, bbox.minZ() >> 4),
                new ChunkPos(bbox.maxX() >> 4, bbox.maxZ() >> 4)).toList()) {
            start.placeInChunk(
                    level,
                    level.structureManager(),
                    level.getChunkSource().getGenerator(),
                    level.getRandom(),
                    new BoundingBox(
                            chunkPos.getMinBlockX(),
                            level.getMinBuildHeight(),
                            chunkPos.getMinBlockZ(),
                            chunkPos.getMaxBlockX(),
                            level.getMaxBuildHeight(),
                            chunkPos.getMaxBlockZ()),
                    chunkPos);
        }
        LevelChunk startChunk = level.getChunk(startChunkPos.x, startChunkPos.z);
        startChunk.setStartForStructure(structure, start);
        startChunk.addReferenceForStructure(structure, startChunkPos.toLong());
        startChunk.setUnsaved(true);
        DevilRpg.LOGGER.info("[StarterSettlement] start colocado chunk={} bbox=[{},{}] water={}",
                startChunkPos, bbox, water);
        return true;
    }

    /**
     * Last-resort local island: a bounded circular foundation under the 49x49 footprint plus a
     * short pier toward the invocation anchor. Existing structures were checked with a margin.
     */
    private static void buildWaterIsland(ServerLevel level, BoundingBox bbox, BlockPos anchor) {
        // The island surface meets the authored courtyard floor (local y=3), not the bottom of the
        // deeper foundation: otherwise the whole settlement would stand three blocks above the rim.
        int topY = bbox.minY() + SETTLEMENT_FLOOR_OFFSET;
        if (topY <= level.getMinBuildHeight() + 1) {
            return;
        }
        double centerX = (bbox.minX() + bbox.maxX()) / 2.0D;
        double centerZ = (bbox.minZ() + bbox.maxZ()) / 2.0D;
        double radius = Math.ceil(Math.hypot(
                (bbox.maxX() - bbox.minX() + 1) / 2.0D,
                (bbox.maxZ() - bbox.minZ() + 1) / 2.0D)) + WATER_ISLAND_EXTRA_RADIUS;
        int radiusInt = (int) Math.ceil(radius);
        int bottomY = Math.max(level.getMinBuildHeight() + 1, topY - WATER_ISLAND_DEPTH);
        int centerBlockX = (int) Math.floor(centerX);
        int centerBlockZ = (int) Math.floor(centerZ);
        for (int dx = -radiusInt; dx <= radiusInt; dx++) {
            for (int dz = -radiusInt; dz <= radiusInt; dz++) {
                if (dx * dx + dz * dz > radius * radius) {
                    continue;
                }
                int x = centerBlockX + dx;
                int z = centerBlockZ + dz;
                for (int y = bottomY; y <= topY; y++) {
                    BlockState fill;
                    if (y == topY) {
                        boolean rim = dx * dx + dz * dz >= (radius - 2.0D) * (radius - 2.0D);
                        fill = rim ? Blocks.SAND.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState();
                    } else if (y >= topY - 2) {
                        fill = Blocks.DIRT.defaultBlockState();
                    } else {
                        fill = Blocks.STONE.defaultBlockState();
                    }
                    level.setBlock(new BlockPos(x, y, z), fill, 3);
                }
                for (int y = topY + 1; y <= topY + 3; y++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (!level.getBlockState(pos).isAir()) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            }
        }
        buildWaterPier(level, topY, centerBlockX, centerBlockZ, radiusInt, anchor);
    }

    /**
     * Starter settlements are materialized after the candidate chunks exist, so the worldgen
     * beardifier has not flattened their terrain. The authored templates fill three blocks of
     * foundation and clear everything above the floor; this skirt continues that foundation down
     * under the octagonal footprint so uneven land cannot leave it visibly floating. The template
     * itself keeps the interior level and removes terrain/vegetation above the common floor.
     */
    private static void buildLandFoundation(ServerLevel level, BoundingBox bbox) {
        int floorY = bbox.minY() + SETTLEMENT_FLOOR_OFFSET;
        int bottomY = Math.max(level.getMinBuildHeight() + 1, floorY - LAND_FOUNDATION_DEPTH);
        int topFillY = floorY - SETTLEMENT_FLOOR_OFFSET - 1;
        BlockState stone = Blocks.STONE.defaultBlockState();
        for (int x = bbox.minX(); x <= bbox.maxX(); x++) {
            for (int z = bbox.minZ(); z <= bbox.maxZ(); z++) {
                if (!insideSettlementFootprint(bbox, x, z)) {
                    continue;
                }
                for (int y = bottomY; y <= topFillY; y++) {
                    level.setBlock(new BlockPos(x, y, z), stone, 3);
                }
            }
        }
    }

    private static boolean insideSettlementFootprint(BoundingBox bbox, int x, int z) {
        int localX = x - bbox.minX();
        int localZ = z - bbox.minZ();
        if (localX < WALL_OUTER_INSET || localX >= SETTLEMENT_SIDE - WALL_OUTER_INSET
                || localZ < WALL_OUTER_INSET || localZ >= SETTLEMENT_SIDE - WALL_OUTER_INSET) {
            return false;
        }
        int limit = WALL_OUTER_INSET + CORNER_CUT;
        return localX + localZ >= limit
                && (SETTLEMENT_SIDE - 1 - localX) + localZ >= limit
                && localX + (SETTLEMENT_SIDE - 1 - localZ) >= limit
                && (SETTLEMENT_SIDE - 1 - localX) + (SETTLEMENT_SIDE - 1 - localZ) >= limit;
    }

    private static void buildWaterPier(ServerLevel level, int topY, int centerX, int centerZ,
                                       int radius, BlockPos anchor) {
        int dx = anchor.getX() - centerX;
        int dz = anchor.getZ() - centerZ;
        boolean alongX = Math.abs(dx) >= Math.abs(dz);
        int sign = Integer.signum(alongX ? dx : dz);
        if (sign == 0) {
            sign = 1;
        }
        int start = Math.max(0, radius - 2);
        int end = radius + WATER_PIER_LENGTH;
        for (int distance = start; distance <= end; distance++) {
            for (int side = -1; side <= 1; side++) {
                int x = alongX ? centerX + sign * distance : centerX + side;
                int z = alongX ? centerZ + side : centerZ + sign * distance;
                for (int y = topY - 2; y <= topY; y++) {
                    BlockState fill = y == topY
                            ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.DIRT.defaultBlockState();
                    level.setBlock(new BlockPos(x, y, z), fill, 3);
                }
                for (int y = topY + 1; y <= topY + 2; y++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (!level.getBlockState(pos).isAir()) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            }
        }
    }

    public static double horizontalDistanceSqr(BlockPos origin, BlockPos target) {
        double dx = target.getX() - origin.getX();
        double dz = target.getZ() - origin.getZ();
        return dx * dx + dz * dz;
    }

    private record SiteCandidate(StructureStart start, BoundingBox bbox, BlockPos center, SiteKind kind) {
    }
}
