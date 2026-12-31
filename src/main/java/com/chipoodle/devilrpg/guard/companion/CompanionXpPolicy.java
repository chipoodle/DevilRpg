package com.chipoodle.devilrpg.guard.companion;

/**
 * Pure combat experience curve for the companion (design sections 9.1 and 10.3). Experience is
 * only earned in real combat (kills credited to the companion); there is no AFK, idle or
 * time-on-server gain, and the legacy training field is never reused. Level 9 is the tree cap so
 * every milestone (1, 3, 6, 9) is reachable. Each level-up grants one attribute point that the
 * owner allocates; the points are persisted separately to never double-grant.
 *
 * <p>Cumulative XP to reach level n is 10*n*(n-1): level 2 at 20 XP, level 9 at 720 XP. With
 * 10 XP per credited kill the cap needs 72 kills. These are documented balance starting points.
 */
public final class CompanionXpPolicy {
    public static final int MAX_LEVEL = 9;
    public static final int XP_PER_KILL = 10;
    public static final int POINTS_PER_LEVEL_UP = 1;
    /** Milestones where the owner chooses one of two skills (design section 9.1). */
    public static final int[] MILESTONES = {1, 3, 6, 9};

    private CompanionXpPolicy() {
    }

    /** Total XP required to reach the given level (level 1 requires 0). Clamped to >= 1. */
    public static int xpToReachLevel(int level) {
        int clamped = Math.max(1, Math.min(MAX_LEVEL, level));
        return 10 * clamped * (clamped - 1);
    }

    /** Level reached for a total XP amount; never below 1, never above {@link #MAX_LEVEL}. */
    public static int levelFromXp(int xp) {
        int bounded = Math.max(0, xp);
        int level = 1;
        while (level < MAX_LEVEL && bounded >= xpToReachLevel(level + 1)) {
            level++;
        }
        return level;
    }

    /** Attribute points granted up to the level: one per level-up, levels 2..9 give 1..8. */
    public static int attributePoints(int level) {
        int clamped = Math.max(1, Math.min(MAX_LEVEL, level));
        return (clamped - 1) * POINTS_PER_LEVEL_UP;
    }

    /** True when the XP mutation actually increased the visible level. */
    public static boolean levelIncreased(int previousXp, int currentXp) {
        return levelFromXp(currentXp) > levelFromXp(previousXp);
    }

    /** True when the level is a skill-choice milestone. */
    public static boolean isMilestone(int level) {
        for (int milestone : MILESTONES) {
            if (milestone == level) {
                return true;
            }
        }
        return false;
    }
}
