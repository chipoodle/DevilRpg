package com.chipoodle.devilrpg.guard;

/**
 * Pure guard progression curve extracted verbatim from VillageManager:
 * one kill = 1 progress, 6000 training ticks = 1 kill, 24 progress = cap,
 * 3 progress per visible level, base 40 health / 6 armor / 4 damage.
 */
public final class GuardProgressionPolicy {
    public static final int KILLS_TO_CAP = 24;
    public static final int KILLS_PER_LEVEL = 3;
    public static final int TRAINING_TICKS_PER_KILL = 20 * 60 * 5;

    private GuardProgressionPolicy() {
    }

    public static double progress(int kills, int trainingTicks) {
        return kills + trainingTicks / (double) TRAINING_TICKS_PER_KILL;
    }

    public static int level(double progress) {
        return 1 + (int) (progress / KILLS_PER_LEVEL);
    }

    /**
     * Returns whether a state mutation actually increased the visible level.
     * Both persisted inputs participate in the level: kills and accumulated training ticks.
     */
    public static boolean levelIncreased(int previousKills, int previousTrainingTicks,
                                         int currentKills, int currentTrainingTicks) {
        int previousLevel = level(progress(previousKills, previousTrainingTicks));
        int currentLevel = level(progress(currentKills, currentTrainingTicks));
        return currentLevel > previousLevel;
    }

    public static double health(double progress, double maxHealth) {
        return interpolate(40.0D, atLeast(40.0D, maxHealth), progress);
    }

    public static double armor(double progress) {
        return interpolate(6.0D, 8.0D, progress);
    }

    public static double damage(double progress, double maxDamage) {
        return interpolate(4.0D, atLeast(4.0D, maxDamage), progress);
    }

    private static double atLeast(double minimum, double candidate) {
        return Double.isFinite(candidate) ? Math.max(minimum, candidate) : minimum;
    }

    private static double interpolate(double from, double to, double progress) {
        double bounded = Double.isFinite(progress) ? Math.max(0.0D, Math.min(1.0D, progress)) : 0.0D;
        return from + (to - from) * bounded;
    }
}
