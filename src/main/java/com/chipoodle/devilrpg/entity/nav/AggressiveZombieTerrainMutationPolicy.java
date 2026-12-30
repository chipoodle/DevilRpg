package com.chipoodle.devilrpg.entity.nav;

/**
 * Terrain modification is an explicit siege capability, not a generic zombie traversal ability.
 *
 * <p>Ordinary action-RPG enemies may navigate around obstacles and use ordinary walk/jump/drop
 * transitions, but they must not mine player blocks or place cobblestone steps/bridges while
 * pursuing a player. The legacy siege movement actions are enabled only while the entity carries
 * an active, non-negative world siege index.</p>
 */
public final class AggressiveZombieTerrainMutationPolicy {
    private AggressiveZombieTerrainMutationPolicy() {
    }

    public static boolean mayModifyTerrain(final int worldSiegeIndex) {
        return worldSiegeIndex >= 0;
    }
}
