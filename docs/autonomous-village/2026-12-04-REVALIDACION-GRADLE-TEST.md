# Revalidación completa tras corrección de prioridad acuática

**Fecha:** 04-dic-2026  
**Repositorio:** `chipoodle/DevilRpg`  
**Rama:** `feature/autonomous-village`  
**HEAD base:** `bdb05a515afe254cf55c387269ad3c6c2ce5d669`  
**Estado:** `gradle test` PASS sobre el árbol de trabajo modificado; cambios aún no publicados.

## Motivo

Después de reanudar la sesión tras la suspensión del equipo se completaron las llamadas pendientes a la firma de cuatro parámetros de `GuardWaterEscapePolicy.shouldPrioritizeRescue`. La política ya no recibe el estado `sleeping`: el sueño no puede bloquear el rescate de supervivencia. Se reforzó `GuardWaterEscapePolicyTest` para comprobar expresamente ese escenario.

## Comando ejecutado

```bash
gradle test
```

- Java: 21
- Gradle Wrapper: 8.8
- Directorio: `/workspace`
- Job AegisDesk: `1a92abaf-3443-4e81-8955-9fe46ef06eec`
- Exit code: 0
- Duración: 485392 ms (8m 4s)
- Resultado final: **BUILD SUCCESSFUL**
- Tareas: 16 actionable; 10 ejecutadas y 6 up-to-date.

## Resultados relevantes

- `compileJava`: PASS.
- `compileTestJava`: PASS.
- `FOOD_INTEGRATION_TEST`: PASS.
- `FOOD_STATE_NBT_TEST`: PASS.
- `GUARD_WATER_ESCAPE_POLICY_TEST`: PASS, 10 assertions.
- `WATER_ESCAPE_CONTROLLER_TEST`: PASS, 137 assertions.
- `GUARD_MARCH_POLICY_TEST`: PASS, 11 assertions.
- `MINION_HEALTH_PRESERVATION_POLICY_TEST`: PASS, 9 assertions.
- Resto de `policyTest`: PASS.
- `NAV_SCENARIO_CONTRACT_TEST`: PASS, 253 comprobaciones (contrato, no evidencia runtime).
- `PoiPersistenceReport.autotest`: PASS, 15 casos, 0 fallos.
- `SKILL_CAPABILITY_INTEGRATION_TEST`: PASS, 416 assertions.
- `VILLAGE_PERSISTENCE_INTEGRATION_TEST`: PASS, 648 assertions.
- Tarea final `test`: PASS.

## Advertencias no bloqueantes

Durante `villagePersistenceTest`, OSHI intentó consultar hardware y JNA no pudo mapear su biblioteca nativa temporal (`failed to map segment from shared object`). Minecraft registró warnings de CPU/memoria; la prueba de persistencia continuó, completó sus 648 assertions y Gradle terminó con código 0. También hubo advertencias de APIs Gradle obsoletas para Gradle 9. No se interpretan como fallos funcionales de DevilRpg.

## Límites de esta evidencia

- Este gate valida compilación y pruebas automatizadas headless, no una partida real ni la interacción de GUI.
- No valida todavía reanudación de tareas del guardia después de llegar a suelo seco, combate/marcha simultáneos, ni el ciclo equivalente de zombies en runtime.
- No declara A2/C4 PASS.
- No se ejecutó `clean`, no se tocaron mundos y no se hizo commit/push en esta ejecución.

## Siguiente paso

Actualizar checkpoint e índices, verificar `git status`, revisar el diff final, hacer fetch/compare con `origin/feature/autonomous-village`, stagear rutas explícitas y publicar solo si la rama no diverge. Mantener sin stage el checkpoint histórico reconstruido de 03-dic hasta revisarlo como artefacto separado.
