# Medición headless — zombis agresivos caminando y ruta global vacía (14-dic-2026)

**Fecha:** 14-dic-2026
**Base canónica:** `feature/autonomous-village` (`bc87dd15`; el fix de build quedó en `2431552b`)
**Entorno:** Windows, JDK 21 (`C:\jdk-21`), Gradle Wrapper 8.8, Minecraft 1.21.1 / NeoForge 21.1.249, servidor dedicado headless (`runServer --nogui`), sin cliente.

## 1. Regresión de build hallada y corregida

Al ejecutar la sonda táctica headless documentada con `-PnavHarness=true`, el primer intento
`tactical-pursuit-runtime-20261214a` inició el servidor (`Done (2.727s)`) pero nunca registró
`[TACTICAL_PROBE]`, no escribió `fin.txt` y fue abortado limpiamente (solo su proceso). La causa
demostrada fue:

- `compileJava` con `-PnavHarness=true` compila los entry points de `com/chipoodle/devilrpg/debug/**`
  en la salida normal;
- el `doLast` añadido el 13-dic borraba `build/classes/java/main/com/chipoodle/devilrpg/debug` también
  en ese build;
- `NavScenarioHarness.class` y `TacticalPursuitRuntimeProbe.class` quedaban ausentes antes de
  `runServer`, así que el arnés nunca se cargó (el lanzador oficial
  `tools/nav/lanzar-nav-harness.ps1` habría fallado en su comprobación de `.class`).

Corrección mínima en `build.gradle` (`2431552b`): la limpieza de `debug/` se omite cuando
`navHarness=true`; el build normal sigue limpiando (verificado: tras el run normal de la sonda de
servidor, `build/classes/java/main/com/chipoodle/devilrpg/debug` no existe).

Verificaciones de la rama del fix:

- `compileJava -PnavHarness=true --rerun-tasks --console=plain` → `BUILD SUCCESSFUL in 37s`, exit 0;
  `NavScenarioHarness.class` y `TacticalPursuitRuntimeProbe.class` presentes.
- `gradlew.bat test -x createMinecraftArtifacts -x processResources --console=plain -Pa2nDiagnostics=true`
  → `BUILD SUCCESSFUL in 2m 27s`, exit 0, 111 líneas `_TEST: OK`, 0 fallos/errores; log
  `build/nav-harness-fix-full-test.log`.

El intento `tactical-pursuit-runtime-20261214a` se conserva como evidencia del fallo de build previo
al fix; es fixture inválido (sin `fin.txt`), no un veredicto de navegación.

## 2. Sonda táctica headless — 17 zombis agresivos reales caminando

- Run: `tactical-pursuit-runtime-20261214b`.
- GameDir aislado: `build/av/tactical-pursuit-runtime-20261214b/game` (superflat, `eula=true`,
  `server-port=0`, `pause-when-empty-seconds=-1`).
- `runServer --nogui` con `-PnavHarness=true` y `devilrpg.tactical.probe.run=true`; sin cliente.
- Fixture: 17 carriles independientes con 17 `FakePlayer` inmóviles y 17 `AggressiveZombieEntity`
  reales; muro BEDROCK por carril para bloquear LOS; ventana de persecución de 100 ticks.
- `fin.txt`:
  `TACTICAL_PASS zombies=17 fakePlayers=17 blockedAfterWall=17 noLosAtEnd=7 losRegainedAtEnd=10 retained=17 active=17 moved=17 progressed=17 alive=17 globalOwners=17 globalSearches=42 resumedGlobalSearches=42 failedGlobalSearches=0 maxTickMs=88.596 p95TickMs=57.953`.

Mediciones por entidad (`summary.json`):

- desplazamiento físico: mínimo 2.000, media 5.964, máximo 8.246 bloques;
- reducción de distancia al objetivo: mínimo 2.163, media 5.787, máximo 7.916;
- 17/17 conservaron target y `PursueTargetGoal` durante los 100 ticks; 17/17 vivos al cierre;
- estados finales: 14 `TRAVERSING`, 3 `PLANNING`;
- 7/17 seguían sin LOS y 10/17 recuperaron visión al flanquear el muro (el criterio exige oclusión
  inicial, retención y avance, no permanecer bloqueados).

Búsquedas globales: 17 propietarios, 42 búsquedas, 42 reanudadas, **0 fallidas**, 0 agotamientos.
Ritmo: máximo entre ticks 88.596 ms (umbral 500), p95 57.953 ms (umbral 250).

Log del run: `[TACTICAL_PROBE] BOOT` a las 15:41:29; `FINISH verdict=PASS` a las 15:41:35;
`Stopping server`; `BUILD SUCCESSFUL in 55s`; exit 0; 0 procesos `java` al terminar. Sin
`IndexOutOfBoundsException`, `NullPointerException`, `IllegalStateException`, `RuntimeException`,
`ERROR` ni `FATAL` (solo coincidencias benignas de nombres de jars `noexception`/`error_prone_annotations`).

## 3. Sonda de servidor dedicado — condición exacta del crash empty-found-route

- Run: `nav-empty-found-route-server-20261214-02`; GameDir aislado
  `build/nav-empty-found-route-server-20261214-02/game` (superflat); `runServer --nogui`; probe
  `NavEmptyRouteServerProbe`; sin cliente ni jugador conectado.
- Plataforma de piedra en `x[-8,8], z[-2,2], y=100`; `AggressiveZombieEntity` real con NoAI;
  llamadas reales a la API de producción `NavPlanner`.
- Resultado en `probe-result.txt` (`RESULT PASS`):
  - **A incremental** (`planGlobalIncremental` + `GlobalSearchHandle`): start `4,101,0` → goal
    `5,101,0`; `exception=none`, `pending=false`, `alcanzoMision=true`, `routeEmpty=true`,
    `expansions=1` → PASS.
  - **B síncrono** (`planGlobal`): mismo start/goal; `exception=none`, `pending=false`,
    `alcanzoMision=true`, `routeEmpty=true` → PASS.
  - **C control** (`planGlobal`): start `-5,101,0` → goal `1,101,0`; `exception=none`,
    `pending=false`, `alcanzoMision=true`, `routeNodes=5` → PASS.
- Log: `Done (1.900s)` (15:42:52), `[NAVSERVER] STARTED level=minecraft:overworld`, los tres casos,
  `RESULT PASS tick=22`, `Stopping server`, `BUILD SUCCESSFUL in 52s`; exit 0; sin excepciones; 0
  procesos `java`.
- La condición reproduce el contrato del fix `d731d8fb`: `start` distinto de `objetivo` pero dentro
  de la región de meta (`esMetaGlobal`); el código previo indexaba `route.get(size - 1)` sobre ruta
  vacía (`IndexOutOfBoundsException`); el actual `globalFoundPosition` devuelve `start` y el servidor
  continúa con normalidad.

## 4. Límites y atribución

- La sonda táctica inyecta FakePlayers como targets; no valida adquisición natural de jugador ni
  cliente visual. Es runtime real del servidor/mod y de los goals productivos.
- La sonda empty-route llama directamente a la API de producción `NavPlanner` en servidor dedicado
  real; no es una campaña A2 de asedio completa y no reabre A2/C4 (Phase55 PASS sigue vigente).
- No se usó cliente; no se tocaron mundos de usuario ni `run/saves`. La evidencia de laboratorio está
  bajo `build/` (ignorado) y se conserva.
- Qwen local no disponible (`llama_status` inalcanzable; MCP Unsloth Studio desconectado); no se
  atribuye revisión independiente.

Evidencia retenida:

- `build/av/tactical-pursuit-runtime-20261214b/` (`fin.txt`, `summary.json`, `metrics.csv`,
  `tick-trace.csv`, `events.log`, `manifest.txt`)
- `build/nav-empty-found-route-server-20261214-02/probe-result.txt` y `game/logs/`
- `build/av/tactical-pursuit-runtime-20261214b-gradle.log`
- `build/nav-empty-found-route-server-20261214-02-gradle.log`
- `build/nav-harness-fix-compile.log` y `build/nav-harness-fix-full-test.log`
- Intento fallido previo conservado: `build/av/tactical-pursuit-runtime-20261214a`

## 5. Conclusión

Los 17 zombis agresivos reales caminaron en servidor dedicado sin cliente: 17/17 tuvieron
desplazamiento ≥2 bloques y reducción de distancia ≥2.16 bloques, con 0 búsquedas globales fallidas
y sin excepciones. La condición exacta del `IndexOutOfBoundsException` que sufrió la penúltima
partida ya no lanza excepción en servidor dedicado (casos A y B PASS; control C PASS). Medición
headless PASS; no se declara PASS de campaña A2 completa.
