package com.chipoodle.devilrpg.guard.companion;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.guard.GuardIdentity;
import com.chipoodle.devilrpg.guard.GuardService;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Opt-in dedicated-server runtime probe for the companion system (Fases 2b/3 of the guard
 * companion design). Enable with {@code -Ddevilrpg.companionRuntimeProbe=true}; the report is
 * written under {@code -Ddevilrpg.companionRuntimeProbe.root=<dir>}.
 *
 * <p>Architecture: a disposable dedicated server plus an integrated {@link FakePlayer} owner
 * registered through the normal join path and into the {@link PlayerList} UUID maps (required so
 * {@code CompanionTravelService}/{@code CompanionFollowService} can resolve the owner via
 * {@code getPlayerList().getPlayer(uuid)}). No client is needed: every phase-3 rule runs on the
 * server thread. Chunk residency around the arena, the leash corridor and the nether platform is
 * guaranteed with {@link TicketType#FORCED} region tickets (the /forceload mechanism), so no
 * chunk ticket forcing is ever requested from production code.
 *
 * <p>Scenarios, in order:
 * <ol>
 *   <li>RECRUIT: marked garrison villager -&gt; {@code confirmRecruitment} -&gt; COMPANION record,
 *       entity NBT mirror (owner/state), recruitment runtime installed.</li>
 *   <li>FOLLOW: guard walks from 4 blocks to the stop distance (policy rule 4) and holds an
 *       equilibrium band; leash (rule 3) freezes the guard when the owner jumps 70 blocks away;
 *       returning the owner resumes the walk.</li>
 *   <li>COMBAT-PRIORITY (design 6.3): with a zombie in awareness range the guard engages it
 *       instead of following the owner.</li>
 *   <li>TRAVEL (design 11.3): owner dimension change relocates the loaded guard via
 *       {@code changeDimension} (overworld -&gt; nether -&gt; overworld); the guard UUID exists in
 *       exactly one level, stands next to the owner, no pending flag, record intact.</li>
 *   <li>CLEAR-PENDING: a stale pending flag is cleared by the periodic reconciliation when the
 *       guard is already with the owner.</li>
 *   <li>DEATH: killing the companion marks the record LOST (no resurrection, design section 12).</li>
 *   <li>RE-RECRUIT: a new guard can be recruited after LOST (the slot frees).</li>
 *   <li>PENDING/GIVE-UP: with the guard entity absent, a dimension change marks the record
 *       pending; after {@link CompanionTravelPolicy#MAX_ATTEMPTS} failed attempts the episode is
 *       given up and the flag cleared; the record audit is preserved and the guard is never
 *       duplicated.</li>
 * </ol>
 *
 * <p>Verdicts: PASS when every gated scenario holds, FAIL on the first broken assertion (with the
 * stage and measured values), BLOCKED when the environment itself cannot host the probe (missing
 * nether, reflection failure). This probe never touches the user's worlds: it runs only against a
 * disposable GameDir created by the runner.
 */
@EventBusSubscriber(modid = DevilRpg.MODID)
public final class CompanionRuntimeProbe {
    private static final int SETUP_TICK = 20;
    private static final int WATCHDOG_TICKS = 7000;

    private static final int ARENA_FLOOR_Y = 96;
    private static final int ARENA_HALF = 16;
    private static final int NETHER_FLOOR_Y = 96;
    private static final int NETHER_HALF = 6;
    private static final double LEASH_JUMP = 70.0D;

    private enum Stage {
        SETUP, RECRUIT, FOLLOW_APPROACH, EQUILIBRIUM, LEASH, RETURN,
        COMBAT, TRAVEL_TO_NETHER, TRAVEL_BACK, CLEAR_PENDING,
        DEATH, RECRUIT2, PENDING_MARK, GIVE_UP, DONE
    }

    private static boolean done;
    private static boolean halted;
    private static Stage stage = Stage.SETUP;
    private static int stageTicks;
    private static int totalTicks;

    private static FakePlayer owner;
    private static UUID guardA;
    private static UUID guardB;
    private static Zombie zombie;
    private static BlockPos arenaCenter;
    private static BlockPos netherCenter;

    private static String failure;
    private static final List<String> evidence = new ArrayList<>();

    // Measured facts for the report.
    private static double followD0;
    private static int approachTicks;
    private static double leashStartX;
    private static double leashStartZ;
    private static double equilibriumDist;
    private static double leashDist;
    private static double leashDisplacement;
    private static double returnDist;
    private static int returnTicks;
    private static float zombieHp;
    private static double combatGuardZombieDist;
    private static boolean combatEngaged;
    private static String travelSummary = "";
    private static String returnTravelSummary = "";
    private static String clearPendingSummary = "";
    private static String deathSummary = "";
    private static String recruit2Summary = "";
    private static String pendingSummary = "";
    private static String giveUpSummary = "";

    private CompanionRuntimeProbe() {
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!Boolean.getBoolean("devilrpg.companionRuntimeProbe")) {
            return;
        }
        if (done) {
            // Probe ya terminó (PASS/FAIL/BLOCKED): detener el dedicated server para que la
            // prueba sea autónoma (arranca -> probe -> reporte -> para) en vez de quedarse corriendo.
            haltServer(event.getServer());
            return;
        }
        try {
            MinecraftServer server = event.getServer();
            totalTicks++;
            if (totalTicks > WATCHDOG_TICKS) {
                finish("FAIL", "watchdog: stage " + stage + " exceeded " + WATCHDOG_TICKS + " total ticks");
                return;
            }
            if (stage == Stage.SETUP) {
                if (server.getTickCount() < SETUP_TICK) {
                    return;
                }
                setup(server);
                return;
            }
            stageTicks++;
            switch (stage) {
                case RECRUIT -> recruit(server);
                case FOLLOW_APPROACH -> followApproach(server);
                case EQUILIBRIUM -> equilibrium(server);
                case LEASH -> leash(server);
                case RETURN -> returnFollow(server);
                case COMBAT -> combat(server);
                case TRAVEL_TO_NETHER -> travel(server, true);
                case TRAVEL_BACK -> travel(server, false);
                case CLEAR_PENDING -> clearPending(server);
                case DEATH -> death(server);
                case RECRUIT2 -> recruit2(server);
                case PENDING_MARK -> pendingMark(server);
                case GIVE_UP -> giveUp(server);
                default -> {
                }
            }
            if (failure != null) {
                finish("FAIL", failure);
            }
        } catch (RuntimeException error) {
            DevilRpg.LOGGER.error("[COMPANION_RUNTIME_PROBE] exception in stage " + stage, error);
            finish("FAIL", "stage " + stage + ": " + error.getClass().getSimpleName() + ": " + error.getMessage());
        }
    }

    // ---------------------------------------------------------------- setup

    private static void setup(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        ServerLevel nether = server.getLevel(Level.NETHER);
        if (nether == null) {
            finish("BLOCKED", "nether level unavailable (allow-nether=true required)");
            return;
        }
        try {
            BlockPos spawn = overworld.getSharedSpawnPos();
            arenaCenter = spawn.offset(48, 0, 48);
            netherCenter = new BlockPos(Math.floorDiv(arenaCenter.getX(), 8) + 16,
                    NETHER_FLOOR_Y, Math.floorDiv(arenaCenter.getZ(), 8) + 16);
            buildPlatform(overworld, arenaCenter, ARENA_HALF, ARENA_FLOOR_Y);
            buildPlatform(nether, netherCenter, NETHER_HALF, NETHER_FLOOR_Y);
            forceChunks(overworld, arenaCenter, 1);
            forceCorridor(overworld, arenaCenter, (int) LEASH_JUMP);
            forceChunks(nether, netherCenter, 1);

            UUID id = UUID.nameUUIDFromBytes("devilrpg-companion-runtime-probe".getBytes(StandardCharsets.UTF_8));
            owner = FakePlayerFactory.get(overworld, new GameProfile(id, "CompanionProbe"));
            owner.moveTo(arenaCenter.getX() + 0.5D, ARENA_FLOOR_Y + 1.0D, arenaCenter.getZ() + 0.5D, 0.0F, 0.0F);
            if (!overworld.players().contains(owner)) {
                overworld.addNewPlayer(owner);
            }
            registerInPlayerList(server);
            if (server.getPlayerList().getPlayer(owner.getUUID()) != owner) {
                finish("BLOCKED", "fake owner not resolvable through PlayerList.getPlayer");
                return;
            }
            overworld.getChunkSource().move(owner);
            evidence.add("owner=" + owner.getStringUUID() + " arena=" + arenaCenter.toShortString()
                    + " netherPlatform=" + netherCenter.toShortString());
            DevilRpg.LOGGER.info("[COMPANION_RUNTIME_PROBE] setup done; owner at {}", arenaCenter);
            advance(Stage.RECRUIT);
        } catch (ReflectiveOperationException error) {
            finish("BLOCKED", "PlayerList reflection failed: " + error);
        } catch (RuntimeException error) {
            finish("BLOCKED", "setup: " + error.getClass().getSimpleName() + ": " + error.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private static void registerInPlayerList(MinecraftServer server) throws ReflectiveOperationException {
        PlayerList playerList = server.getPlayerList();
        Field playersField = PlayerList.class.getDeclaredField("players");
        playersField.setAccessible(true);
        Field byUuidField = PlayerList.class.getDeclaredField("playersByUUID");
        byUuidField.setAccessible(true);
        List<ServerPlayer> players = (List<ServerPlayer>) playersField.get(playerList);
        Map<UUID, ServerPlayer> byUuid = (Map<UUID, ServerPlayer>) byUuidField.get(playerList);
        players.add(owner);
        byUuid.put(owner.getUUID(), owner);
    }

    private static void buildPlatform(ServerLevel level, BlockPos center, int half, int floorY) {
        for (int dx = -half; dx <= half; dx++) {
            for (int dz = -half; dz <= half; dz++) {
                for (int dy = floorY + 1; dy <= floorY + 8; dy++) {
                    level.setBlockAndUpdate(center.offset(dx, dy - floorY, dz), Blocks.AIR.defaultBlockState());
                }
                level.setBlockAndUpdate(center.offset(dx, 0, dz), Blocks.STONE.defaultBlockState());
            }
        }
    }

    private static void forceChunks(ServerLevel level, BlockPos center, int radiusChunks) {
        ChunkPos cc = new ChunkPos(center);
        for (int dx = -radiusChunks; dx <= radiusChunks; dx++) {
            for (int dz = -radiusChunks; dz <= radiusChunks; dz++) {
                ChunkPos pos = new ChunkPos(cc.x + dx, cc.z + dz);
                level.getChunkSource().addRegionTicket(TicketType.FORCED, pos, ChunkMap.FORCED_TICKET_LEVEL, pos);
                level.getChunk(pos.x, pos.z);
            }
        }
    }

    private static void forceCorridor(ServerLevel level, BlockPos from, int distanceX) {
        ChunkPos fc = new ChunkPos(from);
        int targetChunks = (int) Math.ceil(distanceX / 16.0D) + 1;
        for (int dx = -1; dx <= targetChunks; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                ChunkPos pos = new ChunkPos(fc.x + dx, fc.z + dz);
                level.getChunkSource().addRegionTicket(TicketType.FORCED, pos, ChunkMap.FORCED_TICKET_LEVEL, pos);
                level.getChunk(pos.x, pos.z);
            }
        }
    }

    // ---------------------------------------------------------------- recruit

    private static void recruit(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        if (stageTicks == 1) {
            Villager guard = spawnMarkedGuard(overworld, owner.blockPosition().offset(4, 0, 0),
                    GuardIdentity.ESPADACHIN);
            guardA = guard.getUUID();
            GuardService.recruit(guard, GuardIdentity.ESPADACHIN);
            evidence.add("recruit: spawned guard at tick " + stageTicks + " uuid=" + guardA);
            return;
        }
        if (stageTicks < 3) {
            return;
        }
        // Wait until tick 3 to confirm recruitment, giving the entity time to be tracked
        if (stageTicks == 3) {
            CompanionRecruitmentService.confirmRecruitment(owner, guardA, CompanionSpecialization.GUERRERO);
            return;
        }
        CompanionRegistry registry = CompanionRegistry.get(server);
        if (registry == null) {
            failure = "recruit: registry unavailable";
            return;
        }
        Optional<CompanionRecord> record = registry.recordFor(owner.getUUID());
        if (record.isEmpty() || record.get().state() != CompanionState.COMPANION
                || !record.get().guard().equals(guardA)) {
            failure = "recruit: no COMPANION record for owner (present=" + record.isPresent()
                    + ", state=" + (record.isPresent() ? record.get().state() : -1) + ")";
            return;
        }
        if (record.get().specialization() != CompanionSpecialization.GUERRERO) {
            failure = "recruit: specialization " + record.get().specialization() + " != GUERRERO";
            return;
        }
        Entity entity = findGuard(server, guardA);
        if (entity == null) {
            failure = "recruit: guard entity not loaded after confirm";
            return;
        }
        Optional<UUID> nbtOwner = CompanionNbt.ownerOf(((Villager) entity).getPersistentData());
        if (nbtOwner.isEmpty() || !nbtOwner.get().equals(owner.getUUID())) {
            failure = "recruit: entity NBT owner mirror missing/wrong: " + nbtOwner;
            return;
        }
        int nbtState = CompanionNbt.stateOf(((Villager) entity).getPersistentData());
        if (nbtState != CompanionState.COMPANION) {
            failure = "recruit: entity NBT state " + nbtState + " != COMPANION";
            return;
        }
        evidence.add("recruit=record=COMPANION spec=GUERRERO nbtOwner=ok nbtState=COMPANION");
        DevilRpg.LOGGER.info("[COMPANION_RUNTIME_PROBE] recruit OK guard={}", guardA);
        // Recruitment requires the guard within 8 blocks, but the follow stop distance is 3:
        // move the guard out to ~12 blocks so the approach walk is actually exercised.
        double startX = owner.getX() + 12.0D;
        entity.teleportTo(startX, entity.getY(), owner.getZ());
        followD0 = owner.distanceTo(entity);
        evidence.add("follow=d0=" + fmt(followD0));
        advance(Stage.FOLLOW_APPROACH);
    }

    private static Villager spawnMarkedGuard(ServerLevel level, BlockPos pos, int role) {
        Villager guard = new Villager(EntityType.VILLAGER, level);
        GuardIdentity.marcar(guard, role);
        guard.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 0.0F, 0.0F);
        level.addFreshEntity(guard);
        return guard;
    }

    // ---------------------------------------------------------------- follow

    private static void followApproach(MinecraftServer server) {
        Entity guard = findGuard(server, guardA);
        if (guard == null) {
            failure = "follow: guard A not loaded";
            return;
        }
        double dist = owner.distanceTo(guard);
        if (dist * dist <= CompanionFollowPolicy.FOLLOW_STOP_SQR) {
            approachTicks = stageTicks;
            evidence.add("follow=approachTicks=" + approachTicks + " distEnd=" + fmt(dist));
            advance(Stage.EQUILIBRIUM);
            return;
        }
        if (stageTicks >= 240) {
            failure = "follow: guard did not approach owner within 240 ticks (dist=" + fmt(dist) + ")";
        }
    }

    private static void equilibrium(MinecraftServer server) {
        if (stageTicks < 40) {
            return;
        }
        Entity guard = findGuard(server, guardA);
        if (guard == null) {
            failure = "equilibrium: guard A not loaded";
            return;
        }
        double dist = owner.distanceTo(guard);
        equilibriumDist = dist;
        if (dist < 1.0D || dist > 5.0D) {
            failure = "equilibrium: guard not holding the stop band (dist=" + fmt(dist) + ")";
            return;
        }
        evidence.add("follow=equilibriumDist=" + fmt(dist));
        DevilRpg.LOGGER.info("[COMPANION_RUNTIME_PROBE] follow equilibrium OK dist={}", fmt(dist));
        advance(Stage.LEASH);
    }

    private static void leash(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        Entity guard = findGuard(server, guardA);
        if (guard == null) {
            failure = "leash: guard A not loaded";
            return;
        }
        if (stageTicks == 1) {
            leashStartX = guard.getX();
            leashStartZ = guard.getZ();
            double tx = owner.getX() + LEASH_JUMP;
            owner.teleportTo(tx, owner.getY(), owner.getZ());
            overworld.getChunkSource().move(owner);
            evidence.add("leash=ownerJumpedTo=" + fmt(tx));
            return;
        }
        if (stageTicks == 61) {
            leashDist = owner.distanceTo(guard);
            leashDisplacement = Math.hypot(guard.getX() - leashStartX, guard.getZ() - leashStartZ);
            if (leashDist <= 60.0D) {
                failure = "leash: guard followed the owner past the 64-block leash (dist=" + fmt(leashDist) + ")";
                return;
            }
            if (leashDisplacement > 2.5D) {
                failure = "leash: guard drifted " + fmt(leashDisplacement) + " blocks while leashed";
                return;
            }
            evidence.add("leash=distAfter=" + fmt(leashDist) + " displacement=" + fmt(leashDisplacement));
            DevilRpg.LOGGER.info("[COMPANION_RUNTIME_PROBE] leash OK dist={}", fmt(leashDist));
            advance(Stage.RETURN);
        }
    }

    private static void returnFollow(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        Entity guard = findGuard(server, guardA);
        if (guard == null) {
            failure = "return: guard A not loaded";
            return;
        }
        if (stageTicks == 1) {
            owner.teleportTo(arenaCenter.getX() + 0.5D, ARENA_FLOOR_Y + 1.0D, arenaCenter.getZ() + 0.5D);
            overworld.getChunkSource().move(owner);
            return;
        }
        double dist = owner.distanceTo(guard);
        if (dist * dist <= CompanionFollowPolicy.FOLLOW_STOP_SQR) {
            returnDist = dist;
            returnTicks = stageTicks;
            evidence.add("return=distEnd=" + fmt(dist) + " ticks=" + returnTicks);
            DevilRpg.LOGGER.info("[COMPANION_RUNTIME_PROBE] return-follow OK in {} ticks", returnTicks);
            advance(Stage.COMBAT);
            return;
        }
        if (stageTicks >= 300) {
            failure = "return: guard did not resume following within 300 ticks (dist=" + fmt(dist) + ")";
        }
    }

    // ---------------------------------------------------------------- combat priority

    private static void combat(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        Entity guard = findGuard(server, guardA);
        if (guard == null) {
            failure = "combat: guard A not loaded";
            return;
        }
        if (stageTicks == 1) {
            zombie = new Zombie(EntityType.ZOMBIE, overworld);
            BlockPos zombiePos = owner.blockPosition().offset(-10, 0, 0);
            zombie.moveTo(zombiePos.getX() + 0.5D, zombiePos.getY(), zombiePos.getZ() + 0.5D, 0.0F, 0.0F);
            overworld.addFreshEntity(zombie);
            return;
        }
        if (zombie == null || zombie.isRemoved()) {
            failure = "combat: zombie disappeared";
            return;
        }
        combatGuardZombieDist = guard.distanceTo(zombie);
        zombieHp = zombie.getHealth();
        if (zombieHp < 20.0F || combatGuardZombieDist <= 3.5D) {
            combatEngaged = true;
        }
        if (combatEngaged && stageTicks >= 120) {
            evidence.add("combat=engaged=true zombieHp=" + zombieHp
                    + " guardZombieDist=" + fmt(combatGuardZombieDist) + " ticks=" + stageTicks);
            DevilRpg.LOGGER.info("[COMPANION_RUNTIME_PROBE] combat-priority OK early (hp={}, dist={})",
                    zombieHp, fmt(combatGuardZombieDist));
            zombie.discard();
            zombie = null;
            advance(Stage.TRAVEL_TO_NETHER);
            return;
        }
        if (stageTicks >= 400) {
            if (!combatEngaged) {
                failure = "combat: guard engaged neither the zombie (hp=" + zombieHp
                        + ") nor closed to 3.5 blocks (dist=" + fmt(combatGuardZombieDist) + ")";
            }
            evidence.add("combat=engaged=" + combatEngaged + " zombieHp=" + zombieHp
                    + " guardZombieDist=" + fmt(combatGuardZombieDist));
            DevilRpg.LOGGER.info("[COMPANION_RUNTIME_PROBE] combat-priority {} (hp={}, dist={})",
                    combatEngaged ? "OK" : "NOT-ENGAGED", zombieHp, fmt(combatGuardZombieDist));
            zombie.discard();
            zombie = null;
            advance(Stage.TRAVEL_TO_NETHER);
        }
    }

    // ---------------------------------------------------------------- travel

    private static void travel(MinecraftServer server, boolean toNether) {
        ServerLevel overworld = server.overworld();
        ServerLevel nether = server.getLevel(Level.NETHER);
        if (stageTicks == 1) {
            if (toNether) {
                Vec3 pos = new Vec3(netherCenter.getX() + 0.5D, NETHER_FLOOR_Y + 1.0D, netherCenter.getZ() + 0.5D);
                owner.changeDimension(new DimensionTransition(nether, pos, Vec3.ZERO, 0.0F, 0.0F,
                        DimensionTransition.DO_NOTHING));
            } else {
                Vec3 pos = new Vec3(arenaCenter.getX() + 0.5D, ARENA_FLOOR_Y + 1.0D, arenaCenter.getZ() + 0.5D);
                owner.changeDimension(new DimensionTransition(overworld, pos, Vec3.ZERO, 0.0F, 0.0F,
                        DimensionTransition.DO_NOTHING));
            }
            return;
        }
        if (stageTicks < 3) {
            return;
        }
        Entity moved = findGuard(server, guardA);
        if (moved == null) {
            failure = "travel: guard A not loaded after dimension change";
            return;
        }
        ResourceKey<Level> expected = toNether ? Level.NETHER : Level.OVERWORLD;
        if (!moved.level().dimension().equals(expected)) {
            failure = "travel: guard in " + moved.level().dimension().location()
                    + " expected " + expected.location();
            return;
        }
        double dist = owner.distanceTo(moved);
        int copies = countGuardCopies(server, guardA);
        CompanionRegistry registry = CompanionRegistry.get(server);
        Optional<CompanionRecord> record = registry == null ? Optional.empty()
                : registry.findByGuard(guardA);
        String pending = record.map(CompanionRecord::pendingTravelDimension).orElse("<no-record>");
        int state = record.map(CompanionRecord::state).orElse(-1);
        if (dist > 8.0D) {
            failure = "travel: guard not placed next to owner (dist=" + fmt(dist) + ")";
            return;
        }
        if (copies != 1) {
            failure = "travel: guard UUID found in " + copies + " levels (duplication)";
            return;
        }
        if (pending != null && !"null".equals(pending)) {
            failure = "travel: pending flag not cleared after TRAVEL_NOW: " + pending;
            return;
        }
        if (state != CompanionState.COMPANION) {
            failure = "travel: record state " + state + " != COMPANION";
            return;
        }
        String summary = "dim=" + moved.level().dimension().location() + " dist=" + fmt(dist)
                + " copies=1 pending=null state=COMPANION";
        if (toNether) {
            travelSummary = summary;
            evidence.add("travelToNether=" + summary);
            DevilRpg.LOGGER.info("[COMPANION_RUNTIME_PROBE] travel to nether OK {}", summary);
            advance(Stage.TRAVEL_BACK);
        } else {
            returnTravelSummary = summary;
            evidence.add("travelBack=" + summary);
            DevilRpg.LOGGER.info("[COMPANION_RUNTIME_PROBE] travel back OK {}", summary);
            advance(Stage.CLEAR_PENDING);
        }
    }

    private static void clearPending(MinecraftServer server) {
        CompanionRegistry registry = CompanionRegistry.get(server);
        if (registry == null) {
            failure = "clearPending: registry unavailable";
            return;
        }
        if (stageTicks == 1) {
            registry.setPendingTravel(guardA, "minecraft:the_end");
            return;
        }
        Optional<CompanionRecord> record = registry.findByGuard(guardA);
        String pending = record.map(CompanionRecord::pendingTravelDimension).orElse("<no-record>");
        if (pending == null) {
            clearPendingSummary = "stalePendingCleared=true ticks=" + stageTicks;
            evidence.add("clearPending=" + clearPendingSummary);
            DevilRpg.LOGGER.info("[COMPANION_RUNTIME_PROBE] clear-pending OK in {} ticks", stageTicks);
            advance(Stage.DEATH);
            return;
        }
        if (stageTicks >= 160) {
            failure = "clearPending: stale pending flag survived 160 ticks: " + pending;
        }
    }

    // ---------------------------------------------------------------- death and re-recruit

    private static void death(MinecraftServer server) {
        Entity guard = findGuard(server, guardA);
        if (guard == null) {
            failure = "death: guard A not loaded before kill";
            return;
        }
        if (stageTicks == 1) {
            guard.hurt(guard.damageSources().genericKill(), 1000.0F);
            return;
        }
        if (stageTicks < 5) {
            return;
        }
        CompanionRegistry registry = CompanionRegistry.get(server);
        if (registry == null) {
            failure = "death: registry unavailable";
            return;
        }
        Optional<CompanionRecord> record = registry.findByGuard(guardA);
        int state = record.map(CompanionRecord::state).orElse(-1);
        Optional<CompanionRecord> playerRecord = registry.recordFor(owner.getUUID());
        int playerState = playerRecord.map(CompanionRecord::state).orElse(-1);
        if (state != CompanionState.LOST || playerState != CompanionState.LOST) {
            failure = "death: record not LOST (guard=" + state + " player=" + playerState + ")";
            return;
        }
        if (findGuard(server, guardA) != null) {
            failure = "death: guard entity still loaded after death";
            return;
        }
        deathSummary = "state=LOST guardRecord=LOST playerRecord=LOST";
        evidence.add("death=" + deathSummary);
        DevilRpg.LOGGER.info("[COMPANION_RUNTIME_PROBE] death -> LOST OK");
        advance(Stage.RECRUIT2);
    }

    private static void recruit2(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        if (stageTicks == 1) {
            Villager guard = spawnMarkedGuard(overworld, owner.blockPosition().offset(4, 0, 0),
                    GuardIdentity.ARQUERO);
            guardB = guard.getUUID();
            GuardService.recruit(guard, GuardIdentity.ARQUERO);
            CompanionRecruitmentService.confirmRecruitment(owner, guardB, CompanionSpecialization.ARQUERO);
            return;
        }
        if (stageTicks < 3) {
            return;
        }
        CompanionRegistry registry = CompanionRegistry.get(server);
        if (registry == null) {
            failure = "recruit2: registry unavailable";
            return;
        }
        Optional<CompanionRecord> record = registry.recordFor(owner.getUUID());
        if (record.isEmpty() || record.get().state() != CompanionState.COMPANION
                || !record.get().guard().equals(guardB)
                || record.get().specialization() != CompanionSpecialization.ARQUERO) {
            failure = "recruit2: slot not freed after LOST (state="
                    + (record.isPresent() ? record.get().state() : -1) + ")";
            return;
        }
        recruit2Summary = "slotFreed=true spec=ARQUERO state=COMPANION";
        evidence.add("recruit2=" + recruit2Summary);
        DevilRpg.LOGGER.info("[COMPANION_RUNTIME_PROBE] re-recruit after LOST OK");
        advance(Stage.PENDING_MARK);
    }

    // ---------------------------------------------------------------- pending and give-up

    private static void pendingMark(MinecraftServer server) {
        ServerLevel nether = server.getLevel(Level.NETHER);
        if (stageTicks == 1) {
            // Remove the guard entity but keep the COMPANION record: the guard is now in an
            // unloaded chunk from the server's perspective.
            discardGuardB(server);
            Vec3 pos = new Vec3(netherCenter.getX() + 0.5D, NETHER_FLOOR_Y + 1.0D, netherCenter.getZ() + 0.5D);
            owner.changeDimension(new DimensionTransition(nether, pos, Vec3.ZERO, 0.0F, 0.0F,
                    DimensionTransition.DO_NOTHING));
            return;
        }
        CompanionRegistry registry = CompanionRegistry.get(server);
        Optional<CompanionRecord> record = registry == null ? Optional.empty()
                : registry.findByGuard(guardB);
        String pending = record.map(CompanionRecord::pendingTravelDimension).orElse("<no-record>");
        if ("minecraft:the_nether".equals(pending)) {
            pendingSummary = "pending=minecraft:the_nether";
            evidence.add("pendingMark=" + pendingSummary);
            DevilRpg.LOGGER.info("[COMPANION_RUNTIME_PROBE] pending mark OK");
            advance(Stage.GIVE_UP);
            return;
        }
        if (stageTicks >= 10) {
            failure = "pendingMark: pending flag not set after dimension change with absent guard: " + pending;
        }
    }

    private static void discardGuardB(MinecraftServer server) {
        Entity guardBEntity = findGuard(server, guardB);
        if (guardBEntity != null) {
            guardBEntity.discard();
        }
    }

    private static void giveUp(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        ServerLevel nether = server.getLevel(Level.NETHER);
        if (stageTicks <= 11) {
            if ((stageTicks % 2) == 1) {
                Vec3 pos = new Vec3(netherCenter.getX() + 0.5D, NETHER_FLOOR_Y + 1.0D,
                        netherCenter.getZ() + 0.5D);
                owner.changeDimension(new DimensionTransition(nether, pos, Vec3.ZERO, 0.0F, 0.0F,
                        DimensionTransition.DO_NOTHING));
            } else {
                Vec3 pos = new Vec3(arenaCenter.getX() + 0.5D, ARENA_FLOOR_Y + 1.0D,
                        arenaCenter.getZ() + 0.5D);
                owner.changeDimension(new DimensionTransition(overworld, pos, Vec3.ZERO, 0.0F, 0.0F,
                        DimensionTransition.DO_NOTHING));
            }
            return;
        }
        CompanionRegistry registry = CompanionRegistry.get(server);
        if (registry == null) {
            failure = "giveUp: registry unavailable";
            return;
        }
        Optional<CompanionRecord> record = registry.findByGuard(guardB);
        String pending = record.map(CompanionRecord::pendingTravelDimension).orElse("<no-record>");
        int state = record.map(CompanionRecord::state).orElse(-1);
        int copies = countGuardCopies(server, guardB);
        if (pending != null) {
            failure = "giveUp: pending flag survived MAX_ATTEMPTS: " + pending;
            return;
        }
        if (state != CompanionState.COMPANION) {
            failure = "giveUp: audit record lost (state=" + state + ")";
            return;
        }
        if (copies != 0) {
            failure = "giveUp: absent guard duplicated (copies=" + copies + ")";
            return;
        }
        giveUpSummary = "pending=null state=COMPANION copies=0 events=" + (stageTicks - 1);
        evidence.add("giveUp=" + giveUpSummary);
        DevilRpg.LOGGER.info("[COMPANION_RUNTIME_PROBE] give-up OK {}", giveUpSummary);
        finish("PASS", "");
    }

    // ---------------------------------------------------------------- helpers

    private static void advance(Stage next) {
        stage = next;
        stageTicks = 0;
    }

    @Nullable
    private static Entity findGuard(MinecraftServer server, UUID uuid) {
        if (uuid == null) {
            return null;
        }
        for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(uuid);
            if (entity != null && !entity.isRemoved() && entity instanceof Villager villager
                    && GuardIdentity.esGuardia(villager)) {
                return entity;
            }
        }
        return null;
    }

    private static int countGuardCopies(MinecraftServer server, UUID uuid) {
        int copies = 0;
        for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(uuid);
            if (entity != null && !entity.isRemoved()) {
                copies++;
            }
        }
        return copies;
    }

    private static String fmt(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    /** Detiene el dedicated server de forma controlada tras terminar el probe. */
    private static void haltServer(MinecraftServer server) {
        if (halted) {
            return;
        }
        halted = true;
        try {
            server.halt(false);
        } catch (RuntimeException error) {
            DevilRpg.LOGGER.error("[COMPANION_RUNTIME_PROBE] failed to halt server", error);
        }
    }

    private static void finish(String verdict, String detail) {
        if (done) {
            return;
        }
        done = true;
        StringBuilder report = new StringBuilder();
        report.append("COMPANION_RUNTIME ").append(verdict).append('\n');
        report.append("detail=").append(detail).append('\n');
        report.append("stages=");
        report.append(String.join(";", evidence)).append('\n');
        report.append("travelToNether=").append(travelSummary).append('\n');
        report.append("travelBack=").append(returnTravelSummary).append('\n');
        report.append("clearPending=").append(clearPendingSummary).append('\n');
        report.append("death=").append(deathSummary).append('\n');
        report.append("recruit2=").append(recruit2Summary).append('\n');
        report.append("pendingMark=").append(pendingSummary).append('\n');
        report.append("giveUp=").append(giveUpSummary).append('\n');
        report.append("totalTicks=").append(totalTicks).append('\n');
        Path root = Path.of(System.getProperty("devilrpg.companionRuntimeProbe.root", "build/tmp"));
        try {
            Files.createDirectories(root);
            Files.writeString(root.resolve("companion-runtime-probe-report.txt"),
                    report.toString(), StandardCharsets.UTF_8);
        } catch (IOException error) {
            DevilRpg.LOGGER.error("[COMPANION_RUNTIME_PROBE] failed writing report", error);
        }
        DevilRpg.LOGGER.info("[COMPANION_RUNTIME_PROBE] RESULT {}\n{}", verdict, report);
    }
}
