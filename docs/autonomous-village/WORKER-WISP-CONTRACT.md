# Worker Wisp — contrato y guía de extensión

**Estado:** implementado y verificado el 17-dic-2026 (rama `refactor/open-world-guards`, commits `0f05c9d9` y posteriores).
**Alcance:** el antiguo **Worker Wisp** pasó a ser **Worker Wisp**. El nombre visible cambió; el ID interno de la
entidad (`devilrpg:wisp_worker`), la clase `SoulWispWorker` y la skill `SUMMON_WISP_WORKER` se conservaron para no
romper entidades ya invocadas ni el registro de la skill.

## 1. Regla de guardado — leer antes de tocar skills

El guardado de skills **sigue siendo el formato actual** (`HashMap<SkillEnum,...>` serializado con Java en
`PlayerSkillCapabilityImplementation`). **No se introdujo un formato nuevo ni migración versionada.**

Los pasivos antiguos `WISP_LOG_COLLECTOR` y `WISP_SEED_COLLECTOR` se fusionaron en
`WISP_COLLECTOR` (“Wisp Collector”, 1 rango, coste 0). Los dos IDs viejos se **eliminaron del enum**
`SkillEnum`, y el nodo JSON viejo se reemplazó por `summoning:wispcollector`.

Consecuencia deliberada y aceptada por el usuario: **una partida vieja que contenga `WISP_SEED_COLLECTOR` o
`WISP_LOG_COLLECTOR` puede fallar al cargar la capability de skills**
(`InvalidObjectException: enum constant ... does not exist`). El usuario autorizó borrar la partida actual si
queda corrupta. No volver a añadir una migración o formato nuevo sin pedirlo; si se reintroduce compatibilidad,
hacerla como decisión explícita y no como parche escondido.

Los tests del árbol están ajustados al árbol fusionado: **36 nodos = 33 skills + 3 raíces**, 33 skills reales,
14 pasivas reales + EMPTY, 19 activas.

## 2. Clases y archivos relevantes

| Archivo | Responsabilidad |
|---|---|
| `src/main/java/com/chipoodle/devilrpg/entity/WispWorkerProfession.java` | Enum `NONE/LUMBERJACK/MINER/FARMER`; `fromTool` usa las tags `ItemTags.AXES/PICKAXES/HOES`. |
| `src/main/java/com/chipoodle/devilrpg/entity/SoulWispWorker.java` | Entidad; `getProfession()`; inventario interno de 9 slots y cuotas de saplings con NBT; intercambio de herramientas en `mobInteract`. |
| `src/main/java/com/chipoodle/devilrpg/entity/goal/SoulWispWorkerGoal.java` | Único goal de trabajo: despacha los tres oficios, colecciona y entrega. Antiguos `SoulWispChopLogsGoal`, `SoulWispPlantSaplingsGoal`, `SoulWispGatherLogItemsGoal` y `SoulWispHarvestGrassGoal` fueron borrados. |
| `src/main/java/com/chipoodle/devilrpg/entity/SoulBear.java` | `getWorkerStorage()` expone el `SimpleContainer` real del oso para la entrega (antes el wisp no podía acceder a él). |
| `src/main/java/com/chipoodle/devilrpg/skillsystem/skillinstance/MinionPassiveAttributes.java` | Ya no añade goals de recolector al spawn; `WISP_COLLECTOR` se consulta dinámicamente en `SoulWispWorkerGoal`. |
| `src/main/java/com/chipoodle/devilrpg/util/SkillEnum.java` y `src/main/resources/assets/devilrpg/skills/root_complete.json` | Skill `WISP_COLLECTOR` / nodo `summoning:wispcollector`; título “Worker Wisp”. |

Los goals se registran solo en `SoulWispWorker.registerGoals()`:
prioridad 0 `PanicGoal`, **1 `SoulWispWorkerGoal`**, **2 `SoulWispFollowOwnerGoal(16,12,true)` como
respaldo**, 4 `FloatGoal`, target 3 `HurtByTargetGoal`. El `WorkerGoal` manda: moverse no interrumpe
la tala/planta/cosecha/combate; cuando no tiene tarea, su `followOwnerWhileIdle` sigue al dueño. El
wisp conserva `requiresCustomPersistence() == true`.

## 3. Herramientas y estado inactivo

- **Mano principal manda.** `WispWorkerProfession.fromTool` acepta cualquier item de `ItemTags.AXES`,
  `PICKAXES`, `HOES` o `SWORDS`, además de `Items.TNT` (los tres últimos: oficios `SWORD` y `TNT`, ver
  `WORKER-WISP-SPIRAL-COMBAT-CONTRACT.md`).
- **Mano vacía:** `mobInteract` devuelve la herramienta actual al jugador (si el inventario del jugador está
  lleno, la suelta en el suelo).
- **Dar herramienta:** si el wisp ya tenía una, la devuelve al inventario del jugador o la suelta; guarda una
  copia de stack de tamaño 1 (durabilidad/NBT/encantamientos intactos); shrinks la mano del jugador salvo
  creativo.
- **Sin herramienta:** `SoulWispWorkerGoal` sigue activo pero entra en modo pasivo: no trabaja, no recoge,
  no compra semillas; se acerca al dueño con `followOwnerWhileIdle` (a ≤2 bloques del centro de su bloque,
  aun estando a menos de 16) y mantiene `PanicGoal`/`HurtByTargetGoal` como antes.
- **Cambio de herramienta:** al cambiar de profesión se limpian estado de árbol/mina en curso; el inventario
  interno y las cuotas de saplings se conservan.
- **Romper el árbol** no requiere herramienta en vanilla pero el goal solo chopará si hay hacha; sin hacha no
  se rompe nada.

## 4. Inventario interno y persistencia

`SoulWispWorker` tiene `NonNullList<ItemStack>` de **9 slots** (`WispWorkerInventory` en NBT) y mapas
`WispSaplingQuota` / `WispSaplingQuotaSince`. Nada de esto se guarda en las manos: **la mano principal es solo
la herramienta y nunca se sobrescribe con saplings/semillas** (el bug viejo de los goals anteriores, que
podían escribir saplings en MAIN_HAND y perder el hacha, queda eliminado).

Helpers: `storeWorkerItem`, `countWorkerItem`, `takeWorkerItem`, `findWorkerItem`, `addSaplingQuota`,
`getSaplingQuota`, `consumeSaplingQuota`, `releaseExpiredSaplingQuota`. El inventario se serializa en
`addAdditionalSaveData`/`readAdditionalSaveData` con `ItemStack.save/parse` y `registryAccess()`; las cuotas
con IDs de item y `Since` (gameTime). Debe conservarse a través de guardar/recargar y viaje de dimensión; si se
añaden campos nuevos de estado de trabajo (árbol/mina en curso), persistirlos aquí y probar la matriz de
minions si afectan viaje/restauración.

## 5. Pasivo Wisp Collector y entrega

`WISP_COLLECTOR` se lee del dueño con `IGenericCapability.getUnwrappedPlayerCapability(...,
PlayerSkillCapability.INSTANCE)`. Solo se activa si el dueño tiene ≥1 rango. No se añaden goals al comprar el
pasivo: si el jugador lo compra con el wisp ya invocado, empieza a funcionar en el siguiente tick.

Reglas:

- **Drops propios + recogida del suelo por oficio (18-dic):** con Wisp Collector activo también recoge
  `ItemEntity` dentro de 8 bloques del wisp que correspondan al oficio actual: troncos, saplings, hojas,
  palos y manzanas (leñador); menas, materiales crudos y bloques minables (minero); semillas y cosecha
  (granjero); espadas (espada) o TNT. Ignora ítems de otros oficios (p. ej. tierra para un leñador).
  Los drops que rompe el wisp se siguen capturando antes de romper, como siempre.
- Se guardan en el inventario interno. **Los recursos de plantación (semillas y saplings) se reservan**; los
  saplings reservados por cuota no se entregan.
- **Mano secundaria visible:** el inventario interno de 9 slots es la autoridad, pero la primera pila
  no vacía se copia a la mano secundaria (`syncOffhandDisplay`) para que el jugador vea lo que lleva;
  se sincroniza al guardar/recoger/entregar/gastar y se limpia antes de soltar equipo al morir para no
  duplicar ítems.
- **Semillas:** se usan para replantar y ampliar huecos. Nunca se entregan como una pila normal: mientras haya
  productos no-semilla, esos se entregan primero. Solo si el inventario está lleno de semillas se entrega el
  excedente de una pila, **conservando siempre 1 semilla** para poder plantar/replantar. Los saplings
  reservados por una cuota pendiente **no se entregan ni con el inventario lleno**; el exceso de saplings se
  entrega cuando no hay cuota pendiente.
- **Orden de entrega:** jugador → **Soul Bear del mismo dueño** → suelo.
  - Jugador: slots 0..35 de `owner.getInventory()` (inserción manual con stacks parciales).
  - Oso: solo si `getMountStorageCapacity() > 0` (pasivo **Riding Bear** / `MOUNT_BEAR`); 1 punto = 7 slots,
    2 puntos = 15. Los slots reales del oso son `1..capacity` (índice 0 = montura). Se buscan los Soul Bear
    del dueño en `getSoulBearMinions()` por todos los niveles cargados, vivos, domados y del mismo UUID;
    se elige el más cercano al dueño. Se llama `containerChanged` para mantener el NBT/respaldo.
  - Si ambos están llenos (o no hay oso con almacenamiento): **el sobrante cae al suelo** en la posición del
    wisp (`Block.popResource`), nunca se borra.
- **Sin pasivo:** el wisp no recoge productos para entregar; los recursos de plantación mínimos se conservan
  para poder replantar/plantar; el resto de drops cae al suelo en el bloque roto o donde se cosechó.
- Los sobrantes parciales se manejan por conteo real: `insertInto` devuelve el resto; nunca se duplica ni se
  pierde el resto (cualquier cambio en la entrega debe conservar esta propiedad).

## 6. Hacha — leñador

- Detecta un **árbol conectado natural** dentro de **radio 12** del dueño: prueba los troncos candidatos
  ordenados por cercanía y **salta los componentes inválidos** (un tocón o tronco colocado cerca ya no bloquea
  los árboles válidos que haya detrás). Componente conectado 6-direccional de troncos del mismo `Block`,
  máximo 128 troncos; exige al menos una base sobre `BlockTags.DIRT`, `MUD` o `MOSS_BLOCK` y hojas
  (`BlockTags.LEAVES`) cerca. Esto evita talar una cabaña de troncos del jugador y evita talar un tronco
  suelto. El componente se cuenta como **un árbol**. (Solo búsqueda; el límite de seguridad de trabajo sigue
  siendo 12 bloques euclidianos.)
- Mapeo de especie a sapling real: roble, abedul, abeto, jungla, acacia, roble oscuro, cerezo y mangle
  (incluye troncos pelados y wood). Si no hay sapling real asociado (p. ej. tallos carmesí), no se tala.
- Tala los troncos con el hacha real (`Block.getDrops` con tool + `destroyBlock(false)`; durabilidad con
  `ItemStack.hurtAndBreak(1, wisp, MAINHAND)`), poda hasta 96 hojas del árbol (`treeLeaves`). Los drops se
  colocan en inventario/entrega.
- **Animación de tala restaurada (18:47):** el wisp vuelve a llamar `setChopping(true)` mientras tala (lo lee
  `SoulWispModel` para la pose de cuerpo/brazos) y `level.destroyBlockProgress(wisp.getId(), pos, 0..9)` para
  el crack del bloque; al terminar o cambiar de objetivo `clearChopAnimation` envía `-1` y apaga la pose. El
  radio de interacción es `INTERACT_DISTANCE_SQ = 2.6` (≈1.6 bloques del centro del bloque, el mismo umbral del
  leñador original); si la inercia lo saca un tick, la animación se pausa sin perder el progreso.
- Al quedar **todos** los troncos del componente, se registra una cuota: **2 saplings reales por árbol**;
  **roble oscuro: 4** (excepción 2×2). La cuota se añade en `markTreeFelledIfNeeded` (también cuando el último
  tronco se rompe en `tickTreeLogs`; no esperar a que se vacíe `treeLeaves`).
- Plantación:
  - Normal: usa 1 sapling por acción, consume 1 de cuota, hasta agotar la cuota (2 por árbol).
  - Roble oscuro: no planta nada hasta que hay **4 saplings en total** en el inventario (puede estar repartido
    en varios stacks); consume 4 de una vez y coloca los 4 en un cuadrado 2×2 (base, east, south, south-east)
    con `canSurvive` en cada celda y aire encima.
  - Coloca donde `saplingState.canSurvive(level, pos)` en radio 10 del dueño; no respeta el viejo
    `MIN_DISTANCE_BETWEEN_SAPLINGS=3` (se eliminó para permitir la cuota).
- **Cuota parcial de roble oscuro:** `releaseExpiredSaplingQuota(level.getGameTime(), 72_000)` libera cuotas con
  `Since` de más de **72,000 ticks = 3 días de Minecraft**; a partir de ahí los saplings ya no están reservados
  y el recolector puede entregarlos. Los saplings parciales nunca se plantan solos.
- No se planta si `quota < needed` o no hay total de saplings suficientes. No se crean saplings de la nada.

## 7. Pico — minero

- Radio de trabajo 8 alrededor del dueño; **nunca se trabaja a más de 12 bloques euclidianos del dueño**
  (`MAX_WORK_DISTANCE_SQ = 12²`), y no se baja de `owner.y - 12`. El goal de seguimiento empieza a los 16
  bloques y teletransporta a los 32; el margen de 12 evita que el wisp abandone la mina o se teletransporte a
  mitad del túnel. `requiresCustomPersistence()` evita despawn vanilla. Si el dueño se aleja, el goal deja de
  trabajar y el wisp lo sigue.
- **Minado en espiral (18-dic):** desde esta fecha cava una **escalera en espiral 3×3** (columna central
  intacta, anillo de 8 bloques, un escalón por bloque y cabecera de 2 de alto) en vez del pozo recto 1×1.
  El jugador puede bajar caminando un bloque por escalón sin caer al vacío. Cada bloque se rompe con el loot
  real de la herramienta (`breakBlock`/`Block.getDrops`) y **todos** los drops se recogen/entregan (la piedra
  suelta cobblestone; ya no se destruye silenciosamente). No se excava hacia menas fuera del recorrido: las
  menas que aparecen en los escalones/cabeceras se rompen con su drop y XP. Detalle completo, geometría,
  límites y evidencia en `WORKER-WISP-SPIRAL-COMBAT-CONTRACT.md`.
- **Descenso activo y recuperación:** tras romper un escalón, `descendInto` mueve al wisp dentro de la celda
  recién excavada (dentro de 8 bloques del bloque); así no depende del pathfinding para avanzar por la
  escalera. Si el wisp no llega a un objetivo en 100 ticks, `approach` devuelve al wisp a un hueco libre
  junto al dueño, descarta el objetivo 100 ticks y limpia el estado del pozo/árbol; al cambiar de oficio
  también se le recoloca junto al dueño.
- **Mena:** `BlockTags.COAL/IRON/GOLD/DIAMOND/REDSTONE/LAPIS/EMERALD/COPPER_ORES`, `NETHER_QUARTZ_ORE`,
  `NETHER_GOLD_ORE`, `ANCIENT_DEBRIS`. Solo si `tool.isCorrectToolForDrops(state)`; si la mena exige mejor
  pico, no se rompe y se reinicia el pozo. No incluye menas de mods sin añadir su tag/excepción aquí.
- **Drops y encantamientos:** `Block.getDrops(state, serverLevel, pos, be, wisp, tool)` → Fortuna/Toque de
  Seda/Eficiencia se respetan; `ItemStack.hurtAndBreak(1, wisp, MAINHAND)` consume durabilidad. La XP se
  calcula con `state.getBlock().getExpDrop(state, level, pos, be, wisp, tool)` y se entrega con
  `owner.giveExperiencePoints(exp)`. (El hierro puede soltar 0 XP: es vanilla, no es fallo.)
- La piedra/deepslate/tierra cavada **sí entra al recolector** ahora: todos los bloques usan `Block.getDrops`
  y `collectDrops` (con Wisp Collector se entregan; sin él caen al suelo). La tierra con pico no suelta drop,
  igual que vanilla. No se rompen bloques de jugador a propósito (solo naturales por lista segura), aunque
  Minecraft no distingue un bloque natural de uno colocado del mismo tipo.

## 8. Azada — granjero

- Radio 8 del dueño. Escanea cultivos maduros, luego intenta sembrar, luego conversión de tierra, luego obtener
  semillas del suelo/cofres. Lleva `cooldown` de 6–8 ticks entre acciones para no barrer el mundo cada tick.
- **Objetivos y atascos (fix 18:30):** `findPlantSpot`, `findSaplingSpot`, `findMatureCrop` y
  `tryConvertFertile` eligen el objetivo **más cercano** al wisp entre los válidos (antes devolvían el primero en
  orden de escaneo, que podía estar al otro lado de agua o ser inalcanzable). `approach` controla la navegación:
  a los 100 ticks sin llegar, marca el objetivo como bloqueado 100 ticks, devuelve al wisp junto al dueño y
  permite probar otro objetivo; los finders ignoran los bloqueados. Esto evita que `tryPlantSeed` quede
  reintentando eternamente un hueco imposible y deje de convertir/plantar el resto de la tierra.
- **Cultivos maduros incluidos** y cómo se reponen:
  - `CropBlock` genéricos: trigo (AGE 7), zanahoria (7), patata (7), remolacha (3). Replanta con
    `WHEAT_SEEDS`, `CARROT`, `POTATO`, `BEETROOT_SEEDS` usando el `BlockItem` del seed.
  - **Torchflower:** bloque `TORCHFLOWER_CROP`, property `AGE_1`; su `getMaxAge()` vanilla devuelve 2 aunque
    el property solo llega a 1, por lo que `isMaxAge()` nunca sería true. Se considera maduro con `age == 1`
    (caso especial en `isMatureHarvestable`). Replanta con `TORCHFLOWER_SEEDS`.
  - **Pitcher:** bloque `PITCHER_CROP` (no es `CropBlock`): se considera maduro si `HALF == LOWER` y
    `AGE >= 4`; rompe también la mitad superior; replanta la mitad inferior y la superior con `PITCHER_POD`.
  - **Cacao:** `COCOA` con `AGE >= 2`; replanta `state.setValue(AGE, 0)` en el mismo tronco de jungla.
  - **Nether wart:** `NETHER_WART` con `AGE >= 3`; replanta `Blocks.NETHER_WART` con una verruga.
  - **Sweet berry:** `SWEET_BERRY_BUSH` con `AGE >= 3`; no rompe la planta: la pasa a `AGE=1` y suelta
    `2 + random(2)` sweet berries (mismo comportamiento vanilla); no consume semilla para “replantar”.
  - **Sandía/calabaza:** busca bloques `MELON`/`PUMPKIN`; los rompe con drops y **no rompe el tallo** (el tallo
    debe existir; se conserva). No rompe tallos inmaduros.
  - Cada cosecha exige semilla para reponer cuando corresponde (trigo/remolacha comprueban stock antes;
    zanahoria/patata/cacao/nether wart/torchflower/pitcher tienen drops garantizados). Si no hay semilla, no se
    rompe el cultivo (salvo el caso de trigo/remolacha con drops potenciales; el código actual permite
    cosechar y solo replanta si consigue semilla).
- **Semillas:** sets incluyen trigo, remolacha, zanahoria, patata, sandía, calabaza, cacao, nether wart,
  torchflower y pitcher, más sweet berries. Fuentes:
  1. La propia cosecha (se guarda en inventario; se reserva para replantar).
  2. Ítems `ItemEntity` de semilla dentro de radio 8 del wisp (el jugador puede arrojarlas cerca).
  3. Cofres/barriles de almacenamiento dentro de radio 12 del dueño: `ChestBlockEntity`/`BarrelBlockEntity`;
     **se excluyen** si `instanceof RandomizableContainerBlockEntity` y `getLootTable() != null` (cofres con
     loot generado). Importante: no llamar `getItem`/`setItem` en un contenedor con loot durante pruebas porque
     `RandomizableContainerBlockEntity` desempaqueta el loot y borra la marca; la prueba comprueba
     `getLootTable() != null` sin abrirlo.
  4. Semillas sobrantes se usan también para ampliar la plantación en huecos válidos; si no hay tierra
     disponible quedan en stock. Si el inventario se llena, el excedente de una pila de semillas se entrega
     dejando 1 semilla (nunca se arriesga la última semilla de una especie).
- **Siembra en hueco:** `placementForSeed` acepta únicamente los bloques soportados y condiciones vanilla:
  cultivos/stems/torchflower/pitcher sobre **farmland hidratado** (`MOISTURE > 0`) con aire encima; cocoa sobre
  tronco de jungla con `FACING` hacia el tronco; nether wart sobre soul sand; sweet berry sobre suelo válido.
  Pitcher exige dos bloques de aire. No se planta en tierra seca.
- **Conversión de tierra (regla del usuario):**
  - “Fértil” = `Blocks.FARMLAND` con `FarmBlock.MOISTURE > 0`; “infertil” = farmland `MOISTURE == 0` o suelo
    labrable con azada vanilla: `DIRT`, `GRASS_BLOCK`, `DIRT_PATH`, `COARSE_DIRT`, `ROOTED_DIRT` (siempre con
    aire encima).
  - Un bloque se convierte si tiene **al menos dos vecinos fértiles ortogonales** (las 6 caras: arriba/abajo/
    norte/sur/este/oeste; **las diagonales NO cuentan**) **o** al menos un vecino fértil horizontal (expansión
    de la parcela; añadido 20:22 para el hueco de tierra junto a los cultivos) y **hay agua** en el área vanilla
    de 4 bloques horizontales (mismo y o nivel +1, `FluidTags.WATER`). Ejemplo: centro en (0,64,0); no cuentan
    (1,64,1) ni (1,65,1); sí cuentan los seis `pos.relative(direction)`.
  - Solo se convierten bloques que puedan alojar un cultivo: **deben tener aire encima**. No se convierten
    bloques enterrados ni tapados por otra farmland (el patrón “fértil arriba / infertil en medio” no se
    convierte si el centro queda tapado). Un centro con fértil abajo/laterales y aire arriba sí es válido.
  - Si era `FARMLAND` seco se pone `MOISTURE=7`; si era suelo labrable se reemplaza por `FarmBlock` con
    `MOISTURE=7`. Se exige agua (hidratación) para convertir; no se tilla tierra sin agua.
  - La política está compartida en `FarmlandFertilityPolicy` y también la usa Flora's Vigor
    (`FLORAS-VIGOR-CONTRACT.md`). El Worker usa `allowUnderCrop=false` (solo bloques plantables); Flora's
    Vigor usa `true` para hidratar farmland seco que ya tiene cultivo.
- **No recolección manual:** los bloques de cultivo no se cosechan a mano; el único camino es la azada del
  wisp.

## 9. Reglas de balance y límites actuales

### Ritmo uniforme y distancia de trabajo (20:36)

`WORK_ACTION_TICKS = 20` (1 segundo) para **todos** los oficios: tronco, hoja, roca/mena del pico, cosecha,
sembrar semilla/sapling y convertir tierra. Antes había tiempos distintos (tronco 11, hoja 3, pico 4–6...);
ahora no hay aceleraciones por oficio. La animación de tala dura exactamente 20 ticks por bloque.

`INTERACT_DISTANCE_SQ = 2.6` (distancia euclidiana ≤ ~1.6 bloques al centro del bloque) para **todas** las
interacciones con recursos: el wisp debe volar/acercarse hasta el tronco, hoja, mena, cultivo, tierra o hueco
antes de operar. No se tala ni mina desde 4–6 bloques. Quedan aparte:
- `followOwnerWhileIdle`: el wisp se acerca a ≤2 bloques del centro del bloque del dueño cuando espera.
- `tryDeliver`: entrega cuando está a ≤1 bloque del centro del bloque del dueño.

Los `scanCooldown` de escaneo/reintento no se tocan. Para cambiar el ritmo general, modificar solo
`WORK_ACTION_TICKS` y la distancia con `INTERACT_DISTANCE_SQ`.

### Inactividad del granjero (19:58)

- **Inactividad esperada:** si no hay ningún cultivo maduro, no hay semillas en inventario/suelo/cofre, no hay
  tierra convertible y no hay semilla que sembrar, el wisp espera **siguiendo al dueño** (a ≤2 bloques del
  centro de su bloque) con `followOwnerWhileIdle`, no se queda parado en la última parcela. Esto aplica también
  sin herramienta y en los demás oficios cuando no hay tarea/minerales/árboles. No inventa semillas.
- **Correcciones para reducir pausas anómalas:** (1) al llenarse el inventario, `tryDeliver` ya no entrega
  pilas de semillas reservadas: primero entrega productos no-semilla; si solo quedan semillas, entrega el
  excedente de una pila **dejando 1 semilla**. (2) Los saplings con cuota pendiente nunca se entregan por
  llenura. (3) La búsqueda de cofres/barriles con semillas se amplió de radio 8 a **12** alrededor del dueño.
  (4) Un objetivo marcado por atasco queda bloqueado **100 ticks** (antes 400), para reintentar antes.
- Si el dueño está lejos (>8) de la parcela, `findMatureCrop`/`findPlantSpot` no ven cultivos fuera de su
  radio de 8; mientras espera, el wisp lo sigue. No es un atasco.

- El wisp trabaja solo **con herramienta**; si se la quitan, se queda ocioso y sigue al dueño. El pasivo
  Wisp Collector no lo hace trabajar por sí solo.
- Con Collector el wisp recoge del suelo los ítems del oficio actual (ver §5); sin Collector no recoge ítems
  ajenos, solo entrega lo producido (salvo semillas tiradas cerca, que son una entrada de siembra, no una
  entrega). Las semillas de los cofres se extraen solo si son semillas plantables.
- Capacidad del oso = **Riding Bear** (`MOUNT_BEAR`), 7 slots (nivel 1) o 15 (nivel 2); sin Riding Bear no hay
  almacenamiento. El wisp no monta al oso.
- La minería respeta distancia/seguridad y hace la espiral; no hay opción aún de configurar radio/profundidad
  ni lista blanca de menas de mods. La piedra estéril ahora deja cobble/dirt (vanilla `getDrops`) y puede
  llenar rápidamente el inventario del jugador/oso; es el comportamiento pedido.
- `findOwnerBear` busca osos cargados en todos los niveles del servidor mediante `getSoulBearMinions()`;
  no fuerza la carga de chunks. Si el oso está descargado o en otra dimensión no cargada, no se entrega y el
  ítem puede caer al suelo.
- El seguimiento de respaldo es `SoulWispFollowOwnerGoal` (prioridad 2, inicio >16, teletransporte ≥32),
  pero el `WorkerGoal` de prioridad 1 manda mientras exista; `followOwnerWhileIdle` se usa solo cuando
  no hay tarea. Por eso el trabajo se limita a 12 bloques reales (`MAX_WORK_DISTANCE_SQ`).
- Las pruebas no cubren cada combinación posible de bloques/mods; los cultivos estándar y la minería de
  diamante sí están cubiertos por la sonda actual.

## 10. Cómo extenderlo

### Añadir un cultivo o semilla
1. Añade el item a `isSeed` (si es plantable/entrega como semilla) y a `seedForCrop` si es `CropBlock`.
2. Clasifícalo en `isMatureHarvestable`: `CropBlock.isMaxAge` salvo propiedades especiales; si hay dos mitades
   (como pitcher), maneja `HALF`/doble bloque.
3. Implementa la reposición en `harvestCrop` (qué semilla reservar, qué estado replantar) y
   `isSeedHarvestRequired`/`dropsGuaranteeSeed`.
4. Añade la siembra en `placementForSeed` con todas sus condiciones vanilla (suelo, agua, luz, altura) y
   actualiza `findPlantSpot`. No asumas que todo va sobre farmland: cacao/nether wart/sweet berry son
   excepciones.
5. Añade la prueba a la sonda `WispWorkerContractProbe` (o al menos el patrón setup/check de crops) y
   actualiza este documento.

### Añadir una profesión/herramienta
1. Añade el enum en `WispWorkerProfession` y su tag en `fromTool` (usar `ItemTags`, no `instanceof`, para
   incluir mods).
2. Añade un `tickX` y su despacho en `SoulWispWorkerGoal.tick`.
3. Si la profesión necesita estado persistente, añádelo a `SoulWispWorker` y a su NBT; no lo guardes en las
   manos. Respeta radio/distancia del goal de seguimiento.
4. Define qué drops son “materia prima”, cuáles se reservan y cuáles se entregan con `collectDrops`/`isDeliverable`.
5. Prueba con cliente real (`build/...`), no solo con `FakePlayer` para `getOwner()`; actualiza contrato,
   `NEXT-SESSION.md` y la evidencia del día.

### Cambiar la lista de entregables
- `isDeliverable`: saplings reservados vs excedentes; semillas solo con `force`; cualquier item no recurso
  se entrega si hay Wisp Collector.
- `collectDrops`: sin Collector, solo se guardan recursos de plantación; el resto cae al suelo.
- `giveToOwnerOrBear`/`insertInto`: mantiene el orden jugador → oso → suelo y los sobrantes parciales.

## 11. Verificación de referencia

Sondas aisladas (ignoradas por Git; no usan el mundo del usuario):

- `build/wisp-worker-lab-20261217` (`WispWorkerProbe`, mundo limpio): axe treeGone/ownerLogs=3, saplings plantados=2,
  wheat replantado/ownerProduce/converted=true, bear storedWheatOrSeeds=1, miner pickHeld/oreMined=13/rawIron=13/xp=69.
- `build/wisp-worker-contract-lab-20261217` (`WispWorkerContractProbe`, mundo limpio): ver salida abajo.
  Comando: `.\gradlew.bat -I build\wisp-worker-contract-lab-20261217-init.gradle runClient --console=plain`.
  La sonda usa `--quickPlaySingleplayer "New World"`, GameDir aislado, watchdog 180 s y no requiere
  intervención. **No usar el GameDir del usuario.** Si la sonda no encuentra el mundo o el dueño, revisar
  `options.txt`/`Data.LevelName`; si una partida lab vieja tiene enums antiguos, copiar el mundo limpio de
  `build/plant-yield-lab-20261217/game/New World` (sin playerdata con skills viejas).
- `build/wisp-worker-stuck-lab-20261217` (`WispWorkerStuckProbe`, mundo limpio): reproduce el atasco reportado
  (terreno de tierra maciza, pico, excavación profunda sin menas, cambio a azada en el pozo). Salida:
  `MINER lowestY=86 ownerY=101 depth=15 nowY=91`; `HOE given=true wispY=91`; `HOE escaped=true wispPos=6, 101, 2`;
  `HOE converted=true planted=true`; `RESULT PASS`. Comando:
  `.\gradlew.bat -I build/wisp-worker-stuck-lab-20261217-init.gradle runClient --console=plain`.

Salida `run2` de la sonda contractual (17-dic-2026):

```text
SETUP owner=0, 101, 0 noTool=true
TOOL exchange axeHeld=true pickHeld=true hoeHeld=true axeReturned=true pickReturned=true emptyHand=true hoeReturned=true
DARKOAK treeGone=true quota=4 threeSaplingsOnly=true
DARKOAK partialNoPlant=true plantedBefore=0
DARKOAK planted=4 quotaLeft=0 expired=true
FARM started hoe=true
CROPS wheat=true carrot=true potato=true beet=true torch=true pitcher=true cocoa=true wart=true berries=true melonGone=true pumpkinGone=true stemsKept=true produce=true
SEED_SOURCES setup chestPotato=3 lootSeeds=5 groundWheat=2
SEED_SOURCES chestPotatoLeft=0 lootLootTableKept=true planted=true groundGone=true
PICK setup woodenPick=true
PICK woodenPickBlocked=true ironPick=true
PICK diamondOreLeft=102 mined=true diamonds=19 xpGained=92 pickHeld=true pickDamaged=true
VERDICT DONE
RESULT PASS
```

La corrida `run3` (18:33) tras las correcciones de navegación/atasco volvió a dar `RESULT PASS` con la misma
sonda contractual; el número de diamantes/XP varía con el azar de la mina (19 menas, +92 XP en esa corrida).

**Corrida final run9 (18:57, animación restaurada + ritmo -23%):**

```text
ANIMATION choppingObserved=true choppingTicks=74 firstLogInterval=46
DARKOAK treeGone=true quota=4 threeSaplingsOnly=true
DARKOAK partialNoPlant=true plantedBefore=0
DARKOAK planted=4 quotaLeft=0 expired=true
CROPS wheat=true carrot=true potato=true beet=true torch=true pitcher=true cocoa=true wart=true berries=true melonGone=true pumpkinGone=true stemsKept=true produce=true
SEED_SOURCES chestPotatoLeft=0 lootLootTableKept=true planted=true groundGone=true
PICK woodenPickBlocked=true ironPick=true diamondOreLeft=107 diamonds=14 xpGained=65 pickHeld=true pickDamaged=true
RESULT PASS
```

La pose `isChopping` se observó durante 74 ticks en la tala del roble oscuro y el intervalo medido entre el primer tick de animación y la rotura del tronco fue 46 ticks (incluye el desplazamiento); confirma que la animación existe y que la cadencia es más lenta. Con `slower(2)` las hojas tardan 3 ticks cada una; por eso la espera de granja se amplió a 700 ticks y la comprobación de cultivos pasó a exigir que el cultivo restablecido siga presente (algunos vuelven a crecer en la espera larga).


**Regresión run10 (20:01, fixes de inactividad):** tras conservar semillas al llenar inventario, bloquear 100 ticks y buscar cofres a radio 12, la sonda contractual volvió a dar `RESULT PASS` (`CROPS` todos true; `SEED_SOURCES chestPotatoLeft=0 lootLootTableKept=true planted=true groundGone=true`; `PICK ... diamonds=13 xpGained=75 pickHeld=true pickDamaged=true`; `ANIMATION choppingObserved=true choppingTicks=74 firstLogInterval=52`).
**Sonda de inactividad y expansión (20:22):** `build/wisp-idle-lab-20261217` (`WispWorkerIdleProbe`):
-
```text
ONE_NEIGHBOR converted=true block=block.minecraft.farmland
FOLLOW_WAIT_HOE near=true distSq=1 wispPos=11, 101, 0 owner=12, 101, 0
RETURN_TOOL ownerHandEmpty=false wispHandEmpty=true
FOLLOW_WAIT_NO_TOOL near=true emptyHand=true distSq=0 wispPos=5, 101, 0
RESULT PASS
```
-
La tierra con un solo vecino fértil (con agua) se convirtió; al alejar al dueño 12 bloques el wisp lo siguió con azada; al devolver la azada (mano vacía) el wisp quedó sin herramienta y volvió a seguirlo. `ownerHandEmpty=false` es correcto: la azada devuelta queda en la mano del dueño.

**Corrida final run4 (20:50, ritmo uniforme 20 ticks + interacción cercana):**
-
```text
ANIMATION choppingObserved=true choppingTicks=76 firstLogInterval=38
DARKOAK treeGone=true quota=4 planted=4 quotaLeft=0
CROPS ... todos true ...
SEED_SOURCES chestPotatoLeft=0 lootLootTableKept=true planted=true groundGone=true
PICK woodenPickBlocked=true ironPick=true diamondOreLeft=116 diamonds=5 xpGained=24 pickDamaged=true
RESULT PASS
```
-
`firstLogInterval=38` incluye el vuelo hasta quedar a distancia de interacción; cada tronco/hoja tarda exactamente 20 ticks de animación (`WORK_ACTION_TICKS`). La sonda comprueba `isChopping`, que solo se activa cuando `approach` ha llegado a `INTERACT_DISTANCE_SQ` (≈1.6 bloques del centro del bloque).

Gates no-cliente: `.\gradlew.bat -Pa2nDiagnostics=true compileJava skillCapabilityTest --console=plain`
→ `SKILL_CAPABILITY_INTEGRATION_TEST: OK (430 assertions)`; después `.\gradlew.bat compileJava --console=plain`
deja `probe_classes=0` y `BUILD SUCCESSFUL`.

## 12. Deuda conocida / próximos pasos

- La partida vieja con `WISP_SEED_COLLECTOR`/`WISP_LOG_COLLECTOR` no carga; borrar como autorizó el usuario.
  Si en el futuro se decide migrar, mantenerlo fuera del rediseño de mecánicas.
- Las semillas (y sweet berries tratadas como semilla) solo se entregan al llenarse el inventario; si se quiere
  entrega inmediata del excedente cuando no hay tierra fértil, refinar `isDeliverable`/prioridad de siembra.
- `findTree`/`findTreeLeaves`/`findMatureCrop`/`findNearbyOre`/`findPlantSpot`/`tryConvertFertile` hacen
  búsquedas acotadas por radio; si se amplía el radio o se añaden más wisp, medir rendimiento antes de subir
  límites.
- La minería solo reconoce las menas vanilla listadas en `isOre`; añadir menas de mods requiere ampliar
  `isOre`/`isMineableRock` y su prueba.
- `findOwnerBear` no fuerza chunks ni entrega a un oso descargado; el excedente cae al suelo.
- Si se cambia `SoulWispFollowOwnerGoal` o la persistencia/viaje de minions, leer
  `MINION-BEHAVIOR-CONTRACT.md` y ejecutar la matriz completa de minions.
