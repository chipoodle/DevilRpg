# LEAD DIFF REVIEW — e846b017 "fix(nav): recover DROP grounding and prioritize siege search"

- Auditor: `diff-reviewer` (subagente de solo lectura), hacia `lead`.
- Repo/rama: `D:\Documents\DevilRpg-autonomous`, rama `fix/nav-planner-resumable-zombies`, HEAD `e846b017` (padre `cddca972`). Verificado con `git log -1 --oneline` y árbol de trabajo limpio.
- Stack: NeoForge 21.1.249 / Minecraft 1.21.1 / Java 21 / Gradle Wrapper 8.8.
- Alcance: revisión estática del diff (solo lectura; sin compilación ni ejecución — no se declara PASS de ninguna parte). Archivos del commit: `NavDropGroundingPolicy.java` (+22, nuevo), `NavSiegeSearchPriorityPolicy.java` (+13, nuevo), `NavExecutor.java` (+107), `NavPlannerStateTest.java` (+28), más docs.
- Convención de evidencia: `archivo:método:línea`; separación estricta HECHOS / INFERENCIAS / HIPÓTESIS.

---

## a) Corrección de la lógica de prioridad de búsqueda global ( ¿starvation / thrashing? )

### HECHOS

1. Puerta nueva en la entrada de planificación — `NavExecutor.java:planificar():5124–5145`: primero `intentarPlanTacticoReanudable(now)`; luego, si `mob instanceof AggressiveZombieEntity && attacker.getWorldSiegeIndex() >= 0` (`:5128–5129`) y existe búsqueda global pendiente, traza `SIEGE_GLOBAL_SEARCH_PRIORITY` (throttle ≥20 ticks), llama a `intentarRutaGlobalValidada(now)` y **si devuelve true → `return`** (`:5131–5145`). En ese caso `planSiegeLocalIncremental` no se ejecuta ese tick.
2. `NavExecutor.java:intentarRutaGlobalValidada():1701–1755`: si `global.pending()` → `nextPlanAt = now + 1`, `noPlanifica(...)`, y devuelve `true` (`:1707–1711`). Es decir, cada tick de planificación con búsqueda global pendiente se cortocircuita antes de cualquier búsqueda local.
3. `NavSiegeSearchPriorityPolicy.shouldAdvanceGlobalBeforeLocal(siegeAttacker, globalSearchPending)` (archivo nuevo) devuelve exactamente `siegeAttacker && globalSearchPending`.
4. La búsqueda global avanza por rebanadas: `NavPlanner.java:GLOBAL_EXPANSIONS_PER_TICK = 8` (`:121`). Una rebanada incompleta devuelve `GlobalResult(..., pending=true)` **sin plazo interno** (`planGlobalInternal():875–892`); el handle se limpia solo al completar (`:893`). Reanclaje por cambio de start/objetivo/level/exactGoal/allowBreak/exactRecoveryRules/terrainFingerprint/maxRadio/verticalRange → `GLOBAL_SEARCH_RESTART` (`:604–619`).
5. Cancelación/reanclaje del lado executor: `NavExecutor.java:rutaGlobalHacia():1629–1635` cancela la búsqueda pendiente y reancla en la posición actual cuando la deriva supera `CACHE_GLOBAL_SQR = 64.0D` (`:138`; √64 = 8 bloques) o cambia la misión; fuga de escape `cancelGlobalSearch` requiere plan local completado dentro de ventana y objetivo físicamente alcanzable (`:1826–1834`); abandono A2 de recuperación de DROP limpia `globalCache` + `cancelGlobalSearch` (`:6197–6222`); aceptación de overshoot también limpia caché y cancela (`:6935–6936`).
6. Aceptación de ruta global completada exige progreso ≥4 bloques hacia la meta (`despues >= antes - 4.0D`, `:1723–1727`) y firma distinta → estado TRAVERSING + traza `GLOBAL_ROUTE_EXECUTED` (`:1736–1754`).

### INFERENCIAS

- **No hay thrashing per-tick**: el avance de la búsqueda global es de 8 expansiones/tick con `nextPlanAt = now+1`, y los reinicios (`GLOBAL_SEARCH_RESTART`) solo ocurren por cambio de start/objetivo/fingerprint, no por deriva silenciosa — la deriva la maneja `rutaGlobalHacia` con cancelación explícita + reancla. La traza de prioridad está throttled ≥20 ticks.
- **Starvation es posible pero acotada por movimiento**: la puerta solo aplica mientras `globalCache.pending()`. Para que un zombie sitiado quede bloqueado contra la búsqueda local indefinidamente, debe (i) tener índice de asedio válido, (ii) mantenerse dentro de la ventana de 8 bloques del ancla (de lo contrario se cancela y reancla), y (iii) la búsqueda global no completar nunca. En contexto de asedio real (el zombie permanece cerca de la meta), (ii) es fácil de cumplir → la supresión de la búsqueda local puede sostenerse mucho tiempo sin ser infinita por sí sola.
- La fuga de escape (`:1826–1834`) **requiere un plan local completado**, que es precisamente lo que la puerta bloquea. Esto crea una dependencia circular en el peor caso: búsqueda global pendiente ⟹ sin plan local ⟹ sin escape ⟹ búsqueda global sigue pendiente, salvo que la deriva/misión/caché externa la cancelen.

### HIPÓTESIS

- Escenario de inanición circular (global pendiente + zombie dentro de 8 bloques del ancla + meta inalcanzable por el momento): teóricamente posible y sostenida; no se verificó en ejecución porque no se permite correr Gradle. Mitigaciones reales presentes: reancla por deriva >8 bloques, cambios de misión, abandono A2 y aceptación de overshoot.

---

## b) ¿Puede el loop de nudge de grounding girar para siempre u oscilar? ¿Qué pasa si `onGround` nunca es true?

### HECHOS

1. **Único sitio de llamada** — `NavExecutor.java:6944–6953`: dentro del recorrido de ruta, si el nodo DROP actual tiene `origenPlan != null && !NavDropTransitionPolicy.origenFisicamenteAlcanzado(mob.onGround(), esPieValido(...), hasSupport, fitsActualAabb, ...)` → `lastMoveTarget = origenPlan.toShortString() + ":ACERCARSE-ORIGEN-DROP"` y llama a `iniciarRecuperacionFisicaOrigenDrop(origenPlan, sourceCheckTick)`, retornando de inmediato. Se **reinvoca cada tick** mientras el origen no esté físicamente alcanzado; **no hay contador externo ni plazo en esta ruta** (`MAX_INTENTOS_DESCENSO`/`fallosDeDescenso` en `:6967–6968` pertenecen a la traza de validación de descenso, no a este cerrojo).
2. Puertas de entrada — `NavExecutor.java:iniciarRecuperacionFisicaOrigenDrop():5957–5980`: retorno temprano si `recuperacionOrigenDropActiva`; espera `now < nextDropRecoveryPlanAt` con traza `DROP_TAKEOFF_RECOVERY_PLAN_RETRY_WAIT` (`:5961–5968`); cálculo de grounded/feetValid/supported/fits (`:5971–5975`); set/reset de `dropRecoveryUngroundedSince` (`:5976–5980`).
3. Rama sin suelo — `:5989–5994`: `!grounded` → `navigation.stop()` + `aplicarNudgeFisicoAterrizajeDrop(...)` + `return false`. Retorno anticipado: la lógica de snap ni se alcanza.
4. Cerrojo del nudge — `NavExecutor.java:aplicarNudgeFisicoAterrizajeDrop():6263–6322`: si grounded → resetea marcador y retorna; `stableTicks < STABLE_TICKS_REQUIRED (20L) || now % 20L != 0L` → retorno (`:6273–6275`); sonda descendente en offset `(0,-0.40,0)` con `getBlockCollisions` (`:6283–6287`); decisión vía policy (`:6290`); `setDeltaMovement(x, min(y, NUDGE_VELOCITY), z)` (`:6309`); **`dropRecoveryUngroundedSince = now` se resetea después de cada nudge** (`:6311`).
5. Policy — `NavDropGroundingPolicy.java:shouldNudge():16–21`: `!grounded && feetValid && supported && fits && !inFluid && downwardCollision && verticalVelocityStable && stableTicks >= STABLE_TICKS_REQUIRED`. Constantes en `:8–11`: `PROBE_DISTANCE=0.40D`, `MAX_VERTICAL_SPEED=0.01D`, `NUDGE_VELOCITY=-0.08D`, `STABLE_TICKS_REQUIRED=20L`.
6. Rutas acotadas existentes que **no** cubren esta fase: abandono A2 por 3 rechazos de plan (`:6197–6222`, dispara sobre rechazos de `planExact` en `:6167–6189`) y timeout de snap de 80 ticks → `DROP_TAKEOFF_SOURCE_SNAP_FAILED` + `fallar(...)` (`:6050–6064`, solo tras grounding y al iniciar el snap). Éxito: grounded + fuente válida → reset de flags, `resetPostSnapNavigationState`, replan desde fuente verificada (`:6030–6033`).

### INFERENCIAS (respuesta directa)

- **La fase de nudge sin suelo no tiene tope de iteraciones, ni plazo, ni `fallar()`.** La única salida es `mob.onGround()` becoming true (evaluado en la entrada `:5972` y en la condición de la rama `:5989`). Si nunca se vuelve grounded mientras `fuenteDropPendiente != null` y el llamador reentra, el ciclo continúa indefinidamente.
- **No hay oscilación per-tick**: el nudge se dispara como máximo una vez por 20 ticks (`now % 20 == 0`) y exige ≥20 ticks de estabilidad vertical desde el último nudge (marcado `:6311` resetea la ventana). Entre nudges manda la gravedad. Un solo `setDeltaMovement` por invocación elimina cualquier oscilación dentro del tick.
- El cerrojo de velocidad estable (`|v.y| ≤ 0.01`) evita nudges durante caídas reales: un zombie en caída libre aterriza solo → grounded → salida. El escenario "nunca grounded" exige planear/flotar o quedar bloqueado, no caer.
- Conclusión: **sí, puede girar para siempre** en geometría patológica (ver HIPÓTESIS), pero está throttled y sin movimiento (`navigation.stop()`), por lo que el impacto es de starvation de progreso, no de CPU/busy-loop severo.

### HIPÓTESIS (escenarios de livelock, requieren validación runtime)

1. **Fluido**: si `inFluid` es true (agua/burbujas), `shouldNudge` devuelve false (`NavDropGroundingPolicy.java:19`) → ningún nudge; si además el AABB no puede aterrizar en esa columna, el bucle espera para siempre sin progreso hasta que cambie misión/deriva/contexto. No existe test de combinación fluido + bloqueado.
2. **Sonda ciega**: la sonda de 0.40 bloques puede no detectar colisionadores finos o parciales; `downwardCollision=false` → sin nudge y sin grounding → espera infinita equivalente.

---

## c) Interacción con `meleeHoldDiagnostico` / retención en TRAVERSING de `NavExecutor.tick()`; ¿el hueco de replanning alimenta stalls?

### HECHOS

1. Primera sentencia de `NavExecutor.java:tick():4458–4462`: `if (meleeHoldDiagnostico) { mob.getNavigation().stop(); return; }` — suspensión total; luego objetivo nulo → IDLE, y retornos tempranos por propiedad (`:4481–4498`). Durante el hold **no corre** ni la puerta nueva de prioridad global ni cualquier búsqueda local/global.
2. Ciclo de vida del hold en `AggressiveZombieEntity.java`: campo `meleeHoldDiagnostico` (`NavExecutor.java:3609`); `holdForMelee():3612–3621` lo activa y nulléa route/routeIndex/plannedFrom, resetea `ticksSinAvance`, detiene nav; `releaseMeleeHold():3624–3627` lo limpia y fuerza replan inmediato con `nextPlanAt = 0L`. En el zombi: goal `start():4418` → release; `stop():4430–4431` → release + `clearTacticalObjective()`; `tick():4481–4494`: si `(enContextoDeAsedio() || visible) && NavCombatIntentPolicy.holdInMelee(distanceToSqr)` → primera entrada marca `inAttackRange=true`, llama `holdForMelee()` y ataca cada 20 ticks; fuera de rango `:4496–4497` → release.
3. La rama de acercamiento al origen DROP (`:6944–6953`) vive dentro del recorrido de ruta; el early-return del hold en `tick()` ocurre antes, así que durante el melee no se reevalúa el origen DROP tampoco (compatible: la nav ya está detenida).

### INFERENCIAS

- **No hay interferencia**: mientras hay melee hold, toda la lógica de prioridad global queda suspendida por diseño. Un hold largo congela una búsqueda global pendiente a la mitad (estado preservado en caché) y al liberar, `nextPlanAt=0` fuerza replan inmediato — el hueco es duración del combate + ≤1 tick, acotado por la propia política de combate (`holdInMelee(distanceToSqr)` con condiciones `visible`/`enContextoDeAsedio()`).
- **Riesgo secundario (inference)**: como `holdForMelee()` resetea `ticksSinAvance`, un zombi que oscile hold/release cerca del ancla puede reanclar la búsqueda global repetidamente (deriva >8 bloques → cancel + reancla en `:1629–1635`), alargando el tiempo total hasta ruta comparado con una búsqueda continua. Cuantificarlo requiere trazas de runtime (`SIEGE_GLOBAL_SEARCH_PRIORITY`, `GLOBAL_SEARCH_RESTART`).

---

## d) Cobertura de `NavPlannerStateTest`; edge cases faltantes

### HECHOS

`NavPlannerStateTest.java` ejercita directamente las funciones de política estática (sin mundo mockeado):

- **9 aserciones de DROP grounding** en `:44–60`:
  - `:44` caso positivo `(false,true,true,true,false,true,true,20)` → true (frontera exacta `stableTicks=20`);
  - `:46` mismo con 19 → false (frontera off-by-one correcta);
  - `:48` grounded=true → false; `:50` feetValid=false → false; `:52` supported=false → false; `:54` fits=false → false; `:56` inFluid=true → false; `:58` downwardCollision=false → false; `:60` verticalVelocityStable=false → false.
- **4 aserciones de prioridad de asedio** en `:63–69`: tabla de verdad completa `(true,true)→true`, `(true,false)→false`, `(false,true)→false`, `(false,false)→false`.

### INFERENCIAS — cobertura faltante

1. Sin test de la **secuencia temporal**: el reset del marcador `dropRecoveryUngroundedSince` tras cada nudge (`NavExecutor.java:6311`) y la cadencia ≥20 ticks no están cubiertas (solo se prueba la función pura, no su orquestación).
2. Sin test de combinación **fluido + obstaculizado** (HIPÓTESIS b-1) ni sonda sin colisión (`downwardCollision=false` por geometría real).
3. Los tests de prioridad no cubren la **composición real** de la puerta en `NavExecutor.java:5128–5131` (`instanceof AggressiveZombieEntity` + `getWorldSiegeIndex() >= 0` + `globalCache.pending()`); una regresión en cómo se calculan `siegeAttacker`/`globalSearchPending` pasaría desapercibida.
4. Sin test negativo para la aceptación de progreso `despues >= antes - 4.0D` (`:1723–1727`) ni semántica de rebase de rutas ancladas (fuera del alcance declarado del commit pero adyacente a la lógica nueva).
5. Sin verificación del throttle de trazas (`SIEGE_GLOBAL_SEARCH_PRIORITY` ≥20 ticks) — riesgo de spam de logs no cubierto.

---

## e) Riesgos de regresión sobre comportamiento C4 (guardias/aldeanos) o rutas ancladas

### HECHOS

1. La puerta nueva exige `mob instanceof AggressiveZombieEntity && getWorldSiegeIndex() >= 0` (`NavExecutor.java:5128–5129`) — aldeanos y guardias nunca entran. El índice es world-scoped: `AggressiveZombieEntity.java:setWorldSiegeIndex():773–778`, `getWorldSiegeIndex():780–782`; usado en `removeWhenFarAway():854–857` (sitientes exentos de despawn por distancia) y `enContextoDeAsedio():2993` (call sites `:4364/:4463/:4472/:4481/:4500/:4701–4739`).
2. El bookkeeping de combate C4 no fue tocado por este commit: registro de defensores en `hurt():790–804` vía `VillageManager.registerDefender(serverLevel, worldSiegeIndex, source.getEntity())`; confirmación de baja tras `super.die()` en `die():812–827` → `notificarBajaDeAsedioConfirmada():830–837` (una vez por entidad) → `VillageManager.onSiegeAttackerKilled`; chequeo de consistencia de propiedad del asedio en `VillageManager.java:3269`.
3. Reuso de rutas ancladas intacto: rebase en `NavExecutor.java:1612`, `:1657` y `planSiegeLocalIncremental():4931` (`NavRouteRebasePolicy.rebase`); el reuso exige `globalCache != null && !pending() && mision.equals(globalMision) && globalDesde != null` (`rutaGlobalHacia():1606–1624`). La puerta nueva no muta estado de caché salvo vía intentos; `pending` solo lo fija el camino de completación del planner.
4. `NavDropGroundingPolicy` solo se usa dentro de la cadena de recuperación DROP (verificado: único flujo de llamada).

### INFERENCIAS

- **Guardias/aldeanos**: sin impacto — la puerta es inalcanzable para ellos; el registro C4 ocurre en `hurt()` independientemente del estado de nav, así que la suspensión por melee hold no pierde bookkeeping de defensores.
- **Rutas ancladas**: semántica de rebase y requisito de nodo exacto sin cambios. El único cambio conductual es temporal: para zombis sitgados cerca de un ancla, la búsqueda local puede posponerse mientras hay búsqueda global pendiente (intención explícita del commit), lo que desplaza el momento de `GLOBAL_ROUTE_EXECUTED`.
- **Efecto colateral sobre C4**: la exención de despawn por distancia de sitientes (`:854–857`) significa que un livelock del nudge (HIPÓTESIS b) mantiene vivo al mob bloqueado por más tiempo que antes del commit — antes no existía el nudge, así que es una mejora con un modo de fallo nuevo y acotado solo por geometría.

---

## Veredicto general (sin ejecución)

- La lógica nueva es internamente consistente: políticas puras bien testeadas (tabla completa), gates correctos (`instanceof` + índice de asedio), caché/pending preservada, trazas throttled.
- **Dos rutas no acotadas identificadas** (ambas HIPÓTESIS, requieren validación runtime):
  1. Aninición circular teórica entre búsqueda global pendiente y la fuga de escape que exige plan local (`:5131–5145` vs `:1826–1834`).
  2. Espera de nudge sin plazo en la fase pre-snap (`:5989–5994`, llamador `:6944–6953`), con livelock plausible sobre fluido o sonda ciega (b-1/b-2).
- **Recomendaciones de bajo riesgo** para el autor del commit: (i) agregar contador/plazo al reingreso desde `:6944–6953` (p. ej., tick límite → `fallar()` o abandono estilo A2), y (ii) ampliar la fuga de escape `:1826–1834` para que una búsqueda global pendiente agotable/no progresiva pueda cancelse sin requerir plan local completado; además, tests de secuencia (reset de marcador + cadencia 20 ticks) y de composición de la puerta (`:5128–5131`).

---

## Cierre y registro (formato AGENTS.md)

- **Agente**: `diff-reviewer` (subagente auditado solo lectura, delegado por `lead`).
- **Modelo**: subagente creado sin override explícito → misma ruta que el lead (sesión DSH, servidor local OpenAI-compatible `unsloth/Qwen4-35B-A3B-GGUF`). Nota: no reconfirmable en runtime porque `llama_status` expiró a 15s durante el cierre; registrado como dato de configuración heredada, no como resultado de verificación. Corrección añadida por `lead` (09-dic-2026) para cumplir el registro agente/modelo exigido por AGENTS.md.
- **Encargo**: revisión estática e independiente del diff de `e846b017` sobre las cinco preguntas planteadas (prioridad global, bucle de nudge DROP, interacción melee hold/replanning, cobertura de tests, regresión C4/rutas ancladas).
- **Artefacto**: este archivo (`docs/autonomous-village/2026-12-09-LEAD-DIFF-REVIEW-E846B017.md`), creado 2026-12-09; árbol verificado limpio en `fix/nav-planner-resumable-zombies`, HEAD `e846b017`.
- **Fecha**: 2026-12-09 (America/Mexico_City).
- **Restricciones cumplidas**: solo lectura de código fuente; único archivo creado/modificado = este informe; Git usado únicamente con operaciones de estado seguro (`log`, `status`); sin ejecución de Gradle ni pruebas — por tanto **esta auditoría no declara PASS propio**.

### Veredicto runtime informado por `lead` (evidencia de terceros, NO verificada aquí)

`lead` comunicó el cierre de la validación runtime con veredicto **C4_PASS en campaña completa**, citando: REDUCIÓN 673→5 eventos `RECOVERY_WAIT`, búsqueda global con prioridad 0→346 eventos, y bajas de trabajadores = 0. Estas cifras se registran aquí como información reportada por el agente delegante; este auditor no las ejecutó ni reproduce (prohibido en esta tarea) y no las convierte en PASS propio.

**Posición final del auditor**: la lógica de `e846b017` es estáticamente consistente con los hallazgos arriba; los dos riesgos identificados (§a circularidad de escape, §b livelock sin plazo sobre fluido/sonda ciega) siguen siendo recomendaciones abiertas de bajo costo para endurecer el código y los tests, independientemente del veredicto runtime.