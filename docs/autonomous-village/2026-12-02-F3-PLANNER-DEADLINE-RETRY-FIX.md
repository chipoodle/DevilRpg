# F3 — Corrección del timeout del planificador local

**Estado:** IMPLEMENTADO EN GITHUB · VALIDACIÓN HARNESS PENDIENTE  
**Base:** `07c5740f66cd9fd8bd4e657bcc76a3611e3a6278`  
**HEAD de implementación y tests:** `87a889b96825533cd8fbf135367b19dbcee51efb`

## 1. Diagnóstico aceptado

Harness confirmó que el aborto por el deadline de reloj de pared de 30 ms en `NavPlanner.planImpl` se devolvía con `hitBudget=true`, indistinguible del agotamiento real de `MAX_EXPANSIONS`. `NavExecutor.tryPlan` interpretaba ambos casos como presupuesto agotado y aplicaba el backoff exponencial de 40→80 ticks, dejando al zombi en PLANNING aunque el objetivo táctico y la LOS fueran correctos.

## 2. Corrección

### NavPlanner

- `NavPlanner.Result` ahora expone `hitDeadline` además de `hitBudget`.
- El aborto por reloj establece ambos flags: `hitBudget=true` conserva compatibilidad con el contrato inconcluso existente y `hitDeadline=true` identifica la causa precisa.
- El agotamiento de expansiones establece `hitBudget=true`, `hitDeadline=false`.
- El constructor de cuatro argumentos se conserva como sobrecarga compatible y asigna `hitDeadline=false`.
- El resumen del plan incluye `deadline=true|false`; la razón de métricas distingue deadline de presupuesto de expansiones.
- `MAX_PLAN_MILLIS=30` no cambia.

### NavExecutor

- Nuevo contador `deadlineRetries`, independiente de `budgetRetries` y del contador duro de presupuestos sin progreso.
- Ante un deadline, permite **dos reintentos**, cada uno en el tick siguiente (`nextPlanAt=now+1`).
- Estos reintentos no modifican `budgetHits`, `budgetRetries`, `budgetBackoff`, `nextBudgetRetryAt` ni `presupuestosSinProgresoTotal`.
- Si el plan termina dentro del deadline, el contador se limpia.
- Si el deadline se repite tras los dos reintentos, se delega al flujo de recuperación de presupuesto preexistente; no existe bucle infinito.
- El contador se reinicia junto con los resets del ciclo de objetivo/misión/terreno.

### Política y pruebas

- Nueva política pura `NavPlanningDeadlinePolicy`, límite de dos reintentos.
- `NavPlannerStateTest` incorpora siete comprobaciones para el límite, incremento, saturación, distinción deadline/expansiones y constructor compatible.
- No se modificó `build.gradle`: la suite `NavPlannerStateTest` ya está registrada en `policyTest`.

## 3. Límites preservados

- No se elevó el deadline de 30 ms.
- No se cambió el presupuesto de expansiones (900 por plan).
- No se cambió ventana/radio, waypoint, NavExecutor como autoridad única, navegación vanilla, memoria de persecución, daño, melee, spawn, FOLLOW_RANGE ni mecánica de asedio.
- No se cambió la lógica de recuperación para agotamiento real de expansiones, salvo que ahora el timeout debe agotar primero sus dos reintentos rápidos antes de caer en ella.

## 4. Archivos modificados

1. `src/main/java/com/chipoodle/devilrpg/entity/nav/NavPlanner.java`
2. `src/main/java/com/chipoodle/devilrpg/entity/nav/NavExecutor.java`
3. `src/main/java/com/chipoodle/devilrpg/entity/nav/NavPlanningDeadlinePolicy.java` (nuevo)
4. `src/test/java/com/chipoodle/devilrpg/entity/nav/NavPlannerStateTest.java`

## 5. Validación pendiente

ChatGPT modificó los archivos directamente en GitHub y revisó el contenido publicado. **No ejecutó Gradle, policyTest, lint ni Minecraft runtime. No declarar PASS.**

Harness debe validar el HEAD exacto `87a889b96825533cd8fbf135367b19dbcee51efb`:

### Gate estático

- `compileJava`
- `compileTestJava`
- `policyTest` completo, incluyendo `NavPlannerStateTest`
- lint estricto
- `git diff --check`
- confirmar árbol tracked limpio y que Harness no modificó producción/tests/docs.

### Runtime focalizado

Usar mundos y fixtures desechables. No tocar el mundo original.

1. Repetir F3 a 35 bloques, tres corridas de 120 ticks, jugador quieto y LOS despejada.
2. En escenario normal: confirmar que la ruta se obtiene y comienza a moverse sin pausas artificiales.
3. Forzar un deadline reproducible del primer plan sin alterar el código de producción (fixture/condición de CPU o instrumentación aislada): confirmar evento `PLAN_DEADLINE_RETRY`, reintento en el tick siguiente y ausencia de `esperaDePresupuesto` de 80 ticks.
4. Forzar deadlines persistentes: confirmar exactamente dos reintentos rápidos y luego `PLAN_DEADLINE_FALLBACK`, seguido del flujo de backoff acotado existente.
5. Forzar agotamiento real de expansiones: confirmar que `hitDeadline=false` y que se conserva el backoff anterior.
6. Confirmar que una planificación exitosa limpia `deadlineRetries`.
7. Regresión de adquisición/memoria/radios 48/60/61, RAID_MOVE, carga de bola de fuego y melee. No reabrir ni ampliar campañas A2/C4.

### Criterios de aceptación

- F3: TRAVERSING en ≤2 ticks en escenario de ruta normal y al menos 8 bloques de desplazamiento en 120 ticks, 3/3 corridas.
- Deadline transitorio: no provoca el backoff de 80 ticks; reintenta al siguiente tick, máximo dos veces.
- Deadline persistente: degradación acotada al comportamiento anterior.
- Expansiones agotadas: comportamiento anterior intacto.
- Asedio y combate: sin regresiones.
- Todo resultado debe separar PASS, FAIL y NOT_RUN. NOT_RUN no equivale a PASS.

## 6. Próximo paso

Ejecutar la validación descrita en este documento sobre el SHA exacto. Si aparece cualquier fallo, informar primero la evidencia y el archivo/método implicado; no modificar código desde Harness.
