# 2026-12-05 — Reconciliación del reset de rescate durante combate

## Contexto

- Repositorio: `/workspace`
- Rama: `test/guard-water-rescue-runtime`
- HEAD de referencia de los escenarios: `71a5a4cf`
- Escenarios: `guard-water-combat-resume-20261205p` y `guard-water-combat-resume-20261205u`

## Evidencia de P: el FAIL fue un falso positivo del observador

El escenario P completó el combate y la reanudación del rescate. Sus métricas registraron:

- El guardia adquirió al enemigo y redujo la distancia de 7.46 a 1.35 bloques.
- No hubo nuevos intentos de escape mientras el enemigo estaba vivo.
- El episodio se reanudó después del combate en gameTime 249, con intento 1/4 y siguiente intento programado en 449.
- Todos los checks de comportamiento de combate/reanudación pasaron; falló únicamente `episode_not_reset_before_dry_support`.

La inspección cruzada de `tick-trace-events.jsonl` y `game/logs/latest.log` mostró que el observador calculaba el soporte seco después de detectar el cambio de `tracking`, cuando la entidad ya podía haberse movido de nuevo dentro del agua en el mismo tick.

La telemetría emitida por los dos puntos de reinicio de producción registró ambos resets con `inWater=false`, `onGround=true` y `drySupport=true` (gameTime 105 y 165). Por tanto, el FAIL de P no demuestra un reset prematuro de producción.

## Corrección del oráculo de prueba

El controlador ya conserva `lastResetOnDrySupport` como evidencia del instante exacto del reset. Se modificó el init script aislado del escenario U para que el probe lea ese dato, en lugar de inferir el estado de soporte a partir de la posición posterior del guardia.

También se añadió el getter package-private `wasLastResetOnDrySupport()` y aserciones unitarias para:
- reset explícito mediante `cancel()`;
- reset natural después de confirmar suelo seco;
- ausencia de evidencia de reset seco mientras el episodio sigue activo tras reingresar al agua.

## Estado de U

Se generó correctamente el probe U. La inspección posterior de ambos logs precisó la causa: el escaneo de `@EventBusSubscriber` sí terminó (incluido `VillagerSwingAnimSubscriber`); el arranque se interrumpió después por `java.lang.UnsatisfiedLinkError` al cargar JNA desde `/tmp/aegisdesk-home/.cache/JNA/temp`, con el mensaje `failed to map segment from shared object`. OSHI no pudo inicializar `LinuxOperatingSystem` y Minecraft registró `NoClassDefFoundError` al construir el informe del sistema. No hubo `Done` ni summary del probe. La carpeta del mundo solo contiene `session.lock`.

Por tanto, U queda **BLOCKED / SIN VEREDICTO**, no FAIL funcional. La causa inmediata fue la extracción/carga de la biblioteca nativa JNA desde un directorio temporal no ejecutable; no fue un bloqueo del subscriber ni un defecto de la lógica de rescate.

Se ejecutó un reintento aislado V con `jna.tmpdir` apuntando a `build/water-escape-lab/guard-water-combat-resume-20261205v/native-tmp`. La primera ejecución de V superó el error JNA, pero se interrumpió antes del cierre mientras se calentaba el arranque. Se repitió una sola vez con el mismo GameDir de laboratorio y el proceso completó correctamente: NeoForge arrancó, el mundo temporal se generó, el servidor ejecutó el escenario COMBAT y cerró normalmente con código 0.

**Resultado V: PASS**, 400 ticks, 9/9 checks. `episodeResets=0`, `prematureEpisodeReset=false`, `attemptsLostToResets=0`. El guardia adquirió al enemigo, lo persiguió (distancia inicial 5.07; mínima 0.65), mantuvo el episodio de agua durante el combate sin gastar otro intento, perdió al enemigo en gameTime 394 y reanudó el rescate en gameTime 400 con intento 2/4, nueva orilla `-9,-61,7` y `WALK_TARGET` activo. Checks PASS: takeover y fin del combate; episodio y presupuesto preservados; rescate reanudado; Goal activo; sin intentos de agua durante combate; navegación de combate observada; acercamiento al objetivo; sin reset antes del soporte seco.

El ajuste `jna.tmpdir` resolvió el bloqueo de carga nativa JNA. Permanece una advertencia de Netty al no poder ejecutar su transporte epoll nativo desde `/tmp`; Minecraft hizo fallback a su canal predeterminado y el escenario terminó PASS. Los GameDirs U y V son exclusivos del laboratorio; no se modificó ningún mundo del usuario.

## Validación

- La suite completa anterior a estas últimas aserciones había terminado con `BUILD SUCCESSFUL`.
- La validación focalizada posterior a los cambios terminó con **`BUILD SUCCESSFUL`** (`gradle policyTest`, Java 21, 5m 11s).
- `WATER_ESCAPE_CONTROLLER_TEST: OK (145 assertions)`; las tres aserciones nuevas y el getter de evidencia exacta quedaron compilados y ejecutados correctamente.
- `GUARD_WATER_ESCAPE_POLICY_TEST: OK (10 assertions)` y el resto de `policyTest` también pasó.
- Runtime COMBAT V: **PASS**, 400 ticks, 9/9 checks, cierre normal del servidor y código de salida 0.
- El oráculo exacto confirmó `prematureEpisodeReset=false`; el combate no consumió intentos de rescate y el rescate reanudó al terminar.
- No se modificó la lógica de navegación ni la política de combate a raíz del falso positivo.

## Cierre y alcance

- La causa ambiental de U quedó aislada y corregida en el laboratorio con `jna.tmpdir` fuera de `/tmp`.
- El escenario V confirmó el comportamiento central de combate y reanudación con el oráculo corregido.
- No se amplió el cambio a `VillagerGuardGoal`, navegación, prioridades ni combate: la evidencia no mostró un defecto productivo que justificara ese riesgo.
- La validación cubre el ciclo COMBAT del rescate; no sustituye una regresión integral de patrulla, descanso, asignaciones, equipamiento ni una sesión en el cliente real.
- El escenario queda cerrado para esta incidencia. La siguiente fase, si se aborda, debe ser una regresión acotada de las mecánicas normales del guardia, no más iteraciones sobre este mismo oracle.
