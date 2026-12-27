package com.chipoodle.devilrpg.entity.nav;

import java.util.List;
import net.minecraft.core.BlockPos;

public final class NavOscillationPolicyTest {
    private NavOscillationPolicyTest() {
    }

    public static void main(String[] args) {
        BlockPos a = new BlockPos(1, 64, 1);
        BlockPos b = new BlockPos(2, 64, 1);
        BlockPos c = new BlockPos(3, 64, 1);
        BlockPos d = new BlockPos(4, 64, 1);
        BlockPos e = new BlockPos(5, 64, 1);
        BlockPos f = new BlockPos(6, 64, 1);

        NavOscillationPolicy.Evaluation fresh = NavOscillationPolicy.evaluate(
                NavOscillationPolicy.seedNewRoute(a));
        require(!fresh.oscillating() && fresh.currentCellOccurrences() == 1,
                "fresh route starts with one physical cell and no oscillation");

        NavOscillationPolicy.Evaluation shortCycle = NavOscillationPolicy.evaluate(
                List.of(a, b, a));
        require(!shortCycle.oscillating() && shortCycle.currentCellOccurrences() == 2,
                "short history cannot trigger oscillation");

        NavOscillationPolicy.Evaluation repeatedCurrent = NavOscillationPolicy.evaluate(
                List.of(a, b, c, d, a, e, f, a));
        require(repeatedCurrent.oscillating() && repeatedCurrent.currentCellOccurrences() == 3,
                "A-B-C-D-A-E-F-A detects repeated current cell in bounded window");

        NavOscillationPolicy.Evaluation differentCurrent = NavOscillationPolicy.evaluate(
                List.of(a, b, a, c, a, d, e, f));
        require(!differentCurrent.oscillating() && differentCurrent.currentCellOccurrences() == 1,
                "old repeated cell does not count when current cell differs");

        NavOscillationPolicy.Evaluation nullHistory = NavOscillationPolicy.evaluate(null);
        require(!nullHistory.oscillating() && nullHistory.currentCellOccurrences() == 0,
                "null history is fail-safe");

        System.out.println("NAV_OSCILLATION_POLICY_TEST: OK (5 assertions)");
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
