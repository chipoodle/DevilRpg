package com.chipoodle.devilrpg.network.payload;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.guard.companion.CompanionRecruitmentService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

/** C2S: the player's specialization choice; the server re-validates everything at confirm time. */
public record CompanionRecruitConfirmPayload(UUID guardUuid, int specialization)
        implements CustomPacketPayload {
    public static final Type<CompanionRecruitConfirmPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(DevilRpg.MODID, "companion_recruit_confirm"));

    public static final StreamCodec<FriendlyByteBuf, CompanionRecruitConfirmPayload> STREAM_CODEC = StreamCodec.of(
            (buf, msg) -> {
                buf.writeUUID(msg.guardUuid());
                buf.writeVarInt(msg.specialization());
            },
            buf -> new CompanionRecruitConfirmPayload(buf.readUUID(), buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CompanionRecruitConfirmPayload msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) {
                CompanionRecruitmentService.confirmRecruitment(player, msg.guardUuid(),
                        msg.specialization());
            }
        });
    }
}
