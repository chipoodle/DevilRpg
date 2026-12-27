package com.chipoodle.devilrpg.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.Holder;
import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.capability.player_minion.PlayerMinionCapability;
import com.chipoodle.devilrpg.capability.player_minion.PlayerMinionCapabilityInterface;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapability;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapabilityInterface;
import com.chipoodle.devilrpg.init.ModDamageTypes;
import com.chipoodle.devilrpg.util.IRenderUtilities;
import com.chipoodle.devilrpg.util.SkillEnum;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.util.TimeUtil;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.PowerableMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.util.AirAndWaterRandomPos;
import net.minecraft.world.entity.ai.util.HoverRandomPos;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;


public abstract class SoulWisp extends TamableAnimal implements ITamableEntity, FlyingAnimal, ISoulEntity, PowerableMob, NeutralMob, IPassiveMinionUpdater<SoulWisp> {

    protected static final double DISTANCIA_EFECTO = 20;
    protected static final int DURATION_TICKS = 120;

    private static final EntityDataAccessor<Integer> DATA_REMAINING_ANGER_TIME = SynchedEntityData.defineId(SoulWisp.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_CHOPPING = SynchedEntityData.defineId(SoulWisp.class, EntityDataSerializers.BOOLEAN);
    private static final UniformInt PERSISTENT_ANGER_TIME = TimeUtil.rangeOfSeconds(20, 39);
    private final int SALUD_INICIAL = 4;

    protected int puntosAsignados = 0;
    protected double saludMaxima = SALUD_INICIAL;
    protected Holder<MobEffect> efectoPrimario;
    protected Holder<MobEffect> efectoSecundario;
    protected boolean esBeneficioso;
    private UUID lastHurtBy;

    private float holdingItemAnimationTicks;
    private float holdingItemAnimationTicks0;
    private SkillEnum wispType;

    public SoulWisp(EntityType<? extends SoulWisp> type, Level worldIn) {
        super(type, worldIn);
        this.moveControl = new FlyingMoveControl(this, 20, true);
        this.lookControl = new WispLookControl(this);
        this.setPathfindingMalus(PathType.WATER, -1.0F);
        this.setPathfindingMalus(PathType.WATER_BORDER, 16.0F);
        this.setPathfindingMalus(PathType.FENCE, -1.0F);
        // Ningún wisp usa armadura ni el pickup automático de mobs; el Worker recoge con su propio
        // Collector (inventario interno) y el pickup vanilla solo lograba equipar petos robados.
        this.setCanPickUpLoot(false);
    }

    /**
     * Called in EntityAttributeCreationEvent event
     *
     * @return AttributeSupplier.Builder
     */
    public static AttributeSupplier.Builder setAttributes() {
        return TamableAnimal.createMobAttributes()
                .add(Attributes.MOVEMENT_SPEED, 0.3F)
                .add(Attributes.FLYING_SPEED, 0.9F)
                .add(Attributes.MAX_HEALTH, 8.0D)
                .add(Attributes.FOLLOW_RANGE, 48.0D)
                .add(Attributes.ATTACK_DAMAGE, 2.0D)
                .add(Attributes.ARMOR, 0.0D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_REMAINING_ANGER_TIME, 0);
        builder.define(DATA_CHOPPING, false);
    }

    public boolean isChopping() {
        return this.entityData.get(DATA_CHOPPING);
    }

    public void setChopping(boolean chopping) {
        this.entityData.set(DATA_CHOPPING, chopping);
    }

    @Override
    public float getWalkTargetValue(@NotNull BlockPos pos, LevelReader worldIn) {
        return worldIn.getBlockState(pos).isAir() ? 10.0F : 0.0F;
    }

    @Override
    protected void registerGoals() {

        this.goalSelector.addGoal(0, new PanicGoal(this, 1.25D));
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new FollowOwnerGoal(this, 1.0D, 3.0F, 7.0F));
        this.goalSelector.addGoal(2, new WaterAvoidingRandomFlyingGoal(this, 1.0D));
        //// this.goalSelector.addGoal(3, new FollowMobGoal(this, 1.0D, 3.0F,7.0F));
        //// this.goalSelector.addGoal(5, new FollowParentGoal(this, 1.25D));
        this.goalSelector.addGoal(8, new SoulWisp.WanderGoal());
        // this.goalSelector.addGoal(9, new SwimGoal(this));

    }

    /**
     * Minion persistente: NO muere por no encontrar al dueño (desconectado o en otra dimensión). Solo muere
     * si el dueño existe y está muerto, o si lo matan. Vale para los tres wisps (salud, arquero y worker).
     */
    @Override
    public boolean despawnsWithoutOwner() {
        return false;
    }

    /** Minion persistente: el despawn vanilla por lejanía no debe borrarlo si se queda atrás. */
    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    public void updateLevel(Player owner, Holder<MobEffect> efectoPrimario, Holder<MobEffect> efectoSecundario, SkillEnum wispType, boolean esBeneficioso) {
        tame(owner);
        // Usar el `owner` que nos pasan, NO getOwner(): durante el evento de entrada al mundo el jugador todavia
        // no esta registrado en el nivel, getOwner() es null y el requireNonNull petaba (te echaba de la partida).
        PlayerSkillCapabilityInterface skill = owner.getData(PlayerSkillCapability.INSTANCE);
        this.efectoPrimario = efectoPrimario;
        this.efectoSecundario = efectoSecundario;
        this.esBeneficioso = esBeneficioso;
        if (skill != null) {
            this.puntosAsignados = Objects.requireNonNull(skill.getSkillsPoints()).get(wispType);
            saludMaxima = 0.6 * this.puntosAsignados + SALUD_INICIAL;
            // DevilRpg.LOGGER.debug("SoulWispEntity.updateLevel.saludMaxima{}",saludMaxima);
            this.wispType = wispType;
        }

        Objects.requireNonNull(this.getAttribute(Attributes.FLYING_SPEED)).setBaseValue(0.9F);
        Objects.requireNonNull(this.getAttribute(Attributes.MAX_HEALTH)).setBaseValue(saludMaxima);
        Objects.requireNonNull(this.getAttribute(Attributes.ARMOR)).setBaseValue(0.0D);
        Objects.requireNonNull(this.getAttribute(Attributes.MOVEMENT_SPEED)).setBaseValue(0.3F);
        Objects.requireNonNull(this.getAttribute(Attributes.ATTACK_DAMAGE)).setBaseValue(2.0D);
        Objects.requireNonNull(this.getAttribute(Attributes.FOLLOW_RANGE)).setBaseValue(48.0D);
        setHealth((float) saludMaxima);
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        // No escribir "Owner"/"OwnerUUID" como texto vacio: machacaba el UUID del dueno de TamableAnimal y el
        // wisp recargado (adoptado o tras un reinicio) se quedaba sin dueno.
    }

    /**
     * (abstract) Protected helper method to read subclass entity data from NBT.
     */
    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag compound) {
        super.readAdditionalSaveData(compound);
    }

    /**
     * Called to update the entity's position/logic.
     */
    @Override
    public void tick() {
        super.tick();

        this.holdingItemAnimationTicks0 = this.holdingItemAnimationTicks;
        if (this.hasItemInMainHand()) {
            this.holdingItemAnimationTicks = Mth.clamp(this.holdingItemAnimationTicks + 1.0F, 0.0F, 5.0F);
        } else {
            this.holdingItemAnimationTicks = Mth.clamp(this.holdingItemAnimationTicks - 1.0F, 0.0F, 5.0F);
        }
        this.enforceNoArmor();

        /*if (this.random.nextFloat() < 0.05F) {
            for (int i = 0; i < this.random.nextInt(2) + 1; ++i) {
                this.addParticle(this.level(), this.getX() - (double) 0.3F, this.getX() + (double) 0.3F,
                        this.getZ() - (double) 0.3F, this.getZ() + (double) 0.3F, this.getY(0.5D),
                        ParticleTypes.CRIMSON_SPORE);
            }
        }*/
    }

    /*private void addParticle(Level worldIn, double p_226397_2_, double p_226397_4_, double p_226397_6_,
                             double p_226397_8_, double posY, SimpleParticleType particleData) {
        worldIn.addParticle(particleData, Mth.lerp(worldIn.random.nextDouble(), p_226397_2_, p_226397_4_), posY,
                Mth.lerp(worldIn.random.nextDouble(), p_226397_6_, p_226397_8_), 0.0D, 0.0D, 0.0D);
    }*/

    @Override
    protected void sendDebugPackets() {
        super.sendDebugPackets();
        // DebugPacketSender.sendBeeInfo(this);
    }

    /**
     * Called frequently so the entity can update its state every tick as required.
     * For example, zombies and skeletons use this to react to sunlight and start to
     * burn.
     */
    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide) {
            if (this.level().getGameTime() % 80L == 0L && (efectoPrimario != null || efectoSecundario != null)) {
                this.addEffectsToPlayers(puntosAsignados, efectoPrimario, efectoSecundario, esBeneficioso);
            }
        }
        addToAiStep(this);
    }

    /**
     * Reaplica el aura inmediatamente (sin esperar al siguiente múltiplo de 80 ticks). Se usa al
     * terminar una restauración o un cambio de dimensión: el aura es continua mientras el wisp está
     * con sus aliados, así que no debe haber un hueco de hasta 4 s tras entrar al mundo.
     */
    public void refreshAuraNow() {
        if (!this.level().isClientSide && (efectoPrimario != null || efectoSecundario != null)) {
            this.addEffectsToPlayers(puntosAsignados, efectoPrimario, efectoSecundario, esBeneficioso);
        }
    }

    /**
     * Returns new PathNavigateGround instance
     */
    @Override
    protected @NotNull PathNavigation createNavigation(@NotNull Level worldIn) {
        FlyingPathNavigation flyingpathnavigator = new FlyingPathNavigation(this, worldIn) {
            public boolean isStableDestination(BlockPos pos) {
                return !SoulWisp.this.level().getBlockState(pos.below()).isAir();
            }

            public void tick() {
                super.tick();
            }
        };
        flyingpathnavigator.setCanOpenDoors(true);
        flyingpathnavigator.setCanFloat(true);
        flyingpathnavigator.setCanPassDoors(true);
        return flyingpathnavigator;
    }

    /**
     * Checks if the parameter is an item which this animal can be fed to breed it
     * (wheat, carrots or seeds depending on the animal type)
     */
    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(ItemTags.FLOWERS);
    }

    @Override
    protected void playStepSound(@NotNull BlockPos pos, @NotNull BlockState blockIn) {
    }

    protected SoundEvent getAmbientSound() {
        return SoundEvents.BEACON_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(@NotNull DamageSource damageSourceIn) {
        return SoundEvents.BEACON_POWER_SELECT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BEACON_DEACTIVATE;
    }

    /**
     * Returns the volume for the sounds this mob makes.
     */
    @Override
    protected float getSoundVolume() {
        return 0.4F;
    }


    @Override
    public boolean causeFallDamage(float distance, float damageMultiplier, @NotNull DamageSource damageSource) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGroundIn, @NotNull BlockState state, @NotNull BlockPos pos) {
    }

    /*protected boolean makeFlySound() {
        return true;
    }*/

    @Override
    public boolean doHurtTarget(@NotNull Entity entityIn) {
        return false;
    }

    /**
     * Called when the entity is attacked.
     */
    public boolean hurt(@NotNull DamageSource source, float amount) {
        return super.hurt(source, amount);
    }

    @Override
    public boolean wantsToAttack(@NotNull LivingEntity target, @NotNull LivingEntity owner) {
        //return ((ITameableEntity)this).wantsToAttack(target, owner);
        return ITamableEntity.super.wantsToAttack(target, owner);
    }


	/*protected void jumpInLiquid(TagKey<Fluid> p_204061_) {
		this.jumpInLiquidInternal();
	}*/

    private void jumpInLiquidInternal() {
        this.setDeltaMovement(this.getDeltaMovement().add(0.0D, 0.01D, 0.0D));
    }

    @Override
    public void jumpInFluid(net.neoforged.neoforge.fluids.@NotNull FluidType type) {
        this.jumpInLiquidInternal();
    }

    @Override
    public boolean isFlying() {
        return !this.onGround();
    }

    /**
     * Returns whether this Entity is on the same team as the given Entity or they
     * share the same owner.
     */
    @Override
    public boolean isAlliedTo(@NotNull Entity entityIn) {
        boolean isOnSameTeam = super.isAlliedTo(entityIn);
        return isOnSameTeam || isEntitySameOwnerAsThis(entityIn, this);
    }

    private void addEffectsToPlayers(int niveles, Holder<MobEffect> primaryEffect, Holder<MobEffect> secondaryEffect, boolean isBeneficial) {
        if (niveles >= 0 && !this.level().isClientSide && primaryEffect != null) {
            // rango entre 0 - 4 el tipo de boost health
            int potenciaPocion = getPotenciaPocion(niveles);
            //DevilRpg.LOGGER.debug("niveles {} potenciaPocion {}",niveles, potenciaPocion);

            double k = this.position().x();
            double l = this.position().y();
            double i1 = this.position().z();
            AABB axisalignedbb = (new AABB(k, l, i1, (k + 1), (l + 1), (i1 + 1)))
                    .inflate(DISTANCIA_EFECTO).expandTowards(0.0D, this.level().getHeight(), 0.0D);

            if (niveles > 0) {
                List<LivingEntity> alliesList = null;
                List<LivingEntity> monsterlist = null;
                if (isBeneficial) {
                    alliesList = getAlliesListWithinAABBRange(axisalignedbb);
                    // Diagnostico: cada 80 ticks dice a cuantos alcanza y con que efectos. Asi se ve en el log si
                    // el aura sale sin efecto primario/secundario (pasivos no aplicados) o sin objetivos.
                    DevilRpg.LOGGER.debug("[Wisp] aura: niveles={} primario={} secundario={} alcance={} aliados={}",
                            niveles, primaryEffect, secondaryEffect, DISTANCIA_EFECTO, alliesList.size());
                    applyPrimaryEffect(primaryEffect, potenciaPocion, alliesList);
                    if (secondaryEffect != null) {
                        applySecondaryEffect(secondaryEffect, alliesList);
                    }

                } else {
                    monsterlist = getEnemiesListWithinAABBRange(axisalignedbb);
                    applyPrimaryEffect(primaryEffect, potenciaPocion, monsterlist);
                    if (secondaryEffect != null) {
                        applySecondaryEffect(secondaryEffect, monsterlist);
                    }
                }
            }
        }
    }

    private void applyPrimaryEffect(Holder<MobEffect> primaryEffect, int amplifierIn, List<LivingEntity> alliesList) {
        for (LivingEntity entity : alliesList) {
            MobEffectInstance pri = new MobEffectInstance(primaryEffect, DURATION_TICKS, amplifierIn, true, true);
            // No mutar antes el MobEffectInstance activo: si se hace, addEffect ve que no hay cambio y
            // no llama a onEffectUpdated, por lo que el cliente nunca recibe el refresco de duración
            // y el efecto desaparece en el cliente a los 120 ticks aunque el servidor siga aplicándolo.
            entity.addEffect(pri);
        }
    }

    private void applySecondaryEffect(Holder<MobEffect> secondaryEffect, List<LivingEntity> alliesList) {
        for (LivingEntity entity : alliesList) {
            MobEffectInstance sec = new MobEffectInstance(secondaryEffect, DURATION_TICKS, 0, true, true);
            // Mismo motivo que en applyPrimaryEffect: dejar que addEffect actualice y sincronice.
            entity.addEffect(sec);
        }
    }

    private List<LivingEntity> getAlliesListWithinAABBRange(AABB axisalignedbb) {
        LivingEntity owner = this.getOwner();
        if (owner == null) {
            return List.of();
        }
        return this.level().getEntitiesOfClass(LivingEntity.class, axisalignedbb)
                .stream().filter(x -> x.isAlliedTo(owner) || x.equals(owner))
                .collect(Collectors.toList());
    }

    private List<LivingEntity> getEnemiesListWithinAABBRange(AABB axisalignedbb) {
        LivingEntity owner = this.getOwner();
        if (owner == null) {
            return List.of();
        }
        return this.level().getEntitiesOfClass(Mob.class, axisalignedbb).stream()
                .filter(x -> !x.isAlliedTo(owner)).map(x -> (LivingEntity) x).collect(Collectors.toList());
    }

    @Override
    public void remove(@NotNull RemovalReason removalReason) {
        super.remove(removalReason);
    }

    /**
     * Called when the mob's health reaches 0.
     */
    @Override
    public void die(@NotNull DamageSource cause) {
        // resolveOwnerForRemoval (no getOwner): con el jugador en otra dimension getOwner() es null y el UUID
        // del wisp se quedaba en la lista para siempre (asi se acumulaban minions muertos).
        Player owner = resolveOwnerForRemoval();
        if (owner != null) {
            PlayerMinionCapabilityInterface minionCap = owner.getData(PlayerMinionCapability.INSTANCE);
            if (minionCap != null) {
                minionCap.removeWisp(owner, this);
            }
        } else {
            DevilRpg.LOGGER.info("[Minion] el wisp {} murio sin dueno localizable; la copia guardada se limpiara al entrar", getUUID());
        }
        if (!this.level().isClientSide)
            dropAllDeathLoot((ServerLevel) level(), cause);
        // super.onDeath(cause);
        customOnDeath();
    }

    private void customOnDeath() {
        level().broadcastEntityEvent(this, (byte) 3);
        this.dead = true;
        this.remove(RemovalReason.DISCARDED);
        IRenderUtilities.customDeadParticles(this.level(), this.random, this);
    }

    protected void dropEquipment() {
        super.dropEquipment();
        if (!this.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
            if (this.hasItemInMainHand()) {
                // Obtiene el ítem de la mano principal
                ItemStack itemStack = this.getItemInHand(InteractionHand.MAIN_HAND);
                if (!itemStack.isEmpty())
                    // Suelta el ítem al mundo
                    this.spawnAtLocation(itemStack);
            }
        }

    }


    public boolean isEsBeneficioso() {
        return esBeneficioso;
    }

    /**
     * Called on the logical server to get a packet to send to the client containing
     * data necessary to spawn your entity. Using Forge's method instead of the
     * default vanilla one allows extra stuff to work such as sending extra data,
     * using a non-default entity factory and having
     * {@link Packet} work.
     * <p>
     * It is not actually necessary for our WildBoarEntity to use Forge's method as
     * it doesn't need any of this extra functionality, however, this is an example
     * mod and many modders are unaware that Forge's method exists.
     *
     * @return The packet with data about your entity
     */

    /**
     * Get the experience points the entity currently has.
     */

    @Override
    public int getRemainingPersistentAngerTime() {
        return this.entityData.get(DATA_REMAINING_ANGER_TIME);
    }

    @Override
    public void setRemainingPersistentAngerTime(int time) {
        this.entityData.set(DATA_REMAINING_ANGER_TIME, time);
    }

    @Override
    public UUID getPersistentAngerTarget() {
        return this.lastHurtBy;
    }

    @Override
    public void setPersistentAngerTarget(@Nullable UUID target) {
        this.lastHurtBy = target;
    }

    @Override
    public void startPersistentAngerTimer() {
        this.setRemainingPersistentAngerTime(PERSISTENT_ANGER_TIME.sample(this.random));
    }

    @Override
    public boolean isPowered() {
        return true;
    }

    /*@Override
    public SoulWisp getBreedOffspring(ServerLevel level, AgeableMob mate) {
        return ModEntities.WISP.get().create(level);
    }*/


    @Override
    public double distanceToSqr(LivingEntity livingentity) {
        return super.distanceToSqr(livingentity);
    }

    @Override
    public float getXRot() {
        return super.getXRot();
    }

    @Override
    public float getYRot() {
        return super.getYRot();
    }

    @Override
    public void moveTo(double d, double p_226328_2_, double e, float getyRot, float getxRot) {
        super.moveTo(d, p_226328_2_, e, getyRot, getxRot);
    }

    @Override
    public Entity getEntity() {
        return this;
    }

    private boolean isOnPickupCooldown() {
        return this.getBrain().checkMemory(MemoryModuleType.ITEM_PICKUP_COOLDOWN_TICKS, MemoryStatus.VALUE_PRESENT);
    }

    @Override
    public boolean canPickUpLoot() {
        return false;
    }

    /**
     * Los wisps no llevan armadura. Si una partida vieja tiene un peto equipado (el antiguo
     * pickup automático del Worker se lo puso al pasar sobre un drop), se le quita y se devuelve
     * al suelo; el atributo ARMOR vuelve a 0. Ningún wisp debe mostrar barra de armadura.
     */
    private void enforceNoArmor() {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = this.getItemBySlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            this.setItemSlot(slot, ItemStack.EMPTY);
            if (!this.level().isClientSide) {
                this.spawnAtLocation(stack);
            }
        }
        if (this.getAttribute(Attributes.ARMOR) != null
                && this.getAttribute(Attributes.ARMOR).getBaseValue() != 0.0D) {
            this.getAttribute(Attributes.ARMOR).setBaseValue(0.0D);
        }
    }

    public boolean hasItemInMainHand() {
        return !this.getItemInHand(InteractionHand.MAIN_HAND).isEmpty();
    }

    public boolean hasItemInOffHand() {
        return !this.getItemInHand(InteractionHand.OFF_HAND).isEmpty();
    }

    public boolean canBeLeashed(@NotNull Player p_30396_) {
        return false;
    }

    public SkillEnum getWispType() {
        return wispType;
    }

    protected void removeInteractionItem(Player player, ItemStack itemStack) {
        if (!player.getAbilities().instabuild) {
            itemStack.shrink(1);
        }

    }

    @Override
    public @NotNull InteractionResult mobInteract(@NotNull Player player, @NotNull InteractionHand hand) {
        if (this.getOwner() != null && player == this.getOwner() && hand == InteractionHand.OFF_HAND) {
            if (this.isOwnedBy(player) || this.isTame()) {
                DamageSource damagesource = new DamageSource(
                        this.level()
                                .registryAccess()
                                .registryOrThrow(Registries.DAMAGE_TYPE)
                                .getHolderOrThrow(ModDamageTypes.MINION_DEATH));
                this.die(damagesource);
                return InteractionResult.SUCCESS;
            }
        }


        return InteractionResult.PASS;
    }

    static class WispLookControl extends LookControl {
        WispLookControl(Mob beeIn) {
            super(beeIn);
        }

        public void tick() {
            super.tick();
        }
    }

    class WanderGoal extends Goal {
        WanderGoal() {
            this.setFlags(EnumSet.of(Goal.Flag.MOVE));
        }

        /**
         * Returns whether execution should begin. You can also read and cache any state
         * necessary for execution in this method as well.
         */
        public boolean canUse() {
            return SoulWisp.this.navigation.isDone() && SoulWisp.this.random.nextInt(20) == 0 /*&& SoulWisp.this.hasItemInMainHand()*/;
        }

        /**
         * Returns whether an in-progress EntityAIBase should continue executing
         */
        public boolean canContinueToUse() {
            return SoulWisp.this.navigation.isInProgress() /*!SoulWisp.this.isChopping()*/;
        }

        /**
         * Execute a one shot task or start executing a continuous task
         */
        public void start() {
            Vec3 vec3d = this.findPos();
            if (vec3d != null) {
                SoulWisp.this.navigation.moveTo(SoulWisp.this.navigation.createPath(BlockPos.containing(vec3d), 1), 1.0D);
            }
        }

        @Nullable
        private Vec3 findPos() {
            Vec3 vec3;
            vec3 = SoulWisp.this.getViewVector(0.0F);
            // int i = 8;
            Vec3 vector3d2 = HoverRandomPos.getPos(SoulWisp.this, 8, 7, vec3.x, vec3.z, ((float) Math.PI / 2F), 3, 1);
            return vector3d2 != null ? vector3d2 : AirAndWaterRandomPos.getPos(SoulWisp.this, 8, 4, -2, vec3.x, vec3.z, (float) Math.PI / 2F);
        }
    }
}
