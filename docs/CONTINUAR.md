# CONTINUIDAD OPERATIVA — DevilRPG

> Punto de entrada obligatorio para agentes nuevos: [AI-START-HERE.md](AI-START-HERE.md). No iniciar desde checkpoints históricos de `docs/autonomous-village/`.

**Estado:** 27-dic-2026 (hora local; CI #35 SUCCESS en UTC 27-dic; runtime distante validado en esta continuación)  
**Fuentes operativas de verdad:** [ESTADO-ACTUAL.md](ESTADO-ACTUAL.md) (diseño y componentes implementados) + [PENDIENTE.md](PENDIENTE.md) (backlog/decisiones y límites de evidencia). Para el nuevo sistema de guardias, leer además el [diseño aprobado](autonomous-village/GUARD-SETTLEMENTS-AND-COMPANION-DESIGN.md) y su [bitácora](autonomous-village/GUARD-SETTLEMENTS-AND-COMPANION-IMPLEMENTATION-LOG.md). Para agentes nuevos, comenzar por [AI-START-HERE.md](AI-START-HERE.md).  
**Evidencia runtime reciente:** [pruebas unattended](autonomous-village/TESTING-UNATTENDED-RUNTIME.md), [aceptación runtime 27-dic](autonomous-village/RUNTIME-ACCEPTANCE-2026-12-27.md), [validación dedicada base 26-dic](autonomous-village/DEDICATED-SERVER-RUNTIME-VALIDATION-2026-12-26.md) y [plan de correcciones refugio/escudo](PLAN-CORRECCIONES-REFUGIO-Y-ESCUDO-2026-12-24.md)

DevilRPG es un RPG de supervivencia y exploración de mundo abierto. Las aldeas autónomas, guaridas, asedios, campañas A2/C4 y objetivos/HUD/Diario asociados están retirados del juego activo.

Se conservan guardias independientes, skills, minions, ritual inicial/lore, amenazas globales, plantas y Worker Wisps.

**Fase 0 de asentamientos (27-dic-2026):** rama `feature/autonomous-village`, HEAD auditado `7da691f3f500bd57db77bc0202b3cc2d36e2e758`; fetch/status/compare confirmaron 0 commits de divergencia. Auditoría estática documentada; no se ejecutó build/test/runtime y no se modificó gameplay. La continuación debe leer el informe `autonomous-village/GUARD-SETTLEMENTS-PHASE-0-AUDIT-2026-12-27.md`, autorizar el comando Gradle exacto, completar baseline/caracterización y actualizar esta bitácora. Preservar los archivos no rastreados y repetir fetch/status/compare antes de cada edición. No crear ramas/worktrees.

## Próxima tarea de producto: asentamientos militares y guardia compañero (diseño aprobado 27-dic-2026)

- Leer primero `autonomous-village/GUARD-SETTLEMENTS-AND-COMPANION-DESIGN.md` y la bitácora `autonomous-village/GUARD-SETTLEMENTS-AND-COMPANION-IMPLEMENTATION-LOG.md`.
- El diseño general está confirmado, pero **no existe implementación todavía**. La documentación de esta tarea no modificó Java, recursos, registros ni worldgen.
- **Fase 0 en curso:** la auditoría estática está documentada en `autonomous-village/GUARD-SETTLEMENTS-PHASE-0-AUDIT-2026-12-27.md`; se identificaron invariantes de NBT, goal/movimiento, equipo y progresión. No se modificó gameplay.
- Las pruebas de política relacionadas ya existentes incluyen `GuardProgressionPolicyTest` (35 checks) y `GuardArcherRangePolicyTest` (9 assertions); aún no se ejecutaron sobre este SHA. Falta ejecutar `gradle --no-daemon compileJava compileTestJava policyTest` con Java 21 en `/workspace` (NOT_RUN; requiere autorización del comando exacto) y cerrar caracterización C0-01..C0-07 antes de marcar Fase 0 COMPLETE.
- **No reutilizar** `tools/arnes/GuardHarness.java`: depende de VillageManager/VillageGenerator/goal legacy y del sistema retirado. Crear un arnés actual solo cuando se defina su fixture sin reactivar aldeas antiguas.
- Mantener una sola rama `feature/autonomous-village`; no crear ramas o worktrees.
- No implementar resurrección hasta que el usuario cierre esa decisión. No fijar costes, cantidad de guardias ni parámetros de generación a partir de ejemplos sin medirlos/confirmarlos.
- No reactivar la simulación antigua de aldeas ni alterar aldeas vanilla.

## Cierre runtime 22-dic-2026

Servidor dedicado real con GameDir desechable:
- Blooming Sanctuary vertical y creativo: PASS.
- Guard level-up INFO con kills + entrenamiento persistido: PASS.
- Worker Wisp NBT de 9 slots/cuotas/timestamps: PASS.
- Restauración NBT de cinco tipos de minions: PASS.
- Mana Pool `SkillPointSpendPayload.handle`: PASS server-side.
- Mana Berry y Arcane Seed en tres dimensiones: PASS.

**Cierre runtime vigente (27-dic-2026):** mesa temporal y persistencia del refugio continúan PASS (11 checks en dos JVM); el sueño real con `ServerPlayer` pasó 8 checks. La dificultad compartida con dos clientes TCP pasó 10 checks mediante snapshot one-shot. Además, `DISTANT_NATURAL_AI_RUNTIME PASS checks=22` verificó dos clientes reales en regiones a más de 3,000 bloques del spawn compartido: cuatro mobs de producción en chunks entity-ticking sin tickets forzados, 120 ticks naturales de Zombie y Vex por región, adquisición/retención de objetivos y escalado correcto por perfil. El método one-shot del escenario TCP anterior sigue documentado como su alcance específico; ya no representa una brecha global de evidencia. Detalle en [RUNTIME-ACCEPTANCE-2026-12-27.md](autonomous-village/RUNTIME-ACCEPTANCE-2026-12-27.md) y [PENDIENTE.md](PENDIENTE.md).

## Cierre de implementación y validación (26-dic-2026)

Se completó el [PLAN-CORRECCIONES-REFUGIO-Y-ESCUDO-2026-12-24.md](PLAN-CORRECCIONES-REFUGIO-Y-ESCUDO-2026-12-24.md): cooldown persistente del refugio en la capability del jugador, menú temporal derivado de `CraftingMenu` con `CraftingScreen` vanilla y ajuste de duración/cooldown del escudo de hombre lobo. La compilación y las 27 comprobaciones focalizadas pasaron. La prueba runtime unattended cubrió apertura real, estabilidad de 46 slots por 40 ticks, receta/resultados vanilla, `QUICK_MOVE`, consumo del ingrediente y cierre iniciado por el cliente. Evidencia: `build/visual-tests/shelter-menu-full-probe/server-result.txt` y `client-result.txt`, además de [TESTING-UNATTENDED-RUNTIME.md](autonomous-village/TESTING-UNATTENDED-RUNTIME.md).

**No hay defectos funcionales reproducibles confirmados en el refugio/mesa/escudo ni en la escala de dificultad migrada.** El commit `90bcd3d4` añadió la aceptación de cama y TCP con dos clientes reales (8 y 10 checks). El commit documental/harness `2e8b06c0` quedó validado por CI #34; posteriormente CI #35 validó la actualización documental `5ae22191` (Checkstyle estricto `BUILD SUCCESSFUL in 35s`, build Gradle `BUILD SUCCESSFUL in 1m 35s` y suites automatizadas: SpawnScaleProfile 14 checks, navegación 37 assertions, POI 15 casos/0 fallos, Skills 459 assertions y persistencia 648 assertions). Esta continuación cierra también la brecha de ticking natural: `DISTANT_NATURAL_AI_RUNTIME PASS checks=22` con dos clientes TCP y cuatro mobs de producción en dos regiones >3,000 bloques, 120 ticks naturales por entidad y sin chunks forzados. CI #35 no ejecutó Minecraft; el PASS runtime proviene del servidor dedicado local desechable y está separado del build/CI. Antes de la siguiente modificación, vuelve a hacer `fetch/status/compare`.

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
