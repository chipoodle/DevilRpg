# Rediseño de DevilRpg: mundo abierto, guardias, ritual inicial y skills preservados

**Fecha:** 15-dic-2026
**Repositorio:** chipoodle/DevilRpg
**Base revisada:** f4b64fe807b4ea4f40d1508ba4ef951f31d29fae
**Rama predeterminada confirmada:** feature/autonomous-village (origin/HEAD). No existen main/master en la configuración actual.
**Estado:** decisión de diseño confirmada e implementada; ver `2026-12-15-OPEN-WORLD-GUARDS-IMPLEMENTATION.md` y la fuente operativa `../ESTADO-ACTUAL.md`.

## 1. Decisión principal

DevilRpg deja de depender del ciclo de aldeas autónomas, guaridas y objetivos encadenados. El juego se orienta a una experiencia RPG de supervivencia y exploración de mundo abierto, donde el jugador progresa y encuentra amenazas en el mundo sin tener que resolver aldeas o guaridas para desbloquear la siguiente etapa.

Este cambio **no es una eliminación indiscriminada de entidades, bloques o sistemas**. Es una separación de responsabilidades: se retiran los sistemas de aldeas y guaridas del juego activo, pero se conservan expresamente las guardias, el ritual de inicio, la piedra de lore, la progresión global de amenazas y todas las skills del jugador.

## 2. Decisiones confirmadas

1. Se elimina el sistema de aldeas autónomas propio del mod: generación, administración, economía, trabajos, población, estructuras, defensas y ciclo de asedios.
2. Se elimina el sistema de guaridas: generación, administración, núcleos, sellos, oleadas y guardianes exclusivos de guarida.
3. Se conservan las **guardias**: aldeanos guardia de dos roles existentes, espadachines y arqueros, que combaten y suben de nivel.
4. Se conserva el ritual inicial, el círculo de invocación y la piedra de lore.
5. El centro visual del ritual debe incorporar amatista, siguiendo el lenguaje estético del obelisco actual de las aldeas. La referencia de materiales es VillageObeliskLayout: cuerpo de AMETHYST_BLOCK y remate de CALCITE, usando bloques decorativos vanilla en el ritual y no el bloque funcional VillageCoreBlock. Es un cambio exclusivamente estético: no debe recuperar la lógica de núcleo, vida, integridad, asedio ni administración de las aldeas.
6. Se eliminan los bloques de hueso que actualmente coloca el generador del ritual.
7. **Todas las skills actuales del jugador se conservan tal cual.** No se rediseñan, renombran, rebalancean, migran ni eliminan. Cualquier skill nuevo se desarrollará bajo una decisión de alcance explícita y se trabajará directamente en la rama única `feature/autonomous-village`, salvo instrucción contraria del usuario.

## 3. Visión del juego resultante

El jugador aparece en el mundo, completa o descubre la introducción narrativa del ritual y explora libremente. Las amenazas del mundo siguen aumentando mediante los mecanismos globales ya existentes de distancia al spawn compartido y progresión temporal, según el contrato vigente de dificultad global.

No hay una ruta obligatoria de aldeas, una barra de objetivos que fuerce visitar asentamientos, ni una progresión que dependa de destruir núcleos de guaridas. La exploración, el combate, la progresión del jugador, sus skills y sus minions son el centro del ciclo de juego.

Las aldeas vanilla de Minecraft no forman parte del sistema de aldeas del mod y no deben eliminarse ni alterarse. La retirada afecta únicamente a la simulación, generación y administración propietarias de DevilRpg.

## 4. Sistemas que permanecen

### 4.1 Skills y progresión del jugador — protegidos

El árbol de skills actual permanece exactamente como está. El alcance protegido incluye, como mínimo:

- Definiciones, identificadores, prerequisitos, categorías, niveles, máximos, costes y datos de configuración de todos los skills existentes.
- SkillTreeSpendPolicy, SkillCastPolicy, DirectSkillExecutionPolicy, ejecutores, validación del servidor y capability de skills.
- Maná, stamina, puntos de skill, experiencia, niveles del jugador y la relación actual entre subir de nivel y obtener puntos.
- Skills activos, pasivos y de invocación de minions; Soul Wolf, Soul Bear, Wisps y sus variantes.
- Persistencia NBT, sincronización cliente-servidor, paquetes, UI, iconos, descripciones, teclas, cooldowns, costes, efectos, atributos y balance.
- El comportamiento actual de minions y su almacenamiento, adopción, restauración y persistencia.

No cambiar archivos de skills para facilitar la refactorización. Si una clase de skills depende indirectamente de una clase que se desea retirar, mantener un adaptador/contrato compatible o aislar la dependencia sin modificar el comportamiento observable del skill. No eliminar ni reescribir una skill para hacer que compile el nuevo diseño.

Prueba obligatoria: comparar el árbol y los archivos protegidos antes/después, y ejecutar las suites actuales de skills disponibles. La ausencia de cambios en código de skills debe quedar demostrada con el diff.

### 4.2 Guardias — sistema que se conserva y desacopla

Las guardias siguen siendo aldeanos de Minecraft reconocidos por el mod y mantienen sus dos especializaciones:

- Espadachín: combate cuerpo a cuerpo con espada y escudo.
- Arquero: combate a distancia con arco y flechas.

Se conserva su identidad persistente, tipo, equipo, apariencia, sincronización al cliente, comportamiento de combate, recuperación de terreno/agua que resulte aplicable y progresión individual. Los enemigos eliminados por una guardia deben seguir atribuyéndose a esa guardia cuando ese sea el comportamiento actual.

La progresión actual se conserva sin rebalance. El código vigente guarda marcas persistentes en el NBT del aldeano, entre ellas:

- DevilRpgGuardia: identidad de guardia.
- DevilRpgGuardiaTipo: 0 espadachín, 1 arquero.
- DevilRpgGuardiaPuesto: índice/identificador de puesto heredado.
- DevilRpgGuardiaMatanzas: enemigos eliminados.
- DevilRpgGuardiaEntreno: entrenamiento acumulado.
- DevilRpgGuardiaVolviendo y marcas de guardia fundadora/aldea fundadora, si aparecen en la versión actual.

Los nombres reales deben verificarse en el código antes de migrar. No renombrar ni perder estos campos. Los datos históricos de guardias fundadoras pueden quedar obsoletos funcionalmente, pero no deben provocar pérdida de identidad, nivel, estadísticas, inventario o equipo al cargar partidas existentes.

Preservar como línea base la fórmula de progreso, umbrales de nivel, atributos de vida/armadura/daño y sus límites, incluyendo VillageGuardCombatStatsPolicy y los métodos actuales de cálculo. No introducir un rebalance durante esta extracción.

La IA de guardias está actualmente acoplada a VillagerGuardGoal, VillageManager, VillageGenerator, almacenes, barracas, muros, puertas, centro de aldea, rondas y misiones hacia guaridas. Ese acoplamiento debe separarse. Crear un servicio/sistema independiente de guardias (el nombre y paquetes pueden adaptarse al estilo del proyecto) que sea responsable de identidad, roles, estadísticas, progresión, equipo y combate. Una guardia no debe necesitar un VillageManager, una aldea generada, un almacén, un muro o una guarida para conservar su identidad, combatir y subir de nivel.

No se deben inventar en esta tarea interfaces complejas, órdenes tácticas, menús, árboles de mando o nuevos costes de reclutamiento. El método de reclutamiento/obtención de nuevas guardias debe revisarse en el código actual: conservar el punto de entrada existente si puede desacoplarse. Si el único mecanismo de alta depende de la generación de aldeas del mod, documentar claramente ese bloqueo y dejar un servicio independiente listo para que el mecanismo de alta se defina después. No simular que el problema está resuelto dejando inaccesibles todas las guardias nuevas.

El entrenamiento que hoy depende de la barraca no puede seguir consultando VillageGenerator ni estructuras de aldea. Preservar todo el entrenamiento ya persistido. Mantener el progreso por matanzas. Cualquier sustitución por entrenamiento de campo debe ser limitada, basada en actividad real de combate y no en tiempo AFK, y debe conservar la misma escala de progreso; si exige cambiar la curva, dejarlo fuera y reportarlo como decisión separada.

### 4.3 Ritual inicial, círculo y piedra de lore

RitualCircleGenerator y su invocación al crear/cargar el mundo se conservan. El ritual sigue siendo la introducción visual/narrativa colocada alrededor del spawn compartido.

Conservar el anillo exterior estilo Stonehenge y su diseño actual salvo los cambios estéticos expresamente indicados. La implementación vigente utiliza un radio aproximado de 12 bloques, 24 columnas y alterna cobblestone/mossy cobblestone, con trilitos. No rediseñar la geometría exterior por iniciativa propia.

Cambios requeridos:

- Eliminar las tres colocaciones de BONE_BLOCK del RitualCircleGenerator y cualquier otro bloque de hueso que pertenezca exclusivamente a la decoración generada del ritual.
- Incorporar una pieza visible de amatista en el centro de la composición, con el mismo lenguaje estético que el elemento central de las aldeas actuales. Usar el material/forma decorativa de amatista; no instanciar el VillageCoreBlock funcional ni reutilizar su integridad, etapas, daño o BlockEntity.
- Mantener LoreStoneBlock como bloque interactivo de lore. Debe seguir siendo accesible e identificable dentro de la composición central; integrar el elemento de amatista en la base/pedestal/composición sin sustituir ni inutilizar la piedra de lore.
- La amatista es 100 % visual. No es un núcleo, no almacena progreso, no genera enemigos, no inicia un asedio y no crea un objetivo.

LoreStoneBlock mantiene su función narrativa y su interacción básica, incluido el sonido de lectura. El texto debe dejar de prometer una dirección hacia una primera aldea inexistente; conservar la historia de invocación y corrupción del mundo sin introducir una nueva cadena de misiones. Mantener la recompensa única de primera lectura/experiencia si es la que actualmente activa la progresión normal del jugador; no cambiar la entrega de puntos de skill ni su autoridad del servidor. Retirar únicamente los comportamientos que dependan de descubrir aldeas, de ObjectiveTargets o del Diario del Invocado como catálogo de aldeas. No eliminar el bloque ni su identificador de registro.

Compatibilidad de mundos anteriores: RitualCircleGenerator actualmente puede retornar si encuentra LoreStoneBlock en el centro. Por ello, cambiar solo el generador no actualizaría rituales existentes. Añadir una reconciliación/migración idempotente y acotada para el ritual antiguo: retirar únicamente los bloques de hueso en las posiciones exactas que colocaba la versión anterior y añadir la decoración de amatista si el espacio está libre o pertenece al ritual. No borrar bloques de hueso que el jugador haya colocado en otras posiciones, no regenerar el anillo entero y no sobrescribir construcciones del jugador. Si un bloque ajeno impide la actualización, registrar el conflicto y preservar el bloque ajeno.

### 4.4 Dificultad y amenazas del mundo

Conservar ThreatLevel, SpawnScaleProfile y la progresión de amenazas del mundo. La referencia geográfica debe seguir siendo el spawn compartido del mundo, no el spawn de cama, ancla individual, posición del jugador o jugador que activó el spawn. Mantener las reglas temporales/globales existentes según los documentos de decisión vigentes.

Conservar los enemigos hostiles globales del mod y sus sistemas generales de spawn/combate, incluidos AggressiveZombie y AggressiveVex, siempre que no sean exclusivos de una guarida. Conservar el comportamiento global de hordas cuando no dependa del LairManager. No confundir una oleada de guarida con los spawns hostiles del mundo abierto.

### 4.5 Minions

Los minions invocados mediante skills del jugador no son guardianes de guarida. Se conservan íntegramente junto con sus entidades, IA, persistencia, adopción y restauración.

## 5. Sistemas que se retiran del juego activo

Retirar generación, ejecución y mantenimiento de los sistemas propietarios de DevilRpg relacionados con:

- Aldeas autónomas: VillageManager como orquestador de la aldea, VillageGenerator, población generada, puestos, profesiones, economía, despensas, almacenes, herrería, huertas, granjas, taberna, camas y ciclos de necesidades.
- Arquitectura y defensa de aldea: muros, portones, torres/obeliscos, kioscos, campanas, núcleos de aldea, estados de integridad/ocupación/caída, reparación, defensa y asedios.
- Guaridas: LairManager, LairGenerator, LairSavedData y la lógica de estructuras, sellos, núcleos, oleadas, objetivos y guardián exclusivo de guarida (incluido SculkCultivator si la inspección confirma que solo se utiliza allí).
- Progresión obligatoria basada en destinos: ObjectiveManager, ObjectiveTargets y cualquier HUD/barra que indique siguiente aldea, estado del objetivo o guarida.
- Diario/catálogo de aldeas descubiertas y mensajes de progreso cuya única finalidad sea descubrir, salvar, visitar o asediar aldeas.
- Invocador/guardianes narrativos exclusivos de guarida, sin tocar el ritual inicial, el círculo ni la piedra de lore que se conservan.

La lista anterior es funcional, no una orden para borrar todos esos archivos de forma ciega. Antes de eliminar una clase, rastrear referencias, eventos, registros, datos guardados, assets, pruebas, comandos y recursos. Borrar solo cuando no se necesite para compatibilidad ni para otro sistema conservado.

## 6. Compatibilidad y preservación de partidas

- No borrar ni modificar partidas del usuario, playerdata, mundos, estructuras colocadas por jugadores, logs ni evidencia.
- Las aldeas y guaridas de DevilRpg ya generadas pueden permanecer físicamente en partidas antiguas como estructuras heredadas/inertes. No deben seguir siendo administradas, reparadas, reabastecidas, regeneradas ni activar oleadas/objetivos.
- No borrar automáticamente estructuras existentes. La eliminación física de estructuras antiguas es una decisión separada.
- No desregistrar identificadores persistidos de bloques, objetos o entidades sin un plan probado de migración. Mantener registros/deprecaciones compatibles cuando sean necesarios para que los mundos anteriores carguen.
- Conservar NBT de guardias, equipo, roles, matanzas, entrenamiento, atributos/progreso y UUID.
- Conservar anclas/spawn compartido y datos de jugador que todavía se utilicen para dificultad global, skills, XP u otros sistemas conservados.
- Las capacidades/campos de objetivos antiguos solo pueden retirarse después de migrar o dejar de consumirlos de manera compatible; nunca reutilizar sus bytes/IDs para otro significado.

## 7. Orden recomendado de implementación

1. Capturar baseline, confirmar branch/SHA y añadir pruebas de caracterización de guardias, skills y ritual.
2. Extraer primero identidad, roles, progresión, equipo, atributos y combate de guardias a un sistema independiente. Mantener temporalmente adaptadores del código de aldea si hacen falta.
3. Desacoplar IA de guardias de centro/perímetro/muros/puertas, almacenes, barracas, rutas de aldea y misiones a guaridas. No cambiar los contratos de combate ni progresión.
4. Desconectar las llamadas de generación/gestión de aldeas y guaridas del ciclo de mundo/jugador. Retirar sus eventos y objetivos sin romper el spawn global.
5. Simplificar ObjectiveManager/HUD/Diario y LoreStoneBlock: eliminar las referencias a aldeas/guaridas, conservando lore y recompensa de primera lectura especificadas.
6. Actualizar el ritual: amatista central visible, sin bloques de hueso, y migración segura/idempotente de rituales antiguos.
7. Aplicar compatibilidad de registros y NBT para mundos existentes.
8. Eliminar clases y assets que queden realmente muertos, después de probar que no hay dependencias desde skills, minions, mobs globales, mundo, ritual ni guardias.
9. Ejecutar gates automatizados y escenarios de runtime. Corregir, volver a probar y repetir hasta cumplir los criterios de aceptación.
10. Publicar una rama temática con commits claros e informe completo. No fusionar a la principal; la integración posterior se hará después de revisar el resultado y de agregar los nuevos skills.

## 8. Criterios de aceptación

### Guardias
- Una guardia marcada como espadachín conserva su rol, equipo, armadura, UUID, NBT, nivel y atributos tras guardar/cargar.
- Una guardia marcada como arquero conserva su rol, equipo, armadura, UUID, NBT, nivel y atributos tras guardar/cargar.
- Ambas atacan sin requerir una aldea o una guarida.
- Los ataques, escudo, flechas y atribución de bajas funcionan.
- Las matanzas incrementan el progreso exactamente con la curva actual; los atributos coinciden con la política anterior para el mismo progreso.
- El entrenamiento persistido no se pierde; ningún entrenamiento AFK nuevo infla niveles.
- La IA no consulta VillageGenerator, centro de aldea, muros, puertas, almacenes, barracas ni LairManager para funcionar.
- No se introducen nuevas pantallas, órdenes o costes de reclutamiento en esta tarea.

### Mundo abierto
- En un mundo nuevo no se genera ninguna aldea o guarida de DevilRpg.
- No se generan núcleos/sellos ni oleadas/guardianes de guarida.
- No hay barra/objetivo que obligue a dirigirse a una aldea o guarida.
- Los spawns hostiles globales y la dificultad por spawn compartido/tiempo continúan funcionando.
- Los pueblos vanilla y sus aldeanos no sufren regresiones ajenas a la guardia.

### Ritual
- En mundo nuevo aparece una sola instalación ritual en el spawn compartido.
- El anillo exterior existente permanece.
- La composición central muestra amatista y mantiene LoreStoneBlock interactivo.
- No queda ningún BONE_BLOCK en las posiciones decorativas que generaba el ritual.
- Leer la piedra muestra lore vigente, reproduce el sonido y conserva la recompensa única existente.
- La segunda lectura no duplica XP/recompensas.
- En mundos anteriores la migración quita solo los huesos generados en las posiciones conocidas y añade amatista sin sobrescribir bloques ajenos.
- La migración se puede ejecutar varias veces sin duplicar ni degradar la estructura.

### Skills
- Diff vacío en todos los archivos protegidos del sistema de skills.
- Árbol, IDs, niveles, puntos, costes, límites, UI, paquetes y resultados actuales son iguales al baseline.
- Suites actuales de skills PASS; si el entorno impide runtime de cliente, marcar ese punto como BLOCKED/NOT RUN con evidencia, nunca como PASS.
- Skills de minions y sus entidades continúan funcionando.

### Compatibilidad
- Un mundo anterior carga sin perder bloques/entidades registradas, playerdata ni guardias.
- Las estructuras antiguas de aldeas/guaridas no se borran automáticamente.
- No se altera contenido de mundos originales durante pruebas.

## 9. Riesgos y límites

El principal riesgo es el alto acoplamiento: VillageManager no solo gestiona asentamientos; actualmente aloja datos y progresión de guardias. El segundo riesgo es la compatibilidad de registros/NBT. El tercero es confundir el Invocador/guardianes de guarida con el ritual inicial, que expresamente se conserva. El cuarto es tocar las skills al retirar una clase que se considere obsoleta sin haber rastreado referencias.

Una suite headless verde no prueba por sí sola generación de mundo, renderizado, interacción ni comportamiento dentro de Minecraft. Reportar separadamente compilación, pruebas automatizadas, pruebas headless, cliente real y persistencia de mundo.

## 10. Documentos y código relacionados

- RitualCircleGenerator.java — generador actual del ritual.
- LoreStoneBlock.java — lore, recompensa de primera lectura y dependencias antiguas de aldea.
- VillagerGuardGoal.java — IA actual de guardias y acoplamientos a la aldea.
- VillageManager.java — tags, progreso y atributos actuales de guardias, mezclados con la administración de aldeas.
- VillageGuardCombatStatsPolicy.java — curva de atributos.
- VillageGuardLoadoutPolicy.java — equipo de guardias.
- ObjectiveManager.java y ObjectiveTargets.java — objetivos actuales vinculados a aldeas/guaridas.
- LairManager.java, LairGenerator.java y LairSavedData.java — sistema de guaridas.
- WORLD-GLOBAL-DIFFICULTY-AND-SPAWNPROFILE-DESIGN.md — contrato de dificultad global.
- 2026-11-24-L9-SKILL-TREE-VALIDATED.md, 2026-11-25-SKILLS-SERVER-AUTHORITY-AND-PASSIVES.md y 2026-11-25-SKILLS-SECURITY-HARDENING.md — evidencia y contratos de skills.
- DEVELOPMENT-BRANCH-WORKFLOW.md — flujo obligatorio de ramas.

**Regla final:** retirar aldeas, guaridas y su progresión obligatoria; conservar guardias, skills, minions, dificultad global, ritual, círculo y piedra de lore.
