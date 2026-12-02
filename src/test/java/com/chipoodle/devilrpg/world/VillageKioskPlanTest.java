package com.chipoodle.devilrpg.world;

import net.minecraft.core.BlockPos;

import java.util.HashSet;
import java.util.List;

/**
 * Prueba pura de la geometría del kiosco antiguo y de su retirada: el plano debe cubrir EXACTAMENTE la estructura de
 * piedra tallada (120 piezas), y las únicas celdas que comparte con el obelisco son las tres de la columna central que
 * el monumento sustituye (campana, farol y piedra del centro del tejado). Todo lo demás debe poder retirarse.
 */
public final class VillageKioskPlanTest {

    private static int fallos;

    public static void main(String[] args) {
        BlockPos center = new BlockPos(661, 78, 533);
        int nivel = 78;
        List<BlockPos> huella = VillageKioskLayout.huella(center, nivel);

        check(huella.size() == 120, "el kiosco consta de 120 piezas (49+49+16+4+2)");
        check(new HashSet<>(huella).size() == huella.size(), "no hay posiciones duplicadas en el plano");

        check(huella.contains(new BlockPos(center.getX() - 3, nivel, center.getZ() - 3)), "esquina de la plataforma");
        check(huella.contains(new BlockPos(center.getX() + 3, nivel + 4, center.getZ() + 3)),
                "poste a 4 de alto en la esquina");
        check(huella.contains(new BlockPos(center.getX(), nivel + 5, center.getZ())), "centro del tejado");
        check(huella.contains(new BlockPos(center.getX() - 4, nivel, center.getZ())), "escalera oeste de entrada");
        check(huella.contains(new BlockPos(center.getX(), nivel, center.getZ() + 4)), "escalera sur de entrada");
        check(huella.contains(new BlockPos(center.getX(), nivel + 1, center.getZ())), "campana central");
        check(huella.contains(new BlockPos(center.getX(), nivel + 4, center.getZ())), "farol central");

        List<VillageObeliskLayout.Cell> obelisco = VillageObeliskLayout.cells(
                new BlockPos(center.getX(), nivel, center.getZ()), nivel);
        long compartidas = huella.stream()
                .filter(pos -> obelisco.stream().anyMatch(cell -> cell.pos().equals(pos)))
                .count();
        check(compartidas == 3, "solo comparte con el obelisco la campana, el farol y la piedra del tejado");

        boolean fueraDelObelisco = huella.stream().filter(pos -> obelisco.stream()
                        .noneMatch(cell -> cell.pos().equals(pos)))
                .allMatch(pos -> Math.abs(pos.getY() - nivel) <= 5);
        check(fueraDelObelisco, "las piezas retirables están en la banda del kiosco (cota..cota+5)");

        if (fallos > 0) {
            System.out.println("VILLAGE_KIOSK_PLAN_TEST: FAIL (" + fallos + ")");
            throw new IllegalStateException("fallos=" + fallos);
        }
        System.out.println("VILLAGE_KIOSK_PLAN_TEST: OK (10 assertions)");
    }

    private static void check(boolean ok, String que) {
        if (!ok) {
            fallos++;
            System.out.println("FAIL: " + que);
        } else {
            System.out.println("ok: " + que);
        }
    }

    private VillageKioskPlanTest() {
    }
}
