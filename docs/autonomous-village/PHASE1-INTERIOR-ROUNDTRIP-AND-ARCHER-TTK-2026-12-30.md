# Fase 1 — Interior a nivel de suelo, round-trip `core_spruce` y matriz de tiempo de baja del arquero (30-dic-2026)

**Rama:** `feature/autonomous-village`  
**Entorno:** Windows local (`D:\Documents\DevilRpg-autonomous`), OpenJDK 21.0.7 (Microsoft), Gradle Wrapper 8.8, Minecraft 1.21.1, NeoForge 21.1.249. Clientes lanzados directamente con la línea preparada por ModDevGradle (`clientRunVmArgs.txt` / `clientRunProgramArgs.txt`) y GameDirs desechables bajo `build/visual-tests/game/`; servidor dedicado headless para la verificación de recarga. Sin AegisDesk, sin entrada sintética (`SendKeys`, clics, ESC, foco) y sin mundo personal.  
**Alcance:** cierra los criterios pendientes de **interior visual a nivel de suelo/circulación**, **round-trip de `core_spruce` en semilla nueva** y **matriz de tiempo de baja del arquero contra salud completa**. La ampliación del tag de biomas se aprobó, ejecutó y validó después (17 biomas; ver `BIOME-TAG-EXPANSION-2026-12-30.md`), con lo que la **Fase 1 queda COMPLETA en sus criterios de aceptación medibles**. La persecución se documenta aparte en `AGGRESSIVE-ZOMBIE-PURSUIT-RUNTIME-2026-12-30.md`.

## 1. Interior visual a nivel de suelo y circulación — PASS

### 1.1 Fixture

- Mundo: copia desechable de `build/visual-tests/world-templates/phase1-review-20261230/VisualWorld` (semilla 42; asentamiento natural `core_dark_oak` en x 2912..2936, y 71..82, z -3696..-3672; chunk 182,-231).
- GameDir: `build/visual-tests/game/phase1-interior-20261230-c`; mundo `saves/VisualWorld`.
- Se vaciaron los tags `load.json`/`tick.json` del datapack `devilrpg-natural-probe` en la copia para que no teleportara la cámara antigua.
- Sonda opt-in nueva: `src/main/java/com/chipoodle/devilrpg/eventsubscriber/client/SettlementInteriorCaptureProbe.java` (`-Ddevilrpg.interiorVisualProbe=true`, `-Ddevilrpg.interiorVisualProbe.root=<dir>`). Usa la consola del servidor integrado con permiso 4 (sin entrada sintética): `gamemode spectator`, `tp` a estaciones a nivel de suelo (pies y 72.0, ojo 73.62), espera 140 ticks por estación (200 extra en la primera), captura el render target con `Screenshot.takeScreenshot` (1280×720) y apaga el cliente. Salida: `verdict=CAPTURED`, `stations=10`, `ticks=1636`.
- **Ajuste de laboratorio declarado:** se ejecuta `setblock 2924 71 -3683 minecraft:campfire[lit=false]` a los 60 ticks de la primera estación para evitar que la columna de humo de la hoguera tapara el patio. La hoguera autoral sigue en su sitio (solo cambia `lit` en la copia desechable). `gamerule sendCommandFeedback false` evita el chat de comandos en las capturas.

### 1.2 Resultado por estación (`build/visual-tests/reports/phase1-interior-20261230-c/`)

| Estación | Coordenadas (x,y,z) / yaw / pitch | Lectura | Veredicto |
|---|---|---|---|
| `courtyard-north-wall` | 2924.5, 72, -3689.5 / 0 / 8 | Patio a nivel de suelo desde el muro norte: hoguera, camino, dos edificios, guardias en el patio, abedul interior y empalizada | **PASS** |
| `courtyard-north-oblique` | 2926.5, 72, -3689.5 / 21 / 10 | Vista oblicua del patio y fachadas, escala de la cerca y paso | **PASS** |
| `courtyard-path` | 2924.0, 72, -3675.5 / 180 / 6 | Camino interior desde la puerta con guardias, tronco de abedul y fachada del edificio izquierdo | **PASS** |
| `courtyard-southwest` | 2917.5, 72, -3674.5 / 217 / 8 | Fachada/door del edificio izquierdo junto al abedul | **PASS** |
| `facade-left-door` | 2918.5, 72, -3674.5 / 180 / 4 | Puerta y ventana del edificio izquierdo a nivel de suelo | **PASS** |
| `facade-right-door` | 2930.5, 72, -3674.5 / 180 / 4 | Puerta del edificio derecho | **PASS** |
| `building-left-interior` | 2918.5, 72, -3683.5 / 0 / 0 | Interior del edificio izquierdo: linterna, barril y puerta | **PASS** |
| `building-right-interior` | 2930.5, 72, -3683.5 / 0 / 0 | Interior del edificio derecho: linterna, puerta y ventana (hierba del terreno asomando en el suelo) | **PASS** |
| `gate-from-inside` | 2924.0, 72, -3674.5 / 0 / 2 | Portón desde dentro con camino y terreno exterior al otro lado | **PASS** |
| `courtyard-east` | 2928.5, 72, -3682.5 / 90 / 4 | **NOT_ACCEPTED**: la cámara quedó dentro del muro oeste del edificio derecho; solo se ven tablones a corta distancia | **NOT_ACCEPTED** |

SHA-256 de las capturas aceptadas (`build/visual-tests/reports/phase1-interior-20261230-c/`):

- `courtyard-north-wall.png` `7dec46e94851d9f964e825948a7b63d0e4d8254316c76fc0d51f324711cb683c`
- `courtyard-north-oblique.png` `f8194d4cb428616dbb68b7871972afc789bc01cfd45b0bee3b87c3c7cb3b9b42`
- `courtyard-path.png` `a5197ca21eef8f9348c9bb7fed68d8ceeba0a63c87e370fff1e5bde0174ce089`
- `courtyard-southwest.png` `16b99b5835cbf8c333acda9f7abe2d4b79271caaaee419c09eba6a0423b01d95`
- `facade-left-door.png` `740ded452d0c819312067662a24e6b778ecdd198f4a518f5d5d44b51c4060b93`
- `facade-right-door.png` `38dbd916088adc908350636c827108d3c4978f375f8d0259d3c093bd1118af05`
- `building-left-interior.png` `c0ba960d28c9f8b06a2c26b3ec768f2abb9dbb5ad2fd4598437cd5871f42b14c`
- `building-right-interior.png` `b000e55ab3501a19a08349c365e98b8e6743cdde9a0d6674c4eaa81a0e9de858`
- `gate-from-inside.png` `0829fcb9802958a94d9f2231dbb5cde0317c672869b7a0b9b44d47d197fde439`
- `courtyard-east.png` (NOT_ACCEPTED) `d355e9c06fd9a23636dfe60d0f260688fb612375232cbb855bc9ffed67493e3e`

Carpetas anteriores conservadas como historia: `phase1-interior-20261230` (chat visible), `phase1-interior-20261230-b` (hoguera aún encendida por ejecutarse el `setblock` antes de cargar el chunk). La carpeta `-c` es la evidencia aceptada.

### 1.3 Hallazgos visuales

- El interior es recorrible a nivel de suelo: patio abierto, camino desde el portón, puertas/ventanas de ambos edificios, interiores con linterna y barril, y los tres guardias presentes en el patio/camino. Las capturas muestran la misma escala y materiales que las vistas exteriores.
- **Abedul dentro del patio:** el mundo natural conserva un tronco de abedul en ~(2925, 72–79, -3678) con copa sobre el camino (visible en `courtyard-north-wall`, `courtyard-north-oblique` y `courtyard-path`). Es terreno/copa preexistentes que la plantilla no limpia; **no bloquea la conectividad principal** (ver §1.4) pero reduce el ancho libre del camino en ese punto. Es una observación de integración con el terreno, no un defecto de colisión.
- **Hierba del terreno dentro del edificio derecho** (matas de `short_grass` en el suelo de tablones, visibles en `building-right-interior`): sin colisión, pero indica que la plantilla no limpia vegetación en todos los interiores. Observación cosmética.
- El portón (`dark_oak_fence_gate`) está cerrado por defecto; el jugador lo abre con clic derecho (botón derecho). Las puertas de los edificios (`spruce_door`) también están cerradas por defecto y se abren normalmente. La auditoría de circulación las trata como abribles.

### 1.4 Circulación — flood-fill over el mundo real (PASS)

Herramienta versionada nueva: `tools/worldgen/settlement_walkability_audit.py` (decodifica `block_states` de las secciones Anvil, busca el suelo en la banda Y 68..74, y hace BFS 4-vecinos con paso ±1 bloque; puertas/portones cerrados tratados como abribles, declarado con `open_doors=True`).

```text
python tools/worldgen/settlement_walkability_audit.py build/visual-tests/world-templates/phase1-review-20261230/VisualWorld \
  --bbox 2914 71 -3694 2934 82 -3672 --start 2923,-3673 \
  --target courtyard_north=2924,-3688 --target courtyard_south=2924,-3679 \
  --target building_left=2918,-3684 --target building_right=2930,-3684
```

Resultado (mismo en `build/tmp/walkability-template-42.txt`):

- `chunks_loaded=613`, `walkable_columns=414`, `start=(2923,-3673)`, **`reached=391/414`** con `open_doors=True`.
- Objetivos alcanzables: `courtyard_north (2924,-3688)`, `courtyard_south (2924,-3679)`, `building_left (2918,-3684)` y `building_right (2930,-3684)` — los cuatro `reachable=True`, suelo Y=71.
- `unreachable_count=23` en todo el bbox; de ellas 9 quedan dentro de la empalizada (columnas pegadas a muros/repisas en x=2921 y x=2927, y=71) y el resto está fuera de la muralla. Ninguna corta el recorrido portón→patio→hoguera→puertas→interiores.
- La conclusión «circulación interna conectada (con puertas/portones abribles)» queda respaldada por datos del mundo real y por las capturas; no se afirma que las puertas estén abiertas por defecto.

## 2. Round-trip natural de guardias `core_spruce` en semilla nueva — PASS

### 2.1 Escenario

- Semilla nueva `1000003` (mundo de laboratorio headless `build/overlap-lab/settle-seed-1000003-20261230`). Asentamiento `core_spruce|NONE` en chunk `(114,98)`, bbox `[1824,67,1568 .. 1848,78,1592]` (pieza en (1824,67,1568)).
- **Hallazgo de fixture:** los chunks generados solo con `forceload` en el servidor dedicado sin jugador **no serializaron las entidades de estructura** (0 guardias en `entities/*.mca`; 431 entidades del mundo presentes). Las entidades creadas por `StructureTemplate` solo se persisten cuando el chunk está en estado entity-ticking con un jugador real cerca. Por eso el round-trip se hace con visita de cliente real (integrated server) y no solo con `forceload`.
- Copia desechable: `build/visual-tests/game/guard-roundtrip-1000003-core_spruce/` con `saves/world`; en la copia se eliminaron `region/r.3.3.mca`, `entities/r.3.3.mca` y `data/chunks.dat` para que la región objetivo se regenere con el jugador cerca (las 3 entidades se crean de nuevo desde la estructura).
- Sonda opt-in nueva: `src/main/java/com/chipoodle/devilrpg/eventsubscriber/client/SettlementGuardRoundTripClientProbe.java` (`-Ddevilrpg.guardRoundTripProbe=true`, `root`, `label`, `x/y/z`, `settleTicks`). Teletransporta al jugador en spectator a (1836.5, 88, 1580.5) (junto al asentamiento, dentro de 64 bloques de los 3 guardias), espera 500 ticks, ejecuta `save-all flush` (flujo `All chunks are saved`) y detiene el cliente.
- Logging opt-in del lado servidor en `GuardRuntimeEvents.onEntityJoin`: `-Ddevilrpg.guardJoinProbe=true` registra `[GUARD JOIN] uuid=… loadedFromDisk=… role=… post=… pos=… combatGoals=…` después de `GuardService.installGuardRuntime`.

### 2.2 Evidencia

Visita (`label=visit`; `logs/latest.log` del GameDir; copia en `build/tmp/guard-roundtrip-visit-joins.txt`):

```text
[GUARD JOIN] uuid=7e80f43d-1b6b-447a-a8a3-7ee0faaf0950 loadedFromDisk=false role=0 post=0 pos=BlockPos{x=1834, y=68, z=1580} combatGoals=1
[GUARD JOIN] uuid=8af23613-8d1f-4646-8a62-971b5e869f60 loadedFromDisk=false role=1 post=1 pos=BlockPos{x=1838, y=68, z=1580} combatGoals=1
[GUARD JOIN] uuid=7f9c49b3-f3c1-4f16-943a-bed7804f18d6 loadedFromDisk=false role=0 post=2 pos=BlockPos{x=1836, y=68, z=1586} combatGoals=1
```

Resultado de la visita: `verdict=VISITED`, `label=visit; settleTicks=500; flushWait=100`, `exit=0`; el log registra `ThreadedAnvilChunkStorage: All dimensions are saved`. El MCA de entidades de la copia contiene los 3 `minecraft:villager` con `NeoForgeData.DevilRpgGuardia=1`, roles 0/1/0, puestos 0/1/2, armadura de cuero completa, espada de madera + escudo en los espadachines, arco en el arquero (con `DevilRpgGuardiaDotacion=1` y flechas en inventario), mismo UUID y posiciones.

Recarga en **otro JVM** (servidor dedicado headless sobre una copia del mundo guardado, `build/overlap-lab/guard-roundtrip-verify-1000003`, `-Ddevilrpg.guardJoinProbe=true`, consola stdin `forceload add 1728 1472 1920 1664`, espera, `save-all flush`, `stop`; copia en `build/tmp/guard-roundtrip-verify-joins.txt`):

```text
[GUARD JOIN] uuid=7e80f43d-1b6b-447a-a8a3-7ee0faaf0950 loadedFromDisk=true role=0 post=0 pos=BlockPos{x=1834, y=68, z=1580} combatGoals=1
[GUARD JOIN] uuid=8af23613-8d1f-4646-8a62-971b5e869f60 loadedFromDisk=true role=1 post=1 pos=BlockPos{x=1838, y=68, z=1580} combatGoals=1
[GUARD JOIN] uuid=7f9c49b3-f3c1-4f16-943a-bed7804f18d6 loadedFromDisk=true role=0 post=2 pos=BlockPos{x=1836, y=68, z=1586} combatGoals=1
```

`TOTAL joins: 3`, `exit: 0`. **Mismos UUID, roles y puestos que en la visita, `loadedFromDisk=true` y exactamente un `GuardCombatGoal` por guardia.**

- Con esto el round-trip natural queda cubierto en `core_dark_oak` (semilla 42, evidencia previa) y **`core_spruce` (semilla 1000003, esta evidencia)**. La limitación de que `forceload` sin jugador no persiste entidades de estructura queda registrada para futuros arneses (usar jugador real/FakePlayer entity-ticking, no solo `forceload`).

## 3. Matriz de precisión y tiempo de baja del arquero contra salud completa — MEDIDA (criterio cubierto)

### 3.1 Ejecución

- Sonda existente ampliada de forma opt-in y compatible: `GuardArcherAccuracyRuntimeProbe` acepta ahora `-Ddevilrpg.guardArcherAccuracyProbe.targetHealth` (default 1000), `…distances` (default 7.0,12.0,15.5,18.0), `…observationTicks` (default 700) y registra por ensayo `deathTick` y `deathByArcherArrow`. Sin cambios en `GuardCombatGoal` ni en el balance.
- Ejecución nueva: GameDir desechable `build/visual-tests/game/guard-archer-ttk-20261230` (copia del mundo de laboratorio de la semilla 42, con `playerdata` eliminada y el datapack de cámaras desactivado para que el jugador aparezca en el spawn mundial, lejos del asentamiento — sin guardias externos). Propiedades: `targetHealth=20.0`, `observationTicks=1400`, `distances=7.0,12.0,15.5`; 3 réplicas por distancia = 9 ensayos.
- Reporte: `build/visual-tests/reports/guard-archer-ttk-20261230/guard-archer-accuracy-report.txt` y traza de eventos. Resultado del probe: `GUARD_ARCHER_ACCURACY_RUNTIME MEASURED`, `playerCreative=false`, `difficulty=NORMAL`, `doMobSpawning=false`, `settleTicks=60`, `observationTicks=1400`. Objetivo Zombie sin IA de 20 HP. Todos los `otherDamageEvents=0` (no hay guardias ajenos en la fixture).

### 3.2 Resultados

| Distancia planificada | Ensayos | Bajas por flecha del arquero | Flechas | Impactos atribuidos | Precisión agrupada | Daño del arquero | TTK por ensayo (ticks → s) | Mediana TTK | Objetivo vivo tras 1400 ticks |
|---:|---:|---:|---:|---:|---:|---:|---|---:|---|
| 7.0 | 3 | 2/3 | 125 | 9 | 7.2 % | 57.07 | 1140→57.0 s; 1321→66.0 s; (sin baja) | 61.5 s | 1 (13.112 HP tras 45 flechas y 1 impacto) |
| 12.0 | 3 | 3/3 | 80 | 12 | 15.0 % | 70.85 | 587→29.4 s; 737→36.9 s; 1039→52.0 s | 36.9 s | 0 |
| 15.5 | 3 | 3/3 | 38 | 12 | 31.6 % | 72.82 | 296→14.8 s; 537→26.9 s; 296→14.8 s | 14.8 s | 0 |
| **Total** | **9** | **8/9** | **243** | **33** | **13.6 %** | **200.74** | — | — | **1** |

- Las 8 bajas tuvieron `deathByArcherArrow=true` y `otherDamageEvents=0`: todas las muertes fueron causadas por flechas del arma del arquero; no hubo daño cuerpo a cuerpo ni de terceros.
- A 7 bloques el arquero retrocede hasta ~8.35 bloques (banda mínima de `GuardArcherRangePolicy` = 8) y su precisión cae (7.2 %) con TTK largos o sin baja en 70 s; a 15.5 bloques se acerca a ~14.73 (banda máxima = 15) y su precisión sube al 31.6 % con bajas en 15–27 s; a 12 bloques se mantiene y logra 15 % (29–52 s).
- La distancia de 18 bloques (usada en la matriz de 1000 HP previa) queda fuera de `AWARENESS = 16.0` de `GuardCombatGoal`: no hay adquisición por diseño (0 disparos en los 3 ensayos de la matriz de 1000 HP). No forma parte de la matriz de tiempo de baja.
- **Comparación con la matriz de 1000 HP (29-dic):** aquella midió precisión sin muerte (objetivo 1000 HP) y su ensayo de 12 bloques rep2 registró 33 eventos de daño `direct=villager` de un aldeano `f852cb34…` que **no era ninguno de los 12 guardias del probe** (contaminación por un guardia externo del mundo). En la ejecución nueva, con el jugador en el spawn mundial y sin asentamientos cerca, todos los `otherDamageEvents=0`; la matriz de 20 HP es la referencia limpia para precisión/tiempo de baja.
- **Clasificación:** criterio de «matriz repetida de precisión/tiempo de baja del arquero en supervivencia contra salud completa» **cubierto con datos (MEDIDO)**. El arquero mata por flecha a 8/9 objetivos de 20 HP en 70 s; el caso 7.0 rep1 no mata en la ventana. No se declara un PASS/FAIL de *balance* (el diseño no fija umbrales de TTK para el prototipo); si se quiere ajustar dispersión/daño/cooldown/alcance, es una decisión de producto explícita y no se ha tocado nada en este bloque.

## 4. Archivos y herramientas tocados (sin cambios de balance)

- `src/main/java/com/chipoodle/devilrpg/eventsubscriber/client/SettlementInteriorCaptureProbe.java` (nueva, opt-in)
- `src/main/java/com/chipoodle/devilrpg/eventsubscriber/client/SettlementGuardRoundTripClientProbe.java` (nueva, opt-in)
- `src/main/java/com/chipoodle/devilrpg/guard/GuardRuntimeEvents.java` (log opt-in `devilrpg.guardJoinProbe`; sin cambio de comportamiento por defecto)
- `src/main/java/com/chipoodle/devilrpg/guard/GuardArcherAccuracyRuntimeProbe.java` (propiedades opt-in de salud/distancias/ticks y campos `deathTick`/`deathByArcherArrow`; defaults conservan la matriz de 1000 HP)
- `src/main/java/com/chipoodle/devilrpg/entity/AggressiveZombiePursuitRuntimeProbe.java` (nueva, opt-in; ver informe de persecución)
- `tools/worldgen/settlement_walkability_audit.py` (nueva herramienta read-only de circulación)
- Sin cambios en `GuardCombatGoal`, balance, `src/main/resources`, worldgen JSON/NBT ni entidades productivas.
- **Validación Gradle (30-dic-2026):** `compileJava compileTestJava guardContractTest guardRuntimeTest militarySettlementWorldgenContractTest militarySettlementPlacementDistributionTest` → `BUILD SUCCESSFUL in 1m 13s` (GuardContract 36, GuardRuntimeIntegration 214, MilitarySettlementWorldgen 136, PlacementDistribution 40,386 assertions); `lint` estricto → `BUILD SUCCESSFUL in 57s` (Checkstyle main 497 archivos / 0 errores; test 142 / 0 errores; requirió descarga online de Checkstyle 14.5.0 porque la caché offline no la tenía).
