package com.chipoodle.devilrpg.guard;

import com.chipoodle.devilrpg.entity.goal.GuardArcherRangePolicy;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Independent combat goal for retained village guards (swordsman with sword + shield, archer with
 * bow + arrows). It uses only the guard's own Brain/navigation and the monster around it: no
 * VillageManager, VillageGenerator, warehouse, barracks, wall, gate or LairManager is consulted.
 * Enemy awareness is 16 blocks (the historical RADIO_COMBATE) and the guard drops a chase once the
 * monster leaves 24 blocks, so it cannot be pulled indefinitely away from where it was found.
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

    private final Villager villager;
    @Nullable
    private Monster enemy;
    private int scanTicks;
    private int swordCooldown;
    private int bowCooldown;
    private int bowDrawTicks;
    private boolean drawingBow;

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
    }

    @Override
    public void stop() {
        lowerShield();
        lowerBow();
        GuardNavigation.stop(villager);
        enemy = null;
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
            }
        }
        if (enemy != null && (!enemy.isAlive() || enemy.isRemoved()
                || villager.distanceToSqr(enemy) > ENGAGE_LEASH_SQR)) {
            enemy = null;
        }
        if (enemy == null) {
            lowerShield();
            lowerBow();
            GuardNavigation.stop(villager);
            return;
        }
        villager.getLookControl().setLookAt(enemy, 30.0F, 30.0F);
        if (GuardIdentity.tipoDe(villager) == GuardIdentity.ARQUERO) {
            fightArcher(level);
        } else {
            fightSword(level);
        }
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
}
