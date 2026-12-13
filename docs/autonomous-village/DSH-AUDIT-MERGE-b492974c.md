# DSH Audit — Merge `b492974c` (feature/autonomous-village → WIP nav remediation)

- **Auditor:** DSH subagent `agent-1` (deepseek/Qwen4 route), read-only mandate per AGENTS.md collaboration policy.
- **Date:** 2026-12-12 (America/Mexico_City).
- **Repo / branch:** `D:\Documents\DevilRpg-autonomous`, `fix/nav-planner-resumable-zombies`.
- **Merge under audit:** `b492974c` = merge of `8bac1940` (origin/feature/autonomous-village) into `d9008462` (local WIP nav-planner remediation). Author Chipoodle, 2026-12-12 07:45:22 −0600.
- **Constraints honored:** zero modifications to any existing file; the only write performed by this audit is this report. No builds or tests were executed (orchestrator runs the Gradle suite in parallel). Per AGENTS.md: facts, inferences and hypotheses are separated; every claim cites file + method/line or an executed git command; no PASS is declared without execution evidence.

---

## 1. FACTS (each verified by an executed command this session)

**F1 — Topology and worktree state.**
`git rev-parse HEAD` → `b492974c681d563bd2b940900c78238a24e0bb07`. `git status --porcelain` → empty (clean tree; worktree reads below reflect the merged state). Parents per `git show -s b492974c`: `d9008462` + `8bac1940`.

**F2 — The brief's merge base is wrong.**
Executed `git merge-base d9008462 8bac1940` → **`71a5a4cf`**, not `0f10836c` as the tasking brief assumed. Corroborated independently by the feature checkpoint itself (`NEXT-SESSION.md` L115, verbatim: base `71a5a4cf`, "que también es el merge-base con feature"). All scoping below uses `71a5a4cf`.

**F3 — Merge delta = exactly 4 files; identical to the feature-only delta.**
`git diff --name-status d9008462..b492974c`:
1. `docs/autonomous-village/2026-12-02-SOUL-WOLF-HEALTH-PERSISTENCE-FIX.md` (+27)
2. `docs/autonomous-village/NEXT-SESSION.md` (+15/−0)
3. `src/main/java/com/chipoodle/devilrpg/capability/player_minion/PlayerMinionCapabilityImplementation.java`
4. `src/main/java/com/chipoodle/devilrpg/entity/SoulWolf.java`

`git diff --name-status 71a5a4cf...origin/feature/autonomous-village` returns the **same 4 files (all M)**. ⇒ The merge is exactly the feature-side delta applied on top of WIP. **Zero nav/A* surface touched**: no `NavExecutor`, `NavPlanner`, `NavGraphSearch`, `NavPlanningTickBudget`, policy, or harness file appears in either delta. (`git show b492974c -- <paths>` is empty for clean merges; two-endpoint diffs were used instead.)

**F4 — The Java deltas are comments-only.**
`git diff d9008462 b492974c -- <the two java files>`:
- `PlayerMinionCapabilityImplementation.java`: ONE added comment line at L951 (`// La adopción/recreación recupera la salud del NBT; reaplicar el nivel nunca debe curar al lobo.`) immediately above the pre-existing call `wolf.updateLevelPreservingHealth(player);` (L952).
- `SoulWolf.java`: two Javadoc-only edits — `updateLevel` javadoc L106–108 now points recovered wolves to `{@link #updateLevelPreservingHealth(Player)}`; `updateLevelPreservingHealth` javadoc L113–115 reworded. No signature or body change: `updateLevel(Player)` → `updateLevel(owner, false)` (L109–111); `updateLevelPreservingHealth` → `updateLevel(owner, true)` (L117–119); private gate sets health via ternary on `preserveHealth` (L139–142).
- Control check — `git diff 71a5a4cf origin/feature/autonomous-village -- <same two files>` → `+1/−0` and `+4/−2`, the **same comment-only hunks**. ⇒ The feature side added **zero functional Java change** relative to the true base; the merge carried only doc-level refinements.

**F5 — The health-preservation architecture pre-exists in both parents.**
In `PlayerMinionCapabilityImplementation.java` (1002 lines): `prepareAdoptedMinion(ITamableEntity, Player)` L935 captures `previousHealth`/`previousMaxHealth` (L940–942), applies level/passives, then restores via `MinionHealthPreservationPolicy.healthAfterMaxHealthChange(previousHealth, previousMaxHealth, livingMinion.getMaxHealth())` (L978–981) with the ordering rationale documented at L932–934/L964–970 and broad `catch (Exception e)` L986–989; wisps/bear take plain `updateLevel` (L953–960); `bringToPlayer(...)` L992–1001. `MinionHealthPreservationPolicy.java` + `MinionHealthPreservationPolicyTest.java` exist in **both** `d9008462` and `b492974c` (`git ls-tree`). `git log --oneline 71a5a4cf..d9008462 -- <SoulWolf.java> <PlayerMinionCapabilityImplementation.java>` → **EMPTY**: WIP never touched either file since the true base.

**F6 — Method provenance (pickaxe + ancestry).**
`git log -S 'updateLevelPreservingHealth' --all -- SoulWolf.java` → `b35d6c38` ("fix(minion): preserve soul wolf health on restore"), `4f38def4`, `ad253383` ("fix(minions): preserve soul wolf health when restoring"). Ancestry checks (`git merge-base --is-ancestor`): `b35d6c38` is in **both** parents (⇒ ancestor of base — the fix predates the split); `4f38def4` is feature-only; `ad253383` is reachable from neither parent (orphaned ref, likely superseded on the r2 line before merge `ec66c983`). Combined with F4/F5: the method and its gating predate both parents; post-base commits adjusted only surrounding comments/docs.

**F7 — Zero identifier collision between merged domain and nav remediation.**
`git grep -n -E 'NavExecutor|RetreatPolicy|ThreatPolicy|canStartRetreat|a2n\.|Budget'` over the two merge-touched Java files → 0 matches. `git grep -n -i -E 'SoulWolf|Minion'` over `entity/nav/**`, `AttackerRetreatPolicy.java`, `AttackerThreatPolicy.java` at `b492974c` → 0 matches (exit 1). The merged domain (minion adoption/SoulWolf) and the nav-remediation surface are disjoint.

**F8 — Zero conflict markers.**
`git grep -P '^(<{7} |={7}$|>{7} )' b492974c` → no output. (An earlier loose `=`-run search matched ~24 decorative separator lines in pre-existing `tools/arnes/*.txt`; those files are untouched by the merge — false positives, excluded.)

**F9 — NEXT-SESSION.md is a strict union: nothing lost from either side.**
Merged file = 3043 lines. Newest-first ordering preserved: the 10-dic WIP block starts at L1 (`# CHECKPOINT VIGENTE`, headers at L1/19/39/56/74/112/123/135). Feature soul-wolf block at **L112–119**, extracted verbatim from `git show 8bac1940:NEXT-SESSION.md` — all 6 bullets byte-identical (feature branch state, restored-stash commit `2d152fb2` 9 files +540/−31, WIP gate log, stashes preserved, pending items, environment note). Numstats: vs WIP `+15/−0`; vs feature parent `+284/−0`. **Pure insertion against both parents ⇒ zero lost bullets in either direction.**

**F10 — DEVIATION FINDING: the 04-dic RESCATE section exists twice after the merge.**
Uppercase-phrase counts of `RESCATE ACUÁTICO` (verified per revision with identical patterns): `d9008462` = **1**, `8bac1940` = **1**, `b492974c` = **2**. Line-level reconstruction:
- Base `71a5a4cf`: one section — `# CHECKPOINT VIGENTE — RESCATE ACUÁTICO / REANUDACIÓN TRAS SUSPENSIÓN (04-dic-2026)` + bullets ("Estado al 05-dic-2026", "Siguiente gate", …).
- WIP `d9008462`: same bullets, header relabeled to `# CHECKPOINT HISTÓRICO — …` (count 1).
- Feature `8bac1940`: unchanged from base in this region (still VIGENTE, count 1), with the new soul-wolf checkpoint added elsewhere.
- Merged `b492974c`: **both** variants survive — empty `HISTÓRICO` header at **L108** (no bullets under it; `---` follows immediately), the feature soul-wolf block at L112–119, then a second `VIGENTE` header at **L123** carrying ALL original bullets intact (L125 "Estado al 05-dic-2026…", L126 "Flujo Git nuevo…", L127 "Corrección implementada…", L128 "Hallazgo de auditoría…").
⇒ The brief's expectation that the phrase appears "exactly once" is **violated**. Because numstat shows 0 deletions vs both parents, this is structural duplication (an orphaned empty header + a duplicated topic label), **not** content loss.

**F11 — No build/metadata/registry changes.**
`build.gradle` absent from both deltas. The WIP-side version already wires custom suites via `javaexec` (`NavTerrainMatrixTest`, `NavScenarioContractTest`, `TunnelPlanPolicyTest`, `NavDropColumnPolicyTest`, …) with `tasks.named('test') { dependsOn tasks.named('policyTest') }`. `git diff --name-only 71a5a4cf...8bac1940` filtered on `ModEntities|Register|registry` → EMPTY: the merge and feature add no wiring/registration.

**F12 — Property/config surface untouched.**
All `a2n.*` keys are WIP-side debug-harness defaults in `A2NavHarness.java` (L43 `a2n.mode="none"`, L169 `diagSnapshotTick=-1`, L2136 `fixtureChunkTimeoutTicks=600`, L2496–2498 fase A/B/recuperación = 3000/6600/1200); nav budget knobs live in `NavExecutor.java` (L44 `devilrpg.nav.budget`, L78 `budgetRetries`, L128–129 `globalBudget` + env fallback `DEVILRPG_NAV_GLOBAL_BUDGET`); `ForestryNavigationGateway.java` L38 `navigationMode="OFF"`. The feature side edited none of these files (F3). No new default was introduced by the merge.

**F13 — Stale probe still in tree.**
`tools/a2n/QwenProbe.java` is present at `b492974c`, despite BOTH sides documenting its removal: feature bullet L115 ("sonda temporal de conectividad — eliminar antes de merge") and the WIP pending list L118 ("retirar QwenProbe.java antes del merge"). It sits under `tools/` (outside the Gradle source set), so it cannot break compilation, but it contradicts the documented plan.

**F14 — Stashes preserved per policy.**
Checkpoint L117: `stash@{0}` = WIP nav content now committed in `2d152fb2` (safe duplicate); `stash@{1}` = ChatGPT sync backup integrated into feature via merge `ec66c983`. Deletion only after unambiguous recovery confirmation and explicit approval. Unchanged by the merge.

---

## 2. INFERENCES (clearly marked as inferences, not facts)

**I1 — Integration risk: LOW.** The merge adds no functional code delta (F4), zero identifier overlap with the nav remediation surface (F7), disjoint cross-references, a clean worktree (F1), and docs that are a strict union of both parents (F9). Nothing in the merged domain can regress nav planner behavior by construction.

**I2 — Mechanism of the F10 duplication.** Most plausible reading: during conflict resolution around this region, git (or a manual assembly step) kept WIP's renamed `HISTÓRICO` header while re-materializing the base/feature `VIGENTE` variant beneath the newly inserted soul-wolf block. The absence of conflict markers (F8) means no unresolved text exists; the result is a hybrid structure, not a botched merge marker. Exact auto-vs-manual provenance of this hunk was not directly observed and remains an inference.

**I3 — Feature "fix(minions)" commits were doc-level on these files.** F4's control diff plus F6's ancestry place every post-base change to `SoulWolf.java`/`PlayerMinionCapabilityImplementation.java` inside comment/Javadoc territory; consistent with the commit messages being refinement/documentation rounds around an already-shipped fix (`b35d6c38`).

**I4 — Static evidence supports compilation expectations only.** No identifier collision, no signature change, no new dependency ⇒ no static reason to expect build breakage. Per AGENTS.md, this is not execution evidence; the orchestrator's Gradle run and an isolated unattended runtime remain the first true gates for the merged tree.

---

## 3. HYPOTHESES (unverified)

**H1 —** Removing the empty `HISTÓRICO` shell at L108–110 (or relabeling the duplicate at L123) restores the documented "single RESCATE checkpoint" state with zero content change, since all bullets already live under one header. Requires write authorization outside this audit's read-only mandate.
**H2 —** The orchestrator's Gradle suite will be the first execution evidence for the merged tree; per checkpoint L119, the custom `JavaExec` suites are never up-to-date and re-execute on every run, so its result should be treated as authoritative rather than assumed from prior gates.

---

## 4. Per-task verdicts

| # | Task | Verdict | Evidence |
|---|------|---------|----------|
| 1 | Two-dot diff + feature-only delta; confirm zero nav/A* surface touched | **PASS (verified)** — with correction: true merge base is `71a5a4cf`, not the brief's `0f10836c` | F2, F3 |
| 2 | Java diffs vs WIP remediation; identifier-collision risk LOW/MEDIUM/HIGH | **Risk = LOW** — comment-only delta, zero collisions, disjoint cross-refs | F4–F7, I1 |
| 3 | NEXT-SESSION.md merge integrity (both blocks verbatim, newest-first, no lost bullets, RESCATE exactly once) | **PARTIAL FAIL on strict wording** — blocks present verbatim, ordering and no-loss confirmed; **"exactly once" violated: 2 occurrences incl. an empty duplicate shell** | F9, F10 |
| 4 | Zero conflict markers | **PASS (verified)** | F8 |
| 5 | Flag anything the merged tree still needs before a runtime campaign | **3 flags**: stale `QwenProbe.java` (F13); duplicate RESCATE header (F10, docs-hygiene, no data loss); no runtime validation of this merged tree exists anywhere — AGENTS.md unattended gate outstanding (I4) | F13, F10, I4 |

---

## 5. VERDICT BLOCK

**Findings:** one genuine deviation (duplicate/empty RESCATE section in NEXT-SESSION.md, L108 vs L123 — documentation-hygiene severity, zero data loss); one stale-artifact flag (`tools/a2n/QwenProbe.java` present against two documented removal directives); everything else clean — merge delta is docs + 1 comment line + Javadoc, feature-only delta identical, no functional Java change vs base, no collision surface, no conflict markers, no build/registry/config deltas.

**Risk assessment:** **LOW** for integration (F4–F7, I1). Medium-low documentation risk only if NEXT-SESSION.md is used as the session handoff without first deduping (a future reader could act on two conflicting headers for one 04-dic checkpoint).

**Ordered recommended actions:**
1. **Dedupe the RESCATE section** in `docs/autonomous-village/NEXT-SESSION.md` (remove empty L108–110 shell or collapse to a single header). Needs write authorization — out of scope for this read-only audit (H1).
2. **Delete `tools/a2n/QwenProbe.java`** (and its launcher references) per both checkpoints' own instruction, before any runtime campaign (F13).
3. **Treat the orchestrator's Gradle result as the first execution evidence** for the merged tree; do not promote static audit to PASS (AGENTS.md rule; I4/H2).
4. **Run AGENTS.md-compliant unattended runtime validation** of the merged tree — isolated GameDir via `--quickPlaySingleplayer`, mandatory `options.txt`, watchdog, kill run tree — covering both the resumed-zombie pursuit and SoulWolf adoption health behavior (never exercised at merge time).
5. **Correct the provenance record** in any downstream doc that repeats the brief's merge base `0f10836c` → true base `71a5a4cf` (F2).
6. Keep both stashes (`stash@{0}`, `stash@{1}`) until recovery is confirmed unambiguous; delete only with explicit approval (F14).

**NOT verified (explicit):**
- No build, test, or lint was executed by this audit; compilation of the merged tree is unproven here.
- Runtime behavior of any merged code path (incl. soul-wolf health preservation in game) is entirely unverified.
- No execution evidence exists anywhere in the repo for merge commit `b492974c` specifically — all cited gates (`build/gate-wip-verify.log`, etc.) predate or postdate it and were not re-run.
- Exact auto-vs-manual mechanism of the F10 hunk resolution (inference I2 only).
- Branch containment of orphaned pickaxe commit `ad253383` beyond negative is-ancestor checks.
- Launcher scripts around `QwenProbe.java` were not individually enumerated.

*Report generated read-only by DSH subagent agent-1; the repository contains no other modification from this audit.*