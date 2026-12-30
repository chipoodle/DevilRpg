# Ampliación del tag de biomas del asentamiento militar — 30-dic-2026

**Rama:** `feature/autonomous-village`  
**HEAD base:** `55beb843de803f9c0918aaa6b57c2d7245e4f6bf` (`fix(bear): restore MountBear right-click mount and storage`)  
**Autorización:** el usuario aprobó expresamente ampliar el tag de biomas del asentamiento militar.  
**Estado:** **COMPLETADO Y VALIDADO** — el tag pasa de 9 a 17 biomas; contrato exacto PASS (166 aserciones); worldgen real en tres semillas frescas generó 40 asentamientos, 14 de ellos en 6 de los 8 biomas añadidos; la auditoría 3D de esos mundos observó 0 intersecciones.

## 1. Alcance

Se modificó únicamente:

- `src/main/resources/data/devilrpg/tags/worldgen/biome/has_structure/military_settlement.json`.
- `src/test/java/com/chipoodle/devilrpg/world/MilitarySettlementWorldgenContractTest.java` para fijar el conjunto exacto y los descartes.
- Documentación de continuidad y evidencia.

No se cambiaron el placement `random_spread` (spacing 80 / separation 40 / salt 14272635), la exclusión de `minecraft:villages`, las dos plantillas NBT, el pool, las entidades guardia, el número de guardias, el balance, las skills ni ningún sistema de mapas. El análisis de viabilidad del mapa vanilla de la piedra de invocación se respondió en la conversación y **no se implementó**.

## 2. Conjunto aprobado (17 biomas)

Valores anteriores (9): `plains`, `sunflower_plains`, `forest`, `flower_forest`, `birch_forest`, `old_growth_birch_forest`, `taiga`, `old_growth_pine_taiga`, `old_growth_spruce_taiga`.

Valores añadidos (8):

| Grupo | Biomas |
|---|---|
| Llanura fría | `minecraft:snowy_plains` |
| Bosques | `minecraft:dark_forest`, `minecraft:grove` |
| Taiga | `minecraft:snowy_taiga` |
| Sabana / pastizal cálido | `minecraft:savanna`, `minecraft:savanna_plateau` |
| Pradera / bosque de montaña suave | `minecraft:meadow`, `minecraft:cherry_grove` |

Total: **17**. La lista incluye ahora todos los valores de los tags vanilla `#minecraft:is_forest` e `#minecraft:is_taiga` y añade llanura nevada, sabana/altiplano y pradera/cerezal como variantes afines.

Descartes revisados (26 comprobados explícitamente): océanos y océano glacial, río, pantano/manglar, playas, desierto, badlands y sus variantes, junglas y variantes, colinas/bosques/sabanas `windswept`, picos de hielo/roca, laderas nevadas, `ice_spikes` y `mushroom_fields`. Se mantienen fuera por agua, vegetación/escala no compatible con el prototipo, o relieve extremo. El contrato exige además que no exista ninguna entrada extra accidental (`biomes.equals(expected)`).

El tag sigue siendo un **filtro de bioma**, no un validador de suelo, pendiente, agua o terreno transitable. La aceptación final de una posición sigue dependiendo de la colocación real de la estructura.

## 3. Contrato estático y validación

- `MilitarySettlementWorldgenContractTest` conserva todas las comprobaciones anteriores y ahora fija el conjunto exacto de 17 biomas, comprueba 26 descartes y rechaza entradas extra.
- Comando: `.\gradlew.bat --offline --console=plain compileJava processResources compileTestJava militarySettlementWorldgenContractTest`.
- Resultado: **PASS**, `MILITARY_SETTLEMENT_WORLDGEN_TEST: OK (166 assertions)`, `BUILD SUCCESSFUL in 33s` (antes 136 aserciones).
- Log: `build/tmp/biome-expansion-contract.log`.
- El JAR de recursos procesados (`build/resources/main`) contiene el tag nuevo antes de lanzar los servidores de validación.

## 4. Worldgen real con el tag ampliado

### Método

- Servidor dedicado de desarrollo, Minecraft 1.21.1 / NeoForge 21.1.249 / Java 21, con `-Dfml.modFolders` apuntando a `build/classes/java/main` y `build/resources/main`.
- GameDirs desechables: `build/overlap-lab/biome-b30-seed-42`, `biome-b30-seed-1000003`, `biome-b30-seed-424242`.
- Para cada semilla se generaron y forzaron 49 candidatos `random_spread` (regiones `[-3..3]²`) con una ventana de 3×3 chunks cada uno. Se guardó con `save-all flush`, se detuvo el servidor normalmente y se leyeron los `StructureStart` de Anvil.
- El bioma de cada asentamiento aceptado se leyó de la paleta de biomas de la sección de chunk en el centro de su huella (25×25). No se usó `/place template` ni `/locate` para fabricar la evidencia.

### Resultados por semilla

| Semilla | Candidatos | Asentamientos aceptados | En biomas añadidos | Tiempo del pase (s) |
|---:|---:|---:|---:|---:|
| 42 | 49 | 10 | 5 | 311.7 |
| 1000003 | 49 | 11 | 4 | 345.0 |
| 424242 | 49 | 19 | 5 | 305.1 |
| **Total** | **147** | **40** | **14** | — |

**40 asentamientos reales** en **13 biomas distintos**. De los 8 biomas añadidos se observaron **6** con asentamientos aceptados; `meadow` y `savanna_plateau` están en el tag y en el contrato, pero no aparecieron en esta muestra.

| Bioma | Aceptados | Grupo |
|---|---:|---|
| `forest` | 10 | ya existente |
| `plains` | 6 | ya existente |
| `savanna` | 6 | **añadido** |
| `old_growth_birch_forest` | 3 | ya existente |
| `birch_forest` | 2 | ya existente |
| `sunflower_plains` | 2 | ya existente |
| `taiga` | 2 | ya existente |
| `cherry_grove` | 2 | **añadido** |
| `dark_forest` | 2 | **añadido** |
| `grove` | 2 | **añadido** |
| `old_growth_spruce_taiga` | 1 | ya existente |
| `snowy_plains` | 1 | **añadido** |
| `snowy_taiga` | 1 | **añadido** |
| **Total** | **40** | **14 en biomas añadidos** |

### Asentamientos aceptados en biomas añadidos

| Semilla | Chunk | Bioma | Variante / rotación | Base-Y .. techo-Y |
|---:|---:|---|---|---:|
| 42 | (-43,191) | `savanna` | `core_spruce` / NONE | 85..96 |
| 42 | (-216,-64) | `savanna` | `core_dark_oak` / CLOCKWISE_90 | 63..74 |
| 42 | (-201,86) | `cherry_grove` | `core_spruce` / NONE | 123..134 |
| 42 | (9,270) | `savanna` | `core_spruce` / NONE | 83..94 |
| 42 | (116,187) | `savanna` | `core_spruce` / CLOCKWISE_90 | 63..74 |
| 1000003 | (-61,-139) | `snowy_plains` | `core_dark_oak` / CLOCKWISE_90 | 95..106 |
| 1000003 | (-69,110) | `savanna` | `core_spruce` / COUNTERCLOCKWISE_90 | 62..73 |
| 1000003 | (197,31) | `savanna` | `core_spruce` / CLOCKWISE_180 | 62..73 |
| 1000003 | (248,259) | `grove` | `core_dark_oak` / CLOCKWISE_90 | 134..145 |
| 424242 | (17,-56) | `grove` | `core_spruce` / COUNTERCLOCKWISE_90 | 117..128 |
| 424242 | (12,38) | `dark_forest` | `core_spruce` / CLOCKWISE_180 | 67..78 |
| 424242 | (241,-60) | `dark_forest` | `core_dark_oak` / COUNTERCLOCKWISE_90 | 92..103 |
| 424242 | (241,-124) | `cherry_grove` | `core_dark_oak` / COUNTERCLOCKWISE_90 | 103..114 |
| 424242 | (253,-234) | `snowy_taiga` | `core_dark_oak` / COUNTERCLOCKWISE_90 | 67..78 |

En los 40 starts: 23 `core_spruce` y 17 `core_dark_oak`; las cuatro rotaciones (`NONE` 11, `CLOCKWISE_90` 10, `CLOCKWISE_180` 8, `COUNTERCLOCKWISE_90` 11); base Y **62..134** y techo Y **73..145**. Los 14 starts de biomas añadidos incluyen 8 `core_spruce` y 6 `core_dark_oak` y las cuatro rotaciones.

### Solapamientos observados en los mundos nuevos

Se pasó la herramienta versionada `tools/worldgen/structure_overlap_audit.py audit` sobre los tres GameDirs completos:

- 3 semillas únicas, **40 starts militares únicos**, 986 starts vanilla con BB presentes en las regiones escaneadas.
- **0 intersecciones 3D** y 0 pares con intersección de bloques.
- Gap 3D mínimo observado: **14.0 bloques** — semilla 1000003, start `(197,31)`, `minecraft:mineshaft` con solape de huella XZ (`gapHoriz=0.0`) y 14 bloques de separación vertical. Segundo caso: semilla 424242, start `(163,-211)`, mineshaft a 15.0 bloques con solape de huella. Ambos son estructuras subterráneas, sin intersección de volúmenes; hay **2 pares con gap 3D < 16 bloques**.
- Otras cercanías observadas: `pillager_outpost` a 40.8 bloques del start de savanna `(-216,-64)` en semilla 42; `ocean_ruin_warm` a 31.8 y `trial_chambers` a 38.3 bloques del start de savanna `(-69,110)` en semilla 1000003. Ninguna es una intersección.
- **Cobertura:** se compararon los starts materializados en los mundos generados (ventanas de 3×3 chunks por candidato). No se hizo una pasada sistemática de vecindad ±6 chunks ni una auditoría global nueva; la única exclusión declarativa sigue siendo `minecraft:villages`. Estos 0 resultados no son una garantía global y la ampliación del tag puede aumentar el número de posiciones aceptadas y la proximidad a estructuras vanilla en biomas nuevos.

### Límites y muestreo no completado

- La ampliación solo cambia qué biomas pueden aceptar el asentamiento. No modifica la densidad regional del algoritmo (spacing/separation), pero al aceptar más biomas puede materializar más asentamientos que antes quedaban filtrados. No se midió una tasa de densidad global nueva.
- No se evaluó a pie el terreno, la accesibilidad ni el encaje visual de cada start de los biomas nuevos; la cobertura de relieve de esta muestra es la de los 40 starts, con base Y 62..134.
- Se inició un cuarto mundo (`biome-b30-seed-20261231`) y se detuvo intencionadamente el servidor al contar con tres semillas completas y cobertura suficiente de biomas nuevos. El directorio parcial y el traceback del lanzador se conservan como evidencia de la detención, no como fallo de worldgen. La semilla `20261228` no llegó a ejecutarse. Ambas quedan excluidas de todos los recuentos.
- La validación de worldgen real es local en Windows, con servidores dedicados headless; no sustituye una prueba visual de las plantillas en los nuevos biomas.

## 5. Decisión de producto y estado

La decisión de producto «ampliar o no el tag de biomas» queda **resuelta y ejecutada**. La Fase 1 mantiene sus criterios medibles cubiertos con esta ampliación validada. **Fases 2/3 (reclutamiento/compañero), Fases 4/5 y resurrección siguen sin iniciar** y conservan sus decisiones POR DEFINIR.

## 6. Evidencia

- Tag: `src/main/resources/data/devilrpg/tags/worldgen/biome/has_structure/military_settlement.json`.
- Contrato: `src/test/java/com/chipoodle/devilrpg/world/MilitarySettlementWorldgenContractTest.java`.
- Muestreo real: `build/tmp/biome-expansion-sample.log`; mundos `build/overlap-lab/biome-b30-seed-{42,1000003,424242}/`.
- Auditoría de solapamientos observados: `build/tmp/biome-expansion-overlap-audit.txt`.
- Gate final: `lint guardContractTest guardRuntimeTest militarySettlementWorldgenContractTest militarySettlementPlacementDistributionTest` → `BUILD SUCCESSFUL in 45s`; Checkstyle main 498 archivos / 0 errores, test 142 / 0 errores; GuardContract 36, GuardRuntimeIntegration 214, contrato worldgen 166 y distribución 40,386 aserciones. Log: `build/tmp/biome-expansion-final-gates.log`.
