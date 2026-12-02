# CIERRE — NAV 900 EXPANSIONES + CICLO FIREBALL

**SHA inicial:** `bd84e3765a285bae5087b7706ccfe247e358e7e8`
**Rama:** `feature/autonomous-village`
**Ámbito reducido por instrucción final:** exclusivamente dos pruebas (presupuesto de 900 expansiones / ciclo Fireball). No se ejecutaron campañas A2, soak, raid ni regresiones adicionales.

## 1. NAV PLANNER — agotamiento real de 900 expansiones

**Resultado: PASS (fixture de laboratorio con deadline ampliado; ver limitación de producción).**

- Fixture: mundo plano desechable; serpentina real de corredores de 1 bloque con meta sellada; zombi real; se invoca el **planificador real** `NavPlanner.plan(... maxExpansions=900 ...)`. La búsqueda procesa **exactamente 900 expansiones** (ni 901), devuelve `hitBudget=true`, `hitDeadline=false`, razón "presupuesto local agotado", `route` vacía (no publica ruta incompleta) y `metaEncolada=false`.
- `NavExecutor` real, con el mismo objetivo inalcanzable, clasifica el resultado como agotamiento de expansiones: `presupuesto=true`, `deadline=false`, `budgetRetries==1`, `budgetBackoff==80`, `deadlineRetries==0`, sin eventos `PLAN_DEADLINE_*`.
- Evidencia: `closure-full4.log` (`839BAB54…`), `closure-telemetry.csv` (`4F4DC6B7…`), `closure-metrics.txt` (`835C5ECE…`).
- **Limitación real de producción:** con `MAX_PLAN_MILLIS=30` el deadline de reloj aborta antes de 900 expansiones en todas las geometrías medidas (máximo observado ~150 expansiones antes de 30 ms; `diag4.log` `D840AE6D…`). Para alcanzar el agotamiento real se amplió el deadline **solo en el JVM de laboratorio** con un agente externo (`bigdeadline-agent.jar`, sin tocar el código versionado ni el valor de producción). No se modificaron `MAX_PLAN_MILLIS=30` ni el presupuesto 900.

## 2. FIREBALL — carga, disparo y reinicio

**Resultado: PASS.**

Defecto encontrado y corregido: en 1.21, `Mob.serverAiStep()` sólo tickea cada tick los goals que declaran
`requiresUpdateEveryTick()`. `FireballAttackGoal` no lo declaraba, por lo que su `tick()` se ejecutaba en ticks
alternos: la carga real se duplicaba a ~480 ticks y el disparo se retrasaba. Corregido con el override mínimo.

Evidencia runtime (`closure-full4.log`, telemetría `closure-telemetry.csv`):
- carga inicia en 0 al adquirir el objetivo;
- sin disparo antes de completar 240 ticks;
- disparo real (`ZombieFireball` creado, evento de entidad) al tick de carga 240;
- tras el disparo `chargeTicks` vuelve a 0;
- segundo disparo exige otros 240 ticks;
- carga completa se conserva sin LOS, sin rango o con objetivo perdido y dispara al recuperar condiciones sin recargar;
- distancias 2,9/16,1 no disparan; 3/16 sí; flags del goal vacías (sin MOVE/LOOK); persecución continúa durante la carga; contexto de asedio conserva el contrato.

## 3. Correcciones aplicadas

| Archivo | Cambio |
|---|---|
| `src/main/java/com/chipoodle/devilrpg/entity/AggressiveZombieEntity.java` | `FireballAttackGoal.requiresUpdateEveryTick() → true` (cadencia real de 240 ticks) |
| `src/test/java/com/chipoodle/devilrpg/entity/nav/AdvanceUnderFirePolicyTest.java` | Aserción de regresión de cadencia + contador real de aserciones (42) |
| `docs/autonomous-village/2026-12-02-NAV-900-AND-FIREBALL-CLOSURE.md` | Este informe |
| `docs/autonomous-village/NEXT-SESSION.md` | Cierre de checkpoint y contador de aserciones actualizado |

## 4. Gate estático final

- `compileJava` + `compileTestJava`: PASS (`final-compile.log` `DC908E28…`).
- `policyTest`: PASS, `ADVANCE_UNDER_FIRE_POLICY_TEST: OK (42 assertions)`, `NAV_PLANNER_STATE_TEST: OK` (`final-policy.log` `D4458EA8…`).
- Lint estricto: PASS. `git diff --check`: PASS.

## 5. Estado

Ambas pruebas del ámbito reducido: **PASS**. Limitación documentada: el agotamiento real de 900 expansiones no es alcanzable en producción con el deadline de 30 ms; la semántica `hitBudget`/`hitDeadline` y la clasificación del ejecutor quedan validadas con el fixture instrumentado.
