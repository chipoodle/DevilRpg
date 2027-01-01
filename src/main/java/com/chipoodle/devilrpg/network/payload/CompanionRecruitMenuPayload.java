package com.chipoodle.devilrpg.network.payload;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.network.event.OpenCompanionRecruitScreenEvent;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

/**
 * S2C: opens the compact recruitment screen with server-validated guard data and stat preview.
 *
 * <p>Dist note: this payload type is registered on both dists (the registrar is dist-agnostic),
 * but the screen-open handler lives in {@link com.chipoodle.devilrpg.eventsubscriber.client.CompanionRecruitMenuClientHandler}
 * and only ever runs on the physical client. Keeping the client classes out of this file is what allows the
 * dedicated server to load the payload registry without touching {@code net.minecraft.client.*}.
 */
public record CompanionRecruitMenuPayload(UUID guardUuid, String guardName, int role, int[] stats,
        int originX, int originY, int originZ) implements CustomPacketPayload {
    public static final Type<CompanionRecruitMenuPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(DevilRpg.MODID, "companion_recruit_menu"));

    public static final StreamCodec<FriendlyByteBuf, CompanionRecruitMenuPayload> STREAM_CODEC = StreamCodec.of(
            (buf, msg) -> {
                buf.writeUUID(msg.guardUuid());
                buf.writeUtf(msg.guardName(), 128);
                buf.writeVarInt(msg.role());
                buf.writeVarInt(msg.stats().length);
                for (int value : msg.stats()) {
                    buf.writeVarInt(value);
                }
                buf.writeInt(msg.originX());
                buf.writeInt(msg.originY());
                buf.writeInt(msg.originZ());
            },
            buf -> {
                UUID guardUuid = buf.readUUID();
                String guardName = buf.readUtf(128);
                int role = buf.readVarInt();
                int statCount = buf.readVarInt();
                int[] stats = new int[statCount];
                for (int i = 0; i < statCount; i++) {
                    stats[i] = buf.readVarInt();
                }
                int originX = buf.readInt();
                int originY = buf.readInt();
                int originZ = buf.readInt();
                return new CompanionRecruitMenuPayload(guardUuid, guardName, role, stats,
                        originX, originY, originZ);
            });

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /**
     * Dist-safe handler: posts a game-bus event that the client-only subscriber turns into a screen.
     * It never touches {@code net.minecraft.client.*} here, so the dedicated server can register this
     * payload without tripping NeoForge's dist check.
     */
    public static void handle(CompanionRecruitMenuPayload msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            NeoForge.EVENT_BUS.post(new OpenCompanionRecruitScreenEvent(
                    msg.guardUuid(), msg.guardName(), msg.role(), msg.stats(),
                    msg.originX(), msg.originY(), msg.originZ()));
        });
    }

}
