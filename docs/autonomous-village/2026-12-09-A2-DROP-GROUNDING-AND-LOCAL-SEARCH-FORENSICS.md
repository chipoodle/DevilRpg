# 2026-12-09 — A2 full-run interruption and DROP/local-search liveness forensics

## Run identity and stop reason

- Run ID: `nav-siege-full-20261209z`.
- GameDir isolated: `build/a2n/nav-siege-full-20261209z/game`.
- Dedicated Minecraft 1.21.1 / NeoForge 21.1.249 server, Java 21, Gradle Wrapper 8.8.
- Intended phase B: 12.000 ticks, plus 1.200 C4 recovery ticks.
- The run was deliberately stopped by AegisDesk at approximately harness tick 7.018 after multiple attackers showed prolonged non-progress. It did not reach the 12.000-tick acceptance gate and has **no A2 PASS/FAIL verdict**. World, logs and trace are preserved.

## A2 observations before stop

- Fixture/spawn: 8/8 attackers spawned and registered.
- By tick 3.000, only 3/8 had crossed the wall; those entrants subsequently died in normal guard combat. IDX4 died at tick 6.719 outside the perimeter. At stop, the four remaining attackers were still alive but stalled or planning.
- No verified bell-conquest event was present in the captured log before stop.
- Trace: 122.686 lines / approximately 37.5 MB.
- Global search restarts: 7, versus 144 in the preceding baseline trace. The anchored global search correction remains effective at suppressing start-drift restart churn.

## Defect A — DROP recovery waits indefinitely for onGround

IDX1 (`af635c2f-98ca-4cb4-8ab4-7e158f77c7e6`) repeatedly emitted `DROP_TAKEOFF_RECOVERY_WAIT_GROUNDED` while remaining at approximately:
- live cell: `728,65,599`
- exact position: `728.5,65.35,599.5`
- takeoff target: `727,64,599`
- `onGround=false`, feetValid=true, support=true, fits=true, velocity=(0,0,0)
- landingHeightReached=false; validLanding=false.

The state persisted for thousands of ticks. The old trace did not record fluid/noGravity/downward-collision diagnostics, so the exact physical reason for the missing onGround flag was not yet established. The nearby terrain dump reports surfaceY=64 around x=728,z=600.

### Corrective implementation now in the working tree

- Added `NavDropGroundingPolicy`: only permits a nudge when the entity is not grounded, feet/support/AABB are valid, it is not in fluid, vertical velocity is stable, a downward collision probe finds solid support, and the state has persisted at least 20 ticks.
- `NavExecutor` now probes a 0.40-block downward AABB and applies a small downward velocity (`-0.08`) at a bounded 20-tick cadence so Minecraft collision resolution can establish grounded state.
- Added trace fields/events: `DROP_TAKEOFF_GROUNDING_PROBE` and `DROP_TAKEOFF_GROUNDING_NUDGE`, including fluid, noGravity, blockBelow, velocity, stable ticks and collision result.
- Added nine policy assertions in `NavPlannerStateTest`.
- The initial `compileJava compileTestJava policyTest` job `dc41dea7-9bad-472f-987e-d15cf7b827d5` was recorded as successful in the prior checkpoint. The later full `gradle test` job `11a57ba0-eb3f-4f86-8744-789500a37cf3` expired before its result could be retrieved; do not claim its outcome.
- Fresh validation after both fixes completed successfully: job `94060d7a-cd99-4745-8f24-678ab1876f95`, exitCode 0, `BUILD SUCCESSFUL in 5m 6s`; `compileJava` and `compileTestJava` UP-TO-DATE, `policyTest` executed. `NAV_PLANNER_STATE_TEST` passed with all nine DROP-grounding and four search-priority assertions. This is static/policy validation only; neither fix has yet been validated in Minecraft runtime.

## Defect B — local siege search can repeatedly exhaust its 900-expansion cap

The same trace shows local siege searches repeatedly reaching `hitBudget=true` at 900 expansions. Outcomes differ by attacker:
- IDX3 repeatedly received a partial route one block closer, accepted it, moved, and replanned. It progressed from x=597 to x=606 over thousands of ticks; this is safe but too slow for the current acceptance window.
- IDX7 received a partial 15-node route at tick 4.980 and later a one-node partial route at tick 7.007; both were accepted as advancing. It still advanced very slowly.
- IDX8 initially received partial routes to x=736 and x=735, then repeatedly returned no usable route at the same start/objective. `SIEGE_LOCAL_SEARCH_COMPLETE` showed `hitBudget=true`, `accepted=false`, and zero route nodes at ticks 3.029, 3.418, 3.848, 4.256, 4.674, 5.163, 5.591, 6.018, 6.410 and 6.796.
- The local search uses `MAX_EXPANSIONS_PER_PLAN=900`; the global strategic search remains separately bounded at 8.000. Source inspection found an ordering defect in `tryPlan`: `planSiegeLocalIncremental(now)` runs before checking whether `globalCache` already contains a pending strategic search. When the local search hits budget, `intentarRutaGlobalValidada(now)` can start the 8.000-expansion global search and return; on the next tick, `tryPlan` enters the local planner first again. This starves advancement of the retained global frontier and permits the same 900-expansion local search to repeat. The fix is to prioritize and advance `globalCache.pending()` before starting/advancing siege-local A*; do not increase either budget blindly.

## Decision

The 12.000-tick run was stopped because IDX1's grounded-wait loop and the repeated empty local searches already demonstrated that the campaign could not satisfy the current A2 acceptance. This avoids spending the remaining runtime on a known-invalid attempt. Do not treat the stop as an official A2 verdict.

Next:
1. Finish and inspect the full Gradle test run for the grounding policy.
2. Run a fresh short A2 diagnostic in a new disposable GameDir and verify the grounding probe/nudge for IDX1.
3. Implemented `NavSiegeSearchPriorityPolicy`: when a siege attacker has a pending global strategic search, `tryPlan` advances that retained frontier before attempting another 900-expansion local search. Added four policy assertions and a throttled `SIEGE_GLOBAL_SEARCH_PRIORITY` trace event. Static validation passed in job `94060d7a-cd99-4745-8f24-678ab1876f95` (`BUILD SUCCESSFUL`, 5m06s); runtime proof is pending.
4. Only after those gates, run a fresh 12.000-tick A2 acceptance and repeat C4.
