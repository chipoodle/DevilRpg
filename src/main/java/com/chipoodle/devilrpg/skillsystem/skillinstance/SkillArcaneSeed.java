package com.chipoodle.devilrpg.skillsystem.skillinstance;

import com.chipoodle.devilrpg.block.ArcaneSeedPlantBlock;
import com.chipoodle.devilrpg.capability.IGenericCapability;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapability;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapabilityImplementation;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapabilityInterface;
import com.chipoodle.devilrpg.init.ModBlocks;
import com.chipoodle.devilrpg.skillsystem.AbstractSkillSeedsInInventoryExecutor;
import com.chipoodle.devilrpg.util.SkillEnum;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;

/**
 * Mana Berry's planting mechanic, producing non-plantable Arcane Seeds instead of berries.
 * The producer itself continues to use ordinary seeds; its own output is reserved for the other plant skills.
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
    protected boolean canConsumeArcaneSeed() {
        return false;
    }

    @Override
    public boolean arePreconditionsMetBeforeConsumingResource(Player player) {
        boolean hasSeeds = super.arePreconditionsMetBeforeConsumingResource(player);
        Vec3 look = player.getLookAngle();
        Direction nearestDirection = Direction.getNearest(look.x, 0, look.z);
        BlockPos target = player.blockPosition().relative(nearestDirection);
        BlockState below = player.level().getBlockState(target.below());
        boolean canPlace = player.level().isEmptyBlock(target) && below.is(BlockTags.DIRT);
        return !player.getCooldowns().isOnCooldown(icon.getItem()) && canPlace && hasSeeds;
    }

    @Override
    public void execute(Level level, Player player, HashMap<String, String> parameters) {
        if (player.getCooldowns().isOnCooldown(icon.getItem()) || level.isClientSide) {
            return;
        }

        PlayerSkillCapabilityInterface skillCap =
                IGenericCapability.getUnwrappedPlayerCapability(player, PlayerSkillCapability.INSTANCE);
        placePlant(level, player, skillCap);
        player.getCooldowns().addCooldown(icon.getItem(), 20);
    }

    private void placePlant(Level level, Player player, PlayerSkillCapabilityInterface skillCap) {
        Vec3 look = player.getLookAngle();
        Direction direction = Direction.getNearest(look.x, 0, look.z);
        BlockPos target = player.blockPosition().relative(direction);
        BlockState below = level.getBlockState(target.below());

        if (!level.isEmptyBlock(target) || !below.is(BlockTags.DIRT)) {
            return;
        }

        // The producer is the only plant skill that does not consume its own Arcane Seed output.
        consumeSeed(player);

        int skillLevel = Mth.clamp(skillCap.getSkillsPoints(SkillEnum.ARCANE_SEED), 0, 30);
        level.setBlockAndUpdate(target,
                ModBlocks.ARCANE_SEED_PLANT_BLOCK.get().defaultBlockState()
                        .setValue(ArcaneSeedPlantBlock.LEVEL, skillLevel));
    }
}
