# A2 · Recuento forense de run AB y corrección del presupuesto de túnel

**Fecha:** 10-dic-2026  
**Rama:** `fix/nav-planner-resumable-zombies`  
**SHA del runtime analizado:** `e846b017`  
**Run:** `nav-siege-dropfix-full-20261209ab`  
**Traza:** `build/a2n/nav-siege-dropfix-full-20261209ab/nav-trace.log`  
**Estado:** causa del límite de túnel confirmada en código y traza; corrección implementada; validación Gradle/runtime posterior todavía pendiente.

## 1. Resultado que permanece vigente

El run AB completó Phase A=3000 y Phase B=12000 explícitos y obtuvo `C4_PASS (raid)`. Sin embargo, el veredicto A2 siguió **OPEN**: solo 5/8 atacantes entraron al perímetro antes del tick 12.000, por debajo del mínimo 6/8; ningún atacante superviviente estaba dentro al tick 12.000 y dos supervivientes no mostraron progreso suficiente en la ventana final.

Este informe no modifica ni reduce los criterios de `A2-ACCEPTANCE-CRITERIA.md`.

## 2. Recuento directo de la traza: corrección al censo previo

Se volvió a recorrer el archivo completo de eventos filtrando por UUID exacto. El recuento por entidad corrige una cifra del informe `2026-12-10-A2-GAP-RUNAB-FORENSICS.md`: para IDX7, `GLOBAL_SEARCH_START=0` no es correcto. La traza contiene 12 inicios y 11 terminaciones. La discrepancia parece proceder del censo por UUID/campo usado en aquella extracción; se conserva el informe original y este addendum supersede únicamente ese conteo.

| Evento | IDX7 | IDX8 |
|---|---:|---:|
| `A2_TRYPLAN_ENTER` | 8.833 | 10.586 |
| `GLOBAL_SEARCH_START` | 12 | 14 |
| `GLOBAL_SEARCH_COMPLETE` | 11 | 12 |
| `GLOBAL_SEARCH_CANCEL` | 0 | 1 |
| `NAV_GLOBAL_SEARCH_PENDING` | 202 | no registrado en el recuento focal |
| `SIEGE_GLOBAL_SEARCH_PRIORITY` | 50 | 232 |
| `SIEGE_LOCAL_SEARCH_PENDING` | 194 | 219 |
| `SIEGE_LOCAL_SEARCH_COMPLETE` | 10 | 11 |
| `TUNNEL_PLAN_START` | 2 | 2 |
| `TUNNEL_PLAN_COMPLETE` | 2 | 2 |
| `TUNNEL_STEP_CONSUMED` | **6** | **6** |
| `CLIMB_STEP_PLACED` | 8 | 7 |
| `BREAK_EXECUTED_FROM_STAND` | 4 | 2 |

Los miles de `A2_TRYPLAN_ENTER` confirman que IDX7 e IDX8 seguían entrando en el ciclo de planificación; estos datos no respaldan la hipótesis de que ambos hubieran dejado de recibir IA/ticks. Las búsquedas globales sí comenzaron y avanzaron; el valor cero atribuido a IDX7 queda corregido.

## 3. Causa confirmada: dos planes de túnel agotaban un presupuesto de seis pasos

En `TunnelPlanPolicy.java` estaban definidos:

- `MAX_STEPS_PER_PLAN = 3`
- `MAX_PLANS_PER_MISSION = 4`
- `MAX_STEPS_PER_MISSION = 6`

La combinación era inconsistente: aunque se permitían hasta cuatro planes por misión, el presupuesto de seis pasos permitía completar únicamente dos planes de tres pasos. IDX7 e IDX8 consumieron exactamente seis pasos, en dos planes completados cada uno. Desde ese momento, `TunnelPlanPolicy.canRequest(...)` rechazaba nuevos planes por el tope de pasos, aun cuando quedaban dos activaciones dentro del límite de planes.

La ruta de ejecución confirma que no es un permiso irrestricto para destruir bloques:

- `NavExecutor.intentarPlanTunel(...)` consulta `canRequest` y `stepsAvailable`.
- Cada plan solicita como máximo `MAX_TUNEL_PASOS_POR_PLAN`.
- `TunnelActionPlanner.straight(...)` exige que el bloque sea rompible mediante `puedeRomperNodoDeNavegacion`, que no esté protegido mediante `protegidaParaNavegacion` y que la celda posterior tenga soporte.
- `tunnelStepsThisMission` solo aumenta después de llegar físicamente a la celda posterior y verificar soporte, colisión y AABB real.
- El enfriamiento de 60 ticks y la prioridad del escalonado siguen vigentes.
- El presupuesto se reinicia solo al cambiar a una misión nueva; el reenvío idempotente de la misma misión no lo reinicia.

Referencias de código: `TunnelPlanPolicy.java`; `NavExecutor.java` alrededor de `intentarPlanTunel`, `tickTunnelPlan` y el reset de misión; `TunnelActionPlanner.java`; `TunnelExecutionPolicy.java`.

## 4. Corrección implementada

Se cambió el límite a una relación derivada, evitando que los topes vuelvan a divergir:

```java
public static final int MAX_STEPS_PER_MISSION =
        MAX_STEPS_PER_PLAN * MAX_PLANS_PER_MISSION;
```

El presupuesto máximo queda en **12 pasos verificados por misión**: cuatro planes como máximo, tres pasos por plan. No se aumentó el número de planes ni el tamaño de cada plan; no se eliminaron el cooldown, los controles de soporte/AABB, la protección de bloques ni la exigencia de progreso físico.

En `TunnelPlanPolicyTest.java` se agregaron cuatro aserciones para verificar:
1. que el tope por misión coincide con el producto de planes por pasos;
2. que tras seis pasos todavía se permite el tercer plan;
3. que tras nueve pasos todavía se permite el cuarto;
4. que la última activación queda limitada a un paso.

**Validación aislada ejecutada:** compilación directa de `TunnelPlanPolicy.java` y `TunnelPlanPolicyTest.java` con Java 21, seguida de ejecución de la prueba:  
`TUNNEL_PLAN_POLICY_TEST: OK (29 assertions)`.

**Validación Gradle completa:** iniciada con `gradle test -x createMinecraftArtifacts --console=plain -Pa2nDiagnostics=true`, reutilizando los artefactos ya existentes de NeoForge 21.1.249 para evitar una regeneración Neoform/Vineflower que estaba consumiendo demasiado tiempo. Aún no se registra PASS hasta recuperar el resultado final.

## 5. Runtime pendiente

Se preparó un GameDir nuevo y desechable:

`build/a2n/nav-siege-tunnelbudget-20261210-01/game`

No se reutiliza el mundo del usuario ni el GameDir del run AB. Después del gate Gradle se ejecutará una campaña raid con la fuente canónica del arnés, Phase A=3000 y Phase B=12000, trazas `traceNav` y `traceGlobalSearch` activadas y mantenimiento C4 habilitado.

Criterios de observación del cambio:
- IDX7/IDX8 deben poder solicitar un tercer y cuarto plan si siguen bloqueados y el túnel es elegible.
- `TUNNEL_STEP_CONSUMED` debe mostrar pasos 7–12 solo cuando cada llegada se verifique físicamente.
- No debe haber roturas de bloques protegidos ni pasos sin soporte.
- Debe repetirse C4; un `C4_PASS` no equivale a A2 PASS.
- A2 solo se cierra si cumple íntegramente el contrato aprobado, incluido el mínimo de entradas y supervivencia dentro al tick 12.000.

## 6. Límites de la conclusión

**Confirmado:** ambos atacantes agotaron exactamente el límite de seis pasos; el código solo permitía dos planes completos de tres pasos pese a declarar cuatro planes por misión; la corrección abre el presupuesto hasta doce manteniendo el resto de salvaguardas.

**No demostrado todavía:** que doce pasos sean suficientes para que IDX7/IDX8 completen la navegación, que aumente el número de entradas A2 o que se alcance el criterio de supervivencia interior. Eso requiere el runtime post-parche.

**Estado A2: OPEN.**

## 7. Validación posterior al parche — 10-dic-2026

### Gate Gradle completo

- Job AegisDesk: `e9114632-caa1-49d5-9882-4818403ea986`.
- Comando: `gradle test -x createMinecraftArtifacts --console=plain -Pa2nDiagnostics=true`.
- Java 21 / Gradle Wrapper 8.8; exitCode=0; BUILD SUCCESSFUL (6m23s).
- `TUNNEL_PLAN_POLICY_TEST: OK (29 assertions)`.
- `TUNNEL_EXECUTION_POLICY_TEST: OK (31 assertions)`.
- `NAV_TERRAIN_MATRIX_TEST: OK (37 assertions)`.
- `NAV_SCENARIO_CONTRACT_TEST: OK (253 comprobaciones; contrato declarado, NO evidencia runtime)`.
- Food integration/NBT, `policyTest`, Skills (416 assertions), Village persistence (648 assertions) y POI (15 casos) finalizaron correctamente.
- Persisten warnings de JNA/OSHI por restricciones de mapeo de librerías nativas del contenedor; la suite de persistencia finalizó OK (648 assertions).

### Auditoría de integración del contador

Lectura de `NavExecutor.java`:
- `intentarPlanTunel` consulta `canRequest` y `stepsAvailable`.
- El plan solicitado queda acotado por `min(MAX_TUNEL_PASOS_POR_PLAN, pasosDisponibles)`.
- `tunnelPlansThisMission` aumenta al aceptar un plan.
- `tunnelStepsThisMission` aumenta únicamente tras `afterMove(..., true)`, una vez verificadas ocupación de la celda post, soporte, colisión y AABB.
- El reinicio de ambos contadores está ligado al cambio de misión; la ruta idempotente no los reinicia.
- Cuatro planes de hasta tres pasos permiten doce pasos verificados como máximo. El cambio no elimina cooldown, protección de bloques ni comprobaciones físicas.

### Runtime de aceptación post-parche

- Job AegisDesk: `6807541c-3c4d-4e70-9df3-cc9153bdf484`.
- Run ID: `nav-siege-tunnelbudget-20261210-02`.
- GameDir desechable: `build/a2n/nav-siege-tunnelbudget-20261210-02/game`.
- Configuración: raid, Phase A=3000, Phase B=12000, RecoveryTicks=1200, traceNav y traceGlobalSearch habilitados, mantenimiento C4.
- Al escribir este addendum, el job seguía RUNNING y aún no había creado el directorio del run; no se atribuye resultado runtime ni PASS. Consultar el job y completar el registro con su salida terminal.
- Se intentó auditoría independiente Qwen 4 mediante AegisDesk; el servidor local devolvió HTTP 400 tanto en análisis de código como en chat. No se atribuyen conclusiones a Qwen.

### Límites

La suite Gradle confirma compilación y pruebas automatizadas; no confirma el comportamiento del asedio. A2 permanece OPEN hasta disponer de evidencia de runtime post-parche que satisfaga el contrato íntegro.

## 8. Reconciliación de runtime existente — 10-dic-2026

Se encontró y analizó el artefacto completo ya presente en el workspace:

- Run ID: `nav-siege-tunnelbudget-20261210-01`.
- GameDir aislado: `build/a2n/nav-siege-tunnelbudget-20261210-01/game`.
- `prepare.txt` confirma GameDir dedicado y EULA aceptada explícitamente.
- `nav-trace.log`: 69.383.181 bytes, 192.225 eventos, 0 filas malformadas.
- Ocho UUID/índices únicos; IDX4, IDX7 e IDX8 tienen 12.000 muestras, por lo que la fase B llegó al tick contractual.
- `fin.txt`: `C4_PASS (raid)`, 12/12 trabajadores vivos y reanudados, cero bajas/no resueltos, 11 asignaciones JobSite limpias, cero fallos de instrumento y 3 atacantes retirados para recuperación.

### Resultado A2

- Entradas al perímetro (`R_RADIO_ALDEA=71)): **6/8** (IDX1, IDX2, IDX3, IDX5, IDX6, IDX7). Criterio de entrada cumplido exactamente.
- Dentro del anillo (`R_RADIO_ANILLO=62)) al tick 12.000: **0** de los tres atacantes supervivientes. IDX4=74,33; IDX7=65,49; IDX8=86,56 de distancia horizontal al centro. Criterio de ocupación incumplido.
- Progreso en ticks 10.800–12.000: ninguno de los tres supervivientes registró movimiento en esa ventana. Últimos movimientos: IDX4=6.988, IDX7=10.772, IDX8=9.978. Criterio de progreso incumplido.
- Veredicto contractual: **A2 FAIL**. C4 permanece PASS; no se altera el contrato.

### Evidencia de que el límite de túnel quedó corregido

IDX8 consumió cuatro planes de tres pasos cada uno y completó los doce pasos verificados:
- Plan 1: ticks 230–457, pasos 1–3.
- Plan 2: ticks 633–857, pasos 4–6.
- Plan 3: ticks 1.033–1.257, pasos 7–9.
- Plan 4: ticks 1.433–1.657, pasos 10–12.
- Cada `TUNNEL_STEP_CONSUMED` registra `soporte=true aabb=true`; el último cierra en `pasosMision=12/12`.

Por tanto, el incremento 6→12 sí resuelve el agotamiento prematuro del presupuesto que impedía el cuarto plan. No resuelve por sí solo la aceptación A2.

### Causas residuales concretas

1. **IDX4:** global A* agotó 8.000 expansiones en tick 11.919, `found=false`, `hitBudget=true`, `routeNodes=60`. No se movió desde tick 6.988; acabó PLANNING en (587,83,524), fuera del perímetro.
2. **IDX7:** consumió el tope de ascenso `12/12`; última posición (708,71,487), radio 65,49. No se movió desde tick 10.772 y terminó fuera del anillo.
3. **IDX8:** consumió los 12 pasos de túnel y completó seis ascensos; el siguiente escalón en la cara (731,68,533) expiró cuatro veces con `timeout`, alcanzando `fallos=4/4`. En el primer intervalo de 329 ticks no apareció ningún `CLIMB_STEP_PLACED` ni comando `CLIMB_STEP_MOVE`; sí se repitió `CORE_APPROACH_SELECTED` cada 2 ticks. Esto prueba que el ascenso no llegó a la fase de colocación/movimiento, pero no identifica por sí solo qué guarda lo retuvo; candidatos a instrumentar en un run focalizado: centrado de celda, `tunelListo()` y `tryAcquireExplicit()`/lease. Tras cambiar la misión, un plan nuevo se descartó por `actuador_sin_presupuesto_o_cadencia`; la búsqueda global seguía pendiente en tick 11.982 con 3.850/8.000 expansiones. No se movió desde tick 9.978.

### Ejecución redundante cancelada

El job `6807541c-3c4d-4e70-9df3-cc9153bdf484` se canceló deliberadamente tras 681 s de regeneración NeoForm sin crear el GameDir nuevo, al descubrir que el artefacto `-01` ya contenía la campaña completa post-parche. No se reutilizó ni sobrescribió el mundo de `-01`; el intento `-02` no produjo evidencia y no cuenta como prueba.

### Próximo trabajo técnico (sin cambiar el contrato)

- Corregir el avance de A* de IDX4 sin elevar a ciegas el coste global por tick.
- Corregir el timeout repetido de ascenso de IDX8 en la cara (731,68,533), verificando centrado, lease de actuador y navegación física antes de ampliar reintentos.
- Revisar el agotamiento de ascensos 12/12 de IDX7 y habilitar continuación segura solo cuando exista una siguiente cara válida y progreso medible.
- Repetir la campaña completa 12.000 + C4; no declarar PASS por suites aisladas ni por el éxito del cuarto túnel.