package com.chipoodle.devilrpg.guard.companion;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Pure initial stat variation (design section 10.2): a constant budget of 15 points split into
 * three values between 4 and 6, decided once per guard and persisted; never re-rolled on
 * download, recruitment or restart. The roll is derived deterministically from the guard UUID so
 * a recruitment screen can preview exactly the stats that will be persisted.
 *
 * <p>The numbers are a documented balance starting point, not final constants; wide-sample
 * distribution checks live in the policy test.
 */
public final class CompanionStatsPolicy {
    public static final int BUDGET = 15;
    public static final int MIN = 4;
    public static final int MAX = 6;
    public static final int ATTRIBUTES = 3;

    private static final List<int[]> TRIPLES = enumerateTriples();

    private CompanionStatsPolicy() {
    }

    /** All valid (strength, dexterity, intellect) triples in a deterministic enumeration order. */
    public static List<int[]> validTriples() {
        return TRIPLES;
    }

    /** Deterministic roll for a guard UUID; the same UUID always yields the same triple. */
    public static int[] rollFromUuid(UUID guardUuid) {
        int index = Math.floorMod(guardUuid.hashCode(), TRIPLES.size());
        return TRIPLES.get(index).clone();
    }

    /** True when the triple respects the budget and the per-value bounds. */
    public static boolean isValidTriple(int[] stats) {
        if (stats == null || stats.length != ATTRIBUTES) {
            return false;
        }
        int sum = 0;
        for (int value : stats) {
            if (value < MIN || value > MAX) {
                return false;
            }
            sum += value;
        }
        return sum == BUDGET;
    }

    private static List<int[]> enumerateTriples() {
        List<int[]> triples = new ArrayList<>();
        for (int a = MIN; a <= MAX; a++) {
            for (int b = MIN; b <= MAX; b++) {
                int c = BUDGET - a - b;
                if (c >= MIN && c <= MAX) {
                    triples.add(new int[] {a, b, c});
                }
            }
        }
        return List.copyOf(triples);
    }
}
