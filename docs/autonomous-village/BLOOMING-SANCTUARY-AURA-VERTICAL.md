# Blooming Sanctuary — aura vertical ±2 para fertilizar

**Estado:** IMPLEMENTADO en `feature/autonomous-village`; runtime server PASS (22-dic-2026). El aura
inspecciona las cinco capas Y±2 en cada columna elegida, prioriza cultivos válidos y no desperdicia
la oportunidad por una altura aleatoria. Evidencia de campo plano en `FLORAS-VIGOR-CONTRACT.md` §8
y `TECHNICAL-AUDIT-2026-12-22-ADDENDUM.md`.
El test vertical previo observó crecimiento en las cinco capas (`dy=-2..+2`) y respetó los límites.

**Implementación vigente:** `src/main/java/com/chipoodle/devilrpg/blockentity/BloomingSanctuaryBlockEntity.java`
(método `applyBoneMealEffect`). Referencia actual: `FLORAS-VIGOR-CONTRACT.md` §1/§3/§7/§8.

## Qué se pide

Cuando **Blooming Sanctuary fertiliza** (Flora's Vigor), el área de efecto debe considerar no solo
el mismo nivel del santuario/bloque fijo actual, sino también los bloques **por encima y por debajo**
cuando el terreno tiene desnivel. **Dos bloques por encima y dos por debajo** es suficiente.

## Comportamiento previo al aura vertical Y±2 (histórico)

`BloomingSanctuaryBlockEntity.applyBoneMealEffect` muestrea una columna con:

```java
targetPos = centerPos.offset(random.nextInt(radius * 2) - radius, -1,
                             random.nextInt(radius * 2) - radius);
```

Siempre usa **`dy = -1`** (el bloque de suelo una capa bajo el santuario). Luego, en orden:
`tryBonemeal(targetPos.above())` → `FarmlandFertilityPolicy.fertilize(world, targetPos, true)` →
`tryBonemeal(targetPos)`. Los cultivos/farmland que están a distinta altura (terrazas, escalones,
desniveles) fuera de esa capa fija no se consideran, aunque estén dentro del radio horizontal.

## Regla / especificación vigente

- **Radio horizontal:** sin cambios: `radius = (int)(EFFECT_RADIUS + skillLevel * 0.25)` (base 5;
  `EFFECT_RADIUS=5`), columnas `(dx,dz)` dentro de `[-radius, radius - 1]`; sigue excluyéndose la columna
  del propio santuario.
- **Rango vertical:** `dy ∈ [-2, +2]` **relativo al bloque del santuario** (`currentBlockPos.getY()`),
  es decir, cinco capas: `Y-2, Y-1, Y, Y+1, Y+2`. El muestreo debe poder alcanzar cultivos/plantas y
  farmland tanto si el terreno está hasta 2 bloques por encima como hasta 2 por debajo del santuario.
  No debe quedar fijo en `dy=-1`.
- **Selección:** por cada oportunidad se elige una sola columna X/Z y se inspeccionan los cinco
  suelos `centerPos.offset(dx,dy,dz)`, con `dy=-2..+2`. Se reúnen los `soilPos.above()` que sean
  `BonemealableBlock` válidos y se elige uno al azar. Solo si no existe cultivo/planta que pueda
  crecer, se buscan suelos elegibles para fertilidad y, al final, objetivos de bone meal en el suelo.
  Así se conservan las cinco capas sin que una parcela plana dependa de acertar una de dos alturas.
- **Orden de acciones por oportunidad:** después de inspeccionar las cinco alturas, se prioriza un
  cultivo/planta que pueda crecer (`tryBonemeal` sobre su posición). Si no existe ninguno, se
  aplica `FarmlandFertilityPolicy.fertilize(world, soilPos, true)` a un suelo elegible; si no hay
  suelo que preparar, `tryBonemeal(soilPos)` queda como fallback. La prioridad de crecimiento se
  conserva sin depender de una única altura aleatoria.
- **Sin cambios en:** probabilidad (`0.50 + puntos * 0.166666667`), ticker cada 20 ticks, radio
  horizontal, regeneración/aura de regeneración (`applyRegenerationEffect`; este encargo es de
  fertilización), costes de supervivencia, y **bypass creativo**: en creativo sigue sin maná, sin
  semillas y sin cooldown (`PLANT-CREATIVE-CONTRACT.md`). `florasVigorPoints` se relee cada tick.
- **No hacer:** no limitar el aura a un solo nivel Y; no cambiar el radio horizontal por este
  encargo; no cobrar maná en creativo; no romper la colocación sobre farmland ya corregida.

## Criterios de aceptación sugeridos

1. Campo plano de control con santuario (`LEVEL` y `FLORAS_VIGOR` suficientes) sigue creciendo trigo
   y convirtiendo tierra como antes (`FLORAS-VIGOR-CONTRACT.md` §5/§6).
2. Terreno con desnivel: colocar cultivos/farmland a **Y+1, Y+2, Y-1 y Y-2** respecto al santuario
   (dentro del radio horizontal). Tras ticks con Flora's Vigor activo, el trigo de esas capas debe
   aumentar de edad (o el farmland seco hidratarse / tierra labrable convertirse) y debe haber
   `world.levelEvent(2005, ...)` en esas capas. Un montaje tipo escalera/terraza sirve.
3. Verificar que no se fertilizan bloques fuera de `Y±2` ni más allá del radio horizontal.
4. Regresión: creativo con maná 0 y sin semillas sigue colocando y fertilizando; `wheatAge` sube;
   los santuarios no drenan maná ni desaparecen por maná 0. Ver `PLANT-CREATIVE-CONTRACT.md` y
   `build/blooming-creative-lab-20261219`.
5. Evidencia completada: `build/blooming-vertical-lab-20261219/blooming-vertical-result.txt` contiene `RESULT PASS`; `SKILL_CAPABILITY_INTEGRATION_TEST:
   OK (443 assertions)`, compilación normal OK, servidor dedicado detenido ordenadamente, y
   la documentación ya está actualizada en `FLORAS-VIGOR-CONTRACT.md` y `TECHNICAL-AUDIT-2026-12-22-ADDENDUM.md`. No usar el mundo del
   usuario.
