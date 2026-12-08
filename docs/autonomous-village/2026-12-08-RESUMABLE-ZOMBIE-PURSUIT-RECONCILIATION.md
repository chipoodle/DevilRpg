# Reconciliación y publicación — persecución táctica reanudable

**Fecha:** 08-dic-2026  
**Repositorio:** `chipoodle/DevilRpg` · `/workspace`  
**Rama:** `fix/nav-planner-resumable-zombies`  
**HEAD base:** `2d152fb2`  
**Estado:** cambios revisados; validación Gradle bloqueada en preparación de artefactos NeoForge; runtime táctico NOT RUN. Se documenta como WIP publicado, no integrado.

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
- Commit publicado: `dca91126` (`fix(nav): reset planning budget across server epochs`).
- Push normal completado: `2d152fb2..dca91126` a `origin/fix/nav-planner-resumable-zombies`.
- `git_fetch` posterior + `git_compare`: `relation=identical`, `localOnly=0`, `remoteOnly=0`.
- La rama temática se conserva; no se cambió a la rama predeterminada ni se fusionó.
- La publicación es WIP explícito porque la validación fresca quedó bloqueada; no equivale a aprobación para integrar.

## Validación intentada en esta sesión

1. `gradle test`, Java 21, `/workspace`, job `f26735f5-8175-4e69-b278-5c49f6a077ec`: permaneció RUNNING más de 26 minutos sin resultado final recuperable. Se detuvo para evitar un proceso indefinido. Estado final CANCELLED / COMMAND_INTERRUPTED. **No clasificar como PASS ni como fallo de tests.**
2. `gradle compileJava compileTestJava`, Java 21: la primera ejecución de 90 segundos quedó en `:createMinecraftArtifacts/transformSources`. Tras generar caché, los reintentos mostraron `transformSources` y `recompile` como cacheados y llegaron a `compiledWithNeoForge` (compilación de 5364 fuentes); dos ventanas de 90 segundos y una de 300 segundos finalizaron por timeout (exit 137). El último job fue `014a1ecc-3d35-4b55-9526-acb5af54431d`, estado final TIMED_OUT. No se obtuvo salida de error del compilador.
3. Validación focalizada independiente: `javac` compiló `NavPlanningTickBudget.java` y `NavPlanningTickBudgetTest.java` con Java 21; ejecución directa de `NavPlanningTickBudgetTest` terminó exit 0: `NAV_PLANNING_TICK_BUDGET_TEST: 10 assertions`. Esto valida el cambio del coordinador y su regresión, pero no sustituye la compilación del proyecto ni compila el cambio de instrumentación en `NavPlanner.java`.
4. `gradle --status` después de detener los jobs iniciales confirmó exit 0 y que no quedaban daemons activos. Los jobs fueron detenidos de forma controlada; no se ejecutó `clean`.

**Conclusión de validación:** PASS focalizado para `NavPlanningTickBudget` (10 assertions); compilación global y `gradle test` BLOCKED/TIMED_OUT dentro de `compiledWithNeoForge`, sin evidencia de error de compilación ni de fallo de tests. El siguiente intento debe centrarse en la etapa de compilación de NeoForge (5364 fuentes) y no volver a atribuir el bloqueo a `transformSources`, que quedó cacheado.

## Pendientes reales de esta rama

- Runtime táctico no-siege en GameDir desechable: objetivo sin LOS, y campaña con hasta 17 zombis simultáneos.
- Medir progreso físico, deadlines/ticks y presupuesto agregado.
- Regresión de BREAK/BUILD, escaleras, DROP y asedio.
- Repetir compile/tests después de resolver el bloqueo `transformSources`.
- Solo después de esas validaciones considerar merge a `feature/autonomous-village`.

El modo `raid` del harness A2N no es fixture válido para esta corrección porque excluye el camino táctico fuera de asedio.

## Reconciliación de estados heredados: guardias y skills

- **Guardias:** no se registra como pendiente de implementación el estado «Asaltando la guarida». La corrección `GuardMarchPolicy` ya está aplicada; el rescate acuático y la prioridad de guardia tienen evidencia estática y runtime documentada (Run K, 15/15). Las pruebas adicionales de regresión de ciclo normal/combate/marcha son cobertura complementaria, no evidencia de que el comportamiento base siga roto.
- **Skills:** no se registra como pendiente la asignación de Mana Pool ni el funcionamiento general del árbol. El subsistema tiene evidencia de `SKILL_CAPABILITY_INTEGRATION_TEST` (416 assertions) y está operativo según el estado vigente comunicado por el usuario. Las notas antiguas sobre ausencia de cliente real son límites históricos de esas pruebas, no un defecto actual que deba reabrirse.
- La optimización de snapshots NBT de minions permanece como propuesta de rendimiento, no como defecto funcional ni tarea bloqueante de esta rama.

## Preservación

No se ejecutó `clean`, reset, stash, borrado de mundos ni modificación de `run/`. No se lanzó Minecraft runtime. Los jobs Gradle detenidos quedaron confirmados CANCELLED y sin daemons activos.
