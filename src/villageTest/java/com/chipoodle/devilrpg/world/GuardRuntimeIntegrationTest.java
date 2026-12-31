package com.chipoodle.devilrpg.guard;

import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.core.RegistryAccess;
import net.neoforged.fml.loading.LoadingModList;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import com.chipoodle.devilrpg.eventsubscriber.common.CommonForgeInteractionEventSubscriber;
import com.chipoodle.devilrpg.guard.companion.CompanionNbt;
import com.chipoodle.devilrpg.guard.companion.CompanionRecruitmentService;
import com.chipoodle.devilrpg.guard.companion.CompanionSpecialization;
import com.chipoodle.devilrpg.guard.companion.CompanionState;
import com.chipoodle.devilrpg.guard.companion.CompanionStatsPolicy;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Real headless entity tests for legacy guards. Reuses the repository's proven StubLevel and registry
 * bootstrap from VillagePersistenceIntegrationTest; no fake Villager, client, or personal world is used.
 */
public final class GuardRuntimeIntegrationTest {
    private static int assertions;
    private static Level level;

    public static void main(String[] args) throws Exception {
        LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        level = createExistingHeadlessLevel();

        goalInstallationIsIdempotent();
        guardPersistentDataRoundTrips();
        structureTemplateEntitiesLoadAsRealGuards();
        loadoutAndFiniteArrows();
        companionRecruitmentApplication();
        meleeAndProjectileKillsAreAttributed();
        guardPatrolHomeRoundTrips();
        patrolPlannerStaysOnItsLevelAndRespectsGaps();

        System.out.println("GUARD_RUNTIME_INTEGRATION_TEST: OK (" + assertions + " assertions)");
    }

    /**
     * Fase 2b: the entity-side application seam used by the server-authoritative confirm flow.
     * Uses real Villagers in the headless Level; the registry claim itself is covered by
     * CompanionPolicyTest (SavedData needs real server storage, not the StubLevel).
     */
    private static void companionRecruitmentApplication() {
        UUID ownerId = UUID.fromString("2b7c9e04-5a16-4d8f-9c3e-7f0a1b2c3d4e");
        UUID archerId = UUID.fromString("5c8d0f16-6b27-4e9a-8d4f-1a2b3c4d5e6f");

        Villager archer = newVillager();
        archer.setUUID(archerId);
        markGuard(archer, GuardIdentity.ARQUERO);
        GuardLoadout.ensureBaselineForRole(archer, GuardIdentity.ARQUERO);
        check(GuardLoadout.countArrows(archer) == 16, "baseline archer carries 16 finite arrows");

        BlockPos origin = new BlockPos(10, 64, -20);
        CompanionRecruitmentService.applyConfirmedRecruitment(archer, ownerId,
                CompanionSpecialization.ARQUERO, origin);
        CompoundTag data = archer.getPersistentData();
        check(CompanionNbt.hasCompanionData(data), "confirmed recruitment writes the companion block");
        check(CompanionNbt.stateOf(data) == CompanionState.COMPANION, "the guard becomes COMPANION");
        check(CompanionNbt.ownerOf(data).orElseThrow().equals(ownerId), "owner round-trips on the entity");
        check(CompanionNbt.specializationOf(data) == CompanionSpecialization.ARQUERO,
                "specialization persists on the entity");
        check(Arrays.equals(CompanionNbt.statsOf(data).orElseThrow(),
                        CompanionStatsPolicy.rollFromUuid(archerId)),
                "persisted stats equal the deterministic guard roll");
        check(CompanionNbt.originOf(data).orElseThrow().equals(origin), "origin round-trips");

        GuardLoadout.provisionRecruitForRole(archer, GuardIdentity.ARQUERO);
        check(GuardLoadout.countArrows(archer) == 64,
                "recruitment reconciles arrows to 64 total, never duplicating the 16");

        int[] before = CompanionNbt.statsOf(data).orElseThrow();
        CompanionRecruitmentService.applyConfirmedRecruitment(archer, ownerId,
                CompanionSpecialization.MAGO, origin);
        check(Arrays.equals(CompanionNbt.statsOf(data).orElseThrow(), before),
                "stats never re-roll on re-application");
        check(CompanionNbt.specializationOf(data) == CompanionSpecialization.MAGO,
                "specialization updates on re-application");

        Villager swordsman = newVillager();
        markGuard(swordsman, GuardIdentity.ESPADACHIN);
        GuardLoadout.ensureBaselineForRole(swordsman, GuardIdentity.ESPADACHIN);
        CompanionRecruitmentService.applyConfirmedRecruitment(swordsman, ownerId,
                CompanionSpecialization.GUERRERO, origin);
        check(GuardLoadout.countArrows(swordsman) == 0, "swordsman companion carries no arrows");
        check(swordsman.getMainHandItem().getItem() instanceof SwordItem,
                "swordsman keeps the melee baseline");
        check(CompanionNbt.stateOf(swordsman.getPersistentData()) == CompanionState.COMPANION,
                "swordsman becomes COMPANION");

        Villager plain = newVillager();
        check(!CompanionNbt.hasCompanionData(plain.getPersistentData()),
                "a vanilla villager has no companion data");
        check(CompanionNbt.stateOf(plain.getPersistentData()) == CompanionState.GARRISON,
                "missing state reads GARRISON");
    }

    private static Level createExistingHeadlessLevel() throws Exception {
        Class<?> fixture = Class.forName(
                "com.chipoodle.devilrpg.world.VillagePersistenceIntegrationTest");
        Method buildRegistries = fixture.getDeclaredMethod("buildRegistries");
        buildRegistries.setAccessible(true);
        RegistryAccess.Frozen registries = (RegistryAccess.Frozen) buildRegistries.invoke(null);

        Class<?> stubType = Class.forName(
                "com.chipoodle.devilrpg.world.VillagePersistenceIntegrationTest$StubLevel");
        Constructor<?> constructor = stubType.getDeclaredConstructor(RegistryAccess.class);
        constructor.setAccessible(true);
        return (Level) constructor.newInstance(registries);
    }

    private static Villager newVillager() {
        Villager villager = EntityType.VILLAGER.create(level);
        check(villager != null, "Minecraft creates a real Villager in the headless Level");
        if (villager == null) {
            throw new IllegalStateException("EntityType.VILLAGER.create returned null");
        }
        return villager;
    }

    private static void markGuard(Villager villager, int role) {
        villager.getPersistentData().putBoolean(GuardTags.GUARD, true);
        villager.getPersistentData().putInt(GuardTags.TYPE, role);
    }

    private static void goalInstallationIsIdempotent() {
        Villager villager = newVillager();
        markGuard(villager, GuardIdentity.ESPADACHIN);

        GuardService.ensureCombatGoal(villager);
        GuardService.ensureCombatGoal(villager);
        GuardService.ensureCombatGoal(villager);

        List<WrappedGoal> goals = villager.goalSelector.getAvailableGoals().stream()
                .filter(wrapped -> wrapped.getGoal() instanceof GuardCombatGoal)
                .toList();
        check(goals.size() == 1, "three runtime installations leave exactly one GuardCombatGoal");
        if (goals.size() == 1) {
            WrappedGoal wrapped = goals.getFirst();
            check(wrapped.getPriority() == 3, "GuardCombatGoal retains security priority 3");
            check(wrapped.getGoal().getFlags().contains(Goal.Flag.MOVE),
                    "GuardCombatGoal owns MOVE");
            check(wrapped.getGoal().getFlags().contains(Goal.Flag.LOOK),
                    "GuardCombatGoal owns LOOK");
        }
    }

    private static void guardPersistentDataRoundTrips() {
        Villager guard = newVillager();
        UUID id = UUID.fromString("7f614da8-9a31-4e5c-9c8d-98fe8a4c6a01");
        guard.setUUID(id);
        markGuard(guard, GuardIdentity.ARQUERO);
        var data = guard.getPersistentData();
        data.putInt(GuardTags.POST, 2);
        data.putBoolean(GuardTags.RETURNING, true);
        data.putBoolean(GuardTags.FOUNDING, true);
        data.putInt(GuardTags.FOUNDING_VILLAGE, 37);
        data.putInt(GuardTags.KILLS, 19);
        data.putInt(GuardTags.TRAINING, 12000);
        data.putBoolean(GuardTags.LOADOUT_GRANTED, true);
        guard.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
        guard.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
        guard.getInventory().setItem(0, new ItemStack(Items.ARROW, 13));

        CompoundTag saved = guard.saveWithoutId(new CompoundTag());
        saved.putString("id", "minecraft:villager");
        CompoundTag neoForgeData = saved.getCompound("NeoForgeData");
        check(neoForgeData.getBoolean(GuardTags.GUARD),
                "persistent guard marker is serialized into NeoForgeData");
        check(neoForgeData.getInt(GuardTags.TYPE) == GuardIdentity.ARQUERO,
                "legacy role is serialized inside NeoForgeData with its original key/value");
        Optional<Entity> restored = EntityType.create(saved, level);
        check(restored.isPresent() && restored.get() instanceof Villager,
                "Minecraft restores the saved guard as a real Villager");
        if (restored.isEmpty() || !(restored.get() instanceof Villager loaded)) {
            return;
        }

        check(id.equals(loaded.getUUID()), "guard UUID survives entity NBT restoration");
        var persisted = loaded.getPersistentData();
        check(persisted.getBoolean(GuardTags.GUARD), "guard identity marker survives save/load");
        check(persisted.getInt(GuardTags.TYPE) == GuardIdentity.ARQUERO,
                "legacy archer role survives save/load");
        check(persisted.getInt(GuardTags.POST) == 2, "guard post survives save/load");
        check(persisted.getBoolean(GuardTags.RETURNING), "returning flag survives save/load");
        check(persisted.getBoolean(GuardTags.FOUNDING), "founding flag survives save/load");
        check(persisted.getInt(GuardTags.FOUNDING_VILLAGE) == 37,
                "founding settlement id survives save/load");
        check(persisted.getInt(GuardTags.KILLS) == 19, "kill progression survives save/load");
        check(persisted.getInt(GuardTags.TRAINING) == 12000, "training progression survives save/load");
        check(persisted.getBoolean(GuardTags.LOADOUT_GRANTED), "finite-arrow marker survives save/load");
        check(loaded.getMainHandItem().is(Items.BOW), "main-hand equipment survives save/load");
        check(loaded.getOffhandItem().is(Items.SHIELD), "offhand equipment survives save/load");
        check(GuardLoadout.countArrows(loaded) == 13, "finite arrow inventory survives save/load");

        CompoundTag second = loaded.saveWithoutId(new CompoundTag());
        second.putString("id", "minecraft:villager");
        Optional<Entity> restoredAgain = EntityType.create(second, level);
        check(restoredAgain.isPresent() && restoredAgain.get() instanceof Villager,
                "second Minecraft save/load cycle restores the guard");
        if (restoredAgain.isPresent() && restoredAgain.get() instanceof Villager twice) {
            check(id.equals(twice.getUUID()), "UUID remains stable after two entity persistence cycles");
            check(twice.getPersistentData().getInt(GuardTags.KILLS) == 19,
                    "kill count does not reset or duplicate after two persistence cycles");
            check(twice.getPersistentData().getInt(GuardTags.TRAINING) == 12000,
                    "training does not reset or duplicate after two persistence cycles");
            check(GuardLoadout.countArrows(twice) == 13,
                    "arrow count remains stable after two persistence cycles");
        }
    }

    private static void structureTemplateEntitiesLoadAsRealGuards() throws Exception {
        for (String template : List.of("core_spruce", "core_dark_oak")) {
            String resource = "/data/devilrpg/structure/military_settlement/" + template + ".nbt";
            try (var input = GuardRuntimeIntegrationTest.class.getResourceAsStream(resource)) {
                check(input != null, template + " settlement NBT is packaged on the runtime classpath");
                if (input == null) {
                    continue;
                }
                CompoundTag structure = NbtIo.readCompressed(input, NbtAccounter.unlimitedHeap());
                ListTag entities = structure.getList("entities", 10);
                check(entities.size() == 3, template + " template stores three entity descriptors");

                int swordsmen = 0;
                int archers = 0;
                for (int i = 0; i < entities.size(); i++) {
                    CompoundTag descriptor = entities.getCompound(i);
                    CompoundTag entityNbt = descriptor.getCompound("nbt");
                    Optional<Entity> loaded = EntityType.create(entityNbt, level);
                    check(loaded.isPresent() && loaded.get() instanceof Villager,
                            template + " entity " + i + " is accepted by Minecraft's EntityType NBT loader");
                    if (loaded.isEmpty() || !(loaded.get() instanceof Villager villager)) {
                        continue;
                    }
                    check(GuardIdentity.esGuardia(villager),
                            template + " entity " + i + " restores as a DevilRPG guard");
                    int role = villager.getPersistentData().getInt(GuardTags.TYPE);
                    check(role == GuardIdentity.ESPADACHIN || role == GuardIdentity.ARQUERO,
                            template + " entity " + i + " uses a supported legacy role");
                    if (role == GuardIdentity.ESPADACHIN) {
                        swordsmen++;
                    } else {
                        archers++;
                    }
                    check(villager.getPersistentData().getInt(GuardTags.POST)
                                    == entityNbt.getCompound("NeoForgeData").getInt(GuardTags.POST),
                            template + " entity " + i + " restores its assigned post");
                    check(GuardPatrolHome.homeOf(villager) == null,
                            template + " entity " + i + " does not receive a template-local patrol home");
                    restoreTemplateGuardRuntime(villager, template, i);
                }
                check(swordsmen == 2 && archers == 1,
                        template + " restores two swordsmen and one archer from the actual structure NBT");
            }
        }
    }

    /**
     * A structure template stores entity NBT, not the runtime GoalSelector. Exercise the same
     * restoration pieces used after an entity reload: rebuild its baseline kit and combat goal,
     * save that real Villager again, recreate it with Minecraft's EntityType loader, and repeat.
     * This remains a headless entity test; it does not claim a ServerLevel/world save-reopen test.
     */
    private static void restoreTemplateGuardRuntime(Villager guard, String template, int index) {
        String context = template + " entity " + index;
        int role = guard.getPersistentData().getInt(GuardTags.TYPE);
        int post = guard.getPersistentData().getInt(GuardTags.POST);
        UUID originalUuid = guard.getUUID();

        GuardLoadout.ensureBaselineForRole(guard, role);
        GuardProgression.apply(guard);
        GuardNavigation.calm(guard);
        GuardPatrolHome.ensureHome(guard);
        GuardService.ensureCombatGoal(guard);
        GuardService.ensureCombatGoal(guard);
        assertRestoredGuardRuntime(guard, role, post, context + " after first runtime restore");

        CompoundTag saved = guard.saveWithoutId(new CompoundTag());
        saved.putString("id", "minecraft:villager");
        Optional<Entity> recreated = EntityType.create(saved, level);
        check(recreated.isPresent() && recreated.get() instanceof Villager,
                context + " survives a second Minecraft entity save/load after runtime restoration");
        if (recreated.isEmpty() || !(recreated.get() instanceof Villager loadedAgain)) {
            return;
        }

        check(originalUuid.equals(loadedAgain.getUUID()),
                context + " preserves its UUID through the runtime-restored save/load");
        GuardLoadout.ensureBaselineForRole(loadedAgain, role);
        GuardProgression.apply(loadedAgain);
        GuardNavigation.calm(loadedAgain);
        GuardPatrolHome.ensureHome(loadedAgain);
        GuardService.ensureCombatGoal(loadedAgain);
        GuardService.ensureCombatGoal(loadedAgain);
        assertRestoredGuardRuntime(loadedAgain, role, post, context + " after second runtime restore");
    }

    private static void assertRestoredGuardRuntime(Villager guard, int role, int post, String context) {
        check(GuardIdentity.esGuardia(guard), context + " retains the persisted guard identity");
        check(guard.getPersistentData().getInt(GuardTags.TYPE) == role,
                context + " retains its legacy combat role");
        check(guard.getPersistentData().getInt(GuardTags.POST) == post,
                context + " retains its assigned post");
        check(guard.isPersistenceRequired(), context + " remains persistent");
        check(GuardPatrolHome.homeOf(guard) != null, context + " retains its persisted patrol home");
        long combatGoals = guard.goalSelector.getAvailableGoals().stream()
                .filter(wrapped -> wrapped.getGoal() instanceof GuardCombatGoal)
                .count();
        check(combatGoals == 1L, context + " has exactly one restored GuardCombatGoal");

        check(!guard.getItemBySlot(EquipmentSlot.HEAD).isEmpty()
                        && !guard.getItemBySlot(EquipmentSlot.CHEST).isEmpty()
                        && !guard.getItemBySlot(EquipmentSlot.LEGS).isEmpty()
                        && !guard.getItemBySlot(EquipmentSlot.FEET).isEmpty(),
                context + " retains a complete baseline armor set");
        if (role == GuardIdentity.ARQUERO) {
            check(guard.getMainHandItem().is(Items.BOW),
                    context + " restores the archer bow");
            check(GuardLoadout.countArrows(guard) > 0,
                    context + " preserves finite arrows after runtime restoration");
            check(guard.getPersistentData().getBoolean(GuardTags.LOADOUT_GRANTED),
                    context + " preserves the one-time archer loadout marker");
        } else {
            check(guard.getMainHandItem().is(Items.WOODEN_SWORD),
                    context + " restores the swordsman's baseline sword");
            check(guard.getOffhandItem().is(Items.SHIELD),
                    context + " restores the swordsman's shield");
        }
    }

    private static void loadoutAndFiniteArrows() {
        Villager archer = newVillager();
        markGuard(archer, GuardIdentity.ARQUERO);
        check(GuardLoadout.ensureBaselineForRole(archer, GuardIdentity.ARQUERO),
                "archer baseline provisions equipment on first installation");
        check(archer.getMainHandItem().is(Items.BOW), "archer baseline equips a bow");
        check(archer.getItemBySlot(EquipmentSlot.HEAD).is(Items.LEATHER_HELMET),
                "archer baseline equips leather helmet");
        check(archer.getItemBySlot(EquipmentSlot.CHEST).is(Items.LEATHER_CHESTPLATE),
                "archer baseline equips leather chestplate");
        check(archer.getItemBySlot(EquipmentSlot.LEGS).is(Items.LEATHER_LEGGINGS),
                "archer baseline equips leather leggings");
        check(archer.getItemBySlot(EquipmentSlot.FEET).is(Items.LEATHER_BOOTS),
                "archer baseline equips leather boots");
        check(GuardLoadout.countArrows(archer) == 16,
                "existing garrison baseline grants exactly 16 finite arrows");
        check(archer.getPersistentData().getBoolean(GuardTags.LOADOUT_GRANTED),
                "grant marker is persisted on initial arrow provisioning");

        for (int i = 0; i < 16; i++) {
            check(GuardLoadout.consumeArrow(archer), "arrow " + (i + 1) + " is consumable");
        }
        check(!GuardLoadout.consumeArrow(archer), "consuming beyond the finite stack fails safely");
        check(GuardLoadout.countArrows(archer) == 0, "arrow inventory reaches zero after 16 shots");
        GuardLoadout.ensureBaselineForRole(archer, GuardIdentity.ARQUERO);
        check(GuardLoadout.countArrows(archer) == 0,
                "re-entering baseline does not refill arrows after LOADOUT_GRANTED");
        check(archer.getPersistentData().getBoolean(GuardTags.LOADOUT_GRANTED),
                "re-entry preserves the one-time loadout marker");

        Villager swordsman = newVillager();
        markGuard(swordsman, GuardIdentity.ESPADACHIN);
        GuardLoadout.ensureBaselineForRole(swordsman, GuardIdentity.ESPADACHIN);
        check(swordsman.getMainHandItem().is(Items.WOODEN_SWORD),
                "swordsman baseline equips the legacy wooden sword");
        check(swordsman.getOffhandItem().is(Items.SHIELD),
                "swordsman baseline equips the legacy shield");
        check(swordsman.getItemBySlot(EquipmentSlot.CHEST).is(Items.LEATHER_CHESTPLATE),
                "swordsman baseline equips the legacy leather armor");

        swordsman.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        swordsman.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
        GuardLoadout.ensureBaselineForRole(swordsman, GuardIdentity.ESPADACHIN);
        check(swordsman.getMainHandItem().is(Items.IRON_SWORD),
                "re-entering baseline does not downgrade a better sword");
        check(swordsman.getItemBySlot(EquipmentSlot.HEAD).is(Items.DIAMOND_HELMET),
                "re-entering baseline does not downgrade existing armor");
    }

    private static void meleeAndProjectileKillsAreAttributed() {
        Villager guard = newVillager();
        markGuard(guard, GuardIdentity.ESPADACHIN);
        Monster meleeVictim = EntityType.ZOMBIE.create(level);
        check(meleeVictim != null, "Minecraft creates a real Monster for melee attribution");
        if (meleeVictim == null) {
            return;
        }
        DamageSource melee = level.damageSources().mobAttack(guard);
        CommonForgeInteractionEventSubscriber.onGuardiaMata(new LivingDeathEvent(meleeVictim, melee));
        check(GuardProgression.kills(guard) == 1, "one melee death credits exactly one guard kill");

        Arrow projectile = new Arrow(level, guard, new ItemStack(Items.ARROW), null);
        check(projectile.getOwner() == guard, "test projectile retains its Villager owner");
        Holder<DamageType> arrowType = level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE)
                .getOrThrow(DamageTypes.ARROW);
        Monster unrelatedCause = EntityType.ZOMBIE.create(level);
        check(unrelatedCause != null, "Minecraft creates a non-guard causing entity for projectile fallback");
        if (unrelatedCause == null) {
            return;
        }
        DamageSource projectileSource = new DamageSource(arrowType, projectile, unrelatedCause);
        check(projectileSource.getEntity() == unrelatedCause
                        && projectileSource.getDirectEntity() == projectile,
                "projectile source exposes a non-villager cause and the guard-owned direct projectile");

        Monster projectileVictim = EntityType.ZOMBIE.create(level);
        check(projectileVictim != null, "Minecraft creates a real Monster for projectile attribution");
        if (projectileVictim != null) {
            CommonForgeInteractionEventSubscriber.onGuardiaMata(
                    new LivingDeathEvent(projectileVictim, projectileSource));
            check(GuardProgression.kills(guard) == 2,
                    "one projectile death credits its owner exactly once");
        }

        Villager nonMonsterVictim = newVillager();
        CommonForgeInteractionEventSubscriber.onGuardiaMata(
                new LivingDeathEvent(nonMonsterVictim, melee));
        check(GuardProgression.kills(guard) == 2,
                "a non-Monster death does not grant guard progression");
    }

    private static void guardPatrolHomeRoundTrips() {
        Villager guard = newVillager();
        markGuard(guard, GuardIdentity.ESPADACHIN);
        check(GuardPatrolHome.homeOf(guard) == null,
                "a fresh guard has no authored patrol home yet");
        guard.setPos(10.5D, 70.0D, 4.5D);
        BlockPos anchored = GuardPatrolHome.ensureHome(guard);
        check(anchored.equals(new BlockPos(10, 70, 4)),
                "ensureHome anchors a legacy guard at its current feet block");
        check(anchored.equals(GuardPatrolHome.homeOf(guard)),
                "the anchored home is persisted on the entity");
        guard.setPos(220.5D, 80.0D, 140.5D);
        check(anchored.equals(GuardPatrolHome.ensureHome(guard)),
                "an existing patrol home is never overwritten by a later installation");
        CompoundTag saved = guard.saveWithoutId(new CompoundTag());
        saved.putString("id", "minecraft:villager");
        CompoundTag neoForgeData = saved.getCompound("NeoForgeData");
        check(neoForgeData.getInt(GuardTags.HOME_X) == 10
                        && neoForgeData.getInt(GuardTags.HOME_Y) == 70
                        && neoForgeData.getInt(GuardTags.HOME_Z) == 4,
                "patrol home is serialized inside NeoForgeData with stable keys");
        Optional<Entity> restored = EntityType.create(saved, level);
        check(restored.isPresent() && restored.get() instanceof Villager,
                "Minecraft restores a guard carrying a patrol home");
        if (restored.isPresent() && restored.get() instanceof Villager loaded) {
            check(anchored.equals(GuardPatrolHome.homeOf(loaded)),
                    "patrol home survives an entity NBT save/load cycle");
            check(anchored.equals(GuardPatrolHome.ensureHome(loaded)),
                    "a restored guard keeps its persisted home after reinstallation");
        }
    }

    private static void patrolPlannerStaysOnItsLevelAndRespectsGaps() {
        BlockPos anchor = new BlockPos(0, 11, 0);
        Set<BlockPos> allowed = new HashSet<>();
        for (int x = 0; x <= 5; x++) {
            if (x != 3) {
                allowed.add(new BlockPos(x, 11, 0));
            }
        }
        for (int z = 1; z <= 7; z++) {
            allowed.add(new BlockPos(0, 11, z));
        }
        allowed.add(new BlockPos(0, 12, 0));
        List<BlockPos> targets = GuardPatrolPlanner.reachableTargets(anchor, 6, allowed::contains);
        Set<BlockPos> reached = new HashSet<>(targets);
        check(reached.contains(new BlockPos(2, 11, 0)), "planner reaches cells up to the gap");
        check(!reached.contains(new BlockPos(4, 11, 0)),
                "planner never jumps across a non-walkable gap");
        check(!reached.contains(new BlockPos(0, 11, 7)),
                "planner respects the patrol radius on the perpendicular branch");
        check(!reached.contains(new BlockPos(0, 12, 0)),
                "planner stays on the anchor's feet level");
        check(!reached.contains(anchor), "planner never returns the anchor as a target");
        check(reached.contains(new BlockPos(0, 11, 3)),
                "planner reaches cells reached through a perpendicular branch");
        check(targets.stream().allMatch(pos -> pos.getY() == anchor.getY()),
                "every patrol target keeps the anchor Y");
        check(GuardPatrolPlanner.reachableTargets(anchor, 0, allowed::contains).isEmpty(),
                "radius zero yields no patrol target");
    }

    private static void check(boolean condition, String description) {
        assertions++;
        if (!condition) {
            throw new AssertionError(description);
        }
    }

    private GuardRuntimeIntegrationTest() {
    }
}
