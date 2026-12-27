package com.chipoodle.devilrpg.blockentity;

import net.minecraft.core.Holder;
import com.chipoodle.devilrpg.block.BloomingSanctuaryBlock;
import com.chipoodle.devilrpg.block.FarmlandFertilityPolicy;
import com.chipoodle.devilrpg.capability.IGenericCapability;
import com.chipoodle.devilrpg.capability.mana.PlayerManaCapability;
import com.chipoodle.devilrpg.capability.mana.PlayerManaCapabilityInterface;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapability;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapabilityInterface;
import com.chipoodle.devilrpg.init.ModBlocks;
import com.chipoodle.devilrpg.init.ModEntityBlocks;
import com.chipoodle.devilrpg.util.IRenderUtilities;
import com.chipoodle.devilrpg.util.SkillEnum;
import com.chipoodle.devilrpg.util.TargetUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import static com.chipoodle.devilrpg.block.BloomingSanctuaryBlock.DECAY_STAGE;
import static com.chipoodle.devilrpg.block.BloomingSanctuaryBlock.DIRECTIONS;
import static com.chipoodle.devilrpg.block.BloomingSanctuaryBlock.IS_TOP;
import static com.chipoodle.devilrpg.block.BloomingSanctuaryBlock.LEVEL;

public class BloomingSanctuaryBlockEntity extends BlockEntity {

    public static final int TICK_FACTOR = 20; // 20 ticks = 1 segundo
    public static final int MANA_TO_ADD = -1;
    private static final int REGENERATION_DURATION = 25; // 1.25 segundos (25 ticks)
    private static final int EFFECT_RADIUS = 5; // Radio de efecto
    private static final double BONE_MEAL_CHANCE = 0.50; // 50% de probabilidad por tick


    private Player owner;
    private Long timeOfCreation = null;
    private Long realTimeOfCreation = null;
    private boolean directionChanged = false;
    private UUID ownerUUID;
    private PlayerManaCapabilityInterface manaCapability;
    private AABB effectArea;
    private PlayerSkillCapabilityInterface skillCap;
    private int florasVigorPoints = 0;

    public BloomingSanctuaryBlockEntity(BlockPos pos, BlockState state) {
        super(ModEntityBlocks.BLOOMING_SANCTUARY_ENTITY_BLOCK.get(), pos, state);
    }

    public void tick(@NotNull BlockState state, @NotNull ServerLevel world, @NotNull BlockPos currentBlockPos, @NotNull RandomSource randomSource) {
        long currentTime = world.getGameTime();
        long currentRealTime = System.currentTimeMillis();
        if (timeOfCreation == null) {
            timeOfCreation = currentTime;
            realTimeOfCreation = currentRealTime;
        } else if (realTimeOfCreation == null) {
            realTimeOfCreation = PlantLifetimePolicy.baselineRealCreation(currentTime, timeOfCreation, currentRealTime);
        }

        if (owner == null && ownerUUID != null) {
            owner = world.getPlayerByUUID(ownerUUID);
        }

        if (owner == null) {
            destroyBlock(world, currentBlockPos);
            return;
        }

        if (manaCapability == null) {
            manaCapability = IGenericCapability.getUnwrappedPlayerCapability(owner, PlayerManaCapability.INSTANCE);
        }

        if (skillCap == null) {
            skillCap = IGenericCapability.getUnwrappedPlayerCapability(owner, PlayerSkillCapability.INSTANCE);
        }
        // Leer el pasivo en cada tick: si el jugador desbloquea Flora's Vigor después de colocar
        // el santuario, sus santuarios ya existentes deben empezar a fertilizar (no quedar en 0).
        if (skillCap != null) {
            florasVigorPoints = skillCap.getSkillsPoints(SkillEnum.FLORAS_VIGOR);
        }

        if (!owner.isCreative()) {
            manaCapability.addMana(MANA_TO_ADD, owner); // Gasto de mana por tick
            if (manaCapability.getMana() == 0) {
                destroyBlock(world, currentBlockPos);
                return;
            }
        }

        int skillLevel = state.getValue(LEVEL);
        int currentDecay = state.getValue(DECAY_STAGE);
        boolean isTop = state.getValue(IS_TOP);
        int duration = skillLevel * TICK_FACTOR + 40;
        long elapsedTicks = PlantLifetimePolicy.elapsedTicks(currentTime, timeOfCreation, currentRealTime, realTimeOfCreation);
        int newDecayStage = PlantLifetimePolicy.decayStage(elapsedTicks, duration);
        int radius = (int) (EFFECT_RADIUS + skillLevel * 0.25);
        int effectAmplifier = (int) (skillLevel * 0.11);

        if (newDecayStage != currentDecay && newDecayStage <= 3) {
            state = state.setValue(DECAY_STAGE, newDecayStage);
            world.setBlockAndUpdate(currentBlockPos, state);
        }

        if (!directionChanged) {
            state = setNewDirection(state, world, currentBlockPos);
            directionChanged = true;
        }

        if (!isTop) {
            applyRegenerationEffect(owner, radius, effectAmplifier);
            if (florasVigorPoints != 0)
                applyBoneMealEffect(world, currentBlockPos, radius, randomSource, florasVigorPoints);
            IRenderUtilities.renderEffectArea(world, currentBlockPos, radius, ParticleTypes.HAPPY_VILLAGER);
        }

        BlockPos below = currentBlockPos.below();
        if (isTop && !world.getBlockState(below).getBlock().equals(ModBlocks.BLOOMING_SANCTUARY_BLOCK.get())) {
            destroyBlock(world, currentBlockPos);
        }

        if (PlantLifetimePolicy.expired(elapsedTicks, duration) || ownerUUID == null) {
            destroyBlock(world, currentBlockPos);
        }
    }

    /**
     * Aplica una oportunidad de Flora's Vigor a una columna horizontal.
     *
     * Se inspeccionan las cinco alturas del aura antes de elegir el objetivo. Elegir una sola altura
     * al azar hacía que una parcela plana desperdiciara la mayoría de oportunidades: solo la capa
     * del cultivo y la del suelo bajo él podían alcanzarlo.
     */
    private void applyBoneMealEffect(@NotNull ServerLevel world, @NotNull BlockPos centerPos, int radius, @NotNull RandomSource random, int florasVigorPoints) {
        if (random.nextDouble() < BONE_MEAL_CHANCE + (florasVigorPoints * 0.166666667D)) {
            // Se conserva exactamente el rango horizontal histórico [-radius, radius-1].
            int dx;
            int dz;
            do {
                dx = random.nextInt(radius * 2) - radius;
                dz = random.nextInt(radius * 2) - radius;
            } while (dx == 0 && dz == 0);

            // Priorizar cultivos y plantas válidos en cualquiera de las cinco alturas del aura.
            // Así una parcela plana no desperdicia tres de cada cinco selecciones verticales.
            List<BlockPos> cropTargets = new ArrayList<>(5);
            for (int dy = -2; dy <= 2; dy++) {
                BlockPos soilPos = centerPos.offset(dx, dy, dz);
                BlockPos cropPos = soilPos.above();
                if (isBonemealableTarget(world, cropPos)) {
                    cropTargets.add(cropPos);
                }
            }
            if (!cropTargets.isEmpty()) {
                BlockPos cropPos = cropTargets.get(random.nextInt(cropTargets.size()));
                if (tryBonemeal(world, cropPos)) {
                    spendExtraMana();
                    return;
                }
            }

            // Si no hay un cultivo que pueda crecer, preparar suelo vacío o hidratar farmland seco
            // bajo una planta, conservando las reglas compartidas de fertilidad.
            List<BlockPos> fertilityTargets = new ArrayList<>(5);
            List<BlockPos> soilBonemealTargets = new ArrayList<>(5);
            for (int dy = -2; dy <= 2; dy++) {
                BlockPos soilPos = centerPos.offset(dx, dy, dz);
                if (FarmlandFertilityPolicy.canFertilize(world, soilPos, true)) {
                    fertilityTargets.add(soilPos);
                }
                if (isBonemealableTarget(world, soilPos)) {
                    soilBonemealTargets.add(soilPos);
                }
            }

            if (!fertilityTargets.isEmpty()) {
                BlockPos soilPos = fertilityTargets.get(random.nextInt(fertilityTargets.size()));
                if (FarmlandFertilityPolicy.fertilize(world, soilPos, true)) {
                    world.levelEvent(2005, soilPos, 0);
                    spendExtraMana();
                    return;
                }
            }

            // Comportamiento original: bonemeal directo al bloque de suelo (p. ej. pasto).
            if (!soilBonemealTargets.isEmpty()) {
                BlockPos soilPos = soilBonemealTargets.get(random.nextInt(soilBonemealTargets.size()));
                if (tryBonemeal(world, soilPos)) {
                    spendExtraMana();
                }
            }
        }
    }

    private boolean isBonemealableTarget(ServerLevel world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        return state.getBlock() instanceof BonemealableBlock bonemealableBlock
                && bonemealableBlock.isValidBonemealTarget(world, pos, state);
    }
    /** El maná extra por aplicación de Flora's Vigor tampoco se cobra en creativo. */
    private void spendExtraMana() {
        if (owner != null && !owner.isCreative() && manaCapability != null) {
            manaCapability.addMana(MANA_TO_ADD, owner);
        }
    }

    private boolean tryBonemeal(ServerLevel world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof BonemealableBlock bonemealableBlock
                && bonemealableBlock.isValidBonemealTarget(world, pos, state)) {
            BoneMealItem.applyBonemeal(new ItemStack(Items.BONE_MEAL), world, pos, owner);
            world.levelEvent(2005, pos, 0);
            return true;
        }
        return false;
    }

    private BlockState setNewDirection(@NotNull BlockState state, @NotNull ServerLevel world, @NotNull BlockPos pos) {
        Direction currentDirection = state.getValue(DIRECTIONS);
        Direction newDirection = switch (currentDirection) {
            case UP -> Direction.EAST;
            case DOWN -> Direction.WEST;
            case EAST -> Direction.UP;
            case WEST -> Direction.DOWN;
            case NORTH -> Direction.NORTH;
            case SOUTH -> Direction.SOUTH;
        };
        state = state.setValue(BloomingSanctuaryBlock.BLOOMING_SANCTUARY_FACING, newDirection);
        world.setBlockAndUpdate(pos, state);
        return state;
    }

    private void applyRegenerationEffect(Player owner, int radius, int effectAmplifier) {
        if (effectArea == null) {
            double posX = this.getBlockPos().getX();
            double posY = this.getBlockPos().getY();
            double posZ = this.getBlockPos().getZ();
            effectArea = new AABB(posX, posY, posZ, posX + 1, posY + 1, posZ + 1)
                    .inflate(radius).expandTowards(0.0D, Objects.requireNonNull(this.level).getHeight(), 0.0D);
        }

        List<LivingEntity> entities = TargetUtils.getAlliesListWithinAABBRangeIncludingOwner(effectArea, owner);
        applyEffectToEntities(MobEffects.REGENERATION, effectAmplifier, entities);
    }

    private void applyEffectToEntities(Holder<MobEffect> effect, int amplifier, List<LivingEntity> entities) {
        for (LivingEntity entity : entities) {
            MobEffectInstance effectInstance = new MobEffectInstance(effect, REGENERATION_DURATION, amplifier, true, true);
            MobEffectInstance activeEffect = entity.getEffect(effect);
            if (activeEffect == null || effectInstance.getAmplifier() > activeEffect.getAmplifier()) {
                entity.addEffect(effectInstance);
            } else {
                activeEffect.update(effectInstance);
            }
        }
    }

    private void destroyBlock(ServerLevel world, BlockPos pos) {
        world.destroyBlock(pos, true); // Destruye el bloque y suelta los ítems
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (timeOfCreation != null) {
            tag.putLong(PlantLifetimePolicy.NBT_GAME_TIME, timeOfCreation);
        }
        if (realTimeOfCreation != null) {
            tag.putLong(PlantLifetimePolicy.NBT_REAL_TIME, realTimeOfCreation);
        }
        if (ownerUUID != null) {
            tag.putUUID("OwnerUUID", ownerUUID);
        }
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.timeOfCreation = tag.contains(PlantLifetimePolicy.NBT_GAME_TIME)
                ? tag.getLong(PlantLifetimePolicy.NBT_GAME_TIME) : null;
        this.realTimeOfCreation = tag.contains(PlantLifetimePolicy.NBT_REAL_TIME)
                ? tag.getLong(PlantLifetimePolicy.NBT_REAL_TIME) : null;
        this.ownerUUID = tag.hasUUID("OwnerUUID") ? tag.getUUID("OwnerUUID") : null;
        this.owner = null;
        this.manaCapability = null;
        this.skillCap = null;
    }

    public UUID getOwnerUUID() {
        return ownerUUID;
    }

    public void setOwnerUUID(UUID ownerUUID) {
        this.ownerUUID = ownerUUID;
        this.setChanged();
    }
}
