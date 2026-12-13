package com.chipoodle.devilrpg.blockentity;

import com.chipoodle.devilrpg.block.SoulLichenBlock;
import com.chipoodle.devilrpg.init.ModEntityBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.jetbrains.annotations.NotNull;

import static com.chipoodle.devilrpg.block.SoulLichenBlock.*;

public class SoulLichenBlockEntity extends BlockEntity {

    public static final int TICK_FACTOR = 10;
    public static final int LICHEN_BLOCK_LEVEL_OFFSET = 3;

    private Long creationTime = null;
    private int childCount = 0;
    private int step = 0;
    private int nextStep = 0;
    private Direction spreadFace = Direction.DOWN;

    public SoulLichenBlockEntity(BlockPos pos, BlockState state) {
        super(ModEntityBlocks.SOUL_LICHEN_ENTITY_BLOCK.get(), pos, state);
    }

    public void setSpreadFace(Direction spreadFace) {
        this.spreadFace = spreadFace == null ? Direction.DOWN : spreadFace;
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("spreadFace", spreadFace.get3DDataValue());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.spreadFace = tag.contains("spreadFace")
                ? Direction.from3DDataValue(Math.floorMod(tag.getInt("spreadFace"), Direction.values().length))
                : Direction.DOWN;
    }

    public void tick(@NotNull BlockState currentBlockState, @NotNull ServerLevel serverLevel,
                     @NotNull BlockPos currentBlockPos, @NotNull RandomSource randomSource) {
        long currentGameTime = serverLevel.getGameTime();
        if (creationTime == null) {
            creationTime = currentGameTime;
        }

        int skillLevel = currentBlockState.hasProperty(SKILL_LEVEL) ? currentBlockState.getValue(SKILL_LEVEL) : 1;
        int durationInTicks = skillLevel * TICK_FACTOR + 60;
        long durationTime = creationTime + durationInTicks;
        long remainingTime = durationTime - currentGameTime;

        SoulLichenBlock block = (SoulLichenBlock) currentBlockState.getBlock();
        if (remainingTime <= 0 || block.getOwner() == null) {
            serverLevel.destroyBlock(currentBlockPos, true);
            return;
        }

        step = (int) Math.ceil((float) skillLevel / 4.0F);
        if (step != nextStep) {
            nextStep = step;
            long faceCount = currentBlockState.getProperties().stream()
                    .filter(prop -> !prop.equals(WATERLOGGED))
                    .filter(prop -> prop instanceof BooleanProperty)
                    .filter(prop -> Boolean.TRUE.equals(currentBlockState.getValue(prop)))
                    .count();

            if (childCount == 0 || (faceCount > 1 && childCount < faceCount)) {
                childCount++;
                block.spreadFromFaceTowardAllDirections(currentBlockState, serverLevel, currentBlockPos,
                        spreadFace, false, Math.round(skillLevel - LICHEN_BLOCK_LEVEL_OFFSET), 1);
            }
        }
    }
}

