# 2026-12-09 — Runtime diagnóstico A2 posterior a A* reanudable

## Identificación de ejecución

- Run ID: `nav-siege-postpatch-diag-20261209y`.
- Entorno: Minecraft 1.21.1 / NeoForge 21.1.249, Java 21, Gradle Wrapper 8.8.
- Tipo: servidor dedicado real, no cliente Quick Play.
- GameDir aislado: `build/a2n/nav-siege-postpatch-diag-20261209y/game`.
- Comando: `gradle --no-daemon --console=plain --stacktrace runServer -Pa2nGameDirectory=... -Pa2nMode=raid -Pa2nPhaseA=3000 -Pa2nPhaseB=3600 -Pa2nRecoveryTicks=1200 -Pa2nRunId=nav-siege-postpatch-diag-20261209y -Pa2nTraceNav=true -Pa2nTraceGlobalSearch=true -Pa2nDiagnostics=true -Pa2nPopulationQueryHarness=true -Pa2nMaintenanceHook=true`.
- Proceso Gradle: exitCode=0, no timeout, duración 509.183 s. El servidor terminó su ciclo y el harness emitió `FIN (C4_PASS (raid)...)`.

## Integridad de fixture

- Villa generada con el `VillageGenerator` y mantenimiento de producción.
- Chunks forzados: 289; centro 661,71,533.
- Muralla: 496 columnas / 992 celdas; 992 presentes, `wallOk=true`, supportMissing=0, damagedColumns=0.
- Población: 16 aldeanos, 4 guardias, 12 profesionales; 4/4 guard goals, 4/4 equipados, 12/12 profession goals.
- Atacantes: 8/8 spawn correctos, cero fallos de spawn.

## Resultado A2 — diagnóstico corto, NO aceptación final

El harness ejecutó fase A hasta tick 3000 y fase B hasta tick 3600. El contrato de aceptación A2 de 12.000 ticks no se ha ejecutado todavía en esta rama.

- Fase A (t=3000): 8/8 spawneados, 4 vivos, 4 muertos, 0 desaparecidos; 4/8 entraron al perímetro; 1 dentro de la pared en ese instante.
- Fase B (t=3600): 8/8 spawneados, 4 vivos, 4 muertos, 0 desaparecidos; 4/8 entraron al perímetro; 0 dentro de la pared en ese instante.
- IDX6 cruzó la pared (t=881) y murió después (t=1651).
- IDX2 cruzó la pared (t=932) y murió después (t=1708).
- IDX1 cruzó la pared (t=2214) y murió después (t=2875).
- IDX5 cruzó la pared (t=2407) y murió después (t=3369).
- IDX3, IDX4, IDX7 e IDX8 no habían cruzado al llegar al tick 3600. No hubo evidencia de conquista/destrucción de campana en el log de esta ejecución.
- Diagnóstico corto: **4/8 entradas**; no pasa como campaña completa. No extrapolar este resultado como fallo de la aceptación de 12.000 ticks, que aún no se ejecuta.

## Hallazgo principal de navegación

La corrección sí eliminó prácticamente el churn de reinicios globales observado en la traza previa:

| Métrica | Traza anterior | Este run, hasta t≈3600 |
|---|---:|---:|
| `GLOBAL_SEARCH_RESTART` | 144 | 7 |
| `GLOBAL_SEARCH_START` | — | 184 |
| `GLOBAL_SEARCH_COMPLETE` | — | 115 |
| `SIEGE_LOCAL_SEARCH_PENDING` | — | 491 |
| `SIEGE_LOCAL_SEARCH_COMPLETE` | — | 97 |
| Eventos BREAK | — | 3.465 |
| Eventos BUILD | — | 41 |
| Eventos DROP | — | 1.339 |

La traza creció a 73.878 líneas / 23.191.552 bytes. Los anclajes se mantuvieron estables; los siete reinicios no equivalen a los 144 de la ejecución anterior. Sin embargo, al tick 3600 algunos atacantes seguían dentro de búsquedas incrementales válidas y todavía no habían recibido ruta final:
- IDX4: global search pending en tick 3581, 5.812/8.000 expansiones, frontera 1.444.
- IDX7: global search pending en tick 3578, 5.907/8.000 expansiones, frontera 735.
- IDX8: siege-local pending en tick 3576, 699/900 expansiones.
- IDX3: siege-local pending en tick 3598, 221/900 expansiones.
Estos son estados de búsqueda pendiente, no evidencia de reinicio. El siguiente gate debe comprobar si las búsquedas terminan y los cuatro atacantes restantes completan la aproximación en la campaña de 12.000 ticks. No aumentar presupuestos a ciegas.

## Resultado C4 — PASS

Después del asedio, el harness retiró cuatro atacantes para recuperación y ejecutó 1.200 ticks:
- Guardias que combatieron: 4/4.
- Trabajadores esperados: 12; vivos: 12; reanudados: 12.
- Bajas de trabajadores: 0; no resueltos: 0.
- Aldeanos vivos: 16.
- Job sites: 11 asignaciones, 0 huérfanas, 0 propietarios duplicados.
- `C4 OUTCOME=SURVIVED`.
- Veredicto final del harness: `FIN (C4_PASS (raid) ...)`.

## Limitaciones del entorno

- JNA/OSHI no pudo cargar la biblioteca nativa porque el volumen temporal no permite mapear la librería compartida; Netty tampoco pudo ejecutar epoll y cayó al canal por defecto. Son warnings del entorno. Minecraft inició, completó el run y el proceso terminó exitCode 0.
- Este es un servidor dedicado; no prueba el flujo de cliente Quick Play, GUI ni UI de skills.
- El run es diagnóstico de 3.600 ticks más 1.200 de recuperación C4, no la aceptación A2 completa de 12.000 ticks.

## Próximo paso

Preparar un GameDir desechable nuevo y ejecutar la aceptación A2 de 12.000 ticks con la misma instrumentación. Comparar si IDX3/4/7/8 terminan las búsquedas pendientes, si 8/8 cruzan la muralla y si se conquista la campana. C4 PASS de este run queda como regresión positiva, pero debe repetirse después de cualquier cambio de código posterior.
