package com.chipoodle.devilrpg.entity;

/**
 * Réplica exacta de {@code LivingEntity.updateSwingTime()} para aldeanos (01-dic-2026).
 *
 * <p><b>Por qué existe:</b> en 1.21.1 el único escritor de {@code attackAnim} es
 * {@code LivingEntity.updateSwingTime()}, y ese método sólo se llama desde {@code Monster.aiStep},
 * {@code Player.serverAiStep} y {@code RemotePlayer.aiStep}. Un aldeano no es un {@code Monster}: al llamar a
 * {@code villager.swing(...)} el paquete de animación se emite, pero {@code attackAnim} se queda en 0 y
 * {@code HumanoidModel.setupAttackAnimation} sale antes de tiempo — por eso el golpe no tenía animación visible.
 * Esta clase es la fórmula vanilla, sin tocar el motor ni el modelo.</p>
 */
public final class GuardSwingAnimPolicy {
    private GuardSwingAnimPolicy() {
    }

    /** Duración por defecto de un golpe (vanilla {@code getCurrentSwingDuration()} sin efectos). */
    public static final int DURACION_POR_DEFECTO = 6;

    /** Estado resultante tras avanzar un tick de animación. */
    public record Estado(int swingTime, boolean swinging, float attackAnim) {
    }

    public static int duracion(int duracionDelJuego) {
        return Math.max(1, duracionDelJuego);
    }

    /**
     * Avanza un tick. Equivale a:
     * <pre>
     * int i = duracion; if (swinging) { swingTime++; if (swingTime >= i) { swingTime = 0; swinging = false; } }
     * else swingTime = 0; attackAnim = (float) swingTime / i;
     * </pre>
     */
    public static Estado avanzar(int swingTime, boolean swinging, int duracionDelJuego) {
        int duracion = duracion(duracionDelJuego);
        if (swinging) {
            int siguiente = swingTime + 1;
            if (siguiente >= duracion) {
                return new Estado(0, false, 0.0F);
            }
            return new Estado(siguiente, true, siguiente / (float) duracion);
        }
        return new Estado(0, false, 0.0F);
    }
}
