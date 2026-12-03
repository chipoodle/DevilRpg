package com.chipoodle.devilrpg.entity;

/**
 * Regla pura: conservar el déficit absoluto de salud de un minion cuando cambia su salud máxima.
 *
 * <p>La diferencia entre máximo y salud actual (déficit) se mantiene; por tanto un minion lleno sigue lleno
 * tras aumentar el máximo, y uno dañado mantiene exactamente el mismo daño absoluto. Si el nuevo máximo queda
 * por debajo de la salud actual, la salud se limita al nuevo máximo (nunca se cura por encima de él).</p>
 */
public final class MinionHealthPreservationPolicy {

    private MinionHealthPreservationPolicy() {
    }

    public static float missingHealth(float currentHealth, float maxHealth) {
        return Math.max(0.0F, maxHealth - currentHealth);
    }

    /**
     * Salud resultante tras cambiar el máximo de {@code previousMaxHealth} a {@code newMaxHealth}.
     * No cura por encima del nuevo máximo y nunca devuelve un valor negativo.
     */
    public static float healthAfterMaxHealthChange(float currentHealth, float previousMaxHealth, float newMaxHealth) {
        float previousMax = Math.max(0.0F, previousMaxHealth);
        float newMax = Math.max(0.0F, newMaxHealth);
        float missing = missingHealth(Math.min(currentHealth, previousMax), previousMax);
        return Math.max(0.0F, Math.min(newMax - missing, newMax));
    }
}
