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

    /**
     * @param mountBearInteraction true only for the bear owner when the MountBear passive is
     *                             unlocked; the bear's own mobInteract then handles mounting
     *                             (right click) and its storage screen (secondary use). The stick
     *                             rule still takes priority over this exception.
     */
    public static Action decide(boolean isMinion, boolean isOwner, boolean stickInEitherHand,
                                boolean isWorker, boolean workerHasAcceptedTool,
                                boolean mountBearInteraction) {
        if (!isMinion) {
            return Action.PASS;
        }
        if (stickInEitherHand) {
            return isOwner ? Action.DESPAWN : Action.CONSUME_WITHOUT_ACTION;
        }
        if (isWorker && isOwner && workerHasAcceptedTool) {
            return Action.ALLOW_WORKER_TOOL;
        }
        if (isOwner && mountBearInteraction) {
            return Action.PASS;
        }
        return Action.CONSUME_WITHOUT_ACTION;
    }
}
