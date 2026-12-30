# DEVILRPG — punto de entrada para una IA nueva

**Actualizado:** 30-dic-2026 (hora local).  
**Repositorio:** `chipoodle/DevilRpg`  
**Rama canónica:** `feature/autonomous-village`  
**Workspace de AegisDesk observado:** `/workspace`  
**Asentamientos militares (30-dic-2026):** Fase 0 PASS (GuardRuntimeIntegrationTest inicial 102 assertions; GuardContractPolicyTest 36). La ampliación headless posterior de `GuardRuntimeIntegrationTest` pasa 214 assertions: las seis entidades reales de ambas plantillas se cargan desde NBT, recuperan equipo/progresión/goal y conservan UUID/rol/puesto en otro round-trip de entidad. Fase 1 IN_PROGRESS: Jigsaw manual PASS (`template=1 structure=1 villagers=8`), contrato estático 136 assertions PASS, `random_spread` PASS (40,386 assertions, ocho semillas, 13,448 candidatos), cinco localizaciones naturales y 17 `StructureStart` serializados en tres muestras. En la cuadrícula local 5×5 de semilla 42 el gap mínimo observado entre bounding boxes vecinos fue 1,088 bloques (no es garantía global). La materialización física de ambas plantillas está PASS en copias de semilla 42: `core_spruce` (9 chunks full, 2,100 bloques no-aire) y `core_dark_oak` (4 chunks full, 2,262 no-aire). La matriz `policyTest` se ejecutó sin fallos en dos segmentos, pero el job agregado agotó 900 s y no debe rotularse como PASS. La inspección exterior tiene evidencias parciales sincronizadas desde norte/sur/oeste/este y vista elevada en la sesión 30-dic-2026; la vista oblicua central ofrece una lectura interior parcial del patio y varios edificios, pero la cámara de suelo sigue NOT_ACCEPTED porque quedó debajo de una copa; no hay aceptación completa de circulación ni distribución interior. En las primeras sesiones visuales e774/762a el spawner y trazas `[Siege]` estuvieron activos, pero esas sesiones precedieron la edición del source `AggressiveZombieEntity` y no aceptan ni rechazan la política de mutación actual; sus capturas siguen siendo válidas para la estructura. La validación runtime posterior está en el informe `AGGRESSIVE-ZOMBIE-TERRAIN-MUTATION-ACCEPTANCE-2026-12-30.md`: 22 Aggressive Zombie y 3 Frost Vex spawneados; 13 zombies guardados en la región inspeccionada, todos con `worldSiegeIndex=-1`; cero acciones `[Siege]` de minado/colocación y cero adoquines agregados/retirados en 81 chunks. Resultado parcial para mobs ordinarios, no cobertura exhaustiva de navegación ni de asedios positivos. Dos intentos de persecución en survival siguen NOT_ACCEPTED: uno quedó tras una ladera y otro generó dos zombies dentro de 60 bloques pero no registró trayectoria posterior. La plantilla de diagnóstico con muestreo cada 40 ticks quedó lista, aunque la siguiente sesión no pudo arrancar por el límite de una sesión visual ya activa. La comparación estática básica del renderer aldeano/guardia ya es PASS: una captura controlada confirma la misma silueta base y el overlay de armadura/espada/escudo. Hubo ocho intentos previos no aceptados (una fixture subterránea, cuatro bloqueos antes de runClient y tres escenas con entidades fuera del encuadre), resueltos por la sesión `c18df220…`; las poses/animaciones de combate no se probaron. Siguen pendientes más biomas/relieves, medición 3D de solapamientos con outposts/portales/trail ruins/estructuras subterráneas, una toma interior a nivel de suelo con cámara fuera del follaje y una matriz de precisión/tiempo de baja del arquero contra salud completa. El combate básico ya pasó runtime en la sección 11.16. La reinstalación runtime de `GuardCombatGoal` tras carga natural desde Anvil ya es PASS (3/3 guardias con exactamente una instancia; sección 11.15); el JSON solo excluye aldeas. En semilla 42 ya se comprobó descarga a `entities/*.mca` y reapertura con los mismos tres UUID (`loadedFromDisk=true`). La prueba de 214 assertions es headless de entidades; la aceptación de mundo real está cubierta por la prueba de semilla 42 descrita en el informe de Fase 1. Ver `autonomous-village/GUARD-SETTLEMENTS-PHASE-0-AUDIT-2026-12-27.md`, `autonomous-village/GUARD-SETTLEMENTS-PHASE-1-WORLDGEN-2026-12-28.md` y bitácora. Cada sesión debe repetir fetch/status/compare antes de editar.  
**CI más reciente verificada:** workflow #43, SHA `5d924a864632a8085c80a6f9b9378c09715c67cd`, SUCCESS. Checkstyle estricto y build Gradle con Java 21 / `--warning-mode all` completados: [GitHub Actions #43](https://github.com/chipoodle/DevilRpg/actions/runs/52405288518). Esta CI no ejecutó Minecraft; los resultados runtime de Fase 1 se documentan por separado.

**Validación local 29–30-dic-2026:** `lint` PASS previo (490 archivos productivos + 141 de test, 0 violaciones); cinco suites focalizadas PASS (63 checks). El bloqueo de `createMinecraftArtifacts` quedó corregido: las salidas NeoForm en el montaje `9p` de `/workspace` eran lentas/incompletas. Un `gradle build` completo PASS con Java 21 (`exitCode=0`, `timedOut=false`, 658 s) ejecutó `createMinecraftArtifacts`, compilación, Checkstyle y las suites conectadas a `build`; esa primera ejecución usó el init script temporal `build/visual-tests/linux-tmp-build.init.gradle`. Reportes estrictos: Checkstyle main 490 archivos y test 141, ambos con 0 errores. JAR `devilrpg-1.0.0.jar` y los cuatro artefactos NeoForge 21.1.249 se validaron íntegramente como ZIP. Después `build.gradle` incorporó el perfil permanente AegisDesk en `/tmp/aegisdesk-build-output/devilrpg/gradle-build`; sin init script pasaron `properties`, `createMinecraftArtifacts`, `compileJava` y `compileTestJava`. **Corrección 30-dic:** zombies normales con `worldSiegeIndex=-1` ya no pueden heredar el minado ni la construcción de puentes/escalones del A2; esas acciones requieren un índice de asedio no negativo. `compileJava compileTestJava policyTest` PASS y `AggressiveZombieTerrainMutationPolicyTest PASS checks=5`. El `lint` posterior también PASS (`exitCode=0`, sin timeout): Checkstyle main 491 archivos / 0 errores y test 142 / 0 errores. La prueba runtime posterior al parche existe y quedó PASS parcial para zombies ordinarios con índice `-1`: cliente recién recompilado, NBT/índice de 13 entidades y comparación de 81 chunks sin cobblestone agregado/retirado. No valida de forma exhaustiva todas las rutas ni una campaña con índice positivo; ver `autonomous-village/AGGRESSIVE-ZOMBIE-TERRAIN-MUTATION-ACCEPTANCE-2026-12-30.md`. Ver `docs/CONTINUAR.md` y `docs/AI-TOOLS-AND-WORKFLOW.md` para comandos y evidencia.

**Cierre de criterios de Fase 1 (30-dic-2026, tarde local):** Fase 1 queda **cerrada en sus criterios de aceptación medibles** con evidencia local en Windows (sin AegisDesk): interior a nivel de suelo y circulación **PASS** (9 capturas aceptadas de 10 estaciones; flood-fill 391/414 columnas alcanzadas desde el portón con puertas/portones abribles, incluyendo patio e interiores), round-trip natural **`core_spruce` PASS** en semilla 1000003 (3 guardias con UUID/roles/puestos/equipo persistidos y `loadedFromDisk=true` en otro JVM), solapamientos 3D **medidos** (8 semillas, 30 starts militares, 0 intersecciones, gap mínimo 18.0 bloques), cobertura de **5 biomas** y relieve Y 62..112 en 15 starts nuevos con ambas plantillas y 4 rotaciones, matriz de **tiempo de baja del arquero** (9 ensayos, 20 HP: 8/9 bajas por flecha del arquero, 0 daño ajeno; TTK mediano 61.5/36.9/14.8 s a 7/12/15.5 bloques) y **persecución de AggressiveZombie PASS** en fixture con LOS (zombie ordinario a 28.35 bloques adquiere objetivo en tick 20 y cierra a 17.66 bloques; los spawns naturales de la fixture sin LOS no adquieren). Informes: [PHASE1-INTERIOR-ROUNDTRIP-AND-ARCHER-TTK-2026-12-30.md](autonomous-village/PHASE1-INTERIOR-ROUNDTRIP-AND-ARCHER-TTK-2026-12-30.md), [AGGRESSIVE-ZOMBIE-PURSUIT-RUNTIME-2026-12-30.md](autonomous-village/AGGRESSIVE-ZOMBIE-PURSUIT-RUNTIME-2026-12-30.md), [GUARD-SETTLEMENTS-OVERLAP-SAMPLING-2026-12-30.md](autonomous-village/GUARD-SETTLEMENTS-OVERLAP-SAMPLING-2026-12-30.md). Queda como decisión de producto no aprobada ampliar el tag de biomas; **Fases 2/3 (reclutamiento/compañero) y resurrección siguen sin iniciar** y requieren las decisiones POR DEFINIR del diseño.

**Fix de regresión — montaje del SoulBear (30-dic-2026, tarde):** el usuario reportó que no podía montar el oso con el pasivo `MountBear`. Causa: `d10b9c41` vació `SoulBear.mobInteract` y generalizó `MinionInteractionPolicy` para consumir todo clic derecho sin palo sobre cualquier minion (el handler previo solo cancelaba con palo). Corregido: `MinionInteractionPolicy.decide(..., mountBearInteraction)` deja pasar solo al dueño con el pasivo (`SoulBear.isMountInteractionEnabled()`), `SoulBear.mobInteract` vuelve a delegar en `super.mobInteract` (clic derecho monta; shift abre `MountablePetContainerMenu`; sin pasivo consume sin acción; el palo sigue despidiendo). Evidencia: `MinionInteractionPolicyTest` 15 checks PASS y `SoulBearMountRuntimeProbe` → `SOUL_BEAR_MOUNT_RUNTIME PASS` (`mountedWithPassive=true`, `sneakOpenedMenu=true`, `lockedDidNotMount=true`, `bearAliveAfterLocked=true`). Informe: [SOULBEAR-MOUNT-REGRESSION-FIX-2026-12-30.md](autonomous-village/SOULBEAR-MOUNT-REGRESSION-FIX-2026-12-30.md).

**Addendum 30-dic-2026 (tarde local) — solapamientos 3D y matriz del arquero:** se amplió el muestreo de solapamientos 3D de asentamientos militares frente a estructuras vanilla con `tools/worldgen/structure_overlap_audit.py`: 55 mundos de laboratorio existentes + 3 semillas nuevas headless en Windows (`1000003`, `424242`, `20261231`), deduplicados por semilla. Resultado: 8 semillas con starts militares, 30 starts militares únicos, **0 intersecciones 3D**, gap 3D mínimo **18.0 bloques** (mineshaft subterráneo bajo una huella); las semillas nuevas generaron ambas variantes con las cuatro rotaciones y base Y 62..112. Informe: [autonomous-village/GUARD-SETTLEMENTS-OVERLAP-SAMPLING-2026-12-30.md](autonomous-village/GUARD-SETTLEMENTS-OVERLAP-SAMPLING-2026-12-30.md). La matriz de precisión del arquero ya ejecutada (12 ensayos en supervivencia contra 1000 HP) está documentada como **MEASURED**, no aceptada como balance/tiempo de baja, en [autonomous-village/GUARD-COMBAT-RUNTIME-ACCEPTANCE-2026-12-29.md](autonomous-village/GUARD-COMBAT-RUNTIME-ACCEPTANCE-2026-12-29.md) §7. La Fase 1 sigue **IN_PROGRESS**: continúan abiertos el interior visual a nivel de suelo/circulación, la ampliación de biomas/relieve (si se aprueba) y el round-trip en más semillas/variantes; Fases 2/3 y resurrección sin iniciar. Esta continuación no cambió `src/main`, recursos, worldgen ni balance.

Este archivo es el punto de entrada de continuidad. No depende de memoria de chat. Lee los documentos enlazados antes de editar.

## 1. Lectura obligatoria al comenzar

1. [`/AGENTS.md`](../AGENTS.md): autorización, rama, identidad Git, preservación de datos y reglas runtime. Para la revisión temporal Qwen4 autorizada solo el 30-dic-2026, leer [`QWEN4-HANDOFF-2026-12-30.md`](QWEN4-HANDOFF-2026-12-30.md); la inferencia local en AegisDesk devolvió HTTP 400 y no hay dictamen de Qwen todavía. Es el contrato de mayor prioridad para esta copia del repositorio.
2. [Herramientas y forma de trabajo](AI-TOOLS-AND-WORKFLOW.md): cómo acceder a AegisDesk, inspeccionar, ejecutar builds/pruebas, probar Minecraft, revisar Git y publicar cambios.
3. [Estado actual](ESTADO-ACTUAL.md): diseño vigente, componentes conservados/retirados y estado técnico.
4. [Pendientes confirmados](PENDIENTE.md): distingue tareas aprobadas, decisiones futuras y límites de evidencia.
5. [Arquitectura y componentes](ARCHITECTURE-AND-COMPONENTS.md): mapa de paquetes, registros, capacidades, skills, red, entidades, plantas, UI y pruebas.
6. [Continuidad](CONTINUAR.md): detalles y resultados recientes.
7. Lee los contratos específicos antes de modificar el dominio afectado:
   - [Diseño de asentamientos militares y guardia compañero](autonomous-village/GUARD-SETTLEMENTS-AND-COMPANION-DESIGN.md) y [bitácora de implementación](autonomous-village/GUARD-SETTLEMENTS-AND-COMPANION-IMPLEMENTATION-LOG.md) antes de tocar guardias, reclutamiento, worldgen de asentamientos, clases, equipo, atributos, habilidades o resurrección.
   - [Contrato de minions](autonomous-village/MINION-BEHAVIOR-CONTRACT.md).
   - Contratos Worker Wisp y plantas, enlazados desde el [índice documental](autonomous-village/ARCHIVE-AND-REFERENCE-INDEX.md).
   - [Política de pruebas runtime unattended](autonomous-village/TESTING-UNATTENDED-RUNTIME.md).
   - [Resultados de servidor dedicado del 26-dic](autonomous-village/DEDICATED-SERVER-RUNTIME-VALIDATION-2026-12-26.md) y [aceptación runtime 27-dic](autonomous-village/RUNTIME-ACCEPTANCE-2026-12-27.md).
   - [Plan implementado de refugio y escudo](PLAN-CORRECCIONES-REFUGIO-Y-ESCUDO-2026-12-24.md).

No empieces leyendo checkpoints antiguos de `docs/autonomous-village/`. Son principalmente evidencia histórica. Consulta [ARCHIVE-AND-REFERENCE-INDEX.md](autonomous-village/ARCHIVE-AND-REFERENCE-INDEX.md) para entender qué sigue vigente.

## 2. Diseño actual del juego

DevilRPG es un RPG de supervivencia y exploración de mundo abierto. El jugador puede explorar, luchar, progresar mediante skills, invocar y mantener minions, cultivar magia y encontrarse amenazas cuyo nivel depende de la distancia al spawn mundial y del tiempo de mundo.

### Sistemas activos que se conservan

- Árbol de habilidades, ejecutores activos/pasivos, progresión, puntos, maná y stamina.
- Minions: Soul Wolf, Soul Bear, Wisp Health, Wisp Archer y Worker Wisp; pertenencia, inventario, persistencia, viaje entre dimensiones y restauración.
- Guardias aldeanos espadachines y arqueros: identidad persistente, equipo, combate y progresión por bajas.
- Ritual inicial, círculo de invocación y Lore Stone; composición visible de amatista/calcita.
- Spawns personalizados del Aggressive Zombie y del Aggressive Vex en el Overworld.
- Dificultad por perfil de criatura y amenaza temporal.
- Navegación dirigida del Aggressive Zombie mediante `NavExecutor` como única autoridad de planificación/ejecución de movimiento y acciones de terreno; los goals envían objetivos tácticos. No extrapolar este contrato a todas las entidades.
- Plantas mágicas, Mana Berry, Arcane Seed, Blooming Sanctuary, Flora's Vigor y las enredaderas.
- Refugio temporal como extensión del skill existente SoulShieldVine.

### Sistemas retirados del juego activo

No reintroducir generación/administración de aldeas autónomas del mod, su economía/trabajos/población/estructuras/defensas, guaridas, núcleos/sellos/oleadas/guardianes de guarida, asedios A2/C4, cadenas de objetivos, HUD/Diario de aldea ni progresión obligatoria por asentamientos.

Las aldeas vanilla de Minecraft no se eliminan ni se alteran por esta decisión.

**Importante:** que una clase o registro antiguo siga en `src/main/java`, en el registry o en un mundo guardado no demuestra que su sistema siga activo. El runtime actual no llama a los ticks/generadores de aldeas/guaridas; esos registros se conservan por compatibilidad. Sigue el call graph y los eventos registrados, no el nombre de una clase.

## 3. ¿Hay algo pendiente de implementar?

El índice vigente [PENDIENTE.md](PENDIENTE.md) distingue los defectos confirmados, las tareas de producto aprobadas que aún no se implementan y las decisiones que siguen abiertas. Los sistemas ya cerrados no tienen defectos funcionales reproducibles confirmados. La tabla resume el estado para evitar confundir diseño con implementación:

| Tema | Estado | ¿Es una tarea aprobada? |
|---|---|---|
| Skills, minions, guardias existentes, ritual, spawns globales, plantas y refugio/mesa | Implementados según los contratos y evidencias vigentes | No requieren reimplementación; reabrir solo por regresión o nueva petición |
| Asentamientos militares y guardia compañero | Existe el prototipo worldgen: estructura Jigsaw, dos plantillas y tres guardias por asentamiento. Fase 0 PASS; contratos JSON/NBT 136 assertions; random_spread PASS (40,386 assertions, 8 semillas/13,448 candidatos); 17 `StructureStart` en 3 muestras; gap local mínimo observado 1,088 bloques. Ambas plantillas materializadas en semilla 42; worldgen natural fresco y persistencia 3/3 tras descarga/reapertura PASS. La sesión visual 30-dic-2026 añadió vistas exteriores parciales sincronizadas desde norte/sur/oeste/este y una vista elevada; el interior sigue NOT_ACCEPTED por cámara bloqueada bajo follaje. Renderer vanilla/guardia: PASS en comparación estática básica (aldeano vs guardia equipado, misma silueta base); las poses/animaciones en combate quedan fuera de esa aceptación. El placement solo excluye aldeas: `ExclusionZone` 1.21.1 admite un único `otherSet`; outposts, portales, trail ruins y estructuras subterráneas quedan como riesgos a medir. Conteo runtime de `GuardCombatGoal` tras carga natural/reapertura: PASS (3/3, una instancia por guardia; sección 11.15). La aceptación runtime básica de combate está PASS (espadachín y arquero con daño, muerte atribuida y crédito de baja; sección 11.16 del informe Fase 1); la precisión del arquero contra salud completa sigue pendiente. No hay UI/reclutamiento, ownership, seguimiento, equipo administrable ni árboles de clase implementados. La propuesta de árboles Guerrero/Arquero/Mago y munición por estado ya está documentada (hitos 1/3/6/9; Carcaj etéreo nivel 6), pero continúa siendo diseño, no gameplay. | **Diseño aprobado; Fase 0 PASS; Fase 1 IN_PROGRESS.** Leer diseño, informe Fase 0/1 y bitácora |
| Dificultad por criatura | `SpawnScaleProfile` posee `threatFullHours` y `maxThreatExtraDifficulty`; la opción global `threatMaxExtraDifficulty` y su getter fueron retirados. Zombie/Vex conservan +80%. La aceptación TCP de dificultad pasó 10 checks, pero usa un snapshot one-shot (los mobs de ese escenario reportaron `aiStep=0`). Un harness runtime separado ya cerró esa brecha: dos clientes TCP en regiones a más de 3,000 bloques, Zombie y Vex por región, 120 ticks naturales por entidad, objetivos y escalado por perfil (`DISTANT_NATURAL_AI_RUNTIME PASS checks=22`). | Migración per-profile, TCP y ticking natural distante **PASS**; detalles en la aceptación runtime 27-dic |
| Sueño real en cama temporal | Persistencia mesa/cama/muebles/luces en dos JVM (11 checks) y sueño vanilla con `ServerPlayer` real (`SHELTER_BED_SLEEP_CLIENT_RUNTIME PASS checks=8`). La nueva excepción durante transformación también tiene aceptación runtime: `SHELTER_INTERACTION_CLIENT_RUNTIME PASS checks=18`; mesa/menú y cama/sueño permitidos; bloque común y mesa con objeto en mano bloqueados. | **CERRADO PASS** |
| Cooldowns de habilidades vegetales | Arcane Seed, SoulVine, Mana Berry, SoulMinerVine, Blooming Sanctuary y Parasyte usan `ITEM_VINE`; Soul Lichen y Dome of Vines usan claves independientes. Prueba focal 13 checks, Dome creativo y sincronización cliente/servidor inicial PASS. La prueba de dimensión real también pasó: `DOME_DIMENSION_SYNC_CLIENT PASS`, timestamp `1798624483634` idéntico en Overworld y Nether. | **CERRADO PASS** |
| Interacción del refugio durante transformación | `CommonForgeInteractionEventSubscriber.onRightClickBlock` permite mano vacía sobre `shelter_crafting_table` y `shelter_bed`, no sobre bloques comunes ni con objeto en mano. `ShelterInteractionRuntimeProbe` prueba el handler real; `SHELTER_INTERACTION_CLIENT_RUNTIME PASS checks=18`. | **PASS runtime** |
| Notas del compilador sobre APIs Java deprecated/unchecked | CI #29 pasó; son notas del compilador, distintas de las deprecaciones Gradle 9 ya corregidas | Limpieza técnica opcional, no bloquea build |

No implementes decisiones diferidas ni conviertas ejemplos de diseño en valores definitivos. El diseño de asentamientos militares y guardia compañero está aprobado y el usuario autorizó continuar con la Fase 1. Esa autorización no convierte en aprobados los detalles POR DEFINIR ni habilita automáticamente las Fases 2/3 o la resurrección. Lee la especificación y la bitácora; mantén la diferencia entre **requisito confirmado**, **propuesta de implementación**, **decisión pendiente**, **defecto reproducible** y **escenario no verificado**.

## 4. Toolchain y validación conocida

- Minecraft: **1.21.1**.
- NeoForge: **21.1.249**.
- Java toolchain: **21**.
- Gradle Wrapper: **8.8**.
- ModDevGradle: **2.0.146**.
- Checkstyle: **14.5.0**.
- Mod ID: `devilrpg`.
- Clase principal: `com.chipoodle.devilrpg.DevilRpg`.

**Validaciones históricas:** CI #32 para la base `9fe055b1` y CI #29 para el commit de código `e9884b74` terminaron SUCCESS. Los siguientes resultados corresponden a CI #29 y se conservan como historial:
- Checkstyle estricto: PASS.
- Compilación y `build --warning-mode all`: PASS.
- `policyTest`, `foodTestSuite`, `navScenarioContractTest`, `poiPersistenceSelftest`, `skillCapabilityTest`, `villagePersistenceTest`: ejecutados.
- `SKILL_CAPABILITY_INTEGRATION_TEST`: 459 assertions.
- `VILLAGE_PERSISTENCE_INTEGRATION_TEST`: 648 assertions.
- POI: 15 casos, 0 fallos.
- `BUILD SUCCESSFUL in 2m 27s`.
- Sin los dos avisos Gradle 9 del worker JUnit vacío y sin aviso de runtime Node 20.

**Validación CI más reciente — workflow #43, SHA `5d924a864632a8085c80a6f9b9378c09715c67cd`:** Checkstyle estricto PASS y build Gradle con Java 21 / `--warning-mode all` PASS. El workflow terminó SUCCESS y publicó artefactos: [GitHub Actions #43](https://github.com/chipoodle/DevilRpg/actions/runs/52405288518). CI #43 no ejecutó Minecraft; las sesiones visuales de Fase 1 descritas en el informe son evidencia runtime local independiente.

El task Gradle estándar `test` aparece `SKIPPED` intencionalmente: `src/test` usa programas `main` y tareas `JavaExec`, no descubrimiento JUnit; `test` se mantiene como agregador desactivado y sus dependencias sí se ejecutan. No interpretes ese `SKIPPED` como que la suite completa fue omitida. Detalle en [STATIC-ANALYSIS.md](STATIC-ANALYSIS.md).

## 5. Reglas que no se negocian

- Trabaja en `feature/autonomous-village`; no crees ramas ni worktrees salvo que el usuario lo solicite expresamente.
- Antes de editar: verifica branch, HEAD, working tree, fetch y divergencia local/remota.
- No sobrescribas cambios ajenos. Preserva y no stages datos locales ajenos al proyecto, como `AppData/`, `Python/`, JARs del cliente/NeoForge, fuentes extraídas (`mcsrc/`, `nfsrc-extract/`) y texturas de inspección. La lista exacta puede cambiar: vuelve a revisar `git status` y el listado de raíz en cada sesión. Nunca uses `git add .`.
- No uses `git reset`, `git clean`, force-push ni `gradlew clean` de rutina. No borres en bloque `build/`, `run/` ni `logs/`.
- Stagea rutas exactas; revisa diff staged y status antes del commit.
- Identidad Git del autor: `Chipoodle <ccsh23@gmail.com>`.
- La autorización permanente del usuario cubre acciones dentro del alcance explícito de una tarea DevilRPG; no autoriza inventar alcance nuevo, modificar mundos personales ni reintroducir sistemas retirados.
- Nunca borres IDs, entidades registradas, NBT, assets o bloques legacy sin auditar compatibilidad de partidas guardadas.
- No uses Qwen como dependencia ni detengas el trabajo esperando un modelo auxiliar.
- Para cambios de minions, lee primero el contrato y ejecuta su matriz específica completa.
- Para cualquier cliente Minecraft, utiliza GameDir desechable, quickPlay unattended y la política de pruebas; nunca el mundo personal del usuario.

## 6. Criterio de evidencia

Clasifica cada prueba como `PASS`, `FAIL`, `NOT_RUN` o `BLOCKED`. Adjunta SHA probado, comando/tarea, Java/Gradle, entorno, duración/exit code y evidencia. Una prueba de política no demuestra runtime Minecraft; un servidor headless no demuestra pantalla/render/audio/entrada del cliente. Los resultados históricos se conservan, no se reescriben para que parezcan aprobados.

## 7. Documentos de referencia

- [Herramientas y flujo de trabajo](AI-TOOLS-AND-WORKFLOW.md).
- [Arquitectura y componentes](ARCHITECTURE-AND-COMPONENTS.md).
- [Estado actual](ESTADO-ACTUAL.md).
- [Pendientes confirmados y decisiones diferidas](PENDIENTE.md).
- [Continuidad](CONTINUAR.md).
- [Inventario de análisis estático](STATIC-ANALYSIS.md).
- [Política runtime Minecraft unattended](autonomous-village/TESTING-UNATTENDED-RUNTIME.md).
- [Contrato de minions](autonomous-village/MINION-BEHAVIOR-CONTRACT.md).
- [Diseño e implementación open-world anterior](autonomous-village/2026-12-15-OPEN-WORLD-GUARDS-SKILLS-REDESIGN.md) y [evidencia de implementación](autonomous-village/2026-12-15-OPEN-WORLD-GUARDS-IMPLEMENTATION.md): contexto histórico del retiro de aldeas y desacoplamiento de guardias.
- [Nuevo diseño de asentamientos militares y guardia compañero](autonomous-village/GUARD-SETTLEMENTS-AND-COMPANION-DESIGN.md), [auditoría de Fase 0](autonomous-village/GUARD-SETTLEMENTS-PHASE-0-AUDIT-2026-12-27.md), [informe Fase 1](autonomous-village/GUARD-SETTLEMENTS-PHASE-1-WORLDGEN-2026-12-28.md), [aceptación de combate runtime 29-dic](autonomous-village/GUARD-COMBAT-RUNTIME-ACCEPTANCE-2026-12-29.md) y [bitácora](autonomous-village/GUARD-SETTLEMENTS-AND-COMPANION-IMPLEMENTATION-LOG.md): Fase 0 PASS; Fase 1 IN_PROGRESS con colocación manual, distribución algorítmica y cinco localizaciones naturales PASS; quedan distancias inter-asentamiento, terreno/biomas, exclusiones y una revisión interior con cámara no obstruida; la comparación estática del renderer aldeano/guardia y la restauración runtime del `GuardCombatGoal` tras carga natural ya son PASS; la persistencia natural 3/3 tras descarga y reapertura está PASS en semilla 42. Reclutamiento/compañero aún no implementados.
- [Auditoría/diseño SpawnProfile](autonomous-village/WORLD-GLOBAL-DIFFICULTY-AND-SPAWNPROFILE-DESIGN.md), ya corregida para reflejar el estado posterior del código.
- [Aceptación runtime del 27-dic](autonomous-village/RUNTIME-ACCEPTANCE-2026-12-27.md): cama real PASS, dificultad TCP PASS (10 checks) y ticking natural de Zombie/Vex en dos regiones distantes PASS (22 checks).
