package com.chipoodle.devilrpg.entity;

import com.chipoodle.devilrpg.entity.goal.SoulWispFollowOwnerGoal;
import com.chipoodle.devilrpg.entity.goal.SoulWispWorkerGoal;
import com.chipoodle.devilrpg.capability.IGenericCapability;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapability;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapabilityInterface;
import com.chipoodle.devilrpg.init.ModEntities;
import com.chipoodle.devilrpg.util.SkillEnum;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.core.registries.BuiltInRegistries;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Wisp trabajador: el oficio depende de lo que lleva en la mano principal (hacha, pico, azada;
 * espada o TNT con el pasivo Stiletto). Sin herramienta no trabaja. Su inventario interno guarda semillas/saplings y
 * productos; la entrega al dueño, al oso y al suelo la gestiona {@link SoulWispWorkerGoal}.
 */
public class SoulWispWorker extends SoulWisp {
    private static final int WORKER_INVENTORY_SIZE = 9;
    private static final String WORKER_INVENTORY_TAG = "WispWorkerInventory";
    private static final String SAPLING_QUOTA_TAG = "WispSaplingQuota";
    private static final String SAPLING_QUOTA_SINCE_TAG = "WispSaplingQuotaSince";

    private final NonNullList<ItemStack> workerInventory =
            NonNullList.withSize(WORKER_INVENTORY_SIZE, ItemStack.EMPTY);
    /** Saplings que debe plantar por cada árbol talado (2 normal, 4 roble oscuro). */
    private final Map<Item, Integer> saplingQuota = new HashMap<>();
    private final Map<Item, Long> saplingQuotaSince = new HashMap<>();

    public SoulWispWorker(EntityType<? extends SoulWispWorker> type, Level worldIn) {
        super(type, worldIn);
    }

    public WispWorkerProfession getProfession() {
        return WispWorkerProfession.fromTool(this.getItemInHand(InteractionHand.MAIN_HAND));
    }

    /** Stiletto desbloquea espada/TNT; sin el pasivo ni siquiera se aceptan en la mano. */
    public static boolean hasStilettoPassive(Player owner) {
        if (owner == null) {
            return false;
        }
        PlayerSkillCapabilityInterface skill =
                IGenericCapability.getUnwrappedPlayerCapability(owner, PlayerSkillCapability.INSTANCE);
        return skill != null && skill.getSkillsPoints() != null
                && skill.getSkillsPoints().getOrDefault(SkillEnum.WISP_STILETTO, 0) > 0;
    }

    public boolean hasAxe() {
        return getProfession() == WispWorkerProfession.LUMBERJACK;
    }

    public NonNullList<ItemStack> getWorkerInventory() {
        return workerInventory;
    }

    /**
     * El inventario interno es la autoridad; la mano secundaria es solo una vista de lo que lleva
     * (la primera pila no vacía) para que el jugador vea en la otra mano lo recogido.
     */
    public void syncOffhandDisplay() {
        ItemStack display = ItemStack.EMPTY;
        for (ItemStack stack : workerInventory) {
            if (!stack.isEmpty()) {
                display = stack.copy();
                break;
            }
        }
        if (!ItemStack.matches(this.getItemInHand(InteractionHand.OFF_HAND), display)) {
            this.setItemInHand(InteractionHand.OFF_HAND, display);
        }
    }

    /** Guarda un stack en el inventario del wisp. Devuelve true si cupo entero. */
    public boolean storeWorkerItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return true;
        }
        // Primero completar stacks existentes del mismo item.
        for (int i = 0; i < workerInventory.size() && !stack.isEmpty(); i++) {
            ItemStack slot = workerInventory.get(i);
            if (!slot.isEmpty() && ItemStack.isSameItemSameComponents(slot, stack)) {
                int room = slot.getMaxStackSize() - slot.getCount();
                if (room > 0) {
                    int move = Math.min(room, stack.getCount());
                    slot.grow(move);
                    stack.shrink(move);
                }
            }
        }
        for (int i = 0; i < workerInventory.size() && !stack.isEmpty(); i++) {
            if (workerInventory.get(i).isEmpty()) {
                workerInventory.set(i, stack.copy());
                stack.setCount(0);
            }
        }
        syncOffhandDisplay();
        return stack.isEmpty();
    }

    public int countWorkerItem(Item item) {
        int count = 0;
        for (ItemStack stack : workerInventory) {
            if (stack.is(item)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    /** Extrae hasta {@code count} unidades del item indicado del inventario interno. */
    public ItemStack takeWorkerItem(Item item, int count) {
        ItemStack result = ItemStack.EMPTY;
        for (int i = 0; i < workerInventory.size() && count > 0; i++) {
            ItemStack slot = workerInventory.get(i);
            if (slot.is(item) && !slot.isEmpty()) {
                int take = Math.min(count, slot.getCount());
                ItemStack part = slot.copyWithCount(take);
                if (result.isEmpty()) {
                    result = part;
                } else {
                    result.grow(take);
                }
                slot.shrink(take);
                if (slot.isEmpty()) {
                    workerInventory.set(i, ItemStack.EMPTY);
                }
                count -= take;
            }
        }
        syncOffhandDisplay();
        return result;
    }

    /** Busca el primer stack no vacío de inventario que cumpla el predicado (para entregar/plantar). */
    @Nullable
    public ItemStack findWorkerItem(java.util.function.Predicate<ItemStack> predicate) {
        for (ItemStack stack : workerInventory) {
            if (!stack.isEmpty() && predicate.test(stack)) {
                return stack;
            }
        }
        return null;
    }

    public void addSaplingQuota(Item sapling, int amount, long gameTime) {
        saplingQuota.merge(sapling, amount, Integer::sum);
        saplingQuotaSince.putIfAbsent(sapling, gameTime);
    }

    public int getSaplingQuota(Item sapling) {
        return saplingQuota.getOrDefault(sapling, 0);
    }

    public long getSaplingQuotaSince(Item sapling) {
        return saplingQuotaSince.getOrDefault(sapling, 0L);
    }

    public void consumeSaplingQuota(Item sapling, int amount) {
        int remaining = getSaplingQuota(sapling) - amount;
        if (remaining > 0) {
            saplingQuota.put(sapling, remaining);
        } else {
            saplingQuota.remove(sapling);
            saplingQuotaSince.remove(sapling);
        }
    }

    /** Libera reservas parciales (roble oscuro) que llevan demasiados días esperando. */
    public void releaseExpiredSaplingQuota(long now, long timeoutTicks) {
        saplingQuota.keySet().removeIf(item -> {
            long since = saplingQuotaSince.getOrDefault(item, now);
            if (now - since >= timeoutTicks) {
                saplingQuotaSince.remove(item);
                return true;
            }
            return false;
        });
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new PanicGoal(this, 1.25D));
        // La tarea manda: el WorkerGoal (prioridad 1) solo cede cuando no tiene nada que hacer y
        // su propio followOwnerWhileIdle sigue al dueño. FollowOwnerGoal queda como respaldo.
        this.goalSelector.addGoal(1, new SoulWispWorkerGoal(this));
        this.goalSelector.addGoal(2, new SoulWispFollowOwnerGoal(this, 1.0D, 16.0F, 12.0F, true));
        this.goalSelector.addGoal(4, new FloatGoal(this));
        this.targetSelector.addGoal(3, new HurtByTargetGoal(this));
    }

    public void updateLevel(Player owner) {
        super.updateLevel(owner, null, null, SkillEnum.SUMMON_WISP_WORKER, true);
    }

    @Nullable
    @Override
    public SoulWispWorker getBreedOffspring(@NotNull ServerLevel level, @NotNull AgeableMob ageableMob) {
        return ModEntities.WISP_WORKER.get().create(level);
    }

    @Override
    public @NotNull InteractionResult mobInteract(@NotNull Player player, @NotNull InteractionHand hand) {
        if (this.getOwner() != null && player == this.getOwner()) {
            if (hand == InteractionHand.MAIN_HAND && (this.isOwnedBy(player) || this.isTame())) {
                ItemStack playerItemStack = player.getItemInHand(hand);
                // Mano vacía: devolver la herramienta que lleve (o no hacer nada si no lleva).
                if (playerItemStack.isEmpty()) {
                    ItemStack wispItemStack = this.getItemInHand(InteractionHand.MAIN_HAND);
                    if (!wispItemStack.isEmpty()) {
                        player.setItemInHand(hand, wispItemStack.copy());
                        this.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                        this.level().playSound(player, this, SoundEvents.ALLAY_ITEM_GIVEN, SoundSource.NEUTRAL, 2.0F, 1.0F);
                        return InteractionResult.SUCCESS;
                    }
                    // Consumir la acción: si devolviéramos PASS, el juego probaría la mano
                    // secundaria y el SoulWisp base mata al wisp al interactuar con OFF_HAND.
                    return InteractionResult.sidedSuccess(this.level().isClientSide);
                }
                // Acepta hachas, picos y azadas. Espada y TNT requieren el pasivo Stiletto.
                WispWorkerProfession profession = WispWorkerProfession.fromTool(playerItemStack);
                boolean combat = profession == WispWorkerProfession.SWORD || profession == WispWorkerProfession.TNT;
                if (profession != WispWorkerProfession.NONE && (!combat || hasStilettoPassive(player))) {
                    returnToolTo(player);
                    ItemStack itemstack = playerItemStack.copy();
                    itemstack.setCount(1);
                    this.setItemInHand(InteractionHand.MAIN_HAND, itemstack);
                    this.removeInteractionItem(player, playerItemStack);
                    this.level().playSound(player, this, SoundEvents.ALLAY_ITEM_GIVEN, SoundSource.NEUTRAL, 2.0F, 1.0F);
                    return InteractionResult.SUCCESS;
                }
                // Rechazado (espada/TNT sin Stiletto, o ítem que no es herramienta): consumir la
                // acción sin tocar la mano del jugador ni al wisp; nunca caer a la mano secundaria.
                return InteractionResult.sidedSuccess(this.level().isClientSide);
            }
            // Interacción con la mano secundaria: no heredar el "matar al wisp" de SoulWisp.
            return InteractionResult.PASS;
        }
        return InteractionResult.PASS;
    }

    private void returnToolTo(Player player) {
        ItemStack current = this.getItemInHand(InteractionHand.MAIN_HAND);
        if (current.isEmpty()) {
            return;
        }
        ItemStack copy = current.copy();
        this.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        if (!player.getInventory().add(copy)) {
            this.spawnAtLocation(copy);
        }
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        ListTag items = new ListTag();
        for (int i = 0; i < workerInventory.size(); i++) {
            ItemStack stack = workerInventory.get(i);
            if (!stack.isEmpty()) {
                CompoundTag slotTag = (CompoundTag) stack.save(this.level().registryAccess(), new CompoundTag());
                slotTag.putByte("Slot", (byte) i);
                items.add(slotTag);
            }
        }
        compound.put(WORKER_INVENTORY_TAG, items);

        ListTag quotas = new ListTag();
        for (Map.Entry<Item, Integer> entry : saplingQuota.entrySet()) {
            CompoundTag tag = new CompoundTag();
            tag.putString("Item", BuiltInRegistries.ITEM.getKey(entry.getKey()).toString());
            tag.putInt("Count", entry.getValue());
            tag.putLong("Since", saplingQuotaSince.getOrDefault(entry.getKey(), 0L));
            quotas.add(tag);
        }
        compound.put(SAPLING_QUOTA_TAG, quotas);
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        for (int i = 0; i < workerInventory.size(); i++) {
            workerInventory.set(i, ItemStack.EMPTY);
        }
        if (compound.contains(WORKER_INVENTORY_TAG, Tag.TAG_LIST)) {
            ListTag items = compound.getList(WORKER_INVENTORY_TAG, Tag.TAG_COMPOUND);
            for (int i = 0; i < items.size(); i++) {
                CompoundTag slotTag = items.getCompound(i);
                int slot = slotTag.getByte("Slot") & 255;
                if (slot >= 0 && slot < workerInventory.size()) {
                    workerInventory.set(slot,
                            ItemStack.parse(this.level().registryAccess(), slotTag).orElse(ItemStack.EMPTY));
                }
            }
        }
        saplingQuota.clear();
        saplingQuotaSince.clear();
        if (compound.contains(SAPLING_QUOTA_TAG, Tag.TAG_LIST)) {
            ListTag quotas = compound.getList(SAPLING_QUOTA_TAG, Tag.TAG_COMPOUND);
            for (int i = 0; i < quotas.size(); i++) {
                CompoundTag tag = quotas.getCompound(i);
                ResourceLocation id = ResourceLocation.tryParse(tag.getString("Item"));
                if (id == null) {
                    continue;
                }
                Item item = BuiltInRegistries.ITEM.get(id);
                int count = tag.getInt("Count");
                if (count > 0) {
                    saplingQuota.put(item, count);
                    saplingQuotaSince.put(item, tag.getLong("Since"));
                }
            }
        }
        syncOffhandDisplay();
    }

    @Override
    protected void dropEquipment() {
        // La mano secundaria es una copia visible del inventario interno; no debe soltarse como
        // ítem aparte (duplicaría lo recogido). El inventario interno sigue siendo la autoridad.
        this.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        super.dropEquipment();
    }

}
