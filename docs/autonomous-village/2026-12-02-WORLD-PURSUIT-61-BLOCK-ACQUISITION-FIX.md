# Corrección de adquisición de jugadores a 61 bloques

**Estado:** IMPLEMENTADO EN GITHUB · VALIDACIÓN HARNESS PENDIENTE  
**Base de validación:** `87a889b96825533cd8fbf135367b19dbcee51efb`  
**Base documental consultada:** `0c95098e0fdb48fce1455d1b021a04a475fcc9a7`  
**HEAD de implementación:** `87953e505c2065b04d45f601dfb9a485f7ac762f`

## 1. Hallazgo confirmado por Harness

La prueba runtime a 61 bloques falló: el zombi adquirió al jugador aunque el contrato del zombi del mundo termina a 60 bloques.

La causa está en la ruta especial vanilla para objetivos `Player` dentro de `NearestAttackableTargetGoal`: consulta `Level.getNearestPlayer(targetConditions, ...)` y no usa el override de `getTargetSearchArea()`. Por tanto, limitar el AABB a 60 no limita la distancia que lleva `targetConditions`, que seguía usando `FOLLOW_RANGE=96`.

## 2. Corrección implementada

En `RememberingPlayerTargetGoal.canUse()`, antes de delegar en `super.canUse()`, se ajusta el rango de la instancia existente de `targetConditions`:

- Zombi del mundo: `min(FOLLOW_RANGE, 60)`.
- Zombi en contexto de asedio: `FOLLOW_RANGE` configurado de la entidad, sin recorte.

Se modifica el propio `TargetingConditions` que usa la consulta especial de jugadores, no solo el AABB. La configuración se recalcula en cada intento de adquisición, de modo que si cambia el contexto de asedio se aplica el rango correspondiente.

El predicado de distancia esférica existente y la comprobación de LOS/memoria se mantienen como defensas adicionales.

## 3. Política y pruebas

- Nueva función pura `AdvanceUnderFirePolicy.playerAcquisitionRange(siegeContext, followRange)`.
- Tres aserciones añadidas a `AdvanceUnderFirePolicyTest`:
  1. Mundo con FOLLOW_RANGE 96 → rango efectivo 60.
  2. Mundo con FOLLOW_RANGE menor que 60 → conserva ese rango menor.
  3. Asedio con FOLLOW_RANGE 96 → conserva 96.
- El uso de la política está conectado directamente en `RememberingPlayerTargetGoal.canUse()`.

## 4. Límites preservados

No se cambia:
- Atributo global `FOLLOW_RANGE`.
- Radio de persecución del mundo (60) ni su límite esférico.
- Memoria LOS de 120 ticks.
- Asedio, su adquisición vanilla a FOLLOW_RANGE configurado ni su movimiento estratégico.
- `NavExecutor`, `NavPlanner`, deadline de 30 ms ni presupuesto de 900.
- Fireball, melee, daño, spawn ni navegación.

## 5. Validación pendiente

ChatGPT modificó directamente los archivos en GitHub y verificó el contenido publicado. **No ejecutó compile/test/lint ni runtime. No declarar PASS.**

Harness debe validar el HEAD exacto `87953e505c2065b04d45f601dfb9a485f7ac762f`:

### Estático
- `compileJava`, `compileTestJava`, `policyTest`, lint estricto, `git diff --check`.
- Confirmar las tres nuevas aserciones.
- Confirmar que `canUse()` cambia `targetConditions.range()` antes de `super.canUse()`.
- Confirmar que el rango se recalcula por contexto y que el AABB y filtro esférico siguen presentes.
- Confirmar que no se cambió FOLLOW_RANGE global ni comportamiento de asedio.

### Runtime focalizado
Usar cliente real, mundos desechables y fixture sin aldea ni asedio:
1. Jugador visible inmóvil a 59 bloques: adquirir.
2. A 60 bloques exactos: adquirir (frontera inclusiva).
3. A 60.1 bloques y a 61 bloques: no adquirir.
4. Tras adquirir dentro del radio, alejarse a 61 con LOS: liberar objetivo según política existente.
5. Zombi en contexto de asedio con jugador dentro del FOLLOW_RANGE configurado (ej. 61–96): conservar adquisición vanilla previa.
6. Confirmar LOS obligatoria, memoria 120 ticks y que el selector no usa el rango 96 en mundo.
7. Ejecutar regresión corta de RAID_MOVE.

Si la prueba de 61 no pasa, registrar la distancia real usada por TargetingConditions y detener; no aplicar cambios desde Harness.

### Criterio de aceptación
- Mundo: adquisición en 59 y 60; rechazo en 60.1 y 61.
- Asedio: rango vanilla configurado preservado.
- Todos los escenarios: PASS/FAIL/NOT_RUN separados; no declarar PASS global si falta una prueba.
