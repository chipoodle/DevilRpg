# Análisis estático Java — DevilRPG

## Herramienta

El proyecto usa **Checkstyle 14.5.0** mediante el plugin integrado `checkstyle` de Gradle. La herramienta analiza archivos fuente Java; no transforma bytecode, no se declara en `implementation`/`runtimeOnly` y no se empaqueta en el JAR de NeoForge.

Checkstyle 14.x requiere Java 21 o superior. El proyecto ya compila con toolchain Java 21.

## Ejecución

Desde la raíz del repositorio:

```bash
./gradlew lint
```

El análisis cubre los source sets Java estándar:
- `main`: código de producción (`src/main/java`).
- `test`: pruebas estándar (`src/test/java`).

Se generan reportes HTML y XML en `build/reports/checkstyle/`.

Las tareas Checkstyle usan deliberadamente un classpath vacío: las reglas activas inspeccionan únicamente el código fuente/AST y no necesitan resolver tipos de Minecraft. Esto mantiene `lint` independiente de `compileJava`, `compileTestJava` y de la preparación de artefactos de NeoForge; no sustituye ni relaja la compilación normal del mod.

El plugin también conecta las tareas Checkstyle con la tarea Gradle `check`; por tanto, `build` puede generar los informes automáticamente. El workflow de GitHub Actions ejecuta explícitamente `lint` y publica los reportes como artefacto.

## Reglas iniciales

La configuración deliberadamente evita imponer un estilo global o exigir Javadoc sobre el código legado. Por ahora revisa:
- Imports comodín y no utilizados.
- Contrato `equals/hashCode`.
- Sentencias vacías y modificadores redundantes.
- Simplificaciones booleanas.
- Salto de línea final.

La comprobación de tabuladores queda aplazada: la primera medición detectó 1,566 líneas heredadas con tabuladores. Mantenerla activa desde el inicio produciría demasiado ruido y ocultaría hallazgos más útiles; se podrá reintroducir al normalizar esos archivos.

Configuración: `checkstyle.xml`.

## Política de baseline y modo estricto

La primera fase fue **informativa** (`ignoreFailures = true`) para medir el estado legado sin bloquear `build` ni `check`. El baseline inicial del 26-dic-2026, con la regla de tabuladores aplazada, produjo **242 advertencias en `main` y 19 en `test` (261 en total)**: imports no utilizados (145), imports comodín (51), ausencia de salto de línea final (33), modificadores redundantes (16) y expresiones booleanas simplificables (16).

La remediación del baseline original eliminó los 261 hallazgos. La primera medición posterior encontró seis imports sin uso que se habían restaurado al corregir errores de compilación; esos seis imports ya fueron retirados. La configuración actual fija explícitamente `ignoreFailures = false`, `maxWarnings = 0` y `maxErrors = 0`, tanto en la extensión Checkstyle como en las tareas. **El límite `maxWarnings = 0` es esencial**: Gradle permite por defecto un número ilimitado de warnings, por lo que `ignoreFailures = false` por sí solo no es suficiente para hacer fallar el build por advertencias. La documentación de Gradle confirma ese valor predeterminado y permite configurar `maxWarnings` en cero.

El contrato estricto cubre `main` y `test`: cualquier advertencia o error de las reglas activas debe fallar `lint`. Los source sets auxiliares (`foodTest`, `villageTest`, `skillTest`, `poiTest`, etc.) reciben tareas Checkstyle automáticas cuando Gradle crea esos source sets; esas tareas permanecen **informativas** (`ignoreFailures = true`) y no forman parte del gate de `lint` ni deben bloquear `build`. Esto mantiene el contrato acotado a producción y pruebas estándar sin desactivar los reportes auxiliares. No se deben silenciar reglas en `main`/`test` para esconder errores nuevos. Las reglas aplazadas (como tabuladores) tampoco forman parte de este contrato hasta que se incorporen expresamente.

**Validación CI #27 (commit `10f5c155`, 27-dic-2026): PASS.** El paso `Run strict Checkstyle lint`, `Build with Gradle`, `check` y `build` terminaron correctamente. La compilación y las suites personalizadas de política, Food Economy, navegación, skills y persistencia se ejecutaron; el log concluye `BUILD SUCCESSFUL in 1m 41s`. Los reportes Checkstyle se publicaron como artefacto `checkstyle-reports-27`.

**Diagnóstico CI #28 (commit `16c77177`, 27-dic-2026): PASS con `--warning-mode all`.** Se aislaron dos avisos Gradle 9 del `Test` estándar vacío: carga automática de dependencias del framework y ejecución sin pruebas descubiertas. Las pruebas reales son clases `main` invocadas por tareas `JavaExec`; el task `test` agrupa esas suites. Se desactiva únicamente la acción del ejecutor `Test`, conservando todos sus `dependsOn`.

**Validación final CI #29 (commit `e9884b74`, 27-dic-2026): PASS completo.** `Run strict Checkstyle lint`, `Build with Gradle (show deprecations)`, subida de reportes y cierre del job terminaron SUCCESS. El log no contiene ninguno de los dos avisos Gradle 9 anteriores y concluye `BUILD SUCCESSFUL in 2m 27s`. Las suites `policyTest`, `foodTestSuite`, `navScenarioContractTest`, `poiPersistenceSelftest`, `skillCapabilityTest` y `villagePersistenceTest` se ejecutaron y reportaron PASS; entre sus resultados están POI (15 casos/0 fallos), Skill Capability (459 assertions) y Village Persistence (648 assertions). El task agregador `test` aparece `SKIPPED` de forma intencional; sus dependencias reales sí se ejecutaron. El artefacto `checkstyle-reports-29` quedó publicado.

El workflow usa `actions/checkout@v7`, `actions/setup-java@v6` y `actions/upload-artifact@v7`; las ejecuciones #28 y #29 no reportaron obsolescencia Node 20. La salida detallada `--warning-mode all` confirma que no quedan las dos deprecaciones de Gradle 9 originadas por el worker JUnit vacío.

## Límites

El alcance estricto incluye producción y pruebas estándar. Los source sets auxiliares del proyecto (`foodTest`, `villageTest`, `skillTest`, `poiTest`, etc.) producen reportes informativos durante `build`, pero no forman parte de `lint`; se podrán incorporar al gate estricto después de validar su ruido y utilidad.
