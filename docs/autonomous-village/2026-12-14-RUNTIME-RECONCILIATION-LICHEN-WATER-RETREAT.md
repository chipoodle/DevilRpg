# Reconciliación runtime — Soul Lichen, retorno de guardia y telemetría de retirada (14-dic-2026)

**Fecha:** 14-dic-2026
**Base canónica:** `feature/autonomous-village` @ `45de6733`
**Entorno:** Windows, JDK 21 (`C:\jdk-21`), Gradle Wrapper 8.8, Minecraft 1.21.1 / NeoForge 21.1.249, servidor dedicado headless (`runServer --nogui`), sin cliente.
**Veredicto:** **PASS** en los tres frentes re‑verificados. No se modificó código de producción.

## 1. Soul Lichen — prepare + reload en dos JVM

Se re‑ejecutó el arnés de servidor dedicado `SoulLichenPersistenceHarness` sobre el árbol actual en un
GameDir nuevo `build/a2n/soul-lichen-lifecycle-20261214-01/game` (mundo normal, `eula=true`,
`server-port=0`).

Comandos (dos JVM secuenciales, `skillHarness` + salida aislada):

```text
gradlew.bat runServer -PskillHarness=true -PisolatedSkillHarness=true \
  -PskillScenario=soul-lichen-prepare -PskillHarnessOutput=<runDir> -PskillGameDirectory=<runDir>/game --console=plain
gradlew.bat runServer -PskillHarness=true -PisolatedSkillHarness=true \
  -PskillScenario=soul-lichen-reload  -PskillHarnessOutput=<runDir> -PskillGameDirectory=<runDir>/game --console=plain
```

Resultados:

- `soul-lichen-prepare.txt`: **`SOUL_LICHEN_SOUL_LICHEN_PREPARE PASS checks=14`** (17:35:44; `BUILD SUCCESSFUL in 53s`, exit 0).
- `soul-lichen-reload.txt`: **`SOUL_LICHEN_SOUL_LICHEN_RELOAD PASS checks=15`** (17:36:16; segunda JVM; `BUILD SUCCESSFUL in 30s`, exit 0).
- El reload comprobó: dos dueños independientes conservados, `OwnerUUID` de NBT legado ausente tratado como
  sin dueño, dueños offline sin daño, `SKILL_LEVEL` conservado en blockstate, crecimiento que sigue
  propagando tras recargar, bloques nuevos que heredan el dueño A, y ningún bloque destruido por dueño
  ausente; el registro de posiciones quedó en `positions.txt`.
- Cierre limpio: `All chunks are saved`, exit 0, sin excepciones; los dos procesos `java` del run terminaron.
- La ejecución histórica del 12-dic (`soul-lichen-lifecycle-20261212-08`) ya había sido PASS 14/14 y
  15/15; esta corrida del 14-dic la re‑verifica sobre el árbol actual.

Evidencia: `build/a2n/soul-lichen-lifecycle-20261214-01/` (`soul-lichen-prepare.txt`,
`soul-lichen-reload.txt`, `positions.txt`, `prepare-gradle.log`, `reload-gradle.log`, `game/`).
Informe original: `docs/autonomous-village/2026-12-12-SOUL-LICHEN-PERSISTENCE.md`.

## 2. Rescate acuático de guardias — retorno integrado fresco

Se re‑ejecutó el escenario `REST_PRIORITY` con el probe versionado del laboratorio
(`WaterEscapePriorityCampaignProbe` reconstruido desde `guard-water-return-resume-20261206l`) en un
GameDir aislado nuevo y con `n5.head=feature/autonomous-village@45de6733`.

Comando:

```text
gradlew.bat -I build\water-escape-lab\guard-water-return-integrated-20261214b-init.gradle runServer --console=plain
```

Resultado canónico (`guard-water-return-integrated-20261214b`):

- `summary.json`: `verdict=PASS`, `ticks=482`, `episodeResets=1`, `prematureEpisodeReset=false`,
  `phase=WAIT_RETURN_RESUME`.
- Motivo: `guard completed return after water rescue; distanceAtDry=68.15081201134234
  bestDistance=2.796272633248592 returnMovement=true walkTargetObserved=true`.
- **21/21 checks PASS**, incluidos: guardia salió físicamente del agua, quedó sobre soporte seco, el Goal
  siguió registrado, el episodio no se reinició en el aire, se conservó la asignación de retorno hasta
  llegar, se reanudó el destino y `WALK_TARGET` de la calle, hubo progreso físico hacia la calle, el
  episodio se cerró en soporte seco y el marcador se limpió solo tras reintegrarse.
- `BUILD SUCCESSFUL in 1m 10s`, exit 0; `Stopping server` y dimensiones guardadas; 0 procesos `java` del run.

La corrida auxiliar `guard-water-return-integrated-20261214a` también fue PASS (526 ticks, 21 checks),
pero su `summary.json` conservaba la etiqueta informativa heredada `head=ea674197+working-tree-water-exit-fix`;
se conserva como evidencia auxiliar y la corrida `...20261214b` es la citada por tener la procedencia
corregida.

Evidencia: `build/water-escape-lab/guard-water-return-integrated-20261214b/` (`summary.json`,
`tick-trace-events.jsonl`, `game/`), `...20261214b-gradle.log`. Informe relacionado:
`docs/autonomous-village/2026-12-07-GUARD-WATER-RETURN-DEBOUNCE-AND-VALIDATION.md`.

## 3. Telemetría de retirada — UUID inicial vs táctico

La corrección `961e3bcc`/`88142cfa` no tenía observación en servidor dedicado. Se ejecutó una sonda
headless nueva (`build/retreat-telemetry-lab-20261214`) que activa `worldSiegeIndex=0` en
`AggressiveZombieEntity` reales, con un `Villager` como amenaza y `devilrpg.a2n.traceNav=true`.

Comando:

```text
gradlew.bat -I build\retreat-telemetry-lab-20261214-init.gradle runServer --console=plain
```

Resultado (`probe-result.txt`, `RESULT PASS`):

- **Caso A — amenaza inicial viva:** `RETREAT_STARTED` contiene `initialThreatUuid=caa8e8a4-5c46-43b0-93c0-97e31819ba60`
  y `tacticalThreatUuid=caa8e8a4-5c46-43b0-93c0-97e31819ba60`; el evento terminal
  `RETREAT_FAILED_OR_SUCCESS reason=MANIOBRA_COMPLETADA` contiene `startDistance=3.00`,
  `endDistance=5.39`, `destination=30011, 201, 30007`, y
  `initialThreatUuid`=`tacticalThreatUuid`=`comparedThreatUuid`=`caa8e8a4-5c46-43b0-93c0-97e31819ba60`
  → **PASS**.
- **Caso B — amenaza inicial retirada durante la maniobra:** tras `RETREAT_STARTED` se eliminó el
  `Villager`; el evento terminal fue `RETREAT_COMPARISON_UNAVAILABLE reason=INITIAL_THREAT_UNAVAILABLE
  retreatReason=SIN_AMENAZA initialThreatUuid=39fdfc56-5ad8-41ce-b1e6-63ef6f8e74fc tacticalThreatUuid=-`
  → **PASS**.
- `RESULT PASS tick=65`; `traceNav=true`; `BUILD SUCCESSFUL in 50s`, exit 0; sin excepciones;
  `probe-trace.txt` conserva las líneas `RETREAT_*` capturadas.

La medición integrada de recuperación post‑retirada ya estaba en la evidencia canónica Phase55
(`build/a2n/nav-siege-a2-phase55-vertical-safe-rest-20261212-01/retreat-recovery-audit.txt`,
`recovery-metrics.txt`, `retreat-outcomes.txt`): 17 maniobras de retirada, **875 eventos
`ATTACKER_RECOVERY_HEAL`** sobre 5 atacantes distintos, 0 eventos con menos de 20 ticks sin daño,
0 importes superiores a 0.08/tick y 0 por encima de la tolerancia del tope de 85%; 166 valores impresos
como `0.000` por redondeo a tres decimales (el código solo emite el evento cuando el importe subyacente
es >0). Esa campaña es previa a la corrección de identidad de amenaza; la sonda del 14-dic cubre ahora
la telemetría nueva (UUID inicial y comparación/no disponible).

Evidencia: `build/retreat-telemetry-lab-20261214/` (`probe-result.txt`, `probe-trace.txt`, `game/`),
`build/retreat-telemetry-lab-20261214-gradle.log`; addendum en
`docs/autonomous-village/2026-12-12-AGGRESSIVE-ZOMBIE-RETREAT-TELEMETRY.md`.

## 4. Correcciones documentales y pendientes reales

Los bullets vigentes de `docs/PENDIENTE.md` que declaraban “no se ha ejecutado una prueba runtime
específica del liquen” y “falta demostrar el comportamiento integrado en runtime” de la retirada
quedaron corregidos con la evidencia anterior. El addendum de la sonda de retirada actualiza el
`NOT RUN` del informe del 12-dic.

Pendientes reales que **no** son defectos de código y no se cerraron en esta reconciliación:

- **Handoff/dirección de Qwen 4:** sigue pendiente por la directiva del 09-dic y porque el endpoint
  local no está disponible (`llama_status` inalcanzable; MCP Unsloth Studio desconectado); no se
  envió handoff ni se atribuye revisión.
- **Cobertura de sondas:** Soul Lichen y retirada usan entidades/FakePlayers de laboratorio; la sonda de
  retorno de guardia es el fixture integrado existente; no sustituyen un cliente visual ni adquisición
  natural de jugador. La sonda de telemetría de retirada llama a la entidad real con `worldSiegeIndex=0`
  y un `Villager` real; no es una campaña A2 completa.
- **A2/C4:** siguen cerrados con Phase55 PASS; no se reabren ni se re‑ejecuta la campaña completa.
- **Opcionales:** optimización de snapshots NBT de minions (propuesta de rendimiento, no defecto) y
  limpieza de refs remotas temáticas conservadas como historial.

## 5. Resumen de evidencia

- Soul Lichen: `build/a2n/soul-lichen-lifecycle-20261214-01/soul-lichen-prepare.txt` (PASS 14/14),
  `soul-lichen-reload.txt` (PASS 15/15).
- Rescate acuático: `build/water-escape-lab/guard-water-return-integrated-20261214b/summary.json`
  (PASS, 21 checks, 482 ticks).
- Retirada: `build/retreat-telemetry-lab-20261214/probe-result.txt` (RESULT PASS, casos A/B) y
  `probe-trace.txt`.
- Fase 55 (previa, no alterada): `build/a2n/nav-siege-a2-phase55-vertical-safe-rest-20261212-01/`
  (`retreat-recovery-audit.txt`, `recovery-metrics.txt`, `retreat-outcomes.txt`).
- Logs Gradle de los tres runs en `build/` (`prepare-gradle.log`, `reload-gradle.log`,
  `guard-water-return-integrated-20261214b-gradle.log`, `retreat-telemetry-lab-20261214-gradle.log`).
- No se usó cliente ni se tocaron mundos de usuario, `run/saves` ni la campaña Phase55.

## 6. Conclusión

Los tres frentes pendientes quedan verificados en servidor dedicado headless sobre el árbol actual:
Soul Lichen **PASS** (prepare/reload en JVM separadas), retorno de guardia tras rescate acuático
**PASS** (21/21 checks) y telemetría de retirada **PASS** (comparación con UUID inicial y caso no
disponible). No se encontró ningún defecto nuevo de producción. Quedan solo las decisiones/coberturas
declaradas en §4.
