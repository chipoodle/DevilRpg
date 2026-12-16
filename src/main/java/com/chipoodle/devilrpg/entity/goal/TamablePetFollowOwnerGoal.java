package com.chipoodle.devilrpg.entity.goal;

import com.chipoodle.devilrpg.entity.ITamableEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

import java.util.EnumSet;

public class TamablePetFollowOwnerGoal extends Goal {
    private final ITamableEntity tamable;
    private final LevelReader level;
    private final double speedModifier;
    private final PathNavigation navigation;
    private final float stopDistance;
    private final float startDistance;
    private final boolean canFly;
    private LivingEntity owner;
    private int timeToRecalcPath;
    private float oldWaterCost;

    public TamablePetFollowOwnerGoal(ITamableEntity p_i225711_1_, double p_i225711_2_, float p_i225711_4_, float p_i225711_5_, boolean p_i225711_6_) {
        this.tamable = p_i225711_1_;
        this.level = p_i225711_1_.level();
        this.speedModifier = p_i225711_2_;
        this.navigation = p_i225711_1_.getNavigation();
        this.startDistance = p_i225711_4_;
        this.stopDistance = p_i225711_5_;
        this.canFly = p_i225711_6_;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        if (!(p_i225711_1_.getNavigation() instanceof GroundPathNavigation) && !(p_i225711_1_.getNavigation() instanceof FlyingPathNavigation)) {
            throw new IllegalArgumentException("Unsupported mob type for FollowOwnerGoal");
        }
    }

    public boolean canUse() {
        LivingEntity livingentity = this.tamable.getOwner();
        if (livingentity == null) {
            return false;
        } else if (livingentity.isSpectator()) {
            return false;
        } else if (this.tamable.isOrderedToSit()) {
            return false;
        } else if (this.tamable.distanceToSqr(livingentity) < (double) (this.startDistance * this.startDistance)) {
            return false;
        } else {
            this.owner = livingentity;
            return true;
        }
    }

    public boolean canContinueToUse() {
        if (this.navigation.isDone()) {
            return false;
        } else if (this.tamable.isOrderedToSit()) {
            return false;
        } else {
            return !(this.tamable.distanceToSqr(this.owner) <= (double) (this.stopDistance * this.stopDistance));
        }
    }

    public void start() {
        this.timeToRecalcPath = 0;
        this.oldWaterCost = this.tamable.getPathfindingMalus(PathType.WATER);
        this.tamable.setPathfindingMalus(PathType.WATER, 0.0F);
    }

    public void stop() {
        this.owner = null;
        this.navigation.stop();
        this.tamable.setPathfindingMalus(PathType.WATER, this.oldWaterCost);
    }

    public void tick() {
        this.tamable.getLookControl().setLookAt(this.owner, 10.0F, (float) this.tamable.getMaxHeadXRot());
        if (--this.timeToRecalcPath <= 0) {
            this.timeToRecalcPath = 10;
            if (!this.tamable.isLeashed() && !this.tamable.isPassenger()) {
                if (this.tamable.distanceToSqr(this.owner) >= 144.0D) {
                    // Si el rescate no encuentra hueco (el oso es grande), seguir intentando
                    // navegar en vez de quedarse quieto y acabar desapareciendo por lejanía.
                    if (!this.teleportToOwner()) {
                        this.navigation.moveTo(this.owner, this.speedModifier);
                    }
                } else {
                    this.navigation.moveTo(this.owner, this.speedModifier);
                }

            }
        }
    }

    private boolean teleportToOwner() {
        BlockPos blockpos = this.owner.blockPosition();

        for (int i = 0; i < 32; ++i) {
            int j = this.randomIntInclusive(-5, 5);
            int k = this.randomIntInclusive(-1, 1);
            int l = this.randomIntInclusive(-5, 5);
            boolean flag = this.maybeTeleportTo(blockpos.getX() + j, blockpos.getY() + k, blockpos.getZ() + l);
            if (flag) {
                return true;
            }
        }
        // Último recurso: la propia columna del dueño (sin la exclusión de 2 bloques), con
        // holgura vertical. Un oso junto al dueño es mejor que un oso abandonado a su suerte.
        for (int dy = 0; dy <= 2; ++dy) {
            if (this.maybeTeleportTo(blockpos.getX(), blockpos.getY() + dy, blockpos.getZ(), true)) {
                return true;
            }
        }
        return false;
    }

    private boolean maybeTeleportTo(int p_226328_1_, int p_226328_2_, int p_226328_3_) {
        return this.maybeTeleportTo(p_226328_1_, p_226328_2_, p_226328_3_, false);
    }

    private boolean maybeTeleportTo(int x, int y, int z, boolean allowNearOwner) {
        if (!allowNearOwner
                && Math.abs((double) x - this.owner.getX()) < 2.0D
                && Math.abs((double) z - this.owner.getZ()) < 2.0D) {
            return false;
        } else if (!this.canTeleportTo(new BlockPos(x, y, z))) {
            return false;
        } else {
            this.tamable.moveTo((double) x + 0.5D, y, (double) z + 0.5D, this.tamable.getYRot(), this.tamable.getXRot());
            this.navigation.stop();
            return true;
        }
    }

    private boolean canTeleportTo(BlockPos p_226329_1_) {
        BlockState blockstate = this.level.getBlockState(p_226329_1_.below());
        if (!this.canFly && blockstate.getBlock() instanceof LeavesBlock) {
            return false;
        } else {
            BlockPos blockpos = p_226329_1_.subtract(this.tamable.blockPosition());
            return this.level.noCollision(this.tamable.getEntity(), this.tamable.getBoundingBox().move(blockpos));
        }
    }

    private int randomIntInclusive(int p_226327_1_, int p_226327_2_) {
        return this.tamable.getRandom().nextInt(p_226327_2_ - p_226327_1_ + 1) + p_226327_1_;
    }
}
