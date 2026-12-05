# Corrección de prioridad del rescate acuático de guardias

**Fecha:** 04-dic-2026  
**Repositorio:** `chipoodle/DevilRpg`  
**Rama:** `feature/autonomous-village`  
**HEAD base validado:** `bdb05a515afe254cf55c387269ad3c6c2ce5d669`  
**Estado:** escenario runtime REST_PRIORITY PASS 15/15 tras corregir el rearme prematuro en el aire; revalidación completa `gradle test` PASS (04-dic, 8m04s) después de retirar `sleeping` como bloqueo del rescate; regresiones runtime restantes pendientes; cambios locales aún no publicados.

## Causa confirmada por inspección del flujo

La recuperación acuática del guardia podía no arrancar por tres condiciones independientes:

1. `canUse()` evaluaba descanso y turno de guardia antes de que el controlador tuviera un episodio registrado. Un guardia que entraba al agua durante el descanso podía no iniciar el rescate.
2. Aunque se evitara el bloqueo por descanso, el flujo normal todavía exigía un destino de patrulla/retorno/almacén. Si no encontraba uno, `canUse()` devolvía `false` y el controlador no recibía ticks.
3. Al agotar el presupuesto, `canContinueToUse()` liberaba el Goal. Como el Goal ya no recibía ticks, el controlador no podía observar por sí mismo la salida posterior del agua y reiniciar el episodio agotado.

## Corrección aplicada

- `GuardWaterEscapePolicy.shouldPrioritizeRescue(...)` concede prioridad desde el primer tick de agua a un guardia adulto con presupuesto disponible; el estado de sueño no bloquea una recuperación de supervivencia y no forma parte de la política.
- `canUse()` inicia el Goal directamente para el rescate, sin exigir un puesto, calle o almacén. Asigna provisionalmente `villager.blockPosition()`; el controlador sustituye el destino por una orilla segura mediante el adaptador Brain/`WALK_TARGET`.
- `tick()` recupera un destino provisional si el Goal ya estaba activo y su destino se volvió nulo mientras el guardia sigue en agua.
- El combate conserva prioridad dentro de `tick()`; el controlador acuático no obtiene un segundo propietario de movimiento.
- Al evaluar nuevamente el Goal en suelo seco, `shouldResetEpisode(...)` permite cancelar el episodio y rearmar un nuevo presupuesto. No se reinicia mientras el guardia siga en el agua ni durante una salida aérea.
- El descanso y las asignaciones normales vuelven a operar fuera del agua. No se cambian los umbrales físicos, la búsqueda de orillas, el presupuesto máximo ni las reglas de soporte/colisión.

## Archivos modificados

- `src/main/java/com/chipoodle/devilrpg/entity/goal/GuardWaterEscapePolicy.java`
- `src/main/java/com/chipoodle/devilrpg/entity/goal/VillagerGuardGoal.java`
- `src/test/java/com/chipoodle/devilrpg/entity/goal/GuardWaterEscapePolicyTest.java`
- `src/test/java/com/chipoodle/devilrpg/entity/WaterEscapeControllerTest.java`

## Validación ejecutada

Comando exacto:

```bash
gradle compileJava compileTestJava policyTest
```

- Java 21, Gradle Wrapper 8.8, directorio `/workspace`.
- Resultado final: **BUILD SUCCESSFUL**, exit code `0`, duración `7m 7s`.
- `compileJava`: PASS.
- `compileTestJava`: PASS.
- `policyTest`: PASS.
- `GUARD_WATER_ESCAPE_POLICY_TEST`: 9 aserciones.
- `WATER_ESCAPE_CONTROLLER_TEST`: 119 aserciones, incluyendo agotamiento → evaluación en seco → reinicio → nuevo episodio independiente.
- `GUARD_MARCH_POLICY_TEST`: 11 aserciones.
- `MINION_HEALTH_PRESERVATION_POLICY_TEST`: 9 aserciones.
- Las demás pruebas incluidas en `policyTest` también finalizaron en OK.

La validación se ejecutó sobre el árbol de trabajo con base en HEAD `bdb05a51` y los cuatro archivos modificados descritos arriba. No debe atribuirse este PASS a un commit nuevo.

## Estado Git y preservación

- Rama local: `feature/autonomous-village`.
- Comparación con `origin/feature/autonomous-village`: `identical` en commits; ambos siguen en el HEAD base indicado.
- Cuatro archivos modificados, ninguno staged.
- Sigue existiendo el checkpoint histórico reconstruido no rastreado: `docs/autonomous-village/2026-12-03-MASTER-CHECKPOINT-RECONSTRUIDO.md`.
- Stash preservado: `1ea2b1c6aa2aa98d5cabdc63316159e755d16403`. No se eliminó ni se intentó aplicar de nuevo.
- No se ejecutó `clean`, reset, checkout, borrado de mundos ni limpieza de evidencia.

## Pendiente obligatorio: runtime

La suite de políticas no demuestra el comportamiento de un aldeano real. En una instancia/mundo de prueba aislado se debe comprobar:

1. Guardia en agua durante descanso programado, con y sin `restTicks`.
2. Guardia en agua sin puesto de patrulla disponible y sin destino previo.
3. Guardia en agua mientras existe una marcha programada: no debe ir a la guarida ni al almacén.
4. Guardia en agua con enemigo cercano: combate primero; rescate se reanuda al terminar el combate.
5. Orilla válida: sale del agua, recupera su tarea anterior y no pierde identidad/turno/equipo.
6. Sin orilla válida: consume solo el presupuesto permitido, no entra en loop y vuelve a habilitar un episodio nuevo después de alcanzar suelo seco.
7. Regresión: patrulla, revisión diaria de equipo, retorno al pueblo y descanso continúan funcionando fuera del agua.

## Evidencia runtime — 04-dic-2026

Todas las ejecuciones usaron GameDir y mundos nuevos bajo `build/water-escape-lab/`; no se abrió ni modificó el mundo original.

### Run B — prioridad durante descanso: PASS (8/8)

- Run: `guard-water-priority-20261204b`.
- Comando: init script aislado `guard-water-priority-20261204b-init.gradle`, tarea `runServer`, Java 21.
- Resultado: `summary.json` verdict `PASS`, 1817 ticks, exit code 0.
- Fixture comprobó `restTurn=true`, `trainingTurn=false`, destino inicialmente `null`.
- Goal arrancó en gameTime 1801; primer intento en 1817; el guardia siguió en agua y el destino provisional no fue sustituido por retorno, almacén o marcha.
- Ocho comprobaciones PASS.

### Run D — prioridad y selección de orilla: PASS (10/10)

- Run: `guard-water-priority-20261204d`.
- Resultado: `summary.json` verdict `PASS`, 1817 ticks, exit code 0.
- Además de las ocho comprobaciones anteriores, se confirmó selección de orilla segura `-12,-61,-12` y `WALK_TARGET=-12,-61,-12`, con controlador activo.
- Diez comprobaciones PASS. Esto demuestra que el rescate solicita navegación hacia una orilla; **no demuestra todavía que el guardia complete físicamente el recorrido y salga del agua**, porque la campaña termina al confirmar el primer objetivo de navegación.

### Intentos de fixture no contabilizados como defectos de producción

- Run C (`guard-water-priority-20261204c`) terminó FAIL porque el parche de la fixture no sustituyó el bloque de agua debido a diferencias CRLF/LF. El probe generado conservó el estanque sellado; por eso no encontró orilla. La inspección confirmó que la fuente de producción no era la causa. Se normalizó el texto de la copia y se añadió una guarda de verificación antes de compilar; Run D validó la fixture corregida.
- Run E no llegó a iniciar el servidor: el init script rechazó su propia fixture porque la guarda todavía esperaba `ring <= 10` mientras el escenario de salida física redujo el agua a `ring <= 4`. Se corrigió la guarda del script; no se creó ni ejecutó mundo en ese intento.

### Run H — observación física: FAIL del probe, no de producción

- Run: `guard-water-priority-20261204h`; GameDir aislado y verificado bajo `build/water-escape-lab/guard-water-priority-20261204h/game`.
- El guardia salió del agua, pero el probe terminó inmediatamente al observar `!isInWater()` aunque todavía estaba en el aire (`drySupport=false`). El resultado no demostraba aterrizaje y no se atribuyó como defecto de producción.
- Causa de prueba: condición de cierre prematura en `WAIT_SHORE_EXIT`. Se corrigió en la variante I para esperar soporte seco y Goal registrado.

### Run I — salida física a orilla: PASS (13/13)

- Run: `guard-water-priority-20261204i`; Java 21; Gradle Wrapper 8.8; exit code 0; duración aproximada 6m09s.
- GameDir verificado por el init script y por `FMLPaths.GAMEDIR`: `/workspace/build/water-escape-lab/guard-water-priority-20261204i/game`. El mundo fue nuevo y privado.
- `summary.json`: verdict `PASS`, escenario `REST_PRIORITY`, 1952 ticks, `episodeResets=1`.
- 13/13 comprobaciones PASS: ventana de descanso; destino inicial nulo; Goal arrancado durante descanso; episodio acuático; Goal activo tras primer intento; sin takeover de almacén/marcha; orilla segura; solicitud de navegación; salida física del agua; soporte sólido seco; Goal registrado.
- Evidencia final: `guardPos=-8.48,-60.10,-6.85`, `drySupport=true`, `goalRunning=true`, `tracking=true`; orilla seleccionada `-9,-61,-8`; `WALK_TARGET` apuntó a esa orilla.
- Nota de fixture: el registro inicial del guardia en gameTime 1800 reportó `inWater=false`; el episodio acuático se observó después (gameTime 1831). El probe esperó el episodio real y la salida física; por ello PASS acredita el recorrido observado, aunque conviene estabilizar el spawn acuático para campañas posteriores.

### Run J — guardia iniciado sumergido y criterio físico: PASS (14/14), con hallazgo adicional

- Run: `guard-water-priority-20261204j`; GameDir aislado y confirmado en `build/water-escape-lab/guard-water-priority-20261204j/game`; Java 21; exit code 0; 1951 ticks.
- Se elevó el spawn 0.10 bloques y el probe exigió que el Goal arrancara mientras `isInWater()` era verdadero. `GOAL_STARTED_DURING_REST_WHILE_SUBMERGED` quedó registrado en gameTime 1801; primer objetivo de orilla en 1816.
- La salida inicial del agua ocurrió en gameTime 1818 en el aire (`pos=-0.52,-59.03,-0.51`), sin soporte seco. El controlador dejó de rastrear y el probe registró `episodeResets=1`; el guardia volvió a entrar al agua en gameTime 1830, obtuvo otro intento en 1950 y llegó a soporte seco en 1951.
- El recorrido físico terminó PASS 14/14, pero la traza reveló un defecto real: `WaterEscapeController.tickEpisode()` interpretaba cualquier `!isInWater()` como fin del episodio, aunque la entidad siguiera en el aire. En el Goal de zombi también había un `controller.cancel()` incondicional al salir del agua. El reinicio del presupuesto debe esperar soporte seco confirmado, no solo salir del volumen de agua.

### Run K — no reiniciar episodio durante el salto: PASS (15/15)

- Run: `guard-water-priority-20261204k`; Java 21; Gradle Wrapper 8.8; exit code 0; 1937 ticks.
- GameDir aislado y verificado por `FMLPaths.GAMEDIR`: `/workspace/build/water-escape-lab/guard-water-priority-20261204k/game`.
- El probe exigió que el Goal iniciara mientras el guardia estaba sumergido y añadió instrumentación para distinguir cualquier reset prematuro del reset posterior a soporte seco.
- En gameTime 1819 el guardia salió temporalmente del agua en el aire. `tracking=true`, `attempts=1` y `episodeResets=0` se conservaron. Reingresó al agua sin recibir un presupuesto nuevo.
- En gameTime 1937 llegó a soporte sólido seco (`guardPos=-8.02,-61.00,-7.34`); solo entonces se registró `WATER_EPISODE_RESET`, con `drySupport=true`. El Goal seguía registrado. `episodeResets=1`, `prematureEpisodeReset=false`.
- 15/15 checks PASS, incluido `episode_not_reset_while_airborne`.

### Corrección de producción aplicada

- `WaterEscapeController` ya no interpreta `!isInWater()` como llegada a tierra. El episodio se conserva durante el vuelo y solo se reinicia con `isOnDryGround`: entidad apoyada (`onGround`), fuera del agua, sin fluido en pies/soporte y con forma de colisión sólida en el bloque de apoyo.
- `VillagerGuardGoal` rearma el episodio al confirmar suelo seco tanto en `canUse()` como en `tick()`, para cubrir Goal detenido y Goal que continúe con otra tarea.
- `AggressiveZombieEntity.EscapeWaterGoal` deja de llamar `controller.cancel()` incondicionalmente al salir del agua; conserva el presupuesto durante saltos y lo cancela al confirmar suelo seco.
- Validación estática posterior: `compileJava`, `compileTestJava` y `policyTest` PASS; `WATER_ESCAPE_CONTROLLER_TEST` 137 assertions; `GUARD_WATER_ESCAPE_POLICY_TEST` 10 assertions. El gate completo `gradle test` también PASS (exit 0, 7m47s): `FOOD_INTEGRATION_TEST`, `FOOD_STATE_NBT_TEST`, `SKILL_CAPABILITY_INTEGRATION_TEST` 416 assertions, `VILLAGE_PERSISTENCE_INTEGRATION_TEST` 648 assertions, POI persistence 15 casos sin fallos y el resto de `policyTest`/contratos. El entorno emitió warnings JNA/OSHI al consultar hardware, pero no afectaron el resultado. `gradle lint --strict` no está disponible: el proyecto no define una tarea `lint`.

## Pendiente runtime

1. Verificar que al quedar seco se reanuda el ciclo normal de descanso, patrulla, equipo y retorno.
2. Probar marcha programada y combate durante el rescate.
3. Probar agotamiento sin orilla, rearme al llegar a suelo seco y regresiones de patrulla/equipo/retorno/descanso.
4. Validar el mismo comportamiento de salida aérea y rearme para `AggressiveZombieEntity` en una campaña dedicada.


Por tanto, **la salida física a una orilla con soporte seco y la conservación del episodio durante un salto están demostradas en REST_PRIORITY (Run K)**. El fixture coloca al guardia dentro del volumen de agua y espera a que el primer tick físico confirme `isInWater=true` antes de aceptar el arranque del Goal. Las regresiones completas y la validación runtime de zombies siguen abiertas. Mantener el mundo original intacto y usar GameDir/mundos desechables con la política unattended vigente. Procedimiento reproducible: `2026-12-04-RUNTIME-ISOLATION-AND-TEST-PROCEDURE.md`.
