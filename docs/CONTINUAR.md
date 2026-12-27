# CONTINUIDAD OPERATIVA — DevilRPG

> Punto de entrada obligatorio para agentes nuevos: [AI-START-HERE.md](AI-START-HERE.md). No iniciar desde checkpoints históricos de `docs/autonomous-village/`.

**Estado:** 26-dic-2026 (hora local; CI #29 en UTC 27-dic)  
**Fuentes operativas de verdad:** [ESTADO-ACTUAL.md](ESTADO-ACTUAL.md) (diseño y componentes implementados) + [PENDIENTE.md](PENDIENTE.md) (backlog confirmado, decisiones diferidas y límites de evidencia). Para agentes nuevos, comenzar por [AI-START-HERE.md](AI-START-HERE.md).  
**Evidencia runtime reciente:** [TESTING-UNATTENDED-RUNTIME.md](autonomous-village/TESTING-UNATTENDED-RUNTIME.md), [validación dedicada 26-dic](autonomous-village/DEDICATED-SERVER-RUNTIME-VALIDATION-2026-12-26.md) y [PLAN-CORRECCIONES-REFUGIO-Y-ESCUDO-2026-12-24.md](PLAN-CORRECCIONES-REFUGIO-Y-ESCUDO-2026-12-24.md)

DevilRPG es un RPG de supervivencia y exploración de mundo abierto. Las aldeas autónomas, guaridas, asedios, campañas A2/C4 y objetivos/HUD/Diario asociados están retirados del juego activo.

Se conservan guardias independientes, skills, minions, ritual inicial/lore, amenazas globales, plantas y Worker Wisps.

**Git verificado al comenzar esta actualización (26-dic hora local):** rama `feature/autonomous-village`, sincronizada con `origin` (0/0 divergencia). Al iniciar cualquier sesión futura, volver a hacer `fetch`, `status` y `compare` antes de editar. CI #29 para el código `e9884b74` pasó Checkstyle estricto y `build --warning-mode all` el 27-dic UTC; los cambios de esta actualización son documentales. Se preservan los archivos/directorios locales untracked de entorno (AppData, Python, JARs, fuentes extraídas y texturas); `git stash list` vacío. No asumir un número fijo de archivos: verificar el estado actual. No crear ramas/worktrees. La guía operativa de continuación está en [AI-START-HERE.md](AI-START-HERE.md), [AI-TOOLS-AND-WORKFLOW.md](AI-TOOLS-AND-WORKFLOW.md) y [ARCHITECTURE-AND-COMPONENTS.md](ARCHITECTURE-AND-COMPONENTS.md). Los informes anteriores de limpieza están en [GIT-SYNC-MERGE-REPORT-2026-12-26.md](autonomous-village/GIT-SYNC-MERGE-REPORT-2026-12-26.md).

## Cierre runtime 22-dic-2026

Servidor dedicado real con GameDir desechable:
- Blooming Sanctuary vertical y creativo: PASS.
- Guard level-up INFO con kills + entrenamiento persistido: PASS.
- Worker Wisp NBT de 9 slots/cuotas/timestamps: PASS.
- Restauración NBT de cinco tipos de minions: PASS.
- Mana Pool `SkillPointSpendPayload.handle`: PASS server-side.
- Mana Berry y Arcane Seed en tres dimensiones: PASS.

No hay defectos funcionales reproducibles en el refugio/mesa/escudo ni en la escala de dificultad migrada. En el workspace del 26-dic local / 27-dic UTC, `compileJava compileTestJava policyTest lint --warning-mode all` terminó `BUILD SUCCESSFUL` (137 policy cases; Checkstyle 0 errores en 142 main y 135 test). La mesa ya tenía matriz runtime PASS; la persistencia del refugio también pasó 11 checks en dos procesos de servidor; la sonda de escala compartida pasó 10 checks con dos FakePlayers y dos zombies. El sueño de la cama sigue sin verificación válida por el reloj/sky state del servidor headless (`isDay=true`, `NOT_POSSIBLE_NOW`); no clasificarlo como defecto. Consultar [PENDIENTE.md](PENDIENTE.md) y el [informe runtime dedicado](autonomous-village/DEDICATED-SERVER-RUNTIME-VALIDATION-2026-12-26.md).

## Cierre de implementación y validación (26-dic-2026)

Se completó el [PLAN-CORRECCIONES-REFUGIO-Y-ESCUDO-2026-12-24.md](PLAN-CORRECCIONES-REFUGIO-Y-ESCUDO-2026-12-24.md): cooldown persistente del refugio en la capability del jugador, menú temporal derivado de `CraftingMenu` con `CraftingScreen` vanilla y ajuste de duración/cooldown del escudo de hombre lobo. La compilación y las 27 comprobaciones focalizadas pasaron. La prueba runtime unattended cubrió apertura real, estabilidad de 46 slots por 40 ticks, receta/resultados vanilla, `QUICK_MOVE`, consumo del ingrediente y cierre iniciado por el cliente. Evidencia: `build/visual-tests/shelter-menu-full-probe/server-result.txt` y `client-result.txt`, además de [TESTING-UNATTENDED-RUNTIME.md](autonomous-village/TESTING-UNATTENDED-RUNTIME.md).

**No hay defectos funcionales reproducibles en el refugio/mesa/escudo ni en la escala de dificultad migrada.** En el workspace del 26-dic local / 27-dic UTC, `compileJava compileTestJava policyTest lint --warning-mode all` terminó `BUILD SUCCESSFUL` (137 policy cases; Checkstyle 0 errores en 142 main y 135 test). La mesa ya tenía matriz runtime PASS; la persistencia del refugio también pasó 11 checks en dos procesos de servidor; la sonda de escala compartida pasó 10 checks con dos FakePlayers y dos zombies. El sueño de la cama sigue sin verificación válida por el reloj/sky state del servidor headless (`isDay=true`, `NOT_POSSIBLE_NOW`); no clasificarlo como defecto. Consultar el informe runtime dedicado. Las guías operativas de esta tarea ya reflejan los resultados y límites; antes de la siguiente modificación vuelve a hacer `fetch/status/compare` y confirma la rama/HEAD actuales.

Al continuar, no reabrir sistemas cerrados ni tocar Ice Spear, HUD general, gestor general de cooldowns u otras habilidades. Mantener cooldowns agrupados por familia/icono. No crear registro global de refugios. Preservar el commit `073ab456`, los archivos locales no rastreados, GameDirs y evidencia.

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
