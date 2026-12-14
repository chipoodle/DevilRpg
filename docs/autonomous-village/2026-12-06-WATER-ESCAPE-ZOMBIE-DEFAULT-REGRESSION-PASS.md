# 2026-12-06 — Regresión del controlador compartido y contrato del zombie

## Resultado

**PASS — WATER_ESCAPE_CONTROLLER_TEST, 145 assertions.**

Ejecución directa con Java 21 sobre las clases compiladas y las dependencias NeoForge/Minecraft del laboratorio:

`WATER_ESCAPE_CONTROLLER_TEST: OK (145 assertions)`

## Invariante del zombie verificado en código

`AggressiveZombieEntity.EscapeWaterGoal.tickController()` invoca:

`controller.tick(level, zombie, strategicTarget(), -1, 0, validLanding, this::requestShore)`

Esta sobrecarga conserva el rango vertical histórico del zombie (`-1..0`) y delega en la variante que usa `drySupportConfirmTicks=1`. El debounce de 20 ticks queda reservado para el camino de guardias que lo solicita explícitamente.

## Cobertura de la prueba

- Conserva el selector de orilla histórico del zombie y rechaza el rango vertical ampliado exclusivo de guardias.
- Comprueba pausa/reanudación, cooldown, presupuesto y orillas intentadas.
- Comprueba que salir del agua en el aire no reinicia el episodio.
- Comprueba que el soporte seco real reinicia el episodio con la configuración por defecto de un tick.
- Comprueba que el siguiente ingreso abre un episodio independiente.
- Mantiene los casos de debounce de 20 ticks para el propietario que lo solicita.

## Campaña runtime del zombie — 2026-12-06

**PASS — entidad real `AggressiveZombieEntity`, 312 ticks de juego.**

Se ejecutó `gradle -I build/water-escape-lab/guard-water-zombie-default-20261206a-init.gradle runServer` con Java 21, Minecraft 1.21.1 y NeoForge 21.1.249. El GameDir fue aislado en:

`build/water-escape-lab/guard-water-zombie-default-20261206a/game`

El probe creó un `AggressiveZombieEntity` real dentro de una cuenca de agua con orilla seca y observó el `EscapeWaterGoal` de producción sin escribir sus campos internos.

Evidencia final de `summary.json`:

- `verdict=PASS`
- `ticks=312`
- `trackingStartedAt=2`
- `shoreObserved=true`
- `activeObserved=true`
- `exitedWater=true`
- `dryResetObserved=true` (evento `DRY_RESET` en tick 312)
- El episodio terminó con presupuesto reiniciado (`attempts=0`); el registro previo muestra dos intentos durante el episodio.

La traza confirma que la primera salida temporal del agua no destruyó el episodio: el controlador conservó su estado y el zombie reintentó hasta alcanzar soporte seco real. El Goal seleccionó orilla, activó escape y terminó en suelo seco.

## Regresión de políticas enfocada — 2026-12-06

**PASS — 26 assertions.**

- `GUARD_MARCH_POLICY_TEST: OK (16 assertions)`
- `GUARD_WATER_ESCAPE_POLICY_TEST: OK (10 assertions)`
- `BUILD SUCCESSFUL`

También se completó `compileJava` durante la campaña runtime. Una ejecución separada de la suite amplia `policyTest` se detuvo tras seis minutos sin resultado; no se contabiliza como PASS. Las dos pruebas relevantes se ejecutaron después de forma enfocada y ambas pasaron.

## Conclusión

La evidencia ya no se limita al contrato estático del controlador: **el zombie agresivo real sale físicamente del agua y el episodio se rearma al confirmar suelo seco**. No fue necesario modificar `AggressiveZombieEntity`, el controlador compartido ni la cadencia predeterminada del zombie. La prueba se ejecutó en un mundo de laboratorio aislado; no se abrió ni modificó `/workspace/run/world`.
