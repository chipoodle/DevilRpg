package com.chipoodle.devilrpg.entity.goal;

/** Política pura de distancia para que el arquero no se quede disparando a quemarropa. */
public final class GuardArcherRangePolicy {

    /** Si el enemigo entra en este radio, el arquero se repliega. */
    public static final double MIN_RANGE = 8.0D;

    /** A partir de este radio, el arquero avanza para recuperar alcance. */
    public static final double MAX_RANGE = 15.0D;

    /** Paso corto de repliegue: vuelve a quedar dentro de la banda de disparo sin salir de la muralla. */
    public static final double RETREAT_STEP = 4.0D;

    public enum Action {
        RETREAT,
        HOLD,
        APPROACH
    }

    public static Action actionForDistance(double distance) {
        if (!Double.isFinite(distance) || distance < 0.0D) {
            return Action.HOLD;
        }
        if (distance < MIN_RANGE) {
            return Action.RETREAT;
        }
        if (distance > MAX_RANGE) {
            return Action.APPROACH;
        }
        return Action.HOLD;
    }

    private GuardArcherRangePolicy() {
    }
}
