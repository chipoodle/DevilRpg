# PENDIENTES CONFIRMADOS — DevilRPG

**Actualizado:** 28-dic-2026 (hora local; matriz `policyTest` ejecutada sin fallos en dos segmentos —la invocación agregada agotó 900 s— y colocación Jigsaw/guardias validada en cliente)  
**Fuente operativa:** [ESTADO-ACTUAL.md](ESTADO-ACTUAL.md)  
**Evidencia runtime:** [aceptación 27-dic-2026](autonomous-village/RUNTIME-ACCEPTANCE-2026-12-27.md), [pruebas unattended](autonomous-village/TESTING-UNATTENDED-RUNTIME.md) y [addendum histórico del 22-dic](autonomous-village/TECHNICAL-AUDIT-2026-12-22-ADDENDUM.md)

## Estado del backlog funcional

No hay defectos funcionales reproducibles confirmados en los sistemas cerrados. El diseño de **asentamientos militares y guardia compañero** fue aprobado el 27-dic-2026. La Fase 0 está PASS: `GuardRuntimeIntegrationTest` pasó 102 assertions (incluye recreación de seis entidades NBT reales con `EntityType.create`) y `GuardContractPolicyTest` 36. La Fase 1 tiene estructura, placement, tag de biomas, pool y dos plantillas NBT; `MilitarySettlementWorldgenContractTest` pasó 124 assertions. La colocación manual Jigsaw en cliente confirmó `template=1 structure=1 villagers=8`. La prueba de `random_spread` pasó 40,386 assertions en 8 semillas y 13,448 candidatos; la separación mínima observada entre candidatos de regiones adyacentes fue 41 chunks (no es garantía de distancia entre estructuras finalmente aceptadas). `LocateCommand` encontró worldgen natural en cinco semillas: `987654321` (`locate_success=1`), `20261228` (`locate_distance_chunks=497`), `123456789` (`locate_success=1`, con datapack corregido únicamente en una copia desechable), `42` (`locate_distance_chunks=1767`) y `20261229` (`locate_distance_chunks=416`). Las distancias numéricas son desde el spawn hasta el asentamiento localizado, no entre asentamientos; `/locate` reporta bloques, aunque la etiqueta original de la sonda decía `locate_distance_chunks`. La invocación única de `policyTest` agotó 900 s; las dependencias nuevas y la primera parte de la matriz pasaron antes del timeout, y las 42 clases restantes pasaron en un segundo segmento (`BUILD SUCCESSFUL in 2m 23s`). Todas las clases de la matriz se ejecutaron sin fallos en dos segmentos, pero no se declara PASS del job agregado de una sola invocación. La Fase 1 sigue IN_PROGRESS: 17 `StructureStart` serializados en tres muestras; gap local mínimo observado de 1,088 bloques entre bounding boxes en regiones adyacentes; ambas plantillas están materializadas en una muestra por variante. Falta ampliar a otros biomas/relieves, exclusiones vanilla a escala amplia, inspección visual cercana/interiores, comparación de renderer y validación de persistencia de guardias tras recarga. La resurrección sigue expresamente en evaluación. Consulta [diseño](autonomous-village/GUARD-SETTLEMENTS-AND-COMPANION-DESIGN.md), [Fase 0](autonomous-village/GUARD-SETTLEMENTS-PHASE-0-AUDIT-2026-12-27.md), [Fase 1](autonomous-village/GUARD-SETTLEMENTS-PHASE-1-WORLDGEN-2026-12-28.md) y [bitácora](autonomous-village/GUARD-SETTLEMENTS-AND-COMPANION-IMPLEMENTATION-LOG.md). La aceptación TCP de dificultad y el ticking natural de IA a distancia son evidencias distintas: el primer arnés valida el snapshot one-shot; el segundo confirmó `DISTANT_NATURAL_AI_RUNTIME PASS checks=22`, dos clientes conectados, cuatro mobs de producción, chunks entity-ticking y 120 ticks naturales por entidad en regiones a más de 3,000 bloques del spawn compartido. No hay defecto confirmado en ese escenario.

## Decisiones de producto y extensiones

Esta sección distingue diseños aprobados que aún no se implementan de decisiones que siguen abiertas. No convertir una propuesta base o una decisión pendiente en un requisito definitivo.

| Tema | Lo que existe hoy | Decisión/acción futura posible | Estado |
|---|---|---|---|
| Asentamientos militares y guardia compañero | Existe `guard/` y la API preparada `GuardService.recruit`; aún no existen interfaz de reclutamiento, ownership, seguimiento, equipo administrable ni árboles Guerrero/Arquero/Mago. Fase 0: `GuardRuntimeIntegrationTest` PASS (102 assertions) y `GuardContractPolicyTest` PASS (36). Fase 1: Jigsaw, estructura `devilrpg:military_settlement`, `random_spread` 80/40 con exclusión declarada de aldeas vanilla, tag de biomas, pool y dos plantillas 25×12×25; contrato estático 124 assertions. Cliente: `template=1 structure=1 villagers=8`. Distribución algorítmica: PASS (40,386 assertions / 8 semillas / 13,448 candidatos; mínimo observado 41 chunks entre candidatos adyacentes). Worldgen natural: 17 `StructureStart` en tres muestras: cinco en cinco semillas distintas, cinco en una partida multipunto remota y siete en una cuadrícula local 5×5 de semilla 42. En la cuadrícula, el menor gap observado entre bounding boxes en regiones adyacentes fue 1,088 bloques. La materialización física quedó PASS para `core_spruce` en una copia de semilla 42: 9/9 chunks `minecraft:full`, 2,100 bloques no-aire y 883 bloques de la categoría filtrada de abeto/accesorios en la huella. La materialización de `core_dark_oak` también quedó PASS en copia de semilla 42: 4/4 chunks `minecraft:full`, 2,262 bloques no-aire y 729 bloques de roble oscuro/accesorios en la huella; superficie Y=72..87 (media 76.67). Ambas plantillas están materializadas en una muestra por variante. Falta repetir en otros relieves/biomas y revisar visualmente a nivel de suelo. Las distancias observadas (497, 1,767 y 416 bloques en tres semillas) son desde el spawn; no miden separación entre asentamientos. | Las clases de la matriz `policyTest` se ejecutaron sin fallos en dos segmentos; la invocación agregada agotó 900 s, así que no marcar el job único como PASS. Continuar con más biomas/relieve, excluir o medir solapamientos con estructuras vanilla a escala amplia, inspección diurna cercana/interiores y renderer vanilla/guardia, y persistencia tras cierre normal/recarga. No iniciar Fase 2 hasta cerrar estos criterios. | **DISEÑO APROBADO; FASE 0 PASS; COLOCACIÓN MANUAL Y DISTRIBUCIÓN ALGORÍTMICA FASE 1 PASS; LOCALIZACIÓN NATURAL EN CINCO SEMILLAS PASS; FASE 1 IN_PROGRESS.** Informe: `autonomous-village/GUARD-SETTLEMENTS-PHASE-1-WORLDGEN-2026-12-28.md`. |
| Resurrección del guardia compañero | No existe sistema de guardia caído, registro de alma ni altar ritual de resurrección. | Evaluar y decidir reglas, lugar, costes, penalizaciones, recuperación de equipo y exclusividad antes de implementarla. | **EN EVALUACIÓN; NO APROBADA COMO REQUISITO FINAL.** |
| Dificultad y probabilidad de spawn | El escalado de atributos de Zombie/Vex usa `ServerLevel.getSharedSpawnPos()` directamente. `maxThreatExtraDifficulty` ya pertenece a cada `SpawnScaleProfile`; el multiplicador y su configuración global fueron retirados. Zombie/Vex conservan `0.8` (+80%); Cultivator y guardias reutilizan el perfil Zombie. La probabilidad del Zombie mide la distancia del jugador al anchor (normalmente inicializado desde el spawn compartido) y conserva fallback al spawn personal si falta el anchor. | Mantener separados el origen geográfico compartido y el anchor usado por la probabilidad de intento. Revisar el fallback solo si aparece un caso reproducible sin anchor. | Migración per-profile implementada; fallback sin defecto reproducido |
| Multiplayer real de dificultad compartida | Harness de aceptación TCP ejecutado en servidor dedicado limpio, con dos GameDirs y displays independientes. `TcpClientB` y `TcpClientA` se conectaron simultáneamente; ambos `ServerPlayer` tenían conexiones Netty abiertas. Los dos zombies a 1,000/2,000 bloques del spawn compartido recibieron vida 20.6404194/31.2322097, coincidente con `SpawnScaleProfile`; `TCP_MULTIPLAYER_DIFFICULTY_RUNTIME PASS checks=10`. Ese escenario usa el snapshot one-shot y no evalúa ticking natural. El harness separado `distant-natural-ai` ya cubrió esa limitación (`DISTANT_NATURAL_AI_RUNTIME PASS checks=22`). | Mantener separadas ambas coberturas; no reabrir la aceptación TCP ni inferir defectos a partir de su `aiStep=0`. | **CERRADO PASS — TCP y ticking natural distante** |
| Cama del refugio y persistencia de decoración | Persistencia en dos JVM PASS (`checks=11`) para mesa, ambas mitades, muebles, luces, BlockEntities, UUID/metadata y expiración. La aceptación posterior con un cliente real usó `ServerPlayer` conectado, noche vanilla (`dayTime=18001`, `isDay=false`), interacción `SUCCESS`, `sleeping=true` y ambas mitades ocupadas (`SHELTER_BED_SLEEP_CLIENT_RUNTIME PASS checks=8`). | No requiere acción adicional; no se debilitó ninguna regla vanilla. | **CERRADO PASS** |

La identidad Java `AggressiveVexEntity` ya está implementada. El registry ID persistido `frost_vex` se conserva por compatibilidad; no hacer rename/migración de ID por limpieza cosmética. La probabilidad de intento de spawn del Zombie usa el anchor por jugador (normalmente igual al spawn mundial, inicializado al entrar), con fallback personal si está ausente; la escala de atributos de la entidad no utiliza ese fallback. No se ha reproducido una falla de inicialización. La referencia geográfica compartida también está implementada. Consulta [AI-START-HERE.md](AI-START-HERE.md), [ARCHITECTURE-AND-COMPONENTS.md](ARCHITECTURE-AND-COMPONENTS.md) y [WORLD-GLOBAL-DIFFICULTY-AND-SPAWNPROFILE-DESIGN.md](autonomous-village/WORLD-GLOBAL-DIFFICULTY-AND-SPAWNPROFILE-DESIGN.md).

## Pendientes administrativos del repositorio

El sueño de la cama, la aceptación TCP simultánea y el ticking natural de IA distante están cerrados en runtime (`SHELTER_BED_SLEEP_CLIENT_RUNTIME PASS checks=8`; `TCP_MULTIPLAYER_DIFFICULTY_RUNTIME PASS checks=10`; `DISTANT_NATURAL_AI_RUNTIME PASS checks=22`). La nueva prueba natural usó un servidor dedicado y dos clientes independientes en GameDirs desechables; los jugadores se situaron aproximadamente a 3,080 bloques del spawn, los chunks se mantuvieron entity-ticking de forma natural, Zombie y Vex avanzaron 120 ticks cada uno y coincidieron objetivos/escalado de perfil. Reporte local: `build/distant-natural-ai-run-2/reports/distant-natural-ai-report.txt`. La validación CI #35 para la base anterior `5ae22191` terminó SUCCESS (Checkstyle 35s; build 1m35s) y no ejecutó Minecraft; esta evidencia runtime es independiente de CI.

- **Historial GitHub Actions:** CI #27, #28 y #29 también finalizaron PASS; CI #29 terminó `BUILD SUCCESSFUL in 2m 27s` con `--warning-mode all`. La última CI anterior a esta continuación fue #35 para `5ae22191`, resumida arriba; su alcance fue Checkstyle, build y suites automatizadas, no ejecución de Minecraft.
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
