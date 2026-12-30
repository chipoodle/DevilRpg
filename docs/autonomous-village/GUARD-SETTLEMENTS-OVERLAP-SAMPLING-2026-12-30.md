# Muestreo ampliado de solapamientos 3D con estructuras vanilla — 30-dic-2026

**Rama:** `feature/autonomous-village`  
**HEAD base:** `d10b9c41081f02700c3ad46f1359456e2864d826` (sin cambios de código productivo en esta continuación).  
**Entorno:** Windows local (`D:\Documents\DevilRpg-autonomous`), OpenJDK 21.0.7 (Microsoft), Gradle Wrapper 8.8, Minecraft 1.21.1, NeoForge 21.1.249. Servidor dedicado headless con GameDirs desechables bajo `build/overlap-lab/`. No se usó AegisDesk, Xvfb, cliente gráfico ni mundo personal.  
**Clasificación:** **MEDIDO — 0 intersecciones 3D en la muestra**; la Fase 1 sigue **IN_PROGRESS** (no se cierra por este bloque).

> **Addendum posterior (30-dic-2026, tarde):** este informe mide la selección de **9 biomas** anterior a la ampliación aprobada. Después el tag pasó a **17 biomas**; la validación nueva en tres semillas frescas (40 asentamientos, 14 en biomas añadidos) observó **0 intersecciones 3D**, gap 3D mínimo **14.0 bloques** y 2 pares subterráneos con gap <16 (mineshafts a 14.0 y 15.0 bloques). Esos resultados y sus límites están en [BIOME-TAG-EXPANSION-2026-12-30.md](BIOME-TAG-EXPANSION-2026-12-30.md). Los recuentos de abajo se conservan como evidencia histórica de la selección de 9 biomas y no deben presentarse como medición de la selección ampliada. La exclusión declarativa sigue siendo solo `minecraft:villages`; la cobertura nueva no es una garantía global.

## 1. Qué se midió

Se amplió el criterio pendiente «revisar solapamiento con estructuras vanilla distintas de aldeas» (informe de Fase 1, secciones 9 y 11.11) con dos fuentes:

1. **Mundos de laboratorio ya existentes** en `build/visual-tests/game` (55 mundos/GameDirs, 52 con starts militares; 47 son copias de la semilla 42): escaneo de todos los `StructureStart` serializados.
2. **Tres semillas nuevas** generadas con servidor dedicado headless en GameDirs desechables:
   - `1000003` — 49 candidatos `random_spread` (regiones `[-3..3]²`).
   - `424242` — 25 candidatos (regiones `[-2..2]²`).
   - `20261231` — 25 candidatos (regiones `[-2..2]²`).

Para cada semilla nueva se hizo una segunda pasada: `forceload add` de una ventana de **13×13 chunks (±6 chunks)** alrededor de cada start militar aceptado, para materializar también los `StructureStart` vanilla cercanos (puestos, portales, trail ruins, trial chambers, mineshafts, aldeas, etc.). La ventana de proximidad es parte del método: una estructura vanilla cuyo start caiga fuera de esos ±6 chunks no se cuenta en esa semilla.

## 2. Método reproducible

- **Herramienta versionada:** `tools/worldgen/structure_overlap_audit.py`.
  - `candidates <seed> --radius N` replica la fórmula `random_spread` lineal de Minecraft 1.21.1 (spacing 80, separation 40, salt 14272635) y emite los comandos `forceload add` para una ventana de 3×3 chunks por candidato. La réplica se contrastó con la salida real de la prueba Java `MilitarySettlementPlacementDistributionTest` en las 8 semillas de referencia (1, 2, 3, 42, 123456789, 8726948112533154197, 20261228, 20261229): coincidencia exacta en `center=[x,z]`.
  - `audit <rutas...> [--coverage-radius 6]` escanea `region/r.*.mca`, lee la semilla de `level.dat` (`Data.WorldGenSettings.seed`), deduplica por `(seed, structure, chunkX, chunkZ)` —evita contar 47 copias de la semilla 42 como muestras independientes—, usa **la unión de las BB de todas las piezas** de cada start (no solo la primera; en estructuras multipieza la primera BB subestima el volumen) y calcula:
    - `gap3d` = distancia euclídea entre las AABBs (0 = intersección 3D);
    - `gapHoriz` = distancia entre huellas XZ (0 = solape de huella).
  - Lectura read-only de NBT/Anvil (GZIP/zlib/raw); no modifica mundos ni requiere cargar Minecraft.
- **Servidor dedicado:** GameDir nuevo con `level-name=world`, `level-seed=<seed>`, `online-mode=false`, `difficulty=peaceful`, `spawn-monsters=false`, `spawn-animals=false`, `spawn-npcs=false`, `allow-nether=false`, `max-tick-time=-1`, `sync-chunk-writes=true`. Se lanzó la JVM preparada por ModDevGradle (`serverRunVmArgs.txt` / `serverRunProgramArgs.txt` / `-Dfml.modFolders=devilrpg%%...build/classes/java/main`) directamente, con la consola por stdin:
  - pasada 1: `forceload add` (3×3 chunks por candidato) → esperar los logs `Marked N chunks ... to be force loaded` → `save-all flush` → `stop`;
  - pasada 2: reabrir el mismo mundo → `forceload add` (±6 chunks por start militar) → guardar y cerrar;
  - se verificó en log `Saved the game`, `Saving chunks` y `All dimensions are saved` antes de continuar.
  - Cada `forceload` se confirma por su propio mensaje de log; la sincronización no depende de sleeps ciegos.
- **Comprobación de base:** `.\gradlew.bat --offline --console=plain compileJava compileTestJava militarySettlementWorldgenContractTest militarySettlementPlacementDistributionTest` → `BUILD SUCCESSFUL in 1m 16s`; contrato worldgen 136 assertions PASS; `random_spread` 40,386 assertions / 8 semillas / 13,448 candidatos PASS.

## 3. Resultados — mundos existentes (`build/visual-tests/game`)

Semillas con al menos un start militar en las regiones escaneadas: 42, 20261228, 20261229, 123456789, 987654321. La semilla 8726948112533154197 tiene 3 mundos escaneados pero 0 starts militares en las regiones guardadas.

| Semilla | Mundos | Starts militares únicos | Starts vanilla únicos con BB |
|---|---:|---:|---:|
| 42 | 47 | 11 | 42 |
| 20261228 | 1 | 1 | 11 |
| 20261229 | 1 | 1 | 0 |
| 123456789 | 2 | 1 | 7 |
| 987654321 | 1 | 1 | 9 |
| **Total** | **52** | **15** | **69** (81 incl. semilla sin start militar) |

- **Intersecciones 3D: 0.**
- **Pares a <16 bloques de gap 3D: 0.**
- **Gap 3D mínimo observado: 72.2 bloques** — semilla 42, militar `(-74,82)` vs `minecraft:ocean_ruin_cold`; le siguen semilla 20261228, militar `(17,26)` vs `minecraft:mineshaft` (87.5) y semilla 42, mismo militar vs `minecraft:mineshaft` (90.0, con **solape de huella horizontal** `gapHoriz=0`: el mineshaft pasa por debajo, con separación vertical de 90 bloques).
- La semilla 42 contiene además una aldea `minecraft:village_plains` a 116 bloques de huella de un start militar `(182,-231)`: la exclusión declarativa de `minecraft:villages` (10 chunks) no impide que una aldea grande quede cerca, aunque no hubo intersección. Se mantiene como observación de riesgo, no como defecto.

## 4. Resultados — semillas nuevas (servidor dedicado headless)

| Semilla | Candidatos (regiones) | Starts militares | Starts vanilla con BB en el mundo | Vanilla dentro de ±6 chunks de un start militar | Gap 3D mínimo | Intersecciones 3D |
|---|---:|---:|---:|---:|---:|---:|
| 1000003 | 49 (`[-3..3]²`) | 7 | 348 | 5 | 25.0 | 0 |
| 424242 | 25 (`[-2..2]²`) | 7 | 204 | 6 | 18.0 | 0 |
| 20261231 | 25 (`[-2..2]²`) | 1 | 189 | 0 | — (sin vanilla dentro de ±6) | 0 |
| **Total** | **99** | **15** | **741** | **11** | **18.0** | **0** |

Todas las parejas medidas en estas semillas están dentro de la ventana de ±6 chunks; los 741 starts vanilla incluyen también regiones generadas lejos de los asentamientos (spawn, etc.) y no todos se usaron para comparar.

- El **gap 3D mínimo global de todo el muestreo es 18.0 bloques**: semilla 424242, start militar `(-125,-139)` (BB `[-2000,62,-2224..-1976,73,-2200]`) sobre un `minecraft:mineshaft` (BB `[-2049,11,-2274..-1921,44,-2103]`): **solape de huella horizontal** pero el techo del mineshaft termina 18 bloques por debajo de la base del asentamiento.
- Otros casos de solape de huella sin intersección: semilla 1000003 militar `(114,98)` vs mineshaft `(114,92)` gap3d 25.0 (gapHoriz 7.0); semilla 1000003 militar `(-125,-52)` vs `minecraft:trial_chambers` gap3d 72.0 (gapHoriz 0.0, trial chamber subterránea); semilla 424242 varios mineshafts con gap3d 34/64/68/70 y gapHoriz 0–1.
- **Variantes y relieve:** los 15 starts nuevos se reparten en `core_spruce` (9) y `core_dark_oak` (6), con rotaciones `NONE`, `CLOCKWISE_90`, `CLOCKWISE_180` y `COUNTERCLOCKWISE_90`. La base Y de las piezas varió entre **62 y 112** y el techo entre **73 y 123** (rango de relieve de 50 bloques), por lo que las plantillas se materializaron sobre alturas de terreno diferentes. No se añadieron biomas nuevos al tag; la selección sigue siendo la de los 9 biomas documentados.

## 5. Conclusión y límites

- **Medición:** 8 semillas con starts militares (5 preexistentes + 3 nuevas), **30 starts militares únicos**, **0 intersecciones 3D** entre la BB del asentamiento y cualquier `StructureStart` vanilla con BB materializado, en las regiones escaneadas. El gap 3D mínimo observado es **18.0 bloques** (mineshaft subterráneo bajo la huella de un asentamiento de la semilla 424242). Es evidencia a favor de que la estructura no se superpone con las estructuras vanilla muestreadas, **no una garantía global**.
- **Solape de huella:** se observaron solapes horizontales con estructuras subterráneas (mineshafts, trial chambers) sin intersección 3D; el placement solo declara exclusión de aldeas (`ExclusionZone` 1.21.1 admite un único `otherSet`), por lo que la política no cambia.
- **Cobertura:** en las semillas nuevas solo se compararon starts vanilla cuyo start chunk cae dentro de ±6 chunks del start militar (11 de 741); el resto no se inspeccionó por proximidad. En los mundos existentes la cobertura es la que dejaron las sesiones previas. Estructuras enormes con start fuera de esa ventana no están cubiertas por el filtro.
- **No medido aquí:** interior visual a nivel de suelo/circulación, ampliación del tag a más biomas, round-trip de entidades en más semillas/variantes, tiempo de baja del arquero (matriz de precisión en `GUARD-COMBAT-RUNTIME-ACCEPTANCE-2026-12-29.md` §7, clasificada MEASURED y no aceptada como balance).
- **Estado Fase 1:** sigue IN_PROGRESS. No se inicia reclutamiento/compañero (Fases 2/3) ni resurrección.

## 6. Evidencia y reproducción

- Herramienta: `tools/worldgen/structure_overlap_audit.py` (`candidates`, `audit`).
- Salida del muestreo de semillas nuevas: `build/tmp/audit-new-seeds-combined.txt` (log; no versionado).
- Salida de mundos existentes: `build/tmp/audit-existing-worlds.txt` (log; no versionado).
- GameDirs desechables: `build/overlap-lab/settle-seed-1000003-20261230/`, `build/overlap-lab/settle-seed-424242-20261230b/`, `build/overlap-lab/settle-seed-20261231-20261230b/` (mundo en `world/`, logs en `logs/latest.log`).
- Comandos de reproducción:
  ```text
  python tools/worldgen/structure_overlap_audit.py audit build/visual-tests/game
  python tools/worldgen/structure_overlap_audit.py audit build/overlap-lab --coverage-radius 6
  python tools/worldgen/structure_overlap_audit.py candidates 424242 --radius 2
  ```
  Para una semilla nueva: crear GameDir desechable con `server.properties` (`level-seed`, `difficulty=peaceful`, `spawn-*` desactivados), arrancar el servidor dedicado de desarrollo con ModDevGradle, pegar los comandos `forceload add` de `candidates` en la consola, esperar los mensajes `Marked ... chunks ... to be force loaded`, ejecutar `save-all flush`, esperar `Saved the game`, ejecutar `stop`, escanear; si la primera pasada encuentra starts militares, repetir con `forceload add` de ±6 chunks alrededor de cada start y volver a escanear. No usar mundos personales.

## 7. Cierre de bloque

- Cambios versionados: este informe, el addendum de la matriz del arquero en `GUARD-COMBAT-RUNTIME-ACCEPTANCE-2026-12-29.md`, la herramienta `tools/worldgen/structure_overlap_audit.py` y las actualizaciones de estado/pendientes/continuidad/bitácora, en la rama `feature/autonomous-village` (commit de este bloque publicado en `origin`; ver `git log`).
- Sin cambios en `src/main`, recursos, JSON de worldgen, placement, plantillas NBT ni balance.
- Validación ejecutada: `compileJava compileTestJava militarySettlementWorldgenContractTest militarySettlementPlacementDistributionTest` → `BUILD SUCCESSFUL in 1m 16s`; 136 assertions del contrato worldgen y 40,386 assertions de `random_spread` PASS. La auditoría se reejecutó con la herramienta versionada (`tools/worldgen/structure_overlap_audit.py audit build/overlap-lab --coverage-radius 6` → 0 intersecciones 3D).
