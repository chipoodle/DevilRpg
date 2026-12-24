package com.chipoodle.devilrpg.blockentity;

import com.chipoodle.devilrpg.skillsystem.skillinstance.SoulShieldVineShelterPolicy;
import com.chipoodle.devilrpg.skillsystem.skillinstance.WerewolfBlockingPolicy;
import com.chipoodle.devilrpg.capability.auxiliar.PlayerAuxiliaryCapabilityImplementation;
import net.minecraft.nbt.CompoundTag;

public final class ShelterCombatPolicyTest {
    private static int checks;

    public static void main(String[] args) {
        check("shelter cooldown duration is 10 minutes at 20 TPS",
                SoulShieldVineShelterPolicy.COOLDOWN_DURATION_MILLIS == 600_000L);
        check("shelter cooldown expiry is stored as an absolute timestamp",
                SoulShieldVineShelterPolicy.cooldownExpiresAtMillis(1_000_000L) == 1_600_000L);
        check("shelter cooldown remains active before expiry",
                !SoulShieldVineShelterPolicy.isCooldownReady(1_599_999L, 1_600_000L));
        check("shelter cooldown ends at exact expiry",
                SoulShieldVineShelterPolicy.isCooldownReady(1_600_000L, 1_600_000L));
        PlayerAuxiliaryCapabilityImplementation original = new PlayerAuxiliaryCapabilityImplementation();
        original.setSoulShieldVineShelterCooldownExpiresAt(1_600_000L);
        CompoundTag saved = original.serializeNBT(null);
        PlayerAuxiliaryCapabilityImplementation restored = new PlayerAuxiliaryCapabilityImplementation();
        restored.deserializeNBT(null, saved);
        check("player attachment NBT preserves shelter cooldown expiry",
                restored.getSoulShieldVineShelterCooldownExpiresAt() == 1_600_000L);
        check("werewolf shield base duration is eight seconds",
                WerewolfBlockingPolicy.BASE_ABSORPTION_TICKS == 160);
        check("werewolf shield adds one tick per skill point",
                WerewolfBlockingPolicy.absorptionDurationTicks(7) == 167);
        check("negative skill points do not shorten the base duration",
                WerewolfBlockingPolicy.absorptionDurationTicks(-3) == 160);
        check("werewolf shield cooldown is two seconds",
                WerewolfBlockingPolicy.COOLDOWN_TICKS == 40);
        check("werewolf shield can be reactivated before the previous absorption expires",
                WerewolfBlockingPolicy.COOLDOWN_TICKS < WerewolfBlockingPolicy.absorptionDurationTicks(0));

        System.out.println("SHELTER_COMBAT_POLICY_TEST PASS checks=" + checks);
    }

    private static void check(String description, boolean condition) {
        checks++;
        if (!condition) throw new AssertionError(description);
    }
}
