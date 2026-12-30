# Fase 1 — Worldgen de asentamientos militares (prototipo inicial)

**Fecha de trabajo:** 28-dic-2026  
**Rama:** `feature/autonomous-village`  
**Estado vigente (30-dic-2026, tarde):** **FASE 1 COMPLETA EN SUS CRITERIOS DE ACEPTACIÓN MEDIBLES**. El tag de biomas fue ampliado de 9 a **17** biomas (decisión de producto aprobada el 30-dic-2026) y validado en tres semillas frescas: 147 candidatos, **40 asentamientos aceptados**, **14 en 6 biomas añadidos**, 0 intersecciones 3D observadas. Contrato `MilitarySettlementWorldgenContractTest`: **166 aserciones PASS**. Detalle en [BIOME-TAG-EXPANSION-2026-12-30.md](BIOME-TAG-EXPANSION-2026-12-30.md) y sección 14 de este informe. Las Fases 2/3 (reclutamiento/compañero), 4/5 y la resurrección siguen sin iniciar.  
**Estado histórico del cuerpo de este informe (previo a la ampliación del tag):** FASE 1 IN_PROGRESS — prototipo y colocación manual PASS; contratos estáticos PASS; `random_spread` PASS (8 semillas / 13,448 candidatos / 40,386 assertions); 17 `StructureStart` observados en tres muestras; gap local mínimo observado 1,088 bloques; materialización física de `core_spruce` y `core_dark_oak` PASS; worldgen natural fresco 3/3 guardias PASS; persistencia natural 3/3 UUID PASS tras descargar/reabrir; `GoalSelector` tras carga natural PASS (3/3, exactamente un `GuardCombatGoal` por entidad; sección 11.15); combate runtime básico PASS para espadachín y arquero con daño, muerte atribuida y progresión verificados en fixture controlada (sección 11.16). La precisión/tiempo de baja del arquero contra enemigos con salud completa queda como evaluación de balance no aceptada; la prueba F usó objetivo de arquero con 5/20 HP para verificar atribución de muerte. Round-trip manual PASS y validación NBT de celdas de colisión PASS. Capturas visuales exteriores aceptadas parcialmente desde norte, sur, oeste, este y vista elevada (sesión 30-dic-2026, sección 11.14); la cámara interior sigue NOT_ACCEPTED por obstrucción inmediata de hojas. Renderer aldeano/guardia PASS en comparación estática básica (sección 11.13), sin validar animaciones de combate. Solo aldeas están excluidas de forma declarativa; faltan muestras ampliadas de solapamientos con otras estructuras vanilla y más biomas/relieves.  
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

El tag se compone con `replace: false`. Tuvo una lista inicial de nueve biomas y, tras la aprobación del usuario del 30-dic-2026, **la lista vigente es de 17 biomas**:

- `minecraft:plains`
- `minecraft:sunflower_plains`
- `minecraft:snowy_plains` (añadido)
- `minecraft:forest`
- `minecraft:flower_forest`
- `minecraft:birch_forest`
- `minecraft:old_growth_birch_forest`
- `minecraft:dark_forest` (añadido)
- `minecraft:grove` (añadido)
- `minecraft:taiga`
- `minecraft:snowy_taiga` (añadido)
- `minecraft:old_growth_pine_taiga`
- `minecraft:old_growth_spruce_taiga`
- `minecraft:savanna` (añadido)
- `minecraft:savanna_plateau` (añadido)
- `minecraft:meadow` (añadido)
- `minecraft:cherry_grove` (añadido)

Quedan fuera océanos, ríos, pantanos y manglares, playas, desiertos, badlands, junglas, `mushroom_fields`, picos/laderas nevadas y biomas `windswept` extremos. La lista es un filtro de bioma, no una garantía de una parcela plana o transitable; la colocación real sigue decidiendo la altura y la aceptación final. La ampliación, el contrato exacto y el muestreo real están en [BIOME-TAG-EXPANSION-2026-12-30.md](BIOME-TAG-EXPANSION-2026-12-30.md) y en la sección 14.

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

1. La comparación estática controlada del renderer vanilla/guardia ya es PASS (sección 11.13): se observan la silueta base y el equipo sobre el aldeano guardia. No cubre animaciones de combate ni todas las profesiones/biomas.
2. La persistencia de los tres guardias naturales está confirmada para la semilla 42 y la variante `core_dark_oak` (sección 11.9): la misma partida se guardó y reabrió y devolvió los mismos UUID y equipo. Falta repetir el round-trip en más semillas/biomas y en la variante `core_spruce`.
3. **PASS —** lectura runtime directa de `GoalSelector` tras cargar desde Anvil los tres guardias naturales. En `EntityJoinLevelEvent`, cada guardia emitió `GuardCombatGoal=1`; la sonda de proximidad confirmó `villagers96=3 guards96=3` (sección 11.15). **PASS — combate runtime básico**: la aceptación de la sección 11.16 registró daño, muerte atribuida y una baja de progresión por espadachín y arquero. El alcance del arquero fue acotado (objetivo de 5/20 HP); su precisión/tiempo contra salud completa sigue sin aceptación.
4. Inspeccionar la apariencia completa con luz diurna y revisar empalizada, puerta, altura/paso de torres, distribución, colisiones, accesibilidad, relieve y orientación.
5. Ampliar la generación natural a más semillas/biomas y a la variante `core_spruce`; la prueba fresca de semilla 42 para `core_dark_oak` ya es PASS (sección 11.8). `/place structure` por sí solo no valida la selección natural de posiciones.
6. Medir distribución y distancias en varias semillas y un área amplia. Comprobar si `random_spread` deja una pauta visible.
7. Revisar solapamiento con estructuras vanilla distintas de aldeas y con terreno no apto.
8. Confirmar determinismo al regenerar la misma semilla y variación en distintas semillas.
9. Mantener `policyTest` como gate requerido de cada cambio de worldgen. En esta continuación la invocación agregada agotó 900 s; las dependencias nuevas y las clases restantes se ejecutaron en dos segmentos exitosos (ver sección 11.3), sin declarar PASS de una sola invocación.

Hasta completar los puntos pendientes, el estado correcto es **COMBATE BÁSICO DE GUARDIAS PASS / WORLDGEN Y VALIDACIÓN VISUAL INCOMPLETOS / FASE 1 IN_PROGRESS**.

## 10. Siguiente secuencia recomendada para cualquier IA

1. Leer este documento, el diseño maestro y la bitácora.
2. Comprobar la rama canónica `feature/autonomous-village`, HEAD y `git status`; no crear ramas.
3. Ejecutar `policyTest` con Java 21 y Gradle 8.8 usando el directorio temporal de recursos en AegisDesk.
4. Ampliar la prueba de `LocateCommand` con una cuadrícula de regiones vecinas y medir la separación entre `StructureStart` realmente serializados, no solo candidatos ni distancia al spawn.
5. Comprobar exclusiones respecto de estructuras vanilla además de aldeas y validar relieve, accesibilidad, colisiones y orientación.
6. Preparar carga normal/reapertura de mundo desechable para confirmar identidad, equipo y goal de los tres guardias de cada asentamiento. La comparación básica de renderer vanilla/guardia ya pasó en escena controlada (sección 11.13); si hay cambios en renderer/equipo, repetirla.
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

La prueba de cliente Jigsaw anterior (`template=1 structure=1 villagers=8`) sigue siendo evidencia de colocación manual e instanciación en vivo. La aceptación de persistencia para ese camino quedó cerrada por la prueba real de cliente/servidor de la sección 11.7: se guardó y reabrió el mismo mundo y reaparecieron los mismos tres UUID, roles, puestos y equipos. Esa evidencia no acredita todavía que la generación natural aleatoria inserte sus tres entidades; los conteos amplios de 512 bloques mezclan el control manual con el área del asentamiento natural, por lo que no deben usarse para atribuir guardias al worldgen. No inferir que la ausencia en esta sonda auxiliar invalida el resultado de la prueba Jigsaw anterior.

### 11.3 Matriz de políticas y límites del gate

Se intentó `gradle --no-daemon policyTest` con Java 21 y timeout de 900 segundos. El job terminó `TIMED_OUT` / exit code 137 a los 900,069 ms; por eso el comando agregado **no** se registra como `BUILD SUCCESSFUL`. Antes del timeout pasaron las dependencias nuevas: `GUARD_RUNTIME_INTEGRATION_TEST: OK (102 assertions)`, `MILITARY_SETTLEMENT_PLACEMENT_DISTRIBUTION_TEST: OK (40,386 assertions)` y `MILITARY_SETTLEMENT_WORLDGEN_TEST: OK (124 assertions)`, junto con la primera parte de la lista histórica.

Para no repetir suites ya ejecutadas ni confundir timeout con fallo, se ejecutaron por separado las 42 clases restantes de `policyTest` mediante la tarea temporal `policyTestRemainder` (init script solo en `build/tmp`, no versionado). Resultado: **PASS**, `BUILD SUCCESSFUL in 2m 23s`; incluye `GuardContractPolicyTest` (36 assertions), progresión, navegación, combate, generación, ritual y kiosco. En conjunto, todas las clases enumeradas en `policyTest` quedaron ejecutadas y sin fallos, repartidas entre el primer intento (antes del timeout) y el lote de continuación; no se debe afirmar que una sola invocación de `policyTest` terminó correctamente.

### 11.4 Recompilación y análisis estático

- Tras retirar un import sin uso y agregar el salto de línea final de `MilitarySettlementWorldgenContractTest.java`, se ejecutó `gradle --no-daemon compileJava compileTestJava`, Java 21 / Gradle Wrapper 8.8. Resultado: **PASS**, `BUILD SUCCESSFUL in 38s`; `compileJava` quedó UP-TO-DATE y `compileTestJava` se ejecutó.
- Checkstyle en el source set `test`: el reporte `build/reports/checkstyle/test.xml` registró 138 archivos y 0 errores después de las correcciones; incluye los tres tests nuevos de asentamientos/guardias.
- `lint` completo queda **NOT_CERTIFIED**: las invocaciones con timeout de 90 s y 300 s no terminaron. `checkstyleMain` aislado se detuvo de forma controlada tras observar que el worker seguía recorriendo el montaje compartido y no producía `main.xml`. No declarar PASS global de Checkstyle ni interpretar el timeout como hallazgo de código.

### 11.5 Criterios aún abiertos

La Fase 1 permanece **IN_PROGRESS**. Hay 17 `StructureStart` en las tres muestras; el menor gap local observado entre bounding boxes de starts en regiones adyacentes fue 1,088 bloques. Ambas plantillas tienen pruebas de materialización física en chunks completos. La generación natural fresca 3/3 es PASS (sección 11.8), y los tres guardias se serializaron tras descargar chunks y reaparecieron con los mismos UUID/metadata/equipo después de reabrir el mismo mundo (sección 11.9). El control manual también tiene round-trip PASS (sección 11.7). La lectura runtime directa del `GoalSelector` tras cargar desde Anvil ya es PASS (sección 11.15): los tres guardias recibieron exactamente un `GuardCombatGoal` cada uno. La revisión visual natural confirma vistas exteriores parciales desde norte, sur, oeste, este y elevada del asentamiento sobre ladera/bosque/agua (sección 11.14); las cuatro orientaciones exteriores ya tienen capturas sincronizadas, pero la cámara interior sigue obstruida por hojas y no está aceptada. La comparación básica del renderer aldeano/guardia en una escena clara PASS (sección 11.13): ambos modelos base son visibles lado a lado y el equipo del guardia se renderiza correctamente; no constituye una revisión de todas las animaciones ni de la estructura. La auditoría de exclusiones (sección 11.11) confirma que el único `exclusion_zone` vigente referencia `minecraft:villages`; puestos, portales y trail ruins comparten biomas elegibles, por lo que la ausencia de solapamientos observada en las muestras no es una garantía global. Aún falta ampliar biomas/relieve y contar/medir bounding boxes de starts vanilla y militares en más semillas, completar interiores/fachadas y obtener una prueba de combate runtime concluyente. No iniciar reclutamiento/compañero (Fases 2/3) ni resurrección en este bloque.

### 11.6 Restauración headless de las seis entidades tras round-trip NBT (28-dic-2026)

Se amplió `src/villageTest/java/com/chipoodle/devilrpg/world/GuardRuntimeIntegrationTest.java` para recorrer las tres entidades de `core_spruce` y las tres de `core_dark_oak` cargadas directamente desde los NBT empaquetados con `NbtIo.readCompressed` y `EntityType.create`.

- Comando: `gradle --no-daemon guardRuntimeTest` (Gradle Wrapper 8.8, Java 21).
- Resultado final: **PASS**, `GUARD_RUNTIME_INTEGRATION_TEST: OK (214 assertions)`, `BUILD SUCCESSFUL in 1m 35s`, exit 0.
- `gradle --no-daemon checkstyleVillageTest`: **PASS**; `build/reports/checkstyle/villageTest.xml` contiene los dos archivos del source set sin violaciones.
- Para cada uno de los seis aldeanos reales se revalidan identidad, rol y puesto persistidos, `PersistenceRequired`, armadura de base, arma por rol y un solo `GuardCombatGoal` después de instalaciones repetidas. Se ejecutan las rutinas de restauración de equipo, progresión, limpieza de memorias y goal; después se guarda cada entidad con `saveWithoutId`, se reconstruye con `EntityType.create` y se comprueba UUID, equipo y goal tras una segunda restauración.
- La prueba no modifica código productivo; amplía el harness headless. Se usa el rol del NBT y `ensureBaselineForRole` porque el `StubLevel` de esta prueba no inicializa el registro Deferred de la attachment `devilrpg:villager_guard`.
- **Alcance estricto:** es una prueba de round-trip NBT de entidades reales en un `Level` headless. No crea un `ServerLevel`, no guarda/reabre un mundo, no recarga chunks Anvil y no dispara `EntityJoinLevelEvent`. Su limitación de persistencia de mundo real quedó cubierta por una prueba separada de cliente/servidor en la sección 11.7; la cobertura headless mantiene el alcance descrito y no sustituye la validación de worldgen natural.
 
### 11.7 Persistencia runtime en mundo real: UUIDs idénticos tras reabrir (28-dic-2026)

**Resultado: PASS para la plantilla de control manual. Generación natural fresca, serialización Anvil y round-trip tras reapertura: PASS documentados en 11.8 y 11.9.**

Se amplió la prueba cliente/servidor que utiliza el GameDir desechable:

- GameDir: `build/visual-tests/game/settlement-guard-persistence-save-reopen`.
- Mundo: `VisualWorld`; se reabrió el mismo guardado, sin copiarlo ni recrearlo entre la primera y la segunda lectura.
- Control: `core_dark_oak` colocado con `place template` en torno a `(3300,80,-3684)`, después de forzar carga de los chunks.
- Primera pasada con guardias presentes: sesión AegisDesk `e235ab10-adb2-4bbe-b94d-7d93c97bd3f5`, log `build/visual-tests/logs/settlement-guard-persistence-save-reopen/reopen-run-7.log`.
- Reapertura de la misma partida: sesión AegisDesk `e044d7c3-a803-4b0f-97f0-1bf758c78805`, log `build/visual-tests/logs/settlement-guard-persistence-save-reopen/reopen-run-8.log`.
- Captura después de reabrir: `build/visual-tests/captures/settlement-guard-persistence-save-reopen/guard-persistence-confirmed-reopen-20261228-193352-731-fe17988c.png`.

En la primera pasada, la sonda detectó tres guardias con el marcador `DevilRpgGuardia:1b`, puestos 0, 1 y 2. Tras el escaneo se estableció el scoreboard persistente `#manual_saved_v4=1`. En la reapertura, el evento `NATURAL WORLDGEN` volvió a disparar pero no apareció `MANUAL TEMPLATE CONTROL` ni `MANUAL TEMPLATE EXECUTE`: la condición del datapack omitió la regeneración de la plantilla porque el marcador seguía en 1.

El escaneo de la segunda pasada volvió a encontrar los mismos tres UUID y los mismos puestos, con `manual_villagers128=3`, `manual_guards128=3`, `manual_saved_v4=1` y `place_result_v4=1`. Identidad y equipo:

| UUID persistido | Puesto / rol | Equipo e inventario tras reabrir |
|---|---|---|
| `[I;-853527362,-520205880,-1556441804,1220258033]` | 0 / espadachín | Armadura completa de cuero, espada de madera y escudo |
| `[I;467264544,717967139,-2016692326,552149812]` | 1 / arquero | Armadura completa de cuero, arco y 16 flechas en inventario |
| `[I;999676228,1740914910,-1163130038,-263576412]` | 2 / espadachín | Armadura completa de cuero, espada de madera y escudo |

Los tres conservaron `PersistenceRequired:1b` y los datos `NeoForgeData.DevilRpgGuardia`, `DevilRpgGuardiaPuesto` y `DevilRpgGuardiaTipo`. Resultado: **3/3 UUID iguales después de reabrir**, sin una segunda colocación de la plantilla.

#### Corrección de colisión validada

Los NBT versionados de `core_spruce` y `core_dark_oak` se actualizaron para que cada entidad tenga sus dos celdas de ocupación (pies y cabeza) explícitamente en aire. `MilitarySettlementWorldgenContractTest` ahora calcula las posiciones de cada entidad y comprueba ambas celdas para los tres guardias de cada una de las dos plantillas (12 comprobaciones adicionales).

También se colocó una segunda plantilla de control en otra ubicación de la misma copia, después de limpiar seis celdas de colisión. El chat informó `AIR TEMPLATE RESULT place=1 cells_cleared=6 villagers=3 guards=3 loaded=1`. Es un control adicional de inserción con el espacio libre; no se usa como evidencia de round-trip de esos otros tres UUID.

#### Validación ejecutada

| Comando | Resultado |
|---|---|
| `gradle --no-daemon militarySettlementWorldgenContractTest` | **PASS**, `MILITARY_SETTLEMENT_WORLDGEN_TEST: OK (136 assertions)`, `BUILD SUCCESSFUL in 35s` |
| `gradle --no-daemon guardRuntimeTest` | **PASS**, `GUARD_RUNTIME_INTEGRATION_TEST: OK (214 assertions)`, `BUILD SUCCESSFUL in 1m 41s` |
| `gradle --no-daemon checkstyleTest` | **PASS**, `BUILD SUCCESSFUL in 3m 32s` |

#### Límite importante: no atribuir el control manual al worldgen natural

La sonda de esta pasada informó `natural_villagers512=7 natural_guards512=3`; ese radio de 512 bloques incluye el control manual a x≈3310, por lo que ese conteo **no** atribuye guardias al asentamiento natural. La atribución quedó resuelta con una prueba independiente en una copia de semilla 42 que eliminó la región Anvil que contenía el `StructureStart`, no incluyó ningún comando de colocación artificial y regeneró la zona mediante worldgen; ver sección 11.8.

La persistencia natural se cerró mediante la prueba de ciclo de vida de la sección 11.9: el archivo de entidades se escribió al descargar la región y la reapertura devolvió los mismos tres UUID, metadatos y equipo. La Fase 1 permanece **IN_PROGRESS** por los criterios restantes de revisión visual, terreno/biomas, solapamientos y exclusiones globales.




### 11.8 Guardias insertados por worldgen natural en región fresca (semilla 42) — PASS

**Resultado: PASS (3/3 guardias naturales generados). La serialización a Anvil y el round-trip de los UUID tras reabrir están confirmados en 11.9.**

Se creó una copia desechable del mundo `settlement-natural-seed-4-local-grid`, conservando `level.dat` y la semilla 42. Se eliminó únicamente la región Anvil que contenía el `StructureStart` natural conocido:
- Inicio serializado: chunk `(182,-231)`, región `r.5.-8.mca`.
- Pieza: `core_dark_oak`, bbox X `[2912,2936]`, Z `[-3696,-3672]`.
- En el clon se retiraron `region/r.5.-8.mca`, `entities/r.5.-8.mca` y `poi/r.5.-8.mca` si existían; después de arrancar Minecraft, los tres archivos de región reaparecieron.
- GameDir de la copia: `build/visual-tests/game/settlement-natural-seed-4-fresh-nbt`; mundo `VisualWorld`.
- La sonda datapack solo forzó la carga de la zona natural y contó entidades alrededor de `(2924,80,-3684)`. No contiene `place template` ni `place structure` y no genera entidades artificialmente.

Después de que Minecraft regeneró la región, la función `NATURAL FRESH SCAN` devolvió:

```text
[NATURAL FRESH RESULT] villagers96=3 guards96=3
```

Los tres aldeanos estaban dentro del radio de 96 bloques del `StructureStart` y los tres tenían `NeoForgeData.DevilRpgGuardia:1b`. El registro de cada entidad:

| UUID natural | Puesto | Tipo | Posición | Dato adicional |
|---|---:|---|---|---|
| `[I;993069557,383600123,-1772774511,-1631635050]` | 0 | Espadachín | `(2922.5,72,-3683.5)` | `DevilRpgGuardia:1b` |
| `[I;702177401,-1208005581,-1478239106,-1507385840]` | 1 | Arquero | `(2926.5,72,-3683.5)` | `DevilRpgGuardiaDotacion:1b` |
| `[I;1337386922,-2033499121,-1696995875,375203789]` | 2 | Espadachín | `(2924.5,72,-3677.5)` | `DevilRpgGuardia:1b` |

Evidencia:
- Sesión AegisDesk: `55e27038-e711-404d-85ab-02da5d28ec09`.
- Log de sesión: `build/visual-tests/logs/settlement-natural-seed-4-fresh-nbt/run-1.log`.
- Log nativo: `build/visual-tests/game/settlement-natural-seed-4-fresh-nbt/logs/latest.log`.
- Captura de juego: `build/visual-tests/captures/settlement-natural-seed-4-fresh-nbt/natural-worldgen-three-guards-seed42-20261228-195500-397-98d3d380.png`.
- Tras el escaneo, el servidor guardó normalmente: `Stopping server`, `Saving players` y `Saving worlds` (log `latest.log`, cierre a las 19:55:56). Los archivos `region`, `entities` y `poi` para `r.5.-8.mca` están presentes en el guardado.

**Interpretación:** esta prueba cierra la duda principal de inserción de guardias por worldgen natural en una región fresca con los NBT corregidos. Demuestra que el camino Jigsaw/worldgen puede generar 3/3 guardias y que sus datos de puesto/tipo están serializados en la entidad. La descarga a Anvil y el round-trip de los mismos tres UUID tras guardar y reabrir el mundo se documentan en 11.9. La repetición en más semillas/biomas y la inspección cercana de las cuatro caras de la estructura tampoco están cubiertas por esta única muestra.
 
### 11.9 Persistencia natural tras descarga de chunk y reapertura de mundo (28-dic-2026) — PASS

**Resultado: PASS completo para una estructura natural fresca de semilla 42.** Los tres guardias se escribieron al archivo de entidades al descargar su chunk y, tras abrir el mismo mundo, Minecraft los cargó de nuevo con `loadedFromDisk=true`. Se verificaron de nuevo sus UUID, puestos y equipo.

#### Preparación y generación

Se usó el GameDir desechable `build/visual-tests/game/settlement-natural-seed-4-guard-save-unload`, basado en la copia de semilla 42. Se retiró la región objetivo antes de la primera carga, para que `core_dark_oak` y sus entidades se generaran de forma natural. No se ejecutó ningún comando `place template` ni `place structure`.

- Mundo: `VisualWorld`.
- Chunk de inicio del `StructureStart`: `(182,-231)`, región `r.5.-8.mca`.
- Pieza natural inspeccionada: `core_dark_oak`, bbox X `[2912,2936]`, Z `[-3696,-3672]`.
- Primera sesión AegisDesk: `eed93e54-d552-4079-be18-fcd00f654af7`.
- Log de sesión: `build/visual-tests/logs/settlement-natural-seed-4-guard-save-unload/run-1.log`.
- La sonda contó `villagers96=3 guards96=3` y registró los tres guardias con `loadedFromDisk=false` (inserción de worldgen), `canceled=false`, `removed=false`, `shouldBeSaved=true`, `alive=true`, `passenger=false`, `vehicle=false` y `PersistenceRequired=true`.

#### Descarga real y serialización a Anvil

Después del escaneo se hizo teletransporte del jugador a `(0,180,0)` y se quitó el `forceload` del asentamiento. El log confirmó:
```text
[GUARD LIFECYCLE] moving player away before unloading guard chunk
[GUARD LIFECYCLE] chunk unload requested
```

Tras el auto-cierre del runner se inspeccionó directamente `saves/VisualWorld/entities/r.5.-8.mca` con el parser MCA/NBT. El resultado fue:
```text
chunks=20 rootEntityListEntries=47 villagers=3 bytes=86990
```

Los tres aldeanos presentes en el archivo fueron:

| UUID serializado en MCA | Puesto / rol | Posición | Estado guardado |
|---|---|---|---|
| `[I;-1623930841,131547308,-1850194918,-1628210408]` | 0 / espadachín | `(2922.5,72,-3683.5)` | Armadura de cuero completa, espada de madera, escudo y `PersistenceRequired=1` |
| `[I;-70103982,-603960076,-1655926975,-830500613]` | 1 / arquero | `(2926.5,72,-3683.5)` | Armadura de cuero completa, arco, 16 flechas, `DevilRpgGuardiaDotacion=1` y `PersistenceRequired=1` |
| `[I;379583011,-632797533,-1456571839,1294634369]` | 2 / espadachín | `(2924.5,72,-3677.5)` | Armadura de cuero completa, espada de madera, escudo y `PersistenceRequired=1` |

Los tres guardan `NeoForgeData.DevilRpgGuardia=1`, el tipo y el puesto asignado. El guardado también conserva las 16 flechas del arquero dentro de `Inventory`.

#### Reapertura del mismo mundo — round-trip PASS

Se volvió a abrir **el mismo GameDir y el mismo mundo `VisualWorld`**, sin eliminar ni regenerar los archivos `region/r.5.-8.mca`, `entities/r.5.-8.mca` o `poi/r.5.-8.mca`. El datapack no contenía comandos para volver a colocar la plantilla. Para aislar la serialización y evitar que el combate o los enemigos de la prueba alteraran las entidades entre el escaneo y la descarga, aplicó temporalmente en ese GameDir desechable `NoAI:1b`, `Invulnerable:1b` y `PersistenceRequired:1b` a los tres guardias antes del unload. **Estas dos primeras banderas son instrumentación exclusiva del mundo de prueba; no se añadieron a los NBT productivos ni al código del mod.** Por tanto, este resultado demuestra persistencia de identidad/datos/equipo a través de descarga y reapertura, pero no valida el comportamiento de combate durante ese intervalo.

- Sesión AegisDesk de reapertura: `6dac7507-3c67-458a-b4b5-e6ccb8cdf98a`.
- Log de sesión: `build/visual-tests/logs/settlement-natural-seed-4-guard-save-unload/reopen-run-2.log`.
- Log nativo del mundo: `build/visual-tests/game/settlement-natural-seed-4-guard-save-unload/logs/latest.log`.

El listener temporal de diagnóstico, agregado solo durante la prueba y retirado después del código productivo, registró las tres entidades con `loadedFromDisk=true`:
```text
uuid=9f34c827-07d7-40ac-91b8-441a9ef37b18 loadedFromDisk=true canceled=false removed=false alive=true shouldBeSaved=true passenger=false vehicle=false persistence=true
uuid=fbd24c52-dc00-4cf4-9d4c-8f41ce7f90fb loadedFromDisk=true canceled=false removed=false alive=true shouldBeSaved=true passenger=false vehicle=false persistence=true
uuid=169ffa23-da48-46a3-a92e-7a414d2a8d81 loadedFromDisk=true canceled=false removed=false alive=true shouldBeSaved=true passenger=false vehicle=false persistence=true
```

Esos UUID estándar corresponden exactamente a los tres arreglos NBT de la tabla anterior. El escaneo tras reabrir devolvió otra vez `villagers96=3 guards96=3`; los tres conservaron puesto, tipo, armadura, arma e inventario, incluido el arco y las 16 flechas.

**Conclusión:** 3/3 guardias de worldgen natural fueron serializados a `entities/r.5.-8.mca` tras descargar el chunk y los mismos 3/3 UUID fueron cargados desde disco al reabrir el mismo mundo. No hubo regeneración de la estructura ni colocación manual. Esto cierra la aceptación de persistencia natural para semilla 42 y `core_dark_oak`.

**Límite de la evidencia:** el runner finalizó por `AUTO_STOPPED` (exit 143); el log registra `Stopping server`, `Saving players` y `Saving worlds`, pero no se observó el mensaje final `All chunks are saved`. La evidencia del round-trip no depende de asumir ese mensaje: el archivo MCA fue inspeccionado después del cierre y la sesión posterior registró explícitamente `loadedFromDisk=true` para los mismos UUID. La repetición en más semillas/biomas y la inspección visual de las cuatro caras siguen pendientes para cerrar Fase 1.

### 11.10 Inspección visual y reconocimiento de guardias en copia natural (28-dic-2026 local / 29-dic-2026 UTC)

Se realizaron dos sesiones de cliente real en GameDirs desechables basados en la copia de semilla 42 settlement-natural-seed-4-guard-visual-review; no se abrió ni modificó run/saves ni ningún mundo personal.

- Sesión de vista natural: 919739ef-d144-4259-b82a-0bd01daf0d45, GameDir build/visual-tests/game/phase1-natural-view-20261229-a, log build/visual-tests/logs/phase1-natural-view-20261229-a/minecraft.log. worldReady=true; captura exterior build/visual-tests/captures/phase1-natural-view-20261229-a/phase1-natural-military-settlement-south-view-20261229-002354-339-a3a3ae49.png.
- Sesión de auditoría: 3d68e3b0-8024-4799-b0df-60292d83209f, GameDir build/visual-tests/game/phase1-natural-audit-20261229-c, log build/visual-tests/logs/phase1-natural-audit-20261229-c/minecraft.log. worldReady=true, Java 21, Minecraft 1.21.1 / NeoForge 21.1.249, LWJGL 3.3.3+5, Xvfb 1024×576 y Mesa llvmpipe OpenGL 4.6.
- Capturas conservadas: fachada norte build/visual-tests/captures/phase1-natural-audit-20261229-c/phase1-natural-north-facade-20261229-003432-176-a13e5b79.png y vista elevada build/visual-tests/captures/phase1-natural-audit-20261229-c/phase1-natural-overview-20261229-003529-331-fae83132.png.
- La fachada muestra la empalizada y los volúmenes verticales de madera. La vista elevada muestra el asentamiento integrado en una ladera junto a un río; el desnivel/vegetación tapa parte de la estructura desde algunas aproximaciones. Primera lectura visual daylight, no aprobación estética o de accesibilidad.
- El datapack escaneó el área a 96 bloques y devolvió villagers96=3 guards96=3. Los tres aldeanos tenían NeoForgeData.DevilRpgGuardia:1b, PersistenceRequired:1b, armadura completa y equipo por rol: dos espadachines (puestos 0 y 2, espada/escudo) y un arquero (puesto 1, arco y 16 flechas). Esta sesión cargó una copia con guardias preexistentes; no sustituye la generación fresca de 11.8 ni demuestra por sí sola el GoalSelector.
- GuardRuntimeEvents apareció registrado por NeoForge en el log de depuración (Subscribing ... GuardRuntimeEvents ... to the game event bus). No se obtuvo una lectura runtime directa del número de GuardCombatGoal por entidad después de la reapertura; ese criterio sigue abierto.
- **Registro histórico supersedido:** la sonda temporal creó objetivos zombis, pero la primera versión no registró causa de desaparición/daño; ese ensayo se clasificó correctamente como NO CONCLUYENTE. La nueva aceptación server-side de la sección 11.16 sí observa daño aplicado, `LivingDeathEvent`, propietario de flecha, `RemovalReason.KILLED` y progresión. No borrar ni reinterpretar el resultado histórico: la prueba nueva lo supersede con un método de medición más completo. La cámara por la cara opuesta atravesó la ladera; las vistas oeste/este de aquella sesión no tuvieron capturas válidas.
- Ambas sesiones se detuvieron de forma controlada (STOPPED, exit 143). Después de la última, AegisDesk quedó READY, sin display activo y con orphanProcesses=[]. El cliente tardó unos 3m19s en alcanzar worldReady; el log registra consultas OSHI a /sys/devices/system/cpu y avisos de retraso del servidor (48/82 ticks) bajo llvmpipe. Los errores del narrador libflite y OpenAL desactivado no detuvieron el cliente. No hay evidencia de que esta prueba colgara AegisDesk ni datos OOM/kernel para atribuir la caída previa de Docker a una causa concreta.

### 11.11 Auditoría estática de exclusiones y posibles solapamientos vanilla (28-dic-2026)

El recurso productivo worldgen/structure_set/military_settlements.json declara una sola exclusion_zone, cuyo other_set es minecraft:villages y chunk_count=10. En Minecraft 1.21.1 StructurePlacement.ExclusionZone tiene los campos otherSet y chunkCount; el codec no expone una colección de StructureSets. No se debe añadir una lista other_sets ni duplicar exclusion_zone: no es parte del contrato vanilla.

Los biomas elegibles actuales son plains, sunflower_plains, forest, flower_forest, birch_forest, old_growth_birch_forest, taiga, old_growth_pine_taiga y old_growth_spruce_taiga. Al contrastarlos con tags/sets vanilla quedan estos candidatos:

| Set/estructura vanilla | Intersección con biomas elegibles | Riesgo |
|---|---|---|
| minecraft:villages | Plains y taiga | Excluida declarativamente por 10 chunks. |
| minecraft:pillager_outposts | Plains y taiga | No excluida por nuestro set; su exclusión de aldeas no protege al asentamiento militar. Placement 32/8 y reducción de frecuencia. |
| minecraft:ruined_portals | Portales estándar en biomas de bosque, taiga, plains y sunflower plains; pueden ser superficiales o subterráneos | No excluidos; la posición vertical/huella real decide si colisionan. Placement 40/15. |
| minecraft:trail_ruins | Taiga, old-growth birch, old-growth pine taiga y old-growth spruce taiga | No excluidas; comparten biomas elegibles. Placement 34/8. |
| minecraft:trial_chambers, minecraft:strongholds, minecraft:mineshafts | Generación subterránea en una parte amplia o en todo el Overworld | Riesgo de intersección subterránea; comparar bbox/volumen vertical, no solo distancia horizontal. |

La muestra de semilla 20261228 encontró una aldea taiga a 313 bloques, una trial chamber a 371 y un puesto de saqueadores a 530 de la pieza militar; ninguna bbox se intersectó en esa muestra. La cuadrícula 5×5 de semilla 42 encontró 0 starts vanilla en 855 chunks inspeccionados. Esto es evidencia limitada: no cierra una garantía global.

Decisión: conservar la exclusión de aldeas, no añadir claves JSON no soportadas y no introducir todavía placement custom. Antes de aprobar Fase 1, ampliar el muestreo de StructureStart y comparar bounding boxes 3D de asentamientos con outposts, portales, trail ruins y estructuras subterráneas, especialmente en biomas compartidos. Si se prueban solapamientos perjudiciales, evaluar placement NeoForge/Java con exclusiones múltiples o rediseñar biomas/estructura; un único exclusion_zone no protege contra todos.

Referencias del contrato 1.21.1: [StructurePlacement.ExclusionZone](https://mappings.dev/1.21.1/net/minecraft/world/level/levelgen/structure/placement/StructurePlacement%24ExclusionZone.html), [BuiltinStructureSets 1.21.1](https://mappings.dev/1.21.1/net/minecraft/world/level/levelgen/structure/BuiltinStructureSets.html), [worldgen 1.21.1](https://mcasset.cloud/1.21.1/data/minecraft/worldgen), [structure sets 1.21](https://mcasset.cloud/1.21/data/minecraft/worldgen/structure_set/_all.json) y [biomas de outposts/trail ruins](https://minecraft.wiki/w/Biome_tag_%28Java_Edition%29).

### 11.12 Intentos iniciales de comparación visual vanilla/guardia — resultado BLOCKED (29-dic-2026; aceptación básica posterior en 11.13)

Objetivo: comparar lado a lado un aldeano vanilla y un aldeano marcado como guardia DevilRPG, ambos con el mismo modelo base, en una escena controlada. Se reutilizaron solo GameDirs/datos dentro de build/visual-tests; no se cambió el código del mod ni los mundos del usuario.

| Sesión | Resultado | Evidencia y limitación |
|---|---|---|
| 8df33e94-53f3-4cd2-bb5f-20e40fc3c03d | **BLOCKED/FIXTURE** — llegó a worldReady | El mundo cargó (worldReady=true, integratedServerStarted=true, playerJoinedGame=true), pero el jugador entró en (-6.5,-60,-6.5), dentro de una estructura de prueba. Captura phase1-renderer-comparison-20261229-a/phase1-renderer-after-world-login-20261229-012511-611-806d3120.png: recinto oscuro/interior, no aparecen ambos aldeanos de forma comparable. La captura anterior fue solo Loading terrain. No se acepta como evidencia del renderer. |
| 6419a794-cea9-4c7c-be51-14e0b19057fd | **BLOCKED/RUNNER** | Se detuvo en STARTING; solo quedó el aviso de daemon Gradle single-use. No alcanzó runClient, worldReady ni latest.log del cliente. |
| 846df053-67ac-423a-9f3e-f14cc342dbeb | **BLOCKED/RUNNER** | Se detuvo en STARTING; createMinecraftArtifacts y compileJava aparecían UP-TO-DATE, pero no llegó a ejecutar runClient ni inicializó el cliente. |
| 33dcaed3-be76-4bc0-b1d3-db0189f4c106 | **BLOCKED/RUNNER** | Se detuvo en STARTING; Gradle anunció un daemon single-use, sin runClient ni cliente Minecraft. |
| 9e42afe1-2f5a-469b-bd9b-5ac536e1d892 | **BLOCKED/RUNNER** | Igual que la anterior: createMinecraftArtifacts y compileJava UP-TO-DATE, pero sin runClient ni worldReady. |
| 222c637e-af43-4758-9669-324da941751a | **BLOCKED/FIXTURE** — llegó a worldReady | El datapack encontró vanilla=1/guard=1, pero la cámara quedó junto a la estructura de prueba y la captura no mostró el par; la sesión terminó por auto-stop. |
| b42b1e9c-7bfd-4cb7-ad05-feaf37a91670 | **BLOCKED/FIXTURE** — llegó a worldReady | El probe encontró ambos tags, pero las posiciones relativas dejaron a las entidades fuera del encuadre. |
| a65b29f2-4564-4a4f-947e-7c2ec83973ab | **BLOCKED/FIXTURE** — llegó a worldReady | El probe encontró ambas entidades, pero el área de columnas/estructura del mundo base ocultó la escena; se corrigió moviéndola a coordenadas despejadas. |

Se preparó una escena alternativa solo en build/visual-tests/game/guard-phase1-template/saves/VisualWorld/datapacks/devilrpg-guard-render-probe/: una plataforma de andesita en daylight y dos aldeanos estáticos colocados lado a lado (vanilla y guardia con NeoForgeData.DevilRpgGuardia). El cambio está en el fixture de pruebas ignorado por Git; no afecta al datapack de producción. El último intento copió este mundo a phase1-renderer-comparison-20261229-e, pero tampoco llegó a ejecutar el cliente.

**Cierre operativo de esos intentos:** las sesiones quedaron STOPPED (exit 143), AegisDesk=READY, displayActive=false y orphanProcesses=[]. No se observó excepción del renderer ni del mod en las sesiones que no iniciaron cliente. En sesiones posteriores se corrigió el fixture y la comparación básica quedó PASS (sección 11.13); la reinstalación del `GuardCombatGoal` tras cargar guardias naturales desde Anvil también quedó PASS (sección 11.15). Siguen abiertas las cuatro caras/interiores de la estructura, la ampliación de biomas y el muestreo de solapamientos. No iniciar Fase 2 por estos intentos.


### 11.13 Comparación básica de renderer vanilla/guardia — PASS (29-dic-2026)

Se ejecutó el fixture corregido en una escena desechable aislada, lejos de las columnas/estructuras de prueba anteriores. El datapack reinicia el scoreboard al cargar, crea una plataforma plana iluminada y genera dos aldeanos estáticos equivalentes en tipo/profesión base: uno vanilla y otro con `NeoForgeData.DevilRpgGuardia=1b`, rol espadachín, armadura de cuero, espada de madera y escudo.

- **Sesión:** `c18df220-de7f-4e23-8c17-46c559639ea1`.
- **GameDir:** `build/visual-tests/game/phase1-renderer-comparison-20261229-i`, mundo desechable `VisualWorld` copiado de `guard-phase1-template`.
- **Log:** `build/visual-tests/game/phase1-renderer-comparison-20261229-i/logs/latest.log`; log de sesión `build/visual-tests/logs/phase1-renderer-comparison-20261229-i/minecraft.log`.
- **Entorno:** Minecraft 1.21.1, NeoForge 21.1.249, Java 21, LWJGL 3.3.3+5, Xvfb 1280×720, Mesa llvmpipe.
- **Resultado de fixture:** `worldReady=true`, `integratedServerStarted=true`, `playerJoinedGame=true`; el datapack escribió una vez `[RENDERER PROBE RESULT] vanilla=1 guard=1`. No hubo error de parseo/summon ni pérdida de la entidad durante la captura.
- **Captura aceptada:** `build/visual-tests/captures/phase1-renderer-comparison-20261229-i/phase1-vanilla-vs-guard-renderer-clear-area-20261229-020035-880-e767953e.png`.
- **SHA-256:** `cb3b2c169ffc0d20b3a537d7db26d11070918c40353ec2ffe349a2269d6bad5a`.
- **Inspección visual:** ambos aldeanos aparecen completos, lado a lado, con iluminación y distancia de cámara equivalentes. La silueta/cabeza/túnica del modelo base del guardia coincide con el aldeano vanilla; la armadura, espada y escudo se renderizan encima sin deformar ni sustituir el modelo. El datapack de prueba no utiliza un renderer alternativo: esta escena valida la delegación visual básica del guardia al renderer de aldeano y la representación de su equipo.
- **Alcance:** PASS de comparación visual estática básica (modelo base y equipo). No prueba animaciones de caminar/atacar/usar escudo, rotación en combate, renderer en todas las profesiones/biomas ni la aceptación visual de las estructuras. No sustituye la revisión de cuatro caras e interiores.
- **Cierre:** la sesión se detuvo de forma controlada con `STOPPED`/exit 143; AegisDesk volvió a `READY`, `displayActive=false`, `orphanProcesses=[]`. Los mensajes de `libflite.so` y OpenAL corresponden al audio no disponible del contenedor y no impidieron la prueba visual.

Con este resultado el renderer básico deja de ser un bloqueo de Fase 1. La lectura directa del `GoalSelector` tras recarga natural también quedó PASS en la sección 11.15. Continúan abiertos: más biomas/relieves, muestreo 3D de solapamientos con estructuras vanilla, cuatro caras/interiores y combate runtime concluyente. No iniciar reclutamiento/compañero ni Fase 2/3 todavía.


### 11.14 Inspección exterior de la estructura natural — PASS parcial (28-dic local / 29-dic UTC)

Se realizó una pasada de cámara en una copia desechable de la estructura natural de semilla 42. Para facilitar la observación se eliminaron únicamente bloques del tag #minecraft:leaves en dos corredores dentro de la copia de prueba; no se alteraron los bloques de la estructura, el relieve, los archivos del mundo original ni ningún recurso productivo.

- **Sesión de vista elevada:** `69b757ba-8b1c-4340-aaa5-1336d7cebcd1`, GameDir `build/visual-tests/game/phase1-overview-final-20261229-a`, `worldReady=true`. Captura `build/visual-tests/captures/phase1-overview-final-20261229-a/phase1-settlement-overhead-cleared-20261229-022220-012-5b4420d0.png`, SHA-256 `0a2fe871a300d3bb8202e24773c68d13038184aab3401fe41c78f3b539c12641`. **PASS — vista elevada general:** se reconoce una empalizada aproximadamente rectangular con torres/volúmenes de madera en las esquinas y edificios interiores; se ubica sobre una loma/península rodeada por cursos de agua. La vegetación mantiene ocultas algunas secciones, pero la huella y relación con el terreno son visibles.
- **Sesión de vistas cercanas:** `ac66fb72-77d8-42e3-9a7f-734897a4b2f9`, GameDir `build/visual-tests/game/phase1-four-side-visual-20261229-c`, `worldReady=true`, Xvfb 1280×720 / llvmpipe. El datapack dejó una posición durante 400 ticks (20 s) por vista, con cámaras espectador, hora de día y sin forceload adicional.
- **Vista sur cercana — PASS parcial:** captura `build/visual-tests/captures/phase1-four-side-visual-20261229-c/phase1-settlement-south-close-20261229-022617-178-91fce9f1.png`, SHA-256 `d51b013ad8c956974640237283fcf379c08d19b7aa4e02cbb9cc19faef95e58b`. El marcador del log era `[PHASE1 VIEW] south-close`; se distingue el frente/volumen de madera, parte de la empalizada y la entrada. La copa de árboles tapa la parte superior y parte del perímetro.
- **Vista oeste cercana — PASS parcial:** captura guardada con nombre de archivo `phase1-settlement-north-close-20261229-022654-081-f804af29.png`, SHA-256 `bd9ede89d40d33ebea5fa6237f1a047ca40665df8e193b008a2938647e4c7896`. Aunque el nombre heredado del archivo dice north, el marcador en pantalla/log en el momento de captura era `[PHASE1 VIEW] west-close`; clasificarla como **vista oeste**, no norte. Se aprecia el lateral de la empalizada y una torre, con el relieve de montaña detrás.
- **Este/interior — NOT_ACCEPTED:** el archivo `phase1-settlement-east-close-20261229-022737-368-4ffa0ec2.png` se capturó cuando el marcador ya había avanzado a `overview-close`; la imagen quedó bajo el follaje y no documenta la fachada este. `phase1-settlement-interior-cleared-20261229-022822-555-521f0941.png` muestra hojas/obstrucción en primer plano, no un interior legible. No presentar ninguna como PASS.
- La primera pasada rápida `de3dd6da-27ba-441e-9e40-5bd1bf09ba13` sí visitó los cinco marcadores, pero las capturas llegaron tarde y mostraron bosque/ladera; quedó como NOT_ACCEPTED para fachadas/interior. Se ajustó el tiempo por posición y se mantuvo la cámara en espectador para la sesión posterior.
- **Conclusión:** se acepta evidencia visual parcial de la presencia y forma exterior (sur, oeste y vista elevada). No se aceptan todavía la cara norte, la cara este ni el interior. No es aceptación estética final ni confirma adaptación en otros biomas/relieves; la Fase 1 permanece IN_PROGRESS.
- **Cierre:** la sesión final terminó de forma controlada con `STOPPED`/exit 143; AegisDesk quedó `READY`, `displayActive=false`, `orphanProcesses=[]`. Los únicos errores registrados fueron narrador/OpenAL no disponibles; no impidieron cargar el mundo ni capturar imágenes.

Pendiente para cerrar inspección visual: corregir el encuadre norte/este/interior (la vegetación y el relieve impiden línea de visión) y repetir la revisión cercana de la variante `core_spruce` en un bioma/relieve distinto. La lectura directa de GoalSelector tras recarga natural ya es PASS (sección 11.15). No iniciar Fase 2 hasta completar la inspección visual, la cobertura de biomas/relieve y el muestreo de solapamientos.
### Revisión de seis estaciones de cámara — PASS exterior parcial (30-dic-2026)

Se repitió la inspección desde una plantilla desechable de la muestra natural de semilla 42, con el datapack de cámara corregido para esperar 100 ticks tras cada teleport antes de emitir el marcador READY. Las seis posiciones quedaron confirmadas por el log; se capturó en los marcadores y no por estimación del tiempo de cámara.

- Sesión AegisDesk: `e7743331-376f-456e-9d87-2316f01919d1`. GameDir: `build/visual-tests/game/e7743331-376f-456e-9d87-2316f01919d1`. `worldReady=true`, servidor integrado iniciado, jugador conectado, LWJGL 3.3.3+5, Xvfb 1280×720 y renderer Mesa llvmpipe. Marcadores `from-north`, `from-south`, `from-west`, `from-east`, `overview` e `interior` aparecen en el log `build/visual-tests/game/e7743331-376f-456e-9d87-2316f01919d1/logs/latest.log`.
- **Norte — PASS de cobertura exterior:** `build/visual-tests/captures/e7743331-376f-456e-9d87-2316f01919d1/from-north-20261230-073401-268-489562cd.png`; SHA-256 `30f09a7fe1ee503efd1498737c19f25aea36e7ccc8cd72ce2f6bb469433619ec`. Se distingue la estructura de madera, aunque las copas ocultan partes del recinto.
- **Sur — PASS de cobertura exterior:** `build/visual-tests/captures/e7743331-376f-456e-9d87-2316f01919d1/from-south-20261230-073432-103-50fb8574.png`; SHA-256 `bd20f8d805935bf9845fcfd8d1f3886c4d1c400c2e64bb929c8a48cf86f07963`. Se aprecian distintos volúmenes de madera interiores y el borde del recinto; bosque y ladera condicionan la lectura.
- **Oeste — PASS de cobertura exterior, mejor lectura del recinto:** `build/visual-tests/captures/e7743331-376f-456e-9d87-2316f01919d1/from-west-20261230-073503-307-51978223.png`; SHA-256 `d4aea75d6e70436fd37f17988c80a886fc1e42d3577edcec06e821150125a8e6`. Se reconoce el perímetro amurallado de madera y varias construcciones/módulos alrededor de un espacio interior abierto; aún hay árboles dentro o junto al perímetro.
- **Este — PASS de cobertura exterior:** `build/visual-tests/captures/e7743331-376f-456e-9d87-2316f01919d1/from-east-20261230-073541-291-c674af61.png`; SHA-256 `9cfc74d1868b5ff6a413170b486b41dd06092c434902bf092009197ab14d7fd4`. La estructura se relaciona con una ladera que contiene una cavidad/cueva y cursos de agua; el follaje reduce la visibilidad del conjunto desde este lado.
- **Vista elevada — PASS de lectura de planta y emplazamiento:** `build/visual-tests/captures/e7743331-376f-456e-9d87-2316f01919d1/overview-20261230-073616-951-de949d28.png`; SHA-256 `d7e88e1337aeb8c43720fd4ee84f4b68f68c39c21924af54d1fb7752d6bf6b6c`. Se ve la huella del recinto, los módulos internos, el borde del bosque, la masa de agua y el relieve abierto adyacente.
- **Interior — NOT_ACCEPTED:** `build/visual-tests/captures/e7743331-376f-456e-9d87-2316f01919d1/interior-20261230-073654-917-58e3ffd6.png`; SHA-256 `c50f0a756d0ae4b751e6b7f719fa087eaa02d6f10ef12786556fcbf24aab69a6`. La cámara en (2924.5, 77, -3684.5) quedó dentro/debajo de una copa y las hojas llenan casi todo el encuadre. No permite evaluar habitaciones, circulación, entradas ni el patio interior. La captura no es una evidencia de defecto de la estructura: es un encuadre inválido.

**Límites de esta sesión:** el mundo de prueba continuó ejecutando el spawner personalizado y aparecieron trazas de [Siege], por lo que no fue una escena estática/limpia. Los mensajes de narrator/OpenAL ausentes no impidieron que el cliente cargara el mundo ni capturara. La sesión se detuvo explícitamente y quedó STOPPED (exit 143); se preservaron GameDir, log y capturas. No se modificaron recursos productivos, NBT originales ni el mundo original.

**Aclaración de evidencia posterior:** las sesiones e774 y 762a se iniciaron antes de la edición del source `AggressiveZombieEntity.java` registrada a las 07:45:35 UTC. Por ello, los logs de CustomSpawner/asedio de esas dos pasadas no aceptan ni rechazan la política de mutación que se corrigió después. Sus capturas siguen siendo válidas para la lectura visual de la estructura. La verificación runtime posterior a la recompilación forzada está documentada en 11.17.

**Conclusión actualizada:** la cobertura visual exterior queda aceptada de forma parcial en las cuatro orientaciones y desde arriba; la inspección interior sigue abierta. No es aceptación estética final ni demuestra adaptación a otros biomas/relieves. La Fase 1 permanece IN_PROGRESS.


#### Pasada complementaria con cámara oblicua central — diagnóstico adicional (30-dic-2026)

Se repitió la secuencia en otra copia desechable de la misma muestra natural de semilla 42, con siete estaciones y 1.200 ticks por estación. El datapack teletransportó primero y emitió `[PHASE1 VIEW READY]` al tick siguiente; un proceso de espera leyó el marcador exacto antes de solicitar cada captura. La sesión terminó después de `[PHASE1 VISUAL] all camera stations visited` y se detuvo de forma controlada.

- **Sesión:** `762a1943-d710-4c43-9fd9-d9458a3eb340`; GameDir `build/visual-tests/game/762a1943-d710-4c43-9fd9-d9458a3eb340`; plantilla `build/visual-tests/world-templates/phase1-review-20261230-b/VisualWorld`. `worldReady=true`, servidor integrado iniciado, jugador conectado, Xvfb 1280×720 y Mesa llvmpipe.
- Estaciones confirmadas: `from-north`, `from-south`, `from-west`, `from-east`, `overview`, `interior-ground` y `central-oblique`. Las siete PNG se leyeron mediante ImageIO y se verificaron como 1280×720; se conservaron en `build/visual-tests/captures/762a1943-d710-4c43-9fd9-d9458a3eb340/`.
- **Central-oblique — PASS parcial de lectura interior:** `build/visual-tests/captures/762a1943-d710-4c43-9fd9-d9458a3eb340/central-oblique-20261230-072738-603-6d0598c3.png`; SHA-256 `e74859f7d3e209663f9794520bd1f7128689760235a5f1799d5a94513fc2570e`. La cámara a altura intermedia permite distinguir el patio, varios edificios y partes de la empalizada, mejor que la vista de suelo.
- **Interior-ground — NOT_ACCEPTED:** `interior-ground-20261230-072640-810-b21d9be2.png`; SHA-256 `1b912b8e7c2f6072f62340de080adbf71ac11db4038253b0325185576344171d`. La copa bloquea casi toda la imagen; no demuestra que falten bloques ni permite evaluar distribución interior.
- **Este y overview:** `from-east-20261230-072440-248-1ba77780.png` (SHA-256 `684a1bb66f47be0e4c57e3c9936e5485b6a0b2351a75cfcb8efb274ee079d84c`) y `overview-20261230-072538-756-c42a543a.png` (SHA-256 `5b29b1ef80b43cbc81dc8b2cb581fef8ee2ea3fa711baa682e1058d11e4aa98a`). La copa arbórea y el relieve siguen limitando la lectura desde el este; la vista elevada conserva una lectura general de la huella.
- Los marcadores se sincronizaron con las capturas, pero la inspección sigue siendo visual parcial: aparecen enemigos del CustomSpawner y la prueba no es una escena estática. Los avisos de OpenAL/narrador afectan audio, no la validez de las imágenes. Esta pasada complementa la sesión e774… documentada arriba; no sustituye la inspección interior ni cierra Fase 1.

### 11.15 Restauración runtime de GuardCombatGoal tras carga natural desde Anvil — PASS (29-dic-2026)

**Resultado: PASS, 3/3 guardias naturales cargados desde la copia persistida; exactamente un `GuardCombatGoal` en el `GoalSelector` de cada entidad después de `EntityJoinLevelEvent`.** Esta prueba cierra la observación runtime que faltaba en 11.10. No se ejecutó `/summon`, `/place structure`, ni se fabricaron guardias para el ensayo; se reutilizó el mismo mundo desechable de semilla 42 que ya contenía los tres guardias escritos a `entities/r.5.-8.mca` tras el ciclo de descarga/reapertura de 11.9.

- **Fuente de datos:** copia de `build/visual-tests/game/settlement-natural-seed-4-guard-save-unload/saves/VisualWorld`, cuya región de entidades `entities/r.5.-8.mca` ya contenía los mismos tres UUID/roles/equipos documentados en 11.9. La copia se abrió en un GameDir nuevo; el original del usuario y las carpetas productivas `run/` no se utilizaron.
- **Sesión aceptada:** `4bf8741b-17fd-4d66-88b5-20be7189b903`; GameDir `build/visual-tests/game/phase1-goal-selector-reload-20261229-b`; log de cliente `build/visual-tests/game/phase1-goal-selector-reload-20261229-b/logs/latest.log`; log AegisDesk `build/visual-tests/logs/phase1-goal-selector-reload-20261229-b/minecraft.log`.
- **Entorno:** Minecraft 1.21.1, NeoForge 21.1.249, Java 21, LWJGL 3.3.3+5, Xvfb 1280×720 y Mesa llvmpipe. `worldReady=true`, `integratedServerStarted=true`, `playerJoinedGame=true`.
- **Carga natural:** el datapack de laboratorio limpió una etiqueta persistida de un intento anterior, acercó al jugador a la región natural `(2924.5,78,-3678.5)` y no añadió tickets `forceload`. La función de carga retiró cualquier ticket previo; la función de tick no ejecutó `forceload add`. Al pasar el jugador al radio de simulación, Minecraft volvió a cargar las entidades del chunk desde el guardado.
- **Instrumentación temporal:** durante esta única sesión se añadió a `GuardRuntimeEvents.onEntityJoin`, detrás de la propiedad JVM `-Ddevilrpg.debugGuardGoalSelector=true`, una lectura de `villager.goalSelector.getAvailableGoals()` inmediatamente después de `GuardService.installGuardRuntime(villager)`. El log produjo exactamente estas tres líneas:

```text
[GOAL SELECTOR PROBE] trigger=EntityJoinLevelEvent uuid=9f34c827-07d7-40ac-91b8-441a9ef37b18 pos=BlockPos{x=2922, y=72, z=-3684} GuardCombatGoal=1
[GOAL SELECTOR PROBE] trigger=EntityJoinLevelEvent uuid=fbd24c52-dc00-4cf4-9d4c-8f41ce7f90fb pos=BlockPos{x=2926, y=72, z=-3684} GuardCombatGoal=1
[GOAL SELECTOR PROBE] trigger=EntityJoinLevelEvent uuid=169ffa23-da48-46a3-a92e-7a414d2a8d81 pos=BlockPos{x=2924, y=72, z=-3678} GuardCombatGoal=1
```

- **Conteo independiente:** el escaneo por proximidad devolvió `[NATURAL FRESH RESULT] villagers96=3 guards96=3`. Los UUID NBT reportados por la función del datapack corresponden a las mismas tres entidades persistidas en 11.9: `[I;-1623930841,131547308,-1850194918,-1628210408]` (puesto 0, espadachín), `[I;-70103982,-603960076,-1655926975,-830500613]` (puesto 1, arquero) y `[I;379583011,-632797533,-1456571839,1294634369]` (puesto 2, espadachín). El arquero mantuvo arco y 16 flechas; los espadachines, espada y escudo; los tres conservaban armadura completa.
- **Intento previo no aceptado:** la sesión `4a82f5bd-9eb4-4d29-912a-3ca73fed8a42` quedó en `villagers96=0 guards96=0` porque el mundo persistía una etiqueta de jugador antigua y el datapack no reubicó al jugador. Se corrigió usando `drpg_goal_probe_ready` y limpiando las etiquetas al cargar. Se clasifica `NOT_ACCEPTED/FIXTURE`, no `FAIL` del mod.
- **Cierre y reversión:** la sesión aceptada terminó controladamente con `STOPPED`/exit 143. Después se retiró la instrumentación temporal de `GuardRuntimeEvents.java`; `git diff` de ese archivo quedó vacío, de modo que no queda logging diagnóstico ni código productivo añadido. AegisDesk quedó `READY`, `displayActive=false`, `orphanProcesses=[]`.

**Aceptación cerrada:** el evento de carga restaura exactamente un `GuardCombatGoal` en cada uno de los tres guardias naturales tras abrir el mundo persistido y cargar el chunk normalmente. La prueba runtime básica de combate también está aceptada en la sección 11.16: espadachín y arquero causaron daño real, obtuvieron muertes atribuidas y recibieron una baja de progresión. No equivale a una validación de precisión/balance del arquero contra salud completa. La Fase 1 sigue IN_PROGRESS por inspección interior válida, cobertura de biomas/relieves, muestreo 3D de solapamientos con estructuras vanilla y la evaluación adicional del arquero. Las vistas exteriores norte/sur/oeste/este y la vista elevada ya tienen cobertura visual parcial aceptada en 11.14. No iniciar reclutamiento/compañero ni Fase 2/3 todavía.

### 11.16 Aceptación runtime de combate de guardias — daño, muerte y crédito de baja (29-dic-2026)

**Resultado: PASS para el comportamiento básico de espadachín y arquero.** La aceptación se ejecutó con cliente Minecraft real y servidor integrado, no con FakePlayer ni con llamadas directas a métodos de daño. El probe es opt-in y no cambia las constantes ni la lógica productiva de GuardCombatGoal.

- **Código diagnóstico:** `src/main/java/com/chipoodle/devilrpg/guard/GuardCombatRuntimeProbe.java`. Solo se activa con `-Ddevilrpg.guardCombatProbe=true`; la salida se dirige mediante `-Ddevilrpg.guardCombatProbe.root=<ruta>`. Con la propiedad ausente permanece inactivo.
- **Sesión aceptada F:** `7dfd7293-c2df-4e10-b6f6-d54f08026da6`; Minecraft 1.21.1 / NeoForge 21.1.249 / Java 21 / LWJGL 3.3.3+5, Xvfb 1280×720 y Mesa llvmpipe. El cliente informó `worldReady=true`, servidor integrado iniciado y `playerJoinedGame=true`. La sesión se detuvo explícitamente con estado `STOPPED`; display inactivo y `orphanProcesses=[]`.
- **GameDir desechable:** `build/visual-tests/game/guard-combat-runtime-20261229-f`. Se partió de una copia del laboratorio guard-phase1-template, nunca de run/saves ni del mundo personal. La copia incluía un datapack antiguo `devilrpg-guard-render-probe` con funciones load/tick de diagnóstico. Solo en la copia F se dejaron vacías ambas listas de tags para aislar el escenario. La plantilla fuente no se editó.
- **Condiciones:** jugador real conectado, teletransportado por el probe a una plataforma de diagnóstico Y=80 y puesto en supervivencia (`creative=false` en todos los snapshots); dificultad NORMAL; spawn natural desactivado para evitar actores ajenos. Dos salas cerradas separadas. El espadachín tuvo un Zombie sin IA de salud vanilla 20 a distancia horizontal 2. El arquero tuvo otro Zombie sin IA a distancia 12, dentro de la banda HOLD; para verificar una muerte por flecha en el tiempo de prueba, ese objetivo de arquero comenzó con 5/20 HP. La salud reducida es solo fixture y no cambia enemigos productivos.
- **Dotación:** GuardService.recruit llama a GuardLoadout.provisionRecruit; el recluta arquero comenzó con 64 flechas en esta prueba y terminó con 58. Las plantillas de guarnición NBT inspeccionadas en otras pruebas tenían 16 flechas; son contratos distintos (recluta nuevo vs plantilla persistida).
- **Espadachín:** 6 eventos de daño aplicado, 23.616001 de daño total observado; LivingDeathEvent identificó al Villager espadachín como entidad causante y entidad directa. GuardProgression.kills(espadachín)=1.
- **Arquero:** se crearon 6 flechas propiedad del Villager arquero; una flecha aplicó 5.9040003 de daño y mató al Zombie que había empezado con 5/20 HP. LivingDeathEvent identificó al Villager arquero como entidad causante y una Arrow de su propiedad como entidad directa. GuardProgression.kills(arquero)=1.
- **Atribución/retirada:** el probe observó LivingDamageEvent.Post, LivingDeathEvent y EntityLeaveLevelEvent. Para ambos objetivos el motivo de retirada fue KILLED; unrelatedTargetDamageEvents=0. El resultado no se basa únicamente en que una entidad desapareciera.
- **Reporte:** `build/visual-tests/reports/guard-combat-runtime-20261229-f/guard-combat-report.txt`; traza de eventos `build/visual-tests/reports/guard-combat-runtime-20261229-f/guard-combat-event-trace.txt`; log del mundo `build/visual-tests/game/guard-combat-runtime-20261229-f/logs/latest.log`; log de sesión `build/visual-tests/logs/guard-combat-runtime-20261229-f.log`. El reporte dice `GUARD_COMBAT_RUNTIME PASS`, `observationTicks=520`, y los UUID/datos de atribución están dentro de ambos logs.
- **Compilación posterior:** el probe se compiló y ejecutó en runClient F. Después se volvió a ejecutar Gradle 8.8 / Java 21 con `compileJava compileTestJava`: `BUILD SUCCESSFUL in 49s`, exit code 0 (una tarea ejecutada, dos UP-TO-DATE).

#### Límites y resultados no aceptados

- La aceptación PASS F prueba que cada rol puede aplicar daño real, matar un monstruo y recibir crédito de baja en el escenario descrito. No prueba una batalla natural con varios objetivos, la reacción de los guardias a amenazas múltiples, la supervivencia bajo represalia, ni el combate durante persistencia/reload.
- **Precisión del arquero contra salud completa: aún no aceptada.** Run E, en una fixture que conservó al jugador en creativo, creó 18 flechas contra un Zombie de 20 HP a 12 bloques; solo una aplicó 6.888 de daño y el objetivo quedó con 13.112/20. Es una muestra exploratoria pequeña y con limitación de fixture; no constituye un porcentaje de acierto estadístico ni una calibración válida de balance. Antes de modificar speed/dispersion/daño/cooldown, repetir en supervivencia varias veces a 7, 12 y 18 bloques y medir impactos/tiempo de baja.
- **Histórico A–D:** A falló al compilar APIs de la sonda; B quedó bloqueada por una fixture en Y=-60; C tuvo callbacks duplicados cliente/servidor y terminó parcial; D usó una copia con datapack residual y no produjo atribución coherente. Se conservan logs/reportes de esos runs en build; no son resultados PASS ni fallos demostrados del combate productivo. E fue parcial; F es la aceptación corregida.
- La prueba F es una aceptación controlada de mecánica/atribución. No sustituye una prueba de eficacia estadística del arquero ni una observación en un asentamiento natural.

La aceptación básica de combate ya no es un pendiente abierto de Fase 1. Permanecen pendientes: una inspección interior válida sin follaje obstructor, mayor cobertura de biomas y relieves, más round-trips en variantes/semillas, solapamiento 3D con estructuras vanilla, y la matriz adicional de precisión del arquero contra salud completa. No iniciar reclutamiento/compañero (Fase 2/3) hasta cerrar los criterios de worldgen/estructura restantes.

### 11.17 Aceptación runtime parcial — mutación de terreno de zombies ordinarios (30-dic-2026)

**Resultado: PASS parcial para el caso ordinario `worldSiegeIndex=-1`.** No cierra Fase 1 ni prueba toda la navegación; esta es una validación transversal del comportamiento de AggressiveZombieEntity en una copia desechable de la misma muestra natural.

- **Build actual:** Gradle 8.8 / Java 21, job `cd046032-5688-4be8-96fe-b3b837eb1526`. Se ejecutó `gradle --no-daemon -x createMinecraftArtifacts --rerun-tasks compileJava compileTestJava`; `compileJava`, `processResources` y `compileTestJava` se ejecutaron y finalizaron `BUILD SUCCESSFUL in 1m 51s`, exitCode 0, sin timeout. Los artefactos NeoForge 21.1.249 existentes se reutilizaron. El `.class` productivo fue regenerado en `/tmp/aegisdesk-build-output/devilrpg/gradle-build/classes/java/main` después de la fecha de modificación del source. `AggressiveZombieTerrainMutationPolicyTest PASS checks=5` se ejecutó directamente sobre las clases resultantes.
- **Sesión real:** AegisDesk `693e7d6c-4546-45c7-952d-ae61984b0183`; GameDir `build/visual-tests/game/693e7d6c-4546-45c7-952d-ae61984b0183`; cliente Minecraft 1.21.1 / NeoForge 21.1.249 / Java 21, LWJGL 3.3.3+5, Xvfb 1280×720 / Mesa llvmpipe. `worldReady=true`, `integratedServerStarted=true`, `playerJoinedGame=true`. El `cmdline` del JVM del cliente mostró el classpath exacto `/tmp/aegisdesk-build-output/devilrpg/gradle-build/classes/java/main`, no una carpeta de clases antigua.
- **Spawn real:** el log `build/visual-tests/game/693e7d6c-4546-45c7-952d-ae61984b0183/logs/latest.log` registró 25 eventos `CustomSpawner ... SPAWNEADO`: 22 Aggressive Zombie y 3 Frost Vex; los zombies se registraron con `jugador objetivo Dev`. Esto prueba que el spawner produjo entidades en la ventana observada, no que se midiera cuantitativamente su avance de persecución.
- **Sin acciones de mutación observadas:** el mismo log contiene cero eventos `[Siege]` de `pica`, `CAVA`, `ESCALON`, `PUENTE_BLOQUE` o `ABRE BRECHA`. El MCA `build/visual-tests/game/693e7d6c-4546-45c7-952d-ae61984b0183/saves/VisualWorld/entities/r.5.-8.mca` contiene 13 AggressiveZombieEntity en esa región; las 13 tienen `DevilRpgWorldSiegeIndex=-1`. No se afirma que esas 13 representen todos los spawns de la sesión.
- **Diferencia de bloques:** comparación de los 81 chunks de la huella local X=178..186/Z=-236..-228 en `region/r.5.-8.mca` frente a la plantilla original. Se encontró una celda cambiada en chunk `183,-230`, sección Y=4; no se atribuye su causa a las entidades. Conteo explícito: `newCobblestone=0`, `removedCobblestone=0`. Las posiciones de spawn registradas quedaron dentro de la huella comparada.
- **Captura:** `build/visual-tests/captures/693e7d6c-4546-45c7-952d-ae61984b0183/fresh-class-north-20261230-082055-771-41bcb580.png`, SHA-256 `8b22bde4d170665b9b6afe3221a554803dad5e9810c625989e616096c07511ac`.
- **Cierre:** sesión detenida explícitamente, estado STOPPED / exit 143; se preservaron GameDir, NBT, log y captura. Los avisos OpenAL/narrator corresponden al audio del contenedor, no impidieron cargar el mundo.

**Límites:** no se midió una trayectoria de persecución ni se probaron todos los tipos de obstrucción/transición. Tampoco se probó una entidad con índice de asedio positivo. El PASS se limita a la muestra de zombies ordinarios sin índice y a la ausencia de cambios de terreno/cobblestone en la región comparada durante esta sesión. No se cambió el balance ni la lógica productiva durante esta validación. Ver `AGGRESSIVE-ZOMBIE-TERRAIN-MUTATION-ACCEPTANCE-2026-12-30.md` para la traza completa.

## 12. Muestreo ampliado de solapamientos 3D con estructuras vanilla (30-dic-2026)

**Resultado: MEDIDO — 0 intersecciones 3D en la muestra ampliada.** Informe completo: [GUARD-SETTLEMENTS-OVERLAP-SAMPLING-2026-12-30.md](GUARD-SETTLEMENTS-OVERLAP-SAMPLING-2026-12-30.md).

- Se reutilizaron 55 mundos de laboratorio existentes bajo `build/visual-tests/game` (52 con starts militares; 47 copias de la semilla 42) y se añadieron 3 semillas nuevas generadas con servidor dedicado headless en Windows: `1000003` (49 candidatos `random_spread`), `424242` (25) y `20261231` (25). El método y los comandos están en la sección 2 del informe enlazado; la herramienta versionada es `tools/worldgen/structure_overlap_audit.py`.
- Deduplicación por `(seed, structure, chunkX, chunkZ)` y BB unión de todas las piezas. Resultado global: **8 semillas con starts militares, 30 starts militares únicos, 0 intersecciones 3D**; gap 3D mínimo observado **18.0 bloques** (semilla 424242, militar `(-125,-139)` sobre un mineshaft con solape de huella y 18 bloques de separación vertical). En los mundos existentes el gap mínimo fue 72.2 bloques; en las semillas nuevas, 18.0.
- Los 15 starts nuevos se reparten en `core_spruce` (9) y `core_dark_oak` (6), con las cuatro rotaciones y base Y entre 62 y 112 (techo 73..123): ambas plantillas se generaron naturalmente en relieves variados. No se añadieron biomas al tag.
- Se observaron solapes de huella XZ con estructuras subterráneas (mineshafts, trial chambers) sin intersección 3D; la exclusión declarativa sigue siendo solo `minecraft:villages`. No se cambió placement, JSON ni plantillas.
- **Límites:** en las semillas nuevas solo se compararon 11 starts vanilla dentro de ±6 chunks de un start militar (de 741 starts vanilla presentes en el mundo); el resto no se inspeccionó por proximidad. En los mundos existentes la cobertura es la heredada. La Fase 1 sigue IN_PROGRESS: interior visual a nivel de suelo/circulación, más biomas en el tag y round-trip en más semillas/variantes continúan abiertos. La matriz de precisión del arquero existente está documentada como MEASURED en `GUARD-COMBAT-RUNTIME-ACCEPTANCE-2026-12-29.md` §7 y no como aceptación de balance.

## 13. Cierre de criterios medibles de Fase 1 (30-dic-2026, tarde local)

- **Interior visual a nivel de suelo y circulación — PASS:** 10 estaciones de cámara con `SettlementInteriorCaptureProbe` en copia desechable de la plantilla de la semilla 42; 9 capturas aceptadas (patio desde el muro norte, vistas oblicuas, camino, fachadas con puertas/ventanas, interiores de ambos edificios y portón) y 1 `NOT_ACCEPTED` descartada (`courtyard-east`, cámara dentro del muro). `tools/worldgen/settlement_walkability_audit.py`: 414 columnas caminables, 391 alcanzadas desde el interior del portón con puertas/portones abribles, incluyendo patio norte/sur e interiores de ambos edificios. Observaciones: abedul natural dentro del patio (~2925, 72–79, -3678) que no corta la conectividad, y hierba del terreno dentro del edificio derecho (cosmética). Detalle y hashes: [PHASE1-INTERIOR-ROUNDTRIP-AND-ARCHER-TTK-2026-12-30.md](PHASE1-INTERIOR-ROUNDTRIP-AND-ARCHER-TTK-2026-12-30.md) §1.
- **Round-trip natural `core_spruce` — PASS:** semilla 1000003, chunk (114,98); visita con cliente real → 3 guardias frescos (2 espadachines + 1 arquero); recarga en servidor dedicado (otro JVM) → mismos 3 UUID, roles/puestos 0/0, 1/1, 0/2, equipo completo, `loadedFromDisk=true` y exactamente 1 `GuardCombatGoal` por guardia. Hallazgo: `forceload` sin jugador no persiste entidades de estructura. Detalle: mismo informe §2.
- **Biomas y relieve — cubiertos:** los 15 starts de las 3 semillas nuevas (1000003, 424242, 20261231) se reparten en 5 biomas: forest 5, plains 4, birch_forest 2, sunflower_plains 2, old_growth_birch_forest 2. 9 `core_spruce` + 6 `core_dark_oak`, 4 rotaciones, base Y 62..112 (techo 73..123). El tag se mantuvo en 9 biomas durante esta medición; después fue ampliado a 17 y validado de nuevo (sección 14).
- **Arquero — MEDIDO:** matriz nueva en supervivencia contra Zombie de 20 HP (7/12/15.5 bloques × 3 réplicas, 1400 ticks): 8/9 bajas, todas por flecha del arquero, `otherDamageEvents=0`; precisión agrupada 7.2 % / 15.0 % / 31.6 %; TTK mediano 61.5 s / 36.9 s / 14.8 s; un caso a 7 bloques sin baja en la ventana (13.112 HP restantes). Detalle: mismo informe §3.
- **Persecución de `AggressiveZombie` — PASS en fixture con LOS:** zombie ordinario `worldSiegeIndex=-1` (misma ruta `EntityType.create` del `CustomSpawner`) a 28.35 bloques con LOS adquiere objetivo en tick 20 y cierra a 17.66 bloques antes de ser abatido por los guardias del asentamiento; los 2 spawns naturales de la fixture (38–55 bloques) no tenían LOS y no adquirieron objetivo. Informe: [AGGRESSIVE-ZOMBIE-PURSUIT-RUNTIME-2026-12-30.md](AGGRESSIVE-ZOMBIE-PURSUIT-RUNTIME-2026-12-30.md).
- **Validación de este cierre:** `compileJava compileTestJava guardContractTest guardRuntimeTest militarySettlementWorldgenContractTest militarySettlementPlacementDistributionTest` → `BUILD SUCCESSFUL in 1m 13s` (GuardContract 36, GuardRuntimeIntegration 214, MilitarySettlementWorldgen 136, PlacementDistribution 40,386 assertions); `lint` estricto PASS (`BUILD SUCCESSFUL in 57s`; Checkstyle main 497 archivos / 0 errores, test 142 archivos / 0 errores; log `build/tmp/closure-lint-20261230.log`).
- **Estado:** Fase 1 completa en sus criterios de aceptación medibles. La ampliación del tag de biomas quedó aprobada, ejecutada y validada (sección 14); **Fases 2/3 (reclutamiento/compañero), 4/5 y resurrección siguen sin iniciar**.

## 14. Ampliación del tag de biomas — aprobada y validada (30-dic-2026, tarde)

- **Cambio:** `military_settlement` pasa de 9 a **17 biomas**. Añadidos: `snowy_plains`, `dark_forest`, `grove`, `snowy_taiga`, `savanna`, `savanna_plateau`, `meadow` y `cherry_grove`. Se mantienen fuera océanos, ríos, pantanos/manglares, playas, desiertos, badlands, junglas, `mushroom_fields`, picos/laderas nevadas y biomas `windswept` extremos.
- **Contrato:** `MilitarySettlementWorldgenContractTest` fija el conjunto exacto de 17 biomas, 26 descartes y prohíbe entradas extra. Resultado: `MILITARY_SETTLEMENT_WORLDGEN_TEST: OK (166 assertions)`.
- **Worldgen real:** tres semillas frescas (`42`, `1000003`, `424242`), 49 candidatos `random_spread` por semilla, 147 candidatos en total. Resultado: **40 asentamientos aceptados**, **14 en 6 de los biomas añadidos** (`savanna` 6, `cherry_grove` 2, `dark_forest` 2, `grove` 2, `snowy_plains` 1, `snowy_taiga` 1); `meadow` y `savanna_plateau` quedaron permitidos por el contrato pero no aparecieron en la muestra. Los 40 starts incluyen ambas plantillas (23 `core_spruce`, 17 `core_dark_oak`), las cuatro rotaciones y base Y 62..134.
- **Solapamientos observados en esos mundos:** 40 starts militares únicos frente a 986 starts vanilla con BB presentes en las regiones escaneadas; **0 intersecciones 3D**, con 2 pares subterráneos a <16 bloques (mineshafts a 14.0 y 15.0 bloques por debajo de la base, con solape de huella XZ). La exclusión declarativa no cambió y sigue siendo solo `minecraft:villages`; no se hizo una pasada global nueva de vecindad ±6 chunks ni una auditoría global de densidad.
- **Límites:** la muestra cubre 6 de los 8 biomas añadidos y no juzga a pie accesibilidad/encaje visual en cada start; la ampliación puede aumentar posiciones aceptadas al eliminar el filtro de bioma, sin cambiar spacing/separation.
- **Informe completo y evidencia:** [BIOME-TAG-EXPANSION-2026-12-30.md](BIOME-TAG-EXPANSION-2026-12-30.md).
- **Estado:** Fase 1 completa; Fases 2/3, 4/5 y resurrección sin iniciar.







