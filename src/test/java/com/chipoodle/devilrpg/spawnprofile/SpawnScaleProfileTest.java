package com.chipoodle.devilrpg.spawnprofile;

/**
 * Regression checks for per-creature temporal difficulty multipliers.
 * Kept as a main-based policy test to match the project's existing test harness.
 */
public final class SpawnScaleProfileTest {

    private static int checks;

    private SpawnScaleProfileTest() {
    }

    public static void main(String[] args) {
        SpawnScaleProfile custom = new SpawnScaleProfile(
                0, 100, 100, 0,
                2.0D, 0.25D,
                10.0D, 0.2D, 2.0D, 10, 0.0D, 3.0D);

        check("distance component is unchanged at zero distance",
                custom.scaleFactor(0.0D, 0.0D) == 1.0D);
        check("distance component reaches the configured distance maximum",
                custom.scaleFactor(100.0D, 0.0D) == 3.0D);
        check("temporal multiplier is neutral before threat grows",
                custom.threatScaleFactor(0.0D) == 1.0D);
        check("temporal multiplier interpolates at half threat",
                Math.abs(custom.threatScaleFactor(0.5D) - 1.125D) < 1.0E-9D);
        check("temporal multiplier reaches this profile's configured maximum",
                custom.threatScaleFactor(1.0D) == 1.25D);
        check("threat values below zero are bounded",
                custom.threatScaleFactor(-1.0D) == 1.0D);
        check("threat values above one are bounded",
                custom.threatScaleFactor(2.0D) == 1.25D);
        check("distance and temporal components combine multiplicatively",
                Math.abs(custom.combinedScaleFactor(100.0D, 0.5D) - 3.375D) < 1.0E-9D);
        check("maximumScaleFactor reaches both configured maxima",
                custom.maximumScaleFactor() == 3.75D);

        SpawnScaleProfile other = new SpawnScaleProfile(
                0, 100, 100, 0,
                2.0D, 0.8D,
                10.0D, 0.2D, 2.0D, 10, 0.0D, 3.0D);
        check("temporal difficulty is isolated per profile",
                other.threatScaleFactor(1.0D) == 1.8D
                        && custom.threatScaleFactor(1.0D) == 1.25D);

        check("zombie preserves the previous global temporal maximum",
                AggressiveZombieSpawnProfile.INSTANCE.maxThreatExtraDifficulty() == 0.8D);
        check("vex preserves the previous global temporal maximum",
                AggressiveVexSpawnProfile.INSTANCE.maxThreatExtraDifficulty() == 0.8D);
        check("zombie top scale preserves legacy balance",
                AggressiveZombieSpawnProfile.INSTANCE.maximumScaleFactor() == 7.2D);
        check("vex top scale preserves legacy balance",
                AggressiveVexSpawnProfile.INSTANCE.maximumScaleFactor() == 6.3D);

        System.out.println("SPAWN_SCALE_PROFILE_TEST PASS checks=" + checks);
    }

    private static void check(String name, boolean condition) {
        checks++;
        if (!condition) {
            throw new AssertionError(name);
        }
    }
}
