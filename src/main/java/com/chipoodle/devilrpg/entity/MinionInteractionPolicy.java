package com.chipoodle.devilrpg.entity;

/** Pure right-click routing rules for owned minions. */
public final class MinionInteractionPolicy {
    public enum Action {
        PASS,
        CONSUME_WITHOUT_ACTION,
        ALLOW_WORKER_TOOL,
        DESPAWN
    }

    private MinionInteractionPolicy() {
    }

    public static Action decide(boolean isMinion, boolean isOwner, boolean stickInEitherHand,
                                boolean isWorker, boolean workerHasAcceptedTool) {
        if (!isMinion) {
            return Action.PASS;
        }
        if (stickInEitherHand) {
            return isOwner ? Action.DESPAWN : Action.CONSUME_WITHOUT_ACTION;
        }
        if (isWorker && isOwner && workerHasAcceptedTool) {
            return Action.ALLOW_WORKER_TOOL;
        }
        return Action.CONSUME_WITHOUT_ACTION;
    }
}
