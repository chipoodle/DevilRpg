/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the editor in the editor.
 */
package com.chipoodle.devilrpg.eventsubscriber.common;

import net.minecraft.resources.ResourceLocation;
import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.capability.IGenericCapability;
import com.chipoodle.devilrpg.capability.auxiliar.PlayerAuxiliaryCapability;
import com.chipoodle.devilrpg.capability.auxiliar.PlayerAuxiliaryCapabilityInterface;
import com.chipoodle.devilrpg.capability.experience.PlayerExperienceCapability;
import com.chipoodle.devilrpg.capability.experience.PlayerExperienceCapabilityInterface;
import com.chipoodle.devilrpg.capability.mana.PlayerManaCapability;
import com.chipoodle.devilrpg.capability.mana.PlayerManaCapabilityInterface;
import com.chipoodle.devilrpg.capability.player_minion.PlayerMinionCapability;
import com.chipoodle.devilrpg.capability.player_minion.PlayerMinionCapabilityInterface;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapability;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapabilityInterface;
import com.chipoodle.devilrpg.capability.stamina.PlayerStaminaCapability;
import com.chipoodle.devilrpg.capability.stamina.PlayerStaminaCapabilityInterface;
import com.chipoodle.devilrpg.capability.tamable_minion.TamableMinionCapability;
import com.chipoodle.devilrpg.capability.tamable_minion.TamableMinionCapabilityInterface;
import com.chipoodle.devilrpg.entity.ITamableEntity;
import com.chipoodle.devilrpg.init.ModEffects;
import com.chipoodle.devilrpg.network.payload.PlayerExperiencePayload;
import com.chipoodle.devilrpg.network.payload.PlayerManaPayload;
import com.chipoodle.devilrpg.network.payload.PlayerSkillTreePayload;
import com.chipoodle.devilrpg.network.payload.PlayerStaminaPayload;
import com.chipoodle.devilrpg.skillsystem.AbstractSkillExecutor;
import com.chipoodle.devilrpg.util.EventUtils;
import com.chipoodle.devilrpg.util.SkillEnum;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerSetSpawnEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

/**
 * @author Christian
 */

@EventBusSubscriber(modid = DevilRpg.MODID)
public class PlayerCapabilityForgeEventSubscriber {

    /** Cambio de dimensión pendiente: UUID -> tick del servidor en que se restaura/trae a los minions. */
    private static final Map<UUID, Integer> MINION_TRANSFER_DUE = new ConcurrentHashMap<>();
    /** Chunks del nivel origen que se mantienen cargados con ticket temporal durante el viaje. */
    private static final Map<UUID, ForcedChunks> MINION_FORCED_CHUNKS = new ConcurrentHashMap<>();
    /** Reintentos de re-sync de tracking al cliente tras un viaje (ticks absolutos). */
    private static final Map<UUID, Integer> MINION_RESYNC_DUE = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> MINION_RESYNC_LEFT = new ConcurrentHashMap<>();

    private record ForcedChunks(ServerLevel level, List<ChunkPos> chunks) {
    }

    /** Fraccion de XP que se conserva al morir: 0.95 = se pierde un 5%. */
    private static final double XP_KEPT = 0.95;

    /**
     * La XP del jugador que acaba de morir, apartada un instante para que <b>NO se dropee</b>.
     * <p>
     * <b>Por qué hace falta</b> (28-sep-2026; lo reportó el jugador: *"cuando muere el personaje tira las orbes de
     * experiencia y cuando regresa a recoger su loot sube mas experiencia de la que tenia"*): en <b>vanilla</b> el
     * jugador <b>SÍ</b> suelta su experiencia al morir —{@code LivingEntity.dropAllDeathLoot} llama a
     * {@code dropExperience}, que hace {@code ExperienceOrb.award} (verificado en las fuentes decompiladas,
     * {@code build/moddev/artifacts/neoforge-...-sources.jar})—, y este mod <b>además</b> conserva el nivel y el 95% de
     * la barra en {@code PlayerEvent.Clone}: las dos cosas juntas <b>duplicaban</b> la experiencia (se tiraba entera y
     * se conservaba el 95%: al recoger las orbes, ~195%).
     * <p>
     * El arreglo respeta la intención del diseño —conservar el 95%— y quita la otra mitad: se aparta la XP en
     * {@code LivingDeathEvent} (que va <b>antes</b> del drop) y se deja al jugador a cero, así que
     * {@code dropExperience} no suelta <b>nada</b>; el respawn la recupera de aquí con su 5% menos.
     */
    private static final Map<UUID, double[]> XP_AL_MORIR = new HashMap<>();

    /**
     * <b>LA XP NO SE DROPEA AL MORIR</b> (28-sep-2026; lo reportó el jugador: *"tira las orbes de experiencia y
     * cuando regresa a recoger su loot sube mas experiencia de la que tenia"*).
     * <p>
     * {@code LivingDeathEvent} va <b>antes</b> del {@code dropAllDeathLoot} de vanilla (verificado en las fuentes:
     * {@code ServerPlayer.die} llama a {@code CommonHooks.onLivingDeath} y, si no se cancela, sigue con el drop), así
     * que aquí se <b>aparta</b> la XP del jugador y se le deja a cero: su {@code dropExperience} suelta <b>cero orbes</b>.
     * El respawn la recupera en {@code applyDeathXpPenalty} con su 5% menos, que es la regla del diseño.
     */
    @SubscribeEvent
    public static void onLivingDeathXpNoSeDropea(net.neoforged.neoforge.event.entity.living.LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Player jugador)) {
            return;
        }
        XP_AL_MORIR.put(jugador.getUUID(), new double[]{
                jugador.experienceLevel, jugador.experienceProgress, jugador.totalExperience});
        // A CERO, con los campos (los mismos que el mod toca en el respawn): así `dropExperience` de vanilla no tiene
        // nada que soltar y no aparecen orbes.
        jugador.experienceLevel = 0;
        jugador.experienceProgress = 0.0F;
        jugador.totalExperience = 0;
    }

    /**
     * Aviso de la XP perdida al morir, pendiente de mostrar al reaparecer.
     * <p>
     * Se guarda aquí y no se manda desde {@code PlayerEvent.Clone} porque en ese momento la entidad clonada
     * todavía no es el jugador vivo: se manda al recibir {@code PlayerRespawnEvent}, que sí lo es.
     */
    private static final Map<UUID, String> PENDING_DEATH_XP_MESSAGE = new HashMap<>();

    /**
     * Cada cuantos ticks se repara 1 punto de durabilidad por pieza de cuero mientras se esta
     * transformado. 120 ticks = 6s (10x mas lento que antes) para simular la durabilidad de un
     * armadura de diamante.
     */
    private static final int ARMOR_REPAIR_INTERVAL_TICKS = 120;

    /** Cada cuántos ticks se guarda una copia del estado de los minions (10 s). Ver {@code captureMinions}. */
    private static final int MINION_CAPTURE_INTERVAL_TICKS = 200;

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone e) {
        if (e.isWasDeath()) {
            // Al morir se conserva el NIVEL y solo se pierde un 5% de la experiencia del nivel.
            applyDeathXpPenalty(e);
            // Regla de diseño: al morir el jugador, sus minions se van con él (y no vuelven al entrar).
            releaseMinionsOnDeath(e.getOriginal());
            clonePlayerCapability(e, PlayerAuxiliaryCapability.INSTANCE);
            clonePlayerCapability(e, PlayerExperienceCapability.INSTANCE);
            clonePlayerCapability(e, PlayerManaCapability.INSTANCE);
            clonePlayerCapability(e, PlayerStaminaCapability.INSTANCE);
            clonePlayerCapability(e, PlayerMinionCapability.INSTANCE);
            clonePlayerCapability(e, PlayerSkillCapability.INSTANCE);
        }
    }

    /**
     * Penalización por muerte: <b>se conserva el nivel</b> y solo se pierde el 10% de la experiencia
     * acumulada dentro de ese nivel.
     * <p>
     * Vanilla resetea la XP del jugador al morir (el clon nace en nivel 0 y sin progreso), así que aquí se
     * restaura desde {@code original}: el nivel <b>tal cual estaba</b> y la barra al 90% de donde estaba. O
     * sea que no se pierden niveles —el nivel del mod (los puntos de habilidad) se deriva de él, así que
     * tampoco— pero sí hay que volver a ganar esa experiencia para seguir subiendo.
     * <p>
     * <b>Antes estaba mal</b>: hacía {@code nivel × 0.9} (morir a nivel 42 te dejaba en 37), que es justo lo
     * contrario a la intención de diseño.
     * <p>
     * Además deja preparado el aviso al jugador con el porcentaje y <b>cuánto</b> ha perdido, porque antes la
     * pérdida solo quedaba en el log del servidor y morir parecía no costar nada.
     */
    private static void applyDeathXpPenalty(PlayerEvent.Clone e) {
        Player original = e.getOriginal();
        Player clone = e.getEntity();

        // LA XP SE LEE DE LO APARTADO AL MORIR (ver `XP_AL_MORIR`): en el momento de la muerte se deja al jugador a
        // cero para que vanilla no suelte orbes (si no, se duplicaba: las orbes en el suelo MÁS el 95% conservado).
        double[] apartada = XP_AL_MORIR.remove(clone.getUUID());
        int nivelAntes = apartada != null ? (int) apartada[0] : original.experienceLevel;
        float progressBefore = apartada != null ? (float) apartada[1] : original.experienceProgress;
        int totalAntes = apartada != null ? (int) apartada[2] : original.totalExperience;

        // El NIVEL no se toca: se recupera el que tenía antes de morir.
        clone.experienceLevel = nivelAntes;
        // La experiencia del nivel sí: se conserva el 95% de la barra.
        clone.experienceProgress = progressBefore * (float) XP_KEPT;
        // Contador de XP acumulada (solo estadística: no decide el nivel ni la barra).
        clone.totalExperience = (int) Math.floor(totalAntes * XP_KEPT);

        int xpNeeded = Math.max(1, original.getXpNeededForNextLevel());
        int lostPoints = Math.max(0, Math.round((progressBefore - clone.experienceProgress) * xpNeeded));

        DevilRpg.LOGGER.info("[XP] Muerte: nivel {} CONSERVADO, barra {}% -> {}% y {} de {} puntos perdidos ({} XP total)",
                clone.experienceLevel,
                Math.round(progressBefore * 100.0F),
                Math.round(clone.experienceProgress * 100.0F),
                lostPoints, xpNeeded, clone.totalExperience);

        if (lostPoints <= 0) {
            return; // no había experiencia acumulada en el nivel: no se avisa de una pérdida de cero
        }
        int lostPercent = (int) Math.round((1.0D - XP_KEPT) * 100.0D);
        PENDING_DEATH_XP_MESSAGE.put(clone.getUUID(), "Has muerto: pierdes el " + lostPercent
                + "% de la experiencia de tu nivel (" + lostPoints + " de " + xpNeeded + " puntos). "
                + "Conservas el nivel " + clone.experienceLevel
                + ": vuelve a ganar esa experiencia para seguir subiendo.");
    }

    /**
     * Skin Armor: mientras el jugador esta transformado en hombre lobo y lleva armadura de CUERO
     * COMPLETA, la armadura se repara gradualmente (su durabilidad se mantiene alta como si fuera
     * de diamante). Al volver a humano se deja de reparar y vuelve a desgastarse con normalidad.
     */
    /**
     * <b>Sello místico de la aldea</b>: si una aldea ya venció su asedio y sigue viva, ninguna criatura <b>hostil</b>
     * puede aparecer dentro de su perímetro (vanilla o del mod). Fuera, en el campo, se spawnea con normalidad: la
     * horda sigue pudiendo llegar andando y atacar.
     * <p>
     * Esto cubre el camino de las <b>reglas de spawn</b> (natural y spawners). Los caminos que <b>no</b> pasan por
     * ahí los corta {@link #onEntityJoinLevel}: el <b>asedio de zombis de vanilla</b> (que engancha con la campana del
     * kiosco como punto de reunión del "pueblo"), los <b>refuerzos</b> de un zombi herido y las <b>estructuras</b>.
     */
    @SubscribeEvent
    public static void onMobSpawnPositionCheck(net.neoforged.neoforge.event.entity.living.MobSpawnEvent.PositionCheck event) {
        // Village "mystic seal" spawn protection is retired with autonomous villages.
    }

    /**
     * <b>El sello, también en la puerta del mundo</b>: hay spawns que no pasan por
     * {@code MobSpawnEvent.PositionCheck} —el <b>asedio de zombis de vanilla</b> ({@code VillageSiege}, que engancha
     * con la <b>campana</b> de la aldea como punto de reunión del "pueblo" y los suelta <b>dentro</b>), los
     * <b>refuerzos</b> de un zombi ({@code MobSpawnType.REINFORCEMENT}) y las <b>estructuras</b>— porque van por
     * {@code EntityType.spawn} (que llama a {@code finalizeSpawn} pero no a las reglas de spawn). Aquí se cortan al
     * <b>entrar en el mundo</b>, que sí se dispara siempre.
     * <p>
     * El sello cancela <b>todo</b> monstruo que intente entrar en una aldea protegida, sin excepción por tipo
     * de spawn (huevo, comando, vanilla o invocación del mod). Lo que se <b>carga del guardado</b> no pasa por aquí:
     * esas entidades ya existían y se gestionan por el mantenimiento de la aldea.
     */
    @SubscribeEvent
    public static void onEntityJoinLevel(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent event) {
        // Village mystic-seal spawn blocking and golem relocation are retired with autonomous villages.
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        boolean transferPending = MINION_TRANSFER_DUE.containsKey(player.getUUID());
        Integer transferDue = MINION_TRANSFER_DUE.get(player.getUUID());
        MinecraftServer server = player.getServer();
        Integer resyncDue = MINION_RESYNC_DUE.get(player.getUUID());
        if (resyncDue != null && server != null && server.getTickCount() >= resyncDue) {
            resyncMinionTracking(player);
            int left = MINION_RESYNC_LEFT.getOrDefault(player.getUUID(), 0) - 1;
            if (left > 0) {
                MINION_RESYNC_LEFT.put(player.getUUID(), left);
                MINION_RESYNC_DUE.put(player.getUUID(), server.getTickCount() + 30);
            } else {
                MINION_RESYNC_LEFT.remove(player.getUUID());
                MINION_RESYNC_DUE.remove(player.getUUID());
            }
        }
        if (transferDue != null && server != null && server.getTickCount() >= transferDue) {
            MINION_TRANSFER_DUE.remove(player.getUUID());
            transferPending = false;
            PlayerMinionCapabilityInterface minionCap =
                    IGenericCapability.getUnwrappedPlayerCapability(player, PlayerMinionCapability.INSTANCE);
            if (minionCap != null) {
                try {
                    minionCap.restoreStoredMinions(player);
                    minionCap.bringMinionsToPlayer(player);
                } catch (Exception e) {
                    DevilRpg.LOGGER.error("[Minion] error restaurando minions tras cambiar de dimensión", e);
                } finally {
                    releaseMinionChunkTickets(player.getUUID());
                    scheduleMinionResync(player.getUUID(), server.getTickCount() + 20, 2);
                }
            }
        }
        // El servidor es la autoridad de maná/stamina: regenera por su cuenta con el mismo ritmo que el
        // cliente (que ya no puede escribir su estado). Sin esto, al cerrar el payload C2S el maná del
        // servidor se quedaría congelado.
        if (player.tickCount % 10 == 0) {
            PlayerAuxiliaryCapabilityInterface aux = IGenericCapability.getUnwrappedPlayerCapability(player, PlayerAuxiliaryCapability.INSTANCE);
            PlayerManaCapabilityInterface mana = IGenericCapability.getUnwrappedPlayerCapability(player, PlayerManaCapability.INSTANCE);
            PlayerStaminaCapabilityInterface stamina = IGenericCapability.getUnwrappedPlayerCapability(player, PlayerStaminaCapability.INSTANCE);
            float degeneracionMana = 0.0F;
            if (aux != null && aux.isWerewolfTransformation()) {
                PlayerSkillCapabilityInterface skills = IGenericCapability.getUnwrappedPlayerCapability(player, PlayerSkillCapability.INSTANCE);
                int puntos = skills == null || skills.getSkillsPoints() == null ? 0
                        : skills.getSkillsPoints().getOrDefault(SkillEnum.TRANSFORM_WEREWOLF, 0);
                degeneracionMana = com.chipoodle.devilrpg.util.PlayerResourceRegenPolicy.manaDegeneration(true, puntos);
                if (stamina != null) {
                    stamina.onPlayerTickEventRegeneration(player,
                            com.chipoodle.devilrpg.util.PlayerResourceRegenPolicy.BASE_STAMINA_DEGENERATION);
                }
            }
            if (mana != null) {
                mana.onPlayerTickEventRegeneration(player, degeneracionMana);
            }
        }
        // Rescate ligero (cada segundo, solo entidades ya cargadas y sin cargar chunks): si un minion
        // cargado quedó en otra dimensión o a >24 bloques, se trae/coloca junto al jugador. El cruce
        // de dimensión de los descargados lo hacen los eventos de dimensión/Stored_Minions.
        if (!transferPending && player.tickCount % 20 == 0) {
            PlayerMinionCapabilityInterface minionCap =
                    IGenericCapability.getUnwrappedPlayerCapability(player, PlayerMinionCapability.INSTANCE);
            if (minionCap != null) {
                minionCap.recallStrayMinions(player);
            }
        }
        // Copia de seguridad del estado de los minions cada MINION_CAPTURE_INTERVAL_TICKS (10 s). Es lo que
        // hace fiables las dos cosas raras: un corte de luz (no hay evento de salida) y que el guardado al
        // desconectarse llegue tarde (el servidor guarda al jugador ANTES de ese evento).
        if (!transferPending && player.tickCount % MINION_CAPTURE_INTERVAL_TICKS == 0) {
            PlayerMinionCapabilityInterface minionCap =
                    IGenericCapability.getUnwrappedPlayerCapability(player, PlayerMinionCapability.INSTANCE);
            if (minionCap != null) {
                minionCap.captureMinions(player, false);
                // Sin reintento periódico de restoreStoredMinions: al correr a los 10 s podía ejecutarse
                // en medio de un cambio de dimensión y buscar las copias viejas del nivel origen
                // (log "no encuentro ... dim=old"), pisando el viaje. La recuperación de descargados
                // queda en login/cambio de dimensión; el rescate ligero cubre cargados.
            }
        }
        // Reparar muy despacio (cada ARMOR_REPAIR_INTERVAL_TICKS) para simular la durabilidad de
        // una armadura de diamante: la de cuero se desgasta mucho mas lento mientras eres lobo.
        if (player.tickCount % ARMOR_REPAIR_INTERVAL_TICKS != 0) {
            return;
        }
        PlayerAuxiliaryCapabilityInterface aux = IGenericCapability.getUnwrappedPlayerCapability(player, PlayerAuxiliaryCapability.INSTANCE);
        if (aux == null || !aux.isWerewolfTransformation()) {
            return;
        }
        repairLeatherArmor(player);
    }

    /** Repara 1 punto de durabilidad en cada pieza de cuero que no este al maximo. */
    private static void repairLeatherArmor(ServerPlayer player) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (EquipmentSlot slot : slots) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.getItem() instanceof ArmorItem armorItem
                    && armorItem.getMaterial().equals(ArmorMaterials.LEATHER)
                    && stack.isDamageableItem()) {
                int damage = stack.getDamageValue();
                if (damage > 0) {
                    stack.setDamageValue(damage - 1);
                }
            }
        }
    }

    private static <T extends IGenericCapability> void clonePlayerCapability(PlayerEvent.Clone e, Supplier<AttachmentType<T>> cap) {        Player originalPlayer = e.getOriginal();
        Player actualPlayer = e.getEntity();

        CompoundTag originalCompound = originalPlayer.getData(cap).serializeNBT(originalPlayer.level().registryAccess());
        actualPlayer.getData(cap).deserializeNBT(actualPlayer.level().registryAccess(), originalCompound);
    }

    /**
     * Regla de diseño: al morir el jugador sus minions desaparecen y no vuelven. Se matan los vivos (que
     * además se suicidan solos al ver al dueño muerto, esto es la red de seguridad) y se olvida lo guardado.
     */
    private static void releaseMinionsOnDeath(Player original) {
        PlayerMinionCapabilityInterface minionCap =
                IGenericCapability.getUnwrappedPlayerCapability(original, PlayerMinionCapability.INSTANCE);
        if (minionCap == null) {
            return;
        }
        minionCap.removeAllSoulWolf(original);
        minionCap.removeAllSoulBear(original);
        minionCap.removeAllWisp(original);
        minionCap.clearStoredMinions(original);
    }

    /**
     * Al desconectarse el jugador, sus minions se guardan (NBT completo + dónde estaban) y se sacan del
     * mundo: así no se quedan sueltos mientras no juegas y vuelven contigo al entrar. Si el corte es brusco
     * (luz, crash) esto no se ejecuta: el minion se queda en el mundo y al volver se <b>adopta</b> — nunca se
     * duplica.
     */
    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) {
            return;
        }
        MINION_TRANSFER_DUE.remove(player.getUUID());
        releaseMinionChunkTickets(player.getUUID());
        MINION_RESYNC_DUE.remove(player.getUUID());
        MINION_RESYNC_LEFT.remove(player.getUUID());
        PlayerMinionCapabilityInterface minionCap =
                IGenericCapability.getUnwrappedPlayerCapability(player, PlayerMinionCapability.INSTANCE);
        if (minionCap != null) {
            minionCap.captureMinions(player, true);
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        Player player = event.getEntity();

        if (player.level().isClientSide) {
            return;
        }

        // The respawned client player has a fresh unsynchronized auxiliary attachment.
        PlayerAuxiliaryCapabilityInterface auxiliary =
                IGenericCapability.getUnwrappedPlayerCapability(player, PlayerAuxiliaryCapability.INSTANCE);
        if (auxiliary != null) {
            auxiliary.syncToClient(player);
        }

        // Aviso de la experiencia que se perdió al morir (la calculó restoreNinetyPercentXp en el Clone).
        String deathXpMessage = PENDING_DEATH_XP_MESSAGE.remove(player.getUUID());
        if (deathXpMessage != null) {
            player.displayClientMessage(Component.literal(deathXpMessage), false);
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide) {
            // The client may recreate its LocalPlayer during a dimension transition.
            // Re-send the persisted Dome of Vines timestamp so its HUD stays in sync.
            PlayerAuxiliaryCapabilityInterface auxiliary =
                    IGenericCapability.getUnwrappedPlayerCapability(player, PlayerAuxiliaryCapability.INSTANCE);
            if (auxiliary != null) {
                auxiliary.syncToClient(player);
            }
        }

        // Los efectos pasivos se reaplican directamente en el servidor. No se envía un payload C2S:
        // la activación pasiva ya no tiene un canal de red independiente.
        if (player.level().isClientSide) {
            return;
        }
        PlayerSkillCapabilityInterface aSkillCap =
                IGenericCapability.getUnwrappedPlayerCapability(player, PlayerSkillCapability.INSTANCE);
        if (aSkillCap != null) {
            SkillEnum.getPassiveSkills().stream()
                    .filter(skill -> !skill.isForMinion())
                    .forEach(skill -> aSkillCap.triggerPassive(player, skill));
        }

        // Los minions persistentes (lobo, oso, wisps) siguen al jugador de dimensión. Se hace en el siguiente
        // tick del servidor para asegurar que el jugador ya está en el nivel destino (el evento puede llegar
        // con la dimensión vieja todavía puesta).
        // IMPORTANTE: primero restoreStoredMinions. Un minion que quedó en un chunk descargado de la dimensión
        // origen no aparece en findLoadedAnywhere; su copia periódica (Stored_Minions) tiene UUID/dimensión/pos
        // y restoreStoredMinions fuerza la carga de ese chunk para adoptarlo y traerlo. Solo llamar a
        // bringMinionsToPlayer dejaba atrás justo a los lobos cuyo chunk ya no estaba cargado (el wisp de salud
        // solía estar cerca del jugador y sí cargado).
        // Cinturón extra: captura también aquí (el jugador ya está en el destino, pero el mundo origen puede
        // seguir cargado este instante); la captura previa al viaje (onPlayerTravelToDimension) es la principal.
        PlayerMinionCapabilityInterface immediateCap =
                IGenericCapability.getUnwrappedPlayerCapability(player, PlayerMinionCapability.INSTANCE);
        if (immediateCap != null) {
            DevilRpg.LOGGER.info("[Minion] cambio de dimensión de {} ({} minion(es) en listas); restauro y traigo",
                    player.getName().getString(), immediateCap.getAllMinions().size());
        }
        MinecraftServer server = player.getServer();
        if (server != null) {
            // Esperar 4 ticks REALES a que el cliente procese el respawn/cambio de dimensión.
            // No usar server.tell(TickTask): shouldRun ejecuta la tarea en el mismo tick si sobra
            // tiempo, y el rescate/captura periódicos de onPlayerTick también moverían al minion
            // antes de tiempo. El estado pendiente bloquea ambos hasta que vence.
            MINION_TRANSFER_DUE.put(player.getUUID(), server.getTickCount() + 4);
        }
    }

    /**
     * Antes de que el jugador cambie de dimensión, guarda una copia de sus minions mientras el mundo origen
     * todavía está cargado. Además fuerza la carga de los chunks inmediatos del jugador: si un minion quedó en
     * un chunk que se descargó (aunque siga en tus listas/icono), se carga, se captura con su posición real y
     * el cambio de dimensión ya puede traerlo con su NBT (vida, stats, efectos).
     */
    @SubscribeEvent
    public static void onPlayerTravelToDimension(EntityTravelToDimensionEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide) {
            return;
        }
        if (event.isCanceled()) {
            return;
        }
        if (player.level() instanceof ServerLevel fromLevel) {
            BlockPos center = player.blockPosition();
            int chunkX = center.getX() >> 4;
            int chunkZ = center.getZ() >> 4;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    fromLevel.getChunk(chunkX + dx, chunkZ + dz);
                }
            }
        }
        PlayerMinionCapabilityInterface minionCap =
                IGenericCapability.getUnwrappedPlayerCapability(player, PlayerMinionCapability.INSTANCE);
        if (minionCap != null) {
            minionCap.captureMinions(player, false);
            if (player.level() instanceof ServerLevel fromLevel) {
                holdMinionChunksForTravel(fromLevel, player, minionCap);
            }
            DevilRpg.LOGGER.info("[Minion] viaje de {} a {}: {} minion(es) en listas; copia previa capturada",
                    player.getName().getString(), event.getDimension().location(),
                    minionCap.getAllMinions().size());
        }
    }

    /**
     * Mantiene cargados con un ticket temporal (no persistente) los chunks del nivel origen que
     * contienen a los minions y al jugador mientras dura el cambio de dimensión. Sin esto, al salir
     * el Overworld se descarga el chunk del oso/wisp y el restore de 4 ticks después no los encuentra
     * ("no encuentro ... dim=overworld").
     */
    private static void holdMinionChunksForTravel(ServerLevel fromLevel, Player player,
                                                  PlayerMinionCapabilityInterface minionCap) {
        releaseMinionChunkTickets(player.getUUID());
        List<ChunkPos> chunks = new ArrayList<>();
        java.util.Set<ChunkPos> seen = new java.util.HashSet<>();
        BlockPos center = player.blockPosition();
        int playerCx = center.getX() >> 4;
        int playerCz = center.getZ() >> 4;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                ChunkPos cp = new ChunkPos(playerCx + dx, playerCz + dz);
                if (seen.add(cp)) {
                    chunks.add(cp);
                }
            }
        }
        for (UUID id : minionCap.getAllMinions()) {
            Entity entity = fromLevel.getEntity(id);
            if (entity != null) {
                ChunkPos cp = entity.chunkPosition();
                if (seen.add(cp)) {
                    chunks.add(cp);
                }
            }
        }
        for (ChunkPos cp : chunks) {
            BlockPos key = new BlockPos(cp.getMinBlockX(), 0, cp.getMinBlockZ());
            fromLevel.getChunkSource().addRegionTicket(TicketType.PORTAL, cp, 2, key, true);
        }
        if (!chunks.isEmpty()) {
            MINION_FORCED_CHUNKS.put(player.getUUID(), new ForcedChunks(fromLevel, chunks));
        }
    }

    private static void releaseMinionChunkTickets(UUID playerId) {
        ForcedChunks forced = MINION_FORCED_CHUNKS.remove(playerId);
        if (forced == null) {
            return;
        }
        for (ChunkPos cp : forced.chunks()) {
            BlockPos key = new BlockPos(cp.getMinBlockX(), 0, cp.getMinBlockZ());
            forced.level().getChunkSource().removeRegionTicket(TicketType.PORTAL, cp, 2, key, true);
        }
    }

    private static void scheduleMinionResync(UUID playerId, int dueTick, int attempts) {
        MINION_RESYNC_DUE.put(playerId, dueTick);
        MINION_RESYNC_LEFT.put(playerId, attempts);
    }

    /**
     * Re-sincroniza el tracking de los minions que ya están en el nivel del jugador. En un mundo real
     * el cliente puede tardar más que los 4 ticks del viaje en estar listo y descartar el add-packet
     * inicial; quitar y volver a añadir la entidad al tracker del chunk reenvía el spawn completo sin
     * cargar chunks ni escanear dimensiones.
     */
    private static void resyncMinionTracking(ServerPlayer player) {
        if (player.connection == null) {
            return;
        }
        PlayerMinionCapabilityInterface minionCap =
                IGenericCapability.getUnwrappedPlayerCapability(player, PlayerMinionCapability.INSTANCE);
        if (minionCap != null) {
            minionCap.resyncMinionTracking(player);
        }
    }

    @SubscribeEvent
    public static void onEntityLeaveLevelEvent(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof Player player) {

            if (player.level().isClientSide)
                return;

            BiConsumer<Player, PlayerManaCapabilityInterface> manaBiConsumer = sendManaNBTData();
            manaBiConsumer.accept(player, player.getData(PlayerManaCapability.INSTANCE));

            BiConsumer<Player, PlayerStaminaCapabilityInterface> staminaBiConsumer = sendStaminaNBTData();
            staminaBiConsumer.accept(player, player.getData(PlayerStaminaCapability.INSTANCE));

            BiConsumer<Player, PlayerSkillCapabilityInterface> skillBiConsumer = removeStoredSkillAttributes();
            skillBiConsumer.accept(player, player.getData(PlayerSkillCapability.INSTANCE));

            BiConsumer<Player, PlayerExperienceCapabilityInterface> expBiConsumer = sendExperienceNBTData();
            expBiConsumer.accept(player, player.getData(PlayerExperienceCapability.INSTANCE));

            BiConsumer<Player, PlayerAuxiliaryCapabilityInterface> auxBiConsumer = shapeshiftToNormal();
            auxBiConsumer.accept(player, player.getData(PlayerAuxiliaryCapability.INSTANCE));

            // Los minions NO se tocan aquí: este evento también salta al morir y al cambiar de dimensión, y
            // cada caso tiene su propio tratamiento (guardarlos al desconectarse, matarlos al morir y
            // llevarlos contigo al cambiar de dimensión). Antes se borraban todos aquí, que es justo lo que
            // hacía que no sobrevivieran a salir y volver a entrar.
        }
    }

    /**
     * Restore client player capabilities' values on join. Applies passive skills to entities
     *
     * @param event EntityJoinLevelEvent
     */
    @SubscribeEvent
    public static void onApplyPetPassives(EntityJoinLevelEvent event) {
        Entity entity = event.getEntity();

        if ((entity instanceof Player || entity instanceof ItemEntity)) {
            return;
        }

        if (entity instanceof ITamableEntity) {
            TamableMinionCapabilityInterface minionPassiveCap
                    = IGenericCapability.getUnwrappedMinionCapability((ITamableEntity) entity,
                    TamableMinionCapability.INSTANCE);
            minionPassiveCap.applyPassives((ITamableEntity) entity);
        }
    }

    /**
     * Restore client player capabilities' values on join. Applies passive skills to player
     *
     * @param event EntityJoinLevelEvent
     */
    @SubscribeEvent
    public static void onPlayerJoinLevelEvent(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        // Fake players have no connected client to receive capability sync or login restoration.
        if (player instanceof FakePlayer) {
            return;
        }
        if (player.level().isClientSide)
            return;

        BiConsumer<Player, PlayerManaCapabilityInterface> manaBiConsumer = sendManaNBTData();
        EventUtils.onJoin(player, manaBiConsumer, PlayerManaCapability.INSTANCE);

        BiConsumer<Player, PlayerStaminaCapabilityInterface> staminaBiConsumer = sendStaminaNBTData();
        EventUtils.onJoin(player, staminaBiConsumer, PlayerStaminaCapability.INSTANCE);

        BiConsumer<Player, PlayerSkillCapabilityInterface> skillBiConsumer = removeStoredSkillAttributes();
        EventUtils.onJoin(player, skillBiConsumer, PlayerSkillCapability.INSTANCE);

        BiConsumer<Player, PlayerExperienceCapabilityInterface> expBiConsumer = sendExperienceNBTData();
        EventUtils.onJoin(player, expBiConsumer, PlayerExperienceCapability.INSTANCE);

        BiConsumer<Player, PlayerAuxiliaryCapabilityInterface> auxBiConsumer = shapeshiftToNormal();
        EventUtils.onJoin(player, auxBiConsumer, PlayerAuxiliaryCapability.INSTANCE);

    }

    /**
     * Al entrar al mundo (login real, no cambio de dimensión): restaura/recrea minions con el cliente
     * ya listo. El cambio de dimensión se hace aparte con retraso de 4 ticks.
     */
    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || player instanceof FakePlayer) {
            return;
        }

        // Restore the persisted Dome of Vines expiry on the client after reconnecting.
        PlayerAuxiliaryCapabilityInterface auxiliary =
                IGenericCapability.getUnwrappedPlayerCapability(player, PlayerAuxiliaryCapability.INSTANCE);
        if (auxiliary != null) {
            auxiliary.syncToClient(player);
        }

        MINION_TRANSFER_DUE.remove(player.getUUID());
        releaseMinionChunkTickets(player.getUUID());
        MINION_RESYNC_DUE.remove(player.getUUID());
        MINION_RESYNC_LEFT.remove(player.getUUID());
        PlayerMinionCapabilityInterface minionCap =
                IGenericCapability.getUnwrappedPlayerCapability(player, PlayerMinionCapability.INSTANCE);
        if (minionCap != null) {
            try {
                minionCap.restoreStoredMinions(player);
                minionCap.bringMinionsToPlayer(player);
                MinecraftServer server = player.getServer();
                if (server != null) {
                    scheduleMinionResync(player.getUUID(), server.getTickCount() + 20, 2);
                }
            } catch (Exception e) {
                DevilRpg.LOGGER.error("[Minion] error restaurando minions al entrar (sigo, para que puedas jugar)", e);
            }
        }
    }

    private static BiConsumer<Player, PlayerAuxiliaryCapabilityInterface> shapeshiftToNormal() {
        return (aPlayer, theAux) -> {
            if (!aPlayer.isLocalPlayer()) {
                theAux.setWerewolfAttack(false, aPlayer);
                theAux.setWerewolfTransformation(false, aPlayer);
            }
        };
    }

    private static BiConsumer<Player, PlayerExperienceCapabilityInterface> sendExperienceNBTData() {
        return (aPlayer, theExp) -> {
            if (!aPlayer.isLocalPlayer())
                PacketDistributor.sendToPlayer((ServerPlayer) aPlayer, new PlayerExperiencePayload(theExp.serializeNBT(aPlayer.level().registryAccess())));
        };
    }

    private static BiConsumer<Player, PlayerManaCapabilityInterface> sendManaNBTData() {
        return (aPlayer, theMana) -> {
            if (!aPlayer.isLocalPlayer())
                PacketDistributor.sendToPlayer((ServerPlayer) aPlayer, new PlayerManaPayload(theMana.serializeNBT(aPlayer.level().registryAccess())));
        };
    }

    private static BiConsumer<Player, PlayerStaminaCapabilityInterface> sendStaminaNBTData() {
        return (aPlayer, theStamina) -> {
            if (!aPlayer.isLocalPlayer())
                PacketDistributor.sendToPlayer((ServerPlayer) aPlayer, new PlayerStaminaPayload(theStamina.serializeNBT(aPlayer.level().registryAccess())));
        };
    }

    private static BiConsumer<Player, PlayerSkillCapabilityInterface> removeStoredSkillAttributes() {
        return (aPlayer, presentSkill) -> {
            if (!aPlayer.isLocalPlayer()) {
                HashMap<String, String> attributeModifiers = presentSkill.getAttributeModifiers();
                String hlthAttMod = attributeModifiers.get(Attributes.MAX_HEALTH.value().getDescriptionId());
                String spdAttMod = attributeModifiers.get(Attributes.MOVEMENT_SPEED.value().getDescriptionId());
                String armrAttMod = attributeModifiers.get(Attributes.ARMOR.value().getDescriptionId());
                String attDmgMod = attributeModifiers.get(Attributes.ATTACK_DAMAGE.value().getDescriptionId());
                String stepDmgMod = attributeModifiers.get(Attributes.STEP_HEIGHT.value().getDescriptionId());

                if (hlthAttMod != null) {
                    Objects.requireNonNull(aPlayer.getAttribute(Attributes.MAX_HEALTH)).removeModifier(ResourceLocation.parse(hlthAttMod));
                }
                if (spdAttMod != null) {
                    Objects.requireNonNull(aPlayer.getAttribute(Attributes.MOVEMENT_SPEED)).removeModifier(ResourceLocation.parse(spdAttMod));
                }
                if (armrAttMod != null) {
                    Objects.requireNonNull(aPlayer.getAttribute(Attributes.ARMOR)).removeModifier(ResourceLocation.parse(armrAttMod));
                }
                if (attDmgMod != null) {
                    Objects.requireNonNull(aPlayer.getAttribute(Attributes.ATTACK_DAMAGE)).removeModifier(ResourceLocation.parse(attDmgMod));
                }
                if (stepDmgMod != null) {
                    Objects.requireNonNull(aPlayer.getAttribute(Attributes.STEP_HEIGHT)).removeModifier(ResourceLocation.parse(stepDmgMod));
                }

                PacketDistributor.sendToPlayer((ServerPlayer) aPlayer, new PlayerSkillTreePayload(presentSkill.serializeNBT(aPlayer.level().registryAccess())));

                aPlayer.removeEffect(ModEffects.KNOCKBACK_RESISTANCE);
                aPlayer.removeEffect(MobEffects.ABSORPTION);
            }
        };
    }

    @SubscribeEvent
    public static void onPlayerLevelChange(PlayerXpEvent.LevelChange e) {
        Player player = e.getEntity();

        PlayerExperienceCapabilityInterface expCap = IGenericCapability.getUnwrappedPlayerCapability(player, PlayerExperienceCapability.INSTANCE);
        expCap.setCurrentLevel(player.experienceLevel + e.getLevels(), player);
    }

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void onLivingEquipmentChangeEvent(LivingEquipmentChangeEvent event) {

        if ((event.getEntity() instanceof Player player) && event.getSlot().getType().compareTo(EquipmentSlot.Type.HUMANOID_ARMOR) == 0) {
            AbstractSkillExecutor loadedSkill = getLoadedSkillForPlayer(player, SkillEnum.SKIN_ARMOR);
            loadedSkill.execute(player.level(), player, new HashMap<>());
        }
    }

    private static AbstractSkillExecutor getLoadedSkillForPlayer(Player player, SkillEnum skill) {
        PlayerSkillCapabilityInterface aSkillCap = IGenericCapability.getUnwrappedPlayerCapability(player, PlayerSkillCapability.INSTANCE);
        AbstractSkillExecutor loadedSkill = aSkillCap.getLoadedSkillExecutor(skill);
        return loadedSkill;
    }

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void onPlayerSetSpawnEvent(PlayerSetSpawnEvent event) {
        if (event.getNewSpawn() != null) {
            //DevilRpg.LOGGER.info("||||||||||||||||||||||||||| SPAWN POINT FIRST {}", event.getNewSpawn());
        } else {
            //DevilRpg.LOGGER.info("||||||||||||||||||||||||||| SPAWN POINT");
        }
    }

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void onPlayerPickupXP(PlayerXpEvent.PickupXp e) {
        //e.getOrb().value *= 0.5;
    }
}
