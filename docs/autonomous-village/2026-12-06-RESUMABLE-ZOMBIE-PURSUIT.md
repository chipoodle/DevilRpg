# Corrección de persecución zombi con A* reanudable

**Fecha:** 2026-12-06
**Rama:** `fix/nav-planner-resumable-zombies`
**Proyecto:** DevilRpg · Minecraft 1.21.1 · NeoForge 21.1.249
**Estado al 08-dic-2026:** implementación, compilación global y suite completa `gradle test` PASS; runtime táctico específico PENDIENTE.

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

## Validación pendiente — runtime táctico aún no cerrado

**Actualización 08-dic-2026:** `gradle compileJava compileTestJava --console=plain` PASS (Java 21, 19m45s, incluye las 5364 fuentes NeoForge); `gradle test --console=plain` PASS (Java 21, 6m11s, 16 tareas; `SKILL_CAPABILITY_INTEGRATION_TEST` 416 assertions, `VILLAGE_PERSISTENCE_INTEGRATION_TEST` 648, `WATER_ESCAPE_CONTROLLER_TEST` 137 y resto de políticas). La suite incluye `NAV_SCENARIO_CONTRACT_TEST` (253 comprobaciones), que valida el catálogo pero no ejecuta Minecraft. Evidencia y advertencias de entorno en `2026-12-08-RESUMABLE-ZOMBIE-PURSUIT-RECONCILIATION.md`.

- [ ] Runtime en GameDir desechable con objetivos tácticos sin línea de visión.
- [ ] Runtime con 17 zombis simultáneos y evidencia de progreso físico.
- [ ] Verificar ausencia de ticks congelados/deadlines y medir el presupuesto agregado.
- [ ] Confirmar que no hay regresión en BREAK/BUILD, escaleras, DROP, guardias y asedio.
- [x] Ejecutar el gate completo `gradlew.bat test` con Java 21 — `BUILD SUCCESSFUL` (1m56s); incluye `NAV_PLANNER_STATE_TEST`, `NAV_PLANNING_TICK_BUDGET_TEST`, `VILLAGE_PERSISTENCE_INTEGRATION_TEST` (648 assertions) y demás suites.
- [x] Ejecutar `python tools/lint_aldea.py --strict` — `OK (sin patrones peligrosos)`.
- [x] Revisar diff-check; se corrigieron espacios finales del documento de esta nota.
- [ ] Validación de runtime táctico en GameDir desechable según el procedimiento de seguridad.
- [ ] Revisar diff final, commit, publicar la rama y fusionar únicamente después de las validaciones anteriores.

## Seguridad de runtime

Seguir `2026-12-04-RUNTIME-ISOLATION-AND-TEST-PROCEDURE.md`: cada corrida usa un RUN_ID nuevo, init script que valida el GameDir y `-Pa2nGameDirectory` apuntando a `build/`. Nunca ejecutar contra `/workspace/run`, ni modificar mundos guardados. No reutilizar ni borrar laboratorios o evidencias.

El modo `raid` del arnés A2N existente no valida esta corrección: marca los atacantes con `worldSiegeIndex=0`, por lo que excluye deliberadamente el camino táctico fuera de asedio. No usar sus resultados como evidencia de esta corrección. Hace falta un fixture táctico no-siege específico antes de atribuir PASS runtime.
