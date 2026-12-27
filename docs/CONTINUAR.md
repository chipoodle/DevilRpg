# CONTINUIDAD OPERATIVA — DevilRPG

> Punto de entrada obligatorio para agentes nuevos: [AI-START-HERE.md](AI-START-HERE.md). No iniciar desde checkpoints históricos de `docs/autonomous-village/`.

**Estado:** 27-dic-2026 (hora local; CI #34 SUCCESS en UTC 27-dic)  
**Fuentes operativas de verdad:** [ESTADO-ACTUAL.md](ESTADO-ACTUAL.md) (diseño y componentes implementados) + [PENDIENTE.md](PENDIENTE.md) (backlog confirmado, decisiones diferidas y límites de evidencia). Para agentes nuevos, comenzar por [AI-START-HERE.md](AI-START-HERE.md).  
**Evidencia runtime reciente:** [pruebas unattended](autonomous-village/TESTING-UNATTENDED-RUNTIME.md), [aceptación runtime 27-dic](autonomous-village/RUNTIME-ACCEPTANCE-2026-12-27.md), [validación dedicada base 26-dic](autonomous-village/DEDICATED-SERVER-RUNTIME-VALIDATION-2026-12-26.md) y [plan de correcciones refugio/escudo](PLAN-CORRECCIONES-REFUGIO-Y-ESCUDO-2026-12-24.md)

DevilRPG es un RPG de supervivencia y exploración de mundo abierto. Las aldeas autónomas, guaridas, asedios, campañas A2/C4 y objetivos/HUD/Diario asociados están retirados del juego activo.

Se conservan guardias independientes, skills, minions, ritual inicial/lore, amenazas globales, plantas y Worker Wisps.

**Git verificado al cierre documental de esta actualización (27-dic-2026):** rama `feature/autonomous-village`, HEAD `2e8b06c02f3979de9243bfe2fc1fa0bd21beb1c3`, sincronizada con `origin` después de `fetch/status/compare` (0 commits de divergencia). CI #34 para ese SHA terminó SUCCESS: Checkstyle estricto, build Gradle con `--warning-mode all` y publicación de reportes. El commit `90bcd3d4` conserva la aceptación runtime PASS de cama y TCP simultáneo; CI #34 no volvió a ejecutar Minecraft. Al iniciar cualquier sesión futura, vuelve a hacer `fetch`, `status` y `compare` antes de editar. Se preservan los archivos/directorios locales untracked de entorno (AppData, Python, JARs, fuentes extraídas y texturas); `git stash list` vacío. No asumir un número fijo de archivos: verificar el estado actual. No crear ramas/worktrees. La guía operativa de continuación está en [AI-START-HERE.md](AI-START-HERE.md), [AI-TOOLS-AND-WORKFLOW.md](AI-TOOLS-AND-WORKFLOW.md) y [ARCHITECTURE-AND-COMPONENTS.md](ARCHITECTURE-AND-COMPONENTS.md). Los informes anteriores de limpieza están en [GIT-SYNC-MERGE-REPORT-2026-12-26.md](autonomous-village/GIT-SYNC-MERGE-REPORT-2026-12-26.md).

## Cierre runtime 22-dic-2026

Servidor dedicado real con GameDir desechable:
- Blooming Sanctuary vertical y creativo: PASS.
- Guard level-up INFO con kills + entrenamiento persistido: PASS.
- Worker Wisp NBT de 9 slots/cuotas/timestamps: PASS.
- Restauración NBT de cinco tipos de minions: PASS.
- Mana Pool `SkillPointSpendPayload.handle`: PASS server-side.
- Mana Berry y Arcane Seed en tres dimensiones: PASS.

**Cierre runtime vigente (27-dic-2026):** la matriz de la mesa temporal continúa PASS y la persistencia del refugio pasó 11 checks en dos JVM. El sueño de la cama se cerró con `ServerPlayer` real de noche (`SHELTER_BED_SLEEP_CLIENT_RUNTIME PASS checks=8`). La dificultad TCP compartida también se cerró: `TcpClientB` y `TcpClientA` se conectaron simultáneamente al servidor dedicado y el arnés pasó `TCP_MULTIPLAYER_DIFFICULTY_RUNTIME PASS checks=10`. El método productivo one-shot verificó el snapshot de atributos; ticking natural de IA/chunks distantes (`aiStep=0`) queda fuera de esta aceptación. Detalle en [RUNTIME-ACCEPTANCE-2026-12-27.md](autonomous-village/RUNTIME-ACCEPTANCE-2026-12-27.md) y [PENDIENTE.md](PENDIENTE.md).

## Cierre de implementación y validación (26-dic-2026)

Se completó el [PLAN-CORRECCIONES-REFUGIO-Y-ESCUDO-2026-12-24.md](PLAN-CORRECCIONES-REFUGIO-Y-ESCUDO-2026-12-24.md): cooldown persistente del refugio en la capability del jugador, menú temporal derivado de `CraftingMenu` con `CraftingScreen` vanilla y ajuste de duración/cooldown del escudo de hombre lobo. La compilación y las 27 comprobaciones focalizadas pasaron. La prueba runtime unattended cubrió apertura real, estabilidad de 46 slots por 40 ticks, receta/resultados vanilla, `QUICK_MOVE`, consumo del ingrediente y cierre iniciado por el cliente. Evidencia: `build/visual-tests/shelter-menu-full-probe/server-result.txt` y `client-result.txt`, además de [TESTING-UNATTENDED-RUNTIME.md](autonomous-village/TESTING-UNATTENDED-RUNTIME.md).

**No hay defectos funcionales reproducibles confirmados en el refugio/mesa/escudo ni en la escala de dificultad migrada.** La base `9fe055b1` pasó previamente las pruebas de política y Checkstyle estricto. El commit `90bcd3d4` añadió la aceptación de cama y TCP con dos clientes reales; ambos escenarios conservan PASS (8 y 10 checks respectivamente). El commit documental/harness posterior `2e8b06c0` quedó validado por CI #34: Checkstyle estricto (`BUILD SUCCESSFUL in 42s`) y build Gradle con `--warning-mode all` (`BUILD SUCCESSFUL in 1m 53s`, 22 tareas) terminaron SUCCESS. `policyTest`, SpawnScaleProfile (14 checks), navegación (37 assertions), POI (15 casos/0 fallos), Skills (459 assertions) y persistencia (648 assertions) finalizaron correctamente. Se publicó [checkstyle-reports-34](https://github.com/chipoodle/DevilRpg/actions/runs/52084322183/artifacts/17965449158). La aceptación TCP invocó el método productivo one-shot del snapshot; no probó ticking natural de IA/chunks distantes (`aiStep=0`). Antes de la siguiente modificación, vuelve a hacer `fetch/status/compare` y confirma rama/HEAD actuales.

Al continuar, no reabrir sistemas cerrados ni tocar Ice Spear, HUD general, gestor general de cooldowns u otras habilidades. Mantener cooldowns agrupados por familia/icono. No crear registro global de refugios. Preservar el historial publicado, los archivos locales no rastreados, GameDirs y evidencia.

### Stashes históricos — auditados y retirados

- `b936ae44...` (7-dic, resumable zombie pursuit/Qwen probe): sus cinco cambios rastreados y cuatro archivos del tercer padre aparecen en el historial publicado desde `2d152fb2`; el probe Qwen fue retirado explícitamente en `ab2f3eef`. Sin cambios exclusivos vigentes.
- `1ea2b1c6...` (4-dic, respaldo de sincronización): contenido cotejado contra el historial. GuardMarchPolicy y su prueba, política de colaboración y documentos históricos están integrados. La antigua prueba de salud de minions fue reemplazada por una aserción más estricta en HEAD; el checkpoint maestro ya existe archivado con advertencia de solo consulta.

Ambos stashes fueron eliminados después de comparar su contenido. `git stash list` quedó vacío. Se creó y luego retiró una stash temporal de protección para devolver intactos los 143 elementos locales no rastreados.

### Rama temporal de refugio — referencias eliminadas

`feature/soulshieldvine-temporary-shelter` apuntaba a `b81c074b`, ya integrado en `feature/autonomous-village` (11 commits posteriores, 0 de retroceso). Se eliminó la rama local con `git branch -d` y la referencia remota mediante la API GitHub DELETE ref. La lista local y la lista remota verificadas contienen únicamente `feature/autonomous-village`.

### GitHub Actions — corregido y verificado

`.github/workflows/gradle.yml` ahora filtra `push` y `pull_request` por `feature/autonomous-village`. La ejecución #20 para `bcb15133` terminó con conclusión SUCCESS; `Build with Gradle` completó `./gradlew build` con Java 21.

No volver a usar checkpoints históricos como estado actual.

## Análisis estático Java (27-dic-2026)

`./gradlew lint` ejecuta Checkstyle 14.5.0 sobre `main` y `test`, con configuración estricta explícita: `ignoreFailures = false`, `maxWarnings = 0` y `maxErrors = 0`. El baseline inicial (261 advertencias) fue remediado; además se retiraron seis imports sin uso detectados al corregir compilación. `gradle lint --dry-run` mostró únicamente `checkstyleMain`, `checkstyleTest` y `lint`, sin tareas de compilación. La tarea usa un classpath vacío porque sus reglas inspeccionan fuente/AST y no dependen de los artefactos de NeoForge. Gradle también crea tareas Checkstyle para source sets auxiliares; estas quedan informativas y no bloquean `build`, pues están fuera del alcance estricto de `lint`. Checkstyle no se empaqueta en el JAR del mod.

**Validación CI #27 (commit `10f5c155`): PASS completo.** Checkstyle estricto, `compileJava`, `compileTestJava`, tareas de integración, `check` y `build` terminaron correctamente (`BUILD SUCCESSFUL in 1m 41s`). Se publicó `checkstyle-reports-27`.

**CI #28 (commit `16c77177`): PASS completo con `--warning-mode all`.** Identificó dos avisos Gradle 9 del worker JUnit estándar vacío. Las suites reales son clases `main` ejecutadas por tareas `JavaExec`; se conservó `test` como agregador y se deshabilitó únicamente el worker vacío, sin retirar dependencias.

**CI #29 (commit `e9884b74`): PASS completo y deprecaciones corregidas.** Checkstyle estricto, `Build with Gradle (show deprecations)` y publicación de reportes terminaron SUCCESS; el build registró `BUILD SUCCESSFUL in 2m 27s`. El log no contiene las dos deprecaciones Gradle 9. Se ejecutaron y aprobaron `policyTest`, `foodTestSuite`, `navScenarioContractTest`, `poiPersistenceSelftest`, `skillCapabilityTest` y `villagePersistenceTest` (incluyendo 459 assertions de Skills y 648 de persistencia). `test SKIPPED` es intencional: se omite el worker JUnit sin tests descubiertos, pero sus dependencias sí corren. El artefacto `checkstyle-reports-29` se publicó. Workflow modernizado a checkout v7, setup-java v6 y upload-artifact v7, sin avisos Node 20. Ver [STATIC-ANALYSIS.md](STATIC-ANALYSIS.md).
