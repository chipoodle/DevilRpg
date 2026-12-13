package com.chipoodle.devilrpg.entity.nav;

public final class NavLeapPolicyTest {
    public static void main(String[] args) {
        check("leap requires no remaining terrain action",
                !eligible(false, true, 3, 0.0D, 20.0D));
        check("grounded zombie with clear supported landing can leap",
                eligible(true, true, 2, 0.0D, 20.0D));
        check("airborne zombie cannot start another leap",
                !NavLeapPolicy.mayStart(true, false, true, true, true, true,
                        true, true, 3.0D, 0, 20.0D, 0.0D));
        check("cooldown prevents leap spam",
                !NavLeapPolicy.mayStart(true, true, true, false, true, true,
                        true, true, 3.0D, 0, 20.0D, 0.0D));
        check("unloaded landing is rejected",
                !NavLeapPolicy.mayStart(true, true, true, true, false, true,
                        true, true, 3.0D, 0, 20.0D, 0.0D));
        check("blocked ballistic corridor is rejected",
                !NavLeapPolicy.mayStart(true, true, true, true, true, false,
                        true, true, 3.0D, 0, 20.0D, 0.0D));
        check("unsupported landing is rejected",
                !NavLeapPolicy.mayStart(true, true, true, true, true, true,
                        false, true, 3.0D, 0, 20.0D, 0.0D));
        check("body must fit landing cell",
                !NavLeapPolicy.mayStart(true, true, true, true, true, true,
                        true, false, 3.0D, 0, 20.0D, 0.0D));
        check("horizontal leap must make useful progress",
                !NavLeapPolicy.mayStart(true, true, true, true, true, true,
                        true, true, 1.0D, 0, 20.0D, 0.0D));
        check("horizontal range is bounded",
                !NavLeapPolicy.mayStart(true, true, true, true, true, true,
                        true, true, 6.0D, 0, 20.0D, 0.0D));
        check("ascent is capped at two blocks",
                !NavLeapPolicy.mayStart(true, true, true, true, true, true,
                        true, true, 3.0D, 3, 20.0D, 0.0D));
        check("descent beyond ten blocks is rejected",
                !NavLeapPolicy.mayStart(true, true, true, true, true, true,
                        true, true, 3.0D, -11, 30.0D, 0.0D));
        check("ten-block descent is allowed when the damage budget and reserve are satisfied",
                eligible(true, true, -10, 10.0D, 26.01D));
        check("predicted damage above ten HP is rejected independently of health reserve",
                !eligible(true, true, -10, 10.01D, 30.0D));
        check("health exactly equal to damage plus reserve is rejected",
                !eligible(true, true, -10, 10.0D, 26.0D));
        check("health strictly above damage plus reserve is accepted",
                eligible(true, true, -10, 10.0D, 26.01D));
        check("fall damage starts only beyond three blocks",
                NavLeapPolicy.predictedFallDamage(2.5D, 0.0D) == 0.0D);
        check("bounded vanilla fall damage is permitted when health reserve remains",
                eligible(true, true, -4, 3.8D, 20.0D));
        check("apex estimate is positive and bounded",
                NavLeapPolicy.predictedApexHeight() > 2.0D
                        && NavLeapPolicy.predictedApexHeight() < 4.0D);
        System.out.println("NAV_LEAP_POLICY_TEST: OK (19 assertions)");
    }

    private static boolean eligible(boolean noTerrainAction, boolean grounded,
                                    int verticalDelta, double damage, double health) {
        return NavLeapPolicy.mayStart(true, grounded, noTerrainAction, true, true, true,
                true, true, 3.0D, verticalDelta, health, damage);
    }

    private static void check(String description, boolean condition) {
        if (!condition) throw new AssertionError(description);
    }
}
