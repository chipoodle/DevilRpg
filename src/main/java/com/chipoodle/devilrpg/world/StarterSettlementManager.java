package com.chipoodle.devilrpg.world;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.world.StarterSettlementPlacementPolicy.Offset;
import com.chipoodle.devilrpg.world.StarterSettlementPlacementPolicy.SiteKind;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ChunkResult;
import net.minecraft.server.level.TicketType;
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
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;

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
    /** Chunks del candidato que aún esperamos sin bloquear el hilo del servidor. */
    private static final int CHUNK_WAIT_TIMEOUT_TICKS = 20 * 30;

    /** Ticket propio para pedir chunks sin usar el FORCED de vanilla (mismo patrón que HordeManager). */
    private static final TicketType<ChunkPos> STARTER_CHUNK_TICKET = TicketType.create(
            "devilrpg_starter_settlement",
            Comparator.comparingInt((ChunkPos pos) -> pos.x).thenComparingInt(pos -> pos.z),
            0
    );

    /** Server-level retry cooldown; only touched on the server thread. */
    private static final Map<ServerLevel, Long> NEXT_ATTEMPT = new WeakHashMap<>();

    /** Fases de la máquina de estados asíncrona de un asentamiento pendiente. */
    private enum Phase {
        /** Genera un candidato nuevo (no bloqueante) o retoma uno recordado. */
        SCAN,
        /** Espera (sin bloquear) a que el área del candidato esté cargada a FULL. */
        AWAIT_REGION,
        /** Materializa el candidato; sus chunks ya están cargados. */
        PLACE,
        /** Terminado con éxito; se retira de PENDING. */
        DONE,
        /** Agotó los candidatos; se reintentará tras el cooldown. */
        FAILED
    }

    /** Candidato en espera de chunks; solo se toca en el hilo del servidor. */
    private static final class PendingStarter {
        private final ServerLevel level;
        private final Structure structure;
        private final List<Offset> offsets;
        private final BlockPos anchor;
        private int index;
        private Phase phase = Phase.SCAN;
        private SiteCandidate candidate;
        private SiteCandidate fallbackLand;
        private SiteCandidate water;
        private boolean placingWater;
        private List<ChunkPos> region = List.of();
        private List<CompletableFuture<ChunkResult<ChunkAccess>>> futures = List.of();
        private final List<ChunkPos> ticketed = new ArrayList<>();
        private long waitStartedAt = -1L;

        private PendingStarter(ServerLevel level, Structure structure, List<Offset> offsets, BlockPos anchor) {
            this.level = level;
            this.structure = structure;
            this.offsets = offsets;
            this.anchor = anchor;
        }
    }

    private static final Map<ServerLevel, PendingStarter> PENDING = new WeakHashMap<>();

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
        PendingStarter pending = PENDING.get(overworld);
        if (pending != null) {
            advance(pending, gameTime);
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

        PendingStarter pending = PENDING.get(level);
        if (pending == null) {
            List<Offset> offsets = StarterSettlementPlacementPolicy.candidateOffsets(
                    level.getSeed(), StarterSettlementPlacementPolicy.CANDIDATE_ATTEMPTS);
            pending = new PendingStarter(level, structure, offsets, anchor);
            PENDING.put(level, pending);
        }
        advance(pending, level.getGameTime());
        return data.hasStarter() ? Optional.of(data.getCenter()) : Optional.empty();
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

    /**
     * Avanza la máquina de estados asíncrona de un asentamiento pendiente; solo en el hilo del
     * servidor. Los chunks se piden con tickets y futures disparados desde un pool de workers
     * (nunca con {@code getChunk} bloqueante en este hilo); la clasificación, el solape y la
     * materialización corren únicamente cuando el área del candidato ya está cargada a FULL.
     */
    private static void advance(PendingStarter pending, long gameTime) {
        ServerLevel level = pending.level;
        int guard = 0;
        while (guard++ < 64) {
            switch (pending.phase) {
                case SCAN -> {
                    releaseRegion(pending);
                    if (pending.index >= pending.offsets.size()) {
                        if (pending.fallbackLand != null) {
                            pending.candidate = pending.fallbackLand;
                            pending.placingWater = false;
                            beginRegion(pending);
                        } else if (pending.water != null) {
                            pending.candidate = pending.water;
                            pending.placingWater = true;
                            beginRegion(pending);
                        } else {
                            fail(pending);
                        }
                        continue;
                    }
                    Offset offset = pending.offsets.get(pending.index);
                    pending.index++;
                    SiteCandidate scanned = scanCandidate(pending, offset);
                    if (scanned != null) {
                        pending.candidate = scanned;
                        pending.placingWater = false;
                        beginRegion(pending);
                    }
                    continue;
                }
                case AWAIT_REGION -> {
                    if (!regionReady(pending, level)) {
                        if (pending.waitStartedAt < 0L) {
                            pending.waitStartedAt = gameTime;
                        } else if (gameTime - pending.waitStartedAt > CHUNK_WAIT_TIMEOUT_TICKS) {
                            DevilRpg.LOGGER.warn(
                                    "[StarterSettlement] timeout esperando chunks del candidato {} {}",
                                    pending.candidate.center(), pending.candidate.bbox());
                            pending.candidate = null;
                            pending.phase = Phase.SCAN;
                        }
                        continue;
                    }
                    SiteCandidate candidate = pending.candidate;
                    if (candidate.kind() != null) {
                        // Candidato recordado ya clasificado: solo falta materializarlo.
                        pending.phase = Phase.PLACE;
                        continue;
                    }
                    SiteKind kind = classify(level, candidate.bbox(), candidate.center());
                    if (kind == SiteKind.INVALID) {
                        pending.candidate = null;
                        pending.phase = Phase.SCAN;
                        continue;
                    }
                    int margin = kind == SiteKind.WATER ? WATER_ISLAND_MARGIN : 2;
                    if (overlapsExistingStructure(level, candidate.bbox().inflatedBy(margin))) {
                        pending.candidate = null;
                        pending.phase = Phase.SCAN;
                        continue;
                    }
                    if (kind == SiteKind.USABLE_LAND) {
                        pending.candidate = new SiteCandidate(
                                candidate.start(), candidate.bbox(), candidate.center(), SiteKind.USABLE_LAND);
                        pending.phase = Phase.PLACE;
                        continue;
                    }
                    if (kind == SiteKind.FALLBACK_LAND && pending.fallbackLand == null) {
                        pending.fallbackLand = new SiteCandidate(
                                candidate.start(), candidate.bbox(), candidate.center(), SiteKind.FALLBACK_LAND);
                    } else if (kind == SiteKind.WATER && pending.water == null) {
                        pending.water = new SiteCandidate(
                                candidate.start(), candidate.bbox(), candidate.center(), SiteKind.WATER);
                    }
                    pending.candidate = null;
                    pending.phase = Phase.SCAN;
                    continue;
                }
                case PLACE -> {
                    SiteCandidate candidate = pending.candidate;
                    boolean water = pending.placingWater;
                    if (place(level, pending.structure, candidate.start(), candidate.bbox(),
                            candidate.center(), water, pending.anchor)) {
                        StarterSettlementSavedData.get(level).setStarter(candidate.center(), water);
                        if (water) {
                            DevilRpg.LOGGER.info(
                                    "[StarterSettlement] inicial colocado con fallback de agua: centro={}",
                                    candidate.center().toShortString());
                        } else if (candidate.kind() == SiteKind.FALLBACK_LAND) {
                            DevilRpg.LOGGER.info(
                                    "[StarterSettlement] inicial colocado en tierra de reserva fuera del tag preferido: centro={}",
                                    candidate.center().toShortString());
                        } else {
                            DevilRpg.LOGGER.info(
                                    "[StarterSettlement] inicial colocado en tierra: centro={}",
                                    candidate.center().toShortString());
                        }
                        releaseRegion(pending);
                        pending.phase = Phase.DONE;
                        PENDING.remove(level);
                        return;
                    }
                    DevilRpg.LOGGER.warn(
                            "[StarterSettlement] fallo al materializar el candidato {} {}",
                            candidate.center(), candidate.bbox());
                    pending.candidate = null;
                    pending.phase = Phase.SCAN;
                    continue;
                }
                case DONE, FAILED -> {
                    return;
                }
            }
        }
    }

    /** Genera el start de un candidato y comprueba el anillo; no toca chunks (no bloquea). */
    private static SiteCandidate scanCandidate(PendingStarter pending, Offset offset) {
        ServerLevel level = pending.level;
        int targetX = pending.anchor.getX() + offset.x();
        int targetZ = pending.anchor.getZ() + offset.z();
        ChunkPos requestedChunk = new ChunkPos(targetX >> 4, targetZ >> 4);
        StructureStart start = generateStart(level, pending.structure, requestedChunk);
        if (start == null || !start.isValid()) {
            return null;
        }
        BoundingBox bbox = actualBoundingBox(start);
        BlockPos center = BlockPos.containing(
                (bbox.minX() + bbox.maxX()) / 2.0D,
                bbox.minY(),
                (bbox.minZ() + bbox.maxZ()) / 2.0D);
        double distance = Math.hypot(
                center.getX() - pending.anchor.getX(),
                center.getZ() - pending.anchor.getZ());
        if (distance < StarterSettlementPlacementPolicy.MIN_DISTANCE_BLOCKS
                || distance > StarterSettlementPlacementPolicy.MAX_DISTANCE_BLOCKS) {
            return null;
        }
        return new SiteCandidate(start, bbox, center, null);
    }

    /** Pide con tickets el área del candidato y dispara la carga FULL desde un pool de workers. */
    private static void beginRegion(PendingStarter pending) {
        ServerLevel level = pending.level;
        releaseRegion(pending);
        // +16 cubre el anillo de ±1 chunk que recorre la comprobación de solape existente.
        BoundingBox regionBox = pending.candidate.bbox().inflatedBy(WATER_ISLAND_MARGIN + 16);
        List<ChunkPos> region = new ArrayList<>();
        ChunkPos.rangeClosed(
                new ChunkPos(regionBox.minX() >> 4, regionBox.minZ() >> 4),
                new ChunkPos(regionBox.maxX() >> 4, regionBox.maxZ() >> 4)
        ).forEach(region::add);
        ChunkPos startChunk = pending.candidate.start().getChunkPos();
        if (!region.contains(startChunk)) {
            region.add(startChunk);
        }
        List<CompletableFuture<ChunkResult<ChunkAccess>>> futures = new ArrayList<>();
        for (ChunkPos chunkPos : region) {
            pending.ticketed.add(chunkPos);
            try {
                level.getChunkSource().addRegionTicket(STARTER_CHUNK_TICKET, chunkPos, 0, chunkPos);
            } catch (RuntimeException error) {
                DevilRpg.LOGGER.debug("[StarterSettlement] no se pudo pedir el ticket de {}", chunkPos, error);
            }
            // getChunkFuture desde un worker devuelve el future de inmediato (programa la carga);
            // en el hilo del servidor haría managedBlock. thenCompose aplana el future anidado.
            futures.add(CompletableFuture
                    .supplyAsync(() -> level.getChunkSource()
                            .getChunkFuture(chunkPos.x, chunkPos.z, ChunkStatus.FULL, true))
                    .thenCompose(inner -> inner));
        }
        pending.region = region;
        pending.futures = futures;
        pending.waitStartedAt = -1L;
        pending.phase = Phase.AWAIT_REGION;
    }

    /** true cuando todos los futures del área terminaron con un chunk FULL existoso. */
    private static boolean regionReady(PendingStarter pending, ServerLevel level) {
        List<CompletableFuture<ChunkResult<ChunkAccess>>> futures = pending.futures;
        for (CompletableFuture<ChunkResult<ChunkAccess>> future : futures) {
            if (!future.isDone() || future.isCompletedExceptionally()) {
                return false;
            }
            ChunkResult<ChunkAccess> result = future.getNow(null);
            if (result == null || !result.isSuccess()) {
                return false;
            }
        }
        return !futures.isEmpty();
    }

    /** Libera los tickets del área actual; idempotente. */
    private static void releaseRegion(PendingStarter pending) {
        ServerLevel level = pending.level;
        for (ChunkPos chunkPos : pending.ticketed) {
            try {
                level.getChunkSource().removeRegionTicket(STARTER_CHUNK_TICKET, chunkPos, 0, chunkPos);
            } catch (RuntimeException error) {
                // El ticket puede ya no existir durante el cierre del nivel.
            }
        }
        pending.ticketed.clear();
        pending.region = List.of();
        pending.futures = List.of();
        pending.waitStartedAt = -1L;
    }

    /** Agota los candidatos sin poder materializar; se reintentará tras el cooldown. */
    private static void fail(PendingStarter pending) {
        releaseRegion(pending);
        pending.phase = Phase.FAILED;
        PENDING.remove(pending.level);
        DevilRpg.LOGGER.error(
                "[StarterSettlement] no se pudo materializar el asentamiento inicial en el anillo de {} bloques; se reintentará",
                StarterSettlementPlacementPolicy.MAX_DISTANCE_BLOCKS);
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
        // Los chunks del área ya están cargados a FULL (lo garantiza regionReady antes de PLACE);
        // no se vuelve a pedir nada aquí para no bloquear el hilo del servidor.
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
