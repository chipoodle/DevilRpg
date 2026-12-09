# A2N — revisión y corrección de búsqueda local incremental (08-dic-2026)

## Alcance y estado
- Repositorio: chipoodle/DevilRpg.
- Rama: fix/nav-planner-resumable-zombies.
- git fetch y git_compare confirmaron relation=identical, localOnly=0, remoteOnly=0. Esto compara commits; los cambios descritos siguen locales y sin commit.
- Se preservaron todos los cambios previos y los archivos auxiliares no versionados.
- Qwen 4: conectividad AegisDesk y modelo unsloth/Qwen4-35B-A3B-GGUF confirmados. El ping mínimo respondió QWEN4_READY; las solicitudes de auditoría técnica devolvieron LOCAL_LLM_EMPTY_RESPONSE. No se atribuye a Qwen ninguna conclusión de esta revisión.
- Validación combinada en curso: job AegisDesk 0aa6de53-aa5a-439a-bc5c-1ad2b4f570d4, comando gradle -Pa2nDiagnostics=true compileJava compileTestJava test --console=plain, Java 21, /workspace. No declarar PASS hasta leer el resultado terminal.

## Hallazgo confirmado en la implementación original
La primera migración del planificador local de asedio a A* incremental reutilizó planExactIncremental(). Ese método configuraba exactGoal=true, y el grafo interpretaba ese modo como recuperación física de un punto de despegue DROP. En esa rama se admitían solamente WALK, STEP_UP, JUMP_UP y DROP de un bloque; quedaban excluidos DOOR, BREAK, BRIDGE y BUILD.
Esto no conservaba el contrato del antiguo NavPlanner.plan(), que usa el grafo validado compartido y contempla acciones de terreno. Un zombi de asedio podía quedarse sin transiciones necesarias para abrir o construir paso. Además, la llamada nueva reducía el radio de 48 a 44 bloques, mientras que el planificador local anterior admitía 48.

## Corrección aplicada
- Se separó el concepto de objetivo exacto (exactGoal) del contrato restringido de recuperación física (exactRecoveryRules).
- GlobalSearchState conserva y compara también exactRecoveryRules, evitando reusar una búsqueda creada bajo otro contrato.
- Se añadió NavPlanner.planLocalIncremental(): exige alcanzar el waypoint local exacto, permite BREAK/BUILD/BRIDGE/DOOR y no activa las restricciones específicas de recuperación DROP.
- planExact() y planExactIncremental() conservan las restricciones antiguas de recuperación física.
- El ejecutor de asedio usa planLocalIncremental() con H=48 y V=6, igual que el rango del planificador local anterior.
- La métrica clasifica esta búsqueda como LOCAL; el log de inicio registra exactRecoveryRules.
- Se añadió NavExactSearchTransitionPolicy para centralizar el contrato de recuperación y probar ambos modos.

## Pruebas añadidas
En NavPlannerStateTest:
- modo local exacto permite todas las transiciones del enum;
- recuperación exacta permite WALK/STEP_UP/JUMP_UP;
- recuperación exacta permite DROP únicamente de un bloque;
- recuperación exacta rechaza DOOR/BREAK/BRIDGE/BUILD.
También permanecen las pruebas de NavRouteDuplicatePolicy: firma repetida en el mismo origen se rechaza; misma firma después de avance físico se acepta; origen desconocido no se trata como duplicado.

## Riesgos todavía abiertos
1. El cambio de planificación incremental requiere runtime aislado: compilación y tests no demuestran que los zombis atraviesen el muro.
2. GlobalSearchState calcula una huella de terreno acotada alrededor de origen y objetivo. La búsqueda retenida consulta el mundo y las políticas de exclusión durante slices posteriores; debe vigilarse el efecto de cambios de terreno concurrentes. La ejecución revalida acciones al consumir la ruta, pero no se debe asumir que toda ruta parcial permanece válida.
3. La aceptación de frente parcial exige que el destino alcanzado reduzca la distancia al objetivo en más de 4 unidades cuadradas; confirmar en runtime que evita replanificaciones sin progreso.
4. La política de rutas duplicadas es compartida por más entidades, no solo atacantes de asedio. La prueba de política pasa a ser obligatoria y se debe vigilar cualquier regresión de oscilación.
5. El gate A2 sigue abierto. El run n anterior fue C4_PASS pero 0/8 atacantes llegaron al interior de la muralla; no confundir C4 con A2.

## Próximo paso
1. Obtener el resultado terminal del job de compilación/tests indicado arriba.
2. Si pasa, ejecutar un único runtime de asedio diagnóstico breve, con GameDir desechable nuevo, -Pa2nDiagnostics=true, -Pa2nMaintenanceHook=true, tickets de entity ticking y trazas de navegación. Comparar movimiento, rutas aceptadas y acciones BREAK/BUILD/DROP. No tocar mundos persistentes ni saltar el guard del launcher A2N oficial.
3. Documentar el veredicto real y conservar la rama WIP sin merge hasta que A2 tenga evidencia de aceptación.

## Resultado runtime corto p (1.200 ticks)

- Servidor NeoForge real, mundo nuevo y desechable, runId nav-siege-liveness-20261208p; exitCode 0.
- 8/8 atacantes vivos; 2/8 dentro de la muralla y 2/8 entraron alguna vez. Esto no es aceptación A2.
- 43 eventos SIEGE_LOCAL_SEARCH_COMPLETE y 121 SIEGE_LOCAL_SEARCH_PENDING.
- Se observaron transiciones BREAK-VERIFICADO y DROP-EN-CURSO; el contrato local completo ya se está consumiendo en runtime.
- Un atacante (idx5) mantenía una búsqueda local costosa en 857/900 expansiones al final del corte de 1.200 ticks; requiere más ventana para concluir.
- C4_FAIL en este run: guardias 4/4 combatieron; 11/12 trabajadores fueron observados reanudando; no hubo bajas de trabajadores. El trabajador restante era CLERIC, JOB_SITE=none, runningGoals=[], y la elegibilidad registró sin soporte/puesto. VillagerClericGoal.canUse() requiere soporte físico válido cuando no hay herido. La generación no contiene ningún BREWING_STAND (búsqueda en VillageGenerator/VillageManager), por lo que se abrió un defecto separado de estación del clérigo; no se modificó el criterio C4 para ocultarlo.
- El run p es un diagnóstico breve, no una campaña de aceptación.

## Runtime extendido q en curso

- RunId nav-siege-liveness-20261208q, GameDir nuevo y separado.
- 3.600 ticks; mismo seed y configuración de diagnóstico; busca comprobar si la búsqueda de hasta 900 expansiones termina y si más atacantes llegan al muro.
- Job AegisDesk: bb068d96-a5b5-4d19-86ed-449e5b34a244. Consultar estado y leer fin.txt/nav-trace.log al terminar.

### Corte intermedio q (2.338 ticks observados; proceso aún RUNNING)

- Servidor NeoForge arrancó correctamente y confirmó A2N modo=raid, traceNav=true, traceGlobalSearch=true y carga de 289 chunks forzados.
- Traza acumulada: 54.240 líneas / 16,34 MB; 61 búsquedas locales completadas, 275 pendientes, 87 reinicios de búsqueda, 3.631 eventos BREAK_, 19 BUILD_ y 1.145 DROP_.
- Al menos tres búsquedas locales agotaron 900 expansiones y aceptaron una ruta parcial de avance; ejemplo IDX5: inicio 608,77,469, objetivo 616,71,488, destino parcial 623,71,472, hitBudget=true. Esto demuestra progreso de frente, pero puede producir repetidas búsquedas parciales.
- IDX3 quedó en 599,77,581 tras BUILD_FEET_NUDGE sin cambiar de celda durante múltiples ticks (la traza registra nudges repetidos); posible cuello de botella del acercamiento a construcción, a confirmar al cierre.
- IDX7 registra BREAK ejecutado/verificado desde stand; IDX5 y otros conservan búsquedas pendientes y transiciones DROP.
- Aún no se dispone de fin.txt/estado final ni de veredicto C4/A2 de q. No extrapolar el corte a aceptación.

## Resultado terminal q (3.600 ticks)

- Job AegisDesk `bb068d96-a5b5-4d19-86ed-449e5b34a244`: SUCCEEDED, Gradle Wrapper 8.8 / Java 21, exitCode=0, timeout=false. El servidor guardó los tres mundos y cerró sin error fatal.
- `fin.txt`: **C4_PASS (raid)**; guardiasCombatieron=true, profesionalesReanudados=true, asignacionesJobSiteLimpias=true, 12/12 trabajadores reanudados, 0 bajas, 0 no resueltos, 5 retirados para recuperación, 0 fallos de instrumento.
- El log de raid reporta 8/8 atacantes spawn, 5 vivos, 3 muertos, 4/8 entraron al perímetro alguna vez y 1/8 dentro de la muralla al final. Pared: 972/992 bloques presentes, 20 faltantes, 10 columnas no sólidas. El propio harness dice que los umbrales A2 no están definidos; resultado B = SIN UMBRAL CONTRATADO. **No es A2 PASS.**
- La traza final contiene 76.511 líneas / 23.029.570 bytes: 440 `SIEGE_LOCAL_SEARCH_PENDING`, 81 `SIEGE_LOCAL_SEARCH_COMPLETE`, 253 `GLOBAL_SEARCH_START`, 137 `GLOBAL_SEARCH_RESTART`, 82 `GLOBAL_SEARCH_COMPLETE`, 3.645 eventos BREAK_, 40 BUILD_ y 1.195 DROP_.
- IDX3 termina en 601,77,581 con objetivo 616,71,578 y 14 escalones colocados de 64; el último pie construido era 597,76,581 y el ejecutor esperaba travesía real. Sigue sin probarse que el nudge resuelva el atasco.
- IDX4 termina en 568,122,533 hacia 597,71,533 con búsqueda global pendiente alrededor de 5.554/8.000 expansiones. IDX8 termina en 749,63,533 hacia 725,71,533 con búsqueda global pendiente alrededor de 6.106/8.000. Ambos permanecen en PLANNING.
- IDX7 termina en 715,69,477; BREAK fue verificado, pero el ejecutor vuelve a PLANNING sin progreso suficiente hacia 706,71,488. IDX1 avanzó hasta distancia horizontal 23,52, recibió daño de guardias y activó la segunda retirada con 9,09 HP.
- El resumen Java de la traza fue ejecutado en modo lectura con `tools/a2n/SummarizeA2NavTrace.java`; exitCode=0. No se alteró el mundo persistente.

## Auditoría paralela Qwen 4 — estado de esta continuación

- Se delegó auditoría independiente read-only mediante AegisDesk al modelo `unsloth/Qwen4-35B-A3B-GGUF`, entregando el resumen terminal y evidencia de navegación.
- La primera solicitud terminó en timeout; la segunda y la tercera devolvieron `LOCAL_LLM_EMPTY_RESPONSE`. No se recibió análisis utilizable. No se atribuye a Qwen ningún hallazgo ni aprobación.
- Se mantiene la política: reintentar delegación cuando el endpoint responda; ChatGPT conserva responsabilidad de contrastar código y runtime.

## Diagnóstico y siguiente trabajo

1. No aumentar a ciegas el presupuesto global: el run muestra búsquedas largas que permanecen pendientes, pero también 137 reinicios; primero correlacionar por entidad los motivos y cambios de inicio/objetivo para separar coste real de reinicios legítimos.
2. Auditar IDX3: `NavBuildTransitionPolicy.shouldNudgeFeet` requiere colocación verificada, navegación terminada, distancia Manhattan ≤2, AABB válido y soporte. La traza reporta `BUILD_FEET_NUDGE` repetido sin cambio de celda; instrumentar wanted-position, move-control y distancia euclídea por tick antes de cambiar la política.
3. Auditar IDX4/IDX8 por separado: el primero necesita descenso desde altura 122 hasta 71; el segundo ascenso desde 63 hasta 71. No aplicar la política de escalera de descenso a un ascenso ni inferir que el global resolverá una diferencia vertical fuera de su ventana.
4. IDX7: reconstruir la secuencia posterior a `BREAK-VERIFICADO` y comprobar si el siguiente waypoint se recalcula sobre la celda que quedó libre o si se repite un objetivo inválido.
5. Mantener C4_PASS como evidencia independiente de C4. **Corrección documental importante:** sí existe un contrato histórico de A2. `A2-ACCEPTANCE-CRITERIA.md` fue aprobado el 14-nov y fija 6/8 entradas más 1 atacante vivo dentro en t=12000; posteriormente `2026-11-22-A2-FINAL-ACCEPTANCE-AND-CLOSURE.md` y `01-navigation-architecture.md` declaran A2 CLOSED con 8/8 entradas estrictas en tres corridas de 12000 ticks y C4_PASS. El informe final, sin embargo, muestra `vivos=0` y `dentroParedAhora=0` al cierre de fase B, por lo que existe una discrepancia documental sobre el requisito de supervivencia al tick final. No inventar un nuevo criterio: tratar el cierre histórico como aceptado según su decisión/documentación posterior y escalar la contradicción para reconciliarla antes de afirmar que todos los criterios originales se cumplieron.
6. El runtime q de esta nota duró 3.600 ticks: es un diagnóstico temprano de la rama `fix/nav-planner-resumable-zombies`, NO una campaña oficial A2 de 12.000 ticks y NO revoca por sí solo el cierre histórico. Sí deja una regresión de navegación por validar en la rama de trabajo.
7. Tras `git fetch origin`, la rama actual está divergida de `origin/feature/autonomous-village`: 12 commits solo locales y 5 solo remotos. No se hizo merge/rebase/pull. Preservar el árbol sucio y resolver la integración en una fase separada conforme a la política de ramas.

## Regresión A2 de 12.000 ticks — ejecución en curso (09-dic-2026)

- RunId: `nav-siege-regression-20261209t`; job AegisDesk: `e0754e42-8862-40d3-b2d3-d52390829a6b`.
- GameDir nuevo: `build/a2n/nav-siege-regression-20261209t/game`; mundo `a2n` desechable. Fase A=3.000, fase B=12.000, recuperación=1.200 ticks.
- Flags obligatorios confirmados en el log: `traceNav=true`, `traceGlobalSearch=true`, `a2nDiagnostics=true`, `a2nPopulationQueryHarness=true`, `a2nMaintenanceHook=true`.
- Servidor NeoForge 1.21.1 / Java 21 inició correctamente, fixture de producción generó 16 aldeanos, 4 guardias y 12 profesionales; muro inicial 992/992. Spawn 8/8, sin fallos. Registro de asedio completado.
- Corte temprano de traza: 641 ticks observados, 22.076 líneas / 6.479.872 bytes, 91 búsquedas locales pendientes, 31 completas, 70 inicios globales, 13 reinicios, 32 cierres globales, 3.116 eventos BREAK_, 430 DROP_ y 0 BUILD_ en ese corte. Es una observación temprana, no un resultado.
- Se descartó el intento `nav-siege-regression-20261209s` porque se había desactivado `traceGlobalSearch`; el propio harness cerró `INVALIDO (raid) - JVM_TRACE_PROPERTIES missing`. No usar ese intento como evidencia de navegación. El intento previo `...r` se detuvo durante el arranque y no llegó a crear mundo; no se tocó el directorio persistente `/workspace/run/saves`.
- El run t terminó con exitCode=0; revisar el resultado terminal de abajo.

### Corte intermedio t — 3.881 ticks observados

- Traza: 70.553 líneas / 21.159.936 bytes; 422 búsquedas locales pendientes, 77 completas; 192 inicios globales, 86 reinicios, 78 cierres globales; 3.633 BREAK_, 1.276 DROP_ y 19 BUILD_.
- IDX3 (UUID `cc571064-4659-45e3-9b9c-ced2c85aeb34`) avanzó desde 597,77,581 hasta 600,77,581 y su búsqueda local llegó a 696/900 expansiones en tick 3.881. La búsqueda está progresando, no está congelada.
- IDX4 (UUID `dceb4deb-c68f-4d2b-ac7e-0dcbf842a828`) permanece en 568,122,533, pero su búsqueda global avanza: 4.619/8.000 expansiones en tick 3.681.
- IDX8 (UUID `ed49310c-16e9-46f1-a365-55eae1b44e0f`) permanece en 749,63,533; búsqueda global 5.393/8.000 en tick 3.790.
- IDX7 se mantiene cerca de 716,69,478 tras BREAK verificado; IDX1 avanzó hasta 673,76,71,555,5, distancia 25,87 al núcleo. No emitir veredicto hasta completar 12.000 ticks y recuperación.

### Resultado terminal t — 12.000 + 1.200 ticks

- Job `e0754e42-8862-40d3-b2d3-d52390829a6b`: SUCCEEDED, exitCode=0, Java 21 / Gradle Wrapper 8.8. El mundo usado fue el GameDir desechable `build/a2n/nav-siege-regression-20261209t/game`.
- Spawn: 8/8. Al tick 12.000: 5/8 habían entrado alguna vez al radio exterior `R_RADIO_ALDEA=71`; solo 4/8 registraron evento estricto `DENTRO-PARED` (`R_RADIO_ANILLO=62`): IDX6 tick 910, IDX2 tick 988, IDX5 tick 2349, IDX1 tick 2786. IDX3 entró al radio exterior en tick 8347, pero nunca al radio interior. IDX4/7/8 no registraron entrada estricta.
- Snapshot t=12.000: vivos=3, muertos=5, desaparecidos=0, dentroParedAhora=0. Supervivientes: IDX3 (distancia 66,81), IDX7 (77,86) e IDX8 (87,44); ninguno dentro del radio interior 62. En los últimos 1.200 ticks IDX7 e IDX8 no cambiaron de celda; IDX3 avanzó aproximadamente 0,97 bloques y quedó fuera del radio interior.
- Integridad del muro al cierre: 972/992 bloques presentes, 20 faltantes y 10 columnas no sólidas.
- Post-raid: se retiraron 3 atacantes vivos para recuperación; al final de 1.200 ticks de recuperación quedaron 0 vivos, 5 muertos y 3 desaparecidos/retirados.
- `fin.txt`: C4_PASS; 16 supervivientes del poblado, guardias combatieron, 12/12 profesionales reanudaron, 0 bajas de trabajadores, 0 no resueltos, 3 retirados para recuperación y 0 fallos de instrumentación.
- El harness escribió `A2 VEREDICTO=SIN UMBRAL CONTRATADO`, pero los documentos de aceptación sí contienen contratos. Contra el cierre posterior (8/8 entradas estrictas), el run obtuvo 4/8 y falla. Contra el criterio aprobado inicial (6/8 perímetro + al menos un atacante vivo dentro al tick 12.000), obtuvo 5/8 y 0 vivos dentro: también falla. Además, 2 supervivientes fuera del radio interior no tuvieron progreso en la ventana final. El PASS de C4 no convierte A2 en PASS.

### Causas raíz confirmadas en la traza t

1. **IDX8 — llegada falsa a waypoint adyacente.** El planificador completó repetidamente rutas locales de un nodo hacia `747,63,532` desde `748,63,532`, con `SIEGE_LOCAL_SEARCH_COMPLETE reached=true accepted=true`. El ejecutor consumía el nodo por tolerancia de distancia aunque `mob.blockPosition()` seguía en la celda origen. El zombi no llegaba físicamente al bloque y replanificaba el mismo paso. Se añadió una puerta de llegada física para el último nodo adyacente WALK/STEP_UP.
2. **IDX7 — guarda de oscilación heredada entre rutas.** En tick 5329 se aceptó una ruta local nueva; en tick 5330 `POST_SNAP_GUARD` abortó esa ruta inmediatamente (`occurrences=3`, `recentCells=24`, `action=abort_route`) usando historial de celdas anterior a la ruta recién aceptada. La entidad no tuvo tiempo de ejecutar el nuevo recorrido. Se añadió reset de historial de oscilación al aceptar una ruta nueva y se extrajo `NavOscillationPolicy` para testear el criterio.
3. **IDX4 — descenso costoso y muerte antes de entrar.** La búsqueda global completó y el zombi bajó de Y=122 a Y=71, pero murió a distancia 72,51 del núcleo, fuera del radio exterior 71. No es un fallo de spawn ni de ticking.
4. **IDX3 — progreso local insuficiente.** Llegó al radio exterior (distancia 66,81) y siguió vivo, pero no alcanzó el radio interior 62 antes del cierre. La búsqueda local sí progresó; su velocidad no bastó para la ventana.
5. **IDX8 — ascenso sin cara válida.** El primer `CLIMB_STEP_PROBE` registró rechazo `sin_cara`; la búsqueda global fue reiniciada y el waypoint local adyacente se consumía sin ocupar la celda. El fix de llegada aborda este último ciclo, pero todavía requiere runtime.

### Cambios de código posteriores al run t — pendientes de validación

- `NavArrivalPolicy.singleNodeWaypointReached(...)`: fuerza ocupación física de la celda para el último nodo adyacente WALK/STEP_UP.
- `NavExecutor.nodoAlcanzado(...)`: aplica la regla cuando queda un único nodo de movimiento y la celda destino es adyacente; añade evento `SINGLE_NODE_WAYPOINT_OCCUPANCY_REQUIRED`.
- `NavOscillationPolicy`: extrae evaluación del historial de oscilación y permite sembrar una historia nueva desde la celda física al aceptar ruta.
- `NavExecutor`: reinicia historial de oscilación al aceptar rutas principales, tácticas y de recuperación DROP; evita que A→B→A de una ruta antigua aborte una ruta recién aceptada.
- `NavArrivalPolicyTest` añade 4 aserciones de ruta uninodo/multinodo; `NavOscillationPolicyTest` añade 5 aserciones. Se agregó el test al task Gradle `policyTest`.
- Un build/test lanzado antes de completar estos últimos cambios no sirve como validación final. Ejecutar nuevamente `compileJava compileTestJava policyTest` y después un runtime corto con ambas trazas activadas. A2 continúa fallando en esta revisión hasta que el runtime posterior a los fixes demuestre progreso real.

### Revisión adicional de todos los puntos de aceptación de rutas

- Al recorrer todas las asignaciones `route = ...` en `NavExecutor`, se encontró un punto omitido: `intentarRutaGlobalValidada()` aceptaba `global.route()` y reiniciaba `routeIndex`, pero no limpiaba el historial anti-oscilación. Una ruta global nueva podía heredar las celdas de una ruta anterior y ser abortada prematuramente por `POST_SNAP_GUARD`, aunque los caminos local/táctico/DROP ya habían sido corregidos.
- Se añadió `resetOscillationHistoryForAcceptedRoute(now, "global_route_accepted")` al punto de aceptación global. Se conserva el cursor en cero y el origen físico como semilla de la nueva ventana.
- Esta es una corrección de cobertura del mismo defecto, no una nueva causa confirmada en runtime. Debe compilarse y validarse con test/runtime.
- El build anterior al cambio de este último punto sí terminó correctamente: job `d456006b-0757-4f58-904b-346d0b6dc6a9`, Java 21, Gradle Wrapper 8.8, `compileJava`/`compileTestJava` UP-TO-DATE y `policyTest` BUILD SUCCESSFUL. Incluyó `NAV_ARRIVAL_TEST`, `NAV_OSCILLATION_POLICY_TEST`, `NAV_PLANNER_STATE_TEST` y el resto de la suite de políticas. **No valida todavía el reset añadido a la aceptación global.**
- Nueva validación incremental posterior al ajuste: job `ef24e4c8-c5f3-4c51-916e-0ba1571b9801`, `compileJava compileTestJava policyTest`, Java 21; consultar estado terminal antes de runtime.
- GameDir desechable preparado para la siguiente comprobación: `build/a2n/nav-siege-fixcheck-20261208r/game`; mundo nuevo `a2n`. No se ha iniciado todavía el servidor de esta corrida.
- AegisDesk volvió a READY tras varios errores internos transitorios de herramientas. Dos errores adicionales de `ReferenceError` fueron errores de variables en la orquestación de la sesión, no fallos del servidor. Qwen 4 contestó un saludo de prueba, pero las solicitudes técnicas siguieron devolviendo `LOCAL_LLM_EMPTY_RESPONSE`; no hay auditoría independiente recibida.

## Resultado runtime de comprobación r y diagnóstico siguiente (09-dic-2026)

- La validación incremental posterior al reset de ruta global terminó exitCode=0: job `ef24e4c8-c5f3-4c51-916e-0ba1571b9801`, Java 21, Wrapper 8.8, `compileJava compileTestJava policyTest` PASS.
- Runtime desechable `nav-siege-fixcheck-20261208r`: 3.600 ticks, exitCode=0, sin fallos de instrumentación. `fin.txt` confirma C4_PASS (12/12 trabajadores reanudados, cero bajas, cero unresolved, 5 retirados para recuperación).
- A2 sigue sin aprobarse: 5 atacantes vivos, 3 muertos, 4/8 entraron al perímetro alguna vez, 1/8 dentro de la muralla al final. Esta fue una comprobación corta, no la campaña de aceptación A2.
- IDX7: `ROUTE_OSCILLATION_RESET` observado en tick 2235 tras aceptar ruta local; no se observó `POST_SNAP_GUARD` abortando la ruta recién aceptada. El agente siguió sin completar misión porque la búsqueda local/global acabó en `presupuesto_global_agotado`, con 900 expansiones, frontera 65 y `routeNodes=1`. El reset anti-oscilación parece corregir el aborto inmediato, pero no resuelve la ruta imposible/estancada.
- IDX8: la ruta local inicial completó 8 nodos y el agente se movió desde X=756 hasta X=749. Después reinició la búsqueda estratégica desde 749,63,533 hacia 725,71,533 y no se registró su finalización dentro de 3.600 ticks. No se observó el evento `SINGLE_NODE_WAYPOINT_OCCUPANCY_REQUIRED`; el fix de llegada exacta no queda validado por este run.
- IDX3: la traza muestra secuencias de `A2_LOCAL_STAIR_WAIT reason=CADENCE_WAIT` con `local=0/64`; la traza específica `NavStairTrace` estaba desactivada, por lo que no se puede distinguir si la espera se debe al cooldown, a una escalera pendiente no atravesada o a rechazo geométrico.
- Se agregó a `build.gradle` el mapeo opcional `-Pa2nTraceStair=true` y `-Pa2nTraceStairCandidates=true` hacia las propiedades JVM `devilrpg.a2n.traceStair` / `devilrpg.a2n.traceStairCandidates`. Esto permite la siguiente corrida de diagnóstico sin activar trazas de candidatos de alto volumen por defecto.
- Siguiente paso: ejecutar un GameDir nuevo de 1.200–1.800 ticks con `traceNav=true`, `traceGlobalSearch=true`, `traceStair=true`, candidatos desactivados; extraer eventos `STAIR_BUILDER_ENTER/COOLDOWN/RETURN/GATE_FALSE` por UUID de IDX3/IDX4. No cambiar aún la lógica de escalera sin esa evidencia.
- El run r cerró y guardó su GameDir. El estado anterior de este documento que decía "no se ha iniciado" queda supersedido por este addendum.

## Hallazgo confirmado de ascenso IDX8 y corrección (09-dic-2026)

- Run desechable `nav-stair-diagnostic-20261208s`, 1.800 ticks, `traceNav=true`, `traceGlobalSearch=true`, `traceStair=true`, candidatos false. `fin.txt`: C4_PASS, 12/12 trabajadores reanudados, cero bajas, cero no resueltos, cero fallos de instrumentación.
- La traza de IDX8 (UUID `fd6852ff-0cc8-425d-9ae6-3b9d86f0702d`) confirmó la causa: `intentarAscenso()` rechazaba todas las direcciones con `sin_cara` porque exigía que el bloque adyacente ya fuera sólido. Sin embargo, el contrato `NavClimbStepPolicy.clearable()` permite explícitamente una cara vacía y `placeable()` permite colocar un escalón en esa celda si hay soporte, espacio para cabeza/techo, no invade AABB y no está protegida.
- IDX8 estaba sobre una plataforma de hielo, Y=63, con misión Y=71. Las cuatro celdas adyacentes eran aire, con soporte bajo ellas. El planificador global permanecía pendiente y la rutina de ascenso rechazaba el único mecanismo que podía construir una escalera artificial desde terreno plano.
- La traza de `NavStairBuilder` que reporta `desnivel -8 <= caida segura 3` es la puerta de descenso; no debe confundirse con el defecto del ascenso. El defecto confirmado es el filtro `sin_cara` en `NavExecutor.intentarAscenso`.
- Corrección local aplicada: una cara vacía puede iniciar `CLIMB_STEP`; una cara sólida solo puede usarse si es BREAKABLE y `puedeRomperNodoDeNavegacion` lo autoriza. Se conserva la validación posterior de soporte, AABB, protección, despeje de cabeza/techo y aterrizaje físico exacto.
- `NavClimbStepPolicyTest` ya cubre cara vacía clearable, fase PLACE y colocación con soporte; el build en curso debe verificar que estas pruebas y la integración compilan.
- Build posterior al fix de ascenso: job `6324514c-b226-46dc-9b2f-23cfbd1cb2c4`, `compileJava compileTestJava policyTest`, Java 21. Consultar resultado terminal antes del runtime.
- Siguiente runtime: GameDir desechable nuevo con `traceNav=true`, `traceGlobalSearch=true`, `traceStair=true`, candidatos false. Para IDX8 verificar `CLIMB_STEP_START`, `CLIMB_STEP_PLACED`, `CLIMB_STEP_DONE` y cambio físico de Y=63 a Y=64, sin consumir el step antes de la ocupación grounded/support/AABB. No declarar A2 aprobado por un runtime corto.

## Resultado de validación del ascenso plano (run t, 09-dic-2026)

- Build job `6324514c-b226-46dc-9b2f-23cfbd1cb2c4`: `compileJava compileTestJava policyTest` PASS, exitCode=0, 5m21s. Marcadores: `NAV_ARRIVAL_TEST` PASS, `NAV_OSCILLATION_POLICY_TEST` PASS (5), `NAV_CLIMB_STEP_POLICY_TEST` PASS (19), `NAV_CLIMB_POLICY_TEST` PASS.
- Runtime `nav-climb-flat-step-20261208t`: 1.800 ticks, exitCode=0. C4_PASS; 12/12 trabajadores reanudados, cero bajas, cero no resueltos y cero fallos de instrumentación.
- A2 no aprobado ni evaluado por umbral: 3/8 entraron al perímetro alguna vez, 0/8 dentro de la muralla al final, 6 vivos y 2 muertos. Es un diagnóstico corto.
- IDX8 confirmó el arreglo de ascenso: `CLIMB_STEP_START` tick1 en cara vacía; `CLIMB_STEP_PLACED` tick2; salto tick10; `CLIMB_STEP_DONE` tick16 con posición física en 755,64,533. Luego encadenó siete ascensos verificados (Y=63 a Y=69), cada uno con bloque colocado, salto y confirmación grounded. No hubo caída ni fallo de ascenso.
- Después del séptimo ascenso, el agente estaba en 737,69,533 hacia 727,71,533. La búsqueda local seguía en 857/900 expansiones al tick1782 y el run terminó en tick1800; no se concluye que la ruta final sea imposible. El siguiente diagnóstico debe dar más ventana para que esa búsqueda termine y el agente complete el ascenso restante.
- El fix de cara vacía queda validado funcionalmente para siete pasos consecutivos. Aún no se declara que IDX8 complete la misión ni que A2 pase.
- Qwen 4: se intentó auditoría técnica paralela, pero las llamadas sustantivas siguieron devolviendo `LOCAL_LLM_EMPTY_RESPONSE`; solo se obtuvo un saludo corto. No atribuirle conclusiones.
- Siguiente: runtime nuevo de 3.600 ticks, mismo seed/configuración, trazas nav/global/stair activas y candidatos desactivados. Medir si IDX8 completa la búsqueda de 900 expansiones tras Y=69 y si otros atacantes entran a la muralla. No modificar la lógica de ascenso hasta ver ese resultado.


