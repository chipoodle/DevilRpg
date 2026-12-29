# Bitácora de implementación — Asentamientos militares y guardia compañero

**Documento de diseño:** [GUARD-SETTLEMENTS-AND-COMPANION-DESIGN.md](GUARD-SETTLEMENTS-AND-COMPANION-DESIGN.md)  
**Estado actual:** Fase 0 PASS en compilación y contratos (102 assertions de integración headless + 36 de compatibilidad). Fase 1 tiene contrato estático PASS (136 assertions), distribución `random_spread` PASS (40,386 assertions / 8 semillas / 13,448 candidatos), colocación Jigsaw manual PASS y 17 `StructureStart` en tres muestras (cinco mundos de semillas distintas, cinco starts remotos y siete en una cuadrícula local 5×5). El gap local mínimo observado entre bounding boxes de regiones adyacentes fue 1,088 bloques. Ambas plantillas están materializadas físicamente en copias de semilla 42: `core_spruce` (9 chunks full, 2,100 bloques no-aire, 883 en categoría de abeto/accesorios) y `core_dark_oak` (4 chunks full, 2,262 no-aire, 729 en categoría de roble oscuro/accesorios). La captura de `core_spruce` muestra la estructura en una costa boscosa desde una vista elevada. Sigue pendiente ampliar biomas/relieve, inspección cercana e interior, comparación del renderer vanilla/guardia y exclusiones a escala amplia. La persistencia natural 3/3 tras descarga de chunk y reapertura del mismo mundo ya es PASS en semilla 42.  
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




