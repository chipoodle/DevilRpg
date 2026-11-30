# WATER ESCAPE — CORRECCIÓN DEL CICLO DE VIDA DEL GOAL (30-nov-2026)

## Estado

**IMPLEMENTADO EN GITHUB — PENDIENTE DE VALIDACIÓN HARNESS.**

- Rama: `feature/autonomous-village`
- Base inspeccionada: `4ab2d43b44de41b7a5eaf6d6b6a4cf2e4d17fe4e`
- HEAD de implementación: `00450e3a42bf3d017260486673f3fe1c3f101ba0`
- Repositorio: `chipoodle/DevilRpg`
- No se ejecutaron Gradle, tests, lint ni Minecraft runtime desde ChatGPT.

## Evidencia de origen

RUN `waterescape-n5-ticketretention-20261129-14f6c2be` demostró que los tickets mantenían los chunks en ENTITY_TICKING y que el Goal/controlador recibían ticks. El Goal terminó por `VillagerGuardGoal.stuckTicks >= STUCK_LIMIT (200)`, no por `WaterEscapeController.stuckTicks`. El ciclo `stop()` + `start()` llamaba `cancel()` y borraba el episodio, presupuesto, cooldown y orillas intentadas. El aldeano murió ahogado antes del tercer intento programado; el reporte no demuestra que preservar el episodio hubiera evitado esa muerte.

## Cambios publicados

1. `WaterEscapeController.pause()` suspende la navegación de escape y descarta el destino activo, pero conserva el episodio, presupuesto consumido, cooldown, orillas intentadas, estado de agotamiento y tiempo de permanencia en agua.
2. `VillagerGuardGoal.start()`, `stop()` y las ramas de prioridad (combate, equipamiento, marcha y recuperación de terreno) usan pausa en vez de reiniciar el episodio.
3. `canContinueToUse()` mantiene el Goal activo cuando el aldeano sigue en agua y el episodio sigue pendiente, antes de aplicar el límite general de atasco y el turno de descanso. La protección termina al salir del agua, agotar el presupuesto o dejar de ser un guardia adulto activo/no durmiente.
4. La autoridad de movimiento no cambia: el escape sigue delegando en `VillageManager.caminarHacia` / Brain WALK_TARGET. La recuperación de terreno no comparte control con el escape.
5. Se expuso y probó la política de retención del Goal para los casos: sin episodio, sin agua, episodio pendiente en agua y presupuesto agotado.

No se cambiaron radios, cooldowns, presupuesto máximo, selección/validación de orillas, física, reglas de protección ni criterios A2/C4.

## Validación requerida

Harness debe sincronizar de forma segura y probar exactamente `00450e3a42bf3d017260486673f3fe1c3f101ba0`.

### Gate estático

- `compileJava`
- `compileTestJava`
- `test`
- `policyTest`
- lint estricto
- `git diff --check`

Registrar comandos, exit codes y SHA. No marcar PASS por pruebas añadidas que no se ejecutaron.

### Runtime focalizado

Usar mundo NUEVO desechable, sin tocar mundos originales ni RUN 5. Preparar una piscina somera físicamente sostenible: el guardia permanece en agua (para mantener el episodio) pero con la cabeza fuera del agua; el radio de agua debe impedir encontrar una orilla válida dentro del radio de búsqueda. No manipular salud, posición, Brain, WALK_TARGET, presupuesto ni contadores.

Capturar:
- ticks reales de entidad, Goal y controlador;
- intentos 1–4 y sus tiempos/cooldowns;
- presupuesto y orillas intentadas antes/después de una interrupción real del Goal;
- evidencia de que `start/stop` o una prioridad temporal no reinicia el presupuesto;
- ausencia de solicitudes de navegación de Water Escape durante combate/equipamiento/marcha/GuardTerrainRecovery;
- que el Goal no se corta en `stuckTicks=200` mientras el episodio está pendiente;
- agotamiento en el cuarto intento y ausencia de quinto intento tras reinicio temporal;
- salida real del agua y nuevo episodio limpio al volver a entrar;
- supervivencia física del aldeano y motivo de cualquier muerte.

La muerte del RUN 5 no debe reproducirse mediante un fixture que obligue a ahogarse. Si no se puede crear un fixture válido, informar BLOCKED y no simular resultados. El escenario no prueba que la corrección por sí sola resuelva el problema general de ahogamiento.

### Restricciones

- Harness no modifica producción ni tests versionados, no crea commits ni hace push.
- No tocar mundos originales ni artefactos históricos.
- No usar teleport, setHealth, edición de Brain/WALK_TARGET, edición de contadores ni tickets persistentes en mundo original.
- No debilitar validación de orillas, protección, soporte, colisiones, A2 o C4.
- EULA: aplica la autorización permanente ya registrada para servidores desechables de laboratorio DevilRpg; no volver a solicitar aceptación para RUN_ID equivalente.

## Resultado ChatGPT

- Código revisado en GitHub: sí.
- Cambios publicados: sí, HEAD `00450e3a42bf3d017260486673f3fe1c3f101ba0`.
- Compilación/tests/lint: NOT RUN.
- Runtime: NOT RUN.
- A2/C4: no modificados.
- Próximo responsable: Harness valida este SHA y entrega reporte con evidencia.
