package com.chipoodle.devilrpg.guard;

import net.minecraft.world.entity.npc.Villager;

import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;

/**
 * Contract tests for the retained guard identity, combat envelope and vanilla-villager presentation.
 * These assertions deliberately freeze the existing contract before companion gameplay is added.
 */
public final class GuardContractPolicyTest {
    private static int assertions;

    public static void main(String[] args) throws Exception {
        persistentKeys();
        synchronizedRoleContract();
        combatEnvelope();
        vanillaVillagerPresentation();
        System.out.println("GUARD_CONTRACT_POLICY_TEST: OK (" + assertions + " assertions)");
    }

    private static void persistentKeys() {
        check(GuardTags.GUARD.equals("DevilRpgGuardia"), "legacy guard marker remains byte-for-byte stable");
        check(GuardTags.TYPE.equals("DevilRpgGuardiaTipo"), "legacy role marker remains byte-for-byte stable");
        check(GuardTags.POST.equals("DevilRpgGuardiaPuesto"), "legacy post key remains byte-for-byte stable");
        check(GuardTags.RETURNING.equals("DevilRpgGuardiaRegresando"), "legacy returning key remains byte-for-byte stable");
        check(GuardTags.FOUNDING.equals("DevilRpgGuardiaFundadora"), "legacy founding key remains byte-for-byte stable");
        check(GuardTags.FOUNDING_VILLAGE.equals("DevilRpgGuardiaFundadoraAldea"),
                "legacy founding-settlement key remains byte-for-byte stable");
        check(GuardTags.KILLS.equals("DevilRpgGuardiaMatanzas"), "legacy kills key remains byte-for-byte stable");
        check(GuardTags.TRAINING.equals("DevilRpgGuardiaEntreno"), "legacy training key remains byte-for-byte stable");
        check(GuardTags.LOADOUT_GRANTED.equals("DevilRpgGuardiaDotacion"),
                "finite-arrow provisioning marker remains byte-for-byte stable");
        check(GuardTags.HOME_X.equals("DevilRpgGuardiaHogarX"),
                "patrol home X key stays stable");
        check(GuardTags.HOME_Y.equals("DevilRpgGuardiaHogarY"),
                "patrol home Y key stays stable");
        check(GuardTags.HOME_Z.equals("DevilRpgGuardiaHogarZ"),
                "patrol home Z key stays stable");
        check(GuardIdentity.ESPADACHIN == 0, "persisted swordsman role remains 0");
        check(GuardIdentity.ARQUERO == 1, "persisted archer role remains 1");
    }

    private static void synchronizedRoleContract() {
        check(GuardIdentity.marcaSincronizada(false, GuardIdentity.ESPADACHIN) == 0,
                "ordinary villager synchronizes marker 0");
        check(GuardIdentity.marcaSincronizada(false, GuardIdentity.ARQUERO) == 0,
                "unmarked archer role is not exposed as a guard");
        check(GuardIdentity.marcaSincronizada(true, GuardIdentity.ESPADACHIN) == 1,
                "swordsman synchronizes marker 1");
        check(GuardIdentity.marcaSincronizada(true, GuardIdentity.ARQUERO) == 2,
                "archer synchronizes marker 2");
        check(GuardIdentity.tipoDeMarcaSincronizada(0) == -1, "marker 0 maps to no guard role");
        check(GuardIdentity.tipoDeMarcaSincronizada(1) == GuardIdentity.ESPADACHIN,
                "marker 1 maps to swordsman");
        check(GuardIdentity.tipoDeMarcaSincronizada(2) == GuardIdentity.ARQUERO,
                "marker 2 maps to archer");
        check(GuardIdentity.tipoDeMarcaSincronizada(3) == GuardIdentity.ESPADACHIN,
                "legacy positive non-archer marker retains swordsman fallback");
        check(!GuardIdentity.esGuardia(false, null), "missing attachment leaves vanilla villager unmarked");
        check(!GuardIdentity.esGuardia(false, 0), "attachment marker 0 leaves vanilla villager unmarked");
        check(GuardIdentity.esGuardia(true, 0), "persisted guard marker remains authoritative");
        check(GuardIdentity.esGuardia(false, 1) && GuardIdentity.esGuardia(false, 2),
                "synchronized guard markers 1 and 2 identify guards");
    }

    private static void combatEnvelope() throws Exception {
        check(close(number("AWARENESS").doubleValue(), 16.0D), "guard awareness remains 16 blocks");
        check(close(number("ENGAGE_LEASH_SQR").doubleValue(), 24.0D * 24.0D),
                "guard chase leash remains 24 blocks (squared internally)");
        check(close(number("SWORD_REACH").doubleValue(), 2.8D), "sword reach remains 2.8 blocks");
        check(number("SCAN_TICKS").intValue() == 10, "enemy scan interval remains 10 ticks");
        check(number("SWORD_COOLDOWN").intValue() == 20, "sword cooldown remains 20 ticks");
        check(number("BOW_DRAW_TICKS").intValue() == 10, "bow draw remains 10 ticks");
        check(number("BOW_COOLDOWN").intValue() == 20, "bow cooldown remains 20 ticks");
        check(number("PATROL_RADIUS").intValue() == 10, "idle patrol radius remains 10 blocks");
        check(number("PATROL_WALK_TIMEOUT").intValue() == 200, "patrol walk timeout remains 200 ticks");
        check(close(number("PATROL_LEASH").doubleValue(), 14.0D),
                "displaced guards return home beyond 14 blocks");
        check(number("PATROL_SPEED").floatValue() == 0.45F,
                "patrol movement stays slower than combat movement");
    }

    private static Number number(String fieldName) throws Exception {
        Field field = GuardCombatGoal.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        return (Number) field.get(null);
    }

    private static void vanillaVillagerPresentation() throws Exception {
        Class<?> renderer = Class.forName(
                "com.chipoodle.devilrpg.client.render.entity.renderer.GuardVillagerRenderer");
        Class<?> vanillaRenderer = Class.forName("net.minecraft.client.renderer.entity.VillagerRenderer");
        Field delegate = renderer.getDeclaredField("aldeanoNormal");
        check(delegate.getType() == vanillaRenderer,
                "guard renderer keeps a dedicated vanilla VillagerRenderer delegate");
        Method render = renderer.getDeclaredMethod("render", Villager.class, float.class, float.class,
                com.mojang.blaze3d.vertex.PoseStack.class,
                net.minecraft.client.renderer.MultiBufferSource.class, int.class);
        check(render != null, "guard renderer retains the standard Villager render entry point");

        try (InputStream stream = GuardContractPolicyTest.class.getResourceAsStream("/devilrpg.mixins.json")) {
            check(stream != null, "mixin configuration is packaged in the runtime resources");
            if (stream != null) {
                String mixins = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
                check(mixins.contains("\"GuardTradeDisplayMixin\""),
                        "vanilla trade-display protection remains registered");
            }
        }
        Class<?> tradeMixin = Class.forName("com.chipoodle.devilrpg.mixin.GuardTradeDisplayMixin");
        check(java.util.Arrays.stream(tradeMixin.getDeclaredMethods())
                        .anyMatch(method -> method.getName().equals("devilrpg$skipTradeDisplayForGuards")),
                "guard trade-display exclusion remains present");
        check(!GuardIdentity.esGuardia(false, 0),
                "unmarked vanilla villager follows the renderer's vanilla-delegation branch");
    }

    private static boolean close(double a, double b) {
        return Math.abs(a - b) < 1.0E-9D;
    }

    private static void check(boolean condition, String description) {
        assertions++;
        if (!condition) {
            throw new AssertionError(description);
        }
    }

    private GuardContractPolicyTest() {
    }
}
