# Dedicated-server runtime validation — 26-dic-2026

**Scope:** runtime evidence gathered after the per-profile difficulty migration. All runs used a disposable GameDir under `/workspace/build`; no personal Minecraft world was opened or modified.

> **Current acceptance addendum:** the bed-sleep limitation documented below was closed on 27-dic by a real client with a connected `ServerPlayer` at vanilla night (8 checks). The TCP multiplayer gap was also closed by a subsequent clean run after the earlier timed-out attempts: `TcpClientB` and `TcpClientA` joined the same dedicated server on loopback port 25566, both Netty connections remained open during assertions, and `TCP_MULTIPLAYER_DIFFICULTY_RUNTIME PASS checks=10` was written. See [RUNTIME-ACCEPTANCE-2026-12-27.md](RUNTIME-ACCEPTANCE-2026-12-27.md) for the exact report/log evidence. The historical FakePlayer fixture below remains a separate server-side test, not network multiplayer.

## 1. Build and static gates

**PASS.** Java 21 / Gradle Wrapper 8.8:

```text
compileJava
compileTestJava
policyTest
lint
--warning-mode all
BUILD SUCCESSFUL
```

- `policyTest` executed its 137 JavaExec policy cases, including the new `SpawnScaleProfileTest` (14 checks).
- Checkstyle strict reports: production 142 files, tests 135 files; zero errors in both.
- The per-profile migration removes `ThreatLevel.maxExtraDifficulty()` and `threatMaxExtraDifficulty` from global config. `SpawnScaleProfile.maxThreatExtraDifficulty` now owns the temporal maximum. Zombie and Vex preserve +80%; the existing maximum factors remain 7.2x and 6.3x.
- `AggressiveZombieSpawnProfile` and `AggressiveVexSpawnProfile` are the profile owners; Sculk Cultivator and guard progression reuse the Zombie profile where already designed to do so.

## 2. Temporary shelter persistence across separate server processes

**PASS — `SOULSHIELDVINE_SHELTER_RUNTIME PASS checks=11`.**

Process 1 created the shelter through the existing SoulShieldVine activation path in a disposable world and saved the world using the dedicated server save routine. Process 2 opened the same GameDir/world in a fresh JVM and verified:

- the temporary crafting-table block state and its BlockEntity;
- both temporary bed halves (foot/head) and their BlockEntities;
- temporary furniture and placed glow-vine lights reloaded as registered `TemporaryShelterBlockEntity` instances;
- the exact invocation UUID persisted from the seed report into the second process;
- creation time, real-time timestamp and duration metadata were consistent across the restored entities;
- the persistence verifier intentionally moved the reloaded BlockEntities' game-time origin just past the configured lifetime and invoked their real `TemporaryShelterBlockEntity.tick(level)` method; all furniture/lights were then removed without item drops and the post-expiry world saved again. This verifies the post-reload expiry path deterministically, not a natural ten-minute wait or autonomous chunk ticking.

Evidence in this workspace (build outputs; not source-controlled): `build/skill-harness-bed-diagnostic/soulshieldvine-shelter-report.txt` and `shelter-persistence-seed.txt`.

## 3. Initial bed-sleep probe — superseded by 27-dic acceptance

**UNVERIFIED; not a confirmed product defect.**

The headless dedicated-server probe placed the two bed halves and invoked the actual `BlockState.useWithoutItem` interaction. The block returned `InteractionResult.SUCCESS`, but the test player's `startSleepInBed` returned `NOT_POSSIBLE_NOW`. The diagnostic state showed `dayTime=18000` while the server still reported `isDay=true`; the attempted thunderstorm was not active by the time of interaction (`isThundering=false`). This is insufficient to conclude either that sleeping works or that `ShelterBedBlock` is defective.

Do not weaken the production bed checks or force the expected result in the test. A valid follow-up should advance server ticks until vanilla's sky/day state reflects night (or use a valid thunderstorm), then repeat the interaction with a real connected `ServerPlayer` or a correctly initialized server test player. Until then, keep bed sleeping as an evidence gap.

## 4. Initial FakePlayer shared-world difficulty fixture — superseded by TCP acceptance

**PASS — `MULTIPLAYER_DIFFICULTY_RUNTIME PASS checks=10`.**

A dedicated server hosted two independent `FakePlayer` fixtures with deliberately different positions, respawn points and auxiliary anchor points, plus two real `AggressiveZombieEntity` instances at different distances from the same shared world spawn.

| Measurement | Zombie A | Zombie B |
|---|---:|---:|
| Distance from shared spawn | 1,000 | 2,000 |
| Captured temporal threat | 0.000074074 | 0.000074074 |
| Resulting max health | 19.7309126 | 29.8666415 |
| Expected max health from profile | 19.7309126 | 29.8666415 |

The test proved that both entities captured their geographic distance from `ServerLevel.getSharedSpawnPos()`, not from either player's position, personal spawn or auxiliary anchor; the farther entity received the stronger attribute snapshot, and both values matched `SpawnScaleProfile.combinedScaleFactor(distance, threat)`.

**Evidence boundary:** this is a server-side multi-actor fixture using two `FakePlayer` objects, not two TCP-connected Minecraft clients. In the headless server, the distant mobs had no natural AI steps (`aiStep=0`); the harness explicitly invoked the same one-shot production method `adjustAttributesBasedOnSpawnDistance()` used by the entity's first tick to verify its resulting attributes. Do not describe this as a full network multiplayer session or an organic chunk/entity-ticking test.

Evidence in this workspace (build outputs; not source-controlled): `build/skill-harness-bed-diagnostic/multiplayer-difficulty-report.txt` and server log lines prefixed `[MULTIPLAYER_DIFFICULTY]`.

## 5. Container runtime workaround

In this container `/tmp` is mounted `noexec`, which prevents JNA from extracting/loading its native library there. The successful dedicated-server runs used a temporary, workspace-local Gradle init script that sets:

```text
-Djna.tmpdir=/workspace/build/jna-tmp
```

The current local helper is `build/soulshieldvine-jna-fix.init.gradle`. It is generated under the ignored `build/` directory and is not a repository dependency. For a different environment, use a writable executable temp directory; do not add the local helper or generated GameDirs/reports to Git.

## 6. Continuation

- Build, policy tests and strict lint: closed PASS for this migration.
- Dedicated-server shelter persistence after a real JVM shutdown/reopen: closed PASS.
- Server-side shared-spawn / per-profile attribute snapshot with two independent player fixtures: PASS, with the evidence boundary above.
- The initial FakePlayer bed-sleep probe did not reach vanilla night; the gap was closed by `SHELTER_BED_SLEEP_CLIENT_RUNTIME PASS checks=8` with a connected ServerPlayer (see 27-dic addendum).
- The initial FakePlayer multiplayer fixture is supplemented by a successful two-client TCP acceptance on 27-dic: a clean server on `127.0.0.1:25566` logged `TcpClientB` and `TcpClientA` simultaneously, both Netty connections remained open, and `TCP_MULTIPLAYER_DIFFICULTY_RUNTIME PASS checks=10` was written. Earlier TCP attempts that timed out were superseded by this final clean run. See `build/tcp-multiplayer/reports-clean/tcp-multiplayer-difficulty-report.txt` and `build/tcp-multiplayer/server-clean/logs/latest.log` (local, ignored outputs). Natural AI/chunk ticking remains outside the fixture (`aiStep=0`).
- Natural AI/chunk ticking for distant mobs remains outside both attribute-snapshot fixtures (`aiStep=0`); do not imply it was validated.
