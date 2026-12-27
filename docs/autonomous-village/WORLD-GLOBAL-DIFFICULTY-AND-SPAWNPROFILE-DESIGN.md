# World-Global Difficulty and SpawnProfile Design

**Documento de auditoría/diseño histórica; no autoriza cambios por sí solo.** Los apartados de auditoría originales reflejan el estado de noviembre de 2026 y algunos quedaron supersedidos por cambios posteriores. El estado actual comprobado del código se resume inmediatamente debajo; ante cualquier contradicción, prevalecen el código actual, `docs/ESTADO-ACTUAL.md` y `docs/PENDIENTE.md`.

## Estado actual verificado — 27-dic-2026 (prevalece sobre el snapshot histórico inferior)

- **Referencia geográfica de escalado de atributos:** implementada. `AggressiveZombieEntity.setPos` y `AggressiveVexEntity.setPos` leen directamente `ServerLevel.getSharedSpawnPos()` y usan `SharedSpawnReferencePolicy`; no consultan al jugador más cercano ni hacen fallback a una cama/spawn personal. Para el Vex, el veto también usa la posición candidata y la referencia compartida.
- **Probabilidad de intento de spawn:** `AggressiveZombieSpawnRule.getSpawnChance` mide la posición actual del jugador contra `PlayerAuxiliaryCapability.anchorPoint`, que se inicializa al entrar desde `ServerLevel.getSharedSpawnPos()`. Si falta, todavía cae al `cap.getSpawnPoint()` personal. Este fallback afecta la probabilidad del intento, no la distancia ni los atributos capturados por la entidad; no se ha reproducido como fallo. `AggressiveVexSpawnRule` usa el spawn compartido para probabilidad y protección.
- **Candidatos de aparición:** el custom spawner coloca mobs cerca del jugador; no confundir esa distancia local con el origen usado para escalar atributos.
- **Amenaza temporal:** `SpawnScaleProfile` tiene `threatFullHours` y `threat(Level)`; Zombie y Vex usan actualmente 3 horas por perfil. La sección global `[threat].threatFullHours` permanece solo como fallback para perfiles con `threatFullHours <= 0` y para consumidores legacy.
- **Multiplicador máximo temporal:** migrado al campo `SpawnScaleProfile.maxThreatExtraDifficulty`; `ThreatLevel.maxExtraDifficulty()`, su accessor y el parámetro `threatMaxExtraDifficulty` de `[threat]` fueron eliminados. Zombie y Vex conservan `0.8` (+80%) para mantener el balance anterior. Sculk Cultivator reutiliza el perfil Zombie y las guardias toman el máximo de ese mismo perfil. La fórmula unificada es `profile.combinedScaleFactor(distance, threat)`.
- **Snapshot:** `spawnThreat` y `spawnDistance` se capturan al colocar la criatura; los atributos existentes no se vuelven a escalar conforme avanza el reloj.
- **Vex:** la clase Java ya se llama `AggressiveVexEntity`. El ID de registro guardado sigue siendo `frost_vex`; se conserva deliberadamente para compatibilidad de mundos e inventarios.
- **Evidencia TCP multiplayer — 27-dic-2026: PASS.** La aceptación final limpia (`build/tcp-multiplayer/server-clean`) conectó simultáneamente `TcpClientB` y `TcpClientA` al servidor dedicado en loopback `127.0.0.1:25566`. El servidor confirmó dos `ServerPlayer` distintos con conexiones Netty abiertas; las distancias de los zombies al spawn compartido fueron 1,000/2,000 y sus vidas máximas 20.6404194/31.2322097 coincidieron con `SpawnScaleProfile.combinedScaleFactor`. El reporte `build/tcp-multiplayer/reports-clean/tcp-multiplayer-difficulty-report.txt` dice `TCP_MULTIPLAYER_DIFFICULTY_RUNTIME PASS checks=10`. Los intentos TCP previos que agotaron timeout fueron supersedidos por esta corrida limpia. No se afirma ticking natural de IA/chunks (`aiStep=0`).
- **Estado del cambio solicitado:** la migración del máximo global a `SpawnScaleProfile` está implementada en el código vigente y se valida en esta tarea. No renombrar IDs de registro ni reintroducir campañas A2/C4.

Los apartados históricos siguientes describen el razonamiento y el diseño original. En particular, cualquier texto anterior que sugiera fallback a spawn personal, ausencia de `threatFullHours` por perfil, renombrado Java de Vex o implementación no autorizada debe leerse como snapshot anterior y no como estado del código.

## 1. Historical owner-confirmed design scope (the siege portion is retired)

- One shared world spawnpoint for all players.
- Geographic difficulty = distance from a creature's spawn location to that shared world
  spawnpoint.
- Applies to custom `AggressiveZombie`, siege attackers, and the future canonical
  `AggressiveVex`.
- Must not use nearest player's bed/spawn, current position, triggering player, join order, or
  connected-player count.
- New entities receive the temporal difficulty at spawn; existing entities retain their
  spawn-time attributes. Time/threat is shared globally.

## 2. Historical implementation snapshot — superseded by the current-state section above

`CommonForgeInteractionEventSubscriber.onEntitySpawn(EntityJoinLevelEvent)`:

```java
if (playerCapability.getAnchorPoint() == null && event.getLevel() instanceof ServerLevel serverLevel) {
    BlockPos anchor = serverLevel.getSharedSpawnPos();
    playerCapability.setAnchorPoint(Vec3.atCenterOf(anchor), player);
    RitualCircleGenerator.generate(serverLevel, anchor);
}
```

The per-player `anchorPoint` is initialized once from `ServerLevel.getSharedSpawnPos()`. Every
player who joins gets the same anchor value.

`AggressiveZombieEntity.setPos`:

```java
Player nearestPlayer = level().getNearestPlayer(this, maxDistance);
Vec3 playerSpawn = cap.getAnchorPoint();
if (playerSpawn == null) playerSpawn = cap.getSpawnPoint();   // fallback
spawnDistance = sqrt(distSqr(new BlockPos(playerSpawn)));
spawnThreat = ThreatLevel.current(level());
```

`AggressiveVexEntity.setPos` follows the same pattern with a 128-block search and the same anchor
fallback.

### Classification

**MATCH** for the normal initialized path: the actual geographic reference is the shared world
spawn anchor stored per player. The nearest-player lookup only selects which copy of the shared
anchor to read; it does not make the value player-specific.

**Residual risk:** if `anchorPoint` is null, the zombie falls back to `getSpawnPoint()` — the
player's individual respawn/bed position. That fallback would be a mismatch. It should not occur
after normal player join, but it is not a proof of shared spawn. A future correction should make
the anchor the only reference and resolve shared spawn on demand instead of falling back to a
player-specific value.

## 3. Historical spawn paths — siege portions are retired

### A. Custom AggressiveZombie

`AggressiveZombieSpawnRule` → `ModEntities.AGGRESSIVE_ZOMBIE` → entity `setPos` → anchor read →
`adjustAttributesBasedOnSpawnDistance()` in first `aiStep`.

### B. Siege attackers

A2 harness and siege creation instantiate the same `AggressiveZombieEntity`; the same `setPos` and
scaling path applies. No separate siege scaling class exists.

Important test-only exception: `build/a2n/A2NavHarness.java` explicitly calls
`auxiliary.setAnchorPoint(playerPosition.add(-5000,0,-5000), fakePlayer)`. When that fake player is
nearest, A2 attackers are scaled from that overridden anchor, not the real village/shared spawn.
This is harness instrumentation, not production behavior.

### C. Custom Vex

`AggressiveVexEntity` (current name) extends vanilla `Vex`. `AggressiveVexSpawnRule` creates `ModEntities.AGGRESSIVE_VEX`.
`AggressiveVexEntity.setPos` reads the nearest player's anchor (fallback spawn point), captures
`ThreatLevel.current`, then `adjustAttributesBasedOnSpawnDistance()` uses `AggressiveVexSpawnProfile`.
Same global inputs as the zombie, in the normal path.

## 4. Historical temporal formula before per-profile migration — superseded

- `spawnThreat = ThreatLevel.current(level())` at spawn only.
- Existing entities do not re-evaluate as world time advances.
- Threat is world-derived, not per-player session time.
- New spawns receive the higher threat. This matches the owner design; no change recommended.

The historical formula combined the distance profile with a global threat multiplier:

```text
scale = profile.scaleFactor(distance, threat)
      * (1 + threat * ThreatLevel.maxExtraDifficulty())
```

That global term was removed on 26-Dec-2026. Current code uses `profile.combinedScaleFactor(distance, threat)`;
`maxThreatExtraDifficulty` and `threatFullHours` now live together on the profile (with global hours only as fallback).

## 5. Multiplayer consistency — historical design matrix

| Scenario | Current behavior | Design |
|---|---|---|
| One player | anchor = shared spawn | MATCH |
| Two players, one near/one far | both anchors equal shared spawn; nearest lookup irrelevant to value | MATCH |
| Both far at different distances | spawn distance from shared spawn, not players | MATCH |
| Player joins after creature spawned | existing `spawnDistance`/attributes retained | MATCH |
| Nearest player changes while creature alive | no re-scaling; value already captured | MATCH |
| Spawn-attempt context changes because another player is nearer | Entity attribute snapshot still uses shared world spawn; the attempt rule's per-player context is separate | Source-level behavior; multiplayer runtime NOT VERIFIED |

Historical runtime classification at the time this design matrix was written: **NOT RUNTIME VERIFIED**. This table is design reasoning, not the current multiplayer test evidence; the 27-dic-2026 TCP acceptance is recorded in the current-state section at the top and in `RUNTIME-ACCEPTANCE-2026-12-27.md`.

## 6. Historical SpawnProfile snapshot — superseded by the current-state section above

`SpawnScaleProfile` is an immutable record:

```text
minDistance, maxDistance, minHardDistance, maxScaleMultiplier,
baseHealth, baseSpeed, baseDamage, baseXp, maxXpMultiplier
```

Profiles are static singletons:

- `AggressiveZombieSpawnProfile.INSTANCE`
- `AggressiveVexSpawnProfile.INSTANCE`

Distance configuration lives in the profile. Temporal response lives outside it, in
`ThreatLevel.maxExtraDifficulty()` and the shared formula.

## 7. Historical proposal for a per-creature maximum multiplier — superseded by direct profile fields

Add an immutable `TemporalDifficultyProfile` referenced by `SpawnScaleProfile`:

```text
enabled
baseTemporalMultiplier       (default 1.0)
maxTemporalMultiplier        (default 1.8, matching +80%)
fullThreatTicks              (default 3h, current global)
curve                        (LINEAR default; future)
```

Proposed combination:

```text
temporal = enabled
    ? baseTemporalMultiplier
      + (maxTemporalMultiplier - baseTemporalMultiplier) * clamp(threat,0,1)
    : 1.0

finalScale = distanceScale * temporal
```

Before:

```text
Entity -> SpawnScaleProfile (distance) + ThreatLevel.maxExtraDifficulty() global
```

After:

```text
Entity -> SpawnScaleProfile (distance) -> TemporalDifficultyProfile
       -> global ThreatLevel.current(level()) as shared input
       -> finalScale
```

Defaults must preserve current `AggressiveZombie` values: base 1.0, max 1.8, full 3h, linear.
Vex may later choose its own values without changing the zombie. Species capabilities (health,
damage, speed) remain profile-specific.

This document proposed a separate `TemporalDifficultyProfile`, but the implemented design is simpler: `SpawnScaleProfile` itself stores `maxThreatExtraDifficulty` and exposes `combinedScaleFactor`/`maximumScaleFactor`.

## 8. Historical AggressiveVex rename inventory — source rename already implemented

| Current identifier/name | File | Category | Proposed AggressiveVex name | Compatibility risk |
|---|---|---|---|---|
| `AggressiveVexEntity` | `entity/AggressiveVexEntity.java` | Java class | `AggressiveVexEntity` | Source-only; all references must update |
| `AggressiveVexEntity` ctor | same | Java constructor | `AggressiveVexEntity` | Source-only |
| `LaunchSnowballGoal` | same | inner class | unchanged | none |
| `AGGRESSIVE_VEX` | `init/ModEntities.java` | registry holder | `AGGRESSIVE_VEX` | source-only, but registry ID must not change casually |
| `"frost_vex"` | `init/ModEntities.java` | registry ID / saved entity id | keep `frost_vex` initially; optional alias | **HIGH** — existing worlds/NBT use it |
| `AGGRESSIVE_VEX_NAME` | same | Java constant | `AGGRESSIVE_VEX_NAME` | source-only |
| `AGGRESSIVE_VEX_SPAWN_EGG` | `init/ModItems.java`, `ModCreativeTabs` | item holder | `AGGRESSIVE_VEX_SPAWN_EGG` | source-only |
| `frost_vex_spawn_egg` | `ModItems`, lang, model JSON | registry item ID | keep old ID initially | **HIGH** — item NBT/recipes |
| `AggressiveVexSpawnRule` | `spawner/AggressiveVexSpawnRule.java` | class | `AggressiveAggressiveVexSpawnRule` | source-only |
| `AggressiveVexSpawnProfile` | `spawnprofile/AggressiveVexSpawnProfile.java` | class | `AggressiveAggressiveVexSpawnProfile` | source-only |
| `Aggressive Vex` | `assets/.../lang/en_us.json` | display name | `Aggressive Vex` | low (visual) |
| `frost_vex` lang keys | same | translation keys | keep old keys or duplicate | medium; HUD/tooltips |
| `"FrostVex spawned..."` | `AggressiveVexEntity.java` | log string | `AggressiveVex spawned` | diagnostic only |
| `frost_vex` model/egg assets | `assets/.../models/item/frost_vex_spawn_egg.json` | resource path | new asset alias | medium; resource pack compatibility |
| Vex references in `LairManager`, renderer, tooltip docs | multiple | consumers | update source refs | source-only |
| `AggressiveVexEntity` in tests/fixtures/docs | repo-wide | references | update docs/tests separately | low |

Recommended sequence: rename Java types/classes and display strings first while **keeping registry
IDs `frost_vex` and `frost_vex_spawn_egg`** for save compatibility; then optionally introduce
`aggressive_vex` with a data migration/alias in a separate task.

## 9. Save/registry compatibility — invariant still current

- Registry IDs are persisted in saved entities. Renaming `frost_vex` → `aggressive_vex` without a
  migration makes existing Aggressive Vex entities unreadable/removed.
- Java class renames do not affect saves if registry IDs stay.
- Spawn egg item IDs are also persisted in inventories.
- Translation key changes only affect display; safe with fallbacks.
- Recommended: class/display rename now; registry ID migration later with explicit aliases and
  tests loading a world containing `frost_vex`.

## 10. Historical recommended implementation sequence — superseded

1. Production-only hardening: require the shared anchor and remove the player-spawn fallback for
   difficulty, with tests (separate task).
2. Per-creature `TemporalDifficultyProfile` refactor, preserving zombie defaults; Vex unchanged.
3. Java/display `AggressiveVex` rename while keeping registry IDs.
4. Optional registry migration `frost_vex` → `aggressive_vex` with save compatibility tests.
5. Multiplayer/runtime verification.

## 11. Limitations and evidence — current classification

- Runtime multiplayer behavior and measured attribute values across multiple simultaneous players are **NOT RUNTIME VERIFIED** in the evidence reviewed. The production attribute reference is direct: `ServerLevel.getSharedSpawnPos()`.
- The Zombie spawn-chance rule retains a fallback to the player's personal spawn if the player anchor has not been initialized. The normal join event initializes that anchor from the shared world spawn; the fallback path has not been reproduced. It affects attempt probability only, not entity attribute scaling.
- A2 harnesses historically overrode a per-player anchor for their synthetic scenario; that override is inert for the current entity difficulty calculation, which reads the world spawn directly. The old A2 acceptance result is not current game backlog.
- **Historical snapshot before the per-profile migration:** each profile owned `threatFullHours`, while `ThreatLevel.maxExtraDifficulty()` remained shared. This state was superseded on 26-Dec-2026; current code owns both values in `SpawnScaleProfile`.
- The Java class is already `AggressiveVexEntity`. The registry ID `frost_vex` is deliberately retained for saved entity compatibility.
- The remaining verification gap is multiplayer runtime, not missing shared-spawn source code.

## Historical implementation note — 2026-11-14 (preserved evidence; current state is above)

- AggressiveZombieEntity.setPos now reads ServerLevel.getSharedSpawnPos() directly when spawnDistance == 0; it no longer looks up the nearest player or falls back to getSpawnPoint().
- AggressiveVexEntity.setPos uses the same direct shared spawn and policy.
- New pure SharedSpawnReferencePolicy + test (5 assertions) uses only the shared origin; player/personal spawn values are not inputs.
- Distance and temporal formulas, profile values, multipliers, temporal snapshot semantics and all unrelated anchor uses are unchanged.
- A2 harness still contains the fake anchor override -5000, but it is now inert for difficulty because entities use the real shared spawn directly. This changes A2 scaling from the synthetic max-distance anchor to the actual world spawn distance; harness cleanup is a separate task.
- No registry IDs/names, C4, A2 threshold, guards or workers changed.
- A2 remains FAIL; no acceptance run was performed. Multiplayer runtime verification remains pending.
