# Flora's Vigor — regresión de parcelas planas

**Estado:** runtime server-side PASS, 22-dic-2026.

## Diagnóstico

El reporte del usuario indicaba que el pasivo parecía ignorar trigo y otros cultivos plantados sobre farmland fértil. La política compartida `FarmlandFertilityPolicy` no excluía farmland hidratado; la causa era la selección vertical de `BloomingSanctuaryBlockEntity.applyBoneMealEffect`.

La implementación anterior elegía una única altura aleatoria (`dy=-2..+2`) después de elegir una columna X/Z. En un campo plano, la oportunidad solo alcanzaba el cultivo al coincidir con la capa del cultivo o con el suelo inmediatamente inferior. Otras alturas consumían la oportunidad sin afectar la cosecha.

## Corrección

- Inspeccionar las cinco alturas de la columna X/Z elegida.
- Priorizar un cultivo/planta `BonemealableBlock` válido encontrado sobre cualquiera de las cinco capas.
- Solo cuando no haya un cultivo que pueda crecer, buscar suelo elegible para hidratar o convertir mediante `FarmlandFertilityPolicy`.
- Mantener el bone meal directo al suelo como fallback.
- Conservar una sola acción por oportunidad, probabilidad, radio X/Z, alcance Y±2, ticker de 20 ticks, coste de maná y bypass creativo.

También se restauró explícitamente la dependencia de `prepare*Run` respecto de `write*LegacyClasspath` para que el aislamiento de argumentos Gradle de AegisDesk genere automáticamente el classpath de ejecución Linux.

## Validación reproducible

Servidor dedicado NeoForge 21.1.249, GameDir desechable, FakePlayer creativo, Blooming Sanctuary nivel 30, Flora's Vigor rango 3, campo plano 19×19 con farmland hidratado (`MOISTURE=7`), cuatro cultivos vanilla y `randomTickSpeed=0`.

Ventana de 580 ticks dentro de la vida normal del santuario. Semilla fija `0xF10A5D3`.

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

Los cuatro tipos de cultivo crecieron: 3 plantas de trigo, 4 zanahorias, 6 papas y 3 remolachas. Como `randomTickSpeed=0`, el crecimiento observado provino de Flora's Vigor.

Evidencia completa: `build/floras-vigor-field-regression-20261222/floras-fertile-field-result.txt`.

Validaciones: `compileJava` BUILD SUCCESSFUL con Java 21 / Gradle 8.8; `runServer` exit code 0. Se utilizó únicamente `build/floras-vigor-field-regression-20261222/server-game4`; no se usaron ni modificaron mundos originales.
