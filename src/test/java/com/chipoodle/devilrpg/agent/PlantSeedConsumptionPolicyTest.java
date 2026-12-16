package com.chipoodle.devilrpg.agent;

import com.chipoodle.devilrpg.skillsystem.PlantSeedConsumptionPolicy;

import java.util.List;
import java.util.Set;

public final class PlantSeedConsumptionPolicyTest {
    private static int checks;

    public static void main(String[] args) {
        String arcane = "arcane";
        List<String> vanilla = List.of("wheat", "beetroot", "melon", "pumpkin");

        check("Arcane Seed wins even when a vanilla seed is also available",
                "arcane".equals(PlantSeedConsumptionPolicy.firstAvailable(
                        true, arcane, vanilla, Set.of("arcane", "wheat")::contains)));

        check("vanilla seeds remain a fallback when no Arcane Seed is available",
                "wheat".equals(PlantSeedConsumptionPolicy.firstAvailable(
                        true, arcane, vanilla, Set.of("wheat", "pumpkin")::contains)));

        check("Arcane Seed producer can exclude its own output from consumption",
                "wheat".equals(PlantSeedConsumptionPolicy.firstAvailable(
                        false, arcane, vanilla, Set.of("arcane", "wheat")::contains)));

        check("vanilla fallback preserves inventory slot order",
                "pumpkin".equals(PlantSeedConsumptionPolicy.firstAvailable(
                        true, arcane, List.of("pumpkin", "wheat"),
                        Set.of("pumpkin", "wheat")::contains)));

        check("no available seed returns null",
                PlantSeedConsumptionPolicy.firstAvailable(
                        true, arcane, vanilla, Set.<String>of()::contains) == null);

        System.out.println("PLANT_SEED_CONSUMPTION_POLICY_TEST PASS checks=" + checks);
    }

    private static void check(String description, boolean condition) {
        checks++;
        if (!condition) {
            throw new AssertionError(description);
        }
    }
}
