package com.chipoodle.devilrpg.entity.nav;

/** Regresión de la celda pisable y la búsqueda vertical acotada del waypoint. */
public final class NavWaypointCellPolicyTest {

    private static int assertions;

    public static void main(String[] args) {
        comprobar("plano transitable", true,
                NavWaypointCellPolicy.isStandable(false, false, false, false, true));
        comprobar("sin soporte no es transitable", false,
                NavWaypointCellPolicy.isStandable(false, false, false, false, false));
        comprobar("pies con colisión no es transitable", false,
                NavWaypointCellPolicy.isStandable(true, false, false, false, true));
        comprobar("cabeza con colisión no es transitable", false,
                NavWaypointCellPolicy.isStandable(false, true, false, false, true));
        comprobar("pies en fluido no es transitable", false,
                NavWaypointCellPolicy.isStandable(false, false, true, false, true));
        comprobar("cabeza en fluido no es transitable", false,
                NavWaypointCellPolicy.isStandable(false, false, false, true, true));
        comprobar("orilla sumergida con soporte solido no es rellano seco", false,
                NavWaypointCellPolicy.isStandable(false, false, true, false, true));

        comprobar("elige la Y base si ya es válida", 0,
                NavWaypointCellPolicy.nearestVerticalOffset(70, 4, 4, y -> y == 70));
        comprobar("busca una celda válida por encima", 2,
                NavWaypointCellPolicy.nearestVerticalOffset(70, 4, 4, y -> y == 72));
        comprobar("busca una celda válida por debajo", -2,
                NavWaypointCellPolicy.nearestVerticalOffset(70, 4, 4, y -> y == 68));
        comprobar("prefiere la primera celda por encima a la de abajo", 1,
                NavWaypointCellPolicy.nearestVerticalOffset(70, 4, 4, y -> y == 69 || y == 71));

        comprobar("no sale de maxUp", NavWaypointCellPolicy.NO_VALID_OFFSET,
                NavWaypointCellPolicy.nearestVerticalOffset(70, 2, 2, y -> y == 80));
        comprobar("no sale de maxDown", NavWaypointCellPolicy.NO_VALID_OFFSET,
                NavWaypointCellPolicy.nearestVerticalOffset(70, 2, 2, y -> y == 60));
        comprobar("sin celda válida devuelve sentinela", NavWaypointCellPolicy.NO_VALID_OFFSET,
                NavWaypointCellPolicy.nearestVerticalOffset(70, 4, 4, y -> false));
        comprobar("límites inválidos devuelven sentinela", NavWaypointCellPolicy.NO_VALID_OFFSET,
                NavWaypointCellPolicy.nearestVerticalOffset(70, -1, 4, y -> true));

        System.out.println("NAV_WAYPOINT_CELL_POLICY_TEST: OK (" + assertions + " assertions)");
    }

    private static void comprobar(String name, boolean esperado, boolean real) {
        assertions++;
        if (esperado != real) {
            throw new AssertionError(name + ": esperado=" + esperado + ", real=" + real);
        }
    }

    private static void comprobar(String name, int esperado, int real) {
        assertions++;
        if (esperado != real) {
            throw new AssertionError(name + ": esperado=" + esperado + ", real=" + real);
        }
    }
}
