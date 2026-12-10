# Forense de trazas — run Z `nav-siege-full-20261209z` (preguntas a–e)

**Fecha:** 2026-12-09 (UTC, timestamps del servidor; anfitrión `America/Mexico_City`, UTC−6).
**Registro de agente/modelo/artefacto:** subagente DeepSeek Harness `trace-forensics` (delegado por `lead`), modelo Qwen4-35B-A3B-GGUF, artefacto analizado: `build/a2n/nav-siege-full-20261209z/`. Método: lectura streaming (`[System.IO.File]::ReadLines`, `Select-String`) del trace retenido y del código fuente; sin ejecuciones de Gradle; sin edición de archivos del run. Agregación intermedia verificada en `%TEMP%\runz-agg.txt` (236 líneas). Separación estricta hechos / inferencias / hipótesis; no se declara PASS sin evidencia de ejecución.

---

## 0. Artefactos, formato y caveat de completitud

### Hechos
- Contenido del directorio `build/a2n/nav-siege-full-20261209z/`: únicamente `nav-trace.log` (37,560,320 B; 122,686 líneas; 41,918 filas de datos; LastWrite 09/12/2026 15:45:53 local), `prepare.txt` (211 B, 15:37:07 local = 21:37:07 UTC), `terrain-dump.txt` (122,027 B) y `game/`. **No existe `ai-health.tsv` ni `fin.txt`** en este run (ni en ningún run del 09-dic; ver §d).
- `prepare.txt`: `runId=nav-siege-full-20261209z`, `gameDirectory=.../build/a2n/nav-siege-full-20261209z/game`, `worldDirectory=.../game/a2n`, `eulaAccepted=true` (argumento explícito del helper).
- Schema del trace: cabecera `a2n-navtrace/1`; columnas CSV `tickServidor,raidTick,idx,uuid,tipo,x,y,z,bbox,objetivo,dist2D,dist3D,movio,estado,cambioEstado,rutaAccion,descenso` más líneas mixtas `EVT <NAME> k=v`. Regex de eventos usado: `^EVT ([A-Z][A-Z0-9_]*)`.
- El trace **termina a mitad de escritura**: última línea truncada (`...pos=606, 77, 58`) en tickServidor 7018 / raidTick 7019. Los ticks ≥7017 deben tratarse como incompletos.
- `game/logs/latest.log` (UTC) termina también sin línea de apagado: última línea `21:45:53.862 RAID PROX idx=3 t=7020`. Estados finales registrados: idx1 `728,65,599 TRAVERSING dist=94.84`; idx7 `707,69,472 PLANNING 76.43`; idx8 `737,69,533 PLANNING 76.30`. Snapshot t=6900: `vivos=4 muertos=4 desaparecidos=0 entraronPerimetroEver=3 dentroParedAhora=0 seguidos=8 fase=B`.
- `game/logs/debug.log` termina en el mismo instante `21:45:53.862`: `[Siege] asaltante #145/#146 ... va por 707,69,472 / 737,69,533 · dentro=false · tunel 3/40 / 7/40`; `#145 pica Block{minecraft:stone} en 707, 69, 473 (le quedan 3 de tunel)` @21:45:53.267; `[Village] PARAR ... corriendo=[VillagerGuardGoal] · nav=sin ruta`. Existe además ruido previo menor (descubrimiento de mods y un `JNA UnsatisfiedLinkError` en debug.log:318 — no interpretable como causa).
- Run z ≈ 21:37:07–21:45:53.86 UTC del 09-dic (~8m47s de trazas útiles; ~7,019 ticks de raidTick en los idx presentes).

### Inferencias
- La terminación abrupta sin shutdown line en ningún log indica **parada externa** (kill/watchdog), no cierre ordenado. Ausencia de `fin.txt` ⇒ **no puede afirmarse PASS ni FAIL formal para run z**; solo forense conductual.

### Hipótesis
- idx2/idx5/idx6 dejaron de emitir filas de trace temprano (1,628 / 3,101 / 2,375 filas vs ~7,019), consistente con `muertos=4` del snapshot, pero la atribución exacta (muerte vs colapso de trazado) requiere evidencia adicional; no se afirma.

---

## a) ¿Por qué IDX1 (`af635c2f-98ca-4cb4-8ab4-7e158f77c7e6`) se estancó ~miles de ticks en la celda de recuperación `728,65,599`?

### Hechos (trace `nav-trace.log`, salvo indicación)
- IDX1 emite **7,019 filas**: estado PLANNING=347, TRAVERSING=6,672, RECOVERING=0; `movio=false`=335 / `movio=true`=6,684.
- Ventana estática más larga del run entero: **7,014 ticks (t=5..7,018)** en ~(728.5, 65.4, 599.5). Box de hover |x−728.5|≤0.3, 64.8≤y≤65.5, |z−599.5|≤0.3 cubre **7,003/7,019 filas desde t=16**; solo 5 filas con y<64.5 (ticks 0–4). Primera fila t=0: `(728.5,64,600.5) PLANNING mov=false`; última fila t=7,018: `(728.4,65.35,599.48) TRAVERSING mov=true`.
- `DROP_TAKEOFF_RECOVERY_WAIT_GROUNDED`: 667 de las 673 del run son IDX1. Primera ocurrencia L9584 (~t≈349–350; la línea CSV contigua marca tick=350 en `CORE_APPROACH_SELECTED`), última L122545 (~t≈7,009–7,010). Firma verbatim (ambos extremos): `velocity=0.000,0.000,0.000 onGround=false feetValid=true support=true fits=true landingAnchor=728, 65, 599 takeoff=728, 65, 599`.
- `DROP_TAKEOFF_ORIGIN_RESOLVED`: 6,723 en todo el run; **IDX1 aporta 6,672** (coincide exactamente con sus filas TRAVERSING). Muestra L80764: `routeIndex=0 routeStart=728, 65, 599 live=728, 65, 599 landing=727, 64, 599 resolved=728, 65, 599`.
- Búsqueda local de asedio de IDX1: solo **3** `SIEGE_LOCAL_SEARCH_PENDING` en todo el run (último ~t≈345, exp=43/900); `NAV_GLOBAL_SEARCH_PENDING`=**0**; `GLOBAL_SEARCH_START`=1 / `COMPLETE`=1 / `CANCEL`=0 / `RESTART`=0.
- Conteos verificativos de eventos inexistentes en todo el run: `DROP_TAKEOFF_GROUNDING_PROBE`=**0**, `DROP_TAKEOFF_GROUNDING_NUDGE`=**0** (grep directo, §e).
- Contraste con otros idx en WAIT_GROUNDED: idx4 L102630 (`velocity=0.010,-0.447,-0.033 ... feetValid=false support=false landingAnchor=NONE takeoff=568, 122, 533`, n=1) e idx5 primera L36620 (misma forma, n=5): velocidad no cero y celda inválida ⇒ **modo de fallo distinto** al de IDX1.

### Inferencias
- El estancamiento de IDX1 **no es hambre de búsqueda**: sus búsquedas (local y global) prácticamente cesaron en t≈345. El deadlock vive íntegramente en la capa de aterrizaje/recuperación: el planner acepta repeatedly una ruta de recuperación que termina en la misma celda de despegue (`landingAnchor=takeoff=live=728,65,599`), re-resuelve el origen 6,672 veces y devuelve el zombie a esperar `onGround=false` con velocidad clavada en (0,0,0) — la física nunca re-groundea y no existe ningún escape (cero eventos de probe/nudge).
- `movio=true` en 6,684 filas es **engañoso**: refleja emisión de comandos/transiciones de estado, no desplazamiento real (7,003 filas dentro del box de hover).
- La firma idx1 (supported+fits+feetValid pero onGround=false y velocidad cero) es exactamente el caso que el parche posterior describe en su javadoc: "a DROP recovery can observe a valid supported feet cell while vanilla onGround remains false" (NavExecutor.java L6257–6261).

### Hipótesis
- Causa de `onGround=false` persistente sobre celda soportada: pinning de `MoveControl.setWantedPosition` sin resolución de colisión, o artefacto de borde de AABB; **no determinable desde el trace** — requeriría física del debug.log o reproducción. No se afirma.

---

## b) Búsquedas locales vacías/rechazadas vs búsquedas globales pendientes; conteos de ciclo de vida

### Hechos
- Censo de eventos clave (todo el run): `A2_TRYPLAN_ENTER` 26,089; `CORE_APPROACH_SELECTED` 20,189; `A2_LOCAL_STAIR_ENTER` 10,056; `GLOBAL_FIRST_EXPANSION_CANDIDATE` 7,998; `SIEGE_LOCAL_SEARCH_PENDING` **856**; `NAV_GLOBAL_SEARCH_PENDING` **514**; `GLOBAL_SEARCH_START` **192**; `GLOBAL_SEARCH_COMPLETE` **129**; `GLOBAL_SEARCH_CANCEL` **48**; `SIEGE_LOCAL_SEARCH_COMPLETE` **104**; `SIEGE_LOCAL_SEARCH_REBASE_REJECTED` **19**; `TERRAIN_CHANGED_REARM` 134; `DROP_TAKEOFF_RECOVERY_WAIT_GROUNDED` 673.
- Búsqueda local por uuid (`PENDING / COMPLETE`): IDX3 305/25, IDX8 290/14, IDX6 60/9, IDX2 40/12, IDX4 25/16, IDX5 86/24, IDX1 3/1, IDX7 47/3. Sumas: 856 / 104 ✓ (reconciliado).
- Forma de `SIEGE_LOCAL_SEARCH_COMPLETE` (104 casos): solo **11** con `accepted=false` — IDX8 ×10 con `hitBudget=true accepted=false expansions=900 reason=presupuesto_global_agotado`, e IDX4 ×1 con `el_frente_alcanzable_se_agoto_dentro_del_radio_48`. Los otros 93: `hitBudget=false accepted=true meta_alcanzada`, bucket EX=0.
- Arco verbatim de IDX8 (SEC-E3): L2576 t=41 `start=755,64,533 reached=true advances=true`; L41948 t≈1,738 / L50724 t≈2,182 / L58793 t≈2,600 `hitBudget=true accepted=true` (destino 736/735,69,533); después **L66652 t≈3,029 hasta L120273 t≈6,796: 10 completes consecutivos** `hitBudget=true accepted=false expansions=900 reason=presupuesto_global_agotado start=737,69,533 objective=727,71,533 destination=-`; último PENDING L122669 t≈7,017 exp=482/900.
- IDX8: estático 5,679 ticks (t=1,340..7,018) en ~(737.4,69.0,533.5); PLANNING=6,791/7,019; RECOVERING=131; `GLOBAL_SEARCH_START`=16, `COMPLETE`=14, `CANCEL`=0, `RESTART`=0.
- Globales por uuid — START: idx1=1, idx2=25, idx3=32, idx4=37, idx5=40, idx6=36, idx7=5, idx8=16 (=192 ✓); COMPLETE: 1/15/26/28/28/13/4/14 (=129 ✓); CANCEL: idx2=4, idx3=5, idx4=7, idx5=11, idx6=21 (=48; **ninguno** para idx1/idx7/idx8); RESTART: idx2×5, idx4×2 (=7).
- `NAV_GLOBAL_SEARCH_PENDING` por uuid: **idx4 n=280 (t=1..6,345, exp máx 7,982/8,000, valores distintos=275)**; **idx7 n=216 (t=187..4,487, exp máx 6,776/8,000, distintos=216)** — expansiones crecen casi monótonamente hacia el tope; idx3 n=7 (máx exp 20); idx6 n=6 (5); idx5 n=3; idx2 n=2; **idx1 e idx8: cero**.
- Cadena de cancelación (callers verbatim): tick=1 → `caller=com.chipoodle.devilrpg.entity.nav.NavExecutor#setObjective:4170 reason=owner_cancelled` (L137, L148); mid-run → `caller=...NavExecutor#cancelSiegeLocalSearch:1381 reason=owner_cancelled` (p. ej. L29039 t=1,155 y L29361 t=1,166, IDX6 785d72be, con `exp/frontier/pops` adjuntos).
- `SIEGE_LOCAL_SEARCH_REBASE_REJECTED` muestra re-bases fallidas cuando el anchor se mueve: L1258 t=15 (idx2, `anchor=661, 73, 628 current=661, 72, 628 objective=661, 72, 626 route=len=2`); L28755 t=1,146 (idx6, `anchor=660, 71, 487 current=658, 71, 486 ... route=len=7`).
- Muestras de completados globales rápidos: L1116 (idx4) `exp=2 frontier=7 found=true reason=encontrado routeNodes=1`; L1257 (idx2) `exp=8 frontier=13`.

### Inferencias
- **Correlación observable**: cada cambio de objetivo cancela búsquedas globales retenidas (`setObjective:4170`) y la cancelación del search local (`cancelSiegeLocalSearch:1381`) arrastra cancels globales `owner_cancelled`; tras cada cancel, el siguiente intento re-encola local (`SIEGE_LOCAL_SEARCH_PENDING`) — de ahí las 856 pendings locales frente a solo 192 inicios globales. El ciclo dominante del run es: re-plan → pending local → agotar/expirar → rebase rejected o complete → nuevo objetivo → cancel en cascada.
- **Por qué IDX8 agotaba nodos locales repetidamente**: su bucle t≈3,029–6,796 consume los 900 slots de expansión local sin producir destino aceptable (`destination=-`, `presupuesto_global_agotado`) mientras espera cerca del muro (737,69,533), con la búsqueda global casi siempre resolviendo rápido (16 starts/14 completes). El cuello es el search local incremental frente a un objetivo inalcanzable dentro del radio/expansiones, no la frontera global. La afirmación "accepted=false con 0 nodos expandidos" del enunciado **no aparece**: las 10 ocurrencias tienen `expansions=900`.
- idx4/idx7 concentran los pendings globales cerca del tope (7,982 y 6,776 de 8,000) con expansión monotónica creciente: searches re-encolados que progresan hasta agotar presupuesto y luego se cancelan/expiran — no un stall en valor fijo (no hay rachas ≥8 con el mismo valor).

### Hipótesis
- Semántica del label `presupuesto_global_agotado` dentro de `SIEGE_LOCAL_SEARCH_COMPLETE`: sugiere que el search local hereda contexto de una frontera global agotada aguas arriba; la confirmación exige leer `planSiegeLocalIncremental`. No se afirma.

---

## c) `GLOBAL_SEARCH_RESTART`: verificación de los 7 eventos

### Hechos
- Existen exactamente **7** `GLOBAL_SEARCH_RESTART`, todos en etapas iniciales del run: L540, L592, L612, L664, L682, L748, L816.
- Todos con `reason=search_parameters_changed`, `terrainChanged=true`, `startChanged=false objectiveChanged=false levelChanged=false` y límites viejos == nuevos: idx2 (5×: start=661,73,628 goal=661,72,626, límites 48/6/900) e idx4 (2×: start=566,122,533 goal=597,71,533, límites 112/3/8000).
- Contexto: `TERRAIN_CHANGED_REARM`=134 en todo el run; ningún RESTART ocurre después de t≈816.

### Veredicto
**La afirmación (c) queda verificada íntegramente**: los 7 restarts son temprano, todos `reason=search_parameters_changed` y todos `terrainChanged=true`.

### Hipótesis
- Múltiples `terrainChanged=true` consecutivos en los primeros ~200 ticks sugiere edición de terreno activa durante el arranque (generación de chunks completándose / zombies del asedio rompiendo bloques cerca del spawn). No verificado; no se afirma.

---

## d) Comportamiento melee/IA — evaluación con evidencia sustituta

### Hechos
- **`ai-health.tsv` no existe** en run z ni en ningún run del 09-dic; solo aparece en runs del 08-dic (`nav-climb-extended-20261208u`, `nav-siege-liveness-20261208k/-m/-n`). El formato (18/20 columnas) se referencia únicamente desde docs L207–232 y el doc de liveness; **no se fabrica contenido TSV**.
- El trace de run z **no contiene ningún evento de ataque/golpe/daño** (censo completo §b). Eventos adyacentes a combate: `ATTACKER_RECOVERY_HEAL` 56 (idx6=51, idx5=5), `RETREAT_STARTED` 3 (idx6=2, idx5=1), `RETREAT_CANDIDATES_EVALUATED` 20, `DROP_REJECTED` 7.
- Distribución estado/movio de los idx vivos al final: IDX7 PLANNING 6,520/7,019 con movio=false 6,452; IDX8 PLANNING 6,791/7,019 con false 6,728; RECOVERING: idx7=226, idx8=131.
- latest.log/debug.log finales (t≈6,900–7,020): idx3 `dist=73.15 bracketRadial=(no-prueba-cruce-de-muro)`; IDX7/IDX8 terminan en ~(707,69,472)/(737,69,533) a ~76 del núcleo, `dentro=false`, con tunelería activa (`tunel 3/40` y `7/40`; #145 picando `Block{minecraft:stone}` en 707,69,473 @21:45:53.267). También `[Village] PARAR ... corriendo=[VillagerGuardGoal] · nav=sin ruta`.
- Contexto solo de código (no ejercitado por artefactos del run z): `AdvanceUnderFirePolicy.java` define `COMBAT_LEASE_SQR`, `WORLD_PURSUIT_LEASH_SQR` y `shouldPursue(siegeContext,targetDistanceSqr)` L84–92; `NavExecutor` tiene `meleeHoldDiagnostico`. Los harnesses de `tools/a2n/` no emiten métricas de melee.

### Inferencias
- **Ningún zombie alcanzó rango melee en run z**: todos los idx supervivientes terminan PLANNING a ~73–95 unidades del núcleo, minando túneles en vez de atacar; la actividad "combativa" observable se limita a recuperación tras daño (`ATTACKER_RECOVERY_HEAL`, sobre todo idx6 con 51) y retiros.
- El balance melee/IA **no puede evaluarse** desde run z: el artefacto de salud de IA (ai-health.tsv) no existe para este run; cualquier afirmación sobre agresividad, hold distance o DPS sería sin evidencia.

### Hipótesis
- La ausencia de ai-health.tsv en todos los runs del 09-dic puede deberse a que el harness se movió entre 08-dic y 09-dic o a la interrupción abrupta; no verificable con lo retenido. No se afirma.

---

## e) Los dos fixes de HEAD (`e846b017`) y si run z los precede

### Hechos
- **HEAD = `e846b017`** "fix(nav): recover DROP grounding and prioritize siege search", commit **2026-12-09 23:09:06 UTC** (17:09:06 −0600). Stat: `NavDropGroundingPolicy.java` +22, `NavExecutor.java` +107, `NavSiegeSearchPriorityPolicy.java` +13, `NavPlannerStateTest.java` +28.
- **Fix 1 — recuperación grounded**: `aplicarNudgeFisicoAterrizajeDrop(long now, BlockPos start, boolean grounded, boolean feetValid, boolean supported, boolean fits)` en NavExecutor.java L6263–6322, llamado incondicionalmente desde el loop de recuperación (L6142–6143). Constantes en `NavDropGroundingPolicy`: `PROBE_DISTANCE=0.40`, `MAX_VERTICAL_SPEED=0.01`, `NUDGE_VELOCITY=-0.08`, `STABLE_TICKS_REQUIRED=20`. `shouldNudge` = !grounded && feetValid && supported && fits && !inFluid && downwardCollision && verticalVelocityStable && stableTicks≥20. Emite `DROP_TAKEOFF_GROUNDING_PROBE` (L6293) y aplica impulso + emite `DROP_TAKEOFF_GROUNDING_NUDGE` con `reason=stable_supported_cell_without_on_ground` (L6308–6321). Javadoc L6257–6261 describe exactamente el caso idx1 (§a).
- **Fix 2 — prioridad de búsqueda global en asedio**: `NavSiegeSearchPriorityPolicy.shouldAdvanceGlobalBeforeLocal(siegeAttacker, strategicSearchPending)` cableado en NavExecutor.java L5131–5145; emite `SIEGE_GLOBAL_SEARCH_PRIORITY` (L5135) y avanza "the retained strategic frontier before retrying the local 900-expansion search" (comentario L5143).
- **Timing**: el trace/run z termina **21:45:53.86 UTC**, ~84 minutos **antes** del commit de e846b017 (23:09:06 UTC) ⇒ **run z precede con certeza a ambos fixes**.
- Corroboración interna del trace (conteos verificativos): `SIEGE_GLOBAL_SEARCH_PRIORITY`=0, `DROP_TAKEOFF_GROUNDING_PROBE`=0, `DROP_TAKEOFF_GROUNDING_NUDGE`=0. Además el formato de `DROP_TAKEOFF_RECOVERY_WAIT_GROUNDED` en run z carece de los campos que HEAD emite (`inWaterOrBubble`, `inLava`, `noGravity`, `ungroundedTicks`, `blockBelow`; NavExecutor.java L6153–6156) — el schema del evento es anterior al commit.
- Commit intermedio: `cddca972` "fix(nav): preserve resumable A* searches and validate siege runtime", **21:36:41 UTC** — solo ~30 s antes de que `prepare.txt` marque 21:37:07 UTC. El directorio `game/` del run no contiene jars con timestamp consultable (listing vacío).

### Inferencias
- Los dos síntomas documentados en este informe (bucle grounded sin escape en idx1, agotamiento local repetido sin prioridad global en idx8) son **exactamente los casos que e846b017 aborda**; el contraste aportado por `lead` (runs post-parche `nav-siege-dropfix-diag-20261209aa` y `nav-siege-dropfix-full-20261209ab`: DROP_TAKEOFF_RECOVERY_WAIT 673→5/2, SIEGE_GLOBAL_SEARCH_PRIORITY 0→346/93, GROUNDING_PROBE activo, idx=3 de la campaña avanzó 74.75→66.81 sin congelarse) es coherente con esta lectura y cierra el círculo causal — esa comparación es dato del lead, no verificado por este forense.
- Run z se ejecutó sobre un build **sin** ninguno de los dos fixes; su valor actual es documentar la **causa raíz pre-parche**.

### Hipótesis (no afirmada)
- Que el build usado por run Z incluyó `cddca972` (commit 30 s antes del arranque): plausible pero **no verificable** desde los artefactos retenidos — no hay jar con timestamp en `game/`. Se marca como abierto.

---

## Resumen de caveats y límites
1. Sin `fin.txt`: run z sin veredicto PASS/FAIL formal; todo lo anterior es forense conductual sobre trace truncado a mitad de línea (ticks ≥7017 incompletos).
2. Sin `ai-health.tsv` en 09-dic: ninguna métrica melee inventada; §d usa solo trazas, logs y código.
3. Atribución de idx2/idx5/idx6 que dejaron de emitir filas temprano (§0) es inferencia no confirmada.
4. Timing de `cddca972` respecto al build usado: abierto (§e).
5. Comparación post-parche citada del lead (runs aa/ab), no verificada aquí.
