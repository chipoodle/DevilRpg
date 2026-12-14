# Estabilización del episodio de rescate acuático de guardias

**Fecha:** 05-dic-2026  
**Repositorio:** `chipoodle/DevilRpg`  
**Rama:** `test/guard-water-rescue-runtime`  
**HEAD base de la campaña:** `71a5a4cf`  
**Estado:** corrección de debounce implementada; `policyTest` PASS; runtime COMBAT R PASS 10/10; suite completa `gradle test` PASS. Cambios preparados en la rama temática; sin merge a la rama predeterminada.

## Contexto y hallazgo

La campaña P resolvió el falso positivo de la comprobación de reinicio: el probe muestreaba el estado del guardia después del movimiento del tick, mientras que el reinicio del controlador ocurría antes, sobre soporte seco. La telemetría directa de `VillagerGuardGoal` registró los reinicios con `inWater=false`, `onGround=true` y `drySupport=true`.

La campaña Q confirmó una segunda anomalía real: el guardia podía cruzar repetidamente el borde agua/tierra mientras volvía a un destino estratégico situado dentro del estanque. Se observaron diez reinicios de episodio en una sola ejecución. Aunque cada reinicio ocurrió al pisar soporte seco, los intervalos cortos permitían rearmar el presupuesto durante oscilaciones de borde.

## Corrección aplicada

- `WaterEscapeController` incorpora confirmación consecutiva de soporte seco por ticks de juego.
- Los guardias requieren **20 ticks consecutivos (1 segundo)** de soporte seco antes de completar el episodio y rearmar el presupuesto.
- Volver al agua o perder soporte seco reinicia la ventana de confirmación.
- Varias comprobaciones en el mismo tick cuentan una sola vez.
- El contador de confirmación se limpia al comenzar un episodio nuevo y al completar/resetear el actual.
- La confirmación se aplica en `canUse()`, `tick()` y en el ciclo del controlador para cubrir Goal detenido y Goal activo.
- El camino predeterminado del controlador conserva confirmación de 1 tick; las llamadas de `AggressiveZombieEntity` no cambian su comportamiento histórico.
- La telemetría de reinicio se captura en el instante del reset mediante `lastResetOnDrySupport`, evitando inferir el soporte a partir de una muestra posterior al movimiento.

## Archivos de producción y pruebas modificados

- `src/main/java/com/chipoodle/devilrpg/entity/WaterEscapeController.java`
- `src/main/java/com/chipoodle/devilrpg/entity/goal/VillagerGuardGoal.java`
- `src/test/java/com/chipoodle/devilrpg/entity/WaterEscapeControllerTest.java`

La corrección previa de transferencia de navegación durante adquisición/pérdida de enemigo en `VillagerGuardGoal` se conserva en el mismo diff temático.

## Validación de políticas

Comando: `gradle policyTest`  
Java 21; Gradle Wrapper 8.8; exit code 0; duración 5m14s.

- `GUARD_WATER_ESCAPE_POLICY_TEST`: PASS (10 assertions).
- `WATER_ESCAPE_CONTROLLER_TEST`: PASS (142 assertions).
- `policyTest`: BUILD SUCCESSFUL.

Se añadió `testDrySupportDebouncePreventsBoundaryFlapping`, que verifica:
- Una salida breve a suelo seco no reinicia el episodio.
- Reingresar al agua cancela la ventana de confirmación.
- Diecinueve ticks secos no bastan.
- Veinte ticks consecutivos sobre soporte seco completan el episodio.

## Validación runtime

Todas las ejecuciones usaron mundos y GameDir desechables bajo `build/water-escape-lab/`; no se abrió ni modificó el mundo original.

### Run P — instrumentación de reset exacto

- Run: `guard-water-combat-resume-20261205p`.
- La prueba detectó un falso positivo por muestreo posterior al movimiento. El registro de producción confirmó que los resets reales se ejecutaron con soporte seco.
- No se acepta P como resultado funcional final.

### Run Q — confirmación de la discrepancia

- Run: `guard-water-combat-resume-20261205q`.
- PASS del contrato de combate y reanudación, pero se detectaron diez reinicios en una ejecución.
- Este hallazgo motivó el debounce de 20 ticks.

### Run R — debounce y reanudación tras combate

- Run: `guard-water-combat-resume-20261205r`.
- GameDir aislado: `build/water-escape-lab/guard-water-combat-resume-20261205r/game`.
- Resultado: **PASS, 10/10 checks**, 385 ticks, exit code 0.
- `episodeResets=0`; `prematureEpisodeReset=false`.
- El guardia tomó al enemigo, se aproximó (distancia inicial 7.456; mínima 0.548), mantuvo el episodio y el presupuesto durante el combate, no consumió intentos de agua durante el combate y reanudó el rescate al terminar.
- Al reanudar: intento 2, `nextAttemptAt=585`, controlador activo, orilla `-9,-61,-8`, `inWater=true`.
- La prueba incluyó `water_episode_rearming_is_bounded`; no hubo reinicios de episodio en el escenario R.

R demuestra la conservación y reanudación del episodio bajo combate y elimina la oscilación de reinicios observada en Q. La salida física completa a una orilla y la reanudación posterior de patrulla/equipo/retorno/descanso siguen siendo gates separados.

## Gate completo

- `gradle test`: **BUILD SUCCESSFUL**, exit code 0, duración 7m09s, Java 21 / Gradle Wrapper 8.8. Incluye `compileJava`, `compileTestJava`, `policyTest`, `FOOD_INTEGRATION_TEST`, `FOOD_STATE_NBT_TEST`, `SKILL_CAPABILITY_INTEGRATION_TEST` (416 assertions), `VILLAGE_PERSISTENCE_INTEGRATION_TEST` (648 assertions), POI persistence y demás suites. `GUARD_WATER_ESCAPE_POLICY_TEST` 10 assertions; `WATER_ESCAPE_CONTROLLER_TEST` 142 assertions. Los warnings JNA/OSHI del entorno Linux al consultar hardware no afectaron el exit code.

## Git y preservación

- Commit creado: `3ae01ca9` — `fix(guards): debounce dry-support episode resets`.
- Push completado a `origin/test/guard-water-rescue-runtime`; fetch posterior confirmó `relation=identical`, `localOnly=0`, `remoteOnly=0`.
- No se hizo merge a `feature/autonomous-village`; la rama predeterminada permanece intacta.
- El checkpoint histórico no rastreado `docs/autonomous-village/2026-12-03-MASTER-CHECKPOINT-RECONSTRUIDO.md` permanece preservado y fuera del stage.
- No se ejecutaron `clean`, reset, borrado de mundos ni limpieza de evidencia.

## Pendientes antes de cierre

1. Ejecutar regresiones runtime de patrulla, marcha, almacén/equipo, retorno y descanso después de una salida acuática estable.
2. Ejecutar una campaña equivalente para `AggressiveZombieEntity` para confirmar que el debounce específico de guardias no alteró el ciclo del zombi.
3. Ejecutar `git diff --check` en un entorno con acceso al ejecutable Git; AegisDesk no expone un comando Git arbitrario, por lo que se hizo revisión manual del diff.
4. Integrar a `feature/autonomous-village` únicamente después de que los gates runtime restantes estén verificados.
