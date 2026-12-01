# WATER ESCAPE — CORRECCIÓN DEL CICLO DE VIDA DEL GOAL (30-nov-2026)

> **ESTADO VIGENTE: N5 COMPLETE** (A, B, C, D y E con evidencia runtime real; cierre auditado el 01-dic-2026).
> Las secciones que siguen son **historial por sesión** y contienen estados intermedios (PARTIAL/BLOCKED/FAIL) que ya
> fueron superados. El estado definitivo, la matriz, el índice de evidencias y los riesgos residuales están en
> **«CIERRE AUDITADO N5 (definitivo)»** al final de este documento.

## Resultado final de validación Harness

**Resultado global: PARTIAL. No se declara PASS.** El RUN `waterescape-n5-lifecyclefix-20261130-6b45d3c9` probó la retención del Goal por encima del límite general de atasco, cuatro fallos reales, agotamiento natural, 200 ticks sin una quinta solicitud y un reset/reingreso natural. No cubrió interrupciones activas por combate, equipamiento, marcha o recuperación de terreno; tampoco produjo un `stop()`/`start()` mientras el episodio seguía pendiente.

- Rama: `feature/autonomous-village`
- HEAD probado: `da6d91f3ba90b2e864e927a6a23df6f296c48862` (igual al esperado)
- Commit de implementación: `00450e3a42bf3d017260486673f3fe1c3f101ba0`
- Los gates estáticos (`compileJava`, `compileTestJava`, `test`, `policyTest`, lint estricto y `git diff --check`) terminaron con código 0. `WATER_ESCAPE_CONTROLLER_TEST` registró 12 aserciones; `TACTICAL_ESCAPE_TEST` informó todas verdes.

### Evidencia runtime

Los primeros dos mundos desechables no ofrecieron un fixture estable para agotar los cuatro intentos: en `retry01` apareció una orilla generada al llegar al borde de la piscina; en `retry02` se seleccionó `-71,62,4`, cuyo bloque de soporte guardado en el mundo es `minecraft:gravel` en `-71,61,4`. El extractor `runtime/inspect_fixture02_selected_shore.py` vuelve a leer el evento y decodifica el bloque desde el Anvil guardado.

En `retry03`, la auditoría base y cinco auditorías de ruta visitaron 4.356 candidatos cada una y hallaron cero orillas válidas. El hash del método de auditoría coincide con el método base: `19ed93d943dcf60538ef52cf42820723bbcb933d9572cea80ae706277591c841`.

El nivel permaneció activo: 3.781 `EntityTickEvent.Post`, 1.891 entradas reales a `VillagerGuardGoal.tick()` y 1.891 a `WaterEscapeController.tick()`. Hubo 3.781 resets del keepalive y `emptyTime` máximo observado después del procesamiento del nivel de 1. El servidor no tuvo jugadores conectados ni chunks forzados; el chunk del aldeano permaneció `ENTITY_TICKING`.

| Intento | `gameTime` | Resultado | `nextAttemptAt` |
|---|---:|---|---:|
| 1 | 754 | `NO_SAFE_SHORE_FOUND` | 954 |
| 2 | 954 | `NO_SAFE_SHORE_FOUND` | 1154 |
| 3 | 1154 | `NO_SAFE_SHORE_FOUND` | 1354 |
| 4 | 1354 | `NO_SAFE_SHORE_FOUND`; agotamiento natural `4/4` | 1554 |

La cuarta solicitud dejó tanto `budgetExhausted=true` como `controllerExhausted=true`. A `gameTime=1154`, con el episodio pendiente, `goalStuckTicks=207` y la traza mostró `GOAL_CAN_CONTINUE_KEEP_WATER`; no se observó el corte general del Goal al llegar a 200. Después de la cuarta solicitud se observaron 200 ticks adicionales: siguió en agua y agotado, y el contador de solicitudes permaneció en 4. El Goal hizo un `stop()`/`start()` real a `gameTime=1356`, ya agotado, y mantuvo el estado `4/4`, `exhausted=true` y `nextAttemptAt=1554`. Esa transición no prueba una interrupción mientras el episodio aún estaba pendiente.

Tras abrirse una puerta física del fixture desechable (nueve cambios de bloques, una vez terminada la ventana de observación), el aldeano salió del agua naturalmente; el episodio se reinició a `gameTime=3754`. Reingresó a otro episodio limpio a `gameTime=3762` y volvió a salir a `gameTime=3782`. No se observó muerte fatal; no había un registrador dedicado a cada evento de daño.

La cobertura de prioridades activas fue cero para combate, equipamiento, marcha y `GuardTerrainRecovery`. Se registró rechazo de planificación de recuperación de terreno, pero esa prioridad no llegó a ejecutarse. Por eso, la parte de preservación durante esas interrupciones queda pendiente y el veredicto global sigue siendo **PARTIAL**.

### Integridad y evidencia

- Harness no modificó producción ni pruebas versionadas. Las únicas modificaciones versionadas de este cierre son este informe y `docs/CONTINUAR.md`.
- Se restauraron las fuentes instrumentadas; el checkout aislado quedó limpio en el HEAD probado. El cambio local preexistente de `AggressiveVexSpawnProfile.java` se conservó con SHA-256 `5B2DA61C87C3BF45A639857AAA73D994078A06383FF12404BEF40E8993046E7B`.
- Los tres servidores cerraron normalmente; no quedaron procesos/listeners del laboratorio. Se liberaron los tickets de entidad y de preparación de `retry03` (0 restantes de cada tipo). Se restauró la configuración aislada del servidor; `eula=true` permanece solo en la carpeta aislada del laboratorio.
- No se crearon commits ni se hizo push. Los mundos desechables y los logs permanecen en el directorio del RUN.
- Manifiesto: `build/water-escape-lab/waterescape-n5-lifecyclefix-20261130-6b45d3c9/final-manifest.json`.
- Evidencia runtime principal: `build/water-escape-lab/waterescape-n5-lifecyclefix-20261130-6b45d3c9/runtime/game/build/water-escape-lab/waterescape-n5-lifecyclefix-20261130-6b45d3c9/fixture-03/tick-trace-events.jsonl`, `tick-trace-candidate-audit.tsv` y `build/water-escape-lab/waterescape-n5-lifecyclefix-20261130-6b45d3c9/runtime/server-gradle-fixture03.log`.

## Estado de implementación antes de la validación

Implementación publicada; el resultado final del Harness aparece arriba.

- Rama: `feature/autonomous-village`
- Base inspeccionada: `4ab2d43b44de41b7a5eaf6d6b6a4cf2e4d17fe4e`
- HEAD de implementación: `00450e3a42bf3d017260486673f3fe1c3f101ba0`
- Repositorio: `chipoodle/DevilRpg`
- Al preparar la solicitud de validación, todavía no se habían ejecutado Gradle, tests, lint ni Minecraft runtime.

## Evidencia de origen

RUN `waterescape-n5-ticketretention-20261129-14f6c2be` demostró que los tickets mantenían los chunks en ENTITY_TICKING y que el Goal/controlador recibían ticks. El Goal terminó por `VillagerGuardGoal.stuckTicks >= STUCK_LIMIT (200)`, no por `WaterEscapeController.stuckTicks`. El ciclo `stop()` + `start()` llamaba `cancel()` y borraba el episodio, presupuesto, cooldown y orillas intentadas. El aldeano murió ahogado antes del tercer intento programado; el reporte no demuestra que preservar el episodio hubiera evitado esa muerte.

## Cambios publicados

1. `WaterEscapeController.pause()` suspende la navegación de escape y descarta el destino activo, pero conserva el episodio, presupuesto consumido, cooldown, orillas intentadas, estado de agotamiento y tiempo de permanencia en agua.
2. `VillagerGuardGoal.start()`, `stop()` y las ramas de prioridad (combate, equipamiento, marcha y recuperación de terreno) usan pausa en vez de reiniciar el episodio.
3. `canContinueToUse()` mantiene el Goal activo cuando el aldeano sigue en agua y el episodio sigue pendiente, antes de aplicar el límite general de atasco y el turno de descanso. La protección termina al salir del agua, agotar el presupuesto o dejar de ser un guardia adulto activo/no durmiente.
4. La autoridad de movimiento no cambia: el escape sigue delegando en `VillageManager.caminarHacia` / Brain WALK_TARGET. La recuperación de terreno no comparte control con el escape.
5. Se expuso y probó la política de retención del Goal para los casos: sin episodio, sin agua, episodio pendiente en agua y presupuesto agotado.

No se cambiaron radios, cooldowns, presupuesto máximo, selección/validación de orillas, física, reglas de protección ni criterios A2/C4.

## Protocolo solicitado al Harness

Harness debe sincronizar de forma segura y probar exactamente `00450e3a42bf3d017260486673f3fe1c3f101ba0`.

### Gate estático

- `compileJava`
- `compileTestJava`
- `test`
- `policyTest`
- lint estricto
- `git diff --check`

Registrar comandos, exit codes y SHA. No marcar PASS por pruebas añadidas que no se ejecutaron.

### Runtime focalizado

Usar mundo NUEVO desechable, sin tocar mundos originales ni RUN 5. Preparar una piscina somera físicamente sostenible: el guardia permanece en agua (para mantener el episodio) pero con la cabeza fuera del agua; el radio de agua debe impedir encontrar una orilla válida dentro del radio de búsqueda. No manipular salud, posición, Brain, WALK_TARGET, presupuesto ni contadores.

Capturar:
- ticks reales de entidad, Goal y controlador;
- intentos 1–4 y sus tiempos/cooldowns;
- presupuesto y orillas intentadas antes/después de una interrupción real del Goal;
- evidencia de que `start/stop` o una prioridad temporal no reinicia el presupuesto;
- ausencia de solicitudes de navegación de Water Escape durante combate/equipamiento/marcha/GuardTerrainRecovery;
- que el Goal no se corta en `stuckTicks=200` mientras el episodio está pendiente;
- agotamiento en el cuarto intento y ausencia de quinto intento tras reinicio temporal;
- salida real del agua y nuevo episodio limpio al volver a entrar;
- supervivencia física del aldeano y motivo de cualquier muerte.

La muerte del RUN 5 no debe reproducirse mediante un fixture que obligue a ahogarse. Si no se puede crear un fixture válido, informar BLOCKED y no simular resultados. El escenario no prueba que la corrección por sí sola resuelva el problema general de ahogamiento.

### Restricciones

- Harness no modifica producción ni tests versionados, no crea commits ni hace push.
- No tocar mundos originales ni artefactos históricos.
- No usar teleport, setHealth, edición de Brain/WALK_TARGET, edición de contadores ni tickets persistentes en mundo original.
- No debilitar validación de orillas, protección, soporte, colisiones, A2 o C4.
- EULA: aplica la autorización permanente ya registrada para servidores desechables de laboratorio DevilRpg; no volver a solicitar aceptación para RUN_ID equivalente.

## Revisión inicial (antes de la ejecución Harness)

- Código revisado en GitHub: sí.
- Cambios publicados: sí, HEAD `00450e3a42bf3d017260486673f3fe1c3f101ba0`.
- Compilación/tests/lint: NOT RUN.
- Runtime: NOT RUN.
- A2/C4: no modificados.
- Próximo responsable: Harness valida este SHA y entrega reporte con evidencia.

## Cierre técnico N5 Lifecycle — Codex (30-nov-2026)

### Resultado de este cierre

El estado de N5 Lifecycle continúa **PARTIAL**. Quedó añadida y ejecutada cobertura headless del ciclo real de `WaterEscapeController` y de la política de continuación del guardia; no se observó un defecto nuevo de producción que justificara cambiar el presupuesto, cooldown, búsqueda, movimiento o estado del episodio. Las pruebas de política no se cuentan como integración Minecraft ni como PASS runtime.

La evidencia runtime anterior de Harness sigue siendo válida: cuatro intentos sin orilla, agotamiento `4/4`, ausencia de quinto intento, retención por encima de `stuckTicks=200`, salida natural y reingreso limpio. Esa corrida no observó combate, equipamiento, marcha ni un plan de `GuardTerrainRecovery` aceptado/activo. Este cierre no repitió el runtime porque esos escenarios necesitan una integración de prioridad distinta a la máquina del controlador ya cubierta.

### Cambios técnicos

- `WaterEscapeController.tick(ServerLevel, ...)` delega ahora la máquina de episodio a `tickEpisode(...)`; la entrada de producción y la prueba usan el mismo código. Solo se sustituyen reloj, estado físico, predicados del terreno y callbacks de movimiento. `episodeSnapshot()` permite comprobar el estado completo desde la prueba del paquete.
- `GuardWaterEscapePolicy.shouldKeepOwnerActive(...)` contiene exactamente la condición de episodio pendiente + agua + guardia + adulto + despierto. `VillagerGuardGoal.canContinueToUse()` llama esa política; no cambió el resultado de ninguna condición.
- `WaterEscapeControllerTest` ejercita selección y pausa activa, cooldown, nueva orilla sin repetición, pausa durante episodio inactivo tras fallar una reselección, agotamiento sin quinto intento, `cancel()` en estado activo y agotado, y salida/reingreso. Resultado: **103 aserciones PASS**.
- `GuardWaterEscapePolicyTest` cubre los siete casos del Goal: guardia adulto despierto con episodio pendiente, sin episodio, fuera del agua, agotado, bebé, no guardia y durmiendo. Resultado: **7 aserciones PASS**.
- No se cambió `GuardTerrainRecovery`; sus condiciones de plan, aceptación, colocación, navegación y finalización siguen requiriendo la validación runtime que no ocurrió.

No se modificó `escapeStartedAt`. El log de llegada está condicionado a `active` en la rama de salida del agua. `pause()` pone `active=false`; una selección posterior fija `escapeStartedAt=now` antes de activar la nueva orilla. El tiempo pausado no puede entrar en la duración de llegada. La prueba confirma que una reanudación nueva guarda el tick de su propia selección.

### Auditoría de prioridades y movimiento (inspección de código)

- **Combate:** el goal descubre/retiene `enemigo`; la rama pausa Water Escape antes de `pelear(level)` (`VillagerGuardGoal.java`, líneas 434–449). La rutina de combate entrega o detiene WALK_TARGET mediante `VillageManager.caminarHacia`/`parar`.
- **Equipamiento y marcha:** sus ramas pausan en la decisión de movimiento (`VillagerGuardGoal.java`, líneas 527–540); el mismo goal escribe el destino estratégico más adelante en el tick o detiene movimiento al llegar. Al terminar la prioridad, la siguiente entrada al controlador vuelve a seleccionar bajo su cooldown y orillas intentadas.
- **Recuperación de terreno:** el goal pausa antes de `GuardTerrainRecovery.tick` (`VillagerGuardGoal.java`, líneas 530–540). La recuperación no tiene un `Navigation` ni un escritor concurrente de Brain; pide desplazamiento por `VillageManager.caminarHacia` (ver `GuardTerrainRecovery.java`). Su plan aceptado, construcción y finalización no están probados por esta sesión.
- **Propiedad de navegación:** el controlador de agua solo invoca el callback del propietario; para guardias es `VillageManager.caminarHacia(villager, shore, ...)` (`VillagerGuardGoal.java`, línea 539). `start()` pausa y repone el destino estratégico; `stop()` pausa y termina en `VillageManager.parar`, que borra WALK_TARGET y detiene navegación. Una reanudación busca una nueva orilla; no restaura el destino táctico anterior.
- **Ciclo del Goal:** `canUse()` filtra guardias bebés/no guardias y calcula destino; `start()` pausa antes de reafirmar ese destino; `canContinueToUse()` consulta primero la política del episodio; `tick()` resuelve combate y prioridades antes del escape; `stop()` pausa y limpia el movimiento. Esta secuencia se inspeccionó en fuente; los escenarios de prioridad siguen NOT_RUN en runtime.

`pause()` no conoce ni borra por sí mismo la memoria del Brain porque Water Escape no posee navegación. La ausencia de una orden antigua que compita se sostiene en los call sites del Goal, que sustituyen o paran el destino en la misma transición; esta garantía de integración queda pendiente de observación runtime para combate, equipo, marcha y terreno.

### Validaciones ejecutadas en este checkout

| Comando | Resultado |
|---|---|
| `.\gradlew.bat compileJava compileTestJava test --console=plain` | PASS, exit code 0; incluye `policyTest`, food integration/NBT, skill capability y village persistence |
| `.\gradlew.bat policyTest --console=plain` | PASS, exit code 0; `WATER_ESCAPE_CONTROLLER_TEST` 103, `GUARD_WATER_ESCAPE_POLICY_TEST` 7 |
| `python tools\lint_aldea.py --strict` | PASS, exit code 0 |
| `git diff --check` | PASS, exit code 0 luego de actualizar esta documentación |

La primera ejecución de `policyTest` descubrió que la fixture saltaba ticks necesarios para alcanzar el umbral de inactividad. Se corrigió la fixture (sin tocar producción) y se volvió a ejecutar `test` y después `policyTest`; ambas ejecuciones finales terminaron con código 0.

### Integridad, SHA y pendientes

- Rama: `feature/autonomous-village`.
- HEAD inicial y final: `da6d91f3ba90b2e864e927a6a23df6f296c48862`.
- No se creó commit ni se hizo push. No se cambió de rama ni se ejecutaron reset/clean/stash.
- Se preservó el cambio previo de `AggressiveVexSpawnProfile.java`; su SHA-256 sigue siendo `5B2DA61C87C3BF45A639857AAA73D994078A06383FF12404BEF40E8993046E7B`. Se mantuvieron y ampliaron de forma aditiva las modificaciones preexistentes de `docs/CONTINUAR.md` y este informe.
- **Runtime pendiente:** interrupciones activas por combate, equipamiento, marcha y recuperación de terreno aceptada/construida/navegada/finalizada; observar WALK_TARGET a través de cada transición. La cuestión de ahogamiento del RUN 5 tampoco se resuelve por inferencia. El adaptador runtime de zombie no se ejecutó en esta sesión.
- No declarar N5 Lifecycle global PASS hasta aportar esa evidencia runtime.

---

# CAMPAÑA FINAL DE PRIORIDADES RUNTIME (01-dic-2026)

## Método y aislamiento

- RUN_ID: `waterescape-n5-priority-20261201-7f3a1c9e`. Evidencia en `build/water-escape-lab/waterescape-n5-priority-20261201-7f3a1c9e/` (`evidence/` conserva cada corrida, incluidas las fallidas).
- Servidor dedicado NeoForge desechable por escenario (`-Pa2nGameDirectory=build/water-escape-lab/<run>/game`, `level-type=minecraft:flat`, `online-mode=false`, `spawn-monsters=false`, `max-tick-time=-1`). El mundo se borra entre corridas; nunca se tocaron mundos originales ni `run/saves`.
- Sondas `@EventBusSubscriber` inyectadas solo en la compilación mediante `runtime/init.gradle` (`-I`), desde directorios bajo `build/` (ignorados por git). No se modificó ningún archivo versionado para instrumentar; la producción se ejecutó tal cual.
- Observación: estado del `GoalSelector`, campos privados del goal y del `WaterEscapeController` por reflexión **de solo lectura** (`tracking/active/exhausted/attempts/nextAttemptAt/attemptedShores/lastX`), `WALK_TARGET` del Brain, inventario del guardia, cofres del almacén, y diff de bloques. La sonda nunca escribe Brain, prioridades, contadores ni salud/posición de la entidad.
- El combate y la amenaza se introducen con `EntityType.ZOMBIE.create` + `addFreshEntity` (creación de entidad del mundo, NoAI para estabilidad). El equipamiento usa el contenedor real del almacén con `VillageStorage.guardar`. La recuperación de terreno es la decisión de producción: la sonda solo construye el terreno del fixture.

## A — Interrupción por combate: **PASS**

`server-combat-v2.log`, `evidence/combat-v2-PASS.jsonl`, `evidence/combat-v2-summary.json`.

- Guardia adulto espadachín en una cuenca de agua sellada (radio 20, muro de 3 bloques, foso de agua hasta radio 40 para que ninguna orilla seca entre en la búsqueda de 16 bloques).
- `gameTime=735`: primer intento de Water Escape (`NO_SAFE_SHORE_FOUND`, `attempts=1/4`, `nextAttemptAt=935`), con `tracking=true` y `active=false`.
- `gameTime=735–741`: se crea un zombi real a 3 bloques del guardia; el escaneo de 10 ticks lo adquiere → `COMBAT_TAKEOVER` con `attempts=1`, `tracking=true`, `walkTarget=7,-61,19` (la celda del zombi, autoridad de combate).
- Durante 210 ticks de combate: **cero** intentos de Water Escape; el goal siguió en ejecución (`GOAL_START`/`GOAL_STOP`: sin paradas) y `lastX=NaN` con `tracking=true` demuestra que se llamó `pause()` (destino táctico descartado, episodio conservado).
- `gameTime=951`: el zombi muere (combate termina por sí solo). `gameTime=987`: intento 2 (`attempts=2`), 1187: intento 3, 1387: intento 4 con agotamiento natural. **`episodeResets=0`**: el presupuesto continuó 1→2→3→4 en el mismo episodio; ni `start/stop` ni el combate reiniciaron nada.
- `WALK_TARGET` observado en las cuatro fases (post, escape, interrupción, reanudación); no hubo dos autoridades escribiendo a la vez.

## B — Interrupción por equipamiento: ver "Defectos" (parcial)

`evidence/equipment-v1-*` (defecto 1), `equipment-v2-*` (defecto 2), `server-equipment-v3.log` (tras ambos arreglos).

- Secuencia montada: cuenca sellada + almacén real construido con los cofres exactos de `VillageStorage`, guardia espadachín sin equipo, episodio de agua pendiente (`attempts=1`), y depósito del equipo real con `VillageStorage.guardar` (espada, escudo y 4 piezas de hierro) después del primer intento.
- v1 (código original): `equipando` **nunca** pasó a `true` pese a `sinEquipo=true`, `hayEquipoEnAlmacen=true`, `equipado=false` y 6 objetos en el cofre. Diagnóstico: `ultimoViajeAlAlmacen=-9223372036854775808`, `gameTimeMinusUltimo=-9223372036854773745`, `longMinOverflow=true`. → **Defecto 1** (desbordamiento del centinela).
- v2 (tras corregir el desbordamiento): `EQUIPMENT_TAKEOVER` sí, `water_escape_paused_during_equipment=true` (episodio conservado, `lastX=NaN`), pero el viaje terminó **en el mismo tick** sin equipo (`warehouseGearAfterEquipment=6`, `guardEquipped=false`): el sello `ultimoViajeAlAlmacen` se refrescaba mientras viajaba, así que al tick siguiente el propio viaje se veía "reciente". → **Defecto 2**.
- Correcciones mínimas aplicadas en `VillagerGuardGoal` (ver sección Defectos) y validación estática en verde.
- v3 (ambos arreglos): `EQUIPMENT_TAKEOVER` a 1221 con `attempts=1`, `tracking=true` y `WALK_TARGET=-14,-60,6` (punto de apoyo real del almacén); `water_paused_during_equipment=true`; `EQUIPMENT_COMPLETED` a 1993 con **6/6 objetos consumidos** (`warehouseGearAfterEquipment=0`) y `guardEquipped=true`; el episodio siguió pendiente y sin `GOAL_STOP` ni reinicios (`episodeResets=0`). **B se acepta como PASS de coordinación** sobre la evidencia de producción, con una salvedad de instrumentación que hay que leer: el veredicto *almacenado* de la sonda es `PARTIAL` porque su comprobación `warehouse_items_consumed` compara contra el contador previo al depósito (0) en vez de contra los 6 depositados; el propio `EQUIPMENT_COMPLETED` registra `gearInWarehouse=0`, los seis huecos equipados y el log de producción tiene las seis líneas `se equipo con`. Además, el agua no emitió un intento nuevo en los 500 ticks posteriores porque el gate de inactividad no se abrió (el guardia seguía nadando en la cuenca sellada); no hubo reinicio de presupuesto ni de episodio.

## C — Interrupción por marcha: **PASS**

`evidence/server-march.log`, `evidence/march-v1-PASS.jsonl`, `evidence/march-v1-summary.json` (482 ticks).

- Fixture real: `VillageManager.preGenerate(level, 0, (2048,-60,2048))` creó aldea, almacén y 4 guardias fundadores; `LairManager.preGenerate` registró el núcleo en `(2058,-60,2162)`; el mod alistó por sí mismo 3 sobrantes (`[Village] ... se alista en la guardia como espadachin|arquero`) hasta la formación `[Milicia] 5 espadachin(es) y 4 arquero(s) ... DE VERDAD: 9`.
- Guardia del fixture en una cuenca de agua sellada a ~100 bloques del centro, con episodio pendiente: `[GuardWaterEscape] ... no safe shore found attempt=1/4`.
- `gameTime=201`: `[Village] Aldea 0: la milicia marcha contra la guarida en BlockPos{x=2058, y=-60, z=2162} (5 espadachines, 4 arqueros)` → `MARCH_TAKEOVER` (202) con `marchando=true`, `tracking=true`; `MARCH_PAUSE_SIGNATURE` (203, `lastX=NaN`); los intentos de agua quedaron congelados (`attemptsFrozenDuringHold=true`, `attemptDuringMarch=false`) y el goal siguió en ejecución.
- `gameTime=464`: `[Village] Aldea 0: la milicia vuelve (guarida limpia)` tras limpiar el núcleo → `MARCH_ENDED`.
- `gameTime=482` (traza `WATER_RESUMED_AFTER_MARCH`; el primer `selected shore=2048,-60,1980 attempt=2/4` aparece en el log a las 19:46:01): **el escape se reanudó en el mismo episodio** con el presupuesto conservado (1→2, `sameEpisode=true`).
- Salvedad registrada honestamente (`destino_points_to_lair_core=FAIL`): como el guardia estaba `sinEquipo=true` al iniciar la marcha, el destino estratégico no se sustituyó por el núcleo (la rama sólo redirige `marchando && !sinEquipo && !equipando`); la pausa del agua es incondicional al estar `marchando` y sí se observó. No se alteró el resultado.

## D — Terrain Recovery con plan aceptado: **PASS (defecto corregido y reproducido el ciclo completo)**

Evidencia: `server-terrain-fix5.log`, `evidence/terrain-v5-PASS.jsonl`, `evidence/terrain-v5-summary.json` (649 ticks); corridas previas conservadas en `evidence/terrain-v1..v4-*`.

### Causa raíz (verificada en fuente y en runtime)

- El fixture es una cuenca sellada con un **banco real de 3 bloques** al norte. El guardia nada hasta él y queda **genuinamente atascado**: `stuckTicks=60`, `brainMatches=true`, `naturalRouteReachable=false`, episodio de agua pendiente (`attempts=1`). Un banco de 2 bloques no sirve como fixture porque el escape de agua lo acaba trepando: en `server-terrain-fix2.log` el controlador encadenó decenas de intentos y reinició el episodio en repetidas ocasiones (la sonda de esa corrida no conservó el contador exacto, así que aquí no se cita un número); 3 bloques es el caso que ningún impulso/salto resuelve.
- La rampa recta exige celdas libres en `+1` y `+2` y el soporte del rellano en `+3`, pero el guardia atascado tiene **la celda `+1` ocupada por el propio obstáculo**: toda candidata alineada muere en `PLACEMENT_COLLISION` sobre esa celda (`place=5,-61,10`).
- Las direcciones laterales tampoco salvan el caso: sólo se aceptan con `alignment > 0` estricto y el guardia ya convergió a la coordenada lateral de su destino (`targetDx ≈ 0`), así que quedan con `alignment = 0` o sus rellanos no tienen soporte natural (`invalidLandings`).
- Conclusión: el fallo no era de una celda desplazada sino del **modelo geométrico**: una escalera recta no puede empezar sobre el obstáculo.

### Corrección (mínima y geométrica)

- Nueva clase pura `TerrainRampGeometry` (paquete `entity.goal`): **rampa paralela**. Cuando la columna adyacente alineada es una pared sólida de `rise` bloques, la escalera sube **a lo largo de la pared** (columna 1 a 1 bloque, columna 2 a 2, columna 3 a 3) y el rellano es la **cornisa de la propia pared**, delante de la última columna. Cada tramo es un escalón cardinal de 1 bloque, así que la ruta de navegación es real: `origen → columna1 → columna2 → (columna3) → cornisa`.
- Sin relajar ninguna validación: sólo coloca en celdas libres de colisión y de bloque-entidad, admite agua o vacío (nunca otros fluidos), exige suelo natural a ≤4 bloques, espacio de cuerpo (celda, cabeza y cuerpo superior) y una cornisa seca, soportada y no protegida. Presupuesto: `MAX_BLOCKS=8`; en suelo llano la rampa de 3 escalones usa 1+2+3 = 6 bloques, y con suelos más profundos puede llegar hasta 8. `MAX_PARALLEL_RISE=3` porque 2 bloques son trepables por el propio escape de agua y 4 no caben en una rampa corta. La auditoría de cierre encontró que `landingValid` no comprobaba fluido en pies/cabeza (aceptaba una cornisa mojada que el ejecutor rechaza); se corrigió para que sea exactamente `esEspacioLibre` y se añadió su caso negativo.
- `GuardTerrainRecovery.plan` evalúa ahora, para cada dirección alineada y ambos lados perpendiculares, las candidatas paralelas con el mismo puntaje que las rectas, y registra `kind=STRAIGHT|PARALLEL`; el rechazo incluye `parallelCandidates`/`parallelRejected` para diagnóstico. No se tocaron colocación, navegación (`VillageManager.caminarHacia`), prioridades, Water Escape, Brain ni WALK_TARGET.

### Ciclo runtime demostrado (RUN `waterescape-n5-priority-20261201-7f3a1c9e`)

1. Guardia atascado contra el banco de 3 bloques y episodio de agua pendiente (`attempts=1`, `tracking=true`).
2. `RECOVERY_TRIGGERED` a `gameTime=483` con `plan accepted kind=PARALLEL blocks=[4,-61,9 | 3,-61,9 | 3,-60,9 | 2,-61,9 | 2,-60,9 | 2,-59,9] landing=2,-58,10`.
3. `water_escape_paused_during_recovery=true` (`lastX=NaN` con `tracking=true`) y `navigation_requested_toward_landing=true` (WALK_TARGET = `2,-58,10`).
4. Construcción real verificada bloque a bloque: `TERRAIN_BLOCKS_VERIFIED planned=6 cobblestonePlaced=6`; el log de producción muestra `placed 1/6 … 6/6` y `recovered at 2,-58,10 after 106 ticks` (el valor 92 ticks que apareció en una versión anterior de este informe pertenece a la corrida `fix4`/`terrain-v4`, cuyo veredicto fue PARTIAL; la corrida aceptada es `fix5`/`terrain-v5`).
5. El episodio de agua se cerró de forma natural al quedar el guardia en seco (`episode_closed_after_recovery_escape`) y la traza muestra al guardia caminando de vuelta hacia la aldea (`WALK_TARGET=5,-60,59`, posición subiendo por `x`). **No** se cita aquí la línea `[GuardReturn] ... returned inside village`: esa línea pertenece a la corrida `terrain-v3` (veredicto BLOCKED) y no aparece en `server-terrain-v5.log`; el cierre documental auditado lo deja dicho así.
6. Veredicto de la sonda: **PASS** con las 7 comprobaciones (`recovery_plan_accepted`, `recovery_blocks_built_match_plan`, `water_escape_paused_during_recovery`, `navigation_requested_toward_landing`, `recovery_finished_or_cancelled`, `episode_closed_after_recovery_escape`, `guard_left_the_water_by_recovery`). Sin teletransporte y sin manipular la navegación: el guardia subió por los escalones que construyó.

### Regresión de la corrección

`TerrainRampGeometryTest` (28 aserciones, clase pura con un `Grid` falso; registrada en `policyTest`): acepta bancos de 2 y 3 bloques con sus bloques y cornisa exactos, cadena de escalones cardinales de 1 bloque y presupuesto; rechaza sin pared real, pared de 1 bloque, banco de 4 (fuera de alcance), rellano sin soporte, rellano protegido, bloque-entidad, columna sólida, fluido no acuoso, techo bloqueado, columna sin suelo natural y direcciones no perpendiculares. La prueba no inyecta resultados: describe el mundo falso y verifica la geometría.

### Nota de regresión A/B/C/E

El arreglo toca sólo `GuardTerrainRecovery` y la nueva geometría; A, B, C y E no usan esa rama (en sus evidencias `terrainRecoveryActive=0`). Se repitió A como comprobación: la secuencia de intercepción se reprodujo idéntica (intento 1 en `gameTime=725`, `COMBAT_TAKEOVER` en 741 con `WALK_TARGET` en el zombi, `CONTROLLER_PAUSE_SIGNATURE`, presupuesto 1→2 en el mismo episodio en 987); la corrida no llegó a su última comprobación porque el guardia rozó el borde de la cuenca y un tick en seco reinició el episodio (artefacto de fixture ya documentado en la campaña, no un cambio de comportamiento). La aceptación de A sigue siendo `evidence/combat-v2-PASS.jsonl`.

## E — WALK_TARGET y autoridad de navegación

Observado en A (y disponible en las demás sondas): `WALK_TARGET` = celda del destino estratégico antes del escape; celda de orilla cuando el controlador tiene orilla; celda del enemigo durante el combate (el `pause()` no borra el destino de la autoridad de combate); y de nuevo el destino estratégico al reanudar. En D, `WALK_TARGET` apunta al destino de retorno con `brainMatches=true`. No se detectó una segunda autoridad escribiendo el movimiento; el controlador de agua solo emite su callback (`VillageManager.caminarHacia`).

## Defectos reproducidos y correcciones

1. **Desbordamiento del centinela de viaje al almacén** (`VillagerGuardGoal.tick`): `level.getGameTime() - Long.MIN_VALUE` desborda a negativo y `viajeReciente` es siempre `true`, por lo que el viaje de equipamiento nunca empieza. Corrección: helper puro `viajeAlAlmacenReciente(gameTime, ultimoViaje)` que trata el centinela como "sin viaje previo". Regresión: `GuardWarehouseTripPolicyTest` (6 aserciones, registrada en `policyTest`).
2. **Sello de tiempo refrescado durante el viaje**: al ponerse `ultimoViajeAlAlmacen = gameTime` al entrar en la rama, el viaje se consideraba "reciente" al tick siguiente y se abandonaba sin llegar al almacén. Corrección: el sello se escribe solo al terminar el viaje (bloque de llegada), que es lo que dice el comentario de diseño ("tras un viaje que no completa el equipo").
3. **Rampa recta imposible junto al obstáculo** (`GuardTerrainRecovery.plan`): un guardia genuinamente atascado tiene la celda `+1` ocupada por el propio obstáculo, así que ninguna escalera recta puede empezar y el plan se rechazaba para siempre. Corrección: `TerrainRampGeometry` con la rampa paralela a la pared (escalones cardinales de 1 bloque) hasta la cornisa, con las mismas validaciones de colocación, soporte, cuerpo y protección. Regresión: `TerrainRampGeometryTest` (28 aserciones).
- Ningún otro cambio de producción. No se tocaron prioridades, navegación, `pause()`, la política de continuidad, el presupuesto, ni las pruebas de 103/7 aserciones.

## Validaciones estáticas ejecutadas

| Comando | Resultado |
|---|---|
| `.\gradlew.bat --no-daemon --console plain compileJava compileTestJava test policyTest` | PASS, exit 0; `WATER_ESCAPE_CONTROLLER_TEST` 103, `GUARD_WATER_ESCAPE_POLICY_TEST` 7, `GUARD_WAREHOUSE_TRIP_POLICY_TEST` 6, `TERRAIN_RAMP_GEOMETRY_TEST` 28 |
| `python tools\lint_aldea.py --strict` | PASS |
| `git diff --check` | PASS |

## Integridad

- Rama `feature/autonomous-village`; HEAD de código bajo prueba `da6d91f3ba90b2e864e927a6a23df6f296c48862` con los arreglos locales del punto anterior. Sin commit ni push, sin reset/clean/stash.
- Cambios locales preexistentes preservados (`AggressiveVexSpawnProfile.java`, SHA-256 `5B2DA61C...64B`; docs previos ampliados de forma aditiva).
- Sondas y trazas viven en `build/` (ignorado por git); no se versionó instrumentación.
- **N5 Lifecycle global: COMPLETE** — matriz: A PASS, B PASS (coordinación + equipo real completado 6/6), C PASS (marcha real con reanudación en el mismo episodio), D PASS (plan paralelo aceptado, 6 bloques construidos, guardia recuperado y navegando a la aldea), E PASS (observado en A/B/C/D).

## Matriz de aceptación final

| Escenario | Estado | RUN_ID | Evidencia |
|---|---|---|---|
| A. Combate | **PASS** | `waterescape-n5-priority-20261201-7f3a1c9e` | `evidence/combat-v2-PASS.jsonl`, `combat-v2-summary.json`, `server-combat-v2.log`; re-comprobación en `server-combat-regression.log` |
| B. Equipamiento | **PASS** (coordinación; 2 defectos corregidos) | idem | `equipment-v1-*` (defecto 1), `equipment-v2-*` (defecto 2), `equipment-v3*.jsonl/summary.json`, `server-equipment-v3.log` |
| C. Marcha | **PASS** | idem | `march-v1-PASS.jsonl`, `march-v1-summary.json`, `server-march.log` |
| D. Terrain Recovery | **PASS** (defecto corregido) | idem | `terrain-v5-PASS.jsonl`, `terrain-v5-summary.json`, `server-terrain-fix5.log`; corridas previas en `terrain-v1..v4-*` |
| E. WALK_TARGET | **PASS** (observado en A/B/C/D) | idem | trazas y logs de A/B/C/D |

- **Corrección D:** `TerrainRampGeometry` (rampa paralela a la pared con escalones cardinales de 1 bloque hasta su cornisa) más `MAX_PARALLEL_RISE=3`; `GuardTerrainRecovery.plan` incorpora esas candidatas con el mismo puntaje y conserva todas las validaciones. Regresión pura: `TerrainRampGeometryTest` (31 aserciones tras el arreglo de auditoría). Runtime aceptado: plan `kind=PARALLEL` de 6 bloques, rellano `2,-58,10`, construcción 6/6 y `recovered at 2,-58,10 after 106 ticks` en `terrain-v5`, con el guardia volviendo hacia la aldea; la repetición posterior a la corrección de auditoría (`terrain-v6`) volvió a PASS con 6/6 bloques y recuperación en 90 ticks. Sin teletransporte ni manipulación de navegación.

---

# CIERRE AUDITADO N5 (definitivo) — 01-dic-2026

## 1. Objetivo

Cerrar N5 Water Escape Lifecycle con evidencia verificable de los cinco escenarios (A combate, B equipamiento,
C marcha, D Terrain Recovery con plan aceptado, E WALK_TARGET), auditando de forma independiente el código, las
pruebas y la documentación, y preservando el trabajo y los artefactos existentes. **Sin commit ni push.**

## 2. Estado inicial

Rama `feature/autonomous-village`, HEAD `da6d91f3ba90b2e864e927a6a23df6f296c48862`, árbol **sucio**: 11 archivos
versionados modificados y 5 nuevos (código/pruebas N5). Un cambio preexistente ajeno a N5
(`spawnprofile/AggressiveVexSpawnProfile.java`, SHA-256 `5B2DA61C87C3BF45A639857AAA73D994078A06383FF12404BEF40E8993046E7B`).
N5 había llegado a COMPLETE funcional en la sesión anterior; esta campaña es de consolidación, auditoría y cierre.

## 3. Arquitectura involucrada

`VillagerGuardGoal` (ciclo del guardia y cesión de prioridades) → `WaterEscapeController` (episodio de agua, `pause()`
conserva presupuesto/cooldown/orillas/episodio y descarta sólo el destino táctico) + `GuardWaterEscapePolicy` (gate de
continuidad) + `GuardTerrainRecovery`/`TerrainRampGeometry` (construcción de rescate) → `VillageManager.caminarHacia`
(única autoridad de movimiento, Brain/WALK_TARGET). El escape de agua nunca posee navegación: sólo emite el destino al
callback del propietario.

## 4. Diagnóstico original

- Ciclo de vida: `canContinueToUse()` cortaba el Goal en `stuckTicks>=200` con el episodio pendiente; una pausa sin
  conservar estado regalaba intentos nuevos.
- Equipamiento (B): `ultimoViajeAlAlmacen == Long.MIN_VALUE` desbordaba (`gameTime - MIN_VALUE` negativo) y
  `viajeReciente` era siempre `true`, así que el viaje al almacén nunca empezaba; después, el sello se refrescaba
  durante el viaje y lo abortaba al tick siguiente.
- Terrain Recovery (D): la rampa recta exige `+1/+2` libres y soporte del rellano en `+3`; un guardia genuinamente
  atascado tiene la celda `+1` ocupada por el obstáculo, y las direcciones laterales no están alineadas
  (`alignment > 0` estricto). Toda candidata moría en `PLACEMENT_COLLISION` sobre `place=5,-61,10`.

## 5. Correcciones implementadas (mínimas, con regresión)

1. `GuardWaterEscapePolicy` + `WaterEscapeController.pause()`/`tickEpisode` (refactor testeable) y retención del Goal.
2. `VillagerGuardGoal.viajeAlAlmacenReciente(...)`: centinela seguro (`Long.MIN_VALUE` ⇒ sin viaje previo).
3. Sello `ultimoViajeAlAlmacen` movido al **bloque de llegada** (fin de viaje), no al inicio.
4. `TerrainRampGeometry` + integración en `GuardTerrainRecovery.plan` (rampa paralela, `kind=PARALLEL`).
5. **Defecto hallado en la auditoría de cierre y corregido:** `landingValid` no comprobaba fluido en pies/cabeza, por lo
   que aceptaba una cornisa mojada que el ejecutor rechaza (`esRellanoValido` exige `esEspacioLibre` = sin colisión
   **y sin fluido**). Se igualó la validación y se añadieron tres casos negativos (pies/cabeza/soporte inundados).

## 6. TerrainRampGeometry

Geometría pura (recibe un `Grid`), sin mundo ni estado del planificador:

- **Rampa paralela** a una pared de `rise` bloques (2–3) situada en la celda alineada `+1`: columnas laterales 1..`rise`
  rellenas hasta `origin.y + k - 1` y rellano en la **cornisa de la pared** (`origin + lateral*rise + direction`,
  pies `origin.y + rise`). Cada tramo es un escalón cardinal de 1 bloque (navegable): `origen → c1 → c2 (→ c3) → cornisa`.
- Validaciones: pared real sólida y sin fluido en todas sus alturas; rellano cargado, no protegido, con soporte sólido y
  seco, pies y cabeza libres **de colisión y de fluido**; colocación sólo en celdas cargadas, no protegidas, sin
  bloque-entidad, sin colisión y con agua o vacío (nunca otros fluidos); cuerpo superior libre; suelo natural a ≤4.
- Presupuesto `MAX_BLOCKS=8` (suelo llano: 1+2+3 = 6; suelos profundos: hasta 8). `MAX_PARALLEL_RISE=3` porque 2 bloques
  los acaba trepando el propio escape de agua y 4 no caben en una rampa corta.
- Integración: `plan()` evalúa rectas y paralelas con el mismo puntaje (`alignment - blocks*0.25 - rise*0.1`, `>` estricto
  conserva la recta en empate); `parallelCandidates`/`parallelRejected` son diagnóstico; el ejecutor (1 bloque/10 ticks,
  revalidación, `setBlock` + post-check, `VillageManager.caminarHacia`) no se tocó.

## 7. Escenarios A–E (evidencia runtime)

- **A combate:** intento 1 en `gameTime=735`; zombi real a 3 bloques; `COMBAT_TAKEOVER` 741 (`attempts=1`,
  `walkTarget=7,-61,19` = celda del enemigo); 210 ticks sin intentos de agua; zombi muere 951; intentos 2/3/4 en
  987/1187/1387 en el **mismo** episodio (`episodeResets=0`) y agotamiento natural. `lastX=NaN` con `tracking=true`
  prueba `pause()`. Re-comprobación: misma secuencia, corrida de control BLOCKED por el artefacto conocido de un tick
  en seco en el borde de la cuenca.
- **B equipamiento:** arreglados los dos defectos del viaje; `EQUIPMENT_TAKEOVER` 1221 (`walkTarget=-14,-60,6`),
  agua pausada, `EQUIPMENT_COMPLETED` 1993 con `gearInWarehouse=0`, seis huecos equipados y seis líneas de producción
  `se equipo con`; episodio conservado, sin `GOAL_STOP`, `episodeResets=0`. **El veredicto almacenado de la sonda es
  PARTIAL** por un defecto de instrumentación (`warehouse_items_consumed` compara contra el contador previo al depósito
  0 en vez de 6); la aceptación se basa en la evidencia de producción.
- **C marcha:** aldea real (2048,-60,2048) + guarida (2058,-60,2162); el mod alista 9 guardias (5 espadachines/4
  arqueros); `la milicia marcha` en 201; `MARCH_TAKEOVER` 202, `MARCH_PAUSE_SIGNATURE` 203, intentos congelados;
  `la milicia vuelve (guarida limpia)` 464; `WATER_RESUMED_AFTER_MARCH` en **482** con `attemptsNow=2` y
  `sameEpisode=true`. Salvedad: el guardia estaba `sinEquipo`, así que el destino no se sustituyó por el núcleo.
- **D Terrain Recovery:** banco real de 3 bloques; `plan accepted kind=PARALLEL` (6 bloques) en `gameTime=483` con
  episodio pendiente; agua pausada y `WALK_TARGET` al rellano `2,-58,10`; `placed 1/6 … 6/6`;
  `recovered at 2,-58,10 after 106 ticks` (`terrain-v5`); episodio cerrado en seco. Tras la corrección de auditoría,
  `terrain-v6` repite PASS (6/6, recuperación en 90 ticks). No se cita `[GuardReturn] returned inside village` porque
  esa línea pertenece a `terrain-v3` (BLOCKED) y no está en `terrain-v5`.
- **E WALK_TARGET:** observado en A/B/C/D (`7,-61,19` enemigo; `-14,-60,6` almacén; `2048,-60,1980` orilla al
  reanudar la marcha; `2,-58,10` rellano de recuperación). No se observó una segunda autoridad de movimiento. **No
  existe un artefacto dedicado a E**: vive embebido en las trazas de A–D.

## 8. Matriz de aceptación

| Escenario | Estado | RUN_ID | Evidencia |
|---|---|---|---|
| A. Combate | **PASS** | `waterescape-n5-priority-20261201-7f3a1c9e` | `combat-v2-PASS.jsonl`, `combat-v2-summary.json`, `server-combat-v2.log`; control en `combat-regression*` |
| B. Equipamiento | **PASS** (coordinación; veredicto almacenado PARTIAL por instrumentación) | idem | `equipment-v1-*`, `equipment-v2-*`, `equipment-v3.jsonl`, `equipment-v3-summary.json`, `server-equipment-v3.log` |
| C. Marcha | **PASS** (una comprobación secundaria en FAIL declarado) | idem | `march-v1-PASS.jsonl`, `march-v1-summary.json`, `server-march.log` |
| D. Terrain Recovery | **PASS** | idem | `terrain-v5-PASS.jsonl`, `terrain-v5-summary.json`, `server-terrain-v5.log`; post-auditoría `terrain-v6-PASS-auditfix*` |
| E. WALK_TARGET | **PASS** (observacional, sin artefacto propio) | idem | campos `walkTarget` de las trazas A–D |

## 9. RUN_ID

Todos los escenarios: `waterescape-n5-priority-20261201-7f3a1c9e` (HEAD `da6d91f3…`). Histórico del ciclo de vida:
`waterescape-n5-lifecyclefix-20261130-6b45d3c9`.

## 10. Evidencias runtime (índice con SHA-256)

Directorio: `build/water-escape-lab/waterescape-n5-priority-20261201-7f3a1c9e/evidence/` (ignorado por git).

| Evidencia | Escenario | Bytes | SHA-256 |
|---|---|---:|---|
| `combat-v2-PASS.jsonl` | A | 45613 | `631BC5216C826CDF140DC2C225BC91D6A911778675C6663FAF56E9E2C356C4FB` |
| `combat-v2-summary.json` | A | 647 | `C206E71F669059FCD4EFE63EB33BC8747308A92CE31D403F02415D961A10D281` |
| `server-combat-v2.log` | A | 82169 | `2292B03EEB9238ADFD063E7B054B46AA07BE8C73A8444D0286A4EC024C4D4C14` |
| `equipment-v3.jsonl` | B | 97268 | `F0E9ADA778F68E713403D6D09DE6DD97A43A092CEABF6E2410B7387D0743F29B` |
| `equipment-v3-summary.json` | B | 1106 | `35E335D7496A231812F7D6A77119DEA4A4F23472A79DDDA3D5A3E0A13ED186CC` |
| `server-equipment-v3.log` | B | 81546 | `782FF342AB2901D125CA2A9A6A3E73C024D1BBB01E3D9AF056A315CBBB58BB72` |
| `march-v1-PASS.jsonl` | C | 25722 | `520FAE48BC02163D875A14BC041E0CF4B5AF44ADEB4F61D822E6E07A37F0415C` |
| `march-v1-summary.json` | C | 1699 | `9BF2DF87E7A8FA547AB2E63911FA98F1EACC4B528C596EC21C5DABEA04D4CA75` |
| `server-march.log` | C | 109807 | `61A862CD09AC9285740528F7263B1A2F768E12130605F50358915EEAE097A23B` |
| `terrain-v5-PASS.jsonl` | D | 28314 | `E8D7E47B428677E3F7344E6D14F9CFE79984E8BDEE8049076592F31B17CC8F2C` |
| `terrain-v5-summary.json` | D | 669 | `4EED6812D6D20376700A5E6BE584A01C9EF975B8982F37B1FFA38B49A0BD657A` |
| `server-terrain-v5.log` | D | 81543 | `49AE7A4A66A770B9CBBBA4472B9B9A0D7663BC3C139F67FB50086523B68632B3` |
| `terrain-v6-PASS-auditfix.jsonl` | D (post-auditoría) | 27759 | `66EE66C92A0F2EAFBACE581EF48A39623211D8F4855144A4468BC2D1B0B1B559` |
| `terrain-v6-PASS-auditfix-summary.json` | D (post-auditoría) | 669 | `1DC94FF03D2D385BD039945AE1B78D0B7E7193D1ECD234D9EC7A9927B6361E24` |
| `server-terrain-v6-auditfix.log` | D (post-auditoría) | 81765 | `254DEBBC6E79BE4EAECA62502C0500D9B36C2A60981E57A553B702AD6F83364B` |
| `combat-regression-summary.json` | A (control) | 300 | `CB130F22387566F4A2D072822886AE132F86644F2ABB8D72A7DA8172D89757D5` |

Corridas descartadas conservadas (no borrar): `combat-v1-invalid-fixture`, `equipment-v1/v2`, `terrain-v1..v4`,
`server-terrain-fix*.log`, `server-terrain-v2/v3.log`. Nota: el `summary.json` de la **raíz** del run corresponde a la
corrida de control de combate (BLOCKED) y no al veredicto del run; los veredictos aceptados son los de `evidence/`.
`server-terrain-fix2.log` es un log intermedio sin traza asociada (fixture de banco de 2 bloques).

## 11. Pruebas automatizadas

- `WaterEscapeControllerTest`: 103 aserciones (ciclo real `tickEpisode`, pausa activa/inactiva/agotada, cooldown,
  reanudación en el mismo episodio, sin quinto intento, `cancel()`, salida/reingreso).
- `GuardWaterEscapePolicyTest`: 7 aserciones (gate de continuidad).
- `GuardWarehouseTripPolicyTest`: 6 aserciones (centinela, enfriamiento y borde 2399/2400).
- `TerrainRampGeometryTest`: **31 aserciones** (bancos de 2/3 bloques, bloques y cornisa exactos, cadena de escalones,
  presupuesto, y negativos: sin pared, pared de 1, banco de 4, rellano sin soporte/protegido/**inundado**, bloque-entidad,
  columna sólida, fluido no acuoso, techo bloqueado, columna sin suelo, direcciones no perpendiculares).
  Registradas en `policyTest` (`build.gradle`).

## 12. Validaciones (ejecutadas en este cierre)

| Comando | Resultado |
|---|---|
| `.\gradlew.bat --no-daemon --console plain compileJava compileTestJava test policyTest` | **PASS** (exit 0) tras la corrección de auditoría; 103/7/6/31 aserciones |
| `python tools\lint_aldea.py --strict` | **PASS** (exit 0) |
| `git diff --check` | **PASS** (exit 0; sólo el aviso CRLF de `docs/aldea-invariantes.md`) |
| `gradlew ... runServer` escenario D (post-auditoría) | **PASS**: `plan accepted kind=PARALLEL`, `placed 6/6`, `recovered after 90 ticks`, 7/7 comprobaciones |

## 13. Archivos modificados / nuevos

- Producción: `entity/WaterEscapeController.java`, `entity/goal/VillagerGuardGoal.java`,
  `entity/goal/GuardTerrainRecovery.java`, **nuevo** `entity/goal/GuardWaterEscapePolicy.java`, **nuevo**
  `entity/goal/TerrainRampGeometry.java`.
- Pruebas: `entity/WaterEscapeControllerTest.java` (modificada), **nuevas** `GuardWaterEscapePolicyTest`,
  `GuardWarehouseTripPolicyTest`, `TerrainRampGeometryTest`; `build.gradle` (3 registros en `policyTest`).
- Documentación: este informe, `NEXT-SESSION.md`, `CONTINUAR.md` (raíz y autonomous-village), `aldea-invariantes.md` (I423).
- **Ajeno a N5 preservado:** `spawnprofile/AggressiveVexSpawnProfile.java` (SHA-256 `5B2DA61C…64B`).

## 14. Limitaciones y riesgos residuales

- La rampa cubre sólo una pared alineada de 2–3 bloques en `+1`; no mina, no sube 1 bloque (no hace falta: andaría) ni
  >3, no resuelve esquinas ni paredes desplazadas, y no revierte los bloques ya colocados (mutación permanente del
  mundo; una cancelación/timeout deja la escalera a medias).
- No hay comprobación de **entidades** en la celda de colocación (patrón preexistente; la rampa lateral amplía la
  exposición). El planner recto lee celdas de cabeza antes de comprobar `CHUNK_NOT_LOADED` (preexistente); la rampa
  paralela no añade ese riesgo.
- Equipamiento: un viaje que **nunca llega** no se sella y no tiene throttle propio (sólo el aparcado
  `esPuntoFallido`), y mientras `equipando` está activo el agua queda pausada; falta comprobarlo en un fixture con
  almacén inalcanzable.
- Las pruebas no cubren aún: cornisa inundada en producción (ahora sí en geometría), `FakeGrid.unloaded` sin usar,
  celda de colocación protegida, bloqueo en `above(2)`, over-budget, `impulses` del controlador ni el wrapper
  `tick(ServerLevel,…)`; el adaptador `gridFor` no tiene prueba.
- `TerrainRampGeometry` y `GuardTerrainRecovery` duplican constantes (`MAX_BLOCKS=8`, `MAX_SUPPORT_DEPTH=4`) y
  predicados; conviene unificarlos o añadir una prueba de conformidad (la deriva ya ocurrió una vez con el fluido).
- B: el veredicto almacenado es PARTIAL por el fallo de instrumentación descrito; no reinterpretar como fallo de
  producción. C: `destino_points_to_lair_core=FAIL` es una salvedad de comportamiento conocida (guardia sin equipo).
- A: la corrida de control posterior fue BLOCKED por el artefacto de un tick en seco en el borde de la cuenca; no es
  regresión de producción.

## 15. Estado final

**N5 Lifecycle: COMPLETE.** A, B (coordinación), C, D y E con evidencia runtime localizada; D además re-verificado
después de la corrección de auditoría. Veredictos *almacenados* para trazabilidad: A PASS, B PARTIAL (instrumentación),
C PASS (con 1 comprobación secundaria FAIL declarada), D PASS (v5) y PASS (v6), E observacional. La aceptación se emite
sobre la evidencia de producción y las comprobaciones principales, no sobre el agregado literal de la sonda.

## 16. Referencias

- Evidencias: `build/water-escape-lab/waterescape-n5-priority-20261201-7f3a1c9e/evidence/` (índice arriba).
- Logs de validación estática: `build/water-escape-lab/waterescape-n5-priority-20261201-7f3a1c9e/*.log`.
- Sondas (ignoradas por git): `build/water-escape-lab/<run>/runtime/probe-src*`; inyección de compilación:
  `build/water-escape-lab/<run>/runtime/init.gradle`.
- Historial del ciclo de vida: `build/water-escape-lab/waterescape-n5-lifecyclefix-20261130-6b45d3c9/`.
