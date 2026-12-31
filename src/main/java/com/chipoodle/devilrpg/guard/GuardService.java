package com.chipoodle.devilrpg.guard;

import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.ai.goal.WrappedGoal;

import java.util.List;

/** Independent runtime entry points for the retained guard system. */
public final class GuardService {
    /** Priority 3: same SECURITY tier used before the village removal. */
    private static final int GUARD_PRIORITY = 3;
    private static final String LEGACY_GOAL = "com.chipoodle.devilrpg.entity.goal.VillagerGuardGoal";

    private GuardService() {
    }

    /**
     * Independent recruitment API for a future owner-approved acquisition mechanic. This refactor
     * deliberately adds no menu, command, tactical order or recruitment cost. The legacy
     * VillageGenerator was the only production caller that created new guards; that path is now
     * disabled, so this method is the clean seam for a later mechanic.
     */
    public static void recruit(Villager villager, int role) {
        GuardIdentity.marcar(villager, role);
        GuardLoadout.provisionRecruit(villager);
        installGuardRuntime(villager);
    }

    public static boolean installGuardRuntime(Villager villager) {
        if (!GuardIdentity.esGuardia(villager)) {
            return false;
        }
        villager.setPersistenceRequired();
        GuardIdentity.sincronizarMarcaDeGuardia(villager);
        GuardProgression.apply(villager);
        GuardLoadout.ensureBaseline(villager);
        GuardNavigation.calm(villager);
        // A guard without a persisted home (legacy guard or fresh template guard) adopts its current
        // feet block in world coordinates. An existing home is never overwritten.
        GuardPatrolHome.ensureHome(villager);
        ensureCombatGoal(villager);
        return true;
    }

    static void ensureCombatGoal(Villager villager) {
        List<WrappedGoal> goals = List.copyOf(villager.goalSelector.getAvailableGoals());
        for (WrappedGoal wrapped : goals) {
            if (wrapped.getGoal() instanceof GuardCombatGoal) {
                return;
            }
        }
        // The legacy goal is retained only as a source-compatibility facade for old A2 fixtures;
        // production must never run it, because it navigates through village walls/warehouses.
        for (WrappedGoal wrapped : goals) {
            if (wrapped.getGoal().getClass().getName().equals(LEGACY_GOAL)) {
                villager.goalSelector.removeGoal(wrapped.getGoal());
            }
        }
        villager.goalSelector.addGoal(GUARD_PRIORITY, new GuardCombatGoal(villager));
    }
}
