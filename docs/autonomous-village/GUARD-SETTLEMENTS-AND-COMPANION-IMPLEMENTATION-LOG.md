# Bitácora de implementación — Asentamientos militares y guardia compañero

**Documento de diseño:** [GUARD-SETTLEMENTS-AND-COMPANION-DESIGN.md](GUARD-SETTLEMENTS-AND-COMPANION-DESIGN.md)  
**Estado actual:** Fase 0 PASS en compilación y contratos (102 assertions de integración headless + 36 de compatibilidad). Fase 1 tiene contrato estático PASS (136 assertions), distribución `random_spread` PASS (40,386 assertions / 8 semillas / 13,448 candidatos), colocación Jigsaw manual PASS y 17 `StructureStart` en tres muestras (cinco mundos de semillas distintas, cinco starts remotos y siete en una cuadrícula local 5×5). El gap local mínimo observado entre bounding boxes de regiones adyacentes fue 1,088 bloques. Ambas plantillas están materializadas físicamente en copias de semilla 42: `core_spruce` (9 chunks full, 2,100 bloques no-aire, 883 en categoría de abeto/accesorios) y `core_dark_oak` (4 chunks full, 2,262 no-aire, 729 en categoría de roble oscuro/accesorios). La inspección visual natural cuenta con vistas parciales sur/oeste y una vista elevada de la empalizada; norte, este e interior continúan sin aceptación por obstrucción de follaje/relieve. La comparación estática básica del renderer aldeano/guardia es PASS (modelo base y equipo); la lectura runtime del `GoalSelector` tras carga natural también es PASS (3/3 guardias con exactamente un `GuardCombatGoal` cada uno; sección 11.15). El combate runtime básico ahora es PASS para daño/muerte/progresión de espadachín y arquero en fixture controlada (aceptación 29-dic, sección 11.16 del informe Fase 1); precisión/tiempo de baja del arquero contra salud completa y combate natural con múltiples amenazas aún no están aceptados. La persistencia natural 3/3 tras descarga de chunk y reapertura del mismo mundo ya es PASS en semilla 42.  
**Rama canónica:** `feature/autonomous-village`  
**Formato:** registro cronológico. Añadir entradas; no reescribir resultados anteriores.

---

## 1. Propósito y reglas

Esta bitácora registra qué se hizo realmente para materializar el diseño, qué pruebas se ejecutaron, qué evidencia existe y qué queda pendiente.

No sustituye:
- El diseño funcional/técnico, que está en `GUARD-SETTLEMENTS-AND-COMPANION-DESIGN.md`.
- El backlog operativo, que está en `../../PENDIENTE.md`.
- El estado consolidado del proyecto, que está en `../../ESTADO-ACTUAL.md`.

### Reglas de registro

1. Una fase puede estar `NOT_STARTED`, `IN_PROGRESS`, `BLOCKED` o `COMPLETE`.
2. Un criterio de prueba puede estar `PASS`, `FAIL`, `NOT_RUN` o `BLOCKED`.
3. No declarar una fase `COMPLETE` solo por compilar o por crear las clases/recursos.
4. Cada entrada debe identificar fecha, SHA probado, archivos principales, comandos/tareas, resultados y rutas de evidencia.
5. Registrar también fallos, experimentos inválidos y correcciones; no borrar ni maquillar evidencia.
6. Al cerrar una fase, actualizar esta bitácora, `PENDIENTE.md`, `ESTADO-ACTUAL.md` y el mapa de arquitectura.
7. No avanzar a una fase posterior si quedan fallos de aceptación que afecten su contrato, salvo que estén explícitamente bloqueados y aislados.
8. Mantener el trabajo en `feature/autonomous-village`; no crear ramas ni worktrees.

## 2. Estado por fases

| Fase | Alcance | Estado | Criterio mínimo de salida |
|---|---|---|---|
| 0 | Auditoría, contratos, baseline y pruebas de caracterización | **PASS** | Auditoría, compilación, 102 assertions de integración headless y 36 de contrato de compatibilidad completados |
| 1 | Worldgen de asentamientos militares | **IN_PROGRESS** | Estructuras visibles, variadas, separadas y sin alterar aldeas vanilla; algoritmo y cinco localizaciones naturales comprobados, aún faltan distancias inter-asentamiento, terreno, exclusiones, aceptación visual y persistencia |
| 2 | Guarnición estacionada y reclutamiento | NOT_STARTED | Guardias defienden puestos; reclutamiento real y límite por jugador |
| 3 | Compañero: seguimiento, combate, persistencia y dimensiones | NOT_STARTED | Seguimiento fiable sin duplicados, pérdida o chunks forzados |
| 4 | Equipo y especializaciones Guerrero/Arquero/Mago | NOT_STARTED | Inventario seguro y tres estilos de combate distintos |
| 5 | XP, atributos y árboles de habilidades | NOT_STARTED | Progresión determinista/persistente, hitos y balance validados |
| 6 | Resurrección en asentamiento | NOT_STARTED — DISEÑO EN EVALUACIÓN | Solo iniciar tras decisión explícita del usuario |

## 3. Baseline previo a implementar

### Entrada 2026-12-27 — Diseño documentado

- **Tipo de trabajo:** documentación exclusivamente.
- **HEAD de referencia antes de esta documentación:** `580aca6e996743c657fdd9ff41ec58ec5eece6ab` (rama `feature/autonomous-village`).
- **Estado Git al iniciar:** archivos rastreados limpios; rama sincronizada con `origin/feature/autonomous-village`; archivos locales no rastreados preservados.
- **Código de gameplay modificado:** ninguno.
- **Recursos/worldgen modificados:** ninguno.
- **Build/test ejecutado en esta tarea:** no requerido; solo documentación.
- **Resultado:** diseño principal y bitácora creados; integración con documentos de continuidad/pendientes registrada en el mismo bloque documental.
- **Resurrección:** sigue en evaluación, no implementada ni aprobada como requisito cerrado.

### Estado actual de los componentes previos (contexto, no PASS nuevo)

- Existe el paquete `guard/` con identidad histórica de espadachín/arquero, equipo base, progresión histórica, navegación, combate, eventos de restauración y API `GuardService.recruit(Villager, role)`.
- La API de reclutamiento no constituye una interacción jugable: no hay menú/coste/ownership de compañero en el sistema actual.
- No hay worldgen activo de los nuevos asentamientos descritos en el diseño.
- El runtime actual no tiene un compañero con seguimiento/propietario ni los árboles Guerrero/Arquero/Mago.
- El sistema de skills del jugador y los minions tienen sus propios contratos y no deben reutilizarse para el guardia.

## 4. Plantilla para cada entrada futura

Copiar este bloque al final de la sección 5:

```markdown
### YYYY-MM-DD — Fase N: título

- **Estado:** IN_PROGRESS / BLOCKED / COMPLETE.
- **SHA inicial / SHA probado:**
- **Objetivo y alcance:**
- **Archivos de producción modificados:**
- **Recursos / registros / NBT afectados:**
- **Pruebas añadidas o modificadas:**
- **Comandos / tareas ejecutadas:**
- **Resultados:** PASS / FAIL / NOT_RUN / BLOCKED, con conteos.
- **Runtime:** mundo/GameDir desechable, servidor/cliente, dimensiones y límites probados.
- **Evidencia:** rutas de logs/reportes/capturas.
- **Riesgos y regresiones comprobados:**
- **Pendiente siguiente:**
- **Commit / publicación:**
```

No registrar un bloque como COMPLETE hasta que se hayan cumplido todos los criterios de salida del diseño y no haya regresiones conocidas.

## 5. Registro cronológico de implementación

### 2026-12-27 — Fase 0: auditoría estática inicial

- **Estado:** IN_PROGRESS (auditoría estática PASS; fase global aún no cerrada).
- **SHA inicial / SHA auditado:** `7da691f3f500bd57db77bc0202b3cc2d36e2e758`.
- **Rama / sincronización:** `feature/autonomous-village`; fetch/status/compare previos confirmaron `relation=identical`, cero divergencia.
- **Objetivo y alcance:** caracterizar el sistema de guardias actual antes de crear estructuras y modo compañero. Revisados identidad/NBT, sincronización, alta, restauración, goals, navegación, equipo, progresión, kill attribution, registros, GUI/red, recursos worldgen y tests.
- **Archivos de producción inspeccionados:** paquete `src/main/java/com/chipoodle/devilrpg/guard/` completo; `ModEntities`, `ModCapabilities`, `ModContainers`, `ModNetwork`; `CommonForgeInteractionEventSubscriber`, `GuardTradeDisplayMixin`, `GuardVillagerRenderer`, `VillagerSwingAnimSubscriber`, `GuardArcherRangePolicy`, `VillagerGuardGoal` (solo para identificar el goal legacy).
- **Recursos / registros / NBT afectados:** inspeccionados sin cambios. No hay `data/devilrpg/worldgen`; no hay nuevos StructureSet/structures/templates ni UI/payload/owner record de compañero.
- **Pruebas revisadas:** `GuardProgressionPolicyTest` (35 checks, incluye las ocho claves NBT históricas, progresión y atributos); `GuardArcherRangePolicyTest` (9 assertions); wiring de `policyTest`; políticas históricas `GuardMarchPolicyTest`/`GuardWarehouseTripPolicyTest` y `VillageGuardLoadoutPolicyTest`/`VillageGuardCombatStatsPolicyTest`. `VillagePersistenceIntegrationTest` prueba VillageSavedData, no el NBT de una entidad compañero.
- **Harnesses:** el `tools/arnes/GuardHarness.java` versionado pertenece al sistema viejo: importa VillageManager/VillageGenerator/VillagerGuardGoal y FakePlayer. No se considera harness válido del paquete productivo actual. No se encontró un harness vigente dedicado a GuardService/GuardCombatGoal + owner/companion.
- **Resultados:** auditoría estática PASS; inventario de tests PASS; Gradle `compileJava compileTestJava policyTest` NOT_RUN; nuevas caracterizaciones NOT_RUN; runtime dedicado/cliente NOT_RUN.
- **Runtime:** no se arrancó Minecraft, servidor ni cliente; no se abrió ni modificó ningún mundo.
- **Evidencia:** [informe de Fase 0](GUARD-SETTLEMENTS-PHASE-0-AUDIT-2026-12-27.md).
- **Código/recursos de gameplay modificados:** ninguno. No se añadieron tests todavía.
- **Riesgos detectados:** autoridad MOVE/LOOK compartida por GuardCombatGoal; GuardService.recruit carece de ownership/provenance/eligibility; GuardLoadout.ensureBaseline puede reemplazar el equipo/foco del companion; progresión histórica depende del máximo de AggressiveZombieSpawnProfile; no hay record de owner ni UI/red; no hay worldgen de asentamientos.
- **Pendiente siguiente:** obtener autorización para ejecutar exactamente `gradle --no-daemon compileJava compileTestJava policyTest`, Java 21, directorio `/workspace`; registrar resultado y decidir qué nuevas pruebas de caracterización C0-01..C0-07 hacen falta antes de cerrar Fase 0.
- **Commit / publicación:** `98a43607fee106ee93d1c11cd1ce173b599aabef` (`docs: audit guard companion phase zero`); push sin force completado y verificación posterior `relation=identical`, cero divergencia.

### 2026-12-27 — Fase 0: intento de baseline y bloqueo de Neoform

- **Estado:** BLOCKED. La auditoría estática permanece PASS; no se puede declarar el baseline compilado ni completar las caracterizaciones.
- **SHA probado:** `98a43607fee106ee93d1c11cd1ce173b599aabef` en `feature/autonomous-village` (el cambio respecto al SHA de inspección `7da691f3f500bd57db77bc0202b3cc2d36e2e758` fue documental).
- **Comando ejecutado:** `gradle --no-daemon compileJava compileTestJava policyTest`, Gradle Wrapper 8.8, Java 21, `/workspace`. Dos intentos con timeout 90 s y un intento autorizado con timeout 600 s.
- **Resultado:** los tres intentos finalizaron por timeout en `:createMinecraftArtifacts`, durante `decompile` ejecutado por `org.vineflower:vineflower:1.10.1`. La ejecución de 600 s corresponde al job `adc3514b-9d00-44b5-90b7-43b177c977ba`; resultado `exitCode=137`, `timedOut=true`, duración 600271 ms. No se alcanzaron `compileJava`, `compileTestJava` ni `policyTest`.
- **Diagnóstico observable:** Neoform cargó su manifest de 131 artefactos; descargas de JSON, client, server y mappings finalizaron y las tareas `mergeMappings`, `stripClient`, `extractServer`, `stripServer`, `merge` y `rename` usaron caché. El último paso anunciado fue `decompile`/Vineflower. `build/tmp/createMinecraftArtifacts/nfrt-problem-report.json` contiene `[]`, por lo que no hay un error Neoform reportado; el timeout no demuestra por sí solo OOM ni un defecto de fuente. `gradle.properties` fija `org.gradle.jvmargs=-Xmx3G`.
- **Dependencias del gate:** `policyTest` depende de `testClasses`; la compilación de tests depende de la salida principal y de los artefactos Minecraft. No es válido declarar que las pruebas puras pasaron ni reutilizar clases antiguas para saltar la preparación faltante.
- **Evidencia histórica separada:** los logs locales `build/final-compile.log` y `build/chatgpt-arcane-final-compile.log` reflejan ejecuciones Windows con `createMinecraftArtifacts UP-TO-DATE`; no validan esta ejecución Linux ni el SHA probado.
- **Cambios y runtime:** ningún archivo de gameplay, recurso, registro o mundo fue modificado. No hubo compilación, prueba de política ni arranque Minecraft atribuible a este intento.
- **Siguiente acción:** diagnosticar rendimiento/avance de Neoform `decompile` en AegisDesk Linux, considerando el volumen montado `/workspace` y la caché de artefactos; volver a ejecutar el gate completo cuando el problema esté resuelto. No cambiar código de gameplay ni desactivar el paso de artefactos como workaround.
- **Evidencia principal:** [informe de auditoría Fase 0](GUARD-SETTLEMENTS-PHASE-0-AUDIT-2026-12-27.md).

### 2026-12-27 local / 28-dic-2026 UTC — Fase 0: caracterización de guardias

- **Estado:** PASS en compilación, contratos de código y pruebas headless; smoke visual cliente del renderer vanilla sigue NOT_RUN.
- **Rama:** `feature/autonomous-village`; no se creó ninguna rama. HEAD de partida `14b41082`. Los archivos de trabajo ajenos `AppData/`, `Python/`, `mcsrc/`, los JAR locales y las texturas `texview_*.png` se conservaron sin stagear.
- **Cambios productivos sin cambio de balance:** `GuardIdentity` expone formas puras de clasificación y mapping de attachment para caracterizar el contrato 0/1/2; `GuardLoadout.ensureBaselineForRole` permite probar el mismo baseline para un rol concreto sin construir una capability de cliente; `GuardService.ensureCombatGoal` es package-scope para probar el GoalSelector real. No se cambiaron tags, roles, constantes, equipo, tiempos, ni flujo de reclutamiento.
- **Prueba de entidad real:** `GuardRuntimeIntegrationTest` crea Villagers y Monsters reales de Minecraft en el StubLevel ya existente. Verifica instalación idempotente (un solo `GuardCombatGoal`, prioridad 3, MOVE/LOOK), dos rondas de guardado/restauración NBT con UUID/roles/tags/equipo/munición, equipamiento de espadachín/arquero, exactamente 16 flechas consumibles sin reposición, preservación de mejor equipo, y atribución de una baja melee y otra por proyectil al dueño correcto. Resultado observado: `GUARD_RUNTIME_INTEGRATION_TEST: OK (70 assertions)`.
- **Contrato puro:** `GuardContractPolicyTest` fija las nueve claves NBT, roles legacy 0/1, marks sincronizados 0/1/2, valores de combate y cooldowns y la presencia del renderer vanilla delegado/mixin. Resultado observado: `GUARD_CONTRACT_POLICY_TEST: OK (36 assertions)`.
- **Build/policies:** una ejecución de caracterización terminó `BUILD SUCCESSFUL in 8m 17s`, código 0. `compileJava`, `compileTestJava` y las políticas incluidas terminaron. Neoform ya había producido el artefacto de Minecraft; esta ejecución se hizo contra el resultado preparado. `GuardContractPolicyTest` está dentro del array de `policyTest`.
- **Integración del gate:** se añadió `guardRuntimeTest` como dependencia de `policyTest`, además del `GuardContractPolicyTest` ya listado, para que la siguiente ejecución de `policyTest` compile y ejecute también el source set `villageTest`. Este wiring se modificó después del build de 8m17s y requiere una repetición del gate para validarlo de extremo a extremo.
- **Cliente:** Xvfb :90, 1280×720, Mesa llvmpipe OpenGL 4.6 fue comprobado. Se inició un cliente unattended en GameDir `build/visual-tests/game/guard-phase0-client`, con una copia de `VisualWorld` procedente de otro GameDir desechable. Al redactar esta entrada la sesión estaba STARTING y aún no había reportado `worldReady=true`; no contar como validación de render.
- **Límites:** C0-01..C0-06 están cubiertos por políticas/entidad real. C0-07 está cubierto a nivel de contrato estático; la imagen del aldeano vanilla en cliente aún requiere `worldReady=true` y captura inspeccionada. C0-08..C0-10 corresponden a fases posteriores.
- **Siguiente:** dejar terminar o diagnosticar la sesión cliente; ejecutar `compileJava compileTestJava policyTest` sin excluir `:createMinecraftArtifacts` y comprobar que queda UP-TO-DATE/termina; después iniciar la Fase 1 de worldgen usando sólo los requisitos confirmados y los valores de distribución identificados como propuesta inicial.

### 2026-12-28 — Fase 1: primera estructura militar

- **Estado:** prototipo implementado; contrato NBT/JSON PASS; colocación manual Jigsaw y aparición de seis guardias en cliente PASS; worldgen natural multisemilla y aceptación visual completa siguen pendientes.
- **Recursos:** se añadieron `worldgen/structure/military_settlement.json`, `worldgen/structure_set/military_settlements.json`, `worldgen/template_pool/military_settlement/main.json`, `tags/worldgen/biome/has_structure/military_settlement.json` y las plantillas `structure/military_settlement/core_spruce.nbt` / `core_dark_oak.nbt`.
- **Distribución inicial:** `random_spread`, linear, spacing 80, separation 40, salt 14272635 y exclusion zone explícita `minecraft:villages` / 10 chunks. Es una propuesta de baja densidad por medir, no una distancia mínima garantizada. No hay exclusión custom todavía para mansiones, puestos, monumentos u otras estructuras vanilla.
- **Biomas:** llanuras, bosques, abedules y taigas; océanos, ríos y pantanos quedan fuera del tag inicial. La lista filtra biomas pero no garantiza terreno apto.
- **Plantillas:** dimensiones 25×12×25, DataVersion 3955; variante abeto 1,089 bloques/21 estados de paleta y roble oscuro 1,087/21. Cada plantilla lleva palizada, entrada reforzada, cuatro torres, dos edificios, patio iluminado y exactamente tres aldeanos persistentes: dos espadachines y un arquero.
- **Identidad de los guardias:** las entidades NBT escriben los datos del mod bajo `NeoForgeData` (marcador `DevilRpgGuardia`, rol `DevilRpgGuardiaTipo` y puesto `DevilRpgGuardiaPuesto`). Se confirmó que ésa es la envoltura real de NeoForge 21.1.249; `ForgeData` era un supuesto incorrecto y no se usa.
- **Tests:** `MilitarySettlementWorldgenContractTest` terminó `MILITARY_SETTLEMENT_WORLDGEN_TEST: OK (124 assertions)`. `GuardRuntimeIntegrationTest` carga los seis NBT reales de ambas plantillas por `EntityType.create`; `GUARD_RUNTIME_INTEGRATION_TEST: OK (102 assertions)`. El contrato de compatibilidad se mantiene en 36 assertions. El gate agregado completo `policyTest` terminó `BUILD SUCCESSFUL in 6m 18s`, con las dos nuevas tareas dependientes y todas las políticas antiguas PASS.
- **Gate:** `policyTest` depende de `guardRuntimeTest` y `militarySettlementWorldgenContractTest`. El gate agregado completo pasó el 28-dic-2026: `BUILD SUCCESSFUL in 6m 18s`, 7 tareas (3 ejecutadas, 4 UP-TO-DATE), sin fallos en la matriz histórica ni en los dos tests nuevos.
- **AegisDesk:** la salida de `processResources` se redirigió a `/tmp/aegisdesk-build-output/devilrpg/resources/main` cuando el Gradle home pertenece a AegisDesk o a su cliente visual. Esto evita que Gradle intente asignar el modo POSIX 0777 al directorio `assets` sobre el montaje Windows-backed de `/workspace`. Los recursos fuente no se mueven.
- **Cliente desechable / colocación runtime:** sesión `d2e3c865-2a0c-42fe-bd39-be6767ce32b2` llegó a `worldReady=true`, `integratedServerStarted=true` y `playerJoinedGame=true` en Xvfb :90 / llvmpipe. El datapack de diagnóstico registró `WORLDGEN: template=1 structure=1 villagers=8`; etiquetas persistidas `drpg_template_success`, `drpg_structure_success`, `drpg_probe_generated_villagers_seen`, `drpg_probe_guard_seen` y `drpg_probe_vanilla_seen`. La cuenta es consistente con dos aldeanos de control más los tres guardias de cada colocación. La captura `build/visual-tests/captures/guard-phase1-entity-probe/phase1-entities-live-check-20261228-063308-019-b353548b.png` muestra el asentamiento en juego y un guardia equipado. Runtime de colocación manual + instanciación de los seis aldeanos: PASS. La sesión se detuvo preservando el mundo de laboratorio. La generación natural multisemilla y la inspección diurna/terreno siguen NOT_RUN.
- **Próximo:** ampliar la muestra natural; medir distancias entre ubicaciones encontradas (no solo candidatos), probar biomas/relieve y exclusiones de estructuras vanilla distintas de aldeas. Completar inspección visual diurna, comparación de renderer vanilla/guardia y guardado/reapertura con recarga real de chunks. No iniciar Fase 2 hasta cerrar esos criterios.

### 2026-12-28 — Fase 1: distribución y localización natural preliminar

- **Estado:** IN_PROGRESS. El algoritmo de distribución y cinco localizaciones naturales están PASS; la aceptación del worldgen no está cerrada.
- **SHA de referencia:** HEAD `14b41082` en `feature/autonomous-village` al inicio de esta continuación. Los cambios locales previos se conservaron.
- **Prueba de placement:** `gradle --no-daemon militarySettlementPlacementDistributionTest`, Java 21 / Gradle Wrapper 8.8; `BUILD SUCCESSFUL in 2m 52s`; `MILITARY_SETTLEMENT_PLACEMENT_DISTRIBUTION_TEST: OK (40,386 assertions, 13,448 real placement candidates, 8 seeds, minNeighborDistanceChunks=41.0)`. Cubre el algoritmo real `RandomSpreadStructurePlacement`, determinismo y variación; no crea terreno ni prueba por sí sola `StructureStart` generado.
- **Worldgen natural:** cinco mundos desechables informaron localización natural por `LocateCommand`: semilla `987654321` (`locate_success=1`), `20261228` (`locate_distance_chunks=497`, es decir, 497 bloques), `123456789` (`locate_success=1`), `42` (`locate_distance_chunks=1767`, es decir, 1,767 bloques) y `20261229` (`locate_distance_chunks=416`, es decir, 416 bloques). `/locate structure` devuelve distancias horizontales en bloques; el nombre `locate_distance_chunks` de las sondas fue un error de etiqueta que ya se corrigió en el helper para pruebas futuras. Para `123456789` se copió el mundo original a `settlement-natural-seed-1-reprobe` y se reparó únicamente la sonda del datapack en esa copia; el `level.dat` confirmó la semilla original y el mundo fuente quedó intacto. Para `42` y `20261229`, los respectivos `level.dat` confirmaron las semillas exactas. Las distancias reportadas se miden desde el spawn hasta el asentamiento más cercano localizado: no son medidas entre asentamientos. Logs de sesión y GameDirs quedaron bajo `build/visual-tests/...`; semilla `20261229` también tiene `logs/latest.log` y captura `seed5-after-locate-window-20261228-084742-580-20ac98ce.png`.
- **Matriz de políticas:** el job `policyTest` alcanzó los tests nuevos y parte del array histórico, pero la invocación completa agotó 900 s (exit 137); no registrar ese único comando como PASS. Las 42 clases restantes se ejecutaron por separado con `policyTestRemainder`, Java 21, tarea temporal definida por init script en `build/tmp`; `BUILD SUCCESSFUL in 2m 23s`. Junto con los resultados emitidos antes del timeout, todas las clases enumeradas se ejecutaron sin fallos, divididas en dos ejecuciones. No se versiona el init script.
- **Pendientes que mantienen la fase abierta:** ampliar la muestra a más semillas y medir distancias entre estructuras aceptadas del mismo mundo (las distancias ya registradas son solo desde spawn); terreno, biomas y solapamiento con estructuras vanilla mayores; inspección visual diurna y comparación renderer; save/reload y restauración de identidad/equipo/goal tras cargar chunks.
- **Siguiente:** cerrar esos criterios de Fase 1 antes de empezar reclutamiento, companion o progresión del guardia. Resurrección continúa fuera de alcance hasta confirmación expresa.

### 2026-12-28 — Fase 1: vecindad local y materialización de ambas plantillas

- **Estado:** Fase 1 continúa IN_PROGRESS. Se completó evidencia de colocación física para las dos variantes en mundos de prueba independientes; no se cierra la aceptación de terreno ni visual.
- **Distribución:** la prueba permanente ahora incluye ocho semillas (añadida `20261229`) y pasó `MILITARY_SETTLEMENT_PLACEMENT_DISTRIBUTION_TEST: OK (40,386 assertions, 13,448 real placement candidates, minNeighborDistanceChunks=41.0)`; `BUILD SUCCESSFUL in 2m 52s`.
- **Muestra de starts:** los `.mca` confirman 17 instancias de `StructureStart`: cinco en cinco mundos con semillas independientes, cinco en la prueba multipunto remota y siete en la cuadrícula local 5×5 de semilla 42. En la cuadrícula, la pareja más cercana ocupa regiones `random_spread` adyacentes y sus bounding boxes tienen un gap horizontal de **1,088 bloques**. Es un mínimo observado en esa muestra, no un mínimo global.
- **Vanilla:** en semilla `20261228` se compararon bounding boxes de la pieza militar y una aldea taiga, trial chamber y pillager outpost. Los gaps observados fueron 313, 371 y 530 bloques respectivamente; no hubo intersección en esa semilla. No generalizar como garantía de exclusión global.
- **Materialización `core_spruce`:** copia `settlement-natural-seed-4-materialize` de semilla 42; se forzaron nueve chunks que cubren bbox x[-1208,-1184], z[1288,1312]. Tras guardar/cerrar, 9/9 chunks eran `minecraft:full` y tenían Heightmaps; el volumen de la pieza leyó 7,500 posiciones, 2,100 no-aire y 883 bloques en categoría `spruce_*`/barriles/faroles. Superficie en 625 columnas: Y=63..78 (media 66.81).
- **Materialización `core_dark_oak`:** copia `settlement-natural-seed-4-darkoak-materialize` de semilla 42; se forzaron los cuatro chunks de bbox x[2912,2936], z[-3696,-3672]. Tras guardar/cerrar, 4/4 chunks eran `minecraft:full` con Heightmaps; el volumen leyó 7,500 posiciones, 2,262 no-aire y 729 bloques en categoría `dark_oak_*`/barriles/faroles. Bloques distintivos: `dark_oak_log=456`, `dark_oak_planks=238`, `dark_oak_stairs=20`, `dark_oak_fence_gate=2`, además de barriles, faroles, vidrio, puertas y vallas. Superficie en 625 columnas: Y=72..87 (media 76.67).
- **Inspección visual:** `build/visual-tests/captures/settlement-natural-seed-4-materialized-view/settlement-materialized-facing-view-20261228-094236-517-a52a1614.png` muestra la pieza `core_spruce` materializada en un entorno costero con bosque. La cámara estaba elevada y a distancia; prueba presencia/volumen, no aceptación visual detallada.
- **Gates:** compilación `compileJava compileTestJava` PASS en 38s. Checkstyle del source set `test`: 138 archivos y cero errores. `lint` global permanece NOT_CERTIFIED porque `checkstyleMain` se atascó recorriendo el montaje; `policyTest` agregado agotó 900s, aunque la matriz se completó sin fallos en dos segmentos.
- **Pendientes:** revisar ambas plantillas a nivel de suelo y desde las cuatro caras, interiores e iluminación diurna; comparar renderer guardia/aldeano vanilla; ampliar biomas/relieve y medir solapamientos con más estructuras vanilla. El ciclo natural de guardias 3/3 —descarga a Anvil, reapertura y `loadedFromDisk=true` para los mismos UUID— ya pasó en semilla 42; repetir en más semillas/biomas queda como cobertura adicional, no como bloqueo de persistencia básica. Reclutamiento/companion Fases 2/3 y resurrección permanecen fuera de esta fase.

### 2026-12-28 — Fase 1: sondas adicionales de persistencia (NO CONCLUYENTE)

- Se ejecutó un `/place template` directo de `core_dark_oak` después de forzar los chunks en una copia de semilla 42. La estructura de bloques quedó escrita (4 chunks full, 1,074 no-aire en el volumen, incluidos dos marcadores de diagnóstico), pero el archivo `entities/` no conservó guardias. Esto valida bloques de esa orden de colocación, no la inserción de entidades por Jigsaw.
- Se preparó una segunda copia para tres órdenes `/place structure devilrpg:military_settlement`. La función `natural_probe_save` no cargó, la sonda no guardó salidas válidas de retorno y las tres cajas no tuvieron bloques ni entidades tras el cierre. Resultado: **NO CONCLUYENTE**; no es evidencia suficiente para declarar defectuoso el worldgen.
- La aceptación manual Jigsaw previa (`template=1 structure=1 villagers=8`) seguía PASS en vivo. En el momento de esta sonda la persistencia después de guardar/reabrir aún estaba abierta; esa conclusión histórica quedó superada por la prueba natural de 3/3 guardias guardados en Anvil y cargados con `loadedFromDisk=true` al reabrir el mismo mundo, documentada en la entrada posterior «Persistencia natural de guardias: chunk unload + world reopen».
- Se reejecutó la prueba permanente `gradle --no-daemon militarySettlementPlacementDistributionTest` con Java 21: **PASS**, `BUILD SUCCESSFUL in 1m 14s`, 40,386 assertions, 13,448 candidatos reales, ocho semillas y mínimo observado de 41 chunks entre candidatos vecinos.
- GameDirs/sondas desechables: `build/visual-tests/game/settlement-darkoak-load-place-forced` y `build/visual-tests/game/settlement-darkoak-place-structure`; logs bajo `build/visual-tests/logs/`. No se modificó ninguna plantilla o recurso del mod durante estas sondas.

### 2026-12-28 — Fase 1: ampliación del round-trip NBT de guardias (PASS headless)

- Se amplió `GuardRuntimeIntegrationTest` para que las seis entidades de los NBT reales de `core_spruce` y `core_dark_oak` pasen por restauración de runtime, serialización NBT y recreación de `Villager` con `EntityType.create`.
- La prueba verifica identidad/rol/puesto, persistencia requerida, armadura, arma de su rol, UUID estable, `GuardCombatGoal` único pese a instalaciones repetidas y marcador de dotación/flechas finitas del arquero.
- Comando: `gradle --no-daemon guardRuntimeTest`, Java 21 / Gradle Wrapper 8.8. Resultado final: **PASS**, `GUARD_RUNTIME_INTEGRATION_TEST: OK (214 assertions)`, `BUILD SUCCESSFUL in 1m 35s`, exit 0. `compileVillageTestJava` también finalizó correctamente. `gradle --no-daemon checkstyleVillageTest` pasó; su XML enumera ambos archivos del source set sin violaciones.
- Una primera pasada falló por el propio harness al consultar una attachment Deferred no enlazada en `StubLevel`; se corrigió la prueba para leer el rol NBT y usar el seam `ensureBaselineForRole`, sin alterar producción. La segunda ejecución pasó completa.
- **Alcance estricto:** es una prueba headless de entidades y round-trip NBT; no sustituye la prueba separada de mundo real. La persistencia natural en `.mca` y la restauración vía `EntityJoinLevelEvent` se cerraron después en semilla 42 (véase la entrada «Persistencia natural de guardias: chunk unload + world reopen»). La comparación visual y la repetición en más biomas/semillas siguen pendientes. No iniciar Fase 2/compañero ni resurrección por este resultado.

### 2026-12-28 — Persistencia natural de guardias: chunk unload + world reopen (PASS)

- **GameDir:** `build/visual-tests/game/settlement-natural-seed-4-guard-save-unload`; mundo `VisualWorld`; copia desechable de semilla 42 con la región natural del `StructureStart` regenerada.
- **Primera sesión:** `eed93e54-d552-4079-be18-fcd00f654af7`; log `build/visual-tests/logs/settlement-natural-seed-4-guard-save-unload/run-1.log`.
- **Reapertura:** `6dac7507-3c67-458a-b4b5-e6ccb8cdf98a`; log `build/visual-tests/logs/settlement-natural-seed-4-guard-save-unload/reopen-run-2.log`.
- La primera sesión generó tres guardias por worldgen natural (`villagers96=3 guards96=3`). La traza temporal confirmó para los tres `loadedFromDisk=false`, `canceled=false`, `removed=false`, `shouldBeSaved=true`, `alive=true`, `passenger=false`, `vehicle=false` y `PersistenceRequired=true`.
- La sonda teletransportó al jugador fuera del asentamiento y ejecutó `forceload remove 2880 -3728 2976 -3632`. Después de descargar el chunk, el parser MCA/NBT inspeccionó `saves/VisualWorld/entities/r.5.-8.mca` y encontró `chunks=20 rootEntityListEntries=47 villagers=3 bytes=86990`.
- Los tres registros guardados:

| UUID en MCA | Puesto / rol | Posición | Equipo e inventario |
|---|---|---|---|
| `[I;-1623930841,131547308,-1850194918,-1628210408]` | 0 / espadachín | `(2922.5,72,-3683.5)` | Armadura de cuero completa, espada de madera y escudo |
| `[I;-70103982,-603960076,-1655926975,-830500613]` | 1 / arquero | `(2926.5,72,-3683.5)` | Armadura completa, arco y 16 flechas |
| `[I;379583011,-632797533,-1456571839,1294634369]` | 2 / espadachín | `(2924.5,72,-3677.5)` | Armadura de cuero completa, espada de madera y escudo |

- **Reapertura del mismo mundo:** no se eliminaron archivos `region`, `entities` ni `poi`, y no se ejecutó ningún comando de colocación de plantilla. La traza de `EntityJoinLevelEvent` detectó:
  - `9f34c827-07d7-40ac-91b8-441a9ef37b18 loadedFromDisk=true`
  - `fbd24c52-dc00-4cf4-9d4c-8f41ce7f90fb loadedFromDisk=true`
  - `169ffa23-da48-46a3-a92e-7a414d2a8d81 loadedFromDisk=true`
- Esos UUID estándar corresponden, en ese orden, a los tres arreglos de UUID de la tabla MCA. La sonda tras reabrir volvió a devolver `villagers96=3 guards96=3`, conservando puestos, roles, armadura y armas; el arquero mantuvo sus 16 flechas.
- **Resultado:** 3/3 guardias naturales escritos en Anvil y los mismos 3/3 cargados desde disco después de reabrir el mismo mundo. No se regeneró la estructura ni se colocaron entidades manualmente.
- El runner de primera sesión finalizó por `AUTO_STOPPED` (exit 143); el chunk ya había escrito sus entidades al descargarse. El criterio de round-trip se apoya en la inspección MCA posterior a la descarga y en las tres señales explícitas `loadedFromDisk=true` de la reapertura, no en asumir un mensaje de cierre `All chunks are saved`.
- **Gate final tras retirar la traza temporal:** `gradle --no-daemon guardRuntimeTest militarySettlementWorldgenContractTest checkstyleTest`, Java 21 / Gradle 8.8: **PASS**, `GUARD_RUNTIME_INTEGRATION_TEST: OK (214 assertions)`, `MILITARY_SETTLEMENT_WORLDGEN_TEST: OK (136 assertions)`, `checkstyleTest UP-TO-DATE` (la ejecución standalone anterior ya había pasado), `BUILD SUCCESSFUL in 1m 11s`.
- En el GameDir desechable, el datapack aplicó `NoAI:1b` e `Invulnerable:1b` durante el ciclo de descarga para aislar la persistencia frente al combate/spawns; esas banderas **no** son parte de los recursos ni del comportamiento productivo. El test acredita save/load, no combate activo después de reabrir.
- La traza `GUARD-PERSIST-DIAG` usada para esta investigación ya se retiró de `GuardRuntimeEvents`; el código productivo conserva solo sus listeners normales. Repetir la aceptación natural en más semillas/biomas y completar la revisión visual sigue pendiente. No iniciar Fase 2/compañero ni resurrección por este resultado.
 
### 2026-12-28 — Fase 1: inspección visual, ciclo de arranque Linux y auditoría de exclusiones

- **Rama/SHA:** feature/autonomous-village, HEAD 5d924a86. Antes y después de las pruebas: diff staged/unstaged vacío; los archivos no rastreados del usuario se preservaron. No hubo cambios de código productivo.
- **Sesiones visuales:** 919739ef-d144-4259-b82a-0bd01daf0d45 (natural-view) y 3d68e3b0-8024-4799-b0df-60292d83209f (natural-audit), con GameDirs desechables y worldReady=true. Se guardaron capturas de fachada norte y vista elevada en build/visual-tests/captures/phase1-natural-audit-20261229-c/.
- **Escaneo del mundo abierto:** villagers96=3 guards96=3. Se reconocieron dos espadachines y un arquero, con puestos 0/1/2, armadura completa, espada/escudo o arco y 16 flechas. El log de modloading confirmó que GuardRuntimeEvents se suscribe al bus de eventos del juego. La prueba no leyó GoalSelector; la reinstalación runtime del Goal sigue sin observación directa en este mundo.
- **Combate:** dos zombis de sonda creados junto a guardias ya no estaban al medir después de 180 ticks (Health=-1). No se registró daño/cause of death, así que el resultado es NO CONCLUYENTE; no se usa como aceptación de combate.
- **Visual:** la vista elevada muestra el asentamiento en una ladera junto a un río; el relieve y la vegetación ocultan parte de la huella. La fachada norte es visible. La cara opuesta cayó dentro del terreno y las vistas oeste/este no se capturaron correctamente. Interiores y renderer comparativo siguen pendientes.
- **Exclusiones:** el placement productivo declara solo exclusion_zone -> minecraft:villages (10 chunks). La API 1.21.1 StructurePlacement.ExclusionZone tiene solo otherSet/chunkCount; no admite una lista de sets. Candidatos de solapamiento: pillager_outposts en plains/taiga, ruined_portals en bosque/taiga/plains/sunflower plains y trail_ruins en taiga/old-growth birch/old-growth taigas; además, trial chambers, strongholds y mineshafts pueden cruzar volúmenes subterráneos. La muestra 20261228 tuvo gaps de 313/371/530 bloques respecto a una aldea, trial chamber y outpost; la cuadrícula semilla 42 no encontró starts vanilla en 855 chunks. Son muestras negativas, no garantía global.
- **Decisión:** mantener exclusión de aldeas, no inventar JSON de múltiples exclusion_zone y no introducir placement custom sin evidencia de colisiones reales. Fase 1 sigue IN_PROGRESS.
- **Operación segura:** el cliente tardó aproximadamente 3m19s en llegar a worldReady bajo Xvfb/llvmpipe; OSHI enumeró /sys/devices/system/cpu. Aparecieron avisos de 48/82 ticks de retraso y errores no fatales de narrador/OpenAL. Cada sesión se detuvo manualmente y luego AegisDesk indicó READY, sin display activo ni procesos huérfanos. No hay registros OOM/kernel para explicar la caída anterior de Docker; no atribuirle una causa no observada.
- **Siguiente:** ampliar bbox de StructureStart vanilla/militares en más semillas y biomas, obtener captura limpia de las cuatro caras/interior y renderer vanilla/guardia, y añadir una lectura runtime directa de la cantidad de GuardCombatGoal tras cargar guardias. No iniciar Fase 2, reclutamiento o resurrección.

### 2026-12-29 — Fase 1: intentos de comparación visual vanilla/guardia (BLOCKED)

- **Objetivo:** capturar en una misma escena un aldeano vanilla y un guardia DevilRPG estáticos, con mismo tipo/profesión base, luz diurna y cámara externa.
- **Sesión 8df33e94-53f3-4cd2-bb5f-20e40fc3c03d:** alcanzó worldReady=true e inició el servidor integrado, pero el fixture antiguo colocó al jugador en (-6.5,-60,-6.5), dentro de una estructura subterránea de prueba. La captura phase1-renderer-comparison-20261229-a/phase1-renderer-after-world-login-20261229-012511-611-806d3120.png muestra un recinto oscuro; no permite comparar ambos renderers. Se clasifica BLOCKED/FIXTURE, no FAIL del mod.
- **Sesiones 6419a794-cea9-4c7c-be51-14e0b19057fd, 846df053-67ac-423a-9f3e-f14cc342dbeb, 33dcaed3-be76-4bc0-b1d3-db0189f4c106 y 9e42afe1-2f5a-469b-bd9b-5ac536e1d892:** se iniciaron con GameDirs desechables, pero quedaron en STARTING. Dos llegaron a createMinecraftArtifacts/compileJava UP-TO-DATE y todas llegaron a anunciar daemon single-use; ninguna alcanzó runClient, worldReady o login. Se detuvieron individualmente con stop_minecraft_visual_test, sin error del juego; clasificación BLOCKED/RUNNER.
- **Fixture controlado preparado solo bajo build/visual-tests/game/guard-phase1-template/saves/VisualWorld:** la función temporal ahora crea una plataforma de andesita con tiempo despejado y coloca un aldeano vanilla a la izquierda y uno con NeoForgeData.DevilRpgGuardia a la derecha; ambos usan el mismo tipo/profesión, NoAI y PersistenceRequired. No se modificó fuente Java, recursos productivos ni ningún mundo original. La ejecución que debía probarlo (session 9e42afe1...) se detuvo antes de arrancar el cliente; el fixture no tiene resultado runtime todavía.
- **Cierre:** las sesiones de renderer quedaron STOPPED, el display está inactivo, orphanProcesses=[] y AegisDesk=READY. La comparación vanilla/guardia sigue NOT_RUN/INCONCLUSIVE; no inferir fallo de renderer ni cerrar el criterio.
- **Siguiente:** repetir la fixture pequeña cuando el runner Gradle de AegisDesk esté iniciando normalmente; después completar fachadas/interiores y leer directamente el GoalSelector tras recarga. Mantener Fase 1 IN_PROGRESS; no avanzar a reclutamiento/compañero.

 
### 2026-12-29 — Diseño de munición y árboles de especialización (sin implementación)

- **Fuente:** nueva decisión de diseño solicitada y aceptada por el usuario en esta sesión; especificación ampliada en GUARD-SETTLEMENTS-AND-COMPANION-DESIGN.md, secciones 8.2 y 9.2–9.5.
- **Munición:** arqueros de guarnición dispararán flechas normales ilimitadas sin producir stacks/drops. Al reclutarse, pasan a inventario finito y slot de carcaj administrable; propuesta inicial de dotación de hasta 64 flechas totales. Carcaj etéreo se propone como una de dos opciones mutuamente excluyentes del hito nivel 6 y da infinitas solo flechas normales. Tipped/spectral/custom arrows siempre se consumen.
- **Código actual verificado:** GuardCombatGoal detiene el combate a distancia cuando countArrows<=0 y consume una flecha por disparo. GuardLoadout.ensureBaseline dota 16 flechas una sola vez; GuardLoadout.provisionRecruit prepara hasta 64, pero GuardService.recruit aún no tiene UI/caller de reclutamiento activo. No se cambió este código.
- **Árboles:** se concretaron cuatro hitos (niveles 1/3/6/9) con dos elecciones excluyentes por hito para Guerrero (tanque/control), Arquero (daño sostenido/precisión/autonomía de munición) y Mago (ráfaga/control/soporte con maná propio). Las cifras y cooldowns son presets para balance, no constantes definitivas.
- **Balance:** Guerrero obtiene resistencia/intercepción pero requiere proximidad; Arquero obtiene alcance y sostenimiento pero tiene menor defensa y Carcaj etéreo ocupa la elección de nivel 6; Mago obtiene daño de ráfaga/control/soporte pero limita su frecuencia mediante 100 de maná y regeneración gradual propuesta.
- **Estado:** propuesta documentada, no implementada. No se modificó código, NBT, assets, menú ni registro de skills. No iniciar Fase 2/4/5 ni resurrección. Primero cerrar la aceptación pendiente de Fase 1 (worldgen, exclusiones, visuales, renderer y GoalSelector tras recarga).

### 2026-12-29 — Fase 1: comparación renderer vanilla/guardia y bloqueo del runner (BLOCKED)

- **Sesión 8df33e94-53f3-4cd2-bb5f-20e40fc3c03d:** Minecraft 1.21.1 / NeoForge 21.1.249, Java 21, LWJGL 3.3.3+5, Xvfb 1280×720/llvmpipe. Alcanzó worldReady=true y playerJoinedGame=true; la captura phase1-renderer-comparison-20261229-a/phase1-renderer-after-world-login-20261229-012511-611-806d3120.png muestra una habitación oscura. El playerdata/fixture colocó al jugador en (-6.5,-60,-6.5), por lo que el probe relativo quedó subterráneo y no se ve el par de aldeanos; resultado BLOCKED/FIXTURE, sin juicio sobre el renderer.
- **Sesiones 6419a794-cea9-4c7c-be51-14e0b19057fd, 846df053-67ac-423a-9f3e-f14cc342dbeb, 33dcaed3-be76-4bc0-b1d3-db0189f4c106 y 9e42afe1-2f5a-469b-bd9b-5ac536e1d892:** no alcanzaron runClient. Los logs solo muestran el arranque del daemon Gradle single-use; dos llegaron a createMinecraftArtifacts y compileJava UP-TO-DATE, luego fueron cerradas. No hay log de cliente, worldReady ni excepción del mod. Se clasifican BLOCKED/RUNNER.
- **Fixture de comparación:** el datapack no versionado bajo build/visual-tests/game/guard-phase1-template se preparó para crear una plataforma de andesita a daylight con dos aldeanos estáticos y equivalentes en base: uno vanilla y otro con tags NBT de guardia. La escena vive solo en el GameDir de prueba; no se editó producción. No llegó a ejecutarse en cliente.
- **Limpieza:** todas las sesiones están STOPPED con exit 143 tras stop_minecraft_visual_test. AegisDesk respondió READY, displayActive=false, orphanProcesses=[]. Errores conocidos de narrador/OpenAL solo aparecieron en la sesión que alcanzó el cliente; no fueron la causa de los bloqueos del runner.
- **Resultado global:** no hay PASS comparativo del renderer y tampoco fallo demostrado del renderer. El criterio sigue NOT_RUN/BLOCKED; no cambiar estado a FAIL. Fase 1 continúa IN_PROGRESS.
- **Siguiente en ese momento:** resolver el arranque del runner y repetir la escena mínima; no iniciar reclutamiento ni Fase 2/3.

### 2026-12-29 — Fase 1: comparación estática básica de renderer vanilla/guardia (PASS)

- **Sesión:** `c18df220-de7f-4e23-8c17-46c559639ea1`; Minecraft 1.21.1 / NeoForge 21.1.249, Java 21, LWJGL 3.3.3+5, Xvfb 1280×720 / llvmpipe. `worldReady=true`, `integratedServerStarted=true`, `playerJoinedGame=true`.
- **Fixture:** GameDir desechable `build/visual-tests/game/phase1-renderer-comparison-20261229-i`; la función de setup coloca el jugador en cámara externa y crea una plataforma aislada a x=120..136, z=112..136, y=99. Se invocan dos aldeanos de mismo `VillagerData` y `NoAI`: uno vanilla (`devilrpg_guard_renderer_vanilla`) y uno marcado como guardia espadachín (`DevilRpgGuardia=1`, tipo 0, puesto 0) con armadura de cuero, espada de madera y escudo.
- **Resultado del probe:** `[RENDERER PROBE RESULT] vanilla=1 guard=1`; ambos selectores encontraron una entidad. El resultado aparece en `build/visual-tests/game/phase1-renderer-comparison-20261229-i/logs/latest.log`.
- **Captura:** `build/visual-tests/captures/phase1-renderer-comparison-20261229-i/phase1-vanilla-vs-guard-renderer-clear-area-20261229-020035-880-e767953e.png`; SHA-256 `cb3b2c169ffc0d20b3a537d7db26d11070918c40353ec2ffe349a2269d6bad5a`.
- **Inspección:** ambos modelos aparecen completos y lado a lado. El guardia conserva la silueta del aldeano vanilla; el equipo (armadura, espada y escudo) se dibuja correctamente encima. **PASS limitado a paridad estática básica y render de equipo.** No cubre animaciones de caminar/atacar/bloquear, rotación de combate ni todos los tipos/profesiones, y no acepta la estructura visual.
- **Cierre:** `stop_minecraft_visual_test` devolvió `STOPPED`/exit 143; AegisDesk `READY`, `displayActive=false`, `orphanProcesses=[]`. Audio no disponible (`libflite`/OpenAL) no afectó la imagen.
- **Siguiente:** completar las cuatro caras e interiores de ambas estructuras, añadir prueba de poses/animaciones de combate si el renderer recibe una regresión, ampliar biomas/solapamientos y leer directamente `GoalSelector` tras recarga natural. La comparación estática de renderer ya no bloquea Fase 1; la fase sigue IN_PROGRESS por los demás criterios. No iniciar Fase 2/compañero.

### 2026-12-29 — Fase 1: inspección exterior parcial de asentamiento natural (PASS parcial)

- **Sesión elevada:** `69b757ba-8b1c-4340-aaa5-1336d7cebcd1`, GameDir `build/visual-tests/game/phase1-overview-final-20261229-a`, `worldReady=true`. En una copia de semilla 42 se quitaron solo bloques del tag `#minecraft:leaves` en el volumen de observación; la estructura, el relieve y el mundo original no se editaron.
- **Captura elevada aceptada:** `build/visual-tests/captures/phase1-overview-final-20261229-a/phase1-settlement-overhead-cleared-20261229-022220-012-5b4420d0.png`, SHA-256 `0a2fe871a300d3bb8202e24773c68d13038184aab3401fe41c78f3b539c12641`. Se distingue la empalizada rectangular, torres/volúmenes de madera en esquinas y edificios internos sobre una loma/península entre cursos de agua.
- **Sesión de fachadas:** `ac66fb72-77d8-42e3-9a7f-734897a4b2f9`, GameDir `build/visual-tests/game/phase1-four-side-visual-20261229-c`, MC 1.21.1 / NeoForge 21.1.249, Java 21, Xvfb 1280×720 / llvmpipe, `worldReady=true`. El datapack recorrió las orientaciones cada 400 ticks (20 s) con jugador espectador y sin forceload.
- **Sur — PASS parcial:** `build/visual-tests/captures/phase1-four-side-visual-20261229-c/phase1-settlement-south-close-20261229-022617-178-91fce9f1.png`, SHA-256 `d51b013ad8c956974640237283fcf379c08d19b7aa2a74847f2f8a59d3ff28ee3`. El marcador visible fue `south-close`. Se distingue el frente/volumen de madera, entrada y parte de la empalizada; aún hay hojas en el borde superior y perímetro.
- **Oeste — PASS parcial:** archivo `build/visual-tests/captures/phase1-four-side-visual-20261229-c/phase1-settlement-north-close-20261229-022654-081-f804af29.png`, SHA-256 `bd9ede89d40d33ebea5fa6237f1a047ca40665df8e193b008a2938647e4c7896`. Aunque el nombre del archivo indica north, el overlay/log visible al capturar correspondía a `west-close`; clasificar el contenido como vista oeste. Muestra lateral de empalizada/torre y el relieve de la montaña.
- **Este y vista elevada de la pasada lenta — NOT_ACCEPTED:** `phase1-settlement-east-close-20261229-022737-368-4ffa0ec2.png` se capturó cuando el marcador ya había pasado a `overview-close`, y la imagen quedó obstruida por hojas. La captura de interior `phase1-settlement-interior-cleared-20261229-022822-555-521f0941.png` también quedó bajo el follaje y no muestra un interior legible. No declarar north/east/interior PASS.
- La primera pasada automática `de3dd6da-27ba-441e-9e40-5bd1bf09ba13` ejecutó marcadores, pero la cámara se capturó tarde y las imágenes mostraron bosque/ladera. La pasada lenta confirmó dos fachadas parciales útiles y que la obstrucción persiste en north/east/interior aun tras despejar hojas en los corredores de prueba.
- **Cierre:** sesión `STOPPED`/exit 143 por stop controlado; AegisDesk `READY`, `displayActive=false`, `orphanProcesses=[]`. Audio no disponible (libflite/OpenAL) no afectó la imagen. Fase 1 sigue IN_PROGRESS; faltan vista norte, este, interior, revisión de variante core_spruce en otro bioma/relieve y solapamientos vanilla. La lectura runtime de GoalSelector tras recarga natural quedaría cerrada posteriormente en la entrada 2026-12-29 de la sección 11.15 del informe de Fase 1. No iniciar Fase 2/compañero.

### 2026-12-29 — Fase 1: inspección visual natural sur/oeste y vista elevada (PASS parcial)

- **Sesión de vista elevada:** `69b757ba-8b1c-4340-aaa5-1336d7cebcd1`, GameDir `build/visual-tests/game/phase1-overview-final-20261229-a`, `worldReady=true`. Captura `build/visual-tests/captures/phase1-overview-final-20261229-a/phase1-settlement-overhead-cleared-20261229-022220-012-5b4420d0.png`, SHA-256 `0a2fe871a300d3bb8202e24773c68d13038184aab3401fe41c78f3b539c12641`: se distingue la empalizada rectangular, torres/volúmenes de madera en las esquinas y edificios internos sobre una loma/península entre cursos de agua.
- **Sesión de vistas cercanas:** `ac66fb72-77d8-42e3-9a7f-734897a4b2f9`, GameDir `build/visual-tests/game/phase1-four-side-visual-20261229-c`, `worldReady=true`, Minecraft 1.21.1 / NeoForge 21.1.249, Java 21, Xvfb 1280×720 / llvmpipe. El datapack eliminó solo bloques del tag `#minecraft:leaves` en corredores de la copia desechable y mantuvo el jugador en espectador; no hubo forceload adicional ni modificaciones al mundo original.
- **Sur — PASS parcial:** `phase1-settlement-south-close-20261229-022617-178-91fce9f1.png`, SHA-256 `d51b013ad8c956974640237283fcf379c08d19b7aa4e02cbb9cc19faef95e58b`. El marcador visible era `south-close`; se distinguen volumen frontal de madera, entrada y parte de la empalizada, aunque las hojas ocultan techo/perímetro.
- **Oeste — PASS parcial:** archivo `phase1-settlement-north-close-20261229-022654-081-f804af29.png`, SHA-256 `bd9ede89d40d33ebea5fa6237f1a047ca40665df8e193b008a2938647e4c7896`. El nombre heredado indica north, pero el marcador visible al capturar era `west-close`; se clasifica como vista oeste y muestra un lateral de empalizada/torre con el relieve detrás.
- **Este/norte/interior — NOT_ACCEPTED:** la captura `phase1-settlement-east-close-20261229-022737-368-4ffa0ec2.png` se tomó después de que el marcador avanzara a overview-close y quedó bajo hojas; `phase1-settlement-interior-cleared-20261229-022822-555-521f0941.png` tampoco muestra un interior legible. No elevar a PASS.
- **Cierre:** sesión `STOPPED`/exit 143, AegisDesk `READY`, `displayActive=false`, `orphanProcesses=[]`. La pasada previa rápida `de3dd6da-27ba-441e-9e40-5bd1bf09ba13` quedó NOT_ACCEPTED porque las capturas llegaron después de los marcadores. Fase 1 sigue IN_PROGRESS: faltan cara norte/este, interior, revisión de `core_spruce` en otro bioma/relieve y solapamientos vanilla. La lectura directa de GoalSelector tras recarga natural se cerró más tarde como PASS en la entrada 2026-12-29 de la sección 11.15. No iniciar Fase 2/compañero.

### 2026-12-29 — Fase 1: GoalSelector directo tras carga de guardias naturales desde Anvil (PASS)

- **Objetivo:** observar en cliente real que el evento `EntityJoinLevelEvent` instala un único `GuardCombatGoal` en cada uno de los tres guardias que se cargan desde el archivo de entidades del mundo guardado, y no solo en pruebas headless.
- **Fuente:** copia del mundo desechable `settlement-natural-seed-4-guard-save-unload`, mundo `VisualWorld`, con `entities/r.5.-8.mca` previamente inspeccionado en la aceptación de persistencia natural. No se ejecutaron `/summon`, `/place structure` ni comandos para fabricar guardias. El fixture anterior `4a82f5bd-9eb4-4d29-912a-3ca73fed8a42` se clasificó `NOT_ACCEPTED`: una etiqueta del jugador persistida impidió el teletransporte al área y el escaneo devolvió 0/0. Se corrigió limpiando etiquetas en la función de carga y usando un tag nuevo, sin cambiar código de producción.
- **Sesión aceptada:** `4bf8741b-17fd-4d66-88b5-20be7189b903`; GameDir `build/visual-tests/game/phase1-goal-selector-reload-20261229-b`; mundo `VisualWorld`; log `build/visual-tests/game/phase1-goal-selector-reload-20261229-b/logs/latest.log`; log de sesión `build/visual-tests/logs/phase1-goal-selector-reload-20261229-b/minecraft.log`.
- **Entorno:** Minecraft 1.21.1, NeoForge 21.1.249, Java 21, LWJGL 3.3.3+5, Xvfb 1280×720 / Mesa llvmpipe. `worldReady=true`, `integratedServerStarted=true`, `playerJoinedGame=true`.
- **Mecánica de carga:** el datapack limpia el tag anterior del jugador, lo teletransporta a la región guardada y no ejecuta `forceload add`. El jugador causa la carga normal de chunks; la función de carga retira cualquier ticket `forceload` anterior.
- **Instrumentación temporal:** se añadió únicamente para esta sesión un log opt-in tras `GuardService.installGuardRuntime`, activado por `-Ddevilrpg.debugGuardGoalSelector=true`. Cada entidad cargada desde disco informó:

```text
[GOAL SELECTOR PROBE] trigger=EntityJoinLevelEvent uuid=9f34c827-07d7-40ac-91b8-441a9ef37b18 pos=BlockPos{x=2922, y=72, z=-3684} GuardCombatGoal=1
[GOAL SELECTOR PROBE] trigger=EntityJoinLevelEvent uuid=fbd24c52-dc00-4cf4-9d4c-8f41ce7f90fb pos=BlockPos{x=2926, y=72, z=-3684} GuardCombatGoal=1
[GOAL SELECTOR PROBE] trigger=EntityJoinLevelEvent uuid=169ffa23-da48-46a3-a92e-7a414d2a8d81 pos=BlockPos{x=2924, y=72, z=-3678} GuardCombatGoal=1
```

- **Comprobación independiente del conjunto:** el datapack devolvió `[NATURAL FRESH RESULT] villagers96=3 guards96=3`. Los UUID NBT recuperados se corresponden con los tres guardias guardados en la sección 11.9 del informe: puesto 0 espadachín, puesto 1 arquero con arco y 16 flechas, puesto 2 espadachín. Los tres conservaban armadura de cuero completa y el equipo correspondiente.
- **Criterio:** **PASS (3/3)**. Se observó la reinstalación real después de abrir el mundo guardado y cargar las entidades, con exactamente un `GuardCombatGoal` por guardia. No demuestra todavía la eficacia del combate en runtime: la sonda de combate anterior no registró causa de daño/muerte y continúa NO CONCLUYENTE.
- **Limpieza:** la sesión terminó controladamente con `STOPPED`/exit 143. La instrumentación Java de diagnóstico se revirtió inmediatamente; `git diff` de `GuardRuntimeEvents.java` quedó vacío, sin cambios productivos ni logging temporal residual. AegisDesk `READY`, `displayActive=false`, `orphanProcesses=[]`.
- **Estado de Fase 1:** el criterio GoalSelector y la aceptación runtime básica de combate dejan de estar pendientes. Fase 1 continúa IN_PROGRESS por inspección norte/este/interior, más biomas/relieves, muestreo de solapamientos con estructuras vanilla y evaluación de precisión del arquero contra salud completa. No iniciar reclutamiento ni Fase 2/3.

### 2026-12-29 — Fase 1: aceptación runtime básica de combate de guardias (PASS acotado)

- **Probe opt-in:** se creó `src/main/java/com/chipoodle/devilrpg/guard/GuardCombatRuntimeProbe.java`. Se activa únicamente con `-Ddevilrpg.guardCombatProbe=true`; escribe report y event trace bajo la ruta indicada en `-Ddevilrpg.guardCombatProbe.root`. Con propiedad ausente, no cambia el mundo ni escribe archivos.
- **Sesión aceptada F:** `7dfd7293-c2df-4e10-b6f6-d54f08026da6`; MC 1.21.1 / NeoForge 21.1.249 / Java 21; cliente integrado real, `worldReady=true`, `playerJoinedGame=true`, jugador en supervivencia. GameDir desechable `build/visual-tests/game/guard-combat-runtime-20261229-f`; el mundo original y la plantilla fuente no se tocaron.
- **Instrumentación:** el probe observa eventos del ServerLevel únicamente para evitar duplicados client/server; registra LivingDamageEvent.Post, LivingDeathEvent, EntityJoinLevelEvent para flechas y EntityLeaveLevelEvent con RemovalReason. Incluye UUID y source/direct owner.
- **Espadachín:** objetivo Zombie sin IA a 2 bloques, 20 HP. Seis impactos/23.616001 de daño aplicado; LivingDeathEvent atribuyó fuente y entidad directa al UUID del espadachín. GuardProgression.kills aumentó a 1.
- **Arquero:** objetivo Zombie sin IA a 12 bloques, dentro de HOLD, salud fijada a 5/20 exclusivamente para verificar atribución de baja en una ventana corta. Recluta nuevo provisionado con 64 flechas (GuardLoadout.provisionRecruit); seis flechas creadas y consumidas; una impactó e hizo 5.9040003 de daño. LivingDeathEvent atribuyó el disparo al Villager y la Arrow directa tenía el mismo Villager como owner. GuardProgression.kills aumentó a 1.
- **Resultado:** `GUARD_COMBAT_RUNTIME PASS`, 520 ticks; reporte `build/visual-tests/reports/guard-combat-runtime-20261229-f/guard-combat-report.txt`; traza `guard-combat-event-trace.txt` en el mismo directorio; log `build/visual-tests/game/guard-combat-runtime-20261229-f/logs/latest.log`.
- **Fixture contamination resuelta:** la plantilla contenía un datapack residual de renderizado de guardias con funciones load/tick. Solo dentro de las copias E/F se vaciaron los tags load/tick; la plantilla `guard-phase1-template` permanece intacta. El runner F mantuvo jugador en Y=80 y `creative=false`; ambos guardias y objetivos permanecieron hasta eventos de muerte normales.
- **Intentos no aceptados preservados:** A compile/API error de probe; B fixture en Y=-60; C callbacks duplicados por cliente/servidor (PARTIAL); D entidad/fixture contaminada; E diagnóstico parcial con jugador creativo. Se documentan junto con las rutas bajo `build/visual-tests` en `GUARD-COMBAT-RUNTIME-ACCEPTANCE-2026-12-29.md` y sección 11.16 del informe Fase 1. No se borraron reportes.
- **Límite abierto:** run E, con jugador creativo y Zombie de 20 HP a 12 bloques, registró 1 impacto en 18 flechas; se conserva como diagnóstico de muestra pequeña, no aceptación de balance. La matriz de precisión/tiempo de baja del arquero en supervivencia y con salud completa queda como siguiente evaluación. No cambiar dispersion/daño/cooldown por esa única muestra.
- **Compilación posterior:** `compileJava compileTestJava` PASS, Gradle 8.8 / Java 21, `BUILD SUCCESSFUL in 49s`.
- **Limpieza:** sesión F detenida explícitamente y estado STOPPED; Xvfb sin display activo, orphanProcesses vacío. No commit ni push.

### 2026-12-30 (tarde local) — Fase 1: muestreo ampliado de solapamientos 3D vanilla (MEDIDO) y matriz del arquero documentada

- **Alcance:** sin cambios de código productivo, recursos, JSON de worldgen ni balance. Ejecutado en Windows local con JDK 21.0.7 y Gradle Wrapper 8.8; servidor dedicado headless con GameDirs desechables (`build/overlap-lab/`).
- **Base validada:** `.\gradlew.bat --offline --console=plain compileJava compileTestJava militarySettlementWorldgenContractTest militarySettlementPlacementDistributionTest` → `BUILD SUCCESSFUL in 1m 16s`; `MILITARY_SETTLEMENT_WORLDGEN_TEST: OK (136 assertions)`; `MILITARY_SETTLEMENT_PLACEMENT_DISTRIBUTION_TEST: OK (40386 assertions, 13448 real placement candidates, 8 seeds, minNeighborDistanceChunks=41.0)`.
- **Herramienta nueva:** `tools/worldgen/structure_overlap_audit.py` (`candidates`/`audit`; scanner Anvil read-only, semilla desde `level.dat`, dedupe por `(seed, estructura, chunkX, chunkZ)`, BB unión de todas las piezas, gap 3D y horizontal). La réplica de `random_spread` coincidió con la salida Java de las 8 semillas de referencia.
- **Mundos existentes:** 55 mundos/GameDirs bajo `build/visual-tests/game` (52 con starts militares; 47 copias de la semilla 42). Tras deduplicar: semillas 42/20261228/20261229/123456789/987654321 → 15 starts militares únicos, 69 starts vanilla únicos con BB (81 incluyendo la semilla 8726948112533154197 sin starts militares). 0 intersecciones 3D; gap 3D mínimo 72.2 bloques (semilla 42, ocean ruin); semilla 42 con solape de huella XZ con un mineshaft a 90 bloques verticales.
- **Semillas nuevas (servidor dedicado headless):** `1000003` (49 candidatos, 7 starts militares, 348 vanilla con BB, 5 dentro de ±6 chunks, gap mínimo 25.0), `424242` (25 candidatos, 7 starts, 204 vanilla, 6 dentro de ±6, gap mínimo 18.0), `20261231` (25 candidatos, 1 start, 189 vanilla, 0 dentro de ±6, sin pareja). Total: 15 starts militares nuevos = 9 `core_spruce` + 6 `core_dark_oak`, rotaciones NONE/CLOCKWISE_90/CLOCKWISE_180/COUNTERCLOCKWISE_90, base Y 62..112 y techo Y 73..123.
- **Global:** 8 semillas con starts militares, 30 starts militares únicos, **0 intersecciones 3D**, gap 3D mínimo **18.0 bloques** (semilla 424242, militar `(-125,-139)` sobre mineshaft con solape de huella y 18 bloques verticales). Sin cambios al placement; la exclusión declarativa sigue siendo solo `minecraft:villages`.
- **Límites:** la comparación en las semillas nuevas se limita a starts vanilla dentro de ±6 chunks del start militar (11 de 741); los mundos existentes conservan su cobertura previa. No es una garantía global ni cierra Fase 1 (sigue pendiente interior visual a nivel de suelo/circulación, más biomas/relieve y round-trip en más semillas/variantes).
- **Matriz del arquero:** el reporte existente `build/visual-tests/reports/guard-archer-accuracy-20261229-e/guard-archer-accuracy-report.txt` (12 ensayos = 3 réplicas × distancias 7/12/15.5/18, `playerCreative=false`, `difficulty=NORMAL`, objetivo Zombie sin IA de 1000 HP, 700 ticks) se documenta como MEASURED en `GUARD-COMBAT-RUNTIME-ACCEPTANCE-2026-12-29.md` §7: flechas 69/71/69/0, impactos atribuidos 6/11/18/0, daño 39.36/66.91/110.21/0, eventos de daño no-flecha 0/33/1/0; ningún objetivo muere (no mide tiempo de baja); a 18 bloques no adquiere objetivo; a 12 bloques se acerca y hay 33 eventos de daño cuerpo a cuerpo. No se acepta balance ni tiempo de baja y no se cambia código.
- **Evidencia:** `docs/autonomous-village/GUARD-SETTLEMENTS-OVERLAP-SAMPLING-2026-12-30.md`; `build/overlap-lab/settle-seed-{1000003-20261230,424242-20261230b,20261231-20261230b}/`; `build/tmp/audit-new-seeds-combined.txt`, `build/tmp/audit-existing-worlds.txt`; `build/visual-tests/reports/guard-archer-accuracy-20261229-e/guard-archer-accuracy-report.txt`.
- **Fase 1:** sigue IN_PROGRESS. No se inicia reclutamiento/compañero (Fases 2/3) ni resurrección.

### 2026-12-30 (tarde local) — Cierre de criterios medibles de Fase 1: interior/circulación, round-trip `core_spruce`, biomas, arquero y persecución

- **Alcance:** Windows local, JDK 21.0.7, Gradle 8.8, Minecraft 1.21.1 / NeoForge 21.1.249; clientes y servidores en GameDirs desechables bajo `build/visual-tests/game/` y `build/overlap-lab/`; sin AegisDesk ni entrada sintética. Cambios de código: solo sondas opt-in/nota de log y herramientas; sin cambios en balance, worldgen, recursos ni `src/main` productivo salvo el log `devilrpg.guardJoinProbe` en `GuardRuntimeEvents`.
- **Interior visual a nivel de suelo y circulación — PASS:** `SettlementInteriorCaptureProbe` (cliente, consola integrada, `Screenshot.takeScreenshot`, 1280×720) en copia desechable de `phase1-review-20261230/VisualWorld` (semilla 42, `core_dark_oak` en 2912..2936, y 71..82, z -3696..-3672). 10 estaciones, 9 capturas aceptadas y `courtyard-east` NOT_ACCEPTED (cámara dentro del muro). Hoguera pasada a `lit=false` solo en la copia (ejecutado tras cargar el chunk) y feedback de comandos desactivado para la legibilidad. `tools/worldgen/settlement_walkability_audit.py`: 414 columnas caminables, 391 alcanzadas desde (2923,-3673) con puertas/portones abribles; alcanzables patio norte/sur e interiores de ambos edificios. Observaciones: abedul natural en el patio (~2925, 72–79, -3678) sin cortar conectividad, hierba del terreno dentro del edificio derecho (cosmética). Reporte `build/visual-tests/reports/phase1-interior-20261230-c/client-result.txt` (`verdict=CAPTURED`, `stations=10`, `ticks=1636`); hashes en el informe.
- **Round-trip natural `core_spruce` — PASS:** semilla 1000003, chunk (114,98), pieza (1824,67,1568). El mundo headless había generado chunks solo con `forceload` y no serializó entidades de estructura (0 guardias en `entities/*.mca`); se copió el mundo, se borraron `region/r.3.3.mca`, `entities/r.3.3.mca` y `data/chunks.dat` en la copia, se visitó con cliente real (`SettlementGuardRoundTripClientProbe`, spectator a 1836.5/88/1580.5, 500 ticks, `save-all flush`, parada normal) y se verificó en servidor dedicado headless con `-Ddevilrpg.guardJoinProbe=true` + `forceload add 1728 1472 1920 1664`. Visita: 3 guardias `loadedFromDisk=false` (UUID 7e80f43d…, 8af23613…, 7f9c49b3…; roles/puestos 0/0, 1/1, 0/2; `combatGoals=1`). Recarga: mismos 3 UUID/roles/puestos, `loadedFromDisk=true`, `combatGoals=1`. NBT de entidades: armadura de cuero completa, espada de madera + escudo (espadachines), arco + flechas (arquero), `DevilRpgGuardiaDotacion=1`.
- **Solapamientos 3D y biomas/relieve:** 8 semillas con starts militares, 30 starts únicos, 0 intersecciones 3D, gap mínimo 18.0 bloques (medición previa de este mismo día). Los 15 starts nuevos (3 semillas headless) están en 5 biomas: forest 5, plains 4, birch_forest 2, sunflower_plains 2, old_growth_birch_forest 2; 9 `core_spruce` + 6 `core_dark_oak`, 4 rotaciones, base Y 62..112. No se amplió el tag de biomas (decisión de producto no aprobada).
- **Matriz del arquero — MEDIDA:** `GuardArcherAccuracyRuntimeProbe` ampliado opt-in (targetHealth, distances, observationTicks, `deathTick`, `deathByArcherArrow`; defaults compatibles). Ejecución en GameDir desechable `guard-archer-ttk-20261230` (mundo de semilla 42 con `playerdata` eliminada y datapack de cámaras desactivado, jugador en spawn mundial): 3 réplicas × 7/12/15.5 bloques, Zombie de 20 HP sin IA, supervivencia/NORMAL, 1400 ticks, `GUARD_ARCHER_ACCURACY_RUNTIME MEASURED`. Resultados: 8/9 bajas, todas por flecha del arquero y `otherDamageEvents=0`; precisión agrupada 7.2 % / 15.0 % / 31.6 %; TTK por ensayo 7 b: 57.0/66.0 s y una sin baja (13.112 HP); 12 b: 29.4/36.9/52.0 s; 15.5 b: 14.8/26.9/14.8 s. En la matriz previa de 1000 HP el ensayo 12 b rep2 tenía 33 eventos de daño de un villager externo `f852cb34…`; en la ejecución limpia no hay daño ajeno. Sin cambios de balance.
- **Persecución `AggressiveZombie` — PASS en fixture controlada con LOS:** `AggressiveZombiePursuitRuntimeProbe` en GameDir `aggressive-zombie-pursuit-20261230d` (copia de la plantilla, `playerdata` eliminada, datapack desactivado). Se descubrió que el `Data.Player` embebido en `level.dat` de la plantilla traía `Invulnerable:1b` y abilities creativas → `canAttack=false`; la sonda ahora limpia `setInvulnerable(false)` y abilities. Ejecuciones `a`/`b`/`c` descartadas (invulnerabilidad, falso PASS por veredicto sobre naturales, heightmap antes de cargar chunk). En `d`: `playerInvulnerable=false`, `canBeSeenAsEnemy=true`; spawn natural 1200 ticks → 2 zombies (54.97 / 38.55 bloques) sin LOS, sin objetivo; fase controlada 600 ticks → zombie ordinario `worldSiegeIndex=-1` creado con la ruta del `CustomSpawner` a 28.35 bloques con LOS y `canAttack=true`: `firstTargetTick=20`, distancia mínima 17.66 (reducción 10.69 bloques), vida 41.14→0 entre ticks 160–380 (abatido por los guardias naturales del asentamiento); `attackEvents=0`. Veredicto `PASS`, solo cuenta UUID del spawn controlado.
- **Validación Gradle:** `compileJava compileTestJava guardContractTest guardRuntimeTest militarySettlementWorldgenContractTest militarySettlementPlacementDistributionTest` → `BUILD SUCCESSFUL in 1m 13s` (GuardContract 36, GuardRuntimeIntegration 214, MilitarySettlementWorldgen 136, PlacementDistribution 40,386 assertions). `lint` estricto (con descarga de Checkstyle 14.5.0; la caché offline no lo tenía) → `BUILD SUCCESSFUL in 57s`, `checkstyleMain` 497 archivos / 0 errores y `checkstyleTest` 142 archivos / 0 errores. Logs: `build/tmp/closure-gates-20261230.log` y `build/tmp/closure-lint-20261230.log`.
- **Informes:** `PHASE1-INTERIOR-ROUNDTRIP-AND-ARCHER-TTK-2026-12-30.md`, `AGGRESSIVE-ZOMBIE-PURSUIT-RUNTIME-2026-12-30.md`, `GUARD-SETTLEMENTS-OVERLAP-SAMPLING-2026-12-30.md`.
- **Estado:** Fase 1 cerrada en sus criterios de aceptación medibles; única decisión de producto abierta: ampliar o no el tag de biomas. Fases 2/3 y resurrección siguen sin iniciar.








