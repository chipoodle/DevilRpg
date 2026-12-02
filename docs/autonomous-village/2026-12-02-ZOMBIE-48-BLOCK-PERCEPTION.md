# ZOMBI DEL MUNDO — PERCEPCIÓN Y PERSECUCIÓN A 48 BLOQUES (02-dic-2026)

**Rama:** `feature/autonomous-village` · **HEAD de partida:** `df85400b3943e6b2f0ee429becbb0fa89e10e916`.
Ampliación solicitada: detección **y** persecución del jugador a **48 bloques** para agresivos del mundo,
manteniendo la autoridad de navegación del asedio y sin conocimiento omnisciente.

## 1. Causa raíz (no era solo la constante)

Se encontraron **tres límites ocultos** además del valor 30/900:

1. **Límite nominal de 30.** `WORLD_PURSUIT_LEASH = 30.0` / `…_SQR = 900.0` en `AdvanceUnderFirePolicy`, y
   `VigilanciaDelJugadorGoal` escaneaba con ese mismo radio.
2. **El objetivo se soltaba al instante (goal de un solo tick).** `VigilanciaDelJugadorGoal.canContinueToUse()`
   devolvía `false`; `TargetGoal.stop()` hace `setTarget(null)`, así que el zombi **adquiría y perdía el objetivo
   inmediatamente**: medido `adq=41` y un tick después `target=false`, `nav=IDLE`, sin moverse. Por eso el
   comportamiento parecía depender de que el jugador se acercara: solo funcionaba si el objetivo se refrescaba de
   forma continua por proximidad. Corregido: el goal sigue vivo mientras el objetivo sea un jugador, revalida la
   línea de visión cada 5 ticks y solo se detiene cuando caduca la memoria de última posición vista.
3. **Límite del planificador local del `NavExecutor`.** Un objetivo directo a 35/45/48 bloques dejaba al ejecutor en
   `PLANNING` de forma indefinida (el A* local trabaja con presupuesto acotado de 900 expansiones; a 15 bloques sí
   planificaba y movía, medido 14,6 → 9,3). Medido en cliente real: a 35/45/48 `nav=PLANNING`, desplazamiento 0.
   **Corregido en `PursueTargetGoal.chooseDestination`:** si el objetivo está a más de 12 bloques se entrega al
   `NavExecutor` un **waypoint intermedio a ~12 bloques en dirección al objetivo**, refrescado cada 20 ticks. El
   ejecutor sigue siendo la **única autoridad** de movimiento (sigue planificando y decidiendo terreno); no se
   teletransporta, no se cambia la velocidad, no se crean patrullas ni órdenes globales.
4. **El filtro de detección no comprobaba la distancia real** (solo el AABB inflado, cuyas esquinas superan el radio
   nominal). Se añadió `distanceToSqr(jugador) <= alcance²`, de modo que 49 bloques queda fuera.
5. **La persecución seguía la posición REAL del jugador aunque estuviera oculto** (objetivo = `target.blockPosition()`
   y flanqueo con su posición). Se añadió **memoria de última posición vista** con caducidad de 120 ticks:
   - solo se actualiza con `hasLineOfSight` real (`registrarJugadorVisto`);
   - al perder la vista se persigue la última posición conocida, no la real;
   - la mirada también va a la última posición vista (no atraviesa muros);
   - al caducar la memoria se olvida y se suelta el objetivo (`recuerdaAlJugador`/`olvidarJugador`).
   La bola roja ya exigía línea de visión (`isInFireballRange`), no se tocó.

`FOLLOW_RANGE` del mob es **96** (no limita), y el goal heredado de jugador se había retirado antes: no queda límite
de 16/24/30.

## 2. Archivos modificados

- `src/main/java/com/chipoodle/devilrpg/entity/nav/AdvanceUnderFirePolicy.java`:
  `WORLD_PURSUIT_LEASH = 48.0`, `WORLD_PURSUIT_LEASH_SQR = 2304.0`.
- `src/main/java/com/chipoodle/devilrpg/entity/AggressiveZombieEntity.java`:
  - `VigilanciaDelJugadorGoal`: radio 48 mundo / `FOLLOW_RANGE` asedio, filtro de distancia real, `canContinueToUse`
    con revalidación de LOS y memoria (en lugar de soltar el objetivo), comentarios actualizados.
  - Memoria de última vista: `TICKS_MEMORIA_DE_JUGADOR = 120`, `registrarJugadorVisto`, `recuerdaAlJugador`,
    `ultimaPosicionDelJugador`, `olvidarJugador`.
  - `PursueTargetGoal`: destino del jugador = posición visible o última vista; waypoints intermedios para objetivos
    a más de 12 bloques; mirada a la última posición vista cuando no hay LOS; flanqueo solo con objetivo visible.
- `src/test/java/com/chipoodle/devilrpg/entity/nav/AdvanceUnderFirePolicyTest.java`: 21 aserciones
  (30→48, 35/45/48 persiguen, 49 no, asedio sin cambios).

## 3. Evidencia runtime con CLIENTE REAL y jugador real (no FakePlayer)

Mundo plano desechable, servidor integrado, jugador **completamente inmóvil** (sin input) durante la fase principal.
Probe de laboratorio (`Zombie48Probe`, no versionado) sobre el cliente 1.21.1 NeoForge.

| Escenario | Medición |
|---|---|
| Jugador inmóvil; zombi a 35 | adquirido en tick 57; desplazado ≥2 bloques en tick 200; `d 35→28,4`, `nav=TRAVERSING` con waypoint `(24,-60,-4)` |
| Jugador inmóvil; zombi a 45 | adquirido en tick 74; primer movimiento en tick 91 |
| Jugador inmóvil; zombi a 48 | adquirido en tick 86; primer movimiento en tick 103 |
| Jugador inmóvil; zombi a 49 | **sin objetivo** y sin movimiento (fuera de alcance) |
| Bola roja persiguiendo | disparo con `d=14,7`; 50 ticks después `d=9,3` (sigue avanzando mientras dispara) |
| Varios zombis (4 a ~38) | **4/4 adquiridos y 4/4 movidos** (sin órdenes globales) |
| Pierde línea de visión (muro) | conserva objetivo y `ultimaVista=(5,-60,-4)`; el jugador camina oculto a `(5,-60,-9)` (5 bloques) y la última vista **no cambia** (sin omnisciencia) |
| Memoria agotada | objetivo soltado en el tick 501, `olvidado=true` |
| Jugador se movió de verdad | sí (input real de teclado, posición cambió) |

**Criterio de aceptación cumplido:** jugador inmóvil a 45 bloques → el zombi lo detecta visualmente y comienza a
aproximarse por iniciativa propia; mantiene la persecución mientras dispara.

## 4. Regresión de asedio

`RAID48` (servidor desechable, 8 asaltantes reales con misión de aldea): **PASS** —
distancia mínima al núcleo **69 → 19** en 600 ticks, 8 vivos, `NavExecutor` seguía siendo la autoridad del movimiento.

## 5. Compilación y pruebas

| Prueba | Resultado |
|---|---|
| `compileJava compileTestJava` | **PASS** (14 s) |
| `AdvanceUnderFirePolicyTest` | **PASS (21 aserciones)** |
| `Zombie48Probe` (cliente real) | **PASS 13/13 checks** (501 ticks de escenario) |
| `RAID48` (asedio) | **PASS** (69→19, 8 vivos) |
| `tools/lint_aldea.py --strict`, `git diff --check` | **PASS** |

## 6. Evidencia y hashes

| Archivo | SHA-256 |
|---|---|
| `build/water-escape-lab/skills-client/zombie48-metrics.txt` | `AD358C92ECD9067C67D2F6EC61A38595AD6B1A1C748592427FEF8823FE727D38` |
| `build/water-escape-lab/mission-close-20261201/evidence/raid48-result.txt` | `5F9C195C0444E5A1262B003B2635C86C238E57A318FA1CA856FCF6B631AAFA84` |

## 7. Limitaciones

- Un solo jugador conectado en servidor integrado; no se probó multijugador dedicado con varios clientes.
- Tiempos de adquisición (0,9–2,3 s) incluyen el intervalo de búsqueda de 10 ticks y el arranque del escenario; el
  registro demuestra que el jugador **no se movió** antes de ser adquirido.
- No se hicieron capturas visuales del arrastre/persecución (la evidencia es de estado y posiciones medidas); el
  cliente real sí ejecutó el escenario completo.
- Los waypoints intermedios son un destino de navegación: el ejecutor sigue planificando (no se altera su autoridad
  ni su presupuesto); no son teletransportes ni cambios de velocidad.

## 8. Estado Git (sin commit ni push, por instrucción)

Se preservan los cambios pendientes anteriores (persecución de 30 bloques, Skills UI responsive, arrastre y
checkpoints) y se añaden los de esta tarea:

```
 M src/main/java/com/chipoodle/devilrpg/entity/AggressiveZombieEntity.java
 M src/main/java/com/chipoodle/devilrpg/entity/nav/AdvanceUnderFirePolicy.java
 M src/test/java/com/chipoodle/devilrpg/entity/nav/AdvanceUnderFirePolicyTest.java
 M src/main/java/com/chipoodle/devilrpg/client/gui/scrollableskillscreen/SkillScreen.java
 M docs/CONTINUAR.md, docs/PENDIENTE.md, docs/autonomous-village/{CONTINUAR,NEXT-SESSION}.md
?? docs/autonomous-village/2026-12-02-ZOMBIE-48-BLOCK-PERCEPTION.md
?? docs/autonomous-village/2026-12-01-WORLD-ZOMBIE-30-BLOCK-PURSUIT.md
?? docs/2026-12-01-SKILLS-SCREEN-RESPONSIVE-SCALING.md
```

No se usó `git reset/clean/stash` ni ninguna operación destructiva; **no hay commit ni push**.
