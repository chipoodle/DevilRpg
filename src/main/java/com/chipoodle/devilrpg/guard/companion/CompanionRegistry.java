package com.chipoodle.devilrpg.guard.companion;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Server-wide persistent authority of the companion links (design section 11.1), stored as
 * SavedData in the Overworld dimension storage, which is always loaded on a running server. The
 * registry answers "who owns which guard" and "does this player still have a free slot" without
 * scanning entities or chunks, so ownership survives reloads, disconnects and dimension changes.
 *
 * <p>The guard entity keeps a mirror block ({@link CompanionNbt}) for its own identity; this
 * registry is the side that repairs the link when the entity is missing and the side that enforces
 * the one-companion-per-player limit at recruitment confirmation.
 */
public final class CompanionRegistry extends SavedData {
    private static final String FILE_ID = "devilrpg_guard_companions";
    private static final String SCHEMA_KEY = "Schema";
    private static final String RECORDS_KEY = "Records";
    private static final String OWNER_KEY = "Owner";
    private static final String GUARD_KEY = "Guard";
    private static final String STATE_KEY = "State";
    private static final String SPEC_KEY = "Spec";
    private static final String ORIGIN_KEY = "Origin";
    private static final String PENDING_TRAVEL_KEY = "PendingDim";

    private final CompanionRegistryCore core = new CompanionRegistryCore();

    /**
     * Resolves the registry through the Overworld storage. Returns null when the Overworld level
     * is not available (never on a running server); callers must treat null as
     * REGISTRY_UNAVAILABLE and refuse the operation instead of guessing.
     */
    @Nullable
    public static CompanionRegistry get(MinecraftServer server) {
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        return overworld == null ? null : get(overworld);
    }

    public static CompanionRegistry get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(CompanionRegistry::new, CompanionRegistry::load),
                FILE_ID);
    }

    public static CompanionRegistry load(CompoundTag tag, HolderLookup.Provider registries) {
        CompanionRegistry registry = new CompanionRegistry();
        int schema = tag.contains(SCHEMA_KEY) ? tag.getInt(SCHEMA_KEY) : CompanionTags.SCHEMA_VERSION;
        if (schema != CompanionTags.SCHEMA_VERSION) {
            // Forward compatibility: unknown schemas load as empty instead of corrupting the maps.
            return registry;
        }
        List<CompanionRecord> records = new ArrayList<>();
        ListTag list = tag.getList(RECORDS_KEY, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            Optional<UUID> owner = parseUuid(entry.getString(OWNER_KEY));
            Optional<UUID> guard = parseUuid(entry.getString(GUARD_KEY));
            if (owner.isEmpty() || guard.isEmpty()) {
                continue;
            }
            int state = entry.contains(STATE_KEY) ? entry.getInt(STATE_KEY) : CompanionState.COMPANION;
            int spec = entry.contains(SPEC_KEY) ? entry.getInt(SPEC_KEY) : CompanionSpecialization.NONE;
            BlockPos origin = NbtUtils.readBlockPos(entry, ORIGIN_KEY).orElse(null);
            String pending = entry.contains(PENDING_TRAVEL_KEY) ? entry.getString(PENDING_TRAVEL_KEY) : null;
            records.add(new CompanionRecord(owner.get(), guard.get(), state, spec, origin,
                    pending == null || pending.isEmpty() ? null : pending));
        }
        registry.core.loadFrom(records);
        return registry;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt(SCHEMA_KEY, CompanionTags.SCHEMA_VERSION);
        ListTag records = new ListTag();
        for (CompanionRecord record : core.records()) {
            CompoundTag entry = new CompoundTag();
            entry.putString(OWNER_KEY, record.owner().toString());
            entry.putString(GUARD_KEY, record.guard().toString());
            entry.putInt(STATE_KEY, record.state());
            entry.putInt(SPEC_KEY, record.specialization());
            if (record.origin() != null) {
                entry.put(ORIGIN_KEY, NbtUtils.writeBlockPos(record.origin()));
            }
            if (record.pendingTravelDimension() != null) {
                entry.putString(PENDING_TRAVEL_KEY, record.pendingTravelDimension());
            }
            records.add(entry);
        }
        tag.put(RECORDS_KEY, records);
        return tag;
    }

    public Optional<CompanionRecord> recordFor(UUID owner) {
        return core.recordFor(owner);
    }

    public Optional<CompanionRecord> findByGuard(UUID guard) {
        return core.findByGuard(guard);
    }

    /** Claims the guard for the player under the slot/claim invariants; marks dirty on success. */
    public boolean tryAcquire(CompanionRecord candidate) {
        boolean acquired = core.tryAcquire(candidate);
        if (acquired) {
            setDirty();
        }
        return acquired;
    }

    /** Marks the record LOST (dead/gone guard); frees the player slot; marks dirty on success. */
    public boolean markLost(UUID owner, UUID guard) {
        boolean lost = core.markLost(owner, guard);
        if (lost) {
            setDirty();
        }
        return lost;
    }

    /** Sets or clears the pending dimension travel of a guard; marks dirty on success. */
    public boolean setPendingTravel(UUID guard, @Nullable String dimensionKey) {
        boolean updated = core.setPendingTravel(guard, dimensionKey);
        if (updated) {
            setDirty();
        }
        return updated;
    }

    public Collection<CompanionRecord> records() {
        return core.records();
    }

    public int size() {
        return core.size();
    }

    private static Optional<UUID> parseUuid(String raw) {
        if (raw == null || raw.isEmpty()) {
            return Optional.empty();
        }
        try {
            return Optional.of(UUID.fromString(raw.trim()));
        } catch (IllegalArgumentException malformed) {
            return Optional.empty();
        }
    }
}
