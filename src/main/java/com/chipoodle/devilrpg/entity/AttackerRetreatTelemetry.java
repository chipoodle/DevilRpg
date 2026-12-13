package com.chipoodle.devilrpg.entity;

import java.util.UUID;

/** Keeps the measured threat separate from the threat used to steer an active retreat. */
public final class AttackerRetreatTelemetry {
    private UUID initialThreatUuid;
    private UUID tacticalThreatUuid;

    public void begin(final UUID initialThreatUuid) {
        if (initialThreatUuid == null) {
            throw new IllegalArgumentException("initialThreatUuid must not be null");
        }
        this.initialThreatUuid = initialThreatUuid;
        this.tacticalThreatUuid = initialThreatUuid;
    }

    /** Updates movement context without changing the entity used by the start/end comparison. */
    public void updateTacticalThreat(final UUID tacticalThreatUuid) {
        if (initialThreatUuid != null) {
            this.tacticalThreatUuid = tacticalThreatUuid;
        }
    }

    public UUID initialThreatUuid() {
        return initialThreatUuid;
    }

    public UUID tacticalThreatUuid() {
        return tacticalThreatUuid;
    }

    public Comparison compare(final UUID resolvedThreatUuid, final double endDistance) {
        if (initialThreatUuid == null) {
            return Comparison.unavailable(null, tacticalThreatUuid, "NO_INITIAL_THREAT");
        }
        if (resolvedThreatUuid == null) {
            return Comparison.unavailable(initialThreatUuid, tacticalThreatUuid,
                    "INITIAL_THREAT_UNAVAILABLE");
        }
        if (!initialThreatUuid.equals(resolvedThreatUuid)) {
            return Comparison.unavailable(initialThreatUuid, tacticalThreatUuid,
                    "INITIAL_THREAT_UUID_MISMATCH");
        }
        if (!Double.isFinite(endDistance) || endDistance < 0.0D) {
            return Comparison.unavailable(initialThreatUuid, tacticalThreatUuid,
                    "INVALID_END_DISTANCE");
        }
        return Comparison.available(initialThreatUuid, tacticalThreatUuid, endDistance);
    }

    public void clear() {
        initialThreatUuid = null;
        tacticalThreatUuid = null;
    }

    public static final class Comparison {
        private final boolean comparable;
        private final String reason;
        private final UUID initialThreatUuid;
        private final UUID tacticalThreatUuid;
        private final Double endDistance;

        private Comparison(final boolean comparable, final String reason,
                final UUID initialThreatUuid, final UUID tacticalThreatUuid,
                final Double endDistance) {
            this.comparable = comparable;
            this.reason = reason;
            this.initialThreatUuid = initialThreatUuid;
            this.tacticalThreatUuid = tacticalThreatUuid;
            this.endDistance = endDistance;
        }

        private static Comparison available(final UUID initialThreatUuid,
                final UUID tacticalThreatUuid, final double endDistance) {
            return new Comparison(true, "COMPARABLE", initialThreatUuid,
                    tacticalThreatUuid, endDistance);
        }

        private static Comparison unavailable(final UUID initialThreatUuid,
                final UUID tacticalThreatUuid, final String reason) {
            return new Comparison(false, reason, initialThreatUuid,
                    tacticalThreatUuid, null);
        }

        public boolean comparable() {
            return comparable;
        }

        public String reason() {
            return reason;
        }

        public UUID initialThreatUuid() {
            return initialThreatUuid;
        }

        public UUID tacticalThreatUuid() {
            return tacticalThreatUuid;
        }

        public Double endDistance() {
            return endDistance;
        }
    }
}
