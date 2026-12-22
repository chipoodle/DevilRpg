# Guard progression level notification remediation

Date: 19-dic-2026 (local time)
Branch: `feature/autonomous-village`
Implementation commit: `73d431b0`
Status: integrated; policy coverage present; **server runtime log PASS (22-dic-2026)**. The human-client UI is not involved in this log path.

## Defect

The visible guard level is derived from both persisted progression inputs:

`progress = kills + trainingTicks / 6000.0`

`level = 1 + floor(progress / 3)`

Before this fix, `GuardProgression.addKill` decided whether to log a level-up using only `beforeKills / 3 != afterKills / 3`. That predicate could disagree with the actual combined progression:

- `(kills=2, training=6000) -> kill -> (3,6000)`: level remains 2, but the old predicate logged a level-up.
- `(kills=0, training=12000) -> kill -> (1,12000)`: level changes from 1 to 2, but the old predicate did not log.
- `addTraining` recalculated attributes but had no notification path, even when training crossed a level boundary such as `(0,17999) -> (0,18000)`.

A source scan of `src/**/*.java` found no caller of `addTraining` other than its own method declaration. No AFK/barracks training source is currently wired. The API is nevertheless corrected so future training callers do not reintroduce the defect.

## Change

- Added pure `GuardProgressionPolicy.levelIncreased(previousKills, previousTrainingTicks, currentKills, currentTrainingTicks)`. It compares the existing `progress` and `level` functions; the progression curve and persisted NBT keys are unchanged.
- `addKill` snapshots both persisted inputs, increments kills, applies attributes, then logs only when the actual combined level increased.
- `addTraining` uses the same comparison after applying positive training ticks and logs the same level-up summary with cause `entrenamiento`.
- Factored the common log message into `logLevelUp`; it reports cause, resulting level, kills, training ticks, health, armor and damage.
- No guard combat, equipment, health curve, NBT format or minion behavior was changed.

## Regression coverage

`GuardProgressionPolicyTest` covers:

1. A kill with one persisted training equivalent that must not produce a false level-up.
2. A kill that crosses a level because persisted training is already accumulated.
3. A training tick that reaches the exact level boundary.
4. A training tick immediately below the boundary.
5. The ordinary third-kill boundary without training.
6. A kill below the ordinary boundary.
7. A combined kill + training mutation that crosses the boundary together.

The tests invoke only the pure policy and do not instantiate a Minecraft `Villager`.

## Independent Qwen review

Qwen 4 (`unsloth/Qwen4-35B-A3B-GGUF`) reviewed the original defect and the proposed state-transition logic read-only. It independently reproduced the false-positive and false-negative cases and noted that the training mutation also needed the same transition check. A subsequent compact review suggested checking method preconditions and combined/multi-level transitions; source inspection confirms both mutators already reject non-guards, and `addTraining` rejects non-positive ticks. The combined-transition regression was added. Qwen received supplied source/text only; it did not edit files, run Gradle, or access the workspace.

## Validation evidence and qualification

- Direct execution of `GuardProgressionPolicyTest` with Java 21 and the compiled main/test classpath returned exit code 0 and `GUARD_PROGRESSION_POLICY_TEST: OK`.
- A Gradle run of `compileJava compileTestJava policyTest` completed both compile tasks, then failed in an unrelated navigation test with `NoClassDefFoundError: NavBreakActionPolicy`. The class source exists; at the time of the failure its class file was absent from the normal output directory.
- The latest controlled AegisDesk run `compileJava compileTestJava policyTest` completed with exit code 0 and `BUILD SUCCESSFUL in 4m52s` (job `8c94589d-bc45-4a0c-916a-8723b8865a05`). `compileTestJava` executed and the complete `policyTest` suite passed, including `A2_ACCEPTANCE_POLICY_TEST: OK (24 assertions)`, `A2_C4_ACCEPTANCE_POLICY_TEST: OK (32 assertions)` and `GUARD_PROGRESSION_POLICY_TEST: OK`. This run includes the combined kill+training transition regression.
- A separate Gradle invocation `skillCapabilityTest villagePersistenceTest` also completed with exit code 0 and `BUILD SUCCESSFUL in 2m12s`; its output confirms `SKILL_CAPABILITY_INTEGRATION_TEST: OK (443 assertions)` and `VILLAGE_PERSISTENCE_INTEGRATION_TEST: OK (648 assertions)`. AegisDesk did not expose a job ID for this concurrent process; its daemon log was inspected directly.
- The earlier first attempt `ecff2d92-12ee-4d7c-9993-bd1c998d017a` did fail after compilation because a navigation test could not load `NavBreakActionPolicy`; a subsequent full policy run and the final controlled run both passed that test. The failing attempt is retained here for transparent history; no navigation source was changed as part of this guard fix.

## Runtime server verification (22-dic-2026)

`build/blooming-vertical-lab-20261219/server-game/pending-result.txt` records `GUARD_LEVEL_UP PASS`: a server-side villager guard with 12000 persisted training ticks crossed level 1→2 after `GuardProgression.addKill`; the server emitted the expected `[Guard] ... sube al nivel 2 por combate ...` INFO log. This verifies the combined progression predicate and log emission after `73d431b0`. It does not simulate a natural combat kill event. A source scan still finds no active gameplay caller for `addTraining` after the old barracks flow was retired; no barracks/training feature is being reintroduced.

No human-client UI/runtime campaign was part of this verification.
