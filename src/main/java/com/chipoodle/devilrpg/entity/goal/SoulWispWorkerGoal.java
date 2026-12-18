package com.chipoodle.devilrpg.entity.goal;

import com.chipoodle.devilrpg.DevilRpg;
import com.chipoodle.devilrpg.block.FarmlandFertilityPolicy;
import com.chipoodle.devilrpg.capability.IGenericCapability;
import com.chipoodle.devilrpg.capability.player_minion.PlayerMinionCapability;
import com.chipoodle.devilrpg.capability.player_minion.PlayerMinionCapabilityInterface;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapability;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapabilityInterface;
import com.chipoodle.devilrpg.entity.SoulBear;
import com.chipoodle.devilrpg.entity.SoulWispWorker;
import com.chipoodle.devilrpg.entity.WispWorkerProfession;
import com.chipoodle.devilrpg.util.SkillEnum;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.PitcherCropBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Controlador de las profesiones del wisp trabajador (leñador, minero, granjero, espada y TNT). Un solo goal evita que los antiguos
 * objetivos de fases (cortar/plantar/recoger) se pisen entre sí. La herramienta de la mano
 * principal decide el oficio; el pasivo Wisp Collector decide si el excedente se entrega.
 */
public class SoulWispWorkerGoal extends Goal {
    private static final double SPEED = 1.0D;
    /** Una sola cadencia para todos los oficios: 20 ticks = 1 segundo por bloque/acción. */
    private static final int WORK_ACTION_TICKS = 20;
    /** Distancia máxima al centro del bloque para operar (≈1.6 bloques, igual que el leñador original). */
    private static final double INTERACT_DISTANCE_SQ = 2.6D;
    private static final int WORK_RADIUS = 8;
    /** El árbol puede estar algo más lejos que el radio de granja: límite de seguridad de 12. */
    private static final int TREE_SEARCH_RADIUS = 12;
    private static final int SEED_SOURCE_RADIUS = 12;
    private static final double MAX_WORK_DISTANCE_SQ = 12.0D * 12.0D;
    private static final int DARK_OAK_QUOTA_TIMEOUT = 72_000;
    /** Anillo 3x3 (centro intacto) recorrido en espiral, en orden ortogonal. */
    private static final int[] SPIRAL_DX = {-1, 0, 1, 1, 1, 0, -1, -1};
    private static final int[] SPIRAL_DZ = {-1, -1, -1, 0, 1, 1, 1, 0};
    private static final double COMBAT_SEARCH_RADIUS = 16.0D;
    private static final double COMBAT_REACH_SQ = 4.0D;
    private static final double TNT_TRIGGER_DISTANCE_SQ = 9.0D;

    private final SoulWispWorker wisp;
    private WispWorkerProfession lastProfession = WispWorkerProfession.NONE;
    private int cooldown;
    private int scanCooldown;

    // Árbol conectado actual.
    private final Set<BlockPos> treeLogs = new HashSet<>();
    private final List<BlockPos> treeLeaves = new ArrayList<>();
    /** Hojas que estorban la ruta a un tronco: se talan antes de rendirse con ese tronco. */
    private final Set<BlockPos> blockingLeaves = new HashSet<>();
    private Item treeSapling;
    private boolean treeFelled;
    private BlockPos chopAnimPos;
    private int chopAnimTotal;
    private int chopAnimRemaining;

    // Mina actual.
    private BlockPos mineCenter;
    private int mineStartY;
    private int mineRingStart;
    private int mineStep;
    private int minePhase; // 0 = cabeza del escalón, 1 = escalón
    private int mineRetries;
    private BlockPos navTarget;
    private int navStallTicks;
    private final Map<BlockPos, Long> blockedUntil = new HashMap<>();

    public SoulWispWorkerGoal(SoulWispWorker wisp) {
        this.wisp = wisp;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return workAllowed();
    }

    @Override
    public boolean canContinueToUse() {
        return workAllowed();
    }

    private boolean workAllowed() {
        return wisp.getOwner() instanceof Player
                && !wisp.isOrderedToSit()
                && !wisp.isPassenger()
                && !wisp.isLeashed();
    }

    private Player owner() {
        return wisp.getOwner() instanceof Player p ? p : null;
    }

    private ServerLevel serverLevel() {
        return wisp.level() instanceof ServerLevel s ? s : null;
    }

    /**
     * Mientras no hay tarea (esperando cultivos, semillas, sin herramienta, sin minerales
     * cercanos...), el wisp se acerca al dueño como los demás wisps; no se queda aparcado en la
     * última parcela/pozo.
     */
    private void followOwnerWhileIdle(Player owner) {
        if (wisp.distanceToSqr(owner) > 9.0D) {
            approach(owner, owner.blockPosition(), 4.0D);
        } else {
            navTarget = null;
            navStallTicks = 0;
            wisp.getNavigation().stop();
        }
    }

    /**
     * Acerca al wisp a un objetivo. Devuelve 0 si ya está en alcance, 1 si está navegando y 2 si
     * se ha detectado un atasco: en ese caso devuelve al wisp junto al dueño y descarta el
     * objetivo temporalmente para que el oficio no se quede esperando para siempre.
     */
    private int approach(Player owner, BlockPos target, double reachSq) {
        return approach(owner, target, reachSq, true);
    }

    private int approach(Player owner, BlockPos target, double reachSq, boolean abandonTaskOnStall) {
        if (wisp.distanceToSqr(Vec3.atCenterOf(target)) <= reachSq) {
            navTarget = null;
            navStallTicks = 0;
            // Sin esto la navegación anterior sigue moviendo al wisp y puede salir del radio,
            // reiniciando la animación de tala antes de completar el bloque.
            wisp.getNavigation().stop();
            return 0;
        }
        BlockPos immutable = target.immutable();
        if (!immutable.equals(navTarget)) {
            navTarget = immutable;
            navStallTicks = 0;
        }
        if (++navStallTicks > 100) {
            blockedUntil.put(immutable, serverLevel().getGameTime() + 100L);
            DevilRpg.LOGGER.debug("[WorkerWisp] atascado yendo a {}; vuelvo junto al dueño", immutable);
            teleportNearOwner(owner);
            navTarget = null;
            navStallTicks = 0;
            if (abandonTaskOnStall) {
                clearTree();
                clearMineState();
            }
            cooldown = 0;
            return 2;
        }
        wisp.getNavigation().moveTo(target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D, SPEED);
        return 1;
    }

    private void teleportNearOwner(Player owner) {
        ServerLevel level = serverLevel();
        if (level == null || owner == null) {
            return;
        }
        wisp.getNavigation().stop();
        BlockPos base = owner.blockPosition();
        for (int radius = 0; radius <= 3; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    for (int dy = 0; dy <= 2; dy++) {
                        BlockPos p = base.offset(dx, dy, dz);
                        if (!level.getBlockState(p).isAir() || !level.getBlockState(p.above()).isAir()) {
                            continue;
                        }
                        double tx = p.getX() + 0.5D;
                        double ty = p.getY();
                        double tz = p.getZ() + 0.5D;
                        if (level.noCollision(wisp, wisp.getBoundingBox().move(
                                tx - wisp.getX(), ty - wisp.getY(), tz - wisp.getZ()))) {
                            wisp.moveTo(tx, ty, tz, wisp.getYRot(), wisp.getXRot());
                            return;
                        }
                    }
                }
            }
        }
    }

    private boolean isBlocked(BlockPos pos) {
        Long until = blockedUntil.get(pos);
        if (until == null) {
            return false;
        }
        if (serverLevel() != null && serverLevel().getGameTime() >= until) {
            blockedUntil.remove(pos);
            return false;
        }
        return true;
    }

    @Override
    public void start() {
        lastProfession = wisp.getProfession();
    }

    @Override
    public void stop() {
        wisp.getNavigation().stop();
        clearTree();
        clearMineState();
        navTarget = null;
        navStallTicks = 0;
    }

    @Override
    public void tick() {
        ServerLevel level = serverLevel();
        Player owner = owner();
        if (level == null || owner == null) {
            return;
        }
        WispWorkerProfession profession = wisp.getProfession();
        if (profession != lastProfession) {
            lastProfession = profession;
            clearTree();
            clearMineState();
            navTarget = null;
            navStallTicks = 0;
            blockedUntil.clear();
            cooldown = 0;
            // Al cambiar de oficio, salir de cualquier pozo 1x1 en el que haya quedado el
            // oficio anterior: la navegación no siempre encuentra ruta vertical.
            teleportNearOwner(owner);
        }
        if (profession == WispWorkerProfession.NONE) {
            followOwnerWhileIdle(owner);
            return;
        }
        // Espada y TNT son un solo pasivo (Stiletto); sin él el wisp solo acompaña al dueño.
        if ((profession == WispWorkerProfession.SWORD || profession == WispWorkerProfession.TNT)
                && !hasStiletto(owner)) {
            followOwnerWhileIdle(owner);
            return;
        }
        wisp.releaseExpiredSaplingQuota(level.getGameTime(), DARK_OAK_QUOTA_TIMEOUT);
        if (cooldown > 0) {
            cooldown--;
        }
        if (tryDeliver(owner)) {
            return;
        }
        if (scanCooldown > 0) {
            scanCooldown--;
            return;
        }
        if (tryCollectProfessionGroundItems(level, owner)) {
            return;
        }
        switch (profession) {
            case LUMBERJACK -> tickLumberjack(level, owner);
            case MINER -> tickMiner(level, owner);
            case FARMER -> tickFarmer(level, owner);
            case SWORD -> tickSword(level, owner);
            case TNT -> tickTnt(level, owner);
            default -> {
            }
        }
    }

    // ---------------------------------------------------------------------
    // Inventario, recogida y entrega (jugador -> oso -> suelo)
    // ---------------------------------------------------------------------

    private boolean hasCollector(Player owner) {
        PlayerSkillCapabilityInterface skill =
                IGenericCapability.getUnwrappedPlayerCapability(owner, PlayerSkillCapability.INSTANCE);
        return skill != null && skill.getSkillsPoints() != null
                && skill.getSkillsPoints().getOrDefault(SkillEnum.WISP_COLLECTOR, 0) > 0;
    }

    private boolean hasStiletto(Player owner) {
        return SoulWispWorker.hasStilettoPassive(owner);
    }

    /**
     * Wisp Collector: recoge del suelo los ítems que pertenecen al oficio actual (troncos,
     * saplings, palos y manzanas para el leñador; menas/materiales para el minero; semillas y
     * cosecha para el granjero; espadas/TNT para sus oficios). Los ítems se guardan y el mismo
     * Collector los entrega al dueño/oso o los deja caer si no caben.
     */
    private boolean tryCollectProfessionGroundItems(ServerLevel level, Player owner) {
        if (!hasCollector(owner)) {
            return false;
        }
        WispWorkerProfession profession = wisp.getProfession();
        if (profession == WispWorkerProfession.NONE) {
            return false;
        }
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class,
                wisp.getBoundingBox().inflate(WORK_RADIUS),
                e -> e.isAlive() && !e.isRemoved()
                        && isProfessionGroundItem(e.getItem(), profession))) {
            ItemStack original = item.getItem();
            int before = original.getCount();
            ItemStack copy = original.copy();
            if (!wisp.storeWorkerItem(copy)) {
                continue;
            }
            int moved = before - copy.getCount();
            if (moved <= 0) {
                continue;
            }
            original.shrink(moved);
            if (original.isEmpty()) {
                item.discard();
            } else {
                item.setItem(original);
            }
            scanCooldown = 8;
            return true;
        }
        return false;
    }

    private boolean isProfessionGroundItem(ItemStack stack, WispWorkerProfession profession) {
        if (stack.isEmpty()) {
            return false;
        }
        return switch (profession) {
            case LUMBERJACK -> stack.is(ItemTags.LOGS) || stack.is(ItemTags.SAPLINGS)
                    || stack.is(ItemTags.LEAVES) || stack.is(Items.STICK) || stack.is(Items.APPLE);
            case MINER -> isMinerGroundItem(stack);
            case FARMER -> isSeed(stack) || stack.is(Items.WHEAT) || stack.is(Items.BEETROOT)
                    || stack.is(Items.MELON_SLICE) || stack.is(Items.MELON) || stack.is(Items.PUMPKIN);
            case SWORD -> stack.is(ItemTags.SWORDS);
            case TNT -> stack.is(Items.TNT);
            default -> false;
        };
    }

    private boolean isMinerGroundItem(ItemStack stack) {
        if (stack.is(Items.RAW_IRON) || stack.is(Items.RAW_GOLD) || stack.is(Items.RAW_COPPER)
                || stack.is(Items.COAL) || stack.is(Items.DIAMOND) || stack.is(Items.EMERALD)
                || stack.is(Items.LAPIS_LAZULI) || stack.is(Items.REDSTONE) || stack.is(Items.QUARTZ)
                || stack.is(Items.ANCIENT_DEBRIS) || stack.is(Items.NETHERITE_SCRAP)) {
            return true;
        }
        if (stack.getItem() instanceof BlockItem blockItem) {
            BlockState state = blockItem.getBlock().defaultBlockState();
            return isOre(state) || isMineableRock(state);
        }
        return false;
    }

    private boolean inventoryFull() {
        for (ItemStack stack : wisp.getWorkerInventory()) {
            if (stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private boolean isPlantingResource(ItemStack stack) {
        return isSapling(stack) || isSeed(stack);
    }

    private boolean isSapling(ItemStack stack) {
        return stack.is(ItemTags.SAPLINGS);
    }

    private boolean isSeed(ItemStack stack) {
        return stack.is(Items.WHEAT_SEEDS) || stack.is(Items.BEETROOT_SEEDS)
                || stack.is(Items.CARROT) || stack.is(Items.POTATO)
                || stack.is(Items.MELON_SEEDS) || stack.is(Items.PUMPKIN_SEEDS)
                || stack.is(Items.COCOA_BEANS) || stack.is(Items.NETHER_WART)
                || stack.is(Items.TORCHFLOWER_SEEDS) || stack.is(Items.PITCHER_POD)
                || stack.is(Items.SWEET_BERRIES);
    }

    /** true si el stack participa del pasivo recolector y ya puede entregarse. */
    private boolean isDeliverable(ItemStack stack, Player owner, boolean force) {
        if (stack.isEmpty()) {
            return false;
        }
        if (!hasCollector(owner)) {
            return false;
        }
        if (isSapling(stack)) {
            // Un sapling reservado para una cuota pendiente no se entrega ni aunque el
            // inventario esté lleno; perderlo dejaría árboles empezados sin replantar.
            return wisp.getSaplingQuota(stack.getItem()) <= 0;
        }
        if (isSeed(stack)) {
            // Las semillas nunca se entregan como una pila normal: el excedente se maneja
            // aparte cuando el inventario está lleno, conservando siempre una semilla.
            return false;
        }
        return true;
    }

    private boolean tryDeliver(Player owner) {
        if (!hasCollector(owner)) {
            return false;
        }
        int slot = -1;
        boolean seedOverflow = false;
        for (int i = 0; i < wisp.getWorkerInventory().size(); i++) {
            if (isDeliverable(wisp.getWorkerInventory().get(i), owner, false)) {
                slot = i;
                break;
            }
        }
        if (slot < 0 && inventoryFull()) {
            for (int i = 0; i < wisp.getWorkerInventory().size(); i++) {
                ItemStack stack = wisp.getWorkerInventory().get(i);
                if (isSeed(stack) && stack.getCount() > 1) {
                    slot = i;
                    seedOverflow = true;
                    break;
                }
            }
        }
        if (slot < 0) {
            return false;
        }
        if (wisp.distanceToSqr(owner) > 9.0D) {
            if (wisp.distanceToSqr(owner) <= 256.0D || inventoryFull()) {
                // El centro del bloque del dueño está a ~0.5 de su entidad: exigir ≤1 bloque
                // de distancia al centro garantiza que luego se cumple la entrega a ≤3 bloques.
                int reached = approach(owner, owner.blockPosition(), 1.0D);
                if (reached != 0) {
                    return true;
                }
            } else {
                return false;
            }
            if (wisp.distanceToSqr(owner) > 9.0D) {
                return true;
            }
        }
        ItemStack stack = wisp.getWorkerInventory().get(slot);
        if (seedOverflow) {
            // Entregar solo el excedente y conservar una semilla para poder plantar/replantar.
            int deliverCount = stack.getCount() - 1;
            ItemStack give = stack.copyWithCount(deliverCount);
            ItemStack remainder = giveToOwnerOrBear(give, owner);
            int delivered = deliverCount - remainder.getCount();
            if (delivered > 0) {
                stack.shrink(delivered);
            }
            wisp.syncOffhandDisplay();
            return delivered > 0;
        }
        ItemStack remainder = giveToOwnerOrBear(stack.copy(), owner);
        if (remainder.getCount() == stack.getCount()) {
            // Ni el jugador ni el oso aceptaron nada: dejarlo en el suelo.
            Block.popResource(serverLevel(), wisp.blockPosition(), remainder.copy());
            wisp.getWorkerInventory().set(slot, ItemStack.EMPTY);
        } else if (remainder.isEmpty()) {
            wisp.getWorkerInventory().set(slot, ItemStack.EMPTY);
        } else {
            stack.setCount(remainder.getCount());
        }
        wisp.syncOffhandDisplay();
        return true;
    }

    private ItemStack giveToOwnerOrBear(ItemStack stack, Player owner) {
        stack = insertInto(owner.getInventory(), 0, Math.min(36, owner.getInventory().getContainerSize()), stack);
        if (owner instanceof ServerPlayer sp) {
            sp.getInventory().setChanged();
            sp.inventoryMenu.broadcastChanges();
        }
        if (stack.isEmpty()) {
            return stack;
        }
        SoulBear bear = findOwnerBear(owner);
        if (bear != null) {
            int capacity = bear.getMountStorageCapacity();
            if (capacity > 0) {
                var storage = bear.getWorkerStorage();
                int end = Math.min(storage.getContainerSize(), 1 + capacity);
                stack = insertInto(storage, 1, end, stack);
                storage.setChanged();
                bear.containerChanged(storage);
            }
        }
        return stack;
    }

    private SoulBear findOwnerBear(Player owner) {
        MinecraftServer server = owner.getServer();
        if (server == null) {
            return null;
        }
        PlayerMinionCapabilityInterface minions =
                IGenericCapability.getUnwrappedPlayerCapability(owner, PlayerMinionCapability.INSTANCE);
        if (minions == null) {
            return null;
        }
        SoulBear best = null;
        double bestDistance = Double.MAX_VALUE;
        for (var id : minions.getSoulBearMinions()) {
            for (ServerLevel level : server.getAllLevels()) {
                var entity = level.getEntity(id);
                if (entity instanceof SoulBear bear && bear.isAlive() && bear.isTame()
                        && owner.getUUID().equals(bear.getOwnerUUID())
                        && bear.getMountStorageCapacity() > 0) {
                    double d = bear.distanceToSqr(owner);
                    if (d < bestDistance) {
                        bestDistance = d;
                        best = bear;
                    }
                }
            }
        }
        return best;
    }

    private static ItemStack insertInto(Container container, int from, int to, ItemStack stack) {
        for (int i = from; i < to && !stack.isEmpty(); i++) {
            ItemStack slot = container.getItem(i);
            if (!slot.isEmpty() && ItemStack.isSameItemSameComponents(slot, stack)) {
                int room = Math.min(slot.getMaxStackSize(), container.getMaxStackSize()) - slot.getCount();
                if (room > 0) {
                    int move = Math.min(room, stack.getCount());
                    slot.grow(move);
                    stack.shrink(move);
                }
            }
        }
        for (int i = from; i < to && !stack.isEmpty(); i++) {
            if (container.getItem(i).isEmpty()) {
                container.setItem(i, stack.copy());
                stack.setCount(0);
            }
        }
        return stack;
    }

    private void collectDrops(List<ItemStack> drops, Player owner, BlockPos dropPos) {
        boolean collector = hasCollector(owner);
        for (ItemStack drop : drops) {
            if (drop.isEmpty()) {
                continue;
            }
            boolean keep = collector || isPlantingResource(drop);
            if (keep) {
                ItemStack copy = drop.copy();
                if (!wisp.storeWorkerItem(copy)) {
                    spill(copy, owner, dropPos);
                }
            } else {
                Block.popResource(serverLevel(), dropPos, drop.copy());
            }
        }
    }

    private void spill(ItemStack stack, Player owner, BlockPos pos) {
        if (stack.isEmpty()) {
            return;
        }
        if (hasCollector(owner) && wisp.distanceToSqr(owner) <= 9.0D) {
            ItemStack rest = giveToOwnerOrBear(stack.copy(), owner);
            if (!rest.isEmpty()) {
                Block.popResource(serverLevel(), pos, rest);
            }
            return;
        }
        Block.popResource(serverLevel(), pos, stack.copy());
    }

    // ---------------------------------------------------------------------
    // Rotura de bloques con herramienta real (durabilidad, encantamientos, XP)
    // ---------------------------------------------------------------------

    private List<ItemStack> breakBlock(BlockPos pos, Player owner, boolean xp) {
        ServerLevel level = serverLevel();
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            return List.of();
        }
        BlockEntity be = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;
        ItemStack tool = wisp.getMainHandItem();
        List<ItemStack> drops = Block.getDrops(state, level, pos, be, wisp, tool);
        int exp = 0;
        if (xp) {
            exp = state.getBlock().getExpDrop(state, level, pos, be, wisp, tool);
        }
        if (!level.destroyBlock(pos, false, wisp)) {
            return List.of();
        }
        if (xp && exp > 0 && owner != null) {
            owner.giveExperiencePoints(exp);
        }
        if (tool.isDamageableItem()) {
            tool.hurtAndBreak(1, wisp, EquipmentSlot.MAINHAND);
        }
        return drops;
    }

    private void damageTool() {
        ItemStack tool = wisp.getMainHandItem();
        if (tool.isDamageableItem()) {
            tool.hurtAndBreak(1, wisp, EquipmentSlot.MAINHAND);
        }
    }

    // ---------------------------------------------------------------------
    // Leñador
    // ---------------------------------------------------------------------

    private void tickLumberjack(ServerLevel level, Player owner) {
        if (!blockingLeaves.isEmpty()) {
            tickBlockingLeaves(level, owner);
            return;
        }
        if (!treeLogs.isEmpty()) {
            tickTreeLogs(level, owner);
            return;
        }
        if (!treeLeaves.isEmpty()) {
            tickTreeLeaves(level, owner);
            return;
        }
        if (tryPlantSapling(level, owner)) {
            return;
        }
        if (treeFelled) {
            clearTree();
        }
        if (findTree(level, owner)) {
            return;
        }
        scanCooldown = 10;
        followOwnerWhileIdle(owner);
    }

    private void clearTree() {
        treeLogs.clear();
        treeLeaves.clear();
        blockingLeaves.clear();
        treeSapling = null;
        treeFelled = false;
        clearChopAnimation(serverLevel());
    }

    /** La pose de tala la lee SoulWispModel; el crack del bloque se envía con destroyBlockProgress. */
    private void clearChopAnimation(ServerLevel level) {
        wisp.setChopping(false);
        if (chopAnimPos != null) {
            ServerLevel targetLevel = level != null ? level : serverLevel();
            if (targetLevel != null) {
                targetLevel.destroyBlockProgress(wisp.getId(), chopAnimPos, -1);
            }
        }
        chopAnimPos = null;
        chopAnimTotal = 0;
        chopAnimRemaining = 0;
    }

    /** Devuelve true cuando la animación de tala ha completado el bloque. */
    private boolean tickChopAnimation(ServerLevel level, BlockPos target, int totalTicks) {
        if (!target.equals(chopAnimPos)) {
            clearChopAnimation(level);
            chopAnimPos = target.immutable();
            chopAnimTotal = Math.max(1, totalTicks);
            chopAnimRemaining = chopAnimTotal;
        }
        wisp.setChopping(true);
        int elapsed = chopAnimTotal - chopAnimRemaining;
        int progress = Math.min(9, Math.max(0, elapsed * 10 / chopAnimTotal));
        level.destroyBlockProgress(wisp.getId(), target, progress);
        if (--chopAnimRemaining > 0) {
            return false;
        }
        return true;
    }

    private boolean findTree(ServerLevel level, Player owner) {
        BlockPos center = owner.blockPosition();
        List<BlockPos> candidates = new ArrayList<>();
        for (int dx = -TREE_SEARCH_RADIUS; dx <= TREE_SEARCH_RADIUS; dx++) {
            for (int dy = -4; dy <= 7; dy++) {
                for (int dz = -TREE_SEARCH_RADIUS; dz <= TREE_SEARCH_RADIUS; dz++) {
                    BlockPos pos = center.offset(dx, dy, dz);
                    if (isBlocked(pos)) {
                        continue;
                    }
                    BlockState state = level.getBlockState(pos);
                    if (!state.is(BlockTags.LOGS)) {
                        continue;
                    }
                    Item sapling = saplingForLog(state.getBlock());
                    if (sapling == null) {
                        continue;
                    }
                    double d = pos.distSqr(center);
                    if (d <= MAX_WORK_DISTANCE_SQ) {
                        candidates.add(pos);
                    }
                }
            }
        }
        candidates.sort(Comparator.comparingDouble(p -> p.distSqr(center)));
        // Un tocón/tronco colocado cerca no debe bloquear los árboles válidos que haya detrás.
        Set<BlockPos> rejected = new HashSet<>();
        for (BlockPos candidate : candidates) {
            if (rejected.contains(candidate)) {
                continue;
            }
            BlockState rootState = level.getBlockState(candidate);
            Set<BlockPos> component = collectConnectedLogs(level, candidate, rootState.getBlock());
            if (component.isEmpty() || component.size() > 128 || !looksLikeNaturalTree(level, component)) {
                rejected.addAll(component);
                continue;
            }
            treeLogs.addAll(component);
            treeSapling = saplingForLog(rootState.getBlock());
            treeFelled = false;
            treeLeaves.addAll(findTreeLeaves(level, component));
            return true;
        }
        return false;
    }

    private Set<BlockPos> collectConnectedLogs(ServerLevel level, BlockPos start, Block block) {
        Set<BlockPos> result = new HashSet<>();
        Set<BlockPos> visited = new HashSet<>();
        ArrayList<BlockPos> queue = new ArrayList<>();
        queue.add(start);
        result.add(start);
        visited.add(start);
        int[] ox = {1, -1, 0, 0, 0, 0};
        int[] oy = {0, 0, 1, -1, 0, 0};
        int[] oz = {0, 0, 0, 0, 1, -1};
        int leavesVisited = 0;
        for (int i = 0; i < queue.size() && result.size() <= 128; i++) {
            BlockPos p = queue.get(i);
            for (int k = 0; k < 6; k++) {
                BlockPos q = p.offset(ox[k], oy[k], oz[k]);
                if (!visited.add(q)) {
                    continue;
                }
                BlockState state = level.getBlockState(q);
                if (state.getBlock() == block) {
                    result.add(q);
                    queue.add(q);
                } else if (state.is(BlockTags.LEAVES) && leavesVisited < 512) {
                    // Los troncos aislados por hojas siguen perteneciendo al mismo árbol: se
                    // atraviesan las hojas para incluir TODOS los troncos en la tarea de tala.
                    leavesVisited++;
                    queue.add(q);
                }
            }
        }
        return result;
    }

    private boolean looksLikeNaturalTree(ServerLevel level, Set<BlockPos> logs) {
        boolean hasSoilBase = false;
        boolean hasLeaves = false;
        BlockPos min = logs.iterator().next();
        BlockPos max = min;
        for (BlockPos p : logs) {
            min = new BlockPos(Math.min(min.getX(), p.getX()), Math.min(min.getY(), p.getY()), Math.min(min.getZ(), p.getZ()));
            max = new BlockPos(Math.max(max.getX(), p.getX()), Math.max(max.getY(), p.getY()), Math.max(max.getZ(), p.getZ()));
            BlockState below = level.getBlockState(p.below());
            if (below.is(BlockTags.DIRT) || below.is(Blocks.MUD) || below.is(Blocks.MOSS_BLOCK)) {
                hasSoilBase = true;
            }
        }
        for (int dx = min.getX() - 3; dx <= max.getX() + 3 && !hasLeaves; dx++) {
            for (int dy = min.getY(); dy <= max.getY() + 3 && !hasLeaves; dy++) {
                for (int dz = min.getZ() - 3; dz <= max.getZ() + 3 && !hasLeaves; dz++) {
                    if (level.getBlockState(new BlockPos(dx, dy, dz)).is(BlockTags.LEAVES)) {
                        hasLeaves = true;
                    }
                }
            }
        }
        if (hasSoilBase && hasLeaves) {
            return true;
        }
        if (!hasLeaves) {
            return false;
        }
        // Árbol natural con el tronco inferior ya cortado: el componente puede quedar flotando
        // unos bloques sobre la hierba. Si sigue teniendo hojas y hay suelo natural a ≤4 bloques
        // por debajo del tronco más bajo, es un árbol a medio talar (no una cabaña ni un tronco
        // suelto sobre piedra/planchas): se acepta para que el Worker termine de talarlo.
        for (BlockPos p : logs) {
            if (p.getY() == min.getY() && hasNaturalGroundBeneath(level, p)) {
                return true;
            }
        }
        return false;
    }

    /** Busca suelo natural (dirt/grass/podzol/…, mud o moss) hasta 4 bloques bajo un tronco. */
    private boolean hasNaturalGroundBeneath(ServerLevel level, BlockPos lowestLog) {
        BlockPos q = lowestLog.below();
        for (int i = 0; i < 4; i++, q = q.below()) {
            BlockState state = level.getBlockState(q);
            if (state.is(BlockTags.DIRT) || state.is(Blocks.MUD) || state.is(Blocks.MOSS_BLOCK)) {
                return true;
            }
            if (!state.isAir() && !state.is(BlockTags.LEAVES) && !state.is(BlockTags.SAPLINGS)) {
                return false;
            }
        }
        return false;
    }

    private List<BlockPos> findTreeLeaves(ServerLevel level, Set<BlockPos> logs) {
        List<BlockPos> result = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        for (BlockPos log : logs) {
            for (int dx = -3; dx <= 3; dx++) {
                for (int dy = -1; dy <= 3; dy++) {
                    for (int dz = -3; dz <= 3; dz++) {
                        BlockPos p = log.offset(dx, dy, dz);
                        if (seen.add(p) && level.getBlockState(p).is(BlockTags.LEAVES)) {
                            result.add(p);
                            if (result.size() >= 96) {
                                return result;
                            }
                        }
                    }
                }
            }
        }
        return result;
    }

    private void tickTreeLogs(ServerLevel level, Player owner) {
        // Un tronco bloqueado NO se elimina del árbol: se reintenta tras talar las hojas que
        // estorban. Si se quitara de treeLogs, quedaría flotando y el árbol se daría por terminado.
        treeLogs.removeIf(p -> !level.getBlockState(p).is(BlockTags.LOGS));
        if (treeLogs.isEmpty()) {
            markTreeFelledIfNeeded(level);
            return;
        }
        BlockPos target = treeLogs.stream()
                .filter(p -> !isBlocked(p))
                .min(Comparator.comparingDouble(p -> p.distSqr(wisp.blockPosition())))
                .orElse(null);
        if (target == null) {
            wisp.setChopping(false);
            return;
        }
        BlockPos blocker = findBlockingLeaf(level, owner, target);
        if (blocker != null) {
            blockingLeaves.add(blocker);
            treeLeaves.add(blocker);
            wisp.setChopping(false);
            return;
        }
        int reached = approach(owner, target, INTERACT_DISTANCE_SQ, false);
        if (reached == 2) {
            // La navegación no llegó al tronco: no abandonar el árbol; abrir paso talando las
            // hojas cercanas y reintentar cuando pase el bloqueo temporal de navegación.
            addNearbyLeavesToClear(level, target, 2);
            wisp.setChopping(false);
            return;
        }
        if (reached != 0) {
            // Pausar la pose sin perder el progreso: si la inercia lo saca un instante del
            // radio, al volver debe continuar el mismo bloque en vez de reiniciar la tala.
            wisp.setChopping(false);
            return;
        }
        if (!tickChopAnimation(level, target, WORK_ACTION_TICKS)) {
            return;
        }
        clearChopAnimation(level);
        List<ItemStack> drops = breakBlock(target, owner, false);
        collectDrops(drops, owner, target);
        treeLogs.remove(target);
        markTreeFelledIfNeeded(level);
    }

    private void markTreeFelledIfNeeded(ServerLevel level) {
        if (treeFelled || !treeLogs.isEmpty()) {
            return;
        }
        treeFelled = true;
        boolean darkOak = treeSapling == Items.DARK_OAK_SAPLING;
        if (treeSapling != null) {
            wisp.addSaplingQuota(treeSapling, darkOak ? 4 : 2, level.getGameTime());
        }
        treeLeaves.removeIf(p -> !level.getBlockState(p).is(BlockTags.LEAVES));
    }

    private void tickTreeLeaves(ServerLevel level, Player owner) {
        treeLeaves.removeIf(p -> !level.getBlockState(p).is(BlockTags.LEAVES));
        if (treeLeaves.isEmpty()) {
            clearTree();
            return;
        }
        BlockPos target = treeLeaves.stream()
                .filter(p -> !isBlocked(p))
                .min(Comparator.comparingDouble(p -> p.distSqr(wisp.blockPosition())))
                .orElse(null);
        if (target == null) {
            wisp.setChopping(false);
            return;
        }
        if (approach(owner, target, INTERACT_DISTANCE_SQ, false) != 0) {
            wisp.setChopping(false);
            return;
        }
        if (!tickChopAnimation(level, target, WORK_ACTION_TICKS)) {
            return;
        }
        clearChopAnimation(level);
        List<ItemStack> drops = breakBlock(target, owner, false);
        collectDrops(drops, owner, target);
        treeLeaves.remove(target);
    }

    /** Tala una hoja que bloquea la ruta al tronco antes de intentar llegar a ese tronco. */
    private void tickBlockingLeaves(ServerLevel level, Player owner) {
        blockingLeaves.removeIf(p -> !level.getBlockState(p).is(BlockTags.LEAVES));
        if (blockingLeaves.isEmpty()) {
            return;
        }
        BlockPos target = blockingLeaves.stream()
                .filter(p -> !isBlocked(p))
                .min(Comparator.comparingDouble(p -> p.distSqr(wisp.blockPosition())))
                .orElse(null);
        if (target == null) {
            wisp.setChopping(false);
            return;
        }
        int reached = approach(owner, target, INTERACT_DISTANCE_SQ, false);
        if (reached != 0) {
            if (reached == 2) {
                addNearbyLeavesToClear(level, target, 2);
            }
            wisp.setChopping(false);
            return;
        }
        if (!tickChopAnimation(level, target, WORK_ACTION_TICKS)) {
            return;
        }
        clearChopAnimation(level);
        List<ItemStack> drops = breakBlock(target, owner, false);
        collectDrops(drops, owner, target);
        blockingLeaves.remove(target);
        treeLeaves.remove(target);
    }

    /**
     * Busca una hoja que impida acercarse al tronco: primero en la línea wisp→tronco y
     * dueño→tronco, y luego las hojas directamente adyacentes al tronco (el tronco estaba
     * rodeado por hojas). Devuelve null si el tronco no tiene hojas bloqueantes.
     */
    private BlockPos findBlockingLeaf(ServerLevel level, Player owner, BlockPos log) {
        BlockPos leaf = firstLeafOnLine(level, wisp.blockPosition(), log);
        if (leaf != null && !isBlocked(leaf)) {
            return leaf;
        }
        leaf = firstLeafOnLine(level, owner.blockPosition(), log);
        if (leaf != null && !isBlocked(leaf)) {
            return leaf;
        }
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        int[] ox = {1, -1, 0, 0, 0, 0};
        int[] oy = {0, 0, 1, -1, 0, 0};
        int[] oz = {0, 0, 0, 0, 1, -1};
        for (int k = 0; k < 6; k++) {
            BlockPos q = log.offset(ox[k], oy[k], oz[k]);
            if (level.getBlockState(q).is(BlockTags.LEAVES) && !isBlocked(q)) {
                double d = q.distSqr(wisp.blockPosition());
                if (d < bestDistance) {
                    bestDistance = d;
                    best = q;
                }
            }
        }
        return best;
    }

    /** Primera hoja muestreando la línea de bloques entre dos posiciones (sin incluir extremos). */
    private BlockPos firstLeafOnLine(ServerLevel level, BlockPos from, BlockPos to) {
        int dx = to.getX() - from.getX();
        int dy = to.getY() - from.getY();
        int dz = to.getZ() - from.getZ();
        int steps = Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz)));
        if (steps <= 1) {
            return null;
        }
        for (int i = 1; i < steps; i++) {
            BlockPos p = new BlockPos(
                    (int) Math.round(from.getX() + dx * (double) i / steps),
                    (int) Math.round(from.getY() + dy * (double) i / steps),
                    (int) Math.round(from.getZ() + dz * (double) i / steps));
            if (p.equals(from) || p.equals(to)) {
                continue;
            }
            if (level.getBlockState(p).is(BlockTags.LEAVES)) {
                return p;
            }
        }
        return null;
    }

    /** Añade a la cola de hojas bloqueantes las hojas en un cubo de radio {@code radius}. */
    private void addNearbyLeavesToClear(ServerLevel level, BlockPos center, int radius) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    BlockPos p = center.offset(dx, dy, dz);
                    if (level.getBlockState(p).is(BlockTags.LEAVES) && !isBlocked(p)) {
                        blockingLeaves.add(p);
                        treeLeaves.add(p);
                    }
                }
            }
        }
    }

    private Item saplingForLog(Block block) {
        if (block == Blocks.OAK_LOG || block == Blocks.OAK_WOOD || block == Blocks.STRIPPED_OAK_LOG || block == Blocks.STRIPPED_OAK_WOOD) return Items.OAK_SAPLING;
        if (block == Blocks.BIRCH_LOG || block == Blocks.BIRCH_WOOD || block == Blocks.STRIPPED_BIRCH_LOG || block == Blocks.STRIPPED_BIRCH_WOOD) return Items.BIRCH_SAPLING;
        if (block == Blocks.SPRUCE_LOG || block == Blocks.SPRUCE_WOOD || block == Blocks.STRIPPED_SPRUCE_LOG || block == Blocks.STRIPPED_SPRUCE_WOOD) return Items.SPRUCE_SAPLING;
        if (block == Blocks.JUNGLE_LOG || block == Blocks.JUNGLE_WOOD || block == Blocks.STRIPPED_JUNGLE_LOG || block == Blocks.STRIPPED_JUNGLE_WOOD) return Items.JUNGLE_SAPLING;
        if (block == Blocks.ACACIA_LOG || block == Blocks.ACACIA_WOOD || block == Blocks.STRIPPED_ACACIA_LOG || block == Blocks.STRIPPED_ACACIA_WOOD) return Items.ACACIA_SAPLING;
        if (block == Blocks.DARK_OAK_LOG || block == Blocks.DARK_OAK_WOOD || block == Blocks.STRIPPED_DARK_OAK_LOG || block == Blocks.STRIPPED_DARK_OAK_WOOD) return Items.DARK_OAK_SAPLING;
        if (block == Blocks.CHERRY_LOG || block == Blocks.CHERRY_WOOD || block == Blocks.STRIPPED_CHERRY_LOG || block == Blocks.STRIPPED_CHERRY_WOOD) return Items.CHERRY_SAPLING;
        if (block == Blocks.MANGROVE_LOG || block == Blocks.MANGROVE_WOOD || block == Blocks.STRIPPED_MANGROVE_LOG || block == Blocks.STRIPPED_MANGROVE_WOOD) return Items.MANGROVE_PROPAGULE;
        return null;
    }

    private boolean tryPlantSapling(ServerLevel level, Player owner) {
        for (ItemStack stack : wisp.getWorkerInventory()) {
            if (!isSapling(stack) || !(stack.getItem() instanceof BlockItem blockItem)) {
                continue;
            }
            Item saplingItem = stack.getItem();
            int quota = wisp.getSaplingQuota(saplingItem);
            boolean darkOak = saplingItem == Items.DARK_OAK_SAPLING;
            int needed = darkOak ? 4 : 1;
            if (quota < needed || wisp.countWorkerItem(saplingItem) < needed) {
                continue;
            }
            BlockPos spot = findSaplingSpot(level, owner, blockItem.getBlock().defaultBlockState(), darkOak);
            if (spot == null) {
                continue;
            }
            if (approach(owner, spot, INTERACT_DISTANCE_SQ) != 0) {
                return true;
            }
            if (!level.getBlockState(spot).isAir()) {
                continue;
            }
            if (darkOak) {
                ItemStack taken = wisp.takeWorkerItem(saplingItem, 4);
                if (taken.getCount() < 4) {
                    wisp.storeWorkerItem(taken);
                    continue;
                }
                BlockState saplingState = blockItem.getBlock().defaultBlockState();
                level.setBlock(spot, saplingState, 3);
                level.setBlock(spot.east(), saplingState, 3);
                level.setBlock(spot.south(), saplingState, 3);
                level.setBlock(spot.south().east(), saplingState, 3);
                wisp.consumeSaplingQuota(saplingItem, 4);
            } else {
                ItemStack taken = wisp.takeWorkerItem(saplingItem, 1);
                if (taken.isEmpty()) {
                    continue;
                }
                level.setBlock(spot, blockItem.getBlock().defaultBlockState(), 3);
                wisp.consumeSaplingQuota(saplingItem, 1);
            }
            cooldown = WORK_ACTION_TICKS;
            return true;
        }
        return false;
    }

    private BlockPos findSaplingSpot(ServerLevel level, Player owner, BlockState saplingState, boolean darkOak) {
        BlockPos center = owner.blockPosition();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int dx = -10; dx <= 10; dx++) {
            for (int dz = -10; dz <= 10; dz++) {
                for (int dy = -3; dy <= 3; dy++) {
                    BlockPos p = center.offset(dx, dy, dz);
                    if (isBlocked(p)) {
                        continue;
                    }
                    double distance = wisp.distanceToSqr(Vec3.atCenterOf(p));
                    if (darkOak) {
                        BlockPos p2 = p.east();
                        BlockPos p3 = p.south();
                        BlockPos p4 = p.south().east();
                        if (isSaplingSpot(level, saplingState, p) && isSaplingSpot(level, saplingState, p2)
                                && isSaplingSpot(level, saplingState, p3) && isSaplingSpot(level, saplingState, p4)
                                && distance <= 400.0D && distance < bestDistance) {
                            bestDistance = distance;
                            best = p;
                        }
                    } else if (isSaplingSpot(level, saplingState, p) && distance <= 400.0D
                            && distance < bestDistance) {
                        bestDistance = distance;
                        best = p;
                    }
                }
            }
        }
        return best;
    }

    private boolean isSaplingSpot(ServerLevel level, BlockState saplingState, BlockPos pos) {
        if (!level.getBlockState(pos).isAir()) {
            return false;
        }
        return saplingState.canSurvive(level, pos);
    }

    // ---------------------------------------------------------------------
    // Minero
    // ---------------------------------------------------------------------

    private void tickMiner(ServerLevel level, Player owner) {
        if (cooldown > 0 || wisp.getMainHandItem().isEmpty()) {
            return;
        }
        if (mineCenter == null && !chooseMineSpiral(level, owner)) {
            scanCooldown = 10;
            followOwnerWhileIdle(owner);
            return;
        }
        BlockPos step = spiralStepPos();
        if (step.getY() < owner.blockPosition().getY() - 12 || !withinSafeRange(owner, step)) {
            resetMine(owner);
            return;
        }
        BlockPos target = minePhase == 0 ? step.above() : step;
        BlockState state = level.getBlockState(target);
        if (minePhase == 0 && (state.isAir() || state.canBeReplaced())) {
            if (!state.isAir()) {
                if (!state.getFluidState().isEmpty()) {
                    resetMine(owner);
                    return;
                }
                // Hierba alta/flores en la cabecera del escalón: se limpian sin drop ni desgaste.
                level.destroyBlock(target, false, wisp);
            }
            minePhase = 1;
            return;
        }
        if (state.isAir()) {
            if (minePhase == 1) {
                descendInto(level, step);
                advanceMineStep();
            } else {
                minePhase = 1;
            }
            return;
        }
        if (isOre(state)) {
            if (!wisp.getMainHandItem().isCorrectToolForDrops(state)) {
                resetMine(owner);
                return;
            }
        } else if (!isMineableRock(state) || state.hasBlockEntity() || !state.getFluidState().isEmpty()
                || !level.getFluidState(target.above()).isEmpty()) {
            resetMine(owner);
            return;
        }
        int reached = approach(owner, target, INTERACT_DISTANCE_SQ);
        if (reached != 0) {
            return;
        }
        // Todos los bloques usan el loot real de la herramienta: piedra -> cobblestone, menas -> su drop.
        List<ItemStack> drops = breakBlock(target, owner, true);
        collectDrops(drops, owner, target);
        if (minePhase == 0) {
            minePhase = 1;
        } else {
            // El wisp ocupa el escalón recién excavado; la columna central queda intacta y el
            // siguiente escalón está a un bloque horizontal y uno abajo.
            descendInto(level, step);
            advanceMineStep();
        }
        cooldown = WORK_ACTION_TICKS;
    }

    private void advanceMineStep() {
        mineStep++;
        minePhase = 0;
    }

    private void clearMineState() {
        mineCenter = null;
        mineStartY = 0;
        mineRingStart = 0;
        mineStep = 0;
        minePhase = 0;
    }

    private BlockPos spiralStepPos() {
        int idx = Math.floorMod(mineRingStart + mineStep, SPIRAL_DX.length);
        return new BlockPos(mineCenter.getX() + SPIRAL_DX[idx], mineStartY - mineStep,
                mineCenter.getZ() + SPIRAL_DZ[idx]);
    }

    private void descendInto(ServerLevel level, BlockPos dug) {
        if (!level.getBlockState(dug).isAir()) {
            return;
        }
        if (wisp.distanceToSqr(Vec3.atCenterOf(dug)) > 64.0D) {
            return;
        }
        wisp.getNavigation().stop();
        wisp.moveTo(dug.getX() + 0.5D, dug.getY(), dug.getZ() + 0.5D,
                wisp.getYRot(), wisp.getXRot());
        navTarget = null;
        navStallTicks = 0;
    }

    /** Elige un centro 3x3 con columna central intacta y un anillo de 8 bloques sólidos arriba. */
    private boolean chooseMineSpiral(ServerLevel level, Player owner) {
        BlockPos origin = owner.blockPosition();
        int startY = origin.getY() - 1;
        for (int attempt = 0; attempt < 24; attempt++) {
            Direction dir = Direction.Plane.HORIZONTAL.getRandomDirection(wisp.getRandom());
            int dist = 2 + wisp.getRandom().nextInt(2);
            int cx = origin.getX() + dir.getStepX() * dist;
            int cz = origin.getZ() + dir.getStepZ() * dist;
            BlockPos center = new BlockPos(cx, startY, cz);
            if (!withinSafeRange(owner, center)) {
                continue;
            }
            BlockState centerState = level.getBlockState(center);
            if (centerState.isAir() || !centerState.getFluidState().isEmpty() || centerState.hasBlockEntity()) {
                continue;
            }
            boolean valid = true;
            for (int i = 0; i < SPIRAL_DX.length; i++) {
                BlockPos top = new BlockPos(cx + SPIRAL_DX[i], startY, cz + SPIRAL_DZ[i]);
                BlockState topState = level.getBlockState(top);
                if (topState.isAir() || !topState.getFluidState().isEmpty() || topState.hasBlockEntity()
                        || !(isMineableRock(topState) || isOre(topState))
                        || (isOre(topState) && !wisp.getMainHandItem().isCorrectToolForDrops(topState))) {
                    valid = false;
                    break;
                }
            }
            if (!valid) {
                continue;
            }
            // Empezar por el bloque del anillo más cercano al dueño para que la entrada sea cómoda.
            int ringStart = 0;
            double best = Double.MAX_VALUE;
            BlockPos ownerFeet = owner.blockPosition();
            for (int i = 0; i < SPIRAL_DX.length; i++) {
                double d = ownerFeet.distSqr(new BlockPos(cx + SPIRAL_DX[i], startY + 1, cz + SPIRAL_DZ[i]));
                if (d < best) {
                    best = d;
                    ringStart = i;
                }
            }
            mineCenter = center;
            mineStartY = startY;
            mineRingStart = ringStart;
            mineStep = 0;
            minePhase = 0;
            mineRetries = 0;
            return true;
        }
        return false;
    }

    private void resetMine(Player owner) {
        mineRetries++;
        clearMineState();
        if (mineRetries > 8) {
            mineRetries = 0;
            scanCooldown = 20;
            followOwnerWhileIdle(owner);
        } else if (!chooseMineSpiral(serverLevel(), owner)) {
            followOwnerWhileIdle(owner);
        }
        cooldown = WORK_ACTION_TICKS;
    }

    // ---------------------------------------------------------------------
    // Combate a melee (espada) y TNT
    // ---------------------------------------------------------------------

    /** Enemigo más cercano: primero los voladores dentro del radio; si no, el más cercano a pie. */
    private LivingEntity findCombatTarget(ServerLevel level) {
        LivingEntity bestFlying = null;
        LivingEntity bestGround = null;
        double bestFlyingDist = Double.MAX_VALUE;
        double bestGroundDist = Double.MAX_VALUE;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
                wisp.getBoundingBox().inflate(COMBAT_SEARCH_RADIUS),
                e -> e instanceof Enemy && e.isAlive() && !e.isSpectator()
                        && e != wisp && !wisp.isAlliedTo(e) && !(e instanceof Player))) {
            double d = wisp.distanceToSqr(e);
            if (isFlyingThreat(e)) {
                if (d < bestFlyingDist) {
                    bestFlyingDist = d;
                    bestFlying = e;
                }
            } else if (d < bestGroundDist) {
                bestGroundDist = d;
                bestGround = e;
            }
        }
        return bestFlying != null ? bestFlying : bestGround;
    }

    private boolean isFlyingThreat(Entity e) {
        return e instanceof FlyingMob || e instanceof Vex || e instanceof Phantom || e instanceof Ghast
                || e instanceof EnderDragon;
    }

    private double swordAttackDamage(ItemStack weapon) {
        ItemAttributeModifiers modifiers = weapon.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS,
                ItemAttributeModifiers.EMPTY);
        return modifiers.compute(wisp.getAttributeValue(Attributes.ATTACK_DAMAGE), EquipmentSlot.MAINHAND);
    }

    private void tickSword(ServerLevel level, Player owner) {
        if (cooldown > 0 || wisp.getMainHandItem().isEmpty()) {
            return;
        }
        LivingEntity target = findCombatTarget(level);
        if (target == null) {
            scanCooldown = 10;
            followOwnerWhileIdle(owner);
            return;
        }
        if (wisp.distanceToSqr(target) > COMBAT_REACH_SQ) {
            int reached = approach(owner, target.blockPosition(), COMBAT_REACH_SQ);
            if (reached != 0 || wisp.distanceToSqr(target) > 9.0D) {
                return;
            }
        }
        ItemStack weapon = wisp.getMainHandItem();
        if (!weapon.is(ItemTags.SWORDS)) {
            return;
        }
        wisp.getLookControl().setLookAt(target, 30.0F, 30.0F);
        boolean hurt = target.hurt(level.damageSources().mobAttack(wisp), (float) swordAttackDamage(weapon));
        if (hurt) {
            target.setLastHurtByMob(wisp);
            wisp.setLastHurtMob(target);
        }
        wisp.swing(InteractionHand.MAIN_HAND);
        level.playSound(null, wisp.getX(), wisp.getY(), wisp.getZ(), SoundEvents.PLAYER_ATTACK_STRONG,
                SoundSource.HOSTILE, 1.0F, 0.9F + wisp.getRandom().nextFloat() * 0.2F);
        if (weapon.isDamageableItem()) {
            weapon.hurtAndBreak(1, wisp, EquipmentSlot.MAINHAND);
        }
        cooldown = WORK_ACTION_TICKS;
    }

    private void tickTnt(ServerLevel level, Player owner) {
        if (cooldown > 0 || wisp.getMainHandItem().isEmpty()) {
            return;
        }
        LivingEntity target = findCombatTarget(level);
        if (target == null) {
            scanCooldown = 10;
            followOwnerWhileIdle(owner);
            return;
        }
        if (wisp.distanceToSqr(target) > TNT_TRIGGER_DISTANCE_SQ) {
            int reached = approach(owner, target.blockPosition(), COMBAT_REACH_SQ);
            if (reached != 0 || wisp.distanceToSqr(target) > TNT_TRIGGER_DISTANCE_SQ) {
                return;
            }
        }
        ItemStack tnt = wisp.getMainHandItem();
        if (!tnt.is(Items.TNT)) {
            return;
        }
        wisp.getLookControl().setLookAt(target, 30.0F, 30.0F);
        tnt.shrink(1);
        PrimedTnt primed = new PrimedTnt(level, target.getX(), target.getY(), target.getZ(), wisp);
        primed.setFuse(0);
        level.addFreshEntity(primed);
        level.playSound(null, wisp.getX(), wisp.getY(), wisp.getZ(), SoundEvents.TNT_PRIMED,
                SoundSource.NEUTRAL, 1.0F, 1.0F);
        cooldown = WORK_ACTION_TICKS;
    }

    private boolean withinSafeRange(Player owner, BlockPos pos) {
        return Vec3.atCenterOf(pos).distanceToSqr(owner.position()) <= MAX_WORK_DISTANCE_SQ;
    }

    private boolean isOre(BlockState state) {
        return state.is(BlockTags.COAL_ORES) || state.is(BlockTags.IRON_ORES)
                || state.is(BlockTags.GOLD_ORES) || state.is(BlockTags.DIAMOND_ORES)
                || state.is(BlockTags.REDSTONE_ORES) || state.is(BlockTags.LAPIS_ORES)
                || state.is(BlockTags.EMERALD_ORES) || state.is(BlockTags.COPPER_ORES)
                || state.is(Blocks.NETHER_QUARTZ_ORE) || state.is(Blocks.NETHER_GOLD_ORE)
                || state.is(Blocks.ANCIENT_DEBRIS);
    }

    private boolean isMineableRock(BlockState state) {
        return state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.STONE_ORE_REPLACEABLES)
                || state.is(BlockTags.DEEPSLATE_ORE_REPLACEABLES) || state.is(BlockTags.BASE_STONE_NETHER)
                || state.is(BlockTags.DIRT) || state.is(BlockTags.SAND)
                || state.is(Blocks.GRAVEL) || state.is(Blocks.TUFF) || state.is(Blocks.CALCITE)
                || state.is(Blocks.NETHERRACK) || state.is(Blocks.END_STONE);
    }

    // ---------------------------------------------------------------------
    // Granjero
    // ---------------------------------------------------------------------

    private void tickFarmer(ServerLevel level, Player owner) {
        if (cooldown > 0) {
            return;
        }
        BlockPos mature = findMatureCrop(level, owner);
        if (mature != null) {
            if (approach(owner, mature, INTERACT_DISTANCE_SQ) != 0) {
                return;
            }
            harvestCrop(level, owner, mature);
                cooldown = WORK_ACTION_TICKS;
            return;
        }
        if (tryPlantSeed(level, owner)) {
            return;
        }
        if (tryConvertFertile(level, owner)) {
            return;
        }
        if (tryTakeSeed(level, owner)) {
            return;
        }
        scanCooldown = 8;
        followOwnerWhileIdle(owner);
    }

    private BlockPos findMatureCrop(ServerLevel level, Player owner) {
        BlockPos center = owner.blockPosition();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int dx = -WORK_RADIUS; dx <= WORK_RADIUS; dx++) {
            for (int dy = -3; dy <= 3; dy++) {
                for (int dz = -WORK_RADIUS; dz <= WORK_RADIUS; dz++) {
                    BlockPos p = center.offset(dx, dy, dz);
                    BlockState state = level.getBlockState(p);
                    if (!isMatureHarvestable(state) || isBlocked(p)) {
                        continue;
                    }
                    double d = p.distSqr(center);
                    if (d < bestDistance) {
                        bestDistance = d;
                        best = p;
                    }
                }
            }
        }
        return best;
    }

    private boolean isMatureHarvestable(BlockState state) {
        Block block = state.getBlock();
        // El cultivo de antorcha usa AGE_1 (0..1); su getMaxAge() vanilla devuelve 2, así que
        // isMaxAge() nunca sería true. Se considera maduro en su única etapa final (age 1).
        if (state.is(Blocks.TORCHFLOWER_CROP)) {
            return state.getValue(net.minecraft.world.level.block.TorchflowerCropBlock.AGE) >= 1;
        }
        if (block instanceof CropBlock crop) {
            return crop.isMaxAge(state);
        }
        if (state.is(Blocks.PITCHER_CROP)) {
            return state.getValue(PitcherCropBlock.HALF) == DoubleBlockHalf.LOWER
                    && state.getValue(PitcherCropBlock.AGE) >= PitcherCropBlock.MAX_AGE;
        }
        if (state.is(Blocks.COCOA)) {
            return state.getValue(CocoaBlock.AGE) >= 2;
        }
        if (state.is(Blocks.NETHER_WART)) {
            return state.getValue(NetherWartBlock.AGE) >= 3;
        }
        if (state.is(Blocks.SWEET_BERRY_BUSH)) {
            return state.getValue(SweetBerryBushBlock.AGE) >= 3;
        }
        if (state.is(Blocks.MELON) || state.is(Blocks.PUMPKIN)) {
            return true;
        }
        return false;
    }

    private Item seedForCrop(BlockState state) {
        Block block = state.getBlock();
        if (block == Blocks.WHEAT) return Items.WHEAT_SEEDS;
        if (block == Blocks.CARROTS) return Items.CARROT;
        if (block == Blocks.POTATOES) return Items.POTATO;
        if (block == Blocks.BEETROOTS) return Items.BEETROOT_SEEDS;
        if (block == Blocks.TORCHFLOWER_CROP) return Items.TORCHFLOWER_SEEDS;
        if (block == Blocks.PITCHER_CROP) return Items.PITCHER_POD;
        if (block == Blocks.COCOA) return Items.COCOA_BEANS;
        if (block == Blocks.NETHER_WART) return Items.NETHER_WART;
        return null;
    }

    private void harvestCrop(ServerLevel level, Player owner, BlockPos pos) {
        BlockState original = level.getBlockState(pos);
        if (original.is(Blocks.SWEET_BERRY_BUSH)) {
            int count = 2 + wisp.getRandom().nextInt(2);
            level.setBlock(pos, original.setValue(SweetBerryBushBlock.AGE, 1), 3);
            collectDrops(List.of(new ItemStack(Items.SWEET_BERRIES, count)), owner, pos);
            damageTool();
            return;
        }
        Item seedItem = seedForCrop(original);
        if (seedItem != null && isSeedHarvestRequired(original)
                && wisp.countWorkerItem(seedItem) == 0 && !dropsGuaranteeSeed(original)) {
            return;
        }
        boolean upperHalf = original.is(Blocks.PITCHER_CROP);
        List<ItemStack> drops = new ArrayList<>(breakBlock(pos, owner, true));
        if (upperHalf && level.getBlockState(pos.above()).is(Blocks.PITCHER_CROP)) {
            drops.addAll(breakBlock(pos.above(), owner, false));
        }
        collectDrops(drops, owner, pos);
        if (seedItem != null) {
            ItemStack seed = wisp.takeWorkerItem(seedItem, 1);
            if (!seed.isEmpty()) {
                BlockState replant;
                if (original.is(Blocks.COCOA)) {
                    replant = original.setValue(CocoaBlock.AGE, 0);
                } else if (original.is(Blocks.PITCHER_CROP)) {
                    replant = Blocks.PITCHER_CROP.defaultBlockState();
                    if (replant.hasProperty(PitcherCropBlock.HALF)) {
                        replant = replant.setValue(PitcherCropBlock.HALF, DoubleBlockHalf.LOWER);
                    }
                } else if (original.is(Blocks.NETHER_WART)) {
                    replant = Blocks.NETHER_WART.defaultBlockState();
                } else if (seed.getItem() instanceof BlockItem blockItem) {
                    replant = blockItem.getBlock().defaultBlockState();
                } else {
                    replant = null;
                }
                if (replant != null && level.getBlockState(pos).isAir()) {
                    level.setBlock(pos, replant, 3);
                    if (original.is(Blocks.PITCHER_CROP) && replant.hasProperty(PitcherCropBlock.HALF)) {
                        BlockPos upper = pos.above();
                        if (level.getBlockState(upper).isAir()) {
                            level.setBlock(upper, replant.setValue(PitcherCropBlock.HALF, DoubleBlockHalf.UPPER), 3);
                        }
                    }
                }
            }
        }
    }

    private boolean isSeedHarvestRequired(BlockState state) {
        return !(state.is(Blocks.CARROTS) || state.is(Blocks.POTATOES) || state.is(Blocks.NETHER_WART)
                || state.is(Blocks.COCOA) || state.is(Blocks.TORCHFLOWER_CROP) || state.is(Blocks.PITCHER_CROP));
    }

    private boolean dropsGuaranteeSeed(BlockState state) {
        return state.is(Blocks.WHEAT) || state.is(Blocks.BEETROOTS);
    }

    // ---------------------------------------------------------------------
    // Siembra, semillas del suelo/cofres y conversión de tierra
    // ---------------------------------------------------------------------

    private boolean tryPlantSeed(ServerLevel level, Player owner) {
        for (int i = 0; i < wisp.getWorkerInventory().size(); i++) {
            ItemStack stack = wisp.getWorkerInventory().get(i);
            if (stack.isEmpty() || !isSeed(stack) || !(stack.getItem() instanceof BlockItem blockItem)) {
                continue;
            }
            BlockPos spot = findPlantSpot(level, owner, stack.getItem());
            if (spot == null) {
                continue;
            }
            if (approach(owner, spot, INTERACT_DISTANCE_SQ) != 0) {
                return true;
            }
            BlockState state = placementForSeed(level, spot, stack.getItem());
            if (state == null) {
                continue;
            }
            if (level.setBlock(spot, state, 3)) {
                stack.shrink(1);
                cooldown = WORK_ACTION_TICKS;
                return true;
            }
        }
        return false;
    }

    private BlockPos findPlantSpot(ServerLevel level, Player owner, Item seedItem) {
        BlockPos center = owner.blockPosition();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int dx = -WORK_RADIUS; dx <= WORK_RADIUS; dx++) {
            for (int dz = -WORK_RADIUS; dz <= WORK_RADIUS; dz++) {
                for (int dy = -2; dy <= 2; dy++) {
                    BlockPos p = center.offset(dx, dy, dz);
                    if (!level.getBlockState(p).isAir() || isBlocked(p)) {
                        continue;
                    }
                    if (placementForSeed(level, p, seedItem) != null) {
                        double distance = wisp.distanceToSqr(Vec3.atCenterOf(p));
                        if (distance < bestDistance) {
                            bestDistance = distance;
                            best = p;
                        }
                    }
                }
            }
        }
        return best;
    }

    private BlockState placementForSeed(ServerLevel level, BlockPos pos, Item seedItem) {
        if (!(seedItem instanceof BlockItem blockItem)) {
            return null;
        }
        Block block = blockItem.getBlock();
        BlockState base = block.defaultBlockState();
        if (level.getBlockState(pos).isAir() == false) {
            return null;
        }
        if (block == Blocks.COCOA) {
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos log = pos.relative(dir);
                if (level.getBlockState(log).is(BlockTags.JUNGLE_LOGS)) {
                    BlockState cocoa = base.setValue(CocoaBlock.FACING, dir);
                    if (cocoa.canSurvive(level, pos)) {
                        return cocoa;
                    }
                }
            }
            return null;
        }
        if (block instanceof CropBlock || block == Blocks.MELON_STEM || block == Blocks.PUMPKIN_STEM
                || block == Blocks.TORCHFLOWER_CROP || block == Blocks.PITCHER_CROP) {
            BlockState soil = level.getBlockState(pos.below());
            if (!soil.is(Blocks.FARMLAND) || soil.getValue(FarmBlock.MOISTURE) <= 0) {
                return null;
            }
        }
        if (block == Blocks.PITCHER_CROP && !level.getBlockState(pos.above()).isAir()) {
            return null;
        }
        if (block instanceof CropBlock || block == Blocks.MELON_STEM || block == Blocks.PUMPKIN_STEM
                || block == Blocks.TORCHFLOWER_CROP || block == Blocks.PITCHER_CROP
                || block == Blocks.NETHER_WART || block == Blocks.SWEET_BERRY_BUSH) {
            return base.canSurvive(level, pos) ? base : null;
        }
        return null;
    }

    private boolean tryTakeSeed(ServerLevel level, Player owner) {
        BlockPos center = wisp.blockPosition();
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class,
                wisp.getBoundingBox().inflate(WORK_RADIUS), e -> isSeed(e.getItem()))) {
            ItemStack original = item.getItem();
            int before = original.getCount();
            ItemStack copy = original.copy();
            wisp.storeWorkerItem(copy);
            int moved = before - copy.getCount();
            if (moved > 0) {
                original.shrink(moved);
                if (original.isEmpty()) {
                    item.discard();
                } else {
                    item.setItem(original);
                }
                return true;
            }
        }
        BlockPos ownerPos = owner.blockPosition();
        for (BlockPos p : BlockPos.betweenClosed(ownerPos.offset(-SEED_SOURCE_RADIUS, -3, -SEED_SOURCE_RADIUS),
                ownerPos.offset(SEED_SOURCE_RADIUS, 3, SEED_SOURCE_RADIUS))) {
            BlockEntity be = level.getBlockEntity(p);
            if (!(be instanceof ChestBlockEntity) && !(be instanceof BarrelBlockEntity)) {
                continue;
            }
            if (be instanceof RandomizableContainerBlockEntity r && r.getLootTable() != null) {
                continue;
            }
            Container container = (Container) be;
            for (int i = 0; i < container.getContainerSize(); i++) {
                ItemStack stack = container.getItem(i);
                if (!stack.isEmpty() && isSeed(stack)) {
                    int before = stack.getCount();
                    ItemStack copy = stack.copy();
                    wisp.storeWorkerItem(copy);
                    int moved = before - copy.getCount();
                    if (moved > 0) {
                        stack.shrink(moved);
                        container.setItem(i, stack.isEmpty() ? ItemStack.EMPTY : stack);
                        container.setChanged();
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean tryConvertFertile(ServerLevel level, Player owner) {
        BlockPos center = owner.blockPosition();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int dx = -WORK_RADIUS; dx <= WORK_RADIUS; dx++) {
            for (int dz = -WORK_RADIUS; dz <= WORK_RADIUS; dz++) {
                for (int dy = -2; dy <= 2; dy++) {
                    BlockPos p = center.offset(dx, dy, dz);
                    if (isBlocked(p) || !FarmlandFertilityPolicy.canFertilize(level, p, false)) {
                        continue;
                    }
                    double distance = wisp.distanceToSqr(Vec3.atCenterOf(p));
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        best = p;
                    }
                }
            }
        }
        if (best == null) {
            return false;
        }
        if (approach(owner, best, INTERACT_DISTANCE_SQ) != 0) {
            return true;
        }
        if (FarmlandFertilityPolicy.fertilize(level, best, false)) {
            cooldown = WORK_ACTION_TICKS;
            damageTool();
        }
        return true;
    }
}
