package com.chipoodle.devilrpg.guard;

import com.chipoodle.devilrpg.init.ModCapabilities;
import net.minecraft.world.entity.npc.Villager;

/** Guard role identity and the synchronized client mark (same NBT and attachment contract as before). */
public final class GuardIdentity {
    public static final int ESPADACHIN = 0;
    public static final int ARQUERO = 1;
    /** Client attachment encoding: 0 = not a guard, 1 = swordsman, 2 = archer. */
    private static final int ARCHER_SYNCED = 2;

    private GuardIdentity() {
    }

    public static boolean esGuardia(Villager villager) {
        boolean persistida = villager.getPersistentData().getBoolean(GuardTags.GUARD);
        // Preserve the short-circuit: a server-side persisted guard does not need a client attachment lookup.
        return persistida || esGuardia(false, guardaSincronizada(villager));
    }

    /** Pure form of the persisted-NBT / synchronized-attachment guard predicate. */
    static boolean esGuardia(boolean persistida, Integer sincronizada) {
        return persistida || (sincronizada != null && sincronizada > 0);
    }

    /** Returns -1 for an ordinary villager; positive attachment marks map to their legacy guard role. */
    static int tipoDeMarcaSincronizada(int sincronizada) {
        if (sincronizada <= 0) {
            return -1;
        }
        return sincronizada == ARCHER_SYNCED ? ARQUERO : ESPADACHIN;
    }

    /** Client attachment contract: 0 = vanilla, 1 = swordsman, 2 = archer. */
    static int marcaSincronizada(boolean guardiaPersistida, int tipoPersistido) {
        return guardiaPersistida ? (tipoPersistido == ARQUERO ? ARCHER_SYNCED : 1) : 0;
    }

    public static int tipoDe(Villager villager) {
        int sincronizada = guardaSincronizada(villager);
        int tipo = tipoDeMarcaSincronizada(sincronizada);
        if (tipo >= 0) {
            return tipo;
        }
        return villager.getPersistentData().getInt(GuardTags.TYPE);
    }
    private static int guardaSincronizada(Villager villager) {
        Integer dato = villager.getExistingDataOrNull(ModCapabilities.VILLAGER_GUARD);
        return dato == null ? 0 : dato;
    }

    public static void sincronizarMarcaDeGuardia(Villager villager) {
        int nuevo = marcaSincronizada(villager.getPersistentData().getBoolean(GuardTags.GUARD),
                villager.getPersistentData().getInt(GuardTags.TYPE));
        if (guardaSincronizada(villager) != nuevo) {
            villager.setData(ModCapabilities.VILLAGER_GUARD, nuevo);
        }
    }

    public static void marcar(Villager villager, int tipo) {
        villager.getPersistentData().putBoolean(GuardTags.GUARD, true);
        villager.getPersistentData().putInt(GuardTags.TYPE, tipo == ARQUERO ? ARQUERO : ESPADACHIN);
        if (!villager.getPersistentData().contains(GuardTags.POST)) {
            villager.getPersistentData().putInt(GuardTags.POST, 0);
        }
        sincronizarMarcaDeGuardia(villager);
    }
}
