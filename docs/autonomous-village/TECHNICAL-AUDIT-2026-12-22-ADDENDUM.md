# DevilRPG — Addendum de validación runtime (22-dic-2026)

## Entorno y alcance

- Rama: `feature/autonomous-village`.
- Minecraft 1.21.1 / NeoForge 21.1.249.
- Java 21 / Gradle Wrapper 8.8.
- Runtime: servidor dedicado real `runServer` en GameDir desechable `build/blooming-vertical-lab-20261219/server-game`.
- No se usó Qwen.
- No se tocaron mundos originales.
- Las pruebas originales de las secciones 1–8 no cambiaron código de producción. El fix posterior de Flora's Vigor se documenta en la sección 9; los probes e init scripts siguen bajo `build/` e ignorados por Git.

## 1. Blooming Sanctuary — PASS

Ejecución: Gradle job `96be059a-bb38-4392-bde8-2f1e48ce69c8`; `runServer`; exit code 0; duración 153.148 s; `compileJava` ejecutado.

Evidencia: `build/blooming-vertical-lab-20261219/blooming-vertical-result.txt`.

La sonda se adaptó al servidor dedicado con FakePlayer. Se corrigió el harness para usar `setPos` en vez de `teleportTo`, porque el fake connection no aplicaba la teletransportación del cliente. También se corrigió la ventana de observación para no exceder la duración del santuario. La fuente original está respaldada en `BloomingVerticalProbe.original-20261221.txt`.

Resultados:
- `RESULT PASS`, `VERDICT DONE`.
- Capa `dy=-2`: edad 0→6.
- Capa `dy=-1`: edad 0→2.
- Capa `dy=0`: edad 0→12.
- Capa `dy=+1`: edad 0→11.
- Capa `dy=+2`: edad 0→8.
- Cultivos fuera del límite vertical: edad 0→0.
- Cultivos fuera del límite horizontal: edad 0→0.
- Dos santuarios persistieron durante la prueba.
- Flora's Vigor se desbloqueó tras la colocación.
- Mana Berry y Arcane Seed se colocaron en creativo sin semillas ni maná.
- Maná final: 0; santuarios presentes.

**Conclusión:** el muestreo vertical integrado por `fbcf91a4` queda validado en runtime server-side. No se encontró defecto de producción. Esta prueba no es una prueba de UI cliente.

## 2. Worker Wisp — persistencia PASS

Evidencia: `build/blooming-vertical-lab-20261219/server-game/pending-result.txt`, job `3802c883-72a4-45b7-bdcb-a50cef826f8f`; `runServer` exit 0, duración 128.340 s, `compileJava` ejecutado.

- Nueve slots guardados/restaurados con item y cantidad.
- Tres cuotas de saplings restauradas.
- Tres timestamps `Since` restaurados.
- Mano secundaria reconstruida desde el inventario interno.
- Resultado: `WORKER_PERSISTENCE PASS`.

El test ejecutó `addAdditionalSaveData` / `readAdditionalSaveData` en una entidad real dentro del servidor dedicado.

## 3. Guardias — notificación runtime PASS

Misma ejecución dedicada. Se creó un guardia y se probó la transición de nivel con entrenamiento persistido acumulado:

- Antes: nivel 1.
- Estado previo: 0 kills y 12000 ticks de entrenamiento.
- Se invocó `GuardProgression.addKill`.
- Después: nivel 2, 1 kill y 12000 ticks.
- Resultado: `GUARD_LEVEL_UP PASS`.

El log real del servidor contiene:
`[Guard] Villager sube al nivel 2 por combate (bajas 1, entrenamiento 12000 ticks)...`

Esto verifica el método de mutación y la emisión del log tras `73d431b0`; no simula una baja natural de combate. `addTraining` sigue sin caller de gameplay activo tras retirar el flujo antiguo de barracas. No se cambia la curva ni se inventa un flujo de entrenamiento nuevo.

## 4. Minions — restauración de cinco tipos PASS

Misma ejecución dedicada. Se serializó la capability del jugador y snapshots NBT marcados como stowed, se descartaron las entidades y se invocó el punto de entrada de producción `restoreStoredMinions`.

Resultado `MINION_RESTORE PASS`:
- Soul Wolf restaurado.
- Soul Bear restaurado.
- Wisp Health restaurado.
- Wisp Archer restaurado.
- Worker Wisp restaurado.
- UUID y propietario conservados.
- Listas de pertenencia conservadas.
- Inventario del Worker Wisp restaurado.
- Entradas stowed restantes: 0.

Es una prueba server-side controlada de serialización/restauración. No sustituye una prueba de viaje entre dimensiones ejecutada desde un cliente humano.

## 5. Skills — payload server-side PASS; UI cliente BLOCKED

La misma ejecución invocó el handler real `SkillPointSpendPayload.handle` con un contexto de paquete serverbound controlado y FakePlayer:

- Skill: `MANA_POOL`.
- Nivel anterior: 0.
- Nivel posterior: 1.
- Puntos sin gastar: 1→0.
- Máximo configurado: 20.
- Resultado: `SKILL_PAYLOAD PASS`.

Esto prueba la validación y mutación del handler server-side, pero no simula un evento real de ratón en `SkillScreen`, el envío por conexión de red de un cliente real ni la actualización visual del HUD. La prueba cliente UI sigue BLOCKED por falta de entorno gráfico y dispositivo Windows conectado.

## 6. Plantas — placement multi-dimensión PASS

Misma ejecución dedicada. Se colocaron Mana Berry y Arcane Seed sobre suelo permitido en cada dimensión y se verificó `BlockState.canSurvive`:

- Overworld: Mana Berry PASS; Arcane Seed PASS.
- Nether: Mana Berry PASS; Arcane Seed PASS.
- End: Mana Berry PASS; Arcane Seed PASS.

Resultado `PLANT_DIMENSIONS PASS`. Esto valida placement/supervivencia del bloque en las tres dimensiones; no afirma que se hayan repetido allí todos los ensayos de crecimiento, drops y cosecha.

## 7. Resultado consolidado

El archivo `pending-result.txt` termina con:

```text
WORKER_PERSISTENCE PASS
GUARD_LEVEL_UP PASS
MINION_RESTORE PASS
SKILL_PAYLOAD PASS
PLANT_DIMENSIONS PASS
SUMMARY workerPersistence=PASS guardLevelUp=PASS minionRestore=PASS skillPayload=PASS plantDimensions=PASS
```

Gradle `runServer`: exit code 0, proceso detenido ordenadamente tras escribir resultados. `compileJava` también se ejecutó en esta ejecución.

## 8. Alcance de cliente Skills — aclaración de estado

Este addendum no produjo una traza automatizada correlacionada de clic humano → paquete en tránsito → HUD. Eso describe el límite de instrumentación de esta ejecución dedicada; no demuestra que la UI funcional esté rota ni crea por sí mismo un pendiente.

La UI de `SkillScreen` ya cuenta con validación de cliente real documentada el 1-dic-2026 (responsive, pestañas, clics y asignación por arrastre; ver `docs/2026-12-01-SKILLS-SCREEN-RESPONSIVE-SCALING.md`). El usuario confirmó posteriormente la compra/asignación de Mana Pool dentro del juego. El handler server-side `SkillPointSpendPayload` obtuvo PASS en este addendum. Por tanto, Mana Pool/Skills queda **CERRADA funcionalmente** y no debe repetirse sin una regresión reproducible.

Al cerrar las validaciones originales de las secciones 1–8 no había defectos de producción confirmados en esos bloques. La regresión posterior de Flora's Vigor se diagnostica y cierra en la sección 9. Los sistemas retirados del diseño activo no se reabren.


## 9. Flora's Vigor — crecimiento en parcelas planas PASS (22-dic-2026)

### Diagnóstico

El usuario reportó que Flora's Vigor parecía no afectar trigo ni otras semillas sobre campos fértiles.
`FarmlandFertilityPolicy` no excluía farmland húmedo: el cultivo situado encima se podía bone-mealear.
El problema estaba en `applyBoneMealEffect`: después de elegir una columna X/Z, elegía una sola
altura aleatoria (`dy=-2..+2`). En un campo plano, solo la capa del cultivo y la capa del suelo
inmediatamente debajo podían alcanzar la cosecha; las otras alturas desperdiciaban esa oportunidad.

### Corrección

- Se inspeccionan las cinco alturas de la columna elegida.
- Los `BonemealableBlock` válidos sobre cualquiera de las capas tienen prioridad; se selecciona uno.
- Solo si ninguno puede crecer se busca suelo que `FarmlandFertilityPolicy.canFertilize` permita
  hidratar o convertir; el bone meal directo al suelo queda como fallback.
- Se conserva una acción por oportunidad, la misma probabilidad, radio X/Z, rango Y±2, ticker
  de 20 ticks, coste de maná y bypass creativo.
- En `build.gradle`, el aislamiento de salidas AegisDesk ahora enlaza explícitamente cada tarea
  `prepare*Run` con su `write*LegacyClasspath`, para que el classpath Linux se genere automáticamente.

### Validación runtime

Servidor dedicado NeoForge 21.1.249 con FakePlayer creativo, Blooming Sanctuary nivel 30, Flora's
Vigor rango 3, parcela plana 19×19 sobre farmland `MOISTURE=7`, random ticks vanilla en cero y
GameDir desechable `build/floras-vigor-field-regression-20261222/server-game4`.

```text
RANDOM_SEED=0xF10A5D3
SETUP creative=true sanctuaryY=101 fieldRadius=9 soilY=100 cropY=101 farmlandMoisture=7 randomTickSpeed=0 floraPoints=3
BEFORE wheat=0 carrots=0 potatoes=0 beetroot=0
AFTER wheat=10 carrots=18 potatoes=17 beetroot=3
GROWN wheat=3 carrots=4 potatoes=6 beetroot=3
GROWN_TOTAL=16
MANA=0.0
RESULT PASS
```

Los cuatro cultivos crecieron con random ticks desactivados: 3 plantas de trigo, 4 zanahorias,
6 papas y 3 remolachas. La ventana de 580 ticks cabe dentro de la vida del santuario de prueba.
