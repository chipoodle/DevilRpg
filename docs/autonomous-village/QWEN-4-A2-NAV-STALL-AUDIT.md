# Encargo para Qwen 4 — auditoría independiente del atasco A2N

**Estado:** preparado; pendiente de envío por la acción Qwen de AegisDesk.\
**Fecha:** 08-dic-2026.\
**Repositorio:** `chipoodle/DevilRpg`, workspace `/workspace`.\
**Rama observada:** `fix/nav-planner-resumable-zombies`.\
**HEAD base observado:** `253a0839355035347661a5baa54083e3ef2ddae0`.\
**Modo requerido:** auditoría independiente de solo lectura. No editar archivos ni ejecutar comandos que muten el workspace.

## Objetivo

Determinar, de forma independiente, las causas plausibles y la mejor estrategia de diagnóstico para el atasco prolongado de los ocho atacantes del ensayo `nav-siege-metrics-20261208i`. En particular, establecer qué evidencia distingue entre:
1. entidades/chunks que dejan de recibir ticks de IA;
2. entidades que siguen recibiendo ticks, pero con `NavExecutor` estancado;
3. `PathNavigation` que conserva un path pero no mueve;
4. goals que reclaman `MOVE` o alteran el estado de navegación;
5. lógica del harness/fixture que cambia el estado de la misión o congela el entorno.

No asumas que alguna hipótesis está confirmada.

## Evidencia de la corrida anterior

Traza: `/workspace/build/a2n/nav-siege-metrics-20261208i/nav-trace.log`\
Log: `/workspace/build/av/nav-siege-metrics-20261208i/game/logs/latest.log`\
GameDir aislado: `/workspace/build/av/nav-siege-metrics-20261208i/game`

La traza tiene 4,760,870 bytes, 14,029 líneas, 9,600 snapshots (1,200 por atacante) y 4,418 eventos. Conteos relevantes:
- `A2_TRYPLAN_ENTER=837`
- `MOVE_COMMAND=183`
- `CORE_APPROACH_SELECTED=1194`
- `SIEGE_LOCAL_SEARCH_COMPLETE=23`
- `SIEGE_LOCAL_SEARCH_PENDING=55`
- `ARRIVAL=16`
- `BREAK_LOS_DIAG=1024`
- `BREAK_STAND_CANDIDATE=1024`

Todos los atacantes registraron desplazamiento al inicio. La última muestra con movimiento se encuentra entre raid ticks 280 y 293. Después cada uno acumuló 907–920 snapshots consecutivos sin desplazamiento hasta raid tick 1200. Siete conservaron `TRAVERSING` y uno `PLANNING`. Los últimos eventos de navegación por UUID aparecen alrededor del tick 300.

La traza antigua no contiene contador de ticks de entidad, `isEffectiveAi()`, `isNoAi()`, goals activos, estado/path final de vanilla ni `NavExecutor.diag()` correlacionado durante la cola inmóvil. Por tanto no permite separar por sí sola un congelamiento de ticking de un atasco del ejecutor.

La ejecución fue exploratoria y reducida: fase A 600, fase B 1200 y recuperación 100 ticks. No equivale a la campaña A2N de aceptación completa. Resultado C4_FAIL; guardias 0/4 combatieron y trabajadores 0/12 reanudaron profesión. No declarar A2 PASS ni usar C4 como prueba concluyente de navegación.

## Archivos que debes auditar

- `src/main/java/com/chipoodle/devilrpg/entity/AggressiveZombieEntity.java`
  - `aiStep()`
  - `MoveToVillageCenterGoal`
  - `PursueTargetGoal`
  - asignación de `worldSiegeIndex`, `villageCenter`, objetivos de núcleo y cadena estratégica.
- `src/main/java/com/chipoodle/devilrpg/entity/nav/NavExecutor.java`
  - `tick()`, estados, invalidación/replanificación, envío de `moveTo`, esperas/cooldowns, `diag()`.
- `src/main/java/com/chipoodle/devilrpg/entity/nav/NavPlanner.java`
  - planificación incremental, presupuestos, estado reanudable.
- `src/main/java/com/chipoodle/devilrpg/debug/A2NavHarness.java`
  - lifecycle del run, carga/tickets de chunks, `traceTick`, configuración de fases, fixture y cierre.
- `docs/autonomous-village/2026-12-08-RESUMABLE-ZOMBIE-PURSUIT-RECONCILIATION.md`
- `docs/autonomous-village/CHATGPT-COLLABORATION-POLICY.md`

El árbol local contiene otros cambios en curso. No asumir que el HEAD base representa todo el código actual; indicar qué hallazgos dependen de modificaciones locales y no sobrescribirlas.

## Preguntas técnicas obligatorias

1. ¿Puede el harness seguir registrando snapshots de atacantes si sus chunks dejan de tickear? ¿Qué implica eso sobre chunk ticking, entity ticking y la ubicación del callback `traceTick`?
2. ¿El contador heredado `tickCount` es un indicador fiable de que `aiStep`/IA del mob avanzó? ¿Qué limitaciones tiene?
3. ¿Qué orden real tienen `aiStep`, `super.aiStep`, selector de goals y `PathNavigation` en esta versión de Minecraft/NeoForge? Identifica los puntos donde un goal puede sobrescribir o cancelar el movimiento.
4. ¿Qué condiciones de `NavExecutor` podrían dejar el estado `TRAVERSING` durante cientos de ticks sin nuevos `MOVE_COMMAND` ni progreso?
5. ¿Hay riesgo de que `MoveToVillageCenterGoal.tick()` reenvíe cadenas idénticas o que `PursueTargetGoal`/otro goal suspenda la autoridad de movimiento?
6. ¿La traza sugiere una anomalía común a los ocho atacantes (p.ej. fixture, dimensión, chunks, terreno, scheduler) o fallos individuales? Fundamenta.
7. Evalúa críticamente la instrumentación local recién añadida: `entityTickCountDiagA2()`, `effectiveAiDiagA2()` y `ai-health.tsv` que incluye `noAi`, vida, eliminación, `PathNavigation.isDone()`, path presente, target, goals activos y `NavExecutor.diag()`. ¿Es suficiente, tiene errores de API/semántica, o falta alguna señal? No modifiques el código.
8. Propón el experimento mínimo, seguro y reproducible que discrimine las hipótesis antes de una campaña A2N completa.

## Entregable

Escribe un informe independiente en un archivo NUEVO, sin tocar archivos existentes:
`docs/autonomous-village/QWEN-4-A2-NAV-STALL-REVIEW.md`

El informe debe incluir:
- resumen ejecutivo;
- hechos con referencias a archivo/método/línea;
- hipótesis ordenadas por probabilidad y evidencia a favor/en contra;
- revisión de instrumentación y posibles defectos;
- experimento mínimo recomendado;
- riesgos de falso positivo y límites;
- conclusión explícita: confirmado / probable / no demostrado.

No hagas cambios de código, no ejecutes `clean`, no cambies de rama, no hagas stash/reset/commit/push y no toques mundos. No declares PASS sin una ejecución real observada. Si necesitas datos no disponibles, indícalo como tal en vez de inventarlos.

## Criterios de aceptación del trabajo Qwen

El informe es útil solo si aporta análisis independiente y verificable, no si repite esta descripción. Debe identificar al menos una explicación nueva o refutar explícitamente hipótesis previas con razonamiento técnico. Todas las conclusiones deben poder ser contrastadas por ChatGPT contra el código real.

## Reintento de delegación — runtime q (09-dic-2026)

Se envió al modelo `unsloth/Qwen4-35B-A3B-GGUF` una auditoría read-only del run `nav-siege-liveness-20261208q`, con 3.600 ticks, C4_PASS, resultados A2 no concluyentes y casos IDX3/IDX4/IDX7/IDX8. La primera llamada a `local_llm_analyze_code` excedió el timeout; el segundo análisis y el chat breve devolvieron `LOCAL_LLM_EMPTY_RESPONSE`. No se obtuvo una revisión técnica. No se atribuyen hallazgos al modelo. El encargo sigue pendiente para cuando el endpoint responda.

### Reintentos adicionales (09-dic-2026)

- `local_llm_status` informa `connected=true`, el endpoint `/v1/models` responde y anuncia `unsloth/Qwen4-35B-A3B-GGUF`.
- Se probaron chat con prompt, chat con `messages`, ping mínimo y `local_llm_analyze_code` con un ejemplo Java de 1 línea. Todas las solicitudes Qwen4 devolvieron `LOCAL_LLM_EMPTY_RESPONSE`.
- El modelo alternativo listado `ollama/qwen3.5:9b` devolvió HTTP 404 al intentar completions. No se pudo obtener salida de texto.
- Conclusión: conectividad/listado de modelos no equivale a generación operativa. No se ha obtenido revisión técnica independiente en estos reintentos; no atribuir hallazgos a Qwen. Reintentar más adelante, sin bloquear la corrección dirigida por ChatGPT.
