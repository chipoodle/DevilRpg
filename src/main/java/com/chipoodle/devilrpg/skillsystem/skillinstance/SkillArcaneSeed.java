package com.chipoodle.devilrpg.skillsystem.skillinstance;

import com.chipoodle.devilrpg.block.ArcaneSeedPlantBlock;
import com.chipoodle.devilrpg.block.PlantPlacementPolicy;
import com.chipoodle.devilrpg.block.PlantSoilPolicy;
import com.chipoodle.devilrpg.capability.IGenericCapability;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapability;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapabilityImplementation;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapabilityInterface;
import com.chipoodle.devilrpg.init.ModBlocks;
import com.chipoodle.devilrpg.skillsystem.AbstractSkillSeedsInInventoryExecutor;
import com.chipoodle.devilrpg.util.SkillEnum;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;

/**
 * Mana Berry's planting mechanic, producing non-plantable Arcane Seeds instead of berries.
 * It can be planted using Arcane Seeds (preferred) or ordinary seeds as fallback, so the producer
 * can use its own output to grow more Arcane Seeds.
 */
public class SkillArcaneSeed extends AbstractSkillSeedsInInventoryExecutor {
    public SkillArcaneSeed(PlayerSkillCapabilityImplementation parentCapability) {
        super(parentCapability);
    }

    @Override
    public SkillEnum getSkillEnum() {
        return SkillEnum.ARCANE_SEED;
    }

    @Override
    public boolean arePreconditionsMetBeforeConsumingResource(Player player) {
        boolean hasSeeds = super.arePreconditionsMetBeforeConsumingResource(player);
        Vec3 look = player.getLookAngle();
        Direction nearestDirection = Direction.getNearest(look.x, 0, look.z);
        BlockPos basePos = player.blockPosition().relative(nearestDirection);
        BlockPos target = PlantPlacementPolicy.resolvePlantingTarget(player.level(), basePos);
        if (target == null) {
            return false;
        }
        BlockState below = player.level().getBlockState(target.below());
        boolean canPlace = player.level().isEmptyBlock(target) && PlantSoilPolicy.canPlantOn(below);
        return isCooldownReady(player) && canPlace && hasSeeds;
    }

    @Override
    public void execute(Level level, Player player, HashMap<String, String> parameters) {
        if (!isCooldownReady(player) || level.isClientSide) {
            return;
        }

        PlayerSkillCapabilityInterface skillCap =
                IGenericCapability.getUnwrappedPlayerCapability(player, PlayerSkillCapability.INSTANCE);
        placePlant(level, player, skillCap);
        applyCooldown(player, 20);
    }

    private void placePlant(Level level, Player player, PlayerSkillCapabilityInterface skillCap) {
        Vec3 look = player.getLookAngle();
        Direction direction = Direction.getNearest(look.x, 0, look.z);
        BlockPos basePos = player.blockPosition().relative(direction);
        BlockPos target = PlantPlacementPolicy.resolvePlantingTarget(level, basePos);
        if (target == null) {
            return;
        }
        BlockState below = level.getBlockState(target.below());

        if (!level.isEmptyBlock(target) || !PlantSoilPolicy.canPlantOn(below)) {
            return;
        }

        consumeSeed(player);

        int skillLevel = Mth.clamp(skillCap.getSkillsPoints(SkillEnum.ARCANE_SEED), 0, 30);
        level.setBlockAndUpdate(target,
                ModBlocks.ARCANE_SEED_PLANT_BLOCK.get().defaultBlockState()
                        .setValue(ArcaneSeedPlantBlock.LEVEL, skillLevel));
    }
}
