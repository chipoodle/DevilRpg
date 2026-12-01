# CAMPAÑA DEFENSA DE ALDEA — DIAGNÓSTICO E IMPLEMENTACIÓN INICIAL (01-dic-2026)

## Resultado

**COMPLETE para el alcance VILLAGE CORE** (01-dic-2026, continuación): el núcleo de cristal con integridad
persistente está implementado, el asedio ya solo puede ganarse derribándolo, y **la primera aldea sobrevivió a un
asedio real de 8 asaltantes durante 3.680 ticks (≈3 min de juego) con sus guardias reales**. **Publicado** con commits y push a `origin/feature/autonomous-village` (ver §10.10).

> Nota de alcance: la campaña original (§1–§9) se escribió cuando el núcleo era la campana vanilla. La
> implementación y la evidencia de cierre están en **§10**. Sigue **NOT_RUN** la verificación visual con cliente
> real y el ajuste fino de balance; la caída de una aldea por combate en vivo (`integridad → 0` a manos de
> asaltantes dentro de un asedio) no se llegó a observar porque **la aldea resistió**, que es justo el objetivo.

- Rama: `feature/autonomous-village`; HEAD `da6d91f3ba90b2e864e927a6a23df6f296c48862`.
- Árbol: cambios previos de N5 + Vex preservados; nuevos cambios de esta campaña sin commit.
- Modelos: las auditorías independientes se ejecutaron realmente con Ollama 0.40.19 por HTTP en `127.0.0.1:11434`:
  `qwen3.5:9b` y `qwen2.5-coder:14b-instruct`. La sesión de implementación cambió a GPT-6 Luna el 01-dic-2026 tras
  una denegación inicial de enrutado explícito de subagentes; la oleada 1 se delegó a ChatGPT. Resultados de la nueva
  auditoría de arquitectura y conciliación API: `2026-12-01-VILLAGE-CORE-PHASE1-AUDIT.md` §6. La investigación
  previa sobre tres arreglos usó los mismos modelos; sus hallazgos se contrastaron con fuentes NeoForge: el
  aviso de «carrera» queda descartado porque `EntityTickEvent.Post` se dispara en `ClientLevel.tickNonPassenger` y
  `ServerLevel.tickNonPassenger` (mismo hilo del nivel, igual que vanilla), y la fórmula alternativa propuesta para
  la mina habría reducido 240→18 pasos (rechazada). El modelo de código concluyó «sin defectos». Además se ejecutaron
  cuatro auditorías independientes de sólo lectura (A asedio/balance, B combate/animaciones, C núcleo, D minería) y
  el coordinador contrastó cada conclusión contra código, fuentes NeoForge 21.1.249, logs y runtime.

## 1. Por qué cayó la primera aldea (auditoría A + logs)

El núcleo actual es una **campana vanilla** en el kiosco. El asaltante la destruye con **una sola llamada**
`level.destroyBlock(...)` cuando está a ≤5 bloques dentro del recinto: no hay integridad, ni golpes, ni canal de
asedio. Esa misma destrucción marca `Occupied`, y el asedio se resuelve en el acto (`fallVillage`). **Cualquier**
asaltante que llegue al centro gana: no importa cuántos soldados queden vivos.

Evidencia de logs retenidos:
- `run/logs/2026-11-26-12.log.gz`: asedio clásico de **8 asediadores**, brecha a los +8 s de la oleada, campana
  destruida a **+48 s**; la guardia Ursula seguía viva y con nivel 3 al caer la aldea; 6 asaltantes entraron en
  ocupación.
- `run/logs/2026-12-01-1.log.gz`: **8/8 colocados**, primera brecha +3.6 s, todos dentro a +18 s, campana destruida a
  **+42.8 s**, con el clérigo curando a la guardia en ese momento.
- No existe ningún log anterior al 25-nov: el primer registro retenido de la caída es el 26-nov.

Agravantes medidos en código:
- **4 defensores reales** (2 espadachines + 2 arqueros) frente a 8 asaltantes; los 3 puestos dinámicos casi nunca se
  llenan (`0 sobrante(s) … alistados DE VERDAD: 4` en los logs).
- La aldea #0 está a **800 bloques** del spawn compartido, y el escalado de los zombis empieza a 40 y satura a 3000:
  los asaltantes de la "primera" aldea ya salen a **~1.77×** de su base (HP ≈19, no 10) antes de la amenaza.
- Los asaltantes de asedio llevan **peto de hierro (armadura 17) + espada de hierro (+5 de daño)**: el golpe del
  guardia (base 4) queda en **1.6 real** tras la armadura, y el asaltante pega **≈6.33** al guardia.
- El golpe del guardia **no usa la espada ni el atributo entrenado**: `golpearConLaEspada` usa `DANO_BASE_ESPADA=4`
  fijo e ignora `ATTACK_DAMAGE` (el log muestra `dano 5.8` del atributo mientras el golpe real es 4).
- Los guards no están en el núcleo (radio de patrulla 55, detección 16), y un asaltante en retirada (85 %) puede
  seguir y destruir la campana.
- El "timeout" de 210 s (90 s de gracia + 120 s) es la otra vía de derrota, pero no fue la que ocurrió.

## 2. Escudo y animaciones (auditoría B, verificada en fuentes)

- **El swing no se animaba porque el motor nunca avanza `attackAnim` en aldeanos.** El único escritor de
  `attackAnim` es `LivingEntity.updateSwingTime()`, y sólo lo llaman `Monster.aiStep`, `Player.serverAiStep` y
  `RemotePlayer.aiStep`. Un aldeano no es `Monster`: `swing()` emite el paquete de animación pero el modelo humanoide
  del guardia recibe `attackTime=0` y no mueve el brazo. No era un fallo del renderer ni del modelo.
- **Spam de swing en reposo:** el goal llamaba `swing(MAIN_HAND)` en cada tick en los puntos de patrulla/marcha
  (`VillagerGuardGoal` ~686/691), reemitiendo el paquete ~20/s por guardia y dejando `swinging` pegado.
- **El bloqueo sí funciona** cuando el escudo está levantado (ruta vanilla `LivingEntity.hurt` →
  `isDamageSourceBlocked`, rampa de 5 ticks, sólo ataques de frente) y el **sonido de bloqueo es automático**
  (evento 29 de la entidad). Lo que fallaba era **la cobertura**: sólo espadachines con escudo en la mano secundaria,
  2 escudos para hasta 4 espadachines, y `stop()` bajaba el escudo en cada interrupción del goal.
- Arqueros nunca llevan escudo; el herrero fabrica escudos al final (ranking por déficit bruto, con flechas a 64).
- No hay sonido propio de golpe: sólo un `PLAYER_ATTACK_SWEEP` flojo y el resultado de `hurt` se descartaba.

## 3. Núcleo mágico (auditoría C) — diseño cerrado, implementación en curso

- Campana vanilla colocada en `(centro, cota+1, centro)`, dentro de un kiosco 7×7 con techo a `cota+5` y farol en
  `cota+4`; la identidad del núcleo es "un `Blocks.BELL` escaneado alrededor del centro", sin datos propios.
- Daño: **una** `destroyBlock` del asaltante (sin HP, sin cooldown, sin daño duplicado porque el `isAir()` corta);
  jugadores/TNT/pistones también la quitan (la pistón la destruye por `PushReaction.DESTROY`), pero **sólo** la ruta
  del asedio marca `Occupied`. No hay integridad ni persistencia de estado del núcleo (sólo los booleanos
  `Occupied`/`Fallen`).
- Composición propuesta para el cristal (bloques vanilla verificados): cuerpo de `AMETHYST_BLOCK`, base de
  `CALCITE`, esquinas de `PURPUR_PILLAR`, luz propia en el bloque del mod (la amatista no emite luz);
  **nunca** `BUDDING_AMETHYST` (crece sola) y los racimos solo como decoración con soporte.
- Arquitectura mínima: `VillageCoreBlock` + `VillageCoreBlockEntity` en la celda canónica, blockstate `STAGE` para
  el daño visual (sincroniza sin paquetes), daño por una única API `VillageCore.damage(...)` con integridad y último
  agresor persistidos en `VillageSavedData`, y `markOccupied` como único disparador de derrota. Retrofit idempotente
  por el latido (sin subir `CURRENT_LAYOUT`), reescribiendo la celda del blueprint.
- Decisiones cerradas por el propietario: obelisco simétrico de amatista como núcleo funcional, integridad persistente con derrota automática a 0 y sin reconstrucción; campana se conserva como POI pero no decide derrota. Geometría: base 3×3 `AMETHYST_BLOCK` en cota+1/+2, fuste al centro +3..+6, `CALCITE` +7, amatista +8; hueco de techo +5; campana y farol reubicados a x+2.
- Diseño actualizado: integridad 240, daño 2 por impacto, cooldown 20 ticks como punto de partida; SavedData es autoridad única, `occupied` marca caída por núcleo, `fallen` legado por horda; retrofit rechaza bloques ajenos, excluye obelisco de plano/obrero/ruina, y debe cubrir aldeas antiguas en asedio. Auditorías independientes Qwen completadas y resultados registrados en `2026-12-01-VILLAGE-CORE-PHASE1-AUDIT.md` §6. La implementación de la oleada 1 está en curso; no se ha probado la supervivencia integral.

## 4. Minería (auditoría D) — causa raíz y arreglo implementado

- **Causa confirmada:** `VillageGenerator.pasosHastaElFondo(nivel)` usaba `MINA_FONDO = -58` **absoluto** con
  `2*max(0, nivel-1-(-58))`. En un pueblo a cota ≤ -57 (el mundo plano del arnés: **-60**) daba **0 pasos**, y
  `laMinaLlegoAlTope(..., 0)` era `true` desde el primer tick → el minero creía la mina terminada y no picaba ni una
  celda (y el `return false` no dejaba log: el fallo era invisible).
- **Agravante confirmado en código:** `VillagerReturnGoal` medía distancia **3D**; a ~57 bloques de profundidad
  (paso ≈114 de 240) superaba su umbral de 72 y preemptaba al minero (prioridad 2 sobre 4), dejando la mina a medias.
  El gate del propio minero ya era XZ (78), así que las dos políticas no coincidían.
- La excavación es real (`setBlock(AIR)` + partículas + sonido + botín manual), no una animación falsa; el hoyo lo
  cava el goal, el generador solo deja la boca y el primer escalón.

## 5. Implementado en esta sesión

| Cambio | Archivos | Verificación |
|---|---|---|
| Profundidad de mina consciente del mundo (nunca 0 con sitio, nunca bajo `minBuildHeight+2`) | `world/MineDepthPolicy.java` (nuevo), `VillageGenerator` (decisión + escaneos), `VillagerMinerGoal` (traza del "ya está en el tope") | `MINE_DEPTH_POLICY_TEST` **774 aserciones PASS**; runtime: cota -60 → 2 pasos, fondo -62, `topeEnPaso0=false` |
| Retorno al pueblo por distancia horizontal (no 3D) | `VillagerReturnGoal` | compilación + regresión policy; pendiente prueba runtime de excavación larga |
| Animación de golpe: réplica de `updateSwingTime` para aldeanos | `entity/GuardSwingAnimPolicy.java`, `eventsubscriber/common/VillagerSwingAnimSubscriber.java` (nuevos) | `GUARD_SWING_ANIM_POLICY_TEST` **15 aserciones PASS**; runtime del handler sobre entidad real (ver §6) |
| Eliminar spam de `swing()` en patrulla/marcha | `VillagerGuardGoal` | compilación; evita braceo permanente y paquetes por tick |
| Escudos iniciales 2 → 4 (coherente con 4 espadachines) | `VillageStorage` | compilación (sin prueba numérica aún) |
| Sonido de golpe conectado/fallado (`PLAYER_ATTACK_STRONG/WEAK`) | `VillagerGuardGoal` | compilación |

## 6. Pruebas y estado

- Estático: `compileJava compileTestJava policyTest` **PASS** — `SPAWN_PROTECTION_POLICY_TEST` 43, `MINE_DEPTH_POLICY_TEST`
  774, `GUARD_SWING_ANIM_POLICY_TEST` 15, `WATER_ESCAPE_CONTROLLER_TEST` 103, `GUARD_WATER_ESCAPE_POLICY_TEST` 7,
  `GUARD_WAREHOUSE_TRIP_POLICY_TEST` 6, `TERRAIN_RAMP_GEOMETRY_TEST` 31.
- Runtime (`campaign1-combat-miner-20261201-a7f3e2c1`, servidor dedicado plano desechable):
  - `mina_pasos_mayor_que_cero_a_cota_menos_60` PASS, `mina_fondo_dentro_del_mundo` PASS,
    `mina_no_se_da_por_terminada_en_paso_0` PASS.
  - Animación: ver §6.1 (resultado abajo).
- **Nunca ejecutado / pendiente:** asedio reproducible de primera aldea; prueba con cliente real para ver el brazo y
  oír el escudo; excavación real del minero en un mundo normal durante varios minutos; persistencia del núcleo
  (no existe todavía).

### 6.1. Verificación runtime de la animación (limitación documentada)

El servidor dedicado sin jugadores no simula chunks, y el mod retira aldeanos sueltos sin aldea
(`isRemoved=true` al añadirlos). La sonda ejercita por tanto el **handler productivo** (`VillagerSwingAnimSubscriber`)
sobre una `Villager` real en un `ServerLevel` real. El disparo del evento por el motor está verificado en la fuente
de NeoForge: `ServerLevel.tickNonPassenger()` publica `EntityTickEvent.Pre/Post` alrededor de `entity.tick()`
(patch NeoForge 21.1.249). La animación **visual** requiere `runClient` y queda **NOT_RUN**.

Resultado (`campaign1-combat-miner-20261201-a7f3e2c1`, servidor desechable): **7/7 comprobaciones PASS**
(mina + animación). Evidencia de la animación sobre una entidad real: `swingTime=-1 → 1 → 3 → 0` y
`attackAnim 0.0 → 0.167 → 0.5 → 0.0` con `swinging` limpiándose al terminar (interpolación `0.083/0.417`), exactamente
la curva vanilla. Evidencias en `build/water-escape-lab/campaign1-combat-miner-20261201-a7f3e2c1/evidence/`.

## 7. Riesgos residuales

- Sin el núcleo con integridad, **un solo asaltante que llegue al centro sigue ganando el asedio**: los arreglos de
  esta sesión mejoran el combate y la minería, pero no la condición de derrota.
- La primera aldea sigue recibiendo asaltantes escalados por 800 bloques (1.77× base) y con kit de hierro completo.
- El daño de la guardia sigue siendo 4 fijo (no usa espada/atributo); el arreglo está identificado y pedirá una
  prueba de daño real.
- Los escudos extra pueden competir con armaduras/armas en la remesa inicial; el herrero sigue priorizando flechas.
- El retorno horizontal podría hacer que un aldeano muy alejado en Y (cueva) no vuelva andando; aceptable frente al
  bug de preempción, pero conviene una prueba.

## 8. Evidencias y estado de verificación

Runtime `build/water-escape-lab/campaign1-combat-miner-20261201-a7f3e2c1/evidence/`:

| Archivo | SHA-256 |
|---|---|
| `campaign1-summary.json` | `41228841E3B72200EDB3EE92DD648447E4B2B32A93FBA570B24720A68FCEF283` |
| `campaign1-events.jsonl` | `4353C835AE688AC1DAF2A6D57D19AC26CF6E3F93C8E0D8DFA66C8D5C2C4DC963` |
| `server.log` | `2A980283AA52FC2C809D2F27520BC334C001C77A2DE667A108CD2222B9D7125A` |

| Área | Estado |
|---|---|
| Diagnóstico de las 4 áreas | **COMPLETE (auditorías + contraste)** |
| Minería: causa raíz y corrección | **PASS estático + PASS runtime** (profundidad; excavación larga NOT_RUN) |
| Animación de golpe | **PASS estático + PASS runtime del estado**; visual con cliente **NOT_RUN** |
| Sonido de golpe / escudos 4 | **Implementado, compilado**; runtime NOT_RUN |
| Núcleo de cristal con integridad | **PASS** estático + **PASS runtime** (retrofit, daño, etapa, persistencia, terminal) — ver §10 |
| Balance de asedio | **DIAGNOSTICADO**; sin tunear (la aldea ya resiste, §10.6) |
| Supervivencia de la primera aldea | **PASS runtime** — 8 asaltantes reales, 3.680 ticks, aldea en pie (§10.5) |
| N5 / regresión | **PASS** (103/7/6/31) |

## 9. Próximos pasos priorizados (para completar la campaña)

1. **Núcleo de cristal con integridad** (block+BE+SavedData+retrofit idempotente+eventos de daño) y canal de asedio
   con varios golpes; decidir geometría/POI/jugador. Es la corrección de la causa #1 de la caída.
2. **Daño de guardia basado en el arma/atributo** (`ATTACK_DAMAGE` + `EnchantmentHelper`), y gating del kit de hierro
   del asaltante por índice de aldea/amenaza.
3. **Guards en el núcleo**: puesto de defensa en la plaza o foco de brecha.
4. **Prueba integral reproducible de la primera aldea** (≈3 min de asedio real con la composición normal) y registro
   de duración, supervivientes, bajas, salud del núcleo, bloqueos y daño.
5. **Prueba runtime del minero** en un mundo de cota normal durante ≥2 min (pasos `caracol` crecientes y hoyo real).
6. **Verificación con cliente real** de brazo/escudo/sonido.
7. Ajuste de cantidad de oleada y de la fórmula de escalado si la prueba integral lo exige (sin bajar la dificultad
   global).

## 10. VILLAGE CORE — implementación y cierre (01-dic-2026)

### 10.1 Qué se construyó

El «núcleo» dejó de ser la campana vanilla. Ahora es un **obelisco de amatista** con integridad persistente y
etapas visibles, y el asedio solo puede ganarse **derribándolo a golpes**.

| Pieza | Archivo | Papel |
|---|---|---|
| Reglas puras | `world/VillageCorePolicy.java` | `MAX_INTEGRITY=240`, `DAMAGE_PER_HIT=2`, `HIT_COOLDOWN_TICKS=20`, `stageFor`, `isTerminal`, `cooldownReady/nextReadyAt` |
| Geometría canónica | `world/VillageObeliskLayout.java` | 24 celdas (`PART` BASE/BODY/CROWN), campana y farol reubicados, `isCoreCell` |
| Bloque | `block/VillageCoreBlock.java` | `STAGE 0..2` + `PART`, `strength(-1, 3.6M)`, sin loot, luz 7/5/3, BE solo en BASE |
| BlockEntity | `blockentity/VillageCoreBlockEntity.java` | Referencia **no autoritativa** (`VillageIndex`, `BasePos`) |
| Datos | `world/VillageSavedData.java` | `Cores` NBT (`Index/Pos/Integrity/Max/Ver`), `setCore`, `getCore*`, `coreState`, `damageCore` |
| Runtime de daño | `world/VillageCoreRuntime.java` | `damage` (valida y delega), `syncStage` (24 celdas), `reconcile` |
| Autoridad de derrota | `world/VillageSiegeCorePolicy.java` | `laAldeaCaePorNucleo(...)` (sustituye a la política de campana) |
| Combate | `entity/AggressiveZombieEntity.java` | objetivo núcleo, golpe con cooldown, sonido, `CORE_HIT`, ocupación |
| Retrofit/generación | `world/VillageGenerator.java`, `world/VillageManager.java` | `asegurarElObelisco` idempotente, exclusiones de plano/obrero/ruina, núcleo antes de la oleada |

**Autoridad única**: solo `VillageSavedData.damageCore` resta integridad y solo él marca `occupied` al llegar a 0.
El bloque y el BlockEntity no guardan integridad. `occupied` (conquista por núcleo) y `fallen` (caída por horda)
siguen siendo marcadores distintos y ninguno revive una aldea. La campana ya **no** se destruye: queda como POI de
reunión junto al monumento.

### 10.2 Geometría y apariencia

24 celdas con `VillageCoreBlock`: base 3×3 en `nivel+1` y `nivel+2` (la central es `BASE`, la única con BlockEntity),
fuste en `nivel+3..nivel+6`, corona de calcita en `nivel+7` y remate en `nivel+8`. La campana pasa a
`(x+2, nivel+1, z)` y el farol a `(x+2, nivel+4, z)`; el beacon viejo del tejado desaparece porque el fuste ocupa esa
celda. Las texturas son **equivalentes** a amatista/calcita (losetas propias, no IDs vanilla), y cada etapa tiene
modelo propio (inset 14/16 y 10/16) para que el daño se vea también de día.

### 10.3 Cómo se resuelve el asedio

1. El asaltante lee el núcleo **persistido** (`getCorePos`), navega a una celda pisable junto al obelisco y golpea
   dentro del recinto a ≤5 bloques del centro de la base.
2. `VillageCoreRuntime.damage` valida posición/estado/chunk/bloque, delega en `damageCore` y, si cambia la etapa,
   reescribe `STAGE` en las 24 celdas (`UPDATE_CLIENTS`).
3. Cooldown **por asaltante** de 20 ticks, solo en memoria (no se persiste): un golpe válido = −2 de integridad.
4. Al llegar a 0, `damageCore` marca `occupied` en la misma llamada; el asaltante entra en ocupación y
   `VillageManager` consume `occupied` en sus tres puntos de resolución (asedio clásico, horda, reconciliación al
   cargar) para ejecutar `fallVillage` una sola vez.
5. Una aldea vieja sin núcleo lo recibe **antes** de la oleada (`asegurarNucleoParaElAsedio` en `start` y
   `startWorldSiege`), sin cargar chunks; si el retrofit se rechazara (bloque ajeno), no hay segunda autoridad de
   derrota y el asedio sigue su regla de plazo.

### 10.4 Retrofit y protecciones

- `VillageGenerator.asegurarElObelisco` **prevalida las 24 celdas y los destinos de campana/farol antes de escribir
  una sola**: solo acepta aire, sus propias celdas y los accesorios exactos del kiosco viejo (campana central,
  campana heredada, farol, piedra/beacon del tejado). Un bloque ajeno cancela todo con WARN.
- Es **idempotente**: si el mundo ya está bien no cambia ni una celda, y **no reinicia** la integridad registrada.
- Se llama en generación nueva, en la rama «ya construida» de `generate`, en `asegurarKiosco` (latido de paz), en
  `preGenerate` (tras fijar el centro) y en `prepareRepairs` antes de capturar el plano.
- El obelisco **nunca** entra en el plano del obrero (`captureBlueprint` salta la huella canónica), ni en la
  reparación de huecos, ni en la ruina; tampoco se ofrece en la pestaña creativa (bloque de estructura).
- `coreState` normaliza un `Integrity=0` explícito a `occupied` al cargar; el NBT malformado (campos requeridos
  ausentes o con tipo incorrecto) se descarta con WARN en vez de interpretarse como salud plena o cero terminal.

### 10.5 Evidencia runtime (mundos desechables)

Laboratorio: `build/water-escape-lab/village-core-20261201-core7a/` (sonda `VillageCoreProbe`, inyección
`runtime/init.gradle`; servidores con `-Pa2nGameDirectory=…`). **Ningún `run/saves` original fue modificado**: el
SHA-256 de `run/saves/New World/data/devilrpg_villages.dat` es
`8A8EA7C5B68F594239C66A29E32F543F1DA53C7CEA25A7D27BFB7F22E4443895` antes y después.

| Corrida | Escenario | Veredicto | Resultado |
|---|---|---|---|
| `server-retrofit3.log` | `RETROFIT` (mundo plano nuevo, generación de producción) | **PASS** (13/13) | 24/24 celdas con su `PART`, etapa 0, campana y farol reubicados, BE en la base con `VillageIndex=0`, integridad 240; segunda pasada **no** cambia bloques ni reinicia salud; daño 120 → etapa 1 en **24/24** celdas |
| `server-reload2.log` | `RELOAD` (reinicio sobre el mismo mundo) | **PASS** (11/11) | integridad 120 y etapa 1 persisten tras reiniciar; `reconcile` repara una celda corrupta; 120 más → 0, `occupied` una vez, `coreState=FALLEN`, etapa 2 en 24/24; daño posterior no aplica; el retrofit **no** reconstruye |
| `server-siege.log` | `SIEGE` (asedio de ~3 min, 8 asaltantes reales) | **SURVIVED** (2/2) | 8/8 spawneados, asedio registrado en el libro de guardias; primer golpe al núcleo en el tick 774; 63 golpes de producción (`GOLPEA nucleo`) → 240→114; etapa 1 en el tick 1116 (158); al cierre: **8/8 asaltantes muertos**, 4 guardias vivas, 15 aldeanos, aldea **ACTIVA** |
| `server-real.log` | `REAL_TERMINAL` (copia del guardado real) | **PASS** (7/7) | la aldea 0 real (`582,97,550`) ya estaba resuelta/ocupada/caída: el retrofit se **rechaza**, no se coloca ninguna celda, no se registra núcleo, `damageCore` no aplica y la aldea **no revive** |

Números del asedio: ventana de 3.600 ticks tras el registro (3.680 contados, **204.303 ms** de reloj con el servidor
a menos de 20 TPS por carga de IA), 63 golpes × 2 = 126 de daño, exactamente 240→114; sin `occupied`, sin
`resolved`, sin `fallen`. Es decir: **la primera aldea (objetivo 0) resistió con sus soldados reales**, que es la
condición que bloqueaba declarar COMPLETE.

| Archivo de evidencia | SHA-256 |
|---|---|
| `evidence/vcp-retrofit-summary.json` | `3AC909EB7551F00AD76BC4E9814F3AA2813AE711CBDC45DCE6AFCAB11F11B405` |
| `evidence/vcp-retrofit-events.jsonl` | `154511BAC2D22FC2F0251FF1C7DB825B912A33EE9581184CB06A30748418BB98` |
| `evidence/vcp-reload-summary.json` | `62D0BE8C05DFB57F36711B080329B8EFFEF864B11CDA0130685284E4ED133C13` |
| `evidence/vcp-reload-events.jsonl` | `3607B29DED4E4ECCBAC60D43E1DDC7C7B972D6813583413C0DF9B4E33C335E10` |
| `evidence/vcp-siege-summary.json` | `DB07B2A1FB81E4F66FC108FA8C84C23A6F1F3086A667A0D1DE9202257F4A4A0E` |
| `evidence/vcp-siege-events.jsonl` | `DA20BD2BD38941D9443205CC99ED87EBB530148E113C8B51759AD86B45B9DD93` |
| `evidence/vcp-real_terminal-summary.json` | `9A2E1FDF1B71894CA621B70E68C01ED1DE18FF887A0A86700203C7055E5A470F` |
| `evidence/vcp-real_terminal-events.jsonl` | `FC54D5887752CF52EFC78B9DF96B656FA2C610D70128A38EECCA10AC912CDD2F` |
| `server-retrofit3.log` | `54DD42866C574277B4F089184E4A499E7D3754F778801D58E36469EF02CE2EB1` |
| `server-reload2.log` | `244941214EC86698D0D78A6F986AB6567EB128A5D9E449BDEA077ED769E81573` |
| `server-siege.log` | `DAAA5B9BC9E97EC3CD9FB66C90A88B892D3ECB90F84FCDC94E8A7C499EC4E032` |
| `server-real.log` | `2F177ADD19C15A90CE243355DAC9D36656C758380420D621EB21C84322D53FCC` |

### 10.6 Balance observado (sin tunear)

- 8 asaltantes con peto y espada de hierro contra 4 guardias fundadoras: **la aldea gana** y el núcleo acaba al
  47,5 % (114/240) tras ≈55 s de contacto. La etapa 1 se alcanzó; la 2 no.
- Con 8 atacantes pegando a la vez (16 de daño cada 2 s) el núcleo caería en ≈30 s si nadie los parase, así que la
  defensa real (guardias + muro + retiradas) es lo que decide. **No se cambió ninguna constante de dificultad.**
- Los asaltantes abren brecha y mueren dentro; en las corridas de prueba el daño del núcleo se acumula solo mientras
  quedan vivos, que es el comportamiento buscado.

### 10.7 Pruebas automáticas

`cmd /c "gradlew.bat --no-daemon --console plain compileJava compileTestJava compileVillageTestJava policyTest villagePersistenceTest"` → **BUILD SUCCESSFUL** (1m42s), con:

- `VILLAGE_CORE_POLICY_TEST: OK (40 assertions)` — daño, clamp, fronteras de etapa (159/158, 80/79), `stageFor(0)=2`, terminal, cooldown.
- `VILLAGE_OBELISK_LAYOUT_TEST: OK (119 assertions)` — 24 celdas únicas, simetría, partes, tejado, campana/farol, `isCoreCell`.
- `NAV_CORE_OBJECTIVE_POLICY_TEST: OK (6 assertions)` — puerta del objetivo y del alcance.
- `VILLAGE_PERSISTENCE_INTEGRATION_TEST: OK (648 assertions)` — NBT real de `Cores` (ida/vuelta, clamp, terminal, idempotencia de `setCore`, entradas malformadas y de tipo incorrecto descartadas, normalización `Integrity=0 → occupied`).
- `VILLAGE_TERRAIN_POLICY_TEST: OK (31 aserciones)` — incluye la política renombrada a núcleo.

### 10.8 Límites y lo que NO está demostrado

- **NOT_RUN** — caída de una aldea **por combate en vivo** (integridad a 0 a manos de asaltantes dentro de un
  asedio): en la ventana de 3 min la aldea resistió (objetivo de la campaña). Se intentó una variante de contacto
  forzado (16 asaltantes a 9 bloques) y **no se completó en el presupuesto de tiempo**; no se cuenta como evidencia.
  La transición 0 → `occupied` → `FALLEN` sí está probada por runtime con la **misma** llamada de producción
  (`VillageCoreRuntime.damage`) en `RELOAD`.
- **NOT_RUN** — verificación visual con cliente real (modelos/etapas/partículas, brazo y escudo del guardia). El
  runtime headless solo prueba el estado del servidor.
- **NOT_RUN** — aldea real *activa* con obelisco: la aldea 0 del guardado del jugador **ya estaba caída** antes de
  esta campaña (verificado por NBT y por `REAL_TERMINAL`), así que el retrofit en vivo se probó en mundos de
  laboratorio y la negativa a revivir en la copia real.
- El cooldown del golpe no se persiste: tras reiniciar, un asaltante puede volver a golpear de inmediato (documentado
  y aceptado).
- `reconcile` no carga chunks: si una celda está en un chunk descargado, su etapa se corrige cuando ese chunk vuelva
  a cargarse.

### 10.9 Reproducción

```powershell
# pruebas
cmd /c "gradlew.bat --no-daemon --console plain compileJava compileTestJava compileVillageTestJava policyTest villagePersistenceTest"

# runtime (mundo plano desechable; nunca el guardado del jugador)
$lab = "build/water-escape-lab/village-core-20261201-core7a"
cmd /c "gradlew.bat --no-daemon --console plain -I $lab/runtime/init.gradle -PvcpScenario=RETROFIT -Pa2nGameDirectory=$lab/game runServer"
cmd /c "gradlew.bat --no-daemon --console plain -I $lab/runtime/init.gradle -PvcpScenario=RELOAD   -Pa2nGameDirectory=$lab/game runServer"
cmd /c "gradlew.bat --no-daemon --console plain -I $lab/runtime/init.gradle -PvcpScenario=SIEGE -PvcpTicks=3600 -PvcpRadius=66 -Pa2nGameDirectory=$lab/game-siege runServer"
cmd /c "gradlew.bat --no-daemon --console plain -I $lab/runtime/init.gradle -PvcpScenario=REAL_TERMINAL -Pa2nGameDirectory=$lab/game-real runServer"
```

### 10.10 Publicación (cierre Git)

- **Commits** en `feature/autonomous-village`, publicados con `git push origin feature/autonomous-village` (sin force):
  - `9fe3e7b9ed2b6da86907ab6ee867ccc0f3dc25a4` — *feat(village): implement persistent amethyst core and siege defense* (producción + recursos).
  - `781f8853b1efadcd2678cf7dc0093a7dfa6494f8` — *test(village): cover core integrity, layout, navigation and persistence* (pruebas + registro en `policyTest`).
  - `b41871675fb40b99c0844c0aeb912e97ede58e1f` — *fix(village): measure obelisk exclusion at the plaza level* (invariante I1; `python tools/lint_aldea.py --strict` pasa).
  - El commit de documentación de esta sección es el último de la campaña; su SHA y el remoto verificado se anotan en el informe de cierre.
- **SHA del commit de cierre de la campaña:** `b708765fddd84f294a942f7a08a3f296bea25628` (*docs(village): close VILLAGE CORE campaign with runtime evidence*), publicado y verificado con `git ls-remote origin refs/heads/feature/autonomous-village` justo después del push. Este texto se publica en el marcador de verificación inmediatamente posterior (su SHA va en el informe de cierre: un commit no puede contener su propio hash).
- **Validaciones** ejecutadas sobre el árbol publicado: `compileJava compileTestJava compileVillageTestJava policyTest villagePersistenceTest` → **BUILD SUCCESSFUL** (core policy 40, obelisco 119, nav núcleo 6, persistencia 648, terreno 31); `python tools/lint_aldea.py --strict` → **OK**; `git diff --check` → sin errores.
- **Hashes SHA-256 del contenido publicado** (blob de Git de cada archivo, no del árbol de trabajo; se calcularon con
  `git cat-file blob <commit>:<ruta>`):

| Archivo | SHA-256 |
|---|---|
| `world/VillageCorePolicy.java` | `AC64B106A8CEB858B70F5128171B8820C57B451E414E5730A9E912C19824563E` |
| `world/VillageCoreRuntime.java` | `CF18B2CF65821123DCA254FAB219C1A0F60B018F4F81D9991719C5CD5429A285` |
| `world/VillageObeliskLayout.java` | `93CB711D4BBC2A69BB17C3F83C700900A422BA3273CEB7CB014E53AD1FE420C7` |
| `world/VillageSiegeCorePolicy.java` | `190F3805D31FA762D08B0829A63ACB08A20EB39793D013B636CB2076EB6320B4` |
| `world/VillageSavedData.java` | `E221E25825AE0DBBE2BC5CBC64BD5BB90AB9946661A84576CB5706A639E4F190` |
| `world/VillageGenerator.java` | `E0B1610B99A17D21C3A9D548A138A8FBCA511893A1EC355943B92113F50B18FF` |
| `world/VillageManager.java` | `253420E892AE4E06C6D56B155160E09342266E4ABD1E5E6C463003171E406E91` |
| `entity/AggressiveZombieEntity.java` | `9DBF8723C4A01629D956D03E594BF26946A5743E211234865E2B82E89D86BCFD` |
| `block/VillageCoreBlock.java` | `788DC38F8FEE368E66FE39A173329DABF082E536BB7E4E69869529BA26E606E2` |
| `blockentity/VillageCoreBlockEntity.java` | `C511F6B2995A3827D5C60868110BC5D3169237DA23D9CA5B137EBE409DD57293` |
| `init/ModBlocks.java` | `891E26E9A8201A262523D656B1C739CE2B0F30AB9D07F802EDD9379AA139BDB6` |
| `init/ModCreativeTabs.java` | `6D30FCCDB9D90CC6FB3CD5E6F333F115D73D798A3A909E7E7BA33289050BE8C8` |
| `init/ModEntityBlocks.java` | `40B6EB86137488593DAD63B5A72130352A4D744C1B07495F15A648E2A83F2C90` |
| `entity/nav/NavCoreObjectivePolicy.java` | `6ECEEF01B7AE58271A0E48D3FD3FF34F0D0BFE4157C08EC134141A35112A7590` |

- **Cambios locales ajenos a Village Core que NO se publicaron** (se preservan intactos en el árbol de trabajo):
  N5 Water Escape (`WaterEscapeController`, `GuardTerrainRecovery`, `VillagerGuardGoal/MinerGoal/ReturnGoal`,
  `GuardWaterEscapePolicy`, `TerrainRampGeometry`, `VillagerSwingAnimSubscriber`, `GuardSwingAnimPolicy`),
  Vex (`AggressiveVexEntity`, `AggressiveVexSpawnRule`, `AggressiveVexSpawnProfile`), mina (`MineDepthPolicy`,
  `VillageGenerator` world-aware), spawn (`CustomSpawnRule`, `CustomSpawner`, `SpawnScaleProfile`,
  `SpawnProtectionPolicy`, `AggressiveZombieSpawnRule`), `VillageStorage`, `LairManager`, los tests de esas áreas
  y los documentos de esas campañas (`2026-11-30-WATER-ESCAPE-GOAL-LIFECYCLE-FIX.md`,
  `2026-12-01-VEX-MIN-DISTANCE-SPAWN-GATE.md`). Esa separación obligó a publicar `VillageGenerator.java` con
  **solo los hunks de Village Core** y `build.gradle` con **solo los registros de pruebas de Village Core**.
