# CHECKPOINT MAESTRO RECONSTRUIDO — DevilRpg

> **ARCHIVO HISTÓRICO — SOLO CONSULTA (05-dic-2026).** Este checkpoint se conserva exclusivamente como registro de la reconstrucción documental realizada el 03-dic-2026. **No es una fuente operativa ni debe utilizarse para iniciar, repetir o intentar reconstruir el estado del repositorio, recuperar archivos perdidos o dirigir tareas de desarrollo.** Sus referencias a HEAD, estado Git, Harness, AegisDesk, pendientes y procedimientos son históricas y pueden estar obsoletas. No ejecutar las instrucciones de §10–§11 ni tratar este documento como handoff. Para el estado vigente y las instrucciones de trabajo, consultar `NEXT-SESSION.md`, `CONTINUAR.md` y `CHATGPT-COLLABORATION-POLICY.md`.

Fecha: 03-dic-2026
Repositorio: chipoodle/DevilRpg
Ruta local: D:\Documents\DevilRpg-autonomous
Workspace accesible mediante AegisDesk: /workspace (AegisDesk es herramienta de acceso, no el proyecto; la identidad Git local/remota se revalidó el 03-dic-2026).
Rama: feature/autonomous-village
Último SHA confirmado por el resumen de reconciliación: 15cdbd61b0f2ed4c8e1e8a38dd733480172a417a
SHA auditado antes del informe: 38771d96dff2f4d0d86fe9fc564b087990152475
Estado Git actual (03-dic): refs locales HEAD y origin/feature/autonomous-village, y HEAD remoto consultado en GitHub coinciden en 15cdbd61b0f2ed4c8e1e8a38dd733480172a417a. No se ejecutó git status; árbol limpio/untracked/worktrees permanecen NO VERIFICADOS. AegisDesk permite ejecución limitada de gradle/java/javac, no de Git.
Propósito: punto de continuidad durable; no sustituye informes técnicos ni evidencias de Harness.

## 1. Reglas permanentes

Fuentes normativas: AGENTS.md, CHATGPT-COLLABORATION-POLICY.md y CHATGPT-HARNESS-WORKFLOW.md.

- ChatGPT investiga, diseña y modifica código de producción. Harness ejecuta compilación, tests, lint y escenarios Minecraft, mide, conserva logs y documenta resultados.
- Harness no modifica producción/tests para reparar defectos. ChatGPT no afirma haber ejecutado comandos o pruebas locales que no ejecutó.
- Todo cambio queda PENDING hasta que Harness valida el SHA exacto.
- Preservar trabajo local, untracked, scripts, mundos, logs y evidencia. Prohibidos git reset, git clean, git stash, force-push y limpieza indiscriminada. No usar gradlew clean.
- No tocar mundos originales. Runtime unattended: GameDir aislado, --quickPlaySingleplayer, options.txt verificado, respawn/cierre automáticos/watchdog. Nada de SendKeys, clics, ESC, cambio de foco ni intervención humana.
- Distinguir PASS, FAIL, BLOCKED, NOT RUN/UNKNOWN e INVALID FIXTURE. Compilación no equivale a runtime; prueba añadida no equivale a prueba ejecutada; un solo run no es aceptación estable.
- No debilitar colisión, soporte, protección, C4, asedio, presupuestos, rangos o cooldowns para conseguir PASS.
- Mantener informes históricos; crear informes fechados nuevos y actualizar índices sin reescribir resultados anteriores.
- Antes de operaciones Git, Harness inspecciona branch, HEAD, remoto, status, untracked y divergencia. ChatGPT no puede ejecutar Git mientras AegisDesk no tenga ejecución de comandos.
- No eliminar, mover o limpiar archivos/datos locales sin inventario, hashes/manifiesto, referencias y autorización explícita.

## 2. Workspace y reconciliación de carpetas

Fuente: 2026-12-03-WORKSPACE-FOLDER-RECONCILIATION.md.

Confirmado por Harness:
- Las carpetas DevilRpg* anteriores eran principalmente git worktrees, no clones independientes.
- D:\Documents\DevilRpg-autonomous quedó como único repositorio standalone y es el bind mount de /workspace.
- Se eliminaron ocho worktrees externos DevilRpg-validation-*, el worktree principal antiguo D:\Documents\DevilRpg y se podaron 16 registros obsoletos.
- También se eliminaron worktrees internos de laboratorio: build/validation/07c5740f, 87a889b9, a11e0eea, bd84e376, closure y un checkout dentro de build/water-escape-lab.
- El resumen más reciente afirma branch feature/autonomous-village, SHA local/remoto 15cdbd61b0f2ed4c8e1e8a38dd733480172a417a, árbol limpio y un único worktree. ChatGPT no lo revalidó independientemente.

Pérdidas confirmadas:
- Se eliminaron archivos untracked/sin commitear de worktrees de validación: documentos de guardias del 27-nov, versiones modificadas de NEXT-SESSION.md, logs guard-client-compile-* y water-*, y 15 archivos untracked de validation-4ab2d43b cuya lista completa no quedó preservada.
- Harness reportó que no estaban en Papelera. Los commits sí siguen siendo alcanzables; los archivos untracked no tienen recuperación local confirmada.
- Se perdieron las refs locales mission/closure (commit 7b9fc41a) y tag pre-consolidation-d4d011e4 (commit d4d011e4); ambos commits son ancestros alcanzables, pero las refs locales ya no existen.
- No afirmar que los archivos perdidos fueron reconstruidos íntegramente: este checkpoint reconstruye el estado funcional a partir de documentación sobreviviente. Su contenido exacto permanece DESCONOCIDO.

Preservación obligatoria:
- run/saves/New World (1), run/saves/New World, run/world, run/logs y run-data.
- build/water-escape-lab (~311 MB), build/validation, build/*.log, build/combatlab, build/incidentlab y build/navlab.
- 128 scripts de diagnóstico no versionados dentro de build/. gradlew clean o borrar build/ los perdería.
- build/incidentlab contiene copias derivadas de un mundo del usuario y evidencia; no publicar ni borrar sin decisión.
- build/reports, test-results, tmp, validation-artifacts-9271e670 y av tienen clasificación histórica/indeterminada; no borrar por intuición.
- Copias de mundo candidatas: build/incidentlab/game/saves/incident, build/incidentlab/servergame/incident y build/navlab/game/saves/navworld. Ninguna limpieza fue autorizada ni ejecutada.
- Salidas Gradle candidatas a limpieza individual: build/classes, resources, moddev y generated; revisar scripts y referencias antes. Nunca gradlew clean.
- Por defecto conservar ambos mundos New World y New World (1).

## 3. Arquitectura técnica de navegación

Fuente: 2026-12-03-NAVIGATION-ARCHITECTURE-AUDIT.md.

- NavPlanner: A* local/global, waypoints, presupuesto y deadline.
- NavExecutor: autoridad única de movimiento/objetivos tácticos/recuperación para AggressiveZombieEntity; zombis del mundo y de asedio usan la misma clase.
- NavRecoveryController/Policy: historial de no progreso y decisión de recuperación/reintento.
- ObstructionRecoveryPolicy: límites de rotura/obstáculos.
- WaterEscapeController: controlador compartido de recuperación acuática para zombi y guardia.
- EscapeWaterGoal: adaptador del zombi hacia controlador y NavExecutor. La auditoría arquitectónica describe duplicación parcial de contadores locales; un checkpoint posterior de NEXT-SESSION afirma que el episodio completo fue migrado. Debe resolverse verificando HEAD/código vigente; no asumir que ambas descripciones son simultáneamente ciertas.
- VillagerGuardGoal consume WaterEscapeController mediante Brain/VillageManager; la autoridad de movimiento del guardia es Brain/VillageManager.
- NavWaypointCellPolicy valida celda pisable, soporte, ausencia de colisión y fluido.
- Capacidades documentadas: WALK/JUMP, WATER_ESCAPE, BREAK/BUILD y movilidad vertical acotada. WATER_ESCAPE no significa navegación acuática completa.
- No añadir otro detector/propietario de movimiento sin demostrar que el actual no cubre el caso.

### Agua: resultados y contradicción
- 2026-12-03-WATER-FINAL-RUNTIME-VALIDATION.md registra PASS en asedio real, guardia Brain y dos episodios; corrige orilla sumergida exigiendo NavWaypointCellPolicy.isStandable(level, feet).
- NEXT-SESSION también contiene un checkpoint PARCIAL/BLOCKED sobre base ed4bf203: asedio BLOCKED, guardia sin telemetría de salida, dos episodios INVALID FIXTURE; tests automáticos y métricas PASS.
- Otro checkpoint describe migración completa del episodio a WaterEscapeController, mientras la auditoría arquitectónica indica duplicación parcial pendiente.
- Conclusión: la corrección de orilla sumergida y las pruebas de política están documentadas; la aceptación runtime final requiere reconciliar informe completo, orden temporal y SHA exacto. No resumir todo como PASS sin esa reconciliación.

## 4. Aldea, núcleo, asedio y profesiones

Fuentes: 2026-12-01-VILLAGE-DEFENSE-CAMPAIGN.md, 2026-12-01-MISSION-AUDIT-AND-RUNTIME-CLOSURE.md e índices de continuidad.

- Núcleo: obelisco de amatista de 24 celdas, integridad persistente inicial 240, etapas 0/1/2; autoridad única de derrota en VillageSavedData.damageCore; VillageSiegeCorePolicy es regla común para asedio/horda/reconciliación.
- Evidencia reportada: retrofit 13/13, reload 11/11, asedio sobrevivido 2/2 (240→114, 63 golpes, etapa 1 en 24/24, 8/8 asaltantes muertos, 4 guardias vivas), terminal real 7/7. Pruebas de política/persistencia: core 40, obelisco 119, nav núcleo 6, persistencia 648, terreno 31.
- La misión de cierre documenta derrota real por combate: 24 asaltantes, integridad 240→0, etapas 1 y 2 24/24, aldea FALLEN; retrofit 10/10 y reload 6/6 en aldea antigua sin núcleo. No reimplementar núcleo/layout/persistencia sin regresión demostrada.
- Kiosco: retiro conservador/idempotente de 120 piezas; KIOSK_LEGACY 7/7, RELOAD 4/4, NEW 3/3; verificación visual pendiente.
- Spawn/oleadas: spawn 8/8 en campaña de misión; revisar informes vigentes antes de balancear.
- Se documentan sistemas de comida/huerta, reparación, workforce, POI/job-site, recuperación idle, leñador, taberna, rutas, minería y persistencia.
- Un soak histórico reportó 72.000 ticks, 0 muertes, 11/11 profesionales con trabajo, 0 huérfanos, 0 permanentes inactivos, comida 66 y guardado OK. No atribuirlo al HEAD actual sin verificar SHA.
- Hay informes de granja/cultivo y campos vacíos; este checkpoint no tiene evidencia suficiente para decir si ese defecto sigue abierto o cerrado.

## 5. Guardias

Fuentes: 2026-11-27-GUARD-* y 2026-12-02-PENDIENTES-MINIONS-GUARDIAS-COMBATE.md.

- Se implementaron y documentaron recuperación de terreno, retorno/reintegración y fallback de guardias; hay informes históricos y logs que se perdieron de worktrees.
- Pendiente prioritario: guardia congelado mostrando «Asaltando la guarida». El informe 02-dic lo declara NO diagnosticado: investigar ciclo de VillagerGuardGoal (canUse/canContinueToUse/start/stop/tick), marchaDe(), objectiveIndex, descanso/sueño, Brain/WALK_TARGET y limpieza de etiqueta.
- La interrupción por descanso es hipótesis, no causa confirmada.
- No borrar etiqueta como parche visual, no impedir dormir y no crear segundo propietario de MOVE.
- Instrumentar UUID/tick/transiciones/motivo/goal/índice/posición/destino/navegación/stop.
- Los archivos untracked de validación del 27-nov que incluían informes adicionales de guardia se perdieron; reconstrucción completa requiere comparar documentos sobrevivientes y commits.

## 6. A2/C4 y navegación de asedio

- El historial de noviembre contiene fases forenses y correcciones IDX3/IDX4/IDX7/IDX8 para DROP, STEP_UP, BREAK, BUILD, waypoints, A*, presupuesto y recuperación.
- La auditoría del 24-nov afirma A2 aceptado con tres corridas 8/8 estrictas (a2n-20261122-054142/094529/100646) y NAV runtime 21/21. Resúmenes anteriores registraban A2 OPEN/FAIL. Para esa campaña histórica, el informe 2026-11-22-A2-FINAL-ACCEPTANCE-AND-CLOSURE.md y su evidencia deben prevalecer si SHA y runs coinciden.
- No reabrir A2 ni lanzar campañas largas por defecto. Solo ante regresión reproducible, cambio que lo afecte o autorización expresa.
- C4 tiene 2026-11-22-C4-STANDALONE-SAVE-RELOAD-ACCEPTANCE.md; auditoría del 24-nov indica defensa aceptada, pero algunos checkpoints posteriores mencionan save/reload OPEN. Estado exacto requiere revisar ese informe/evidencia si se retoma.
- No debilitar criterios de pared, soporte, colisión, presupuestos o C4.

## 7. Zombi del mundo, planner y combate

- Contrato más reciente del 02-dic: detección/persecución a 60 bloques (documentos de 48 son históricos), LOS obligatoria, memoria de última posición 120 ticks, waypoints ~12 bloques refrescados cada 20 ticks. Asedio mantiene su contrato/leash y FOLLOW_RANGE.
- Fix de adquisición a 61: RememberingPlayerTargetGoal.canUse() ajusta rango real de targetConditions antes de super.canUse(); implementación SHA 87953e505c2065b04d45f601dfb9a485f7ac762f. Validación Harness sobre HEAD documental quedó pendiente en un checkpoint; revisar reporte posterior.
- F3 planner deadline: NavPlanner.Result distingue hitDeadline del agotamiento real de expansiones; NavExecutor permite dos reintentos al tick siguiente y luego vuelve al flujo acotado previo. Deadline 30 ms y presupuesto 900 sin cambios. Implementación/tests SHA 87a889b96825533cd8fbf135367b19dbcee51efb. NEXT-SESSION cita F3 35 bloques 3/3 y deadlines transitorio/persistente PASS; adquisición 61 falló antes del fix; agotamiento real y fixture fireball NOT_RUN en ese lote. Reconciliar reportes posteriores antes de afirmar estado final.
- Fireball: carga 240 ticks, dispara con LOS y rango 3–16; no debe detener persecución. Se corrigió requiresUpdateEveryTick() según informe del 02-dic. No asumir validación runtime final de todas las variantes.
- Latencia melee: pendiente independiente. Hallazgo estático: rango² 4.0, cooldown 20 ticks, attackTicks no se reinicia al cambiar selectedTarget; posible herencia de cooldown. No confirmado runtime. No bajar cooldown/rango ni alterar daño antes de medir.

## 8. Minions y skills

Minions:
- Se corrigió persistencia de salud: reaplicar pasivos/adopción conserva déficit de salud para lobo, wisp y oso; WISP_REGENERATION se conserva.
- Commits documentados: 1ed90cd4, 6d16497c, documentación d97afef4; HEAD publicado d97afef413f6ac6309c5ed35feeca616e726ac6d.
- Validación pendiente en checkpoint: Harness compila/tests y después prueba carga de chunk/reingreso; no declarar runtime PASS sin ello.
- Optimización de almacenamiento: propuesta de snapshots NBT por UUID, captura cada 300 ticks, escalonamiento por UUID del jugador y reemplazo atómico; benchmark 200/300 ticks antes de implementar. NO implementado.
- Preservar UUID, Stowed, adopción, deduplicación, desconexión y ventana de recuperación de 5 minutos.

Skills:
- Auditoría del 24-nov: 33 skills reales (34 entradas incluyendo EMPTY), 33/33 con capacidad/ejecutor; 23 casos en factory y 10 skills ofMinion; persistencia de puntos/máximos/costes/recursos/iconos y UI/3 loadouts documentados como implementados.
- Riesgos/deuda: aquella auditoría no encontró tests automáticos del subsistema; compatibilidad de partidas viejas sin test; posible dependencia de clase cliente Minecraft.getInstance() desde capability común, riesgo servidor dedicado no confirmado; doble ejecución cliente/servidor UNVERIFIED.
- Documentación posterior describe reglas data-driven JSON, validación server-side y pruebas de capability/persistencia. Leer informes vigentes antes de modificar skills.
- Pendiente histórico: asignación de Mana Pool desde UI. Tests estáticos anteriores no ejecutaron click handler, packet y compra real. No declarar resuelto sin evidencia de cliente real.
- Informes relevantes: 2026-11-24-L9-SKILL-TREE-VALIDATED.md, 2026-11-24-P1-SKILLS-SERVER-SAFE-TREE-AND-TESTS.md, 2026-11-24-MANA-STAMINA-SERVER-AUTHORITY.md, 2026-11-25-SKILL-DATA-DRIVEN-RULES.md, 2026-11-25-SKILLS-SECURITY-HARDENING.md, 2026-11-25-SKILLS-SERVER-AUTHORITY-AND-PASSIVES.md y 2026-12-01-SKILLS-SCREEN-RESPONSIVE-SCALING.md.

## 9. Rendimiento y prioridades

- Picos históricos de ~2 s durante login/generación, oleada de 8 asaltantes en un tick y guardado; no eran un bucle continuo. Se redujo ruido de logs y escaneos por tick de leñador, pero el pico de oleada requería repartir carga.
- F3 mostró deadlines de 30 ms y zombies PLANNING/reintentos; fix de dos reintentos inmediatos descrito arriba.
- Medir MSPT, ticks >50 ms, nodos expandidos, deadlines, reintentos, tiempo al primer movimiento, desplazamiento y carga por número de entidades.
- No aumentar deadline/presupuesto ni introducir paralelismo sobre world/chunks sin diseño y evidencia.

## 10. Orden de trabajo recomendado

1. Reconciliar SHA actual local/remoto, status/untracked, worktrees, reportes recientes y contradicciones de NEXT-SESSION. Solo lectura.
2. Investigar recuperación de untracked perdidos en Git/reflogs/objetos, archivos temporales, laboratorios y backups autorizados. No prometer recuperación; no hacer cambios destructivos.
3. Diagnosticar guardia «Asaltando la guarida» con reproducción/telemetría antes de implementar.
4. Medir latencia melee con objetivo único y cambio de target; separar cooldown de animación/LOS/attack strength.
5. Verificar persecución a 60 y F3 deadline sobre HEAD actual; cerrar casos NOT_RUN (61, expansiones, fireball) solo si siguen abiertos.
6. Benchmark minions 200/300 ticks; decidir implementación después.
7. Revisar estado vigente de Skills/Mana Pool y validar click → packet → servidor → persistencia → UI si sigue pendiente.
8. Verificación visual y pruebas de granja/cultivos solo con fixtures desechables y reproducción concreta.
9. Posponer toda limpieza de carpetas; si se autoriza, manifiesto de hashes y preservar evidencia; excluir run/ y scripts de build/.

## 11. Primer handoff a Harness — SOLO LECTURA

Harness debe crear informe fechado:
- Confirmar SHA local/remoto, branch, status, untracked, worktrees y que el árbol coincide con /workspace.
- Leer informes más recientes de agua/migración, guardias, minions, skills, persecución 60, F3 deadline, A2/C4 y checkpoints posteriores a los documentos aquí citados.
- Resolver contradicciones entre NEXT-SESSION.md, 2026-12-03-NAVIGATION-ARCHITECTURE-AUDIT.md y 2026-12-03-WATER-FINAL-RUNTIME-VALIDATION.md: orden temporal, SHA exacto y estado final de cada escenario.
- Confirmar validación de 87a889b, 87953e5, d97afef y commits posteriores relevantes.
- Buscar recuperación de untracked perdidos: reflogs/objects alcanzables, archivos temporales, laboratorios, logs y backups disponibles. No ejecutar recuperación destructiva, no crear sustitutos ni borrar.
- Proponer reconstrucción documental indicando qué puede reconstruirse con certeza y qué queda irrecuperable/desconocido.
- No modificar producción, tests, mundos, scripts ni documentación; no sincronizar, limpiar, podar, resetear, stash, checkout ni commit/push.
- No ejecutar gradlew clean. No tocar run/, build/ ni mundos.
- Entregar tabla CONFIRMADO/PROBABLE/DESCONOCIDO, evidencias, rutas, SHAs y siguiente acción.

## 12. Límites de esta reconstrucción

- Reconstruido por ChatGPT desde documentos sobrevivientes leídos en /workspace, el resumen de reconciliación aportado por el usuario y checkpoints visibles.
- No se ejecutó Git, Gradle ni Minecraft desde ChatGPT.
- No se inspeccionó cada archivo de producción; los informes describen implementaciones en SHAs específicos.
- NEXT-SESSION contiene secciones históricas y contradicciones explícitas; no se resolvieron por inferencia.
- Este checkpoint es un índice maestro reconstruido, no prueba de recuperación de los archivos untracked perdidos.

---

## 13. ADDENDUM DE VIGENCIA — 04-dic-2026

### Estado Git comprobado

- Repositorio: `chipoodle/DevilRpg`; rama `feature/autonomous-village`.
- HEAD base: `bdb05a515afe254cf55c387269ad3c6c2ce5d669` (`fix(client): align camera reflection with 1.21.1 signature`).
- `git_compare` contra `origin/feature/autonomous-village`: `relation=identical`, `localOnly=0`, `remoteOnly=0`.
- Árbol actual: seis archivos tracked modificados (dos producción, dos pruebas y `docs/CONTINUAR.md`/`docs/PENDIENTE.md`), cero staged; checkpoint histórico y reporte de rescate acuático son untracked. No hay commit nuevo ni push de los cambios actuales.
- Stash preservado: `1ea2b1c6aa2aa98d5cabdc63316159e755d16403`. No eliminar hasta inspeccionar íntegramente las versiones guardadas y confirmar que no hay contenido único.

### Corrección de rescate acuático de guardias

Informe técnico: `2026-12-04-GUARD-WATER-PRIORITY-FIX.md`.

Se detectó y corrigió la prioridad de arranque del Goal: rescate desde el primer tick de agua, independencia de un destino de patrulla/retorno/almacén, destino provisional cuando sea necesario, recuperación de `tick()` si el destino es nulo y rearme del episodio agotado al evaluar el Goal en suelo seco. El controlador sigue delegando movimiento a Brain/WALK_TARGET; el combate mantiene prioridad dentro de `tick()`.

Archivos modificados:
- `src/main/java/com/chipoodle/devilrpg/entity/goal/GuardWaterEscapePolicy.java`
- `src/main/java/com/chipoodle/devilrpg/entity/goal/VillagerGuardGoal.java`
- `src/test/java/com/chipoodle/devilrpg/entity/goal/GuardWaterEscapePolicyTest.java`
- `src/test/java/com/chipoodle/devilrpg/entity/WaterEscapeControllerTest.java`

### Validación de árbol de trabajo

Comando: `gradle compileJava compileTestJava policyTest` (Java 21, Gradle Wrapper 8.8, `/workspace`). Resultado: `BUILD SUCCESSFUL`, exit code 0, duración 7m07s. `GUARD_WATER_ESCAPE_POLICY_TEST` 9 aserciones; `WATER_ESCAPE_CONTROLLER_TEST` 119; `GUARD_MARCH_POLICY_TEST` 11; `MINION_HEALTH_PRESERVATION_POLICY_TEST` 9. Todas las pruebas incluidas en `policyTest` finalizaron OK.

Este PASS pertenece al árbol de trabajo derivado del HEAD base `bdb05a51`; no atribuirlo a un commit posterior inexistente.

### Evidencia runtime parcial — 04-dic-2026

- `guard-water-priority-20261204b`: servidor dedicado aislado, `REST_PRIORITY`, PASS 8/8; descanso verificado, destino inicialmente null, Goal inicia y llega al primer intento sin takeover de retorno/almacén/marcha.
- `guard-water-priority-20261204d`: PASS 10/10; además selecciona orilla segura `-12,-61,-12` y solicita `WALK_TARGET` hacia ella. El test termina al confirmar la solicitud, no demuestra llegada física.
- Run C fue una fixture sin parche efectivo por CRLF/LF; no es fallo de producción. Run E no inició servidor por una guarda de init script inconsistente con el radio reducido de agua; corregida la guarda después del intento.
- Detalle, rutas y límites: `2026-12-04-GUARD-WATER-PRIORITY-FIX.md`.

### Pendientes y reglas vigentes

- Runtime Minecraft restante: observar salida física del agua y apoyo seco; comprobar reanudación de tareas; probar marcha programada, combate, agotamiento/rearme y regresiones de patrulla/equipo/retorno/descanso. Usar mundo/GameDir desechables y política unattended.
- Minion health preservation: política y prueba pasaron; no hay evidencia nueva de runtime de adopción/cambio de nivel/pasivos.
- Las clases grandes (`VillageGenerator`, `VillageManager`, `NavExecutor`, `AggressiveZombieEntity`, `VillagerGuardGoal`, `NavPlanner`) requieren mapa de responsabilidades antes de cualquier refactor; no iniciar extracción solo por tamaño.
- Harness no es participante obligatorio; usarlo solo si el usuario lo solicita. La política vigente está en `CHATGPT-COLLABORATION-POLICY.md`.
- No ejecutar `clean`, no tocar mundos/logs/laboratorios ni borrar/mover archivos. No hacer commit/push sin revisar el diff final y decidir el alcance.
