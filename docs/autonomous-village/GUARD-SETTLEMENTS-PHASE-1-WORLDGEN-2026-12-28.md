# Fase 1 — Worldgen de asentamientos militares (prototipo inicial)

**Fecha de trabajo:** 28-dic-2026  
**Rama:** `feature/autonomous-village`  
**Estado:** FASE 1 IN_PROGRESS — prototipo y colocación manual PASS; contratos estáticos PASS; `random_spread` PASS (8 semillas / 13,448 candidatos / 40,386 assertions); 17 `StructureStart` observados en tres muestras; gap local mínimo observado 1,088 bloques; materialización física de `core_spruce` y `core_dark_oak` PASS en copias desechables. Revisión visual detallada, terreno/biomas y exclusiones globales siguen pendientes.  
**Alcance de este documento:** registra el primer registro de estructura, el placement, el pool de plantillas, las dos plantillas NBT y la cobertura automatizada. No declara cerrada la Fase 1.

## 1. Resultado implementado

Se añadió el primer asentamiento propio de DevilRPG. La estructura es independiente de las aldeas vanilla y se registra bajo el namespace del mod.

Recursos productivos creados:

| Recurso | Responsabilidad |
|---|---|
| `data/devilrpg/worldgen/structure/military_settlement.json` | Declara la estructura Jigsaw y su punto de inicio. |
| `data/devilrpg/worldgen/structure_set/military_settlements.json` | Controla distribución determinista, separación y exclusión de aldeas vanilla. |
| `data/devilrpg/worldgen/template_pool/military_settlement/main.json` | Selecciona entre dos layouts/paletas. |
| `data/devilrpg/tags/worldgen/biome/has_structure/military_settlement.json` | Lista los biomas elegibles, sin reemplazar tags de otros datapacks. |
| `data/devilrpg/structure/military_settlement/core_spruce.nbt` | Plantilla de paleta de abeto. |
| `data/devilrpg/structure/military_settlement/core_dark_oak.nbt` | Variante de distribución y paleta de roble oscuro. |

No se modifica `minecraft:villages`, ni se reemplazan estructura-sets, pools o plantillas vanilla. No se reactivan `VillageGenerator`, `VillageManager` ni la simulación antigua de aldeas.

## 2. Registro de estructura

La estructura se registra como:

- ID de estructura: `devilrpg:military_settlement`.
- ID de structure set: `devilrpg:military_settlements`.
- Start pool: `devilrpg:military_settlement/main`.
- Tipo: `minecraft:jigsaw`.
- Paso: `surface_structures`.
- Proyección de inicio: `WORLD_SURFACE_WG`.
- Tamaño de expansión Jigsaw: 1 (un único elemento raíz en el prototipo).
- Distancia máxima al centro: 64 bloques.
- Adaptación de terreno: `beard_thin`.
- `use_expansion_hack`: false.

La plantilla raíz mide 25×12×25 bloques. La estructura aún no genera módulos Jigsaw enlazados entre sí; el pool escoge una plantilla completa como única pieza raíz. La modularización de torres, puestos y barracones puede llegar después si la revisión visual justifica dividirla.

## 3. Distribución y exclusiones

El structure set utiliza:

| Parámetro | Valor inicial |
|---|---:|
| Placement | `minecraft:random_spread` |
| Spread type | `linear` |
| `spacing` | 80 chunks |
| `separation` | 40 chunks |
| Salt | 14272635 |
| Exclusion zone | `minecraft:villages` |
| Exclusion `chunk_count` | 10 |

Los valores 80/40 son la primera propuesta de baja densidad aprobada para experimentar, no una garantía de distancia euclidiana mínima. La distribución se repite según las regiones internas de `random_spread`; falta medir ubicaciones generadas en mapas amplios y varias semillas, y determinar si la cuadrícula de regiones resulta perceptible.

La exclusión actual sólo declara `minecraft:villages`. No debe afirmarse que el prototipo evita mansiones, puestos de saqueadores, monumentos, trial chambers u otras estructuras mayores hasta añadir y probar esas exclusiones. Tampoco se ha añadido un validador custom de pendientes, agua, altura, terreno utilizable o cercanía a estructuras distintas de las aldeas.

## 4. Biomas elegibles

El tag se compone con `replace: false` y acepta inicialmente:

- `minecraft:plains`
- `minecraft:sunflower_plains`
- `minecraft:forest`
- `minecraft:flower_forest`
- `minecraft:birch_forest`
- `minecraft:old_growth_birch_forest`
- `minecraft:taiga`
- `minecraft:old_growth_pine_taiga`
- `minecraft:old_growth_spruce_taiga`

Océanos, océanos profundos, ríos, pantanos y manglares no están incluidos. La lista es un primer filtro por bioma, no una garantía de que cada candidato tenga una parcela plana o transitable. La adecuación del relieve debe revisarse en mundo real antes de ampliar biomas.

## 5. Contenido de las plantillas

Ambas plantillas tienen dimensiones 25×12×25 y DataVersion 3955 (Minecraft 1.21.1).

| Variante | Bloques registrados | Estados de paleta | Entidades |
|---|---:|---:|---:|
| Abeto | 1,089 | 21 | 3 |
| Roble oscuro | 1,087 | 21 | 3 |

Contenido estructural de ambas variantes:

- Perímetro octogonal de empalizada con base de piedra, postes y tramos de madera.
- Entrada reforzada de dos bloques.
- Cuatro torres de vigilancia en los extremos del perímetro.
- Dos edificios: barracón y almacén/arsenal.
- Patio interior con camino, fogata y luminarias.
- Barriles decorativos para sugerir suministro.
- Dos variantes de posición relativa de los edificios y dos paletas de madera.

Las estructuras se colocan con proyección rígida. Las plantillas no deben tener como objetivo aplanar una región grande del mundo. El prototipo está escrito como una única pieza; todavía falta revisar si puertas, tejados, torres, pasos y suelo quedan utilizables sobre diferentes alturas de terreno.

## 6. Guardias serializados en las estructuras

Cada plantilla almacena tres entidades `minecraft:villager`:

| Puesto | Rol persistido | Cantidad por asentamiento |
|---|---|---:|
| 0 | Espadachín (`DevilRpgGuardiaTipo=0`) | 1 |
| 1 | Arquero (`DevilRpgGuardiaTipo=1`) | 1 |
| 2 | Espadachín (`DevilRpgGuardiaTipo=0`) | 1 |

Cada entidad se almacena como persistente y lleva:

- `id=minecraft:villager`
- `PersistenceRequired=1`
- `VillagerData.type=minecraft:plains`
- `VillagerData.profession=minecraft:none`
- `NeoForgeData.DevilRpgGuardia=1`
- `NeoForgeData.DevilRpgGuardiaTipo=0|1`
- `NeoForgeData.DevilRpgGuardiaPuesto=0|1|2`

La clave real de datos persistentes de entidad en NeoForge 21.1.249 es `NeoForgeData`, no `ForgeData`. Se contrastó con el fuente incluido en `neoforge-21.1.249-sources.jar` y con el test de serialización de entidad real. Esta distinción es crítica: una entidad con la clave incorrecta aparecería como aldeano vanilla y no activaría el runtime de guardia.

Al entrar en el mundo, `GuardRuntimeEvents.onEntityJoin` debe reconocer el marcador y `GuardService.installGuardRuntime` debe restaurar goal, atributos y dotación sin duplicar el goal ni reponer flechas consumidas. La prueba headless de guardias cubre esta integración por separado.

## 7. Verificación automatizada añadida

Se creó `src/test/java/com/chipoodle/devilrpg/world/MilitarySettlementWorldgenContractTest.java`, y la tarea Gradle:

`militarySettlementWorldgenContractTest`

El contrato valida los JSON de estructura, placement, exclusión de aldeas, biomas, template pool, DataVersion, dimensiones NBT, bloques clave y las tres entidades de ambas plantillas. Resultado observado:

`MILITARY_SETTLEMENT_WORLDGEN_TEST: OK (124 assertions)`

En la misma ejecución focal se ejecutó también:

`GUARD_RUNTIME_INTEGRATION_TEST: OK (102 assertions)`

La ejecución focal original terminó `BUILD SUCCESSFUL in 1m 22s` con Java 21 y Gradle Wrapper 8.8. Después se amplió la prueba `GuardRuntimeIntegrationTest` para abrir ambos NBT empaquetados y recrear sus seis entidades con `EntityType.create`; la repetición pasó `GUARD_RUNTIME_INTEGRATION_TEST: OK (102 assertions)`, `BUILD SUCCESSFUL in 1m 42s`. Finalmente se ejecutó el gate agregado completo `policyTest`, ya con dependencias `guardRuntimeTest` y `militarySettlementWorldgenContractTest`: resultado **PASS**, `BUILD SUCCESSFUL in 6m 18s`, 7 tareas (3 ejecutadas, 4 UP-TO-DATE). Dentro del gate se volvieron a ejecutar `GUARD_RUNTIME_INTEGRATION_TEST: OK (102 assertions)` y `MILITARY_SETTLEMENT_WORLDGEN_TEST: OK (124 assertions)`, más la matriz histórica completa de políticas (navegación, combate, aldeas, generación, asedio, guardias, skills/plantas y kiosco), sin fallos. Se omitió `:createMinecraftArtifacts` de forma explícita porque los artefactos de NeoForge 21.1.249 ya estaban preparados. La redirección de recursos procesados a `/tmp/aegisdesk-build-output/devilrpg/resources/main` evitó el fallo POSIX 0777 del volumen Windows-backed.

### Compatibilidad del contenedor AegisDesk

El montaje Windows-backed de `/workspace` puede fallar cuando Gradle intenta copiar el directorio `assets` con permiso POSIX 0777, aun cuando `filePermissions` y `dirPermissions` estén declarados. La salida de recursos procesados de AegisDesk se redirige a:

`/tmp/aegisdesk-build-output/devilrpg/resources/main`

La condición detecta tanto el Gradle home de AegisDesk habitual (`/tmp/aegisdesk-home`) como el Gradle home aislado del cliente visual (`build/visual-tests/gradle-user-home`). Los recursos fuente permanecen dentro del repo; sólo la salida generada se aparta al FS Linux.

## 8. Límites actuales: qué no está probado todavía

## 8. Verificación runtime real en cliente (28-dic-2026)

Se ejecutó la versión de NeoForge 21.1.249 / Minecraft 1.21.1 en Xvfb :90, OpenGL Mesa llvmpipe 4.6, con un GameDir y copia de `VisualWorld` desechables. La partida llegó a `worldReady=true`, servidor integrado y jugador conectado.

Un datapack de diagnóstico habilitado en `level.dat` ejecutó ambas colocaciones y escribió una línea de chat con el resultado:

```
WORLDGEN: template=1 structure=1 villagers=8
```

Interpretación:
- `template=1`: Minecraft colocó la plantilla NBT `core_spruce`.
- `structure=1`: Minecraft generó la estructura registrada `devilrpg:military_settlement` a través del punto Jigsaw.
- `villagers=8`: dos aldeanos de control invocados por el harness más seis aldeanos de las dos colocaciones (tres por plantilla/estructura).

La prueba además guardó estas etiquetas de control en el jugador: `drpg_template_success`, `drpg_structure_success`, `drpg_probe_generated_villagers_seen`, `drpg_probe_guard_seen` y `drpg_probe_vanilla_seen`. El scoreboard contó exactamente 8 aldeanos dentro del radio: dos de control (vanilla y guardia) más los tres guardias serializados en la plantilla y los tres de la estructura Jigsaw. La captura inspeccionada muestra la fortaleza ya colocada y un aldeano con dotación de guardia.

Evidencia:
- Sesión cliente: `d2e3c865-2a0c-42fe-bd39-be6767ce32b2`; llegó a `worldReady=true`, `integratedServerStarted=true`, `playerJoinedGame=true`, después se detuvo preservando la copia desechable.
- Captura: `build/visual-tests/captures/guard-phase1-entity-probe/phase1-entities-live-check-20261228-063308-019-b353548b.png`.
- Log: `build/visual-tests/logs/guard-phase1-entity-probe/minecraft.log`.

Esto prueba registro y colocación manual Jigsaw en el mundo de laboratorio, así como la instanciación de las entidades incluidas. **No prueba generación natural aleatoria** ni las exclusiones frente a todas las estructuras vanilla.

## 9. Límites actuales: qué no está probado todavía

No cerrar la Fase 1 por el simple hecho de que la estructura ya pueda colocarse. Faltan:

1. Comprobar de forma independiente el renderer vanilla de un aldeano no guardia junto al renderer del guardia; el harness confirmó presencia, pero la captura no es aún una comparativa visual controlada.
2. Confirmar que los guardias permanecen persistentes tras un apagado normal y reapertura del mundo (la sesión automatizada terminó al detener el proceso de cliente).
3. Verificar que los tres guardias de cada asentamiento conservan identidad, equipo y goal únicos después de una carga real del chunk; la prueba headless cubre el NBT y el GoalSelector, pero la combinación de aparición + persistencia en mundo requiere una pasada adicional.
4. Inspeccionar la apariencia completa con luz diurna y revisar empalizada, puerta, altura/paso de torres, distribución, colisiones, accesibilidad, relieve y orientación.
5. Probar generación natural en mundos nuevos y chunks nuevos; `/place structure` por sí solo no valida la selección natural de posiciones.
6. Medir distribución y distancias en varias semillas y un área amplia. Comprobar si `random_spread` deja una pauta visible.
7. Revisar solapamiento con estructuras vanilla distintas de aldeas y con terreno no apto.
8. Confirmar determinismo al regenerar la misma semilla y variación en distintas semillas.
9. Mantener `policyTest` como gate requerido de cada cambio de worldgen. En esta continuación la invocación agregada agotó 900 s; las dependencias nuevas y las clases restantes se ejecutaron en dos segmentos exitosos (ver sección 11.3), sin declarar PASS de una sola invocación.

Hasta completar los puntos pendientes, el estado correcto es **COLOCACIÓN MANUAL PASS / FASE 1 IN_PROGRESS**.

## 10. Siguiente secuencia recomendada para cualquier IA

1. Leer este documento, el diseño maestro y la bitácora.
2. Comprobar la rama canónica `feature/autonomous-village`, HEAD y `git status`; no crear ramas.
3. Ejecutar `policyTest` con Java 21 y Gradle 8.8 usando el directorio temporal de recursos en AegisDesk.
4. Ampliar la prueba de `LocateCommand` con una cuadrícula de regiones vecinas y medir la separación entre `StructureStart` realmente serializados, no solo candidatos ni distancia al spawn.
5. Comprobar exclusiones respecto de estructuras vanilla además de aldeas y validar relieve, accesibilidad, colisiones y orientación.
6. Preparar carga normal/reapertura de mundo desechable para confirmar identidad, equipo y goal de los tres guardias de cada asentamiento; comparar renderer vanilla/guardia en condiciones controladas.
7. Inspeccionar ambas variantes con luz diurna y actualizar este documento, bitácora, estado y pendientes con evidencias PASS/FAIL/NOT_RUN.

No reclutar guardias ni implementar seguimiento/compañero en esta fase. Eso pertenece a Fase 2/3 y depende de cerrar el contrato de worldgen y revisar la experiencia visual.

## 11. Revalidación de distribución y worldgen natural (28-dic-2026, continuación)

**Referencia:** rama `feature/autonomous-village`, HEAD corto `14b41082` al inicio de la continuación. Se conservaron sin cambios los artefactos y mundos de laboratorio que ya existían.

### 11.1 Contrato real de `random_spread`

Se reejecutó `gradle --no-daemon militarySettlementPlacementDistributionTest` con Java 21 y Gradle Wrapper 8.8. Resultado más reciente: **PASS**, `BUILD SUCCESSFUL in 1m 14s` (el resultado anterior había sido 2m 52s).

- 40,386 assertions.
- Ocho semillas: 1, 2, 3, 42, 123456789, 8726948112533154197, 20261228 y 20261229.
- 13,448 candidatos calculados por la implementación real de Minecraft (1,681 regiones por semilla).
- Determinismo por semilla/región, variación entre semillas, cobertura de los cuatro cuadrantes y límites de cada región: PASS.
- Separación mínima observada entre candidatos de regiones adyacentes: 41 chunks.

**Alcance:** esta prueba ejecuta `RandomSpreadStructurePlacement.getPotentialStructureChunk` de Minecraft 1.21.1. Comprueba el algoritmo y sus coordenadas candidatas; no crea terreno, no valida biomas, no demuestra que cada candidato se convierta en `StructureStart` y no mide por sí sola la separación euclidiana entre estructuras finalmente aceptadas. Los 41 chunks son una medición de candidatos, no una garantía global de distancia entre asentamientos generados.

### 11.2 Localización natural en mundos desechables

Se inspeccionaron `level.dat`, logs y archivos Anvil `.mca` de cinco GameDirs aislados con la dimensión Overworld. No se considera PASS únicamente la salida de `/locate`: cada caso de la tabla tiene un `StructureStart` serializado en región con id `devilrpg:military_settlement` y una pieza `minecraft:jigsaw` que referencia una de las plantillas reales.

| Semilla | Start chunk | Plantilla / rotación | Posición de pieza (x,y,z) | Bounding box (x min..max, y min..max, z min..max) | Distancia desde spawn |
|---:|---:|---|---|---|---:|
| `123456789` | `(-46,-73)` | `core_dark_oak` / NONE | `(-736,86,-1168)` | `[-736,86,-1168, -712,97,-1144]` | 1,381 bloques |
| `987654321` | `(-152,-157)` | `core_spruce` / CLOCKWISE_90 | `(-2432,62,-2512)` | `[-2456,62,-2512, -2432,73,-2488]` | 3,496 bloques |
| `20261228` | `(17,26)` | `core_spruce` / NONE | `(272,68,416)` | `[272,68,416, 296,79,440]` | 497 bloques |
| `42` | `(-74,82)` | `core_spruce` / CLOCKWISE_180 | `(-1184,62,1312)` | `[-1208,62,1288, -1184,73,1312]` | 1,767 bloques |
| `20261229` | `(24,10)` | `core_spruce` / NONE | `(384,75,160)` | `[384,75,160, 408,86,184]` | 416 bloques |

Las cinco piezas tienen bounding box de 25×12×25 bloques. Las distancias se calcularon desde el spawn horizontal `(0,0)` hasta el origen de la pieza serializada; coinciden con el resultado entero de la sonda `/locate structure` en los casos numéricos. El valor de esa orden está en **bloques**; el nombre histórico `locate_distance_chunks` era incorrecto.

Evidencia de logs/GameDirs:
- `123456789`: `build/visual-tests/logs/settlement-natural-seed-1-reprobe/minecraft.log`; GameDir `build/visual-tests/game/settlement-natural-seed-1-reprobe`; copia aislada del mundo original con la función/tag de carga y tick reparados solo en el datapack de prueba. `level.dat` confirma la semilla. Original intacto.
- `987654321`: `build/visual-tests/logs/settlement-natural-seed-2/minecraft.log`; GameDir `build/visual-tests/game/settlement-natural-seed-2`; captura `build/visual-tests/captures/settlement-natural-seed-2/natural-seed-2-inspected-20261228-073538-816-cb990b70.png`.
- `20261228`: `build/visual-tests/logs/settlement-natural-seed-3/minecraft.log`; GameDir `build/visual-tests/game/settlement-natural-seed-3`.
- `42`: `build/visual-tests/logs/settlement-natural-seed-4/minecraft-retry.log`; GameDir `build/visual-tests/game/settlement-natural-seed-4`.
- `20261229`: `build/visual-tests/logs/settlement-natural-seed-5/minecraft.log`; GameDir `build/visual-tests/game/settlement-natural-seed-5`; captura `build/visual-tests/captures/settlement-natural-seed-5/seed5-after-locate-window-20261228-084742-580-20ac98ce.png`.

### 11.2.1 Cinco `StructureStart` en una sola partida

Una sesión multipunto ya existente, `settlement-natural-seed-4-multiprobe` (semilla `42`, sesión AegisDesk `9d694741-26e9-41fa-9400-4d58fc358432`), ejecutó cinco búsquedas desde spawn y posiciones cardinales separadas 16,000 bloques. El log registró distancias de `/locate` de `1767`, `1865`, `3391`, `1499` y `1732` bloques. La inspección de `region/*.mca` confirmó cinco `StructureStart` de `devilrpg:military_settlement` en la misma dimensión y mundo:

| Start chunk | Posición de pieza (x,y,z) | Plantilla / rotación |
|---:|---:|---|
| `(-74,82)` | `(-1184,62,1312)` | `core_spruce` / CLOCKWISE_180 |
| `(-927,199)` | `(-14832,63,3184)` | `core_spruce` / COUNTERCLOCKWISE_90 |
| `(-72,1060)` | `(-1152,69,16960)` | `core_dark_oak` / CLOCKWISE_90 |
| `(39,-1101)` | `(624,71,-17616)` | `core_spruce` / NONE |
| `(892,-44)` | `(14272,79,-704)` | `core_spruce` / COUNTERCLOCKWISE_90 |

La menor separación por origen de chunk entre esos cinco starts es aproximadamente **861 chunks / 13,776 bloques**. Es una medición observada en esta muestra de cinco sondas remotas; no constituye el mínimo global ni prueba el caso de regiones vecinas. Sí demuestra que la colocación natural puede producir múltiples `StructureStart` guardados en una misma partida y que ambas plantillas aparecen con distintas rotaciones.

La evidencia natural en cinco semillas y diecisiete `StructureStart` serializados en las tres muestras confirma que el generador crea starts reales, no solo candidatos ni `/place structure`. La separación local observada en la cuadrícula de semilla 42 es 1,088 bloques entre bounding boxes de dos starts en regiones adyacentes. **No cierra** relieve y adaptación al terreno en una muestra amplia, separación mínima global, solapamiento con mansiones/puestos/monumentos/trial chambers, inspección visual completa ni persistencia de guardias tras guardar y recargar el mundo.

### 11.2.2 Cuadrícula 5×5 de regiones vecinas (semilla 42)

Se creó un mundo desechable independiente `settlement-natural-seed-4-local-grid`, con `level.dat` verificado como `SEED=42`. El datapack temporal ejecutó 25 consultas `/locate structure devilrpg:military_settlement` desde centros de región separados 1,280 bloques (80 chunks), en una cuadrícula 5×5. Los valores son distancia horizontal devuelta por `/locate`, en **bloques**:

| z \ x | -1,920 | -640 | 640 | 1,920 | 3,200 |
|---:|---:|---:|---:|---:|---:|
| -1,920 | 4,602 | 3,795 | 3,172 | 2,034 | 1,799 |
| -640 | 3,621 | 2,551 | 3,528 | 3,666 | 1,591 |
| 640 | 754 | 1,797 | 1,943 | 3,175 | 1,261 |
| 1,920 | 754 | 815 | 1,922 | 3,162 | 1,981 |
| 3,200 | 1,961 | 2,551 | 2,625 | 3,633 | 2,966 |

Después de guardar y detener normalmente el cliente, se inspeccionaron los archivos `region/*.mca`: **855 chunks leídos, 7 `StructureStart` militares y 0 starts vanilla** dentro de los chunks de región leídos por esta sonda. La semilla y las piezas serializadas fueron comprobadas en NBT:

| Start chunk | Región 80×80 | Plantilla / rotación | Bounding box horizontal (x min..max, z min..max) |
|---:|---:|---|---|
| `(-74,82)` | `(-1,1)` | `core_spruce` / CLOCKWISE_180 | x `[-1208,-1184]`, z `[1288,1312]` |
| `(-145,80)` | `(-2,1)` | `core_spruce` / NONE | x `[-2320,-2296]`, z `[1280,1304]` |
| `(-283,117)` | `(-4,1)` | `core_spruce` / CLOCKWISE_180 | x `[-4552,-4528]`, z `[1848,1872]` |
| `(91,350)` | `(1,4)` | `core_spruce` / CLOCKWISE_180 | x `[1432,1456]`, z `[5576,5600]` |
| `(106,-307)` | `(1,-4)` | `core_spruce` / CLOCKWISE_180 | x `[1672,1696]`, z `[-4936,-4912]` |
| `(182,-231)` | `(2,-3)` | `core_dark_oak` / NONE | x `[2912,2936]`, z `[-3696,-3672]` |
| `(277,23)` | `(3,0)` | `core_spruce` / NONE | x `[4432,4456]`, z `[368,392]` |

La pareja más cercana es `(-74,82)` ↔ `(-145,80)`: sus regiones `(-1,1)` y `(-2,1)` son adyacentes, la distancia entre orígenes de chunk es **71.03 chunks**, y el espacio horizontal entre sus bounding boxes es **1,088 bloques** (68 chunks). No hay intersección de las huellas. La siguiente pareja más cercana tiene una separación horizontal de aproximadamente 1,720 bloques.

**Interpretación:** esta cuadrícula sí aporta una medición de starts aceptados en regiones vecinas, no solo de candidatos del algoritmo. El mínimo de 1,088 bloques es el menor gap observado entre estas siete piezas; no constituye un mínimo garantizado para todas las semillas, biomas, relieves ni configuraciones futuras. La ausencia de starts vanilla en los 855 chunks inspeccionados tampoco prueba por sí sola la exclusión global respecto de todas las estructuras vanilla.

Evidencia conservada bajo `build/visual-tests/game/settlement-natural-seed-4-local-grid`, `build/visual-tests/logs/settlement-natural-seed-4-local-grid/minecraft.log` y `build/visual-tests/game/settlement-natural-seed-4-local-grid/saves/VisualWorld/region`. El cliente se detuvo después de terminar las 25 consultas; no se modificó ningún mundo original.


### 11.2.3 Estructuras vanilla cercanas y estado de generación de chunks

En el mundo desechable de semilla `20261228`, la inspección de `region/*.mca` encontró, además del `StructureStart` militar, un `pillager_outpost`, una `trial_chambers` y una `village_taiga`. Se compararon las bounding boxes de las piezas Jigsaw serializadas:

| Estructura vanilla | Bounding box X/Z | Gap horizontal a la pieza militar |
|---|---|---:|
| Aldea taiga | x [16,37], z [192,209] | 313 bloques |
| Trial chambers | x [96,114], z [62,80] | 371 bloques |
| Pillager outpost | x [-207,-192], z [145,160] | 530 bloques |

La pieza militar tiene bbox x [272,296], z [416,440]. En esta semilla no hay solapamiento de huellas ni proximidad extrema en la muestra observada. Son separaciones de bounding boxes de una muestra, no una garantía de exclusión global.

**Importante sobre el estado de chunks:** los starts de las sondas previas se guardaron inicialmente con `Status=minecraft:structure_starts`, sin `Heightmaps`; eso no demostraba por sí solo la materialización de las piezas. Para cerrar la duda se creó la copia desechable `settlement-natural-seed-4-materialize` desde la cuadrícula de semilla 42, se forzó la carga del rectángulo de la pieza `core_spruce` en `(-1208..-1184, 1288..1312)` y se volvió a leer el NBT tras guardar normalmente el mundo. Resultado: los **9/9 chunks** de la huella pasaron a `Status=minecraft:full`; hay `Heightmaps` en todos ellos. Dentro de la caja de 25×12×25 se leyeron **7,500 posiciones**, de las cuales **2,100 eran no-aire**. La categoría filtrada de bloques de abeto/accesorios (`spruce_*`, barriles y faroles) sumó **883 bloques**; además se identificaron puertas, vallas, losas, escaleras, vidrio, barriles y faroles en las secciones de los chunks. Las 625 muestras de `MOTION_BLOCKING` de la huella dieron superficie entre **Y=63 y Y=78**, media **Y=66.81**. Esto confirma colocación física de la plantilla en chunks completamente generados en esta copia. La variante `core_dark_oak` cuenta con la prueba independiente de la sección 11.2.5; ambas pruebas siguen limitadas a una semilla y no prueban adaptación global a muchos biomas ni relieves. Evidencia: GameDir `build/visual-tests/game/settlement-natural-seed-4-materialize`, log `build/visual-tests/logs/settlement-natural-seed-4-materialize/minecraft.log`; el mundo original local-grid permaneció intacto.

### 11.2.4 Materialización física de la pieza `core_spruce` (semilla 42)

Se confirmó en una copia del mundo local-grid que el `StructureStart` se materializa cuando los chunks de su huella terminan generación: 9/9 chunks `minecraft:full`, Heightmaps presentes, 2,100 bloques no-aire de 7,500 posiciones en el volumen de 25×12×25, y 883 bloques en la categoría filtrada de abeto/accesorios. Los bloques identificados incluyen tablones, troncos, losas, escaleras, puertas, vallas, barriles y faroles. La altura de superficie `MOTION_BLOCKING` en 625 columnas varió de Y=63 a Y=78 (media Y=66.81). El cliente de materialización se detuvo normalmente y su mundo persistió en `build/visual-tests/game/settlement-natural-seed-4-materialize`. Una copia de inspección visual se cargó con el jugador a 58 bloques de la pieza; la captura muestra el perímetro de madera y los volúmenes principales en un entorno costero con bosque. La cámara está elevada; no constituye aún una revisión detallada de interiores ni de renderer de guardias.

### 11.2.5 Materialización física de `core_dark_oak` y captura visual

Se realizó una segunda prueba independiente en una copia del mismo mundo local-grid (semilla 42), GameDir `settlement-natural-seed-4-darkoak-materialize`. La sonda movió al jugador cerca de la pieza `core_dark_oak` ubicada en x `[2912,2936]`, z `[-3696,-3672]` y ejecutó `forceload add` sobre su huella. Después del cierre normal, se leyeron los cuatro chunks Anvil que cubren el bbox:

- **4/4 chunks `minecraft:full`**, con Heightmaps presentes.
- **7,500 posiciones** leídas en el volumen de 25×12×25; **2,262 bloques no-aire**.
- **729 bloques** en la categoría filtrada de roble oscuro/accesorios (`dark_oak_*`, barriles y faroles).
- Bloques distintivos confirmados: `dark_oak_log=456`, `dark_oak_planks=238`, `dark_oak_stairs=20`, `dark_oak_fence_gate=2`, además de barriles, faroles, vidrio, puertas y vallas.
- 625 muestras `MOTION_BLOCKING`: superficie entre **Y=72 y Y=87**, media **Y=76.67**.

Evidencia: GameDir `build/visual-tests/game/settlement-natural-seed-4-darkoak-materialize`, log `build/visual-tests/logs/settlement-natural-seed-4-darkoak-materialize/minecraft.log`. La copia se hizo desde el mundo local-grid y no alteró el original. Con ello ambas plantillas (`core_spruce` y `core_dark_oak`) tienen al menos una prueba de materialización física en chunks completos; falta repetir en más biomas y relieves para evaluar adaptación al terreno.

### 11.2.6 Inspección visual diurna preliminar

La captura `build/visual-tests/captures/settlement-natural-seed-4-materialized-view/settlement-materialized-facing-view-20261228-094236-517-a52a1614.png` muestra `core_spruce` en el borde de un bosque costero: se distinguen el perímetro de madera, elementos verticales y el volumen del edificio tras cargar los chunks completos. La cámara se situó a unos 58 bloques y en altura; es evidencia de presencia y forma general, no una aceptación visual final. Sigue pendiente una pasada cercana a nivel de suelo por las cuatro caras, interiores, colocación de guardias y comparación controlada del renderer guardia/aldeano vanilla.

### 11.2.7 Sondas adicionales de entidades: resultado no concluyente

Se hicieron dos comprobaciones en copias independientes del mundo local-grid de semilla 42 para separar la colocación de bloques de la inserción/persistencia de entidades:

- **`/place template` con chunks previamente forzados:** la pieza `core_dark_oak` sí dejó bloques en la copia `settlement-darkoak-load-place-forced`. Tras el cierre, los cuatro chunks de la huella estaban completos; la caja de 25×12×25 contenía 1,074 bloques no-aire y 722 bloques de la categoría de roble oscuro/accesorios. El conteo incluye dos bloques marcadores de diagnóstico (redstone y esmeralda). `entities/` no contenía aldeanos guardia tras el cierre. Este comando directo no sustituye la aceptación Jigsaw y no demuestra persistencia de guardias.
- **`/place structure` desde el registro Jigsaw:** en `settlement-darkoak-place-structure` la función temporal registró inicio y fin, pero la función auxiliar `natural_probe_save` falló al cargarse. Los tres volúmenes objetivo no presentaron bloques de las estructuras y el almacenamiento `entities/` no registró aldeanos. La sonda no conservó una salida válida de los valores de retorno; por ello se clasifica como **NO CONCLUYENTE**, no como fallo de worldgen ni como PASS.

La prueba de cliente Jigsaw anterior (`template=1 structure=1 villagers=8`) sigue siendo evidencia de colocación manual e instanciación en vivo. No acredita guardado/reapertura. La aceptación de persistencia sigue abierta: se necesita una pasada que guarde el mundo normalmente, lo vuelva a abrir y compruebe UUID, rol, puesto, equipo y goal de cada uno de los tres guardias. No inferir que la ausencia en esta sonda auxiliar invalida el resultado de la prueba Jigsaw anterior.

### 11.3 Matriz de políticas y límites del gate

Se intentó `gradle --no-daemon policyTest` con Java 21 y timeout de 900 segundos. El job terminó `TIMED_OUT` / exit code 137 a los 900,069 ms; por eso el comando agregado **no** se registra como `BUILD SUCCESSFUL`. Antes del timeout pasaron las dependencias nuevas: `GUARD_RUNTIME_INTEGRATION_TEST: OK (102 assertions)`, `MILITARY_SETTLEMENT_PLACEMENT_DISTRIBUTION_TEST: OK (40,386 assertions)` y `MILITARY_SETTLEMENT_WORLDGEN_TEST: OK (124 assertions)`, junto con la primera parte de la lista histórica.

Para no repetir suites ya ejecutadas ni confundir timeout con fallo, se ejecutaron por separado las 42 clases restantes de `policyTest` mediante la tarea temporal `policyTestRemainder` (init script solo en `build/tmp`, no versionado). Resultado: **PASS**, `BUILD SUCCESSFUL in 2m 23s`; incluye `GuardContractPolicyTest` (36 assertions), progresión, navegación, combate, generación, ritual y kiosco. En conjunto, todas las clases enumeradas en `policyTest` quedaron ejecutadas y sin fallos, repartidas entre el primer intento (antes del timeout) y el lote de continuación; no se debe afirmar que una sola invocación de `policyTest` terminó correctamente.

### 11.4 Recompilación y análisis estático

- Tras retirar un import sin uso y agregar el salto de línea final de `MilitarySettlementWorldgenContractTest.java`, se ejecutó `gradle --no-daemon compileJava compileTestJava`, Java 21 / Gradle Wrapper 8.8. Resultado: **PASS**, `BUILD SUCCESSFUL in 38s`; `compileJava` quedó UP-TO-DATE y `compileTestJava` se ejecutó.
- Checkstyle en el source set `test`: el reporte `build/reports/checkstyle/test.xml` registró 138 archivos y 0 errores después de las correcciones; incluye los tres tests nuevos de asentamientos/guardias.
- `lint` completo queda **NOT_CERTIFIED**: las invocaciones con timeout de 90 s y 300 s no terminaron. `checkstyleMain` aislado se detuvo de forma controlada tras observar que el worker seguía recorriendo el montaje compartido y no producía `main.xml`. No declarar PASS global de Checkstyle ni interpretar el timeout como hallazgo de código.

### 11.5 Criterios aún abiertos

La Fase 1 permanece **IN_PROGRESS**. Hay 17 `StructureStart` en las tres muestras; el menor gap local observado entre bounding boxes de starts en regiones adyacentes fue 1,088 bloques. Ambas plantillas ya tienen una prueba de materialización física en chunks completos, y `core_spruce` cuenta con una captura visual preliminar. Falta ampliar biomas/relieve, medir solapamientos con estructuras vanilla en más muestras, revisar a nivel de suelo las cuatro caras e interiores, comparar renderer vanilla/guardia y validar guardias tras cierre y recarga real de chunks. No iniciar reclutamiento/compañero (Fases 2/3) ni resurrección en este bloque.

### 11.6 Restauración headless de las seis entidades tras round-trip NBT (28-dic-2026)

Se amplió `src/villageTest/java/com/chipoodle/devilrpg/world/GuardRuntimeIntegrationTest.java` para recorrer las tres entidades de `core_spruce` y las tres de `core_dark_oak` cargadas directamente desde los NBT empaquetados con `NbtIo.readCompressed` y `EntityType.create`.

- Comando: `gradle --no-daemon guardRuntimeTest` (Gradle Wrapper 8.8, Java 21).
- Resultado final: **PASS**, `GUARD_RUNTIME_INTEGRATION_TEST: OK (214 assertions)`, `BUILD SUCCESSFUL in 1m 35s`, exit 0.
- `gradle --no-daemon checkstyleVillageTest`: **PASS**; `build/reports/checkstyle/villageTest.xml` contiene los dos archivos del source set sin violaciones.
- Para cada uno de los seis aldeanos reales se revalidan identidad, rol y puesto persistidos, `PersistenceRequired`, armadura de base, arma por rol y un solo `GuardCombatGoal` después de instalaciones repetidas. Se ejecutan las rutinas de restauración de equipo, progresión, limpieza de memorias y goal; después se guarda cada entidad con `saveWithoutId`, se reconstruye con `EntityType.create` y se comprueba UUID, equipo y goal tras una segunda restauración.
- La prueba no modifica código productivo; amplía el harness headless. Se usa el rol del NBT y `ensureBaselineForRole` porque el `StubLevel` de esta prueba no inicializa el registro Deferred de la attachment `devilrpg:villager_guard`.
- **Alcance estricto:** es una prueba de round-trip NBT de entidades reales en un `Level` headless. No crea un `ServerLevel`, no guarda/reabre un mundo, no recarga chunks Anvil y no dispara `EntityJoinLevelEvent`. Por tanto, no cierra la persistencia runtime en un mundo real ni la inspección visual. Esa validación sigue pendiente.



