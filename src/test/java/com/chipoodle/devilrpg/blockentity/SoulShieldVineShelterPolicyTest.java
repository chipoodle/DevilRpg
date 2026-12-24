package com.chipoodle.devilrpg.blockentity;

import com.chipoodle.devilrpg.skillsystem.skillinstance.SoulShieldVineShelterPolicy;

public final class SoulShieldVineShelterPolicyTest {
    private static int checks;

    public static void main(String[] args) {
        check("base dome is expanded only when shelter mode asks for its effective radius",
                SoulShieldVineShelterPolicy.effectiveRadius(3) == 5);
        check("radius upgrade is preserved when it already exceeds the shelter minimum",
                SoulShieldVineShelterPolicy.effectiveRadius(6) == 6);
        check("bed footprint at offset two fits the minimum shelter interior",
                SoulShieldVineShelterPolicy.isInteriorOffset(2, 0, 0, 5));
        check("crafting table at offset one fits the minimum shelter interior",
                SoulShieldVineShelterPolicy.isInteriorOffset(-1, 0, 0, 5));
        check("a block beyond the minimum shelter interior is rejected",
                !SoulShieldVineShelterPolicy.isInteriorOffset(4, 0, 0, 5));
        check("bed head has two clear vertical blocks inside the minimum shelter interior",
                SoulShieldVineShelterPolicy.isInteriorOffset(2, 2, 0, 5));
        check("a third vertical block at the bed head is outside the interior",
                !SoulShieldVineShelterPolicy.isInteriorOffset(2, 3, 0, 5));
        check("glow vine at vertical offset three fits the minimum shelter interior",
                SoulShieldVineShelterPolicy.isInteriorOffset(0, 3, 0, 5));
        check("glow vine support at vertical offset four belongs to the dome shell",
                SoulShieldVineShelterPolicy.isShellOffset(0, 4, 0, 5));
        check("glow vine support at horizontal offset four belongs to the dome shell",
                SoulShieldVineShelterPolicy.isShellOffset(4, 0, 0, 5));
        check("shelter lasts half an in-game day",
                SoulShieldVineShelterPolicy.DURATION_TICKS == 12_000L);
        check("shared lifetime is not expired at its exact duration",
                !PlantLifetimePolicy.expired(SoulShieldVineShelterPolicy.DURATION_TICKS,
                        SoulShieldVineShelterPolicy.DURATION_TICKS));
        check("shared lifetime expires after the duration",
                PlantLifetimePolicy.expired(SoulShieldVineShelterPolicy.DURATION_TICKS + 1L,
                        SoulShieldVineShelterPolicy.DURATION_TICKS));

        check("shelter cooldown is exactly 10 minutes at 20 TPS", SoulShieldVineShelterPolicy.COOLDOWN_DURATION_MILLIS == 600_000L);
        check("shelter cooldown is not ready one millisecond before expiry", !SoulShieldVineShelterPolicy.isCooldownReady(1_599_999L, 1_600_000L));
        check("shelter cooldown is ready at its exact expiry", SoulShieldVineShelterPolicy.isCooldownReady(1_600_000L, 1_600_000L));
        check("shelter cooldown expiry is persisted as an absolute timestamp", SoulShieldVineShelterPolicy.cooldownExpiresAtMillis(1_000_000L) == 1_600_000L);

        System.out.println("SOULSHIELDVINE_SHELTER_POLICY_TEST PASS checks=" + checks);
    }

    private static void check(String description, boolean condition) {
        checks++;
        if (!condition) throw new AssertionError(description);
    }
}
