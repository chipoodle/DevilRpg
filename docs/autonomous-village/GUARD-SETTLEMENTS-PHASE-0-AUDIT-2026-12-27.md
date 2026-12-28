# Fase 0 — auditoría técnica, contratos y baseline de guardias

**Fecha:** 27-dic-2026 (hora local)  
**Estado:** PASS EN CARACTERIZACIÓN TÉCNICA — compilación y `policyTest` aprobados; integración headless de guardias (102 aserciones) y contrato (36 aserciones) aprobados. La comprobación visual del renderer en cliente real sigue NOT_RUN y queda como smoke check de compatibilidad antes de la aceptación visual de la Fase 2.  
**Diseño rector:** [GUARD-SETTLEMENTS-AND-COMPANION-DESIGN.md](GUARD-SETTLEMENTS-AND-COMPANION-DESIGN.md)  
**Bitácora:** [GUARD-SETTLEMENTS-AND-COMPANION-IMPLEMENTATION-LOG.md](GUARD-SETTLEMENTS-AND-COMPANION-IMPLEMENTATION-LOG.md)  
**Rama:** `feature/autonomous-village`  
**HEAD auditado:** `7da691f3f500bd57db77bc0202b3cc2d36e2e758`

---

## 1. Alcance y resultado ejecutivo

La Fase 0 tiene por finalidad conocer y proteger los contratos actuales antes de construir asentamientos militares, guarniciones y compañeros. Esta primera pasada realizó una auditoría de fuentes, registros, NBT, eventos, navegación, equipo, progresión, UI/red, worldgen y pruebas.

**Resultado principal:** el código actual es una base independiente de guardias aldeanos con marca persistente, equipo de combate, combate cercano/a distancia y progresión histórica. No es todavía un sistema de reclutamiento jugable ni de compañeros. No existe una generación propia de asentamientos, ownership, seguimiento del jugador, inventario administrable, clases Guerrero/Arquero/Mago ni árbol de habilidades del guardia.

La auditoría identificó invariantes que deben mantenerse, límites de la implementación actual y riesgos de reutilización. No se modificó código de gameplay ni recursos. Tampoco se añadió una prueba nueva en esta pasada: primero se documenta la línea base y se solicita ejecutar el gate Gradle exacto para no confundir una inspección estática con una validación de compilación/pruebas.

### Estado de salida de Fase 0

| Criterio | Resultado |
|---|---|
| Rama/HEAD/fetch/estado y sincronización verificados | PASS — rama canónica mantenida; sin crear ramas |
| Inventario de guardias y componentes productivos inspeccionado | PASS |
| NBT histórico y marca sincronizada documentados | PASS — claves legadas y marcas 0/1/2 caracterizadas |
| Navegación/goal y competencia por movimiento evaluadas | PASS — goal único, prioridad 3, flags MOVE/LOOK |
| Equipo y progresión existentes caracterizados | PASS — armadura/armas, flechas finitas, marcador y no degradación |
| Persistencia de entidad y UUID | PASS — Villager real restaurado dos veces desde NBT |
| Atribución de bajas melee/proyectil | PASS — dueño del proyectil y muerte Monster, una acreditación por muerte |
| Límites de combate y cooldowns legados | PASS — constantes 16/24, alcance 2.8, intervalos/cooldowns; arquero 8–15 |
| Compatibilidad del aldeano vanilla no guardia | PASS de contrato — rama de delegación vanilla, delegate renderer y mixin registrados; render real en cliente NOT_RUN |
| `compileJava compileTestJava policyTest` | PASS — `BUILD SUCCESSFUL in 8m 17s`; 0 |
| `guardRuntimeTest` | PASS — `GUARD_RUNTIME_INTEGRATION_TEST: OK (102 assertions)` |
| `GuardContractPolicyTest` | PASS — `GUARD_CONTRACT_POLICY_TEST: OK (36 assertions)`, integrado en `policyTest` |
| Runtime visual cliente para renderer vanilla | NOT_RUN — sesión unattended preparada/en ejecución; no contar como PASS hasta `worldReady=true` y captura inspeccionada |
| **Fase 0 global** | **PASS CON LÍMITE VISUAL EXPLÍCITO; smoke visual aún pendiente** |

La Fase 0 queda PASS para la auditoría, compilación y caracterización C0-01..C0-07 descritas en este informe. Este PASS no incluye una aceptación visual de renderer en cliente: el smoke check del aldeano vanilla permanece NOT_RUN y debe completarse como criterio visual antes de aceptar la experiencia de Fase 2. C0-08..C0-10 pertenecen a fases posteriores y no se implementan dentro de esta auditoría.

## 2. Baseline de repositorio y método

- Proyecto: `chipoodle/DevilRpg`.
- Rama activa y única: `feature/autonomous-village`.
- SHA auditado: `7da691f3f500bd57db77bc0202b3cc2d36e2e758`.
- Operaciones previas a la inspección: `git fetch origin`, `git status`, `git branch list` y `git compare origin/feature/autonomous-village`.
- Resultado de comparación: `relation=identical`, `localOnly=0`, `remoteOnly=0`.
- Árbol rastreado al comienzo: limpio.
- Archivos locales no rastreados que se conservaron sin stagear: `AppData/`, `Python/`, `mc_client_1211.jar`, `mcsrc/`, `nf-src.jar` y texturas `texview_*.png`.
- Toolchain documentado: Minecraft 1.21.1, NeoForge 21.1.249, Java 21 y Gradle Wrapper 8.8.

**Límites y validación de esta pasada:** se inspeccionaron fuentes, recursos, referencias y configuración Gradle. Además, se intentó el gate `gradle --no-daemon compileJava compileTestJava policyTest` mediante el Gradle Wrapper 8.8, Java 21, desde `/workspace`, con límite de 600 segundos. Gradle alcanzó `:createMinecraftArtifacts`, cargó 131 artefactos y completó descargas/mapeos; permaneció ejecutando `org.vineflower:vineflower:1.10.1` en `decompile` hasta el timeout. Salida: `exitCode=137`, `timedOut=true`; no se alcanzaron `compileJava`, `compileTestJava` ni `policyTest`. El reporte de Neoform `nfrt-problem-report.json` quedó en `[]`. Dos intentos previos con el límite de 90 segundos terminaron en el mismo paso. No se arrancó Minecraft, servidor, cliente ni harness runtime, ni se tocó un mundo de usuario.

## 3. Inventario real de código actual

### 3.1 Identidad de guardia

Paquete productivo: `src/main/java/com/chipoodle/devilrpg/guard/`.

| Clase | Responsabilidad actual | Observación para el nuevo sistema |
|---|---|---|
| `GuardTags` | Claves NBT históricas de la guardia | Contrato de compatibilidad; no renombrar ni reutilizar |
| `GuardIdentity` | Clasificación guardia/no guardia, rol y marca sincronizada | Solo conoce los roles históricos espadachín/arquero |
| `GuardService` | API de alta e instalación/restauración runtime | `recruit` no es un flujo jugable ni asigna propietario |
| `GuardRuntimeEvents` | Restaura al cargar y vuelve a verificar guardias cercanas | No administra un vínculo jugador-compañero |
| `GuardLoadout` | Equipo base y munición | Su baseline no es compatible todavía con todo el equipo manual/mago |
| `GuardProgression` | Aplica atributos y acredita progreso histórico | Está ligada a la curva histórica y al SpawnScaleProfile Zombie |
| `GuardProgressionPolicy` | Fórmulas puras de progreso y atributos | No equivale al nuevo sistema de stats/árbol del compañero |
| `GuardNavigation` | Manipula memoria WALK_TARGET/LOOK_TARGET y navegación vanilla | Es la vía de movimiento usada por combate |
| `GuardCombatGoal` | Combate productivo espadachín/arquero | Ocupa MOVE/LOOK y permanece activo como guardia |

La entidad usada es `net.minecraft.world.entity.npc.Villager`; `ModEntities` no registra un EntityType propio de guardia. El renderer de cliente reemplaza la presentación de aldeanos marcados, conserva el renderer vanilla para aldeanos normales y agrega capas vanilla de armadura/objetos en mano.

**Implicación:** el futuro asentamiento puede crear aldeanos vanilla y marcarlos como guardias de DevilRPG, pero la marca actual por sí sola no demuestra que un aldeano pertenezca a un asentamiento válido. Se necesita una prueba de procedencia/eligibilidad propia del nuevo sistema antes de permitir reclutamiento. Nunca convertir cualquier aldeano vanilla porque el jugador interactúe con él.

### 3.2 Claves NBT y marca sincronizada — invariante obligatorio

Las claves que están actualmente en `GuardTags` son:

| Constante | Valor persistido | Uso conocido |
|---|---|---|
| `GUARD` | `DevilRpgGuardia` | Marca de guardia |
| `TYPE` | `DevilRpgGuardiaTipo` | Rol histórico: 0 espadachín / 1 arquero |
| `POST` | `DevilRpgGuardiaPuesto` | Índice histórico de puesto; `GuardIdentity.marcar` crea valor 0 cuando falta |
| `RETURNING` | `DevilRpgGuardiaRegresando` | Estado histórico de retorno |
| `FOUNDING` | `DevilRpgGuardiaFundadora` | Marca histórica de guardia fundadora |
| `FOUNDING_VILLAGE` | `DevilRpgGuardiaFundadoraAldea` | Referencia histórica a aldea fundadora |
| `KILLS` | `DevilRpgGuardiaMatanzas` | Bajas del guardia |
| `TRAINING` | `DevilRpgGuardiaEntreno` | Entrenamiento histórico persistido en ticks |
| `LOADOUT_GRANTED` | `DevilRpgGuardiaDotacion` | Marca para que la dotación inicial de flechas no se repita |

La identidad persistida guarda `ESPADACHIN=0` y `ARQUERO=1`. La attachment `ModCapabilities.VILLAGER_GUARD` es un entero sincronizado al cliente: 0 no guardia, 1 espadachín, 2 arquero. El NBT sigue siendo la marca persistente del servidor; la attachment resuelve la clasificación visual del renderer de cliente.

**No hacer:**
- Cambiar los strings NBT históricos.
- Reasignar 0/1 para que signifiquen guerrero/arquero/mago.
- Usar la attachment sincronizada como almacén autoritativo de ownership o progresión.
- Suponer que el campo `POST` actual contiene un identificador global de estructura: el código productivo inspeccionado solo inicializa un cero cuando no está presente.
- Reutilizar `FOUNDING_VILLAGE` para asentamientos nuevos sin comprobar formatos e historial de guardados.

El nuevo concepto debe separar, con claves/campos nuevos y versión de esquema, al menos: rol visual/combatiente legado, procedencia del asentamiento, ID de puesto, modo de servicio (guarnición/compañero), UUID propietario, especialización, progreso/atributos del compañero y estado de recuperación. La representación autoritativa y su reconciliación entre jugador y entidad se diseñarán antes de implementarse.

### 3.3 API de reclutamiento e instalación

`GuardService.recruit(Villager, int role)` hace exactamente lo siguiente: marca el aldeano, aprovisiona el kit inicial e instala el runtime. La búsqueda de referencias productivas no encontró un caller de esta API; su único caller histórico de generación desapareció al retirar el generador de aldeas del juego activo.

No implementa ni valida:
- Que el candidato haya sido generado en una estructura de DevilRPG.
- Que el candidato sea reclutable o siga estacionado.
- Que el jugador no tenga ya un compañero.
- Que el candidato no esté reclamado por otro jugador.
- Coste, pago o confirmación del reclutamiento.
- UUID de propietario o estado de compañero.
- Cambio de especialización o progreso.
- Interfaz, menú, paquete de red o protección contra solicitudes maliciosas.

**Hallazgo de diseño:** no es seguro tratar la existencia de `GuardService.recruit` como sistema de adquisición terminado. La futura implementación debe separar creación/registro de guarnición, conversión a compañero y restauración de runtime. El nombre de la API no debe inducir a llamarla desde la generación de cada guardia de asentamiento sin definir primero las semánticas de recluta y propiedad.

### 3.4 Restauración runtime

`GuardRuntimeEvents` hace dos trabajos:
1. En el evento server-side `EntityJoinLevelEvent`, detecta aldeanos ya marcados como guardias e invoca `GuardService.installGuardRuntime`.
2. Cada 40 ticks de servidor, recorre jugadores de cada dimensión y vuelve a instalar el runtime de las guardias en una caja de 64 bloques alrededor del jugador.

La restauración instala equipo/progresión y el goal; no mantiene chunks cargados ni define al propietario. El estado del compañero debe persistir sin depender de que el guardia esté dentro de esa caja ni de tickets forzados.

### 3.5 Goal de combate y autoridad de movimiento

El goal productivo actual es `GuardCombatGoal`:
- `MOVE` y `LOOK` son sus flags.
- `canUse` requiere aldeano adulto marcado como guardia y mundo servidor.
- `canContinueToUse` permanece verdadero mientras la entidad siga siendo guardia, incluso si no hay un enemigo objetivo.
- `requiresUpdateEveryTick` devuelve true.
- Busca objetivos `Monster` en radio de 16 bloques cada 10 ticks.
- Abandona un enemigo muerto/removido o situado a más de 24 bloques de la guardia.
- Espadachín: espada/escudo, alcance 2.8, enfriamiento 20 ticks.
- Arquero: banda de distancia 8–15, se repliega/espera/se acerca según la distancia, carga 10 ticks y cooldown 20; consume flechas reales.
- `GuardNavigation` ordena caminar escribiendo `WALK_TARGET` en el Brain; detenerse elimina WALK_TARGET/LOOK_TARGET y detiene PathNavigation.
- `calm` elimina recuerdos de pánico y el objetivo de interacción para evitar que comercie.

**Riesgo crítico:** añadir un segundo goal de seguimiento con MOVE/LOOK sin integrar la precedencia con el goal de combate puede crear competencia o alternancia de destinos. Además, como el goal actual sigue activo durante la vida de la marca de guardia, el companion-follow no es un goal que se pueda simplemente apilar y esperar que conviva.

**Contrato recomendado para las siguientes fases:** una única autoridad efectiva de movimiento para cada guardia, con objetivos tácticos priorizados: amenaza urgente/combate, seguimiento o reagrupación del dueño en modo compañero, retorno a puesto en modo guarnición y espera/vigilancia. El mecanismo exacto (controlador único o goals coordinados con arbitraje formal) se decide al diseñar la fase de comportamiento, pero no se deben dejar dos órdenes MOVE concurrentes sin contrato.

### 3.6 Equipo y munición

`GuardLoadout.ensureBaseline` es llamado durante instalación/restauración y también desde cada tick de `GuardCombatGoal`.

- Todas las guardias: equipa cuero en slots de armadura cuando están vacíos o contienen algo que no es armadura; conserva cualquier `ArmorItem` que ya tengan.
- Espadachín: requiere espada o hacha en mano principal; de lo contrario escribe espada de madera. Requiere escudo en mano secundaria.
- Arquero: requiere arco en mano principal; la dotación inicial da 64 flechas y usa `DevilRpgGuardiaDotacion` para no regalar munición en cada ciclo. El fallback de `ensureBaseline` da una sola dotación pequeña (16) si no existe marker y no hay flechas.
- `GuardCombatGoal` consume una flecha por disparo; no hay reposición infinita después de registrar la dotación.

**Riesgo crítico para compañero:** el baseline actual no contempla un foco mágico y puede reemplazar armas/manos que no sean espada/hacha/arco; por eso no debe ejecutarse de manera indiscriminada sobre el inventario de un compañero con equipo administrado por el jugador. Se debe separar la política de dotación de guarnición de la gestión del inventario de compañero, preservar lo equipado y procesar transferencias del lado servidor de forma transaccional.

### 3.7 Progresión actual y separación del nuevo sistema

La política histórica `GuardProgressionPolicy` usa:
- 24 puntos de progreso hasta el tope de atributos.
- 1 kill = 1 punto.
- 6,000 ticks de entrenamiento persistido = 1 punto equivalente.
- 3 puntos por nivel visible.
- La fórmula de nivel no se detiene automáticamente en 9 (a 27 puntos informa nivel 10); los atributos sí acotan su interpolación al progreso normalizado 0..1.
- Vida base 40, armadura adicional 6→8 y daño base 4 hacia un máximo.

`GuardProgression` obtiene topHealth/topDamage a partir de `AggressiveZombieSpawnProfile.INSTANCE.maximumScaleFactor()`. En consecuencia, la escala histórica de atributos de la guardia depende del perfil de amenaza del enemigo Zombie. Eso es un contrato legado para guardias actuales, no una fórmula apropiada automáticamente para el compañero nuevo.

`GuardProgression.addKill` incrementa kills si muere un Monster atribuido al aldeano o a un proyectil cuyo dueño sea el aldeano. `addTraining` y su NBT permanecen por compatibilidad, pero no tienen caller activo de gameplay después de retirar barracas/entrenamiento de la vieja simulación. No reactivar entrenamiento AFK.

**Recomendación:** el compañero necesita una política de XP/atributos independiente, basada en progreso del propio compañero, clase, atributos y equipamiento. No heredará `SpawnScaleProfile` ni la dificultad del mundo. Evitar doble acreditación del mismo asesinato entre progreso legado de guarnición y XP nueva del compañero.

## 4. Mapa de registros, UI, red y persistencia

| Área | Estado comprobado en la base auditada | Consecuencia |
|---|---|---|
| Entity registry | No hay EntityType de guardia; se usa Villager | Si se conserva Villager, definir una marca/procedencia robusta de asentamiento y la transición de estado |
| Attachment de guardia | `VILLAGER_GUARD` sincronizada, 0/1/2 | Mantenerla para renderer/rol legado; no usarla como vínculo |
| Player attachments | Hay player_auxiliary, experience, mana, minion, skill, stamina; no una capability/attachment de guard companion | Diseñar ownership/slot separado; no reutilizar PLAYER_MINION |
| Menús | Solo ShelterCraftingMenu y MountablePetContainerMenu | No existe UI de reclutamiento/equipamiento/árbol de compañero |
| Payloads | Skill, werewolf, player state, minion, potion; no payloads de guardia | Crear handlers server-authoritative cuando llegue la fase UI |
| Client GUI | Carpetas hud/screen/scrollableskillscreen; no existe carpeta/screen guard | No inventar que hay UI reutilizable lista |
| Renderer | GuardVillagerRenderer y GuardVillagerModel existentes | El guardia tiene presentación equipada en cliente; no hay renderer dedicado mago |
| Mixins/eventos | GuardTradeDisplayMixin impide que ShowTradesToPlayer reemplace la mano del guardia; interacción de aldeanos de hombre lobo tiene restricciones generales | Probar cómo interactúa la nueva UI con el pipeline de comercio/interacción y no debilitar las reglas del jugador |

El companion **no** debe integrarse en `PlayerMinionCapability`, las listas/iconos/slots de minions ni los contratos de viaje de Soul Wolf/Soul Bear/Wisps. Es otro dominio de propiedad, aunque ambos acompañen a un jugador.

## 5. Worldgen y estructuras

La inspección de `src/main/resources/data/devilrpg` encontró `damage_type`, `forge`, `loot_tables` y `recipe`; no hay `worldgen` bajo el namespace actual. La búsqueda de fuentes de worldgen de estructuras y `StructureSet` tampoco encontró una implementación de los nuevos asentamientos.

Las clases viejas `VillageGenerator`, `VillageManager`, `VillageSavedData` y estructuras relacionadas siguen en el repositorio por historia/compatibilidad, pero no constituyen el sistema que se va a construir. No invocarlas para crear los asentamientos nuevos ni reactivar ciclos de aldeas, economía o población.

**Contrato de la futura Fase 1:** usar estructura/placement propios bajo namespace `devilrpg`; no editar `minecraft:villages`, sus plantillas, frecuencia, biomas ni reglas. La separación real entre estructuras tendrá que medirse sobre mundos desechables/varias semillas; `spacing/separation` no equivale por sí solo a distancia euclidiana garantizada.

## 6. Tests y harnesses disponibles

### 6.1 Pruebas actuales relacionadas

| Prueba | Qué cubre | Límite |
|---|---|---|
| `GuardProgressionPolicyTest` en `src/test/java/.../guard/` | 35 checks: claves NBT históricas, progreso kills+training, límites de nivel visibles, interpolación vida/armadura/daño y clamps | No instancia Villager ni serializa una entidad real; no valida ownership, seguimiento, inventario ni mago |
| `GuardArcherRangePolicyTest` | 9 assertions: política de distancia 8–15, retirada y entradas no finitas | Valida la función pura, no el Goal/Brain en runtime |
| `GuardMarchPolicyTest`, `GuardWarehouseTripPolicyTest` y políticas guardia históricas | Contratos puros legados de marcha/almacén/retorno | No describen un asentamiento nuevo ni el nuevo companion |
| `VillageGuardLoadoutPolicyTest`, `VillageGuardCombatStatsPolicyTest` | Políticas antiguas del dominio Village | No son prueba de `GuardLoadout` / `GuardProgression` del paquete nuevo |
| `VillagePersistenceIntegrationTest` | Persistencia de `VillageSavedData` | No valida NBT del Villager guardia ni un registro de compañero |

`build.gradle` conecta `GuardProgressionPolicyTest` y las políticas relacionadas a `policyTest`. La tarea `test` aparece `SKIPPED` intencionalmente porque las suites del proyecto son ejecutables `main`/JavaExec; sus dependencias son los gates reales.

### 6.2 Evidencia runtime histórica — no repetir como PASS actual

El informe [OPEN-WORLD-GUARDS-IMPLEMENTATION.md](2026-12-15-OPEN-WORLD-GUARDS-IMPLEMENTATION.md) documenta pruebas anteriores:
- G1/G2: guardias espadachín y arquero de fixture NBT histórico, equipo/UUID/atributos tras guardar y cargar.
- G3: combate contra husks, escudo levantado y flecha con atribución de baja; el daño reducido por escudo no se cuantificó.
- G4: progresión histórica y política de stats.
- G5: fixtures legacy persistidos/recargados; el mundo real examinado no tenía guardias, de modo que no probó la migración de una guardia real de usuario.
- C2: cliente real mostró dos guardias con renderer; no se abrió una UI de guardias/compañero porque no existía.

Esas corridas son un precedente útil, pero ocurrieron el 15-dic-2026. No se repitieron en el SHA actual durante esta auditoría y no validan el nuevo diseño de companion.

### 6.3 Harness antiguo que no debe reutilizarse

`tools/arnes/GuardHarness.java` es un arnés temporal de la antigua simulación de aldeas. Importa `VillageManager`, `VillageGenerator`, `VillagerGuardGoal`, objetivos de aldea y usa un FakePlayer para arrancar el latido de la antigua aldea. No es un arnés de aceptación del paquete productivo actual `guard/` ni debe ejecutarse para probar asentamientos nuevos, porque su fixture se apoya en sistemas retirados.

No encontré un harness runtime dedicado, versionado y vigente que pruebe `GuardService`, `GuardCombatGoal`, restauración NBT de un Villager real y ownership de compañero como conjunto. La nueva matriz deberá utilizar un servidor dedicado/cliente real desechable para los comportamientos que dependan del Brain, objetivos, inventario, interacción y render.

### 6.4 Gate Gradle de baseline

El comando previsto para el baseline del código actual es:

```text
gradle --no-daemon compileJava compileTestJava policyTest
Java: 21
Working directory: /workspace
```

No se ejecutó en esta pasada. La herramienta que opera Gradle exige aprobación del usuario para el programa, argumentos, Java y directorio exactos. Solicitar autorización para ese comando y luego registrar exit code, duración, SHA y evidencia. No sustituirlo por `build`, `runServer` o un comando más amplio sin justificarlo.

## 7. Invariantes y contratos que deben preservarse

1. Los aldeanos vanilla que no sean candidatos auténticos de asentamiento no pueden reclutarse ni recibir marca DevilRpgGuardia.
2. Las claves NBT históricas y su mapping espadachín=0/arquero=1 sobreviven sin cambios.
3. La attachment `VILLAGER_GUARD` sigue siendo una marca de render sincronizada, no el registro propietario.
4. El nuevo rol/especialización (Guerrero/Arquero/Mago), el modo (guarnición/compañero) y la propiedad UUID son dimensiones separadas.
5. No reintroducir VillageManager/VillageGenerator como managers de los nuevos asentamientos; no reactivar economía, civiles, profesiones, guaridas, asedios ni objetivos/HUD retirados.
6. Nunca modificar aldeas vanilla ni `minecraft:villages`.
7. Una sola autoridad efectiva de navegación; no añadir un follow goal independiente sin contrato MOVE/LOOK.
8. Equipo administrado del compañero no debe ser reemplazado por `GuardLoadout.ensureBaseline`; separar la dotación de guarnición y el inventario del companion.
9. Las flechas del arquero son finitas; no reintroducir recarga por tick.
10. Progresión del compañero no hereda amenaza temporal/distancia al spawn ni el techo de `AggressiveZombieSpawnProfile`.
11. No reactivar entrenamiento AFK persistido de barracas.
12. El companion es un dominio aparte de minions: no consume slots, iconos, listas ni capacidades de pertenencia de minions.
13. Ownership, límites por jugador, desconexión, chunks descargados, cambio de dimensión y recuperación deben poder reconciliarse sin entidades duplicadas, pérdida de equipo ni tickets permanentes.
14. La resurrección sigue en evaluación y no entra en este gate.

## 8. Matriz de caracterización que debe quedar cubierta antes de cerrar Fase 0

| ID | Caracterización | Cobertura actual | Resultado |
|---|---|---|---|
| C0-01 | Claves NBT y roles legado estables | `GuardProgressionPolicyTest` + `GuardContractPolicyTest` comprueban las nueve claves persistentes, roles 0/1, attachment sync 0/1/2, fallback legado y estado no guardia | PASS |
| C0-02 | `GuardService.installGuardRuntime` idempotente; un solo `GuardCombatGoal` | `GuardRuntimeIntegrationTest` crea un Villager real y ejecuta tres instalaciones; queda exactamente un goal con prioridad 3 y flags MOVE/LOOK | PASS |
| C0-03 | Restauración tras carga de entidad y persistencia NBT de guardia | Villager real se guarda/restaura dos veces; UUID, roles, puesto, retorno, fundadora, contador de bajas, entrenamiento, dotación y equipo permanecen estables | PASS |
| C0-04 | Kit de guarnición y marcador de flechas finitas | Verifica espada/escudo, arco, armadura, 16 flechas, consumo completo, no reposición al reinstalar y conservación de mejor equipo | PASS |
| C0-05 | Límites de combate 16/24, espada, arquero y cooldowns | Contrato comprueba awareness 16, leash 24, espada 2.8, scan 10, cooldown melee/arquero 20 y tensado de arco 10; `GuardArcherRangePolicyTest` valida banda 8–15 | PASS de constantes/políticas; no es simulación prolongada de combate |
| C0-06 | Atribución de bajas melee y proyectil | Evento real con `LivingDeathEvent`, Monster, daño melee y Arrow con dueño guardia; proyectil mantiene separadas entidad directa y causante; una baja no-Monster no progresa | PASS |
| C0-07 | Compatibilidad de aldeano vanilla normal | Prueba el predicado no guardia, el delegate `VillagerRenderer`, la entrada de render y el registro de `GuardTradeDisplayMixin`; falta inspección visual cliente | PASS de contrato estático; smoke visual NOT_RUN |
| C0-08 | Modo guarnición/compañero y ownership único | No existe todavía | Fuera de Fase 0; aceptación de Fases 2/3 |
| C0-09 | Movimiento combate-seguimiento bajo una autoridad | Aún no existe comportamiento follow | Fuera de Fase 0; diseñar arbitraje antes de Fase 3 |
| C0-10 | Worldgen nuevo disperso y aislado de vanilla | Aún no existe worldgen de asentamientos | Fase 1 |

La Fase 0 puede cerrar sus pruebas de caracterización del comportamiento legado con C0-01 a C0-07; C0-08 a C0-10 son aceptación futura de fases posteriores y no deben implementarse en esta auditoría.

## 9. Riesgos priorizados

| ID | Riesgo | Severidad | Prevención/mitigación |
|---|---|---|---|
| R0-01 | Competencia entre GuardCombatGoal y un segundo goal follow | Alta | Unificar/arbitrar movimiento; no apilar goals MOVE/LOOK |
| R0-02 | `GuardLoadout.ensureBaseline` sobrescribe foco/equipo del compañero | Alta | Modo-aware equipment policy y pruebas de inventario |
| R0-03 | Reclutar un aldeano vanilla o duplicar un candidato entre jugadores | Alta | Provenance + estado elegible + UUID owner; validación y transacción server-side |
| R0-04 | Reutilizar role 0/1 para nuevas clases y romper NBT | Alta | Mantener role legado y agregar campo/especialización versionados |
| R0-05 | Progresión del compañero se dispara con threat profile de Zombie o se duplica con kills históricas | Alta | Nueva política de XP/stats independiente y evento de muerte con routing explícito |
| R0-06 | Entidad y registro jugador discrepan al descargar/reconectar/cambiar dimensión | Alta | Fuente de verdad explícita, reconciliación por UUID y pruebas multijugador/recarga |
| R0-07 | Llamar GuardService.recruit al generar la guarnición da dotación/candidatura semánticamente incorrecta | Media-alta | Separar spawn/install garrison de player recruit |
| R0-08 | Usar GuardHarness antiguo reactiva dependencias obsoletas | Alta | No reutilizarlo; crear harness nuevo aislado y alineado al contrato actual |
| R0-09 | Estructuras nuevas invaden aldeas vanilla o exhiben patrón de cuadrícula | Alta | Registry/data independientes, exclusión, mapas de seeds amplios y medición |
| R0-10 | No existe muestra real de antiguas guardias de usuario validada | Media | Conservar fixture legacy y añadir pruebas con entidad real; no modificar mundos personales |

## 10. Decisiones técnicas que siguen abiertas tras Fase 0

Esta auditoría no decide:
- Si la fuente autoritativa del slot del compañero vive en un player attachment serializable, SavedData por mundo o una arquitectura coordinada.
- Qué ocurre cuando el jugador se desconecta con el compañero lejos o en dimensión distinta.
- Si el compañero se restaura por entidad persistente, se repliega, o tiene registro/recuperación bajo demanda.
- Si el nivel heredado de una guardia reclutada se conserva tal cual o el compañero arranca con otra curva de XP.
- Cómo se modela el modo guarnición: puestos fijos, guardia de puerta, guardia de patrulla u otros.
- Cómo se valida procedencia del candidato y el ID de asentamiento/puesto.
- Coste y disponibilidad de candidatos, cantidad por asentamiento, mínimo no reclutable, respec, encantamientos y consumibles.
- El diseño de muerte/resurrección, que no está aprobado todavía.

Las propuestas en la especificación siguen siendo propuestas. Esta Fase 0 no fija sus valores de forma irreversible.

## 11. Resultado de la Fase 0 y siguiente paso

- **Auditoría estática e inventario:** PASS.
- **Compilación principal y de tests:** PASS en la ejecución de caracterización registrada el 28-dic-2026 UTC.
- **Políticas generales:** PASS; `BUILD SUCCESSFUL in 8m 17s`, código de salida 0. `GuardContractPolicyTest` quedó incluido en la lista de `policyTest`.
- **Integración headless de guardias:** PASS, 102 aserciones, ejecución independiente `guardRuntimeTest`. Además de goal/NBT/equipo/bajas, carga los seis registros de entidad NBT de las dos plantillas reales mediante `EntityType.create` y verifica marca, rol y puesto.
- **Contrato de identidad/render/combat envelope:** PASS, 36 aserciones.
- **Compatibilidad visual de aldeano vanilla en cliente:** NOT_RUN en esta actualización. La prueba automatizada confirma que el renderer mantiene un `VillagerRenderer` delegado y llama a esa rama para un aldeano no marcado; eso no demuestra por sí solo una captura/render cliente real.
- **Código productivo tocado:** únicamente helpers puros/test seams en `GuardIdentity`, `GuardLoadout` y `GuardService`; no se añadieron mecánicas nuevas, no se alteraron los valores de balance, NBT ni recursos.
- **Mundos personales:** no utilizados; la validación cliente en curso usa una copia de `VisualWorld` dentro de `build/visual-tests`.

La tarea `guardRuntimeTest` se conectó como dependencia de `policyTest` para que el gate futuro ejecute también la integración con entidad real. Una siguiente ejecución del gate completo, sin excluir `:createMinecraftArtifacts`, verificará que Neoform quede `UP-TO-DATE` o termine correctamente desde cero.

**Salida de Fase 0:** contratos legados caracterizados y gate de compilación/pruebas en verde. La Fase 1 puede comenzar sin implementar seguimiento/ownership ni tocar la simulación antigua. El smoke visual de renderer debe completarse en cliente real y conservarse como límite explícito antes de la aceptación visual de Fase 2.

## 12. Historial

- **27-dic-2026 — Fase 0, revisión estática inicial:** fuente y recursos inspeccionados en HEAD `7da691f3f500bd57db77bc0202b3cc2d36e2e758`. Sin cambios de código, recursos, registros ni mundos. Resultado parcial; Fase 0 permanece IN_PROGRESS.
- **27-dic-2026 — Fase 0, baseline Gradle bloqueado:** en SHA documental `98a43607fee106ee93d1c11cd1ce173b599aabef` se ejecutó el gate autorizado con Java 21 y Gradle Wrapper 8.8. Dos intentos de 90 s y uno de 600 s terminaron en timeout durante `:createMinecraftArtifacts` → `decompile` → Vineflower 1.10.1 (`exitCode=137`, `timedOut=true`). No se alcanzaron `compileJava`, `compileTestJava` ni `policyTest`; `nfrt-problem-report.json` quedó vacío (`[]`). Sin cambios de gameplay/recursos ni runtime. Fase 0 pasa a BLOCKED hasta diagnosticar este paso.
- **27-dic-2026 local / 28-dic-2026 UTC — Fase 0, caracterización y compilación:** la repetición sobre la rama canónica superó compilación y `policyTest` (`BUILD SUCCESSFUL in 8m 17s`, exit 0). `GuardRuntimeIntegrationTest` pasó 70 assertions con Villager/Monster/Arrow reales y NBT serializado; `GuardContractPolicyTest` pasó 36 assertions e incluye claves NBT, mapping sync 0/1/2, envelope de combate y contrato estático del renderer vanilla. La integración de entidad se conectó después como dependencia de `policyTest`; una ejecución posterior debe verificar ese wiring. La salida antigua BLOCKED queda supersedida por esta entrada.
- **28-dic-2026 — Revalidación de serialización NeoForge:** se añadieron dos aserciones que comprueban que las claves de guardia/rol quedan bajo `NeoForgeData`, la envoltura usada realmente por NeoForge 21.1.249. `guardRuntimeTest` volvió a pasar: `GUARD_RUNTIME_INTEGRATION_TEST: OK (72 assertions)`, `BUILD SUCCESSFUL in 1m 32s`. Una ampliación posterior que carga las entidades guardia de ambos NBT pasó `GUARD_RUNTIME_INTEGRATION_TEST: OK (102 assertions)`, `BUILD SUCCESSFUL in 1m 42s`. La prueba de worldgen reutiliza esa misma clave persistente en las tres entidades de cada plantilla.
- **Smoke visual pendiente:** se verificó Xvfb/Mesa llvmpipe OpenGL 4.6 y se inició un cliente unattended aislado con copia de `VisualWorld`; todavía no se observó `worldReady=true` ni se inspeccionó captura. No contar la sesión como PASS hasta completar esas dos condiciones.
