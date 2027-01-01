package com.chipoodle.devilrpg.network.event;

import net.neoforged.bus.api.Event;

import java.util.UUID;

/**
 * Dist-safe game-bus event asking the client to close the companion recruitment screen when it is
 * currently showing the given guard.
 *
 * <p>Posted by {@code CompanionRecruitResultPayload}'s client handler on the physical client and
 * consumed by the client-only {@code CompanionRecruitMenuClientHandler} subscriber. It references
 * no {@code net.minecraft.client.*} type, so the dedicated server can load it safely. Extends
 * {@link Event} because {@code NeoForge.EVENT_BUS.post(...)} only accepts {@code Event} subclasses.
 */
public class CloseCompanionRecruitScreenEvent extends Event {
    private final UUID guardUuid;

    public CloseCompanionRecruitScreenEvent(UUID guardUuid) {
        this.guardUuid = guardUuid;
    }

    public UUID guardUuid() {
        return guardUuid;
    }
}
