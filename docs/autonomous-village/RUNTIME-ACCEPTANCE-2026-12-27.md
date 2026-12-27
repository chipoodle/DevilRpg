# Runtime acceptance addendum — 27-dic-2026

**Status:** current acceptance evidence. Both the connected-player shelter-bed sleep and the two-client TCP multiplayer acceptance are closed PASS; natural AI/chunk ticking for distant test mobs remains outside this test.  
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

## 4. Remaining validation boundary

- Temporary bed sleep: **closed PASS**, eight checks with a connected `ServerPlayer` at vanilla night.
- Two-client TCP multiplayer shared-spawn difficulty: **closed PASS**, ten checks with two simultaneous, independent TCP clients. Both `ServerPlayer` connections remained open through assertions and the report was written successfully; see section 2 above. Natural AI/chunk ticking remains not covered (`aiStep=0`).
- Natural AI/chunk ticking of the distant test mobs: **not covered** (`aiStep=0`); do not infer it from the attribute snapshot test.
- The connected-player bed and TCP acceptance scenarios compiled and ran through the client/server runtime. Local gates in this continuation: `compileJava` PASS (`exitCode=0`), `compileTestJava` PASS (`exitCode=0`), and strict `lint` PASS (`exitCode=0`). A local rerun of `policyTest` reached its first nine passing classes but hit AegisDesk's 90-second synchronous command limit before the remaining classes; that partial run is **not** reported as a full PASS. CI #33 on `90bcd3d4` then completed the full Gradle build and strict lint successfully. The preceding base commit `9fe055b1` had CI #32 SUCCESS. CI #33 for commit `90bcd3d4` has now completed SUCCESS: strict Checkstyle lint, `Build with Gradle (show deprecations)`, and report upload all finished successfully.
