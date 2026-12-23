package com.chipoodle.devilrpg.skillsystem.skillinstance;

import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapabilityImplementation;
import com.chipoodle.devilrpg.skillsystem.AbstractSkillExecutor;
import com.chipoodle.devilrpg.util.SkillEnum;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.HashMap;

/**
 * Unlock marker for the shelter variant of SoulShieldVine.
 * The active skill reads this passive's points when it creates the dome so that the
 * shelter furniture and the dome share one invocation lifetime.
 */
public class PassiveSoulShieldVineShelterExecutor extends AbstractSkillExecutor {
    public PassiveSoulShieldVineShelterExecutor(PlayerSkillCapabilityImplementation parentCapability) {
        super(parentCapability);
    }

    @Override
    public void execute(Level level, Player playerIn, HashMap<String, String> parameters) {
        // Applied by SkillSoulShieldVine during dome creation.
    }

    @Override
    public SkillEnum getSkillEnum() {
        return SkillEnum.SOULSHIELDVINE_SHELTER;
    }
}
