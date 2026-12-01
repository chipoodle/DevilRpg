package com.chipoodle.devilrpg.entity;

/**
 * Regresión de la animación de golpe (01-dic-2026): la fórmula debe ser exactamente la de
 * {@code LivingEntity.updateSwingTime()} para que el modelo humanoide del guardia anime el brazo.
 */
public final class GuardSwingAnimPolicyTest {
    private static int assertions;

    public static void main(String[] args) {
        startsFromTheSwingCall();
        advancesOneSixthPerTick();
        wrapsAndClearsAfterADuration();
        idleKeepsZero();
        durationIsClamped();
        System.out.println("GUARD_SWING_ANIM_POLICY_TEST: OK (" + assertions + " assertions)");
    }

    /** `swing()` deja swingTime = -1: el primer tick lo deja en 0 y con swinging aún true. */
    private static void startsFromTheSwingCall() {
        var estado = GuardSwingAnimPolicy.avanzar(-1, true, 6);
        check("primer tick tras swing: swingTime 0", estado.swingTime() == 0);
        check("primer tick tras swing: sigue swinging", estado.swinging());
        check("primer tick tras swing: attackAnim 0", estado.attackAnim() == 0.0F);
    }

    private static void advancesOneSixthPerTick() {
        var a1 = GuardSwingAnimPolicy.avanzar(0, true, 6);
        check("tick 1: swingTime 1", a1.swingTime() == 1);
        check("tick 1: attackAnim 1/6", Math.abs(a1.attackAnim() - 1.0F / 6.0F) < 1.0E-6F);
        var a3 = GuardSwingAnimPolicy.avanzar(2, true, 6);
        check("tick 3: attackAnim 3/6", Math.abs(a3.attackAnim() - 0.5F) < 1.0E-6F);
        check("tick 3: sigue swinging", a3.swinging());
    }

    private static void wrapsAndClearsAfterADuration() {
        var fin = GuardSwingAnimPolicy.avanzar(5, true, 6);
        check("al completar: swingTime 0", fin.swingTime() == 0);
        check("al completar: swinging false", !fin.swinging());
        check("al completar: attackAnim 0", fin.attackAnim() == 0.0F);
    }

    private static void idleKeepsZero() {
        var idle = GuardSwingAnimPolicy.avanzar(3, false, 6);
        check("quieto: swingTime 0", idle.swingTime() == 0);
        check("quieto: swinging false", !idle.swinging());
        check("quieto: attackAnim 0", idle.attackAnim() == 0.0F);
    }

    /** La duración nunca es 0 (evita división por cero con efectos raros). */
    private static void durationIsClamped() {
        var r = GuardSwingAnimPolicy.avanzar(0, true, 0);
        check("duración 0 se clampa a 1", r.swingTime() == 0 && !r.swinging());
        check("duración negativa se clampa a 1", GuardSwingAnimPolicy.duracion(-4) == 1);
    }

    private static void check(String name, boolean condition) {
        assertions++;
        if (!condition) {
            throw new AssertionError(name);
        }
    }
}
