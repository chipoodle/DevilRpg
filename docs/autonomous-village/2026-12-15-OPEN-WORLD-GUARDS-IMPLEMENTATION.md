# Implementación open-world: guardias, retirada de aldeas/guaridas y ritual de amatista

**Fecha:** 2026-12-15  
**Rama:** `refactor/open-world-guards` (**no fusionada** a `feature/autonomous-village`)  
**Base:** `dc66572154a0b417691c5320a9f14f1b308c9d33` (`origin/HEAD`)  
**Commits de código/pruebas:** `486b824a` (guardias), `80febd6d` (retirada/ritual), `5d83139c` (pruebas)  
**Documento de diseño:** [2026-12-15-OPEN-WORLD-GUARDS-SKILLS-REDESIGN.md](2026-12-15-OPEN-WORLD-GUARDS-SKILLS-REDESIGN.md)

## 1. Resultado

Implementado en la rama temática: guardias espadachines/arqueros independientes de aldea y guarida, retirada del runtime de aldeas/guaridas/objetivos/HUD/Diario, ritual con obelisco de amatista/calcita sin huesos y reconciliación idempotente de rituales antiguos. Skills, minions, capacidades del jugador, dificultad global, registros legacy y `LoreStoneBlock` se conservan.

**C2 (cliente real) se ejecutó y pasó** en dos corridas aisladas con `--quickPlaySingleplayer`: HUD de aldea ausente, HUD de skills/maná/stamina/minions presente, guardias con `GuardVillagerRenderer`, jugador vivo y **W4** verificado con spawns globales dentro de la aldea antigua. **S3 (skills/minions) pasó en servidor dedicado aislado** (`SKILL_SERVER_HARNESS OK checks=27`, incluida skill de minion) y el HUD de skills se vio en cliente; la pantalla/UI específica de skills y minions no se abrió en cliente. El sonido de lore y los name tags antiguos no se auditaron en cliente. El resto de la matriz tiene evidencia runtime de servidor dedicado aislado, cliente real o auditoría estática explícita, según la tabla.

## 2. Matriz de aceptación

| ID | Criterio | Estado | Evidencia / notas |
|---|---|---|---|
| G1 | Espadachín conserva rol, equipo, armadura, UUID, NBT, nivel y atributos tras guardar/cargar | **PASS (runtime)** | Guardia con NBT legado (`DevilRpgGuardia`, tipo 0, 6 matanzas, 6000 entreno, espada de madera + escudo): fase 1 `kills=6→7`, `health=49.333→50.667`, `armor=13.583→13.667`, `damage=4.303→4.347`; fase 2 mismo UUID/equipo/NBT/atributos y `GuardCombatGoal`. `build/openworld-guard-lab-20261215/guard-phase1-result.txt`, `guard-phase2-result.txt` |
| G2 | Arquero conserva rol, equipo, arco, UUID, NBT, nivel y atributos tras guardar/cargar | **PASS (runtime)** | Arquero con NBT legado (tipo 1, 3 matanzas, arco): fase 1 `kills=3→4`, `health=44→45.333`, `armor=13.250→13.333`, `damage=4.130→4.173`, arco conservado; fase 2 idénticos UUID/equipo/NBT/atributos y `GuardCombatGoal`. |
| G3 | Ambos atacan sin aldea/guarida; ataques, escudo, flechas y atribución de bajas | **PASS (runtime; daño bloqueado por escudo no medido)** | Mundo nuevo aislado sin aldea/guarida; espadachín mata husk y `blocking=true` durante el combate; arquero dispara flecha, mata y acredita la baja (3→4). La reducción de daño por escudo no se midió por separado. `ITEMCHANGE` y `GUARDDIAG` de diagnóstico se retiraron del código; evidencia final en logs de fase 1. C2 confirmó render de guardias. |
| G4 | Matanzas siguen la curva; atributos coinciden con la política; entreno persistido sin AFK nuevo | **PASS (runtime + política)** | `GuardProgressionPolicyTest` PASS; valores observados idénticos a `VillageGuardCombatStatsPolicy` para progreso 7 (espadachín, 6000 entreno = 1 kill) y 3 (arquero): 49.333/13.583/4.303 y 44/13.25/4.13 antes de matar; tras matar 50.667/13.667/4.347 y 45.333/13.333/4.173. `DevilRpgGuardiaEntreno=6000` persistió. No hay fuente nueva de entrenamiento AFK; `GuardProgression.addTraining` conserva la API sin llamadas nuevas. |
| G5 | Compatibilidad NBT legado | **PASS (runtime con fixture; mundo real sin guardias)** | Guardias de laboratorio creados con los tags NBT reales de la versión anterior y persistidos/recargados. El mundo original `New World (1)` no contiene ninguna entidad con `DevilRpgGuardia` (escaneo read-only de 7483 chunks: 0), por lo que no había guardias reales que migrar; `build/openworld-legacy-region-scan-20261215.txt`. |
| G6 | IA de guardias sin VillageGenerator/centro/muros/puertas/almacén/barracas/LairManager; sin UI/órdenes/costes nuevos | **PASS (estático; runtime de combate en G3)** | `src/main/java/.../guard/` y `GuardTradeDisplayMixin` sin referencias a `VillageManager`/`VillageGenerator`/`LairManager`/`LairGenerator`/`Objective*` (`git grep` vacío). `VillagerGuardGoal` queda como fachada legacy **no instalada** (`canUse` falso salvo `-Ddevilrpg.legacyVillageGuards=true`); `GuardService` elimina ese goal si aparece. `GuardService.recruit` es una API sin pantalla/comando/coste; no se inventó interacción. |
| W1 | Mundo nuevo sin aldeas/guaridas, núcleos/sellos/oleadas/guardianes, HUD/objetivo | **PASS (runtime de servidor en mundos nuevos)** | Laboratorios nuevos (`openworld-guard-lab`, `openworld-ritual-lab`) no crearon `devilrpg_villages.dat` ni `devilrpg_lairs.dat`; sin call sites activos de `VillageManager.tick`, `LairManager.tick` ni `ObjectiveManager.tick`; HUD `devilrpg:aldea` no registrado. `build/openworld-freshworld-data-check-20261215.txt` |
| W2 | Mundo anterior conserva estructuras antiguas; no se administran ni generan oleadas | **PASS (runtime en copia)** | Sonda sobre copia de `New World (1)`: 1 aldea antigua (`470,63,822`) con `VillageCoreBlock` en `470,64,822`; `VillageSavedData.generatedIndices` sin cambios; 0 guaridas limpiadas; sin nuevas aldeas. `build/openworld-legacy-lab-20261215/legacy-result.txt` |
| W3 | Sin barra/objetivo que fuerce aldea/guarida | **PASS (cliente real + estático)** | Eliminado el registro de `VillageHudOverlay` y las llamadas de tick/etiquetas/efectos de objetivos; `ObjectiveManager.tick` ya no se invoca. Cliente real: la lista de capas renderizadas contiene `devilrpg:mana`, `devilrpg:stamina`, `devilrpg:minion_portrait`, `devilrpg:skill_icons` y **no** `devilrpg:aldea`. `build/openworld-client-lab-20261215/client-result.txt` |
| W4 | Spawns hostiles globales y dificultad por spawn compartido/tiempo siguen funcionando | **PASS (runtime cliente en copia del mundo antiguo + código)** | En copia real de `New World (1)`, jugador teletransportado a la aldea antigua `470,63,822`; `VillageManager.estaProtegida` = `false`; tras 70 s el spawner global añadió **3** `AggressiveZombieEntity` dentro del radio de la aldea (`beforeZombies=0→afterZombies=3`, `zombiesInOldVillageRadius=3`); Vex no tuvo intento en la ventana (timer 20–120 s). `CustomSpawner.tick` sigue en `CustomSpawnerTickHandler`; `ThreatLevel`/`SpawnScaleProfile`/`AggressiveZombie`/`AggressiveVex`/`AggressiveZombieSpawnRule` no se modificaron. `build/openworld-spawn-client-lab-20261215/client-spawn-result.txt`, `build/openworld-spawn-client-20261215.log`. `HordeManager.tick` ya no tenía call site en la base y se dejó igual. |
| R1 | Mundo nuevo: una instalación ritual en spawn compartido; anillo exterior; amatista + núcleo de lore; sin huesos; centrada y nivelada | **PASS (runtime nuevo + reentrada)** | Mundo nuevo desde cero (`RESULT PASS`): obelisco **centrado** sobre el núcleo de lore oculto (`[Ritual] generado centro=0,69,32 baseY=70`), 23 `AMETHYST_BLOCK` + 1 `CALCITE` (24 celdas), 0 huesos, 0 `VillageCoreBlock`; anillo reconstruido a la cota común `baseY`; terreno nivelado en disco interior y transición 12..16; `reconcile` idempotente; `generate` no duplica al reentrar. La piedra gris antigua ya no es visible: la `LoreStoneBlock` es el núcleo bajo la base. `build/openworld-ritual-new-20261215.log`, `build/openworld-ritual-lab-20261215/ritual-new-result.txt`. |
| R2 | Migración en mundo anterior: recentrar/ocultar la piedra vieja, quitar huesos y obelisco desplazado, conservar ajenos, nivelar e idempotente | **PASS (runtime en copia real)** | Copia limpia de `New World`: `MIGRATED_CORE` centrado en `(-32,66,-32)`; piedra gris reemplazada por amatista y núcleo oculto; obelisco legacy `z+2` retirado (23 celdas); anillo antiguo retirado y reconstruido a `baseY=67`; hueso de prueba `1→0`; hueso de jugador y `STONE` ajeno en celda legacy conservados (columnas ajenas protegidas de la nivelación); 23 amatistas + 1 calcite; 0 `VillageCoreBlock`; segunda reconciliación idempotente. `build/openworld-ritual-old-20261215.log`, `build/openworld-ritual-old-20261215/ritual-old-result.txt`. |
| R3 | Lore vigente, sonido, recompensa única; segunda lectura no duplica; sin Diario; **toda la estructura de amatista/calcita es una sola piedra** | **PASS (runtime servidor; audio no escuchado en cliente)** | La `LoreStoneBlock` (núcleo oculto) dice “Eres un druida…” y ya no menciona una primera aldea. La activación se hace desde cualquier celda del obelisco (`RitualStoneInteractionSubscriber` localiza el núcleo central) o desde la propia LoreStone si quedara expuesta. A nivel 36, clic en una celda de amatista: `loreStoneRead=true`, XP `0→166` (`nivel 36→37`), **puntos `36→37` (+1 de habilidad)**; clic cancelado; segundo clic en otra celda: cancelado, sin XP ni punto adicional; `diaryCount=0`. El punto se concede por el evento de nivel y, si no lo diera, la piedra lo añade directamente. `build/openworld-ritual-new-20261215.log`, `build/openworld-ritual-lab-20261215/ritual-new-result.txt`. |
| S1 | Diff vacío en rutas protegidas de skills | **PASS** | `git diff` vacío en `skillsystem/**`, `capability/{skill,player_minion,tamable_minion,mana,stamina,experience}/**`, `network/payload/**`, `client/gui/scrollableskillscreen/**`, `src/skillTest/**`; verificado antes de los commits. |
| S2 | Suites actuales de skills PASS; árbol/IDs/UI/paquetes iguales al baseline | **PASS (headless)** | Gate final exit 0: `SKILL_CAPABILITY_INTEGRATION_TEST: OK (416 assertions)`; `policyTest` PASS (incluye `SoulWolfHealthPolicyTest`, `SoulLichenOwnerPolicyTest`, `MinionHealthPreservationPolicyTest`); baseline 416/648 reproducido. `PlayerAuxiliaryCapability` intacta. |
| S3 | Minions y entidades / UI de skills en runtime | **PASS (runtime servidor + HUD cliente; UI específica de skills/minions no abierta)** | `gradlew -PskillHarness=true -PisolatedSkillHarness=true -PskillGameDirectory=... -PskillHarnessOutput=... runServer` en GameDir aislado: `SKILL_SERVER_HARNESS OK checks=27` (capability/árbol, cast real, maná, reversión y skill de minion; 0 fallos). `skillCapabilityTest` 416; cliente real con HUD `devilrpg:mana/stamina/minion_portrait/skill_icons`. No se abrió la pantalla de skills ni un minion en cliente; ver nota de límites. `build/openworld-skill-harness-20261215/report.txt`, `build/openworld-skill-harness-20261215.log` |
| C1 | Mundo anterior carga sin perder bloques/entidades registradas, playerdata ni guardias | **PASS (runtime en copia; 0 guardias reales)** | Sonda de mundo antiguo: carga correcta, aldea/núcleo antiguos presentes, `VillageSavedData`/`LairSavedData` legibles. Hashes SHA-256 de `playerdata/380df991-...dat`, `devilrpg_villages.dat` y `devilrpg_lairs.dat` idénticos antes/después (`openworld-legacy-before.sha` vs `openworld-legacy-after.sha`). El mundo original no tenía entidades guardia; la compatibilidad NBT de guardias se cubrió con fixture (G5). |
| C2 | Cliente real (UI/HUD/render/audio) | **PASS (alcance: boot/HUD/render; audio y name tags no auditados)** | `gradlew -I build/openworld-client-lab-20261215-init.gradle runClient` con `--quickPlaySingleplayer "New World"`, GameDir aislado, `options.txt` de 7 claves y watchdog: log `Starting integrated minecraft server`; mundo cargado; capas HUD sin `devilrpg:aldea` y con mana/stamina/minion_portrait/skill_icons; 2 guardias (`OW_ARCHER`, `OW_SWORD`) con `GuardVillagerRenderer`; jugador vivo; cierre limpio sin `java` con `quickPlaySingleplayer` residual. `build/openworld-client-20261215.log`, `build/openworld-client-lab-20261215/client-result.txt`. El sonido del lore y los name tags antiguos no se auditaron; la UI específica de skills/minions no se abrió. |
| C3 | Estructuras antiguas no se borran; original no se altera en pruebas | **PASS (runtime/read-only)** | Todas las pruebas de mundo usaron copias bajo `build/`; `run/saves/New World (1)` no se abrió para escritura (escaneo de regiones read-only). La aldea/núcleo antiguos se conservaron. Hashes de datos originales copiados sin cambios. |

## 3. Cambios principales

- Nuevo paquete `com.chipoodle.devilrpg.guard`: `GuardTags`, `GuardIdentity`, `GuardProgressionPolicy`, `GuardProgression`, `GuardLoadout`, `GuardNavigation`, `GuardCombatGoal`, `GuardService`, `GuardRuntimeEvents`.
- `GuardProgression` reproduce la curva base 40/6/4, tope 24 matanzas, 3 por nivel, 6000 ticks de entreno = 1 kill; escribe los tags NBT reales; no usa `VillageManager`.
- `GuardCombatGoal` (prioridad 3): espada/escudo y arco con banda 8–15, carga 10, cooldown 20; daño de `GuardProgression`; sin centro/perímetro/muros/almacén/barracas/`LairManager`.
- `GuardService.recruit` es solo API; `installGuardRuntime` instala runtime, stats, loadout y goal, y retira el goal legacy; `GuardRuntimeEvents` instala al cargar y cada 40 ticks para jugadores cercanos.
- `GuardTradeDisplayMixin`: excluye a guardias de `ShowTradesToPlayer` (vanilla limpiaba la mano principal al mostrar comercio). Los mixins de aldea (`HarvestFarmlandMixin`, `SleepMealMixin`) quedan **fuera** de `devilrpg.mixins.json` como clases legacy no aplicadas.
- Retirada de runtime: `CustomSpawnerTickHandler` ya no tickea `VillageManager`/`LairManager`; `PlayerCapabilityForgeEventSubscriber` ya no llama `ObjectiveManager.tick` ni etiquetas/efectos; `CommonForgeInteractionEventSubscriber` ya no abre Diario, habla con clérigo, protege caídas de aldea ni genera objetivos; `VillageHudOverlay` no se registra; `VillageNameTagSubscriber` y `CommonForgeGolemEventSubscriber` quedan sin `@EventBusSubscriber`.
- Neutralización legacy: `VillageCoreRuntime.damage` no-op por defecto; `LairCoreBlock.onRemove` sin callback; `LairManager.onGuardianKilled` no-op por defecto; `VillageManager.estaProtegida` false por defecto; `VillagerAgentRegistry` sin libro de puestos de aldea; `SculkCultivatorEntity` cargado queda `NoAI`/silencioso vía `GuardRuntimeEvents`.
- Ritual: `RitualCircleGenerator` sin `BONE_BLOCK`; obelisco 24 celdas `AMETHYST_BLOCK` + corona `CALCITE` **centrado sobre el núcleo de lore oculto** (la piedra gris antigua queda bajo la base, sin verse); explanada local con disco interior nivelado a la cota y transición 12..16 (no plano total; se saltan árboles/bloques ajenos); anillo a la cota común; `reconcile` migra el formato anterior (piedra visible + obelisco `z+2`) retirando solo sus bloques, conserva bloques ajenos en celdas legacy, y es idempotente; `RitualLayoutPolicy` puro con offset actual 0 y legacy 2.
- `LoreStoneBlock`: lore “Eres un druida…” sin “primera aldea”; conserva sonido y la recompensa única de primera lectura (XP de un nivel); el punto de habilidad de esa subida está garantizado explícitamente; no revela aldea ni entrega Diario; `revelarLaAldeaDeLaPiedra` queda `@Deprecated` no-op para harness antiguo. En el ritual es el **núcleo oculto** bajo el obelisco; la interacción visible es toda la estructura.
- `RitualStoneInteractionSubscriber`: cualquier clic derecho sobre una celda de amatista/calcita del obelisco se remite a la LoreStone central; el clic se cancela y ejecuta exactamente la misma activación (descripción, sonido, punto único por jugador). Un amatista/calcita fuera de la estructura ritual no se ve afectado.

## 4. Retirados / deprecados / conservados

### Retirados del juego activo (sin borrar registros)

- Generación y tick de aldeas/guaridas: `VillageManager.tick`, `LairManager.tick`, `ObjectiveManager.tick`, `preGenerate`/`manageNearby`/`start` desde eventos; oleadas, guardianes, núcleos/sellos y reparación.
- Objetivos encadenados, barra/HUD de aldea, Diario de aldeas, clérigo que señala aldea, protección de caída de aldea, protección de spawns por aldea, traslado de golems a huertas.
- Reclutamiento/entrenamiento AFK dependiente de aldea/barracón/almacén; el goal `VillagerGuardGoal` ya no se instala.
- Decoración de huesos del ritual; texto de lore que menciona la primera aldea.

### Deprecados / fachadas legacy (compilan, no activos)

- `VillagerGuardGoal`: fachada legacy; `canUse` falso salvo `-Ddevilrpg.legacyVillageGuards=true`; `GuardService` la retira; conserva métodos estáticos usados por pruebas/harnesses (`viajeAlAlmacenReciente`).
- `VillageManager`, `VillageGenerator`, `LairManager`, `LairGenerator`, `ObjectiveManager`, `ObjectiveTargets`, `VillageSavedData`, `LairSavedData`, `VillageCoreBlock`/BE, `LairCoreBlock`, `SculkSealBlock`, `DoubleGateBlock`/BE, `SculkCultivatorEntity`, `DiarioDelInvocado`, `VillageHudOverlay`, `VillageBarText`, `VillageNames`: se conservan por compatibilidad de registros/NBT/tests/harnesses; no se borraron.
- `HarvestFarmlandMixin` y `SleepMealMixin`: clases presentes pero **no registradas** en `devilrpg.mixins.json`.
- `VillageNameTagSubscriber`, `CommonForgeGolemEventSubscriber`: clases conservadas sin suscripción.
- `LoreStoneBlock.revelarLaAldeaDeLaPiedra`: `@Deprecated` no-op.

### Conservados activos

- Guardias espadachines/arqueros, su NBT/roles/equipo/progresión/combate y renderer.
- Skills, minions, `PlayerAuxiliaryCapability`, `player_auxiliary`, `villager_guard` sync, `PlayerAuxiliarPayload`, HUD de maná/stamina/minions/skills, paquetes de skills.
- Dificultad global y spawns: `CustomSpawner`, `ThreatLevel`, `SpawnScaleProfile`, `AggressiveZombie`, `AggressiveVex`, `AggressiveZombieSpawnRule`, `AggressiveVexSpawnRule`, `HordeManager` (sin tick en base, sin cambios), `spawnPoint`/`anchorPoint`.
- Ritual, anillo, `LoreStoneBlock`, obelisco decorativo, sonido y recompensa única.
- Registros/assets de bloques, entidades, block entities y datos guardados enumerados abajo.

## 5. Inventario de registros / NBT legacy preservados

**No se desregistró ningún ID.**

| Tipo | IDs / claves |
|---|---|
| Bloques | `devilrpg:lore_stone`, `devilrpg:village_core`, `devilrpg:lair_core`, `devilrpg:porton_doble`, `devilrpg:sculk_seal` (y sus BlockItems automáticos) |
| Block entities | `devilrpg:villagecoreentityblock` (`VillageIndex`, `BasePos`), `devilrpg:portondobleentityblock` |
| Entidades | `devilrpg:sculk_cultivator` (+ spawn egg), `devilrpg:aggressive_zombie`, `devilrpg:frost_vex` y sus spawn eggs |
| Saved data | `devilrpg_villages`, `devilrpg_lairs` (formato y tolerancia de carga intactos; archivos antiguos no se borran) |
| Attachments | `devilrpg:player_auxiliary` (incluye `werewolfAttack`, `werewolfTransformation`, `spawnPoint`, `anchorPoint`, `objectiveIndex`, `loreStoneRead`, `aldeasVisitadas`, `aldeasReveladas`), `devilrpg:villager_guard` (int sincronizado 0/1/2) |
| Entidades/NBT guardia | `DevilRpgGuardia`, `DevilRpgGuardiaTipo` (0 espadachín, 1 arquero), `DevilRpgGuardiaPuesto`, `DevilRpgGuardiaRegresando` (no `Volviendo`), `DevilRpgGuardiaFundadora`, `DevilRpgGuardiaFundadoraAldea`, `DevilRpgGuardiaMatanzas`, `DevilRpgGuardiaEntreno`, `DevilRpgGuardiaDotacion` (nuevo, dotación única), `DevilRpgEquipoRevisado` legacy, `DevilRpgBuilder`, `DevilRpgActividad` y demás NBT de aldea |
| Entidades de guarida | `SculkCultivatorEntity`: `DevilRpgLairCore`, `DevilRpgLairRadius`; `AggressiveZombieEntity`: `DevilRpgVillageCenter`, `DevilRpgGoToCenter`, `DevilRpgWorldSiegeIndex`, `DevilRpgHomePos`, `DevilRpgHomeRadius` (los estados de asedio viejos se limpian al no existir asedio; las rutas antiguas quedan inertes) |
| Diario | Item vanilla `written_book` con marcador `diario_del_invocado`; los libros viejos siguen siendo legibles como libros vanilla; ya no se entregan ni actualizan |
| Assets | Blockstates/modelos/texturas/lang de los cinco bloques y renderer de `SculkCultivator` conservados |
| Mixins | `devilrpg.mixins.json` solo registra `GuardTradeDisplayMixin`; los dos mixins de aldea no se aplican |

**No se reutilizaron IDs ni bytes de objetivos antiguos.** `objectiveIndex`, `aldeasVisitadas` y `aldeasReveladas` permanecen en `player_auxiliary` sin nuevo significado.

## 6. Evidencia de ejecución

| Prueba | Comando / resultado | Artefacto |
|---|---|---|
| Baseline | `gradlew -Pa2nDiagnostics=true compileJava policyTest skillCapabilityTest villagePersistenceTest`; exit 0; skills 416, village 648 | `build/openworld-baseline-20261215.log` |
| Gate final | Mismo comando tras todos los cambios; **exit 0**; `GUARD_PROGRESSION_POLICY_TEST: OK`, `RITUAL_LAYOUT_POLICY_TEST: OK`, `SKILL_CAPABILITY_INTEGRATION_TEST: OK (416)`, `VILLAGE_PERSISTENCE_INTEGRATION_TEST: OK (648)` | `build/openworld-final-gates-20261215.log` |
| Guardias fase 1 | `gradlew -I build/openworld-guard-lab-20261215-init.gradle runServer`; mundo nuevo aislado, 2 guardias con NBT legado, 2 husks; `RESULT PHASE1_PASS`; `blocking=true`; matanzas 6→7 / 3→4 | `build/openworld-guard-phase1-20261215.log`, `build/openworld-guard-lab-20261215/guard-phase1-result.txt`, `phase1-state.txt` |
| Guardias fase 2 | Mismo GameDir, reinicio; `RESULT PHASE2_PASS`; compara UUID/NBT/equipo/atributos/`GuardCombatGoal` | `build/openworld-guard-phase2-20261215.log`, `.../guard-phase2-result.txt` |
| Ritual mundo nuevo | `generate` + `reconcile` + lectura + reentrada; `RESULT PASS`; obelisco centrado `(0,69,32)`/`baseY=70`; 23 amatistas + 1 calcite; 0 huesos; `loreReadOk=true` (36→37, puntos 36→37, segunda lectura sin cambios) | `build/openworld-ritual-new-20261215.log`, `build/openworld-ritual-lab-20261215/ritual-new-result.txt` |
| Lore druida + punto | Primera lectura con jugador de nivel 36: `nivel 36→37`, `puntos 36→37`, XP `0→166`; segunda lectura sin cambios; texto “Eres un druida” | `build/openworld-lore-druid-point-20261215.log`, `build/openworld-ritual-lab-20261215/ritual-new-result.txt` |
| Estructura única | Dos celdas de amatista distintas del obelisco: primer clic cancelado y activa (`nivel 36→37`, `puntos 36→37`), segundo clic cancelado sin punto adicional; `loreStoneRead=true`; sin Diario | `build/openworld-ritual-new-20261215.log`, `build/openworld-ritual-lab-20261215/ritual-new-result.txt` |
| Ritual mundo antiguo | Copia real de `New World (1)`; `RESULT PASS`; huesos 3→0; 22 amatistas + 1 calcite; ajeno y hueso de jugador conservados; idempotente | `build/openworld-ritual-old-20261215.log`, `build/openworld-ritual-old-20261215/ritual-old-result.txt` |
| Compatibilidad mundo antiguo | Copia real; `RESULT PASS`; aldea/núcleo antiguos; sin aldeas nuevas; hashes de playerdata/datos intactos | `build/openworld-legacy-20261215.log`, `build/openworld-legacy-lab-20261215/legacy-result.txt`, `build/openworld-legacy-before.sha`, `build/openworld-legacy-after.sha` |
| Escaneo original | Read-only sobre 7483 chunks: 0 entidades con `DevilRpgGuardia` | `build/openworld-legacy-region-scan-20261215.txt` |
| Mundos nuevos | Sin `devilrpg_villages.dat`/`devilrpg_lairs.dat` | `build/openworld-freshworld-data-check-20261215.txt` |
| Cliente C2 | `gradlew -I build/openworld-client-lab-20261215-init.gradle runClient`; `EVAL verdict=PASS`, `RESULT FINISHED`; servidor integrado; 2 guardias; `GuardVillagerRenderer`; sin `devilrpg:aldea` | `build/openworld-client-20261215.log`, `build/openworld-client-lab-20261215/client-result.txt` |
| Spawns W4 | `gradlew -I build/openworld-spawn-client-lab-20261215-init.gradle runClient` en copia de `New World (1)`; `SPAWN_PASS`; `deltaZombies=3` dentro de la aldea antigua | `build/openworld-spawn-client-20261215.log`, `build/openworld-spawn-client-lab-20261215/client-spawn-result.txt` |
| Skills/minions S3 | `gradlew -PskillHarness=true -PisolatedSkillHarness=true -PskillGameDirectory=... runServer`; `SKILL_SERVER_HARNESS OK checks=27` | `build/openworld-skill-harness-20261215.log`, `build/openworld-skill-harness-20261215/report.txt` |

Los laboratorios y sus fuentes están bajo `build/` (ignorados por Git) y se conservan como evidencia; no son código de producción.

## 7. Riesgos, límites y pendientes

1. **UI específica de skills/minions en cliente:** S3 pasó en servidor (27 checks, incluida skill de minion) y el HUD de skills se vio en cliente, pero no se abrió la pantalla de skills/minions ni se renderizó un minion en cliente. C2 cubrió boot, HUD (ausencia de aldea y presencia de HUD de skills), render de guardias y cierre; el sonido de lore y los name tags antiguos no se auditaron en cliente. No fusionar hasta revisar esos puntos de UI/audio/name tags.
2. **W4 runtime:** verificado en cliente con 3 `AggressiveZombieEntity` nuevos dentro de la aldea antigua. Vex no tuvo intento en la ventana de 70 s (timer 20–120 s); no se midió `ThreatLevel`/`SpawnScaleProfile` de forma aislada, solo el spawner global real. `HordeManager.tick` no estaba cableado en la base y no se añadió.
3. **G3:** la reducción real de daño por escudo no se midió; sí `blocking=true` y el ataque/atribución. Añadir sonda de daño con atacante si se requiere evidencia cuantitativa.
4. **G5:** el mundo original no tiene guardias reales (0 entidades); la persistencia NBT se demostró con fixture. Si aparece un mundo con guardias antiguas, repetir la sonda de recarga sobre copia.
5. **Legacy cosmético:** los nombres flotantes antiguos con `\n` puestos por el mod pueden renderizar un glifo LF al no suscribirse `VillageNameTagSubscriber`; no se verificó en cliente. No afecta a aldeanos vanilla ni a guardias nuevas.
6. **Fachadas legacy:** `VillagerGuardGoal`, `VillageManager`, `VillageGenerator`, `LairManager`, `LairGenerator`, `Objective*`, mixins de aldea y clases de HUD/Diario permanecen por compatibilidad; no se borraron. Una limpieza futura debe actualizar harnesses/debug y pruebas antes de eliminarlas.
7. **Entrenamiento AFK:** se retiró la fuente activa; `DevilRpgGuardiaEntreno` persistido se conserva y cuenta para el progreso. No hay nuevo sistema de reclutamiento/entrenamiento; `GuardService.recruit` es el seam documentado.
8. **Rama:** publicada solo en `refactor/open-world-guards`; **no fusionar** hasta revisar la UI de skills/minions en cliente, el audio de lore/name tags y decidir la integración posterior.

## 8. Commits

| Commit | Contenido |
|---|---|
| `486b824a` | Paquete `guard/`, mixin de comercio, renderer y comprobaciones de guardia en `AggressiveZombieEntity` |
| `80febd6d` | Retirada de runtime de aldeas/guaridas/objetivos/HUD, neutralización legacy, ritual de amatista y reconciliación |
| `5d83139c` | `GuardProgressionPolicyTest`, `RitualLayoutPolicyTest` y registro en `policyTest` |
| Documentación | Este informe, informe focal y `NEXT-SESSION.md` |
