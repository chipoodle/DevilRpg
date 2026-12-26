# Plan aprobado — refugio, mesa de crafteo y escudo de hombre lobo

**Fecha de aprobación:** 24-dic-2026  
**Estado:** IMPLEMENTACIÓN INCORPORADA; compilación y pruebas focalizadas PASS. El 26-dic-2026, una prueba unattended real confirmó apertura server-side de `ShelterCraftingMenu` y pantalla cliente `CraftingScreen` estable durante 40 ticks (46 slots). Recetas, resultado, shift-click y cierre manual/vanilla aún no se probaron explícitamente. Los cambios de esta validación y su documentación están pendientes de commit/publicación.  
**Rama base de trabajo:** `feature/autonomous-village` (conservar el commit local existente y los cambios ajenos).  
**Alcance:** únicamente las correcciones descritas en este documento.

Este documento registra el acuerdo explícito y los criterios de aceptación. El estado de implementación y la evidencia ejecutada se actualizan en la sección 7.

## 1. Refugio temporal de SoulShieldVine

### Regla de invocación y cooldown
- Un jugador puede tener como máximo un refugio de esta habilidad en su ciclo de invocación.
- El cooldown es fijo: **12,000 ticks (10 minutos a 20 TPS)**, contado desde la invocación aceptada.
- El cooldown no se reduce ni se cancela si el refugio se destruye antes de tiempo.
- Cambiar de dimensión, desconectarse o reiniciar/cerrar el servidor no reinicia ni elimina el cooldown.
- Al terminar los 12,000 ticks, el jugador puede invocar de nuevo; no se exige que el refugio anterior siga existiendo ni se mantiene un registro global de refugios activos.
- Persistir la expiración del cooldown por UUID del jugador usando la persistencia/capability de jugador ya existente. La solución debe sobrevivir desconexiones y reinicios. Preferir guardar un instante de expiración persistente y validarlo server-side.
- No introducir `ShelterSavedData`, un registro global de refugios ni una infraestructura paralela de seguimiento. El cooldown pertenece al jugador, no al bloque refugio.
- Comprobar el cooldown antes de consumir recursos o crear bloques. Una invocación rechazada no consume maná/semilla ni modifica el mundo.
- La expiración del cooldown no debe depender de que el refugio siga presente. La destrucción de sus bloques tampoco debe modificar el timestamp.

### Mesa de crafteo
- El bloque seguirá siendo una mesa temporal propia derivada de `CraftingTableBlock`.
- Debe abrir **la interfaz vanilla de crafteo**, con las recetas, inventario, resultado y comportamiento vanilla. No crear una GUI personalizada ni una estación de crafteo alternativa.
- Corregir la validación del menú: el `CraftingMenu` vanilla comprueba el bloque vanilla exacto y por eso puede cerrar inmediatamente al usar una subclase propia. Implementar el tipo de menú mínimo necesario, derivado de `CraftingMenu`, que reutilice el contenido vanilla y sobrescriba `stillValid` para aceptar el bloque temporal del refugio.
- Registrar el tipo de menú y asociarlo en cliente con la pantalla vanilla `CraftingScreen`. La pantalla visual debe seguir siendo la de Minecraft vanilla.
- Conservar la expiración temporal y las reglas existentes de propiedad del bloque.

## 2. Escudo de absorción de hombre lobo

Cambiar únicamente la habilidad de bloqueo/escudo de hombre lobo (`SkillWerewolfBlocking` y los elementos estrictamente necesarios para ella):

- Duración del escudo: **8 segundos más los puntos/nivel de habilidad**, expresado en ticks como **160 + puntos de habilidad** (20 TPS; un tick adicional por punto, según el acuerdo aprobado).
- Cooldown: **40 ticks (2 segundos)**.
- El cooldown comienza al activar el escudo, no cuando termina la absorción.
- Cuando hayan transcurrido los 40 ticks, el jugador puede volver a activar/restablecer el escudo si dispone de Rage suficiente, aunque el escudo anterior todavía esté activo.
- Mantener sin cambios el coste/consumo de Rage, las condiciones de activación y las demás reglas actuales, salvo lo estrictamente necesario para aplicar duración y cooldown.
- No cambiar el sistema general de cooldowns ni la agrupación intencional por familia/icono.

## 3. Límites explícitos de alcance

- **No tocar Ice Spear**: está probada manualmente por el usuario y se considera funcional.
- No agregar pruebas ni realizar auditorías de Ice Spear.
- No auditar ni modificar otras habilidades.
- No modificar `SkillsIconHudOverlay`, ni refactorizar el administrador general de cooldowns.
- Mantener los cooldowns compartidos por familia/icono tal como están; ese comportamiento es intencional.
- No modificar el generador de spawn, enemigos, IA, guardias, plantas ni sistemas retirados.
- No introducir aldeas, guaridas, asedios, oleadas ni mecánicas de construcción permanente.
- No alterar mundos personales. Usar únicamente GameDirs desechables para pruebas runtime.

## 4. Secuencia de implementación autorizada

1. Revisar el estado Git y la documentación/código reales antes de editar. Mantener el commit local no publicado existente y todos los archivos no relacionados; no hacer reset, limpieza destructiva ni stash.
2. Trabajar directamente en `feature/autonomous-village`, conforme a la regla permanente de `/workspace/AGENTS.md`. No crear ramas ni worktrees nuevos; preservar todos los commits y archivos ajenos.
3. Revisar la capability/persistencia de jugador existente para almacenar el timestamp de expiración del cooldown del refugio sin añadir un sistema global nuevo.
4. Implementar el cooldown persistente del refugio y la validación previa al consumo/colocación.
5. Corregir el menú de la mesa temporal reutilizando `CraftingMenu` y `CraftingScreen` vanilla.
6. Ajustar solo duración y cooldown de `SkillWerewolfBlocking`, preservando Rage y las reglas restantes.
7. Añadir o ajustar pruebas focalizadas de estas correcciones; no crear ni ejecutar pruebas de Ice Spear.
8. Actualizar documentación con resultados reales y distinguir PASS, FAIL, NOT_RUN y BLOCKED.
9. La autorización operativa permanente del usuario y `/workspace/AGENTS.md` permiten commit y push sin pedir aprobación repetida. Publicar únicamente después de validar, revisar el diff, stagear rutas exactas y confirmar estado/sincronización; nunca hacer force-push.

## 5. Criterios de aceptación

### Refugio
- Primer uso válido crea el refugio y establece el vencimiento a 12,000 ticks.
- Segundo intento durante cooldown se rechaza sin consumir recursos ni alterar el mundo.
- Romper el refugio no elimina el cooldown.
- El cooldown permanece después de cambio de dimensión, desconexión y reinicio del servidor.
- Al vencer el cooldown se permite una nueva invocación, sin consultar un registro global de refugios.
- El cooldown se conserva para el UUID correcto y no se comparte entre jugadores.

### Mesa
- La mesa temporal abre la pantalla vanilla de crafteo y no se cierra inmediatamente.
- La cuadrícula, recetas, resultado, shift-click y cierre funcionan como en la mesa vanilla.
- La mesa sigue expirando conforme al ciclo de vida del refugio.

### Escudo
- La duración aplicada corresponde a 160 ticks + puntos de habilidad.
- El cooldown de 40 ticks se inicia al activar.
- Tras 40 ticks puede reactivarse con Rage suficiente incluso si aún queda absorción.
- El coste y las condiciones actuales de Rage permanecen iguales.

### Regresión y límites
- Compilación y pruebas focalizadas pasan.
- No hay cambios en Ice Spear, HUD general, administrador general de cooldowns ni otras habilidades.
- Las pruebas de servidor no se presentan como prueba de interacción gráfica. La apertura real de la pantalla debe validarse con cliente si el arnés no puede verificarla.

## 6. Estado inicial conocido (24-dic-2026)

- Rama observada: `feature/autonomous-village`.
- HEAD al iniciar: `f2ddc5a8`, idéntico a `origin/feature/autonomous-village`.
- Había archivos/directorios locales sin seguimiento de entorno y recursos de diagnóstico; se preservaron y no se incluyeron en los cambios.
- El commit de renderizado de Glow Vine `073ab456` se conservó intacto en el historial.
- La propuesta histórica del refugio documenta la implementación anterior; este plan añade las decisiones aprobadas ahora sobre cooldown persistente y corrección del menú. Si hubiera contradicción, para estos puntos prevalece este plan aprobado.

## 7. Implementación y validación (24-dic-2026)

### Cambios incorporados
- **Cooldown SoulShieldVine:** expiración absoluta en milisegundos guardada en `PlayerAuxiliaryCapability`; se serializa en NBT y se restaura desde el attachment del jugador. El gate se evalúa antes del consumo de recursos; al aceptar la invocación, el timestamp se establece antes de crear el domo. No se añadió almacenamiento global.
- **Mesa temporal:** `ShelterCraftingMenu` deriva de `CraftingMenu`, reporta su propio `MenuType`, conserva `CraftingScreen` vanilla y valida `SHELTER_CRAFTING_TABLE_BLOCK` mediante `ContainerLevelAccess`. `ShelterCraftingTableBlock` abre ese menú.
- **Escudo hombre lobo:** `WerewolfBlockingPolicy` define 160 ticks base + puntos y cooldown de 40 ticks. No se modificó el coste de Rage ni el administrador general de cooldowns.

### Evidencia ejecutada
- **PASS — repetición aislada `compileJava` + pruebas focalizadas (24-dic-2026 local / 25-dic UTC):** Gradle Wrapper 8.8 / Java 21, con init script que redirigió `buildDir` a `build/visual-tests/isolated-build/root` para no tocar el output normal de IntelliJ. `createMinecraftArtifacts` completó usando el caché NeoForm; `compileJava`, `compileTestJava`, `shelterCombatPolicyTest` (10 checks) y `shelterPlacementPolicyTest` (17 checks) terminaron correctamente. Resultado: `BUILD SUCCESSFUL` (3m 50s).
- **PASS — `shelterCombatPolicyTest`:** 10 comprobaciones; duración y vencimiento, expiración exacta, serialización/restauración NBT del cooldown, duración del escudo y posibilidad de reactivación antes de que expire la absorción.
- **PASS — `shelterPlacementPolicyTest`:** 17 comprobaciones de la política existente del refugio; geometría, interior/caparazón y duración sin regresiones.
- **PASS — arranque gráfico y entrada al mundo (AegisDesk, 24-dic-2026 local / 25-dic UTC):** se habilitó Xvfb `:90` a 1280×720 con Mesa llvmpipe (OpenGL 4.6); Minecraft 1.21.1 / NeoForge 21.1.249 arrancó con Java 21 y LWJGL 3.3.3+5. La sesión `ad1443c1-e80e-4dff-93fe-9f19d2e8aae7` confirmó `worldReady=true`, `integratedServerStarted=true` y `playerJoinedGame=true` en el mundo desechable `VisualWorld`. El servidor integrado ejecutó ticks y emitió logs de DevilRPG (CustomSpawner y persistencia periódica de minions). Captura de evidencia: `build/visual-tests/captures/ad1443c1-e80e-4dff-93fe-9f19d2e8aae7/world-ready-20261225-015733-560-76b07108.png` (1280×720, 165784 bytes, SHA-256 `3003f7ebcbe4ff1ae4d70b513bb33c7be2310e3f408b7abc91b3a3e921c808c5`). El proceso se detuvo de forma controlada después de capturar evidencia (exitCode 143 por terminación solicitada; no es un crash).
- **PASS — apertura real del menú en cliente unattended (26-dic-2026):** el probe server-side colocó la mesa temporal junto al jugador y llamó al método compartido `ShelterCraftingTableBlock.openCraftingMenu`, que es el mismo camino invocado por `useWithoutItem`. El servidor confirmó `serverMenuValid=true` y `ShelterCraftingMenu`. El cliente real recibió `ShelterCraftingMenu` + `CraftingScreen` y los mantuvo estables durante 40 ticks; `vanillaSlots=46`. Archivos de evidencia: `build/visual-tests/shelter-menu-probe/server-result.txt` y `client-result.txt`. La sesión `1a7137f3-bdec-4b53-a53a-a26bbde790d8` terminó con `BUILD SUCCESSFUL`, `worldReady=true`, servidor integrado y jugador dentro del mundo; cierre normal, `exitCode=0`. No hubo entrada sintética ni captura visual.
- **NOT_RUN — matriz completa de crafteo:** no se probaron explícitamente recetas concretas, resultado de crafteo, shift-click ni cierre manual/vanilla. El PASS anterior valida la apertura y estabilidad del menú, no todos los criterios de interacción. El segundo intento de ejecución se abortó antes de `worldReady` y no se contabiliza como resultado de producto.
- **NOT_AVAILABLE — `lint --strict`:** el proyecto no define una tarea Gradle `lint`; la invocación terminó con `Task 'lint' not found`. No se declara PASS.
- Las primeras ejecuciones completas de Gradle se interrumpieron durante `createMinecraftArtifacts`/Vineflower. No se contabilizaron como PASS; la compilación posterior con artefactos cacheados sí terminó correctamente.

### Pendiente de cierre
- La apertura y estabilidad inicial de la mesa quedaron validadas en cliente real unattended. Para cerrar toda la matriz de aceptación falta verificar recetas, resultado, shift-click y cierre del menú; no hay evidencia de fallo en esos puntos, simplemente no se ejecutaron.
- La compilación y las dos pruebas focalizadas se repitieron en salida aislada y pasaron. La prueba de menú del 26-dic-2026 también pasó en servidor y cliente; esta actualización documental y los probes quedan pendientes de commit/publicación.
