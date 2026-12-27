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

La remediación de ese baseline quedó completada el 26-dic-2026: se eliminaron los 145 imports no usados, se reemplazaron los 51 imports comodín por imports explícitos (o se retiraron cuando no tenían referencias), se añadieron los 33 finales de línea faltantes y se corrigieron los 16 modificadores y las 16 expresiones booleanas equivalentes. Las comprobaciones finales generaron **0 advertencias en `main` y 0 en `test`**.

A partir de ese baseline limpio, Checkstyle queda en **modo estricto** (`ignoreFailures = false`) para los source sets `main` y `test`: cualquier advertencia nueva de las reglas activas hace fallar la tarea `lint` y, por su integración, `check`/`build`. No se deben silenciar reglas para esconder errores nuevos. Las reglas aplazadas (como tabuladores y source sets auxiliares) no forman parte de este contrato hasta que se incorporen expresamente.

## Límites

El alcance inicial incluye producción y pruebas estándar. Los source sets auxiliares del proyecto (`foodTest`, `villageTest`, `skillTest`, `poiTest`, etc.) no forman parte de `lint` todavía; se podrán incorporar después de validar su ruido y utilidad.
