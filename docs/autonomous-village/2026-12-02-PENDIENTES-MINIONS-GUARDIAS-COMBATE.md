# DevilRpg — Pendientes de optimización, guardias y combate zombi

**Fecha:** 2026-12-02  
**Rama:** `feature/autonomous-village`  
**Estado:** diseño y diagnóstico pendientes; este documento NO autoriza cambios de producción por sí solo.

Este documento reúne los asuntos de la sesión anterior y el nuevo defecto de combate reportado. No sustituye los contratos permanentes de colaboración ni los informes históricos. El comportamiento vigente del zombi del mundo (48 bloques + LOS + memoria) se especifica por separado en [2026-12-02-WORLD-ZOMBIE-PURSUIT-48.md](2026-12-02-WORLD-ZOMBIE-PURSUIT-48.md); no confundirlo con el pendiente distinto de latencia del golpe cuerpo a cuerpo.

## 1. Optimización del almacenamiento/restauración de minions

### Objetivo
Reducir el coste de captura, serialización y persistencia de minions sin perder entidades, duplicar UUID, restaurar estados incorrectos ni romper la semántica actual de almacenamiento.

### Diseño propuesto — Fase 1 conservadora
- Mantener `Stored_Minions` agrupado como colección por jugador; no migrar inicialmente a un formato de almacenamiento distinto.
- Separar claramente captura del estado vivo y restauración/adopción. La captura no debe alterar el estado de la entidad ni ejecutar lógica de restauración.
- Hacer una captura completa cada **300 ticks** (15 segundos), comparando su coste con la cadencia actual mediante mediciones; no asumir que 300 es óptimo hasta medir.
- Crear snapshots NBT independientes identificados por UUID. Construir el snapshot nuevo fuera del estado publicado y sustituir el anterior de forma atómica: nunca dejar una colección parcialmente escrita.
- Escalonar el trabajo entre jugadores usando una asignación determinista derivada del UUID del jugador, para evitar que todos capturen en el mismo tick.
- Conservar la compresión NBT normal de Minecraft. No introducir compresión manual en esta fase.
- Preservar explícitamente UUID, marca `Stowed`, adopción, deduplicación, desconexión, ventana de recuperación de **5 minutos** y reglas actuales de limpieza/expiración.
- La restauración debe seguir siendo idempotente: una entidad no puede reaparecer dos veces por repetición de carga, reconexión o recuperación.

### Métricas obligatorias
Medir por separado CPU/tiempo de captura, tamaño NBT, coste de serialización, coste de escritura, pausas/GC y MSPT. Comparar al menos los intervalos actuales y **200/300 ticks**, con el mismo conjunto de minions y condiciones. Registrar percentiles y máximos, no solo promedios.

### Pruebas e invariantes
- Round-trip NBT por UUID y conservación exacta de campos.
- Snapshot repetido sin cambios: no debe generar duplicados ni mutaciones innecesarias.
- Reemplazo atómico ante fallo/interrupción: permanece disponible el último snapshot válido.
- Desconexión/reconexión y expiración de la ventana de 5 minutos.
- Almacenamiento `Stowed`, adopción y restauración idempotentes.
- Dos jugadores procesados en fases distintas; comprobar que el escalonamiento distribuye carga.
- No perder ni duplicar minions; no restaurar entidades ya adoptadas o existentes.
- No cambiar pasivos, habilidades, atributos ni comportamiento de combate de minions como efecto colateral.

**Riesgo:** medio si se modifica el ciclo de vida; bajo si Fase 1 se limita a separar captura/snapshot y escalonar sin alterar el contrato de datos. No migrar formato ni retirar campos sin evidencia y plan de compatibilidad.

## 2. Guardia congelado con estado «Asaltando la guarida»

### Síntoma
Un guardia queda inmóvil en la aldea mostrando el estado «Asaltando la guarida». No se debe aceptar como normal ni atribuirlo a navegación sin evidencia.

### Ámbito de investigación
Inspeccionar en el código vigente:
- `VillagerGuardGoal`: `canUse()`, `canContinueToUse()`, `start()`, `stop()` y `tick()`.
- `marchaDe()` y el ciclo completo de marcha: selección de destino, avance, llegada, reintento y cancelación.
- `objectiveIndex`: quién lo incrementa, reinicia o deja obsoleto; correspondencia con la lista de objetivos.
- Interacción con descanso/sueño, retorno a cama, prioridades de goals y transiciones de estado.
- Escritura y limpieza de la etiqueta/estado «Asaltando la guarida» en todos los caminos de salida.

### Hipótesis — NO confirmadas
Una interrupción por descanso podría hacer que `canUse/canContinueToUse` detenga la marcha activa; después, `stop()` podría no limpiar la etiqueta o el estado de marcha, o el reinicio podría conservar un `objectiveIndex` inválido/desfasado. Son hipótesis que deben contrastarse con trazas y el flujo real, no causas demostradas.

### Diagnóstico requerido
Instrumentar transiciones con UUID, tick, estado anterior/nuevo, motivo, goal activo, objetivo actual, `objectiveIndex`, posición, destino, resultado de navegación y causa de `stop()`. Reproducir la secuencia marcha → proximidad de descanso/noche → interrupción → despertar. Determinar la primera transición en la que deja de progresar y si la etiqueta visual diverge del estado interno.

### Restricciones
- No eliminar la mecánica de descanso ni impedir dormir como solución.
- No introducir un segundo propietario de MOVE ni competir con Brain/WALK_TARGET.
- No borrar la etiqueta como parche visual si la marcha sigue bloqueada.
- La corrección debe ser transaccional: al interrumpir, conservar o cancelar explícitamente el objetivo y su índice; al reanudar, validar el índice contra la lista actual.
- No cambiar prioridades de combate/equipamiento/marcha sin demostrar el conflicto.

## 3. Zombies tardan en golpear a un objetivo cercano

### Síntoma reportado
Los zombies tardan demasiado en ejecutar el golpe cuando ya tienen al objetivo cerca. Este problema es independiente del defecto de zombi inmóvil corregido el 01-dic-2026 (persecución de agresivos del mundo hasta 24 bloques).

### Hallazgos estáticos confirmados en el código publicado
En `AggressiveZombieEntity.PursueTargetGoal`:
- El combate cuerpo a cuerpo entra cuando `NavCombatIntentPolicy.holdInMelee(distanceSqr)` se cumple; el rango se define como distancia al cuadrado ≤ **4.0** (aprox. 2 bloques).
- Al entrar, llama a `NavExecutor.holdForMelee()` y mantiene el objetivo estratégico/táctico.
- El contador `attackTicks` se inicializa a 0 en `start()`; al llegar al rango, `--attackTicks <= 0` permite el primer intento inmediatamente.
- Después de cada intento de golpe, el contador se fija en **20 ticks** (1 segundo a 20 TPS).
- Cuando cambia `selectedTarget` dentro del mismo ciclo del goal, se reinician destino y estado de rango, pero **no se reinicia `attackTicks`**. Por tanto, el objetivo recién adquirido puede heredar el cooldown restante del objetivo anterior. Es una causa candidata concreta de retraso tras cambio de objetivo, aún sin reproducción runtime.
- El código llama a `swing(MAIN_HAND)` y `doHurtTarget(target)` y después fija el cooldown de 20 ticks incluso si el intento no produce daño. Debe medirse si hay intentos fallidos por distancia real/AABB, línea de visión, invulnerabilidad o navegación retenida.

### Diagnóstico y corrección por evidencia
1. Añadir trazas focalizadas (solo diagnóstico): tick de adquisición/cambio de target, UUID del objetivo, distanciaSqr, entrada/salida de melee hold, valor de `attackTicks` antes/después, swing, resultado real de daño/vida del objetivo y estado de `NavExecutor`.
2. Medir desde que el objetivo entra en rango hasta el primer daño efectivo, no solo hasta la animación/swing.
3. Separar tres métricas: adquisición → rango melee; rango melee → primer intento; primer intento → daño efectivo. Registrar cambios de target y ataques fallidos.
4. Reproducir con objetivo inmóvil, objetivo en movimiento, varios objetivos alternantes y asediador con misión de núcleo. Comparar zombie del mundo y zombie de asedio.
5. Revisar la interacción de `PursueTargetGoal`, `holdForMelee/releaseMeleeHold`, `NavExecutor`, AABB/alcance real de `doHurtTarget` y cadencia de goals.

### Criterios de aceptación
- Primer golpe efectivo poco después de entrar en alcance válido; fijar el umbral tras medir baseline y latencia, no inventarlo.
- Cambiar de objetivo no debe heredar accidentalmente una espera del objetivo anterior, salvo que exista una política de cooldown global deliberada y documentada.
- Mantener una cadencia posterior coherente y evitar ataques múltiples por tick.
- No romper la navegación estratégica del asedio, el hold de melee, la persecución del zombi del mundo, el ataque a núcleo ni el proyectil de fuego.
- No reducir cooldowns globalmente ni modificar alcance/daño antes de conocer la causa.
- Harness debe validar el SHA exacto, pruebas, lint y escenario runtime corto (objetivo: pocos minutos por escenario), con trazas y mediciones reproducibles.

## 4. Orden de trabajo recomendado
1. **Primero:** diagnosticar y corregir la latencia del golpe zombi, porque afecta directamente al combate observado y hay una sospecha estática específica en el reinicio del cooldown al cambiar de objetivo.
2. **En paralelo, sin mezclar cambios:** investigar el guardia congelado y encontrar la primera transición rota.
3. **Después:** implementar Fase 1 de optimización de minions, empezando por benchmark y pruebas de invariantes antes de modificar la cadencia de captura.

## 5. Contrato de colaboración y validación
- ChatGPT implementa y publica cambios de producción en `feature/autonomous-village`.
- Harness sincroniza y ejecuta pruebas/build/lint/runtime, mide y documenta; no modifica producción.
- No declarar PASS por inspección estática. Diferenciar hipótesis, hallazgos de código, pruebas ejecutadas y evidencia runtime.
- Preservar mundos originales, archivos locales, logs y trabajo no publicado. No usar reset/clean/stash/force-push.
- Cada corrección debe tener informe fechado, SHA probado, comandos, resultados, trazas, límites y siguiente acción.
- No modificar criterios de aceptación ni invariantes existentes para obtener un PASS.

## 6. Estado inicial de este documento
- Minions: diseño propuesto; no implementado.
- Guardia «Asaltando la guarida»: causa raíz no confirmada; requiere diagnóstico de lifecycle/marcha/descanso.
- Latencia de ataque zombi: hallazgo estático del cooldown de 20 ticks y posible herencia al cambiar de target; runtime NOT_RUN.
- Ninguno de los tres asuntos queda cerrado por este documento.

---

## ADDENDUM DE VIGENCIA — 03-dic-2026

Este informe conserva fielmente el diagnóstico original del 02-dic. El código y el flujo operativo cambiaron después:

- **Minions:** la preservación del déficit de salud ya está implementada en `IPassiveMinionUpdater.applyPassives()` y `PlayerMinionCapabilityImplementation.prepareAdoptedMinion()`; el lobo además tiene `updateLevelPreservingHealth()`. Existen `MinionHealthPreservationPolicyTest` y `SoulWolfHealthPolicyTest`, ambas registradas en `policyTest`. Se corrigió una aserción booleana defectuosa de la primera durante la auditoría del 03-dic. Validación de Gradle/runtime todavía pendiente.
- **Guardia «Asaltando la guarida»:** causa estática localizada y corregida: una marcha no ejecutable por falta de equipo se trataba como asalto, pausaba rescate y evitaba patrulla. `GuardMarchPolicy` ahora distingue PATROL/WAREHOUSE/LAIR, prioriza retorno para un guardia varado y suspende almacén/marcha mientras esté en agua para que `WaterEscapeController` actúe. Runtime en la partida del usuario pendiente; no se modificó descanso ni propiedad de movimiento.
- **Latencia melee:** el código actual de `PursueTargetGoal.tick()` reinicia `attackTicks=0` cuando cambia `selectedTarget`. La hipótesis específica de heredar cooldown ya no describe el código observado. La latencia real sigue pendiente de medición runtime.
- **Optimización de snapshots NBT:** permanece como propuesta; no se implementó ni se cambió la cadencia de captura.
- **Flujo operativo:** Harness ya no es un participante obligatorio. La política vigente está en `CHATGPT-COLLABORATION-POLICY.md`; este informe y sus handoffs Harness son históricos.

No reescribir el diagnóstico original: este addendum es la actualización posterior basada en inspección del código actual.
