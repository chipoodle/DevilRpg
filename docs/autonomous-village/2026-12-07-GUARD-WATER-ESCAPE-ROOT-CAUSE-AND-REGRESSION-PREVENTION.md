# Rescate acuático de guardias — causa raíz, corrección y prevención de regresiones

**Fecha de trabajo:** 2026-12-07  
**Área:** `WaterEscapeController`, `VillagerGuardGoal`, navegación Brain/`WALK_TARGET`  
**Rama:** `test/guard-water-rescue-runtime`  
**Estado de cierre:** prueba focal PASS (154 aserciones) y aceptación runtime integrada PASS (21 checks, 0 FAIL).

## 1. Resumen del defecto

Un guardia podía alcanzar visualmente una orilla y, aun así, volver al mismo cuerpo de agua. No era simplemente un problema de selección de orilla ni de cálculo de terreno: el defecto principal era una pérdida prematura de la propiedad de navegación del rescate.

El controlador exigía confirmar soporte seco estable durante 20 ticks. Sin embargo, durante ese intervalo, su rama de salida del agua devolvía `false`. El `VillagerGuardGoal` interpretaba ese valor como que el rescate ya no controlaba el movimiento y reanudaba inmediatamente la ruta estratégica del guardia. Esa ruta sobrescribía el `WALK_TARGET` que apuntaba a la orilla. El objetivo estratégico podía dirigirlo de nuevo al agua antes de que se completara la confirmación de suelo firme.

## 2. Secuencia causal exacta

1. El guardia entra en agua; `WaterEscapeController` abre un episodio y selecciona una orilla segura.
2. El controlador solicita navegación Brain hacia esa orilla y, mientras el guardia está en agua, aplica el impulso de escape con su cooldown.
3. El guardia sale del volumen de agua. Puede estar apoyado en suelo seco o atravesar brevemente un tick aéreo.
4. La política de guardias comienza a acumular observaciones de soporte seco. El umbral es 20 observaciones en ticks distintos; varias evaluaciones del Goal en el mismo tick cuentan una sola vez. Se toleran hasta 4 ticks aéreos breves, pero reingresar al agua reinicia la ventana inmediatamente.
5. **Comportamiento defectuoso:** mientras no se alcanzaban los 20 ticks, `tickEpisode(...)` devolvía `false`. El Goal continuaba con el retorno/objetivo estratégico y llamaba a `VillageManager.caminarHacia(villager, destino, VELOCIDAD)`.
6. Esa llamada reemplazaba el destino de orilla en el Brain/`WALK_TARGET`. El guardia era atraído de vuelta al agua y el ciclo podía repetirse.
7. El defecto se agravaba en escenarios con un destino de retorno lejano: el rescate parecía funcionar, pero el guardia perdía el objetivo de orilla antes de que la confirmación se estabilizara.

La rama de rescate se ejecuta antes del retorno, entrenamiento, almacén y marcha en `VillagerGuardGoal.tick()`. Por eso la señal de propiedad de movimiento del controlador es un contrato de control, no solo un resultado informativo.

## 3. Corrección implementada

En `src/main/java/com/chipoodle/devilrpg/entity/WaterEscapeController.java`, la rama `!inWater` ahora sigue este orden:

1. Si el episodio está en seguimiento y `confirmDrySupport(...)` alcanza el umbral, registra el cierre sobre soporte seco, reinicia el episodio y devuelve `false`. A partir de ese momento el Goal puede reanudar su navegación estratégica.
2. Si el episodio sigue en seguimiento pero todavía no se confirma soporte seco, conserva la propiedad de movimiento: si el escape está activo y hay una orilla seleccionada, vuelve a solicitar navegación hacia esa misma orilla.
3. Durante esta fase seca de confirmación no aplica impulsos nuevos. La física del salto ya sacó al guardia del agua; solo se conserva el destino de rescate.
4. Devuelve `true` mientras el episodio siga pendiente, impidiendo que el Goal sobrescriba el destino de orilla con el retorno.
5. Si no existe episodio en seguimiento, devuelve `false` como antes.

Este cambio mantiene el rescate como propietario temporal de navegación hasta que el soporte seco esté confirmado. No cambia la política de selección de orillas ni añade curación, teletransporte o impulsos extra.

### Invariantes que deben permanecer

- Mientras `tracking == true` y el episodio no se haya confirmado/cancelado, el Goal no puede reemplazar el objetivo de orilla por el destino estratégico.
- Durante la confirmación seca, el controlador puede reafirmar navegación a la misma orilla, pero no debe emitir impulsos adicionales.
- Reingresar al agua reinicia de inmediato el contador de soporte seco.
- Solo observaciones en ticks distintos cuentan para el umbral.
- Un breve intervalo aéreo de hasta 4 ticks conserva observaciones previas; una ausencia de soporte más larga reinicia la ventana.
- Tras alcanzar el umbral, el episodio se reinicia exactamente una vez y libera la navegación al Goal.
- Los zombies conservan su umbral histórico de 1 tick. No deben heredar la espera de 20 ticks reservada al guardia.

## 4. Pruebas unitarias y tarea de ejecución

Se añadió el caso `testDryExitRetainsShoreNavigationUntilConfirmed()` a:

`src/test/java/com/chipoodle/devilrpg/entity/WaterEscapeControllerTest.java`

El caso comprueba:
- existencia de una orilla activa antes de salir del agua;
- retención de propiedad de navegación después de la primera observación seca;
- reafirmación del mismo destino de orilla;
- ausencia de impulsos adicionales una vez fuera del agua;
- conservación del rescate durante 19 observaciones secas;
- liberación de la navegación solo al completar la observación número 20.

**Resultado confirmado:** `WATER_ESCAPE_CONTROLLER_TEST: OK (154 assertions)`; Gradle `BUILD SUCCESSFUL`.

### Por qué existe `waterEscapeControllerTest`

En este repositorio, la tarea `test` agrega explícitamente `policyTest`, `villagePersistenceTest`, `skillCapabilityTest`, `poiPersistenceSelftest`, `navScenarioContractTest` y `foodTestSuite`. Pasar `--tests` no evita que se ejecuten las dependencias agregadas por el grafo Gradle. Una ejecución anterior inició `foodIntegrationTest` y terminó agotando el límite de 180 segundos (exit 137).

Para evitar suites ajenas, se añadió a `build.gradle` una tarea independiente:

```groovy
tasks.register('waterEscapeControllerTest', JavaExec) {
    group = 'verification'
    description = 'Ejecuta únicamente WaterEscapeControllerTest, sin suites ajenas.'
    dependsOn tasks.named('testClasses')
    classpath = sourceSets.test.runtimeClasspath
    mainClass = 'com.chipoodle.devilrpg.entity.WaterEscapeControllerTest'
}
```

**Regla para el futuro:** validar este controlador con `waterEscapeControllerTest`, no con `test --tests ...`, a menos que deliberadamente se quiera ejecutar todo el grafo de dependencias.

### Corrección del propio test

La primera ejecución de la nueva tarea detectó una falla en la simulación de prueba: `advanceThrough()` llamaba al helper que usa el umbral predeterminado de 1 tick. Por tanto, el test no mantenía el umbral de 20 ticks durante el intervalo que pretendía medir. Se corrigió el caso para llamar explícitamente a `sim.tick(tick, GUARD_DRY_SUPPORT_CONFIRM_TICKS)` en cada tick del intervalo. La ejecución posterior pasó las 154 aserciones.

## 5. Validación integrada: evidencia y límites

El escenario integrado usa `runServer` con una sonda de prioridad de descanso y un directorio de juego privado. Nunca debe usar `/workspace/run/world`.

### Run `guard-water-return-integrated-20261206p`

- Build y servidor completaron correctamente.
- El guardia salió del agua y el episodio se cerró sobre soporte seco.
- El oráculo de aceptación terminó en **BLOCKED**, no PASS.
- La fixture colocó la piscina en Y=63 en un mundo natural cuya calle calculada quedó en Y=96 (`destination=BlockPos{x=8,y=96,z=58}`). El guardia no podía validar el retorno físico desde esa piscina subterránea.
- Esto identificó una inconsistencia de fixture, no evidencia de que la corrección de propiedad de navegación hubiera fallado.

### Run `guard-water-return-integrated-20261206q`

- Se probó un mundo plano con `level-type=minecraft:flat`, pero sin `generator-settings` válido.
- El servidor reportó `No key layers in MapLike[{}]`; la superficie quedó en Y=-60 mientras la piscina se construyó en Y=4.
- Se canceló el run al confirmar la discrepancia geométrica. No es una validación de producción.

### Run `guard-water-return-integrated-20261206r`

- Se añadió un preset plano explícito con capas bedrock/dirt/grass.
- Se observó que la superficie real del preset plano 1.21.1 queda en Y=-60 (mundo con minY=-64), no en Y=4.
- La fixture se mantuvo en Y=4 y el destino de calle resultó Y=-60. Se canceló al confirmar la segunda discrepancia de altura.

### Run `guard-water-return-integrated-20261206s`

- Fixture corregida para el preset plano 1.21.1: piso Y=-61, pies/agua Y=-60 y centro de aldea en la misma altura. En 1.21.1 el preset plano comienza en minY=-64; por eso la superficie transitable queda en Y=-60.
- Se reutilizó el build directory de diagnóstico ya preparado, pero con GameDir nuevo y aislado: `build/water-escape-lab/guard-water-return-integrated-20261206s/game`.
- **Resultado runtime PASS:** `summary.json` reporta `verdict=PASS`, `ticks=584`, `episodeResets=1`, `prematureEpisodeReset=false` y 21 checks PASS, cero FAIL.
- Evidencia de secuencia: `GUARD_REACHED_DRY_BANK` en gameTime 1961 con soporte seco y destino correcto `BlockPos{x=5,y=-60,z=59}`; `WATER_EPISODE_RESET` en gameTime 2000, seco y sin reinicio prematuro; `RETURN_PROGRESS` muestra descenso continuo de distancia (65.42 en 2040, 61.70 en 2060, 57.99 en 2080) hasta 3.37 en 2380; `GUARD_RETURN_COMPLETED` en gameTime 2384 con mejor distancia 2.7286 y retorno despejado.
- El log confirma `[GuardReturn] ... returned inside village ... normal militia assignment resumes`. El mismo guardia salió del agua, mantuvo el destino de retorno, avanzó físicamente y limpió la marca solo al reintegrarse.
- Resultado Gradle: `runServer` BUILD SUCCESSFUL, exit 0. El mundo usado fue privado y aislado; `/workspace/run/world` no se utilizó.

## 6. Criterios obligatorios de aceptación integrada

El escenario solo puede considerarse PASS si el mismo guardia cumple todos estos puntos:

1. Empieza sumergido durante la prioridad de descanso y el Goal sigue activo.
2. Se inicia el episodio y se selecciona una orilla segura.
3. El destino de orilla no es reemplazado por retorno, almacén ni marcha durante el rescate.
4. El guardia sale físicamente del agua y alcanza soporte seco.
5. El contador confirma 20 observaciones secas sin reinicio prematuro.
6. El episodio se cierra sobre soporte seco.
7. El destino estratégico de retorno sigue siendo el correcto.
8. El guardia conserva un `WALK_TARGET` válido y avanza físicamente hacia la calle (no basta con un destino no nulo).
9. No vuelve a entrar al agua durante el retorno.
10. Llega a la calle del pueblo, el marcador persistente de retorno se limpia y el Goal sigue registrado.
11. El resumen final no contiene ningún `FAIL`; cualquier check fallido fuerza el veredicto final a FAIL.

No degradar el oráculo a “llegó a tierra” ni aceptar solamente `returning=true` o un `WALK_TARGET` presente.

## 7. Protección contra regresiones

- Mantener el caso unitario de propiedad de navegación junto con los casos de debounce, huecos aéreos y reingreso al agua.
- Mantener la distinción entre observaciones por tick y evaluaciones múltiples del Goal en un mismo tick.
- No cambiar el umbral de los zombies al corregir el comportamiento de guardias.
- No reanudar retorno estratégico mientras `WaterEscapeController.tick(...)` devuelva `true`.
- Si cambia el orden de prioridades de `VillagerGuardGoal.tick()`, revisar expresamente el contrato de propiedad de navegación.
- Los escenarios integrados deben derivar las alturas de piscina, soporte, centro y calle del mismo preset de mundo. No fijar Y de la piscina suponiendo un terreno que el generador del mundo no produce.
- Para mundo plano 1.21.1, recordar que las capas empiezan en minY=-64: bedrock=-64, dirt=-63/-62, grass=-61, espacio para caminar=-60.
- Preservar todos los directorios de evidencia; no reutilizar run IDs ni borrar outputs anteriores.
- No tocar `/workspace/run/world`.
- No ejecutar la suite global para una prueba focal.
- Antes de cerrar: `compileJava`, `compileTestJava`, tarea focal PASS, escenario integrado PASS, `git diff --check`, revisión de `git status` y documentación actualizada.

## 8. Archivos implicados

- `src/main/java/com/chipoodle/devilrpg/entity/WaterEscapeController.java`
- `src/main/java/com/chipoodle/devilrpg/entity/goal/VillagerGuardGoal.java` (contrato de llamada/propiedad; no cambiar prioridades sin evidencia)
- `src/test/java/com/chipoodle/devilrpg/entity/WaterEscapeControllerTest.java`
- `build.gradle` (tarea focal aislada)
- `build/water-escape-lab/guard-water-return-integrated-20261206p/summary.json`
- `build/water-escape-lab/guard-water-return-integrated-20261206p/tick-trace-events.jsonl`
- `build/water-escape-lab/guard-water-return-integrated-20261206p/game/logs/latest.log`
- Runs de fixture `q`, `r` y `s` conservados en `build/water-escape-lab/`.

## 9. Estado final de esta revisión

**Confirmado:** causa raíz de pérdida prematura de propiedad de navegación; corrección implementada; prueba unitaria focal PASS con 154 aserciones; tarea Gradle aislada creada.

**Cierre confirmado:** causa raíz documentada y corregida; prueba focal PASS (154 aserciones); escenario integrado `guard-water-return-integrated-20261206s` PASS (21 checks, 0 FAIL); el guardia salió del agua, confirmó soporte seco, conservó el destino, avanzó físicamente y regresó a la aldea. `runServer` terminó con exit 0. Los runs `p`, `q` y `r` permanecen como evidencia de fixture inválida y no se cuentan como PASS. Cambios implementados y documentación principal guardados en el commit local `003175c1` de `test/guard-water-rescue-runtime`; el checkpoint histórico `2026-12-03-MASTER-CHECKPOINT-RECONSTRUIDO.md` permanece intacto y sin stagear.
