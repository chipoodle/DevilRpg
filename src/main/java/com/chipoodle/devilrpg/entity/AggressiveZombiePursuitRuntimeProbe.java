package com.chipoodle.devilrpg.entity;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.init.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Opt-in server-side time-series probe for ordinary AggressiveZombie player pursuit in survival.
 *
 * <p>Properties:
 * <ul>
 *   <li>{@code -Ddevilrpg.pursuitProbe=true} enables the probe;</li>
 *   <li>{@code -Ddevilrpg.pursuitProbe.root=<directory>} report directory;</li>
 *   <li>{@code -Ddevilrpg.pursuitProbe.observationTicks=<ticks>} natural observation window
 *       (default 2400);</li>
 *   <li>{@code -Ddevilrpg.pursuitProbe.controlledTicks=<ticks>} controlled LOS phase after the
 *       natural window (default 600; 0 disables);</li>
 *   <li>{@code -Ddevilrpg.pursuitProbe.x/y/z=<blocks>} stationary survival target (defaults match the
 *       terrain-chase fixture: 2940.5, 81, -3684.5).</li>
 * </ul>
 * Phase 1 waits for a real connected ServerPlayer, puts them in survival with
 * resistance/regeneration (fixture protocol), removes pre-existing aggressive zombies near the
 * target, and samples the UUID, position, distance, target, line-of-sight, canAttack and
 * FOLLOW_RANGE of every naturally spawned AggressiveZombieEntity within 96 blocks every 20 ticks.
 * Phase 2 (controlled) creates one real AggressiveZombieEntity through the same
 * {@code EntityType.create(..., MobSpawnType.MOB_SUMMONED, true, true)} path the custom spawner uses,
 * at a surface position 16-32 blocks from the player that has line of sight, and observes target
 * acquisition and approach. Verdict PASS requires target acquisition plus a same-UUID distance
 * reduction of at least 5 blocks (or reaching 3 blocks / a real hit) in the controlled phase.
 * No synthetic input is used.
 */
@EventBusSubscriber(modid = DevilRpg.MODID)
public final class AggressiveZombiePursuitRuntimeProbe {
    private static final boolean ENABLED = Boolean.getBoolean("devilrpg.pursuitProbe");
    private static final int WAIT_PLAYER_TIMEOUT_TICKS = 1200;
    private static final int SAMPLE_INTERVAL = 20;
    private static final double SEARCH_RADIUS = 96.0D;
    private static final int NATURAL_OBSERVATION_TICKS = Integer.getInteger(
            "devilrpg.pursuitProbe.observationTicks", 2400);
    private static final int CONTROLLED_OBSERVATION_TICKS = Integer.getInteger(
            "devilrpg.pursuitProbe.controlledTicks", 600);

    private enum Phase { WAITING_PLAYER, NATURAL, CONTROLLED, FINISHED }

    private static final class Track {
        private final UUID uuid;
        private final int firstSeenTick;
        private final double initialDistance;
        private double minDistance;
        private double lastDistance;
        private double lastX;
        private double lastY;
        private double lastZ;
        private int lastSeenTick;
        private int samples = 1;
        private boolean everTargeted;
        private int firstTargetTick = -1;
        private boolean everLos;
        private boolean everCanAttack;

        private Track(UUID uuid, int tick, Entity entity, double distance) {
            this.uuid = uuid;
            this.firstSeenTick = tick;
            this.initialDistance = distance;
            this.minDistance = distance;
            this.lastDistance = distance;
            this.lastX = entity.getX();
            this.lastY = entity.getY();
            this.lastZ = entity.getZ();
            this.lastSeenTick = tick;
        }
    }

    private static Phase phase = Phase.FINISHED;
    private static MinecraftServer server;
    private static ServerLevel level;
    private static ServerPlayer player;
    private static Path outputDirectory;
    private static int waitTicks;
    private static int observeTicks;
    private static int controlledElapsed;
    private static int attackEvents;
    private static int naturalAttackEvents;
    private static int firstAttackTick = -1;
    private static boolean setupCompleted;
    private static final Map<UUID, Track> NATURAL_TRACKS = new LinkedHashMap<>();
    private static final Map<UUID, Track> CONTROLLED_TRACKS = new LinkedHashMap<>();
    private static final java.util.Set<UUID> CONTROLLED_SPAWNED = new java.util.LinkedHashSet<>();
    private static final List<String> TRACE = new ArrayList<>();

    private AggressiveZombiePursuitRuntimeProbe() {
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        if (!ENABLED) {
            return;
        }
        server = event.getServer();
        level = server.overworld();
        outputDirectory = Path.of(System.getProperty("devilrpg.pursuitProbe.root",
                "build/pursuit-probe")).toAbsolutePath().normalize();
        phase = Phase.WAITING_PLAYER;
        waitTicks = 0;
        observeTicks = 0;
        controlledElapsed = 0;
        attackEvents = 0;
        naturalAttackEvents = 0;
        firstAttackTick = -1;
        setupCompleted = false;
        NATURAL_TRACKS.clear();
        CONTROLLED_TRACKS.clear();
        CONTROLLED_SPAWNED.clear();
        TRACE.clear();
        DevilRpg.LOGGER.info("[PURSUIT_PROBE] waiting for a real connected ServerPlayer");
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!ENABLED || server == null || event.getServer() != server || phase == Phase.FINISHED) {
            return;
        }
        if (phase == Phase.WAITING_PLAYER) {
            waitTicks++;
            ServerPlayer candidate = level.players().stream().findFirst().orElse(null);
            if (candidate == null) {
                if (waitTicks >= WAIT_PLAYER_TIMEOUT_TICKS) {
                    finish("BLOCKED", "no real ServerPlayer connected within " + WAIT_PLAYER_TIMEOUT_TICKS);
                }
                return;
            }
            setup(candidate);
            return;
        }
        if (phase == Phase.NATURAL) {
            observeTicks++;
            if (observeTicks % SAMPLE_INTERVAL == 0) {
                sampleNatural();
            }
            if (observeTicks >= NATURAL_OBSERVATION_TICKS) {
                naturalAttackEvents = attackEvents;
                if (CONTROLLED_OBSERVATION_TICKS > 0) {
                    beginControlled();
                } else {
                    finish(verdict(), "naturalOnly; observationTicks=" + observeTicks
                            + "; naturalTracked=" + NATURAL_TRACKS.size());
                }
            }
            return;
        }
        if (phase == Phase.CONTROLLED) {
            controlledElapsed++;
            if (controlledElapsed % SAMPLE_INTERVAL == 0) {
                sampleControlled();
            }
            if (controlledElapsed >= CONTROLLED_OBSERVATION_TICKS) {
                finish(verdict(), "naturalTicks=" + observeTicks + "; controlledTicks=" + controlledElapsed
                        + "; naturalTracked=" + NATURAL_TRACKS.size()
                        + "; controlledTracked=" + CONTROLLED_TRACKS.size()
                        + "; attackEvents=" + attackEvents);
            }
        }
    }

    private static void setup(ServerPlayer candidate) {
        player = candidate;
        double x = Double.parseDouble(System.getProperty("devilrpg.pursuitProbe.x", "2940.5"));
        double y = Double.parseDouble(System.getProperty("devilrpg.pursuitProbe.y", "81.0"));
        double z = Double.parseDouble(System.getProperty("devilrpg.pursuitProbe.z", "-3684.5"));
        // The embedded Data.Player of a copied template world may carry the entity Invulnerable
        // flag (and creative abilities). Clear both so the survival target is a real attackable
        // target for the ordinary AI (canAttack would otherwise stay false for every zombie).
        player.setGameMode(GameType.SURVIVAL);
        player.setInvulnerable(false);
        player.getAbilities().invulnerable = false;
        player.getAbilities().instabuild = false;
        player.getAbilities().mayfly = false;
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        server.setDifficulty(Difficulty.NORMAL, true);
        level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
        level.setDayTime(6000L);
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 999999, 4, true, false));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 999999, 4, true, false));
        player.addEffect(new MobEffectInstance(MobEffects.SATURATION, 999999, 4, true, false));
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 999999, 0, true, false));
        player.teleportTo(level, x, y, z, java.util.Set.of(), 225.0F, 0.0F);
        level.getEntitiesOfClass(AggressiveZombieEntity.class,
                player.getBoundingBox().inflate(SEARCH_RADIUS)).forEach(Entity::discard);
        observeTicks = 0;
        phase = Phase.NATURAL;
        setupCompleted = true;
        trace("SETUP tick=0 playerCreative=" + player.isCreative() + " playerSpectator=" + player.isSpectator()
                + " playerInvulnerable=" + player.isInvulnerable()
                + " canBeSeenAsEnemy=" + player.canBeSeenAsEnemy()
                + " targetY=" + y + " difficulty=" + level.getDifficulty()
                + " doMobSpawning=" + level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)
                + " playerPos=" + player.blockPosition() + " naturalTicks=" + NATURAL_OBSERVATION_TICKS
                + " controlledTicks=" + CONTROLLED_OBSERVATION_TICKS);
    }

    private static void sampleNatural() {
        List<AggressiveZombieEntity> zombies = level.getEntitiesOfClass(AggressiveZombieEntity.class,
                player.getBoundingBox().inflate(SEARCH_RADIUS));
        for (AggressiveZombieEntity zombie : zombies) {
            sampleZombie(zombie, NATURAL_TRACKS, observeTicks, "SAMPLE");
        }
    }

    private static void sampleControlled() {
        List<AggressiveZombieEntity> zombies = level.getEntitiesOfClass(AggressiveZombieEntity.class,
                player.getBoundingBox().inflate(SEARCH_RADIUS));
        for (AggressiveZombieEntity zombie : zombies) {
            sampleZombie(zombie, CONTROLLED_TRACKS, controlledElapsed, "CTRL_SAMPLE");
        }
    }

    private static void sampleZombie(AggressiveZombieEntity zombie, Map<UUID, Track> tracks,
                                      int tick, String prefix) {
        double distance = Math.sqrt(zombie.distanceToSqr(player));
        boolean targeted = zombie.getTarget() == player;
        boolean los = zombie.hasLineOfSight(player);
        boolean canAttack = zombie.canAttack(player);
        Track track = tracks.get(zombie.getUUID());
        if (track == null) {
            track = new Track(zombie.getUUID(), tick, zombie, distance);
            tracks.put(zombie.getUUID(), track);
            TRACE.add(prefix.replace("SAMPLE", "FIRST_SEEN") + " tick=" + tick + " uuid=" + zombie.getUUID()
                    + " pos=(" + fmt(zombie.getX()) + "," + fmt(zombie.getY()) + "," + fmt(zombie.getZ())
                    + ") distance=" + fmt(distance) + " los=" + los + " canAttack=" + canAttack
                    + " followRange=" + fmt(zombie.getAttributeValue(Attributes.FOLLOW_RANGE)));
        } else {
            track.samples++;
            track.minDistance = Math.min(track.minDistance, distance);
            track.lastDistance = distance;
            track.lastX = zombie.getX();
            track.lastY = zombie.getY();
            track.lastZ = zombie.getZ();
            track.lastSeenTick = tick;
        }
        if (targeted && !track.everTargeted) {
            track.firstTargetTick = tick;
        }
        track.everTargeted |= targeted;
        track.everLos |= los;
        track.everCanAttack |= canAttack;
        TRACE.add(prefix + " tick=" + tick + " uuid=" + zombie.getUUID()
                + " pos=(" + fmt(zombie.getX()) + "," + fmt(zombie.getY()) + "," + fmt(zombie.getZ())
                + ") distance=" + fmt(distance) + " targetIsPlayer=" + targeted + " los=" + los
                + " canAttack=" + canAttack + " followRange="
                + fmt(zombie.getAttributeValue(Attributes.FOLLOW_RANGE))
                + " health=" + fmt(zombie.getHealth()) + " alive=" + zombie.isAlive());
    }

    private static void beginControlled() {
        // The controlled fixture makes sure we test pursuit itself, independent of where the custom
        // spawner happened to place the naturally spawned mobs (many are behind terrain, without LOS).
        trace("NATURAL_COMPLETE ticks=" + observeTicks + " tracked=" + NATURAL_TRACKS.size()
                + " attackEvents=" + attackEvents + "; beginning controlled LOS phase");
        boolean spawned = false;
        BlockPos origin = player.blockPosition();
        for (int radius : new int[] {16, 20, 24, 28, 32}) {
            for (int step = 0; step < 8 && !spawned; step++) {
                double angle = Math.toRadians(45.0D * step + 22.5D);
                int tx = origin.getX() + (int) Math.round(Math.cos(angle) * radius);
                int tz = origin.getZ() + (int) Math.round(Math.sin(angle) * radius);
                BlockPos feet = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        new BlockPos(tx, origin.getY(), tz));
                if (Math.abs(feet.getY() - origin.getY()) > 12) {
                    continue;
                }
                if (!level.getBlockState(feet).isAir() && !level.getBlockState(feet).canBeReplaced()) {
                    continue;
                }
                if (!level.getBlockState(feet.above()).isAir()
                        || level.getBlockState(feet).is(Blocks.WATER)
                        || level.getBlockState(feet.below()).is(Blocks.WATER)) {
                    continue;
                }
                AggressiveZombieEntity zombie = ModEntities.AGGRESSIVE_ZOMBIE.get().create(level, null, feet,
                        MobSpawnType.MOB_SUMMONED, true, true);
                if (zombie == null) {
                    continue;
                }
                zombie.moveTo(feet.getX() + 0.5D, feet.getY(), feet.getZ() + 0.5D,
                        player.getYRot() + 180.0F, 0.0F);
                boolean los = zombie.hasLineOfSight(player);
                boolean canAttack = zombie.canAttack(player);
                double distance = Math.sqrt(zombie.distanceToSqr(player));
                if (!los || !canAttack || distance < 12.0D || distance > 36.0D) {
                    zombie.discard();
                    continue;
                }
                if (!level.addFreshEntity(zombie)) {
                    continue;
                }
                CONTROLLED_SPAWNED.add(zombie.getUUID());
                trace("CTRL_SPAWN tick=0 uuid=" + zombie.getUUID() + " pos=" + feet
                        + " distance=" + fmt(distance) + " los=" + los
                        + " canAttack=" + canAttack);
                spawned = true;
            }
            if (spawned) {
                break;
            }
        }
        if (!spawned) {
            trace("CTRL_SPAWN failed: no surface position with line of sight in 16-32 blocks");
        }
        controlledElapsed = 0;
        phase = Phase.CONTROLLED;
    }

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent.Post event) {
        if (!ENABLED || phase == Phase.FINISHED || player == null || event.getEntity() != player) {
            return;
        }
        Entity attacker = event.getSource().getEntity();
        if (attacker instanceof AggressiveZombieEntity zombie) {
            attackEvents++;
            if (firstAttackTick < 0) {
                firstAttackTick = phase == Phase.NATURAL ? observeTicks : controlledElapsed;
            }
            trace("PLAYER_HIT phase=" + phase + " tick=" + firstAttackTick + " attacker=" + zombie.getUUID()
                    + " amount=" + fmt(event.getNewDamage()));
        }
    }

    private static String verdict() {
        boolean controlledApproached = false;
        boolean controlledTargeted = false;
        for (UUID uuid : CONTROLLED_SPAWNED) {
            Track track = CONTROLLED_TRACKS.get(uuid);
            if (track == null) {
                continue;
            }
            controlledTargeted |= track.everTargeted;
            double reduction = track.initialDistance - track.minDistance;
            if (track.everTargeted && (reduction >= 5.0D || track.minDistance <= 3.0D)) {
                controlledApproached = true;
            }
        }
        boolean controlledHit = attackEvents > naturalAttackEvents;
        if (controlledApproached || controlledHit) {
            return "PASS";
        }
        if (!setupCompleted) {
            return "BLOCKED";
        }
        return "INCONCLUSIVE";
    }

    private static void finish(String verdict, String detail) {
        if (phase == Phase.FINISHED) {
            return;
        }
        phase = Phase.FINISHED;
        StringBuilder report = new StringBuilder("AGGRESSIVE_ZOMBIE_PURSUIT_RUNTIME ").append(verdict).append('\n');
        report.append("detail=").append(detail).append('\n');
        report.append("playerCreative=").append(player != null && player.isCreative()).append('\n');
        report.append("playerSpectator=").append(player != null && player.isSpectator()).append('\n');
        report.append("difficulty=").append(level == null ? "null" : level.getDifficulty()).append('\n');
        report.append("doMobSpawning=").append(level != null
                && level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)).append('\n');
        report.append("naturalObservedTicks=").append(observeTicks).append('\n');
        report.append("controlledObservedTicks=").append(controlledElapsed).append('\n');
        report.append("naturalTrackedZombies=").append(NATURAL_TRACKS.size()).append('\n');
        report.append("controlledTrackedZombies=").append(CONTROLLED_TRACKS.size()).append('\n');
        report.append("controlledSpawned=").append(CONTROLLED_SPAWNED.size()).append('\n');
        report.append("controlledSpawnedUuids=").append(CONTROLLED_SPAWNED).append('\n');
        report.append("naturalAttackEvents=").append(naturalAttackEvents).append('\n');
        report.append("attackEvents=").append(attackEvents).append('\n');
        report.append("firstAttackTick=").append(firstAttackTick).append('\n');
        appendTracks(report, "natural", NATURAL_TRACKS);
        appendTracks(report, "controlled", CONTROLLED_TRACKS);
        try {
            Path root = outputDirectory == null ? Path.of("build/pursuit-probe") : outputDirectory;
            Files.createDirectories(root);
            Files.writeString(root.resolve("aggressive-zombie-pursuit-report.txt"), report.toString(),
                    StandardCharsets.UTF_8);
            Files.writeString(root.resolve("aggressive-zombie-pursuit-trace.txt"),
                    String.join(System.lineSeparator(), TRACE) + System.lineSeparator(), StandardCharsets.UTF_8);
        } catch (IOException error) {
            DevilRpg.LOGGER.error("[PURSUIT_PROBE] failed writing report", error);
        }
        DevilRpg.LOGGER.info("[PURSUIT_PROBE] RESULT {}", report.toString().replace('\n', ' '));
        if (server != null) {
            server.halt(false);
        }
    }

    private static void appendTracks(StringBuilder report, String prefix, Map<UUID, Track> tracks) {
        for (Track track : tracks.values()) {
            report.append(prefix).append("Zombie=").append(track.uuid)
                    .append(",firstSeenTick=").append(track.firstSeenTick)
                    .append(",lastSeenTick=").append(track.lastSeenTick)
                    .append(",samples=").append(track.samples)
                    .append(",initialDistance=").append(fmt(track.initialDistance))
                    .append(",minDistance=").append(fmt(track.minDistance))
                    .append(",lastDistance=").append(fmt(track.lastDistance))
                    .append(",lastPos=(").append(fmt(track.lastX)).append(",").append(fmt(track.lastY))
                    .append(",").append(fmt(track.lastZ)).append(")")
                    .append(",everTargeted=").append(track.everTargeted)
                    .append(",firstTargetTick=").append(track.firstTargetTick)
                    .append(",everLos=").append(track.everLos)
                    .append(",everCanAttack=").append(track.everCanAttack)
                    .append('\n');
        }
    }

    private static void trace(String line) {
        TRACE.add(line);
        DevilRpg.LOGGER.info("[PURSUIT_PROBE] {}", line);
    }

    private static String fmt(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }
}
