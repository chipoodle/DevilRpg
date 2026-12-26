# PENDIENTES CONFIRMADOS — DevilRPG

**Actualizado:** 26-dic-2026 (validación unattended de apertura de mesa)  
**Fuente operativa:** [ESTADO-ACTUAL.md](ESTADO-ACTUAL.md)  
**Evidencia runtime:** [TECHNICAL-AUDIT-2026-12-22-ADDENDUM.md](autonomous-village/TECHNICAL-AUDIT-2026-12-22-ADDENDUM.md)

## Pendientes funcionales confirmados

No hay defectos adicionales confirmados en los sistemas ya cerrados. Las correcciones acotadas de refugio/mesa y escudo ya están implementadas; compilación y pruebas focalizadas PASS. La matriz runtime unattended de la mesa también PASS: apertura, `CraftingScreen` estable, receta vanilla representativa, resultado, shift-click, consumo del ingrediente y cierre iniciado desde cliente. No quedan pendientes funcionales de esta tarea. No convertir limitaciones de instrumentación ajenas a esta tarea en backlog ni repetir validaciones funcionales que el usuario ya confirmó.

## Pendientes administrativos del repositorio

No quedan pendientes administrativos confirmados de la sincronización/limpieza del 26-dic-2026:

- **GitHub Actions:** filtros cambiados a `feature/autonomous-village`; ejecución #20 en `bcb15133` con Java 21 y `./gradlew build`: PASS.
- **Stashes:** ambos históricos fueron auditados y eliminados al confirmar que sus cambios están integrados o reemplazados. `git stash list` vacío.
- **Rama temporal:** `feature/soulshieldvine-temporary-shelter` (`b81c074b`) estaba integrada; referencias local y remota eliminadas. Solo queda `feature/autonomous-village`.
- **Sincronización:** HEAD local y origin coinciden después del push documental final; 0/0 divergencia, sin cambios rastreados pendientes. El build CI PASS del código/workflow se ejecutó sobre `bcb15133`.
- **Entorno local:** se preservaron y restauraron los 143 archivos/rutas no rastreados (AppData/Python, JAR, fuentes extraídas y texturas). Siguen sin incluirse en Git.

La repetición local adicional de `gradle build` se detuvo después de que la misma tarea terminara PASS en GitHub Actions; se clasifica como CANCELADA/REDUNDANTE, no como fallo. Las pruebas focalizadas locales anteriores (compilación y 27 checks del refugio/escudo) habían pasado.

Detalle y evidencia: [GIT-SYNC-MERGE-REPORT-2026-12-26.md](autonomous-village/GIT-SYNC-MERGE-REPORT-2026-12-26.md).

### Correcciones implementadas — refugio y escudo de hombre lobo (24-dic-2026)

- **Refugio SoulShieldVine — PASS en compilación/prueba NBT y repetición aislada:** cooldown fijo de 12,000 ticks por jugador; timestamp de vencimiento serializado en la capability existente. Gate antes de consumir recursos y sin `ShelterSavedData` ni registro global. La repetición más reciente de `compileJava`, `compileTestJava` y las dos pruebas focalizadas terminó `BUILD SUCCESSFUL` en buildDir aislado.
- **Mesa temporal — matriz runtime PASS:** `ShelterCraftingMenu` deriva de `CraftingMenu`, valida el bloque temporal y usa `CraftingScreen` vanilla. En cliente real unattended se verificó apertura, 46 slots/40 ticks, receta `OAK_LOG` → `4 OAK_PLANKS`, transferencia por `QUICK_MOVE`, consumo del ingrediente y cierre vanilla solicitado por cliente. Evidencia en `build/visual-tests/shelter-menu-full-probe/server-result.txt` y `client-result.txt`, además del plan de correcciones.
- **Escudo de hombre lobo — PASS en prueba focalizada:** duración de 160 ticks + puntos; cooldown de 40 ticks desde la activación; permite reactivar antes de que termine la absorción. Coste y condiciones de Rage preservados.
- Evidencia de validación, criterios de aceptación y limitaciones: [PLAN-CORRECCIONES-REFUGIO-Y-ESCUDO-2026-12-24.md](PLAN-CORRECCIONES-REFUGIO-Y-ESCUDO-2026-12-24.md).
- Diseño/evidencia anterior del refugio: [PROPUESTA-REFUGIO-TEMPORAL-DOMO-SOULSHIELDVINE.md](PROPUESTA-REFUGIO-TEMPORAL-DOMO-SOULSHIELDVINE.md).
- No tocar Ice Spear, `SkillsIconHudOverlay`, el administrador general de cooldowns ni otras habilidades. No cambiar los cooldowns compartidos por familia/icono.

### Skills — cierre funcional y límite de evidencia

- La UI de `SkillScreen` tiene validación de cliente real documentada el 1-dic-2026: responsive en varias resoluciones, pestañas, clics de controles y asignación por arrastre, con capturas y métricas (`docs/2026-12-01-SKILLS-SCREEN-RESPONSIVE-SCALING.md`).
- El usuario confirmó posteriormente la compra/asignación de Mana Pool en el juego. Tratar esa funcionalidad como **CERRADA**; no repetir la prueba ni reabrirla sin una regresión reproducible.
- El handler server-side `SkillPointSpendPayload` tiene además PASS automatizado (Mana Pool 0→1; punto 1→0).
- **Límite de evidencia, no pendiente funcional:** el addendum del 22-dic no contiene una traza automatizada correlacionada del clic humano, paquete en tránsito y HUD. No afirmar que esa traza existe; tampoco usar su ausencia para invalidar el cierre funcional confirmado.

## Cerrado con evidencia runtime PASS (22-dic-2026)

- **Blooming Sanctuary:** las cinco capas verticales Y±2 fertilizan y los límites fuera del rango permanecen sin cambios; creativo verificado.
- **Guardias:** subida de nivel y log INFO verificados invocando `addKill` con entrenamiento persistido.
- **Worker Wisp:** nueve slots, cuotas, timestamps y offhand restaurados por NBT.
- **Minions:** restauración de Soul Wolf, Soul Bear, Wisp Health, Wisp Archer y Worker Wisp; owner/UUID/listas e inventario Worker conservados.
- **Plantas:** Mana Berry y Arcane Seed colocables/supervivientes en Overworld, Nether y End.
- **Skills:** handler server-side `SkillPointSpendPayload` para Mana Pool verificado. La UI de cliente tiene pruebas reales previas y el usuario confirmó la compra/asignación en el juego; la traza correlacionada clic→paquete→HUD no está instrumentada, pero no es un pendiente funcional.

## Condición conocida, no backlog

`GuardProgression.addTraining` no tiene caller de gameplay activo después de retirar el antiguo flujo de barracas. La transición de entrenamiento está cubierta por política/API; no reintroducir barracas ni un sistema de entrenamiento de aldeas para fabricar un caller.

## No reabrir como pendientes

- Aldeas autónomas, economía, trabajos, población, estructuras y defensas del mod.
- Guaridas, núcleos, sellos, oleadas y guardianes exclusivos.
- Asedios A2/C4, campañas de zombies contra aldeas y objetivos encadenados.
- HUD/barra de aldea, Diario y progresión obligatoria por asentamientos.

Las referencias en pruebas, logs e informes antiguos son evidencia histórica y no reactivan esos sistemas.

## Reglas

- Trabajar en `feature/autonomous-village`; no crear ramas ni worktrees nuevos.
- No borrar clases/registros/NBT/assets legacy sin auditoría de compatibilidad.
- Proteger mundos originales y conservar laboratorios/evidencias.
- No ejecutar `gradlew clean` sin necesidad justificada.
- No utilizar Qwen en esta continuación; el usuario lo pidió explícitamente.
