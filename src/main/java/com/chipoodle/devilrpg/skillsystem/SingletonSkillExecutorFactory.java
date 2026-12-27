package com.chipoodle.devilrpg.skillsystem;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapabilityImplementation;
import com.chipoodle.devilrpg.skillsystem.skillinstance.SkillArcaneSeed;
import com.chipoodle.devilrpg.skillsystem.skillinstance.SkillShapeshiftWerewolf;
import com.chipoodle.devilrpg.skillsystem.skillinstance.SkillSummonSoulWolf;
import com.chipoodle.devilrpg.skillsystem.skillinstance.SkillSummonSoulBear;
import com.chipoodle.devilrpg.skillsystem.skillinstance.SkillSummonWispHealth;
import com.chipoodle.devilrpg.skillsystem.skillinstance.SkillSummonWispArcher;
import com.chipoodle.devilrpg.skillsystem.skillinstance.SkillSummonWispWorker;
import com.chipoodle.devilrpg.skillsystem.skillinstance.PlayerPassiveSkillSkinArmorAttributeExecutor;
import com.chipoodle.devilrpg.skillsystem.skillinstance.PlayerPassiveWerewolfHitAttributeExecutor;
import com.chipoodle.devilrpg.skillsystem.skillinstance.PlayerPassiveWerewolfVitalityAttributeExecutor;
import com.chipoodle.devilrpg.skillsystem.skillinstance.SkillSoulVine;
import com.chipoodle.devilrpg.skillsystem.skillinstance.PlayerPassiveManaPoolAttributeExecutor;
import com.chipoodle.devilrpg.skillsystem.skillinstance.PlayerPassiveManaRegenerationAttributeExecutor;
import com.chipoodle.devilrpg.skillsystem.skillinstance.SkillChargeWerewolf;
import com.chipoodle.devilrpg.skillsystem.skillinstance.SkillWerewolfBlocking;
import com.chipoodle.devilrpg.skillsystem.skillinstance.PlayerPassiveKnockBackResistanceExecutor;
import com.chipoodle.devilrpg.skillsystem.skillinstance.SkillSoulLichen;
import com.chipoodle.devilrpg.skillsystem.skillinstance.SkillVineFleshPuppet;
import com.chipoodle.devilrpg.skillsystem.skillinstance.SkillSoulShieldVine;
import com.chipoodle.devilrpg.skillsystem.skillinstance.PassiveSoulShieldVineRadiusExecutor;
import com.chipoodle.devilrpg.skillsystem.skillinstance.PassiveSoulShieldVineShelterExecutor;
import com.chipoodle.devilrpg.skillsystem.skillinstance.SkillSoulMinerVine;
import com.chipoodle.devilrpg.skillsystem.skillinstance.SkillManaBerry;
import com.chipoodle.devilrpg.skillsystem.skillinstance.SkillBloomingSanctuary;
import com.chipoodle.devilrpg.skillsystem.skillinstance.PassiveFlorasVigorExecutor;
import com.chipoodle.devilrpg.util.SkillEnum;

import java.util.Hashtable;

public class SingletonSkillExecutorFactory {

    private final Hashtable<SkillEnum, AbstractSkillExecutor> skillPool = new Hashtable<>();
    private final PlayerSkillCapabilityImplementation parentCapability;

    public SingletonSkillExecutorFactory(PlayerSkillCapabilityImplementation parentCapability) {
        this.parentCapability = parentCapability;
        DevilRpg.LOGGER.debug("--------> SingletonSkillExecutorFactory {}", this);
    }

    public AbstractSkillExecutor getOrCreate(SkillEnum skillEnum) {

        switch (skillEnum) {

            case SUMMON_SOUL_WOLF -> {
                if (!skillPool.containsKey(SkillEnum.SUMMON_SOUL_WOLF))
                    skillPool.put(SkillEnum.SUMMON_SOUL_WOLF, new SkillSummonSoulWolf(parentCapability));
                return skillPool.get(SkillEnum.SUMMON_SOUL_WOLF);
            }
            case SUMMON_SOUL_BEAR -> {
                if (!skillPool.containsKey(SkillEnum.SUMMON_SOUL_BEAR))
                    skillPool.put(SkillEnum.SUMMON_SOUL_BEAR, new SkillSummonSoulBear(parentCapability));
                return skillPool.get(SkillEnum.SUMMON_SOUL_BEAR);
            }
            /*case FROSTBALL -> {
                if (!skillPool.containsKey(SkillEnum.FROSTBALL))
                    skillPool.put(SkillEnum.FROSTBALL, new SkillFrostBall(parentCapability));
                return skillPool.get(SkillEnum.FROSTBALL);
            }*/
            case SUMMON_WISP_HEALTH -> {
                if (!skillPool.containsKey(SkillEnum.SUMMON_WISP_HEALTH))
                    skillPool.put(SkillEnum.SUMMON_WISP_HEALTH, new SkillSummonWispHealth(parentCapability));
                return skillPool.get(SkillEnum.SUMMON_WISP_HEALTH);
            }

            case SUMMON_WISP_ARCHER -> {
                if (!skillPool.containsKey(SkillEnum.SUMMON_WISP_ARCHER))
                    skillPool.put(SkillEnum.SUMMON_WISP_ARCHER, new SkillSummonWispArcher(parentCapability));
                return skillPool.get(SkillEnum.SUMMON_WISP_ARCHER);
            }
            case SUMMON_WISP_WORKER -> {
                if (!skillPool.containsKey(SkillEnum.SUMMON_WISP_WORKER))
                    skillPool.put(SkillEnum.SUMMON_WISP_WORKER, new SkillSummonWispWorker(parentCapability));
                return skillPool.get(SkillEnum.SUMMON_WISP_WORKER);
            }
            case TRANSFORM_WEREWOLF -> {
                if (!skillPool.containsKey(SkillEnum.TRANSFORM_WEREWOLF))
                    skillPool.put(SkillEnum.TRANSFORM_WEREWOLF, new SkillShapeshiftWerewolf(parentCapability));
                return skillPool.get(SkillEnum.TRANSFORM_WEREWOLF);
            }
            case SKIN_ARMOR -> {
                if (!skillPool.containsKey(SkillEnum.SKIN_ARMOR))
                    skillPool.put(SkillEnum.SKIN_ARMOR, new PlayerPassiveSkillSkinArmorAttributeExecutor(parentCapability));
                return skillPool.get(SkillEnum.SKIN_ARMOR);
            }
            case WEREWOLF_HIT -> {
                if (!skillPool.containsKey(SkillEnum.WEREWOLF_HIT))
                    skillPool.put(SkillEnum.WEREWOLF_HIT, new PlayerPassiveWerewolfHitAttributeExecutor(parentCapability));
                return skillPool.get(SkillEnum.WEREWOLF_HIT);
            }
            case WEREWOLF_VITALITY -> {
                if (!skillPool.containsKey(SkillEnum.WEREWOLF_VITALITY))
                    skillPool.put(SkillEnum.WEREWOLF_VITALITY, new PlayerPassiveWerewolfVitalityAttributeExecutor(parentCapability));
                return skillPool.get(SkillEnum.WEREWOLF_VITALITY);
            }
            case SOULVINE -> {
                if (!skillPool.containsKey(SkillEnum.SOULVINE))
                    skillPool.put(SkillEnum.SOULVINE, new SkillSoulVine(parentCapability));
                return skillPool.get(SkillEnum.SOULVINE);
            }
            case MANA_POOL -> {
                if (!skillPool.containsKey(SkillEnum.MANA_POOL))
                    skillPool.put(SkillEnum.MANA_POOL, new PlayerPassiveManaPoolAttributeExecutor(parentCapability));
                return skillPool.get(SkillEnum.MANA_POOL);
            }
            case MANA_REGENERATION -> {
                if (!skillPool.containsKey(SkillEnum.MANA_REGENERATION))
                    skillPool.put(SkillEnum.MANA_REGENERATION, new PlayerPassiveManaRegenerationAttributeExecutor(parentCapability));
                return skillPool.get(SkillEnum.MANA_REGENERATION);
            }
            case CHARGE -> {
                if (!skillPool.containsKey(SkillEnum.CHARGE))
                    skillPool.put(SkillEnum.CHARGE, new SkillChargeWerewolf(parentCapability));
                return skillPool.get(SkillEnum.CHARGE);
            }
            case BLOCK -> {
                if (!skillPool.containsKey(SkillEnum.BLOCK))
                    skillPool.put(SkillEnum.BLOCK, new SkillWerewolfBlocking(parentCapability));
                return skillPool.get(SkillEnum.BLOCK);
            }
            case KNOCKBACK_RESISTANCE -> {
                if (!skillPool.containsKey(SkillEnum.KNOCKBACK_RESISTANCE))
                    skillPool.put(SkillEnum.KNOCKBACK_RESISTANCE, new PlayerPassiveKnockBackResistanceExecutor(parentCapability));
                return skillPool.get(SkillEnum.KNOCKBACK_RESISTANCE);
            }
            case SOULLICHEN -> {
                if (!skillPool.containsKey(SkillEnum.SOULLICHEN))
                    skillPool.put(SkillEnum.SOULLICHEN, new SkillSoulLichen(parentCapability));
                return skillPool.get(SkillEnum.SOULLICHEN);
            }
            case VINEFLESHBALL -> {
                if (!skillPool.containsKey(SkillEnum.VINEFLESHBALL))
                    skillPool.put(SkillEnum.VINEFLESHBALL, new SkillVineFleshPuppet(parentCapability));
                return skillPool.get(SkillEnum.VINEFLESHBALL);
            }
            case SOULSHIELDVINE -> {
                if (!skillPool.containsKey(SkillEnum.SOULSHIELDVINE))
                    skillPool.put(SkillEnum.SOULSHIELDVINE, new SkillSoulShieldVine(parentCapability));
                return skillPool.get(SkillEnum.SOULSHIELDVINE);
            }
            case SOULSHIELDVINE_RADIUS -> {
                if (!skillPool.containsKey(SkillEnum.SOULSHIELDVINE_RADIUS))
                    skillPool.put(SkillEnum.SOULSHIELDVINE_RADIUS, new PassiveSoulShieldVineRadiusExecutor(parentCapability));
                return skillPool.get(SkillEnum.SOULSHIELDVINE_RADIUS);
            }
            case SOULSHIELDVINE_SHELTER -> {
                if (!skillPool.containsKey(SkillEnum.SOULSHIELDVINE_SHELTER))
                    skillPool.put(SkillEnum.SOULSHIELDVINE_SHELTER, new PassiveSoulShieldVineShelterExecutor(parentCapability));
                return skillPool.get(SkillEnum.SOULSHIELDVINE_SHELTER);
            }
            case SOULMINERVINE -> {
                if (!skillPool.containsKey(SkillEnum.SOULMINERVINE))
                    skillPool.put(SkillEnum.SOULMINERVINE, new SkillSoulMinerVine(parentCapability));
                return skillPool.get(SkillEnum.SOULMINERVINE);
            }
            case ARCANE_SEED -> {
                if (!skillPool.containsKey(SkillEnum.ARCANE_SEED))
                    skillPool.put(SkillEnum.ARCANE_SEED, new SkillArcaneSeed(parentCapability));
                return skillPool.get(SkillEnum.ARCANE_SEED);
            }
            case MANA_BERRY -> {
                if (!skillPool.containsKey(SkillEnum.MANA_BERRY))
                    skillPool.put(SkillEnum.MANA_BERRY, new SkillManaBerry(parentCapability));
                return skillPool.get(SkillEnum.MANA_BERRY);
            }
            case BLOOMING_SANCTUARY -> {
                if (!skillPool.containsKey(SkillEnum.BLOOMING_SANCTUARY))
                    skillPool.put(SkillEnum.BLOOMING_SANCTUARY, new SkillBloomingSanctuary(parentCapability));
                return skillPool.get(SkillEnum.BLOOMING_SANCTUARY);
            }
            case FLORAS_VIGOR -> {
                if (!skillPool.containsKey(SkillEnum.FLORAS_VIGOR))
                    skillPool.put(SkillEnum.FLORAS_VIGOR, new PassiveFlorasVigorExecutor(parentCapability));
                return skillPool.get(SkillEnum.FLORAS_VIGOR);
            }
        }
        throw new RuntimeException("There is no SkillExecutor for the skill  "+skillEnum);
        //return null;
    }

    public AbstractSkillExecutor getExistingSkill(SkillEnum skillEnum) {
        return (skillPool.containsKey(skillEnum) ? skillPool.get(skillEnum) : getOrCreate(skillEnum));
    }
}
