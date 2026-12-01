# VILLAGE CORE — Fase 1: auditoría del flujo actual y propuesta de integración

> **ESTADO (cierre 01-dic-2026): IMPLEMENTADO, VERIFICADO Y PUBLICADO** (`9fe3e7b`, `781f885`, `b418716`). Este documento es el contrato de diseño/auditoría que
> se siguió; el resultado real (archivos, runtime, evidencia y límites) está en
> [2026-12-01-VILLAGE-DEFENSE-CAMPAIGN.md](2026-12-01-VILLAGE-DEFENSE-CAMPAIGN.md) §10. Todo lo que sigue se conserva
> como registro de la fase de diseño; si algo difiere del código, manda el código y el §10 del informe.

**Fecha:** 01-dic-2026
**Rama:** `feature/autonomous-village`
**HEAD:** `da6d91f3ba90b2e864e927a6a23df6f296c48862` (sin commit ni push)
**Árbol:** 22 archivos modificados + 15 nuevos, todos locales e intencionales (N5, Vex, agua, mina, campaña de defensa).
**Rol de esta sesión (Harness):** validar, medir y documentar. **No modifica producción.** La implementación la hace ChatGPT en esta misma rama local (el propietario decidió que la campaña avance sin esperar la publicación en GitHub; ver §14 del encargo).

Archivos críticos que no se tocan salvo que la campaña lo exija, con SHA-256 registrado antes de empezar:

| Archivo | SHA-256 |
|---|---|
| `spawner/AggressiveZombieSpawnRule.java` (intervalo local 15–40 s, preexistente del propietario) | `75383767C77FA8DD1F4347C5C018D67E2DBC0CEAF2B851BDC8E05A928CA76487` |
| `spawnprofile/AggressiveVexSpawnProfile.java` (zona protegida local 800) | `1FB7C96A198F25FBCDBD1A0BC4C3DF2F8438E075314C67BD6F69AEE0F49D9C5F` |
| `spawner/AggressiveVexSpawnRule.java` | `DB37C96A5B24F608E6DA5A0FFCA387FE6FD78A5762AB3969D62EF55B3DE18E26` |

---

## 1. Mapa del flujo actual

### 1.1 Identificación de la aldea

- Cada aldea del mod se identifica por un **`objectiveIndex`** (`int`), que es también el índice de objetivo del jugador (`PlayerAuxiliaryCapability.ObjectiveIndex`). La posición de la aldea es el objetivo, no una entidad.
- `VillageSavedData` (SavedData por dimensión, archivo `devilrpg_villages`) guarda, por `objectiveIndex`: `generated`, `resolved`, `occupied`, `fallen`, `noticed`, presión, salud, comida, planos (`Blueprint`) y `centres` (`Map<Integer, BlockPos>`, el centro de la plaza).
- Los aldeanos llevan `VillageManager.CENTRO_TAG` (BlockPos del centro) en sus datos persistentes; los asaltantes reciben `worldSiegeIndex` con `setWorldSiegeIndex(...)`.
- `VillageGenerator.cotaDeLaPlaza(level, center)` da la **cota del pueblo** (nivel de la plataforma del kiosco; se pisa en `nivel + 1`).

### 1.2 Generación del kiosco y la campana

- `VillageGenerator.kiosco(level, center, nivel)` (L5612) construye la plataforma 7×7 de `STONE_BRICKS` en `y = nivel`, cuatro escaleras, cuatro postes (`KIOSCO_POSTE = 4`, de `nivel+1` a `nivel+4`), tejado 7×7 en `nivel+5`, un farol colgante en `(centro, nivel+4)` y **la campana en `(centro, nivel+1)` con `attachment=floor`**.
- `VillageGenerator.asegurarKiosco(level, center)` (L870) repone el kiosco en aldeas viejas usando la plataforma como testigo (idempotente). `asegurarLasEscalerasDelKiosco` repone las cuatro escaleras.
- `VillageGenerator.centrarLaCampanaYQuitarElBeacon(level, center)` (L966) es la migración 58: mueve la campana al centro y quita el beacon del tejado. Se llama en `VillageManager.prepareRepairs` (L3712), **después** de todo lo que construye el kiosco y **antes** de capturar el plano (`I8`).

### 1.3 Autoridad de derrota actual (el defecto)

El asedio vive en `AggressiveZombieEntity`:

1. `aiStep()` (L2842) llama, con `worldSiegeIndex >= 0` y sin ocupación, a `tickObjetivoCampana()` (L2948).
2. `tickObjetivoCampana()` localiza la campana con `localizarCampana(cota)` (escaneo acotado 9×9×5 alrededor del centro, L3047), valida `NavBellObjectivePolicy.objectiveValid(...)` y, si `canDestroy(isAlive, dentroDeLaAldea(...), distSqr, 25.0)` (≤ 5 bloques) se cumple, ejecuta **un único** `level().destroyBlock(campanaObjetivo, false)` (L2983). Si el bloque quedó en aire: `campanaDestruida = true`, `ocupacion = true` y **`VillageSavedData.markOccupied(worldSiegeIndex)`** (L2989). También emite `BELL_DESTROYED` y `SIEGE_COMPLETED` en `NavTrace`.
3. La derrota se consume en `VillageManager` en tres puntos, con `VillageSiegeBellPolicy.laAldeaCaePorCampana(saved.isOccupied(idx), saved.isFallen(idx))`:
   - L1946 (asedio clásico), L2706 (horda del mundo) y L9787 (reparación/reapertura de partidas viejas). Cuando es `true`, el asedio se retira y se ejecuta `fallVillage(level, saved, idx, center)` (marca `fallen`, resuelve, avanza objetivo, anuncia la caída).
4. `tickOccupationState()` (L2919) detecta `isOccupied` y pasa al asaltante a la fase de ocupación (`navExecutor.enterOccupationObjective`).

**Defecto medido:** un solo `destroyBlock` de la campana (un impacto, sin integridad, sin persistencia propia de daño) marca la aldea como conquistada. No hay HP, ni daño progresivo, ni estados visuales, ni forma de que la defensa gane tiempo. Además la campana es a la vez POI de reunión y autoridad de derrota, lo que mezcla dos responsabilidades.

### 1.4 Persistencia y sincronización existentes

- `VillageSavedData` serializa en `save(...)` (L337) listas `Generated`, `Resolved`, `Occupied`, `Noticed`, `Fallen`, `Pressure`, `FarmOwners`, `JobSiteOwners`, `Settlement` (por índice: salud, comida, layout, centro, …) y `Blueprints`.
- `VillageSavedData.get(ServerLevel)` es la única vía de acceso; `setDirty()` solo cuando cambia algo.
- No hay `BlockEntity` de aldea: la campana es un bloque vanilla sin estado propio. El cliente ve la campana por el chunk; no hay sincronización adicional que mantener.

### 1.5 Protecciones existentes

- La rotura por parte de asaltantes está gobernada por `AggressiveZombieEntity.protegidoPorLaAldea(pos)` (L1494): dentro del recinto (salvo el anillo del muro) no se pica; por eso el asaltante tiene que **entrar** para tocar la campana.
- No hay `BlockEvent.BreakEvent` para bloques de aldea: la protección contra el jugador es la reparación del obrero (plano) y la regla del muro. Un bloque `strength(-1.0F, 3_600_000.0F)` del mod ya existe (`SculkSealBlock`) y el juego no lo rompe (jugador, explosiones, mobs).
- El plano (`Blueprint`) captura bloque a bloque lo construido; el obrero repone lo que falte. Existe precedente de exclusión de celdas: la mina (`esCeldaDeLaMina`) queda fuera del plano/obrero.

### 1.6 Retrofit de aldeas existentes

- El latido (`VillageManager.tickVillageLife`, L3324) llama a `prepareRepairs(level, saved, objectiveIndex, center, aldeanos)` (L3485), una cadena de migraciones idempotentes que termina capturando el plano (`saved.setBlueprint(...)`, L3775/3807/3890).
- `prepareRepairs` tiene acceso a `objectiveIndex` y a `center`: es el sitio natural para el retrofit del obelisco.
- Aldea #0 del mundo del propietario: centro `470,646`, cota 63 (documentado en `VillageGenerator` L1035 y en el guardado del jugador). El retrofit debe funcionar ahí sin regenerar la aldea.

---

## 2. Propuesta de integración (a auditar)

### 2.1 Autoridad única

- **`VillageSavedData` sigue siendo la única autoridad del estado de la aldea.** Se añade por índice: posición del núcleo, integridad actual, integridad máxima y versión del formato.
- **No se crea un estado paralelo.** `occupied` representa la derrota por núcleo; `fallen` preserva la semántica histórica de caída por horda. Se expone `coreState(index)` efectivo: `FALLEN` si `isOccupied(index) || isFallen(index)`, `ACTIVE` en otro caso. Los conjuntos siguen separados; el núcleo no recibe daño ni se reconstruye en ningún estado terminal.
- La `BlockEntity` **no** guarda integridad autoritativa: solo la posición del núcleo (referencia) y sirve de punto de anclaje cliente/servidor. La integridad la lee/escribe siempre `VillageSavedData` en el hilo del servidor.

### 2.2 Esquema de datos (NBT)

Nueva lista `Cores` en `devilrpg_villages`, una entrada por aldea:

```text
Cores: [
  { Index:int, Pos:long(BlockPos.asLong), Integrity:int, Max:int, Ver:int }
]
```

- `Ver = 1`. Al cargar, si falta `Max` o es ≤ 0 → `CORE_MAX_DEFAULT`; si falta `Ver` → versión actual; `Integrity` debe estar presente y se acota a `[0, Max]`. `Index:int`, `Pos:long` e `Integrity:int` son campos requeridos; campos opcionales presentes (`Max`, `Ver`) también deben tener tipo entero. Una entrada corrupta —incluida la falta/tipo incorrecto de campos— se descarta con WARN (mismo criterio que `readBlueprint`); nunca se interpreta un campo ausente como cero terminal ni como salud plena. Un `Integrity=0` explícito normaliza el marcador `occupied` al cargar para preservar el estado terminal.
- `Occupied` existente sigue siendo la marca de `FALLEN`; no se duplica.
- `markOccupied` ya es idempotente y persiste.

### 2.3 Política de integridad (`VillageCorePolicy`, clase pura)

Constantes iniciales centralizadas (razonadas, ajustables tras la prueba integral):

- `MAX_INTEGRITY = 240`
- `DAMAGE_PER_HIT = 2`
- `HIT_COOLDOWN_TICKS = 20` (un impacto válido por segundo y asaltante)
- Etapas: `STAGE 0` si `integrity / max > 0.66`; `STAGE 1` si `> 0.33`; `STAGE 2` si `> 0`; `FALLEN` si `== 0`.

Cálculo de duración: con 2 asaltantes golpeando a la vez, 240 / (2×2) = 60 s de exposición; con 3, 40 s. La guardia necesita ese tiempo para matar una oleada de 8 (campaña anterior: ~60–90 s). Estos valores son **punto de partida documentado**, no definitivos: se revisan con la prueba integral y se cambian en un solo sitio.

Funciones puras obligatorias (probadas sin mundo): `damage(current, amount, max)` (clamp, nunca negativo, 0 si ya caído), `stageFor(integrity, max)`, `isFallen(integrity)`, `integrityForStage` si hace falta para tests.

### 2.4 Bloque y BlockEntity

- `block/VillageCoreBlock` (registro `ModBlocks.VILLAGE_CORE_BLOCK = "village_core"`):
  - `Properties.of()` con `mapColor(COLOR_PURPLE)`, `sound(SoundType.AMETHYST)`, `lightLevel(stage → 7/5/3)`, `strength(-1.0F, 3_600_000.0F)`, `noLootTable()`.
  - `IntegerProperty STAGE` (0..2) + `EnumProperty<Part>` (`BASE`, `BODY`, `CROWN`) o equivalente para que solo la celda base cree la BlockEntity.
  - `createBlockStateDefinition` registra las propiedades; `getShape`/colisión por defecto (bloque completo) salvo que la geometría exija otra cosa.
  - **No** implementa `playerWillDestroy` ni rutas de rotura: es inquebrantable.
- `blockentity/VillageCoreBlockEntity`:
  - Registro `ModEntityBlocks.VILLAGE_CORE_ENTITY_BLOCK = "villagecoreentityblock"` para `ModBlocks.VILLAGE_CORE_BLOCK`.
  - Guarda `villageIndex` (int) y la `BlockPos` base; `loadAdditional`/`saveAdditional`; `getUpdateTag`/`getUpdatePacket` con `ClientboundBlockEntityDataPacket.create(this)` (patrón de `BloomingSanctuaryBlockEntity`/`PortonDobleBlockEntity`).
  - La propiedad `STAGE` del blockstate es la que sincroniza el aspecto; la BE no calcula nada en cliente.
- `VillageObeliskLayout` (clase pura, `world/`): **única definición de la geometría**. Dada `(center, nivel)` devuelve la lista ordenada de `(BlockPos, parte/material visual, stage-0 state)`, las celdas del tejado que hay que abrir, la celda del farol reubicado y la celda de la campana reubicada. La usan generación, retrofit, validación y tests; nadie duplica coordenadas.
- Diseño aclarado tras revisión: las 24 celdas usan el bloque registrado `VillageCoreBlock` (solo `PART=BASE` central en `nivel+1` crea BE), con propiedades `PART`/`STAGE` para poder mostrar visualmente el daño en todo el monumento y mantenerlo inquebrantable; modelos/texturas replican `AMETHYST_BLOCK` en base/fuste y remate, y `CALCITE` en `nivel+7`. Por tanto son estados registrados del mod con apariencia vanilla-equivalente, no IDs `minecraft:amethyst_block`/`minecraft:calcite`; solo la integridad vive en SavedData.

### 2.5 Geometría (simétrica, amatista, sin destruir lo ajeno)

Con `C = (x, nivel+1, z)` (primera celda libre sobre la plataforma):

- Base 3×3 en `y = nivel+1` y `y = nivel+2`: `AMETHYST_BLOCK` (18 bloques). Parte `BASE` en el centro de `nivel+1`.
- Fuste 1×1 en `y = nivel+3 .. nivel+6`: `AMETHYST_BLOCK` (4).
- Corona: `CALCITE` en `nivel+7` y `AMETHYST_BLOCK` en `nivel+8` (remate que asoma 3 bloques sobre el tejado en `nivel+5`).
- Tejado: se abre la celda central (`nivel+5`) para que pase el fuste; el farol colgante se mueve a `(x+2, nivel+4, z)` (sigue colgando del tejado).
- Campana: se reubica en `(x+2, nivel+1, z)` sobre la plataforma (`attachment=floor`). Sigue siendo POI de reunión, **pero deja de ser autoridad de derrota**.
- Total 24 bloques, altura 8 sobre la plataforma, simétrico respecto del eje vertical, sin teletransportes ni bloques flotantes.
- Validación previa: cada celda objetivo debe ser `AIR`, `BELL` (la del centro), `LANTERN` (la del farol) o `STONE_BRICKS` (tejado) del propio kiosco; si hay un bloque ajeno en la base, **se rechaza** el retrofit y se registra el motivo (no se sobrescribe nada).

### 2.6 Integración real con el asedio

En `AggressiveZombieEntity`, sustituir el objetivo campana por el núcleo:

- `tickObjetivoNucleo()` (nuevo, reemplaza `tickObjetivoCampana` en `aiStep` L2851):
  1. Lee `saved.getCorePos(worldSiegeIndex)` (sin escaneos por tick; la posición se persiste). Si falta, WARN limitado a 200 ticks y no hace nada.
  2. Valida que el bloque en `corePos` es `ModBlocks.VILLAGE_CORE_BLOCK` y que `!saved.isOccupied(index)`.
  3. Si `NavCoreObjectivePolicy.canAttack(isAlive, dentroDeLaAldea(blockPosition(), cota), distSqr≤25)` y el cooldown propio llegó a 0: `saved.damageCore(index, DAMAGE_PER_HIT)` **una sola vez**, fijar cooldown 20, `swing(MAIN_HAND)`, sonido de bloque de amatista golpeado; log/traza `CORE_HIT` con integridad resultante.
  4. Al llegar a 0, `damageCore` marca `occupied` en la misma llamada (transición atómica e idempotente). El resto del flujo existente (`tickOccupationState`, `VillageSiegeBellPolicy` en los tres puntos, `fallVillage`) sigue igual, sin tocar sus criterios.
- **Eliminar la ruta de derrota por campana**: borrar el `destroyBlock` y las llamadas `BELL_DESTROYED`/`SIEGE_COMPLETED` por campana. No queda ninguna segunda ruta que marque la aldea como caída.
- `destinoAproximacionCampana` → `destinoAproximacionNucleo`: la celda de aproximación se calcula alrededor de `corePos` (misma búsqueda acotada de celda interior pisable), no alrededor de la campana. `cadenaDeAproximacion` (L286) usa el nuevo destino. `NavBellObjectivePolicy` se reutiliza con semántica de núcleo (`objectiveValid(corePresent, fallen)`, `canDestroy → canAttack`) o se sustituye por `NavCoreObjectivePolicy`; no se mantienen dos políticas.
- Nada de daño a distancia ni a través de paredes: se exige `dentroDeLaAldea` y distancia ≤ 5 (mismo predicado que la campana). No hay teletransporte ni alteración de objetivos/posiciones.
- La campana ya no se destruye: los asaltantes la ignoran.

### 2.7 Retrofit idempotente

`VillageGenerator.asegurarElObelisco(ServerLevel level, BlockPos center, int objectiveIndex)`:

1. Si `saved.isOccupied(index) || saved.isFallen(index)` → no crear ni reactivar (caída por conquista o por horda); log `OBELISCO_OMITIDO_CAIDA` una vez. `occupied` y `fallen` siguen siendo conjuntos separados con semántica histórica propia.
2. Si `saved.getCorePos(index)` existe:
   - bloque presente → recalcular `STAGE` desde la integridad persistida y no reescribir nada más;
   - bloque ausente e integridad > 0 → reconstruir con la **misma integridad** (sin reiniciar) y log;
   - integridad 0 → no reconstruir.
3. Si no hay núcleo: validar en memoria **todas** las celdas a escribir (24 celdas núcleo, huella del farol/campana, soporte de campana y celda del techo); las celdas deben ser aire o bloques esperados del kiosco/ya núcleo. Si una es ajena, emitir `OBELISCO_RECHAZADO` con celda culpable y no escribir nada. Solo tras validar todo, construir; registrar `setCore(index, base, MAX_INTEGRITY)` **solo si no existía**.
4. Llamada desde generación nueva después de fijar el centro y desde migración **después** de `asegurarKiosco`/migraciones destructivas, **antes** de capturar el plano. El gancho de aldeas antiguas debe ejecutarse también en `manageNearby` (poll acotado, solo `hasChunkAt(center)`), porque `prepareRepairs` solo corre en paz. Reaplicar tras `asegurarKiosco`, que puede reconstruir kiosco entero. Retirar por completo `centrarLaCampanaYQuitarElBeacon` de la cadena; si se llama tras el obelisco vuelve a centrar la campana.
5. `kiosco()` deja de poner la campana en el centro: construye obelisco y campana reubicada, de modo que una aldea nueva nace con núcleo. La generación registra núcleo en `VillageSavedData` tras construir.
6. `VillageObeliskLayout.esCeldaDelNucleo(center, nivel, pos)` se usa para excluir las 24 celdas de `aPlano()` y `captureBlueprint`; al aplicar retrofit, sanear también planos antiguos con `sinCelda` (incluida celda de campana central) y añadir la campana reubicada con `conCelda` si se mantiene el plano existente. Excluir además del `findRepairTarget`/predicado `necesitaReparacion`, incluido el fallback de agujero del suelo. La campana reubicada sí puede entrar en el plano.
7. `VillageGenerator.ruin` excluye las 24 celdas para dejar un monumento tras caída; `limpiarRestosColgados` y otras migraciones no deben escribir el obelisco. La caída histórica por horda y caída por `occupied` no se reactivan.
8. No usar `setBlock` si `!level.hasChunkAt(center)`; reintentar en siguiente poll sin cargar chunks. Si el registro no existe pero hay bloques core reconocibles, adoptar conservando estado visual/integridad existente o rechazar con WARN; nunca sobrescribirlos como un núcleo nuevo.

### 2.8 Rendimiento y seguridad

- Sin escaneos por tick: la posición del núcleo está persistida; la validación es una lectura de bloque.
- `damageCore` solo llama `setDirty()` si la integridad cambia; el blockstate solo se reescribe cuando cambia la etapa.
- Nada de cargar chunks: todo ocurre en celdas del centro ya cargadas por el asedio.
- Solo se ejecuta en servidor; el cliente recibe `STAGE` por el blockstate.
- Compatibilidad: aldeas existentes (incluida la #0 y mundos guardados), planos viejos, partidas con `Occupied` ya marcado (no se reactivan).

---

## 3. Plan de archivos

| Archivo | Cambio |
|---|---|
| `block/VillageCoreBlock.java` | nuevo |
| `blockentity/VillageCoreBlockEntity.java` | nuevo |
| `world/VillageCorePolicy.java` | nuevo, puro |
| `world/VillageObeliskLayout.java` | nuevo, puro |
| `world/VillageSavedData.java` | `Cores` (save/load, get/set, `damageCore`, `getCorePos/Integrity/Max`, `coreState`) |
| `init/ModBlocks.java` | registro del bloque |
| `init/ModEntityBlocks.java` | registro de la BE |
| `world/VillageGenerator.java` | `kiosco()` con obelisco+campana reubicada; `asegurarElObelisco`; exclusión en captura de plano; `centrarLaCampanaYQuitarElBeacon` neutralizada/obelisco-consciente |
| `world/VillageManager.java` | llamada al retrofit en `prepareRepairs`; registrar núcleo tras generar aldea; excluir núcleo de la reparación del obrero |
| `entity/AggressiveZombieEntity.java` | `tickObjetivoNucleo`, eliminar derrota por campana, aproximación al núcleo |
| `entity/nav/NavCoreObjectivePolicy.java` | nuevo (o reutilizar `NavBellObjectivePolicy` con semántica de núcleo) |
| tests | `VillageCorePolicyTest`, `VillageObeliskLayoutTest`, casos de SavedData si el entorno lo permite |

**No se toca** `AggressiveZombieSpawnRule.java`, `AggressiveVexSpawnProfile.java` ni `AggressiveVexSpawnRule.java`.

---

## 4. Pruebas exigidas

1. **Unitarias puras** (`policyTest`): integridad inicial, daño válido, daño repetido, clamp a 0, cálculo de etapa, FALLEN idempotente, rechazo de daño en FALLEN, geometría (24 celdas, simetría, tejado/farol/campana), exclusión de plano.
2. **Serialización**: ida y vuelta NBT de `Cores` (si el entorno de test lo permite; si no, runtime).
3. **Retrofit** (runtime con mundo): aldea sin núcleo, con núcleo, con núcleo dañado, caída, repetido, celda ocupada, espacio insuficiente, recarga.
4. **Combate**: asaltante real detecta, navega, ataca, baja integridad, cambia etapa; interrupción no duplica daño.
5. **Derrota**: núcleo a 0 → `occupied` una vez → persiste tras guardar/cargar → campana no reactiva.
6. **Integral de primera aldea** (~3 min, sin intervención): registrar integridad, impactos, vivos, defensores, llegada al núcleo, resultado y motivo.

---

## 5. Preguntas abiertas para las auditorías independientes

1. ¿Es correcto reutilizar `occupied` como `FALLEN` en vez de crear un estado nuevo?
2. ¿La transición a 0 dentro de `damageCore` es suficientemente atómica/idempotente con los tres puntos de consumo existentes?
3. ¿La `BlockEntity` en la celda base con `Part` es la forma más simple en NeoForge 21.1.249, o conviene una BE en todas las celdas?
4. ¿La geometría de 24 celdas cabe en el kiosco actual (tejado en `nivel+5`, farol en `nivel+4`) sin bloquear la navegación de aldeanos/guardias ni el paso de asaltantes al centro?
5. ¿El retrofit debe mover la campana o eliminarla del kiosco (POI de reunión)?
6. ¿El cooldown de 20 ticks y 2 de daño por impacto producen un asedio defendible con 4 defensores y oleadas de 8?
7. ¿Riesgo de que el obrero reponga el obelisco desde un plano viejo o de que `limpiarRestosColgados`/`nivelar` dañen el obelisco?
8. ¿Alguna ruta de `destroyBlock`/explosión/`fallVillage` alternativa que siga pudiendo marcar la aldea como caída sin el núcleo?

---

## 6. Auditorías independientes ejecutadas (01-dic-2026)

Ejecución real vía Ollama 0.40.19 en `127.0.0.1:11434`, sin compartir respuestas entre modelos. Cada hallazgo se contrastó contra código del proyecto y las fuentes de NeoForge 21.1.249; el consenso no se usó como prueba.

### 6.1 Qwen 3.5:9B — auditoría de arquitectura

- **Método:** `POST /api/generate`, `model=qwen3.5:9b`, `think=false`, `temperature=0.1`, `num_predict=900`.
- **Duración/tokens:** 49,5 s, 900 tokens.
- **Hallazgos y disposición:**
  1. *Ambigüedad `occupied` vs `fallen` (ALTA)* — **parcial**: no se crea estado nuevo (el propietario fusionó la caída por núcleo con `occupied`, que ya persistía); se documenta explícitamente que `FALLEN` por núcleo = `occupied` y que `fallen` sigue siendo la caída por horda. No requiere cambio de código.
  2. *Doble ejecución/carrera de derrota (ALTA)* — **aceptado como requisito**: la implementación debe concentrar daño+`markOccupied` en una sola función (`damageCore`) y eliminar por completo la ruta de campana; ningún consumidor intermedio puede ver integridad 0 sin `occupied`.
  3. *Ruta obsoleta de destrucción de campana (MEDIA)* — **aceptado**: `localizarCampana`, `tickObjetivoCampana` y el `destroyBlock` deben desaparecer del código, no quedar dormidos.
  4. *Retrofit inconsistente con carga parcial (MEDIA)* — **aceptado**: si el bloque falta y la integridad es > 0 se reconstruye sin reiniciar; una aldea `FALLEN` sin bloque se deja en ruinas y se documenta (no se reactiva).
- **Veredicto:** la propuesta es viable; los cuatro puntos se convierten en requisitos de implementación, no en cambios de diseño.

### 6.2 Qwen 2.5 Coder 14B — auditoría de API Java/NeoForge

- **Método:** `POST /api/generate`, `model=qwen2.5-coder:14b-instruct`, `temperature=0.1`, `num_predict=800`.
- **Duración/tokens:** 230,6 s, 767 tokens.
- **Hallazgos y disposición:**
  1. *`BlockEntityType.Builder.of(...).build(null)` «incorrecto»* — **rechazado con evidencia**: `build(null)` es el patrón real del proyecto (`ModEntityBlocks.java` L21-46) y el `null` es el `DataFixerType`; la corrección propuesta no aplica.
  2. *Firmas de `loadAdditional`/`saveAdditional`/`getUpdateTag`* — **rechazado con evidencia**: las firmas del modelo son de versiones antiguas. Fuentes reales de NeoForge 21.1.249: `protected void loadAdditional(CompoundTag, HolderLookup.Provider)`, `protected void saveAdditional(CompoundTag, HolderLookup.Provider)` (void), `public CompoundTag getUpdateTag(HolderLookup.Provider)`, `getUpdatePacket()` devuelve `Packet<ClientGamePacketListener>` y `ClientboundBlockEntityDataPacket.create(this)` es correcto.
  3. *Compatibilidad `strength(-1.0F, 3_600_000.0F)` + `noLootTable()`* — **aceptado** (confirmación).
  4. *`SavedData.save(CompoundTag, HolderLookup.Provider)`* — **aceptado** (coincide con `VillageSavedData.save`).
  5. *`ClientboundBlockEntityDataPacket.create(this)`* — **aceptado** (verificado en fuentes).
  6. *`IntegerProperty STAGE` 0..2 por blockstate* — **aceptado** (sincronización por chunk, sin autoridad de cliente).
  7. *`setBlock` con flag 3 en retrofit* — **aceptado** (patrón del proyecto; flag 3 = `UPDATE_ALL`).
- **Veredicto:** dos hallazgos inválidos por desconocimiento de la versión; el resto confirma la propuesta. Las firmas verificadas se pasan al implementador.

### 6.3 Revisión adversarial adicional de contrato (solo lectura)

Un revisor ChatGPT independiente inspeccionó la política, esta especificación y el código real, sin editar archivos. Estos hallazgos amplían la especificación y se resuelven en las oleadas de implementación:

1. **`occupied` y `fallen` no son equivalentes**: `markFallen` (caída por horda) añade `resolved`; `markOccupied` (conquista) no. La política de derrota exige `occupied && !fallen`. `coreState` debe ser `FALLEN` si `occupied || fallen`; `damageCore` debe ser no-op si `isFallen` o `isOccupied`; el retrofit no resucita ninguno. `fallVillage` y `reconciliarAldeasOcupadas` siguen siendo la ruta de consumo persistente tras cargar el chunk.
2. **La ruina recorre el núcleo**: `VillageGenerator.ruin` aleatoriza bloques no-aire en `base..base+7`, por lo que puede borrar parte del monumento. Decisión: excluir las celdas del obelisco del barrido de ruina, conservarlo como monumento de caída y añadir regresión. El BE puede persistir, pero no gobierna estado.
3. **Retrofit de aldeas antiguas y guardia de paz**: `prepareRepairs` solo corre en paz; asegurar el núcleo únicamente allí no sirve para una aldea antigua atacada antes de su primera paz. Integrar también el aseguramiento desde la ruta de aldea nueva y un punto de reparación idempotente que corra para aldeas ya existentes sin exigir paz, sin cargar chunks ni escribir durante combate si aún no está cargado. En cualquier caso, el asedio sólo puede usar el núcleo después de que exista.
4. **Planos ya guardados**: los planos capturados no se recapturan (`hasBlueprint`), y uno viejo puede reponer la campana en el centro. Al aplicar retrofit se debe eliminar de los planos existentes el centro y las 24 celdas del obelisco (`sinCelda`) y también excluirlas del predicado de reparación; la campana reubicada sí puede quedar como mobiliario.
5. **Orden de migración**: retirar completamente `centrarLaCampanaYQuitarElBeacon` de la cadena tras el retrofit; si se sigue llamando, restaura la campana al centro. Validar por adelantado todas las celdas, incluidas farol y campana; requerir superficie para campana, y hacer cero escrituras al rechazar un bloque ajeno.
6. **Ruina y persistencia**: tras carga, con el chunk del centro cargado, reconciliar `occupied` una sola vez; no usar el retrofit para reactivar aldeas `fallen`. Si el núcleo falta en una aldea caída, se conserva la ruina y no se reconstruye.
7. **Stage/sync**: `stageFor(0)` se define como la etapa visual más dañada (STAGE 2); la caída no puede mostrarse intacta. Como `damageCore` puro de SavedData no tiene `ServerLevel`, el llamador de combate debe refrescar el blockstate cuando cambie la etapa, en servidor.
8. **Cooldown**: almacenar cooldown por entidad en NBT o documentar/testear explícitamente que tras recarga empieza listo para golpear; no persistir el cooldown en SavedData global.
9. `VillageObeliskLayout` debe ser geométrico/puro; las pruebas JUnit no inicializarán registros Minecraft para verificar 24 posiciones, simetría, partes y ausencia de solapes.

### 6.4 Estado de la ruta de implementación

Inicialmente la ruta de subagentes `chatgpt/gpt-6-luna` fue rechazada porque `subagentModelSelectionPolicy.val = null` mientras el padre era DeepSeek Flash. El propietario cambió el modelo de esta sesión a GPT-6-Luna el 01-dic-2026; la implementación se ejecuta ahora directamente desde la sesión ChatGPT, según la política de colaboración del repositorio. La oleada 1 se delegó en un subagente ChatGPT; Harness conserva la validación/medición y no modifica producción.
