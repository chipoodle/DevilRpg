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

## Política de baseline

La primera fase es **informativa**: `ignoreFailures = true`. Checkstyle publica los hallazgos, pero las infracciones preexistentes no bloquean `build`, `check` ni el desarrollo del mod. Un error al descargar o ejecutar Checkstyle sí debe tratarse como fallo de infraestructura/configuración.

El baseline inicial del 26-dic-2026, con la regla de tabuladores aplazada, produjo **242 advertencias en `main` y 19 en `test` (261 en total)**. Las categorías principales fueron imports no utilizados (145), imports comodín (51), ausencia de salto de línea final (33), modificadores redundantes (16) y expresiones booleanas simplificables (16). Son hallazgos de mantenimiento/estilo; no se deben interpretar automáticamente como defectos de ejecución.

No se deben silenciar reglas para esconder errores nuevos. Primero hay que revisar los reportes, clasificar hallazgos preexistentes y corregir problemas confirmados; después se puede activar gradualmente el modo estricto por regla o source set.

## Límites

El alcance inicial incluye producción y pruebas estándar. Los source sets auxiliares del proyecto (`foodTest`, `villageTest`, `skillTest`, `poiTest`, etc.) no forman parte de `lint` todavía; se podrán incorporar después de validar su ruido y utilidad.
