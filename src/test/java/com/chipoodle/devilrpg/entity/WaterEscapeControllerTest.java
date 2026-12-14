package com.chipoodle.devilrpg.entity;

import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Selector and episode lifecycle tests driven through WaterEscapeController's production tick cycle. */
public final class WaterEscapeControllerTest {
    private static int assertions;
    private static final BlockPos ORIGIN = new BlockPos(0, 64, 0);
    private static final Set<BlockPos> DRY_GROUND = Set.of(
            new BlockPos(-1, 63, 0), new BlockPos(1, 63, 0),
            new BlockPos(-2, 63, 0), new BlockPos(2, 63, 0));
    private static final Set<BlockPos> DRY_LANDINGS = Set.of(
            new BlockPos(-1, 64, 0), new BlockPos(1, 64, 0),
            new BlockPos(-2, 64, 0), new BlockPos(2, 64, 0));

    public static void main(String[] args) {
        testShoreSelector();
        testPauseActiveAndResumeCooldown();
        testPauseInactiveAndCooldown();
        testPauseAfterExhaustion();
        testCancelResetsEpisode();
        testExhaustedEpisodeRearmsAfterDryEvaluation();
        testAirborneExitDoesNotResetEpisode();
        testDrySupportDebouncePreventsBoundaryFlapping();
        testDrySupportDebounceToleratesBriefAirborneGaps();
        testDryExitRetainsShoreNavigationUntilConfirmed();
        testNaturalExitStartsIndependentEpisode();
        System.out.println("WATER_ESCAPE_CONTROLLER_TEST: OK (" + assertions + " assertions)");
    }

    private static void testShoreSelector() {
        BlockPos origin = new BlockPos(0, 64, 0);
        BlockPos nearGround = new BlockPos(0, 63, 1);
        BlockPos farGround = new BlockPos(1, 63, 0);
        Set<BlockPos> attempted = new HashSet<>();

        BlockPos selected = WaterEscapeController.findNearestShore(origin, 2, attempted,
                p -> p.equals(nearGround) || p.equals(farGround),
                feet -> feet.equals(farGround.above()));
        check("rechaza el rellano más cercano si no valida", farGround.above().equals(selected));

        attempted.clear();
        attempted.add(nearGround.above());
        selected = WaterEscapeController.findNearestShore(origin, 2, attempted,
                p -> p.equals(nearGround) || p.equals(farGround), feet -> true);
        check("no repite orillas intentadas", farGround.above().equals(selected));

        attempted.clear();
        BlockPos highGround = new BlockPos(0, 65, 1);
        BlockPos highLanding = highGround.above();
        selected = WaterEscapeController.findNearestShore(origin, 2,
                WaterEscapeController.GUARD_MIN_GROUND_DY, WaterEscapeController.GUARD_MAX_GROUND_DY,
                attempted, p -> p.equals(highGround), feet -> feet.equals(highLanding));
        check("guardia encuentra orilla elevada dentro del rango vertical", highLanding.equals(selected));
        selected = WaterEscapeController.findNearestShore(origin, 2, attempted,
                p -> p.equals(highGround), feet -> feet.equals(highLanding));
        check("zombie conserva rango vertical histórico", selected == null);

        attempted.clear();
        selected = WaterEscapeController.findNearestShore(origin, 0, attempted,
                p -> p.equals(nearGround), feet -> true);
        check("respeta radio máximo", selected == null);

        attempted.clear();
        attempted.add(nearGround.above());
        attempted.add(farGround.above());
        selected = WaterEscapeController.findNearestShore(origin, 2, attempted,
                p -> p.equals(nearGround) || p.equals(farGround), feet -> true);
        check("devuelve null cuando no hay orillas nuevas", selected == null);

        check("contador registra el tick transcurrido desde la selección",
                WaterEscapeController.elapsedTicks(100L, 101L) == 1L);
        check("contador nunca informa tiempo negativo",
                WaterEscapeController.elapsedTicks(101L, 100L) == 0L);
        check("sin episodio no retiene al Goal", !WaterEscapeController.shouldKeepOwnerActive(true, false, false));
        check("sin agua no retiene al Goal", !WaterEscapeController.shouldKeepOwnerActive(false, true, false));
        check("episodio vigente en agua protege al Goal", WaterEscapeController.shouldKeepOwnerActive(true, true, false));
        check("presupuesto agotado libera al Goal", !WaterEscapeController.shouldKeepOwnerActive(true, true, true));
    }

    private static void testPauseActiveAndResumeCooldown() {
        SimulatedWater sim = new SimulatedWater(true);
        sim.advanceThrough(9);
        WaterEscapeController.EpisodeSnapshot selected = sim.controller.episodeSnapshot();
        check("el tick real del controlador selecciona una orilla", selected.active() && selected.shore() != null);
        check("selección inicial consume exactamente un intento", selected.budgetAttempts() == 1);
        check("selección inicial registra la orilla intentada", selected.attemptedShores().contains(selected.shore()));
        check("la solicitud inicial llega al adaptador de navegación", sim.navigationRequests.equals(List.of(selected.shore())));

        int navigationRequestsBeforePause = sim.navigationRequests.size();
        sim.controller.pause();
        WaterEscapeController.EpisodeSnapshot paused = sim.controller.episodeSnapshot();
        assertPausePreserved("episodio activo", selected, paused);
        check("pause descarta el destino y desactiva el escape", !paused.active() && paused.shore() == null);
        check("pause limpia progreso temporal de escape", paused.stuckTicks() == 0
                && paused.escapeTicks() == 0 && paused.jumpCooldown() == 0 && Double.isNaN(paused.lastX()));
        check("pause no emite navegación", sim.navigationRequests.size() == navigationRequestsBeforePause);

        sim.advanceThrough(208);
        WaterEscapeController.EpisodeSnapshot beforeCooldown = sim.controller.episodeSnapshot();
        check("no reintenta antes del cooldown", beforeCooldown.budgetAttempts() == 1
                && beforeCooldown.attemptedShores().equals(selected.attemptedShores()));
        check("no solicita movimiento mientras espera el cooldown",
                sim.navigationRequests.size() == navigationRequestsBeforePause);

        sim.tick(209);
        WaterEscapeController.EpisodeSnapshot resumed = sim.controller.episodeSnapshot();
        check("el tick reanuda el escape al vencer el cooldown", resumed.active());
        check("reanudar consume solo el siguiente intento disponible", resumed.budgetAttempts() == 2);
        check("reanudar escoge una orilla distinta", !resumed.shore().equals(selected.shore()));
        check("reanudar conserva la orilla previa en el conjunto intentado",
                resumed.attemptedShores().contains(selected.shore()));
        check("el nuevo escape reinicia su propio reloj al reanudarse", resumed.escapeStartedAt() == 209L);
        check("la navegación se entrega al propietario al reanudar",
                sim.navigationRequests.get(sim.navigationRequests.size() - 1).equals(resumed.shore()));
    }

    private static void testPauseInactiveAndCooldown() {
        SimulatedWater sim = new SimulatedWater(true);
        sim.advanceThrough(9);
        WaterEscapeController.EpisodeSnapshot firstSelection = sim.controller.episodeSnapshot();
        sim.landingAvailable = false;
        sim.advanceThrough(89);
        WaterEscapeController.EpisodeSnapshot failedReselection = sim.controller.episodeSnapshot();
        check("episodio activo sin nueva orilla queda pendiente e inactivo",
                failedReselection.tracking() && !failedReselection.active() && !failedReselection.exhausted());
        check("fallo de reselección consume un intento y fija cooldown",
                failedReselection.budgetAttempts() == 2 && failedReselection.nextAttemptAt() == 289L);
        check("episodio inactivo conserva la orilla de la selección anterior",
                failedReselection.attemptedShores().contains(firstSelection.shore()));

        sim.controller.pause();
        WaterEscapeController.EpisodeSnapshot paused = sim.controller.episodeSnapshot();
        assertPausePreserved("episodio inactivo", failedReselection, paused);
        sim.landingAvailable = true;
        int navigationRequestsBeforeCooldown = sim.navigationRequests.size();
        sim.advanceThrough(288);
        check("episodio inactivo espera hasta el cooldown", sim.controller.episodeSnapshot().budgetAttempts() == 2);
        check("episodio inactivo no navega mientras espera el cooldown",
                sim.navigationRequests.size() == navigationRequestsBeforeCooldown);
        sim.tick(289);
        WaterEscapeController.EpisodeSnapshot resumed = sim.controller.episodeSnapshot();
        check("la tercera solicitud ocurre al vencer el cooldown",
                resumed.budgetAttempts() == 3 && resumed.active());
        check("la reanudación no repite la orilla guardada durante el episodio inactivo",
                !resumed.shore().equals(firstSelection.shore()));
    }

    private static void testPauseAfterExhaustion() {
        SimulatedWater sim = new SimulatedWater(false);
        sim.advanceThrough(9);
        sim.tick(209);
        sim.tick(409);
        sim.tick(609);
        WaterEscapeController.EpisodeSnapshot exhausted = sim.controller.episodeSnapshot();
        check("cuatro intentos agotan el presupuesto real del controlador",
                exhausted.budgetAttempts() == WaterEscapeController.MAX_ATTEMPTS && exhausted.exhausted());
        check("un intento fallido programa el cooldown siguiente", exhausted.nextAttemptAt() == 809L);

        sim.controller.pause();
        WaterEscapeController.EpisodeSnapshot paused = sim.controller.episodeSnapshot();
        assertPausePreserved("episodio agotado", exhausted, paused);
        check("pause conserva exhausted=true", paused.exhausted());
        sim.advanceThrough(1_000);
        WaterEscapeController.EpisodeSnapshot stillExhausted = sim.controller.episodeSnapshot();
        check("no aparece un quinto intento después de pausar", stillExhausted.budgetAttempts() == 4);
        check("el controlador sigue agotado después de pausar", stillExhausted.exhausted());
        check("un episodio agotado nunca pide navegación", sim.navigationRequests.isEmpty());
    }

    private static void testCancelResetsEpisode() {
        SimulatedWater active = new SimulatedWater(true);
        active.advanceThrough(9);
        WaterEscapeController.EpisodeSnapshot activeState = active.controller.episodeSnapshot();
        check("precondición: cancel se prueba con destino y orilla activa",
                activeState.active() && activeState.shore() != null && !activeState.attemptedShores().isEmpty());
        active.controller.cancel();
        assertEpisodeReset("cancel reinicia un escape activo", active.controller.episodeSnapshot());
        check("cancel conserva evidencia exacta de reinicio sobre soporte seco",
                active.controller.wasLastResetOnDrySupport());

        SimulatedWater exhausted = new SimulatedWater(false);
        exhausted.advanceThrough(9);
        exhausted.tick(209);
        exhausted.tick(409);
        exhausted.tick(609);
        check("precondición: cancel también se prueba con episodio agotado",
                exhausted.controller.episodeSnapshot().exhausted());

        exhausted.controller.cancel();
        assertEpisodeReset("cancel reinicia un episodio agotado", exhausted.controller.episodeSnapshot());
    }

    private static void testExhaustedEpisodeRearmsAfterDryEvaluation() {
        SimulatedWater sim = new SimulatedWater(false);
        sim.advanceThrough(9);
        sim.tick(209);
        sim.tick(409);
        sim.tick(609);
        check("precondición: el episodio previo agotó sus cuatro intentos",
                sim.controller.isExhausted() && sim.controller.attempts() == WaterEscapeController.MAX_ATTEMPTS);

        boolean shouldReset = com.chipoodle.devilrpg.entity.goal.GuardWaterEscapePolicy
                .shouldResetEpisode(false, true, sim.controller.isTracking());
        check("la evaluación del Goal sobre suelo seco solicita reinicio", shouldReset);
        if (shouldReset) {
            sim.controller.cancel();
        }
        assertEpisodeReset("el Goal rearma el controlador al evaluar en suelo seco",
                sim.controller.episodeSnapshot());

        sim.inWater = true;
        sim.landingAvailable = true;
        sim.advanceThrough(619);
        WaterEscapeController.EpisodeSnapshot nextEpisode = sim.controller.episodeSnapshot();
        check("el siguiente ingreso al agua abre un episodio independiente",
                nextEpisode.tracking() && nextEpisode.active());
        check("el nuevo episodio vuelve a consumir solo su primer intento", nextEpisode.budgetAttempts() == 1);
    }

    private static void testAirborneExitDoesNotResetEpisode() {
        SimulatedWater sim = new SimulatedWater(true);
        sim.advanceThrough(9);
        WaterEscapeController.EpisodeSnapshot before = sim.controller.episodeSnapshot();
        check("precondición: el episodio está activo antes del salto", before.active());

        sim.inWater = false;
        sim.groundedOnDrySupport = false;
        sim.tick(10);
        WaterEscapeController.EpisodeSnapshot airborne = sim.controller.episodeSnapshot();
        check("salir del agua en el aire conserva tracking", airborne.tracking());
        check("salir del agua en el aire conserva el presupuesto", airborne.budgetAttempts() == before.budgetAttempts());
        check("salir del agua en el aire conserva la orilla intentada",
                airborne.attemptedShores().equals(before.attemptedShores()));

        sim.inWater = true;
        sim.tick(11);
        WaterEscapeController.EpisodeSnapshot reentered = sim.controller.episodeSnapshot();
        check("reingresar al agua durante el mismo salto conserva el episodio", reentered.tracking());
        check("reingresar no concede un intento nuevo", reentered.budgetAttempts() == before.budgetAttempts());
        check("un episodio todavía vigente no informa un reinicio seco",
                !sim.controller.wasLastResetOnDrySupport());

        sim.inWater = false;
        sim.groundedOnDrySupport = true;
        sim.tick(12);
        assertEpisodeReset("alcanzar soporte seco reinicia el episodio", sim.controller.episodeSnapshot());
        check("salida natural registra el reinicio sobre soporte seco",
                sim.controller.wasLastResetOnDrySupport());
    }

    private static void testDrySupportDebouncePreventsBoundaryFlapping() {
        SimulatedWater sim = new SimulatedWater(true);
        sim.advanceThrough(9);
        int attemptsBefore = sim.controller.attempts();
        check("precondición: el episodio ya consumió un intento", attemptsBefore == 1);

        sim.inWater = false;
        sim.groundedOnDrySupport = true;
        sim.tick(10, WaterEscapeController.GUARD_DRY_SUPPORT_CONFIRM_TICKS);
        sim.tick(11, WaterEscapeController.GUARD_DRY_SUPPORT_CONFIRM_TICKS);
        sim.tick(12, WaterEscapeController.GUARD_DRY_SUPPORT_CONFIRM_TICKS);
        check("salida breve a suelo seco no cierra el episodio",
                sim.controller.isTracking() && sim.controller.attempts() == attemptsBefore);

        sim.inWater = true;
        sim.groundedOnDrySupport = false;
        sim.tick(13, WaterEscapeController.GUARD_DRY_SUPPORT_CONFIRM_TICKS);
        check("reingresar al agua cancela la ventana de confirmación",
                sim.controller.isTracking() && sim.controller.attempts() == attemptsBefore);

        sim.inWater = false;
        sim.groundedOnDrySupport = true;
        for (long tick = 14; tick < 14 + WaterEscapeController.GUARD_DRY_SUPPORT_CONFIRM_TICKS - 1; tick++) {
            sim.tick(tick, WaterEscapeController.GUARD_DRY_SUPPORT_CONFIRM_TICKS);
        }
        check("diecinueve ticks secos todavía conservan el episodio",
                sim.controller.isTracking() && sim.controller.attempts() == attemptsBefore);
        sim.tick(14 + WaterEscapeController.GUARD_DRY_SUPPORT_CONFIRM_TICKS - 1,
                WaterEscapeController.GUARD_DRY_SUPPORT_CONFIRM_TICKS);
        check("veinte ticks consecutivos sobre soporte seco completan el episodio",
                !sim.controller.isTracking() && sim.controller.attempts() == 0);
    }

    private static void testDrySupportDebounceToleratesBriefAirborneGaps() {
        SimulatedWater sim = new SimulatedWater(true);
        sim.advanceThrough(9);
        int attemptsBefore = sim.controller.attempts();

        sim.inWater = false;
        sim.groundedOnDrySupport = true;
        sim.tick(10, WaterEscapeController.GUARD_DRY_SUPPORT_CONFIRM_TICKS);
        sim.groundedOnDrySupport = false;
        sim.tick(11, WaterEscapeController.GUARD_DRY_SUPPORT_CONFIRM_TICKS);
        sim.tick(12, WaterEscapeController.GUARD_DRY_SUPPORT_CONFIRM_TICKS);
        sim.tick(13, WaterEscapeController.GUARD_DRY_SUPPORT_CONFIRM_TICKS);
        check("tres ticks breves en el aire conservan las observaciones secas acumuladas",
                sim.controller.isTracking() && sim.controller.attempts() == attemptsBefore);

        sim.groundedOnDrySupport = true;
        for (long tick = 14; tick < 14 + WaterEscapeController.GUARD_DRY_SUPPORT_CONFIRM_TICKS - 2; tick++) {
            sim.tick(tick, WaterEscapeController.GUARD_DRY_SUPPORT_CONFIRM_TICKS);
        }
        check("diecinueve observaciones apoyadas no cierran el episodio",
                sim.controller.isTracking() && sim.controller.attempts() == attemptsBefore);
        sim.tick(14 + WaterEscapeController.GUARD_DRY_SUPPORT_CONFIRM_TICKS - 1,
                WaterEscapeController.GUARD_DRY_SUPPORT_CONFIRM_TICKS);
        check("veinte observaciones apoyadas cierran el episodio aunque hubo saltos breves",
                !sim.controller.isTracking() && sim.controller.attempts() == 0);
    }

    private static void testDryExitRetainsShoreNavigationUntilConfirmed() {
        SimulatedWater sim = new SimulatedWater(true);
        sim.advanceThrough(9);
        BlockPos selectedShore = sim.controller.shore();
        int impulsesBeforeExit = sim.impulses.size();
        check("precondición: el rescate tiene una orilla activa", selectedShore != null);

        sim.inWater = false;
        sim.groundedOnDrySupport = true;
        sim.tick(10, WaterEscapeController.GUARD_DRY_SUPPORT_CONFIRM_TICKS);
        check("la salida seca aún conserva la propiedad de navegación",
                sim.lastTickResult && sim.controller.isTracking() && sim.controller.isActive());
        check("el destino estratégico no sustituye la orilla durante la confirmación",
                sim.navigationRequests.get(sim.navigationRequests.size() - 1).equals(selectedShore));
        check("la salida seca no aplica impulsos adicionales", sim.impulses.size() == impulsesBeforeExit);

        for (long tick = 11; tick <= 28; tick++) {
            sim.tick(tick, WaterEscapeController.GUARD_DRY_SUPPORT_CONFIRM_TICKS);
        }
        check("diecinueve observaciones secas mantienen el rescate como propietario",
                sim.lastTickResult && sim.controller.isTracking());
        sim.tick(29, WaterEscapeController.GUARD_DRY_SUPPORT_CONFIRM_TICKS);
        check("al confirmar suelo seco se libera la navegación de rescate",
                !sim.lastTickResult && !sim.controller.isTracking());
    }

    private static void testNaturalExitStartsIndependentEpisode() {
        SimulatedWater sim = new SimulatedWater(true);
        sim.advanceThrough(9);
        check("precondición: el episodio está activo antes de salir", sim.controller.isActive());
        sim.inWater = false;
        sim.groundedOnDrySupport = true;
        sim.tick(10);
        assertEpisodeReset("salir naturalmente del agua y apoyar en suelo seco reinicia el episodio", sim.controller.episodeSnapshot());

        sim.inWater = true;
        sim.groundedOnDrySupport = false;
        sim.advanceThrough(19);
        WaterEscapeController.EpisodeSnapshot secondEpisode = sim.controller.episodeSnapshot();
        check("el reingreso abre un episodio nuevo", secondEpisode.tracking() && secondEpisode.active());
        check("el presupuesto del segundo episodio empieza desde cero y consume solo su primer intento",
                secondEpisode.budgetAttempts() == 1);
        check("el segundo episodio no hereda orillas intentadas",
                secondEpisode.attemptedShores().size() == 1 && secondEpisode.escapeStartedAt() == 19L);
    }

    private static void assertPausePreserved(String label, WaterEscapeController.EpisodeSnapshot before,
                                             WaterEscapeController.EpisodeSnapshot after) {
        check(label + " conserva tracking", after.tracking() == before.tracking());
        check(label + " conserva intentos consumidos", after.budgetAttempts() == before.budgetAttempts());
        check(label + " conserva cooldown", after.nextAttemptAt() == before.nextAttemptAt());
        check(label + " conserva orillas intentadas", after.attemptedShores().equals(before.attemptedShores()));
        check(label + " conserva tiempo en agua", after.waterDwellTicks() == before.waterDwellTicks());
        check(label + " conserva exhausted", after.exhausted() == before.exhausted());
        check(label + " conserva el reloj de inicio de la última selección", after.escapeStartedAt() == before.escapeStartedAt());
    }

    private static void assertEpisodeReset(String label, WaterEscapeController.EpisodeSnapshot state) {
        check(label + ": tracking=false", !state.tracking());
        check(label + ": active=false", !state.active());
        check(label + ": exhausted=false", !state.exhausted());
        check(label + ": intentos=0", state.budgetAttempts() == 0);
        check(label + ": cooldown=0", state.nextAttemptAt() == 0L);
        check(label + ": orillas vacías", state.attemptedShores().isEmpty());
        check(label + ": permanencia=0", state.waterDwellTicks() == 0);
        check(label + ": sin destino", state.shore() == null);
        check(label + ": contadores temporales=0", state.idleTicks() == 0 && state.stuckTicks() == 0
                && state.escapeTicks() == 0 && state.jumpCooldown() == 0);
        check(label + ": reloj de escape=0", state.escapeStartedAt() == 0L);
        check(label + ": posición inicial sin seguimiento", Double.isNaN(state.lastX()) && state.lastZ() == 0.0D);
        check(label + ": distancia de misión reiniciada", state.bestMissionDistance() == Double.MAX_VALUE);
    }

    private static void check(String name, boolean condition) {
        assertions++;
        if (!condition) {
            throw new AssertionError(name);
        }
    }

    private static final class SimulatedWater {
        private final WaterEscapeController controller = new WaterEscapeController(WaterEscapeController.MAX_ATTEMPTS);
        private final List<BlockPos> navigationRequests = new ArrayList<>();
        private final List<BlockPos> impulses = new ArrayList<>();
        private boolean landingAvailable;
        private boolean inWater = true;
        private boolean groundedOnDrySupport;
        private boolean lastTickResult;

        private SimulatedWater(boolean landingAvailable) {
            this.landingAvailable = landingAvailable;
        }

        private void advanceThrough(long endInclusive) {
            long start = currentTickValue + 1L;
            for (long now = start; now <= endInclusive; now++) {
                tick(now);
            }
        }

        private long currentTickValue;

        private void tick(long now) {
            tick(now, 1);
        }

        private void tick(long now, int drySupportConfirmTicks) {
            currentTickValue = now;
            lastTickResult = controller.tickEpisode(now, inWater, groundedOnDrySupport, ORIGIN,
                    0.0D, 0.0D, 100.0D, DRY_GROUND::contains,
                    pos -> landingAvailable && DRY_LANDINGS.contains(pos),
                    navigationRequests::add, impulses::add, drySupportConfirmTicks);
        }
    }
}
