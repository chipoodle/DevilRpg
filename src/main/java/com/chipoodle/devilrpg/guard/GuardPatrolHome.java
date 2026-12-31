package com.chipoodle.devilrpg.guard;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.npc.Villager;

/**
 * Persistent patrol home of a guard. The home is a feet block position and is written once, the
 * first time the runtime installs the guard (or it is already authored in the structure NBT). It is
 * never derived from a village center, a warehouse or the player position.
 */
public final class GuardPatrolHome {
    private GuardPatrolHome() {
    }

    /** Returns the persisted home, or {@code null} for a guard that has never been installed. */
    public static BlockPos homeOf(Villager villager) {
        var data = villager.getPersistentData();
        if (!data.contains(GuardTags.HOME_X) || !data.contains(GuardTags.HOME_Y)
                || !data.contains(GuardTags.HOME_Z)) {
            return null;
        }
        return new BlockPos(data.getInt(GuardTags.HOME_X), data.getInt(GuardTags.HOME_Y),
                data.getInt(GuardTags.HOME_Z));
    }

    /**
     * Returns the persisted home or anchors a legacy guard (one loaded from an old world or an old
     * template) at its current feet block. An existing home is never overwritten.
     */
    public static BlockPos ensureHome(Villager villager) {
        BlockPos home = homeOf(villager);
        if (home == null) {
            home = villager.blockPosition();
            setHome(villager, home);
        }
        return home;
    }

    public static void setHome(Villager villager, BlockPos home) {
        var data = villager.getPersistentData();
        data.putInt(GuardTags.HOME_X, home.getX());
        data.putInt(GuardTags.HOME_Y, home.getY());
        data.putInt(GuardTags.HOME_Z, home.getZ());
    }
}
