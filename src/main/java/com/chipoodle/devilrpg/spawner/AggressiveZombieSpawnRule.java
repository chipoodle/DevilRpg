package com.chipoodle.devilrpg.spawner;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.capability.IGenericCapability;
import com.chipoodle.devilrpg.capability.auxiliar.PlayerAuxiliaryCapability;
import com.chipoodle.devilrpg.capability.auxiliar.PlayerAuxiliaryCapabilityInterface;
import com.chipoodle.devilrpg.init.ModEntities;
import com.chipoodle.devilrpg.spawnprofile.AggressiveZombieSpawnProfile;
import com.chipoodle.devilrpg.spawnprofile.SpawnScaleProfile;
import com.chipoodle.devilrpg.survival.ThreatLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Regla de spawn del {@link com.chipoodle.devilrpg.entity.AggressiveZombieEntity}.
 * <p>
 * - Intervalo aleatorio: 30 s a 10 min.
 * - Spawnea a 38-86 bloques del jugador (como si llevara tiempo patrullando).
 * - La probabilidad sube cuanto mas lejos este el jugador de su punto de inicio, y los atributos
 *   (vida/velocidad/daño) escalan automaticamente con la distancia (lo hace la propia entidad en
 *   {@code adjustAttributesBasedOnSpawnDistance}).
 */
public class AggressiveZombieSpawnRule implements CustomSpawnRule {

    // --- Configuracion de esta regla (usa constantes) ---
    // Intervalo local entre intentos de spawn (configuracion del propietario: 15-40 s, sustituye al 20 s..3 min
    // del repositorio). No se toca ningun otro parametro de la regla ni la zona protegida del Vex.
    private static final int MIN_INTERVAL_SECONDS = 15;      // intervalo minimo entre intentos (15 s)
    private static final int MAX_INTERVAL_SECONDS = 40;      // intervalo maximo entre intentos (40 s)
    private static final int MAX_ALIVE_IN_WORLD = 30;        // limite de zombies agresivos vivos simultaneos

    private static final int MIN_SPAWN_DISTANCE = 28;        // minimo lejos del jugador (bloques)
    private static final int MAX_SPAWN_DISTANCE = 86;        // maximo lejos del jugador (bloques)
    private static final int SURFACE_SEARCH_DOWN = 16;       // bloques hacia abajo para hallar suelo
    private static final int SURFACE_SEARCH_UP = 3;          // bloques hacia arriba para hallar suelo

    // Limites de distancia (debil a fuerte) y base/escala de atributos tomados del perfil compartido,
    // para no duplicarlos y no acoplarse con la entidad.
    private static final SpawnScaleProfile PROFILE = AggressiveZombieSpawnProfile.INSTANCE;

    @Override
    public EntityType<? extends Mob> getEntityType() {
        return ModEntities.AGGRESSIVE_ZOMBIE.get();
    }

    @Override
    public int getMinIntervalTicks() {
        return MIN_INTERVAL_SECONDS * 20;
    }

    @Override
    public int getMaxIntervalTicks() {
        return MAX_INTERVAL_SECONDS * 20;
    }

    @Override
    public int getMaxAliveInLevel() {
        return MAX_ALIVE_IN_WORLD;
    }

    @Override
    public int getMinSpawnCount() {
        return 1;
    }

    @Override
    public int getMaxSpawnCount() {
        return 3;
    }

    @Override
    public float getSpawnChance(ServerLevel level, ServerPlayer player) {
        Vec3 spawnPoint = getSpawnPoint(player);
        if (spawnPoint == null) {
            DevilRpg.LOGGER.warn("[AggressiveZombieSpawnRule] Jugador {} sin spawnPoint registrado -> probabilidad 0",
                    player.getGameProfile().getName());
            return 0.0F;
        }
        double distance = Math.sqrt(player.distanceToSqr(spawnPoint));
        // La zona protegida (min) se encoge con la amenaza (tiempo).
        double threat = PROFILE.threat(level);
        double min = PROFILE.effectiveMinDistance(threat);
        if (distance < min) {
            DevilRpg.LOGGER.debug("[AggressiveZombieSpawnRule] Jugador {} a {} bloques (< {}), prob. 0",
                    player.getGameProfile().getName(), Math.round(distance), Math.round(min));
            return 0.0F;
        }
        if (distance > PROFILE.maxSpawnDistance()) {
            return 1.0F;
        }
        float chance = (float) PROFILE.probability(distance, threat);
        DevilRpg.LOGGER.debug("[AggressiveZombieSpawnRule] Jugador {} a {} bloques, prob. {}",
                player.getGameProfile().getName(), Math.round(distance), String.format("%.2f", chance));
        return chance;
    }

    @Override
    @Nullable
    public BlockPos findSpawnPosition(ServerLevel level, ServerPlayer player) {
        for (int attempt = 0; attempt < 25; attempt++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0D;
            double distance = MIN_SPAWN_DISTANCE + level.random.nextDouble() * (MAX_SPAWN_DISTANCE - MIN_SPAWN_DISTANCE);
            int x = (int) Math.floor(player.getX() + Math.cos(angle) * distance);
            int z = (int) Math.floor(player.getZ() + Math.sin(angle) * distance);
            BlockPos surface = findSurface(level, new BlockPos(x, player.getBlockY(), z));
            if (surface != null && !com.chipoodle.devilrpg.world.VillageManager.estaProtegida(level, surface)) {
                return surface;
            }
        }
        return null;
    }

    /**
     * Busca un punto de suelo válido (bloque sólido con aire encima) en la columna, empezando un poco por
     * ENCIMA de la altura del jugador y bajando. Así también funciona si el terreno del punto de spawn
     * está un par de bloques más alto que el jugador (hondonadas, escalones), y a la vez no se cuela en
     * cuevas profundas más abajo.
     */
    @Nullable
    private BlockPos findSurface(ServerLevel level, BlockPos start) {
        for (int y = start.getY() + SURFACE_SEARCH_UP; y > start.getY() - SURFACE_SEARCH_DOWN; y--) {
            BlockPos pos = new BlockPos(start.getX(), y, start.getZ());
            if (level.getBlockState(pos).isSolid() && level.getBlockState(pos.above()).isAir()) {
                return pos.above();
            }
        }
        return null;
    }

    private Vec3 getSpawnPoint(ServerPlayer player) {
        PlayerAuxiliaryCapabilityInterface cap = IGenericCapability.getUnwrappedPlayerCapability(player, PlayerAuxiliaryCapability.INSTANCE);
        if (cap == null) {
            return null;
        }
        Vec3 anchor = cap.getAnchorPoint();
        return anchor != null ? anchor : cap.getSpawnPoint();
    }
}
