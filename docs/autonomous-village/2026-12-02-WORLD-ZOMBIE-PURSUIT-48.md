# HISTÓRICO — Zombi agresivo del mundo: persecución de 48 bloques (02-dic-2026)

> **SUPERSEDED:** el contrato vigente se amplió a 60 bloques y añadió carga de bola de fuego. Consultar [2026-12-02-WORLD-ZOMBIE-PURSUIT-60-FIREBALL-CHARGE.md](2026-12-02-WORLD-ZOMBIE-PURSUIT-60-FIREBALL-CHARGE.md). Este archivo conserva la evidencia y la matriz histórica de la implementación de 48 bloques.

**Rama:** `feature/autonomous-village`  
**Estado:** REMEDIACIÓN F1/F2 PUBLICADA; F3 (movimiento intermitente a 35 bloques) sigue ABIERTA. No declarar PASS global hasta validar el nuevo HEAD en Harness.

## Contrato vigente

Este documento supersede para el comportamiento actual del zombi del mundo la distancia de 24 bloques documentada en el informe histórico del 01-dic. No modifica ni reescribe la evidencia que se obtuvo entonces.

- **Detección y persecución:** hasta **48 bloques** (distancia al cuadrado `2304.0`). A 49 bloques no debe adquirir al jugador.
- **LOS:** la adquisición del jugador exige línea de visión. Se reutiliza `getSensing().hasLineOfSight(target)`, el mismo sensor que ya usa el disparo de bola de fuego.
- **Jugador inmóvil:** si el zombi lo ve dentro del radio, debe adquirirlo y avanzar aunque el jugador no se mueva.
- **Última posición conocida:** solo se actualiza cuando hay LOS. Al perder visión, conserva el objetivo durante **120 ticks (6 segundos)** y navega hacia la última posición observada. No consulta la posición actual oculta para elegir destino, mirar o flanquear.
- **Memoria vencida:** deadline absoluto `lastSeenGameTime + 120`; expira al cumplirse 120 ticks de mundo, sin depender de la frecuencia de evaluación del selector. Al vencer libera el objetivo y limpia la intención táctica, incluso si `PursueTargetGoal` está interrumpido. Si recupera LOS antes de vencer, actualiza la posición y renueva el deadline.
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

- Implementación base de entidad: commit `24d8d5d29394c620ac410ddb5975ff19d13726fa`; correcciones posteriores de validación: retiro del selector heredado de jugador y deadline absoluto en commits `efd2c61`, `a5237cb`, `39b3631`. El harness debe validar el HEAD de la rama, no un SHA histórico.

- `AdvanceUnderFirePolicy.WORLD_PURSUIT_LEASH_SQR = 2304.0`.
- Constantes compartidas: memoria 120 ticks, waypoint 12 bloques y refresh 20 ticks.
- `RememberingPlayerTargetGoal` limita el área de adquisición del jugador del mundo a 48 bloques y conserva LOS. Se retira el `NearestAttackableTargetGoal<Player>` heredado de `Zombie` (prioridad 2/FOLLOW_RANGE 96), que permitía adquisición a 49; se recrean los selectores propios de minions y aldeanos. El atributo global `FOLLOW_RANGE=96` permanece para asedio y otros usos.
- `PursueTargetGoal` memoriza únicamente posiciones observadas, cambia a la última posición al perder LOS, evita flanquear/atacar a través de paredes y usa waypoints intermedios. La memoria usa deadline absoluto compartido con `RememberingPlayerTargetGoal`.
- `AdvanceUnderFirePolicyTest` cubre los límites 35/45/48/49, memoria LOS, waypoint de 12 bloques, refresh de 20 ticks y deadline absoluto de 120 ticks (30 aserciones esperadas).
- El `NavExecutor` continúa como único dueño del movimiento dirigido.

## Relación con la evidencia histórica del 01-dic

El informe `2026-12-01-ZOMBIE-IMMOBILE-AND-KIOSK-REMOVAL.md` registra el estado anterior de 24 bloques y las pruebas runtime `ZOMBIE_WORLD` 7/7 y `RAID_MOVE` 2/2. Esas pruebas siguen siendo evidencia válida para el código que se ejecutó entonces; **no validan el nuevo alcance de 48 bloques, la memoria LOS ni los waypoints**. No se cambia su resultado histórico.

## Resultado de la primera validación runtime (SHA `a11e0ee`)

La validación focalizada reportó estática PASS, pero no PASS global: 35 bloques fue intermitente (F3), a 49 se adquiría al jugador por el goal heredado de `Zombie` (F1) y la memoria expiraba aproximadamente a 239 ticks (F2). El asedio `RAID_MOVE` y el caso táctico a 3–6 bloques pasaron. Los logs y hashes completos permanecen en el reporte del Harness aportado en la sesión.

### Remediación publicada después de esa corrida

- F1: se retira el `NearestAttackableTargetGoal` heredado de prioridad 2 antes de instalar los objetivos propios. Los objetivos propios de minions y aldeanos se registran después; no se cambia `FOLLOW_RANGE=96`.
- F2: ambos goals consultan un deadline absoluto de tiempo de mundo. La persecución y el selector liberan el target al vencer, incluso si `PursueTargetGoal` está interrumpido. La prueba de política pasa de 26 a 30 aserciones.
- F3: no se cambió el `NavExecutor` ni se introdujo un fallback de movimiento. Falta repetir el escenario de 35 bloques con telemetría de `navExecutor().diag()`, objetivo táctico, estado, ruta, path vanilla, targetSelector y contadores de movimiento para determinar por qué una corrida se estanca.

Las correcciones F1/F2 están **publicadas pero no validadas por Harness**. La validación del nuevo HEAD sigue pendiente.

## Matriz obligatoria para Harness

### Gate estático
- Sincronizar la rama y registrar el SHA exacto.
- `compileJava compileTestJava`.
- Ejecutar `AdvanceUnderFirePolicyTest` (esperado: 30 assertions).
- Ejecutar las suites de política relevantes, lint estricto y `git diff --check`.
- Revisar el diff para confirmar que no se cambió daño, cooldown de melee, temporizador/rango de fuego, atributos globales, spawn, retirada ni código de asedio.

### Runtime — mundo desechable
1. Jugador quieto visible a 35 bloques: repetir 3 corridas cortas con la misma geometría; registrar cada tick el `navExecutor().diag()`, objetivo táctico, `NavState`, `getNavigation().getPath()` (nodos/canReach/targetPos), `getNavigation().isDone()`, `getTarget()`, goals MOVE activos y desplazamiento. Distinguir si falla la entrega del objetivo, el plan, la ruta o el actuador; no tocar NavExecutor sin identificar la etapa.
2. Jugador quieto visible a 45 bloques: adquisición y avance.
3. Jugador quieto visible a 48 bloques: adquisición en el límite.
4. Jugador a 49 bloques: no adquirir ni iniciar persecución.
5. Pared opaca tras adquisición: no actualizar la posición con LOS falso; perseguir la última posición vista.
6. Mantener LOS bloqueado: la memoria expira al cumplir 120 ticks de mundo desde la última LOS (tolerancia de observación máxima 1 tick por cadencia del selector); el target se libera incluso con `EscapeWaterGoal` interrumpiendo la persecución; no debe rastrear al jugador detrás del muro.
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
