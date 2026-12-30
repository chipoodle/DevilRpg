# Contrato de comportamiento de minions (pertenencia, viaje y persistencia)

Fecha base: 2026-12-15; **actualización runtime: 22-dic-2026**.
Rama operativa actual: `feature/autonomous-village`.
Rama histórica de la evidencia inicial: `refactor/open-world-guards`
Última evidencia: `build/openworld-minion-pretravel-all5-20261215.log`
(`CROSS_RESULT PASS`, `STOW_RESULT PASS`, `RESULT PASS` para lobo, oso y los tres wisps).

**Evidencia runtime adicional (22-dic-2026):** `build/blooming-vertical-lab-20261219/server-game/pending-result.txt` registra `MINION_RESTORE PASS` para Soul Wolf, Soul Bear, Wisp Health, Wisp Archer y Worker Wisp. Se restauraron UUID, propietario, listas de pertenencia e inventario Worker; `storedRemaining=0`. La prueba dedicada ejecutó el punto de entrada de producción `restoreStoredMinions` tras reconstruir la capability desde NBT.

Este documento es la referencia obligatoria antes de cambiar comportamiento de minions. Si un cambio
contradice una regla de aquí, primero se actualiza el contrato y se justifica en el PR/commit; no se
introduce una excepción silenciosa por especie.

**Worker Wisp (17-dic-2026):** el antiguo **Wisp Ranger** pasó a ser **Worker Wisp**. Su oficio,
inventario interno NBT, pasivo recolector, mano secundaria visible y entrega al oso están especificados en
[`WORKER-WISP-CONTRACT.md`](WORKER-WISP-CONTRACT.md) y [`WISP-WORKER-RENAME.md`](WISP-WORKER-RENAME.md).
La compatibilidad conserva `devilrpg:wisp_ranger` (`WISP_RANGER_LEGACY`) como alias del mismo Worker y
migra `SUMMON_WISP_RANGER` → `SUMMON_WISP_WORKER` en NBT de skills antes de deserializar. Este documento
sigue siendo la autoridad para pertenencia, viaje y persistencia de minions; si un cambio del Worker Wisp
toca NBT/equipo/viaje/restauración, aplican las mismas reglas y la matriz completa de minions.

**Interacción derecha común (28-dic-2026; handlers auditados 29-dic-2026):** todos los minions invocados que implementan `ITamableEntity` consumen el clic derecho sin efecto cuando no se usa un palo. El dueño los despawnea con un palo en cualquiera de las manos; el evento se intercepta tanto en `EntityInteract` como en `EntityInteractSpecific`. La ruta está en `CommonForgeInteractionEventSubscriber.onMinionEntityInteract` y `onMinionEntityInteractSpecific`; ambos delegan en `handleMinionRightClick`, que consulta `MinionInteractionPolicy.decide` antes de cancelar o despawnear en servidor. La única excepción al “no hacer nada” es Worker Wisp: `SoulWispWorker.canAcceptTool` valida AXES/PICKAXES/HOES y SWORDS/TNT con el pasivo Stiletto; el dueño puede entregarle una herramienta válida en la mano usada (o en `OFF_HAND` si `MAIN_HAND` está vacía). `SoulWispWorker.mobInteract` realiza el intercambio, devuelve la herramienta anterior y consume una unidad de la nueva (salvo creativo). Un palo siempre tiene prioridad y despide al minion. La mano vacía jamás despawnea un wisp ni devuelve una herramienta del Worker. `SoulWisp.mobInteract` y `SoulWolf.mobInteract` consumen la interacción sin acciones heredadas (y no implementan despawn por `OFF_HAND`). **Excepción de montura del oso (30-dic-2026, corregida):** el `SoulBear` del dueño con el pasivo `MountBear` desbloqueado (`getMountBearLevel() > 0`) conserva su interacción propia: clic derecho monta (`super.mobInteract` → `AbstractHorse.doPlayerRide` → `startRiding`) y uso secundario (shift) abre `MountablePetContainerMenu` (`openCustomInventoryScreen`); sin pasivo, el clic derecho se consume sin acción y no despawna. `MinionInteractionPolicy.decide(..., mountBearInteraction)` deja pasar el evento solo en ese caso (dueño + pasivo); el palo sigue teniendo prioridad y despide al minion. La regresión la introdujo `d10b9c41` al vaciar `SoulBear.mobInteract` y generalizar el consumo del clic derecho; ver `SOULBEAR-MOUNT-REGRESSION-FIX-2026-12-30.md`. Pruebas: `MinionInteractionPolicyTest` (15 casos) y `WerewolfBlockInteractionPolicyTest` (7 casos; ver política del refugio). Pruebas: `MinionInteractionPolicyTest` (15 casos) y `WerewolfBlockInteractionPolicyTest` (7 casos; ver política del refugio). **Validación de código (30-dic-2026):** `compileJava`, `compileTestJava`, `policyTest` y `lint` terminaron correctamente en la revisión publicada; `policyTest` incluye `MinionInteractionPolicyTest`. No se declara una nueva aceptación runtime de la interacción de minions en esta actualización.

**Regla de mano secundaria (18-dic):** en el Worker, `OFF_HAND` es una **copia visual** de la primera pila no vacía del inventario interno (`syncOffhandDisplay`), no la autoridad. Al viajar/guardar/recargar no debe duplicarse: el inventario NBT (`WispWorkerInventory`) manda; `readAdditionalSaveData` resincroniza la copia y `dropEquipment` la limpia antes de soltar equipo. No contar el ítem de la mano secundaria como inventario real ni añadirlo dos veces en pruebas de viaje/restauración.
**Excepción de prioridad en Worker:** a diferencia de los goals de seguimiento genéricos, el Worker tiene `WorkerGoal` en prioridad 1 (tarea/recogida/entrega) y `FollowOwnerGoal` en prioridad 2 como respaldo; solo `followOwnerWhileIdle` sigue al dueño cuando no hay tarea. No “arreglar” esto devolviendo el follow a prioridad 1 (rompería tala/cosecha/minería al mover el jugador). El detalle está en `WORKER-WISP-CONTRACT.md` §13.1
**Ningún wisp lleva armadura (18-dic):** `SoulWisp` fija `setCanPickUpLoot(false)` y
`canPickUpLoot()` devuelve `false`; el atributo `Attributes.ARMOR` base es **0.0** en los tres wisps. El
Worker ya no puede recoger armadura tirada por el pickup vanilla de mobs (era la causa del peto de hierro
con 6 de armadura: `CanPickUpLoot=1` solo en Worker porque `SoulWisp.canPickUpLoot()` exigía main hand).
`SoulWisp.tick()` ejecuta `enforceNoArmor()`: vacía HEAD/CHEST/LEGS/FEET, devuelve el stack al suelo en
servidor y repone ARMOR a 0; limpia partidas viejas con armadura equipada. Su Collector propio usa
`ItemEntity`/inventario interno y no depende de `canPickUpLoot`. Ver `WORKER-WISP-CONTRACT.md` §13.9.

## 1. Invariante principal

Para un minion persistente (lobo, oso, wisp de salud, wisp arquero, wisp worker):

> Si su UUID sigue en las listas de `PlayerMinionCapability` del jugador (que es lo que alimenta el icono
> de la parte superior izquierda), el minion debe conservar su pertenencia, sus stats/efectos y su NBT, y
> debe viajar con el jugador al cambiar de dimensión mientras siga existiendo.

La lista de `PlayerMinionCapability` es la **autoridad de pertenencia**. La pertenencia no se decide por
distancia, por `getOwner() != null` ni por estar en un chunk cargado. La distancia solo decide si el
cliente muestra o no el icono; no decide si el minion es del jugador.

Si un UUID de la lista ya no corresponde a ninguna entidad viva ni a una copia guardada, no se puede
teletransportar un minion inexistente: hay que limpiar el UUID (el `die()` lo hace). No se debe crear un
duplicado "por si acaso".

## 2. Piezas compartidas (no duplicar por especie)

| Pieza | Ruta | Responsabilidad |
|---|---|---|
| `ITamableEntity` | `src/main/java/com/chipoodle/devilrpg/entity/ITamableEntity.java` | Identidad de dueño (`getOwnerUUID`, `setOwnerUUID`), `tame`, `isTame`, `getOwner`, `resolveOwnerForRemoval` |
| `ISoulEntity` | `.../entity/ISoulEntity.java` | `despawnsWithoutOwner()`, `addToAiStep(ITamableEntity)` |
| `PlayerMinionCapabilityInterface` | `.../capability/player_minion/PlayerMinionCapabilityInterface.java` | Listas de UUID, captura/restauración, traer minions, limpiar copias |
| `PlayerMinionCapabilityImplementation` | `.../capability/player_minion/PlayerMinionCapabilityImplementation.java` | `allMinionIds`, `captureMinions`, `restoreStoredMinions`, `bringMinionsToPlayer`, `prepareAdoptedMinion`, `bringToPlayer` |
| `PlayerCapabilityForgeEventSubscriber` | `.../eventsubscriber/common/PlayerCapabilityForgeEventSubscriber.java` | Eventos de viaje, cambio de dimensión, tick periódico, entrada/salida, muerte y limpieza |
| Entidades | `.../entity/SoulWolf.java`, `SoulBear.java`, `SoulWisp.java` y subclases | Implementan la interfaz; solo añaden su lógica propia (vida, efectos, inventario/montaña) |

Todos los minions comparten estas reglas:

- `despawnsWithoutOwner()` devuelve `false`: no mueren porque el dueño esté desconectado o en otra
  dimensión. Solo mueren si el dueño existe y está muerto, o si los matan.
- Los persistentes (lobo, oso, wisps) también sobrescriben `requiresCustomPersistence() = true`:
  el despawn vanilla por lejanía no debe borrar a un minion que se quedó atrás. La persistencia no
  sustituye al seguimiento/teletransporte, solo evita perderlo.
- `getOwner()` es **local al nivel**. Con el dueño en otra dimensión o desconectado devuelve `null`.
- `resolveOwnerForRemoval()` busca al dueño por UUID en **todo el servidor** (`PlayerList`), no solo en
  el nivel actual. Se usa en `die()` para quitar el UUID de la lista.
- `ISoulEntity.addToAiStep` elimina al minion si nunca fue domesticado, si el dueño está muerto, o si
  falta el dueño y el minion es temporal. Un minion persistente con `isTame() == false` se considera
  "nunca domesticado" y se elimina: **perder `Tamed`/`Owner` en NBT es un bug real**.
- `onEntityLeaveLevelEvent` **no debe tocar los minions**: ese evento salta al morir, al desconectarse
  y al cambiar de dimensión; cada caso tiene su propio tratamiento. Borrar listas ahí fue un bug
  histórico (los minions no sobrevivían a salir/entrar).
- `die()` de cada especie usa `resolveOwnerForRemoval()` y quita el UUID de su lista. No usar
  `getOwner() != null` para decidir si se limpia la lista.

## 3. Ciclo de vida y persistencia

1. **Invocación:** `tame(owner)` + `updateLevel(owner)` + alta del UUID en la lista correspondiente.
2. **Tick:** `onPlayerTick` (cada `MINION_CAPTURE_INTERVAL_TICKS = 200`, 10 s) llama a
   `captureMinions(player, false)`. Es una copia de seguridad, no la única captura.
3. **Copia (`Stored_Minions`):** cada entrada guarda `Id`, `Dimension`, `Pos`, `Stowed` y `Data` (NBT
   completo con `saveWithoutId` + `id`). La copia periódica usa `Stowed=false`; la de desconexión
   (`removeFromWorld=true`) usa `Stowed=true` y saca la entidad del mundo sin matarla.
4. **Entrada al mundo:** `restoreStoredMinions` adopta minions vivos (carga el chunk de `Pos` si hace
   falta) o recrea los `Stowed=true`; después `bringMinionsToPlayer` trae los que sigan cargados.
5. **Muerte / limpieza:** `die()` quita el UUID de la lista; `clearStoredMinions` al morir el jugador;
   `limpiarMinionsHuerfanos` quita entidades de tus tipos tameadas a ti que ya no están en tus listas.
6. **Cambio de dimensión:** ver sección 4.
7. **Reaplicación:** `prepareAdoptedMinion` reaplica nivel, atributos, pasivos y efectos a la entidad
   adoptada/recreada. Debe conservar el déficit de vida (no curar artificialmente) y reaplicar los
   pasivos del dueño.

Regla de NBT para entidades con inventario/estado extra (oso): usar `addAdditionalSaveData` y
`readAdditionalSaveData` **reales**. Nunca un `CompoundTag` placeholder vacío o con claves inventadas:
si faltan `Tamed`/`Owner`, el oso se lee como no domesticado y `addToAiStep` lo elimina.

## 4. Viaje entre dimensiones — flujo obligatorio

No alcanza con `findLoadedAnywhere`: un minion en un chunk descargado no aparece por UUID. El viaje usa
tres etapas:

1. **Antes del viaje — `EntityTravelToDimensionEvent`**
   - Si el evento es de un `Player` servidor y no está cancelado:
   - Fuerza la carga de los chunks 3×3 alrededor del jugador en la dimensión origen.
   - Llama a `captureMinions(player, false)` **mientras el mundo origen todavía está cargado**.
   - Así cualquier minion de las listas/icono que esté cerca queda capturado con dimensión, posición y
     NBT aunque su chunk se hubiera descargado.
2. **Al cambiar de dimensión — `PlayerChangedDimensionEvent`**
   - Hace una captura inmediata extra (cinturón de seguridad; el mundo origen puede seguir cargado
     este instante).
   - En el siguiente tick del servidor ejecuta, en este orden:
     1. `restoreStoredMinions(player)`: carga el chunk guardado, adopta o recrea, reaplica stats.
     2. `bringMinionsToPlayer(player)`: mueve los minions ya cargados junto al jugador.
3. **Transferencia — `bringToPlayer`**
   - `entity.changeDimension(new DimensionTransition(destino, player, DO_NOTHING))`.
   - Si `changeDimension` devuelve una instancia nueva, se llama a `prepareAdoptedMinion` sobre la
     entidad transferida: **no** se asume que la instancia vieja conserva nivel/atributos/efectos.
   - Después `teleportTo(player.x, player.y, player.z)`.

Consecuencias que no se deben romper:

- No volver a dejar el cambio de dimensión solo con `bringMinionsToPlayer`: eso reintroduce el bug de
  los lobos en chunks descargados.
- No mover la captura previa al viaje a una etapa posterior al cambio: el chunk origen puede
  descargarse antes.
- No llamar a `getOwner()` para construir el inventario/estado de un minion en `updateLevel`; usar el
  `owner` parámetro (puede estar en otra dimensión). El único fallo real del oso era ese: usaba
  `(Player) getOwner()` para guardar su inventario.
- Al buscar/adoptar minions, ignorar entidades `isRemoved()`: tras `changeDimension` la entidad
  origen puede seguir un instante en el índice del nivel viejo. Si no se filtra, se adopta/guarda
  la copia del nivel origen y se duplican minions entre dimensiones. `bringToPlayer` descarta la
  entidad origen si sigue viva y limpia copias cargadas sobrantes del mismo UUID.
- Al retirar la entidad origen (o una copia duplicada), marcar su chunk como `unsaved`. Si no, el
  guardado del chunk puede conservar la copia vieja en disco y, al descargarse/recargarse ese chunk,
  el minion reaparece en la dimensión vieja (síntoma: “desaparece y vuelve a los 2–3 s”).
- **Sin self-follow dentro de `aiStep`:** mover la entidad desde su propio tick competía con
  `restoreStoredMinions`/`bringMinionsToPlayer` durante `PlayerChangedDimensionEvent` y podía
  devolverla a la dimensión vieja o duplicarla. El cruce de dimensión se hace solo en los eventos de
  dimensión/entrada (`EntityTravelToDimensionEvent`, `restoreStoredMinions`, `bringMinionsToPlayer`).
- **Rescate ligero:** `recallStrayMinions` (cada 20 ticks) solo mira entidades **ya cargadas**
  (`findLoadedAnywhere` con `getEntity` en los niveles, sin cargar chunks ni consultar
  `Stored_Minions`); si un minion cargado está en otra dimensión o a >24 bloques, lo trae/coloca y
  descarta copias cargadas del mismo UUID. Si estaba descargado, no se fuerza nada por tick; lo
  recuperan los eventos de dimensión. `findLoadedAnywhere` prefiere la copia del nivel actual. Los
  goals de seguimiento (lobo, wisp, oso con fallback) siguen siendo la primera línea; el Worker Wisp es
  la excepción de prioridad tarea→follow descrita arriba.
- **Timing de entrada/cambio de dimensión:** no restaurar minions dentro de `onPlayerJoinLevelEvent`
  (ese evento salta dentro de `ServerPlayer.changeDimension`, antes de que el jugador quede
  registrado en el chunk/tracking del nivel destino; los add-packets se pierden y el cliente solo
  conserva el icono). El login usa `PlayerLoggedInEvent`; el cambio de dimensión usa
  `PlayerChangedDimensionEvent` y difiere `restoreStoredMinions`/`bringMinionsToPlayer` 4 ticks reales
  con `MINION_TRANSFER_DUE` en `onPlayerTick` (no `TickTask`, ver abajo). La captura previa al viaje
  sigue en `EntityTravelToDimensionEvent`.
- **Ventana de transferencia (fix 00:12):** `server.tell(TickTask)` NO garantiza retraso:
  `MinecraftServer.shouldRun` ejecuta la tarea antes si `haveTime()`. El retraso real se lleva con
  `MINION_TRANSFER_DUE` (UUID -> `server.getTickCount()+4`) y se procesa en `onPlayerTick`. Mientras
  hay transferencia pendiente NO corren `recallStrayMinions` ni la captura periódica; al vencer se
  hace una sola restauración/traída. No reintentar `restoreStoredMinions` cada 10 s tras entrar:
  durante un viaje buscaba las copias viejas del nivel origen (`no encuentro ... dim=old`).
- **Chunks del nivel origen durante el viaje (fix 00:40):** al salir, los chunks del Overworld que
  contenían a los minions se descargaban antes del restore de +4 ticks y `resolveMinion` no los
  encontraba (`no encuentro ... dim=overworld`). `onPlayerTravelToDimension` mantiene con un ticket
  temporal `TicketType.PORTAL` (radio 2, `forceTicks=true`, no persistente) los chunks del jugador
  (3×3) y de los minions cargados; se liberan en el `finally` del restore de +4 ticks, en login y en
  logout. No cargar chunks por tick ni reintentar cada 10 s.
- **Re-sync de tracking al cliente (fix 01:31):** en un mundo real el cliente puede seguir cargando
  cuando se envían los add-packets del restore (+4 ticks) y descartarlos; el servidor tiene al
  minion, lo guarda en Overworld, pero el cliente solo muestra el icono. Tras el restore (y tras el
  login) se programa `resyncMinionTracking` a +20 y +50 ticks: para cada UUID de las listas en el
  nivel actual se hace `chunkSource.removeEntity` + `addEntity` (quita/añade al tracker, reenvía
  spawn+metadata). No carga chunks ni escanea dimensiones; no reemplaza al restore.
- **Aura del wisp de salud al entrar/viajar (fix 10:25):** el aura normal se aplica en
  `gameTime % 80 == 0` y dura 120 ticks; tras login o cambio de dimensión los aliados podían quedar
  sin `health_boost`/`regeneration` hasta el siguiente múltiplo de 80 (hueco visible de hasta 4 s).
  `restoreStoredMinions` y `bringMinionsToPlayer` llaman a
  `refreshHealthWispAuras`, que ejecuta `SoulWispHealth.refreshAuraNow()` una vez con todos los
  minions ya colocados. No cambia la cadencia normal ni los efectos/alcance del aura. El aura debe
  tolerar `getOwner() == null` (wisp cargado en el nivel origen durante la ventana de viaje): no
  aplicar a nadie en vez de lanzar NPE.
- **Refresco del aura y sync al cliente (fix 23:39):** no mutar el `MobEffectInstance` activo con
  `active.update(...)` antes de `entity.addEffect(...)`. Si se hace, `addEffect` ve que ya no hay
  cambio, devuelve `false` y no llama a `onEffectUpdated`; el cliente nunca recibe el refresco de
  duración y pierde regeneración/health_boost a los 120 ticks aunque el servidor siga curando.
  Dejar que `addEffect` haga la actualización y la sincronización; la sonda debe comprobar el aura
  en lobo, arquero, el propio wisp de salud y el jugador **después** de >120 ticks (8 s).
- **No refrescar el aura cada segundo (fix 23:50):** `recallStrayMinions` **no** debe llamar a
  `refreshHealthWispAuras`; eso reiniciaba la duración de `regeneration` a 120 ticks antes de que
  llegara a los múltiplos de 25/50 en que Minecraft cura (con amplificador 1: 100, 75, 50, 25):
  el icono seguía visible pero ni el jugador ni los minions ganaban salud. El refresco inmediato
  queda solo en login y cambio de dimensión (`restoreStoredMinions`/`bringMinionsToPlayer`); después
  manda la cadencia original de 80 ticks. La prueba debe dañar a todos y comprobar que la salud sube
  tras varios segundos.
- **Re-sync tras rescate real (fix 00:35):** los re-sync programados a +20/+50 ticks del viaje
  pueden haber pasado antes de que `recallStrayMinions` mueva a un wisp rezagado (2–4 s después del
  portal). Si el rescate movió (`movedAny`), llamar a `resyncMinionTracking(player)` al terminar
  para reenviar spawn/metadatos al cliente; si no movió nada, no tocar tracking. El oso podía
  quedar visible porque se rescató antes del re-sync; los wisps quedaban con icono y sin entidad.
- No añadir ramas `if (esLobo) ... else if (esOso) ...` en el viaje o en la persistencia. El viaje
  recorre `allMinionIds()`; cualquier excepción por especie debe ir en `prepareAdoptedMinion` o en la
  lógica propia de la entidad, nunca en la pertenencia.
- **Nunca olvidar un UUID porque “no aparece” en el nivel actual.** Antes `SkillSummonSoulBear` hacía
  `getTamableByUUID(key, player.level())` y, si el oso estaba en otro nivel o en un chunk descargado,
  lo borraba de la lista (`el oso mas viejo no aparece: lo olvido`); el oso seguía vivo y al cerrar
  se eliminaba como huérfano. Usar `findMinionAnywhere(player, id)` (todos los niveles cargados +
  copia guardada con carga de chunk); si aun así no aparece, conservar la lista y no invocar otro.
- El oso usa `TamablePetFollowOwnerGoal`: si el teletransporte de rescate falla (por tamaño/colisión),
  debe seguir intentando navegar y reintentar; su `teleportToOwner` amplía intentos y tiene fallback
  en la columna del dueño. No dejar el `if (lejos) teleport(); else navigation` sin else: un oso
  atorado se queda atrás para siempre.
- Al llegar de dimensión, **no** teletransportar al minion a la posición exacta del jugador: un oso
  grande puede quedar dentro del portal/obsidiana o con caída pendiente. `placeSafely` busca un hueco
  sin colisión alrededor (radio 3), evita portal/lava/fuego y hace `resetFallDistance()`.
- Los `die()` de minions no deben dejar mensajes engañosos desde el cliente: el aviso de dueño no
  localizable y la causa de muerte se registran en servidor.
- **Inventario del oso (decisión A):** el NBT de la entidad (chunk / `Stored_Minions` / `restoreFrom`)
  es la autoridad para inventario, montura/armadura, salud y efectos. `SoulBear.updateLevel` no debe
  leer/sobrescribir el inventario desde el capability si la entidad ya trae datos; `hasInventoryData`
  distingue un oso cargado de uno nuevo. El capability es **solo respaldo** (se sincroniza al cambiar
  el inventario y al morir, y se usa para un oso nuevo o para migrar un oso viejo sin `SoulBearItems`
  en la entidad); nunca pisa el inventario de una entidad que ya trae el suyo. No llamar a
  `removeAllEffects()` en `updateLevel`: los efectos del NBT se conservan y `prepareAdoptedMinion`
  reaplica pasivos y salud.
  `hasInventoryData` solo debe marcarse por `SoulBearItems` en el NBT (no por `MountBear/WarBear`), y
  `containerChanged` debe ignorar los cambios internos de `applyRidingGear` durante
  `updateLevel`/`readAdditionalSaveData` (`suppressInventorySync`); si no, un oso nuevo se marca como
  “con inventario” antes de leer el respaldo y nace vacío. Si la entidad no tiene ítems, intentar el
  respaldo del capability (migración); al morir no pisar con vacío un respaldo con ítems.
  Si el inventario aún no cabe al leer NBT, guardar los slots pendientes y aplicarlos tras
  `createInventory` (nivel de montura).

## 5. Diferencias permitidas por especie

La pertenencia y el viaje son iguales para todos. Solo se permite lógica propia en:

- `SoulWolf`: `updateLevelPreservingHealth`, atributos de lobo.
- `SoulBear`: inventario/cofre, montura/guerra (`MOUNT_BEAR`, `WAR_BEAR`); `updateLevel` debe usar el
  `owner` recibido en cualquier llamada a `setSoulBearInventory`.
- `SoulWisp`/subclases: efectos primario/secundario, aura/regeneración, `wispType`.

Al cambiar cualquiera de esas partes, hay que ejecutar la matriz de la sección 8; si el cambio afecta
al dueño, al NBT o a la lista, aplica también a lobo y wisps.

## 6. Si añades un minion o una lista nueva

No alcanza con crear la entidad y su skill. Revisa y actualiza, como mínimo:

1. Implementar `ITamableEntity` + `ISoulEntity` (o reutilizar una base existente) con:
   `getOwnerUUID`/`setOwnerUUID`, `tame`, `isTame`, `getOwner` con try/catch, `despawnsWithoutOwner() = false`,
   `die()` que use `resolveOwnerForRemoval()` y quite el UUID de la lista, `getEntity`.
2. Añadir la lista a `PlayerMinionCapabilityInterface` y a la implementación (serialización NBT,
   `*_MINIONS_KEY`, getter/setter, `remove*`, `removeAll*`).
3. Incluirla en `allMinionIds()`.
4. Incluirla en `limpiarMinionsHuerfanos(player)` (búsqueda por AABB de tus tipos y limpieza de
   huérfanos).
5. Incluirla en `prepareAdoptedMinion` (tipo concreto y `updateLevel` correcto) y en el switch de
   recreación de `restoreStoredMinions` / `EntityType` correspondiente.
6. Revisar `PlayerMinionPayload`/sincronización cliente si el icono o la UI deben reflejar la lista.
7. Añadir el tipo a la sonda de la sección 8 y actualizar este documento.

## 7. Pitfalls de pruebas (ya nos pasaron)

- **No usar `FakePlayer` como dueño para probar `getOwner()`:** no está en `PlayerList`, así que
  `getOwner()` devuelve `null` aunque `tame` haya funcionado. Para el viaje, cada minion debe ser
  incluido en las listas del jugador falso (mismo UUID); la persistencia y el cruce pueden probarse
  igual. No añadir el `FakePlayer` a `PlayerList` a la fuerza: la conexión no existe y el servidor
  revienta con NPE de `Connection.channel()`.
- **Oso con inventario placeholder:** si el fixture pone un `CompoundTag` inventado en
  `SoulBearInventory`, `readAdditionalSaveData` puede resetear `Tamed`/`Owner` y el oso se elimina en
  el siguiente tick. Deja que `SoulBear.updateLevel` cree el NBT con `addAdditionalSaveData`, o usa un
  NBT real.
- **`getEntity(uuid)` no ve una entidad recién añadida en el mismo tick:** la sonda debe esperar al
  menos un tick entre spawn y captura/verificación (fases 5/25/45/65).
- **Chunk sin tickear:** una entidad añadida en una dimensión sin jugador real puede no aparecer en
  `getEntity`/`getEntitiesOfClass` aunque `addFreshEntity` haya devuelto `true`. En la sonda se fuerza
  el chunk con `setChunkForced` y se mantiene al jugador falso en el nivel; para el cruce real se usan
  Overworld para los minions y un jugador falso en Nether con las mismas listas.
- **Entidades de corridas anteriores:** usar un GameDir/save de laboratorio limpio por corrida o
  aceptar que `limpiarMinionsHuerfanos` limpie los UUID viejos; no interpretar eso como fallo del
  cruce actual.
- **Mundo del usuario:** nunca usar `run/saves/New World` ni el mundo de la partida para pruebas; usar
  copias/GameDir aislado bajo `build/`.

## 8. Checklist mínima para cambios de minions

Antes de commitear un cambio de comportamiento de minions:

- [ ] ¿La pertenencia sigue siendo la lista de `PlayerMinionCapability`? ¿No se usa distancia,
  `getOwner() != null` ni chunk cargado para decidir pertenencia?
- [ ] ¿`getOwner()` aparece en algún `updateLevel`/adopción/inventario donde el dueño pueda estar en
  otra dimensión? Debe usarse el `owner` parámetro.
- [ ] ¿`die()` y la limpieza usan `resolveOwnerForRemoval()` y quitan el UUID de la lista?
- [ ] ¿`despawnsWithoutOwner()` sigue en `false` para persistentes y `Tamed`/`Owner` sobreviven al
  NBT?
- [ ] ¿El viaje mantiene `EntityTravelToDimensionEvent` → captura previa + carga 3×3 →
  `restoreStoredMinions` → `bringMinionsToPlayer` → `prepareAdoptedMinion` tras `changeDimension`,
  ignorando `isRemoved()` y limpiando copias viejas?
- [ ] ¿Añadir un minion nuevo actualizó lista, `allMinionIds`, huérfanos, `prepareAdoptedMinion`,
  recreación y sincronización cliente?
- [ ] ¿La sonda cubre **todos** los tipos afectados (lobo, oso, wisp salud, arquero, worker), con
  stats/efectos comparados antes/después y guardado/recarga?
- [ ] ¿La sonda usa el evento previo al viaje, no una captura manual, y un save limpio?
- [ ] ¿Los minions que el jugador invocó en el nivel actual se crearon con `create(level)` de ese
  mismo nivel? Una entidad creada en Nether y añadida al Overworld guarda `Dimension=the_nether` y
  falsea toda la prueba (nos pasó en la sonda).
- [ ] ¿El test de invocación/oso comprueba que un oso en otro nivel/carga no se olvida de la lista y
  que `requiresCustomPersistence=true`?
- [ ] ¿Se ejecutó `skillCapabilityTest` y la compilación normal, y quedaron 0 `*Probe*.class` en
  `build/classes/java/main`?

Comandos de referencia (JAVA_HOME `C:\jdk-21`):

```powershell
./gradlew.bat -Pa2nDiagnostics=true compileJava skillCapabilityTest
./gradlew.bat compileJava

# Sonda de viaje de minions (GameDir aislado; init script y probe viven en build/, no se versionan)
./gradlew.bat -I build/openworld-minion-dim-lab-20261215-init.gradle runServer
```

Resultado esperado de la sonda actual:

```text
CROSS_RESULT PASS
STOW_RESULT PASS
RESULT PASS
```

Para el caso del oso, la sonda ampliada debe reportar además:

```text
FIND_ACROSS_LEVELS bear=minecraft:overworld
BEAR_PERSISTENCE requiresCustomPersistence=true
```

Evidencia de referencia: `build/openworld-minion-pretravel-all5-20261215.log` y
`build/openworld-minion-dim-lab-20261215/minion-dim-result.txt`.

## 9. Historial de fallos que motivaron estas reglas

- **Lobos no viajaban al Nether (el wisp sí):** `onPlayerChangedDimension` solo llamaba a
  `bringMinionsToPlayer`, que usa `findLoadedAnywhere`; un lobo en un chunk descargado no se
  encontraba. Solución: captura previa al viaje + `restoreStoredMinions` antes de
  `bringMinionsToPlayer`.
- **Stats/efectos perdidos al cruzar:** `changeDimension` puede devolver una instancia nueva; reaplicar
  `prepareAdoptedMinion` después de `changeDimension`.
- **Oso con NPE al actualizar con dueño en otra dimensión:** `SoulBear.updateLevel` usaba
  `(Player) getOwner()`; ahora usa `owner`.
- **Falso fallo del oso en sonda:** inventario placeholder sin `Tamed`/`Owner`; no era diferencia de
  pertenencia. El oso comparte `ITamableEntity`/`ISoulEntity` con lobo y wisps.
- **Regla de no tocar minions en `EntityLeaveLevelEvent`:** ya estaba documentada en el código; se
  mantiene para no reintroducir la pérdida de minions al salir/entrar.
- **Oso olvidado al invocar de nuevo (20:06:41 del log del usuario):** `SkillSummonSoulBear` buscaba
  solo en `player.level()`, borraba el UUID del oso que estaba en otro nivel/chunk y luego
  `limpiarMinionsHuerfanos` lo mataba. Ahora usa `findMinionAnywhere`, no lo olvida y no invoca otro
  si no lo localiza.
- **Oso atorado que se queda atrás:** `TamablePetFollowOwnerGoal` solo hacía 10 intentos de
  teletransporte y, si fallaban, no navegaba; además faltaba `requiresCustomPersistence`. Ahora hay
  32 intentos + fallback en la columna del dueño + navegación de respaldo + persistencia.
- **Copias viejas tras `changeDimension`:** filtro `isRemoved()` en búsqueda/adopción, descarte de
  la entidad origen y limpieza de copias cargadas del mismo UUID.
- **Inventario del oso perdido al adoptar (A):** el capability viejo pisaba el NBT de la entidad y
  `updateLevel` llamaba a `removeAllEffects()`. Ahora el NBT de la entidad es la autoridad; el
  capability solo se sincroniza al morir; los slots que no caben al leer se aplican tras redimensionar.
- **Oso nuevo tras morir nacía vacío (regresión de A):** `setMountBear/applyRidingGear` disparaban
  `containerChanged`, que marcaba `hasInventoryData=true` antes de leer el respaldo; además un oso
  viejo con ítems solo en el capability se consideraba “con inventario” por `MountBear/WarBear`.
  Ahora solo `SoulBearItems` marca inventario, se suprime la sincronización durante carga/updateLevel,
  se migra el respaldo si la entidad está vacía y al morir se preserva un respaldo con ítems.

Commits relacionados: `348e8758` (bring stored + reaplicar stats/efectos + owner del oso),
`73a9d4fd` (captura previa al viaje/contrato icono), `cc857865` y `6310d55d` (evidencia y
documentación).
