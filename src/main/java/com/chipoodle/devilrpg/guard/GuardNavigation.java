package com.chipoodle.devilrpg.guard;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.npc.Villager;

/**
 * Brain-based movement for guards. This replaces the old VillageManager navigation helpers:
 * no village center, wall, gate, warehouse or lair coordinate is consulted.
 */
public final class GuardNavigation {
    private GuardNavigation() {
    }

    public static void walkTo(Villager villager, BlockPos target, float speed) {
        if (target == null) {
            return;
        }
        calm(villager);
        villager.getBrain().setMemory(MemoryModuleType.WALK_TARGET,
                new WalkTarget(new BlockPosTracker(target), speed, 1));
    }

    public static void stop(Villager villager) {
        villager.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        villager.getBrain().eraseMemory(MemoryModuleType.LOOK_TARGET);
        villager.getNavigation().stop();
    }

    /** Stops the vanilla panic reflex that makes a hit villager run away instead of fighting. */
    public static void calm(Villager villager) {
        villager.getBrain().eraseMemory(MemoryModuleType.HURT_BY);
        villager.getBrain().eraseMemory(MemoryModuleType.HURT_BY_ENTITY);
        // Guards are not merchants: prevent vanilla ShowTradesToPlayer from swapping/clearing the
        // guard's weapon while a nearby player looks at it.
        villager.getBrain().eraseMemory(MemoryModuleType.INTERACTION_TARGET);
    }
}
