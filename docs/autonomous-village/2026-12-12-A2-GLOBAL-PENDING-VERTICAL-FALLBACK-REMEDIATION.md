# 2026-12-12 — A2: global search pending bloqueaba movilidad vertical

Estado: **A2/C4 Phase55 canónico OVERALL PASS, verificado contra los artefactos persistidos.** La campaña completó con exit 0; los detalles cronológicos de gates y pruebas intermedias se conservan abajo como historial y no sustituyen el veredicto final. Gate completo `6747a835-2b9f-4bff-88f8-238b7d323c00` falló solo por una aserción obsoleta de NavLeap (esperaba descenso 4); prueba reconciliada a 19 aserciones. Gate focalizado `fc80d61a-ff5f-4b68-91a6-454d46080d52`: PASS en 1m41s (A2 11, C4 32, NavLeap 19 y suites de movilidad verdes). Runtime job `7eb6a09a-c0ad-4d24-95d9-94efcbd33dcc`, RunId `nav-siege-a2-phase55-vertical-safe-rest-20261212-01`, Java21, PhaseA/B 3000/12000, recovery1200, globalSlice32.

## Baseline forense

Campaña retenida: `build/a2n/nav-siege-a2-c4-guard-fish-fix-20261212-01`, seed 12345.

- IDX4 UUID `4e80982d-5457-4ccc-a008-3fdb48583626`: permaneció en `569,119,533`, con misión `661,80,533`. La búsqueda global incremental llegó a más de 11.000 expansiones, seguía pendiente y el slice observado era 8. El constructor de escaleras rechazó sus 27 candidatos porque no tenían soporte físico (`soporte=false`). No se debe permitir construir escalones flotantes.
- IDX8 UUID `b0d2e51f-ba65-43b7-8378-992dd3137b71`: quedó en `737,63,574`, con misión `661,80,533` (17 bloques por encima). El constructor de escalera descendente rechazó correctamente la acción: no era un descenso. La búsqueda global pendiente seguía reteniendo el control.
- El punto común está en `NavExecutor`: el bloque `if (globalSearchPending) return` ocurría antes de los fallbacks acotados de ascenso, descenso y aproximación. La frontera A* se conservaba, pero también impedía que la movilidad local validada tomara el control.

## Corrección implementada

1. En el retorno de A* global pendiente, para `AggressiveZombieEntity`:
   - misión por encima: intentar `intentarAscenso`;
   - misión al menos 3 bloques por debajo: intentar `intentarDescensoHaciaMision`;
   - misión al mismo nivel o por encima: intentar `intentarAvanceHaciaMision`.
   Las acciones reutilizan sus validaciones, cooldowns, límites y contratos de soporte/colisión existentes. Si ninguna toma el control, A* conserva su frontera y se reintenta en el siguiente tick.
2. El launcher `tools/a2n/lanzar-a2n.ps1` elimina cualquier `-Ddevilrpg.nav.globalSlice` heredado y fija explícitamente `32`. La traza previa mostraba `slice=8`, aunque el código actual declara 32 por defecto; el launcher ahora evita heredar el valor antiguo del entorno.
3. El arnés canónico Phase55 (`tools/a2n/A2NavHarness.java`) ahora ejecuta la política A2 aprobada: captura una ventana final de 1.200 ticks, evalúa registro, entradas, supervivientes, estado terminal y progreso. Escribe `a2-verdict.txt` junto a `fin.txt`.
4. La detección de cambio de ruta compara nodos y destino estructuralmente, además de `routeIndex`; no usa identidad de objeto, porque `NavRoute` es inmutable pero no redefine `equals`.
5. El gate C4 canónico reconoce descanso seguro únicamente con goal profesional y `JOB_SITE` instalados, descanso real, dentro del radio auditado, sin asedio y sin monstruos a 22 bloques. El caso se registra como `C4 WORKER SAFE REST`.
6. El thread dump del runtime mostró que el harness canónico todavía ejecutaba `setChunkForced` para 289 chunks dentro de `prepararRaidFixture`, bloqueando el hilo principal en `ServerChunkCache.getChunk`. Se portó desde la copia debug la carga asíncrona: `A2HarnessTicketController.forceEntityTicking`, polling no bloqueante con `hasChunkAt`, timeout de 600 ticks, abort controlado y liberación de tickets al cerrar. El fixture ahora espera `C4 CHUNKS READY`; no debe llamar carga síncrona de chunks.
7. Se portó el seguimiento acumulado de progreso por tick durante la ventana final: distancia recorrida, distancia al centro, ruta estructural/destino/índice, objetivo y estado. La comparación de ruta no depende de identidad de objeto.
8. `RunA2n.java` se corrigió para usar Java 21 (por defecto `/opt/jdk-21`, o `A2N_JAVA_HOME`), Gradle Wrapper 8.8, un worker, heap 1G y `jna-tmp` aislado por RunId. Requiere que `PrepareA2nGameDir.java` haya preparado `eula.txt` y `server.properties`.

## Validación

- `a2nFocusedPolicyTest` anterior a estos cambios: PASS; incluyó A2AcceptancePolicy (11 aserciones), A2C4AcceptancePolicy (32), NavGlobalSearchSlicePolicy (7), NavBuildTransitionPolicy (8) y matriz de terreno (37), entre otras.
- Compilación Java 21 / Gradle Wrapper 8.8 con `--no-daemon --max-workers=1 -Dorg.gradle.jvmargs=-Xmx1G -Dorg.gradle.parallel=false`, `a2nDiagnostics=true` y `a2nPopulationQueryHarness=true`: BUILD SUCCESSFUL (3m25s).
- El intento previo con `-Xmx3G` terminó con exit 137 sin error de compilación reportado; reducir heap y workers resolvió la presión de memoria.
- `a2nFocusedPolicyTest` posterior a los cambios: **PASS**, BUILD SUCCESSFUL (1m27s), exit 0. Incluye retirada 22, amenazas 18, navegación táctica 7, grounding 11, planning tick budget 19, stair retry 10, build transition 10, vertical build 39, global slice 7, C4 acceptance 32, A2 acceptance 11, stair result 12, tunnel plan 31, drop-column, terrain matrix 37 y scenario contract 253 comprobaciones (este último es contrato estático, no evidencia runtime).
- `git diff --check` y `git diff --cached --check`: PASS (exit 0); solo warnings informativos de normalización LF/CRLF de Git, sin whitespace errors.
- **Importante:** los PASS de compilación y `a2nFocusedPolicyTest` anteriores corresponden al código antes de portar la carga asíncrona. La nueva versión canónica aún requiere compilación y pruebas posteriores.
- Se detectó un job independiente `compileJava` activo en AegisDesk después del port, Java21/Gradle8.8, offline, heap3G y cuatro workers. Esta sesión canceló su compilación duplicada de 1G para evitar competencia de memoria. No se atribuye el job a Qwen sin evidencia; esperar su resultado y repetir con `--max-workers=1`/heap1G si falla.
- `javac -d build/a2n tools/a2n/RunA2n.java`: PASS con Java21; `git diff --check` posterior al port: PASS, sin whitespace errors.

## Cierre — A2/C4 Phase55 OVERALL PASS

Runtime canónico `nav-siege-a2-phase55-vertical-safe-rest-20261212-01` (seed `12345`, Phase A/B 3000/12000, recovery 1200, slice32) completado por job `7eb6a09a-c0ad-4d24-95d9-94efcbd33dcc`, Java21, Gradle Wrapper 8.8, exit 0.

- `C4 CHUNKS READY loaded=289/289 entityTickingCenter=true elapsed=1`; liberación final `RELEASED=289/289`. La ruta asíncrona evita el bloqueo síncrono anterior.
- `a2-verdict.txt`: `A2_ACCEPTANCE=PASS`; 8/8 registrados, 6/8 entradas (mínimo contractual), 1 vivo dentro, 4 vivos fuera, 0 sin progreso y 0 `terminalFailedAlive`.
- Se inspeccionaron además las cinco líneas `A2 FINAL_WINDOW_ATTACKER` del `debug.log`: los cuatro supervivientes exteriores sí tuvieron desplazamiento físico acumulado (IDX3 74.71, IDX5 25.81, IDX7 56.23, IDX8 36.06 bloques); todos reportaron `progress=true`, `positionChanged=true`, y ninguno `terminalFailed=true`. El atacante restante (IDX4) estaba dentro y también mostró desplazamiento. El criterio 4 no dependió de un simple cambio de estado del planificador.
- `fin.txt`: `C4_PASS`; 4/4 guardias combatieron, 16/16 adultos sobrevivieron, 12/12 trabajadores vivos/reanudados, 0 bajas/no resueltos, 5 atacantes retirados para recuperación, `jobSite=[11,0,0]`, 0 fallos de instrumentación.
- Resumen final: `A2 FINAL ... navigationAccepted=true c4Accepted=true overallAccepted=true`. IDX4 descendió desde el risco, cruzó perímetro y llegó al núcleo; IDX3/5/7/8 mostraron progreso verificable durante la ventana final. No se relajaron umbrales.
- Las suites focalizadas pasaron: A2 11, C4 32, NavLeap 19, construcción vertical 39, global slice 7, matriz de terreno 37 y contrato de escenarios 253, entre otras. La prueba obsoleta de descenso máximo 4 fue corregida para reflejar la política actual (descenso10, daño10HP, reserva16HP).

No hay gate runtime A2/C4 pendiente para esta campaña. Restan revisión integral del diff local, `git diff --check`, `lint --strict`, actualización de checkpoints y commit/push selectivo de los cambios intencionados en la rama actual.
