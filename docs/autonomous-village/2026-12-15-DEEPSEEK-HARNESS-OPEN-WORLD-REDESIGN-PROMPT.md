# Prompt integral para DeepSeek Harness — Rediseño open-world de DevilRpg

Actúa como **implementador técnico principal y responsable de validación iterativa** para esta tarea concreta. El usuario autoriza expresamente que DeepSeek Harness modifique código de producción en una rama temática propia, ejecute pruebas, corrija defectos y repita el ciclo hasta alcanzar los criterios de aceptación. Esta autorización es específica de este encargo y prevalece sobre la política general que normalmente limita Harness a validar sin implementar.

## 1. Fuente de verdad y objetivo

Lee primero, en este orden:

1. AGENTS.md del repositorio y las instrucciones de desarrollo locales.
2. docs/autonomous-village/2026-12-15-OPEN-WORLD-GUARDS-SKILLS-REDESIGN.md.
3. docs/autonomous-village/DECISIONS.md.
4. docs/autonomous-village/CHATGPT-COLLABORATION-POLICY.md.
5. docs/autonomous-village/DEVELOPMENT-BRANCH-WORKFLOW.md.
6. docs/autonomous-village/NEXT-SESSION.md y el checkpoint/informes actuales de guardias, skills, spawn global, aldeas y guaridas.
7. Código real y pruebas actuales. Los informes históricos son contexto, no sustituyen la inspección del HEAD actual.

Repositorio: chipoodle/DevilRpg
Workspace habitual: /workspace
Minecraft 1.21.1 / NeoForge 21.1.249
Mod ID: devilrpg
Paquete: com.chipoodle.devilrpg

El objetivo es retirar del juego activo el sistema de aldeas autónomas, guaridas y objetivos encadenados, conservando las guardias espadachines/arquero con su progresión, todas las skills actuales del jugador, los minions, dificultad global y ritual inicial/círculo/piedra de lore. Cumple literalmente la especificación vinculada; no la simplifiques a borrar paquetes o clases.

## 2. Crear una rama derivada de la principal

Antes de editar:

1. Ejecuta git status, identifica la rama actual, HEAD, ramas, operaciones Git activas y archivos modificados/untracked.
2. Ejecuta git fetch origin.
3. Identifica la rama principal exclusivamente mediante origin/HEAD. No supongas main/master. En la verificación del 15-dic-2026, origin/HEAD apuntaba a feature/autonomous-village y esa rama estaba en f4b64fe807b4ea4f40d1508ba4ef951f31d29fae. Vuelve a verificarlo; no asumas que sigue igual.
4. Confirma que el checkout local de la rama principal esté limpio y exactamente sincronizado con origin/<default>. Si no lo está, no lo limpies ni lo reescribas: preserva el estado y reporta el bloqueo.
5. Crea una rama nueva llamada refactor/open-world-guards desde el HEAD actual de origin/HEAD. Si ya existe una rama con ese nombre, no la reutilices ni la sobrescribas: informa su SHA/estado y detente para evitar mezclar trabajo previo.
6. Cambia a la rama temática y comprueba que su padre inmediato sea el HEAD de origin/HEAD. No implementes ni hagas commits en la rama principal.
7. Publica la rama temática mediante push normal cuando haya trabajo listo. Nunca uses force-push.

No hagas stash, reset, clean, checkout destructivo ni borres archivos/mundos locales. No modifiques ramas o stashes ajenos a esta tarea.

## 3. Límites de alcance que no se pueden violar

### PROHIBIDO modificar las skills actuales del jugador

No cambies definiciones, ids, prerequisitos, configuración, niveles, puntos, costes, límites, fórmulas, ejecutores, capacidades, NBT, validación servidor, UI, paquetes, sincronización, maná, stamina, XP o efectos de ninguna skill actual. No cambies tampoco los skills de minions.

Trata como rutas protegidas, como mínimo, src/main/java/com/chipoodle/devilrpg/skillsystem/**, las capabilities de skill/player que las sostienen, registro de skills, ejecutores, network packets, assets/UI de skill, datos JSON/configuración de skills y pruebas de skills. Primero inspecciona el árbol real para ampliar el conjunto protegido. El diff final en esas rutas debe ser vacío.

Si alguna skill referencia código que planeas retirar, no cambies la skill. Mantén un adaptador compatible o desacopla el servicio retirado de otra forma. No borres clases que todavía utilicen skills o minions.

No añadas skills nuevos. ChatGPT trabajará en nuevos skills posteriormente, en una rama separada basada en la rama final de esta refactorización, para integrarlos después. Tu rama debe dejar esa integración limpia y sin conflictos innecesarios.

### Guardias que se conservan

Mantén los aldeanos guardia, espadachines y arqueros, su identidad, roles, equipos, estadísticas, combate, render, sincronización, UUID, NBT, matanzas, entrenamiento acumulado y progresión de nivel. No rebalancees sus fórmulas.

Extrae la lógica de guardias fuera de VillageManager/VillageGenerator y de cualquier infraestructura de aldeas. La guardia debe poder conservar su identidad, combatir y subir de nivel sin necesitar una aldea generada, un muro, una puerta, un almacén, una barraca o una guarida.

No introduzcas en esta tarea menús, órdenes tácticas, una UI de escuadrón, costes de reclutamiento ni un sistema nuevo de mando. Inspecciona cómo se dan de alta actualmente los guardias. Conserva y desacopla el punto de entrada si es independiente; si la única fuente depende de la aldea autónoma, registra con precisión el gap y deja un servicio independiente/API para que pueda conectarse después a una mecánica de reclutamiento, sin inventar una interacción de jugador no aprobada.

Conserva los nombres NBT actuales de los guardias; verifica sus constantes reales antes de migrar. Los valores observados en el código son DevilRpgGuardia, DevilRpgGuardiaTipo, DevilRpgGuardiaPuesto, DevilRpgGuardiaRegresando, DevilRpgGuardiaFundadora, DevilRpgGuardiaFundadoraAldea, DevilRpgGuardiaMatanzas y DevilRpgGuardiaEntreno. No los renombres ni pierdas datos históricos.

### Ritual, círculo y piedra de lore

Conserva RitualCircleGenerator y su generación en el spawn compartido. Conserva el anillo exterior actual, salvo los cambios expresamente solicitados.

Elimina de la decoración del ritual los BONE_BLOCK que el generador coloca actualmente. Incorpora una pieza central visible de amatista siguiendo la referencia real de VillageObeliskLayout: cuerpo AMETHYST_BLOCK y remate CALCITE. Reproduce solo los materiales/apariencia con bloques vanilla decorativos; no uses el VillageCoreBlock funcional ni su lógica de vida, integridad, daño, fases, asedio o datos. La amatista debe integrarse en la misma composición del altar sin reemplazar ni inutilizar LoreStoneBlock.

Conserva LoreStoneBlock como interacción narrativa accesible. Actualiza el texto que menciona la dirección a una primera aldea, porque ya no existirá ese sistema. Conserva el sonido y la recompensa única de primera lectura si existen en el código actual. Quita solo las acciones de revelar aldeas/objetivos o entregar un diario cuya única función sea catalogar aldeas. No cambies XP, niveles ni otorgamiento de puntos de skill.

La migración de mundos antiguos es obligatoria: RitualCircleGenerator puede retornar al detectar LoreStoneBlock, por lo que los rituales antiguos no se actualizarían automáticamente. Crea una reconciliación idempotente y acotada que retire solo los huesos en las posiciones exactas generadas por la versión anterior y agregue la amatista si no pisa bloques ajenos. No borres huesos colocados por jugadores fuera de esas posiciones. No reconstruyas ni reemplaces el anillo completo.

### Dificultad y mundo abierto

Mantén ThreatLevel, SpawnScaleProfile, AggressiveZombie, AggressiveVex y los spawns hostiles globales que no dependan de guaridas. Mantén la progresión ligada al spawn compartido del mundo/tiempo según las decisiones existentes. No sustituyas esa referencia por posición del jugador, cama o spawn individual.

Mantén las skills de invocación y todos los minions del jugador. No confundas esas entidades con el guardián/Invocador de una guarida.

## 4. Trabajo que sí debes realizar

### Fase A — Inventario y baseline

- Dibuja el grafo real de dependencias de VillageManager, VillageGenerator, VillagerGuardGoal, VillageGuardCombatStatsPolicy, VillageGuardLoadoutPolicy, LairManager, LairGenerator, LairSavedData, ObjectiveManager, ObjectiveTargets, LoreStoneBlock y RitualCircleGenerator.
- Localiza los event subscribers, tick handlers, registros, comandos, bloques, entidades, HUD, assets, capabilities, saved data, NBT, pruebas y referencias indirectas.
- Identifica qué partes de VillageManager son exclusivamente de guardias y cuáles de aldeas. No borres métodos de guardias por pertenecer a una clase con nombre de aldea.
- Captura baseline reproducible: compilación, suites de skills, pruebas de guardias, save/reload y generación del ritual. Registra SHA, comandos, exit codes, logs y cobertura.
- Añade pruebas de caracterización antes de extraer si no existen.

### Fase B — Extraer guardias primero

- Crear un subsistema independiente para identidad/registro, rol, progresión, estadísticas, loadout/equipo, sincronización y combate.
- Mantener los nombres de tags NBT y compatibilidad con guardias guardados en mundos anteriores.
- Extraer la curva actual sin rebalance. Prueba valores iniciales, intermedios, topes y umbrales exactos de nivel.
- Mantener sword+shield y bow+arrow. La provisión de equipo no puede depender de un almacén que será eliminado. Conserva el equipo ya portado y crea una ruta independiente de loadout coherente con la política actual, sin cambiar el balance.
- Separar la lógica de patrulla/descanso/puesto de la lógica de combate. El comportamiento de guardia fuera de una aldea debe ser estable y no intentar navegar a coordenadas, paredes o puestos inexistentes.
- Las rutinas de agua/terreno de guardias que sean genéricas y funcionales pueden permanecer.
- Preservar el entrenamiento NBT acumulado. Eliminar la dependencia de barracas sin convertir tiempo AFK en XP. Mantener la progresión por matanzas; cualquier entrenamiento de campo debe ser activo, de escala equivalente y probado.
- Ejecutar save/reload con espadachín y arquero. Comparar UUID, NBT, equipo, nivel y atributos antes/después.
- No cerrar la fase si una guardia solo conserva el tag pero pierde combate, equipo o progresión.

### Fase C — Retirar aldeas y guaridas del runtime

- Eliminar futuras generaciones y todo tick/mantenimiento de aldeas autónomas y guaridas.
- Desconectar asedios, núcleos, sellos, integridad, ocupación, campanas, reparaciones, oleadas y guardianes exclusivos de guarida.
- Retirar la progresión obligatoria de ObjectiveManager/ObjectiveTargets y el HUD/barra de aldea/guarida.
- Revisar Diablo/Invocador y la narrativa: se retira todo lo que sea específico del circuito de aldeas/guaridas, pero el ritual inicial y LoreStoneBlock permanecen.
- Las aldeas vanilla de Minecraft no se deben modificar.
- No borrar las estructuras antiguas de los mundos. Se pueden quedar como restos físicos inertes.
- No desregistrar IDs persistidos de bloques/entidades si eso rompe guardados anteriores. Mantener registros deprecated/compatibilidad para bloques, items, entities y saved data cuando sea necesario.
- Eliminar clases/assets solamente después de que no queden referencias ni dependencias de mundos antiguos.

### Fase D — Actualizar el ritual

- Conservar círculo exterior.
- Eliminar decoración ósea del ritual.
- Agregar amatista visible en centro, como decoración.
- Mantener piedra de lore accesible y la recompensa de primera lectura una sola vez.
- Quitar referencias a la primera aldea, objetivo y diario de aldeas.
- Migrar rituales anteriores con guardas idempotentes y sin sobrescribir bloques de jugador.
- Probar mundo nuevo y mundo anterior.

### Fase E — Compatibilidad y no regresión

- Probar al menos una copia de un mundo anterior que tenga guardias guardados, estructuras de aldea, guarida y ritual antiguo. No uses ni modifiques el original.
- Conservar las guardias y playerdata.
- No generar aldeas/guaridas nuevas tras entrar/explorar el mundo.
- Comprobar que las estructuras antiguas no activan managers, oleadas u objetivos.
- Comprobar que enemigos globales y dificultad siguen progresando por spawn compartido/tiempo.
- Verificar que las skills son idénticas al baseline y que los minions siguen invocándose y persisten.

## 5. Matriz de aceptación obligatoria

No declares terminado hasta que cada criterio tenga PASS o un bloqueo real documentado:

G1. Espadachín: persiste rol/UUID/equipo/NBT/nivel/atributos después de save/reload.
G2. Arquero: persiste rol/UUID/equipo/NBT/nivel/atributos después de save/reload.
G3. Combate: espada/escudo y arco/flechas funcionan sin aldea ni guarida.
G4. Progresión: matanzas y progreso generan exactamente los niveles/atributos definidos por la política anterior.
G5. Legacy NBT: datos antiguos de guardia se leen sin pérdida ni duplicación.
G6. Desacoplamiento: la IA/combate/progresión de guardia no invoca VillageManager, VillageGenerator, almacenes, barracas, muros, puertas ni LairManager.
W1. Mundo nuevo: no aparecen estructuras/aldeas autónomas ni guaridas de DevilRpg.
W2. Mundo existente: aldeas/guaridas viejas permanecen físicamente, no se administran ni vuelven a lanzar oleadas.
W3. Vanilla: estructuras y aldeanos vanilla no se alteran.
W4. Dificultad: ThreatLevel/SpawnScaleProfile y spawns globales siguen operativos con spawn compartido.
R1. Ritual nuevo: círculo único en spawn, piedra de lore activa, amatista central visible, cero huesos de decoración ritual.
R2. Ritual antiguo: migración idempotente, huesos solo en posiciones antiguas eliminados, bloques ajenos intactos.
R3. Lore: texto actualizado, sonido y recompensa única de primera lectura funcionan; no hay reveal de aldeas ni diario de catálogo.
S1. Diff en rutas protegidas de skills: VACÍO.
S2. Suites de skills existentes: PASS.
S3. Minions actuales: invocación, comportamiento y persistencia PASS.
C1. Compilación/tests/lint/diff-check: PASS.
C2. Cliente real/runtime: PASS para escenarios que requieren mundo, generación, interacción y render; si el entorno lo impide, BLOCKED con causa y evidencia, nunca lo conviertas en PASS por pruebas headless.
C3. Compatibilidad: copia de mundo anterior carga y conserva playerdata/guardias/bloques/entidades registradas.

## 6. Loop de implementación y prueba — obligatorio

Trabaja iterativamente, sin pedir al usuario confirmación para cada corrección:

1. Identifica el primer criterio fallido o riesgo concreto.
2. Reproduce con una prueba focal pequeña y captura evidencia.
3. Determina la causa en código real; separa hechos de hipótesis.
4. Corrige el defecto en la rama temática sin tocar rutas protegidas.
5. Añade una prueba de regresión que fallaría antes de la corrección.
6. Ejecuta la prueba focal, luego las suites afectadas, después gates globales apropiados.
7. Ejecuta git diff --check y revisa el diff completo.
8. Registra SHA, comando, duración, exit code, resultado, logs y evidencia.
9. Repite el ciclo hasta que todos los criterios automatizables pasen y los escenarios de runtime que puedan ejecutarse estén verificados.

No hagas rondas interminables de pruebas completas cuando una prueba focal basta para diagnosticar. Pero no declares PASS por inspección estática ni reduzcas criterios para conseguir verde. No bajes umbrales, no desactives sistemas conservados y no alteres balance para que las pruebas pasen.

Si el cliente real o un fixture no puede arrancar, primero sigue el procedimiento actual que ya ha funcionado en este proyecto, incluidos los documentos de inicio normal del cliente y Harness. No concluyas que es imposible solo por un intento fallido. Diagnostica el fallo. Si finalmente queda bloqueado, registra evidencia reproducible y no lo presentes como PASS.

Cada iteración debe actualizar el informe de trabajo. Al final deben quedar:
- Informe maestro de implementación con estado G1–G6, W1–W4, R1–R3, S1–S3 y C1–C3.
- Informes focales de fallos y correcciones importantes.
- Evidencia de comandos, SHAs, logs, mundo de prueba y resultados.
- NEXT-SESSION.md actualizado con lo terminado, lo abierto y la instrucción exacta para continuar.
- Lista final de archivos/clases retirados, deprecados y conservados, con motivo.
- Inventario de registros antiguos que se mantienen por compatibilidad.

## 7. Git y entrega

- Todos los cambios de código y pruebas van únicamente en refactor/open-world-guards.
- Commits pequeños o por fases con mensajes descriptivos. No commits directamente en la rama principal.
- Push normal a origin/refactor/open-world-guards; nunca force-push.
- No hagas merge con la rama principal.
- No incorpores nuevos skills ni te anticipes al trabajo posterior de ChatGPT.
- Antes de terminar, valida status limpio, HEAD exacto, upstream, diff contra la base, y que las rutas protegidas de skills no cambiaron.
- Entrega un resumen con el SHA base, SHA final, nombre de rama, URL de rama, commits, pruebas PASS/FAIL/BLOCKED/NOT RUN y artefactos.

La rama debe quedar lista para que ChatGPT cree después una rama de nuevos skills derivada de este resultado, agregue nuevas skills sin tocar el alcance de esta refactorización y, una vez validadas, se integre esa rama de skills con refactor/open-world-guards.

## 8. No hagas

- No trabajes en la rama principal.
- No asumas main/master.
- No borres mundos, playerdata, logs o pruebas anteriores.
- No elimines registros de entidades/bloques guardados sin compatibilidad.
- No cambies las skills del jugador ni sus minions.
- No cambies la curva de progresión de guardias.
- No elimines ritual, círculo ni piedra de lore.
- No dejes bloques de hueso de la decoración antigua del ritual.
- No conviertas la amatista en un núcleo funcional.
- No mantengas aldeas o guaridas activas por accidente.
- No declares PASS si solo compiló o pasó una suite headless.

**Resultado esperado:** una refactorización de mundo abierto terminada en una rama aislada y verificable, con guardias que siguen combatiendo y subiendo de nivel, skills actuales intactas, ritual de inicio conservado y los sistemas de aldeas/guaridas retirados de forma compatible con las partidas existentes.
