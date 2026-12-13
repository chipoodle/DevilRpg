package com.chipoodle.devilrpg.blockentity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class SoulLichenOwnerPolicyTest {
    private static int checks;

    public static void main(String[] args) {
        UUID ownerA = UUID.fromString("c8b42d73-6c54-44f2-9bd1-10d0b6c5d07a");
        UUID ownerB = UUID.fromString("f3663fc0-7c3f-4e4a-bc23-e932d7c274b1");

        UUID lichenA = SoulLichenOwnerPolicy.ownerForPlacement(null, ownerA);
        UUID lichenB = SoulLichenOwnerPolicy.ownerForPlacement(null, ownerB);
        check(ownerA.equals(lichenA), "placed lichen stores owner A");
        check(ownerB.equals(lichenB), "placed lichen stores owner B");
        check(!lichenA.equals(lichenB), "separate blocks retain independent owners");
        check(ownerA.equals(SoulLichenOwnerPolicy.ownerForPlacement(ownerA, ownerB)),
                "adding a face preserves the existing block owner");
        check(ownerA.equals(SoulLichenOwnerPolicy.ownerForPlacement(null, ownerA)),
                "a spread child inherits the source owner");
        check(SoulLichenOwnerPolicy.ownerForPlacement(null, null) == null,
                "legacy ownerless lichen stays ownerless");

        Map<UUID, String> connectedPlayers = new HashMap<>();
        check(SoulLichenOwnerPolicy.resolve(lichenA, connectedPlayers::get) == null,
                "disconnected owner resolves to no player");
        connectedPlayers.put(ownerA, "Owner A");
        check("Owner A".equals(SoulLichenOwnerPolicy.resolve(lichenA, connectedPlayers::get)),
                "owner resolves again after reconnect");
        check(SoulLichenOwnerPolicy.resolve(null, connectedPlayers::get) == null,
                "legacy ownerless lichen safely resolves no player");

        System.out.println("SOUL_LICHEN_OWNER_POLICY_TEST PASS checks=" + checks);
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
