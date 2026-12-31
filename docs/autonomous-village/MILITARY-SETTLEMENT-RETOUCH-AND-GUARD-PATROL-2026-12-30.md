# Retoque del asentamiento militar y patrulla de guardias — 30-dic-2026 (tarde local)

**Estado:** **IMPLEMENTADO Y VALIDADO** en contrato, auditoría de plantillas, servidor dedicado desechable y capturas de cliente.  
**Rama:** `feature/autonomous-village`  
**Base:** `76f8221f28e4daec077336c4de1716317b8e8137` (`feat(worldgen): guarantee starter settlement and invocation map`).  
**Evidencia principal:** `build/retouch-lab/server-retouch6/` (`report-retouch6/`), `build/retouch-lab/captures-retouch6b/`, `build/retouch-lab/server-retouch-water2/` y `build/tmp/retouch-*.log`.  
**Límite de alcance:** aplica a plantillas nuevas (worldgen futuro y asentamiento inicial de mundos nuevos). **No** migra ni repara asentamientos ya generados en partidas existentes.

## 1. Petición del usuario

1. El piso estaba a desnivel y una casa no se podía entrar desde dentro. Se aceptaba elevar todas las casas a un mismo nivel con escaleras hacia el suelo, o aplanar el suelo, rellenar con tierra lo faltante y quitar lo sobrante junto con plantas y bloques de aire en el chunk hacia arriba.
2. Los soldados no se movían; debían patrullar o, al menos, tener idle cuando no combaten.
3. El asentamiento era muy pequeño y no parecía natural (el de Diablo II era más grande).
4. Las murallas no parecían naturales, no se podían subir y no tenían corredor superior para patrullar alrededor.

## 2. Decisiones de implementación

- **Plataforma única nivelada:** se pasa de 25×12×25 a **49×24×49**. El piso del patio y de las cinco casas está siempre en el **bloque local y=3**; la cimentación ocupa y=0..2 (piedra, piedra, adoquín). El valor de `start_height` pasa de `0` a **`-3`**, de modo que el piso local y=3 sustituye la capa superficial del heightmap (mismo plano que el suelo anterior, no elevado ni hundido).
- **Sin vegetación ni terreno dentro:** la plantilla escribe **aire explícito desde y=4 hasta y=23 en todo el octógono interior** (incluye patios, interiores y volumen bajo tejados). El paso de generación pasa de `surface_structures` a **`top_layer_modification`**, es decir, después de la decoración vegetal: las plantas/árboles que el worldgen hubiera puesto dentro se sustituyen por aire o por los bloques construidos. Se mantiene `terrain_adaptation: beard_thin`; con `start_height:-3` el beardifier nivela el entorno a dos bloques por debajo del piso, de modo que la plataforma queda como un zócalo de adoquín y el terreno exterior no tapa las casas.
- **Edificios accesibles y al mismo nivel:** el salón norte, las dos alas, y los dos cobertizos tienen suelo y umbral en el mismo y=3, puertas de dos bloques (hojas inferior/superior) con marco de tronco, ventanas de cristal y puertas dobles o simples según el edificio. El patio tiene caminos de tierra gruesa, plaza de grava, ramas a los cobertizos, hoguera, bancos, postes de luz, heno y barriles.
- **Muralla transitable:** muralla octogonal de 4 bloques de grosor (inset exterior 3, interior 7, corte de esquina 12). La cara exterior son columnas de tronco, el cuerpo es tablón y la **pasarela superior es continua en y=10** (3 bloques útiles de ancho), con valla exterior en y=11 y postes altos con remate de losa. La pasarela recorre todo el perímetro, cruza por encima del arco de la puerta sur y enlaza con las dos escaleras.
- **Subida a la muralla:** dos escaleras de 3 bloques de ancho, una al oeste (x=7..9) y otra al este (x=39..41), de z=35 a z=29, con 7 peldaños que suben los pies desde y=4 hasta y=11 (el techo de la pasarela). Aterrizan en z=26..28 sobre una torreta de adoquín/tablón con pasamanos de valla; el aterrizaje es adyacente a la cara interior de la muralla y se pasa a ella de forma directa.
- **Puerta sur:** vano de 3 bloques (x=23..25, z=42..45), valla-puerta practicable en la hoja exterior, postes de tronco, dintel de tronco en y=9 con dos faroles colgantes y escalones exteriores que descienden al terreno. La pasarela superior sigue siendo transitable por encima.

### 2.1 Medidas concretas de la plantilla

| Elemento | Medida / coordenada local |
|---|---|
| Tamaño | 49 × 24 × 49; `DataVersion` 3955; 40.263 entradas de bloque, 32 estados de paleta por variante |
| Piso | bloque y=3 en todo el octógono; base hueca no, cimentación sólida y=0..2 |
| Muralla | banda entre octógono inset 3 e inset 7; tronco en el borde exterior y=4..9; tablón en el resto; pasarela y=10 |
| Parapeto | valla en y=11 sobre el borde exterior; postes de tronco y=11..12 + losa inferior y=13 |
| Escaleras | oeste x=7..9 y este x=39..41; z=35−i con peldaño en y=4+i (i=0..6); aterrizaje z=26..28, superficie y=10 |
| Salón norte | x=18..30, z=8..18; puertas dobles al sur en x=24,25 |
| Ala oeste | x=11..20, z=21..35; puertas dobles al este en z=28,29 |
| Ala este | x=28..37, z=21..35; puertas dobles al oeste en z=28,29 |
| Cobertizos | oeste x=11..18, z=36..40 (puerta al este); este x=30..37, z=36..40 (puerta al oeste) |
| Tejados | a dos aguas desde y=8 con alero de 1 bloque; cumbrera a lo largo del lado mayor (salón y=14; alas y=13; cobertizos y=11) |
| Plaza | grava x=21..27, z=23..31; hoguera en (24,3,27); caminos x=23..25, z=19..22 y 32..41; ramas a cobertizos en z=37..39 |
| Guardias | espadachín en patio (24,4,39); arquero en pasarela norte (24,11,5); espadachín en pasarela este (43,11,24) |
| Entidades | 3 `minecraft:villager` persistentes por plantilla, con rol/puesto históricos; **sin** claves de hogar locales |

Variantes: `core_spruce` (spruce) y `core_dark_oak` (dark oak); ambas comparten planta. La variante dark oak añade dos barriles junto a los cobertizos. El constructor de plantillas vive fuera del repo productivo en `build/tmp/BuildMilitarySettlementTemplates3.java`; la auditoría independiente en `build/tmp/audit_templates3.py`.

### 2.2 Adaptaciones del asentamiento inicial (`StarterSettlementManager`)

- `SETTLEMENT_FLOOR_OFFSET = 3` y `SETTLEMENT_SIDE = 49` documentan el contrato con las plantillas.
- **Suelo terrestre:** en el camino del inicial, los chunks candidatos ya existen y el beardifier no los ha aplanado. Antes de colocar la plantilla se rellena una falda de piedra de 12 bloques de profundidad bajo el octógono (de `floorY−12` a `floorY−4`), que prolonga la cimentación de la plantilla y evita que quede suspendida sobre terreno desigual. La propia plantilla sigue nivelando y limpiando el interior.
- **Fallback de agua:** la isla se construye con la superficie en `bbox.minY()+3` (el piso de la plantilla), no en el fondo de la cimentación. Con la plantilla 49×49 el radio pasa a ser `ceil(hypot(24.5,24.5))+4 = 39` bloques, con muelle de 6 bloques; el margen de solape del candidato sube de 16 a **24** para cubrir isla y muelle.
- El resto de la política (anillo 200–600, tierra preferida → tierra seca de reserva → agua, SavedData, mapa zoom 4, aviso con estructuras desactivadas, sin reentrega) no cambia.

## 3. Patrulla e idle de guardias

### 3.1 Contrato de hogar

- Nuevas claves persistentes de entidad: `DevilRpgGuardiaHogarX`, `DevilRpgGuardiaHogarY`, `DevilRpgGuardiaHogarZ` (`GuardTags.HOME_X/Y/Z`).
- `GuardPatrolHome.homeOf/ensureHome/setHome`: el hogar es un **bloque de pies en coordenadas del mundo**. Se escribe una sola vez: los guardias nuevos de plantilla (que ya no traen hogar en el NBT) y los guardias viejos lo fijan en su posición actual al instalar el runtime; un hogar existente nunca se sobrescribe.
- `GuardService.installGuardRuntime` llama a `GuardPatrolHome.ensureHome` antes de instalar el goal. Un NBT de plantilla con coordenadas locales sería incorrecto al rotarse y por eso el contrato de worldgen exige que **no** existan claves de hogar en la plantilla.

### 3.2 Planificador y goal

- `GuardPatrolPlanner.reachableTargets(anchor, radius, predicate)`: BFS puro de 4 vecinos, **mismo nivel de pies que el ancla** (Y fija) y radio Chebyshev; excluye el ancla. Así el guardia de muralla no baja a tejados/patio y el del patio no sube escaleras ni tejados.
- `GuardCombatGoal` sigue siendo el **único** goal con `MOVE` y `LOOK` (prioridad 3, seguridad). Cuando no hay enemigo:
  - **IDLE:** 30–90 ticks parado, con giros de cabeza ocasionales (`setLookAt`).
  - **WALK:** elige un objetivo alcanzable a ≥2 bloques del ancla, a velocidad 0,45; llega en ≤1,5 bloques; timeout 200 ticks; si el objetivo deja de ser transitable o la navegación termina antes, vuelve a idle.
  - **RETURN:** si el guardia está a más de 14 bloques del hogar o a más de un bloque de su altura, camina al hogar; si no puede alcanzarlo en 200 ticks (p. ej. lo tiran de la muralla), adopta el punto actual como ancla temporal para no quedarse congelado.
  - Transitabilidad: bloque inferior con colisión y sin fluido; pies y cabeza sin colisión ni fluido; comprobación de chunk cargado antes de consultar.
- Al detectar un enemigo se suspende el objetivo de patrulla y **el combate usa exactamente el código anterior** (detección 16, leash 24, espada/escudo/arco, daño y cooldowns). Al desaparecer el enemigo se retoma idle/patrulla. El combate conserva la prioridad porque vive en el mismo goal y no hay un segundo goal compitiendo por `MOVE`/`LOOK`.

## 4. Pruebas automatizadas

| Suite | Resultado |
|---|---|
| `militarySettlementWorldgenContractTest` | **OK (544 assertions)**: dimensión 49×24×49, `step=top_layer_modification`, `start_height=-3`, `beard_thin`, 8 puertas con sus celdas de pie interior/exterior alcanzables, 5 interiores alcanzables por BFS, anillo de pasarela conexo, dos escaleras de 7 peldaños con cabeza libre y aterrizaje, 3 guardias con soporte sólido, ausencia de hogares locales, aire explícito y=4..23, paleta y materiales |
| `guardContractPolicyTest` | **OK (43 assertions)**: claves históricas + claves de hogar estables + radio/timeout/leash/velocidad de patrulla |
| `guardRuntimeIntegrationTest` | **OK (249 assertions)**: hogar persistente (anclaje de guardia legado, no sobrescritura, ida y vuelta NBT), planificador (respeta nivel, hueco, radio y ancla), plantillas sin hogar local, round-trip de guardias restaurados |
| `starterSettlementPolicyTest` / `starterSettlementSavedDataTest` | **PASS 312 / 19** (sin cambios de política; el retoque solo ajusta geometría/offsets del manager) |
| `militarySettlementPlacementDistributionTest` | **PASS 40.386** (spacing/separation/salt/exclusión sin cambios) |
| Auditoría independiente de plantillas | `core_spruce`: 919 columnas de piso y 372 de pasarela transitables; `core_dark_oak`: 914 y 372; PASS en ambas |
| Gate final | Ver §6 |

## 5. Validación runtime

### 5.1 Mundo terrestre nuevo — `retouch6` (semilla 20261236)

- `STARTER_SETTLEMENT_RUNTIME PASS`: `waterFallback=false`; spawn (112,64,288); centro inicial **(136,71,824)**; distancia **536,54** bloques; 3 guardias (cerca y en caja); bbox con adaptación [100,59,788]..[172,106,860] (la plantilla real es 49×49); `startPresent=true`.
- Mapa: `mapCenter=136,824`, `target=136,824`, zoom 4, dimensión Overworld, marcador `TARGET_X` presente; `mapsAfterFirst=1`, `mapsAfterSecond=1`, `pointsAfterFirst=1`.
- **Guardias persistidos:** 3 en `entities/r.*.mca` con `NeoForgeData` de guardia y hogares en mundo: `(136,82,805)`, `(136,75,839)`, `(155,82,824)` (los dos últimos con `Tipo` 0 y el primero `Tipo` 1).
- **`GUARD_PATROL_RUNTIME PASS`** (600 ticks observados, 0 enemigos, `doMobSpawning=false`, chunks forzados con `setChunkForced`):

| Guardia | Rol | Hogar (pies) | Movido | Ticks en marcha | Ticks idle | Idle más largo | Celdas únicas | Y (pies) | Dist. máx. del hogar | Sin apoyo / bloqueado |
|---|---|---|---|---|---|---|---|---|---|---|
| 0 | arquero (muralla norte) | (136,82,805) | 33,15 | 323 | 277 | 71 | 24 | 82..82 | 8,06 | 0 / 0 |
| 1 | espadachín (patio) | (136,75,839) | 14,05 | 150 | 450 | 85 | 17 | 75..75 | 4,00 | 0 / 0 |
| 2 | espadachín (muralla este) | (155,82,824) | 31,57 | 308 | 292 | 76 | 29 | 82..82 | 10,05 | 0 / 0 |

  Ningún guardia cambió de hogar, violó su nivel ni tuvo hostiles en 16 bloques. El reporte completo está en `build/retouch-lab/report-retouch6/guard-patrol-probe-report.txt`; el log del servidor en `build/tmp/retouch-probe-retouch6.log`.

### 5.2 Captura de cliente real — `retouch6b`

- Copia desechable del mundo `retouch6`; `--quickPlaySingleplayer world`; sonda opt-in `SettlementRetouchCaptureProbe` (sin entrada sintética; espectador, teleport por consola del servidor integrado, captura con `Screenshot.takeScreenshot`, apagado con watchdog).
- Pieza real: `pieceOrigin=(112,71,800)`, `pieceRotation=NONE`; **17 estaciones** capturadas (4 aéreas, cenital, puerta exterior/patio/plaza/fachada del salón, escalera oeste, pasarela oeste/norte/sobre la puerta, interiores del salón, alas oeste/este y cobertizo oeste). Capturas y reporte: `build/retouch-lab/captures-retouch6b/` (`capture-report.txt`).
- Observado en las capturas: piso continuo en patio, plaza, interiores y aterrizajes; puertas y ventanas presentes en las fachadas; hoguera y guardia en la plaza; puerta sur con dintel, faroles y escalones exteriores; pasarela superior continua con valla y postes; escalera oeste subiendo entre el muro y el ala; habitaciones con suelo de tablón, zócalo de adoquín, ventanas, barril y farol colgante, sin tierra ni hierba en el interior.
- La primera captura (`captures-retouch6/`) se hizo antes de ocultar el HUD y tenía la estación `plaza` mal situada dentro del ala este; ambas cosas se corrigieron en la segunda (`captures-retouch6b/`). El HUD del mod sigue apareciendo en la esquina inferior derecha (no es geometría del asentamiento).

### 5.3 Fallback de agua — `retouch-water2` (semilla 20261238, océano plano)

- `STARTER_SETTLEMENT_RUNTIME PASS`, `waterFallback=true`: spawn (8,−39,8); centro **(520,−43,−264)**; distancia **579,77**; bbox [484,−55,−300]..[556,−8,−228] (adaptación); 3 guardias; mapa centrado en (520,−264) con marcador; `mapsAfterFirst=1`, `mapsAfterSecond=1`, `pointsAfterFirst=1`.
- Isla con superficie en el piso del asentamiento (local y=3), radio 39 y muelle de 6 bloques; se validó el piso, el arco de puerta, la pasarela y los guardias sobre la isla.
- `GUARD_PATROL_RUNTIME PASS` (600 ticks observados): arquero de muralla (520,−32,−283): movido 21,34 bloques, 216 ticks en marcha, 384 idle, idle máximo 87, 14 celdas, Y −32..−32, máximo 10,00 del hogar; espadachín de patio (520,−39,−249): 24,49 / 256 / 344 / 85 / 26 celdas, Y −39..−38, 9,22 del hogar; espadachín de muralla este (539,−32,−264): 26,51 / 265 / 335 / 83 / 27 celdas, Y −32..−32, 8,00 del hogar. Cero violaciones de nivel, hogar, bloqueo, apoyo (con la tolerancia de bajada de un escalón) y hostiles en los tres.
- Reporte: `build/retouch-lab/report-retouch-water2/guard-patrol-probe-report.txt`; log: `build/tmp/retouch-probe-retouch-water2.log`. La primera pasada (`retouch-water`, semilla 20261237, centro (392,−43,−200)) marcó 36 ticks "sin apoyo" al espadachín del patio: bajaba de un barril de 1 bloque y el chequeo solo miraba el bloque inmediatamente inferior; la sonda acepta ahora el bloque inferior o el siguiente (caída de un escalón) y sigue rechazando flotar dos o más bloques. El piso y la isla no cambiaron.

### 5.4 Hallazgo de arnés (no es defecto del mod)

El servidor desechable se lanzaba con `spawn-npcs=false` en `server.properties`. En su primer tick con chunks *entity-ticking*, `ServerLevel.shouldDiscardEntity` descarta a los `Npc` si `areNpcsEnabled()` es falso; los guardias (aldeanos) desaparecían con `reason=DISCARDED` antes de poder observarse. Los probes anteriores no lo exponían porque los chunks lejanos no llegaban a tickear. `build/tmp/run_retouch_probe.py` fija ahora `spawn-npcs=true`; además, `run_retouch_probe.py` fuerza 7×7 chunks alrededor del inicial para que la patrulla sea observable sin un jugador real. En un servidor dedicado real con `spawn-npcs=false`, el descarte de aldeanos es comportamiento vanilla.

## 6. Gate y documentación

Gate focalizado final: `lint guardContractTest guardRuntimeTest militarySettlementWorldgenContractTest militarySettlementPlacementDistributionTest starterSettlementPolicyTest starterSettlementSavedDataTest` → **`BUILD SUCCESSFUL in 43s`**; Checkstyle main **508 archivos / 0 errores**, test **144 / 0 errores**; GuardContract **43**, GuardRuntimeIntegration **249**, contrato worldgen **544**, distribución **40.386**, política **312**, SavedData **19**. Log: `build/tmp/retouch-final-gates-2.log`.  
Logs de compilación/contratos intermedios: `build/tmp/retouch-guard-contract-3.log` (43/249/544), `build/tmp/retouch-compile-8.log`.

Documentación actualizada: este informe, [ESTADO-ACTUAL.md](../ESTADO-ACTUAL.md), [PENDIENTE.md](../PENDIENTE.md), [CONTINUAR.md](../CONTINUAR.md), [AI-START-HERE.md](../AI-START-HERE.md), [ARCHITECTURE-AND-COMPONENTS.md](../ARCHITECTURE-AND-COMPONENTS.md), [GUARD-SETTLEMENTS-AND-COMPANION-DESIGN.md](GUARD-SETTLEMENTS-AND-COMPANION-DESIGN.md), [GUARD-SETTLEMENTS-AND-COMPANION-IMPLEMENTATION-LOG.md](GUARD-SETTLEMENTS-AND-COMPANION-IMPLEMENTATION-LOG.md), [STARTER-SETTLEMENT-AND-INVOCATION-MAP-DESIGN-2026-12-30.md](STARTER-SETTLEMENT-AND-INVOCATION-MAP-DESIGN-2026-12-30.md) y [ARCHIVE-AND-REFERENCE-INDEX.md](ARCHIVE-AND-REFERENCE-INDEX.md).

## 7. Límites de la evidencia

- **Partidas existentes:** no hay migración ni reparación de asentamientos ya generados; un mundo viejo conserva su estructura 25×25 original. La mejora aplica al worldgen nuevo y al inicial de mundos nuevos.
- **Rotaciones:** la captura de cliente se hizo en un mundo con rotación `NONE`; el contrato de plantilla y la auditoría cubren la geometría local; las otras tres rotaciones se benefician de la misma transformación de pieza, pero no hay una captura específica de cada una en este bloque.
- **Agua:** la fixture es un océano plano sin otras estructuras alrededor; no se probó una semilla natural con spawn rodeado de océano ni colisiones con otras estructuras concretas. El radio/margen se verificaron por contrato y por el inicial real.
- **Combate:** no se repitió la sonda de combate runtime en este bloque. El código de combate de `GuardCombatGoal` no cambió; el nuevo comportamiento solo ejecuta cuando `enemy == null`, y las suites headless de identidad/equipo/atribución de bajas siguen pasando. No hay una medición runtime nueva de daño/tiempo de baja con la patrulla activa.
- **Física del jugador:** la accesibilidad se verificó por BFS de plantilla, auditoría independiente, mundo colocado y capturas; no se automatizó un recorrido físico de un jugador por las escaleras y puertas.
- **Rendimiento:** la colocación manual del inicial con la plantilla 49×49 sigue costando varios segundos en el primer tick (los registros muestran lag de arranque); no se hizo un perfilado nuevo. El worldgen normal no fue re-medido en muchas semillas para el coste de `top_layer_modification`.
- **Sondas:** `GuardPatrolRuntimeProbe` y `SettlementRetouchCaptureProbe` son opt-in y no afectan al juego normal. El constructor/auditoría de plantillas viven en `build/tmp` y no se empaquetan.
