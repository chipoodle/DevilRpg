package com.chipoodle.devilrpg.entity;

import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.capability.IGenericCapability;
import com.chipoodle.devilrpg.capability.player_minion.PlayerMinionCapability;
import com.chipoodle.devilrpg.capability.player_minion.PlayerMinionCapabilityInterface;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapability;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapabilityInterface;
import com.chipoodle.devilrpg.entity.container.MountablePetContainerMenu;
import com.chipoodle.devilrpg.entity.goal.TamablePetFollowOwnerGoal;
import com.chipoodle.devilrpg.entity.goal.TamablePetOwnerHurtByTargetGoal;
import com.chipoodle.devilrpg.entity.goal.TamablePetOwnerHurtTargetGoal;
import com.chipoodle.devilrpg.init.ModEntities;
import com.chipoodle.devilrpg.util.IRenderUtilities;
import com.chipoodle.devilrpg.util.SkillEnum;
import com.chipoodle.devilrpg.util.TargetUtils;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.protocol.Packet;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.TimeUtil;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.Container;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PowerableMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;

import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.ResetUniversalAngerTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Turtle;
import net.minecraft.world.entity.animal.horse.AbstractChestedHorse;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

public class SoulBear extends AbstractChestedHorse implements ITamableEntity, ISoulEntity, PowerableMob, NeutralMob, IPassiveMinionUpdater<SoulBear> {

    private static final ResourceLocation ARMOR_MODIFIER_ID = ResourceLocation.fromNamespaceAndPath(DevilRpg.MODID, "soul_bear_armor");
    private static final UniformInt PERSISTENT_ANGER_TIME = TimeUtil.rangeOfSeconds(20, 39);
    private static final int PROBABILITY_MULTIPLIER = 5;
    private static final int DURATION_TICKS = 100;

    private static final double RADIUS_PARTICLES = 1.0;
    private static final int NUMBER_OF_PARTICLES_WAR_BEAR = 3;
    private static final double SPLASH_DAMAGE_FACTOR = 0.35F;
    //private static final DataParameter<Boolean> DATA_STANDING_ID = EntityDataManager.defineId(SoulBearEntity.class,DataSerializers.BOOLEAN);
    private final int SALUD_INICIAL = 20;
    private float clientSideStandAnimationO;
    private float clientSideStandAnimation;
    private int warningSoundTicks;
    private int remainingPersistentAngerTime;
    private UUID persistentAngerTarget;
    private boolean orderedToSit;
    private int puntosAsignados = 0;
    private double saludMaxima = SALUD_INICIAL;
    private double initialArmor;

    private boolean isAttacking;

    private Integer warBear = 0;
    private Integer mountBear = 0;
    /**
     * True cuando esta entidad ya trae su inventario desde su propio NBT (chunk, Stored_Minions,
     * restoreFrom...). En ese caso el capability del jugador NO debe sobrescribirlo; el capability
     * solo es respaldo para un oso nuevo/re-invocado tras morir.
     */
    private boolean hasInventoryData;
    /** Evita que los cambios de montura/equipo internos de updateLevel/readAdditionalSaveData cuenten como edición del jugador. */
    private boolean suppressInventorySync;
    /** Slots leídos de NBT que aún no caben en el contenedor; se aplican al redimensionar (updateLevel). */
    private ListTag pendingInventoryItems;

    // True mientras el jugador tiene abierto el inventario/cofre del oso: el oso no se mueve.
    private boolean inventoryOpen;

    // Sincronizado al cliente para que el oso sepa (y el jugador controla) que es montable.
    private static final EntityDataAccessor<Integer> DATA_MOUNT_BEAR = SynchedEntityData.defineId(SoulBear.class, EntityDataSerializers.INT);


    public SoulBear(EntityType<? extends SoulBear> type, Level worldIn) {
        super(type, worldIn);
    }

    public static AttributeSupplier.Builder setAttributes() {
        return TamableAnimal.createMobAttributes()
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.MAX_HEALTH, 8.0D)
                .add(Attributes.FOLLOW_RANGE, 16.0D)
                .add(Attributes.ATTACK_DAMAGE, 2.0D)
                .add(Attributes.ARMOR, 0.35D)
                .add(Attributes.JUMP_STRENGTH, 0.7D);
    }

    @Override
    public AgeableMob getBreedOffspring(@NotNull ServerLevel level, @NotNull AgeableMob ageable) {
        return ModEntities.SOUL_BEAR.get().create(level);
    }

    /**
     * Checks if the parameter is an item which this animal can be fed to breed it
     * (wheat, carrots or seeds depending on the animal type)
     */
    @Override
    public boolean isFood(@NotNull ItemStack stack) {
        return false;
    }

    @Override
    protected void registerGoals() {
        // super.registerGoals();
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(4, new FollowParentGoal(this, 1.25D));
        this.goalSelector.addGoal(5, new SoulBear.MeleeAttackGoal());
        this.goalSelector.addGoal(5, new RandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(6, new TamablePetFollowOwnerGoal(this, 1.0D, 10.0F, 2.0F, false));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new TamablePetOwnerHurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new TamablePetOwnerHurtTargetGoal(this));
        this.targetSelector.addGoal(3, (new HurtByTargetGoal(this)).setAlertOthers());
        this.targetSelector.addGoal(5,
                new NearestAttackableTargetGoal<>(this, Mob.class, 10, false, false, (entity) -> (!ITamableEntity.esCriaturaPacificaONeutral(entity) || ITamableEntity.elDuenoLeEstaAtacando(this.getOwner(), entity)) &&
                        !(entity instanceof Villager)
                                && !(entity instanceof Llama)
                                && !(entity instanceof Turtle)
                                && !(entity instanceof IronGolem)
                                && !(entity instanceof ITamableEntity && Objects.equals(((ITamableEntity) entity).getOwnerUUID(), this.getOwnerUUID()))
                ));
        this.targetSelector.addGoal(8, new ResetUniversalAngerTargetGoal<>(this, true));

    }

    /**
     * Minion persistente: NO muere por no encontrar al dueño (desconectado o en otra dimensión). Solo muere
     * si el dueño existe y está muerto, o si lo matan. Su estado (incluido el inventario) se guarda en la
     * capability de minions del jugador.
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

    public void updateLevel(Player owner) {
        this.suppressInventorySync = true;
        if (!this.isTame() || !owner.getUUID().equals(this.getOwnerUUID())) {
            tame(owner);
        }
        DevilRpg.LOGGER.debug("-------> updateLevel getOwnerUUID() {} ", this.getOwnerUUID());
        DevilRpg.LOGGER.debug("-------> updateLevel getUUID() {} ", this.getUUID());
        PlayerSkillCapabilityInterface skill = IGenericCapability.getUnwrappedPlayerCapability(owner, PlayerSkillCapability.INSTANCE);
        if (skill != null) {
            this.puntosAsignados = skill.getSkillsPoints().get(SkillEnum.SUMMON_SOUL_BEAR);
            saludMaxima = 5 * this.puntosAsignados + SALUD_INICIAL;
            initialArmor = (1.0D * 0.410 * puntosAsignados) + 3;

            // Fijar el nivel de montura/guerra desde los puntos actuales ANTES de restaurar el inventario:
            // setMountBear() recrea el contenedor al tamano correcto y deja bien el salto (JUMP).
            Integer mountPoint = skill.getSkillsPoints().get(SkillEnum.MOUNT_BEAR);
            Integer warPoint = skill.getSkillsPoints().get(SkillEnum.WAR_BEAR);
            if (mountPoint != null) this.setMountBear(mountPoint);
            if (warPoint != null) this.setWarBear(warPoint);

        }
        //tame(owner);

        double velocidadMontura = this.getMountBearLevel() == 1 ? 0.4D * 0.70D : 0.4D;
        Objects.requireNonNull(this.getAttribute(Attributes.MOVEMENT_SPEED)).setBaseValue(velocidadMontura);
        Objects.requireNonNull(this.getAttribute(Attributes.MAX_HEALTH)).setBaseValue(saludMaxima);
        Objects.requireNonNull(this.getAttribute(Attributes.ARMOR)).setBaseValue(initialArmor + warBear);
        Objects.requireNonNull(this.getAttribute(Attributes.FOLLOW_RANGE)).setBaseValue(16.0D);
        Objects.requireNonNull(this.getAttribute(Attributes.ATTACK_DAMAGE)).setBaseValue((1.4 * puntosAsignados) + 4); // 5.4-32
        /**
         * Altura de salto del SoulBear (JUMP_STRENGTH). Se ajusta DINAMICAMENTE en aiStep():
         * solo se potencia cuando el oso esta montado (valor normal de caballo, 0.5 en 1 punto
         * y 0.7 en 2 puntos) y sin montar queda en 0.4, para que no sobre-salte ni se lastime.
         */
        // Con puntos en Riding Bear, hasChest() == true y el inventario se escala por nivel (1pto=2 cols,
        // 2ptos=5), recreandose al tamano correcto y conservando el contenido (slot 1 = armadura).
        // Sin esto el inventario quedaba con un tamano erroneo y la GUI de montura/cofre reventaba.
        if (this.getMountBearLevel() > 0) {
            this.createInventory();
        }
        this.applyPendingInventoryItems();
        // A: el NBT de la entidad es la autoridad (inventario/vida/efectos ya vienen en el chunk o en
        // Stored_Minions). Solo un oso NUEVO (sin datos de inventario propios) toma el respaldo del
        // capability, que se sincroniza al morir. Nunca se pisa el inventario de la entidad adoptada.
        if (!this.hasInventoryData || !this.hasAnyInventoryItems()) {
            PlayerMinionCapabilityInterface minion =
                    IGenericCapability.getUnwrappedPlayerCapability(owner, PlayerMinionCapability.INSTANCE);
            if (minion != null) {
                CompoundTag savedInventory = minion.getSoulBearInventory();
                if (savedInventory != null) {
                    this.applyInventoryTag(savedInventory);
                }
            }
            this.hasInventoryData = true;
        }
        // Auto-equipar montura (Riding Bear) y armadura (War Bear) tras fijar los niveles.
        this.applyRidingGear();
        setHealth((float) saludMaxima);
        this.suppressInventorySync = false;
        DevilRpg.LOGGER.debug("----------------------->SoulBear.updateLevel(). Owner {}. isTame {}.  ", owner.getUUID(), this.isTame());
    }

    @Override // create
    public void readAdditionalSaveData(@NotNull CompoundTag compound) {
        this.suppressInventorySync = true;
        super.readAdditionalSaveData(compound);
        // Solo SoulBearItems marca que la entidad trae inventario propio. MountBear/WarBear pueden
        // venir de una versión antigua cuyo inventario vivía solo en el capability; en ese caso hay
        // que permitir la migración desde el respaldo (si no, el oso nuevo nace vacío).
        this.hasInventoryData = compound.contains("SoulBearItems", 9);

        this.orderedToSit = compound.getBoolean("Sitting");

        // Restaurar el nivel de montura ANTES de tocar el inventario: asi setMountBear recrea el contenedor
        // al tamano correcto (createInventory) y caben todos los items guardados (antes quedaba en tamano 1
        // y se perdian o reventaba).
        if (compound.contains("MountBear")) {
            this.setMountBear(compound.getInt("MountBear"));
        }
        if (compound.contains("WarBear")) {
            this.setWarBear(compound.getInt("WarBear"));
        }

        // Restaurar TODOS los items (montura slot 0, armadura slot 1, almacenamiento 2+). Si el
        // contenedor aún es pequeño (MountBear se redimensiona en updateLevel), se guardan como
        // pendientes y updateLevel los aplica tras createInventory.
        if (compound.contains("SoulBearItems", 9)) {
            this.pendingInventoryItems = compound.getList("SoulBearItems", 10).copy();
            this.applyPendingInventoryItems();
        }

        //this.setTypeVariant(compound.getInt("Variant"));
        if (compound.contains("ArmorItem", 10)) {
            ItemStack itemstack = ItemStack.parse(this.level().registryAccess(), compound.getCompound("ArmorItem")).orElse(ItemStack.EMPTY);
            if (!itemstack.isEmpty()) {
                this.getBodyArmorAccess().setItem(0, itemstack);
            }
        }

        this.updateContainerEquipment();
        this.suppressInventorySync = false;
    }

    @Override // pause menu, dead
    public void addAdditionalSaveData(@NotNull CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        this.hasInventoryData = true;
        // No escribir "Owner"/"OwnerUUID" como texto vacio: machacaba el UUID del dueno y el oso recargado
        // (adoptado o tras un reinicio) se quedaba sin dueno.

        compound.putBoolean("Sitting", this.orderedToSit);
        this.writeInventoryData(compound);
    }

    /** Escribe solo los datos de inventario/montura/armadura del oso. */
    private void writeInventoryData(CompoundTag compound) {
        // Guardar el nivel de montura para poder redimensionar el inventario al restaurar.
        compound.putInt("MountBear", this.getMountBearLevel());
        compound.putInt("WarBear", this.warBear == null ? 0 : this.warBear);

        // Guardar TODOS los items (montura slot 0, armadura slot 1, almacenamiento 2+). Asi no se pierden
        // entre invocaciones del oso ni al morir (customOnDeath llama a addAdditionalSaveData).
        ListTag items = new ListTag();
        for (int i = 0; i < this.inventory.getContainerSize(); ++i) {
            ItemStack stack = this.inventory.getItem(i);
            if (!stack.isEmpty()) {
                CompoundTag slotTag = (CompoundTag) stack.save(this.level().registryAccess(), new CompoundTag());
                slotTag.putByte("Slot", (byte) i);
                items.add(slotTag);
            }
        }
        compound.put("SoulBearItems", items);

        // Guardar la armadura desde el contenedor de armadura del caballo (no del almacenamiento).
        ItemStack armorStack = this.getBodyArmorAccess().getItem(0);
        if (!armorStack.isEmpty()) {
            compound.put("ArmorItem", armorStack.save(this.level().registryAccess(), new CompoundTag()));
        }
    }

    /** Aplica solo el inventario de un tag (respaldo de un oso nuevo); no toca vida/efectos/dueño. */
    private void applyInventoryTag(CompoundTag compound) {
        if (compound == null || compound.isEmpty()) {
            return;
        }
        if (compound.contains("SoulBearItems", 9)) {
            this.pendingInventoryItems = compound.getList("SoulBearItems", 10).copy();
            this.applyPendingInventoryItems();
            this.hasInventoryData = true;
        }
        if (compound.contains("ArmorItem", 10)) {
            ItemStack itemstack = ItemStack.parse(this.level().registryAccess(), compound.getCompound("ArmorItem"))
                    .orElse(ItemStack.EMPTY);
            if (!itemstack.isEmpty()) {
                this.getBodyArmorAccess().setItem(0, itemstack);
            }
        }
    }

    private void applyPendingInventoryItems() {
        if (this.pendingInventoryItems == null) {
            return;
        }
        boolean complete = true;
        for (int i = 0; i < this.pendingInventoryItems.size(); ++i) {
            CompoundTag slotTag = this.pendingInventoryItems.getCompound(i);
            int slot = slotTag.getByte("Slot") & 255;
            if (slot < 0 || slot >= this.inventory.getContainerSize()) {
                complete = false;
                continue;
            }
            this.inventory.setItem(slot,
                    ItemStack.parse(this.level().registryAccess(), slotTag).orElse(ItemStack.EMPTY));
        }
        if (complete) {
            this.pendingInventoryItems = null;
        }
    }

    private boolean hasAnyInventoryItems() {
        for (int i = 0; i < this.inventory.getContainerSize(); i++) {
            if (!this.inventory.getItem(i).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private boolean tagHasInventoryItems(CompoundTag tag) {
        if (tag == null || !tag.contains("SoulBearItems", 9)) {
            return false;
        }
        return !tag.getList("SoulBearItems", 10).isEmpty();
    }

    /**
     * Respaldo del inventario en el capability del jugador. El NBT de la entidad/chunk/Stored_Minions
     * es la autoridad; el capability solo permite recuperar montura/armadura/almacenamiento en un oso
     * nuevo tras morir. Se llama al cambiar el inventario y al morir.
     * preserveLegacyIfEmpty: al morir, si la entidad no tiene ítems pero el capability sí (oso
     * migrado de la versión anterior), NO se pisa el respaldo con un vacío.
     */
    private void saveInventoryToCapability(Player owner, boolean preserveLegacyIfEmpty) {
        if (owner == null || owner.level().isClientSide) {
            return;
        }
        PlayerMinionCapabilityInterface minion =
                IGenericCapability.getUnwrappedPlayerCapability(owner, PlayerMinionCapability.INSTANCE);
        if (minion == null) {
            return;
        }
        CompoundTag existing = minion.getSoulBearInventory();
        if (preserveLegacyIfEmpty && !this.hasAnyInventoryItems() && this.tagHasInventoryItems(existing)) {
            return;
        }
        CompoundTag inventoryTag = new CompoundTag();
        this.writeInventoryData(inventoryTag);
        minion.setSoulBearInventory(inventoryTag, owner);
    }

    @Override
    public void aiStep() {
        super.aiStep();

        if (!this.level().isClientSide) {
            this.updatePersistentAnger((ServerLevel) this.level(), true);

            // Ajuste dinamico del salto: SOLO se potencia cuando el oso esta siendo montado, y con un
            // valor NORMAL de caballo (no exagerado) para que no sobre-salte ni se lastime al caer.
            //   2 puntos (montado) = 0.7 (salto normal de caballo)
            //   1 punto  (montado) = 0.5
            //   sin montar           = 0.4 (sin impulso)
            boolean mounted = this.isVehicle();
        // I384 · TRAZA DE LA CARGA DEL SALTO MIENTRAS VA MONTADO. Medido en el arnes (tanda 501): sin jinete la carga
        // (playerJumpPendingScale) es 0.0 y el oso solo se ENCABRITA, no levanta. En su partida esta traza dice cual de las dos
        // cosas pasa: si al pulsar salto la CARGA SUBE, el fallo esta en el empuje; si se queda en 0, el salto no se inicia y
        // hay que darle la entrada de 1.19 (saltar al pulsar, sin carga, que es lo que el jugador pidio).
        if (mounted && this.tickCount % 20 == 0) {
            DevilRpg.LOGGER.info("[Oso] #{} montado={} carga={} isJumping={} dy={} enSuelo={}", this.getId(), mounted,
                    this.playerJumpPendingScale, this.isJumping(), this.getDeltaMovement().y, this.onGround());
        }
            double jump = mounted
                    ? (this.getMountBearLevel() >= 2 ? 0.7 : 0.5)
                    : 0.4;
            Objects.requireNonNull(this.getAttribute(Attributes.JUMP_STRENGTH)).setBaseValue(jump);
            // Mientras el inventario/cofre del oso esta abierto, el oso no se mueve.
            if (this.inventoryOpen) {
                this.getNavigation().stop();
            }
        }

        addToAiStep(this);
    }

    @Override
    public boolean wantsToAttack(@NotNull LivingEntity target, @NotNull LivingEntity owner) {
        return ITamableEntity.super.wantsToAttack(target, owner);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        double attackDamage = this.getAttributeValue(Attributes.ATTACK_DAMAGE);

        //Needed to generate xp orbs after killing target since this entity doesn't inherit from TamableAnimal
        if (target instanceof LivingEntity livingEntity) {
            livingEntity.setLastHurtByPlayer((Player) getOwner());
        }

        boolean flag = target.hurt(this.damageSources().mobAttack(this), (float) (attackDamage));
        if (flag) {
            int probability = random.nextInt(100);
            if (warBear > 0 && probability <= (warBear * PROBABILITY_MULTIPLIER)) {
                IRenderUtilities.warbearExplosion(this.level(), random, this);
                double radius = 3;
                List<LivingEntity> acquireAllLookTargetsByClass = TargetUtils
                        .acquireAllTargetsInRadiusByClass(this, LivingEntity.class, radius).stream()
                        .filter(entity -> !isAllyForWarBearAoe(entity)).collect(Collectors.toList());

                acquireAllLookTargetsByClass.forEach(
                        mob -> mob.hurt(this.damageSources().mobAttack(this), (float) (attackDamage * SPLASH_DAMAGE_FACTOR)));
                // El detalle del golpe, a DEBUG y solo en el servidor (esto corre también en el cliente: sin la
                // guarda, cada zarpazo del oso dejaba la línea dos veces).
                if (!this.level().isClientSide) {
                    DevilRpg.LOGGER.debug("---------->doHurtTarget warBear: {} probability: {} Range of success: {}, enemies: {}, main damage: {} splash damage: {}, armor: {} owner: {} owneruuid: {}", warBear,
                            probability, warBear * PROBABILITY_MULTIPLIER, acquireAllLookTargetsByClass.size(), attackDamage, attackDamage * SPLASH_DAMAGE_FACTOR, Objects.requireNonNull(this.getAttribute(Attributes.ARMOR)).getValue(), getOwner(), getOwnerUUID());
                }
            }
            // doEnchantDamageEffects was removed in 1.21
        }
        return flag;
    }

    @Override
    public boolean hurt(@NotNull DamageSource damageSource, float amount) {
        // El oso NO debe recibir daño de su propio dueño ni de los minions del mismo dueño (igual que un
        // lobo invocado, que se une al team del jugador y por eso no se le puede pegar). Como SoulBear
        // extiende AbstractChestedHorse (no TamableAnimal), no se une solo al team del dueño, así que lo
        // protegemos aquí: si el atacante es aliado del dueño, se ignora el daño.
        Entity attacker = damageSource.getEntity();
        if (shouldIgnoreOwnerDamage(attacker)) {
            return false;
        }
        boolean hurt = super.hurt(damageSource, amount);
        if (hurt) {

        }
        return hurt;
    }

    /** ¿El atacante es el dueño, o un tamable del mismo dueño (no debe dañarlo)? */
    private boolean shouldIgnoreOwnerDamage(Entity attacker) {
        if (attacker == null) return false;
        LivingEntity owner = this.getOwner();
        if (owner == null) return false;
        if (attacker == owner) return true; // el propio dueño
        if (attacker instanceof ITamableEntity tamable && Objects.equals(tamable.getOwner(), owner)) {
            return true; // otro minion del mismo dueño
        }
        return false;
    }

    @Override
    public boolean isImmobile() {
        if (!isAttacking)
            return super.isImmobile();
        return this.isDeadOrDying();
    }

    @Override
    public void startPersistentAngerTimer() {
        this.setRemainingPersistentAngerTime(PERSISTENT_ANGER_TIME.sample(this.random));
    }

    @Override
    public int getRemainingPersistentAngerTime() {
        return this.remainingPersistentAngerTime;
    }

    @Override
    public void setRemainingPersistentAngerTime(int p_230260_1_) {
        this.remainingPersistentAngerTime = p_230260_1_;
    }

    public UUID getPersistentAngerTarget() {
        return this.persistentAngerTarget;
    }

    @Override
    public void setPersistentAngerTarget(@Nullable UUID p_230259_1_) {
        this.persistentAngerTarget = p_230259_1_;
    }

    /**
     * Sets the active target the Task system uses for tracking
     */
    @Override
    public void setTarget(@Nullable LivingEntity entitylivingbaseIn) {
        super.setTarget(entitylivingbaseIn);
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
        // del oso se quedaba en la lista para siempre.
        Player owner = resolveOwnerForRemoval();
        if (owner != null) {
            // A: el NBT de la entidad es la autoridad; al morir guardamos una copia de respaldo del
            // inventario para un oso nuevo re-invocado. No se usa para pisar osos adoptados.
            saveInventoryToCapability(owner, true);
            PlayerMinionCapabilityInterface minionCap = owner.getData(PlayerMinionCapability.INSTANCE);
            if (minionCap != null) {
                minionCap.removeSoulBear(owner, this);
            }
        } else {
            if (!this.level().isClientSide) {
                DevilRpg.LOGGER.info("[Minion] el oso {} murio sin dueno localizable; la copia guardada se limpiara al entrar", getUUID());
            }
        }
        if (!this.level().isClientSide) {
            DevilRpg.LOGGER.info("[Minion] el oso {} murio (vida {}/{}, causa {}, dueno {})",
                    getUUID(), getHealth(), getMaxHealth(), cause.getMsgId(), getOwnerUUID());
        }
        // super.onDeath(cause);
        customOnDeath();
    }

    private void customOnDeath() {
        level().broadcastEntityEvent(this, (byte) 3);
        this.dead = true;
        this.remove(RemovalReason.DISCARDED);
        IRenderUtilities.customDeadParticles(this.level(), this.random, this);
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


    @Override
    protected SoundEvent getAmbientSound() {
        return this.isBaby() ? SoundEvents.POLAR_BEAR_AMBIENT_BABY : SoundEvents.POLAR_BEAR_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(@NotNull DamageSource damageSourceIn) {
        return SoundEvents.POLAR_BEAR_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.POLAR_BEAR_DEATH;
    }

    @Override
    protected void playStepSound(@NotNull BlockPos pos, @NotNull BlockState blockIn) {
        this.playSound(SoundEvents.POLAR_BEAR_STEP, 0.15F, 1.0F);
    }

    /**
     * I386 · SIN SONIDO DE CABALLO AL CAER. Leido en la fuente de vanilla (AbstractHorse.causeFallDamage, L307-325): la
     * caida hace el daño normal Y toca HORSE_LAND. Ese es el sonido que se oia "como galope" andando por la aldea, porque
     * cada escalon de mas de un bloque lo dispara (los pasos ya son del oso: playStepSound esta sobrescrito). Se reimplementa
     * la caida IGUAL que vanilla (mismo daño, tambien a los pasajeros, y el sonido del bloque al caer) pero sin HORSE_LAND.
     */
    @Override
    public boolean causeFallDamage(float distance, float multiplier, @NotNull DamageSource source) {
        int dano = this.calculateFallDamage(distance, multiplier);
        if (dano <= 0) {
            return false;
        }
        this.hurt(source, (float) dano);
        if (this.isVehicle()) {
            for (net.minecraft.world.entity.Entity pasajero : this.getIndirectPassengers()) {
                pasajero.hurt(source, (float) dano);
            }
        }
        this.playBlockFallSound();
        return true;
    }

    /**
     * I382 · LOS SONIDOS DE MONTAR, DEL OSO (no del caballo). En 1.19 este fichero no necesitaba nada de esto porque el
     * caballo de 1.19 no los pedia; el de 1.21 sí (getAngrySound, getEatingSound, playGallopSound, getAmbientStandSound).
     * Se sobrescriben con los del OSO BLANCO, que es lo que sonaba antes de la migracion: el jugador lo pidio así.
     */
    @Override
    protected SoundEvent getEatingSound() {
        return SoundEvents.POLAR_BEAR_AMBIENT;
    }

    @Override
    protected SoundEvent getAngrySound() {
        return SoundEvents.POLAR_BEAR_WARNING;
    }

    @Override
    protected void playGallopSound(net.minecraft.world.level.block.SoundType soundType) {
        this.playSound(SoundEvents.POLAR_BEAR_STEP, 0.15F, 1.0F);
    }

    @Override
    public SoundEvent getAmbientStandSound() {
        return SoundEvents.POLAR_BEAR_WARNING;
    }

    /**
     * I382 · TRAZA DEL SALTO MONTADO, para poder MEDIR por qué "solo se levanta en dos patas" en vez de saltar: se deja en
     * el registro cada vez que el juego marca el encabritado del caballo, con la carga del salto, si va montado, su
     * velocidad vertical y si esta en el suelo. Con eso se ve si el salto se inicia y no levanta, o si ni se inicia.
     */
    @Override
    public void setIsJumping(boolean jumping) {
        super.setIsJumping(jumping);
        if (jumping && !this.level().isClientSide) {
            DevilRpg.LOGGER.info("[Oso] #{} SALTO/encabritado: isJumping={} carga={} montado={} dy={} enSuelo={}",
                    this.getId(), this.isJumping(), this.playerJumpPendingScale, this.isVehicle(),
                    this.getDeltaMovement().y, this.onGround());
        }
    }

    protected void playWarningSound() {
        if (this.warningSoundTicks <= 0) {
            this.playSound(SoundEvents.POLAR_BEAR_WARNING, 1.0F, this.getVoicePitch());
            this.warningSoundTicks = 40;
        }

    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_MOUNT_BEAR, 0);
    }

    @Override
    public void containerChanged(@NotNull Container container) {
        ItemStack itemstack = this.getBodyArmorAccess().getItem(0);
        super.containerChanged(container);
        ItemStack itemstack1 = this.getBodyArmorAccess().getItem(0);
        if (this.tickCount > 20 && !itemstack1.isEmpty() && itemstack != itemstack1) {
            this.playSound(SoundEvents.HORSE_ARMOR, 0.5F, 1.0F);
        }
        if (this.suppressInventorySync) {
            return;
        }
        this.hasInventoryData = true;
        Player owner = getOwner() instanceof Player p ? p : resolveOwnerForRemoval();
        if (owner != null && !this.level().isClientSide) {
            // Mantener el respaldo de inventario al día para el caso de muerte/re-invocación; esto
            // NO convierte al capability en autoridad ni pisa la entidad.
            saveInventoryToCapability(owner, false);
        }

    }

    public boolean canWearArmor() {
        return true;
    }

    // Abre el inventario del oso con el menu custom (montura/armadura de SOLO LECTURA). Se pasa por el
    // paquete el numero de slots de almacenamiento USABLES para que el CLIENTE limite los slots activos
    // igual que el servidor (mitad en 1 punto, completo en 2) y sin desincronizar.
    @Override
    public void openCustomInventoryScreen(@NotNull Player player) {
        if (!this.level().isClientSide && (!this.isVehicle() || this.hasPassenger(player)) && this.isTame()) {
            player.openMenu(
                    new SimpleMenuProvider((id, inventory, playerMenu) ->
                            new MountablePetContainerMenu(id, inventory, this.inventory, this), this.getDisplayName()),
                    buffer -> {
                        int cap = this.getMountStorageCapacity();
                        buffer.writeInt(cap > 0 ? cap : 15);
                        buffer.writeInt(this.getId());
                    });
        }
    }



    /**
     * Called to update the entity's position/logic.
     */
    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            if (this.clientSideStandAnimation != this.clientSideStandAnimationO) {
                this.refreshDimensions();
            }

            this.clientSideStandAnimationO = this.clientSideStandAnimation;
            if (this.isStanding()) {
                this.clientSideStandAnimation = Mth.clamp(this.clientSideStandAnimation + 1.0F, 0.0F, 6.0F);
            } else {
                this.clientSideStandAnimation = Mth.clamp(this.clientSideStandAnimation - 1.0F, 0.0F, 6.0F);
            }
        }

        if (this.warningSoundTicks > 0) {
            --this.warningSoundTicks;
        }

        if (!this.level().isClientSide) {
            this.updatePersistentAnger((ServerLevel) this.level(), true);
        }

    }

    @Override
    public @NotNull InteractionResult mobInteract(@NotNull Player player, @NotNull InteractionHand interactionHand) {
        // El detalle de la interacción, a DEBUG (antes salía en INFO cada vez que le dabas al oso).
        DevilRpg.LOGGER.debug("----------------------->mobInteract mountBear:{}. this.isVehicle(): {}", getMountBearLevel(), this.isVehicle());
        if (getMountBearLevel() <= 0) {
            return InteractionResult.PASS;
        }

        boolean flag = !this.isBaby() && this.isTame() && player.isSecondaryUseActive();
        if (!this.isVehicle() && !flag) {
            ItemStack itemstack = player.getItemInHand(interactionHand);
            if (!itemstack.isEmpty()) {
                if (this.isFood(itemstack)) {
                    return this.fedFood(player, itemstack);
                }

                if (!this.isTame()) {
                    this.makeMad();
                    return InteractionResult.sidedSuccess(this.level().isClientSide);
                }
            }

        }
        return super.mobInteract(player, interactionHand);
    }




    // Method from PolarBear
    @Override
    public boolean isStanding() {
        return super.isStanding();
        //return this.getFlag(32);
        //return this.entityData.get(DATA_STANDING_ID);
    }


    // Method from PolarBear
    @Override
    public void setStanding(boolean isStanding) {
        super.setStanding(isStanding);
        //this.setFlag(32, isStanding);
        //this.entityData.set(DATA_STANDING_ID, isStanding);
    }

    @OnlyIn(Dist.CLIENT)
    public float getStandingAnimationScale(float scale) {
        return Mth.lerp(scale, this.clientSideStandAnimationO, this.clientSideStandAnimation) / 6.0F;
    }

    @Override
    protected float getWaterSlowDown() {
        return 0.98F;
    }

    @Override
    public SpawnGroupData finalizeSpawn(@NotNull ServerLevelAccessor p_29533_, @NotNull DifficultyInstance p_29534_, @NotNull MobSpawnType p_29535_, @Nullable SpawnGroupData p_29536_) {
        if (p_29536_ == null) {
            p_29536_ = new AgeableMob.AgeableMobGroupData(1.0F);
        }

        return super.finalizeSpawn(p_29533_, p_29534_, p_29535_, p_29536_);
    }

    public boolean isAttacking() {
        return isAttacking;
    }

    public void setAttacking(boolean attacking) {
        //DevilRpg.LOGGER.info("------- bear setAttacking: {}", attacking);
        isAttacking = attacking;
    }

    /**
     * Get the experience points the entity currently has.
     */
    public int getExperienceReward() {
        /*
         * if (player.equals(getOwner())) return 0; return 1 +
         * this.world.rand.nextInt(3);
         */
        return 0;
    }

    // La armadura se guarda en getBodyArmorAccess() (lo hace setArmorEquipment). Devuelve ese item para
    // que la capa de armadura (SoulBearArmorLayer) y canUseSlot lo vean. getItemBySlot(CHEST) no lee
    // ese contenedor en un caballo, asi que devolvia vacio y la armadura no se renderizaba.
    public ItemStack getArmor() {
        return this.getBodyArmorAccess().getItem(0);
    }

    private void setArmor(ItemStack p_213805_1_) {
        this.setItemSlot(EquipmentSlot.CHEST, p_213805_1_);
        this.setDropChance(EquipmentSlot.CHEST, 0.0F);
    }

    protected void updateContainerEquipment() {
        // La montura (slot 0) y la armadura (contenedor de armadura) se gestionan en applyRidingGear().
        // Aqui solo garantizamos que la armadura no se suelte al morir.
        if (!this.level().isClientSide) {
            this.setDropChance(EquipmentSlot.CHEST, 0.0F);
        }
    }

    private void setArmorEquipment(ItemStack p_213804_1_) {
        this.getBodyArmorAccess().setItem(0, p_213804_1_);
        if (!this.level().isClientSide) {
            Objects.requireNonNull(this.getAttribute(Attributes.ARMOR)).removeModifier(ARMOR_MODIFIER_ID);
            if (!p_213804_1_.isEmpty()) {
                int i = 0; // Horse armor protection is handled through the equippable component in 1.21
                if (i != 0) {
                    Objects.requireNonNull(this.getAttribute(Attributes.ARMOR)).addTransientModifier(new AttributeModifier(ARMOR_MODIFIER_ID, i, AttributeModifier.Operation.ADD_VALUE));
                }
            }
        }

    }

    @Override
    public LivingEntity getOwner() {
        try {
            return super.getOwner();
        } catch (IllegalArgumentException illegalargumentexception) {
            return null;
        }
    }

    @Override
    public boolean isOrderedToSit() {
        return this.orderedToSit;
    }

    @Override
    public void setOrderedToSit(boolean sit) {
        this.orderedToSit = sit;
    }

    @Override
    public boolean canAttack(@NotNull LivingEntity livingEntity) {
        return !this.isOwnedBy(livingEntity) && super.canAttack(livingEntity);
    }

    @Override
    public boolean isPowered() {
        return true;
    }

    public void setWarBear(Integer warBear) {
        this.warBear = warBear;
        this.applyRidingGear();
    }

    public void setMountBear(Integer mountBear) {
        this.mountBear = mountBear;
        this.entityData.set(DATA_MOUNT_BEAR, mountBear == null ? 0 : mountBear);
        // IMPORTANTE: updateLevel() corre ANTES que setMountBear(), asi que ahi el inventario veia
        // mountBear=0 y NO se reconstruia (quedaba de tamano 1 segun getInventorySize(0)=1). Es aqui,
        // ya con el valor correcto, donde se recrea el inventario al tamano que pide getInventoryColumns().
        // createInventory() conserva el contenido viejo (armadura en slot 0/1) al redimensionar.
        if (this.getMountBearLevel() > 0) {
            this.createInventory();
        }
        this.applyRidingGear();
    }

    public boolean isInventoryOpen() {
        return inventoryOpen;
    }

    public void setInventoryOpen(boolean inventoryOpen) {
        this.inventoryOpen = inventoryOpen;
    }

    // Equipa/limpia automaticamente la montura (slot 0, segun Riding Bear) y la armadura de caballo
    // (slot 1, segun War Bear). Son de SOLO LECTURA en la GUI: no se pueden quitar con el mouse.
    private void applyRidingGear() {
        if (this.level().isClientSide) return;
        int mount = this.getMountBearLevel();
        int war = this.warBear == null ? 0 : this.warBear;

        if (this.inventory.getContainerSize() > 0) {
            ItemStack saddle = mount > 0 ? new ItemStack(Items.SADDLE) : ItemStack.EMPTY;
            if (!this.inventory.getItem(0).is(mount > 0 ? Items.SADDLE : Items.AIR)) {
                this.inventory.setItem(0, saddle);
            }
        }

        // Armadura directamente en el contenedor de armadura del caballo (slot de armadura), NO en el
        // almacenamiento, para que en la GUI vanilla aparezca solo en el slot de armadura.
        this.setArmorEquipment(war > 0 ? new ItemStack(this.getHorseArmorItem(war)) : ItemStack.EMPTY);
        this.setDropChance(EquipmentSlot.CHEST, 0.0F);
    }

    // Armadura de caballo segun el nivel de War Bear (mas nivel = mejor material).
    private Item getHorseArmorItem(int war) {
        if (war >= 4) return Items.DIAMOND_HORSE_ARMOR;
        if (war == 3) return Items.GOLDEN_HORSE_ARMOR;
        if (war == 2) return Items.IRON_HORSE_ARMOR;
        return Items.LEATHER_HORSE_ARMOR;
    }

    @Override
    public LivingEntity getControllingPassenger() {
        // Oso magico: al montarlo (mountBear>0) es controlable sin necesidad de silla.
        if (this.getMountBearLevel() > 0) {
            Entity entity = this.getFirstPassenger();
            if (entity instanceof Player)
                return (Player) entity;
        }
        return super.getControllingPassenger();
    }

    @Override
    public boolean isSaddled() {
        // Tratar el oso magico como "ensillado" cuando es montable, para que AbstractHorse
        // (travel) lea la entrada del jugador y se pueda controlar sin una silla de caballo.
        return this.getMountBearLevel() > 0 || super.isSaddled();
    }

    // El oso muestra su inventario de almacenamiento (como un burro) SOLO cuando tiene puntos en
    // Riding Bear; sin puntos no debe verse con cofres ni poder montarse.
    @Override
    public boolean hasChest() {
        return this.getMountBearLevel() > 0;
    }

    // Ancho del inventario de almacenamiento: SIEMPRE 5 columnas (= 16 huecos) cuando montable, para que
    // la pantalla (horse.png) se vea bien sin caja negra. La diferencia entre niveles (mitad/completo) se
    // controla con cuantos slots ESTAN ACTIVOS: vease getMountStorageCapacity().
    @Override
    public int getInventoryColumns() {
        return this.getMountBearLevel() > 0 ? 5 : 0;
    }

    // Numero de slots de almacenamiento USABLES segun el nivel de Riding Bear:
    //   1 punto = 7 (mitad) · 2 puntos = 15 (completo).
    public int getMountStorageCapacity() {
        int level = this.getMountBearLevel();
        if (level <= 0) return 0;
        return level >= 2 ? 15 : 7;
    }

    /** Contenedor real del oso para que el wisp trabajador entregue productos en sus alforjas. */
    public net.minecraft.world.SimpleContainer getWorkerStorage() {
        return this.inventory;
    }

    private int getMountBearLevel() {
        Level lvl = this.level();
        if (lvl != null && lvl.isClientSide) {
            // Cliente: leer SIEMPRE el valor sincronizado (el campo llega a 0/null en el cliente;
            // si se usa el campo se pierde la sincronizacion y hasChest/jump verian 0).
            try {
                Integer synced = this.entityData.get(DATA_MOUNT_BEAR);
                if (synced != null) {
                    return synced;
                }
            } catch (Exception ignored) {
            }
            return this.mountBear == null ? 0 : this.mountBear;
        }
        // Servidor (incluye la construccion): usar el campo, null-safe.
        return this.mountBear == null ? 0 : this.mountBear;
    }


    //////////////////////////////////////////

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

    @Override
    public boolean isTame() {
        return super.isTamed();
        //return this.getFlag(2);
    }

    
    @Override
    public void tame(Player player) {
        this.setTamed(true);
        this.setOwnerUUID(player.getUUID());
        if (player instanceof ServerPlayer) {
            CriteriaTriggers.TAME_ANIMAL.trigger((ServerPlayer) player, this);
        }
        this.level().broadcastEntityEvent(this, (byte) 7);
    }

    @Override
    public @NotNull InteractionResult fedFood(@NotNull Player player, @NotNull ItemStack itemStack) {
        boolean flag = this.handleEating(player, itemStack);
        if (!player.getAbilities().instabuild) {
            itemStack.shrink(1);
        }

        if (this.level().isClientSide) {
            return InteractionResult.CONSUME;
        } else {
            return flag ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
    }

    @Override
    protected boolean handleEating(@NotNull Player p_30593_, @NotNull ItemStack p_30594_) {
        return false;
    }

    public boolean canBeLeashed(@NotNull Player player) {
        return false;
    }

    @Override
    public boolean isAlliedTo(@NotNull Entity entity) {
        if (this.isTame()) {
            LivingEntity livingentity = this.getOwner();
            if (entity == livingentity) {
                return true;
            }

            if (livingentity != null) {
                return livingentity.isAlliedTo(entity);
            }
        }

        boolean isOnSameTeam = super.isAlliedTo(entity);
        return isOnSameTeam || isEntitySameOwnerAsThis(entity, this);
    }

    /**
     * True si la entidad NO debe recibir dano del AOE del War Bear: el propio dueno, un tamable del
     * mismo dueno, o cualquiera con quien este oso es aliado.
     */
    private boolean isAllyForWarBearAoe(Entity entity) {
        LivingEntity owner = this.getOwner();
        if (owner != null && (entity == owner || Objects.equals(entity, owner))) {
            return true;
        }
        if (entity instanceof ITamableEntity tamable && Objects.equals(tamable.getOwner(), owner)) {
            return true;
        }
        return this.isAlliedTo(entity);
    }

    class MeleeAttackGoal extends net.minecraft.world.entity.ai.goal.MeleeAttackGoal {
        MeleeAttackGoal() {
            super(SoulBear.this, 1.25D, true);
        }

        @Override
        protected void checkAndPerformAttack(@NotNull LivingEntity enemy) {
            double d0 = this.getAttackReachSqr(enemy);
            // Mientras el oso ya se esta parando/atacando, el golpe alcanza mas lejos para acertar
            // a enemigos en movimiento durante el wind-up (antes se escapaban del rango).
            double strikeReach = (SoulBear.this.isAttacking() || SoulBear.this.isStanding()) ? d0 * 1.6D : d0;
            if (this.mob.distanceToSqr(enemy) <= strikeReach && this.isTimeToAttack()) {
                SoulBear.this.setAttacking(true);
                this.resetAttackCooldown();
                this.mob.doHurtTarget(enemy);
                SoulBear.this.setStanding(false);
            } else if (this.mob.distanceToSqr(enemy) <= d0 * 2.0D) {
                if (this.isTimeToAttack()) {
                    SoulBear.this.setAttacking(false);
                    SoulBear.this.setStanding(false);
                    this.resetAttackCooldown();
                }

                if (this.getTicksUntilNextAttack() <= 10) {
                    SoulBear.this.setAttacking(true);
                    SoulBear.this.setStanding(true);
                    SoulBear.this.playWarningSound();
                }
            } else {
                this.resetAttackCooldown();
                SoulBear.this.setStanding(false);
                SoulBear.this.setAttacking(false);
            }

        }

        /**
         * Reset the task's internal state. Called when this task is interrupted by
         * another one
         */
        @Override
        public void stop() {
            SoulBear.this.setAttacking(false);
            SoulBear.this.setStanding(false);
            super.stop();
        }

            protected double getAttackReachSqr(LivingEntity attackTarget) {
            return 9.0F + attackTarget.getBbWidth();
        }
    }

}
