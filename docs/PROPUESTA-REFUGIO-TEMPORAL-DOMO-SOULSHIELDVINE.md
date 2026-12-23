# Propuesta: refugio temporal para SoulShieldVine

**Estado:** DISEÑO APROBADO — implementación autorizada en rama aislada; aún no implementado.  
**Fecha:** 23-dic-2026  
**Alcance:** ampliación de la habilidad existente `SoulShieldVine`.  
**Restricción:** la implementación se limita a este alcance y no modifica mundos. La integración a la rama principal depende de superar las pruebas y revisión definidas aquí.

## 1. Objetivo

Ampliar el domo de enredaderas que ya existe para que, al desbloquear un **segundo pasivo**, además de la protección que proporciona actualmente, pueda convertirse en un refugio temporal con:

- Una cama.
- Una mesa de crafteo.
- Iluminación vegetal basada en las Glow Berries de Minecraft vanilla.

Los elementos deben formar parte de la invocación del domo, durar temporalmente y desaparecer cuando termine la vida útil de esa invocación. No deben convertirse en bloques permanentes ni dejar una estructura explotable para obtener recursos.

La intención es dar al jugador una pausa funcional durante la exploración y el combate, sin convertir DevilRPG en un juego de construcción de bases.

## 2. Lo que ya existe y se conserva

La revisión del código confirma que no hay que crear otra habilidad de domo:

| Componente | Estado comprobado | Implicación |
|---|---|---|
| `SkillSoulShieldVine` | Implementado. Consume una semilla y genera una esfera hueca de `SoulShieldVineBlock` alrededor del jugador. | Será el punto de entrada de la ampliación. |
| `SOULSHIELDVINE_RADIUS` | Pasivo existente; el radio se calcula como `2 + puntos del pasivo`. El JSON actual permite un nivel. | Se conserva sin cambiar su función. |
| `PassiveSoulShieldVineRadiusExecutor` | Existe, aunque actualmente su `execute` solo registra el nivel en el log. | No se debe confundir el ejecutor con el cálculo real del radio, que hoy está dentro de `SkillSoulShieldVine.createDome`. |
| `SoulShieldVineBlock` / `SoulShieldVineBlockEntity` | Implementados; los bloques tienen decadencia y expiración. | El refugio debe integrarse con esta temporalidad, no crear un domo alternativo. |
| `PlantLifetimePolicy` | Implementada y compartida por varias plantas y lianas. Combina tiempo del mundo y tiempo real, incluso durante cierre de partida o descarga del chunk. | Es la referencia existente para el ciclo de vida temporal. |
| Árbol de habilidades | `nature:soulshieldvine` ya tiene como hijo `nature:soulshieldvine_radius`. | El nuevo pasivo debe añadirse como otro hijo de la habilidad activa. |

### 2.1 Temporalidad actual del domo

En `SoulShieldVineBlockEntity`, la duración se calcula actualmente como:

```java
duration = skillLevel * 20 + 80;
```

El valor de `skillLevel` guardado al crear cada bloque procede del nivel de `SOULSHIELDVINE`. En ticks de Minecraft, esto equivale aproximadamente a **5 segundos con nivel 1 y 24 segundos con nivel 20**. Cada bloque inicializa su reloj al comenzar a tickear; no existe hoy un identificador compartido de invocación que sincronice todos los bloques en un mismo instante.

Esto importa para el refugio: los elementos no deben permanecer flotando después de que desaparezca la estructura que los protege. Sin embargo, **no debemos asumir que la duración actual del domo (5–24 segundos) es suficiente para un refugio**. En el planteamiento original se había hablado de un refugio temporal de aproximadamente medio día. Esa duración queda como objetivo inicial de diseño y deberá validarse en pruebas de balance.

La propuesta separa dos decisiones:
- Reutilizar siempre `PlantLifetimePolicy` para contar el tiempo y persistirlo (gameTime + reloj real).
- Definir una duración específica para el modo refugio. Al desbloquear el nuevo pasivo, la invocación completa (cáscara del domo, cama, mesa y luces) adoptará una duración configurable, inicialmente cercana a medio día y sujeta a validación. Sin el pasivo, el domo conserva su duración y comportamiento actuales.

La duración debe compartirse por invocación, no calcularse de forma independiente en cada bloque. Así se evita que muebles o luces sobrevivan al domo, o que el domo desaparezca mientras el jugador todavía espera utilizar el refugio.

## 3. Diseño propuesto

### 3.1 Segundo pasivo: refugio del domo

Añadir un pasivo nuevo, de nombre provisional **Refugio de Enredaderas** (*Vine Shelter*), como hermano de `Vine Dome Radius` dentro del nodo `nature:soulshieldvine`.

- Tipo: pasivo.
- Nivel máximo inicial recomendado: 1.
- Coste de maná propio: 0; el coste de invocar el domo existente se mantiene.
- No se asigna a una tecla ni se convierte en una habilidad activa independiente.
- Si está desbloqueado, modifica el resultado de la siguiente invocación de `SoulShieldVine`.
- Si no está desbloqueado, el domo se comporta exactamente como hoy.

El nombre, icono y descripción final pueden ajustarse al estilo del árbol antes de implementar. No se propone renombrar ni sustituir `SOULSHIELDVINE_RADIUS`.

### 3.2 Mesa de crafteo

Cuando el pasivo esté desbloqueado, el domo intentará generar una mesa de crafteo vanilla en un punto interior seguro.

Reglas propuestas:

- Usar `Blocks.CRAFTING_TABLE`, sin inventar una estación de crafteo nueva.
- Colocarla únicamente en una posición libre y accesible dentro del domo.
- No reemplazar bloques sólidos, cofres, estaciones, cultivos ni construcciones del jugador.
- Si no existe una posición segura, omitir ese elemento; nunca destruir el terreno para forzar su aparición.
- Al expirar el refugio, retirar únicamente la mesa que generó esa invocación.

### 3.3 Cama

El refugio debe incluir una cama funcional o, si las restricciones de dimensión lo impiden, una cama segura con comportamiento claramente definido.

Hay una consideración importante: las camas vanilla explotan cuando se intenta dormir en dimensiones donde dormir no está permitido, como Nether y End. No conviene colocar una cama vanilla sin controlar este comportamiento.

Recomendación:

- Evaluar una cama temporal propia que reutilice la apariencia/estados visuales vanilla, pero intercepte la interacción para que nunca explote.
- En dimensiones donde dormir esté permitido, podrá ofrecer la interacción de descanso/establecimiento de punto de aparición si las reglas del mod lo permiten.
- En dimensiones donde dormir no esté permitido, debe seguir siendo segura: no explotar ni causar daño. Se definirá si funciona solo como elemento visual o si ofrece una alternativa de descanso que no cambie el punto de aparición.
- La cama ocupa dos bloques y necesita soporte y espacio libre; la generación debe validar ambas posiciones antes de colocarla.

No recomiendo colocar directamente una cama vanilla sin esta protección dimensional.

### 3.4 Iluminación de Glow Berries

La referencia vanilla correcta no es el objeto `glow_berries` aislado, sino las **Cave Vines con bayas**: las enredaderas de cueva que muestran Glow Berries emiten luz.

Propuesta:

- Reutilizar como referencia el comportamiento y estado vanilla de `CAVE_VINES` / `CAVE_VINES_PLANT` con `BERRIES = true`.
- Generar varios puntos de iluminación adheridos a la pared interior o al techo del domo, según posiciones válidas.
- Mantener la iluminación dentro del volumen del refugio y evitar colocarla en posiciones que bloqueen el paso o la cama.
- La luz será temporal y pertenecerá a la misma invocación que el domo.
- No se deben convertir en una fuente renovable de Glow Berries ni permitir que el jugador coseche repetidamente las luces generadas por la habilidad.

La implementación puede reutilizar el bloque vanilla si su comportamiento de crecimiento/cosecha se puede neutralizar de forma segura; de lo contrario, se recomienda un bloque temporal propio que replique su emisión luminosa y apariencia. No se debe asumir que el ítem Glow Berries por sí solo emite luz.

## 4. Ciclo de vida y propiedad de los bloques

La regla central es que **todos los elementos creados por una invocación deben tener el mismo ciclo de vida lógico**.

Se propone:

1. Al lanzar `SoulShieldVine`, identificar esa invocación y capturar su instante inicial y duración.
2. Generar el domo existente sin alterar su geometría ni su radio.
3. Si el segundo pasivo está desbloqueado, buscar posiciones seguras y colocar cama, mesa e iluminación.
4. Registrar en los datos persistentes de cada elemento temporal la identidad de la invocación y los datos necesarios para calcular su expiración.
5. Al expirar, retirar solo los bloques pertenecientes a esa invocación. No tocar bloques que ya existían ni bloques que el jugador haya colocado posteriormente en su lugar.
6. Guardar y restaurar los datos en NBT para que cerrar el mundo o descargar el chunk no reinicie la duración.
7. Evitar drops automáticos al expirar los elementos generados por la habilidad, para que el refugio no sea una fuente de duplicación o recursos gratuitos. La política al romperlos manualmente se definirá por tipo de bloque.

La implementación debe contemplar invocaciones consecutivas o parcialmente superpuestas: la expiración de un refugio anterior no puede borrar elementos de uno nuevo.

## 5. Integración con el sistema de skills

El árbol actual se define en `assets/devilrpg/skills/root_complete.json`; los máximos y costes se derivan de ese JSON. El enum `SkillEnum` también debe reconocer la nueva clave para que las partidas existentes puedan incorporar el pasivo nuevo sin perder niveles previos.

Hay un detalle técnico que debe resolverse al implementar: los pasivos descendientes de una habilidad activa no se ejecutan como pasivos independientes mediante `triggerPassive`. El sistema espera que la habilidad activa invoque sus pasivos descendientes mediante `executePassiveChildren` o que lea directamente sus puntos. `SkillSoulShieldVine.execute` hoy no llama a `executePassiveChildren`; el radio se lee directamente en `createDome`.

Por tanto, no basta con añadir una entrada al JSON y un valor al enum. La integración debe asegurar que el segundo pasivo se consulte al lanzar el domo, sin ejecutar dos veces la lógica ni alterar el pasivo de radio. La solución más sencilla y explícita podría ser leer el nivel del nuevo pasivo desde la misma capacidad durante la creación de la invocación; si se decide usar un ejecutor pasivo, habrá que conectarlo deliberadamente al flujo de la habilidad activa.

## 6. Distribución interior y límites geométricos

El domo actual es una cáscara esférica hueca, no una habitación con suelo plano. Su radio base es pequeño y depende del pasivo de radio. Además, el centro se toma de la posición del jugador.

Antes de colocar mobiliario se debe calcular el espacio interior real:

- La cama necesita dos posiciones horizontales contiguas, dos bloques de altura y soporte inferior adecuado.
- La mesa requiere soporte y espacio de interacción.
- Las luces deben quedar en paredes/techo sin invadir el volumen transitable.
- La colocación debe respetar el radio real del domo, la orientación y los bloques preexistentes.
- Con un radio reducido puede no caber el conjunto completo. La implementación debe definir si el pasivo de refugio exige un radio mínimo, si distribuye los elementos en posiciones alternativas o si omite los elementos que no quepan.

Recomendación: no aumentar automáticamente el radio al desbloquear el refugio. Primero probar la distribución con el radio actual y documentar si el pasivo de radio existente debe ser requisito para que quepan los tres elementos. Si el espacio no alcanza, es preferible que el árbol indique el requisito de radio con claridad, en vez de alterar silenciosamente la geometría.

## 7. Coste y balance

No cambiar en esta propuesta:

- El coste de maná actual de `SoulShieldVine`.
- El consumo de semilla.
- El cooldown.
- La duración actual del domo cuando el nuevo pasivo no está desbloqueado. Con el pasivo, se implementará un modo refugio con duración ampliada y configurable, tomando aproximadamente medio día como valor inicial sujeto a validación.
- El comportamiento de protección del domo.
- El pasivo de radio.

El segundo pasivo se recomienda sin coste adicional de maná porque es una mejora de la habilidad ya pagada al invocarla. Si el refugio resulta demasiado ventajoso en pruebas, el balance debe revisarse después con datos; no se debe introducir un drenaje continuo por defecto.

## 8. Pruebas de aceptación previstas

Durante la implementación y antes de integrar a la rama principal, como mínimo se deberá validar:

1. Sin el nuevo pasivo: el domo conserva exactamente su comportamiento actual.
2. Con el nuevo pasivo: aparecen cama, mesa e iluminación cuando hay espacio válido.
3. El radio existente sigue funcionando y no se modifica por desbloquear el refugio.
4. Ningún bloque preexistente del jugador se reemplaza.
5. La cama no explota ni daña al jugador en Nether o End.
6. La cama tiene el comportamiento documentado en Overworld.
7. Las luces emiten luz mientras el refugio está activo y no se cosechan como fuente infinita.
8. Los bloques temporales expiran junto con la invocación, incluso después de guardar/cerrar/reabrir o descargar/cargar chunks.
9. Una invocación nueva no es eliminada por el vencimiento de una anterior.
10. La expiración no produce drops gratuitos ni elimina bloques ajenos.
11. Partidas existentes reciben el nuevo pasivo en el árbol sin perder puntos, costes o configuraciones ya guardadas.
12. La invocación sigue funcionando cuando el pasivo no está desbloqueado.

## 9. Fuera de alcance

Esta propuesta no autoriza:

- Crear una segunda habilidad de domo.
- Reemplazar `SoulShieldVine` o `SOULSHIELDVINE_RADIUS`.
- Cambiar el generador de spawn personalizado, los enemigos o su IA.
- Añadir aldeas, guaridas, asedios, oleadas o sistemas de construcción permanente.
- Cambiar la duración de todas las plantas y lianas.

## 10. Decisiones de implementación y aspectos por validar

Se adoptan las siguientes decisiones iniciales; los detalles de balance y distribución se confirmarán con pruebas:

| Tema | Recomendación |
|---|---|
| Nombre del pasivo | Refugio de Enredaderas (*Vine Shelter*), provisional. |
| Nivel máximo | 1. |
| Dependencia | Hijo directo de `SoulShieldVine`, hermano de `Vine Dome Radius`. |
| Cama | Cama temporal segura; nunca permitir explosión dimensional. |
| Mesa | Mesa de crafteo vanilla temporal. |
| Luz | Cave Vines con Glow Berries o bloque temporal equivalente si cosecha/crecimiento no se puede neutralizar. |
| Duración | Reutilizar `PlantLifetimePolicy` y un reloj compartido por invocación. Sin el pasivo se conserva la duración actual; con el pasivo se usa inicialmente una duración ampliada cercana a medio día, sujeta a validación. |
| Bloques preexistentes | Nunca reemplazarlos. |
| Expiración | Retirar solo los bloques creados por esa invocación, sin drops automáticos. |
| Espacio insuficiente | No destruir ni modificar terreno; aplicar una regla explícita de radio mínimo o colocación parcial. |

**Conclusión:** el cambio es viable como una ampliación de `SoulShieldVine` mediante un segundo pasivo. La parte delicada no es generar los tres bloques, sino gestionar correctamente su espacio, su propiedad y su expiración; además, la cama debe ser segura en todas las dimensiones. El diseño está aprobado para implementación aislada en `feature/soulshieldvine-temporary-shelter`. La integración a `feature/autonomous-village` solo procederá si compila, pasan las pruebas automatizadas y la revisión confirma que no altera el domo original ni otros sistemas.
