# CHECKPOINT VIGENTE — OPEN-WORLD GUARDS (19-dic-2026, rama principal `feature/autonomous-village`)

## Addendum de continuidad — permisos Windows/9p y auditoría (19-dic-2026)

- Causa del fallo de recursos: el montaje Windows/9p exponía carpetas fuente como `0777`, y `build/resources/main` conservaba permisos heredados `0777`. La tarea `processResources` ya normaliza archivos y directorios de salida mediante `filePermissions`/`dirPermissions`; no se alteró `src/` con chmod recursivo.
- Tras reconstruir la salida, `build/resources/main` quedó con directorios `0755`. Validación registrada: A2 policy PASS (14 aserciones), C4 policy PASS (32) y `policyTest` exit 0. Esto no equivale a una nueva campaña Minecraft A2/C4 de 12.000 ticks.
- Qwen4 fue comprobado como conectado, pero sus tres revisiones read-only de esta configuración terminaron en timeout o respuesta incompleta. No se atribuye auditoría técnica a Qwen para el cambio de permisos.
- Se revalidó la semántica A2: `entraronPerimetroEver` registra el radio exterior 71; `dentroParedAhora` usa el radio 62. El criterio aprobado mide alcanzar el radio exterior y no demuestra cruce físico del muro. No se cambió el contrato.
- Informe detallado: `2026-12-19-9P-RESOURCE-PERMISSIONS-AND-CHECKPOINT.md`.
- HEAD comprobado antes de esta actualización: `73d431b0438968b7d504f62322f8e9f04ca1b53f`; árbol limpio y sincronizado con `origin/feature/autonomous-village` antes de documentar.

## Última verificación integral (19-dic-2026)

- **Recompilación tras alternar salidas:** `MissionDestination.class` y `MissionDestination$CellTest.class` faltaban en `build/classes/java/main` tras compilar con destino aislado. `gradle compileJava --rerun-tasks` reconstruyó la salida normal sin `clean` (exit 0, job `c4d12385-673a-4251-8c11-6ddf52e95fcb`, 1m43s). Tras alternar builds A2N/skill aislados, forzar esa recompilación antes del gate normal.


- **Gate Gradle completo PASS (Java 21 / wrapper 8.8):** `compileJava`, `compileTestJava`, `policyTest`, `skillCapabilityTest` y `villagePersistenceTest` finalizaron con `BUILD SUCCESSFUL`, exit 0. Evidencia AegisDesk job `e31db5e9-7835-4503-9df9-4639691c58ce` (8m35s).
- **Regresiones confirmadas:** `A2_ACCEPTANCE_POLICY_TEST` 24 aserciones; `A2_C4_ACCEPTANCE_POLICY_TEST` 32; `MINION_HEALTH_PRESERVATION_POLICY_TEST` 9; `SKILL_CAPABILITY_INTEGRATION_TEST` 443; `VILLAGE_PERSISTENCE_INTEGRATION_TEST` 648. La repetición del gate `policyTest` tras retirar la invocación C4 duplicada también fue PASS (job `f08f5850-bdb7-46d7-9347-5b7c03aa61cf`, 6m21s).
- **A2/C4 source-set fix:** las políticas puras ahora están en `entity.nav.A2AcceptancePolicy` y `world.A2C4AcceptancePolicy`, fuera del paquete `debug` que el build normal excluye. Ambos harnesses (`src/main/java/.../debug/A2NavHarness.java` y `tools/a2n/A2NavHarness.java`) llaman las políticas canónicas. A2 deriva `aliveInside` y `observed` desde observaciones no nulas por atacante, rechaza slots nulos y valida `6 <= entered <= 8` y `entered >= aliveInside`. El arnés canónico `tools/a2n` compiló con `-Pa2nDiagnostics=true -Pa2nPopulationQueryHarness=true compileJava`, exit 0 (job `4fb0a5f9-de4c-41f2-9bab-859e95d7d873`). **Nota geométrica pendiente de criterio:** `entraronPerimetroEver` se activa con radio 71 (`R_RADIO_ALDEA`), mientras `dentroParedAhora` usa radio 62 (`R_RADIO_ANILLO`). Se conserva la telemetría aprobada, pero criterio 2 mide llegada al radio 71, no prueba independiente de cruce físico del anillo 62; cualquier cambio requiere revisar el contrato aprobado. Detalle: `2026-12-19-A2-C4-POLICY-SOURCESET-REMEDIATION.md`.
- **Salud minion:** se fortaleció el caso de nuevo máximo inferior para comprobar el resultado exacto 13.0 (déficit absoluto 2), no solo un límite superior. Solo cambió el test; no se alteró producción ni comportamiento de minions.
- Advertencias JNA/OSHI al leer NBT corresponden al informe de hardware; la prueba siguió hasta 648 aserciones PASS. No se ejecutó una nueva campaña A2/C4 en cliente/servidor real en esta pasada; los tests de políticas no sustituyen el runtime de 12.000 ticks.
- **Avisos de progresión de guardias corregidos y validados (19-dic):** `GuardProgressionPolicy.levelIncreased` compara el nivel derivado de bajas + entrenamiento persistido antes/después. `addKill` y `addTraining` registran la subida solo al cruzar el nivel real e indican la causa. La curva, NBT y atributos no cambiaron. Las regresiones puras cubren falso positivo, aviso omitido, límite exacto de entrenamiento, progreso combinado y fronteras de bajas. Qwen4 auditó el defecto de forma read-only; el listener `LivingDeathEvent` mantiene ramas excluyentes para melee/proyectil. `compileJava compileTestJava policyTest` terminó con exit 0, build successful (job `8c94589d-bc45-4a0c-916a-8723b8865a05`); A2 24, C4 32 y `GUARD_PROGRESSION_POLICY_TEST: OK`. Gate adicional `skillCapabilityTest villagePersistenceTest`: 443 y 648 aserciones PASS. Detalle: `GUARD-PROGRESSION-LEVEL-NOTIFICATION-REMEDIATION-2026-12-19.md`.
- **Delegación Qwen4:** se utilizó como auditor read-only de A2/C4 y progresión de guardias. Sus hallazgos se contrastaron con `build.gradle`, ambos harnesses y los criterios aprobados. Qwen recibió texto del código, no tuvo acceso al workspace ni ejecutó comandos.



> **Rama única (19-dic-2026):** el usuario pidió mergear a la rama principal y dejar una sola rama de
> trabajo. `feature/autonomous-village` (default de `origin/HEAD`; no existe `main`/`master`) es
> ahora la única rama local y contiene todo el trabajo; `refactor/open-world-guards` y
> `docs/open-world-guards-redesign` se eliminaron tras quedar integradas por fast-forward. Detalle y
> evidencia en `BRANCH-CONSOLIDATION-2026-12-19.md`.

- **Consolidación de ramas (19-dic 16:05):** el usuario pidió mergear a la rama principal y dejar una sola rama de trabajo. `feature/autonomous-village` (default; no hay main/master) contiene todo; `refactor/open-world-guards` y `docs/open-world-guards-redesign` (locales, ya integradas) se eliminaron y las ramas remotas de trabajo `origin/refactor/open-world-guards` / `origin/docs/open-world-guards-redesign` se retiraron tras el fast-forward. Queda solo `feature/autonomous-village` como rama local, sincronizada con origin. Flujo actual: sin ramas temáticas locales nuevas por defecto (ver `BRANCH-CONSOLIDATION-2026-12-19.md` y `DEVELOPMENT-BRANCH-WORKFLOW.md`). Las ramas remotas históricas de otras tareas (ya integradas) y `origin/fix/soul-wolf-health-persistence` (sin fusionar, ajena) no se tocaron.
- **Bloque de guardias/runtime/ritual (15-dic):** implementado en la rama temática y **ya integrado**
  en `feature/autonomous-village` (base `dc665721`; commits de código `486b824a` (guardias),
  `80febd6d` (retirada/ritual), `5d83139c` (pruebas); los commits posteriores del Worker y de
  naturaleza también están en la principal). `origin/HEAD` es `feature/autonomous-village`; no hay
  `main`/`master`.
- **Guardias:** paquete `guard/` independiente (identidad NBT/sync, `GuardProgressionPolicy`/`GuardProgression`, loadout, navegación, `GuardCombatGoal`, `GuardService`, `GuardRuntimeEvents`). `GuardTradeDisplayMixin` evita que `ShowTradesToPlayer` deje al guardia sin arma. Evidencia runtime: fase 1 `PHASE1_PASS` (espadachín 6→7, arquero 3→4, `blocking=true`, atributos exactos, arco/espada/escudo estables, 0 husks de prueba vivos); fase 2 `PHASE2_PASS` (UUID, NBT, equipo, nivel/atributos, matanzas/entreno y `GuardCombatGoal` tras reinicio). `GuardService.recruit` es solo API: no hay nueva UI/comando/coste; no hay fuente nueva de entrenamiento AFK.
- **Retirada de runtime:** sin tick de `VillageManager`/`LairManager`/`ObjectiveManager`, sin HUD `devilrpg:aldea`, sin Diario/clérigo/protección de aldea, mixins de aldea no registrados; estructuras antiguas inertes y registros conservados. `VillageManager.estaProtegida` false por defecto; `LairManager.onGuardianKilled` no-op; `VillageCoreRuntime.damage` no-op; `SculkCultivatorEntity` legacy NoAI/silencioso.
- **Ritual:** sin huesos; obelisco 24 celdas amatista/calcita; `reconcile` idempotente; corregido el centro con `findExistingCenter` y el anclaje del obelisco a `center.y`. Mundo nuevo: 23 amatistas + 1 calcite, 0 huesos, reentrada sin duplicar. Copia real del mundo antiguo: huesos `3→0`, 22 amatistas + 1 calcite, bloque ajeno y hueso de jugador conservados, `RESULT PASS`. `LoreStoneBlock`: lectura server `CONSUME`, `loreStoneRead=true`, XP `0→7`, segunda lectura sin XP, `diaryCount=0`.
- **Piedra de invocación (ajustes 18:2x–18:4x):** texto “Eres un druida…” (sin “primera aldea”); primera lectura mantiene XP de un nivel y garantiza +1 punto de habilidad; aviso “La piedra te reconoce como druida: +1 punto de habilidad.” **Toda la estructura de amatista/calcita es una sola piedra:** `RitualStoneInteractionSubscriber` enruta cualquier celda del obelisco al núcleo; clic cancelado; recompensa única por jugador (`loreStoneRead`). **Ritual centrado y nivelado:** obelisco centrado, LoreStone como núcleo oculto (la piedra gris ya no se ve), anillo a cota común, explanada con disco interior y transición suave (radio 12→16), sin plano global; migración del formato anterior en `reconcile`. Evidencia nueva: mundo nuevo `generado centro=0,69,32 baseY=70`, `RESULT PASS`; copia real `MIGRATED_CORE (-32,66,-32)`, `baseY=67`, `STONE` ajeno y hueso de jugador conservados, 23 amatistas + 1 calcite, clic en dos celdas (`nivel 36→37`, `puntos 36→37`, segundo sin punto). Logs `build/openworld-ritual-new-20261215.log`, `build/openworld-ritual-old-20261215.log`; `RitualLayoutPolicyTest` actualizado.
- **Gate final:** `gradlew -Pa2nDiagnostics=true compileJava policyTest skillCapabilityTest villagePersistenceTest` → exit 0; `SKILL_CAPABILITY_INTEGRATION_TEST: OK (416)`, `VILLAGE_PERSISTENCE_INTEGRATION_TEST: OK (648)`, `GUARD_PROGRESSION_POLICY_TEST` y `RITUAL_LAYOUT_POLICY_TEST` PASS. Log `build/openworld-final-gates-20261215.log`. Diff vacío en rutas protegidas de skills.
- **Cliente real (C2):** `runClient --quickPlaySingleplayer "New World"` aislado PASS: servidor integrado, HUD sin `devilrpg:aldea`, HUD de skills/maná/stamina/minions presente, 2 guardias con `GuardVillagerRenderer`, jugador vivo, cierre limpio. `build/openworld-client-20261215.log`, `build/openworld-client-lab-20261215/client-result.txt`. Sonido de lore y name tags antiguos no auditados.
- **W4 runtime:** en copia del mundo antiguo, cliente real en la aldea `470,63,822`: `estaProtegida=false`; el spawner global añadió 3 `AggressiveZombieEntity` dentro del radio antiguo (`deltaZombies=3`, `SPAWN_PASS`). `build/openworld-spawn-client-20261215.log`, `build/openworld-spawn-client-lab-20261215/client-spawn-result.txt`. Vex no tuvo intento en la ventana de 70 s.
- **S3 runtime servidor PASS:** `gradlew -PskillHarness=true -PisolatedSkillHarness=true -PskillGameDirectory=... -PskillHarnessOutput=... runServer` en GameDir aislado → `SKILL_SERVER_HARNESS OK checks=27` (0 fallos; skill de minion incluida). `skillCapabilityTest` 416; HUD de skills visible en cliente. La pantalla/UI específica de skills/minions y un minion en cliente no se abrieron; audio de lore y name tags antiguos no auditados. `build/openworld-skill-harness-20261215/report.txt`, `build/openworld-skill-harness-20261215.log`.
- **Minions entre dimensiones (fix 19:4x–19:5x):** **contrato icono/lista:** `EntityTravelToDimensionEvent` fuerza carga 3×3 alrededor del jugador y captura todos los minions de sus listas antes del viaje; `onPlayerChangedDimension` captura de nuevo y en el tick siguiente llama `restoreStoredMinions` antes de `bringMinionsToPlayer` (carga/adopta minions de chunks descargados); `bringToPlayer` reaplica stats/pasivos/efectos tras `changeDimension`; `SoulBear.updateLevel` usa el `owner` recibido en vez de `getOwner()`. Sonda con evento previo al viaje: **PASS** (`CROSS_RESULT PASS`, `STOW_RESULT PASS`) para **lobo, oso y wisps salud/arquero/worker** con vida/max/armadura/ataque/velocidad/follow/efectos idénticos; el oso fallaba antes por un inventario placeholder sin `Tamed/Owner`, no por pertenencia. Logs `build/openworld-minion-pretravel-all5-20261215.log`, `build/openworld-minion-dim-lab-20261215/minion-dim-result.txt`; `skillCapabilityTest` reejecutado. **Antes de tocar minions, leer [`MINION-BEHAVIOR-CONTRACT.md`](MINION-BEHAVIOR-CONTRACT.md)** (pertenencia, viaje, pitfalls de sonda y checklist).
- **Minions 20:0x (oso perdido/atascado + copias viejas):** `SkillSummonSoulBear` ya no borra de la lista al oso que no ve en `player.level()`: usa `findMinionAnywhere` (todos los niveles + copia con carga de chunk) y conserva la lista si no aparece. `TamablePetFollowOwnerGoal`: 32 intentos de teletransporte + fallback en la columna del dueño + navegación de respaldo; lobo/oso/wisps tienen `requiresCustomPersistence=true`. `bringToPlayer` devuelve boolean y conserva la copia si `changeDimension` falla; se ignoran entidades `isRemoved()`, se descarta la origen y se limpian copias del mismo UUID. Captura previa al viaje con log INFO `[Minion] viaje de ...`. **Log del usuario:** a las 20:04:28 `removeAllSoulWolf` eliminó los lobos al invocar el oso (regla existente); si se quiere convivencia lobo+oso, cambiarla aparte. Evidencia `build/openworld-minion-bearfix-probe-20261215.log` (`FIND_ACROSS_LEVELS`, `BEAR_PERSISTENCE`, `STOW_RESULT PASS`), `SKILL_CAPABILITY_INTEGRATION_TEST 416`, compilación normal; el cruce visual con oso real queda pendiente de partida.
- **Minions 20:54 (oso muere al llegar al Overworld):** el cruce ya lo trajo (`traigo ... destino overworld`) y murió 0.5 s después; el aviso de “sin dueño” era del cliente. `bringToPlayer` ahora usa `placeSafely` (hueco sin colisión alrededor del jugador, evitando portal/lava/fuego, `resetFallDistance`); `SoulBear.die` registra en servidor vida/causa/dueño. Pendiente de confirmar en partida con log nuevo; `SKILL_CAPABILITY_INTEGRATION_TEST 416` y compilación normal OK.
- **Minions 22:02 (oso desaparece al entrar al Nether y vuelve a los 2–3 s):** el log mostró que el oso cruzaba y luego se adoptaba una copia vieja en Overworld; el chunk origen (distinto al de los wisps) se descargaba/recargaba con la entidad antigua en disco. `markChunkUnsaved` marca como modificados el chunk origen y el de copias duplicadas descartadas, para que el guardado no resucite la copia. Log `run/logs/debug.log` (22:02:36–38), compilación normal y `SKILL_CAPABILITY_INTEGRATION_TEST 416` OK.
- **Minions 23:0x (inventario del oso, decisión A):** entidad NBT es autoridad (inventario/montura/armadura/salud/efectos); `SoulBear.updateLevel` solo usa capability como respaldo de inventario para un oso nuevo y no llama más a `removeAllEffects`; `pendingInventoryItems` aplica slots tras `createInventory`; capability de inventario solo se sincroniza al morir. Sonda: `CROSS_BEAR_ITEM slot2=3`, `STOW_BEAR_ITEM slot2=3`, `STOW_BEAR_EFFECT damage_boost=true`; `STOW_RESULT PASS`. `SKILL_CAPABILITY_INTEGRATION_TEST 416` y compilación normal OK.
- **Minions 23:2x (oso nuevo tras morir nacía vacío):** `applyRidingGear` dentro de `updateLevel` disparaba `containerChanged` y marcaba `hasInventoryData` antes de leer el respaldo; corregido con `suppressInventorySync`, `hasInventoryData` solo por `SoulBearItems`, migración si la entidad está vacía y respaldo sincronizado al cambiar ítems (sin autoridad). Sonda: `STOW_BEAR_ITEM slot2=3`, `STOW_BEAR_EFFECT damage_boost=true`, `FRESH_BEAR_CAPABILITY_ITEM slot2=3`, `STOW_RESULT PASS`; `CROSS_RESULT FAIL` es por stats/pasivos de sonda. Log `build/openworld-minion-fresh-bear-probe-20261215.log`.
- **Minions 23:39–23:55 (icono sin entidad / minions devueltos a Nether):** se retiró el self-follow de `ISoulEntity.addToAiStep` (competía con restore/bring durante el cambio de dimensión y devolvía/duplicaba); el cruce queda en eventos de dimensión/entrada. `recallStrayMinions` cada 20 ticks solo mira entidades ya cargadas (`getEntity` en niveles, sin cargar chunks ni `Stored_Minions`); si están en otra dimensión o >24 bloques las trae/coloca y limpia duplicados. `findLoadedAnywhere` prefiere nivel actual. `SKILL_CAPABILITY_INTEGRATION_TEST 416`, compilación OK; probar viaje repetido.
- **Minions 00:02 (servidor Overworld, cliente invisible):** `onPlayerJoinLevelEvent` restauraba/movía dentro de `addDuringTeleport` antes del tracking del jugador; add-packets perdidos, solo iconos. Login ahora en `PlayerLoggedInEvent`; cambio de dimensión difiere restore/bring 4 ticks con `TickTask`; sin captura inmediata post-cambio. **Verificado con cliente+servidor aislado** (`build/minion-client-lab-20261216`): `CLIENT_CHECK ... bearPresent=true wispPresent=true`, `RESULT PASS`.
- **Minions 00:12 (vuelve wisp, no el oso):** `recallStrayMinions` y el retry de `restoreStoredMinions` cada 10 s corrían en medio del viaje; `TickTask` no esperaba 4 ticks por `haveTime()`. Ahora `MINION_TRANSFER_DUE` bloquea rescate/captura y ejecuta restore/bring en ticks reales; retry de 10 s eliminado. Verificado en cliente aislado (`RESULT PASS`, ambos presentes; sin `no encuentro`). `SKILL_CAPABILITY_INTEGRATION_TEST 416` y compilación OK.
- **Minions 00:40 (al entrar al Nether no entra ninguno):** el chunk origen se descargaba antes del restore de +4 y `resolveMinion` fallaba (`no encuentro ... dim=overworld`). `onPlayerTravelToDimension` retiene chunks 3×3 del jugador y de minions con ticket temporal `TicketType.PORTAL`; se libera en el `finally` del restore/login/logout. Verificado en cliente aislado simulando descarga (`RESULT PASS` con oso y wisp); `SKILL_CAPABILITY_INTEGRATION_TEST 416` y compilación OK.
- **Minions 01:31 (servidor Overworld, cliente sin verlos):** el restore a +4 ticks llega antes de que el cliente real termine de cargar y los add-packets se pierden; el servidor los guarda en Overworld. `resyncMinionTracking` a +20 y +50 ticks hace `removeEntity`+`addEntity` en el tracker del nivel actual para reenviar spawn/metadata, sin cargar chunks ni escanear dimensiones. Sonda aislada `RESULT PASS`; `SKILL_CAPABILITY_INTEGRATION_TEST 416`; compilación OK.
- **Minions 10:25 (aura del wisp de salud con retraso al entrar/viajar):** el aura solo se aplica en `gameTime % 80` (4 s); `refreshHealthWispAuras` llama a `SoulWispHealth.refreshAuraNow()` al terminar restore/bring, con todos los minions colocados. Sonda cliente+servidor: `wolfPresent=true archerPresent=true auraReapplied=true`, `RESULT PASS`. Guard de `getOwner()==null` en el aura evita NPE durante la ventana de viaje. `SKILL_CAPABILITY_INTEGRATION_TEST 416`; compilación OK.
- **ChatGPT Arcane Seed (16-dic, commits `82cf8f55`/`863ea64f`):** revisados al hacer pull. Feature: semilla arcana no plantable, planta con crecimiento/recolección/decadencia (misma mecánica que Mana Berry), nodo `nature:arcane_seed`, y prioridad de semillas arcanas en las demás skills de plantas (el productor sigue consumiendo semillas normales). Corregido `ArcaneSeedPlantBlock.getCloneItemStack` a la firma real `LevelReader`+`@Override` (el commit la dejaba con `BlockGetter`+`@Override` y no compilaba; el workaround local sin `@Override` no sobreescribía el pick-block). Evidencia: `SKILL_CAPABILITY_INTEGRATION_TEST OK (439 assertions)`, `PLANT_SEED_CONSUMPTION_POLICY_TEST PASS checks=5`, sonda servidor aislado `build/arcane-seed-lab-20261216`: `CLONE PASS`, `STATE` 0→1→2→3, `SEED_DROPPED tick=106`, `RESULT PASS` con planta destruida. Normalizado `processResources` para permisos de recursos en Windows (`build.gradle`).
- **Plantas/lianas — tiempo de vida persistente (16-dic):** `PlantLifetimePolicy` combina `gameTime` y reloj real (`timeOfCreationRealMs`, 50 ms/tick); si el juego estuvo cerrado o el chunk descargado, el tiempo real transcurrido cuenta y el tick existente ejecuta decadencia/destrucción. Persistido en NBT en Mana Berry, Arcane Seed Plant, Blooming Sanctuary (también `OwnerUUID`), Soul Lichen, Soul Vine, Soul Miner Vine y Soul Shield Vine; las vides hijas heredan ambos relojes. Evidencia: `PLANT_LIFETIME_POLICY_TEST PASS checks=14`; sonda aislada `build/plant-lifetime-lab-20261216`: `NBT_* PASS` para las 7, `EXPIRED_ArcaneSeedPlant/ManaBerry/SoulLichen air=true`, `RESULT PASS` (simulando 10 min con `gameTime` congelado); `SKILL_CAPABILITY_INTEGRATION_TEST 439`, `PLANT_SEED_CONSUMPTION_POLICY_TEST 5`, compilación OK.
- **Minions 23:39 (aura sin regeneración en minions/wisp):** `SoulWisp.applyPrimaryEffect/applySecondaryEffect` mutaban el efecto activo y luego `addEffect` devolvía `false` sin `onEffectUpdated`; el cliente perdía el efecto a los 120 ticks. Corregido dejando que `addEffect` actualice/sincronice. Sonda cliente+servidor a 8 s: lobo, arquero, wisp de salud y jugador con `HEALTH_BOOST`+`REGENERATION` (`auraReapplied=true`, `RESULT PASS`).
- **Minions 23:50 (iconos de regeneración pero sin curación):** `recallStrayMinions` refrescaba el aura cada segundo, reiniciando `duration` a 120 y evitando los múltiplos de 25/50 en que `regeneration` cura. Ahora `recallStrayMinions` no toca el aura; login/viaje mantienen el refresco inmediato y luego manda la cadencia original de 80 ticks. Sonda dañó jugador y 4 minions: todos subieron (`regenerated=true`, `RESULT PASS`); `SKILL_CAPABILITY_INTEGRATION_TEST` y compilación OK.
- **Minions 00:35 (solo sale el oso; wisps con icono):** los re-sync fijos del viaje (+20/+50 ticks) pasaron antes de que `recallStrayMinions` rescatara a los wisps (2–4 s después); el oso sí entró en el re-sync, los wisps no. `recallStrayMinions` ahora llama a `resyncMinionTracking` cuando `movedAny`; si no movió nada no toca tracking. Sonda cliente+servidor `RESULT PASS`; `SKILL_CAPABILITY_INTEGRATION_TEST` y compilación OK.
- **Soul Lichen + Parasyte mushroom (17-dic 01:56/02:32):** al morir con ambos efectos, el liquen del anillo del suelo es correcto, pero el efecto seguía llenando una segunda capa flotante a la altura de la cabeza del hongo. `MobEffectEntangling` restringe la colocación a la capa del suelo (`onlyY`) cuando el cadáver tiene `VINE_FLESH_PUPPET`; el anillo del suelo se conserva y sin el pasivo todo sigue igual. Sonda aislada (12 ticks): `WITH_MUSHROOM groundLichen=false sideLichen=true headAny=false side=-1,101,-1`, `WITHOUT_MUSHROOM exactLichen=true`, `RESULT PASS`; compilación OK.
- **Arcane Seed productor (17-dic 10:41):** `SkillArcaneSeed` excluía su propia semilla (`canConsumeArcaneSeed=false`), así que no se podía plantar con Semilla Arcana. Ahora usa Arcane Seed primero y semillas vanilla como respaldo, igual que las demás skills de plantas; puede usar su producción para obtener más semillas. `SKILL_CAPABILITY_INTEGRATION_TEST OK (440 assertions)` con la comprobación del productor; `PLANT_SEED_CONSUMPTION_POLICY_TEST 5`; compilación OK.
- **Balance plantas (17-dic 11:48):** Mana Berry y Arcane Seed usan `duration = 180 + level * 15`: nivel 1 = 195 ticks (9.75 s, 3 cosechas), nivel 20 = 480 ticks (24 s, 8 cosechas; igual que antes). La producción sigue siendo 1 unidad cada 60 ticks. La recolección manual de Mana Berry ahora suelta `ModItems.MANA_BERRY` en vez de `Items.SWEET_BERRIES`. Sonda aislada `build/plant-yield-lab-20261217`: `YIELD arcane1=3 arcane20=8 mana1=3 mana20=8`, `RESULT PASS`. Sobre quitar la recolección manual: pendiente de decisión del usuario (actualmente permite adelantar cosecha en AGE=2 y duplicar producción).
- **Plantas 13:13 (recolección manual fuera):** eliminados los `useItemOn` de cosecha de Mana Berry y Arcane Seed; la producción automática es la única vía y no se puede adelantar/duplicar en `AGE=2`. Pick-block de Mana Berry devuelve Mana Berry. Sonda `plant-yield-lab`: `MANUAL_HARVEST manaDropped=0 arcaneDropped=0`, `YIELD arcane1=3 arcane20=8 mana1=3 mana20=8`, `RESULT PASS`; compilación OK.
- **Worker Wisp (17-dic 16:52):** `SoulWispWorker` visiblemente pasa a **Worker Wisp**; pasivos `WISP_LOG_COLLECTOR` + `WISP_SEED_COLLECTOR` fusionados en `WISP_COLLECTOR` ("Wisp Collector") usando el árbol/guardado actuales (los IDs viejos se eliminaron: una partida vieja falla al deserializar; el usuario aceptó borrarla). Nuevo `SoulWispWorkerGoal` con oficios por herramienta: hacha (árbol conectado natural, 2 saplings reales/árbol, roble oscuro 4 en 2×2), pico (menas a radio 8/profundidad ≤12, `isCorrectToolForDrops`, encantamientos, durabilidad, XP al jugador), azada (cosecha/replanta cultivos, amplía huecos, convierte tierra con ≥2 vecinos fértiles ortogonales + agua, usa semillas del suelo/tiradas/cofres sin loot) y pasivo recolector con inventario interno NBT de 9 slots y entrega jugador → oso (Riding Bear 7/15) → suelo. Sin herramienta solo sigue y defiende. Sonda real `wisp-worker-lab-20261217` run7: `AXE ... ownerLogs=3`; `SAPLINGS planted=2`; `FARMER wheatAge0=true ownerProduce=true converted=true`; `BEAR storedWheatOrSeeds=1`; `MINER pickHeld=true oreMined=13 rawIron=13 xpGained=69`; `RESULT PASS`. `SKILL_CAPABILITY_INTEGRATION_TEST OK (430 assertions)`; compilación OK.
- **Worker Wisp contrato y pruebas ampliadas (17-dic 17:00):** ver **`WORKER-WISP-CONTRACT.md`** (guía completa para IA: arquitectura, guardado, inventario/NBT, reglas por oficio, recolección/entrega, extensión y deuda conocida). Sonda contractual `build/wisp-worker-contract-lab-20261217` (`WispWorkerContractProbe`, mundo limpio): `TOOL exchange ... all true`; `DARKOAK treeGone=true quota=4 threeSaplingsOnly=true`, `partialNoPlant=true`, `planted=4 quotaLeft=0 expired=true`; `CROPS` todos true (wheat/carrot/potato/beet/torch/pitcher/cocoa/wart/berries/melonGone/pumpkinGone/stemsKept/produce); `SEED_SOURCES chestPotatoLeft=0 lootLootTableKept=true planted=true groundGone=true`; `PICK woodenPickBlocked=true`, `ironPick=true`, `diamondOreLeft=107 diamonds=14 xpGained=81 pickDamaged=true`; `RESULT PASS`. Hallazgos corregidos por la sonda: roble oscuro ahora suma saplings de varios stacks; torchflower madura a AGE=1 (getMaxAge vanilla=2 con AGE_1); exclusión de loot comprobada sin abrir el contenedor; sin duplicación al insertar semillas parcialmente. `SKILL_CAPABILITY_INTEGRATION_TEST OK (430 assertions)`; compilación normal OK.
- **Worker Wisp atascos minero/granjero (17-dic 18:33):** reporte del usuario: minero quedaba atorado 2 bloques bajo tierra tras cavar y granjero se quedaba quieto sin terminar de plantar/conversion. Causa: el minero dependía de pathfinding para descender un pozo 1×1 (y el siguiente bloque quedaba fuera del alcance de 4); el granjero devolvía el primer hueco válido en orden de escaneo (no el más cercano) y reintentaba para siempre la misma navegación inalcanzable. Fix en `SoulWispWorkerGoal`: `descendInto` (el wisp ocupa la celda recién excavada), pozo inicial a 1–2 bloques, `approach` con timeout de 100 ticks → bloquea objetivo 400 ticks + teleport a hueco libre junto al dueño + limpia estado, recolocación al cambiar de oficio, finders (plant/sapling/crop/convert) eligen el más cercano y saltan bloqueados. Sonda `build/wisp-worker-stuck-lab-20261217`: `MINER ... depth=15 nowY=91`; `HOE given=true wispY=91`; `HOE escaped=true wispPos=6, 101, 2`; `HOE converted=true planted=true`; `RESULT PASS`. Sonda contractual `run3` de nuevo `RESULT PASS` (`diamondOreLeft=102 diamonds=19 xpGained=92 pickDamaged=true`). Matiz observado: la sonda de atasco midió `lowestY=86` pese al límite nominal de 12; revisar `withinSafeRange`/`resetMine` si se quiere un corte estricto de profundidad.
- **Worker Wisp animación de tala y ritmo 23% más lento (17-dic 18:47):** restaurada la pose `setChopping(true)` (leída por `SoulWispModel`) y el crack `destroyBlockProgress(wisp.getId(), pos, 0..9)`, limpiando con `-1` en `clearChopAnimation`; la animación se pausa sin perder progreso si el wisp sale un tick del radio de tala (6 bloques). `WORK_SPEED_FACTOR=0.77`, `slower(base)=ceil(base/0.77)`: tronco 8→11, hoja 2→3, roca del pico 4→6, mena 6→8, cosecha 8→11, sembrar/sapling/convertir 6→8. Aprendizaje de la sonda: `approach` al dueño debe usar radio 1 (al centro de su bloque), no 4, o el wisp puede quedar a 3–4 bloques y entrar en bucle de entrega; la comprobación de cultivos se volvió a “presente/replantado” tras ampliar la espera a 700 ticks (algunos vuelven a crecer). Sonda contractual run9 en `WORKER-WISP-CONTRACT.md`; `SKILL_CAPABILITY_INTEGRATION_TEST OK (430 assertions)`; compilación normal OK. Ventana Minecraft de las sondas cerrada y verificada.
- **Worker Wisp inactividad del granjero (17-dic 20:01):** el reporte del usuario (wisp parado junto a tierra fértil sin plantar) tuvo dos causas corregidas: al llenarse el inventario `tryDeliver` podía entregar una pila de semillas que necesitaba para replantar (ahora primero entrega productos no-semilla; con inventario lleno solo entrega excedente dejando 1 semilla, y nunca saplings con cuota pendiente); el radio de búsqueda de cofres se amplió de 8 a 12 bloques; el objetivo bloqueado por atasco baja de 400 a 100 ticks. La inactividad con cultivos inmaduros y sin semillas es esperada. Sonda contractual run10 `RESULT PASS`; `SKILL_CAPABILITY_INTEGRATION_TEST OK (430 assertions)`; compilación normal OK; procesos/ventanas Minecraft de sondas cerrados y verificados.
- **Worker Wisp inactividad: seguimiento del dueño y tierra adyacente (17-dic 20:22):** el wisp ahora entra en modo pasivo cuando no hay tarea (también sin herramienta) y se acerca al dueño a ≤2 bloques del centro de su bloque, en vez de quedarse parado en la parcela (`followOwnerWhileIdle`; el goal de trabajo acepta profesión NONE y no bloquea el seguimiento). Se amplió la conversión a todos los suelos labrables vanilla (dirt, grass, dirt path, coarse dirt, rooted dirt) y se permite preparar tierra con **al menos un vecino fértil horizontal** además de la regla de ≥2 ortogonales, manteniendo el requisito de agua y aire encima. Sonda `build/wisp-idle-lab-20261217`: `ONE_NEIGHBOR converted=true`; `FOLLOW_WAIT_HOE near=true`; `FOLLOW_WAIT_NO_TOOL near=true emptyHand=true`; `RESULT PASS`. `SKILL_CAPABILITY_INTEGRATION_TEST OK (430 assertions)`; compilación normal OK; ventana/procesos Minecraft cerrados y verificados.
- **Worker Wisp ritmo uniforme 20 ticks y operar cerca del recurso (17-dic 20:36/20:50):** el usuario reportó que la tala/hojas seguían demasiado rápidas y que no se acercaba al árbol. Eliminado el factor 0.77 por oficio: `WORK_ACTION_TICKS=20` (1s) para tronco, hoja, roca/mena, cosecha, siembra/sapling y conversión. Todas las interacciones con recursos usan `INTERACT_DISTANCE_SQ=2.6` (≈1.6 bloques del centro, umbral del leñador original); el minero solo ataca menas ya cercanas y primero cava el pozo para acercarse (antes intentaba navegar a menas enterradas). La sonda contractual run4 da `RESULT PASS` (`ANIMATION choppingObserved=true choppingTicks=76 firstLogInterval=38`; `DARKOAK planted=4`; `CROPS` todos; `chestPotatoLeft=0`; `PICK diamonds=5 xpGained=24 pickDamaged=true`); esperas de la sonda ampliadas para las acciones de 20 ticks (roble 520, cultivos 1000, semillas 420). `SKILL_CAPABILITY_INTEGRATION_TEST OK (430 assertions)`; compilación normal OK; procesos/ventana Minecraft cerrados.
- **Flora's Vigor / Nature's Favor fertiliza campos (17-dic 23:25):** antes `applyBoneMealEffect` solo abonaba el bloque de suelo inferior (útil en pasto, inútil en farmland). Ahora el santuario prueba: (1) bone meal al cultivo/planta de `targetPos.above()`, (2) fertilizar el campo con la política compartida `FarmlandFertilityPolicy` (hidrata farmland seco bajo cultivo, o convierte tierra labrable vacía con agua y ≥2 vecinos ortogonales o ≥1 horizontal fértil), (3) bone meal al suelo original. Mismo coste extra de maná y probabilidad `0.5 + puntos*0.1666`. Reglas compartidas extraídas a `FarmlandFertilityPolicy` y usadas también por el Worker Wisp (`allowUnderCrop=false`; Flora's Vigor `true`). Detalle en `FLORAS-VIGOR-CONTRACT.md`; sonda `build/floras-vigor-lab-20261217`: `GROWN_CROPS ageIncreased=18`, `CONVERTED_DIRT toFarmland=11`, `RESULT PASS`; `SKILL_CAPABILITY_INTEGRATION_TEST OK (430 assertions)`; compilación OK; Minecraft de sondas cerrado.
- **Suelos de Mana Berry y Planta de semillas arcanas (17-dic 23:35):** el usuario recordó que las plantas que generan semillas y las blueberries deben poder plantarse en netherrack y variantes de arena. Nueva `PlantSoilPolicy.canPlantOn`: `BlockTags.DIRT`, farmland, `NETHERRACK`, `BlockTags.SAND` y `SUSPICIOUS_SAND`. Se aplica en `ManaBerryBushBlock.mayPlaceOn`, `ArcaneSeedPlantBlock.mayPlaceOn`, `SkillManaBerry` y `SkillArcaneSeed` (antes ambos skills exigían solo `BlockTags.DIRT`). Sonda `build/plant-soil-lab-20261217`: dirt/grass/netherrack/sand/red_sand/suspicious_sand sobreviven ambos cultivos incluso tras actualizar vecino; stone rechazado; `RESULT PASS`. Detalle en `PLANT-SOIL-CONTRACT.md`; `SKILL_CAPABILITY_INTEGRATION_TEST OK (430 assertions)`; compilación OK; Minecraft de sonda cerrado.
- **Soul sand para Mana Berry / Planta de semillas arcanas (17-dic 23:42):** añadido `Blocks.SOUL_SAND` a `PlantSoilPolicy`; por tanto `SkillManaBerry`, `SkillArcaneSeed`, `ManaBerryBushBlock.mayPlaceOn` y `ArcaneSeedPlantBlock.mayPlaceOn` lo aceptan además de dirt/farmland/netherrack/sand/red_sand/suspicious_sand. Sonda `build/plant-soil-lab-20261217` repetida: `SOIL block.minecraft.soul_sand allowed=true ... ok=true`; `RESULT PASS`; compilación normal OK (antes de compilar se verificó `client_count=0`); Minecraft de sonda cerrado.
- **INCIDENTE 23:28 — crash por compilación concurrente con la partida del usuario:** el cliente del usuario estaba abierto mientras ejecuté `compileJava`/sondas; Gradle reemplazó `build/classes/java/main` bajo su JVM y al pulsar una skill falló `NoClassDefFoundError` para `SkillSoulMinerVine`, y en el cierre para `ForestryTreeClaims`/`HordeManager`. NO era un bug de plantas ni del guardado: las fuentes y clases existen; el log muestra que el servidor guardó chunks antes de terminar. Corrección: recompilación completa `gradlew compileJava --rerun-tasks` (BUILD SUCCESSFUL, 664 clases; `SkillSoulMinerVine.class`, `ForestryTreeClaims.class`, `HordeManager.class` presentes). REGLA OPERATIVA OBLIGATORIA: antes de cualquier `compileJava`, `skillCapabilityTest`, `runClient` o sonda, comprobar que no hay ningún `java.exe` con `quickPlaySingleplayer`/`runClient`/`net.neoforged.devlaunch` ni ventana Minecraft/NeoForge del usuario; si la hay, esperar y no compilar. No tocar `run/saves/New World`. Crash reports en `run/crash-reports/crash-2026-12-17_23.28.*`.
- **Grupo creativo: semilla arcana/baya de maná y limpieza de obsoletos (18-dic 12:45):** en `ModCreativeTabs.DEVILRPG_TAB` se añadieron `MANA_BERRY` y `ARCANE_SEED` (la semilla mágica/arcana faltaba) y se excluyeron del grupo el portón (`PORTON_DOBLE_BLOCK`), el núcleo de guarida (`LAIR_CORE_BLOCK`) y el huevo del cultivador sculk (legacy NoAI); ya estaban fuera `VILLAGE_CORE_BLOCK` y `SCULK_SEAL_BLOCK`. Los registros/modelos se conservan para no romper mundos antiguos; solo dejan de repartirse en creativo. Se mantienen activos plantas, lianas, lore_stone del ritual, blooming_sanctuary, spawn eggs de lobo/oso/wisps/agresivos y huevo estrellado (receta). Sonda `build/creative-tab-lab-20261218`: `TAB items=19`, `arcaneSeed=true manaBerry=true`, `gateAbsent=true lairAbsent=true cultivatorAbsent=true villageAbsent=true sealAbsent=true`, `activePresent=true`, `RESULT PASS` (fuerza `tab.buildContents(...)`, porque `getDisplayItems()` está vacío hasta abrir/construir la pestaña). Detalle `CREATIVE-TAB-CLEANUP.md`; `SKILL_CAPABILITY_INTEGRATION_TEST OK (430 assertions)`; compilación normal OK; Minecraft del usuario cerrado antes de compilar; sonda cerrada.
- **Pasivo Stiletto para Worker Wisp: espada + TNT (18-dic 12:55):** nuevo `SkillEnum.WISP_STILETTO` («Stiletto», `wisp_stiletto`, pasivo de minion) y nodo `summoning:wispstiletto` hijo de `summoning:wispworker` (max 1, coste 0, frame goal) con icono `textures/gui/skill/stiletto.png` (PNG 128×128 del usuario). Desbloquea ambos oficios `SWORD` y `TNT`: sin el pasivo `SoulWispWorkerGoal.tick` solo sigue al dueño (`hasStiletto`); con él funcionan melee con prioridad a voladores y TNT kamikaze. Descripciones cortas actualizadas en `root_complete.json` (`wispworker`, `wispcollector`, nuevo `wispstiletto`, `wispicespear`, `wispregeneration`) y tooltip del spawn egg en `en_us.json`. Catálogo: 34 skills reales (19 activas, 16 pasivas incl. EMPTY), árbol 37 nodos; `SKILL_CAPABILITY_INTEGRATION_TEST OK (442 assertions)` (2 comprobaciones nuevas de padre/imagen + bucles de 34). Sonda `build/wisp-spiral-combat-lab-20261218`: `STILETTO granted=true passiveBlocked=true`; `firstHurtFlying=1085 firstHurtGround=1181 flyingFirst=true`; `TNT consumed=true targetHurt=true`; `RESULT PASS`. Detalle `WISP-STILETTO-PASSIVE.md` y `WORKER-WISP-SPIRAL-COMBAT-CONTRACT.md` §8; compilación normal OK; Minecraft del usuario cerrado antes de compilar; sonda cerrada.
- **Renombrado Wisp Ranger → Wisp Worker (18-dic 13:05):** clase `SoulWispRanger`→`SoulWispWorker`, renderer `SoulWispWorkerRenderer`, skill `SkillSummonWispWorker`, enum `SUMMON_WISP_WORKER`, entidad `wisp_worker`, spawn egg `soulwisp_worker_spawn_egg`, nodo `summoning:wispworker`, capability `summon_wisp_worker`, lang/modelos/tests/docs. Compatibilidad con saves actuales: `SkillEnumLegacyMigration` reemplaza en los byte[] NBT `SUMMON_WISP_RANGER`→`SUMMON_WISP_WORKER` (mismo largo; conserva puntos); `ModEntities.WISP_RANGER_LEGACY` (`wisp_ranger`) y `SOULWISP_RANGER_LEGACY_SPAWN_EGG` ocultos del creativo cargan el mismo `SoulWispWorker`; únicos strings con ranger que quedan (ocultos, intencionales). `SKILL_CAPABILITY_INTEGRATION_TEST OK (443 assertions)` (nueva aserción de migración); sonda `build/creative-tab-lab-20261218`: `RENAME workerEggPresent=true legacyEggHidden=true workerRegistry=true legacyRegistry=true`, `RESULT PASS`; compilación OK; Minecraft del usuario cerrado antes de compilar; sonda cerrada. Detalle `WISP-WORKER-RENAME.md`.
- **Stiletto: rechazo en mobInteract sin pasivo (18-dic 13:18):** el usuario reportó que el wisp aún aceptaba espada/TNT sin la skill. Corregido en `SoulWispWorker.mobInteract`: `hasStilettoPassive(player)` (método estático compartido con `SoulWispWorkerGoal.hasStiletto`) exige el pasivo para profesiones SWORD/TNT; sin él no acepta ni quita el item, conserva su herramienta. El gate de `tick` queda como defensa para un wisp que ya trajera espada/TNT de antes. Sonda `build/wisp-spiral-combat-lab-20261218`: `SWORD started=false swordRejected=true` → `STILETTO granted=true passiveBlocked=true swordAccepted=true` → `flyingFirst=true`, `TNT consumed=true targetHurt=true`; `RESULT PASS`. `SKILL_CAPABILITY_INTEGRATION_TEST OK (443 assertions)`; compilación OK; Minecraft del usuario cerrado antes de compilar; sonda cerrada. Docs `WISP-STILETTO-PASSIVE.md` y `WORKER-WISP-SPIRAL-COMBAT-CONTRACT.md`.
- **Fix clic derecho con espada/TNT sin Stiletto ya no mata al wisp (18-dic 13:38):** el rechazo devolvía `PASS` y el fallback del juego llamaba a la mano secundaria; `SoulWisp.mobInteract` mata al wisp en `OFF_HAND`. `SoulWispWorker.mobInteract` ahora consume la acción con `InteractionResult.sidedSuccess(level.isClientSide)` en rechazos de mano principal (sin tocar ítems) y nunca cae a `super.mobInteract` (tampoco en OFF_HAND). Sonda `build/wisp-spiral-combat-lab-20261218`: `SWORD started=false swordRejected=true offHandSafe=true`; tras Stiletto `passiveBlocked=true swordAccepted=true`; `firstHurtFlying=1103 firstHurtGround=1185 flyingFirst=true`; `TNT consumed=true targetHurt=true`; `RESULT PASS`. `SKILL_CAPABILITY_INTEGRATION_TEST OK (443 assertions)`; compilación OK; Minecraft del usuario cerrado antes de compilar; sonda cerrada. Docs `WISP-STILETTO-PASSIVE.md`, `WORKER-WISP-SPIRAL-COMBAT-CONTRACT.md`.
- **Worker Wisp leñador: findTree saltaba mal / Collector recoge del suelo (18-dic 14:05):** el usuario reportó que con hacha no buscaba árboles y que con Wisp Collector no recogía leña tirada. Causa: `findTree` solo validaba el tronco más cercano; si era tocón/tronco colocado inválido devolvía false sin probar los árboles de detrás. Fix: candidatos ordenados por distancia con `rejected`, y radio de detección 12 (límite de trabajo sigue 12). Añadido `tryCollectProfessionGroundItems`: con Collector recoge `ItemEntity` del oficio actual dentro de 8 del wisp — leñador (logs, saplings, leaves, stick, apple), minero (menas/materiales crudos/bloques minables), granjero (semillas+cosecha), espada (espadas), TNT (TNT); ignora los de otro oficio. Sonda nueva `build/wisp-worker-lumberjack-lab-20261218`: señuelo inválido en x=2, árbol real en x=6; `decoyKept=true treeChopped=true axeDamaged=true axeDurability=8`; `COLLECTOR birchLog=true birchSapling=true stick=true apple=true dirtNotCollected=true`; `RESULT PASS`. Regresión contractual: `RESULT PASS` (DARKOAK, 10 CROPS, SEED_SOURCES, PICK diamonds2 xp12 pickDamaged). `SKILL_CAPABILITY_INTEGRATION_TEST OK (443 assertions)`; compilación OK; Minecraft del usuario cerrado antes de compilar; sondas cerradas. Detalle `WISP-WORKER-LUMBERJACK-COLLECTOR.md`.
- **Worker Wisp prioridad de tarea y mano secundaria visible (18-dic 14:27):** el usuario reportó que al moverse dejó de talar y que lo recogido no se veía. Restaurada la prioridad antigua: `SoulWispWorker.registerGoals` ahora pone `SoulWispWorkerGoal` en prioridad 1 y `SoulWispFollowOwnerGoal` en 2 como respaldo; mientras hay tarea (tala, granja, minería, pelea, TNT, recoger/entregar) no interrumpe por seguir al dueño; al no haber tarea `followOwnerWhileIdle` lo acerca al dueño. El historial pre-worker (antes de `2d0a352f`) ya impedía al FollowOwnerGoal interrumpir los goals de trabajo; se replica con la prioridad. Añadido `SoulWispWorker.syncOffhandDisplay`: la primera pila no vacía del inventario interno se copia a la mano secundaria (visible con `ItemInHandLayer`, modelo ArmedModel); se sincroniza al recoger/gastar/entregar/cargar NBT y `dropEquipment` limpia la copia antes de soltar equipo para no duplicar. Sonda `build/wisp-worker-lumberjack-lab-20261218`: `OFFHAND visible=minecraft:birch_log count=1`; `PRIORITY ownerMovedWhileChopping=true wispStillChopping=true atTick=233`; `treeChopped=true taskPriority=true axeDamaged=true`; `offhandVisible=true followedAfterTask=true distSqOwner=0`; `RESULT PASS`. `SKILL_CAPABILITY_INTEGRATION_TEST OK (443 assertions)`; compilación OK; Minecraft del usuario cerrado antes de compilar; sonda cerrada.
- **Pasada de documentación (18-dic 14:40):** actualizado `WORKER-WISP-CONTRACT.md` con §13 consolidada (orden de tick, prioridad WorkerGoal 1 / FollowOwnerGoal 2, interacción/rechazo sin fallback a OFF_HAND, mano secundaria visible y dropEquipment, Collector del suelo por oficio, entrega y reservas, hacha/leñador con salto de candidatos inválidos y radio 12, pico/espiral, azada/granjero, Stiletto/espada/TNT, rename/migración, plantas/Flora/creativo, evidencia); corregidas secciones históricas (tres→cinco oficios, 430→443 aserciones, cooldown 20, prioridad, “sin recoger del suelo”, “nada en las manos”, minería no abandona por dueño lejos). `MINION-BEHAVIOR-CONTRACT.md` actualizado con rename Ranger→Worker, alias legacy, regla de mano secundaria visual y excepción de prioridad. Sin cambios de código en esta pasada.
- **Ningún wisp con armadura (18-dic 14:50):** el usuario vio 6 de armadura en el Worker. Causa: el Worker tenía `iron_chestplate` en `ArmorItems[2]` (daño 223, drop chance 2.0) y `CanPickUpLoot=1`; `SoulWisp.canPickUpLoot()` devolvía `!isOnPickupCooldown() && hasItemInMainHand()`, y solo el Worker lleva herramienta, así que el pickup vanilla de mobs le equipaba armadura tirada. Fix en `SoulWisp`: `setCanPickUpLoot(false)` en constructor, `canPickUpLoot()` siempre false, ARMOR base 0.0 (antes 0.15) en `setAttributes`/`updateLevel`, y `enforceNoArmor()` en `tick()` que vacía HEAD/CHEST/LEGS/FEET, devuelve el stack al suelo en servidor y repone base0; limpia partidas viejas. El Collector del Worker usa su propio `ItemEntity`/inventario, no `canPickUpLoot`. Sonda `build/wisp-armor-lab-20261218`: `SETUP axe=true chestEquipped=true canPickUpLoot=false`; `ARMOR armorValue=0 armorBase=0.0 chestSlotEmpty=true canPickUpLoot=false chestsOnGround=2 strippedReturned=true`; `RESULT PASS`. Regresión leñador `RESULT PASS`; `SKILL_CAPABILITY_INTEGRATION_TEST OK (443 assertions)`; compilación normal OK; `minecraft_processes=0`; docs §13.9 y MINION-BEHAVIOR-CONTRACT actualizados.
- **Worker no tala árboles con tronco inferior cortado (18-dic 14:57):** el guardado mostraba los árboles cercanos sin el tronco de abajo (p. ej. (99,104): grass y62, aire y63, oak_log desde y64). `looksLikeNaturalTree` exigía dirt directo bajo un tronco y rechazaba el componente flotante; había árboles válidos solo a 24+ bloques. Fix: `hasNaturalGroundBeneath` acepta componentes con hojas y suelo natural a ≤4 bloques por debajo del tronco más bajo atravesando aire/hojas/saplings; sigue rechazando cabañas/troncos sobre piedra. Sonda leñador actualizada al caso real: `SETUP ... truncated=true`; `LUMBERJACK decoyKept=true truncatedTree=true treeChopped=true axeDamaged=true axeDurability=7 ... taskPriority=true`; `offhandVisible=true followedAfterTask=true distSqOwner=0`; `RESULT PASS`. Gate 443; compilación OK; docs §6/§13.4 y WISP-WORKER-LUMBERJACK-COLLECTOR actualizados; Minecraft del usuario cerrado antes de compilar.
- **Worker: hojas bloqueantes y TODOS los troncos (18-dic 15:12):** log real `atascado yendo a BlockPos{x=99,y=65,z=104}`: hojas impedían llegar al tronco y `approach` hacía `clearTree`/teleport, dejando troncos flotando. Fix: `collectConnectedLogs` atraviesa hojas (máx512 visitadas) para incluir troncos aislados por hojas del mismo árbol; `findBlockingLeaf` + `tickBlockingLeaves` talan hojas en línea wisp/dueño→tronco o adyacentes antes de ir al tronco; `tickTreeLogs` no elimina troncos bloqueados de treeLogs; `approach(...,false)` en árboles no abandona la tarea y añade hojas cercanas radio2 al atascarse; `tickTreeLeaves` también false. Sonda leaf-encased (14 hojas, tronco lateral conectado por hoja, dueño a x22.5): con 1500 ticks `allLogsChopped=true leftoverLogs=0 sideLogChopped=true leavesCleared=true axeDurability=16 taskPriority=true followedAfterTask=true distSqOwner=2`; `RESULT PASS`. Gate 443; compilación OK; docs §13.4 y WISP-WORKER-LUMBERJACK-COLLECTOR.
- **Worker: solo hojas bloqueantes antes de talar (18-dic 16:35):** corrección del fix 15:12: `findBlockingLeaf` ya no mira hojas adyacentes al tronco (eso podaba el anillo completo); ahora solo la primera hoja en la línea wisp→tronco o dueño→tronco. `addNearbyLeavesToClear(...,2)` queda solo como último recurso si `approach` se atasca. El resto de hojas se poda DESPUÉS de talar los troncos (`tickTreeLeaves`). Sonda leaf-encased (16 hojas, 2 no bloqueantes arriba, tronco lateral por hoja, dueño x22.5, 2000 ticks): `leavesAtSetup=16 leavesWhenLogsDone=7 leavesAfter=0 allLogsChopped=true leftoverLogs=0 sideLogChopped=true axeDurability=13 taskPriority=true followedAfterTask=true distSqOwner=1`; `RESULT PASS`. Gate 443; compilación OK; docs §13.4 y WISP-WORKER-LUMBERJACK-COLLECTOR corregidos.
- **Blooming Sanctuary / plantas creativo (19-dic 02:25):** causa de no fertilizar: `BloomingSanctuaryBlockEntity` cacheaba `florasVigorPoints` una sola vez; en la partida se desbloqueó FLORAS_VIGOR=1 (02:15:43) después de colocar los santuarios (02:13:39/02:15:37) → quedaban en 0. Ahora se relee cada tick. Colocación sobre farmland: el jugador de pie sobre farmland tiene blockPosition en el bloque farmland, y la skill buscaba al lado a la misma Y (farmland ocupado); nuevo `PlantPlacementPolicy.resolvePlantingTarget` devuelve `base.above()` si el base es suelo plantable y arriba está libre; usado por SkillBloomingSanctuary, SkillManaBerry y SkillArcaneSeed. Creativo: `AbstractSkillSeedsInInventoryExecutor` no exige ni consume semilla (arePreconditions true, consumeSeed no-op) y bypassa cooldown (`isCooldownReady`/`applyCooldown`) para todas las skills de semilla; BloomingSanctuaryBlockEntity no drena maná por tick, no cobra extra de Flora y no se rompe por maná0; consumeResource ya bypassaba maná. Sonda `build/blooming-creative-lab-20261219`: owner sobre farmland, mana0, seed1→1 luego0, 2 santuarios encima farmland sin cooldown; FLORA unlockedAfterPlacement, wheatAge 0→14, sanctuaries 2→2, manaAfter0; ManaBerry x2 + ArcaneSeed encima farmland sin semillas; RESULT PASS. Gate 443; compilación OK; docs FLORAS-VIGOR §6, PLANT-SOIL, WORKER §13.8.
- **Reglas asentadas: plantas en creativo y pendiente de aura vertical (19-dic 03:20, solo docs):** nuevo `PLANT-CREATIVE-CONTRACT.md` con la regla general —TODAS las plantas (8 skills de semilla + futuras) no requieren ni consumen maná ni semillas ni cooldown en creativo; cubre `consumeResource`, `AbstractSkillSeedsInInventoryExecutor`, `BloomingSanctuaryBlockEntity`—. Nuevo `BLOOMING-SANCTUARY-AURA-VERTICAL.md`: **PENDIENTE para otra IA**, no implementado; el aura de fertilización de Blooming Sanctuary debe cubrir `dy ∈ [-2,+2]` relativo al santuario para terreno con desnivel (hoy `applyBoneMealEffect` usa `dy=-1` fijo), con orden cultivo→farmland→suelo, mismo radio/probabilidad/ticker, sin romper creativo ni colocación farmland; criterios de aceptación incluidos. Enlazado en `FLORAS-VIGOR-CONTRACT.md` §6.2/§7, `PLANT-SOIL-CONTRACT.md`, `WORKER-WISP-CONTRACT.md` §13.8. Sin cambios de código; la implementación del aura la hará otra IA.
- **Worker Wisp espiral minera, drops reales, espada/TNT/durabilidad (18-dic 00:30):** implementado en `SoulWispWorkerGoal` y `WispWorkerProfession`: (1) el minero cava una **escalera espiral 3×3** con pilar central intacto, anillo de 8 bloques, 1 bloque de bajada por escalón y cabecera de 2 de alto (segura para caminar); target = cabecera y luego escalón; `descendInto` al escalón; límite y-12/12 bloques; ya no hay pozo recto ni desvío a menas fuera del recorrido; (2) **todos** los bloques minados usan `breakBlock`/`Block.getDrops` y `collectDrops`: piedra da cobblestone, menas dan loot/XP, ya no se destruyen sin drop; (3) nuevos oficios `SWORD` (`ItemTags.SWORDS`) y `TNT` (`Items.TNT`): la espada ataca al enemigo `Enemy` más cercano en radio 16 con **prioridad a voladores** (`FlyingMob/Vex/Phantom/Ghast/EnderDragon`), daño por modificadores del arma, 20 ticks/golpe y 1 durabilidad por golpe hasta romperse; TNT se acerca con la misma prioridad, consume 1 TNT al estar a ≤3 bloques, lanza `PrimedTnt` fuse 0 en el objetivo (explosión real, el wisp puede morir kamikaze); (4) auditoría durabilidad: hacha/pico vía `breakBlock` por bloque, azada vía `breakBlock` en cosecha + `damageTool` en sweet berry y conversión, espada por golpe, TNT consumido (plantar semillas/saplings no gasta, como vanilla). Sonda nueva `build/wisp-spiral-combat-lab-20261218`: `SPIRAL ... steps=8 spiralOk=true cobbleDrops=16 pickDamaged=true`; `HOE converted=true hoeDamaged=true`; `SWORD firstHurtFlying=970 firstHurtGround=1050 ... flyingFirst=true swordDamaged=true`; `TNT consumed=true targetHurt=true wispAlive=false`; `RESULT PASS`. Regresión contractual antigua run1: `RESULT PASS` (`diamondOreLeft=119 diamonds=2 xpGained=7 pickDamaged=true`; tala/granja/cultivos OK). Contrato `WORKER-WISP-SPIRAL-COMBAT-CONTRACT.md`. Verificar antes de compilar que no haya Minecraft del usuario; sondas cerradas (`minecraft_processes=0`).
- **Mundo antiguo:** copia usada para la sonda; `playerdata` y `devilrpg_villages.dat`/`devilrpg_lairs.dat` con hashes idénticos antes/después; aldea/núcleo antiguos (`470,63,822` / `470,64,822`) presentes; sin aldeas nuevas. El original no contiene entidades `DevilRpgGuardia` (escaneo read-only de 7483 chunks: 0). El mundo original `run/saves/New World (1)` no se modificó.
- **Pendientes inmediatos:** (1) abrir la pantalla de skills/minions y renderizar un minion en cliente; (2) auditar sonido de lore y name tags antiguos en cliente; (3) si se exige, cuantificar daño bloqueado por escudo; (4) revisar y fusionar la rama cuando esos puntos de cliente estén revisados (la rama no se fusiona en este bloque). Informe: [2026-12-15-OPEN-WORLD-GUARDS-IMPLEMENTATION.md](2026-12-15-OPEN-WORLD-GUARDS-IMPLEMENTATION.md); causas raíz: [2026-12-15-OPEN-WORLD-GUARDS-FOCAL-FIXES.md](2026-12-15-OPEN-WORLD-GUARDS-FOCAL-FIXES.md).
- **Servidores de prueba:** ninguno vivo al cierre; laboratorios y logs conservados bajo `build/`.

# DECISIÓN DE ALCANCE — REDISEÑO OPEN-WORLD (15-dic-2026)

- El usuario confirmó retirar del juego activo las aldeas autónomas, guaridas y objetivos encadenados.
- Se conservan los aldeanos guardia espadachines/arquero, su combate y progresión de nivel; deberán desacoplarse de las aldeas.
- Se conserva íntegro el sistema actual de skills del jugador y todos sus minions. La rama de refactorización no puede tocar sus rutas ni comportamiento.
- Se conserva el ritual inicial, círculo y LoreStoneBlock. El ritual pierde sus bloques de hueso y gana amatista visible en el centro, siguiendo el obelisco actual (AMETHYST_BLOCK/CALCITE) exclusivamente como estética.
- Documentación y handoff creados: [2026-12-15-OPEN-WORLD-GUARDS-SKILLS-REDESIGN.md](2026-12-15-OPEN-WORLD-GUARDS-SKILLS-REDESIGN.md) y [2026-12-15-DEEPSEEK-HARNESS-OPEN-WORLD-REDESIGN-PROMPT.md](2026-12-15-DEEPSEEK-HARNESS-OPEN-WORLD-REDESIGN-PROMPT.md).
- Base verificada: f4b64fe807b4ea4f40d1508ba4ef951f31d29fae; origin/HEAD = feature/autonomous-village; checkout limpio y sincronizado después de git fetch.
- Documentación redactada en la rama docs/open-world-guards-redesign. No se ha modificado código de producción. Tras integrar esta documentación en la rama predeterminada, DeepSeek debe crear refactor/open-world-guards desde el HEAD actualizado de origin/HEAD.
- No inventar UI/órdenes/costes de reclutamiento. Si el alta actual de guardias depende solo de aldeas del mod, documentar el bloqueo y dejar API independiente sin decidir todavía una nueva interacción.
- Los pendientes antiguos de combate A2/zombis siguen siendo históricos/abiertos según sus checkpoints; este rediseño es un bloque nuevo y no los declara resueltos.

# CHECKPOINT VIGENTE — DEVILRPG (15-dic-2026, persecución a melé y bola de fuego)

## Bloque activo — contrato de melé total (parcial)

- Código `b86fc0c4` (segunda iteración) + `06312c2a`; `feature/autonomous-village` = `origin`; probado en copia de `New World (1)`.
- Contrato del usuario: todos los que detectan deben llegar a melé; bola de fuego para/lanza/reanuda; rodeo en melé.
- Evidencia final: 31 detectados → **25/31 en melé** en 90 s, 30304 meleeTicks, 3 `NAV_FAIL` rearmados; 5/6 posiciones del log; daño **1538.97** (Villager curado, 24/30); `FIREBALL_CAST_START=48/FIRE=38/CANCEL=10`; `RETREAT_STARTED=0`.
- Arreglos clave: memoria 3600 ticks; melee 2.5; anillo 1.2–1.7; pausa de casteo; retirada desactivada en mundo; rearme 64; waypoint >14 refresca; `policyTest` PASS y 43+12 aserciones.
- **No está completo:** 6 zombis lejanos (16–20 bloques) en `PLANNING` con waypoint no planificable; #5 `484,59,934` de los seis del log no llega. Fallback directo revertido (13/30). 30/30 NO demostrado; no PASS total. Siguiente paso: corregir selección/refresco de waypoint o planificador para objetivos no planificables. Informe `2026-12-15-LAIR-ZOMBIE-MELEE-PURSUIT-FIX.md`.

- **Pendientes priorizados (verificación documental 15-dic 11:50, HEAD `ceac4daf`):** P1 6 zombis lejanos en `PLANNING` (16–20 bloques; incluye #5 `484,59,934`) → corregir waypoint/planificador y repetir hasta 30/30; P2 fallback directo revertido (13/30), no reintroducir sin corregir; P3 6 posiciones del log 5/6 → validar `lairOnlySix` y cliente real; P4 re-medir daño con código final (FakePlayer no aplica `hurt`; 1538.97 es de Villager curado con memoria 1200); P5 regresión A2/C4 no re-ejecutada (Phase55 cerrada); P6 Qwen sin endpoint.
- **Estado documental:** base verificada antes de esta actualización: `ceac4daf` = `origin`, árbol limpio; verificación 15-dic 11:50.

- **Horda junto al borde/agua (15-dic 12:55):** commit `5807e60b`; adquisición por proximidad ≤8, melé sin LOS 3.0/2.5, `EscapeWaterGoal` cede y aproximación directa en agua. Evidencia natural sin forzar target en el guardado (26 horda): **17/26 en melé**, 7986 meleeTicks; los 9 restantes lejos (4.7–20 bloques) en `PLANNING`/`IDLE`; daño 663.77 con Villager forzado (12/26). **Pendiente:** 9 lejanos, 30/30 no demostrado, validar ataque sin LOS/muros y daño con jugador real; `policyTest` PASS (14+43).
- **Estado documental:** base `18aa5d8b`; esta actualización documental se publica encima; árbol limpio; sin servidores de prueba vivos.
- **Integración a rama principal (15-dic 14:40):** verificada; `origin/HEAD` = `feature/autonomous-village`; **no hay `main`/`master`**. Código `5807e60b` y docs `57816f0e` ya estaban en la principal; esta actualización documental se integró por fast-forward. Rama = origin, árbol limpio. Sin cambios de código. **Pendientes P1–P6:** 9 lejanos; 30/30 no demostrado; validar en cliente; daño con jugador real; A2/C4; Qwen. Estado: `2026-12-15-INTEGRATION-STATUS.md`.
- **Confirmación en cliente real (15-dic 14:37):** `Dev was slain by Aggressive Zombie` 14:37:29; `[XP] Muerte: nivel 36 CONSERVADO`; `playerdata` Pos `-83.11,65,251.56`, Health 20, reaparición. Ataque melé letal confirmado en cliente real; ya no solo lanzan bola de fuego. **Pendiente:** 9 zombis lejanos (4.7–20 bloques) en la sonda de repisa (12:27), 30/30 no demostrado, validar lejanos/regresión A2/C4; Qwen sin endpoint.
---

# CHECKPOINT VIGENTE — DEVILRPG (15-dic-2026, melee de zombis del mundo)

## Bloque activo — persecución/ascenso/melee en la guarida

- Código `06312c2a` en `feature/autonomous-village`; rama temática `fix/zombie-melee-pursuit` fusionada por fast-forward.
- Reproducción en copia desechable de `New World (1)` (original intacto): target Villager 1000 HP en `490,64,918`; 6 posiciones de fallo del log + 30 zombis preexistentes; `NavTrace` activo.
- Línea base: 0/30 en melee, objetivo 1000, `NAV_FAIL` por snap DROP abortado por `TACTICAL_MOVEMENT_RESET hadDropState=true`; rearme imposible sin `misionFinal`.
- Final 30z: **3/30 en melee**, **563 meleeTicks** de un atacante, objetivo **1000→666.13** (`targetDamaged=true`), 39 `EMERGENCY_LEAP_START`, 32 `CLIMB_STEP_DONE`; 2 `NAV_FAIL` rearmados. Seis aislados: 1/6, objetivo 1000→990.93.
- Evidencia: `build/lair-repro-lab-20261214/final-30z-probe-result.txt`, `final-30z-trace.txt`, `final-30z-terrain.txt`, `final-six-probe-result.txt`; base `baseline-trace.txt`.
- Pruebas: `gradlew -Pa2nDiagnostics=true policyTest` PASS (1m39s; `NAV_COMBAT_INTENT_POLICY_TEST 10`, `NAV_SNAP_* 12+12`); `gradlew compileJava` PASS (24s). `policyTest` normal falla previamente por `debug/**` excluido.
- Pendientes reales: 27/30 no llegaron en 45 s (repisa/manada, algunos sin LOS); 2 NAV_FAIL rearmados; el target de sonda es Villager de 1000 HP y no se reprodujo con cliente; A2/C4 cerrados; Qwen sin endpoint. Informe `2026-12-15-LAIR-ZOMBIE-MELEE-PURSUIT-FIX.md`.

---

# CHECKPOINT VIGENTE — DEVILRPG (14-dic-2026, reconciliación runtime Soul Lichen / rescate / retirada)

## Bloque activo — re-verificación headless sobre el árbol actual

- Base canónica `45de6733`; sin cambios de código de producción. Se re-ejecutaron tres frentes en servidor dedicado sin cliente.
- **Soul Lichen PASS:** `build/a2n/soul-lichen-lifecycle-20261214-01`; prepare PASS 14/14 (53s) y reload en segunda JVM PASS 15/15 (30s); dueños independientes, NBT legado, dueños offline, crecimiento y propagación; exit 0.
- **Retorno de guardia tras rescate acuático PASS:** `build/water-escape-lab/guard-water-return-integrated-20261214b` (`head=feature/autonomous-village@45de6733`); 21/21 checks, 482 ticks, `episodeResets=1`, `prematureEpisodeReset=false`, `distanceAtDry=68.15`, `bestDistance=2.80`, `returnMovement=true`, `walkTargetObserved=true`; `BUILD SUCCESSFUL in 1m 10s`, exit 0. La corrida auxiliar `...20261214a` también fue PASS (526 ticks) pero conservaba una etiqueta `head` heredada; se cita la `b`.
- **Telemetría de retirada PASS:** `build/retreat-telemetry-lab-20261214`; caso A `RETREAT_FAILED_OR_SUCCESS` con `initialThreatUuid`=`tacticalThreatUuid`=`comparedThreatUuid`; caso B `RETREAT_COMPARISON_UNAVAILABLE` con `reason=INITIAL_THREAT_UNAVAILABLE`; `RESULT PASS tick=65`, 50s, exit 0. La recuperación post-retirada ya estaba medida en Phase55 (875 eventos `ATTACKER_RECOVERY_HEAL`, 5 atacantes, 0 violaciones de gracia/cap).
- Documentos corregidos: `docs/PENDIENTE.md` (bullets de Soul Lichen y retirada), addendas en `2026-12-12-SOUL-LICHEN-PERSISTENCE.md`, `2026-12-12-AGGRESSIVE-ZOMBIE-RETREAT-TELEMETRY.md` y `2026-12-07-GUARD-WATER-RETURN-DEBOUNCE-AND-VALIDATION.md`; informe `2026-12-14-RUNTIME-RECONCILIATION-LICHEN-WATER-RETREAT.md`.
- Pendientes restantes: handoff/dirección Qwen (bloqueado/no disponible), límites de cobertura (FakePlayers/laboratorio, sin cliente visual ni adquisición natural), optimización opcional de snapshots NBT de minions y limpieza opcional de refs remotas; A2/C4 no se reabren (Phase55 PASS vigente).

---

# CHECKPOINT VIGENTE — DEVILRPG (14-dic-2026, medición headless de zombis y fix de build navHarness)

## Bloque activo — verificación headless sin cliente

- Base canónica `bc87dd15`; fix de build `2431552b` integrado por fast-forward en `feature/autonomous-village` y publicado en `origin` (0/0); rama local `fix/nav-harness-debug-retention` eliminada tras verificar integración (ref remota conservada); worktree limpio. Código de producción sin cambios.
- **Regresión de build corregida:** `compileJava -PnavHarness=true` compilaba `debug/**` y el `doLast` del 13-dic lo borraba; `NavScenarioHarness.class`/`TacticalPursuitRuntimeProbe.class` ausentes. El intento `build/av/tactical-pursuit-runtime-20261214a` arrancó servidor (`Done (2.727s)`) pero nunca activó la sonda ni escribió `fin.txt`; abortado limpio, fixture inválido. El fix omite la limpieza de `debug/` solo cuando `navHarness=true`; el build normal sigue limpiando (verificado). `compileJava -PnavHarness=true --rerun-tasks` → BUILD SUCCESSFUL 37s.
- **Sonda táctica headless PASS** (`build/av/tactical-pursuit-runtime-20261214b`, servidor dedicado, superflat, 17 FakePlayers + 17 `AggressiveZombieEntity` reales, muro BEDROCK, 100 ticks): `TACTICAL_PASS`; 17/17 conservaron target/goal, avanzaron ≥1 bloque, redujeron distancia ≥1.5 y siguieron vivos; displacement min/avg/max 2.000/5.964/8.246; progreso 2.163/5.787/7.916; 42 búsquedas globales, 42 reanudadas, 0 fallidas; 17 propietarios; maxTick 88.596 ms, p95 57.953 ms; 7 sin LOS / 10 recuperaron visión; `BUILD SUCCESSFUL in 55s`, exit 0, 0 java residual; sin excepciones.
- **Sonda servidor dedicado empty-found-route PASS** (`build/nav-empty-found-route-server-20261214-02`, sin cliente): A incremental `4,101,0`→`5,101,0`: `exception=none`, `pending=false`, `alcanzoMision=true`, `routeEmpty=true`, `expansions=1`; B síncrono igual; C control `-5,101,0`→`1,101,0`: `routeNodes=5`; `RESULT PASS tick=22`; `BUILD SUCCESSFUL in 52s`, exit 0; sin excepciones ni java residual.
- Suite completa de la rama del fix: `gradlew.bat test -x createMinecraftArtifacts -x processResources --console=plain -Pa2nDiagnostics=true` → BUILD SUCCESSFUL 2m27s, exit 0, 111 `_TEST: OK`, 0 fallos; log `build/nav-harness-fix-full-test.log`.
- Evidencia: `build/av/tactical-pursuit-runtime-20261214b/` (`fin.txt`, `summary.json`, `metrics.csv`, `tick-trace.csv`, `events.log`, `manifest.txt`), `build/nav-empty-found-route-server-20261214-02/probe-result.txt` y `game/logs/`, logs `build/av/tactical-pursuit-runtime-20261214b-gradle.log`, `build/nav-empty-found-route-server-20261214-02-gradle.log`, `build/nav-harness-fix-compile.log`, `build/nav-harness-fix-full-test.log`; informe `2026-12-14-HEADLESS-ZOMBIE-WALK-AND-EMPTY-ROUTE.md`.
- Límites: FakePlayers inyectados (sin adquisición natural de jugador ni cliente visual); la sonda empty-route llama directamente a `NavPlanner` en servidor real; no es campaña A2 completa ni reabre A2/C4 (Phase55 PASS vigente). Qwen local no disponible; sin revisión atribuida.

---

# CHECKPOINT VIGENTE — DEVILRPG (14-dic-2026, integración rescate acuático de guardias)

## Bloque activo — merge de `test/guard-water-rescue-runtime`

- Merge `425b2dcd` (rama de integración desde `f5d10e16`) integra los 12 commits 05–07-dic de `test/guard-water-rescue-runtime` (`003175c1`..`8905b5dd`); `feature/autonomous-village` avanzó por fast-forward a `a9d32bc5` (limpieza de whitespace documental) y se publicó en `origin`; refs local/remota idénticas (0/0); worktree limpio. Ramas locales de integración y `test/guard-water-rescue-runtime` eliminadas tras verificar integración; refs remotas conservadas como historial de publicación.
- Contenido funcional: `WaterEscapeController` (confirmación de soporte seco de 20 observaciones, tolerancia de 4 ticks, deduplicación por tick), `GuardMarchPolicy.shouldPreserveReturn`, `VillagerGuardGoal` (handoff de navegación al cambiar objetivo y confirmación seca), pruebas `WaterEscapeControllerTest` y `GuardMarchPolicyTest`, tarea Gradle aislada `waterEscapeControllerTest` y 7 informes/docs de la rama.
- Conflictos del merge resueltos solo en `ESTADO-ACTUAL.md` (sección `K`) y `NEXT-SESSION.md` (bloque histórico 07-dic al final); sin conflictos en código ni en `build.gradle`. Whitespace final de dos informes de la rama normalizado en `a9d32bc5`.
- Gate focal: `gradlew.bat compileJava compileTestJava waterEscapeControllerTest --console=plain -Pa2nDiagnostics=true` → `BUILD SUCCESSFUL in 55s`, exit 0, `WATER_ESCAPE_CONTROLLER_TEST: OK (154 assertions)`; log `build/water-merge-gate/focused-diagnostics.log`. Nota: sin `-Pa2nDiagnostics=true` el `compileTestJava` normal falla por diseño (los tests importan `com.chipoodle.devilrpg.debug.*`, excluido del build normal); no es un fallo del merge.
- Suite completa: `gradlew.bat test -x createMinecraftArtifacts -x processResources --console=plain -Pa2nDiagnostics=true` → `BUILD SUCCESSFUL in 3m 8s`, exit 0; 111 líneas `_TEST: OK`, 0 fallos/errores; incluye `WATER_ESCAPE_CONTROLLER_TEST` 154, `GUARD_WATER_ESCAPE_POLICY_TEST` 10, `GUARD_MARCH_POLICY_TEST` 16, `SKILL_CAPABILITY_INTEGRATION_TEST` 416 y `VILLAGE_PERSISTENCE_INTEGRATION_TEST` 648; log `build/water-merge-gate/full-test.log`.
- Runtime: se cita la evidencia retenida de la rama `guard-water-return-integrated-20261206s` (`summary.json` verdict PASS, 21 checks, 584 ticks, `episodeResets=1`; `build/water-escape-lab/`). No se ejecutó un runtime nuevo en este cierre; la validación fresca es estática/unit-policy (focal + suite completa).
- Qwen local no disponible (`llama_status` inalcanzable; MCP Unsloth Studio desconectado); no se atribuye revisión independiente.

---

# CHECKPOINT VIGENTE — DEVILRPG (14-dic-2026, runtime NavPlanner validado)

## Bloque activo — corrección del crash de navegación global

- Fix `d731d8fb` sobre base `906f0eed`; rama `fix/nav-planner-empty-found-route`; runtime ejecutado con el código del fix en HEAD `8cc04fb5` (solo documentación adicional).
- Auditoría de código: agent-2 falló con `TRANSPORT` sin hallazgos; verificación directa del agente principal. `NavGraphSearch.Session.result()` (L238‑251) puede devolver `found=true` y ruta vacía cuando el estado inicial ya cumple la meta; `esMetaGlobal` (L1001‑1006) define la región (≤1.5 horizontal, |dy|≤1); el retorno temprano `start.equals(objetivo)` (L637‑641) no cubre el caso adyacente. `globalFoundPosition` (L973‑979) resuelve el estado terminal sin indexar listas vacías; `NavExecutor.intentarRutaGlobalValidada` (L1813‑1815) descarta la ruta vacía y `NavRouteRebasePolicy.rebase` (L20‑22) conserva la ruta si ancla==actual, sin bucle.
- Runtime aislado **PASS** (14-dic-2026 14:19): `runClient` con GameDir desechable `build/navfix-lab/game`, mundo copia `f3fresh` (LevelName=f3fresh), `options.txt` con las 7 claves obligatorias y `--quickPlaySingleplayer f3fresh`; probe `NavFixProbe`. Job `pwsh-c53aab3b32474d5c`, exit 0; `BUILD SUCCESSFUL in 1m 24s`; log con `Starting integrated minecraft server version 1.21.1` (14:19:36) y `[NAVFIX] RESULT PASS tick=57` (14:19:43); sin `IndexOutOfBoundsException`; sin `java` residual; worktree limpio.
- Casos: A incremental (stack del crash, `planGlobalIncremental`) start `4,101,0` goal `5,101,0` → `pending=false`, `alcanzoMision=true`, `routeEmpty=true`, `expansions=1`, traza `found=true ... routeNodes=0`; B síncrono (`planGlobal`) mismo caso → `PASS`; C control ruta normal `-7,101,0`→`-1,101,0` → `routeNodes=5` en 6 expansiones → `PASS`.
- Evidencia: `build/navfix-lab/run.log`, `probe-result.txt`, `probe-trace.txt`, `compile.log`, `game/logs/latest.log`; fixture/probe en `build/navfix-lab` (ignorado). Informe: `2026-12-14-NAV-EMPTY-FOUND-ROUTE-RUNTIME.md`.
- `tools/a2n/QwenProbe.java` retirado en `ab2f3eef` tras auditoría de referencias (agent-3: sin referencias fuera de docs, JDK‑only, compilado solo con `-Pa2nPopulationQueryHarness=true`).
- Qwen local no disponible (`llama_status` inalcanzable; MCP Unsloth Studio desconectado); no se atribuye revisión independiente.
- Integración completada: `feature/autonomous-village` avanzó por fast-forward de `906f0eed` a `4752ad08` y se publicó en `origin`; refs local/remota idénticas (0/0); rama temática local `fix/nav-planner-empty-found-route` eliminada tras verificar integración (la ref remota `origin/fix/nav-planner-empty-found-route` se conserva en `4752ad08`); worktree limpio. Conservar `build/navfix-lab` como evidencia. `test/guard-water-rescue-runtime` sigue divergente (12 commits 05–07-dic no integrados, base `71a5a4cf`); decisión del propietario, no fusionar sin indicación.

---

# CHECKPOINT VIGENTE — DEVILRPG (14-dic-2026, crash NavPlanner empty-found-route)

## Bloque activo — corrección del crash de navegación global

- Rama actual: `fix/nav-planner-empty-found-route`, base `906f0eed`; commit `d731d8fb` (`fix(nav): handle successful global search with empty route`) publicado en `origin/fix/nav-planner-empty-found-route`; fetch/compare confirmó refs idénticas y worktree limpio.
- Causa confirmada: `NavGraphSearch.Session.result()` devuelve `found=true` y ruta vacía cuando el estado inicial ya satisface la meta; `NavPlanner.advanceGlobalSearch` indexaba el último nodo y provocaba `IndexOutOfBoundsException (-1)`.
- Corrección: `NavPlanner.globalFoundPosition(result, start)` devuelve el inicio para éxito con ruta vacía, el último nodo para ruta no vacía y null si no hay éxito. Tres regresiones agregadas en `NavSearchBaselineTest`.
- Validación canónica: Gradle 8.8 + JDK 21 real (`/opt/jdk-21/bin/java`): `compileJava`, `compileTestJava`, `navBaselineTest`, `policyTest` con `--rerun-tasks`: **BUILD SUCCESSFUL**, 5/5 tareas ejecutadas; `NAV_SEARCH_BASELINE_TEST: OK (122 comprobaciones)`; todas las suites de `policyTest` terminaron en OK.
- AegisDesk declara Java 25 incluso si se solicita Java 21. Para esta validación se usó una invocación acotada que delega al JDK 21 instalado; no se modificó ningún archivo de configuración del proyecto.
- Runtime Minecraft de este fix: **NOT RUN YET**, no BLOCKED. La ausencia de DISPLAY/Xvfb no impide asumir que AegisDesk no puede ejecutar `runClient`: existen pruebas previas en `build/navlab/run5.log` y `build/zombie-incident/run2.log` con render thread, servidor integrado, probe y cierre normal. Ejecutar el procedimiento unattended establecido desde AegisDesk/Gradle con GameDir desechable y `--quickPlaySingleplayer`; nunca usar `run/saves`.
- Qwen: endpoint local desconectado; no se atribuye revisión independiente.
- Informe: `2026-12-13-NAV-EMPTY-FOUND-ROUTE-CRASH.md`.
- Los cinco archivos del bloque quedaron incluidos en `d731d8fb`; no hay cambios pendientes en el worktree. No hacer reset/clean ni tocar `run/saves`; artefactos de recuperación Gradle y helpers permanecen en `build/tmp` (ignorado).
- Siguiente acción: ejecutar runtime unattended aislado si se dispone de host con display. El fix ya está publicado en la rama temática; mantener la integración a la rama canónica pendiente hasta resolver la validación runtime o documentar su bloqueo aceptado.

---

# CHECKPOINT VIGENTE — DEVILRPG (13-dic-2026, corrección arranque normal cliente)

## Incidente de carga de mundo al 100% — 13-dic-2026

- Síntoma reportado: cliente Minecraft NeoForge 1.21.1 se queda en pantalla de carga al 100% al entrar a una partida.
- Evidencia inicial del log revisado en esta sesión: el servidor integrado termina de preparar la región y A2N registra modo `none`; acto seguido registra finalización sin ejecutar el modo y comienza `Stopping server`. La ejecución no demuestra por sí sola un bloqueo de generación de chunks; apunta a que el harness diagnóstico está interviniendo en un arranque normal.
- Rama de corrección: `fix/a2n-harness-normal-client-startup`, creada desde `feature/autonomous-village` sincronizada con `origin` en `8ea2b9ae8e21ed7ac25e9291dd9f947876cbf41f`.
- Cambio aplicado en `src/main/java/com/chipoodle/devilrpg/debug/A2NavHarness.java`: al iniciar el servidor, un `MODE` no reconocido (incluido `none`) marca el harness como finalizado/inactivo, emite WARN y retorna; no debe ejecutar la ruta de fallo que detiene el servidor integrado. Los modos diagnósticos explícitos conocidos permanecen habilitados.
- Primer job `0913081c-0030-4287-8d51-7bd69c0059e6`: cancelado deliberadamente al detectar que el diseño actual podía volver a escribir el harness en el output normal; no cuenta como validación.
- Aislamiento añadido en `build.gradle`: `-Pa2nDiagnostics=true` compila a `build/a2n-diagnostics/classes/java/main`; los builds normales eliminan únicamente `build/classes/java/main/com/chipoodle/devilrpg/debug` después de compilar, evitando bytecode residual de harnesses excluidos. No se usa `clean`.
- Compilación normal cerrada: `gradle compileJava -x createMinecraftArtifacts --console=plain`, Java 21 / Gradle Wrapper 8.8, job `e32b4b02-1d36-4329-a1f1-0c8d7b8fc0ef`, exit 0 / BUILD SUCCESSFUL. Inspección posterior: `build/classes/java/main/com/chipoodle/devilrpg` no contiene paquete `debug/`; el class output normal no incluye A2NavHarness. Informe: `2026-12-13-A2-HARNESS-NORMAL-CLIENT-STARTUP.md`.
- El class output normal quedó libre de `debug/**`; el output diagnóstico opt-in `build/a2n-diagnostics/` permanece aislado y no forma parte del classpath normal. No se ejecutó `gradle clean`.
- Qwen 4 sigue sin responder dentro del timeout configurado; no se atribuye revisión paralela.
- Cierre de rama completado y sincronizado: `fix/a2n-harness-normal-client-startup` fue fast-forward a `feature/autonomous-village`; corrección `e63d82e8`, documentación `93d7bc35` y checkpoint final `58f1a3a4`. `feature/autonomous-village` local y `origin/feature/autonomous-village` verificados idénticos (0 ahead/behind), árbol limpio. La rama temática local integrada fue eliminada; se conservaron las refs remotas como historial de publicación. El arranque de cliente Minecraft y entrada a mundo real quedan NOT RUN en esta validación; la prueba desatendida separada debe seguir `TESTING-UNATTENDED-RUNTIME.md`.
- Autorización permanente (confirmada por el usuario el 13-dic-2026): ejecutar sin pedir confirmación adicional las correcciones, pruebas acotadas, documentación, stage de rutas exactas, commit, push, fast-forward/merge validado, sincronización local/remota y eliminación de ramas temáticas locales únicamente tras verificar su integración. Reglas completas en `AGENTS.md`. No dejar archivos temporales de tarea; preservar mundos y campañas A2/C4 aprobadas.

---

# CHECKPOINT VIGENTE — DEVILRPG (12-dic-2026, cierre Phase55 y reconciliación final)

## Cierre del bloque — 12-dic-2026, telemetría de retirada zombi

- Soul Lichen permanece integrado en `origin/feature/autonomous-village` (`ee8aff2f`); informe: `2026-12-12-SOUL-LICHEN-PERSISTENCE.md`.
- SoulWolf: servidor dedicado en dos JVM, prepare **PASS 11/11**, reload/adopción **PASS 23/23**, GameDir `build/a2n/soul-wolf-adoption-20261212-04`; commits `eae7014f` y checkpoint `5f8b6d97`, integrados por fast-forward. Informe: `2026-12-12-SOUL-WOLF-ADOPTION-RELOAD.md`.
- Retirada zombi: `AggressiveZombieEntity` ahora distingue UUID inicial y UUID táctico; calcula el final contra la entidad original, o emite `RETREAT_COMPARISON_UNAVAILABLE` si no está disponible. Prueba UUID: **PASS 9/9**. Commits `961e3bcca3e83169a3b38738141dde1a328ba099` (implementación) y `88142cfa3b3c3ef8335f0bcb03e53df423949c54` (cobertura final); informe: `2026-12-12-AGGRESSIVE-ZOMBIE-RETREAT-TELEMETRY.md`.
- **Gate conjunto PASS:** `gradlew.bat compileJava compileTestJava policyTest --no-daemon --console=plain`, `BUILD SUCCESSFUL`, exit 0, 1m47s. La prueba UUID reportó 9 aserciones dentro de `policyTest`; `a2nFocusedPolicyTest` también había pasado en una ejecución anterior de la versión de 8 aserciones.
- **Límite:** no se hizo una campaña de servidor para observar estos nuevos eventos; esa evidencia runtime queda NOT RUN. No se alteraron los artefactos `build/a2n/` existentes ni Phase55.
- AegisDesk confirmó `LOCAL_LLM_CONNECTION_FAILED` para el modelo configurado `unsloth/Qwen4-35B-A3B-GGUF`; no se atribuye auditoría a Qwen.
- **Publicación confirmada:** `codex/aggressive-zombie-retreat-telemetry` está en `origin`; `feature/autonomous-village` se avanzó por fast-forward de `5f8b6d97` a `b9aba26bea86188f4ec15e56bb124085380a47a5` y se publicó. Código `961e3bcca3e83169a3b38738141dde1a328ba099`, prueba final `88142cfa3b3c3ef8335f0bcb03e53df423949c54`, informe/checkpoint `b9aba26bea86188f4ec15e56bb124085380a47a5`. El árbol quedó limpio en esa verificación; este addendum posterior actualiza el registro del cierre.
- Los tres pendientes solicitados están implementados y documentados. No hay siguiente paso funcional dentro de este bloque; conservar la evidencia y continuar solo con la próxima tarea activa del handoff o instrucción del usuario. No ejecutar `gradlew clean` ni modificar Phase55.

## Reanudación tras interrupción — evidencia persistida

- Se recuperó el runtime canónico `nav-siege-a2-phase55-vertical-safe-rest-20261212-01` desde `build/a2n/`; los artefactos `a2-verdict.txt`, `fin.txt`, `exit.txt`, `prepare.txt`, `nav-trace.log`, `terrain-dump.txt` y el GameDir/logs siguen presentes. No repetir ni limpiar esta campaña: es evidencia de aceptación ya completada.
- Verificación directa de artefactos: `a2-verdict.txt` = `A2_ACCEPTANCE=PASS` (8/8 registrados, 6/6 entradas contractuales, 1 vivo dentro, 4 supervivientes exteriores, 0 sin progreso, 0 terminal FAILED; criterio C4 PASS); `fin.txt` = `C4_PASS`, 16 adultos, 4/4 guardias, 12/12 trabajadores vivos/reanudados, 0 bajas/no resueltos, 5 atacantes retirados, `jobSite=[11,0,0]`, 0 fallos de instrumentación; `exit.txt` = exitCode 0.
- La ejecución cargó 289/289 chunks entity-ticking y liberó 289/289 tickets al cierre; el servidor guardó las dimensiones y terminó normalmente. El `jobId` histórico `7eb6a09a-c0ad-4d24-95d9-94efcbd33dcc` ya expiró del gestor de jobs, por lo que los artefactos persistidos son la fuente de verdad.
- Estado Git al reanudar: rama `fix/nav-planner-resumable-zombies`, HEAD `b492974c681d563bd2b940900c78238a24e0bb07`, sin operación Git activa, 0 archivos staged, 20 tracked modificados y 17 untracked. Conservar todo; no reset, clean ni stash. El diff incluye movilidad A2, aceptación, guardias/pesquería, SoulLichen, harness, pruebas y auditoría DSH; revisar cada grupo antes de stagear rutas exactas.
- Qwen local se volvió a consultar por AegisDesk y sigue desconectado (`LOCAL_LLM_CONNECTION_FAILED`; modelo `unsloth/Qwen4-35B-A3B-GGUF` no disponible). No atribuirle revisión nueva. La auditoría DSH persistida `DSH-AUDIT-MERGE-b492974c.md` se conserva como evidencia independiente ya recibida.
- Higiene verificada en esta reanudación: escaneo de las 20 modificaciones tracked y 17 archivos nuevos, sin whitespace final ni marcadores de conflicto; las 12 reglas de `lint_aldea.py` se reprodujeron sobre sus 17 archivos Java objetivo y no detectaron avisos. El comando Python `lint_aldea.py --strict` no se ejecutó literalmente porque AegisDesk solo permite `gradle/java/javac`; mantener esa limitación explícita.
- Reparación Soul Lichen preservada: `FACE`/`DIRECTION` duplicadas retiradas a favor de las propiedades heredadas de `MultifaceBlock`; `spreadFace` guardado en NBT y configurado en ambos flujos de colocación; `SKILL_LEVEL` permanece en blockstate. Compilación validada, sin prueba runtime específica de crecimiento/persistencia.
- Publicación completada tras revisar y stagear exactamente 37 rutas: commit `0f5c3c3382e9683633f35ce2c28201a10f182a87` (`fix(a2): close Phase55 acceptance and C4 recovery`), push correcto a `origin/fix/nav-planner-resumable-zombies`, PR #3 fusionado a `feature/autonomous-village` con merge commit `8221d8833dea04bef85840ec89dbc4a6efc63b2c`. GitHub confirmó PR `merged=true`; tras `git fetch`, el branch remoto temático coincide con `0f5c3c33` y `origin/feature/autonomous-village` apunta al merge `8221d883` (un commit por delante del checkout local). Worktree local limpio. La rama temática no se borró porque AegisDesk no expone branch-delete/switch en esta sesión; no tocarla manualmente sin herramienta explícita.


## Estado de continuación — 12-dic-2026, última actualización

- **Cierre A2/C4 confirmado:** campaña canónica `nav-siege-a2-phase55-vertical-safe-rest-20261212-01`, seed `12345`, Phase A/B 3000/12000, recovery1200, globalSlice32; job `7eb6a09a-c0ad-4d24-95d9-94efcbd33dcc` SUCCEEDED, exit0. `a2-verdict.txt`: overall PASS; 8/8 registrados, 6/8 entradas, 1 atacante vivo dentro, 4 exteriores con progreso, 0 sin progreso y 0 terminal FAILED. `fin.txt`: C4_PASS; 16/16 adultos vivos, 4/4 guardias combatieron, 12/12 trabajadores vivos/reanudados, 0 bajas/no resueltos, 5 retirados para recuperación, `jobSite=[11,0,0]`, 0 fallos de instrumentación.
- **Fixture y shutdown:** 289/289 chunks entity-ticking listos en un tick; los 289 tickets se liberaron al cerrar. Servidor guardó todas las dimensiones y terminó normalmente. Resumen final `navigationAccepted=true c4Accepted=true overallAccepted=true`.
- **Validación de políticas:** `a2nFocusedPolicyTest` job `fc80d61a-ff5f-4b68-91a6-454d46080d52` PASS en 1m41s: NavLeap19, C4 32, A2 11, vertical build39, global slice7, terrain matrix37, scenario contract253 y demás suites focalizadas verdes. La aserción obsoleta de descenso máximo4 se actualizó para el contrato real de NavLeap (descenso10, daño estimado máximo10HP, reserva16HP). El gate completo anterior también validó compileJava/compileTestJava y alimentos/NBT, aunque se detuvo en esa aserción vieja.
- **Qwen:** el endpoint local consultado por AegisDesk está desconectado (`LOCAL_LLM_CONNECTION_FAILED`); no se atribuye una revisión nueva a Qwen en esta sesión. Los cambios locales existentes se conservaron y no se descartó ni sobrescribió trabajo de Qwen.

## Registro cronológico intermedio — 12-dic-2026 (supersedido por el cierre PASS del encabezado vigente)

Las notas siguientes conservan la secuencia de implementación y los intentos intermedios. Cualquier frase que diga que A2/C4 está pendiente o sin runtime corresponde al momento histórico de esa nota; prevalece el cierre canónico Phase55 PASS documentado arriba y en el informe final.

- **Nuevo recurso de movilidad en implementación:** salto balístico de emergencia inspirado en el impulso de embestida/salto de la cabra vanilla. Solo se intenta tras fallar ascenso/descenso/aproximación y confirmar que no hay una acción BUILD/BREAK inmediata utilizable. La trayectoria se simula contra colisiones y chunks cargados; exige aterrizaje con soporte/AABB válidos, sin lava/superficies dañinas y avance horizontal real. Los límites actuales de `NavLeapPolicy` son subida máxima 2, descenso máximo 10, daño de caída estimado máximo 10 HP y reserva de salud de 16 HP; el daño real se deja a vanilla. Cooldown 100 ticks y máximo 4 intentos por misión. Impulso diferido después de vanilla AI/MoveControl para que no sea sobrescrito. Política pura `NavLeapPolicy` con 17 aserciones; `compileJava` PASS en gate `139a4637-55f2-4844-9d57-759f5a5670a2`, pero el job falló después en `processResources`: el montaje Windows no permite aplicar modo 777 a `build/resources/main/assets`. No es un error Java. Gate de tests `38ad6932-bd9a-4cf8-aa6b-42123937bb3c`: PASS, `compileJava` UP-TO-DATE, `compileTestJava` PASS y 17 políticas enfocadas PASS; `NavLeapPolicyTest` 17/17, A2 acceptance 11/11 y C4 acceptance 32/32. El montaje Windows no admite chmod 777 en el directorio raíz `assets`; se descartó el ajuste de permisos ineficaz. Se compararon SHA-256/tamaño de `src/main/resources/assets` contra `build/resources/main/assets`: 495 archivos, 0 diferencias. El launcher `RunA2n` excluye `processResources`/`processTestResources` y reutiliza ese output verificado. El primer lanzamiento `8ece31be-acf3-4784-b810-c96d33f33158` se canceló durante la recompilación redundante; los bytecode principales ya estaban validados. `RunA2n` ahora excluye `compileJava` además de NeoForm y el copiado de recursos verificados. El runtime `c854ada1-2c41-4d17-a994-9075d5fb4e3c` no llegó al servidor: el compileJava interrumpido anterior dejó incompleto `build/classes` y faltó `HarvestFarmlandMixin`. Compilación completa `compileJava --rerun-tasks` job `6cc9f0c8-33e9-423f-a297-c982f6c2f23e`: PASS en 2m11s. Verificado bytecode `NavExecutor` con `EMERGENCY_LEAP_START`/`EMERGENCY_LEAP_IMPULSE`, `NavLeapPolicy` y ambos mixins, incluido `HarvestFarmlandMixin.class`. El runtime fallido `...-02` se descarta. GameDir nuevo `nav-siege-a2-goat-leap-20261212-03` preparado y runtime lanzado con job `a838b379-5dbe-446d-953c-424250c141d0`, 3000/12000 + 1200, global slice 32; trazas nav/global/stair/candidates/combat activadas. Servidor arrancó correctamente (`Done (15.358s)`), `A2N ARRANCADO modo=raid`, `traceNav=true`, `traceGlobalSearch=true`; generación del mundo nuevo completada sin errores de mixin. Runtime actual en fase B, tick 3600: 8/8 zombis vivos, 5/8 cruzaron perímetro y 4/8 dentro. Aún no hay `EMERGENCY_LEAP_START`; el UUID `dcc8ca0f-4b2f-497a-b181-f346ef52ff76` en `(569,119,533)` apunta a `(597,71,533)` y acumula rechazos por no encontrar aterrizaje con límite original de 3 HP. La evolución posterior de la política superó aquella propuesta intermedia de 4 HP: el código actual permite hasta 10 HP estimados con reserva de salud de 16 HP, descenso máximo de 10 y conserva contadores de rechazo (`blockedArc`, `unsupported`, `fitRejected`, `damageRejected`, etc.). El gate actual recompila el arnés canónico y debe terminar antes de usar el bytecode en una campaña nueva. El intento `373c34e6-023e-47bd-92a1-3684a2197dcb` había expuesto además los errores preexistentes de `SoulLichenBlock` (FACE/DIRECTION duplicadas y llamada inexistente `setSkillLevel`); corregidos usando propiedades de `MultifaceBlock` y nivel ya persistido en blockstate. GameDir aislado preparado: `nav-siege-a2-goat-leap-20261212-01`, seed `12345`, EULA aceptada explícitamente; runtime ya iniciado. **No hay validación runtime todavía; no declarar resuelto A2 hasta inspeccionar `fin.txt` y las trazas.**
- Se revisó la documentación vigente, el diff local y la campaña retenida `nav-siege-a2-c4-guard-fish-fix-20261212-01`. Se preservaron modificaciones preexistentes; no se cambió de rama ni se descartaron artefactos.
- Causa de navegación A2: `NavExecutor` devolvía el control cuando A* global seguía pendiente, antes de movilidad local acotada. IDX4 (UUID `4e80982d-5457-4ccc-a008-3fdb48583626`) no tenía soporte en sus 27 candidatos de escalera; IDX8 (UUID `b0d2e51f-ba65-43b7-8378-992dd3137b71`) requería ascenso de 17 bloques. Se añadió fallback de ascenso, descenso validado y aproximación, manteniendo la frontera A*.
- `tools/a2n/lanzar-a2n.ps1` elimina un `globalSlice` heredado y fija 32 expansiones/tick. El arnés canónico Phase55 mide la ventana final 10.800–12.000 con progreso acumulado por tick, distancia recorrida, cambio estructural de ruta/destino/índice, objetivo y estado; escribe `a2-verdict.txt`. C4 reconoce descanso seguro solo bajo el contrato profesional completo.
- **Segundo bloqueo de runtime identificado:** el arnés canónico todavía forzaba 289 chunks con `setChunkForced` dentro de `prepararRaidFixture`. Un thread dump del servidor mostró el hilo principal bloqueado en `ServerChunkCache.getChunk`. La implementación asíncrona ya existente en la copia debug usa `A2HarnessTicketController.forceEntityTicking`, polling `hasChunkAt`, timeout de 600 ticks y liberación de tickets. Se portó esa máquina de estados al arnés canónico; el fixture ahora espera `C4 CHUNKS READY` y no hace carga síncrona.
- Se portó también el tracking acumulado de progreso de la ventana final: `rVentanaFinalUltimo`, recorrido por UUID y progreso observado en cualquier tick de la ventana. La evaluación compara nodos/destino/índice de ruta estructuralmente, no por identidad de objeto.
- `RunA2n.java` quedó corregido para seleccionar Java 21 (por defecto `/opt/jdk-21`, configurable con `A2N_JAVA_HOME`), Gradle Wrapper 8.8, un worker, heap 1G y `jna-tmp` aislado por RunId. Requiere que `PrepareA2nGameDir.java` haya preparado `eula.txt` y `server.properties`.
- Validación anterior a este último port: `compileJava` PASS y `a2nFocusedPolicyTest` PASS (A2 11, C4 32, vertical build 39, global slice 7, terrain matrix 37 y otras políticas); `git diff --check` PASS. **La compilación de la nueva carga asíncrona aún no está validada.** `javac -d build/a2n tools/a2n/RunA2n.java` PASS con Java21 y `git diff --check` posterior al port PASS. Ahora hay un job independiente `compileJava` activo, Java21/Gradle8.8, offline, heap3G y cuatro workers; esta sesión canceló su compilación duplicada de 1G para evitar competencia. No se atribuye ese job a Qwen sin evidencia; esperar su resultado y repetir con heap1G/un worker si falla.
- Runs descartados como evidencia: `nav-siege-a2n-phase55-20261212-02` quedó bloqueado en carga síncrona y fue detenido antes de generar mundo; `nav-siege-a2n-phase55-20261212-03` falló antes de runtime porque su runner usó Java 25 con Gradle 8.8. El RunId propio `nav-siege-a2-vertical-fallback-20261212-01` se detuvo antes de generar mundo para evitar servidores simultáneos.
- Qwen local continúa desconectado; no atribuirle cambios no verificados. AegisDesk está operativo.
- **Estado supersedido:** el gate independiente y la campaña canónica Phase55 ya terminaron PASS, según el encabezado vigente y el cierre del informe `2026-12-12-A2-GLOBAL-PENDING-VERTICAL-FALLBACK-REMEDIATION.md`. No volver a ejecutar el runtime por este pendiente; el trabajo restante es higiene, revisión, pruebas finales y publicación.


## Estado verificado en esta sesión

- Workspace: `/workspace`; rama `fix/nav-planner-resumable-zombies`; HEAD `b492974c681d563bd2b940900c78238a24e0bb07`. `git fetch origin` + `git_compare` confirmaron `relation=identical`, 0 commits locales y 0 remotos pendientes.
- Árbol inicialmente limpio salvo `docs/autonomous-village/DSH-AUDIT-MERGE-b492974c.md` sin seguimiento; preservar y revisar ese artefacto, no descartarlo.
- AegisDesk operativo (Java 25 disponible; builds del proyecto deben usar Java 21 y Gradle Wrapper).
- Qwen local: al 12-dic `local_llm_status` reportó `connected=false`, modelo `unsloth/Qwen4-35B-A3B-GGUF` no disponible. No hay nueva delegación/resultado Qwen verificable en esta sesión. La auditoría DSH ya guardada identifica al agente como ruta DeepSeek/Qwen4; sus hallazgos se contrastan con Git y código, no se asume que el endpoint local esté disponible.
- Auditoría `DSH-AUDIT-MERGE-b492974c.md`: merge base real `71a5a4cf` (corrige el dato histórico erróneo `0f10836c`); merge delta cuatro archivos, cambios Java solo comentarios/Javadoc, sin superficie A*/nav ni conflictos. Señala un encabezado vacío duplicado de RESCATE en este archivo y la sonda temporal `tools/a2n/QwenProbe.java` todavía presente.
- Se eliminó únicamente el encabezado vacío duplicado de RESCATE en `NEXT-SESSION.md`; se conservó el checkpoint vigente completo y todo el contenido histórico útil.
- `tools/a2n/QwenProbe.java` estaba presente en este punto; retirado el 14-dic-2026 en `ab2f3eef` tras confirmar referencias y autorización. No incorporarlo al producto.
- Gate Gradle posterior al merge: job `39df74d1-d5c0-4717-9b54-2fb672ca814d`, `gradle test -x createMinecraftArtifacts --console=plain -Pa2nDiagnostics=true`, Java 21 / Wrapper 8.8, exit 0, `BUILD SUCCESSFUL in 9m38s` (15 tareas; 9 ejecutadas, 6 UP-TO-DATE). `compileJava`, `policyTest`, suites food/POI/skills/persistencia y `test` completaron. Evidencia clave: `ATTACKER_RETREAT_POLICY_TEST` 22, `ATTACKER_THREAT_POLICY_TEST` 18, `NAV_STAIR_RETRY_POLICY_TEST` 10, `A2_C4_ACCEPTANCE_POLICY_TEST` 25, `NAV_PLANNER_STATE_TEST`, `SKILL_CAPABILITY_INTEGRATION_TEST` 416 y `VILLAGE_PERSISTENCE_INTEGRATION_TEST` 648; `NAV_SCENARIO_CONTRACT_TEST` 253 es contrato declarado, no runtime. Hubo advertencias JNA/OSHI por fallo de mapeo de biblioteca nativa en el entorno Linux, pero la suite siguió y terminó exit 0; warnings Gradle por APIs deprecadas, no fallos.
- Intento redundante de runtime post-merge `0fd17c95-4683-48fd-b166-9a9e09d8ac1c` fue cancelado antes de producir campaña; solo se preparó un GameDir aislado y se preservó. Se descubrió después la campaña completa más reciente `build/a2n/nav-siege-a2-gates-20261212-01` (semilla aleatoria, no reutilizar como evidencia post-fix).
- Campaña baseline `nav-siege-a2-gates-20261212-01` (semilla aleatoria): 8/8 registrados/entraron, 5 vivos dentro a tick 12.000, 15 retiradas, 273 curaciones y un `NAV_FAIL` rearmado hasta `PLANNING`. C4 FAIL: murieron los cuatro guardias fundadores y un granjero; 11 adultos, 11/12 trabajadores vivos, 10/12 reanudados; el pescador no reanudó por lago sin peces. Evidencia histórica en `2026-12-12-C4-GUARD-SURVIVAL-FISHERY-FORENSICS.md`.
- Campaña post-fix `nav-siege-a2-c4-guard-fish-fix-20261212-01` (seed 12345), job `f38a5dff-ab23-4c93-a07c-2c91101b415f`: SUCCEEDED. C4 defensa: 16/16 adultos, 4/4 guardias combatieron, 12/12 trabajadores vivos, 0 bajas, 8 atacantes retirados, fishery 5→6 peces, 11 asignaciones de puesto, 0 huérfanas/duplicadas y 0 fallos de instrumentación. C4 se marcó FAIL solo porque un clérigo descansaba de forma segura (goal y JOB_SITE presentes, sin ataque ni monstruos a 22 bloques); se agregó `safeRestCountsAsResumed` con siete aserciones, aún sin ejecutar. A2 ingress: solo 6/8 cruzaron radio68; idx4 quedó en un risco alto sin soporte para escalera, idx8 quedó bloqueado en el acceso elevado junto al lago congelado con timeouts de acercamiento/rotura. 8/8 vivos a tick12.000, 4 dentro, 8 retirados; 9 retiros, 713 curaciones, 319052 registros de traza, 0 descartados, 0 fallos de instrumentación. El `A2NavHarness.class` de esa ejecución era anterior a la instrumentación nueva; las clases de gameplay sí contienen los cambios.
- Siguiente secuencia: (1) ejecutar `policyTest` y `compileJava --rerun-tasks` con `a2nDiagnostics=true` y `a2nPopulationQueryHarness=true` para validar safe-rest y refrescar `A2NavHarness.class`; (2) corregir la navegación de idx4 (descenso desde risco sin soporte) e idx8 (acceso ascendente/obstruido junto al lago), sin reducir el requisito 8/8 ni elegir una semilla fácil para ocultarlo; (3) revisar `AggressiveZombieEntity`, `NavExecutor` y `NavPlanner` para que las acciones de terreno sin progreso activen una ruta alternativa/rearm acotado y el descenso/BUILD controlado respete daño, soporte y presupuesto; (4) ejecutar campaña aislada con RunId nuevo y exigir 8/8 entraron, >=5 vivos dentro a tick12.000, 16/16 adultos, 12/12 vivos/reanudados (incluida solo la excepción de descanso seguro), cero bajas, >=4 retirados, peces añadidos, puestos limpios y 0 fallos de instrumentación; (5) actualizar docs, diff-check, commit y push solo después de PASS real. Nunca declarar PASS sin logs.

---

# HISTÓRICO — CHECKPOINT DEVILRPG A2 (10-dic-2026, cierre de campaña y remediación de supervivencia)

## Estado actual — prevalece sobre los checkpoints históricos

- Rama `fix/nav-planner-resumable-zombies`; HEAD base `0f10836cb6ce321e2468a6b62ea0813c2ae8b342`, sincronizado con `origin` antes de esta tanda local. No cambiar de rama ni descartar cambios.
- **Correcciones locales de navegación/fixture:** túnel ampliado de 12 a 18 pasos (6 planes × 3) dentro del presupuesto compartido de 40; A* global con cuota adaptativa por propietario (6 ms global/tick, tope 1,5 ms/propietario); retry de escalera con backoff de 20 ticks tras `NO_PROGRESS`; spawn exige cara superior estable, excluye hojas, pies/cabeza libres, soporte y al menos un vecino cardinal transitable (desnivel ±1); descenso natural solo se acepta si el ejecutor valida la columna física. El presupuesto A* local admite `-Pa2nNavBudget`.
- **Gate C4 corregido:** mínimo 16 aldeanos adultos vivos dentro del radio horizontal auditado, 12/12 profesionales vivos/reanudados/con goal, cero bajas/no resueltos, cuatro guardias que combatieron, asignaciones limpias, cero fallos y al menos cuatro atacantes retirados. Los C4_PASS históricos con 13/15 aldeanos o 2 retirados eran falsos positivos.
- **Última campaña completa:** `nav-siege-a2-gates-20261210-01`, job `d7b82f1c-4def-44f1-a8e9-9fa802e0df02`, GameDir aislado, seed `9151551203303290336`, Phase A=3000, Phase B=12000, Recovery=1200, budgets global=32000/local=20000. Job terminó `SUCCEEDED`, exit 0.
  - Spawn: 8/8 válidos; cada atacante tuvo `support=true`, `spawnSturdy=true`, `fits=true`, `fluidFeet=false`.
  - A2: **FAIL**. Los 8/8 entraron alguna vez al perímetro; 2 estaban dentro en el snapshot de tick 3000; los ocho murieron antes del tick 8400; al tick 12000 había 0 vivos y 0 dentro. El núcleo recibió 49 golpes, pero la presión defensiva terminó eliminando a todos los atacantes.
  - C4: **FAIL con el gate estricto**, no falso PASS. `fin.txt`: `supervivientes=15` (mínimo 16), `retiradosParaRecuperacion=0` (mínimo 4); 12/12 trabajadores vivos y reanudados, 0 bajas/no resueltos, 11 asignaciones JOB_SITE limpias y 0 fallos de instrumento. Guardias combatieron.
  - Combate: 157 eventos `A2_DAMAGE` (146 `minecraft:mob_attack`, 3 `minecraft:arrow`, 8 `minecraft:fall`); predominó el daño de guardias. Cinco atacantes recibieron al menos un daño de caída y uno murió directamente por `fall`. Hubo 13 `RETREAT_STARTED`; varios atacantes consumieron el límite de 2 maniobras y aun así murieron. IDX8 llegó a 1,0846 de salud en tick 6314 y murió en tick 6332, después de haber usado 2/2 retiradas.
- **Remediación de supervivencia recién aplicada, aún sin validar:** `AttackerRetreatPolicy.MAX_RETREATS` 2→4; nuevo `canStartRetreat` centraliza el presupuesto y cooldown; `AttackerThreatPolicy` ahora recibe presupuesto/cooldown y su trigger de grupo al 95% ya no es anulado por la segunda validación del umbral del 85% en `iniciarRetirada`. No se modifican guardias, daño, atributos, armadura ni invulnerabilidad. Pruebas ampliadas a 18 y 8 aserciones (incluye el límite exacto del 95%).
- **Suite Gradle completa:** job `7c97d562-fe50-40d0-94d0-6d2f2c747522`, `gradle test -x createMinecraftArtifacts --console=plain -Pa2nDiagnostics=true`, Java 21, `BUILD SUCCESSFUL`, exit 0, 7m33s. Incluyó compilación, policyTest y persistencia de aldea (648 assertions). El test nuevo `AttackerThreatPolicyTest` se agregó al build.gradle después de iniciar ese job; se ejecutó aparte en `a2nFocusedPolicyTest`, job `df4d34fe-1e32-4289-8e31-1a8231b3eba5`, `BUILD SUCCESSFUL`, exit 0, 26s: retirada 18, grupo 8, NavPlanningTickBudget 19, NavStairRetry 10, C4 policy 25, StairBuildResult 12, TunnelPlan 31, DropColumn PASS, TerrainMatrix 37 y ScenarioContract 253 (contrato declarado, no runtime).
- **Qwen 4:** AegisDesk devolvió `LOCAL_LLM_CONNECTION_FAILED`; no se recibió auditoría verificable. No atribuirle conclusiones. No usar Desktop Commander.
- **Sin commit/push todavía.** El árbol contiene cambios locales de esta tanda en navegación, arnés, C4, políticas de retirada y documentación. Tras suite: revisar diff completo y gates, ejecutar una campaña A2 nueva con la política de 4 maniobras y gates C4 estrictos, actualizar este checkpoint y los informes, `git diff --check`, stage solo archivos de esta tarea, commit y push normal. A2 y C4 permanecen FAIL hasta demostrar lo contrario.
---

# CHECKPOINT VIGENTE — DEVILRPG A2 (10-dic-2026, posterior al run tunnel18)

## Estado más reciente — prevalece sobre checkpoints históricos inferiores

- Rama: `fix/nav-planner-resumable-zombies`; base remota sincronizada antes de esta iteración. No cambiar de rama ni descartar los cambios locales.
- Última campaña completa analizada: `nav-siege-tunnel18-seed9151551203303290336-20261210-01`. 8/8 registrados, 7/8 entraron alguna vez, tick 12.000: 6 vivos y 5 dentro. El arnés emitió `C4_PASS`, pero la auditoría del contrato lo invalida: `supervivientes=13` (mínimo 16), aunque `retiradosParaRecuperacion=6` (mínimo 4). A2 FAIL por IDX4, único superviviente exterior sin progreso en los últimos 1.200 ticks.
- Auditoría del gate C4: también `nav-siege-spawn-validated-20261210-01` emitió C4_PASS con `supervivientes=15` y `retiradosParaRecuperacion=2`; incumple ambos mínimos. Ambos `C4_PASS` históricos son falsos positivos del arnés. Ya se implementó `A2C4AcceptancePolicy`: exige al menos 16 aldeanos adultos vivos y 4 atacantes retirados, además de los gates C4 existentes; `A2C4AcceptancePolicyTest` cubre los límites.
- IDX4 apareció sobre `minecraft:cherry_leaves`; la traza confirmó que el soporte que aceptó el arnés era follaje. Terminó en `555,98,528`, último movimiento tick 3.136, A* global pendiente 11.890/32.000 y constructor de escaleras sin candidato válido entre 60. El fixture aceptaba una superficie con colisión, pero no un suelo estable de spawn.
- Corrección local en `A2NavHarness`: exigir cara superior estable y excluir `BlockTags.LEAVES`; registrar bloque de soporte. La búsqueda sigue exigiendo salida vecina, espacio de pies/cabeza y AABB.
- Corrección local en `AggressiveZombieEntity`: backoff de 20 ticks tras `NO_PROGRESS` sin progreso, invalidado por cambio de posición/objetivo y bypass para escalón pendiente/cadencia. Se distingue el despeje real de acceso con un booleano por llamada; el texto de motivo ya no determina `ACCESS_CLEARED`.
- Nueva política y test: `NavStairRetryPolicy` / `NavStairRetryPolicyTest`; añadido al gate `policyTest`.
- Corrección local en `NavPlanningTickBudget`: cuota adaptativa por propietario, techo 1,5 ms, presupuesto global fijo 6 ms, máximo 17 propietarios. Con 8 propietarios la cuota prevista es 750 μs; con 17 no cambia (~353 μs). No aumenta el presupuesto global.
- El límite de túnel permanece en 18 pasos / 6 planes por misión, dentro del presupuesto compartido de 40 bloques; no elevarlo más sin nueva evidencia.
- Validación: `policyTest` job `a2539231-e5a0-457c-8210-1debd691a11d` se detuvo tras 8 min sin resultado ni salida terminal; estado CANCELLED (`COMMAND_INTERRUPTED`), no PASS. Pruebas puras aisladas: `NavPlanningTickBudgetTest` 19, `NavStairRetryPolicyTest` 10, `A2C4AcceptancePolicyTest` 11, `TunnelPlanPolicyTest` 31 y `StairBuildResultTest` 12 aserciones, todas OK. `NavDropColumnPolicyTest` no se ejecutó aislada porque necesita tipos Minecraft/NavRoute. Compilación `compileJava compileTestJava -x createMinecraftArtifacts -x processResources` en job `784143f1-a3b1-4810-8c3b-920d379c3ff3`, Java 21, RUNNING al último sondeo.
- Qwen 4: AegisDesk confirma `connected=false` y `defaultModelAvailable=false`; el servidor local no es accesible. No hay auditoría paralela verificable ni se le atribuyen conclusiones. No usar Desktop Commander.
- Siguiente secuencia: (1) cerrar/leer el job de compilación; (2) ejecutar un gate enfocado de las políticas modificadas (no repetir la suite de 8 min sin telemetría); (3) probe corto con GameDir nuevo y confirmar 8/8 spawns en suelo estable; (4) campaña A2 completa en GameDir aislado, Phase A=3000, Phase B=12000, RecoveryTicks=1200, budgets global=32000/local=20000; (5) verificar supervivientes >=16 y retirados >=4 en C4, además de cada criterio A2; (6) documentar, diff-check, commit y push. El contrato `A2-ACCEPTANCE-CRITERIA.md` permanece intacto. No declarar PASS si algún superviviente exterior no muestra progreso en la ventana final.
- El usuario autorizó continuar y tomar decisiones sin pedir nuevas autorizaciones; no volver a detenerse para solicitar permiso.

---

# CHECKPOINT VIGENTE — DEVILRPG A2 (10-dic-2026, post run spawn-validado)

## Estado operativo más reciente — prevalece sobre checkpoints históricos

- Rama: `fix/nav-planner-resumable-zombies`; base publicada: `4c9c82c5`. Hay cambios locales **sin commit** en `TunnelPlanPolicy.java`, `TunnelPlanPolicyTest.java`, `NavTerrainMatrixTest.java`, `NavScenarioContractTest.java`, `build.gradle`, `A2NavHarness.java` y documentación. No cambiar de rama ni descartar cambios.
- Run completo: `build/a2n/nav-siege-spawn-validated-20261210-01/`, ticks 12.000 + recuperación a 13.200.
- C4 **PASS**: `fin.txt` confirma 12/12 trabajadores vivos y reanudados, 0 bajas, 0 no resueltos, 2 atacantes retirados para recuperación y 0 fallos de instrumento.
- A2 **FAIL** por un solo superviviente exterior sin progreso final: 8/8 spawns válidos (`support=true`, `fits=true`, sin líquido); 7/8 entraron al perímetro; tick 12.000 tuvo 2 vivos, 6 muertos y 1 vivo dentro. IDX7, dentro, se movió en tick 11.298. IDX4, fuera en radio 72,48, no se movió desde tick 7.475 y acabó en (588,76,528).
- IDX4 agotó 4/4 planes y 12/12 pasos de túnel; los 12 pasos tuvieron `soporte=true` y `aabb=true`. Colocó 10 escalones verificados. Se quedó intentando `DROP-EN-CURSO` hacia (585,79,528), sin progreso en la ventana final. El criterio A2 no se ha relajado.
- Cambio local ya aplicado, aún sin validar: `TunnelPlanPolicy.MAX_PLANS_PER_MISSION=6`, `MAX_STEPS_PER_MISSION=18` (3 pasos × 6 planes). Cada paso abre dos bloques: máximo teórico 36, dentro del presupuesto compartido de 40 bloques; no se amplía ese presupuesto ni la cadencia de 60 ticks. Pruebas actualizadas para quinta/sexta activación y tope 18.
- Suite completa antes de este último cambio: BUILD SUCCESSFUL (6m13s) con `gradle test -x createMinecraftArtifacts -x processResources --console=plain -Pa2nDiagnostics=true`. Después de cambios, repetirla.
- `processResources` falló únicamente al forzar `--rerun-tasks` por error del filesystem al asignar modo 777. `compileJava` sí compiló las fuentes diagnósticas. Para builds/tests usar `-x createMinecraftArtifacts -x processResources`; para runtime, `runServer -x createMinecraftArtifacts -x processResources`.
- Qwen 4 sigue sin aceptar las llamadas de auditoría: endpoint local HTTP 400 en `local_llm_chat` y `local_llm_analyze_code`. No atribuirle revisión.
- Siguiente: (1) ejecutar suite con el tope 18; (2) crear un GameDir/run nuevo con `-Pa2nGlobalBudget=32000 -Pa2nNavBudget=20000`, Phase A=3000, Phase B=12000, RecoveryTicks=1200; (3) exigir A2 completo al tick 12.000 y C4 en `fin.txt`; (4) actualizar docs, diff-check, commit y push. No declarar PASS si IDX4 u otro superviviente exterior incumple progreso en los últimos 1.200 ticks.

---

# CHECKPOINT VIGENTE — DEVILRPG A2 (10-dic-2026)

## Estado vigente; prevalece sobre los addenda históricos inferiores

- Rama: `fix/nav-planner-resumable-zombies`; commit publicado `4c9c82c5` (`Fix per-mission tunnel budget and record A2 runtime findings`).
- Corrección publicada: `TunnelPlanPolicy.java` eleva el presupuesto de pasos por misión de 6 a 12 (3 pasos × 4 planes), con tres pruebas actualizadas y documentación de checkpoint/evidencia en `2026-12-10-A2-TRACE-RECOUNT-AND-TUNNEL-BUDGET-FIX.md`.
- Gate completo: `gradle test -x createMinecraftArtifacts --console=plain -Pa2nDiagnostics=true`, Java 21, BUILD SUCCESSFUL; detalles/assertions en el informe del 10-dic.
- Runtime post-parche ya retenido en `build/a2n/nav-siege-tunnelbudget-20261210-01/`: traza 69,383,181 bytes, 192,225 eventos, 0 malformados; C4_PASS. A2 **FAIL**, no cerrar como PASS: 6/8 entraron al perímetro (umbral cumplido), 0 atacantes vivos dentro del anillo al tick 12.000 y los tres supervivientes carecieron de movimiento durante los últimos 1.200 ticks.
- Corrección del presupuesto de túnel probada en runtime: IDX8 completó 4/4 planes y 12/12 pasos verificados (soporte y AABB verdaderos). Esto cierra el defecto concreto 6→12, no la aceptación A2 completa.
- Causas residuales: IDX4 agotó 8.000 expansiones globales sin ruta; IDX7 agotó 12/12 ascensos; IDX8 agotó 4/4 intentos de ascenso con timeout en cara 731,68,533 y quedó con A* global pendiente 3.850/8.000. No ampliar presupuestos/reintentos sin tratar la causa física y medir impacto.
- Qwen 4 no respondió a la auditoría: endpoint local HTTP 400 en analyze y chat. No atribuirle revisión.
- Job runtime redundante `6807541c-3c4d-4e70-9df3-cc9153bdf484` fue cancelado tras regeneración NeoForm prolongada sin crear un GameDir nuevo; no cuenta como prueba ni alteró el run `-01`.
- Commit `4c9c82c5` creado y enviado a `origin/fix/nav-planner-resumable-zombies`; el cambio acotado está publicado. Mantener la rama y no hacer reset, clean, stash ni cambiar de rama.
- Siguiente trabajo A2: (1) resolver búsqueda global de IDX4 sin disparar CPU/tick; (2) corregir timeout físico del ascenso IDX8 revisando centrado/lease/actuador antes de ampliar reintentos; (3) permitir continuación segura de IDX7 solo con cara válida y progreso. Luego ejecutar de nuevo campaña 12.000 + C4 y exigir todos los criterios del contrato `A2-ACCEPTANCE-CRITERIA.md`.
- Referencia completa y evidencia por tick: `docs/autonomous-village/2026-12-10-A2-TRACE-RECOUNT-AND-TUNNEL-BUDGET-FIX.md`.

---

# CHECKPOINT VIGENTE — NAVEGACIÓN TÁCTICA REANUDABLE (08-dic-2026)

## Addendum de continuidad — instrumentación A2N y colaboración Qwen (08-dic-2026)

- Rama observada: `fix/nav-planner-resumable-zombies`; HEAD base de referencia `253a0839355035347661a5baa54083e3ef2ddae0`. Estado Git al último chequeo: cambios locales preservados en `build.gradle`, este checkpoint, informe de reconciliación, `A2NavHarness.java`, `AggressiveZombieEntity.java`, `NavExecutor.java`, `NavPlanner.java`, `NavPlannerStateTest.java`; untracked `NavRouteDuplicatePolicy.java` y sondas bajo `tools/nav/`. No cambiar rama, no limpiar, no stash/reset ni descartar archivos.
- La relectura de `nav-siege-metrics-20261208i/nav-trace.log` confirmó que los ocho atacantes se mueven al principio y quedan inmóviles después de raid tick 280–293 (907–920 muestras sin movimiento). La traza antigua no permite separar entity ticking detenido de un ejecutor/path navigation estancado. Ver el informe fechado `2026-12-08-RESUMABLE-ZOMBIE-PURSUIT-RECONCILIATION.md`.
- Instrumentación propuesta: `ai-health.tsv` incluye `entityTickCount`, `aiStepCallsDiagA2()`, `effectiveAi`, `noAi`, `meleeHold`, UUID/distancia del target, goals activos, `PathNavigation` y `NavExecutor.diag()`. Se corrigieron escapes duplicados del TSV y se verificaron 18 columnas por lectura. Validación `gradle test --console=plain`: PASS, job `a9d6495b-ad7d-4d09-9e49-64159c473474`, exit code 0, Gradle Wrapper 8.8/Java 21, 10m15s; 16 tareas (9 ejecutadas, 7 up-to-date). **El build normal excluye `debug/**`, así que este PASS no compiló `A2NavHarness.java` ni validó el escritor TSV.** Las clases de producción y los contadores en `AggressiveZombieEntity` sí compilaron. Siguiente paso: build/runtime aislado con `-Pa2nDiagnostics=true`.
- Revisión y corrección del TSV completadas por lectura estática: header y filas usan escapes Java válidos (`\\t`, `\\n` en strings; `'\\t'` en char), con 18 columnas/campos. Se añadió `meleeHold` y `targetDistanceSqr`; el contador directo de `aiStep()` evita inferir IA solo desde `tickCount`. El escritor aún requiere compilación del source set diagnóstico (`-Pa2nDiagnostics=true`) y runtime.
- Política permanente de trabajo paralelo en `AGENTS.md` y `CHATGPT-COLLABORATION-POLICY.md`: delegar tareas concretas a Qwen 4 por AegisDesk, preferentemente auditoría independiente de solo lectura, y contrastar/documentar. Conectividad confirmada: modelo `unsloth/Qwen4-35B-A3B-GGUF`; Qwen recibió fragmentos reales y entregó revisión del latch de melee y del esquema TSV. Informe parcial: `QWEN-4-A2-NAV-STALL-REVIEW.md`; encargo original: `QWEN-4-A2-NAV-STALL-AUDIT.md`. Qwen no accede directamente al workspace: ChatGPT le suministra fragmentos. Hallazgo prioritario: `NavExecutor.tick()` conserva `TRAVERSING` y no incrementa `tickCalls` mientras `meleeHoldDiagnostico` está activo. Es una pausa válida si el target sigue en melee; no está demostrado que explique los ocho atacantes. La siguiente corrida debe correlacionar `meleeHold`, `targetDistanceSqr`, `aiStepCalls` y `navDiag`.
- No se ejecutó campaña A2N completa. El gate runtime de asedio sigue abierto; el launcher oficial no debe saltarse y requiere sus precondiciones de rama/árbol limpio.
- Run exploratorio `nav-siege-liveness-20261208j` ejecutado con `-Pa2nDiagnostics=true`: `compileJava` compiló A2NavHarness y el escritor TSV correctamente (solo aviso de API deprecada); Minecraft 1.21.1/NeoForge 21.1.249 arrancó, creó el GameDir aislado, generó el terreno y la aldea, y se apagó normalmente. `gradle runServer` terminó exit 0, pero **el veredicto del arnés fue INVALIDO**, no PASS: faltó `-Pa2nMaintenanceHook=true`; log `C4 MAINTENANCE ERROR: IllegalStateException: A2 maintenance hook disabled`; `fin.txt` confirma `INVALIDO (raid) - RAID FIXTURE INVALIDO - Edit 4 | fallosDeInstrumento=1`. El fixture se detuvo antes del spawn de atacantes/`traceInit`; no produjo `ai-health.tsv` ni midió movimiento. No fue bug de navegación ni fallo de compilación. JNA/OSHI produjo warnings por `failed to map segment from shared object`, pero el servidor arrancó; no fue la causa de INVALIDO. El GameDir `...20261208j/game` ya está usado y NO debe reutilizarse.
- Runs posteriores completados: `nav-siege-liveness-20261208k` identificó que sin un jugador conectado los chunks forzados por el mecanismo anterior no garantizaban entity ticking; la pausa observada cerca del tick 295 no fue meleeHold. Se implementó `A2HarnessTicketController` con NeoForge `TicketController.forceChunk(..., ticking=true)`, registrado en el mod event bus y usado solo por el harness diagnóstico. Build diagnóstico `compileJava` PASS.
- Run `nav-siege-liveness-20261208m`: 289/289 tickets aceptados y liberados, cero jugadores, 8/8 atacantes recibieron entity ticks y `aiStep()` hasta 1199. Aun así C4_FAIL: guardas 0/4, trabajadores 11/12 reanudados y atacantes 0/8 dentro del muro.
- Run extendido `nav-siege-liveness-20261208n`, job `51e8f0e0-94c3-462e-b1b6-41743981364c`, fases A=600/B=6000/recuperación=100: **C4_PASS**. Log y `fin.txt` confirman guardas 4/4 combatieron, trabajadores 12/12 reanudaron, 0 bajas y 0 trabajadores no resueltos; tickets 289/289 liberados. Gradle exit 0. Sin embargo, navegación A2 sigue sin aceptación: 5/8 atacantes entraron alguna vez al perímetro, 0/8 dentro de la muralla, 3 muertos; pared 978/992 con 7 columnas no sólidas. Umbrales A2 no definidos; no declarar A2 PASS.
- Evidencia detallada y limitaciones en `docs/autonomous-village/2026-12-08-A2-HEADLESS-LIVENESS-AND-TICKING-TICKETS.md`. Los archivos separados `ai-health.tsv` y `nav-trace.log` del run n quedaron vacíos; la evidencia runtime viene de `game/logs/latest.log` (1,578 líneas, 132,664 registros de traza informados por el logger).
- Siguiente foco: navegación vertical/descenso y travesía real (IDX2/3/6/7/8), sin reabrir el arreglo de ticking ni relajar los criterios C4. Launcher A2N oficial sigue sujeto a las precondiciones originales de rama/árbol limpio; no saltar el guard.



- **Repositorio:** `chipoodle/DevilRpg`, workspace `/workspace`.
- **Rama activa:** `fix/nav-planner-resumable-zombies`. `origin` sincronizado al cierre (`git_fetch` + `git_compare`: `relation=identical`, `localOnly=0`, `remoteOnly=0`). Commits relevantes: `dca91126`, `9cb25bf6`, `240ae96d`, `5fad90cf`, `19de47ec` (fixture runtime), `4e31ea48` y `9fbc3e4f` (checkpoint 3/3); consultar `git log` para el HEAD exacto.
- **Cambios locales de la tarea:** `NavPlanner.java`, `NavPlanningTickBudget.java`, `NavPlanningTickBudgetTest.java` y `2026-12-06-RESUMABLE-ZOMBIE-PURSUIT.md`. Preservados juntos en la rama.
- **Cambio adicional de robustez:** la coordinación presupuestaria reconoce que un servidor nuevo puede reiniciar `getTickCount()` dentro de la misma JVM; elimina leases de la época anterior. La instrumentación utiliza el tick del servidor, no el gameTime por dimensión.
- **Validación de esta sesión:** `gradle compileJava compileTestJava --console=plain` Java 21 PASS, exit 0, BUILD SUCCESSFUL en 19m45s; NeoForge `sourcesWithNeoForge` 654.75s y `compiledWithNeoForge` 1006.32s (5364 fuentes). `gradle test --console=plain` PASS, exit 0, BUILD SUCCESSFUL en 6m11s; incluye `SKILL_CAPABILITY_INTEGRATION_TEST` (416), `VILLAGE_PERSISTENCE_INTEGRATION_TEST` (648), `WATER_ESCAPE_CONTROLLER_TEST` (137), `NAV_PLANNING_TICK_BUDGET_TEST` (10), contrato de escenarios (253) y resto de políticas. Aviso JNA no impidió la suite. Runtime táctico no-siege 3/3 PASS (`...u`, `...v`, `...w`): 17/17 zombis por corrida conservaron target/goal, avanzaron ≥1.5 bloques y sobrevivieron; 0 búsquedas fallidas y 0 agotamientos de presupuesto. Máximos durante persecución 281.758/120.631/124.980 ms; p95 75.304/69.757/84.145 ms. Run w eliminó el error del generador flat, pero registró un retraso de preparación de 2.152 s antes de la ventana de medición. Además, runtime traversal `nav-tactical-pursuit-20261208b` PASS 5/5 y campaña ampliada `nav-traversal-20261208a` PASS 7/7: BREAK, BUILD, DROP, STEP_UP y combinaciones; 44/44 búsquedas completadas, 0 fallidas y 0 agotamientos. DROP aislado también PASS tras un deadline local transitorio recuperado en una corrida anterior. El run ampliado registró backlog de preparación 3.839 s/76 ticks antes de la ventana de navegación. Límite: targets FakePlayer inyectados, no adquisición natural ni cliente visual. Detalle en [informe de reconciliación 08-dic](2026-12-08-RESUMABLE-ZOMBIE-PURSUIT-RECONCILIATION.md).
- **Runtime:** persecución no-siege 3/3 PASS con 17/17 zombis por corrida; traversal 7/7 PASS (BREAK/BUILD/DROP/STEP_UP y combinaciones), más A* incremental 5/5 y DROP aislado PASS. El único gate pendiente es A2N raid/asedio. El launcher PowerShell fija `feature/autonomous-village` y requiere árbol rastreado limpio; AegisDesk es Linux Gradle/Java, por lo que hace falta runner acotado compatible con la rama temática sin eludir guardas. **Minecraft EULA: el usuario confirmó el 08-dic-2026 que ya la aceptó hace tiempo; no volver a preguntarle en sesiones futuras.** Antes de cada servidor desechable, comprobar `eula.txt` del GameDir y, si falta, escribir `eula=true` usando esta aceptación ya confirmada. No tocar mundos originales. Adquisición natural de jugador y cliente visual son límites de cobertura del fixture FakePlayer, no defectos observados.
- **Guardias:** la corrección de «Asaltando la guarida» mediante `GuardMarchPolicy` está implementada. La prioridad/salida acuática cuenta con pruebas estáticas y Run K PASS 15/15. No reabrir como defecto funcional; regresiones adicionales son cobertura.
- **Skills:** el árbol/capability está operativo; `SKILL_CAPABILITY_INTEGRATION_TEST` tiene evidencia de 416 assertions. No mantener Mana Pool ni el sistema de skills como pendiente. Las notas antiguas de GUI son límites históricos, no prueba de defecto actual.
- **Minions:** optimización de snapshots NBT cada 300 ticks sigue siendo propuesta de rendimiento, no defecto funcional ni bloqueante.
- **Integración:** rama temática publicada como WIP en `origin/fix/nav-planner-resumable-zombies`; compilación, tests, runtime no-siege 3/3 y traversal 7/7 PASS. No fusionar a `feature/autonomous-village` hasta completar la regresión runtime de asedio.
- **Workspace residual no versionado:** `build.gradle` aparece M en Git status pero `git diff` no muestra cambio textual; dos copias auxiliares de la sonda (`tools/nav/TacticalPursuitRuntimeProbe.java`, `tools/nav/runtime-probe-src/`) permanecen untracked y no fueron incluidas en el commit. No limpiar ni borrar sin autorización específica.
- **Preservación:** no ejecutar `clean`, reset, stash, force-push ni tocar mundos de `run/`; Harness no es obligatorio.

---

# CHECKPOINT VIGENTE — INTEGRACIÓN SOUL WOLF + WIP NAV RESCATADO EN RAMA TEMÁTICA (07-dic-2026)

- **feature/autonomous-village (rama predeterminada):** HEAD `02659f1c`, sincronizada con origin (`rev-list` `0 0`, árbol limpio). Incluye el merge `ec66c983` de `origin/fix/soul-wolf-health-persistence-r2` (preservación de salud del lobo alma tras atributos/adopción, animación de mordida y cobertura de tests). El gate completo `gradle test` BUILD SUCCESSFUL exit 0 quedó registrado en `02659f1c`.
- **Nueva rama temática `fix/nav-planner-resumable-zombies`:** creada restaurando el stash `b936ae44` (WIP persecución de zombi reanudable + sonda Qwen) sobre base `71a5a4cf`, que también es el merge-base con feature. Commit WIP `2d152fb2` (9 archivos, +540/−31): `NavPlanningTickBudget` + `NavPlanningTickBudgetTest`, cableado de persecución reanudable en `NavExecutor`/`NavGraphSearch`/`NavPlanner`, actualización de `NavPlannerStateTest`, nota de diseño `2026-12-06-RESUMABLE-ZOMBIE-PURSUIT.md` y `tools/a2n/QwenProbe.java` (sonda temporal de conectividad — eliminar antes de merge). Push de rama nueva a origin con tracking; `0 0`.
- **Gate WIP:** `gradle test` BUILD SUCCESSFUL exit 0, verificación definitiva con salida a archivo (`build/gate-wip-verify.log`, no en stdout porque la salida del runner se truncaba): todas las suites personalizadas reportaron OK, incluidas `VILLAGE_PERSISTENCE_INTEGRATION_TEST` (648 aserciones), `SKILL_CAPABILITY_INTEGRATION_TEST` (416), `NAV_TERRAIN_MATRIX_TEST` (36, escenarios RUNTIME) y `NAV_SCENARIO_CONTRACT_TEST` (253; contrato declarado, NO evidencia runtime). Los WARN de "plano/n?cleo NBT descartado" en el log son salidas negativas esperadas de las pruebas de persistencia, no fallos.
- **Stashes preservados (no eliminados):** `stash@{0}` = WIP nav (contenido ahora comprometido en `2d152fb2`, duplicado seguro); `stash@{1}` = backup de sincronización ChatGPT (contenido integrado en feature vía el merge soul-wolf). Eliminarlos solo tras confirmar recuperación sin ambigüedad; nunca sin aprobación explícita.
- **Pendientes para la próxima sesión:** continuar la persecución de zombi en `fix/nav-planner-resumable-zombies`; resolver la lista abierta de ChatGPT (docs desactualizadas, evidencia runtime); validar runtime aislado según AGENTS.md (`--quickPlaySingleplayer`, GameDir aislado, `options.txt` obligatorio, sin SendKeys/clics/ESC, watchdog y kill del árbol del run); retirar `QwenProbe.java` antes del merge de la rama WIP (retirado el 14-dic-2026 en `ab2f3eef`).
- **Entorno:** aviso cosmético `git: 'credential-manager-core' is not a git command` en stderr de algunas operaciones git (config preexistente; autenticación, push y fetch funcionan). Gradle usa daemon de un solo uso por invocación; los `JavaExec` de suites custom no son up-to-date y se reejecutan siempre.

---

# CHECKPOINT VIGENTE — RESCATE ACUÁTICO / REANUDACIÓN TRAS SUSPENSIÓN (04-dic-2026)

- **Estado al 05-dic-2026:** AegisDesk operativo. `origin/HEAD` identifica `feature/autonomous-village` como rama predeterminada; `git_fetch` y `git_compare` confirmaron `relation=identical` con `origin/feature/autonomous-village`. HEAD actual `4e9decc1ce61c351d6987d1664e3a1cc9b20e87f`, commit `fix(guards): preserve water rescue until dry support`. El rescate acuático quedó comprometido directamente en la rama predeterminada antes de formalizar el flujo temático; no reescribir ni retirar ese historial. A partir de ahora, toda tarea nueva usa rama propia.
- **Flujo Git nuevo:** rama temática `test/guard-water-rescue-runtime` creada desde el HEAD sincronizado, aún sin commits y reservada para validación runtime; rama `docs/git-branch-workflow` activa para documentar la política. El documento histórico `2026-12-03-MASTER-CHECKPOINT-RECONSTRUIDO.md` fue preservado en un stash nuevo `ca89700e58eca8b712f6f99cc5fdae7299ed8543` (selector observado `stash@{0}`); no se aplicó ni eliminó. El stash anterior `1ea2b1c6aa2aa98d5cabdc63316159e755d16403` permanece intacto. Al cerrar la rama documental, restaurar el checkpoint histórico con `git_stash_apply` y verificarlo; conservar ambos stashes hasta confirmar recuperación sin ambigüedad.
- **Corrección implementada:** la política `GuardWaterEscapePolicy.shouldPrioritizeRescue` tiene 4 parámetros y ya no usa `sleeping` como condición; se completaron las llamadas de `VillagerGuardGoal` para usar esa firma. Test de policy ampliado para comprobar que un guardia dormido no pierde prioridad de supervivencia. El gate posterior sí se ejecutó: `gradle test` PASS, Java 21, Gradle Wrapper 8.8, exit 0, 8m04s; Guard policy 10 assertions, WaterEscapeController 137, Skill Capability 416, Village Persistence 648, POI 15 casos sin fallos. Informe `2026-12-04-REVALIDACION-GRADLE-TEST.md`.
- **Hallazgo de auditoría:** una llamada de cinco argumentos había quedado en `canUse`, otra en `canContinueToUse` y otra en la rama `destino == null`; todas fueron actualizadas. Una cuarta invocación de `canContinueToUse` y la invocación de `tick` ya usaban cuatro argumentos. Confirmado por lectura del archivo tras las ediciones.
- **Validación estática:** diff revisado y `gradle test` PASS sobre el árbol de trabajo (job `1a92abaf-3443-4e81-8955-9fe46ef06eec`, exit 0, 8m04s). Runtime de zombies y regresiones de combate/patrulla/marcha/equipo/retorno/descanso siguen pendientes.
- **Siguiente gate:** runtime aislado para reanudación de tareas tras llegar a suelo seco, combate/marcha durante rescate y ciclo equivalente del zombi; después diff final, fetch/compare, stage explícito, commit y push si la rama sigue sin divergencia. Nunca usar `/workspace/run/world`.
- **Política actualizada:** `CHATGPT-COLLABORATION-POLICY.md` formaliza que ChatGPT dirige cambios, Harness es excepcional y commit/push se realizan cuando el conjunto solicitado esté verificado; no force-push.

---

# CHECKPOINT VIGENTE — AUDITORÍA DE CONSISTENCIA (03-dic-2026)

- **Repositorio:** `chipoodle/DevilRpg`; rama `feature/autonomous-village`.
- **HEAD local:** `15cdbd61b0f2ed4c8e1e8a38dd733480172a417a`; ref local `origin/feature/autonomous-village` y HEAD remoto GitHub coinciden.
- **Git status:** NO VERIFICADO; no afirmar árbol limpio ni ausencia de untracked.
- **Identidad:** `/workspace` contiene DevilRpg (Gradle root/mod ID `devilrpg`, paquete `com.chipoodle.devilrpg`). AegisDesk es solo el conector de archivos, no el proyecto. Harness queda fuera del flujo actual salvo petición expresa.
- **Política vigente:** [CHATGPT-COLLABORATION-POLICY.md](CHATGPT-COLLABORATION-POLICY.md). Los contratos Harness y workflow antiguos quedan archivados.
- **Docs reconciliados:** índices actualizados a persecución del zombi del mundo de 60 bloques (no 48); la auditoría arquitectónica de navegación queda supersedida por la migración WaterEscapeController y la validación posterior.
- **Código observado:** EscapeWaterGoal delega el episodio en WaterEscapeController; VillagerGuardGoal usa el mismo controlador con Brain/VillageManager como autoridad de movimiento. Orilla seca validada con NavWaypointCellPolicy.
- **Código observado:** persecución mundo 60 bloques + LOS + memoria 120 ticks; asedio conserva FOLLOW_RANGE propio. El cambio de objetivo reinicia `attackTicks` en el código actual.
- **Minions:** preservación del déficit de salud presente en código; helper de prueba corregido para evaluar el booleano real. Según validación externa reportada por Codex (04-dic-2026), `compileJava`, `compileTestJava` y `policyTest` terminaron PASS con Java 21 y Gradle Wrapper 8.8; incluye políticas de guardias, salud de minions y navegación. No confundir con runtime Minecraft, que sigue pendiente. `compileTestJava` y `policyTest` no se ejecutaron.
- **Guardia «Asaltando la guarida»:** causa estática confirmada en `VillagerGuardGoal`: marcha programada dejaba `marchando=true` aunque faltara equipo y el destino fuera el puesto del pueblo; pausaba rescate y evitaba rotación de patrulla. Corregido con `GuardMarchPolicy`; además, estar en agua suspende temporalmente almacén/marcha para que `WaterEscapeController` rescate primero. Runtime en partida real pendiente.
- **Otros pendientes:** latencia melee y persistencia de minions requieren runtime actual; la optimización de snapshots NBT sigue siendo propuesta.
- **Cambios locales de esta auditoría:** `VillagerGuardGoal.java`, nuevos `GuardMarchPolicy.java`/`GuardMarchPolicyTest.java`, registro de test en `build.gradle`, corrección de `MinionHealthPreservationPolicyTest.java`; además política, índices y nuevo informe. No se modificó otra mecánica de producción.
- **Validación estática (04-dic-2026):** Codex reportó ejecución directa dentro del contenedor AegisDesk con Java 21 y Gradle Wrapper 8.8: `compileJava compileTestJava policyTest` → `BUILD SUCCESSFUL in 35m 47s`, 5 actionable tasks ejecutadas. Las tres tareas reportaron PASS; solo avisos de APIs obsoletas y operaciones unchecked. Esta evidencia procede de Codex, no de la llamada MCP de ChatGPT. El job MCP `e72b8d4c-cff6-4adb-a6ef-c4c909ee8c10` dejó de estar disponible (`COMMAND_JOB_NOT_FOUND`/resultado expirado), así que no se puede reconciliar su estado final desde MCP. No declarar runtime Minecraft PASS. No se ejecutó `clean`. Git status, commit y push siguen sin verificarse/realizarse. No se borró ni movió ningún archivo o mundo.
- **Informe:** [2026-12-03-PROJECT-CONSISTENCY-AUDIT.md](2026-12-03-PROJECT-CONSISTENCY-AUDIT.md).
- **Siguiente gate:** se detectó y corrigió otro detalle en `VillagerGuardGoal.start()`: preserva la asignación `equipando` calculada por `canUse()` para no perder la revisión diaria de un guardia ya equipado. Se añadió un caso a `GuardMarchPolicyTest`. Validación del cambio en curso: job AegisDesk `4640d189-6e2f-43e2-837c-fbf824add86b`, Java 21, `gradle compileJava compileTestJava policyTest`. Al terminar, preparar validación runtime acotada de guardias (marcha sin equipo, rescate acuático, revisión diaria y rotación de patrulla) y salud de minions (daño, descarga/carga de chunk y reingreso). Antes de runtime, confirmar Git status/diff con un medio autorizado; no asumir árbol limpio ni commit/push.

---

# CHECKPOINT HISTÓRICO — AUDITORÍA DE CARPETAS/WORKSPACE (SOLO LECTURA)

- **SHA:** `38771d96dff2f4d0d86fe9fc564b087990152475`; local == remoto; árbol limpio.
- **Workspace real:** `D:\Documents\DevilRpg-autonomous`; Docker AegisDesk lo monta como `/workspace` (RW). Es el único clon/worktree.
- **Problema original:** carpetas `DevilRpg*` en `D:\Documents` eran worktrees enlazados, no clones independientes. Ya se eliminaron los externos y se convirtió el proyecto en repo standalone.
- **Pérdida reconocida:** archivos untracked de worktrees de validación borrados sin backup; commits recuperables, untracked no. No hay Papelera.
- **No se ejecutaron borrados en esta auditoría.** Quedan propuestas de limpieza pendientes de autorización (copias de mundo en `build/incidentlab`/`navlab`, salidas Gradle).
- **Conservar:** `build/water-escape-lab` (311 MB), `build/validation`, `build/*.log`, `run/saves/New World`, `run/saves/New World (1)`, `run/world`, `run/logs` y los 128 scripts no versionados de `build/`.
- Informe completo: [2026-12-03-WORKSPACE-FOLDER-RECONCILIATION.md](2026-12-03-WORKSPACE-FOLDER-RECONCILIATION.md).

---
# CHECKPOINT 03-dic-2026 — POLÍTICA DE PRUEBAS RUNTIME SIN INTERVENCIÓN

- La interfaz de Minecraft puede mostrarse; la ejecución no puede requerir clics, teclado, foco ni botones.
- Configuración verificada: `onboardAccessibility:false`, `narrator:0`, `skipMultiplayerWarning:true`,
  `tutorialStep:none`, `pauseOnLostFocus:false`, `LevelName == carpeta`, `--quickPlaySingleplayer`.
- Probe obligatorio: respawn automático, cierre de TitleScreen/onboarding, cierre final con watchdog, servidor con halt.
- Política completa: [TESTING-UNATTENDED-RUNTIME.md](TESTING-UNATTENDED-RUNTIME.md).
- Regresión que la motivó: el probe del incidente abrió menú/Narrator y se quedó esperando; no volver a usar un
  cliente sin `options.txt`, sin quickPlay correcto y sin auto-cierre.

---
# CHECKPOINT 03-dic-2026 — WATER ESCAPE VALIDADO (CIERRE)

- Base `7aaf435102030e50b6be3197a51f92cef4542747`; PASS asedio real, guardia Brain, dos episodios y sin orilla.
- Defecto real corregido: el zombi aceptaba orilla sumergida; ahora `EscapeWaterGoal` usa `NavWaypointCellPolicy.isStandable(level, feet)`. Regresión en `NAV_WAYPOINT_CELL_POLICY_TEST` (15).
- Fixtures: aldea real + `VillageManager.start` + oleada real; guardia fundador real con Brain; trampas acuáticas con salida liberada sólo tras activación.
- Informe: [2026-12-03-WATER-FINAL-RUNTIME-VALIDATION.md](2026-12-03-WATER-FINAL-RUNTIME-VALIDATION.md).

---
# CHECKPOINT 03-dic-2026 — VALIDACIÓN RUNTIME FINAL (PARCIAL/BLOCKED)

- Base `ed4bf2036193602058adbc1bf1dd17a23139a037`.
- PASS: zombi normal en agua (fase previa) y espera controlada sin orilla (intentos acotados, sin movimiento permanente).
- BLOCKED: asedio real (aldea generada; atacante de oleada no añadido/resuelto; registro rechazado) y guardia Brain (guardia real válido, sin telemetría de salida).
- INVALID FIXTURE: dos episodios consecutivos (no se forzó el primer atasco).
- Automatizadas: WATER_ESCAPE 103, NAV_RECOVERY 10, WAYPOINT 14, GUARD 7; policy/compile/lint/diff PASS. Rendimiento 3,46 ms medio/9 ms máx/0 >50 ms.
- Informe: [2026-12-03-WATER-FINAL-RUNTIME-VALIDATION.md](2026-12-03-WATER-FINAL-RUNTIME-VALIDATION.md).

---
# CHECKPOINT 03-dic-2026 — WATER ESCAPE CONTROLLER MIGRADO

- Base `f20e674b0f8cc3bf9fcc07a28612ebb932277c8d`.
- `EscapeWaterGoal` ya no administra contadores/episodio: sólo adapta `NavExecutor` y `BREAK` al controlador compartido.
- `WaterEscapeController` centraliza entrada/tracking/atasco/dwell/presupuesto/orillas/impulso/fin y admite rango vertical por perfil.
- Runtime: zombi normal en agua→tierra PASS (dist 7,01), jugador en agua→orilla PASS/PARCIAL, water-only 4,17 ms medio/5 ms máx/0 >50 ms.
- Pendiente runtime: asedio real, guardia, repetición de episodios y geometría sin orilla (fixtures no ejecutados/INVALID).
- Informe: [2026-12-03-WATER-ESCAPE-MIGRATION.md](2026-12-03-WATER-ESCAPE-MIGRATION.md).

---
# CHECKPOINT 03-dic-2026 — AUDITORÍA ARQUITECTÓNICA DE NAVEGACIÓN/RECUPERACIÓN

- Base `5e02cf168340d6a5850552437c7caed2fed99b7a`.
- Auditoría: `NavExecutor`+`NavPlanner` son la autoridad compartida; mundo y asedio usan la misma `AggressiveZombieEntity`; `WaterEscapeController` ya es compartido por zombi y guardia; `NavRecoveryController/Policy` y `ObstructionRecoveryPolicy` son las únicas recuperaciones del ejecutor.
- Cambio seguro: `EscapeWaterGoal.canContinueToUse()` delega en `WaterEscapeController.shouldKeepOwnerActive(...)` (elimina condición duplicada).
- Duplicación pendiente: el ciclo de episodio local de `EscapeWaterGoal` (stuck/dwell/budget/orillas) puede migrarse a `WaterEscapeController.tick(...)`; se difiere por riesgo y se documenta.
- Informe: [2026-12-03-NAVIGATION-ARCHITECTURE-AUDIT.md](2026-12-03-NAVIGATION-ARCHITECTURE-AUDIT.md).
- Pruebas: policyTest PASS (`WATER_ESCAPE_CONTROLLER_TEST` 103, `NAV_RECOVERY_CONTROLLER_TEST` 10, `NAV_WAYPOINT_CELL_POLICY_TEST` 14), lint/diff PASS.

---
# CHECKPOINT 03-dic-2026 — NAVEGACIÓN: WAYPOINTS PISABLES, AGUA Y CAMBIO DE OBJETIVO

- **Base:** `4f22a4b076cae25782055273d35c27c83be2619f`.
- **Corrección:** `NavWaypointCellPolicy` pura (celda pisable, sin fluido, búsqueda vertical acotada) usada por `PursueTargetGoal.waypointToward`; `dryApproach` proyecta objetivos sumergidos a orilla seca alcanzable.
- **Runtime:** normal 10/20/35 PASS, escalón 1 PASS, escalera 2 PASS, caída 2 PASS, muro PASS, zombi en agua→tierra PASS (400 ticks), jugador en agua→orilla PARCIAL/PASS, cambio A→B PASS con segundo FakePlayer (tick 167, objetivo B, dist 1,82).
- **Pruebas:** `NAV_WAYPOINT_CELL_POLICY_TEST: OK (14 assertions)`, compile/policyTest/lint/diff-check PASS.
- **Limitaciones:** cambio A→B con FakePlayer, no dos clientes reales; sin navegación acuática completa.
- **Informe:** [2026-12-03-NAVIGATION-WATER-WAYPOINT-STABILIZATION.md](2026-12-03-NAVIGATION-WATER-WAYPOINT-STABILIZATION.md).

---
# CHECKPOINT 02-dic-2026 — PERSISTENCIA DE SALUD DEL LOBO

- **Causa:** la restauración adoptaba/recreaba el lobo y llamaba a `SoulWolf.updateLevel()`, cuyo `setHealth(saludMaxima)` lo curaba.
- **Corrección:** invocación nueva conserva salud completa; recuperación usa `updateLevelPreservingHealth()` y mantiene la salud absoluta guardada, limitada solo por el nuevo máximo.
- **Regresión:** `SoulWolfHealthPolicyTest` (5 assertions), agregado a `policyTest`.
- **Informe:** [2026-12-02-SOUL-WOLF-HEALTH-PERSISTENCE-FIX.md](2026-12-02-SOUL-WOLF-HEALTH-PERSISTENCE-FIX.md).
- **Validación Harness pendiente.** No se ejecutó cliente Minecraft ni runtime desde ChatGPT.

---

# CHECKPOINT 02-dic-2026 — CIERRE NAV 900 EXPANSIONES + FIREBALL

- **Pruebas de cierre ejecutadas:** agotamiento real de 900 expansiones del `NavPlanner` y ciclo completo de `FireballAttackGoal`.
- **Resultado:** PASS en ambas (900 con fixture de laboratorio que amplía el deadline; ver informe).
- **Defecto corregido:** `FireballAttackGoal` no declaraba `requiresUpdateEveryTick()`, por lo que la carga de 240 ticks avanzaba en ticks alternos (~480 ticks reales). Añadido el override mínimo y una aserción de regresión; el test de política pasa a 42 assertions.
- **Limitación documentada:** con `MAX_PLAN_MILLIS=30` el agotamiento real de 900 expansiones no es alcanzable en producción (el deadline aborta antes); la distinción `hitBudget`/`hitDeadline` y la clasificación de `NavExecutor` se validan con el deadline ampliado sólo en el JVM de laboratorio.
- **Informe:** [2026-12-02-NAV-900-AND-FIREBALL-CLOSURE.md](2026-12-02-NAV-900-AND-FIREBALL-CLOSURE.md).

---
# CHECKPOINT 02-dic-2026 — FIX ADQUISICIÓN DE JUGADOR A 61 BLOQUES

- **Reporte Harness:** F3 deadline retry validado en esencial; F3 35 bloques 3/3 PASS, deadline transitorio/persistente PASS, RAID_MOVE y melee PASS. Gate estático PASS. Pendientes del reporte: adquisición a 61 FAIL; agotamiento real de expansiones NOT_RUN; fixture fireball NOT_RUN.
- **Implementación F3:** `87a889b96825533cd8fbf135367b19dbcee51efb`; **documentación:** `0c95098e0fdb48fce1455d1b021a04a475fcc9a7`.
- **Causa 61:** el camino vanilla especial para `Player` usa `getNearestPlayer(targetConditions, ...)` y no consulta `getTargetSearchArea()`; el AABB de 60 no limitaba el `TargetingConditions`, que retenía FOLLOW_RANGE 96.
- **Fix publicado:** `RememberingPlayerTargetGoal.canUse()` ahora establece el rango real de `targetConditions` antes de `super.canUse()`: mundo `min(FOLLOW_RANGE,60)`, asedio conserva FOLLOW_RANGE configurado. Política pura y 3 aserciones nuevas.
- **HEAD de implementación:** `87953e505c2065b04d45f601dfb9a485f7ac762f`.
- **HEAD documental:** `a779b693fa60e3b43e8672066492bdd940249327`.
- **Informe:** [2026-12-02-WORLD-PURSUIT-61-BLOCK-ACQUISITION-FIX.md](2026-12-02-WORLD-PURSUIT-61-BLOCK-ACQUISITION-FIX.md).
- **Validación:** PENDIENTE. ChatGPT no ejecutó Gradle ni Minecraft. No declarar PASS.
- **Siguiente acción:** Harness valida HEAD documental `a779b693fa60e3b43e8672066492bdd940249327` (código `87953e5`), ejecuta compileJava, compileTestJava, policyTest, lint, diff-check; después runtime 59/60/60.1/61, liberar target al alejarse, adquisición asedio 61–96 y RAID_MOVE breve. Solo lectura, sin cambios versionados ni mundo original.
- Los pendientes de agotamiento real de expansiones y fixture de bola de fuego permanecen abiertos, independientes de este fix.

---

# CHECKPOINT 02-dic-2026 — F3 PLANNER DEADLINE RETRY FIX

- **Base diagnosticada:** `07c5740f66cd9fd8bd4e657bcc76a3611e3a6278`; Harness confirmó que el timeout local de 30 ms se confundía con agotamiento de expansiones y disparaba backoff de 80 ticks.
- **Implementación + tests:** `87a889b96825533cd8fbf135367b19dbcee51efb`.
- **Cierre documental:** `1000e371bddd56d751c3c8440b4ed38c92c61ab7`.
- **Corrección:** `NavPlanner.Result` distingue `hitDeadline` del presupuesto de expansiones; `NavExecutor` permite dos reintentos al tick siguiente, sin tocar contadores/backoff de expansiones. Tras dos fallos consecutivos delega al flujo anterior acotado. `MAX_PLAN_MILLIS=30` y el presupuesto 900 permanecen intactos.
- **Pruebas añadidas:** siete aserciones en `NavPlannerStateTest`; nueva política pura `NavPlanningDeadlinePolicy`, ya cubierta por el test registrado en `policyTest`.
- **Informe:** [2026-12-02-F3-PLANNER-DEADLINE-RETRY-FIX.md](2026-12-02-F3-PLANNER-DEADLINE-RETRY-FIX.md).
- **Validación:** PENDIENTE. ChatGPT no ejecutó Gradle, policyTest, lint ni Minecraft runtime. No declarar PASS.
- **Siguiente acción única:** Harness valida el HEAD documental exacto `1000e371bddd56d751c3c8440b4ed38c92c61ab7` (incluye implementación/tests de `87a889b`), ejecuta compileJava, compileTestJava, policyTest, lint estricto y diff-check; si el gate estático pasa, ejecuta F3 tres veces a 35 bloques, fixture de deadline transitorio/persistente, agotamiento real de expansiones y regresiones acotadas de 48/60/61, RAID_MOVE, fireball y melee. Seguir los criterios del informe.
- Harness solo valida; no modifica producción/tests/docs, no hace commit/push ni toca el mundo original. Usar worktree y mundos desechables.

---

## CONTRATO VIGENTE — ZOMBI DEL MUNDO (02-dic-2026)

- Especificación y matriz Harness: [2026-12-02-WORLD-ZOMBIE-PURSUIT-60-FIREBALL-CHARGE.md](2026-12-02-WORLD-ZOMBIE-PURSUIT-60-FIREBALL-CHARGE.md).
- F1/F2 del radio de 48 y memoria absoluta se publicaron después del reporte a11e0ee, pero todavía no tienen validación Harness sobre el HEAD actual. F3 (movimiento intermitente a 35 bloques) sigue abierto y requiere tres corridas con telemetría de NavExecutor, objetivo táctico, NavState, path vanilla, goals MOVE y desplazamiento.
- Nuevo cambio publicado: detección/persecución del jugador del mundo hasta 60 bloques (distancia² 3600), LOS obligatoria, memoria 120 ticks, waypoints 12 bloques cada 20 ticks. Asedio conserva su radio táctico y FOLLOW_RANGE global.
- Bola de fuego: carga interna empieza en 0 al crear el FireballAttackGoal de la entidad; acumula 240 ticks (12 s) mientras tiene objetivo. Al 100 % dispara solo con LOS y dentro de 3–16 bloques; si no puede disparar conserva el 100 %. Tras disparar vuelve a 0 y reinicia el ciclo. La carga no reclama MOVE/LOOK ni detiene la persecución. La cadencia de carga se aplica al FireballAttackGoal compartido por los agresivos, incluidos los de asedio.
- Prueba de política esperada: 42 assertions. Todo el cambio está publicado pero pendiente de compile/test/lint y validación runtime.
- El documento de 48 bloques se conserva como evidencia/histórico del cambio anterior; no usarlo como contrato vigente.

## NUEVOS PENDIENTES — MINIONS, GUARDIA Y LATENCIA DE COMBATE (02-dic-2026)

- Documento de diseño/diagnóstico: [2026-12-02-PENDIENTES-MINIONS-GUARDIAS-COMBATE.md](2026-12-02-PENDIENTES-MINIONS-GUARDIAS-COMBATE.md).
- Minions: captura NBT cada 300 ticks como propuesta a benchmarkear, snapshots por UUID, reemplazo atómico, escalonamiento por UUID de jugador; preservar Stowed/adopción/deduplicación/desconexión/ventana de 5 min. NO implementado.
- Guardia «Asaltando la guarida»: investigar lifecycle de `VillagerGuardGoal`, `marchaDe()`, `objectiveIndex` y descanso; hipótesis aún no confirmada. No alterar descanso ni crear segundo dueño de MOVE.
- Zombies: latencia de golpe. Código actual usa melee range² 4.0 y cooldown de 20 ticks; `attackTicks` no se reinicia al cambiar `selectedTarget`, posible herencia de cooldown. Diagnóstico runtime pendiente; no bajar cooldown ni cambiar alcance/daño sin medición.
- Prioridad: medir y corregir golpe zombi; investigar guardia; benchmark de minions antes de Fase 1.

---

# ZOMBI INMÓVIL Y KIOSCO — CORREGIDOS Y PUBLICADOS (01-dic-2026)

- **Estado:** los dos defectos funcionales están resueltos y verificados en runtime; **sin PASS visual** (cliente no automatizable en este entorno).
- **Informe:** [2026-12-01-ZOMBIE-IMMOBILE-AND-KIOSK-REMOVAL.md](autonomous-village/2026-12-01-ZOMBIE-IMMOBILE-AND-KIOSK-REMOVAL.md) (causa raíz, corrección, pruebas, hashes y límites).
- **Zombi inmóvil — causa raíz:** `PursueTargetGoal` exigía ≤2 bloques para reclamar MOVE en TODOS los contextos; un agresivo del mundo con objetivo a 3–16 bloques solo podía disparar (ningún goal movía y el NavExecutor quedaba IDLE). Corregido con `AdvanceUnderFirePolicy.shouldPursue`: asedio conserva el leash corto (la misión manda) y el zombi del mundo persiguió hasta 24 bloques en aquella versión histórica. El contrato actual de 48 bloques se documenta arriba.
- **Evidencia zombi:** `ZOMBIE_WORLD` PASS 7/7 (14,0→1,3; bola roja en tick 40; sigue acercándose tras disparar; sin teletransporte) y `RAID_MOVE` PASS 2/2 (69,3→2,5 al núcleo, 8 asaltantes vivos).
- **Kiosco — causa raíz:** el obelisco solo sustituía 24 celdas; la generación y el latido seguían construyendo la plataforma 7×7, postes, tejado y escaleras. Corregido con `VillageKioskLayout` (120 piezas), `desmontarKiosco` conservador/idempotente (solo borra si el bloque es exactamente del kiosco, respeta el obelisco y los bloques ajenos, devuelve la plataforma a pavimento), generación sin kiosco y farol del monumento **de pie** en la plaza.
- **Evidencia kiosco:** `KIOSK_LEGACY` PASS 7/7 (116 retirados, segunda pasada 0, obelisco 24/24, integridad 240, bloque ajeno intacto), `KIOSK_RELOAD` PASS 4/4 (no reaparece) y `KIOSK_NEW` PASS 3/3; unitarias `VillageKioskPlanTest` 10 y `VillageObeliskLayoutTest` 119.
- **Pendiente:** verificación visual con cliente y repetir el asedio completo de derrota (no repetido: geometría/autoridad del núcleo sin cambios y `RAID_MOVE` valida la navegación).

---
# MISIÓN AUTÓNOMA DE CIERRE — RESULTADOS (01-dic-2026)

- **Estado:** pendientes de la misión resueltos hasta donde el entorno permite; **derrota real por combate y retrofit de aldea preexistente ahora tienen RUNTIME_PASS**.
- **Informe:** [2026-12-01-MISSION-AUDIT-AND-RUNTIME-CLOSURE.md](autonomous-village/2026-12-01-MISSION-AUDIT-AND-RUNTIME-CLOSURE.md) (clasificación PASS/FAIL/NOT_RUN/BLOCKED, defectos corregidos, hashes y límites).
- **P1 PASS:** `DEFEAT` — 24 asaltantes reales, navegación 67,3→1,0, primer golpe en el tick 883, integridad 240→0, etapas 1 y 2 con 24/24 celdas, aldea `FALLEN`. `RETROFIT_OLD` 10/10 y `RELOAD_OLD` 6/6 sobre una aldea generada sin núcleo.
- **Defecto corregido:** el retrofit usaba la cota medida (77) en vez del nivel fundacional (78); ahora manda el núcleo persistido y, antes de existir, se prueban nivel fundacional y cota con preflight.
- **P2:** `SPAWN` PASS 8/8 (15–40 s, límite 30, posiciones, sin jugador no avanza); retorno del aldeano PARTIAL (mecanismo probado con 7 aserciones, recorrido no observado); visual **BLOCKED** (el cliente arranca y carga mundo, pero no hay quickPlay/captura automatizada en este entorno).
- **Pruebas:** compilación PASS + 7 aserciones de retorno + 5 de dotación; sin repetir suites históricas.
- **Mundo original:** `New World` intacto (SHA-256 `8A8EA7C5…3895`); desviación declarada: el primer intento de cliente cargó/guardó `New World (1)`.

---
# CÓDIGO LOCAL CERRADO — TODO PUBLICADO (01-dic-2026)

- **Estado:** árbol de trabajo **limpio**; todo el trabajo local pendiente publicado en `origin/feature/autonomous-village`.
- **Informe:** [2026-12-01-LOCAL-CHANGES-CLOSURE.md](autonomous-village/2026-12-01-LOCAL-CHANGES-CLOSURE.md) (grupos, evidencia reutilizada, correcciones, pendientes reales y SHA).
- **Publicado:** N5 Water Escape (`2cc1ebe`), protección de spawn Vex (`7bb2482`), minería world-aware + retorno XZ (`7f87fff`), animación de golpe del guardia (`db5ce2d`), escudos iniciales + intervalo local de zombis (`e498bee`) y este cierre documental.
- **Validación:** no se repitieron campañas ni suites históricas. Solo compilación final (`compileJava compileTestJava compileVillageTestJava`) y la prueba focalizada nueva `VILLAGE_GUARD_LOADOUT_POLICY_TEST: OK (5 assertions)`.
- **Pendiente real:** visual con cliente (brazo/escudo y modelos del núcleo), runtime de excavación larga (retorno XZ) e intervalo de zombis 15–40 s sin evidencia runtime (decisión de balance del propietario).
- **No reimplementar:** `VillageCorePolicy/Runtime`, `VillageObeliskLayout`, `GuardWaterEscapePolicy`, `TerrainRampGeometry`, `SpawnProtectionPolicy`, `MineDepthPolicy`, `GuardSwingAnimPolicy`, `VillageGuardLoadoutPolicy`, `VillageGuardLoadoutPolicyTest` ni sus pruebas.

---
# VILLAGE CORE — COMPLETE (01-dic-2026)

- **Estado:** **VILLAGE CORE COMPLETE**. El núcleo de la aldea es un **obelisco de amatista de 24 celdas** con integridad persistente (240), etapas visibles 0/1/2 y daño de asedio por golpes; **la primera aldea (objetivo 0) sobrevivió a un asedio real de 8 asaltantes durante 3.680 ticks (≈3 min) con sus 4 guardias reales**. Publicado en `origin/feature/autonomous-village` (ver commit y push abajo).
- **Rama / HEAD base:** `feature/autonomous-village` / `da6d91f3ba90b2e864e927a6a23df6f296c48862` (antes de esta campaña); árbol de trabajo con N5 + Vex + Village Core.
- **Publicado (push normal, sin force):** `9fe3e7b` *feat(village): implement persistent amethyst core and siege defense* · `781f885` *test(village): cover core integrity, layout, navigation and persistence* · `b418716` *fix(village): measure obelisk exclusion at the plaza level*. Cierre documental: `b708765` (verificado en remoto); este texto se publica en el marcador de verificación posterior.
- **Informe canónico:** [2026-12-01-VILLAGE-DEFENSE-CAMPAIGN.md](2026-12-01-VILLAGE-DEFENSE-CAMPAIGN.md) — §10 tiene implementación, evidencia con SHA-256 y límites. Contrato de diseño/auditoría: [2026-12-01-VILLAGE-CORE-PHASE1-AUDIT.md](2026-12-01-VILLAGE-CORE-PHASE1-AUDIT.md).
- **Autoridad única de derrota:** solo `VillageSavedData.damageCore` resta integridad y solo él marca `occupied` al llegar a 0; `VillageSiegeCorePolicy.laAldeaCaePorNucleo` es la regla que consumen el asedio clásico, la horda y la reconciliación. La campana **ya no se destruye** (queda de POI, reubicada a `x+2`). `occupied` (conquista por núcleo) y `fallen` (caída por horda) siguen separados y ninguno revive una aldea.
- **Combate:** `AggressiveZombieEntity` navega al núcleo persistido y golpea a ≤5 bloques del centro de la base, con cooldown **por asaltante** de 20 ticks (solo en memoria), sonido de amatista, log `[Siege] asaltante #N GOLPEA nucleo … integridad A->B etapa S` y evento `CORE_HIT`. `VillageCoreRuntime` sincroniza `STAGE` en las 24 celdas solo cuando cambia la etapa.
- **Retrofit:** `VillageGenerator.asegurarElObelisco` pre-valida las 24 celdas y los destinos de campana/farol **antes** de escribir; es idempotente, no reinicia integridad, no revive `FALLEN` y cancela todo si hay un bloque ajeno. Se llama en generación nueva, rama «ya construida», `asegurarKiosco` (latido de paz), `preGenerate` y `prepareRepairs`; `VillageManager.asegurarNucleoParaElAsedio` lo asegura antes de una oleada en aldeas viejas.
- **Protecciones:** el obelisco no entra en el plano del obrero (captura y reparación), no se ruina y no se ofrece en creativo. NBT `Cores` valida tipos de campo y normaliza `Integrity=0 → occupied`.
- **Evidencia runtime** (mundos desechables, `build/water-escape-lab/village-core-20261201-core7a/evidence/`): **RETROFIT PASS 13/13**, **RELOAD PASS 11/11**, **SIEGE SURVIVED 2/2** (240→114, 63 golpes reales, etapa 1 en 24/24 celdas, 8/8 asaltantes muertos, 4 guardias vivas), **REAL_TERMINAL PASS 7/7** (la aldea 0 real ya estaba caída: el retrofit se rechaza y no revive). El guardado original no se tocó: `devilrpg_villages.dat` SHA-256 `8A8EA7C5B68F594239C66A29E32F543F1DA53C7CEA25A7D27BFB7F22E4443895`.
- **Pruebas:** `policyTest` + `villagePersistenceTest` **BUILD SUCCESSFUL**: core policy **40**, obelisco **119**, nav núcleo **6**, persistencia **648**, terreno **31**.
- **NOT_RUN (no confundir con hecho):** caída de una aldea **por combate en vivo** (la aldea resistió; la transición 0 → `occupied` → `FALLEN` sí está probada con la misma llamada de producción), verificación visual con cliente real (modelos/etapas/partículas, brazo/escudo) y aldea real *activa* con obelisco (la del jugador ya estaba caída).
- Siguiente si se retoma: tunear el daño del guardia por arma/atributo y el kit enemigo por índice si se quiere una derrota posible, prueba de caída en vivo con oleada mayor, y cliente real para la capa visual.

---

# CHECKPOINT 30-nov-2026 — WATER ESCAPE GOAL LIFECYCLE FIX

- **HEAD de implementación:** `00450e3a42bf3d017260486673f3fe1c3f101ba0` (sobre base `4ab2d43b44de41b7a5eaf6d6b6a4cf2e4d17fe4e`).
- **Informe:** `docs/autonomous-village/2026-11-30-WATER-ESCAPE-GOAL-LIFECYCLE-FIX.md`.
- **Defecto demostrado:** `VillagerGuardGoal.stuckTicks >= 200` terminaba el Goal mientras el episodio de agua seguía pendiente; `start/stop` reiniciaban el controlador y concedían presupuesto nuevo.
- **Corrección:** pausa de episodio que conserva presupuesto/cooldown/orillas intentadas; prioridades suspenden sin navegar; el Goal permanece activo mientras el guardia siga en agua y el episodio no esté agotado. Salir del agua reinicia naturalmente el episodio. Autoridad Brain/WALK_TARGET sin cambios.
- **Validación:** PENDIENTE. ChatGPT no ejecutó Gradle, tests, lint ni runtime. No declarar PASS.
- **Siguiente acción única:** Harness sincroniza de forma segura y valida exactamente `00450e3a42bf3d017260486673f3fe1c3f101ba0`: compileJava, compileTestJava, test, policyTest, lint estricto y diff-check. Si el gate pasa, runtime focalizado en mundo nuevo y desechable con piscina somera físicamente sostenible, verificando cuatro intentos, persistencia del episodio ante interrupción, no competencia de navegación, agotamiento sin quinto intento y reinicio al salir del agua. Detalles y restricciones en el informe.
- No tocar mundos originales ni RUN 5. No manipular posición, salud, Brain, WALK_TARGET, contadores ni presupuesto. No cambiar A2/C4 ni reglas físicas. Harness no modifica producción/tests versionados ni publica commits.
- El ahogamiento del RUN 5 no se considera resuelto por inferencia; medirlo separadamente.

---

# CHECKPOINT 27-nov-2026 — RESCATE DE GUARDIAS CON RECUPERACIÓN COMPARTIDA DE AGUA

> Este checkpoint sustituye RUN 013 de diagnóstico de colocación: RUN 013 NO se ejecutó. El nuevo enfoque está implementado y pendiente de Harness.

- **Rama:** `feature/autonomous-village`
- **Base de implementación inspeccionada:** `8b335d024b257bfbbe6bdcf87b67e84ce2e85e8e`
- **Último commit de código:** `965e60712b177ddccc01d1ad6e15efc4e556b251`
- **Informe técnico:** `docs/autonomous-village/2026-11-27-SHARED-WATER-ESCAPE-IMPLEMENTATION.md`
- **Cambio:** nuevo `WaterEscapeController` compartido; guardias buscan suelo entre -2 y +1 Y relativo a sus pies (rellano hasta +2) y lo usan desde el `VillagerGuardGoal` existente mediante `VillageManager.caminarHacia`/Brain WALK_TARGET. Zombies conservan el rango histórico -1..0 y reutilizan la misma búsqueda, impulso, umbrales y presupuesto manteniendo `NavExecutor` y su recuperación de rotura.
- **Validación:** pendiente. ChatGPT no ejecutó compile, tests, policyTest, lint ni runtime. La prueba nueva `WaterEscapeControllerTest` está añadida y registrada, no ejecutada.
- **Prioridades:** combate/equipamiento/marcha cancelan el escape de guardias. La recuperación de terreno sigue como fallback y no se intercala si ya está activa.
- **Seguridad:** búsqueda solo en chunks cargados; orilla seca, con soporte y AABB libre; el controlador de agua no coloca ni rompe bloques. Sin segundo goal MOVE, `Navigation.moveTo`, `NavExecutor` para guardias ni teletransporte.
- **A2/C4:** no se modifican criterios ni reglas. El refactor zombie conserva predicado, orden de búsqueda, radio y valores físicos originales; requiere regresión focalizada.
- **Siguiente acción única:** Harness valida el HEAD remoto que contiene el commit de código y el informe: compileJava, compileTestJava, test, policyTest, lint estricto y diff-check. Si STATIC PASS, escenario A en mundo NUEVO desechable + prueba focalizada de salida de agua de zombie. Capturar `[GuardWaterEscape]`, WALK_TARGET, posiciones y ticks. No ejecutar RUN 013 anterior, no tocar mundo original y no ampliar a campaña A2/C4.
- Harness no modifica producción/tests/docs ni publica commits. Preservar RUN 012 y todos sus artefactos.

---

# CHECKPOINT 27-nov-2026 — DIAGNÓSTICO DE RECHAZO DE COLOCACIÓN (ACTUAL)

> Este checkpoint supersede el handoff de diagnóstico previo. Se conserva íntegro el historial posterior.

- **Rama:** `feature/autonomous-village`
- **Último reporte Harness:** RUN 012, probado en `d643e5d7d5dbfd73218eb31fb81330874e9c2dda`.
- **Resultado RUN 012:** STATIC/COMPILE/TESTS/POLICY_TESTS/STRICT_LINT/DIFF_CHECK PASS; escenario A FAIL.
- **Evidencia confirmada:** Ximeno (`5b42b9cf-8e30-4c9f-ad16-2ad31491a2e5`) activa correctamente la recuperación; `brainMatches=true`, `naturalRouteReachable=false`. El planificador se invoca cuatro veces y rechaza dos ubicaciones de colocación (`invalidPlacements=2)); no coloca bloques ni se mueve. Los mundos originales permanecieron intactos.
- **Cambio de ChatGPT:** `0024196c0811f568a10b01af70bb8f275a90236d` añade diagnóstico por coordenada/estado para cada rechazo de colocación en `GuardTerrainRecovery`. Se registra place, dirección, rise/step, razón (`PROTECTED_POSITION`, `BLOCK_ENTITY`, `PLACEMENT_COLLISION`, `UNSUPPORTED_FLUID`, etc.), estado/fluido de place, head y upperBody, y colisión corporal.
- **Importante:** el cambio es estrictamente diagnóstico. Mantiene exactamente las reglas de aceptación/rechazo; no relaja protección, soporte, espacio corporal, fluidos, presupuesto ni navegación. No se ha identificado todavía la causa física de los dos rechazos.
- **A2/C4:** sin cambios.
- **Validación del nuevo commit:** pendiente. ChatGPT no ejecutó Gradle, tests, lint ni runtime.
- **Siguiente acción única:** Harness sincroniza de forma segura el HEAD remoto actual, verifica que contiene `0024196c0811f568a10b01af70bb8f275a90236d`, ejecuta compile/tests/policyTest, lint estricto y diff-check; solo si todo pasa, repite únicamente escenario A en una copia NUEVA y desechable del mundo. Capturar todas las líneas `[GuardTerrain] placement rejected` y el resumen del plan. No ejecutar B–F, Save/Reload ni negativos en esta ronda.
- **Informe:** `docs/autonomous-village/2026-11-27-GUARD-PLACEMENT-REJECTION-DIAGNOSTICS.md`.
- Preservar el mundo original, RUN 012 y todas las copias/logs anteriores. Harness no modifica producción/tests/docs, no crea commits ni hace push. Sin teletransporte ni manipulación de posición/Brain/tags.

---


# CHECKPOINT 27-nov-2026 — CORRECCIÓN DE DESTINO INVÁLIDO DE GUARDIAS

- **HEAD de implementación:** `73016ae093de18d1d9744d9bd8164ef35189ec2d` (dos commits productivos encima de `c6709eb5b2f864b1126b2e9deb5f2f346edcabfc)).
- **Informe:** `docs/autonomous-village/2026-11-27-GUARD-POST-FALLBACK-FIX.md`.
- **Evidencia causal:** Harness Run 008 confirmó que `puestoLibre()` caía al fallback `villager.blockPosition()` mientras Ximeno estaba en agua; el destino quedaba a 0.633 (< `REACH=3.0`), el goal paraba y `stuckTicks=0`. No había candidato cardinal seco, soportado y alcanzable.
- **Corrección publicada:** `sePuedeEstar()` rechaza fluidos en pies/cabeza; `puestoLibre()` devuelve `null` si no hay puesto seguro en vez de fingir llegada a la posición actual. Los métodos que propagan esa posibilidad son nullable. Si el puesto del corral no existe, se omite ese turno y se prueba la ronda normal.
- **No se modificaron:** `REACH`, navegación, soporte físico requerido, protección ni umbrales de `GuardTerrainRecovery`.
- **Validación:** ChatGPT revisó los diffs y los puntos de propagación null. Compile/tests/lint/runtime **NOT RUN**. No declarar PASS.
- **Siguiente acción única:** Harness debe sincronizar sin operaciones destructivas, validar exactamente `73016ae093de18d1d9744d9bd8164ef35189ec2d`, ejecutar compile/tests/policyTest/lint/diff-check y, si el gate estático pasa, probar el escenario automatizado en una copia NUEVA del mundo. Ver handoff y escenarios detallados en el informe.
- Preservar Run 008, copias previas y mundo original. Harness no modifica producción. Sin teletransporte, sin forzar recuperación y sin debilitar criterios.

---

# CHECKPOINT 27-nov-2026 — RECUPERACIÓN DE TERRENO PARA GUARDIAS

- **Implementación publicada:** `cd532f1d630f26c81e6acbcde91112390e157eb1` (serie de 7 commits sobre `9271e6706fe4e70dc61e06f70ebb3f76ea9f4399`).
- **HEAD remoto al redactar este checkpoint:** `5fa2d58e929adcc2eaa27734078d2b17868a87f5` (incluye el informe actualizado).
- Se añadió `GuardTerrainRecovery` y se integró en `VillagerGuardGoal`: tras 60 ticks sin progreso y con el Brain aún apuntando al destino, primero comprueba que no haya ruta natural alcanzable; busca un rellano seco y soportado hasta 2 bloques más alto; construye columnas escalonadas de adoquín con soporte real y presupuesto/cadencia acotados; cancela ante equipamiento/marcha y después solicita el rellano mediante `VillageManager.caminarHacia`.
- No toma la autoridad de navegación, no llama a `Navigation.moveTo`, no altera el destino estratégico y no interrumpe combate/equipamiento/marcha.
- **ESTADO: IMPLEMENTADO, NO VALIDADO.** ChatGPT no pudo ejecutar Gradle, lint ni runtime: CHRIS-PC está offline. No declarar PASS.
- Informe completo: `docs/autonomous-village/2026-11-27-GUARD-TERRAIN-RECOVERY.md`.
- **Siguiente acción única:** Harness debe sincronizar sin operaciones destructivas, verificar el SHA exacto de implementación `cd532f1d630f26c81e6acbcde91112390e157eb1` (el HEAD documental es descendiente), ejecutar compile/test/lint/diff-check y luego el escenario runtime de depresión de agua descrito en el informe.
- Criterios runtime: guardia atrapado en charco con suelo 2 bloques abajo; salida seca y soportada 2 bloques arriba; evidencia de bloques colocados, Brain WALK_TARGET, coordenadas y logs `[GuardTerrain]`; sin teletransporte. Ejecutar controles negativos de ruta natural, protección, lava/bloques especiales y prioridad de combate/equipamiento/marcha.
- No modificar A2/C4, sus umbrales, presupuestos, protección ni criterios de aceptación.

---

# ACTUALIZACIÓN 26-nov-2026 — CORRECCIÓN DEL BLOQUEO DE COMPILACIÓN DEL SPAWN

- Harness reportó FAIL en `f5c5fcad700e794022d34e25f72c636f54947561`: fragmento residual `ro, la aldea cae."), false);` en VillageManager.java:1911, con dos llaves duplicadas.
- Corregido directamente en producción. Commit: `3882b61a67739b72c43528112efbfdd8ff47ba72`.
- El diff correctivo es exclusivamente VillageManager.java (1 inserción, 4 eliminaciones). Se actualizó comentario obsoleto 65/69/73 a 68/70/73.
- Verificación GitHub del archivo: fragmento eliminado, bloque de mensaje completo, radio 68–73, spawn de un atacante por llamada y reintentos de oleada vacía conservados.
- Informe: `2026-11-26-RAID-SPAWN-COMPILE-FIX.md`.
- **No declarar compilación PASS:** CHRIS-PC aparece online, pero Desktop Commander indica 0% de llamadas remotas disponibles. No se ejecutaron Gradle, lint ni runtime después del fix.
- Próximo paso único: Harness ejecutar compileJava, compileTestJava, test, lint estricto y diff-check sobre el HEAD corregido exacto `3882b61a67739b72c43528112efbfdd8ff47ba72`. Solo si STATIC PASS, ejecutar asedio runtime y medición.

---

# ACTUALIZACIÓN 26-nov-2026 — SPAWN EXTERIOR Y OLEADA ESCALONADA

- El usuario aportó evidencia de ocho asediadores nacidos a radio 64,8 sobre la coronación; el primer waypoint exterior estaba a un bloque y NavExecutor lo consideraba alcanzado inmediatamente.
- Se cambió el anillo de spawn a `FENCE_RADIUS + 6 .. FENCE_RADIUS + 11` (68–73 con valla 62).
- Se reemplazó la creación en bucle de toda la oleada en un tick por estado transitorio `oleadaPendiente`: cada tick realiza una búsqueda de sitio y como máximo inserta un asediador. Conserva el tamaño total, brillo, libro mayor, reintentos de oleada vacía y cancelación sin recompensa.
- Commit de código: `aeb00a5a00c1a201c65d0b7311cafb4998631722`.
- Informe: `2026-11-26-RAID-SPAWN-STAGGERING.md`.
- No se modificó `VexSpawnProfile.java`, Harness ni datos locales.
- ChatGPT no ejecutó Gradle ni Minecraft runtime. Validación pendiente sobre SHA exacto `aeb00a5a00c1a201c65d0b7311cafb4998631722`, especialmente entrada física a través de la brecha.
- El guardado manual/pausa de 20,5 s se considera separado del coste de IA/spawn según el log compartido; este cambio no altera el guardado.

---

# ACTUALIZACIÓN 26-nov-2026 — BRECHA EN LA RUTA BREAK ACTIVA

- Usuario confirmó que Mana Pool ya se puede comprar; no reabrir ese incidente.
- Se encontró por qué el ensanche previo no actuaba: `ensancharBrecha` solo era invocado desde `BreakBlockGoal`, pero ese goal ya no está registrado. La ruta productiva es `NavExecutor` → callback BREAK → `romperNodoDeRuta`.
- Corregido en `76cbc148e3680ae0e8da6e35da72c9324e9c8fa1`: la rama de rotura del muro en `romperNodoDeRuta` ensancha tangencialmente después de abrir la primera columna, usando la dirección hacia la misión interior. Conserva el presupuesto, protección y validación de anillo.
- Informe: `2026-11-26-ACTIVE-BREACH-AND-PERFORMANCE.md`.
- **Pendiente runtime:** verificar que el asediador atraviese la brecha de dos columnas. No declarar A2 aceptado solo por compilación.
- **Rendimiento sin corregir todavía:** `2026-11-25-PERFORMANCE-SPIKES.md` midió picos ~2 s en login/generación, spawn de 8 asediadores en el mismo tick y guardado. El nacimiento escalonado quedó pendiente; este commit no lo modifica. Siguiente cambio de rendimiento debe medir y repartir el spawn sin reducir la oleada ni cambiar su contrato.
- ChatGPT no ejecutó Gradle ni runtime. Validar el SHA final posterior a esta actualización documental.

---

# FOOD TESTS — DE NO PERSISTIDOS A GATE PERMANENTE (25-nov-2026)

- `src/foodTest` estaba fuera de git aunque `build.gradle` ya lo usaba; `FoodIntegrationTest.pantryPhysical()`
  nunca se llamaba. Ahora es permanente y `test` depende de `foodTestSuite`.
- Al ejecutarlo destapó dos fallos: `DeferredHolder` sin enlazar en headless (`huevo_estrellado`) y
  retirada de despensa que destruía puntos (3 panes = 12 para pedir 10). Corregidos.
- **Evidencia:** `foodTestSuite` OK; gate completo 1m31s; skills 416, persistencia 553.
- **Informe:** `2026-11-25-FOOD-TESTS-PERMANENT.md`.

# SPAWN — PROBABILIDAD Y PODER SEPARADOS (25-nov-2026)

- `SpawnScaleProfile` ahora tiene **`maxSpawnDistance`** (probabilidad de spawn) y
  **`maxPowerDistance`** (atributos/XP) independientes; `normalizeSpawn`/`normalizePower`.
- Valores actuales: **3000 / 3000** en agresivo y vex (mismo balance; ajustables por separado).
- Tu cambio de `minDistance` **67→40** quedó commiteado aparte (`21fea398`).
- **Evidencia:** `VILLAGE_TERRAIN_POLICY_TEST: OK (28 aserciones)`; gate 1m26s.
- **Informe:** `2026-11-25-SPAWN-POWER-DISTANCE-SPLIT.md`.

# LOGS — LIMPIEZA A ESTADO/MEDICIÓN (25-nov-2026)

- INFO solo para transiciones/estado (aldea, asedio, oleada, campana, ocupación, caída, hambre,
  errores); DEBUG para `PARAR`, portones, huerta, camas, casas, `FARMER-GROW`, `TREE-CLAIM`,
  diagnósticos de asedio (`CADENA`, `JUMPUP`), `NAV`, `A2N`, `Sculk Sacrificio` y copias de minions.
- WARN/ERROR intactos. **Requiere reiniciar** para notarse.
- **Informe:** `2026-11-25-LOG-CLEANUP.md`; gate 1m28s.

# RENDIMIENTO — PICOS DE 2 s Y RUIDO DE LOG (25-nov-2026)

- Tres `Can't keep up` (~2 s) en **login/generación**, **nacimiento de 8 asediadores en un tick** y
  **guardado**; no hay bucle continuo.
- **Fix:** el leñador sin faena descansa 2 s y deja de escanear/loguear por tick; logs de leñador a
  DEBUG; la remesa de 64 de harina se reintenta cada 200 ticks, no cada tick.
- **Pendiente:** repartir la creación/navegación de la oleada en varios ticks si el pico de 8
  asediadores sigue molestando.
- **Informe:** `2026-11-25-PERFORMANCE-SPIKES.md`; gate 1m39s.

# LEÑADOR — PORTÓN Y HARINA DEL COMPOSTERO (25-nov-2026)

- **Árboles de fuera:** `pasoDeCamino` no conocía el muro y devolvía NO-STEP; el leñador reclamaba
  un árbol de fuera y lo soltaba. Ahora, si el árbol está fuera y él dentro, va primero al **portón**.
- **Abono:** `puntoConHarina` daba 0/0 en despensa/almacén; ahora, si no hay harina en contenedores,
  busca un **compostero lleno**, lo vacía y se lleva la harina. Si no hay composta, no inventa.
- **Harina inicial:** el almacén recibe **64 de harina de huesos** además de lo existente
  (`remesaInicialHarina`, bandera `HarinaInicialEntregada`); también en aldeas ya generadas.
- **Informe:** `2026-11-25-LUMBERJACK-GATE-AND-BONE-MEAL.md`; gate 1m41s.

# SPAWN — TIEMPO POR PERFIL Y DIAGNÓSTICO AGRESIVO (25-nov-2026)

- **Tiempo por perfil:** `SpawnScaleProfile` tiene `threatFullHours`; `AggressiveZombieSpawnProfile`
  y `VexSpawnProfile` usan **3 h** cada uno. `SpawnScaleProfile.threat(Level)` y
  `ThreatLevel.current(Level,double)` reemplazan el tiempo global en reglas/entidades.
- **El `13` no era tiempo:** es `minHardDistance` en `AggressiveZombieSpawnProfile`; el tiempo era
  `[threat] threatFullHours = 3.0`.
- **Zombis agresivos:** la regla **sí funciona**. Log: 01:04 a 28 bloques (0 %), 01:05 a 98 (1 %),
  01:12 a 358 (10 %), **01:14:11 spawn 3**. La curva 67→3000 hace que a media distancia la
  probabilidad sea baja; el intervalo es 20 s–3 min.
- **Informe:** `2026-11-25-PER-PROFILE-SPAWN-TIME.md`.

# ASEDIO — CAMPANA DESTRUIDA = ALDEA CONQUISTADA (25-nov-2026)

- **Diagnóstico:** guardado `Occupied [0,1]`, `Resolved [0,1]`, `Fallen []`. La campana estaba rota,
  pero la resolución solo miraba `waveCleared`/timeout y la declaraba salvada.
- **Fix:** `VillageSiegeBellPolicy`; asedio clásico y horda del mundo resuelven **caída inmediata** si
  `Occupied`. `reconciliarAldeasOcupadas` corrige partidas viejas (`Occupied && !Fallen` → caída).
- **Evidencia:** `VILLAGE_TERRAIN_POLICY_TEST: OK (25 aserciones)`; gate 1m30s; skills 416;
  persistencia 553. **Runtime pendiente de reinicio.**
- **Ojo:** la partida actual tiene `Occupied [0,1]`: al reiniciar, **ambas aldeas pasan a caídas**.
- **Informe:** `2026-11-25-SIEGE-BELL-VICTORY.md`.

# CAMPO DE FUERZA — SPAWN DE HOSTILES CERRADO (25-nov-2026)

- **Diagnóstico:** el guardado tiene `Resolved [0,1]`; el campo **sí estaba activo**. El fallo era
  `EntityJoinLevelEvent` con una **lista cerrada** de `MobSpawnType`; `VillageSiege` y tipos no
  listados se colaban. `Dorotea` murió en `1023,63,964`, dentro del radio 62.
- **Fix:** `VillageSpawnGuard` cancela **todo** hostil dentro salvo huevo/`/summon`/`MOB_SUMMONED`;
  los handlers registran `[SpawnGuard]`. Los hostiles **vanilla** se expulsan en el siguiente latido
  (los asediadores del mod conservan los 2 min de milicia).
- **Evidencia:** `VILLAGE_TERRAIN_POLICY_TEST: OK (22 aserciones)`; gate 1m36s; skills 416;
  persistencia 553. **Runtime pendiente de una noche de prueba.**
- **Informe:** `2026-11-25-VILLAGE-SPAWN-GUARD.md`.

# SKILLS SERVIDOR DEDICADO + PASIVOS (25-nov-2026)

- **Código `56454c63`:** `SkillDisplayInfo` ya no tiene getters `@OnlyIn(CLIENT)`, que en servidor
  dedicado lanzaban `NoSuchMethodError` al construir la capability/ejecutores. **Servidor dedicado:
  `SKILL_SERVER_HARNESS OK checks=25`.**
- **Árbol:** `applyClientTree` conserva `Minions`/`AttributeModifier` del servidor; el cliente solo
  aplica sus claves. **Skills 416 aserciones** (5 gasto, 6 asignación, 14 ejecutores, 3 sanitización).
- **Pasivos:** no se asignan a la barra (por diseño); se aplican solos o los ejecuta su activo padre;
  los de minion los aplica `MinionPassiveAttributes`. **No se tocó esa lógica.**
- **Skills activas de minion** (`WOLF_FROSTBITE`, `WOLF_ICE_ARMOR`, `WAR_BEAR`, `MOUNT_BEAR`): no
  asignables a teclas del jugador; siguen comprables y aplicándose a lobo/oso.
- **Brecha del zombie:** candidato `ensancharBrecha` (2 columnas) **sin commit**; falta runtime.
- **Informe:** `2026-11-25-SKILLS-SERVER-AUTHORITY-AND-PASSIVES.md`.
---
# ACTUALIZACIÓN 25-nov-2026 — FAIL-CLOSED EN PRERREQUISITOS DE SKILLS

- DeepSeek validó el SHA `47c2f72e20c54f223dfbd34a0ea193cd94d3de09`: compilación, tests (392), integración de skills (392 assertions), lint y diff-check PASS; no hubo runtime con jugador real.
- Defecto confirmado: `SkillPointSpendPayload.prerequisitesMet` podía considerar desbloqueado un padre cuyo máximo era 0/negativo, porque `parentLevel >= parentMaximum` resultaba verdadero.
- Corregido en `66f5964643128aafb2dd0a3b36719b63b39ed093`: para padres que representan skills, máximo ausente/no positivo o nivel negativo ahora rechaza el prerrequisito antes de evaluar progreso.
- Corregido también el reflejo visual en `SkillProgress` (commit `30020a4e37c0f52e38a4d8cd80c54d469d3957e8`): `isDone()` solo devuelve true con máximo positivo; porcentaje/texto no intentan representar máximos negativos como progreso válido.
- Las raíces visuales sin `SkillEnum` siguen desbloqueando sus primeros nodos, como antes; la validación fail-closed aplica a padres que sí representan una skill.
- **HEAD esperado para Harness:** `30020a4e37c0f52e38a4d8cd80c54d469d3957e8`.
- ChatGPT no ejecutó Gradle ni runtime. Validar primero compilación/tests/lint/diff en ese SHA exacto.
- Añadir pruebas explícitas: padre con máximo null/ausente, 0 y negativo debe rechazar; máximo positivo con padre sin progreso debe rechazar; padre con progreso positivo debe permitir; padre completado con máximo positivo debe permitir; raíces sin skill deben conservar comportamiento. Confirmar también UI `isDone=false` para máximo <=0.
- Repetir después la matriz dinámica 20/30/5, costes/tipos, nueva/existente, compra hasta máximo y rechazo del siguiente nivel, directexecution y save/reload descrita en `2026-11-25-SKILL-DATA-DRIVEN-RULES.md`.
- El reporte anterior no ejecutó jugador real, cliente modificado, consumo de recurso, ni save/reload; siguen PENDIENTES. Servidor dedicado solo llegó a `Done`, sin conexión de jugador. No declarar PASS global hasta cubrir esos escenarios.
- Harness no modifica producción. Preservar mundo/logs existentes; usar mundo de validación separado y documentar SHA, configuración JSON efectiva y evidencia de cada caso.

---

# ACTUALIZACIÓN 25-nov-2026 — FIX DE COMPILACIÓN POST-VALIDACIÓN

- DeepSeek detectó que `PlayerCapabilityForgeEventSubscriber` conservaba un import y un uso de `PlayerPassiveSkillPayload`, clase eliminada en el hardening anterior.
- Corregido en commit `eea975ca152d1068e95ba2e61c2122eed5bdee21`.
- No se restauró el payload: el evento de cambio de dimensión reaplica pasivos directamente en servidor mediante `PlayerSkillCapabilityInterface.triggerPassive(player, skill)`, manteniendo el filtro de pasivos no-minion y la validación existente de niveles/tipo.
- El evento retorna en cliente; la reaplicación de efectos queda server-side. Se conserva el traslado de minions al destino.
- No se ejecutaron pruebas por ChatGPT. La compilación y toda la matriz anterior están pendientes de repetición sobre el nuevo HEAD.
- HEAD esperado para la siguiente validación: `eea975ca152d1068e95ba2e61c2122eed5bdee21`.

---

# ACTUALIZACIÓN 25-nov-2026 — REGLAS DE SKILLS DINÁMICAS DESDE JSON

- Implementación publicada en `361aab948117ed62a5b24dbc6f09d6af4e21ec39` (HEAD de rama al cierre de esta actualización); pendiente de validación Harness/DeepSeek. No declarar PASS hasta recibir reporte sobre este SHA exacto.
- Los getters de máximos, costes y tipos de recurso ahora derivan sus mapas del árbol cargado desde `root_complete.json`, no de copias persistidas en el NBT del jugador. El NBT conserva progreso (niveles comprados); por tanto, cambiar `maxskilllevel` aplica a partidas nuevas y existentes sin borrar progreso.
- Los setters de máximo/coste/tipo se conservan por compatibilidad de interfaz, pero registran advertencia y no alteran reglas: la fuente autoritativa es el JSON.
- Se agregó `directexecution` a la definición Werewolf en `root_complete.json`. La regla declara trigger, recurso, umbral y requisito de transformación.
- `SkillServerPolicy` carga esa regla desde el recurso del mod y la evalúa server-side usando nivel, estado de transformación y maná obtenidos de capabilities del servidor. Si no hay regla, el recurso/trigger no se soporta o los datos no son válidos, rechaza.
- `DirectSkillExecutionPayload` usa exclusivamente `SkillServerPolicy`; el cliente solo propone el enum, nunca el estado ni el umbral. El decoder inválido se convierte en `EMPTY` y se rechaza.
- La clase `DirectSkillExecutionPolicy` queda como fachada de compatibilidad para pruebas/callers; ya no contiene el enum ni el umbral.
- Se mantiene la estructura de árbol/prerrequisitos en el builder común ya usado por la capability. Esta modificación separa la política de acciones directas del código de GUI; no se hizo una migración general de todas las clases SkillElement/GUI.
- Validación pendiente: compile/test/skillCapabilityTest/lint strict/diff check; comprobar nuevo mundo y mundo existente tras cambiar máximos/costes; matriz de reglas directexecution (sin regla, skill errónea, nivel 0, transformado/no transformado, maná >, = y < umbral); cliente modificado; servidor dedicado y save/reload.
- No se ejecutaron pruebas por ChatGPT.

---

# ACTUALIZACIÓN 25-nov-2026 — HARDENING DE SKILLS PUBLICADO, VALIDACIÓN PENDIENTE

- Código de seguridad publicado en `2224c77a359434b23a8929a58e66e4fe60a34930`.
- El árbol completo ya no acepta NBT C2S; compras, loadouts y rotación usan acciones tipadas.
- Pasivos ejecutados dentro de la compra validada; payload independiente retirado.
- Payload directo de transformación exige hombre lobo activo y maná agotado.
- **No hay PASS nuevo:** DeepSeek debe ejecutar build, tests, lint, UI cliente y servidor dedicado sobre el HEAD actual.
- Informe: `2026-11-25-SKILLS-SECURITY-HARDENING.md`.

---

# OBJETIVO CERRADO — SOAK FINAL PASS EN `43afe1e6` (24-nov-2026)

- **Soak final:** `soak-final-head-20261124-2200` → **`SOAK_PASS`**: 72k, **0 muertes**, 11/11,
  0 huérfanos, 0 inactivos permanentes, comida 66, guardado OK. `sin_puesto` máximo 1 transitorio
  (1 muestra, umbral 30).
- **F1–F4, L2 y L9 cerrados**; skills **392**; maná/stamina/auxiliar/minions/árbol/experiencia bajo
  autoridad del servidor; el soak ya estaba aceptado y estable en dos semillas con `bcf98f70`.
- **Límites declarados:** L5/L6 (arnés exacto), L7 (fastutil A/B), L8 (excluido por el usuario), cliente
  real de skills, y la decisión A1/ramas del dueño. No son defectos del código auditado.
- **Informe final:** `2026-11-24-AUTONOMOUS-OBJECTIVE-CLOSURE.md`.

- **Estabilidad multi-mundo CONFIRMADA:** el mismo SHA `bcf98f70` da **`SOAK_PASS`** en la semilla
  `3188…` (`soak-f4-confirm`: 0 muertes, 11/11, 0 inactivos permanentes, comida 108) y en la `7454…`
  (`soak-f4-stability`: 0 muertes, 11/11, 0 inactivos, comida 164).
- **F1/F2/F3/F4 cerrados**; el soak multi-día queda **aceptado y estable en dos semillas**.
- **L2 CERRADA (política):** `limpiarDuplicados` + 5 aserciones nuevas (ownership **59**). Con el
  titular no cargado se limpian las memorias duplicadas cargadas y **NO se libera el ticket** (es del
  ausente). El fixture runtime con titular descargado sigue declarado como limitación.
- **Skills runtime (2 avances):** (1) el humano con 0 de maná ya no se convierte en lobo
  (`WerewolfManaPolicy`: solo revierte `transformado && mana<=0 && tick%20==0`); (2) el payload directo
  ya no ejecuta cualquier skill: `DirectSkillExecutionPolicy` solo permite `TRANSFORM_WEREWOLF` con
  nivel >0. **Skills 384 aserciones** (antes 376). El cliente real (UI/HUD/doble `onKeyInput`) sigue
  pendiente: no hay arnés de cliente.
- **L9 CERRADA:** experiencia S→C; el árbol C2S se valida con `SkillTreeSpendPolicy` (mismo total o
  +1 con punto sin gastar), el servidor consume el punto y reenvía el estado autoritativo; el pasivo
  exige nivel >0. **Skills 392**.
- **Gates:** `test` 1m22s; persistencia 553, ownership 59, skills 392; lint/diff verdes.
- **Siguiente:** L7 (fastutil A/B), L8 (excluido), cliente real de skills y decisión de ramas/A1.
- Informe: `2026-11-24-L9-SKILL-TREE-VALIDATED.md`.

# SOAK ACEPTADO — F1/F2/F3 CERRADOS; PENDIENTES L2/L5–L8/SKILLS RUNTIME (2026-11-24)

- **SHA exacto:** `bfd5113b269ffa317c7e21d2acbf0c867e833a6b`. Run `soak-f3-outside-20261124-2030`:
  **`SOAK_PASS`**, 72.000 ticks, **0 muertes**, población 30, **11/11 desde la primera muestra**,
  0 duplicados / huérfanos / sin puesto / inactivos permanentes, comida 60, guardado OK.
- **F1 (hambre)**, **F2 (caída)** y **F3 (JOB_SITE fuera del muro)** **CERRADOS**.
- La causa de F3 era un **granjero** con el composter en `736,69,537`, **fuera de la muralla**; el
  POI era del oficio y por eso se aceptaba. `bfd5113b` invalida todo `JOB_SITE` fuera del muro y lo
  suelta; el granjero reclama una estación de dentro. `sin_puesto_bajo_max` 148–333 → **0**.
- **Gates:** `test` 4m11s; persistencia 553, ownership 54, skills 376; lint/diff verdes.
- **Siguiente:** repetir el 72k en otra semilla/mundo para estabilidad, y atacar **L2, L5–L8, skills
  runtime** (servidor con jugador, UI cliente, doble `onKeyInput`) y la decisión de ramas/A1.
- Informe: `2026-11-24-SOAK-ACCEPTANCE.md`.

# F1 Y F2 CERRADOS; F3 (PUESTO DE FLETCHER) INTERMITENTE (2026-11-24)

- **Código:** `7e2b4293`. F1 (hambre) con ración al rendirse y a hambre crítica; F2 (caída) con
  `VillageFallPolicy` (miembros del pueblo sin daño por caída **fuera de asedio**).
- **Resultado 72k (`soak-f3-periodic`, `68741d29`):** **0 muertes totales**, población 30, comida 100,
  **11/11 al final**, 0 duplicados, 0 inactivos permanentes, guardado OK. El único fallo es **F3**: 1
  fletcher sin POI durante **241 muestras iniciales** (148–333 según run) y 1 huérfano transitorio; el
  12k de la misma semilla pasa limpio.
- **F3:** el re-registro/reemplazo del POI (`743b81db`/`68741d29`) deja el final en 11/11 y reduce el
  hueco, pero **no lo cierra**. Siguiente: 72k `-Diag` para capturar `SOAK_POI_INVALID` (UUID,
  profesión, `JOB_SITE`, POI, bloque) y decidir si es un adulto nuevo con oficio sin estación o el
  fletcher; luego 11/11 desde la primera muestra.
- **Gates:** `test` 3m11s; persistencia 553, ownership 54, skills 376; lint/diff verdes.
- Informes: `2026-11-24-F2-FALL-PROTECTION.md` y `2026-11-24-F3-JOB-SITE-POI.md`.

# F1 CERRADO (HAMBRE); F2 CAÍDA ABIERTA (2026-11-24)

- **Código:** `fa6a63f4`. Al rendirse `VillagerTavernGoal` (`stuckTicks >= STUCK_LIMIT`), si hay comida
  y el aldeano tiene hambre, se le da una **ración real en el sitio** (`comer(level,false)`): saca 1
  punto de la despensa, marca comida y reduce 25, sujeto al `tieneHambre` de 3 min. Es la promesa que
  ya estaba escrita en el comentario de la clase.
- **Resultado 72k (mismo mundo):** `soak-f1-fallback` → **1 muerte, 0 de hambre**; población 29,
  comida 88, 11/11, 0 duplicados/huérfanos/sin puesto/inactivos, guardado OK, 45 raciones de rendición.
  Antes: 8 muertes (7 hambre). **F1 (hambre) CERRADO.**
- **F2 abierta:** la única baja es una **caída** (`Zacarias, Volviendo al pueblo hit the ground too
  hard`, `729,64,542`). El soak global sigue `SOAK_PASS_CON_BAJAS`, **NO ACEPTADO**; siguiente
  objetivo: daño por caída/terreno en la vuelta al pueblo.
- **Gates:** `test` 1m13s; persistencia 553, ownership 54, skills 376; lint/diff verdes.
- Informe: `2026-11-24-F1-CLOSURE-FALLBACK-RATION.md`.

# F1 ABIERTO — DESPENSA 256 + MESA POR ALDEANO; QUEDA EL ACCESO A LA TABERNA (2026-11-24)

- **Código actual:** `80c0e76e`. Tres correcciones acumuladas: ración diaria que reduce hambre, desatasco
  por tick del goal de taberna, **remesa inicial 64 panes = 256 puntos** (antes 20, la aceptación C1 usaba
  256) y **mesa por aldeano** (antes `usandoDespensa=true` mandaba a los 16 al mismo punto de apoyo).
- **Resultados 72k:** `soak-f1-stable` (mundo nuevo, 20 puntos) → **29 muertes**, comida 0;
  `soak-f1-remesa` (256) → **16 muertes**, comida 160–284 (ya no es hambre de despensa);
  `soak-f1-table` (256 + mesa) → **9 muertes**, población 21, comida 124–284;
  `soak-f1-table-diag` (misma semilla, `-Diag`) → **13 muertes**, comida 56, cobertura final 11/11;
  `soak-f1-waypoint` (oeste+sur) → **10**; **`soak-f1-west` (solo oeste) → 8 muertes**, población 22,
  comida 164, 11/11 final, 0 ausentes; `soak-f1-plaza` (tramo de plaza) → **30 muertes, población 0**,
  comida 292 (regresión, **revertida** en `af711875`). Las bajas siguen `Yendo a la taberna` en
  `709-728,63,541-578` (más una caída).
- **Waypoint de plaza DESCARTADO:** mandó a los aldeanos al oeste `599,63,519`/centro y mató a 30 con
  la despensa llena; el 12k no lo vio. No se reintroduce.
- **Causa raíz capturada:** las mesas (`dark_oak_fence` + `oak_pressure_plate`) dan
  `ruta=6 nodos … alcanza=NO`; la entrada exterior oeste mejora 13→8, pero el **terreno/ruta del
  este/sureste** sigue atascando. **No es hambre de despensa ni destino único: es ruta/terreno.** No se
  tapa con alimentación a distancia.
- **Conclusión:** la comida y la congregación están corregidas; **el acceso/ruta a la taberna sigue
  matando**. F1 **no cerrado**, soak **NO ACEPTADO**. Informes:
  `2026-11-24-F1-FOOD-COLLAPSE-AND-INITIAL-STOCK.md` y
  `2026-11-24-F1-TAVERN-TABLE-DESTINATION.md`.
- **Siguiente:** 72k `-Seed 3188456493687723571 -Diag` (en curso `soak-f1-table-diag-20261124-1545`)
  para capturar nodo/bloque del choke; corregir puerta/tramo. No relajar hambre.
- **Gates:** `test` 4m17s, lint, diff-check verdes; persistencia 553, ownership 54, skills 376.

# F1 PARCIAL — RACIÓN Y DESATASCO DE TABERNA; QUEDA EL CHOKE DE `630,63,530` (2026-11-24)

- **Código probado:** `0e57b569`. Dos correcciones: `repartirRaciones` ahora ordena por más tiempo sin
  comer, reparte solo lo que saca y **reduce hambre 25 por punto** (antes marcaba `ultimaComida` sin
  bajar el hambre); `VillagerTavernGoal.tick` llama a `desatascarSiEstaEncajado` **cada tick**.
- **Resultado:** 72k `soak-f1-final-20261124-1245` → `SOAK_PASS_CON_BAJAS`: **5 → 1 muerte**, población
  15, cobertura 10/11, comida 4–80 (final 20), 0 duplicados/huérfanos/inactivos, guardado OK. La única
  baja, **Zenobia (Granjero)**, murió en `630,63,530` con `VillagerTavernGoal` y
  `nav=[35 nodos, anda=true, llega=false]`: **el mismo choke**. 12k sí dio 0 bajas (food 20→124).
- **F1 NO cerrado:** el hambre y el desatasco están corregidos, pero el **acceso a la taberna** en ese
  punto sigue matando. No se declara el soak aceptado. Informe:
  `2026-11-24-F1-HUNGER-TAVERN-FIX.md`.
- **Siguiente objetivo:** ruta/acceso a la taberna (destino, puerta, tramo, `primerTramoDelPorton`/
  `VillageErrands`) y repetir 72k con **0 muertes por hambre**. No tocar balance para ocultar el choke.
- **Gates:** `test` + `compileJava -Pa2nDiagnostics=true` verdes (2m09s), lint OK, `git diff --check` 0;
  persistencia 553, ownership 54, skills 376.

# SOAK MULTI-DÍA — HERRAMIENTA Y HALLAZGOS; NO ACEPTADO (2026-11-24)

- **Herramienta:** `tools/soak/SoakHarness.java` + `lanzar-soak.ps1` (opt-in `-PsoakHarness=true`,
  excluye `debug/**`). Genera aldea propia, mantenimiento real cada 200 ticks, sprint, muestreo de
  población/cobertura/duplicados/huérfanos/inactividad/comida/leña/hierro y muertes por evento.
- **Fix real encontrado:** el ganadero se asfixiaba en una valla mientras `Recogiendo el corral`
  (`soak-diag-20261124-1150`, Zacarías en 708,55,533). `VillagerAnimalFarmGoal.tick` ahora llama a
  `desatascarSiEstaEncajado` **cada tick** (mismo patrón que leñador/granjero/recolector/clérigo).
  Código probado `552e9b57`; 12k y 72k posteriores no reprodujeron la asfixia. Informe:
  `2026-11-24-ANIMAL-FARM-SUFFOCATION-FIX.md`.
- **Run oficial 72k** `soak-final-20261124-1120` (`552e9b57`): `SOAK_PASS_CON_BAJAS`, 16→11 población,
  **5 muertes por hambre**, 4 ausentes, cobertura 8/11, **0 duplicados, 0 huérfanos, 0 inactivos
  permanentes**, comida 6–77 (final 19), guardado OK, sin excepciones. Detalle:
  `2026-11-24-SOAK-MULTIDAY-CAMPAIGN.md`.
- **NO ACEPTADO:** el contrato de estabilidad (asignaciones) pasa; **la sostenibilidad alimentaria
  falla** (5 muertes en 3 días). Las trazas muestran a los cinco **yendo a la taberna** (4 atascados en
  `630,63,530`, uno dentro de una puerta en `628,66,529`): no es solo cantidad de comida. Causas
  candidatas: ruta/puerta de la taberna, `repartirRaciones` que marca comida pero no reduce el hambre,
  puerta de 1 h del goal frente a +1 de hambre/10 s, y solo 4 camas para 16. **Siguiente objetivo:
  economía/hambre a 16 bocas** y repetir 72k con **0 muertes por hambre**.
- **Límite del arnés:** sin jugador no se ejecuta `VillageManager.manageNearby` (reposición); una baja
  deja la cobertura por debajo de 11/11. C4 cubre 12/12 y 11/11.

# L4 RESUELTO — LA POSICIÓN DEL DUEÑO SE REFRESCA MIENTRAS ESTÁ CARGADO (2026-11-24)

- **Fallo corregido:** `cargarDueniosDePuestos` ignoraba a los dueños cargados, así que `OwnerPos` solo
  se actualizaba al reclamar (o al reconciliar un `JOB_SITE`). Un dueño cargado sin `JOB_SITE` conservaba
  una posición vieja y, al descargarse, la carga podía buscarle donde ya no estaba.
- **Código probado:** `e335d867`. Si el dueño está cargado, vivo y no removido, se llama a
  `claimJobSite(clave, dueño, v.blockPosition())`: mismo titular, `OwnerPos` refrescada, `dirty` solo si
  cambió. Si no está cargado, se mantiene la carga por `OwnerPos`.
- **Pruebas:** persistencia **553** (544+9: refresco, dueño intacto, intento ajeno no pisa, NBT); ownership
  54; skills 376; `test` + `compileJava -Pa2nDiagnostics=true` verdes; lint OK; `git diff --check` 0.
  Informe: `2026-11-24-L4-JOB-SITE-OWNER-POSITION-REFRESH.md`.
- **Límite:** sin corrida runtime de alejamiento/descarga; el refresco ocurre en el latido de aldea (10 s),
  no cada tick.
- **Siguientes:** L2 (limitación de medición, no defecto seguro), soak multi-día, servidor dedicado/UI de
  skills, decisión de ramas/A1.

# L3 RESUELTO — EL LIBRO RECUPERA SU PUESTO AUNQUE OTRO CARGADO LO OCUPE (2026-11-24)

- **Fallo corregido:** `restaurarDueniosDelLibro` se rendía ante `yaDeOtro`: si B (cargado) tenía el
  `JOB_SITE` del POI, A (dueño del libro) no recuperaba su estación hasta que B la soltara, y
  `reconciliarPuestosDuplicados` no actuaba porque solo A/B con el **mismo** JOB cuentan como duplicado.
- **Código probado:** `e9afbdfc`. `VillageJobSiteReconciliationPolicy.Restauracion`/`PlanRestauracion`
  (decisión pura) + `restaurarDueniosDelLibro` limpia las memorias ajenas y **después** devuelve el
  puesto al titular; no suelta tickets (pertenecen al puesto).
- **Pruebas:** `VILLAGE_JOB_SITE_OWNERSHIP_POLICY_TEST` **54** (39+15: restaura, limpia ajenos sin
  duplicados/ordenados, no limpia al titular, 6 negativos, idempotencia); persistencia 544; skills 376;
  `test` + `compileJava -Pa2nDiagnostics=true` verdes; lint OK; `git diff --check` 0. Informe:
  `2026-11-24-L3-JOB-SITE-RESTORE-OWNER.md`.
- **Límite:** sin fixture runtime de dos aldeanos reales; C4/POI no reejecutados. Si el libro estuviera
  obsoleto, manda el libro (I393).
- **Siguientes:** L2/L4, soak multi-día, servidor dedicado/UI de skills, decisión de ramas/A1.

# P1 RESUELTO — SKILLS: ÁRBOL SIN CLIENTE Y PRIMER GATE (2026-11-24)

- **Fallo estructural corregido:** `PlayerSkillCapabilityImplementation` (común) construía
  `ClientSkillBuilderFromJson`, que llamaba a `Minecraft.getInstance().getResourceManager()`. En un
  servidor dedicado con jugador podía lanzar `NoClassDefFoundError`/NPE. Ahora el árbol se lee del
  **classpath** del mod (`/assets/devilrpg/skills/root_complete.json`), sin `Minecraft`; los iconos se
  resuelven contra `BuiltInRegistries.ITEM` (antes `DeferredHolder.get()`, que revienta sin mod cargado).
- **Código probado:** `0a9f8670`. Nuevo `src/skillTest` + tarea `skillCapabilityTest` dentro de `test`:
  **376 aserciones** (33/33 skills con coste/display, 36 nodos, 3 raíces, 6 `PowerEnum`, 3 loadouts,
  mapas NBT completos, partida vieja sin `SOULVINE` que la recibe sin pisar `CHARGE=7`, iconos).
- **Gates:** `test` + `compileJava -Pa2nDiagnostics=true -Pa2nProbeOnly=true` verdes (1m38s); lint
  estricto OK; `git diff --cached --check` 0. Informe:
  `2026-11-24-P1-SKILLS-SERVER-SAFE-TREE-AND-TESTS.md`.
- **Límites:** **no** hay corrida de servidor dedicado con jugador ni UI de cliente reejecutada; el
  resource pack ya no puede sobrescribir el árbol; la doble ejecución cliente/servidor sigue sin revisar.
- **Siguientes:** (P2) L3/L2 del libro de puestos; (P3) soak multi-día; decisión de ramas/A1 del dueño.

# L1 RESUELTO — LIBRO DE PUESTOS AL DESAPARECER EL TITULAR (2026-11-24)

- **Auditoría de pendientes:** `2026-11-24-PENDING-AUDIT.md` (`2b32ba08`). Skills 33/33 implementadas
  pero **0 tests** y con dependencia de cliente en código común; navegación A2/NAV aceptadas; único
  criterio del Master Plan sin ejecutar: **soak multi-día**.
- **Fallo L1 corregido:** el libro `VillageSavedData.JobSiteOwners` no se limpiaba al **morir** o
  **convertirse** el titular, así que la estación quedaba libre en `PoiManager` pero reservada para
  siempre (`claimJobSite` rechazaba al reemplazo).
- **Código probado:** `7db821ea` (docs después). Hook en `VillageAgentRegistry.onDeath` y
  `onConversion`; política pura `puestosDelTitular`; `releaseJobSitesOwnedBy`; log en `VillageManager`.
  **No** se limpia en descarga de chunk ni se fuerza `release` (muerte: vanilla; conversión:
  `soltarTicketsPerdidos`).
- **Pruebas:** `VILLAGE_PERSISTENCE_INTEGRATION_TEST` **544** (525+19), `VILLAGE_JOB_SITE_OWNERSHIP_POLICY_TEST`
  **39** (32+7); `test` + `compileJava -Pa2nDiagnostics=true -Pa2nProbeOnly=true` verdes; lint estricto OK;
  `git diff --check` 0. Informe: `2026-11-24-L1-JOB-SITE-LEDGER-DEATH-CLEANUP.md`.
- **Límite:** el disparador de muerte/conversión está verificado por compilación/revisión, **no** con una
  corrida runtime de un aldeano muriendo; C4/POI no se reejecutaron (no matan aldeanos).
- **Siguientes objetivos independientes:** (P1) skills sin tests + dependencia de cliente; (P2) L3/L2;
  (P3) soak multi-día; decisión de ramas/A1 del dueño.

# CAMPAÑA — CIERRE TÉCNICO 23/24-NOV-2026: C4 11/11, POI REAL, NAV 21/21 (2026-11-24)

- **Checkpoint/protocolo:** `2026-11-24-CONTINUITY-CHECKPOINT.md`.
- **Código probado:** `1016a7cf` (docs-only después). Informe completo:
  `2026-11-24-TECHNICAL-CLOSURE-CAMPAIGN.md`.
- **C4:** `c4n-20261124-0250` → `C4N_PASS` 3/3, `trabajoTicks=2400`, `-ExigirCobertura`; 12/12 profesionales,
  4/4 fundadores, **cobertura 11/11** (NITWIT sin estación), 0 duplicados/huérfanos, guardias/máscara/equipo,
  save/reload. `ownership_demostrado=false`, `cobertura_demostrada=true` (C4 no prueba el ticket).
- **JOB_SITE:** causa principal = cerebro generado con `NONE` sin `refreshBrain`; `ValidateNearbyPoi` borraba el
  JOB_SITE cerca de la estación. Además: gracia 1200 > ventana C4 600, `POTENTIAL` vanilla, conteo por profesión,
  guardias contados como dueños. Fix: refreshBrain, reconciliación, libro persistido de dueños
  (`VillageSavedData.JobSiteOwners`) y restauración sin `release`+`take`.
- **F1 (`fixture_duplicado_ticket_cogido`):** el fixture forzaba el libro a A; el dueño real/persistido era B y
  producción lo conservaba correctamente. Se corrigió el arnés (keeper = dueño del libro; NO_MEDIDO si no está
  cargado) y se añadió filtro circular de valla también en producción. `poi-final-20261124-0305` PASS 4/4.
- **POI:** `poi-final-20261124-0305` → `POI_PASS` 4/4 (ServerLevel/PoiManager, digest vivo==disco, tardío,
  F1/F2/F3, **F4 dos POTENTIAL/1 ticket sin fantasma**, parcial `MEDIDO_OK` con 6 aldeanos/0 liberaciones ajenas).
- **NAV:** `nav-final-20261124-0255` → `NAV_PASS` 21/21; 86 búsquedas, 75 completadas, 2.044 expansiones,
  431 ms de planner, 3 presupuestos artificiales, 1 reanudada. Fixes reales: BUILD_FEET_NUDGE y
  `terrainChanged` rearm; escenarios/geometría/preflight/C10 corregidos sin relajar seguridad.
- **Rendimiento:** `build/av/perf-final/`; validación de colisiones domina; fastutil A/B 750 rutas idénticas,
  **sin ganancia runtime declarada** (LOCAL no usa esa estructura).
- **Gates:** `test` (village 525, ownership 32, build 39, nav contract 253, POI 15), `policyTest`,
  `navScenarioContractTest`, `compileJava -Pa2nDiagnostics=true -Pa2nProbeOnly=true`, `lint_aldea --strict`,
  `git diff --check` verdes.
- **Deudas explícitas:** A2 no reejecutado; mundos históricos sin libro pueden bloquear una estación hasta cargar
  al dueño; POI no mide horas/jugador; navegación de una entidad; `reanudados` de C4 es señal débil.

# CAMPAÑA — INCREMENTO 3 COMPLETADO: C4 RUNTIME, NBT REAL, MÉTRICAS Y HERRAMIENTAS (2026-11-23)

- **A · C4 runtime PASS (final, con el arnés enriquecido):** dos campañas consecutivas con mundos nuevos,
  `c4n-20261123-1550` (SHA `69d7e55a`) y `c4n-20261123-1602` (SHA `5c427842`, docs-only sobre el mismo código).
  Ambas: `C4N_PASS prepare=PASS reload1=PASS reload2=PASS`, 3 fases con `roster_invariantes_ok=true`,
  `guardado_ok=true` y `fase_ok=true`; 12/12 profesionales, 4 fundadores (máscara `0b1111`, 4/4 con goal, armadura
  4/4), 0 pérdidas, 0 duplicados, 0 huérfanos; `JOB_SITE` 1→3→3 y 2→3→3, **3/3 estables** en reload2 (0
  cambiados/perdidos; 0 duplicados/huérfanos al cargar). Evidencia previa aceptada: `c4n-20261123-024`
  (SHA `1abab57d`). Informe: `2026-11-23-INCREMENT-3-RUNTIME-PERSISTENCE-INSTRUMENTATION.md`.
- **B · NBT/save-reload DONE:** `VillagePersistenceIntegrationTest` (**484 aserciones**, gate `test`): `CompoundTag`,
  `VillageSavedData.save/load`, `NbtIo` a fichero, `Villager` real + `EntityType.create` + `Brain/JOB_SITE`, dos
  ciclos, carga parcial, corrupción y reconciliación. Defecto real corregido: `VillageSavedData.readBlueprint`
  descarta planos corruptos (antes lanzaba al cargar/recorrer). Limitación: `StubLevel` sin `PoiManager`/`ServerLevel`.
- **D · Instrumentación DONE:** `NavPlannerMetrics` (flag `devilrpg.nav.metrics` OFF por defecto), `NavPlanner`
  instrumentado sin tocar `NavGraphSearch`; `NavPlannerMetricsTest` (68) y `NavSearchBaselineTest` (119, 5 escenarios
  deterministas + 4 entidades + ON/OFF idéntico). `-PnavMetrics=true` disponible; C4 vuelca `metrics-<fase>.txt` si
  se habilita. La navegación real en runtime sigue sin medirse (A2 cerrado).
- **E · Herramientas DONE:** arnés C4 con `AL_CARGAR`, `jobsite-<fase>.txt`, comparación de propiedad, guardias,
  `esperado/observado/invariantes/causa_conocida/causa_desconocida`, `guardado_ok` y `done` tras el guardado;
  `tools/av/{diagnose,collect,nav-baseline}.ps1` + `LEEME.md`. `GuardHarness` evaluado y **no portado**.
- **F · Documentación DONE:** este checkpoint, `TEST-MATRIX.md`, invariantes I387–I391 y el informe del incremento.
- **Gates:** `compileJava`, `compileTestJava`, `test` (incluye `policyTest` 74 clases y `villagePersistenceTest`
  484), `navBaselineTest` (119), `compileJava -Pa2nDiagnostics=true`, `lint_aldea.py --strict`, `git diff --check` —
  todos verdes. Campañas finales `c4n-20261123-1550` y `c4n-20261123-1602` PASS; el `SHA` de código probado es
  `69d7e55a`.
- **Limitaciones declaradas:** `JOB_SITE` solo en 3/12 aldeanos (no se exige cobertura); `reanudados` es señal débil;
  D no mide navegación real; B no prueba `PoiManager`. Campaña **COMPLETA** para los objetivos ejecutables.

# HISTÓRICO — INCREMENTO 3: REVALIDACIÓN C4 CON CENSO OBLIGATORIO (2026-11-23)

- **Objetivo A cumplido (primera campaña):** `c4n-20261123-024` (SHA `1abab57d`) — PREPARE, RELOAD1 y RELOAD2
  **PASS** con `roster_invariantes_ok=true` obligatorio. 12/12 puestos, 4 fundadores, 0 duplicados, 0 pérdidas,
  identidades/profesiones/goals/reanudación correctos. Esta campaña usó el arnés anterior; la campaña final
  `c4n-20261123-1550` valida el arnés enriquecido.

# CAMPAÑA DE EVOLUCIÓN — INCREMENTO 2: MATRIZ DE NAVEGACIÓN Y CENSO OBLIGATORIO (2026-11-23)

- `NavTerrainMatrixTest` (policyTest, ~40 aserciones): STEP_UP, DROP, DROP+overshoot, BREAK+BUILD (fases del escalón), presupuestos del túnel; escenarios RUNTIME documentados.
- El arnés C4 ahora **falla** si `VillageRosterInvariants` no se cumple (antes solo lo registraba).
- Gates verdes. Pendiente: revalidación C4 con el censo obligatorio (runtime), prueba NBT de save/reload, instrumentación de rendimiento y herramientas.

# CAMPAÑA DE EVOLUCIÓN — INCREMENTO 1 VALIDADO; CAMPAÑA ABIERTA (2026-11-23)

- Informe: `docs/autonomous-village/2026-11-23-AUTONOMOUS-VILLAGE-EVOLUTION-CAMPAIGN.md`.
- Entregado: `VillageRosterInvariants` (puro: 12 puestos, 4 fundadores, un dueño por puesto, cupos, UUID únicos) + `VillageRosterInvariantsTest` (11 aserciones) + integración informativa en el arnés C4 (`ROSTER_INVARIANTS` en `phase-*.json`); `VillageJobSiteOwnershipPolicyTest` ampliado a 13 (idempotencia, no destrucción, dos ciclos).
- Gates: compileJava, compileTestJava, test, policyTest, lint, diff-check — verdes.
- A2/C4 intactos: verificador de solo lectura, sin cambios en navegación/persistencia.
- Pendientes ejecutables: matriz de navegación (C), medición de rendimiento (D), GuardHarness/métricas (E), integración NBT de save/reload (B) y revalidación de invariantes en campaña C4. La campaña NO se declara completa.

# A1 — AUDITORÍA FORENSE DE LOS 6 COMMITS DE `migration-neoforge-1.21.1` (2026-11-23)

- Informe: `docs/autonomous-village/2026-11-23-A1-SIX-COMMITS-FORENSIC-AUDIT.md`.
- **Recomendación: NO incorporar ninguno de los seis commits.** A1 (4 guardias de fundación armados, adicionales, sin tocar los 12 puestos) **ya está implementado y validado en AV** (`spawnGuardiasFundadores`, `guardiasFundadoras` persistente, `esGuardiaFundadora`, `equiparDesdeAlmacen`; A2 midió 4/4 fundadores equipados; C4 midió 12/12 puestos con 16 aldeanos).
- Los commits de la otra rama son una implementación paralela anterior con **nombres y persistencia distintos** (`GuardiaDeFundacion`/`Set` vs `GuardiaFundadora`/máscara): portarlos crearía un doble mecanismo de fundación (riesgo C4). Todos conflictúan textualmente con AV (`git merge-tree`).
- A2 y C4 permanecen **ACCEPTED**; no se ha modificado código, tests ni evidencia.

# AUDITORÍA DE CONSOLIDACIÓN — A2 Y C4 ACEPTADOS; SIGUIENTE ETAPA PENDIENTE DE DECISIÓN (2026-11-23)

- **Informe:** `docs/autonomous-village/2026-11-23-AUTONOMOUS-VILLAGE-CONSOLIDATION-AUDIT.md` (auditoría completa: Git, ramas, NeoForge, navegación §K/§L, persistencia, reconciliación, muro, Full12K, contrato de finalización y hoja de ruta).
- **A2:** CLOSED — ACCEPTED (3 corridas, 8/8 estricto, C4 integrado PASS).
- **C4 standalone / Save-ReLoad:** PASS — ACCEPTED (3 campañas consecutivas; 12/12, 0 duplicados, 0 pérdidas).
- **Git:** `feature/autonomous-village` en `d27bd6c7`, **33 commits por delante** de origin, merge-base `fea54ef7`, árbol limpio salvo untracked preservados.
- **NeoForge:** AV ya es NeoForge 1.21.1 (moddev 2.0.146 / 21.1.249). `migration-neoforge-1.21.1` comparte base `c2fb3699` y aporta **6 commits exclusivos de A1** (guardias de fundación) **no portados** a AV. Decisión de integración pendiente del dueño; recomendación: AV autoritativa + port selectivo revisado.
- **Defectos abiertos demostrados:** ninguno. Quedan limitaciones conocidas, deuda técnica (ruta vanilla de POI, cobertura de tests de persistencia, §L) y una decisión de ramas (§K.1).
- **Full12K:** sin definición independiente; equivale a las corridas de 12000 ticks ya aceptadas.
- **Muro (`5ad02088`):** se conserva; cumple banda 60,5–65, cadencia y alcance, sin tocar protección/lease/soporte/AABB/headroom.
- **Siguiente:** el dueño debe decidir (1) estrategia de ramas, (2) si A1 se porta a AV, (3) aprobar el contrato de finalización. No se inicia implementación hasta esa decisión.

# C4 STANDALONE + SAVE/RELOAD — PASS (2026-11-23)

- **Aceptación: 3 campañas completas consecutivas PASS** (`c4n-20261123-021`, `-022`, `-023`), cada una con PREPARE + RELOAD1 + RELOAD2 en PASS, 12/12 presentes, 0 pérdidas, 12/12 profesiones/goals/reanudados, **0 duplicados de job site**, actividad efectiva y guardado/cierre/reapertura verificados.
- SHA de aceptación: `0ab01d0da7807cffa638661bfb3e1b6e0ac60686`; producción: `ff48e257` sobre `2fb687ab`, `41e58087`, `09255bfd`.
- Causa raíz demostrada (015/016/017): al cargar, el reparto veía los POI persistidos como «cogidos SIN dueño» (memorias aún no cargadas) y **liberaba sus tickets**; además la aldea repoblaba antes de cargar y los goals de minero/herrero liberaban tickets ajenos. Correcciones: un-puesto-un-dueño + reconciliación (`09255bfd`), ventana de gracia de repoblado (`41e58087`), comprobación de propiedad a escala de aldea en los goals (`2fb687ab`), reparto aplazado durante la carga (`ff48e257`).
- Instrumentación: censo solo con entidades+chunks cargados (`CARGA_COMPLETA tick=5`), tabla por tick antes/después de mantenimiento; las memorias `JOB_SITE` llegan **vacías** al cargar (el duplicado no es persistido, se crea después). El arnés ahora espera la carga completa antes de cualquier mantenimiento (corrige el escenario de `020`).
- Tests: `VillageJobSiteOwnershipPolicyTest` (9) y `VillagePopulationLoadPolicyTest` (7); gates: compileJava, compileTestJava, test, policyTest, lint, diff-check — todos PASS.
- Informe: `docs/autonomous-village/2026-11-22-C4-STANDALONE-SAVE-RELOAD-ACCEPTANCE.md`.
- A2 sin regresión requerida (cambios de población/puestos, no de navegación).

# C4 STANDALONE / SAVE-RELOAD — EN CURSO (2026-11-23)

- Arnés `tools/c4n/C4StandaloneHarness.java` + lanzador `tools/c4n/lanzar-c4n.ps1` (untracked): fases prepare/reload1/reload2 sobre el MISMO mundo desechable, con censo 12/12, identidades, goals, reanudación, job sites y actividad.
- **Causa raíz del duplicado (demostrada en `c4n-20261123-015` y `-017`)**: al cargar, el reparto veía los POI de los trabajadores persistidos como «cogidos SIN dueño» (sus memorias JOB_SITE aún no estaban cargadas), **liberaba sus tickets** y otro aldeano los reclamaba → dos memorias sobre el mismo POI. En `015` además la aldea repobló antes de cargar (trabajador nuevo + pérdida de uno esperado).
- **Correcciones commiteadas**: `09255bfd` (política un puesto/un dueño + reconciliación), `41e58087` (ventana de gracia de carga: no repoblar), `2fb687ab` (los goals del minero/herrero no liberan tickets ajenos; comprobación a escala de aldea), `ff48e257` (aplazar el reparto completo 1200 ticks desde el arranque).
- **Tests**: `VillageJobSiteOwnershipPolicyTest` (9), `VillagePopulationLoadPolicyTest` (7), registrados en policyTest. Gates compile/compileTest/policyTest/lint/diff-check verdes.
- **Estado de aceptación**: NO conseguido aún. `011`,`012`,`013` dieron 3 campañas PASS (antes de los endurecimientos); `014` PASS; `015`,`017` fallaron por el duplicado (ya corregido en `ff48e257`); `016` falló por el same (fix previo insuficiente); `018` **crasheó por ServerHangWatchdog en `VillageGenerator.isVegetation`** durante la generación del mundo (sitio de aldea hostil, no es el arnés). Pendiente: 3 campañas consecutivas sobre `ff48e257`.
# A2 CERRADO FORMALMENTE — CLOSED / ACCEPTED (2026-11-22)

**Veredicto:** A2 (Zombie Siege) queda **CLOSED — ACCEPTED**. Informe de cierre:
`docs/autonomous-village/2026-11-22-A2-FINAL-ACCEPTANCE-AND-CLOSURE.md`.
Build aceptada: `5ad020882a184e8e6e95d1398175fb598b600754`. HEAD al cerrar: `dce7d504aa153c15f95bfe196da7232f0f6cb844`.

**Criterio:** 8/8 estricto DENTRO-PARED (distancia ≤62) en dos corridas consecutivas con C4 integrado PASS,
ventana oficial 12000 ticks (todas las entradas antes de t=8668), semilla 12345, mundos nuevos.

**Corridas aceptadas (tres consecutivas):**

| RUN_ID | Veredicto | Estricto | Fase B |
|---|---|---|---|
| `a2n-20261122-054142` | C4_PASS | 8/8 | 8/8, entraronPerimetroEver=8 |
| `a2n-20261122-094529` | C4_PASS | 8/8 | 8/8, entraronPerimetroEver=8 |
| `a2n-20261122-100646` | C4_PASS | 8/8 | 8/8, entraronPerimetroEver=8 |

**Corrida NO contabilizada:** `a2n-20261122-055413` (8/8 entradas, sin `fin.txt`, interrumpida antes del C4).

**Pendiente inmediato (documentado, no ejecutado):** revisar la exención estrecha del presupuesto del muro
(`5ad02088`); C4 standalone/save-reload; reconciliar diagnósticos históricos BUILD/BREAK/DROP; definir si
existe una campaña «Full12K» distinta de las corridas de 12000 ticks. Detalle completo en el informe §10.

**Restricciones de este cierre:** sin cambios de código ni tests, sin Gradle, sin runtime, sin tocar mundos.
El historial de fallos y diagnósticos se conserva íntegro.

# CURRENT CHECKPOINT — A2 ACEPTADO: 8/8 estricto en TRES corridas consecutivas + C4 PASS (2026-11-22)

**Criterio cumplido con margen**: 8/8 estricto DENTRO-PARED en tres corridas completas consecutivas con C4
integrado PASS (el criterio pedía dos), semilla 12345, ventana oficial 12000, mundos nuevos y desechables.

```text
a2n-20261122-054142 → C4_PASS · estrictos=1,2,3,4,5,6,7,8 · entranPerimetroEver=8
a2n-20261122-094529 → C4_PASS · estrictos=1,2,3,4,5,6,7,8 · entranPerimetroEver=8
a2n-20261122-100646 → C4_PASS · estrictos=1,2,3,4,5,6,7,8 · entranPerimetroEver=8
```

**Build aceptada**: `5ad02088` (narrow wall exemption + descent break cost), encima de `314224ed`, `d4515543`,
`f574b4af`, `55d9d430`, `1cf7d8ef`, `83e10d86`, `92083380` y `9a4553af`.

**Las dos correcciones finales que cerraron A2**:
1. **Exención estrecha del muro**: romper una celda del anillo no consume el presupuesto de 40 bloques de
   terreno, **solo** cuando el ente ya está en la banda del anillo (60,5-65 del objetivo); la cadencia se
   mantiene y lejos del muro el contrato no cambia. Desbloqueó IDX4 (llegaba con `tunel 0/40`).
2. **Penalización de BREAK en descenso largo** (+120 si la meta está >6 por debajo): el A* prefiere caídas y
   pasos de borde en la bajada de la montaña.

**Reporte completo**: `docs/autonomous-village/2026-11-22-A2-ZOMBIE-SIEGE-RELIABILITY.md` (§0 y §5-bis/§6).
**Preservación**: solo mundos nuevos `build/a2n/<runId>/game/a2n`; `run/a2n`=False; `run/saves` intacto; sin
borrados ni `reset --hard`; untracked previos conservados.

# CURRENT CHECKPOINT — Ronda 12: reserva en descenso probada y revertida; varianza bimodal (2026-11-22)

- **Reserva de presupuesto en descenso largo (≤8 bloques, no romper terreno no-muro): probada y REVERTIDA.**
  `a2n-20261122-044527` (12000) dio **4/8** (IDX2,6,5,1) — el mismo patrón que las otras dos corridas con
  cambios en `romperNodoDeRuta` (040302 exención, 041739 reserva final). HEAD vuelve a `314224ed`.
- **Hallazgo: la varianza es BIMODAL** — la build validada produce **7/8** (034636, 043133) o **4/8**
  (las tres corridas con cambios en el ente). En las 4/8 fallan IDX3/7/8 en la fase tardía. No se puede
  concluir con una sola corrida; hay que medir 2-3 por build.
- **IDX4 no se arregla desde `romperNodoDeRuta`**: tocar ese punto coincide con la atracción mala. La vía
  siguiente es el PLANIFICADOR: penalizar (no denegar) las aristas BREAK cuando el desnivel de descenso es >6,
  para que el A* prefiera caídas/pasos de borde y el presupuesto llegue al muro.
- Estado: **7/8 estricto reproducible + C4 PASS** (ventana oficial); IDX4 a 62,9-63,2 con `tunel 0/40`.

# CURRENT CHECKPOINT — Ronda 11: 7/8 reproducible en ventana oficial; IDX4 a ~1 bloque (2026-11-22)

- Sin cambios netos de código (reserva probada y revertida). HEAD `60606d8f` sobre `314224ed`.
- **`a2n-20261122-043133` (12000, build validada): 7/8 estricto** (IDX2,6,5,1,3,8,7) + **C4 PASS**.
  **IDX4: `600,71,549`, dist 62,91** (entroPerimetroEver=true). Reproduce el 7/8 de `034636`: son dos corridas
  con 7/8 en la ventana oficial.
- **Varianza medida**: la build validada dio 7/8 (034636, 043133) y 4/8 en dos corridas con cambios de prueba
  (040302 con exención, 041739 con reserva). Los 4/8 no son atribuibles con certeza a esos cambios: hay
  variabilidad de orden de tick/combate entre corridas. Medir siempre con varias corridas por build.
- **Reserva de brecha (≤6 bloques, no romper terreno no-muro): NO ayuda a IDX4** porque gasta los 40 bloques en
  la MONTAÑA antes de llegar a la banda del muro. Revertida.
- **Causa raíz final de IDX4**: la ruta de descenso TALADRA la montaña (BREAK_HEAD/BREAK_STAND casi cada bloque)
  y consume el presupuesto; llega al muro con 0/40 y no puede abrir la brecha (dist 62,9-63,2).
- **Siguiente hipótesis (ronda 12)**: denegar el BREAK de ruta en descensos largos (desnivel >6) para forzar la
  bajada por caídas/pasos de borde, preservando el presupuesto; validar con 2-3 corridas 12000 y medir si IDX4
  llega al muro con bloques y cruza a <=62.

# CURRENT CHECKPOINT — Ronda 10: exención del muro probada y REVERTIDA (2026-11-22)

- **Exención de presupuesto para romper el muro objetivo: probada y REVERTIDA.** La corrida
  `a2n-20261122-040302` (12000, con exención) dio solo **4/8 estricto** (IDX6,2,5,1) frente a 7/8 de
  `034636`: al no descontar presupuesto por el muro, los atacantes cambian su comportamiento de rotura y
  IDX3/7/8 se pierden. Commit `314224ed` sigue siendo el estado válido (HEAD actual).
- **Causa raíz vigente de IDX4**: su presupuesto `tunel 0/40` se gasta en el DESCENSO de la montaña (ruta con
  BREAK_HEAD/BREAK_STAND en y=109-77 y en el borde exterior del muro). La brecha final no puede romper.
- **Siguientes (sin exenciones globales)**: (1) que el descenso NO consuma el túnel — preferir DROP/paso de borde
  y negar BREAK de ruta en pendiente cuando la misión está por debajo (preservando la cadencia); (2) validar con
  dos corridas 12000 seguidas.

# CURRENT CHECKPOINT — Ronda 9: 7/8 en ventana oficial; IDX4 sin presupuesto de túnel (2026-11-22)

- Commit `314224ed`. **Corrida `a2n-20261122-034636` (ventana oficial 12000): 7/8 estricto**
  (IDX6 t=691, IDX2 t=719, IDX5 t=1888, IDX1 t=2173, IDX3 t=3014, IDX8 t=4572, IDX7 t=7896) **+ C4 PASS**.
- **Brecha en el anillo**: fuera del recinto y en la banda del muro, el plan de túnel se pide DIRECTAMENTE
  (antes solo tras fallar el A*). **Descenso progresivo desde desnivel ≥3** (antes 10): IDX5 entró en t=1888
  tras atascarse en y=76.
- **IDX4 (único ausente) — causa raíz medida**: llegó a `601,71,553` dist **63,10** (a 0,1 del criterio) pero su
  **presupuesto de rotura está en `tunel 0/40`**: gastó los 40 bloques en el descenso de la montaña, así que la
  brecha no puede romper el muro. Es un problema de ASIGNACIÓN de presupuesto, no de navegación.
- **Siguientes**: (1) preservar presupuesto para la brecha final (el descenso no debe gastar los 40: cortar
  roturas no esenciales de la ruta de bajada, o reservar los últimos bloques para la muralla); (2) validar que
  IDX4 entra con presupuesto; (3) dos corridas 8/8 con C4 en ventana oficial.

# CURRENT CHECKPOINT — Ronda 8: ventana oficial 12000 medida; dos bloqueos concretos (2026-11-22)

- Sin cambios de código. Corrida con la **ventana OFICIAL de aceptación (12000 ticks)**:
  `a2n-20261122-032458` → 5/8 estricto (IDX2,6,1,7,8) + **C4 PASS** en 12000.
- **IDX4 llegó al borde estricto**: final `602,71,556` dist **63,16** (entroPerimetroEver=true) pero no cruzó a
  <=62. Necesita ~1,2 bloques hacia dentro: el avance de banda y la brecha no lo metieron. Es el bloqueo más
  cercano (a 0,16 del criterio).
- **IDX5 se quedó en y=76** (`602,76,469`, dist 86,2): su descenso se estanca tras bajar de 87; el paso de borde
  no encadena los últimos bloques.
- IDX3 esta corrida no entró (final 604,71,580, 74,05); en la corrida 6000 sí entraba (t=2664). La duración de la
  fase B cambia el calendario del arnés: comparar solo corridas con la misma configuración.
- **Siguientes**: (1) brecha determinista en el anillo para dist 62-64 (romper la celda del muro hacia la misión y
  pisar dentro) — desbloquearía IDX4; (2) desbloqueo del descenso de IDX5 en y≈76; (3) dos corridas 8/8 con C4.

# CURRENT CHECKPOINT — Ronda 7: descenso largo desbloqueado (IDX4 122→75), falta tiempo (2026-11-22)

- Commits `f574b4af` y `d4515543`. **Descenso largo de IDX4/IDX5 desbloqueado**: el paso de borde DROP ahora
  arranca desde un despegue válido aunque la navegación siga activa (antes `navigationDone=false` lo impedía y
  el nudge se re-emitía cada tick, 40 intentos y replan eterno). Restringido a misiones POR DEBAJO para no
  romper la aproximación de IDX1/7/8 (la versión sin restringir solo logró 2-3/8).
- Medido: IDX4 **122→75** (antes se quedaba en 109-116), IDX5 87→76, en `a2n-20261122-031519`:
  **6/8 estricto** (IDX1,2,3,6,7,8) + C4 PASS.
- **Las corridas son deterministas** por build: mismo código → mismas posiciones/tiempos. La "varianza" era
  efecto de los cambios entre corridas; ahora se puede iterar A/B con fiabilidad.
- **Bloqueo restante = TIEMPO**: IDX4 (y=75, dist 72.9) e IDX5 (y=76, dist 86.2) siguen bajando al llegar a
  t=6000; a ~117 ticks/bloque el descenso de 51 bloques no deja margen para la entrada al muro. Siguiente:
  acelerar el descenso (pasos de borde encadenados o menores de 3 bloques por caída) sin tocar presupuestos.

# CURRENT CHECKPOINT — Ronda 6: causa raíz del DROP de IDX4 identificada (2026-11-22)

- Sin cambios de código netos (se probó y revirtió un contador de intentos con progreso). HEAD `55d9d430`.
- **Causa raíz medida del bucle de IDX4** (`a2n-20261122-024128` y `-025141`): el nodo DROP `568,115` con dy=-1
  se ejecuta con `salida = (x_aterrizaje, y_mob, z_aterrizaje)` (la celda ENCIMA del aterrizaje). Para dy=-1 esa
  celda no es pisable (su soporte sería el propio aterrizaje, que debe ser aire): el mob queda en 568,116 con
  `DROP_COMMAND`/`DROP_VALID` cada tick, `distanceToLanding` 0,916→0,732 y vuelta atrás cada 40 intentos.
  El contador de progreso (probado) lo convierte en bloqueo permanente, así que se revirtió.
- **Arreglo propuesto (siguiente)**: en `describirDescenso`, para dy=-1 con aterrizaje contiguo en horizontal, la
  salida debe ser la CELDA DEL MOB (walk-off lateral), no la celda sobre el aterrizaje; validar con las pruebas
  de DROP existentes y con los ataques que ya funcionan (IDX3/5 bajan al interior con dy=-1 y no deben romperse).
- Estado vigente: **7/8 estricto** (`012959`, `020402`) con C4 PASS; IDX4 es el único ausente (se queda en
  y≈116 cerca de 568,116,524).

# CURRENT CHECKPOINT — Ronda 5: cadencia de escalera corregida; IDX4 sigue atascado (2026-11-22)

- Commit `55d9d430`. Mejor resultado vigente: **7/8 estricto** (`012959`, `020402`: IDX1,2,3,5,6,7,8) con C4 PASS.
- **Cadencia de escalera**: el ejecutor retornaba en CADENCE_WAIT sin llamar al constructor, así que
  `escaleraRetraso` no avanzaba nunca (IDX4 con `A2_LOCAL_STAIR_WAIT CADENCE_WAIT counters_unchanged=true`
  miles de ticks). Ahora el camino de espera llama al constructor para consumir la cadencia.
- **Resultados negativos documentados de IDX4** (no repetir a ciegas):
  - Taladro lateral (romper suelo delante y bajar 1): aborta `destino_invalido` en pendientes sin soporte.
  - Taladro vertical (romper el suelo propio y caer): el mob de AABB 0,6 **no cae** al hueco 1×1 ni centrado
    a 0,20 (su caja sigue tocando la celda vecina). Revertido.
  - `a2n-20261122-024128`: IDX4 bajó 122→116 y se quedó ahí; el DROP/escalón no encadena el descenso largo.
- **Siguiente**: analizar a fondo el **pipeline de descenso DROP** (por qué se estanca en y≈109-116) con apoyo
  de la IA local/multi-agente, y atacar la causa (cadencia de planes/rutas por tramo) sin tocar presupuestos.

# CURRENT CHECKPOINT — Ronda 4: 7/8 estricto dos veces más, solo IDX4 (2026-11-22)

- Commit `1cf7d8ef`. `a2n-20261122-020402` y `a2n-20261122-012959`: **7/8 estricto (IDX1,2,3,5,6,7,8), C4 PASS**.
- **Banda del muro determinista**: a <=66 del objetivo el micro-avance manda desde el gancho superior de PLANNING;
  todos los atacantes se pegan al anillo igual (antes dependía de que fallara el plan local → varianza).
- **Caducidad del objetivo de avance** (200 ticks): un objetivo elegido e inalcanzable bloqueaba el re-encolado
  para siempre (guardián "ya en curso").
- **Descenso progresivo** acotado (1-3 bloques, 40 ticks): ayuda en fallos, pero IDX4 sigue bajando solo
  ~10 bloques por corrida (122→109/114) porque el DROP/escalón no cubre el desnivel de la montaña.
- **C4**: 2 de 5 corridas dieron C4_FAIL SOLO por `jobSite=[0,0,0]` (variabilidad del subsistema de puestos).
- **Siguiente**: taladro descendente dedicado para IDX4 (romper suelo y caer 1-2 bloques de forma controlada,
  sin tocar presupuestos globales), revalidar C4 y buscar dos 8/8 consecutivos.

# CURRENT CHECKPOINT — Ronda 3: 7/8 estricto (solo falta IDX4), C4 PASS (2026-11-22)

- Commit `83e10d86`. Mejor run de la campaña: `a2n-20261122-012959` → **7/8 estricto**
  (IDX1,2,3,5,6,7,8), C4 PASS. IDX8 entró en t=5176. Solo falta IDX4.
- **Aproximación al muro**: cerca del anillo (<=66 del objetivo) el avance acepta pasos de 0,5 bloques y el
  túnel se intenta también al agotarse el presupuesto local (no solo con ruta vacía).
- **Timeout del escalón pendiente**: un escalón colocado e inalcanzable bloqueaba al constructor para siempre
  (IDX4: CADENCE_WAIT/PENDING_NOT_TRAVERSED miles de ticks, escalera 7/24 congelada). A los 400 ticks se
  abandona (queda en el mundo) y se reanuda desde la posición real.
- **Varianza**: misma build, `a2n-20261122-013840` dio 4/8; la divergencia por combate/tiempo por corrida es
  ahora el obstáculo principal para 8/8 dos veces. Siguiente: estabilizar IDX4 (descenso de 51 bloques) y
  endurecer el encadenado de todos los atacantes (sin depender de que el A* "tropiece" con la brecha).

# CURRENT CHECKPOINT — Ronda 2: 6/8 estricto con IDX7 entrando, C4 PASS (2026-11-22)

- Commit `722bc5ed` sobre `1e4f8210`. Mejor run de la ronda: `a2n-20261122-011942` → **6/8 estricto**
  (IDX1,2,3,5,6,7), C4 PASS. IDX8 quedó en el recinto a dist 63,7; IDX4 a 72,6 con salud 3,84.
- **Techo del stand**: al saltar al siguiente escalón la cabeza golpeaba el techo del stand (S+2) y el salto
  quedaba capado (`pathCanReach=false`). Se despeja S+2 en la fase CLEAR → **14/14 y 16/16 subidas** completadas.
- **Entrada al recinto** (`ENCLOSURE_STEP`): paso de descenso de 1-3 bloques hacia la misión cuando la entidad
  está SOBRE el anillo (y=72, 62,46). IDX3 entró en `005924` (t=4204) e IDX7 en `011942` (t=3853).
- **Umbral del ascenso**: el ascenso trepaba el muro (71→72) y dejaba al mob a 0,46; ahora exige desnivel ≥3.
  El avance del gancho superior también se limita a desnivel real.
- **Siguientes**: IDX8 (a 63,7 en la meseta) → brecha/paso al interior; IDX4 (descenso largo) → acelerar;
  después, dos corridas consecutivas 8/8 + C4 PASS.

# HISTORICAL — Encadenado del ascenso y deadlock de ruta duplicada (2026-11-22, ronda 1)

- Commit `023f1ab5` sobre `d4d61037`. El ascenso se intenta en CADA tick de PLANNING con desnivel ≥3 y sin
  enfriamiento tras una subida verificada (tope 12). Medido: IDX7 sube el escalón 1 en t=288 y **encadena** el
  segundo en t=289 (bloque colocado en t=379). El salto al segundo escalón falla por pathfinding
  (`pathCanReach=false`); se añadió salto asistido acotado.
- **IDX3 en el anillo**: deadlock medido (firma de ruta 2102820130 rechazada indefinidamente, 8 replanteos sin
  moverse). Ahora, tras 3 rechazos idénticos se reintenta la ruta (máx. 2 forzados por misión).
- Micro-avance en cruz (4 rayos, enfriamiento 20 ticks) para llegar pegado al acantilado.
- Runtime: `a2n-20261122-002353` 3/8 estricto (IDX1,2,6) con C4 PASS; `a2n-20261122-003217` 4/8 (IDX1,2,5,6) con
  C4_FAIL SOLO por `jobSite=[0,0,0]` (16/12/12 correctos; 13/14 corridas con C4 PASS): variabilidad del
  subsistema de puestos, a revalidar.
- **Siguiente**: resolver el salto al escalón 2 del acantilado (probar escalera en zigzag o colocar el escalón
  a distancia 2), estabilizar IDX3 en el anillo, y repetir corridas hasta 8/8 dos veces con C4 PASS.

# HISTORICAL — Fiabilidad del asedio zombi: 6/8 estricto, C4 PASS (2026-11-22)

**Branch:** `feature/autonomous-village`
**Base:** `9a4553af` (túnel subordinado)
**Report:** `docs/autonomous-village/2026-11-22-A2-ZOMBIE-SIEGE-RELIABILITY.md`

- Campaña de corrección completa del asedio zombi: **8 causas raíz corregidas** con evidencia runtime.
- Mejor run: `a2n-20261121-232035` → **6/8 estricto DENTRO-PARED** (IDX1,2,3,4,5,6), C4 PASS. Baseline 3/8.
- Correcciones: celdas de pie por colisión (nieve), tramo local acotado, overshoot DROP + abandono del
  take-off imposible, guardián de progreso real, troncos del muro rompibles para el planificador, cota
  dirigida de subida, ejecución de la ruta global/frente validada, escalón de ASCENSO (minar+colocar+subir),
  guarda de chunks descargados y tope de CPU por plan (el watchdog de 60 s queda cerrado).
- Tests nuevos/ampliados: `NAV_FEET_CELL_POLICY_TEST` 9, `NAV_LOCAL_OBJECTIVE_LEG_POLICY_TEST` 9,
  `NAV_DROP_OVERSHOOT_POLICY_TEST` 10, `NAV_BREAK_FILTER_POLICY_TEST` 7, `NAV_CLIMB_STEP_POLICY_TEST` 19,
  `NAV_LOCAL_OBJECTIVE_PROGRESS_POLICY_TEST` 10, `NAV_GOAL_METRIC_TEST` y lease explícito ampliados.
- Gates: compile/compileTest/policyTest, lint estricto y diff-check en verde. 10 corridas runtime en mundos
  nuevos; C4 PASS en todas las completadas.
- **Bloqueos restantes con evidencia:** IDX7/8 necesitan encadenar 6-8 subidas antes de t=6000 (el ascenso
  funciona: 6 CLIMB DONE; el A* intercala rodeos); IDX3 se queda a 0,46 del umbral en el anillo en
  `RECOVERING`; IDX4 entra solo cuando su descenso de 51 bloques llega a tiempo.
- **Siguiente:** prioridad absoluta del ascenso mientras `misionY - mobY >= 3` con muro adyacente; arreglar
  la recuperación en el anillo de IDX3; acelerar el descenso de IDX4 sin tocar presupuestos. Después,
  8/8 dos veces consecutivas + C4 PASS.

# HISTORICAL — Túnel subordinado integrado, A2 3/8 estricto (2026-11-21)

**Branch:** `feature/autonomous-village`
**Base:** `fea54ef73520b5e28e6426c4696d7f4fa1da8fec`
**Report:** `docs/autonomous-village/2026-11-21-A2-TUNNEL-SUBORDINATE-INTEGRATION.md`

- `TunnelActionPlanner` integrado en `NavExecutor` como **planificador subordinado**: emite pasos validados,
  no mueve ni modifica el mundo. `NavExecutor` sigue siendo la única autoridad (una acción por tick con lease).
- Nuevas piezas puras: `TunnelExecutionPolicy` (cursor/fases, no consume el paso sin ocupación física; LOS de
  la apertura 2-high) y `TunnelPlanPolicy` (topes 3/4/6, cooldowns, cardinales con progreso, prioridad de
  construcción). `TraversalActionLeasePolicy.canAcquireTunnel` añade el lease por bloque exacto.
- Pruebas: `TUNNEL_ACTION_PLANNER_TEST` 20, `TUNNEL_EXECUTION_POLICY_TEST` 31, `TUNNEL_PLAN_POLICY_TEST` 25,
  `TRAVERSAL_ACTION_LEASE_POLICY_TEST` 23. `policyTest` verde; lint estricto y `git diff --check` exit 0.
- Runtime (mundos nuevos, semilla 12345):
  - `a2n-20261121-211306`: 2/8 estricto, C4 PASS. Bug medido: el plan se descartaba en `MOVE_POST` por exigir
    `stand`. Corregido.
  - `a2n-20261121-212053`: 3/8 estricto (IDX1/4/6), 3/8 perímetro, C4 PASS. 3 planes, 9 pasos consumidos con
    soporte+AABB verificados, 0 descartes.
  - `a2n-20261121-213055`: 3/8 estricto (IDX1/4/6), 3/8 perímetro, C4 PASS, 0 activaciones de túnel (prioridad
    de construcción). Demuestra que la pérdida de IDX3 es varianza, no regresión.
- **A2 OPEN:** 3/8 estricto. Bloqueos restantes con evidencia: IDX2 termina FAILED por DROP source-cell recovery
  sin vecino seguro en `660,72,608` (reproducible en los 3 runs); IDX3/5 no completan el descenso por escalón;
  IDX7/8 están 8 bloques por debajo de la misión y se alejan.
- **Siguiente:** (1) recuperación de fuente DROP sin vecino seguro; (2) descenso por escalón en pozos por encima
  de la misión; (3) ascenso/rodeo para misiones por encima. No subir presupuestos globales ni relajar puertas.

# HISTORICAL — A2 breach+move iteration, 3/8 perimeter (2026-11-21)

**Branch:** feature/autonomous-village
**Runtime:** `a2n-20261121-123432`
**Report:** `docs/autonomous-village/2026-11-21-A2-DROP-FIX-ITERATION.md`

- DROP edge-step no-progress now excludes the exact edge and landing, then replans. IDX6 reached strict entry.
- Vertical probes are bounded to safe-drop descent, same level and +1 ascent; same-column descent only.
- A2 result: 2/8 strict (IDX1, IDX6), 2/8 perimeter, 2 deaths; C4 PASS.
- Remaining blocker: BREAK successors remain solid post-break states, so A* cannot tunnel out of 1×1 shafts;
  IDX7/8 exhaust global budget; IDX4 leaf/DROP cycle; IDX2 local planning failure.
- Static compile/test PASS. No further runtime authorized by this checkpoint.

## Next action

1. Implement BREAK post-state simulation (broken target as open feet cell) or a validated move-beyond edge.
2. Re-run static + one controlled A2; do not raise global budget or weaken landing/support.
3. A2 OPEN; C4 standalone pending; Full12K blocked.

# HISTORICAL — BUILD provenance + BREAK diagnostics STATIC PASS

- Static PASS: compile/test/policyTest/lint/diff; 57 named tests, no failures.
- `NAV_BUILD_OBJECTIVE_POLICY_TEST`: 8 assertions; provenance requires exact `feet=actionPos.above()` and
  survives INC_STEP; local gate rechecks it.
- BREAK diagnostics include UUID/caller and use per-Mob `WeakHashMap` 128-event budgets; behavior unchanged.
- Prompt expected HEAD `…c5071f3b` is invalid; actual remote tip `…c6666e7fe` matches all six blobs.
- No runtime. A2 OPEN; C4 not revalidated; D3 BUILD runtime unmeasured.

## Next action

1. ChatGPT reviews static PASS; decide whether to authorize another controlled runtime.
2. Any runtime requires new explicit authorization; previous Run1 authorization is consumed.
3. No Run2/Full12K/C4 standalone without separate authorization.

# HISTORICAL — BUILD provenance fix + BREAK diagnostic isolation

- BUILD: added NavBuildObjectivePolicy. A BUILD waypoint now requires non-null actionPos and exact feetCell == placementCell.above(). NavExecutor retains that actionPos in a dedicated field across INC_STEP and rechecks it before allowing an unsupported local objective. Added LOCAL_OBJECTIVE_SELECTED and BUILD rejection diagnostics.
- BUILD regression: NavBuildObjectivePolicyTest, 8 assertions, registered in policyTest. Authored; NOT RUN by ChatGPT.
- BREAK: diagnostic caps are now 128 per live Mob (WeakHashMap), rather than global. BREAK_STAND_CANDIDATE and BREAK_LOS_DIAG now include UUID and caller. No LOS/reach/candidate/route behavior changed.
- DROP: no behavior patch. IDX6 no_progress is based on horizontal distance while full AABB remains supported; do not weaken support-release or landing. Further deterministic collision fixture needed.
- Death: extraction error corrected. IDX1 died from minecraft:mob_attack; direct/causing UUID cc4b9c97-d8f3-40e3-aee1-cf233feab912. A prior minecraft:fall hit also occurred. Killer name/entity mapping still pending. Telemetry source unchanged.
- No runtime, Gradle, tests, lint, Minecraft, or world operations were performed by ChatGPT. Static validation is pending Harness.

**Harness next:** STATIC ONLY. Safe fast-forward to branch tip; preserve all local/untracked work, partials, backups, logs, artifacts and protected worlds; stop on divergence/overwrite risk. Verify exact blobs. Run diagnostic compileJava, Gradle test + policyTest, strict lint_aldea.py, and git diff --check. Confirm NAV_BUILD_OBJECTIVE_POLICY_TEST (8 assertions) executed. Audit BUILD provenance and BREAK per-entity diagnostic fields/caps. Harness must not modify production/tests.

**No runtime authorization:** no Minecraft, A2 Run2, retry, C4 standalone, or Full12K. Previous one-run authorization is consumed. Full12K remains gated behind five consecutive 8/8 strict A2 runs.

**A2 OPEN.**
---

# HISTORICAL — A2 same-column vertical-edge correction

- Evidencia raíz: el forense del 19-nov demostró que IDX3/IDX5 estaban en pozos 1×1; los ocho vecinos horizontales estaban bloqueados y el grafo no representaba el movimiento vertical en la misma columna `(0,0)`. A* agotaba la primera expansión con 56 candidatos y cero sucesores.
- Corrección implementada: `NavNeighborPolicy` añade una novena dirección `(0,0)` a los ocho vecinos horizontales. Los planificadores local y global usan esa política.
- La nueva dirección solo genera candidatos: todos pasan por `validarArista`. No se relajaron caídas seguras, soporte, colisión, headroom, AABB, protección, permisos BREAK/BUILD, leases, budgets, radios ni criterios.
- Regresión añadida y registrada: `NAV_NEIGHBOR_POLICY_TEST` — 16 assertions. **Authored, NOT RUN.**
- Blobs esperados: NavNeighborPolicy `e0378421c0ea024b34b4f95354e5780db78202d9`; NavPlanner `274af17a32a7aa435a26457f883438513ce207dc`; NavGoalMetric `4f79500a06eadf264cd86115524285cfaf3c8518`; NavNeighborPolicyTest `0ffd6323dc21a3f9c1dd52f23c71570d6d475625`; build.gradle `ab8e949c055676df0f4cd0e4069c9839f80f1382`.
- El dueño autorizó exactamente **una ejecución runtime A2 Run1**. Harness la realiza; ChatGPT no ejecuta comandos locales, Gradle ni Minecraft.
- **Siguiente:** Harness sincroniza de forma segura, preserva worktree/untracked/backups/artefactos/mundos, verifica blobs e hashes protegidos, ejecuta compileJava + test/policyTest + lint estricto + diff-check. Si cualquier gate falla, no lanza Minecraft. Si todos pasan, ejecuta una sola vez el A2 Run1 canónico en mundo nuevo con la instrumentación detallada del handoff.
- Capturar por UUID los 63 candidatos teóricos por primera expansión (9×7, sujetos al radio), causas BREAK stand/LOS, eventos START/PENDING/COMPLETE/CANCEL/RESTART, BUILD/DROP y entrada estricta.
- Sin retry, C4 standalone, Run2 ni Full12K. Harness no modifica producción ni tests.
- D* Lite sigue sin implementarse. El planner actual es A* incremental reanudable. D* Lite no corrige la ausencia de aristas legales; se reconsiderará solo si el runtime demuestra que el coste de replanning es un problema independiente.

**Última validación:** R2 estática PASS sobre el código anterior; la nueva corrección requiere validación estática fresca.
**Estado:** A2 OPEN; C4 no revalidado; BUILD runtime no medido.

---

# HISTORICAL — 2026-11-20 A2 global A* compile correction
**Implementation record:** `docs/autonomous-village/2026-11-20-A2-GLOBAL-ASTAR-CORRECTION-IMPLEMENTATION.md`

## First static gate result

Harness verified all six original implementation/test blobs, then compile failed at `NavGraphSearch.java:176`: mutable local `reopensThisSlice` was captured by the `graph.expand` lambda. `compileJava` and `test` failed with the same compile error; no tests executed. Strict lint and `git diff --check` passed. Harness did not modify production/tests and did not launch Minecraft or runtime.

## ChatGPT correction published

Commit `ab9d4f0c84a56b67d4efb3e4ff2468ac54e2415f` changes the slice counter to a final one-element `int[]` holder. The lambda increments element 0, and `lastReopens` snapshots element 0 after `graph.expand`. This preserves the existing reopen condition, cumulative counter, increment timing and per-slice metric meaning. No navigation behavior, budgets, tests or safety rules changed.

New `NavGraphSearch.java` blob: `906b480afff84780d66b4378b447e7b1e4a5a3f0`.

## Immediate next action — Harness STATIC ONLY

- Safe fast-forward only to the current branch tip; inspect divergence/worktree first and preserve all local/untracked work, backups, partial files, logs, artifacts and protected worlds. Stop on conflict or overwrite risk.
- Verify the six implementation/test blobs; five retain their previous SHAs and `NavGraphSearch.java` must equal `906b480afff84780d66b4378b447e7b1e4a5a3f0`.
- Run the same complete static gate: diagnostic `compileJava`, Gradle `test` (including `policyTest`), strict `lint_aldea.py`, and `git diff --check`.
- Explicitly report whether `NAV_BREAK_ATTACK_POSITION_POLICY_TEST` (8 assertions), `NAV_PLANNER_STATE_TEST`, and every policy test actually executed.
- Audit that only the lambda-capture representation changed; verify stale OPEN, reopen counters, BREAK, DROP, cancellation telemetry and unchanged budgets/invariants.
- Harness must not modify production or tests. Persist a new report and update this checkpoint with exact tested HEAD, blob SHAs, commands, exit codes, test counts and preservation status.
- Stop after STATIC PASS/FAIL. **No Minecraft, runServer, A2, C4, Run2 or Full12K.** No runtime is authorized.

**Current acceptance:** A2 OPEN; C4 not revalidated; D3 BUILD runtime-unmeasured. The prior A2 Run1 authorization is consumed. A static PASS does not authorize runtime.

---

# HISTORICAL — 2026-11-20 A2 global navigation corrections implemented
**Forensic report:** `docs/autonomous-village/2026-11-20-A2-GLOBAL-ASTAR-LOG-FORENSICS.md`
**Run1:** `a2n-20261120-140611` — FAIL, 0/8 strict, 2/8 perimeter.

- BREAK stand candidates now use actual feet Y and include the current supported cell as a zero-movement action stand.
- DROP graph states now use validated landing feet Y in local and global A*.
- A* discards stale OPEN records; pop/stale/closed-skip/reopen metrics are exposed per slice and in search summaries.
- Global cancellation logs include caller class/method/line and world tick.
- Regression tests authored; **STATIC VALIDATION PENDING**. ChatGPT did not run build/tests/lint.
- No runtime or world changes. A2 OPEN; C4 not revalidated; D3 BUILD runtime-unmeasured.

## Immediate next action — Harness STATIC ONLY

Validate exact implementation HEAD `c663f5d06618d12cd8150e238308fe3e9d7652db`:
- Preserve local/untracked work, backups, partial files, logs, artifacts and all protected worlds. Safe fast-forward only; stop on divergence or overwrite risk.
- Verify all source/test blob SHAs in the implementation report.
- Run compileJava, Gradle test/policyTest, strict lint and diff-check.
- Audit BREAK stand generation, DROP state/feet coherence, stale OPEN skipping, pop/reopen metrics and cancellation caller.
- Harness must not modify production or tests. Persist its report and update this checkpoint.
- Stop after STATIC PASS/FAIL. **No Minecraft, runServer, A2, C4, Run2 or Full12K.** Runtime requires separate explicit authorization.

---

# HISTORICAL — 2026-11-20 A2 Run1 D3 runtime FAIL

- Fixture PASS (16/16, 12 professionals, 8/8 spawn); C4 FAIL.
- A2 FAIL: 0/8 strict, 2/8 perimeter (IDX1 t509, IDX6 t280), 0 deaths.
- D3 BUILD not exercised: zero BUILD nodes/placements/feet approaches/JUMP_UP rejects.
- IDX3/4/5 back to exp=1/0 front exhaustion; IDX1/6 global pending; IDX7/8 global pending.
- Protected worlds unchanged; no second run. A2 OPEN; C4 not validated.

---

# HISTORICAL — 2026-11-20 A2 disposable target RESERVED
**Preparation report SHA-256:** `6D7A0B2E7C82FD018EB7DEBD254FF6C9483B281609F21E35DD93A16EF4949B12`

- Preparation started from local `dc8ef0a9f1300ac420f0efc29535f1968c5dbff1`, fast-forwarded to `4b67659b8ba1ef459c4f9b9391868b8da5af28ab`, then committed documentation at `130d5e1c5929c258e147ae431cf1448fba554c00`.
- Established A2 workflow generates a fresh world at runtime from seed/config; APPDATA snapshot is observational reference only, not a clone source.
- Reservation only: `build/a2n/a2n-20261120-135343-prep/` contains `PREP-MANIFEST.txt`; no `game/a2n`, `level.dat`, or region data. The launcher will create a distinct unique `build/a2n/a2n-<timestamp>/game/a2n` when authorized.
- Manifest SHA-256: `DD66E458EFC7BE980DCA896BCA6D6AD639423F270974A8726B77311A3BFCE677`.
- Protected A2 hashes unchanged: APPDATA `BA00A1C4…`; run/saves derivative `F4EEAA13…`. Protected C4 copies both `11D064E2…`.
- Production/tests unchanged; preserved local-only files and artifacts. No runtime or Minecraft launch.
- Prepared command and settings are recorded in the report. Do not execute until separate explicit user authorization.
- A2 remains OPEN; D3 is static PASS only; gameplay traversal UNKNOWN; C4 not revalidated. No Run2 or Full12K.

## Immediate next action

Await explicit user authorization for **one A2 diagnostic Run1 only**, using the documented direct launcher invocation and a newly generated unique runtime world. Before execution, Harness must re-check branch/worktree and protected-world hashes, preserve all artifacts, and report the actual run directory. Do not run C4, Run2, or Full12K under this authorization.

---

# HISTORICAL — 2026-11-20 A2 world integrity BLOCKED

- APPDATA A2 intact at `BA00A1C4…`.
- run/saves A2 changed to `F4EEAA13…`: manual client session by `Dev` on 19 Nov 15:58-16:09,
  time 6104, playerdata/advancements/stats/new regions.
- B copy is a played derivative, not the pristine reference; deletion requires owner decision.
- A2 runtime remains blocked pending owner decision and new authorization.

---

# HISTORICAL — 2026-11-20 D3 static PASS

- All D3 blobs match; production logic unchanged after `c520198c`.
- Compile/test/lint/diff PASS; vertical/build 32, route-node 8, climb/DROP/arrival PASS.
- JUMP_UP +2 producer/actuator removed; BUILD feet/action split and physical arrival confirmed.
- No runtime. A2 OPEN; C4 not revalidated; runtime traversal UNKNOWN.

---

# HISTORICAL — 2026-11-20 D3 single-block ascent implementation
**Prior forensic report:** `docs/autonomous-village/2026-11-20-D2-SINGLE-BLOCK-ASCENT-FORENSICS.md`

- Ordinary ascent is now capped at +1. The planner's `SUBIDA_MAXIMA` uses `MAX_ORDINARY_ASCENT=1`; +2/+3 are not ordinary movement edges.
- `NavObstruction.classify` no longer produces JUMP_UP; the planner's legacy JUMP_UP result is fail-closed. The +2 0.62 actuator was removed from NavExecutor; legacy JUMP_UP nodes cannot advance by proximity or execute.
- BUILD graph successor / `NavRoute.Node.pos` now represent resulting feet cell; `actionPos` carries the exact placement cell below it.
- Planner admits each BUILD edge only when placement preconditions pass and its feet delta is at most +1 (and within the existing safe-drop bound). Multi-block ascent is a chain of individually placeable BUILD edges.
- Executor acquires the exact BUILD action lease, places and verifies actionPos once, then moves to feet pos. Route cursor waits for exact grounded occupancy, support, valid feet and real-AABB fit.
- Existing support/headroom/protection/placement/budget/cooldown/lease rules remain in place. No removed goals re-enabled.
- Added `NAV_VERTICAL_BUILD_POLICY_TEST` (32 assertions) and updated affected planner, route-node, climb and DROP recovery tests; registered in `policyTest`.
- **ChatGPT did not run compile, tests, lint or diff-check.** Static validation is PENDING Harness.
- **No runtime:** Minecraft not launched; no worlds changed. Runtime traversal remains UNKNOWN.
- A2 OPEN; C4 not revalidated.

## Immediate next action — Harness STATIC ONLY

1. Read the permanent policy, this checkpoint, workflow contract, continuation indexes and D3 implementation report.
2. Inspect local/remote HEAD, divergence, dirty/untracked files; preserve all local-only files, backups, logs, partial files, artifacts and worlds. Safe fast-forward only; stop on any conflict/overwrite risk.
3. Sync the current remote branch tip and verify the D3 report's production/test blob SHAs. Source implementation is `c520198c0b89e5da0d6f2e760b22e8d43fcec7d7`; test-only follow-up `63276177583dd3f43f93a06700e4b3e52a6e3be6` only clarifies the legacy JUMP_UP arrival assertion. The later commits are documentation updates.
4. Run compileJava, Gradle test/policyTest, strict lint and diff-check exactly as specified in the D3 report.
5. Audit +1 ceiling, absence of JUMP_UP producer/actuator, BUILD feet/action split, exact lease target, single placement, physical arrival, non-buildable intermediate rejection and unchanged invariants.
6. Report exact SHA, source blobs, commands, exit codes, assertion counts and preservation status. Harness must not modify production.
7. Stop after static validation. No Minecraft, runServer, A2, C4, Run2 or Full12K. Runtime requires a separate explicit authorization.

---

# HISTORICAL — 2026-11-20 D1 IDX7 ascent forensics

- IDX7 never emitted a BUILD node or placement; it stayed PLANNING and exhausted local budget.
- A single +3 BUILD edge is correctly rejected by `SUBIDA_MAXIMA=2`; no multi-step ascent path exists.
- `descensoExigeConstruir` is descent-only; `apilarBloqueParaSubir` has no live lease-gated caller.
- Required fix: signed ascent policy + intermediate BUILD chain, preserved budgets/protection.
- No runtime. A2 OPEN.

---

# HISTORICAL — 2026-11-20 A2 next-defect forensics

- A2 target is 8/8 strict `DENTRO-PARED` in two consecutive runs + hunting regression.
- Last runtime 151818: 3/8 strict, 3/8 perimeter, C4 PASS, no watchdog; pre-P0/pre-lease.
- Priority unfixed defect: IDX7 ascent/BUILD gate (`descensoExigeConstruir` applies descent logic to
  `dy=+3`).
- IDX3/4/5 P0 fixes and lease changes remain runtime-unmeasured; IDX8 cancellation and atomic gate separate.
- No runtime. A2 OPEN; C4 not revalidated.

---

# HISTORICAL — 2026-11-19 traversal lease fix STATIC PASS
**Validation report:** `docs/autonomous-village/2026-11-19-TRAVERSAL-LEASE-BYPASS-STATIC-VALIDATION.md`

- Exactly one `recoveryAction.run(` remains, inside `invokeTerrainAction` behind the lease.
- Normal BREAK/recovery BREAK/BRIDGE pass through the lease; DROP no longer invokes BREAK.
- Compile/test/lint/diff PASS; lease 13, dispatch 6, NAV planner 54, local 5, stair 12 assertions.
- No runtime. A2 OPEN; C4 not revalidated.

---

# HISTORICAL — 2026-11-19 traversal lease bypass correction (STATIC PENDING)
**Implementation report:** `docs/autonomous-village/2026-11-19-TRAVERSAL-LEASE-BYPASS-FIX.md`
**Continuation indexes:** `docs/autonomous-village/CONTINUAR.md` blob `ded6d68272eb69b52e80ee63582e1da96508f53d`; `docs/CONTINUAR.md` blob `03b52e6e29d8bd001298d162595e43614bfcfa5c`; `docs/PENDIENTE.md` blob `180ddfe367dfb6df3067f39c0a5ccad5fd7613da`.
**Prior FAIL report (preserved):** `docs/autonomous-village/2026-11-19-TRAVERSAL-COORDINATION-STATIC-VALIDATION.md`

- Harness found two genuine bypasses despite static gate PASS: normal BREAK called the callback directly, and DROP opportunistically invoked BREAK.
- Both are corrected. Normal BREAK and recovery BREAK/BRIDGE now use one `invokeTerrainAction` gateway which acquires the exact active-transition lease before dispatch.
- DROP-obstruction BREAK was removed. DROP retains landing/edge exclusions and replans; demolition requires an explicit BREAK route node.
- Only one direct `recoveryAction.run(` remains in NavExecutor, inside the shared gateway (source inspection; Harness must independently verify).
- Added `TraversalActionDispatchPolicy` and `TraversalActionDispatchPolicyTest` (6 assertions), registered in `policyTest`. Existing 13-assertion lease policy test remains.
- No budgets, cooldowns, protections, support/headroom, collision, fixtures or worlds changed.
- **STATIC VALIDATION PENDING.** ChatGPT has not run compile, Gradle tests, lint or diff-check.
- No runtime. Do not launch Minecraft, runServer, wrapper, A2, C4, Run2 or Full12K.
- A2 remains OPEN; C4 not revalidated.

## Immediate next action — Harness STATIC ONLY

1. Read collaboration policy, this checkpoint, workflow contract, continuation indexes, prior validation report and new implementation report.
2. Inspect local/remote HEAD, divergence, dirty/untracked files and preserve all local-only work, backups, logs, partial files, fixtures and worlds. Safe fast-forward only; stop on conflict/overwrite risk.
3. Validate exact source implementation SHA `9f00cb5ecec462df91f9905072988db90bec08b2` (or a later documentation-only descendant after verifying the source blobs).
4. Run compileJava, Gradle test/policyTest, strict lint and `git diff --check`.
5. Confirm lease policy (13 assertions), dispatch policy (6 assertions), all existing policy groups, exactly one direct `recoveryAction.run(` in NavExecutor inside `invokeTerrainAction`, and no DROP BREAK callback.
6. Harness must not modify production. Publish a new dated static-validation report and update continuation indexes with exact tested SHA/evidence.
7. Stop after static validation. Runtime requires a separate explicit authorization.

---

# HISTORICAL — 2026-11-19 traversal coordination validation FAIL (lease bypass)


**Branch:** `feature/autonomous-village`
**Tested HEAD:** `9a26bfbe5fa06475e611a256a26acfb3f9ac4ace`
**Validation report:** `docs/autonomous-village/2026-11-19-TRAVERSAL-COORDINATION-STATIC-VALIDATION.md`

- Static gate PASS: compile/test/lint/diff; new lease test 13 assertions.
- Behavioral FAIL: normal BREAK calls `recoveryAction.run` without `tryAcquireTraversalAction`.
- DROP path also invokes BREAK on drop obstruction, outside the matrix.
- NavExecutor blob handoff stale (actual differs only comments).
- No runtime. A2 OPEN.


 — 2026-11-19 traversal coordination implemented (STATIC PENDING)
**Implementation report:** `docs/autonomous-village/2026-11-19-TRAVERSAL-COORDINATION-IMPLEMENTATION.md`
**Design report:** `docs/autonomous-village/2026-11-19-TRAVERSAL-COORDINATION-DESIGN.md`
**Continuation indexes updated:** `docs/autonomous-village/CONTINUAR.md` commit `01b210c927ebace2b496b9889bf6c8cd5b0c08b2`; `docs/CONTINUAR.md` commit `a02953c7c426286b12a1100aae1c3bf1990506c5`; `docs/PENDIENTE.md` commit `6106802b3f5d5de87cd9d9646243c620aebd26d3`.

- NavExecutor now derives active node/transition/action target from its existing route cursor and owns a per-entity, per-world-tick single-use terrain-action lease.
- Only exact active BREAK/BUILD/BRIDGE targets can acquire the lease. WALK/STEP_UP/JUMP_UP/DROP/DOOR and absent/terminal nodes cannot authorize terrain tools.
- BUILD acquires the lease before placement. BREAK/BRIDGE recovery requires an explicit active route node. Generic recovery based on the global objective no longer modifies terrain.
- BreakBlockGoal and TraverseGoal are no longer registered; their target-Y-driven independent tool decisions cannot run.
- Added `TraversalActionLeasePolicy` and `TraversalActionLeasePolicyTest` (13 assertions), registered in `policyTest`.
- Existing helper protection/budgets remain; no gate changes. Duplicate route-break `terrainChanged()` call removed.
- Source commits: `ff0a0672`, `83ba75be`, `09d2710e`, `7a49c43d`, `9200bfff`, `7aaea193`.
- **STATIC VALIDATION PENDING.** ChatGPT did not run compile/tests/lint/diff. Harness must validate exact implementation SHA and report all results.
- **STATIC ONLY:** no Minecraft, runServer, wrapper, A2, C4, Run2 or Full12K. Runtime was not authorized.
- Existing-gap-first explicit handling remains a follow-up review; atomic custom gate and wave-aware repair are not implemented.
- A2 remains OPEN. This work does not revalidate A2 or C4.

## Immediate next action — Harness STATIC ONLY

1. Read the permanent collaboration policy, this checkpoint, `CHATGPT-HARNESS-WORKFLOW.md`, both continuation indexes, and the implementation report.
2. Inspect local/remote HEAD, divergence, dirty/untracked files and local-only artifacts. Safe fast-forward only; preserve all work, backups, logs, partial files and worlds; stop on conflicts.
3. Validate exact SHA `7aaea19364d958ee0e16f9ea89b3b1be9168e878`.
4. Run documented `compileJava`, `test` (including `policyTest`), strict lint and `git diff --check`.
5. Confirm `TRAVERSAL_ACTION_LEASE_POLICY_TEST` (13 assertions), full existing policy suite, and no active registration of `BreakBlockGoal`/`TraverseGoal`.
6. Harness must not modify production. Persist report and update this checkpoint with exact tested SHA and evidence.
7. Stop after STATIC validation regardless of PASS/FAIL. Do not launch Minecraft or any runtime scenario.
---

# HISTORICAL — 2026-11-19 P0 enum fix STATIC PASS

- Enum spelling fixed (`ACCEPTAR_NUEVO` → `ACEPTAR_NUEVO`), one-character diff.
- compile/test/lint/diff PASS.
- `NAV_LOCAL_OBJECTIVE_STEP_POLICY_TEST`: 5 assertions.
- `STAIR_BUILD_RESULT_TEST`: 12 assertions.
- `NAV_PLANNER_STATE_TEST`: 54 assertions.
- No runtime. A2 OPEN; new runtime authorization required.

---

# HISTORICAL — 2026-11-19 P0 enum spelling corrected; STATIC PENDING
**P0 implementation base:** `b41e9687a4be74d24a671340ac41b7e3f1817045`
**Correction source commit:** `e0dc0d784a77ce062eae586b25453c8c05c0b5ff`
**Correction + test commit (current production HEAD):** `a0251add7dc7661ee2fb7ee6a85a73d0b085acca`

## Harness failure and correction

Harness run `harness-p0-static-20261119-1640` reported STATIC FAIL: the enum declared
`ACCEPTAR_NUEVO` (double C) while implementation and test referenced `ACEPTAR_NUEVO` (single C).
This was a spelling mismatch, not a missing decision or behavior defect.

ChatGPT corrected the enum constant to `ACEPTAR_NUEVO` and kept the implementation return and
five-assertion test aligned. No decision branches, budgets, counters, retry semantics, or gameplay
behavior were changed. GitHub source commit: `e0dc0d784a77ce062eae586b25453c8c05c0b5ff`;
test alignment commit: `a0251add7dc7661ee2fb7ee6a85a73d0b085acca`.

**Validation status:** ChatGPT did not run compile, tests, lint, diff-check, or runtime. The fix is
PENDING Harness STATIC ONLY on the current branch tip. Harness must verify the exact tested SHA,
then run the complete prior static gate (compileJava, test, strict lint, diff-check) and explicitly
report `NAV_LOCAL_OBJECTIVE_STEP_POLICY_TEST` (5 assertions), `STAIR_BUILD_RESULT_TEST`
(12 assertions), `NAV_PLANNER_STATE_TEST` (54 assertions), and all policy tests. No assertions
are presumed executed until Harness reports them.

## Traversal investigation remains read-only

Do not implement the proposed active-transition/one-lease traversal redesign in this checkpoint.
Review its contract first. The existing findings remain: NavExecutor owns route execution; passive
BreakBlockGoal and TraverseGoal independently decide terrain actions; target/center Y is not a valid
substitute for the active route transition. No runtime is authorized. A2 remains OPEN.

**Next action:** Harness STATIC ONLY on the current branch HEAD. Stop after PASS/FAIL. Do not launch
Minecraft or run A2, C4, Run2, or Full12K.

---

# HISTORICAL — 2026-11-19 A2 P0 fixes implemented (STATIC PENDING)
**Implementation report:** `docs/autonomous-village/2026-11-19-A2-P0-LOCAL-OBJECTIVE-STAIR-RETRY-FIX.md`

- IDX3/IDX5: same unusable local objective no longer consumes another `escalonesDeObjetivo` step; it increments the existing bounded failure counter and emits `REJECT_REPEAT_UNUSABLE`.
- IDX4: no-candidate stair search no longer resets the inter-block cooldown. Only a real cooldown decrement is `CADENCE_WAIT`; no candidate is `NO_PROGRESS` and returns to the executor's bounded failure/backoff path.
- Added `NavLocalObjectiveStepPolicy` and `StairBuildResultPolicy`; registered the new local-objective test in `policyTest`.
- Expected tests: `NAV_LOCAL_OBJECTIVE_STEP_POLICY_TEST` 5 assertions; `STAIR_BUILD_RESULT_TEST` 12 assertions.
- No build, tests, lint or runtime have been executed by ChatGPT. Exact commit is pending Harness validation.
- IDX7 ascent/BUILD and IDX8 global-search cancellation remain unimplemented; wrapper fix remains separate.
- No budgets, cooldown durations, collision/support/protection/AABB rules, anchors, traversal checks or acceptance criteria were changed.
- A2 remains OPEN. Runtime authorization is consumed.

## New manual gameplay observation — 2026-11-19

Player manually ran a siege and observed two attackers breach/enter, several attackers ignore the visible breach and dig beneath themselves (some then remain in the holes), and a yellow-named leftover test entity approximately `IDX8` idle at the custom gate.

Source diagnosis and required behavior are recorded in:
`docs/autonomous-village/2026-11-19-MANUAL-SIEGE-OBSERVATION-GATE-AND-BREACH.md`.

Confirmed source findings:
- `TraverseGoal` chooses a live combat target's Y (otherwise village center) and explicitly prefers `cavarHaciaAbajo` when that target is more than one block below. This explains why attackers can dig underfoot instead of using an existing breach; exact runtime trigger per zombie remains unverified.
- `DoubleGateBlock` is a 3×3 EntityBlock assembly. Its hinge cell has a block entity; mob navigation and `breakBlockAt` reject block entities, while the nine-cell cascade exists only in `playerWillDestroy`. Simply allowing the hinge or removing the block-entity guard is insufficient and unsafe.
- Existing `VillageGenerator.asegurarMuro` checks missing custom gate cells and can rebuild the perimeter, but it defers repair while ANY `AggressiveZombieEntity` remains in a broad radius. A stale/out-of-wave `IDX8` near the gate may therefore suppress restoration even after the real siege resolves.

Player's new design requirement supersedes the older gate comment: the siege must be able to destroy the custom gate as one atomic 3×3 breach, and the village must restore it after the real siege is safely resolved. Existing protection of arbitrary block entities and non-wall village structures must remain intact.

**No production code changed for this observation.** The current P0 static-only Harness checkpoint remains first. After it passes, implement/test atomic gate demolition, reachable-breach preference, correction of target-Y-only underfoot digging, and repair gating based on the active siege/wave rather than any nearby aggressive zombie. No runtime is authorized until static PASS and fresh explicit approval.

---

## Immediate work — Harness STATIC ONLY

1. Fast-forward-only sync to the current `feature/autonomous-village` branch tip, which must descend from production implementation commit `b41e9687a4be74d24a671340ac41b7e3f1817045`. Documentation-only handoff commits may follow it. Preserve all local/untracked work, backups, artifacts and worlds. Stop on divergence or overwrite risk.
2. Record the actual branch HEAD tested and verify the seven changed paths against the source blob SHAs in the implementation report.
3. Run:
   - `.\gradlew.bat compileJava --info -Pa2nDiagnostics=true -Pa2nPopulationQueryHarness=true -Pa2nTraceNav=true -Pa2nTraceGlobalSearch=true`
   - `.\gradlew.bat test --info -Pa2nDiagnostics=true -Pa2nPopulationQueryHarness=true -Pa2nTraceNav=true -Pa2nTraceGlobalSearch=true`
   - `python tools\lint_aldea.py --strict`
   - `git diff --check`
4. Confirm the new 5-assertion `NAV_LOCAL_OBJECTIVE_STEP_POLICY_TEST`, the extended 12-assertion `STAIR_BUILD_RESULT_TEST`, and all existing policy tests including `NAV_PLANNER_STATE_TEST` (54 assertions).
5. Record tested SHA, commands, exit codes, logs, source selection, worktree/untracked preservation and any failures. Harness must not modify production.
6. Stop after static validation regardless of PASS/FAIL and return the complete report.

**NO RUNTIME:** do not launch Minecraft, wrapper, runServer, A2, C4, Run2 or Full12K. Any new runtime requires fresh explicit authorization.

---

# HISTORICAL — 2026-11-19 A2 post-Phase55 forensic analysis

**Branch:** `feature/autonomous-village`
**Run analyzed:** `a2n-20261119-151818`
**Report:** `docs/autonomous-village/2026-11-19-A2-POST-PHASE55-FORENSIC-ANALYSIS.md`

- IDX3/5: 381 repeated `INC_STEP` for the same unusable objective; step cap is a counter/idempotence defect.
- IDX4: no-candidate resets 10-tick delay, producing endless CADENCE_WAIT; not the 64 cap.
- IDX7: `dy=+3` ascent rejected by descent-only build gate.
- IDX8: repeated caller cancellation + one 8000-budget exhaustion; exact caller not logged.
- Five restarts caused by one-block start changes; five survivors discarded administratively at Phase B end.
- Wrapper fails because array splatting binds named args positionally.
- No runtime; A2 OPEN.

---

# HISTORICAL — 2026-11-19 A2 Diagnostic Run1 post-Phase55

- JVM_TRACE confirmed both trace properties true.
- Fixture PASS: AABB=16, joins=16, 12 professionals, 8/8 spawn.
- A2 FAIL: 3/8 strict (IDX1/2/6), 3/8 perimeter, all 3 strict entrants died; C4 PASS.
- IDX3/5 hit local stair cap 64/64; IDX4 CADENCE/no candidate; IDX7 no placement; IDX8 still PLANNING.
- No watchdog. Authorization consumed; no Run2/Full12K.

---

# HISTORICAL — 2026-11-19 A2 Phase55 NavFeature removal static PASS

- Canonical harness selected; legacy untouched.
- NavFeature references eliminated (only a comment remains).
- Compile/test/lint/diff PASS; `NAV_PLANNER_STATE_TEST` 54 assertions.
- No runtime executed. A2 OPEN; any diagnostic run needs new explicit authorization.

---

# HISTORICAL — 2026-11-19 A2 Phase55 canonical harness (STATIC PENDING)
**Implementation report:** `docs/autonomous-village/2026-11-19-A2-PHASE55-REMOVE-OBSOLETE-NAVFEATURE-HARNESS-DEPENDENCY.md`
**Implementation report commit:** `20991bfaa05683de8c458035127e7edce7f12c0d`

## Last validation evidence

Harness run `phase55-routing-static-20261119-1400`:
- Gradle routing PASS: javac selected `tools/a2n/A2NavHarness.java`, not the legacy file.
- `compileJava` FAIL: seven missing-symbol errors for `NavFeature`.
- `gradlew test` FAIL at the same compile errors; `NAV_PLANNER_STATE_TEST` NOT RUN.
- Strict lint PASS; `git diff --check` PASS.
- No runtime, world or fixture modification. Harness left production untouched.

## Root cause and correction

The missing `NavFeature` was deliberately deleted in
`docs/autonomous-village/2026-11-15-NAVEXECUTOR-SINGLE-AUTHORITY-MIGRATION.md`, along with the old
`-Ddevilrpg.nav.custom=true` fallback to `AggressiveZombiePathPlanner`. The current architecture has one
movement authority: `AggressiveZombieEntity` constructs `NavExecutor` and ticks it on each server-side
`aiStep`. This is independently verified in current source. Do not recreate `NavFeature` or its old flag.

ChatGPT removed obsolete compile-time references from canonical `tools/a2n/A2NavHarness.java`:
- Raid log now says `navCustomEfectivo=true modo=NavExecutor-single-authority featureFlag=eliminado`.
- Trace header identifies `NavExecutor-single-authority`.
- No production Java, `NavPlanner.java`, gameplay behavior, budgets, policies, fixtures, worlds, A2/C4 criteria
  or Gradle routing changed.
- The legacy harness remains untouched.

Verified source blob after correction:
`914d26da4f9a553f43936812ddc303ed56a24243`.

## Next action — Harness STATIC ONLY

Fast-forward-only sync to the current remote tip containing source commit
`a029e4eb790109df94acb1e07f8cac52f8b88ff8`. Preserve local-only changes, untracked files, backups and worlds;
stop on divergence or overwrite risk.

Verify:
- canonical source blob `914d26da4f9a553f43936812ddc303ed56a24243` and no compile-time `NavFeature` /
  `customNavigation()` references;
- legacy harness blob `28ea2fb8ce970326c1157046dcb59e3d1cc5892d`;
- `NavPlanner.java` blob `5666e42693fe2e90dff1d2ac1004b59b9b62d7cd`;
- Gradle routing and wrapper unchanged.

Run exactly:
- `.\gradlew.bat compileJava --info -Pa2nDiagnostics=true -Pa2nPopulationQueryHarness=true -Pa2nTraceNav=true -Pa2nTraceGlobalSearch=true`
- `.\gradlew.bat test --info -Pa2nDiagnostics=true -Pa2nPopulationQueryHarness=true -Pa2nTraceNav=true -Pa2nTraceGlobalSearch=true`
- `python tools\lint_aldea.py --strict`
- `git diff --check`

Record exact tested SHA, commands, exit codes, test names/assertions (especially NAV_PLANNER_STATE_TEST, 54 assertions),
logs, source selection, worktree and untracked preservation. Verify NeoForge APIs used by the population fix.
Harness must not modify production source.

**STATIC ONLY. Do not launch Minecraft, wrapper, runServer, A2, C4, Run2 or Full12K.** Runtime authorization is
consumed. Stop after static validation regardless of result. A2 remains OPEN.

---

# HISTORICAL — 2026-11-19 A2 Phase55 canonical harness build routing (PENDING)
**Previous Harness result:** `phase55-population-static-20261119-1215` — BLOCKED before compile/test
**Implementation report:** `docs/autonomous-village/2026-11-19-A2-PHASE55-POPULATION-QUERY-BUILD-ROUTING.md` (report blob SHA `7e6b02b3f72a339ee98d27f797aa5d3a88cffb25`)

## Reconciliation

The tracked legacy source `src/main/java/com/chipoodle/devilrpg/debug/A2NavHarness.java` is intentionally
preserved; it contains 12 methods absent from the shorter canonical reconstruction, including BREAK runtime,
BREAK edge-excluded, and NAV backtrack scenarios. It must not be overwritten or deleted.

ChatGPT added an explicit Gradle source selector:

- `-Pa2nDiagnostics=true` enables diagnostic sources.
- `-Pa2nPopulationQueryHarness=true` selects `tools/a2n/A2NavHarness.java`, excludes the legacy
  `debug/A2NavHarness.java` only from this opted-in compilation, and includes `tools/a2n/` as a source root.
- Without the new selector, legacy diagnostic builds retain the existing source.
- Normal builds remain debug-excluded.

The Phase55 PowerShell wrapper now sets/restores both new Gradle selectors plus the two trace properties and
continues to set the actual server JVM trace flags. The ignored local launcher remains untouched.

## Changed files / commits

- `build.gradle` — `15314dd55abf0c83753f3e2356580269ba4c1929`
- `tools/a2n/lanzar-phase55-diagnostico.ps1` — `b399a0e657dd00392a643be2870711b047e14e16`
- `tools/a2n/LEEME.md` — `d291de1cbecb57bc45f3202a1a3a4c0820bc8e1b`,
  `61f3aecd662db713a449db0919f362f723db0c12`
- New implementation report — `8441818102f59c030f9a39ff2e3f6d13527bf95d`

No Java production source, `NavPlanner.java`, worlds, fixtures, navigation behavior, acceptance criteria,
budgets, OFFSETS, collision/support/protection rules, or A2/C4 logic changed. No build/test/lint command was
executed by ChatGPT.

## Next action — Harness STATIC ONLY on exact HEAD

1. Fast-forward-only sync to the current `feature/autonomous-village` tip (which must contain checkpoint base `84ae9ef341261ea8b97b90ee27af927aac769693`); preserve all local/untracked
   work and worlds. Stop on divergence or risk.
2. Verify the legacy tracked file still exists unchanged, canonical source blob remains
   `3205305a10a21ded066c03cb746908e94632e08d`, and `NavPlanner.java` remains
   `5666e42693fe2e90dff1d2ac1004b59b9b62d7cd`.
3. Run:
   - `.\gradlew.bat compileJava -Pa2nDiagnostics=true -Pa2nPopulationQueryHarness=true -Pa2nTraceNav=true -Pa2nTraceGlobalSearch=true`
   - `.\gradlew.bat test -Pa2nDiagnostics=true -Pa2nPopulationQueryHarness=true -Pa2nTraceNav=true -Pa2nTraceGlobalSearch=true`
   - `python tools\lint_aldea.py --strict`
   - `git diff --check`
4. Prove compile selected the canonical source and verify NeoForge 21.1.249 API compatibility. Record exact commands,
   exit codes, logs, tested SHA, worktree and untracked state. Harness must not modify production source.

**STATIC ONLY. Do not launch Minecraft, invoke the wrapper, runServer, A2, C4, Run2, or Full12K.** The previous
runtime authorization is consumed. After static validation, stop regardless of PASS/FAIL and report. A new
runtime requires fresh explicit user authorization.

A2 remains OPEN; no runtime retry is authorized.

---

# HISTORICAL — 2026-11-19 A2 Phase55 population census fix (PENDING)

## Implemented by ChatGPT

- `cdfcd638963a35045ab468250c1519673eb482f7`: A2 fixture captures exact Villager references from NeoForge `EntityJoinLevelEvent` during preGenerate/maintenance. The roster no longer relies on `getEntitiesOfClass(AABB)`; the AABB query remains as a diagnostic comparison.
- `4343753cfb829e1ff5b4585e6ef33dc9f8761ff2`: retained references are used for raid defense/job-site and worker audits; UUID lookup has a captured-reference fallback.
- `87f6e0875149bf6492b2a2349eca2513dce6d0b3`: census requires captured villagers to be alive, not removed, and tracked.
- `a62a0514a9893a016dd4e2d55a6441b468f77ccb` + `a45538bea8b90e31257b9bce0f675bef363aa990`: tracking accepts either `isAddedToLevel()` or exact `level.getEntity(UUID)` identity; per-UUID lookup visibility is logged.
- `d11cae8c53ec60f94ac5d6e3b5cf86318ea59e5e`: `build.gradle` forwards `-Pa2nTraceGlobalSearch=true` to the actual runServer JVM.
- `8aa7f1df340f9adf9fefcec21733130712909a6e` + `565d716b9c43845811b499ac53761a2f4512930e`: tracked PowerShell wrapper sets both `JDK_JAVA_OPTIONS` flags and Gradle `ORG_GRADLE_PROJECT_*` values, then delegates to the untouched local launcher.
- The harness logs effective `traceNav` / `traceGlobalSearch` at server startup and aborts raid mode before fixture setup if either is false.

No production navigation source, world, fixture geometry, acceptance criteria, budgets, OFFSETS, collision/support/protection rules or A2/C4 logic changed.

## Evidence boundary

The previous run proved that the AABB query omitted a Shepherd that was present alive in the saved disposable-world NBT. It did **not** establish why. The new event-based census uses retained object references and verifies their live tracking state, bypassing the AABB index for fixture roster creation while emitting diagnostics to compare the sources; it does not claim the underlying engine visibility anomaly is explained.

## Next action — Harness STATIC ONLY

Validate the exact current branch HEAD:

- `gradlew.bat compileJava` with the diagnostic source inclusion required by the workflow.
- `gradlew.bat test`.
- `python tools/lint_aldea.py --strict`.
- `git diff --check`.
- Confirm NeoForge 21.1.249 APIs compile: `EntityJoinLevelEvent`, `isAddedToLevel`, `areEntitiesLoaded`.
- Verify Gradle property mapping `-Pa2nTraceGlobalSearch=true` is passed to the server run config.
- Preserve all local/untracked files and worlds. Harness must not modify production source.

**STATIC ONLY. Do not launch Minecraft or run A2/C4/Full12K.** The previous runtime authorization is consumed. If static PASS, stop and return the report; another runtime requires fresh explicit user authorization. A2 remains OPEN.

---

# HISTORICAL — 2026-11-19 A2 Phase55 diagnostics static PASS

- Compile/test/lint/diff PASS; `NAV_PLANNER_STATE_TEST` 54 assertions OK.
- `NavPlanner.java` blob at HEAD == `10719ff8` implementation.
- Telemetry remains opt-in (`traceGlobalSearch` + `traceNav`), default off.
- No runtime executed. A2 OPEN; any runtime diagnostic needs new explicit authorization.

---

# HISTORICAL — 2026-11-19 A2 Phase55 opt-in first-expansion diagnostics (PENDING)
**Implementation report:** `docs/autonomous-village/2026-11-19-A2-PHASE55-GLOBAL-ASTAR-DIAGNOSTICS.md`

- ChatGPT implemented only opt-in diagnostics in `NavPlanner.java`; no navigation behavior or acceptance rule changed.
- Enable with both `-Ddevilrpg.a2n.traceNav=true` and `-Ddevilrpg.a2n.traceGlobalSearch=true`.
- First expansion logs each candidate's obstruction kind/rejection, fit/support/head-clear/protection, chunk-loaded state, block state, feet result and BREAK positions; summary reports candidates/enqueued.
- Lifecycle events: START, COMPLETE, CANCEL and parameter-change RESTART.
- Per-candidate logging is limited to the first graph expansion of each new search. No changes to OFFSETS, A* decisions, budgets, collision/support/protection or A2/C4.
- **Next: Harness STATIC ONLY** on exact SHA above: diagnostics compile/compileJava, `gradlew test`, strict lint, `git diff --check`; report exact SHA and outputs. Harness must not edit production.
- No runtime authorization: the single Phase55 Run1 authorization was consumed by `a2n-20261119-093456`. No A2 retry, Run2, standalone C4 or Full12K.
- A2 remains OPEN. Static validation is pending; ChatGPT did not execute tests.

---

# CURRENT CHECKPOINT — 2026-11-19 A2 Phase55 first-expansion forensics

**Branch:** `feature/autonomous-village`
**Run:** `a2n-20261119-093456` — read-only diagnosis complete
**Production SHA:** `11ff43cd338d7a6222a146a2ed642a5546fb2910`

- IDX3/IDX5 `exp=1` proven first-expansion failure: `aristas=56`, `encolados=0`.
- Both starts are 1×1 shafts; all eight adjacent columns solid. `OFFSETS` lacks a vertical-only `(0,0)`
  edge, so safe descent is not representable and OPEN empties.
- Exact per-candidate rejection enum mix is not logged; opt-in first-expansion telemetry specified.
- No runtime consumed. A2 OPEN; no retry/Run2/Full12K.

---

# HISTORICAL — 2026-11-19 A2 Phase55 runtime FAIL

- Fixture PASS: 289/289 chunks, 16 villagers/12 professionals, 8/8 spawn.
- A2 FAIL: 0/8 strict, 1/8 perimeter (idx6 t271); 8 alive, C4 FAIL because guards never fought.
- Incremental A* avoided watchdog (66 pending slices, 0 watchdog) but key global searches completed
  `exp=1/8000` with front exhausted; most attackers remained PLANNING.
- No CADENCE route-preserved event; no stair placement/traversal.
- One Run1 consumed; no retry. A2 OPEN; no Run2/Full12K.

---

# HISTORICAL — 2026-11-19 A2 Phase55 population NBT forensics

- NBT proof: all 12 workers spawned and survived. SHEPHERD `c690ddc5…` at `708,71,533` and MASON
  `c6ba9a5c…` at `694,71,511` are alive, health20, death0, persistent, inside the verifier AABB.
- The 03:19:08 `getEntitiesOfClass` population snapshot omitted them; exact query-visibility cause is
  unknown (no per-tick entity-section snapshot).
- Fixture spawn/profession logic is not implicated. Next: add read-only query diagnostics; no runtime
  without new authorization.
- A2 OPEN; no Run2/Full12K.

---

# HISTORICAL — 2026-11-19 A2 Phase55 fixture population source forensics
**Harness documentation HEAD at blocked report:** `0181bd4e42dfb8f9f70136c1bca4986a42fdbb4d`
**Source-forensics report:** `docs/autonomous-village/2026-11-19-A2-PHASE55-POPULATION-FORENSICS.md`

## Verified runtime facts

- Chunk loader: 289/289 READY in 1 tick.
- Fixture population gate: 14 villagers, 4 founders/guards, 10 professionals vs 12 expected; roster lacks SHEPHERD and MASON.
- Zero attackers spawned; no A2 result, no A* progression, no IDX5/IDX3 evidence, no watchdog.
- Static baseline remains PASS on production SHA `11ff43cd`: compile, Gradle tests, 54 `NAV_PLANNER_STATE_TEST` assertions, strict lint and diff-check.
- The one authorized A2 Run1 is consumed. No retry, Run2, standalone C4 or Full12K.

## Source-review correction

The four `NONE` professions described in the Harness report are **expected founder guards**, not four missing worker professions: `spawnGuardiasFundadores` creates four founders with null profession, and the gate classifies guards before professionals.

The actual mismatch is 4 founders + 10 professionals rather than 4 founders + 12 professionals. The missing roster entries map to worker slot 5 SHEPHERD (offset +47,0,0) and slot 11 MASON (offset +33,0,-22). This does not yet establish whether either worker failed to spawn, died/was removed, changed profession during maintenance, or fell outside the final query.

Source observability gap: `spawnVillagers` attempts all 12 slots, but `spawnOneVillager` returns void; `spawnVillagerAt` can return null on entity creation/insertion failure without a slot-specific failure log. `huecoLibre` also falls back to its original position if no clear two-block position is found. The report contains only the final population snapshot, not a before/after UUID/slot diff.

## Next action — Harness, read-only only

Inspect existing artifacts for `a2n-20261119-031255` only, following the detailed checklist in `2026-11-19-A2-PHASE55-POPULATION-FORENSICS.md`:

- Extract spawn, warning, death/suffocation/removal, profession-reset and maintenance logs.
- Determine whether SHEPHERD/MASON spawned and whether their entities later died/disappeared.
- If the existing disposable world is available and safe, inspect entity NBT read-only; do not load-and-save or mutate it.
- Return a per-slot table for all 12 worker slots, UUIDs, positions, profession/XP/age/health and terminal evidence; list the four expected founders separately.
- Mark missing evidence UNKNOWN. Do not infer a cause from the final roster alone.

**No Minecraft launch or runtime. No world edits. No production edits by Harness.** ChatGPT will implement any required production correction after the read-only evidence.

A2 remains OPEN. Phase55 runtime behavior remains unmeasured.

---

# HISTORICAL — 2026-11-19 A2 Phase55-R2 static PASS / Run1 authorized


**Branch:** `feature/autonomous-village`
**Validated production SHA:** `11ff43cd338d7a6222a146a2ed642a5546fb2910`
**Static report:** `docs/autonomous-village/2026-11-19-A2-PHASE55-R2-STATIC-VALIDATION.md`
**Runtime authorization:** explicit authorization received from the project owner on 2026-11-19 for exactly ONE A2 Run1.

## Verified state

- Phase55-R2 diagnostics compile, `gradlew test`, strict lint and diff-check: PASS on exact production SHA `11ff43cd`.
- `NAV_PLANNER_STATE_TEST`: OK, 54 assertions actually executed.
- Incremental strategic A*: 4 expansions and at most 8 OPEN pops per `Session.advance` slice; hard total global expansion budget unchanged.
- ChatGPT read the collaboration policy, this checkpoint, Harness workflow, continuation indexes, Phase55 implementation/static report, Phase54B fixture report and Phase54B-R1 blocked runtime report.
- ChatGPT inspected the live branch source. `NavGraphSearch.java`, `NavPlanner.java`, `NavExecutor.java` and `A2NavHarness.java` match their blobs at production SHA `11ff43cd`; no production change is needed before this validation.
- Phase54B non-blocking chunk fixture was previously validated at 289/289 chunks READY in 1 tick, 8/8 attackers spawned, wall/population checks PASS. Do not modify this fixture.
- Previous Phase54B-R1 runtime `a2n-20261119-011138` was BLOCKED by the synchronous global A* watchdog before A2 evaluation; it is not an A2 FAIL.

## Authorized next action — Harness owns execution

Harness must safely sync the current remote branch, preserve all local/untracked work and worlds, and verify the production sources still match `11ff43cd338d7a6222a146a2ed642a5546fb2910`. Then execute exactly ONE standard, automated/headless **A2 Run1** using the existing validated Phase54B fixture and normal A2 Run1 configuration.

Capture:
- Fixture readiness, wall/population verification and all 8 spawn/registration outcomes.
- Per-UUID `NAV_GLOBAL_SEARCH_PENDING` progression: tick, cumulative expansions, `slice=4`, frontier size; confirm monotonic progress across slices and that the search is not restarted.
- Runtime tick duration/watchdog outcome and total planning latency; record route completion, exhaustion, invalidation or timeout.
- No partial route, local waypoint or `MOVE_COMMAND` while that entity's global search is pending; after completion, record route summary and subsequent physical/local validation.
- IDX5 cadence-route-preservation trace, subsequent valid movement and unchanged cooldown/local failure counters, if that path is reached.
- IDX3 candidate/anchor/build lifecycle, actual physical stair placement and traversal, if reached. Do not infer missing events.
- Final A2 strict `DENTRO-PARED` entrants and perimeter contacts separately, per-index entry ticks/terminal reasons, bell/conquest evidence, and all raw log/artifact paths.

The implementation slice is 4 expansions / at most 8 OPEN pops per `Session.advance`; do not raise it. Existing total search budget and all navigation, collision, support, protection, landing, wall and acceptance rules remain unchanged. Pending trace is throttled to 20 ticks; report its actual sampling limits and do not claim unobserved per-tick values.

## Hard stop / exclusions

- Exactly one A2 Run1. Stop after it and publish the report, even if PASS.
- No retry, Run2, standalone C4, Full12K, or any other runtime scenario.
- No production source edits by Harness. Do not modify the Phase54B fixture or acceptance criteria.
- Use the established headless/automated path; no foreground Minecraft GUI or user intervention.
- If synchronization conflicts, local work/worlds are at risk, fixture verification fails, or the run is BLOCKED, stop without retry and document exact evidence.
- Preserve protected worlds and all local-only artifacts. ChatGPT will review the report and decide/implement any next correction.

A2 remains OPEN pending this single runtime result. Static PASS is not gameplay acceptance.

---

# HISTORICAL — 2026-11-19 A2 Phase55 compile correction (VALIDATED IN PHASE55-R2)


**Branch:** `feature/autonomous-village`
**Corrected production SHA:** `11ff43cd338d7a6222a146a2ed642a5546fb2910`
**Correction commit:** `11ff43cd338d7a6222a146a2ed642a5546fb2910`
**Previous failing tested SHA:** `9966f807b2fbb13552545cdd181f2f034c7ecbaa`
**Previous Harness report:** `docs/autonomous-village/2026-11-19-A2-PHASE55-STATIC-VALIDATION.md`
**Implementation report:** `docs/autonomous-village/2026-11-19-A2-PHASE55-INCREMENTAL-GLOBAL-ASTAR.md`

Harness static validation found two Java compile errors in `NavPlanner.advanceGlobalSearch`: local `BlockPos state` declarations redeclared the method parameter `GlobalSearchState state`. ChatGPT renamed exactly those two locals and their immediate `routePosition` references to `routeState`. Commit diff was reviewed: only `NavPlanner.java`, four changed lines (two declarations and two references). No algorithm, budgets, tests, collision, support, protection or acceptance logic changed.

**Historical status: FIX PUBLISHED — STATIC VALIDATION PASS in Phase55-R2.** Harness later confirmed compile, tests, lint and diff-check on the corrected SHA; see the current checkpoint and R2 report.

**Harness next — STATIC ONLY on exact SHA `11ff43cd338d7a6222a146a2ed642a5546fb2910`:**
1. Safely fast-forward and preserve local/untracked work and worlds.
2. Verify exact tested SHA and inspect the one-file correction diff.
3. Run diagnostics compile, `gradlew test`, strict lint, and `git diff --check`.
4. Confirm `NAV_PLANNER_STATE_TEST` executes; report its actual output and assertion count (51 source assertions were authored previously, but were not executed in the failed run).
5. Publish a documentation-only validation report and update handoffs. Harness must not alter production.

No Minecraft, A2 Run1, C4, Run2 or Full12K. This correction does not grant runtime authorization. A2 remains OPEN.

---

---

# HISTORICAL — 2026-11-19 A2 Phase55 incremental global A* (PENDING HARNESS)


**Branch:** `feature/autonomous-village`
**Production implementation SHA:** `9966f807b2fbb13552545cdd181f2f034c7ecbaa`
**Current implementation report:** `docs/autonomous-village/2026-11-19-A2-PHASE55-INCREMENTAL-GLOBAL-ASTAR.md`
**Previous runtime evidence:** `a2n-20261119-011138`, BLOCKED by global-planner watchdog after 8/8 spawn.

Phase55 implements resumable A*:
- `NavGraphSearch.Session` retains OPEN/CLOSED, G scores, predecessor and route metadata across slices.
- Strategic `NavPlanner.planGlobalIncremental` advances at 4 expansions / max 8 OPEN pops per executor per tick.
- Existing hard total global expansion budget is unchanged (default 8,000; existing property clamp 8,000–32,000).
- `NavExecutor` owns the search handle, remains PLANNING while pending, emits no partial route/movement and consumes no local stair failure counters.
- Synchronous `planGlobal` compatibility and exact `planExact` path remain synchronous.
- `NavPlannerStateTest` now includes incremental/synchronous route equivalence, slice ceiling, no partial result and hard total budget assertions.

**Not validated yet:** ChatGPT reviewed source only. No Gradle, diagnostics compile, lint, diff-check or runtime was executed by ChatGPT.

**Harness next — STATIC ONLY:**
1. Sync safely and preserve local/untracked work and worlds.
2. Verify branch HEAD includes implementation SHA above and inspect the four-file diff.
3. Run diagnostics compile, `gradlew test` (confirm `NAV_PLANNER_STATE_TEST` includes the new assertions), `lint_aldea.py --strict`, and `git diff --check`.
4. Report exact tested SHA, test assertion count and outputs. Harness must not modify production.
5. Do not start Minecraft, A2 Run1, C4, Run2 or Full12K. A separate runtime authorization is required after static review.

Runtime review after later authorization must capture per-tick pending slices, monotonic expansion progress, no movement from partial routes, total completion latency, tick duration/watchdog, route validity and IDX5/IDX3 evidence. A2 remains OPEN. Phase54B fixture remains validated and must not be changed.

---

# HISTORICAL — 2026-11-19 A2 Phase 54B-R1 strict timeout


**Production SHA:** `656ce7d0f6182fd15e0b1bbb0bd6684c180bd0e6`.
**Current report:** `2026-11-19-A2-PHASE54B-FIXTURE-IMPLEMENTATION.md` (addendum R1).
**Previous HEAD:** `a868991755eef4f1464a507c31713723a0266f87`.

- Fixture: 289 non-blocking FORCED tickets + `hasChunkAt` polling; **timeout `now >= deadline` is checked
  before READY**, so completion at/after the deadline cannot spawn. Timeout releases tickets and closes
  INVALIDO.
- Static PASS; navigation/entity production unchanged; no runtime executed.
- Need explicit authorization for one A2 Run1 on `656ce7d0`. A2 OPEN; no Run2/Full12K.

---

# HISTORICAL — 2026-11-18 A2 Phase 54A fixture forensics


**Production SHA:** `656ce7d0f6182fd15e0b1bbb0bd6684c180bd0e6`.
**Current report:** `2026-11-18-A2-PHASE54A-FIXTURE-FORENSICS.md`.
**Previous blocked run:** `a2n-20261118-233308`.
**HEAD:** `605426b2c846bc3deac0db670af234f48afa4c2b`.

- Root cause: 289 synchronous `setChunkForced` calls (each adds ticket + blocking `getChunk`) in one
  `ServerTickEvent.Pre`; cold generation exceeded the 60 s watchdog. The loop completed after the
  watchdog (`C4 CHUNKS forced=289` at 23:40:19).
- Recommended: pre-generated disposable world + non-blocking ticket/wait phase + timeout; no spawn
  until fixture verified.
- A2 remains OPEN; no Run2/Full12K until the fixture is fixed and a new Run1 is authorized.

---

# HISTORICAL — 2026-11-18 A2 Phase 53 validation BLOCKED

**Production SHA:** `656ce7d0f6182fd15e0b1bbb0bd6684c180bd0e6`.
**Current report:** `2026-11-18-A2-PHASE53-VALIDATION.md`.
**RUN_ID:** `a2n-20261118-233308` (BLOCKED: fixture chunk-force watchdog).
**HEAD:** `605426b2c846bc3deac0db670af234f48afa4c2b`.

- Static PASS on exact production SHA; both stair tests 8/6.
- A2 Run1 crashed in `A2NavHarness.prepararRaidFixture`/`setChunkForced` before any attacker.
- No IDX5/CADENCE route evidence; `INSUFFICIENT_EVIDENCE`.
- A2 OPEN; no Run2/Full12K. Need fixture stabilization and a new authorized Run1.

---

# HISTORICAL — 2026-11-18 A2 Phase 53 route preservation


**Production SHA:** `656ce7d0f6182fd15e0b1bbb0bd6684c180bd0e6` (parent `ea21466a0cc7cc2671f5439cd5ff7bbaeecd6d9e`).
**Implementation report:** `2026-11-18-A2-PHASE53-CADENCE-ROUTE-PRESERVATION.md`.
**Status:** IMPLEMENTED — PENDING HARNESS VALIDATION.

- Phase52 proved IDX5's regression: `CADENCE_WAIT` returned null after a valid global waypoint had been selected, suppressing the t3 DROP move; direct-mission fallback had the same early-return pattern.
- Phase53 removes those two route-discarding returns. The stair attempt remains deferred, but the directly reachable mission or already validated global waypoint is preserved. New trace: `A2_STAIR_CADENCE_ROUTE_PRESERVED`.
- Only `NavExecutor.java` changed in production. No tests, Gradle, lint, diagnostics compile, or runtime were run by ChatGPT.
- Harness must validate this exact SHA: static gates first; if PASS, A2 Run1 only. Verify preserved trace → valid MOVE_COMMAND for IDX5 and unchanged counters during cooldown.
- IDX3 all-solid candidate geometry remains a separate open issue. Monotonic anchor remains runtime-unvalidated until a physical stair is placed and traversed.
- A2 OPEN. No Run2; no Full12K until five consecutive 8/8 strict `DENTRO-PARED` runs. No Phase41/44/46 changes or budget/safety relaxations.

---

# HISTORICAL — 2026-11-18 A2 Phase 52 forensics

**Production SHA:** `ea21466a0cc7cc2671f5439cd5ff7bbaeecd6d9e`.
**Current report:** `2026-11-18-A2-PHASE52-STAIR-IDX5-FORENSICS.md`.
**RUN_ID:** `a2n-20261118-225649` (2/8 strict, C4 PASS `[1,0,0]`).

- IDX3: 397 builder calls, 380 cooldowns, 2,340 candidates, **all rejected by occupied terrain**
  (`celdaAire=false`); 0 placements/traversals. Not an anchor loop.
- IDX5 regression: at t2 Phase50 returned NO_PROGRESS and moved at t3; Phase51 returns CADENCE_WAIT,
  defers planning, and issues **zero MOVE_COMMAND**. Causal link confirmed.
- Monotonic anchor remains runtime-unvalidated (no physical stair).
- A2 OPEN at 2/8; no Run2/Full12K.

---

# HISTORICAL — 2026-11-18 A2 Phase 51 validation (FAIL)


**Production SHA:** `ea21466a0cc7cc2671f5439cd5ff7bbaeecd6d9e`.
**Current report:** `2026-11-18-A2-PHASE51-VALIDATION.md`.
**RUN_ID:** `a2n-20261118-215530` (2/8 strict, C4 PASS `[1,0,0]`).

- Static PASS; both policy tests run in normal Gradle gate (8/6).
- CADENCE_WAIT validated: 3595 cooldowns, 3542 `A2_LOCAL_STAIR_WAIT`, counters unchanged.
- Monotonic anchor NOT exercised: 0 constructions/traversals/ANCHOR_REFRESH. `INSUFFICIENT_EVIDENCE`.
- A2 regressed 3/8 -> 2/8; IDX5 lost its entry. A2 OPEN.

---

# HISTORICAL — 2026-11-18 A2 Phase 51 (PENDING HARNESS)


**Production implementation SHA:** `ea21466a0cc7cc2671f5439cd5ff7bbaeecd6d9e`.
**Implementation report:** `docs/autonomous-village/2026-11-18-A2-PHASE51-STAIR-WIRING-FIX.md`.
**Previous validation:** Phase50 `a2n-20261118-212254` — FAIL, 3/8 strict, C4 PASS [1,0,0].

- Phase51 wires `NavStairAnchorPolicy.refresh(previous, supportBelow, hasTraversedStair)` into
  `AggressiveZombieEntity`; post-traversal candidates are defensively required to be strictly below
  the traversed anchor.
- The builder now returns `CADENCE_WAIT` only when it actually decrements the cooldown. All three
  executor call paths preserve that result; `A2_LOCAL_STAIR_WAIT` is emitted and local step/failure
  counters are not consumed. Plan-level waits defer the next attempt by two ticks.
- Other budget-fallback outcomes retain their prior behavior; only `CADENCE_WAIT` updates the
  executor wait state.
- `NavStairAnchorPolicyTest` (8 assertions) and `StairBuildResultTest` (6 assertions) are now
  registered in the normal `policyTest` gate; `gradlew test` depends on that gate.
- **PENDING HARNESS:** validate exact SHA above. Static checks first; if all pass, A2 Run1 only.
  Preserve local/untracked work and worlds; Harness must not modify production.
- Phase41/44/46 and all budgets/safety predicates remain unchanged.
- A2 remains OPEN at 3/8 strict; C4 last PASS [1,0,0]. IDX4 horizontal-zero remains
  INSUFFICIENT_EVIDENCE. No Run2/Full12K until five consecutive 8/8 strict runs.

---

# HISTORICAL — 2026-11-18 A2 Phase 50 (PENDING HARNESS)


**Production SHA:** `f7a919c2ececcf9c745e5e95a8f141ee124ca25e`.
**Previous production SHA:** `9d6709f551f394e0ac7be69160c2aa46419d8058`.
**Implementation report:** `2026-11-18-A2-PHASE50-MONOTONIC-STAIR-ANCHOR.md`.

- Phase49A proved IDX3's anchor refresh overwrote traversed `607,93` with higher support `607,94`, recreating the same stair.
- Phase50 preserves the anchor against upward refresh, permits same-level horizontal/downward refresh, and rejects any later stair candidate not strictly below the anchor.
- Added `CADENCE_WAIT`: cooldown returns defer the tick without consuming local step or failure counters.
- Added `NavStairAnchorPolicyTest` (8 assertions); extended `StairBuildResultTest` to 6 assertions.
- **PENDING HARNESS:** static checks first; if they pass, A2 Run1 only on exact SHA above. Harness must not modify production.
- Phase41/44/46 and all budgets remain unchanged. IDX4 horizontal-zero still lacks an approved fixture.
- Latest runtime: `a2n-20261118-172804`, A2 3/8 strict, C4 PASS `[1,0,0]`. A2 OPEN.
- No Run2/Full12K until five consecutive 8/8 strict runs.

---

# HISTORICAL — 2026-11-18 A2 Phase 49A stair instrumentation


**Production implementation:** `9d6709f551f394e0ac7be69160c2aa46419d8058` (instrumentation only).
**Previous behavioral baseline:** `e1530ab30591a26237d9ae64c1e9cfefbcbb27f2`.
**Report:** `2026-11-18-A2-PHASE49A-STAIR-DIAGNOSTIC-INSTRUMENTATION.md`.

- Phase48A corrected Phase47: fallback returns on `NO_PROGRESS` before pending-waypoint lookup.
- Phase49A adds tick/cooldown/anchor/candidate traces only; no behavioral predicates or budgets changed.
- Enable `-Ddevilrpg.a2n.traceStair=true -Ddevilrpg.a2n.traceStairCandidates=true` for A2 diagnostics.
- Exact C→next-step cause remains OPEN pending Harness runtime evidence.
- IDX4 horizontal-zero remains INSUFFICIENT_EVIDENCE; no approved deterministic fixture is committed.
- A2 last measured 4/8 strict; C4 last PASS [1,0,0]. No Run2/Full12K until five consecutive 8/8 strict runs.

---

# HISTORICAL — 2026-11-18 A2 Phase 47 forensics


**Production SHA:** `e1530ab30591a26237d9ae64c1e9cfefbcbb27f2`.
**Current report:** `2026-11-18-A2-PHASE47-FORENSICS.md`.
**Previous validation:** `2026-11-18-A2-PHASE46-VALIDATION.md`.

- IDX3 stair root cause demonstrated: 20 verified placements and 20 `ESCALON-TRAVESADO`; traversal
  confirmation clears the pending stair before fallback promotion, so the same-tick fallback returns null.
- IDX4 horizontal-zero runtime remains INSUFFICIENT_EVIDENCE: no committed deterministic fixture and the
  geometry did not occur in `a2n-20261118-163717`.
- A2 OPEN at 4/8 strict; C4 PASS `[1,0,0]`. No Run2/Full12K until five consecutive 8/8 strict.

---

# HISTORICAL — 2026-11-18 A2 Phase 46 validation


**Production SHA:** `e1530ab30591a26237d9ae64c1e9cfefbcbb27f2`.
**Current report:** `2026-11-18-A2-PHASE46-VALIDATION.md`.
**Implementation report:** `2026-11-18-A2-PHASE46-VERTICAL-ONLY-DROP-FIX.md`.
**Previous forensics:** `2026-11-18-A2-PHASE45-IDX3-IDX4-FORENSICS.md`.

- Phase46 static PASS (`NAV_DROP_EDGE_STEP_POLICY_TEST` 16 assertions). A2 `a2n-20261118-163717` = 4/8
  strict (idx1, idx2, idx5, idx6), C4 PASS `[1,0,0]`; A2 OPEN.
- The exact IDX4 vertical-only geometry did not recur, so its runtime path remains INSUFFICIENT_EVIDENCE.
- IDX3 trace: `ACCESS_CLEARED`/`NO_PROGRESS`, 20 `STAIR_PLACED` outcomes and pending stairs, but fallback
  `result=null`; exact promotion to route not logged.
- No Run2/Full12K until five consecutive 8/8 strict.

---

# HISTORICAL — 2026-11-18 A2 Phase 46 vertical-only DROP fix


**Production baseline:** `61b39793b5e5fd6f747e9040c888ba32662efb2d`.
**Report:** `2026-11-18-A2-PHASE46-VERTICAL-ONLY-DROP-FIX.md`.
**Previous forensics:** `2026-11-18-A2-PHASE45-IDX3-IDX4-FORENSICS.md`.

- Phase46 production/test change is implemented but not validated; run static checks first.
- Expected `NAV_DROP_EDGE_STEP_POLICY_TEST: OK (16 assertions)`.
- A2 remains OPEN at 3/8 strict (`a2n-20261118-145308`); C4 last PASS `[2,0,0]`.
- Phase45 IDX4: vertical-only DROP, distance 0. Phase46 permits the existing bounded MoveControl actuator
  to attempt support clearance; landing still requires natural descent and physical confirmation.
- Phase45 IDX3: local BUILD/STEP cycle remains unresolved. Enable `-Ddevilrpg.a2n.traceStair=true`
  on next A2 Run1 to capture the missing builder lifecycle; do not change budgets.
- Phase44 approach ownership and Phase41 actuator lifecycle remain frozen; only zero-distance admission
  is extended. Phase29/31/34/36 unchanged.
- No Run2 or Full12K until five consecutive 8/8 strict runs. Harness must not modify production.

---

# HISTORICAL — 2026-11-18 A2 Phase 45 IDX3/IDX4 forensics

**Production SHA:** `ed31b815193aa4fcde0b088f1a6d110270ba4a9d`.
**Current report:** `2026-11-18-A2-PHASE45-IDX3-IDX4-FORENSICS.md`.
**Previous validation:** `2026-11-18-A2-PHASE44-VALIDATION.md`.

- Phase44/41 contracts remain frozen and validated.
- Phase45: IDX3 is a local BUILD/step objective cycle with fallback `null` (64/64, 10/10); IDX4 is a
  vertical-only DROP at `597,79,499` → `597,78,499`, outside Phase41's horizontal-distance>0 activation.
- A2 OPEN at 3/8 strict (`a2n-20261118-145308`); C4 PASS `[2,0,0]`.
- No Run2/Full12K until five consecutive 8/8 strict.

---

# HISTORICAL — 2026-11-18 A2 Phase 44 non-adjacent DROP approach owner


**Production implementation SHA:** `ed31b815193aa4fcde0b088f1a6d110270ba4a9d`.
**Implementation parent:** `793816686e4373d4b581264468f2ee92ce431156`.
**Current report:** `2026-11-18-A2-PHASE44-VALIDATION.md`.
**Implementation report:** `2026-11-18-A2-PHASE44-NON-ADJACENT-DROP-APPROACH-OWNER.md`.
**Previous forensic report:** `2026-11-18-A2-PHASE43-NON-ADJACENT-DROP-FORENSICS.md`.

- Phase43 proved the non-adjacent DROP approach can lose movement ownership after Navigation returns a completed one-node path.
- Phase44 adds a bounded DROP-only Navigation → MoveControl approach owner. Navigation retains control while progressing; completed path or >20 no-progress ticks transfers to MoveControl.
- MoveControl advances only toward the already validated supported waypoint. Waypoint safety is rechecked each tick; arrival requires exact block occupancy, grounded state and valid support/AABB fit.
- Owner bounds: >80 total ticks or >20 no-progress ticks aborts safely to OBSTRUCTED. No planner budgets, safety predicates, landing tolerances or Phase29/31/34/36/41 behavior changed.
- New policy test: `NAV_DROP_APPROACH_OWNERSHIP_POLICY_TEST` (13 assertions), registered in `gradlew test`; **not run by ChatGPT**.
- **HARNESS VALIDATION COMPLETE** on `ed31b815`: static PASS; A2 Run1 `a2n-20261118-145308` = 3/8 strict (idx1 t559, idx5 t730, idx6 t650), C4 PASS `[2,0,0]`. Ownership chain Navigation→MoveControl→Phase41 landing validated for IDX3/4/5. A2 remains OPEN.
- A2 remains **OPEN**. Five consecutive 8/8 strict runs remain the gate before Run2/Full12K.
- Production commits: `b4f53966f7336d997ace224660d1a5cb892e2786` (initial owner); `5b71f063798fc0fd50be4dd2b4d3d5c58041262a` (lifecycle hardening); `ed31b815193aa4fcde0b088f1a6d110270ba4a9d` (Navigation release on every owner clear).
- Harness remains execution/evidence owner; it must not modify production.

---

# HISTORICAL — 2026-11-18 A2 Phase 43 non-adjacent DROP approach/landing

**Production code checkpoint:** `4379dbc250856b292b6cc2e3703b6aaf3bc8022b`.
**Forensic source HEAD:** `b624546c8e8174092419bd8d3022845e1b10ae4c`.
**Report:** `2026-11-18-A2-PHASE43-NON-ADJACENT-DROP-FORENSICS.md`.

- IDX3/5 froze short of the supported waypoint with a one-node completed path and no movement owner; each exhausted 8/8 replans.
- IDX4's later non-adjacent landing at `577,111,522` had fit/support true but remained outside physical landing tolerance, with no movement owner toward the landing.
- Phase41 edge-step was not involved and no regression was demonstrated. Missing immediate post-`moveTo` path result remains a forensic limitation.
- Phase44 is the implementation response; see current checkpoint above. A2 remains OPEN.

---

# HISTORICAL — 2026-11-18 A2 Phase 42 remaining non-entrants


**Production code checkpoint:** `4379dbc250856b292b6cc2e3703b6aaf3bc8022b`.
**Branch HEAD:** `747826227a9a6bee9c29cf65cc34f99cb55f3003`.
**Current report:** `2026-11-18-A2-PHASE42-REMAINING-NON-ENTRANTS-FORENSIC.md`.
**Previous edge-step fix:** `2026-11-18-A2-PHASE41-DROP-EDGE-STEP-FIX.md`.

- Phase 42 analyzed `a2n-20261118-140906` (A2 2/8 strict, C4 PASS `[2,0,0]`). All six non-entrants have
  independent causes: IDX2 source recovery, IDX3/5 DROP-approach replans, IDX4 later non-adjacent DROP
  landing, IDX7 BUILD budget, IDX8 step/local budget.
- Phase 41 edge-step is not a regression: IDX4 landed at t24 and IDX8 at t279 before their later blockers.
- Next diagnostic priority: non-adjacent DROP landing/approach (IDX3/5 and later IDX4); do not reopen the
  adjacent edge-step.
- A2 remains OPEN; no Run 2; no 12K before five consecutive 8/8 strict.

---

# HISTORICAL — 2026-11-17 ranked AABB DROP source selection (Phase 26)


**Production code checkpoint:** `a795c33d03678e2a12d066645e5dbc927d7f3efb`.
**Detailed report:** `2026-11-17-A2-GROUNDED-SOURCE-SELECTION-PHASE26.md`.

- Phase 25 tested `011373d0b3423b188611867d7f4751ab2ac88c66`: static PASS, A2 Run 1 FAIL 3/8 perimeter and 3/8 strict; C4 PASS `[1,0,0]`. No Run 2/Full 12K.
- Phase 25 emitted 77 `DROP_TAKEOFF_UNSUPPORTED_SOURCE_RECOVERY`, zero source snap/replan; IDX4 UUID `03df487a-ff61-482c-9407-ed5cdd0d1b5d` failed at `567,122,534` with grounded=true, feetValid=false, support=false, realAabbFits=true.
- Root cause in the resolver contract: `uniqueAdjacentCandidate` considered only four cardinal cells at the same Y and returned null when more than one candidate was physically valid. It could also miss a valid diagonal overlap. Thus a set of safe alternatives was treated as a dead-end.
- New `NavSourceCellPolicy.bestAdjacentCandidate` evaluates all eight same-Y neighbors with positive real-AABB horizontal overlap. The caller still requires `esPieValido` (including protection, feet/head clearance and solid support), explicit support, and `fitsAtCellCenter` for the translated real AABB.
- Deterministic ranking: greatest actual horizontal overlap area, then nearest candidate center to the mob's current X/Z, then lexicographic X/Z tie-break. No candidate is accepted on proximity alone. The executor uses this selector in both grounded source recovery paths and retains horizontal MoveControl snap plus physical occupancy verification before replanning.
- Source-cell policy tests expected: 14 assertions (previous 10 + 4 covering multi-candidate deterministic selection, overlap ranking, diagonal-only candidate, and no-safe-candidate rejection). DROP take-off policy remains 51 assertions.
- **PENDING HARNESS:** safely sync the live branch HEAD (resolve it from Git; the handoff documentation will be a descendant of this code checkpoint), preserve local/untracked files and worlds. Run Gradle tests, strict lint, diff-check, and diagnostics compile. Confirm source-cell policy 14 and DROP take-off 51 assertions.
- If static validation passes, execute A2 Run 1 only. Inspect candidate selection and snap/replan for IDX4 and the former blocked attackers. Confirm selected source has support, valid feet, protection clearance and centered real-AABB fit; confirm actual physical snap before route planning.
- If no candidate is selected, capture each of the eight neighbors' overlap, chunk-loaded, protected, feet-valid, support and translated-AABB-fit predicates. Do not widen search vertically, invent a source, or weaken safety predicates without a separate evidence-backed design.
- No Run 2 unless Run 1 is 8/8 strict. No Full 12K until five consecutive 8/8 strict runs. No budget increases or relaxed support, collision, protection, headroom or landing criteria.
- A2 remains OPEN. C4 last PASS [1,0,0], save/reload OPEN. IDX7/IDX8 remain independent. Original worlds and local artifacts protected. Harness must not modify production.
- ChatGPT has not executed Gradle tests, lint, diagnostics compile, or Minecraft runtime.

---

# CURRENT CHECKPOINT — 2026-11-17 grounded invalid DROP source recovery (PENDING HARNESS)

**Code checkpoint:** `e80f99d5acd4bf987524d4ab5d5a79ad5392fdd6` (the handoff documentation is committed afterward; always sync the live branch HEAD).
**Production code checkpoint:** `e80f99d5acd4bf987524d4ab5d5a79ad5392fdd6`.
**Detailed report:** `2026-11-17-A2-GROUNDED-INVALID-DROP-SOURCE-RECOVERY-FIX.md`.

- Phase 24 tested `37c0aa702b44d94c6d5db506d023ec65d1b8`: A2 FAIL 1/8 perimeter and 1/8 strict; 2,102 unsupported-source WAIT events. The dominant state was grounded with invalid feet/support but a fitting real AABB.
- Root cause: grounded-invalid source bypassed the existing AABB source resolver and fell into the airborne WAIT branch. It now snaps only to a unique cardinal same-Y supported cell overlapped by the real AABB, using horizontal MoveControl, then replans from the physically verified source.
- If no unique source exists or the snap cannot be physically completed within 80 ticks, the executor emits an explicit failure and fails closed; no infinite wait loop.
- A missing `plannedFrom` can no longer bypass DROP origin admission: the live cell is accepted only if grounded, valid, supported and real-AABB fitting; otherwise source recovery/wait occurs.
- `DROP_START` now logs originPlan and physical source predicates for IDX4 forensic diagnosis.
- Policy test expected count is now 51 assertions (47 + 4). Tests authored, **not executed by ChatGPT**.
- **PENDING HARNESS:** sync exact HEAD above; run Gradle tests, strict lint, diff-check and diagnostics compile first. Confirm 51 assertions. If static PASS, A2 Run 1 only.
- Capture source recovery/snap/replan events for the seven blocked entrants and new DROP_START origin fields plus landing/cursor events for IDX4 UUID `bbadffa7-09c6-49fa-8adf-c1cd118e30f5`.
- No Run 2 unless Run 1 is 8/8 strict. No Full 12K until five consecutive 8/8 strict runs. No budget increases or relaxed geometry/support/protection/landing criteria.
- A2 remains OPEN. C4 last PASS [1,0,0], save/reload OPEN. IDX7/IDX8 remain independent. Original worlds/artifacts protected. Harness must not modify production.
- ChatGPT has not run tests, lint, diagnostics compile, or Minecraft runtime.

---

# CURRENT CHECKPOINT — 2026-11-17 IDX4 unsupported DROP take-off guard (PENDING HARNESS)

**This checkpoint supersedes the Phase 23 immediate-work instructions below. Historical results remain unchanged.**

- Phase 23 established that planned take-off `589,96,522` is unsupported; the mob later landed at supported `589,93,522`, while the requested landing `589,95,521` had no `DROP_DONE` or cursor advance.
- Source review found coordinate-only take-off admission: `origenFisicamenteAlcanzado` did not require grounded state, valid feet, support, or actual AABB fit.
- ChatGPT added a runtime admission overload requiring grounded + valid feet + support + actual AABB fit, and uses it in both DROP execution and descent validation.
- If the planned take-off itself is unsupported, the executor now refuses the DROP. It waits while airborne; once the mob is grounded in a valid, supported, fitting live cell, it discards the stale DROP route/cache and replans the strategic route from that actual source.
- New traces: `DROP_TAKEOFF_UNSUPPORTED_WAIT` and `DROP_TAKEOFF_UNSUPPORTED_REPLAN`.
- Added four policy assertions; expected `NAV_DROP_TAKEOFF_POLICY_TEST: OK (47 assertions)`.
- Report: `2026-11-17-IDX4-UNSUPPORTED-TAKEOFF-REPLAN-FIX.md`.
- Implementation commits: policy `59f94193`; test `3ba86c0c`; executor `91aff8df`, `b166fd37`, `c17ec47e`.
- **Current implementation HEAD before handoff docs:** `c17ec47e7277a687fa428841d64ca8c8089e68c1`. Documentation commits may advance it; always fetch live HEAD before sync.
- **PENDING HARNESS:** sync exact live HEAD safely; static tests/lint/diff/diagnostics compile first; if static passes, A2 Run 1 only. Capture both new traces plus DROP_START/LANDING_PROGRESS/DONE/CURSOR_ADVANCE.
- No Run 2 unless 8/8 strict; no 12k until five consecutive 8/8 strict. No budget increase or weakened geometry/support/protection/landing criteria.
- A2 remains OPEN. C4 last observed PASS [1,0,0], save/reload OPEN. IDX7/IDX8 remain independent and untouched. Original worlds and local artifacts remain protected.
- ChatGPT has not executed tests, lint, diagnostics compile, or Minecraft runtime.

---

# CURRENT CHECKPOINT — 2026-11-17 IDX4 Phase 23 targeted forensic instrumentation

**This section supersedes older immediate-work statements below. Historical entries remain unchanged.**

- Phase 22 read-only forensic extraction confirms the exact recovery A* expands `589,95,521`; the candidate `589,95,522` is generated but rejected inside `validarArista`. Exact rejection reason remains UNKNOWN because no candidate-level geometry/policy evidence was recorded.
- The same run separately confirms that DROP landing `589,95,521` receives commands but has no verified physical landing, no matching `DROP_DONE`, and no cursor advance. The earlier `DROP_DONE` for `589,93,522` is a different route cycle and must not be counted.
- ChatGPT added sparse, opt-in-only diagnostics without changing movement semantics:
  - `NavPlanner.java`: `DROP_TAKEOFF_EXACT_EDGE_DIAG` captures the exact one-block-below-goal candidate, edge rejection enum, transition, feet values, protected status, fit/support/headroom and cell snapshot.
  - `NavExecutor.java`: `DROP_LANDING_PROGRESS` records physical landing predicates every 10 ticks; `DROP_CURSOR_ADVANCE` records cursor advancement only after the existing physical arrival check succeeds.
- Commits: planner `81890f7e80f2281481b479968d149437f59e9346`; executor `f43249eabda633569277ee73fa64835273a558e8`.
- Detailed instructions: `2026-11-17-IDX4-PHASE23-FORENSIC-INSTRUMENTATION.md`.
- **PENDING HARNESS**: static validation first on exact live HEAD, then A2 Run 1 only if static passes. No Run 2 unless 8/8 strict; no 12k until five consecutive 8/8 strict.
- A2 remains OPEN. No budget increase or weakened collision/support/headroom/protection/landing conditions. IDX7/IDX8 remain independent. C4 save/reload OPEN.

---

# CURRENT CHECKPOINT — 2026-11-17 IDX4 AABB source recovery

**This section supersedes older "Immediate work" statements below.** Historical entries remain unchanged.

- Forensic root cause confirmed in `2026-11-17-IDX4-GROUNDED-INVALID-FORENSICS.md`: mob AABB spans Z=507.66..508.26 and physically rests on cobblestone (593,86,508), while integer blockPosition=(593,87,507) checks air below at (593,86,507).
- ChatGPT implementation published through production checkpoint `b02affb19eb8e37824682090ba99f793a04aea94`.
- New source resolver selects exactly one cardinal same-Y supported cell overlapped by the actual AABB, validates the actual translated AABB at candidate center, then issues bounded horizontal MoveControl only. It requires physical center occupancy and rechecks feet/support/current-AABB fit before A*.
- Recovery route now permits at most one planner-validated DROP of exactly one block, because resolved source (593,87,508) is one block above original take-off (593,86,507). It rejects longer/multiple drops and all destructive/build/bridge transitions. Temporary route start is saved/restored so the recovery DROP resolves the correct origin.
- Added `NavSourceCellPolicyTest` (10 assertions); `NavDropTakeoffPolicyTest` now expects 43 assertions; `NavRouteNodePolicyTest` remains 6. Harness Phase 21 executed all three: PASS 10/40/6.
- Detailed implementation: `2026-11-17-IDX4-AABB-SOURCE-RECOVERY-FIX.md`.
- Harness static gate at `1e65c024` was BLOCKED only by a missing test import; the historical result is preserved in `2026-11-17-A2-RUN1-AABB-SOURCE-RECOVERY-RESULT.md`.
- ChatGPT added `import net.minecraft.core.BlockPos;` to `NavDropTakeoffPolicyTest.java` (test-only), commit `c75165c2135cccbfcc3eddd40abe09adce6766e8`.
- Confirmed `build.gradle` registers `NavDropTakeoffPolicyTest`, `NavSourceCellPolicyTest`, and `NavRouteNodePolicyTest` in `policyTest`.
- Harness Phase 21 at `77b635d4`: static PASS; source snap reached `596,77,499` with feet/support/real-AABB true; old local recovery A* returned empty at `900/900`; A2 FAIL 5/8 strict, C4 PASS `[2,0,0]`. Historical result: `2026-11-17-A2-RUN1-AABB-SOURCE-RECOVERY-PHASE21.md`.
- Harness Phase 22 at `c17459b7`: static PASS (10/43/6); exact A* bounded and `hitBudget=false`, but stopped at `589,95,521` vs takeoff `589,96,522`; 39 rejections, no route accepted/restored/reached. A2 FAIL 5/8 strict, C4 PASS `[1,0,0]`.
- Harness result: `2026-11-17-A2-RUN1-EXACT-BOUNDED-RECOVERY-PHASE22.md`.
- Harness Phase 23 at `69f066cc`: static PASS (10/43/6); exact-edge diag shows candidate `589,95,522` is air/no-support, classified DROP, and exact goal `589,96,522` has `feetSupport=false`. A2 FAIL 5/8, C4 PASS `[1,0,0]`.
- Harness result: `2026-11-17-A2-RUN1-PHASE23-EDGE-DIAG-RESULT.md`.
- Harness Phase 24 at `37c0aa70`: static PASS (10/47/6); A2 **regressed to 1/8 strict, 1/8 perimeter**. `DROP_TAKEOFF_UNSUPPORTED_WAIT` fired 2102 times with `grounded=true feetValid=false support=false`; only idx1 entered. C4 PASS `[1,0,0]`.
- Harness result: `2026-11-17-A2-RUN1-UNSUPPORTED-TAKEOFF-PHASE24.md`.
- Harness Phase 25 at `011373d0`: static PASS (10/51/6); A2 FAIL 3/8 strict, 3/8 perimeter, C4 PASS `[1,0,0]`. IDX4 has 41 `UNSUPPORTED_SOURCE_RECOVERY`, no candidate/snap, 5 NAV_FAILs (`no unique supported AABB-overlapping cell`); no DROP_DONE/cursor.
- Harness result: `2026-11-17-A2-RUN1-GROUNDED-INVALID-DROP-SOURCE-PHASE25.md`.
- Harness Phase 26 at `29b82a2c`: static PASS (14/51/6); A2 FAIL 2/8 strict, 3/8 perimeter, C4 PASS `[2,0,0]`. Candidates exist (16) but `SOURCE_SELECTED=0`, `SNAP_REACHED=0`; IDX4 has 19 snaps started and never completes occupancy.
- Harness result: `2026-11-17-A2-RUN1-GROUNDED-SOURCE-SELECTION-PHASE26.md`.
- Phase 27 forensic result at `05b7e9c0`: `ROOT_CAUSE_PARTIALLY_CONFIRMED`. The snap targets z=514.5 but a normal DROP `MOVE_COMMAND` at t4261 targets z=513.5; blockPosition oscillates 513↔514; `recordCell` flags oscillation and `traverse` switches to RECOVERING at t4271 before center tolerance. `SOURCE_SELECTED` is not implemented; full eight-neighbor matrix is missing.
- Report: `2026-11-17-A2-PHASE27-SNAP-FORENSIC-DIAGNOSIS.md`.
- Harness Phase 28 at `cebca95b` (production `05b7e9c0`): root cause **PARTIALLY_CONFIRMED**. `originPlan` is candidate `577,110,514`; `origenFisicamenteAlcanzado` admits same integer cell at z=514.01 despite 0.49 to center. Normal DROP navigation then targets z=513.50 vs snap 514.50; cells oscillate 513↔514 and guard switches to RECOVERING at t4271.
- Report: `2026-11-17-A2-PHASE28-DROP-SNAP-OWNERSHIP-DIAGNOSIS.md`.
- Harness Phase 29 implemented `NavSnapOwnershipPolicy` (production `192d0c52`): pending snap blocks route movement, DROP admission cannot continue until `SNAP_COMPLETE` with 0.20 center + grounded/feet/support/real-AABB. Added `SNAP_MOVE_OWNER`, `SNAP_ADMISSION`, `SNAP_SWEPT_AABB`, `SNAP_GUARD`, `SNAP_COMPLETE`, `SOURCE_SELECTED`.
- Static PASS: `NAV_SNAP_OWNERSHIP_POLICY_TEST: OK (12)`, DROP 51, source 14. Runtime `a2n-20261117-170935`: A2 2/8 strict, C4 PASS `[1,0,0]`. IDX4 completes snap at t211 with collision=false; later fails `replans agotados (8/8)`.
- Report: `2026-11-17-A2-PHASE29-DROP-SNAP-EXCLUSIVE-OWNERSHIP-FIX.md`.
- Phase 30 read-only diagnosis: ROOT_CAUSE confirmed for post-snap exhaustion. First post-snap route accepted at t615, stale oscillation aborts at t616 and stores `lastRouteSignature`; seven deterministic identical replans are rejected by signature, reaching 8/8 at t3495.
- Report: `2026-11-17-A2-PHASE30-IDX4-POST-SNAP-REPLAN-DIAGNOSIS.md`.
- Harness Phase 31 production `ec6aa339`: one-time `SNAP_POST_RESET` clears `recentCells`/`oscillating`/occurrences and invalidates `lastRouteSignature`; first post-snap plan accepted and TRAVERSING; later guards/duplicate protection preserved. Static 12-assertion post-reset test PASS; runtime `a2n-20261117-190320` A2 2/8 strict, C4 PASS `[1,0,0]`.
- Report: `2026-11-17-A2-PHASE31-POST-SNAP-STATE-RESET-FIX.md`.
- Phase 32 forensic: all 8 accounted. idx1/idx6 entered strict (t593/t650) then died in combat; idx2 terminal no-safe-source recovery; idx7 BUILD budget exhaustion; idx3/4/5/8 timeout with 135–141 verified snap resets each (~43 ticks/block), no Phase29/31 guard/duplicate failure.
- Report: `2026-11-18-A2-PHASE32-NON-ENTRANT-FORENSIC-DIAGNOSIS.md`.
- Phase 33 forensic: ROOT_CAUSE_CONFIRMED common mechanism. DROP_APPROACH calls `Navigation.moveTo` to landing center, bypassing supported intermediate node; center crosses into unsupported adjacent column, source snap pulls back, repeats every ~43 ticks. idx3/4/5/8 confirmed with first cycle positions.
- Report: `2026-11-18-A2-PHASE33-SNAP-CHURN-GEOMETRY-DIAGNOSIS.md`.
- Harness Phase 34 production `ee0c4fe4`: `NavDropApproachPolicy` selects supported adjacent waypoint before landing; DROP no longer direct-targets across unsupported column. Static 10-assertion PASS; runtime `a2n-20261117-210328` A2 2/8 strict, C4 PASS `[1,0,0]`. Churn resets: idx3 139→14, idx5 141→4, idx4/idx8 0.
- Report: `2026-11-18-A2-PHASE34-DROP-APPROACH-SUPPORTED-PATH-FIX.md`.
- Phase 35 read-only: IDX4 adjacent DROP confirmed. `Navigation.stop()` then `aplicarAcercamientoAdyacente(landing)` rejects because Manhattan 1+3+1=5 > DROP max 3; no MoveControl, no descent, 22 attempts at same position. IDX8 never reaches DROP; independent BUILD failure.
- Report: `2026-11-18-A2-PHASE35-ADJACENT-DROP-NON-DESCENT-DIAGNOSIS.md`.
- Harness Phase 36 production `6aec35c6`: adjacent branch now uses horizontal-distance DROP nudge and Navigation.moveTo; telemetry proves commands are emitted but `DROP_DESCENT_STARTED` remains 0 and `DROP_DESCENT_STALLED` occurs (IDX4 54 cmds/5 stalled; IDX8 824/136). A2 2/8 strict, C4 PASS `[2,0,0]`.
- Report: `2026-11-18-A2-PHASE36-ADJACENT-DROP-TAKEOFF-FIX.md`.
- Phase 37 forensic: real `Navigation.moveTo` destination is landing center (not takeoff). IDX4/IDX8 have real paths and horizontal movement but no Y change; IDX3/5 emit no descent command. Remaining collision-vs-controller cause NOT_LOGGED; Stage B required.
- Report: `2026-11-18-A2-PHASE37-DROP-DESCENT-PHYSICAL-FORENSICS.md`.
- Phase 38 Stage B attempted (`a2n-20261118-110342`) with temporary before/after-travel probes; run hit server watchdog in `NavObstruction.fits`/`NavPlanner` before any DROP. No tick trace produced; instrumentation fully reverted; production `6aec35c6` intact.
- Report: `2026-11-18-A2-PHASE38-DROP-DESCENT-PHYSICAL-EXECUTION-TRACE.md` (BLOCKED).
- Phase 39 static: watchdog explained as synchronous global A* cost — 8,000 expansions × 56 offsets = 448,000 edges, multiple bounded collision queries per edge, no tick yield; log says 60.00s (crash text mislabels ms as s). Probe not causal. Deterministic DROP fixture designed (IDX4/IDX8 geometry), not executed.
- Report: `2026-11-18-A2-PHASE39-PLANNER-WATCHDOG-AND-DROP-FIXTURE-DIAGNOSIS.md`.
- Phase 40 fixture: IDX4-like TRACE_COMPLETE (`a2n-20261118-134234`), local plan exp=1/900, no global. 82 travel rows: path 2 nodes then null, MoveControl.hasWanted=false all rows, Y constant122, verticalCollision=true. IDX8-like FIXTURE_NO_DROP (`a2n-20261118-134458`): plan=- for300 ticks, no trace.
- Report: `2026-11-18-A2-PHASE40-DETERMINISTIC-DROP-FIXTURE-TRACE.md`.
- Phase 41 production `4379dbc2`: bounded DROP edge-step transfers ownership to MoveControl after path end. Real A2 run `a2n-20261118-140906`: IDX4 descends t17-24 and lands at 567,119,534; IDX8 descends t275-279. A2 still 2/8 strict, C4 PASS [2,0,0].
- Report: `2026-11-18-A2-PHASE41-DROP-EDGE-STEP-FIX.md`.
- **NEXT: diagnose remaining A2 non-entrants; edge-step blocker closed.**
- ChatGPT implemented exact-goal bounded recovery A* using the existing validated global A* core: horizontal radius 4, vertical envelope 3, unchanged 900 hard cap; no partial/approximate goal acceptance and no BREAK/BUILD/BRIDGE or multi-block DROP.
- Failed temporary planning now preserves the original strategic route, cursor and `plannedFrom`; retries use cooldown. Successful recovery emits `DROP_TAKEOFF_RECOVERY_ROUTE_RESTORED` with route signature/cursor/origin.
- The 0.20-block radial source-center tolerance is retained: Phase 21's 0.19 offset is within tolerance and had grounded/feet/support/real-AABB evidence. Exact floating-point center is not required.
- Detailed fix and Harness protocol: `2026-11-17-IDX4-EXACT-RECOVERY-ASTAR-FIX.md`.
- Expected `NAV_DROP_TAKEOFF_POLICY_TEST`: 43 assertions. **PENDING HARNESS**; ChatGPT has not run tests, lint, diagnostics compile or runtime on this implementation.
- **NEXT: Harness validates exact live HEAD, static gate first, then A2 Run 1 only.**
- Do not run A2 Run 2 unless Run 1 reaches 8/8 strict. Do not run full 12k until five consecutive 8/8 strict runs.
- IDX7/IDX8 untouched. C4 last observed PASS [1,0,0], save/reload OPEN. A2 remains OPEN pending runtime evidence.
- Harness must not modify production source. Original A2/C4 worlds and local artifacts remain protected.

---

# Documentation reconciliation — 2026-11-17

ChatGPT reviewed the shared branch collaboration documents after the Harness report
`a2n-20261117-020800` and found two contradictory legacy documents. The permanent role policy and
the explicit ChatGPT/Harness contract already correctly assigned implementation to ChatGPT and
testing/evidence to Harness, but `GOVERNANCE.md` and `WORKFLOW.md` still described ChatGPT as
read-only and a local-first orchestrator as the workflow.

Those contradictions have now been corrected directly on `feature/autonomous-village`:

- `docs/autonomous-village/GOVERNANCE.md` — commit `c670f2ba2b979b9ebe1ceaa81d1cbd7cd072765e`.
- `docs/autonomous-village/WORKFLOW.md` — commit `9fbc63344acf6e0a575efe1d22b80509cf5b4d5d`.

The corrected documents now explicitly state:
- `feature/autonomous-village` is the shared communication channel and durable source of truth.
- ChatGPT directly investigates, edits production source, reviews diffs, commits and publishes on that branch.
- Harness synchronizes the branch locally, runs all requested static/runtime tests, records metrics/logs and publishes dated reports/documentation to the same branch.
- ChatGPT reviews every Harness report and Harness-authored documentation change, reconciles errors/contradictions and updates the current handoff.
- Harness does not independently implement production source fixes.
- The user's pasted Harness report is a handoff; ChatGPT must also inspect the repository report/source.
- Local Harness worktree is the execution environment, not a competing source-of-truth branch.

No production source was changed in this documentation reconciliation. No tests or Minecraft runtime
were run by ChatGPT. The latest empirical status remains the Harness result for tested SHA
`b3064596d457e6e7877607a534f8889a4214045d`: A2 FAIL (5/8 strict, 5/8 perimeter), C4 FAIL
`[0,0,0]`; IDX4 grounded recovery still has no accepted route; IDX7/IDX8 remain independent.
Run 2 and Full 12K remain prohibited by the acceptance gates.

**Next implementation:** inspect the live source for IDX4's airborne landing-anchor stabilization
(change documented as `2026-11-17-A2-IDX4-LANDING-ANCHOR-FIX.md`), verify its safety/geometry and
instrumentation, then make a focused correction to obtain a genuinely grounded supported recovery
source. Investigate C4 `assignmentsClean=false` separately. Harness validates the exact new SHA.

---

# NEXT SESSION — A2 / C4 Stability

## Latest checkpoint — 2026-11-17 airborne DROP take-off recovery correction (PENDING HARNESS)

- Harness Run 1 `a2n-20261117-001624` tested `7aed2c683852969c323524bbed7d95965c330790` and returned static PASS but A2 **FAIL 4/8 strict, 5/8 perimeter**. IDX4 emitted `DROP_TAKEOFF_STEP_UP_ASSIST` while `onGround=false`, then fell to y119 and stalled below the STEP_UP waypoint. The old trace does not record whether the auxiliary A* plan was accepted while grounded, so that plan-time state is not retrospectively proven. Source review did establish that no grounded/source-support admission guard existed; the new code adds one and records plan-admission state.
- Initial implementation commit: `bd638e92dd86214dd8af3a17f1a6726daaea39e8`; final source checkpoint including plan-admission telemetry: `190bb6578906068e33c3a835feb2cacf7bc93085`. Recovery planning now requires a grounded, valid, supported, fitting source cell. While falling, the original DROP route remains pending and the executor waits/retries rather than accepting a route from a transient cell.
- STEP_UP recovery now keeps horizontal MoveControl while airborne but does not request a jump until grounded. If it lands at an elevation that makes the active one-block edge stale, the auxiliary recovery is abandoned fail-closed and the strategic mission is replanned from the live cell. No teleport, direct velocity impulse, destructive action, budget increase, or weakened support/fit/landing predicate.
- Policy tests extended to cover grounded source admission, adjacent one-block geometry, and airborne/unsupported rejection. Tests are authored, **not run by ChatGPT**.
- Harness must run static checks first on exact live HEAD, then A2 Run 1 only. Capture `DROP_TAKEOFF_RECOVERY_WAIT_GROUNDED`, recovery plan start coordinates, `DROP_TAKEOFF_STEP_UP_ASSIST` only with `onGround=true` and `sourceSupport=true`, exact waypoint occupancy, take-off reached, restored DROP cursor and physical landing. If Run 1 is not 8/8 strict, do not run Run 2.
- IDX7 BUILD/900-expansion and IDX8 global/local route failures remain independent. C4 `[1,0,0]` remains PASS; save/reload OPEN. A2 OPEN; no full 12k until five consecutive strict 8/8 runs.


## Latest checkpoint — 2026-11-16 DROP route-node feet correction (PENDING HARNESS)

- Forensic source: Run 1 `a2n-20261116-190555`, SHA `2d47d628724a677269e1c3d895759154f56a52c9`.
- IDX4/IDX8 confirmed route reconstruction defect: DROP route nodes used graph-state Y instead of validated landing `Step.feet`.
- ChatGPT added `NavRouteNodePolicy`; global complete routes, global partial/frontier routes and local routes now map DROP nodes to `(state.x, feet, state.z)`.
- BREAK still uses its physical stand as `Node.pos` and preserves the solid target in `Node.actionPos`. Other transitions retain canonical graph state.
- Added `NavRouteNodePolicyTest` (6 assertions) and registered it in `policyTest`.
- Code commits: `866d8169`, `38a15bb7`, `cdf4c9f5`, `b19f413c`. Detailed report: `2026-11-16-A2-DROP-ROUTE-FEET-FIX.md`.
- **PENDING HARNESS**: no Gradle, lint, diff-check, diagnostics compile or runtime has been executed by ChatGPT. Harness must validate exact live HEAD, then rerun A2 Run 1 only.
- IDX7 BUILD-FALLIDO/local 900-expansion exhaustion is intentionally unchanged pending measurement of this DROP fix. Do not increase budgets or weaken BUILD/collision/entry criteria.
- A2 remains OPEN; Run 1 must pass 8/8 before Run 2; five consecutive strict 8/8 before full 12k. C4 save/reload remains OPEN.


Code checkpoint SHA: `7692a2cc7cbb4420531a7ff1ac0dc379badd10bf`; subsequent handoff commits are documentation-only. Always fetch the live branch HEAD before synchronization.

## Latest checkpoint — 2026-11-16 Phase19 independent exclusion/backtrack fixtures

- Harness run `a2n-20261116-174648` on `8b389672`: `break-runtime` **PASS**. Both targets air, exact 40-tick retry, exact stand occupancy and both strategic missions resumed. This is fixture validation, not A2 siege acceptance.
- Current code adds independent modes `-Da2n.mode=break-edge-excluded` and `-Da2n.mode=nav-backtrack` in `A2NavHarness.java`. They must run in separate disposable worlds with trace enabled.
- Code review found a backtrack selector edge case: it selected the latest valid history cell even when within arrival tolerance, then aborted without trying older cells. ChatGPT added a distance-aware selector overload; executor now skips too-near cells using the existing 2.25 squared arrival tolerance. Added three unit assertions, including the 16-cell history bound.
- Added read-only runtime diagnostics for recovery history/backtrack state and current BREAK fingerprint exclusion.
- Fixture acceptance is strict: BREAK requires two unverified actions on the same edge 40 ticks apart, active unchanged fingerprint exclusion, a different BREAK edge selected, both blocks still solid and cursor not past BREAK. Backtrack requires two no-progress failures, exactly one selected historical cell, history <=16, exact physical return, <=1.5 blocks/tick, strategic mission preserved and resumed.
- Detailed report: `2026-11-16-PHASE19-BREAK-EXCLUSION-BACKTRACK-FIXTURES.md`.
- **PENDING HARNESS**: sync exact HEAD, run tests/lint/diff-check/diagnostics compile, then run both fixture modes independently. ChatGPT has not executed these validations.
- A2 remains OPEN; no full 12k before five consecutive strict 8/8 `DENTRO-PARED` runs. C4 save/reload remains OPEN.

## Latest checkpoint — 2026-11-16 Phase19 BREAK retry observation window

- Harness run `a2n-20261116-173828` on `08cf0e8c`: both targets air, retry exactly 40 ticks, Scenario A resumed. Scenario B remained at X=737 (target X=737) at the 20-tick deadline while state was TRAVERSING and movement commands targeted X=738/739. The original physical-crossing predicate had not yet passed.
- ChatGPT changed **only** `src/main/java/com/chipoodle/devilrpg/debug/A2NavHarness.java` in commit `8f2b9138937b23ff853ec839a0db9f7559d0673e`.
- Fixture now allows a bounded 100 ticks after retry destruction for the mob to physically cross the target column. The original predicate `objective().equals(goal) && blockPosition().getX() > target.getX()` is unchanged; no pass is granted for merely having an objective or movement command.
- Added `BREAK_FIXTURE_RETRY_PROGRESS` samples every 10 ticks with position, objective, state, route node and executor diagnostics. Deadline failure includes final retry diagnostics.
- No production source, A2/C4 original world, cooldown, reach, LOS, collision, planner budget or acceptance threshold changed.
- Detailed report: `2026-11-16-PHASE19-BREAK-RETRY-OBSERVATION-WINDOW.md`.
- **PENDING HARNESS**: run static checks and a fresh disposable `break-runtime` on the exact current branch HEAD. Require both mission-resumption flags and exact 40-tick retry. A2 remains OPEN; no 12k before five consecutive strict 8/8 runs.

## Latest checkpoint — 2026-11-16 Phase19 BREAK retry fixture timing

- Harness run `a2n-20261116-172549` proves the production stand nudge, exact stand occupancy, both target-air results and exactly 40-tick retry. Scenario A mission resumption also passes.
- The only failure was fixture timing: it evaluated retry mission progress in the same tick that the second actuator destroyed the block, before the retry mob received a subsequent entity-movement tick.
- ChatGPT changed **only** `src/main/java/com/chipoodle/devilrpg/debug/A2NavHarness.java` in commit `4c3f446aeaa893db7ff7bcfc1c5f690f94e37332`. It defers the retry mission-progress predicate until `now > breakRetrySecondTick` and allows up to 20 ticks after destruction for the same objective + physical-progress predicate. If still false at the deadline, the fixture reports FAIL; it does not silently pass.
- Production `NavExecutor` and its nudge/BREAK behavior are unchanged.
- Detailed handoff: `docs/autonomous-village/2026-11-16-PHASE19-BREAK-RETRY-FIXTURE-TIMING.md`.
- **PENDING HARNESS**: validate the exact current branch HEAD with Gradle tests, strict lint, diff-check, diagnostics compile, then rerun disposable `break-runtime`. Require both mission-resumption flags, exact 40-tick retry and both targets air. No A2/C4 world use.


## Latest checkpoint — 2026-11-16 Phase19 BREAK stand approach correction

- Harness run `a2n-20261116-163239` is a behavioral FAIL: both BREAK plans and LOS hits are valid, but `moveTo` returns a completed one-node path for the adjacent stand and the mobs do not move.
- ChatGPT published commit `11be611d90c4d65772813550c2a365a524ee5147` in `NavExecutor.ejecutarBreakDesdePosicionDeAtaque`: when vanilla navigation is done before exact stand occupancy, it uses the existing bounded `NavAdjacentApproachPolicy` + `MoveControl.setWantedPosition` fallback, guarded by Manhattan distance, AABB fit and support.
- Exact physical occupancy remains mandatory before the actuator. No reach, LOS, protection, collision, cooldown, planner/recovery budget or acceptance threshold changed.
- New trace event: `BREAK_STAND_NUDGE`; existing `BREAK_STAND_APPROACH` remains.
- Detailed handoff: `docs/autonomous-village/2026-11-16-PHASE19-BREAK-STAND-APPROACH-FIX.md`.
- **PENDING HARNESS**: ChatGPT has not run Gradle/lint/diagnostics compile or Minecraft runtime on this SHA. Harness must validate exact current branch HEAD, then rerun disposable `break-runtime` and capture physical positions, both target-air checks, 40-tick retry and mission resumption.


## Latest checkpoint — 2026-11-16 Phase19 BREAK LOS correction

- Previous Harness run `a2n-20261116-160714` was **INVALIDO**: static checks passed, but both planner routes were empty and no mob/actuator started. This is not a BREAK actuator FAIL.
- Source correction is published through `9200ac31a350d9013b2abb8f39ce2b421fc9605a`: BREAK LOS now clips toward the target collision-shape center instead of the old projected endpoint below a thin pane. Planning-time `BREAK_LOS_DIAG` and bounded `BREAK_STAND_CANDIDATE` events were added; fixture trace initialization now occurs before planning.
- Detailed handoff: `docs/autonomous-village/2026-11-16-PHASE19-BREAK-LOS-CORRECTION.md`.
- This correction is **NOT YET VALIDATED** by Harness. Tests, diagnostics compilation and runtime must be executed on the exact current branch HEAD after fetching.
- Harness must preserve local artifacts, fast-forward safely, run Gradle tests, strict lint, diff-check and diagnostics compile, then execute a new disposable `break-runtime` world with `-Ddevilrpg.a2n.traceNav=true`.
- Required evidence: `BREAK_STAND_CANDIDATE`, `BREAK_LOS_DIAG` (legacy and new ray endpoints plus actual clip hit), route summaries, `nav-trace.log`, server logs, `fin.txt`, `estado.txt`, exact SHA.
- Harness must not change production source. If the new ray still fails, return the exact rejection branch and clip hit to ChatGPT.
- A2 remains OPEN (last known 5/8 strict, 6/8 perimeter); no 12k until five consecutive 8/8 strict runs. C4 save/reload remains OPEN.


Read first, in order:

1. `docs/autonomous-village/CHATGPT-COLLABORATION-POLICY.md`
2. `docs/autonomous-village/NEXT-SESSION.md` (this file)
3. `docs/autonomous-village/CHATGPT-HARNESS-WORKFLOW.md` (permanent division of responsibilities and handoff protocol)
4. `docs/autonomous-village/CONTINUAR.md`
5. `docs/CONTINUAR.md`
6. `docs/PENDIENTE.md`
7. `docs/autonomous-village/2026-11-15-PHASE2-FIXES.md`
8. `docs/autonomous-village/2026-11-15-A2-IDX8-C4-FORENSICS.md`
9. `docs/autonomous-village/2026-11-15-PHASE5-A2-VARIABILITY.md`
10. `docs/autonomous-village/2026-11-15-PHASE6-IDX4-IDX8-FORENSICS.md`
11. `docs/autonomous-village/2026-11-15-PHASE7-A2-9000-OBSERVATION.md`
12. `docs/autonomous-village/2026-11-15-PHASE8-IDX8-DECISION-TRACE.md`
13. `docs/autonomous-village/2026-11-15-PHASE9-IDX8-MOVEMENT-OWNERSHIP.md`
14. `docs/autonomous-village/2026-11-15-NAVEXECUTOR-SINGLE-AUTHORITY-MIGRATION.md`
15. `docs/autonomous-village/2026-11-16-PHASE10-A2-MIGRATION-REGRESSION.md`
16. `docs/autonomous-village/2026-11-16-PHASE11-STRATEGIC-NAVIGATION-FORENSICS.md`
17. `docs/autonomous-village/2026-11-16-PHASE12-NAVEXECUTOR-REFUSAL-FORENSICS.md`
18. `docs/autonomous-village/2026-11-16-PHASE13-RECOVERY-ACTUATOR-FORENSICS.md`
19. `docs/autonomous-village/2026-11-16-PHASE14-MOVEMENT-C4-FORENSICS.md`
20. `docs/autonomous-village/2026-11-16-PHASE15-NAVIGATION-ROOT-CAUSE-FORENSICS.md`
21. `docs/autonomous-village/2026-11-16-PHASE16-PATHFINDER-MOVEMENT-FORENSICS.md`
22. `docs/autonomous-village/2026-11-16-PHASE17-ISOLATED-EVALUATOR-IDX7-FORENSICS.md`
23. `docs/autonomous-village/2026-11-16-PHASE18-BREAK-EXECUTION-CONTRACT-AUDIT.md`
24. `docs/autonomous-village/2026-11-16-BREAK-EXECUTABLE-CONTRACT.md`
25. `docs/autonomous-village/2026-11-16-PHASE19-BREAK-RECOVERY-IMPLEMENTATION.md`
26. `docs/autonomous-village/2026-11-16-PHASE19-BREAK-VERIFICATION.md`
27. `docs/autonomous-village/2026-11-16-PHASE19-HARNESS-VALIDATION.md`
28. `docs/autonomous-village/2026-11-16-PHASE19-BREAK-GRAPH-STATE-FIX.md`
29. `docs/autonomous-village/2026-11-16-PHASE19-BREAK-RUNTIME-INVALID.md`
30. `docs/autonomous-village/2026-11-16-PHASE19-BREAK-LOS-RUNTIME-FAIL.md`
31. `docs/autonomous-village/2026-11-16-PHASE19-BREAK-STAND-NUDGE-RUNTIME.md`
32. `docs/autonomous-village/2026-11-16-PHASE19-BREAK-RETRY-RUNTIME-FAIL.md`
33. `docs/autonomous-village/2026-11-16-PHASE19-BREAK-RETRY-PASS.md`
34. `docs/autonomous-village/2026-11-16-PHASE19-EXCLUSION-BACKTRACK-RUNTIME.md`
35. `docs/autonomous-village/2026-11-16-PHASE19-BACKTRACK-EXACT-ARRIVAL-FAIL.md`
36. `docs/autonomous-village/2026-11-16-PHASE19-NAV-BACKTRACK-EXACT-ARRIVAL-RESULT.md`
37. `docs/autonomous-village/2026-11-16-A2-STRICT-GATE-RUN1-FAIL.md`
38. `docs/autonomous-village/2026-11-16-A2-RUN1-FORENSIC-EXTRACT.md`
39. `docs/autonomous-village/2026-11-16-A2-DROP-ROUTE-FEET-FIX.md`
40. `docs/autonomous-village/2026-11-16-A2-RUN1-DROP-FEET-FAIL.md`
41. `docs/autonomous-village/2026-11-17-A2-IDX4-DROP-TAKEOFF-RECOVERY-FIX.md`
42. `docs/autonomous-village/2026-11-17-A2-IDX4-NON-DESCENDING-DROP-FIX.md`
42. `docs/autonomous-village/2026-11-16-A2-RUN1-DROP-TAKEOFF-FAIL.md`
43. `docs/autonomous-village/2026-11-16-A2-RUN1-NON-DESCENDING-DROP-FAIL.md`
44. `docs/autonomous-village/2026-11-16-A2-RUN1-FIRST-NODE-DROP-FAIL.md`
45. `docs/autonomous-village/2026-11-16-A2-RUN1-VERTICAL-TAKEOFF-FAIL.md`
46. `docs/autonomous-village/2026-11-17-A2-RUN1-STEP-UP-ASSIST-FAIL.md`
47. `docs/autonomous-village/2026-11-17-A2-RUN1-GROUNDED-RECOVERY-FAIL.md`
48. `docs/autonomous-village/2026-11-17-A2-RUN1-LANDING-ANCHOR-FAIL.md`
49. `docs/autonomous-village/2026-11-17-IDX4-GROUNDED-INVALID-FORENSICS.md`
50. `docs/autonomous-village/2026-11-17-A2-RUN1-AABB-SOURCE-RECOVERY-RESULT.md`
51. `docs/autonomous-village/2026-11-17-A2-RUN1-AABB-SOURCE-RECOVERY-PHASE21.md`
52. `docs/autonomous-village/2026-11-17-A2-RUN1-EXACT-BOUNDED-RECOVERY-PHASE22.md`
53. `docs/autonomous-village/2026-11-17-A2-RUN1-PHASE23-EDGE-DIAG-RESULT.md`
54. `docs/autonomous-village/2026-11-17-A2-RUN1-UNSUPPORTED-TAKEOFF-PHASE24.md`
55. `docs/autonomous-village/2026-11-17-A2-RUN1-GROUNDED-INVALID-DROP-SOURCE-PHASE25.md`
56. `docs/autonomous-village/2026-11-17-A2-RUN1-GROUNDED-SOURCE-SELECTION-PHASE26.md`
57. `docs/autonomous-village/2026-11-17-A2-PHASE27-SNAP-FORENSIC-DIAGNOSIS.md`
58. `docs/autonomous-village/2026-11-17-A2-PHASE28-DROP-SNAP-OWNERSHIP-DIAGNOSIS.md`
59. `docs/autonomous-village/2026-11-17-A2-PHASE29-DROP-SNAP-EXCLUSIVE-OWNERSHIP-FIX.md`
60. `docs/autonomous-village/2026-11-17-A2-PHASE30-IDX4-POST-SNAP-REPLAN-DIAGNOSIS.md`
61. `docs/autonomous-village/2026-11-17-A2-PHASE31-POST-SNAP-STATE-RESET-FIX.md`
62. `docs/autonomous-village/2026-11-18-A2-PHASE32-NON-ENTRANT-FORENSIC-DIAGNOSIS.md`
63. `docs/autonomous-village/2026-11-18-A2-PHASE33-SNAP-CHURN-GEOMETRY-DIAGNOSIS.md`
64. `docs/autonomous-village/2026-11-18-A2-PHASE34-DROP-APPROACH-SUPPORTED-PATH-FIX.md`
65. `docs/autonomous-village/2026-11-18-A2-PHASE35-ADJACENT-DROP-NON-DESCENT-DIAGNOSIS.md`
66. `docs/autonomous-village/2026-11-18-A2-PHASE36-ADJACENT-DROP-TAKEOFF-FIX.md`
67. `docs/autonomous-village/2026-11-18-A2-PHASE37-DROP-DESCENT-PHYSICAL-FORENSICS.md`
68. `docs/autonomous-village/2026-11-18-A2-PHASE38-DROP-DESCENT-PHYSICAL-EXECUTION-TRACE.md`
69. `docs/autonomous-village/2026-11-18-A2-PHASE39-PLANNER-WATCHDOG-AND-DROP-FIXTURE-DIAGNOSIS.md`
70. `docs/autonomous-village/2026-11-18-A2-PHASE40-DETERMINISTIC-DROP-FIXTURE-TRACE.md`
71. `docs/autonomous-village/2026-11-18-A2-PHASE41-DROP-EDGE-STEP-FIX.md`
72. `docs/autonomous-village/2026-11-18-A2-PHASE42-REMAINING-NON-ENTRANTS-FORENSIC.md`
73. `docs/autonomous-village/2026-11-18-A2-PHASE43-NON-ADJACENT-DROP-FORENSICS.md`
74. `docs/autonomous-village/2026-11-18-A2-PHASE44-VALIDATION.md`
75. `docs/autonomous-village/2026-11-18-A2-PHASE45-IDX3-IDX4-FORENSICS.md`
76. `docs/autonomous-village/2026-11-18-A2-PHASE46-VALIDATION.md`
77. `docs/autonomous-village/2026-11-18-A2-PHASE47-FORENSICS.md`
78. `docs/autonomous-village/2026-11-18-A2-PHASE48A-IDX3-CAUSAL-RECONCILIATION.md`
79. `docs/autonomous-village/2026-11-18-A2-PHASE49A-STAIR-DIAGNOSTIC-INSTRUMENTATION.md`
80. `docs/autonomous-village/2026-11-18-A2-PHASE50-VALIDATION.md`
81. `docs/autonomous-village/2026-11-18-A2-PHASE51-VALIDATION.md`
82. `docs/autonomous-village/2026-11-18-A2-PHASE52-STAIR-IDX5-FORENSICS.md`
83. `docs/autonomous-village/2026-11-18-A2-PHASE53-VALIDATION.md`
84. `docs/autonomous-village/2026-11-18-A2-PHASE54A-FIXTURE-FORENSICS.md`
85. `docs/autonomous-village/2026-11-19-A2-PHASE54B-FIXTURE-IMPLEMENTATION.md`
86. `docs/autonomous-village/2026-11-19-A2-PHASE54B-R1-RUNTIME-VALIDATION.md`
87. `docs/autonomous-village/2026-11-19-A2-PHASE55-STATIC-VALIDATION.md`
88. `docs/autonomous-village/2026-11-19-A2-PHASE55-R2-STATIC-VALIDATION.md`
89. `docs/autonomous-village/2026-11-19-A2-PHASE55-R2-RUNTIME-BLOCKED.md`
90. `docs/autonomous-village/2026-11-19-A2-PHASE55-POPULATION-NBT-FORENSICS.md`
91. `docs/autonomous-village/2026-11-19-A2-PHASE55-RUNTIME-VALIDATION.md`
92. `docs/autonomous-village/2026-11-19-A2-PHASE55-ASTAR-FIRST-EXPANSION-FORENSICS.md`
93. `docs/autonomous-village/2026-11-19-A2-PHASE55-GLOBAL-ASTAR-DIAGNOSTICS-STATIC-VALIDATION.md`
94. `docs/autonomous-village/2026-11-19-A2-PHASE55-GLOBAL-ASTAR-DIAGNOSTIC-RUNTIME.md`
95. `docs/autonomous-village/2026-11-19-A2-PHASE55-POPULATION-QUERY-STATIC-VALIDATION.md`
96. `docs/autonomous-village/2026-11-19-A2-PHASE55-POPULATION-QUERY-BUILD-ROUTING-STATIC-VALIDATION.md`
97. `docs/autonomous-village/2026-11-19-A2-PHASE55-NAVFEATURE-REMOVAL-STATIC-VALIDATION.md`
98. `docs/autonomous-village/2026-11-19-A2-DIAGNOSTIC-RUN1-POST-PHASE55.md`
99. `docs/autonomous-village/2026-11-19-A2-POST-PHASE55-FORENSIC-ANALYSIS.md`
100. `docs/autonomous-village/2026-11-19-HARNESS-P0-STATIC-AND-TRAVERSAL-FORENSICS.md`
101. `docs/autonomous-village/2026-11-19-P0-ENUM-FIX-STATIC-VALIDATION.md`
102. `docs/autonomous-village/2026-11-19-TRAVERSAL-COORDINATION-DESIGN.md`
103. `docs/autonomous-village/2026-11-19-TRAVERSAL-COORDINATION-STATIC-VALIDATION.md`
104. `docs/autonomous-village/2026-11-19-TRAVERSAL-LEASE-BYPASS-STATIC-VALIDATION.md`
105. `docs/autonomous-village/2026-11-20-A2-NEXT-DEFECT-FORENSICS.md`
106. `docs/autonomous-village/2026-11-20-D1-IDX7-BUILD-ASCENT-FORENSICS.md`
107. `docs/autonomous-village/2026-11-20-D2-SINGLE-BLOCK-ASCENT-FORENSICS.md`
108. `docs/autonomous-village/2026-11-20-D3-SINGLE-BLOCK-BUILD-STATIC-VALIDATION.md`
109. `docs/autonomous-village/2026-11-20-A2-WORLD-INTEGRITY-FORENSICS.md`
110. `docs/autonomous-village/2026-11-20-A2-DISPOSABLE-WORLD-PREP.md`
111. `docs/autonomous-village/2026-11-20-A2-RUN1-D3-RUNTIME-REPORT.md`
112. `docs/autonomous-village/2026-11-20-A2-GLOBAL-ASTAR-LOG-FORENSICS.md`
113. `docs/autonomous-village/2026-11-20-A2-GLOBAL-ASTAR-CORRECTION-STATIC-VALIDATION.md`
114. `docs/autonomous-village/2026-11-20-A2-GLOBAL-ASTAR-CORRECTION-STATIC-VALIDATION-R2.md`
115. `docs/autonomous-village/2026-11-20-A2-VERTICAL-ONLY-FINAL-RUN-REPORT.md`
116. `docs/autonomous-village/2026-11-20-A2-BREAK-BUILD-RUNTIME-FORENSIC-EXTRACT.md`
117. `docs/autonomous-village/2026-11-21-A2-BUILD-PROVENANCE-BREAK-DIAGNOSTICS-STATIC-VALIDATION.md`
118. `docs/autonomous-village/2026-11-21-A2-DROP-FIX-ITERATION.md`
119. `docs/autonomous-village/2026-11-21-A2-RECOVERY-BREACH-MOVE-ITERATION.md`
80. `docs/autonomous-village/2026-11-18-A2-PHASE49A-VALIDATION.md`
81. `docs/autonomous-village/2026-11-18-A2-PHASE50-MONOTONIC-STAIR-ANCHOR.md`

## Permanent collaboration workflow

- Read `docs/autonomous-village/CHATGPT-HARNESS-WORKFLOW.md` and follow it in every session.
- ChatGPT owns production source implementation and publishes changes directly to GitHub on this branch.
- Harness owns local synchronization, preservation, builds/tests/lints, automated runtime measurement, logs and validation reports. Harness must not independently implement production source fixes.
- Harness returns evidence and reproducible failures; ChatGPT reviews and makes source corrections; Harness validates the exact new SHA.
- Neither agent may claim work performed by the other or mark a commit validated without evidence for that exact SHA.
- This is a permanent workflow rule, not a one-session instruction. It must survive new conversations and agent handoffs.

## Verified baseline

- Branch: `feature/autonomous-village`
- Code implementation awaiting validation: `6d5dc7b1d1f72a366d4f6b05626147b9e932481c` (BREAK graph-state, executor and deterministic fixture correction). Documentation commits may advance branch HEAD after this code checkpoint; always fetch and verify actual local/remote HEAD before acting.
- Latest technical report: `2026-11-18-A2-PHASE44-VALIDATION.md`. Approach ownership validated; A2 3/8 strict; remaining IDX3 BUILD, IDX4 near-miss72.12, IDX2/7/8 independent.
- Remote branch must be fetched and checked before any change.
- Working tree may contain local-only untracked artifacts.

## Completed investigations

- IDX8 elevated-BREAK support-floor selection: fixed by `NavBreakTargetPolicy` and regression test.
- C4 displaced workers beyond 72 blocks: fixed by `VillagerReturnPolicy`/`VillagerReturnGoal`.
- Existing diagnostic worlds remain authoritative; do not recreate.

## Current status

- `NavExecutor` is the single movement authority; legacy planner, `NavFeature` and
  `MovementOwnership` are deleted. Harness passed Gradle tests, strict lint and diff-check on the
  prior tree at `ecdfaff6`; those results do **not** validate the later code checkpoint `6d5dc7b1d1f72a366d4f6b05626147b9e932481c`.
  The new graph-state/route/executor changes and two new tests are **not yet compiled or executed by Harness**.
- Phase10 melee-only tactical ownership (`002550`): 6/8 perimeter, 5/8 strict; C4 12/12.
- Phase11 diagnostic `005739`: same 6/8 perimeter, 5/8 strict. Combat inactive for idx5/7/8.
- Phase12 diagnostic `022656`: 5/8 perimeter, 4/8 strict; C4 12/12.
- Phase13 diagnostic `024118`: 6/8 perimeter, 4/8 strict; C4 **FAIL** (`jobSite=[0,0,0]`, 12/12 resumed).
- Phase14 diagnostic `035911`: 6/8 perimeter, 4/8 strict; C4 **PASS** `[1,0,0]`.
- Phase15 diagnostic `092800`: 5/8 perimeter, 4/8 strict; C4 **PASS** `[2,0,0]`.
- Phase16 diagnostic `094243`: 5/8 perimeter, 3/8 strict; C4 **PASS** `[1,0,0]`.
- Phase17: `createPath` cached-return flaw confirmed; Phase16 retry not independent.
- Phase18 audit: BREAK route node was the solid block; no attack-position search.
- BREAK contract implementation: `Node.pos`=stand, `Node.actionPos`=solid target; planner validates
  adjacent stand AABB/support/LOS/reach/protection; executor navigates to stand, delegates action,
  requires verified air before advancing.
- Focused `a2n-20261116-101718`, merged `103331`, post-integration `110238`: 6/8 perimeter,
  5/8 strict, C4 PASS `[1,0,0]`/`[3,0,0]`.
- Phase19 verification: BREAK executor integration fixed to use `actionTarget()`. Follow-up review
  constrains planner-selected attack stands to one legal move from the predecessor and delegates
  reach/LOS/protection checks to `NavBreakActionPolicy.executable`.
- Harness validation at `d440b3e7` (implementation `6d5dc7b1`): Gradle tests, strict lint, diff-check and
  diagnostic compile PASS. New tests executed: graph-state 7, route-policy 11, attack-position 7.
- `break-runtime` `a2n-20261116-160714` was INVALIDO (empty plans); LOS correction `9200ac31` at
  `76d3466c` fixed planning: `BREAK_LOS_DIAG` accepts both panes with `hitBlock` equal to `actionPos`.
- `break-runtime` `a2n-20261116-174648` on HEAD `8b389672`: **COMPLETO**. Both panes air, retry
  calls=2, delta=40, success/retry missions resumed (retry at x=738, ticksAfterBreak=23).
- `break-edge-excluded` `a2n-20261116-180242`: **COMPLETO**. Two unverified actions, delta=40,
  one `BREAK_EDGE_EXCLUDED` (fingerprint, exclusions=1), alternative BREAK selected, both blocks
  solid, route index unchanged, strategic mission preserved, 0 unexpected calls.
- `nav-backtrack` `a2n-20261116-185434` on HEAD `fb93541e`: **COMPLETO**. Selection target
  `937,184,608`, adjacent nudge from 938, exact physical return, mission resumed at tick 103,
  history 6, max step 0.114, one backtrack, no teleport.
- A2 gate Run 1 `a2n-20261116-190555` on `2d47d628`: **FAIL**. 8/8 spawn, 5/8 perimeter, 5/8 strict
  (idx1 t558, idx2 t667, idx3 t1062, idx5 t702, idx6 t649); idx4/7/8 outside and alive.
  - idx8 NAV_FAIL t3411: no valid local waypoint after world change; global budget 8000/8000; 4/4 rearms.
  - idx7 NAV_FAIL t4209: no-progress budget 10/10 toward `703,68,457` BUILD.
  - idx4 NAV_FAIL t5147: replans 8/8, 24 DROP rejections (landing above), global budget exhausted.
- Consecutive 8/8 runs: **0**. C4 in Run 1: PASS `[2,0,0]`.
- Forensic extract confirms the IDX4/IDX8 shared code defect: route nodes use `Step.state`, not
  `Step.feet`, so DROP nodes carry the search-state Y instead of the landing Y. IDX4 runtime shows
  node y78 vs mob y77 (`dy=1` rejection); IDX8 has 81 front waypoints but 0/64 valid local.
- IDX7 BUDGET shows `exp=901/900` for 10/10 attempts with `BUILD-FALLIDO`; no final full plan summary
  was persisted.
- DROP-feet fix at `5604ed03`: static PASS (NavRouteNodePolicyTest 6). A2 Run 1 `a2n-20261116-195651`
  still **FAIL** at 5/8 strict. IDX4 remains below its landing `597,78,499` at `596,77,498`
  (24 DROP rejections, dy=1, replans 8/8); the earlier state-vs-feet node hypothesis is not the cause
  of this runtime instance. IDX7 `exp=901/900` 10/10; IDX8 no local waypoint/global budget.
- Take-off fix at `6d294c1d`: static PASS (NAV_DROP_TAKEOFF_POLICY_TEST 5). A2 Run 1
  `a2n-20261116-201759`: **4/8 strict**, 5/8 perimeter. IDX4 route starts with DROP at index0, so
  `origenPlan` is null and `ACERCARSE-ORIGEN-DROP` is never emitted; mob remains at y77 below y78.
- Follow-up source diagnosis: local planner starts from `mob.blockPosition()` and initializes
  `piesDesde=start.getY()`; planner accepted a DROP whose landing feet were above the source feet
  because only the generic vertical bound was enforced. Using `plannedFrom` cannot repair this
  impossible edge. Fix at pending SHA: require `landingFeet < takeoffFeet` for every DROP edge;
  reject non-descending DROP before A* accepts it. New test grows to 9 assertions.
- IDX2 this run reached perimeter but not strict; idx7/idx8 unchanged independent failures.
- Non-descending fix at `2214366a`: static PASS (NAV_DROP_TAKEOFF 9, NAV_ROUTE_NODE 6). A2 Run 1
  `a2n-20261116-211919`: **FAIL**, 5/8 strict, 5/8 perimeter. IDX4 still `597,78,499` vs mob
  `596,77,498`, `dy=1`, 24 failures; no `DROP_REJECTED_NON_DESCENDING` or recovery command for its UUID.
  IDX7/IDX8 unchanged; C4 PASS `[1,0,0]`.
- First-node origin diagnosis: route acceptance stores `plannedFrom = mob.blockPosition()`; the
  DROP executor previously resolved an origin only from a previous node when `routeIndex > 0`.
  Thus a first-node DROP had no recoverable origin. Absence of `DROP_REJECTED_NON_DESCENDING` was
  inconclusive because that trace is opt-in.
- First-node origin fix at pending HEAD: `NavDropTransitionPolicy.origenPlanificado` uses recorded
  routeStart for index 0 and immediate predecessor for later indices; `NavExecutor` now issues the
  existing exact-Y `ACERCARSE-ORIGEN-DROP` recovery when required. Added `DROP_TAKEOFF_ORIGIN_RESOLVED`
  trace and 3 assertions (DROP policy total 12). Commits `b763b112`, `2518d703`, `183b7667`.
- First-node origin fix at `b73ca2de`: static PASS (NAV_DROP_TAKEOFF 12). A2 Run 1
  `a2n-20261116-213836`: **FAIL**, 5/8 strict, 5/8 perimeter, C4 PASS `[1,0,0]`.
  IDX4 resolves origin `589,96,522` from live `589,93,522` and emits `ACERCARSE-ORIGEN-DROP`, but
  PathNavigation returns a one-node path and the mob does not ascend; physical origin not reached.
- IDX7 BUILD/900-expansion and IDX8 local-waypoint failures unchanged.
- Vertical recovery fix at `38a4b52e`: static PASS (NAV_DROP_TAKEOFF 16). A2 Run 1
  `a2n-20261116-225217`: **FAIL**, 5/8 strict, 5/8 perimeter, C4 PASS `[1,0,0]`.
  IDX4 accepted a len1 STEP_UP recovery route but stalled at `588,104,521` vs takeoff `588,107,520`;
  later plans returned empty with `exp=901/900`; final construction exhausted.
- STEP_UP assist at `7aed2c68`: static PASS (NAV_DROP_TAKEOFF 25). A2 Run 1
  `a2n-20261117-001624`: **FAIL**, 4/8 strict, 5/8 perimeter, C4 PASS `[1,0,0]`.
  IDX4 emitted `DROP_TAKEOFF_STEP_UP_ASSIST` (`567,121 -> 566,122`, support/fit true) but stalled at
  `567,119`, never reached the waypoint. No `901/900` entries observed.
- Grounded fix at `b3064596`: static PASS (NAV_DROP_TAKEOFF 32). A2 Run 1
  `a2n-20261117-020800`: **FAIL**, 5/8 strict, 5/8 perimeter, **C4 FAIL [0,0,0]**.
  IDX4 emits only `DROP_TAKEOFF_RECOVERY_WAIT_GROUNDED` (onGround=false); no accepted route, no assist,
  no recovery reached; final `construccion agotada sin completar el descenso`. No `901/900` entries.
- Landing anchor at `f32c32a4` (production559ba6e3): static PASS (NAV_DROP_TAKEOFF 36).
  A2 Run 1 `a2n-20261117-101833`: **FAIL**, 5/8 strict, 5/8 perimeter, C4 PASS `[1,0,0]`.
  IDX4 is grounded at `593.51,87,507.96` but `feetValid=false support=false fits=true`,
  `landingAnchor=NONE`; no route accepted/assist/reached; final replans 8/8.
- IDX4 forensic root cause (run `a2n-20261117-101833`): exact `593.51,87,507.96`, AABB
  z≈507.66–508.26, supported by cobblestone `(593,86,508)`, but `blockPosition`/support check uses
  `(593,87,507)` below `(593,86,507)` air. `onGround=true`, `feetValid=false`, `support=false`,
  `fits=true` (narrow cellBox). Valid shortest candidate is `(593,87,508)` via horizontal WALK.
- No production change and no new A2 run in the forensic session. A2 OPEN; full 12k not run.
- Canonical focused gate: five consecutive **8/8 strict `DENTRO-PARED`** runs.

## Immediate work

1. ChatGPT to fix the `reopensThisSlice` lambda capture without changing the metric semantics.
2. Re-run compileJava/test/lint/diff on the new HEAD.
3. No runtime/Run2/Full12K until static PASS and new authorization. A2 OPEN; C4 not revalidated.

## Worlds (preserve; do not overwrite)

- `C:\Users\Christian\AppData\Roaming\.minecraft\saves\DevilRpg-A2-IDX8-Diagnostico`
- `D:\Documents\DevilRpg-autonomous\run\saves\DevilRpg-A2-IDX8-Diagnostico`
- `C:\Users\Christian\AppData\Roaming\.minecraft\saves\DevilRpg-C4-WorkerResume-Diagnostico`
- `D:\Documents\DevilRpg-autonomous\run\saves\DevilRpg-C4-WorkerResume-Diagnostico`

Hashes and sizes are in `2026-11-15-PHASE2-FIXES.md`.

## Local-only artifacts

`.a2-backups/`, `src/foodTest/`, `tools/a2n/A2NavHarness.java.partial`, launcher helper scripts, `tools/a5-closure/`. Do not commit indiscriminately.


## 2026-11-16 — Phase19 backtrack exact-arrival correction (PENDING HARNESS)

- Harness evidence: `BREAK_EDGE_EXCLUDED` PASS; `NAV_BACKTRACK` FAIL because generic `ARRIVE_DISTANCE_SQR` cleared the one-shot tactical target at 938 before exact cell 937.
- ChatGPT correction source checkpoint: `889072d235a44d0efc2de7ad955333b39b1d8b03`. Added exact-cell gate for pending recovery backtrack in `NavExecutor`, pure policy and three regression assertions in `NavArrivalPolicyTest`, plus bounded suppression trace.
- No tests/compile/lint/runtime executed by ChatGPT. **PENDING HARNESS** on exact live HEAD.
- Run static validation and only disposable `nav-backtrack`; require physical return to exact historical cell, one selection, mission resumed, strategic mission preserved, bounded history, no teleport.
- `BREAK_EDGE_EXCLUDED` remains validated; A2 OPEN; no full 12k until five consecutive strict 8/8; C4 save/reload OPEN.


## 2026-11-16 — Phase19 backtrack route-cursor + nudge correction (PENDING HARNESS)

- Harness run `a2n-20261116-182234` passed static validation and exact objective-arrival guard, but runtime still failed: the generic WALK node arrival gate consumed `937` at adjacent `938`, advancing route cursor to idx=2 before the nudge helper could execute.
- ChatGPT correction checkpoint: `cc817c6314d2b2055dfbba578c5565e3bff9fedf`. `nodoAlcanzado()` now requires exact occupancy for the active backtrack route node; this keeps the WALK node active and lets the existing bounded `aplicarAcercamientoAdyacente()` + `NavAdjacentApproachPolicy` + `MoveControl.setWantedPosition` execute when vanilla navigation is done. Added `BACKTRACK_NODE_OCCUPANCY_REQUIRED`, `BACKTRACK_ADJACENT_NUDGE`, and three pure assertions.
- No static or runtime validation performed by ChatGPT. **PENDING HARNESS** on exact live HEAD.
- Run Gradle tests, strict lint, diff-check, diagnostics compile, then a new disposable `nav-backtrack` only. Require exact physical return before clearing tactical target, mission resumed, one selection, history <=16 and no teleport.
- A2 OPEN; no full 12k before five consecutive strict 8/8; C4 save/reload OPEN.


## 2026-11-17 — IDX4 first-node DROP origin fix

- Commits: `b763b11245f0fdf1864c49cfd0100e451f40abd8`,
  `2518d70396d6c500efb241f522c6f53eef6a022c`,
  `183b76675761a69f2ca2b501dc02311cba412572`,
  docs `bc38d43a2085fef4cd91fad90afb91c95adacda2`.
- Harness validation pending on exact current HEAD. Expected DROP policy test: 12 assertions.
- Report: `2026-11-17-A2-IDX4-FIRST-NODE-DROP-ORIGIN-FIX.md`.


## 2026-11-17 — IDX4 executable vertical take-off recovery

- Harness run `a2n-20261116-213836` established that origin resolution worked but vanilla
  same-column vertical `moveTo` returned a one-node path at live y93 instead of ascending to y96.
- Published bounded auxiliary navigation via existing `NavPlanner.plan`. Only complete routes
  to the exact take-off using WALK/STEP_UP/JUMP_UP are accepted; no DROP/BREAK/BRIDGE/BUILD.
- Main DROP route/cursor is suspended and restored only after exact-Y physical take-off with
  support and fit. Recovery waypoints require exact occupancy; JUMP_UP uses the existing actuator.
  Planning failure, incomplete route, or stall fails closed and replans from the live position.
- No safety guards or budgets were relaxed. Test expected: `NAV_DROP_TAKEOFF_POLICY_TEST` 16
  assertions; `NAV_ROUTE_NODE_POLICY_TEST` 6.
- Commits: `df3b9e46`, `ebeda4de`, `2cc3aa50`, `d79189aa`, `d7056617`, `800329f6`.
- Report: `2026-11-17-A2-IDX4-VERTICAL-TAKEOFF-RECOVERY-FIX.md`.
- PENDING HARNESS; ChatGPT did not execute static or runtime checks.


## Latest checkpoint — 2026-11-17 A2 IDX4 STEP_UP execution correction (PENDING HARNESS)

- Run `a2n-20261116-225217` on `38a4b52e`: static PASS; A2 Run 1 FAIL 5/8 strict. IDX4 accepted one STEP_UP but did not climb; later plans reported 901/900.
- ChatGPT added a guarded natural STEP_UP assist for DROP recovery: only adjacent one-block climbs with blocked lower step, headroom, destination fit and real support; uses MoveControl + JumpControl, never direct velocity or teleport. Exact physical occupancy remains required.
- Corrected NavPlanner's expansion guard to check before incrementing; 900 is now the maximum, never 901. Budget itself unchanged.
- Added pure policies and extended `NavDropTakeoffPolicyTest` to 25 assertions; expected route-node test remains 6.
- Production code checkpoint before handoff documentation: `491b7d0170501e9d86433a52d2703395a4029b06`.
- Report: `docs/autonomous-village/2026-11-17-A2-IDX4-STEP-UP-EXECUTION-FIX.md`.
- PENDING HARNESS on exact current HEAD. Static checks first, then A2 Run 1 only. IDX7/IDX8 untouched. No Run 2 unless 8/8 strict; no 12k until five consecutive 8/8 strict runs. C4 save/reload OPEN.


## 2026-11-17 — IDX4 bounded airborne landing anchor (PENDING HARNESS)

- Harness on `b3064596` / production `190bb657`: static PASS, A2 Run 1 FAIL 5/8 strict.
- IDX4 emitted only WAIT_GROUNDED; one sample had feetValid=true, support=true, fits=true, but onGround=false.
- Published bounded horizontal landing guidance through MoveControl, only over the current valid/supported/fitting feet cell. No A* or jump is allowed until a later tick reports onGround=true.
- Added four pure assertions; expected DROP policy test total 36. WAIT trace includes velocity and landingAnchor.
- Report: `2026-11-17-A2-IDX4-LANDING-ANCHOR-FIX.md`. PENDING HARNESS. A2 Run 1 only after static PASS; no Run 2 unless 8/8 strict; no 12k until five consecutive 8/8 strict.
- C4 `assignmentsClean=false` remains independent and unchanged; IDX7/IDX8 untouched.


## 2026-11-19 — Revisión del orden de decisión de traversal (diagnóstico; sin cambios de producción)

El usuario propuso evaluar el orden: avanzar → romper si bloqueado → excavar si la ruta necesita bajar → escalar si necesita subir. Se revisó el código actual en la rama `feature/autonomous-village`:

- `AggressiveZombieEntity.java`, blob `00fb9c6c6131de715ebb4afe66d6d0585e8910dc`.
- `NavExecutor.java`, blob `2055abca5ad2b1dc90e168394406d3be9b058668`.

Hallazgos confirmados:

1. `NavExecutor` es la autoridad única de navegación normal y ejecuta la ruta validada.
2. Hay dos goals pasivos e independientes para modificar terreno cuando el zombie se atasca: `BreakBlockGoal` y `TraverseGoal`. No reclaman MOVE/LOOK; por ello sus decisiones no forman una única secuencia coordinada.
3. `BreakBlockGoal.tick()` usa su propio detector de falta de movimiento. En marcha sin target intenta `breakBrechaAhead` limitado al anillo real; con target rompe obstáculo o escalón según altura del target.
4. `TraverseGoal.tick()` también detecta falta de movimiento. Actualmente:
   - si target/centro está más de 1 bloque abajo, intenta `cavarHaciaAbajo` primero;
   - si está más de 1 bloque arriba, intenta `apilarBloqueParaSubir` primero;
   - si no tuvo éxito, prueba `puentearHacia` y `apilarBloqueParaSubir` en orden aleatorio;
   - si todavía no hizo nada, vuelve a intentar `cavarHaciaAbajo`, sin exigir que la ruta haya seleccionado una transición DROP válida.
5. `TraverseGoal.objetivoDeLaMarcha()` toma el target de combate vivo o, si no existe, el centro de aldea. Es un destino estratégico/táctico, no necesariamente el siguiente nodo de la ruta. Por eso su coordenada Y global no es evidencia suficiente para excavar/escalar localmente.
6. El comentario histórico en el código documenta que la selección por altura ya provocó excavación dominante y que los intentos con orden fijo también dieron resultados incorrectos. No se debe resolver con un simple intercambio ciego de llamadas.

Dirección de diseño para la corrección (pendiente de implementación):

- Mantener `NavExecutor` como fuente de verdad: inspeccionar la transición/nodo activo y el motivo de no progreso antes de alterar terreno.
- Si la ruta tiene siguiente paso WALK/JUMP/STEP_UP/DROP y es físicamente válido, dejar avanzar; no ejecutar herramientas de terreno por una diferencia de Y del destino final.
- Si el paso está bloqueado, preferir una brecha ya abierta y transitable; si el obstáculo de la ruta es rompible y está dentro del contrato de asedio, romperlo antes de crear túneles/hoyos alternativos.
- Construir escalón solo ante una transición de subida local que la ruta/geométrica valide y con soporte/headroom.
- Excavar solo ante una transición DROP real y validada, nunca como fallback genérico por target inferior ni como último intento incondicional.
- Coordinar o retirar la duplicación de decisiones entre `BreakBlockGoal` y `TraverseGoal`; evitar que dos detectores de atasco emitan acciones incompatibles sobre el mismo zombie.
- Añadir políticas puras y tests que cubran prioridad WALK/avance, BREAK de obstáculo, DROP validado, STEP_UP/BUILD validado, target inferior sin DROP (no cavar), y ausencia de transición de ruta (no acción vertical).
- Preservar presupuestos, protección del recinto, restricciones de block entities salvo la futura excepción atómica específica del portón, y todas las invariantes A2/C4.

Estado: diagnóstico source-level solamente. No se modificó producción, no se ejecutó build/test/lint/runtime. Este análisis no sustituye el checkpoint inmediato de Harness STATIC ONLY para P0 indicado arriba. No autoriza runtime. Tras cerrar ese checkpoint, implementar el rediseño coordinado y someterlo a STATIC ONLY antes de solicitar autorización de runtime.


## 2026-11-21 — BUILD/BREAK static PASS + DROP source audit

- Harness static validation PASS on exact production HEAD `7bd26569da11e0a61de0af86124bf6fc6666e7fe`; documentation HEAD advanced to `fd5940ba579ae3089e072e2870811461e4073c89`. Compile, test, policyTest, strict lint and diff-check PASS; 57 named tests; no runtime/world/production/test modifications. Report: `2026-11-21-A2-BUILD-PROVENANCE-BREAK-DIAGNOSTICS-STATIC-VALIDATION.md`.
- ChatGPT source-only DROP audit: `NavExecutor.tickDropEdgeStep` aborts after 21 consecutive ticks without >0.01 reduction in horizontal distance to landing center, provided complete AABB support has not cleared. This does not prove the mob was stationary. Abort telemetry omits distance sequence, no-progress count, velocity, grounded and AABB. No behavior fix is justified yet.
- Report: `2026-11-21-A2-DROP-EDGE-STEP-SOURCE-AUDIT.md` (commit `b9e3f31f9ab99f53c77af988e84af116f42ebb1f`).
- Next: Harness read-only correlate all 18 IDX6 aborts with selected edge, commands, progress, route-node changes and route-guard events in existing logs; verify IDX6 UUID against that run's spawn records. Separately map killer UUID `cc4b9c97-d8f3-40e3-aee1-cf233feab912` against spawn records from the exact run where `minecraft:mob_attack` was captured. No runtime, no production/tests edits.
- Runtime authorization remains consumed. No Run2/retry, C4 standalone or Full12K. A2 OPEN; last runtime 1/8 strict, 2/8 perimeter. C4 integrated PASS only.


# CHECKPOINT 03-dic-2026 — SALUD DE MINIONS

- **Incidente reproducido por el usuario:** lobos y wisps recuperan salud completa al reingresar y también durante el combate.
- **Causa compartida:** `IPassiveMinionUpdater.applyPassives()` establecía salud máxima al reaplicar cada modificador; además, `SoulWisp.updateLevel()` y `SoulBear.updateLevel()` inicializan salud completa cuando el gestor periódico vuelve a adoptar minions.
- **Corrección publicada:** reaplicación de pasivos conserva el déficit de salud; `prepareAdoptedMinion()` captura y restaura el déficit después de actualizar nivel/pasivos para lobos, wisps y osos.
- **Regeneración legítima:** `WISP_REGENERATION` se conserva.
- **Commits:** `1ed90cd4` (pasivos), `6d16497c` (adopción), `d97afef4` (documentación).
- **HEAD publicado:** `d97afef413f6ac6309c5ed35feeca616e726ac6d`.
- **Pendiente:** Harness sincroniza y ejecuta solo `compileJava compileTestJava`; después prueba funcional en Minecraft. No declarar runtime PASS hasta probar carga de chunk y reingreso.

# CHECKPOINT 08–09 DIC 2026 — LIVENESS A2N HEADLESS

- Informe completo: `docs/autonomous-village/2026-12-08-A2-HEADLESS-LIVENESS-AND-TICKING-TICKETS.md`.
- Run `nav-siege-liveness-20261208k` probó que, con cero jugadores, las entidades dejaban de recibir `aiStep()` cerca del tick 300 pese a que el callback de snapshots seguía activo. 9,600 muestras: `noAi=false`, `effectiveAi=true`, `meleeHold=false`; queda falsificada la hipótesis de pausa melee para ese run.
- Corrección: `A2HarnessTicketController` registrado en el mod event bus; el harness usa `TicketController.forceChunk(..., ticking=true)` para 289 chunks y libera todos los tickets al cerrar. El TSV ahora registra `entityTicking` y `serverPlayers` (20 columnas).
- Build diagnóstico `gradle -Pa2nDiagnostics=true compileJava --console=plain` PASS (job `33d9bec9-de8b-4f96-8d6b-4818a395b927`, Java 21, exit 0, BUILD SUCCESSFUL).
- Run `nav-siege-liveness-20261208m` confirmó liveness hasta raid tick 1200: 9,600 filas, 8/8 atacantes con `entityTickCount=1199`, `aiStepCalls=1199`, `entityTicking=true`, `serverPlayers=0`; 289/289 tickets liberados.
- El resultado de m fue `C4_FAIL`, no por liveness: 0/4 guardias combatieron, 0 atacantes entraron al interior de la muralla, 3/8 entraron alguna vez al perímetro y 11/12 profesionales reanudaron. El clérigo UUID `4be38bd6-6afb-4e8d-8f15-0e02c8bd9c21` quedó con `JOB_SITE=none` y ningún goal activo; debe investigarse.
- Movimiento en m: IDX1 15.20 bloques, IDX2 29.86, IDX3 24.35, IDX4 1.71, IDX5 34.60, IDX6 29.81, IDX7 9.03, IDX8 7.45. IDX4 sigue en planificación global (1,606/8,000 expansiones al tick 1182); IDX7 agota búsqueda de 900 expansiones cerca de un obstáculo. Son pendientes de navegación, no de entity ticking.
- Run extendido `nav-siege-liveness-20261208n` en curso (job `51e8f0e0-94c3-462e-b1b6-41743981364c`), fases A=600/B=6000/recuperación=100, GameDir nuevo, controller `ticking=true`. Último snapshot visto: tick 600, 8 vivos, 2 entraron al perímetro, 0 dentro de muralla. Leer `fin.txt` y analizar TSV al concluir.
- No se ha ejecutado la campaña A2N oficial ni se ha saltado su guard de rama/árbol limpio. No modificar mundos persistentes.

## ADDENDUM DE CONTINUIDAD — PLANIFICACIÓN LOCAL INCREMENTAL (08-dic-2026)

- Revisión y corrección documentadas en 2026-12-08-A2-INCREMENTAL-LOCAL-PLANNER-REVIEW.md.
- Se detectó que la primera llamada de asedio a planExactIncremental heredaba el contrato restringido de recuperación DROP y excluía DOOR/BREAK/BRIDGE/BUILD. Se separó exactGoal de exactRecoveryRules y se creó planLocalIncremental para el waypoint local exacto con el grafo completo.
- Se restauró HORIZONTAL_RANGE=48 (el planificador local previo usaba 48; no 44). Se añadieron pruebas de transiciones para el modo local completo y para la recuperación DROP restringida.
- Job combinado de validación en curso: 0aa6de53-aa5a-439a-bc5c-1ad2b4f570d4, gradle -Pa2nDiagnostics=true compileJava compileTestJava test --console=plain, Java 21. Consultar estado terminal antes de declarar PASS.
- Qwen 4 conectado y ping mínimo exitoso; las solicitudes de auditoría técnica devolvieron respuesta vacía. No atribuirle hallazgos. Se conserva la revisión independiente previa, pero no cubre este cambio nuevo.
- Tras PASS, siguiente paso: un runtime de asedio corto en GameDir desechable nuevo con ticking tickets y trazas; no tocar mundos persistentes ni saltar guard del launcher oficial. A2 sigue abierto hasta evidencia de entrada al interior de la muralla.

## ADDENDUM DE CONTINUIDAD — RESULTADO RUNTIME Q (09-dic-2026)

- El runtime extendido `nav-siege-liveness-20261208q` terminó: job `bb068d96-a5b5-4d19-86ed-449e5b34a244`, Gradle Wrapper 8.8 / Java 21, exitCode=0.
- Resultado formal: C4_PASS; 4/4 guardias combatieron, 12/12 trabajadores reanudaron, 0 bajas, 0 fallos de instrumento.
- A2 no aprobado: 5 atacantes vivos, 3 muertos, 4/8 entraron al perímetro alguna vez, 1/8 dentro de la muralla al final; 20 bloques de pared faltantes y 10 columnas no sólidas. El arnés indica que no hay umbral A2 contratado; no declarar PASS/FAIL.
- Traza: 76.511 líneas, 440 búsquedas locales pendientes, 81 completadas, 253 inicios globales, 137 reinicios y 82 cierres globales. Persisten casos IDX3 (BUILD/feet), IDX4 (descenso desde altura), IDX7 (post-BREAK) e IDX8 (ascenso).
- Qwen 4 recibió una auditoría independiente con esta evidencia; el endpoint agotó timeout y luego devolvió respuestas vacías. No se atribuyen conclusiones a Qwen; reintentar cuando el endpoint responda.
- Informe consolidado: `2026-12-08-A2-INCREMENTAL-LOCAL-PLANNER-REVIEW.md`. Siguiente paso: resolver por separado IDX3/4/7/8 con evidencia por transición; no aumentar presupuestos a ciegas y no ejecutar campaña oficial hasta fijar el criterio A2.

## CORRECCIÓN DE ESTADO A2 Y RECONCILIACIÓN DE RAMA (09-dic-2026)

- La nota anterior que decía que A2 no tenía criterios contractuales era incorrecta/incompleta. Existe `A2-ACCEPTANCE-CRITERIA.md` (aprobado por el usuario el 14-nov) y existe cierre posterior `2026-11-22-A2-FINAL-ACCEPTANCE-AND-CLOSURE.md`; `01-navigation-architecture.md` también registra A2 CLOSED — ACCEPTED con 8/8 entradas estrictas en tres corridas completas de 12.000 ticks y C4_PASS.
- Hay una discrepancia que debe preservarse explícitamente: el contrato inicial también exigía al menos un atacante vivo dentro al tick 12.000, mientras que el informe de cierre lista `vivos=0` y `dentroParedAhora=0` en los resúmenes de fase B. No reescribir el histórico ni afirmar que ese requisito final se cumplió; la aceptación posterior documentada se basó en 8/8 entradas estrictas y C4.
- El runtime q de 3.600 ticks es solo una prueba diagnóstica de la rama de trabajo; no es comparable como campaña oficial ni revoca el cierre histórico. La rama actual incorpora cambios posteriores a A2 y requiere una regresión completa de 12.000 ticks si se quiere validar que la nueva navegación conserva la aceptación.
- `git fetch origin` se completó. `fix/nav-planner-resumable-zombies` está divergida de `origin/feature/autonomous-village`: 12 commits solo locales y 5 solo remotos. No se hizo merge/rebase/pull; el árbol sigue sucio y debe preservarse.
- Fallos de herramientas en esta continuación: dos errores `ReferenceError` provinieron de nombres de variables incorrectos en la orquestación JS de ChatGPT; algunas llamadas AegisDesk devolvieron temporalmente error interno y luego se recuperaron (diagnóstico READY, Git y lectura de archivos OK). No se atribuye toda la interrupción al servicio AegisDesk.
- Qwen 4: conexión y listado de modelo OK, pero auditoría devolvió timeout y `LOCAL_LLM_EMPTY_RESPONSE`; no se obtuvo revisión independiente.

## RUN ACTUAL — REGRESIÓN DE NAVEGACIÓN A2 (09-dic-2026)

- Job completado con exitCode=0: `e0754e42-8862-40d3-b2d3-d52390829a6b`; RunId `nav-siege-regression-20261209t`.
- Ejecución con fase A=3.000, fase B=12.000, recuperación=1.200, GameDir desechable `build/a2n/nav-siege-regression-20261209t/game`.
- Flags de diagnóstico válidos: traceNav=true y traceGlobalSearch=true; servidor NeoForge arrancó, fixture producción OK, 8/8 atacantes spawn y asedio registrado.
- En el corte inicial de 641 ticks: 91 búsquedas locales pendientes, 31 completas, 70 inicios globales, 13 reinicios, 32 cierres globales, 3.116 eventos BREAK_, 430 DROP_, 0 BUILD_. No inferir resultado final.
- Consultar job hasta terminal y leer `build/a2n/nav-siege-regression-20261209t/fin.txt`, `estado.txt` y `nav-trace.log`. El intento `...s` fue INVALIDO por desactivar traceGlobalSearch; no usarlo. El intento `...r` fue detenido durante carga inicial y no tocó el mundo persistente.
- Corte actualizado: tick 3.881; 70.553 líneas de traza, 422 local pending / 77 complete, 192 global starts / 86 restarts / 78 complete, 19 BUILD_, 3.633 BREAK_, 1.276 DROP_. IDX3 local 696/900; IDX4 global 4.619/8.000; IDX8 global 5.393/8.000. Los tres siguen progresando o esperando ruta; el resultado final está pendiente.

- Resultado terminal t: 8/8 spawn; 5/8 entraron al radio exterior 71; 4/8 alcanzaron alguna vez el radio interior 62; al tick 12.000 quedaban 3 vivos, 5 muertos y 0 vivos dentro del radio interior. Pared 972/992, 20 faltantes, 10 columnas no sólidas. A2 FALLA bajo el cierre posterior 8/8 estricto y bajo el criterio inicial 6/8 + 1 vivo dentro; el harness aún reporta SIN UMBRAL CONTRATADO. C4_PASS, 12/12 profesionales reanudados, 0 bajas de trabajadores, 3 retirados para recuperación, 0 fallos de instrumentación.
- Causas confirmadas: IDX8 consume un waypoint WALK/STEP_UP adyacente por tolerancia de distancia sin ocupar su celda; IDX7 acepta una ruta nueva y la guarda POST_SNAP la aborta al tick siguiente por historial A→B→A heredado de la ruta anterior.
- Fixes añadidos en el árbol sucio: NavArrivalPolicy.singleNodeWaypointReached exige ocupación física del último nodo adyacente WALK/STEP_UP; NavOscillationPolicy extrae evaluación de la ventana y siembra historial nuevo al aceptar rutas; NavExecutor reinicia historial al aceptar rutas principales/tácticas/DROP. NavArrivalPolicyTest añade 4 assertions; NavOscillationPolicyTest añade 5 assertions y está en policyTest.
- Revalidar ahora: el job 4c1bd0ce-1731-4b48-b2cf-051ba3933b0d fue lanzado antes de completar los últimos cambios y no sirve como prueba final. Ejecutar de nuevo compileJava compileTestJava policyTest, luego runtime de asedio corto en GameDir nuevo con traceNav=true y traceGlobalSearch=true. Después, si IDX7/IDX8 progresan, ejecutar campaña completa 12.000 ticks.

## CONTINUACIÓN — COBERTURA COMPLETA DEL RESET DE OSCILACIÓN (09-dic-2026)

- Auditoría de asignaciones de `route` encontró que `intentarRutaGlobalValidada()` era un punto de aceptación adicional: aceptaba `global.route()` y reiniciaba `routeIndex`, pero no el historial de oscilación. Se añadió `resetOscillationHistoryForAcceptedRoute(now, "global_route_accepted")` allí también.
- No se atribuye este caso a un fallo runtime observado; es una omisión de cobertura descubierta al inspeccionar todos los puntos de asignación.
- El build anterior (job `d456006b-0757-4f58-904b-346d0b6dc6a9`) terminó exitCode=0 en 4m30s: `compileJava` y `compileTestJava` UP-TO-DATE; `policyTest` BUILD SUCCESSFUL. Pasaron `NAV_ARRIVAL_TEST`, `NAV_OSCILLATION_POLICY_TEST`, `NAV_PLANNER_STATE_TEST` y las suites restantes. Ese build precede al reset global y no lo valida.
- Build posterior en curso: `ef24e4c8-c5f3-4c51-916e-0ba1571b9801`, `compileJava compileTestJava policyTest`, Java 21 / Wrapper 8.8.
- GameDir nuevo preparado: `build/a2n/nav-siege-fixcheck-20261208r/game`; no iniciar runtime hasta conocer el resultado del build posterior.
- AegisDesk recuperó estado READY; se separan los errores internos transitorios de herramientas de los dos `ReferenceError` causados por variables mal nombradas en la orquestación. Qwen 4 respondió un saludo, pero las peticiones de análisis técnico continúan devolviendo `LOCAL_LLM_EMPTY_RESPONSE`; sin hallazgos atribuibles a Qwen.

## CONTINUACIÓN — RUNTIME FIXCHECK R (09-dic-2026)

- Build posterior al reset global: job `ef24e4c8-c5f3-4c51-916e-0ba1571b9801`, `compileJava compileTestJava policyTest`, Java 21 / Gradle Wrapper 8.8, PASS.
- Runtime `nav-siege-fixcheck-20261208r` completó 3.600 ticks, exitCode=0. C4_PASS: 12/12 trabajadores reanudados, 0 bajas, 0 trabajadores sin resolver, 5 retirados para recuperación, 0 fallos de instrumentación.
- A2 sigue abierto: 5 atacantes vivos, 3 muertos, 4/8 entraron al perímetro, 1/8 dentro de la muralla al final. Diagnóstico corto, no campaña de aceptación.
- IDX7 mostró `ROUTE_OSCILLATION_RESET` tick 2235 y no volvió a registrar el aborto inmediato `POST_SNAP_GUARD`; el bloqueo posterior es una búsqueda agotada (900 expansiones, frontera 65, routeNodes=1). Reset probablemente corrige la causa anterior, no la navegación completa.
- IDX8 ejecutó ruta local inicial de 8 nodos (X=756 a X=749), luego reinició búsqueda estratégica hacia 725,71,533 y no concluyó dentro del corte. El evento de llegada de waypoint único no se ejercitó.
- IDX3 registró `A2_LOCAL_STAIR_WAIT CADENCE_WAIT` con contador local 0/64. `NavStairTrace` estaba apagada, por lo que la causa interna de la espera no se puede afirmar.
- Se añadió a `build.gradle` soporte para `-Pa2nTraceStair=true` y `-Pa2nTraceStairCandidates=true` (candidatos de alto volumen deben permanecer false salvo diagnóstico dirigido).
- Siguiente: GameDir desechable nuevo, 1.200–1.800 ticks, `a2nTraceNav=true`, `a2nTraceGlobalSearch=true`, `a2nTraceStair=true`, candidatos false; extraer `STAIR_BUILDER_ENTER/COOLDOWN/RETURN/GATE_FALSE` por UUID de IDX3/IDX4. Después decidir la corrección de escalera con evidencia; no aumentar budgets por intuición.
- Las notas anteriores que indicaban que el runtime r no había iniciado o que el build posterior seguía en curso quedan supersedidas por este addendum.

## CONTINUACIÓN — ASCENSO DESDE SUPERFICIE PLANA (09-dic-2026)

- Run `nav-stair-diagnostic-20261208s` completó 1.800 ticks con traza de escalera habilitada; C4_PASS, 12/12 trabajadores reanudados, cero bajas, cero no resueltos y cero fallos de instrumentación.
- Causa confirmada de IDX8: `NavExecutor.intentarAscenso()` rechazaba celdas adyacentes de aire con `sin_cara`, aunque `NavClimbStepPolicy.clearable(false,false,false)` y `placeable(faceAir,headAir,topAir,support,...)` permiten colocar un escalón sobre soporte desde una superficie plana. IDX8 estaba en Y=63 sobre hielo, con misión Y=71; las cuatro celdas adyacentes eran aire y había soporte bajo ellas. El ascenso artificial no podía comenzar.
- Se corrigió el filtro: cara vacía aceptada como celda de colocación; cara sólida solo si BREAKABLE y autorizada para romper. Se mantienen comprobaciones de soporte, protección, AABB y despeje de cabeza/techo, además de aterrizaje verificado.
- La traza de escalera confirmó que el `CADENCE_WAIT` de IDX3 se agota y después coloca escaleras; no cambiar el cooldown. A 1.500 ticks IDX3 llevaba 15/24 pasos y avanzaba físicamente. El bloqueo de IDX3 es de terreno/candidatos, no un cooldown perpetuo.
- Build posterior al fix de ascenso en curso: `6324514c-b226-46dc-9b2f-23cfbd1cb2c4`, `compileJava compileTestJava policyTest`, Java 21 / Wrapper 8.8.
- Siguiente: esperar PASS; crear GameDir nuevo y ejecutar 1.200–1.800 ticks con `-Pa2nTraceStair=true`, `-Pa2nTraceStairCandidates=false`, traza nav/global activada. Para IDX8 exigir `CLIMB_STEP_START`, `CLIMB_STEP_PLACED`, `CLIMB_STEP_DONE` y ocupación grounded/support/AABB exacta en Y=64. No declarar A2 PASS por un run corto.

## RESULTADO — FIX DE ASCENSO PLANO VALIDADO (09-dic-2026)

- Build `6324514c-b226-46dc-9b2f-23cfbd1cb2c4`: PASS, `compileJava compileTestJava policyTest`, Java 21 / Wrapper 8.8. `NAV_CLIMB_STEP_POLICY_TEST`: 19 assertions PASS; arrival/oscillation también PASS.
- Runtime `nav-climb-flat-step-20261208t`: 1.800 ticks, exitCode=0, C4_PASS. 12/12 trabajadores reanudados, 0 bajas, 0 no resueltos, 0 fallos de instrumentación.
- IDX8 inició ascenso desde cara vacía en tick1, colocó en tick2, saltó y confirmó el primer paso en tick16. Después completó siete ascensos consecutivos verificados, desde Y=63 hasta Y=69, sin caída.
- En tick1782 quedó en 737,69,533 hacia 727,71,533, con búsqueda local 857/900; el corte terminó antes de observar la continuación. No afirmar misión completa.
- A2 sin umbral contratado y sin aprobar: 3/8 entraron al perímetro, 0/8 dentro al final, 6 vivos y 2 muertos. Diagnóstico corto.
- Qwen 4 sigue conectado; las solicitudes técnicas retornan `LOCAL_LLM_EMPTY_RESPONSE`, no se atribuyen hallazgos.
- Próximo: runtime nuevo de 3.600 ticks con mismo seed/configuración y trazas nav/global/stair, candidatos false. Observar si IDX8 termina la búsqueda tras Y=69 y alcanza el interior; no cambiar el fix hasta tener esa evidencia.
- Los puntos de continuidad que indicaban build pendiente o que solo se había probado un paso quedan supersedidos por este addendum.

## CORRECCIÓN DE CONTINUIDAD — CONTRATO A2 Y FALLOS DE AEGISDESK (09-dic-2026)

- No es correcto afirmar que A2 carece de umbrales. El contrato aprobado está en `A2-ACCEPTANCE-CRITERIA.md`: 8 spawns, al menos 6/8 dentro del recinto antes de tick 12.000, al menos 1 atacante vivo dentro al tick 12.000, ningún superviviente en FAILED ni sin progreso medible en los últimos 1.200 ticks y C4 PASS.
- El cierre formal `2026-11-22-A2-FINAL-ACCEPTANCE-AND-CLOSURE.md` documenta tres corridas consecutivas más estrictas con 8/8 DENTRO-PARED y C4_PASS a 12.000 ticks. Para regresiones del código posterior al cierre, conservar la barra estricta 8/8; no rebajarla.
- El mensaje del arnés `SIN UMBRAL CONTRATADO` no elimina el contrato documental. El runtime q de 3.600 ticks es solo diagnóstico.
- AegisDesk ya se recuperó: `get_diagnostics=READY`, permisos READ/WRITE/EXECUTE válidos y `git_status` exitoso. Los errores internos fueron transitorios. `write_file` reportó error interno, pero `ExtractA2NavTraceEntity.java` quedó creado; comprobar el efecto antes de repetir escrituras.
- Qwen 4 anuncia el modelo por `/v1/models`, pero chat/análisis devuelve `LOCAL_LLM_EMPTY_RESPONSE`; `ollama/qwen3.5:9b` da HTTP 404. No fingir revisión independiente; mantener el encargo y reintentar cuando entregue texto.
- Build completo en curso en esta sesión: job `7f5944d9-5141-4bc8-9793-bea4c10c1f07`, Java 21, Wrapper 8.8, `compileJava compileTestJava test --console=plain -Pa2nDiagnostics=true`. Consultar estado terminal.
- Tras PASS, ejecutar un runtime diagnóstico nuevo de 3.600 ticks con `traceNav=true`, `traceGlobalSearch=true`, `traceStair=true`, candidatos false y GameDir desechable nuevo. No lanzar la campaña oficial mientras la rama esté WIP/dirty; no saltar su guard.

## AUDITORÍA DE REINICIOS A* — 09-dic-2026

- Informe detallado: `2026-12-09-A2-SEARCH-RESTART-ROOT-CAUSE.md`.
- `git fetch origin` completó; `fix/nav-planner-resumable-zombies` coincide con `origin/fix/nav-planner-resumable-zombies` (0/0 commits exclusivos). El bloqueo de runtime es el árbol dirty, no divergencia remota; no se hizo stash/reset/commit ni se saltó la guarda.
- Recuento reproducible del `nav-trace.log` de `nav-siege-regression-20261209t`: 144 `GLOBAL_SEARCH_RESTART` (el checkpoint anterior decía 137); 118 cambiaron el start, 36 el objetivo, 16 ambos y 6 mantuvieron ambos extremos. Las categorías se solapan.
- IDX4: 17 reinicios, 15 con start distinto; IDX8: un reinicio con start 756,63,533 → 749,63,533 y 6 expansiones perdidas. IDX3 no registró `GLOBAL_SEARCH_RESTART`, pero sí cancelaciones explícitas por `terrainChanged` y `intentarPlanDeTunel`.
- Se encontró que `terrainChanged()` cancelaba la búsqueda estratégica, pero no `siegeLocalSearchHandle`; se añadió `cancelSiegeLocalSearch()` para invalidar también la frontera local ante cualquier cambio de terreno verificado.
- `GLOBAL_SEARCH_RESTART` ahora incluirá fingerprints, modos y límites anteriores/nuevos para separar causas cuando start y objetivo no cambien.
- Build de instrumentación/cancelación: job `ca504b18-3a7b-45dd-9e68-e8353f23d0ac`, PASS, pero anterior a la integración completa del anclaje/rebase.
- Build final posterior a la integración: job `c18c2634-79f6-4d62-956c-7271e0c798eb`, `compileJava compileTestJava policyTest`, Java 21 / Wrapper 8.8, exitCode=0, BUILD SUCCESSFUL (6m47s). Las cinco aserciones de `NavRouteRebasePolicy` pasaron dentro de `NAV_PLANNER_STATE_TEST`.
- Corrección de continuidad implementada en el árbol de trabajo: global/local conservan un origen anclado con deriva máxima de 8 bloques y reconectan solo en un nodo exacto de ruta; si no hay coincidencia, descartan y replanifican desde la posición física. `terrainChanged()` cancela ambas sesiones. Se añadió `NavRouteRebasePolicy` con cinco aserciones y generación de sesión para no subcontar expansiones tras reinicios internos. Build PASS; runtime posterior pendiente porque el árbol sigue dirty y la política del arnés impide lanzar la campaña oficial sin rama/árbol limpios. No saltar la guarda ni ejecutar rutas desconectadas.
- Build de integración final `c18c2634-79f6-4d62-956c-7271e0c798eb`: compileJava compileTestJava policyTest PASS (6m47s), con cinco aserciones de rebase verificadas. Compilación de los últimos ajustes de traza `7cb10655-0f89-4c5e-9e89-dd2cf37d25b4`: compileJava compileTestJava PASS (1m27s). `NAV_GLOBAL_SEARCH_PENDING` ahora registra ancla y posición actual.
- Qwen 4 aparece en `/v1/models`, pero chat/análisis responde HTTP 400; no se obtuvo auditoría independiente.

## ADDENDUM VIGENTE — RESULTADO BUILD Y RELEVO DE DIRECCIÓN A QWEN 4 (09-dic-2026)

- Directiva del usuario: Qwen 4 asumirá la dirección técnica **después de que ChatGPT cierre los pendientes actuales**. El usuario aclaró que todavía no hará el relevo; ChatGPT continúa ejecutando este bloque de cierre y no debe enviar aún el handoff. Política actualizada en `AGENTS.md` y `CHATGPT-COLLABORATION-POLICY.md`.
- Transferencia efectiva BLOQUEADA: AegisDesk expone solo `local_llm_chat` y `local_llm_analyze_code`, acciones de texto sin herramientas de workspace/Git/ejecución. Análisis de extractos reales de `NavExecutor.java`/`NavPlanner.java` devolvió HTTP 400. No atribuir hallazgos a Qwen ni afirmar acceso directo.
- Requisito para completar relevo: implementar agente AegisDesk con ciclo de herramientas restringido a `/workspace`, lectura/escritura, Git y ejecución Gradle/Java, estado de jobs y trazabilidad. Ver `2026-12-09-QWEN4-LEADERSHIP-HANDOFF-AND-BUILD-RESULT.md`.
- Build incremental posterior al parche: job `4ca60f3b-027a-473a-ac63-2a1c5790b960`, `compileJava compileTestJava policyTest`, Java 21 / Wrapper 8.8, exitCode=0, BUILD SUCCESSFUL (5m27s); `policyTest` ejecutado y PASS.
- Suite completa posterior al parche: job `fa4d48ce-7b07-4cba-8600-566c7562ed4a`, `gradle test --console=plain -Pa2nDiagnostics=true`, Java 21 / Wrapper 8.8, exitCode=0, BUILD SUCCESSFUL (8m28s). Food integration/NBT, policyTest, 416 aserciones Skills, 648 aserciones Village persistence y 15 casos POI PASS. En VillagePersistenceIntegrationTest hubo warnings de JNA/OSHI por no poder mapear una librería nativa, pero la suite terminó con `VILLAGE_PERSISTENCE_INTEGRATION_TEST: OK (648 assertions)`.
- Lint original `python tools/lint_aldea.py --strict` no pudo arrancar: el contenedor no contiene `python3`. Se ejecutaron las 12 reglas equivalentes sobre los 17 archivos vigilados: 0 infracciones; `VillageGenerator.java` no está modificado, por lo que I9 no aplica. Revisión del diff staged por archivo: 0 trailing whitespace/conflict markers después de convertir los hard breaks Markdown de dos documentos Qwen a backslash.
- Runtime diagnóstico posterior al parche: run `nav-siege-postpatch-diag-20261209y`, servidor dedicado real, GameDir aislado, 3.600 ticks + 1.200 de recuperación. 8/8 spawn; 4/8 entraron al perímetro; 4 murieron tras entrar; 0 dentro al final. La traza tiene 7 `GLOBAL_SEARCH_RESTART` frente a 144 en el run anterior; IDX3/4/7/8 seguían con búsquedas pendientes al tick 3.600. No es la aceptación de 12.000 ticks.
- C4 PASS en ese mismo run: 4/4 guardias combatieron, 12/12 trabajadores reanudados, 0 bajas, 0 no resueltos, 11 job-site assignments sin huérfanos/duplicados. Informe `2026-12-09-A2-POSTPATCH-DIAGNOSTIC-RUNTIME.md`.
- A2 permanece OPEN hasta campaña de aceptación completa de 12.000 ticks posterior al parche.
- Segundo run completo `nav-siege-full-20261209z` fue interrumpido en t=7018, no es un veredicto A2. IDX1 quedó en `DROP_TAKEOFF_RECOVERY_WAIT_GROUNDED` (onGround=false, soporte/feet/AABB válidos, velocity=0) durante miles de ticks. IDX8 repitió búsquedas locales de 900 expansiones sin ruta; IDX3/IDX7 aceptaron parciales pero progresaron muy lentamente. Global restarts permanecieron en 7. Informe `2026-12-09-A2-DROP-GROUNDING-AND-LOCAL-SEARCH-FORENSICS.md`.
- Fix de grounding implementado en el workspace: `NavDropGroundingPolicy` aplica nudge vertical pequeño solo tras 20 ticks estables, con pies/soporte/AABB válidos, no-fluid y colisión en sonda descendente de 0.40 bloques. Añadió 9 aserciones a `NavPlannerStateTest`; compileJava/compileTestJava/policyTest PASS (job `dc41dea7-9bad-472f-987e-d15cf7b827d5`). Suite completa `gradle test` post-fix job `11a57ba0-eb3f-4f86-8744-789500a37cf3` en ejecución al checkpoint.
- Se añadió `NavSiegeSearchPriorityPolicy`: `tryPlan` debe avanzar una búsqueda global estratégica pendiente antes de reintentar A* local de asedio (900 expansiones). Cuatro aserciones cubren siege+pending, siege sin pending, no-siege+pending y no-siege sin pending. Evento `SIEGE_GLOBAL_SEARCH_PRIORITY` limitado a 1 cada 20 ticks.
- Validación fresca tras ambos fixes: job `94060d7a-cd99-4745-8f24-678ab1876f95`, `compileJava compileTestJava policyTest`, Java 21 / Gradle Wrapper 8.8, exitCode 0, `BUILD SUCCESSFUL in 5m06s`; `NAV_PLANNER_STATE_TEST` incluye y pasa las 9 aserciones de grounding y 4 de prioridad global. El full `gradle test` previo expiró sin resultado recuperable; no marcarlo PASS.
- Relevo: al concluir esta etapa, Qwen 4 queda designado para tomar la dirección técnica. Leer primero `2026-12-09-QWEN4-LEADERSHIP-HANDOFF-AND-BUILD-RESULT.md`; el usuario todavía no ha iniciado el relevo operativo. No atribuirle los cambios de esta sesión.
- Próximo: obtener resultado terminal del job; ejecutar run diagnóstico corto en GameDir nuevo y confirmar `DROP_TAKEOFF_GROUNDING_PROBE/NUDGE` y `SIEGE_GLOBAL_SEARCH_PRIORITY`, verificar progreso físico IDX8 y restantes. Después repetir C4 antes del A2 12.000 ticks.

## ADDENDUM VIGENTE — VALIDACIÓN E846B017: C4_PASS EN CAMPAÑA COMPLETA DE 12.000 TICKS (09-dic-2026)

### Estado y gates estáticos

- HEAD verificado: `e846b017` — "fix(nav): recover DROP grounding and prioritize siege search", rama `fix/nav-planner-resumable-zombies`, árbol limpio antes de gates.
- Gates estáticos en verde sobre ese SHA: `gradlew test --console=plain -Pa2nDiagnostics=true` → BUILD SUCCESSFUL (2m 55s, log `build/static-gates/test-full-*.log`, GRADLE_TEST_EXIT=0); `python tools/lint_aldea.py --strict` OK; `git diff --check` OK.

### Runs ejecutados (GameDir desechable vía PrepareA2nGameDir --accept-eula, autorizado operativamente por commit 253a0839)

- Corto diagnóstico `nav-siege-dropfix-diag-20261209aa` (PhaseA=3000): exit 0, `fin.txt = C4_PASS (raid)`. Marcadores: DROP_TAKEOFF_RECOVERY_WAIT **2** (run z: 673), SIEGE_GLOBAL_SEARCH_PRIORITY **93** (run z: 0), GROUNDING_PROBE **1** (run z: 0).
- Campaña completa `nav-siege-dropfix-full-20261209ab` (`build\a2n\nav-siege-dropfix-full-20261209ab\`, PhaseA=3000, **PhaseB=12000 explícito** — el default del arnés es 6600 y NO basta; RecoveryTicks=1200): exit 0, BUILD SUCCESSFUL (12m 33s), terminación limpia (el propio `cerrar()` del arnés hace halt → sin procesos java huérfanos).
- `fin.txt` de la campaña: `C4_PASS (raid) - guardasCombatieron=true profesionalesReanudados=true asignacionesJobSiteLimpias=true supervivientes=15 trabajadoresEsperados=12 trabajadoresVivos=12 trabajadoresReanudados=12 bajasTrabajadores=0 trabajadoresNoResueltos=0 retiradosParaRecuperacion=3 jobSite=[11, 0, 0] fallosDeInstrumento=0`.
- Marcadores en la campaña completa (`nav-trace.log`): DROP_TAKEOFF_RECOVERY_WAIT **5**, SIEGE_GLOBAL_SEARCH_PRIORITY **346**, GROUNDING_PROBE **2**. El bucle `DROP_TAKEOFF_RECOVERY_WAIT_GROUNDED` del run z (673 eventos, stall real) queda descartado a escala runtime: los dos fixes de e846b017 funcionan.
- Veredicto A (t=3000): entraron 4/8, vivos 7; idéntico al run corto → determinismo preservado entre corridas. Veredicto B (~t=12000): termina por presupuesto, no por stall; entraron 5/8, vivos 3, muertos 5 (cuenta cierra en 8). Ambos "SIN UMBRAL CONTRATADO" = informativos; el criterio oficial es C4_PASS.
- **Matiz de aceptación A2**: con 5/8 dentro antes de tick 12.000, la campaña NO cumple aún el criterio numérico documentado (`A2-ACCEPTANCE-CRITERIA.md`: ≥6/8 dentro). C4 queda cerrado; A2 permanece OPEN hasta satisfacer ese umbral o que la dirección lo redefina explícitamente. No declarar cierre total de A2 sobre esta campaña.
- idx=3 ("lento" en muestreo único): 333 registros RAID PROX muestran avance monótono dist 74.75→66.81 entre t=5360 y t=11760 bajo túneles incompletos (`tunel={planes=2/4 pasos=6/6}`, `ascensos=0/12`) → progreso saludable y lento, NO stall; corrección de la lectura anterior basada en una sola muestra.
- Trazas de ejercicio del camino de agotamiento: `[Siege] asaltante #293 RUTA GLOBAL ... presupuesto global agotado rutaFrente=0` (~t≈7640) dentro de fase B, sin degradar la campaña. Para el informe forense de run z.
- Comando verificado (ruta manual LEEME §5 L519–528; el launcher oficial hardcodea `$branchExpected='feature/autonomous-village'` y no aplica en esta rama): `gradlew.bat runServer -Pa2nDiagnostics=true -Pa2nPopulationQueryHarness=true "-Pa2nGameDirectory=build\a2n\<runId>\game" -Pa2nMode=raid -Pa2nMaintenanceHook=true "-Pa2nRunId=<runId>" -Pa2nTraceNav=true -Pa2nTraceGlobalSearch=true -Pa2nPhaseA=3000 -Pa2nPhaseB=12000 -Pa2nRecoveryTicks=1200 --console=plain`.

### Quirks del arnés documentados (verificación solo lectura, sin cambios al harness)

- `RESUMEN ARNES: casos=0/0` es comportamiento esperado en modo raid: `casosOk/casosTotal` (A2NavHarness.java:52–53) solo se incrementan en el runner de population-query (:2653–2655). No es un defecto.
- `estado.txt` de 0 bytes también es esperado: fin.txt recibe el veredicto por parámetro `detalle` (:2706), mientras estado.txt escribe un StringBuilder estático distinto `DETALLE.toString()` (:2708) que el modo raid nunca rellena. Los detalles reales viven en fin.txt/srv.log.
- Líneas RAID PROX existen solo para idx=1..6; la contabilidad de Veredicto B (5 muertos + 3 vivos = 8) es la autoritativa.

### Auditorías paralelas (DeepSeek subagents, usuario autorizó delegación explícita el 09-dic-2026 tras fallo HTTP 400 de Qwen/AegisDesk en texto)

- **Auditoría A — revisión estática del diff e846b017**: agente `diff-reviewer`, informe `2026-12-09-LEAD-DIFF-REVIEW-E846B017.md` (136 líneas). Conclusión: lógica internamente consistente; gates correctos (`instanceof AggressiveZombieEntity && getWorldSiegeIndex()>=0`, NavExecutor.java:5128–5129 → guardias/aldeanos inalcanzables); bookkeeping C4 hurt()/die() intacto (:790–804, :812–827); anclaje/rebase sin cambios (:1612/:1657/:4931). Dos HIPÓTESIS abiertas (no bloqueantes para C4): (a) posible circularidad entre búsqueda global pendiente y fuga de escape que exige plan local completado (:5131–5145 vs :1826–1834); (b) reingreso del nudge de grounding sin contador/plazo en :6944–6953 → livelock teórico solo sobre geometría patológica (fluido o sonda 0.40 ciega a colisionadores finos). Recomendaciones aceptadas para la siguiente iteración: contador/plazo en el reingreso; ampliar fuga de escape para cancelar búsqueda global agotable; tests de secuencia (reset de marcador + cadencia 20 ticks) y composición de puerta (:5128–5131). No hay rastro del livelock en runtime: solo 5 eventos RECOVERY_WAIT y 2 GROUNDING_PROBE en 12.000 ticks.
- **Auditoría B — forense independiente del run z retenido** (`build\a2n\nav-siege-full-20261209z\`, `nav-trace.log` 35.8 MB): agente `trace-forensics`; la primera ejecución falló justo antes de escribir el informe y fue reanudada por `lead` con instrucción de volcar lo tenido — la segunda ejecución COMPLETÓ y escribió `2026-12-09-LEAD-RUN-Z-TRACE-FORENSICS.md` (solo lectura del trace retenido + código; sin Gradle). **Contra-testigo del lead**: conteos Select-String propios sobre la traza → DROP_TAKEOFF_RECOVERY_WAIT **673**, SIEGE_GLOBAL_SEARCH_PRIORITY **0**, GROUNDING_PROBE/NUDGE **0**, GLOBAL_SEARCH_RESTART **7** — coinciden exacto con el informe. Conclusiones clave adoptadas: (a) idx1 es deadlock grounded puro (~7k ticks en hover, firma `velocity=0,onGround=false,supported=true`, búsquedas ya agotadas antes de t≈345), no hambre de búsqueda; (b) idx8 consume 900 expansiones ×10 consecutivas con `reason=presupuesto_global_agotado destination=-` — corrección al enunciado anterior que decía "0 nodos expandidos"; (c) los 7 RESTART verificados íntegramente: temprano, `search_parameters_changed`, `terrainChanged=true`, límites invariantes old==new; (d) melee no evaluable desde run z (sin ai-health.tsv y sin eventos de combate en traza — caveat explícito, nada fabricado); (e) run z precede a e846b017 con triple confirmación (log termina 21:45:53.86 UTC vs commit 23:09:06 UTC ~84 min; cero eventos de los dos mecanismos nuevos; schema WAIT_GROUNDED sin campos del HEAD). **Decisión del lead**: hallazgos adoptados como línea base causal del run z, sin cambio de código inmediato — HEAD e846b017 ya cubre ambas raíces (grounding → nudge post-20 ticks con validación; agotamiento global → prioridad estratégica antes del A* local), evidenciado por 673→5 y 0→346 en las campañas post-parche de este addendum. Abiertos registrados sin afirmar: inclusión de `cddca972` (21:36:41 UTC, 30 s antes del arranque) en el build del run z no verificable; parada externa hipotética del run z (ninguna línea de shutdown en los logs); ticks ≥7017 incompletos por truncación del trace a mitad de línea.

### Registro

- Lead/ejecutor: ChatGPT (DeepSeek Harness), sesión `lead`; runs y gates ejecutados por lead directamente.
- Auditorías: subagentes DeepSeek `diff-reviewer` y `trace-forensics`, modelo por defecto heredado de la sesión DSH (`unsloth/Qwen4-35B-A3B-GGUF`, servidor local), creados sin override; solo lectura de código en ambas.
- Artefactos: este addendum, `2026-12-09-LEAD-DIFF-REVIEW-E846B017.md`, runs en `build/a2n/`, logs de gates en `build/static-gates/`. Fecha: 2026-12-09 (America/Mexico_City).

---

# HISTÓRICO INCORPORADO — RESCATE ACUÁTICO DE GUARDIAS (07-dic-2026, rama test/guard-water-rescue-runtime)

> Sección incorporada al integrar la rama `test/guard-water-rescue-runtime` en `feature/autonomous-village` el 14-dic-2026. El bloque superior original de la rama declaraba el runtime integrado como pendiente; quedó superado por su checkpoint final (abajo) y por la evidencia `guard-water-return-integrated-20261206s` (verdict PASS, 21 checks; `build/water-escape-lab/`). Ese bloque superior se conserva en los commits de la rama y no se reproduce como estado vigente.

- **Causa raíz corregida:** `WaterEscapeController.tickEpisode()` devolvía `false` durante la ventana de 20 observaciones secas. `VillagerGuardGoal` reanudaba el destino estratégico antes de confirmar suelo firme y sobrescribía el `WALK_TARGET` de la orilla, atrayendo al guardia de nuevo al agua.
- **Corrección:** mientras `tracking=true` y no se completa la confirmación seca, el controlador conserva la propiedad de navegación y reafirma la misma orilla; no aplica impulsos extra fuera del agua. Al confirmar 20 observaciones secas, reinicia el episodio y libera la navegación.
- **Regresión protegida:** `WaterEscapeControllerTest` PASS, 154 aserciones. La tarea Gradle aislada `waterEscapeControllerTest` evita ejecutar suites ajenas que `test --tests` no excluye de sus dependencias.
- **Runtime PASS:** `guard-water-return-integrated-20261206s`, 584 ticks, 21 checks PASS, 0 FAIL, `episodeResets=1`, `prematureEpisodeReset=false`. El guardia salió del agua, confirmó soporte seco, conservó el destino de retorno, avanzó de distancia 69.77 a 2.73 bloques y regresó a la aldea; el log confirma que reanuda la asignación normal de milicia.
- **Fixture correcta:** mundo plano 1.21.1 con `generator-settings` explícito; piso Y=-61, pies/agua Y=-60. Los runs `p`, `q` y `r` se conservan como diagnósticos de fixtures desalineadas y no cuentan como PASS.
- **Commit local:** `003175c1` (`fix(guards): retain water rescue navigation until dry support`), rama `test/guard-water-rescue-runtime`; no se hizo push.
- **Informe canónico:** `docs/autonomous-village/2026-12-07-GUARD-WATER-ESCAPE-ROOT-CAUSE-AND-REGRESSION-PREVENTION.md`.
- **Protecciones:** no tocar `/workspace/run/world`; conservar todas las evidencias `build/water-escape-lab`; no declarar aceptación integrada hasta que el mismo guardia salga del agua, cierre el episodio sobre soporte seco, avance físicamente hacia la calle y limpie el marcador solo al reintegrarse.
