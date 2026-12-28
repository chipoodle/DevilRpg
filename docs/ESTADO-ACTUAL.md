# DevilRPG — Estado actual y continuidad

**Actualizado:** 27-dic-2026 (hora local; CI #35 ejecutado 27-dic UTC; runtime distante validado en esta continuación)  
**Repositorio:** chipoodle/DevilRpg  
**Rama observada al documentar:** feature/autonomous-village  
**Baseline documental de diseño (27-dic-2026):** HEAD `580aca6e996743c657fdd9ff41ec58ec5eece6ab`. **Fase 0 de asentamientos (27-dic-2026):** auditoría estática sobre HEAD `7da691f3f500bd57db77bc0202b3cc2d36e2e758` en `feature/autonomous-village`; fetch/status/compare confirmaron rama sincronizada. El gate `gradle --no-daemon compileJava compileTestJava policyTest` se autorizó y ejecutó en AegisDesk Linux con Java 21/Gradle Wrapper 8.8, pero agotó 600 s en `:createMinecraftArtifacts`/`decompile` (Vineflower); no alcanzó compilación ni pruebas. No se ejecutó runtime de guardias ni se modificó gameplay. Fase 0 está BLOCKED hasta diagnosticar Neoform. Antes de cualquier tarea futura, repetir fetch/status/compare. Auditoría anterior: [GIT-SYNC-MERGE-REPORT-2026-12-26.md](autonomous-village/GIT-SYNC-MERGE-REPORT-2026-12-26.md).  
**Estado de implementación y validación:** la opción global obsoleta `threatMaxExtraDifficulty` y su accessor ya no existen; `SpawnScaleProfile.maxThreatExtraDifficulty` es propietario por perfil y Zombie/Vex conservan +80%. La mesa temporal conserva su matriz runtime unattended PASS (46 slots/40 ticks, receta, QUICK_MOVE y cierre). La persistencia del refugio pasó en dos procesos (`SOULSHIELDVINE_SHELTER_RUNTIME PASS checks=11`); después se confirmó sueño real mediante interacción vanilla con un `ServerPlayer` conectado de noche (`SHELTER_BED_SLEEP_CLIENT_RUNTIME PASS checks=8`). La aceptación TCP de dificultad pasó `TCP_MULTIPLAYER_DIFFICULTY_RUNTIME PASS checks=10` y validó su snapshot one-shot. La prueba separada `DISTANT_NATURAL_AI_RUNTIME PASS checks=22` cerró la brecha de ticking natural: dos jugadores TCP en regiones a ~3,060–3,080 bloques del spawn, Zombie y Vex junto a cada jugador, 120 ticks naturales por entidad, objetivos correctos, cuatro chunks entity-ticking y atributos esperados por perfil; no se usaron tickets forzados ni llamadas manuales a `aiStep`. Reporte: `build/distant-natural-ai-run-2/reports/distant-natural-ai-report.txt`. Detalles: [validación dedicada base](autonomous-village/DEDICATED-SERVER-RUNTIME-VALIDATION-2026-12-26.md), [aceptación runtime 27-dic](autonomous-village/RUNTIME-ACCEPTANCE-2026-12-27.md) y [política unattended](autonomous-village/TESTING-UNATTENDED-RUNTIME.md).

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

### Diseño aprobado: asentamientos militares y guardia compañero — NO IMPLEMENTADO

El usuario aprobó el concepto general el 27-dic-2026: asentamientos pequeños exclusivamente militares, con empalizadas irregulares de troncos y generación muy dispersa; sus guardias permanecen defendiendo puestos hasta que un jugador recluta a uno, que pasa a seguirlo como compañero. Cada jugador tendrá como máximo un compañero. El jugador podrá equiparlo y desarrollarlo mediante atributos Fuerza/Destreza/Inteligencia y una especialización de Guerrero, Arquero o Mago con un árbol menor que el del jugador. Los soldados deben tener variación inicial aleatoria pequeña y persistente.

**Estado técnico actual:** solo existe el sistema independiente de guardias ya descrito más adelante (roles históricos espadachín/arquero y API `GuardService.recruit`); todavía no existen los nuevos asentamientos, el modo compañero, ownership, seguimiento, interfaz, equipo administrado, especializaciones ni árbol del guardia. La Fase 0 está BLOCKED: revisión estática PASS y documentada, sin cambios de código/recursos; el baseline Gradle autorizado agotó 600 s en `createMinecraftArtifacts`/Vineflower antes de compilar. Faltan desbloquear Neoform y cerrar la caracterización. La resurrección de un guardia caído en un asentamiento mediante ritual está en evaluación y no debe implementarse hasta que el usuario la confirme. Fuentes: [diseño](autonomous-village/GUARD-SETTLEMENTS-AND-COMPANION-DESIGN.md), [informe Fase 0](autonomous-village/GUARD-SETTLEMENTS-PHASE-0-AUDIT-2026-12-27.md) y [bitácora](autonomous-village/GUARD-SETTLEMENTS-AND-COMPANION-IMPLEMENTATION-LOG.md).

### Refugio temporal del domo — implementación integrada; matriz runtime de mesa validada

El refugio ya está integrado en `feature/autonomous-village`; no se debe duplicar la habilidad ni volver a plantear su integración desde una rama anterior. Las correcciones aprobadas el 24-dic-2026 están implementadas: cooldown persistente de 12,000 ticks por jugador, mesa temporal con `CraftingMenu`/`CraftingScreen` vanilla y escudo de hombre lobo con duración 160 ticks + puntos y cooldown de 40 ticks. La repetición aislada más reciente de `compileJava`, `compileTestJava`, `shelterCombatPolicyTest` (10 checks) y `shelterPlacementPolicyTest` (17 checks) terminó `BUILD SUCCESSFUL` en 3m 50s. El 24-dic local / 25-dic UTC AegisDesk arrancó Minecraft 1.21.1/NeoForge 21.1.249 con Java 21, LWJGL 3.3.3+5 y OpenGL llvmpipe; el mundo desechable `VisualWorld` llegó a `worldReady=true`, `integratedServerStarted=true` y `playerJoinedGame=true`. La mesa temporal pasó la matriz runtime unattended del 26-dic-2026: `ShelterCraftingMenu` + `CraftingScreen`, 46 slots estables 40 ticks; receta vanilla `OAK_LOG` → `4 OAK_PLANKS`; `QUICK_MOVE` transfirió el resultado y consumió el ingrediente; cierre iniciado desde cliente con el paquete vanilla confirmado por servidor. La sesión terminó normalmente (`exitCode=0`), sin entrada sintética ni captura visual. Evidencia y criterios: [PLAN-CORRECCIONES-REFUGIO-Y-ESCUDO-2026-12-24.md](PLAN-CORRECCIONES-REFUGIO-Y-ESCUDO-2026-12-24.md). Diseño/evidencia histórica: [PROPUESTA-REFUGIO-TEMPORAL-DOMO-SOULSHIELDVINE.md](PROPUESTA-REFUGIO-TEMPORAL-DOMO-SOULSHIELDVINE.md).

**Límites obligatorios:** no tocar Ice Spear, `SkillsIconHudOverlay`, el administrador general de cooldowns ni otras habilidades. Mantener los cooldowns compartidos por familia/icono. El cooldown del refugio no se cancela al romperlo, cambiar de dimensión, desconectarse o reiniciar; no crear `ShelterSavedData` ni un registro global de refugios.

## 2. Resultado de auditoría y continuación (22-dic-2026)

### Validación previa
- **Build y suites server-side:** PASS. Java 21, Gradle Wrapper 8.8; `compileJava`, `compileTestJava`, `policyTest` y `skillCapabilityTest`; 443 assertions de integración de skills.

### Nuevas pruebas runtime en servidor dedicado
Ejecución en GameDir desechable `build/blooming-vertical-lab-20261219/server-game`; Minecraft 1.21.1 / NeoForge 21.1.249; Java 21.

- **Blooming Sanctuary vertical:** PASS. Las cinco capas Y±2 aumentaron cultivos; fuera de los límites vertical y horizontal no hubo crecimiento. Creativo: Mana Berry/Arcane Seed sin maná ni semillas; dos santuarios persistieron. Evidencia `blooming-vertical-result.txt`.
- **Guardias:** PASS. `GuardProgression.addKill` cruzó de nivel 1 a 2 con 12000 ticks de entrenamiento persistido y emitió el log INFO real. No se simuló una baja natural de combate. `addTraining` no tiene caller de gameplay activo.
- **Worker Wisp:** PASS. NBT restauró los nueve slots, tres cuotas, tres timestamps y la vista de mano secundaria.
- **Minions:** PASS. Restauración NBT de Soul Wolf, Soul Bear, Wisp Health, Wisp Archer y Worker Wisp; UUID, propietario, listas y el inventario Worker conservados.
- **Skills:** PASS para handler server-side. `SkillPointSpendPayload.handle` aceptó Mana Pool 0→1 y consumió un punto. La UI de `SkillScreen` tiene pruebas de cliente real documentadas y el usuario confirmó posteriormente la compra/asignación de Mana Pool dentro del juego. No hay pendiente funcional abierto; únicamente falta una traza técnica correlacionada clic→paquete→HUD, que es una limitación de instrumentación.
- **Plantas:** PASS. Mana Berry y Arcane Seed colocables y supervivientes en Overworld, Nether y End. No equivale a repetir allí todas las pruebas de crecimiento/drops.

El detalle de cada prueba, comandos, jobs y archivos está en el [addendum de runtime](autonomous-village/TECHNICAL-AUDIT-2026-12-22-ADDENDUM.md).

## 3. Pendientes y límites de evidencia

No hay defectos adicionales confirmados en los sistemas ya cerrados. La compilación, las 137 pruebas de política y Checkstyle estricto pasan. La mesa tiene matriz runtime unattended PASS; el refugio conserva mesa/cama/muebles/luces y sus BlockEntities tras guardar y reabrir en otra JVM, y la expiración posterior no genera drops. El sueño de la cama temporal quedó validado con un `ServerPlayer` real en estado vanilla de noche (`PASS checks=8`); la limitación previa correspondía al FakePlayer headless y ya no deja una brecha de evidencia.

### Skills — funcionalidad cerrada

- La UI de `SkillScreen` tiene pruebas de cliente real documentadas el 1-dic-2026: responsive en varias resoluciones, pestañas, clics de controles y asignación por arrastre. Evidencia: `docs/2026-12-01-SKILLS-SCREEN-RESPONSIVE-SCALING.md`.
- El usuario confirmó posteriormente la compra/asignación de Mana Pool dentro del juego. Esa funcionalidad queda **CERRADA** y no debe repetirse ni reabrirse sin una regresión reproducible.
- El handler `SkillPointSpendPayload` también tiene PASS automatizado server-side (Mana Pool 0→1; punto 1→0).
- La auditoría del 22-dic no aporta una traza automatizada que correlacione un clic humano con el paquete en tránsito y el HUD. Es una limitación de instrumentación/documentación, **no un pendiente funcional** ni evidencia de fallo.

La ausencia de caller de gameplay de `GuardProgression.addTraining` es una condición de diseño heredada del retiro del antiguo flujo de barracas, no un defecto ni una autorización para reintroducir ese sistema.

No se confirmó ningún defecto de producción que justifique cambiar código o balance. No reabrir sistemas retirados ni validaciones funcionales cerradas.

### Diseño aprobado y decisiones abiertas

- **Asentamientos militares y guardia compañero:** diseño general aprobado el 27-dic-2026; implementación no iniciada. No confundir el diseño con funcionalidad presente. La hoja de ruta y sus criterios están en `autonomous-village/GUARD-SETTLEMENTS-AND-COMPANION-DESIGN.md`; la bitácora registra fases, commits y pruebas en `autonomous-village/GUARD-SETTLEMENTS-AND-COMPANION-IMPLEMENTATION-LOG.md`.
- **Reclutamiento:** `GuardService.recruit(Villager, role)` sigue siendo una API, no una interacción jugable. La nueva interacción/reclutamiento forma parte del diseño aprobado, pero aún no existe en runtime.
- **Resurrección del compañero:** permanece en evaluación; no implementar hasta confirmar los detalles con el usuario.
- **Dificultad:** la distancia de escalado de Aggressive Zombie/Vex usa directamente `ServerLevel.getSharedSpawnPos`. Cada `SpawnScaleProfile` define `threatFullHours` y `maxThreatExtraDifficulty`; el máximo global fue retirado. Zombie/Vex conservan +80%; Cultivator y guardias usan el perfil Zombie.
- **Evidencia multiplayer y ticking natural:** el fixture server-side con FakePlayers sigue PASS. La aceptación TCP de dificultad (10 checks) validó la referencia compartida y perfiles mediante snapshot one-shot. El escenario separado `distant-natural-ai` cerró la brecha de ticking: dos clientes reales en regiones opuestas a ~3,060–3,080 bloques del spawn, dos entidades de producción por región, chunks entity-ticking mantenidos naturalmente por cada jugador, 120 ticks por Zombie y Vex, objetivos y atributos esperados (`DISTANT_NATURAL_AI_RUNTIME PASS checks=22`).
- **Refugio:** mesa temporal con matriz unattended PASS. Persistencia de muebles/luces y BlockEntities tras save, cierre de JVM y reapertura del mismo GameDir: `SOULSHIELDVINE_SHELTER_RUNTIME PASS checks=11`, incluyendo UUID/metadata y expiración sin drops. El sueño real también está cerrado: `ServerPlayer` conectado, noche vanilla, interacción `SUCCESS`, `sleeping=true` y las dos mitades ocupadas (`SHELTER_BED_SLEEP_CLIENT_RUNTIME PASS checks=8`).

El Vex ya usa la clase Java `AggressiveVexEntity`; su ID de registro persistido `frost_vex` se mantiene deliberadamente por compatibilidad. No migrar IDs guardados sin plan explícito.

## Análisis estático Java (27-dic-2026)

Se añadió Checkstyle 14.5.0 con el plugin integrado de Gradle. La tarea `./gradlew lint` analiza `src/main/java` y `src/test/java` con configuración estricta explícita: `ignoreFailures = false`, `maxWarnings = 0` y `maxErrors = 0`. El baseline inicial produjo 242 advertencias en `main` y 19 en `test` (261 en total), que fueron remediadas; posteriormente se retiraron seis imports sin uso que aparecieron durante la reparación de compilación. `gradle lint --dry-run` confirma que la tarea solo invoca Checkstyle y no activa la compilación de Minecraft. Las tareas usan un classpath vacío porque las reglas activas inspeccionan código fuente/AST y no necesitan resolver tipos de Minecraft. Los source sets auxiliares (`foodTest`, `villageTest`, `skillTest`, `poiTest`) mantienen Checkstyle informativo y no bloquean `build`, pues no forman parte del alcance estricto. Se generan reportes HTML/XML en `build/reports/checkstyle/`. GitHub Actions ejecuta `lint`, luego `build`, y conserva los reportes como artefacto. Checkstyle es una herramienta de desarrollo: no está en `implementation`/`runtimeOnly` ni se empaqueta en el JAR.

**Validación CI #27 (`10f5c155`): PASS completo.** Checkstyle estricto, compilación Java, tareas de política e integración, `check` y `build` terminaron correctamente (`BUILD SUCCESSFUL in 1m 41s`). CI #28 (`16c77177`) pasó con `--warning-mode all` y aisló dos deprecaciones de la tarea estándar `test`, que no descubre pruebas JUnit porque las suites reales se implementan con `JavaExec`. Se deshabilitó solo el worker vacío, manteniendo las dependencias de todas las suites.

**Validación CI #29 (`e9884b74`): PASS completo y sin las deprecaciones de Gradle 9.** Checkstyle estricto y `Build with Gradle (show deprecations)` terminaron SUCCESS; el log final indica `BUILD SUCCESSFUL in 2m 27s`, sin los mensajes de carga automática del framework ni de cero pruebas ejecutadas. `policyTest`, `foodTestSuite`, `navScenarioContractTest`, `poiPersistenceSelftest`, `skillCapabilityTest` y `villagePersistenceTest` se ejecutaron correctamente; Skill Capability: 459 assertions, Village Persistence: 648 assertions, POI: 15 casos/0 fallos. `test SKIPPED` es esperado porque el worker JUnit vacío queda desactivado; todas sus suites `JavaExec` dependientes sí se ejecutaron. El artefacto `checkstyle-reports-29` fue publicado. El workflow usa checkout v7, setup-java v6 y upload-artifact v7. Configuración y alcance: [STATIC-ANALYSIS.md](STATIC-ANALYSIS.md) y `checkstyle.xml`.

**Validación CI #34 (`2e8b06c0`): PASS completo.** Checkstyle estricto (`BUILD SUCCESSFUL in 42s`) y build Gradle con Java 21/`--warning-mode all` (`BUILD SUCCESSFUL in 1m 53s`, 22 tareas) finalizaron correctamente. Pasaron `policyTest`, `SPAWN_SCALE_PROFILE_TEST` (14 checks), `NAV_TERRAIN_MATRIX_TEST` (37 assertions), POI (15 casos/0 fallos), Skill Capability (459 assertions) y Village Persistence (648 assertions). El artefacto [checkstyle-reports-34](https://github.com/chipoodle/DevilRpg/actions/runs/52084322183/artifacts/17965449158) quedó publicado. Esta ejecución validó build, análisis estático y suites automatizadas; no ejecutó Minecraft.

**Validación CI #35 (`5ae22191`): PASS completo.** Checkstyle estricto (`BUILD SUCCESSFUL in 35s`) y build Gradle con Java 21/`--warning-mode all` (`BUILD SUCCESSFUL in 1m 35s`) finalizaron correctamente. Pasaron `SPAWN_SCALE_PROFILE_TEST` (14 checks), `NAV_TERRAIN_MATRIX_TEST` (37 assertions), POI (15 casos/0 fallos), Skill Capability (459 assertions) y Village Persistence (648 assertions). El artefacto [checkstyle-reports-35](https://github.com/chipoodle/DevilRpg/actions/runs/52155770792/artifacts/17994137809) quedó publicado. CI #35 validó el commit documental/harness anterior a esta continuación; no ejecutó Minecraft. El PASS de ticking natural está acreditado por el reporte runtime local de la sección 4 de [RUNTIME-ACCEPTANCE-2026-12-27.md](autonomous-village/RUNTIME-ACCEPTANCE-2026-12-27.md).

## 4. Reglas de trabajo

- Para la tarea aprobada del 24-dic, trabajar directamente en `feature/autonomous-village`, conforme a `/workspace/AGENTS.md`; no crear ramas ni worktrees nuevos. Preservar el historial publicado y los archivos locales ajenos.
- No borrar registros, clases, IDs, NBT ni assets legacy sin auditar compatibilidad de mundos.
- Preservar mundos originales, laboratorios y logs; usar GameDirs desechables.
- No ejecutar `gradlew clean` sin razón técnica.
- Clasificar cada prueba PASS/FAIL/NOT_RUN/BLOCKED con evidencia.
- Qwen no se utilizó en esta continuación; el usuario pidió explícitamente no utilizarlo.

## 5. Jerarquía documental

- **Entrada para cualquier agente nuevo:** [AI-START-HERE.md](AI-START-HERE.md).
- **Herramientas y flujo operativo:** [AI-TOOLS-AND-WORKFLOW.md](AI-TOOLS-AND-WORKFLOW.md).
- **Arquitectura y componentes:** [ARCHITECTURE-AND-COMPONENTS.md](ARCHITECTURE-AND-COMPONENTS.md).
- Fuente operativa de estado y diseño: este archivo.
- Auditoría base: [TECHNICAL-AUDIT-2026-12-21.md](autonomous-village/TECHNICAL-AUDIT-2026-12-21.md).
- Evidencia runtime nueva: [TECHNICAL-AUDIT-2026-12-22-ADDENDUM.md](autonomous-village/TECHNICAL-AUDIT-2026-12-22-ADDENDUM.md).
- Continuidad actual: [CONTINUAR.md](CONTINUAR.md). `autonomous-village/CONTINUAR.md` y `autonomous-village/NEXT-SESSION.md` son checkpoints históricos supersedidos; consultar solo para recuperar evidencia antigua.
- Índice de pendientes: [PENDIENTE.md](PENDIENTE.md).
- Diseño histórico: roadmap e informes fechados; no gobiernan el backlog vigente.
