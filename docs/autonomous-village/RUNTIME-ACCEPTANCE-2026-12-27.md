# Runtime acceptance addendum — 27-dic-2026

**Status:** current acceptance evidence; supersedes the unresolved bed-sleep and TCP multiplayer coverage gaps recorded in the 26-dic baseline below.  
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

This run used:
- a fresh disposable dedicated-server GameDir, bound only to `127.0.0.1:25566`;
- two independent Minecraft 1.21.1 client processes, `TcpClientB` and `TcpClientA`, each with a separate GameDir and X display;
- two simultaneously logged-in `ServerPlayer` instances whose Netty TCP connections were confirmed open by the server harness;
- distinct player positions and deliberately different personal spawn/anchor points;
- two real `AggressiveZombieEntity` instances at 1,000 and 2,000 blocks from the same `ServerLevel.getSharedSpawnPos()`.

All ten assertions passed, including simultaneous TCP connectivity, two independent ServerPlayers, distinct personal anchors/current positions, production mob creation, shared-spawn distance capture, profile-owned attribute scaling, stronger attributes for the farther mob, independence from player position/anchor, and both clients still connected at assertion time.

| Measurement | Zombie A | Zombie B |
|---|---:|---:|
| Distance from shared spawn | 1,000 | 2,000 |
| Maximum health | 20.6404194 | 31.2322097 |
| Expected from SpawnScaleProfile | 20.6404194 | 31.2322097 |

The harness invoked the exact one-shot production method `adjustAttributesBasedOnSpawnDistance()` reflectively to make the attribute snapshot deterministic. The dedicated headless server reported `aiStep=0` for the distant test mobs. Therefore this acceptance **does prove two real TCP clients connected concurrently and the shared-world/profile calculation**, but it does **not** claim natural AI execution or natural chunk/entity ticking for the distant mobs. A separate active-chunk gameplay test would be required for that.

Report (local build output, intentionally not versioned):
`build/tcp-multiplayer/reports-clean/tcp-multiplayer-difficulty-report.txt`.

Server log:
`build/tcp-multiplayer/server-clean/logs/latest.log`, lines prefixed `[TCP_MULTIPLAYER_DIFFICULTY]`.

## 3. Profile-owned temporal difficulty — confirmed

The obsolete global `[threat].threatMaxExtraDifficulty` config property, `ConfigHolder.getThreatMaxExtraDifficulty()`, and `ThreatLevel.maxExtraDifficulty()` are absent from production code. The temporal maximum belongs to `SpawnScaleProfile.maxThreatExtraDifficulty`. Zombie and Vex retain `0.8` (+80%), preserving the previous maximum factors of 7.2× and 6.3×. The global `threatFullHours` setting remains only as a documented fallback for profiles that set `threatFullHours <= 0` and existing legacy consumers; it is a different setting and was not removed.

Any old server TOML customization of the removed global maximum is no longer consumed. Use the owning creature profile values for the temporal maximum; runtime per-species TOML overrides are not part of this implementation.

## 4. Remaining validation boundary

- Temporary bed sleep: **closed PASS**, eight checks with a connected `ServerPlayer` at vanilla night.
- Two-client TCP multiplayer shared-spawn difficulty: **closed PASS**, ten checks with two simultaneous independent TCP clients.
- Natural AI/chunk ticking of the distant test mobs: **not covered** (`aiStep=0`); do not infer it from the attribute snapshot test.
- Local gates in this continuation: `compileJava` PASS (`exitCode=0`), `compileTestJava` PASS (`exitCode=0`), and strict `lint` PASS (`exitCode=0`). A local rerun of `policyTest` reached its first nine passing classes but hit AegisDesk's 90-second synchronous command limit before the remaining classes; that partial run is **not** reported as a full PASS. The preceding base commit `9fe055b1` had CI #32 SUCCESS with the full build; the CI for the new commit is the authoritative full-suite check for these added harnesses.
