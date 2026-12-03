# VALIDACIÓN RUNTIME FINAL — RECUPERACIÓN ACUÁTICA COMPARTIDA

**Base:** `ed4bf2036193602058adbc1bf1dd17a23139a037` · **Resultado global:** PARTIAL/BLOCKED en consumidores de asedio y guardia.

## 1. Resultados por escenario

| Escenario | Resultado | Evidencia |
|---|---|---|
| Zombi normal en agua → tierra (individual) | **PASS** (fase anterior) | 400 ticks, `inWater=false`, dist 7,01, persecución reanudada |
| A. Zombi de asedio real | **BLOCKED** | aldea real generada (`center=0,-60,0`); al intentar crear el atacante de la oleada, `ServerLevel.addFreshEntity` devolvió `false`, `level.getEntity(uuid)=null` aun con chunk cargado; `VillageManager.iniciarAsedioParaArnes` rechazó el UUID. No se pudo establecer un atacante real de asedio. |
| B. Guardia real Brain | **BLOCKED / NOT RUN** | la aldea real generó guardias: `uuid=c09014ca-e2ed-42a6-ae6b-d7a3fa585aac`, `brain=true`, `goalGuard=true`, `WALK_TARGET` presente. Tras moverlo al agua, el probe no produjo telemetría de salida antes de detenerse; no hay evidencia de recuperación, por lo que NO se declara PASS. |
| C. Dos episodios consecutivos | **INVALID FIXTURE** | episodio 1: tras 300–400 ticks el controlador seguía `active=false`, `attempts=0`, el zombi nadaba sin quedar atascado (no se ejercitó la recuperación); episodio 2 terminó con el zombi todavía en agua, `nav=IDLE`. La geometría no forzó dos recuperaciones reales. |
| D. Sin orilla alcanzable | **PASS (espera controlada)** | 600 ticks en cuenca de agua sin orilla: intentos 1→2→3, `nextAttemptAt=1567`, posición estable `300.5,~102.5,0.5`, `nav=IDLE`, `objetivo=null`, sin impulsos ni movimiento permanente; presupuesto acotado a 4. No se alcanzó `exhausted` dentro de la ventana, pero no hay bucle infinito ni secuestro de movimiento. |

## 2. Detalle de la instrumentación
- `WaterFinalProbe` (cliente real, mundo desechable) registró por tick: UUID, tipo, posición, `inWater`, `nav`, objetivo, target, estado de asedio y snapshot del `WaterEscapeController` (tracking, active, exhausted, attempts, attemptedShores, dwell, stuck, shore, etc.).
- La aldea de prueba se generó con `VillageManager.preGenerate` + mantenimiento real; los guardias fundadores proceden del generador real.
- No se modificó el mundo original ni la producción para esta fase.

## 3. Interpretación
- La recuperación compartida **sí se ejercitó** en la fase anterior en un zombi normal y en el escenario sin orilla actual (intentos/presupuesto y liberación de objetivo).
- **No está demostrada** la integración runtime de asedio ni de guardia; los fixtures no permitieron crear/observar el consumidor real. Se marcan BLOCKED, no PASS.
- El escenario de dos episodios no es válido porque no se produjo el primer episodio de recuperación real; se marca INVALID FIXTURE.

## 4. Pruebas automatizadas (sin cambios de producción)
- `WATER_ESCAPE_CONTROLLER_TEST`: PASS (103 aserciones).
- `NAV_RECOVERY_CONTROLLER_TEST`: PASS (10).
- `NAV_WAYPOINT_CELL_POLICY_TEST`: PASS (14).
- `GUARD_WATER_ESCAPE_POLICY_TEST`: PASS (7).
- `policyTest`, `compileJava`, `compileTestJava`: PASS.
- `lint aldea --strict`: PASS.
- `git diff --check`: PASS.

## 5. Rendimiento
- Ejecución normal de esta fase: MSPT medio **3,46 ms**, máximo **9 ms**, **0 ticks >50 ms**.
- Referencia migración: 4,17 ms medio / 5 ms máximo / 0 >50 ms. Sin regresión.

## 6. Limitaciones / próximos pasos
1. Crear el atacante de asedio mediante el mecanismo real de oleada (no `addFreshEntity` manual) o cargar una aldea con asedio ya activo; el fallo actual es del fixture (`add=false`, UUID no resoluble), no del controlador.
2. Validar guardia con un fixture que mantenga el Brain activo y capture telemetría durante ≥400 ticks; la aldea real ya contiene guardias válidos.
3. Construir un fixture de dos episodios que fuerce atasco real (orilla inaccesible temporal + salida posterior) en lugar de una piscina donde el zombi nada libremente.
4. No se requiere cambio de producción con la evidencia actual: no se reprodujo un defecto del controlador.
