package com.chipoodle.devilrpg.skillsystem.skillinstance;

import com.chipoodle.devilrpg.capability.IGenericCapability;
import com.chipoodle.devilrpg.capability.auxiliar.PlayerAuxiliaryCapability;
import com.chipoodle.devilrpg.capability.auxiliar.PlayerAuxiliaryCapabilityInterface;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapabilityInterface;
import com.chipoodle.devilrpg.util.SkillEnum;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Random;

public class SkillWerewolfBlocking extends AbstractPlayerPassiveAttributeExecutor {

    public static final int ABSORPTION_TICKS = WerewolfBlockingPolicy.BASE_ABSORPTION_TICKS;
    public static final int COOLDOWN_TICKS = WerewolfBlockingPolicy.COOLDOWN_TICKS;

    public SkillWerewolfBlocking(PlayerSkillCapabilityInterface parentCapability) {
        super(parentCapability);
    }

    @Override
    public SkillEnum getSkillEnum() {
        return SkillEnum.BLOCK;
    }

    @Override
    public boolean arePreconditionsMetBeforeConsumingResource(Player player) {
        PlayerAuxiliaryCapabilityInterface auxiliary = IGenericCapability.getUnwrappedPlayerCapability(player, PlayerAuxiliaryCapability.INSTANCE);
        return auxiliary.isWerewolfTransformation() && !player.getCooldowns().isOnCooldown(icon.getItem());
    }

    @Override
    public boolean isResourceConsumptionBypassed(Player player) {
        return false;
    }


    @Override
    public void execute(Level levelIn, Player player, HashMap<String, String> parameters) {

        //if (!player.getCooldowns().isOnCooldown(ModItems.ITEM_VACIO.get())) {
        if (!player.getCooldowns().isOnCooldown(icon.getItem())) {
            int blockPoints = parentCapability.getSkillsPoints(getSkillEnum());
            // Reproduce un sonido
            levelIn.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.NEUTRAL, 0.5F, 0.4F / (new Random().nextFloat() * 0.4F + 0.8F));

            if (!levelIn.isClientSide) {
                //if (!levelIn.isClientSide) {

                int absorptionLevel = blockPoints / 5; //4to nivel de absorption (blockPoints ya es >= 0)
                //DevilRpg.LOGGER.debug("Absorption level: {}",absorptionLevel);

                // Aplica absorción durante ocho segundos más un tick por punto de habilidad.
                MobEffectInstance resistanceEffect = new MobEffectInstance(MobEffects.ABSORPTION, WerewolfBlockingPolicy.absorptionDurationTicks(blockPoints), absorptionLevel); // 40 ticks = 2 segundos
                player.addEffect(resistanceEffect);
                parameters.put("ABSORPTION_TICKS", Integer.toString(WerewolfBlockingPolicy.absorptionDurationTicks(blockPoints)));
                parameters.put("BLOCK_POINTS", Integer.toString(blockPoints));

                super.executePassiveChildren(getSkillEnum(), levelIn, player, parameters);
            }
            // El cooldown comienza al activar y permite reactivar aunque la absorción siga activa.
            player.getCooldowns().addCooldown(icon.getItem(), COOLDOWN_TICKS); // Cooldown desde la activación: 40 ticks = 2 segundos.
            // }

        }
    }
}
