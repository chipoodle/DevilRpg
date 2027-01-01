package com.chipoodle.devilrpg.guard;

import com.chipoodle.devilrpg.entity.goal.GuardArcherRangePolicy;
import com.chipoodle.devilrpg.guard.companion.CompanionFollowPolicy;
import com.chipoodle.devilrpg.guard.companion.CompanionFollowService;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/**
 * Independent combat goal for retained village guards (swordsman with sword + shield, archer with
 * bow + arrows). It uses only the guard's own Brain/navigation and the monster around it: no
 * VillageManager, VillageGenerator, warehouse, barracks, wall, gate or LairManager is consulted.
 * Enemy awareness is 16 blocks (the historical RADIO_COMBATE) and the guard drops a chase once the
 * monster leaves 24 blocks, so it cannot be pulled indefinitely away from where it was found.
 * When no enemy is present the same goal owns a small patrol around the guard's persistent home:
 * it idles, walks to reachable cells on its own feet level, and returns home if displaced. Keeping
 * idle and combat in a single goal guarantees that movement has one owner and combat always wins.
 */
public final class GuardCombatGoal extends Goal {
    private static final double AWARENESS = 16.0D;
    private static final double ENGAGE_LEASH_SQR = 24.0D * 24.0D;
    private static final double SWORD_REACH = 2.8D;
    private static final float SPEED = 0.6F;
    private static final int SCAN_TICKS = 10;
    private static final int SWORD_COOLDOWN = 20;
    private static final int BOW_DRAW_TICKS = 10;
    private static final int BOW_COOLDOWN = 20;
    private static final float ARROW_SPEED = 1.6F;
    private static final float ARROW_DISPERSION = 6.0F;
    private static final float ARROW_DAMAGE = 4.0F;
    private static final int PATROL_RADIUS = 10;
    private static final int PATROL_IDLE_MIN_TICKS = 30;
    private static final int PATROL_IDLE_MAX_TICKS = 90;
    private static final int PATROL_WALK_TIMEOUT = 200;
    private static final double PATROL_MIN_TARGET_SQR = 4.0D;
    private static final double PATROL_ARRIVE_SQR = 1.5D * 1.5D;
    private static final double PATROL_LEASH = 14.0D;
    private static final float PATROL_SPEED = 0.45F;

    private enum PatrolState {
        IDLE,
        WALK,
        RETURN
    }

    private final Villager villager;
    @Nullable
    private Monster enemy;
    private int scanTicks;
    private int swordCooldown;
    private int bowCooldown;
    private int bowDrawTicks;
    private boolean drawingBow;
    @Nullable
    private BlockPos patrolHome;
    @Nullable
    private BlockPos patrolTarget;
    private PatrolState patrolState = PatrolState.IDLE;
    private int patrolTicks;
    private boolean patrolInitialized;

    public GuardCombatGoal(Villager villager) {
        this.villager = villager;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return !villager.isBaby() && GuardIdentity.esGuardia(villager)
                && villager.level() instanceof ServerLevel;
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        scanTicks = 0;
        swordCooldown = 0;
        bowCooldown = 0;
        bowDrawTicks = 0;
        drawingBow = false;
        patrolInitialized = false;
        patrolHome = null;
        patrolTarget = null;
        patrolState = PatrolState.IDLE;
        patrolTicks = 0;
    }

    @Override
    public void stop() {
        lowerShield();
        lowerBow();
        GuardNavigation.stop(villager);
        enemy = null;
        patrolInitialized = false;
        patrolTarget = null;
        patrolHome = null;
        patrolState = PatrolState.IDLE;
        patrolTicks = 0;
    }

    @Override
    public void tick() {
        if (!(villager.level() instanceof ServerLevel level)) {
            return;
        }
        GuardNavigation.calm(villager);
        // Vanilla trade-display and other villager behaviours may clear the held item; a guard
        // restores its own baseline kit before acting (existing gear is never downgraded).
        GuardLoadout.ensureBaseline(villager);
        if (--scanTicks <= 0) {
            scanTicks = SCAN_TICKS;
            Monster previous = enemy;
            enemy = findEnemy(level);
            if (enemy != previous) {
                swordCooldown = 0;
                lowerBow();
                // A new enemy interrupts any walk; when combat ends the guard idles briefly and
                // then chooses a fresh patrol target from wherever it is standing.
                patrolTarget = null;
                patrolState = PatrolState.IDLE;
                patrolTicks = idleTicks();
            }
        }
        if (enemy != null && (!enemy.isAlive() || enemy.isRemoved()
                || villager.distanceToSqr(enemy) > ENGAGE_LEASH_SQR)) {
            enemy = null;
        }
        if (enemy == null) {
            lowerShield();
            lowerBow();
            // Fase 3 (design 6.2/6.3): a recruited companion follows its owner instead of
            // patrolling its original post. Combat above always wins; when no enemy exists the
            // follow policy owns movement for companions, and garrison guards keep patrolling.
            if (companionFollowTick(level)) {
                return;
            }
            patrolTick(level);
            return;
        }
        villager.getLookControl().setLookAt(enemy, 30.0F, 30.0F);
        if (GuardIdentity.tipoDe(villager) == GuardIdentity.ARQUERO) {
            fightArcher(level);
        } else {
            fightSword(level);
        }
    }

    /**
     * Fase 3 (design 6.2/6.3): single movement authority for recruited companions while no enemy
     * is present. Resolves the companion facts from the server registry and applies the pure
     * {@link CompanionFollowPolicy}: walk toward the owner when far, stop when close or leashed
     * out, and wait in place when the owner is offline, dead, or in another dimension (dimension
     * relocation is owned exclusively by {@code CompanionTravelService}, section 11.3).
     *
     * @return true when this guard is a companion and follow was applied (the patrol must not
     *         run); false for garrison guards or when the registry is unavailable.
     */
    private boolean companionFollowTick(ServerLevel level) {
        MinecraftServer server = level.getServer();
        if (server == null) {
            return false;
        }
        CompanionFollowService.FollowFacts facts = CompanionFollowService.resolve(server, villager);
        if (!facts.hasCompanion()) {
            return false;
        }
        ServerPlayer owner = facts.owner();
        if (owner == null) {
            // Owner offline or unavailable: wait in place (policy rule 1); no chunk forcing.
            GuardNavigation.stop(villager);
            return true;
        }
        CompanionFollowPolicy.Action action = facts.decideAction(
                level.dimension(), villager.blockPosition(), owner.blockPosition());
        switch (action) {
            case WALK_TO_OWNER -> {
                GuardNavigation.walkTo(villager, owner.blockPosition(),
                        CompanionFollowPolicy.FOLLOW_SPEED);
                villager.getLookControl().setLookAt(owner, 30.0F, 30.0F);
            }
            case STOP, IDLE -> GuardNavigation.stop(villager);
        }
        return true;
    }

    @Nullable
    private Monster findEnemy(ServerLevel level) {
        Monster best = null;
        double bestDistance = AWARENESS * AWARENESS;
        for (Monster candidate : level.getEntitiesOfClass(Monster.class,
                villager.getBoundingBox().inflate(AWARENESS))) {
            if (candidate == null || !candidate.isAlive() || candidate.isRemoved()) {
                continue;
            }
            double distance = villager.distanceToSqr(candidate);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = candidate;
            }
        }
        return best;
    }

    private void fightSword(ServerLevel level) {
        Monster target = enemy;
        if (target == null) {
            return;
        }
        lowerBow();
        raiseShield();
        GuardNavigation.walkTo(villager, target.blockPosition(), SPEED);
        if (horizontalDistance(target) > SWORD_REACH) {
            return;
        }
        if (swordCooldown > 0) {
            swordCooldown--;
            return;
        }
        swordCooldown = SWORD_COOLDOWN;
        villager.swing(InteractionHand.MAIN_HAND);
        hitWithSword(level, target);
        level.playSound(null, villager.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.HOSTILE, 0.5F, 1.2F);
    }

    private void hitWithSword(ServerLevel level, Monster target) {
        ItemStack weapon = villager.getMainHandItem();
        DamageSource source = level.damageSources().mobAttack(villager);
        float base = (float) Math.max(4.0D, GuardProgression.damage(villager));
        float damage = EnchantmentHelper.modifyDamage(level, weapon, target, source, base);
        boolean hit = target.hurt(source, damage);
        level.playSound(null, villager.blockPosition(),
                hit ? SoundEvents.PLAYER_ATTACK_STRONG : SoundEvents.PLAYER_ATTACK_WEAK,
                SoundSource.HOSTILE, hit ? 0.9F : 0.6F, hit ? 1.0F : 1.2F);
        EnchantmentHelper.doPostAttackEffectsWithItemSource(level, target, source, weapon);
        double dx = Math.sin(Math.toRadians(villager.getYRot()));
        double dz = -Math.cos(Math.toRadians(villager.getYRot()));
        target.knockback(0.4D, -dx, -dz);
    }

    private void fightArcher(ServerLevel level) {
        Monster target = enemy;
        if (target == null) {
            return;
        }
        lowerShield();
        if (GuardLoadout.countArrows(villager) <= 0) {
            lowerBow();
            GuardNavigation.stop(villager);
            return;
        }
        GuardArcherRangePolicy.Action action =
                GuardArcherRangePolicy.actionForDistance(horizontalDistance(target));
        if (action == GuardArcherRangePolicy.Action.RETREAT) {
            lowerBow();
            GuardNavigation.walkTo(villager, retreatPoint(target), SPEED);
            return;
        }
        if (action == GuardArcherRangePolicy.Action.APPROACH) {
            lowerBow();
            GuardNavigation.walkTo(villager, target.blockPosition(), SPEED);
            return;
        }
        GuardNavigation.stop(villager);
        if (bowCooldown > 0) {
            bowCooldown--;
            lowerBow();
            return;
        }
        if (!drawingBow) {
            drawingBow = true;
            bowDrawTicks = 0;
            if (!villager.isUsingItem()) {
                villager.startUsingItem(InteractionHand.MAIN_HAND);
            }
        }
        bowDrawTicks++;
        if (bowDrawTicks < BOW_DRAW_TICKS) {
            return;
        }
        drawingBow = false;
        bowDrawTicks = 0;
        if (villager.isUsingItem()) {
            villager.stopUsingItem();
        }
        shootArrow(level, target);
        bowCooldown = BOW_COOLDOWN;
    }

    private BlockPos retreatPoint(Monster target) {
        double dx = villager.getX() - target.getX();
        double dz = villager.getZ() - target.getZ();
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < 1.0E-4D) {
            return villager.blockPosition();
        }
        double step = GuardArcherRangePolicy.RETREAT_STEP;
        return BlockPos.containing(villager.getX() + dx / length * step,
                villager.getY(), villager.getZ() + dz / length * step);
    }

    private void shootArrow(ServerLevel level, Monster target) {
        if (!GuardLoadout.consumeArrow(villager)) {
            return;
        }
        Arrow arrow = new Arrow(level, villager, new ItemStack(Items.ARROW), null);
        double dx = target.getX() - villager.getX();
        double dy = target.getEyeY() - arrow.getY();
        double dz = target.getZ() - villager.getZ();
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        arrow.shoot(dx, dy + horizontal * 0.2D, dz, ARROW_SPEED, ARROW_DISPERSION);
        arrow.setBaseDamage(Math.max(ARROW_DAMAGE, GuardProgression.damage(villager)));
        level.addFreshEntity(arrow);
        level.playSound(null, villager.blockPosition(), SoundEvents.ARROW_SHOOT,
                SoundSource.HOSTILE, 0.8F, 1.0F);
    }

    private double horizontalDistance(Monster target) {
        double dx = target.getX() - villager.getX();
        double dz = target.getZ() - villager.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    private void raiseShield() {
        if (GuardIdentity.tipoDe(villager) == GuardIdentity.ARQUERO
                || !villager.getOffhandItem().is(Items.SHIELD)) {
            return;
        }
        if (!villager.isBlocking()) {
            villager.startUsingItem(InteractionHand.OFF_HAND);
        }
    }

    private void lowerShield() {
        if (villager.isBlocking() && !drawingBow) {
            villager.stopUsingItem();
        }
    }

    private void lowerBow() {
        if (drawingBow || (villager.isUsingItem() && villager.getUseItem().is(Items.BOW))) {
            villager.stopUsingItem();
        }
        drawingBow = false;
        bowDrawTicks = 0;
    }

    /**
     * Idle/patrol behaviour used only while {@link #enemy} is null. The guard idles for a short
     * random pause, walks to a reachable cell on its own feet level around home, then pauses again.
     * If it is displaced from its home level or dragged too far it walks back to the persisted home
     * first; an unreachable home falls back to patrolling around the current position.
     */
    private void patrolTick(ServerLevel level) {
        if (!patrolInitialized) {
            patrolHome = GuardPatrolHome.ensureHome(villager);
            patrolInitialized = true;
            patrolState = PatrolState.IDLE;
            patrolTarget = null;
            patrolTicks = idleTicks();
        }
        if (patrolHome == null) {
            GuardNavigation.stop(villager);
            return;
        }
        BlockPos current = villager.blockPosition();
        boolean wrongLevel = Math.abs(current.getY() - patrolHome.getY()) > 1;
        double homeDistance = horizontalDistanceSqr(current, patrolHome);
        if (patrolState == PatrolState.RETURN) {
            if (!wrongLevel && homeDistance <= PATROL_ARRIVE_SQR) {
                becomeIdle(idleTicks());
                return;
            }
            if (--patrolTicks <= 0) {
                // Home cannot be reached from here (for example the guard was knocked off the
                // rampart): patrol around the current position instead of freezing forever.
                patrolHome = current;
                patrolState = PatrolState.IDLE;
                patrolTarget = null;
                patrolTicks = PATROL_IDLE_MIN_TICKS;
                GuardNavigation.stop(villager);
                return;
            }
            GuardNavigation.walkTo(villager, patrolHome, PATROL_SPEED + 0.05F);
            return;
        }
        if (wrongLevel || homeDistance > PATROL_LEASH * PATROL_LEASH) {
            patrolTarget = patrolHome;
            patrolState = PatrolState.RETURN;
            patrolTicks = PATROL_WALK_TIMEOUT;
            GuardNavigation.walkTo(villager, patrolHome, PATROL_SPEED + 0.05F);
            return;
        }
        switch (patrolState) {
            case WALK -> {
                if (patrolTarget == null || --patrolTicks <= 0
                        || guardReached(patrolTarget) || !patrolCellWalkable(level, patrolTarget)
                        || (patrolTicks < PATROL_WALK_TIMEOUT - 60
                        && villager.getNavigation().isDone())) {
                    becomeIdle(idleTicks());
                    return;
                }
                GuardNavigation.walkTo(villager, patrolTarget, PATROL_SPEED);
            }
            case IDLE -> {
                GuardNavigation.stop(villager);
                if (--patrolTicks <= 0) {
                    choosePatrolTarget(level, current);
                } else if (patrolTicks % 30 == 0) {
                    idleLook(current);
                }
            }
            default -> becomeIdle(idleTicks());
        }
    }

    private void choosePatrolTarget(ServerLevel level, BlockPos current) {
        if (patrolHome == null || Math.abs(current.getY() - patrolHome.getY()) > 1) {
            becomeIdle(idleTicks());
            return;
        }
        List<BlockPos> candidates = GuardPatrolPlanner.reachableTargets(current, PATROL_RADIUS,
                pos -> pos.getY() == current.getY()
                        && horizontalDistanceSqr(pos, patrolHome)
                        <= (PATROL_RADIUS + 2.0D) * (PATROL_RADIUS + 2.0D)
                        && patrolCellWalkable(level, pos));
        List<BlockPos> targets = new ArrayList<>();
        for (BlockPos candidate : candidates) {
            if (candidate.distSqr(current) >= PATROL_MIN_TARGET_SQR) {
                targets.add(candidate);
            }
        }
        if (targets.isEmpty()) {
            becomeIdle(idleTicks());
            return;
        }
        BlockPos choice = targets.get(villager.getRandom().nextInt(targets.size()));
        if (choice.equals(patrolTarget) && targets.size() > 1) {
            int index = villager.getRandom().nextInt(targets.size() - 1);
            if (index >= targets.indexOf(choice)) {
                index++;
            }
            choice = targets.get(index);
        }
        patrolTarget = choice;
        patrolState = PatrolState.WALK;
        patrolTicks = PATROL_WALK_TIMEOUT;
        GuardNavigation.walkTo(villager, choice, PATROL_SPEED);
    }

    private void becomeIdle(int ticks) {
        patrolState = PatrolState.IDLE;
        patrolTarget = null;
        patrolTicks = Math.max(1, ticks);
        GuardNavigation.stop(villager);
    }

    private int idleTicks() {
        return PATROL_IDLE_MIN_TICKS
                + villager.getRandom().nextInt(PATROL_IDLE_MAX_TICKS - PATROL_IDLE_MIN_TICKS + 1);
    }

    private boolean guardReached(BlockPos target) {
        double dx = villager.getX() - (target.getX() + 0.5D);
        double dz = villager.getZ() - (target.getZ() + 0.5D);
        return dx * dx + dz * dz <= PATROL_ARRIVE_SQR
                && Math.abs(villager.getY() - target.getY()) < 1.0D;
    }

    private boolean patrolCellWalkable(ServerLevel level, BlockPos feet) {
        if (!level.isLoaded(feet)) {
            return false;
        }
        BlockPos below = feet.below();
        BlockPos head = feet.above();
        if (!level.isLoaded(below) || !level.isLoaded(head)) {
            return false;
        }
        BlockState support = level.getBlockState(below);
        return support.blocksMotion() && support.getFluidState().isEmpty()
                && passable(level, feet) && passable(level, head);
    }

    private boolean passable(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getFluidState().isEmpty()
                && state.getCollisionShape(level, pos, CollisionContext.empty()).isEmpty();
    }

    private void idleLook(BlockPos current) {
        double angle = villager.getRandom().nextDouble() * Math.PI * 2.0D;
        villager.getLookControl().setLookAt(
                current.getX() + 0.5D + Math.cos(angle) * 6.0D,
                villager.getEyeY(),
                current.getZ() + 0.5D + Math.sin(angle) * 6.0D,
                30.0F, 30.0F);
    }

    private static double horizontalDistanceSqr(BlockPos a, BlockPos b) {
        double dx = a.getX() - b.getX();
        double dz = a.getZ() - b.getZ();
        return dx * dx + dz * dz;
    }
}
