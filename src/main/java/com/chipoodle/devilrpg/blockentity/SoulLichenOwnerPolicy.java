package com.chipoodle.devilrpg.blockentity;

import java.util.UUID;
import java.util.function.Function;

/** Per-block owner identity rules for Soul Lichen. */
public final class SoulLichenOwnerPolicy {
    private SoulLichenOwnerPolicy() {
    }

    /** Existing faces keep their owner; a new lichen block inherits the spreading source owner. */
    public static UUID ownerForPlacement(UUID existingOwner, UUID incomingOwner) {
        return existingOwner != null ? existingOwner : incomingOwner;
    }

    /** An absent owner (legacy block) or disconnected owner resolves to no player and has no effects. */
    public static <T> T resolve(UUID ownerUuid, Function<UUID, T> onlinePlayerLookup) {
        return ownerUuid == null ? null : onlinePlayerLookup.apply(ownerUuid);
    }
}
