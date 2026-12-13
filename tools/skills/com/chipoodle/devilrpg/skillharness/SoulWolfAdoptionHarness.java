package com.chipoodle.devilrpg.skillharness;

import com.chipoodle.devilrpg.capability.player_minion.PlayerMinionCapability;
import com.chipoodle.devilrpg.capability.player_minion.PlayerMinionCapabilityImplementation;
import com.chipoodle.devilrpg.capability.player_minion.PlayerMinionCapabilityInterface;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapability;
import com.chipoodle.devilrpg.capability.skill.PlayerSkillCapabilityInterface;
import com.chipoodle.devilrpg.entity.SoulWolf;
import com.chipoodle.devilrpg.init.ModEntities;
import com.chipoodle.devilrpg.util.SkillEnum;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;

/** Dedicated-server save/reload probe for adopting an injured SoulWolf and reapplying its owner's skills. */
final class SoulWolfAdoptionHarness {
    private static final UUID OWNER_ID = UUID.fromString("1c96d809-6bbd-41fb-8e1c-53f7cb0c6e11");
    private static final int INITIAL_SUMMON_LEVEL = 4;
    private static final int RELOADED_SUMMON_LEVEL = 9;
    private static final float INJURY = 13.5F;
    private static final float INITIAL_FROSTBITE = 3.0F;
    private static final float INITIAL_ICE_ARMOR = 4.0F;
    private static final float INITIAL_VITALITY = 2.0F;
    private static final float PASSIVE_HEALTH_PER_POINT = 0.3333F;
    private static final List<String> checks = new ArrayList<>();
    private static final List<String> failures = new ArrayList<>();
    private static Path output;
    private static UUID reloadWolfId;
    private static float reloadSavedMax;
    private static float reloadSavedHealth;
    private static FakePlayer reloadOwner;
    private static PlayerSkillCapabilityInterface reloadSkills;
    private static PlayerMinionCapabilityInterface reloadMinions;
    private static HolderLookup.Provider reloadRegistries;

    private SoulWolfAdoptionHarness() {
    }

    static void run(MinecraftServer server, Path defaultOutput) throws Exception {
        String phase = System.getProperty("skills.scenario", "");
        output = Path.of(System.getProperty("skills.out", defaultOutput.toString()));
        Files.createDirectories(output);
        checks.clear();
        failures.clear();

        if ("soul-wolf-prepare".equals(phase)) {
            prepare(server);
        } else if ("soul-wolf-reload".equals(phase)) {
            beginReload(server, defaultOutput);
            verifyReload(server);
        } else {
            fail("unknown_phase=" + phase);
        }

        writeReport(phase);
    }

    static void beginReload(MinecraftServer server, Path defaultOutput) throws Exception {
        output = Path.of(System.getProperty("skills.out", defaultOutput.toString()));
        Files.createDirectories(output);
        checks.clear();
        failures.clear();

        ServerLevel level = server.overworld();
        reloadWolfId = UUID.fromString(Files.readString(output.resolve("wolf-id.txt"), StandardCharsets.UTF_8).trim());
        List<String> baseline = Files.readAllLines(output.resolve("wolf-baseline.txt"), StandardCharsets.UTF_8);
        reloadSavedMax = Float.parseFloat(baseline.get(0));
        reloadSavedHealth = Float.parseFloat(baseline.get(1));
        BlockPos savedPos = BlockPos.of(Long.parseLong(baseline.get(2)));
        level.getChunkAt(savedPos);

        reloadOwner = createOwner(level);
        reloadSkills = reloadOwner.getData(PlayerSkillCapability.INSTANCE);
        reloadMinions = reloadOwner.getData(PlayerMinionCapability.INSTANCE);
        reloadRegistries = level.registryAccess();
        if (reloadSkills == null || reloadMinions == null) {
            check(false, "owner has the real player skill and minion capabilities after reload");
            return;
        }
        reloadSkills.deserializeNBT(reloadRegistries, readNbt(output.resolve("player-skills.nbt")));
        reloadMinions.deserializeNBT(reloadRegistries, readNbt(output.resolve("player-minions.nbt")));
        CompoundTag savedWolf = findStoredWolf(readNbt(output.resolve("player-minions.nbt")), reloadWolfId);
        check(savedWolf != null, "player minion capability NBT retained the SoulWolf snapshot across restart");
        if (savedWolf != null) {
            check(close(savedWolf.getFloat("Health"), reloadSavedHealth, 0.01F),
                    "reloaded minion snapshot retained the injured current health");
            check(close(getSavedAttributeBase(savedWolf, "minecraft:generic.max_health"), reloadSavedMax, 0.01D),
                    "reloaded minion snapshot retained the previous maximum health");
        }
        check(reloadSkills.getSkillsPoints().get(SkillEnum.SUMMON_SOUL_WOLF) == RELOADED_SUMMON_LEVEL,
                "player skill NBT reloads the updated SoulWolf summon level");
        check(reloadSkills.getSkillsPoints().get(SkillEnum.WOLF_FROSTBITE) == (int) INITIAL_FROSTBITE,
                "player skill NBT reloads Frostbite level");
        check(reloadSkills.getSkillsPoints().get(SkillEnum.WOLF_ICE_ARMOR) == (int) INITIAL_ICE_ARMOR,
                "player skill NBT reloads Ice Armor level");
    }

    private static void prepare(MinecraftServer server) throws Exception {
        ServerLevel level = server.overworld();
        FakePlayer owner = createOwner(level);
        PlayerSkillCapabilityInterface skills = owner.getData(PlayerSkillCapability.INSTANCE);
        PlayerMinionCapabilityInterface minions = owner.getData(PlayerMinionCapability.INSTANCE);
        check(skills != null, "owner has the real player skill capability");
        check(minions != null, "owner has the real minion capability");
        if (skills == null || minions == null) {
            return;
        }

        setSkillLevels(skills, owner, INITIAL_SUMMON_LEVEL, 0, 0, 0);
        BlockPos pos = level.getSharedSpawnPos().above(2);
        level.getChunkAt(pos);
        SoulWolf wolf = ModEntities.SOUL_WOLF.get().create(level);
        check(wolf != null, "SoulWolf entity can be created");
        if (wolf == null) {
            return;
        }
        wolf.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 0.0F, 0.0F);
        wolf.tame(owner);
        wolf.updateLevel(owner);
        level.addFreshEntity(wolf);
        float initialMax = wolf.getMaxHealth();
        float initialHealth = initialMax - INJURY;
        wolf.setHealth(initialHealth);
        check(wolf.isTame() && OWNER_ID.equals(wolf.getOwnerUUID()),
                "new wolf is tamed to the owner before saving");
        check(initialHealth > 0.0F && initialHealth < initialMax, "fixture wolf is injured before saving");

        minions.getSoulWolfMinions().clear();
        minions.getSoulWolfMinions().offer(wolf.getUUID());
        minions.setSoulWolfMinions(minions.getSoulWolfMinions(), owner);
        minions.captureMinions(owner, false);
        ListTag stored = minions.serializeNBT(level.registryAccess())
                .getList(PlayerMinionCapabilityImplementation.STORED_MINIONS_KEY, Tag.TAG_COMPOUND);
        check(stored.size() == 1, "periodic player-minion snapshot stores the live SoulWolf");
        if (!stored.isEmpty()) {
            CompoundTag savedWolf = stored.getCompound(0).getCompound("Data");
            check(close(savedWolf.getFloat("Health"), initialHealth, 0.01F),
                    "saved minion snapshot contains the SoulWolf's injured current health");
            check(close(getSavedAttributeBase(savedWolf, "minecraft:generic.max_health"), initialMax, 0.01D),
                    "saved minion snapshot contains the SoulWolf's current maximum health");
        }

        // The owner advances skill levels after the wolf snapshot; adoption must restore the new levels.
        setSkillLevels(skills, owner, RELOADED_SUMMON_LEVEL,
                (int) INITIAL_FROSTBITE, (int) INITIAL_ICE_ARMOR, (int) INITIAL_VITALITY);
        saveNbt(output.resolve("player-minions.nbt"), minions.serializeNBT(level.registryAccess()));
        saveNbt(output.resolve("player-skills.nbt"), skills.serializeNBT(level.registryAccess()));
        Files.writeString(output.resolve("wolf-id.txt"), wolf.getUUID().toString(), StandardCharsets.UTF_8);
        Files.writeString(output.resolve("wolf-baseline.txt"), initialMax + "\n" + initialHealth + "\n"
                + pos.asLong() + "\n", StandardCharsets.UTF_8);
        check(server.saveEverything(false, true, true), "dedicated server saved the injured wolf world");
        check(close(wolf.getMaxHealth(), 19.0F, 0.01F), "level 4 summon starts with 19 maximum health");
        check(close(getAttributeBaseValue(wolf, Attributes.ATTACK_DAMAGE), 3.0D, 0.01D),
                "level 4 summon starts with 3 attack damage");
    }

    private static void verifyReload(MinecraftServer server) throws Exception {
        ServerLevel level = server.overworld();
        if (reloadSkills == null || reloadMinions == null || reloadOwner == null || reloadRegistries == null) {
            return;
        }

        SoulWolf beforeAdoption = level.getEntity(reloadWolfId) instanceof SoulWolf loaded ? loaded : null;
        check(beforeAdoption != null, "saved SoulWolf exists in the world after a separate-JVM reload");
        if (beforeAdoption != null) {
            check(OWNER_ID.equals(beforeAdoption.getOwnerUUID()), "vanilla entity NBT preserved the owner UUID");
        }

        boolean adoptedByPlayerRetry = beforeAdoption != null
                && reloadMinions.getSoulWolfMinions().contains(reloadWolfId)
                && reloadMinions.serializeNBT(reloadRegistries)
                        .getList(PlayerMinionCapabilityImplementation.STORED_MINIONS_KEY, Tag.TAG_COMPOUND).isEmpty();
        if (!adoptedByPlayerRetry) {
            reloadMinions.restoreStoredMinions(reloadOwner);
        }
        SoulWolf adopted = level.getEntity(reloadWolfId) instanceof SoulWolf loaded ? loaded : null;
        check(adopted != null && reloadMinions.getSoulWolfMinions().contains(reloadWolfId),
                adoptedByPlayerRetry
                        ? "normal player-tick retry adopted the existing SoulWolf"
                        : "restoreStoredMinions adopted the existing SoulWolf");
        if (adopted == null) {
            return;
        }

        float expectedMax = 15.0F + RELOADED_SUMMON_LEVEL + PASSIVE_HEALTH_PER_POINT * INITIAL_VITALITY;
        float expectedHealth = expectedMax - INJURY;
        check(OWNER_ID.equals(adopted.getOwnerUUID()) && adopted.isTame(), "adopted wolf remains tamed to its owner");
        check(reloadMinions.getSoulWolfMinions().contains(reloadWolfId), "adoption preserves the UUID in the owner's wolf list");
        check(reloadMinions.serializeNBT(reloadRegistries).getList(PlayerMinionCapabilityImplementation.STORED_MINIONS_KEY,
                Tag.TAG_COMPOUND).isEmpty(), "adoption consumes the stored-world snapshot");
        check(close(adopted.getMaxHealth(), expectedMax, 0.02F), "adoption applies the updated max health and vitality bonus");
        check(close(adopted.getHealth(), expectedHealth, 0.02F), "adoption preserves the absolute health deficit");
        check(close(adopted.getMaxHealth() - adopted.getHealth(), INJURY, 0.02F),
                "adopted wolf retains the same absolute amount of missing health");
        check(close(getAttributeBaseValue(adopted, Attributes.MAX_HEALTH),
                15.0D + RELOADED_SUMMON_LEVEL, 0.01D), "summon skill reapplication updates base max-health attribute");
        check(close(getAttributeBaseValue(adopted, Attributes.ATTACK_DAMAGE),
                2.0D + 0.25D * RELOADED_SUMMON_LEVEL, 0.01D), "summon skill reapplication updates attack damage");
        check(close(getAttributeBaseValue(adopted, Attributes.MOVEMENT_SPEED), 0.4D, 0.001D),
                "adoption retains the SoulWolf movement-speed upgrade");
        check(close(getAttributeBaseValue(adopted, Attributes.ARMOR), 0.35D, 0.001D),
                "adoption retains the SoulWolf armor upgrade");
        check(close(getAttributeBaseValue(adopted, Attributes.FOLLOW_RANGE), 16.0D, 0.001D),
                "adoption retains the SoulWolf follow-range upgrade");
        check(adopted.getFrostbiteLevel() == (int) INITIAL_FROSTBITE,
                "adoption reapplies the Frostbite passive level");
        check(adopted.getIceArmorLevel() == (int) INITIAL_ICE_ARMOR,
                "adoption reapplies the Ice Armor passive level");
        check(server.saveEverything(false, true, true), "dedicated server saved the adopted wolf state");
    }

    static void finishReload(MinecraftServer server) throws Exception {
        verifyReload(server);
        writeReport("soul-wolf-reload");
    }

    private static void writeReport(String phase) throws Exception {
        String report = "SOUL_WOLF_" + phase.toUpperCase().replace('-', '_') + " "
                + (failures.isEmpty() ? "PASS" : "FAIL") + " checks=" + checks.size() + "\n"
                + String.join("\n", checks.stream().map(s -> "CHECK " + s).toList()) + "\n"
                + String.join("\n", failures.stream().map(s -> "FAIL " + s).toList()) + "\n";
        Files.writeString(output.resolve(phase + ".txt"), report, StandardCharsets.UTF_8);
        System.out.println(report);
    }

    private static FakePlayer createOwner(ServerLevel level) {
        FakePlayer owner = FakePlayerFactory.get(level, new GameProfile(OWNER_ID, "SoulWolfHarnessOwner"));
        level.addFreshEntity(owner);
        return owner;
    }

    private static void setSkillLevels(PlayerSkillCapabilityInterface skills, FakePlayer owner,
                                       int summon, int frostbite, int iceArmor, int vitality) {
        HashMap<SkillEnum, Integer> points = new HashMap<>(skills.getSkillsPoints());
        points.put(SkillEnum.SUMMON_SOUL_WOLF, summon);
        points.put(SkillEnum.WOLF_FROSTBITE, frostbite);
        points.put(SkillEnum.WOLF_ICE_ARMOR, iceArmor);
        points.put(SkillEnum.MINION_VITALITY, vitality);
        skills.setSkillsPoints(points, owner);
    }

    private static boolean close(double actual, double expected, double tolerance) {
        return Double.isFinite(actual) && Math.abs(actual - expected) <= tolerance;
    }

    private static double getAttributeBaseValue(SoulWolf wolf, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute) {
        return wolf.getAttribute(attribute).getBaseValue();
    }

    private static CompoundTag findStoredWolf(CompoundTag minionData, UUID wolfId) {
        ListTag stored = minionData.getList(PlayerMinionCapabilityImplementation.STORED_MINIONS_KEY, Tag.TAG_COMPOUND);
        for (int i = 0; i < stored.size(); i++) {
            CompoundTag entry = stored.getCompound(i);
            if (entry.hasUUID("Id") && wolfId.equals(entry.getUUID("Id"))) {
                return entry.getCompound("Data");
            }
        }
        return null;
    }

    private static double getSavedAttributeBase(CompoundTag entityData, String attributeId) {
        ListTag attributes = entityData.getList("attributes", Tag.TAG_COMPOUND);
        for (int i = 0; i < attributes.size(); i++) {
            CompoundTag attribute = attributes.getCompound(i);
            if (attributeId.equals(attribute.getString("id"))) {
                return attribute.getDouble("base");
            }
        }
        return Double.NaN;
    }

    private static void saveNbt(Path path, CompoundTag tag) throws Exception {
        NbtIo.writeCompressed(tag.copy(), path);
    }

    private static CompoundTag readNbt(Path path) throws Exception {
        return NbtIo.readCompressed(path, NbtAccounter.unlimitedHeap());
    }

    private static void check(boolean condition, String description) {
        checks.add((condition ? "PASS " : "FAIL ") + description);
        if (!condition) {
            failures.add(description);
        }
    }

    private static void fail(String description) {
        failures.add(description);
    }
}
