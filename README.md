# DevilRPG

Minecraft 1.21.1 / NeoForge 21.1.249 mod, Java 21.

## Para retomar el proyecto

Una IA nueva debe comenzar aquí:

1. [AI-START-HERE](docs/AI-START-HERE.md) — estado del proyecto, fuentes de verdad y lectura obligatoria.
2. [AI-TOOLS-AND-WORKFLOW](docs/AI-TOOLS-AND-WORKFLOW.md) — AegisDesk, builds, tests, pruebas Minecraft y Git.
3. [ARCHITECTURE-AND-COMPONENTS](docs/ARCHITECTURE-AND-COMPONENTS.md) — paquetes, registros, capacidades, skills, entidades, bloques y contratos.
4. [ESTADO-ACTUAL](docs/ESTADO-ACTUAL.md) y [PENDIENTE](docs/PENDIENTE.md) — implementación y tareas realmente abiertas.

Lee también [AGENTS.md](AGENTS.md) antes de modificar el repositorio. La rama de trabajo es `feature/autonomous-village`; no crees ramas ni worktrees salvo solicitud del propietario.

## Compilar y validar

Requisitos verificados: Java 21, Gradle Wrapper 8.8, Minecraft 1.21.1 y NeoForge 21.1.249.

Linux/macOS:
```bash
./gradlew lint
./gradlew build --warning-mode all
```

Windows:
```bat
gradlew.bat lint
gradlew.bat build --warning-mode all
```

Las suites específicas, sus límites y el protocolo unattended de Minecraft están en [AI-TOOLS-AND-WORKFLOW](docs/AI-TOOLS-AND-WORKFLOW.md). No ejecutes pruebas sobre mundos personales.
