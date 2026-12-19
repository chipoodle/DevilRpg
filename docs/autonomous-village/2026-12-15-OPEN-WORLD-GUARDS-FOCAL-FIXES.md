# Informe focal — guardias y ritual: causas raíz y correcciones

**Fecha:** 2026-12-15  
**Rama:** `feature/autonomous-village` (rama principal única desde 19-dic-2026; este informe se
escribió originalmente en `refactor/open-world-guards`, ya integrada y eliminada; ver
`BRANCH-CONSOLIDATION-2026-12-19.md`)  
**Base:** `dc665721`; commits de código `486b824a`, `80febd6d`, `5d83139c`

## 1. El arco del arquero desaparecía con un jugador cerca

### Hecho

En el laboratorio de guardias, el arquero perdía `minecraft:bow` de la mano principal (la sonda observó `bow→air` en el tick 22 y de nuevo un tick después de cada reequipamiento). El espadachín conservaba espada y escudo.

### Causa raíz

`ShowTradesToPlayer` (behavior vanilla de `Villager`) llama a `clearHeldItem` y pone `ItemStack.EMPTY` en `MAINHAND` cuando muestra ofertas a un jugador cercano; también puede sustituir temporalmente el arma por el ítem de una oferta. Un guardia es un aldeano vanilla y quedaba expuesto a esa behavior de comercio. `GuardLoadout.ensureBaseline` solo corregía cada 40 ticks, por lo que el arma desaparecía entre medias.

### Corrección

- `GuardTradeDisplayMixin` inyecta en `ShowTradesToPlayer.checkExtraStartConditions` y devuelve `false` para guardias.
- `GuardNavigation.calm` borra `INTERACTION_TARGET` para que el guardia no entre en la ruta de comercio.
- `GuardCombatGoal.tick` restaura el kit base con `GuardLoadout.ensureBaseline` antes de actuar; `GuardService.installGuardRuntime` también lo hace al cargar.
- No se tocó la behavior de aldeanos no guardias.

### Evidencia

- Antes: `ITEMCHANGE tick=22 OW_ARCHER minecraft:bow -> minecraft:air`; el arquero no acreditaba bajas y `main=air`.
- Después: arco estable, arquero 3→4 matanzas, `blocking=true` en el espadachín; fase 2 conserva arco y atributos. `build/openworld-guard-lab-20261215/guard-phase1-result.txt`, `guard-phase2-result.txt`, logs `build/openworld-guard-phase{1,2}-20261215.log`.

### Lección de laboratorio

Los intentos con zombis vanilla en día/mitad de la noche introdujeron ruido ajeno: el zombi se quemaba al sol (baja sin crédito) y, a medianoche, el arquero dejó de eliminar al suyo. La evidencia final usa **husks** en día y recuento por tags, aislando el combate de guardias.

## 2. El ritual antiguo no migraba y el nuevo se duplicaba al reentrar

### Hecho

En la copia real del mundo antiguo, la piedra de lore está en `(-96,68,256)` y el spawn compartido actual es `(-96,68,256)`; `generate`/`reconcile` calculaban `center` con `groundY` = 69 (encima de la piedra), no encontraban lore y no tocaban los 3 huesos. En mundo nuevo, la reentrada podía repetir la generación.

### Causa raíz

`groundY` devuelve la primera celda de aire encima del bloque sólido. La propia `LoreStoneBlock` (y después el obelisco) son sólidos, así que en la siguiente llamada `groundY` apunta un bloque **por encima** del centro real. Consecuencias:

1. el lore existente no se detectaba en `center`;
2. los huesos, también sólidos, quedaban por debajo del `groundY` usado para retirarlos;
3. el obelisco existente tampoco se detectaba y podía duplicarse al reentrar.

### Corrección

- `RitualCircleGenerator.findExistingCenter` busca `LORE_STONE` en la columna del spawn (desde `surface + 2` hacia abajo, 16 bloques).
- `generate` sale si encuentra lore; `reconcile` usa el centro encontrado y no construye nada si no hay ritual.
- `placeAmethystObelisk` ancla la composición a `center.y` (la Y del lore), de modo que la reconciliación es estable aunque el obelisco sea sólido.
- La retirada de huesos se limita a las tres columnas `LEGACY_BONE_XZ` y a una banda vertical `center.y ± 6`, comprobando el bloque exacto; los bloques ajenos en celdas del obelisco se conservan y se loguean.
- `RitualLayoutPolicy.obeliskCells` recibe el centro del ritual y aplica internamente el offset `z+2`; el generador le pasa `center.getZ()`.

### Evidencia

- Antes (mundo antiguo): `legacyBonesBefore=3`, `legacyBonesAfter=3`, `amethystAfter=0`, `layoutOk=false`.
- Después (mundo antiguo, copia real): `legacyBonesBefore=3`, `legacyBonesAfter=0`, `playerBoneKept=true`, `foreignStoneKept=true`, `amethystAfter=22`, `calcite=1`, `coreBlocks=0`, `idempotent=true`, `RESULT PASS`.
- Mundo nuevo: `23` amatistas + `1` calcite, `lore=true`, `idempotent=true`; reentrada sin duplicar (`generate` localiza lore en `y=64`).

## 3. La flecha del arquero no siempre acreditaba la baja

### Hecho

En una fase inicial, el arquero mató al husk/zombi pero `kills` no subió; el espadachín sí acreditaba.

### Causa raíz

La atribución original comprobaba solo `event.getSource().getEntity() instanceof Villager`. Para daño de proyectil, la entidad directa puede ser la flecha; el propietario (`Projectile.getOwner()`) es el aldeano. El manejador antiguo no cubría ese caso.

### Corrección

`CommonForgeInteractionEventSubscriber.onGuardiaMata` acepta:

- `getEntity()` si es `Villager`;
- si no, `getDirectEntity()` si es `Projectile` y su `getOwner()` es un `Villager`.

Solo si el aldeano es guardia (`GuardIdentity.esGuardia`) llama a `GuardProgression.addKill`.

### Evidencia

Fase 1 final: `archer kills=3→4`, `sword kills=6→7`, ambos husks de prueba muertos (`zombiesAlive=0`), `RESULT PHASE1_PASS`.

## 4. Hooks residuales que mantenían activa la aldea/guarida

Se neutralizaron para que las estructuras antiguas sean inertes sin desregistrar IDs:

- `CustomSpawnerTickHandler`: ya no llama a `VillageManager.tick` ni `LairManager.tick`.
- `PlayerCapabilityForgeEventSubscriber`: ya no llama a `ObjectiveManager.tick`, etiquetas ni efectos de aldea; se conservan mana/stamina/werewolf/minions/skills.
- `CommonForgeInteractionEventSubscriber`: retirados Diario, clérigo, protección de caída y apertura de objetivos; conservadas las rutas de skills/minions/werewolf. `onEntitySpawn` sigue fijando spawn/anchor y ejecutando `generate` + `reconcile` para el ritual.
- `ClientModRegistryEventSubscriber`: no registra `VillageHudOverlay`; conserva HUD de skills/maná/stamina/minions.
- `VillageManager.estaProtegida`: devuelve `false` por defecto (antiguas aldeas no sellan spawns globales); `VillageCoreRuntime.damage` no-op; `LairCoreBlock.onRemove` sin callback; `LairManager.onGuardianKilled` retorna sin acción; `VillagerAgentRegistry` no toca el libro de puestos de aldea; `SculkCultivatorEntity` cargado queda NoAI/silencioso.
- `HarvestFarmlandMixin` y `SleepMealMixin` quedan fuera de `devilrpg.mixins.json`; `VillageNameTagSubscriber` y `CommonForgeGolemEventSubscriber` sin suscripción.
- `VillagerGuardGoal` queda como fachada no instalada; `GuardService` la retira si aparece.

## 5. Límites de esta evidencia

- C2 se ejecutó en cliente real: servidor integrado, HUD sin `devilrpg:aldea`, HUD de skills presente, 2 guardias con `GuardVillagerRenderer` y cierre limpio. El sonido de lore y los name tags antiguos no se auditaron. S3 pasó en servidor aislado (`SKILL_SERVER_HARNESS OK checks=27`, incluida skill de minion); la pantalla de skills/minions no se abrió en cliente.
- W4 se ejecutó en cliente real sobre copia del mundo antiguo: 3 `AggressiveZombieEntity` nuevos dentro de la aldea antigua con `estaProtegida=false`; Vex no tuvo intento en la ventana.
- La reducción de daño por escudo no se cuantificó; sí se observó `blocking=true`.
- El mundo original no contiene guardias antiguos (0 entidades); la persistencia NBT se demostró con un fixture con los tags reales.
- W4 (spawns globales) se verificó en cliente real sobre copia del mundo antiguo: 3 `AggressiveZombieEntity` nuevos dentro de la aldea con `estaProtegida=false`.

## 6. Ajuste posterior — piedra de invocación: druida y punto gratis

El texto se corrigió a “Eres un druida: los clérigos te invocaron desde otro mundo…”; la primera lectura mantiene el XP de un nivel y ahora **garantiza explícitamente +1 punto de habilidad** (el evento de subida de nivel lo da; si no lo diera, `LoreStoneBlock` lo añade directamente). El aviso dice “La piedra te reconoce como druida: +1 punto de habilidad.”.

Evidencia runtime con jugador de nivel 36: `nivel 36→37`, `puntos 36→37`, XP `0→166`; segunda lectura sin cambios; `loreStoneRead` pasa a true; sin Diario. Log `build/openworld-lore-druid-point-20261215.log`.

La recompensa sigue siendo **única por jugador** (`loreStoneRead`): un save que ya la hubiera recibido no la duplica.

## 7. Ajuste posterior — toda la estructura de amatista es una sola piedra

`RitualStoneInteractionSubscriber` intercepta el clic derecho en cualquier celda de `AMETHYST_BLOCK` o `CALCITE` del obelisco, localiza la `LoreStoneBlock` central (vecindad acotada de la layout) y llama a `LoreStoneBlock.activateFromStructure`: mismo texto, mismo sonido y misma recompensa única por jugador que tocar la piedra central. El clic se cancela para que no se coloque un bloque ni se ejecute otra interacción. Un amatista/calcita que no pertenezca a la estructura ritual no se ve afectado.

Evidencia: dos celdas de amatista distintas (`firstCell`/`secondCell`); primer clic cancelado, `loreStoneRead=true`, `nivel 36→37`, `puntos 36→37`; segundo clic cancelado, `puntosAfterSecond=37` (sin duplicado); `diaryCount=0`. Log `build/openworld-ritual-structure-20261215.log`.

## 8. Ajuste final — ritual centrado, sin piedra vieja visible y terreno nivelado

El formato anterior (LoreStone visible en el centro + obelisco desplazado `z+2`) se sustituyó:

- El obelisco está **centrado** sobre el ritual; la `LoreStoneBlock` es ahora un **núcleo oculto** bajo la base de amatista. La piedra gris antigua desaparece de la vista; toda la estructura sigue siendo una sola piedra interactiva.
- El terreno se nivela en un disco interior (radio 12) a una cota común y se funde suavemente con el terreno natural entre radio 12 y 16; no es un plano global. Se saltan columnas con árboles, bloques ajenos o fluidos.
- El anillo se construye a la cota común con cimentación si hace falta; en la migración se retiran los bloques de anillo antiguos (solo cobblestone/mossy) y se reconstruye. Los bloques ajenos en celdas del obelisco legacy no se nivelan.
- `reconcile` migra el formato anterior: quita huesos (columnas legacy), retira el obelisco `z+2` (solo amatista/calcita propias; conserva `STONE` ajeno), quita la piedra visible, nivela, reconstruye anillo centrado y coloca el núcleo oculto; es idempotente en el formato nuevo.

Evidencia: mundo nuevo `RESULT PASS` con `[Ritual] generado centro=0,69,32 baseY=70`; copia real del mundo antiguo `RESULT PASS` con `MIGRATED_CORE (-32,66,-32)`, `baseY=67`, hueso de prueba `1→0`, `STONE` ajeno y hueso de jugador conservados, 23 amatistas + 1 calcite, clic desde dos celdas y punto único. Logs `build/openworld-ritual-new-20261215.log`, `build/openworld-ritual-old-20261215.log`.

## 9. Minions al cambiar de dimensión — lobos que no entraban al Nether

**Hecho:** al entrar al Nether, el wisp de salud aparecía pero los lobos no.

**Causa:** `onPlayerChangedDimension` solo llamaba a `bringMinionsToPlayer`, que recorre `allMinionIds()` y usa `findLoadedAnywhere`. Un lobo en un chunk descargado del Overworld no se encuentra; el wisp de salud solía estar en un chunk cargado. La copia periódica del minion sí estaba en `Stored_Minions` con dimensión/posición, pero no se usaba en el cambio de dimensión.

**Corrección:**

- **Contrato icono/lista:** `EntityTravelToDimensionEvent` (antes del viaje) fuerza la carga de los chunks 3×3 alrededor del jugador y llama a `captureMinions`; así cualquier minion que siga en tus listas/icono queda capturado con su dimensión, posición y NBT aunque su chunk se hubiera descargado. En `onPlayerChangedDimension` hay una captura inmediata extra y el tick siguiente hace `restoreStoredMinions` y luego `bringMinionsToPlayer`.
- En el tick diferido del cambio de dimensión se llama primero a `restoreStoredMinions(player)` (que fuerza la carga 3×3 de la posición guardada, adopta y trae el minion) y después a `bringMinionsToPlayer(player)`.
- En `bringToPlayer`, si `changeDimension` devuelve una entidad nueva, se reaplica `prepareAdoptedMinion` sobre la entidad transferida para conservar nivel, atributos, pasivos y efectos.
- En `SoulBear.updateLevel` se usa el `owner` parámetro en `setSoulBearInventory` en vez de `getOwner()` (null con el dueño en otra dimensión).

**Evidencia servidor (`build/openworld-minion-pretravel-all5-20261215.log`):**

- La sonda dispara `EntityTravelToDimensionEvent` en vez de capturar a mano: **lobo, oso y wisps de salud, arquero y worker** cargados en Overworld cruzaron al Nether con vida/max, armadura, ataque, velocidad, follow-range y efectos idénticos (`CROSS_RESULT PASS`, `RESULT PASS`).
- **Pertenencia compartida:** lobo, oso y wisps implementan `ITamableEntity`/`ISoulEntity`; todos usan la lista de `PlayerMinionCapability`, `despawnsWithoutOwner()=false`, `resolveOwnerForRemoval()` (búsqueda en todo el servidor) y el mismo `die()` que quita el UUID. `SoulBear` solo añade inventario/montaña; el único fallo propio era `SoulBear.updateLevel` usando `getOwner()` en vez del `owner` recibido, ya corregido.
- El oso había desaparecido en la primera sonda porque el fixture le ponía un inventario placeholder sin `Tamed/Owner`; `readAdditionalSaveData` lo dejaba como no domesticado y `addToAiStep` lo eliminaba. Con `addAdditionalSaveData` real (como en partida) el oso cruza igual que el lobo.
- Guardado/recarga (`STOW_RESULT PASS`): los 5 recreados conservan tipo/UUID y stats base; al recrear se reaplican los pasivos del dueño (health_boost y aumento de vida máxima), mientras en el cruce directo los stats/efectos quedaron idénticos.

**Límite:** falta la pasada visual en cliente con un oso real montado; el cruce de los cinco quedó medido en servidor.

**Guía permanente:** [`MINION-BEHAVIOR-CONTRACT.md`](MINION-BEHAVIOR-CONTRACT.md) recoge la invariante de pertenencia (icono/lista), el flujo obligatorio de viaje y persistencia, las diferencias permitidas por especie, los pitfalls de las sondas y la checklist mínima para cualquier cambio futuro de minions.

## 10. Ajuste 20:0x — oso perdido/atascado y copias viejas en el viaje

El log real del usuario (`run/logs/debug.log`) mostró dos fallos distintos:

- **Oso olvidado de la lista:** a las 20:06:41 `SkillSummonSoulBear` registró `el oso mas viejo (...) no aparece: lo olvido de la lista`; el oso seguía vivo y a las 20:07:45 se eliminó como huérfano. Causa: `getTamableByUUID(key, player.level())` solo miraba el nivel actual. Ahora `findMinionAnywhere(player, id)` busca en todos los niveles cargados y en la copia guardada (con carga de chunk); si no lo encuentra, conserva la lista y no invoca otro oso.
- **Oso que se atrasa y no vuelve:** `TamablePetFollowOwnerGoal` intentaba teletransportar solo 10 veces y, si fallaban (oso grande), no navegaba; además el oso no tenía `requiresCustomPersistence`. Ahora hay 32 intentos, fallback en la columna del dueño, navegación de respaldo si el rescate falla y persistencia custom para lobo/oso/wisps.
- **Cruce de dimensión:** si `changeDimension` devolvía null se daba por traído (`brought++` y log) y se quitaba la copia; ahora `bringToPlayer` devuelve boolean, avisa con WARN y conserva la copia. Se filtran entidades `isRemoved()` en búsqueda/adopción, se descarta la entidad origen si sigue viva y se limpian copias cargadas del mismo UUID. La captura previa al viaje sigue activa y ahora deja un log INFO `[Minion] viaje de ...` y `[Minion] cambio de dimensión...`.

**Observación del log:** a las 20:04:28, al invocar el oso, el código existente `min.removeAllSoulWolf(player)` eliminó los 3 lobos (es una regla previa del oso, no el cruce de dimensión). Si se quiere que lobo y oso convivan, hay que cambiar esa regla aparte.

**Evidencia:** `build/openworld-minion-bearfix-probe-20261215.log` (`FIND_ACROSS_LEVELS bear=overworld`, `BEAR_PERSISTENCE requiresCustomPersistence=true`, `STOW_RESULT PASS`; el cruce con `FakePlayer` sigue teniendo artefactos de índice de entidades en el mismo tick, por eso no se usa como PASS del cruce visual). `SKILL_CAPABILITY_INTEGRATION_TEST: OK (416 assertions)`; compilación normal OK.

### 10.1 Muerte del oso al llegar al Overworld (20:54)

El log del 20:54 muestra que el oso **sí regresó** al Overworld: `[Minion] viaje de Dev a minecraft:overworld`, `devuelto ADOPTADO ... soul_bear`, `traigo ... (destino minecraft:overworld)`. Medio segundo después muere:

```text
[15dic2026 20:54:13.396] [Render thread/INFO] [devilrpg/]: [Minion] el oso ... murio sin dueno localizable
```

Ese mensaje salía en el **cliente** (`resolveOwnerForRemoval` no tiene servidor en cliente); el servidor sí procesó la muerte y quitó el oso de la lista (solo se guardaron 2 minions al cerrar). El oso había sido teletransportado a la posición exacta del jugador, probablemente dentro del portal/obsidiana o con caída pendiente, y murió al llegar. Corregido:

- `bringToPlayer` usa `placeSafely`: busca un hueco sin colisión alrededor del jugador (radio 0–3), evitando portal, lava y fuego; solo si no hay ninguno cae a la posición del jugador; después `resetFallDistance()` y velocidad cero.
- `SoulBear.die` solo registra el aviso de “sin dueño” en servidor y añade `[Minion] el oso ... murio (vida ..., causa ..., dueño ...)` en servidor para diagnosticar cualquier muerte real.

**Evidencia:** compilación normal OK; `SKILL_CAPABILITY_INTEGRATION_TEST: OK (416 assertions)`.

### 10.3 Inventario del oso — decisión A (NBT de entidad autoridad)

Se implementó A: el inventario/montura/armadura del oso vive en su NBT de entidad (chunk, `Stored_Minions`, `restoreFrom`), y el capability del jugador solo se escribe **al morir** como respaldo para un oso nuevo re-invocado.

- `SoulBear.updateLevel` ya no lee `Soulbear_Inventory` para pisar la entidad; si `hasInventoryData` es false (oso nuevo) aplica el respaldo de inventario, y solo las claves de inventario/montura/armadura. No toca salud, efectos ni dueño.
- Se eliminó `removeAllEffects()` de `updateLevel`: los efectos activos del NBT se conservan, como en lobo/wisp. La salud la preserva `prepareAdoptedMinion` con `MinionHealthPreservationPolicy`.
- `SoulBearItems` leídos antes de redimensionar se guardan en `pendingInventoryItems` y se aplican tras `createInventory` (nivel de montura), para no perder slots si el contenedor aún era pequeño.
- `addAdditionalSaveData` y `containerChanged` ya no escriben el capability en cada cambio; al morir, `saveInventoryToCapability` guarda el respaldo. Se eliminó el `customOnDeath` que volvía a serializar.

**Evidencia runtime** (`build/openworld-minion-inventory-effect-probe-20261215.log`): `BEAR_ITEM_SET slot2=3`, `CROSS_BEAR_ITEM slot2=3`, `STOW_BEAR_ITEM slot2=3`, `STOW_BEAR_EFFECT damage_boost=true`, `STOW_RESULT PASS`. El `CROSS_RESULT FAIL` restante es por comparar stats absolutos tras reaplicar pasivos/health_boost (comportamiento compartido con lobo/wisp), no por inventario/efecto. `SKILL_CAPABILITY_INTEGRATION_TEST` y compilación normal OK.

**Corrección posterior (oso nuevo tras morir):** `updateLevel` disparaba `containerChanged` desde `applyRidingGear` (`setMountBear`), que marcaba `hasInventoryData=true` antes de leer el respaldo; por eso el oso nuevo no recuperaba el inventario. Corregido con `suppressInventorySync` durante `updateLevel`/`readAdditionalSaveData`, `hasInventoryData` solo por `SoulBearItems`, migración del respaldo si la entidad está vacía y sincronización del respaldo al cambiar ítems (sin autoridad). Evidencia nueva: `build/openworld-minion-fresh-bear-probe-20261215.log` → `STOW_BEAR_ITEM slot2=3`, `STOW_BEAR_EFFECT damage_boost=true`, `FRESH_BEAR_CAPABILITY_ITEM slot2=3`, `STOW_RESULT PASS`.

### 10.4 Minion con icono pero sin entidad junto al jugador (23:39)

El log de las 23:39 mostró que el oso y el wisp se adoptaban/movían en cada regreso, pero quedaban copias viejas: al cerrar, el wisp se guardó en Nether y el oso en Overworld en una posición vieja. Además, el oso podía quedarse atrás (>24 bloques) sin que su goal lo rescatara.

Corregido y afinado para evitar lag (el primer intento hacía `findMinionAnywhere` cada segundo y podía cargar chunks):

- **Sin self-follow en `aiStep`:** mover al minion desde su propio tick competía con `restoreStoredMinions`/`bringMinionsToPlayer` durante el cambio de dimensión y podía devolverlo a la dimensión vieja o duplicarlo; se retiró. El cruce se hace en los eventos de dimensión/entrada.
- **Rescate ligero:** `recallStrayMinions` (cada 20 ticks) solo mira entidades ya cargadas en los niveles (`getEntity`, sin cargar chunks ni `Stored_Minions`); si un minion cargado está en otra dimensión o a >24 bloques, lo trae/coloca y descarta copias del mismo UUID. Los descargados los recuperan los eventos de dimensión.
- Se mantiene `discardOtherLoadedCopies` + `markChunkUnsaved` y la preferencia de nivel actual en `findLoadedAnywhere`, `captureMinions` y `bringMinionsToPlayer`.
- La recuperación de minions descargados queda para los eventos de dimensión/entrada (`EntityTravelToDimensionEvent`, `restoreStoredMinions`), no para el tick periódico.

**Evidencia:** `build/openworld-minion-self-follow-compile-20261215.log`, `SKILL_CAPABILITY_INTEGRATION_TEST: OK (416 assertions)`, compilación normal OK; pendiente de confirmación en cliente con el viaje repetido Nether↔Overworld.

### 10.5 Entidades vivas en servidor pero invisibles en cliente tras volver del Nether (00:02)

El log mostró al oso y al wisp movidos al Overworld a las 00:02:37 y guardados en Overworld a las 00:03:01, pero el cliente seguía mostrando solo sus iconos. Causa: `onPlayerJoinLevelEvent` corre **dentro** de `addDuringTeleport` del jugador, antes de que el jugador quede registrado en el chunk/tracking del nivel destino; los `ClientboundAddEntityPacket` de los minions se emitían antes de que el cliente pudiera trackearlos y se perdían.

Corregido: la restauración de login se movió a `PlayerLoggedInEvent`; en `PlayerChangedDimensionEvent` se programa `restoreStoredMinions`/`bringMinionsToPlayer` con `TickTask` a +4 ticks; se quitó la captura inmediata post-cambio (la captura previa al viaje sigue en `EntityTravelToDimensionEvent`), para no guardar copias viejas del nivel origen.

**Evidencia cliente+servidor (mundo aislado `build/minion-client-lab-20261216`, sin tocar el mundo del usuario):** `build/minion-client-lab-20261216/minion-client-result.txt`:

```text
SETUP bear=a5b526a4... wisp=eda2b38d...
TRAVEL to minecraft:the_nether playerNow=minecraft:the_nether
TRAVEL to minecraft:overworld playerNow=minecraft:overworld
CLIENT_CHECK phase=3 dim=minecraft:overworld player=0, 101, 0 bearPresent=true wispPresent=true bearPos=0, 101, 0 wispPos=0, 101, 0
RESULT PASS
```

La sonda corre `runClient` con quickPlay aislado, crea oso y wisp, cruza Nether↔Overworld con `changeDimension`, y verifica en `ClientLevel` que las entidades existen junto al jugador (no solo el icono). Compilación y `SKILL_CAPABILITY_INTEGRATION_TEST` previos OK.

### 10.6 Regresión 00:12: rescate y retry de 10 s atropellan el viaje (oso no vuelve, wisp sí)

Log real del usuario (00:12:14): al volver del Nether se ejecutó `rescate de ... soul_bear` en el mismo tick del cambio (00:12:14.446), y a las 00:12:14.452 el retry de `restoreStoredMinions` buscó las copias viejas (`no encuentro a ... dim=minecraft:the_nether`). Ambos mecanismos competían con la restauración diferida; además `server.tell(TickTask(+4))` se ejecutó antes de tiempo porque `MinecraftServer.shouldRun` usa `haveTime()`.

Corregido:

- `MINION_TRANSFER_DUE` guarda el tick real (`server.getTickCount()+4`) y `onPlayerTick` ejecuta una sola restauración/traída al vencer.
- Mientras hay transferencia pendiente se saltan `recallStrayMinions` y la captura periódica.
- Eliminado el retry de `restoreStoredMinions` cada 10 s durante los primeros 90 s (buscaba dimensiones viejas durante el viaje).
- `onPlayerLoggedIn` limpia pendientes; login sigue restaurando al entrar.

**Evidencia (cliente+servidor aislado, `build/minion-client-lab-20261216`, 00:15):** `SETUP`, `TRAVEL to the_nether`, `TRAVEL to overworld`, `CLIENT_CHECK ... bearPresent=true wispPresent=true`, `RESULT PASS`; la restauración ocurrió ~4 ticks después del cambio y sin `no encuentro`. `SKILL_CAPABILITY_INTEGRATION_TEST` y compilación OK.

### 10.7 Regresión 00:40: al entrar al Nether no entra ninguno (chunks origen descargados)

Log real del usuario: al viajar al Nether, el pre-viaje capturó 2 minions en Overworld (-611,-592 y -614,-588), pero a los pocos ticks el restore de +4 buscó esas posiciones y falló (`no encuentro ... dim=minecraft:overworld`). Al quitar el retry de 10 s ya no había un segundo intento que los recuperara, así que entraron 0.

Causa: al salir del Overworld, los chunks de los minions se descargan antes de que corra el restore diferido; `resolveMinion` no los encuentra aunque los cargue (`getChunk` sin ticket se vuelve a descargar y la entidad no queda adoptada a tiempo).

Corregido: `onPlayerTravelToDimension` (después de capturar) mantiene con `TicketType.PORTAL` temporal (radio 2, `forceTicks=true`) los chunks 3×3 del jugador y los chunks de los minions cargados; `finally` del restore de +4, login y logout liberan los tickets. No se reintroduce ningún escaneo periódico.

**Evidencia (cliente+servidor aislado, 00:45, simulando descarga del chunk origen):** `TRAVEL to the_nether`, `TRAVEL to overworld`, `CLIENT_CHECK ... bearPresent=true wispPresent=true`, `RESULT PASS`; `SKILL_CAPABILITY_INTEGRATION_TEST` y compilación normal OK.

### 10.8 01:31: servidor mueve y guarda en Overworld, cliente sigue sin verlos

Log real del usuario (01:31): al volver del Nether, el servidor adoptó y trajo al oso y al wisp (`devuelto ADOPTADO ... dim=minecraft:the_nether`, `traigo ... destino overworld`) y los guardó en Overworld a las 01:32:01; aun así el cliente no los mostraba. El laboratorio aislado sí los veía, porque su mundo carga instantáneamente; en el mundo real el cliente puede tardar más que los 4 ticks del viaje y descartar los add-packets iniciales.

Corregido: tras el restore (y tras login) se programa `resyncMinionTracking` a +20 y +50 ticks. Para cada UUID de las listas presente en el nivel actual llama a `ServerChunkCache.removeEntity` y `addEntity`, lo que reenvía spawn + metadata al tracker del cliente. Es un re-sync puntual de tracking, sin cargar chunks ni escanear dimensiones.

**Evidencia:** sonda cliente+servidor aislada con `removeEntity/addEntity`: `CLIENT_CHECK ... bearPresent=true wispPresent=true`, `RESULT PASS`; `SKILL_CAPABILITY_INTEGRATION_TEST: OK (416 assertions)` y compilación normal OK.

### 10.9 10:25: lobos/wisp arquero aparecen sin el aura del wisp de salud hasta 4 s después

El log del usuario mostró que tras volver del Nether o reentrar, los 5 minions se restauraban a las 10:25:38/10:25:59, pero el primer `[Wisp] aura` era a las 10:25:41/10:26:02, porque el aura solo se ejecuta en `gameTime % 80 == 0` (cada 4 s) y dura 120 ticks. En ese hueco los lobos/arquero se veían sin `health_boost`/`regeneration`.

Corregido: `SoulWisp.refreshAuraNow()` reaplica el aura inmediatamente; `restoreStoredMinions`, `bringMinionsToPlayer` y `recallStrayMinions` la invocan al terminar de colocar a todos los minions. No cambia cadencia, alcance ni efectos. Además, `getAlliesListWithinAABBRange`/`getEnemiesListWithinAABBRange` devuelven lista vacía si `getOwner()==null`, evitando un NPE cuando el wisp está cargado en la dimensión origen mientras el dueño viaja.

**Evidencia (cliente+servidor aislado, `build/minion-client-lab-20261216`, 10:38):** al aparecer los minions tras volver del Nether, `wolfPresent=true archerPresent=true auraReapplied=true` (`HEALTH_BOOST`+`REGENERATION` en lobo y arquero), `RESULT PASS`; `SKILL_CAPABILITY_INTEGRATION_TEST` y compilación OK.

### 10.10 23:39: el aura deja de regenerar a minions y al propio wisp (solo al jugador)

El log del usuario mostraba `[Wisp] aura ... secundario=regeneration aliados=6`, pero la regeneración no se percibía en minions ni en el propio wisp. Causa: `applyPrimaryEffect`/`applySecondaryEffect` mutaban el efecto existente con `active.update(nuevo)` y justo después llamaban a `entity.addEffect(nuevo)`. Al estar ya actualizado, `addEffect` devolvía `false` y no emitía `onEffectUpdated`; el cliente no recibía el refresco de duración y el efecto expiraba a los 120 ticks (6 s) aunque el servidor siguiera aplicándolo.

Corregido: se eliminó el `active.update` manual y se deja que `entity.addEffect(...)` actualice y sincronice. Sonda cliente+servidor ampliada a 8 s (> duración del efecto) verificando lobo, arquero, el propio wisp de salud y el jugador: `CLIENT_CHECK ... auraReapplied=true`, `RESULT PASS`.

### 10.11 23:50: iconos de regeneración visibles pero sin subir salud (jugador y minions)

Tras el fix de sync del cliente los iconos ya aparecían, pero la salud no subía. Causa: `recallStrayMinions` llamaba a `refreshHealthWispAuras` en **cada** tick de rescate (cada 20 ticks), reiniciando la duración de `regeneration` a 120 ticks antes de que alcanzara los múltiplos de 25 (amplificador 1: 100, 75, 50, 25) en que Minecraft cura. El efecto quedaba activo e iconado, pero no curaba nunca.

Corregido: `recallStrayMinions` ya no refresca el aura; el refresco inmediato queda solo en login y cambio de dimensión, y después manda la cadencia original de 80 ticks.

**Evidencia (cliente+servidor aislado, 23:50):** se dañaron jugador, lobo, wisp de salud, arquero y oso al 50%; tras ~5 s: `HEAL_CHECK player=17.0 wolf=16.8333 wisp=11.1 archer=11.1 bear=28.1 regenerated=true`, `RESULT PASS`; `CLIENT_CHECK ... auraReapplied=true`. `SKILL_CAPABILITY_INTEGRATION_TEST` y compilación OK.

### 10.12 00:35: sale el oso del Nether pero los wisps quedan con icono y sin entidad

Log real: tras el portal al Overworld, el servidor adoptó a los 3 (oso, wisp sanitario, wisp arquero) y los guardó en Overworld a las 00:35:46; sin embargo el cliente solo mostraba al oso. Los `rescate de ...` de los wisps ocurrieron a las 00:35:28.55 y 00:35:30.56, **después** de los re-sync fijos +20/+50 ticks del viaje (~00:35:27.4 y ~00:35:28.9). El oso se rescató antes y sí entró en un re-sync; los wisps no.

Corregido: `recallStrayMinions` marca `movedAny`; si movió algún minion llama a `resyncMinionTracking(player)` al terminar (quita/añade solo los minions cargados del nivel actual al tracker). Si no movió nada no toca el tracking. `resyncMinionTracking` se movió a la capability compartida para usarlo desde el rescate y desde los re-sync diferidos.

**Evidencia:** sonda cliente+servidor tras el cambio (`minion-recall-resync-probe.log`): `CLIENT_CHECK ... wolfPresent=true archerPresent=true auraReapplied=true`, `HEAL_CHECK ... regenerated=true`, `RESULT PASS`; `SKILL_CAPABILITY_INTEGRATION_TEST` y compilación OK.

### 10.13 01:56/02:32: Soul Lichen en la cabeza del mushroom al morir un enemigo con ambos efectos

Cuando un enemigo moría con `ENTANGLING` (Soul Lichen) y el pasivo `VINE_FLESH_PUPPET` (Parasyte mushroom), el hongo creaba el `SunflowerShulker` en `entity.blockPosition()`. El liquen debía seguir brotando **a ras del suelo alrededor**, pero el efecto (que sigue ticking mientras el cadáver está presente) también llenaba una segunda capa un bloque más arriba, a la altura de la cabeza del hongo, quedando flotando en el aire. Aclaración del usuario: el anillo del suelo es correcto y debe conservarse; solo se elimina la capa superior.

Corregido en `MobEffectEntangling`: si el cadáver tiene `VINE_FLESH_PUPPET`, `setLichen` recibe `onlyY` y solo considera celdas de la capa del suelo (para cadáver en suelo: `blockPos.getY()`; para cadáver en aire: `groundPos.getY()+1`). Sin el pasivo del hongo no se restringe nada y la mecánica original no cambia.

**Evidencia runtime aislada (`build/lichen-mushroom-lab-20261217`, 12 ticks del efecto):** `WITH_MUSHROOM groundLichen=false sideLichen=true headAny=false side=-1,101,-1` (anillo del suelo sí, capa de la cabeza vacía); `WITHOUT_MUSHROOM exactLichen=true side=1,101,-1`; `RESULT PASS`. Compilación OK.

### 10.14 10:41: Arcane Seed no podía plantar con su propia semilla

`SkillArcaneSeed` sobrescribía `canConsumeArcaneSeed()` devolviendo `false`; el productor solo aceptaba semillas vanilla y no podía usar las Semillas Arcanas cosechadas para plantar más. Corregido: el productor usa ahora Arcane Seed primero y semillas vanilla como respaldo, igual que las demás skills de plantas. Sin cambios en la prioridad de las otras skills.

**Evidencia:** `SKILL_CAPABILITY_INTEGRATION_TEST OK (440 assertions)` (incluye comprobación explícita de que `SkillArcaneSeed` acepta Arcane Seed); `PLANT_SEED_CONSUMPTION_POLICY_TEST PASS checks=5`; compilación OK.

### 10.15 11:48: balance de Mana Berry / Arcane Seed a nivel 1 y recolección manual

Con la vida anterior `level*20+80`, el nivel 1 duraba 100 ticks y solo alcanzaba una producción (a los 60 ticks); el nivel 20 duraba 480 ticks y producía 8. Cambiado a `duration = 180 + level * 15`: nivel 1 = 195 ticks (9.75 s, 3 producciones), nivel 20 = 480 ticks (24 s, 8 producciones, sin cambio). La cadencia de producción sigue siendo 1 unidad cada 60 ticks.

También corregido: la recolección manual de Mana Berry (`ManaBerryBushBlock.useItemOn`) soltaba `Items.SWEET_BERRIES` (vanilla); ahora suelta `ModItems.MANA_BERRY`.

**Evidencia runtime aislada (`build/plant-yield-lab-20261217`):** `YIELD arcane1=3 arcane20=8 mana1=3 mana20=8`; `RESULT PASS`. Compilación OK.

### 10.16 13:13: recolección manual eliminada en Mana Berry y Arcane Seed

La producción automática ya suelta la cosecha; la recolección manual permitía adelantarse en `AGE=2` y reiniciar el crecimiento, duplicando producción. Eliminados los `useItemOn` de cosecha de `ManaBerryBushBlock` y `ArcaneSeedPlantBlock`; ambos bloques conservan solo crecimiento, producción automática y decadencia. El pick-block de Mana Berry devuelve `ModItems.MANA_BERRY`. Sin cambios en las demás plantas/lianas.

**Evidencia:** sonda `build/plant-yield-lab-20261217` con clic derecho de prueba sobre plantas maduras: `MANUAL_HARVEST manaDropped=0 arcaneDropped=0`; `YIELD arcane1=3 arcane20=8 mana1=3 mana20=8`; `RESULT PASS`. Compilación OK.

### 10.17 16:52: Worker Wisp pasa a Worker Wisp con tres oficios por herramienta

Renombrado visiblemente a **Worker Wisp** (se conserva el ID de entidad `wisp_worker` para no romper entidades ya invocadas). Se fusionaron `WISP_LOG_COLLECTOR` y `WISP_SEED_COLLECTOR` en un único pasivo `WISP_COLLECTOR` ("Wisp Collector", 1 rango): la fusión usa el árbol actual, sin cambiar el formato de guardado de skills. Esta decisión elimina los dos IDs viejos del enum: una partida de laboratorio vieja falló al deserializar `WISP_SEED_COLLECTOR`; el usuario autorizó borrar la partida actual si queda corrupta.

Implementación en `SoulWispWorkerGoal` (reemplaza los cuatro goals viejos de fases):
- **Sin herramienta:** no trabaja; sigue al dueño y conserva la reacción al daño.
- **Hacha:** detecta un árbol conectado natural (troncos + hojas + base de tierra), tala troncos, poda hojas, añade cuota de **2 saplings reales** por árbol (4 para roble oscuro, plantados solo en conjunto 2×2); los parciales de roble oscuro se liberan tras 72,000 ticks (3 días de Minecraft).
- **Pico:** busca menas dentro de un radio seguro de 8 y una profundidad ≤12 del jugador, solo si `isCorrectToolForDrops`; cava a través de roca, respeta Fortuna/Toque de Seda/Eficiencia/Unbreaking (herramienta real), consume durabilidad y otorga XP al jugador.
- **Azada:** cosecha cultivos maduros (trigo, zanahoria, patata, remolacha, cacao, sandía, calabaza, sweet berry, nether wart, torchflower y pitcher con sus condiciones vanilla), replanta usando una semilla disponible y amplía la plantación en huecos fértiles. Convierte tierra/grama o farmland seco en farmland hidratado si tiene al menos dos vecinos fértiles ortogonales (sin diagonales), hay agua a ≤4 bloques y el bloque tiene aire encima. Obtiene semillas de la cosecha, del suelo, de lanzadas por el jugador o de cofres de almacenamiento cercanos; excluye cofres con loot (`getLootTable() != null`).
- **Wisp Collector:** solo recoge productos del propio wisp; los saplings reservados para la cuota no se entregan. Entrega primero al jugador, luego al Soul Bear del dueño con Riding Bear (`MOUNT_BEAR`; 7 o 15 slots) y, si ambos están llenos, deja el sobrante en el suelo. Los ítems se guardan en un inventario interno NBT del wisp (9 slots) y la puerta de herramienta ya no se sobrescribe con saplings/semillas.
- **Mina:** los bloques de piedra/dirt cavados no se recogen como productos; solo las menas y sus drops (materia prima) entran al recolector.

**Evidencia sonda cliente+servidor real (`build/wisp-worker-lab-20261217`, `run7`):**
`AXE treeGone=true standaloneKept=true axeHeld=true ... ownerLogs=3`; `SAPLINGS planted=2`; `FARMER wheatAge0=true ownerProduce=true converted=true dirtNow=block.minecraft.farmland`; `BEAR storedWheatOrSeeds=1`; `MINER pickHeld=true oreMined=13 rawIron=13 xpGained=69`; `RESULT PASS`. `SKILL_CAPABILITY_INTEGRATION_TEST OK (430 assertions)`; compilación normal OK.

**Contrato y prueba ampliada (17-dic 17:00):** detalle completo en `docs/autonomous-village/WORKER-WISP-CONTRACT.md`. Sonda `build/wisp-worker-contract-lab-20261217` (mundo limpio, jugador real): intercambio hacha/pico/azada y devolución OK; sin herramienta el árbol quedó intacto; roble oscuro exigió 4 saplings (no plantó con 3), plantó 4 en 2×2, cuota 4 y expiración a 72,001 ticks OK; 10 cultivos (trigo, zanahoria, patata, remolacha, torchflower, pitcher, cacao, nether wart, sweet berry, sandía/calabaza con tallo conservado) replantados y con producción; cofre normal usado, cofre con loot intacto (`lootLootTableKept=true`), semillas tiradas recogidas; pico de madera no pudo con diamante, pico de hierro minó 14 menas, 14 diamantes, +81 XP y desgastó la herramienta; `RESULT PASS`. La sonda obligó a corregir: suma de saplings en varios stacks para roble oscuro, madurez de torchflower (`AGE_1`, madura en 1), inserción parcial de semillas sin duplicar, y la prueba de cofre con loot (no abrir el contenedor antes de comprobar `getLootTable`).

**18:33 — atasco del minero/granjero:** el usuario reportó que el wisp quedaba atorado 2 bloques bajo tierra al minar tierra y que al darle azada convertía un poco y se detenía sin terminar de plantar. Corregido en `SoulWispWorkerGoal`: descenso activo a la celda excavada (`descendInto`, sin pathfinding para pozos 1×1), pozo inicial a 1–2 bloques, `approach` con timeout 100 ticks → objetivo bloqueado 400 ticks + recolocación junto al dueño + limpieza de estado, y finders de granja/saplings/cultivos/conversión que eligen el objetivo más cercano y saltan bloqueados. Sonda `build/wisp-worker-stuck-lab-20261217` (`WispWorkerStuckProbe`): `MINER lowestY=86 ownerY=101 depth=15 nowY=91`; `HOE given=true wispY=91`; `HOE escaped=true wispPos=6, 101, 2`; `HOE converted=true planted=true`; `RESULT PASS`. Sonda contractual `run3`: `RESULT PASS`. Matiz: `lowestY=86` superó el límite nominal de 12 bloques; revisar `withinSafeRange` si se requiere corte estricto.
**18:47 — animación de tala restaurada y velocidad -23%:** la animación (`setChopping` para `SoulWispModel` + `destroyBlockProgress` para el crack) se perdió al borrar `SoulWispChopLogsGoal`. Restaurada en `SoulWispWorkerGoal` con `tickChopAnimation`, pausa sin perder progreso y radio de tala 6. Ritmo global `WORK_SPEED_FACTOR=0.77`, `slower(base)=ceil(base/0.77)` (tronco 8→11, hoja 2→3, pico roca 4→6, mena 6→8, cosecha 8→11, sembrar/sapling/convertir 6→8). Se corrigió además un bucle de entrega: `approach(owner, blockPos, 1.0)` en vez de 4 para acercarse lo suficiente al dueño antes de entregar. Sonda contractual: animación observada, roble oscuro y cultivos pasan; la espera de granja se amplió a 700 ticks y la comprobación de cultivos a “presente/replantado” porque algunos vuelven a crecer. `SKILL_CAPABILITY_INTEGRATION_TEST OK (430 assertions)`; compilación normal OK.
**20:01 — inactividad del granjero:** la captura mostraba un hueco de farmland fértil sin plantar. Causas: al llenarse el inventario de 9 slots, `tryDeliver` podía entregar una pila de semillas reservada para replantar; los cofres de semillas solo se buscaban a radio 8 del dueño; y un objetivo bloqueado por atasco se descartaba 400 ticks. Corregido: prioridad a productos no-semilla; excedente de semillas solo si el inventario está lleno y conservando 1 semilla; saplings reservados nunca se entregan por llenura; cofres a radio 12; bloqueo 100 ticks. La inactividad cuando no hay cultivo maduro, semilla ni tierra convertible es esperada. Sonda contractual run10 `RESULT PASS`; `SKILL_CAPABILITY_INTEGRATION_TEST OK (430 assertions)`; compilación normal OK; procesos/ventanas de Minecraft de sondas cerrados y verificados.
**20:22 — seguimiento al esperar y tierra con vecino adyacente:** el wisp se quedaba parado porque el goal de trabajo tenía prioridad y `canUse` era falso sin herramienta; cuando no hay tarea ahora sigue al dueño a ≤2 bloques (`followOwnerWhileIdle`) con o sin herramienta. Se admiten todos los suelos labrables vanilla y la conversión también con ≥1 vecino fértil horizontal (agua+aire), cubriendo el hueco de tierra junto a la parcela. Sonda `build/wisp-idle-lab-20261217`: `ONE_NEIGHBOR converted=true`; `FOLLOW_WAIT_HOE near=true`; `FOLLOW_WAIT_NO_TOOL near=true emptyHand=true`; `RESULT PASS`; `SKILL_CAPABILITY_INTEGRATION_TEST OK (430 assertions)`; compilación normal OK; procesos/ventana Minecraft cerrados.
**20:50 — ritmo uniforme 20 ticks y operar solo cerca del recurso:** la tala a 11 ticks/tronco y 3/hoja seguía siendo demasiado rápida (el leñador original tardaba ~16 por tronco) y el radio de tala de 6 bloques permitía talar a distancia. Ahora `WORK_ACTION_TICKS=20` para todos los oficios (tronco, hoja, pico, cosecha, siembra/sapling, conversión) e `INTERACT_DISTANCE_SQ=2.6` (≈1.6 bloques del centro) para todas las interacciones; el minero solo rompe menas ya cercanas y cava el pozo para acercarse. Sonda contractual run4 `RESULT PASS` (`ANIMATION choppingObserved=true choppingTicks=76`; `DARKOAK planted=4`; `CROPS` todos; `SEED_SOURCES chestPotatoLeft=0`; `PICK diamonds=5 xpGained=24 pickDamaged=true`). `SKILL_CAPABILITY_INTEGRATION_TEST OK (430 assertions)`; compilación normal OK; procesos/ventana Minecraft cerrados.
**23:25 — Flora's Vigor / Nature's Favor fertiliza los campos:** el santuario bonemealaba solo el bloque de suelo (pasto) y no los cultivos/farmland. Se añadió orden de acción: cultivo en `targetPos.above()` → fertilizar campo con `FarmlandFertilityPolicy` (hidratar farmland seco bajo cultivo o convertir tierra labrable vacía con agua y vecinos fértiles) → bonemeal al suelo original; mismos coste/probabilidad. La política se extrajo a `FarmlandFertilityPolicy` y la comparte el Worker Wisp. Ver `FLORAS-VIGOR-CONTRACT.md`; sonda `build/floras-vigor-lab-20261217`: `GROWN_CROPS ageIncreased=18`, `CONVERTED_DIRT toFarmland=11`, `RESULT PASS`; `SKILL_CAPABILITY_INTEGRATION_TEST OK (430 assertions)`; compilación OK; procesos/ventana Minecraft cerrados.
**23:35 — suelos de plantas propias (netherrack/arena):** `PlantSoilPolicy` compartida y aplicada a `ManaBerryBushBlock`/`ArcaneSeedPlantBlock` (`mayPlaceOn`) y a `SkillManaBerry`/`SkillArcaneSeed`; ahora aceptan `BlockTags.DIRT`, farmland, `NETHERRACK`, `BlockTags.SAND`, `SUSPICIOUS_SAND`, no solo `BlockTags.DIRT`. Sonda `build/plant-soil-lab-20261217`: todos los suelos permitidos sobreviven tras actualización de vecino; `stone` rechazado; `RESULT PASS`. Ver `PLANT-SOIL-CONTRACT.md`; `SKILL_CAPABILITY_INTEGRATION_TEST OK (430 assertions)`; compilación OK; procesos/ventana Minecraft cerrados.
**23:42 — soul sand añadido a los suelos de plantas propias:** `PlantSoilPolicy` acepta también `Blocks.SOUL_SAND` (Mana Berry Bush y Planta de semillas arcanas, bloques y skills). Sonda `build/plant-soil-lab-20261217` repetida con `SOIL block.minecraft.soul_sand allowed=true ... ok=true` y `RESULT PASS`; compilación OK (cliente Minecraft verificado cerrado antes de compilar); procesos/ventana de sonda cerrados.
**00:30 (18-dic) — minero en espiral, drops reales, espada/TNT y durabilidad:** `tickMiner` reemplazado por escalera espiral 3×3 (pilar central intacto, 8 bloques por vuelta, un escalón de bajada por celda, cabecera 2 de alto; piso/pilar sólidos) con `chooseMineSpiral`/`spiralStepPos`/fases cabecera→escalón y `descendInto`; se elimina `findNearbyOre`/pozo recto. Todo bloque minado (roca y mena) pasa por `breakBlock`/`Block.getDrops` + `collectDrops`: la piedra suelta cobblestone y ya no se destruye silenciosamente. `WispWorkerProfession` añade `SWORD` y `TNT`: la espada busca `Enemy` en radio 16 con prioridad a voladores, ataca con modificadores del arma cada 20 ticks y gasta 1 durabilidad/golpe; TNT se acerca, consume 1, genera `PrimedTnt` fuse 0 en el objetivo y detona (kamikaze; puede morir). Durabilidad añadida a la azada al cosechar sweet berry y al convertir tierra (además de `breakBlock` para hacha/pico/cultivos y `hurtAndBreak` de espada); TNT es consumible. Sonda nueva `build/wisp-spiral-combat-lab-20261218`: `RESULT PASS`; regresión contractual antigua `RESULT PASS` (diamonds2 xp7 pickDamaged). Ver `WORKER-WISP-SPIRAL-COMBAT-CONTRACT.md`. `SKILL_CAPABILITY_INTEGRATION_TEST OK (430 assertions)`; compilación OK; cliente del usuario cerrado antes de compilar; sondas cerradas.
**12:45 (18-dic) — grupo creativo: semilla arcana y limpieza:** `ModCreativeTabs.DEVILRPG_TAB` añade `MANA_BERRY` y `ARCANE_SEED`; excluye portón (`PORTON_DOBLE_BLOCK`), `LAIR_CORE_BLOCK` y `SCULK_CULTIVATOR_SPAWN_EGG` (legacy), manteniendo registros por compatibilidad; ya excluía `VILLAGE_CORE_BLOCK`/`SCULK_SEAL_BLOCK`. Sonda `build/creative-tab-lab-20261218`: 19 ítems, semilla/baya presentes, retirados ausentes, activos presentes; `RESULT PASS`. Ver `CREATIVE-TAB-CLEANUP.md`; gates OK; Minecraft del usuario cerrado antes de compilar.
**12:55 (18-dic) — pasivo Stiletto (espada + TNT):** `WISP_STILETTO` nuevo pasivo del Worker Wisp con nodo `summoning:wispstiletto` (hijo de `wispworker`, max1, coste0), icono `textures/gui/skill/stiletto.png` aportado por el usuario. Gatea `SWORD` y `TNT` en `SoulWispWorkerGoal.hasStiletto`: sin pasivo solo sigue al dueño; con pasivo melee (voladores primero) y TNT kamikaze. Descripciones cortas actualizadas (`wispworker`, `wispcollector`, `wispstiletto`, `wispicespear`, `wispregeneration`) y tooltip del spawn egg. 34 skills/37 nodos; `SKILL_CAPABILITY_INTEGRATION_TEST OK (442 assertions)`; sonda `build/wisp-spiral-combat-lab-20261218`: `passiveBlocked=true`, `flyingFirst=true`, `RESULT PASS`. Ver `WISP-STILETTO-PASSIVE.md`. Compilación OK; Minecraft del usuario cerrado antes de compilar; sonda cerrada.
**13:05 (18-dic) — renombrado Wisp Ranger → Wisp Worker:** `SoulWispWorker`, `SoulWispWorkerRenderer`, `SkillSummonWispWorker`, `SUMMON_WISP_WORKER`, entidad `wisp_worker`, spawn egg `soulwisp_worker_spawn_egg`, nodo `summoning:wispworker` y capability `summon_wisp_worker`; lang/modelos/tests/docs actualizados. Compatibilidad: `SkillEnumLegacyMigration` migra `SUMMON_WISP_RANGER` en NBT; alias ocultos `ModEntities.WISP_RANGER_LEGACY` y `SOULWISP_RANGER_LEGACY_SPAWN_EGG` preservan entidades/ítems viejos sin aparecer en creativo. `SKILL_CAPABILITY_INTEGRATION_TEST OK (443 assertions)`; sonda creativa: `workerEggPresent=true legacyEggHidden=true workerRegistry=true legacyRegistry=true`, `RESULT PASS`. Ver `WISP-WORKER-RENAME.md`; compilación OK; Minecraft del usuario cerrado antes de compilar.
**13:18 (18-dic) — Stiletto rechaza espada/TNT sin pasivo:** `SoulWispWorker.mobInteract` comprueba `hasStilettoPassive` y no acepta ni quita el item sin `WISP_STILETTO`; el gate de `tick` queda para un wisp que ya lo trajera. Sonda: `SWORD started=false swordRejected=true` → `STILETTO granted=true passiveBlocked=true swordAccepted=true` → `firstHurtFlying=1096 firstHurtGround=1182 flyingFirst=true`; `TNT consumed=true targetHurt=true`; `RESULT PASS`. `SKILL_CAPABILITY_INTEGRATION_TEST OK (443 assertions)`; compilación OK; Minecraft del usuario cerrado antes de compilar.
**13:38 (18-dic) — rechazo de espada/TNT sin Stiletto ya no mata al wisp:** el fallback de mano secundaria activaba el `OFF_HAND` de `SoulWisp.mobInteract` que mata al wisp. `SoulWispWorker.mobInteract` ahora devuelve acción consumida en rechazos de mano principal (sin cambiar la mano) y no llama a `super`/OFF_HAND. Sonda: `SWORD started=false swordRejected=true offHandSafe=true`; tras Stiletto `passiveBlocked=true swordAccepted=true`, `firstHurtFlying=1103 firstHurtGround=1185 flyingFirst=true`, `TNT consumed=true targetHurt=true`, `RESULT PASS`. `SKILL_CAPABILITY_INTEGRATION_TEST OK (443 assertions)`; compilación OK; Minecraft del usuario cerrado antes de compilar; sonda cerrada.
**14:05 (18-dic) — leñador: tronco inválido ya no bloquea árboles; Collector recoge del suelo:** `findTree` valida candidatos ordenados (radio 12) y salta componentes inválidos; antes solo el tronco más cercano. Con Wisp Collector, `tryCollectProfessionGroundItems` recoge ítems del oficio actual en 8 bloques (leñador: logs/saplings/leaves/stick/apple; minero: menas/materiales; granjero: semillas/cosecha; espada/TNT). Sonda `build/wisp-worker-lumberjack-lab-20261218`: `decoyKept=true treeChopped=true axeDamaged=true axeDurability=8`, `COLLECTOR ... dirtNotCollected=true`, `RESULT PASS`. Regresión contractual `RESULT PASS` (diamonds2 xp12 pickDamaged). `SKILL_CAPABILITY_INTEGRATION_TEST OK (443 assertions)`; compilación OK. Ver `WISP-WORKER-LUMBERJACK-COLLECTOR.md`.
**14:27 (18-dic) — prioridad de tarea y mano secundaria visible:** `SoulWispWorkerGoal` vuelve a prioridad 1 y `SoulWispFollowOwnerGoal` a 2 como respaldo; moverse no interrumpe la tarea, y solo al no haber tarea sigue al dueño (como el comportamiento previo a `2d0a352f`). `syncOffhandDisplay` copia la primera pila del inventario interno a la mano secundaria; se actualiza al recoger/gastar/entregar/cargar y `dropEquipment` limpia la copia. Sonda de leñador: `OFFHAND visible=minecraft:birch_log count=1`; `PRIORITY ... wispStillChopping=true`; `taskPriority=true`, `followedAfterTask=true distSqOwner=0`; `RESULT PASS`. `SKILL_CAPABILITY_INTEGRATION_TEST OK (443 assertions)`; compilación OK; Minecraft del usuario cerrado antes de compilar; sonda cerrada.
**14:40 (18-dic) — documentación consolidada del Worker Wisp:** `WORKER-WISP-CONTRACT.md` §13 reúne todas las reglas vigentes (prioridad/tick, interacción/rechazo, OFHAND visible, Collector suelo, entrega, árbol/espiral/granja/combate, Stiletto, rename/migración, plantas/Flora/creativo, evidencia) y se corrigieron contradicciones históricas (3→5 oficios, 430→443, cooldown 20, “sin recoger del suelo”, “nada en las manos”, abandono de minería). `MINION-BEHAVIOR-CONTRACT.md` documenta alias legacy, mano secundaria visual y prioridad Worker. Sin cambios de código.
**14:50 (18-dic) — Worker sin armadura:** tenía `iron_chestplate` en ArmorItems[2] por pickup vanilla (`CanPickUpLoot=1`, `SoulWisp.canPickUpLoot` exigía main hand). Fix base `SoulWisp`: `setCanPickUpLoot(false)`, override `canPickUpLoot=false`, ARMOR base 0.0, `enforceNoArmor()` en tick (vacía ranuras de armadura, devuelve stack al suelo, resetea base; limpia partidas viejas). Sonda `wisp-armor-lab-20261218`: `ARMOR armorValue=0 armorBase=0.0 chestSlotEmpty=true chestsOnGround=2 strippedReturned=true`, `RESULT PASS`. Regresión leñador PASS; gate 443; compilación OK; docs §13.9 y MINION-BEHAVIOR-CONTRACT.
**14:57 (18-dic) — árboles con tronco inferior cortado:** el guardado del usuario tenía los árboles cercanos flotando sobre aire (grass y62, hueco y63, logs desde y64); `looksLikeNaturalTree` exigía dirt directo y los rechazaba. `hasNaturalGroundBeneath` acepta con hojas y suelo natural a ≤4 bloques bajo el tronco más bajo; cabañas sobre piedra siguen rechazadas. Sonda leñador con árbol truncado: `truncatedTree=true treeChopped=true axeDamaged=true axeDurability=7`, `taskPriority=true`, `RESULT PASS`. Gate 443; compilación OK.
**15:12 (18-dic) — hojas bloqueantes, todos los troncos:** el log mostró `atascado yendo a (99,65,104)`; las hojas bloqueaban la ruta y `approach` limpiaba el árbol. Ahora `collectConnectedLogs` atraviesa hojas para incluir todos los troncos del mismo árbol (incluido lateral aislado por hojas), `findBlockingLeaf`/`tickBlockingLeaves` talan hojas bloqueantes, `tickTreeLogs` no descarta troncos bloqueados y `approach(...,false)` no abandona el árbol. Sonda leaf-encased (1500 ticks): `allLogsChopped=true leftoverLogs=0 sideLogChopped=true leavesCleared=true; taskPriority=true; followedAfterTask=true`, `RESULT PASS`. Gate 443; compilación OK.
**16:35 (18-dic) — solo hojas bloqueantes, no poda previa:** quitado el fallback de hojas adyacentes en `findBlockingLeaf`; solo se talan hojas en línea wisp/dueño→tronco (adyacentes radio2 solo si `approach` se atasca como último recurso). Resto de hojas se poda después de los troncos. Sonda 16 hojas: `leavesWhenLogsDone=7 leavesAfter=0 allLogsChopped=true leftoverLogs=0; followedAfterTask=true`; `RESULT PASS`. Gate 443; compilación OK.
**02:25 (19-dic) — Blooming Sanctuary: Flora dinámica, farmland y creativo:** `florasVigorPoints` se relee cada tick (se había desbloqueado Flora después de colocar los santuarios); `PlantPlacementPolicy` coloca sobre `farmland.above()` (Blooming/ManaBerry/ArcaneSeed); en creativo las skills de semilla no exigen/consumen semilla ni cooldown y el santuario no drena maná ni se rompe por maná0. Sonda `blooming-creative-lab-20261219` PASS: `wheatAgeBefore=0 wheatAgeAfter=14`, `manaBefore=0 manaAfter=0`, `sanctuariesAfter=2`, `seedCountAfterFirst=1 seedsAfterSecond=0`, `manaBerry.../arcaneSeedPlaced=true`. Gate 443; compilación OK.
**03:20 (19-dic) — documentación: regla general creativo y encargo de aura vertical ±2:** `PLANT-CREATIVE-CONTRACT.md` (todas las plantas sin maná/semillas/cooldown en creativo) y `BLOOMING-SANCTUARY-AURA-VERTICAL.md` (PENDIENTE OTRA IA: `applyBoneMealEffect` debe pasar de dy fijo -1 a dy∈[-2,+2] del santuario para desniveles; mismo radio/probabilidad/ticker; aceptación incluida). Enlaces en FLORAS §6.2/§7, PLANT-SOIL y WORKER §13.8. Sin cambios de código en este commit.
**23:28 — incidente de crash por compilación concurrente (RESUELTO):** el cliente del usuario estaba abierto mientras corrían `compileJava`/sondas; Gradle sustituyó las clases bajo su JVM y al pulsar una skill apareció `NoClassDefFoundError: SkillSoulMinerVine` (y `ForestryTreeClaims`/`HordeManager` al cerrar). No era un fallo de las plantas ni del save; el log confirma que los chunks se guardaron. Recompilado todo con `compileJava --rerun-tasks` (BUILD SUCCESSFUL; 664 clases; clases críticas presentes). Regla obligatoria para próximos turnos: comprobar que no hay `runClient`/`quickPlaySingleplayer`/ventana Minecraft del usuario antes de compilar o lanzar sondas; si está jugando, esperar. Crash reports conservados en `run/crash-reports/crash-2026-12-17_23.28.*`.

### 10.2 El oso desaparece al entrar al Nether y reaparece 2–3 s después (22:02)

El log de las 22:02 muestra la secuencia exacta:

```text
22:02:36.904  devuelto ADOPTADO ... soul_bear, dim minecraft:overworld pos (-609,70,-591)
22:02:36.907  traigo ... soul_bear ... (destino minecraft:the_nether)
22:02:38.997  devuelto ADOPTADO ... soul_bear, dim minecraft:overworld pos (-610,70,-590)
```

El oso cruzó, pero su chunk origen (x=-609, chunk distinto al de los wisps en x=-604/-605)
se descargó y al recargarse reapareció la copia vieja que seguía en el disco; por eso el oso
"desaparece y vuelve" y los wisps no. La copia origen se retiraba de memoria pero el chunk no
quedaba marcado como modificado, así que el guardado conservaba la entidad antigua.

Corregido: `markChunkUnsaved` marca el chunk de la entidad origen (y de cualquier copia duplicada
descartada) como `unsaved` tras `changeDimension`/`discard`, para que el guardado del chunk escriba
la desaparición de la copia vieja y no la resucite al recargar.

**Evidencia:** compilación normal OK; `SKILL_CAPABILITY_INTEGRATION_TEST: OK (416 assertions)`.

**19-dic 16:05 — consolidación de ramas:** merge fast-forward a la rama principal `feature/autonomous-village` y rama única de trabajo. Eliminadas las locales integradas `refactor/open-world-guards` y `docs/open-world-guards-redesign`; retiradas las remotas equivalentes. Detalle: `BRANCH-CONSOLIDATION-2026-12-19.md`. Sin cambios de código.
