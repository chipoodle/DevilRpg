package com.chipoodle.devilrpg.entity;

public final class MinionInteractionPolicyTest {
    private static int checks;

    public static void main(String[] args) {
        check("clicking an owned minion empty-handed does nothing",
                action(true, true, false, false, false)
                        == MinionInteractionPolicy.Action.CONSUME_WITHOUT_ACTION);
        check("a stick despawns the owner's minion",
                action(true, true, true, false, false)
                        == MinionInteractionPolicy.Action.DESPAWN);
        check("a stick does not despawn another player's minion",
                action(true, false, true, false, false)
                        == MinionInteractionPolicy.Action.CONSUME_WITHOUT_ACTION);
        check("an ordinary item does not interact with a minion",
                action(true, true, false, false, false)
                        == MinionInteractionPolicy.Action.CONSUME_WITHOUT_ACTION);
        check("a valid tool is handed to the owned Worker Wisp",
                action(true, true, false, true, true)
                        == MinionInteractionPolicy.Action.ALLOW_WORKER_TOOL);
        check("an empty hand never retrieves a Worker Wisp tool",
                action(true, true, false, true, false)
                        == MinionInteractionPolicy.Action.CONSUME_WITHOUT_ACTION);
        check("a non-owner cannot equip another player's Worker Wisp",
                action(true, false, false, true, true)
                        == MinionInteractionPolicy.Action.CONSUME_WITHOUT_ACTION);
        check("a stick takes precedence over Worker Wisp tool transfer",
                action(true, true, true, true, true)
                        == MinionInteractionPolicy.Action.DESPAWN);
        check("ordinary entities keep their normal interaction",
                action(false, true, false, false, false)
                        == MinionInteractionPolicy.Action.PASS);

        System.out.println("MINION_INTERACTION_POLICY_TEST PASS checks=" + checks);
    }

    private static MinionInteractionPolicy.Action action(boolean minion, boolean owner, boolean stick,
                                                          boolean worker, boolean validTool) {
        return MinionInteractionPolicy.decide(minion, owner, stick, worker, validTool);
    }

    private static void check(String description, boolean condition) {
        checks++;
        if (!condition) {
            throw new AssertionError(description);
        }
    }
}
