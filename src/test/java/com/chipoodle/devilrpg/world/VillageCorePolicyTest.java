package com.chipoodle.devilrpg.world;

public final class VillageCorePolicyTest {
    private static int assertions;
    public static void main(String[] args) {
        check(VillageCorePolicy.MAX_INTEGRITY == 240, "initial max");
        check(VillageCorePolicy.DAMAGE_PER_HIT == 2, "hit damage");
        check(VillageCorePolicy.HIT_COOLDOWN_TICKS == 20, "cooldown");
        check(VillageCorePolicy.damage(240, 2, 240) == 238, "valid hit");
        check(VillageCorePolicy.damage(238, 2, 240) == 236, "repeated hit");
        check(VillageCorePolicy.damage(1, 2, 240) == 0, "clamps at zero");
        check(VillageCorePolicy.damage(0, 2, 240) == 0, "fallen idempotent");
        check(VillageCorePolicy.damage(-5, 4, 240) == 0, "negative current clamps");
        check(VillageCorePolicy.damage(300, 4, 240) == 236, "over-max input clamps");
        check(VillageCorePolicy.damage(90, 0, 240) == 90, "zero damage no-op");
        check(VillageCorePolicy.damage(90, -2, 240) == 90, "negative damage no-op");
        check(VillageCorePolicy.damage(10, 20, 0) == 0, "invalid maximum bounds to zero");
        check(VillageCorePolicy.stageFor(240, 240) == 0, "full stage");
        check(VillageCorePolicy.stageFor(159, 240) == 0, "above upper boundary");
        check(VillageCorePolicy.stageFor(158, 240) == 1, "at upper boundary");
        check(VillageCorePolicy.stageFor(80, 240) == 1, "middle stage");
        check(VillageCorePolicy.stageFor(79, 240) == 2, "below middle boundary");
        check(VillageCorePolicy.stageFor(1, 240) == 2, "last integrity stage");
        check(VillageCorePolicy.stageFor(0, 240) == 2, "fallen maps to final visual stage");
        check(VillageCorePolicy.stageFor(-1, 240) == 2, "negative integrity final stage");
        check(VillageCorePolicy.stageFor(2, 0) == 0, "safe denominator");
        check(VillageCorePolicy.isFallen(0), "zero is fallen");
        check(VillageCorePolicy.isFallen(-1), "negative is fallen");
        check(!VillageCorePolicy.isFallen(1), "positive is active");
        check(VillageCorePolicy.isTerminal(0, false, false), "zero integrity terminal even without occupied marker");
        check(VillageCorePolicy.isTerminal(80, true, false), "occupied terminal");
        check(VillageCorePolicy.isTerminal(80, false, true), "legacy fallen terminal without merging flags");
        check(!VillageCorePolicy.isTerminal(80, false, false), "positive unoccupied core active");
        check(VillageCorePolicy.integrityForStage(0, 240) == 159, "stage 0 representative");
        check(VillageCorePolicy.integrityForStage(1, 240) == 80, "stage 1 representative");
        check(VillageCorePolicy.integrityForStage(2, 240) == 1, "stage 2 representative");
        check(VillageCorePolicy.integrityForStage(99, 240) == 1, "stage clamps high");
        check(VillageCorePolicy.integrityForStage(-9, 240) == 159, "stage clamps low");
        check(VillageCorePolicy.clamp(5, 0, 10) == 5, "clamp inside");
        check(VillageCorePolicy.clamp(-5, 0, 10) == 0, "clamp low");
        check(VillageCorePolicy.clamp(15, 0, 10) == 10, "clamp high");
        check(VillageCorePolicy.FORMAT_VERSION == 1, "format version");
        check(VillageCorePolicy.cooldownReady(120L, 120L), "cooldown ready exactly at the boundary");
        check(!VillageCorePolicy.cooldownReady(119L, 120L), "cooldown not ready one tick before");
        check(VillageCorePolicy.nextReadyAt(100L) == 100L + VillageCorePolicy.HIT_COOLDOWN_TICKS,
                "next ready at applies the full cooldown");
        System.out.println("VILLAGE_CORE_POLICY_TEST: OK (" + assertions + " assertions)");
    }
    private static void check(boolean ok, String message) { assertions++; if (!ok) throw new AssertionError(message); }
}
