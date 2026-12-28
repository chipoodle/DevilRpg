# Fase 1 — Worldgen de asentamientos militares (prototipo inicial)

**Fecha de trabajo:** 28-dic-2026  
**Rama:** `feature/autonomous-village`  
**Estado:** FASE 1 IN_PROGRESS — prototipo y colocación manual PASS; contratos estáticos PASS; prueba del algoritmo `random_spread` PASS (7 semillas / 11,767 candidatos); `LocateCommand` encontró worldgen natural en 3 semillas (`123456789`, `987654321`, `20261228`). Revisión visual, terreno, distancias de estructuras aceptadas y exclusiones globales siguen pendientes.  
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
4. Ampliar la prueba de `LocateCommand` a más semillas y medir distancias entre ubicaciones realmente encontradas, biomas y chunks nuevos.
5. Comprobar exclusiones respecto de estructuras vanilla además de aldeas y validar relieve, accesibilidad, colisiones y orientación.
6. Preparar carga normal/reapertura de mundo desechable para confirmar identidad, equipo y goal de los tres guardias de cada asentamiento; comparar renderer vanilla/guardia en condiciones controladas.
7. Inspeccionar ambas variantes con luz diurna y actualizar este documento, bitácora, estado y pendientes con evidencias PASS/FAIL/NOT_RUN.

No reclutar guardias ni implementar seguimiento/compañero en esta fase. Eso pertenece a Fase 2/3 y depende de cerrar el contrato de worldgen y revisar la experiencia visual.

## 11. Revalidación de distribución y worldgen natural (28-dic-2026, continuación)

**Referencia:** rama `feature/autonomous-village`, HEAD corto `14b41082` al inicio de la continuación. Se conservaron sin cambios los artefactos y mundos de laboratorio que ya existían.

### 11.1 Contrato real de `random_spread`

Se ejecutó `gradle --no-daemon militarySettlementPlacementDistributionTest` con Java 21 y Gradle Wrapper 8.8. Resultado: **PASS**, `BUILD SUCCESSFUL in 1m 23s`.

- 35,338 assertions.
- Siete semillas: 1, 2, 3, 42, 123456789, 8726948112533154197 y 20261228.
- 11,767 candidatos calculados por la implementación real de Minecraft (1,681 regiones por semilla).
- Determinismo por semilla/región, variación entre semillas, cobertura de los cuatro cuadrantes y límites de cada región: PASS.
- Separación mínima observada entre candidatos de regiones adyacentes: 41 chunks.

**Alcance:** esta prueba ejecuta `RandomSpreadStructurePlacement.getPotentialStructureChunk` de Minecraft 1.21.1. Comprueba el algoritmo y sus coordenadas candidatas; no crea terreno, no valida biomas, no demuestra que cada candidato se convierta en `StructureStart` y no mide por sí sola la separación euclidiana entre estructuras finalmente aceptadas. Los 41 chunks son una medición de candidatos, no una garantía global de distancia entre asentamientos generados.

### 11.2 Localización natural en mundos desechables

Se revisaron los logs y el `level.dat` de tres GameDirs aislados (todos con la dimensión Overworld y el datapack de sonda habilitado):

| Semilla | Evidencia | Resultado |
|---:|---|---|
| `987654321` | `LocateCommand` encontró `devilrpg:military_settlement`; datapack informó `locate_success=1`. | **PASS** — búsqueda natural encontró al menos un asentamiento. |
| `20261228` | `LocateCommand` informó `locate_distance_chunks=497` desde el spawn. | **PASS** — encontró una ubicación natural; distancia reportada 497 chunks (7,952 bloques). |
| `123456789` | En la copia aislada `settlement-natural-seed-1-reprobe`, se añadió la función/tag de carga que faltaban y se corrigió el `tick` para no reprogramar continuamente la tarea; el log confirmó `LocateCommand: Locating element devilrpg:military_settlement took 1054 ms` y `[NATURAL WORLDGEN] locate_success=1`. `level.dat` confirmó `SEED=123456789`. | **PASS** — la búsqueda natural encontró al menos un asentamiento. La reparación fue exclusiva del datapack de sonda en la copia desechable, no de recursos ni código del mod. |

Evidencia conservada:
- Semilla `987654321`: `build/visual-tests/logs/settlement-natural-seed-2/minecraft.log`; captura `build/visual-tests/captures/settlement-natural-seed-2/natural-seed-2-inspected-20261228-073538-816-cb990b70.png`.
- Semilla `20261228`: `build/visual-tests/logs/settlement-natural-seed-3/minecraft.log`; GameDir `build/visual-tests/game/settlement-natural-seed-3`. La sesión llegó a `worldReady=true`, `integratedServerStarted=true` y `playerJoinedGame=true`; se dejó su proceso controlado por la sesión previa.
- Semilla `123456789`: log final `build/visual-tests/logs/settlement-natural-seed-1-reprobe/minecraft.log`; copia del GameDir `build/visual-tests/game/settlement-natural-seed-1-reprobe`; captura `build/visual-tests/captures/settlement-natural-seed-1-reprobe/seed1-reprobe-scheduled-20261228-081926-347-ed015c7c.png`. El `level.dat` de esta copia conserva `SEED=123456789`. El pack original y el mundo original no se modificaron.

La localización natural en tres semillas aporta evidencia de que el juego reconoce y encuentra inicios generados por el StructureSet, a diferencia de `/place structure`. **No cierra** la inspección de terreno, la ausencia de solapamientos con mansiones/puestos/monumentos/trial chambers, la orientación/altura de la estructura, su aspecto completo ni la persistencia de guardias tras guardar y volver a cargar el mundo.

### 11.3 Matriz de políticas y límites del gate

Se intentó `gradle --no-daemon policyTest` con Java 21 y timeout de 900 segundos. El job terminó `TIMED_OUT` / exit code 137 a los 900,069 ms; por eso el comando agregado **no** se registra como `BUILD SUCCESSFUL`. Antes del timeout pasaron las dependencias nuevas: `GUARD_RUNTIME_INTEGRATION_TEST: OK (102 assertions)`, `MILITARY_SETTLEMENT_PLACEMENT_DISTRIBUTION_TEST: OK (35,338 assertions)` y `MILITARY_SETTLEMENT_WORLDGEN_TEST: OK (124 assertions)`, junto con la primera parte de la lista histórica.

Para no repetir suites ya ejecutadas ni confundir timeout con fallo, se ejecutaron por separado las 42 clases restantes de `policyTest` mediante la tarea temporal `policyTestRemainder` (init script solo en `build/tmp`, no versionado). Resultado: **PASS**, `BUILD SUCCESSFUL in 2m 23s`; incluye `GuardContractPolicyTest` (36 assertions), progresión, navegación, combate, generación, ritual y kiosco. En conjunto, todas las clases enumeradas en `policyTest` quedaron ejecutadas y sin fallos, repartidas entre el primer intento (antes del timeout) y el lote de continuación; no se debe afirmar que una sola invocación de `policyTest` terminó correctamente.

### 11.4 Recompilación y análisis estático

- Tras retirar un import sin uso y agregar el salto de línea final de `MilitarySettlementWorldgenContractTest.java`, se ejecutó `gradle --no-daemon compileJava compileTestJava`, Java 21 / Gradle Wrapper 8.8. Resultado: **PASS**, `BUILD SUCCESSFUL in 38s`; `compileJava` quedó UP-TO-DATE y `compileTestJava` se ejecutó.
- Checkstyle en el source set `test`: el reporte `build/reports/checkstyle/test.xml` registró 138 archivos y 0 errores después de las correcciones; incluye los tres tests nuevos de asentamientos/guardias.
- `lint` completo queda **NOT_CERTIFIED**: las invocaciones con timeout de 90 s y 300 s no terminaron. `checkstyleMain` aislado se detuvo de forma controlada tras observar que el worker seguía recorriendo el montaje compartido y no producía `main.xml`. No declarar PASS global de Checkstyle ni interpretar el timeout como hallazgo de código.

### 11.5 Criterios aún abiertos

La Fase 1 permanece **IN_PROGRESS**. Ya hay tres semillas con `LocateCommand` PASS; ampliar la muestra natural y medir posiciones/distancias de estructuras aceptadas (no solo candidatos), revisar varios biomas y relieve, comprobar exclusiones con las demás estructuras vanilla, observar las dos variantes completas de día, comparar renderer vanilla/guardia y validar guardias con cierre normal/reapertura y recarga real de chunks. No iniciar reclutamiento/compañero (Fases 2/3) ni resurrección en este bloque.

