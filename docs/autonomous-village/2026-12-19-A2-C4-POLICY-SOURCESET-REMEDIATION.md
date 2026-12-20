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

La API anterior recibía por separado `aliveInside` y la lista de observaciones de atacantes. El harness actual calculaba ambos desde el mismo censo, por lo que no se reprodujo un falso PASS en runtime; aun así, la API permitía entradas inconsistentes. Se eliminó el argumento redundante: ahora la política deriva los vivos dentro y fuera de la misma lista por atacante. Además, `entered` debe estar entre 6 y 8: valores por encima del número configurado de atacantes se consideran telemetría inválida. Se añadieron regresiones para atacante muerto dentro, observación ausente, 9 entradas y ocho atacantes vivos dentro.

La prueba C4 también corregía una etiqueta de aserción: `aceptado(13, 6)` significaba 13 supervivientes adultos y seis atacantes retirados; el texto describía incorrectamente 12 trabajadores.

### Alcance del detector de entradas (sin alterar el contrato)

La lectura de ambos harnesses confirmó una distinción que debe permanecer visible: `R_RADIO_ALDEA=71` activa el latch histórico `rEntroPerimetro` (`entraronPerimetroEver`), mientras `R_RADIO_ANILLO=62` actualiza `rDentroParedAhora`. Los dos predicados se evalúan en el mismo muestreo por atacante; por eso cualquier observación viva dentro del radio 62 también tiene la marca histórica del radio 71 y el control `entered >= aliveInside` es consistente. Sin embargo, el contador histórico de criterio 2 prueba que el atacante alcanzó el radio 71; no demuestra por sí mismo que cruzó físicamente el anillo/muro del radio 62. Esto es una aclaración de la telemetría heredada, no un cambio de criterio. Si se requiere que los seis atacantes hayan cruzado el muro físico, hace falta aprobar una revisión explícita y añadir un detector separado.

## Verificación ejecutada

Java 21 / Gradle wrapper 8.8:

| Gate | Resultado |
|---|---|
| `compileJava` + `compileTestJava` | PASS |
| `policyTest` | PASS; A2 14 aserciones y C4 32 |
| `MinionHealthPreservationPolicyTest` | PASS, 9 aserciones |
| `skillCapabilityTest` | PASS, 443 aserciones |
| `villagePersistenceTest` | PASS, 648 aserciones |
| Harness A2N canónico: `-Pa2nDiagnostics=true -Pa2nPopulationQueryHarness=true compileJava` | PASS |
| Repetición de `policyTest` tras quitar una invocación C4 duplicada del array | PASS, exit code 0 |

Evidencia de ejecuciones AegisDesk: full gate `ab4bc740-4f8d-46ae-8249-ced943d6ad1b` (exit 0, 8m27s); policy gate final `f08f5850-bdb7-46d7-9347-5b7c03aa61cf` (exit 0, 6m21s); compilación diagnóstica A2N repetida en esta continuación `53a7eb31-2cca-443c-bd71-cba15a8f5a29` (exit 0, 2m53s).

Durante `villagePersistenceTest`, OSHI/JNA no pudo cargar una biblioteca nativa porque el entorno no permitió mapear el objeto compartido; Minecraft emitió advertencias al generar el informe del sistema. La prueba siguió ejecutándose y finalizó con las 648 aserciones PASS, sin que esas advertencias cambiaran el código de salida.

## Límites de esta evidencia

- Esto valida compilación, políticas y persistencia headless; **no es una nueva campaña A2/C4 dentro de Minecraft**. La campaña aislada de 12.000 ticks sigue siendo la evidencia runtime requerida para cualquier modificación del comportamiento de asedio.
- No se borraron las copias históricas de las políticas en `debug`; ya no son dependencias de los dos harnesses actualizados. Se conservan para evitar una eliminación física de fuentes sin una revisión/confirmación explícita.
- No hubo cambios de comportamiento de minions/guardias en este bloque. La prueba reforzada de salud de minion solo valida la conservación del déficit absoluto.

## Revisión independiente Qwen 4

Qwen revisó de forma read-only las políticas y las pruebas. Una primera observación suya (un ejemplo de una observación contra ocho) fue rechazada al contrastarla con `observed.size() == 8`; un segundo pase, ya con el caller real, confirmó que el ejemplo no podía pasar. Qwen también señaló la etiqueta errónea de C4 y la conveniencia de una sola fuente para el recuento de vivos dentro. La extracción y los cambios se contrastaron manualmente con `build.gradle`, ambos harnesses y `A2-ACCEPTANCE-CRITERIA.md`. Qwen recibió solo texto: no ejecutó comandos ni tuvo acceso al workspace.
