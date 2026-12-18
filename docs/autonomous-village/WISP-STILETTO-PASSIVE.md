# Pasivo Stiletto — espada y TNT del Worker Wisp

**Estado:** implementado y verificado el 18-dic-2026 (rama `refactor/open-world-guards`).

## Qué es

Nuevo pasivo **“Stiletto”** (`WISP_STILETTO`, `jsonName = wisp_stiletto`) que agrupa las dos
habilidades de combate del Worker Wisp:

- **Espada** (`ItemTags.SWORDS`): melee al enemigo más cercano, con prioridad a voladores.
- **TNT** (`Items.TNT`): se acerca al enemigo y detona como bomba viviente al contacto.

Sin el pasivo, `SoulWispWorker.mobInteract` **rechaza la interacción**: no acepta la espada ni el TNT,
no se la quita al jugador y el wisp conserva la herramienta que tuviera. Si ya llevaba espada/TNT de
antes, `SoulWispWorkerGoal.tick` también lo frena y solo sigue al dueño. Con Stiletto aprendido se
aceptan y se habilitan `tickSword`/`tickTnt`.

## Datos del nodo

- `SkillEnum.WISP_STILETTO("WispStiletto", "Stiletto", "wisp_stiletto", false, true)` — pasivo de minion.
- `root_complete.json`: `id = summoning:wispstiletto`, `parent = summoning:wispworker`,
  `capability = wisp_stiletto`, `maxskilllevel = 1`, `manacost = 0`, `frame = goal`.
- Icono: `devilrpg:textures/gui/skill/stiletto.png` (el PNG de 128×128 que pasó el usuario;
  archivo `src/main/resources/assets/devilrpg/textures/gui/skill/stiletto.png`).
- El nodo aparece como hijo de **Worker Wisp**, junto a **Wisp Collector** (que sigue siendo el
  pasivo de recogida/entrega).

## Descripciones actualizadas (cortas)

`root_complete.json` (inglés; no hay claves de wisp en `es_es.json`):

- **Worker Wisp:** `Worker wisp: axe fells trees, pickaxe mines a safe spiral, hoe farms; sword
  fights (flyers first), TNT explodes on contact. No tool: follows you. Passives: Collector, Stiletto.`
- **Wisp Collector:** `Collects the wisp's drops and delivers them to you, then to your Soul Bear's
  pouches; if both are full, they drop on the ground.`
- **Stiletto:** `Unlocks the wisp's sword melee (flying foes first) and TNT living bomb. The sword
  loses durability.`
- **Ice Spear Volley:** `Archer wisp may hurl three homing ice spears that burst on impact; each
  costs 0.5 mana.`
- **Wisp Regeneration:** `The wisp's aura regenerates you and nearby allies.`
- `en_us.json` tooltip del spawn egg: `Spawns a Worker Wisp: axe, pickaxe or hoe for work; Stiletto
  unlocks sword melee and TNT.`

## Catálogo y pruebas

- Catálogo SkillEnum: **34 skills reales** (19 activas + 16 pasivas incluyendo `EMPTY`); árbol JSON:
  **37 nodos** (34 skills + 3 raíces).
- `SKILL_CAPABILITY_INTEGRATION_TEST`: **OK (442 assertions)** — incluye 2 aserciones nuevas para el
  padre `summoning:wispworker` y la imagen `devilrpg:textures/gui/skill/stiletto.png`; los bucles de
  catálogo/migración ahora cubren las 34 skills.
- Sonda runtime `build/wisp-spiral-combat-lab-20261218` (actualizada con el gate): sin Stiletto,
  espada/TNT no hacen daño (`passiveBlocked=true`); tras conceder Stiletto, Vex recibe el primer golpe
  antes que el Husk (`flyingFirst=true`), espada gasta durabilidad y TNT consume/detona. Ver
  `WORKER-WISP-SPIRAL-COMBAT-CONTRACT.md` §6.

## Armar/editar

- Cambiar la descripción: editar solo las cadenas de `root_complete.json`; mantenerlas cortas para la
  ventana de descripción.
- Cambiar el icono: reemplazar `stiletto.png` (128×128) o apuntar `image` en el nodo.
- El gate está en `SoulWispWorkerGoal.hasStiletto`; si se quiere que Stiletto también controle otra
  herramienta, usar el mismo método en `tick()`.
- No tocar el registro NBT: el pasivo nuevo se añade con nivel 0 a partidas viejas mediante
  `addMissingSkills` (probado en `SKILL_CAPABILITY_INTEGRATION_TEST`).

## Gate en la mano (18-dic 13:18)

`SoulWispWorker.mobInteract` rechaza la espada/TNT si `hasStilettoPassive(player)` es false: el item se queda en la mano del jugador y el wisp conserva su herramienta. Sonda `build/wisp-spiral-combat-lab-20261218`: `SWORD started=false swordRejected=true`; al conceder el pasivo, `STILETTO granted=true passiveBlocked=true swordAccepted=true`; luego `firstHurtFlying=1096 firstHurtGround=1182 ... flyingFirst=true`; `TNT consumed=true targetHurt=true`; `RESULT PASS`. Si un wisp viejo ya traía espada/TNT sin el pasivo, el gate de `tick` lo frena y solo sigue al dueño (y se la puedes devolver con mano vacía).

### Fix: rechazar sin desaparecer/morir (18-dic 13:30)

`SoulWisp.mobInteract` mata al wisp si recibe una interacción por **OFF_HAND** del dueño. Al rechazar la espada/TNT en la mano principal, el Worker devolvía `PASS`; el juego probaba entonces la mano secundaria y mataba al wisp. Ahora `SoulWispWorker.mobInteract` devuelve una acción consumida (`InteractionResult.sidedSuccess(level.isClientSide)`) en cualquier rechazo de la mano principal y nunca llama al `super.mobInteract` de `SoulWisp` (tampoco con OFF_HAND). Resultado: clic derecho con espada/TNT sin Stiletto no da nada, no cambia la mano del jugador, no mata ni desaparece al wisp. La sonda añade una llamada directa a `mobInteract(owner, OFF_HAND)` y comprueba `offHandSafe=true`.

Sonda 18-dic 13:38: `SWORD started=false swordRejected=true offHandSafe=true`; tras Stiletto `passiveBlocked=true swordAccepted=true`; `firstHurtFlying=1103 firstHurtGround=1185 flyingFirst=true`; `TNT consumed=true targetHurt=true`; `RESULT PASS`.
