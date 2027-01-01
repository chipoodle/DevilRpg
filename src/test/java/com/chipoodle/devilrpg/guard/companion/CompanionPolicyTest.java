package com.chipoodle.devilrpg.guard.companion;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Contract tests for the guard-companion domain (Fase 2): NBT keys, lifecycle states,
 * specialization codes, recruitment policy order, stat/XP curves, registry invariants and the
 * entity/registry persistence round-trips. Pure headless checks; no client, server or world.
 */
public final class CompanionPolicyTest {
    private static int assertions;

    public static void main(String[] args) {
        tagContract();
        stateContract();
        specializationContract();
        denialMessages();
        recruitmentPolicy();
        statsPolicy();
        xpPolicy();
        registryCore();
        entityNbt();
        registryPersistence();
        followPolicy();
        travelPolicy();
        System.out.println("COMPANION_POLICY_TEST: OK (" + assertions + " assertions)");
    }

    private static void tagContract() {
        check(CompanionTags.SCHEMA_VERSION == 1, "companion schema starts at version 1");
        check(CompanionTags.SCHEMA.equals("DevilRpgCompaneroEsquema"), "schema key is stable");
        check(CompanionTags.OWNER.equals("DevilRpgCompaneroDueno"), "owner key is stable");
        check(CompanionTags.STATE.equals("DevilRpgCompaneroEstado"), "state key is stable");
        check(CompanionTags.SPECIALIZATION.equals("DevilRpgCompaneroEspec"),
                "specialization key is stable and distinct from DevilRpgGuardiaTipo");
        check(CompanionTags.STRENGTH.equals("DevilRpgCompaneroFuerza"), "strength key is stable");
        check(CompanionTags.DEXTERITY.equals("DevilRpgCompaneroDestreza"), "dexterity key is stable");
        check(CompanionTags.INTELLECT.equals("DevilRpgCompaneroInteligencia"),
                "intellect key is stable");
        check(CompanionTags.XP.equals("DevilRpgCompaneroExperiencia"), "xp key is stable");
        check(CompanionTags.ATTRIBUTE_POINTS.equals("DevilRpgCompaneroPuntos"),
                "attribute points key is stable");
        check(CompanionTags.SKILL_CHOICES.equals("DevilRpgCompaneroElecciones"),
                "skill choices key is stable");
        check(CompanionTags.COOLDOWNS.equals("DevilRpgCompaneroEnfriamientos"),
                "cooldowns key is stable");
        check(CompanionTags.ORIGIN_X.equals("DevilRpgCompaneroOrigenX"), "origin X key is stable");
        check(CompanionTags.ORIGIN_Y.equals("DevilRpgCompaneroOrigenY"), "origin Y key is stable");
        check(CompanionTags.ORIGIN_Z.equals("DevilRpgCompaneroOrigenZ"), "origin Z key is stable");
        check(CompanionTags.MANA.equals("DevilRpgCompaneroMana"), "mana key is stable");
        check(CompanionTags.MANA_LAST_CAST.equals("DevilRpgCompaneroManaUltimoHechizo"),
                "mana last-cast key is stable");
    }

    private static void stateContract() {
        check(CompanionState.GARRISON == 0, "garrison state remains 0");
        check(CompanionState.COMPANION == 1, "companion state remains 1");
        check(CompanionState.FALLEN_RESERVED == 2, "fallen-reserved state remains 2");
        check(CompanionState.LOST == 3, "lost state remains 3");
        check(!CompanionState.occupiesPlayerSlot(CompanionState.GARRISON),
                "garrison does not occupy the player slot");
        check(CompanionState.occupiesPlayerSlot(CompanionState.COMPANION),
                "companion occupies the player slot");
        check(CompanionState.occupiesPlayerSlot(CompanionState.FALLEN_RESERVED),
                "fallen-reserved keeps the slot occupied (future resurrection reservation)");
        check(!CompanionState.occupiesPlayerSlot(CompanionState.LOST),
                "lost frees the player slot");
        check(CompanionState.isValid(0) && CompanionState.isValid(3), "valid states are 0..3");
        check(!CompanionState.isValid(4) && !CompanionState.isValid(-1), "unknown states are invalid");
        check(CompanionState.name(CompanionState.COMPANION).equals("companion"),
                "companion state name is stable");
        check(CompanionState.name(99).startsWith("unknown"), "unknown state name is marked");
    }

    private static void specializationContract() {
        check(CompanionSpecialization.NONE == 0, "no specialization remains 0");
        check(CompanionSpecialization.GUERRERO == 1, "guerrero remains 1");
        check(CompanionSpecialization.ARQUERO == 2, "arquero remains 2");
        check(CompanionSpecialization.MAGO == 3, "mago remains 3");
        check(!CompanionSpecialization.isChoice(CompanionSpecialization.NONE),
                "none is not a player choice");
        check(CompanionSpecialization.isChoice(CompanionSpecialization.GUERRERO)
                && CompanionSpecialization.isChoice(CompanionSpecialization.ARQUERO)
                && CompanionSpecialization.isChoice(CompanionSpecialization.MAGO),
                "the three classes are player choices");
        check(!CompanionSpecialization.isChoice(4), "code 4 is not a choice");
        check(CompanionSpecialization.isValid(3) && !CompanionSpecialization.isValid(4),
                "valid specialization codes are 0..3");
        check(CompanionSpecialization.name(CompanionSpecialization.MAGO).equals("mago"),
                "mago name is stable");
    }

    private static void denialMessages() {
        check(CompanionRecruitmentService.denialMessage(CompanionRecruitmentPolicy.Decision.ACCEPTED).isEmpty(),
                "accepted carries no denial message");
        for (CompanionRecruitmentPolicy.Decision decision : CompanionRecruitmentPolicy.Decision.values()) {
            if (decision != CompanionRecruitmentPolicy.Decision.ACCEPTED) {
                check(!CompanionRecruitmentService.denialMessage(decision).isEmpty(),
                        decision + " carries a frozen denial message");
            }
        }
        check(CompanionRecruitmentService
                        .denialMessage(CompanionRecruitmentPolicy.Decision.PLAYER_HAS_COMPANION)
                        .contains("compañero"),
                "the player-has-companion message mentions the companion slot");
        check(CompanionSpecialization.displayName(CompanionSpecialization.NONE).equals("Ninguna"),
                "none label is stable");
        check(CompanionSpecialization.displayName(CompanionSpecialization.GUERRERO).equals("Guerrero"),
                "guerrero label is stable");
        check(CompanionSpecialization.displayName(CompanionSpecialization.ARQUERO).equals("Arquero"),
                "arquero label is stable");
        check(CompanionSpecialization.displayName(CompanionSpecialization.MAGO).equals("Mago"),
                "mago label is stable");
        check(CompanionSpecialization.displayName(42).equals("Desconocida"),
                "unknown codes are marked instead of thrown");
    }

    private static void recruitmentPolicy() {
        check(CompanionRecruitmentPolicy.INTERACTION_RANGE_SQR == 64.0D,
                "interaction range is 8 blocks squared as the starting point");
        check(CompanionRecruitmentPolicy.accepted(CompanionRecruitmentPolicy.evaluate(
                CompanionRecruitmentPolicy.Facts.eligibleAndFree())),
                "eligible free garrison guard is accepted");
        check(CompanionRecruitmentPolicy.evaluate(new CompanionRecruitmentPolicy.Facts(
                false, true, CompanionState.GARRISON, false, false, false, false, true))
                == CompanionRecruitmentPolicy.Decision.GUARD_NOT_SETTLEMENT_GUARD,
                "vanilla villager is rejected");
        check(CompanionRecruitmentPolicy.evaluate(new CompanionRecruitmentPolicy.Facts(
                true, false, CompanionState.GARRISON, false, false, false, false, true))
                == CompanionRecruitmentPolicy.Decision.GUARD_DEAD_OR_REMOVED,
                "dead or removed guard is rejected");
        check(CompanionRecruitmentPolicy.evaluate(new CompanionRecruitmentPolicy.Facts(
                true, true, CompanionState.GARRISON, false, false, false, false, false))
                == CompanionRecruitmentPolicy.Decision.OUT_OF_RANGE,
                "out-of-range player is rejected");
        check(CompanionRecruitmentPolicy.evaluate(new CompanionRecruitmentPolicy.Facts(
                true, true, CompanionState.COMPANION, false, false, false, false, true))
                == CompanionRecruitmentPolicy.Decision.GUARD_NOT_IN_GARRISON,
                "already-recruited guard state is rejected");
        check(CompanionRecruitmentPolicy.evaluate(new CompanionRecruitmentPolicy.Facts(
                true, true, CompanionState.GARRISON, true, false, false, false, true))
                == CompanionRecruitmentPolicy.Decision.GUARD_ALREADY_CLAIMED,
                "guard with owner tag is rejected");
        check(CompanionRecruitmentPolicy.evaluate(new CompanionRecruitmentPolicy.Facts(
                true, true, CompanionState.GARRISON, false, true, false, false, true))
                == CompanionRecruitmentPolicy.Decision.GUARD_ALREADY_CLAIMED,
                "guard claimed in the registry is rejected");
        check(CompanionRecruitmentPolicy.evaluate(new CompanionRecruitmentPolicy.Facts(
                true, true, CompanionState.GARRISON, false, false, true, false, true))
                == CompanionRecruitmentPolicy.Decision.PLAYER_HAS_COMPANION,
                "player with an active companion is rejected");
        check(CompanionRecruitmentPolicy.evaluate(new CompanionRecruitmentPolicy.Facts(
                true, true, CompanionState.GARRISON, false, false, false, true, true))
                == CompanionRecruitmentPolicy.Decision.PLAYER_HAS_RESERVED,
                "player with a reserved slot is rejected");
        // Deterministic order: guard validity before player slot; range before claims.
        check(CompanionRecruitmentPolicy.evaluate(new CompanionRecruitmentPolicy.Facts(
                true, true, CompanionState.GARRISON, false, false, true, false, false))
                == CompanionRecruitmentPolicy.Decision.OUT_OF_RANGE,
                "range is evaluated before the player slot");
        check(CompanionRecruitmentPolicy.evaluate(new CompanionRecruitmentPolicy.Facts(
                true, true, CompanionState.COMPANION, false, false, true, false, true))
                == CompanionRecruitmentPolicy.Decision.GUARD_NOT_IN_GARRISON,
                "guard state is evaluated before the player slot");
        check(!CompanionRecruitmentPolicy.accepted(
                CompanionRecruitmentPolicy.Decision.PLAYER_HAS_COMPANION),
                "only ACCEPTED is accepted");
    }

    private static void statsPolicy() {
        check(CompanionStatsPolicy.BUDGET == 15, "initial stat budget is 15");
        check(CompanionStatsPolicy.MIN == 4 && CompanionStatsPolicy.MAX == 6,
                "stat values stay within 4..6");
        List<int[]> triples = CompanionStatsPolicy.validTriples();
        check(triples.size() == 7, "budget 15 with values 4..6 yields exactly 7 triples");
        for (int[] triple : triples) {
            check(CompanionStatsPolicy.isValidTriple(triple),
                    "enumerated triple " + Arrays.toString(triple) + " respects budget and bounds");
        }
        check(!CompanionStatsPolicy.isValidTriple(null), "null stats are invalid");
        check(!CompanionStatsPolicy.isValidTriple(new int[] {4, 5, 5}), "wrong budget is invalid");
        check(!CompanionStatsPolicy.isValidTriple(new int[] {3, 6, 6}), "below-min value is invalid");
        check(!CompanionStatsPolicy.isValidTriple(new int[] {7, 4, 4}), "above-max value is invalid");
        check(!CompanionStatsPolicy.isValidTriple(new int[] {5, 5}), "wrong arity is invalid");
        UUID guard = UUID.nameUUIDFromBytes("guard-stats-seed".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        int[] rolled = CompanionStatsPolicy.rollFromUuid(guard);
        int[] again = CompanionStatsPolicy.rollFromUuid(guard);
        check(CompanionStatsPolicy.isValidTriple(rolled), "rolled stats are valid");
        check(Arrays.equals(rolled, again), "the same guard UUID always rolls the same stats");
        int[] expected = triples.get(Math.floorMod(guard.hashCode(), triples.size()));
        check(Arrays.equals(rolled, expected), "the roll maps deterministically onto the enumeration");
        int distinct = 0;
        boolean[] seen = new boolean[triples.size()];
        for (int i = 0; i < 200; i++) {
            int[] sample = CompanionStatsPolicy.rollFromUuid(new UUID(0L, (long) i));
            check(CompanionStatsPolicy.isValidTriple(sample), "sample roll " + i + " is valid");
            int index = -1;
            for (int t = 0; t < triples.size(); t++) {
                if (Arrays.equals(triples.get(t), sample)) {
                    index = t;
                    break;
                }
            }
            check(index >= 0, "every sample roll maps onto the enumeration");
            if (!seen[index]) {
                seen[index] = true;
                distinct++;
            }
        }
        check(distinct >= 5, "200 deterministic UUIDs exercise at least 5 of the 7 triples, got "
                + distinct);
    }

    private static void xpPolicy() {
        check(CompanionXpPolicy.MAX_LEVEL == 9, "tree cap is level 9");
        check(CompanionXpPolicy.XP_PER_KILL == 10, "a credited kill grants 10 XP");
        check(CompanionXpPolicy.xpToReachLevel(1) == 0, "level 1 requires no XP");
        check(CompanionXpPolicy.xpToReachLevel(2) == 20, "level 2 requires 20 XP");
        check(CompanionXpPolicy.xpToReachLevel(9) == 720, "level 9 requires 720 XP");
        check(CompanionXpPolicy.xpToReachLevel(0) == 0, "level 0 clamps to the level-1 cost");
        check(CompanionXpPolicy.xpToReachLevel(99) == 720, "levels above the cap clamp");
        check(CompanionXpPolicy.levelFromXp(0) == 1, "no XP is level 1");
        check(CompanionXpPolicy.levelFromXp(19) == 1, "19 XP is still level 1");
        check(CompanionXpPolicy.levelFromXp(20) == 2, "20 XP reaches level 2");
        check(CompanionXpPolicy.levelFromXp(59) == 2, "59 XP is still level 2");
        check(CompanionXpPolicy.levelFromXp(60) == 3, "60 XP reaches level 3");
        check(CompanionXpPolicy.levelFromXp(719) == 8, "719 XP is still level 8");
        check(CompanionXpPolicy.levelFromXp(720) == 9, "720 XP reaches the level-9 cap");
        check(CompanionXpPolicy.levelFromXp(100000) == 9, "XP beyond the cap stays at level 9");
        check(CompanionXpPolicy.levelFromXp(-50) == 1, "negative XP clamps to level 1");
        check(CompanionXpPolicy.attributePoints(1) == 0, "level 1 grants no points");
        check(CompanionXpPolicy.attributePoints(2) == 1, "level 2 grants one point");
        check(CompanionXpPolicy.attributePoints(9) == 8, "level 9 grants eight points total");
        check(CompanionXpPolicy.attributePoints(0) == 0 && CompanionXpPolicy.attributePoints(99) == 8,
                "attribute points clamp at both ends");
        check(CompanionXpPolicy.levelIncreased(0, 20), "crossing a threshold increases the level");
        check(!CompanionXpPolicy.levelIncreased(20, 21), "gaining XP within a level does not");
        check(!CompanionXpPolicy.levelIncreased(30, 10), "XP never decreases the level");
        check(CompanionXpPolicy.isMilestone(1) && CompanionXpPolicy.isMilestone(3)
                && CompanionXpPolicy.isMilestone(6) && CompanionXpPolicy.isMilestone(9),
                "milestones are 1, 3, 6 and 9");
        check(!CompanionXpPolicy.isMilestone(2) && !CompanionXpPolicy.isMilestone(5),
                "non-milestone levels are rejected");
        check(CompanionXpPolicy.MILESTONES.length == 4, "exactly four choice milestones");
    }

    private static void registryCore() {
        UUID alice = UUID.nameUUIDFromBytes("alice".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        UUID bob = UUID.nameUUIDFromBytes("bob".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        UUID guard1 = UUID.nameUUIDFromBytes("guard1".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        UUID guard2 = UUID.nameUUIDFromBytes("guard2".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        UUID guard3 = UUID.nameUUIDFromBytes("guard3".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        CompanionRegistryCore core = new CompanionRegistryCore();
        check(core.size() == 0, "fresh registry is empty");
        check(core.tryAcquire(new CompanionRecord(alice, guard1, CompanionState.COMPANION,
                CompanionSpecialization.GUERRERO, new BlockPos(1, 2, 3))),
                "first recruitment is accepted");
        check(core.recordFor(alice).isPresent(), "the owner record exists");
        check(core.recordFor(alice).get().state() == CompanionState.COMPANION,
                "the record starts as COMPANION");
        check(core.recordFor(alice).get().origin().equals(new BlockPos(1, 2, 3)),
                "the settlement origin is kept");
        check(core.findByGuard(guard1).isPresent(), "the guard index resolves its owner");
        check(core.findByGuard(guard1).get().owner().equals(alice), "the guard maps to alice");
        check(!core.tryAcquire(new CompanionRecord(alice, guard2, CompanionState.COMPANION,
                CompanionSpecialization.ARQUERO, null)),
                "a second companion for the same player is rejected");
        check(!core.tryAcquire(new CompanionRecord(bob, guard1, CompanionState.COMPANION,
                CompanionSpecialization.MAGO, null)),
                "another player cannot claim a guarded companion");
        check(core.tryAcquire(new CompanionRecord(bob, guard2, CompanionState.COMPANION,
                CompanionSpecialization.MAGO, null)),
                "two different players each keep one companion");
        check(core.size() == 2, "the registry holds exactly two records");
        check(!core.tryAcquire(null), "null candidate is rejected");
        check(!core.tryAcquire(new CompanionRecord(null, guard3, CompanionState.COMPANION,
                CompanionSpecialization.NONE, null)), "null owner is rejected");
        check(!core.tryAcquire(new CompanionRecord(alice, null, CompanionState.COMPANION,
                CompanionSpecialization.NONE, null)), "null guard is rejected");
        check(!core.tryAcquire(new CompanionRecord(alice, guard3, CompanionState.GARRISON,
                CompanionSpecialization.NONE, null)), "garrison state cannot be acquired");
        check(!core.tryAcquire(new CompanionRecord(alice, guard3, CompanionState.LOST,
                CompanionSpecialization.NONE, null)), "lost state cannot be acquired");
        check(!core.tryAcquire(new CompanionRecord(alice, guard3, CompanionState.COMPANION, 9, null)),
                "invalid specialization is rejected");
        check(!core.tryAcquire(new CompanionRecord(alice, guard1, CompanionState.COMPANION,
                CompanionSpecialization.NONE, null)),
                "re-recruiting the player's own current companion is rejected");
        check(!core.markLost(bob, guard1), "markLost with a mismatched guard fails");
        check(!core.markLost(UUID.randomUUID(), guard1), "markLost with an unknown owner fails");
        check(core.markLost(alice, guard1), "markLost on the active record succeeds");
        check(core.recordFor(alice).get().state() == CompanionState.LOST, "the record turns LOST");
        check(core.findByGuard(guard1).isPresent(), "the LOST guard stays indexed for audit");
        check(core.tryAcquire(new CompanionRecord(alice, guard3, CompanionState.COMPANION,
                CompanionSpecialization.ARQUERO, null)),
                "a lost record frees the player slot");
        check(!core.markLost(alice, guard1), "markLost on an already-LOST record fails");
        check(core.setPendingTravel(guard3, "minecraft:the_nether"),
                "pending travel can be set on an active record");
        check(core.recordFor(alice).get().pendingTravelDimension().equals("minecraft:the_nether"),
                "the pending dimension is visible");
        check(core.setPendingTravel(guard3, null), "pending travel can be cleared");
        check(core.recordFor(alice).get().pendingTravelDimension() == null,
                "the cleared pending travel is null");
        check(!core.setPendingTravel(UUID.randomUUID(), "x"), "pending travel on unknown guard fails");
        core.loadFrom(List.of(new CompanionRecord(bob, guard2, CompanionState.COMPANION,
                CompanionSpecialization.MAGO, null),
                new CompanionRecord(alice, guard1, CompanionState.LOST,
                        CompanionSpecialization.NONE, null)));
        check(core.size() == 2, "loadFrom replaces the previous content");
        check(core.recordFor(alice).get().state() == CompanionState.LOST,
                "LOST audit records survive loadFrom");
        core.loadFrom(List.of(new CompanionRecord(alice, guard9(), CompanionState.COMPANION,
                7, null)));
        check(core.size() == 0, "loadFrom skips invalid entries");
    }

    private static UUID guard9() {
        return UUID.nameUUIDFromBytes("guard9".getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    private static void entityNbt() {
        UUID guard = UUID.nameUUIDFromBytes("entity-guard".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        UUID owner = UUID.nameUUIDFromBytes("entity-owner".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        CompoundTag data = new CompoundTag();
        check(!CompanionNbt.hasCompanionData(data), "a fresh tag carries no companion data");
        check(CompanionNbt.stateOf(data) == CompanionState.GARRISON, "missing state reads GARRISON");
        check(CompanionNbt.ownerOf(data).isEmpty(), "missing owner reads empty");
        check(CompanionNbt.specializationOf(data) == CompanionSpecialization.NONE,
                "missing specialization reads NONE");
        check(CompanionNbt.statsOf(data).isEmpty(), "missing stats read empty");
        check(CompanionNbt.xpOf(data) == 0, "missing XP reads 0");
        check(CompanionNbt.attributePointsOf(data) == 0, "missing points read 0");
        check(CompanionNbt.originOf(data).isEmpty(), "missing origin reads empty");
        CompanionNbt.applyRecruitment(data, guard, owner, CompanionSpecialization.ARQUERO,
                new BlockPos(10, 20, 30));
        check(CompanionNbt.hasCompanionData(data), "recruitment writes the companion block");
        check(data.getInt(CompanionTags.SCHEMA) == CompanionTags.SCHEMA_VERSION,
                "recruitment stamps the schema");
        check(CompanionNbt.stateOf(data) == CompanionState.COMPANION, "state becomes COMPANION");
        check(CompanionNbt.ownerOf(data).orElseThrow().equals(owner), "owner round-trips");
        check(CompanionNbt.specializationOf(data) == CompanionSpecialization.ARQUERO,
                "specialization round-trips");
        int[] stats = CompanionNbt.statsOf(data).orElseThrow();
        check(Arrays.equals(stats, CompanionStatsPolicy.rollFromUuid(guard)),
                "persisted stats equal the deterministic guard roll");
        check(CompanionNbt.xpOf(data) == 0 && CompanionNbt.attributePointsOf(data) == 0,
                "recruitment initializes XP and points at zero");
        check(CompanionNbt.originOf(data).orElseThrow().equals(new BlockPos(10, 20, 30)),
                "origin round-trips");
        UUID secondOwner = UUID.nameUUIDFromBytes("second-owner".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        CompanionNbt.applyRecruitment(data, guard, secondOwner, CompanionSpecialization.MAGO, null);
        check(Arrays.equals(CompanionNbt.statsOf(data).orElseThrow(), stats),
                "stats are never re-rolled by a second recruitment");
        check(CompanionNbt.ownerOf(data).orElseThrow().equals(secondOwner),
                "a second recruitment updates the owner");
        CompanionNbt.applyRecruitment(data, guard, secondOwner, 42, null);
        check(CompanionNbt.specializationOf(data) == CompanionSpecialization.MAGO,
                "an invalid specialization choice is not persisted");
        CompoundTag invalidState = new CompoundTag();
        invalidState.putInt(CompanionTags.STATE, 99);
        check(CompanionNbt.stateOf(invalidState) == CompanionState.GARRISON,
                "unknown persisted state reads GARRISON");
        CompoundTag malformed = new CompoundTag();
        malformed.putString(CompanionTags.OWNER, "not-a-uuid");
        check(CompanionNbt.ownerOf(malformed).isEmpty(), "malformed owner UUID reads empty");
        check(CompanionNbt.addXp(data, 25) == 25, "addXp accumulates");
        check(CompanionNbt.addXp(data, -100) == 25, "negative XP never decreases the total");
        check(CompanionNbt.xpOf(data) == 25, "XP persists through reads");
        CompanionNbt.setAttributePoints(data, 3);
        check(CompanionNbt.attributePointsOf(data) == 3, "attribute points persist");
        CompanionNbt.setAttributePoints(data, -5);
        check(CompanionNbt.attributePointsOf(data) == 0, "negative points clamp to zero");
        check(CompanionNbt.manaOf(data, 100.0F) == 100.0F, "missing mana reads the maximum");
        CompanionNbt.setMana(data, 150.0F, 100.0F);
        check(CompanionNbt.manaOf(data, 100.0F) == 100.0F, "mana above the maximum clamps");
        CompanionNbt.setMana(data, -3.0F, 100.0F);
        check(CompanionNbt.manaOf(data, 100.0F) == 0.0F, "negative mana clamps to zero");
        CompanionNbt.setMana(data, Float.NaN, 100.0F);
        check(CompanionNbt.manaOf(data, 100.0F) == 100.0F, "NaN mana falls back to the maximum");
        CompoundTag partialOrigin = new CompoundTag();
        partialOrigin.putInt(CompanionTags.ORIGIN_X, 1);
        check(CompanionNbt.originOf(partialOrigin).isEmpty(),
                "a partial origin triple reads as empty");
    }

    private static void registryPersistence() {
        UUID alice = UUID.nameUUIDFromBytes("persist-alice".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        UUID bob = UUID.nameUUIDFromBytes("persist-bob".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        UUID guard1 = UUID.nameUUIDFromBytes("persist-guard1".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        UUID guard2 = UUID.nameUUIDFromBytes("persist-guard2".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        CompanionRegistry registry = new CompanionRegistry();
        check(registry.tryAcquire(new CompanionRecord(alice, guard1, CompanionState.COMPANION,
                CompanionSpecialization.GUERRERO, new BlockPos(-5, 64, 7))),
                "registry accepts the first record");
        check(registry.tryAcquire(new CompanionRecord(bob, guard2, CompanionState.FALLEN_RESERVED,
                CompanionSpecialization.MAGO, null)),
                "registry accepts a reserved record");
        check(registry.setPendingTravel(guard1, "minecraft:the_end"),
                "registry records pending travel");
        check(registry.size() == 2, "registry holds two records");
        CompoundTag tag = registry.save(new CompoundTag(), null);
        check(tag.getInt("Schema") == CompanionTags.SCHEMA_VERSION, "saved schema is version 1");
        CompanionRegistry loaded = CompanionRegistry.load(tag, null);
        check(loaded.size() == 2, "the round-trip restores both records");
        CompanionRecord aliceRecord = loaded.recordFor(alice).orElseThrow();
        check(aliceRecord.guard().equals(guard1), "owner maps to the right guard");
        check(aliceRecord.state() == CompanionState.COMPANION, "state round-trips");
        check(aliceRecord.specialization() == CompanionSpecialization.GUERRERO,
                "specialization round-trips");
        check(aliceRecord.origin().equals(new BlockPos(-5, 64, 7)), "origin round-trips");
        check("minecraft:the_end".equals(aliceRecord.pendingTravelDimension()),
                "pending travel round-trips");
        CompanionRecord bobRecord = loaded.recordFor(bob).orElseThrow();
        check(bobRecord.state() == CompanionState.FALLEN_RESERVED, "reserved state round-trips");
        check(bobRecord.origin() == null, "a null origin stays null");
        check(bobRecord.pendingTravelDimension() == null, "a null pending travel stays null");
        check(loaded.findByGuard(guard2).orElseThrow().owner().equals(bob),
                "the guard index round-trips");
        CompoundTag again = loaded.save(new CompoundTag(), null);
        CompanionRegistry twice = CompanionRegistry.load(again, null);
        check(twice.size() == 2, "save/load is idempotent");
        check(twice.recordFor(alice).orElseThrow().equals(aliceRecord),
                "records are equal after a second round-trip");
        CompanionRegistry empty = CompanionRegistry.load(new CompoundTag(), null);
        check(empty.size() == 0, "an empty tag loads as an empty registry");
        CompoundTag foreignSchema = new CompoundTag();
        foreignSchema.putInt("Schema", 999);
        check(CompanionRegistry.load(foreignSchema, null).size() == 0,
                "an unknown schema loads as empty instead of corrupting");
        CompoundTag corrupt = new CompoundTag();
        net.minecraft.nbt.ListTag records = new net.minecraft.nbt.ListTag();
        CompoundTag bad = new CompoundTag();
        bad.putString("Owner", "broken");
        bad.putString("Guard", guard2.toString());
        records.add(bad);
        CompoundTag good = new CompoundTag();
        good.putString("Owner", alice.toString());
        good.putString("Guard", guard1.toString());
        good.putInt("State", CompanionState.COMPANION);
        good.putInt("Spec", CompanionSpecialization.ARQUERO);
        records.add(good);
        corrupt.put("Records", records);
        CompanionRegistry repaired = CompanionRegistry.load(corrupt, null);
        check(repaired.size() == 1, "corrupt entries are skipped and valid ones load");
        check(repaired.recordFor(alice).isPresent(), "the valid entry survives");
        // LOST audit survives persistence but never blocks a new claim after reload.
        CompanionRegistry lostRegistry = new CompanionRegistry();
        lostRegistry.tryAcquire(new CompanionRecord(alice, guard1, CompanionState.COMPANION,
                CompanionSpecialization.NONE, null));
        lostRegistry.markLost(alice, guard1);
        CompanionRegistry restoredLost = CompanionRegistry.load(lostRegistry.save(new CompoundTag(), null), null);
        check(restoredLost.recordFor(alice).orElseThrow().state() == CompanionState.LOST,
                "LOST records survive the persistence round-trip");
        check(restoredLost.tryAcquire(new CompanionRecord(alice, guard2, CompanionState.COMPANION,
                CompanionSpecialization.NONE, null)),
                "a restored LOST record still frees the player slot");
        Optional<CompanionRecord> none = restoredLost.recordFor(UUID.randomUUID());
        check(none.isEmpty(), "unknown owners read as empty");
    }

    private static void check(boolean condition, String description) {
        assertions++;
        if (!condition) {
            throw new AssertionError(description);
        }
    }

    private static void followPolicy() {
        net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> overworld =
                net.minecraft.world.level.Level.OVERWORLD;
        net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> nether =
                net.minecraft.world.level.Level.NETHER;

        // Test 1: Owner offline → IDLE.
        check(CompanionFollowPolicy.decide(false, false, null, overworld,
                new BlockPos(0, 64, 0), new BlockPos(10, 64, 0)) == CompanionFollowPolicy.Action.IDLE,
                "owner offline → guard idles");

        // Test 2: Owner dead → IDLE.
        check(CompanionFollowPolicy.decide(true, true, overworld, overworld,
                new BlockPos(0, 64, 0), new BlockPos(10, 64, 0)) == CompanionFollowPolicy.Action.IDLE,
                "owner dead → guard idles");

        // Test 3: Owner in a different dimension → IDLE (travel is owned by the travel service).
        check(CompanionFollowPolicy.decide(true, false, nether, overworld,
                new BlockPos(0, 64, 0), new BlockPos(10, 64, 0)) == CompanionFollowPolicy.Action.IDLE,
                "owner in different dimension → guard idles");

        // Test 4: Owner online, same dimension, within stop distance (≤3 blocks) → STOP.
        check(CompanionFollowPolicy.decide(true, false, overworld, overworld,
                new BlockPos(0, 64, 0), new BlockPos(2, 64, 0)) == CompanionFollowPolicy.Action.STOP,
                "owner within stop distance → guard stops");

        // Test 5: Owner online, same dimension, between stop and leash (4–63 blocks) → WALK_TO_OWNER.
        check(CompanionFollowPolicy.decide(true, false, overworld, overworld,
                new BlockPos(0, 64, 0), new BlockPos(10, 64, 0)) == CompanionFollowPolicy.Action.WALK_TO_OWNER,
                "owner at follow distance → guard walks");

        // Test 6: Owner beyond the hard leash (>64 blocks) → STOP (give up chasing).
        check(CompanionFollowPolicy.decide(true, false, overworld, overworld,
                new BlockPos(0, 64, 0), new BlockPos(100, 64, 0)) == CompanionFollowPolicy.Action.STOP,
                "owner beyond leash → guard stops chasing");

        // Test 7: Convenience method matches decide().
        check(CompanionFollowPolicy.shouldWalkToOwner(true, false, overworld, overworld,
                new BlockPos(0, 64, 0), new BlockPos(10, 64, 0)),
                "shouldWalkToOwner matches WALK_TO_OWNER");
        check(!CompanionFollowPolicy.shouldWalkToOwner(false, false, null, overworld,
                new BlockPos(0, 64, 0), new BlockPos(10, 64, 0)),
                "shouldWalkToOwner false when owner offline");
        check(!CompanionFollowPolicy.shouldWalkToOwner(true, false, overworld, overworld,
                new BlockPos(0, 64, 0), new BlockPos(2, 64, 0)),
                "shouldWalkToOwner false when within stop distance");

        // Test 8: Edge case — guard and owner at the same position (distance 0) → STOP.
        check(CompanionFollowPolicy.decide(true, false, overworld, overworld,
                new BlockPos(100, 64, 100), new BlockPos(100, 64, 100)) == CompanionFollowPolicy.Action.STOP,
                "guard and owner at same position → stop");

        // Test 9: Leash boundary — 63 blocks (3969 sq < 4096) still walks; 65 blocks (4225 sq) stops.
        check(CompanionFollowPolicy.decide(true, false, overworld, overworld,
                new BlockPos(0, 64, 0), new BlockPos(63, 64, 0)) == CompanionFollowPolicy.Action.WALK_TO_OWNER,
                "owner at 63 blocks → still walks");
        check(CompanionFollowPolicy.decide(true, false, overworld, overworld,
                new BlockPos(0, 64, 0), new BlockPos(65, 64, 0)) == CompanionFollowPolicy.Action.STOP,
                "owner at 65 blocks → stops");

        // Test 10: Stop-distance boundary — 3 blocks (9 sq) stops; 4 blocks (16 sq) walks.
        check(CompanionFollowPolicy.decide(true, false, overworld, overworld,
                new BlockPos(0, 64, 0), new BlockPos(3, 64, 0)) == CompanionFollowPolicy.Action.STOP,
                "owner at exactly 3 blocks → stops");
        check(CompanionFollowPolicy.decide(true, false, overworld, overworld,
                new BlockPos(0, 64, 0), new BlockPos(4, 64, 0)) == CompanionFollowPolicy.Action.WALK_TO_OWNER,
                "owner at 4 blocks → walks");

        // Test 11: Vertical separation does not block following (dx/dz only): same x/z, different y.
        check(CompanionFollowPolicy.decide(true, false, overworld, overworld,
                new BlockPos(10, 64, 10), new BlockPos(10, 100, 10)) == CompanionFollowPolicy.Action.STOP,
                "same x/z different y → distance 0 → stop");

        // Test 12: Diagonal distance counts both axes: 3-4-5 → 25 sq > 9 (stop) and < 4096 (leash) → WALK.
        check(CompanionFollowPolicy.decide(true, false, overworld, overworld,
                new BlockPos(0, 64, 0), new BlockPos(3, 64, 4)) == CompanionFollowPolicy.Action.WALK_TO_OWNER,
                "3-4-5 diagonal (25 sq) → walks");
    }

    private static void travelPolicy() {
        // Rule 1: only COMPANION records travel; everything else is skipped.
        check(CompanionTravelPolicy.decide(false, true, false, true, false, false, 0)
                == CompanionTravelPolicy.Action.SKIP, "non-companion record → skip");

        // Rule 2: offline or dead owner never triggers travel, even with a loaded guard elsewhere.
        check(CompanionTravelPolicy.decide(true, false, false, true, false, false, 0)
                == CompanionTravelPolicy.Action.SKIP, "owner offline → skip");
        check(CompanionTravelPolicy.decide(true, true, true, true, false, false, 0)
                == CompanionTravelPolicy.Action.SKIP, "owner dead → skip");

        // Rule 3: guard already loaded with the owner → nothing to do; stale pending flag clears.
        check(CompanionTravelPolicy.decide(true, true, false, true, true, false, 0)
                == CompanionTravelPolicy.Action.SKIP, "guard with owner, no pending → skip");
        check(CompanionTravelPolicy.decide(true, true, false, true, true, true, 3)
                == CompanionTravelPolicy.Action.CLEAR_PENDING, "guard with owner, stale pending → clear");

        // Rule 4: guard loaded in another dimension → travel now.
        check(CompanionTravelPolicy.decide(true, true, false, true, false, false, 0)
                == CompanionTravelPolicy.Action.TRAVEL_NOW, "guard in another dimension → travel now");
        check(CompanionTravelPolicy.shouldTravelNow(true, true, false, true, false, false, 0),
                "shouldTravelNow matches TRAVEL_NOW");

        // Rule 5: guard not loaded → mark pending within budget; exhaust → give up.
        check(CompanionTravelPolicy.decide(true, true, false, false, false, false, 0)
                == CompanionTravelPolicy.Action.MARK_PENDING, "guard unloaded → mark pending");
        check(CompanionTravelPolicy.decide(true, true, false, false, false, true, 4)
                == CompanionTravelPolicy.Action.MARK_PENDING, "pending below budget → mark pending");
        check(CompanionTravelPolicy.decide(true, true, false, false, false, true, 9)
                == CompanionTravelPolicy.Action.MARK_PENDING, "attempts=9 (max-1) → still pending");
        check(CompanionTravelPolicy.decide(true, true, false, false, false, true, 10)
                == CompanionTravelPolicy.Action.GIVE_UP, "attempts=10 (max) → give up");
        check(CompanionTravelPolicy.decide(true, true, false, false, false, true, 99)
                == CompanionTravelPolicy.Action.GIVE_UP, "attempts beyond max → give up");

        // Priority: unavailable owner wins over an unload guard (no pending spam while offline).
        check(CompanionTravelPolicy.decide(true, false, false, false, false, false, 0)
                == CompanionTravelPolicy.Action.SKIP, "offline owner beats unloaded-guard rule");
        // Priority: loaded-with-owner wins over pending staleness check ordering.
        check(CompanionTravelPolicy.decide(true, true, false, true, true, true, 10)
                == CompanionTravelPolicy.Action.CLEAR_PENDING,
                "guard with owner clears pending even at attempt max");

        // Pending flag never duplicates the entity: TRAVEL_NOW is only for a loaded guard elsewhere.
        check(CompanionTravelPolicy.decide(true, true, false, false, true, false, 0)
                == CompanionTravelPolicy.Action.MARK_PENDING,
                "guardWithOwner without guardLoaded is inconsistent → pending, not travel");
    }

    private CompanionPolicyTest() {
    }
}
