# Runtime validation — NavPlanner empty-found-route fix

**Date:** 2026-12-14
**Base commit:** `906f0eed`
**Branch:** `fix/nav-planner-empty-found-route`
**Validated code:** `d731d8fb` (runtime HEAD `8cc04fb5`; only extra documentation differs)
**Minecraft:** 1.21.1 / NeoForge 21.1.249 / Java 21 (`C:\jdk-21`)
**Verdict:** **RUNTIME PASS** (deterministic fixture, integrated server, isolated GameDir)

## 1. Scope and static audit

The incident log recorded `IndexOutOfBoundsException: Index -1 out of bounds for length 0` in
`NavPlanner.advanceGlobalSearch` while ticking `devilrpg:aggressive_zombie`. The failing expression
indexed the last node of a route that was empty.

Static audit performed directly by the main agent (the delegated read-only audit of agent-2 failed
with `TRANSPORT` and returned no findings):

- `NavGraphSearch.Session.advance` checks `graph.goal(...)` on the popped state (L185‑190). When the
  start state already satisfies the goal predicate, `found` is the start state, the reconstruction
  loop `while (cursor != start)` in `Session.result()` (L238‑251) runs zero times, and the result is
  `found=true` with an empty route.
- `NavPlanner.esMetaGlobal` (L1001‑1006) defines the global goal region: horizontal distance ≤ 1.5
  blocks (squared radius 2.25) and `|dy| ≤ 1`.
- `NavPlanner.planGlobalInternal` (L637‑641) returns early only when `start.equals(objetivo)`; the
  empty-found-route path therefore requires `start != objetivo` while still inside the goal region
  (e.g. an adjacent cell).
- `NavPlanner.globalFoundPosition(result, start)` (L973‑979) returns `null` for null/unsuccessful
  results, `start` for a successful empty route, and the last route state otherwise. It replaced the
  unchecked `route().get(route().size() - 1)` at the old L924.
- Downstream handling is safe for the empty route: `NavExecutor.intentarRutaGlobalValidada`
  (L1813‑1815) returns `false` when `global.route().isEmpty()`, and
  `NavRouteRebasePolicy.rebase` (L20‑22) returns the route unchanged when `anchor.equals(current)`,
  so no crash or replan loop follows.
- Regression unit cases added in `NavSearchBaselineTest`: successful empty route → `start`;
  successful non-empty route → last node; unsuccessful empty route → `null`.

The fix remains narrowly scoped: `git diff 906f0eed..8cc04fb5` changes only
`NavPlanner.java` and `NavSearchBaselineTest.java` in code, plus documentation.

## 2. Deterministic runtime fixture

Everything was executed on the isolated, ignored lab `build/navfix-lab`:

- **GameDir:** `build/navfix-lab/game`, a disposable copy of the existing lab world
  `build/navlab/game/saves/navworld`. The copy's `level.dat` has `Data.LevelName=f3fresh`, so the
  save folder was named `f3fresh` to satisfy the folder/LevelName rule. No user world and no
  `run/saves` were touched.
- **`options.txt`:** exactly the seven mandatory keys (`guiScale:2`, `fullscreen:false`,
  `pauseOnLostFocus:false`, `skipMultiplayerWarning:true`, `tutorialStep:none`,
  `onboardAccessibility:false`, `narrator:0`).
- **Launch:** `gradlew.bat --init-script build\navfix-lab\init-client.gradle runClient --console=plain`.
  The init script points `runClient` at the isolated GameDir and passes
  `--quickPlaySingleplayer f3fresh`, plus trace and probe system properties.
- **Probe:** `build/navfix-lab/probe-src/com/chipoodle/devilrpg/client/NavFixProbe.java` (ignored,
  compiled into the run through the init script). On the integrated server (`ServerTickEvent.Post`)
  it teleports the player to `0.5,101,-3.5`, builds a stone platform at `y=100` over
  `x[-12,12], z[-4,4]`, then spawns a real `AggressiveZombieEntity` (NoAI) and calls the real
  production planner entry points.
- **Unattended requirements:** the probe handles `DeathScreen` (respawn packet + close screen),
  closes `TitleScreen`/onboarding if persistent, stops the client with `mc.stop()` plus a 10 s
  daemon `Runtime.halt(0)` watchdog, and has an internal tick/screen timeout. No `SendKeys`, clicks,
  `ESC`, or focus stealing were used.

### Cases executed

| Case | Entry point | Start → goal | Result |
|---|---|---|---|
| A (crash path) | `NavPlanner.planGlobalIncremental` with `GlobalSearchHandle` | `4,101,0` → `5,101,0` | `pending=false`, `alcanzoMision=true`, `routeEmpty=true`, `expansions=1`, trace `found=true ... routeNodes=0` → **PASS** |
| B (control, same condition) | `NavPlanner.planGlobal` synchronous | `4,101,0` → `5,101,0` | `pending=false`, `alcanzoMision=true`, `routeEmpty=true` → **PASS** |
| C (normal route control) | `NavPlanner.planGlobal` synchronous | `-7,101,0` → `-1,101,0` | `pending=false`, `alcanzoMision=true`, `routeNodes=5` (trace `exp=6`, `found=true`, `routeNodes=5`) → **PASS** |

Case A uses the same incremental entry point as the recorded crash stack
(`NavExecutor → NavPlanner.planGlobalIncremental → planGlobalInternal → advanceGlobalSearch`).
The state is adjacent to the goal, so `start != objetivo` bypasses the `inicio==fin` early return and
`Session.result()` returns `found=true` with an empty route — exactly the input that made the old
`get(size - 1)` throw.

## 3. Commands and evidence

Compile of main sources including the probe:

```text
gradlew.bat --init-script build\navfix-lab\init-client.gradle compileJava --console=plain
BUILD SUCCESSFUL in 1m 27s
```

Client run (background job `pwsh-c53aab3b32474d5c`, exit code 0):

```text
gradlew.bat --init-script build\navfix-lab\init-client.gradle runClient --console=plain
```

Observed in `build/navfix-lab/run.log`:

- `14:19:00` ModLauncher args include `--quickPlaySingleplayer f3fresh`.
- `14:19:36` `Starting integrated minecraft server version 1.21.1`.
- `14:19:43` `[NAVFIX] CASE caseA_incremental_empty_found_route ... routeEmpty=true ... traceFoundEmpty=true => PASS`.
- `14:19:43` `[NAVFIX] CASE caseB_sync_empty_found_route ... routeEmpty=true => PASS`.
- `14:19:43` `[NAVFIX] CASE caseC_normal_route_control ... routeNodes=5 => PASS`.
- `14:19:43` `[NAVFIX] RESULT PASS tick=57`.
- `14:19:43` `Stopping server`; `14:19:45` `All dimensions are saved`; `BUILD SUCCESSFUL in 1m 24s`.
- No `IndexOutOfBoundsException` and no error/exception stack trace in the run log.
- `probe-trace.txt` contains for cases A and B:
  `GLOBAL_SEARCH_COMPLETE ... found=true hitBudget=false pops=1 ... routeNodes=0`
  and for case C: `found=true ... routeNodes=5`.
- `Get-CimInstance Win32_Process -Filter "Name like 'java%'"` returned no processes after the run.
- `git status --porcelain` was clean (lab files are under ignored `build/`).

Evidence files retained:

- `build/navfix-lab/run.log` (Gradle + client console log)
- `build/navfix-lab/probe-result.txt` (`RESULT PASS` with the three cases)
- `build/navfix-lab/probe-trace.txt` (`GLOBAL_SEARCH_START/COMPLETE` lines)
- `build/navfix-lab/compile.log`
- `build/navfix-lab/game/logs/latest.log` and `debug.log`

## 4. Limits and honest attribution

- This is a deterministic fixture calling the production planner API on a real integrated server
  with a real `AggressiveZombieEntity`; it is **not** a full siege/A2/C4 AI campaign. A2/C4 remain
  closed from the canonical Phase55 PASS and were not reopened or rerun.
- The old buggy bytecode was not executed in this run. The pre-fix failure mode is established by
  the recorded incident stack and the code contract; the runtime evidence proves that the identical
  goal-already-satisfied input now returns safely with `found=true` and `routeNodes=0`.
- As recorded in the crash report, the fix addresses the observed empty-route indexing contract; it
  does not claim to have proven or repaired every possible predecessor-chain corruption.
- Agent-2 (read-only audit) failed with `TRANSPORT` and returned no findings; the static audit was
  performed by the main agent. Qwen/Unsloth local endpoints were unavailable during this validation
  (`llama_status` unreachable, Studio MCP disconnected); no Qwen findings are attributed.

## 5. Decision

Runtime validation of `d731d8fb` is **PASS**. The branch can be integrated into
`feature/autonomous-village` by validated fast-forward, published, and closed with a clean tree.
