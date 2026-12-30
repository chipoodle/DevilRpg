/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.chipoodle.devilrpg.eventsubscriber.common;

import net.neoforged.neoforge.network.PacketDistributor;
import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.capability.IGenericCapability;
import com.chipoodle.devilrpg.capability.auxiliar.PlayerAuxiliaryCapability;
import com.chipoodle.devilrpg.capability.auxiliar.PlayerAuxiliaryCapabilityInterface;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapability;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapabilityInterface;
import com.chipoodle.devilrpg.capability.stamina.PlayerStaminaCapability;
import com.chipoodle.devilrpg.capability.stamina.PlayerStaminaCapabilityInterface;
import com.chipoodle.devilrpg.capability.player_minion.PlayerMinionCapability;
import com.chipoodle.devilrpg.capability.player_minion.PlayerMinionCapabilityInterface;
import com.chipoodle.devilrpg.entity.ISoulEntity;
import com.chipoodle.devilrpg.entity.ITamableEntity;
import com.chipoodle.devilrpg.entity.MinionInteractionPolicy;
import com.chipoodle.devilrpg.entity.SoulBear;
import com.chipoodle.devilrpg.entity.SoulWisp;
import com.chipoodle.devilrpg.entity.SoulWispWorker;
import com.chipoodle.devilrpg.entity.SoulWolf;
import com.chipoodle.devilrpg.network.payload.PotionPayload;
import com.chipoodle.devilrpg.util.EventUtils;
import com.chipoodle.devilrpg.util.WerewolfBlockInteractionPolicy;
import com.chipoodle.devilrpg.util.SkillEnum;
import com.chipoodle.devilrpg.world.RitualCircleGenerator;
import com.chipoodle.devilrpg.world.StarterSettlementManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import com.chipoodle.devilrpg.guard.GuardIdentity;
import com.chipoodle.devilrpg.guard.GuardProgression;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.Villager;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent.LivingJumpEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;


/**
 * @author Christian
 */

@EventBusSubscriber(modid = DevilRpg.MODID)
public class CommonForgeInteractionEventSubscriber {

    public static final double XY_JUMP_FACTOR = 2;

    /**
     * Increase jump height by 1 when Werewolf form
     */
    @SubscribeEvent(priority = EventPriority.NORMAL, receiveCanceled = true)
    public static void onLivingJumpEvent(LivingJumpEvent event) {
        if (event.getEntity() instanceof Player) {
            //Salta más cuando está transformado
            BiConsumer<LivingJumpEvent, PlayerAuxiliaryCapabilityInterface> c = (eve, auxiliar) -> {
                Vec3 motion = eve.getEntity().getDeltaMovement();

                PlayerSkillCapabilityInterface skillCap = event.getEntity()
                        .getData(PlayerSkillCapability.INSTANCE);
                int points = skillCap.getSkillsPoints().get(SkillEnum.TRANSFORM_WEREWOLF);
                double yJumpFactor = (points * 0.005) + 0.03f; // max 0.13
                double xyJumpFactor = (points * 0.05) + 1; // Salta el doble de distancia hacia todas direcciones cuando points = 20 (x controla rectas, z diagonales)
                eve.getEntity().setDeltaMovement(motion.x() * xyJumpFactor, motion.y() + yJumpFactor, motion.z() * xyJumpFactor);
            };
            EventUtils.onWerewolfTransformation((Player) event.getEntity(), c, event);
        }
    }

    /**
     * Increase fall damage threshold by 1 block when in werewolf form
     */
    @SubscribeEvent(priority = EventPriority.NORMAL, receiveCanceled = true)
    public static void onLivingFallEvent(LivingFallEvent event) {
        if (event.getEntity() instanceof Player) {
            //el daño por caida es menor cuando está transformado
            BiConsumer<LivingFallEvent, PlayerAuxiliaryCapabilityInterface> c = (eve, auxiliar) -> {
                if (eve.getDistance() > 1) {
                    eve.setDistance(eve.getDistance() - 1);
                }
            };
            EventUtils.onWerewolfTransformation((Player) event.getEntity(), c, event);
        }
    }

    @SubscribeEvent(priority = EventPriority.NORMAL, receiveCanceled = true)
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        BiConsumer<PlayerInteractEvent.RightClickItem, PlayerAuxiliaryCapabilityInterface> c = (eve, aux) -> {
            // UN LIBRO ESCRITO SE PUEDE LEER TAMBIÉN TRANSFORMADO (23-sep-2026): lo que se bloquea con la
            // transformación es USAR objetos (comer, beber, lanzar), pero el Diario del Invocado es un libro y el
            // jugador lo tiene que poder abrir cuando quiera —lo pidió así (*"debe ser un libro que pueda leer"*) y
            // su estado normal de juego es el hombre lobo—. Sin esta excepción, el clic derecho se cancelaba y el
            // libro **no abría nada** (el servidor nunca llegaba a `WrittenBookItem.use`, que es el que manda el
            // paquete que abre la pantalla del libro).
            if (eve.getItemStack().is(Items.WRITTEN_BOOK)) {
                return;
            }
            eve.getEntity().swinging = false;
            eve.setCanceled(true);

        };
        //DevilRpg.LOGGER.debug("--------RightClickItem");
        EventUtils.onWerewolfTransformation(event.getEntity(), c, event);
    }


    @SubscribeEvent(priority = EventPriority.NORMAL, receiveCanceled = true)
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        BiConsumer<PlayerInteractEvent.LeftClickBlock, PlayerAuxiliaryCapabilityInterface> c = (eve, aux) -> {
            eve.getEntity().swinging = false;
            eve.setCanceled(true);
        };
        EventUtils.onWerewolfTransformation(event.getEntity(), c, event);
    }

    @SubscribeEvent(priority = EventPriority.NORMAL, receiveCanceled = true)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(
                event.getLevel().getBlockState(event.getPos()).getBlock());
        if (WerewolfBlockInteractionPolicy.allowsWhileTransformed(blockId, event.getItemStack().isEmpty())) {
            return;
        }

        BiConsumer<PlayerInteractEvent.RightClickBlock, PlayerAuxiliaryCapabilityInterface> c = (eve, aux) -> {
            eve.getEntity().swinging = false;
            eve.setCanceled(true);
        };
        EventUtils.onWerewolfTransformation(event.getEntity(), c, event);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        BiConsumer<PlayerInteractEvent.EntityInteractSpecific, PlayerAuxiliaryCapabilityInterface> c = (eve, aux) -> {
            eve.getEntity().swinging = false;
            eve.setCanceled(true);

        };
        EventUtils.onWerewolfTransformation(event.getEntity(), c, event);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        BiConsumer<PlayerInteractEvent.EntityInteract, PlayerAuxiliaryCapabilityInterface> c = (eve, aux) -> {
            eve.getEntity().swinging = false;
            eve.setCanceled(true);
            //DevilRpg.LOGGER.debug("--------EntityInteract {}",event.getResult());
        };
        EventUtils.onWerewolfTransformation(event.getEntity(), c, event);
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        BiConsumer<AttackEntityEvent, PlayerAuxiliaryCapabilityInterface> c = (eve, aux) -> {
            eve.getEntity().swinging = false;
            //eve.setCanceled(true);
            PlayerStaminaCapabilityInterface staminaCap = IGenericCapability.getUnwrappedPlayerCapability(event.getEntity(), PlayerStaminaCapability.INSTANCE);
            //Stamina generation
            staminaCap.addStamina(1.f, event.getEntity());
        };
        EventUtils.onWerewolfTransformation(event.getEntity(), c, event);
    }

    /**
     * Right-click policy for every summoned minion:
     * - no stick: consume the interaction without doing anything;
     * - stick in either hand: the owner dismisses the minion;
     * - Worker Wisp owner with a valid tool: let its mobInteract receive the tool;
     * - owner's SoulBear with the MountBear passive unlocked: let its mobInteract mount the player
     *   (right click) or open its storage screen (secondary use).
     *
     * Both interaction event variants are handled so interactAt cannot bypass the contract.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void onMinionEntityInteract(PlayerInteractEvent.EntityInteract event) {
        handleMinionRightClick(event.getEntity(), event.getTarget(), event.getHand(), event::setCanceled);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void onMinionEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        handleMinionRightClick(event.getEntity(), event.getTarget(), event.getHand(), event::setCanceled);
    }

    private static void handleMinionRightClick(Player player, Entity target,
                                               InteractionHand hand,
                                               Consumer<Boolean> setCanceled) {
        if (!(target instanceof ITamableEntity minion)) {
            return;
        }

        boolean isOwner = player.getUUID().equals(minion.getOwnerUUID());
        boolean stickInEitherHand = player.getMainHandItem().is(Items.STICK)
                || player.getOffhandItem().is(Items.STICK);
        boolean isWorker = target instanceof SoulWispWorker;
        boolean workerHasAcceptedTool = false;

        if (isWorker && isOwner) {
            workerHasAcceptedTool = SoulWispWorker.canAcceptTool(player, player.getItemInHand(hand));
            // A valid offhand tool must be allowed past the empty-main-hand attempt, which returns PASS
            // from SoulWispWorker.mobInteract so Minecraft can retry with OFF_HAND.
            if (!workerHasAcceptedTool && hand == InteractionHand.MAIN_HAND
                    && player.getMainHandItem().isEmpty()) {
                workerHasAcceptedTool = SoulWispWorker.canAcceptTool(player, player.getOffhandItem());
            }
        }

        boolean mountBearInteraction = isOwner && target instanceof SoulBear bear
                && bear.isMountInteractionEnabled();

        MinionInteractionPolicy.Action action = MinionInteractionPolicy.decide(
                true, isOwner, stickInEitherHand, isWorker, workerHasAcceptedTool, mountBearInteraction);

        switch (action) {
            case PASS, ALLOW_WORKER_TOOL -> {
                return;
            }
            case CONSUME_WITHOUT_ACTION -> {
                setCanceled.accept(true);
                return;
            }
            case DESPAWN -> {
                setCanceled.accept(true);
                if (player.level().isClientSide) {
                    return;
                }

                Entity minionEntity = (Entity) minion;
                PlayerMinionCapabilityInterface minionCap =
                        IGenericCapability.getUnwrappedPlayerCapability(player, PlayerMinionCapability.INSTANCE);
                if (minionCap != null && minion instanceof SoulWolf wolf) {
                    minionCap.removeSoulWolf(player, wolf);
                } else if (minionCap != null && minion instanceof SoulBear bear) {
                    minionCap.removeSoulBear(player, bear);
                } else if (minionCap != null && minion instanceof SoulWisp wisp) {
                    minionCap.removeWisp(player, wisp);
                } else {
                    minionEntity.discard();
                }

                DevilRpg.LOGGER.info("[Minion] {} dismissed {} ({}) with a stick",
                        player.getName().getString(), EntityType.getKey(minionEntity.getType()),
                        minionEntity.getUUID());
                player.displayClientMessage(Component.literal("Invocación despedida."), true);
            }
        }
    }

	/*@SubscribeEvent
	public static void onLivingUpdateEvent(LivingUpdateEvent event) {

		 * Collection<EffectInstance> activePotionEffects =
		 * event.getEntityLiving().getActivePotionEffects();
		 * DevilRpg.LOGGER.info("---->Entity: "+event.getEntityLiving().getType() +
		 * "active potion effects: "+activePotionEffects);

	}*/

    @SubscribeEvent
    public static void onCriticalHitEvent(CriticalHitEvent event) {
        /*
         * event.getPlayer() .sendMessage(new StringTextComponent( "Critical hit on " +
         * event.getTarget().getName().getStringTruncated(10) + " by " +
         * event.getPlayer().getName().getStringTruncated(10)),
         * event.getPlayer().getUUID());
         */

    }

    /**
     * Updates potion effects on client
     */
    @SubscribeEvent
    public static void onPotionAddedEvent(MobEffectEvent.Added event) {
        handlePotionEvent(event);
    }

    @SubscribeEvent
    public static void onPotionExpiredEvent(MobEffectEvent.Expired event) {
        handlePotionEvent(event);
    }

    private static void handlePotionEvent(MobEffectEvent event) {

        if (
                event.getEntity() instanceof ISoulEntity &&
                        event.getEntity() instanceof ITamableEntity minion &&
                        event.getEffectInstance() != null
        ) {
            LivingEntity owner = minion.getOwner();
            if (owner instanceof ServerPlayer && !event.getEntity().level().isClientSide()) {
                MobEffectInstance potionEffect = event.getEffectInstance();
                CompoundTag effectInstanceNbt = (CompoundTag) potionEffect.save();
                effectInstanceNbt.putUUID(PotionPayload.ENTITY_ID_KEY, event.getEntity().getUUID());
                effectInstanceNbt.putString(PotionPayload.EFFECT_EVENT_TYPE, event.getClass().getSimpleName());
                PacketDistributor.sendToPlayer((ServerPlayer) owner, new PotionPayload(effectInstanceNbt));
            }
        }
    }

    @SubscribeEvent
    public static void onLivingHurtEvent(LivingIncomingDamageEvent event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        Entity atacante = event.getSource().getEntity();
        if (atacante == null) {
            // Sin atacante (p. ej. el daño MINION_DEATH con el que el mod retira minions) no se toca NUNCA.
            return;
        }
        if (esFuegoAmigo(event.getEntity(), atacante)) {
            event.setCanceled(true);
        }
    }

    /**
     * Blindaje anti-fuego-amigo: un minion no puede <b>apuntar</b> a otro minion del mismo dueño (ni a su dueño).
     * <p>
     * Ya había protecciones ({@code isAlliedTo}, {@code wantsToAttack}), pero las usan los goals de targeting y
     * el {@code HurtByTargetGoal} de vanilla — venganza al ser herido, que además <b>avisa a los demás lobos con
     * setAlertOthers()</b> — se las salta. Un golpe suelto acababa con la manada entera mordiéndose entre sí.
     */
    @SubscribeEvent
    public static void onLivingChangeTarget(LivingChangeTargetEvent event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        if (esFuegoAmigo(event.getEntity(), event.getNewAboutToBeSetTarget())) {
            event.setNewAboutToBeSetTarget(null);
        }
    }

    /**
     * ¿Esto sería fuego amigo? Sí cuando el que ataca es el dueño del minion agredido, o cuando los dos son
     * minions del <b>mismo</b> dueño.
     */
    private static boolean esFuegoAmigo(Entity victima, Entity atacante) {
        if (victima == null || atacante == null || victima == atacante) {
            return false;
        }
        if (victima instanceof ITamableEntity minion
                && minion.getOwnerUUID() != null
                && minion.getOwnerUUID().equals(atacante.getUUID())) {
            return true; // el dueño pegando a su propio minion
        }
        if (atacante instanceof ITamableEntity atacanteMinion && victima instanceof ITamableEntity victimaMinion) {
            return atacanteMinion.getOwnerUUID() != null
                    && atacanteMinion.getOwnerUUID().equals(victimaMinion.getOwnerUUID());
        }
        return false;
    }

    /** Registro de entidades congeladas (UUID -> ticks restantes) para emitir particulas de hielo. */
    private static final Map<UUID, Integer> FROZEN = new ConcurrentHashMap<>();

    /** Marca una criatura como congelada durante {@code ticks}. */
    public static void markFrozen(UUID entityId, int ticks) {
        FROZEN.put(entityId, ticks);
    }

    /**
     * Mientras un enemigo este congelado (Frost Bite), emite particulas de hielo en sus patas/cuerpo
     * durante los segundos que dura el efecto, para visualizar la congelacion sin usar render layers.
     */
    @SubscribeEvent
    public static void onServerTickFrozen(ServerTickEvent.Post event) {
        if (FROZEN.isEmpty()) {
            return;
        }
        var server = event.getServer();
        // Se itera una copia de las claves para poder actualizar/eliminar con seguridad
        // (los entries de ConcurrentHashMap son inmutables y no permiten setValue).
        for (UUID id : new java.util.ArrayList<>(FROZEN.keySet())) {
            Integer remaining = FROZEN.get(id);
            if (remaining == null) {
                continue;
            }
            // Buscar la entidad en cualquier nivel del servidor.
            LivingEntity living = null;
            for (ServerLevel level : server.getAllLevels()) {
                if (level.getEntity(id) instanceof LivingEntity l) {
                    living = l;
                    break;
                }
            }
            if (living == null || living.isRemoved()) {
                FROZEN.remove(id); // ya no existe -> limpiar
                continue;
            }
            int next = remaining - 1;
            if (next <= 0) {
                FROZEN.remove(id); // se acabo el efecto -> limpiar
                continue;
            }
            // Emitir particulas de hielo cada 3 ticks en el nivel de la entidad.
            if (living.tickCount % 3 == 0 && living.level() instanceof ServerLevel sl) {
                double x = living.getX();
                double y = living.getY();
                double z = living.getZ();
                sl.sendParticles(ParticleTypes.SNOWFLAKE, x, y + 0.3, z, 2, 0.35, 0.2, 0.35, 0.05);
                sl.sendParticles(ParticleTypes.CRIT, x, y + 0.1, z, 1, 0.2, 0.15, 0.2, 0.1);
            }
            FROZEN.put(id, next);
        }
    }

    @SubscribeEvent
    public static void onEntitySpawn(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof Player player) {            PlayerAuxiliaryCapabilityInterface playerCapability = IGenericCapability.getUnwrappedPlayerCapability(player, PlayerAuxiliaryCapability.INSTANCE);
            Vec3 spawnPoint = playerCapability.getSpawnPoint();
            if (spawnPoint == null) {
                playerCapability.setSpawnPoint(player.position(), player);
            }
            // El ANCLA (círculo ritual de inicio del mundo) se fija una sola vez al spawn del mundo.
            // En mundos antiguos el ancla ya existe: se ejecuta la reconciliación idempotente del
            // ritual (retirar huesos antiguos solo en sus posiciones y añadir la amatista sin pisar
            // bloques ajenos), sin regenerar el anillo.
            if (event.getLevel() instanceof ServerLevel serverLevel) {
                BlockPos anchor = serverLevel.getSharedSpawnPos();
                if (playerCapability.getAnchorPoint() == null) {
                    playerCapability.setAnchorPoint(Vec3.atCenterOf(anchor), player);
                }
                boolean newRitual = RitualCircleGenerator.generate(serverLevel, anchor);
                RitualCircleGenerator.reconcile(serverLevel, anchor);
                StarterSettlementManager.onRitualGenerated(serverLevel, anchor, newRitual);
            }
        }
        /*if (!event.getLevel().isClientSide() && event.getEntity() instanceof Zombie) {
            if (event.getLevel().getRandom().nextInt(100) < 5) { // Probabilidad del 5%
                AggressiveZombieEntity aggressiveZombie = new AggressiveZombieEntity(ModEntities.AGGRESSIVE_ZOMBIE.get(), event.getLevel());
                aggressiveZombie.moveTo(event.getEntity().getX(), event.getEntity().getY(), event.getEntity().getZ(), event.getEntity().getYRot(), event.getEntity().getXRot());
                event.getLevel().addFreshEntity(aggressiveZombie);
                event.setCanceled(true); // Reemplazar el Zombie normal
            }
        }*/
    }

    /**
     * <b>LA MILICIA APRENDE MATANDO</b> (I62, lo pidió el jugador: *"los guardias se van haciendo más fuertes y con
     * más salud conforme van matando enemigos… la progresión es gradual"*). Cada vez que muere un <b>monstruo</b> a
     * manos de un aldeano que está <b>de guardia</b>, se le apunta la muerte y se le recalculan sus atributos.
     * <p>
     * {@code getSource().getEntity()} es el <b>dueño del disparo</b>, así que también cuenta lo que matan los
     * <b>arqueros</b> con la flecha (que es el caso más común). Solo cuentan los {@code Monster}: un guardia que mate
     * una vaca o (Dios no quiera) a otro aldeano no sube.
     */
    @SubscribeEvent
    public static void onGuardiaMata(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide() || !(event.getEntity() instanceof Monster)) {
            return;
        }
        Villager guardia = null;
        if (event.getSource().getEntity() instanceof Villager direct) {
            guardia = direct;
        } else if (event.getSource().getDirectEntity() instanceof net.minecraft.world.entity.projectile.Projectile projectile
                && projectile.getOwner() instanceof Villager owner) {
            guardia = owner;
        }
        if (guardia != null && GuardIdentity.esGuardia(guardia)) {
            GuardProgression.addKill(guardia);
        }
    }

}
