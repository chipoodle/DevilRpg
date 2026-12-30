# Herramientas del proyecto (versionadas)

**Todo lo de esta carpeta está en git**, así que `gradlew clean` (o borrar `build/`) **no se lo lleva**.
Los ~130 scripts sueltos de diagnóstico siguen en `build/`, que está en `.gitignore`: esos sí se pierden.
Aquí está lo que merece sobrevivir.

| Herramienta | Qué hace |
|---|---|
| `lint_aldea.py` | Lint de las reglas de aldea (invariantes I*). **Se pasa antes de cada commit de aldea**: `python tools\lint_aldea.py --strict`. Sale con código 1 si algo falla |
| `audita_aldea.py` | **Auditoría de las aldeas del guardado**: faroles y vallas flotando, cofres tapados, puertas incompletas, camas sueltas y **portones con el hueco tapado** (I54: en la capa de la cabeza del carril de un portón no puede haber nada sólido, o el que cruza se queda encerrado). Saca las aldeas de `data/devilrpg_villages.dat` (índice, centro y cota), así que **no hay nada clavado a una aldea concreta**. Sale con código 1 si encuentra algo |
| `nbtdump.py` | Lector mínimo de NBT (`load`, `R`+`payload`, `walk`). `build/nbtdump.py` es un **puente** a este, para que los scripts de `build/` sigan funcionando con **una sola copia** |
| `nbtedit.py` | **Editor** de NBT mínimo y **tipo-consciente** (`cargar`, `buscar`, `guardar`): guarda el TIPO de cada etiqueta al leerla y lo vuelve a escribir igual, y trae **prueba de ida y vuelta** — si parsear+serializar un archivo no devuelve los **mismos bytes**, se niega a escribir. Es para **cirugía en el guardado** (p. ej. poner la partida del jugador en un momento concreto: quitar una aldea de `aldeasReveladas` para dejar la barra sin revelar). `guardar` deja **`.bak`** antes de pisar. Uso: `python tools\nbtedit.py <archivo>` solo comprueba la ida y vuelta |
| `finduuid.py` | Busca UUIDs en los `.mca` de entidades y dice en qué chunk está cada uno (para comprobar que un minion está muerto de verdad antes de olvidarlo) |
| `recover/NbtTool.java` | Diagnóstico y reparación del NBT del jugador con las **clases reales de Minecraft**, sin arrancar el juego (volcar, `--find`, `--snbt`, `--restore-minions-from`, `--forget`, `--inject-into`). Las librerías de `build/recover/libs` **no** se versionan (pesan): ver `docs/design-roadmap.md` §6 |
| `arnes/GuardHarness.java` | **Copia de referencia** del arnés de la aldea en un **servidor headless** (jugador de pega + chunks forzados + el latido de verdad): es con lo que se midió el bug de la **guardia del corral** sin jugar (I32/I33/I34). **No se compila desde `tools/`**: se copia a `src/main/java/com/chipoodle/devilrpg/debug/`, se usa y se **borra** (pasos exactos en `arnes/LEEME.md`) |
| `soak/lanzar-soak.ps1` | **Soak multi-día** de una aldea de producción en servidor headless (sin jugador): genera aldea, corre 72.000 ticks con sprint y muestrea población/cobertura/duplicados/huérfanos/inactividad/comida/muertes. Opt-in `-PsoakHarness=true`; evidencia en `build/soak/<run>`. Contrato en `soak/LEEME.md` |
| `worldgen/structure_overlap_audit.py` | **Auditoría read-only de worldgen (Fase 1)**: `candidates <seed> --radius N` replica `random_spread` (spacing 80/separation 40/salt 14272635) y emite los `forceload add` para materializar candidatos en un servidor desechable; `audit <rutas...> [--coverage-radius 6]` escanea `region/r.*.mca`, deduplica por semilla y calcula gaps 3D/horizontales entre `StructureStart` militares y vanilla (BB unión de piezas). No carga Minecraft ni modifica mundos. Uso y evidencia en `docs/autonomous-village/GUARD-SETTLEMENTS-OVERLAP-SAMPLING-2026-12-30.md` |
| `worldgen/settlement_walkability_audit.py` | **Auditoría read-only de circulación (Fase 1)**: decodifica `block_states` Anvil en un bbox, busca el suelo en una banda Y (68..74 por defecto) y hace flood-fill 4-vecinos con paso ±1; puertas/portones cerrados tratados como abribles (`--no-open-doors` para lo contrario); informa columnas alcanzadas y objetivos nombrados. Evidencia: `docs/autonomous-village/PHASE1-INTERIOR-ROUNDTRIP-AND-ARCHER-TTK-2026-12-30.md` §1.4 |

Los que usan rutas relativas (`finduuid.py`) se corren **desde la raíz del proyecto**; `audita_aldea.py`
funciona desde cualquier sitio porque resuelve las rutas desde su propio archivo.

## Ejemplos

```powershell
# Lint de aldea (antes de commitear)
python tools\lint_aldea.py --strict

# Auditoría: todas las aldeas vivas del guardado por defecto
python tools\audita_aldea.py

# Solo una aldea, o incluir las caídas, o solo la tabla final
python tools\audita_aldea.py --aldea 2
python tools\audita_aldea.py --caidas
python tools\audita_aldea.py --resumen

# Una aldea a mano, sin leer el guardado (centro y cota a mano)
python tools\audita_aldea.py --centro 1414 1414 --cota 119

# NBT del jugador (ojo: en singleplayer manda level.dat, ver docs/design-roadmap.md §6)
java -cp "build\classes\java\main;build\recover\libs\*" tools\recover\NbtTool.java "run\saves\New World (1)\level.dat" --find

# ¿Sigue vivo ese minion?
python tools\finduuid.py a1b2c3d4-....=lobo

# ¿Puedo tocar ese archivo NBT sin destrozarlo? (prueba de ida y vuelta: no escribe nada)
python tools\nbtedit.py "run\saves\New World (2)\level.dat"
```
