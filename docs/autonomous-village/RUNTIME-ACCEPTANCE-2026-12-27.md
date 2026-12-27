# Runtime acceptance addendum — 27-dic-2026

**Status:** current runtime acceptance evidence. Connected-player shelter-bed sleep, shared-world difficulty with two TCP clients, and natural Zombie/Vex AI ticking in two distant player regions are all closed PASS.  
**Branch:** `feature/autonomous-village`.  
**Minecraft:** 1.21.1 · **NeoForge:** 21.1.249 · **Java:** 21.  
**Safety:** every run used disposable GameDirs/worlds under `/workspace/build`; no personal Minecraft world was opened or modified.

## 1. Temporary shelter bed sleep — PASS

**`SHELTER_BED_SLEEP_CLIENT_RUNTIME PASS checks=8`.**

This acceptance run used a real Minecraft client with an integrated server and a connected `ServerPlayer`, not a `FakePlayer`.

The harness:
- waited for the connected server player;
- unlocked and activated the existing SoulShieldVine shelter skill through its production executor;
- verified that the production skill placed both temporary bed halves and their lifetime BlockEntities;
- waited until vanilla reported night (`dayTime=18001`, `isDay=false`);
- invoked the actual `BlockState.useWithoutItem` bed interaction;
- confirmed `InteractionResult.SUCCESS`, `player.isSleeping() == true`, and both bed halves marked occupied.

Report (local build output, intentionally not versioned):
`build/visual-tests/game/00674499-a77b-4497-aef2-4b4a4e1270e2/build/shelter-bed-sleep-client3/shelter-bed-sleep-report.txt`.

The older FakePlayer probe that returned `NOT_POSSIBLE_NOW` while the server still reported `isDay=true` was an invalid environmental setup, not a product failure. This newer connected-player night-state test closes that evidence gap. No production bed rule was weakened to obtain the result.

## 2. Shared-world difficulty with two real TCP clients — PASS

**`TCP_MULTIPLAYER_DIFFICULTY_RUNTIME PASS checks=10`.**

The final clean acceptance used a disposable dedicated server bound to `127.0.0.1:25566`, with a fresh world and low view/simulation distances. Two independent Minecraft 1.21.1 client processes (`TcpClientB` then `TcpClientA`) connected from separate GameDirs and virtual displays. The server confirmed two distinct, simultaneously logged-in `ServerPlayer` instances and inspected both open Netty TCP connections before running the assertions.

The players were deliberately moved to different current positions and given different personal spawn/anchor points. Two real `AggressiveZombieEntity` instances were created at 1,000 and 2,000 blocks from the same `ServerLevel.getSharedSpawnPos()`.

| Measurement | Zombie A | Zombie B |
|---|---:|---:|
| Distance from shared spawn | 1,000 | 2,000 |
| Maximum health | 20.6404194 | 31.2322097 |
| Expected from SpawnScaleProfile | 20.6404194 | 31.2322097 |

All ten assertions passed: simultaneous TCP-connected ServerPlayers, open Netty connections, distinct personal anchors and positions, real production mobs in the same world, shared-spawn distance capture, profile-owned attribute formula, stronger attributes at farther distance, independence from player anchors/positions, and both clients remaining connected through the assertion.

The harness invoked the exact one-shot production method `adjustAttributesBasedOnSpawnDistance()` reflectively to make the attribute snapshot deterministic. The distant mobs reported `aiStep=0`, so the run validates real two-client TCP multiplayer and the shared-spawn/profile attribute calculation, but not natural AI execution or natural chunk/entity ticking for those distant mobs.

Report: `build/tcp-multiplayer/reports-clean/tcp-multiplayer-difficulty-report.txt` (local ignored output). The report contains `TCP_MULTIPLAYER_DIFFICULTY_RUNTIME PASS checks=10`.

Server log: `build/tcp-multiplayer/server-clean/logs/latest.log`, lines prefixed `[TCP_MULTIPLAYER_DIFFICULTY]`. Earlier TCP attempts that timed out were superseded by this final clean run.

## 3. Profile-owned temporal difficulty — confirmed

The obsolete global `[threat].threatMaxExtraDifficulty` config property, `ConfigHolder.getThreatMaxExtraDifficulty()`, and `ThreatLevel.maxExtraDifficulty()` are absent from production code. The temporal maximum belongs to `SpawnScaleProfile.maxThreatExtraDifficulty`. Zombie and Vex retain `0.8` (+80%), preserving the previous maximum factors of 7.2× and 6.3×. The global `threatFullHours` setting remains only as a documented fallback for profiles that set `threatFullHours <= 0` and existing legacy consumers; it is a different setting and was not removed.

Any old server TOML customization of the removed global maximum is no longer consumed. Use the owning creature profile values for the temporal maximum; runtime per-species TOML overrides are not part of this implementation.

## 4. Natural AI and entity ticking in two distant player regions — PASS

**`DISTANT_NATURAL_AI_RUNTIME PASS checks=22`.**

This separate acceptance closes the coverage boundary left by section 2. The older `tcp-multiplayer-difficulty` scenario intentionally invokes the production one-shot attribute snapshot and reports `aiStep=0`; it remains valid for its original scope. This new scenario does not invoke `aiStep()`, does not call the production scaling method directly, and does not force chunks or add chunk tickets.

**Runtime setup**
- Minecraft 1.21.1, NeoForge 21.1.249, Java 21, Gradle Wrapper 8.8; disposable dedicated server and two independent clients.
- The dedicated server used a fresh GameDir/world at `build/distant-natural-ai-run-2/server`, loopback port `25568`, view/simulation distance 5.
- `FarPlayerA` and `FarPlayerB` joined using separate GameDirs and virtual displays. The launcher waited for A to join before starting B to avoid simultaneous client startup contention.
- The harness generated each distant destination chunk before reading its surface height. This matters: the first invalid fixture queried an absent chunk and received `minBuildHeight`, putting one player in the void. That was a test-fixture issue, not a product defect. The failed first report is preserved separately under ignored `build/distant-natural-ai/reports/attempt-1-invalid-height.txt`; the successful retry used a fresh world.
- Players were moved to opposite regions approximately 3,000 blocks from shared spawn. The harness waited for each player's chunk to become entity-ticking naturally, then placed one production Aggressive Zombie and one production Aggressive Vex beside each player. No `setChunkForced`, forced chunk ticket or manual `aiStep()` call was used.

**Observed result**

| Measurement | Region A | Region B |
|---|---:|---:|
| Player position | `(3080, 73, 8)` | `(-3064, 83, 8)` |
| Player distance from shared spawn | 3,080.69 blocks | 3,063.60 blocks |
| Zombie distance from shared spawn | 3,083.20 blocks | 3,061.10 blocks |
| Vex distance from shared spawn | 3,080.19 blocks | 3,064.10 blocks |
| Zombie natural `aiStep` delta | 120 | 120 |
| Vex natural cooldown delta | 120 | 120 |
| Zombie maximum health after profile scaling | 41.13762963 | 41.13762963 |
| Vex maximum health after profile scaling | 8.99885648 | 8.99885648 |

All four mob chunks remained `entity-ticking=true` for the full 120-tick observation. Both Zombies naturally acquired their nearby connected player through their registered target goal; each Vex retained the player target assigned by its production spawn setup. All four mobs remained alive and their attributes matched `SpawnScaleProfile.combinedScaleFactor(distance, threat)`. The observed game time advanced from 7679 to 7799.

The 22 checks include connected TCP players, open connections, valid generated surface positions, distant/separate player regions, player-owned entity-ticking chunks, all four production entities added, the full natural observation window, 120-tick Zombie/Vex progression in both regions, targets, survival and profile-derived attributes.

**Reproduction command** (each argument is a separate AegisDesk argument; do not run concurrently with another Gradle task because `compileJava` and `runServer` share `build/classes`):

```text
gradle
--init-script /workspace/build/soulshieldvine-jna-fix.init.gradle
runServer
-PskillHarness=true
-PskillScenario=distant-natural-ai
-PskillGameDirectory=/workspace/build/distant-natural-ai-run-2/server
-PskillHarnessOutput=/workspace/build/distant-natural-ai-run-2/reports
-x createMinecraftArtifacts
--console=plain
--warning-mode all
```

After the server reports `Done` and the loopback port is accepting connections, start two real `runClient` processes with `--quickPlayMultiplayer 127.0.0.1:25568`, one per GameDir/display. The temporary sequential launcher used for this run is `build/DistantNaturalAiClientPairLauncher.java`; it is deliberately not versioned. Use fresh GameDirs/worlds for future runs and stop only that run's process trees after the harness writes its report and halts the server.

- **Report:** `build/distant-natural-ai-run-2/reports/distant-natural-ai-report.txt` — `DISTANT_NATURAL_AI_RUNTIME PASS checks=22`.
- **Run status:** dedicated server Gradle job `64930485-1bac-48c0-a465-7aa9f978afa3` succeeded with exit code 0; two-client launcher job `67468962-ffa4-4a9e-aef8-946772c43296` succeeded with exit code 0.
- **Scope:** this validates natural ticking and AI target/cooldown progression for the tested Aggressive Zombie and Aggressive Vex when real players keep distant chunks entity-ticking. It does not claim that entities tick in unloaded or non-entity-ticking chunks, nor does it replace broader combat, pathfinding or every-dimension runtime tests.

## 5. Remaining validation boundary

- Temporary bed sleep: **closed PASS**, eight checks with a connected `ServerPlayer` at vanilla night.
- Two-client TCP multiplayer shared-spawn difficulty: **closed PASS**, ten checks with two simultaneous, independent TCP clients; its snapshot is one-shot as described in section 2.
- Natural AI/chunk ticking for Aggressive Zombie and Aggressive Vex in two distant real-player regions: **closed PASS**, 22 checks; see section 4.
- The connected-player bed, TCP difficulty and distant natural AI scenarios ran through real Minecraft client/server runtime in disposable GameDirs. The new harness compiled successfully with `compileJava -PskillHarness=true -x createMinecraftArtifacts`, and its dedicated server/client run finished with exit code 0. The last CI before this continuation was #35 on `5ae22191` (strict Checkstyle and Gradle build SUCCESS); CI validates build/tests, not Minecraft runtime. Do not report an unrun CI build as a PASS.
