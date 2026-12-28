# Bitácora de implementación — Asentamientos militares y guardia compañero

**Documento de diseño:** [GUARD-SETTLEMENTS-AND-COMPANION-DESIGN.md](GUARD-SETTLEMENTS-AND-COMPANION-DESIGN.md)  
**Estado actual:** FASE 0 BLOQUEADA — auditoría estática PASS; baseline Gradle autorizado detenido por timeout en Neoform/Vineflower antes de compilar; caracterización y runtime pendientes  
**Rama canónica:** `feature/autonomous-village`  
**Formato:** registro cronológico. Añadir entradas; no reescribir resultados anteriores.

---

## 1. Propósito y reglas

Esta bitácora registra qué se hizo realmente para materializar el diseño, qué pruebas se ejecutaron, qué evidencia existe y qué queda pendiente.

No sustituye:
- El diseño funcional/técnico, que está en `GUARD-SETTLEMENTS-AND-COMPANION-DESIGN.md`.
- El backlog operativo, que está en `../../PENDIENTE.md`.
- El estado consolidado del proyecto, que está en `../../ESTADO-ACTUAL.md`.

### Reglas de registro

1. Una fase puede estar `NOT_STARTED`, `IN_PROGRESS`, `BLOCKED` o `COMPLETE`.
2. Un criterio de prueba puede estar `PASS`, `FAIL`, `NOT_RUN` o `BLOCKED`.
3. No declarar una fase `COMPLETE` solo por compilar o por crear las clases/recursos.
4. Cada entrada debe identificar fecha, SHA probado, archivos principales, comandos/tareas, resultados y rutas de evidencia.
5. Registrar también fallos, experimentos inválidos y correcciones; no borrar ni maquillar evidencia.
6. Al cerrar una fase, actualizar esta bitácora, `PENDIENTE.md`, `ESTADO-ACTUAL.md` y el mapa de arquitectura.
7. No avanzar a una fase posterior si quedan fallos de aceptación que afecten su contrato, salvo que estén explícitamente bloqueados y aislados.
8. Mantener el trabajo en `feature/autonomous-village`; no crear ramas ni worktrees.

## 2. Estado por fases

| Fase | Alcance | Estado | Criterio mínimo de salida |
|---|---|---|---|
| 0 | Auditoría, contratos, baseline y pruebas de caracterización | **IN_PROGRESS** | Auditoría estática registrada; falta ejecutar baseline Gradle y cerrar caracterización/pruebas requeridas |
| 1 | Worldgen de asentamientos militares | NOT_STARTED | Estructuras visibles, variadas, separadas y sin alterar aldeas vanilla |
| 2 | Guarnición estacionada y reclutamiento | NOT_STARTED | Guardias defienden puestos; reclutamiento real y límite por jugador |
| 3 | Compañero: seguimiento, combate, persistencia y dimensiones | NOT_STARTED | Seguimiento fiable sin duplicados, pérdida o chunks forzados |
| 4 | Equipo y especializaciones Guerrero/Arquero/Mago | NOT_STARTED | Inventario seguro y tres estilos de combate distintos |
| 5 | XP, atributos y árboles de habilidades | NOT_STARTED | Progresión determinista/persistente, hitos y balance validados |
| 6 | Resurrección en asentamiento | NOT_STARTED — DISEÑO EN EVALUACIÓN | Solo iniciar tras decisión explícita del usuario |

## 3. Baseline previo a implementar

### Entrada 2026-12-27 — Diseño documentado

- **Tipo de trabajo:** documentación exclusivamente.
- **HEAD de referencia antes de esta documentación:** `580aca6e996743c657fdd9ff41ec58ec5eece6ab` (rama `feature/autonomous-village`).
- **Estado Git al iniciar:** archivos rastreados limpios; rama sincronizada con `origin/feature/autonomous-village`; archivos locales no rastreados preservados.
- **Código de gameplay modificado:** ninguno.
- **Recursos/worldgen modificados:** ninguno.
- **Build/test ejecutado en esta tarea:** no requerido; solo documentación.
- **Resultado:** diseño principal y bitácora creados; integración con documentos de continuidad/pendientes registrada en el mismo bloque documental.
- **Resurrección:** sigue en evaluación, no implementada ni aprobada como requisito cerrado.

### Estado actual de los componentes previos (contexto, no PASS nuevo)

- Existe el paquete `guard/` con identidad histórica de espadachín/arquero, equipo base, progresión histórica, navegación, combate, eventos de restauración y API `GuardService.recruit(Villager, role)`.
- La API de reclutamiento no constituye una interacción jugable: no hay menú/coste/ownership de compañero en el sistema actual.
- No hay worldgen activo de los nuevos asentamientos descritos en el diseño.
- El runtime actual no tiene un compañero con seguimiento/propietario ni los árboles Guerrero/Arquero/Mago.
- El sistema de skills del jugador y los minions tienen sus propios contratos y no deben reutilizarse para el guardia.

## 4. Plantilla para cada entrada futura

Copiar este bloque al final de la sección 5:

```markdown
### YYYY-MM-DD — Fase N: título

- **Estado:** IN_PROGRESS / BLOCKED / COMPLETE.
- **SHA inicial / SHA probado:**
- **Objetivo y alcance:**
- **Archivos de producción modificados:**
- **Recursos / registros / NBT afectados:**
- **Pruebas añadidas o modificadas:**
- **Comandos / tareas ejecutadas:**
- **Resultados:** PASS / FAIL / NOT_RUN / BLOCKED, con conteos.
- **Runtime:** mundo/GameDir desechable, servidor/cliente, dimensiones y límites probados.
- **Evidencia:** rutas de logs/reportes/capturas.
- **Riesgos y regresiones comprobados:**
- **Pendiente siguiente:**
- **Commit / publicación:**
```

No registrar un bloque como COMPLETE hasta que se hayan cumplido todos los criterios de salida del diseño y no haya regresiones conocidas.

## 5. Registro cronológico de implementación

### 2026-12-27 — Fase 0: auditoría estática inicial

- **Estado:** IN_PROGRESS (auditoría estática PASS; fase global aún no cerrada).
- **SHA inicial / SHA auditado:** `7da691f3f500bd57db77bc0202b3cc2d36e2e758`.
- **Rama / sincronización:** `feature/autonomous-village`; fetch/status/compare previos confirmaron `relation=identical`, cero divergencia.
- **Objetivo y alcance:** caracterizar el sistema de guardias actual antes de crear estructuras y modo compañero. Revisados identidad/NBT, sincronización, alta, restauración, goals, navegación, equipo, progresión, kill attribution, registros, GUI/red, recursos worldgen y tests.
- **Archivos de producción inspeccionados:** paquete `src/main/java/com/chipoodle/devilrpg/guard/` completo; `ModEntities`, `ModCapabilities`, `ModContainers`, `ModNetwork`; `CommonForgeInteractionEventSubscriber`, `GuardTradeDisplayMixin`, `GuardVillagerRenderer`, `VillagerSwingAnimSubscriber`, `GuardArcherRangePolicy`, `VillagerGuardGoal` (solo para identificar el goal legacy).
- **Recursos / registros / NBT afectados:** inspeccionados sin cambios. No hay `data/devilrpg/worldgen`; no hay nuevos StructureSet/structures/templates ni UI/payload/owner record de compañero.
- **Pruebas revisadas:** `GuardProgressionPolicyTest` (35 checks, incluye las ocho claves NBT históricas, progresión y atributos); `GuardArcherRangePolicyTest` (9 assertions); wiring de `policyTest`; políticas históricas `GuardMarchPolicyTest`/`GuardWarehouseTripPolicyTest` y `VillageGuardLoadoutPolicyTest`/`VillageGuardCombatStatsPolicyTest`. `VillagePersistenceIntegrationTest` prueba VillageSavedData, no el NBT de una entidad compañero.
- **Harnesses:** el `tools/arnes/GuardHarness.java` versionado pertenece al sistema viejo: importa VillageManager/VillageGenerator/VillagerGuardGoal y FakePlayer. No se considera harness válido del paquete productivo actual. No se encontró un harness vigente dedicado a GuardService/GuardCombatGoal + owner/companion.
- **Resultados:** auditoría estática PASS; inventario de tests PASS; Gradle `compileJava compileTestJava policyTest` NOT_RUN; nuevas caracterizaciones NOT_RUN; runtime dedicado/cliente NOT_RUN.
- **Runtime:** no se arrancó Minecraft, servidor ni cliente; no se abrió ni modificó ningún mundo.
- **Evidencia:** [informe de Fase 0](GUARD-SETTLEMENTS-PHASE-0-AUDIT-2026-12-27.md).
- **Código/recursos de gameplay modificados:** ninguno. No se añadieron tests todavía.
- **Riesgos detectados:** autoridad MOVE/LOOK compartida por GuardCombatGoal; GuardService.recruit carece de ownership/provenance/eligibility; GuardLoadout.ensureBaseline puede reemplazar el equipo/foco del companion; progresión histórica depende del máximo de AggressiveZombieSpawnProfile; no hay record de owner ni UI/red; no hay worldgen de asentamientos.
- **Pendiente siguiente:** obtener autorización para ejecutar exactamente `gradle --no-daemon compileJava compileTestJava policyTest`, Java 21, directorio `/workspace`; registrar resultado y decidir qué nuevas pruebas de caracterización C0-01..C0-07 hacen falta antes de cerrar Fase 0.
- **Commit / publicación:** `98a43607fee106ee93d1c11cd1ce173b599aabef` (`docs: audit guard companion phase zero`); push sin force completado y verificación posterior `relation=identical`, cero divergencia.

### 2026-12-27 — Fase 0: intento de baseline y bloqueo de Neoform

- **Estado:** BLOCKED. La auditoría estática permanece PASS; no se puede declarar el baseline compilado ni completar las caracterizaciones.
- **SHA probado:** `98a43607fee106ee93d1c11cd1ce173b599aabef` en `feature/autonomous-village` (el cambio respecto al SHA de inspección `7da691f3f500bd57db77bc0202b3cc2d36e2e758` fue documental).
- **Comando ejecutado:** `gradle --no-daemon compileJava compileTestJava policyTest`, Gradle Wrapper 8.8, Java 21, `/workspace`. Dos intentos con timeout 90 s y un intento autorizado con timeout 600 s.
- **Resultado:** los tres intentos finalizaron por timeout en `:createMinecraftArtifacts`, durante `decompile` ejecutado por `org.vineflower:vineflower:1.10.1`. La ejecución de 600 s corresponde al job `adc3514b-9d00-44b5-90b7-43b177c977ba`; resultado `exitCode=137`, `timedOut=true`, duración 600271 ms. No se alcanzaron `compileJava`, `compileTestJava` ni `policyTest`.
- **Diagnóstico observable:** Neoform cargó su manifest de 131 artefactos; descargas de JSON, client, server y mappings finalizaron y las tareas `mergeMappings`, `stripClient`, `extractServer`, `stripServer`, `merge` y `rename` usaron caché. El último paso anunciado fue `decompile`/Vineflower. `build/tmp/createMinecraftArtifacts/nfrt-problem-report.json` contiene `[]`, por lo que no hay un error Neoform reportado; el timeout no demuestra por sí solo OOM ni un defecto de fuente. `gradle.properties` fija `org.gradle.jvmargs=-Xmx3G`.
- **Dependencias del gate:** `policyTest` depende de `testClasses`; la compilación de tests depende de la salida principal y de los artefactos Minecraft. No es válido declarar que las pruebas puras pasaron ni reutilizar clases antiguas para saltar la preparación faltante.
- **Evidencia histórica separada:** los logs locales `build/final-compile.log` y `build/chatgpt-arcane-final-compile.log` reflejan ejecuciones Windows con `createMinecraftArtifacts UP-TO-DATE`; no validan esta ejecución Linux ni el SHA probado.
- **Cambios y runtime:** ningún archivo de gameplay, recurso, registro o mundo fue modificado. No hubo compilación, prueba de política ni arranque Minecraft atribuible a este intento.
- **Siguiente acción:** diagnosticar rendimiento/avance de Neoform `decompile` en AegisDesk Linux, considerando el volumen montado `/workspace` y la caché de artefactos; volver a ejecutar el gate completo cuando el problema esté resuelto. No cambiar código de gameplay ni desactivar el paso de artefactos como workaround.
- **Evidencia principal:** [informe de auditoría Fase 0](GUARD-SETTLEMENTS-PHASE-0-AUDIT-2026-12-27.md).


