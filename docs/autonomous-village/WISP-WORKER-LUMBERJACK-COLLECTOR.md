# Worker Wisp — leñador atascado y Collector del suelo

**Estado:** implementado y verificado el 18-dic-2026 (rama `refactor/open-world-guards`).

## Síntomas reportados

- Se le da un hacha al Worker Wisp y no busca árboles para talar.
- Aunque tenga el pasivo **Wisp Collector**, no recoge ítems de leñador tirados en el suelo.

## Causa raíz: el tronco más cercano bloqueaba todos los demás

`SoulWispWorkerGoal.findTree` elegía **un único** tronco: el más cercano dentro del radio. Si ese
componente no pasaba `looksLikeNaturalTree` (p. ej. un tocón, un tronco colocado, una cabaña o un
resto sin hojas), devolvía `false` sin probar los árboles válidos que había detrás. El wisp parecía
ocioso aunque tuviera árboles naturales cerca.

## Arreglo

- `findTree` ahora reúne todos los candidatos `BlockTags.LOGS` con sapling conocido dentro de
  **radio 12** del dueño (antes 8), los ordena por distancia y va validando componentes;
  si un componente falla (`looksLikeNaturalTree` / >128 troncos / vacío), lo añade a `rejected`
  y prueba el siguiente. Un tronco inválido ya no bloquea los árboles reales.
- El límite de seguridad de trabajo sigue siendo 12 bloques euclidianos (`MAX_WORK_DISTANCE_SQ`).
- **Wisp Collector en el suelo:** con el pasivo activo, `tryCollectProfessionGroundItems` busca
  `ItemEntity` dentro de 8 bloques del wisp y recoge los que corresponden al oficio actual:
  - **Lumberjack:** `ItemTags.LOGS`, `ItemTags.SAPLINGS`, `ItemTags.LEAVES`, `stick`, `apple`.
  - **Miner:** menas/materiales crudos (raw iron/gold/copper, coal, diamond, emerald, lapis,
    redstone, quartz, ancient debris, netherite scrap) y bloques `isOre`/`isMineableRock`.
  - **Farmer:** semillas (`isSeed`) y cosecha (`wheat`, `beetroot`, `melon_slice`, `melon`, `pumpkin`).
  - **Sword:** espadas; **TNT:** TNT.
  - Un ítem de otro oficio (p. ej. `dirt` para leñador) se ignora.
  Los ítems recogidos entran al inventario interno y el Collector los entrega por el orden
  jugador → Soul Bear → suelo. Sin Collector no se recogen ítems ajenos del suelo (solo semillas
  para plantar, como antes). Si no cabe en el inventario, se sigue intentando; no se duplica ni borra.
- La recogida se comprueba tras el `scanCooldown`, con cadencia de 8 ticks entre recogidas; no
  interrumpe la tarea del oficio más allá de un `cooldown` normal.

## Sonda de runtime

Lab `build/wisp-worker-lumberjack-lab-20261218` (`WispWorkerLumberjackProbe`, mundo limpio, jugador real):
se coloca un **tronco señuelo** (oak log sobre piedra, sin tierra ni hojas) en x=2 y un árbol natural
real (2 troncos + hojas sobre dirt) en x=6; se tiran al suelo `birch_log`, `birch_sapling`, `stick`,
`apple` y `dirt`; se entrega un hacha de hierro; 900 ticks.

```text
SETUP axe=true collector=true decoy=2 tree=6
LUMBERJACK decoyKept=true treeChopped=true axeDamaged=true axeDurability=8
COLLECTOR birchLog=true birchSapling=true stick=true apple=true dirtNotCollected=true
VERDICT DONE
RESULT PASS
```

Confirma: salta el señuelo, tala el árbol real, el hacha pierde durabilidad (8 puntos en la prueba)
y el Collector recoge los ítems del leñador tirados en el suelo, ignorando la tierra.

## Regresión de los demás oficios

- Sonda contractual `build/wisp-worker-contract-lab-20261217` (run tras los cambios):
  `DARKOAK treeGone=true quota=4 planted=4`; `ANIMATION choppingObserved=true choppingTicks=80`;
  `CROPS` los diez true; `SEED_SOURCES chestPotatoLeft=0 ... planted=true groundGone=true`;
  `PICK woodenPickBlocked=true ironPick=true diamondOreLeft=119 mined=true diamonds=2 xpGained=12
  pickHeld=true pickDamaged=true`; `RESULT PASS`.
- Sonda espiral/combate (run anterior, misma lógica de oficios): `SPIRAL steps=8 spiralOk=true
  cobbleDrops=16 pickDamaged=true`; `HOE converted=true hoeDamaged=true`; `SWORD ... flyingFirst=true
  swordDamaged=true`; `TNT consumed=true targetHurt=true`; `RESULT PASS`.
- `SKILL_CAPABILITY_INTEGRATION_TEST OK (443 assertions)`; compilación normal OK.

## Prioridad: tarea > recoger/entregar > seguir (18-dic 14:15)

El historial anterior al Worker (antes de `2d0a352f`) impedía que `SoulWispFollowOwnerGoal` arrancara si el ranger tenía goals de trabajo registrados: la tarea mandaba. Al fusionar los goals en `SoulWispWorkerGoal` se dejó el seguimiento en prioridad 1; si el dueño se alejaba >16 bloques, el follow interrumpía la tala y ya no volvía al árbol.

Ahora `SoulWispWorker.registerGoals` registra `SoulWispWorkerGoal` en **prioridad 1** y `SoulWispFollowOwnerGoal` en **prioridad 2** como respaldo. `SoulWispWorkerGoal.tick` hace: `tryDeliver` (si hay Collector) → recogida del suelo del oficio → tarea del oficio; si no hay tarea, `followOwnerWhileIdle` acerca al dueño a ≤2 bloques. Por tanto moverse no interrumpe tala/planta/cosecha/pelea; al terminar, si no queda nada, sigue al dueño. `PanicGoal` (0) sigue teniendo prioridad por huida.`n
## Mano secundaria visible

La primera pila no vacía del inventario interno se copia a la mano secundaria con `SoulWispWorker.syncOffhandDisplay()`; se actualiza en `storeWorkerItem`/`takeWorkerItem`, al cargar NBT y tras entregar en `tryDeliver`. `dropEquipment` limpia la mano secundaria antes de soltar equipo para no duplicar la copia visible al morir. El modelo ya es `ArmedModel` y el renderer usa `ItemInHandLayer`, así que el ítem se ve en la otra mano.

## Evidencia 18-dic 14:27 — prioridad y mano secundaria

Sonda `build/wisp-worker-lumberjack-lab-20261218` actualizada: al detectar `wisp.isChopping()` mueve al dueño a x=22 (>16 bloques); luego comprueba que la tala continúa y termina, que el hacha gasta durabilidad, que el ítem recogido se copia a la mano secundaria y que al terminar sigue al dueño. Salida:

``text
SETUP axe=true collector=true decoy=2 tree=6
OFFHAND visible=minecraft:birch_log count=1
PRIORITY ownerMovedWhileChopping=true wispStillChopping=true atTick=233
LUMBERJACK decoyKept=true treeChopped=true axeDamaged=true axeDurability=2 ownerMovedWhileChopping=true taskPriority=true
COLLECTOR birchLog=true birchSapling=true stick=true apple=true dirtNotCollected=true offhandVisible=true followedAfterTask=true distSqOwner=0
VERDICT DONE
RESULT PASS
``

## 18-dic 14:57 — árboles con el tronco inferior ya cortado

El guardado de la partida del usuario tenía los árboles cercanos **sin el tronco de abajo**: en (99,104) grass_block y=62, **aire y=63**, oak_log desde y=64; en (95,109) ground y=62, hueco y=63-64, logs desde y=65. looksLikeNaturalTree exigía dirt directamente bajo un tronco, así que rechazaba todos los árboles cercanos (los válidos estaban a 24+ bloques, fuera de radio 12); no era la prioridad ni el hacha.

Fix: hasNaturalGroundBeneath acepta un componente con hojas y suelo natural (BlockTags.DIRT/MUD/MOSS_BLOCK) a **≤4 bloques** por debajo del tronco más bajo, atravesando solo aire/hojas/saplings. Sigue rechazando cabañas/troncos sobre piedra o planchas. Actualizado WORKER-WISP-CONTRACT.md §6 y §13.4.

Sonda uild/wisp-worker-lumberjack-lab-20261218 cambiada al caso real (gap en y=101 sobre dirt, troncos y hojas flotando) + señuelo + Collector + movimiento del dueño:

``text
SETUP axe=true collector=true decoy=2 tree=6 truncated=true
OFFHAND visible=minecraft:birch_log count=1
PRIORITY ownerMovedWhileChopping=true wispStillChopping=true atTick=218
LUMBERJACK decoyKept=true truncatedTree=true treeChopped=true axeDamaged=true axeDurability=7 ownerMovedWhileChopping=true taskPriority=true
COLLECTOR birchLog=true birchSapling=true stick=true apple=true dirtNotCollected=true offhandVisible=true followedAfterTask=true distSqOwner=0
VERDICT DONE
RESULT PASS
``
