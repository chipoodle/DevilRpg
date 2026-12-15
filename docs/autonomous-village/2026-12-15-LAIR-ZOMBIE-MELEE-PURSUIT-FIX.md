# Zombis agresivos del mundo — persecución, ascenso, melé y pausa de bola de fuego (15-dic-2026)

**Fecha:** 15-dic-2026 (reporte del jugador: 14-dic 23:59; aclaración del contrato: 15-dic 01:05 America/Mexico_City)
**Ramas / commits:** `feature/autonomous-village` @ `b86fc0c4` (segunda iteración), `06312c2a` (primera iteración), `5807e60b` (tercera iteración, horda junto al borde/agua) y `ceac4daf`/`18aa5d8b`/`57816f0e` (documentación). Ramas temáticas fusionadas por fast-forward. Estado de integración en [`2026-12-15-INTEGRATION-STATUS.md`](2026-12-15-INTEGRATION-STATUS.md).
**Estado:** **PARCIAL — NO 30/30.** En la manada de 31 zombis con objetivo forzado, **25/31 llegaron a melé** en 90 s; de las **6 posiciones de fallo del log**, **5/6** llegaron. En la última partida del jugador (12:27, horda de 26 alrededor de la repisa) la tercera iteración logra que **los 17 zombis cercanos (≤3.0 horizontales/2.5 verticales) entren en melé** sin forzar objetivo; los **9 restantes están lejos (4.7–20 bloques)** y siguen en `PLANNING`/`IDLE`. **No se declara PASS total.** La pausa de la bola de fuego (parar, lanzar, reanudar) está implementada y verificada (`48` inicios, `38` disparos, `10` cancelaciones en la corrida de 31).

## 1. Contrato indicado por el usuario

- En cuanto detectan al jugador, **todos** intentan llegar por cualquier medio.
- Si son varios, se coordinan para **rodearlo, pero en melé**.
- Si en el trayecto se llena la carga de la bola de fuego: **paran, la lanzan y reanudan** el camino hacia melé.
- Continúan hasta golpearlo; si la bola vuelve a cargarse, la usan y reanudan.

## 2. Reproducción

Copia desechable de `run/saves/New World (1)` (el original no se tocó): objetivo en la posición guardada del jugador `490.6947635337212, 64.0, 918.683455407292`; 6 zombis sembrados en las posiciones de los `NAVEGACION FAILED` del log (`490,63,928`, `497,62,933`, `488,63,926`, `490,64,932`, `485,62,924`, `484,59,934`) más los zombis preexistentes de la guarida; `NavTrace` activo. El perfil de terreno muestra la posición del jugador en una **repisa de 3 bloques** (superficie y=63) sobre el terreno de la guarida (y=60–62), con ladera oeste en y=73–80.

**Línea base:** `0/30` en melé y objetivo sin daño. La traza `baseline-trace.txt` capturó el fallo: el refresco táctico detenía el movimiento y dejaba pendiente el snap de fuente DROP; a los 80 ticks se emitía `NAV_FAIL` y, como los zombis del mundo no tienen `misionFinal`, no podían rearmarse.

## 3. Causas raíz corregidas

### Primera iteración (`06312c2a`)

1. **Snap DROP huérfano:** el refresco táctico dejaba `fuenteDropPendiente`/`inicioSnapFuenteDrop`; el plazo vencía y fallaba en terminal. Se preservan las transiciones DROP en curso, se limpia el snap en resets reales y se acepta una celda candidata válida y apoyada al vencer el plazo.
2. **Rearme imposible sin misión:** `intentarRearmeTerminal` exigía `misionFinal != null`. Se permite rearme acotado del objetivo táctico; el tope de mundo se amplió después a **64** intentos.
3. **Churn de waypoint:** `PursueTargetGoal` recalculaba el destino cada 20 ticks y `setTacticalObjective` reiniciaba ruta/planificación. El destino se mantiene hasta alcanzarlo o que el objetivo se mueva >2 bloques.
4. **Anillo de flanqueo fuera de melé:** radio `3.5` → `1.2`, con validación de celdas pisables; después se reparte entre `1.2` y `1.7` según el slot de la manada para repartir el rodeo.
5. **Repisa sin ascenso táctico:** se habilitó `CLIMB_STEP` y salto de emergencia para objetivos tácticos elevados; centrado de ascenso 0.20 → 0.10 para no invadir la celda del escalón.

### Segunda iteración (`b86fc0c4`), tras la aclaración del usuario

6. **Bola de fuego sin pausa:** antes disparaba caminando. Ahora, al estar cargada y en rango/LOS, el zombi **para 10 ticks, lanza y reanuda**; si pierde rango/LOS durante el casteo, cancela y conserva la carga. Trazas: `FIREBALL_CAST_START/FIRE/CANCEL`.
7. **Memoria de persecución demasiado corta:** 120 ticks hacían que zombis que trepaban perdieran al objetivo a los 6 s. Se subió a **3600 ticks (180 s)** en el mundo; se siembra memoria desde el objetivo ya adquirido; `RememberingPlayerTargetGoal` y `PursueTargetGoal` usan el nuevo plazo. El contrato anterior de 120 ticks queda sustituido para persecución del mundo.
8. **Retirada por fuego amigo:** al bajar del 85% de salud por bolas de fuego entre zombis, `AttackerRetreatPolicy` los hacía retirarse/suprimir ataque y quedaban `IDLE`. La retirada táctica queda **desactivada en persecución del mundo** (`worldSiegeIndex < 0` con hogar o sin aldea); el asedio con misión conserva su comportamiento. En la corrida final no hubo `RETREAT_STARTED`.
9. **Alcance melé de 2.0:** había zombis a `2.1–2.47` bloques que rodeaban sin atacar. `NavCombatIntentPolicy.MELEE_RANGE_SQR` pasó de `4.0` a **`6.25` (2.5 bloques)**; la bola de fuego mantiene su mínimo de 3.0.
10. **Waypoint intermedio obsoleto:** si el zombi era empujado/desplazado, el waypoint de 12 bloques podía quedar a >14 bloques; se añadió refresco por `worldDestinationTooFar` (196.0 sq) con prueba pura.
11. **Target tipo jugador:** la memoria de jugador (`RememberingPlayerTargetGoal`) es la que conserva el objetivo; la sonda final usa un **FakePlayer** como objetivo para reproducir “todos me ven”.

## 4. Evidencia runtime (estado final `b86fc0c4`)

### 4.1 Manada completa con todos detectados — 90 s

Sonda `build/lair-repro-lab-20261214`, objetivo FakePlayer (tipo jugador) en `490,64,918`, 1024 de salud, sin invulnerabilidad; 30 zombis con objetivo forzado + 1 preexistente cargado al inicio = **31**. Resultado `contract-25of31-probe-result.txt`:

- **`reachedMelee=25/31`** (melé contado a ≤2.5 bloques).
- `totalMeleeTicks=30304`; `totalNavFails=3` (rearmados); `targetHealth=1024.00`.
- **`accumulatedDamage=0.00`** en esta corrida: el FakePlayer no recibe `hurt` en la sonda, por lo que el daño se midió en la corrida con objetivo tipo `Villager` curado (abajo).
- De las 6 posiciones del log: **#0–#4 llegan (`reached=true`), #5 (`484,59,934`) no**.
- `FIREBALL_CAST_START=48`, `FIREBALL_CAST_FIRE=38`, `FIREBALL_CAST_CANCEL=10`.
- 6 zombis no llegaron: `#5` (484,59,934), `#12` (484,59,934), `#13` (481,59,931), `#18` (495,62,937), `#29` (504,64,932), `#30` (504,64,932); todos **lejanos (16–20 bloques)** y en `PLANNING` (varios con `ruta=-`, `plans=0`), sin `NAV_FAIL`. No son un fallo de rearme: su waypoint táctico queda en una celda/objetivo que el ejecutor no puede planificar y el destino estable no se refresca.

### 4.2 Daño al objetivo — 90 s, objetivo Villager curado

Corrida `memory1200-90s` (misma lógica de melé/retirada/anillo, antes de subir la memoria a 3600 y del refresco de waypoint): objetivo `Villager` con 1024 de salud curado cada tick; 30 zombis con objetivo forzado. Resultado `damage-24of30-villager-probe-result.txt`:

- **`reachedMelee=24/30`**, **`accumulatedDamage=1538.97`**, `targetHealth=1024.00` (curado), `targetDamaged=true`, `totalNavFails=1` (rearmado).
- El daño acumulado confirma que los zombis que entran en melé **golpean de verdad**; el objetivo se mantiene vivo para medir. Con la salud normal de jugador (20) ese daño sería letal.

### 4.3 Bola de fuego: parar, lanzar, reanudar

En la corrida final: 48 inicios de casteo, 38 disparos, 10 cancelaciones por perder rango/LOS durante el casteo. En `memory600-90s` se observaron 49/43/6. La carga se conserva en las cancelaciones y el zombi reanuda la persecución; el fuego no sustituye el avance.

### 4.4 Pruebas y compilación

- `gradlew -Pa2nDiagnostics=true policyTest`: **BUILD SUCCESSFUL in 1m40s**; `ADVANCE_UNDER_FIRE_POLICY_TEST OK (43 assertions)`, `NAV_COMBAT_INTENT_POLICY_TEST OK (12 assertions)`, `NAV_POLICY_TEST OK`.
- `gradlew compileJava`: PASS en la primera iteración; `policyTest` compiló el código final. `git diff --check` limpio.
- Nota: `policyTest` normal (sin `-Pa2nDiagnostics=true`) falla en `compileTestJava` por la exclusión preexistente de `debug/**`; no es un fallo de este cambio.

## 5. Pendientes priorizados y límites

### Pendientes priorizados (verificación documental 15-dic 11:50)

1. **P1 — bloqueante para “TODOS”:** desatascar a los **6 zombis lejanos** (16–20 bloques) que quedan en `PLANNING` con waypoint no planificable (`ruta=-`, `plans=0`), sin `NAV_FAIL`. Incluye **#5 (`484,59,934`)**, una de las 6 posiciones del log. Evidencia: `contract-25of31-probe-result.txt`; siguiente acción: corregir selección/refresco de waypoint o el planificador y repetir la manada forzada hasta 30/30 (o documentar el límite físico si aparece).
2. **P2 — no reintroducir el fallback directo sin corregirlo:** forzar la celda objetivo a los 40 ticks de `PLANNING` sin ruta bajó el resultado a **13/30** y se revirtió; no está en `b86fc0c4`.
3. **P3 — validar las 6 posiciones del log:** actualmente **5/6** (`#0–#4` llegan; `#5` no). Repetir con `-PlairOnlySix=true` y luego con los 31 detectados, y confirmar en una sesión real con cliente.
4. **P4 — re-medir daño con el código final:** la corrida final con FakePlayer no contabiliza `hurt` (`accumulatedDamage=0`); el daño **1538.97** se midió con un `Villager` curado en la corrida de memoria 1200. Repetir con el código `b86fc0c4` (memoria 3600 + waypoint) o con jugador real.
5. **P5 — regresión de asedio:** `policyTest` PASS (`ADVANCE_UNDER_FIRE_POLICY_TEST 43`, `NAV_COMBAT_INTENT_POLICY_TEST 12`) y la retirada de asedio no se tocó; no se re-ejecutó la campaña A2/C4 (Phase55 sigue cerrada). Validar si se cambia de nuevo la memoria de 3600 o el alcance de 2.5.
6. **P6 — Qwen:** sin endpoint en esta sesión; no hay handoff ni atribución nueva.

### Límites de la evidencia

- **No se demostró 30/30**: la manada forzada dio 25/31 y las 6 posiciones del log dieron 5/6. El sexto (`484,59,934`) y otros 5 zombis preexistentes lejanos quedan en `PLANNING`; el objetivo táctico/waypoint no es planificable y hay que corregir la selección/refresco del waypoint o el planificador para esos casos.
- Un fallback que forzaba la celda objetivo a los 40 ticks de `PLANNING` sin ruta se probó y **se revirtió** (bajó a 13/30): no está en `b86fc0c4`.
- El objetivo final de la sonda es FakePlayer (tipo jugador, 1024 salud, sin `hurt` en la sonda); el daño se midió con Villager curado en una corrida con memoria 1200. No se reprodujo con cliente visual ni con el jugador real.
- La repisa de 3 bloques es real; el ascenso/salto táctico se observó (32 `CLIMB_STEP_DONE` y 39 `EMERGENCY_LEAP_START` en la corrida de 30 de la primera iteración).
- El original `run/saves/New World (1)` sigue intacto (`level.dat` 23:57:56). A2/C4 cerrados, no se reabren. Qwen sin endpoint; sin atribución.

## 6. Conclusión

El síntoma principal —“me ven, caminan y solo lanzan bola de fuego”— mejoró de forma sustancial: de **0/30** en melé se pasó a **25/31** en la manada forzada y **5/6** de las posiciones de fallo del log, con **1538.97 de daño** medido en la corrida de objetivo curado y la pausa/lanzamiento/reanudación de la bola de fuego verificada. **No está completo**: faltan 6 zombis lejanos (uno de ellos, el #5 de los seis del log) atascados en `PLANNING`; no se declara PASS ni “todos llegan” hasta corregir ese último caso.

## 7. Tercera iteración (15-dic 12:xx) — horda junto al borde/agua, ataque sin LOS

### 7.1 Reporte y datos de la última partida

La captura del jugador (15-dic 12:26–12:27, mundo `New World (1)`) muestra a la horda agresiva rodeando al jugador sobre la repisa/poza, sin golpearlo. Datos del guardado:

- Jugador: `Pos = (491.4331, 63.5358, 918.9001)`, `OnGround=0`, `Motion.y=-0.447`, `Health=24` (con health boost/regeneración), `Invulnerable=0`, `Air=300`, `GameMode=0` (supervivencia).
- Superficie en `(491,918)`: y=62 → el jugador estaba **a mitad de salto/caída**; el aterrizaje real es pies **y=63.0**.
- **26 zombis agresivos** alrededor de la repisa; `water0=false` en todos (no están dentro de agua; el agua está en la poza inferior).
- El guardado no persiste `target`; al cargar, la horda que está **por debajo del borde** no pasa el rayo de visión al jugador y el selector no los adquiere. En la sesión de 1.5 min eso deja a la horda rodeando sin atacar.

### 7.2 Causas corregidas en `5807e60b`

1. **Sin adquisición de objetivo:** el jugador cerca del borde no era detectado por LOS. Se añade adquisición por proximidad para zombis del mundo: jugador vivo, supervivencia, a **≤8 bloques**, aunque el borde bloquee la visión (`adquirirJugadorCercanoSinLos`).
2. **Melé exigía LOS:** el hold melé del mundo requería `visible`; el asedio ya atacaba sin LOS. Ahora el mundo ataca sin LOS cuando el objetivo está dentro del alcance (el asedio conserva su regla).
3. **Melé 3D ≤2.5:** la horda junto al borde quedaba a 2.5–3.0 horizontales y 1–2 verticales, fuera del 3D. Se usa **horizontal ≤3.0 y vertical ≤2.5** (`NavCombatIntentPolicy.holdInMeleeReach`, `MELEE_RANGE_SQR=9.0`, `MELEE_VERTICAL_RANGE=2.5`).
4. **Agua/orilla:** `dryApproach` manda a tierra seca y `EscapeWaterGoal` (prioridad 1, MOVE) saca del agua; para objetivos en agua/fluido el combate del mundo toma MOVE y se aproxima directo (`MoveControl`), y `EscapeWaterGoal` cede cuando el objetivo está en agua o dentro del alcance melé. (En el guardado actual la horda no estaba en agua, pero el caso de la captura anterior con objetivo en agua se cubre.)
5. **Medición de la sonda:** se corrigió `inMelee` para usar horizontal ≤3.0 / vertical ≤2.5; antes subcontaba ataques reales.

### 7.3 Evidencia de la tercera iteración

- Guardado real copiado, **sin forzar objetivo**, objetivo FakePlayer en supervivencia en el aterrizaje `y=63.0`, 60 s, 26 zombis: **`reachedMelee=17/26`**, `totalMeleeTicks=7986`, `targetHealth=1024.00`, `accumulatedDamage=0.00` (el FakePlayer no aplica `hurt` en la sonda), `totalNavFails=17` (rearmados).
- Los **9 zombis que no llegaron** estaban todos **lejos**: horizontales finales 4.69–20.27 bloques; estados `PLANNING`/`IDLE`/`TRAVERSING`; **ninguno dentro de 3.0 horizontales/2.5 verticales**. Todos los zombis dentro de ese alcance atacaron.
- Corrida con objetivo Villager forzado (superficie, 3.0/2.5, 60 s): **12/26 en melé**, **`accumulatedDamage=663.77`** (`melee3-12of26-probe-result.txt`). El daño acumulado confirma golpes reales.
- `policyTest -Pa2nDiagnostics=true`: **PASS** (1m43s); `ADVANCE_UNDER_FIRE_POLICY_TEST OK (43)`, `NAV_COMBAT_INTENT_POLICY_TEST OK (14)`, `NAV_POLICY_TEST OK`.

### 7.4 Límites y pendiente de esta iteración

- Sigue **sin demostrarse 30/30**: 9 zombis lejanos (4.7–20 bloques) no llegan; 17 `NAV_FAIL` rearmados en la corrida natural. La horda **cercana** ya ataca; los lejanos siguen atascados en `PLANNING`/`IDLE`.
- El objetivo FakePlayer no contabiliza daño en la sonda (`accumulatedDamage=0`); el daño 663.77 se midió con Villager forzado. Falta reproducir con jugador real/cliente.
- La adquisición por proximidad (≤8 bloques) y el ataque sin LOS hasta 3.0/2.5 son deliberados para el caso del borde; validar que no se ataque a través de muros gruesos en otras situaciones.
- No se re-ejecutó A2/C4 (Phase55 cerrada); la retirada de asedio y la regla de LOS de asedio se conservan. Qwen sin endpoint.

## 8. Integración a la rama principal (15-dic 14:40)

- La rama principal del repositorio es **`feature/autonomous-village`** según `origin/HEAD` y `git remote show origin`; **no existen `main` ni `master`** (locales ni remotas). No se creó una `main` ficticia.
- Los commits de código `06312c2a`, `b86fc0c4` y `5807e60b` y la documentación `cfc70ed5`, `ceac4daf`, `18aa5d8b`, `57816f0e` ya están en la rama principal y en `origin/feature/autonomous-village` (0/0).
- Esta actualización documental se desarrolló en `docs/2026-12-15-integration-status` y se integró por fast-forward en `feature/autonomous-village`; no incluye cambios de código.
- Estado funcional y pendientes P1–P6: [`2026-12-15-INTEGRATION-STATUS.md`](2026-12-15-INTEGRATION-STATUS.md). Sigue **sin demostrarse 30/30**: la horda cercana (≤3.0 horizontales/2.5 verticales) ataca; 9 zombis lejanos (4.7–20 bloques) permanecen en `PLANNING`/`IDLE`.

## 9. Confirmación en partida real (15-dic 14:35–14:37)

- `run/logs/latest.log` (sesión de cliente 14:35:14–14:37:43) registra **`Dev was slain by Aggressive Zombie`** a las **14:37:29**, `[XP] Muerte: nivel 36 CONSERVADO, barra 58% -> 55% y 0 de 7 puntos perdidos (2033 XP total)` a las 14:37:35 y `Dev left the game` a las 14:37:42.
- `playerdata` tras la sesión: `Pos=(-83.11, 65.0, 251.56)`, `Health=20.0`, `OnGround=1` (reaparición); `level.dat` 14:37:43.
- **Confirmación:** en cliente real los zombis agresivos ya causaron daño cuerpo a cuerpo y mataron al jugador. Esto cierra el síntoma reportado (“me ven, caminan y solo lanzan bola de fuego”): la horda cercana ataca y es letal.
- El pendiente de 30/30 y los 9 zombis lejanos corresponde a la manada de la repisa de 12:27 medida en sonda; esta sesión de cliente no re-mide el 30/30. El sistema conservó el nivel 36 y no perdió puntos de XP (0 de 7).
