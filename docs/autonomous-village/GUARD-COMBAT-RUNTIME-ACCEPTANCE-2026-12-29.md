# Aceptación runtime del combate de guardias — 29-dic-2026

**Estado:** PASS para atribución de daño, evento de muerte y crédito de baja de espadachín y arquero en una fixture controlada.  
**Fase 1:** continúa IN_PROGRESS. Esta aceptación cierra el criterio básico de que ambos roles pueden infligir daño real y obtener crédito de baja; no cierra el balance/precisión del arquero contra objetivos con salud completa ni el combate natural en asentamientos completos.

## 1. Alcance y criterio

La prueba anterior de combate (sección 11.10 del informe de Fase 1) era NO CONCLUYENTE: los objetivos desaparecieron, pero el ensayo no observó el origen del daño ni el evento de muerte. No era válido asumir que los guardias los habían matado.

La sonda nueva registra en el servidor:

- LivingDamageEvent.Post: víctima, cantidad de daño aplicada, entidad causante y entidad directa.
- LivingDeathEvent: entidad causante, entidad directa y propietario del proyectil cuando corresponde.
- EntityLeaveLevelEvent: tipo, UUID, posición y RemovalReason, para distinguir una muerte (KILLED) de una retirada/descarga.
- UUID del guardia, UUID del objetivo, selección de GuardCombatGoal, salud, proyectiles y flechas restantes.
- Contador de bajas en GuardProgression.kills(guard) después de que el evento de muerte haya terminado.

El probe se ejecuta solo si se configura la propiedad JVM -Ddevilrpg.guardCombatProbe=true. Sin esa propiedad, sus listeners retornan sin preparar mundo, mutar entidades ni escribir reportes. No se modificaron GuardCombatGoal, GuardLoadout, GuardProgression ni constantes de combate productivas para lograr el PASS.

## 2. Resultado aceptado — run F

**Reporte:** build/visual-tests/reports/guard-combat-runtime-20261229-f/guard-combat-report.txt  
**Traza completa:** build/visual-tests/reports/guard-combat-runtime-20261229-f/guard-combat-event-trace.txt  
**Log del mundo:** build/visual-tests/game/guard-combat-runtime-20261229-f/logs/latest.log  
**Log de sesión:** build/visual-tests/logs/guard-combat-runtime-20261229-f.log  
**GameDir desechable:** build/visual-tests/game/guard-combat-runtime-20261229-f  
**Sesión AegisDesk:** 7dfd7293-c2df-4e10-b6f6-d54f08026da6  
**Entorno:** Minecraft 1.21.1, NeoForge 21.1.249, Java 21, LWJGL 3.3.3+5, Xvfb 1280×720 / Mesa llvmpipe. El cliente llegó a worldReady=true, el servidor integrado inició y el ServerPlayer real se unió. La sesión acabó STOPPED; el display se detuvo y no quedaron procesos huérfanos.

### Fixture exacta

- Jugador conectado Dev, movido por el probe a la plataforma de control Y=80 y puesto explícitamente en GameType.SURVIVAL; el reporte/snapshots confirmaron creative=false durante la observación.
- Dificultad NORMAL; doMobSpawning=false para impedir que spawns ajenos contaminen las dos salas.
- Dos salas cubiertas y aisladas, construidas solo en la copia desechable del mundo.
- Espadachín reclutado por GuardService.recruit, objetivo Zombie sin IA a distancia horizontal 2 bloques y salud inicial vanilla 20.
- Arquero reclutado por GuardService.recruit, objetivo Zombie sin IA a distancia horizontal 12 bloques, dentro de la banda HOLD de GuardArcherRangePolicy. Para esta prueba de atribución de baja se redujo su salud inicial a **5.0/20**; esta reducción pertenece exclusivamente al fixture y no cambia la vida de los zombies del mod.
- El arquero empezó con **64 flechas**, porque la ruta productiva de nuevo recluta GuardLoadout.provisionRecruit provisiona 64. Las plantillas de guarnición persistidas que se inspeccionaron en las pruebas de worldgen tienen 16; no se deben confundir esos dos contratos.

### Métricas y atribución

| Criterio | Espadachín | Arquero |
|---|---:|---:|
| Guardia vivo al final | Sí | Sí |
| Objetivo Zombie | Muerto | Muerto |
| Eventos de daño al objetivo | 6 | 1 |
| Daño aplicado atribuido al guardia | 23.616001 | 5.9040003 |
| Flechas iniciales/restantes | — | 64 / 58 |
| Flechas creadas por el guardia | — | 6 |
| Fuente de muerte | UUID del Villager guardia | UUID del Villager guardia |
| Entidad directa en la muerte | Villager guardia | Arrow propiedad del Villager guardia |
| Evento de muerte atribuido | Sí | Sí |
| Bajas en GuardProgression | 1 | 1 |

La traza registra seis SWORD_TARGET_HURT con causing y direct iguales al UUID del espadachín; después registra SWORD_TARGET_DEATH con el mismo UUID. En el carril del arquero registra ARCHER_TARGET_HURT con causing igual al UUID del arquero y direct igual al UUID de una flecha cuyo owner es ese arquero; ARCHER_TARGET_DEATH conserva la misma atribución. Ambos contadores de progresión terminaron en 1. La prueba no se basó en que la entidad simplemente dejara de estar presente: también observó LivingDeathEvent y RemovalReason.KILLED.

El archivo de reporte comienza exactamente con GUARD_COMBAT_RUNTIME PASS y observationTicks=520.

## 3. Exploraciones previas y clasificación

Las ejecuciones se conservan bajo build/visual-tests; no deben borrarse ni tratarse como PASS:

| Run | Resultado | Motivo / aprendizaje |
|---|---|---|
| A | BLOCKED / COMPILE | El probe usó APIs incompatibles (LivingHurtEvent y MinecraftServer.getDifficulty). Se corrigió a LivingDamageEvent.Post y ServerLevel.getDifficulty. No fue fallo del combate productivo. |
| B | BLOCKED / FIXTURE | El spawn de la copia estaba en Y=-60 y el heightmap devolvió el mínimo del mundo. Se reemplazó por una plataforma controlada a Y=80. |
| C | PARTIAL | El espadachín registró seis impactos y muerte atribuida. Los callbacks cliente/servidor duplicaban conteos de proyectiles; el arquero causó daño, pero el objetivo conservó 1.304 de vida al final. Se filtró instrumentación al ServerLevel. |
| D | PARTIAL / FIXTURE CONTAMINADA | Se observaron salidas de entidades sin causalidad suficiente. La plantilla contenía el datapack devilrpg-guard-render-probe, cuyas funciones load/tick alteraban posición y modo del jugador. No era una fixture aislada. |
| E | PARTIAL / DIAGNÓSTICO | Se desactivó load/tick en la copia y las entidades dejaron de mostrar las retiradas inconsistentes. El espadachín logró muerte atribuida. El arquero impactó una vez en 18 flechas contra Zombie de salud completa (quedó con 13.112/20), pero el jugador estaba en creativo porque el estado estaba persistido; no se acepta como prueba estándar en supervivencia. |
| F | PASS | Datapack load/tick desactivado en la copia, jugador forzado a supervivencia, traza solo servidor, evento de muerte y progresión verificados para ambos roles. |

La plantilla fuente build/visual-tests/game/guard-phase1-template/saves/VisualWorld no se editó. Los tags load.json y tick.json de devilrpg-guard-render-probe se vaciaron exclusivamente en los GameDirs desechables E y F. Cualquier repetición debe volver a crear otra copia y aislar ese datapack; no se debe modificar la plantilla de referencia ni un mundo personal.

## 4. Límite abierto: precisión/tiempo de baja del arquero

El PASS de F demuestra que un arquero de producción puede disparar, impactar, matar y recibir crédito por la baja. No demuestra una tasa de acierto representativa ni cuánto tarda en matar a un Zombie con salud completa.

La exploración E observó, con limitaciones de fixture (jugador en creativo), un impacto de 6.888 después de 18 flechas disparadas contra un Zombie de salud completa a 12 bloques; el objetivo quedó en 13.112/20. Es una muestra pequeña, no una tasa estadística ni una aceptación de balance. Se conserva como señal para una matriz posterior de precisión, no como defecto confirmado.

Antes de ajustar ARROW_SPEED, ARROW_DISPERSION, ARROW_DAMAGE, cooldown o alcance, repetir en supervivencia y en una fixture limpia a distancias representativas (banda RETREAT/HOLD/APPROACH, por ejemplo 7/12/18 bloques), varias ejecuciones por distancia, registrando flechas disparadas, impactos, daño aplicado, tiempo/ticks hasta la baja y distancia real al impactar. No cambiar balance por una única observación.

## 5. Cómo repetir el probe

Código diagnóstico: src/main/java/com/chipoodle/devilrpg/guard/GuardCombatRuntimeProbe.java.

Propiedades JVM (opt-in):

- -Ddevilrpg.guardCombatProbe=true
- -Ddevilrpg.guardCombatProbe.root=/workspace/build/visual-tests/reports/guard-combat-runtime-<run>

Usar Minecraft 1.21.1 / NeoForge 21.1.249 / Java 21, GameDir nuevo, copia desechable del mundo VisualWorld, y un solo cliente/instancia a la vez. Desactivar únicamente en esa copia las funciones de carga/tick del datapack residual:

{"values":[]}

para ambos archivos:
- saves/VisualWorld/datapacks/devilrpg-guard-render-probe/data/minecraft/tags/function/load.json
- saves/VisualWorld/datapacks/devilrpg-guard-render-probe/data/minecraft/tags/function/tick.json

El probe construye la plataforma/salas al entrar el jugador, configura SURVIVAL, crea los dos guardias y objetivos, observa 520 ticks y escribe guard-combat-report.txt y guard-combat-event-trace.txt. El criterio del reporte es deliberadamente estricto: requiere impacto real, baja atribuida a cada guardia y GuardProgression.kills>0 para ambos. Las propiedades ausentes dejan el probe inactivo.

## 6. Estado tras esta aceptación

- **CERRADO PASS:** ataque melee del espadachín, daño real, muerte atribuida y crédito de baja.
- **CERRADO PASS (alcance acotado):** disparo real del arquero, impacto de su flecha, muerte atribuida y crédito de baja cuando el objetivo está a 5/20 HP.
- **NO ACEPTADO TODAVÍA:** precisión y tiempo de baja del arquero frente a enemigos con salud completa en una matriz de distancias y repeticiones.
- **FASE 1 continúa IN_PROGRESS:** siguen pendientes las caras/inspección interior de asentamientos, más biomas/relieves, cobertura de ambas variantes y muestreo 3D de solapamientos con estructuras vanilla.
- No iniciar Fase 2/3 (reclutamiento/compañero) hasta cerrar el resto de criterios de Fase 1. La resurrección permanece en evaluación, sin autorización de implementación.

## 7. Addendum 30-dic-2026 — matriz de precisión del arquero ya ejecutada (MEDIDA, no aceptada como balance)

La sonda opt-in `src/main/java/com/chipoodle/devilrpg/guard/GuardArcherAccuracyRuntimeProbe.java` ya existe en el código del HEAD actual (sin cambios productivos de balance) y su última ejecución conservada es el GameDir desechable `build/visual-tests/game/guard-archer-accuracy-20261229-e`. El reporte está en `build/visual-tests/reports/guard-archer-accuracy-20261229-e/guard-archer-accuracy-report.txt`, con traza `guard-archer-accuracy-event-trace.txt`.

- **Fixture:** `playerCreative=false` (supervivencia), `difficulty=NORMAL`, `doMobSpawning=false`, 12 ensayos = 3 réplicas × 4 distancias horizontales (7.0, 12.0, 15.5, 18.0 bloques). Objetivo: Zombie sin IA de 1,000 HP (la salud alta evita que la muerte trunque la muestra de impactos). Observación 700 ticks por ensayo. La sonda no modifica `GuardCombatGoal` ni sus constantes.
- **Resultado agregado (por distancia):**

| Distancia planificada | Ensayos | Flechas | Impactos atribuidos | Precisión agrupada | Daño del guardia | Eventos de daño no-flecha | Objetivo vivo al final |
|---:|---:|---:|---:|---:|---:|---:|---|
| 7.0 | 3 | 69 | 6 | 8.7% | 39.36 | 0 | 3/3 |
| 12.0 | 3 | 71 | 11 | 15.5% | 66.91 | 33 | 3/3 |
| 15.5 | 3 | 69 | 18 | 26.1% | 110.21 | 1 | 3/3 |
| 18.0 | 3 | 0 | 0 | 0% | 0 | 0 | 3/3 |

- **Observaciones de la traza:** a 18 bloques el arquero no adquirió objetivo (`goalEnemyMatches=false`, 0 disparos) en los tres ensayos; a 12 bloques el guardia se acercó hasta ~8.42 bloques y se registraron 33 eventos de daño causados por el guardia cuerpo a cuerpo (no atribuidos a flechas); a 7 y 15.5 el blanco permaneció a distancia. Ningún objetivo murió, así que esta matriz **no mide tiempo de baja**; el escenario con objetivo de 5/20 HP de la sección 11.16 sí verificó atribución de muerte, pero con alcance acotado.
- **Clasificación:** `MEASURED` — evidencia de precisión/alcance en supervivencia contra salud completa, **no** una aceptación de balance ni un PASS de tiempo de baja. No se cambió dispersión, daño, cooldown ni alcance. Cualquier ajuste futuro requiere decisión explícita y una matriz con tiempo hasta la baja; la elección de distancias del guardia (HOLD/APPROACH/RETREAT) también forma parte del comportamiento observado.
- **Nota 30-dic-2026 (tarde):** el ensayo `range12.0_rep2` de esta matriz registró 33 `otherDamageEvents` de un villager `f852cb34-b9ad-400c-953e-9bfa3d28c559` que no era ninguno de los 12 guardias del probe (guardia externo presente en el mundo de la copia). La ejecución limpia posterior de la matriz de tiempo de baja (Zombie de 20 HP, mundo con el jugador en el spawn mundial) tiene `otherDamageEvents=0` en los 9 ensayos y se documenta en [PHASE1-INTERIOR-ROUNDTRIP-AND-ARCHER-TTK-2026-12-30.md](PHASE1-INTERIOR-ROUNDTRIP-AND-ARCHER-TTK-2026-12-30.md) §3: 8/9 bajas por flecha del arquero, TTK mediano 61.5/36.9/14.8 s a 7/12/15.5 bloques, un caso a 7 bloques sin baja en 1400 ticks y 0 daño ajeno. La sonda admite ahora `targetHealth`, `distances` y `observationTicks` opt-in (defaults: 1000 HP, 7/12/15.5/18, 700 ticks).

## 8. Addendum 30-dic-2026 — estado de Fase 1 tras el muestreo 3D

El muestreo ampliado de solapamientos 3D con estructuras vanilla se documenta en `GUARD-SETTLEMENTS-OVERLAP-SAMPLING-2026-12-30.md`: 0 intersecciones 3D en las muestras medidas, con literatura y límites explícitos. Los criterios aún abiertos de Fase 1 se listan en `PENDIENTE.md` y en la sección 12 del informe de Fase 1; no se inicia Fase 2/3.
