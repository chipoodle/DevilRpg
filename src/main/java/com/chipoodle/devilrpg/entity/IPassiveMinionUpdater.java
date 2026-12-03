package com.chipoodle.devilrpg.entity;

import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

import java.util.Map;


public interface IPassiveMinionUpdater<T extends ITamableEntity> {

    /**
     * Reapplies passive attribute modifiers without healing the minion.
     *
     * Preserve the amount of missing health while MAX_HEALTH changes: a minion
     * that was at full health remains full after a vitality bonus, while a
     * damaged minion keeps the same damage deficit. Apply health only once,
     * after every modifier has been updated.
     */
    default void applyPassives(Map<Holder<Attribute>, AttributeModifier> attributes, T t) {
        float missingHealth = Math.max(0.0F, t.getMaxHealth() - t.getHealth());

        attributes.forEach((key, value) -> {
            AttributeInstance attribute = t.getAttribute(key);
            boolean hasModifier = attribute.hasModifier(value.id());
            if (hasModifier) {
                attribute.removeModifier(value);
            }
            attribute.addTransientModifier(value);
        });

        float newHealth = Math.max(0.0F, t.getMaxHealth() - missingHealth);
        t.setHealth(Math.min(newHealth, t.getMaxHealth()));
    }
}
