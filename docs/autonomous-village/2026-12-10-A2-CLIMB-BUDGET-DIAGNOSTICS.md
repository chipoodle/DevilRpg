# A2 · Diagnóstico focalizado de ascenso y búsqueda global

**Fecha:** 10-dic-2026  
**Rama:** `fix/nav-planner-resumable-zombies`  
**Estado:** correcciones locales en validación; A2 sigue FAIL hasta nueva campaña completa.

## Addendum posterior — run tunnel18 y correcciones de fixture/planificación

Run completo analizado: `nav-siege-tunnel18-seed9151551203303290336-20261210-01`.

- Registro 8/8; 7/8 entraron alguna vez al perímetro.
- Snapshot tick 12.000: 6 vivos, 2 muertos, 5 vivos dentro. `fin.txt` emitió C4_PASS, pero el contrato lo invalida: `supervivientes=13`, por debajo del mínimo 16.
- Auditoría del gate C4: la campaña previa `nav-siege-spawn-validated-20261210-01` emitió `C4_PASS` con `supervivientes=15` y `retiradosParaRecuperacion=2`; incumple los mínimos 16 y 4. El run tunnel18 tiene 6 retirados, pero también queda por debajo de 16 supervivientes. Ambos rótulos C4_PASS son falsos positivos por predicado incompleto del arnés.
- A2 FAIL: IDX4 era el único superviviente exterior sin progreso en la ventana final. Último movimiento tick 3.136; posición final aproximada `555,98,528`.
- IDX4 había aparecido sobre `minecraft:cherry_leaves` (la traza de vecinos A* confirma ese bloque como soporte). El arnés confundía soporte por colisión con una superficie de spawn estable. No debe considerarse una muestra válida de spawn natural ON_GROUND.
- IDX4 quedó con A* global pendiente `11.890/32.000`, slice nominal 8, frontera 1.855, al tick 11.997. El constructor de escaleras fue invocado 11.676 veces; la mayoría terminó `NO_PROGRESS`. En el último intento, ninguno de los 60 candidatos tenía apoyo válido; varios tenían el corredor de caída bloqueado. No se debe elevar el presupuesto de terreno ni permitir bloques flotantes para ocultar esta geometría.

Correcciones locales aplicadas después de ese run (todavía no validadas en runtime):

1. `A2NavHarness.superficieSpawnTransitable` ahora exige cara superior estable (`isFaceSturdy(UP)`) y excluye `BlockTags.LEAVES`; además registra el bloque de soporte. No se relajan AABB, espacio libre ni salida vecina.
2. `NavStairRetryPolicy` introduce backoff de 20 ticks tras `NO_PROGRESS`, pero reintenta inmediatamente si cambia posición/objetivo, hay escalón pendiente o está activa la cadencia. Evita escanear 60 candidatos cada tick sin progreso.
3. `AggressiveZombieEntity` registra explícitamente si la llamada actual despejó acceso; ya no deduce `ACCESS_CLEARED` a partir de un texto diagnóstico persistente. El motivo se reinicia al comenzar un escaneo real.
4. `NavPlanningTickBudget` conserva el presupuesto global de 6 ms y la rotación de hasta 17 propietarios, pero reparte la cuota disponible entre los propietarios elegibles. El techo por propietario pasa a 1,5 ms; con 8 propietarios la cuota teórica es 750 μs, y con 17 permanece en ~353 μs. No aumenta el presupuesto global de CPU.
5. `A2C4AcceptancePolicy` corrige el falso PASS histórico: ahora C4 exige al menos 16 aldeanos adultos vivos y al menos 4 atacantes retirados, además de los gates existentes. `A2C4AcceptancePolicyTest` prueba 16/4 como frontera y rechaza 15/3.

La ejecución `policyTest` (job `a2539231-e5a0-457c-8210-1debd691a11d`) fue detenida tras 8 min sin salida terminal; quedó CANCELLED y no se considera PASS. Las políticas puras nuevas sí pasaron pruebas aisladas: NavPlanningTickBudget (19), NavStairRetryPolicy (10), A2C4AcceptancePolicy (11), TunnelPlanPolicy (31) y StairBuildResult (12). La compilación de fuentes y tests está en curso en el job `784143f1-a3b1-4810-8c3b-920d379c3ff3`. Después debe hacerse un probe corto de spawn para verificar 8/8 superficies estables, seguida de una campaña A2 aislada completa. No declarar PASS hasta cumplir el contrato original.

---

## Evidencia previa que motiva esta iteración

El run `nav-siege-tunnelbudget-20261210-01` obtuvo C4 PASS y A2 FAIL. IDX8 consumió 12/12 pasos verificados de túnel y completó seis ascensos. En la siguiente cara `731,68,533` acumuló cuatro timeouts sin `CLIMB_STEP_PLACED` ni `CLIMB_STEP_MOVE`; durante el primer intervalo de 329 ticks se repitió `CORE_APPROACH_SELECTED`. La traza anterior no registró qué guarda hizo retornar `tickAscenso`.

IDX7 agotó 12/12 ascensos y quedó fuera del anillo. IDX4 agotó 8.000 expansiones globales sin ruta (`found=false`, `hitBudget=true`).

## Hallazgo de código: presupuesto compartido

- `AggressiveZombieEntity.tunelListo()` devuelve `tunelRestante > 0 && tunelEspera <= 0`.
- `NavExecutor.tickAscenso()` exige esa condición antes de ejecutar cualquier BREAK necesario para despejar el escalón.
- La acción BREAK delega en `romperNodoDeRuta()`, que descuenta el mismo `tunelRestante` después de destruir un bloque, salvo la exención estrecha y medida de la brecha del muro.
- El presupuesto de 40 bloques se documenta como límite de modificación de terreno por marcha. No debe elevarse ni duplicarse sin medir el uso real.

Esto confirma el acoplamiento entre excavación y despeje de escalones. **Todavía no confirma que IDX8 tuviera exactamente cero bloques restantes**: también puede existir espera de cadencia; la traza anterior no distingue ambas causas. No cambiar el límite de 40 ni crear un presupuesto adicional antes de obtener esa evidencia.

## Instrumentación añadida

1. `AggressiveZombieEntity.tunelBudgetDiag()`: instantánea de solo lectura de bloques restantes, espera y disponibilidad.
2. `NavExecutor` emite `CLIMB_STEP_WAIT` cada 20 ticks cuando el ascenso no puede iniciar BREAK; incluye el estado exacto del presupuesto.
3. Emite `CLIMB_STEP_LEASE_DENIED`, `CLIMB_STEP_CENTERING` y `CLIMB_STEP_BUILD_LEASE_DENIED` para distinguir los otros retornos previos a la colocación.
4. `build.gradle` acepta `-Pa2nGlobalBudget=N` y lo pasa a `devilrpg.nav.globalBudget`. El planificador mantiene su slice fijo de 8 expansiones por tick y su presupuesto compartido de 6 ms; el parámetro solo extiende el tope acumulado de búsqueda hasta el máximo permitido de 32.000.

## Decisiones y límites

- No se aumenta el presupuesto de terreno de 40.
- No se aumenta el tope de ascensos 12/12 todavía: primero hay que distinguir agotamiento del límite, falta de progreso físico y geometría inválida.
- IDX4 se volverá a medir con 32.000 expansiones máximas, manteniendo 8 expansiones por tick. Si agota también ese tope, se investigará conectividad/vecindad/heurística del grafo; no se subirá el slice por tick.
- Qwen 4 volvió a responder HTTP 400 a través de AegisDesk; no se le atribuye auditoría ni conclusión.

## Evidencia intermedia del run en curso

Run aislado: `nav-siege-climb-budget-20261210-01`.

- Registro: 8/8 atacantes, 0 fallos.
- IDX8 llegó al centro en tick 2440; en tick 4440 seguía dentro (distancia 1,30), a y=70 y con 3 ascensos verificados.
- IDX4 estaba en ARRIVED en tick 2960.
- IDX7 avanzó hasta distancia 46,91 en tick 4440, con 3 ascensos verificados y otro en curso.
- La traza muestra `CLIMB_STEP_WAIT` para IDX8 en tick 3860 con `restante=37/40` y `espera=30/40`: ese retorno fue por cadencia, no por presupuesto agotado. Por tanto, el acoplamiento existe en código, pero el agotamiento del presupuesto NO explica ese evento.
- Hubo abortos `movido pos=...` al abandonar la celda de origen antes de completar un escalón. El ejecutor reintentó desde la posición real y siguió registrando ascensos verificados; no declarar todavía que sea un bloqueo terminal.
- A tick 3140, el trace tenía 143 búsquedas globales completadas, 4 rutas globales ejecutadas y 13 pasos de túnel consumidos. No se ha visto todavía el tope de 32.000 expansiones.

Este es un muestreo intermedio; no sustituye el snapshot final de tick 12.000 ni el criterio de progreso de los últimos 1.200 ticks.

## Hallazgo adicional: el presupuesto local seguía en 900

En el mismo run `nav-siege-climb-budget-20261210-01`, IDX1 quedó en `724,64,600`, a radio 92,89, con objetivo local `724,66,590`. La traza registró dos cierres de `SIEGE_LOCAL_SEARCH_COMPLETE`:
- tick 4029: `hitBudget=true`, 900 expansiones, ruta parcial hacia `727,64,588`;
- tick 4662: `hitBudget=true`, 900 expansiones, la misma ruta parcial hacia `727,64,588`.

El run se detuvo deliberadamente en tick aproximado 5.200 para no consumir otros 6.800 ticks con ese ciclo repetido. No se declara A2 FAIL ni PASS: fue una ejecución diagnóstica interrumpida antes del tick contractual.

El parámetro `a2nGlobalBudget=32000` sí se aplicó (las trazas muestran `exp=786/32000` en la búsqueda global de IDX8), pero no alteraba el presupuesto independiente `MAX_EXPANSIONS_PER_PLAN=900` usado por `planSiegeLocalIncremental`. Se añadió a `build.gradle` el parámetro `a2nNavBudget`, que pasa a `devilrpg.nav.budget` (límite de código: 20.000). La siguiente campaña usará 20.000 expansiones locales y 32.000 globales, manteniendo el slice por tick.

## Hallazgo adicional: el arnés podía elegir una columna sin salida

El run `nav-siege-localbudget-20261210-01` se detuvo deliberadamente alrededor del tick 605. El parámetro local de 20.000 sí se aplicó (la traza muestra `exp=0/20000`), pero IDX1 inició en `728,63,600`, cayó a `728,62,600` y su A* local terminó repetidamente con `expansions=1`, `frontier=1`, `hitBudget=false`, razón `el_frente_alcanzable_se_agoto_dentro_del_radio_48`. No era falta de presupuesto: desde esa celda no existía ninguna arista vecina ejecutable.

La causa del fixture está en `A2NavHarness.prepararRaidAsaltantes`: seleccionaba la primera columna con suelo y dos bloques de holgura, pero no verificaba que hubiera una salida transitable. Eso permitía colocar un atacante sobre una columna aislada. Se añadió `tieneSalidaNavegable`, que exige un corredor horizontal de dos celdas con pies/cabeza despejados y soporte, admitiendo un desnivel de un bloque. La primera revisión aún permitía que el ORIGEN tuviera debajo un bloque no-aire pero sin soporte sólido; se corrigió para exigir también `superficieSpawnTransitable` en el origen. Se aplica tanto a la búsqueda radial como a la lateral; si una superficie no tiene soporte/salida, se sigue buscando otra cota/columna. Se registra `SPAWN NAV` con `support` y `fits` tras crear la entidad. No se fabrica plataforma ni se altera el terreno.

El run se interrumpió porque la entrada ya era inválida para medir navegación y continuar hasta 12.000 ticks no aportaba evidencia útil. No se declara A2 PASS/FAIL para esta ejecución.

## Run con spawn validado (en curso)

Run aislado: `nav-siege-spawn-validated-20261210-01`. Se ejecutó con Java 21, `-Pa2nGlobalBudget=32000`, `-Pa2nNavBudget=20000`, Phase A=3000, Phase B=12000 y RecoveryTicks=1200.

- El build de fuentes diagnósticas compiló `A2NavHarness`, `AggressiveZombieEntity` y `NavExecutor`. La suite completa terminó `BUILD SUCCESSFUL` (6m13s); `processResources` se excluyó porque el filesystem del contenedor rechaza asignar modo 777, no por error de fuente.
- Registro: 8/8, cero fallos. Los ocho registros `SPAWN NAV` reportaron `support=true`, `fits=true`, `fluidFeet=false`. Se mantuvieron columnas naturales, sin plataformas.
- A tick 2700: 7/8 habían entrado alguna vez al perímetro. A tick 3000: 3 vivos, 5 muertos, 1 dentro. A tick 5400: 3 vivos, 5 muertos, 2 dentro.
- IDX4 fue colocado en superficie natural alta (y=103, 38 bloques sobre el ancla). No avanzó al principio; el A* global siguió pendiente y creció hasta ~2.000 expansiones. El atacante obtuvo movimiento verificable en tick 2720, volvió a progresar en tick 2884 y en tick 5800; a tick 5804 estaba en (558,87,528), radial 108,84. No es un fallo de spawn ni una búsqueda con frontier vacía: el grafo está explorando, aunque la ruta es lenta y aún no llega al recinto.
- IDX7 y IDX8 están vivos y dentro en los snapshots de esta fase; IDX8 dejó de moverse desde tick 4102, pero permanece dentro. IDX7 continuó moviéndose hasta tick 5776. El atacante IDX4 permanece fuera y debe demostrar progreso dentro de la ventana final 10800–12000.
- El run aún no ha llegado al snapshot final; no emitir PASS/FAIL hasta tick 12.000 y `fin.txt`. El contrato no cambia.

## Resultado final del run spawn-validado y ampliación del límite

Run completado: `nav-siege-spawn-validated-20261210-01`, tick 12.000 más recuperación hasta 13.200.

- A2: **FAIL** por el criterio de progreso de superviviente exterior en la ventana final.
- Apariciones: 8/8 válidas (`support=true`, `fits=true`, sin líquido).
- Entraron al perímetro: 7/8.
- Snapshot tick 12.000: 2 vivos, 6 muertos, 0 desaparecidos; 1 vivo dentro del recinto.
- IDX7, superviviente dentro, registró movimiento en tick 11.298.
- IDX4, superviviente exterior, quedó en `588,76,528`, radio 72,48, sin movimiento medible desde tick 7.475. Su última acción era `DROP-EN-CURSO` hacia `585,79,528`.
- IDX4 consumió exactamente 4/4 planes y 12/12 pasos de túnel. Los 12 eventos `TUNNEL_STEP_CONSUMED` verificaron `soporte=true` y `aabb=true`. Además, colocó 10 escalones verificados. El límite de 4 planes/12 pasos agotó la continuación antes de cruzar el último tramo.
- La traza mostró `STAIR_BUILDER_RETURN outcome=NO_PROGRESS` repetido por falta de espacio de cabeza y una búsqueda global que no encontró ruta antes del tick 12.000.
- C4: **PASS**. `fin.txt`: 12/12 trabajadores vivos y reanudados, 0 bajas, 0 no resueltos, 2 atacantes retirados para recuperación, 0 fallos de instrumento. La recuperación terminó en tick 13.200.

### Cambio acotado derivado de la evidencia

Se amplió `TunnelPlanPolicy.MAX_PLANS_PER_MISSION` de 4 a 6 y el tope de pasos de 12 a 18. Cada paso abre dos bloques, por lo que el máximo teórico es 36 bloques y permanece por debajo del presupuesto compartido de 40 bloques de `AggressiveZombieEntity`. No se amplía ese presupuesto de 40, no se modifica la cadencia de 60 ticks entre planes, no se relajan las comprobaciones físicas y no se reinicia el contador con reenvíos idempotentes.

Pruebas actualizadas para comprobar la quinta y sexta activación y el límite duro de 18 pasos. Falta validar la suite y repetir A2 con este límite; el resultado anterior sigue siendo FAIL y no se sustituye por una afirmación de PASS.

## Validación pendiente

- Ejecutar `gradle test -x createMinecraftArtifacts --console=plain -Pa2nDiagnostics=true` con Java 21.
- Ejecutar una campaña raid nueva, GameDir aislado, Phase A=3000, Phase B=12000, RecoveryTicks=1200, `traceNav`, `traceGlobalSearch`, `traceStair`, y `a2nGlobalBudget=32000`.
- Analizar por UUID los eventos `CLIMB_STEP_WAIT`, `CLIMB_STEP_LEASE_DENIED`, `CLIMB_STEP_CENTERING`, `CLIMB_STEP_BUILD_LEASE_DENIED`, `CLIMB_STEP_ABORTED`, `GLOBAL_SEARCH_COMPLETE` y `GLOBAL_SEARCH_PENDING`.
- Mantener intacto el contrato `A2-ACCEPTANCE-CRITERIA.md`. C4 PASS no sustituye A2 PASS.

---

## Addendum 10-dic-2026 — campaña A2 con spawn y gates estrictos

Run `nav-siege-a2-gates-20261210-01`, job `d7b82f1c-4def-44f1-a8e9-9fa802e0df02`, Java 21, exit 0, 12000 ticks + 1200 de recuperación.

- Los 8 spawns fueron válidos: soporte estable, `fits=true`, `fluidFeet=false`, corredor de salida.
- 8/8 entraron alguna vez al perímetro; 2 estaban dentro en tick 3000. Los ocho murieron antes de tick 8400; al tick 12000 no quedó ningún atacante vivo dentro.
- Se registraron 157 eventos `A2_DAMAGE`, 13 inicios de retirada táctica y 49 golpes al núcleo. El daño observado fue de combate real, principalmente `minecraft:mob_attack` de guardias.
- IDX8 recibió impactos en ticks 6258, 6284, 6314 y 6332; su salud pasó a 1.084585 en tick 6314 y murió en tick 6332. Ya había consumido sus dos retiradas disponibles.
- `fin.txt` fue `C4_FAIL`, correctamente: 15 adultos vivos (mínimo 16), 0 atacantes retirados (mínimo 4), aunque 12/12 trabajadores siguieron vivos/reanudados, sin bajas/no resueltos, 11 asignaciones limpias y 0 fallos de instrumento.
- Esto invalida A2 y C4 en la campaña; no es una regresión del spawn ni un resultado de A2 completo no medido.

## Remediación local de combate (pendiente de runtime)

Se amplió el límite finito de retiradas de 2 a 4. Además, el trigger grupal (<95% de salud con al menos dos amenazas) ahora comparte el mismo presupuesto/cooldown con el inicio real; antes `iniciarRetirada` volvía a exigir el umbral individual de 85% y podía cancelar la decisión grupal. Se mantiene la duración 40 ticks, cooldown 160, destinos 3–7 bloques y recuperación limitada a 85%. No se debilitan guardias ni se inflan atributos. Informe: `2026-12-10-A2-COMBAT-RETREAT-REMEDIATION.md`.

Suite completa posterior al cambio: job `7c97d562-fe50-40d0-94d0-6d2f2c747522`, Java 21, en ejecución al escribir este addendum. No se declara validación hasta exit 0. Qwen 4 no estuvo disponible (`LOCAL_LLM_CONNECTION_FAILED`).
