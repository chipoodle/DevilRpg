# Reconciliación y publicación — persecución táctica reanudable

**Fecha:** 08-dic-2026  
**Repositorio:** `chipoodle/DevilRpg` · `/workspace`  
**Rama:** `fix/nav-planner-resumable-zombies`  
**Rama verificada:** `fix/nav-planner-resumable-zombies` · `origin` idéntico al cierre. Commit de implementación/fixture runtime: `19de47ec` (base original `2d152fb2`).  
**Estado:** compilación completa PASS; suite `gradle test` PASS; persecución táctica no-siege 3/3 PASS con 17 zombis; traversal 7/7 PASS (BREAK/BUILD/DROP/STEP_UP y combinaciones). Solo queda runtime de asedio como gate de regresión.

> **EULA de Minecraft — confirmación permanente del propietario (08-dic-2026):** el usuario confirma explícitamente que ya aceptó la Minecraft EULA hace tiempo. Esta aceptación se considera resuelta para futuras sesiones y no se debe volver a preguntar ni bloquear el trabajo por esa razón. Antes de iniciar un servidor desechable, comprobar que su `eula.txt` contiene `eula=true`; si falta, preparar el archivo en el GameDir desechable conforme a la aceptación ya otorgada. No modificar ni sobrescribir mundos del usuario. Esta nota registra la confirmación del propietario; no sustituye la comprobación técnica del archivo por cada GameDir. Rama WIP publicada, aún no integrada.

## Alcance y cambios locales preservados

Se revisaron los cuatro cambios locales existentes, todos pertenecientes a la misma corrección:

- `NavPlanner.java`: instrumentación usa `MinecraftServer.getTickCount()` para obtener un contador monotónico del servidor; retorna -1 si el nivel no tiene servidor.
- `NavPlanningTickBudget.java`: detecta reinicio del contador de ticks (nuevo servidor en la misma JVM) y limpia leases/owners de la época anterior.
- `NavPlanningTickBudgetTest.java`: agrega regresión para el reinicio del contador de 500 a 0 y evita conservar owners de la instancia previa.
- `2026-12-06-RESUMABLE-ZOMBIE-PURSUIT.md`: actualiza el gate estático y registra persecución no-siege 3/3 PASS y traversal 7/7 PASS; mantiene asedio como gate pendiente.

No se descartó, reescribió ni separó ninguno de estos cambios.

## Integración del fixture runtime

- `src/main/java/com/chipoodle/devilrpg/debug/TacticalPursuitRuntimeProbe.java` es la sonda del fixture de 17 carriles; crea FakePlayers independientes, zombis reales del mod y paredes BEDROCK, y escribe summary/metrics/trace en el GameDir desechable.
- `tools/nav/NavScenarioHarness.java` incorpora una ruta opt-in: con `-Ddevilrpg.tactical.probe.run=true` delega `ServerStartedEvent` y `ServerTickEvent.Pre` a la sonda y retorna antes de iniciar el arnés normal. Sin esa propiedad, el flujo habitual del harness permanece intacto.
- La compilación/runtime se ejecutó con `-PnavHarness=true`, Java 21 y un init script que valida el GameDir. No se cambió el código de navegación productivo para obtener el PASS.
- Las copias auxiliares locales bajo `tools/nav/TacticalPursuitRuntimeProbe.java` y `tools/nav/runtime-probe-src/` no son el origen compilado ni se incluyen en el commit; el origen canónico es el archivo bajo `src/main/java`.

## Git y publicación

- `git fetch origin`: completado.
- `git_compare fix/nav-planner-resumable-zombies`: `relation=identical`, `localOnly=0`, `remoteOnly=0` antes del nuevo commit.
- Los cambios estaban unstaged; no había cambios staged.
- Commits relevantes publicados: `dca91126` (fix del presupuesto por época), `9cb25bf6` (reconciliación documental), `240ae96d` (evidencia de build), `5fad90cf` (checkpoint), `19de47ec` (fixture runtime táctico), `4e31ea48` (checkpoint documental). Las corridas `...v` y `...w` y sus resultados se agregan en esta actualización documental.
- Push normal verificado en `origin/fix/nav-planner-resumable-zombies`; `git_fetch` + `git_compare` confirmaron `relation=identical`. El HEAD exacto de cierre se consulta con `git log`.
- `git_fetch` posterior + `git_compare`: `relation=identical`, `localOnly=0`, `remoteOnly=0`.
- `git_status` tras el push: rama sincronizada; quedan `build.gradle` como modificado sin diff textual y dos copias auxiliares no versionadas bajo `tools/nav/`. No se stagearon ni se incluyeron en el commit.
- La rama temática se conserva; no se cambió a la rama predeterminada ni se fusionó.
- La publicación sigue WIP hasta completar regresiones de BREAK/BUILD/DROP/escaleras y runtime de asedio; compilación, suite headless y fixture táctico no-siege 3/3 ya pasaron. No integrar todavía.

## Entorno y reintento extendido (08-dic)

- AegisDesk responde READY; sistema Linux amd64. Runtime de AegisDesk Java 25, pero el proyecto define toolchain Java 21; los comandos de compilación se ejecutan con Java 21.
- `gradle.properties` configura `org.gradle.jvmargs=-Xmx3G`, `org.gradle.daemon=false` y `org.gradle.vfs.watch=false`.
- El output previo muestra que `transformSources` quedó cacheado y la tarea `recompile` llegó a iniciar la compilación de 5364 fuentes; el siguiente cuello de botella observado fue `compiledWithNeoForge`. Por eso se amplía el timeout en vez de volver a cortar a los 90/300 segundos.
- Reintento extendido completado: `gradle compileJava compileTestJava --console=plain`, Java 21, job AegisDesk `d837a035-8d31-46f4-811b-f9198e1a3956`, exit 0 en 19m45s. Resultado terminal registrado abajo.

## Validación intentada en esta sesión

1. `gradle test`, Java 21, `/workspace`, job inicial `f26735f5-8175-4e69-b278-5c49f6a077ec`: se detuvo sin resultado final recuperable. No clasificar como PASS ni como fallo de tests.
2. `gradle compileJava compileTestJava --console=plain`, Java 21, job `d837a035-8d31-46f4-811b-f9198e1a3956`: **SUCCEEDED**, exit 0, 19m45s. NeoForge completó `sourcesWithNeoForge` en 654.75s y `compiledWithNeoForge` en 1006.32s; después `compileJava`, `processResources`, `classes` y `compileTestJava` completaron. Resultado literal: `BUILD SUCCESSFUL in 19m 45s`, 4 actionable tasks (3 executed, 1 up-to-date). Solo advertencias de API deprecated y operaciones unchecked; no errores.
3. Validación focalizada independiente: `javac` compiló `NavPlanningTickBudget.java` y `NavPlanningTickBudgetTest.java` con Java 21; ejecución directa de `NavPlanningTickBudgetTest` terminó exit 0: `NAV_PLANNING_TICK_BUDGET_TEST: 10 assertions`.
4. Suite completa `gradle test --console=plain`, Java 21, job `4212f629-4cf5-4292-9b0f-564b2ece79c1`: **SUCCEEDED**, exit 0, `BUILD SUCCESSFUL in 6m 11s`, 16 actionable tasks (8 executed, 8 up-to-date).
   - `policyTest`: PASS; incluye `GUARD_WATER_ESCAPE_POLICY_TEST` (10), `GUARD_MARCH_POLICY_TEST` (11), `WATER_ESCAPE_CONTROLLER_TEST` (137), `MINION_HEALTH_PRESERVATION_POLICY_TEST` (9), suites de navegación, BREAK/BUILD/DROP/escaleras, asedio y demás políticas.
   - `SKILL_CAPABILITY_INTEGRATION_TEST: OK (416 assertions)`.
   - `VILLAGE_PERSISTENCE_INTEGRATION_TEST: OK (648 assertions)`.
   - `NAV_PLANNING_TICK_BUDGET_TEST: 10 assertions`; `NAV_PLANNER_STATE_TEST: OK`; `NAV_PLANNER_METRICS_TEST: OK (68 comprobaciones)`.
   - `NAV_SCENARIO_CONTRACT_TEST: OK (253 comprobaciones)`, pero su salida explícitamente indica que valida contrato declarado, NO evidencia runtime.
   - `PoiPersistenceReport.autotest: PASS casos=15 fallos=0`; `FOOD_INTEGRATION_TEST: OK`; `FOOD_STATE_NBT_TEST: OK`.
   - Advertencia de entorno: JNA no pudo mapear biblioteca nativa temporal por restricción de memoria/ejecución del contenedor; el test de persistencia continuó y terminó PASS con 648 assertions. También aparecen avisos de terminal avanzado y deprecaciones Gradle; no provocaron fallo.

**Conclusión de validación:** compilación global PASS; suite completa `gradle test` PASS; prueba focalizada del presupuesto PASS; runtime táctico no-siege PASS en tres corridas independientes con 17 zombis cada una. La sonda inyecta FakePlayers como targets para activar los goals productivos; no valida adquisición natural de jugador ni experiencia visual del cliente. Las regresiones BREAK/BUILD/DROP/escaleras y runtime de asedio siguen pendientes.

### Intentos anteriores (históricos)

Intento inicial de `gradle test` (job `f26735f5-8175-4e69-b278-5c49f6a077ec`): se detuvo sin resultado terminal recuperable. Quedó supersedido por el job `4212f629-4cf5-4292-9b0f-564b2ece79c1`, que finalizó PASS en 6m11s.
Intentos históricos de compilación con ventanas de 90/300 segundos (incluido job `014a1ecc-3d35-4b55-9526-acb5af54431d`) terminaron por timeout durante `compiledWithNeoForge`; fueron superados por el reintento extendido `d837a035-8d31-46f4-811b-f9198e1a3956`, que completó el build global PASS.
La validación focalizada anterior está registrada en el punto 3 de la sección de validación actual.
Los timeouts históricos fueron detenidos de forma controlada; no se ejecutó `clean` ni se modificaron los mundos.

**Conclusión anterior supersedida:** el estado vigente es compilación global PASS, prueba focalizada PASS, suite completa `gradle test` PASS y runtime táctico no-siege 3/3 PASS. No equivale todavía a cierre de BREAK/BUILD/DROP/escaleras/asedio.

### Revalidación adicional de suite completa — 08-dic-2026 (sesión actual)

- Comando exacto: `gradle test --console=plain`.
- AegisDesk job: `034fdfe0-c81c-46e3-b6d6-2875674235e6`; Gradle Wrapper 8.8; Java 21; directorio `/workspace`.
- Resultado: **SUCCEEDED**, exit code `0`, sin timeout; duración `404371 ms` (6m43s). Resultado terminal: `BUILD SUCCESSFUL in 6m 43s`, `16 actionable tasks: 7 executed, 9 up-to-date`.
- Se ejecutaron `foodIntegrationTest`, `foodNbtTest`, `policyTest`, `foodTestSuite`, `navScenarioContractTest`, `poiPersistenceSelftest`, `skillCapabilityTest` y `villagePersistenceTest`; compilaciones y clases asociadas quedaron UP-TO-DATE.
- Resultados destacados: `FOOD_INTEGRATION_TEST: OK`; `FOOD_STATE_NBT_TEST: OK`; `NAV_PLANNER_STATE_TEST: OK`; `NAV_PLANNING_TICK_BUDGET_TEST: 10 assertions`; `NAV_PLANNER_METRICS_TEST: OK (68 comprobaciones)`; `NAV_SCENARIO_CONTRACT_TEST: OK (253 comprobaciones; contrato declarado, NO evidencia runtime)`; `PoiPersistenceReport.autotest: PASS casos=15 fallos=0`; `SKILL_CAPABILITY_INTEGRATION_TEST: OK (416 assertions)`; `VILLAGE_PERSISTENCE_INTEGRATION_TEST: OK (648 assertions)`.
- Se repitió la advertencia de entorno JNA/OSHI al mapear la biblioteca nativa temporal (`failed to map segment from shared object`) durante la lectura NBT de persistencia. Minecraft/OSHI no pudo recopilar algunos datos del hardware, pero la prueba continuó y terminó con 648 assertions PASS. No hubo fallo Gradle.
- Esta corrida confirma la suite automatizada completa sobre el árbol de trabajo actual. **No cierra ni sustituye el gate de runtime de asedio A2N**, cuya última prueba exploratoria sigue clasificada como C4_FAIL / A2 aceptación completa NOT RUN.

## Runtime táctico — corridas instrumentadas (08-dic-2026)

### Corrida de aceptación PASS — `tactical-pursuit-runtime-20261208u`

**GameDir:** `build/av/tactical-pursuit-runtime-20261208u/game` · NeoForge 21.1.249 · servidor dedicado · mundo desechable con plataforma controlada. La sonda usa 17 carriles independientes, 17 FakePlayers inmóviles y 17 `AggressiveZombieEntity`; el target se inyecta manualmente porque el selector vanilla no adquiere FakePlayers en este fixture headless.

- 17/17 tenían LOS y `PursueTargetGoal` activo antes de insertar paredes BEDROCK; después 17/17 quedaron sin LOS (`blockedAfterWall=17`).
- Tras 100 ticks: 17/17 conservaron target y goal activo; 17/17 avanzaron al menos 1 bloque y 17/17 redujeron distancia al target al menos 1.5 bloques; 17/17 siguieron vivos.
- 17 propietarios de búsqueda global; 54 búsquedas; 54 marcadas como reanudadas; 0 fallidas; 0 presupuesto agotado. 32 completadas, 20 canceladas por el propietario y 2 seguían abiertas al cierre de la ventana.
- Intervalo máximo entre ticks 281.758 ms; p95 75.304 ms. Ambos bajo umbrales de aceptación (500/250 ms).
- Al final 6 seguían sin LOS y 11 habían recuperado visión al flanquear los extremos de sus paredes. Esto no invalida el caso: el criterio comprueba pérdida inicial de LOS, retención del objetivo y avance físico; el flanqueo es un resultado válido.
- Evidencia: `summary.json` schema `devilrpg-tactical-pursuit/3`, `metrics.csv`, `tick-trace.csv`, `events.log`, `manifest.txt`, `fin.txt`. El log confirma `Done (3.405s)`, `TACTICAL_PROBE FINISH verdict=PASS` y apagado normal del servidor.

### Repeticiones independientes PASS — runs `...v` y `...w`

- **Run v:** PASS 17/17, 100 ticks, target/goal retenidos 17/17, movimiento >=1 bloque 17/17, reducción de distancia >=1.5 bloques 17/17, vivos 17/17, 0 búsquedas fallidas. 66 búsquedas, 59 reanudadas; máximo de intervalo durante persecución 120.631 ms y p95 69.757 ms. El script de este run aún tenía `generator-settings={}` y repitió el error no fatal `No key layers in MapLike[{}]`.
- **Run w:** PASS 17/17 con los mismos criterios, 57 búsquedas, 56 reanudadas, 0 fallidas; máximo durante persecución 124.980 ms y p95 84.145 ms. Se corrigió el JSON de `generator-settings`: desapareció el error de parser y el servidor arrancó/cerró normalmente.
- En run w el servidor emitió `Can't keep up! Running 2152ms or 43 ticks behind` durante el bootstrap/carga inicial, antes de `LOS_BLOCKED` y antes de la ventana usada para calcular max/p95. Por transparencia, esta latencia de preparación no se oculta ni se incluye en la métrica de persecución. No hubo advertencia equivalente dentro de la ventana de persecución.
- **Reproducibilidad:** tres corridas consecutivas de la misma fixture (u/v/w) PASS con 17/17 entidades. Las métricas de tick citadas corresponden solo a la fase de persecución después de insertar/verificar las paredes.

**Límite:** es runtime real del servidor/mod y goals productivos, pero no prueba adquisición natural de jugadores (FakePlayers inyectados), cliente visual ni combate melee. Los runs `...u` y `...v` muestran el aviso de parser `No key layers in MapLike[{}]`; en `...w` se corrigió el JSON y desapareció. El run `...w` tuvo un backlog de preparación de 43 ticks antes de `LOS_BLOCKED`; la ventana de persecución registró max 124.980 ms y p95 84.145 ms. Este backlog de fixture se conserva explícitamente como advertencia de setup, no se oculta ni se atribuye a la fase de persecución.

### Repetición independiente PASS — `tactical-pursuit-runtime-20261208v`

**GameDir:** `build/av/tactical-pursuit-runtime-20261208v/game` · NeoForge 21.1.249 · Java 21 · job AegisDesk `ab9759a6-a1e8-4359-b89d-19ad710b3b85` (exit 0; runServer cerró normalmente).

- 17/17 targets con LOS inicial; paredes BEDROCK bloquearon 17/17.
- A 100 ticks: 17/17 retuvieron target, mantuvieron activo `PursueTargetGoal`, avanzaron ≥1 bloque y redujeron distancia ≥1.5 bloques; 17/17 vivos.
- 17 propietarios globales; 66 búsquedas, 59 reanudadas, 0 fallidas, 0 agotamientos de presupuesto; 42 completadas y 24 canceladas por propietario.
- Máximo entre ticks 120.631 ms; p95 69.757 ms.
- 5 terminaron sin LOS y 12 recuperaron visión al flanquear; el criterio requiere oclusión inicial, retención y avance, no permanecer bloqueados.
- Evidencia en `summary.json`, `metrics.csv`, `tick-trace.csv`, `events.log`, `manifest.txt` y `fin.txt`.

**Reproducibilidad:** las tres corridas `...u`, `...v` y `...w` PASS con 17 carriles independientes. El warning de parser desapareció en `...w` al corregir `generator-settings`; la preparación aún puede producir backlog antes de iniciar la ventana medida.

### Corrida exploratoria inicial — `tactical-pursuit-runtime-20261208c` (FAIL)

**Run:** `tactical-pursuit-runtime-20261208c` · GameDir aislado `build/av/tactical-pursuit-runtime-20261208c/game` · NeoForge 21.1.249 · Java 21.

La sonda ejecutó el servidor Minecraft dedicado real, no un test simulado. Registró 17 `AggressiveZombieEntity` fuera de asedio contra un FakePlayer inmóvil. Se comprobó que los 17 tenían LOS antes de insertar el obstáculo; después de insertar una pared de bedrock, los 17 quedaron inicialmente sin LOS y conservaron el target.

**Resultado: FAIL de aceptación compuesta, no fallo de arranque.**
- 17/17 conservaron el objetivo durante 100 ticks.
- 17/17 mantuvieron activo `PursueTargetGoal`.
- 17/17 tuvieron búsqueda global; 68 búsquedas, 23 completadas, 37 canceladas, 8 abiertas; 63 búsquedas reanudadas y 0 marcadas como fallidas.
- 14/17 alcanzaron progreso físico >=1.5 bloques. Tres quedaron por debajo (0.853, 1.295 y 0.538 bloques).
- 15/17 seguían sin LOS al final; dos rodearon el extremo de la pared y recuperaron visión.
- Intervalo máximo entre ticks 172.507 ms; p95 109.252 ms. No hubo evidencia de tick congelado ni deadline >2 s en esta corrida.
- La sonda terminó el servidor limpiamente y dejó `summary.json`, `metrics.csv`, `tick-trace.csv`, `events.log` y `fin.txt`.

**Lectura técnica provisional:** el runtime confirma que el goal mantiene el objetivo y el A* incremental reanuda trabajo bajo 17 propietarios sin búsquedas fallidas ni un tick bloqueado. No confirma todavía progreso físico uniforme. El límite de LOS es de geometría del fixture (pared de 13 bloques que puede rodearse); el bajo avance de tres entidades puede deberse a congestión/ruta/tiempo insuficiente o a un defecto de ejecución. No se modifica producción ni se rebajan criterios basándose en esta única corrida.

**Estado de este intento:** FAIL exploratorio supersedido por las corridas PASS `...u`, `...v` y `...w`, que cambiaron de un objetivo compartido y pared común a 17 pares independientes en carriles aislados. No se atribuye el fallo de esta primera geometría a producción.

## Runtime traversal — 5/5 escenarios PASS

**Run:** `nav-tactical-pursuit-20261208b` · GameDir `build/av/nav-tactical-pursuit-20261208b/game` · NeoForge 21.1.249 · servidor dedicado · 50% de escala · 1 repetición por escenario.

`fin.txt`: `NAV_PASS escenarios=5 pass=5 fail=0 invalid=0`.

| Escenario | Resultado físico observado |
|---|---|
| `romper` | PASS; el bloque objetivo esperado quedó en aire, BREAK observado, 199 ticks, llegó al destino, sin cambios de terreno inesperados |
| `construir` | PASS; colocó 2 bloques de cobblestone y los atravesó, 201 ticks, llegó al destino |
| `caida` | PASS; transición WALK/DROP, cayó de Y=201 a Y=198, 203 ticks, llegó al destino |
| `escalera` | PASS; transición WALK/STEP_UP, 2 ascensos, llegó a Y=204 en 332 ticks |
| `astar_reanudacion` | PASS; 2 búsquedas globales, segunda reanudada, 312 expansiones, ruta de 55 nodos reconstruida; este caso valida A* incremental y no exige movimiento físico |

**Métricas agregadas del run:** 46 búsquedas, 45 completadas, 1 fallida y 1 agotamiento de presupuesto, 743 expansiones, 1 reanudación. El único fallo transitorio fue la primera búsqueda local del escenario `caida` (deadline de reloj); el ejecutor reintentó en el tick siguiente, completó la ruta y el escenario llegó sin timeout ni estado FAILED. No ocultar ese intento al resumir el PASS.

### Repetición aislada de DROP

**Run:** `nav-drop-retest-20261208a` · GameDir desechable nuevo · solo escenario `caida` · 50% de escala. Resultado `NAV_PASS escenarios=1 pass=1 fail=0 invalid=0`; llegó a `30011,198,30000` en 204 ticks, con transición WALK/DROP y sin cambios de terreno inesperados.

La primera búsqueda local volvió a superar su deadline (73.99 ms; 10 expansiones); el siguiente intento completó en 14.61 ms (22 expansiones). El preflight global del harness tardó 925.77 ms y el servidor registró `Can't keep up! Running 4152ms or 83 ticks behind` durante preparación. En el run b el mismo preflight de DROP tardó 612.92 ms y hubo advertencia de 2128 ms/42 ticks. Esas demoras se originan en el preflight síncrono del harness y la preparación del fixture, no en la ventana de persecución táctica medida en los runs u/v/w; sin embargo, son una limitación real de esta sonda y no deben presentarse como rendimiento normal del juego.

**Lectura:** BREAK, BUILD, DROP y STEP_UP tienen evidencia funcional de llegada en servidor dedicado; el caso A* demuestra reanudación entre ticks. El deadline local transitorio de DROP se recupera, pero se deja registrado como comportamiento de retry y como oportunidad de optimizar/aislar el preflight del harness. No se modificó código productivo a partir de estos resultados.

### Campaña ampliada de traversal PASS — `nav-traversal-20261208a`

**GameDir:** `build/av/nav-traversal-20261208a/game` · servidor dedicado headless · NeoForge 21.1.249 · Java 21 · job AegisDesk `c2009ab5-ee4d-49da-9dc2-a8b5a574ef67` (exit 0, 280.886 s).

- `fin.txt`: `NAV_PASS escenarios=7 pass=7 fail=0 invalid=0`.
- Escenarios: `caida` PASS (203 ticks, DROP); `romper` PASS (199 ticks, BREAK y 1 rotura); `construir` PASS (201 ticks, 2 bloques construidos y atravesados); `caida_construir` PASS (215 ticks, DROP+BUILD); `romper_construir` PASS (203 ticks, BREAK+BUILD); `caida_romper_construir` PASS (211 ticks, las tres acciones); `escalera` PASS (312 ticks, 2 STEP_UP).
- Los 7 mobs llegaron a `ARRIVED`, permanecieron vivos, no salieron del área ni hicieron cambios de terreno inesperados. Cada escenario pasó C1–C8.
- Métricas agregadas: 44 búsquedas, 44 completadas, 0 fallidas, 0 canceladas, 684 expansiones y 0 agotamientos de presupuesto; 7 entidades.
- El log registra `Done (3.903s)`, `NAV_PASS` y apagado normal. También registra `Can't keep up! Running 3839ms or 76 ticks behind` al preparar la primera geometría, antes de la ventana de navegación medida. Es un coste síncrono del fixture/preflight, no se oculta ni se atribuye a la fase de movimiento; optimizarlo en el harness sería una tarea separada.
- Evidencia: `resultado.json`, `fin.txt`, siete `escenario-*-r1.json`, `metrics-agregado.csv`, `metrics-*-r1.csv`, `nav-trace.log` y `game/logs/latest.log`.

**Conclusión:** BREAK, BUILD, DROP y STEP_UP quedan cubiertos en servidor dedicado con escenarios simples y combinados. El único gate de regresión pendiente de esta rama es el runtime de asedio.

## Pendientes reales de esta rama

- BREAK/BUILD/DROP/STEP_UP y A* reanudable tienen runtime PASS en `nav-tactical-pursuit-20261208b` (5/5); la campaña ampliada `nav-traversal-20261208a` agregó 7/7 PASS con 44/44 búsquedas completadas y cero fallidas/agotadas. DROP adicionalmente se repitió aislado y llegó tras un deadline local transitorio recuperado.
- La reproducibilidad no-siege está confirmada: runs `...u`, `...v`, `...w`, 3/3 PASS con 17/17 zombis. No repetir salvo cambios de navegación.
- **Único gate de regresión aún abierto para integrar:** runtime de asedio separado, porque el cambio preserva explícitamente la exclusión de entidades en contexto de asedio. A2N raid no valida la ruta táctica no-siege, pero sí sirve como regresión independiente del flujo de asedio.
- Adquisición natural de jugadores y cliente visual no están cubiertos por el fixture FakePlayer; son límites de cobertura, no defectos observados ni bloqueantes del cambio al planificador una vez que el target ya existe.
- Después del gate de asedio, revisar diff/status y considerar merge a `feature/autonomous-village`.

El modo `raid` del harness A2N no valida la ruta táctica fuera de asedio porque la excluye deliberadamente; sí es un fixture separado adecuado para comprobar que la navegación de asedio existente no regresa.

### A2N raid — revalidación del 08-dic-2026 (aceptación todavía abierta)

- El launcher oficial `tools/a2n/lanzar-phase55-diagnostico.ps1` delega en `lanzar-a2n.ps1`, fija `branchExpected=feature/autonomous-village` y exige árbol rastreado limpio. No se alteró ese guard ni se cambió de rama para esta revalidación.
- AegisDesk ejecutó una prueba exploratoria en Linux mediante Gradle, con GameDir aislado `build/av/nav-siege-metrics-20261208i/game`. Se verificó la aceptación EULA del propietario registrada al inicio de este documento y se preparó `eula=true` únicamente dentro del GameDir desechable. La EULA no es una precondición pendiente y no debe volver a preguntarse.
- **La ejecución terminó normalmente**, generó y registró 8 atacantes, pero usó ventanas deliberadamente reducidas (`faseA=600`, `faseB=1200`, recuperación=100 ticks); no equivale a la campaña A2 completa ni al gate canónico de aceptación.
- Evidencia de navegación: 32 búsquedas globales, 23 completadas, 0 fallidas, 8 canceladas, 1121 expansiones, 0 agotamientos de presupuesto y 32 reanudaciones. El resumen no demuestra por sí solo movimiento físico suficiente, llegada al perímetro ni brecha.
- El arnés retiró los 8 atacantes para la fase de recuperación. `fin.txt` registró `C4_FAIL`: `guardasCombatieron=false`, `profesionalesReanudados=false`, `asignacionesJobSiteLimpias=true`, 16 supervivientes y 0 bajas de trabajadores. El servidor registró `guardasQueCombatieron=0/4` y `trabajadoresReanudados=0/12`.
- Clasificación: **C4 FAIL en esta ejecución exploratoria**; **A2 aceptación completa NOT RUN / sigue abierta**. El C4_FAIL observado no demuestra por sí solo que el algoritmo de navegación de asedio sea la causa: el fixture abrevia fases y el resultado también falla por combate de guardias y reanudación de trabajadores. No declarar PASS ni atribuir causalidad sin una corrida válida y evidencia correlacionada.
- El código actual contiene una política de invalidación de ruta que exige que `PathNavigation.isDone()` además de ausencia de avance; el waypoint WALK normal usa una tolerancia de llegada. Son hechos del código, pero esta corrida no aporta trazas legibles suficientes para probar que alguno sea la causa raíz. No cambiar esos criterios ni relajar aceptación basándose solo en esta ejecución.
- Próximo gate: revisar la telemetría completa del run y el ciclo de adquisición/actualización de objetivos de los atacantes; después ejecutar una campaña aislada con fases de duración de aceptación, GameDir nuevo, preflight verificado y criterios A2/C4 separados. Mantener intactos los mundos persistentes y el guard del launcher.

## Reconciliación de estados heredados: guardias y skills

- **Guardias:** no se registra como pendiente de implementación el estado «Asaltando la guarida». La corrección `GuardMarchPolicy` ya está aplicada; el rescate acuático y la prioridad de guardia tienen evidencia estática y runtime documentada (Run K, 15/15). Las pruebas adicionales de regresión de ciclo normal/combate/marcha son cobertura complementaria, no evidencia de que el comportamiento base siga roto.
- **Skills:** no se registra como pendiente la asignación de Mana Pool ni el funcionamiento general del árbol. El subsistema tiene evidencia de `SKILL_CAPABILITY_INTEGRATION_TEST` (416 assertions) y está operativo según el estado vigente comunicado por el usuario. Las notas antiguas sobre ausencia de cliente real son límites históricos de esas pruebas, no un defecto actual que deba reabrirse.
- La optimización de snapshots NBT de minions permanece como propuesta de rendimiento, no como defecto funcional ni tarea bloqueante de esta rama.

## Seguimiento de traza A2N — análisis detallado 08-dic-2026

- Se procesó en modo lectura el artefacto `build/a2n/nav-siege-metrics-20261208i/nav-trace.log` (4,760,870 bytes; 14,029 líneas). El primer extractor interpretó mal el CSV porque `objetivo` contiene una coordenada con comas; se corrigió el parser antes de extraer conclusiones.
- El análisis corregido separa 9,600 snapshots (1,200 por atacante) y 4,418 eventos estructurados. Conteos: `A2_TRYPLAN_ENTER=837`, `MOVE_COMMAND=183`, `CORE_APPROACH_SELECTED=1194`, `SIEGE_LOCAL_SEARCH_COMPLETE=23`, `SIEGE_LOCAL_SEARCH_PENDING=55`, `ARRIVAL=16`, `BREAK_LOS_DIAG=1024`, `BREAK_STAND_CANDIDATE=1024`.
- Los ocho atacantes sí se desplazaron al inicio. Su última muestra con movimiento quedó entre los ticks de asedio 280 y 293; después acumularon entre 907 y 920 muestras consecutivas sin desplazamiento hasta el tick 1200. El estado final siguió siendo `TRAVERSING` en siete atacantes y `PLANNING` en uno. Por tanto, el problema observado no es «A* nunca calcula rutas»: hay movimiento inicial y luego una detención prolongada.
- Los últimos eventos de navegación por UUID están alrededor del tick 300. Las muestras del arnés continúan hasta el tick 1200, pero la traza antigua no registra contador de ticks de entidad, estado efectivo de IA ni diagnóstico final del ejecutor. Con esta evidencia no se puede decidir todavía si las entidades dejan de recibir ticks de IA o si reciben ticks pero el ejecutor/path navigation queda detenido. No atribuir la causa a un método concreto todavía.
- Se añadió instrumentación de solo lectura para la siguiente corrida: `entityTickCountDiagA2()`, `aiStepCallsDiagA2()` y `effectiveAiDiagA2()`, además de `ai-health.tsv` desde `A2NavHarness` con estado de entidad, `meleeHold`, UUID/distancia del target, goals activos, estado de `PathNavigation` y `NavExecutor.diag()`. El TSV se corrigió para usar separadores/saltos de línea válidos y tiene 18 columnas por encabezado y fila. Esta instrumentación no cambia las decisiones de movimiento ni los criterios de aceptación.
- **Estado de validación:** la suite `gradle test --console=plain` terminó PASS el 08-dic-2026 (job AegisDesk `a9d6495b-ad7d-4d09-9e49-64159c473474`, exit code 0, Gradle Wrapper 8.8, Java 21, 10m15s). `A2NavHarness.java` está excluida del build normal, pero se compiló con `-Pa2nDiagnostics=true`. La primera ejecución `...20261208j` terminó `INVALIDO` por faltar `-Pa2nMaintenanceHook=true`; se corrigió la configuración y la corrida posterior llegó al fixture y generó `ai-health.tsv`.
- El diagnóstico posterior descubrió un problema del entorno headless: sin jugadores, los ocho atacantes dejaban de recibir `aiStep()` cerca del tick 300 aunque el servidor seguía muestreando. No era `meleeHold`: 9,600 filas mostraron `meleeHold=false`, `noAi=false` y `effectiveAi=true` al congelarse. Se corrigió el harness usando NeoForge `TicketController.forceChunk(..., ticking=true)` en 289 chunks y liberándolos al cerrar.
- Run `...20261208m` validó el arreglo hasta tick 1200: los ocho atacantes alcanzaron `entityTickCount=1199` y `aiStepCalls=1199`, con `entityTicking=true` y cero jugadores; 289/289 tickets liberados. El veredicto fue `C4_FAIL`, no PASS: 0/4 guardias combatieron, 0 atacantes dentro de la muralla, 3/8 entraron alguna vez al perímetro y 11/12 profesionales reanudaron. El clérigo UUID `4be38bd6-6afb-4e8d-8f15-0e02c8bd9c21` tenía `JOB_SITE=none` y ningún goal activo.
- Informe de detalle: `2026-12-08-A2-HEADLESS-LIVENESS-AND-TICKING-TICKETS.md`. Run extendido `...20261208n` está en curso (A=600, B=6000, recuperación=100) para distinguir búsqueda global lenta de atasco definitivo. La campaña A2N oficial sigue NOT RUN; no se ha saltado el guard de rama y árbol limpio.

## Addendum — auditoría Qwen e instrumentación de liveness (08-dic-2026)

- Se verificó conectividad real de Qwen 4 desde AegisDesk (\`unsloth/Qwen4-35B-A3B-GGUF\`). Qwen recibió fragmentos reales de código y produjo análisis. No tiene acceso directo al workspace ni ejecuta herramientas; ChatGPT le suministra fragmentos y contrasta el resultado.
- Hallazgo prioritario: \`NavExecutor.tick()\` retorna antes de incrementar \`tickCalls\` si \`meleeHoldDiagnostico=true\`; detiene \`PathNavigation\` y conserva el estado previo, por lo que puede seguir mostrando \`TRAVERSING\` sin recorrer. \`holdForMelee()\` activa esta bandera; \`releaseMeleeHold()\` la limpia.
- El hold no es automáticamente un bug: \`PursueTargetGoal\` lo activa cuando el objetivo está en melee (distancia cuadrada <= 4) y lo libera al salir de rango; \`start()\` y \`stop()\` también lo liberan. Su permanencia puede ser combate válido. La traza vieja no registró el flag, objetivo ni distancia, por lo que no se ha confirmado esta hipótesis.
- Se corrigió el escape duplicado del encabezado y las filas de \`ai-health.tsv\`, y se añadió \`meleeHold\`, \`targetDistanceSqr\` y el contador explícito \`aiStepCallsDiagA2()\` para contar invocaciones reales a \`aiStep()\`. El esquema leído tras la edición contiene 18 columnas en el encabezado y 18 campos por fila.
- Informe independiente parcial de Qwen y contraste: \`QWEN-4-A2-NAV-STALL-REVIEW.md\`. No equivale a una auditoría completa del repositorio ni a evidencia runtime.
- La revalidación Gradle posterior a la corrección terminó correctamente: job `a9d6495b-ad7d-4d09-9e49-64159c473474`, exit code 0, `BUILD SUCCESSFUL in 10m 15s`, 16 tareas (9 ejecutadas, 7 up-to-date). Incluyó `compileJava`, suites de navegación/contratos, skills (416 assertions) y persistencia de aldea (648 assertions). Los avisos JNA/OSHI al consultar hardware no impidieron la prueba de persistencia. Este PASS es headless y no es evidencia runtime del asedio.
- Experimento mínimo siguiente: GameDir desechable, fixture de ocho atacantes y snapshots por tick. Correlacionar \`entityTickCount\`, \`aiStepCalls\`, \`effectiveAi\`, \`noAi\`, \`meleeHold\`, UUID/distancia de target, goals activos, \`PathNavigation\` y \`NavExecutor.diag()\`. No iniciar campaña A2N completa hasta validar instrumentación y discriminar la primera causa.

## Addendum — corrección de ticking sin jugador y resultado runtime (09-dic-2026)

- Informe detallado: `2026-12-08-A2-HEADLESS-LIVENESS-AND-TICKING-TICKETS.md`.
- Run `nav-siege-liveness-20261208k`: con el mecanismo previo `updateChunkForced`, los ocho atacantes dejaron de recibir `aiStep()` cerca de raid tick 296–299 y permanecieron vivos hasta tick 1200. `ai-health.tsv` tuvo 9,600 filas. `meleeHold=false`, `noAi=false`, `effectiveAi=true`; el hold de melee no explica esa detención.
- Se añadió `world/A2HarnessTicketController`, registrado en el mod event bus, que llama a `TicketController.forceChunk(..., ticking=true)`. El harness usa 289 tickets de ticking completo, instrumenta `entityTicking` y `serverPlayers`, y libera los tickets al cerrar.
- Build diagnóstico `gradle -Pa2nDiagnostics=true compileJava --console=plain`: PASS, job `33d9bec9-de8b-4f96-8d6b-4818a395b927`, Java 21, exit 0.
- Run `nav-siege-liveness-20261208m`: 9,600 filas, 20 columnas; los ocho atacantes recibieron 1,199 invocaciones a `aiStep()`, `entityTicking=true` y `serverPlayers=0` hasta tick 1200; 289/289 tickets liberados. La liveness headless queda validada.
- Navegación sigue abierta: desplazamientos 1.71–34.60 bloques; IDX4 siguió en búsqueda global 1,606/8,000 y IDX7 agotó búsquedas de 900 expansiones cerca de un obstáculo. El run terminó `C4_FAIL`: 0/4 guardias combatieron, 0 atacantes dentro de muralla, 3/8 entraron alguna vez al perímetro, 11/12 profesionales reanudaron. Un clérigo con `JOB_SITE=none` y sin goal activo requiere investigación.
- Run extendido `nav-siege-liveness-20261208n` completado (job `51e8f0e0-94c3-462e-b1b6-41743981364c`, B=6000): Gradle exit 0 y `fin.txt` confirma **C4_PASS (raid)**. 4/4 guardias combatieron; 12/12 trabajadores reanudaron; 0 bajas y 0 no resueltos; 11 JOB_SITE asignados, 0 huérfanos y 0 duplicados; tickets liberados 289/289. No es A2 PASS: 5/8 atacantes entraron alguna vez al perímetro, 0/8 dentro de la muralla, 3 muertos; muro 978/992, 7 columnas no sólidas. Los umbrales A2 no están definidos.
- Los archivos separados `ai-health.tsv` y `nav-trace.log` del run n quedaron vacíos; los detalles del runtime están en `game/logs/latest.log` (1,578 líneas; el logger reportó 132,664 registros de traza). No afirmar auditoría TSV de n.
- Se solicitó auditoría adicional a Qwen 4 sobre ticking tickets y run n (chat, análisis técnico y ping mínimo); el servidor local devolvió `LOCAL_LLM_EMPTY_RESPONSE` en todos los intentos. No se atribuye aprobación ni revisión nueva de Qwen.

## Preservación

No se ejecutó `clean`, reset, stash, borrado de mundos ni modificación de `run/`. Los GameDir diagnósticos se mantuvieron aislados bajo `build/a2n/`; los servidores terminaron normalmente. `gradle test --console=plain` terminó PASS el 08-dic-2026. El build diagnóstico `gradle -Pa2nDiagnostics=true compileJava --console=plain` también terminó PASS, compilando el controller y `A2NavHarness`. La campaña A2N oficial sigue pendiente y debe respetar sus precondiciones de rama y árbol limpio.

## Addendum de corrección — contrato A2 y herramientas (09-dic-2026)

- Las notas históricas de este documento que dicen «umbrales A2 no definidos» son incorrectas/incompletas. Existe contrato aprobado en `A2-ACCEPTANCE-CRITERIA.md` (14-nov-2026): 8 spawns válidos, al menos 6/8 entradas al recinto antes de tick 12.000, al menos 1 atacante vivo dentro al tick 12.000, ningún superviviente en FAILED ni sin progreso medible en los últimos 1.200 ticks, y C4 PASS.
- Además, el cierre formal del 22-nov-2026 documenta una barra posterior más estricta: 8/8 entradas estrictas DENTRO-PARED en tres corridas consecutivas de 12.000 ticks con C4_PASS. Para regresiones posteriores al cierre se conserva esta evidencia más estricta; no se rebaja el contrato.
- El arnés actual puede imprimir `SIN UMBRAL CONTRATADO`; eso describe una carencia de veredicto en el arnés, no ausencia de contrato documental. La corrida q de 3.600 ticks es diagnóstica y no se puede usar para declarar aceptación.
- AegisDesk devolvió errores internos transitorios en varias operaciones. La recuperación confirmó `get_diagnostics=READY`, permisos READ/WRITE/EXECUTE sobre `/workspace`, y Git volvió a responder. Importante: `write_file` devolvió error interno, pero el archivo `tools/a2n/ExtractA2NavTraceEntity.java` sí quedó creado y fue leído; por tanto, ante error de respuesta se debe comprobar el efecto antes de repetir una operación con efectos secundarios. No se pudo obtener causa interna más específica del servidor.
- Qwen 4: `/v1/models` sigue respondiendo y anuncia `unsloth/Qwen4-35B-A3B-GGUF`, pero varias solicitudes de chat/análisis devuelven `LOCAL_LLM_EMPTY_RESPONSE`; el ID alternativo `ollama/qwen3.5:9b` devuelve HTTP 404. No atribuir análisis nuevo a Qwen hasta recibir texto verificable.
