# Zombi agresivo del mundo — persecución de 48 bloques, LOS y memoria (02-dic-2026)

**Rama:** `feature/autonomous-village`  
**Estado:** IMPLEMENTADO EN CÓDIGO; validación Harness pendiente. No declarar runtime PASS hasta ejecutar los escenarios indicados aquí.

## Contrato vigente

Este documento supersede para el comportamiento actual del zombi del mundo la distancia de 24 bloques documentada en el informe histórico del 01-dic. No modifica ni reescribe la evidencia que se obtuvo entonces.

- **Detección y persecución:** hasta **48 bloques** (distancia al cuadrado `2304.0`). A 49 bloques no debe adquirir al jugador.
- **LOS:** la adquisición del jugador exige línea de visión. Se reutiliza `getSensing().hasLineOfSight(target)`, el mismo sensor que ya usa el disparo de bola de fuego.
- **Jugador inmóvil:** si el zombi lo ve dentro del radio, debe adquirirlo y avanzar aunque el jugador no se mueva.
- **Última posición conocida:** solo se actualiza cuando hay LOS. Al perder visión, conserva el objetivo durante **120 ticks (6 segundos)** y navega hacia la última posición observada. No consulta la posición actual oculta para elegir destino, mirar o flanquear.
- **Memoria vencida:** al llegar a cero, libera el objetivo y limpia la intención táctica. Si recupera LOS antes de vencer, actualiza la posición y renueva los 120 ticks.
- **Waypoints:** destino intermedio de aproximadamente **12 bloques**, refrescado cada **20 ticks**. Los waypoints se envían al `NavExecutor`; no se añade un segundo controlador de movimiento.
- **Ataque a distancia:** `FireballAttackGoal` conserva su rango, temporizadores y requisito LOS. Perder LOS impide disparar, pero no cancela inmediatamente la persecución de la última posición conocida.
- **Combate cuerpo a cuerpo:** el zombi del mundo solo golpea si tiene LOS. El asedio conserva su condición previa.
- **Asedio:** no hereda el radio de 48, la memoria de 120 ticks ni el límite de detección de jugador del mundo. Se conserva `COMBAT_LEASH_SQR`, la misión estratégica, el `NavExecutor`, la retirada, el fuego y las reglas de asedio.

## Reutilización de LOS

No se creó un raycast paralelo. Los selectores de objetivo ya usaban `NearestAttackableTargetGoal(..., true)` para exigir visibilidad. El jugador usa ahora `RememberingPlayerTargetGoal`: mantiene el criterio LOS para adquirir y, únicamente fuera del asedio, conserva el target durante 120 ticks sin visión. `FireballAttackGoal` sigue consultando el mismo `Sensing` para permitir el disparo.

Son responsabilidades distintas:
1. **Adquisición:** solo detectar/adquirir al jugador visible dentro de 48 bloques.
2. **Memoria y persecución:** tras perder visión, dirigirse a la última posición vista durante un máximo de 120 ticks.
3. **Disparo:** solo lanzar la bola de fuego si vuelve a existir LOS y el objetivo está dentro del rango de disparo ya existente.

## Implementación publicada en esta rama

- Código final de entidad: commit `24d8d5d29394c620ac410ddb5975ff19d13726fa`; pruebas de política/cadencia: commit `d8afc5393aa7647e7e89f191cbdf2ba309847272`. El HEAD de documentación que Harness debe validar se indica en el handoff de esta sesión.

- `AdvanceUnderFirePolicy.WORLD_PURSUIT_LEASH_SQR = 2304.0`.
- Constantes compartidas: memoria 120 ticks, waypoint 12 bloques y refresh 20 ticks.
- `RememberingPlayerTargetGoal` limita el área de adquisición del jugador del mundo a 48 bloques, conserva LOS y amplía la memoria sin cambiar el FOLLOW_RANGE global de 96 usado por el asedio.
- `PursueTargetGoal` memoriza únicamente posiciones observadas, cambia a la última posición al perder LOS, evita flanquear/atacar a través de paredes y usa waypoints intermedios.
- `AdvanceUnderFirePolicyTest` cubre los límites 35/45/48/49, memoria LOS, waypoint de 12 bloques y refresh de 20 ticks (26 aserciones esperadas).
- El `NavExecutor` continúa como único dueño del movimiento dirigido.

## Relación con la evidencia histórica del 01-dic

El informe `2026-12-01-ZOMBIE-IMMOBILE-AND-KIOSK-REMOVAL.md` registra el estado anterior de 24 bloques y las pruebas runtime `ZOMBIE_WORLD` 7/7 y `RAID_MOVE` 2/2. Esas pruebas siguen siendo evidencia válida para el código que se ejecutó entonces; **no validan el nuevo alcance de 48 bloques, la memoria LOS ni los waypoints**. No se cambia su resultado histórico.

La validación de este cambio es **NOT_RUN** hasta que Harness ejecute el gate estático y los escenarios runtime siguientes.

## Matriz obligatoria para Harness

### Gate estático
- Sincronizar la rama y registrar el SHA exacto.
- `compileJava compileTestJava`.
- Ejecutar `AdvanceUnderFirePolicyTest` (esperado: 26 assertions).
- Ejecutar las suites de política relevantes, lint estricto y `git diff --check`.
- Revisar el diff para confirmar que no se cambió daño, cooldown de melee, temporizador/rango de fuego, atributos globales, spawn, retirada ni código de asedio.

### Runtime — mundo desechable
1. Jugador quieto visible a 35 bloques: adquisición y avance.
2. Jugador quieto visible a 45 bloques: adquisición y avance.
3. Jugador quieto visible a 48 bloques: adquisición en el límite.
4. Jugador a 49 bloques: no adquirir ni iniciar persecución.
5. Pared opaca tras adquisición: no actualizar la posición con LOS falso; perseguir la última posición vista.
6. Mantener LOS bloqueado: la memoria expira a los 120 ticks y el zombi abandona la persecución; no debe rastrear al jugador detrás del muro.
7. Recuperar LOS antes de 120 ticks: actualizar posición y renovar memoria.
8. Interrupción temporal por `EscapeWaterGoal`: conservar la última posición y el tiempo restante; al reanudar no perder memoria ni usar la posición oculta.
9. Bola de fuego: no disparar a través de pared; al recuperar LOS, disparar conforme al rango/cooldown existente y continuar acercándose.
10. Cuatro zombis: todos adquieren y persiguen al jugador sin congelarse ni teletransportarse; revisar coste MSPT y que los waypoints avancen aproximadamente 12 bloques con refresh de 20 ticks.
11. Regresión de asedio: ejecutar `RAID_MOVE` y un caso con guardia/objetivo hostil a 3–6 bloques; confirmar que la misión de aldea/núcleo conserva autoridad y que el nuevo radio de mundo no se aplica a asediadores.

### Límites de ejecución
- Un único pase focalizado de pocos minutos; no campañas infinitas ni Full12K.
- Usar mundos nuevos/desechables. No abrir, copiar encima, borrar ni guardar sobre el mundo original del jugador.
- Harness es read-only respecto a producción, tests y documentación: solo valida y entrega evidencias. ChatGPT mantiene la autoría de cambios.
- Reportar cada caso PASS/FAIL/NOT_RUN con coordenadas, ticks, distancia, LOS, posición memorizada, memoria restante, waypoint, desplazamiento, disparos y MSPT.
- Si compila o una API falla, detenerse y reportar el bloqueo con diagnóstico; no cambiar código de producción desde Harness.
