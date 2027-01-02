# HANDOFF — 2027-01-02: Companion probe FAIL en etapa recruit

## Punto de retomada

Rama: `feature/guard-companion-phases` (HEAD `62d6ce58`, sincronizado con origin).
Cambio sin commitear: `CompanionRuntimeProbe.java` — fix tentativo para el FAIL de recruit.

## Qué pasó

### Asentamiento inicial (starter settlement) — PASS
El fix asíncrono (`00225c25`) funcionó. El probe del asentamiento inicial ya no cuelga el
servidor dedicado. Evidencia: `build/tmp/starter-probe-run-water2-summary.log` → PASS.

### Companion probe — FAIL en etapa recruit
Última ejecución: `compasync2` (21:21, 01-ene-2027).
Reporte: `build/companion-lab/report-compasync2/companion-runtime-probe-report.txt`
Log: `build/tmp/companion-probe-compasync2.log`

**Error:** `recruit: guard entity not loaded after confirm`

**Causa raíz hipótesis:** `confirmRecruitment` se llamaba en el mismo tick (tick 1) en que
se spuunea el guard. El entity no está aún registrado en el lookup del mundo cuando
`findGuard` lo busca en el tick 3+. El UUID del guard existe en el registro de compañeros
(`CompanionRegistry`) pero la entidad física no es localizable vía `level.getEntity(uuid)`.

**Fix tentativo (sin commitear, sin probar):**
En `CompanionRuntimeProbe.java`, método `recruit()`:
- Se mueve `confirmRecruitment` del tick 1 al tick 3, dando 2 ticks de margen para que
  la entidad sea trackeada por el `ChunkMap`.
- Se agrega línea de evidencia con el UUID y el tick de spawn.

**Estado:** el fix está en el working tree pero NO fue compilado ni probado.

## Siguientes pasos exactos (retomar aquí)

1. **Compilar** para verificar que el fix no rompe nada:
   ```
   ./gradlew compileJava
   ```
   Esperado: BUILD SUCCESSFUL.

2. **Ejecutar el companion probe** con un tag nuevo (el runner rechaza reusar GameDirs existentes):
   ```
   python build/tmp/run_companion_probe.py compasync3 424242
   ```
   - GameDir: `build/companion-lab/server-compasync3`
   - Log: `build/tmp/companion-probe-compasync3.log`
   - Reporte: `build/companion-lab/report-compasync3/companion-runtime-probe-report.txt`
   - Monitorear hasta ver `RESULT PASS` o `RESULT FAIL`.

3. **Si PASS:** continuar con las etapas siguientes del probe (travel, death, etc.) y
   actualizar `docs/ESTADO-ACTUAL.md` y `docs/PENDIENTE.md`.

4. **Si FAIL con el mismo error:** la hipótesis de timing es incorrecta. Investigar:
   - ¿`GuardService.recruit()` está haciendo algo que impide que la entidad sea trackeada?
   - ¿El `ChunkMap` del `ServerLevel` donde se spawnne el guard tiene el chunk cargado?
   - ¿`findGuard` está iterando los `ServerLevel` correctos?
   - Agregar logging adicional en `spawnMarkedGuard` y `findGuard` para depurar.

5. **Si FAIL con error diferente:** diagnosticar según el mensaje y corregir.

6. **Commit y push** una vez que el probe pase:
   ```
   git add src/main/java/com/chipoodle/devilrpg/guard/companion/CompanionRuntimeProbe.java
   git commit -m "fix(companion): delay confirmRecruitment para dar tiempo de tracking al guard"
   git push
   ```

## Recordatorios operativos (AGENTS.md)

- Identidad de commit: `Chipoodle <ccsh23@gmail.com>`, pasada explícitamente.
- Prohibido: `clean`, reset destructivo, force-push, borrar `build/`, `run/` o `logs/` completos.
- Los probes usan GameDirs desechables; al terminar, matar solo el árbol de procesos del run.
- Stagear rutas exactas, revisar diff/estado antes de cada commit y push sin force tras validar.
- No usar el mundo del usuario; siempre GameDirs desechables bajo `build/`.
