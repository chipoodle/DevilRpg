package com.chipoodle.devilrpg.entity.nav;

/** Regression tests for the supported-cell grounding recovery used by DROP take-off. */
public final class NavDropGroundingPolicyTest {
    private static int assertions;

    private NavDropGroundingPolicyTest() {
    }

    private static void comprobar(final String name, final boolean condition) {
        assertions++;
        if (!condition) {
            throw new AssertionError(name);
        }
    }

    public static void main(final String[] args) {
        comprobar("supported stable airborne cell requests grounding",
                NavDropGroundingPolicy.shouldNudge(false, true, true, true,
                        false, true, true, NavDropGroundingPolicy.STABLE_TICKS_REQUIRED));
        comprobar("already grounded cell does not request a nudge",
                !NavDropGroundingPolicy.shouldNudge(true, true, true, true,
                        false, true, true, 40L));
        comprobar("unsupported cell never requests grounding",
                !NavDropGroundingPolicy.shouldNudge(false, true, false, true,
                        false, true, true, 40L));
        comprobar("fluid cell never requests grounding",
                !NavDropGroundingPolicy.shouldNudge(false, true, true, true,
                        true, true, true, 40L));
        comprobar("MoveControl target is the support feet plane, not airborne Y",
                NavDropGroundingPolicy.groundingTargetY(94) == 94.0D);
        comprobar("deferred impulse applies after vanilla AI while still airborne and navigation owns movement",
                NavDropGroundingPolicy.shouldApplyDeferredNudge(true, true, false, true, true));
        comprobar("deferred impulse is skipped if vanilla AI already grounded the mob",
                !NavDropGroundingPolicy.shouldApplyDeferredNudge(true, true, true, true, true));
        comprobar("deferred impulse is skipped for dead mobs",
                !NavDropGroundingPolicy.shouldApplyDeferredNudge(true, false, false, true, true));
        comprobar("deferred impulse cannot leak into a later tick",
                !NavDropGroundingPolicy.shouldApplyDeferredNudge(true, true, false, false, true));
        comprobar("no pending impulse does nothing",
                !NavDropGroundingPolicy.shouldApplyDeferredNudge(false, true, false, true, true));
        comprobar("deferred impulse never overrides combat or retreat movement ownership",
                !NavDropGroundingPolicy.shouldApplyDeferredNudge(true, true, false, true, false));
        System.out.println("NAV_DROP_GROUNDING_POLICY_TEST: OK (" + assertions + " assertions)");
    }
}
