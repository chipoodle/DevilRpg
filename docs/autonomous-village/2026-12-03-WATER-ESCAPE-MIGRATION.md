# MIGRACIÓN COMPLETA — WATER ESCAPE CONTROLLER (03-dic-2026)

**Base:** `f20e674b0f8cc3bf9fcc07a28612ebb932277c8d`

## 1. Antes

`EscapeWaterGoal` era un Goal con episodio propio: contadores `stuckTicks`, `idleStuckTicks`, `waterDwellTicks`,
`escapeTicks`, `orillasIntentadas`, `escapeBudget`, `escapeAgotado`, `bestMissionDistance`, `jumpCooldown`, además
de selección de orilla e impulso. `WaterEscapeController` ya existía y era usado por los guardias
(`VillagerGuardGoal`), pero el zombi sólo lo usaba para seleccionar orilla/impulso: **dos máquinas de estado para el
mismo episodio**.

## 2. Después

### Autoridad única
- `WaterEscapeController` posee: entrada al agua, tracking, dwell, detección de atasco, presupuesto, orillas,
  reselección, impulso, pausa/reanudación, fin de episodio y estado agotado.
- `EscapeWaterGoal` es sólo **adaptador de Goal/NavExecutor**: declara `MOVE`, somete la orilla a
  `navegarTacticamente`, aporta la capacidad `BREAK` acotada a 3 bloques y libera el objetivo táctico al
  terminar/interrumpirse.
- `PursueTargetGoal` y el objetivo original no se tocan: el zombi conserva target durante el episodio.

### Contrato del controlador
`WaterEscapeController.tick(level, entity, strategicTarget, minGroundDy, maxGroundDy, validLanding, requestNavigation)`
- `minGroundDy/maxGroundDy`: rango de orilla por perfil (zombi `-1..0`; guardia `-2..1`, conservado por sobrecarga).
- `requestNavigation`: callback del consumidor; en zombi llama a `NavExecutor.navegarTacticamente` sólo cuando la
  orilla cambia.
- `validLanding`: capacidad de aterrizaje del consumidor (zombi: cualquier celda válida).
- `applyImpulse`: interno al controlador; el consumidor no lo duplica.

### Transiciones
`NORMAL → RECOVERY_TRACKED → RECOVERY_ACTIVE → (RECOVERY_COMPLETED | RECOVERY_EXHAUSTED) → RESUME_MISSION`
- Agua fuera / interrupción: `pause()` conserva presupuesto y orillas; `stop()` devuelve el control al Goal
  inferior y limpia el objetivo táctico.
- Agotado: `isExhausted()`; el Goal deja de retener MOVE y la persecución retoma el objetivo.
- Sin agua: el controlador resetea el episodio (`tracking=false`, `active=false`, contadores a cero).

### Capacidades por perfil
| Perfil | WALK | JUMP | WATER_ESCAPE | BREAK durante escape | VERTICAL | Autoridad |
|---|---|---|---|---|---|---|
| Zombi mundo | sí | sí | sí (controller) | sí, ≤3 | STEP_UP 1/DROP | NavExecutor |
| Zombi asedio | sí | sí | sí (mismo controller) | sí, ≤3 | STEP_UP 1/DROP | NavExecutor |
| Guardia | sí | sí | sí (mismo controller) | recuperación de terreno propia | limitada | Brain/VillageManager |

## 3. Pruebas
- `WATER_ESCAPE_CONTROLLER_TEST`: 103 aserciones (selección de orilla, episodio, pausa/reanudación, presupuesto,
  agotamiento, reanudación).
- `NAV_RECOVERY_CONTROLLER_TEST`: 10.
- `NAV_WAYPOINT_CELL_POLICY_TEST`: 14.
- `policyTest`, `compileJava`, `compileTestJava`, `lint aldea --strict`, `git diff --check`: PASS.

## 4. Runtime
| Escenario | Resultado |
|---|---|
| Zombi normal en agua → tierra | **PASS**: sale (`inWater=false`), dist 7,01, persecución reanudada |
| Jugador en agua, zombi en tierra | **PASS/PARCIAL**: avanza a orilla seca, `TRAVERSING` |
| Rendimiento water-only | MSPT medio 4,17 ms, máximo 5 ms, 0 >50 ms |
| Zombi de asedio en agua | **INVALID FIXTURE**: se asignó `worldSiegeIndex=0` sin asedio real; no se reprodujo un contexto de asedio; no se declara PASS |
| Guardia en agua | **NOT RUN** (requiere fixture de guardia/Brain; no se ejecutó) |
| Dos episodios consecutivos | **NOT RUN** |
| Recuperación fallida (sin orilla) | **NOT RUN** |

## 5. Limitaciones
- La validación de asedio y guardia queda pendiente de fixtures válidos.
- La repetición de episodios y la geometría sin orilla no se ejecutaron en runtime; el presupuesto finito y el
  reseteo están cubiertos por pruebas puras del controlador.
- No se modificaron cadencia, combate, cooldown, lobo, minions, guardias, aldeas, asedio ni balance.
