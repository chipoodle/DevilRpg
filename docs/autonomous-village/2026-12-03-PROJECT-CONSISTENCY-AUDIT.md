# Auditoría de identidad, código y documentación — DevilRpg

**Fecha:** 03-dic-2026  
**Repositorio:** `chipoodle/DevilRpg`  
**Rama:** `feature/autonomous-village`  
**HEAD local (ref):** `15cdbd61b0f2ed4c8e1e8a38dd733480172a417a`  
**HEAD local origin (ref):** `15cdbd61b0f2ed4c8e1e8a38dd733480172a417a`  
**HEAD remoto consultado en GitHub:** `15cdbd61b0f2ed4c8e1e8a38dd733480172a417a`  
**Alcance:** identidad del workspace, revisión estática focalizada de navegación/agua, persecución, guardias y salud de minions, consistencia documental y corrección de una prueba defectuosa.

## 1. Identidad: DevilRpg y AegisDesk son cosas distintas

Comprobaciones directas en el workspace:

- `/workspace/.git/config` tiene `origin=https://github.com/chipoodle/DevilRpg.git`.
- `/workspace/.git/HEAD` apunta a `refs/heads/feature/autonomous-village`.
- Las refs locales `refs/heads/feature/autonomous-village` y `refs/remotes/origin/feature/autonomous-village` contienen el mismo SHA `15cdbd61...`.
- GitHub devuelve el repositorio `chipoodle/DevilRpg`, cuya rama por defecto es `feature/autonomous-village`, y el último commit consultado coincide con ese SHA.
- `settings.gradle` declara `rootProject.name='devilrpg'`; `gradle.properties` declara `mod_id=devilrpg`, Minecraft 1.21.1 y NeoForge 21.1.249.
- `DevilRpg.java` declara `MODID='devilrpg'`; el código está bajo `com.chipoodle.devilrpg`.

**Conclusión:** el `/workspace` abierto por AegisDesk contiene el repositorio DevilRpg. AegisDesk es el conector que permite acceder a los archivos; no es el proyecto, no es una dependencia del mod y no debe mezclarse con su código/configuración.

**Límite:** no se ejecutó `git status`; por tanto, staged/modified/untracked, limpieza del árbol y worktrees no quedan verificados en esta revisión. La coincidencia de refs no prueba un árbol limpio.

## 2. Política operativa corregida

La política anterior asignaba Harness como ejecutor obligatorio y pedía handoffs ChatGPT↔Harness. Eso ya no corresponde al flujo solicitado por el usuario.

Cambios documentales realizados:

- `CHATGPT-COLLABORATION-POLICY.md`: ahora define ChatGPT como responsable directo y AegisDesk como herramienta de acceso. Harness queda fuera del flujo salvo petición expresa.
- `CHATGPT-HARNESS-WORKFLOW.md` y `WORKFLOW.md`: marcados como históricos/archivados; no deben gobernar sesiones nuevas.
- `NEXT-SESSION.md`, `docs/CONTINUAR.md`, `docs/PENDIENTE.md` y `autonomous-village/CONTINUAR.md`: reciben checkpoint vigente y corrigen la referencia obsoleta de persecución a 48 bloques.
- Este informe registra los límites de verificación. Los informes históricos no se borraron ni se reescribieron.

## 3. Contradicciones técnicas resueltas por inspección de código

### 3.1 Water escape

La matriz de `2026-12-03-NAVIGATION-ARCHITECTURE-AUDIT.md` describía una duplicación parcial de estado entre `EscapeWaterGoal` y `WaterEscapeController`. Esa descripción pertenece a una revisión anterior a la migración.

El código actual observado en `AggressiveZombieEntity.EscapeWaterGoal`:

- Mantiene una instancia de `WaterEscapeController`.
- Delega el episodio mediante `controller.tick(...)`.
- Usa `controller.shouldKeepOwnerActive(...)`, `pause()`, `cancel()`, `isExhausted()`, `shore()` y `stuckTicks()`.
- El Goal conserva adaptadores específicos del zombi: `NavExecutor`, objetivo táctico y BREAK acotado.

`VillagerGuardGoal` también consume `WaterEscapeController`, pero conserva Brain/`WALK_TARGET` como autoridad de movimiento.

El callback del zombi valida la orilla mediante `NavWaypointCellPolicy.isStandable(level, feet)`, por lo que el fondo sólido sumergido no se acepta como rellano seco.

**Conclusión:** la migración del episodio compartido sí está presente en el código observado. La auditoría arquitectónica antigua queda supersedida en esa parte por `ed4bf203`; el rechazo de orilla sumergida está en `f626b62d`; la repetición runtime se documenta en `ae479783`. Se añadió una nota de supersesión al informe arquitectónico, sin alterar su evidencia histórica.

### 3.2 Persecución del zombi del mundo

El código actual de `AdvanceUnderFirePolicy` declara `WORLD_PURSUIT_LEASH_SQR=3600` (60 bloques), memoria de 120 ticks y waypoints de 12 bloques con refresco de 20 ticks.

`RememberingPlayerTargetGoal.canUse()` aplica `playerAcquisitionRange(...)` a las condiciones reales de adquisición; para el zombi del mundo el rango queda limitado a 60, mientras el asedio conserva su FOLLOW_RANGE configurado. `canContinueToUse()` exige LOS para renovar memoria y libera el objetivo al expirar o salir del radio.

Los índices `docs/CONTINUAR.md`, `docs/PENDIENTE.md` y `autonomous-village/CONTINUAR.md` todavía afirmaban 48 bloques. Se actualizaron a 60; los informes de 48 quedan como historia.

### 3.3 Salud de minions

El código observado contiene:

- `IPassiveMinionUpdater.applyPassives()`: conserva el déficit de salud al cambiar atributos.
- `PlayerMinionCapabilityImplementation.prepareAdoptedMinion()`: captura el déficit antes de reaplicar nivel/pasivos y lo restaura después.
- `SoulWolf.updateLevelPreservingHealth()`: preserva salud al actualizar un lobo recuperado.
- Los métodos de actualización de wisps y oso pueden inicializar salud completa, pero la adopción común restaura el déficit después.
- `MinionHealthPreservationPolicyTest` y `SoulWolfHealthPolicyTest` existen y están incluidos en `policyTest` en `build.gradle`.

**Defecto de prueba encontrado y corregido en esta auditoría:** una sobrecarga de `comprobar(caso, ok, ignorado)` ignoraba el valor real. La prueba de límite del nuevo máximo podía pasar aunque la condición real fuera falsa. Se cambió a `comprobar(caso, actual)`, que evalúa el booleano recibido. El test aún no se ha ejecutado.

### 3.4 Guardia «Asaltando la guarida»

Se confirmó una contradicción estática que coincide con el síntoma descrito:

1. `marchaDe()` podía devolver una marcha activa.
2. Si el guardia no tenía el equipo requerido, `canUse()` le asignaba `puntoDeGuardia()`, pero dejaba `marchando=true`.
3. `tick()` volvía a marcarlo como marchando aunque `sinEquipo=true`.
4. El flujo pausaba `recuperacionAgua` por considerar que estaba en marcha y, al llegar al puesto del pueblo, entraba en la rama `if (marchando)` que escribe «Asaltando la guarida» y retorna sin rotar la patrulla.

Esto explica por código cómo un guardia sin equipo podía quedarse en su puesto dentro de la aldea con la etiqueta de asalto, además de competir indebidamente con el rescate. La causa estática del camino lógico queda **CONFIRMADA**; que sea exactamente el estado de la partida del usuario requiere runtime.

Se implementó `GuardMarchPolicy`: una marcha solo es efectiva si existe destino, el guardia tiene equipo y no está yendo al almacén. Si falta equipo, el estado vuelve a PATROL o al flujo de retorno; el rescate acuático ya no se pausa por una marcha que no puede ejecutar. La selección del almacén también precede a la marcha cuando `equipando=true`.

No se modificaron descanso, cooldowns, combate ni el propietario Brain/MOVE. Falta ejecutar tests y validar en runtime la partida real.

### 3.5 Latencia melee

El informe de pendientes del 02-dic decía que al cambiar `selectedTarget` no se reiniciaba `attackTicks`. En el código actual de `AggressiveZombieEntity.PursueTargetGoal.tick()`, el bloque `selectedTarget != target` ahora establece explícitamente `attackTicks = 0`.

La sospecha concreta de heredar el cooldown al cambiar de objetivo ya no coincide con el código observado. La latencia de combate global sigue sin una medición runtime actual; no se cambia cooldown, rango ni daño en esta auditoría.

## 4. Correcciones de código realizadas

### 4.1 Guardia: asignación efectiva de marcha

- Nuevos archivos: `GuardMarchPolicy.java` y `GuardMarchPolicyTest.java`.
- `VillagerGuardGoal.canUse()` y `tick()` ahora resuelven una asignación única: `PATROL`, `WAREHOUSE` o `LAIR`.
- La marcha programada solo se considera `LAIR` si el guardia tiene equipo y no está equipándose.
- Si el guardia está marcado como varado y no puede ejecutar la marcha, la política devuelve `PATROL` y el retorno por calle precede al almacén; una marcha equipada y ya ejecutable conserva su prioridad.
- Sin equipo y sin mejora disponible, vuelve a patrulla. La recuperación de agua no se pausa por una marcha no ejecutable.
- Si está en agua, PATROL temporal suspende almacén/marcha y permite que `WaterEscapeController` recupere al guardia; al salir del agua, la marcha/equipamiento puede reanudarse.
- Con equipo pendiente o revisión diaria, el destino es el almacén antes de marchar, salvo que el guardia requiera retorno/rescate.
- `GuardMarchPolicyTest` contiene diez casos y quedó registrado en `policyTest`.

### 4.2 Salud de minions: aserción booleana real

- Archivo: `src/test/java/com/chipoodle/devilrpg/entity/MinionHealthPreservationPolicyTest.java`.
- Antes: helper booleano recibía `ok` y `ignorado`, pero solo comprobaba `ok`; la expresión real se pasaba como argumento ignorado.
- Después: el helper recibe `actual` y falla cuando `actual == false`.

No se modificaron otras mecánicas de producción.

## 5. Validación y límites

**Hecho:**
- Lectura de identidad Git local y consulta del repositorio/commit remoto.
- Inspección estática focalizada de fuentes y pruebas indicadas.
- Corrección del test booleano de salud de minions.
- Corrección de la asignación de marcha del guardia, con política pura y diez casos de prueba añadidos.
- Actualización de índices y políticas documentales.

**Validación ejecutada tras autorización expresa (03-dic-2026):**
- Comando exacto: `gradle compileJava compileTestJava policyTest`
- Directorio: `/workspace`; timeout: 600 s.
- Resultado: **FAIL**, exitCode=1, timedOut=false, duración 30.901 s.
- El build no pudo determinar dependencias de `:compileJava` porque Gradle no encuentra un toolchain Java 21 (`languageVersion=21`). El entorno informa Java 25.0.5.1+2-LTS; el resolver Foojay falló porque su servicio SystemInfo no está disponible.
- Por tanto, `compileJava` no comenzó; `compileTestJava` y `policyTest` no se ejecutaron. No es evidencia de un error de compilación en el código fuente.
- Gradle 9.9.3 mostró advertencias de funcionalidades deprecadas incompatibles con Gradle 10; no se investigaron porque el build quedó bloqueado antes de compilar.

**No ejecutado:**
- `git status`, diff Git, commit, push o inspección de worktrees.
- Lint y cliente/servidor Minecraft runtime.
- Pruebas de guardia congelado, latencia melee o persistencia de minions en una partida real.

No se ejecutó ningún comando adicional, no se usó `clean` y no se borraron artefactos. El siguiente paso requiere resolver la disponibilidad de JDK 21 en el entorno autorizado; no se reintentó el build ni se ejecutó ningún otro comando.

## 6. Preservación

No se borró, movió ni renombró ningún mundo, log, carpeta de laboratorio, artefacto de `build/` o archivo untracked durante esta auditoría. No se ejecutó `gradlew clean`. Los cambios se limitan a `VillagerGuardGoal`, la política/test nuevos de marcha, la corrección del test de salud y documentación operativa/índices.

## 7. Pendientes reales

1. Ejecutar el gate estático tras aprobación y registrar resultados del SHA exacto.
2. Verificar el estado Git completo (status, staged, untracked, divergencia y worktrees) con un medio Git autorizado.
3. Validar en runtime el fix de marcha del guardia, especialmente guardia sin equipo durante marcha activa, rescate acuático y patrulla.
4. Medir latencia melee actual; no asumir que la antigua hipótesis de cooldown sigue vigente.
5. Validar persistencia de salud de minions en runtime: daño → carga de chunk y daño → salir/entrar.
6. Completar una auditoría de código por subsistema; esta revisión fue focalizada, no una certificación exhaustiva de todos los paquetes.

## 8. Addendum — validación estática y corrección de cámara (04-dic-2026)

### 8.1 Resultado del build

Codex reportó que ejecutó directamente dentro del contenedor AegisDesk, con el mismo JDK, wrapper y caché:

- Java: 21.
- Gradle Wrapper: 8.8 (confirmado también en `gradle/wrapper/gradle-wrapper.properties`).
- Comando: `gradle compileJava compileTestJava policyTest`.
- Resultado: **BUILD SUCCESSFUL in 35m 47s**.
- Tareas: 5 actionable tasks, 5 executed.
- Las tareas `compileJava`, `compileTestJava` y `policyTest` pasaron según el reporte.
- Avisos: APIs obsoletas y operaciones unchecked; no se reportaron errores.

**Procedencia y límite:** este resultado fue reportado por Codex y no fue producido por la llamada MCP de ChatGPT. El job MCP iniciado por ChatGPT (`e72b8d4c-cff6-4adb-a6ef-c4c909ee8c10`) después devolvió `COMMAND_JOB_NOT_FOUND` / resultado expirado; por ello no es posible recuperar su resultado final desde ese job. La evidencia externa reportada permite registrar el build como PASS reportado, pero no atribuirlo a MCP ni declarar validación runtime.

### 8.2 Corrección de firma de cámara

Se inspeccionaron los dos archivos que Codex indicó:

- `src/main/resources/META-INF/accesstransformer.cfg`: la entrada es ahora `public net.minecraft.client.Camera move(FFF)V`.
- `ClientForgeCustomCameraEventSubscriber.java`: los tipos de reflexión son `float.class` y los argumentos de `Method.invoke` usan literales float (`0.0F`, `1.1F`, etc.).

La firma corresponde a tres parámetros `float` y coincide entre el access transformer y la búsqueda reflexiva. Codex reporta que el chequeo de esos cambios pasó. No se ejecutó aquí una compilación adicional después de inspeccionarlos.

### 8.3 Estado y próximos pasos

- La ref local observada continúa apuntando a `15cdbd61b0f2ed4c8e1e8a38dd733480172a417a`; no se ha verificado `git status`, por lo que no se afirma que los cambios estén committeados ni que el árbol esté limpio.
- No se repite el build estático: el resultado reportado ya es satisfactorio y el wrapper/cache están preparados.
- Pendiente: inspección de diff/estado Git mediante una vía autorizada y pruebas runtime acotadas en Minecraft para guardias y persistencia de salud de minions.
- La corrección de cámara queda validada por el chequeo reportado, pero requiere que el build exitoso incluya exactamente esos cambios; el reporte de Codex afirma que sí se ejecutó sobre ese workspace, sin proporcionar aquí un SHA de contenido.
- No se utilizó Harness ni se ejecutaron comandos de limpieza.

## 9. Addendum — preservación de asignación de almacén (04-dic-2026)

Durante la revisión posterior al build se encontró un defecto de ciclo de vida en `VillagerGuardGoal`: `canUse()` puede establecer `equipando=true` para que un guardia ya equipado revise una mejora diaria en el almacén, pero `start()` borraba esa bandera antes del primer `tick()`. Como el camino de `tick()` solo reconstruye `equipando` cuando falta equipo, la revisión diaria de un guardia ya equipado podía perderse y el guardia podía llegar al punto de apoyo sin ejecutar `equipar()`.

Cambio aplicado:
- `start()` ya no borra `equipando`; conserva la asignación recién calculada por `canUse()`.
- Se mantiene el recálculo dinámico de `GuardMarchPolicy` en cada `tick()`, de modo que entrar en agua suspende almacén/marcha y permite el rescate.
- Se añadió a `GuardMarchPolicyTest` el caso de revisión diaria con guardia equipado y sin marcha activa.

**Validación de este último cambio:** pendiente. Job AegisDesk iniciado: `4640d189-6e2f-43e2-837c-fbf824add86b`; Java 21, Gradle Wrapper 8.8, tareas `compileJava compileTestJava policyTest`. No declarar PASS hasta recibir estado final y código de salida.
