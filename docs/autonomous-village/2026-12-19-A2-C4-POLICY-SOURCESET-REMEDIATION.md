# A2/C4 — políticas puras fuera del source set de diagnóstico (19-dic-2026)

## Problema verificado

El build normal excluye intencionadamente `com/chipoodle/devilrpg/debug/**` del source set `main` para que los suscriptores y harnesses de diagnóstico no se carguen en clientes/servidores normales. Sin embargo, `policyTest` compilaba `A2AcceptancePolicyTest` y `A2C4AcceptancePolicyTest`, que importaban las clases de política desde `debug`. Esto provocaba 55 errores de `compileTestJava` al no existir esas clases en la salida normal de main. No era un error de NeoForge ni de la lógica de las políticas.

## Cambio aplicado

Se extrajeron las clases puras a paquetes pertenecientes al código normal:

- `src/main/java/com/chipoodle/devilrpg/entity/nav/A2AcceptancePolicy.java`
- `src/main/java/com/chipoodle/devilrpg/world/A2C4AcceptancePolicy.java`

Los dos tests importan/usan ahora esas clases canónicas. Se actualizaron ambas entradas del harness A2:

- `src/main/java/com/chipoodle/devilrpg/debug/A2NavHarness.java`
- `tools/a2n/A2NavHarness.java` (harness canónico de la campaña de población)

Los dos harnesses pasan a las políticas canónicas mediante nombres totalmente cualificados porque las fuentes del harness comparten el paquete `com.chipoodle.devilrpg.debug` con las copias históricas de las políticas. No se cambiaron los cinco criterios aprobados ni las definiciones de telemetría del contrato A2.

### Endurecimiento adicional de la política A2

La API anterior recibía por separado `aliveInside` y la lista de observaciones de atacantes. Se eliminó el argumento redundante: la política deriva los vivos dentro/fuera de la misma lista por atacante. También cuenta cuántas observaciones son no nulas; `allRegistered` exige ocho slots y ocho observaciones válidas, mientras `summary()`/`report()` muestran ese recuento real en `observed` (ya no reutilizan el contador UUID). `entered` debe estar entre 6 y 8 y nunca puede ser menor que `aliveInside`: cada atacante vivo dentro tuvo que activar antes el latch histórico de entrada. Se añadieron regresiones para atacante muerto dentro, observación ausente, slot nulo, reporte de observaciones, navegación nula, 9 entradas y telemetría contradictoria entre vivos dentro y entradas ever.

La prueba C4 también corregía una etiqueta de aserción: `aceptado(13, 6)` significaba 13 supervivientes adultos y seis atacantes retirados; el texto describía incorrectamente 12 trabajadores.

### Alcance del detector de entradas (sin alterar el contrato)

La lectura de ambos harnesses confirmó una distinción que debe permanecer visible: `R_RADIO_ALDEA=71` activa el latch histórico `rEntroPerimetro` (`entraronPerimetroEver`), mientras `R_RADIO_ANILLO=62` actualiza `rDentroParedAhora`. Los dos predicados se evalúan en el mismo muestreo por atacante; por eso cualquier observación viva dentro del radio 62 también tiene la marca histórica del radio 71 y el control `entered >= aliveInside` es consistente. Sin embargo, el contador histórico de criterio 2 prueba que el atacante alcanzó el radio 71; no demuestra por sí mismo que cruzó físicamente el anillo/muro del radio 62. Esto es una aclaración de la telemetría heredada, no un cambio de criterio. Si se requiere que los seis atacantes hayan cruzado el muro físico, hace falta aprobar una revisión explícita y añadir un detector separado.

## Verificación ejecutada

Java 21 / Gradle wrapper 8.8:

| Gate | Resultado |
|---|---|
| `compileJava` + `compileTestJava` | PASS |
| `policyTest` | PASS; A2 24 aserciones y C4 32 |
| `MinionHealthPreservationPolicyTest` | PASS, 9 aserciones |
| `skillCapabilityTest` | PASS, 443 aserciones |
| `villagePersistenceTest` | PASS, 648 aserciones |
| Harness A2N canónico: `-Pa2nDiagnostics=true -Pa2nPopulationQueryHarness=true compileJava` | PASS |
| Repetición de `policyTest` tras quitar una invocación C4 duplicada del array | PASS, exit code 0 |

Evidencia AegisDesk de la validación final: full gate `e31db5e9-7835-4503-9df9-4639691c58ce` (exit 0, 8m35s); reconstrucción normal `compileJava --rerun-tasks` `c4d12385-673a-4251-8c11-6ddf52e95fcb` (exit 0, 1m43s); compilación diagnóstica A2N canónica `4fb0a5f9-de4c-41f2-9bab-859e95d7d873` (exit 0, 2m29s). El gate final confirmó `A2_ACCEPTANCE_POLICY_TEST` 24, `A2_C4_ACCEPTANCE_POLICY_TEST` 32, `MINION_HEALTH_PRESERVATION_POLICY_TEST` 9, `SKILL_CAPABILITY_INTEGRATION_TEST` 443 y `VILLAGE_PERSISTENCE_INTEGRATION_TEST` 648.

Durante `villagePersistenceTest`, OSHI/JNA no pudo cargar una biblioteca nativa porque el entorno no permitió mapear el objeto compartido; Minecraft emitió advertencias al generar el informe del sistema. La prueba siguió ejecutándose y finalizó con las 648 aserciones PASS, sin que esas advertencias cambiaran el código de salida.

### Salida normal tras builds aislados

Después de compilar el harness A2N con destino aislado, una compilación incremental normal llegó a ejecutar `policyTest` con `MissionDestinationTest` compilado pero sin `MissionDestination.class`/`MissionDestination$CellTest.class` en `build/classes/java/main`. La fuente sí estaba incluida por `sourceSets.main` y `compileJava`, sin filtros. El directorio aislado `build/a2n-diagnostics/classes/java/main` sí tenía las clases. Se resolvió sin borrar `build/` ni ejecutar `clean`: `gradle compileJava --rerun-tasks --console=plain` reconstruyó la salida normal completa (exit 0, 1m43s), y se comprobó la presencia de las clases; el gate integral posterior terminó en exit 0. **Procedimiento tras alternar builds de salida aislada:** forzar `compileJava --rerun-tasks` antes de la suite normal.

## Límites de esta evidencia

- Esto valida compilación, políticas y persistencia headless; **no es una nueva campaña A2/C4 dentro de Minecraft**. La campaña aislada de 12.000 ticks sigue siendo la evidencia runtime requerida para cualquier modificación del comportamiento de asedio.
- No se borraron las copias históricas de las políticas en `debug`; ya no son dependencias de los dos harnesses actualizados. Se conservan para evitar una eliminación física de fuentes sin una revisión/confirmación explícita.
- No hubo cambios de comportamiento de minions/guardias en este bloque. La prueba reforzada de salud de minion solo valida la conservación del déficit absoluto.

## Revisión independiente Qwen 4

Qwen 4 se usó como revisor read-only en dos tareas independientes: (1) auditoría A2/C4, incluyendo conteo de slots nulos, semántica del reporte y compatibilidad de los callers; (2) auditoría de progresión de guardias. En la auditoría A2 se rechazó su primer ejemplo de falso PASS porque incumplía `observed.size() == 8`; después el análisis se acotó al caller real. Qwen detectó el texto incorrecto de la aserción C4 y la conveniencia de derivar el recuento final desde las observaciones. Las conclusiones se contrastaron manualmente con `build.gradle`, ambos harnesses y `A2-ACCEPTANCE-CRITERIA.md`. Qwen recibió texto del código y no ejecutó comandos ni tuvo acceso directo al workspace; la evidencia de compilación/pruebas procede de AegisDesk.
