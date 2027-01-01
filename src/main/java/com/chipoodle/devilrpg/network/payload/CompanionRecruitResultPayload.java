package com.chipoodle.devilrpg.network.payload;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.network.event.CloseCompanionRecruitScreenEvent;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

/** S2C: recruitment outcome; closes the matching screen. The human-readable message is already shown by the server. */
public record CompanionRecruitResultPayload(UUID guardUuid, boolean accepted, int denial,
        String message) implements CustomPacketPayload {
    public static final Type<CompanionRecruitResultPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(DevilRpg.MODID, "companion_recruit_result"));

    public static final StreamCodec<FriendlyByteBuf, CompanionRecruitResultPayload> STREAM_CODEC = StreamCodec.of(
            (buf, msg) -> {
                buf.writeUUID(msg.guardUuid());
                buf.writeBoolean(msg.accepted());
                buf.writeVarInt(msg.denial());
                buf.writeUtf(msg.message(), 256);
            },
            buf -> new CompanionRecruitResultPayload(buf.readUUID(), buf.readBoolean(),
                    buf.readVarInt(), buf.readUtf(256)));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /**
     * Dist-safe handler: posts a game-bus event that the client-only subscriber turns into a screen
     * close. It never touches {@code net.minecraft.client.*} here, so the dedicated server can
     * register this payload without tripping NeoForge's dist check.
     */
    public static void handle(CompanionRecruitResultPayload msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            NeoForge.EVENT_BUS.post(new CloseCompanionRecruitScreenEvent(msg.guardUuid()));
        });
    }
}
