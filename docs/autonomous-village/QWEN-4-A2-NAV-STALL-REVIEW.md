# Qwen 4 — revisión independiente del atasco A2N

**Estado:** revisión parcial recibida; hipótesis de melee identificada; runtime aún no ejecutado con la nueva instrumentación.\
**Fecha:** 08-dic-2026.\
**Modelo:** `unsloth/Qwen4-35B-A3B-GGUF`, vía AegisDesk.\
**Rama observada:** `fix/nav-planner-resumable-zombies`.\
**HEAD observado al iniciar esta revisión:** `253a0839355035347661a5baa54083e3ef2ddae0`.

> Alcance honesto: Qwen recibió fragmentos concretos de `NavExecutor`, `AggressiveZombieEntity`, `NavCombatIntentPolicy` y del escritor TSV, además del resumen cuantitativo de la corrida. No tuvo acceso autónomo al workspace, ni recibió el archivo completo de traza. Por eso este documento registra una revisión independiente de fragmentos, no afirma que Qwen haya auditado todo el repositorio.

## Resumen ejecutivo

La nueva pista prioritaria es el modo de pausa de combate `meleeHoldDiagnostico`. `NavExecutor.tick()` hace un retorno temprano cuando la bandera está activa: detiene `PathNavigation`, no llama a `traverse()` y no incrementa `tickCalls`. El estado de navegación no se cambia en esa rama, por lo que puede seguir apareciendo `TRAVERSING` aunque el mob esté quieto.

Qwen confirmó que este latch puede producir inmovilidad persistente si no se ejecuta `releaseMeleeHold()`. Al contrastarlo con el goal completo, la conclusión debe matizarse: el hold es un comportamiento intencional mientras el objetivo de combate siga vivo/en rango y el goal siga activo. El goal también libera el hold al salir de melee y en `stop()`. Por tanto:

- **Confirmado:** existe una ruta de código que pausa el ejecutor y conserva su estado previo.
- **Probable como explicación que debe medirse:** algunos o todos los atacantes pueden estar retenidos por melee contra sus objetivos.
- **No demostrado:** que el hold estuviera activo en la corrida `nav-siege-metrics-20261208i`, ni que explique a los ocho atacantes.

## Hechos verificados en código

### 1. Pausa de melee del ejecutor

Archivo: `src/main/java/com/chipoodle/devilrpg/entity/nav/NavExecutor.java`

- `tick()`, alrededor de la línea 4402, comprueba primero `meleeHoldDiagnostico`.
- Si es true, ejecuta `mob.getNavigation().stop()` y retorna antes de incrementar `tickCalls`, actualizar `lastTickAt`, procesar el objetivo o despachar el estado `TRAVERSING`.
- `holdForMelee()`, alrededor de la línea 3556, activa la bandera, borra `route`, pone `routeIndex=0`, limpia `plannedFrom`, reinicia `ticksSinAvance` y detiene la navegación vanilla.
- `releaseMeleeHold()`, alrededor de la línea 3568, desactiva la bandera y fuerza `nextPlanAt=0`.
- `diag()`, alrededor de la línea 385, incluye `ticks` y `lastTickT`, pero no incluye el valor de `meleeHoldDiagnostico`. La traza debía registrar esa bandera por separado.

Esto explica por qué una muestra de estado `TRAVERSING` no basta para concluir que el ejecutor está intentando recorrer una ruta: el retorno temprano conserva el estado anterior.

### 2. Condiciones y liberación del goal de combate

Archivo: `src/main/java/com/chipoodle/devilrpg/entity/AggressiveZombieEntity.java`

- `PursueTargetGoal` comienza alrededor de la línea 4303.
- Su `canContinueToUse()` delega en `canUse()`.
- En contexto de asedio, `canUse()` requiere objetivo vivo y `AdvanceUnderFirePolicy.shouldPursue(true, distanceSqr)`.
- `start()` libera cualquier hold anterior.
- `stop()` también llama a `releaseMeleeHold()` y limpia el objetivo táctico.
- En `tick()`, si el objetivo está en rango de melee, el goal llama `holdForMelee()` al entrar en ese estado y retorna para atacar. Si sale de melee, llama `releaseMeleeHold()`.
- El goal se registra con prioridad 4 y flags MOVE/LOOK. `MoveToVillageCenterGoal` tiene prioridad 7 y también usa MOVE/LOOK; la persecución tiene prioridad superior. `EscapeWaterGoal` y `FloatGoal` tienen prioridad 1.

Archivo: `src/main/java/com/chipoodle/devilrpg/entity/nav/NavCombatIntentPolicy.java`

- `MELEE_RANGE_SQR=4.0`; `holdInMelee(d)` devuelve true para distancia cuadrada <= 4 (hasta 2 bloques euclidianos).

Archivo: `src/main/java/com/chipoodle/devilrpg/entity/nav/AdvanceUnderFirePolicy.java`

- `COMBAT_LEASH_SQR=36.0`; en contexto de asedio el goal puede continuar persiguiendo mientras el objetivo siga dentro de ese leash (hasta 6 bloques).
- Así, el hold puede permanecer activo mientras el objetivo permanezca en rango de melee. Eso es intencional para atacar en sitio, no prueba por sí mismo un bug.
- Si el objetivo muere, sale del leash o el goal es interrumpido por otro goal, las rutas normales de `canContinueToUse()/stop()` deberían liberar el hold. Hace falta observar el estado en runtime para saber si ocurre.

### 3. Orden en la entidad

Archivo: `src/main/java/com/chipoodle/devilrpg/entity/AggressiveZombieEntity.java`

- `aiStep()`, alrededor de la línea 2862, invoca `navExecutor.tick()` antes de `super.aiStep()`.
- El código del goal de combate se ejecuta dentro del ciclo vanilla gestionado por la superclase/selector; el fragmento local por sí solo no demuestra todo el orden interno de Minecraft/NeoForge.
- Consecuencia local verificable: el ejecutor puede observar en el siguiente `aiStep` una bandera que el goal haya activado en el ciclo anterior.

### 4. Evidencia histórica de la corrida

La corrida exploratoria `nav-siege-metrics-20261208i` tuvo ocho atacantes. Todos mostraron desplazamiento al inicio; el último movimiento registrado ocurrió alrededor de raid ticks 280–293. Después hubo 907–920 snapshots sin desplazamiento por atacante. Siete conservaron `TRAVERSING` y uno `PLANNING`. Los últimos eventos de navegación por UUID aparecen alrededor del tick 300.

La traza original no tenía `meleeHold`, `aiStep` directo, contador de entidad, `effectiveAi`, `noAi`, objetivo y distancia correlacionados ni estado de navegación vanilla. No permite atribuir la inmovilidad a melee, a entity ticking o al ejecutor.

## Revisión de Qwen

Qwen recibió el flujo real de `tick()/holdForMelee()/releaseMeleeHold()` y el fragmento de `PursueTargetGoal.tick()`. Su respuesta identificó correctamente que:

1. el hold es un latch persistente dentro de `NavExecutor.tick()`;
2. el retorno temprano impide procesar la planificación/travesía y deja de incrementar `tickCalls`;
3. la liberación depende de que el goal llegue a su rama de salida o se detenga;
4. sin una señal explícita del hold, el diagnóstico puede confundir una pausa de combate con una ruta estancada.

La revisión también advirtió que no debía afirmarse una causa raíz sin conocer las condiciones de liberación. Al revisar el goal completo, se confirma que sí hay rutas explícitas de liberación (`start()`, `stop()` y rama fuera de melee). Por eso la hipótesis queda como **plausible, no confirmada**, y debe correlacionarse con el objetivo vivo y su distancia.

Qwen también comprobó el esquema del nuevo TSV: 18 columnas en el encabezado y 18 valores por fila, con orden coincidente en el fragmento revisado.

## Defecto encontrado y corregido en la instrumentación TSV

En la versión previa de `A2NavHarness.java` los literales Java tenían escapes duplicados:

- El encabezado y las filas emitían los caracteres literales backslash+t / backslash+n en lugar de separadores y saltos de línea reales.
- `replace('\\\\t', ' ')` era un literal de carácter Java inválido por contener más de un carácter.

Se corrigieron los escapes a `\t` / `\n` en strings Java y `'\t'` en el char literal. El encabezado y la fila se verificaron por lectura posterior del archivo. La instrumentación fue ampliada para incluir hold y distancia al objetivo.

**Actualización de validación (08-dic-2026):** `gradle test --console=plain` PASS en job `a9d6495b-ad7d-4d09-9e49-64159c473474` (exit 0, 10m15s), aunque el build normal excluía `debug/**`. Después, `gradle ... -Pa2nDiagnostics=true ... runServer` compiló explícitamente `A2NavHarness.java` y sus 18 columnas TSV (`compileJava` PASS), y Minecraft arrancó sobre GameDir aislado. La corrida se cerró ordenadamente pero el fixture devolvió INVALIDO porque faltó `-Pa2nMaintenanceHook=true` (`A2 maintenance hook disabled`), antes de `traceInit` y del spawn de atacantes. Por tanto, el código del arnés sí compiló, pero todavía no hay evidencia runtime de `ai-health.tsv` ni del hold de melee. La siguiente corrida debe usar un GameDir nuevo y habilitar explícitamente ese hook.

## Instrumentación actual

Se actualizó `A2NavHarness.java` para que `ai-health.tsv` registre 18 columnas:

`serverTick, raidTick, idx, uuid, entityTickCount, aiStepCalls, effectiveAi, noAi, alive, removed, navDone, hasPath, goToCenterActive, meleeHold, targetUuid, targetDistanceSqr, activeGoals, navDiag`.

Se añadió a `AggressiveZombieEntity` un contador diagnóstico `aiStepCallsDiagA2()`, incrementado al entrar a `aiStep()`. Es más directo que inferir ejecución de IA únicamente a partir del `tickCount` heredado.

Interpretación prevista:

| Observación | Lectura inicial |
|---|---|
| `entityTickCount` no cambia entre snapshots | entidad no está avanzando su tick; investigar chunk/entity ticking, carga y retirada |
| `entityTickCount` cambia, pero `aiStepCalls` no | la entidad avanza tick pero no entra a `aiStep`; revisar `noAi`, `effectiveAi` y gating vanilla |
| `aiStepCalls` cambia y `meleeHold=true` con distancia <= 4 | pausa de melee activa; revisar tipo/vida/UUID del objetivo y si el ataque produce daño |
| `aiStepCalls` cambia, `meleeHold=false`, y `navDiag ticks` cambia | el ejecutor está siendo invocado; investigar `traverse()`, navegación vanilla, movimiento físico y sus early returns |
| `aiStepCalls` cambia, pero `navDiag ticks` queda congelado y `meleeHold=false` | investigar excepción, retorno temprano no instrumentado o ruta de ejecución inesperada |

`effectiveAi` y `noAi` son señales auxiliares; el contador explícito de `aiStep()` aporta la prueba directa de invocación del método.

## Experimento mínimo recomendado

Antes de la campaña A2N completa, ejecutar una corrida corta en GameDir desechable, con el mismo fixture de ocho atacantes y snapshots por tick:

1. Mantener el fixture y carga de chunks idénticos a la corrida exploratoria; no usar mundos persistentes.
2. Escribir una fila por atacante en cada tick del servidor, sin muestrear únicamente a los mobs que se mueven.
3. Detectar la primera ventana de 20–40 ticks sin desplazamiento y correlacionar `entityTickCount`, `aiStepCalls`, `effectiveAi`, `noAi`, `meleeHold`, `targetUuid`, `targetDistanceSqr`, `activeGoals` y `navDiag`.
4. Si `meleeHold=true`, registrar también vida/tipo del objetivo y si su salud cambia; no modificar artificialmente el objetivo durante la medición inicial.
5. Si el contador `aiStepCalls` avanza y el hold es falso, capturar `PathNavigation.isDone()`, existencia/destino/índice del path, `deltaMovement`, `onGround`, estado/routeIndex y early-return owner de `NavExecutor.traverse()`.
6. Detener el experimento al reunir la primera ventana estable que discrimine una hipótesis; no lanzar aún la campaña larga.

## Hipótesis ordenadas

1. **Pausa de melee en varios atacantes — plausible, no demostrada.** A favor: hay una ruta explícita que detiene PathNavigation, no cambia el estado `TRAVERSING` y congela `tickCalls`. En contra/limitación: el goal libera al salir de melee o al detenerse; falta saber si los ocho objetivos estaban realmente dentro del radio.
2. **Entity/chunk ticking detenido — no demostrado.** La traza antigua solo prueba que el callback de harness seguía muestreando, no que cada entidad recibiera ticks. El nuevo contador de `aiStep()` discrimina esto.
3. **Ejecutor activo pero PathNavigation/movimiento físico estancado — no demostrado.** Requiere `aiStepCalls` y `navDiag ticks` avanzando con hold falso.
4. **Goal/harness/fixture común — no demostrado.** La sincronía de ocho atacantes sugiere buscar una causa compartida, pero no prueba scheduler, chunk loading ni target común.

## Límites y riesgos de falso positivo

- Una pausa de melee puede ser correcta si el zombi está atacando un objetivo vivo; quietud no equivale a atasco.
- `TRAVERSING` es insuficiente si un early return conserva el estado.
- `tickCount` heredado no sustituye el contador explícito de invocaciones a `aiStep()`.
- El callback `ServerTickEvent.Pre` puede seguir escribiendo snapshots aunque una entidad no reciba su propio tick.
- La instrumentación `A2NavHarness` y el TSV sí compilaron en el build diagnóstico del run `...20261208j`; sin embargo, el fixture terminó INVALIDO antes de `traceInit` porque faltó `-Pa2nMaintenanceHook=true`. El formato TSV no se ha observado en runtime y el hold de melee sigue sin medirse.
- No se ha ejecutado la campaña A2N completa. El resultado de la corrida exploratoria continúa siendo C4_FAIL; no equivale a A2 PASS.

## Conclusión

- **Confirmado:** el código puede conservar `TRAVERSING` mientras el ejecutor se mantiene en hold de melee; la bandera no está incluida dentro de `NavExecutor.diag()`.
- **Probable:** el hold de melee es una hipótesis prioritaria que merece la primera comprobación en runtime.
- **No demostrado:** que el hold explique la inmovilidad de los ocho atacantes; también siguen abiertas las hipótesis de entity ticking, navegación y fixture.

## Addendum — evidencia runtime posterior (09-dic-2026)

La primera hipótesis de esta revisión fue probada con instrumentación real y **no explica el atasco observado en la corrida anterior**:

- Run `nav-siege-liveness-20261208k`: en 9,600 snapshots, los ocho atacantes dejaron de incrementar `entityTickCount` y `aiStepCalls` alrededor del tick 296–299. En todas las muestras finales `meleeHold=false`, `noAi=false`, `effectiveAi=true`, `alive=true`. Por tanto, para este run, la causa no fue melee hold.
- La causa operativa fue el fixture headless sin jugadores: los chunks se cargaban mediante `updateChunkForced`, pero el área no mantenía entity ticking durante toda la ejecución.
- Se corrigió usando NeoForge `TicketController.forceChunk(..., ticking=true)` en 289 chunks, con controller registrado en el mod event bus y liberación al apagar.
- Run `nav-siege-liveness-20261208m`: los ocho atacantes recibieron `entityTickCount=1199` y `aiStepCalls=1199` hasta raid tick 1200; `entityTicking=true`, `serverPlayers=0`, 9,600 filas TSV, 289/289 tickets liberados.
- La liveness del arnés queda validada por los runs m y n: 289/289 tickets aceptados/liberados y entity ticking sostenido sin jugadores. El run m fue `C4_FAIL`; el run extendido n alcanzó `C4_PASS`: 4/4 guardias combatieron, 12/12 profesionales reanudaron y no hubo bajas de trabajadores.
- La navegación A2 no queda aceptada: en n, 5/8 atacantes entraron alguna vez al perímetro, 0/8 entraron dentro de la muralla y 3 murieron. La pared terminó 978/992, con 7 columnas no sólidas. IDX2/3/6 siguen en planificación alrededor de 64 bloques horizontales; IDX7/8 están 8 bloques verticales respecto a su objetivo y siguen con búsqueda global/descenso sin completar. Los umbrales A2 no están definidos en el repositorio.
- La revisión original de Qwen sigue siendo útil como análisis de la ruta de melee, pero no como explicación del runtime de k. El 08-dic se intentó una nueva auditoría con Qwen 4 (chat y análisis técnico, incluido un ping mínimo); el servidor local devolvió `LOCAL_LLM_EMPTY_RESPONSE` en todos los intentos. No se atribuye una revisión nueva ni aprobación de Qwen para los tickets o el run n.
- Run extendido `nav-siege-liveness-20261208n` completado, job `51e8f0e0-94c3-462e-b1b6-41743981364c`, Gradle exit 0, `C4_PASS`. La campaña A2N oficial continúa pendiente y su guard no se ha saltado.

**Conclusión actualizada:** el hold de melee existe y puede conservar un estado visual engañoso, pero la detención común de los ocho atacantes en k se debió a que las entidades dejaron de recibir ticks. El ticket de ticking corrigió la liveness del harness; C4 ya pasó en n. El pendiente principal ahora es la navegación de asedio hasta atravesar el muro y la aceptación A2.
