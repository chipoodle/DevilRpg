package com.chipoodle.devilrpg.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;

public final class StarterSettlementSavedDataTest {
    private static int checks;

    public static void main(String[] args) {
        emptyState();
        armAndStarterRoundTrip();
        starterIsImmutableOnceRecorded();
        System.out.println("STARTER_SETTLEMENT_SAVED_DATA_TEST PASS checks=" + checks);
    }

    private static void emptyState() {
        StarterSettlementSavedData data = StarterSettlementSavedData.load(
                new CompoundTag(), RegistryAccess.EMPTY);
        check(!data.isArmed(), "load without tags leaves the world unarmed");
        check(!data.hasStarter(), "load without tags has no starter center");
        check(data.getAnchor() == null, "load without tags has no anchor");
        check(!data.isWaterFallback(), "load without tags is not a water fallback");
        data.arm(null);
        check(!data.isArmed(), "arming with a null anchor is ignored");
    }

    private static void armAndStarterRoundTrip() {
        StarterSettlementSavedData data = StarterSettlementSavedData.load(
                new CompoundTag(), RegistryAccess.EMPTY);
        data.arm(new BlockPos(10, 64, -20));
        check(data.isArmed(), "arm marks the world as eligible");
        check(new BlockPos(10, 64, -20).equals(data.getAnchor()), "anchor is stored");
        check(!data.hasStarter(), "arming alone does not record a starter");
        data.setStarter(new BlockPos(250, 80, 140), true);
        check(data.hasStarter(), "starter center is recorded");
        check(new BlockPos(250, 80, 140).equals(data.getCenter()), "starter center matches");
        check(data.isWaterFallback(), "water fallback flag is recorded");

        CompoundTag saved = data.save(new CompoundTag(), RegistryAccess.EMPTY);
        StarterSettlementSavedData loaded = StarterSettlementSavedData.load(saved, RegistryAccess.EMPTY);
        check(loaded.isArmed(), "armed persists through NBT");
        check(new BlockPos(10, 64, -20).equals(loaded.getAnchor()), "anchor persists through NBT");
        check(new BlockPos(250, 80, 140).equals(loaded.getCenter()), "center persists through NBT");
        check(loaded.isWaterFallback(), "water flag persists through NBT");
    }

    private static void starterIsImmutableOnceRecorded() {
        StarterSettlementSavedData data = StarterSettlementSavedData.load(
                new CompoundTag(), RegistryAccess.EMPTY);
        data.arm(new BlockPos(0, 64, 0));
        data.setStarter(new BlockPos(400, 70, -100), false);
        data.setStarter(new BlockPos(999, 70, 999), true);
        check(new BlockPos(400, 70, -100).equals(data.getCenter()),
                "a recorded starter center is never moved");
        check(!data.isWaterFallback(), "a recorded dry starter stays dry");
        data.arm(new BlockPos(1, 64, 1));
        check(new BlockPos(1, 64, 1).equals(data.getAnchor()),
                "re-arming keeps the latest invocation anchor");
        check(new BlockPos(400, 70, -100).equals(data.getCenter()),
                "re-arming does not discard the starter center");
    }

    private static void check(boolean condition, String description) {
        checks++;
        if (!condition) {
            throw new AssertionError(description);
        }
    }

    private StarterSettlementSavedDataTest() {
    }
}
