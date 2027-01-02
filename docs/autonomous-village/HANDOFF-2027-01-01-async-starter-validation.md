# HANDOFF — 2027-01-01: Validación runtime del asentamiento inicial (fix asíncrono)

## Punto de retomada

Rama: `feature/guard-companion-phases` (sobrescritura vigente de la regla de rama única de
AGENTS.md, autorizada expresamente por el usuario para este alcance).

## Qué se hizo (esta sesión)

`StarterSettlementManager` se reescribió de materialización síncrona a **máquina de estados
asíncrona** por tick:

- Causa raíz del bloqueo: `ensure()`/`evaluate()` pedía chunks con `level.getChunk(...)`
  (bloqueante) en el hilo del servidor mientras escaneaba hasta 16 candidatos. En un mundo nuevo
  esos chunks no existen, el hilo se estaciona en `managedBlock`, el dedicated server supera el
  watchdog y muere antes de materializar el asentamiento; el probe de compañero colgaba por eso.
- Ahora: tickets de chunk propios + `getChunkFuture` disparados desde el pool de workers;
  clasificación y colocación solo cuando el área del candidato está FULL; avance por tick
  (`advance`) con presupuesto de espera por candidato y descenso al siguiente si expira.
- Sin cambios de contrato: `onRitualGenerated`, `tick`, `ensure`, SavedData/NBT y la política de
  selección siguen igual; `overlapsExistingStructure` solo lee metadata (`startsForStructure`).

## Verificación estática (PASS)

- `compileJava` PASS.
- `checkstyleMain` limpio (0 warnings / 0 errors).
- `starterSettlementPolicyTest` PASS — 312 checks.
- `starterSettlementSavedDataTest` PASS — 19 checks.

## Siguientes pasos exactos (retomar aquí)

1. Probe del asentamiento inicial (dedicated server desechable, seed 424242, modo normal), en
   background desde la raíz del repo:
   `python build/tmp/run_starter_probe.py asyncfix1 424242 normal`
   - El runner se niega a reusar `build/starter-lab/server-asyncfix1` si existe; si quedó de un
     intento anterior, usar tag nuevo (asyncfix2, …).
   - Monitorear `build/tmp/starter-probe-asyncfix1.log` y el reporte
     `build/starter-lab/report-asyncfix1/starter-settlement-probe-report.txt`.
   - El probe detiene el servidor solo al terminar (haltServer cuando `done`); el watchdog del
     server properties tiene auto-stop.
2. Si PASS, probe de compañero (fases 2b/3):
   `python build/tmp/run_companion_probe.py compasync1 424242`
   (GameDir `build/companion-lab/server-compasync1`, reporte
   `build/companion-lab/report-compasync1/companion-runtime-probe-report.txt`.)
3. Con ambos resultados: actualizar `docs/ESTADO-ACTUAL.md` y `docs/PENDIENTE.md`, commit y push.
4. Si FAIL o hang: capturar `logs/latest.log` del GameDir desechable y buscar watchdog/stacktrace;
   el diagnóstico apunta a cualquier `getChunk` bloqueante remanente en el hilo del servidor.

## Recordatorios operativos (AGENTS.md)

- Identidad de commit: `Chipoodle <ccsh23@gmail.com>`, pasada explícitamente a cada commit.
- Prohibido: `clean`, reset destructivo, force-push, borrar `build/`, `run/` o `logs/` completos.
- Los probes usan GameDirs desechables; al terminar, matar solo el árbol de procesos del run.
- Stagear rutas exactas, revisar diff/estado antes de cada commit y push sin force tras validar.
