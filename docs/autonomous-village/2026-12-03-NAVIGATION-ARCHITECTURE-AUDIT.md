> **ADDENDUM DE VIGENCIA — 03-dic-2026:** esta matriz es una fotografía histórica de la base `5e02cf1`/`f20e674`. La migración posterior `ed4bf203` movió el episodio completo de `EscapeWaterGoal` a `WaterEscapeController`; el fix `f626b62d` añadió validación de orilla seca/pisable y la repetición runtime quedó documentada en `ae479783`. En el código actual, `EscapeWaterGoal` es adaptador de `NavExecutor` + BREAK acotado; no mantiene una segunda máquina de estado del episodio. No usar la fila histórica de duplicación parcial como descripción del código actual. Ver [2026-12-03-PROJECT-CONSISTENCY-AUDIT.md](2026-12-03-PROJECT-CONSISTENCY-AUDIT.md).

---

# AUDITORÍA ARQUITECTÓNICA — NAVEGACIÓN Y RECUPERACIÓN COMPARTIDAS

**Fecha:** 03-dic-2026 · **Base:** `5e02cf168340d6a5850552437c7caed2fed99b7a`

## 1. Matriz de implementaciones

| Implementación | Consumidores reales | Responsabilidad | Duplicación | Dependencias | Uso | Pruebas |
|---|---|---|---|---|---|---|
| `NavPlanner` | `NavExecutor` (todas las entidades con ejecutor) | A* local/global, waypoints, presupuesto, deadline | No | `NavGraphSearch`, `NavObstruction`, políticas | Activo | `NavPlannerStateTest`, `NavPlannerMetricsTest`, `NavTerrainMatrixTest` |
| `NavExecutor` | `AggressiveZombieEntity` (mundo y asedio: **misma clase**) | Autoridad única de movimiento, objetivos tácticos, recuperación, backoff, waypoints | No | `NavPlanner`, `NavRecoveryController/Policy`, `ObstructionRecoveryPolicy` | Activo | `NavRecoveryPolicyTest`, `NavRecoveryControllerTest`, `ObstructionRecoveryPolicyTest`, runtime F3 |
| `WaterEscapeController` | `EscapeWaterGoal` (zombi mundo/asedio), `VillagerGuardGoal` | Detección acotada de atasco acuático, selección de orilla, impulso, presupuesto de intentos, pausa/reanudación | **Ninguna entre zombi y guardia**: ambos consumen el controlador | `TacticalEscapeBudget`; callbacks de navegación del propietario | Activo | `WaterEscapeControllerTest` (103 aserciones) |
| `EscapeWaterGoal` | Sólo `AggressiveZombieEntity` (mundo y asedio) | Adaptador de Goal: somete orilla al `NavExecutor`, conserva misión | **Duplicación parcial**: mantiene contadores locales de atasco/dwell/presupuesto/orillas que el controlador también modela | `WaterEscapeController` (orillas, impulso, constantes), `NavExecutor` | Activo | `WaterEscapeControllerTest` vía controlador; runtime agua |
| `GuardWaterEscapePolicy` | `VillagerGuardGoal` | Gate de continuación específico de guardia (guardia, bebé, dormido) | No | — | Activo | `GuardWaterEscapePolicyTest` |
| `NavRecoveryController` | `NavExecutor` | Historial de no-progreso, decisión BACKTRACK | No | — | Activo | `NavRecoveryControllerTest` (10 aserciones) |
| `NavRecoveryPolicy` | `NavExecutor` | Decisión terminal/reintento por fallo, objetivo inválido, presupuesto | No | — | Activo | `NavRecoveryPolicyTest` |
| `ObstructionRecoveryPolicy` | `AggressiveZombieEntity` | Límite de roturas/intentos de brecha | No | — | Activo | `ObstructionRecoveryPolicyTest` |
| `NavStairProgressPolicy` / `NavStepUpRecoveryPolicy` / `NavLocalObjectiveProgressPolicy` | `NavExecutor` | Progreso de escalón/paso/objetivo local | No | — | Activo | `NavPlannerStateTest` y runtime de terreno |
| `NavWaypointCellPolicy` | `PursueTargetGoal.waypointToward` | Celda pisable (soporte, sin colisión/fluido) y búsqueda vertical acotada | No | — | Activo | `NavWaypointCellPolicyTest` (14 aserciones) |
| `TacticalEscapeBudget` | `WaterEscapeController`, `EscapeWaterGoal` | Presupuesto finito de intentos | No | — | Activo | vía controlador |

## 2. Diagrama de componentes

```
PursueTargetGoal (mundo y asedio, misma AggressiveZombieEntity)
        │ objetivo táctico / waypoint
        ▼
NavExecutor ──────────────► NavPlanner (A* acotado, deadline, presupuesto)
        │  movimiento vanilla           │
        │  recuperación                  └─ NavRecoveryPolicy / ObstructionRecoveryPolicy
        ▼
EscapeWaterGoal (adaptador) ──► WaterEscapeController ──► callback NavExecutor (zombi)
VillagerGuardGoal (Brain)   ──► WaterEscapeController ──► callback VillageManager (guardia)
```

Mundo y asedio **no son clases distintas**: comparten `AggressiveZombieEntity` y `NavExecutor`. Las diferencias
(misión, asedio, prioridades) vienen de `enContextoDeAsedio()` y de los parámetros de misión, no de una segunda
implementación.

## 3. Matriz de perfiles y capacidades

| Perfil | WALK | JUMP | WATER_ESCAPE | WATER_TRAVERSAL | BREAK | BUILD | VERTICAL_MOBILITY | Autoridad de movimiento |
|---|---|---|---|---|---|---|---|---|
| Zombi del mundo | sí | sí | sí (`EscapeWaterGoal`→controller) | no (sólo salida) | sí (política de asedio/obstáculo) | sí (escalón) | STEP_UP 1, DROP | `NavExecutor` |
| Zombi de asedio | sí | sí | sí (misma clase/controller) | no | sí (contrato de asedio) | sí | STEP_UP 1, DROP | `NavExecutor` |
| Guardia | sí | sí | sí (`WaterEscapeController` directo) | no | sí (recuperación de terreno) | sí (escalones de guardia) | limitada | Brain/`VillageManager` |
| Lobo | vanilla | vanilla | vanilla | vanilla | no | no | vanilla | vanilla/MeleeAttackGoal |

## 4. Duplicaciones y decisión

- **Única duplicación real:** `EscapeWaterGoal` conserva detección/contadores locales además de usar el
  `WaterEscapeController`. Los guardias usan `controller.tick(...)`; el zombi usa el controlador sólo para
  orillas/impulso y mantiene su episodio local porque debe someter la navegación al `NavExecutor` y conservar la
  misión táctica.
- Migrar el episodio completo de `EscapeWaterGoal` a `controller.tick(...)` exigiría sustituir esos callbacks y
  validar de nuevo agua/asedio; es una refactorización de riesgo medio que **no se ejecuta en esta fase**.
  Se documenta como migración pendiente en lugar de mantener dos sistemas nuevos: no se ha creado ningún sistema
  alternativo.
- `GuardWaterEscapePolicy` no duplica al controlador: es un gate específico de guardia (edad/sueño/rol).
- **Cambio seguro aplicado en esta fase:** la condición de continuación de `EscapeWaterGoal` ahora delega en
  `WaterEscapeController.shouldKeepOwnerActive(...)`, eliminando una condición duplicada y garantizando la misma
  semántica de episodio/fin de presupuesto que el guardia.
- `NavWaypointCellPolicy` centraliza la validación de celda pisable usada por el waypoint; no hay copia local.

## 5. Detección de bloqueos compartida

- Zombi: `NavRecoveryController` (historial de no-progreso) + `NavRecoveryPolicy` (fallos/objetivo
  inválido/presupuesto) + `ObstructionRecoveryPolicy` (roturas) + `WaterEscapeController` (agua).
- Guardia: `WaterEscapeController` + `GuardTerrainRecovery` + contadores de ruta de `VillageManager`.
- No se detecta falta de progreso por tick ni reintentos infinitos: todos los contadores tienen topes
  (`MAX_BUDGET_RETRIES`, `MAX_REMATEOS`, `MAX_ATTEMPTS`, cooldowns de presupuesto).
- No se añade un detector nuevo.

## 6. Pruebas

| Prueba | Resultado |
|---|---|
| `compileJava` + `compileTestJava` | PASS |
| `WATER_ESCAPE_CONTROLLER_TEST` | PASS (103 aserciones) |
| `NAV_RECOVERY_CONTROLLER_TEST` | PASS (10) |
| `NAV_WAYPOINT_CELL_POLICY_TEST` | PASS (14) |
| `GUARD_WATER_ESCAPE_POLICY_TEST` / `OBSTRUCTION_RECOVERY_POLICY_TEST` / `NAV_RECOVERY_POLICY_TEST` | PASS |
| `policyTest` completo | PASS |
| `lint aldea --strict` | PASS |
| `git diff --check` | PASS |

## 7. Pendiente de migración (siguiente fase)

1. Mover el ciclo de episodio de `EscapeWaterGoal` (stuck/dwell/budget/orillas) a `WaterEscapeController.tick(...)`
   con callbacks de `NavExecutor`, conservando la misión táctica.
2. Repetir runtime de agua del zombi (salida y jugador en agua) y de guardia antes/después.
3. Añadir una prueba de integración que verifique que zombi y guardia comparten el mismo gate de continuación y
   presupuesto (ya cubierto por `WaterEscapeControllerTest` en la parte pura).
4. No se requiere un motor nuevo: `NavExecutor` (movimiento) + `WaterEscapeController` (agua) + políticas de
   recuperación ya son la base compartida.

## 8. Actualización 03-dic-2026 — migración completada

`EscapeWaterGoal` dejó de administrar un episodio paralelo. Ahora sólo es adaptador de Goal/NavExecutor:
- El controlador compartido decide entrada, tracking, atasco, dwell, presupuesto, orilla, reselección, impulso,
  fin y agotamiento.
- El Goal aporta callbacks de movimiento (`navegarTacticamente`), capacidad `BREAK` acotada y limpieza del
  objetivo táctico al terminar.
- `WaterEscapeController` admite el rango vertical de orilla por perfil (zombi `-1..0`, guardia `-2..1`) sin
  duplicar la política de selección.
- La duplicación de contadores locales quedó eliminada; informe: [2026-12-03-WATER-ESCAPE-MIGRATION.md](2026-12-03-WATER-ESCAPE-MIGRATION.md).
## 9. Validación runtime final 03-dic-2026

- Zombi normal en agua: **PASS** (fase anterior).
- Sin orilla: **PASS de espera controlada** (intentos acotados, sin movimiento permanente).
- Asedio real: **BLOCKED** por fixture (atacante no añadido/resuelto; la aldea real sí existe).
- Guardia real: **BLOCKED/NOT RUN** (guardia real con Brain/goal válido, sin telemetría de salida).
- Dos episodios: **INVALID FIXTURE** (no se forzó el primer atasco real).
- No se modificó producción porque no se demostró defecto del controlador compartido.
## 10. Cierre runtime 03-dic-2026

- Asedio real, guardia Brain, dos episodios y sin orilla: **PASS**.
- Defecto encontrado: orilla sumergida aceptada como rellano; corregido en el adaptador con la política compartida.
- `NAV_WAYPOINT_CELL_POLICY_TEST`: 15 aserciones; resto de suites PASS.