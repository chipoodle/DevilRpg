# VALIDACIÓN RUNTIME FINAL — RECUPERACIÓN ACUÁTICA COMPARTIDA (CIERRE)

**Base inicial:** `7aaf435102030e50b6be3197a51f92cef4542747`
**Resultado:** PASS en asedio real, guardia Brain y dos episodios; se corrigió un defecto real de orilla sumergida.

## 1. Defecto reproducido y corregido

En la trampa acuática, el `EscapeWaterController` seleccionó como orilla una celda **sumergida**:
`shore=BlockPos{x=0, y=101, z=0}` (agua) con `attempts=1`, `active=true`; el zombi no salía del agua.
Causa: `EscapeWaterGoal` pasaba `validLanding = feet -> true`, por lo que el fondo sólido bajo agua era aceptado
como rellano seco.

**Corrección mínima:** el adaptador pasa `NavWaypointCellPolicy.isStandable(level, feet)` (sin colisión, sin fluido
en pies/cabeza, con soporte). Se añadió la sobrecarga de mundo a la política pura y una aserción de regresión
(“orilla sumergida con soporte sólido no es rellano seco”).

## 2. Fixtures y resultados runtime

### A. Asedio real — PASS
- Aldea **real** generada con `VillageManager.preGenerate` + mantenimiento; centro `0,-60,0`.
- Asedio iniciado con `VillageManager.start(level, player, 0, center)`, no con variables manuales.
- Se esperó la **oleada real** (90 s de gracia): atacante `75a78761-4fa7-45e1-9b63-6d1f232f6ccb`,
  `worldSiegeIndex=0`, `perteneceAAsedioActual=true`.
- El atacante real fue conducido a una trampa acuática; el controlador se activó (`active=true`, `attempts=1`,
  orilla seca `38,-60,-2`), salió del agua (`agua=false`) y conservó `index=0`, pertenencia (`true`) y
  `bajoAtaque=true`; la misión quedó con objetivo `(-2,-60,0)` y navegación reanudada.

### B. Guardia real con Brain — PASS
- Guardia fundador real generado por la aldea: `0280e43b-79b7-4d2e-b7c0-04bb1497247c`.
- `brain=true`, `VillagerGuardGoal=true`, `WALK_TARGET` presente antes del escenario.
- Trampa acuática: controlador compartido activado (`active=true`, `attempts=1`, orilla seca `39,-58,-1`);
  salió del agua; `brain=true`, goal de guardia presente y sin conflicto de movimiento.

### C. Dos episodios consecutivos — PASS
- Trampa sin salida hasta que el controlador demuestra atasco; después se abre un rellano seco alcanzable.
- Episodio 1: `active=true`, `attempts=1`, orilla seca; salida; snapshot final `tracking=false`, `attempts=0`,
  `attemptedShores=[]`, `shore=null` (estado limpio).
- Episodio 2: nuevo `active=true`, `attempts=1`, orilla distinta; salida; snapshot final limpio.
- Sin herencia de contadores, orillas, presupuesto ni objetivo táctico.

### D. Sin orilla alcanzable — PASS (espera controlada)
- Cuenca sin salida: intentos 1→2→3, `nextAttemptAt`, posición estable, `nav=IDLE`, `objetivo=null`,
  sin impulsos permanentes ni bucle infinito; presupuesto acotado a 4.

## 3. Pruebas automatizadas
- `WATER_ESCAPE_CONTROLLER_TEST`: PASS (103 aserciones).
- `NAV_RECOVERY_CONTROLLER_TEST`: PASS (10).
- `NAV_WAYPOINT_CELL_POLICY_TEST`: PASS (**15**, incluye orilla sumergida).
- `GUARD_WATER_ESCAPE_POLICY_TEST`: PASS (7).
- `policyTest`, `compileJava`, `compileTestJava`: PASS.
- `lint aldea --strict`: PASS.
- `git diff --check`: PASS.

## 4. Rendimiento
- Sin orilla: **3,46 ms** medio, **9 ms** máximo, **0 >50 ms**.
- Asedio real: 27,41 ms medio, 127 ms máximo, 9 >50 ms (incluye generación de aldea/oleada y construcción del fixture, no recuperación).
- Dos episodios: 11,90 ms medio, 290 ms máximo, 3 >50 ms (construcción de trampas).
- Guardia: 32,33 ms medio, 997 ms máximo, 18 >50 ms (generación de aldea). Sin picos de planificación atribuibles al controlador.

## 5. Producción
- `EscapeWaterGoal`: callback de aterrizaje seco.
- `NavWaypointCellPolicy`: sobrecarga `isStandable(BlockGetter, BlockPos)`.
- `NavWaypointCellPolicyTest`: aserción de orilla sumergida.
- Sin cambios en presupuestos, tiempos, prioridades, combate, asedio, guardias, Brain, minions ni balance.

## 6. Conclusión
La recuperación acuática compartida queda **validada en runtime** con sus tres consumidores reales (asedio real,
guardia Brain y zombi normal) y con dos episodios consecutivos limpios. El único defecto encontrado fue la
aceptación de una orilla sumergida, corregido y cubierto por prueba.

## 7. Repetición de validación (Docker encendido, 03-dic-2026)

Se repitieron los tres fixtures con el SHA `f626b62d8845e525301e548da481ef0237fd0515`:
- **Asedio real:** PASS. Oleada real `d75e154b-5f89-487b-99b0-590f6c1b400d`, index0/pertenece=true; controlador `active=true`, `attempts=1`, orilla seca; salida; `bajoAtaque=true`, objetivo de misión conservado. `RESULT DONE tint=1825`; 18,13 ms medio / 94 ms máximo / 2 >50 ms.
- **Guardia real Brain:** PASS. Guardia `b07ca403-5d6b-446b-9052-eb3adfdd1368`, Brain/goal/memoria válidos; controlador `active=true`, `attempts=1`, orilla seca; salida; Brain/goal conservados. `RESULT DONE tick=27`; 44,61 ms medio / 903 ms máximo / 24 >50 ms (generación de aldea).
- **Dos episodios:** PASS. Ep1 activo/attempts1 → salida → estado limpio; Ep2 activo/attempts1 → salida → estado limpio. `RESULT DONE tick=81`; 8,87 ms medio / 116 ms máximo / 2 >50 ms.
- Sin cambios de producción en la repetición; ventanas cerradas al terminar.