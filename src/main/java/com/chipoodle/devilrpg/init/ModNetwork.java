package com.chipoodle.devilrpg.init;

import com.chipoodle.devilrpg.network.payload.CompanionRecruitConfirmPayload;
import com.chipoodle.devilrpg.network.payload.CompanionRecruitMenuPayload;
import com.chipoodle.devilrpg.network.payload.CompanionRecruitResultPayload;
import com.chipoodle.devilrpg.network.payload.DirectSkillExecutionPayload;
import com.chipoodle.devilrpg.network.payload.KeyboardSkillPayload;
import com.chipoodle.devilrpg.network.payload.PlayerAuxiliarPayload;
import com.chipoodle.devilrpg.network.payload.PlayerExperiencePayload;
import com.chipoodle.devilrpg.network.payload.PlayerManaPayload;
import com.chipoodle.devilrpg.network.payload.PlayerMinionPayload;
import com.chipoodle.devilrpg.network.payload.PlayerSkillTreePayload;
import com.chipoodle.devilrpg.network.payload.PlayerStaminaPayload;
import com.chipoodle.devilrpg.network.payload.PotionPayload;
import com.chipoodle.devilrpg.network.payload.SkillLoadoutPayload;
import com.chipoodle.devilrpg.network.payload.SkillPointSpendPayload;
import com.chipoodle.devilrpg.network.payload.SkillSetRotatePayload;
import com.chipoodle.devilrpg.network.payload.WerewolfAttackPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Registers the custom payloads (networking) of the mod with NeoForge.
 *
 * @author Christian
 */
public class ModNetwork {

    private static final String NETWORK_PROTOCOL_VERSION = "1";

    public static void registerPayloads(final RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar(NETWORK_PROTOCOL_VERSION);

        // Serverbound only
        registrar.playToServer(KeyboardSkillPayload.TYPE, KeyboardSkillPayload.STREAM_CODEC, KeyboardSkillPayload::handle);
        registrar.playToServer(WerewolfAttackPayload.TYPE, WerewolfAttackPayload.STREAM_CODEC, WerewolfAttackPayload::handle);
        registrar.playToServer(DirectSkillExecutionPayload.TYPE, DirectSkillExecutionPayload.STREAM_CODEC, DirectSkillExecutionPayload::handle);
        registrar.playToServer(SkillPointSpendPayload.TYPE, SkillPointSpendPayload.STREAM_CODEC, SkillPointSpendPayload::handle);
        registrar.playToServer(SkillLoadoutPayload.TYPE, SkillLoadoutPayload.STREAM_CODEC, SkillLoadoutPayload::handle);
        registrar.playToServer(SkillSetRotatePayload.TYPE, SkillSetRotatePayload.STREAM_CODEC, SkillSetRotatePayload::handle);

        // Bidirectional (client <-> server)
        registrar.playToClient(PlayerManaPayload.TYPE, PlayerManaPayload.STREAM_CODEC, PlayerManaPayload::handle);
        registrar.playToClient(PlayerSkillTreePayload.TYPE, PlayerSkillTreePayload.STREAM_CODEC, PlayerSkillTreePayload::handle);
        registrar.playToClient(PlayerExperiencePayload.TYPE, PlayerExperiencePayload.STREAM_CODEC, PlayerExperiencePayload::handle);
        registrar.playToClient(PlayerAuxiliarPayload.TYPE, PlayerAuxiliarPayload.STREAM_CODEC, PlayerAuxiliarPayload::handle);
        registrar.playToClient(PlayerMinionPayload.TYPE, PlayerMinionPayload.STREAM_CODEC, PlayerMinionPayload::handle);
        registrar.playToClient(PlayerStaminaPayload.TYPE, PlayerStaminaPayload.STREAM_CODEC, PlayerStaminaPayload::handle);

        // Clientbound only
        registrar.playToClient(PotionPayload.TYPE, PotionPayload.STREAM_CODEC, PotionPayload::handle);

        // Guard companion recruitment (Fase 2b): menu opens on the client, confirm revalidates on the server.
        registrar.playToClient(CompanionRecruitMenuPayload.TYPE, CompanionRecruitMenuPayload.STREAM_CODEC, CompanionRecruitMenuPayload::handle);
        registrar.playToServer(CompanionRecruitConfirmPayload.TYPE, CompanionRecruitConfirmPayload.STREAM_CODEC, CompanionRecruitConfirmPayload::handle);
        registrar.playToClient(CompanionRecruitResultPayload.TYPE, CompanionRecruitResultPayload.STREAM_CODEC, CompanionRecruitResultPayload::handle);
    }
}
