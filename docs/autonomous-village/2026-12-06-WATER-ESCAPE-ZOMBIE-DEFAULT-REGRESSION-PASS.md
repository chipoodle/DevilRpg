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

## Límite de la evidencia

Esta es una regresión del controlador real y una verificación del contrato de llamada de `AggressiveZombieEntity`; **no** es una campaña runtime de una entidad zombie dentro de Minecraft. No se modificó `AggressiveZombieEntity` ni se cambió su cadencia. La campaña runtime del zombie queda como validación separada si se requiere evidencia de navegación física de la entidad.
