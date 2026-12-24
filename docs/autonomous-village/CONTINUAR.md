> **CONTINUIDAD HISTÓRICA — SUPERSEDIDA (24-dic-2026).** Este checkpoint conserva trazas y decisiones de la etapa anterior de aldeas/asedios y no representa el estado vigente ni el backlog. Consultar [../ESTADO-ACTUAL.md](../ESTADO-ACTUAL.md), [../PENDIENTE.md](../PENDIENTE.md) y [../CONTINUAR.md](../CONTINUAR.md) para el estado y la tarea aprobada actuales.

# CONTINUIDAD OPERATIVA — DevilRpg (15-dic-2026, actualización de persecución a melé)

## Bloque activo: contrato de melé total (parcial)

- Código `b86fc0c4` (segunda iteración) + `06312c2a` en `feature/autonomous-village`; ramas temáticas fusionadas.
- Contrato del usuario: todos los que detectan deben llegar a melé; la bola de fuego para, lanza y reanuda; rodeo en melé.
- Evidencia final: manada forzada 31 detectados → **25/31 en melé** en 90 s (30304 meleeTicks, 3 NAV_FAIL rearmados); **5/6** posiciones del log; daño **1538.97** con objetivo Villager curado (24/30); `FIREBALL_CAST_START=48`, `FIRE=38`, `CANCEL=10`.
- Pruebas: `policyTest -Pa2nDiagnostics=true` PASS (1m40s; `ADVANCE_UNDER_FIRE_POLICY_TEST 43`, `NAV_COMBAT_INTENT_POLICY_TEST 12`); `git diff --check` limpio.
- **Pendiente real:** 6 zombis lejanos en `PLANNING` (waypoint no planificable), incluido #5 `484,59,934` de los seis del log; el fallback directo se probó y se revirtió (13/30). 30/30 NO demostrado; no declarar PASS total. Informe `2026-12-15-LAIR-ZOMBIE-MELEE-PURSUIT-FIX.md`.

- **Pendientes priorizados (verificación documental 15-dic 11:50, HEAD `ceac4daf`):** P1 6 zombis lejanos en `PLANNING` (16–20 bloques; incluye #5 `484,59,934`) → corregir waypoint/planificador y repetir hasta 30/30; P2 fallback directo revertido (13/30), no reintroducir sin corregir; P3 6 posiciones del log 5/6 → validar `lairOnlySix` y cliente real; P4 re-medir daño con código final (FakePlayer no aplica `hurt`; 1538.97 es de Villager curado con memoria 1200); P5 regresión A2/C4 no re-ejecutada (Phase55 cerrada); P6 Qwen sin endpoint.
- **Estado documental:** base verificada antes de esta actualización: `ceac4daf` = `origin`, árbol limpio; verificación 15-dic 11:50.

- **Horda junto al borde/agua (15-dic 12:55):** commit `5807e60b`; adquisición por proximidad ≤8, melé sin LOS 3.0/2.5, `EscapeWaterGoal` cede y aproximación directa en agua. Evidencia natural sin forzar target en el guardado (26 horda): **17/26 en melé**, 7986 meleeTicks; los 9 restantes lejos (4.7–20 bloques) en `PLANNING`/`IDLE`; daño 663.77 con Villager forzado (12/26). **Pendiente:** 9 lejanos, 30/30 no demostrado, validar ataque sin LOS/muros y daño con jugador real; `policyTest` PASS (14+43).
- **Estado documental:** base `18aa5d8b`; esta actualización documental se publica encima; árbol limpio; sin servidores de prueba vivos.
- **Integración a rama principal (15-dic 14:40):** verificada; `origin/HEAD` = `feature/autonomous-village`; **no hay `main`/`master`**. Código `5807e60b` y docs `57816f0e` ya estaban en la principal; esta actualización documental se integró por fast-forward. Rama = origin, árbol limpio. Sin cambios de código. **Pendientes P1–P6:** 9 lejanos; 30/30 no demostrado; validar en cliente; daño con jugador real; A2/C4; Qwen. Estado: `2026-12-15-INTEGRATION-STATUS.md`.
- **Confirmación en cliente real (15-dic 14:37):** `Dev was slain by Aggressive Zombie` 14:37:29; `[XP] Muerte: nivel 36 CONSERVADO`; `playerdata` Pos `-83.11,65,251.56`, Health 20, reaparición. Ataque melé letal confirmado en cliente real; ya no solo lanzan bola de fuego. **Pendiente:** 9 zombis lejanos (4.7–20 bloques) en la sonda de repisa (12:27), 30/30 no demostrado, validar lejanos/regresión A2/C4; Qwen sin endpoint.
---

# CONTINUIDAD OPERATIVA — DevilRpg (15-dic-2026)

## Bloque activo: melee de zombis del mundo en la guarida

- Código `06312c2a` en `feature/autonomous-village` (rama `fix/zombie-melee-pursuit` fusionada).
- Reproducido en copia de `New World (1)`: 30 zombis, target en `490,64,918` (repisa de 3 bloques).
- Resultado final: 3/30 en melee, 563 meleeTicks, objetivo 1000→666.13 (333.87 daño); 39 saltos y 32 ascensos; 6 aislados: 1/6 y objetivo 990.93.
- Arreglos: snap DROP preservado/limpiado y aceptación de celda válida al vencer; rearme táctico del mundo; destino táctico estable; anillo 1.2 validado; ascenso/salto táctico; `NavCombatIntentPolicy.worldDestinationNeedsRefresh` y `NavRecoveryPolicy.hasRearmableTarget` con pruebas.
- `policyTest -Pa2nDiagnostics=true` PASS; `compileJava` PASS; `git diff --check` limpio.
- Pendientes: 2 NAV_FAIL rearmados y 27/30 sin llegar en 45 s; límites de sonda (Villager 1000 HP, copia del mundo, sin cliente, algunos sin LOS); A2/C4 no se reabren; Qwen sin endpoint. Informe `2026-12-15-LAIR-ZOMBIE-MELEE-PURSUIT-FIX.md`.

---

# CONTINUIDAD OPERATIVA — DevilRpg (14-dic-2026)

## Bloque activo: reconciliación runtime Soul Lichen / rescate acuático / retirada

- Base `45de6733`; sin cambios de código de producción.
- Soul Lichen PASS: `soul-lichen-lifecycle-20261214-01` (prepare 14/14, reload 15/15 en segunda JVM).
- Retorno de guardia PASS: `guard-water-return-integrated-20261214b` (21/21 checks, 482 ticks, exit 0).
- Retirada PASS: `retreat-telemetry-lab-20261214` (casos A/B, `RESULT PASS`); recuperación post-retirada ya medida en Phase55 (875 eventos, 5 atacantes, 0 violaciones).
- Informe: `2026-12-14-RUNTIME-RECONCILIATION-LICHEN-WATER-RETREAT.md`. Pendientes restantes: handoff Qwen, límites de cobertura, opcionales; A2/C4 cerrados.
- Qwen local no disponible; sin atribución.

---

# CONTINUIDAD OPERATIVA — DevilRpg (14-dic-2026)

## Bloque activo: medición headless de zombis y fix de build navHarness

- Base `bc87dd15`; fix `2431552b` integrado en `feature/autonomous-village` (fast-forward, publicado, 0/0); rama local `fix/nav-harness-debug-retention` eliminada (ref remota conservada); worktree limpio.
- Fix de build: `compileJava -PnavHarness=true` ya no borra `debug/**`; el build normal sigue limpiando `debug/` (verificado).
- Sonda táctica headless PASS (`tactical-pursuit-runtime-20261214b`): 17/17 zombis movidos (displacement 2.000–8.246, media 5.964; progreso 2.163–7.916), 42 búsquedas globales, 0 fallidas, maxTick 88.596 ms, sin excepciones.
- Sonda servidor dedicado empty-route PASS (`nav-empty-found-route-server-20261214-02`): A/B `routeEmpty=true`, C `routeNodes=5`, sin excepción; `RESULT PASS`.
- Suite completa: BUILD SUCCESSFUL 2m27s, 111 `_TEST: OK`, 0 fallos (`build/nav-harness-fix-full-test.log`).
- Informe: `2026-12-14-HEADLESS-ZOMBIE-WALK-AND-EMPTY-ROUTE.md`.
- Qwen local no disponible; sin atribución.

---

# CONTINUIDAD OPERATIVA — DevilRpg (14-dic-2026)

## Bloque activo: rescate acuático de guardias integrado y validado

- Merge `425b2dcd` de `test/guard-water-rescue-runtime` (12 commits 05–07-dic) sobre `f5d10e16`; `feature/autonomous-village` fast-forward a `a9d32bc5`, publicado en `origin` (0/0); rama de integración y `test/guard-water-rescue-runtime` locales eliminadas tras verificar integración (refs remotas conservadas); worktree limpio.
- Gate focal: `compileJava compileTestJava waterEscapeControllerTest --console=plain -Pa2nDiagnostics=true` → BUILD SUCCESSFUL 55s, `WATER_ESCAPE_CONTROLLER_TEST: OK (154 assertions)`.
- Suite completa: `test -x createMinecraftArtifacts -x processResources --console=plain -Pa2nDiagnostics=true` → BUILD SUCCESSFUL 3m8s, 111 `_TEST: OK`, 0 fallos; logs `build/water-merge-gate/`.
- Runtime de la rama: evidencia `guard-water-return-integrated-20261206s` PASS 21 checks, 584 ticks (`build/water-escape-lab/`); sin runtime nuevo en este cierre.
- Qwen local no disponible; sin atribución.

---

# CONTINUIDAD OPERATIVA — DevilRpg (14-dic-2026)

## Bloque activo: NavPlanner empty-found-route — runtime PASS e integración

- Rama: `fix/nav-planner-empty-found-route`, base `906f0eed`; fix `d731d8fb`; HEAD de runtime `8cc04fb5`; higiene `ab2f3eef` (retiro de `tools/a2n/QwenProbe.java`).
- Runtime aislado **PASS**: `build/navfix-lab`, GameDir desechable, mundo copia `f3fresh` (LevelName=f3fresh), `--quickPlaySingleplayer f3fresh`, `options.txt` de 7 claves, probe `NavFixProbe`; job `pwsh-c53aab3b32474d5c` exit 0; `Starting integrated minecraft server` + `[NAVFIX] RESULT PASS tick=57`; casos A/B `found=true routeNodes=0`, control C `routeNodes=5`; sin excepciones ni java residual.
- Informe: `2026-12-14-NAV-EMPTY-FOUND-ROUTE-RUNTIME.md`.
- Integración completada: `feature/autonomous-village` fast-forward `906f0eed`→`4752ad08`, push OK, refs local/remota idénticas (0/0); rama temática local eliminada tras verificar integración; conservar `build/navfix-lab` como evidencia.
- Qwen local no disponible; sin revisión atribuida.

---

# CONTINUIDAD OPERATIVA — DevilRpg (14-dic-2026)

## Bloque activo: NavPlanner empty-found-route crash

- Rama: `fix/nav-planner-empty-found-route`, base `906f0eed`, commit publicado `d731d8fb`; `origin/fix/nav-planner-empty-found-route` verificado idéntico y worktree limpio al publicar.
- Fix y regresiones: incluidos en `NavPlanner.java` y `NavSearchBaselineTest.java`; informe `2026-12-13-NAV-EMPTY-FOUND-ROUTE-CRASH.md`.
- Gradle 8.8 + JDK 21: `compileJava compileTestJava navBaselineTest policyTest --rerun-tasks` **PASS**, BUILD SUCCESSFUL, 5 tareas ejecutadas; baseline 122 comprobaciones.
- Runtime Minecraft de este fix: NOT RUN YET, no BLOCKED. La ausencia de DISPLAY/Xvfb no demuestra incapacidad de AegisDesk: `build/navlab/run5.log` y `build/zombie-incident/run2.log` documentan `runClient` unattended con servidor integrado, probe y cierre normal.
- Siguiente paso: ejecutar `runClient` mediante el flujo AegisDesk/Gradle ya establecido, usando GameDir desechable y `--quickPlaySingleplayer`; nunca usar `run/saves` ni mundos personales.
- AegisDesk usa Java 25 incluso al pedir Java 21; se ejecutó el JDK 21 existente directamente, sin tocar configuración del proyecto. Qwen local continúa desconectado.

---

# CONTINUIDAD OPERATIVA — DevilRpg (10-dic-2026)

- Fuente de verdad: [NEXT-SESSION.md](NEXT-SESSION.md), primer bloque vigente.
- Rama activa: `fix/nav-planner-resumable-zombies`; A2 y C4 abiertos.
- Última campaña completa: `nav-siege-a2-gates-20261210-01`: 8/8 spawns válidos, 8/8 entradas al perímetro, 8/8 atacantes muertos antes del tick 8400; C4 FAIL por 15/16 supervivientes y 0/4 atacantes retirados.
- Remediación local sin validar: cuatro retiradas finitas y gate de grupo/cooldown coherente. No tocar guardias ni balance defensivo.
- No limpiar `build/`, no ejecutar `gradlew clean`, no tocar mundos de `run/`. No usar Desktop Commander.

---

## CONTRATO HISTÓRICO — ZOMBI DEL MUNDO (02-dic-2026)

- La especificación de 48 bloques que sigue abajo es histórica y quedó supersedida por el contrato de 60 bloques.
- Mantener los resultados históricos sin reescribirlos.

## REGISTRO HISTÓRICO — PENDIENTES DEL 02-dic-2026 (ACTUALIZADOS EN ADDENDUM 03-dic)

Documento: [2026-12-02-PENDIENTES-MINIONS-GUARDIAS-COMBATE.md](2026-12-02-PENDIENTES-MINIONS-GUARDIAS-COMBATE.md).
- Minions: diseño de snapshot NBT por UUID, captura propuesta cada 300 ticks, trabajo escalonado por UUID de jugador y reemplazo atómico; medir 200/300 ticks. No implementado.
- Guardia congelado en «Asaltando la guarida»: investigar `VillagerGuardGoal`, `marchaDe()`, `objectiveIndex` y descanso; hipótesis pendiente de confirmar con trazas.
- Golpe zombi tardío: cooldown explícito de 20 ticks y `attackTicks` no reiniciado al cambiar de objetivo; posible causa, aún sin reproducción runtime.
- Ningún asunto se considera resuelto. Mantener navegación/asedio y reglas de combate; no cambiar cooldowns o rangos sin evidencia.

---

# ZOMBI INMÓVIL Y KIOSCO — CORREGIDOS Y PUBLICADOS (01-dic-2026)

- **Estado:** los dos defectos funcionales están resueltos y verificados en runtime; **sin PASS visual** (cliente no automatizable en este entorno).
- **Informe:** [2026-12-01-ZOMBIE-IMMOBILE-AND-KIOSK-REMOVAL.md](autonomous-village/2026-12-01-ZOMBIE-IMMOBILE-AND-KIOSK-REMOVAL.md) (causa raíz, corrección, pruebas, hashes y límites).
- **Zombi inmóvil — causa raíz:** `PursueTargetGoal` exigía ≤2 bloques para reclamar MOVE en TODOS los contextos; un agresivo del mundo con objetivo a 3–16 bloques solo podía disparar (ningún goal movía y el NavExecutor quedaba IDLE). Corregido con `AdvanceUnderFirePolicy.shouldPursue`: asedio conserva el leash corto (la misión manda) y el zombi del mundo persiguió hasta 24 bloques en aquella versión histórica. La especificación vigente de 48 bloques está arriba.
- **Evidencia zombi:** `ZOMBIE_WORLD` PASS 7/7 (14,0→1,3; bola roja en tick 40; sigue acercándose tras disparar; sin teletransporte) y `RAID_MOVE` PASS 2/2 (69,3→2,5 al núcleo, 8 asaltantes vivos).
- **Kiosco — causa raíz:** el obelisco solo sustituía 24 celdas; la generación y el latido seguían construyendo la plataforma 7×7, postes, tejado y escaleras. Corregido con `VillageKioskLayout` (120 piezas), `desmontarKiosco` conservador/idempotente (solo borra si el bloque es exactamente del kiosco, respeta el obelisco y los bloques ajenos, devuelve la plataforma a pavimento), generación sin kiosco y farol del monumento **de pie** en la plaza.
- **Evidencia kiosco:** `KIOSK_LEGACY` PASS 7/7 (116 retirados, segunda pasada 0, obelisco 24/24, integridad 240, bloque ajeno intacto), `KIOSK_RELOAD` PASS 4/4 (no reaparece) y `KIOSK_NEW` PASS 3/3; unitarias `VillageKioskPlanTest` 10 y `VillageObeliskLayoutTest` 119.
- **Pendiente:** verificación visual con cliente y repetir el asedio completo de derrota (no repetido: geometría/autoridad del núcleo sin cambios y `RAID_MOVE` valida la navegación).

---
# MISIÓN AUTÓNOMA DE CIERRE — RESULTADOS (01-dic-2026)

- **Estado:** pendientes de la misión resueltos hasta donde el entorno permite; **derrota real por combate y retrofit de aldea preexistente ahora tienen RUNTIME_PASS**.
- **Informe:** [2026-12-01-MISSION-AUDIT-AND-RUNTIME-CLOSURE.md](autonomous-village/2026-12-01-MISSION-AUDIT-AND-RUNTIME-CLOSURE.md) (clasificación PASS/FAIL/NOT_RUN/BLOCKED, defectos corregidos, hashes y límites).
- **P1 PASS:** `DEFEAT` — 24 asaltantes reales, navegación 67,3→1,0, primer golpe en el tick 883, integridad 240→0, etapas 1 y 2 con 24/24 celdas, aldea `FALLEN`. `RETROFIT_OLD` 10/10 y `RELOAD_OLD` 6/6 sobre una aldea generada sin núcleo.
- **Defecto corregido:** el retrofit usaba la cota medida (77) en vez del nivel fundacional (78); ahora manda el núcleo persistido y, antes de existir, se prueban nivel fundacional y cota con preflight.
- **P2:** `SPAWN` PASS 8/8 (15–40 s, límite 30, posiciones, sin jugador no avanza); retorno del aldeano PARTIAL (mecanismo probado con 7 aserciones, recorrido no observado); visual **BLOCKED** (el cliente arranca y carga mundo, pero no hay quickPlay/captura automatizada en este entorno).
- **Pruebas:** compilación PASS + 7 aserciones de retorno + 5 de dotación; sin repetir suites históricas.
- **Mundo original:** `New World` intacto (SHA-256 `8A8EA7C5…3895`); desviación declarada: el primer intento de cliente cargó/guardó `New World (1)`.

---
# CÓDIGO LOCAL CERRADO — TODO PUBLICADO (01-dic-2026)

- **Estado:** árbol de trabajo **limpio**; todo el trabajo local pendiente publicado en `origin/feature/autonomous-village`.
- **Informe:** [2026-12-01-LOCAL-CHANGES-CLOSURE.md](autonomous-village/2026-12-01-LOCAL-CHANGES-CLOSURE.md) (grupos, evidencia reutilizada, correcciones, pendientes reales y SHA).
- **Publicado:** N5 Water Escape (`2cc1ebe`), protección de spawn Vex (`7bb2482`), minería world-aware + retorno XZ (`7f87fff`), animación de golpe del guardia (`db5ce2d`), escudos iniciales + intervalo local de zombis (`e498bee`) y este cierre documental.
- **Validación:** no se repitieron campañas ni suites históricas. Solo compilación final (`compileJava compileTestJava compileVillageTestJava`) y la prueba focalizada nueva `VILLAGE_GUARD_LOADOUT_POLICY_TEST: OK (5 assertions)`.
- **Pendiente real:** visual con cliente (brazo/escudo y modelos del núcleo), runtime de excavación larga (retorno XZ) e intervalo de zombis 15–40 s sin evidencia runtime (decisión de balance del propietario).
- **No reimplementar:** `VillageCorePolicy/Runtime`, `VillageObeliskLayout`, `GuardWaterEscapePolicy`, `TerrainRampGeometry`, `SpawnProtectionPolicy`, `MineDepthPolicy`, `GuardSwingAnimPolicy`, `VillageGuardLoadoutPolicy`, `VillageGuardLoadoutPolicyTest` ni sus pruebas.

---
# VILLAGE CORE — COMPLETE (01-dic-2026)

- **Estado:** **VILLAGE CORE COMPLETE**. El núcleo de la aldea es un **obelisco de amatista de 24 celdas** con integridad persistente (240), etapas visibles 0/1/2 y daño de asedio por golpes; **la primera aldea (objetivo 0) sobrevivió a un asedio real de 8 asaltantes durante 3.680 ticks (≈3 min) con sus 4 guardias reales**. Publicado en `origin/feature/autonomous-village` (ver commit y push abajo).
- **Rama / HEAD base:** `feature/autonomous-village` / `da6d91f3ba90b2e864e927a6a23df6f296c48862` (antes de esta campaña); árbol de trabajo con N5 + Vex + Village Core.
- **Publicado (push normal, sin force):** `9fe3e7b` *feat(village): implement persistent amethyst core and siege defense* · `781f885` *test(village): cover core integrity, layout, navigation and persistence* · `b418716` *fix(village): measure obelisk exclusion at the plaza level*. Cierre documental: `b708765` (verificado en remoto); este texto se publica en el marcador de verificación posterior.
- **Informe canónico:** [2026-12-01-VILLAGE-DEFENSE-CAMPAIGN.md](2026-12-01-VILLAGE-DEFENSE-CAMPAIGN.md) — §10 tiene implementación, evidencia con SHA-256 y límites. Contrato de diseño/auditoría: [2026-12-01-VILLAGE-CORE-PHASE1-AUDIT.md](2026-12-01-VILLAGE-CORE-PHASE1-AUDIT.md).
- **Autoridad única de derrota:** solo `VillageSavedData.damageCore` resta integridad y solo él marca `occupied` al llegar a 0; `VillageSiegeCorePolicy.laAldeaCaePorNucleo` es la regla que consumen el asedio clásico, la horda y la reconciliación. La campana **ya no se destruye** (queda de POI, reubicada a `x+2`). `occupied` (conquista por núcleo) y `fallen` (caída por horda) siguen separados y ninguno revive una aldea.
- **Combate:** `AggressiveZombieEntity` navega al núcleo persistido y golpea a ≤5 bloques del centro de la base, con cooldown **por asaltante** de 20 ticks (solo en memoria), sonido de amatista, log `[Siege] asaltante #N GOLPEA nucleo … integridad A->B etapa S` y evento `CORE_HIT`. `VillageCoreRuntime` sincroniza `STAGE` en las 24 celdas solo cuando cambia la etapa.
- **Retrofit:** `VillageGenerator.asegurarElObelisco` pre-valida las 24 celdas y los destinos de campana/farol **antes** de escribir; es idempotente, no reinicia integridad, no revive `FALLEN` y cancela todo si hay un bloque ajeno. Se llama en generación nueva, rama «ya construida», `asegurarKiosco` (latido de paz), `preGenerate` y `prepareRepairs`; `VillageManager.asegurarNucleoParaElAsedio` lo asegura antes de una oleada en aldeas viejas.
- **Protecciones:** el obelisco no entra en el plano del obrero (captura y reparación), no se ruina y no se ofrece en creativo. NBT `Cores` valida tipos de campo y normaliza `Integrity=0 → occupied`.
- **Evidencia runtime** (mundos desechables, `build/water-escape-lab/village-core-20261201-core7a/evidence/`): **RETROFIT PASS 13/13**, **RELOAD PASS 11/11**, **SIEGE SURVIVED 2/2** (240→114, 63 golpes reales, etapa 1 en 24/24 celdas, 8/8 asaltantes muertos, 4 guardias vivas), **REAL_TERMINAL PASS 7/7** (la aldea 0 real ya estaba caída: el retrofit se rechaza y no revive). El guardado original no se tocó: `devilrpg_villages.dat` SHA-256 `8A8EA7C5B68F594239C66A29E32F543F1DA53C7CEA25A7D27BFB7F22E4443895`.
- **Pruebas:** `policyTest` + `villagePersistenceTest` **BUILD SUCCESSFUL**: core policy **40**, obelisco **119**, nav núcleo **6**, persistencia **648**, terreno **31**.
- **NOT_RUN (no confundir con hecho):** caída de una aldea **por combate en vivo** (la aldea resistió; la transición 0 → `occupied` → `FALLEN` sí está probada con la misma llamada de producción), verificación visual con cliente real (modelos/etapas/partículas, brazo/escudo) y aldea real *activa* con obelisco (la del jugador ya estaba caída).
- Siguiente si se retoma: tunear el daño del guardia por arma/atributo y el kit enemigo por índice si se quiere una derrota posible, prueba de caída en vivo con oleada mayor, y cliente real para la capa visual.

---

# CONTINUIDAD — WATER ESCAPE GOAL LIFECYCLE (30-nov-2026)

**Implementación:** `00450e3a42bf3d017260486673f3fe1c3f101ba0` en `feature/autonomous-village`.
**Informe:** `docs/autonomous-village/2026-11-30-WATER-ESCAPE-GOAL-LIFECYCLE-FIX.md`.

Se corrigió el ciclo de vida del escape de agua del guardia. El episodio ya no se reinicia al parar/reiniciar temporalmente `VillagerGuardGoal` ni al ceder a combate/equipamiento/marcha/recuperación de terreno. `WaterEscapeController.pause()` descarta el destino activo pero conserva el presupuesto, cooldown, orillas intentadas y estado terminal. `canContinueToUse()` protege un episodio pendiente en agua frente al límite general de 200 ticks de atasco. La protección termina al salir del agua, agotarse el presupuesto o dejar de ser guardia adulto activo. La navegación sigue siendo exclusivamente Brain/WALK_TARGET vía `VillageManager.caminarHacia`.

**Estado:** implementación publicada; Gradle/tests/lint/runtime NO ejecutados por ChatGPT. Harness debe validar exactamente el SHA indicado y ejecutar el escenario focalizado descrito en el informe. El ahogamiento observado en RUN 5 no queda resuelto ni explicado por esta corrección; medirlo separadamente. Preservar RUN 5 y todos los mundos originales.

---

# CONTINUIDAD — RESCATE DE AGUA COMPARTIDO (27-nov-2026)

**Implementación:** `965e60712b177ddccc01d1ad6e15efc4e556b251` en `feature/autonomous-village`.
**Informe:** `docs/autonomous-village/2026-11-27-SHARED-WATER-ESCAPE-IMPLEMENTATION.md`.

El RUN 013 anterior no se ejecutó y queda sustituido. Se implementó `WaterEscapeController`: núcleo compartido para detección de atasco, búsqueda de orilla, presupuesto finito e impulso. `EscapeWaterGoal` delega búsqueda/impulso/umbrales comunes, conservando el adaptador `NavExecutor` y rotura propia de zombies. `VillagerGuardGoal` usa el mismo controlador pero navega solo mediante `VillageManager.caminarHacia` y Brain WALK_TARGET. La búsqueda de guardias cubre suelo entre -2 y +1 Y relativo a los pies (rellano hasta +2); la búsqueda zombie mantiene -1..0. La orilla del guardia se valida con chunks cargados, pies/cabeza/volumen superior secos, soporte y AABB libre. Sin segundo goal, sin teletransporte y sin edición de terreno en el escape de agua. `GuardTerrainRecovery` queda como fallback exclusivo cuando el controlador de agua no resuelve.

**Estado:** código implementado; compile/tests/policyTest/lint/runtime NO ejecutados por ChatGPT. Harness debe validar el HEAD actual, correr gates estáticos y probar Ximeno en mundo NUEVO desechable, además de regresión focalizada de escape de zombie. Ver informe para los escenarios, logs esperados y preservación de mundos.

---

# CHECKPOINT 27-nov-2026 — DIAGNÓSTICO DE RECHAZO DE COLOCACIÓN (ACTUAL)

> Este checkpoint supersede el handoff de diagnóstico previo. Se conserva íntegro el historial posterior.

- **Rama:** `feature/autonomous-village`
- **Último reporte Harness:** RUN 012, probado en `d643e5d7d5dbfd73218eb31fb81330874e9c2dda`.
- **Resultado RUN 012:** STATIC/COMPILE/TESTS/POLICY_TESTS/STRICT_LINT/DIFF_CHECK PASS; escenario A FAIL.
- **Evidencia confirmada:** Ximeno (`5b42b9cf-8e30-4c9f-ad16-2ad31491a2e5`) activa correctamente la recuperación; `brainMatches=true`, `naturalRouteReachable=false`. El planificador se invoca cuatro veces y rechaza dos ubicaciones de colocación (`invalidPlacements=2)); no coloca bloques ni se mueve. Los mundos originales permanecieron intactos.
- **Cambio de ChatGPT:** `0024196c0811f568a10b01af70bb8f275a90236d` añade diagnóstico por coordenada/estado para cada rechazo de colocación en `GuardTerrainRecovery`. Se registra place, dirección, rise/step, razón (`PROTECTED_POSITION`, `BLOCK_ENTITY`, `PLACEMENT_COLLISION`, `UNSUPPORTED_FLUID`, etc.), estado/fluido de place, head y upperBody, y colisión corporal.
- **Importante:** el cambio es estrictamente diagnóstico. Mantiene exactamente las reglas de aceptación/rechazo; no relaja protección, soporte, espacio corporal, fluidos, presupuesto ni navegación. No se ha identificado todavía la causa física de los dos rechazos.
- **A2/C4:** sin cambios.
- **Validación del nuevo commit:** pendiente. ChatGPT no ejecutó Gradle, tests, lint ni runtime.
- **Siguiente acción única:** Harness sincroniza de forma segura el HEAD remoto actual, verifica que contiene `0024196c0811f568a10b01af70bb8f275a90236d`, ejecuta compile/tests/policyTest, lint estricto y diff-check; solo si todo pasa, repite únicamente escenario A en una copia NUEVA y desechable del mundo. Capturar todas las líneas `[GuardTerrain] placement rejected` y el resumen del plan. No ejecutar B–F, Save/Reload ni negativos en esta ronda.
- **Informe:** `docs/autonomous-village/2026-11-27-GUARD-PLACEMENT-REJECTION-DIAGNOSTICS.md`.
- Preservar el mundo original, RUN 012 y todas las copias/logs anteriores. Harness no modifica producción/tests/docs, no crea commits ni hace push. Sin teletransporte ni manipulación de posición/Brain/tags.

---


# CHECKPOINT 27-nov-2026 — CORRECCIÓN DE DESTINO INVÁLIDO DE GUARDIAS

- **HEAD de implementación:** `73016ae093de18d1d9744d9bd8164ef35189ec2d` (dos commits productivos encima de `c6709eb5b2f864b1126b2e9deb5f2f346edcabfc)).
- **Informe:** `docs/autonomous-village/2026-11-27-GUARD-POST-FALLBACK-FIX.md`.
- **Evidencia causal:** Harness Run 008 confirmó que `puestoLibre()` caía al fallback `villager.blockPosition()` mientras Ximeno estaba en agua; el destino quedaba a 0.633 (< `REACH=3.0`), el goal paraba y `stuckTicks=0`. No había candidato cardinal seco, soportado y alcanzable.
- **Corrección publicada:** `sePuedeEstar()` rechaza fluidos en pies/cabeza; `puestoLibre()` devuelve `null` si no hay puesto seguro en vez de fingir llegada a la posición actual. Los métodos que propagan esa posibilidad son nullable. Si el puesto del corral no existe, se omite ese turno y se prueba la ronda normal.
- **No se modificaron:** `REACH`, navegación, soporte físico requerido, protección ni umbrales de `GuardTerrainRecovery`.
- **Validación:** ChatGPT revisó los diffs y los puntos de propagación null. Compile/tests/lint/runtime **NOT RUN**. No declarar PASS.
- **Siguiente acción única:** Harness debe sincronizar sin operaciones destructivas, validar exactamente `73016ae093de18d1d9744d9bd8164ef35189ec2d`, ejecutar compile/tests/policyTest/lint/diff-check y, si el gate estático pasa, probar el escenario automatizado en una copia NUEVA del mundo. Ver handoff y escenarios detallados en el informe.
- Preservar Run 008, copias previas y mundo original. Harness no modifica producción. Sin teletransporte, sin forzar recuperación y sin debilitar criterios.

---

# NUEVA TAREA — RECUPERACIÓN DE TERRENO DE GUARDIAS (27-nov-2026)

- Código final: `cd532f1d630f26c81e6acbcde91112390e157eb1` (7 commits desde el HEAD base inspeccionado).
- Informe: `docs/autonomous-village/2026-11-27-GUARD-TERRAIN-RECOVERY.md`.
- Estado: implementado en `GuardTerrainRecovery` + integración en `VillagerGuardGoal`; compilación, pruebas, lint y runtime aún NO ejecutados.
- Activación tras 60 ticks, solo después de descartar ruta natural alcanzable; rampa soportada de hasta 2 bloques; prioridad de combate/equipamiento/marcha conservada.
- Próximo responsable: Harness. Validar el SHA exacto, primero gate estático y luego escenario runtime de guardia en depresión de agua de dos bloques; documentar coordenadas, cambios de bloques, Brain WALK_TARGET y trazas `[GuardTerrain]`.
- No alterar A2/C4 ni sus criterios. No declarar aceptación sin evidencia runtime.

---

# AUDITORÍA DE CONSOLIDACIÓN — A2 Y C4 ACEPTADOS; SIGUIENTE ETAPA PENDIENTE DE DECISIÓN (2026-11-23)

- **Informe:** `docs/autonomous-village/2026-11-23-AUTONOMOUS-VILLAGE-CONSOLIDATION-AUDIT.md` (auditoría completa: Git, ramas, NeoForge, navegación §K/§L, persistencia, reconciliación, muro, Full12K, contrato de finalización y hoja de ruta).
- **A2:** CLOSED — ACCEPTED (3 corridas, 8/8 estricto, C4 integrado PASS).
- **C4 standalone / Save-ReLoad:** PASS — ACCEPTED (3 campañas consecutivas; 12/12, 0 duplicados, 0 pérdidas).
- **Git:** `feature/autonomous-village` en `d27bd6c7`, **33 commits por delante** de origin, merge-base `fea54ef7`, árbol limpio salvo untracked preservados.
- **NeoForge:** AV ya es NeoForge 1.21.1 (moddev 2.0.146 / 21.1.249). `migration-neoforge-1.21.1` comparte base `c2fb3699` y aporta **6 commits exclusivos de A1** (guardias de fundación) **no portados** a AV. Decisión de integración pendiente del dueño; recomendación: AV autoritativa + port selectivo revisado.
- **Defectos abiertos demostrados:** ninguno. Quedan limitaciones conocidas, deuda técnica (ruta vanilla de POI, cobertura de tests de persistencia, §L) y una decisión de ramas (§K.1).
- **Full12K:** sin definición independiente; equivale a las corridas de 12000 ticks ya aceptadas.
- **Muro (`5ad02088`):** se conserva; cumple banda 60,5–65, cadencia y alcance, sin tocar protección/lease/soporte/AABB/headroom.
- **Siguiente:** el dueño debe decidir (1) estrategia de ramas, (2) si A1 se porta a AV, (3) aprobar el contrato de finalización. No se inicia implementación hasta esa decisión.

# A2 CERRADO FORMALMENTE — CLOSED / ACCEPTED (2026-11-22)

**Veredicto:** A2 (Zombie Siege) queda **CLOSED — ACCEPTED**. Informe de cierre:
`docs/autonomous-village/2026-11-22-A2-FINAL-ACCEPTANCE-AND-CLOSURE.md`.
Build aceptada: `5ad020882a184e8e6e95d1398175fb598b600754`. HEAD al cerrar: `dce7d504aa153c15f95bfe196da7232f0f6cb844`.

**Criterio:** 8/8 estricto DENTRO-PARED (distancia ≤62) en dos corridas consecutivas con C4 integrado PASS,
ventana oficial 12000 ticks (todas las entradas antes de t=8668), semilla 12345, mundos nuevos.

**Corridas aceptadas (tres consecutivas):**

| RUN_ID | Veredicto | Estricto | Fase B |
|---|---|---|---|
| `a2n-20261122-054142` | C4_PASS | 8/8 | 8/8, entraronPerimetroEver=8 |
| `a2n-20261122-094529` | C4_PASS | 8/8 | 8/8, entraronPerimetroEver=8 |
| `a2n-20261122-100646` | C4_PASS | 8/8 | 8/8, entraronPerimetroEver=8 |

**Corrida NO contabilizada:** `a2n-20261122-055413` (8/8 entradas, sin `fin.txt`, interrumpida antes del C4).

**Pendiente inmediato (documentado, no ejecutado):** revisar la exención estrecha del presupuesto del muro
(`5ad02088`); C4 standalone/save-reload; reconciliar diagnósticos históricos BUILD/BREAK/DROP; definir si
existe una campaña «Full12K» distinta de las corridas de 12000 ticks. Detalle completo en el informe §10.

**Restricciones de este cierre:** sin cambios de código ni tests, sin Gradle, sin runtime, sin tocar mundos.
El historial de fallos y diagnósticos se conserva íntegro.

# CURRENT CHECKPOINT — BUILD provenance fix + BREAK diagnostic isolation (2026-11-21)

**Branch:** feature/autonomous-village
**Source baseline audited:** 54e3c9a8b11e2b6125a589ee64795db5a98c62fb
**Implementation report:** docs/autonomous-village/2026-11-21-A2-BUILD-PROVENANCE-BREAK-DIAGNOSTICS-IMPLEMENTATION.md
**Post-extract decision record:** docs/autonomous-village/2026-11-21-A2-POST-EXTRACT-DECISION-RECORD.md
**Latest source commit:** fdefafaa65cf1d7825c62280c11ef25fddfbec99
**Latest documentation commit:** 32cb89b137335c520c6b8c05c01c8eb0b86f8b43

- BUILD: added NavBuildObjectivePolicy. A BUILD waypoint now requires non-null actionPos and exact feetCell == placementCell.above(). NavExecutor retains that actionPos in a dedicated field across INC_STEP and rechecks it before allowing an unsupported local objective. Added LOCAL_OBJECTIVE_SELECTED and BUILD rejection diagnostics.
- BUILD regression: NavBuildObjectivePolicyTest, 8 assertions, registered in policyTest. Authored; NOT RUN by ChatGPT.
- BREAK: diagnostic caps are now 128 per live Mob (WeakHashMap), rather than global. BREAK_STAND_CANDIDATE and BREAK_LOS_DIAG now include UUID and caller. No LOS/reach/candidate/route behavior changed.
- DROP: no behavior patch. IDX6 no_progress is based on horizontal distance while full AABB remains supported; do not weaken support-release or landing. Further deterministic collision fixture needed.
- Death: extraction error corrected. IDX1 died from minecraft:mob_attack; direct/causing UUID cc4b9c97-d8f3-40e3-aee1-cf233feab912. A prior minecraft:fall hit also occurred. Killer name/entity mapping still pending. Telemetry source unchanged.
- No runtime, Gradle, tests, lint, Minecraft, or world operations were performed by ChatGPT. Static validation is pending Harness.

**Harness next:** STATIC ONLY. Safe fast-forward to branch tip; preserve all local/untracked work, partials, backups, logs, artifacts and protected worlds; stop on divergence/overwrite risk. Verify exact blobs. Run diagnostic compileJava, Gradle test + policyTest, strict lint_aldea.py, and git diff --check. Confirm NAV_BUILD_OBJECTIVE_POLICY_TEST (8 assertions) executed. Audit BUILD provenance and BREAK per-entity diagnostic fields/caps. Harness must not modify production/tests.

**No runtime authorization:** no Minecraft, A2 Run2, retry, C4 standalone, or Full12K. Previous one-run authorization is consumed. Full12K remains gated behind five consecutive 8/8 strict A2 runs.

**A2 OPEN.**
---

# HISTORICAL — 2026-11-20 D3 single-block ascent and BUILD feet/action implementation

**Branch:** `feature/autonomous-village`
**Source implementation commit:** `c520198c0b89e5da0d6f2e760b22e8d43fcec7d7`
**Detailed report:** `docs/autonomous-village/2026-11-20-D3-SINGLE-BLOCK-BUILD-IMPLEMENTATION.md`
**Session index:** `docs/autonomous-village/NEXT-SESSION.md`

- Ordinary ascent is capped at +1; +2/+3 cannot be emitted as ordinary transitions. `JUMP_UP` remains compatibility-only and fails closed; the old 0.62 actuator and private jump methods were removed.
- BUILD graph successor and route `pos` are the resulting feet cell; `actionPos` is the placement cell below.
- Every BUILD edge passes the unchanged placement safety preconditions plus a +1 ascent / existing safe-drop envelope.
- Executor leases the exact actionPos, places and verifies once, then moves to feet pos. Cursor advances only after exact grounded occupancy, support, valid feet and real-AABB fit.
- Added and registered `NAV_VERTICAL_BUILD_POLICY_TEST` (32 assertions); updated affected planner, route-node, climb and DROP recovery tests.
- Tests are authored, **NOT RUN by ChatGPT**. Harness STATIC ONLY is next. No runtime authorization; no Minecraft/world changes.
- A2 OPEN; C4 not revalidated.

**Harness next:** preserve all local/untracked artifacts and worlds; safe fast-forward only. Sync the current branch tip, verify all production/test blob SHAs in the D3 report (including test-only follow-up `63276177583dd3f43f93a06700e4b3e52a6e3be6`), then run compileJava, test/policyTest, strict lint and diff-check; audit all D3 invariants and test counts. Harness must not modify production. Stop after static checks. No Minecraft, runServer, A2, C4, Run2 or Full12K.

---

# HISTORICAL — 2026-11-19 traversal lease bypass correction (STATIC PENDING)

**Branch:** `feature/autonomous-village`
**Base HEAD:** `4727d86a03c8d6100c489145712f06a8c1890ec7`
**Source implementation HEAD:** `9f00cb5ecec462df91f9905072988db90bec08b2`
**Implementation report:** `docs/autonomous-village/2026-11-19-TRAVERSAL-LEASE-BYPASS-FIX.md`
**Current session index:** `docs/autonomous-village/NEXT-SESSION.md`

## Correction

Harness's prior static gate passed but behavioral audit found that normal BREAK and DROP-obstruction BREAK bypassed the lease. Both paths are corrected:

- Normal BREAK calls `invokeTerrainAction(BREAK, target, objective)`.
- Recovery BREAK/BRIDGE also calls the same gateway.
- The gateway rejects a missing callback, acquires `tryAcquireTraversalAction(transition,target)`, and invokes the callback only through `TraversalActionDispatchPolicy.dispatch`.
- The only direct `recoveryAction.run(` call in NavExecutor is inside this gateway.
- DROP-obstruction BREAK was removed. A rejected DROP keeps the existing landing/edge exclusions; the planner must route around it or emit an explicit BREAK transition.

New files:
- `src/main/java/com/chipoodle/devilrpg/entity/nav/TraversalActionDispatchPolicy.java`
- `src/test/java/com/chipoodle/devilrpg/entity/nav/TraversalActionDispatchPolicyTest.java`

New test: `TRAVERSAL_ACTION_DISPATCH_POLICY_TEST` — 6 assertions, authored but NOT RUN. Existing `TRAVERSAL_ACTION_LEASE_POLICY_TEST` remains 13 assertions. Test registered in `policyTest`.

## Commits

- `c2a363448d9d91d8919ad42c8268dc8715ca2f71` — route normal BREAK and recovery through shared lease gateway; remove DROP fallback.
- `5cd6428d7ecce82262fcce81f2ec5da2c9df4fb7` — dispatch gate.
- `a0b2c3cce35efdb06b97765c306a6960411360c1` — integration-seam policy test.
- `4ccc694077ad9315a1d13eeb04c5ff6623209c68` — register test.
- `9f00cb5ecec462df91f9905072988db90bec08b2` — assert denied same-tick callback remains closed.

## Validation / restrictions

ChatGPT did not execute compile, tests, lint, diff-check or runtime. Harness must validate exact source implementation SHA `9f00cb5ecec462df91f9905072988db90bec08b2` with the static gate only. Verify source blobs and all test counts. Harness must not modify production.

**No runtime authorization:** do not launch Minecraft, runServer, wrapper, A2, C4, Run2 or Full12K. Preserve local/untracked work, backups, logs, partial files, fixtures and worlds. Stop after static validation.

A2 remains OPEN; C4 not revalidated.

---

# HISTORICAL — 2026-11-19 A2 Phase55 obsolete NavFeature dependency removed (STATIC PENDING)

**Branch:** `feature/autonomous-village`
**Source implementation commit:** `a029e4eb790109df94acb1e07f8cac52f8b88ff8`
**Implementation report:** `docs/autonomous-village/2026-11-19-A2-PHASE55-REMOVE-OBSOLETE-NAVFEATURE-HARNESS-DEPENDENCY.md`
**Previous Harness result:** `phase55-routing-static-20261119-1400` — FAIL at compile due obsolete `NavFeature` references.

The migration record `2026-11-15-NAVEXECUTOR-SINGLE-AUTHORITY-MIGRATION.md` proves `NavFeature` and the
`-Ddevilrpg.nav.custom=true` fallback flag were deliberately deleted. Current production source confirms
`AggressiveZombieEntity` constructs `NavExecutor` and ticks it every server-side `aiStep`. Do not recreate
the deleted flag/class.

ChatGPT removed the obsolete compile-time references from the canonical harness only:
- Raid setup reports `navCustomEfectivo=true modo=NavExecutor-single-authority featureFlag=eliminado`.
- Trace header reports `navCustom=NavExecutor-single-authority`.
- No production Java source, navigation behavior, budgets, policy, fixture, world or criteria changed.
- Gradle routing and wrapper remain unchanged.
- ChatGPT has not executed compile/test/lint.

## Next — Harness STATIC ONLY

Fast-forward-only sync to the current remote tip containing source commit
`a029e4eb790109df94acb1e07f8cac52f8b88ff8`. Preserve local/untracked files, backups and worlds; stop on
divergence or overwrite risk.

Verify:
- canonical source blob `914d26da4f9a553f43936812ddc303ed56a24243`;
- no compile-time `NavFeature` / `customNavigation()` references in canonical source;
- legacy harness blob `28ea2fb8ce970326c1157046dcb59e3d1cc5892d`;
- NavPlanner blob `5666e42693fe2e90dff1d2ac1004b59b9b62d7cd`;
- Gradle routing and wrapper unchanged.

Run:
```powershell
.\gradlew.bat compileJava --info -Pa2nDiagnostics=true -Pa2nPopulationQueryHarness=true -Pa2nTraceNav=true -Pa2nTraceGlobalSearch=true
.\gradlew.bat test --info -Pa2nDiagnostics=true -Pa2nPopulationQueryHarness=true -Pa2nTraceNav=true -Pa2nTraceGlobalSearch=true
python tools\lint_aldea.py --strict
git diff --check
```

Record exact SHA, commands, exit codes, tests/assertions, logs, compile source selection and worktree/untracked
preservation. Harness must not modify production source.

**STATIC ONLY:** no Minecraft, wrapper, runServer, A2, C4, Run2 or Full12K. Runtime authorization is consumed.
Stop after static validation regardless of result. A2 remains OPEN.

---

# CURRENT CHECKPOINT — 2026-11-19 A2 Phase55 fixture population forensics

**Branch:** `feature/autonomous-village`  
**Run:** `a2n-20261119-031255` — BLOCKED before attacker spawn  
**Production SHA:** `11ff43cd338d7a6222a146a2ed642a5546fb2910` (unchanged)  
**Harness documentation HEAD at blocked report:** `0181bd4e42dfb8f9f70136c1bca4986a42fdbb4d`  
**Source-forensics report:** `docs/autonomous-village/2026-11-19-A2-PHASE55-POPULATION-FORENSICS.md`

## Verified runtime facts

- Chunk loader: 289/289 READY in 1 tick.
- Fixture population gate: 14 villagers, 4 founders/guards, 10 professionals vs 12 expected; roster lacks SHEPHERD and MASON.
- Zero attackers spawned; no A2 result, no A* progression, no IDX5/IDX3 evidence, no watchdog.
- Static baseline remains PASS on production SHA `11ff43cd`: compile, Gradle tests, 54 `NAV_PLANNER_STATE_TEST` assertions, strict lint and diff-check.
- The one authorized A2 Run1 is consumed. No retry, Run2, standalone C4 or Full12K.

## Source-review correction

The four `NONE` professions described in the Harness report are **expected founder guards**, not four missing worker professions: `spawnGuardiasFundadores` creates four founders with null profession, and the gate classifies guards before professionals.

The actual mismatch is 4 founders + 10 professionals rather than 4 founders + 12 professionals. The missing roster entries map to worker slot 5 SHEPHERD (offset +47,0,0) and slot 11 MASON (offset +33,0,-22). This does not yet establish whether either worker failed to spawn, died/was removed, changed profession during maintenance, or fell outside the final query.

Source observability gap: `spawnVillagers` attempts all 12 slots, but `spawnOneVillager` returns void; `spawnVillagerAt` can return null on entity creation/insertion failure without a slot-specific failure log. `huecoLibre` also falls back to its original position if no clear two-block position is found. The report contains only the final population snapshot, not a before/after UUID/slot diff.

## Next action — Harness, read-only only

Inspect existing artifacts for `a2n-20261119-031255` only, following the detailed checklist in `2026-11-19-A2-PHASE55-POPULATION-FORENSICS.md`:

- Extract spawn, warning, death/suffocation/removal, profession-reset and maintenance logs.
- Determine whether SHEPHERD/MASON spawned and whether their entities later died/disappeared.
- If the existing disposable world is available and safe, inspect entity NBT read-only; do not load-and-save or mutate it.
- Return a per-slot table for all 12 worker slots, UUIDs, positions, profession/XP/age/health and terminal evidence; list the four expected founders separately.
- Mark missing evidence UNKNOWN. Do not infer a cause from the final roster alone.

**No Minecraft launch or runtime. No world edits. No production edits by Harness.** ChatGPT will implement any required production correction after the read-only evidence.

A2 remains OPEN. Phase55 runtime behavior remains unmeasured.


**Production SHA:** `656ce7d0f6182fd15e0b1bbb0bd6684c180bd0e6`.
**Validation report:** `docs/autonomous-village/2026-11-18-A2-PHASE53-VALIDATION.md`.
**Documentation HEAD:** `ecaa4b28ddf991b409db2666dc3c896db7921d2d`.

Static checks all PASSed on the exact production SHA. The sole authorized A2 Run1,
`a2n-20261118-233308`, BLOCKED before attacker spawn: the server watchdog detected a 60.04-second
tick while `A2NavHarness.prepararRaidFixture` called `ServerLevel.setChunkForced` for the 17×17
chunk region. No A2 result, no C4, and no IDX5 route-preservation evidence exist. This is a fixture
setup failure, not a Phase53 navigation PASS or FAIL.

**Next:** fixture-only forensic work. Inspect chunk-force semantics, region size, generation/load
behavior and existing disposable/pre-generated world options. Any proposed Harness-side fixture
change must preserve production behavior, world safety and acceptance criteria; use bounded,
observable setup with a clear timeout and explicit failure rather than blocking a server tick.
Do not modify `NavExecutor`, navigation budgets or Phase41/44/46. Once fixture setup is safe,
request authorization before exactly one A2 Run1 on `656ce7d0...`.

A2 OPEN. No Run2/Full12K until five consecutive 8/8 strict `DENTRO-PARED` runs. Anchor runtime
still requires natural physical stair placement and traversal.

---

# CURRENT CHECKPOINT — 2026-11-18 A2 Phase 53 (PENDING HARNESS)

**Production SHA:** `656ce7d0f6182fd15e0b1bbb0bd6684c180bd0e6`.
**Parent:** `ea21466a0cc7cc2671f5439cd5ff7bbaeecd6d9e`.
**Report:** `docs/autonomous-village/2026-11-18-A2-PHASE53-CADENCE-ROUTE-PRESERVATION.md`.

- Phase52 established that IDX5's t2 `CADENCE_WAIT` early return discarded a valid global DROP waypoint; Phase50 had preserved movement and issued `MOVE_COMMAND` at t3.
- Phase53 preserves directly reachable mission waypoints and already validated global route waypoints while deferring only stair construction. Emits `A2_STAIR_CADENCE_ROUTE_PRESERVED`.
- Production change limited to `NavExecutor.java`; no tests or execution run by ChatGPT. Exact SHA is pending Harness validation.
- Harness: safe fast-forward only, preserve local/untracked/worlds; static tests/lint/diff/diagnostics compile first; if PASS, A2 Run1 only, headless.
- Verify IDX5 preserved-route trace then valid MOVE_COMMAND; cooldown counters unchanged; no fabricated placement. Report first divergence and exact evidence.
- IDX3 candidate field all-solid (2,340 rejects; 0 placement) remains separate. Anchor traversal not runtime validated.
- A2 OPEN at 2/8 strict. No Run2/Full12K until five consecutive 8/8 strict. Phase41/44/46, budgets, and physical predicates remain frozen.

---

# HISTORICAL CHECKPOINT — 2026-11-18 A2 Phase 51 (PENDING HARNESS)

**Production implementation SHA:** `ea21466a0cc7cc2671f5439cd5ff7bbaeecd6d9e`.
**Implementation report:** `docs/autonomous-village/2026-11-18-A2-PHASE51-STAIR-WIRING-FIX.md`.
**Previous validation:** Phase50 `a2n-20261118-212254` — FAIL, 3/8 strict, C4 PASS [1,0,0].

- Phase51 wires `NavStairAnchorPolicy.refresh(previous, supportBelow, hasTraversedStair)` into
  `AggressiveZombieEntity`; post-traversal candidates are defensively required to be strictly below
  the traversed anchor.
- The builder now returns `CADENCE_WAIT` only when it actually decrements the cooldown. All three
  executor call paths preserve that result; `A2_LOCAL_STAIR_WAIT` is emitted and local step/failure
  counters are not consumed. Plan-level waits defer the next attempt by two ticks.
- Other budget-fallback outcomes retain their prior behavior; only `CADENCE_WAIT` updates the
  executor wait state.
- `NavStairAnchorPolicyTest` (8 assertions) and `StairBuildResultTest` (6 assertions) are now
  registered in the normal `policyTest` gate; `gradlew test` depends on that gate.
- **PENDING HARNESS:** validate exact SHA above. Static checks first; if all pass, A2 Run1 only.
  Preserve local/untracked work and worlds; Harness must not modify production.
- Phase41/44/46 and all budgets/safety predicates remain unchanged.
- A2 remains OPEN at 3/8 strict; C4 last PASS [1,0,0]. IDX4 horizontal-zero remains
  INSUFFICIENT_EVIDENCE. No Run2/Full12K until five consecutive 8/8 strict runs.

---

# HISTORICAL CHECKPOINT — 2026-11-18 A2 Phase 46 (PENDING HARNESS)

- Production baseline: `61b39793b5e5fd6f747e9040c888ba32662efb2d`; zero-horizontal-distance DROP edge-step admission and four policy assertions added.
- Report: `docs/autonomous-village/2026-11-18-A2-PHASE46-VERTICAL-ONLY-DROP-FIX.md`.
- Expected `NAV_DROP_EDGE_STEP_POLICY_TEST: OK (16 assertions)`; static/runtime not yet validated.
- A2 OPEN, last result 3/8 strict; C4 last PASS [2,0,0].
- Next: static checks first; then A2 Run1 only, with `-Ddevilrpg.a2n.traceStair=true` to diagnose IDX3 builder
  lifecycle and verify IDX4 support-clear → natural descent → physical landing.
- No budget increases, no weakened predicates, no Run2/Full12K until five consecutive 8/8 strict. Harness does not modify production.
---
# CURRENT CHECKPOINT — 2026-11-17 ranked AABB DROP source selection (PENDING HARNESS)

**Production code checkpoint:** `a795c33d03678e2a12d066645e5dbc927d7f3efb`.
**Detailed report:** `2026-11-17-A2-GROUNDED-SOURCE-SELECTION-PHASE26.md`.

- Phase 25 tested `011373d0b3423b188611867d7f4751ab2ac88c66`: static PASS, A2 Run 1 FAIL 3/8 perimeter and 3/8 strict; C4 PASS `[1,0,0]`. No Run 2/Full 12K.
- Phase 25 emitted 77 `DROP_TAKEOFF_UNSUPPORTED_SOURCE_RECOVERY`, zero source snap/replan; IDX4 UUID `03df487a-ff61-482c-9407-ed5cdd0d1b5d` failed at `567,122,534` with grounded=true, feetValid=false, support=false, realAabbFits=true.
- Root cause in the resolver contract: `uniqueAdjacentCandidate` considered only four cardinal cells at the same Y and returned null when more than one candidate was physically valid. It could also miss a valid diagonal overlap. Thus a set of safe alternatives was treated as a dead-end.
- New `NavSourceCellPolicy.bestAdjacentCandidate` evaluates all eight same-Y neighbors with positive real-AABB horizontal overlap. The caller still requires `esPieValido` (including protection, feet/head clearance and solid support), explicit support, and `fitsAtCellCenter` for the translated real AABB.
- Deterministic ranking: greatest actual horizontal overlap area, then nearest candidate center to the mob's current X/Z, then lexicographic X/Z tie-break. No candidate is accepted on proximity alone. The executor uses this selector in both grounded source recovery paths and retains horizontal MoveControl snap plus physical occupancy verification before replanning.
- Source-cell policy tests expected: 14 assertions (previous 10 + 4 covering multi-candidate deterministic selection, overlap ranking, diagonal-only candidate, and no-safe-candidate rejection). DROP take-off policy remains 51 assertions.
- **PENDING HARNESS:** safely sync the live branch HEAD (resolve it from Git; the handoff documentation will be a descendant of this code checkpoint), preserve local/untracked files and worlds. Run Gradle tests, strict lint, diff-check, and diagnostics compile. Confirm source-cell policy 14 and DROP take-off 51 assertions.
- If static validation passes, execute A2 Run 1 only. Inspect candidate selection and snap/replan for IDX4 and the former blocked attackers. Confirm selected source has support, valid feet, protection clearance and centered real-AABB fit; confirm actual physical snap before route planning.
- If no candidate is selected, capture each of the eight neighbors' overlap, chunk-loaded, protected, feet-valid, support and translated-AABB-fit predicates. Do not widen search vertically, invent a source, or weaken safety predicates without a separate evidence-backed design.
- No Run 2 unless Run 1 is 8/8 strict. No Full 12K until five consecutive 8/8 strict runs. No budget increases or relaxed support, collision, protection, headroom or landing criteria.
- A2 remains OPEN. C4 last PASS [1,0,0], save/reload OPEN. IDX7/IDX8 remain independent. Original worlds and local artifacts protected. Harness must not modify production.
- ChatGPT has not executed Gradle tests, lint, diagnostics compile, or Minecraft runtime.

---

# CURRENT CHECKPOINT — 2026-11-17 grounded invalid DROP source recovery (PENDING HARNESS)

**Code checkpoint:** `e80f99d5acd4bf987524d4ab5d5a79ad5392fdd6` (the handoff documentation is committed afterward; always sync the live branch HEAD).
**Production code checkpoint:** `e80f99d5acd4bf987524d4ab5d5a79ad5392fdd6`.
**Detailed report:** `2026-11-17-A2-GROUNDED-INVALID-DROP-SOURCE-RECOVERY-FIX.md`.

- Phase 24 tested `37c0aa702b44d94c6d5db506d023ec65d1b8`: A2 FAIL 1/8 perimeter and 1/8 strict; 2,102 unsupported-source WAIT events. The dominant state was grounded with invalid feet/support but a fitting real AABB.
- Root cause: grounded-invalid source bypassed the existing AABB source resolver and fell into the airborne WAIT branch. It now snaps only to a unique cardinal same-Y supported cell overlapped by the real AABB, using horizontal MoveControl, then replans from the physically verified source.
- If no unique source exists or the snap cannot be physically completed within 80 ticks, the executor emits an explicit failure and fails closed; no infinite wait loop.
- A missing `plannedFrom` can no longer bypass DROP origin admission: the live cell is accepted only if grounded, valid, supported and real-AABB fitting; otherwise source recovery/wait occurs.
- `DROP_START` now logs originPlan and physical source predicates for IDX4 forensic diagnosis.
- Policy test expected count is now 51 assertions (47 + 4). Tests authored, **not executed by ChatGPT**.
- **PENDING HARNESS:** sync exact HEAD above; run Gradle tests, strict lint, diff-check and diagnostics compile first. Confirm 51 assertions. If static PASS, A2 Run 1 only.
- Capture source recovery/snap/replan events for the seven blocked entrants and new DROP_START origin fields plus landing/cursor events for IDX4 UUID `bbadffa7-09c6-49fa-8adf-c1cd118e30f5`.
- No Run 2 unless Run 1 is 8/8 strict. No Full 12K until five consecutive 8/8 strict runs. No budget increases or relaxed geometry/support/protection/landing criteria.
- A2 remains OPEN. C4 last PASS [1,0,0], save/reload OPEN. IDX7/IDX8 remain independent. Original worlds/artifacts protected. Harness must not modify production.
- ChatGPT has not run tests, lint, diagnostics compile, or Minecraft runtime.

---

# CONTINUAR — checkpoint IDX4 Phase 23

La última fase añade instrumentación forense de solo observación para dos fallos independientes:
- `DROP_TAKEOFF_EXACT_EDGE_DIAG`: registra por qué se rechaza la arista cardinal hacia el take-off exacto.
- `DROP_LANDING_PROGRESS` y `DROP_CURSOR_ADVANCE`: separan progreso físico del landing y avance real del cursor.

Commits: `81890f7e80f2281481b479968d149437f59e9346` y `f43249eabda633569277ee73fa64835273a558e8`.
Informe: `2026-11-17-IDX4-PHASE23-FORENSIC-INSTRUMENTATION.md`.

Harness debe validar el HEAD exacto con tests, lint estricto, diff check y compile de diagnósticos; solo después ejecutar A2 Run 1. A2 sigue OPEN. No Run 2 sin 8/8 estricto y no 12k sin cinco 8/8 consecutivos.

---

# CURRENT CHECKPOINT — 2026-11-17 IDX4 AABB source recovery

**This section supersedes older "Immediate work" statements below.** Historical entries remain unchanged.

- Forensic root cause confirmed in `2026-11-17-IDX4-GROUNDED-INVALID-FORENSICS.md`: mob AABB spans Z=507.66..508.26 and physically rests on cobblestone (593,86,508), while integer blockPosition=(593,87,507) checks air below at (593,86,507).
- ChatGPT implementation published through production checkpoint `b02affb19eb8e37824682090ba99f793a04aea94`.
- New source resolver selects exactly one cardinal same-Y supported cell overlapped by the actual AABB, validates the actual translated AABB at candidate center, then issues bounded horizontal MoveControl only. It requires physical center occupancy and rechecks feet/support/current-AABB fit before A*.
- Recovery route now permits at most one planner-validated DROP of exactly one block, because resolved source (593,87,508) is one block above original take-off (593,86,507). It rejects longer/multiple drops and all destructive/build/bridge transitions. Temporary route start is saved/restored so the recovery DROP resolves the correct origin.
- Added `NavSourceCellPolicyTest` (10 assertions); `NavDropTakeoffPolicyTest` now expects 40 assertions; `NavRouteNodePolicyTest` remains 6. **Authored only; Harness has not yet executed them.**
- Detailed implementation: `2026-11-17-IDX4-AABB-SOURCE-RECOVERY-FIX.md`.
- **NEXT: Harness validates exact live branch HEAD.** Static checks first; then A2 Run 1 only on disposable world. Capture source candidate, snap movement, physical occupancy, recovery route (including any one-block DROP), exact take-off, original route/cursor restoration, and original DROP landing.
- Do not run A2 Run 2 unless Run 1 reaches 8/8 strict. Do not run full 12k until five consecutive 8/8 strict runs.
- IDX7/IDX8 untouched. C4 last observed PASS [1,0,0], save/reload OPEN. A2 remains OPEN pending runtime evidence.
- Harness must not modify production source. Original A2/C4 worlds and local artifacts remain protected.

---

# Continuity update — 2026-11-17

## Collaboration contract correction

The shared-branch workflow has been audited and reconciled. The following documents are authoritative
and now agree:

- `CHATGPT-COLLABORATION-POLICY.md`
- `CHATGPT-HARNESS-WORKFLOW.md`
- `GOVERNANCE.md` (corrected by `c670f2ba2b979b9ebe1ceaa81d1cbd7cd072765e`)
- `WORKFLOW.md` (corrected by `9fbc63344acf6e0a575efe1d22b80509cf5b4d5d`)

The repository branch `feature/autonomous-village` is the shared communication channel. ChatGPT
implements production source changes and documentation corrections directly on that branch. Harness
synchronizes it locally, executes automated checks/runtime scenarios, measures behavior and publishes
dated reports/documentation to the same branch. ChatGPT reviews every Harness report and every
Harness-authored documentation change, corrects inconsistencies and updates the handoff. Harness does
not implement production source fixes. The user may paste Harness reports in chat; ChatGPT also
checks the repository report and actual source.

No production source changes or tests were made/run in this documentation-only reconciliation.
See `NEXT-SESSION.md` for the latest checkpoint and exact next implementation task.

---

# Continuación activa — 2026-11-17 (A2 airborne DROP recovery)

## Último checkpoint

- Último Harness Run: `a2n-20261117-001624`, probado SHA `7aed2c683852969c323524bbed7d95965c330790`; static PASS, A2 Run 1 FAIL 4/8 strict y 5/8 perímetro.
- IDX4 evidenció `DROP_TAKEOFF_STEP_UP_ASSIST` con `onGround=false`; el assist se ejecutó con `onGround=false` y el mob cayó a y119; el trace anterior no registró si la ruta auxiliar se aceptó mientras estaba grounded, así que ese estado inicial no está probado. La revisión sí confirmó que faltaba una guarda grounded/source-support; el nuevo trace de aceptación registra ese estado y la corrección impide planificar desde una celda aérea.
- ChatGPT publicó la corrección inicial en `bd638e92dd86214dd8af3a17f1a6726daaea39e8` y añadió telemetría de admisión en `190bb6578906068e33c3a835feb2cacf7bc93085` (checkpoint final de código): exige fuente grounded/feet-valid/support/fits antes de iniciar la ruta auxiliar. Si está cayendo, conserva el DROP pendiente y reintenta desde la celda real una vez aterrizado.
- En STEP_UP de recuperación, se conserva el movimiento horizontal natural durante el salto/caída, pero JumpControl solo se solicita desde una fuente grounded y soportada. Si el mob aterriza y la arista de un bloque ya quedó obsoleta, se descarta la ruta auxiliar de forma fail-closed y se replantea la misión estratégica desde la posición física actual.
- No se han relajado presupuestos, colisión, soporte, clearance, seguridad DROP ni criterios de entrada. No teleport ni impulso directo de velocidad.
- La política agrega cobertura para el origen grounded y la geometría de STEP_UP. Tests pendientes de Harness; ChatGPT no ha ejecutado Gradle/lint/compile/runtime.
- IDX7 e IDX8 siguen independientes y sin cambios. C4 PASS `[1,0,0]`; save/reload OPEN. A2 OPEN; no Run 2 salvo que Run 1 alcance 8/8 estricto; no full 12k hasta cinco runs consecutivos 8/8 estricto.

## Próxima acción Harness

1. Sincronizar por fast-forward seguro y probar el SHA exacto del checkpoint de implementación publicado por ChatGPT.
2. Ejecutar Gradle tests, lint estricto, `git diff --check` y compilación de diagnósticos.
3. Solo si static PASS, ejecutar A2 Run 1. Verificar que la planificación de recuperación no arranca hasta `onGround=true`, `feetValid=true`, `support=true`, `fits=true`; cada STEP_UP assist debe partir grounded y soportado.
4. Capturar waypoint físico exacto, soporte/fit, take-off reached, restauración del cursor DROP y aterrizaje físico final. Run 2 prohibido si Run 1 no es 8/8 estricto.
5. Preservar mundos, artefactos y hashes. Harness no modifica producción.


Code checkpoint SHA: `7692a2cc7cbb4420531a7ff1ac0dc379badd10bf`; subsequent handoff commits are documentation-only. Always fetch the live branch HEAD before synchronization.

## 2026-11-16 — Phase19 BREAK runtime PASS + next independent fixtures

Harness run `a2n-20261116-174648` on `8b389672` returned **PASS (fixture COMPLETO)** for `break-runtime`: both targets air, exact 40-tick retry, both mobs at validated stands and both strategic missions resumed. This is not A2 siege acceptance.

ChatGPT then reviewed the recovery selector and found that the newest prior cell could be too close to the mob; executor rejected it and did not search older history. Published a distance-aware selector overload which skips candidates inside the existing 2.25 squared arrival tolerance. Added unit coverage for selecting an older useful cell. No threshold or history bound changed.

Two independent runtime fixtures are now published in `A2NavHarness`:
- `-Da2n.mode=break-edge-excluded`: two unverified attempts on the same stand->target pair, exactly 40 ticks apart; active same-terrain fingerprint exclusion; planner must select a different BREAK edge while both blocks remain solid and cursor does not pass BREAK.
- `-Da2n.mode=nav-backtrack`: corridor becomes blocked only after physical progress; require two no-progress failures, one historical backtrack, history <=16, exact physical return without teleport, and original strategic mission resumption.

Read-only diagnostics were added for current BREAK fingerprint exclusion and recovery state. The fixtures run in separate new disposable worlds with trace enabled.

Detailed report: `2026-11-16-PHASE19-BREAK-EXCLUSION-BACKTRACK-FIXTURES.md`.

**PENDING HARNESS**: validate the exact branch HEAD with Gradle tests, strict lint, diff-check and diagnostics compile; then execute each mode independently and persist all logs and SHA. ChatGPT has not run these checks. A2 remains OPEN; no full 12k before five consecutive strict 8/8 `DENTRO-PARED` runs. C4 save/reload remains OPEN.

## 2026-11-16 — Phase19 BREAK retry observation window (pending Harness)

Harness run `a2n-20261116-173828` confirmed both targets air, exact 40-tick retry and Scenario A mission resumption. Scenario B reached X=737, the target column, and remained `TRAVERSING` with movement commands toward X=738/739 when the fixture's 20-tick observation deadline expired. Its unchanged physical-crossing predicate had not yet passed.

ChatGPT changed only `A2NavHarness.java` in commit `8f2b9138937b23ff853ec839a0db9f7559d0673e`:
- bounded post-destruction observation increased to 100 ticks;
- original predicate remains objective equals strategic goal AND physical X > target X;
- progress samples every 10 ticks record position, objective, state, route node and executor description;
- deadline remains a hard FAIL and now includes final retry diagnostics.

No production code or gameplay acceptance criterion changed. No original A2/C4 worlds were used.

Detailed report: `2026-11-16-PHASE19-BREAK-RETRY-OBSERVATION-WINDOW.md`.

Next: Harness fetches and validates the exact branch HEAD, runs Gradle tests, strict lint, diff-check and diagnostics compile, then executes a new disposable `break-runtime`. Require both mission-resumption flags, both target-air results and exactly 40 retry ticks. After PASS, prepare independent fixtures for `BREAK_EDGE_EXCLUDED` and `NAV_BACKTRACK`. A2 remains OPEN; no full 12k before five consecutive strict 8/8 `DENTRO-PARED` runs.

## 2026-11-16 — Phase19 BREAK LOS correction (pending Harness)

Previous run `a2n-20261116-160714` was INVALIDO before mob/actuator execution: both production planner routes were empty, with 10/512 expansions and no expected BREAK edge. Static validation had passed, but no BREAK runtime behavior was tested.

ChatGPT reviewed the exact production source and identified a geometric flaw in the old LOS endpoint projection for the fixture's thin glass pane: the computed legacy endpoint falls below target Y. ChatGPT published a correction to raycast toward the target collision-shape center and added opt-in trace evidence for both LOS calculations and attack-stand candidate rejection. The fixture now initializes NavTrace before planning so these events are persisted.

- Source checkpoint: `9200ac31a350d9013b2abb8f39ce2b421fc9605a`.
- Detailed report: `2026-11-16-PHASE19-BREAK-LOS-CORRECTION.md`.
- Validation status: **PENDING HARNESS**. ChatGPT has not executed Gradle or Minecraft runtime locally.

Next Harness action: fetch the latest branch HEAD, preserve local-only artifacts, run tests/lint/diff-check/diagnostics compilation, then execute a new disposable `break-runtime` with `-Ddevilrpg.a2n.traceNav=true`. Capture `BREAK_STAND_CANDIDATE`, `BREAK_LOS_DIAG`, actual clip hits, route summaries and all normal run artifacts. Validate the exact fetched SHA. Harness must not modify production source; return any remaining rejection to ChatGPT.


**Lee primero:** `NEXT-SESSION.md`, `CHATGPT-COLLABORATION-POLICY.md` y `CHATGPT-HARNESS-WORKFLOW.md`.

**Código publicado pendiente de validar:** `6d5dc7b1d1f72a366d4f6b05626147b9e932481c` en `feature/autonomous-village`.

## División de trabajo obligatoria

- ChatGPT modifica el código de producción directamente en GitHub y publica commits.
- Harness sincroniza de forma segura, preserva el trabajo local, ejecuta pruebas/lint/runtime, mide y documenta.
- Harness no implementa correcciones de producción. Devuelve evidencia reproducible a ChatGPT.
- No declarar validado un SHA hasta ejecutar los checks sobre ese SHA exacto.

## Estado más reciente

- Harness reportó PASS de Gradle/lint/diff-check sobre `ecdfaff6`, pero runtime no observó BREAK.
- La revisión posterior identificó que el grafo confundía el estado WALK al stand con el estado posterior a romper el bloque. También encontró que la proximidad podía avanzar un nodo BREAK antes del actuador y que el ejecutor podía aceptar una celda adyacente como stand.
- ChatGPT publicó correcciones en `NavGraphSearch`, `NavPlanner`, `NavExecutor`, añadió `NavBreakRoutePolicy`, dos pruebas nuevas y el modo determinista `A2NavHarness -Da2n.mode=break-runtime`.
- Las pruebas nuevas están registradas pero **no ejecutadas**. El runtime fixture está implementado pero **no ejecutado**.
- Informe detallado: `2026-11-16-PHASE19-BREAK-GRAPH-STATE-FIX.md`.
- A2 sigue OPEN: último focused 5/8 estricto, 6/8 perímetro. No ejecutar 12k hasta cinco corridas consecutivas 8/8 estrictas.
- C4 focused fue PASS en `a2n-20261116-112413`; save/reload sigue OPEN.

## Próxima acción

Harness debe:
1. Fetch del HEAD actual y fast-forward seguro; preservar todos los artefactos locales.
2. Confirmar que el árbol contiene el código `6d5dc7b1d1f72a366d4f6b05626147b9e932481c`.
3. Ejecutar `.\gradlew.bat test`, `python tools/lint_aldea.py --strict` y `git diff --check`.
4. Compilar diagnóstico con `-Pa2nDiagnostics=true`.
5. Ejecutar en un mundo desechable nuevo `-Da2n.mode=break-runtime -Ddevilrpg.a2n.traceNav=true` con run ID único.
6. Persistir logs, trace, `fin.txt`, `estado.txt` y SHA exacto. No modificar código de producción.
7. Después, diseñar una fixture separada para `BREAK_EDGE_EXCLUDED` y `NAV_BACKTRACK`; no asumir que el fixture actual los cubre.

No modificar presupuestos, cooldowns, rangos, protección, colisiones, mundos originales ni criterios de aceptación.

---


## 2026-11-14 10:02 — Perimeter-aware retreat focused: FAIL

- Added AttackerRetreatDestinationPolicy.preservesInterior: an attacker already inside may not choose an outside retreat destination; search expanded to 8–32 blocks. Test 12/12.
- Focused run 2n-20261114-095200 completed with fin: C4 PASS, but ntraron=4/8,
ivos=4, muertos=4, dentroParedAhora=0.
- Four deaths all minecraft:mob_attack: ticks 884, 1117, 1709, 1819. Retreat still does not keep entrants alive to the closing snapshot.
- No full acceptance run was launched after this negative focused result. A2 remains FAIL; C4 PASS preserved.
- Next: death timing shows guards kill entrants before/around retreat; a general inside-combat/evasion solution (or authorized survival mechanism) is still required. Do not change threshold/C4.


## 2026-11-14 — Owner-confirmed difficulty design / next verification

The intended existing difficulty mechanic is world-global: distance from the one shared world spawnpoint scales both custom-spawned zombies and siege attackers. Shared world play time increases threat for newly spawned entities; existing entities retain their spawn-time attributes. Multiplayer must not use nearest-player selection or player-specific spawn/bed anchors.

The previous audit reports `nearest player's anchor/spawn`, so the exact production reference remains a verification task, not a proven match. Trace both `AggressiveZombie` spawn paths read-only and verify independence from player positions/player count before code changes.

Future (not implemented): move temporal progression configuration into each creature's `SpawnProfile`. Canonical custom creature names: `AggressiveZombie` and `AggressiveVex` (rename the custom Vex throughout source and strings, with save/registry compatibility review). Then implement profile refactor and rename as separate tested changes. No gameplay/balance/acceptance changes; A2 FAIL, C4 unchanged.

## 2026-11-14 11:45 — World-global difficulty verification (audit/design only)

- Exact geographic reference is each player's nchorPoint, initialized once from ServerLevel.getSharedSpawnPos() in CommonForgeInteractionEventSubscriber.onEntitySpawn. Normal path: **MATCH** shared world spawn.
- Residual mismatch risk: AggressiveZombieEntity.setPos falls back to getSpawnPoint() (player-specific) when the shared anchor is null. Production hardening should remove that fallback; no change made in this task.
- Temporal difficulty is ThreatLevel.current(level()) captured at spawn; existing entities retain spawn-time attributes. Matches owner design.
- Custom zombie, siege attacker (same class), and FrostVex all use the same nearest-player-anchor lookup. A2 harness overrides the fake player's anchor (-5000) as test instrumentation.
- SpawnProfile is immutable and holds distance parameters; temporal global config lives in ThreatLevel. Proposed per-creature TemporalDifficultyProfile documented, preserving current zombie defaults (1.0→1.8, 3h).
- AggressiveVex rename inventory documented. Java/display rename can be compatibility-safe; changing registry ID
rost_vex is high risk without a save migration.
- No gameplay code, attributes, registry IDs, entity names, A2/C4 criteria or saves changed. Full design: WORLD-GLOBAL-DIFFICULTY-AND-SPAWNPROFILE-DESIGN.md.

## 2026-11-14 12:05 — Shared world spawn invariant implemented

- AggressiveZombieEntity.setPos now reads ServerLevel.getSharedSpawnPos() directly when spawnDistance == 0; it no longer looks up the nearest player or falls back to getSpawnPoint().
- FrostVexEntity.setPos uses the same direct shared spawn and policy.
- New pure SharedSpawnReferencePolicy + test (5 assertions) uses only the shared origin; player/personal spawn values are not inputs.
- Distance and temporal formulas, profile values, multipliers, temporal snapshot semantics and all unrelated anchor uses are unchanged.
- A2 harness still contains the fake anchor override -5000, but it is now inert for difficulty because entities use the real shared spawn directly. This changes A2 scaling from the synthetic max-distance anchor to the actual world spawn distance; harness cleanup is a separate task.
- No registry IDs/names, C4, A2 threshold, guards or workers changed.
- A2 remains FAIL; no acceptance run was performed. Multiplayer runtime verification remains pending.

## 2026-11-14 12:30 — A2 acceptance with shared-world-spawn scaling: FAIL, C4 PASS

- Run 2n-20261114-121647, completed normally with fin.txt (full 12000 ticks).
- spawneados=8/8,
allosSpawn=0,
ivos=3, muertos=5, desaparecidos=0, ntraronPerimetroEver=5, dentroParedAhora=0.
- Survivors: idx3 617,86,600 health 17.56; idx4 588,79,507 health 16.84; idx8 748,63,533 health 18.24. idx7 entered at t=9783, was inside at t=10476, died t=11078; five attackers died.
- A2 FAIL: criterion 2 (5/8 < 6), criterion 3 (0 inside), criterion 4 (no external survivor enclosure progress; idx3/idx4 static, idx8 far).
- C4 PASS: 16 survivors, 12/12 workers alive/resumed, 0 casualties, jobSite [8,0,0], 3 removed for recovery, 0 instrument failures.
- Measurable difference vs 093155: survivor health rose ~10 -> ~17-18 because the real shared spawn distance now scales difficulty; the A2 harness's -5000 anchor override is inert.
- No A2/C4 threshold or code changed during this run. Shared-spawn invariant held for both zombie and Vex.

## 2026-11-14 12:49 — Run 121647 forensics + horizontal progress focused FAIL

- Root causes established from 121647:
  - idx7: retreat started at health 15.58, selected dest 727,71,549; no verified progress; two sword guards dealt repeated 1.6 hits until death at 11077. Retreat destination was outside the harness wall enclosure despite preservesInterior; the protected-area predicate and the walled-enclosure predicate are not equivalent. Not safely corrected in this pass.
  - idx8: repeated BREAK-VERIFIED at 746,65,533/534 while local objective stayed 747,68,535; terminal presupuesto agotado sin progreso (10/10). Reach gate rejects some nodes but the cached route/objective is retained; broad redesign required.
  - idx3: candidate 618,86,600 moved away from mission 616,71,578; rejection was correct. Final run regressed to 607,95,601 on rearm.
  - idx4: candidate 589,79,508 was closer horizontally (dx 8 vs 9, dz 25 vs 26) but old policy rejected it. Added direction-aware acceptance (7/7 test).
- Focused run 2n-20261114-123936 completed with fin: C4 PASS, but A2
ivos=4, muertos=4, ntraron=4/8, dentroParedAhora=0; idx3 607,95,601; idx4 588,79,507. No improvement.
- No full acceptance after this negative focused result. A2 remains FAIL; C4 PASS.

## 2026-11-14 13:02 — Enclosure-aware retreat + verified-BREAK replan: focused partial PASS

- Retreat interior check now uses the production wall predicate dentroDeLaAldea → VillageManager.dentroDelRecinto(pos, villageCenter, cota, FENCE_RADIUS), not the broader protected-area predicate. idx7-style start-inside → dest-outside is now rejected.
- Verified BREAK (NavObjectivePolicy.accionResuelta with target air) now advances route index and forces objective=null, objetivoPermiteConstruccion=false, globalCache=null, state=PLANNING; obsolescent above-attacker objective is not retried. Trace VERTICAL_TRANSITION_FAILED reason=BREAK_VERIFIED_REPLAN.
- Focused run 2n-20261114-125345 completed with fin: C4 PASS, ntraronPerimetroEver=6 (criterion 2 met), but
ivos=2, muertos=6, dentroParedAhora=0.
- idx8 reached inside during the run (663,71,496 dist36.96) but died before the closing snapshot; idx3 607,95,601 and idx4 588,79,507 remain outside.
- Repair audit (source): VillagerRepairGoal.canUse false under attack; 	ickVillageLife gated; segurarMuro skips when AggressiveZombie within FENCE_RADIUS+4. No evidence of wall reconstruction during this siege; gate automation is not block replacement. No repair change made.
- A2 remains FAIL (criterion 3 and 4); C4 PASS. No full acceptance after the focused negative survival result.

## 2026-11-14 13:28 — Siege combat doctrine audit + bounded tactical model

- Replaced indefinite critical evasion/distant retreat with a bounded 40-tick, 3–7-block tactical step-back, max 2 uses; no vasionCritica; mission/route preserved and NavExecutor resumes.
- Audit found no dedicated bell-destruction goal for attackers; MoveToVillageCenterGoal targets the centre, not the bell. This is a missing design mechanic, not a regression.
- No dedicated dodge/group-distribution/regroup goals were found; existing combat/navigation mechanics are listed in A2-SIEGE-COMBAT-DOCTRINE-AUDIT.md.
- Focused 2n-20261114-131627 completed with fin: C4 PASS, 4/8 entered, 4 dead, 0 inside; no tactical maneuver was triggered, so runtime proof is absent.
- A2 remains FAIL; no full acceptance justified. Do not weaken guards or change thresholds.
- New doc: A2-SIEGE-COMBAT-DOCTRINE-AUDIT.md.

## 2026-11-14 13:56 — Explicit bell objective implemented; focused not reached

- Bell generation traced to kiosk centre center.x, plazaLevel+1, center.z; localizarCampana(cota) scans a bounded 9x9x5 volume and persists the actual Blocks.BELL.
- NavBellObjectivePolicy (7/7 tests) validates objective and inside/reach destruction. Server-side destroyBlock verified air before BELL_DESTROYED.
- Tactical 40-tick step-back preserved; bell objective survives combat/repositioning; no second navigation controller.
- Focused 2n-20261114-134455: 8/8 spawned, bell found at 661,72,533 for all, 4/8 entered, 4 alive/4 dead, 0 inside, no bell destruction. C4 PASS.
- A2 remains FAIL; full acceptance not run. Report: A2-BELL-OBJECTIVE-IMPLEMENTATION.md.

## 2026-11-14 14:41 — Bell approach integrated; focused still no destruction

- cadenaDeAproximacion now uses destinoAproximacionCampana(centro): scans ±2 around the actual bell, validates interior standability, and selects the closest adjacent cell. Fallback is the old interior destination.
- Focused 2n-20261114-143051 completed with fin: C4 PASS, 8/8 spawned, 5/8 entered,
ivos=3, muertos=5, dentroParedAhora=0.
- BELL_APPROACH_SELECTED ... bell=661,72,533 approach=660,72,533 observed for two attackers; no BELL_DESTROYED.
- idx8 entered at t=2992 (720,71,516), died t=3631 at 693,71,524; idx3/4/7 survived outside. No attacker reached/attacked the bell.
- Root blocker is combat survival/approach, not bell discovery/approach selection. A2 remains FAIL; no full acceptance.

## 2026-11-14 14:45 — Final assault forensics (143051): no new navigation defect proven

- idx8 UUID 2a512088-…: entered t=2992 at 720,71,516 (dist60.7); advanced to 691,71,525 (dist31.5) by t=3210; then remained in melee at 689–693 until death t=3630.
- Bell mission updated correctly after entry: mision=660,72,533, local waypoint 667,71,530; path progress from dist60.7 to31.5 is real.
- Two tactical step-backs: t=3252 health15.03 target699,71,534; t=3451 health8.64 target696,71,519. RETREAT_PROGRESS shows guard distance 0.70–1.74 — the guard followed/stayed in reach, so the maneuver could not break contact.
- Damage: repeated 1.6 melee every ~42 ticks from guard cc..., plus arrow at t3554; death from guard 129... at t3630.
- Classification: **expected death under sustained guard combat after measurable assault progress**, not insufficient navigation, route reset, movement-ownership conflict, or bell-approach invalidation. Four other entrants died fighting before t=3000.
- No BELL_DESTROYED; no SIEGE_COMPLETED. No new source change was justified by this evidence; bell approach/physical destruction remain unproven.
- A2 remains FAIL; C4 PASS. Full acceptance not run.

## 2026-11-14 15:36 — Advance-under-fire reaches and destroys the bell

- Added AdvanceUnderFirePolicy: melee-range combat no longer stops NavExecutor; distant guards are not chased away from the bell (COMBAT_LEASH_SQR=36).
- MovementOwnership.executorMayMove now allows the executor while a target is in melee range; PursueTargetGoal avoids chasing targets beyond the leash when the bell objective is active.
- Focused 2n-20261114-151646: BELL_DESTROYED ... bell=661,72,533 verified=true tick 1105; C4 PASS.
- Focused 2n-20261114-152705: BELL_DESTROYED + SIEGE_COMPLETED ... verified=true tick 1103; C4 PASS, 4/8 entered, 4 alive/4 dead, 0 inside at t=6000.
- The bell objective is now physically proven end-to-end: discovery → approach → attack → verified block removal → SIEGE_COMPLETED. No false success.
- Full A2 acceptance remains FAIL/pending: focused run entry count is 4/8 and no inside survivor at closure; do not treat bell destruction alone as A2 PASS.

## 2026-11-14 15:40 — Post-bell and entry forensics (152705)

- Entrants: idx1 (t514, destroyed bell t1103, died t1177 at dist4.4), idx2 (t668, died1173), idx6 (t650, died1681), idx5 (t1673, died2273). All four entrants died; zero inside at closure.
- Non-entrants: idx3/idx4 ended terminal FAILED with local 64/64 and 10/10 (stair/descent exhaustion); idx7/idx8 remained PLANNING outside with stale route objectives (715,63,466 STEP_UP; 747,63,531 WALK).
- Bell destruction is entity-local: the destroyer sets campanaDestruida; other attackers do not receive a global siege-complete state and continue their missions. No village manager state change occurs from this path.
- Contract conflict: the actual siege victory (bell destroyed) occurred at tick 1103, but A2 criterion 3 requires an attacker alive inside at tick 12000. If bell victory is meant to end the siege, that criterion is semantically incompatible; if attackers must remain inside after conquest, post-bell mop-up must be explicitly defined. No threshold or acceptance change made.
- No source change this pass; group coordination/crowding evidence is insufficient to justify a policy. C4 PASS. A2 remains FAIL.

## 2026-11-14 16:30 — Village-wide conquest/occupation implemented; entry presence still fails

- Added persisted Occupied village set in VillageSavedData (isOccupied/markOccupied, NBT key Occupied, idempotent setDirty).
- Verified bell destruction marks the village occupied exactly once; all attackers observe the shared flag and emit OCCUPATION_STARTED (8/8 in run 2n-20261114-161058), with a single SIEGE_COMPLETED.
- Occupation assigns the conquered village interior as the shared objective, but survivors still fail to remain inside.
- Runs: 161058 7/8 ever entered, 2 alive/6 dead, 0 inside at t=6000, C4 PASS. 162129 5/8 entered, 3 alive/5 dead, 0 inside, C4 PASS.
- Entry blockers remain: idx3/idx4 FAILED with local 64/64 10/10; idx7/idx8 PLANNING outside with stale/upward objectives. No group blockage evidence.
- No full 12000 acceptance run; A2 remains FAIL. Occupation persistence across save/reload was implemented but not runtime-tested.

## 2026-11-14 17:17 — Occupation objective ownership fixed; full acceptance still fails criterion 3

- New NavExecutor.enterOccupationObjective clears retained assault chain/stages before assigning the conquered-village interior.
- Occupation sets goToCenterActive=false so MoveToVillageCenterGoal cannot overwrite the occupation objective.
- Focused 2n-20261114-165322: 7/8 entered, idx7 alive inside at t=6000, bell destroyed, occupation active, C4 PASS.
- Full 2n-20261114-170413 (12000): 7/8 entered, 1 alive (idx3 outside), 0 inside; idx7 died at t=11586 inside dist41.5. C4 PASS.
- A2 remains FAIL on criterion 3 and 4 (idx3 outside with no final progress). No threshold/C4 changes.
- Occupied persistence implemented in VillageSavedData but still not runtime save/reload tested.

## 2026-11-14 18:47 — Final-window forensics and occupation budget reset

- idx7 (170413): advanced from dist62 to dist41.5 inside, was moving when two sword guards plus archer dealt 1.6/3.22/1.14 hits from t11403; died t11585 at 623,71,514. Legitimate sustained combat, not an occupation or navigation defect.
- idx3 (170413): terminal FAILED at 607,95,601, local 64/64 10/10, all 4 rearmes consumed. Occupation transition now resets terminal/local budgets once and reassigns the interior (nterOccupationObjective); focused run 2n-20261114-183656 still ended idx3 at 607,95,601 and 6/8 entered, 0 inside. The vertical exhaustion persists; no budget increase.
- Persistence unit test remains blocked by test classpath lacking Minecraft SavedData classes; runtime save/reload not tested.
- C4 PASS in all runs. A2 remains FAIL (criterion 3/4); no full acceptance justified.

## 2026-11-14 21:36 — Stale-anchor guard tested and reverted; C4 re-verified

- Added AttackerStairAnchorPolicy (3 assertions) and guarded candidate base against far anchors, then focused 2n-20261114-211016: idx3 still 607,95,601/FAILED; the guard produced no behavioral change. The guard was reverted to preserve the prior anchor path.
- The diagnostic candidate 594,92,600 is a **construction decision/landing probe**, not an executable landing: valuarCeldaDeEscalon rejects it for no air/support, and construirEscalonHacia is not yielding a placed stair. The 64/10 exhaustion comes from repeated local objective selection, not 64 physical placements.
- C4 verification 2n-20261114-212757: C4 PASS (15 survivors, 12/12 workers, jobSite [1,0,0], 0 casualties). The earlier C4_FAIL with jobSite [0,0,0] did not reproduce; it is recorded as a one-off, not a code regression.
- Focused 212757: 6/8 entered, idx8 entered but died, idx3/idx7 outside at closure, 0 inside. A2 FAIL.
- No budget increase; no full acceptance. Next: instrument the exact intentarConstruirEscalonSinWaypoint/construirEscalonHacia return path for idx3 to prove why no stair placement is attempted, rather than chasing the landing diagnostic.

## 2026-11-14 22:00 — Stair pipeline traced: access-clear returns true with no pending stair

- Added opt-in -Ddevilrpg.a2n.traceStair=true (NavStairTrace) and cleared stale motivoDeConstruir/motivoDeNoConstruir at each descensoExigeConstruir.
- Trace run 2n-20261114-215026, C4 PASS, 7/8 entered, 0 inside.
- idx3 UUID f27a94fc: pipeline now reached at 607,95,601 (previous gate fix). CPU trace:
  - STAIR_BUILDER_RETURN result=true pending=null colocados=0 motivo={obstruccion de acceso removida} rechazo={acceso despejado en 594,94,600}
  - later
esult=true pending=null colocados=1 ... acceso despejado en 618,79,601
  - STAIR_PIPELINE_PENDING transitable=null
- Root cause: construirEscalonDescendente treats a verified access-clear as success (
eturn true) without creating a pending stair. The executor receives null, falls through to scalonarObjetivoLocal, which consumes local steps; after 64 the budget is exhausted without any physical placement.
- No budget/radius/collision changes. Next justified correction: after a verified access clear, retry candidate evaluation within the same bounded call or signal the executor to retry without consuming a local step; never report a placed stair without a pending verified block.

## 2026-11-14 22:24 — Typed stair outcomes implemented; idx3 progresses vertically

- New StairBuildResult enum (STAIR_PLACED, ACCESS_CLEARED, NO_PROGRESS, REJECTED, FAILED) and test 4/4.
- construirEscalonHacia boolean is now STAIR_PLACED only; construirEscalonResultado classifies actual state.
- NavExecutor surfaces ACCESS_CLEARED, invalidates caches, and retries next tick **without consuming scalonesDeObjetivo**. The old false-success path is removed.
- Focused 2n-20261114-221228 (traceStair): idx3 moved 607,95,601 → 618,77–79,601 (dist 86.8→80.57), actual vertical progress.
- Trace: STAIR_BUILDER_RETURN outcome=ACCESS_CLEARED pending=null at 618,84/81/82/79/80; outcome=STAIR_PLACED pending=589,98,513 for another attacker. Every STAIR_PLACED has a pending block.
- Focused closure: 7/8 entered, 1 alive (idx3 outside), 0 inside; C4 PASS. idx8 was inside during phase A but died by t=6000.
- A2 remains FAIL (inside survivor); no full 12000 run. Persistence test for VillageSavedData remains unavailable in the current test classpath.

## 2026-11-14 22:34 — Occupation death and post-stair forensics (221228)

- idx8 UUID b8d9a066: entered around t3020 at 662,71,564 (inside); health was already 5.44. Took melee 1.6 from guards d980/d3ec and arrow 0.72 from 51cf over t3036–3100, died t3100 at 660,71,563 (inside). Two guards plus an archer; ordinary sustained combat. No occupation invalidation or movement-ownership defect proven.
- idx7 (170413) shows the same pattern: two sword guards plus archer, sustained damage while moving inside. Deaths are independent legitimate combat outcomes, not a common AI defect.
- idx3 UUID 0fb1ad: typed pipeline works. ACCESS_CLEARED at 618,84/81/82/79/80, then STAIR_PLACED pending=589,98,513 for another attacker; idx3 descended 607,95→618,77, local 27/64, colocados=1, route 74 nodes, last BREAK-VERIFIED at619,80. It remains outside but is progressing; no repeated same obstruction.
- No source change this pass. No budget/collision/guard/stat changes. C4 PASS. A2 remains FAIL (0 inside at closure; focused 7/8 entered).
- Persistence test for VillageSavedData still not possible in current test classpath.

## 2026-11-14 22:51 — 9000-tick focused: idx3 enters, no inside survivor

- Run 2n-20261114-224001 (FaseB9000, traceStair): 8/8 spawned, 6/8 entered, 2 alive/6 dead, 0 inside at t=9000. C4 PASS.
- idx3 UUID fa6a768b: real route progression 607,95,601 → 618,77 → 631,71 → 606,71 → 616,71 → 618,71 → entered; died at t=2600 inside 621,71,534 from two guards ( 9f1..., 3cd...), ordinary combat. Stair outcomes included STAIR_PLACED pending=589,98,513 and 588,77,507 (verified).
- Bell destroyed + SIEGE_COMPLETED at t=1287; occupation observed. Bell/conquest intact.
- Survivors idx4/idx7 remained outside; idx8 entered and died earlier. No new stair/access defect.
- No source change this pass. A2 remains FAIL on inside-survivor; full 12000 not justified.

## 2026-11-14 23:30 — Post-conquest combat audit (224001)

- Entrants: idx1 t513, idx6 t651, idx2 t669, idx5 t1630, idx3 t1900, idx8 t2636. All six died; health on entry ~16.5–18.5, no healing.
- Deaths: idx1 t1098 (before conquest at t1287, dist9.7); idx2 t1381; idx6 t1913; idx5 t2351; idx3 t2601 (inside, dist38.8); idx8 t3113 (inside, dist22.1). All others ordinary two-guard/archer combat.
- Threat distribution: guards e3cdcbaa and 09f1f7eb alternate on nearly every entrant; archer 51cf3346 contributes. Every entrant used RETREAT_STARTED 1/2 and 2/2 (DANO/GRUPO) but the bounded 2-retreat policy did not create separation; no target oscillation or invalid-bell pursuit observed.
- No confirmed combat implementation defect. Missing capability: no group target distribution/assistance. Adding it would be a new tactical feature, not a demonstrated bug; no source change made.
- Survivors idx4/idx7 were outside with navigation failures, not combat survivors.
- C4 PASS. A2 remains FAIL (0 inside at closure); full acceptance not justified.

## 2026-11-15 00:20 — Final A2 closure attempt: focused gate still fails

- Implemented measured RETREAT_STUCK_ESCAPE: when a retreat body has not moved for 8 ticks inside 3 blocks of the threat, reuse look/jump/impulse to break melee contact. Verified displacement improved to 2.0–2.9 blocks (run 235446).
- Tried all-guard destination scoring; it reduced entry to 5/8 and was reverted. Nearest-threat scoring remains.
- Focused 2n-20261114-235446: 6/8 entered, 2 alive, 0 inside; stuck escape trace shows real separation. C4 PASS.
- Focused 2n-20261115-000658: 5/8 entered, 4 alive, 0 inside; idx4 entered but ended FAILED just outside at 604,71,507 (route replans 12/12, 4/4 rearmes). C4 PASS.
- idx4/idx7 navigation remains unresolved; isolated survivor still outside. A2 focused gate FAILS (inside survivor), so no full 12000 acceptance was run and A2 is not PASS.
- No combat stats, guards, C4, thresholds, or spawn changes.

## 2026-11-15 00:37 — Route-guard counter reset; focused gate and C4 still fail

- Root cause:
eplanteosPorGuarda was lifetime-cumulative and never reset on route progress, so a valid route could reach 12/12 and become permanently FAILED. Added reset on actual
outeIndex++ and verified BREAK resolution.
- Focused 2n-20261115-002711: 6/8 entered, 2 alive, 0 inside; idx4 still ended outside 588,86,509. C4 FAIL (profesionalesReanudados=false, workersReanudados=10/12, jobSite [1,0,0]).
- No full acceptance. A2 remains FAIL.
- Stuck-escape retreat remains (real 2.0–2.9 block separation), but no inside survivor. C4 failure must be re-verified before any further A2 run.

## 2026-11-15 01:02 — C4 failure investigated: intermittent worker-flee case; rerun PASS

- Failing run 2n-20261115-002711: C4_FAIL, profesionalesReanudados=false, 10/12. Workers:
  - 7e80d8b-0828-43d6-8b4f-951384b31663 mason, pos 683,62,411, jobSite=none, runningGoals=[], distanceCenter=123.5
  - 8a32771e-153e-4db2-9524-d39d211be783 shepherd, pos 683,62,410, jobSite=none, runningGoals=[], distanceCenter=124.1
  Both alive, no casualties, no instrumentation failure; they fled beyond the C4 AABB and had no job site/goal.
- Identical isolated rerun 2n-20261115-004956 (same code/seed/scenario): **C4_PASS**, 12/12 resumed, 16 survivors, jobSite [1,0,0], 0 casualties. The failure is intermittent and not reproduced.
- No causal link found to NavExecutor.replanteosPorGuarda reset or attacker retreat escape (neither touches worker lifecycle). No C4 or worker-recovery code changed; no evidence supported a safe correction.
- A2 remains FAIL on the focused inside-survivor gate; no full acceptance.

## 2026-11-15 03:00 — A2 resume, corrections verified, playable world delivered; focused FAIL

- Verified AdvanceUnderFirePolicy.shouldMarchToVillage used by MoveToVillageCenterGoal; 11-assertion test passes. Farmer mixin present; harness shared spawn preserved (96,144,-32). Farm snapshot diagnostics present.
- Tests: gradlew test PASS; AdvanceUnderFirePolicyTest 11/11; lint OK; diff-check clean.
- Interrupted run 2n-20261115-023940 actually produced early snapshot at t=1200: 8/8 spawned, 5/8 inside, 8 alive, spawn preserved, crops=74/items=72. World uild/a2n/a2n-20261115-023940/game/DevilRpg-A2-Prueba.
- Delivered world copied to %APPDATA%\.minecraft\saves\DevilRpg-A2-Prueba (16,056,111 bytes; level.dat hash ECA59E08…A9731; LevelName DevilRpg-A2-Prueba; spawn 96,144,-32; 8 labeled attackers IDX1–8). session.lock removed from copy. No pre-existing destination, so no overwrite/backup needed.
- Focused 2n-20261115-024825: 8/8 spawned, 7/8 entered, 1 alive outside at t=6000, 0 inside. C4 FAIL (	rabajadoresReanudados=9/12, profesionalesReanudados=false, jobSite [2,0,0], no casualties). No full 12000 run.
- A2 remains FAIL on inside-survivor and C4; C4 intermittent worker-resume failure persists.

## 2026-11-15 13:58 — Corrected siege criteria; pre-bell playable world delivered

- Criteria correction: attacker deaths are legitimate; inside-survivor at t=12000 is no longer used as the siege-functional failure criterion. Siege questions are spawn/registration, objective retention, approach, wall/access, entry, bell conquest.
- Latest focused 2n-20261115-024825: 8/8 spawned; **7/8 entered** (idx1 t513, idx2 t668, idx6 t650, idx5 t1289, idx3 t1556, idx7 t3306, idx4 t4743). idx8 never entered. Bell destroyed by #282 (verified); deaths at t1155–5443 are normal guard combat. No navigation FAILED for entrants after entry.
- Full 12000 was not rerun under corrected criteria; C4 latest focused = FAIL (9/12 resumed), so no full PASS is claimed.
- New pre-bell snapshot 2n-20261115-031530 at tick 600: 8/8 attackers labeled IDX1–IDX8, bell intact (no DESTRUYO log), shared spawn 96,144,-32 preserved.
- Delivered to C:\Users\Christian\AppData\Roaming\.minecraft\saves\DevilRpg-A2-Prueba (LevelName DevilRpg-A2-Prueba, 15,965,944 bytes, no session.lock). Previous post-bell copy backed up to .a2-backups/DevilRpg-A2-Prueba-20261115-135836.
- Standard launcher profiles use default %APPDATA%\.minecraft; CurseForge Nuvialand is Fabric 1.21.1 and is not the NeoForge instance.
- Tests: gradlew test PASS, AdvanceUnderFirePolicy 11/11, lint OK, diff-check PASS.

## 2026-11-15 14:05 — Pre-bell playable world delivered; siege mechanics demonstrated

- New snapshot 2n-20261115-031530 at tick 600: 8/8 attackers labeled IDX1–IDX8; bell intact (no destroy event); region NBT contains minecraft:bell palette and stone-brick wall palette.
- Delivered to standard launcher %APPDATA%\.minecraft\saves\DevilRpg-A2-Prueba and dev
un\saves\DevilRpg-A2-Prueba; LevelName=DevilRpg-A2-Prueba, spawn 96,144,-32, no session.lock, matching level.dat SHA-256 6B1A331735AB07B6E87E6CC00D20540F4C5B9133671BAED6F408693BB3D27B90.
- Previous post-bell copy backed up at .a2-backups/DevilRpg-A2-Prueba-20261115-135836.
- Standard launcher profiles have no 1.21.1/NeoForge version installed (%APPDATA%/.minecraft/versions lacks them); use the project's NeoForge 21.1.249 client or install that profile. CurseForge Nuvialand is Fabric 1.21.1 and is not the target.
- Latest siege run  24825: 8/8 spawn, 7/8 reach/enter (idx1 t513, idx2 t668, idx6 t650, idx5 t1289, idx3 t1556, idx7 t3306, idx4 t4743); bell destroyed/verified; all deaths t1155–5443 are normal guard combat; idx8 never entrant. C4 latest FAIL (9/12), so no full A2 PASS claimed.
- Tests: gradlew test PASS; AdvanceUnderFirePolicy 11/11; lint OK; diff-check PASS. No combat/navigation/stat changes for acceptance.

## 2026-11-15 14:15 — IDX8/C4 forensics + two diagnostic worlds

- Full report: docs/autonomous-village/2026-11-15-A2-IDX8-C4-FORENSICS.md; continuation: NEXT-SESSION.md.
- A2: IDX8 loops at local target 736,64,575 with BREAK-DELEGADO(Stone), then RECOVERING 689,66,450; distance stays ~85–89, never enters. Other 7/8 entered and died in normal combat; bell verified.
- C4: 9/12 resumed. Failed workers: weaponsmith 254f3367 at 652,62,431 (no site); fisherman f170acc0 at 678,62,436 (site 682,71,572); mason 615e8c86 at 698,62,454 (site 692,71,502). All idle on north shore; C4 intermittent.
- Worlds: DevilRpg-A2-IDX8-Diagnostico and DevilRpg-C4-WorkerResume-Diagnostico in %APPDATA%/.minecraft/saves and
un/saves; hashes match; structural verification only.


## 2026-11-16 — Phase19 BREAK + recovery implementation published

- Base remote HEAD: `8f5a74fb9137abbac0a53dc44c981e81d22f9062`; implementation commit recorded in Phase19 report.
- BREAK planning now validates the predecessor's full AABB/support, target protection/breakability, existing reach and a raycast to the intended block.
- BREAK execution acts from the physical stand cell, never calls `moveTo` on the solid block, verifies air, then replans.
- Failed stand->target edges are fingerprint-excluded (max 32) until geometry changes; alternate approach edges remain searchable.
- Recovery history stores at most 16 physically occupied, valid feet cells. First no-progress failure replans; second may backtrack once to a still-valid prior cell as a tactical objective, preserving the strategic mission. Mission progress rearms the mechanism.
- Added pure policy tests; **not run by ChatGPT**. Harness must fetch this commit first, run Gradle/lint/diff-check, then targeted runtime and A2/C4 acceptance checks. No PASS claimed.

## 2026-11-16 — Phase19 Harness validation

- Synced `14df0115` -> `ecdfaff690824607c8e7f0189a356f1fe030b229` by fast-forward; requested code `f43eb11e` is an ancestor.
- Gradle test PASS, strict aldea lint PASS, diff-check PASS; all five BREAK/recovery policy tests executed.
- Focused diagnostic `a2n-20261116-112413`: 6/8 perimeter, 5/8 strict, C4 PASS [1,0,0].
- No BREAK_STAND_APPROACH / BREAK_EXECUTED_FROM_STAND / BREAK_EDGE_EXCLUDED / NAV_BACKTRACK runtime events; direct BREAK behavior remains BLOCKED.
- Report: docs/autonomous-village/2026-11-16-PHASE19-HARNESS-VALIDATION.md. A2 remains OPEN; no 12k.

## 2026-11-16 — Phase19 BREAK graph-state runtime validation

- Synced `289406f6` -> `d440b3e7` (contains implementation `6d5dc7b1`) by fast-forward.
- Static PASS: Gradle, strict lint, diff-check, diagnostics compile. New tests executed: graph-state 7, route-policy 11, attack-position 7.
- `break-runtime` fixture `a2n-20261116-160714` returned **INVALIDO**: both production planner routes empty (`breakTargetFound=false`), `encolados=9`, `exp=10/512`, `rechazadasPorNodoNoPisable=42`. No BREAK/retry/backtrack events.
- Harness did not change code. Candidate LOS/aim defect returned to ChatGPT. A2 remains OPEN; no 12k.
- Report: docs/autonomous-village/2026-11-16-PHASE19-BREAK-RUNTIME-INVALID.md.

## 2026-11-16 — Phase19 LOS correction runtime

- Synced `1e25b777` -> `76d3466c` by fast-forward; LOS source `9200ac31`.
- Static PASS: Gradle, strict lint, diff-check, diagnostics compile.
- `break-runtime` `a2n-20261116-163239`: **FAIL** (fixture timeout labelled BLOCKED). Both plans contain BREAK and LOS hits `697/737,184,568`, but mobs never move from `696/736,184,568` to stand `696/736,184,567`; one-node path marked done, `retryCalls=0`, no target air.
- Harness did not change production code. Report: docs/autonomous-village/2026-11-16-PHASE19-BREAK-LOS-RUNTIME-FAIL.md. A2 remains OPEN; no 12k.


## 2026-11-16 — Phase19 BREAK adjacent stand approach correction

Harness run `a2n-20261116-163239` is a behavioral FAIL: planner routes and LOS are valid, but `moveTo` returns a completed one-node path for the adjacent stand. The mob never physically occupies the stand and the BREAK actuator is never called.

ChatGPT published `11be611d90c4d65772813550c2a365a524ee5147` in `NavExecutor.ejecutarBreakDesdePosicionDeAtaque`. When navigation is already done while the mob is outside the exact stand, the executor now uses the existing bounded adjacent nudge (`NavAdjacentApproachPolicy` + `MoveControl.setWantedPosition`), only if distance <=2, the AABB fits and the stand has support. Exact stand occupancy is still required. No cooldown, reach, budget, LOS, collision or acceptance criteria changed.

New trace: `BREAK_STAND_NUDGE`. Detailed report: `2026-11-16-PHASE19-BREAK-STAND-APPROACH-FIX.md`.

Status: **PENDING HARNESS**. ChatGPT has not run static validation or runtime on this correction. Harness must fetch exact current branch HEAD, preserve local artifacts/worlds, run tests/lint/diff-check/diagnostics compile and then execute a new disposable `break-runtime`. Validate both targets become air, actuator events, exactly 40 ticks between failed first attempt and retry, and strategic mission resumption. A2 remains OPEN; no 12k until five consecutive strict 8/8 runs. C4 save/reload remains OPEN.

## 2026-11-16 — Phase19 BREAK stand nudge runtime

- Synced `d0f9c7a5` -> `0d8fc521` by fast-forward; production fix `11be611d`.
- Static PASS: Gradle, strict lint, diff-check, diagnostics compile.
- `break-runtime` `a2n-20261116-172549`: nudge emitted, both mobs reach exact stands, both panes air, retry delta exactly 40, success mission resumed.
- Fixture closes at retry-air tick before the retry mob moves (`x=736`, target `x=737`), so `retryMissionResumed=false` is fixture acceptance timing, not a nudge/BREAK failure.
- Report: docs/autonomous-village/2026-11-16-PHASE19-BREAK-STAND-NUDGE-RUNTIME.md. A2 remains OPEN; no 12k.


## 2026-11-16 — Phase19 BREAK retry fixture timing correction

Harness run `a2n-20261116-172549` confirmed the stand nudge, exact stand occupancy, both BREAK target-air results and exactly 40 ticks between the first unverified actuator and retry. Scenario A resumed its strategic mission. The only failure was that the fixture evaluated Scenario B mission progress in the same tick that the retry actuator destroyed the block.

ChatGPT changed only `src/main/java/com/chipoodle/devilrpg/debug/A2NavHarness.java` in commit `4c3f446aeaa893db7ff7bcfc1c5f690f94e37332`: retry mission-progress evaluation now starts only after `now > breakRetrySecondTick`, and the fixture allows up to 20 ticks after destruction for the same objective + physical-progress predicate. If it still does not resume by the deadline, the fixture reports FAIL. Production source is unchanged.

Detailed report: `2026-11-16-PHASE19-BREAK-RETRY-FIXTURE-TIMING.md`.

Status: **PENDING HARNESS**. Fetch and validate exact current HEAD, run Gradle tests, strict lint, diff-check and diagnostics compile, then execute a new disposable `break-runtime`. Require both targets air, exactly 40 ticks, and both mission-resumption flags. Preserve all artifacts and original worlds. A2 remains OPEN; no 12k until five consecutive strict 8/8 runs. C4 save/reload remains OPEN.

## 2026-11-16 — Phase19 BREAK retry runtime

- Synced `81a3b2f1` -> `08cf0e8c` by fast-forward.
- Static PASS: Gradle, strict lint, diff-check, diagnostics compile.
- `break-runtime` `a2n-20261116-173828`: both targets air, retry exactly 40 ticks, success mission resumed; retry `MISSION_RESUMED` false after 20 ticks because mob at x=737/target x=737 but moving toward 738/739.
- Fixture acceptance timing remains; no production change by Harness. Report: docs/autonomous-village/2026-11-16-PHASE19-BREAK-RETRY-RUNTIME-FAIL.md. A2 remains OPEN; no 12k.

## 2026-11-16 — Phase19 BREAK success/retry COMPLETO

- Synced `d7486315` -> `8b389672` by fast-forward; code `8f2b9138`.
- Static PASS: Gradle, strict lint, diff-check, diagnostics compile.
- `break-runtime` `a2n-20261116-174648` COMPLETO: both targets air, retryCalls=2, delta=40, success mission resumed, retry mission resumed at x=738 after 23 ticks.
- Independent `BREAK_EDGE_EXCLUDED` and `NAV_BACKTRACK` fixtures still required; not executed in this run.
- Report: docs/autonomous-village/2026-11-16-PHASE19-BREAK-RETRY-PASS.md. A2 remains OPEN; no 12k.

## 2026-11-16 — Phase19 BREAK exclusion + backtrack runtime

- Synced `3776d463` -> `7e7ab1fe` by fast-forward.
- Static PASS: Gradle, strict lint, diff-check, diagnostics compile; NavRecoveryControllerTest 10 assertions.
- `break-edge-excluded` `a2n-20261116-180242`: **COMPLETO**; one fingerprint exclusion, 40-tick retry, alternative BREAK, both blocks solid, mission preserved.
- `nav-backtrack` `a2n-20261116-180555`: **FAIL**; selected 937 from 939, stopped at 938 because generic arrival tolerance cleared tactical objective before exact return; mission not resumed.
- Report: docs/autonomous-village/2026-11-16-PHASE19-EXCLUSION-BACKTRACK-RUNTIME.md. A2 remains OPEN; no 12k.


## 2026-11-16 — Phase19 backtrack exact-arrival correction (PENDING HARNESS)

- Previous run `a2n-20261116-180555`: backtrack selected 937 from 939 but generic arrival tolerance cleared it at 938; no physical return and no mission resumption.
- ChatGPT published exact-cell arrival gate; source checkpoint `889072d235a44d0efc2de7ad955333b39b1d8b03`. Ordinary tactical arrival behavior and all budgets/cooldowns unchanged. Added pure policy regression assertions and `BACKTRACK_PROXIMITY_SUPPRESSED` trace.
- Static and runtime validation are pending Harness. Validate exact live HEAD with Gradle tests, strict lint, diff-check, diagnostics compile, then disposable `nav-backtrack` only.
- Required: one selection, physical occupancy of the selected cell, mission resumed, strategic mission preserved, history ≤16, no teleport.
- `BREAK_EDGE_EXCLUDED` remains PASS. A2 OPEN; no full 12k until five consecutive strict 8/8; C4 save/reload OPEN.

## 2026-11-16 — Phase19 NAV_BACKTRACK exact arrival runtime

- Synced `9a5d075d` -> `e2fe0873` by fast-forward.
- Static PASS: Gradle, strict lint, diff-check, diagnostics compile; three new NavArrivalPolicy backtrack assertions and NavRecoveryControllerTest 10 passed.
- `nav-backtrack` `a2n-20261116-182234`: **FAIL**. BACKTRACK_PROXIMITY_SUPPRESSED works at distSqr=1.935, but mob stays at 938 with completed route to 937; no physical step/mission resume.
- Missing adjacent nudge/exact-step for recoveryBacktrackObjective. Report: docs/autonomous-village/2026-11-16-PHASE19-BACKTRACK-EXACT-ARRIVAL-FAIL.md. A2 OPEN; no 12k.


## 2026-11-16 — Phase19 backtrack route-cursor + adjacent nudge correction (PENDING HARNESS)

- Previous run `a2n-20261116-182234`: exact objective arrival gate worked, but WALK route node `937` was still consumed by generic waypoint tolerance at `938`; cursor reached idx=2 and no nudge ran.
- ChatGPT published checkpoint `cc817c6314d2b2055dfbba578c5565e3bff9fedf`: exact-cell gate now also applies inside `nodoAlcanzado()`, preserving the active WALK node until physical occupancy. Existing adjacent nudge helper then runs when navigation is done, guarded by Manhattan distance, AABB fit and support. Added two diagnostic trace events and pure policy assertions.
- Static/runtime checks are pending Harness. Validate exact live HEAD and run only disposable `nav-backtrack` after static checks. Require exact physical occupancy, one backtrack selection, mission resumed, history <=16, no teleport.
- A2 OPEN; no full 12k before five consecutive strict 8/8; C4 save/reload OPEN.

## 2026-11-16 — Phase19 NAV_BACKTRACK exact arrival PASS

- Synced `58cb27aa` -> `fb93541e` by fast-forward; test commit `cc817c63`.
- Static PASS: Gradle, strict lint, diff-check, diagnostics compile; NavArrivalPolicy cursor-occupancy assertions and NavRecoveryControllerTest 10 passed.
- `nav-backtrack` `a2n-20261116-185434`: **COMPLETO**. Selected 937, adjacent nudge from 938, physical return, mission resumed tick103, history6, maxStep0.114, one backtrack, no teleport.
- BREAK success/retry, BREAK_EDGE_EXCLUDED and NAV_BACKTRACK fixtures individually validated. A2 remains OPEN; no 12k.
- Report: docs/autonomous-village/2026-11-16-PHASE19-NAV-BACKTRACK-EXACT-ARRIVAL-RESULT.md.

## 2026-11-16 — A2 strict siege gate run 1

- Baseline SHA `2d47d628` (already current). Run `a2n-20261116-190555`: 8/8 spawn, 5/8 perimeter, 5/8 strict, C4 PASS [2,0,0].
- Strict entrants: idx1 558, idx2 667, idx3 1062, idx5 702, idx6 649. Non-entrants idx4/7/8, all alive.
- Terminal failures: idx8 no valid local waypoint/budget (t3411), idx7 BUILD no-progress budget (t4209), idx4 replans 8/8 + DROP rejections (t5147).
- Gate 0/5 consecutive; full 12k not run. Report: docs/autonomous-village/2026-11-16-A2-STRICT-GATE-RUN1-FAIL.md.

## 2026-11-16 — A2 Run 1 forensic extract

- Read-only extraction from `a2n-20261116-190555`; no runtime, no production changes.
- IDX4/IDX8 shared code defect confirmed: route nodes use Step.state instead of Step.feet; DROP node y78 while mob at y77 gives dy=1 rejection.
- IDX7: exp=901/900 on 10/10 attempts, BUILD-FALLIDO, final full plan summary not persisted.
- IDX8: 81 global front waypoints, 0/64 valid local, A2_LOCAL_STAIR_WRITE INC_FAIL NO_LOCAL_OBJECTIVE.
- Report: docs/autonomous-village/2026-11-16-A2-RUN1-FORENSIC-EXTRACT.md. A2 remains OPEN; no 12k.


## 2026-11-16 — A2 DROP route-node feet correction (PENDING HARNESS)

- Forensic source: `a2n-20261116-190555`, SHA `2d47d628724a677269e1c3d895759154f56a52c9`.
- Confirmed IDX4/IDX8 defect: local and global route reconstruction used graph state Y for DROP instead of validated feet/landing Y.
- ChatGPT added `NavRouteNodePolicy` and applied it to complete global routes, partial/frontier global routes and local A* reconstruction. DROP now uses `(state.x, Step.feet, state.z)`.
- BREAK retains stand position in `Node.pos` and solid target in `Node.actionPos`; other transitions retain canonical state.
- Added `NavRouteNodePolicyTest` with 6 assertions and registered it in `policyTest`.
- Commits: `866d8169` (policy), `38a15bb7` (production reconstruction), `cdf4c9f5` (test), `b19f413c` (test registration).
- Report: `docs/autonomous-village/2026-11-16-A2-DROP-ROUTE-FEET-FIX.md`.
- ChatGPT did not execute tests, lint, diff-check, diagnostics compile or runtime. **PENDING HARNESS** on exact live HEAD.
- IDX7 BUILD failure/local 900-expansion exhaustion is intentionally deferred until the DROP correction is measured. No budget, collision, safe-drop or acceptance criteria were weakened.
- Next: Harness validates static checks, then reruns A2 Run 1 only. Run 2 is forbidden unless Run 1 reaches 8/8 strict. Five consecutive 8/8 strict runs remain the gate before full 12k.
- A2 OPEN; C4 save/reload OPEN; original worlds and previous run artifacts remain protected.

## 2026-11-16 — A2 Run 1 after DROP-feet correction

- Synced `bd1e543f` -> `5604ed03` by fast-forward; confirmed commits 38a15bb7/cdf4c9f5/b19f413c.
- Static PASS including NavRouteNodePolicyTest 6 assertions, NavArrivalPolicy, lint and diagnostics compile.
- A2 Run 1 `a2n-20261116-195651`: FAIL 5/8 strict, 5/8 perimeter, C4 PASS [1,0,0].
- IDX4 unchanged: mob at 596,77,498 below landing 597,78,499; dy=1 DROP rejections, replans 8/8. IDX7 exp=901/900 10/10; IDX8 no local waypoint/global budget.
- Report: docs/autonomous-village/2026-11-16-A2-RUN1-DROP-FEET-FAIL.md. A2 OPEN; no 12k.


## 2026-11-17 — A2 IDX4 physical DROP take-off recovery correction (PENDING HARNESS)

- Runtime evidence `a2n-20261116-195651` showed IDX4 at `596,77,498` with landing `597,78,499` (dy=1).
- Source diagnosis: `origenCompatible` accepted +/-1 Y, so the executor treated a mob one block below its planned take-off as already compatible. The subsequent DROP validation rejected the landing as above the mob, and route invalidation/replanning repeated without issuing the move back to the take-off.
- Added `origenFisicamenteAlcanzado`: horizontal tolerance remains <=1, but Y must equal the planned take-off Y. Both executor decision points now use this stricter physical-occupancy predicate.
- Added `NavDropTakeoffPolicyTest` (5 assertions) and registered it in `policyTest`.
- Commits: `199d905d` policy, `88182bcc` executor, `21f31149` test, `de0ff4d5` registration.
- Report: `docs/autonomous-village/2026-11-17-A2-IDX4-DROP-TAKEOFF-RECOVERY-FIX.md`.
- ChatGPT did not execute tests, lint, diff-check, diagnostics compile or runtime. **PENDING HARNESS** on exact live HEAD.
- Harness: static checks, then A2 Run 1 only. Capture command to return to planned take-off Y, exact Y occupancy, and the next DROP outcome. Do not bypass the height guard.
- IDX7 BUILD/900-expansion and IDX8 invalid-local-waypoint remain separate and untouched. No Run 2 unless Run 1 reaches 8/8 strict; no full 12k until five consecutive 8/8 strict runs. A2 OPEN; C4 save/reload OPEN.

## 2026-11-16 — A2 Run 1 DROP take-off recovery

- Synced `c03a61e1` -> `6d294c1d` by fast-forward; commits 199d905d/88182bcc/21f31149/de0ff4d5.
- Static PASS incl NAV_DROP_TAKEOFF_POLICY_TEST 5 assertions, lint and diagnostics compile.
- A2 Run 1 `a2n-20261116-201759`: FAIL 4/8 strict, 5/8 perimeter, C4 PASS [1,0,0].
- IDX4 DROP is route index0: origenPlan null, no ACERCARSE-ORIGEN-DROP, mob stays y77 below y78; dy=1 repeated. IDX7/IDX8 unchanged.
- Report: docs/autonomous-village/2026-11-16-A2-RUN1-DROP-TAKEOFF-FAIL.md. A2 OPEN; no 12k.

## 2026-11-17 — A2 IDX4 reject non-descending DROP edge (PENDING HARNESS)

- Harness run `a2n-20261116-201759` on `6d294c1d`: 4/8 strict, 5/8 perimeter. IDX4 first route node was DROP at routeIndex=0, so no predecessor/origenPlan existed; mob `596,77,498`, landing `597,78,499`, dy=1.
- Source diagnosis: local planning starts from `mob.blockPosition()` and initializes `piesDesde=start.getY()`. `validarArista()` allowed a DROP whose `piesHasta` was equal to or above `piesDesde` as long as the generic vertical bound passed. This is an impossible DROP edge, not a missing recovery origin. `plannedFrom` would reproduce the same Y=77 source and cannot make the Y=78 landing a descent.
- Added `NavDropTransitionPolicy.descensoFisicoValido(takeoffFeet, landingFeet)` and reject `DROP` edges unless landing feet are strictly below source feet, before A* accepts the edge. Added optional `DROP_REJECTED_NON_DESCENDING` trace.
- Extended `NavDropTakeoffPolicyTest` from 5 to 9 assertions. Commits: `a4a4fd29` policy, `cd2024d0` planner, `865f9229` test.
- Report: `docs/autonomous-village/2026-11-17-A2-IDX4-NON-DESCENDING-DROP-FIX.md`.
- ChatGPT did not execute tests, lint, diff-check, diagnostics compile or runtime. **PENDING HARNESS** on exact live HEAD.
- Harness static validation, then A2 Run 1 only. Capture source feet, candidate, landing feet, rejected invalid DROP and alternative route. IDX7/IDX8 remain independent and untouched. No Run 2 unless 8/8 strict; no full 12k before five consecutive 8/8 strict runs. A2 OPEN; C4 save/reload OPEN.
## 2026-11-16 — A2 Run 1 non-descending DROP fix

- Synced `868f3f63` -> `2214366a` by fast-forward.
- Static PASS incl NAV_DROP_TAKEOFF_POLICY_TEST 9, NAV_ROUTE_NODE 6, lint and diagnostics compile.
- A2 Run 1 `a2n-20261116-211919`: FAIL 5/8 strict, 5/8 perimeter, C4 PASS [1,0,0].
- IDX4 unchanged: DROP 597,78,499 from 596,77,498, dy=1, 24 failures; no non-descending rejection/recovery event for its UUID. IDX7/IDX8 unchanged.
- Report: docs/autonomous-village/2026-11-16-A2-RUN1-NON-DESCENDING-DROP-FAIL.md. A2 OPEN; no 12k.


## 2026-11-17 — A2 IDX4 first-node DROP origin fix (PENDING HARNESS)

- Harness on `2214366a`: static PASS (DROP policy 9, route-node policy 6), A2 Run 1
  `a2n-20261116-211919`: FAIL 5/8 strict, 5/8 perimeter. IDX4 remains at
  `596,77,498` with DROP landing `597,78,499`, dy=+1, routeIndex=0.
- Source inspection: accepted route installation records `plannedFrom = mob.blockPosition()`.
  DROP executor resolved `origenPlan` only from the previous route node when routeIndex > 0,
  leaving the first DROP without an origin. For index 0, the recorded route start is the exact
  predecessor; for later nodes, the immediate previous node remains authoritative.
- Added `NavDropTransitionPolicy.origenPlanificado(routeIndex, routeStart, previousNode)`.
  Updated `NavExecutor` to use it and emit `DROP_TAKEOFF_ORIGIN_RESOLVED` for index 0.
  Existing exact-Y physical-origin guard and all landing/safety checks remain unchanged.
- Added three pure assertions; `NAV_DROP_TAKEOFF_POLICY_TEST` expected count is now 12.
  Existing test registration is unchanged.
- Commits: `b763b112` policy, `2518d703` tests, `183b7667` executor,
  `bc38d43a` report.
- Report: `docs/autonomous-village/2026-11-17-A2-IDX4-FIRST-NODE-DROP-ORIGIN-FIX.md`.
- No tests, lint, compile, or runtime were executed by ChatGPT. **PENDING HARNESS** on exact HEAD.
- Harness must capture routeStart/plannedFrom, live position, landing, resolved origin, recovery command,
  physical arrival at origin, and final DROP result. Static PASS first; A2 Run 1 only.
- IDX7/IDX8 remain independent and untouched. No Run 2 unless 8/8 strict; no full 12k until
  five consecutive 8/8 strict runs. A2 OPEN; C4 save/reload OPEN.

## 2026-11-16 — A2 Run 1 first-node DROP origin recovery

- Synced `31923d0f` -> `b73ca2de` by fast-forward.
- Static PASS incl NAV_DROP_TAKEOFF_POLICY_TEST 12, NAV_ROUTE_NODE 6, lint and diagnostics compile.
- A2 Run 1 `a2n-20261116-213836`: FAIL 5/8 strict, 5/8 perimeter, C4 PASS [1,0,0].
- IDX4 origin resolves 589,96,522 from live589,93,522; ACERCARSE-ORIGEN-DROP emitted but one-node path, no ascent, physical origin not reached. IDX7/IDX8 unchanged.
- Report: docs/autonomous-village/2026-11-16-A2-RUN1-FIRST-NODE-DROP-FAIL.md. A2 OPEN; no 12k.


## 2026-11-17 — A2 IDX4 executable vertical take-off recovery (PENDING HARNESS)

- Harness run `a2n-20261116-213836` on `b73ca2de`: static PASS (DROP policy 12, route-node 6);
  A2 Run 1 FAIL 5/8 strict, 5/8 perimeter. IDX4 resolved take-off `589,96,522` from live
  `589,93,522`, landing `589,95,521`, but vanilla PathNavigation returned a one-node path at
  the current cell and movement delta 0. Physical origin was not reached.
- Root cause: same-column vertical `moveTo` was not executable through vanilla PathNavigation.
- Added bounded recovery via the existing `NavPlanner.plan` from live position to exact take-off.
  The temporary route must be complete and may contain only WALK/STEP_UP/JUMP_UP. DROP, BREAK,
  BRIDGE, and BUILD are rejected. No direct vertical impulse, teleport, block placement, or
  destruction is used.
- The original DROP route/cursor is suspended and restored only after physical take-off occupancy
  at exact Y with support and clearance. Recovery waypoints require exact cell occupancy, support,
  and fit. STEP_UP uses existing bounded adjacent nudge; JUMP_UP reuses existing jump actuator.
- If planning fails, route stalls, or route is incomplete, recovery fails closed and the original
  mission is replanned from the live position. Existing budgets and safety predicates unchanged.
- Added `NavDropTransitionPolicy.rutaAscensoOrigenSegura` and four assertions;
  `NAV_DROP_TAKEOFF_POLICY_TEST` expected total: 16. Existing test registration unchanged.
- Commits: `df3b9e46` policy, `ebeda4de` tests, `2cc3aa50` executor,
  `d79189aa` stalled/oscillating cleanup, `d7056617` policy comments,
  `800329f6` executor comments, report `75b4a827`.
- Report: `docs/autonomous-village/2026-11-17-A2-IDX4-VERTICAL-TAKEOFF-RECOVERY-FIX.md`.
- ChatGPT did not run tests, lint, compile, or Minecraft. **PENDING HARNESS** on exact current HEAD.
- Harness: static checks first; then A2 Run 1 only. Capture complete auxiliary route, transitions,
  physical occupancy/support at each waypoint, jump outcome if used, take-off arrival, restoration
  of the original DROP cursor, and final physical landing.
- IDX7/IDX8 remain independent and untouched. No Run 2 unless 8/8 strict; no full 12k until five
  consecutive 8/8 strict runs. A2 OPEN; C4 save/reload OPEN.

## 2026-11-16 — A2 Run 1 vertical take-off recovery

- Synced `b6b398a8` -> `38a4b52e` by fast-forward.
- Static PASS incl NAV_DROP_TAKEOFF_POLICY_TEST 16, NAV_ROUTE_NODE 6, lint and diagnostics compile.
- A2 Run 1 `a2n-20261116-225217`: FAIL 5/8 strict, 5/8 perimeter, C4 PASS [1,0,0].
- IDX4 accepted STEP_UP-only recovery route but stalled at 588,104,521 vs takeoff588,107,520; later plans empty at 901/900; construction exhausted. IDX7/IDX8 unchanged.
- Report: docs/autonomous-village/2026-11-16-A2-RUN1-VERTICAL-TAKEOFF-FAIL.md. A2 OPEN; no 12k.


## 2026-11-17 — A2 IDX4 guarded STEP_UP execution + expansion budget fix (PENDING HARNESS)

- Previous Run 1 `a2n-20261116-225217` on `38a4b52e`: FAIL 5/8 strict. IDX4's accepted one-node STEP_UP recovery route stalled below take-off; subsequent recovery searches reported 901/900.
- Added `NavStepUpRecoveryPolicy`: natural JumpControl + MoveControl assist only for an adjacent one-block climb with blocked lower step, clear headroom, destination fit and support. Same-column and multi-block ascent are rejected. Exact physical occupancy/support/fit remain mandatory.
- Added `NavExpansionBudgetPolicy`; planner checks before increment, so the hard 900 limit cannot execute expansion 901. No budget increase.
- Extended `NavDropTakeoffPolicyTest` to 25 assertions. Expected `NAV_ROUTE_NODE_POLICY_TEST` remains 6.
- Production code checkpoint before handoff documentation: `491b7d0170501e9d86433a52d2703395a4029b06`.
- Report: `docs/autonomous-village/2026-11-17-A2-IDX4-STEP-UP-EXECUTION-FIX.md`.
- ChatGPT has not run Gradle/lint/compile/runtime. **PENDING HARNESS** on exact live HEAD. Static first, then A2 Run 1 only. IDX7/IDX8 unchanged; no Run 2 unless 8/8 strict; no full 12k until five consecutive 8/8 strict runs. C4 save/reload OPEN.

## 2026-11-17 — A2 Run 1 STEP_UP assist

- Synced `ed17b493` -> `7aed2c68` by fast-forward; production491b7d01.
- Static PASS incl NAV_DROP_TAKEOFF_POLICY_TEST 25, NAV_ROUTE_NODE 6, lint and diagnostics compile.
- A2 Run 1 `a2n-20261117-001624`: FAIL 4/8 strict, 5/8 perimeter, C4 PASS [1,0,0].
- IDX4 assist emitted (567,121 -> 566,122, support/fit true) but mob stalled at567,119; no REACHED, no 901/900. IDX7/IDX8 unchanged.
- Report: docs/autonomous-village/2026-11-17-A2-RUN1-STEP-UP-ASSIST-FAIL.md. A2 OPEN; no 12k.

## 2026-11-17 — A2 Run 1 grounded take-off recovery

- Synced `9df03028` -> `b3064596` by fast-forward; production190bb657.
- Static PASS incl NAV_DROP_TAKEOFF_POLICY_TEST 32, NAV_ROUTE_NODE 6, lint and diagnostics compile.
- A2 Run 1 `a2n-20261117-020800`: FAIL 5/8 strict, 5/8 perimeter, C4 **FAIL** [0,0,0].
- IDX4 only WAIT_GROUNDED (onGround=false); no accepted route/assist/REACHED; final construction exhausted. No 901/900. IDX7/IDX8 unchanged.
- Report: docs/autonomous-village/2026-11-17-A2-RUN1-GROUNDED-RECOVERY-FAIL.md. A2 OPEN; no 12k.


## 2026-11-17 — IDX4 bounded airborne landing anchor (PENDING HARNESS)

El Run 1 `a2n-20261117-020800` probó `b3064596`: FAIL 5/8 strict. IDX4 quedó en WAIT_GROUNDED; un evento tuvo feetValid/support/fits true con onGround=false. Se añadió estabilización horizontal limitada con MoveControl hacia el centro de esa celda, manteniendo gravedad y sin planificar/saltar hasta que onGround sea true. Telemetría agrega velocidad y landingAnchor. Test esperado: NAV_DROP_TAKEOFF_POLICY_TEST 36; NAV_ROUTE_NODE 6. Informe: `2026-11-17-A2-IDX4-LANDING-ANCHOR-FIX.md`. PENDING HARNESS.

C4 `assignmentsClean=false` sigue FAIL independiente; este cambio no altera C4 ni su criterio. IDX7/IDX8 siguen intactos. A2 OPEN; no Run 2 hasta 8/8 estricto en Run 1; no 12k hasta cinco corridas consecutivas 8/8 estricto.

## 2026-11-17 — A2 Run 1 landing anchor

- Synced `0e66984c` -> `f32c32a4` by fast-forward; production559ba6e3.
- Static PASS incl NAV_DROP_TAKEOFF_POLICY_TEST 36, NAV_ROUTE_NODE 6, lint and diagnostics compile.
- A2 Run 1 `a2n-20261117-101833`: FAIL 5/8 strict, 5/8 perimeter, C4 PASS [1,0,0].
- IDX4 grounded at593.51,87,507.96 but feetValid=false support=false fits=true, landingAnchor=NONE; no accepted route/assist/reached; replans8/8. IDX7/IDX8 unchanged.
- Report: docs/autonomous-village/2026-11-17-A2-RUN1-LANDING-ANCHOR-FAIL.md. A2 OPEN; no 12k.

## 2026-11-17 — IDX4 grounded-invalid forensic

- Read-only audit at f0be2dac; no A2 run, no production changes.
- Root cause: AABB at 593.51,87,507.96 spans z507.66-508.26 and rests on cobblestone (593,86,508), while blockPosition/support checks use (593,87,507) below (593,86,507) air.
- onGround=true, feetValid=false, support=false, fits=true (narrow cellBox); canStartFrom rejects and shouldStabilizeLanding is inapplicable.
- Valid shortest recovery candidate: (593,87,508), horizontal WALK +0.54 z, no jump/teleport.
- Report: docs/autonomous-village/2026-11-17-IDX4-GROUNDED-INVALID-FORENSICS.md. A2 OPEN; no 12k.

## 2026-11-17 — AABB source recovery static gate BLOCKED

- Synced c67e0e8a -> 1e65c024 by fast-forward; production b02affb1.
- gradlew test FAILED in compileTestJava: NavDropTakeoffPolicyTest uses BlockPos without import net.minecraft.core.BlockPos; 11 cannot-find-symbol errors, lines 60-79.
- lint PASS, diff-check PASS, compileJava diagnostics PASS. No test mains executed; A2 not run.
- Report: docs/autonomous-village/2026-11-17-A2-RUN1-AABB-SOURCE-RECOVERY-RESULT.md. A2 OPEN; no 12k.


## 2026-11-17 — test compile blocker corrected (PENDING HARNESS)

- Harness reported `compileTestJava` failure on tested SHA `1e65c0242fc8058775eb2ab4687ccd3811fa42ad`: missing `net.minecraft.core.BlockPos` import in `NavDropTakeoffPolicyTest.java`.
- ChatGPT added the import only; no production source or acceptance criteria changed.
- Commit: `c75165c2135cccbfcc3eddd40abe09adce6766e8`.
- Verified in `build.gradle`: `NavDropTakeoffPolicyTest`, `NavSourceCellPolicyTest` and `NavRouteNodePolicyTest` are all registered in `policyTest`.
- Harness must sync this exact HEAD and rerun static checks. No A2 runtime unless every static gate passes. A2 remains OPEN; Run 2 and 12k remain prohibited by existing gates.

## 2026-11-17 — Phase 21 AABB source recovery

- Synced 438655f4 -> 77b635d4 by fast-forward; production b02affb1.
- Static PASS: NAV_SOURCE_CELL 10, NAV_DROP_TAKEOFF 40, NAV_ROUTE_NODE 6, lint and diagnostics compile.
- A2 Run 1 `a2n-20261117-111418`: FAIL 5/8 strict, 5/8 perimeter, C4 PASS [2,0,0].
- IDX4 131e44bf: source candidate 596,77,499; snap reached 596.504,77,499.310 (center 0.19 short); feet/support/AABB true.
- Recovery A* rejected: from 596,77,499 to takeoff 596,79,498, route empty, exp 900/900. No RECOVERY_REACHED; original DROP command/start but no DROP_DONE/cursor advance.
- Report: docs/autonomous-village/2026-11-17-A2-RUN1-AABB-SOURCE-RECOVERY-PHASE21.md. A2 OPEN; no 12k.


## 2026-11-17 — IDX4 exact bounded recovery A* (PENDING HARNESS)

- Phase 21 established that source snap succeeds but the old local recovery search returned empty at 900/900; see `2026-11-17-A2-RUN1-AABB-SOURCE-RECOVERY-PHASE21.md`.
- New `NavPlanner.planExact` uses the existing validated global A* core, requires exact state + feet Y at take-off, bounds horizontal radius to 4 and vertical envelope to 3, and keeps the existing 900 expansion cap.
- Exact recovery graph rejects BREAK/BUILD/BRIDGE and multi-block DROP edges. Recovery route policy requires the final waypoint to equal take-off and checks WALK=0, STEP_UP=+1, JUMP_UP=+2, DROP=-1 (at most one).
- Failed auxiliary planning no longer destroys the original route/cursor/`plannedFrom`; retry is cooldown-bounded. Successful restoration emits `DROP_TAKEOFF_RECOVERY_ROUTE_RESTORED`.
- Source snap retains the 0.20 radial tolerance; Phase 21's 0.19 offset is within it and all physical predicates passed.
- Fix report: `2026-11-17-IDX4-EXACT-RECOVERY-ASTAR-FIX.md`. Expected DROP policy test total: 43.
- **PENDING HARNESS** on exact current HEAD. Static checks first, then A2 Run 1 only. A2 OPEN; no Run 2 unless 8/8 strict; no 12k until five consecutive 8/8 strict. IDX7/IDX8 unchanged; C4 save/reload OPEN.

## 2026-11-17 — Phase 22 exact bounded recovery A*

- Synced 1c9c477e -> c17459b7 by fast-forward.
- Static PASS: NAV_SOURCE_CELL 10, NAV_DROP_TAKEOFF 43, NAV_ROUTE_NODE 6, lint and diagnostics compile.
- A2 Run 1 `a2n-20261117-113750`: FAIL 5/8 strict, 5/8 perimeter, C4 PASS [1,0,0].
- IDX4 af70fc14: 39 exact-goal rejections, hitBudget=false, best route len1 JUMP_UP ending589,95,521 vs takeoff589,96,522; no accepted/restored/reached.
- Original DROP active landing589,95,521 not completed; latest DROP_DONE is prior-cycle589,93,522.
- Report: docs/autonomous-village/2026-11-17-A2-RUN1-EXACT-BOUNDED-RECOVERY-PHASE22.md. A2 OPEN; no 12k.

## 2026-11-17 — A2 Run 1 Phase 23 exact-edge diagnostic

- Synced 00760c5f -> 69f066cc by fast-forward.
- Static PASS: NAV_SOURCE_CELL 10, NAV_DROP_TAKEOFF 43, NAV_ROUTE_NODE 6.
- A2 Run 1 `a2n-20261117-122621`: FAIL 5/8 strict, 5/8 perimeter, C4 PASS [1,0,0].
- IDX4 7460873e: DROP_TAKEOFF_EXACT_EDGE_DIAG from589,95,521 candidate589,95,522 kind=DROP support=false goal589,96,522 feetSupport=false rejection=DESNIVEL; no STEP_UP.
- Current landing589,95,521: no DROP_DONE, no cursor advance. DROP_DONE/advance at589,93,522 belongs to prior cycle.
- Report: docs/autonomous-village/2026-11-17-A2-RUN1-PHASE23-EDGE-DIAG-RESULT.md. A2 OPEN; no 12k.


## 2026-11-17 — IDX4 unsupported DROP take-off guard (PENDING HARNESS)

- Phase 23 proved planned take-off `589,96,522` had no support; landing `589,95,521` never completed. The mob later stood at supported `589,93,522`.
- Source inspection found that coordinate-only `origenFisicamenteAlcanzado` could treat an unsupported/airborne position as a take-off.
- Runtime DROP admission now requires grounded + valid feet + support + real AABB fit. The planned take-off cell itself must also be valid, supported, and fit at cell center.
- If planned take-off is unsupported, DROP is refused. The executor waits during the fall; after a valid supported landing, it discards the stale DROP route/global cache and replans from the live supported source.
- Added traces `DROP_TAKEOFF_UNSUPPORTED_WAIT` and `DROP_TAKEOFF_UNSUPPORTED_REPLAN`; `describirDescenso` uses the same physical-origin predicate.
- Four new policy assertions; expected DROP test total 47.
- Report: `2026-11-17-IDX4-UNSUPPORTED-TAKEOFF-REPLAN-FIX.md`.
- Implementation checkpoint: `c17ec47e7277a687fa428841d64ca8c8089e68c1`; handoff doc commit: `5c3a7034b0b01ea1bc01d1e0ab48aa41688e52b2`.
- Harness static validation is pending. Run A2 Run 1 only if static passes. No Run 2 unless 8/8 strict; no 12k until five consecutive 8/8 strict.
- A2 OPEN; C4 last PASS [1,0,0], save/reload OPEN; IDX7/IDX8 independent. No budgets or safety predicates relaxed.

## 2026-11-17 — A2 Run 1 Phase 24 unsupported take-off

- Synced 8d01b941 -> 37c0aa70 by fast-forward.
- Verified policy admission and DROP_TAKEOFF_UNSUPPORTED_WAIT/REPLAN present.
- Static PASS: NAV_SOURCE_CELL 10, NAV_DROP_TAKEOFF 47, NAV_ROUTE_NODE 6.
- A2 Run 1 `a2n-20261117-142016`: FAIL 1/8 strict, 1/8 perimeter, C4 PASS [1,0,0].
- Regression: 2102 UNSUPPORTED_WAIT (grounded=true feetValid=false support=false), 2 REPLAN; only idx1 entered.
- IDX4 bbadffa7: DROP_START 567,122,534 ->567,119,534 repeated 9x; 600 progress, no DROP_DONE/cursor, final same takeoff.
- Report: docs/autonomous-village/2026-11-17-A2-RUN1-UNSUPPORTED-TAKEOFF-PHASE24.md. A2 OPEN; no 12k.

## 2026-11-17 — A2 Run 1 Phase 25 grounded-invalid DROP source recovery

- Synced 0e6890de -> 011373d0 by fast-forward.
- Static PASS: NAV_SOURCE_CELL 10, NAV_DROP_TAKEOFF 51, NAV_ROUTE_NODE 6.
- A2 Run 1 `a2n-20261117-153059`: FAIL 3/8 strict, 3/8 perimeter, C4 PASS [1,0,0].
- IDX4 03df487a: 41 UNSUPPORTED_SOURCE_RECOVERY, 0 candidate/snap, 5 NAV_FAIL no unique supported AABB-overlapping cell; no DROP_DONE/cursor; final567,122,534.
- Global UNSUPPORTED_SOURCE 77, SNAP_REPLAN0. Report: docs/autonomous-village/2026-11-17-A2-RUN1-GROUNDED-INVALID-DROP-SOURCE-PHASE25.md. A2 OPEN; no 12k.

## 2026-11-17 — A2 Run 1 Phase 26 grounded source selection

- Synced fcd841ec -> 29b82a2c by fast-forward.
- Static PASS: NAV_SOURCE_CELL 14, NAV_DROP_TAKEOFF 51, NAV_ROUTE_NODE 6.
- A2 Run 1 `a2n-20261117-155419`: FAIL 2/8 strict, 3/8 perimeter, C4 PASS [2,0,0].
- Global candidates16, SOURCE_SELECTED0, SNAP_STARTED19, SNAP_REACHED0, SNAP_REPLAN0.
- IDX4 f6b5e595: candidates574,112,518/576,111,515/577,110,514; 19 snaps started, none reaches occupancy; final577,110,514; no DROP_DONE/cursor for current577,109,513.
- Report: docs/autonomous-village/2026-11-17-A2-RUN1-GROUNDED-SOURCE-SELECTION-PHASE26.md. A2 OPEN; no 12k.

## 2026-11-17 — A2 Phase 27 snap forensic

- Read-only diagnosis on `feature/autonomous-village` at `05b7e9c0`.
- Root cause PARTIALLY_CONFIRMED: competing DROP navigation vs source snap and oscillation-guard abort before physical center; no swept-collision or controller-ownership telemetry.
- Report: `docs/autonomous-village/2026-11-17-A2-PHASE27-SNAP-FORENSIC-DIAGNOSIS.md`. No production changes; A2 OPEN.

## 2026-11-17 — A2 Phase 28 snap ownership/admission

- Read-only diagnosis at `cebca95b`; production remains `05b7e9c0`.
- Confirmed premature integer-cell DROP admission and normal-navigation ownership conflict; oscillation guard aborts at t4271.
- Report: `docs/autonomous-village/2026-11-17-A2-PHASE28-DROP-SNAP-OWNERSHIP-DIAGNOSIS.md`. No production changes; A2 OPEN.

## 2026-11-17 — A2 Phase 29 snap exclusive ownership/admission fix

- Production `192d0c52`: exclusive source snap, center-gated completion, swept/owner telemetry, 12-assertion policy test.
- Runtime `a2n-20261117-170935`: A2 2/8 strict; C4 PASS [1,0,0]; IDX4 snap completes at t211, later replan exhaustion remains.
- Report: `docs/autonomous-village/2026-11-17-A2-PHASE29-DROP-SNAP-EXCLUSIVE-OWNERSHIP-FIX.md`. A2 OPEN.

## 2026-11-17 — A2 Phase 30 IDX4 post-snap replan diagnosis

- Read-only diagnosis at `b1c69d96`; production remains `192d0c52`.
- Stale oscillation state aborts first post-snap route and poisons `lastRouteSignature`; seven identical replans exhaust 8/8.
- Report: `docs/autonomous-village/2026-11-17-A2-PHASE30-IDX4-POST-SNAP-REPLAN-DIAGNOSIS.md`. A2 OPEN.

## 2026-11-17 — A2 Phase 31 post-snap state reset fix

- Production `ec6aa339`: reset stale oscillation/signature after verified snap; first post-snap route enters TRAVERSING.
- Runtime `a2n-20261117-190320`: A2 2/8 strict; C4 PASS [1,0,0]; later guards and duplicate protection preserved.
- Report: `docs/autonomous-village/2026-11-17-A2-PHASE31-POST-SNAP-STATE-RESET-FIX.md`. A2 OPEN.

## 2026-11-18 — A2 Phase 32 non-entrant forensic

- Read-only at `8d4c9b4f`; production `ec6aa339`.
- 2/8 strict explained: two post-entry deaths, two terminal nav failures, four snap-churn timeouts.
- Report: `docs/autonomous-village/2026-11-18-A2-PHASE32-NON-ENTRANT-FORENSIC-DIAGNOSIS.md`. A2 OPEN.

## 2026-11-18 — A2 Phase 33 snap churn geometry

- Read-only at `03017bba`; production `ec6aa339`.
- Confirmed DROP direct-to-landing approach cuts through unsupported column; snap churn is self-induced.
- Report: `docs/autonomous-village/2026-11-18-A2-PHASE33-SNAP-CHURN-GEOMETRY-DIAGNOSIS.md`. A2 OPEN.

## 2026-11-18 — A2 Phase 34 DROP approach supported-path fix

- Production `ee0c4fe4`: supported approach waypoint before landing; Phase33 corner-cut churn removed.
- Runtime `a2n-20261117-210328`: A2 2/8 strict; C4 PASS [1,0,0]; adjacent DROP non-descent remains.
- Report: `docs/autonomous-village/2026-11-18-A2-PHASE34-DROP-APPROACH-SUPPORTED-PATH-FIX.md`. A2 OPEN.

## 2026-11-18 — A2 Phase 35 adjacent DROP non-descent

- Read-only at `1d1e1e3e`; production `ee0c4fe4`.
- IDX4 nudge predicate rejects landing because vertical drop counts in Manhattan; no physical command. IDX8 independent BUILD fail.
- Report: `docs/autonomous-village/2026-11-18-A2-PHASE35-ADJACENT-DROP-NON-DESCENT-DIAGNOSIS.md`. A2 OPEN.

## 2026-11-18 — A2 Phase 36 adjacent DROP take-off execution

- Production `6aec35c6`: commands emitted with horizontal-distance nudge, but physical descent still absent.
- Runtime `a2n-20261118-042553`: A2 2/8 strict; C4 PASS [2,0,0]; DROP_DESCENT_STARTED=0.
- Report: `docs/autonomous-village/2026-11-18-A2-PHASE36-ADJACENT-DROP-TAKEOFF-FIX.md`. A2 OPEN.

## 2026-11-18 — A2 Phase 37 DROP descent physical forensics

- Read-only at `4c002966`; production `6aec35c6`.
- Command targets landing; paths exist; no vertical movement. Exact physical cause not logged; Stage B required.
- Report: `docs/autonomous-village/2026-11-18-A2-PHASE37-DROP-DESCENT-PHYSICAL-FORENSICS.md`. A2 OPEN.

## 2026-11-18 — A2 Phase 38 Stage B attempt (BLOCKED)

- Temporary probe run `a2n-20261118-110342` crashed in global planning before DROP; no tick traces.
- Instrumentation reverted; production unchanged at `6aec35c6`.
- Report: `docs/autonomous-village/2026-11-18-A2-PHASE38-DROP-DESCENT-PHYSICAL-EXECUTION-TRACE.md`. A2 OPEN.

## 2026-11-18 — A2 Phase 39 planner watchdog and DROP fixture

- Read-only at `d3299d7c`; production `6aec35c6`.
- Watchdog = 448k-edge synchronous A* burst, not probe. Fixture design ready; runtime not executed.
- Report: `docs/autonomous-village/2026-11-18-A2-PHASE39-PLANNER-WATCHDOG-AND-DROP-FIXTURE-DIAGNOSIS.md`. A2 OPEN.

## 2026-11-18 — A2 Phase 40 deterministic DROP fixture

- IDX4-like trace complete: path ends at edge, MoveControl inactive, no Y movement; IDX8 fixture no-plan.
- Instrumentation reverted; production `6aec35c6` intact.
- Report: `docs/autonomous-village/2026-11-18-A2-PHASE40-DETERMINISTIC-DROP-FIXTURE-TRACE.md`. A2 OPEN.

## 2026-11-18 — A2 Phase 41 DROP edge-step fix

- Production `4379dbc2`: bounded edge-step ownership, physical descent validated IDX4/IDX8.
- A2 2/8 strict; C4 PASS [2,0,0].
- Report: `docs/autonomous-village/2026-11-18-A2-PHASE41-DROP-EDGE-STEP-FIX.md`. A2 OPEN.

## 2026-11-18 — A2 Phase 42 remaining non-entrants

- Read-only at `74782622`; production `4379dbc2`.
- Six independent causes; Phase41 validated, no regression. A2 2/8.
- Report: `docs/autonomous-village/2026-11-18-A2-PHASE42-REMAINING-NON-ENTRANTS-FORENSIC.md`. A2 OPEN.

## 2026-11-18 — A2 Phase 43 non-adjacent DROP forensics

- Read-only at `b624546c`; production `4379dbc2`.
- Non-adjacent DROP has no movement owner; landing geometry valid. Phase41 not involved.
- Report: `docs/autonomous-village/2026-11-18-A2-PHASE43-NON-ADJACENT-DROP-FORENSICS.md`. A2 OPEN.

## 2026-11-18 — A2 Phase44 non-adjacent DROP approach owner (PENDING HARNESS)

- ChatGPT production implementation: `ed31b815193aa4fcde0b088f1a6d110270ba4a9d`; parent `793816686e4373d4b581264468f2ee92ce431156`.
- New bounded DROP-only owner transfers from Navigation to MoveControl when path ends before physical waypoint arrival or stalls >20 ticks; timeout >80, no-progress >20; safety revalidated, exact grounded occupancy required.
- Phase41 edge-step unchanged and receives control in the same traversal pass after the supported waypoint is physically occupied; clearing the temporary owner stops any pending Navigation path before the edge-step starts.
- New `NAV_DROP_APPROACH_OWNERSHIP_POLICY_TEST`: 13 assertions, registered but **not run by ChatGPT**.
- **PENDING HARNESS:** static tests/lint/diff/diagnostics compile on exact SHA, then A2 Run1 only if static passes. Capture owner/path/landing traces for IDX3/5/4. No Run2/Full12K; A2 OPEN.
- Report: `docs/autonomous-village/2026-11-18-A2-PHASE44-NON-ADJACENT-DROP-APPROACH-OWNER.md`.

## 2026-11-18 — A2 Phase 44 validation

- Production `ed31b815` static PASS; A2 3/8 strict, C4 PASS [2,0,0].
- Non-adjacent DROP ownership validated for IDX3/4/5. A2 OPEN.
- Report: `docs/autonomous-village/2026-11-18-A2-PHASE44-VALIDATION.md`.

## 2026-11-18 — A2 Phase 45 IDX3/IDX4 forensics

- Read-only; production unchanged.
- IDX3 BUILD/step local cycle fallback null; IDX4 vertical-only DROP distance0 outside Phase41.
- Report: `docs/autonomous-village/2026-11-18-A2-PHASE45-IDX3-IDX4-FORENSICS.md`. A2 OPEN.

## 2026-11-18 — A2 Phase 46 validation

- Static PASS; A2 4/8 strict, C4 PASS [1,0,0].
- Vertical-only case not reproduced; IDX3 pending/fallback null remains.
- Report: `docs/autonomous-village/2026-11-18-A2-PHASE46-VALIDATION.md`. A2 OPEN.

## 2026-11-18 — A2 Phase 47 forensics

- IDX3 pending consumido por travesia antes de fallback (20/20). IDX4 horizontal-zero sin fixture.
- Production unchanged `e1530ab3`. A2 OPEN.
- Report: `docs/autonomous-village/2026-11-18-A2-PHASE47-FORENSICS.md`.

## 2026-11-18 — A2 Phase 48A IDX3 reconciliation

- Phase47 causal explanation corrected: builder NO_PROGRESS before pending; same stair self-loop.
- Report: `docs/autonomous-village/2026-11-18-A2-PHASE48A-IDX3-CAUSAL-RECONCILIATION.md`. A2 OPEN.

## 2026-11-18 — A2 Phase 49A validation

- IDX3 anchor refresh upward causes same-stair loop; cooldown consumes local steps.
- A2 3/8 strict, C4 PASS [1,0,0]. Report: `docs/autonomous-village/2026-11-18-A2-PHASE49A-VALIDATION.md`.

## 2026-11-18 — A2 Phase 50 validation FAIL

- Anchor policy not wired; CADENCE_WAIT not returned. A2 3/8.
- Report: `docs/autonomous-village/2026-11-18-A2-PHASE50-VALIDATION.md`.

## 2026-11-18 — A2 Phase 51 validation FAIL

- CADENCE_WAIT passes; monotonic anchor unexercised; A2 2/8, IDX5 regression.
- Report: `docs/autonomous-village/2026-11-18-A2-PHASE51-VALIDATION.md`.

## 2026-11-18 — A2 Phase 52 stair/IDX5 forensics

- IDX3 all candidates occupied geometry; IDX5 CADENCE_WAIT deferral blocks fallback/movement.
- Report: `docs/autonomous-village/2026-11-18-A2-PHASE52-STAIR-IDX5-FORENSICS.md`. A2 OPEN.

## 2026-11-18 — A2 Phase 53 validation BLOCKED

- Static PASS; runtime blocked by fixture chunk-force watchdog before attackers.
- Report: `docs/autonomous-village/2026-11-18-A2-PHASE53-VALIDATION.md`. A2 OPEN.

## 2026-11-18 — A2 Phase 54A fixture forensics

- 289 synchronous setChunkForced/getChunk calls caused >60s tick; fixture completed after watchdog.
- Report: `docs/autonomous-village/2026-11-18-A2-PHASE54A-FIXTURE-FORENSICS.md`. A2 OPEN.

## 2026-11-19 — A2 Phase 54B fixture implementation

- Non-blocking chunk ticket state machine in A2NavHarness; static PASS; runtime pending.
- Report: `docs/autonomous-village/2026-11-19-A2-PHASE54B-FIXTURE-IMPLEMENTATION.md`.

## 2026-11-19 — A2 Phase 54B-R1 strict timeout

- Timeout precedes READY; late completion cannot spawn.
- Static PASS; report addendum Phase54B. A2 OPEN.

## 2026-11-19 — A2 Phase 54B-R1 runtime BLOCKED

- Fixture validated; planner watchdog aborted run before A2 result.
- Report: `docs/autonomous-village/2026-11-19-A2-PHASE54B-R1-RUNTIME-VALIDATION.md`. A2 OPEN.

## 2026-11-19 — A2 Phase55 static validation FAIL

- Production compile failure at NavPlanner state shadowing; test not run.
- Report: `docs/autonomous-village/2026-11-19-A2-PHASE55-STATIC-VALIDATION.md`.

## 2026-11-19 — A2 Phase55-R2 static PASS

- `11ff43cd` compile/test/lint/diff PASS; planner state 54 assertions OK.
- Report: `docs/autonomous-village/2026-11-19-A2-PHASE55-R2-STATIC-VALIDATION.md`. A2 OPEN.

## 2026-11-19 — A2 Phase55-R2 runtime BLOCKED

- Fixture population gate failed (14 villagers/10 professionals); no spawn/A2 result.
- Report: `docs/autonomous-village/2026-11-19-A2-PHASE55-R2-RUNTIME-BLOCKED.md`. A2 OPEN.

## 2026-11-19 — A2 Phase55 population NBT forensics

- 12 workers spawned; shepherd/mason alive in NBT and inside AABB. Snapshot omission unexplained.
- Report: `docs/autonomous-village/2026-11-19-A2-PHASE55-POPULATION-NBT-FORENSICS.md`. A2 OPEN.

## 2026-11-19 — A2 Phase55 runtime FAIL

- Fixture PASS; A2 0/8 strict,1/8 perimeter; C4 FAIL. A* no watchdog but routing regressed.
- Report: `docs/autonomous-village/2026-11-19-A2-PHASE55-RUNTIME-VALIDATION.md`. A2 OPEN.

## 2026-11-19 — A2 Phase55 first-expansion A* forensics

- exp1/aristas56/encolados0 proven; 1x1 shaft trapping; no vertical-only edge.
- Report: `docs/autonomous-village/2026-11-19-A2-PHASE55-ASTAR-FIRST-EXPANSION-FORENSICS.md`. A2 OPEN.

## 2026-11-19 — A2 Phase55 diagnostics static PASS

- `10719ff8` static PASS; NAV state 54 assertions; no runtime.
- Report: `docs/autonomous-village/2026-11-19-A2-PHASE55-GLOBAL-ASTAR-DIAGNOSTICS-STATIC-VALIDATION.md`.

## 2026-11-19 — A2 Phase55 diagnostic runtime BLOCKED

- Population query omitted live SHEPHERD; no spawn or A* telemetry. No retry.
- Report: `docs/autonomous-village/2026-11-19-A2-PHASE55-GLOBAL-ASTAR-DIAGNOSTIC-RUNTIME.md`. A2 OPEN.

## 2026-11-19 — A2 Phase55 population fix static BLOCKED

- Tracked debug harness conflicts with canonical; no overwrite allowed. Static compile not run.
- Report: `docs/autonomous-village/2026-11-19-A2-PHASE55-POPULATION-QUERY-STATIC-VALIDATION.md`. A2 OPEN.

## 2026-11-19 — A2 Phase55 routing static FAIL

- Canonical source selected; missing NavFeature blocks compile/tests.
- Report: `docs/autonomous-village/2026-11-19-A2-PHASE55-POPULATION-QUERY-BUILD-ROUTING-STATIC-VALIDATION.md`. A2 OPEN.

## 2026-11-19 — A2 Phase55 NavFeature removal static PASS

- `b96f79f2` static PASS; canonical selected; no runtime.
- Report: `docs/autonomous-village/2026-11-19-A2-PHASE55-NAVFEATURE-REMOVAL-STATIC-VALIDATION.md`. A2 OPEN.

## 2026-11-19 — A2 Diagnostic Run1 post-Phase55

- Fixture/C4 PASS; A2 3/8 strict,3/8 perimeter; all strict entrants died.
- Report: `docs/autonomous-village/2026-11-19-A2-DIAGNOSTIC-RUN1-POST-PHASE55.md`. A2 OPEN.

## 2026-11-19 — A2 post-Phase55 forensic analysis

- Root causes confirmed for IDX3/4/5/7; IDX8 probable. No production changes.
- Report: `docs/autonomous-village/2026-11-19-A2-POST-PHASE55-FORENSIC-ANALYSIS.md`. A2 OPEN.

## 2026-11-19 — P0 static FAIL + traversal forensics

- New policy compile failure blocks tests; traversal goals lack transition lease.
- Report: `docs/autonomous-village/2026-11-19-HARNESS-P0-STATIC-AND-TRAVERSAL-FORENSICS.md`. A2 OPEN.

## 2026-11-19 — P0 enum fix STATIC PASS

- Enum corrected; full static gate green; no runtime.
- Report: `docs/autonomous-village/2026-11-19-P0-ENUM-FIX-STATIC-VALIDATION.md`. A2 OPEN.

## 2026-11-19 — Traversal coordination design

- Transition intent + per-tick lease design; atomic gate analysis. No implementation/runtime.
- Report: `docs/autonomous-village/2026-11-19-TRAVERSAL-COORDINATION-DESIGN.md`. A2 OPEN.

## 2026-11-19 — Traversal validation FAIL

- Gate green; lease bypass on BREAK/DROP found in source audit.
- Report: `docs/autonomous-village/2026-11-19-TRAVERSAL-COORDINATION-STATIC-VALIDATION.md`. A2 OPEN.

## 2026-11-19 — Traversal lease fix STATIC PASS

- Lease is single gateway; DROP no longer breaks. No runtime.
- Report: `docs/autonomous-village/2026-11-19-TRAVERSAL-LEASE-BYPASS-STATIC-VALIDATION.md`. A2 OPEN.

## 2026-11-20 — A2 next-defect forensics

- Priority IDX7 ascent build gate; P0/lease runtime-unmeasured; A2 OPEN.
- Report: `docs/autonomous-village/2026-11-20-A2-NEXT-DEFECT-FORENSICS.md`.

## 2026-11-20 — D1 IDX7 ascent forensics

- No BUILD node/placement; missing signed ascent chain; no runtime.
- Report: `docs/autonomous-village/2026-11-20-D1-IDX7-BUILD-ASCENT-FORENSICS.md`. A2 OPEN.

## 2026-11-20 — D2 single-block ascent forensics

- +2 JUMP_UP and BUILD graph semantics documented; no runtime.
- Report: `docs/autonomous-village/2026-11-20-D2-SINGLE-BLOCK-ASCENT-FORENSICS.md`. A2 OPEN.

## 2026-11-20 — D3 single-block BUILD STATIC PASS

- D3 statically valid; runtime traversal unknown. No runtime.
- Report: `docs/autonomous-village/2026-11-20-D3-SINGLE-BLOCK-BUILD-STATIC-VALIDATION.md`. A2 OPEN.

## 2026-11-20 — A2 world integrity BLOCKED

- run/saves A2 modified by manual client session; APPDATA original intact. No runtime.
- Report: `docs/autonomous-village/2026-11-20-A2-WORLD-INTEGRITY-FORENSICS.md`. A2 OPEN.

## 2026-11-20 — A2 disposable world PREPARED

- Target reserved; no world content until runtime. Protected worlds intact.
- Report: `docs/autonomous-village/2026-11-20-A2-DISPOSABLE-WORLD-PREP.md`. A2 OPEN.

## 2026-11-20 — A2 Run1 D3 runtime FAIL

- 0/8 strict; D3 BUILD unmeasured; no runtime retry.
- Report: `docs/autonomous-village/2026-11-20-A2-RUN1-D3-RUNTIME-REPORT.md`. A2 OPEN.

## 2026-11-20 — A2 global A* log forensics

- First expansions zero valid; pending searches churn. No runtime.
- Report: `docs/autonomous-village/2026-11-20-A2-GLOBAL-ASTAR-LOG-FORENSICS.md`. A2 OPEN.

## 2026-11-20 — A2 global A* corrections STATIC FAIL

- Compile blocker in reopensThisSlice lambda capture; tests not run. No runtime.
- Report: `docs/autonomous-village/2026-11-20-A2-GLOBAL-ASTAR-CORRECTION-STATIC-VALIDATION.md`. A2 OPEN.

## 2026-11-20 — A2 global A* corrections STATIC PASS (R2)

- Lambda fix verified; 55 policy tests pass. No runtime.
- Report: `docs/autonomous-village/2026-11-20-A2-GLOBAL-ASTAR-CORRECTION-STATIC-VALIDATION-R2.md`. A2 OPEN.

## 2026-11-20 — A2 vertical-only final Run1 FAIL

- A2 1/8 strict; C4 PASS; BUILD unmeasured. No retry.
- Report: `docs/autonomous-village/2026-11-20-A2-VERTICAL-ONLY-FINAL-RUN-REPORT.md`. A2 OPEN.

## 2026-11-20 — A2 BREAK/BUILD raw forensic extract

- BREAK only IDX1, 0 accepted; BUILD never reached local route/executor.
- Report: `docs/autonomous-village/2026-11-20-A2-BREAK-BUILD-RUNTIME-FORENSIC-EXTRACT.md`. A2 OPEN.

## 2026-11-21 — BUILD provenance + BREAK diagnostics STATIC PASS

- Static gate PASS; BUILD provenance and per-entity diagnostics. No runtime.
- Report: `docs/autonomous-village/2026-11-21-A2-BUILD-PROVENANCE-BREAK-DIAGNOSTICS-STATIC-VALIDATION.md`. A2 OPEN.


## 2026-11-21 — BUILD/BREAK static PASS + DROP source audit

- Static gate PASS on production `7bd26569da11e0a61de0af86124bf6fc6666e7fe`; docs HEAD `fd5940ba579ae3089e072e2870811461e4073c89`. 57 tests; no runtime. Report: `2026-11-21-A2-BUILD-PROVENANCE-BREAK-DIAGNOSTICS-STATIC-VALIDATION.md`.
- Source audit: DROP edge-step counts only improvement in horizontal distance to landing center; aborts at 21 non-improving ticks while AABB support remains. The 17 `no_progress` aborts do not prove immobility. Existing abort telemetry is insufficient to infer cause. Report: `2026-11-21-A2-DROP-EDGE-STEP-SOURCE-AUDIT.md`.
- Next: read-only Harness correlation of all 18 IDX6 aborts with commands/progress/route guard; verify IDX6 UUID from same-run spawn records; map killer UUID `cc4b9c97-d8f3-40e3-aee1-cf233feab912` in the exact run with `minecraft:mob_attack`. No code/test edits or runtime.
- No runtime authorization. No Run2/retry, C4 standalone, Full12K. A2 OPEN.
