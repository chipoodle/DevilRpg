package com.chipoodle.devilrpg.spawnprofile;

import net.minecraft.core.BlockPos;

/**
 * Regresión del incidente Vex (01-dic-2026): la zona protegida {@code minDistance = 800} debe ser una distancia
 * mínima <b>dura</b> (horizontal, sobre la posición real de aparición, medida desde la referencia de mundo) y no
 * debe encogerse con la amenaza.
 *
 * <p>La prueba usa el perfil <b>real</b> ({@link AggressiveVexSpawnProfile#INSTANCE}), no una copia de sus valores:
 * si alguien revierte el perfil a 67/17, esta prueba falla. También demuestra numéricamente que la fórmula heredada
 * (que sí usa amenaza) habría permitido un spawn a 799 con amenaza 1, mientras la puerta nueva lo rechaza.</p>
 */
public final class SpawnProtectionPolicyTest {
    private static int assertions;

    private static final SpawnScaleProfile PROFILE = AggressiveVexSpawnProfile.INSTANCE;

    public static void main(String[] args) {
        realProfileIsUsed();
        rejectsInsideProtectedZone();
        acceptsAtTheBoundaryAndBeyond();
        boundaryUlpsAreExact();
        distanceMetricIsHorizontalAndUsesBlockCenters();
        probabilityStartsAtTheHardMinimum();
        threatCannotShrinkTheSpawnGate();
        malformedProfilesFailClosed();
        System.out.println("SPAWN_PROTECTION_POLICY_TEST: OK (" + assertions + " assertions)");
    }

    private static void realProfileIsUsed() {
        check("el perfil real declara minDistance = 800", PROFILE.minDistance() == 800);
        check("el perfil real declara maxSpawnDistance = 3000", PROFILE.maxSpawnDistance() == 3000);
        check("el perfil real declara minHardDistance = 13", PROFILE.minHardDistance() == 13);
        check("799.9999 del perfil real se rechaza", !outside(799.9999D));
        check("800.0 del perfil real se acepta", outside(800.0D));
    }

    private static void rejectsInsideProtectedZone() {
        check("350 bloques se rechaza", !outside(350.0D));
        check("799 bloques se rechaza", !outside(799.0D));
        check("799.999 bloques se rechaza", !outside(799.999D));
        check("0 bloques se rechaza", !outside(0.0D));
        check("distancia negativa se rechaza", !outside(-5.0D));
    }

    private static void acceptsAtTheBoundaryAndBeyond() {
        check("exactamente 800 pasa el filtro de distancia", outside(800.0D));
        check("800.001 pasa el filtro", outside(800.001D));
        check("1200 pasa el filtro", outside(1200.0D));
        check("3000 pasa el filtro", outside(3000.0D));
    }

    private static void boundaryUlpsAreExact() {
        check("un ulp por debajo de 800 se rechaza", !outside(Math.nextDown(800.0D)));
        check("justo 800 se acepta", outside(800.0D));
        check("un ulp por encima de 800 se acepta", outside(Math.nextUp(800.0D)));
        double justAbove = probability(Math.nextUp(800.0D));
        check("la probabilidad apenas por encima de 800 es positiva y diminuta",
                justAbove > 0.0D && justAbove < 1.0E-12D);
    }

    private static void distanceMetricIsHorizontalAndUsesBlockCenters() {
        check("triángulo 3-4 da 5 bloques horizontales",
                Math.abs(SpawnProtectionPolicy.horizontalDistance(0.0D, 0.0D, 3.0D, 4.0D) - 5.0D) < 1.0E-9D);
        check("la altura no cuenta para la zona protegida",
                SpawnProtectionPolicy.horizontalDistance(10.0D, -20.0D, 10.0D, -20.0D) == 0.0D);
        check("la distancia 3D sí incluye la altura",
                Math.abs(SpawnProtectionPolicy.spatialDistance(0.0D, 0.0D, 0.0D, 0.0D, 3.0D, 4.0D) - 5.0D) < 1.0E-9D);

        // Misma fórmula que la regla y la entidad: centros de bloque (+0.5) respecto a getSharedSpawnPos().
        BlockPos shared = new BlockPos(-245, 70, 137);
        double exactly = SpawnProtectionPolicy.horizontalDistance(
                shared.getX() + 480 + 0.5D, shared.getZ() + 640 + 0.5D,
                shared.getX() + 0.5D, shared.getZ() + 0.5D);
        check("candidato diagonal (480,640) está exactamente a 800", Math.abs(exactly - 800.0D) < 1.0E-9D);
        check("ese candidato exacto pasa el filtro", outside(exactly));
        double inside = SpawnProtectionPolicy.horizontalDistance(
                shared.getX() + 479 + 0.5D, shared.getZ() + 640 + 0.5D,
                shared.getX() + 0.5D, shared.getZ() + 0.5D);
        check("candidato diagonal (479,640) queda en 799.40 y se rechaza",
                inside < 800.0D && inside > 799.4D && !outside(inside));
    }

    private static void probabilityStartsAtTheHardMinimum() {
        check("en la zona protegida la probabilidad es 0", probability(350.0D) == 0.0D);
        check("en la frontera exacta la probabilidad es 0", probability(800.0D) == 0.0D);
        check("a 1900 la probabilidad es la mitad de la rampa", Math.abs(probability(1900.0D) - 0.5D) < 1.0E-9D);
        check("a maxSpawnDistance la probabilidad es 1", probability(3000.0D) == 1.0D);
        check("por encima del máximo sigue siendo 1", probability(5000.0D) == 1.0D);
    }

    private static void threatCannotShrinkTheSpawnGate() {
        // La rampa heredada CON amenaza habría permitido spawnear a 799 con amenaza 1; la puerta nueva no.
        check("el mínimo heredado se encoge a 13 con amenaza máxima",
                Math.abs(PROFILE.effectiveMinDistance(1.0D) - 13.0D) < 1.0E-9D);
        double legacyAllowed = PROFILE.probability(799.0D, 1.0D);
        check("la fórmula heredada habría dado probabilidad > 0 a 799 con amenaza 1", legacyAllowed > 0.26D);
        check("aun así, 799 se rechaza por la puerta dura", !outside(799.0D));
        check("y la probabilidad nueva a 799 es 0", probability(799.0D) == 0.0D);
        check("a amenaza máxima, 350 sigue rechazado", !outside(350.0D));
        check("a amenaza máxima, 800 sigue permitido", outside(800.0D));
    }

    private static void malformedProfilesFailClosed() {
        check("perfil ausente rechaza", !SpawnProtectionPolicy.isOutsideProtectedZone(null, 5000.0D));
        check("distancia NaN rechaza", !SpawnProtectionPolicy.isOutsideProtectedZone(PROFILE, Double.NaN));
        check("distancia infinita rechaza", !SpawnProtectionPolicy.isOutsideProtectedZone(
                PROFILE, Double.POSITIVE_INFINITY));
        check("probabilidad sin perfil es 0", SpawnProtectionPolicy.spawnProbability(null, 5000.0D) == 0.0D);

        SpawnScaleProfile negative = profileWith(-1, 3000);
        check("un mínimo negativo es un perfil inválido y rechaza siempre",
                !SpawnProtectionPolicy.isOutsideProtectedZone(negative, 5000.0D));
        SpawnScaleProfile zero = profileWith(0, 3000);
        check("un mínimo 0 se documenta como zona desactivada (permite)", 
                SpawnProtectionPolicy.isOutsideProtectedZone(zero, 0.0D));

        SpawnScaleProfile degenerate = profileWith(800, 800);
        check("tope == mínimo: probabilidad 0 en el mínimo",
                SpawnProtectionPolicy.spawnProbability(degenerate, 800.0D) == 0.0D);
        check("tope == mínimo: probabilidad 1 por encima y sin NaN",
                SpawnProtectionPolicy.spawnProbability(degenerate, 801.0D) == 1.0D
                        && !Double.isNaN(SpawnProtectionPolicy.spawnProbability(degenerate, 801.0D)));
    }

    private static SpawnScaleProfile profileWith(int minDistance, int maxSpawnDistance) {
        return new SpawnScaleProfile(minDistance, maxSpawnDistance, 3000, 13, 2.5, 0.8, 2.5, 0.071, 0.34, 15, 4.5, 3.0);
    }

    private static boolean outside(double distance) {
        return SpawnProtectionPolicy.isOutsideProtectedZone(PROFILE, distance);
    }

    private static double probability(double distance) {
        return SpawnProtectionPolicy.spawnProbability(PROFILE, distance);
    }

    private static void check(String name, boolean condition) {
        assertions++;
        if (!condition) {
            throw new AssertionError(name);
        }
    }
}
