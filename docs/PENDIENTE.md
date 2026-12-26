# PENDIENTES CONFIRMADOS — DevilRPG

**Actualizado:** 26-dic-2026 (validación unattended de apertura de mesa)  
**Fuente operativa:** [ESTADO-ACTUAL.md](ESTADO-ACTUAL.md)  
**Evidencia runtime:** [TECHNICAL-AUDIT-2026-12-22-ADDENDUM.md](autonomous-village/TECHNICAL-AUDIT-2026-12-22-ADDENDUM.md)

## Pendientes confirmados

No hay defectos adicionales confirmados en los sistemas ya cerrados. Las correcciones acotadas de refugio/mesa y escudo descritas abajo ya están implementadas; compilación y pruebas focalizadas PASS. La apertura de la mesa temporal ya pasó en cliente real unattended: `ShelterCraftingMenu` + `CraftingScreen`, 46 slots, 40 ticks estables. La cobertura restante es verificar recetas, resultado, shift-click y cierre; no se ha reportado un fallo en esos puntos. No convertir limitaciones de instrumentación ajenas a esta tarea en backlog ni repetir validaciones funcionales que el usuario ya confirmó.

### Correcciones implementadas — refugio y escudo de hombre lobo (24-dic-2026)

- **Refugio SoulShieldVine — PASS en compilación/prueba NBT y repetición aislada:** cooldown fijo de 12,000 ticks por jugador; timestamp de vencimiento serializado en la capability existente. Gate antes de consumir recursos y sin `ShelterSavedData` ni registro global. La repetición más reciente de `compileJava`, `compileTestJava` y las dos pruebas focalizadas terminó `BUILD SUCCESSFUL` en buildDir aislado.
- **Mesa temporal — apertura cliente PASS; matriz de uso parcial NOT_RUN:** `ShelterCraftingMenu` deriva de `CraftingMenu`, reporta tipo propio y valida el bloque temporal; pantalla registrada como `CraftingScreen` vanilla. El 26-dic-2026 el servidor integrado abrió el menú mediante el mismo método compartido con `useWithoutItem`; el cliente confirmó pantalla vanilla y 46 slots durante 40 ticks. No se probaron explícitamente recetas, resultado, shift-click ni cierre. Evidencia en `build/visual-tests/shelter-menu-probe/server-result.txt` y `client-result.txt`, además del plan de correcciones.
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
- **Skills:** handler server-side `SkillPointSpendPayload` para Mana Pool verificado; solo falta el click/transporte real desde cliente.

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
