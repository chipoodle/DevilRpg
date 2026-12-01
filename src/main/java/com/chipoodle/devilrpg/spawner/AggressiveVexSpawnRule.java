package com.chipoodle.devilrpg.spawner;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.entity.AggressiveVexEntity;
import com.chipoodle.devilrpg.init.ModEntities;
import com.chipoodle.devilrpg.spawnprofile.AggressiveVexSpawnProfile;
import com.chipoodle.devilrpg.spawnprofile.SpawnProtectionPolicy;
import com.chipoodle.devilrpg.spawnprofile.SpawnScaleProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Vex;
import org.jetbrains.annotations.Nullable;

/**
 * Regla de spawn de los <b>Aggressive Vex</b> ({@link AggressiveVexEntity}): amenaza aérea que ataca al jugador
 * con cuerpo a cuerpo y bolas de hielo, y puede spawnear de día (a diferencia de los zombies, que se queman al sol).
 *
 * <p><b>Zona protegida (corregido 01-dic-2026):</b> {@link AggressiveVexSpawnProfile} define {@code minDistance} como
 * una distancia mínima <b>dura</b> (bloques horizontales) entre la <b>posición real de aparición</b> y la referencia
 * de mundo ({@code getSharedSpawnPos}). Esta regla la aplica dos veces: al calcular la probabilidad (0 si el jugador
 * está dentro de la zona) y al validar cada posición candidata antes de devolverla. La amenaza <b>no</b> encoge la
 * zona protegida ni la probabilidad de spawn (la rampa va del mínimo duro al máximo); la amenaza sigue gobernando el
 * escalado de poder/XP de la entidad. El detector de la posición final vive además en {@code CustomSpawner}
 * ({@link CustomSpawnRule#isSpawnPositionAllowed}) y en la propia entidad
 * ({@code AggressiveVexEntity.finalizeSpawn}) para las rutas de guarida y creación automática.</p>
 */
public class AggressiveVexSpawnRule implements CustomSpawnRule {

    private static final SpawnScaleProfile PROFILE = AggressiveVexSpawnProfile.INSTANCE;

    private static final int MIN_INTERVAL_SECONDS = 20;     // intervalo minimo entre intentos (20 s)
    private static final int MAX_INTERVAL_SECONDS = 2 * 60; // intervalo maximo entre intentos (2 min)
    private static final int MAX_ALIVE_IN_WORLD = 15;       // limite de Vexes vivos
    private static final int MIN_SPAWN_DISTANCE = 12;        // minimo cerca del jugador
    private static final int MAX_SPAWN_DISTANCE = 24;       // maximo cerca del jugador
    private static final int SURFACE_SEARCH_DOWN = 8;       // bloques hacia abajo para hallar suelo
    private static final int SURFACE_SEARCH_UP = 2;         // bloques hacia arriba para hallar suelo

    @Override
    public EntityType<? extends Mob> getEntityType() {
        return ModEntities.AGGRESSIVE_VEX.get(); // vex propio: vuela, lanza bolas de hielo y escala atributos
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
    public float getSpawnChance(ServerLevel level, ServerPlayer player) {
        // Los Vexes no se queman al sol: pueden spawnear tanto de día como de noche.
        double distance = referenceDistance(level, player.getX(), player.getZ());
        if (!SpawnProtectionPolicy.isOutsideProtectedZone(PROFILE, distance)) {
            DevilRpg.LOGGER.debug("[AggressiveVexSpawnRule] jugador a {} bloques de la referencia (< {}): probabilidad 0",
                    String.format(java.util.Locale.ROOT, "%.1f", distance), PROFILE.minDistance());
            return 0.0F;
        }
        return (float) SpawnProtectionPolicy.spawnProbability(PROFILE, distance);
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
            if (surface == null) {
                continue;
            }
            // La zona protegida se mide en la POSICIÓN CANDIDATA, no en la del jugador: si el candidato cae dentro
            // del mínimo duro, se descarta y se prueba otra posición (antes se aceptaba siempre, a 12-24 del jugador).
            if (!isSpawnPositionAllowed(level, player, surface)) {
                continue;
            }
            return surface;
        }
        return null;
    }

    /**
     * Puerta de distancia que consulta también {@link CustomSpawner} justo antes de crear la entidad, para que
     * ninguna posición (incluidas las que se vuelven a sortear para los miembros del grupo) se salte la zona
     * protegida aunque cambie la lógica de selección de posiciones.
     */
    @Override
    public boolean isSpawnPositionAllowed(ServerLevel level, ServerPlayer player, BlockPos pos) {
        double distance = referenceDistance(level, pos.getX() + 0.5D, pos.getZ() + 0.5D);
        boolean allowed = SpawnProtectionPolicy.isOutsideProtectedZone(PROFILE, distance);
        if (!allowed) {
            DevilRpg.LOGGER.debug("[AggressiveVexSpawnRule] posicion {} rechazada: {} bloques de la referencia (< {})",
                    pos, String.format(java.util.Locale.ROOT, "%.1f", distance), PROFILE.minDistance());
        }
        return allowed;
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
        return 2;
    }

    @Override
    public void configureEntity(Mob entity, ServerLevel level, ServerPlayer player) {
        if (entity instanceof Vex vex) {
            // El escalado de atributos y de XP lo hace la propia entidad (AggressiveVexEntity), igual que el
            // AggressiveEntity. Aquí solo se le asigna el objetivo.
            //
            // OJO: ya NO se le da vida limitada (antes `setLimitedLife(2 * 60 * 20)`). Con vida limitada el vex
            // moría "de inanición" a los 2 minutos (vanilla lo mata con `damageSources().starve()`), y como no
            // lo mataba el jugador NO soltaba experiencia: parecía que los Vexes no daban XP. El tope
            // `MAX_ALIVE_IN_WORLD` (15) ya evita que se acumulen, así que ahora todos se pueden matar y dan su
            // XP. Si algún día se acumulan demasiado, basta con volver a poner la línea del setLimitedLife.
            vex.setTarget(player);
            vex.setPersistenceRequired();
        }
    }

    /**
     * Busca un punto de suelo válido (bloque sólido con aire encima) en la columna, empezando un poco por
     * ENCIMA de la altura del jugador y bajando. Así también funciona si el terreno del punto de spawn
     * está un par de bloques más alto que el jugador (hondonadas, escalones).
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

    /** Distancia horizontal (bloques) entre un punto y la referencia de mundo del perfil. */
    private static double referenceDistance(ServerLevel level, double x, double z) {
        BlockPos shared = level.getSharedSpawnPos();
        return SpawnProtectionPolicy.horizontalDistance(x, z, shared.getX() + 0.5D, shared.getZ() + 0.5D);
    }
}
