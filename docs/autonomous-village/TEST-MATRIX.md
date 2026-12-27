# MATRIZ DE PRUEBAS — AUTONOMOUS VILLAGE (actualizada 2026-12-10)

> **ARCHIVO HISTÓRICO / SUPERSEDED.** Esta matriz conserva resultados y criterios de la etapa de aldeas/asedios de noviembre–10-dic-2026. No representa el backlog ni los gates funcionales actuales. A2/C4, aldeas autónomas, oleadas y sus campañas ya no forman parte del juego activo. Consulta `../PENDIENTE.md`, `../ESTADO-ACTUAL.md`, `../AI-START-HERE.md` y `../AI-TOOLS-AND-WORKFLOW.md` para el estado y pruebas actuales. No reabras tareas históricas basándote únicamente en filas FAIL/OPEN de este archivo; preserva su evidencia.

## 0. Gates A2/C4 históricos — 10-dic-2026

- `NavPlanningTickBudgetTest`: 19 assertions; cuota por propietario y presupuesto global.
- `NavStairRetryPolicyTest`: 10 assertions; backoff de 20 ticks tras `NO_PROGRESS`, con invalidación por cambio de posición/objetivo.
- `A2C4AcceptancePolicyTest`: 25 assertions; mínimos C4, roster profesional exacto 12/12 sin bajas/no resueltos y radio euclidiano horizontal (el AABB no cuenta esquinas).
- `AttackerRetreatPolicyTest`: 18 assertions; presupuesto de cuatro maniobras finitas, cooldown, recuperación limitada.
- `AttackerThreatPolicyTest`: 8 assertions; trigger grupal al 95%, límite exacto del umbral, presupuesto y cooldown.
- `StairBuildResultTest`: 12 assertions.
- `TunnelPlanPolicyTest`: 31 assertions; hasta 6 planes × 3 pasos por misión, sin exceder 18 pasos.
- `NavDropColumnPolicyTest`: todas las aserciones verdes; valida columna y aterrizaje natural.
- `NavTerrainMatrixTest`: 37 assertions.
- `NavScenarioContractTest`: 253 comprobaciones de contrato declarado; **no equivale a evidencia runtime**.
- La campaña runtime actual se registra en el primer bloque de `NEXT-SESSION.md`; no marcar filas RUNTIME como demostradas antes de inspeccionar `fin.txt` y las trazas.

> Validación local del 10-dic-2026: suite completa `gradle test` BUILD SUCCESSFUL (Java 21, exit 0, 7m33s); gate `a2nFocusedPolicyTest` BUILD SUCCESSFUL (exit 0, 26s), con ambas políticas de retirada incluidas. Estos resultados validan código/políticas, no el comportamiento de Minecraft. La última campaña A2/C4 sigue FAIL; se necesita la siguiente campaña runtime para medir la remediación.

---

# MATRIZ DE PRUEBAS — AUTONOMOUS VILLAGE (actualizada 2026-11-24)

> Esta matriz clasifica **qué se prueba, con qué mecanismo, en qué gate y qué invariante protege**. No sustituye a
> la evidencia runtime: una fila marcada `RUNTIME` solo se considera demostrada cuando existe un run concreto con
> `fin.txt`/JSON/logs. Los runs viven en `build/c4n/**` y no se borran.

## 1. Niveles

| Nivel | Mecanismo | Dónde | Necesita servidor |
|---|---|---|---|
| Unitario puro | Programa `main`, sin Minecraft | `src/test/java/**` (tarea `policyTest`) | No |
| Integración NBT | `Bootstrap.bootStrap()` + `CompoundTag`/`SavedData`/`NbtIo`/entidad real | `src/villageTest/java/**` (tarea `villagePersistenceTest`) | No |
| Integración Skills | `Bootstrap.bootStrap()` + árbol JSON + capability + NBT real | `src/skillTest/java/**` (tarea `skillCapabilityTest`) | No |
| Integración Food | Contenedores/NBT reales | `src/foodTest/java/**` (`foodNbtTest`, `foodIntegrationTest`) | No |
| Runtime C4 | Servidor NeoForge real, mundo desechable, 3 fases | `tools/c4n/C4StandaloneHarness.java` | **Sí** |
| Runtime A2 | Servidor NeoForge real, asedio, mundo desechable | `tools/a2n/A2NavHarness.java` | **Sí** |
| Runtime cliente unattended | Cliente NeoForge real, quickPlay, sin clics/teclado/foco | `build/<lab>/game` + probe cliente | **Sí** (interfaz visible permitida) |

## 2. Matriz de pruebas por área

### 2.1 Persistencia de aldea y censo (Incremento 3 · B)

| Prueba | Nivel | Aserciones | Gate | Invariante / qué protege |
|---|---|---:|---|---|
| `VillagePersistenceIntegrationTest` | Integración NBT | **553** | `villagePersistenceTest` → `test` | I388, I389, I400, I403: save/load real, dos ciclos, fichero, parcial, corrupción, identidad, JOB_SITE, fundadores, reconciliación, **limpieza por muerte** (bloque 11) y **refresco de `OwnerPos`** (bloque 12) |
| `VillageRosterInvariantsTest` | Unitario | 12 | `policyTest` | I387: 12 puestos, 4 fundadores, UUID único, cupo, un dueño por puesto |
| `VillageJobSiteOwnershipPolicyTest` | Unitario | **59** | `policyTest` | Un solo dueño por POI; idempotencia; no destruir titular; **puestosDelTitular** (L1/I400); **restauración del titular frente a `yaDeOtro`** (L3/I402); **L2 titular no cargado: limpia duplicados y no libera ticket** |
| `VillagePopulationLoadPolicyTest` | Unitario | 7 | `policyTest` | Ventana de gracia de carga (no repoblar antes de cargar) |
| `VillageFarmOwnershipTest` | Unitario | 6 | `policyTest` | Una parcela, un dueño; liberación segura |
| `VillageTerrainPolicyTest` | Unitario | **28** | `policyTest` | I421/I423: `VillageSpawnGuard` corta todos los tipos de spawn hostil (incluidos SPAWN_EGG/COMMAND/MOB_SUMMONED/null) dentro de aldea generada y no caída; no corta fuera/no monstruos. Campo activo desde generación y solo desactivado por Fallen. I422: campana destruida+y viva cae; ya caída no repite; sin campana no cae |
| `VillageForestLayoutTest` | Unitario | 20 plazas | `policyTest` | Separación interior/arboleda, radio |
| `WarehouseApproachPolicyTest` | Unitario | 8 | `policyTest` | Acceso al almacén |
| `FoodHungerPolicyTest`, `PantryCreditPolicyTest` | Unitario | — | `policyTest` | Comida/crédito de despensa |
| `FoodStateNbtTest`, `FoodIntegrationTest` | Integración NBT | — | `foodTestSuite` → **`test`** | NBT real de comida y `VillageSavedData`; **`pantryPhysical` ya se ejecuta** y exige conservación de puntos al retirar |
| `SkillCapabilityIntegrationTest` | Integración Skills | **416** | `skillCapabilityTest` → `test` | I401: 33/33 skills con nodo/coste/display; 36 nodos y 3 raíces; mapas NBT completos; partida vieja recibe skills nuevas sin pisar valores; iconos contra el registro real; **I416: 0-maná no fuerza humano→lobo**; **I417: payload directo solo TRANSFORM_WEREWOLF con nivel**; **I418: regen compartida**; **I419: árbol solo mismo total o +1 con punto**; **I420: asignación de minion/pasivo vetada y árbol saneado** |
| Skills · servidor dedicado | `runServer -PskillHarness=true` (fake player) | **25 checks** | `SKILL_SERVER_HARNESS` | S1: capability/árbol/ejecutores en servidor real, transformación/reversión, maná, skill de minion sin crash y NBT; **no sustituye SkillScreen/HUD** |

### 2.2 Navegación y planner (Incremento 2/3 · C/D)

| Prueba | Nivel | Aserciones | Gate | Invariante / qué protege |
|---|---|---:|---|---|
| `NavTerrainMatrixTest` | Unitario (matriz) | 36 | `policyTest` | STEP_UP/DROP/BREAK/BUILD/presupuestos; escenarios runtime documentados |
| `NavVerticalBuildPolicyTest` | Unitario | 39 | `policyTest` | Ascenso +1, BUILD con pies/acción separados |
| `NavBreakGraphStateTest` | Unitario | — | `policyTest` | Estado post-BREAK y arista exacta |
| `NavBreakAttackPositionPolicyTest` | Unitario | 8 | `policyTest` | Posición de ataque BREAK |
| `NavBreakFilterPolicyTest`, `NavBreakRoutePolicyTest`, `NavBreakContractTest` | Unitario | — | `policyTest` | Filtros/contratos de rotura |
| `NavDrop*PolicyTest` (Approach, Ownership, EdgeStep, Overshoot, Column) | Unitario | — | `policyTest` | Caída segura, despegue, aterrizaje, no reutilizar fuente inválida |
| `NavNeighborPolicyTest` | Unitario | 16 | `policyTest` | 8 vecinos + `(0,0)`, sin relajar aristas |
| `NavClimbPolicyTest`, `NavClimbStepPolicyTest` | Unitario | — | `policyTest` | Escalón/escalera y cadencia |
| `TunnelActionPlannerTest`, `TunnelExecutionPolicyTest`, `TunnelPlanPolicyTest` | Unitario | 20/31/25 | `policyTest` | Túnel subordinado: fases, cursor, topes |
| `TraversalActionLeasePolicyTest`, `TraversalActionDispatchPolicyTest` | Unitario | 23/6 | `policyTest` | Un solo lease/acción por tick |
| `NavPlannerMetricsTest` | Unitario | 68 | `policyTest` | I390: métricas exactas, no-op OFF, memoria acotada, null/ids raros |
| `NavSearchBaselineTest` | Unitario (A* real) | 119 | `policyTest` / `navBaselineTest` | I390: determinismo, no-regresión ON/OFF, línea base |
| `NavPlannerStateTest`, `NavRouteNodePolicyTest`, `NavGoalMetricTest` | Unitario | — | `policyTest` | Estado del planner, nodo de ruta, métrica de meta |
| `NavRecovery*`, `ObstructionRecoveryPolicyTest`, `NavSnap*` | Unitario | — | `policyTest` | Recuperación acotada, snap con dueño, no re-entrar |
| `MissionDestinationTest`, `NavArrivalPolicyTest` | Unitario | — | `policyTest` | Destino/meta de misión y llegada exacta |

### 2.3 Asedio, guardias y generación

| Prueba | Nivel | Gate | Invariante / qué protege |
|---|---|---|---|
| `SiegeWaveStateTest`, `WorldSiegePolicyTest`, `RaidTacticalBoardTest` | Unitario | `policyTest` | Estado de oleada/asedio, sin recompensa falsa |
| `Forestry*Test` (TreeClaims, ResourceTrace, TaskPolicy/Controller/Planner) | Unitario | `policyTest` | Silvicultura: claims, traza, controlador, planificador |
| `VillageGoalPriorityTest`, `VillageTaskNavigationPolicyTest` | Unitario | `policyTest` | Prioridad de goals y navegación de tareas |
| `GenerationBudgetTest` | Unitario | `policyTest` | Presupuesto de generación acotado |
| `AdvanceUnderFirePolicyTest` | Unitario | `policyTest` | Avance bajo fuego sin romper la misión |
| `TacticalEscapeBudgetTest`, `NegativeDestinationCacheTest` | Unitario | `policyTest` | Presupuestos/negativos acotados |

### 2.4 Runtime

| Escenario | Herramienta | Invariante / criterio | Evidencia aceptada |
|---|---|---|---|
| C4 standalone save/reload | `tools/c4n/lanzar-c4n.ps1` | I387 + 12/12, 4 fundadores, 0 duplicados/huérfanos, identidad, goals, reanudados, `guardado_ok`, invariantes del roster | `build/c4n/c4n-20261124-0250` (**PASS 3/3, cobertura 11/11**) |
| C4 puestos/guardias | mismo arnés | `jobsite-<fase>.txt`, `AL_CARGAR`, máscara de fundadores, equipo | JSON/log del run |
| POI real `ServerLevel`/`PoiManager` | `tools/poi/lanzar-poi-harness.ps1` | 4 fases, tickets, digest vivo==disco, tardío, F1–F4, parcial medido | `build/av/poi-final-20261124-0305` (**POI_PASS 4/4**) |
| Matriz navegación runtime | `tools/nav/lanzar-nav-harness.ps1` | 21 escenarios STEP_UP/DROP/BREAK/BUILD/túnel/terreno/A*/límites | `build/av/nav-final-20261124-0255` (**NAV_PASS 21/21**) |
| Soak multi-día | `tools/soak/lanzar-soak.ps1 -PsoakHarness=true` | 72.000 ticks (3 días de juego), sin jugador; duplicados/huérfanos/inactividad/comida/muertes | **HEAD final `43afe1e6`:** `soak-final-head-20261124-2200` **`SOAK_PASS`** (0 muertes, 11/11, 0 huérfanos, 0 inactivos); dos semillas con `bcf98f70` también PASS |
| Rendimiento real | `tools/perf/resumir-metricas.ps1` | Agregación literal, `NO_MEDIDO` fuera de medias | `build/av/perf-final/perf-resumen-final.md` |

## 3. Comandos de los gates

```powershell
.\gradlew.bat compileJava compileTestJava --console=plain
.\gradlew.bat test --console=plain                 # policyTest + villagePersistenceTest + POI selftest + nav contract
.\gradlew.bat policyTest --console=plain            # 80 clases registradas
.\gradlew.bat villagePersistenceTest --console=plain
.\gradlew.bat skillCapabilityTest --console=plain
.\gradlew.bat navBaselineTest --console=plain
.\gradlew.bat poiPersistenceSelftest --console=plain
.\gradlew.bat navScenarioContractTest --console=plain
.\gradlew.bat compileJava -Pa2nDiagnostics=true -Pa2nProbeOnly=true --console=plain
python tools\lint_aldea.py --strict
git diff --check
```

Herramientas de evidencia:

```powershell
.\tools\av\diagnose.ps1 -Run c4n-20261124-0250 -ExigirCobertura -FailOnError
.\tools\av\diagnose.ps1 -All
.\tools\av\collect.ps1
.\tools\av\nav-baseline.ps1
```

## 4. Qué NO está cubierto por tests automáticos

- `ServerLevel`/`PoiManager` real en B (lo cubre POI runtime; C4 también abre mundo real).
- Cobertura de `JOB_SITE` 12/12 (el contrato es **11/11 estaciones**; NITWIT no tiene puesto).
- Multientidad/laberintos largos/agua/puertas en navegación; A2 no se reejecutó en esta campaña.
- `GuardHarness` legado (no portado; ver `tools/av/LEEME.md`).
- **Muerte/conversión real de un aldeano** (L1): la semántica del libro está cubierta por el bloque 11 de
  `VillagePersistenceIntegrationTest`, pero el disparador `VillageAgentRegistry.onDeath/onConversion` no se
  ha medido en runtime con una entidad muriendo. C4/POI no matan aldeanos.
- **Soak sin jugador**: `VillageManager.manageNearby` (reposición de aldeanos) no se ejecuta; una baja
  deja la cobertura por debajo de 11/11. El soak **no** demuestra reposición; C4 cubre 12/12/11/11.
- **Soak y hambre**: el run 72k `soak-final-20261124-1120` registró 5 muertes por hambre con comida en
  la despensa (F1 abierto). El arnés reporta `bajas` y `ausentes_fin`; no se declara PASS de
  sostenibilidad alimentaria.
- **L9 cerrada:** experiencia S→C y árbol validado por delta (servidor consume el punto). Ver
  `2026-11-24-L9-SKILL-TREE-VALIDATED.md`.
- **L5/L6**: el arnés NAV no soporta `multientidad_*` (1 entidad por escenario) y el POI no mide
  horas/jugador; el soak cubre **30 aldeanos/3 días** y propiedad de POI sin duplicados. Limitación
  declarada en `2026-11-24-L5-L6-NAV-POI-EVIDENCE.md`.
- **Skills**: cubiertas headless por `SkillCapabilityIntegrationTest` (**380**); corregido el humano
  con 0 maná que se convertía en lobo (`WerewolfManaPolicy`), pero **no** se ha ejecutado un servidor
  dedicado con jugador ni la UI de cliente (`SkillScreen`/HUD). La doble ejecución cliente/servidor de
  `onKeyInput` sigue sin revisar en cliente real. Ver
  `2026-11-24-SKILLS-RUNTIME-WEREWOLF-MANA.md` y `2026-11-24-P1-SKILLS-SERVER-SAFE-TREE-AND-TESTS.md`.

## A2 — Resumable siege A* continuity (09-dic-2026)

| Gate | Check | Estado |
|---|---|---|
| A2-NAV-01 | Reinicios globales contabilizados desde traza original | DONE: 144; 118 cambiaron start |
| A2-NAV-02 | IDX4/IDX8 correlacionados | DONE: IDX4 17 (15 start cambiado); IDX8 1 (6 expansiones) |
| A2-NAV-03 | Sesión global conserva start anclado entre slices | IMPLEMENTED; `compileJava` + suite completa PASS |
| A2-NAV-04 | Sesión local de asedio conserva start anclado entre slices | IMPLEMENTED; `compileJava` + suite completa PASS |
| A2-NAV-05 | Rebase solo a nodo exacto y conserva transición de acción | IMPLEMENTED; 5 assertions PASS en `NavPlannerStateTest` y suite completa PASS |
| A2-NAV-06 | Cambios de terreno cancelan global + local | IMPLEMENTED; suite completa PASS |
| A2-NAV-07 | Instrumentación distingue start/goal/level/fingerprint/mode/limits | IMPLEMENTED; runtime posterior pendiente |
| A2-NAV-08 | Lint strict + diff check | PARCIAL: 12 reglas equivalentes/17 archivos = 0 infracciones; script Python bloqueado por ausencia de `python3`; staged diff whitespace scan = 0 problemas; `git diff --check` exacto no ejecutado |
| A2-NAV-09 | Runtime diagnóstico corto: movimiento físico, continuidad y sin churn | DONE diagnóstico, NO PASS A2: `nav-siege-postpatch-diag-20261209y`, 8/8 spawn, 4/8 entraron al perímetro en t=3600, 7 reinicios globales vs 144 previos. Segundo run `nav-siege-full-20261209z` interrumpido deliberadamente en t=7018 por bloqueos; informe `2026-12-09-A2-DROP-GROUNDING-AND-LOCAL-SEARCH-FORENSICS.md`. |
| A2-NAV-10 | C4 regression | PASS baseline en `nav-siege-postpatch-diag-20261209y`: 4/4 guardias combatieron; 12/12 trabajadores reanudados; 0 bajas; 0 no resueltos; 11 job-site assignments, 0 huérfanas/duplicados. REPEAT pendiente después del nuevo fix de grounding. |
| A2-NAV-11 | Full A2 acceptance 12,000 ticks, criterios originales | PENDING; required for A2 PASS |
| A2-NAV-12 | DROP grounding nudge policy | IMPLEMENTED; 9 assertions PASS en `NAV_PLANNER_STATE_TEST`; `compileJava compileTestJava policyTest` PASS (job `94060d7a-cd99-4745-8f24-678ab1876f95`); runtime pendiente |
| A2-NAV-13 | Local siege search no-progress/budget exhaustion | FIX IMPLEMENTED: pending global search now gets priority over another local 900-expansion retry; 4 policy assertions PASS. `compileJava compileTestJava policyTest` PASS (job `94060d7a-cd99-4745-8f24-678ab1876f95`); runtime validation pending. Ver forensics.

**No declarar A2 PASS** por los gates estáticos ni por los escenarios aislados. La campaña previa `nav-siege-liveness-20261208q` permanece FAIL (5/8 vivos, 1/8 dentro, 20 bloques faltantes). La nueva corrección solo puede cambiar ese estado tras evidencia runtime real. Informes: `2026-12-09-A2-SEARCH-RESTART-ROOT-CAUSE.md`, `2026-12-09-A2-POSTPATCH-DIAGNOSTIC-RUNTIME.md` y `2026-12-09-A2-DROP-GROUNDING-AND-LOCAL-SEARCH-FORENSICS.md`.

