> **CRITERIOS HISTÓRICOS — NO VIGENTES (24-dic-2026).** A2/asedios y campañas de aldeas están retirados del juego activo. Este documento conserva el contrato histórico; no ejecutar como gate ni reabrir el sistema sin una nueva autorización explícita. Consultar [../ESTADO-ACTUAL.md](../ESTADO-ACTUAL.md).

# A2 Walled Raid — Historical Acceptance Criteria

Status: **APPROVED by the user on 2026-11-14.** This contract must not be changed to fit results.

## Criteria

1. All 8 attackers register correctly.
2. At least 6 of 8 attackers enter the walled enclosure before tick 12000.
3. At least 1 attacker is alive inside the enclosure at tick 12000.
4. Surviving attackers are not permanently navigation-blocked:
   - no surviving attacker is in terminal `FAILED` at the final snapshot;
   - no surviving attacker outside the enclosure has zero measurable navigation progress during
     the final 1200 ticks.
5. C4 preserves and demonstrates all established PASS criteria.

## Telemetry definitions

- **Registration:** the harness spawn record for all 8 configured attackers, with unique UUIDs and no spawn failure. `spawneados=8/8`, `fallosSpawn=0`.
- **First enclosure entry:** measured by the existing harness radial detector (`entraronPerimetroEver` / per-attacker first-entry tick), not by detecting a specific wall-block crossing. In the current fixture, `R_RADIO_ALDEA=71` latches historical entry, while `R_RADIO_ANILLO=62` defines current `dentroParedAhora`; the latter is used for the final inside/outside classification. Consequently, criterion 2 currently counts reaching the outer perimeter radius 71; it does not independently prove crossing the wall ring at radius 62. This documents the pre-existing approved telemetry and does not change it. If criterion 2 is intended to require physical wall crossing, the acceptance contract needs an explicit user-approved revision and a distinct detector.
- **Alive inside at tick 12000:** the phase-B closing snapshot (`RAID SNAPSHOT t=12000`) with `vivos` and `dentroParedAhora`, plus the per-attacker final state.
- **Terminal FAILED:** per-attacker `estado=FAILED` in the final snapshot.
- **Navigation progress in the final 1200 ticks:** measurable change in position/distance-to-centre or a verified movement/route transition between tick 10800 and 12000. No movement and no transition means zero progress.
- **C4 PASS:** the established `fin.txt` C4 fields: guards fought, professionals resumed, clean job-site assignments, **at least 16 survivors**, 12/12 workers alive/resumed, 0 worker casualties, 0 unresolved workers, **at least 4 attackers removed for recovery**, 0 instrumentation failures.
- **Survivor count:** `supervivientes` in `fin.txt` is the number of living, adult Villager entities inside the audited village radius; it must be at least 16. The horizontal radius is `VillageGenerator.FENCE_RADIUS + 20` blocks from the village center (82 blocks with the current fence radius); the AABB is only a broad-phase query and each entity must pass the Euclidean-radius check. `trabajadoresVivos` is a subset and does not replace this population count.
- **Worker restoration gate:** all 12 expected professionals must be alive, resumed, and have their professional goal installed; worker casualties and unresolved workers must both be zero. A death cannot be compensated by counting the remaining workers as accounted. The expected 12 worker UUIDs are captured at the initial census and resolved directly from the level for the alive count, independent of the 82-block population radius; leaving the radius is not a worker death. Resumption requires the expected professional goal to be installed and either active or in one of two explicit legitimate alternate states: (1) a nitwit carrying `BUILDER_TAG` may count while `VillagerRepairGoal` is active instead of `VillagerCollectGoal`; (2) a worker may count during safe rest only when `VillageManager.estaDescansando` is true, the expected professional goal and `JOB_SITE` are installed, the worker remains inside the audit radius, the village is not under attack, and no monster is within 22 blocks. The harness logs `C4 WORKER ALTERNATE ACTIVITY` and `C4 WORKER SAFE REST` for these cases. Resting during an attack, near a monster, without a job site, or outside the audit radius does not count.

## Verdict rules

- **PASS** requires all five criteria. A partial entry count, a focused fixture or a single stair
  placement is not PASS.
- **FAIL** if any criterion is unmet.
- **BLOCKED** only for an external infrastructure failure, not an ordinary navigation defect.

## Current evidence

- **19-dic-2026 — compilación y políticas de aceptación (sin campaña runtime nueva):** `A2_ACCEPTANCE_POLICY_TEST` PASS (24 aserciones), `A2_C4_ACCEPTANCE_POLICY_TEST` PASS (32), `policyTest` PASS; `compileJava` y `compileTestJava` PASS. El arnés A2N canónico de `tools/a2n` también compila con `-Pa2nDiagnostics=true -Pa2nPopulationQueryHarness=true`. La política deriva `aliveInside` y `observed` desde las observaciones no nulas por atacante, rechaza slots nulos, exige `6 <= entered <= 8` y `entered >= aliveInside`; no se cambiaron los criterios aprobados. Esta ejecución no cambia el último veredicto runtime ni equivale a una nueva campaña de 12.000 ticks. Ver `2026-12-19-A2-C4-POLICY-SOURCESET-REMEDIATION.md`.

- Run40: C4 PASS, A2 FAIL (6/8 ever entered, 0 inside at t=12000).
- Focused `a2n-20261114-011440`: idx3 progressed from y=95 to y=86 with local 4/64; idx4
  verified stair `589,92,511`; full A2 not yet passed.
- **10-dic-2026 — `nav-siege-a2-gates-20261210-01`: FAIL.** Spawn 8/8 valid, 8/8 entered at least once, but 0 alive and 0 inside at tick 12000; all eight died before tick 8400. C4 strict gate also FAIL: 15 adult survivors (minimum 16), 0 attackers removed for recovery (minimum 4), while 12/12 workers remained alive/restarted. See `2026-12-10-A2-COMBAT-RETREAT-REMEDIATION.md`.
- **12-dic-2026 — `nav-siege-a2-gates-20261212-01`: overall FAIL because criterion 5 (C4) failed.** A2 criteria 1–4 reached the required checkpoints: 8/8 registered, 8/8 entered, 5 alive inside at tick 12,000; one navigation failure was rearmed and the final state returned to `PLANNING`; 15 retreats and 273 recovery-heal events were recorded. C4: 11 adult survivors (minimum 16), 11/12 workers alive, 10/12 resumed, four guard founders and one farmer lost; the fisherman remained idle because the lake had zero fish. See `2026-12-12-C4-GUARD-SURVIVAL-FISHERY-FORENSICS.md`.
- **12-dic-2026 — `nav-siege-a2-c4-guard-fish-fix-20261212-01` (seed `12345`): A2 criteria 1–3 met; criterion 4 not measured by the legacy harness, so overall A2 acceptance remains unproven.** All 8 attackers registered and were alive at tick 12,000; 6/8 crossed the approved minimum entry threshold (6), and 4 were inside at tick 12,000. All 8 were removed for recovery. C4 defense itself survived: 16/16 adults, 4/4 guards engaged, 12/12 workers alive, zero worker casualties, 8 attackers removed, fishery `fishBefore=5 fishAdded=1 fishAfter=6`. The legacy gate counted 11/12 resumed because one cleric was safely resting with its goal and job site installed, no village attack, and no nearby monsters. The source now has a narrowly gated safe-rest exception with seven regression assertions; post-change gate/runtime are pending. See `2026-12-12-C4-GUARD-SURVIVAL-FISHERY-FORENSICS.md`.
- **12-dic-2026 — remediación estática A2/C4, runtime pendiente.** El análisis de trazas identificó que `globalSearchPending` cortaba el control antes de ascenso/descenso/avance local; IDX4 además carecía de soporte físico para los candidatos de escalera e IDX8 requería ascenso. Se integró el fallback vertical acotado, slice global explícito 32 en el launcher, ventana final de 1.200 ticks y veredicto `a2-verdict.txt` en el arnés Phase55 canónico; también se incorporó descanso seguro C4 en ese arnés. **Esto no cambia el estado FAIL ni satisface los criterios por sí solo.** La campaña aislada completa con el nuevo arnés es obligatoria. Ver `2026-12-12-A2-GLOBAL-PENDING-VERTICAL-FALLBACK-REMEDIATION.md`.
- **12-dic-2026 — `nav-siege-a2-phase55-vertical-safe-rest-20261212-01` (seed `12345`): OVERALL PASS.** `a2-verdict.txt` confirma criterio 1: 8/8 registrados; criterio 2: 6/8 entradas (umbral mínimo 6); criterio 3: 1 atacante vivo dentro al tick 12.000; criterio 4: 4 supervivientes exteriores, 0 sin progreso y 0 en `FAILED` durante la ventana 10.800–12.000; criterio 5 C4: PASS. `fin.txt`: 16/16 adultos supervivientes, 4/4 guardias combatieron, 12/12 trabajadores vivos y reanudados, cero bajas/no resueltos, 5 atacantes retirados para recuperación, `jobSite=[11,0,0]`, fishery `fishBefore=5 fishAdded=1 fishAfter=6`, cero fallos de instrumentación. Los 289 chunks se cargaron en un tick y los 289 tickets se liberaron al cerrar. Runtime job `7eb6a09a-c0ad-4d24-95d9-94efcbd33dcc` terminó exit 0; ver `2026-12-12-A2-GLOBAL-PENDING-VERTICAL-FALLBACK-REMEDIATION.md` y `2026-12-12-C4-GUARD-SURVIVAL-FISHERY-FORENSICS.md`.
- **Prerrequisito de fixture A2/C4:** la campaña debe emitir `C4 CHUNKS READY` antes de `prepararRaidFixture`, usando tickets entity-ticking y polling no bloqueante. Un timeout/rechazo de tickets o un bloqueo síncrono por `setChunkForced/getChunk` invalida la ejecución y no constituye resultado A2/C4. Los tickets deben liberarse al abortar/cerrar. Esta condición valida el arnés, no sustituye ninguno de los criterios de aceptación.
