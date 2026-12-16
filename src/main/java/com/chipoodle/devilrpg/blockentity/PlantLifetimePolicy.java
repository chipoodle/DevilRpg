package com.chipoodle.devilrpg.blockentity;

/**
 * Reloj común de las plantas con tiempo de vida (Mana Berry, Arcane Seed, lianas, liquen y
 * santuario). Combina el gameTime (mecánica normal mientras el mundo tickea) con el reloj real
 * (para que el tiempo transcurrido mientras la partida estuvo cerrada o el chunk descargado también
 * cuente). La duración sigue expresada en ticks; 50 ms = 1 tick.
 */
public final class PlantLifetimePolicy {
    public static final String NBT_GAME_TIME = "timeOfCreation";
    public static final String NBT_REAL_TIME = "timeOfCreationRealMs";
    public static final long MILLIS_PER_TICK = 50L;

    private PlantLifetimePolicy() {
    }

    /**
     * Reloj real equivalente para una planta guardada por una versión anterior que no tenía el
     * timestamp real: se ancla al gameTime ya transcurrido y desde ahí cuenta el tiempo real.
     */
    public static long baselineRealCreation(long gameNow, long gameCreation, long realNow) {
        long gameElapsed = Math.max(0L, gameNow - gameCreation);
        long maxTicks = Math.max(0L, realNow / MILLIS_PER_TICK);
        long bounded = Math.min(gameElapsed, maxTicks);
        return realNow - bounded * MILLIS_PER_TICK;
    }

    /**
     * Ticks efectivos transcurridos. Si el mundo no ha tickeado (partida cerrada) o el chunk estuvo
     * descargado, manda el reloj real; si el gameTime avanzó más (por ejemplo /time add), manda el
     * gameTime. Nunca devuelve negativo si el reloj del sistema retrocede.
     */
    public static long elapsedTicks(long gameNow, long gameCreation, long realNow, Long realCreation) {
        long gameElapsed = Math.max(0L, gameNow - gameCreation);
        long realElapsed = realCreation == null
                ? 0L
                : Math.max(0L, (realNow - realCreation) / MILLIS_PER_TICK);
        return Math.max(gameElapsed, realElapsed);
    }

    /** Etapa de decadencia 0..3, o 4 cuando ya expiró. */
    public static int decayStage(long elapsedTicks, long durationTicks) {
        if (durationTicks <= 0L || elapsedTicks >= durationTicks) {
            return 4;
        }
        long stage = (elapsedTicks * 4L) / durationTicks;
        return (int) Math.max(0L, Math.min(4L, stage));
    }

    /** Misma condición que el histórico "timeOfCreation + duration < gameTime". */
    public static boolean expired(long elapsedTicks, long durationTicks) {
        return elapsedTicks > durationTicks;
    }
}
