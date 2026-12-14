# 2026-12-06 — Cierre de prioridad de rescate acuático durante descanso

## Resultado

**PASS — REST_PRIORITY, 18/18 comprobaciones.**

- RUN_ID: `guard-water-return-resume-20261206h`
- Rama: `test/guard-water-rescue-runtime`
- HEAD de producción observado por la sonda: `ed569463+guard-return-working-tree`
- Mundo aislado: `build/water-escape-lab/guard-water-return-resume-20261206h/game/guard-water-priority`
- Resultado: `summary.json`
- Traza: `tick-trace-events.jsonl`
- Duración: 1,971 ticks.
- Reinicios prematuros del episodio: 0.

## Escenario validado

1. El guardia entra en un turno de descanso verificado: `restTurn=true`, `trainingTurn=false`.
2. La marca de retorno ya existe y el campo `destino` inicia en `null`.
3. El guardia está sumergido y su Goal se inicia durante el descanso.
4. El controlador inicia el episodio de rescate y selecciona una orilla segura.
5. La navegación de rescate mantiene el `WALK_TARGET` hacia la orilla; retorno, almacén y marcha no toman el control.
6. El guardia llega a soporte seco real, no solo a un estado `!inWater`.
7. La marca de retorno se conserva y, después del rescate, se reanuda la navegación hacia el destino de retorno.

Las 18 comprobaciones del resumen terminaron en PASS, incluyendo permanencia del Goal, soporte seco, ausencia de reinicio prematuro, conservación del retorno y reanudación del `WALK_TARGET`.

## Corrección del laboratorio

El intento previo `guard-water-return-resume-20261206g` arrancaba Minecraft, pero su `server.properties` usaba `pause-when-empty-seconds=0`. El servidor detenía el avance del reloj sin jugadores antes de alcanzar la ventana de servicio de 1,800 ticks. Ese intento se canceló como bloqueo del instrumento, no como fallo funcional.

El laboratorio `h` usa `pause-when-empty-seconds=-1`, que desactiva la pausa por ausencia de jugadores. Se verificó el archivo de propiedades y el servidor avanzó hasta completar el escenario. No se modificó el mundo normal ni se alteró el reloj mediante reflexión.

## Gates de código ejecutados

- `compileJava`: PASS en la ejecución Gradle que compiló el probe aislado.
- `GuardMarchPolicyTest`: PASS, ejecutado directamente con Java 21 sobre las clases compiladas; 16 assertions.
- La suite completa `policyTest` se inició, pero se canceló tras permanecer sin resultado durante aproximadamente cinco minutos. No se clasifica como PASS ni como fallo funcional.
- No se ejecutó la suite completa `test` en esta fase.

## Estado del código

Se mantienen como cambios de producción de esta rama:

- `GuardMarchPolicy.shouldPreserveReturn(...)`: conserva un retorno ya marcado y evita crear un retorno persistente por agua solamente.
- `VillagerGuardGoal`: calcula el retorno pendiente sin competir con la prioridad temporal del rescate.
- `GuardMarchPolicyTest`: agrega cinco casos de regresión para la conservación de la marca.

La prueba runtime confirma que el retorno no interrumpe el rescate y se reanuda después de alcanzar suelo seco.

## Alcance y pendientes

Esta fase cierra la prioridad de rescate de un guardia durante descanso. No afirma haber cerrado la campaña equivalente de `AggressiveZombieEntity`, ni el ciclo general de patrulla/almacén/equipo fuera de este escenario. Esas validaciones deben mantenerse separadas y no deben alterar el comportamiento de zombies por defecto (un tick).
