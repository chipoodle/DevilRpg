# Crash fix — empty successful global navigation route

**Date:** 2026-12-13  
**Base commit:** `906f0eed`  
**Branch:** `fix/nav-planner-empty-found-route`  
**Minecraft:** 1.21.1  
**NeoForge:** 21.1.249

## Incident evidence

The uploaded client/server log records a server-thread crash while ticking an entity:

- Exception: `IndexOutOfBoundsException: Index -1 out of bounds for length 0`
- Failing expression: `resultado.route().get(resultado.route().size() - 1)`
- Method: `NavPlanner.advanceGlobalSearch`
- Entity: `devilrpg:aggressive_zombie`
- Entity position: approximately `499.41, 64.00, 928.94`
- Lair 0 was generated at `480, 68, 936`; its core was at `480, 64, 936`.

Call chain in the crash report:

`AggressiveZombieEntity.aiStep -> NavExecutor.tick -> NavExecutor.tryPlan -> NavExecutor.intentarPlanTacticoReanudable -> NavPlanner.planGlobalIncremental -> NavPlanner.planGlobalInternal -> NavPlanner.advanceGlobalSearch`.

The nearby lair is contextual evidence only. The stack trace proves the crash occurred in global navigation result handling; it does not prove that lair geometry caused the invalid result.

## Confirmed root cause

`NavGraphSearch.Session.result()` selects `found` as the reconstruction cursor when a goal was found. It reconstructs predecessor steps only while `cursor != start`. If the starting state already satisfies the graph's goal predicate, then `found == start`, so the returned route is correctly empty while `Result.found()` is true.

The caller in `NavPlanner.advanceGlobalSearch` assumed that `found == true` always implied `route().size() >= 1`, and indexed the last element. That assumption is invalid and caused the exception.

A second defensive concern is that a missing predecessor during reconstruction can also terminate the loop early. The current change addresses the observed empty-route indexing contract; it does not claim to have proven or repaired every possible predecessor-chain corruption.

## Change prepared

- Added `NavPlanner.globalFoundPosition(Result, start)`.
- A null or unsuccessful result maps to null.
- A successful result with an empty route maps to the starting position, representing an entity already inside the goal predicate.
- A successful result with a non-empty route maps to the final route state.
- Replaced the unchecked final-node indexing in `advanceGlobalSearch` with the guarded resolver.
- Added three regression assertions to `NavSearchBaselineTest`: successful empty route, successful non-empty route, and unsuccessful empty route.

## Validation status

- Static source inspection: **PASS** — the unchecked `size() - 1` access has been replaced by an empty-route-safe resolver.
- Regression assertions: **PASS** — the three contract cases in `verificarResultadoGlobalSinRuta()` were executed: successful result with empty route, successful result with a non-empty route, and unsuccessful result with empty route.
- Diagnostic `compileJava` and `compileTestJava`: **PASS** using Gradle 9.9.3; despite requesting `javaVersion: 21`, the AegisDesk launcher actually ran Java 25.0.5.1. These results are superseded by the canonical Gradle 8.8 + JDK 21 validation below.
- Diagnostic `navBaselineTest`: **PASS** under Gradle 9.9.3, `NAV_SEARCH_BASELINE_TEST: OK (122 comprobaciones)`; canonical execution under Gradle 8.8 + JDK 21 also passed.
- Canonical Gradle 8.8 distribution: **RECOVERED OUTSIDE THE REPOSITORY**. The initial Wrapper download failed at its 10,000 ms timeout. I fetched the official `gradle-8.8-bin.zip` with a bounded Java downloader (HTTP 200; 138,039,528 bytes) and extracted it under ignored `build/tmp/gradle-8.8-dist`; no Wrapper/build configuration or tracked project file was changed.
- AegisDesk Java selector issue: **BYPASSED WITHOUT REPOSITORY CHANGES**. AegisDesk reported Java 25 even when `javaVersion: 21` was requested. The installed JDK 21 was found at `/opt/jdk-21`; a bounded Java launcher delegated the build to that exact binary.
- Canonical Gradle 8.8 + JDK 21 validation: **PASS**. Fresh `compileJava`, `compileTestJava`, `navBaselineTest`, and `policyTest` all executed with `--rerun-tasks`; exit code 0; `BUILD SUCCESSFUL in 15m 42s` (5 actionable tasks, 5 executed).
- `navBaselineTest`: **PASS**, `NAV_SEARCH_BASELINE_TEST: OK (122 comprobaciones)`. This includes the three regression cases for successful-empty, successful-non-empty, and unsuccessful-empty route results.
- `policyTest`: **PASS**. All registered policy tests completed successfully, including `NAV_PLANNER_STATE_TEST`, `NAV_PLANNING_TICK_BUDGET_TEST`, `A2_ACCEPTANCE_POLICY_TEST`, `A2_C4_ACCEPTANCE_POLICY_TEST`, and the village, guard, combat, terrain, water-escape, and navigation policy suites. No policy test failure was reported.
- Diagnostic-only Gradle 9.9.3 run: compilation and `navBaselineTest` passed, but `policyTest` failed at `build.gradle:627` because Gradle 9.9.3 no longer resolves the task-scoped `javaexec()` call. This is a version/API mismatch and is superseded by the successful canonical Gradle 8.8 + JDK 21 run; no build-script change was made.
- Gradle 9.9.3 diagnostic run: fresh `compileJava`, `compileTestJava`, and `navBaselineTest` all **PASS**; `NAV_SEARCH_BASELINE_TEST: OK (122 comprobaciones)`. This remains diagnostic evidence only.
- Minecraft client/server runtime reproduction for this specific fix: **NOT RUN YET**. The absence of `DISPLAY`/Xvfb in the AegisDesk process environment is not evidence that the runtime test cannot launch: prior unattended `runClient` executions are recorded in `build/navlab/run5.log` and `build/zombie-incident/run2.log`, both showing the render thread, integrated server startup, probe completion, and normal shutdown. The runtime test for this fix must use the established AegisDesk Gradle `runClient` workflow with an isolated disposable GameDir and `--quickPlaySingleplayer`; do not use `run/saves` or any personal world.
- Qwen 4 independent review: unavailable; AegisDesk reports the configured local model endpoint disconnected and the default model unavailable. No Qwen findings are claimed.

## Next validation

1. Perform a short isolated Minecraft runtime test using the documented unattended-runtime procedure and a disposable GameDir. Do not use the user's personal world. Preserve all existing worlds and historical A2/C4 evidence.
2. Capture the integrated-server startup, probe result, and absence of residual Minecraft processes. Reproduce the goal-already-satisfied navigation condition if it can be built deterministically in the disposable fixture; otherwise record the runtime case as `NOT_REPRODUCED` rather than claiming a runtime PASS.
3. Only after runtime evidence, determine whether this crash fix can be closed and committed.

## Scope boundary

This change does not remove or redesign lairs, villages, sieges, spawners, or hostile mob behavior. It is a focused crash correction only.
