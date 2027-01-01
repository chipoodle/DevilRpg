package com.chipoodle.devilrpg.network.event;

import net.neoforged.bus.api.Event;

import java.util.UUID;

/**
 * Dist-safe game-bus event carrying the server-validated guard data needed to open the companion
 * recruitment screen.
 *
 * <p>Posted by {@code CompanionRecruitMenuPayload}'s client handler on the physical client and
 * consumed by the client-only {@code CompanionRecruitMenuClientHandler} subscriber. It references
 * no {@code net.minecraft.client.*} type, so the dedicated server can load the payload registry
 * (and this event) without tripping NeoForge's dist check. Extends {@link Event} because
 * {@code NeoForge.EVENT_BUS.post(...)} only accepts {@code Event} subclasses.
 */
public class OpenCompanionRecruitScreenEvent extends Event {
    private final UUID guardUuid;
    private final String guardName;
    private final int role;
    private final int[] stats;
    private final int originX;
    private final int originY;
    private final int originZ;

    public OpenCompanionRecruitScreenEvent(UUID guardUuid, String guardName, int role, int[] stats,
            int originX, int originY, int originZ) {
        this.guardUuid = guardUuid;
        this.guardName = guardName;
        this.role = role;
        this.stats = stats;
        this.originX = originX;
        this.originY = originY;
        this.originZ = originZ;
    }

    public UUID guardUuid() {
        return guardUuid;
    }

    public String guardName() {
        return guardName;
    }

    public int role() {
        return role;
    }

    public int[] stats() {
        return stats;
    }

    public int originX() {
        return originX;
    }

    public int originY() {
        return originY;
    }

    public int originZ() {
        return originZ;
    }
}
