# SKILLS — ESCALADO RESPONSIVE DE LA INTERFAZ (01-dic-2026)

**Rama:** `feature/autonomous-village` · **HEAD de partida:** `df85400b3943e6b2f0ee429becbb0fa89e10e916`.
Objetivo: que la pantalla Skills conserve proporciones y distribución en ventana, pantalla completa y cualquier
resolución, sin recortes y sin que crezca desproporcionadamente.

## 1. Causa raíz exacta

`SkillScreen.init()` calculaba la escala con **dos errores que se sumaban**:

```java
fitScale = min(1.0, width / WINDOW_WIDTH /*304*/, height / WINDOW_HEIGHT /*248*/);
offsetLeft = (width  - WINDOW_WIDTH  * fitScale) / 2;
offsetTop  = (height - WINDOW_HEIGHT * fitScale) / 2;
```

1. **El alto presupuestado era 248 (solo el marco), pero la interfaz ocupa 274** (`WINDOW_HEIGHT + INFO_SPACE`),
   y además hay botones por debajo del marco: las flechas ◀ ▶ del conjunto de skills se colocaban en
   `offsetTop + 248*fitScale - 6`. En pantalla completa Minecraft usa **menos altura lógica** (1920×1080 con
   `guiScale` automático = 4 ⇒ área lógica **480×270**): `270 < 274`, así que `fitScale` quedaba en 1 y el pie de la
   ventana se salía del área visible **exactamente 15 px** (270 vs 285 de borde inferior real). En ventana
   (940×570 ⇒ 470×285 lógicos) cabía por 5 px: de ahí que solo se viera mal en pantalla completa.
2. **Cada grupo de controles usaba un sistema de coordenadas distinto**: el marco/árbol/tooltips se dibujaban dentro
   de un `PoseStack` trasladado y escalado, pero los botones (`CustomSkillButton`, flechas de conjunto, flechas de
   página, etiquetas) se posicionaban en píxeles de pantalla mezclando `offset + diseño*fitScale` con tamaños **sin
   escalar** y `width/2` / `height-44` en crudo. Las flechas de página se pintaban 50 px **por encima** de la ventana
   (`guiTop - 50`); con pantalla completa quedaban fuera de la pantalla. El resultado: panel gigante/cortado y clics
   desalineados al cambiar de tamaño.

Ninguna de las dos causas se corrige cambiando la escala global de Minecraft ni la configuración de vídeo.

## 2. Clase y métodos responsables

- `client/gui/scrollableskillscreen/SkillScreen.java`: `init()`, `render()`, `renderInside()`, `renderTooltips()`,
  `addPowerButtons()`, `addSkillSetButtons()`, `addBackgroundButtons()`, `addThemeButtons()`,
  `renderSkillSetIndicator()`, `renderSkillButtonPressed()`, `renderBackgroundName()`, `renderWidgetName()`,
  `mouseClicked()`, `mouseDragged()`, `mouseReleased()`.

## 3. Fórmula y dimensiones base

```
BASE_WIDTH  = WINDOW_WIDTH              = 304
BASE_HEIGHT = WINDOW_HEIGHT + INFO_SPACE = 248 + 26 = 274
SCREEN_MARGIN = 6         (márgenes de seguridad, unidades de diseño)
MAX_FIT_SCALE = 1.0       (nunca se agranda por encima del tamaño base)

fitScale = min(MAX_FIT_SCALE,
               (width  - 2*SCREEN_MARGIN) / BASE_WIDTH,
               (height - 2*SCREEN_MARGIN) / BASE_HEIGHT)
offsetLeft = round((width  - BASE_WIDTH  * fitScale) / 2)
offsetTop  = round((height - BASE_HEIGHT * fitScale) / 2)
```

Todo el diseño (marco, árbol, conexiones, pestañas, textos, tooltips, barra inferior, botones de poder, flechas ◀ ▶,
indicadores y el icono que se arrastra) se dibuja en **unidades de diseño** dentro de **una única** transformación
`translate(offset) · scale(fitScale)`; los widgets se crean también en unidades de diseño.

## 4. Sincronización renderizado ↔ interacción

- `localX(screenX) = (screenX - offsetLeft) / fitScale`, `localY` igual: conversión inversa exacta de la transformación.
- Tabs y nodos se detectan con esas coordenadas locales (igual que antes).
- Los widgets (`super.render`, `super.mouseClicked`, `super.mouseReleased`) se ejecutan ahora **dentro de la misma
  transformación** y reciben el cursor convertido a diseño, así que su hover y sus clics coinciden con lo dibujado.
  Los aciertos de los botones de poder en `mouseReleased` usan `localX/localY`.
- El icono arrastrado se dibuja dentro de la transformación (antes se dibujaba en píxeles con coordenadas mezcladas).
- `addPowerButtons()` elimina los botones anteriores antes de recrearlos: al redimensionar o reasignar no se acumulan
  widgets en posiciones viejas.

## 5. Resultados por resolución (cliente real 1.21.1 NeoForge)

Validación con cliente real, mundo plano desechable (`build/water-escape-lab/skills-client`), pantalla abierta y
cambiada de tamaño **sin cerrarla**. `guiScale` en automático (0). Capturas en
`build/water-escape-lab/skills-client/shots/`.

| Caso | Ventana física | Área lógica | guiScale | fitScale | offset | Panel | ¿Cabe? |
|---|---|---|---|---|---|---|---|
| Ventana 940×570 | 940×570 | 470×285 | 2 | 0,9964 | (84,6) | 302,9×273,0 | **sí** (borde inf. 279 ≤ 285) |
| Ventana 1280×720 | 1280×720 | 427×240 | 3 | 0,8321 | (87,6) | 253,0×228,0 | **sí** (234 ≤ 240) |
| Ventana baja 900×520 | 900×520 | 450×260 | 2 | 0,9051 | (87,6) | 275,2×248,0 | **sí** (254 ≤ 260) |
| **Pantalla completa** | 1920×1080 | **480×270** | 4 | **0,9416** | (97,6) | 286,2×258,0 | **sí** (264 ≤ 270) |
| Volver a ventana tras fullscreen | 1280×720 | 450×260 | 2 | 0,9051 | (87,6) | 275,2×248,0 | **sí** (254 ≤ 260) |

Antes, con la fórmula vieja, la pantalla completa (480×270 lógicos) daba `fitScale = 1,0`, `offsetTop = 11` y borde
inferior **285 > 270** ⇒ recorte de 15 px (y flechas de página en y = −39).

## 6. Capturas comparativas

| Captura | SHA-256 |
|---|---|
| `shots/fullscreen.png` (1920×1080, lógica 480×270) | `919A4533F9FCCEECFBB8C3EDFEC695515AB0CD4A5CE16A01D95CAD43EB19BE31` |
| `shots/windowed_940x570.png` | `2ECA56BAE77E80F5A473E893251329ECF1DE36667356014FB35563121353B82C` |
| `shots/windowed_1280x720.png` | `913A4BEDF58111983CC12F8CDB9AFBA2F39EFAC0E9D2CC255B46C5F375F157DC` |
| `shots/windowed_900x520.png` | `15E65A7F9A01FBEB2FC845F6ABE391D90C5B99FC17061AD694E03A43409554A3` |
| `shots/windowed_after_fullscreen.png` | `B88400744B945AC31F3276B8068668BF6D3E34F10E46592D25D4D80349C3B435` |

En las cinco capturas el marco completo, la fila de botones de poder, "Set 1/3" y las flechas ◀ ▶ quedan dentro de la
pantalla, con márgenes y la misma composición relativa.

## 7. Regresiones comprobadas

- **Pestañas superiores:** test automático `TAB_TEST`: se localiza un punto del selector de otra pestaña en
  coordenadas de diseño (201, 7), se convierte a pantalla (284,3; 13,0) con `offset+scale` y se envía `mouseClicked`:
  **el tab seleccionado cambia** (`cambió=true`) y la captura posterior muestra el árbol de la nueva pestaña.
- **Selección/controles inferiores:** `CLICK_TEST` sobre el primer botón de poder: centro de diseño (141,219,20×20)
  → pantalla (234,4; 234,2) → `focusedBefore=false`, `focusedAfter=true`, `handled=true`: el clic cae en el widget.
- **Tooltips:** el cursor se coloca sobre un nodo visible (diseño 90,0) con la conversión de coordenadas; el
  renderizado de tooltips no cambió salvo que ahora comparte la transformación (misma fórmula `localX/localY`).
- **Cambio de tamaño con la interfaz abierta:** las cinco fases se ejecutaron sin cerrar la pantalla.
- **Puntos/niveles/persistencia:** no se modificó ninguna regla de compra, desbloqueo, sincronización ni
  persistencia; solo el layout.

## 8. Compilación y pruebas

| Prueba | Resultado |
|---|---|
| `compileJava compileTestJava` | **PASS** (16 s) |
| `AdvanceUnderFirePolicyTest` (regresión del cambio pendiente previo) | **PASS (19)** |
| `python tools/lint_aldea.py --strict` | **PASS** |
| `git diff --check` | **PASS** |
| Cliente real con probe (5 capturas + clicks + pestañas) | **PASS** (2 min 10 s) |

## 9. Limitaciones

- El cliente se automatizó con un probe inyectado solo en el build local (`build/water-escape-lab/skills-client`):
  abre la pantalla, redimensiona con GLFW, alterna pantalla completa y guarda PNG + métricas. No se versiona.
- No se simuló el **arrastre** de una skill hasta un botón de poder ni tooltips con el ratón real pausado; el clic y
  el cambio de pestaña sí están verificados con coordenadas reales.
- El mundo y las capturas son de laboratorio (desechables); el guardado del jugador no se tocó.

## 10. Estado Git (sin commit ni push, por instrucción)

`git status --short` conserva **todos los cambios pendientes previos** (persecución del zombi de 30 bloques y sus
checkpoints) y añade solo `SkillScreen.java` de esta tarea:

```
 M src/main/java/com/chipoodle/devilrpg/client/gui/scrollableskillscreen/SkillScreen.java
 M src/main/java/com/chipoodle/devilrpg/entity/AggressiveZombieEntity.java
 M src/main/java/com/chipoodle/devilrpg/entity/nav/AdvanceUnderFirePolicy.java
 M src/test/java/com/chipoodle/devilrpg/entity/nav/AdvanceUnderFirePolicyTest.java
 M docs/CONTINUAR.md, docs/PENDIENTE.md, docs/autonomous-village/{CONTINUAR,NEXT-SESSION}.md
?? docs/autonomous-village/2026-12-01-WORLD-ZOMBIE-30-BLOCK-PURSUIT.md
?? docs/2026-12-01-SKILLS-SCREEN-RESPONSIVE-SCALING.md
```

No se ejecutó `git reset/clean/stash` ni ninguna operación destructiva; no hay commit ni push.

## 11. Regresión posterior: el icono arrastrado se separaba del cursor

### Causa raíz demostrada

El escalado responsive metió el dibujo del fantasma dentro de la transformación de la ventana (unidades de diseño),
pero `mouseDragged()` seguía guardando la posición con la fórmula anterior adaptada a medias:

```java
posicionMouseX = localX(mouseX) - SkillWidget.FRAME_SIZE / 2.0D;   // diseño, SIN descontar el nodo
```

`SkillWidget.drawButton(gui, x, y)` no dibuja en `x`, sino en **`this.x + x`** (la posición del nodo dentro del
árbol). Antes del responsive funcionaba porque el fantasma se dibujaba **fuera** del pose y `mouseX` era píxel de
pantalla: `posX = this.x + (mouseX - this.x - FRAME/2) = mouseX - FRAME/2` (se compensaba el nodo a mano). Al pasar el
dibujo dentro del pose y conservar `localX(mouseX) - FRAME/2`, el origen dibujado quedaba en
`nodo.x + localMouse - FRAME/2`: **desplazado exactamente por la posición del nodo (abajo y a la derecha)**, que es
el síntoma reportado. No era doble escala ni coordenadas físicas: era el **punto de agarre/origen del nodo perdido**.

### Corrección

Un único espacio de diseño durante todo el ciclo:

1. **Inicio:** al empezar el arrastre se registra el agarre =
   `cursor_diseño − (TAB_X + scrollX + nodo.x, TAB_Y + scrollY + nodo.y)` (origen real del icono en el árbol).
2. **Movimiento:** `posicionMouseX = localX(mouseX) − agarreX − nodo.x`;
   con eso `drawButton` dibuja en `nodo.x + posicionMouseX = cursor_diseño − agarreX` ⇒ el icono conserva el punto de
   agarre y no salta (el `nodo.x` se cancela).
3. **Render:** el fantasma se pinta dentro de la transformación responsive, sin volver a sumar `offsetLeft/Top` ni
   multiplicar por `fitScale`.
4. **Liberación:** `mouseReleased` convierte a diseño (ya lo hacía) y usa ese mismo espacio para el acierto en la
   ranura (`isInside`); después limpia `draggedSkillWidget`/`isDraggingToPowerButton`.

Campos nuevos: `dragGrabOffsetX/Y`. Métodos: `mouseDragged()` (captura del agarre y posición del fantasma) y
`renderSkillButtonPressed()` (sin cambios: ya dibuja dentro del pose).

### Validación con cliente real (ventana 940×570 y pantalla completa)

Probe de laboratorio (no versionado) que simula el flujo real (`mouseClicked` → `mouseDragged` → `mouseReleased`) y
compara el origen dibujado del fantasma con el icono original:

| Comprobación | Ventana 940×570 | Pantalla completa (lógica 480×270) |
|---|---|---|
| Sin salto inicial (fantasma sobre el icono, delta ≤ 0,5 px de diseño) | PASS | PASS |
| Movimiento horizontal +40 → delta exacto | PASS | PASS |
| Movimiento vertical +30 → delta exacto | PASS | PASS |
| Movimiento diagonal (+25,+15) → sin deriva | PASS | PASS |
| Icono bajo el cursor: `ghost = cursor − agarre` (agarre 15,12) | PASS (`199,5;98,5` con cursor `216;112`) | PASS |
| Agarre desde esquina sin salto | PASS | PASS |
| Soltar fuera no cambia asignación y limpia estado | PASS | PASS |
| Soltar en ranura válida asigna (`POWER1 → MANA_BERRY`) y limpia estado | PASS | PASS |

Capturas durante el arrastre activo (fantasma semitransparente junto al cursor y ranura POWER1 con la skill):

| Archivo | SHA-256 |
|---|---|
| `shots/drag_windowed_940x570.png` | `6F12E81512DB41B0487D3830A39375B35CAB42786E36A7590EFD1906932860DF` |
| `shots/drag_fullscreen.png` | `710E407D76F08D82F1C27A3B77F616C61F6DC2A159198BF14AE01A68F2679EBD` |
| `metrics` (`drag-metrics.txt`) | `5BFD8C3DD96242D12EB6B3BC4DC6AC686FCB946575980741FE723D49B6A95E18` |

Regresión responsive en la misma sesión: `LAYOUT` PASS en 940×570, 1280×720, pantalla completa y vuelta a ventana
(panel dentro del área, `scale` y offsets recalculados en cada `init()`).

Compilación `compileJava compileTestJava` PASS; `AdvanceUnderFirePolicyTest` 19 PASS; lint y `git diff --check` PASS.