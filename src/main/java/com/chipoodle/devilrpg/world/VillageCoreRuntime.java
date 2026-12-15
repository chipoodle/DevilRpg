package com.chipoodle.devilrpg.world;

import com.chipoodle.devilrpg.block.VillageCoreBlock;
import com.chipoodle.devilrpg.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Runtime (solo servidor) del núcleo de aldea: <b>única autoridad</b> del daño y del estado visual del obelisco.
 * <p>
 * La integridad persistida vive en {@link VillageSavedData} y no se escribe desde ningún otro sitio: esta clase
 * <b>valida</b> que el golpe va contra el núcleo registrado y delega la resta en
 * {@link VillageSavedData#damageCore(int, int)}, que además marca {@code occupied} de forma atómica al llegar a 0.
 * El resultado ({@code applied/integrity/stage}) lo usa el asaltante para decidir si entra en ocupación.
 * <p>
 * El estado visual ({@code STAGE}) de las 24 celdas se sincroniza del lado del servidor con
 * {@link Block#UPDATE_CLIENTS}: el blockstate se envía a los clientes pero no se disparan actualizaciones de
 * vecinos (nadie tiene que reaccionar a un cambio de etapa).
 */
public final class VillageCoreRuntime {

    /** Resultado de un intento de daño. {@code integrity}/{@code stage} son el estado persistido tras el intento. */
    public record DamageResult(boolean applied, int integrity, int stage) {}

    private VillageCoreRuntime() {
    }

    /**
     * Aplica {@code amount} de daño al núcleo registrado de la aldea {@code index} <b>solo si</b> la posición que
     * pasa el asaltante es exactamente la persistida, el núcleo no está caído, el chunk está cargado y la celda
     * sigue siendo el bloque del mod. Nunca escribe integridad: eso es competencia exclusiva de
     * {@link VillageSavedData#damageCore(int, int)}.
     *
     * @return si el golpe se aplicó de verdad y el estado resultante (los rechazos devuelven el estado actual)
     */
    public static DamageResult damage(ServerLevel level, int index, BlockPos corePos, int amount) {
        if (!Boolean.getBoolean("devilrpg.legacyVillageRuntime")) {
            return new DamageResult(false, 0, 0);
        }
        VillageSavedData saved = VillageSavedData.get(level);
        if (corePos == null) {
            return current(saved, index);
        }
        BlockPos persisted = saved.getCorePos(index);
        if (persisted == null || !persisted.equals(corePos)) {
            return current(saved, index);
        }
        if (saved.coreState(index) == VillageSavedData.CoreState.FALLEN) {
            return current(saved, index);
        }
        if (!level.hasChunkAt(corePos)) {
            return current(saved, index);
        }
        if (!level.getBlockState(corePos).is(ModBlocks.VILLAGE_CORE_BLOCK.get())) {
            return current(saved, index);
        }
        int before = saved.getCoreIntegrity(index);
        int beforeStage = VillageCorePolicy.stageFor(before, saved.getCoreMax(index));
        int after = saved.damageCore(index, amount); // AUTORIDAD ÚNICA (marca occupied al llegar a 0)
        int stage = VillageCorePolicy.stageFor(after, saved.getCoreMax(index));
        boolean applied = after != before;
        if (applied && stage != beforeStage) {
            syncStage(level, index, stage);
        }
        return new DamageResult(applied, after, stage);
    }

    /**
     * Escribe {@code stage} en todas las celdas del obelisco que existan en el mundo. Se salta los chunks
     * descargados, las celdas ausentes y cualquier bloque que no sea el núcleo del mod; <b>conserva la PART</b>
     * (solo cambia {@code STAGE}).
     *
     * @return cuántas celdas se escribieron
     */
    public static int syncStage(ServerLevel level, int index, int stage) {
        VillageSavedData saved = VillageSavedData.get(level);
        BlockPos center = saved.getCentre(index);
        if (center == null) {
            return 0;
        }
        // El nivel del obelisco es el del núcleo persistido (su BASE está en nivel+1); la cota medida puede haber
        // derivado un bloque y entonces la etapa se escribiría en celdas que no son el monumento.
        BlockPos core = saved.getCorePos(index);
        int nivel = core != null ? core.getY() - 1 : VillageGenerator.cotaDeLaPlaza(level, center);
        int bounded = VillageCorePolicy.clamp(stage, 0, 2);
        int written = 0;
        for (VillageObeliskLayout.Cell cell : VillageObeliskLayout.cells(center, nivel)) {
            BlockPos pos = cell.pos();
            if (!level.hasChunkAt(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (!state.is(ModBlocks.VILLAGE_CORE_BLOCK.get()) || !state.hasProperty(VillageCoreBlock.STAGE)) {
                continue;
            }
            if (state.getValue(VillageCoreBlock.STAGE) == bounded) {
                continue;
            }
            level.setBlock(pos, state.setValue(VillageCoreBlock.STAGE, bounded), Block.UPDATE_CLIENTS);
            written++;
        }
        return written;
    }

    /**
     * Comparación del estado visible contra la integridad persistida y resincronización si no coinciden.
     * <p>
     * Mira la celda BASE primero (camino barato: es la que siempre existe y la que lleva el BlockEntity) y, si
     * coincide, revisa las demás celdas presentes en el mundo: así un guardado a medias que dejó una sola celda con
     * la etapa vieja también se corrige. Se salta los chunks descargados (no se cargan por mirar), así que el coste
     * es como mucho 24 lecturas de bloque y solo hay escritura cuando hay desajuste real.
     *
     * @return {@code true} si se lanzó una resincronización completa (había desajuste)
     */
    public static boolean reconcile(ServerLevel level, int index) {
        VillageSavedData saved = VillageSavedData.get(level);
        if (saved.getCorePos(index) == null) {
            return false; // sin núcleo registrado no hay nada que reconciliar (no se inventan bloques)
        }
        BlockPos center = saved.getCentre(index);
        if (center == null) {
            return false;
        }
        BlockPos core = saved.getCorePos(index);
        int nivel = core != null ? core.getY() - 1 : VillageGenerator.cotaDeLaPlaza(level, center);
        int expected = VillageCorePolicy.stageFor(saved.getCoreIntegrity(index), saved.getCoreMax(index));
        boolean mismatch = false;
        for (VillageObeliskLayout.Cell cell : VillageObeliskLayout.cells(center, nivel)) {
            BlockPos pos = cell.pos();
            if (!level.hasChunkAt(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (!state.is(ModBlocks.VILLAGE_CORE_BLOCK.get()) || !state.hasProperty(VillageCoreBlock.STAGE)) {
                continue;
            }
            if (state.getValue(VillageCoreBlock.STAGE) != expected) {
                mismatch = true;
                break;
            }
        }
        if (!mismatch) {
            return false; // ya coincide: no se toca el mundo
        }
        syncStage(level, index, expected);
        return true;
    }

    /** Estado actual (integridad + etapa) para un golpe rechazado, sin escribir nada. */
    private static DamageResult current(VillageSavedData saved, int index) {
        int integrity = saved.getCoreIntegrity(index);
        return new DamageResult(false, integrity,
                VillageCorePolicy.stageFor(integrity, saved.getCoreMax(index)));
    }
}
