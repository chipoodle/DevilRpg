package com.chipoodle.devilrpg.skillsystem;

import com.chipoodle.devilrpg.init.ModItems;
import com.chipoodle.devilrpg.util.SkillEnum;
import net.minecraft.world.item.Item;

/**
 * Cooldown lanes for the plant skill family.
 *
 * Plant skills share one cooldown lane. Dome of Vines owns its lifetime-sized lane and
 * Soul Lichen owns a separate spore lane.
 */
public final class PlantSkillCooldownGroupPolicy {
    public enum Group {
        PLANT_FAMILY,
        DOME_OF_VINES,
        SOUL_LICHEN,
        DEFAULT
    }

    private PlantSkillCooldownGroupPolicy() {
    }

    public static Item cooldownItemFor(SkillEnum skill, Item fallback) {
        return switch (groupFor(skill)) {
            case PLANT_FAMILY -> ModItems.ITEM_VINE.get();
            case DOME_OF_VINES -> ModItems.DOME_OF_VINES_COOLDOWN.get();
            case SOUL_LICHEN -> ModItems.SOUL_LICHEN_COOLDOWN.get();
            case DEFAULT -> fallback;
        };
    }

    public static Group groupFor(SkillEnum skill) {
        if (skill == null) {
            return Group.DEFAULT;
        }

        return switch (skill) {
            case SOULSHIELDVINE -> Group.DOME_OF_VINES;
            case SOULLICHEN -> Group.SOUL_LICHEN;
            case ARCANE_SEED, SOULVINE, MANA_BERRY, SOULMINERVINE,
                    BLOOMING_SANCTUARY, VINEFLESHBALL -> Group.PLANT_FAMILY;
            default -> Group.DEFAULT;
        };
    }
}
