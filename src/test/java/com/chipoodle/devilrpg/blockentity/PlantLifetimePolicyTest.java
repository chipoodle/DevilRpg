package com.chipoodle.devilrpg.blockentity;

public final class PlantLifetimePolicyTest {
    private static int checks;

    public static void main(String[] args) {
        long realNow = 2_000_000L;
        long realCreation = realNow - 1_000L * PlantLifetimePolicy.MILLIS_PER_TICK;

        check("gameTime counts while the world ticks",
                PlantLifetimePolicy.elapsedTicks(900L, 700L, realNow, realCreation) == 1_000L);

        // Escenario del usuario: el juego estuvo cerrado 10 minutos; gameTime no avanzó, el reloj real sí.
        long offlineNow = 1_000L;
        long offlineCreationReal = realNow - 600_000L;
        check("real clock counts time while the game is closed",
                PlantLifetimePolicy.elapsedTicks(offlineNow, 900L, realNow, offlineCreationReal)
                        == 600_000L / PlantLifetimePolicy.MILLIS_PER_TICK);

        check("gameTime wins if it advanced more than the real clock",
                PlantLifetimePolicy.elapsedTicks(5_000L, 1_000L, realNow,
                        realNow - 100L * PlantLifetimePolicy.MILLIS_PER_TICK) == 4_000L);

        check("a backwards system clock never produces negative elapsed time",
                PlantLifetimePolicy.elapsedTicks(900L, 900L, 1_000L, 50_000L) == 0L);

        long baseline = PlantLifetimePolicy.baselineRealCreation(1_000L, 800L, realNow);
        check("legacy plants without real timestamp preserve their gameTime age",
                PlantLifetimePolicy.elapsedTicks(1_000L, 800L, realNow, baseline) == 200L);

        check("decay stage starts at 0", PlantLifetimePolicy.decayStage(0L, 100L) == 0);
        check("decay stage reaches 1 at 25%", PlantLifetimePolicy.decayStage(25L, 100L) == 1);
        check("decay stage reaches 2 at 50%", PlantLifetimePolicy.decayStage(50L, 100L) == 2);
        check("decay stage reaches 3 at 75%", PlantLifetimePolicy.decayStage(75L, 100L) == 3);
        check("decay stage reaches 4 at 100%", PlantLifetimePolicy.decayStage(100L, 100L) == 4);
        check("decay stage stays clamped at 4 for long absences",
                PlantLifetimePolicy.decayStage(10_000_000_000L, 100L) == 4);

        check("exactly at duration still follows the historical strict expiration",
                !PlantLifetimePolicy.expired(100L, 100L));
        check("one tick past duration expires",
                PlantLifetimePolicy.expired(101L, 100L));
        check("an offline gap past duration expires",
                PlantLifetimePolicy.expired(
                        PlantLifetimePolicy.elapsedTicks(100L, 100L, realNow, realNow - 10_000L), 100L));

        System.out.println("PLANT_LIFETIME_POLICY_TEST PASS checks=" + checks);
    }

    private static void check(String description, boolean condition) {
        checks++;
        if (!condition) {
            throw new AssertionError(description);
        }
    }
}
