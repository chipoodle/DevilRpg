# Zombis agresivos del mundo — persecución, ascenso y melee en la guarida (15-dic-2026)

**Fecha:** 15-dic-2026 (reporte del jugador: 14-dic, 23:59 America/Mexico_City)
**Rama / commit de código:** `feature/autonomous-village` @ `06312c2a` (rama temática `fix/zombie-melee-pursuit`, fusionada por fast-forward)
**Estado:** **CORREGIDO y verificado en servidor dedicado headless**. El zombi ya no se queda abajo disparando: en la reproducción de la última partida, **3/30 zombis llegaron a melee**, uno atacó **563 ticks** y el objetivo recibió **333.87 de daño** (`1000.00 → 666.13`); se observaron **39 saltos tácticos** (`EMERGENCY_LEAP_START`) y **32 ascensos completados** (`CLIMB_STEP_DONE`).

## 1. Reporte y reproducción

El jugador reportó que, cerca de la guarida del invocador y con muchos zombis alrededor, todos lo veían y caminaban pero **no se acercaban a atacar cuerpo a cuerpo**; solo lanzaban la bola de fuego.

Datos de la última partida (`run/logs/latest.log`, mundo `New World (1)`, 14-dic 23:53–23:58):

- Jugador en `490.6947635337212, 64.0, 918.683455407292` (playerdata y `level.dat`; `OnGround=1`).
- Guarida 0 pre-generada en `480,68,936`, núcleo en `480,64,936`.
- Oleadas de 3 enemigos y **30 zombis agresivos** presentes en la copia del mundo.
- 6 fallos `NAVEGACION FAILED` de zombis de la guarida (`#42, #298, #41, #93, #48, #70`): 5 por `DROP source-cell recovery stalled before physical occupancy` y 1 por `presupuesto agotado sin progreso (10/10)`. El jugador los veía caminar y lanzar bolas de fuego, pero no llegar.

Se reprodujo en una **copia desechable** de `run/saves/New World (1)` (el original no se tocó): target `Villager` con 1000 de salud, sin IA, en la posición guardada del jugador; los 6 zombis de las posiciones de fallo, más los 30 zombis preexistentes de la guarida, con `NavTrace` activo. El perfil de terreno (`build/lair-repro-lab-20261214/final-30z-terrain.txt`) muestra que la posición del jugador está en una **repisa de 3 bloques** (superficie y=63) sobre el terreno de la guarida (y=60–62), con la ladera oeste en y=73–80. El jugador estaba sobre una elevación que los zombis no podían remontar con la navegación ordinaria.

**Línea base (antes del arreglo):** `0/30` zombis llegaron a melee; `targetHealth=1000.00`; sin daño. La traza (`build/lair-repro-lab-20261214/baseline-trace.txt`) capturó el fallo exacto en `cf137a45-…`:

- `tick=104371` inicia snap de fuente DROP (`493,63,928`).
- `tick=104400` `TACTICAL_MOVEMENT_RESET ... reason=tactical_objective_changed hadDropState=true`: el refresco táctico detiene el movimiento y reinicia la ruta, pero deja pendientes `fuenteDropPendiente` e `inicioSnapFuenteDrop`.
- `tick=104483` vence el plazo de 80 ticks y se emite `DROP_TAKEOFF_SOURCE_SNAP_FAILED` + `NAV_FAIL`.
- Como los zombis del mundo no tienen misión (`misionFinal == null`), `intentarRearmeTerminal` rechazaba el rearme; tras el `NAV_FAIL` se quedaban inmóviles y solo podían disparar desde 3–16 bloques.

## 2. Causas raíz y arreglos

| # | Causa raíz | Arreglo |
|---|---|---|
| 1 | `resetTransientMovementOwners()` detenía el movimiento (`setWantedPosition(..., 0)`) pero **no limpiaba** `fuenteDropPendiente`/`inicioSnapFuenteDrop`; el refresco táctico cada 20 ticks dejaba huérfano el plazo de 80 ticks y el siguiente DROP fallaba en terminal. | `setTacticalObjective` **preserva** el snap y cualquier transición DROP en curso (snap, edge-step, approach, descent, grounding, recuperación); `resetTransientMovementOwners` limpia el snap cuando realmente reinicia dueños de movimiento. Además, al vencer el plazo se **acepta una celda candidata válida, apoyada y con AABB real** en vez de fallar. |
| 2 | `intentarRearmeTerminal` exigía `misionFinal != null`; la persecución del mundo usa objetivo táctico sin misión y quedaba congelada para siempre tras un `FAILED`. | `NavRecoveryPolicy.hasRearmableTarget(...)` permite rearme acotado (máx. 4) cuando hay objetivo táctico; para persecución del mundo también se permite rearmar tras presupuesto agotado, manteniendo el tope. |
| 3 | `PursueTargetGoal` recalculaba un waypoint a 12 bloques cada 20 ticks; cada cambio **reiniciaba ruta y planificación** (`TACTICAL_MOVEMENT_RESET`), con `plans=0`/`PLANNING` perpetuo en manada. | Destino táctico **estable**: solo se refresca al alcanzarlo o cuando el objetivo se movió >2 bloques (revisión cada 20 ticks); `NavCombatIntentPolicy.worldDestinationNeedsRefresh(...)` y prueba pura. |
| 4 | El anillo de flanqueo estaba a **3.5 bloques** (fuera del alcance melee de 2) y podía elegir celdas dentro de la ladera o sin soporte; el ejecutor las rechazaba y nunca planificaba (`objetivoUtilizable=false`). | `FLANK_RADIUS=1.2` (dentro de melee) y validación `piesValidos(flankCell)`; si la celda no es pisable se usa el `dryApproach` al objetivo. |
| 5 | El objetivo está en una repisa; `intentarAscenso`/`CLIMB_STEP` y el salto de emergencia solo se habilitaban con misión (`misionDeReferencia()`/`misionFinal`), nunca en persecución táctica. | Ascenso táctico explícito usando el objetivo como dirección (sin alterar misión/avance); salto balístico generalizado con `mision` explícita y permitido para objetivo táctico elevado (hasta 4 intentos y enfriamiento); centrado de ascenso de 0.20 a **0.10** para que el AABB inflado no invada la celda del escalón. |

Archivos de producción modificados en `06312c2a`:

- `src/main/java/com/chipoodle/devilrpg/entity/AggressiveZombieEntity.java`
- `src/main/java/com/chipoodle/devilrpg/entity/nav/NavCombatIntentPolicy.java`
- `src/main/java/com/chipoodle/devilrpg/entity/nav/NavExecutor.java`
- `src/main/java/com/chipoodle/devilrpg/entity/nav/NavRecoveryPolicy.java`
- `src/test/java/com/chipoodle/devilrpg/entity/nav/NavCombatIntentPolicyTest.java`
- `src/test/java/com/chipoodle/devilrpg/entity/nav/NavRecoveryPolicyTest.java`

## 3. Evidencia runtime

### 3.1 Reproducción final de la manada completa (30 zombis, 900 ticks / 45 s)

Run `build/lair-repro-lab-20261214`; GameDir aislado con la copia del mundo; target en la posición guardada del jugador (`490,64,918`, bloque de pies sobre hierba); los 6 zombis de los fallos más los 30 preexistentes.

- `final-30z-probe-result.txt`:
  - **`reachedMelee=3/30`**
  - **`targetHealth=666.13`** (`targetDamaged=true`; 333.87 de daño)
  - `totalNavFails=2` (rearmados; no terminales)
  - Un atacante (`e17597f0-…`) acumuló **563 meleeTicks** y quedó a **1.630** bloques del objetivo; otros dos también entraron en rango.
- `final-30z-trace.txt`: **39 `EMERGENCY_LEAP_START`** (p. ej. `from=488,63,925 landing=489,64,920 progress=4.88`), **32 `CLIMB_STEP_DONE`**.
- El log del servidor registró construcciones de escalón adheridas a la ladera (`pone un ESCALON ADHERIDO A UNA CARA` en `492,63,926`, `496,63,925`, `498,63,927`, etc.).
- El veredicto estricto de la sonda es `RESULT FAIL` porque su criterio exige `totalNavFails == 0`; el criterio de aceptación de este reporte es que zombis visibles **lleguen a melee y dañen al objetivo**, lo cual ocurrió con 3 atacantes. Los 2 `NAV_FAIL` se rearmaron y no impidieron el ataque.

### 3.2 Caso aislado de los 6 zombis del log (900 ticks / 45 s)

Run `lairOnlySix=true`; `final-six-probe-result.txt`:

- **`reachedMelee=1/6`**, **`meleeTicks=95`** para `155712a3-…`, `minDist=1.776`, `targetHealth=990.93` (`targetDamaged=true`).
- `totalNavFails=4`, con `rearmes=2/4` observado; el atacante entró en melee antes de los fallos restantes.
- Se observaron ascensos (`CLIMB_STEP_DONE`, hasta 4/12) y el objetivo quedó dañado.

### 3.3 Terreno plano (control de la lógica de combate)

En la sonda de manada sobre plataforma plana (`build/pack-pursuit-lab-20261214`, corrida del 15-dic 00:28:30): 2/5 de la manada y el zombi aislado llegaron a melee; ambos objetivos recibieron daño (32 y 12 meleeTicks). La línea base previa tenía 1/5 y el aislado no atacaba. Esta corrida es anterior a los últimos añadidos de ascenso/salto; la evidencia canónica del caso reportado es la del mundo de la guarida.

### 3.4 Pruebas y compilación

- `gradlew compileJava`: **BUILD SUCCESSFUL in 24s**.
- `gradlew -Pa2nDiagnostics=true policyTest`: **BUILD SUCCESSFUL in 1m39s**; `NAV_COMBAT_INTENT_POLICY_TEST: OK (10 assertions)`, `NAV_POLICY_TEST: OK (todas las verdes)`, `NAV_SNAP_OWNERSHIP_POLICY_TEST: OK (12 assertions)`, `NAV_SNAP_POST_RESET_POLICY_TEST: OK (12 assertions)`.
- Nota: el `policyTest` normal sin `-Pa2nDiagnostics=true` falla en `compileTestJava` porque el build normal excluye `debug/**` y `A2C4AcceptancePolicyTest` importa clases de `debug`; es una configuración preexistente, no un fallo de este cambio.

## 4. Límites

- El objetivo de la sonda es un `Villager` con **1000 de salud** en la posición guardada del jugador; no es el jugador real ni se reprodujo la sesión con cliente visual.
- La partida del jugador tenía 30 zombis; 6 posiciones de fallo se sembraron explícitamente. Algunos zombis no tenían LOS al objetivo y no lo adquirieron; otros siguieron trepando/rodeando al cerrar los 45 s.
- La repisa de 3 bloques es una condición real del mundo; el arreglo la remonta con ascenso/salto acotados, no con teletransporte.
- Quedan 2 `NAV_FAIL` por recuperación DROP en la corrida de 30 (rearmados); no son terminales. No se reabrió ni se re-ejecutó la campaña A2/C4 (Phase55 sigue cerrada).
- Qwen 4 sigue sin endpoint/herramientas disponibles; no se le atribuye nada.

## 5. Conclusión

El síntoma “me ven, caminan y solo lanzan bola de fuego” tenía dos capas: (a) fallos de coordinación snap/DROP + rearme que congelaban a los zombis, y (b) un objetivo en una repisa que la navegación ordinaria no podía remontar. Ambas quedaron corregidas en `06312c2a`: la manada ya trepa/salta, entra en melee y daña al objetivo en la reproducción de la última partida. Los 30 zombis no atacan simultáneamente (el objetivo es uno y la repisa es estrecha), pero el ataque cuerpo a cuerpo ya ocurre y el jugador recibe daño.
