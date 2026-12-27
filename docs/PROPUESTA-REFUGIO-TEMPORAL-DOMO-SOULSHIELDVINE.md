# Propuesta: refugio temporal para SoulShieldVine

**Estado actualizado al 26-dic-2026: PROPUESTA HISTÓRICA; implementación integrada y matriz runtime de mesa/crafting PASS.** El código del refugio y las correcciones aprobadas están integradas en `feature/autonomous-village`; la mesa temporal fue probada en cliente real unattended: `CraftingScreen` vanilla estable (46 slots/40 ticks), receta `OAK_LOG → 4 OAK_PLANKS`, `QUICK_MOVE`, consumo del ingrediente y cierre normal desde cliente. El build/Checkstyle también pasó CI #29. Este documento conserva el diseño original y el historial de implementación; no es un backlog vigente. La matriz consultada no demuestra dormir realmente en `ShelterBedBlock` ni el ciclo save/close/reopen o unload/reload de todos los bloques temporales. Son límites opcionales de evidencia, no defectos confirmados. Prevalecen [PENDIENTE.md](PENDIENTE.md), [ESTADO-ACTUAL.md](ESTADO-ACTUAL.md) y [PLAN-CORRECCIONES-REFUGIO-Y-ESCUDO-2026-12-24.md](PLAN-CORRECCIONES-REFUGIO-Y-ESCUDO-2026-12-24.md).
**Fecha:** 23-dic-2026  
**Alcance:** ampliación de la habilidad existente `SoulShieldVine`.  
**Restricción:** la implementación se limita a este alcance y no modifica mundos. El cambio quedó integrado en `feature/autonomous-village`; no se ha modificado ningún mundo personal.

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
- El modo refugio usa una duración inicial fija de 12,000 ticks (600 segundos a 20 TPS, aproximadamente medio día de Minecraft). La constante vive en `SoulShieldVineShelterPolicy`; no se expone todavía como configuración externa. Sin el pasivo, el domo conserva su duración y comportamiento actuales.

La duración debe compartirse por invocación, no calcularse de forma independiente en cada bloque. Así se evita que muebles o luces sobrevivan al domo, o que el domo desaparezca mientras el jugador todavía espera utilizar el refugio.

## 3. Diseño propuesto

### 3.1 Segundo pasivo: refugio del domo

Añadir un pasivo nuevo, de nombre provisional **Refugio de Enredaderas** (*Vine Shelter*), como hijo de `Vine Dome Radius` (`nature:soulshieldvine_radius`). El radio es requisito previo para que el jugador desbloquee el refugio y garantiza el espacio base necesario.

- Tipo: pasivo.
- Nivel máximo inicial recomendado: 1.
- Coste de maná propio: 0; el coste de invocar el domo existente se mantiene.
- No se asigna a una tecla ni se convierte en una habilidad activa independiente.
- Si está desbloqueado, modifica el resultado de la siguiente invocación de `SoulShieldVine`.
- Si no está desbloqueado, el domo se comporta exactamente como hoy.

El icono proporcionado para este pasivo se incorpora en `assets/devilrpg/textures/gui/skill/vine-shelter.png` y el nodo `nature:soulshieldvine_shelter` lo referencia desde `display.image`. No se propone renombrar ni sustituir `SOULSHIELDVINE_RADIUS`.

### 3.2 Mesa de crafteo

Cuando el pasivo esté desbloqueado, el domo intentará generar una mesa de crafteo vanilla en un punto interior seguro.

Reglas propuestas:

- Usar un bloque temporal propio derivado de `CraftingTableBlock`, conservando el menú y el comportamiento de crafteo vanilla. El BlockEntity propio solo administra su expiración; no introduce otra estación ni receta.
- Colocarla únicamente en una posición libre y accesible dentro del domo.
- No reemplazar bloques sólidos, cofres, estaciones, cultivos ni construcciones del jugador.
- Si no existe una posición segura, omitir ese elemento; nunca destruir el terreno para forzar su aparición.
- Al expirar el refugio, retirar únicamente la mesa que generó esa invocación.

### 3.3 Cama

El refugio debe incluir una cama funcional o, si las restricciones de dimensión lo impiden, una cama segura con comportamiento claramente definido.

Hay una consideración importante: las camas vanilla explotan cuando se intenta dormir en dimensiones donde dormir no está permitido, como Nether y End. No conviene colocar una cama vanilla sin controlar este comportamiento.

Recomendación:

- Usar un bloque temporal derivado de `BedBlock`, conservando su lógica de interacción y estados. Como su BlockEntity de expiración es propio, el render se realiza con modelos de bloque para las mitades `foot` y `head` (colchón verde, estructura de madera y almohada clara), no con el renderer vanilla que exige `BedBlockEntity`. La interacción se intercepta en Nether/End para que la cama sea segura y no explote.
- En dimensiones donde dormir está permitido, conserva la interacción vanilla de descanso y establecimiento del punto de aparición.
- En dimensiones donde dormir no está permitido, la interacción es inocua y no explota ni causa daño.
- La cama ocupa dos bloques y necesita soporte y espacio libre; la generación debe validar ambas posiciones antes de colocarla.

No recomiendo colocar directamente una cama vanilla sin esta protección dimensional.

### 3.4 Iluminación de Glow Berries

La referencia vanilla correcta no es el objeto `glow_berries` aislado, sino las **Cave Vines con bayas**: las enredaderas de cueva que muestran Glow Berries emiten luz.

Propuesta:

- Reutilizar como referencia el comportamiento y estado vanilla de `CAVE_VINES` / `CAVE_VINES_PLANT` con `BERRIES = true`.
- Generar varios puntos de iluminación adheridos a la pared interior o al techo del domo. Con radio mínimo 5, se ubican a tres bloques del centro y usan soportes del cascarón a cuatro bloques.
- Mantener la iluminación dentro del volumen del refugio y evitar colocarla en posiciones que bloqueen el paso o la cama.
- La luz será temporal y pertenecerá a la misma invocación que el domo.
- No se deben convertir en una fuente renovable de Glow Berries ni permitir que el jugador coseche repetidamente las luces generadas por la habilidad.

Se usa un bloque temporal propio no cosechable, con apariencia basada en el modelo vanilla de Cave Vines iluminadas y emisión de luz 14. No crece ni produce Glow Berries; su BlockEntity lo retira al vencer la invocación.

## 4. Ciclo de vida y propiedad de los bloques

La regla central es que **todos los elementos creados por una invocación deben tener el mismo ciclo de vida lógico**.

Se propone:

1. Al lanzar `SoulShieldVine`, identificar esa invocación y capturar su instante inicial y duración.
2. Generar el domo existente: sin el pasivo de refugio conserva exactamente su radio y geometría actuales; con el pasivo, el radio efectivo tiene un mínimo de 5 para alojar el mobiliario.
3. Si el segundo pasivo está desbloqueado, buscar posiciones seguras y colocar cama, mesa e iluminación.
4. Registrar en NBT de cada elemento temporal la misma identidad UUID, instante inicial de gameTime, instante real y duración de la invocación. Los BlockEntities de muebles y luces se revisan cada 3 ticks, igual que el domo, para evitar que permanezcan visibles tras la expiración de la cáscara.
5. Al expirar, retirar solo los bloques pertenecientes a esa invocación. No tocar bloques que ya existían ni bloques que el jugador haya colocado posteriormente en su lugar.
6. Guardar y restaurar los datos en NBT para que cerrar el mundo o descargar el chunk no reinicie la duración.
7. Los tres bloques temporales usan `noLootTable()` y no tienen `BlockItem`; no producen drops ni al expirar ni al romperse manualmente. Así el refugio no se convierte en fuente de recursos.

La implementación debe contemplar invocaciones consecutivas o parcialmente superpuestas: la expiración de un refugio anterior no puede borrar elementos de uno nuevo.

## 5. Integración con el sistema de skills

El árbol actual se define en `assets/devilrpg/skills/root_complete.json`; los máximos y costes se derivan de ese JSON. El enum `SkillEnum` también debe reconocer la nueva clave para que las partidas existentes puedan incorporar el pasivo nuevo sin perder niveles previos.

La integración ya está resuelta: `SkillSoulShieldVine.createDome` lee directamente el nivel de `SOULSHIELDVINE_SHELTER` desde la capability en el mismo punto donde consulta el nivel de radio. No se invoca `executePassiveChildren`, evitando ejecutar lógica pasiva duplicada. El nuevo ejecutor está registrado en `SingletonSkillExecutorFactory` para que el catálogo de skills lo reconozca.

La prueba `skillCapabilityTest` confirma el ejecutor, el árbol actualizado y la migración de partidas cuyo NBT todavía no contiene `SOULSHIELDVINE_SHELTER`: el pasivo se agrega en nivel 0 y se conservan los demás datos guardados.

## 6. Distribución interior y límites geométricos

El domo actual es una cáscara esférica hueca, no una habitación con suelo plano. Su radio base es pequeño y depende del pasivo de radio. Además, el centro se toma de la posición del jugador.

Antes de colocar mobiliario se debe calcular el espacio interior real:

- La cama necesita dos posiciones horizontales contiguas, dos bloques de altura libre por encima de cada mitad y soporte inferior adecuado.
- La mesa requiere soporte y espacio de interacción.
- Las luces deben quedar en paredes/techo sin invadir el volumen transitable.
- La colocación debe respetar el radio real del domo, la orientación y los bloques preexistentes.
- Con un radio reducido puede no caber el conjunto completo. La decisión adoptada es que el pasivo usa un radio efectivo mínimo de 5; los puntos de colocación validan suelo, bloque de colocación y dos bloques de altura libre. Si no hay espacio seguro, omiten el elemento sin reemplazar terreno.

Decisión de implementación: el modo refugio eleva el radio efectivo mínimo a 5 para que la cama tenga dos bloques de altura libre dentro de la cáscara esférica. El pasivo `Vine Dome Radius` sigue controlando el radio normal y cualquier valor superior a 5 se conserva. Sin el pasivo de refugio, la geometría actual no cambia.

## 7. Coste y balance

No cambiar en esta propuesta:

- El coste de maná actual de `SoulShieldVine`.
- El consumo de semilla.
- El cooldown.
- La duración actual del domo cuando el nuevo pasivo no está desbloqueado. Con el pasivo, la invocación completa dura 12,000 ticks; ese valor queda como constante inicial, no como configuración externa.
- El comportamiento de protección del domo.
- El pasivo de radio conserva su cálculo y efecto normal; solo el modo refugio aplica un mínimo geométrico de 5 para alojar el mobiliario.

El segundo pasivo se recomienda sin coste adicional de maná porque es una mejora de la habilidad ya pagada al invocarla. Si el refugio resulta demasiado ventajoso en pruebas, el balance debe revisarse después con datos; no se debe introducir un drenaje continuo por defecto.

## 8. Resultados de validación

La implementación se validó con Gradle 8.8 y Java 21, además de un servidor dedicado NeoForge 1.21.1 en un directorio de mundo desechable.

| Validación | Resultado |
|---|---|
| `compileJava` y `compileTestJava` | PASS. |
| `policyTest` | PASS. Incluye `SOULSHIELDVINE_SHELTER_POLICY_TEST` (13 comprobaciones) y `SOULSHIELDVINE_SHELTER_ASSET_TEST` (10 comprobaciones), junto con las políticas existentes. |
| `skillCapabilityTest` | PASS: 459 aserciones. Verifica el árbol de 38 nodos, el registro del ejecutor y la migración NBT de partidas previas. |
| Arnés de servidor dedicado `soulshieldvine-shelter` | PASS: 19 comprobaciones, según el reporte persistido `build/soulshieldvine-harness-report/soulshieldvine-shelter-report.txt`. Invoca la habilidad real con un FakePlayer; verifica gasto de maná y semilla, domo, cama foot/head, mesa, luces disponibles, emisión 14, BlockEntities y UUID de invocación compartido, expiración sin drops y conservación de bloques preexistentes. Una repetición en esta sesión no llegó a ejecutar el arnés: el entorno impidió cargar la biblioteca nativa JNA (`failed to map segment from shared object`); no se cuenta como PASS adicional. |
| Regresión sin `Vine Shelter` | PASS dentro del mismo arnés: el domo original se genera, conserva el gasto normal y no crea muebles, luces ni duración extendida. |
| Compatibilidad de la cama con modelos propios | PASS en el servidor: ambas mitades usan `RenderShape.MODEL`, compatible con el BlockEntity temporal. |

### Diagnóstico de la repetición del arnés y JNA (23-dic-2026)

Se inspeccionó el montaje de archivos desde una tarea Gradle ejecutada con Java 21. El contenedor presenta estas condiciones:

| Ruta | Montaje observado | Consecuencia |
|---|---|---|
| `/tmp` | `tmpfs rw,nosuid,nodev,noexec` | No permite mapear/ejecutar la biblioteca nativa que JNA extrae allí. La ruta observada en el error fue `/tmp/aegisdesk-home/.cache/JNA/temp`. |
| `/dev/shm` | `tmpfs rw,nosuid,nodev,noexec` | No es una alternativa válida para JNA. |
| `/workspace` | Montaje 9p con escritura, sin opción `noexec` observada | Candidato para alojar los temporales nativos dentro del workspace. |

Se preparó un init script temporal, no perteneciente al código de producción, que configura la JVM de `runServer` con:

```text
-Djna.tmpdir=/workspace/build/jna-tmp
```

La aplicación de ese argumento a `:runServer` quedó comprobada con `gradle --no-daemon -I build/soulshieldvine-jna-fix.init.gradle runServer --dry-run`: Gradle imprimió `JNA_FIX_APPLIED` y terminó con `BUILD SUCCESSFUL`. Esto solo confirma la configuración de la tarea; **no confirma que JNA haya cargado correctamente durante una ejecución real**.

Se intentó repetir el escenario en GameDirs aislados bajo `build/`, pero las ejecuciones iniciadas no produjeron un reporte nuevo ni evidencia verificable de que el arnés alcanzara sus comprobaciones. Fueron detenidas al no mostrar progreso útil. Por tanto:
- No se contabiliza una nueva ejecución PASS.
- No se afirma todavía que el override resuelva por completo el problema.
- Tampoco se atribuye el tiempo de espera a un defecto del mod: aún falta capturar el log completo del proceso hijo y confirmar qué etapa de arranque está esperando o fallando.
- El reporte histórico `build/soulshieldvine-harness-report/soulshieldvine-shelter-report.txt` permanece intacto y sigue indicando `SOULSHIELDVINE_SHELTER_RUNTIME PASS checks=19`; corresponde a la ejecución anterior, no a esta repetición.

Los archivos `build/*jna*.init.gradle` y el directorio `build/jna-tmp` usados para diagnóstico son auxiliares locales/temporales. No son una solución integrada ni deben incorporarse al mod sin una decisión posterior basada en una prueba real.

**Siguiente secuencia de diagnóstico recomendada:**
1. Verificar primero que el proceso hijo de `runServer` recibe `-Djna.tmpdir=/workspace/build/jna-tmp` (inspección de argumentos JVM o log de arranque), no solo que Gradle configura la tarea.
2. Ejecutar una prueba mínima de carga de JNA desde esa ruta, sin iniciar Minecraft. Debe comprobar creación, extracción y carga de la biblioteca nativa, y terminar con código de salida claro.
3. Solo si la prueba mínima pasa, volver a lanzar el arnés con GameDir y archivo de salida absolutos, nuevos y desechables; capturar stdout/stderr y `logs/latest.log` desde el inicio.
4. Confirmar que el proceso termina, que el reporte nuevo contiene el resultado esperado y que no quedan procesos Java residuales.
5. Si JNA sigue fallando, inspeccionar el entorno real del proceso (usuario, permisos, montaje efectivo y argumentos JVM) antes de probar otra ubicación. No cambiar permisos del contenedor ni la configuración global del host como primera medida.

### Comprobaciones pendientes de cliente gráfico

El arnés dedicado no sustituye una sesión interactiva de Minecraft. Queda pendiente comprobar visualmente el icono y los modelos en pantalla, usar la mesa desde un cliente y probar el descanso real en la cama en Overworld. La protección de la interacción en Nether/End está implementada en `ShelterBedBlock` (intercepta el uso cuando `bedWorks()` es falso), pero la interacción dimensional tampoco se ha probado con un jugador gráfico.

La persistencia de los relojes y del UUID está implementada mediante `saveAdditional`/`loadAdditional` en ambos tipos de BlockEntity y reutiliza `PlantLifetimePolicy`; la prueba ejecutada no simula un cierre y reapertura del mundo ni una descarga/re-carga real de chunks. Esos escenarios siguen siendo una validación pendiente, no se declaran como PASS.

## 9. Fuera de alcance

Esta propuesta no autoriza:

- Crear una segunda habilidad de domo.
- Reemplazar `SoulShieldVine` o `SOULSHIELDVINE_RADIUS`.
- Cambiar el generador de spawn personalizado, los enemigos o su IA.
- Añadir aldeas, guaridas, asedios, oleadas o sistemas de construcción permanente.
- Cambiar la duración de todas las plantas y lianas.

## 10. Decisiones de implementación

Las decisiones implementadas quedan resumidas aquí:

| Tema | Implementación |
|---|---|
| Nombre del pasivo | Refugio de Enredaderas (*Vine Shelter*), provisional. |
| Nivel máximo | 1. |
| Dependencia | Hijo de `Vine Dome Radius`; el refugio requiere el pasivo de radio existente. |
| Cama | Subclase temporal de `BedBlock`, con BlockEntity de vida útil propia y modelos `foot/head`; sueño vanilla en dimensiones válidas y uso inocuo en Nether/End. |
| Mesa | Subclase temporal de `CraftingTableBlock`, con menú vanilla y expiración propia. |
| Luz | Bloque temporal no cosechable con modelo de Cave Vines iluminadas y luz 14. |
| Duración | 12,000 ticks (medio día de Minecraft), con UUID y timestamps compartidos por la invocación; se reutiliza `PlantLifetimePolicy`. Sin el pasivo se conserva la duración actual. |
| Bloques preexistentes | Nunca reemplazarlos. |
| Expiración | Retirar solo los bloques creados por esa invocación. Los bloques temporales no tienen loot table ni BlockItem, así que tampoco dan drops al romperlos manualmente. |
| Espacio insuficiente | Radio efectivo mínimo 5 con validación de suelo y dos bloques de altura libre; si alguna posición está ocupada se omite ese elemento sin modificar terreno. |

**Conclusión histórica:** el refugio quedó implementado en la habilidad existente `SoulShieldVine`, validado mediante compilación, suites de políticas/recursos, integración de skills y el reporte persistido del arnés de servidor dedicado (19 comprobaciones). El commit `b81c074b` fue integrado en `feature/autonomous-village`. La validación visual y la interacción real requieren cliente gráfico. La repetición del 23-dic no confirmó una nueva ejecución del arnés debido a la restricción de carga JNA del contenedor. No se ha modificado ningún mundo personal.

---

## 11. Addendum — decisiones aprobadas el 24-dic-2026

Este addendum registra cambios de diseño aprobados después de la implementación histórica descrita arriba. **No afirma que estén implementados.** Para el cooldown del refugio y el menú de la mesa, prevalece el plan [PLAN-CORRECCIONES-REFUGIO-Y-ESCUDO-2026-12-24.md](PLAN-CORRECCIONES-REFUGIO-Y-ESCUDO-2026-12-24.md).

### Cooldown persistente del refugio

- Cooldown fijo de 12,000 ticks desde la invocación aceptada.
- Persistente por UUID del jugador, incluso si se destruye el refugio, cambia de dimensión, se desconecta o se reinicia el servidor.
- La destrucción del refugio no libera ni reinicia el cooldown. Cuando vence, se permite una nueva invocación.
- Guardar el vencimiento en la capability/persistencia de jugador existente. No crear `ShelterSavedData` ni un registro global de refugios activos.
- Rechazar la invocación antes de consumir recursos o colocar bloques.

### Menú de la mesa temporal

La mesa debe mostrar la interfaz vanilla exacta. El menú debe reutilizar `CraftingMenu` y validar el bloque temporal del refugio mediante un subtipo mínimo; el cliente debe asociar ese tipo a `CraftingScreen` vanilla. No crear una GUI propia. La causa identificada del cierre inmediato es que la validación vanilla de `CraftingMenu` espera `Blocks.CRAFTING_TABLE` y no reconoce automáticamente la subclase temporal.

### Alcance relacionado: escudo de hombre lobo

- Duración de absorción: 8 segundos + puntos de habilidad, equivalente a 160 ticks + puntos (20 TPS; un tick por punto).
- Cooldown: 40 ticks, contado desde la activación.
- Al terminar esos 40 ticks, se permite reactivar/restablecer el escudo si hay Rage suficiente, incluso si el escudo anterior aún está activo.
- Mantener coste y condiciones actuales de Rage.

### Exclusiones expresas

Ice Spear queda intacta y no requiere auditoría ni pruebas adicionales. No modificar `SkillsIconHudOverlay`, el gestor general de cooldowns ni otras habilidades. Los cooldowns compartidos por familia/icono son intencionales y se conservan.
