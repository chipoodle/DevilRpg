package com.chipoodle.devilrpg.entity;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.spawnprofile.SpawnProtectionPolicy;
import com.chipoodle.devilrpg.spawnprofile.SpawnScaleProfile;
import com.chipoodle.devilrpg.spawnprofile.AggressiveVexSpawnProfile;
import com.chipoodle.devilrpg.survival.ThreatLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Objects;

/**
 * Aggressive Vex del mod: copia del vex vanilla (vuela, ataca cuerpo a cuerpo y puede spawnear de día) pero
 * con dos añadidos:
 * <ul>
 *   <li><b>Ataque a distancia</b>: lanza una {@link FrostBall} (la misma bola de hielo del wisp), con un
 *       enfriamiento. El ciclo natural es: lanza la bola → entra en cooldown → ataca melee (se acerca y se
 *       aleja volando) → al estar de nuevo a distancia el cooldown ya terminó y vuelve a lanzar.</li>
 *   <li><b>Escalado</b>: sus atributos (vida/velocidad/daño) y su XP escalan por distancia al punto de
 *       inicio + amenaza global, igual que el {@code AggressiveZombieEntity}.</li>
 * </ul>
 */
public class AggressiveVexEntity extends Vex {

    private static final SpawnScaleProfile SPAWN_PROFILE = AggressiveVexSpawnProfile.INSTANCE;

    /** Tiempo de enfriamiento entre bolas de hielo (4 s). */
    private static final int SNOWBALL_COOLDOWN_TICKS = 80;
    /** Rango en el que lanza la bola (ni pegado ni demasiado lejos). */
    private static final double SNOWBALL_MIN_RANGE = 3.0;
    private static final double SNOWBALL_MAX_RANGE = 20.0;

    private double spawnDistance = 0;   // distancia al punto de inicio al spawnear
    private double spawnThreat = 1.0;   // amenaza global al spawnear
    private boolean attributesAdjusted = false;
    private int snowballCooldown = 0;

    public AggressiveVexEntity(EntityType<? extends Vex> type, Level level) {
        super(type, level);
    }

    /**
     * Puerta final de la <b>zona protegida del perfil</b> para toda creación automática que pase por
     * {@code finalizeSpawn}.
     * <p>
     * {@code EntityType.create/spawn} ejecuta {@code finalizeSpawn} después de colocar la posición, así que este veto
     * cubre el spawneador personalizado, la guarida (oleadas y guardián) y cualquier ruta automática futura (incluido
     * el spawner de monstruos con NBT mínimo y las estructuras de jigsaw que sí finalizan). Se usa
     * {@link Mob#setSpawnCancelled(boolean)}: {@code EntityType.create} descarta la entidad y devuelve {@code null},
     * y NeoForge rechaza además el alta de cualquier mob cancelado en {@code EntityJoinLevelEvent}.
     * <p>
     * Excepciones deliberadas y documentadas: {@link MobSpawnType#SPAWN_EGG}, {@link MobSpawnType#DISPENSER} y
     * {@link MobSpawnType#COMMAND} son acciones explícitas del jugador/administrador (huevo en mano, huevo en
     * dispensador y {@code /summon}) y no se filtran por el perfil; se registran en el log. Rutas que no pasan por
     * {@code finalizeSpawn} (plantillas de estructura con {@code finalizeEntities=false}, NBT de spawner con datos
     * extra) quedan fuera del veto y se documentan como límite aceptado: sólo son alcanzables con datapacks u
     * operador, no en juego normal.
     */
    @Override
    public SpawnGroupData finalizeSpawn(@NotNull ServerLevelAccessor levelAccessor,
                                        @NotNull DifficultyInstance difficulty,
                                        @NotNull MobSpawnType reason,
                                        @Nullable SpawnGroupData spawnData) {
        ServerLevel level = levelAccessor.getLevel();
        if (level != null) {
            BlockPos shared = level.getSharedSpawnPos();
            double distance = SpawnProtectionPolicy.horizontalDistance(
                    getX(), getZ(), shared.getX() + 0.5D, shared.getZ() + 0.5D);
            if (isExplicitAdminSpawn(reason)) {
                DevilRpg.LOGGER.debug("[SpawnProfile] vex por accion explicita ({}) a {} bloques de la referencia;"
                                + " exento de minDistance {}",
                        reason, String.format(Locale.ROOT, "%.1f", distance), SPAWN_PROFILE.minDistance());
            } else if (!SpawnProtectionPolicy.isOutsideProtectedZone(SPAWN_PROFILE, distance)) {
                setSpawnCancelled(true);
                DevilRpg.LOGGER.warn("[SpawnProfile] vex CANCELADO: {} bloques de la referencia < minDistance {}"
                                + " (reason {})",
                        String.format(Locale.ROOT, "%.1f", distance), SPAWN_PROFILE.minDistance(), reason);
            }
        }
        return super.finalizeSpawn(levelAccessor, difficulty, reason, spawnData);
    }

    /** Huevo en mano, huevo en dispensador y /summon son acciones deliberadas: excepción documentada. */
    private static boolean isExplicitAdminSpawn(MobSpawnType reason) {
        return reason == MobSpawnType.SPAWN_EGG
                || reason == MobSpawnType.DISPENSER
                || reason == MobSpawnType.COMMAND;
    }

    /** Atributos base tomados del perfil del vex (valores reducidos a un tercio). */
    public static AttributeSupplier.Builder setAttributes() {
        SpawnScaleProfile p = SPAWN_PROFILE;
        return Vex.createAttributes()
                .add(Attributes.MAX_HEALTH, p.baseHealth())
                .add(Attributes.MOVEMENT_SPEED, p.baseSpeed())
                .add(Attributes.ATTACK_DAMAGE, p.baseDamage());
    }

    @Override
    protected void registerGoals() {
        super.registerGoals(); // hereda los del vex (incluye el ataque de carga melee)
        // Lanzar la bola de hielo antes del ataque de carga: así alterna bola -> melee -> bola.
        this.goalSelector.addGoal(3, new LaunchSnowballGoal(this));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (snowballCooldown > 0) {
            snowballCooldown--;
        }
        // Si el jugador que perseguía pasó a creativo/espectador, se suelta el objetivo en el acto: no se
        // ataca a quien no puede ser dañado. (setTarget ya impide adquirirlo; esto cubre el cambio a mitad.)
        if (getTarget() != null && !getTarget().canBeSeenAsEnemy()) {
            setTarget(null);
        }
        if (!attributesAdjusted) {
            adjustAttributesBasedOnSpawnDistance();
            attributesAdjusted = true;
        }
    }

    /**
     * Nunca acepta como objetivo a un jugador en <b>creativo o espectador</b> (ni a una entidad inmune).
     * <p>
     * Los goals vanilla ya filtran eso por su cuenta vía {@code canBeSeenAsEnemy()}, pero el mod asigna el
     * objetivo <b>a mano</b> al spawnear el vex ({@code AggressiveVexSpawnRule} y {@code LairManager.spawnOne}), y eso
     * se salta el filtro: sin esta guarda, los Aggressive Vexes perseguían y atacaban a un jugador en creativo.
     */
    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target != null && !target.canBeSeenAsEnemy()) {
            return;
        }
        super.setTarget(target);
    }

    @Override
    public void setPos(double x, double y, double z) {
        super.setPos(x, y, z);
        if (spawnDistance == 0 && this.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            // Same shared-world-spawn invariant as AggressiveZombie; no player-specific fallback.
            BlockPos sharedSpawn = serverLevel.getSharedSpawnPos();
            spawnDistance = Math.sqrt(
                    com.chipoodle.devilrpg.spawnprofile.SharedSpawnReferencePolicy.distanceSqr(
                            getX(), getY(), getZ(), sharedSpawn.getX() + 0.5D,
                            sharedSpawn.getY(), sharedSpawn.getZ() + 0.5D));
            spawnThreat = SPAWN_PROFILE.threat(this.level());
            DevilRpg.LOGGER.info("AggressiveVex spawned at: {} | sharedSpawn: {} | distance: {} | threat: {}",
                    this.blockPosition(), sharedSpawn, spawnDistance, String.format("%.2f", spawnThreat));
        }
    }

    /** Escala vida/velocidad/daño por distancia y amenaza (misma fórmula que el zombie agresivo). */
    private void adjustAttributesBasedOnSpawnDistance() {
        double scaleFactor = SPAWN_PROFILE.scaleFactor(spawnDistance, spawnThreat)
                * (1.0 + spawnThreat * ThreatLevel.maxExtraDifficulty());
        Objects.requireNonNull(this.getAttribute(Attributes.MAX_HEALTH)).setBaseValue(SPAWN_PROFILE.baseHealth() * scaleFactor);
        Objects.requireNonNull(this.getAttribute(Attributes.MOVEMENT_SPEED)).setBaseValue(SPAWN_PROFILE.baseSpeed() * scaleFactor);
        Objects.requireNonNull(this.getAttribute(Attributes.ATTACK_DAMAGE)).setBaseValue(SPAWN_PROFILE.baseDamage() * scaleFactor);
        this.setHealth(this.getMaxHealth());
    }

    /** XP escalada por distancia + amenaza (como el zombie agresivo). */
    @Override
    protected int getBaseExperienceReward() {
        return SPAWN_PROFILE.experienceReward(spawnDistance, spawnThreat);
    }

    public double getSpawnDistance() {
        return spawnDistance;
    }

    public int getSnowballCooldown() {
        return snowballCooldown;
    }

    public void setSnowballCooldown(int ticks) {
        this.snowballCooldown = ticks;
    }

    /**
     * Goal: lanzar una bola de hielo al objetivo cuando está a distancia y el cooldown terminó. Es un
     * ataque instantáneo (no bloquea el movimiento), así el vex puede seguir cargando cuerpo a cuerpo.
     */
    static class LaunchSnowballGoal extends Goal {
        private final AggressiveVexEntity vex;

        public LaunchSnowballGoal(AggressiveVexEntity vex) {
            this.vex = vex;
        }

        @Override
        public boolean canUse() {
            LivingEntity target = vex.getTarget();
            if (target == null || !target.isAlive() || vex.getSnowballCooldown() > 0) {
                return false;
            }
            double dist = vex.distanceTo(target);
            return dist >= SNOWBALL_MIN_RANGE && dist <= SNOWBALL_MAX_RANGE;
        }

        @Override
        public boolean canContinueToUse() {
            return false; // disparo instantáneo
        }

        @Override
        public void start() {
            LivingEntity target = vex.getTarget();
            if (target == null) {
                return;
            }
            FrostBall ball = new FrostBall(vex.level(), vex);
            // Poder de la bola escalado con el "nivel" del vex (su distancia de spawn).
            int power = (int) Math.min(30.0, vex.getSpawnDistance() / 100.0);
            ball.updateLevel(vex, power);
            double dx = target.getX() - vex.getX();
            double dy = target.getY(0.3333333333333333D) - vex.getY();
            double dz = target.getZ() - vex.getZ();
            double horizontal = Math.sqrt(dx * dx + dz * dz);
            ball.shoot(dx, dy + horizontal * 0.1D, dz, 1.6F, 4.0F);
            vex.playSound(SoundEvents.SNOWBALL_THROW, 1.0F, 1.0F / (vex.getRandom().nextFloat() * 0.4F + 0.8F));
            vex.level().addFreshEntity(ball);
            vex.setSnowballCooldown(SNOWBALL_COOLDOWN_TICKS);
        }
    }
}
