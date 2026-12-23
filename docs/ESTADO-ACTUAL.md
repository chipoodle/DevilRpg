# DevilRPG — Estado actual y continuidad

**Actualizado:** 22-dic-2026  
**Repositorio:** chipoodle/DevilRpg  
**Rama única de trabajo:** feature/autonomous-village  
**HEAD al iniciar esta continuación:** 48031593  
**Sincronización al iniciar:** local y origin idénticos; árbol limpio.

> Fuente operativa de diseño y estado. La auditoría técnica base está en [TECHNICAL-AUDIT-2026-12-21.md](autonomous-village/TECHNICAL-AUDIT-2026-12-21.md) y la evidencia nueva de runtime en [TECHNICAL-AUDIT-2026-12-22-ADDENDUM.md](autonomous-village/TECHNICAL-AUDIT-2026-12-22-ADDENDUM.md). Los informes antiguos de aldeas/asedios/A2/C4 son historia, no backlog.

## 1. Diseño vigente

DevilRPG es un RPG de supervivencia y exploración de mundo abierto. La dificultad global escala por distancia al spawn y tiempo.

### Retirados definitivamente del juego activo
- Aldeas autónomas del mod, economía, población, trabajos y administración.
- Guaridas, núcleos, sellos y guardianes exclusivos.
- Asedios, oleadas, campañas A2/C4 y objetivos encadenados.
- HUD/Diario asociados a aldeas y progresión obligatoria por asentamientos.

Las aldeas vanilla de Minecraft permanecen intactas.

### Sistemas conservados
- Guardias independientes: espadachines y arqueros, identidad, equipo, combate y progresión.
- Skills existentes, IDs, árbol, validación server-side, sincronización y UI.
- Minions: Soul Wolf, Soul Bear, Wisps y variantes.
- Ritual inicial, círculo de invocación y piedra de lore.
- Amenazas globales por distancia al spawn y tiempo.
- Mana Berry, Arcane Seed, Flora's Vigor y Blooming Sanctuary.
- Worker Wisps: recolección, agricultura, tala, minería y combate según contrato.

### Refugio temporal del domo — implementación autorizada

Se aprobó ampliar la habilidad existente `SoulShieldVine` con un segundo pasivo que añada cama segura, mesa de crafteo e iluminación vegetal temporal. La implementación se realizará aislada en `feature/soulshieldvine-temporary-shelter`; solo se integrará a `feature/autonomous-village` si supera compilación, pruebas automatizadas y revisión funcional. El domo y su pasivo de radio ya existen y deben conservarse. Diseño, hallazgos de código, riesgos dimensionales y criterios de aceptación: [PROPUESTA-REFUGIO-TEMPORAL-DOMO-SOULSHIELDVINE.md](PROPUESTA-REFUGIO-TEMPORAL-DOMO-SOULSHIELDVINE.md).

## 2. Resultado de auditoría y continuación (22-dic-2026)

### Validación previa
- **Build y suites server-side:** PASS. Java 21, Gradle Wrapper 8.8; `compileJava`, `compileTestJava`, `policyTest` y `skillCapabilityTest`; 443 assertions de integración de skills.

### Nuevas pruebas runtime en servidor dedicado
Ejecución en GameDir desechable `build/blooming-vertical-lab-20261219/server-game`; Minecraft 1.21.1 / NeoForge 21.1.249; Java 21.

- **Blooming Sanctuary vertical:** PASS. Las cinco capas Y±2 aumentaron cultivos; fuera de los límites vertical y horizontal no hubo crecimiento. Creativo: Mana Berry/Arcane Seed sin maná ni semillas; dos santuarios persistieron. Evidencia `blooming-vertical-result.txt`.
- **Guardias:** PASS. `GuardProgression.addKill` cruzó de nivel 1 a 2 con 12000 ticks de entrenamiento persistido y emitió el log INFO real. No se simuló una baja natural de combate. `addTraining` no tiene caller de gameplay activo.
- **Worker Wisp:** PASS. NBT restauró los nueve slots, tres cuotas, tres timestamps y la vista de mano secundaria.
- **Minions:** PASS. Restauración NBT de Soul Wolf, Soul Bear, Wisp Health, Wisp Archer y Worker Wisp; UUID, propietario, listas y el inventario Worker conservados.
- **Skills:** PASS para handler server-side. `SkillPointSpendPayload.handle` aceptó Mana Pool 0→1, consumiendo un punto. Click real de UI y transporte de red desde un cliente humano siguen BLOCKED por falta de cliente gráfico.
- **Plantas:** PASS. Mana Berry y Arcane Seed colocables y supervivientes en Overworld, Nether y End. No equivale a repetir allí todas las pruebas de crecimiento/drops.

El detalle de cada prueba, comandos, jobs y archivos está en el [addendum de runtime](autonomous-village/TECHNICAL-AUDIT-2026-12-22-ADDENDUM.md).

## 3. Pendientes y límites de evidencia

**No hay defectos de producción confirmados ni tareas de código abiertas en este corte.**

### Skills — funcionalidad cerrada

- La UI de `SkillScreen` tiene pruebas de cliente real documentadas el 1-dic-2026: responsive en varias resoluciones, pestañas, clics de controles y asignación por arrastre. Evidencia: `docs/2026-12-01-SKILLS-SCREEN-RESPONSIVE-SCALING.md`.
- El usuario confirmó posteriormente la compra/asignación de Mana Pool dentro del juego. Esa funcionalidad queda **CERRADA** y no debe repetirse ni reabrirse sin una regresión reproducible.
- El handler `SkillPointSpendPayload` también tiene PASS automatizado server-side (Mana Pool 0→1; punto 1→0).
- La auditoría del 22-dic no aporta una traza automatizada que correlacione un clic humano con el paquete en tránsito y el HUD. Es una limitación de instrumentación/documentación, **no un pendiente funcional** ni evidencia de fallo.

La ausencia de caller de gameplay de `GuardProgression.addTraining` es una condición de diseño heredada del retiro del antiguo flujo de barracas, no un defecto ni una autorización para reintroducir ese sistema.

No se confirmó ningún defecto de producción que justifique cambiar código o balance. No reabrir sistemas retirados ni validaciones funcionales cerradas.

## 4. Reglas de trabajo

- Trabajar directamente en `feature/autonomous-village`; no crear ramas ni worktrees nuevos.
- No borrar registros, clases, IDs, NBT ni assets legacy sin auditar compatibilidad de mundos.
- Preservar mundos originales, laboratorios y logs; usar GameDirs desechables.
- No ejecutar `gradlew clean` sin razón técnica.
- Clasificar cada prueba PASS/FAIL/NOT_RUN/BLOCKED con evidencia.
- Qwen no se utilizó en esta continuación; el usuario pidió explícitamente no utilizarlo.

## 5. Jerarquía documental

- Fuente operativa: este archivo.
- Auditoría base: [TECHNICAL-AUDIT-2026-12-21.md](autonomous-village/TECHNICAL-AUDIT-2026-12-21.md).
- Evidencia runtime nueva: [TECHNICAL-AUDIT-2026-12-22-ADDENDUM.md](autonomous-village/TECHNICAL-AUDIT-2026-12-22-ADDENDUM.md).
- Continuidad: [CONTINUAR.md](CONTINUAR.md) y [NEXT-SESSION.md](autonomous-village/NEXT-SESSION.md).
- Índice de pendientes: [PENDIENTE.md](PENDIENTE.md).
- Diseño histórico: roadmap e informes fechados; no gobiernan el backlog vigente.
