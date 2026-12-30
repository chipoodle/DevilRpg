package com.chipoodle.devilrpg.entity.nav;

/** Pure contract for terrain mutation by ordinary and siege-assigned aggressive zombies. */
public final class AggressiveZombieTerrainMutationPolicyTest {
    private static int checks;

    private AggressiveZombieTerrainMutationPolicyTest() {
    }

    public static void main(String[] args) {
        check(!AggressiveZombieTerrainMutationPolicy.mayModifyTerrain(-1),
                "ordinary aggressive zombie cannot modify terrain");
        check(!AggressiveZombieTerrainMutationPolicy.mayModifyTerrain(-2),
                "negative/unassigned siege indexes cannot modify terrain");
        check(AggressiveZombieTerrainMutationPolicy.mayModifyTerrain(0),
                "siege index zero enables siege terrain actions");
        check(AggressiveZombieTerrainMutationPolicy.mayModifyTerrain(1),
                "positive siege index enables siege terrain actions");
        check(AggressiveZombieTerrainMutationPolicy.mayModifyTerrain(Integer.MAX_VALUE),
                "valid non-negative siege index remains enabled");
        System.out.println("AggressiveZombieTerrainMutationPolicyTest PASS checks=" + checks);
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
