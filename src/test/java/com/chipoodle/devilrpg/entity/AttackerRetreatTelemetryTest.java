package com.chipoodle.devilrpg.entity;

import java.util.UUID;

public final class AttackerRetreatTelemetryTest {
    public static void main(String[] args) {
        UUID original = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID second = UUID.fromString("00000000-0000-0000-0000-000000000002");
        UUID third = UUID.fromString("00000000-0000-0000-0000-000000000003");
        AttackerRetreatTelemetry telemetry = new AttackerRetreatTelemetry();

        telemetry.begin(original);
        comprobar("initial threat begins as the tactical threat",
                original.equals(telemetry.initialThreatUuid())
                        && original.equals(telemetry.tacticalThreatUuid()));

        telemetry.updateTacticalThreat(second);
        telemetry.updateTacticalThreat(third);
        comprobar("target switching preserves the initial threat",
                original.equals(telemetry.initialThreatUuid())
                        && third.equals(telemetry.tacticalThreatUuid()));

        AttackerRetreatTelemetry.Comparison comparison = telemetry.compare(original, 17.25D);
        comprobar("end distance is comparable against the original entity",
                comparison.comparable()
                        && original.equals(comparison.initialThreatUuid())
                        && third.equals(comparison.tacticalThreatUuid())
                        && Double.valueOf(17.25D).equals(comparison.endDistance()));

        AttackerRetreatTelemetry.Comparison switchedEntity = telemetry.compare(third, 22.0D);
        comprobar("a switched tactical target cannot be used as the comparison entity",
                !switchedEntity.comparable()
                        && "INITIAL_THREAT_UUID_MISMATCH".equals(switchedEntity.reason())
                        && switchedEntity.endDistance() == null);

        AttackerRetreatTelemetry.Comparison missing = telemetry.compare(null, Double.NaN);
        comprobar("unresolved original threat is explicitly uncomparable",
                !missing.comparable()
                        && "INITIAL_THREAT_UNAVAILABLE".equals(missing.reason())
                        && original.equals(missing.initialThreatUuid())
                        && third.equals(missing.tacticalThreatUuid())
                        && missing.endDistance() == null);
        comprobar("original identity survives while another tactical target remains",
                original.equals(telemetry.initialThreatUuid())
                        && third.equals(telemetry.tacticalThreatUuid()));
        telemetry.updateTacticalThreat(null);
        comprobar("original identity survives tactical target disappearance",
                original.equals(telemetry.initialThreatUuid())
                        && telemetry.tacticalThreatUuid() == null);

        telemetry.clear();
        telemetry.begin(second);
        comprobar("a new retreat replaces the old identity",
                second.equals(telemetry.initialThreatUuid())
                        && second.equals(telemetry.tacticalThreatUuid()));

        AttackerRetreatTelemetry.Comparison invalidDistance = telemetry.compare(second, Double.POSITIVE_INFINITY);
        comprobar("non-finite end distance is rejected",
                !invalidDistance.comparable()
                        && "INVALID_END_DISTANCE".equals(invalidDistance.reason())
                        && invalidDistance.endDistance() == null);

        System.out.println("ATTACKER_RETREAT_TELEMETRY_TEST: OK (9 assertions)");
    }

    private static void comprobar(String name, boolean ok) {
        if (!ok) throw new AssertionError(name);
    }
}
