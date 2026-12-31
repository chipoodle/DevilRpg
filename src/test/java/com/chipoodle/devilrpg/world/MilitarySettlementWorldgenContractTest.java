package com.chipoodle.devilrpg.world;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.DataInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.GZIPInputStream;

/**
 * Data-pack contract for the first military-settlement worldgen prototype.
 * Reads the exact JSON/NBT files that Minecraft will load; it does not simulate chunk placement.
 */
public final class MilitarySettlementWorldgenContractTest {
    private static final Path DATA = Path.of("src/main/resources/data/devilrpg");
    private static final int TAG_COMPOUND = 10;
    private static final int SETTLEMENT_SIDE = 49;
    private static final int FLOOR_Y = 3;
    private static final int WALL_TOP_Y = 10;
    private static final int WALL_OUTER_INSET = 3;
    private static final int WALL_INNER_INSET = 7;
    private static final int CORNER_CUT = 12;
    private static final int CLEAR_TOP_Y = 23;
    private static int assertions;

    public static void main(String[] args) throws Exception {
        structureRegistryContract();
        structureSetPlacementContract();
        biomeTagContract();
        structureTagContract();
        templatePoolContract();
        checkTemplate("core_spruce", "minecraft:spruce_fence_gate", "minecraft:spruce_log");
        checkTemplate("core_dark_oak", "minecraft:dark_oak_fence_gate", "minecraft:dark_oak_log");
        System.out.println("MILITARY_SETTLEMENT_WORLDGEN_TEST: OK (" + assertions + " assertions)");
    }

    private static void structureRegistryContract() throws Exception {
        JsonObject structure = json(DATA.resolve("worldgen/structure/military_settlement.json"));
        check("minecraft:jigsaw".equals(structure.get("type").getAsString()),
                "settlement is a vanilla jigsaw structure");
        check("#devilrpg:has_structure/military_settlement".equals(structure.get("biomes").getAsString()),
                "structure uses its mod-owned biome tag");
        check("WORLD_SURFACE_WG".equals(structure.get("project_start_to_heightmap").getAsString()),
                "structure projects to world-surface worldgen heightmap");
        check("top_layer_modification".equals(structure.get("step").getAsString()),
                "structure is placed after vegetation in the top_layer_modification step");
        JsonObject startHeight = structure.getAsJsonObject("start_height");
        check(startHeight != null && startHeight.get("absolute").getAsInt() == -3,
                "start_height -3 aligns the authored y=3 courtyard floor with the surface heightmap");
        check("beard_thin".equals(structure.get("terrain_adaptation").getAsString()),
                "beard_thin keeps the surrounding terrain blended into the raised foundation");
        check("devilrpg:military_settlement/main".equals(structure.get("start_pool").getAsString()),
                "structure start pool stays inside the DevilRPG namespace");
        check(structure.get("size").getAsInt() == 1,
                "single-root prototype uses a bounded jigsaw expansion size");
        check(!structure.get("use_expansion_hack").getAsBoolean(),
                "prototype does not enable the legacy village expansion hack");
        check(structure.get("max_distance_from_center").getAsInt() == 64,
                "template extent is bounded around the placement center");
    }

    private static void structureSetPlacementContract() throws Exception {
        JsonObject set = json(DATA.resolve("worldgen/structure_set/military_settlements.json"));
        JsonObject placement = set.getAsJsonObject("placement");
        check("minecraft:random_spread".equals(placement.get("type").getAsString()),
                "settlements use deterministic random_spread placement");
        check("linear".equals(placement.get("spread_type").getAsString()),
                "random_spread uses linear region distribution");
        check(placement.get("spacing").getAsInt() == 80,
                "initial spacing proposal remains 80 chunks");
        check(placement.get("separation").getAsInt() == 40,
                "initial separation proposal remains 40 chunks");
        check(placement.get("salt").getAsInt() == 14272635,
                "structure placement salt remains stable");
        JsonObject exclusion = placement.getAsJsonObject("exclusion_zone");
        check("minecraft:villages".equals(exclusion.get("other_set").getAsString()),
                "vanilla villages remain an explicit exclusion set");
        check(exclusion.get("chunk_count").getAsInt() == 10,
                "settlement attempts respect the initial vanilla-village exclusion radius");
        JsonArray structures = set.getAsJsonArray("structures");
        check(structures.size() == 1
                        && "devilrpg:military_settlement".equals(
                        structures.get(0).getAsJsonObject().get("structure").getAsString()),
                "only the DevilRPG settlement is registered in this structure set");
    }

    private static void biomeTagContract() throws Exception {
        JsonObject tag = json(DATA.resolve("tags/worldgen/biome/has_structure/military_settlement.json"));
        check(!tag.get("replace").getAsBoolean(), "biome tag composes with other data packs");
        JsonArray values = tag.getAsJsonArray("values");
        Set<String> biomes = new HashSet<>();
        values.forEach(value -> biomes.add(value.getAsString()));
        Set<String> expected = Set.of(
                "minecraft:plains",
                "minecraft:sunflower_plains",
                "minecraft:snowy_plains",
                "minecraft:forest",
                "minecraft:flower_forest",
                "minecraft:birch_forest",
                "minecraft:old_growth_birch_forest",
                "minecraft:dark_forest",
                "minecraft:grove",
                "minecraft:taiga",
                "minecraft:snowy_taiga",
                "minecraft:old_growth_pine_taiga",
                "minecraft:old_growth_spruce_taiga",
                "minecraft:savanna",
                "minecraft:savanna_plateau",
                "minecraft:meadow",
                "minecraft:cherry_grove");
        for (String allowed : expected) {
            check(biomes.contains(allowed), "allowed settlement biome present: " + allowed);
        }
        for (String excluded : List.of(
                "minecraft:ocean",
                "minecraft:deep_ocean",
                "minecraft:frozen_ocean",
                "minecraft:river",
                "minecraft:swamp",
                "minecraft:mangrove_swamp",
                "minecraft:deep_frozen_ocean",
                "minecraft:beach",
                "minecraft:snowy_beach",
                "minecraft:desert",
                "minecraft:badlands",
                "minecraft:eroded_badlands",
                "minecraft:wooded_badlands",
                "minecraft:jungle",
                "minecraft:sparse_jungle",
                "minecraft:bamboo_jungle",
                "minecraft:windswept_hills",
                "minecraft:windswept_gravelly_hills",
                "minecraft:windswept_forest",
                "minecraft:windswept_savanna",
                "minecraft:frozen_peaks",
                "minecraft:jagged_peaks",
                "minecraft:stony_peaks",
                "minecraft:snowy_slopes",
                "minecraft:ice_spikes",
                "minecraft:mushroom_fields")) {
            check(!biomes.contains(excluded), "unsuitable biome is not explicitly allowed: " + excluded);
        }
        check(biomes.size() == expected.size(),
                "biome tag contains no accidental extra entries: " + biomes.size());
        check(biomes.equals(expected),
                "biome tag is exactly the reviewed set of " + expected.size() + " biomes");
    }

    private static void structureTagContract() throws Exception {
        JsonObject tag = json(DATA.resolve("tags/worldgen/structure/military_settlements.json"));
        check(!tag.get("replace").getAsBoolean(),
                "military structure tag composes with other data packs");
        JsonArray values = tag.getAsJsonArray("values");
        check(values.size() == 1
                        && "devilrpg:military_settlement".equals(values.get(0).getAsString()),
                "military structure tag contains only the DevilRPG settlement");
    }

    private static void templatePoolContract() throws Exception {
        JsonObject pool = json(DATA.resolve("worldgen/template_pool/military_settlement/main.json"));
        check("minecraft:empty".equals(pool.get("fallback").getAsString()),
                "pool fallback is the empty vanilla pool");
        JsonArray elements = pool.getAsJsonArray("elements");
        check(elements.size() == 2, "prototype has two authored layout/palette variants");
        Set<String> locations = new HashSet<>();
        for (int i = 0; i < elements.size(); i++) {
            JsonObject element = elements.get(i).getAsJsonObject().getAsJsonObject("element");
            check("minecraft:single_pool_element".equals(element.get("element_type").getAsString()),
                    "variant " + i + " is a single structure template");
            check("minecraft:empty".equals(element.get("processors").getAsString()),
                    "variant " + i + " does not mutate block palettes through an unreviewed processor");
            check("rigid".equals(element.get("projection").getAsString()),
                    "variant " + i + " preserves the authored palisade/building height");
            locations.add(element.get("location").getAsString());
        }
        check(locations.contains("devilrpg:military_settlement/core_spruce"),
                "spruce template is in the pool");
        check(locations.contains("devilrpg:military_settlement/core_dark_oak"),
                "dark-oak template is in the pool");
    }

    private static void checkTemplate(String name, String gateBlock, String logBlock) throws Exception {
        Path path = DATA.resolve("structure/military_settlement/" + name + ".nbt");
        Map<String, Object> root;
        try (DataInputStream input = new DataInputStream(new GZIPInputStream(Files.newInputStream(path)))) {
            int type = input.readUnsignedByte();
            check(type == TAG_COMPOUND, name + " has a compound NBT root");
            input.readUTF();
            root = castMap(readPayload(input, type));
        }

        check(number(root.get("DataVersion")) == 3955,
                name + " NBT uses Minecraft 1.21.1 data version 3955");
        List<?> size = list(root.get("size"));
        check(size.size() == 3 && number(size.get(0)) == 49
                        && number(size.get(1)) == 24 && number(size.get(2)) == 49,
                name + " template dimensions are 49x24x49");
        List<?> palette = list(root.get("palette"));
        List<?> blocks = list(root.get("blocks"));
        List<?> entities = list(root.get("entities"));
        Map<String, String> blocksAt = new LinkedHashMap<>();
        for (Object rawBlock : blocks) {
            Map<String, Object> block = castMap(rawBlock);
            List<?> blockPos = list(block.get("pos"));
            int stateIndex = number(block.get("state"));
            String blockName = castMap(palette.get(stateIndex)).get("Name").toString();
            blocksAt.put(number(blockPos.get(0)) + "," + number(blockPos.get(1)) + ","
                    + number(blockPos.get(2)), blockName);
        }
        for (Object rawEntity : entities) {
            Map<String, Object> descriptor = castMap(rawEntity);
            List<?> precise = list(descriptor.get("pos"));
            int x = (int) Math.floor(((Number) precise.get(0)).doubleValue());
            int y = (int) Math.floor(((Number) precise.get(1)).doubleValue());
            int z = (int) Math.floor(((Number) precise.get(2)).doubleValue());
            String feet = blocksAt.get(x + "," + y + "," + z);
            String head = blocksAt.get(x + "," + (y + 1) + "," + z);
            check("minecraft:air".equals(feet),
                    name + " guard " + precise + " explicitly clears the feet collision cell");
            check("minecraft:air".equals(head),
                    name + " guard " + precise + " explicitly clears the head collision cell");
        }
        check(palette.size() >= 15, name + " contains a meaningful block palette");
        check(blocks.size() > 40_000,
                name + " authors the enlarged wall, houses, roofs, staircases and explicit clearance");
        check(entities.size() == 3, name + " contains exactly three guard entities");

        Set<String> blockNames = new HashSet<>();
        for (Object entry : palette) blockNames.add(castMap(entry).get("Name").toString());
        check(blockNames.contains(logBlock), name + " uses its expected timber palette");
        check(blockNames.contains(gateBlock), name + " contains a two-block palisade gate");
        check(blockNames.contains("minecraft:cobblestone"), name + " has a stone palisade foundation");
        check(blockNames.contains("minecraft:campfire"), name + " has a central courtyard campfire");
        check(blockNames.contains("minecraft:lantern"), name + " has fixed lighting");
        check(blockNames.contains("minecraft:barrel"), name + " has supply storage decoration");

        Set<Integer> posts = new HashSet<>();
        int swordsmen = 0;
        int archers = 0;
        for (Object rawEntity : entities) {
            Map<String, Object> descriptor = castMap(rawEntity);
            Map<String, Object> entity = castMap(descriptor.get("nbt"));
            check("minecraft:villager".equals(entity.get("id")),
                    name + " guard is stored as a vanilla Villager entity");
            check(number(entity.get("PersistenceRequired")) == 1,
                    name + " guard is persistent");
            Map<String, Object> villagerData = castMap(entity.get("VillagerData"));
            check("minecraft:plains".equals(villagerData.get("type")),
                    name + " guard uses a stable vanilla villager type");
            check("minecraft:none".equals(villagerData.get("profession")),
                    name + " guard is not given an economic profession");
            Map<String, Object> persistentData = castMap(entity.get("NeoForgeData"));
            check(number(persistentData.get("DevilRpgGuardia")) == 1,
                    name + " guard marker is serialized at NeoForgeData");
            int role = number(persistentData.get("DevilRpgGuardiaTipo"));
            int post = number(persistentData.get("DevilRpgGuardiaPuesto"));
            check(role == 0 || role == 1, name + " guard role uses a legacy supported role");
            check(posts.add(post), name + " guard post ids are unique");
            if (role == 0) swordsmen++; else archers++;
            check(list(descriptor.get("blockPos")).size() == 3,
                    name + " entity has a structure-relative block position");
            check(list(descriptor.get("pos")).size() == 3,
                    name + " entity has a precise structure-relative position");
        }
        check(posts.equals(Set.of(0, 1, 2)), name + " guard posts are numbered 0, 1 and 2");
        check(swordsmen == 2 && archers == 1,
                name + " starts with two swordsmen and one archer");
        checkRetouchedLayout(name, logBlock, blocksAt, entities);
    }

    /**
     * Layout contract of the enlarged retouch: one common floor, explicit clearance up to y=23,
     * reachable house doors and interiors, a connected rampart ring with two usable staircases,
     * and guards standing on that floor/rampart with authored home coordinates.
     */
    private static void checkRetouchedLayout(String name, String logBlock, Map<String, String> blocksAt,
                                             List<?> entities) {
        String planks = logBlock.replace("_log", "_planks");
        int missingFloor = 0;
        int missingClearance = 0;
        for (int x = 0; x < SETTLEMENT_SIDE; x++) {
            for (int z = 0; z < SETTLEMENT_SIDE; z++) {
                if (!insideSettlement(x, z, WALL_OUTER_INSET)) {
                    continue;
                }
                if (!solidSupport(blockAt(blocksAt, x, FLOOR_Y, z))) {
                    missingFloor++;
                }
                for (int y = FLOOR_Y + 1; y <= CLEAR_TOP_Y; y++) {
                    if (!blocksAt.containsKey(x + "," + y + "," + z)) {
                        missingClearance++;
                    }
                }
            }
        }
        check(missingFloor == 0, name + " has a solid common floor at local y=3 on every enclosed column");
        check(missingClearance == 0,
                name + " authors every clearance cell y=4..23 so terrain and vegetation cannot intrude");

        Set<Long> floorReachable = flood(blocksAt, false);
        int floorWalkable = countWalkable(blocksAt, false);
        check(floorWalkable > 800 && floorReachable.size() == floorWalkable,
                name + " courtyard and gate floor are one connected walkable area (" + floorReachable.size()
                        + "/" + floorWalkable + ")");
        check(floorReachable.contains(key(24, 44)), name + " gate corridor is reachable from the interior");

        int[][] houses = {{18, 30, 8, 18}, {11, 20, 21, 35}, {28, 37, 21, 35},
                {11, 18, 36, 40}, {30, 37, 36, 40}};
        for (int[] house : houses) {
            int unreachable = 0;
            for (int x = house[0] + 1; x < house[1]; x++) {
                for (int z = house[2] + 1; z < house[3]; z++) {
                    if (walkableAt(blocksAt, x, z, false) && !floorReachable.contains(key(x, z))) {
                        unreachable++;
                    }
                }
            }
            check(unreachable == 0, name + " house " + house[0] + ".." + house[1] + " x "
                    + house[2] + ".." + house[3] + " interior is fully reachable through its doors");
        }

        // {doorX, doorZ, insideStandX, insideStandZ, outsideStandX, outsideStandZ}
        int[][] doors = {
                {24, 18, 24, 17, 24, 19}, {25, 18, 25, 17, 25, 19},
                {20, 28, 19, 28, 21, 28}, {20, 29, 19, 29, 21, 29},
                {28, 28, 29, 28, 27, 28}, {28, 29, 29, 29, 27, 29},
                {18, 38, 17, 38, 19, 38}, {30, 38, 31, 38, 29, 38}};
        for (int[] door : doors) {
            int dx = door[0];
            int dz = door[1];
            check(String.valueOf(blockAt(blocksAt, dx, FLOOR_Y + 1, dz)).endsWith("_door")
                            && String.valueOf(blockAt(blocksAt, dx, FLOOR_Y + 2, dz)).endsWith("_door"),
                    name + " house door at " + dx + "," + dz + " has both openable halves");
            check(solidSupport(blockAt(blocksAt, dx, FLOOR_Y, dz)),
                    name + " house door at " + dx + "," + dz + " stands on the common floor");
            check(floorReachable.contains(key(door[2], door[3]))
                            && floorReachable.contains(key(door[4], door[5])),
                    name + " standing cells inside and outside the door at " + dx + "," + dz + " are reachable");
        }

        for (int x0 : new int[]{7, 39}) {
            for (int i = 0; i < 7; i++) {
                int z = 35 - i;
                int baseY = FLOOR_Y + 1 + i;
                for (int x = x0; x <= x0 + 2; x++) {
                    check(String.valueOf(blockAt(blocksAt, x, baseY, z)).endsWith("_stairs"),
                            name + " staircase step exists at " + x + "," + baseY + "," + z);
                    check(openable(blockAt(blocksAt, x, baseY + 1, z))
                                    && openable(blockAt(blocksAt, x, baseY + 2, z)),
                            name + " staircase headroom is clear at " + x + "," + baseY + "," + z);
                    check(solidSupport(blockAt(blocksAt, x, baseY - 1, z)),
                            name + " staircase step is supported at " + x + "," + baseY + "," + z);
                }
            }
            check(floorReachable.contains(key(x0 + 1, 36)),
                    name + " courtyard floor in front of staircase " + x0 + " is reachable");
            for (int z : new int[]{27, 28}) {
                for (int x = x0; x <= x0 + 2; x++) {
                    check(planks.equals(blockAt(blocksAt, x, WALL_TOP_Y, z)),
                            name + " staircase landing has a plank floor at " + x + "," + z);
                }
            }
            for (int x = x0; x <= x0 + 2; x++) {
                String landingFeet = blockAt(blocksAt, x, WALL_TOP_Y + 1, 27);
                if (landingFeet != null && landingFeet.endsWith("_fence")) {
                    continue;
                }
                check(openable(landingFeet)
                                && openable(blockAt(blocksAt, x, WALL_TOP_Y + 2, 27)),
                        name + " staircase landing is walkable at " + x + ",27");
                check(openable(blockAt(blocksAt, x, WALL_TOP_Y + 1, 29))
                                && openable(blockAt(blocksAt, x, WALL_TOP_Y + 2, 29)),
                        name + " top of staircase is clear at " + x + ",29");
            }
            int rampartX = x0 == 7 ? x0 - 1 : x0 + 3;
            check(rampartWalkableAt(blocksAt, rampartX, 27)
                            && rampartWalkableAt(blocksAt, rampartX, 28),
                    name + " staircase " + x0 + " lands next to the reachable rampart at x=" + rampartX);
        }

        Set<Long> rampartReachable = flood(blocksAt, true);
        int rampartWalkable = countWalkable(blocksAt, true);
        check(rampartWalkable > 300 && rampartReachable.size() == rampartWalkable,
                name + " rampart walkway is one connected ring (" + rampartReachable.size()
                        + "/" + rampartWalkable + ")");
        check(rampartReachable.contains(key(24, 5)) && rampartReachable.contains(key(43, 24)),
                name + " both wall guard homes stand on the connected rampart");

        int missingSupport = 0;
        int embeddedLocalHomes = 0;
        for (Object rawEntity : entities) {
            Map<String, Object> descriptor = castMap(rawEntity);
            List<?> precise = list(descriptor.get("pos"));
            int x = (int) Math.floor(((Number) precise.get(0)).doubleValue());
            int y = (int) Math.floor(((Number) precise.get(1)).doubleValue());
            int z = (int) Math.floor(((Number) precise.get(2)).doubleValue());
            if (!solidSupport(blockAt(blocksAt, x, y - 1, z))) {
                missingSupport++;
            }
            Map<String, Object> persistentData =
                    castMap(castMap(descriptor.get("nbt")).get("NeoForgeData"));
            Object homeX = persistentData.get("DevilRpgGuardiaHogarX");
            Object homeY = persistentData.get("DevilRpgGuardiaHogarY");
            Object homeZ = persistentData.get("DevilRpgGuardiaHogarZ");
            if (homeX != null || homeY != null || homeZ != null) {
                embeddedLocalHomes++;
            }
        }
        check(missingSupport == 0, name + " every guard stands on a solid authored support");
        check(embeddedLocalHomes == 0,
                name + " does not embed template-local patrol homes; the runtime anchors them in world space");
    }

    private static boolean insideSettlement(int x, int z, int inset) {
        if (x < inset || x >= SETTLEMENT_SIDE - inset || z < inset || z >= SETTLEMENT_SIDE - inset) {
            return false;
        }
        int limit = inset + CORNER_CUT;
        return x + z >= limit
                && (SETTLEMENT_SIDE - 1 - x) + z >= limit
                && x + (SETTLEMENT_SIDE - 1 - z) >= limit
                && (SETTLEMENT_SIDE - 1 - x) + (SETTLEMENT_SIDE - 1 - z) >= limit;
    }

    private static boolean wallBand(int x, int z) {
        return insideSettlement(x, z, WALL_OUTER_INSET) && !insideSettlement(x, z, WALL_INNER_INSET);
    }

    private static boolean outerBoundary(int x, int z) {
        return insideSettlement(x, z, WALL_OUTER_INSET)
                && (!insideSettlement(x + 1, z, WALL_OUTER_INSET)
                || !insideSettlement(x - 1, z, WALL_OUTER_INSET)
                || !insideSettlement(x, z + 1, WALL_OUTER_INSET)
                || !insideSettlement(x, z - 1, WALL_OUTER_INSET));
    }

    private static String blockAt(Map<String, String> blocksAt, int x, int y, int z) {
        return blocksAt.get(x + "," + y + "," + z);
    }

    private static boolean openable(String name) {
        return name != null && (name.equals("minecraft:air") || name.contains("_door")
                || name.contains("_fence_gate") || name.equals("minecraft:short_grass")
                || name.equals("minecraft:tall_grass") || name.equals("minecraft:fern")
                || name.equals("minecraft:large_fern") || name.equals("minecraft:dead_bush")
                || name.equals("minecraft:snow"));
    }

    private static boolean solidSupport(String name) {
        return name != null && !name.equals("minecraft:air") && !name.contains("_door")
                && !name.contains("_fence_gate") && !name.contains("_stairs")
                && !name.contains("_slab") && !name.equals("minecraft:glass")
                && !name.equals("minecraft:lantern") && !name.endsWith("_fence")
                && !name.equals("minecraft:short_grass") && !name.equals("minecraft:tall_grass")
                && !name.equals("minecraft:fern") && !name.equals("minecraft:large_fern")
                && !name.equals("minecraft:dead_bush") && !name.contains("leaves")
                && !name.contains("flower");
    }

    private static boolean floorWalkableAt(Map<String, String> blocksAt, int x, int z) {
        return insideSettlement(x, z, WALL_OUTER_INSET)
                && solidSupport(blockAt(blocksAt, x, FLOOR_Y, z))
                && openable(blockAt(blocksAt, x, FLOOR_Y + 1, z))
                && openable(blockAt(blocksAt, x, FLOOR_Y + 2, z));
    }

    private static boolean rampartWalkableAt(Map<String, String> blocksAt, int x, int z) {
        return wallBand(x, z) && !outerBoundary(x, z)
                && solidSupport(blockAt(blocksAt, x, WALL_TOP_Y, z))
                && openable(blockAt(blocksAt, x, WALL_TOP_Y + 1, z))
                && openable(blockAt(blocksAt, x, WALL_TOP_Y + 2, z));
    }

    private static boolean walkableAt(Map<String, String> blocksAt, int x, int z, boolean rampart) {
        return rampart ? rampartWalkableAt(blocksAt, x, z) : floorWalkableAt(blocksAt, x, z);
    }

    private static int countWalkable(Map<String, String> blocksAt, boolean rampart) {
        int total = 0;
        for (int x = 0; x < SETTLEMENT_SIDE; x++) {
            for (int z = 0; z < SETTLEMENT_SIDE; z++) {
                if (walkableAt(blocksAt, x, z, rampart)) {
                    total++;
                }
            }
        }
        return total;
    }

    private static Set<Long> flood(Map<String, String> blocksAt, boolean rampart) {
        Set<Long> seen = new HashSet<>();
        if (!walkableAt(blocksAt, 24, 44, rampart)) {
            return seen;
        }
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        seen.add(key(24, 44));
        queue.add(new int[]{24, 44});
        int[][] directions = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!queue.isEmpty()) {
            int[] cell = queue.removeFirst();
            for (int[] direction : directions) {
                int nextX = cell[0] + direction[0];
                int nextZ = cell[1] + direction[1];
                if (walkableAt(blocksAt, nextX, nextZ, rampart)
                        && seen.add(key(nextX, nextZ))) {
                    queue.add(new int[]{nextX, nextZ});
                }
            }
        }
        return seen;
    }

    private static long key(int x, int z) {
        return (long) x * 1_000L + z;
    }

    private static JsonObject json(Path path) throws IOException {
        return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
    }

    private static Object readPayload(DataInputStream in, int type) throws IOException {
        return switch (type) {
            case 1 -> in.readByte();
            case 2 -> in.readShort();
            case 3 -> in.readInt();
            case 4 -> in.readLong();
            case 5 -> in.readFloat();
            case 6 -> in.readDouble();
            case 7 -> {
                int length = in.readInt();
                byte[] value = new byte[length];
                in.readFully(value);
                yield value;
            }
            case 8 -> in.readUTF();
            case 9 -> {
                int elementType = in.readUnsignedByte();
                int length = in.readInt();
                List<Object> values = new ArrayList<>(length);
                for (int i = 0; i < length; i++) values.add(readPayload(in, elementType));
                yield values;
            }
            case 10 -> {
                Map<String, Object> values = new LinkedHashMap<>();
                while (true) {
                    int childType = in.readUnsignedByte();
                    if (childType == 0) break;
                    String childName = in.readUTF();
                    values.put(childName, readPayload(in, childType));
                }
                yield values;
            }
            case 11 -> {
                int length = in.readInt();
                int[] values = new int[length];
                for (int i = 0; i < length; i++) values[i] = in.readInt();
                yield values;
            }
            case 12 -> {
                int length = in.readInt();
                long[] values = new long[length];
                for (int i = 0; i < length; i++) values[i] = in.readLong();
                yield values;
            }
            default -> throw new IOException("Unsupported NBT tag type " + type);
        };
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> castMap(Object value) {
        return (Map<String, Object>) value;
    }

    private static List<?> list(Object value) {
        return (List<?>) value;
    }

    private static int number(Object value) {
        return ((Number) value).intValue();
    }

    private static void check(boolean condition, String description) {
        assertions++;
        if (!condition) throw new AssertionError(description);
    }

    private MilitarySettlementWorldgenContractTest() {
    }
}
