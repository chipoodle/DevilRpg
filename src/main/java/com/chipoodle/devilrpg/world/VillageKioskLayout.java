package com.chipoodle.devilrpg.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import java.util.ArrayList;
import java.util.List;

/**
 * <b>Geometría pura del kiosco antiguo de la plaza</b> (la estructura de piedra tallada que el obelisco sustituye).
 *
 * <p>Se separa de {@link VillageGenerator} a propósito: así la huella se puede probar sin mundo ni registro de
 * bloques (el generador tiene campos estáticos que inicializan bloques de Minecraft). La retirada real
 * ({@link VillageGenerator#desmontarKiosco}) usa estas piezas y solo borra una celda si su bloque es exactamente el
 * que el kiosco puso.
 *
 * <p>Composición (120 piezas): plataforma 7×7, cuatro escaleras de entrada, cuatro postes de 4 de alto, tejado 7×7,
 * la campana central y el farol colgado.
 */
public final class VillageKioskLayout {

    /** Radio de la plataforma del kiosco: 3 ⇒ 7×7. */
    public static final int RADIO = 3;
    /** Altura de los cuatro postes sobre la plataforma. */
    public static final int POSTE = 4;

    /** Tipo de pieza (sin estado de bloque). */
    public enum Tipo { PIEDRA, ESCALERA, CAMPANA, FAROL }

    /** Pieza del kiosco: posición, tipo y orientación si es escalera. */
    public record Pieza(BlockPos pos, Tipo tipo, Direction facing) {
    }

    private VillageKioskLayout() {
    }

    /** Las 120 piezas del kiosco antiguo construido a {@code nivel}. */
    public static List<Pieza> piezas(BlockPos center, int nivel) {
        int r = RADIO;
        int cx = center.getX();
        int cz = center.getZ();
        List<Pieza> piezas = new ArrayList<>(128);
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                piezas.add(new Pieza(new BlockPos(cx + dx, nivel, cz + dz), Tipo.PIEDRA, null));
            }
        }
        piezas.add(new Pieza(new BlockPos(cx - r - 1, nivel, cz), Tipo.ESCALERA, Direction.EAST));
        piezas.add(new Pieza(new BlockPos(cx + r + 1, nivel, cz), Tipo.ESCALERA, Direction.WEST));
        piezas.add(new Pieza(new BlockPos(cx, nivel, cz - r - 1), Tipo.ESCALERA, Direction.SOUTH));
        piezas.add(new Pieza(new BlockPos(cx, nivel, cz + r + 1), Tipo.ESCALERA, Direction.NORTH));
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                for (int i = 1; i <= POSTE; i++) {
                    piezas.add(new Pieza(new BlockPos(cx + sx * r, nivel + i, cz + sz * r), Tipo.PIEDRA, null));
                }
            }
        }
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                piezas.add(new Pieza(new BlockPos(cx + dx, nivel + POSTE + 1, cz + dz), Tipo.PIEDRA, null));
            }
        }
        piezas.add(new Pieza(new BlockPos(cx, nivel + 1, cz), Tipo.CAMPANA, Direction.SOUTH));
        piezas.add(new Pieza(new BlockPos(cx, nivel + POSTE, cz), Tipo.FAROL, null));
        return List.copyOf(piezas);
    }

    /** Solo las posiciones (para conteos y pruebas). */
    public static List<BlockPos> huella(BlockPos center, int nivel) {
        return piezas(center, nivel).stream().map(Pieza::pos).toList();
    }
}
