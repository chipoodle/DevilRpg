# 2026-12-07 — Cierre del debounce de soporte seco y registro de validación

## Estado

**Corrección implementada y validación unitaria enfocada PASS.** La aceptación runtime integrada de retorno completo continúa ABIERTA: el servidor aislado no llegó a arrancar en la última ejecución acotada y no hay evidencia nueva que permita declararla PASS.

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
| `focusedWaterEscapeControllerTest` | **PASS** | 148 assertions; ejecución enfocada, 32 s |
| `gradle test` completo | NO CONCLUYENTE | Timeout a los 300 s durante `policyTest`; salida 137. No se marca PASS. |
| `runServer` integrado retorno guardia | BLOQUEADO / NO PASS | `compileJava` compiló la sonda integrada; NeoForge 21.1.249 descubrió DevilRpg, ejecutó la inicialización del mod y avanzó hasta el escaneo de suscriptores de eventos. El último registro es la suscripción de `VillagerSwingAnimSubscriber`; no aparece excepción ni crash report. El proceso quedó sin progreso durante la ventana de 240 s y AegisDesk lo terminó con exit 137. No se creó evidencia del escenario. Esto es un bloqueo de arranque/runtime del entorno de prueba, no un PASS funcional ni evidencia de un defecto en esa clase. No se insistirá con otra ejecución idéntica. |

La suite general sí dejó evidencia PASS para los gates que alcanzó antes del timeout: `compileJava`, `compileTestJava`, `foodIntegrationTest`, `foodNbtTest`, `FORESTRY_TREE_CLAIMS_TEST`, `FORESTRY_RESOURCE_TRACE_TEST`, `VILLAGE_GOAL_PRIORITY_TEST`, `GUARD_WATER_ESCAPE_POLICY_TEST` (10), `GUARD_MARCH_POLICY_TEST` (16), `GUARD_WAREHOUSE_TRIP_POLICY_TEST` (6), `TERRAIN_RAMP_GEOMETRY_TEST` (31), `SPAWN_PROTECTION_POLICY_TEST` (43), `MINE_DEPTH_POLICY_TEST` (774), `GUARD_SWING_ANIM_POLICY_TEST` (15), `SOUL_WOLF_HEALTH_POLICY_TEST` (5), `MINION_HEALTH_PRESERVATION_POLICY_TEST` (9), y varios gates de navegación hasta `TUNNEL_ACTION_PLANNER_TEST`. La salida se cortó antes de ejecutar `WaterEscapeControllerTest` dentro de esa campaña; por eso se ejecutó la prueba enfocada por separado y pasó 148/148.

## Validaciones anteriores que se conservan; no repetir sin cambio de código

Los siguientes resultados son históricos, ya registrados y siguen aplicando mientras no cambien sus áreas:
- `GuardMarchPolicyTest`: PASS, 16 assertions.
- `GuardWaterEscapePolicyTest`: PASS, 10 assertions.
- `WaterEscapeControllerTest` previo: PASS, 142 assertions antes de esta regresión adicional; queda supersedido para el conteo actual por 148 assertions.
- Rescate acuático de `AggressiveZombieEntity`: runtime aislado PASS, 312 ticks; salida física a tierra, soporte seco y rearme; preservar el comportamiento de 1 tick.
- Rescate después de combate y prioridad durante descanso: PASS en las campañas registradas en `2026-12-06-GUARD-WATER-REST-PRIORITY-PASS.md` y `2026-12-06-WATER-ESCAPE-ZOMBIE-DEFAULT-REGRESSION-PASS.md`.

No volver a ejecutar estos gates solo para reconstruir el historial. Reejecutarlos únicamente si cambia su código, una dependencia relevante o aparece una regresión.

## Pendiente explícito (no marcar como probado)

1. Repetir el escenario runtime integrado del guardia en mundo aislado, con orilla a nivel de superficie.
2. Verificar que el mismo guardia: sale físicamente del agua, acumula soporte seco, cierra `tracking`, conserva el destino de retorno, camina físicamente hacia la calle y solo entonces limpia la marca de retorno.
3. El oráculo de la sonda debe convertir cualquier `FAIL` de `summaryChecks` en veredicto final `FAIL`; nunca confiar solo en el argumento de `finish`.
4. No usar ni modificar `/workspace/run/world`.

## Protección de workspace

- Rama de trabajo: `test/guard-water-rescue-runtime`.
- No borrar ni stagear el checkpoint preexistente `docs/autonomous-village/2026-12-03-MASTER-CHECKPOINT-RECONSTRUIDO.md`.
- No ejecutar `clean`, reset, force push ni borrar evidencia de `build/water-escape-lab`.

## Ampliación de causa raíz y prevención

La investigación posterior confirmó que el fallo principal no era el selector de orillas: `tickEpisode()` liberaba prematuramente la propiedad de navegación durante la ventana de confirmación seca, permitiendo que el retorno estratégico sobrescribiera el `WALK_TARGET` de la orilla. La corrección mantiene el rescate como propietario hasta completar las 20 observaciones secas. La tarea focal `waterEscapeControllerTest` pasa con 154 aserciones. El análisis completo, los invariantes y la evidencia de las fixtures integradas (incluidos los bloqueos por alturas incoherentes) están en `docs/autonomous-village/2026-12-07-GUARD-WATER-ESCAPE-ROOT-CAUSE-AND-REGRESSION-PREVENTION.md`. La aceptación integrada quedó PASS en `guard-water-return-integrated-20261206s` (584 ticks, 21 checks PASS, 0 FAIL).
