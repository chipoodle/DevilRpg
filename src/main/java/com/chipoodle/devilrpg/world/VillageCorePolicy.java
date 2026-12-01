package com.chipoodle.devilrpg.world;

/** Pure integrity rules for the village obelisk. */
public final class VillageCorePolicy {
    public static final int MAX_INTEGRITY = 240;
    public static final int DAMAGE_PER_HIT = 2;
    public static final int HIT_COOLDOWN_TICKS = 20;
    public static final int FORMAT_VERSION = 1;

    private VillageCorePolicy() {}

    public static int damage(int current, int amount, int max) {
        int boundedMax = Math.max(0, max);
        int bounded = clamp(current, 0, boundedMax);
        if (bounded == 0 || amount <= 0) return bounded;
        return (int) Math.max(0L, (long) bounded - amount);
    }

    public static int stageFor(int integrity, int max) {
        int boundedMax = Math.max(1, max);
        int bounded = clamp(integrity, 0, boundedMax);
        if (bounded == 0) return 2;
        double ratio = (double) bounded / boundedMax;
        return ratio > 0.66D ? 0 : ratio > 0.33D ? 1 : 2;
    }

    public static boolean isFallen(int integrity) { return integrity <= 0; }

    /** Terminal for the effective village core; the persisted legacy horde flag remains separate. */
    public static boolean isTerminal(int integrity, boolean occupied, boolean legacyFallen) {
        return integrity <= 0 || occupied || legacyFallen;
    }

    public static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    /**
     * ¿El enfriamiento por asaltante ya expiró en {@code now}? {@code readyAt} es el <b>primer tick permitido</b>,
     * así que el borde ({@code now == readyAt}) ya está listo. Nunca se persiste: el enfriamiento es memoria de
     * cada asaltante, no estado de la aldea.
     */
    public static boolean cooldownReady(long now, long readyAt) {
        return now >= readyAt;
    }

    /** Primer tick permitido tras golpear en {@code now}: el cooldown completo de {@link #HIT_COOLDOWN_TICKS}. */
    public static long nextReadyAt(long now) {
        return now + HIT_COOLDOWN_TICKS;
    }

    public static int integrityForStage(int stage, int max) {
        int safeMax = Math.max(1, max);
        return switch (clamp(stage, 0, 2)) {
            case 0 -> Math.max(1, (int) Math.floor(safeMax * 0.66D) + 1);
            case 1 -> Math.max(1, (int) Math.floor(safeMax * 0.33D) + 1);
            default -> 1;
        };
    }
}
