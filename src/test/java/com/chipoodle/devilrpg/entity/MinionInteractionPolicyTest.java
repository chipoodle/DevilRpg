package com.chipoodle.devilrpg.entity;

public final class MinionInteractionPolicyTest {
    private static int checks;

    public static void main(String[] args) {
        check("clicking an owned minion empty-handed does nothing",
                action(true, true, false, false, false, false)
                        == MinionInteractionPolicy.Action.CONSUME_WITHOUT_ACTION);
        check("a stick despawns the owner's minion",
                action(true, true, true, false, false, false)
                        == MinionInteractionPolicy.Action.DESPAWN);
        check("a stick does not despawn another player's minion",
                action(true, false, true, false, false, false)
                        == MinionInteractionPolicy.Action.CONSUME_WITHOUT_ACTION);
        check("an ordinary item does not interact with a minion",
                action(true, true, false, false, false, false)
                        == MinionInteractionPolicy.Action.CONSUME_WITHOUT_ACTION);
        check("a valid tool is handed to the owned Worker Wisp",
                action(true, true, false, true, true, false)
                        == MinionInteractionPolicy.Action.ALLOW_WORKER_TOOL);
        check("an empty hand never retrieves a Worker Wisp tool",
                action(true, true, false, true, false, false)
                        == MinionInteractionPolicy.Action.CONSUME_WITHOUT_ACTION);
        check("a non-owner cannot equip another player's Worker Wisp",
                action(true, false, false, true, true, false)
                        == MinionInteractionPolicy.Action.CONSUME_WITHOUT_ACTION);
        check("a stick takes precedence over Worker Wisp tool transfer",
                action(true, true, true, true, true, false)
                        == MinionInteractionPolicy.Action.DESPAWN);
        check("ordinary entities keep their normal interaction",
                action(false, true, false, false, false, false)
                        == MinionInteractionPolicy.Action.PASS);
        check("the owner's bear with MountBear unlocked keeps its own interaction",
                action(true, true, false, false, false, true)
                        == MinionInteractionPolicy.Action.PASS);
        check("a non-owner cannot use another player's bear mount interaction",
                action(true, false, false, false, false, true)
                        == MinionInteractionPolicy.Action.CONSUME_WITHOUT_ACTION);
        check("a bear without MountBear unlocked still consumes the right click",
                action(true, true, false, false, false, false)
                        == MinionInteractionPolicy.Action.CONSUME_WITHOUT_ACTION);
        check("a stick still dismisses the owner's mountable bear",
                action(true, true, true, false, false, true)
                        == MinionInteractionPolicy.Action.DESPAWN);
        check("a non-owner's stick does not dismiss the mountable bear",
                action(true, false, true, false, false, true)
                        == MinionInteractionPolicy.Action.CONSUME_WITHOUT_ACTION);
        check("a stick cannot be replaced by the mount interaction",
                action(true, true, true, true, true, true)
                        == MinionInteractionPolicy.Action.DESPAWN);

        System.out.println("MINION_INTERACTION_POLICY_TEST PASS checks=" + checks);
    }

    private static MinionInteractionPolicy.Action action(boolean minion, boolean owner, boolean stick,
                                                          boolean worker, boolean validTool, boolean mountBear) {
        return MinionInteractionPolicy.decide(minion, owner, stick, worker, validTool, mountBear);
    }

    private static void check(String description, boolean condition) {
        checks++;
        if (!condition) {
            throw new AssertionError(description);
        }
    }
}
