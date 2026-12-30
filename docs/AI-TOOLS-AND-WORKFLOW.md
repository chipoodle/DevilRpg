# DevilRPG — herramientas, ejecución y protocolo de trabajo para agentes IA

**Actualizado:** 30-dic-2026.  
**Workspace observado:** `/workspace`.  
**Rama canónica:** `feature/autonomous-village`.

Este documento describe cómo operar sobre el repositorio desde ChatGPT/AegisDesk. AegisDesk es una herramienta de acceso al workspace, no una dependencia del mod. Los nombres de herramientas y las conexiones disponibles pueden cambiar; descubre las herramientas y sus esquemas en la sesión actual antes de llamarlas.

## 1. Descubrir las herramientas de la sesión

En el entorno de herramientas de ChatGPT, utiliza Code Mode (`functions.exec`) para consultar `ALL_TOOLS`. Ejemplo de descubrimiento:

```javascript
const matches = ALL_TOOLS.filter(
  tool => tool.name.startsWith("mcp__AegisDesk__")
);
for (const tool of matches) {
  text(tool.description);
}
```

No supongas un `link_id` permanente ni copies uno de conversaciones anteriores. La descripción/esquema de cada herramienta muestra las conexiones autorizadas en la sesión actual. Puede haber más de una conexión con el mismo nombre (`Primary` o `AegisDesk`): primero comprueba `get_diagnostics` y `list_directory` y confirma que apunta al repositorio DevilRPG en `/workspace`. Si las conexiones apuntan a repositorios distintos o la identidad no es clara, no escribas hasta resolverlo. No guardes identificadores de conexión en la documentación.

Para invocar una herramienta:
```javascript
const result = await tools.mcp__AegisDesk__git_status({
  workingDirectory: "/workspace",
  link_id: "<link_id autorizado descubierto en la sesión>"
});
text(result);
```

Pasa los argumentos con el formato exacto del esquema descubierto. No inventes métodos, rutas o campos. No expongas tokens ni credenciales.

#### Restricciones reales de ejecución AegisDesk

- `execute_command` y `start_command` **no son una shell**: no aceptan `bash`, `sh`, `powershell`, `python`, `git`, tuberías ni comandos compuestos. Los únicos programas permitidos son `mvn`, `gradle`, `java` y `javac`; pasa cada argumento como elemento separado del array `arguments`.
- `execute_command` es síncrono y tiene un máximo de 90 segundos. Para builds/pruebas largas usa `start_command`, que devuelve un `jobId` y admite hasta 3600 segundos (máximo dos jobs simultáneos). Consulta ese mismo job con `get_command_status`; no vuelvas a lanzar el comando para comprobarlo.
- Gradle usa el Wrapper del proyecto automáticamente cuando está presente. El `javaVersion` predeterminado de AegisDesk puede ser 25, pero **DevilRPG requiere Java 21**: proporciona siempre `javaVersion: "21"` al ejecutar Gradle/Java.
- Los comandos de build/test ejecutan código del proyecto. Respeta las autorizaciones del usuario y cualquier requisito de aprobación exacta que solicite el esquema vigente (programa, argumentos, JDK, carpeta y timeout). No amplíes el alcance ni ejecutes tareas destructivas por conveniencia.

Ejemplo de job largo (el `link_id` se toma del esquema actual; el valor mostrado es un marcador, no una constante):

```javascript
const job = await tools.mcp__AegisDesk__start_command({
  program: "gradle",
  arguments: ["build", "--warning-mode", "all"],
  javaVersion: "21",
  workingDirectory: "/workspace",
  timeoutSeconds: 900,
  link_id: "<link_id autorizado de la sesión>"
});
text(job); // conservar el jobId devuelto

const status = await tools.mcp__AegisDesk__get_command_status({
  jobId: "<jobId devuelto>",
  link_id: "<link_id autorizado de la sesión>"
});
text(status);
```

Usa `execute_command` para tareas breves que finalicen dentro de 90 segundos y `start_command` para el resto. No inventes un `jobId` ni consultes un job de otra sesión.

### 1.1 Herramientas AegisDesk disponibles

**Workspace / archivos**
- `mcp__AegisDesk__list_directory`: listar nombres y tipos dentro de una ruta autorizada.
- `mcp__AegisDesk__read_file`: leer texto UTF-8.
- `mcp__AegisDesk__edit_file`: sustituir un fragmento único y exacto; falla si no existe o aparece varias veces.
- `mcp__AegisDesk__write_file`: crear un archivo nuevo; rechaza sobrescribir existentes.
- `mcp__AegisDesk__delete_file`: borrar archivos solo tras auditoría y autorización.
- `mcp__AegisDesk__get_diagnostics`: estado/diagnóstico del workspace.

**Comandos y jobs**
- `mcp__AegisDesk__execute_command`: ejecución acotada para acciones cortas.
- `mcp__AegisDesk__start_command`: iniciar proceso largo y obtener `jobId`.
- `mcp__AegisDesk__get_command_status`: consultar el mismo job, sin repetirlo.
- `mcp__AegisDesk__stop_command`: detener únicamente el job propio cuando haya una razón concreta.

El contrato actual de ejecución admite `mvn`, `gradle`, `java` y `javac`; el selector de Java admite 21 o 25. Para Gradle utiliza el Wrapper del proyecto cuando exista. No intentes ejecutar comandos shell compuestos: pasa el programa y los argumentos por separado. Gradle y Maven ejecutan código arbitrario del proyecto, así que confirma la ruta, argumentos, JDK y timeout con las herramientas/autorizaciones vigentes.

**Git**
- Inspección: `git_status`, `git_fetch`, `git_compare`, `git_log`, `git_diff`.
- Escritura: `git_add`, `git_commit`, `git_push`.
- Recuperación/sincronización: `git_rebase`, `git_merge_ff`, `git_pull`, `git_operation_state`, abort/continue.
- Ramas: list/create/switch/delete; en este proyecto no crear ramas salvo petición explícita.
- Stash: list/push/apply/drop. Evita usarlo; si fuera imprescindible para un rebase, protege únicamente rutas propias, restaura y verifica cada archivo, luego retira solo el stash temporal creado por la tarea.

**Minecraft / display**
- `get_graphics_environment`, `start_virtual_display`, `capture_virtual_display`, `stop_virtual_display`.
- `start_minecraft_visual_test`, `get_minecraft_visual_test_status`, `capture_minecraft_visual_test`, `stop_minecraft_visual_test`.

Descubre el esquema específico de cada herramienta antes de usarla. Estas herramientas no autorizan a automatizar entrada humana ni a usar mundos del usuario.

#### Ejecución visual Minecraft con AegisDesk

1. Consulta `get_graphics_environment`. Si necesitas un display, `start_virtual_display` crea un Xvfb aislado y verifica OpenGL core mediante LLVMpipe; no supongas que tener Xvfb equivale a tener OpenGL válido.
2. `start_minecraft_visual_test` requiere un proyecto con Gradle Wrapper y tarea `runClient`. Ejecuta el cliente en un GameDir aislado bajo el work-root gráfico, no en `run/` ni en el mundo personal. Si se proporciona `worldTemplate`, debe ser una copia desechable y su `Data.LevelName` debe coincidir exactamente con `worldName`; la herramienta no inventa un mundo cuando falta la plantilla.
3. La herramienta arranca con `--quickPlaySingleplayer`, configura opciones unattended y devuelve `sessionId`. Guarda ese identificador y consulta `get_minecraft_visual_test_status` sobre la misma sesión. Un proceso vivo no prueba que el mundo esté cargado: exige `worldReady=true` y revisa los estados adicionales que exponga (servidor integrado y jugador unido) antes de capturar.
4. Usa `capture_minecraft_visual_test` solo después de que el mundo esté listo. La captura es evidencia visual complementaria; no sustituye probes/assertions de funcionalidad.
5. Finaliza con `stop_minecraft_visual_test` sobre el `sessionId` exacto. Si AegisDesk creó el display automáticamente, la herramienta administra su cierre. No mates procesos ajenos ni reutilices mundos originales.

No se permite `SendKeys`, clics, entrada sintética de teclado/ratón, manipulación de foco, ni dejar la prueba esperando una persona. Una ejecución detenida, menú principal, onboarding o mundo que nunca alcanzó `worldReady` es `BLOCKED`/`NOT_RUN`, no `PASS`.

**LLM local**
- `local_llm_status`, `local_llm_list_models`, `local_llm_chat`, `local_llm_analyze_code`.
- Son auxiliares optativos, no agentes de autoridad ni requisito de trabajo. No esperar por ellos, no editar concurrentemente los mismos archivos y no declarar revisión/ejecución sin un resultado real. La decisión final se contrasta con source, pruebas y logs.
- La excepción temporal Qwen4 del 30-dic-2026 se define en [`QWEN4-HANDOFF-2026-12-30.md`](QWEN4-HANDOFF-2026-12-30.md): solo revisión de lectura, sin edición ni herramientas. En esta sesión `/v1/models` listó `unsloth/Qwen4-35B-A3B-GGUF`, pero `local_llm_status` expiró y tanto `local_llm_chat` como `local_llm_analyze_code` devolvieron HTTP 400, incluso con una entrada mínima. No atribuirle hallazgos a Qwen; reintentar solo cuando la inferencia local funcione realmente.

### 1.2 GitHub connector

Si está disponible, el conector GitHub permite revisar commits, workflows, jobs, logs y artefactos:
- `fetch_commit`, `fetch_commit_workflow_runs`.
- `fetch_workflow_run_jobs`, `fetch_workflow_job_steps`, `fetch_workflow_job_logs`.
- `fetch_workflow_run_artifacts`, descarga de artifacts.
- `fetch_file` y `update_file` si necesitas editar desde el API.

Para editar archivos del workspace compartido, prefiere AegisDesk. Si GitHub cambia un archivo mientras el workspace está en una rama divergente, primero haz fetch y concilia los commits; nunca sobrescribas una versión remota recién actualizada.

### 1.3 Herramientas Python/Java versionadas del repo

El inventario original está en [`tools/README.md`](../tools/README.md). No asumas que cada script bajo `tools/` es un gate vigente: varios fueron creados para la etapa retirada de aldeas/asedios.

- `tools/nbtdump.py`, `tools/nbtedit.py` y `tools/finduuid.py`: utilidades forenses de NBT/UUID. `nbtedit.py` comprueba el round-trip exacto de bytes antes de guardar y crea `.bak`; aun así, cualquier escritura sobre un mundo requiere autorización específica y debe hacerse sobre una copia.
- `tools/lint_aldea.py` y `tools/audita_aldea.py`: diagnósticos de invariantes/guardados del antiguo sistema de aldeas del mod. No son el lint general ni un gate del RPG open-world.
- `tools/arnes/`, `tools/a2n/`, `tools/c4n/`, `tools/soak/`, `tools/nav/` y `tools/av/`: arneses y campañas históricas. Úsalos solo si un contrato vigente o una tarea reactivada expresamente los requiere; no implican que las mecánicas descritas sigan activas.
- `tools/poi/PoiPersistenceReport.java`: self-test actual de persistencia/lógica POI invocado por `poiPersistenceSelftest`.

Nunca corras herramientas forenses contra el mundo original del usuario para una prueba. Para entender un script concreto, lee su README/LEEME antes de ejecutarlo.

## 2. Secuencia obligatoria de comienzo

Antes de editar:
1. Lee `AGENTS.md`, [AI-START-HERE.md](AI-START-HERE.md), estado y pendientes.
2. Comprueba `git_status`, rama, HEAD, `git_fetch`, `git_compare` y `git_log`.
3. Identifica cualquier cambio tracked, staged y untracked. Los archivos locales del usuario se preservan aunque no estén en Git.
4. Lee los archivos fuente y los contratos de los dominios afectados. Para minions, el contrato es obligatorio.
5. Define una modificación limitada a la petición; no conviertas decisiones no aprobadas en tareas.

En este checkout hay archivos/directorios untracked de entorno (por ejemplo, `AppData/`, `Python/`, JARs, fuentes extraídas y texturas) que deben preservarse fuera de commits. La lista y el número pueden cambiar entre sesiones; vuelve a revisar `git status` y la raíz en cada sesión. Nunca los añadas con `git add .`.

## 3. Editar y ejecutar

- Para leer, usa `read_file`; para explorar, `list_directory`. No uses búsquedas web para adivinar contenido local.
- Para ediciones pequeñas y deterministas, `edit_file` con fragmento exacto. Si creas un documento nuevo, usa `write_file` solo para una ruta inexistente.
- Después de editar, vuelve a leer la sección para comprobar que quedó correcta.
- Para comandos cortos usa `execute_command`. Para builds/tests largos, `start_command`, guarda el `jobId` y consulta `get_command_status`. No lances el mismo job una segunda vez por haber perdido el hilo.
- Clasifica una ejecución interrumpida como CANCELLED/BLOCKED/NOT_RUN; no la cuentes como PASS.
- No uses `clean` preventivamente. No borres `build/`, `run/`, `logs/`, GameDirs o evidencia antigua en bloque.

## 4. Validación Gradle

Toolchain verificada:
- Minecraft 1.21.1.
- NeoForge 21.1.249.
- Java 21.
- Gradle Wrapper 8.8.
- ModDevGradle 2.0.146.
- Checkstyle 14.5.0.

Ejecuta siempre desde la raíz del proyecto y usa el Wrapper:

| Objetivo | Comando | Qué demuestra |
|---|---|---|
| Lint | `./gradlew lint` | Checkstyle estricto en `main` y `test`; no compila Minecraft |
| Build completo | `./gradlew build --warning-mode all` | Compilación, `check` y suites JavaExec enganchadas al build |
| Políticas puras | `./gradlew policyTest` | Ejecutables main-based sin lanzar mundo/servidor completo |
| Food Economy | `./gradlew foodTestSuite` | Política, NBT e integración Food |
| Guardado de aldea | `./gradlew villagePersistenceTest` | NBT/SavedData real con Bootstrap headless; no valida aldeas activas |
| Skills | `./gradlew skillCapabilityTest` | Árbol, catálogo, ejecutores y NBT de capability |
| POI harness | `./gradlew poiPersistenceSelftest` | lógica POI/tickets/JSON pura desde `tools/poi` |
| Contrato escenarios NAV | `./gradlew navScenarioContractTest` | Contrato declarado en el catálogo; **no es runtime** |
| Baseline A* | `./gradlew navBaselineTest` | Baseline sintético/determinista del planner; no reabre A2/C4 |
| Refugio/escudo | `./gradlew shelterCombatPolicyTest shelterPlacementPolicyTest` | Pruebas focalizadas de políticas |

En Windows usa `gradlew.bat` con las mismas tareas. Comprueba que JDK 21 es el seleccionado; en AegisDesk pasa explícitamente `javaVersion: "21"`, aunque los diagnósticos del contenedor anuncien Java 25 como runtime por defecto. No cambies toolchain, NeoForge ni Wrapper por conveniencia.

### Perfil Linux de AegisDesk: build en almacenamiento local

El checkout `/workspace` de AegisDesk está montado sobre un filesystem `9p` respaldado por Windows. NeoForm y Checkstyle generan miles de archivos intermedios; escribirlos en ese montaje ralentizaba la generación y llegó a dejar un `output.jar` truncado en `compiledWithNeoForge`. El mismo proyecto completó NeoForm al mover únicamente los directorios de salida a `tmpfs` local.

`build.gradle` detecta el Gradle user home `/tmp/aegisdesk-home/` y dirige automáticamente `layout.buildDirectory` a `/tmp/aegisdesk-build-output/devilrpg/gradle-build`. Los fuentes siguen en `/workspace`; el cambio solo afecta las salidas de Gradle dentro de AegisDesk. El perfil Windows no cumple esa condición y conserva su `build/` habitual.

Para AegisDesk usa el comando normal, sin `shelter-tests-isolated.init.gradle` ni exclusiones de `createMinecraftArtifacts`:

```text
gradle --no-daemon --console=plain --max-workers=4 build
```

Pasa `javaVersion: "21"` y `workingDirectory: "/workspace"` a AegisDesk. El JAR resultante y los reportes quedan bajo `/tmp/aegisdesk-build-output/devilrpg/gradle-build/` (por ejemplo `libs/devilrpg-1.0.0.jar` y `reports/checkstyle/`). No busques los artefactos de esa ejecución en `/workspace/build/`; no copies ni limpies automáticamente los outputs temporales. El init script `linux-tmp-build.init.gradle` de `build/visual-tests/` queda como herramienta puntual de diagnóstico, no como requisito del flujo habitual.

El runner visual de AegisDesk establece su propio Gradle user home bajo `/workspace/build/visual-tests/gradle-user-home`. El perfil Linux de `build.gradle` también debe reconocer esa ruta para dirigir las salidas a `/tmp/aegisdesk-build-output/devilrpg/gradle-build`; no basta con detectar únicamente `/tmp/aegisdesk-home/`.

ModDevGradle consume los argumentos de `runClient` desde `<buildDir>/moddev/clientRunVmArgs.txt` y los archivos asociados de classpath/program arguments/log4j. Mantén el provider `aegisDeskModdevDir` apuntando a `layout.buildDirectory.dir('moddev')`. Si prepara argumentos en otra carpeta, el task `runClient` puede terminar con exit 1 indicando que no puede abrir `moddev/clientRunVmArgs.txt`. Esta ruta fue corregida y ejercitada con un cliente real hasta `worldReady=true` el 30-dic-2026.

### 4.1 Particularidad del task `test`

Las clases bajo `src/test/java` son en gran medida programas con `main`, no tests JUnit que Gradle descubra automáticamente. `tasks.named('test')` permanece como agregador, pero su worker estándar está `enabled = false` para eliminar dos deprecaciones Gradle 9. Sus dependencias personalizadas sí se ejecutan: `policyTest`, `villagePersistenceTest`, `skillCapabilityTest`, `poiPersistenceSelftest`, `navScenarioContractTest` y `foodTestSuite`. Por ello puede aparecer `test SKIPPED` al mismo tiempo que todas esas suites han pasado. Inspecciona los pasos/logs concretos, no solo esa línea.

### 4.2 Checkstyle

`lint` depende únicamente de `checkstyleMain` y `checkstyleTest`; estos tienen `ignoreFailures=false`, `maxWarnings=0`, `maxErrors=0`. Los source sets auxiliares mantienen informes informativos y no amplían el contrato estricto. Los reportes están en `build/reports/checkstyle/`. Checkstyle es herramienta de desarrollo; no se empaqueta en el JAR del mod.

CI de referencia:
- Run #29: [GitHub Actions](https://github.com/chipoodle/DevilRpg/actions/runs/52045194115).
- SHA de código probado: `e9884b743143fa8633d6ab2f4c65107766c86065`.
- Resultado: SUCCESS, `BUILD SUCCESSFUL in 2m 27s`, sin las dos deprecaciones Gradle 9 del worker JUnit vacío ni avisos Node 20.
- Artefacto: `checkstyle-reports-29`.

### 4.3 Evitar validar runtime con clases antiguas

Después de modificar fuentes productivas, no basta con que exista un `.class` en el `buildDir` ni con que `runClient` arranque. Antes de una prueba runtime:

1. Asegura que no haya otro build o cliente usando en paralelo el mismo `buildDir`/classpath.
2. Si la validación solo requiere recompilar fuentes y los artefactos ensamblados de Minecraft/NeoForge ya existen y están verificados, se puede ejecutar en AegisDesk: `gradle --no-daemon -x createMinecraftArtifacts --rerun-tasks compileJava compileTestJava` (Java 21, `/workspace`). `-x createMinecraftArtifacts` **solo** es apropiado para esta recompilación de fuentes sobre artefactos existentes; no lo uses para declarar un build limpio o validar la regeneración de NeoForm. Si faltan artefactos, cambian versiones/transformaciones o se necesita aceptación de la preparación completa, ejecuta el flujo normal `build` sin excluir esa tarea.
3. Verifica que el `.class` relevante tenga timestamp posterior al `.java` fuente y que el job de compilación termine `SUCCEEDED`/exit 0.
4. Para `runClient`, inspecciona el `cmdline` del JVM del juego y confirma que `-cp`/`fml.modFolders` contienen el mismo output de clases que acabas de compilar (en el perfil AegisDesk: `/tmp/aegisdesk-build-output/devilrpg/gradle-build/classes/java/main`). Si la ruta no coincide, la sesión no valida el source actual.
5. Ejecuta los tests de política y revisa el efecto runtime por separado. Compilar no prueba comportamiento; un test de política pura no cubre integración Minecraft; una muestra runtime parcial no demuestra todas las rutas.

Caso de referencia: el 30-dic-2026 se forzó `compileJava compileTestJava` con `--rerun-tasks`, se comprobó el timestamp y el classpath del cliente `693e7d6c-4546-45c7-952d-ae61984b0183`, y solo entonces se aceptó parcialmente el caso de zombies ordinarios con `worldSiegeIndex=-1`. El informe exacto es `autonomous-village/AGGRESSIVE-ZOMBIE-TERRAIN-MUTATION-ACCEPTANCE-2026-12-30.md`.

## 5. Minecraft runtime: protocolo sin intervención humana

La regla completa está en [TESTING-UNATTENDED-RUNTIME.md](autonomous-village/TESTING-UNATTENDED-RUNTIME.md). Resumen obligatorio:

- Nunca usar el mundo original del usuario ni `run/saves`. Copia desechable en `build/<lab>/game/saves/<Level>`.
- El nombre de carpeta debe coincidir con `Data.LevelName` dentro de `level.dat`.
- Escribe `options.txt` con:
  `guiScale:2`, `fullscreen:false`, `pauseOnLostFocus:false`, `skipMultiplayerWarning:true`, `tutorialStep:none`, `onboardAccessibility:false`, `narrator:0`.
- Para pruebas de un solo cliente usa `--quickPlaySingleplayer <Level>`; no dejes el juego en el menú principal.
- Solo los escenarios que validan explícitamente conexiones TCP reales (`tcp-multiplayer-difficulty` y `distant-natural-ai`) usan `--quickPlayMultiplayer` contra un servidor dedicado loopback desechable, con dos GameDirs y displays propios.
- Se permite interfaz visible, pero se prohíbe SendKeys, clicks, teclado, ESC, foco de ventana o espera de intervención humana.
- El probe debe resolver DeathScreen/respawn, cerrar TitleScreen/onboarding y detener cliente/servidor con watchdog.
- Al final mata solo los árboles de procesos de esa prueba y comprueba que no queda ningún Java asociado al GameDir desechable ni al escenario (incluidos clientes `--quickPlayMultiplayer`).
- Un arranque incompleto o menú/onboarding sin mundo cargado es INVALID FIXTURE/BLOCKED, no PASS.

La captura de pantalla no reemplaza un probe ni una aserción. Cliente real es necesario para validar GUI/render/sonido/entrada del cliente; servidor dedicado no demuestra eso.

### 5.1 Escenarios runtime de servidor y cliente

Los probes que usan `runServer` también deben usar un GameDir desechable. Los escenarios server-side disponibles incluyen:

- `soulshieldvine-shelter-persist-seed`: ejecutar la habilidad/refugio y guardar mundo/BlockEntities antes de detener el servidor.
- `soulshieldvine-shelter-persist-verify`: reabrir el mismo GameDir en otra JVM y comprobar UUID/metadata, mesa, cama, luces y expiración.
- `multiplayer-difficulty`: fixture histórico con dos FakePlayers y dos zombies; evidencia server-side, no sesión TCP.
- `tcp-multiplayer-difficulty`: dos clientes Minecraft TCP independientes y simultáneos (`ServerPlayer` con conexiones Netty abiertas) más dos zombies; **PASS — `TCP_MULTIPLAYER_DIFFICULTY_RUNTIME PASS checks=10`** en el mundo desechable `server-clean`, puerto loopback `25566`. `TcpClientB` y luego `TcpClientA` entraron; el servidor confirmó dos conexiones abiertas mientras verificó posiciones/anclas distintas y escalado desde spawn compartido. Reporte: `build/tcp-multiplayer/reports-clean/tcp-multiplayer-difficulty-report.txt`; log: `build/tcp-multiplayer/server-clean/logs/latest.log`. El método productivo one-shot de atributos se invoca para el snapshot; no acredita ticking natural de IA/chunks lejanos (`aiStep=0`).
- `shelter-bed-sleep` (runClient con `-Dskills.scenario=shelter-bed-sleep`): cliente integrado, `ServerPlayer` real, espera noche vanilla e interacción real de cama; `SHELTER_BED_SLEEP_CLIENT_RUNTIME PASS checks=8`.
- `shelter-werewolf-interaction` (runClient con `-Ddevilrpg.shelterInteractionProbe=true` y, opcionalmente, `-Ddevilrpg.shelterInteractionProbe.root=<ruta-absoluta>`): `ShelterInteractionRuntimeProbe` dentro de `src/main`; crea el refugio mediante la skill productiva, activa la transformación en un `ServerPlayer` real y publica `PlayerInteractEvent.RightClickBlock` en el bus de NeoForge. Comprueba mano vacía permitida en mesa/cama, apertura del `ShelterCraftingMenu`, sueño vanilla, bloque común bloqueado y mesa bloqueada cuando la mano está ocupada. **PASS runtime: `SHELTER_INTERACTION_CLIENT_RUNTIME PASS checks=18`**. Reporte: `build/visual-tests/reports/shelter-werewolf-interaction-20261230/shelter-interaction-report.txt`.
- `dome-dimension-sync` (runClient con `-Ddevilrpg.domeDimensionSyncProbe=true` y, opcionalmente, `-Ddevilrpg.domeDimensionSyncProbe.root=<ruta-absoluta>`): `DomeOfVinesDimensionSyncServerProbe` y `DomeOfVinesDimensionSyncClientProbe` castéan el domo productivo, esperan el acuse inicial del timestamp en Overworld, trasladan el `ServerPlayer` de forma real a Nether y verifican `PlayerChangedDimensionEvent`, cooldown activo y timestamp idéntico/futuro en el `LocalPlayer`. **PASS runtime: `DOME_DIMENSION_SYNC_CLIENT PASS` (ticks=88)**. Reportes en `build/visual-tests/reports/dome-vines-dimension-sync-20261230/`.
- `distant-natural-ai`: `DistantNaturalAiHarness` espera dos `ServerPlayer` conectados por TCP, los coloca en dos regiones a más de 3,000 bloques del spawn compartido y espera chunks entity-ticking por los jugadores. Crea un Zombie y un Vex junto a cada jugador y mide 120 ticks reales de servidor; no llama `aiStep()` manualmente ni usa `setChunkForced`/tickets forzados. Evidencia aprobada: `DISTANT_NATURAL_AI_RUNTIME PASS checks=22`, con 120 `aiStep` ticks por Zombie y 120 decrementos de cooldown por Vex, objetivos, supervivencia durante la ventana y escalado de perfil verificados. Reporte: `build/distant-natural-ai-run-2/reports/distant-natural-ai-report.txt`.

Ejemplo de argumentos Gradle (cada token va como argumento separado en AegisDesk):

```text
--init-script build/soulshieldvine-jna-fix.init.gradle
runServer
-PskillHarness=true
-PskillScenario=multiplayer-difficulty
-PskillGameDirectory=/workspace/build/<game-dir-desechable>
-PskillHarnessOutput=/workspace/build/<salida>
--console=plain
```

Para repetir la aceptación TCP, deja terminar cualquier otro build Gradle antes de usar `runServer`, porque `compileJava` y `runServer` comparten `/workspace/build/classes` y no deben competir. Ejecuta primero el servidor dedicado con `-PskillScenario=tcp-multiplayer-difficulty`, `-PskillGameDirectory=<GameDir limpio>` y `-PskillHarnessOutput=<salida>`; usa un job timeout suficientemente largo para cubrir el calentamiento de los clientes. Confirma `Done` y el puerto loopback abierto antes de iniciar dos clientes independientes, cada uno con GameDir/display propio y `--quickPlayMultiplayer 127.0.0.1:<puerto>`. La aceptación del 27-dic usó el puerto `25566`, un mundo nuevo y el orden `TcpClientB` → `TcpClientA`; ambos entraron y el servidor confirmó las dos conexiones durante las diez aserciones. Los intentos anteriores del puerto `25565` sí fallaron, pero fueron supersedidos por la aceptación final. Exige el archivo `tcp-multiplayer-difficulty-report.txt` con `TCP_MULTIPLAYER_DIFFICULTY_RUNTIME PASS` y dos jugadores conectados; no uses un menú ni un único login como PASS. Para sueño de cama, usa `runClient -PskillHarness=true` con JVM args `-Dskills.scenario=shelter-bed-sleep` y `-Dskills.out=<salida>`; el mundo debe ser una copia desechable. Nunca reutilices el GameDir ni el mundo del jugador.

En algunos contenedores `/tmp` tiene montaje `noexec`, y JNA no puede extraer/cargar su biblioteca nativa. En ese entorno se puede configurar `-Djna.tmpdir` hacia `build/jna-tmp` mediante un init script de Gradle. El helper actual está en `build/soulshieldvine-jna-fix.init.gradle`, dentro del directorio ignorado `build/`; no asumir que existe en otro workspace ni añadirlo al repositorio sin convertirlo primero en una herramienta reproducible y revisada. Revisa el límite de evidencia de cada harness: una prueba con FakePlayer no es una prueba TCP; `tcp-multiplayer-difficulty` valida el snapshot one-shot, mientras que `distant-natural-ai` valida el ticking natural de las entidades con jugadores reales en sus chunks. El sueño se prueba con un `ServerPlayer` conectado y noche vanilla; el rechazo histórico del FakePlayer con `isDay=true` fue supersedido. Los clientes TCP de estos escenarios se lanzan sin intervención humana en procesos separados y se cierran con el fin del harness.

### 5.2 Cliente visual `runClient` en AegisDesk

- Usa `mcp__AegisDesk__start_minecraft_visual_test` desde el workspace del proyecto y proporciona un `worldTemplate` desechable bajo el work-root gráfico. Nunca apunta a `run/saves`, ni a la carpeta de mundos del usuario. El nombre `worldName` debe coincidir con `Data.LevelName` del `level.dat`.
- Consulta `get_minecraft_visual_test_status` hasta que `worldReady=true`, `integratedServerStarted=true` y `playerJoinedGame=true`. Que el proceso Gradle/cliente esté vivo o que `LWJGL` haya arrancado no significa que el mundo ya esté cargado.
- Para capturas por múltiples ángulos, usa un datapack de laboratorio con cámaras espectador en coordenadas conocidas. Emite el marcador READY después de un margen de ticks tras el teleport (100 ticks funcionó en el test del 30-dic-2026) para permitir carga de chunks y render. Espera el marcador correspondiente antes de llamar `capture_minecraft_visual_test`; no deduzcas la posición por tiempo transcurrido.
- Revisa visualmente cada PNG. Una cámara dentro de hojas, terreno o bloques produce una captura válida como archivo, pero no evidencia válida de la fachada/interior. Clasifica esos encuadres como NOT_ACCEPTED y corrige la cámara sobre una copia nueva o mediante cambios de fixture exclusivamente desechables.
- Un datapack que ponga `doMobSpawning=false` puede no detener el spawner propio del mod ni la actividad de asedio. Filtra/desactiva esos sistemas solo en una fixture de laboratorio apropiada, y registra la actividad residual si continúa; no presentes la escena como estática si hay entidades/sistemas activos.
- Conserva el resultado, log, GameDir y capturas del test. Detén la sesión con `stop_minecraft_visual_test` al terminar; esa acción detiene únicamente el árbol de procesos registrado y preserva evidencia. Un exit 143 tras una detención explícita no es por sí mismo un fallo del mod.

## 6. Política de Git

Rama única: `feature/autonomous-village`. No crear ramas ni worktrees nuevos.

Antes de commit:
```text
git status
git fetch origin
git compare feature/autonomous-village
git diff
```
En AegisDesk usa las funciones equivalentes descubiertas, no asumas que hay una terminal Git directa.

Secuencia segura:
1. Asegura que branch/HEAD/worktree están comprendidos. Detente si hay cambios ajenos o divergencia no conciliada.
2. Edita y ejecuta las validaciones necesarias.
3. Stagea rutas exactas con `git_add`; nunca `.` salvo que se autorizara todo el repo.
4. Inspecciona `git_diff(staged=true)` y `git_status`.
5. Crea commit con autor `Chipoodle`, correo `ccsh23@gmail.com`.
6. Push sin force.
7. Haz fetch, compare, status y stash-list; confirma 0/0 divergencia, sin cambios tracked pendientes y sin stashes temporales abandonados.

Si origin cambia entre lectura y push, conserva ambos lados. Para rebase requerido, usa la operación Git segura, protege solo archivos propios si es imprescindible y verifica su restauración. No uses force-push.

No uses `git reset --hard`, `git clean -fd`, `git push --force` ni `gradlew clean` de rutina. No elimines mundos, GameDirs o logs.

## 7. Publicación y handoff

Después de un bloque significativo:
- actualiza `ESTADO-ACTUAL.md`, `PENDIENTE.md`, `CONTINUAR.md` y el contrato técnico correspondiente;
- actualiza este índice si cambió el flujo de herramientas;
- guarda informes pequeños/versionables con SHA, comandos, entornos, resultados y referencias a artefactos locales/remotos;
- preserva reportes históricos; agrega addendum o marca superseded sin falsear resultados;
- stagea solo las rutas de la tarea, revisa el diff, commit y push si la tarea lo contempla;
- deja la siguiente acción clara y sin depender del chat.

Las herramientas disponibles no autorizan a inventar un resultado, prometer trabajo en segundo plano ni declarar runtime PASS sin evidencia.
