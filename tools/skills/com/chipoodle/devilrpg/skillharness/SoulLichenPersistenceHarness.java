package com.chipoodle.devilrpg.skillharness;

import com.chipoodle.devilrpg.block.SoulLichenBlock;
import com.chipoodle.devilrpg.blockentity.SoulLichenBlockEntity;
import com.chipoodle.devilrpg.blockentity.SoulLichenOwnerPolicy;
import com.chipoodle.devilrpg.init.ModBlocks;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Real dedicated-server save/reload probe for Soul Lichen BlockEntity ownership and propagation. */
final class SoulLichenPersistenceHarness {
    private static final UUID OWNER_A = UUID.fromString("c8b42d73-6c54-44f2-9bd1-10d0b6c5d07a");
    private static final UUID OWNER_B = UUID.fromString("f3663fc0-7c3f-4e4a-bc23-e932d7c274b1");
    private static final List<String> checks = new ArrayList<>();
    private static final List<String> failures = new ArrayList<>();
    private static Path output;

    private SoulLichenPersistenceHarness() {
    }

    static void run(MinecraftServer server, Path defaultOutput) throws Exception {
        String phase = System.getProperty("skills.scenario", "");
        output = Path.of(System.getProperty("skills.out", defaultOutput.toString()));
        Files.createDirectories(output);
        checks.clear();
        failures.clear();

        if ("soul-lichen-prepare".equals(phase)) {
            prepare(server);
        } else if ("soul-lichen-reload".equals(phase)) {
            verifyReload(server);
        } else {
            fail("unknown_phase=" + phase);
        }

        String report = "SOUL_LICHEN_" + phase.toUpperCase().replace('-', '_') + " "
                + (failures.isEmpty() ? "PASS" : "FAIL")
                + " checks=" + checks.size() + "\n"
                + String.join("\n", checks.stream().map(s -> "CHECK " + s).toList()) + "\n"
                + String.join("\n", failures.stream().map(s -> "FAIL " + s).toList()) + "\n";
        Files.writeString(output.resolve(phase + ".txt"), report, StandardCharsets.UTF_8);
        System.out.println(report);
    }

    private static void prepare(MinecraftServer server) throws Exception {
        ServerLevel level = server.overworld();
        BlockPos anchor = level.getSharedSpawnPos().above(8);
        FakePlayer ownerA = FakePlayerFactory.get(level, new GameProfile(OWNER_A, "LichenOwnerA"));
        FakePlayer ownerB = FakePlayerFactory.get(level, new GameProfile(OWNER_B, "LichenOwnerB"));

        BlockPos a = anchor;
        BlockPos b = anchor.east(10);
        BlockPos legacy = anchor.east(20);
        // A starts with enough growth points to spread on the first post-reload tick.
        placeOwnedLichen(level, a, ownerA, 12, true);
        placeOwnedLichen(level, b, ownerB, 1, false);
        placeLegacyLichen(level, legacy);

        check(OWNER_A.equals(ownerAt(level, a, "placement A")), "placement captures owner A on its block entity");
        check(OWNER_B.equals(ownerAt(level, b, "placement B")), "placement captures owner B on its block entity");
        check(!ownerAt(level, a, "independent A").equals(ownerAt(level, b, "independent B")),
                "two placed blocks retain independent owners");
        check(ownerAt(level, legacy, "legacy placement") == null, "legacy fixture has no owner data");

        boolean saved = server.saveEverything(false, true, true);
        check(saved, "dedicated server saved the fixture world");
        writePositions(a, b, legacy);
    }

    private static void verifyReload(MinecraftServer server) throws Exception {
        ServerLevel level = server.overworld();
        List<String> lines = Files.readAllLines(output.resolve("positions.txt"), StandardCharsets.UTF_8);
        BlockPos a = BlockPos.of(Long.parseLong(lines.get(0)));
        BlockPos b = BlockPos.of(Long.parseLong(lines.get(1)));
        BlockPos legacy = BlockPos.of(Long.parseLong(lines.get(2)));
        SoulLichenBlock block = ModBlocks.SOUL_LICHEN_BLOCK.get();

        check(blockAt(level, a) && OWNER_A.equals(ownerAt(level, a, "reload A")),
                "separate JVM reload preserved owner A and the block");
        check(blockAt(level, b) && OWNER_B.equals(ownerAt(level, b, "reload B")),
                "separate JVM reload preserved owner B and the block");
        check(blockAt(level, legacy) && ownerAt(level, legacy, "legacy reload") == null,
                "old BlockEntity without OwnerUUID loads as ownerless");

        SoulLichenBlockEntity entityA = lichenAt(level, a);
        SoulLichenBlockEntity entityB = lichenAt(level, b);
        SoulLichenBlockEntity entityLegacy = lichenAt(level, legacy);
        check(entityA.resolveOwner(level) == null && entityB.resolveOwner(level) == null,
                "offline owner UUIDs resolve to no online player");

        Zombie zombie = new Zombie(EntityType.ZOMBIE, level);
        float healthBefore = zombie.getHealth();
        block.entityInside(level.getBlockState(a), level, a, zombie);
        check(zombie.getHealth() == healthBefore, "unresolved owner applies no lichen damage");

        BlockState sourceState = level.getBlockState(a);
        check(sourceState.getValue(SoulLichenBlock.SKILL_LEVEL) == 12,
                "growth level remains in the source blockstate after reload");
        entityA.tick(sourceState, level, a, level.getRandom());
        int reloadedLichenCount = countLichen(level, a, 4);
        check(reloadedLichenCount > 1,
                "growth still propagates after save and reload");
        check(countOwnedChildren(level, a, 4, OWNER_A) > 0,
                "new spread blocks inherit owner A");

        for (BlockPos pos : List.of(b, legacy)) {
            lichenAt(level, pos).tick(level.getBlockState(pos), level, pos, level.getRandom());
            check(blockAt(level, pos), "unresolved or absent owner does not destroy lichen at " + pos);
        }

        FakePlayer reconnectedA = FakePlayerFactory.get(level,
                new GameProfile(OWNER_A, "LichenOwnerA-Reconnected"));
        Player policyResolved = SoulLichenOwnerPolicy.resolve(OWNER_A,
                uuid -> OWNER_A.equals(uuid) ? reconnectedA : null);
        check(policyResolved == reconnectedA, "persisted owner resolves again after reconnect");
        check(entityLegacy != null, "legacy block entity remains available after load");
    }

    private static void placeOwnedLichen(ServerLevel level, BlockPos pos, FakePlayer owner,
                                         int skillLevel, boolean addNorthFace) {
        prepareCeiling(level, pos);
        if (addNorthFace) {
            level.setBlock(pos.relative(Direction.NORTH), Blocks.STONE.defaultBlockState(), 3);
        }
        SoulLichenBlock block = ModBlocks.SOUL_LICHEN_BLOCK.get();
        BlockState state = block.getStateForPlacement(level.getBlockState(pos), level, pos,
                Direction.UP, skillLevel, Direction.UP, 0);
        check(state != null, "supported fixture state exists at " + pos);
        if (state == null) {
            return;
        }
        if (addNorthFace) {
            state = block.getStateForPlacement(state, level, pos,
                    Direction.NORTH, skillLevel, Direction.NORTH, 0);
            check(state != null, "second supported face exists at " + pos);
            if (state == null) {
                return;
            }
        }
        level.setBlock(pos, state, 3);
        block.setPlacedBy(level, pos, state, owner, ItemStack.EMPTY);
        SoulLichenBlockEntity entity = lichenAt(level, pos);
        if (entity != null) {
            entity.setSpreadFace(Direction.UP);
        }
    }

    private static void placeLegacyLichen(ServerLevel level, BlockPos pos) {
        prepareCeiling(level, pos);
        SoulLichenBlock block = ModBlocks.SOUL_LICHEN_BLOCK.get();
        BlockState state = block.getStateForPlacement(level.getBlockState(pos), level, pos,
                Direction.UP, 1, Direction.UP, 0);
        check(state != null, "legacy fixture state exists at " + pos);
        if (state == null) {
            return;
        }
        level.setBlock(pos, state, 3);
        SoulLichenBlockEntity entity = lichenAt(level, pos);
        if (entity != null) {
            entity.setSpreadFace(Direction.UP);
        }
    }

    private static void prepareCeiling(ServerLevel level, BlockPos pos) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                level.setBlock(pos.offset(dx, 1, dz), Blocks.STONE.defaultBlockState(), 3);
            }
        }
    }

    private static int countLichen(ServerLevel level, BlockPos center, int radius) {
        int count = 0;
        AABB area = new AABB(center).inflate(radius, 2, radius);
        for (BlockPos pos : BlockPos.betweenClosedStream(area).map(BlockPos::immutable).toList()) {
            if (blockAt(level, pos)) {
                count++;
            }
        }
        return count;
    }

    private static int countOwnedChildren(ServerLevel level, BlockPos center, int radius, UUID owner) {
        int count = 0;
        AABB area = new AABB(center).inflate(radius, 2, radius);
        for (BlockPos pos : BlockPos.betweenClosedStream(area).map(BlockPos::immutable).toList()) {
            if (pos.equals(center)) {
                continue;
            }
            SoulLichenBlockEntity entity = lichenAt(level, pos);
            if (entity != null && owner.equals(entity.getOwnerUuid())) {
                count++;
            }
        }
        return count;
    }

    private static boolean blockAt(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).is(ModBlocks.SOUL_LICHEN_BLOCK.get());
    }

    private static SoulLichenBlockEntity lichenAt(ServerLevel level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof SoulLichenBlockEntity lichen ? lichen : null;
    }

    private static UUID ownerAt(ServerLevel level, BlockPos pos, String description) {
        SoulLichenBlockEntity entity = lichenAt(level, pos);
        check(entity != null, description + " has a SoulLichenBlockEntity");
        return entity == null ? null : entity.getOwnerUuid();
    }

    private static void writePositions(BlockPos a, BlockPos b, BlockPos legacy) throws Exception {
        Files.writeString(output.resolve("positions.txt"), a.asLong() + "\n" + b.asLong() + "\n"
                + legacy.asLong() + "\n", StandardCharsets.UTF_8);
    }

    private static void check(boolean condition, String description) {
        checks.add((condition ? "PASS " : "FAIL ") + description);
        if (!condition) {
            failures.add(description);
        }
    }

    private static void fail(String description) {
        failures.add(description);
    }
}
