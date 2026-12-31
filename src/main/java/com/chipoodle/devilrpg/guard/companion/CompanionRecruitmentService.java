package com.chipoodle.devilrpg.guard.companion;

import com.chipoodle.devilrpg.guard.GuardIdentity;
import com.chipoodle.devilrpg.guard.GuardLoadout;
import com.chipoodle.devilrpg.guard.GuardService;
import com.chipoodle.devilrpg.network.payload.CompanionRecruitMenuPayload;
import com.chipoodle.devilrpg.network.payload.CompanionRecruitResultPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.Villager;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Optional;
import java.util.UUID;

/**
 * Server-authoritative companion recruitment flow (Fase 2b). The client only ever renders what the
 * server sends: {@link #requestRecruitment} gathers fresh facts and either opens the menu or refuses
 * with a frozen reason; {@link #confirmRecruitment} re-validates every fact against server state at
 * confirm time (the client payload is never trusted) before the single authoritative registry claim,
 * the entity NBT mirror and the existing loadout/runtime seam run.
 */
public final class CompanionRecruitmentService {
    private CompanionRecruitmentService() {
    }

    /** Right-click entry point on the server: open the menu or refuse with the frozen reason. */
    public static void requestRecruitment(ServerPlayer player, Villager guard) {
        CompanionRegistry registry = CompanionRegistry.get(player.server);
        if (registry == null) {
            deny(player, CompanionRecruitmentPolicy.Decision.REGISTRY_UNAVAILABLE, guard.getUUID());
            return;
        }
        CompanionRecruitmentPolicy.Decision decision =
                CompanionRecruitmentPolicy.evaluate(gatherFacts(player, guard, registry));
        if (CompanionRecruitmentPolicy.accepted(decision)) {
            PacketDistributor.sendToPlayer(player, menuPayloadOf(guard));
        } else {
            deny(player, decision, guard.getUUID());
        }
    }

    /** Confirm entry point: every fact is re-read from server state; the client is never trusted. */
    public static void confirmRecruitment(ServerPlayer player, UUID guardUuid, int specialization) {
        Entity entity = player.serverLevel().getEntity(guardUuid);
        if (!(entity instanceof Villager guard) || !GuardIdentity.esGuardia(guard)) {
            deny(player, CompanionRecruitmentPolicy.Decision.GUARD_NOT_SETTLEMENT_GUARD, guardUuid);
            return;
        }
        CompanionRegistry registry = CompanionRegistry.get(player.server);
        if (registry == null) {
            deny(player, CompanionRecruitmentPolicy.Decision.REGISTRY_UNAVAILABLE, guardUuid);
            return;
        }
        CompanionRecruitmentPolicy.Decision decision =
                CompanionRecruitmentPolicy.evaluate(gatherFacts(player, guard, registry));
        if (!CompanionRecruitmentPolicy.accepted(decision)) {
            deny(player, decision, guardUuid);
            return;
        }
        if (!CompanionSpecialization.isChoice(specialization)) {
            String message = "Especialización de compañero no válida.";
            player.displayClientMessage(Component.literal(message), true);
            PacketDistributor.sendToPlayer(player,
                    new CompanionRecruitResultPayload(guardUuid, false, -1, message));
            return;
        }
        BlockPos origin = CompanionNbt.originOf(guard.getPersistentData())
                .orElseGet(guard::blockPosition);
        CompanionRecord record = new CompanionRecord(player.getUUID(), guard.getUUID(),
                CompanionState.COMPANION, specialization, origin);
        if (!registry.tryAcquire(record)) {
            deny(player, CompanionRecruitmentPolicy.Decision.GUARD_ALREADY_CLAIMED, guardUuid);
            return;
        }
        applyConfirmedRecruitment(guard, player.getUUID(), specialization, origin);
        GuardLoadout.provisionRecruit(guard);
        GuardService.installGuardRuntime(guard);
        String message = "Reclutaste a " + guard.getName().getString() + " como "
                + CompanionSpecialization.displayName(specialization) + ".";
        player.displayClientMessage(Component.literal(message), true);
        PacketDistributor.sendToPlayer(player,
                new CompanionRecruitResultPayload(guardUuid, true, -1, message));
    }

    /**
     * Entity-side application seam (no registry, no player): writes the authoritative companion block
     * on the guard. Headless tests call this directly; the production path always goes through
     * {@link #confirmRecruitment}, so the registry claim happens before the entity mirror.
     */
    public static void applyConfirmedRecruitment(Villager guard, UUID owner, int specialization,
            BlockPos origin) {
        CompanionNbt.applyRecruitment(guard.getPersistentData(), guard.getUUID(), owner,
                specialization, origin);
    }

    /** Pure, testable refusal text frozen per decision. */
    public static String denialMessage(CompanionRecruitmentPolicy.Decision decision) {
        return switch (decision) {
            case ACCEPTED -> "";
            case REGISTRY_UNAVAILABLE -> "El registro de compañeros no está disponible; inténtelo de nuevo.";
            case GUARD_NOT_SETTLEMENT_GUARD -> "Ese aldeano no es un guardia de asentamiento.";
            case GUARD_DEAD_OR_REMOVED -> "Ese guardia ya no está disponible.";
            case OUT_OF_RANGE -> "Estás demasiado lejos para reclamar a ese guardia.";
            case GUARD_NOT_IN_GARRISON -> "Ese guardia ya no está en servicio de guarnición.";
            case GUARD_ALREADY_CLAIMED -> "Ese guardia ya tiene dueño.";
            case PLAYER_HAS_COMPANION -> "Ya tienes un compañero reclutado.";
            case PLAYER_HAS_RESERVED -> "Tu hueco de compañero está reservado.";
        };
    }

    private static CompanionRecruitmentPolicy.Facts gatherFacts(ServerPlayer player, Villager guard,
            CompanionRegistry registry) {
        CompoundTag data = guard.getPersistentData();
        int state = CompanionNbt.stateOf(data);
        boolean hasOwnerTag = CompanionNbt.ownerOf(data).isPresent();
        Optional<CompanionRecord> guardRecord = registry.findByGuard(guard.getUUID());
        boolean claimedByAnother = guardRecord.isPresent()
                && !guardRecord.get().owner().equals(player.getUUID());
        Optional<CompanionRecord> playerRecord = registry.recordFor(player.getUUID());
        boolean playerHasActive = playerRecord.isPresent()
                && playerRecord.get().state() == CompanionState.COMPANION;
        boolean playerHasReserved = playerRecord.isPresent()
                && playerRecord.get().state() == CompanionState.FALLEN_RESERVED;
        boolean withinRange = player.distanceToSqr(guard)
                <= CompanionRecruitmentPolicy.INTERACTION_RANGE_SQR;
        return new CompanionRecruitmentPolicy.Facts(
                GuardIdentity.esGuardia(guard),
                guard.isAlive() && !guard.isRemoved(),
                state,
                hasOwnerTag,
                claimedByAnother,
                playerHasActive,
                playerHasReserved,
                withinRange);
    }

    private static CompanionRecruitMenuPayload menuPayloadOf(Villager guard) {
        CompoundTag data = guard.getPersistentData();
        int[] stats = CompanionNbt.statsOf(data)
                .orElseGet(() -> CompanionStatsPolicy.rollFromUuid(guard.getUUID()));
        BlockPos origin = CompanionNbt.originOf(data).orElseGet(guard::blockPosition);
        return new CompanionRecruitMenuPayload(guard.getUUID(), guard.getName().getString(),
                GuardIdentity.tipoDe(guard), stats, origin.getX(), origin.getY(), origin.getZ());
    }

    private static void deny(ServerPlayer player, CompanionRecruitmentPolicy.Decision decision,
            UUID guardUuid) {
        String message = denialMessage(decision);
        player.displayClientMessage(Component.literal(message), true);
        PacketDistributor.sendToPlayer(player,
                new CompanionRecruitResultPayload(guardUuid, false, decision.ordinal(), message));
    }
}
