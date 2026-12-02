# ZOMBI DEL MUNDO — DETECCIÓN Y PERSECUCIÓN A 30 BLOQUES (01-dic-2026)

**Rama:** `feature/autonomous-village` · **HEAD de partida:** `df85400b3943e6b2f0ee429becbb0fa89e10e916`.
Cambio de comportamiento solicitado: un agresivo **del mundo** (sin raid) que ve al jugador debe perseguirlo
inmediatamente hasta **30 bloques**; en asedio se conserva la autoridad de la misión.

## 1. Causa raíz confirmada (dos piezas)

1. **Alcance de persecución corto.** `AdvanceUnderFirePolicy.WORLD_PURSUIT_LEASH_SQR` era 576 (24 bloques). El
   `PursueTargetGoal` (único goal que reclama MOVE y entrega destino al `NavExecutor`) dejaba de mover al zombi más
   allá de 24. Ahora es **30 bloques** (`WORLD_PURSUIT_LEASH = 30`, `…_SQR = 900`).
2. **La detección no la decidía nuestro goal.** El agresivo heredaba de `Zombie` un
   `NearestAttackableTargetGoal<Player>` con el **FOLLOW_RANGE del mob (40)**: el jugador era detectado a 35–40
   bloques, pero el zombi no podía perseguir más allá del leash → **se quedaba mirándolo inmóvil**. Además, el
   primer intento (subclase que sobrescribía `getFollowDistance()`) no servía: el `targetConditions` del goal se fija
   en su constructor, que corre dentro de `registerGoals()` **antes** de que existan los campos de la subclase (el
   `worldSiegeIndex` aún vale 0 ⇒ se tomaba el camino de asedio y el alcance quedaba en 16).

## 2. Solución

- `AdvanceUnderFirePolicy`: `WORLD_PURSUIT_LEASH = 30.0`, `WORLD_PURSUIT_LEASH_SQR = 900.0`;
  `shouldPursue(siegeContext, d²)`: asedio conserva `COMBAT_LEASH_SQR = 4.0` (la misión manda), mundo usa 900.
- `AggressiveZombieEntity.VigilanciaDelJugadorGoal` (nuevo, `extends TargetGoal`): busca jugadores **en el momento**
  de decidir, con radio **30** en el mundo y `FOLLOW_RANGE` en asedio; exige `canAttack`, `!isSpectator()` y
  **`getSensing().hasLineOfSight(jugador)`** (sin conocimiento mágico), elige el más cercano y fija el target. Se
  ejecuta cada 10 ticks y no pisa un target vivo.
- Se **retira el goal heredado exacto** `NearestAttackableTargetGoal` al registrar (mismo patrón que la limpieza de
  `HurtByTargetGoal`) para que la detección de jugador tenga una única autoridad de 30 bloques; los objetivos de
  aldeano/golem/minion se vuelven a registrar con sus reglas propias.
- No se toca el proyectil (bola roja), ni la navegación del asedio, ni `NavExecutor`.

## 3. Diferencia detección / persecución

| Contexto | Detección | Persecución |
|---|---|---|
| Agresivo del mundo | 30 bloques, con línea de visión (`VigilanciaDelJugadorGoal`) | 30 bloques (`WORLD_PURSUIT_LEASH_SQR = 900`) |
| Agresivo en asedio | `FOLLOW_RANGE` del mob (16) | leash corto histórico (4) para no competir con la misión |
| Bola roja | sin cambios | rango de disparo 3–16, no reclama MOVE |

## 4. Evidencia runtime (mundo plano desechable, escena en el aire y=101)

`ZOMBIE_RANGE` — **PASS 8/8** (`build/water-escape-lab/mission-close-20261201/evidence/zrp-*`):

| Comprobación | Resultado medido |
|---|---|
| Jugador entidad válida (FakePlayer en el nivel) | sí |
| Persigue a 25 bloques | 25,0 → **7,3** |
| Persigue a 29 bloques | 29,0 → **4,2** |
| Persigue a 30 bloques (spawn exacto 30; muestra a 28,4 tras 20 ticks) | 28,4 → **1,8** |
| Bola roja y sigue avanzando | disparo en tick 162 a **12,7**; 40 ticks después **8,3** (sigue acercándose) |
| Fuera de alcance (45) | sin objetivo y sin desplazamiento (45,0 → 45,0) |
| Sin línea de visión (muro) | no detecta (target nulo al inicio y al final) |
| Objetivo tardío | sin objetivo al inicio; aparece jugador a 25 → lo adquiere y se acerca **25,0 → 1,8** |

`RAID_MOVE` — **PASS** (`rmp-events.jsonl`): 8 asaltantes reales, distancia al núcleo **69,3 → 18,0** en 600 ticks,
8 vivos: la navegación de asedio conserva la autoridad.

## 5. Pruebas

| Prueba | Resultado |
|---|---|
| `compileJava compileTestJava compileVillageTestJava` | **PASS** (43 s) |
| `AdvanceUnderFirePolicyTest` (25/29/30, 900/901, asedio) | **PASS (19 assertions)** |
| `python tools/lint_aldea.py --strict` | **PASS** |
| `git diff --check` | **PASS** |
| `ZOMBIE_RANGE` (runtime) | **PASS 8/8** (~16 s de escenario) |
| `RAID_MOVE` (runtime) | **PASS** (~51 s de escenario) |

## 6. Archivos modificados (sin commit ni push, por instrucción expresa)

- `src/main/java/com/chipoodle/devilrpg/entity/nav/AdvanceUnderFirePolicy.java` (30 bloques + docs).
- `src/main/java/com/chipoodle/devilrpg/entity/AggressiveZombieEntity.java` (`VigilanciaDelJugadorGoal`, retirada del
  goal heredado de jugador, uso de `shouldPursue`).
- `src/test/java/com/chipoodle/devilrpg/entity/nav/AdvanceUnderFirePolicyTest.java` (19 aserciones).

## 7. Evidencia y hashes

| Archivo | SHA-256 |
|---|---|
| `evidence/zrp-events.jsonl` | `26F26A6805D6CF9C0726F44BC55ED17429F478F91511C1D96CFD6D62FCC59CC3` |
| `evidence/zrp-summary.json` | `6EA62F2AE15B8081E1636EF7747E51160F132D41AEF39EDCB9756AC2C2C1B7CE` |
| `evidence/rmp-events.jsonl` | `5EA01040DA2D437206CE13353BF9E08B6BCB40E405A9267482AABF8AFD73995B` |

## 8. Limitaciones

- El "jugador" del escenario es un `FakePlayer` añadido al nivel como entidad (los goals lo ven por
  `getEntitiesOfClass`), sin conexión de cliente: no se prueba la interfaz ni el cliente gráfico.
- La comprobación "a exactamente 30" se hace sobre el spawn (30,0) pero la muestra a tick 20 ya refleja ~1,6 bloques
  de avance, de ahí el 28,4 registrado.
- Sin verificación visual con cliente real (misma limitación del entorno ya documentada).
- Los cambios quedan **sin commit ni push** por indicación explícita; el árbol de trabajo contiene solo estos tres
  archivos modificados (más este informe y los checkpoints).
