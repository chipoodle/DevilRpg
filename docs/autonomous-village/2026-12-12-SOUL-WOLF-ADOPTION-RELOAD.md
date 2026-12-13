# Cierre técnico — adopción y recarga de SoulWolf

**Fecha:** 12-dic-2026

**Rama:** `codex/soul-wolf-adoption-reload`

**Base:** `ee8aff2f59b373a556315dfbc594a8a4df3e4f81` (`origin/feature/autonomous-village`)

**Commit de implementación:** `eae7014f7fe37e9ddf9a7dcf732c4854168c515b` (`test(minions): verify SoulWolf adoption after reload`)

## Alcance

Se añadió un arnés de servidor dedicado que crea un SoulWolf herido, guarda el mundo y la capability de minions, reinicia el servidor en otro proceso y verifica la adopción de la entidad ya persistida. El arnés comprueba el UUID/propietario, salud y máximo guardados, reaplicación de nivel y pasivos, atributos de combate y conservación del déficit absoluto de salud. `SoulWolf` expone getters de solo lectura para los niveles Frostbite e Ice Armor, usados por esas comprobaciones.

La espera de carga del arnés es deliberada: el almacenamiento de entidades del chunk termina de cargarse de forma asíncrona después del inicio del servidor. Se deja correr el ciclo normal del jugador, que también puede adoptar el minion mediante el reintento de producción.

## Evidencia final

- `.\gradlew.bat compileJava -PskillHarness=true -PisolatedSkillHarness=true --no-daemon --console=plain`: `BUILD SUCCESSFUL` (18 s).
- Servidor dedicado NeoForge 21.1.249 / Minecraft 1.21.1, GameDir aislado `build/a2n/soul-wolf-adoption-20261212-04/game`:
  - `soul-wolf-prepare.txt`: **PASS 11/11**. Guarda al lobo herido y registra en NBT la salud inicial y el máximo base.
  - `soul-wolf-reload.txt`: **PASS 23/23**, en una segunda JVM. Confirma la carga del SoulWolf del mundo, snapshot de minions y skills persistidos, adopción, nivel 9, vitalidad, daño, movimiento, armadura, alcance, Frostbite 3, Ice Armor 4 y déficit de salud de 13.5 preservado.
  - El log termina con guardado de todas las dimensiones y cierre normal del servidor.
- `git diff --check`: PASS antes del commit.
- No se ejecutó cliente gráfico; la prueba cubre persistencia y ciclo del servidor dedicado.

## Diagnóstico de los intentos previos

Los laboratorios anteriores se conservaron:

- `build/a2n/soul-wolf-adoption-20261212-01`: `prepare` PASS 9/9; la consulta inmediata al reiniciar ocurrió antes de que la carga asíncrona de entidades terminara. El archivo de región sí contenía el SoulWolf; se ajustó el arnés para esperar ticks del servidor.
- `build/a2n/soul-wolf-adoption-20261212-02`: la restauración automática normal ya había adoptado al lobo antes de las dos comprobaciones que pretendían observarlo antes de adoptar. Las comprobaciones finales de salud, atributos y pasivos sí pasaron.
- `build/a2n/soul-wolf-adoption-20261212-03`: se probó aislar al FakePlayer de los ticks, pero así la resolución de dueño necesaria para reponer pasivos no representaba al jugador conectado.
- `build/a2n/soul-wolf-adoption-20261212-04` es la evidencia aceptada. El arnés conserva al dueño en el nivel, admite el reintento normal y contrasta el snapshot original por separado del estado adoptado.

Estas diferencias fueron de sincronización/configuración del arnés; no reprodujeron un defecto de persistencia o adopción del mod. Las carpetas de los cuatro intentos permanecen disponibles en `build/a2n/`.

## Revisión independiente

Qwen 4 no realizó una auditoría en esta fase: la conexión local de AegisDesk reportó `LOCAL_LLM_CONNECTION_FAILED` y no expone un ciclo de agente con herramientas. No se atribuyen hallazgos ni decisiones a Qwen.

## Estado y siguiente paso

La evidencia runtime de SoulWolf queda cerrada. La implementación está en `codex/soul-wolf-adoption-reload`; el estado de publicación e integración se registra en el checkpoint operativo después del merge. Después se continúa con la telemetría de retirada de `AggressiveZombieEntity`, conservando por separado el UUID de la amenaza inicial y el objetivo táctico actual. La suite conjunta `compileJava compileTestJava policyTest` se ejecutará al terminar los tres bloques.
