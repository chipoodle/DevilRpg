# Reconciliación y publicación — persecución táctica reanudable

**Fecha:** 08-dic-2026  
**Repositorio:** `chipoodle/DevilRpg` · `/workspace`  
**Rama:** `fix/nav-planner-resumable-zombies`  
**HEAD publicado actual:** `5fad90cf` (la base original era `2d152fb2`).  
**Estado:** compilación completa PASS; suite `gradle test` PASS; runtime táctico NOT RUN. Rama WIP publicada, aún no integrada.

## Alcance y cambios locales preservados

Se revisaron los cuatro cambios locales existentes, todos pertenecientes a la misma corrección:

- `NavPlanner.java`: instrumentación usa `MinecraftServer.getTickCount()` para obtener un contador monotónico del servidor; retorna -1 si el nivel no tiene servidor.
- `NavPlanningTickBudget.java`: detecta reinicio del contador de ticks (nuevo servidor en la misma JVM) y limpia leases/owners de la época anterior.
- `NavPlanningTickBudgetTest.java`: agrega regresión para el reinicio del contador de 500 a 0 y evita conservar owners de la instancia previa.
- `2026-12-06-RESUMABLE-ZOMBIE-PURSUIT.md`: actualiza el gate estático previamente registrado y mantiene explícito que el runtime táctico sigue pendiente.

No se descartó, reescribió ni separó ninguno de estos cambios.

## Git y publicación

- `git fetch origin`: completado.
- `git_compare fix/nav-planner-resumable-zombies`: `relation=identical`, `localOnly=0`, `remoteOnly=0` antes del nuevo commit.
- Los cambios estaban unstaged; no había cambios staged.
- Commits publicados en la sesión: `dca91126` (fix del presupuesto por época), `9cb25bf6` (reconciliación documental), `240ae96d` (evidencia de build) y `5fad90cf` (checkpoint actualizado).
- Push normal verificado hasta `5fad90cf` en `origin/fix/nav-planner-resumable-zombies`.
- `git_fetch` posterior + `git_compare`: `relation=identical`, `localOnly=0`, `remoteOnly=0`.
- `git_status`: rama limpia y sincronizada con origin en la última verificación.
- La rama temática se conserva; no se cambió a la rama predeterminada ni se fusionó.
- La publicación es WIP explícito hasta completar runtime táctico; compilación y suite headless ya pasaron. No integrar antes de runtime.

## Entorno y reintento extendido (08-dic)

- AegisDesk responde READY; sistema Linux amd64. Runtime de AegisDesk Java 25, pero el proyecto define toolchain Java 21; los comandos de compilación se ejecutan con Java 21.
- `gradle.properties` configura `org.gradle.jvmargs=-Xmx3G`, `org.gradle.daemon=false` y `org.gradle.vfs.watch=false`.
- El output previo muestra que `transformSources` quedó cacheado y la tarea `recompile` llegó a iniciar la compilación de 5364 fuentes; el siguiente cuello de botella observado fue `compiledWithNeoForge`. Por eso se amplía el timeout en vez de volver a cortar a los 90/300 segundos.
- Reintento extendido completado: `gradle compileJava compileTestJava --console=plain`, Java 21, job AegisDesk `d837a035-8d31-46f4-811b-f9198e1a3956`, exit 0 en 19m45s. Resultado terminal registrado abajo.

## Validación intentada en esta sesión

1. `gradle test`, Java 21, `/workspace`, job inicial `f26735f5-8175-4e69-b278-5c49f6a077ec`: se detuvo sin resultado final recuperable. No clasificar como PASS ni como fallo de tests.
2. `gradle compileJava compileTestJava --console=plain`, Java 21, job `d837a035-8d31-46f4-811b-f9198e1a3956`: **SUCCEEDED**, exit 0, 19m45s. NeoForge completó `sourcesWithNeoForge` en 654.75s y `compiledWithNeoForge` en 1006.32s; después `compileJava`, `processResources`, `classes` y `compileTestJava` completaron. Resultado literal: `BUILD SUCCESSFUL in 19m 45s`, 4 actionable tasks (3 executed, 1 up-to-date). Solo advertencias de API deprecated y operaciones unchecked; no errores.
3. Validación focalizada independiente: `javac` compiló `NavPlanningTickBudget.java` y `NavPlanningTickBudgetTest.java` con Java 21; ejecución directa de `NavPlanningTickBudgetTest` terminó exit 0: `NAV_PLANNING_TICK_BUDGET_TEST: 10 assertions`.
4. Suite completa `gradle test --console=plain`, Java 21, job `4212f629-4cf5-4292-9b0f-564b2ece79c1`: **SUCCEEDED**, exit 0, `BUILD SUCCESSFUL in 6m 11s`, 16 actionable tasks (8 executed, 8 up-to-date).
   - `policyTest`: PASS; incluye `GUARD_WATER_ESCAPE_POLICY_TEST` (10), `GUARD_MARCH_POLICY_TEST` (11), `WATER_ESCAPE_CONTROLLER_TEST` (137), `MINION_HEALTH_PRESERVATION_POLICY_TEST` (9), suites de navegación, BREAK/BUILD/DROP/escaleras, asedio y demás políticas.
   - `SKILL_CAPABILITY_INTEGRATION_TEST: OK (416 assertions)`.
   - `VILLAGE_PERSISTENCE_INTEGRATION_TEST: OK (648 assertions)`.
   - `NAV_PLANNING_TICK_BUDGET_TEST: 10 assertions`; `NAV_PLANNER_STATE_TEST: OK`; `NAV_PLANNER_METRICS_TEST: OK (68 comprobaciones)`.
   - `NAV_SCENARIO_CONTRACT_TEST: OK (253 comprobaciones)`, pero su salida explícitamente indica que valida contrato declarado, NO evidencia runtime.
   - `PoiPersistenceReport.autotest: PASS casos=15 fallos=0`; `FOOD_INTEGRATION_TEST: OK`; `FOOD_STATE_NBT_TEST: OK`.
   - Advertencia de entorno: JNA no pudo mapear biblioteca nativa temporal por restricción de memoria/ejecución del contenedor; el test de persistencia continuó y terminó PASS con 648 assertions. También aparecen avisos de terminal avanzado y deprecaciones Gradle; no provocaron fallo.

**Conclusión de validación:** compilación global PASS; suite completa `gradle test` PASS; prueba focalizada del presupuesto PASS. Esto es evidencia estática/integración headless, no sustituye runtime táctico real. Runtime táctico sigue NOT RUN.

### Intentos anteriores (históricos)

Intento inicial de `gradle test` (job `f26735f5-8175-4e69-b278-5c49f6a077ec`): se detuvo sin resultado terminal recuperable. Quedó supersedido por el job `4212f629-4cf5-4292-9b0f-564b2ece79c1`, que finalizó PASS en 6m11s.
Intentos históricos de compilación con ventanas de 90/300 segundos (incluido job `014a1ecc-3d35-4b55-9526-acb5af54431d`) terminaron por timeout durante `compiledWithNeoForge`; fueron superados por el reintento extendido `d837a035-8d31-46f4-811b-f9198e1a3956`, que completó el build global PASS.
La validación focalizada anterior está registrada en el punto 3 de la sección de validación actual.
Los timeouts históricos fueron detenidos de forma controlada; no se ejecutó `clean` ni se modificaron los mundos.

**Conclusión anterior supersedida:** el estado vigente es compilación global PASS, prueba focalizada PASS y suite completa `gradle test` PASS. Runtime táctico aún NOT RUN.

## Pendientes reales de esta rama

- Runtime táctico no-siege en GameDir desechable: objetivo sin LOS, y campaña con hasta 17 zombis simultáneos.
- Medir progreso físico, deadlines/ticks y presupuesto agregado.
- Regresión de BREAK/BUILD, escaleras, DROP y asedio.
- Ejecutar runtime táctico no-siege aislado y capturar evidencia de progreso físico y presupuesto; compilación y suite headless ya están PASS.
- Solo después de esas validaciones considerar merge a `feature/autonomous-village`.

El modo `raid` del harness A2N no es fixture válido para esta corrección porque excluye el camino táctico fuera de asedio.

## Reconciliación de estados heredados: guardias y skills

- **Guardias:** no se registra como pendiente de implementación el estado «Asaltando la guarida». La corrección `GuardMarchPolicy` ya está aplicada; el rescate acuático y la prioridad de guardia tienen evidencia estática y runtime documentada (Run K, 15/15). Las pruebas adicionales de regresión de ciclo normal/combate/marcha son cobertura complementaria, no evidencia de que el comportamiento base siga roto.
- **Skills:** no se registra como pendiente la asignación de Mana Pool ni el funcionamiento general del árbol. El subsistema tiene evidencia de `SKILL_CAPABILITY_INTEGRATION_TEST` (416 assertions) y está operativo según el estado vigente comunicado por el usuario. Las notas antiguas sobre ausencia de cliente real son límites históricos de esas pruebas, no un defecto actual que deba reabrirse.
- La optimización de snapshots NBT de minions permanece como propuesta de rendimiento, no como defecto funcional ni tarea bloqueante de esta rama.

## Preservación

No se ejecutó `clean`, reset, stash, borrado de mundos ni modificación de `run/`. No se lanzó Minecraft runtime. Compilación y suite `gradle test` terminaron normalmente con PASS.
