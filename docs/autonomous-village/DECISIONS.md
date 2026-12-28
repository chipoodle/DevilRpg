# Decisions — Autonomous Village Integration

Format: decision, rationale, status.

## D-001 — Reconcile local worktree with origin before editing
The local worktree is the edit/inspection context, not an unconditional authority over origin. Fetch first, inspect status/HEAD and compare the canonical branch; reconcile remote changes before editing or publishing. Preserve untracked local files and stop on unexplained divergence. Status: accepted; detailed current procedure is in `../../AGENTS.md` and `../AI-TOOLS-AND-WORKFLOW.md`.

## D-002 — Scoped owner authorization for commit/push
The permanent owner authorization in `../../AGENTS.md` permits inspection, confirmed fixes, safe builds/tests, documentation, commit and non-force push **within the explicitly requested DevilRPG task scope**, without asking for the same confirmation repeatedly. It does not authorize invented product scope, destructive Git operations, protected-world edits or new branches. Outside the current explicit task, obtain owner direction. Always validate, stage exact paths, review diff/status, use author `Chipoodle <ccsh23@gmail.com>` and push without force. Status: accepted; this supersedes older blanket no-auto-publish wording.

## D-003 — Harness is optional, AegisDesk is the current workspace bridge
The historical `dsh`/DeepSeek Harness workflow is not a required participant and must not block implementation. Use the currently connected AegisDesk tools for `/workspace`; discover their names/schemas in the active session. Use GitHub connector for CI/logs/artifacts when available. The mod itself has no dependency on either tool. Status: current operating policy is in `../AI-TOOLS-AND-WORKFLOW.md`; the old Harness protocol is historical.

## D-004 — File inbox/outbox is the fallback adapter
If a future Harness build lacks a suitable CLI/API, use atomic JSON files in
`build/integration/inbox`, `outbox`, `status`, with a lock file. No database.
Status: proposed fallback.

## D-005 — Java 21 local orchestrator
The orchestrator validates task contracts, enforces authorization, invokes the
Harness CLI, runs validation, and writes reports. It does not modify gameplay.
Status: proposed.

## D-006 — No secrets in contracts or logs
Credentials remain in the Harness profile store; contracts contain no tokens.
Status: accepted.

## D-007 — Evidence over prose
NOT RUN/FAIL cannot be converted to PASS by documentation. Historical acceptance
is preserved verbatim. Status: accepted.

## D-008 — Completed systems are frozen
Forestry Block 1 and Food Economy Block 3.2 are reopened only for reproducible
regression or new owner-approved requirements. Status: accepted.

## D-009 — One authoritative TALAR target predicate; no stale fallback
`TalarStepPlanner.isValidTalarTarget()` (`BlockTags.LOGS`) is the single production
predicate for a TALAR target. A planner result without a valid Step must not reuse the
previous target; invalid targets are abandoned through the existing lifecycle before
navigation authorization. A8-F03 is completed and accepted under this rule. Status:
accepted; reopen only for a reproducible regression.

## D-010 — Ephemeral world-scoped cross-worker tree claim
A TALAR tree claim is keyed by `(dimension, tree BlockPos)`, held in memory only, and is
separate from the per-agent navigation lease. The Goal acquires it before exposing a target,
renews it each tick, releases it on completion/abandonment/stop/death/leave, validates
release by owner+task, and lets unrenewed claims expire after 200 ticks. No NBT is added:
claims are transient and a reloaded worker re-discovers/re-claims. Status: accepted; the
runtime D4-A–E evidence is in `LUMBERJACK-PHASE-1-ACCEPTANCE.md`.

## D-011 — Explicit Goal priority tiers and flag arbitration
Village goals use `VillageGoalPriority`: EMERGENCY 0 (flee), CRITICAL 1 (tavern/eating),
UTILITY 2 (gate, door, flag-gated dispatcher), SECURITY 3 (guard, builder repair),
PROFESSION 4 (all profession work), SUPPORT 5 (worker repair, collection), OPPORTUNISTIC 6
(pickup). Lower numbers are more important. NeoForge `GoalSelector` keeps insertion order,
locks MOVE/LOOK independently, lets a lower number preempt a running higher number when the
running goal is interruptable, and never replaces equal priority (first registered wins).
Lumberjack is 4; tavern is 1 (not -1: it must yield to flee). Claims/leases are separate
mechanisms. Status: accepted; D5-A–E runtime evidence in
`LUMBERJACK-PHASE-1-ACCEPTANCE.md`.

## D-012 — Default-off bounded per-actor resource ledger
`ForestryResourceTrace` is a pure, bounded (2048 events) ledger; the Minecraft adapter counts
only and never mutates inventories, targets, claims or schedules. It is enabled only by
`-Ddevilrpg.resourcetrace=true`. Harvest is creation; deposits/withdrawals are transfers;
inventory inserts are informational and excluded from conservation; pickup is a world source;
drop/fuel consumption are sinks. Every event has a unique ID and transfer correlation, and
truncation/unattributed events force INCOMPLETE. A8-01 is COMPLETE within the declared
post-initialization autonomous scope; A7-12 may not claim equivalence from it yet.

**Resolution (2026-11-11).** The final sentence above was the status when D-012 was accepted.
A7-12 subsequently closed in Campaign 9 (`res-a7abandon3-off-20261111-224500` /
`res-a7abandon3-audit-20261111-225000`): isolated single/two-worker resource and target
equivalence, arrival/path/lease lifecycle, same-tree contention/reselection, and real
abandonment/cleanup/recovery were observed. Scope: controlled A5WALL forestry fixtures only;
no universal OFF/AUDIT equivalence is claimed. Campaign 6’s AUDIT owner non-completion remains
`INSUFFICIENT_EVIDENCE` and non-reproduced (Campaign 8); it is a documented limitation, not a
proven defect. OFF remains default; AUDIT diagnostic-only; no authority transfer.


## D-013 — World-global difficulty reference and per-creature SpawnProfile progression

**Decision (owner-confirmed design):** geographic difficulty is measured from the single shared world spawnpoint, common to all players. Both custom-spawned `AggressiveZombie` and its siege-attacker spawn path use that world-global reference. Temporal difficulty is based on shared world play time; current intended semantics snapshot threat at spawn, so newly spawned creatures scale while existing entities retain their spawn-time attributes. Multiplayer behavior must not depend on nearest-player selection, player-specific bed/spawn anchors, current player position, or the player that triggered spawning.

**Historical note from the original audit (superseded by the 14-Nov-2026 implementation and the current-state note below):** the initial inspection reported a nearest-player anchor/spawn. The later implementation changed entity scaling to read the shared world spawn directly.

**Historical idea — implemented on 27-dic-2026:** moving the maximum temporal multiplier into each creature profile is no longer a proposal or pending task. `SpawnScaleProfile.maxThreatExtraDifficulty` now owns the temporal maximum; Zombie and Vex retain `0.8` (+80%). The obsolete global `[threat].threatMaxExtraDifficulty` option and its getter were removed. The Java class is `AggressiveVexEntity`; retain persisted registry ID `frost_vex` unless a migration is explicitly designed and approved.

**Estado reconciliado (27-dic-2026):** el escalado de atributos se calcula con `ServerLevel.getSharedSpawnPos()` en `AggressiveZombieEntity.setPos` y `AggressiveVexEntity.setPos`, vía `SharedSpawnReferencePolicy`; no consulta al jugador más cercano ni usa su spawn personal. `SpawnScaleProfile` ya incluye `threatFullHours` por perfil y captura amenaza al aparecer. El máximo extra ya pertenece a `SpawnScaleProfile.maxThreatExtraDifficulty`; Zombie y Vex conservan `0.8` (+80%) y sus topes siguen siendo 7.2× y 6.3×. Matiz: la probabilidad de intento de `AggressiveZombieSpawnRule` usa el anchor del jugador, inicializado en el evento de entrada desde el spawn compartido, con fallback a su spawn personal si el anchor falta; esto no interviene en el escalado de atributos y no se ha reproducido una falla de inicialización. `AggressiveVexSpawnRule` usa el spawn compartido para probabilidad y veto. La clase Java es `AggressiveVexEntity`, el ID persistido `frost_vex` se conserva por compatibilidad. La aceptación TCP final del 27-dic conectó simultáneamente `TcpClientB` y `TcpClientA`; ambos `ServerPlayer` tenían conexiones Netty abiertas. El harness pasó `TCP_MULTIPLAYER_DIFFICULTY_RUNTIME PASS checks=10` y verificó zombies a 1,000/2,000 bloques del spawn compartido con atributos coincidentes con el perfil. Los intentos anteriores con timeout fueron supersedidos por esta corrida limpia; no describir el fixture FakePlayer como la sesión de red. Ver `WORLD-GLOBAL-DIFFICULTY-AND-SPAWNPROFILE-DESIGN.md` y `../ARCHITECTURE-AND-COMPONENTS.md`.

## D-014 — Retirar aldeas/guaridas y conservar guardias, skills y ritual inicial

**Decisión confirmada por el usuario (15-dic-2026):** retirar del juego activo el sistema propietario de aldeas autónomas, guaridas y progresión/objetivos encadenados. Conservar las guardias (aldeanos espadachines y arqueros), su combate, identidad y progresión de nivel; extraer su lógica de VillageManager/VillageGenerator y de almacenes, barracas, muros y guaridas. Conservar el sistema actual de skills del jugador íntegro, sin modificar definiciones, comportamiento, balance, persistencia, UI, red, maná/stamina, XP ni minions. Los nuevos skills se desarrollarán después solo bajo alcance solicitado por el usuario; por defecto se trabaja directamente en `feature/autonomous-village` y no se crean ramas nuevas.

**También se conserva:** el ritual inicial, RitualCircleGenerator, el círculo de invocación y LoreStoneBlock. El círculo exterior permanece; se eliminan los BONE_BLOCK decorativos que el generador coloca en el ritual. La composición central incorpora amatista siguiendo el lenguaje visual del obelisco de aldea (VillageObeliskLayout: cuerpo AMETHYST_BLOCK y remate CALCITE), solo como decoración vanilla. No se reutiliza VillageCoreBlock ni su mecánica funcional. LoreStoneBlock conserva lore, sonido y recompensa única existente; se retiran sus dependencias de destinos/aldeas y del diario que cataloga aldeas.

**Compatibilidad:** no eliminar estructuras antiguas de mundos ni registros persistidos sin migración. Los asentamientos/guaridas existentes pueden permanecer como estructuras inertes. Mantener aldeas vanilla de Minecraft, dificultad global por spawn compartido/tiempo, enemigos globales y minions del jugador.

**Límite de esta decisión al 15-dic-2026:** no inventar entonces un nuevo menú, órdenes tácticas o costes de reclutamiento de guardias. Inspeccionar el mecanismo de alta existente; si dependía exclusivamente de aldeas autónomas, documentar el hueco y dejar la API desacoplada para una decisión posterior.

**Actualización posterior (27-dic-2026):** el usuario aprobó un diseño nuevo de asentamientos exclusivamente militares y guardias compañeros. La antigua restricción de no diseñar una interfaz de reclutamiento queda supersedida en el alcance expresado por D-015; se conserva la prohibición de reactivar el simulador anterior de aldeas. La aprobación fue de diseño y documentación, no de implementación en esta tarea.

**Estado actualizado:** implementación integrada y cerrada en `feature/autonomous-village`; no depende de DeepSeek Harness ni de una rama temática. La evidencia, matriz de aceptación y límites están en `2026-12-15-OPEN-WORLD-GUARDS-IMPLEMENTATION.md` y la fuente operativa es `../ESTADO-ACTUAL.md`.

## D-015 — Asentamientos militares y guardia compañero

**Decisión confirmada por el usuario (27-dic-2026):** crear pequeños asentamientos propios de DevilRPG, exclusivamente militares, visualmente naturales como aldeas vanilla pero protegidos por empalizadas irregulares de troncos con estética de campamento fronterizo tipo Diablo II. Sus ubicaciones deben ser aleatorias y estar muy separadas; no debe percibirse un patrón visible repetitivo. Los guardias permanecen defendiendo sus puestos mientras están en guarnición. Un jugador puede acercarse y reclutar uno; después lo seguirá como compañero. Cada jugador puede tener un solo compañero a la vez. El jugador podrá equiparlo con armaduras, armas, arcos y flechas. El compañero tendrá las especializaciones Guerrero, Arquero y Mago, un árbol pequeño pero significativo, atributos Fuerza/Destreza/Inteligencia mejorables por nivel y una variación inicial pequeña aleatoria entre soldados.

**Límites:** este diseño no reactiva aldeas autónomas, economía, civiles, trabajos, guaridas, asedios, campañas A2/C4, HUD o Diario. Las aldeas vanilla deben permanecer intactas. Los valores de generación, tamaños, costes, cantidades, hitos, fórmulas y habilidades detallados como propuestas en la especificación deben probarse/confirmarse; no son automáticamente valores finales.

**Resurrección:** el usuario pidió evaluarla como opción exclusiva de asentamientos mediante ritual. Sigue EN EVALUACIÓN; no es requisito final ni se implementará hasta confirmar reglas y costes.

**Estado a la fecha de decisión:** únicamente se creó la especificación `GUARD-SETTLEMENTS-AND-COMPANION-DESIGN.md` y la bitácora `GUARD-SETTLEMENTS-AND-COMPANION-IMPLEMENTATION-LOG.md`. No se han añadido estructuras, entities, UI, capabilities, NBT ni código. La implementación deberá seguir las fases y aceptación de la especificación. Status: diseño aprobado; implementación no iniciada.
