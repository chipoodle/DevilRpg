package com.chipoodle.devilrpg.entity;

import com.chipoodle.devilrpg.capability.auxiliar.PlayerAuxiliaryCapabilityImplementation;
import com.chipoodle.devilrpg.skillsystem.PlantSkillCooldownGroupPolicy;
import com.chipoodle.devilrpg.util.SkillEnum;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;

public final class PlantSkillCooldownGroupPolicyTest {
    private static int checks;

    public static void main(String[] args) {
        check("Arcane Seed shares the plant family cooldown",
                PlantSkillCooldownGroupPolicy.groupFor(SkillEnum.ARCANE_SEED)
                        == PlantSkillCooldownGroupPolicy.Group.PLANT_FAMILY);
        check("Soul Vine shares the plant family cooldown",
                PlantSkillCooldownGroupPolicy.groupFor(SkillEnum.SOULVINE)
                        == PlantSkillCooldownGroupPolicy.Group.PLANT_FAMILY);
        check("Mana Berry shares the plant family cooldown",
                PlantSkillCooldownGroupPolicy.groupFor(SkillEnum.MANA_BERRY)
                        == PlantSkillCooldownGroupPolicy.Group.PLANT_FAMILY);
        check("Miner Vine shares the plant family cooldown",
                PlantSkillCooldownGroupPolicy.groupFor(SkillEnum.SOULMINERVINE)
                        == PlantSkillCooldownGroupPolicy.Group.PLANT_FAMILY);
        check("Blooming Sanctuary shares the plant family cooldown",
                PlantSkillCooldownGroupPolicy.groupFor(SkillEnum.BLOOMING_SANCTUARY)
                        == PlantSkillCooldownGroupPolicy.Group.PLANT_FAMILY);
        check("Parasyte Mushroom shares the plant family cooldown",
                PlantSkillCooldownGroupPolicy.groupFor(SkillEnum.VINEFLESHBALL)
                        == PlantSkillCooldownGroupPolicy.Group.PLANT_FAMILY);
        check("Dome of Vines has its own cooldown",
                PlantSkillCooldownGroupPolicy.groupFor(SkillEnum.SOULSHIELDVINE)
                        == PlantSkillCooldownGroupPolicy.Group.DOME_OF_VINES);
        check("Soul Lichen has its own spore cooldown",
                PlantSkillCooldownGroupPolicy.groupFor(SkillEnum.SOULLICHEN)
                        == PlantSkillCooldownGroupPolicy.Group.SOUL_LICHEN);
        check("unrelated skills keep their normal cooldown item",
                PlantSkillCooldownGroupPolicy.groupFor(SkillEnum.CHARGE)
                        == PlantSkillCooldownGroupPolicy.Group.DEFAULT);

        long domeExpiresAt = 1_900_000_000_000L;
        PlayerAuxiliaryCapabilityImplementation auxiliary = new PlayerAuxiliaryCapabilityImplementation();
        auxiliary.setDomeOfVinesCooldownExpiresAt(domeExpiresAt);
        CompoundTag saved = auxiliary.serializeNBT(RegistryAccess.EMPTY);
        check("Dome of Vines cooldown expiry is serialized under the current key",
                saved.contains("domeOfVinesCooldownExpiresAt")
                        && saved.getLong("domeOfVinesCooldownExpiresAt") == domeExpiresAt);
        check("Dome of Vines cooldown keeps the legacy NBT alias",
                saved.contains("soulShieldVineShelterCooldownExpiresAt")
                        && saved.getLong("soulShieldVineShelterCooldownExpiresAt") == domeExpiresAt);

        PlayerAuxiliaryCapabilityImplementation restored = new PlayerAuxiliaryCapabilityImplementation();
        restored.deserializeNBT(RegistryAccess.EMPTY, saved);
        check("Dome of Vines cooldown expiry survives NBT reload",
                restored.getDomeOfVinesCooldownExpiresAt() == domeExpiresAt);

        CompoundTag legacySaved = new CompoundTag();
        legacySaved.putLong("soulShieldVineShelterCooldownExpiresAt", domeExpiresAt + 50_000L);
        PlayerAuxiliaryCapabilityImplementation legacyRestored = new PlayerAuxiliaryCapabilityImplementation();
        legacyRestored.deserializeNBT(RegistryAccess.EMPTY, legacySaved);
        check("legacy shelter-only cooldown timestamp still loads",
                legacyRestored.getDomeOfVinesCooldownExpiresAt() == domeExpiresAt + 50_000L);

        System.out.println("PLANT_SKILL_COOLDOWN_GROUP_POLICY_TEST PASS checks=" + checks);
    }

    private static void check(String description, boolean condition) {
        checks++;
        if (!condition) {
            throw new AssertionError(description);
        }
    }
}
