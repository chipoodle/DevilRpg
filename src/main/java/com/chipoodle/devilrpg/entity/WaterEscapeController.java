package com.chipoodle.devilrpg.entity;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.entity.nav.TacticalEscapeBudget;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Recuperación compartida de entidades atrapadas en agua.
 *
 * <p>Este controlador NO es un Goal y NO posee autoridad de navegación. El propietario inyecta
 * el adaptador de movimiento (NavExecutor para zombies o Brain/WALK_TARGET para guardias).
 * Comparte únicamente la detección acotada, búsqueda de orillas y el impulso físico de salida.
 */
public final class WaterEscapeController {
    public static final int STUCK_TICKS_BEFORE_ESCAPE = 8;
    public static final int WATER_DWELL_TICKS = 60;
    public static final int RESELECT_STUCK_TICKS = 80;
    public static final int RECALCULATE_TICKS = 200;
    public static final int MAX_RADIUS = 16;
    /** Rango vertical del suelo candidato para guardias: admite orillas hasta dos bloques sobre los pies. */
    public static final int GUARD_MIN_GROUND_DY = -2;
    public static final int GUARD_MAX_GROUND_DY = 1;
    public static final int MAX_ATTEMPTS = 4;
    public static final int JUMP_INTERVAL_TICKS = 6;
    /** Guard episodes require twenty grounded observations before their budget is rearmed. */
    public static final int GUARD_DRY_SUPPORT_CONFIRM_TICKS = 20;
    /** Short airborne steps while walking on dry terrain do not restart the confirmation window. */
    public static final int GUARD_DRY_SUPPORT_GAP_TOLERANCE_TICKS = 4;

    private final TacticalEscapeBudget budget;
    private final Set<BlockPos> attemptedShores = new HashSet<>();
    private boolean tracking;
    private boolean active;
    private boolean exhausted;
    private BlockPos shore;
    private int idleTicks;
    private int waterDwellTicks;
    private int stuckTicks;
    private int escapeTicks;
    private long escapeStartedAt;
    private int jumpCooldown;
    private long nextAttemptAt;
    private double lastX;
    private double lastZ;
    private double bestMissionDistance = Double.MAX_VALUE;
    /** Evidence captured at the exact reset point; avoids post-movement sampling races in runtime diagnostics. */
    private boolean lastResetOnDrySupport;
    private int drySupportTicks;
    private long lastDrySupportTick = Long.MIN_VALUE;

    public WaterEscapeController(int maxAttempts) {
        this.budget = new TacticalEscapeBudget(maxAttempts);
    }

    /**
     * Atiende un episodio de agua. Devuelve true solo mientras controla temporalmente el destino.
     * La navegación siempre se delega al callback del propietario.
     */
    public boolean tick(ServerLevel level, LivingEntity entity, BlockPos strategicTarget,
                        Predicate<BlockPos> validLanding, Consumer<BlockPos> requestNavigation) {
        return tick(level, entity, strategicTarget, GUARD_MIN_GROUND_DY, GUARD_MAX_GROUND_DY,
                validLanding, requestNavigation);
    }

    /** Variante con el rango vertical de orilla del propietario (zombi conserva -1..0). */
    public boolean tick(ServerLevel level, LivingEntity entity, BlockPos strategicTarget,
                        int minGroundDy, int maxGroundDy,
                        Predicate<BlockPos> validLanding, Consumer<BlockPos> requestNavigation) {
        return tick(level, entity, strategicTarget, minGroundDy, maxGroundDy, 1,
                validLanding, requestNavigation);
    }

    /** Variante que exige soporte seco estable antes de cerrar el episodio del propietario. */
    public boolean tick(ServerLevel level, LivingEntity entity, BlockPos strategicTarget,
                        int minGroundDy, int maxGroundDy, int drySupportConfirmTicks,
                        Predicate<BlockPos> validLanding, Consumer<BlockPos> requestNavigation) {
        long now = level.getGameTime();
        boolean inWater = entity.isInWater();
        boolean groundedOnDrySupport = !inWater && isOnDryGround(level, entity);
        return tickEpisode(now, inWater, groundedOnDrySupport, entity.blockPosition(), entity.getX(), entity.getZ(),
                missionDistance(entity, strategicTarget),
                ground -> level.hasChunkAt(ground)
                        && level.getFluidState(ground).isEmpty()
                        && !level.getBlockState(ground).getCollisionShape(level, ground).isEmpty(),
                validLanding, requestNavigation, shore -> applyShoreImpulse(entity, shore), entity,
                minGroundDy, maxGroundDy, drySupportConfirmTicks);
    }

    /**
     * Confirma suelo seco real: la entidad está fuera del agua, apoyada y el bloque de soporte no es fluido.
     * Salir del volumen de agua durante un salto no termina el episodio.
     */
    public static boolean isOnDryGround(ServerLevel level, LivingEntity entity) {
        if (entity.isInWater() || !entity.onGround()) {
            return false;
        }
        BlockPos feet = entity.blockPosition();
        BlockPos support = feet.below();
        if (!level.hasChunkAt(feet) || !level.hasChunkAt(support)
                || !level.getFluidState(feet).isEmpty() || !level.getFluidState(support).isEmpty()) {
            return false;
        }
        return !level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                || !level.getBlockState(support).getCollisionShape(level, support).isEmpty();
    }

    /** Same episode cycle as production, with world state and movement callbacks replaceable in pure tests. */
    boolean tickEpisode(long now, boolean inWater, boolean groundedOnDrySupport,
                        BlockPos position, double x, double z,
                        double strategicDistance, Predicate<BlockPos> isLand,
                        Predicate<BlockPos> validLanding, Consumer<BlockPos> requestNavigation,
                        Consumer<BlockPos> applyImpulse) {
        return tickEpisode(now, inWater, groundedOnDrySupport, position, x, z, strategicDistance, isLand,
                validLanding, requestNavigation, applyImpulse, 1);
    }

    /** Testable variant for owners that require stable dry support before completing an episode. */
    boolean tickEpisode(long now, boolean inWater, boolean groundedOnDrySupport,
                        BlockPos position, double x, double z,
                        double strategicDistance, Predicate<BlockPos> isLand,
                        Predicate<BlockPos> validLanding, Consumer<BlockPos> requestNavigation,
                        Consumer<BlockPos> applyImpulse, int drySupportConfirmTicks) {
        return tickEpisode(now, inWater, groundedOnDrySupport, position, x, z, strategicDistance, isLand,
                validLanding, requestNavigation, applyImpulse, null, GUARD_MIN_GROUND_DY,
                GUARD_MAX_GROUND_DY, drySupportConfirmTicks);
    }

    private boolean tickEpisode(long now, boolean inWater, boolean groundedOnDrySupport,
                                BlockPos position, double x, double z,
                                double strategicDistance, Predicate<BlockPos> isLand,
                                Predicate<BlockPos> validLanding, Consumer<BlockPos> requestNavigation,
                                Consumer<BlockPos> applyImpulse, LivingEntity logEntity,
                                int minGroundDy, int maxGroundDy, int drySupportConfirmTicks) {
        if (!inWater) {
            if (tracking && confirmDrySupport(now, false, groundedOnDrySupport, drySupportConfirmTicks)) {
                lastResetOnDrySupport = true;
                if (active && logEntity instanceof Villager villager) {
                    DevilRpg.LOGGER.info("[GuardWaterEscape] guard={} reached dry ground at {} after {} ticks",
                            villager.getUUID(), position.toShortString(),
                            elapsedTicks(escapeStartedAt, now));
                }
                resetEpisode();
                return false;
            }
            // A guard's escape episode owns movement until dry support is confirmed. Without this
            // hold, the caller immediately resumes its strategic route on the first airborne/dry
            // tick, overwrites the shore WALK_TARGET, and pulls the guard back into the same water.
            // Keep steering to the selected shore while it is active; do not apply another impulse
            // once the entity has left the water.
            if (tracking) {
                if (active && shore != null) {
                    requestNavigation.accept(shore);
                }
                return true;
            }
            return false;
        }
        confirmDrySupport(now, true, false, drySupportConfirmTicks);

        if (!tracking) {
            lastResetOnDrySupport = false;
            drySupportTicks = 0;
            lastDrySupportTick = now;
            tracking = true;
            lastX = x;
            lastZ = z;
            bestMissionDistance = strategicDistance;
        }

        updateProgress(x, z, strategicDistance);
        if (exhausted) {
            return false;
        }

        if (active) {
            escapeTicks++;
            if (stuckTicks >= RESELECT_STUCK_TICKS || escapeTicks >= RECALCULATE_TICKS) {
                requestShore(now, position, x, z, isLand, validLanding, logEntity, minGroundDy, maxGroundDy);
            }
            if (!active || shore == null) {
                return false;
            }
            requestNavigation.accept(shore);
            if (--jumpCooldown <= 0) {
                applyImpulse.accept(shore);
                jumpCooldown = JUMP_INTERVAL_TICKS;
            }
            return true;
        }

        if (now >= nextAttemptAt
                && (idleTicks > STUCK_TICKS_BEFORE_ESCAPE || waterDwellTicks > WATER_DWELL_TICKS)) {
            if (requestShore(now, position, x, z, isLand, validLanding, logEntity, minGroundDy, maxGroundDy) && shore != null) {
                requestNavigation.accept(shore);
                applyImpulse.accept(shore);
                jumpCooldown = JUMP_INTERVAL_TICKS;
                return true;
            }
        }
        return false;
    }

    /**
     * Suspende temporalmente la navegación de escape sin cerrar el episodio.
     * Conserva presupuesto, cooldown y orillas intentadas para que un reinicio del Goal o una prioridad superior
     * no concedan intentos nuevos. El destino activo se descarta porque el propietario pudo cambiar de tarea.
     */
    public void pause() {
        if (!tracking) {
            return;
        }
        active = false;
        shore = null;
        stuckTicks = 0;
        escapeTicks = 0;
        jumpCooldown = 0;
        lastX = Double.NaN;
    }

    /** Reinicio terminal; el episodio normal se reinicia al confirmar soporte sólido y seco. */
    public void cancel() {
        // Production callers cancel only after confirming dry, solid support.
        lastResetOnDrySupport = true;
        resetEpisode();
    }

    /**
     * Counts consecutive game ticks on dry, solid support. Multiple Goal/Controller checks in one tick
     * count only once; returning to water or losing support clears the confirmation window.
     */
    public boolean confirmDrySupport(long now, boolean inWater, boolean groundedOnDrySupport,
                                     int requiredTicks) {
        if (!tracking) {
            drySupportTicks = 0;
            lastDrySupportTick = now;
            return false;
        }
        if (inWater) {
            // Re-entry into water always starts/continues the same episode; no grace period applies.
            drySupportTicks = 0;
            lastDrySupportTick = now;
            return false;
        }
        if (!groundedOnDrySupport) {
            // Walking over uneven dry terrain can briefly lift the entity off the ground. Preserve the
            // accumulated grounded observations across a small gap, but never indefinitely.
            if (lastDrySupportTick != Long.MIN_VALUE
                    && now - lastDrySupportTick > GUARD_DRY_SUPPORT_GAP_TOLERANCE_TICKS) {
                drySupportTicks = 0;
                lastDrySupportTick = Long.MIN_VALUE;
            }
            return false;
        }
        if (lastDrySupportTick != now) {
            drySupportTicks = lastDrySupportTick != Long.MIN_VALUE
                    && now - lastDrySupportTick <= GUARD_DRY_SUPPORT_GAP_TOLERANCE_TICKS + 1L
                    ? drySupportTicks + 1 : 1;
            lastDrySupportTick = now;
        }
        return drySupportTicks >= Math.max(1, requiredTicks);
    }

    /** El Goal debe permanecer activo mientras el episodio siga vigente y el propietario continúe en agua. */
    public boolean shouldKeepOwnerActive(boolean inWater) {
        return shouldKeepOwnerActive(inWater, tracking, exhausted);
    }

    static boolean shouldKeepOwnerActive(boolean inWater, boolean tracking, boolean exhausted) {
        return inWater && tracking && !exhausted;
    }

    public boolean isActive() {
        return active;
    }

    public boolean isTracking() {
        return tracking;
    }

    /** Exact evidence for the most recent episode reset; remains stable until a new episode starts. */
    boolean wasLastResetOnDrySupport() {
        return lastResetOnDrySupport;
    }

    public int stuckTicks() {
        return stuckTicks;
    }

    public BlockPos shore() {
        return shore;
    }

    public int attempts() {
        return budget.intentos();
    }

    public boolean isExhausted() {
        return exhausted;
    }

    EpisodeSnapshot episodeSnapshot() {
        return new EpisodeSnapshot(tracking, active, exhausted, budget.intentos(), nextAttemptAt,
                Set.copyOf(attemptedShores), waterDwellTicks, shore, idleTicks, stuckTicks, escapeTicks,
                escapeStartedAt, jumpCooldown, lastX, lastZ, bestMissionDistance);
    }

    record EpisodeSnapshot(boolean tracking, boolean active, boolean exhausted, int budgetAttempts,
                           long nextAttemptAt, Set<BlockPos> attemptedShores, int waterDwellTicks,
                           BlockPos shore, int idleTicks, int stuckTicks, int escapeTicks,
                           long escapeStartedAt, int jumpCooldown, double lastX, double lastZ,
                           double bestMissionDistance) {}

    private void updateProgress(double x, double z, double strategicDistance) {
        double dx = x - lastX;
        double dz = z - lastZ;
        if (Double.isNaN(lastX) || dx * dx + dz * dz > 0.01D) {
            lastX = x;
            lastZ = z;
            idleTicks = 0;
            stuckTicks = 0;
        } else {
            idleTicks++;
            if (active) {
                stuckTicks++;
            }
        }

        waterDwellTicks++;
        if (strategicDistance < bestMissionDistance - 4.0D) {
            bestMissionDistance = strategicDistance;
            waterDwellTicks = 0;
        }
    }

    private boolean requestShore(long now, BlockPos origin, double x, double z, Predicate<BlockPos> isLand,
                                 Predicate<BlockPos> validLanding, LivingEntity logEntity,
                                 int minGroundDy, int maxGroundDy) {
        active = false;
        shore = null;
        if (!budget.intentar()) {
            exhausted = true;
            if (logEntity instanceof Villager villager) {
                DevilRpg.LOGGER.warn("[GuardWaterEscape] guard={} exhausted attempts={}/{}; terrain fallback may run",
                        villager.getUUID(), budget.intentos(), budget.maxIntentos());
            }
            return false;
        }

        BlockPos candidate = findNearestShore(origin, MAX_RADIUS,
                minGroundDy, maxGroundDy, attemptedShores,
                isLand, validLanding);
        if (candidate == null) {
            nextAttemptAt = now + RECALCULATE_TICKS;
            if (budget.agotado()) {
                exhausted = true;
            }
            if (logEntity instanceof Villager villager) {
                DevilRpg.LOGGER.warn("[GuardWaterEscape] guard={} no safe shore found attempt={}/{}",
                        villager.getUUID(), budget.intentos(), budget.maxIntentos());
            }
            return false;
        }

        shore = candidate.immutable();
        attemptedShores.add(shore);
        active = true;
        stuckTicks = 0;
        escapeTicks = 0;
        escapeStartedAt = now;
        jumpCooldown = 0;
        lastX = x;
        lastZ = z;
        nextAttemptAt = now + RECALCULATE_TICKS;
        if (logEntity instanceof Villager villager) {
            DevilRpg.LOGGER.info("[GuardWaterEscape] guard={} selected shore={} attempt={}/{}",
                    villager.getUUID(), shore.toShortString(), budget.intentos(), budget.maxIntentos());
        }
        return true;
    }

    static long elapsedTicks(long startedAt, long now) {
        return Math.max(0L, now - startedAt);
    }

    private static double missionDistance(LivingEntity entity, BlockPos target) {
        return target == null ? Double.MAX_VALUE
                : entity.distanceToSqr(target.getX() + 0.5D, target.getY() + 0.5D, target.getZ() + 0.5D);
    }

    private void resetEpisode() {
        tracking = false;
        active = false;
        exhausted = false;
        shore = null;
        idleTicks = 0;
        waterDwellTicks = 0;
        stuckTicks = 0;
        escapeTicks = 0;
        escapeStartedAt = 0L;
        jumpCooldown = 0;
        nextAttemptAt = 0L;
        lastX = Double.NaN;
        lastZ = 0.0D;
        bestMissionDistance = Double.MAX_VALUE;
        drySupportTicks = 0;
        lastDrySupportTick = Long.MIN_VALUE;
        attemptedShores.clear();
        budget.reiniciar();
    }

    /**
     * Búsqueda en espiral compartida. Se inyectan las reglas de suelo y de rellano para que cada
     * entidad conserve sus invariantes físicos y de protección.
     */
    public static BlockPos findNearestShore(BlockPos origin, int radius, Set<BlockPos> attempted,
                                             Predicate<BlockPos> isLand,
                                             Predicate<BlockPos> validLanding) {
        // Compatibilidad exacta con el rango vertical histórico de EscapeWaterGoal.
        return findNearestShore(origin, radius, -1, 0, attempted, isLand, validLanding);
    }

    public static BlockPos findNearestShore(BlockPos origin, int radius, int minGroundDy, int maxGroundDy,
                                             Set<BlockPos> attempted, Predicate<BlockPos> isLand,
                                             Predicate<BlockPos> validLanding) {
        for (int r = 0; r <= radius; r++) {
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    if (Math.abs(x) != r && Math.abs(z) != r) {
                        continue;
                    }
                    for (int dy = minGroundDy; dy <= maxGroundDy; dy++) {
                        BlockPos ground = new BlockPos(origin.getX() + x, origin.getY() + dy,
                                origin.getZ() + z);
                        if (!isLand.test(ground)) {
                            continue;
                        }
                        BlockPos feet = ground.above();
                        if (!attempted.contains(feet) && validLanding.test(feet)) {
                            return feet.immutable();
                        }
                    }
                }
            }
        }
        return null;
    }

    /** Impulso físico compartido; no teletransporta ni sustituye el adaptador de navegación. */
    public static void applyShoreImpulse(LivingEntity entity, BlockPos shore) {
        BlockPos current = entity.blockPosition();
        int sx = Integer.signum(shore.getX() - current.getX());
        int sz = Integer.signum(shore.getZ() - current.getZ());
        entity.setDeltaMovement(sx * 0.4D, 0.5D, sz * 0.4D);
    }
}
