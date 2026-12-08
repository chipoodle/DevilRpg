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

### A2N raid — NO RUN (precondiciones pendientes)

- El launcher oficial es `tools/a2n/lanzar-phase55-diagnostico.ps1`, que delega en `lanzar-a2n.ps1`. El script versionado fija `branchExpected=feature/autonomous-village` y exige el árbol rastreado limpio.
- La rama activa es `fix/nav-planner-resumable-zombies`; no se cambió a la rama principal ni se saltó el guard del launcher. Además, AegisDesk en este entorno ejecuta Linux Gradle/Java, no el launcher PowerShell/Windows directamente.
- No hay un `eula.txt` previamente aceptado disponible en el GameDir A2N desechable. No se inició el servidor A2N ni se marcó aceptación de EULA para el usuario.
- Para ejecutar el gate restante se necesita aceptación explícita de la Minecraft EULA y una ruta de ejecución que permita esta rama temática manteniendo la validación de rama/árbol limpio. No se debe cambiar a `feature/autonomous-village`, fusionar ni eludir los guardas solo para conseguir el PASS.

## Reconciliación de estados heredados: guardias y skills

- **Guardias:** no se registra como pendiente de implementación el estado «Asaltando la guarida». La corrección `GuardMarchPolicy` ya está aplicada; el rescate acuático y la prioridad de guardia tienen evidencia estática y runtime documentada (Run K, 15/15). Las pruebas adicionales de regresión de ciclo normal/combate/marcha son cobertura complementaria, no evidencia de que el comportamiento base siga roto.
- **Skills:** no se registra como pendiente la asignación de Mana Pool ni el funcionamiento general del árbol. El subsistema tiene evidencia de `SKILL_CAPABILITY_INTEGRATION_TEST` (416 assertions) y está operativo según el estado vigente comunicado por el usuario. Las notas antiguas sobre ausencia de cliente real son límites históricos de esas pruebas, no un defecto actual que deba reabrirse.
- La optimización de snapshots NBT de minions permanece como propuesta de rendimiento, no como defecto funcional ni tarea bloqueante de esta rama.

## Preservación

No se ejecutó `clean`, reset, stash, borrado de mundos ni modificación de `run/`. Todos los GameDir fueron desechables bajo `build/av/`; los servidores de persecución, traversal y DROP retest se apagaron normalmente. Compilación y suite `gradle test` terminaron PASS.
