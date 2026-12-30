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
        check("dome and shelter furniture remain one tick before their lifetime ends",
                !SoulShieldVineShelterPolicy.lifetimeExpired(SoulShieldVineShelterPolicy.DURATION_TICKS - 1L,
                        SoulShieldVineShelterPolicy.DURATION_TICKS));
        check("dome and shelter furniture expire on the exact tick their cooldown ends",
                SoulShieldVineShelterPolicy.lifetimeExpired(SoulShieldVineShelterPolicy.DURATION_TICKS,
                        SoulShieldVineShelterPolicy.DURATION_TICKS));
        check("dome and shelter furniture remain expired after their lifetime boundary",
                SoulShieldVineShelterPolicy.lifetimeExpired(SoulShieldVineShelterPolicy.DURATION_TICKS + 1L,
                        SoulShieldVineShelterPolicy.DURATION_TICKS));

        check("normal Dome of Vines lifetime matches the block entity formula",
                SoulShieldVineShelterPolicy.domeLifetimeTicks(5, false) == 180L);
        check("VineShelter overrides the normal dome lifetime with its extended shelter lifetime",
                SoulShieldVineShelterPolicy.domeLifetimeTicks(5, true) == 12_000L);
        check("normal dome cooldown expires at its exact 180-tick lifetime",
                SoulShieldVineShelterPolicy.cooldownExpiresAtMillis(1_000_000L, 180L) == 1_009_000L);
        check("normal dome HUD duration is derived from the same 180-tick lifetime",
                SoulShieldVineShelterPolicy.cooldownDurationMillis(5, false) == 9_000L);
        check("VineShelter HUD duration is derived from the same 12,000-tick lifetime",
                SoulShieldVineShelterPolicy.cooldownDurationMillis(5, true) == 600_000L);
        check("shelter cooldown expires at the exact 12,000-tick shelter lifetime",
                SoulShieldVineShelterPolicy.cooldownExpiresAtMillis(1_000_000L,
                        SoulShieldVineShelterPolicy.domeLifetimeTicks(5, true)) == 1_600_000L);
        check("shelter cooldown is exactly 10 minutes at 20 TPS",
                SoulShieldVineShelterPolicy.COOLDOWN_DURATION_MILLIS == 600_000L);
        check("shelter cooldown is not ready one millisecond before expiry",
                !SoulShieldVineShelterPolicy.isCooldownReady(1_599_999L, 1_600_000L));
        check("shelter cooldown is ready at its exact expiry",
                SoulShieldVineShelterPolicy.isCooldownReady(1_600_000L, 1_600_000L));
        check("legacy shelter cooldown expiry remains readable",
                SoulShieldVineShelterPolicy.cooldownExpiresAtMillis(1_000_000L) == 1_600_000L);

        System.out.println("SOULSHIELDVINE_SHELTER_POLICY_TEST PASS checks=" + checks);
    }

    private static void check(String description, boolean condition) {
        checks++;
        if (!condition) throw new AssertionError(description);
    }
}
