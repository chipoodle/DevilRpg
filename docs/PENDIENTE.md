# PENDIENTES CONFIRMADOS — DevilRPG

**Actualizado:** 27-dic-2026 (hora local; CI #34 ejecutado 27-dic UTC)  
**Fuente operativa:** [ESTADO-ACTUAL.md](ESTADO-ACTUAL.md)  
**Evidencia runtime:** [aceptación 27-dic-2026](autonomous-village/RUNTIME-ACCEPTANCE-2026-12-27.md), [pruebas unattended](autonomous-village/TESTING-UNATTENDED-RUNTIME.md) y [addendum histórico del 22-dic](autonomous-village/TECHNICAL-AUDIT-2026-12-22-ADDENDUM.md)

## Estado del backlog funcional

No hay defectos funcionales reproducibles ni tareas de implementación de producto aprobadas abiertas en los sistemas cerrados. Los gates previos de la base publicada tenían PASS; la aceptación runtime del 27-dic cerró el sueño de la cama temporal (`SHELTER_BED_SLEEP_CLIENT_RUNTIME PASS checks=8`) con un `ServerPlayer` conectado de noche y la dificultad compartida con dos clientes TCP reales simultáneos (`TCP_MULTIPLAYER_DIFFICULTY_RUNTIME PASS checks=10`). El servidor confirmó ambos `ServerPlayer` con conexiones abiertas; los atributos de dos zombies coincidieron con la referencia de spawn compartida y sus perfiles. No se cubrió ticking natural de IA/chunks distantes (`aiStep=0`); no convertir ese límite concreto en un defecto de producto.

## Decisiones diferidas — no son backlog aprobado

Estos son huecos deliberados o extensiones posibles. No deben implementarse sin que el usuario elija expresamente el alcance:

| Tema | Lo que existe hoy | Decisión/acción futura posible | Estado |
|---|---|---|---|
| Reclutamiento de nuevas guardias | `GuardService.recruit(Villager, role)` prepara NBT, equipo y runtime; no hay menú, comando, coste ni interacción de juego para obtener nuevas guardias. Guardias antiguas válidas siguen funcionando; la API desacoplada no constituye por sí sola un flujo de reclutamiento jugable. | Decidir si el jugador necesita una forma de reclutar/crear guardias y diseñar adquisición, costes, límites y UI antes de implementarla. | Diferido por decisión de diseño; no autorizado |
| Dificultad y probabilidad de spawn | El escalado de atributos de Zombie/Vex usa `ServerLevel.getSharedSpawnPos()` directamente. `maxThreatExtraDifficulty` ya pertenece a cada `SpawnScaleProfile`; el multiplicador y su configuración global fueron retirados. Zombie/Vex conservan `0.8` (+80%); Cultivator y guardias reutilizan el perfil Zombie. La probabilidad del Zombie mide la distancia del jugador al anchor (normalmente inicializado desde el spawn compartido) y conserva fallback al spawn personal si falta el anchor. | Mantener separados el origen geográfico compartido y el anchor usado por la probabilidad de intento. Revisar el fallback solo si aparece un caso reproducible sin anchor. | Migración per-profile implementada; fallback sin defecto reproducido |
| Multiplayer real de dificultad compartida | Harness de aceptación TCP ejecutado en servidor dedicado limpio, con dos GameDirs y displays independientes. `TcpClientB` y `TcpClientA` se conectaron simultáneamente; ambos `ServerPlayer` tenían conexiones Netty abiertas. Los dos zombies a 1,000/2,000 bloques del spawn compartido recibieron vida 20.6404194/31.2322097, coincidente con `SpawnScaleProfile`; `TCP_MULTIPLAYER_DIFFICULTY_RUNTIME PASS checks=10`. Reporte: `build/tcp-multiplayer/reports-clean/tcp-multiplayer-difficulty-report.txt`. | No reabrir esta aceptación. Mantener explícito que el método productivo one-shot verificó el snapshot, sin ticking natural de IA/chunks distantes (`aiStep=0`). | **CERRADO PASS — TCP real** |
| Cama del refugio y persistencia de decoración | Persistencia en dos JVM PASS (`checks=11`) para mesa, ambas mitades, muebles, luces, BlockEntities, UUID/metadata y expiración. La aceptación posterior con un cliente real usó `ServerPlayer` conectado, noche vanilla (`dayTime=18001`, `isDay=false`), interacción `SUCCESS`, `sleeping=true` y ambas mitades ocupadas (`SHELTER_BED_SLEEP_CLIENT_RUNTIME PASS checks=8`). | No requiere acción adicional; no se debilitó ninguna regla vanilla. | **CERRADO PASS** |

La identidad Java `AggressiveVexEntity` ya está implementada. El registry ID persistido `frost_vex` se conserva por compatibilidad; no hacer rename/migración de ID por limpieza cosmética. La probabilidad de intento de spawn del Zombie usa el anchor por jugador (normalmente igual al spawn mundial, inicializado al entrar), con fallback personal si está ausente; la escala de atributos de la entidad no utiliza ese fallback. No se ha reproducido una falla de inicialización. La referencia geográfica compartida también está implementada. Consulta [AI-START-HERE.md](AI-START-HERE.md), [ARCHITECTURE-AND-COMPONENTS.md](ARCHITECTURE-AND-COMPONENTS.md) y [WORLD-GLOBAL-DIFFICULTY-AND-SPAWNPROFILE-DESIGN.md](autonomous-village/WORLD-GLOBAL-DIFFICULTY-AND-SPAWNPROFILE-DESIGN.md).

## Pendientes administrativos del repositorio

El sueño de la cama y la aceptación TCP simultánea están cerrados en runtime (`SHELTER_BED_SLEEP_CLIENT_RUNTIME PASS checks=8`; `TCP_MULTIPLAYER_DIFFICULTY_RUNTIME PASS checks=10`). Los reportes están en `build/visual-tests/.../shelter-bed-sleep-report.txt` y `build/tcp-multiplayer/reports-clean/tcp-multiplayer-difficulty-report.txt`; esta evidencia corresponde al commit `90bcd3d4`. La validación más reciente es CI #34 para `2e8b06c02f3979de9243bfe2fc1fa0bd21beb1c3`: Checkstyle estricto PASS y build Gradle con Java 21/`--warning-mode all` PASS (`BUILD SUCCESSFUL in 1m 53s`), incluyendo `policyTest`, SpawnScaleProfile (14 checks), navegación (37 assertions), POI (15 casos/0 fallos), Skills (459 assertions) y persistencia (648 assertions). Se publicó [checkstyle-reports-34](https://github.com/chipoodle/DevilRpg/actions/runs/52084322183/artifacts/17965449158). CI #34 no ejecutó Minecraft; por tanto no sustituye ni amplía la aceptación runtime anterior. El único límite de evidencia de esos mobs de prueba sigue siendo el ticking natural de IA/chunks lejanos (`aiStep=0`), que no formó parte de la aceptación.

- **Historial GitHub Actions:** CI #27, #28 y #29 también finalizaron PASS; CI #29 terminó `BUILD SUCCESSFUL in 2m 27s` con `--warning-mode all`. La validación más reciente, CI #34, está resumida arriba.
- **Gradle 9:** las dos advertencias del worker JUnit vacío desaparecieron. Se conserva el task `test` como agregador desactivando solamente su ejecución vacía; sus dependencias reales se ejecutan y pasan.
- **Stashes:** `git stash list` vacío tras restaurar y retirar el stash temporal de protección.
- **Ramas:** se conserva la única rama `feature/autonomous-village`; no se crearon ramas ni worktrees.
- **Entorno local:** los elementos no rastreados de entorno (AppData, Python, JARs, fuentes extraídas y texturas) se preservan fuera de Git. No fijar un número histórico; volver a inspeccionar `git status` en cada sesión.

El task `test SKIPPED` es intencional, no indica que las suites se hayan saltado: `policyTest`, `foodTestSuite`, `villagePersistenceTest`, `skillCapabilityTest`, `poiPersistenceSelftest` y `navScenarioContractTest` aparecen en los logs ejecutados y terminaron correctamente.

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
- No depender de Qwen ni de otro modelo local: son auxiliares optativos, nunca autoridad ni bloqueo del trabajo. Respetar siempre si el usuario descarta su uso.
