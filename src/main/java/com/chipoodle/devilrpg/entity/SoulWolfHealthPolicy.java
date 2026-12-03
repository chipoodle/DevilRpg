package com.chipoodle.devilrpg.entity;

/**
 * Regla pura para conservar la salud absoluta de un lobo al recalcular sus atributos.
 */
public final class SoulWolfHealthPolicy {

    private SoulWolfHealthPolicy() {
    }

    /**
     * Conserva la salud actual y solo la limita al nuevo máximo permitido.
     */
    public static float afterMaxHealthChange(float currentHealth, float newMaxHealth) {
        return Math.max(0.0F, Math.min(currentHealth, newMaxHealth));
    }
}
