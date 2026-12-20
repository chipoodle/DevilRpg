package com.chipoodle.devilrpg.guard;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.spawnprofile.AggressiveZombieSpawnProfile;
import com.chipoodle.devilrpg.survival.ThreatLevel;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.Villager;

/**
 * Independent guard progression. Reads/writes the historical NBT keys and applies the same
 * health/armor/damage curve as the pre-refactor VillageManager methods. No village or lair
 * manager is consulted.
 */
public final class GuardProgression {
    private GuardProgression() {
    }

    public static int kills(Villager guard) {
        return guard.getPersistentData().getInt(GuardTags.KILLS);
    }

    public static int level(Villager guard) {
        return GuardProgressionPolicy.level(progress(guard));
    }

    public static double progress(Villager guard) {
        return GuardProgressionPolicy.progress(kills(guard),
                guard.getPersistentData().getInt(GuardTags.TRAINING));
    }

    public static double damage(Villager guard) {
        if (!GuardIdentity.esGuardia(guard)) {
            return 4.0D;
        }
        return GuardProgressionPolicy.damage(progress(guard) / GuardProgressionPolicy.KILLS_TO_CAP,
                topDamage());
    }

    public static void addKill(Villager guard) {
        if (!GuardIdentity.esGuardia(guard)) {
            return;
        }
        var data = guard.getPersistentData();
        int beforeKills = data.getInt(GuardTags.KILLS);
        int beforeTrainingTicks = data.getInt(GuardTags.TRAINING);
        data.putInt(GuardTags.KILLS, beforeKills + 1);
        apply(guard);
        if (GuardProgressionPolicy.levelIncreased(beforeKills, beforeTrainingTicks,
                data.getInt(GuardTags.KILLS), data.getInt(GuardTags.TRAINING))) {
            logLevelUp(guard, "combate");
        }
    }

    /** Preserves persisted training; no AFK/barracks caller is wired after the village removal. */
    public static void addTraining(Villager guard, int ticks) {
        if (ticks <= 0 || !GuardIdentity.esGuardia(guard)) {
            return;
        }
        var data = guard.getPersistentData();
        int beforeKills = data.getInt(GuardTags.KILLS);
        int beforeTrainingTicks = data.getInt(GuardTags.TRAINING);
        data.putInt(GuardTags.TRAINING, beforeTrainingTicks + ticks);
        apply(guard);
        if (GuardProgressionPolicy.levelIncreased(beforeKills, beforeTrainingTicks,
                data.getInt(GuardTags.KILLS), data.getInt(GuardTags.TRAINING))) {
            logLevelUp(guard, "entrenamiento");
        }
    }

    private static void logLevelUp(Villager guard, String cause) {
        DevilRpg.LOGGER.info(
                "[Guard] {} sube al nivel {} por {} (bajas {}, entrenamiento {} ticks): vida {}, armadura {}, dano {}",
                guard.getName().getString(), level(guard), cause, kills(guard),
                guard.getPersistentData().getInt(GuardTags.TRAINING),
                round(attribute(guard, Attributes.MAX_HEALTH)),
                round(attribute(guard, Attributes.ARMOR)),
                round(damage(guard)));
    }

    /** Idempotently recalculates health/armor/damage from kills and accumulated training. */
    public static void apply(Villager guard) {
        if (!GuardIdentity.esGuardia(guard)) {
            return;
        }
        double progress = progress(guard) / GuardProgressionPolicy.KILLS_TO_CAP;
        double maxHealth = topHealth();
        double health = GuardProgressionPolicy.health(progress, maxHealth);
        double damage = GuardProgressionPolicy.damage(progress, topDamage());
        double armor = GuardProgressionPolicy.armor(progress);

        var healthAttr = guard.getAttribute(Attributes.MAX_HEALTH);
        if (healthAttr != null && Math.abs(healthAttr.getBaseValue() - health) > 0.01D) {
            double gained = health - healthAttr.getBaseValue();
            healthAttr.setBaseValue(health);
            if (gained > 0.0D) {
                guard.setHealth(Math.min((float) health, guard.getHealth() + (float) gained));
            } else if (guard.getHealth() > health) {
                guard.setHealth((float) health);
            }
        }
        var armorAttr = guard.getAttribute(Attributes.ARMOR);
        if (armorAttr != null && Math.abs(armorAttr.getBaseValue() - armor) > 0.01D) {
            armorAttr.setBaseValue(armor);
        }
        var damageAttr = guard.getAttribute(Attributes.ATTACK_DAMAGE);
        if (damageAttr != null && Math.abs(damageAttr.getBaseValue() - damage) > 0.01D) {
            damageAttr.setBaseValue(damage);
        }
    }

    private static double topHealth() {
        return AggressiveZombieSpawnProfile.INSTANCE.baseHealth() * topScale();
    }

    private static double topDamage() {
        return AggressiveZombieSpawnProfile.INSTANCE.baseDamage() * topScale();
    }

    private static double topScale() {
        var profile = AggressiveZombieSpawnProfile.INSTANCE;
        return (1.0D + profile.maxScaleMultiplier()) * (1.0D + ThreatLevel.maxExtraDifficulty());
    }

    private static double attribute(Villager guard, Holder<Attribute> attribute) {
        var instance = guard.getAttribute(attribute);
        return instance == null ? 0.0D : instance.getValue();
    }

    private static double round(double value) {
        return Math.round(value * 100.0D) / 100.0D;
    }
}
