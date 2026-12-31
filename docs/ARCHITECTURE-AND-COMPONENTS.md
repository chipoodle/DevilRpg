# DevilRPG — arquitectura, componentes e inventario de implementación

**Actualizado:** 30-dic-2026.  
**Base técnica observada:** Minecraft 1.21.1, NeoForge 21.1.249, Java 21, Gradle 8.8, ModDevGradle 2.0.146.  
**Mod ID:** `devilrpg`.

Este documento sirve como mapa para extender el código sin duplicar sistemas ni reactivar mecánicas retiradas. Confirma siempre el código fuente actual antes de modificar una clase descrita aquí: los registros y clases legacy se conservan por compatibilidad aunque no tengan runtime activo.

## 1. Entrada del mod y registros

Clase principal: `src/main/java/com/chipoodle/devilrpg/DevilRpg.java`.

El constructor `@Mod("devilrpg")` registra los Deferred Registers y listeners principales. Los registros están divididos por responsabilidad:

| Registro | Archivo | Contenido |
|---|---|---|
| Bloques | `init/ModBlocks.java` | Bloques mágicos, plantas, Lore Stone, refugio y bloques legacy |
| Block entities | `init/ModEntityBlocks.java` | Persistencia/tick de plantas, SoulShieldVine, refugio y núcleo legacy |
| Ítems | `init/ModItems.java` | Mana Berry, Arcane Seed, eggs, items y comida |
| Entidades | `init/ModEntities.java` | Wolf/Bear/Wisps, amenazas custom, proyectiles y tipos legacy |
| Menús | `init/ModContainers.java` | Shelter crafting y Mountable Pet |
| Data attachments | `init/ModCapabilities.java` | Datos persistentes de jugador/minion y marca sync de guardia |
| Network | `init/ModNetwork.java` | Registro de payloads NeoForge |
| Creative tab | `init/ModCreativeTabs.java` | Elementos visibles; algunos registros legacy/internos se excluyen deliberadamente |
| Sounds / effects | `init/ModSounds.java`, `init/ModEffects.java` | Sonidos y efectos del mod |
| Config | `config/ConfigHolder.java`, `DevilRpgConfig.java` y asociados | Configuración cliente/servidor |

No crees un registro paralelo. Añade el nuevo DeferredHolder en el registro correcto y verifica su listener, propiedades, assets, traducción, creative tab y compatibilidad de IDs.

## 2. Estado de jugador y minion: NeoForge Data Attachments

El proyecto utiliza **NeoForge Data Attachments**, no debe suponerse que usa el antiguo sistema de Forge Capabilities. Los tipos se registran en `ModCapabilities.ATTACHMENT_TYPES`.

| Attachment / interfaz | Carpeta | Responsabilidad general |
|---|---|---|
| Player auxiliary | `capability/auxiliar` | Estado auxiliar, incluyendo expiración persistente del cooldown de Dome of Vines y sincronización del timestamp al cliente |
| Player experience | `capability/experience` | Experiencia y nivel/progresión |
| Player mana | `capability/mana` | Maná |
| Player minion | `capability/player_minion` | Listas UUID, minions almacenados/restaurados e inventario del Bear |
| Player skill | `capability/skill` | Árbol, puntos, niveles, loadout y NBT de skills |
| Player stamina | `capability/stamina` | Stamina |
| Tamable minion | `capability/tamable_minion` | Estado serializable por minion domesticable |
| Villager guard | `VILLAGER_GUARD` en `ModCapabilities` | Entero sync al cliente: 0 no guardia, 1 espadachín, 2 arquero |

Cada dominio de jugador suele tener interfaz, implementación y AttachmentType. Para ampliar persistencia, inspecciona cómo serializa `CompoundTag`, cómo se clona/adjunta al jugador, cómo se sincroniza y qué pruebas NBT la cubren. No cambies claves NBT ni UUID sin plan de compatibilidad.

### Minions — invariante importante

La pertenencia autoritativa es el UUID de las listas de `PlayerMinionCapability`; no la distancia al jugador ni `getOwner()!=null`. El dueño devuelto por una entidad es local a su nivel y puede quedar obsoleto tras cambiar dimensión. Antes de cambios en pertenencia, adopción, viaje o muerte/limpieza, lee [MINION-BEHAVIOR-CONTRACT.md](autonomous-village/MINION-BEHAVIOR-CONTRACT.md). No crees ramas por especie en el flujo común de viaje.

## 3. Skills: árbol declarativo + ejecutores Java + autoridad servidor

### 3.1 Fuente de definiciones

Árbol: `src/main/resources/assets/devilrpg/skills/root_complete.json`.

El JSON actual declara **38 nodos** en tres raíces:
- `summoning:root`
- `shapeshifting:root`
- `nature:root`

Los nodos contienen IDs estables, display/icon/title/image/frame, parent, capability, coste de recurso y nivel máximo. El campo `capability` se resuelve a `SkillEnum`; el árbol no es solo decoración de la pantalla: también alimenta las políticas server-side de acciones directas.

No cambies `id`, `capability`, `parent`, nivel máximo o costes sin revisar persistencia de `SkillEnum`, `SkillEnumLegacyMigration`, estados guardados, factory, payloads, UI y pruebas.

### Inventario exacto del árbol actual (38 nodos)

| Familia / raíz | IDs declarados en `root_complete.json` |
|---|---|
| Raíces (3) | `summoning:root`, `shapeshifting:root`, `nature:root` |
| Nature (13) | `nature:arcane_seed`, `nature:soulvine`, `nature:manaberry`, `nature:soulminervine`, `nature:soulshieldvine`, `nature:soulshieldvine_radius`, `nature:soulshieldvine_shelter`, `nature:blooming_sanctuary`, `nature:floras_vigor`, `nature:soullichen`, `nature:vinefleshpuppet`, `nature:mana_pool`, `nature:mana_regeneration` |
| Shapeshifting (7) | `shapeshifting:werewolf`, `shapeshifting:skin_armor`, `shapeshifting:werewolf_vitality`, `shapeshifting:werewolfhit`, `shapeshifting:charge`, `shapeshifting:block`, `shapeshifting:knockback_resistance` |
| Summoning (15) | `summoning:wolf`, `summoning:wolffrostbite`, `summoning:wolficearmor`, `summoning:bear`, `summoning:mountbear`, `summoning:warbear`, `summoning:minionvitality`, `summoning:wisparmy`, `summoning:wisphealth`, `summoning:wispregeneration`, `summoning:wisparcher`, `summoning:wispworker`, `summoning:wispcollector`, `summoning:wispstiletto`, `summoning:wispicespear` |

Caso de alias que requiere cuidado: el nodo `nature:vinefleshpuppet` enlaza a capability `vinefleshball`; el nombre visible/ID de árbol y la identidad de capability no son intercambiables. Las mejoras de refugio se encadenan `nature:soulshieldvine` → `nature:soulshieldvine_radius` → `nature:soulshieldvine_shelter`. Los nodos pasivos de radio/refugio tienen coste de maná cero y nivel máximo uno en el JSON actual.

### 3.2 Motor de ejecución

Piezas centrales:
- `util/SkillEnum.java`: identidad interna/compatibilidad.
- `skillsystem/AbstractSkillExecutor.java`: contrato común de ejecución y precondiciones.
- `skillsystem/SingletonSkillExecutorFactory.java`: mapa enum → ejecutor concreto.
- `skillsystem/AbstractSkillSeedsInInventoryExecutor.java`: reglas compartidas para habilidades vegetales que consumen semilla.
- `skillsystem/SkillCastPolicy.java`, `DirectSkillExecutionPolicy.java`, `SkillTreeSpendPolicy.java`, `PlantSeedConsumptionPolicy.java`: políticas puras.
- `skillsystem/server/SkillServerPolicy.java`: interpreta reglas directas declaradas en el JSON desde el lado servidor.
- `skillsystem/skillinstance/`: skills activos y ejecutores pasivos concretos.

Familias actuales:
- **Nature:** Arcane Seed, Soulvine, Mana Berry, Soul Miner Vine, Soul Shield Vine, su pasivo de radio y el pasivo de refugio, Blooming Sanctuary, Flora's Vigor, Soul Lichen, Vine Flesh Puppet, Mana Pool y Mana Regeneration.
- **Shapeshifting:** transformación Werewolf, Skin Armor, Werewolf Vitality, Werewolf Hit, Charge, Block y Knockback Resistance.
- **Summoning:** Soul Wolf, Soul Bear, Wisp Health, Wisp Archer y Worker Wisp, además de pasivos y mejoras de sus minions.

No inventes una nueva skill editando solo el JSON o solo el Java. Un skill funcional exige coherencia entre JSON, `SkillEnum`, factory, ejecutor, coste/recurso, handler de servidor, payload, datos persistidos, icono/traducción y pruebas.

### 3.3 Seguridad y red

`init/ModNetwork.java` registra payloads:
- Serverbound: `KeyboardSkillPayload`, `WerewolfAttackPayload`, `DirectSkillExecutionPayload`, `SkillPointSpendPayload`, `SkillLoadoutPayload`, `SkillSetRotatePayload`.
- Clientbound: `PlayerManaPayload`, `PlayerSkillTreePayload`, `PlayerExperiencePayload`, `PlayerAuxiliarPayload`, `PlayerMinionPayload`, `PlayerStaminaPayload`, `PotionPayload`.

El cliente solicita; el servidor valida y modifica el estado autoritativo. Para nuevos payloads define type/codec/handler y registra el sentido correcto en `ModNetwork`. No aceptes del cliente valores autoritativos de puntos, costes, nivel o estado del jugador.

## 4. Cliente: pantalla, HUD y render

- `client/gui/scrollableskillscreen/SkillScreen.java` y sus `SkillElement`, `SkillWidget`, `SkillTab`, `SkillProgress`, `SkillBackgroundManager`, `model/`: pantalla de árbol de skills.
- `client/gui/screen/MountablePetScreen.java`: pantalla de inventario/menú de minion montable.
- `client/gui/hud/ManaBarHudOverlay.java`: maná.
- `client/gui/hud/StaminaBarHudOverlay.java`: stamina.
- `client/gui/hud/MinionPortraitHudOverlay.java`: retratos de minions.
- `client/gui/hud/SkillsIconHudOverlay.java`: iconos/cooldowns de skills.
- `client/gui/hud/HealthBarRenderer.java`: renderer asociado a salud.
- `client/render/entity/`, `client/render/blockentity/`: modelos, capas y renderers.

`VillageHudOverlay.java` sigue presente como clase antigua, pero el overlay `devilrpg:aldea` está retirado/no registrado en la experiencia activa. No uses la presencia del archivo como autorización para restaurarlo. Los overlays activos fueron verificados en cliente real en el cierre open-world (mana, stamina, minion portrait y skill icons; sin overlay de aldea).

## 5. Entidades y combate

Tipos activos principales:
- Minions: `SoulWolf`, `SoulBear`, `SoulWispHealth`, `SoulWispArcher`, `SoulWispWorker`.
- Enemigos dinámicos: `AggressiveZombieEntity` y `AggressiveVexEntity` (su registry ID Vex sigue siendo `frost_vex` por compatibilidad).
- Proyectiles/efectos: Ice Spear y proyectiles de hielo/semillas/plantas existentes.

### Guardias

Carpeta `guard/`:
- `GuardIdentity`: marca NBT y sincroniza el tipo visible en cliente.
- `GuardLoadout`: conserva equipo existente y repone kit base si falta.
- `GuardProgression` + `GuardProgressionPolicy`: nivel por bajas/entrenamiento persistido y atributos.
- `GuardNavigation`: integración de navegación del aldeano con su combate.
- `GuardCombatGoal`: espadachín cuerpo a cuerpo con espada/escudo o arquero con arco/flechas.
- `GuardRuntimeEvents`: instala el comportamiento al cargar y vuelve a verificarlo cada 40 ticks en radio próximo a jugadores.
- `GuardService`: API de reclutamiento desacoplada y de instalación de runtime.

El combate actual no depende de `VillageManager`, `VillageGenerator`, almacenes, barracas ni `LairManager`; el simulador de aldeas retirado no debe reactivarse. Las guardias preexistentes con NBT válido se restauran. **El runtime aún no tiene una interfaz de reclutamiento**: `GuardService.recruit` es una API preparada y no comprueba procedencia, coste, dueño ni límite por jugador. El usuario aprobó el diseño nuevo de asentamientos militares y guardia compañero (27-dic-2026), sin aprobar automáticamente las fases posteriores ni las decisiones POR DEFINIR. Fase 0 PASS: `GuardRuntimeIntegrationTest` baseline cubre Villager/GoalSelector/NBT/equipo/bajas y seis entidades NBT recreadas (102 assertions); ampliación posterior PASS (214 assertions) vuelve a cargar cada guardia de ambas plantillas, restaura equipo/progresión/goal y verifica UUID/rol/puesto tras otro round-trip NBT. Este test headless no sustituye un save/reopen real de mundo; esa aceptación ya pasó por separado para worldgen natural en semilla 42 (tres UUID en Anvil y los mismos tres con `loadedFromDisk=true` tras reabrir). `GuardContractPolicyTest` cubre claves, sync, renderer vanilla delegado, mixin y constantes (36 assertions). Fase 1 COMPLETA en criterios medibles: `MilitarySettlementWorldgenContractTest` PASS (166 assertions), distribución real `random_spread` PASS (40,386 assertions, ocho semillas, 13,448 candidatos), cinco localizaciones naturales y 17 `StructureStart` serializados en tres muestras. En la cuadrícula local 5×5 de semilla 42, el gap mínimo observado entre bounding boxes de regiones adyacentes fue 1,088 bloques; es una muestra, no una garantía global. Ambas plantillas se materializaron físicamente en copias de semilla 42: `core_spruce` (9 chunks full, 2,100 bloques no-aire) y `core_dark_oak` (4 chunks full, 2,262 bloques no-aire). Las distancias 497, 1,767 y 416 son horizontales desde spawn, no separación inter-asentamiento. Todas las clases de la matriz `policyTest` se ejecutaron sin fallos en dos segmentos, pero la invocación agregada agotó 900 s y no se registra como PASS. Pendiente: ampliar biomas/relieve, medir exclusiones y solapamientos con más estructuras vanilla, inspección cercana/interiores y comparación del renderer guardia/aldeano. La persistencia natural 3/3 ya pasó en semilla 42: chunk unload a Anvil y reapertura con los mismos UUID (`loadedFromDisk=true`). No asumir que reclutamiento, ownership, seguimiento, equipo administrable ni árboles de clase existen; no implementar resurrección hasta confirmación expresa. Informes: [Fase 0](autonomous-village/GUARD-SETTLEMENTS-PHASE-0-AUDIT-2026-12-27.md), [Fase 1](autonomous-village/GUARD-SETTLEMENTS-PHASE-1-WORLDGEN-2026-12-28.md), [diseño](autonomous-village/GUARD-SETTLEMENTS-AND-COMPANION-DESIGN.md) y [bitácora](autonomous-village/GUARD-SETTLEMENTS-AND-COMPANION-IMPLEMENTATION-LOG.md). D-014 conserva el contexto histórico; D-015 registra la decisión nueva.

**Límite de lo que existe en código:** no hay package/registro de settlement, structure_set/template, componente de owner/companion, modo de seguimiento, menú de equipamiento ni árbol de compañero en esta base. `GuardCombatGoal` posee flags MOVE/LOOK y está activo mientras la entidad sea guardia; no se debe añadir un follow goal paralelo sin arbitraje. `GuardLoadout.ensureBaseline` se ejecuta durante el combate y puede reemplazar equipo que no sea del rol histórico; separar esa política antes de permitir inventario administrado. La progresión histórica de guardias obtiene su tope del `AggressiveZombieSpawnProfile`, por lo que no debe reutilizarse como progresión del compañero. Las secciones de arquitectura sugeridas en el diseño son destino futuro, no inventario actual.

### Worldgen de asentamientos militares (Fase 1, prototipo)

Los recursos iniciales de worldgen viven en el namespace DevilRPG y no alteran `minecraft:villages`:

- `data/devilrpg/worldgen/structure/military_settlement.json`: Jigsaw raíz `devilrpg:military_settlement`; tras el retoque usa `start_height: -3`, `step: top_layer_modification` (después de la decoración vegetal) y `terrain_adaptation: beard_thin`.
- `data/devilrpg/worldgen/structure_set/military_settlements.json`: `random_spread`, spacing 80 / separation 40, exclusión declarada de `minecraft:villages`.
- `data/devilrpg/worldgen/template_pool/military_settlement/main.json`: pool de dos plantillas completas.
- `data/devilrpg/tags/worldgen/biome/has_structure/military_settlement.json`: **17 biomas** tras la ampliación aprobada del 30-dic-2026 (llanuras, bosques, taigas, sabana/altiplano, pradera y cerezal; ver [BIOME-TAG-EXPANSION-2026-12-30.md](autonomous-village/BIOME-TAG-EXPANSION-2026-12-30.md)).
- `data/devilrpg/tags/worldgen/structure/military_settlements.json`: tag de estructuras para la consulta del más cercano con `ServerLevel.findNearestMapStructure`.
- `data/devilrpg/structure/military_settlement/`: NBT de **49×24×49** con piso común en y=3, cimentación y=0..2, aire explícito y=4..23, muralla octogonal de 4 bloques con pasarela en y=10, parapeto, dos escaleras con aterrizaje, salón norte, dos alas, dos cobertizos, plaza, puerta sur con arco y tres guardias persistentes. Las plantillas no guardan hogares de patrulla locales.

**Asentamiento inicial garantizado y mapa de invocación (implementado y validado, 30-dic-2026):** `StarterSettlementPlacementPolicy` genera 16 offsets deterministas en el anillo 200–600 y ordena preferido (tierra seca del tag) → reserva (tierra seca fuera del tag o relieve desigual) → agua solo si no hay tierra seca candidata. `StarterSettlementSavedData` persiste armado/ancla/centro por mundo; `StarterSettlementManager` valida bbox real de piezas, bioma, agua, solapamientos y materializa el `StructureStart` real. Tras el retoque: `SETTLEMENT_FLOOR_OFFSET=3` alinea el piso local y=3 con el heightmap; en tierra añade una falda de piedra de 12 bloques bajo el octógono (el beardifier no actúa en el camino del inicial); en agua construye una isla con superficie en el piso de la plantilla, radio **39** y muelle de 6 bloques, con `WATER_ISLAND_MARGIN=24`. `StarterSettlementRuntimeEvents` termina el inicial tras el login; `SettlementMapGrant` crea un `filled_map` vanilla zoom 4 con centro exacto y marcador `TARGET_X` dentro del área pintada. `LoreStoneBlock.grantFirstReadLevelUp` conserva el punto extra y llama al mapa después; con `generateStructures=false` no hay mapa y se registra/avisa. `RitualCircleGenerator.generate` devuelve si creó el ritual para armar solo mundos nuevos. Documento de diseño/checklist: [STARTER-SETTLEMENT-AND-INVOCATION-MAP-DESIGN-2026-12-30.md](autonomous-village/STARTER-SETTLEMENT-AND-INVOCATION-MAP-DESIGN-2026-12-30.md).

**Retoque del asentamiento militar y patrulla de guardias (implementado y validado, 30-dic-2026):** el informe es [MILITARY-SETTLEMENT-RETOUCH-AND-GUARD-PATROL-2026-12-30.md](autonomous-village/MILITARY-SETTLEMENT-RETOUCH-AND-GUARD-PATROL-2026-12-30.md). La plantilla 49×49 nivelada y la muralla transitable se describen arriba. En los guardias, `GuardPatrolHome` persiste un hogar en **coordenadas del mundo** con las claves nuevas `DevilRpgGuardiaHogarX/Y/Z`; `GuardService.installGuardRuntime` llama a `ensureHome` (ancla una sola vez a los guardias sin hogar, nunca lo sobrescribe). `GuardPatrolPlanner.reachableTargets` es un BFS puro al mismo nivel de pies (radio 10) que impide a un guardia de muralla bajar a tejados/patio o al del patio subir escaleras. `GuardCombatGoal` (prioridad 3, único dueño de `MOVE`/`LOOK`) ejecuta idle 30–90 ticks, caminata con timeout 200 ticks, regreso al hogar si se aleja más de 14 bloques o cambia de nivel, y ancla temporal si el hogar es inalcanzable; el bloque de combate con enemigo queda igual. `SettlementRetouchCaptureProbe` y `GuardPatrolRuntimeProbe` son sondas opt-in de cliente/servidor para capturas y patrulla; no participan del gameplay normal.

Las entidades guardia usan `NeoForgeData` con las claves históricas de `GuardTags`; la integración `GuardRuntimeEvents` debe reconocerlas al aparecer y reinstalar goal/equipo sin duplicación. Tests: `MilitarySettlementWorldgenContractTest` (**544** assertions), `StarterSettlementPlacementPolicyTest` (312), `StarterSettlementSavedDataTest` (19), `GuardRuntimeIntegrationTest` (**249** assertions; baseline inicial 102), `GuardContractPolicyTest` (**43** assertions) y `MilitarySettlementPlacementDistributionTest` (40,386 assertions / ocho semillas / 13,448 candidatos). Cinco mundos de semillas distintas contienen `StructureStart` serializados; además, se observaron cinco starts en una partida multipunto remota y siete en una cuadrícula local de regiones vecinas. El menor gap local observado entre bounding boxes fue 1,088 bloques. La materialización física de ambas plantillas está verificada después de completar nueve chunks (`core_spruce`) y cuatro (`core_dark_oak`); falta adaptar a más biomas/relieves y ampliar la comprobación de exclusiones. No es aceptación final de toda Fase 1: siguen pendientes terreno, exclusiones adicionales, distancias entre estructuras aceptadas y revisión visual. La persistencia natural 3/3 tras descarga de chunk y reapertura ya está PASS en semilla 42. Consultar [informe Fase 1](autonomous-village/GUARD-SETTLEMENTS-PHASE-1-WORLDGEN-2026-12-28.md). **Muestreo 3D ampliado (30-dic-2026, MEDIDO):** con `tools/worldgen/structure_overlap_audit.py` se auditaron 55 mundos de laboratorio existentes y 3 semillas nuevas headless (`1000003`, `424242`, `20261231`; 99 candidatos `random_spread`): 8 semillas con starts militares, 30 starts militares únicos, 0 intersecciones 3D con estructuras vanilla, gap 3D mínimo 18.0 bloques (mineshaft subterráneo bajo huella en la semilla 424242). Solo se compararon starts vanilla dentro de ±6 chunks del start militar en las semillas nuevas (11 de 741); la exclusión declarativa sigue siendo únicamente `minecraft:villages` y no se modificó el placement. La Fase 1 quedó COMPLETA en criterios medibles el 30-dic-2026; el tag se amplió posteriormente a 17 biomas y se validó en tres semillas frescas (ver [BIOME-TAG-EXPANSION-2026-12-30.md](autonomous-village/BIOME-TAG-EXPANSION-2026-12-30.md)). Informe: [GUARD-SETTLEMENTS-OVERLAP-SAMPLING-2026-12-30.md](autonomous-village/GUARD-SETTLEMENTS-OVERLAP-SAMPLING-2026-12-30.md). La matriz existente de precisión del arquero (12 ensayos en supervivencia, 1000 HP) está documentada como MEASURED, no como aceptación de balance/tiempo de baja, en [GUARD-COMBAT-RUNTIME-ACCEPTANCE-2026-12-29.md](autonomous-village/GUARD-COMBAT-RUNTIME-ACCEPTANCE-2026-12-29.md) §7. **Cierre de criterios de Fase 1 (30-dic-2026, tarde):** interior a nivel de suelo y circulación PASS (10 estaciones, 9 capturas aceptadas; flood-fill 391/414 con puertas/portones abribles mediante `tools/worldgen/settlement_walkability_audit.py`); round-trip natural `core_spruce` PASS en semilla 1000003 (3 guardias con UUID/roles/puestos/equipo y `loadedFromDisk=true` en otro JVM); 5 biomas cubiertos por los 15 starts nuevos; matriz de tiempo de baja del arquero contra Zombie de 20 HP en supervivencia (8/9 bajas por flecha del arquero, TTK mediano 61.5/36.9/14.8 s a 7/12/15.5 bloques, 0 daño ajeno); persecución de `AggressiveZombieEntity` PASS en fixture con LOS (zombie ordinario `worldSiegeIndex=-1` a 28.35 bloques adquiere objetivo en tick 20 y cierra a 17.66 bloques) con la sonda opt-in `AggressiveZombiePursuitRuntimeProbe`. Informes: [PHASE1-INTERIOR-ROUNDTRIP-AND-ARCHER-TTK-2026-12-30.md](autonomous-village/PHASE1-INTERIOR-ROUNDTRIP-AND-ARCHER-TTK-2026-12-30.md) y [AGGRESSIVE-ZOMBIE-PURSUIT-RUNTIME-2026-12-30.md](autonomous-village/AGGRESSIVE-ZOMBIE-PURSUIT-RUNTIME-2026-12-30.md). Fase 1 cerrada en sus criterios de aceptación medibles; queda como decisión de producto no aprobada ampliar el tag de biomas; Fases 2/3 y resurrección sin iniciar.

### Minions y Worker Wisp

La pertenencia/almacenamiento común vive en `PlayerMinionCapabilityImplementation`. El Worker Wisp incorpora tareas y contratos en `agent/`, `entity/goal/` y `SoulWispWorker`. Sus tareas abarcan tala, recolección, cultivo y minería según contratos. Reutiliza planificación y navegación existente; no añadas un segundo planificador ni un segundo dueño de movimiento. Lee contratos Worker antes de tocar tareas, inventario o recursos.

**Composición concreta del Worker Wisp:** `SoulWispWorker` determina su profesión desde la herramienta de la mano principal (`WispWorkerProfession`); `SoulWispWorkerGoal` coordina en un único goal las acciones del oficio para evitar que goals de fases se pisen. El inventario interno tiene nueve slots y se serializa en NBT junto con cuotas de plantones y sus timestamps; la mano secundaria solo refleja visualmente la primera pila no vacía. El pasivo Wisp Stiletto habilita espada/TNT; Wisp Collector influye en la entrega del excedente. No dupliques inventario, cuotas, controlador ni autoridad de movimiento. Para cambios de trabajo, recolección, entrega o persistencia, consulta `WORKER-WISP-CONTRACT.md`, `WISP-WORKER-LUMBERJACK-COLLECTOR.md`, `WORKER-WISP-SPIRAL-COMBAT-CONTRACT.md` y `WISP-STILETTO-PASSIVE.md` desde el índice documental.

### Navegación dirigida del Aggressive Zombie

`AggressiveZombieEntity` crea y actualiza un `entity/nav/NavExecutor`. Para esta entidad, `NavExecutor` es la única autoridad de movimiento dirigido: mantiene estado/rutas, aplica límites de planificación, decide transiciones de terreno y emite los comandos a `Mob.getNavigation()` (PathNavigation vanilla actúa como actuador físico). Los goals de combate/persecución/retirada deben presentar o limpiar objetivos tácticos mediante la API de `NavExecutor`; no deben iniciar una ruta paralela ni llamar directamente a `getNavigation().moveTo(...)` desde esos goals. La lógica de movimiento está acompañada por políticas pequeñas (`NavPlanner`, `NavGraphSearch`, `NavRoute`, `NavRecoveryController`, `NavPlanningTickBudget`, políticas de escalera/caída/BREAK/BUILD/invalidación/recuperación) y pruebas puras bajo `src/test/java`.

Este contrato es específico de la navegación dirigida de `AggressiveZombieEntity`; **no es una regla global para todas las entidades**. Soul Wisps y otros mobs conservan goals de seguimiento/trabajo con su propio `PathNavigation` vanilla. `ForestryNavigationGateway` es una puerta optativa para comandos seleccionados del subsistema Forestry; `OFF` es su modo predeterminado, no planifica rutas ni sustituye la navegación vanilla. Antes de tocar estas áreas, inspecciona call sites reales y los contratos específicos.

La presencia de clases y pruebas de `A2`/`C4` en `entity/nav`, `src/test` o `tools/` no reactiva el asedio ni su aceptación histórica: el sistema de aldeas/asedios está retirado del juego activo. `NavExecutor` permanece como componente de navegación dirigida del Aggressive Zombie; no revivas objetivos, oleadas o criterios antiguos solo para satisfacer una matriz archivada.

## 6. Spawns y dificultad abierta

- Tick: `eventsubscriber/common/CustomSpawnerTickHandler.java`, `ServerTickEvent.Post`.
- Motor por nivel: `spawner/CustomSpawner.java`.
- Reglas registradas actualmente en el Overworld: `AggressiveZombieSpawnRule`, `AggressiveVexSpawnRule`.
- Contrato extensible: `CustomSpawnRule` define entidad, intervalo, probabilidad, posición candidata, límites vivos y configuración.
- Perfiles: `spawnprofile/SpawnScaleProfile.java`, `AggressiveZombieSpawnProfile`, `AggressiveVexSpawnProfile`, `SpawnProtectionPolicy`, `SharedSpawnReferencePolicy`.
- Amenaza temporal: `survival/ThreatLevel.java`.

La posición geográfica usada para escalar atributos de ambas entidades se captura desde `ServerLevel.getSharedSpawnPos()` al posicionarlas; no depende del jugador más cercano ni de su cama. Cada `SpawnScaleProfile` mantiene `threatFullHours` y `maxThreatExtraDifficulty`; `combinedScaleFactor(distance, threat)` unifica ambos componentes y `maximumScaleFactor()` expone el límite para progresión de guardias. El multiplicador global extra de amenaza fue retirado. Zombie/Vex conservan +80%; Cultivator y guardias usan el perfil Zombie. El Vex añade veto de zona protegida duro en su posición real de aparición. El detalle y la evidencia están en [WORLD-GLOBAL-DIFFICULTY-AND-SPAWNPROFILE-DESIGN.md](autonomous-village/WORLD-GLOBAL-DIFFICULTY-AND-SPAWNPROFILE-DESIGN.md).

**Distinción de referencias en el código actual:**
- `AggressiveZombieSpawnRule.getSpawnChance` evalúa el intento por jugador usando la distancia de la posición actual del jugador a `PlayerAuxiliaryCapability.anchorPoint`. El evento `CommonForgeInteractionEventSubscriber.onEntitySpawn(Player)` inicializa ese anchor con `ServerLevel.getSharedSpawnPos()`. Si falta el anchor, la regla conserva un fallback a `cap.getSpawnPoint()` (spawn personal); ese fallback es solo para la probabilidad de intento, no para el escalado de atributos de la entidad, que usa directamente el spawn compartido. La ruta normal establece el anchor al entrar el jugador; la contingencia de fallback no se ha reproducido como defecto.
- `AggressiveVexSpawnRule` calcula la probabilidad y el veto de posición con distancia horizontal al spawn compartido, y la entidad repite la puerta final en `finalizeSpawn`.
- `AggressiveZombieSpawnRule.findSpawnPosition` todavía llama `VillageManager.estaProtegida`, pero esa función retorna `false` salvo que se active explícitamente `-Ddevilrpg.legacyVillageRuntime=true`; en el runtime normal no conserva un sello/protección de aldeas. Esto no reactiva las aldeas retiradas.

No fusiones probabilidad, elección de posición, veto final y escalado de atributos en una sola semántica sin analizar la regla concreta. Si se propone eliminar el fallback de probabilidad del zombi, primero demuestra una ruta real donde no se inicializa `anchorPoint`; hoy es una hardening opcional, no un defecto confirmado.

## 7. Plantas mágicas y políticas compartidas

Bloques y BlockEntities principales:
- Arcane Seed Plant y `ArcaneSeedPlantBlockEntity`.
- Mana Berry Bush y `ManaBerryBlockEntity`.
- Blooming Sanctuary y `BloomingSanctuaryBlockEntity`.
- Soul Vine, Soul Miner Vine, Soul Shield Vine, Soul Lichen.
- Enredaderas decorativas del refugio temporal.

Políticas relevantes en `block/` y `blockentity/`:
- `PlantSoilPolicy`: suelos permitidos.
- `PlantPlacementPolicy`: posición de colocación, incluida parcela/farmland.
- `FarmlandFertilityPolicy`: comportamiento de fertilidad compartido.
- `PlantLifetimePolicy`: vida útil con tiempo del mundo y reloj real.
- `SoulLichenOwnerPolicy`: reglas de propiedad para lichen.
- `PlantSeedConsumptionPolicy`: precedencia de Arcane Seed y fallback a semillas vanilla.

Blooming Sanctuary fertiliza/favorece crecimiento en cinco capas verticales Y±2 bajo su contrato validado. Flora's Vigor complementa la interacción con plantas según su contrato. No reabras el aura como pendiente: tiene evidencia runtime PASS del 22-dic-2026.

## 8. Refugio temporal y escudo

El refugio amplía `SkillSoulShieldVine`; no es una segunda habilidad ni un sistema global de refugios.
- La capacidad de refugio se desbloquea con el nodo `nature:soulshieldvine_shelter`.
- `SoulShieldVineShelterPolicy` concentra las políticas y duración.
- La expiración del cooldown de 12,000 ticks se serializa en `PlayerAuxiliaryCapability`; el gate ocurre antes del consumo de recursos.
- `TemporaryShelterBlockEntity` guarda UUID de invocación, tiempo de creación de mundo/real y duración; retira los bloques temporales al expirar.
- `ShelterCraftingTableBlock` extiende `CraftingTableBlock`.
- `ShelterCraftingMenu` extiende `CraftingMenu`, usa `ContainerLevelAccess` y valida el bloque temporal; hereda slots, recetas, resultado y QUICK_MOVE vanilla. En cliente se usa `CraftingScreen` vanilla.
- `ShelterBedBlock` conserva interacción de `BedBlock` donde las camas funcionan y bloquea la explosión en dimensiones donde no funcionan.
- `ShelterGlowVineBlock` ilumina a nivel 14.
- Los bloques temporales no tienen drops de aprovechamiento; sus entidades comparten la política de expiración.

Evidencia runtime: la mesa abre, la pantalla vanilla conserva 46 slots durante 40 ticks, una receta `OAK_LOG → 4 OAK_PLANKS` produce resultado, QUICK_MOVE mueve la salida y consume el ingrediente, y cierre normal iniciado por cliente. Además, una prueba de dos procesos dedicados reabrió el mismo mundo y pasó 11 checks de persistencia: mesa, ambas mitades de cama, luces/muebles, BlockEntities, UUID/metadata y expiración sin drops. El sueño también fue validado: `ServerPlayer` conectado, estado vanilla de noche, interacción `SUCCESS`, `sleeping=true` y ambas mitades ocupadas (`SHELTER_BED_SLEEP_CLIENT_RUNTIME PASS checks=8`). El rechazo anterior pertenecía al probe FakePlayer antes de que el mundo reflejara la noche. La dificultad compartida también pasó una aceptación TCP real (`TCP_MULTIPLAYER_DIFFICULTY_RUNTIME PASS checks=10`): `TcpClientB` y `TcpClientA` entraron simultáneamente al servidor dedicado, ambos con conexiones Netty abiertas. Dos zombies a 1,000/2,000 bloques del spawn compartido tuvieron vidas máximas 20.6404194/31.2322097 conforme al perfil. Se invocó el método productivo one-shot del snapshot; en esa prueba los mobs reportaron `aiStep=0`, por lo que no acreditaba ticking natural. Esa brecha quedó cerrada por `DISTANT_NATURAL_AI_RUNTIME PASS checks=22`: dos clientes TCP reales en regiones a ~3,060–3,080 bloques del spawn compartido, Zombie y Vex junto a cada jugador, chunks entity-ticking y 120 ticks naturales por entidad; se verificaron objetivos y atributos de perfil sin tickets forzados ni invocación manual de `aiStep`. El fixture FakePlayer sigue siendo evidencia server-side separada. Detalle: [aceptación runtime 27-dic](autonomous-village/RUNTIME-ACCEPTANCE-2026-12-27.md), [pruebas unattended](autonomous-village/TESTING-UNATTENDED-RUNTIME.md), [validación runtime dedicada base](autonomous-village/DEDICATED-SERVER-RUNTIME-VALIDATION-2026-12-26.md) y [el plan de correcciones](PLAN-CORRECCIONES-REFUGIO-Y-ESCUDO-2026-12-24.md).

## 9. Ritual y Lore Stone

- `RitualCircleGenerator`/políticas de layout construyen el círculo de inicio.
- `LoreStoneBlock` conserva la activación narrativa/recompensa por jugador y la compatibilidad de estructuras antiguas.
- `RitualStoneInteractionSubscriber` permite activar el centro tocando cualquier celda de amatista/calcita del obelisco y redirige a la Lore Stone central.
- La parte ornamental utiliza bloques vanilla, con amatista y calcita; ya no se colocan los huesos del diseño anterior.
- La reconciliación de mundos antiguos debe ser idempotente y preservar bloques/objetos ajenos.

## 10. Persistencia, compatibilidad y legado

No borres registros ni IDs antiguos sin plan de migración. Hay clases como `VillageManager`, `LairManager`, `VillageCoreBlock`, `LairCoreBlock`, `SculkSealBlock`, `VillageHudOverlay` y componentes de aldeas/guaridas aún presentes o registradas. Parte de esos tipos se mantiene para poder cargar mundos y bloques viejos, pero no se ejecuta su ciclo de juego activo. `ModCreativeTabs` excluye intencionalmente elementos estructurales/legacy.

Antes de remover una clase:
1. busca call sites y referencias de registro;
2. revisa NBT/registry IDs/assets/recetas y partidas antiguas;
3. determina si su runtime está desactivado o si aún presta una función común;
4. escribe migración si corresponde;
5. ejecuta pruebas de carga/persistencia en copia desechable;
6. solo entonces plantea retirar el registro/clase.

## 11. Extender el proyecto sin duplicar arquitectura

### Nuevo skill
1. Diseña nodo y prerequisitos en `root_complete.json`.
2. Revisa enum/alias y migración en `SkillEnum`/legacy migration.
3. Añade ejecutor o pasivo y regístralo en `SingletonSkillExecutorFactory`.
4. Implementa política pura cuando tenga reglas de coste/recursos/estado.
5. Mantén el servidor como autoridad; payload y `ModNetwork` solo si el flujo lo requiere.
6. Actualiza UI/display, iconos, traducciones y recursos.
7. Añade pruebas de política, integración de capability/NBT y, si afecta UI, validación cliente real.

### Nuevo enemigo custom
1. Añade entidad y registry holder en `ModEntities`.
2. Registra atributos/spawn placements en eventos de inicialización.
3. Añade `CustomSpawnRule` e inscripción en `CustomSpawnerTickHandler` solo si la criatura debe aparecer automáticamente.
4. Añade perfil, protección y escalado; no dupliques fórmulas en entidad y regla.
5. Añade traducciones, modelo/texturas, egg/creative tab si corresponde.
6. Mantén IDs persistidos; añade pruebas de política, NBT y runtime.

### Nuevo bloque / BlockEntity
1. Añade `ModBlocks` y, si corresponde, `ModEntityBlocks`.
2. Implementa BlockEntity NBT/tick con servidor como autoridad.
3. Añade block item si el diseño lo requiere, traducciones, blockstate, modelo, textura, sonido y creative tab.
4. Añade renderer solo si el bloque necesita animación/render de entidad.
5. Añade pruebas de política y persistencia; runtime con copia desechable si la interacción lo exige.

### Cambio en minions
No extiendas estas recetas genéricas sin leer primero `MINION-BEHAVIOR-CONTRACT.md` y los contratos Worker. La compatibilidad de UUID, propietario, inventario, serialización y cambio de dimensión es prioritaria.

## 12. Layout de pruebas

- `src/test/java`: pruebas de políticas/clases Java con entrypoints `main`.
- `src/foodTest/java`: pruebas de Food Economy/NBT.
- `src/villageTest/java`: integración de persistencia NBT/SavedData con clases reales de Minecraft; sus nombres históricos no significan que se active el sistema de aldeas.
- `src/skillTest/java`: árbol, ejecutores, capability y NBT de skills.
- `tools/poi/PoiPersistenceReport.java`: pruebas autónomas de lógica POI.
- `build.gradle`: define los source sets y tareas JavaExec; no asumas JUnit.

Los gates y evidencias actuales están en [PENDIENTE.md](PENDIENTE.md), [STATIC-ANALYSIS.md](STATIC-ANALYSIS.md) y [TESTING-UNATTENDED-RUNTIME.md](autonomous-village/TESTING-UNATTENDED-RUNTIME.md).
