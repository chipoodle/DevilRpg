# DEVILRPG — punto de entrada para una IA nueva

**Actualizado:** 27-dic-2026 (hora local).  
**Repositorio:** `chipoodle/DevilRpg`  
**Rama canónica:** `feature/autonomous-village`  
**Workspace de AegisDesk observado:** `/workspace`  
**Asentamientos militares (28-dic-2026):** Fase 0 PASS (GuardRuntimeIntegrationTest inicial 102 assertions; GuardContractPolicyTest 36). La ampliación headless posterior de `GuardRuntimeIntegrationTest` pasa 214 assertions: las seis entidades reales de ambas plantillas se cargan desde NBT, recuperan equipo/progresión/goal y conservan UUID/rol/puesto en otro round-trip de entidad. Fase 1 IN_PROGRESS: Jigsaw manual PASS (`template=1 structure=1 villagers=8`), contrato estático 136 assertions PASS, `random_spread` PASS (40,386 assertions, ocho semillas, 13,448 candidatos), cinco localizaciones naturales y 17 `StructureStart` serializados en tres muestras. En la cuadrícula local 5×5 de semilla 42 el gap mínimo observado entre bounding boxes vecinos fue 1,088 bloques (no es garantía global). La materialización física de ambas plantillas está PASS en copias de semilla 42: `core_spruce` (9 chunks full, 2,100 bloques no-aire) y `core_dark_oak` (4 chunks full, 2,262 no-aire). La matriz `policyTest` se ejecutó sin fallos en dos segmentos, pero el job agregado agotó 900 s y no debe rotularse como PASS. La inspección visual ya tiene capturas preliminares de fachada norte y vista elevada, pero faltan las cuatro caras/interiores y comparación de renderer. Siguen pendientes más biomas/relieves, medición 3D de solapamientos con outposts/portales/trail ruins/estructuras subterráneas, lectura runtime de GuardCombatGoal después de recarga y una prueba concluyente de combate; el JSON solo excluye aldeas. En semilla 42 ya se comprobó descarga a `entities/*.mca` y reapertura con los mismos tres UUID (`loadedFromDisk=true`). La prueba de 214 assertions es headless de entidades; la aceptación de mundo real está cubierta por la prueba de semilla 42 descrita en el informe de Fase 1. Ver `autonomous-village/GUARD-SETTLEMENTS-PHASE-0-AUDIT-2026-12-27.md`, `autonomous-village/GUARD-SETTLEMENTS-PHASE-1-WORLDGEN-2026-12-28.md` y bitácora. Cada sesión debe repetir fetch/status/compare antes de editar.  
**CI previo a esta continuación:** #35, SHA `5ae22191d0d3fea25c094775b1020e9683a455d9`, SUCCESS (27-dic-2026 UTC). Checkstyle estricto, build Gradle con `--warning-mode all` y publicación de reportes completados. Esta CI no ejecutó Minecraft; la validación runtime de esta continuación se documenta por separado y se conserva como evidencia local.

Este archivo es el punto de entrada de continuidad. No depende de memoria de chat. Lee los documentos enlazados antes de editar.

## 1. Lectura obligatoria al comenzar

1. [`/AGENTS.md`](../AGENTS.md): autorización, rama, identidad Git, preservación de datos y reglas runtime. Es el contrato de mayor prioridad para esta copia del repositorio.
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
| Asentamientos militares y guardia compañero | Existe el prototipo worldgen: estructura Jigsaw, dos plantillas y tres guardias por asentamiento. Fase 0 PASS; contratos JSON/NBT 136 assertions; random_spread PASS (40,386 assertions, 8 semillas/13,448 candidatos); 17 `StructureStart` en 3 muestras; gap local mínimo observado 1,088 bloques. Ambas plantillas materializadas en semilla 42; worldgen natural fresco y persistencia 3/3 tras descarga/reapertura PASS. La inspección visual añadió fachada norte y vista elevada de una ladera junto a un río; falta recorrer las cuatro caras, interiores y renderer vanilla/guardia. El placement solo excluye aldeas: `ExclusionZone` 1.21.1 admite un único `otherSet`; outposts, portales, trail ruins y estructuras subterráneas quedan como riesgos a medir. Conteo runtime de `GuardCombatGoal` tras recarga y prueba de combate directa siguen sin cerrar. No hay UI/reclutamiento, ownership, seguimiento, equipo administrable ni árboles de clase. | **Diseño aprobado; Fase 0 PASS; Fase 1 IN_PROGRESS.** Leer diseño, informe Fase 0/1 y bitácora |
| Dificultad por criatura | `SpawnScaleProfile` posee `threatFullHours` y `maxThreatExtraDifficulty`; la opción global `threatMaxExtraDifficulty` y su getter fueron retirados. Zombie/Vex conservan +80%. La aceptación TCP de dificultad pasó 10 checks, pero usa un snapshot one-shot (los mobs de ese escenario reportaron `aiStep=0`). Un harness runtime separado ya cerró esa brecha: dos clientes TCP en regiones a más de 3,000 bloques, Zombie y Vex por región, 120 ticks naturales por entidad, objetivos y escalado por perfil (`DISTANT_NATURAL_AI_RUNTIME PASS checks=22`). | Migración per-profile, TCP y ticking natural distante **PASS**; detalles en la aceptación runtime 27-dic |
| Sueño real en cama temporal | La persistencia mesa/cama/muebles/luces pasó en dos JVM (11 checks). Después, un cliente real con `ServerPlayer` conectado probó la interacción vanilla de noche: `SUCCESS`, `sleeping=true`, ambas mitades ocupadas (`SHELTER_BED_SLEEP_CLIENT_RUNTIME PASS checks=8`). | **CERRADO PASS**; el rechazo previo del FakePlayer ocurría antes de que el estado vanilla reflejara noche |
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
- [Nuevo diseño de asentamientos militares y guardia compañero](autonomous-village/GUARD-SETTLEMENTS-AND-COMPANION-DESIGN.md), [auditoría de Fase 0](autonomous-village/GUARD-SETTLEMENTS-PHASE-0-AUDIT-2026-12-27.md), [informe Fase 1](autonomous-village/GUARD-SETTLEMENTS-PHASE-1-WORLDGEN-2026-12-28.md) y [bitácora](autonomous-village/GUARD-SETTLEMENTS-AND-COMPANION-IMPLEMENTATION-LOG.md): Fase 0 PASS; Fase 1 IN_PROGRESS con colocación manual, distribución algorítmica y cinco localizaciones naturales PASS; quedan distancias inter-asentamiento, terreno, exclusiones y aceptación visual detallada; la persistencia natural 3/3 tras descarga y reapertura está PASS en semilla 42. Reclutamiento/compañero aún no implementados.
- [Auditoría/diseño SpawnProfile](autonomous-village/WORLD-GLOBAL-DIFFICULTY-AND-SPAWNPROFILE-DESIGN.md), ya corregida para reflejar el estado posterior del código.
- [Aceptación runtime del 27-dic](autonomous-village/RUNTIME-ACCEPTANCE-2026-12-27.md): cama real PASS, dificultad TCP PASS (10 checks) y ticking natural de Zombie/Vex en dos regiones distantes PASS (22 checks).
