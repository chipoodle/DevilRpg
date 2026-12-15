package com.chipoodle.devilrpg.entity.nav;

public final class AdvanceUnderFirePolicyTest {
    private static int assertions;

    public static void main(String[] args) {
        comprobar("no target: executor advances",
                AdvanceUnderFirePolicy.executorMayAdvance(true, false, false));
        comprobar("guard outside reach: combat briefly owns movement",
                !AdvanceUnderFirePolicy.executorMayAdvance(true, true, false));
        comprobar("guard in melee: executor still advances while attacking",
                AdvanceUnderFirePolicy.executorMayAdvance(true, true, true));
        comprobar("custom navigation off: executor does not advance",
                !AdvanceUnderFirePolicy.executorMayAdvance(false, true, true));
        comprobar("bell objective does not chase distant guard",
                !AdvanceUnderFirePolicy.shouldChase(true, 100.0));
        comprobar("bell objective fights nearby guard",
                AdvanceUnderFirePolicy.shouldChase(true, 9.0));
        comprobar("no bell objective may chase",
                AdvanceUnderFirePolicy.shouldChase(false, 100.0));
        comprobar("no target: march toward village",
                AdvanceUnderFirePolicy.shouldMarchToVillage(true, false, 0.0));
        comprobar("distant guard does not freeze bell-bound attacker",
                AdvanceUnderFirePolicy.shouldMarchToVillage(true, true, 100.0));
        comprobar("near guard owns movement instead of march",
                !AdvanceUnderFirePolicy.shouldMarchToVillage(true, true, 9.0));
        comprobar("without bell objective, pursue even distant target",
                !AdvanceUnderFirePolicy.shouldMarchToVillage(false, true, 100.0));
        // Defecto 01-dic-2026: el agresivo del mundo se quedaba inmóvil disparando. Debe perseguir a distancia
        // normal (60 bloques = 3600), pero un asediador conserva su leash táctico independiente.
        comprobar("world zombie pursues at 14 blocks (196)",
                AdvanceUnderFirePolicy.shouldPursue(false, 196.0));
        comprobar("world zombie pursues at 35 blocks (1225)",
                AdvanceUnderFirePolicy.shouldPursue(false, 1225.0));
        comprobar("world zombie pursues at 45 blocks (2025)",
                AdvanceUnderFirePolicy.shouldPursue(false, 2025.0));
        comprobar("world zombie pursues at 48 blocks inside the expanded radius",
                AdvanceUnderFirePolicy.shouldPursue(false, 2304.0));
        comprobar("world zombie pursues at 49 blocks (2401)",
                AdvanceUnderFirePolicy.shouldPursue(false, 2401.0));
        comprobar("world zombie pursues at the 60-block boundary (3600)",
                AdvanceUnderFirePolicy.shouldPursue(false, 3600.0));
        comprobar("world zombie stops pursuing beyond 60 blocks",
                !AdvanceUnderFirePolicy.shouldPursue(false, 3601.0));
        comprobar("world player acquisition caps vanilla FOLLOW_RANGE 96 at 60",
                AdvanceUnderFirePolicy.playerAcquisitionRange(false, 96.0D) == 60.0D);
        comprobar("world player acquisition preserves a configured range below 60",
                AdvanceUnderFirePolicy.playerAcquisitionRange(false, 48.0D) == 48.0D);
        comprobar("siege player acquisition preserves configured FOLLOW_RANGE",
                AdvanceUnderFirePolicy.playerAcquisitionRange(true, 96.0D) == 96.0D);
        comprobar("siege attacker keeps the short leash at 14 blocks",
                !AdvanceUnderFirePolicy.shouldPursue(true, 196.0));
        comprobar("siege attacker still fights in melee",
                AdvanceUnderFirePolicy.shouldPursue(true, 4.0));
        comprobar("LOS refreshes world target memory to 3600 ticks",
                AdvanceUnderFirePolicy.updateWorldTargetMemory(true, 17)
                        == AdvanceUnderFirePolicy.WORLD_TARGET_MEMORY_TICKS);
        comprobar("hidden target memory decrements by one tick",
                AdvanceUnderFirePolicy.updateWorldTargetMemory(false, 17) == 16);
        comprobar("hidden target memory expires at zero",
                AdvanceUnderFirePolicy.updateWorldTargetMemory(false, 1) == 0);
        comprobar("world pursuit continues while LOS is lost but memory remains",
                AdvanceUnderFirePolicy.shouldContinueWorldPursuit(false, 1));
        comprobar("world pursuit stops when LOS and memory are both absent",
                !AdvanceUnderFirePolicy.shouldContinueWorldPursuit(false, 0));
        comprobar("visible target continues pursuit even with no previous memory",
                AdvanceUnderFirePolicy.shouldContinueWorldPursuit(true, 0));
        comprobar("world pursuit uses 12-block intermediate waypoints",
                AdvanceUnderFirePolicy.WORLD_WAYPOINT_DISTANCE == 12.0D);
        comprobar("world pursuit refreshes its destination every 20 ticks",
                AdvanceUnderFirePolicy.WORLD_DESTINATION_REFRESH_TICKS == 20);
        comprobar("world memory deadline is exactly 3600 game ticks after last LOS",
                AdvanceUnderFirePolicy.worldTargetMemoryExpiresAt(100L) == 3700L);
        comprobar("world memory remains active at tick 3599",
                AdvanceUnderFirePolicy.worldTargetMemoryActive(3699L,
                        AdvanceUnderFirePolicy.worldTargetMemoryExpiresAt(100L)));
        comprobar("world memory expires exactly at tick 3600",
                !AdvanceUnderFirePolicy.worldTargetMemoryActive(3700L,
                        AdvanceUnderFirePolicy.worldTargetMemoryExpiresAt(100L)));
        comprobar("world memory remains expired after selector interruption",
                !AdvanceUnderFirePolicy.worldTargetMemoryActive(3750L,
                        AdvanceUnderFirePolicy.worldTargetMemoryExpiresAt(100L)));
        comprobar("fireball charge starts empty and is not ready",
                !AdvanceUnderFirePolicy.isFireballCharged(0));
        comprobar("fireball charge advances one tick",
                AdvanceUnderFirePolicy.advanceFireballCharge(0) == 1);
        comprobar("fireball remains unready at 239 ticks",
                !AdvanceUnderFirePolicy.isFireballCharged(239));
        comprobar("fireball becomes ready at 240 ticks",
                AdvanceUnderFirePolicy.isFireballCharged(
                        AdvanceUnderFirePolicy.advanceFireballCharge(239)));
        comprobar("fireball charge saturates at 240 ticks",
                AdvanceUnderFirePolicy.advanceFireballCharge(240) == 240);
        comprobar("fireball charge clamps invalid negative state before advancing",
                AdvanceUnderFirePolicy.advanceFireballCharge(-5) == 1);
        fireballGoalUpdatesEveryTick();
        pursueGoalUpdatesEveryTick();
        System.out.println("ADVANCE_UNDER_FIRE_POLICY_TEST: OK (" + assertions + " assertions)");
    }

    private static void pursueGoalUpdatesEveryTick() {
        try {
            Class<?> outer = Class.forName("com.chipoodle.devilrpg.entity.AggressiveZombieEntity", false,
                    AdvanceUnderFirePolicyTest.class.getClassLoader());
            Class<?> goal = Class.forName(outer.getName() + "$PursueTargetGoal", false,
                    AdvanceUnderFirePolicyTest.class.getClassLoader());
            var ctor = goal.getDeclaredConstructor(outer);
            ctor.setAccessible(true);
            Object instance = ctor.newInstance(new Object[]{null});
            var method = goal.getDeclaredMethod("requiresUpdateEveryTick");
            method.setAccessible(true);
            comprobar("pursue goal updates every tick", Boolean.TRUE.equals(method.invoke(instance)));
        } catch (Throwable error) {
            comprobar("pursue goal updates every tick (" + error + ")", false);
        }
    }
    private static void fireballGoalUpdatesEveryTick() {
        try {
            Class<?> outer = Class.forName("com.chipoodle.devilrpg.entity.AggressiveZombieEntity", false,
                    AdvanceUnderFirePolicyTest.class.getClassLoader());
            Class<?> goal = Class.forName(outer.getName() + "$FireballAttackGoal", false,
                    AdvanceUnderFirePolicyTest.class.getClassLoader());
            var ctor = goal.getDeclaredConstructor(outer);
            ctor.setAccessible(true);
            Object instance = ctor.newInstance(new Object[]{null});
            var method = goal.getDeclaredMethod("requiresUpdateEveryTick");
            method.setAccessible(true);
            comprobar("fireball goal updates every tick", Boolean.TRUE.equals(method.invoke(instance)));
        } catch (Throwable error) {
            comprobar("fireball goal updates every tick (" + error + ")", false);
        }
    }

    private static void comprobar(String name, boolean ok) {
        assertions++;
        if (!ok) throw new AssertionError(name);
    }
}
