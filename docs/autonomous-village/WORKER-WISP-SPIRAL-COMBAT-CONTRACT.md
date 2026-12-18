# Worker Wisp — minado en espiral, espada, TNT y durabilidad

**Estado:** implementado y verificado el 18-dic-2026 (rama `refactor/open-world-guards`).
Complementa a `WORKER-WISP-CONTRACT.md`. Cambios en `SoulWispWorkerGoal.java` y
`WispWorkerProfession.java` (interacción en `SoulWispWorker.mobInteract` ya aceptaba cualquier oficio
de `fromTool`). No cambia el formato de guardado.

**Actualización 18-dic — pasivo Stiletto:** espada y TNT están agrupados en el pasivo
`WISP_STILETTO` («Stiletto», hijo de Worker Wisp). Sin ese pasivo, el wisp con espada/TNT solo sigue
al dueño y no ataca; con él se habilitan ambos oficios. Descripciones y datos del nodo en
`WISP-STILETTO-PASSIVE.md`.

## 1. Oficios nuevos

`WispWorkerProfession.fromTool` ahora reconoce, en este orden:

1. `ItemTags.AXES` → `LUMBERJACK`
2. `ItemTags.PICKAXES` → `MINER`
3. `ItemTags.HOES` → `FARMER`
4. `ItemTags.SWORDS` → `SWORD`
5. `Items.TNT` → `TNT`

`SoulWispWorker.mobInteract` acepta el item si `fromTool(...) != NONE` y guarda una copia de tamaño 1
(para TNT: **un TNT por interacción**; el resto queda en la mano del jugador). Mano vacía devuelve el
item completo (durabilidad/NBT intactos). Dar otra herramienta devuelve la anterior. El inventario
interno de 9 slots y las cuotas de saplings se conservan.

## 2. Minado en espiral — `tickMiner`

### Geometría

- Centro `mineCenter` a **2–3 bloques horizontales del dueño**, a la altura del bloque de suelo
  (`startY = owner.y - 1`). La columna central (1×1) **no se toca**: es el pilar de la escalera.
- Anillo 3×3 de 8 bloques, en orden ortogonal:
  `DX = {-1,0,1,1,1,0,-1,-1}`, `DZ = {-1,-1,-1,0,1,1,1,0}`.
  `mineRingStart` es el índice del anillo más cercano al dueño (entrada cómoda).
- Escalón `k` (`mineStep = k`):
  `pos = (center.x + DX[(ringStart+k)%8], startY - k, center.z + DZ[(ringStart+k)%8])`.
  Cada escalón **baja un bloque** y avanza a un vecino ortogonal del anillo → espiral transitable.
- Para cada escalón se mina primero la **cabecera** (`step.above()`) y después el **escalón**:
  `minePhase = 0` (cabecera) → `1` (escalón). Tras romper el escalón, `descendInto` mete al wisp en
  la celda recién excavada y `advanceMineStep()` incrementa `mineStep` y vuelve a fase 0.
- **Seguridad para el jugador:** cada escalón completado deja `step` aire, `step.above()` aire,
  `step.below()` sólido y la columna central sólida. La altura baja exactamente 1 por celda; no hay
  pozo vertical de caída. La sonda comprueba esa geometría en cada paso completado (no simula a un
  jugador caminando). `chooseMineSpiral` exige que los 8 bloques superiores del anillo sean sólidos,
  minables/mena y sin fluido/BlockEntity; centro no aire/sin fluido/sin BlockEntity.
- Cabeceras con vegetación (`state.canBeReplaced()`, p. ej. hierba alta/flor) se limpian sin drop ni
  desgaste; si hay fluido en la cabecera se descarta la espiral (`resetMine`).
- **Límites:** `step.y >= owner.y - 12` y `withinSafeRange(owner, step)` (`MAX_WORK_DISTANCE_SQ=12²`);
  si no, `resetMine` elige otra espiral. Si el wisp no llega a un objetivo en 100 ticks, `approach`
  vuelve junto al dueño, bloquea ese bloque 100 ticks y limpia el estado de mina/árbol.
- **Cambio de oficio**, `stop()` o atasco limpian `mineCenter/mineStartY/mineRingStart/mineStep/minePhase`
  (`clearMineState`). Ya no existe `minePos` ni pozo recto.

### Bloques y drops

- Para **cada** bloque objetivo (escalón o cabecera) se llama
  `breakBlock(target, owner, true)` → `Block.getDrops(state, level, pos, be, wisp, tool)` → 
  `level.destroyBlock(pos, false, wisp)` → `tool.hurtAndBreak(1, wisp, MAINHAND)`.
  Después `collectDrops(...)`.
- Por tanto la piedra suelta **cobblestone** (o deepslate), el granito/diorita/andesita sus drops, las
  menas su loot con Fortuna/Toque de Seda y XP; ya no se destruye roca silenciosamente. La tierra con
  pico no suelta drop (vanilla) pero sí se rompe. Con Wisp Collector los drops van al inventario y se
  entregan (jugador → oso → suelo); sin Collector caen como `ItemEntity` en el bloque cavado.
- `isMineableRock`/`isOre`: solo se rompen bloques de la lista segura; nunca fluidos, BlockEntity ni
  menas con herramienta incorrecta (`isCorrectToolForDrops` falso → `resetMine`, no se rompe).
- **Se eliminó la búsqueda/diversión a menas fuera del recorrido** (`findNearbyOre` quedó sin uso):
  el minero solo rompe las menas que aparecen en la espiral. Antes desviaba a menas enterradas y
  abría pozos sueltos; ahora prioriza la escalera segura. Si se quiere minar menas adyacentes a futuro,
  hacerlo sin tocar el pilar ni la continuidad de la escalera.

## 3. Espada — `tickSword`

- `findCombatTarget(level)`: entidades vivas `Enemy` (monstruos, Phantom, Ghast, Vex, Slime..., no
  jugadores) dentro de **16 bloques del wisp**, excluyendo aliados (`isAlliedTo`).
  **Prioridad de voladores:** si hay algún `FlyingMob`/`Vex`/`Phantom`/`Ghast`/`EnderDragon`, se elige
  el más cercano de esos; si no, el enemigo terrestre más cercano.
- Se acerca con `approach(owner, target.blockPosition(), COMBAT_REACH_SQ=4.0)` (≤2 bloques del bloque)
  y solo golpea si el objetivo real queda a ≤3 bloques (`distanceToSqr <= 9.0`).
- Daño: `ItemAttributeModifiers.compute(wisp.getAttributeValue(ATTACK_DAMAGE), MAINHAND)` del arma
  (2.0 base del wisp + modificadores de la espada; espada de hierro ≈7). Se aplica
  `target.hurt(level.damageSources().mobAttack(wisp), daño)`, `setLastHurtByMob`, `swing`, sonido.
- **Requiere el pasivo Stiletto** (`WISP_STILETTO`); sin él `mobInteract` rechaza la espada y `tick` solo sigue al dueño.
- **Durabilidad:** `weapon.hurtAndBreak(1, wisp, EquipmentSlot.MAINHAND)` por cada golpe. Al romperse,
  la mano queda vacía → siguiente tick `fromTool=NONE` → sigue al dueño con `followOwnerWhileIdle`.
- **Cadencia:** `cooldown = WORK_ACTION_TICKS = 20` ticks (1 s) por golpe; misma cadencia que el resto
  de oficios. Sin objetivo → `scanCooldown=10` y sigue al dueño.
- Solo se acepta arma de `ItemTags.SWORDS` (mediante la profesión); un arma rota/otra cosa no entra.

## 4. TNT — `tickTnt`

- **Requiere el pasivo Stiletto** (`WISP_STILETTO`), igual que la espada: `mobInteract` rechaza el TNT sin él.
- Mismo selector de objetivo y misma prioridad de voladores que la espada.
- Se acerca al objetivo; cuando la entidad está a `TNT_TRIGGER_DISTANCE_SQ = 9.0` (≤3 bloques),
  consume **1 TNT** de la mano (`tnt.shrink(1)`), crea
  `PrimedTnt(level, target.x, target.y, target.z, wisp)` con `fuse=0`, lo añade al nivel y suena
  `TNT_PRIMED`. `cooldown=WORK_ACTION_TICKS`.
- La explosión es **TNT vanilla real** (`Level.ExplosionInteraction.TNT`): daña entidades y rompe
  bloques. El wisp está en el radio y **puede morir** (kamikaze); en la sonda `wispAlive=false`.
  Un TNT por interacción; si el jugador entrega una pila, el wisp toma 1 y deja el resto en la mano.
- Si no hay objetivo, sigue al dueño. Si el TNT se agota (no queda en mano), siguiente tick sigue al
  dueño como cualquier oficio sin herramienta.

## 5. Auditoría de durabilidad

| Herramienta | Dónde se gasta | Quién la gasta |
|---|---|---|
| Hacha | `breakBlock` de cada tronco y cada hoja (tala/poda) | `breakBlock` → `hurtAndBreak(1)` |
| Pico | `breakBlock` de cada roca/mena (espiral); también bloque de cabecera | `breakBlock` → `hurtAndBreak(1)` |
| Azada | `breakBlock` de cultivos cosechados; **rama sweet berry** (`damageTool()` añadido); **conversión de tierra** exitosa (`damageTool()` añadido) | `breakBlock`/`damageTool` |
| Espada | cada golpe de melee (`tickSword`) | `hurtAndBreak(1)` |
| TNT | no tiene durabilidad: se consume 1 TNT por detonación | `tnt.shrink(1)` |

No se gasta durabilidad al **sembrar** semillas o saplings (vanilla tampoco gasta al plantar); la
azada sí gasta al cosechar sweet berry y al labrar. `breakBlock` solo daña si `tool.isDamageableItem()`.
Al quedar la herramienta en 0 se vacía la mano, el wisp pasa a `NONE` y sigue al dueño.

## 6. Prueba de runtime

Sonda `build/wisp-spiral-combat-lab-20261218` (`WispSpiralCombatProbe`), mundo limpio y GameDir
aislado, jugador real:

```text
SETUP pick=true
SPIRAL center=BlockPos{x=3, y=100, z=0} startY=100 ringStart=7 steps=8 phase=1 spiralOk=true cobbleDrops=16 pickDamaged=true
HOE started=true dirt=-7, 100, 0
HOE converted=true hoeDamaged=true
SWORD started=true zombieDistSq=40 vexDistSq=74
SWORD firstHurtFlying=970 firstHurtGround=1050 vexDamaged=true zombieDamaged=true swordDamaged=true flyingFirst=true wispAlive=true
TNT given=true count=1
TNT consumed=true targetHurt=true wispAlive=false hand=minecraft:air
VERDICT DONE
RESULT PASS
```

Notas de la sonda:
- Mide la espiral leyendo por reflexión `mineCenter/mineStartY/mineRingStart/mineStep/minePhase` del
  `SoulWispWorkerGoal`; verifica pasos completados: `step` aire, cabecera aire, piso sólido, pilar
  central sólido, adyacencia ortogonal y bajada de exactamente 1 bloque entre escalones.
- `cobbleDrops=16` suma inventario del dueño + `ItemEntity` de cobblestone; confirma drops reales.
- La tierra de prueba de la azada se coloca en el lado **opuesto** al centro de la espiral para no
  cruzar el hueco; `hoeDamaged=true` confirma el desgaste añadido al labrar.
- Objetivo terrestre = **Husk** (no Zombie) porque un Zombie se quemaba al sol y falseaba el orden de
  daño; con Husk, Vex (volador, más lejano: dist²74) recibe el primer golpe en tick 970 y el Husk en
  1050. `flyingFirst=true`.
- `TNT ... wispAlive=false`: detonó al contacto, consumió el TNT y mató al Husk; la muerte del wisp es
  consecuencia de la explosión real (kamikaze), no un fallo de la prueba.
- Durante el desarrollo se corrigieron artefactos del montaje: Zombie quemándose al sol (se cambió a
  Husk), tierra de prueba detrás de la espiral, y un teletransporte del dueño a x=1000 que descargaba
  el chunk del wisp (se volvió al lado opuesto dentro de la misma zona cargada).

## 7. Regresión y gates

Corrida contractual antigua (`build/wisp-worker-contract-lab-20261217`, run1 tras los cambios):
`DARKOAK treeGone=true quota=4 planted=4`; `ANIMATION choppingObserved=true choppingTicks=76 firstLogInterval=38`;
`CROPS` todos true; `SEED_SOURCES chestPotatoLeft=0 ... planted=true groundGone=true`;
`PICK woodenPickBlocked=true ironPick=true diamondOreLeft=119 mined=true diamonds=2 xpGained=7 pickHeld=true pickDamaged=true`;
`RESULT PASS`. La espiral rompió 2 menas de diamante del recorrido, con drop, XP y desgaste de pico.`n
La sonda antigua no mide durabilidad del hacha por separado; el código de tala/poda usa el mismo
`breakBlock` que sí se midió para pico/azada y que llama `hurtAndBreak(1)` por tronco/hoja.
`SKILL_CAPABILITY_INTEGRATION_TEST OK (442 assertions)`; compilación normal OK; antes de compilar y
lanzar la sonda se verificó que no hubiera Minecraft del usuario abierto; procesos/ventana de la
sonda cerrados (`minecraft_processes=0`).


## 8. Actualización 18-dic — gate del pasivo Stiletto

Sonda `build/wisp-spiral-combat-lab-20261218` con el gate activo (misma sonda; se añadió la fase
sin pasivo antes de concederlo):

```text
SPIRAL ... steps=8 spiralOk=true cobbleDrops=16 pickDamaged=true
HOE converted=true hoeDamaged=true
SWORD started=true zombieDistSq=40 vexDistSq=74
STILETTO granted=true passiveBlocked=true
SWORD firstHurtFlying=1085 firstHurtGround=1181 vexDamaged=true zombieDamaged=true swordDamaged=true flyingFirst=true wispAlive=true
TNT consumed=true targetHurt=true wispAlive=false hand=minecraft:air
RESULT PASS
```

Sin `WISP_STILETTO`, la espada no ataca (`passiveBlocked=true`: Vex y Husk intactos, espada sin
desgaste). Al conceder el pasivo, Vex (volador, más lejano) recibe el primer golpe en 1085 y el Husk
en 1181. `SKILL_CAPABILITY_INTEGRATION_TEST: OK (442 assertions)`; árbol 37 nodos (34 skills, 19
activas, 16 pasivas incluyendo EMPTY). Descripciones cortas y datos del nodo en
`WISP-STILETTO-PASSIVE.md`.
### Gate en mobInteract (18-dic 13:18)

La espada/TNT ni siquiera se aceptan sin Stiletto: `SoulWispWorker.mobInteract` comprueba `hasStilettoPassive` (el mismo método estático que usa `SoulWispWorkerGoal.hasStiletto`). Salida de la sonda: `SWORD started=false swordRejected=true` → `STILETTO granted=true passiveBlocked=true swordAccepted=true` → `firstHurtFlying=1096 firstHurtGround=1182 ... flyingFirst=true`; `TNT consumed=true targetHurt=true`; `RESULT PASS`. Un wisp que ya tuviera espada/TNT de antes sin pasivo queda frenado por `tick` y solo sigue al dueño.

### Fix del clic derecho sin Stiletto (18-dic 13:30)

`SoulWisp.mobInteract` tiene un camino que **mata** al wisp cuando el dueño interactúa con OFF_HAND. El rechazo de espada/TNT devolvía PASS y el fallback de mano secundaria ejecutaba ese camino. `SoulWispWorker.mobInteract` ahora consume la acción en la mano principal (`sidedSuccess`) sin cambiar ítems y no cae a `super`; tampoco mata por OFF_HAND. Sonda: se añade `mobInteract(owner, OFF_HAND)` directo y exige `offHandSafe=true` además de `swordRejected=true`; `RESULT PASS`.

Sonda 13:38: `SWORD started=false swordRejected=true offHandSafe=true` → `STILETTO granted=true passiveBlocked=true swordAccepted=true` → `firstHurtFlying=1103 firstHurtGround=1185 flyingFirst=true`; `TNT consumed=true targetHurt=true`; `RESULT PASS`.
