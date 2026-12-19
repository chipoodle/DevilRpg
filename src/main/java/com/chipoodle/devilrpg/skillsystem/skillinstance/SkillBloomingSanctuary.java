package com.chipoodle.devilrpg.skillsystem.skillinstance;

import com.chipoodle.devilrpg.block.BloomingSanctuaryBlock;
import com.chipoodle.devilrpg.block.PlantPlacementPolicy;
import com.chipoodle.devilrpg.block.SoulVineBlock;
import com.chipoodle.devilrpg.blockentity.BloomingSanctuaryBlockEntity;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapabilityImplementation;
import com.chipoodle.devilrpg.init.ModBlocks;
import com.chipoodle.devilrpg.skillsystem.AbstractSkillSeedsInInventoryExecutor;
import com.chipoodle.devilrpg.util.SkillEnum;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;

public class SkillBloomingSanctuary extends AbstractSkillSeedsInInventoryExecutor {

    public SkillBloomingSanctuary(PlayerSkillCapabilityImplementation parentCapability) {
        super(parentCapability);
    }

    @Override
    public SkillEnum getSkillEnum() {
        return SkillEnum.BLOOMING_SANCTUARY;
    }

    @Override
    public boolean arePreconditionsMetBeforeConsumingResource(Player player) {

        BlockPos playerBlockPos = player.blockPosition();
        //BlockState playerBlockState = player.level().getBlockState(playerBlockPos);
        Vec3 playerLookVector = player.getLookAngle();
        Direction nearestDirection = Direction.getNearest(playerLookVector.x, 0, playerLookVector.z);
        //DevilRpg.LOGGER.info("-------->Direction: {}", nearestDirection);
        BlockPos basePos = playerBlockPos.relative(nearestDirection);
        BlockPos newBlockpos = PlantPlacementPolicy.resolvePlantingTarget(player.level(), basePos);

        boolean hasSeeds = super.arePreconditionsMetBeforeConsumingResource(player);

        boolean canPlace = newBlockpos != null
                && (player.level().getBlockState(newBlockpos).canBeReplaced() ||
                player.level().getBlockState(newBlockpos).isAir())
                && SoulVineBlock.hasAtLeasOneSolidNeighbourPerpendicularToGrowDirection(player.level(), newBlockpos, nearestDirection);


        return isCooldownReady(player) && canPlace && hasSeeds;
    }

    @Override
    public void execute(Level levelIn, Player player, HashMap<String, String> parameters) {
        if (isCooldownReady(player)) {
            if (!levelIn.isClientSide) {
                levelIn.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.GRASS_PLACE, SoundSource.BLOCKS, 0.5F, 1.0F);
                createSanctuary(player, parentCapability.getSkillsPoints(SkillEnum.BLOOMING_SANCTUARY));
                applyCooldown(player, 200); // 10 s en supervivencia; en creativo no hay espera
            }
        }
    }

    private void createSanctuary(Player playerIn, int skillPoints) {
        BlockPos playerBlockPos = playerIn.blockPosition();
        BloomingSanctuaryBlock createdBlock = ModBlocks.BLOOMING_SANCTUARY_BLOCK.get();
        Vec3 playerLookVector = playerIn.getLookAngle();
        Direction nearestDirection = Direction.getNearest(playerLookVector.x, 0, playerLookVector.z);
        BlockPos basePos = playerBlockPos.relative(nearestDirection);
        BlockPos newBlockpos = PlantPlacementPolicy.resolvePlantingTarget(playerIn.level(), basePos);
        if (newBlockpos == null) {
            return;
        }

        consumeSeed(playerIn);


        playerIn.level()
                .setBlockAndUpdate(
                        newBlockpos,
                        createdBlock.defaultBlockState()
                                .setValue(BloomingSanctuaryBlock.DIRECTIONS, nearestDirection)
                                .setValue(BloomingSanctuaryBlock.LEVEL, skillPoints)
                                .setValue(BloomingSanctuaryBlock.IS_TOP, false)
                );

        // Establecer el propietario del bloque
        if (playerIn.level().getBlockEntity(newBlockpos) instanceof BloomingSanctuaryBlockEntity blockEntity) {
            blockEntity.setOwnerUUID(playerIn.getUUID());
        }


        BlockState sporeBlossomState = ModBlocks.UPWARD_SPORE_BLOSSOM_BLOCK.get().defaultBlockState();
        BlockPos topBlockPos = newBlockpos.above();
        if (playerIn.level().getBlockState(topBlockPos).getBlock().equals(Blocks.AIR)) {
            playerIn.level()
                    .setBlockAndUpdate(
                            topBlockPos,
                            sporeBlossomState
                    );
        }

    }
}
