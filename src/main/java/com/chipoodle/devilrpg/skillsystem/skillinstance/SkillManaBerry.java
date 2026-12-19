package com.chipoodle.devilrpg.skillsystem.skillinstance;

import com.chipoodle.devilrpg.block.ManaBerryBushBlock;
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

public class SkillManaBerry extends AbstractSkillSeedsInInventoryExecutor {

    public SkillManaBerry(PlayerSkillCapabilityImplementation parentCapability) {
        super(parentCapability);
    }

    @Override
    public SkillEnum getSkillEnum() {
        return SkillEnum.MANA_BERRY;
    }

    @Override
    public boolean arePreconditionsMetBeforeConsumingResource(Player player) {
        boolean hasSeeds = super.arePreconditionsMetBeforeConsumingResource(player);
        Vec3 playerLookVector = player.getLookAngle();
        Direction nearestDirection = Direction.getNearest(playerLookVector.x, 0, playerLookVector.z);
        BlockPos playerBlockPos = player.blockPosition();
        BlockPos basePos = playerBlockPos.relative(nearestDirection);
        BlockPos newBlockpos = PlantPlacementPolicy.resolvePlantingTarget(player.level(), basePos);
        if (newBlockpos == null) {
            return false;
        }
        BlockState belowBlockstate = player.level().getBlockState(newBlockpos.below());
        boolean canPlace = player.level().isEmptyBlock(newBlockpos) && PlantSoilPolicy.canPlantOn(belowBlockstate);

        return isCooldownReady(player) && canPlace && hasSeeds;
    }

    @Override
    public void execute(Level levelIn, Player player, HashMap<String, String> parameters) {
        if (isCooldownReady(player)) {
            if (!levelIn.isClientSide) {
                PlayerSkillCapabilityInterface skillCap = IGenericCapability.getUnwrappedPlayerCapability(player, PlayerSkillCapability.INSTANCE);
                setVine(levelIn, player, skillCap);
                applyCooldown(player, 20);
            }
        }
    }

    private void setVine(Level level, Player playerIn, PlayerSkillCapabilityInterface skillCap) {
        ManaBerryBushBlock createdBlock = ModBlocks.MANA_BERRY_BUSH_BLOCK.get();
        Vec3 playerLookVector = playerIn.getLookAngle();
        Direction nearestDirection = Direction.getNearest(playerLookVector.x, 0, playerLookVector.z);
        BlockPos playerBlockPos = playerIn.blockPosition();
        BlockPos basePos = playerBlockPos.relative(nearestDirection);
        BlockPos newBlockpos = PlantPlacementPolicy.resolvePlantingTarget(level, basePos);
        if (newBlockpos == null) {
            return;
        }
        BlockState belowBlockstate = level.getBlockState(newBlockpos.below());
        if (level.isEmptyBlock(newBlockpos) && PlantSoilPolicy.canPlantOn(belowBlockstate)) {
            // Consumir una semilla del inventario
            consumeSeed(playerIn);

            int skillPoints = skillCap.getSkillsPoints(SkillEnum.MANA_BERRY);
            // La propiedad LEVEL va de 0 a 30; clampeamos para no lanzar IllegalArgumentException.
            int clampedLevel = Mth.clamp(skillPoints, 0, 30);
            level
                    .setBlockAndUpdate(
                            newBlockpos,
                            createdBlock.defaultBlockState()
                                    //.setValue(SoulVineBlock.AGE, 1)
                                    //.setValue(SoulVineBlock.DIRECTIONS, nearestDirection)
                                    .setValue(ManaBerryBushBlock.LEVEL, clampedLevel)
                            //.setValue(SoulVineBlock.HAS_CHILDREN, false)
                    );

        }
    }
}
