# A2 — Auditoría de reinicios de A* y cancelación por terreno (09-dic-2026)

## Estado y alcance

- Rama: `fix/nav-planner-resumable-zombies`. Tras `git fetch origin`, HEAD local y `origin/fix/nav-planner-resumable-zombies` están idénticos (0 commits locales/remotos exclusivos); el árbol de trabajo sigue dirty con los cambios documentados y no se limpió ni se guardó en stash.
- El árbol de trabajo ya contenía modificaciones locales y archivos nuevos antes de esta auditoría. Se preservaron íntegramente; no se hizo reset, stash, limpieza, merge ni cambio de rama.
- El build previo al análisis, job `35f17e4b-a92c-4d47-9204-1a1ffb382835`, terminó `SUCCEEDED`, exitCode=0, con Gradle Wrapper 8.8 / Java 21: `compileJava compileTestJava policyTest`.
- A2 continúa FALLANDO en el runtime `nav-siege-regression-20261209t`; C4_PASS no cambia ese resultado.
- Esta auditoría es del archivo de traza ya existente. No es una nueva campaña runtime.

## Recuento reproducible de reinicios

Se añadió la utilidad `tools/a2n/SummarizeGlobalRestarts.java`, que recorre el archivo original:

`build/a2n/nav-siege-regression-20261209t/nav-trace.log`

Salida observada:

```text
TOTAL=144 START_CHANGED=118 GOAL_CHANGED=36 BOTH_CHANGED=16 SAME_ENDPOINTS=6 OLD_EXP_ZERO=4 OLD_EXP_POSITIVE=140 MALFORMED=0 ENTITIES=7
```

Las categorías START_CHANGED y GOAL_CHANGED se solapan: 16 reinicios cambiaron ambos. Por tanto:
- 118/144 reinicios (81.9%) cambiaron la celda de inicio.
- 36/144 (25.0%) cambiaron el objetivo.
- 16/144 cambiaron ambos.
- 6/144 mantuvieron inicio y objetivo iguales; esos reinicios requieren distinguir fingerprint de terreno, nivel o parámetros.
- 4 reinicios descartaron una sesión con cero expansiones útiles; 140 ya habían hecho alguna expansión.

El checkpoint previo decía 137 reinicios. El recuento directo del archivo da 144. Se conserva la discrepancia: para esta auditoría manda el archivo y la utilidad reproducible; no se reescribe retroactivamente la nota anterior sin explicar el origen de la diferencia.

### Distribución por entidad

| UUID | Reinicios | Inicio distinto | Objetivo distinto | Ambos | Mismos extremos |
|---|---:|---:|---:|---:|---:|
| 5437dc99-cc35-420e-9684-700b1e59936f | 48 | 39 | 15 | 6 | 0 |
| 8130a69e-668f-4dc4-92bc-b8eb8db856cb | 1 | 0 | 1 | 0 | 0 |
| cd76964b-46b8-420e-bcc6-bc81d71f19fd | 33 | 26 | 6 | 3 | 4 |
| dceb4deb-c68f-4d2b-ac7e-0dcbf842a828 (IDX4) | 17 | 15 | 1 | 1 | 2 |
| e761bc33-2222-4c2b-ac3c-31647d546a36 | 26 | 21 | 7 | 2 | 0 |
| ed49310c-16e9-46f1-a365-55eae1b44e0f (IDX8) | 1 | 1 | 0 | 0 | 0 |
| f4732bd8-7457-422b-b1e2-cb82fe1b7232 | 18 | 16 | 6 | 4 | 0 |

Las columnas por cambio también se solapan; no deben sumarse como categorías exclusivas.

## Evidencia concreta

### IDX4

17 reinicios en su UUID. Ejemplos observados:
- `oldStart=569,119,525` → `newStart=568,119,525`, mismo objetivo `571,116,528`.
- `oldStart=568,119,525` → `newStart=567,119,525`, mismo objetivo.
- `oldStart=567,119,524` → `newStart=567,118,524`, mismo objetivo.
- También se observaron cambios de objetivo local, y dos reinicios con el mismo origen/objetivo.

Esto prueba que el desplazamiento de la entidad mientras la búsqueda estaba pendiente reinició sesiones en IDX4. No prueba que todos sus 17 reinicios fueran causados por movimiento.

### IDX8

Se observó un reinicio:
- `oldStart=756,63,533`
- `newStart=749,63,533`
- objetivo conservado `725,71,533`
- la sesión anterior llevaba 6 expansiones.

Es una confirmación directa de que el desplazamiento durante la búsqueda estratégica descartó trabajo ya realizado.

### IDX3

El filtro de reinicios para su UUID no encontró `GLOBAL_SEARCH_RESTART`. Sí se encontraron cancelaciones explícitas:
- `terrainChanged` en tick 281 y 561, entre otras.
- `intentarPlanDeTunel` en tick 312.

Por tanto, IDX3 aporta evidencia de cancelaciones del propietario, no de reinicios por cambio de start en ese archivo.

## Causa en código

En `NavExecutor.rutaGlobalHacia()`, la continuidad exige `globalSearchStart.equals(yo)`; además, la llamada a `planGlobalIncremental` recibe el bloque actual del mob como start.

En `NavPlanner.planGlobalInternal()`, una sesión retenida se descarta si cambia `retained.start`, el objetivo, el nivel, los modos de búsqueda, la huella de terreno, el radio, la ventana vertical o el máximo de expansiones.

La búsqueda local de asedio `planSiegeLocalIncremental()` también pasaba `mob.blockPosition()` como start en cada llamada a `planLocalIncremental()`, que comparte `planGlobalInternal()`. Por tanto, el mismo requisito de identidad exacta aplica a ambas rutas incrementales.

## Hallazgo adicional: cancelación incompleta en terrainChanged()

La inspección de `NavExecutor.terrainChanged()` mostró que se cancelaban `globalSearchHandle` y su cache, pero no `siegeLocalSearchHandle`. La huella calculada por `fingerprintSearchTerrain()` cubre vecindarios 3x3 de start y objetivo, no todo el volumen que la búsqueda pudo expandir. Una mutación en otra celda del grafo podía dejar una sesión local retenida con estado anterior.

Corrección aplicada en este árbol:
- `terrainChanged()` llama ahora a `cancelSiegeLocalSearch()` junto a la cancelación de la búsqueda estratégica.
- La llamada borra el estado retenido y reinicia el marcador de traza local.
- Esta corrección es conservadora: un cambio de terreno verificado invalida ambas sesiones del mismo executor.

## Instrumentación añadida

En el evento `GLOBAL_SEARCH_RESTART` ahora se registran:
- fingerprint anterior/nuevo del terreno;
- modos anteriores/nuevos (`exactGoal/allowBreak/exactRecoveryRules`);
- límites anteriores/nuevos (`maxRadio/verticalRange/maxExpansions%).

El propósito es separar los seis casos donde origen y objetivo no cambiaron, y evitar que todos los reinicios queden etiquetados solo como `search_parameters_changed`.

## Corrección de continuidad y reconexión — aplicada, pendiente de validación

Se implementó una política conservadora de continuidad en el árbol de trabajo:

1. Las búsquedas globales y locales de asedio mantienen un `start` anclado durante los slices; dejan de pasar la posición viva como un nuevo origen cada tick.
2. Se permite continuar mientras la entidad permanezca dentro de una deriva máxima de 8 bloques (distancia 3D al cuadrado <= 64). Superado el límite, se cancela la sesión y se inicia otra desde la posición física actual.
3. Al completar la búsqueda, `NavRouteRebasePolicy` solo permite reutilizarla si la entidad está exactamente en el ancla o en una celda de nodo de la ruta.
4. Cuando está en un nodo, se construye el sufijo desde ese nodo **incluyéndolo**, para que el executor vuelva a validar la transición de ese nodo (BREAK/BUILD/DROP incluidos).
5. Si no coincide exactamente con ningún nodo, se rechaza el resultado y se planifica de nuevo desde la posición física actual. No se ejecuta una ruta desconectada.
6. La misma política se aplica a la ruta global y al A* local de asedio.
7. `terrainChanged()` cancela ambas sesiones; un cambio de mundo no conserva una frontera local obsoleta.
8. `GlobalSearchHandle` expone una generación monotónica por sesión. `NavExecutor` usa ese ID para reiniciar el delta de expansiones cuando el planner reinicia internamente una sesión, evitando subcontar expansiones si el nuevo slice supera el valor de la sesión anterior.

Se añadió `NavRouteRebasePolicy` y cinco aserciones en `NavPlannerStateTest`: origen sin cambios, reconexión a nodo exacto, preservación de transición/actionPos, retención del nodo de acción para revalidación y rechazo de una celda cercana que no pertenece a la ruta.

La instrumentación `GLOBAL_SEARCH_RESTART` ahora informa cambios de start, objetivo, nivel, fingerprint, modos y límites para distinguir causas en la próxima traza. El evento `NAV_GLOBAL_SEARCH_PENDING` registra también `anchor` y `current` para correlacionar deriva con slices.

**Límites de la validación:** la política pura tiene pruebas unitarias; la integración en ambos planificadores aún requiere build posterior y runtime. El anclaje no vuelve segura una ruta si cambia el terreno: la invalidación por `terrainChanged()` sigue siendo obligatoria y se conserva el límite de deriva. No se declara resuelto A2 por esta implementación.

## Validación posterior

- Build diagnóstico anterior, job `ca504b18-3a7b-45dd-9e68-e8353f23d0ac`: PASS, pero comenzó antes de integrar la política de rebase en ambos planificadores; no es la validación final de esta corrección.
- Build posterior a la integración completa, job `c18c2634-79f6-4d62-956c-7271e0c798eb`: `compileJava compileTestJava policyTest`, Java 21 / Gradle Wrapper 8.8, exitCode=0, `BUILD SUCCESSFUL in 6m 47s`.
- `NAV_PLANNER_STATE_TEST: OK`; se verificaron explícitamente las cinco aserciones nuevas de rebase: origen intacto, nodo intermedio exacto, preservación de transición y actionPos, retención del nodo de acción y rechazo de celda cercana fuera de ruta.
- El resto de `policyTest` también terminó PASS, incluidos `NAV_SEARCH_BASELINE_TEST` (119 comprobaciones), `NAV_PLANNER_METRICS_TEST` (68), `NAV_ARRIVAL_TEST`, `NAV_OSCILLATION_POLICY_TEST`, `NAV_CLIMB_STEP_POLICY_TEST`, y las suites de aldeanos/guardias.
- Build final con lógica y pruebas: job `c18c2634-79f6-4d62-956c-7271e0c798eb`, `compileJava compileTestJava policyTest`, PASS, 6m47s; las cinco pruebas de rebase quedaron verificadas.
- Compilación posterior a los últimos ajustes de comentario/traza (GLOBAL_SEARCH_PENDING ahora muestra anchor y current): job `7cb10655-0f89-4c5e-9e89-dd2cf37d25b4`, `compileJava compileTestJava`, PASS, 1m27s.
- No se ha ejecutado runtime posterior a la integración.
- Qwen 4: `local_llm_status` y `/v1/models` responden; `local_llm_chat` y `local_llm_analyze_code` devuelven HTTP 400. El contrato de las herramientas actuales entrega texto al modelo, no le concede herramientas AegisDesk para leer el workspace. No se atribuyen hallazgos a Qwen.

## Próximos pasos

1. Confirmar el build job `ca504b18-3a7b-45dd-9e68-e8353f23d0ac`.
2. Revisar el nuevo detalle de reinicio con un runtime diagnóstico corto y GameDir nuevo; comprobar especialmente los reinicios con mismos extremos.
3. Implementar `NavRoute` rebase/suffix seguro y anclaje limitado para global/local, con pruebas de nodo exacto, transición de acción y posición fuera de ruta.
4. Repetir build y runtime corto; medir reinicios, progreso físico y C4.
5. Solo después, ejecutar campaña completa de aceptación A2 (12.000 ticks) con los criterios aprobados, sin rebajarlos.
