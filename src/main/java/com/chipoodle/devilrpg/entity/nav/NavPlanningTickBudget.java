package com.chipoodle.devilrpg.entity.nav;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Server-thread cooperative budget shared by all retained navigation searches.
 *
 * The eligible owner set is snapshotted at the beginning of each tick from owners
 * observed in previous ticks. A rotating window over its stable UUID ordering gives
 * deterministic round-robin service: exactly at most 17 distinct owners can receive
 * one slice per tick, regardless of entity tick order or registration order.
 */
public final class NavPlanningTickBudget {
    public static final long GLOBAL_BUDGET_NANOS = 6_000_000L;
    /** Per-owner ceiling; the actual grant is the fair share of the remaining global budget. */
    public static final long MAX_EXECUTOR_SLICE_NANOS = 1_500_000L;
    public static final int MAX_EXECUTORS_PER_TICK = 17;
    private static final long ACTIVE_OWNER_TTL_TICKS = 200L;

    private static long activeTick = Long.MIN_VALUE;
    private static long remainingNanos;
    private static final Set<UUID> servedThisTick = new HashSet<>();
    private static final Set<UUID> eligibleThisTick = new HashSet<>();
    private static final Map<UUID, Long> activeOwners = new HashMap<>();

    private NavPlanningTickBudget() {
    }

    public static synchronized long acquire(UUID owner, long gameTick) {
        if (owner == null) throw new IllegalArgumentException("owner UUID is required");
        // A newly started integrated/dedicated server can restart its tick counter at zero while
        // this static coordinator remains loaded in the JVM. Do not retain leases from that server.
        if (activeTick != Long.MIN_VALUE && gameTick < activeTick) {
            activeOwners.clear();
            servedThisTick.clear();
            eligibleThisTick.clear();
            activeTick = Long.MIN_VALUE;
        }
        if (gameTick != activeTick) beginTick(gameTick);
        activeOwners.put(owner, gameTick);
        // Bootstrap a brand-new server/tick without waiting an extra tick for its first owner.
        if (eligibleThisTick.isEmpty() && servedThisTick.isEmpty()) {
            eligibleThisTick.add(owner);
        }
        if (!eligibleThisTick.contains(owner) || servedThisTick.contains(owner)
                || servedThisTick.size() >= MAX_EXECUTORS_PER_TICK || remainingNanos <= 0L) {
            return 0L;
        }
        // Share the fixed global budget across the owners still eligible this tick. The old fixed
        // 350us cap left most of the 6ms unused when fewer than 17 owners had retained searches.
        // A larger per-owner ceiling lets small raids progress faster without increasing total
        // navigation CPU: 8 owners receive 750us each; 17 still receive about 353us each.
        int ownersRemaining = Math.max(1, eligibleThisTick.size() - servedThisTick.size());
        long fairShare = remainingNanos / ownersRemaining;
        long granted = Math.min(MAX_EXECUTOR_SLICE_NANOS, fairShare);
        if (granted <= 0L) return 0L;
        servedThisTick.add(owner);
        return granted;
    }

    private static void beginTick(long gameTick) {
        activeTick = gameTick;
        remainingNanos = GLOBAL_BUDGET_NANOS;
        servedThisTick.clear();
        activeOwners.entrySet().removeIf(entry -> gameTick >= entry.getValue()
                && gameTick - entry.getValue() > ACTIVE_OWNER_TTL_TICKS);

        List<UUID> ordered = new ArrayList<>(activeOwners.keySet());
        ordered.sort(Comparator.naturalOrder());
        eligibleThisTick.clear();
        if (ordered.isEmpty()) return;
        int count = Math.min(MAX_EXECUTORS_PER_TICK, ordered.size());
        int offset = Math.floorMod(gameTick, ordered.size());
        for (int i = 0; i < count; i++) {
            eligibleThisTick.add(ordered.get((offset + i) % ordered.size()));
        }
    }

    public static synchronized void complete(UUID owner, long gameTick, long elapsedNanos) {
        if (owner == null || gameTick != activeTick || !servedThisTick.contains(owner)) return;
        remainingNanos = Math.max(0L, remainingNanos - Math.max(0L, elapsedNanos));
    }

    static synchronized void resetForTests() {
        activeTick = Long.MIN_VALUE;
        remainingNanos = 0L;
        servedThisTick.clear();
        eligibleThisTick.clear();
        activeOwners.clear();
    }

    static synchronized long remainingForTests() {
        return remainingNanos;
    }

    static synchronized int servedCountForTests() {
        return servedThisTick.size();
    }
}
