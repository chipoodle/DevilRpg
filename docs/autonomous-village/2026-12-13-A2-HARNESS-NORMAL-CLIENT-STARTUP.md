# A2 harness normal-client startup isolation — closure

Date: 2026-12-13
Workspace: `/workspace`
Branch at validation: `fix/a2n-harness-normal-client-startup`
Source commit: `e63d82e8` (`fix(client): isolate A2 diagnostics from normal startup`)

## Defect and correction

The default A2 harness mode is `none`. Previously an unrecognized/default mode could enter the harness shutdown/failure path during an ordinary integrated-server startup. The handler now treats an unrecognized mode as disabled: it marks the harness complete, logs a warning, and returns without halting the integrated server. Explicit recognized diagnostic modes remain available.

The Gradle build isolates opt-in A2 diagnostic classes under `build/a2n-diagnostics/classes/java/main`. A normal `compileJava` excludes `debug/**` and removes only the stale debug package from the normal class output after compilation. This prevents a previously compiled A2 subscriber from being loaded by a normal IDE/client run.

## Validation evidence

- Java: 21.
- Gradle: project wrapper 8.8.
- Command: `gradle compileJava -x createMinecraftArtifacts --console=plain`.
- AegisDesk job: `e32b4b02-1d36-4329-a1f1-0c8d7b8fc0ef`.
- Result: exit code 0, `BUILD SUCCESSFUL`, `compileJava` executed.
- Post-build inspection: `build/classes/java/main/com/chipoodle/devilrpg` contains no `debug/` directory. The normal output therefore has no compiled A2 debug subscriber.
- The separate opt-in output `build/a2n-diagnostics/classes/java/main` still contains diagnostic classes; it is isolated from the normal class output and was not used by the normal build.
- Git fetch completed. Before integration, the topic branch matched `origin/fix/a2n-harness-normal-client-startup` exactly (0 ahead/behind); it was one commit ahead of `origin/feature/autonomous-village`.

## Validation boundary

This is a compile and class-output-isolation PASS. It is not a claim that the Minecraft GUI/client was launched or that entering a world was runtime-tested in this validation. The next unattended client run must use the documented isolated GameDir and `--quickPlaySingleplayer` procedure in `TESTING-UNATTENDED-RUNTIME.md`; do not use the user's world.

## Repository hygiene and authorization

The user has permanently authorized the necessary DevilRpg work without repeated confirmation: focused builds/tests, exact-path staging, commits, pushes, validated fast-forward integration, synchronization of local/remote branches, and deletion of obsolete local topic branches only after verifying integration. This is recorded in `AGENTS.md` and is not to be re-requested.

No `clean`, reset, stash, force-push, world deletion, or historical A2/C4 evidence deletion was performed. No additional temporary source/log files were created for this closure. Existing ignored build outputs were left intact; the normal class output was verified to exclude `debug/**`.

## Closure action

Integrate this topic commit into `feature/autonomous-village` by fast-forward, push the canonical branch, verify both refs and a clean worktree, then remove only the now-integrated local topic branch. Keep the remote topic ref unless the repository's branch policy explicitly removes it. Update `NEXT-SESSION.md` to point at the canonical branch and leave no functional follow-up for this defect other than the separately labeled unattended Minecraft client validation.
