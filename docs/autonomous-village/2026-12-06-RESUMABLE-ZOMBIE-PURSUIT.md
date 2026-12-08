# Corrección de persecución zombi con A* reanudable

**Fecha:** 2026-12-06
**Rama:** `fix/nav-planner-resumable-zombies`
**Proyecto:** DevilRpg · Minecraft 1.21.1 · NeoForge 21.1.249
**Estado al 08-dic-2026:** implementación, compilación global y suite completa `gradle test` PASS; runtime táctico no-siege 3/3 PASS con 17 zombis por corrida. BREAK/BUILD/DROP/escaleras y runtime de asedio aún pendientes.

## Problema que se corrige

La primera planificación táctica podía caer al planificador local síncrono cuando el objetivo estaba detrás de una obstrucción o fuera del alcance táctico inicial. En una concentración de entidades, esa ruta podía concentrar trabajo en un tick y producir la apariencia de zombis congelados.

## Cambios de implementación

### A* reanudable para persecución

- Cada `NavExecutor` mantiene su propio `GlobalSearchHandle` táctico.
- La búsqueda global conserva OPEN/CLOSED y predecesores entre ticks; no publica rutas parciales.
- La persecución táctica se procesa antes de invocar el planificador local síncrono.
- La búsqueda primaria acepta objetivos cercanos aunque no exista línea de visión. La línea de visión se exige únicamente para probar el fallback corto sin BREAK.
- El radio horizontal de búsqueda táctica es 24 bloques; la distancia máxima del objetivo táctico se amplió a 32 bloques.
- El fallback sin BREAK utiliza el mismo ejecutor y el mismo propietario de MOVE. No se registra un segundo controlador de movimiento.
- Se conserva la exclusión de entidades dentro del contexto de asedio para no alterar su flujo de órdenes.

### Presupuesto cooperativo

`NavPlanningTickBudget` usa un presupuesto compartido nominal de 6 ms, slices máximos de 350 μs y un máximo de 17 UUID distintos por tick. La lista elegible se forma con los propietarios activos observados en el tick anterior, ordenados por UUID, y se selecciona una ventana rotativa según el tick. Cada UUID recibe como máximo una slice por tick. El tiempo real consumido se descuenta al completar la slice.

La primera activación de un servidor sin propietarios registrados permite una primera concesión; a partir del siguiente tick opera la ventana estable con rotación.

## Pruebas estáticas ejecutadas

Comando ejecutado con Java 21 desde `/workspace`:

```text
gradle compileJava compileTestJava policyTest
```

**Resultado:** `BUILD SUCCESSFUL`, exit code 0, 5m06s.

Comprobaciones relevantes:
- `NAV_PLANNER_STATE_TEST: OK`: A* reanudable conserva su estado, no publica rutas parciales y reconstruye la ruta completa.
- `NAV_PLANNING_TICK_BUDGET_TEST: 10 assertions` (08-dic): además de slice acotada, concesión por UUID/tick, cobro de tiempo y límite duro de 17 propietarios, valida que un nuevo servidor con contador reiniciado no herede propietarios/leases de la época anterior.
- `NAV_SEARCH_BASELINE_TEST: OK (119 comprobaciones)`.
- `SIEGE_WAVE_TEST: OK`.
- `WORLD_SIEGE_POLICY_TEST: OK`.
- Resto de `policyTest`: PASS según salida completa del job AegisDesk `84c07ec3-af76-4c3f-a253-3021d580e7dd`.

## Validación runtime — persecución no-siege PASS; traversal/asedio pendientes

**Actualización 08-dic-2026:** `gradle compileJava compileTestJava --console=plain` PASS (Java 21, 19m45s, incluye las 5364 fuentes NeoForge); `gradle test --console=plain` PASS (Java 21, 6m11s, 16 tareas; `SKILL_CAPABILITY_INTEGRATION_TEST` 416 assertions, `VILLAGE_PERSISTENCE_INTEGRATION_TEST` 648, `WATER_ESCAPE_CONTROLLER_TEST` 137 y resto de políticas). `NAV_SCENARIO_CONTRACT_TEST` (253) valida el catálogo, no runtime. Además, el servidor dedicado real ejecutó tres corridas no-siege independientes (`tactical-pursuit-runtime-20261208u`, `...v`, `...w`): 17/17 targets inicialmente ocluidos, 17/17 conservaron objetivo/goal, avanzaron ≥1.5 bloques y sobrevivieron en cada corrida; 0 búsquedas globales fallidas y 0 agotamientos de presupuesto. Máximos durante persecución 281.758/120.631/124.980 ms; p95 75.304/69.757/84.145 ms. Run w eliminó el error del parser flat pero registró un retraso de preparación de 2.152 s antes de la medición. El fixture inyecta FakePlayers y no valida adquisición natural ni cliente visual. Evidencia detallada en `2026-12-08-RESUMABLE-ZOMBIE-PURSUIT-RECONCILIATION.md`.

- [x] Runtime en GameDir desechable con objetivos tácticos inicialmente sin LOS — 3/3 corridas PASS.
- [x] Runtime con 17 zombis simultáneos y evidencia de progreso físico — 17/17 en las tres corridas.
- [x] Medir presupuesto agregado/deadlines — 0 búsquedas fallidas, 0 agotamientos; max tick 281.758/120.631/124.980 ms y p95 75.304/69.757/84.145 ms durante persecución.
- [ ] Confirmar runtime BREAK/BUILD, escaleras y DROP.
- [ ] Confirmar runtime de asedio; el fixture actual es no-siege.
- [x] Ejecutar el gate completo `gradlew.bat test` con Java 21 — `BUILD SUCCESSFUL` (1m56s); incluye `NAV_PLANNER_STATE_TEST`, `NAV_PLANNING_TICK_BUDGET_TEST`, `VILLAGE_PERSISTENCE_INTEGRATION_TEST` (648 assertions) y demás suites.
- [x] Ejecutar `python tools/lint_aldea.py --strict` — `OK (sin patrones peligrosos)`.
- [x] Revisar diff-check; se corrigieron espacios finales del documento de esta nota.
- [x] Validación de runtime táctico no-siege en GameDir desechable; 3/3 PASS. Adquisición natural de jugador y cliente visual no están cubiertos por el fixture FakePlayer.
- [ ] Revisar diff final, commit y publicar las evidencias/cambios del harness. Fusionar únicamente después de las regresiones BREAK/BUILD/DROP/escaleras y asedio.

## Seguridad de runtime

Seguir `2026-12-04-RUNTIME-ISOLATION-AND-TEST-PROCEDURE.md`: cada corrida usa un RUN_ID nuevo, init script que valida el GameDir y `-Pa2nGameDirectory` apuntando a `build/`. Nunca ejecutar contra `/workspace/run`, ni modificar mundos guardados. No reutilizar ni borrar laboratorios o evidencias.

El modo `raid` del arnés A2N existente no valida esta corrección: marca los atacantes con `worldSiegeIndex=0`, por lo que excluye deliberadamente el camino táctico fuera de asedio. El fixture no-siege específico ya existe y pasó 3/3; los resultados de `raid` siguen sin sustituir la prueba separada de asedio.
