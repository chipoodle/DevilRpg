package com.chipoodle.devilrpg.blockentity;

import com.chipoodle.devilrpg.block.SoulLichenBlock;
import com.chipoodle.devilrpg.init.ModEntityBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

import static com.chipoodle.devilrpg.block.SoulLichenBlock.SKILL_LEVEL;
import static com.chipoodle.devilrpg.block.SoulLichenBlock.WATERLOGGED;

public class SoulLichenBlockEntity extends BlockEntity {

    public static final int TICK_FACTOR = 10;
    public static final int LICHEN_BLOCK_LEVEL_OFFSET = 3;
    private static final String OWNER_UUID_TAG = "OwnerUUID";

    private Long creationTime = null;
    private Long realCreationTime = null;
    private int childCount = 0;
    private int step = 0;
    private int nextStep = 0;
    private Direction spreadFace = Direction.DOWN;
    @Nullable
    private UUID ownerUuid;

    public SoulLichenBlockEntity(BlockPos pos, BlockState state) {
        super(ModEntityBlocks.SOUL_LICHEN_ENTITY_BLOCK.get(), pos, state);
    }

    public void setSpreadFace(Direction spreadFace) {
        this.spreadFace = spreadFace == null ? Direction.DOWN : spreadFace;
        setChanged();
    }

    public Direction getSpreadFace() {
        return spreadFace;
    }

    public void setOwnerUuidIfAbsent(@Nullable UUID ownerUuid) {
        this.ownerUuid = SoulLichenOwnerPolicy.ownerForPlacement(this.ownerUuid, ownerUuid);
        setChanged();
    }

    @Nullable
    public UUID getOwnerUuid() {
        return ownerUuid;
    }

    @Nullable
    public Player resolveOwner(ServerLevel serverLevel) {
        return SoulLichenOwnerPolicy.resolve(ownerUuid,
                uuid -> serverLevel.getServer().getPlayerList().getPlayer(uuid));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("spreadFace", spreadFace.get3DDataValue());
        if (ownerUuid != null) {
            tag.putUUID(OWNER_UUID_TAG, ownerUuid);
        }
        if (creationTime != null) {
            tag.putLong(PlantLifetimePolicy.NBT_GAME_TIME, creationTime);
        }
        if (realCreationTime != null) {
            tag.putLong(PlantLifetimePolicy.NBT_REAL_TIME, realCreationTime);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.spreadFace = tag.contains("spreadFace")
                ? Direction.from3DDataValue(Math.floorMod(tag.getInt("spreadFace"), Direction.values().length))
                : Direction.DOWN;
        this.ownerUuid = tag.hasUUID(OWNER_UUID_TAG) ? tag.getUUID(OWNER_UUID_TAG) : null;
        this.creationTime = tag.contains(PlantLifetimePolicy.NBT_GAME_TIME)
                ? tag.getLong(PlantLifetimePolicy.NBT_GAME_TIME) : null;
        this.realCreationTime = tag.contains(PlantLifetimePolicy.NBT_REAL_TIME)
                ? tag.getLong(PlantLifetimePolicy.NBT_REAL_TIME) : null;
    }

    public void tick(@NotNull BlockState currentBlockState, @NotNull ServerLevel serverLevel,
                     @NotNull BlockPos currentBlockPos, @NotNull RandomSource randomSource) {
        long currentGameTime = serverLevel.getGameTime();
        long currentRealTime = System.currentTimeMillis();
        if (creationTime == null) {
            creationTime = currentGameTime;
            realCreationTime = currentRealTime;
        } else if (realCreationTime == null) {
            realCreationTime = PlantLifetimePolicy.baselineRealCreation(currentGameTime, creationTime, currentRealTime);
        }

        int skillLevel = currentBlockState.hasProperty(SKILL_LEVEL) ? currentBlockState.getValue(SKILL_LEVEL) : 1;
        int durationInTicks = skillLevel * TICK_FACTOR + 60;
        long elapsedTicks = PlantLifetimePolicy.elapsedTicks(currentGameTime, creationTime, currentRealTime, realCreationTime);

        SoulLichenBlock block = (SoulLichenBlock) currentBlockState.getBlock();
        if (PlantLifetimePolicy.expired(elapsedTicks, durationInTicks)) {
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
