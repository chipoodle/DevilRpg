# Informe forense A2 — gap del run `nav-siege-dropfix-full-20261209ab`

Agente: **gap-ab** (delegado como `agent-1`, reportando a `lead`) · Modelo: unsloth/Qwen4-35B-A3B-GGUF
Fecha: 2026-12-10, America/Mexico_City · Modo: auditoría de solo lectura (salvo este archivo).

Pregunta del encargo: ¿por qué ocurrió el gap A2 en el run post-parche `build\a2n\nav-siege-dropfix-full-20261209ab\` (PhaseA=3000 + PhaseB=12000 ticks, RecoveryTicks=1200, modo raid, build CON NavDropGroundingPolicy + NavSiegeSearchPriorityPolicy)? El veredicto previo del lead era 5/8 entraron alguna vez — debajo del mínimo contractual ≥6/8. Este informe NO declara PASS ni cierra A2; separa hechos, inferencias e hipótesis y cita línea a línea.

---

## §0 Alcance y limitaciones

**Cubierto.** `srv.log` (3,665 líneas) y `nav-trace.log` (~48.6 MB, 156,976 registros según el cierre propio del trace: srv.log:L3648) del run indicado; documentos de criterios A2 y los docs forenses previos del run Z solo para contraste de baselines. Código leído únicamente para localizar puntos de emisión de eventos (citas file:line).

**Limitaciones explícitas.**
1. `nav-trace.log` tiene columnas con comas dentro del campo `objetivo` ("661, 71, 533"); un split ingenuo por coma rompe el parse después de la columna 9. Todas las mediciones de posición aquí usan regex sobre los primeros campos y no depender de eso.
2. Los eventos `BUDGET` no llevan clave `tick=`; se localizan por posición de línea y por contenido, no por tick embebido.
3. `RAID PROX` solo se emite cerca del radio del observador de la aldea (`radioAldea=71`, `radioAnillo=62`); NO es un libro mayor completo de movimiento. Los conteos de movimiento usan las filas CSV del trace, no PROX.
4. Varios censos regex pueden omitir eventos sin `uuid=` o con orden de campos distinto (p. ej. `GLOBAL_SEARCH_START/COMPLETE/CANCEL`; para idx=3 el censo no lista MOVE_COMMAND aunque sí se movió). Los conteos por-idx se citan como censos, con esa salvedad.
5. Las marcas de tiempo del harness son locales del servidor; no se afirma conversión UTC alguna.
6. Dos mediciones mías intermedias (ventana estricta [10800,12000] con regex mal escapada y un recount agregado de `presupuesto_global_agotado`) arrojaron conteos inconsistentes entre pasadas; donde hubo conflicto, se prefiere el parse limpio por segmentos estables y los volcados literales. Se deja constancia de que quedaron discrepancias sin reconciliar (ver §3.8).

---

## §1 Fuentes e identidad del run

| Fuente | Ruta | Datos clave |
|---|---|---|
| Log servidor | `build\a2n\nav-siege-dropfix-full-20261209ab\srv.log` (3,665 líneas) | snapshots cada 300 t; bloques FASE A/B; RESULTADO/DESAPARECIO; sección C4 |
| Trace de nav | `build\a2n\nav-siege-dropfix-full-20261209ab\nav-trace.log` (~48.6 MB) | header `# schema=a2n-navtrace/1 run=nav-siege-dropfix-full-20261209ab traceNav=true navCustom=NavExecutor-single-authority`; 156,976 registros (srv.log:L3648 `TRACE NAV cerrado: registros=156976 descartados=0 fallos=0`) |
| Criterios A2 | `docs\autonomous-village\A2-ACCEPTANCE-CRITERIA.md` | APPROVED 2026-11-14; "This contract must not be changed to fit results." |
| Resultado harness | `build\a2n\nav-siege-dropfix-full-20261209ab\fin.txt` | `C4_PASS (raid)` (literal; nunca equiparable con A2) |

Repo: DevilRpg, rama `fix/nav-planner-resumable-zombies`, HEAD `e846b017`; docs en commit `fa40db30` sobre él. Build del run: CON NavDropGroundingPolicy + NavSiegeSearchPriorityPolicy.

UUIDs por idx usados abajo: idx=1 `2a95852e…`, idx=2 `f4c4d41f…`, idx=5 `423d3153…`, idx=6 `fac57626…`, idx=7 `659e2c05…`, idx=8 `a93c76e5…`.

---

## §2 Metodología y precauciones de medición

- Barridas dirigidas (Select-String/grep), no volcados completos; ventanas cortas confirmadas con re-volcados literales cuando el contenido se cita textualmente.
- La columna 1 del trace es `tickServidor` y la 2 `raidTick`; en las primeras filas difieren por ~+1 (p. ej. primera fila: tickServidor=0, raidTick=1). Las ventanas de este informe usan `tickServidor` cuando se dice "tick" de trazas, salvo indicación contraria.
- Cambio de posición = igualdad exacta de cadena sobre los valores x|y|z; para desplazamientos microscopicos (jitter) esto sobre-cuenta cambios "reales", pero nunca los sub-cuenta: 0 cambios significa 0 movimiento medible por igualdad exacta, que es el estándar del propio documento A2 ("measurable position/distance change").
- Los trailers finales del trace dan integridad por-idx: idx=7 y idx=8 `registros=12000 primerTick=1 ultimoTick=12000 huecos=0` (filas de fin de archivo); idx=5=3866, idx=6=3928. Verificado además: **cero líneas EVT con tick > 12000** — el trace cierra exactamente en raidTick 12000.

---

## §3 HECHOS (cada uno con cita verificada)

### 3.1 Bloques de veredicto y resultado — transcripción literal

**Bloque FASE A (alrededor de t=3000), verificado literalmente:**
- srv.log:L2044 `[A2N] RESUMEN FASE A t=3000 spawneados=8/8 fallosSpawn=0 vivos=7 muertos=1 desaparecidos=0 entraronPerimetroEver=4 dentroParedAhora=3`
- srv.log:L2048 `VEREDICTO B: SIN UMBRAL CONTRATADO (informativo; no se declara exito ni fracaso)...` — nota fáctica: la etiqueta dice "B" dentro del bloque de FASE A. Se cita tal cual, sin interpretar.
- srv.log:L2051 `[A2N] DESAPARECIO idx=2 t=3000 (entidad eliminada o no disponible)` — no existe línea RESULTADO para idx=2 en ningún bloque final.
- **srv.log:L2054 `RAID RESULTADO idx=4 vivo=true salud=17.05 finalPos=568, 122, 533 distHorizontal=92.80 entroPerimetroEver=false dentroParedAhora=false`** — esta es la línea citada por el lead ("vivo Y=122 d=92.80"); pertenece al bloque FASE A, NO al estado final.
- srv.log:L2059 `RAID RESULTADO idx=3 vivo=true salud=17.76 finalPos=609, 77, 582 distHorizontal=74.70 entroPerimetroEver=false dentroParedAhora=false` — idx=3 ya está elevado (Y=77) desde FASE A.
- srv.log:L2061 inicio de FASE B en t=3001.

**Bloque final [t=12000], verificado literalmente:**
- srv.log:L3561 `RAID PROX idx=3 dist=66.81`
- **srv.log:L3562 `[A2N] RAID SNAPSHOT t=12000 vivos=3 muertos=5 desaparecidos=0 entraronPerimetroEver=5 dentroParedAhora=0 seguidos=8 fase=B`**
- srv.log:L3563–L3565 `RAID NAV idx=3/7/8` (los tres sobrevivientes, estado PLANNING)
- srv.log:L3566 `[A2N] RESUMEN FASE B t=12000 spawneados=8/8 fallosSpawn=0 vivos=3 muertos=5 desaparecidos=0 entraronPerimetroEver=5 dentroParedAhora=0`
- srv.log:L3567 TOTALES B; srv.log:L3568 `PARED (esperadas=992 presentes=976 faltantes=16)`
- srv.log:L3569 `CRITERIOS B (... medido: entraron=5/8 dentroPared=0 vivos=3 ...)`
- **srv.log:L3570 `VEREDICTO B: SIN UMBRAL CONTRATADO (informativo...) entraron=5/8 vivos=3 muertos=5 desaparecidos=0`**
- srv.log:L3571 BAJAS con `atribucionDeCombate=NO MEDIDA`; srv.log:L3572 `RETIRADA NO MEDIDA`
- srv.log:L3573/L3574 `[A2N] DESAPARECIO idx=1/idx=2 t=12000`
- **srv.log:L3575 `RAID RESULTADO idx=3 vivo=true salud=17.76 finalPos=614, 77, 580 distHorizontal=66.81 entroPerimetroEver=true dentroParedAhora=false`**
- srv.log:L3576–L3578 `DESAPARECIO idx=4/idx=5/idx=6 t=12000` — sin línea RESULTADO para ninguno de los tres.
- **srv.log:L3579 `RAID RESULTADO idx=7 vivo=true salud=17.79 finalPos=707, 68, 473 distHorizontal=75.53 entroPerimetroEver=false`**
- **srv.log:L3580 `RAID RESULTADO idx=8 vivo=true salud=18.44 finalPos=737, 69, 533 distHorizontal=76.30 entroPerimetroEver=false`**
- srv.log:L3581 C4 TEST SIEGE: released attackers=3.

### 3.2 Registro de entradas al perímetro y muertes (eventos RAID ESTADO/BAJA)

Entraron al perímetro (ENTRO-PERIMETRO), **los cinco ANTES de t=12000**:
idx=6 @t=483 (d=70.90), idx=2 @t=553 (70.99), idx=1 @t=1645 (71.00), idx=5 @t=1686 (70.99), **idx=3 @t=8310 (70.99, en 609,77,581)**.

Dentro de la muralla (DENTRO-PARED): idx=6 @t=807, idx=2 @t=900, idx=5 @t=2372, idx=1 @t=2802. Todos pertenecían a zombies que después murieron dentro/near del núcleo.

Muertes: idx=2 @t=1597 (653,71,551); idx=1 @t=3710; idx=5 @t=3848; idx=6 @t=3910; **idx=4 con salud=0 en t≈6536** (última posición 588,71,532, d=72.51 — fuera del perímetro).

### 3.3 Progresión completa de snapshots RAID (cada 300 t)

| t | línea srv.log | vivos | muertos | desaparecidos | ever | dentroParedAhora |
|---|---|---|---|---|---|---|
| 300 | L909 | 8 | 0 | 0 | 0 | 0 |
| 600 | L1048 | 8 | 0 | 0 | **2** | 0 |
| 900–1500 | L1216/L1359/L1474 | 8 | 0 | 0 | 2 | 2 |
| 1800 | L1587 | **7** | 1 | 0 | **4** | 1 |
| 2100–2700 | L1687/L1806/L1916 | 7 | 1 | 0 | 4 | 1→2 |
| 3000 | L2036 | 7 | 1 | 0 | 4 | 3 (= RESUMEN FASE A) |
| 3300–3600 | L2165/L2292 | 7 | 1 | 0 | 4 | 3 |
| **3900** | L2420 | **5** | **3** | 0 | 4 | 1 |
| **4200** | L2445 | **4** | **4** | 0 | 4 | **0** (nunca más >0) |
| 4500–6300 | L2471…L2772 | 4 | 4 | 0 | 4 | 0 |
| **6600** | L2857 | **3** | **5** | 0 | 4 | 0 (idx=4 murió ~t≈6536–6555, ver §3.4) |
| 6900–8100 | L2894…L3034 | 3 | 5 | 0 | 4 | 0 |
| **8400** | L3078 | 3 | 5 | 0 | **5** (idx=3 entró t=8310) | 0 |
| 8700–12000 | L3114…L3562 | 3 | 5 | 0 | 5 | 0 — constantes hasta el final |
| 12300–13200 | L3608/L3628/L3631/L3644 | **0** | 5 | **3** | 5 | 0 (post-veredicto: recuperados/eliminados) |

Transiciones de interés: vivos 8→7 en t≈1597 (idx=2); 7→5 entre t=3600 y 3900 (idx=1, idx=5); 5→4 en t≈3910 (idx=6); 4→3 entre t=6300 y 6600 (idx=4). La quinta entrada al perímetro (idx=3) ocurrió en t=8310 — **dentro** de la ventana, no después de t=12000 (hipótesis "quinta entrada tardía" falsada con dato duro).

### 3.4 idx=4: origen de la anomalía Y=122 y muerte a nivel del suelo — RESUELTO en su totalidad

- **Spawn elevado**: fila inicial del trace, idx=4 aparece en X=566.50, **Y=122.00**, Z=533.50 (nav-trace.log:L169). Los spawns de otros atacantes no están a la misma altura (idx=2 y=73; idx=3 y=96→86): la altura de spawn varía entre atacantes — hecho medido, mecanismo no explicado por ningún artefacto leído.
- **Parque aéreo estático**: ~568.21, 122.00, 533.50 sin cambio desde tick ~501 hasta ~5001 (puntos de control L13106 / L25009 / L47978 / L68223 / L77819 / L87420 / L93360; en t=5001: 568.24, 122.00, 533.40 — L98776). Es decir, **~4,500 ticks flotando**.
- **Descenso lento con movement asistido**: MOVE_COMMAND solo existen en la Fase A en t=12 (L1296); después un cluster WALK en ticks 5017–5074 y transiciones STEP_UP en ticks 5198–5250 (L98936–L102034). En ese tramo baja a 574.63, **111.23**, 530.51 (L104823).
- **Meseta y caída libre**: Y≈109 plateau hasta t=6471; caída libre a Y=99.65 en raidTick 6482 (L114565); aterrizaje en 588.49, **71.00**, 532.68 hacia raidTick 6553–6555 (L115447–L115467, estado PLANNING).
- **Muerte**: srv registra salud=0 en t≈6536 (registro MUERTO), con la última posición medida fuera del perímetro d=72.51; el trace muestra idx=4 vivo y PLANNING hasta raidTick 6553–6555. El desfase de ~19 ticks entre detección de muerte y última fila de trace es consistente con detección por lote (inferencia, ver §4-I1).
- **Cero MOVE_COMMAND después de t=5250**, y sin embargo el descenso hasta Y=71 continúa: el desplazamiento restante lo produce movimiento no-MOVE (DROP_*/gravedad/recuperación). No está itemizado en ningún evento que yo haya podido localizar; se declara como evidencia ausente, no se inventa causa.
- **Nunca entró al perímetro** (entroPerimetroEver=false en ambos bloques: L2054 y limpieza L3576–L3578). Sus 10 eventos RAID PROX son todos en t=6360–6540 — concentrados justo alrededor de su descenso/muerte, coherente con movimiento real pero sin entrada.

**Respuesta a la pregunta del lead sobre idx=4**: el Y=122 no es un residuo de snapshot ni un bug de lectura; es su spawn elevado real, que permaneció ~4,500 ticks y descienda solo en los últimos ~1,500 ticks. La línea L2054 citada por el lead es del bloque FASE A (t=3000); idx=4 murió después, ya en el suelo, fuera del perímetro.

### 3.5 idx=7 — hechos de trazas y srv

- Spawn elevado en 728.50, 63.00, 466.50; se estabiliza hacia tick ~15; **stall casi completo desde tick ~30** (p. ej. 26 filas idénticas en t=30–55).
- Desplazamiento neto ínfimo todo el run hasta su posición final: segmentos estables `707.50|68.00` ×4145 filas desde tickServidor 6078; luego jitter `707.50|69.00`; último cambio de posición medible hacia `707.34|69.00` en **tick ~10201** (desplazamiento X de 0.16 bloques), y desde ahí **estacionario hasta el final** (~1,800 ticks sin movimiento).
- MOVE_COMMAND = **39 en todo el run** (censo por uuid) — el más bajo entre los que tuvieron algún avance.
- Censo: NAV_GLOBAL_SEARCH_PENDING=202 pero **GLOBAL_SEARCH_START=0 y GLOBAL_SEARCH_CANCEL=0**: solicitó búsquedas globales 202 veces y nunca inició ninguna. SIEGE_LOCAL_SEARCH_PENDING=194; COMPLETE=10; TERRAIN_CHANGED_REARM=48.
- Completions locales con `presupuesto_global_agotado` (exp=900): accepted=true ×7 en ticks 4623, 6686, 7120, 7544, 9264, 9727, 10179; **rejected ×1 en tick 11017**.
- Salud: 17.79 en FASE A y 17.79 en el bloque final (L2059-análogo y L3579) — **cero daño recibido en todo el run**, jamás combatido.
- Nunca entró al perímetro; RAID PROX = **0 eventos** (emisión ligada al radio de la aldea: ausencia de prueba, no prueba de quietud — su quietud sale del trace).

### 3.6 idx=8 — hechos de trazas y srv (el caso más nítido)

- Spawn elevado ~756.5, 63.0, 533.5; avance inicial real de ~19 bloques hacia 737.x hasta tickServidor ~1353 (`737.81|69.00|533.50` ×1226 filas).
- Micro-jitter en ticks 2579–2584 y a partir de **tickServidor 2585: congelación total — 9,415 filas consecutivas en exactamente `737.30|69.00|533.50`**, sin un solo cambio hasta raidTick 12000 (trace trailer: registros=12000, huecos=0). O sea, el freeze cubre ~78% del run, incluida toda la ventana final de criterios.
- MOVE_COMMAND = **6 en todo el run**. Censo: NAV_GLOBAL_SEARCH_PENDING=219, COMPLETE=11, CANCEL=1.
- Eventos BUDGET: **los 6 del archivo son todos de idx=8** (L126980–L152065), volcado literal del primero y verificaciones de los siguientes:
  - `EVT BUDGET uuid=a93c76e5-… intento=1/10 pos=737, 69, 533 objetivo=727, 71, 533 exp=900/900 progreso=true espera=80 desenlace=REINTENTO` (L126980)
  - intento=2/10 … `progreso=false espera=160 desenlace=REINTENTO` (L130271); intento=3/10 (L134395, espera=320); intento=4/10 (L140027, espera=400); intentos 5–6 con espera=400.
  - Hecho: en los 6 intentos el presupuesto llega agotado (`exp=900/900`), `progreso=true` solo en el intento 1, y la posición **nunca cambia** entre intentos.
- Completions locales con presupuesto agotado: accepted ×2 temprano (ticks 1757, 2149) y **rejects consecutivos ×7 desde tick 3034** (8082, 8555, 9121, 9842, 10601, 11369 — todos posterior a t=3034): cada finalización de búsqueda local después de ese tick fue rechazada.
- **SIEGE_GLOBAL_SEARCH_PRIORITY = 232 de las 346 ocurrencias totales del run** (reconteo atribuido exacto: idx8=232, idx7=50, idx1=42, idx6=20, idx2=2; **idx3/4/5 = 0**). La política de prioridad de búsqueda global se disparó mayoritariamente sobre el zombie completamente congelado. Emisión en NavExecutor.java:L5135 (`NavTrace.ev("SIEGE_GLOBAL_SEARCH_PRIORITY", "uuid=" + mob.getUUID()…`).
- Salud: 18.44 invariante entre bloques; cero daño. Nunca entró al perímetro; RAID PROX = 0 (misma salvedad de radio).

### 3.7 idx=3 — contexto del quinto entrante (hechos)

- Elevado desde FASE A en Y=77 (L2059: colocación vía ESCALON/CADENA-DIAG ya elevada; L2063 confirma); nunca descendió a Y≤77… se mantuvo en 77 todo el run.
- Timeline de distancia: 78.54 en FASE A → ~74.70 hacia t≈5380 → arrastre de ~1 bloque por ~500–550 ticks. Segmentos estables (parse limpio): `610.22` desde t=8895; `611.24` desde 9473; `612.15` desde 10058; `613.17` desde 10599; `613.38` desde 11146; **`614.14|77.00|~580.6` ×284 filas desde tickServidor 11716 hasta el final**.
- Entró al perímetro en t=8310 (evento ENTRO-PERIMETRO, d=70.99) — pero dentro de la muralla nunca registrado como vivo (DENTRO-PARED solo lista muertos previos). En el bloque final `dentroParedAhora=false` (L3575).
- SIEGE_LOCAL_SEARCH_PENDING = 552 (máximo del run); COMPLETE=34; CANCEL=5. RAID PROX=333 eventos (t=5360–12000): único sobreviviente con actividad de radio visible, congelado en dist=66.81 desde t≈11720 hasta 12000.
- Dentro de la ventana [tickServidor 10800, 12000] hizo avance medible pero marginal (~+0.9 bloque hasta t≈11716) y luego ~285 filas estacionario en su posición final.

### 3.8 Censos de eventos por zombie (totales del run y salvedades)

- `SIEGE_GLOBAL_SEARCH_PRIORITY`: total=346, atribución exacta en §3.6 (NavExecutor.java:L5135 es el punto de emisión).
- `WAIT_GROUNDED` / espera-no-en-suelo: **los 5 eventos del run son todos de idx=5** (uuid 423d3153; L36123, L36988, L38228, L40304, L56460), con velocidad NO nula y `ungroundedTicks` creciente 1→31→81→161→931 — esperas de recuperación de caída durante su descenso, **no** firma de bloqueo estacionario. Emisión en NavExecutor.java:L6145 (`DROP_TAKEOFF_RECOVERY_WAIT_GROUNDED`) y L6155 (`ungroundedTicks=…`). Ausentes para idx=4/7/8.
- Completions `presupuesto_global_agotado` (exp=900), por idx con ticks: idx3 accepted ×18 (ticks 1813..11703); idx7 ×7 accepted + 1 rejected (§3.5); idx8 ×2 accepted + 7 rejected (§3.6); idx5 ×1 accepted (tick 1184). **Discrepancia sin reconciliar**: un pase de conteo agregado arrojó totals ligeramente distintos a los volcados literales por-idx; se citan aquí las listas por tick (consistentes entre pasadas) y no un total global único.
- Semántica de presupuesto en código (citas, no interpretaciones de causa): NavExecutor.java:L5232 comentario "El presupuesto agotado es INCONCLUYENTE mientras haya PROGRESO MEDIBLE"; L1886 `registrarEsperaCadenciaEscalon("presupuesto global agotado")`; L5209–L5232 manejo de presupuesto local agotado (con escalones solo si la geometría lo exige); L4953 emisión de `SIEGE_LOCAL_SEARCH_COMPLETE`. La ruta terminal de fallo (`fallar("replans agotados…")`, NavExecutor.java:L5020) **no aparece** en los eventos de este run.

### 3.9 Sección post-veredicto C4 y cierre (hechos)

- srv.log:L3598 `[A2N] C4 POSTRAID maintenance=OK attackersRemovedForRecovery=3 recoveryTicks=1200`
- Snapshots post-veredicto t=12300/12600/12900/13200 (L3608/L3628/L3631/L3644): todos `vivos=0 muertos=5 desaparecidos=3 entraronPerimetroEver=5 dentroParedAhora=0`.
- srv.log:L3645 C4 DEFENSE: 4/4 guards fought, 12/12 workers alive. L3646 C4 JOB_SITE assignments=11 orphaned=0 duplicateOwners=0.
- **srv.log:L3647 `C4 OUTCOME=SURVIVED attackersRemovedForRecovery=3 workerCasualties=0`** — los sobrevivientes fueron *retirados para recuperación*, no muertos.
- srv.log:L3648 cierre del trace; srv.log:L3650 `[A2N] FIN (C4_PASS (raid)…)`; fin.txt contiene `C4_PASS (raid)` literal.

### 3.10 Baselines de contraste con run Z (solo comparativos, citados de docs forenses previos)

A2_TRYPLAN_ENTER 26,089→**41,663**; SIEGE_LOCAL_SEARCH_PENDING 856→**1,282**; GLOBAL_SEARCH_START 192→**296**; COMPLETE 129→**216**; CANCEL 48→**67**; WAIT_GROUNDED 673→**5**; SIEGE_GLOBAL_SEARCH_PRIORITY 0→**346**. La política de prioridad existe solo en este run y su distribución está concentrada donde la navegación está congelada (§3.6).

---

## §4 INFERENCIAS (marcadas como tales; nunca hechos)

- **I1 (idx=4, desfase de muerte)**: srv detecta salud=0 en t≈6536 mientras el trace lo muestra vivo hasta raidTick 6553–6555 → la detección de muerte parece llegar por lote/ciclo posterior al último tick trazado. Es la explicación más simple del desfase de ~19 ticks; no verificado contra código de registro de bajas (atribución NO MEDIDA, L3571).
- **I2 (cohortes)**: los 4 entrantes tempranos murieron dentro o muy cerca del núcleo en ≤~2,300 ticks tras entrar (idx6 t483→3910; idx2 t553→1597; idx1 t1645→3710; idx5 t1686→3848), con CORE_HIT para idx5/idx6 que apoya combate dentro; los tres únicos sobrevivientes son exactamente el trío congelado (idx3 arrastre, idx7 y idx8 casi/totalmente parados). La relación "entrar rápido = morir rápido / estancarse afuera = sobrevivir" es consistente con estos datos pero no establece causalidad (combate NO MEDIDO).
- **I3 (criterio 3, doble lectura)**: `dentroParedAhora=0` en t=12000 y todos los DENTRO-PARED vivos pertenecen a zombies ya muertos antes de t=4200. Bajo la lectura estricta (vivo dentro de la muralla), ningún candidato existe → el criterio no puede cumplirse con esta evidencia. Una lectura laxa que equipare "dentro" con "entró alguna vez" quedaría refutada por el propio hecho de que ese campo es distinto y está medido (=5). No se decide unilateralmente cuál lectura aplica el contrato: se reportan ambas (ver §8-C3).
- **I4 (freeze de idx=8)**: la alineación temporal entre el inicio del freeze (tickServidor 2585) y la serie de rechazos consecutivos de completion local desde t=3034, más BUDGET con `progreso=false` en todos los intentos posteriores al primero, sugiere que el loop entró en un ciclo de reintentos sin progreso real — consistente con la semántica documentada en NavExecutor.java:L5232 (presupuesto agotado inconcluyente *mientras haya progreso medible*; aquí no lo había). Es inferencia de coherencia, no prueba mecánica del loop.
- **I5 (ventana estricta)**: en la ventana contractual [10800, 12000] por igualdad exacta de posición: idx=8 → 0 cambios (congelado desde 2585); idx=7 → último movimiento ~tick 10201, es decir **antes** de la ventana y estacionario dentro de ella; idx=3 → avance marginal pero real (~+0.9 bloque hasta t≈11716), luego ~285 ticks quieto en su posición final.

---

## §5 HIPÓTESIS (explícitamente NO verificadas)

- **H1**: que la varianza de altura de spawn (Y=122 vs 73/96 entre atacantes) provenga de una mecánica común de colocación del spawner del harness. Ningún artefacto leído lo explica; solo se sabe que ocurre.
- **H2**: que idx=7 y idx=8 comparten causa raíz de congelación (ambos: spawn elevado, avance temprano mínimo o nulo, completions rechazadas bajo presupuesto agotado). Plausible por similitud de firma, pero sin evidencia de ejecución que lo pruebe.
- **H3**: que la concentración de SIEGE_GLOBAL_SEARCH_PRIORITY sobre idx=8 (232/346) sea síntoma de que la política se dispara en respuesta a un estado estancado no resuelto por el propio loop; requiere lectura del flujo completo de la política (no hecha en este encargo).
- **H4**: cualquier afirmación sobre *por qué* los entrantes tempranos murieron (combate, caída, otro agente) — atribución NO MEDIDA (L3571); no se formula hipótesis causal.

---

## §6 Veredicto de modo de stall por zombie (idx=4 / 7 / 8)

- **idx=4 — "spawn-elevated park + descenso tardío y mortal fuera del perímetro".** Parque aéreo estático ~4,500 ticks en Y≈122; descenso asistido WALK/STEP_UP solo en t=5017–5250; después movimiento no-MOVE hasta aterrizar (Y=71.00) hacia raidTick 6553; muerto fuera del perímetro a d=72.51. No es stall por bloqueo de navegación en ventana final: murió demasiado pronto para alcanzar la ventana de criterios. El gap de A2 no incluye a idx=4 como "sobreviviente bloqueado".
- **idx=7 — "stall temprano con deriva mínima; estacionario dentro de la ventana contractual".** Stall casi total desde tick ~30; 39 MOVE_COMMAND en todo el run; desplazamiento neto ínfimo; último cambio medible ~tick 10201 (0.16 bloques); cero daño recibido; 202 solicitudes de búsqueda global nunca convertidas en inicio. Firma: estancamiento con actividad cognitiva (pending/budget) sin progreso espacial.
- **idx=8 — "avance temprano breve + congelación total desde tickServidor 2585".** ~19 bloques de avance real hasta t≈1353, jitter menor, luego 9,415 filas en una posición exacta; BUDGET agotado en los 6 intentos con progreso=nulo desde el segundo; todas las completions locales posteriores a t=3034 rechazadas; máxima ocurrencia de la política de prioridad (232/346); cero daño. Firma: freeze total de posición con churn completo de presupuesto/búsqueda por encima.

---

## §7 Respuesta explícita al tick 12000

Estado exacto de los 8 atacantes en raidTick/tickServidor 12000 (fuentes: L3562, L3573–L3580):

| idx | estado final | posición | salud | entró ever | dentro muro |
|---|---|---|---|---|---|
| 1 | DESAPARECIDO (limpieza t=12000; murió t≈3710) | — | — | sí (t=1645) | sí (t=2802), ya muerto |
| 2 | DESAPARECIDO (muerto t≈1597) | — | — | sí (t=553) | sí (t=900), ya muerto |
| 3 | **VIVO** (L3575) | 614, 77, 580 | 17.76 | sí (t=8310) | no |
| 4 | DESAPARECIDO (limpieza; murió t≈6536 fuera) | — (último: 588,71,532) | 0 | no | no |
| 5 | DESAPARECIDO (muerto t≈3848) | — | — | sí (t=1686) | sí (t=2372), ya muerto |
| 6 | DESAPARECIDO (muerto t≈3910) | — | — | sí (t=483) | sí (t=807), ya muerto |
| 7 | **VIVO** (L3579) | 707, 68, 473 | 17.79 | no | no |
| 8 | **VIVO** (L3580) | 737, 69, 533 | 18.44 | no | no |

**"¿Están todos los sobrevivientes muertos?" — NO.** En t=12000 viven exactamente 3: idx=3, idx=7 y idx=8 (todos fuera de la muralla, `dentroParedAhora=0`). Los tres fueron retirados *vivos* tras el veredicto por recuperación C4 (`attackersRemovedForRecovery=3`, L3598/L3647); los snapshots t≥12300 muestran vivos=0 solo porque esos 3 fueron removidos del campo, no por muerte. La línea del lead "idx=4 vivo Y=122 d=92.80" es un snapshot de FASE A (L2054), no estado final: idx=4 murió a nivel del suelo, fuera del perímetro, hacia t≈6536–6555 (§3.4).

---

## §8 Evaluación contra los criterios A2 (no se declara PASS ni se cierra A2)

Criterios de `docs\autonomous-village\A2-ACCEPTANCE-CRITERIA.md`:

- **C1 — 8 atacantes registrados sin fallos**: CUMPLE (hecho). `spawneados=8/8 fallosSpawn=0` en FASE A (L2044) y FASE B/t=12000 (L3566).
- **C2 — ≥6 de 8 entran al recinto cerrado antes del tick 12000**: NO CUMPLE. `entraronPerimetroEver=5/8` en t=12000 (L3562/L3570) y las cinco entradas ocurrieron en t=483, 553, 1645, 1686 y **8310** — todas antes de 12000. El faltante es de conteo (1), no de timing: la hipótesis de una sexta entrada tardía está falsada por el dato de idx=3@t=8310.
- **C3 — ≥1 atacante vivo dentro del recinto cerrado en t=12000**: SIN EVIDENCIA QUE LO CUMPLA, bajo ambas lecturas razonables (inferencia I3). Medido: `dentroParedAhora=0` (L3562) y los tres sobrevivientes con `dentroParedAhora=false` (L3575/L3579/L3580); los únicos DENTRO-PARED fueron zombies muertos antes de t=4200. Si el contrato exigiera otra definición de "dentro", esa definición no está en los artefactos leídos y no se inventa.
- **C4 — supervivientes sin bloqueo terminal**: primera parte CUMPLE (hecho): ningún estado FAILED en la snapshot final; los tres sobrevivientes figuran PLANNING (L3563–L3565) y la ruta terminal `fallar("replans agotados…")` (NavExecutor.java:L5020) no aparece en eventos del run. Segunda parte — "ningún atacante vivo fuera del recinto sin progreso de navegación medible durante los últimos 1200 ticks" — NO CUMPLE para dos de tres sobrevivientes (I5): idx=8 sin ningún cambio de posición en toda la ventana (congelado desde tickServidor 2585) y idx=7 con su último movimiento (~tick 10201) anterior a la ventana. idx=3 tiene avance marginal pero no nulo dentro de la ventana; el trato de "marginal" vs "cero" es umbral del harness, no del forense (ver §9-4).
- **C5 — C4 preserva los criterios established PASS**: no se observó contradicción entre campos C4 y A2 en este run (L3645–L3647; fin.txt `C4_PASS (raid)` citado literalmente y sin equiparlo con A2. Qué exige exactamente "establecidos" Q4-Q3 del documento no se resuelve aquí.

Regla de veredicto del propio documento ("PASS solo si los cinco; FAIL si alguno incumple"): con C2 y C4-2a incumplidos según mediciones citadas, **los datos de este run apuntan a NO-PASS bajo las reglas del documento**. Este informe no emite el veredicto formal de A2 ni lo cierra: eso corresponde al dueño del harness/contrato (ver §9).

---

## §9 Qué se necesita para cerrar A2 (opciones honestas, numeradas; sin diseño de solución ni asignación de dirección)

1. **Definición contractual de "dentro del recinto cerrado" para C3** y su relación con los campos medidos `entraronPerimetroEver` vs `dentroParedAhora`. Hoy el documento distingue ambos conceptos pero este run solo produce evidencia bajo las definiciones existentes; sin esa decisión escrita, C3 no puede auditarse ni re-auditarse.
2. **Instrumentación de atribución de combate/bajas** (el harness ya reporta `atribucionDeCombate=NO MEDIDA`, L3571). Sin eso no puede afirmarse por qué murió cada entrante temprano; la cohorte (§3.2/I2) queda descripta pero no explicada con evidencia.
3. **Estado final por-atacante para los que no tienen RESULTADO**: idx=1, 2, 4, 5 y 6 solo aparecen en líneas `DESAPARECIO` (limpieza). Falta distinguir muerte de eliminación/vanish/despawn por entidad — crítico para idx=4 (§3.4: trace vivo hasta raidTick 6555 vs salud=0 en t≈6536) y para cualquier reclasificación de "desaparecidos" post-recuperación.
4. **Criterio de tolerancia del harness para C4-2a**: decidir por contrato si "progreso medible" se evalúa por igualdad exacta de posición, umbral de distancia al centro, o transición verificada de ruta entre tick 10800 y 12000. Con igualdad exacta, idx=7 e idx=8 son cero y idx=3 es marginal; ese límite debe ser decisión del owner, no lectura forense.
5. **Documentación de la varianza de altura de spawn** (Y=122 vs 73/96 entre atacantes, H1): ningún artefacto leído explica por qué los atacantes aparecen a distintas alturas; hasta que eso esté instrumentado o documentado, cada run nuevo tendrá una fuente no controlada de stalls de descenso.
6. **Re-ejecución solo después de 1–5** (y solo si el harness owner determine que los datos requeridos no existen en este run): reinterpretar este run para declararlo aprobador exigiría mediciones que hoy no existen; la ruta honesta es cerrar primero las definiciones e instrumentación y luego re-correr.

---

## §10 Registro (formato AGENTS.md)

- **agente**: gap-ab (delegado `agent-1`, raíz de colaboración: `lead`)
- **modelo**: unsloth/Qwen4-35B-A3B-GGUF — confirmado vivo en el momento del análisis vía `llama_status` (ok:true, baseUrl http://127.0.0.1:8888)
- **encargo**: explicar por qué ocurrió el gap A2 en el run post-parche `build\a2n\nav-siege-dropfix-full-20261209ab\` (PhaseA=3000 + PhaseB=12000, RecoveryTicks=1200, raid, build con NavDropGroundingPolicy + NavSiegeSearchPriorityPolicy); resolver el origen del Y=122 y la muerte posterior de idx=4; veredicto de stall-mode por zombie para idx=4/7/8; respuesta explícita al tick 12000 (incluida la pregunta "¿todos los sobrevivientes muertos?"); progresión de snapshots RAID; Veredicto/RESUMEN literales.
- **artefacto**: `docs\autonomous-village\2026-12-10-A2-GAP-RUNAB-FORENSICS.md` (este archivo — única escritura autorizada en esta sesión)
- **fecha**: 2026-12-10, America/Mexico_City
- **restricciones aplicadas**: solo lectura fuera de este archivo; sin escalación de sandbox (deshabilitada); sin declarar PASS ni cerrar A2; sección de opciones sin diseño de soluciones ni asignación de dirección; evidencia ausente declarada explícitamente y nunca rellenada; discrepancias de medición quedan registradas (§0-6, §3.8) en vez de reconciliarse a la fuerza.