# Plan aprobado — refugio, mesa de crafteo y escudo de hombre lobo

**Fecha de aprobación:** 24-dic-2026  
**Estado:** APROBADO PARA IMPLEMENTACIÓN; todavía no implementado ni validado.  
**Rama base de trabajo:** `feature/autonomous-village` (conservar el commit local existente y los cambios ajenos).  
**Alcance:** únicamente las correcciones descritas en este documento.

Este documento registra el acuerdo explícito del usuario para continuar la implementación. No es evidencia de que los cambios estén hechos.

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
2. Crear una rama temática desde el estado de trabajo que contiene los cambios actuales de `feature/autonomous-village`, preservando el commit local existente. No intentar crearla desde un default branch distinto ni descartar commits.
3. Revisar la capability/persistencia de jugador existente para almacenar el timestamp de expiración del cooldown del refugio sin añadir un sistema global nuevo.
4. Implementar el cooldown persistente del refugio y la validación previa al consumo/colocación.
5. Corregir el menú de la mesa temporal reutilizando `CraftingMenu` y `CraftingScreen` vanilla.
6. Ajustar solo duración y cooldown de `SkillWerewolfBlocking`, preservando Rage y las reglas restantes.
7. Añadir o ajustar pruebas focalizadas de estas correcciones; no crear ni ejecutar pruebas de Ice Spear.
8. Actualizar documentación con resultados reales y distinguir PASS, FAIL, NOT_RUN y BLOCKED.
9. No hacer commit ni push como parte de este plan salvo autorización específica posterior. No publicar cambios sin verificar el diff y el estado de la rama.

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
- HEAD local observado: `073ab456`; la rama estaba un commit por delante de `origin/feature/autonomous-village`.
- Árbol rastreado limpio en esa observación. Había archivos/directorios locales sin seguimiento de entorno y recursos de diagnóstico; deben preservarse y no incluirse en cambios de esta tarea.
- El commit local de renderizado de Glow Vine no debe perderse ni publicarse incidentalmente.
- La propuesta histórica del refugio documenta la implementación anterior; este plan añade las decisiones aprobadas ahora sobre cooldown persistente y corrección del menú. Si hubiera contradicción, para estos puntos prevalece este plan aprobado.
