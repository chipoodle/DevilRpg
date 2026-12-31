package com.chipoodle.devilrpg.guard.companion;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * Entity-side persistence of the companion block (design section 11.1). Pure CompoundTag
 * operations so they are headlessly testable: the guard entity is the physical carrier of the
 * companion data, while {@link CompanionRegistry} is the server-wide authority that maps players
 * to guards. Writes are idempotent and never re-roll persisted stats.
 */
public final class CompanionNbt {
    private CompanionNbt() {
    }

    /** True when the tag carries any companion block (recruited or previously recruited). */
    public static boolean hasCompanionData(CompoundTag data) {
        return data != null && data.contains(CompanionTags.OWNER);
    }

    /**
     * Writes the recruitment block on the guard: schema, owner, COMPANION state, chosen
     * specialization and settlement origin. Initial stats are rolled once from the guard UUID and
     * never overwritten by later recruitments or reloads.
     */
    public static void applyRecruitment(CompoundTag data, UUID guardUuid, UUID owner,
            int specialization, BlockPos origin) {
        data.putInt(CompanionTags.SCHEMA, CompanionTags.SCHEMA_VERSION);
        data.putString(CompanionTags.OWNER, owner.toString());
        data.putInt(CompanionTags.STATE, CompanionState.COMPANION);
        if (CompanionSpecialization.isChoice(specialization)) {
            data.putInt(CompanionTags.SPECIALIZATION, specialization);
        } else if (!data.contains(CompanionTags.SPECIALIZATION)) {
            data.putInt(CompanionTags.SPECIALIZATION, CompanionSpecialization.NONE);
        }
        if (!data.contains(CompanionTags.STRENGTH) || !data.contains(CompanionTags.DEXTERITY)
                || !data.contains(CompanionTags.INTELLECT)) {
            int[] stats = CompanionStatsPolicy.rollFromUuid(guardUuid);
            data.putInt(CompanionTags.STRENGTH, stats[0]);
            data.putInt(CompanionTags.DEXTERITY, stats[1]);
            data.putInt(CompanionTags.INTELLECT, stats[2]);
        }
        if (!data.contains(CompanionTags.XP)) {
            data.putInt(CompanionTags.XP, 0);
        }
        if (!data.contains(CompanionTags.ATTRIBUTE_POINTS)) {
            data.putInt(CompanionTags.ATTRIBUTE_POINTS, 0);
        }
        if (origin != null) {
            data.putInt(CompanionTags.ORIGIN_X, origin.getX());
            data.putInt(CompanionTags.ORIGIN_Y, origin.getY());
            data.putInt(CompanionTags.ORIGIN_Z, origin.getZ());
        }
    }

    /** Lifecycle state persisted on the entity; missing or unknown codes read as GARRISON. */
    public static int stateOf(CompoundTag data) {
        int state = data.getInt(CompanionTags.STATE);
        return CompanionState.isValid(state) ? state : CompanionState.GARRISON;
    }

    /** Owner UUID persisted on the entity; malformed or absent values read as empty. */
    public static Optional<UUID> ownerOf(CompoundTag data) {
        return parseUuid(data.getString(CompanionTags.OWNER));
    }

    public static int specializationOf(CompoundTag data) {
        int code = data.getInt(CompanionTags.SPECIALIZATION);
        return CompanionSpecialization.isValid(code) ? code : CompanionSpecialization.NONE;
    }

    /** Persisted stats when all three values exist and respect the budget/bounds; else empty. */
    public static Optional<int[]> statsOf(CompoundTag data) {
        if (!data.contains(CompanionTags.STRENGTH) || !data.contains(CompanionTags.DEXTERITY)
                || !data.contains(CompanionTags.INTELLECT)) {
            return Optional.empty();
        }
        int[] stats = {
                data.getInt(CompanionTags.STRENGTH),
                data.getInt(CompanionTags.DEXTERITY),
                data.getInt(CompanionTags.INTELLECT),
        };
        return CompanionStatsPolicy.isValidTriple(stats) ? Optional.of(stats) : Optional.empty();
    }

    public static int xpOf(CompoundTag data) {
        return Math.max(0, data.getInt(CompanionTags.XP));
    }

    /** Adds combat XP (never negative) and returns the new total. */
    public static int addXp(CompoundTag data, int amount) {
        int total = Math.max(0, xpOf(data) + Math.max(0, amount));
        data.putInt(CompanionTags.XP, total);
        return total;
    }

    public static int attributePointsOf(CompoundTag data) {
        return Math.max(0, data.getInt(CompanionTags.ATTRIBUTE_POINTS));
    }

    public static void setAttributePoints(CompoundTag data, int points) {
        data.putInt(CompanionTags.ATTRIBUTE_POINTS, Math.max(0, points));
    }

    /** Settlement origin recorded at recruitment; absent or partial values read as empty. */
    public static Optional<BlockPos> originOf(CompoundTag data) {
        if (!data.contains(CompanionTags.ORIGIN_X) || !data.contains(CompanionTags.ORIGIN_Y)
                || !data.contains(CompanionTags.ORIGIN_Z)) {
            return Optional.empty();
        }
        return Optional.of(new BlockPos(data.getInt(CompanionTags.ORIGIN_X),
                data.getInt(CompanionTags.ORIGIN_Y), data.getInt(CompanionTags.ORIGIN_Z)));
    }

    /** Mage personal mana; clamped to the documented reserve bounds on read. */
    public static float manaOf(CompoundTag data, float max) {
        float value = data.contains(CompanionTags.MANA) ? data.getFloat(CompanionTags.MANA) : max;
        if (!Float.isFinite(value)) {
            return max;
        }
        return Math.max(0.0F, Math.min(max, value));
    }

    public static void setMana(CompoundTag data, float value, float max) {
        float clamped = Float.isFinite(value) ? Math.max(0.0F, Math.min(max, value)) : max;
        data.putFloat(CompanionTags.MANA, clamped);
    }

    private static Optional<UUID> parseUuid(String raw) {
        if (raw == null || raw.isEmpty()) {
            return Optional.empty();
        }
        try {
            return Optional.of(UUID.fromString(raw.trim().toLowerCase(Locale.ROOT)));
        } catch (IllegalArgumentException malformed) {
            return Optional.empty();
        }
    }
}
