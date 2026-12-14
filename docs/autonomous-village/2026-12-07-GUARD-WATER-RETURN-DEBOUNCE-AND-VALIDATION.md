# 2026-12-07 — Cierre del debounce de soporte seco y registro de validación

## Estado

**Corrección implementada y cierre funcional confirmado.** La prueba unitaria enfocada pasa con 154 aserciones y la aceptación runtime integrada `guard-water-return-integrated-20261206s` pasa con 21 checks y 0 FAIL. Los intentos posteriores `20261207p` y `20261207q` no invalidan esa evidencia: ambos fallaron antes de ejecutar el escenario por problemas del lanzador/entorno de Gradle.

## Causa corregida

La confirmación del episodio de agua de los guardias exigía 20 ticks estrictamente consecutivos apoyados en suelo seco. Un guardia que ya había salido del agua podía perder el contador al caminar por terreno irregular y quedar brevemente en el aire. El episodio seguía activo incluso después de alcanzar la calle y reingresar al pueblo.

La política nueva conserva veinte observaciones reales de soporte seco y tolera huecos breves de hasta cuatro ticks entre observaciones apoyadas:
- Un hueco de hasta 4 ticks no borra las observaciones secas ya acumuladas.
- Si el hueco supera 4 ticks, se reinicia la ventana.
- Reingresar al agua reinicia inmediatamente la ventana; no existe gracia para agua.
- Varias consultas del mismo game tick siguen contando una sola observación.
- La confirmación sigue siendo exclusiva de guardias (20 observaciones); el comportamiento por defecto del controlador compartido para zombies conserva 1 tick.

## Archivos cambiados

- `src/main/java/com/chipoodle/devilrpg/entity/WaterEscapeController.java`
  - Nueva constante `GUARD_DRY_SUPPORT_GAP_TOLERANCE_TICKS = 4`.
  - `confirmDrySupport` separa reingreso al agua, pérdida temporal de apoyo y acumulación de soporte seco.
- `src/test/java/com/chipoodle/devilrpg/entity/WaterEscapeControllerTest.java`
  - Nueva regresión `testDrySupportDebounceToleratesBriefAirborneGaps`.
  - Comprueba que tres ticks breves en el aire no borran las observaciones previas, que 19 observaciones no cierran el episodio y que la número 20 sí lo cierra.
  - Se conserva `testDrySupportDebouncePreventsBoundaryFlapping`, que verifica reingreso al agua y confirmación seca completa.

## Validación de este cambio

| Comprobación | Resultado | Observación |
|---|---|---|
| `compileJava` | PASS | Compilación de producción dentro de `gradle test` |
| `compileTestJava` | PASS | Compilación de pruebas dentro de `gradle test` |
| `waterEscapeControllerTest` | **PASS** | 154 assertions; ejecución enfocada, 2m14s, exit 0 |
| `gradle test` completo | NO CONCLUYENTE | Timeout a los 300 s durante `policyTest`; salida 137. No se marca PASS. |
| `runServer` integrado retorno guardia (`20261206s`) | **PASS** | Mundo plano aislado, fixture a Y=-60; mismo guardia salió del agua, confirmó soporte seco, conservó el destino, avanzó físicamente y completó el retorno. 584 ticks, 21 checks PASS, 0 FAIL; exit 0. |

La suite general sí dejó evidencia PASS para los gates que alcanzó antes del timeout: `compileJava`, `compileTestJava`, `foodIntegrationTest`, `foodNbtTest`, `FORESTRY_TREE_CLAIMS_TEST`, `FORESTRY_RESOURCE_TRACE_TEST`, `VILLAGE_GOAL_PRIORITY_TEST`, `GUARD_WATER_ESCAPE_POLICY_TEST` (10), `GUARD_MARCH_POLICY_TEST` (16), `GUARD_WAREHOUSE_TRIP_POLICY_TEST` (6), `TERRAIN_RAMP_GEOMETRY_TEST` (31), `SPAWN_PROTECTION_POLICY_TEST` (43), `MINE_DEPTH_POLICY_TEST` (774), `GUARD_SWING_ANIM_POLICY_TEST` (15), `SOUL_WOLF_HEALTH_POLICY_TEST` (5), `MINION_HEALTH_PRESERVATION_POLICY_TEST` (9), y varios gates de navegación hasta `TUNNEL_ACTION_PLANNER_TEST`. La salida se cortó antes de ejecutar `WaterEscapeControllerTest` dentro de esa campaña; por eso se ejecutó la tarea focal por separado y pasó 154/154.

## Validaciones anteriores que se conservan; no repetir sin cambio de código

Los siguientes resultados son históricos, ya registrados y siguen aplicando mientras no cambien sus áreas:
- `GuardMarchPolicyTest`: PASS, 16 assertions.
- `GuardWaterEscapePolicyTest`: PASS, 10 assertions.
- `WaterEscapeControllerTest` previo: PASS, 142 assertions antes de esta regresión adicional; queda supersedido para el conteo actual por 148 assertions.
- Rescate acuático de `AggressiveZombieEntity`: runtime aislado PASS, 312 ticks; salida física a tierra, soporte seco y rearme; preservar el comportamiento de 1 tick.
- Rescate después de combate y prioridad durante descanso: PASS en las campañas registradas en `2026-12-06-GUARD-WATER-REST-PRIORITY-PASS.md` y `2026-12-06-WATER-ESCAPE-ZOMBIE-DEFAULT-REGRESSION-PASS.md`.

No volver a ejecutar estos gates solo para reconstruir el historial. Reejecutarlos únicamente si cambia su código, una dependencia relevante o aparece una regresión.

## Pendientes y límites de validación

1. El escenario integrado principal está cerrado con PASS en `guard-water-return-integrated-20261206s` (21 checks, 0 FAIL).
2. Los intentos auxiliares `20261207p` y `20261207q` fallaron antes de ejecutar el escenario: `p` por cargar la sonda mediante un `GroovyShell` con classloader no rastreable; `q` por `java.io.IOException: Input/output error` al inicializar Gradle. Ninguno produjo evidencia funcional ni debe contarse como FAIL de producto.
3. No usar ni modificar `/workspace/run/world`.
4. Mantener el oráculo estricto: cualquier `FAIL` de `summaryChecks` debe forzar veredicto final `FAIL`.

## Protección de workspace

- Rama de trabajo: `test/guard-water-rescue-runtime`.
- No borrar ni stagear el checkpoint preexistente `docs/autonomous-village/2026-12-03-MASTER-CHECKPOINT-RECONSTRUIDO.md`.
- No ejecutar `clean`, reset, force push ni borrar evidencia de `build/water-escape-lab`.

## Ampliación de causa raíz y prevención

La investigación posterior confirmó que el fallo principal no era el selector de orillas: `tickEpisode()` liberaba prematuramente la propiedad de navegación durante la ventana de confirmación seca, permitiendo que el retorno estratégico sobrescribiera el `WALK_TARGET` de la orilla. La corrección mantiene el rescate como propietario hasta completar las 20 observaciones secas. La tarea focal `waterEscapeControllerTest` pasa con 154 aserciones. El análisis completo, los invariantes y la evidencia de las fixtures integradas (incluidos los bloqueos por alturas incoherentes) están en `docs/autonomous-village/2026-12-07-GUARD-WATER-ESCAPE-ROOT-CAUSE-AND-REGRESSION-PREVENTION.md`. La aceptación integrada quedó PASS en `guard-water-return-integrated-20261206s` (584 ticks, 21 checks PASS, 0 FAIL).

## Re-verificación 14-dic-2026

Se re-ejecutó el escenario integrado `REST_PRIORITY` sobre `feature/autonomous-village@45de6733` en GameDir nuevo (`guard-water-return-integrated-20261214b`): PASS, 21/21 checks, 482 ticks, `episodeResets=1`, `prematureEpisodeReset=false`, retorno físico completado (`distanceAtDry=68.15`, `bestDistance=2.80`), `BUILD SUCCESSFUL in 1m 10s`, exit 0. Detalle en `docs/autonomous-village/2026-12-14-RUNTIME-RECONCILIATION-LICHEN-WATER-RETREAT.md`.
