# Zombi agresivo del mundo — detección a 60 bloques y carga de bola de fuego

**Rama:** feature/autonomous-village  
**Base de implementación:** 55913291df53dc32fc4f2d08c600ec1f88616756  
**Estado:** CAMBIOS PUBLICADOS; validación Harness pendiente. F3 de navegación intermitente a 35 bloques continúa abierto.

## Contrato funcional

### Detección y persecución

- Solo para agresivos del mundo: detección y persecución hasta **60 bloques**; límite esférico exacto por distancia² 3600.0.
- A 60 bloques exactos puede adquirir; a 61 bloques no.
- Adquisición únicamente con LOS. La caja de búsqueda se limita a 60 y el predicado aplica la esfera exacta.
- El atributo global FOLLOW_RANGE=96 permanece sin cambios.
- Memoria de última posición conocida: 120 ticks (6 s), deadline absoluto; solo se actualiza con LOS.
- Waypoints de aproximadamente 12 bloques, refresh cada 20 ticks; NavExecutor sigue siendo el único dueño del movimiento dirigido.
- Al perder LOS persigue la última posición observada; nunca usa la posición oculta actual para navegar, mirar o flanquear.
- **Asedio:** el nuevo radio de 60 no se aplica a la adquisición/persecución táctica del asedio. Conserva su selector vanilla delegado, leash corto, misión estratégica y FOLLOW_RANGE 96.

### Carga de bola de fuego

- El contador interno comienza en **0/240** al crear el FireballAttackGoal de la entidad.
- Mientras existe un objetivo vivo y el goal está activo, suma 1 tick por tick de mundo.
- A los **240 ticks (12 segundos)** alcanza 100 % y queda listo.
- El disparo requiere simultáneamente carga completa, distancia de 3–16 bloques y LOS.
- Si está cargado pero el objetivo está fuera de rango o no hay LOS, conserva 240/240; no pierde energía ni dispara a través de obstáculos.
- Al lanzar una bola de fuego, consume toda la carga y vuelve a 0/240. El siguiente disparo exige otros 240 ticks de carga.
- La carga no reclama flags MOVE/LOOK, no llama a navegación vanilla y no pausa la persecución. El goal continúa siendo pasivo respecto al movimiento.
- El FireballAttackGoal es compartido por agresivos del mundo y asediadores; por tanto el nuevo ciclo de carga se aplica a ambos. El radio de 60, en cambio, solo corresponde al zombi del mundo.
- El rango del proyectil (3–16), dispersión, tipo de proyectil y daño no se modifican.

## Implementación

- AdvanceUnderFirePolicy.WORLD_PURSUIT_LEASH_SQR = 3600.0.
- RememberingPlayerTargetGoal.getTargetSearchArea limita el radio cúbico a 60 y mantiene el filtro esférico.
- FireballAttackGoal sustituye el timer de enfriamiento posterior por chargeTicks, que satura en 240, conserva carga cuando no hay oportunidad de disparo y se reinicia únicamente después de crear la bola de fuego.
- Se añaden helpers puros advanceFireballCharge e isFireballCharged a AdvanceUnderFirePolicy.
- AdvanceUnderFirePolicyTest espera **37 assertions**, incluidos límites 48/49/60/61 y carga 0/239/240/saturación/estado negativo.
- No se modifican NavExecutor, goals de navegación, memoria de 120 ticks, waypoints, daño, melee, atributos globales, spawn ni políticas de asedio.

## Matriz focalizada para Harness

### Gate estático

1. Sincronizar feature/autonomous-village y registrar el SHA exacto.
2. compileJava compileTestJava.
3. Ejecutar AdvanceUnderFirePolicyTest: esperado 37 assertions.
4. Ejecutar policyTest, lint estricto y git diff --check.
5. Revisar que el diff se limite a política, entidad, prueba y documentación; verificar que no se haya modificado NavExecutor, navegación, melee, daño, spawn o atributos.

### Runtime — mundo desechable

1. Jugador quieto visible a 35 bloques: tres corridas breves; capturar adquisición, entrega de objetivo, estado de NavExecutor, ruta y desplazamiento. F3 ya fue intermitente: clasificar la etapa exacta, no tocar NavExecutor sin evidencia.
2. Jugador visible a 48 y 49 bloques: ambos dentro del nuevo radio, adquiere y persigue.
3. Jugador visible a 60 bloques: adquiere en el límite y avanza.
4. Jugador visible a 61 bloques: no adquiere.
5. Pared después de adquirir: la última posición conocida no cambia mientras LOS sea falsa; memoria expira a los 120 ticks exactos y libera target.
6. Recuperar LOS antes del deadline: refresca última posición y deadline.
7. Bola de fuego con objetivo adquirido: verificar que no hay disparo inmediato; primer disparo no antes de 240 ticks de carga activa.
8. Tras el primer disparo, verificar carga vuelve a 0 y segundo disparo no antes de otros 240 ticks.
9. Con carga 240 y objetivo fuera de 3–16 bloques, confirmar que conserva carga; al entrar en rango con LOS dispara en la primera oportunidad.
10. Con carga 240 y pared opaca, no dispara ni consume carga; al recuperar LOS dispara.
11. Mientras carga y espera LOS/rango, confirmar que el zombi sigue persiguiendo y no queda inmóvil por MOVE/LOOK.
12. Regresión de asedio: confirmar que el radio de detección 60 no se aplica al selector de jugador del asedio y que su misión conserva la autoridad. Verificar también el nuevo ciclo de bola de fuego compartido, sin cambios de navegación/combate melee.

### Restricciones

- Un pase focalizado de pocos minutos; nada de campañas infinitas ni Full12K.
- Usar mundos nuevos/desechables. No abrir, copiar encima, borrar ni guardar sobre mundos originales.
- Harness es read-only respecto a producción, tests y documentación; solo valida y entrega evidencias.
- Reportar PASS/FAIL/NOT_RUN por caso con ticks, distancia, LOS, carga, disparos, posición, movimiento y MSPT.
- No cambiar código desde Harness. Si compile/API falla, detenerse y reportar bloqueo.

## Estado de validación previa

La validación del SHA a11e0ee sobre la versión de 48 bloques fue parcial: estática PASS; F1 (adquisición heredada a 49), F2 (deadline de memoria) y F3 (movimiento intermitente a 35) fueron identificados. Las correcciones F1/F2 se publicaron después y no han sido validadas aún en runtime. Este cambio a 60/carga tampoco tiene validación ejecutada; no declarar PASS hasta que Harness lo compruebe.

## Addendum 15-dic-2026 — corrección de persecución y melee

La persecución del mundo ya no reinicia su ruta cada 20 ticks: mantiene el destino mientras el objetivo no se haya movido >2 bloques y no se haya alcanzado (revisión cada 20 ticks), valida las celdas de flanqueo (anillo 1.2, dentro de melee) y usa ascenso/salto táctico para objetivos elevados. El snap de fuente DROP y las transiciones DROP en curso sobreviven al refresco táctico; el fallo terminal se rearma también sin misión. Detalle, causas y evidencia en `2026-12-15-LAIR-ZOMBIE-MELEE-PURSUIT-FIX.md` y commit `06312c2a`. El contrato de detección 60, memoria 120 y carga 240 de bola de fuego no cambia.

## Actualización 15-dic-2026 (segunda iteración) — contrato de melé total

- El addendum anterior (memoria 120, melee 2.0) queda **superado** por esta actualización.
- Memoria de persecución del mundo: **3600 ticks (180 s)**; se siembra desde el objetivo ya adquirido y el selector de jugador la conserva.
- Alcance melé: **2.5 bloques** (`MELEE_RANGE_SQR=6.25`); anillo de rodeo repartido 1.2–1.7 por slot; waypoint intermedio >14 bloques del zombi se refresca.
- Bola de fuego: **parar, lanzar y reanudar** (10 ticks de casteo; cancela si pierde rango/LOS y conserva la carga). Trazas `FIREBALL_CAST_START/FIRE/CANCEL`.
- Retirada táctica **desactivada** en persecución del mundo (hogar/sin aldea); el asedio con misión conserva su doctrina. Rearme de mundo ampliado a 64 intentos.
- Evidencia final (`b86fc0c4`): **25/31** zombis detectados en melé en 90 s; **5/6** de las posiciones del log; **1538.97** de daño acumulado en corrida con objetivo Villager curado; `FIREBALL_CAST_START=48`, `FIRE=38`, `CANCEL=10`; 6 zombis lejanos siguen en `PLANNING` (30/30 **no** demostrado; no PASS total). Detalle en `2026-12-15-LAIR-ZOMBIE-MELEE-PURSUIT-FIX.md`.