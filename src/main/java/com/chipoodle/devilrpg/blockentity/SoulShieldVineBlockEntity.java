package com.chipoodle.devilrpg.blockentity;

import com.chipoodle.devilrpg.block.SoulShieldVineBlock;
import com.chipoodle.devilrpg.init.ModEntityBlocks;
import com.chipoodle.devilrpg.skillsystem.skillinstance.SoulShieldVineShelterPolicy;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

import static com.chipoodle.devilrpg.block.SoulShieldVineBlock.DECAY_STAGE;
import static com.chipoodle.devilrpg.block.SoulShieldVineBlock.DIRECTIONS;

public class SoulShieldVineBlockEntity extends BlockEntity {

    public static final int TICK_FACTOR = 20;
    private Long timeOfCreation = null;
    private Long realTimeOfCreation = null;

    private boolean directionChanged = false;
    // Skill level is persisted in NBT rather than stored in the block state.
    private int skillLevel = 0;
    private boolean shelterLifetime = false;
    private UUID shelterInvocationId;
    private long shelterDurationTicks = 0L;

    public int getSkillLevel() {
        return skillLevel;
    }

    public void setSkillLevel(int skillLevel) {
        this.skillLevel = skillLevel;
        this.setChanged();
    }

    public boolean hasShelterLifetime() {
        return shelterLifetime;
    }

    public UUID getShelterInvocationId() {
        return shelterInvocationId;
    }

    public long getShelterDurationTicks() {
        return shelterDurationTicks;
    }

    public Long getTimeOfCreation() {
        return timeOfCreation;
    }

    public Long getRealTimeOfCreation() {
        return realTimeOfCreation;
    }

    /** Starts a normal dome at the same instant used by the player's matching cooldown. */
    public void setDomeLifetime(long gameCreation, long realCreation) {
        this.timeOfCreation = gameCreation;
        this.realTimeOfCreation = realCreation;
        this.setChanged();
    }

    /** Starts the extended shelter variant; the shelter is also used to suppress block drops. */
    public void setShelterLifetime(UUID invocationId, long gameCreation, long realCreation, long durationTicks) {
        this.shelterLifetime = true;
        this.shelterInvocationId = invocationId;
        this.timeOfCreation = gameCreation;
        this.realTimeOfCreation = realCreation;
        this.shelterDurationTicks = Math.max(1L, durationTicks);
        this.setChanged();
    }

    public SoulShieldVineBlockEntity(BlockPos pos, BlockState state) {
        super(ModEntityBlocks.SOUL_SHIELD_VINE_ENTITY_BLOCK.get(), pos, state);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("skillLevel", skillLevel);
        tag.putBoolean("shelterLifetime", shelterLifetime);
        if (shelterInvocationId != null) {
            tag.putUUID("shelterInvocationId", shelterInvocationId);
        }
        if (shelterLifetime) {
            tag.putLong("shelterDurationTicks", shelterDurationTicks);
        }
        if (timeOfCreation != null) {
            tag.putLong(PlantLifetimePolicy.NBT_GAME_TIME, timeOfCreation);
        }
        if (realTimeOfCreation != null) {
            tag.putLong(PlantLifetimePolicy.NBT_REAL_TIME, realTimeOfCreation);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.skillLevel = tag.getInt("skillLevel");
        this.shelterLifetime = tag.getBoolean("shelterLifetime");
        this.shelterInvocationId = tag.hasUUID("shelterInvocationId")
                ? tag.getUUID("shelterInvocationId") : null;
        this.shelterDurationTicks = tag.contains("shelterDurationTicks")
                ? Math.max(1L, tag.getLong("shelterDurationTicks")) : 0L;
        this.timeOfCreation = tag.contains(PlantLifetimePolicy.NBT_GAME_TIME)
                ? tag.getLong(PlantLifetimePolicy.NBT_GAME_TIME) : null;
        this.realTimeOfCreation = tag.contains(PlantLifetimePolicy.NBT_REAL_TIME)
                ? tag.getLong(PlantLifetimePolicy.NBT_REAL_TIME) : null;
    }

    public void tick(@NotNull BlockState state, @NotNull ServerLevel world,
                     @NotNull BlockPos currentBlockPos, @NotNull RandomSource randomSource) {
        long gameNow = world.getGameTime();
        long realNow = System.currentTimeMillis();
        if (timeOfCreation == null) {
            timeOfCreation = gameNow;
            realTimeOfCreation = realNow;
        } else if (realTimeOfCreation == null) {
            realTimeOfCreation = PlantLifetimePolicy.baselineRealCreation(
                    gameNow, timeOfCreation, realNow);
        }

        int currentDecay = state.getValue(DECAY_STAGE);
        Direction currentDirection = state.getValue(DIRECTIONS);

        // The normal dome uses the same formula as SoulShieldVineShelterPolicy.
        // VineShelter overrides it with the longer, persisted shelter duration.
        long duration = shelterLifetime ? Math.max(1L, shelterDurationTicks)
                : SoulShieldVineShelterPolicy.domeLifetimeTicks(skillLevel, false);

        long timeElapsed = PlantLifetimePolicy.elapsedTicks(
                gameNow, timeOfCreation, realNow, realTimeOfCreation);
        int newDecayStage = PlantLifetimePolicy.decayStage(timeElapsed, duration);

        if (newDecayStage != currentDecay && newDecayStage <= 3) {
            state = state.setValue(DECAY_STAGE, newDecayStage);
            world.setBlockAndUpdate(currentBlockPos, state);
        }

        if (!directionChanged) {
            this.setChanged();
            switch (currentDirection) {
                case UP -> state = state.setValue(SoulShieldVineBlock.SOULVINE_FACING, Direction.EAST);
                case DOWN -> state = state.setValue(SoulShieldVineBlock.SOULVINE_FACING, Direction.WEST);
                case EAST -> state = state.setValue(SoulShieldVineBlock.SOULVINE_FACING, Direction.UP);
                case WEST -> state = state.setValue(SoulShieldVineBlock.SOULVINE_FACING, Direction.DOWN);
                case NORTH -> state = state.setValue(SoulShieldVineBlock.SOULVINE_FACING, Direction.NORTH);
                case SOUTH -> state = state.setValue(SoulShieldVineBlock.SOULVINE_FACING, Direction.SOUTH);
            }
            world.setBlockAndUpdate(currentBlockPos, state);
            directionChanged = true;
        }

        // Cooldown and dome expiration share the exact same duration boundary.
        if (SoulShieldVineShelterPolicy.lifetimeExpired(timeElapsed, duration)) {
            world.destroyBlock(currentBlockPos, !shelterLifetime);
        }
    }
}
