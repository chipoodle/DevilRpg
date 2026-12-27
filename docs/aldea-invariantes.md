> **ARCHIVO HISTÓRICO — NO VIGENTE (21-dic-2026).** Las invariantes y el lint de aldeas corresponden al sistema autónomo retirado del juego activo. No ejecutar como gate funcional ni usar para reintroducir el sistema. Consultar [ESTADO-ACTUAL.md](ESTADO-ACTUAL.md). Se conserva como registro histórico.

# Aldea: invariantes y lista de consecuencias

Este documento existe por una razón concreta: **casi todos los bugs que reportó el jugador en la aldea fueron
una sola clase** (una altura que no era el nivel del pueblo) y, peor, varios salieron de arreglar el síntoma donde apuntaba el
informe en vez de arreglar la **invariante** y barrer el resto del código. Cada regla de aquí abajo está escrita
después de un bug **medido en juego**, con la evidencia, para que no vuelva.

En cada cambio en `world/Village*` o en los goals de aldeano hay que:

1. repasar la **lista de consecuencias** (§2), y
2. pasar el lint (`python tools/lint_aldea.py --strict`), que vigila las invariantes de §1.

---

## 1. Invariantes

> **Antes de tocar nada de la aldea, lee `docs/aldea-estados.md`**: ahí está la **máquina de estados** de una aldea
> (generada → avisada → descubierta → asediada → sellada / caída), **quién** cambia cada estado, **en qué línea del
> código** vive y **qué línea deja en el log**. Existe por el caso de la aldea "abandonada" (I86): costó una tarde
> reconstruir por qué había caído, cuando tenía que haber sido un minuto de búsqueda en el log.

> **Ojo con los números**: el lint (`tools/lint_aldea.py`) numera sus reglas **por su cuenta** y no coinciden con las
> de esta sección. La correspondencia, para que un aviso `I6 VillagerX.java:12` no se busque en la regla equivocada:
>
> | Lint | Qué vigila | Invariante |
> |---|---|---|
> | I1 | la Y del centro → `cotaDeLaPlaza` | I1 |
> | I2 | distancias horizontales (`dx*dx + dz*dz`) | I2 |
> | I3 | atascado = no acercarse (`stuckTicks++` sin progreso) | I3 |
> | I4 | tamaño de parcela a mano (`9`, `5`) | I4 |
> | I5 | medidas del kiosco a mano | I4 |
> | I6 | `getNavigation().moveTo` | I5 |
> | I7 | `parcelasDe(center)` sin el nivel del pueblo | I1 |
> | I8 | `setBlock`/`destroyBlock`/`colocar` en el latido | I6 |
> | I9 | construcción nueva sin subir `CURRENT_LAYOUT` | I7 |
> | I10 | nivelar la huella de una **parcela** sin preguntar antes | I11 |
> | I11 | contar monstruos "dentro de la aldea" sin la **altura** | I12 |
> | I12 | farol **colgado del aire** (Y del farol en vez del apoyo) | I14 |
>
> I8, I9 y I10 de esta sección (abajo) **no tienen regla en el lint**: se vigilan a mano. **I22** (los portones del
> anexo y el rebaño que vuelve) tampoco: nació después del lint y se comprueba con la **auditoría del guardado**
> (`build/portones_todos_nw1.py`: el `FACING` de cada puerta de valla contra la valla que la rodea). **I26** (el
> hueco de subida al desván se mide con el `maxUpStep` del juego) tampoco: la comprueba `build/taberna_subida.py`
> contra el guardado, escalón por escalón. **I30** (la escalera de la barraca: por dónde se entra, por dónde se sale
> y en qué celda va el hueco del forjado) tampoco: la comprueba `build/barraca_subida.py`, que además simula el
> reparador de la migración 59 celda a celda. **I27** (el agua no se rellena) tampoco: se comprueba contra el guardado
> con `build/lago_pesquera.py` y `build/lago_repara.py`. **I28** (la campana, en la celda central del kiosco) tampoco:
> se comprueba con `build/kiosco_dump.py`, que vuelca la huella del kiosco capa a capa. **I31** (ningún puesto de
> trabajo de aldeano que no sea de un oficio del pueblo) tampoco: es un barrido de bloques, y se comprueba contra el
> guardado con `build/barraca_mesa.py` y `build/barraca_mesa_repara.py`.

> **CONVENCIÓN DE ESTA ACTA** (revisión externa del 12-oct-2026). Cada entrada dice en qué punto está su arreglo:
> **[MEDIDO]** = hay un número delante (del registro del jugador o del arnés) · **[PENDIENTE DE VERIFICAR]** = el código está
> puesto pero **falta comprobarlo en la partida** (p. ej. I379). Y **las líneas son las de la fecha de la entrada**: los números
> de línea **se desplazan** con cada cambio, así que **antes de tocar hay que verificar la línea actual del fichero** (y, si no
> cuadra, **abortar sin tocar nada**, que es lo que hacen los scripts de `.migration-tools/`).

### A8-F03 · CERRADA: un objetivo TALAR inválido no se autoriza (10-nov-2026)

**Clasificación: [MEDIDO]** — campaña runtime post-fix con cinco escenarios PASS (C1, C2, C3,
portón válido y portón negativo) más `compileJava`, lint, diff y los tres grupos de navegación.
Evidencia completa en `docs/autonomous-village/A8-F03-FRESH-SESSION-EXECUTION.md` §14; los FAIL
de C1/C2 de las §§3–4 se conservan como historia medida del defecto.

**Invariante:** el predicado autoritativo de un objetivo TALAR es
`TalarStepPlanner.isValidTalarTarget()` (`BlockTags.LOGS`). Un `Step(null)` **no** puede caer al
`target` anterior: si el objetivo ya no es un tronco, el Goal lo abandona por el ciclo normal
(parar navegación, liberar el lease, marcar punto fallido, `target=null`, `SCOUTING`) y el
siguiente ciclo elige un sucesor válido. `navegar()` valida justo antes de
`ForestryNavigationGateway.moveTo()` y `syncNavigationLease()` no adquiere ni renueva un lease
TALAR inválido. No aplica a ENTREGAR (sigue legacy), ni a la geometría del portón, ni a NBT.

### A0 · CORREGIDA Y CERRADA POR CONFIRMACIÓN DEL DUEÑO (13-oct-2026)

**Clasificación: [CONFIRMADO POR EL DUEÑO]** — no es una medida de esta acta. El propietario del proyecto confirma que
**A0 (el salto con carga del oso y el ensillarlo) está corregido y ya no presenta problemas**.

**Qué se apoya en evidencia previa, y qué no.** Lo único que cambia aquí es el **estado de la tarea**, no los números:

- **I384 [MEDIDO]** sigue siendo el último dato del salto obtenido con jugador de verdad: **`carga=0.0` siempre**,
  `isJumping=false`, `dy=0.0` → el input de salto no llegaba al oso. Esa medida es **anterior** a esta confirmación y
  **no se repite ni se sustituye** aquí.
- **I385 [RETIRADO]** («salto al pulsar», revertido): se conserva como está; la carga del caballo **sí sirve** y el
  arreglo correcto es hacer que la carga **llegue**.
- **I386 [MEDIDO]/[CONFIRMADO POR EL DUEÑO]** (`HORSE_LAND` de las caídas reimplementado sin sonido de caballo, con el
  daño mantenido; el jugador ya lo dio por bueno) e **I382 [MEDIDO]** (los cuatro sonidos de monta pasan a ser del oso
  blanco) quedan **intactos**.
- **NO hay en esta acta ninguna medida nueva e independiente de la corrección de A0** (ni ensayo con jugador real, ni
  traza de `carga`/`dy`, ni corrida de arnés posterior a este cierre). No se inventa ninguna: la confirmación es **del
  dueño**.

**Consecuencia en la cola** (`docs/CONTINUAR.md`): A0 sale de la cola activa y pasa a **cerrada**; la siguiente tarea
activa queda **A2 — que los asaltantes lleguen al centro** (medido: entran 9, al centro 0). El orden anterior de las
notas históricas («A1 antes de A0 y A2», `docs/CONTINUAR.md` L563/L631/L680) **se conserva tal cual** como registro de
lo decidido entonces; el orden vigente es el de la sección «Cola vigente». **La limitación de A1 sobre el arma visible
en cliente no se toca.**

### I386 · EL "GALOPE" AL ANDAR EL OSO: era `HORSE_LAND` de las CAÍDAS (leído en la fuente, no supuesto)

**Reportado** ✗: *«todavía se escucha el galope de caballo cuando anda el oso»*. **Medido en la fuente de vanilla** ✓ (saqué
`AbstractHorse.java` del **jar de fuentes** `neoforge-21.1.249-sources.jar` ✓, en vez de suponer ✗): el paso de caballo vive en
`playStepSound` (L396-417: `HORSE_STEP_WOOD` L409/L412 y `HORSE_STEP` L414) y el galope en `playGallopSound` (L427-429:
`HORSE_GALLOP`) — y **el oso ya sobrescribe los dos** ✓ (`SoulBear` L518 ✓ `POLAR_BEAR_STEP`, y I382 ✓). Lo que **no** estaba
sobrescrito es **`causeFallDamage`** (L307-325 ✓), que toca **`HORSE_LAND`** en cuanto la caída pasa de **un bloque** ✓ → y
andando por la aldea (escalones, bancales) eso es continuo ✓✓. **Arreglo**: se reimplementa la caída **igual que vanilla**
(`calculateFallDamage` ✓, `hurt` ✓, daño a los pasajeros ✓, `playBlockFallSound` ✓) **sin `HORSE_LAND`** ✓ — **el daño se
mantiene** ✓. *Medida*: al andar el oso **no** debe sonar a caballo ✓ (lo confirma el jugador: *«ya funciona el oso»* ✓).

### I385 · **RETIRADO** · «salto al pulsar» (no era lo que había que hacer)

Lo puse ✓ y el jugador lo corrigió con razón ✓: *«¿para qué sirve la carga? debe servir para algo»* ✓. La carga del caballo
**sí sirve** ✓ (`AbstractHorse` L117 `playerJumpPendingScale` ✓, L404 `canGallop` ✓: cuanto más se mantiene, más alto salta ✓).
**Retirado con `git revert`** ✓ y el arreglo correcto es **hacer que la carga LLEGUE** ✗→✓ (siguiente: ensillar; ver I384 ✓).

### I384 · TRAZA DE LA CARGA DEL SALTO: **medido con jugador de verdad** (`SoulBear`, `aiStep` tras `boolean mounted = …`)

**Medido en su partida** ✓ (9 muestras, montado ✓): **`carga=0.0` SIEMPRE** ✗, `isJumping=false` ✗, `dy=0.0` ✗ → **el input de
salto no le llega al oso** ✓✓: el salto **con carga** del caballo de 1.21 nunca se carga ✓. *Traza*: cada 20 ticks mientras va
montado, con `carga`, `isJumping`, `dy` y `enSuelo` ✓ (`c43930c` ✓).

### I383 · SIMULACIÓN DEL OSO EN EL ARNÉS (herramienta, no se entrega)

En `src/main/java/com/chipoodle/devilrpg/debug/GuardHarness.java` ✓ (fuera de git ✓, I387 ✓): se **invoca el oso igual que la
skill** ✓ (`ModEntities.SOUL_BEAR.get().create(level, null, CENTRO, MobSpawnType.MOB_SUMMONED, true, true)` ✓, la firma real
copiada de `SkillSummonSoulBear` L89 ✓), se monta con el jugador falso y se le manda el salto ✓. **Dos cosas medidas con ella**
✓✓: **(1)** `updateLevel(pega)` **peta** ✗✓ (`RuntimeException`: es el camino de la skill y pide la **capacidad** del jugador,
que un `FakePlayer` **no tiene** ✗); **(2)** con el oso invocado: `carga=0.0` ✓, `isJumping=true` (el encabritado **se puede
marcar** ✓), y su `y` se quedó en **64.0 durante 200 ticks** con `dy=-0.0784` (**gravedad pura** ✓) → **se encabrita y no
levanta** ✓✓. **Límite medido** ✗: en el arnés el `FakePlayer` **no se queda montado** (`montado=false` ✓), así que la carga
solo se puede medir con un jugador de verdad ✓ (por eso I384 ✓).

### I382 · LOS CUATRO SONIDOS DE MONTA DEL OSO (los que el caballo de 1.21 SÍ pide)

**Comparado con `migration_1.19.3`** ✓ (como pidió el jugador ✓): los **seis** sonidos del fichero son **idénticos** ✓
(`POLAR_BEAR_AMBIENT/HURT/DEATH/STEP/WARNING` ✓ y `HORSE_ARMOR` al poner armadura ✓) → **en el fichero no se perdió ninguno** ✗.
Lo que suena a caballo es lo **heredado** ✓, y eso **sí** cambió ✓: el caballo de 1.21 pide `getEatingSound` ✓, `getAngrySound` ✓,
`playGallopSound` ✓ y `getAmbientStandSound` ✓ (el de 1.19 no ✓) → **sobrescritos con el oso blanco** ✓ (firmas sacadas con
`javap` del jar `neoforge-21.1.249-merged.jar` ✓, **no inventadas** ✗) ✓.

### I380 / I381 · **RETIRADOS** · el «sentarse» del oso: **lo inventé yo** ✗

Auditoría del jugador, con razón ✓: *«JAMÁS te pedí que el soulbear pudiese sentarse, eso tú lo inventaste»* ✓. Lo que él pidió
era **el salto montado** ✓ y **quitar los sonidos de caballo** ✓. **Retirados los dos con `git revert`** ✓ (`bf36386`, `4d51b1f` ✓)
y **comprobado** que no queda ni una línea ✓.

### I379 · LOS ASALTANTES VAN PRIMERO A POR EL JUGADOR Y SUS MINIONS (`AggressiveZombieEntity` L1015 y L1027)

**Estaba al revés** ✗✓: el objetivo de los **aldeanos** tenía prioridad **0** (la más alta ✓) y el del **jugador** la **1** ✓ →
iban **primero a por los aldeanos** ✗. En Minecraft el número **menor** se prueba antes ✓. **Arreglo**: jugador (y sus minions,
que van en el goal de al lado ✓) = **0** ✓, aldeanos = **2** ✓. Si mueren los aldeanos, **la aldea cae** ✓ (eso se queda ✓, por
decisión del jugador ✓). **Pendiente de verificar con un asedio real** ✗.

### I378 · UNA ALDEA CAÍDA NO VUELVE A SER ASEDIADA (`VillageManager.startWorldSiege`, L1897)

**Contradicción señalada por el jugador** ✓✓: *«si ya había caído, ¿por qué entonces reinició el asedio?»* — y tenía razón ✓.
El asedio **clásico** ya comprobaba `isFallen` ✓ (de ahí el aviso *«NO arranca: su asedio ya consta como resuelto»* ✓), pero la
**horda del mundo** entraba por `startWorldSiege` **sin mirar** si la aldea estaba caída ✗✓ → a una aldea ya caída (derrota
**definitiva** ✓, `isFallen`, ver L1000 ✓) le seguían llegando hordas de **23** enemigos ✓. **Arreglo**: se rechaza si ya cayó ✓
o si ya tiene horda en curso ✓ (no se apilan ✓), con traza ✓.

### I377 · LA CAMA DE LOS TEJADOS SIN LUZ NI VECINOS (`VillageGenerator`, borrado de `quitarCamasPorEncimaDeLosTejados`)

Se vio al poner la guarda de I376 ✓: ese borrado usaba **`Block.UPDATE_ALL`** ✓ — **la misma cascada** que corté en I372 ✓ pero
por **otra línea** ✓ (mis cuatro de entonces no la incluían ✗). Ahora `Block.UPDATE_CLIENTS` ✓ con la excepción `lint:ok I9`
**en la misma línea** ✓ (el lint me paró **dos** intentos antes ✓: uno tocó dos líneas por heurística y **una era construcción**
✓; el otro no llevaba la excepción ✓; los dos se **restauraron sin daño** ✓).

### I376 · NO SE QUITA UNA CAMA CON ALGUIEN DENTRO (`quitarMitadesDeCamaHuerfanas` y `quitarCamasPorEncimaDeLosTejados`)

**Reportado** ✗: *«un granjero sale huyendo de un enemigo y sale flotando de su cama el otro granjero mientras está dormido»*
(con captura: Eufemia e Isidoro, granjeros, **huyendo** ✓). **Causa** ✗✓: mis barridos de camas quitaban una cama **sin mirar si
había alguien durmiendo dentro** → el juego **expulsa** al aldeano y aparece **flotando** ✓. **Arreglo**: antes de quitar una
cama se comprueba que **no haya ninguna entidad viva** en esa celda ✓ (`getEntitiesOfClass(LivingEntity, AABB(p))` ✓). El
barrido sigue limpiando las **vacías** ✓ (el reporte original ✓), nunca con alguien dentro ✓.

### I375 · EL ASALTANTE NO CAVA MÁS DE 3 HACIA ABAJO (`AggressiveZombieEntity.cavarHaciaAbajo`, L956)

**Medido con el inspector (I360)** ✓ sobre su asedio de las **17:01-17:03** (8 asaltantes ✓): `CAVA hacia abajo` = **293** ✗
(lo **dominante** ✓), con picados a **y=51 y 52** (24 y 13 veces ✓) — **diez bloques por debajo del suelo del pueblo** (62/63 ✓)
—, `ABRE BRECHA` **0** ✗, `ENTRO en el recinto` **2 de 8** ✗, al centro **0** ✗, agotaron los 40 **0** ✓. **Causa** ✓: al objetivo
que se le da está a **y≈51** ✓ (un aldeano en la **mina**, o un centro guardado con la `y` vieja ✓), y la tolerancia de I361
solo evitaba el desnivel de **un** bloque ✗ → con **diez** se ponía a **cavar hacia abajo** ✓ y **nunca miraba la muralla** ✗✓.
**El asedio tiene que ENTRAR EN LA ALDEA, no perseguir a nadie por la mina** ✓ → **no se cava más de 3 hacia abajo** ✓.
*Medida (asedio siguiente, 17:33-17:38)* ✓✓: **`CAVA hacia abajo` desapareció** ✓ y pican a **63-67** (antes 51 ✓) → **entraron
9 de 23** (antes 2 ✓). **Pendiente**: que alguno **llegue al centro** ✗ (sigue en 0 ✓).

### I374 · 6,5 s DE RODEO Y, SI NO HAY PASO, **ROMPER O TREPAR AL AZAR** (diseño del jugador)

**Su definición** ✓: el asaltante camina hasta que algo le bloquea el paso ✓, **busca sortearlo 6-7 s** ✓ y, si no puede,
**rompe o trepa** ✓ — y **si las dos valen igual, elige al azar** ✓. **(1)** `BREAK_EVERY_TICKS` **60 → 130** (3 s → **6,5 s** ✓);
el rodeo ya existía ✓ (`RODEO_MULTIPLIER = 6` ✓, repath cada 20 ticks ✓, `IMPROVEMENT_THRESHOLD` ✓). **(2)** La elección de
herramienta iba en **orden fijo** ✗ (puente → escalera → cavar abajo ✓) → ahora se prueban **romper** y **trepar** en **orden
aleatorio** ✓ (`getRandom().nextBoolean()` ✓): si valen las dos, **moneda al aire** ✓; si solo vale una, **se usa esa** ✓. El
túnel sigue siendo el camino del **bloqueo grueso** ✓ y cavar hacia abajo queda de **último recurso** ✓.

### I373 · LA COTA SOLO SUBE SI EL AGUA ESTÁ A RAS (`VillageGenerator`, L317)

**Reportado** ✗ (en el mundo recuperado): *«la muralla tiene paredes enormes como de 20 metros de alto»* ✓. **Causa** ✗✓: mi
I304 subía la cota **por encima del agua sin límite** ✓ → en una aldea de **lago** la subía muchísimo ✓ → el pueblo se
reconstruía **sobre un pedestal** y el muro salía **altísimo** ✓✓. **Arreglo**: `aguaMasAlta - nivelVilla <= 2` ✓ (**charco
sí** ✓, **lago no** ✗ — para el lago ya está el camino de la isla flotante ✓). *Nota*: en un mundo **ya construido** el terreno
elevado **no se deshace** ✗ (por eso el jugador abre **partida nueva** ✓).

### I372 · MIS CUATRO BORRADOS, SIN RECALCULAR LUZ (la causa de que no carguen chunks ni salve)

`VillageGenerator` L8769 (troncos) ✓, L8821 (mitades de cama) ✓, L8962 (paso de compuertas) ✓ y L8977 (agua de encima del piso)
✓: pasan de **`flags 3`** (actualiza **vecinos y luz** ✓) a **`flags 2`** (solo al cliente ✓) con la excepción `lint:ok I9`
**en la misma línea** ✓. **Medido antes** ✗✓: con `flags 3`, **3.370 troncos** de golpe = 3.370 recálculos de luz ✓ → el tick se
satura ✓ → **los chunks no cargan y el guardado no termina** ✓✓ (exactamente lo que vio el jugador ✓). *Medida*: **el jugador
confirmó que los chunks cargan** ✓.

### I371 · TOPE DE TRABAJO EN LOS TRES BARRIDOS (`troncosBajoLaCota` y `quitarMitadesDeCamaHuerfanas`, 1500 columnas/pasada)

Los tres retrofits que reparan el mundo miran como mucho **1500-3000 columnas por pasada** ✓ (el del piso, I369 ✓) y siguen en
la siguiente (30 s después ✓): cada pasada toca **unas pocas decenas** de bloques ✓ en vez de **3.370** de golpe ✓✓. Es la vía
**segura**: **no** se tocan los flags de la construcción ✓ (el intento ancho los cambió en **57 sitios** ✗ y el lint lo paró ✓:
`I9 se añade CONSTRUCCIÓN` ✓), y el coste por pasada queda **acotado por construcción** ✓.

### I369 · TRABAJO ACOTADO POR PASADA (`VillageGenerator.ponerPisoDondeHayAgua`)

**El jugador tiene razón** ✓: hay que **reparar la causa**, no recuperar el mundo ✓. Aunque ya estaba a 30 s (I368 ✓), se le
pone **tope**: **3000 columnas miradas** por pasada ✓ (el resto, en la siguiente ✓). Así el coste de una pasada está acotado
**pase lo que pase** ✓✓ — que es lo que hace **estructuralmente imposible** el cuelgue ✓.

### I368 · EL CORTE DEL CUELGUE (era mío, y grave): 30 s y el agua sin vecinos

**(a)** `ponerPisoDondeHayAgua` ✓, `troncosBajoLaCota` ✓ y `quitarMitadesDeCamaHuerfanas` ✓ corrían **EN CADA LATIDO** ✗✓ y son
recorridos de **124×124 columnas** con varias consultas por celda ✓ (el del piso, **cinco vecinos por celda** ✓): demasiado
trabajo por tick ✓ → **el servidor dejó de responder y se quedó guardando** ✓✓ (reporte textual: *«de repente el terreno dejó de
generarse y ya no respondió más, al salirme se quedó salvando»* ✓). → Ahora van dentro de `if (level.getGameTime() % 600L == 0L)`
✓ (**cada 30 s** ✓): es una **reparación**, no una urgencia ✓. **(b)** la reparación devolvía **agua** con `flags 3` ✓ → el agua
**empieza a fluir** ✓ → **avalancha de actualizaciones** ✓ → ahora `flags 2` ✓ (sin avalancha ✓). *Medida*: **los chunks
cargan** ✓ (confirmado por el jugador ✓).

### I1 · Toda altura se mide con `cotaDeLaPlaza`, nunca con la Y del centro
El centro de una aldea viaja por todo el sistema (`ObjectiveTargets.targetOf`, `centroDe`) y **su Y no es la del
pueblo**: llega la del *spawn del jugador* (101 en la partida, con las aldeas a 62-75) o directamente **0** (en el
centro que se saca del plano). Con esa Y:
- el granjero buscaba los cultivos **30 bloques por encima del suelo** y no veía ninguno: daba vueltas y volvía a la
  despensa sin cosechar ("hay betabel y zanahoria y no los cosecha");
- el recolector no recogía nada (155 objetos tirados en una aldea);
- la comprobación "¿es muelle de la herrería?" buscaba en y=101 y no encontraba nada, así que **la herrería se
  reconstruía cada 10 s** (54 reconstrucciones seguidas en el log) y cada una **tiraba el botín de su cofre** al
  suelo (`Containers.dropContentsOnDestroy`): espadas, picos, armaduras, sillas de montar, diamantes.

**Regla:** la Y de cualquier cosa de la aldea (cultivos, cofres, composteros, puestos de trabajo, huecos, medidas de
bloques) sale de `VillageGenerator.cotaDeLaPlaza(level, center)`. Si hace falta un centro "con Y buena", se pide a
`VillageManager.centroDe` (que ya devuelve la **nivel del pueblo**) o se usa `parcelasDe(level, center)`.

### I2 · Las distancias "dentro de la aldea" son HORIZONTALES
La aldea es un **recinto en el plano XZ**. Midiendo en 3D, un aldeano a 30 bloques por encima del suelo cuenta como
"fuera de su pueblo" (el recolector se quedaba bloqueado en la puerta del goal) y un zombie dos bloques por encima
del suelo contaba como "no ha entrado" en el asedio, salvando la aldea de rebote.
**Regla:** `dx*dx + dz*dz` para "¿está dentro del radio?".
**Ojo (I12):** para un **monstruo** eso no basta: además tiene que estar **a la altura del pueblo**. La horizontal sola
metía en el pueblo a los monstruos de las **cuevas** de debajo (ver I12).

### I3 · Atascado = NO ACERCARSE (un contador de paciencia no cuenta los ticks de camino)
Los goals llevan `stuckTicks` y `canContinueToUse` se corta a `STUCK_LIMIT`. Contando **cada tick** mientras el
aldeano camina, el goal se rendía a los 120 ticks (6 s) aunque fuera avanzando: un viaje a la despensa (20-30
bloques) no lo terminaba **nunca** y el granjero se quedaba ciclado con la cosecha encima ("no sube al kiosco a
poner la cosecha").
**Regla:** se guarda la distancia más corta del viaje (`mejorDistancia`) y el contador solo sube cuando **no** se
acerca.

### I4 · Los tamaños y medidas compartidas son constantes, no números a mano
`PLOT_WIDTH`/`PLOT_DEPTH` los usan el generador **y** los goals (los goals tenían `dx < 9`, `dz < 5` escritos a
mano, así que al agrandar la parcela a 9x9 el granjero seguía mirando solo un trozo). El radio del kiosco se pide
con `kioscoRadio()`.
**Regla:** un número que usan dos sitios vive en un solo sitio y se expone.
> **Y LOS SITIOS TAMBIÉN** (el jugador lo preguntó al revisar el código: *"la constante `TRAZADO` no tiene la choza
> del pescador, ¿por qué?"*). `TRAZADO` es **la tabla de sitios que lee `trazado(center, i)`**, no un censo de la
> aldea: la **pesquera** (etapa G) se hizo con su **propia copia** de las coordenadas (`PESQUERA = {20, 44}`) y
> nunca entró en la tabla —y las **tres parcelas** estaban en las **dos** (`TRAZADO` *y* `FARM_PLOTS`), con las filas
> de la tabla sin que las leyera nadie—. Ahora el sitio de la pesquera vive **solo** en `TRAZADO[7]` (y `PESQUERA`
> lo lee), las filas muertas de las parcelas se quitaron, y el comentario de la tabla dice **dónde vive cada sitio
> que no está en ella** (`FARM_PLOTS`, `VillageStorage.OFFSET`, `ANEXO_DX`, `baseDeLaTaberna`, `PUNTOS_DE_LA_ARBOLEDA`),
> que es lo que evita que el siguiente lector caiga en la misma trampa. **No cambia ni un bloque del mundo**: los
> valores son los mismos.

### I5 · El aldeano camina POR EL CEREBRO
Los aldeanos son mobs de cerebro: en cada tick el cerebro escribe su propio destino (su puesto, la plaza, la cama,
pasear) y **pisa** la navegación manual. Con `getNavigation().moveTo(...)` el aldeano se iba a otro lado a mitad de
camino ("primero da vueltas y se va a otro lado antes de recogerlos").
**Regla:** `VillageManager.caminarHacia(...)` al ir y `VillageManager.parar(...)` al llegar.

### I6 · Lo que corre en el latido tiene que ser IDEMPOTENTE y no destruir contenedores
El latido de la aldea corre cada 10 s para siempre. Cualquier "asegurar" que no detecte que la obra ya está hecha
se convierte en una máquina de reconstruir; y reconstruir un cofre **tira su contenido** al suelo (mecánica de
vanilla) y vacía la despensa de la aldea.
**Regla:** comprobar con un bloque testigo buscado **a el nivel del pueblo** (no por la Y del centro) y no tocar lo que ya está.

### I7 · Cambiar lo que se construye obliga a subir la migración
Las aldeas ya construidas no se rehacen solas: la migración solo corre si `layout < CURRENT_LAYOUT` (o
`casasVersion < CURRENT_HOUSES`). Un arreglo solo de código **no llega** a las aldeas existentes: hay que subir la
versión, y si cambian las casas, también `CURRENT_HOUSES`.
**Regla:** si cambia el trazado, la parcela, un edificio o el aspecto del mundo ya guardado → subir la versión (el
lint avisa con I9 si se toca `VillageGenerator` y no se sube en el mismo diff).

### I8 · Lo que construye el generador tiene que entrar en el PLANO
El obrero repone lo que dice el plano. Lo que se construye **después** de capturarlo (o con `level.setBlock` en vez
de `colocar`) no está en el plano y no se repone nunca; y lo que es "terreno natural" tampoco entra. Esto ya dio
dos bugs: el muro de troncos (no se reponía) y los minerales (flotando **y** en el plano).

### I9 · Los marcadores de tiempo «0 = nunca» se resuelven YA la primera vez
Las marcas de `VillageSavedData` que significan "nunca ha pasado esto" valen **0**, pero el reloj del mundo
(`gameTime`) también empieza en 0: compararlas directamente (`gameTime - marca >= ESPERA`) hace que la **primera
vez** se trate como si acabara de pasar. Medido en el guardado del jugador: el **rebaño del corral anexo** se soltaba
solo si `gameTime - AnexoAnimales >= 3 días`, y con el mundo recién creado (reloj en 24200) la granja anexa se
construía y **no soltaba ni un animal**.
**Regla:** la marca se lee aparte (`boolean nunca = marca == 0L`) y el caso "nunca" se resuelve **ya**; la espera es
solo para las **repeticiones**. Igual que se hace con `AnexoAnimales` y con `StarvingSince`.

### I10 · El tope de población es para CRECER, no para cubrir un PUESTO FIJO
`puestosDelPueblo()` limita cuánta gente **nace** en la aldea, no cuántos puestos se cubren. Si el reparto de
"repón el oficio que falta" se mete dentro del tope, una aldea que ya está **llena** (y le sobra alguien: un
guardia, un repetido) **nunca** recibe el puesto que se le añade por migración. Medido en el guardado del jugador:
aldea con 7 aldeanos y tope 7 (etapa E), **sin carnicero**, la cocina construida, el ahumador sin dueño y la carne
cruda de la despensa sin cocinar (2 puntos en vez de 4).
**Regla:** el puesto vacío se repone **aunque el pueblo esté en el tope** (el que llega de más engrosa la milicia);
el tope solo se aplica a la cría (`vivos < puestosDelPueblo()`).

### I11 · Una parcela ya hecha NO se toca (y lo que crece dentro, menos)
Este fallo volvió **dos veces** y las dos con el mismo síntoma, que es lo que lo hace peligroso: *"la granja
todavía spawnnea con vegetales como items sobre ellos"*.

- **Capa 1 (`plot()` replantaba todo).** Cada vez que corría (generar, migrar) replantaba las 144 celdas: los
  cultivos maduros se sustituían por brotes y lo que había se quedaba **tirado por la parcela**. Medido en el
  guardado del jugador: 144 cultivos y **solo 2 maduros** justo después de una migración. Arreglo: si la celda ya
  tiene un cultivo, se deja.
- **Capa 2 (el NIVELADO se los llevaba antes).** El arreglo anterior **no bastaba**: `plot()` empieza nivelando la
  huella con `nivelarHuella`, que **recorta** el terreno que sobresale de el nivel del pueblo y, en una parcela en **cuesta**
  (una aldea de montaña), ese recorte se llevaba por delante los cultivos de las celdas altas **antes** de llegar a
  la comprobación de "ya hay cultivo". Medido en su aldea de montaña: las tres parcelas con sus 71 cultivos pero
  **casi todos de edad 0-1** y semillas de trigo y de remolacha por el suelo. Arreglo: `bancalHecho()` (si hay
  tierra de cultivo, la parcela está hecha: solo se aseguran el compostero y la valla) **y**, como segunda capa,
  `hayCultivos()` (aunque falte tierra, si hay plantas dentro **no se nivela nada**).
- **Capa 3 (el mismo recorte, en otra parcela).** El nivelado de la huella de **cualquier** construcción con un
  margen de terraza (`MARGEN_TERRAZA`) puede solaparse con una parcela vecina: por eso la regla del lint **I10**
  vigila *cualquier* `nivelarHuella(...PLOT_...)` y exige el guardia por delante.

**Regla:** el nivelado de la huella de una parcela **solo** se hace cuando la parcela **no existe todavía**; si
tiene tierra labrada o cultivos, no se toca (la tierra de cultivo está en el plano y la repone el obrero).
El lint (**I10**) lo comprueba: un `nivelarHuella` sobre `PLOT_*` sin `bancalHecho()`/`hayCultivos()` delante
**falla la puerta de commit**.

### I12 · "Dentro de la aldea", para un MONSTRUO, es recinto **+ altura**
Nació de una **aldea caída en juego**. Un monstruo "dentro del pueblo" se contaba **solo** con la distancia horizontal
(radio de la valla), y en una aldea de montaña eso mete en el pueblo a **todo lo que vive en las cuevas de debajo**.
Medido en el guardado del jugador justo después de la caída (aldea 1, nivel del pueblo 95, centro `(990,990)`): **24** monstruos
contaban como "dentro" y **18** estaban en cuevas o repisas (`y=5` … `y=89`); con la banda de altura quedan **6**,
todos a la altura del pueblo. Dos consecuencias, las dos vistas:

- **El latido del pueblo se congelaba.** `hayEnemigosDentro` es la puerta de cultivar, comer, reparar y **repoblar**:
  con un esqueleto en una cueva a 60 bloques por debajo de la plaza, la aldea entera dejaba de trabajar (y no se
  repoblaba) sin que hubiera **nadie** dentro.
- **La aldea caía sin que el jugador pudiera hacer nada.** Al agotarse el tiempo del asedio, si **todos** los
  atacantes vivos estaban dentro, la aldea caía y quedaba en **ruinas para siempre**. Un asediador que se metía en
  una cueva bajo la plaza contaba como invasor: no se le ve, y habría que cavar a ciegas en 62 bloques de radio. La
  regla escrita del asedio dice justo lo contrario (*"si no llegan a los muros, no asedian y no pueden ganar"*).

**Regla:** todo recuento de monstruos "dentro de la aldea" (latido, perímetro del asedio, partículas de intrusión) pasa
por `VillageManager.dentroDelRecinto`: disco en **XZ** (I2) **y** una banda de altura sobre `cotaDeLaPlaza`
(`RECINTO_DY_ABAJO` = 6 por debajo, `RECINTO_DY_ARRIBA` = 16 por encima: cubre la zanja y el segundo piso/tejado sin
meter las cuevas). El lint (**I11**) vigila que no se vuelva a contar un `Monster`/`MobCategory.MONSTER` sin el
ayudante cerca.

### I13 · Un asedio NUNCA se pierde a ciegas (ni se gana en silencio)
El jugador vio caer su aldea **peleando dentro de ella** (medido con los logs: **32 de 32 posiciones suyas dentro de
las murallas**, entre 4,5 y 47,8 bloques de la plaza, con la valla a **62**): mató decenas de monstruos y el chat solo le
dijo *"La aldea cayó…"*, sin decir **por qué** ni cuántos atacantes quedaban dentro. Con la ola de 10 asediadores
mezclada entre los monstruos de la noche y sin ninguna marca, no había forma de saber a quién tenía que matar.
**Regla:** mientras hay asedio, el jugador recibe (barra de acción, cada `SIEGE_STATUS_INTERVAL` = 15 s y en la cuenta
atrás de `SIEGE_WARN_SECONDS` = 30 y 10 s) **cuántos atacantes quedan, cuántos están DENTRO del muro y cuánto tiempo
queda**; cada baja se escribe al momento; los asediadores van **marcados con brillo** (`setGlowingTag`, se les quita al
resolverse el asedio y al cargarse sin asedio) y el mensaje de la caída dice el **motivo** ("los monstruos aguantaron
dentro de los muros").

### I14 · Nada queda **colgado del aire** (un farol va SOBRE su apoyo)
El jugador lo vio dos veces y en dos sitios distintos: *"en la cabaña del pescador hay faroles flotando"* y *"y lo
mismo en la granja"*. La auditoría de la aldea entera (aldea 2, nivel del pueblo 120) encontró **16 faroles sin apoyo**:
**14** en la cerca de la **granja anexa** (1 bloque por encima del poste) y **2** en la **pesquera** (3 bloques por
encima de la orilla del lago). Causa: el ayudante `farolEnElPoste` colocaba el farol en la casilla que le dieran y
**daba por hecho** que debajo había un poste; los llamantes le pasaban la casilla del **farol** contando un poste que
no existía (`nivel + 2`).
**Regla:** el ayudante (**`farolSobreElPoste`**) recibe la casilla del **APOYO** (el poste, o el suelo) y **garantiza
el poste** si falta; el farol va encima. Lo que cuelga (`colgar`) necesita un bloque sólido **encima**. Guardias:
regla **I12 del lint** (una Y con sumando en `farolSobreElPoste` falla la puerta de commit), la
**autocomprobación** `VillageGenerator.auditarFarolesFlotantes` (se ejecuta al generar y al migrar y **grita en el
log** cualquier farol sin apoyo, con su posición) y el **retrofit** `posarFarolesFlotantes` (baja el farol que quedó
flotando en una aldea ya construida; el plano se recaptura después, así que el obrero repone la posición buena).

> **Tercera vez, en el porche de la taberna y en la barraca (migración 55).** Dos faroles que se colocaban con la
> celda o el **estado** equivocados, medidos los dos en el guardado del jugador:
>
> - **El porche de la taberna.** El jugador: *"el pórtico está cortado con un espacio, ¿por qué? debería estar
>   completo"*. Aldea 2, nivel del pueblo 120, taberna en `1438,1428`: los **dos faroles de las puntas del alero**
>   (`(1435,123,1432)` y `(1435,123,1438)`, `lantern[hanging=true]` **con aire encima**) estaban colocados **en la
>   celda del escalón del toldo** y lo **sustituían** —y como el **plano guarda el último bloque de cada celda**, el
>   obrero reponía el farol, no el escalón—: el alero quedaba **cortado** en sus dos últimas celdas y los faroles
>   **colgando del aire**, las dos cosas a la vez.
> - **El dormitorio de la barraca.** `lantern[hanging=false]` **con aire debajo** y el tejado de tablones justo
>   encima (`(1369,126,1434)` y `(1369,126,1437)` en la aldea 2, y los mismos dos en la 0): faroles **posados**
>   flotando, sin cadena, a un bloque del techo. La celda era la **buena** (la de debajo del tejado); lo que estaba
>   mal era el **estado**.
>
> **Reglas que se añaden:** en una fila de geometría fija (el alero del toldo, como el hueco de la escalera en I16)
> **no se coloca nada más**: si algo tiene que colgar, va en la celda de **debajo** y de un bloque **sólido** (el
> **soffito** de tablones del porche). Y un farol **colgado** pasa siempre por `colgar`, con el apoyo garantizado
> (`Block.canSupportCenter`, que es la prueba del propio juego). **Y la autocomprobación se aprieta** (migración 55):
> `auditarFarolesFlotantes` mira **el lado que dice el `hanging` del propio farol** (colgado → bloque encima; posado →
> bloque debajo) en vez de los dos lados a la vez, que era lo que dejaba pasar estos dos casos: un `hanging=true`
> sobre un poste y un `hanging=false` bajo el tejado tenían "algo" al otro lado. **Ojo**: la auditoría de Python
> (`tools/audita_aldea.py`) sigue aceptando la **valla de debajo** (la regla del farol *posado*) sin leer el
> `hanging`, así que esos dos casos solo los escribe el juego (o `build/faroles_hanging.py`).

> La misma auditoría (`tools/audita_aldea.py`, **versionada**; antes estaba en `build/`, fuera de git) comprueba
> además: faroles y **vallas** flotando, **cofres tapados** (un bloque encima: no se pueden abrir), **puertas
> incompletas** (sin su mitad) y **camas sueltas** (sin cabecera). Saca las aldeas **del propio guardado**
> (`data/devilrpg_villages.dat`: índice, centro y nivel del pueblo), así que las audita todas de una pasada. Medido tras el
> arreglo: **aldea 2: 0 en las cinco listas** (la migración 47 corrió al jugarla) y **aldea 0: 14 faroles**
> pendientes hasta que el jugador pase por ella (el retrofit los baja al migrar).

### I15 · La despensa vive donde se cocina y se come (y el kiosco no sabe de ella)
El jugador: *"el cofre de la comida ya no tiene sentido que esté en el kiosco central... sería mejor moverlo a la
taberna, tomar un cuarto y convertirlo en almacén de comida"*. Desde la **migración 47** la despensa es el **cofre
doble de la cocina de la taberna** (`VillagePantry` deriva su sitio de `TABERNA_DESPENSA`), y el kiosco se queda con
su campana y su farol.
**Regla:** el testigo del kiosco (`asegurarKiosco`) es **su plataforma**, nunca la despensa: con el testigo viejo
—que exigía el cofre— el kiosco se reconstruía **en cada latido** buscando un cofre que ya no está en él, y
reconstruirlo tira lo de dentro. El cofre viejo se retira en la migración **después** de pasar lo suyo a la despensa
nueva y, lo que no quepa, al almacén (`retirarDespensaDelKiosco`, idempotente).

### I16 · El hueco del forjado llega hasta la meseta (y la barra no tapa la entrada)
La escalera de la taberna sube en L: un tramo bajo el forjado, una **meseta** y un tramo que sale al piso de arriba.
**Regla:** el **hueco del forjado** (`esHuecoDeLaEscalera`) cubre el tramo que se sube **y la meseta** (`dz` del tope
a `tope + 3`): quien sube cruza el borde del forjado con la cabeza ya por encima de su altura, así que un hueco corto
—tres filas— le hacía **golpearse con el borde** (lo reportó el jugador: *"los 2 bloques que están justo debajo de los
pies míos estorban a todo el que quiere subir, su cabeza topa con ellos"*, y esos 2 bloques eran el propio forjado
sobre el que estaba de pie). Y la **barra** del comedor no puede empezar antes de `dx=7`: su extremo 2×2 quedaba justo
en el carril de entrada del pie de la escalera (`dx=5..6`), *"4 bloques que están estorbando, 2 de madera pelada y 2
de madera normal"*. Las dos cosas las repara la **migración 48** (`arreglarEscaleraDeLaTaberna`) **solo en esas
celdas** —nunca rehaciendo la taberna, que borraría la despensa y las camas— y solo quita el bloque si es del tipo
esperado (`quitarSiEs`).

### I17 · Las listas por oficio se leen EN VIVO (el pueblo cambia oficios)
El pueblo **reparte oficios**: repone el puesto que se queda vacío y una cría crece y hereda. **Regla:** ningún goal
puede **cachear** la profesión del aldeano en su constructor. `VillagerPickupGoal` sí lo hacía, así que a un aldeano
al que le cambiaban el oficio le quedaba la **lista vieja** y seguía recogiendo lo del oficio anterior (un **herrero**
nuevo recogiendo trigo e **ignorando el hierro**: el bug que reportó el jugador como *"los herreros no recogen
materiales del suelo"*). La lista, el destino y el nombre del oficio se leen **en vivo** de
`getVillagerData().getProfession()`. Recordatorio del alcance: el herrero solo barre **lo que se encuentra a ≤20
bloques** de él; lo que está lejos lo barre el **recolector**.

---

### I18 · La cal de los muros no puede ser de un material "de terreno"
`esTerrenoNatural` incluye `BlockTags.TERRACOTTA` (hace falta: las aldeas de meseta recortan terracota de verdad),
así que **un muro no puede usar terracota**: el recorte del nivelado se la come. **Regla:** la cal de los muros Tudor
es **`SMOOTH_QUARTZ`** (blanco de cal y sin etiqueta de terreno) y **ningún recorte sube por dentro de una
construcción**: `nivelar` (y el talud) cortan hasta el **primer bloque que no sea terreno** y paran, porque `groundY`
de una columna con una construcción devuelve **su altura** (el tejado) — sin esa parada el recorte subía por dentro de
la casa y borraba los paneles (el jugador lo vio como *"quedan incompletas las paredes"*: los cuatro muros de la
taberna se quedaron con postes, solera, tablones y cristales, y **toda la cal era aire**). Lo repara la **migración
49** (`rehacerMurosDeLaTaberna`), que vuelve a pasar solo los constructores de estructura.

### I19 · Las ventanas de la taberna son de CRISTAL ENTERO (no paneles)
Un `glass_pane` se dibuja según sus cuatro conexiones, y **no conecta con los troncos** (medido en el guardado del
jugador: los cristales pegados a los postes tenían esa conexión en `false`). Por eso el cristal pegado al poste se veía
**cortado** (media ventana) y uno solo entre dos postes quedaba como una **franja fina**: el jugador lo reportó como
*"en un espacio de dos, un cristal está completo pero el que le sigue no; y cuando el espacio es de uno, el cristal
sólo parece una franja delgada"*. Se probó primero a dejar **un panel en la celda central** con cal a los dos lados, y
seguía viéndose mal, así que el jugador lo zanjó: *"mejor pon ventanas de cristal completo, de las de cubo"*.
**Regla (migración 53):** las ventanas son **`Blocks.GLASS`** (cristal entero), **dos de ancho** por hueco (`muroTudor`:
`i % 4 == 1 || i % 4 == 2` en la fila de la ventana) y **tres seguidas en los frontones** (`yTecho+2`,
`|dz - cumbrera| <= 1`), que es la ventana del desván. Un bloque de cristal **no tiene conexiones**: siempre se ve
entero.

### I20 · El desván se vacía DESPUÉS de reparar el tejado
El **desván** (el hueco bajo el tejado) es un tercer piso: su suelo es la **placa del tejado** (`yTecho`) y se anda en
`yTecho+1` —`techoDeLaPosada` pone los tablones en `yTecho-1`, **no** en `yTecho`—. **Regla:** el vaciado del relleno
(`desvanDeLaTaberna`) tiene que correr **después** de cualquier cosa que vuelva a pasar el tejado
(`rehacerMurosDeLaTaberna` llama a `tejadoDeLaTaberna`), o lo rellenará otra vez; y solo se quitan las tejas del
relleno (`DEEPSLATE_TILES`), nunca las escaleras de las vertientes, la cumbrera ni las columnas de los frontones.

### I21 · La escalera del desván NO ocupa el corredor de la posada
El corredor del segundo piso son los **dos carriles** de la galería (`dz=7` y `dz=8`): en el muro **norte** (`dz=6`)
están las puertas de los tres cuartos del norte y en el **sur** (`dz=9`) las de los tres del sur. La escalera del
desván de la migración 51 subía en recto por el carril norte y **tapaba el paso a los cuartos** —el jugador lo reportó:
*"al poner la escalera al tercer piso tapaste el corredor que permite que se entre a los diferentes cuartos del 2do
piso; mejor sacrifica un cuarto del 2do piso para poner ahí una escalera y libera el corredor"*—.
**Regla:** la escalera del desván sube **dentro del cuarto suroeste** (`dx 1..5`, `dz 10..13`), en **L** (tramo de abajo
al norte por `dx=5`, tramo de arriba al oeste por `dz=10`, con la **cara alta mirando hacia donde se SUBE**) y **sin
pisar ni una celda de la galería**; el **hueco del techo** va encima de ella (I16) y **no** donde estaba antes; y el
cuarto que se sacrifica **entrega su cama al desván** (en vanilla cada cría necesita una **cama libre**: el recuento no
puede bajar), nunca se pierde. La geometría vive en las constantes `DESVAN_ESCALERA_*` y en **una sola lista de celdas**
(`celdasDeLaEscaleraDelDesvan`) que usan la escalera y su hueco, para que no se puedan quedar desparejados.
**Cuidado con el tope:** no puede ir en la fila del alero (`dz=13`, un solo bloque libre: el que sale se golpea con el
tejado) ni meterse en la **caja de la escalera** (`dx=3`, `dz 8..11`) ni en el **pozo** (`dx 1..2`, `dz 8..11`): la L
pasa **por encima** del muro del pozo y deja el pozo **tapado** (nadie se cae al comedor).

### I22 · Un portón del anexo NO se queda abierto (y el rebaño vuelve ANDANDO)
El jugador: *"cuando el ganadero entra al corral, deja la puerta abierta y los animales se salen; dale la capacidad
para meterlos de vuelta"*. Medido en su guardado (`New World (1)`, aldea 2, corral a `(1464,1414)`): el **portón del
corral estaba abierto** (`open:true`, sin redstone) y el pueblo tenía **3 animales marcados fuera de la valla** (la
vaca a **12,1** bloques de la base del corral, la oveja a **13,5** —las dos **dentro** de la muralla— y un puerco a
**24,0**). Cuatro causas, las cuatro arregladas:
- **El portón se abría por estar cerca, no por cruzar.** El cierre era "a más de 3 bloques", pero el puesto del
  ganadero (`.puntoDeApoyoAnexo`) está a **3,0** clavados del portón: la condición `distancia > 3.0` no se cumplía
  **nunca** y el portón se quedaba abierto toda la faena.
- **"Ya está en casa" era un radio de 26.** El corral tiene 9: el animal que se salía y se quedaba pastando al lado de
  la valla contaba como dentro y **no volvía**.
- **Un portón abierto sobrevive al guardado.** La lista de "portones que abrió el pueblo" vive en memoria, así que tras
  cargar la partida **nadie** lo cerraba (y el portón guardado estaba abierto, justo el caso real).
- **Y el PLANO lo guardaba abierto.** El plano guarda el `BlockState` entero: el de la aldea 2 tenía el portón del
  corral con `open:true` (capturado mientras el fallo lo dejaba así), así que cada vez que un asedio se llevaba el
  portón el **obrero lo reconstruía abierto**.

**Regla:** (a) el portón **solo se abre si el aldeano va a cruzar** (su destino del cerebro, `WALK_TARGET`, está al
otro lado del plano) y **se cierra en cuanto el lado cambia** —se apunta de qué lado estaba al abrirlo—, con un tope
de **5 s** por si no lo cruza; el eje de cruce es el del `FACING` de la puerta (la valla va perpendicular: comprobado
en su guardado, el del corral mira al oeste y se cruza en X, el del gallinero al sur y se cruza en Z, y los 12 de los
parcelas también). (b) El **latido** cierra cualquier portón del anexo que lleve abierto **más de 5 s sin ningún
jugador a 7 bloques** (mira solo esas dos casillas: es idempotente y barato) — eso es lo que tapa el agujero del
guardado y el caso de que no quede ningún aldeano con el portón a la vista. (c) El rebaño **vuelve andando**
(`VuelveAlCorralGoal`, prioridad 4: por debajo de huir/criar/comida y por encima de pasear): va al portón **por
fuera** con la puerta cerrada, se le abre al llegar y se le cierra detrás; **solo** si se atasca se le mete a mano.
(d) "Dentro del corral" es el **rectángulo de la valla** (`enElCorral`), no un radio, y la búsqueda cubre el **recinto
entero** más el radio de reconocimiento del corral. (e) El **plano** guarda y el obrero repone una puerta de valla
**siempre cerrada** (`VillageGenerator.estadoDelPlano`, aplicado al capturar **y** al leer el plano, así que las aldeas
ya guardadas se arreglan **sin migración**: el estado abierto/cerrado de un portón es transitorio, no "lo que la aldea
debe ser"). Los animales **del jugador** (sin la marca `DevilRpgDelCorral`) y los que van **montados o atados** no se
tocan.

### I23 · Un puesto de trabajo se reclama ENTERO: memoria **y** ticket
Un punto de interés (POI) de vanilla da **un ticket** por puesto: el aldeano que trabaja ahí tiene la memoria
`JOB_SITE` **y** el ticket cogido (`free_tickets` baja a 0). **Regla:** borrar la memoria **no** libera el ticket —
`Brain.eraseMemory(JOB_SITE)` a secas deja el puesto **cogido sin dueño para siempre**, y nadie puede volver a
reclamarlo (vanilla solo lo suelta al morir el aldeano, `Villager.releaseAllPois`): hay que **soltar el POI**
(`PoiManager.release`, como hace `VillageManager.liberarPuesto`) **antes** de borrar la memoria.
Y un goal de oficio **no puede dar por hecho** que su puesto está reclamado: si encuentra su estación y no la tiene en
el cerebro, la reclama (`VillagerSmithGoal.reclamarElPuesto`), liberando antes el ticket si está cogido y **ningún**
aldeano lo tiene.
**Medido** en el guardado del jugador (`New World (1)`, aldea 2, centro `1414,1414`): el **muelle de afilar**
(`1419,120,1368`) y la **mesa de herrería** (`1418,120,1368`) tenían `free_tickets=0` y **ningún** aldeano con ese
sitio en la memoria —el único herrero de armas lo tenía solo como `POTENTIAL_JOB_SITE` y el de herramientas, ni eso—.
Sin `JOB_SITE` vanilla **no registra la actividad WORK** (`addActivityWithConditions(WORK, …, JOB_SITE presente)`), el
cerebro se cae a **IDLE** todo el día (guardado con `DayTime=8137`, franja de trabajo) y el aldeano se pasa el rato en
las conductas de IDLE —paseo aleatorio y "andar hacia donde mira"— con la etiqueta genérica **"Paseando"**: es lo que
el jugador describió como *"da vueltas sobre su eje como un tonto"*. El mismo día se vio la otra mitad: los **dos
herreros** llevaban la marca de **obrero** y su goal de reparar (prioridad **3**) **bloqueaba** el de su oficio (**4**,
misma bandera `MOVE`), así que **un aldeano con faena fija lleva la reparación por DEBAJO de su oficio** (prioridad 5,
como el granjero).

### I24 · Un árbol se tala ENTERO: el tronco no siempre es una columna recta
El hachazo que sube en vertical (`p = p.above()`) deja **el árbol a medias**: la **acacia** sube recta y **tuerce en
diagonal** (comprobado bloque a bloque en la arboleda del jugador: el árbol de `1370,120..124,1391` continúa en
`1369,125,1391`, una casilla al lado y una arriba), y las ramas de un roble grande salen de lado. Lo que queda
colgando, además, **pierde las hojas** al desramar, así que ya **no se reconoce como árbol** (`baseDeArbol` exige
tierra debajo, `esArbolSuelto` hojas cerca) y se queda **flotando para siempre** (medido: **5 troncos huérfanos** en la
arboleda del jugador a `y=125..126`).
**Regla:** tras la columna, el leñador **remata** lo que cuelga con una búsqueda corta —troncos **pegados o en
diagonal hacia arriba**, dentro de un radio pequeño y con un **tope** de troncos— y cada tronco tiene que pasar
`VillageGenerator.esTroncoDeArbol` (**de pie**, eje Y, y **sin nada construido pegado**): eso deja fuera el **MURO**
(troncos tumbados, eje X/Z) y los postes de las casas. Y un tronco que **no llega al suelo** por otros troncos
(`tieneApoyo`) es un **resto** del hachazo viejo: se limpia, pero **solo en la arboleda del pueblo** (fuera, un poste
del pueblo sin hojas es indistinguible de un resto).
**Y el plano no apunta los troncos de la arboleda:** esa arboleda es la madera del leñador (se tala y se replanta a
propósito), así que el obrero no los "repara" (ni al capturar el plano ni al leerlo, sin migración: el del jugador
tenía **9 troncos de acacia** apuntados como huecos, y reponerlos era levantar troncos sin copa).

### I25 · La tierra de cultivo del parcela se vuelve a LABRAR (y su humedad no es daño)
Vanilla convierte la **tierra de cultivo en tierra** en cuanto alguien salta encima (`FarmBlock.fallOn`) y la tierra,
pegada al césped, vuelve a ser **césped**: en la aldea conviven aldeanos, animales y el jugador, así que los parcelas
se quedan con **calvas**. El jugador las vio y las reportó con captura: *"de esta parcela veo que hay dos espacios que
no tienen cultivo y nadie los está reparando para hacerlos cultivables"*.
**Medido en su guardado** (aldea 2, centro `1414,1414`, nivel del pueblo `120`): los tres parcelas tienen **216** celdas de cultivo
y al **plano** le faltaban exactamente **2**, `(1384,1430)` y `(1384,1434)` —las dos de la columna oeste del parcela de
`(1384,1428)`—, que en el mundo eran **`grass_block`** a `y=119`. Dos reglas, entonces:

- **La huerta entra SIEMPRE en el plano.** Sus celdas son **geometría fija** (las parcelas de `FARM_PLOTS`, a `nivel del pueblo-1`,
  con la acequia en `PLOT_WATER_ROW`): al capturar, `VillageGenerator.estadoDeLaHuerta` pide **tierra de cultivo** (o
  **agua**) aunque el mundo las tenga pisoteadas, vaciadas o con el agua congelada. Sin esto, el plano de una aldea
  **migrada** —que es un **escaneo** del mundo— se queda **sin** las celdas que ya estaban pisoteadas al capturarlo
  (el `seDescartaDelPlano` las da por "terreno natural") y el obrero **no tiene nada que reponer** ahí.
- **El granjero vuelve a labrar.** Su cadena empezaba en "tierra de cultivo vacía" (`buscarTierraVacia` solo mira
  celdas que **ya** son `farmland`), así que sembraba en lo labrado y **nunca** labraba una calva. Ahora tiene la tarea
  `LABRAR` **antes de sembrar**: celdas de parcela que son tierra o césped, **con agua cerca** y con el hueco de arriba
  **libre** (el aire encima es lo que garantiza que **no arranca ningún cultivo**, I11). La migración **54** las labra
  en las aldeas ya construidas con `labrarCalvasDelBancal` (idempotente y con las mismas condiciones).

**Y la humedad (`moisture` 0..7) NO es "daño".** La sube y la baja el propio juego (agua al lado, sequía, lluvia), así
que es estado **transitorio**, igual que el `open` de un portón (I22): el plano la guarda **sin humedad**
(`estadoDelPlano`), al **reponer** la tierra el obrero la pone **regada** como la pondría el juego
(`tierraDeCultivo`, la misma cuenta que `FarmBlock.isNearWater`) y `necesitaReparacion` dice explícitamente que
**`farmland` contra `farmland` no se repara**, pase lo que pase con la humedad. Sin esa frase, cualquier retoque de la
lista de "tierra pisoteada" convertiría las **214** celdas de cultivo de la huerta en una cola de reparación eterna.
**No tiene regla en el lint**: se comprueba con la auditoría del guardado (`build/huerta_simula.py`).

### I26 · El hueco de una escalera se mide con el `maxUpStep` del juego: TRES celdas, no dos
El jugador: *"las escaleras para el 3er piso están bloqueadas por 2 bloques, dejando solo un espacio de un bloque
libre; se tienen que romper esos 2 bloques para que se pueda pasar"*. El hueco que abre el desván
(`abrirElHuecoDelDesvan`) dejaba **dos** celdas libres encima de cada escalón —el cuerpo y la cabeza, que es lo que
parecía bastar (I16)— y la escalera **no se subía**.

**Por qué.** El juego no sube un escalón "andando": al chocar con la contrahuella **levanta al jugador de golpe**
hasta `Entity.maxUpStep()` (0,6) y comprueba la **caja entera** en esa posición levantada (`Entity.collide`:
`aabb.expandTowards(dx, maxUpStep, dz)` para juntar los choques que se miran, `collectCandidateStepUpHeights` para
las alturas candidatas y `collideWithShapes`, que resuelve **la Y antes que la horizontal** y recorta la subida
contra el techo: `subida = techo - cabeza`). Es decir: el primer bloque **sólido** que tenga encima la **huella**
(la cara alta del escalón) tiene que estar a **1,8 + 0,6 = 2,4** bloques de ella; con bloques enteros, **tres**
celdas libres. Con dos, el techo queda a **2,0** y el que sube se queda **empujado contra la contrahuella**, con la
cabeza pegada al techo (parece que "no se puede pasar" aunque quepa de pie).

**Medido en su guardado** (aldea 2, centro `1414,1414`, nivel del pueblo `120`, taberna en `1438,1428`, `y1=125`, `yTecho=130`,
`build/taberna_subida.py`): los **dos** escalones atascados eran el **2º** (`dx=5`, `dz=11`: huella en `y=127`, con
los tablones del techo de la posada a 2,0 — `(1443,129,1439)`) y el **3º** (`dx=5`, `dz=10`: huella en `y=128`, con
la placa de tejas a 2,0 — `(1443,130,1438)`): **exactamente** los dos bloques que el jugador rompió a mano. Y el
1º (`dx=5`, `dz=12`: huella en `y=126`, techo a **3,0**) **sí se subía**, que es lo que fija el umbral entre 2,0 y
3,0.

**Regla (migración 56):** el hueco de subida abre `DESVAN_HUECO_ALTO` = **3** celdas por encima de **cada** escalón
(las dos capas del forjado: tablones del techo de la posada y placa de tejas), y el reparador
(`arreglarElHuecoDelDesvan`) ensancha el hueco de las tabernas ya construidas **solo en esas celdas** (idempotente:
solo quita `DARK_OAK_PLANKS`/`DEEPSLATE_TILES`, nunca un farol ni nada del jugador). El mismo método lo usan el
constructor y el reparador, así que la geometría no se puede quedar desparejada (I4). **Y hace falta que corra
aunque el jugador ya se hubiera roto los bloques a mano**: el **plano** los tiene sólidos y el **obrero los
repone** (medido: la teja de `(1443,130,1438)` estaba repuesta). Al abrirlas con `colocar` entran en el plano nuevo
(I8) y ya no vuelven. Ojo con el tope que ya avisaba I21: la tercera celda del 3º escalón es la **placa del tejado**
(`yTecho`), así que el suelo del desván queda con **un agujero más** en la vertical de la escalera —los otros dos,
`dx=3` y `dx=4`, ya estaban—: es la boca de la escalera (se cae de `131` a la huella de `128`, tres bloques, sin
daño), no un descuido.

### I27 · El AGUA (y su hielo) no es un hueco que se rellene: un estanque de la aldea se repone
El jugador, mirando la caseta del pescador: *"¿por qué la choza para pesca no tiene su estanque para pescar?"*. El
**lago de la pesquera** (etapa G, base `1434,1458` en la aldea 2, nivel del pueblo `120`) era una **plaza de césped** con la
pasarela y los dos faroles encima.

**Medido en su guardado** (81 columnas del lago y su orilla, `build/lago_pesquera.py`): en la capa que se pisa
(`nivel del pueblo-1`) había **46 de césped**, 32 de arena y los 3 postes de la pasarela —**0 de agua**—; en `nivel del pueblo-2`, **46 de
tierra** y solo **3 de agua**; el fondo de arena de `nivel del pueblo-3` estaba intacto. Las tres celdas de agua que quedaban eran
justo las **columnas de los postes**: la firma del relleno.

**Causa (y es de ORDEN).** La pesquera se construyó en la **migración 46** y las migraciones siguientes vuelven a
llamar a `farm(level, center)` (un argumento) → `prepararTerreno` → `nivelar(..., LEVEL_RADIUS = 64, nivel del pueblo)`, que
**nivela la aldea entera**. `nivelar` **rellena los huecos de debajo de el nivel del pueblo** y daba por "terreno que sobra"
(`esTerrenoRecortable`) **cualquier** cosa con `fluidState`, **agua incluida**: como el lago está a 43-54 del centro
(cae dentro del disco de 64), el nivelado lo tapó —`groundY` de esas columnas devuelve el techo del pozo, así que el
bucle puso **tierra** en `nivel del pueblo-2` y **césped** en `nivel del pueblo-1`, y las columnas de los postes se salvaron porque ahí
`groundY` sí es sólido y el bucle quedaba vacío—. Y **no se reparaba solo** porque `pesqueraConstruida` se conforma con
el **agua O el barril**: con el barril en pie, `asegurarPesquera` salía por el early-return.

**Regla:**
- **El agua y el hielo NO son un hueco que se rellene.** Los pasos que rellenan terreno (`nivelar`, `nivelarHuella`)
  **se saltan** las celdas de agua o hielo (`esAguaOHielo`: `fluidState` no vacío **o** etiqueta `minecraft:ice`, que
  es la misma agua de un bioma frío congelada). Es la misma excepción que ya tenía la **acequia** de la granja.
- **Lo que el generador construye como agua se REPONE.** `repararLagoDeLaPesquera` devuelve el agua (dos capas), la
  orilla y el fondo de arena con la **misma geometría** que el constructor, **solo en las celdas del lago** y **solo**
  donde no haya nada construido (`sePuedeAnegar`: aire, agua/hielo o terreno blando; nunca la pasarela, los postes, el
  barril ni la piedra del pozo). Es **idempotente** y sale en cuanto el lago tiene agua/hielo en **la mitad o más** de
  su capa de arriba (los 3 postes de la pasarela no lo dan por seco). Lo llama el **latido** (dentro de
  `asegurarPesquera`) y la **migración 57**.
- **Un testigo no es una obra entera.** `pesqueraConstruida` (agua **o** barril) decide si hay que **rehacer** la
  pesquera; el **barril** (el puesto del pescador) y el **agua** se reponen aparte, porque con uno de los dos el
  testigo ya da la pesquera por hecha.
- **El lago NO entra en el plano** (`esCeldaDelLago`, en las dos vías: el plano canónico de una aldea nueva y el
  escaneo de una migrada). `necesitaReparacion` repone el agua **en cuanto la ve congelada** —regla que hace falta
  para la **acequia**, que va tapada con una losa y por eso no se congela—, así que con el lago en el plano el obrero
  se pasaría la vida **descongelando** un lago que en un bioma frío **tiene que estar helado**. Quien lo mantiene es
  `repararLagoDeLaPesquera`, que da el lago por bueno con agua **o con hielo**.

**No tiene regla en el lint** (el patrón es un bucle de relleno, no una línea): se comprueba **contra el guardado**
(`build/lago_pesquera.py` y `build/lago_repara.py`, que simulan el reparador celda a celda y dicen qué toca y qué
**no** toca).

### I28 · La celda central del kiosco es DE LA CAMPANA (y el sello no es un bloque)
El jugador: *"sitúa la campana justo en el centro del kiosco y quita el beacon pues nunca se usa"*.

**Medido en su guardado** (aldea 2, centro `1414,1414`, nivel del pueblo `120`, `build/kiosco_dump.py`): la campana estaba en
`(1413,121,1415)` —**una celda al oeste y una al sur** del centro— y la celda central `(1414,121,1414)` estaba en
**aire**; el **farol** colgaba en `(1414,124,1414)` (`hanging=true`, con bloque sólido encima: **I14 ✔**) y el
**beacon** del sello ocupaba la **celda central del TEJADO** (`1414,125,1414`), que es de donde **cuelga** el farol.

- **La campana va en la celda central del kiosco y POSADA.** Es el **POI de reunión** del pueblo (`MEETING`) y en el
  kiosco es **a propósito**: el pueblo se junta ahí. Se coloca con `attachment = floor` porque su apoyo —la plataforma
  de piedra— va **justo debajo**; una campana **colgada** solo vale con un bloque **sólido encima** (I14). **Esa celda
  es suya**: no se pone nada más ahí (el farol va **colgado** del tejado, en la misma vertical y cuatro bloques más
  arriba; y la **mesa de trabajo** que el retiro del ahumador viejo ponía en el centro ya no se pone: el cocinero tiene
  su cocina y su mesa en la taberna).
- **El beacon del sello, fuera** (migración 58). Un beacon **sin pirámide no hace nada** (ni efecto ni luz): era solo
  la señal del **sello místico**, y el sello **no vive en el bloque** sino en los datos de la aldea
  (`VillageSavedData.isSiegeResolved`, que es lo que miran la protección y el haz de partículas de `efectosDeAldeas`,
  que sigue saliendo del kiosco igual). `marcarSelloMistico` ya **no** lo enciende y `fallVillage` ya **no** lo apaga:
  y si el de una partida vieja sigue ahí, se cambia por la **piedra del tejado**, **nunca por aire** (I14: de esa celda
  cuelga el farol).
- **Los reparadores son idempotentes y no tocan lo ajeno**: la campana se retira **solo si sigue siendo una campana** y
  se pone en el centro **solo si la celda está libre** (si el jugador puso algo ahí, no se mueve **nada**: nunca se deja
  al pueblo sin su POI de reunión); el beacon se quita **solo si sigue siendo un beacon**. Y **nunca se rehace el
  kiosco**: su testigo es la **plataforma** (I15). El reparador va **antes** de tirar el plano, para que el plano nuevo
  se capture ya centrado y **sin** el beacon (I8: si el beacon siguiera en el plano, el obrero lo repondría).

**No tiene regla en el lint** (es geometría de una celda, no un patrón de riesgo): se comprueba **contra el guardado**
(`build/kiosco_dump.py`, que vuelca la huella entera del kiosco capa a capa y localiza campana, farol y beacon).

### I29 · El guardián de la guarida es un GRANJERO: su faena solo se pausa por una amenaza REAL (cerca y alcanzable)
*(Aplica a la guarida (`SculkCultivatorEntity`), no a la aldea: se apunta aquí porque es la misma lección que I3/I5
—un contador o un radio mal puesto deja a un monstruo **ciclando** y su trabajo no se hace nunca.)*

El jugador, mirando una guarida desde fuera: *"el guardián de la guarida ya no está sacrificando ningún animal"*, con
el corral lleno de animales vivos y restos por el suelo.

**Medido en su código y su guardado**:
- Vanilla: `RangedAttackGoal.canUse()` **no mira la distancia** (le basta con que `getTarget() != null`) y su
  `canContinueToUse()` sigue devolviendo `true` **mientras la navegación no haya terminado**. El goal tiene la
  prioridad 1 y las banderas `MOVE`+`LOOK`, y las tres faenas (prioridad 2-4) declaran **las mismas banderas**, así
  que `GoalSelector` las deja fuera mientras el de ataque corra: **el objetivo le bastaba para congelar la granja**, y
  el `NearestAttackableTargetGoal` lo mantenía hasta los **32** de `FOLLOW_RANGE`.
- El rebaño, además, no podía crecer: las **crías no heredan** `devilrpg_livestock`, así que no contaban como ganado;
  con `SPECIES_KEEP` = 3 y el corral recién generado (**2 vacas, 2 ovejas, 1 cerdo y 2 gallinas** =
  `build/lair_simula_cultivador.py`) **no había nunca una especie con 3 adultos** y no se sacrificaba nada.
- Y `LairGenerator.generate` corre **otra vez** en cada sesión (la guarida se regenera al acercarse): volvía a sembrar
  **7 animales por sesión**, todos con `spawn_type=MOB_SUMMONED` (19 en una guarida y **41** en otra del guardado).

**La regla**: un monstruo con un trabajo que depende de una bandera tiene que **medir él mismo** cuándo el objetivo es
real, y **soltarlo** cuando no lo es. Concretamente: radio de amenaza **corto** (12, no los 32 del atributo que se
documenta aparte), **soltar** lo inalcanzable (80 ticks sin acortar distancia) con **memoria** para no reelegirlo cada
10 ticks (600), y **devolver la faena el mismo tick** en que se suelta. Y lo que **crece** tiene que **contarse**: si un
recién nacido no lleva la marca, hay que ponérsela (dentro del corral), o el tope de cría y el mínimo de sacrificio se
quedan en una trampa sin salida.

**No tiene regla en el lint** (es comportamiento de goals, no un patrón de texto): se comprueba **contra el guardado y
el log** (`build/lair_simula_cultivador.py` reproduce el rebaño que ve `livestock()` y dice si habría víctima y si
habría cría, con las reglas viejas y las nuevas; `build/lair_historial_sacrificios.py` saca de los logs **cuándo
sacrificó por última vez cada guarida**).

### I30 · Una escalera se entra por su lado BAJO, y su ÚLTIMO escalón no comparte celda con el hueco del forjado
*(La otra mitad de I26. I26 dice **cuánto hueco** hace falta encima de cada huella; esta dice **dónde va cada pieza**:
el hueco, el pie y el tope.)*

El jugador reportó *"las escaleras para el 3er piso están bloqueadas"* (era la taberna, I26) y, al ir a mirar la
**barraca de la milicia** —el otro edificio con escalera y el que tiene las **8 camas** arriba—, la suya estaba peor.

**Medido en su guardado** (aldea 2, base `1369,1436`, nivel del pueblo `120`: forjado `123`, dormitorio `124`, tejado `127`; con
`build/barraca_dump.py` y `build/barraca_subida.py`, que aplica la regla del `maxUpStep` de I26 **escalón por
escalón**):

| Qué | Lo que había |
|---|---|
| **Escalones** | **TRES** (`1372,120,1439`, `1372,121,1438`, `1372,122,1437`), los tres con `facing=west` |
| **El 4º escalón** | **no existía**: el constructor lo ponía en `(1372,123,1436)` y acto seguido abría el **hueco del forjado** en **la misma celda** (`yPiso2 - 1 = nivel + 3`) → quedaba en aire y la escalera **se acababa a 1,0** del suelo del dormitorio (`124 - 123`): **solo se subía saltando** |
| **El 2º escalón** (`huella y=122`) | una **cama** encima (`1372,124,1438`, los pies del rincón sureste): **2,0** de hueco, y el juego pide **2,4** → **no se subía** (es el mismo umbral que midió I26 entre 2,0 y 3,0) |
| **El arca del este** | `(1372,124,1436)`, justo **en la celda del último escalón**: el que subía se la encontraba de frente, a la altura de los pies |
| **El `FACING`** | **al oeste subiendo al norte** (la cara alta tiene que mirar **hacia donde se SUBE**) |
| **La entrada** | con el pie **pegado al muro sur** y mirando al oeste, la celda por la que hay que entrar al primer escalón caía **dentro de la pared**: a esa escalera **no se podía ni entrar** |
| **El hueco del forjado** | **cuatro** celdas abiertas (`dx=+3`, `dz=+3,+2,+1,+0`), una de ellas la del escalón |

**Las dos reglas que faltaban** (y que I26 no cubría):

1. **A un escalón se entra por su lado BAJO**, que es el **contrario** a la cara alta que marca el `FACING`: el que
   sube tiene que poder ponerse en la celda de al lado (suelo firme y las dos celdas de su cuerpo libres) y subir el
   primer medio bloque (`0,5 ≤ maxUpStep 0,6`). Por eso el **pie** de la escalera va **una celda separado del muro**
   (no pegado a él) y no se entra de lado: el lado bajo de un escalón mide **0,5** y el cuerpo del jugador **0,6**, así
   que entrando por el costado la caja **siempre** toca la parte alta (`1,0`) y no sube.
2. **La celda del ÚLTIMO escalón no puede ser la del hueco del forjado.** El hueco va **en la capa del forjado**
   (`yPiso2 - 1`), encima de los escalones que pasan **por debajo** de él; el último escalón **vive** en esa capa, así
   que su celda es suya. Y como el hueco son **tres celdas enteras** por escalón (I26), el hueco son
   `ESCALONES - 1` celdas —no cuatro— y el constructor y el reparador usan **la misma lista de celdas** para la
   escalera y para su hueco (I4/I16: no se pueden quedar desparejados).

**Regla (migración 59):** la escalera de la barraca son **`BARRACA_ESCALONES` = 4** escalones de medio bloque (uno por
bloque que sube el piso, `BARRACA_PISO2`) en la columna del muro este, subiendo **al norte** (`FACING` = norte) con el
pie **dos** celdas al norte del muro sur, y con la **cara alta del último** a la altura del **suelo del dormitorio**
(`124`), así que del último escalón **se sale andando**. El **hueco** se abre en las `ESCALONES - 1` celdas del
forjado encima de los escalones que van por debajo. La **cama** que estaba encima del hueco se **recoloca** una celda
al oeste (es un **POI**: el pueblo no puede perder ninguna, vanilla pide una **cama libre** por cría, y siguen siendo
**8**), y el **arca** del este pasa al lado de la del oeste **con todo lo de dentro** (reemplazar un cofre tira su
contenido, I6). El reparador es **idempotente**, **no rehace la barraca** (rehacerla tiraría las camas y las arcas) y
va **antes** de tirar el plano, para que el plano nuevo traiga la escalera buena (I8).

**Comprobado** con `build/barraca_subida.py` sobre su guardado, **aldea por aldea** (0, 1 y 2 tienen barraca): antes
—la entrada no vale, el 2º escalón no se sube y no se sale andando— y después —se entra andando (`0,5`), **los cuatro**
escalones se suben (6, 5, 4 y **3** celdas libres sobre su huella) y se sale andando (desnivel **0,00**)—, con las
**8** camas en pie. La aldea **1 está caída**: su barraca tiene el mismo fallo medido, pero la migración **no corre**
en una aldea caída (como ninguna otra).

**No tiene regla en el lint** (es geometría de celdas, no un patrón de texto): se comprueba contra el guardado con
`build/barraca_subida.py` (`python build\barraca_subida.py todas`), que simula la entrada, cada escalón, la salida y
el paso del reparador **celda a celda**.

> **La misma lección, con las dianas de la sala de armas (migración 61).** La **primera diana** se colocaba en la celda
> del **maniquí suroeste**, que es también la del **arca** de la sala de armas, y el arca se coloca **después**: se la
> comía (el constructor creía poner **tres** y en el mundo —y en el **plano**— solo había **dos**). Ahora la diana
> suelta va **pegada a las dos paredes del rincón suroeste** (`BARRACA_DIANA`) y el reparador la devuelve ahí **solo si
> la celda está vacía**; la celda vieja **no se toca** (es la del arca). Es el mismo patrón de I14 (tercera vez) e I28
> —**una celda es de UNA pieza**—, con la particularidad de que aquí la pieza comida era **mobiliario**, no estructura.
> Se comprueba con `build/barraca_diana.py`, que **transcribe el constructor** celda a celda y en orden y **escribe
> cualquier celda escrita dos veces** con bloques distintos (con la celda vieja salía **1** —diana→arca— y con la nueva
> **0**, dejando fuera las cuatro que sí son a propósito: la puerta sobre el muro, el hogar en el suelo, el último
> escalón en la capa del forjado y los postes de las esquinas).

### I31 · Ningún puesto de trabajo de aldeano que no sea de un oficio del pueblo

Un **puesto de trabajo** de vanilla (`barrel`, `cauldron`, `smoker`, `blast_furnace`, `grindstone`, `loom`,
`smithing_table`, `lectern`, `composter`, `stonecutter`, `brewing_stand`, `cartography_table`, `fletching_table`) es
un **POI**: el aldeano **sin oficio** que lo encuentre lo **reclama** y se vuelve de ese oficio (una cría que crece,
por ejemplo). Y el pueblo **reparte SUS oficios** (`VillageManager.slotDeProfesionFaltante`): un oficio de fuera no
es un extra, es un aldeano que **deja de hacer lo suyo** —y el pueblo se queda sin el suyo—, y encima el puesto se
queda **cogido sin dueño** para siempre (I23: vanilla solo suelta el ticket al morir el aldeano).

**Regla:** en la aldea solo hay puestos de trabajo de los oficios **del pueblo**, cada uno en el sitio que le toca:

- **compostero** en cada parcela (FARMER), **muela** y **mesa de herrería** en la herrería (WEAPONSMITH/TOOLSMITH),
  **telar** en el corral anexo (SHEPHERD, el ganadero), **ahumador** en la cocina de la taberna (BUTCHER, el
  cocinero), **barril** en la pesquera (FISHERMAN), **soporte de pociones** en la iglesia (CLERIC, viene en la
  plantilla `plains_temple_4`) y la **campana** del kiosco, que es el POI de **reunión** y va ahí a propósito (I28).
- **Nada más**: ni mesa de cartografía, ni atril, ni cortapiedras, ni alto horno, ni caldero, ni mesa de flechas. El
  mobiliario que se les parezca se hace con bloques que **no** son POI: las **pipas** de la taberna son `OAK_WOOD`
  **a propósito** (un `BARREL` sería el puesto del pescador) y el **horno normal** del desván no es puesto de nadie
  (el del cocinero es el **ahumador**).

**Medido** (aldea 2, centro `1414,1414`, nivel del pueblo `120`; `build/barraca_mesa.py`, que barre los bloques de las **tres**
aldeas del guardado): el único puesto que **no** era de un oficio del pueblo era la **mesa de cartografía de la
barraca** (`1371,120,1438`), y además caía en la celda de la **paca** del maniquí de entrenamiento sureste (el
constructor coloca el maniquí **antes** y la mesa se lo comía: el maniquí se quedaba **sin base**, con la calabaza y
las dos vallas en pie). La quita la **migración 60** (`quitarLaMesaDeLaBarraca`): idempotente, de **una celda** y sin
rehacer la barraca (su testigo es el hogar, I15) —si esa celda sigue siendo la mesa, pasa a ser la paca; lo que haya
puesto el jugador no se toca—.

**No tiene regla en el lint** (es un barrido de bloques, no un patrón de texto): se comprueba **contra el guardado**
con `build/barraca_mesa.py` (los puestos de la aldea con sus coordenadas, aldea por aldea) y
`build/barraca_mesa_repara.py` (el reparador de la migración 60, celda a celda y con la idempotencia).

### I32 · Un puesto de RONDA es una celda LIBRE y del MISMO lado de la reja

Un destino de ronda tiene que ser una celda donde el aldeano **quepa de pie** (nada sólido en la celda ni a la altura
de la cabeza, y suelo firme debajo) y que esté **del lado de la valla en el que está él**: si el puesto cae **dentro
de un cercado con portón**, el guardia no llega (el portón solo se abre cuando el aldeano **va a cruzarlo** y no con
un animal en el hueco, así que la navegación ni lo intenta) y se queda **empujando la valla**. Es el mismo fallo que
el pueblo ya tenía documentado para el almacén y el ahumador (*"la navegación no puede llegar a un bloque sólido y el
aldeano se queda dando vueltas alrededor"*, ver `VillageStorage.puntoDeApoyo`), pero con un **cercado** de por medio.

**Medido** (arnés, aldea 2, centro `1414,1414`, nivel del pueblo `120`, de día, guardia espadachín del puesto 0): el puesto del
corral era **dentro** del cercado (`puntoDeApoyoAnexo`, a **3,0** del portón) y el guardia se quedaba en
`1454,3,120,1412,3` —pegado a la valla oeste, a **4,0** del puesto— con `mejor = 4,08` que **no bajaba**, en **dos
rondas seguidas de 200 ticks**. Y cuando el portón se abría de casualidad y entraba, se plantaba **en el hueco del
portón** y la red de seguridad se lo cerraba **encima** (en el guardado del jugador la otra espadachín estaba en
`1455.62,120,1414.67`, que es el bloque del portón, con el portón `open:false`).

**Regla:** los puestos de la guardia alrededor del **corral anexo** van **fuera** de la valla (`base − ANEXO_RADIO −
2`), repartidos **a los lados del portón** (`PUNTOS_DEL_CORRAL`, la fila del portón **no se pisa**: es la única
puerta del rebaño) y **corridos a la primera celda libre** si el jugador ha puesto algo ahí (`puestoLibre`, que
**nunca** corre hacia el cercado). Y el puesto de la ronda general que caiga dentro del anexo se corre al **pasillo
de dentro del muro** (`FENCE_RADIUS − 2` = centro + 60, las dos celdas entre la valla ESTE del corral y la muralla);
`FENCE_RADIUS − 3` era **la propia valla** del corral (centro + 59).

### I33 · Rendirse en un puesto es SALTARLO (extiende I3)

I3 dice que un goal se rinde cuando **no se acerca**, no cuando pasa el tiempo. Falta la otra mitad: **qué hace al
rendirse**. Si el destino se recalcula **determinista** (una ronda, un punto fijo), volver a empezar con el **mismo**
destino es un **bucle infinito**: el aldeano empuja el mismo obstáculo cada 10 s para siempre y **nunca** avanza (el
jugador lo ve "dando vueltas sobre sí misma de manera errática" y con la etiqueta del puesto **clavada**).

**Medido** (arnés, aldea 2, de día): `STOP destino=(1458,120,1412) paso=3 stuck=200` → `START destino=(1458,120,1412)
paso=3` → otra vez la valla → otra vez `stuck=200`… en bucle; y las **dos** espadachines del guardado aparecían a la
vez en el **mismo paso** (el del corral) con la etiqueta "Patrullando el corral", o sea ninguna había avanzado.

**Regla:** un goal de ronda que se rinde **salta el puesto** (`paso++` y `return false`), y lo dice en el log
(`"no llego a ... me salto el puesto y sigo la ronda"`). El siguiente paso puede volver a intentarlo: la aldea
cambia sola (el jugador tala, construye, rompe...). **No tiene regla en el lint**: `stuckTicks < LIMIT` en
`canContinueToUse` aparece en **nueve** goals y en los de faena el destino **se vuelve a elegir** en cada arranque
(no hay bucle); una regla de texto daría nueve falsos positivos.

**Y desde la etapa H vale para TODOS los goals del pueblo** (era el fallo en los nueve: el jugador lo vio después con
Isidoro, un granjero "Guardando lo suyo" y **moviéndose errático**: se rendía a los 140 ticks y volvía a elegir el
mismo objeto). El mecanismo vive en **un solo sitio**, `VillageManager`:

- `marcarPuntoFallido(villager, punto)` — se llama **al rendirse** (en `canContinueToUse`, cuando
  `stuckTicks >= STUCK_LIMIT`) y apunta el sitio en los **datos persistentes** del aldeano (no en el goal, que se
  pierde al descargar el chunk). Deja en el log `"no consigue llegar a <pos>: lo deja por 5 min"`, que es lo que
  permite ver **qué** sitio del pueblo es el inalcanzable.
- `esPuntoFallido(villager, punto)` — lo **salta** la búsqueda del goal durante **5 min**: en los que eligen entre
  varios candidatos (el granjero, el ganadero, el leñador, el recolector) dentro del bucle, y en los que navegan a un
  único destino calculado (el pescador, el cocinero, el herrero, la taberna) **al elegirlo** (si está aparcado, el
  goal **no arranca** y espera un rato).

Cableado en los **nueve**: recoger, granjero (sus cinco búsquedas), recolector, leñador (árbol, claro y restos),
ganadero (animal, pareja y objetos), pescador, cocinero, herrero (almacén y taller, también al cambiar de fase) y
taberna (su mesa).

### I34 · Con un aldeano DENTRO del hueco de un portón NO se cierra (ni por el plazo)

La red de seguridad de los portones del anexo cierra un portón abierto más de 5 s **aunque haya alguien delante**
(esa regla existe para el aldeano que **trabaja al lado** del portón y no lo cruza nunca). Con un aldeano **dentro
del hueco** (`HUECO` = 1,5, no `ABRIR` = 2,6), cerrarlo lo deja **atrapado en el bloque** del portón: empuja y gira
sobre sí mismo y no puede salir hasta que alguien lo abra.

**Medido** (guardado del jugador, aldea 2): la guardia espadachín del puesto 1 estaba en `1455.62,120,1414.67` —el
bloque del portón del corral— con el portón **`open:false`**.

**Regla:** si hay un aldeano a `HUECO` del portón, no se cierra **por plazo**; el plazo sigue valiendo para el que
solo está **al lado** (`ABRIR`).

### I35 · El cupo de puestos de la MILICIA se CUENTA de los sitios del pueblo (no se escribe a mano)

El reparto de la milicia (`VillageManager.repartirGuardia`) cubre **un cupo por oficio** y lo que sobra es milicia. Ese
cupo era una **lista escrita a mano** en el gestor y se quedó con **SIETE** puestos (los de la etapa E): cuando
llegaron el **segundo granjero** (etapa F) y el **pescador** (etapa G) nadie la subió, así que para el reparto esos
dos oficios eran **siempre** "gente de sobra" y **la milicia se los llevaba** — y el daño no es cosmético: el
**compostero** del segundo granjero seguía **cogido** (`free_tickets=0`) mientras su dueño patrullaba, así que **un
parcela se quedaba sin nadie**, y dos pescadores dejaban la pesquera por la ronda.

**Medido** (aldea 2 del guardado del jugador, `build/milicia_cupo.py`, que aplica el reparto tal cual): con el cupo
viejo los sobrantes eran **3** (los dos pescadores y el segundo granjero, `9036d1d0`); con el nuevo, **1** (el
pescador que sobra). Y en vivo con el arnés: `[Village] 9036d1d0 ... deja la guardia y vuelve a su oficio` (el 2º
granjero **sale** de la milicia) y `Aldea 2: comida 64 puntos, 9 aldeanos` → con los 9 puestos cubiertos la milicia
queda **vacía** (es el diseño: hacen falta **crías**).

**Regla:** el cupo se **cuenta** de los sitios del pueblo (`VillageGenerator.puestosPorOficio()`, que cuenta
`VILLAGER_SPECIALTIES`) y **nunca** se escribe una lista paralela en el gestor (es I5 otra vez: la medida vive en un
sitio). Así no puede quedarse atrás cuando se añada un oficio. Y ojo con el detalle de por qué hay que contar
**por plaza** y no "¿tiene ese oficio?": el oficio lo da también **el bloque** (el `barril` es del pescador: quien lo
reclama se vuelve pescador, aunque el pueblo ya tenga el suyo) y **un aldeano curado** vuelve con su `VillagerData`
viejo y **sin** los datos del mod (medido: el segundo pescador de la aldea 2, `295c0896`, con la etiqueta *"Dionisio
(Guardia espadachín)"*, **sin** `DevilRpgGuardia` ni memorias: es el cuerpo curado de un guardia anterior, y en el log
está su `ZombieVillager`). Con plazas contadas, el que sobra es **uno** y el titular conserva su puesto.
*(Desde la etapa H el cupo son **once** plazas y, además, la aldea **poda** los duplicados: ver **I36**.)*

### I36 · Una profesión por estación, y la aldea la ADMINISTRA (poda de duplicados)

De dónde salen los titulares de más (**medido y deducido del código**, no supuesto):

1. **El bloque da el oficio**: el paquete `CORE` de vanilla trae `AcquirePoi` → `AssignProfessionFromJobSite`, y
   `VillagerProfession.NONE` tiene por adquirible **`ALL_ACQUIRABLE_JOBS`**: cualquier aldeano **sin oficio** reclama
   una estación **libre** y se vuelve de ese oficio. La aldea 2 tenía **un compostero libre** (el 3.er parcela) ⇒ el
   primer aldeano sin oficio que pasara por ahí se volvía un **tercer granjero** (y ese sobrante se lo llevaba la
   milicia ⇒ compostero cogido sin dueño trabajándolo: el daño de I35).
2. **`reponerProfesiones` da una plaza cuando cree que falta**: cuenta solo los aldeanos **cargados** dentro de
   `FALLEN_CHECK_RADIUS` (`muro + 44` = 106). Si el titular está en un chunk descargado o fuera del radio, el pueblo
   le da su plaza a otro y quedan **dos**. (Es la consecuencia 11 de la lista de abajo, ahora con salida.)
3. **Un aldeano curado** vuelve con su `VillagerData` (oficio) viejo y **sin** los datos del mod.

**Regla:** el pueblo **administra** sus oficios: en cada latido (`VillageManager.podarOficiosDuplicados`, justo
después de `reponerProfesiones`) se cuentan los titulares **por oficio** y, si hay más que plazas, los que sobran —en
orden **estable** por UUID— pierden el oficio **y su ticket** (`liberarPuesto`, I23: si no, la estación se queda
cogida para siempre) y vuelven al reparto: plaza libre si la hay y, si no, **gente de sobra** (la milicia o un
obrero). Con eso **"una profesión por estación"** deja de depender de quién esté cargado.

**Medido** (arnés, aldea 2, partida del jugador): censo de oficios estable
`{CRIA=1, butcher=1, cleric=1, farmer=3, fisherman=1, fletcher=1, nitwit=1, shepherd=1, toolsmith=1, weaponsmith=1}`
—**una** de cada, **tres** granjeros (sus tres plazas)— durante todo el rato que duró la medida.

**Y dos reparadores más en el mismo latido** (los otros dos lados del mismo problema, medidos en su guardado):

- **Tickets PERDIDOS** (`soltarTicketsPerdidos`): una estación con el ticket cogido (`free_tickets = 0`) pero **sin
  ningún aldeano que la tenga en el cerebro**. El juego solo suelta el ticket al morir el aldeano (I23), así que un
  ticket perdido deja la estación **muerta para siempre**. Medido: el **compostero del tercer parcela**
  (`1384,120,1448`) estaba así, y su titular (el tercer granjero) no lo habría podido reclamar nunca. Se sueltan los
  de los oficios a los que les **falta gente** (cupo contra titulares cargados), consultando los puestos ocupados
  **por el tipo del oficio** (`heldJobSite`): sin listas de coordenadas, vale para cualquier oficio.
- **Cada titular, con su estación** (`reclamarEstacionesDelPueblo`): un aldeano **con oficio pero sin `JOB_SITE`** va
  y reclama el puesto de su oficio (el libre más cercano; si no hay, uno con el ticket perdido, que se suelta y se
  vuelve a coger). Sin `JOB_SITE` vanilla **no le registra la actividad de trabajar** y el aldeano cae a IDLE. Medido:
  el **clérigo** tenía su soporte de pociones **libre** y el **ganadero** su telar con el ticket cogido sin dueño.
  Nunca se le quita el puesto a otro aldeano **cargado** que lo tenga en el cerebro.

### I37 · La aldea CRECE por encima de sus puestos (y las crías nacen SIN oficio)

La milicia se llena **con los hijos del pueblo**, que es como lo quiere el jugador: *"la milicia se va a ir llenando
conforme vayan naciendo y alcanzando la adultez aldeanos"*. Para eso hacen falta las dos mitades, y las dos estaban
rotas:

- **El camino de cría era INALCANZABLE**: la rama que hace nacer una cría pedía a la vez `slotDeProfesionFaltante < 0`
  (todas las especialidades vivas ⇒ ≥ tantos adultos como puestos) **y** `vivos < puestosDelPueblo()` ⇒
  **contradicción**: el pueblo no paría nunca por ahí y las crías que había eran las de vanilla (`feedVillagers`
  reparte pan para que críen). Ahora el tope es **`puestos + MILICIA_MAX`** (11 + 7 = 18): el pueblo cubre sus
  puestos y sigue creciendo para llenar la milicia.
- **Y nacía CON oficio**: `spawnOneVillager(..., vivos, true)` usaba el número de aldeanos vivos como **índice de
  plaza**, así que el aldeano número 10 nacía con el oficio de la plaza 10 = un oficio **duplicado** por construcción.
  Ahora la cría nace **SIN OFICIO** (`VillageGenerator.spawnBaby`): al crecer, el reparto le da una plaza si queda
  libre y, si no, es **gente de sobra** (milicia u obrero). Así el pueblo puede tener más aldeanos que puestos sin
  romper I36.

**Medido** (arnés, aldea 2): `[Village] Aldea 2 crece: aldeano 12/18 (comida 56)` con `CRIA=1` en el censo — la cría
nació por el camino del pueblo (no por vanilla) y sin oficio.

### I38 · Un contador de atasco NO se comparte entre dos destinos (extiende I3)

I3 dice que el contador de paciencia solo sube cuando el aldeano **no se acerca**, y para eso guarda la distancia
más corta del viaje (`mejorDistancia`). Lo que faltaba: **de qué viaje**. Si un mismo goal navega a **dos destinos
distintos** (dos "piernas") y las dos usan el mismo `mejorDistancia`, la segunda pierna se mide contra la distancia
que se alcanzó en la **primera** — y si la primera terminó cerca (a 2-3 bloques) y la segunda empieza lejos (a 90),
**cada paso de la segunda cuenta como no acercarse**: en 6 s (`STUCK_LIMIT`) el goal se rinde y aparca el destino
**estando aún a mitad de camino** (I33 convierte eso en 5 min tirados).

**Medido** (arnés, aldea 2, con el clérigo): el clérigo llena las botellas en la orilla (`lleno 3 botella(s) de
agua`, a ~3 bloques del agua y a **~90** del soporte) y **6 s después aparca su propio soporte** con
`no consigue llegar a BlockPos{x=1397, y=121, z=1371}: lo deja por 5 min`, estando todavía en `1410,121,1415`
(a **57 bloques**): la poción no llegaba a hacerse nunca. Con `mejorDistanciaAgua` (contador propio de la orilla) y
la vuelta al soporte **medida de cero** al terminar de llenar, la misma partida hace la cadena entera en 96 s
(`va a llenar ... orilla` → `lleno 3 botella(s) de agua` → `guardo una pocion en el almacen: Potion of Poison`) y
**no** aparca nada. Las líneas literales de las dos medidas están en `tools/arnes/medidas-clerigo-agua.txt`.

**Regla:** cada pierna (cada destino distinto) tiene **su** `mejorDistancia` y **su** contador, y al **cambiar de
pierna** (llegar a una, aparcarla o darse la vuelta) los dos se ponen a cero. Vale para cualquier goal con ida y
vuelta (el clérigo: puesto ↔ agua) y para los que cambian de fase con destinos que no se parecen (el herrero ya lo
hacía al cambiar de fase).

### I39 · Un añadido (porche, alero, cobertizo) LLEGA al muro que lo cobija

El error de esta familia es **un bloque de más hacia fuera**: se construye el añadido creyendo que su fila de dentro
es "la del muro" cuando la del muro es **otra** celda, y queda una **columna de aire** entre los dos. No se ve como un
agujero: se ve como un techito **suelto**, apoyado en sus postes y **sin tocar** la casa.

**Medido** (guardado del jugador, aldea 2, taberna en `1438,1428`, nivel del pueblo `120`; lo reportó él: *"el techito que está en
la entrada de la taberna está incompleto porque no conecta con la pared"*): la **pared** está en `x = bx` y el porche
salía hasta `bx-2` y `bx-3`, así que **`bx-1` estaba de aire en todas sus alturas: 7 de 7 celdas**. Con la fila que
faltaba —escalón en `bx-1` a la altura de la de dentro y su tablón de soffito debajo, de punta a punta— el arnés
headless midió `celdas del toldo PEGADAS a la pared: **7/7**` (escalón + soffito + **pared sólida** al lado), y el
reparador cambió **14 celdas** (migración 63), las mismas que había predicho la simulación sobre el guardado.

**Regla:** cuando algo se apoya en una construcción, la celda **pegada** es `base-1` (no `base-2`) y se **comprueba en
el guardado** que no quede **aire** entre los dos; la prueba barata es que la celda del **muro** que va al lado sea
**sólida** (medida: `dark_oak_planks`). Si el añadido está mal en aldeas ya construidas, el arreglo es **aditivo**
(`colocarSiEstaVacio`) siempre que se pueda: rellenar la fila que falta no puede comerse lo que haya puesto el
jugador, mientras que **mover** el añadido obliga a borrar el viejo.

### I40 · La valla de un parcela NO tiene escalones (ni para andar ni para saltar)

La valla de roble mide **1,5**, y un aldeano **anda** hacia arriba **0,6** (`maxUpStep`) pero **salta** ~**1,25**. De
ahí salen los dos escalones que el jugador vio: *"siguen subiendo a la valla para poder entrar en vez de usar las
compuertas"*.

- **Lo que se PISA a `nivel del pueblo`** (un bloque sólido pegado por fuera) da una tapa a **`nivel del pueblo+1`**: de ahí al lomo de la
  valla hay **0,5** y se **sube andando**.
- **Lo que se pisa a `nivel del pueblo+0,5`** (una **losa** a ras del suelo) está a **1,0** del lomo: se **sube saltando**.

**Medido** (arnés, aldea 2, partida del jugador copiada) — las **dos** causas, y las dos eran construcción del pueblo:

1. **El COMPOSTERO del granjero** (su puesto de trabajo) estaba a `corner.x-2`, **pegado** a la valla
   (`corner.x-1`), con la tapa a `nivel del pueblo+1`: el granjero se subía por su propio compostero. Se veía en el guardado en
   los **tres** parcelas (3 celdas de valla por parcela desde las que se podía subir, todas desde el compostero).
   **Migración 64**: el compostero pasa a `corner.x-3` (`COMPOSTERO_DX`), con una celda de aire entre él y la valla.
2. **Las LOSAS que tapan la ACEQUIA**, en sus **dos extremos**: la acequia va tapada con una losa (para que el agua
   no se congele y para que nadie se caiga dentro), la losa se pisa a `nivel del pueblo+0,5` y las **compuertas del parcela caen
   justo en la fila del medio** (el centro de los lados), así que el aldeano **saltaba la compuerta** desde la losa
   del extremo. Medido: **42** lecturas de un granjero de pie sobre la valla (`y = nivel del pueblo+1,5`) en una corrida de 4 min,
   **todas** en la fila de la acequia y en los extremos del anillo. **Migración 65**: los dos extremos de la acequia
   vuelven a ser **celdas de cultivo** (se quita la losa y el agua se vuelve tierra de cultivo regada), así que la
   capa que se pisa queda a la altura de la tierra (119,94) y desde ahí **no se llega** al lomo de la valla. De paso
   cada parcela gana **dos celdas plantables**.

**Regla:** alrededor de la valla de un parcela **nada que se pueda pisar** salvo el suelo del parcela. En concreto:
nada sólido pegado por fuera a la capa que se pisa (ni compostero, ni cofre, ni un poste), y la fila del agua va
tapada pero **no llega a la valla** (sus extremos son celdas de cultivo). Y el mismo patrón vale para cualquier
cerca del pueblo que quiera ser un cierre (el corral): si al lado hay una tapa, el cierre no cierra.

### I41 · El fuego se paga con LEÑA del almacén, y la RESERVA no se toca

Lo pidió el jugador: *"el smoker, el furnance y todos los aparatos donde se tenga que quemar necesitan ir por logs al
almacén para que se use de combustible y funcionen"*. Los dos aparatos que **queman** de verdad en el pueblo son el
**ahumador** del cocinero y la **fragua** del herrero (sus fundiciones); los hornos del mundo (cocina de la taberna,
desván de la posada y los dos de la herrería) son **decorativos** y no son estación de nadie (I31), así que no hay
nada que alimentar en ellos, y el **hogar** es un campfire de vanilla.

- **Un tronco por faena**: una tanda de cocina (hasta 8 piezas) y cada fundición (pepitas → lingote, chatarra →
  lingote, chatarra de oro → lingote) queman **un** tronco de los que el aldeano se ha traído del almacén.
- **La leña la trae el propio aparato**: el **cocinero** cruza el pueblo al almacén (`VillageStorage.puntoDeApoyo`) y
  se lleva hasta **4** troncos (`LENA_POR_VIAJE`); el **herrero** ya iba al almacén en su fase `RECOGER`, así que se
  lleva su tronco en el mismo viaje. Nada de combustible «de la nada».
- **La reserva de 32 (`RESERVA_LENA`) es un suelo duro para el fuego**: la madera es **también** la materia prima del
  herrero (1 tronco → 4 tablones → escudo, arco y flechas), así que `quitarLena` **solo** entrega el excedente por
  encima de la reserva. Con el almacén en la reserva el ahumador **se apaga** y lo dice en su etiqueta
  (*"Sin lena para el ahumador"*, con una línea de log una vez), y el herrero **no elige** las recetas que queman
  (se pone a lo que no gasta fuego: aserrar, palos, forjar). Ni el fuego ni el herrero **bajan de 32**.
- **La pierna de la leña tiene su propio contador de atasco** (extiende I38): son ~20-25 bloques de ida, así que con
  los 200 ticks (10 s) del puesto se rendiría a mitad de camino (el mismo fallo que se midió en el agua del clérigo).
  Su contador es `stuckLena` con `STUCK_LENA` = 20 s, y al volver a la cocina `mejorDistancia`/`stuckTicks` se
  **ponen a cero**: con el contador compartido, la vuelta parece «no acercarse».

**Medido** (arnés headless, partida del jugador copiada, día fijo) — las tres cosas:

```
[Village] El cocinero: cogio 4 tronco(s) del almacen para el ahumador (aldea 2; quedan 192 en el almacen)
[Village] El cocinero: 8 pieza(s) cocinadas con un tronco del almacen (aldea 2)      (x8 tandas)
[Village] El herrero de herramientas: Fundio 9 pepitas en un lingote (quemo un tronco del almacen)
--- y con el almacén en la reserva (34 troncos: solo 2 que quemar) ---
[Village] El cocinero: cogio 2 tronco(s) del almacen para el ahumador (aldea 2; quedan 32 en el almacen)
[Village] El cocinero no cocina: el almacen no tiene lena por encima de la reserva de 32 (aldea 2), asi que el
          ahumador se queda apagado
[Arnes] COMBUSTIBLE: lenaEnAlmacen=32 (reserva=32) carneCrudaEnDespensa=26    (clavado en 32, 20 lecturas)
[Village] El herrero de herramientas: Aserro un tronco en 4 tablones            (sin leña NO funde)
```

**Regla:** ningún aparato que queme funciona sin su tronco del almacén, y el fuego **nunca** toca la reserva. Todo lo
que se mide está en `tools/arnes/medidas-combustible.txt` y el barrido de la partida (aparatos + madera) en
`build/combustible_aldea.py`.

### I42 · La aldea ARRANCA con madera en el almacén (la remesa inicial de 128 troncos)

Lo pidió el jugador después de la regla del fuego: *"considera entonces que inicialmente tenga la aldea suficiente
madera en el almacén, unos 128 logs"*. Sin ella, una aldea **recién fundada** nace con el **ahumador apagado** y la
**fragua fría** (y sin tablones ni palos) hasta que el **leñador** tale los primeros árboles y los baje al almacén.

- **128 troncos de roble** (dos pilas completas, `REMESA_INICIAL_TRONCOS`), puestos **de una vez** en el almacén.
- **Solo al almacén VACÍO**: la misma regla que la remesa de la despensa (`VillagePantry.remesaInicial` → «si tiene
  cosas dentro, no se le añade nada»). Así una aldea **en marcha** —donde el recolector ya ha dejado algo— no recibe
  nada, y esto **no es un grifo de troncos** (habría que vaciar el almacén entero, y el pueblo lo mantiene con
  material).
- **Dónde se llama**: en el bloque de «asegurar» del **latido**, **justo después** de
  `VillageGenerator.asegurarAlmacen` (que es quien coloca el primer cofre doble). En la **misma pasada** en que el
  almacén nace ya tiene su madera, así que no hay ventana en la que el cocinero lo encuentre vacío. No hace falta
  migración: el bloque corre para aldeas nuevas y viejas (I6).

**Medido** (arnés: se vacía el almacén entero de la aldea 2, que es el caso de la aldea recién fundada):

```
[Arnes] REMESA: almacen vaciado (17 pila(s) fuera, 0 troncos antes): en la siguiente pasada del latido tiene que
        entrar la remesa inicial
[Arnes] COMBUSTIBLE: lenaEnAlmacen=0 (reserva=32) ...
[Village] almacen: remesa inicial de madera (128 troncos de roble para el fuego del cocinero, la fragua del herrero
          y su sierra)
[Village] El cocinero: cogio 4 tronco(s) del almacen para el ahumador (aldea 2; quedan 124 en el almacen)
[Arnes] COMBUSTIBLE: lenaEnAlmacen=124 ... (y no vuelve a subir: la remesa es UNA vez, no un grifo)
```

**Regla:** un almacén **vacío** es un almacén **sin madera**: se le pone la remesa inicial (128), una sola vez. Con
la reserva de 32, esa remesa deja **96** troncos para quemar y aserrar y **32** intocables para la madera del
herrero.

### I43 · Una cama son DOS POIs `HOME`: no se comparte, y el que no llega en 60 s la pierde

Lo vio el jugador en una captura: dos granjeros con la etiqueta **"Sin cama"** de pie en la huerta toda la noche, *"si
la aldea está repleta de ellas"*. Son **dos reglas de vanilla** las que se la quitaban, y las dos hay que respetarlas al
repartir camas:

- **Una cama son DOS puntos de interés `HOME`** (el bloque de la cabeza y el del pie), así que dos aldeanos pueden
  acabar con **una mitad cada uno**. El que se duerme pone `OCCUPIED` en las **dos** mitades y al otro —que está a ≤16
  bloques y **no** está durmiendo— el comportamiento `ValidateNearbyPoi` del cerebro le **borra el `HOME`**:
  `if (!poiManager.exists(pos, HOME)) erase(); else if (bedIsOccupied(level, pos, entity)) { erase(); release(pos); }`.
  Medido: Isidoro tenía la mitad de la cama del herrero (`1442/1443,131,1432`), el herrero se durmió y a Isidoro le
  borraron la cama; el latido se la volvía a dar (**la misma**) en bucle.
- **`SetWalkTargetFromBlockMemory`** (paquete `REST`, registrado para `HOME`): si el aldeano lleva **1200 ticks (60 s)**
  con `CANT_REACH_WALK_TARGET_SINCE` puesto —o sea, sin conseguir ruta a su cama—, hace `releasePoi(HOME)` +
  `erase()`. Es decir: **una cama a la que el aldeano no puede llegar se pierde sola en un minuto**, y el latido se la
  vuelve a dar… en bucle. Medido a resolución de tick: pérdida cada 60 s exactos, con la cama **libre, con POI y sin
  nadie durmiendo** (ni la rama (a) ni la (b) de `ValidateNearbyPoi`: el culpable era el minuto).

**Regla:** al aldeano sin cama solo se le da una cama que sea **suya y alcanzable**:

1. **No compartida**: ni la cama ni su **otra mitad** pueden estar en el cerebro de otro aldeano. El dueño se busca
   **alrededor de la cama** (`laTieneOtro`), no solo en la lista del censo (que se arma alrededor de la plaza): un
   granjero en su parcela o un leñador en la arboleda no están en esa lista y la cama parecía libre.
2. **No ocupada** (`BedBlock.OCCUPIED`, en cualquiera de las dos mitades) y **entera** (las dos mitades son camas).
3. **Alcanzable**: fuera de un parcela, solo si `villager.getNavigation().createPath(cama, 1).canReach()`. **Encerrado
   en un parcela** (cercado con valla y compuertas cerradas) sí vale la que más se acerca —es el rescate, y el goal del
   granjero lo saca por la compuerta (I44)—, pero **solo** en ese caso: una cama a la que no llega le cuesta el `HOME`
   a los 60 s. Medido: el herrero recibía una cama del dormitorio con **un muro de adoquín** de por medio (su ruta
   acababa a 2,00 bloques, y para acostarse hace falta ≤2,0) y no se dormía nunca.
4. **Y si el planificador no le deja dar los dos últimos pasos, el pueblo le lleva y le acuesta.** Hay camas a las que
   el juego **no le acerca a los 2,0** que pide `SleepInBed` aunque las tenga a la vista y pueda entrar en la
   habitación: **medido** con el herrero de herramientas (ruta de 25 nodos hasta `1447,120,1404`, dentro del
   dormitorio, y desde ahí las rutas a las celdas de al lado de su cama acababan a **2,00** y **3,00** bloques). En ese
   caso el reparto guarda una **celda de espera** (`celdaParaAcostarse`: la más cercana **alcanzable** desde la que
   **vea** la cama) y el latido hace dos cosas: le **manda** a ella (*"Yendo a dormir"*) y, cuando la tiene a la vista y
   a menos de 6 bloques, le **acuesta** (`acostarAlQueNoLlega` → `startSleeping`, la misma llamada que usa el juego).
   OJO con la línea de visión: **la propia cama no cuenta como obstáculo** (la mirada acaba dentro de su bloque, así que
   el raycast choca con ella y —si contara— no habría ninguna celda con vista: medido), solo bloquea un muro.
   Y la celda de espera **no exige que el planificador llegue**: vale la más cercana que el aldeano **vea** (a menos de
   6 bloques) y, si el planificador tampoco le lleva ahí, **se le mueve a ella** y se le acuesta. Una cama que se ve y
   está a un paso **no se descarta**: con camas de sobra, el que no duerme es el aldeano, no la cama.
   No es un teletransporte a ciegas: el aldeano **llega andando** (o se le acerca esos últimos bloques a la vista).

**Medido después** (misma partida, misma noche): **`CAMAS RESUMEN: adultos=11 conCama=11 COMPARTIDAS=0 SIN CAMA=0
DURMIENDO=11`** — el pueblo entero con cama **y durmiendo** — y **cero** pérdidas de cama en toda la corrida. Todo en
`tools/arnes/medidas-camas.txt`.

**Pendiente (dicho claramente)**: una **cama sin acceso** —con un muro o mobiliario que impide ponerse a ≤2,0— no se le
da a nadie y ese aldeano se queda sin cama. Es construcción/mobiliario del pueblo, no del reparto.

### I44 · El goal de portones RE-ELIGE, VALIDA su lista y hace REHACER el camino

Tres reglas que salieron del mismo encierro (el granjero que no podía salir del parcela a dormir):

1. **Re-elegir el portón si el que tiene no es el de al lado.** `portonMasCercano` solo se llama desde `canUse`, y
   `canUse` **no se vuelve a llamar mientras el goal está corriendo** (sigue mientras tenga un portón a menos de
   `RADIO`): un portón elegido a mala hora —la aldea a medio migrar, la casilla sin cargar— **se quedaba pegado para
   siempre**. Medido: el granjero tenía elegida la compuerta **norte** (a 7,09 bloques) en vez de la **este** (a
   **0,87**), así que «vigilaba» una puerta lejana y no abría la suya; por eso se pasaba la noche dentro del parcela con
   la cama al otro lado. Ahora, en `tick`, si `distancia > ABRIR` se vuelve a elegir la más cercana de verdad.
2. **Validar la lista guardada.** La lista de portones se cachea **una vez por goal** con el nivel del pueblo del momento: si el
   goal se creó con la aldea a medio migrar, sus posiciones caen al aire y el aldeano se queda **sin poder abrir
   ninguna puerta**. Ahora, si ninguna puerta de la lista está **cerca y es una puerta de verdad** (`FenceGateBlock`),
   se recalcula (como mucho una vez cada 5 s: el nivel del pueblo mira el terreno).
3. **Hacer REHACER el camino al abrir** (`abrir`): la ruta que traía el aldeano se calculó con la compuerta **cerrada**
   —el juego no le deja planificar a través de una puerta de valla cerrada—, así que acaba en su propia casilla y el
   aldeano **no se mueve**; la compuerta se cierra a los 5 s sin que nadie la cruce y vuelta a empezar. Al abrir se le
   borran `WALK_TARGET` y `PATH` (y se para la navegación) para que el cerebro vuelva a pedir el destino **con la
   compuerta ya abierta**.

**Y la celda de salida de un parcela es la de FUERA**, no la de dentro (`VillageGenerator.salidaDeLaParcela`): el goal
de portones solo abre si el destino del aldeano está **al otro lado** (`vaACruzar`); mandándolo a la celda de dentro
—la de entrar— la compuerta **no se abre** (medido: el granjero se quedaba en `1394,119,1452`, pegado a la valla).

### I45 · El aldeano CIERRA la puerta que cruza (y no toca las que no son suyas)

Lo pidió el jugador: *"los aldeanos cuando vayan a dormir tienen que cerrar la puerta porque todas la dejan abierta"*.
El juego tiene su comportamiento para cerrarlas (`InteractWithDoor` + la memoria `DOORS_TO_CLOSE`), pero **con los
aldeanos del pueblo no cierra nada**: medido con el arnés al empezar la noche, **8-9 puertas de madera abiertas** en el
recinto y ninguna se cerraba sola. Como con las puertas de valla ({@code VillagerGateGoal}, que el juego no deja abrir
a un aldeano), **el pueblo lo hace por su cuenta** (`VillagerDoorGoal`, sin banderas):

- Solo mira puertas **de madera** (`DoorBlock.isWoodenDoor`; las de hierro no las puede abrir un aldeano) **abiertas**
  y **pegadas al aldeano** (en su casilla o al lado: la que está cruzando).
- Se apunta que la ha **usado** cuando está **en el hueco** (a menos de 1,5). Una puerta que solo tiene al lado —o la
  que **el jugador** dejó abierta y el aldeano pasa por delante— **no se toca**: no es suya.
- Cuando ya ha pasado al otro lado, la cierra (`DoorBlock.setOpen(villager, level, estado, pos, false)`: cierra las dos
  mitades y suena) tras unos ticks de cortesía.
- Y **no se le cierra a un jugador al lado** (a menos de 2,5).

**Regla:** el pueblo cierra lo que **usa** (la puerta que cruza, y el portón de valla que abre, I44) y **no toca** lo
demás: las puertas que el jugador deja abiertas a propósito se quedan como están. Medido: **36 cierres** en una corrida
de día, cada uno con su aldeano al lado (`PUERTA CERRADA en 1443,120,1401 (aldeano(s) al lado: 9e0ed6e3)`), y el
contador de abiertas **baja de 8-9 a 4** (las que quedan son de la posada, que nadie cruza de día).

### I46 · Las CAMAS se reparten también a las CRÍAS y aunque haya monstruos dentro de la aldea

Dos causas del mismo cartel, *"Mauricio sigue sin ir a buscar cama y hay varias en la taberna"* (con captura:
`Mauricio (Sin oficio) · Sin cama`):

1. **Las crías cuentan.** `reclamarCamasDelPueblo` las **saltaba** ("una cría duerme con el pueblo"), pero vanilla **sí**
   deja que una cría reclame `HOME` —en su propia aldea, Ubaldo y Nicasio (crías) la tienen— y la etiqueta de la
   **noche** mira la rama de descanso **antes** que la de cría, así que a una cría sin cama se le pone **"Sin cama"**:
   el jugador veía un cartel pidiendo una cama sobre un aldeano al que el reparto **ignoraba a propósito**. Mauricio
   (`2b322f2d`) y Leoncio (`2a04aa3e`) eran crías y se quedaban de pie.
2. **El reparto de camas NO depende del "latido en paz".** Vivía en `prepareRepairs` (dentro de `tickVillageLife`),
   detrás de `!isUnderAttack(...)` y de `hayEnemigosDentro(...) -> continue`: con un monstruo dentro del recinto —y la
   noche del asedio es cuando más falta hace una cama— **nadie** recibía cama (y, de paso, el estado del pueblo se
   quedaba congelado). Ahora va en `atenderCamasDelPueblo`, llamado desde `manageNearby` **fuera** de las dos guardas
   (solo se salta una aldea **caída**).

**Regla:** todo aldeano **adulto o cría** con `FENCE_RADIUS + 44` de la plaza acaba con **cama propia**, y la recibe
**también** con la aldea bajo asedio o con monstruos dentro. **Quien mide tiene que contar lo mismo que el mod**: el censo
del arnés medía **64 bloques y solo adultos**, y con esos dos recortes decía `SIN CAMA=0` mientras el jugador veía lo
contrario (ahora: 106 y con crías). Medido (noche fija, un aldeano-zombi plantado dentro → `UN MONSTRUO DENTRO: SI … latido
cortado`): **antes** `aldeanos=15 (adultos=11 crias=4) conCama=13 … SIN CAMA=2 2a04aa3e(none,cria) 2b322f2d(none,cria)
DURMIENDO=6`; **después** los dos reclaman cama (`1372,124,1433` y `1370,124,1433`) y `conCama=15 … SIN CAMA=0
DURMIENDO=12`. Y el mod avisa con **nombres** cuando alguien se queda sin cama (una vez por cambio, no cada latido).

### I47 · Una puerta NO se cierra con alguien dentro del hueco

El jugador lo vio: *"estaba en el estado «cerrando la puerta» pero un aldeano lo movió y empezó a caminar
erráticamente"*. El goal del pueblo (I45) cerraba **5 ticks después** de que el que la cruzó saliera del hueco, **sin
mirar quién más había dentro**: dos aldeanos cruzando seguidos (lo normal al irse a dormir) y la puerta se cerraba
**encima del segundo**, que queda atrapado contra su caja de colisión —vibra, anda a tirones y empuja al primero—.

**Regla:** antes de cerrar se comprueba que **no haya nadie en el hueco**: las **dos mitades** de la puerta y
**cualquier entidad** (no solo un jugador, que ya tenía su guarda de 2,5). Si hay alguien, no se cierra y se vuelve a
esperar. El arnés lo cuenta en su barrido —**centro de la entidad dentro de la celda** de la puerta: con la caja de
colisión rozando la celda salen falsos positivos—: `PUERTAS DE MADERA ABIERTAS … (cerradas CON alguien dentro: M)`.
Medido en el mismo mundo, con y sin la guarda: **sin** ella,
`PUERTA CERRADA CON ALGUIEN DENTRO en 1443,120,1401: villager pos=(1443.34,120.00,1401.52) velocidad=0.00` (atrapado y
parado: el estado del que se quejó el jugador) y el contador en **1**; **con** ella, ese caso es **0 en todos los
barridos** y las puertas se siguen cerrando (**8 cierres**, con la etiqueta "Cerrando la puerta" del goal puesta en el
que la cierra; el contador de abiertas baja de 6 a 4).

### I48 · El cocinero cocina EN la cocina, viendo el ahumador

Lo reportó el jugador con captura: *"El cocinero está cocinando FUERA de la taberna. Esto no debe ser así, debe estar
adentro"*. El goal daba por llegado al cocinero mirando **solo distancias** (`REACH = 6,5` a la casilla de la cocina y
8,0 al ahumador) y **nada del camino**, así que cocinaba desde la plaza (a 5,76 de la casilla, `VEelAhumador=NO`) y
desde el comedor a través del tabique (a 6,19, `VEelAhumador=NO`).

**Regla:** el cocinero trabaja **solo** desde la casilla de delante del ahumador (`REACH = 2,0`) y **viendo** el
ahumador: `VillageManager.hayVistaLibre` (rayo de colisión: vía libre o choque contra el propio objetivo; es la misma
comprobación que usa el sueño para no acostar a nadie a través de un muro). Y antes de apretar el alcance hay que
**comprobar que la ruta llega** (`ruta: a1=19n alcance=SI fin=1442,120,1429 dFin=0.00`): si no llegara, el goal se
rendiría con el aparcado de I33 y la aldea se quedaría **sin cocina**. Medido después: `dentroDeLaTaberna=SI
VEelAhumador=SI dCasilla=0,52` y `El cocinero: 8 pieza(s) cocinadas con un tronco del almacen`.

### I49 · El SELLO no puede tumbar el servidor (un spawn sin tipo no es un spawn)

`EntityJoinLevelEvent` entrega también lo que entra al mundo con `addFreshEntity` —mecánicas del mod, otros mods,
`/summon` de código—, y ahí `mob.getSpawnType()` es **`null`**. `esSpawnQueElSelloCorta` hacía `switch (tipo)` sobre él:
`NullPointerException` y **el servidor entero al suelo** (medido: al plantar el arnés un aldeano-zombi dentro de una
aldea protegida, `Cannot invoke "MobSpawnType.ordinal()" because "tipo" is null`). El sello solo corta lo que **sabe**
que es un spawn natural.

**Regla:** ningún camino del sello (ni del aura) puede **desreferenciar** el tipo de spawn: sin tipo, **pasa** (lo que
carga del guardado y lo que sueltan el jugador o el mod ya tenían su trato aparte). Un evento de entrada al mundo
**nunca** puede tirar el servidor.

### I50 · Una construcción de PLANTILLA no puede quedarse con un hueco que el PLANO no recuerde

Lo vio el jugador con captura: *"¿qué ves de extraño en esta casa? ¡si le falta completarse a la pared! corrígelo y
checa que el cofre no estorbe"*. Medido en su guardado: la casa `plains_medium_house_2` tenía **aire** en dos celdas de
su pared oeste (`1427,120,1392` y `1427,121,1392`, un boquete de 1x2 junto a la puerta) **donde su plantilla pide
adoquín**; y el **plano de la aldea tampoco tenía esas celdas**, porque el plano de una aldea **migrada** se captura
**escaneando el mundo** y el escaneo **descarta el aire**: el hueco ya estaba cuando se capturó y se volvió "lo
correcto". Con el hueco fuera del plano, el **obrero no tenía nada que reponer**: el agujero era invisible para el
pueblo.

**Regla:** cada construcción de plantilla (las 4 casas, la iglesia y la herrería) se compara con **su plantilla**
—`VillageGenerator.cerrarHuecosDeLasCasas`, con los mismos sorteos deterministas que `generate`— y se rellena **sólo lo
que la plantilla pide y el mundo tiene en AIRE**:

1. **Lo que ya hay no se toca** (cofres, camas, puestos de trabajo, lo del jugador): sólo se rellena el aire. Medido:
   el cofre de `1428,120,1392` —pegado al hueco— queda con sus 27 huecos y **los mismos objetos** antes y después, y el
   bloque nuevo se pone en la celda del hueco, a su lado.
2. **Si la plantilla no encaja con el mundo** (menos de la mitad de sus celdas coinciden), esa construcción no es la
   de esa plantilla y **no se toca nada**: un error de cálculo no puede llenar de bloques una casa ajena.
3. **Lo repuesto entra en el plano** (`Blueprint.conCelda`): si no, el obrero no lo mantendría (I8).
4. **Es idempotente** y lo llama el latido (aldea en paz): cada casa escribe sus huecos **una sola vez**.

Medido: `2 hueco(s) … 1427,120,1392(cobblestone) 1427,121,1392(cobblestone)` en la casa del jugador y, de propina, **2
huecos en la fragua de la herrería** (`1423,120,1368/1369`, la **lava** de la plantilla de herrero, que el guardado
también había perdido) → `Aldea 2: 4 hueco(s) de las casas del juego tapados desde su plantilla`.

### I51 · La cosecha del granjero NO se queda en el suelo (la barre él)

Lo reportó el jugador: *"los granjeros están dejando muchos vegetales en el suelo cuando cosechan"*. Medido con el
arnés: **502 lecturas de vegetal tirado** en los parcelas sobre 345 barridos, con **edad mediana 1077 ticks (54 s)**,
máxima **4597 (230 s)** y **3 zanahorias todavía al final** de la corrida (a punto de desaparecer a los 5 min). Y no era
sólo "no me cabe": la granjera tenía **2 huecos libres de 8**. Parte de lo que cae lo suelta el **propio juego** (su
faena `HarvestFarmland` cosecha con `destroyBlock(..., true)` y espera que el aldeano **pise** el objeto), y el
**recolector no puede entrar** en las parcelas (están cercadas y las compuertas de valla no las abre un aldeano).

**Regla:** en la huerta, **el que ensucia barre**: el granjero es el único que puede entrar en su parcela, así que
(`VillagerFarmGoal`):

1. **Barre su parcela** (`Tarea.RECOGER`): el objeto caído más cercano **dentro del parcela en el que está** —trigo,
   zanahoria, patata, betabel y las semillas que no le sobren—, y **sigue con el siguiente** mientras le quepa. Lo que
   no le quepa se queda en el suelo (nunca se borra nada del pueblo).
2. **No cosecha lo que no le cabe** (`leCabeLaCosecha` con `Block.getDrops` **antes** de romper la planta): se va antes
   a la despensa y la cosecha se queda en la planta. Si la despensa está llena y no le deja hueco, se apunta
   (`despensaNoTraga`) para no quedarse en un bucle de viajes: entonces cosecha y lo que sobre **lo barre él**.
3. **El betabel entra en la lista blanca del recolector** (`esDelPueblo`): el juego sólo deja recoger
   BETABEL_SEMILLAS, así que un betabel caído **no lo cogía nadie**.

Medido, mismo mundo y mismos barridos: de **502 lecturas (mediana 54 s; 340 por encima de 30 s)** a **63 lecturas
(0,38 por barrido; mediana 6 s; sólo 3 por encima de 30 s)**, y lo único que se ve caer son las **semillas del
compostero**, que se caen a propósito. Y el granjero no pierde su faena: en la corrida salen 143 etiquetas
"Recogiendo lo que se cayo", 115 "Cosechando" y sus viajes con "Guardo N en la despensa". **La faena del juego
(`HarvestFarmland`) no se quita** —la API de `Brain` no permite quitar una sola faena—, así que sigue soltando lo suyo;
lo que ya no pasa es que eso se quede ahí.

### I52 · El reloj de la comida de una CRÍA no corre (y un aviso dice lo que se ha MEDIDO)

El jugador, con la captura del cofre lleno de comida delante: *"me dice que la aldea pasa hambre y que la despensa
está vacía, sin embargo hay bastante comida"*.

**Medido** en su guardado y su log (aldea 2, centro `1414,1414`, nivel del pueblo `120`; `build/hambre_medida.py` vuelca la comida
de cada aldea y la marca `DevilRpgUltimaComida` de cada aldeano):

| Qué | Lo que decía |
|---|---|
| El chat (04:01:17) | `La aldea pasa hambre: la despensa esta vacia.` |
| El mismo latido | murió `Ubaldo (Sin oficio)`, *"de hambre (19 min sin comer)"*, en `1442,121,1439` (el hueco de la escalera de la taberna) |
| La despensa | `comida 64 puntos` en el latido (es `MAX_FOOD`, el tope del contador) y **986** en el canto del pescador; `Food: 64` en el guardado |
| Los adultos | los **once** con la **misma** marca `DevilRpgUltimaComida = 104400` (el `gameTime` del guardado es `104794`): el reparto les llegaba a todos |
| Las crías | con la marca del día que nacieron: Mauricio `86400`, Nicasio `92400` |

**La causa (dos capas).** Ubaldo era una **cría**:
1. **A su reloj nadie le daba cuerda.** `repartirRaciones` la salta a propósito (una cría mama de la aldea y no gasta
   ración) y `pasarHambre` también, así que su marca se estrenaba el día que nacía (la estrena `ultimaComida` la
   primera vez que el latido la ve) y **no se volvía a tocar en toda su infancia**. El día que **creció** —vanilla,
   **24000 ticks (20 min)**— dejó de ser cría y en el **primer latido** llevaba 20 min "sin comer": pasó el umbral de
   muerte (`STARVATION_DEATH_TICKS` = 10 min) y **murió en el acto**, con la despensa llena. Los **19 min** del log
   son exactamente la infancia de la cría (la marca se estrena hasta 10 s después de nacer).
2. **El aviso no miraba la despensa.** Se escribia con `algunaBocaSinComer` y decía *"la despensa esta vacia"* sin
   leerla.

**Regla:** (a) a la cría **se le refresca la marca** mientras es cría (no basta con saltársela): su reloj de comida
**no corre** hasta que es adulta, y así el día que crece come como cualquier adulto; (b) el aviso **dice lo que se ha
contado** (cuántas bocas sin ración y cuántos puntos quedan): *"la despensa está vacía"* solo si de verdad no hay ni
un punto; y (c) la comida **no cuelga de un tick del mundo**: `repartirRaciones` salía de vacío si
`gameTime % EAT_INTERVAL_TICKS != 0` ("las raciones se reparten en el latido del minuto"), así que **un solo tick
perdido** —el jugador lejos, o el latido cortado con monstruos dentro (I12/I46)— se llevaba por delante la comida de
**todo** el pueblo (y la siguiente no llegaba hasta el minuto siguiente). Ahora **la pide el aldeano que hace más
tiempo que no come** (`laMasVieja`): cuando ese cumple su intervalo, come el pueblo que esté esperando —el grupo
sigue sincronizado porque una comida los marca a todos a la vez, así que se sigue pagando **de una sola vez** y sin
regalar una hogaza por boca (ver el aviso del método)—.

**No tiene regla en el lint** (es el orden y el reloj de un bucle, no un patrón de texto): se comprueba **contra el
guardado** con `build/hambre_medida.py` (la comida de cada aldea y la marca de comida de cada aldeano, con el
`gameTime` del guardado para saber **quién** lleva sin comer).

### I53 · Un parcela sembrado se mantiene sembrado (el granjero también SIEMBRA la celda vacía)

El jugador, mirando su parcela: *"¿por qué hay partes de la parcela que no tienen plantado nada? se supone que los
granjeros deben tener todas ocupadas"*.

**Medido** en su guardado (`build/huerta_vacias.py`, celda a celda, aldea 2 nivel del pueblo `120`): los tres parcelas tienen
**66, 69 y 71** de sus **72** celdas plantables ocupadas, y las **16** que faltan son `farmland` **con el hueco de
arriba libre** (sembrables y vacías), **casi todas en los carriles por los que se entra y se sale del parcela** (los
dos extremos de la acequia y las columnas de los lados). En la **aldea 0**, que lleva más tiempo sin verse, faltan
**147 de 216** (parcela 0: 70 de 72; parcela 1: 14 —13 vacías y una calva—; parcela 2: 63). *(Y ojo con lo que **no** es
un hueco: los cultivos de **edad 0-1** son dos píxeles verdes y desde arriba parecen tierra —en el parcela 1 eran
**30 de 69**, el 43%—; eso es lo normal, porque el granjero replanta cada celda que cosecha.)*

**Causa (y es de ORDEN, como I25 y I51).** El granjero tenía **dos** faenas de la tierra —cosechar lo maduro y labrar
la calva, que alternaban desde el arreglo de I25— y **sembrar iba DETRÁS de las dos**. Con tres parcelas (216 celdas)
**siempre** hay algo maduro en alguno, así que el paso `PLANTAR` no se alcanzaba **nunca**. Y las celdas se vacían
solas: el **cerebro del aldeano** tiene su propia faena de granjero (`HarvestFarmland`, I51) y **solo replanta si
lleva semillas**, y lo que se **pisa** (I25) se vuelve a labrar pero **nadie lo siembra**. La parcela, entonces,
**solo perdía celdas**.

**Regla:** las **tres** faenas de la tierra **rotan** (`FAENAS_DE_LA_TIERRA` en `VillagerFarmGoal`: cosechar, labrar
y **sembrar**), así que una celda vacía se recupera en la siguiente vuelta en vez de esperar a que no quede nada
maduro (que no pasa nunca). La siembra sigue exigiendo lo de siempre: semillas **en la mano** (si no las tiene, el
paso de recambios lo manda a la despensa) y el hueco de arriba **libre** (I11: no se arranca ningún cultivo).

**No tiene regla en el lint** (es un orden de faenas, no un patrón de texto): se comprueba **contra el guardado** con
`build/huerta_vacias.py`, que vuelca los tres parcelas celda a celda (cultivo con su **edad**, tierra vacía y calva)
y cuenta las celdas que no tienen nada.

### I54 · El HUECO de un portón es SAGRADO (ni un farol: deja la puerta INSERVIBLE)

El jugador: *"el ganadero quiere ir a la taberna y no puede, la única salida está obstruida por una lámpara"*.

**Medido** en su guardado (aldea 2, centro `1414,1414`, nivel del pueblo `120`; `build/anexo_porton.py` y, ya versionada, la
auditoría):

- El **portón del corral** (`1455,120,1414`, `oak_fence_gate[facing=west]`) tenía un farol **en la celda de la
  cabeza del cruce**: `(1455,121,1414)` = `lantern` **posado sobre la propia hoja** (`debajo=oak_fence_gate`); las
  dos celdas de al lado y las otras dos capas estaban libres.
- El **plano también pedía ese farol** (`palette[51] = lantern`, con sus vecinas fuera del plano), así que el
  obrero lo habría repuesto.
- La ganadera **Obdulia** estaba **dentro** del corral (`1460.9,120,1418.9`) y con el **almacén aparcado** de no
  poder llegar (`DevilRpgPuntoFallido` = `1461,121,1434`, el punto de apoyo del almacén).
- Auditados **los 14 portones** de las tres aldeas del guardado (12 de los parcelas, el del corral y el del
  gallinero), el **único** tapado era ése.

**Por qué deja la puerta inservible.** El aldeano mide **1,95**: al cruzar ocupa la celda de la hoja **y la de
encima**, y un farol **tiene caja de colisión**. Con el farol ahí su caja no cabe, la **navegación no encuentra
camino** por el portón —así que el `VillageGateGoal` no llega ni a abrirlo, porque el aldeano no se acerca— y el que
está dentro **se queda encerrado**: no puede ir a la despensa, ni al almacén, ni a la taberna.

**De dónde salió.** El layout **viejo** de las luces de la cerca del corral ponía un farol en el **medio de cada
lado** de la valla (y otro en el centro), y el medio del lado **oeste es el portón**: quedó en el mundo y en el
plano. El código de hoy reparte los faroles por las **cuatro esquinas y los cuatro medios lados**
(`k = ±(ANEXO_RADIO − 2)`), que **no** pasa por el portón… pero tampoco lo quitaba. Y la autocomprobación
(`auditarFarolesFlotantes`) **no lo escribe**: ese farol *sí* tiene apoyo; el problema es que el apoyo es la puerta.

**Regla:**
- **Nada sólido en el carril de un portón**: la hoja y las dos celdas de al lado, en la capa que se pisa **y en la de
  la cabeza**. En particular, `farolSobreElPoste` **no pone un farol sobre una puerta de valla** (`FenceGateBlock`):
  devuelve 0.
- Al que **ya** está, se le **muda el farol a un poste de al lado** (`despejarElHuecoDeLosPortones`, idempotente, en
  el latido): se quita del carril y se posa en el primer poste de la valla con el hueco libre (nunca se tira: la luz
  del pueblo se queda donde hacía falta); si no hay poste libre, se quita y ya.
- **Y la celda sale del PLANO** (`Blueprint.sinCelda`): si el plano sigue pidiendo el farol, el obrero lo repone en la
  siguiente pasada.
- Los portones salen de **una sola lista** (`VillageGenerator.todosLosPortones`, I4): la usan el goal que los abre
  (`VillageGateGoal`), el despeje del hueco y la auditoría.

**Se comprueba con `tools/audita_aldea.py`** (apartado **F**, *portones con el hueco tapado*: mira la capa de la
cabeza de las tres celdas de cada portón y **salta el del gallinero**, que es un hueco de un bloque a propósito —
los pollos pasan, los aldeanos no—) y con `build/portones_farol.py` y `build/anexo_porton.py`, que vuelcan el corral
y sus portones celda a celda.

> **De propina, I6: lo que ya está bien no se reconstruye.** `posarFarolesFlotantes` quitaba y volvía a poner **los
> doce faroles del corral en cada latido** —el log lo escribia cada 10 s (*"14 faroles puestos en la cerca del corral
> anexo"*, para siempre)— porque daba por *flotante* cualquier farol que estuviera a 1-3 bloques del apoyo. Ahora un
> farol **a un bloque del apoyo y posado** es *su* farol y no se toca: solo se muda el que **cuelga** de un poste
> (I14) o el que quedó a 2-3 bloques.

### I55 · Lo que el CLIENTE necesita para dibujar va SINCRONIZADO (los datos persistentes no viajan)

El jugador: *"cambia el render de los guardias para que se vea que están usando armadura y las armas que llevan"*.

**Medido en el código**: el modelo y el renderer del guardia ya existían (`GuardVillagerModel` = cuerpo de jugador +
cabeza de aldeano, con las capas de vanilla `HumanoidArmorLayer` e `ItemInHandLayer`, y `GuardVillagerRenderer`
registrado **en lugar** del de vanilla, que delega en él para los aldeanos normales)… y **no se veía nada**:
`VillagerGuardGoal.esGuardia` leía la marca de los **datos persistentes** del aldeano
(`villager.getPersistentData()`), que son **solo del servidor**. En el cliente esa marca está **siempre vacía**, así
que `esGuardia` devolvía `false` para todos, el renderer se iba por la rama del aldeano normal y **ningún guardia
enseñaba su armadura ni su arma** (que sí llevaba puestas: el equipo de un mob lo manda el servidor en
`ClientboundSetEquipmentPacket`, `ServerEntity` lo hace para **cualquier** `LivingEntity`).

**Regla:** la marca de verdad sigue en los datos persistentes (servidor), y se **espeja** en una attachment
**sincronizada** (`ModCapabilities.VILLAGER_GUARD`: 0 = no es guardia, 1 = espadachín, 2 = arquero) con
`VillagerGuardGoal.sincronizarMarcaDeGuardia`, que **solo escribe cuando el valor cambia** (nada de un paquete por
aldeano cada latido) y la llaman el alistamiento, la baja y el reparto de la milicia (que pasa cada latido). Y las
lecturas (`esGuardia`/`tipoDe`) miran **las dos**: en el servidor manda la marca, en el cliente la copia.

**Ojo, la lección es general**: cualquier dato que el **render** necesite (o el HUD, o el nombre) **tiene que viajar
al cliente** — datos persistentes, `SavedData` o campos del servidor no llegan. Lo que ya viaja solo: el **equipo**
del mob (manos y armadura) y los atributos sincronizados. Se comprueba en juego (ver el modelo y el equipo puestos);
en el guardado, la copia sincronizada queda escrita en el aldeano, así que `build/aldeanos_equipo.py` puede
comprobar que el guardia la tiene.

### I56 · El herrero ROTA entre transformar materiales y fabricar (si no, la armadura no se hace NUNCA)

Lo pidió el jugador tras perder la milicia: *"revisa que el herrero correspondiente esté haciendo armaduras y armas
y que los guardias se estén equipando"*.

**Medido en su log** (aldea 2): la herrera de **herramientas** (Josefa, la que hace la armadura) se pasó la sesión
entre `Hizo 4 palos` y `Aserro un tronco en 4 tablones`, y en el **almacén no había ni una pieza de armadura**
(tenía **19 de cuero** y **8 lingotes de hierro**: material de sobra para cascos, petos, grebas y botas). Su
`elegirReceta` era una **cascada**: primero la transformación de materiales (pepitas y chatarra → lingotes, cuero
viejo y carne → cuero, troncos → tablones, tablones → palos) y **al final** la fabricación; y la transformación
**no se acaba nunca**, porque sus objetivos (32 tablones, 64 palos) se los come **el otro herrero** (el de armas
gasta palos en arcos y flechas y tablones en escudos). La fabricación de armadura no se alcanzaba **jamás**.

**Regla:** el herrero **alterna** una faena de **transformación** y una de **fabricación** (`turnoDeFabricar`, ver
`elegirReceta`): con las dos colas vivas, la armadura sale al mismo ritmo que el resto. Es la lección de **I53** otra
vez: *un paso que va detrás de otro que no termina nunca no se alcanza jamás*.

### I57 · La cama de un aldeano está en SU planta (y una cama que no alcanza se le CAMBIA)

El jugador: *"Zacarías según va a dormir pero está afuera y no toma cama"*.

**Medido en su guardado** (aldea 2, nivel del pueblo 120): Zacarías (`Sin oficio`) tenía por cama la de la **posada**
(`1446,125,1429`, segunda planta de la taberna) y estaba en la calle, en `(1446,120,1427)` — **la misma X/Z, una
planta más abajo**— con la etiqueta *"Yendo a dormir"* y sin acostarse. La celda de espera que le calculó el reparto
era `(1446,125,1427)`, también **arriba**. Y el log lo escribia en bucle para varios aldeanos
(`no llega a su cama por el camino del juego: se le da 1446,125,1429 y se le mandará a 1446,125,1427`).

**Causa (dos capas).**
1. **La celda de espera podía estar en otra planta.** `celdaParaAcostarse` tiene dos pasadas: la primera exige que el
   aldeano **llegue andando** (`canReach`), y la segunda —el último recurso de I43— aceptaba **cualquier celda que
   viera**, pensada para *"los dos últimos pasos"* (el herrero que se quedaba a 2,00 bloques de su cama). Con una cama
   de la posada, esa segunda pasada elegía una celda **cinco bloques por encima** del aldeano: se le mandaba a ella,
   el planificador le dejaba abajo (o el cerebro le devolvía el destino a la cama, que no alcanza) y el aldeano se
   quedaba plantado **debajo** de su cama para siempre.
2. **Y nadie le cambiaba la cama.** `reclamarCamasDelPueblo` solo da cama al que **no tiene** `HOME`: un aldeano con
   una cama inalcanzable se quedaba en el bucle *reclamar → no llegar → vanilla le borra el HOME a los 60 s →
   reclamar la misma*.

**Regla:** (a) la celda de espera del último recurso tiene que estar a **menos de `PASO_A_LA_ESPERA` (3) bloques** y
en la **misma planta** (o pegada) que el aldeano: si no, esa cama **no es para él** y el reparto prueba la siguiente;
(b) el aldeano que **no se acerca** a su cama en `LATIDOS_PARA_RENUNCIAR_A_LA_CAMA` (6 latidos = 1 min, la regla de
I3: atascado = no acercarse) **la suelta** (con su **ticket**, I23: si no, la cama queda muerta para todos), se le
**aparca el punto** (I33) para que el reparto no se la vuelva a dar y se le busca otra; y (c) el reparto **salta las
camas aparcadas** de ese aldeano. Un aldeano que va andando a su cama desde lejos **no** pierde nada: el contador
solo sube cuando no se acerca.

**Se comprueba contra el guardado** con `build/aldeanos_equipo.py` (la cama de cada aldeano, si está durmiendo y su
posición: la cama y él tienen que estar en la misma planta) y en el log (`no consigue llegar a su cama … se le da
otra`).

> **Ampliación (el guardia bloqueado en la posada).** El jugador: *"el guardia se quedó bloqueado… dice que va rumbo
> al almacén pero no se mueve"*. Medido en su guardado (aldea 2): **Mauricio** (guardia espadachín) en
> `(1455,125,1435)` — la **posada** (segunda planta de la taberna) — con la etiqueta *"Yendo al almacén"* y sin
> moverse, y su cama en `(1452,125,1441)` (arriba también); y la celda de espera de otra cama de la posada
> (`1446,125,1429`) salía en **`1446,125,1427`**, que está **dos bloques al norte, FUERA del edificio** (los aldeanos
> aparecían en `1446,120,1427`: la calle, justo debajo). Dos causas, las dos de la *celda de espera*:
>
> 1. **`hayVistaLibre` daba por bueno un MURO.** El rayo de visión se acepta si el bloque golpeado está a
>    `distManhattan <= 1` del objetivo (la tolerancia que hace falta porque una **cama son dos bloques**), y el **muro
>    de la posada está a un bloque de las camas** que van pegadas a él: así que la celda de espera podía caer **al otro
>    lado de la pared**. **Regla:** solo valen el **propio objetivo** o **su otra mitad** (una cama y la cama de al
>    lado); un muro pegado **no** cuenta.
> 2. **La celda de espera no tenía que ser una celda donde se pueda ESTAR.** El latido **mueve al aldeano a ella**
>    (`acostarAlQueNoLlega`) cuando no llega andando, así que tiene que cumplir lo de siempre: nada sólido dentro,
>    nada sólido a la altura de la cabeza y **suelo firme debajo** (`celdaLibreParaAcostarse`). Sin eso, la celda
>    podía ser el **aire de fuera** (el aldeano se movía allí y **caía a la calle**) o el interior de un muro.
>
> Y el *síntoma* del guardia quieto es de **I5**: de noche el **cerebro** (actividad REST,
> `SetWalkTargetFromBlockMemory(HOME)`) le escribe el destino a **su cama** —sin comprobar si llega— y **pisa** el
> destino que le da el goal de la guardia, así que el aldeano se queda quieto con la etiqueta del mod puesta
> ("Yendo al almacén") mientras el juego lo manda a una cama que no alcanza. Con la cama bien repartida (y la de
> espera bien elegida) el aldeano duerme; y si no hay ninguna cama alcanzable, el reparto lo deja **sin `HOME`**, que
> es mejor que dejarlo clavado: sin cama el cerebro no lo manda a ninguna parte y puede seguir con su faena.
>
> **MEDIDO CON EL ARNÉS, y con dos correcciones que salieron de ahí** (aldea 2, noche fija, `MEDIR_NOCHE`):
>
> - **No se le puede exigir a la celda de espera que esté en SU PLANTA.** Se probó a pedir "misma planta y a ≤3
>   bloques" para no mover a nadie a través del techo, y el resultado fue el contrario: `CAMAS RESUMEN: … conCama=11
>   … **SIN CAMA=4**` — los aldeanos de abajo se quedaban **sin cama** porque todas las que quedaban libres eran las de
>   la posada y ninguna pasaba el filtro. Lo que hace falta es que la celda sea **una celda de verdad**
>   (`celdaLibreParaAcostarse`) y que **vea la cama de verdad**; con eso, el aldeano duerme. *(El jugador confirmó que
>   **él sí sube y baja** las escaleras de la torre andando, así que la geometría no era el problema: era el cerebro
>   tirando de una cama que el aldeano no alcanzaba.)*
> - **El aspecto que quedaba: la cama compartida.** `…COMPARTIDAS=1 [1452,125,1429+1452,125,1430: 9474201f+ffb99daa]`
>   — dos aldeanos con **media cama cada uno**—, porque `laTieneOtro` busca al dueño **alrededor de la cama** y el que
>   va andando hacia ella no está ahí. Ahora, además, se mira el **ticket de la otra mitad**
>   (`PoiManager.getCountInRange(…, Occupancy.IS_OCCUPIED)`): si esa mitad está cogida, es de alguien aunque no se le
>   vea.
> - Y con las dos cosas, la corrida del arnés acaba en **`conCama=15 (camas distintas ocupadas=15) COMPARTIDAS=0
>   SIN CAMA=0 DURMIENDO=15`** — los **15** aldeanos (crías incluidas) con su cama propia y **durmiendo**—, y en toda
>   la corrida `COMPARTIDAS` **no se pone a 1 ni una vez** (con la comprobación vieja salía `COMPARTIDAS=1
>   [1452,125,1429+1452,125,1430]`). Las celdas de espera que se ven en el log son ya **de dentro del edificio**, al
>   lado de la cama (`se le mandara a 1367,124,…`, `1453,125,…`).

### I59 · El SELLO no es lo primero: primero DEFIENDE el pueblo (y el rechazo se VE)

El jugador: *"llegaron unos zombies agresivos durante el día a la aldea, pero no pasó mucho tiempo y fueron
teletransportados a fuera. Esto se ve antinatural"*.

**Medido en su log** (aldea 2, protegida): el sello expulsaba **en cada latido** —`el sello ha expulsado a 1
hostil(es) que estaban dentro` a las 12:08:06, 12:08:16, 12:08:26, 12:08:36… toda la sesión, y también `7` y `2` de
una vez—, o sea que un monstruo que **entraba andando** desaparecía **antes del latido siguiente** (10 s), sin que
**nadie** de la aldea lo tocara.

**Por qué existía (y hay que conservarlo).** El aura del sello corta los **spawns**, pero no a los que **ya están
dentro** (los que entraron antes de vencer el asedio, los que se cuelan por un portón abierto, los que se cargan del
guardado) y con uno dentro `hayEnemigosDentro` **corta el latido entero** (I12/I46) → el pueblo se queda congelado.
La expulsión era la **red de seguridad** de eso.

**Regla (lo que cambia, sin tocar lo demás):**
1. **Primero la milicia.** El sello **espera** `SELLO_ANTES_DE_EXPULSAR_TICKS` (2 min) con el intruso dentro. En ese
   rato el que trabaja es el pueblo: los guardias **persiguen a cualquier monstruo que esté dentro del recinto
   aunque esté lejos** (`VillagerGuardGoal.buscarEnemigo`: si no hay nadie en sus 16 bloques, se mira **todo el
   recinto**; el **aldeano-zombi** se queda fuera de esa búsqueda larga a propósito, que puede ser una curación en
   marcha del jugador). Así la defensa **se ve**, que es lo que el jugador pedía.
2. **Solo si sigue dentro** pasado ese tiempo, el sello lo **rechaza**: fuera del muro, en su misma dirección y **sin
   matarlo** (no hay botín gratis y la horda puede volver andando), con sus partículas, un **chillido** de sculk y un
   aviso al jugador (*"El sello de la aldea ha rechazado a los intrusos."*). El rechazo tiene que **leerse** como lo
   que es: un monstruo que se esfuma sin explicación es lo que parecía un bug.
3. **Nada más se toca.** Los **asedios** (el del jugador y las **hordas del mundo**) siguen igual: mientras
   `isUnderAttack` es cierto **no se expulsa a nadie** (ésos están ahí a propósito, y la aldea tiene que pelear); y
   los zombis agresivos, sus reglas de spawn, su escalado y su botín **no cambian**.
4. El reloj del sello es **por aldea y por monstruo** (`Intruso(aldea, uuid)`) y se olvida en cuanto el monstruo **sale o
   muere**: si vuelve a entrar, cuenta de cero. Ojo con limpiarlo **solo** de la aldea que está mirando: el latido de
   una aldea no puede borrar el reloj de un intruso de la vecina (si no, ésa nunca lo rechazaría).

**No tiene regla en el lint** (es un temporizador y dos búsquedas, no un patrón de texto): se comprueba en el log
(`el sello ha expulsado a N hostil(es) que llevaban 120 s dentro (la milicia no pudo con ellos)`, que ya **no**
aparece en cada latido) y en juego (el monstruo se queda y lo mata la guardia).

### I60 · El obrero repone lo que el PLANO recuerda (y el constructor es el aldeano SIN FAENA)

El jugador: *"la aldea ha tenido daños en su muralla y nadie ha ido a repararlo. El recolector está de flojo y así
ha estado durante todo el día"*.

**Medido** en su guardado (`build/obras_pendientes.py`, nuevo): de las **7.296** celdas del plano de la aldea 2
**una** estaba pendiente —un farol de la taberna que el propio pueblo retira en cada latido—, o sea que **ningún**
agujero de la muralla estaba apuntado. El obrero recorre **el plano** (`findRepairTarget`): **lo que no está en el
plano no existe para el pueblo** (I8, la misma lección de I50 con el hueco de la pared de una casa). Y el plano de
una aldea **migrada** es un **escaneo** del mundo: si la muralla ya estaba dañada cuando se capturó, esos agujeros
quedan fuera **para siempre**.

**Y el constructor no existía como tal**: `puedeSerObrero` **excluía al holgazán** (`NITWIT`, el **recolector**),
que es justo el aldeano **sin faena** al que se le pone la reparación a prioridad **3** (por delante de todo); con él
fuera, los tres obreros eran aldeanos **con oficio**, que reparan a prioridad **5** —la última—. El propio mod dice lo
contrario en `VillageStorage`: *"el constructor —que también es recolector—"*.

**Regla:**
1. **La muralla entra en el plano; si no está, se rehace.** La **migración 67** reconstruye el muro
   (`rehacerMuro`, que ya corría en el bloque de migración) y **tira el plano** para volver a capturarlo con la
   muralla **entera**: a partir de ahí el obrero mantiene lo que se rompa. Es lo mismo que ya se hacía con las casas
   (I50) y con la granja.
2. **El constructor del pueblo es el aldeano SIN FAENA** (el recolector/holgazán): puede ser obrero y se le elige **el
   primero** (su reparación va a prioridad 3, por delante de todo). Barre el suelo cuando **no hay obra**; mientras la
   haya, repara. (Al marcarlo como obrero se le quita la recogida, como a cualquier constructor sin faena.)
3. **Lo que el pueblo RETIRA sale del plano.** El farol de encima del primer escalón de la taberna (que el latido
   quita para poder subir) era **la única celda pendiente** de la aldea 2: el plano lo pedía, el obrero lo reponía y
   el reparador lo volvía a quitar, **cada 10 s** —el log lo escribia toda la sesión con
   `quitado el farol de encima del primer escalon (1442, 123, 1439)`—. Ahora esa celda sale del plano (la misma regla
   que el farol del portón, I54): `quitarElFarolDeLaEscalera` **devuelve la celda** y el latido la borra del plano.

**Límite conocido (dicho a propósito)**: el obrero trabaja en la banda `REPAIR_MAX_UP`/`REPAIR_MAX_DOWN` (**+5/−6**
sobre el nivel del pueblo), así que **los tejados quedan fuera**: medido en la aldea 0, **27** losas de la placa del tejado de la
taberna (a **+11**) pendientes y sin nadie que las reponga. Subir a un tejado es otra obra, no una reparación de
planta.

**Se comprueba contra el guardado** con `build/obras_pendientes.py` (cuántas celdas del plano están pendientes, de
qué bloque, a qué distancia y a qué altura sobre el nivel del pueblo) y en el log (el tira y afloja del farol de la escalera
**desaparece**, y el obrero firma sus bloques con `Repuso …`).

### I61 · Un golem no aparece (ni se queda) en un piso de arriba

El jugador: *"los golems no deben spawnear en el 3er piso"*.

**Medido** en su guardado: de los **5** golems de hierro de las tres aldeas, **uno** estaba en
`(1446.8,131,1430.4)` de la aldea 2 → **+11** sobre el nivel del pueblo (`120`) = **el desván de la taberna** (el 3.er piso), y
al lado del aldeano que lo había sumado (Onofre, el cocinero, dormía en `(1442,131,1432)`, a **4** bloques).

**Por qué.** El golem de hierro de vanilla lo **suma un aldeano** cuando da el aviso de alarma, y lo hace **donde
está él**: si el aldeano está en la **posada** o en el **desván**, el golem sale **dentro de la casa** —no defiende
el pueblo y se queda atrapado arriba—. Y el golem del **mod** (`VillageGenerator.spawnIronGolem`) se coloca con
`spawnY` → `groundY`, que en una columna con una construcción devuelve **su tejado**.

**Regla:** un golem que entra al mundo **dentro de una aldea y por encima del suelo** se **baja a una casilla libre
a el nivel del pueblo**, al lado de la plaza (suelo firme y **seco**, dos celdas libres: nunca al agua ni dentro de un bloque).
Se hace en la **entrada al mundo** —el mismo sitio donde el sello corta los spawns, así que vale para las **dos**
vías (vanilla y mod)— y el **latido** lo repite para los golems que **ya** estaban en alto (el del guardado se baja
en la primera pasada, sin esperar a que se muera). Es **idempotente**: a un golem a nivel del suelo no se le toca.

**Se comprueba contra el guardado** (el `dy` de cada golem sobre el nivel del pueblo de su aldea: tiene que ser **0**) y en el
log (`un golem aparecio N bloque(s) por encima del suelo (dentro de un edificio): se le baja a ...`).

### I62 · La milicia aprende matando (y su tope es el del zombie más fuerte)

Lo pidió el jugador, después de una noche en la que *"aparecieron así de la nada zombies agresivos que mataron a
media aldea"*: *"los guardias se van haciendo más fuertes y con más salud conforme van matando enemigos, el tope es
prácticamente tan fuerte como el zombie agresivo más fuerte que puede generarse después de aplicarse todas las
reglas (máxima distancia desde el centro, tiempo en el mundo, etc.). La progresión es gradual, no tiene que ser tan
rápida"*.

**El tope no se escribe a mano: se calcula del perfil del zombie** (`AggressiveZombieSpawnProfile`), con la misma
cuenta que usa su perfil: `baseHealth * AggressiveZombieSpawnProfile.INSTANCE.maximumScaleFactor()` (equivalente a `baseHealth * (1 + maxScaleMultiplier) * (1 + maxThreatExtraDifficulty)`). Con
los valores de hoy (10 de vida, 0,7 de daño, +300 % de escala y +80 % de amenaza) sale **72 de vida y 5,04 de daño**
—por eso, si un día se toca el perfil, el tope de la milicia se mueve con él—.

**La progresión** (medida con `build/diag/tope_guardia.py`): 24 matanzas para el tope, un **nivel cada 3** (el nivel
se ve en su etiqueta: `Guardia espadachín · nv 3`):

| matanzas | nivel | vida | daño (atributo) | con la espada de hierro del pueblo |
|---|---|---|---|---|
| 0 | 1 | 20,0 | 2,00 | 6,00 |
| 3 | 2 | 26,5 | 2,38 | 6,38 |
| 6 | 3 | 33,0 | 2,76 | 6,76 |
| 12 | 5 | 46,0 | 3,52 | 7,52 |
| **24** | **9** | **72,0** | **5,04** | **9,04** |

**Regla:** los atributos se **recalculan** desde el contador de matanzas (`aplicarLoAprendido`), nunca se acumulan:
es lo que hace que el latido —que lo llama para cada guardia alistado— sea idempotente y que un guardia recargado
del guardado recupere lo suyo. Cuando la vida máxima sube, se le suma a la **actual** lo mismo que subió la máxima
(se fortalece sin curarse del todo: sigue con las heridas de la pelea). Cuenta la muerte de un {@code Monster}
cuando el **dueño del daño** es un aldeano de la guardia ({@code LivingDeathEvent} + {@code getSource().getEntity()},
así que también valen los **arqueros** con la flecha).

> **MEDIDO CON EL ARNÉS (modo `MEDIR_MILICIA`), y de ahí salió UN BUG GORDO**: la guardia subía de nivel pero su
> log salía con **`dano 0.0`** ✗ — y **`Villager` NO tiene el atributo de daño** (vanilla no lo necesita: los
> aldeanos no atacan), así que `getAttribute(ATTACK_DAMAGE)` era **null**, mi código no le ponía nada y **cada golpe
> de un guardia hacía CERO de daño**: la milicia era **decorativa** (medido: la guardia con la etiqueta *"Atacando"*
> y el zombi **sin morirse**). Arreglado en `InitModEventSubscriber.updateEntityAttributes`
> (`event.add(EntityType.VILLAGER, ATTACK_DAMAGE, 2.0)`), que es el evento de NeoForge para **añadir** atributos a
> un tipo existente sin pisarle los suyos.
>
> Con el arreglo, la corrida del arnés (aldea 2, guardia herida al 35 % y cuatro zombis flojos a su lado) da:
> `sube al nivel 2: 3 enemigo(s) → vida 26.5 y dano 2.38` · `sube al nivel 3: 6 enemigo(s) → vida 33.0 y dano 2.76`
> · `GUARDIA Genoveva nv=3 matanzas=6 vida=20.0/33.0 | etiqueta: … · nv 3 / Atacando` — es decir, **pelea con su IA,
> mata, sube de nivel y su etiqueta lo dice**, y la vida cuadra con la tabla de arriba (20,0 al acabar = los 7,0 de
> la herida + lo que le subió la máxima en 6 matanzas: **se fortalece sin curarse del todo**, que es la regla).

### I63 · El sello, para CADA monstruo (no solo para el primero del grupo)

Medido en la partida del jugador (aldea 2): en el log, el sello **rechazó 9 de 9 anclas** de spawn
(`posicion … dentro de aldea protegida: no se spawnea`)… y en el guardado del jugador **no hay ni un monstruo dentro
del recinto**: los de alrededor están **todos fuera**, a 62-74 bloques del centro. O sea que la barrera **sí** corta
los spawns de dentro. Pero había un agujero real: `CustomSpawner` miraba el sello **solo para el ancla** y las demás
posiciones del grupo **se sorteaban otra vez** (`findSpawnPosition`) sin comprobación, así que un monstruo del grupo
podía aparecer dentro aunque el ancla estuviera fuera.

**Regla:** el sello se comprueba para **cada** posición de spawn. Y la altura se mide con la **nivel del pueblo de la aldea**
(I12), no con `level.getSeaLevel()` con un margen de 96: con el nivel del mar, una cueva veinte bloques por debajo
de la plaza y una loma treinta por encima contaban como "dentro de la aldea" (el sello cortaba spawns que no eran de
la aldea y no distinguía bien el suelo del pueblo).

> **OJO, y esto es lo que de verdad pasó esa noche**: el sello **no levanta un muro**. Los monstruos que se acumulan
> fuera (el guardado del jugador tiene una docena de esqueletos y zombis a 63-73 bloques, pegados a la muralla)
> **entran andando** por donde pueden y, si dentro no hay quien los pare, matan. La barrera impide que **aparezcan**
> dentro; de **defender** se encarga la **milicia** (I62) y el muro con sus portones.

### I64 · El clérigo es el SANADOR de la aldea

Lo pidió el jugador: *"el clérigo podría tener como task el curar a los soldados; que sea una especie de sanador"*.

**Regla:** el clérigo (además de hacer pociones en su soporte) **busca heridos y los cura**. En orden:
1. **un soldado herido** (la guardia es la que se pelea con los monstruos) y, si no hay ninguno, **un vecino**;
2. se considera herido el que está **por debajo del 75 %** de su vida máxima (un arañazo no lo levanta de la silla),
   y siempre dentro de **32 bloques** (el término del pueblo);
3. va a por él **por el cerebro** (I5: `caminarHacia`), se planta a **2,5 bloques**, hace su faena (medio segundo) y
   le devuelve **8 de vida** con **corazones** (`ParticleTypes.HEART`) y el sonido de su oficio; deja el aviso en el
   log (`El clerigo cura a X (a -> b de N de vida)`) y en su etiqueta (`Curando a Quintin`);
4. después descansa **8 s** (`TICKS_ENTRE_CURACIONES`) antes de volver a curar: es un sanador, no una máquina.

**Cuándo**: la ronda del sanador **manda sobre el soporte y sobre el viaje al agua**, y de noche también sale **si la
aldea está en asalto** (que es cuando los guardias se hieren): lo que **no** hace es quedarse despierto por gusto —sin
asalto, de noche duerme como los demás (I28/I46)—. Su paciencia para llegar al herido es la del puesto (6 s, I33) y
si no llega lo deja y sigue con lo suyo.

**Lo que NO hace**: no le da pociones a la guardia (un aldeano no bebe). El clérigo **sana él**; las pociones que
prepara siguen siendo para el jugador y para el almacén (visión nocturna, veneno, arrojadizas).

### I65 · Un oficio se cuenta por TITULAR, no por tipo

Lo cazó el jugador en su log: **cada 10 s**, sin parar,

```
[Village] Aldea 2: aldeano sin oficio recupera el puesto de farmer
[Village] Aldea 2: f033ee63-… tenia el oficio de farmer de mas (el pueblo tiene 3 plaza(s)): se queda sin oficio…
```

y el mismo aldeano bailando entre el parcela y la milicia (`se alista en la guardia como espadachín` / `deja la
guardia y vuelve a su oficio`).

**La causa, de una línea**: `reponerProfesiones` apuntaba **un oficio por TIPO** (`!presentes.contains(profesion)`)
pero `slotDeProfesionFaltante` **gasta una plaza por cada VIVO** con ese oficio (el pueblo tiene **tres** granjeros):
con la lista de tipos, el primer parcela cubría "farmer" y los otros dos parecían **libres** → daba de alta un
granjero **de más** en cada latido → y `podarOficiosDuplicados`, que **sí** cuenta titulares, se lo quitaba acto
seguido. El pueblo se pasaba el día contratando y despidiendo al mismo granjero.

**Regla:** la lista que se le pasa a `slotDeProfesionFaltante` lleva **una entrada por aldeano con ese oficio** (es un
recuento, no un conjunto). **Medido con el arnés** (modo noche, 4 min sobre su partida): `recupera el puesto de` =
**0** y `tenia el oficio de … de mas` = **0** (antes salían ~24 de cada uno).

### I66 · El puesto del relevo nocturno se puede SALTAR

En el mismo log, el guardia `f033ee63` se quedaba en bucle: pasos **12, 13, 14, 15 y 16** seguidos con **el mismo**
`BlockPos{x=1354, y=120, z=1414}` y `atascado 200 ticks` por vuelta (y `no llego a … me salto el puesto` sin servir
de nada).

**La causa**: de noche el puesto sale del **reloj** (`(gameTime / RELEVO_TICKS + indice) % 4`, las cuatro puertas) y
**no** de `paso`, así que «saltarse el puesto» (`paso++`) no cambiaba el destino.

**Regla**: el puesto al que un guardia **no llega** se apunta con `marcarPuntoFallido` (I33) y, de noche, el relevo
**pasa a la siguiente puerta** (`puestoDeLaPuerta`, recorriendo las cuatro y saltándose las fallidas). Y el aviso
`nuevo puesto` **solo se escribe cuando el puesto CAMBIA** (con el aviso en cada `start()` salían diez líneas por
segundo repitiendo el mismo sitio: medido con el arnés en modo noche).

### I67 · A la guardia no se le quita la cama por no ir a dormir

Tercera cosa del log del jugador: `SIN CAMA Genoveva de 16 aldeanos (camas del pueblo: 29)` y, acto seguido,
`los 16 aldeanos (crias incluidas) tienen cama` — un latido sí y otro no. Y los nombres eran **guardias**
(Genoveva, Prudencio).

**La causa**: `acostarAlQueNoLlega` da la cama por perdida si el aldeano no se **acerca** a ella en 6 latidos (I57),
y de noche el guardia está **de servicio** (ronda o puerta, I28): no se acerca a su cama porque no le toca, así que
se le quitaba y el reparto se la volvía a dar.

**Regla:** a un aldeano **de la guardia** no se le aplica el «renuncio a la cama» — conserva la suya para cuando le
toque descansar de verdad. **Medido con el arnés** (modo noche, 4 min sobre su partida): `no consigue llegar a su
cama` = **0**, el WARN `Aldea 2: SIN CAMA` = **0**, y el resumen acaba en
`aldeanos=14 conCama=14 COMPARTIDAS=0 SIN CAMA=0 DURMIENDO=13`.

### I68 · El trigo de criar NO se hornea (el ganadero tiene que poder criar)

Pregunta del jugador: *"en el establo, cuando sacrifican una vaca, ¿sí sale cuero también? porque veo que casi no se
ha fabricado armaduras de cuero"*.

**El cuero SÍ sale**: el sacrificio es un `hurt` de verdad con el aldeano como atacante
(`VillagerAnimalFarmGoal.sacrificar` → `presa.hurt(damageSources().mobAttack(villager), MAX)`), o sea el **loot normal
de vanilla**, y el ganadero **recoge los drops** y los baja al almacén.

**Lo que pasaba es que no había nada que sacrificar**, y está medido en su guardado:
- el corral tiene **3 vacas** (el tope es **6**), así que **no hay exceso** y el ganadero **no sacrifica**;
- y la cría de vacas/ovejas se hace con **trigo** (`hayComidaParaCriar` pide **2** en la despensa y gasta 1 por
  animal)… y la despensa tenía **0 de trigo** (sí 432 zanahorias, 155 patatas, 261 semillas).
- **El pan se comía el trigo**: el granjero horneaba todo el trigo según llegaba (`Guardo 8 y horneo 2 pan(es)` en su
  log), así que nunca quedaban 2. (Desde el cambio que pidió el jugador —*"el cocimiento de los panes no lo debería
  hacer el granjero sino el COCINERO"*— quien hornea es el **cocinero**, en el ahumador de la taberna, y el granjero
  **solo deja el trigo** en la despensa; ver **I103**.)

Sin cría no hay exceso → sin exceso no hay sacrificio → sin sacrificio no hay cuero → sin cuero no hay armaduras.

**Regla:** el horneado **deja siempre `RESERVA_DE_TRIGO_PARA_CRIAR` (4) de trigo** en la despensa; el ganadero
siempre encuentra con qué criar. La constante vive en `VillagePantry` (donde está el horno, o sea el cocinero) y la
respeta `VillagerCookGoal.hornear`, que es quien hornea. Las raciones no lo tocan: el pan, la carne y las verduras van
**antes** que el trigo (`VillagePantry.repartirRaciones`, el trigo es el último recurso).

### I69 · El rebaño se queda en DOS por raza (la pareja), y lo que sobra al sacrificio

Lo pidió el jugador con captura del corral lleno de puercos: *"hay demasiados puercos, el ganadero tiene que
sacrificar, que queden 2 por raza"*.

**Medido en su guardado**: el corral tenía **7 puercos**, 3 vacas, 3 ovejas y 8 gallinas, y el almacén **sin cuero**.
El tope era **6** (y las gallinas 8), así que el corral se llenaba de animales que no daban nada.

**Regla**: el tope de **vacas, ovejas y puercos es 2 (la pareja)**: lo que sobra va al sacrificio
(`elegirSacrificio` ya elige la especie con más sobra y **nunca baja de la pareja**). Y la cría es **hasta el tope**,
no por debajo: con 2 animales, exigir "estar por debajo del tope" dejaría al rebaño clavado en 2 y sin crías que
sacrificar —ni carne, ni cuero, ni lana—. El ciclo queda **2 → 3 (cría) → sacrificio → 2**, así que la pareja se
queda siempre y cada cría acaba en carne.

**Las gallinas siguen con tope 8**: no se crían para carne, sino por los **huevos**. Si el jugador las quiere
también a dos, es cambiar `MAX_GALLINAS`.

### I70 · El huevo estrellado (lo cocina el cocinero, y lo come el pueblo)

Lo pidió el jugador: *"implementa que el cocinero cocine los huevos para hacer huevos estrellados, y puedan consumir
todos"*, con el icono que trajo (una imagen 16x16 ampliada; el fondo ya venía **transparente**, así que solo hubo que
reducirla a 16x16 con nearest).

**Cómo queda**:
- <b>Item</b> `devilrpg:huevo_estrellado` (comida: 6 de nutrición, 0,6 de saturación — como un pollo asado), con su
  <b>textura</b>, su <b>modelo</b>, sus <b>nombres</b> (inglés y español) y su hueco en la pestaña creativa.
- <b>Lo cocina el cocinero</b> en su ahumador: `Items.EGG` entra en su lista de crudos (`VillagerCookGoal.CRUDAS`) y
  `VillagePantry.cocinar` lo convierte en huevo estrellado, con su humo, su sonido y su "Cocino N piezas" —
  exactamente igual que la carne.
- <b>Y lo come el pueblo</b>: es comida **de la despensa** (`perteneceALaDespensa`) y cuenta como **cocinada**
  (4 puntos, `FOOD_PER_COOKED_MEAT`), así que entra en el contador de comida y en el reparto de raciones.
- <b>Y el jugador también</b>: se lo puede comer, y cocinarlo él en un ahumador (receta
  `data/devilrpg/recipe/huevo_estrellado.json`: huevo → huevo estrellado, 5 s).

**De dónde salen los huevos**: de las **gallinas del corral** (el recolector barre los huevos y los sube al almacén, y
de ahí pasan a la despensa). Con el tope de las gallinas en 8 (I69) el pueblo tiene huevos de sobra.

### I71 · Las semillas de sobra van a la COMPOSTA (no se apilan en la despensa)

Lo vio el jugador: *"en la despensa se están acumulando demasiadas semillas; lo ideal es que 2/3 partes las ocupen los
mismos granjeros para hacer composta y acelerar el proceso de cosecha"* (y dejó para después la idea de una sopa de
semillas con cuenco del cocinero).

**MEDIDO en su guardado**: la despensa tenía **261 semillas de trigo y 425 de betabel** (686) y los granjeros echaban
al compostero **16 por viaje** (`COMPOSTAR_MAX`). El grifo (el **recolector**, que barre cada semilla que sueltan las
cosechas) estaba abierto y el desagüe tapado: el montón solo podía crecer.

**Regla**: cada granjero se lleva **64 semillas** por viaje al compostero (`COMPOSTAR_MAX`) en vez de 16, y la despensa
solo guarda **`SEMILLAS_SOBRANTES_EN_DESPENSA` (32)** como **reserva de siembra** (los tres parcelas necesitan ~27):
todo lo que pase de ahí acaba en **harina de huesos**, que es lo que abona el plantío y acelera la cosecha. Con tres
granjeros y 64 por viaje, el montón baja de verdad (cada visita saca varias harinas de hueso).

### I72 · El granjero manda sobre el militar, y cosechar manda sobre la rotación

Dos cosas del jugador con captura (3 parcelas, campos llenos de trigo maduro y solo 2 granjeros): *"hay 3 parcelas y
solo dos granjeros, ¿porque todavía no se ha designado un granjero? recuerda que tiene prioridad el granjero que el
militar a la hora de asignar. Y también están tardando mucho en cosechar, hay campos llenos"*.

**1) El guardia ocupaba una plaza de oficio.** `alistarGuardia` conservaba su oficio (y con él el **ticket de su
estación**), así que una plaza de granjero quedaba "cubierta" por un guardia que **no pisaba el parcela**: el reparto
veía 3 granjeros, el **tercer parcela se quedaba sin nadie** y el aldeano nuevo no podía reclamar la estación (el
ticket era del guardia). Arreglado: al alistarse, si su oficio es del pueblo se le **suelta la estación** y se queda
**sin oficio** (su plaza es para un granjero de verdad; si deja la guardia, el reparto le da otra), y
`reponerProfesiones` **no cuenta a los guardias** como titulares.

**2) La cosecha esperaba su turno.** Las tres faenas (cosechar / labrar / sembrar) **rotaban siempre**, así que con
los parcelas llenos solo se cosechaba **uno de cada tres turnos**: el trigo se pasaba de maduro y el campo se veía
"lleno". Ahora **cosechar manda**: si hay cultivo maduro se cosecha ya; la rotación queda para labrar y sembrar, que
es cuando el parcela no tiene nada maduro (la mitad del ciclo de un campo sano).

### I73 · Los guardias no se quedan plantados en el almacén, y tienen TURNO

Lo reportó el jugador: *"¿por qué los guardias están yendo al almacén, se equipan y se quedan ahí parados sin hacer
nada? deberían estar patrullando, o turnándose para comer, o descanso, porque también necesitan descansar, o
entrenando en la sala de entrenamiento de sus barracas, pero turnados para que no dejen desprotegida la aldea. Si es
uno nada más pues sí puede tomarse sus tiempos, ni modo"*.

**1) El plantón en el almacén.** La casilla de apoyo del almacén se **aparca** cuando no se alcanza
(`marcarPuntoFallido`, I33)… pero el guardia seguía con `equipando = true` y el destino puesto en ella: se quedaba
**parado al lado** esperando una pieza que no podía recoger (en su log: `no consigue llegar a 1461,121,1434: lo deja
por 5 min` y el guardia clavado). **Arreglado**: si la casilla está aparcada, no va — se queda de **ronda** sin la
pieza que le falte y lo reintenta cuando el aparcamiento caduque (5 min).

**2) El turno de descanso.** El goal de la guardia corre **de seguido** (también de noche, I28), así que ningún otro
goal —taberna (comer), cama (dormir), barraca— llegaba a correr: el guardia no comía ni descansaba nunca. Ahora hay
**turnos**: de cada `TICKS_DE_SERVICIO` (90 s) de servicio, cada guardia se toma **uno**
(`(gameTime / TICKS_DE_SERVICIO) % guardias == su número`), así que **nunca se ausentan dos a la vez**; al cortarse el
goal mandan los demás (come en la taberna, duerme en su cama, entrena en la barraca) y vuelve solo al servicio. Con un
**solo** guardia el turno también le toca (el jugador lo acepta: *"ni modo"*). **Con un enemigo a la vista o la aldea
en asalto no hay descanso**: primero se pelea.

### I74 · El guardia ENTRENA en la barraca (y eso también le hace más fuerte, despacio)

Lo pidió el jugador tras I73: *"o entrenando en la sala de entrenamiento de sus barracas… si impleméntalo"*.

**Cómo funciona**: en sus turnos de descanso (I73), los **pares** entrena y los **impares** descansa de verdad (come en la
taberna o duerme), así que sigue habiendo relevos y la aldea no se queda sola. Entrenando: se va a la **diana** de la
barraca (`VillageGenerator.puestoDeEntrenamiento`, la celda de delante del `TARGET` del rincón suroeste), se pone
frente a ella, pega **cada 2 s** (con sonido y su etiqueta `Entrenando en la barraca`) y **suma progreso**:
`VillageManager.sumarEntrenamiento` apunta los ticks y **cada 5 minutos de diana cuentan como una matanza** para el
nivel y los atributos (I62). O sea: 24 matanzas para el tope = **dos horas de entrenamiento**, así que la milicia se
hace de verdad en las peleas y entrenar es un extra, no un atajo.

**Con asalto o con un enemigo a la vista no se entrena**: primero se pelea. Y si el guardia no encuentra la diana, sigue
con la ronda en vez de quedarse parado.

### I75 · El guardia no encadena viajes al almacén (el escudo que falta)

Con captura: *"Segismunda, se ve ciclada tratando de ir al almacén"*.

**MEDIDO en su guardado**: el almacén tenía **3 espadas de hierro, 3 arcos, 30 flechas… y 0 ESCUDOS**. Y un espadachín
solo está "equipado" con **espada de hierro + ESCUDO** (`VillagerGuardGoal.equipado`), así que iba, no lo encontraba
(el herrero forja el escudo en su turno, I55) y **volvía a intentarlo**: la etiqueta "Yendo al almacén" puesta en
bucle, y con la casilla aparcada (`esPuntoFallido`) o sin aparcar, el resultado era el mismo.

**Regla**: entre viaje y viaje al almacén hay **`TICKS_ENTRE_VIAJES` (2 min)**. Si el viaje no completa el equipo, el
guardia **vuelve a la ronda** (sin la pieza que le falte) en vez de encadenar viajes: la aldea no se queda sin
guardia y el escudo llega cuando el herrero lo forja.

### I76 · El herrero forja LO QUE MÁS FALTA (reparto uniforme de armas y armaduras)

Lo pidió el jugador: *"lo que quiero es que siempre haya una distribución uniforme de armas y armaduras disponibles,
es decir que los herreros evalúen viendo el almacén qué es lo que falta más y lo construyan, y así siempre estén
evaluando"*.

**Antes**: las recetas se elegían por **orden fijo** (espada → escudo → arco → flechas; casco → peto → grebas → botas)
con un tope por pieza. Con las espadas ya al tope, el herrero **no miraba el escudo**: MEDIDO en su guardado, el
almacén tenía **3 espadas y 0 escudos** mientras los guardias esperaban el escudo para completar su equipo (I75).

**Ahora**: cada vez que va a fabricar, el herrero **evalúa el almacén** y calcula el **hueco de cada pieza**
(`OBJETIVO - lo que hay`, contando hierro **y** cuero juntos en la armadura) y forja **la que más falta** de las que
puede hacer con el material que hay (`elQueMasFalta`). A igualdad de hueco gana la primera, así que el reparto es
**estable** entre latidos y no baila. Sigue evaluando en cada pieza, así que la distribución se mantiene sola.

### I77 · Los huevos llegan a la despensa, el wisp deja en paz a los gatos, y las crías crecen al triple

Tres cosas del jugador de una: *"todavía no veo cocinado ningún huevo estrellado y los huevos están en el almacén. El
wisp de distancia ataca a los gatos y no debería. Los niños deben crecer más rápido para suplir a los aldeanos
muertos en la noche"*.

**1) EL HUEVO NO LLEGABA A LA DESPENSA.** El ganadero deja los huevos del corral en el **almacén**, y el **cocinero**
saca lo crudo de la **despensa**: el puente es el **granjero**, y su lista de lo que se trae del almacén
(`VillagerFarmGoal`, junto a `perteneceALaDespensa`) **no tenía el huevo**, así que se quedaba en el almacén y el
cocinero no lo veía nunca (el huevo estrellado de I70 era, de hecho, imposible de cocinar). Añadido el huevo crudo a
las dos listas: el granjero lo trae y se queda en la despensa (no se reparte como ración: no es comida, es la materia
prima del cocinero, como el trigo).

**2) EL WISP Y LOS GATOS.** Su objetivo excluía a los "animales" con una lista (`esAnimal`) en la que el **gato** no
entra —es un `TamableAnimal`—, así que el wisp de distancia los perseguía. Ahora el `Cat` y el `Ocelot` están
excluidos **aparte**, en el propio predicado del objetivo (`SoulWispArcher.registerGoals`).

**3) LAS CRÍAS CRECEN AL TRIPLE.** `ageVillagers` solo miraba la **vejez**; las crías crecían a velocidad vanilla
(20 min). Ahora, mientras son crías, se les envejece un extra por latido
(`BABY_GROWTH_SPEEDUP = 3`), así que son adultas en **unos 7 minutos** y una noche mala se repone en un par de días.

### I78 · La milicia alterna espadachines y arqueros, y el entrenamiento se rinde si no llega

Dos cosas del jugador: *"se quedó ciclado un guardia al ir a entrenar"* y *"tampoco he visto ningún arquero; al crearse
deberían alternarse"*.

**1) EL ARQUERO.** `repartirGuardia` daba los **cuatro primeros** puestos a espadachines (`i < MILICIA_ESPADACHINES`)
y el resto a arqueros, así que con una milicia de dos o tres **no había ni un arquero** (y el jugador, con captura, no
veía ninguno). Ahora **se alternan** (`i % 2`): con la milicia llena salen los **4 espadachines y 3 arqueros** de
siempre —la formación de la marcha a la guarida— y con **dos** guardias ya hay **uno de cada**.

**2) EL CICLO AL ENTRENAR.** El viaje a la diana no tenía la disciplina de I3/I33 que sí tiene el resto de goals: si
la diana no era alcanzable (el guardia se quedaba empujando la pared de la barraca), seguía intentándolo con la
etiqueta "Yendo a entrenar" **para siempre**. Ahora, si no se acerca en `STUCK_LIMIT`, **se rinde**, **aparca la
diana** (`marcarPuntoFallido`) y vuelve a la ronda: entrenará cuando la diana sea alcanzable (log:
`no llego a la diana …: me vuelvo a la ronda`).

### I79 · El hongo y el liquen solo dañan a los ENEMIGOS (o a quien ataca)

Lo pidió el jugador: *"modifica el poder del hongo y el liquen para que no dañe a las entidades neutrales ni al
jugador, solo a los enemigos o aquellos que ataquen"*.

**El LIQUEN** (`SoulLichenBlock.applySoulLichenEffects`) hería a **cualquier** cosa que no fuera un minion del dueño
(la condición era `!(entity instanceof ITamableEntity && suDueño == owner)`): los animales de la granja, las mascotas
de otros… **y el propio jugador**. Ahora solo entra si es un **enemigo** (`Enemy`, los hostiles —incluidos los del
mod—) o alguien **atacando** (un `Mob` con `getTarget() != null`), y nunca el jugador ni los minions del dueño.

**El HONGO** (`ExplodingSporeBullet.explodeCreeper`) explotaba con `ExplosionInteraction.MOB`, que daña a **todo** lo
que pille el radio: los animales del corral, las mascotas y el dueño. Ahora la explosión va con `NONE` (**solo ruido y
partículas**) y el daño se reparte **a mano** por el radio, **solo a los enemigos** (mismo criterio) y sin tocar al
jugador.

### I80 · El puesto del corral también respeta el aparcamiento (el guardia ciclado patrullando)

Con captura: *"el espadachín se quedó como ciclado patrullando el corral"*.

`puestoDelCorral` era el **único** punto de la ronda que **no** miraba `esPuntoFallido`: cuando el guardia se rendía en
él (`no llego a …: me salto el puesto`, I33) el aparcamiento se apuntaba… y la vuelta siguiente **volvía a dárselo**,
así que se pasaba el día yendo, atascándose 10 s y volviendo a empezar, con la etiqueta "Patrullando el corral"
clavada.

**Regla**: si el puesto del corral está aparcado, el guardia **pasa al punto siguiente de la ronda** (`paso++`); el
aparcamiento caduca a los 5 minutos, así que volverá a probar el corral —y si sigue sin poder, lo aparcará otra vez,
sin bucle de 10 s—. Es el mismo remedio que ya llevaban el relevo nocturno (I66) y el viaje al almacén (I73/I75).

### I81 · Lo que el jugador (o un poder suyo) ataca, lo atacan sus MINIONS

Lo pidió el jugador: *"si bien ninguno de los minions ni plantas atacan a los neutrales, si yo, jugador, llego a
atacar alguno, o si alguno de los poderes atacan (como la enfermedad que genera el hongo y el liquen cuando se avienta
a alguna entidad), esta se vuelve enemigo y se debe atacar por los minions"*.

Los minions con objetivo propio (el <b>hongo</b> `ExplodingSporeBullet`, el <b>oso</b> `SoulBear` y el <b>wisp
arquero</b> `SoulWispArcher`) filtraban con `!esCriaturaPacificaONeutral(entity)` **a secas**: el neutral quedaba
descartado antes de mirar si el dueño estaba en la pelea (el arquero lo tenía a medias, con su propia lista de
animales).

**Regla**: el predicado pasa a ser
`(!esCriaturaPacificaONeutral(entity) || ITamableEntity.elDuenoLeEstaAtacando(this.getOwner(), entity)) && …` — es
decir, un neutral **sí** cuenta si el dueño ya le ha pegado. El ayudante es **compartido** (`ITamableEntity`) y mira
`owner.getLastHurtMob()` y `entity.getLastHurtByMob()`, así que valen **las manos y los poderes**: el daño del hongo y
del liquen va con el jugador como atacante (`playerAttack(owner)` / `explosion(…, owner)`, ver I79), así que el monstruo
queda marcado igual y los minions van a por él.

**Barrido — esto falló DOS veces, y las dos por listas a mano.** La primera versión se aplicó a una lista escrita a
mano de tres minions (hongo, oso, wisp) y dejó **fuera al LOBO**; lo cazó el jugador: *"disparo un soul lichen a una
oveja fuera de la aldea, y empieza a recibir daño por la maldición, pero mis lobos no la atacan"*. El lobo entró en el
commit siguiente, junto con la pieza que faltaba: el liquen daña **por efecto, no por golpe**, así que
`LichenSeedBall.onHitEntity` tiene que marcar a mano `dueno.setLastHurtMob(livingEntity)` — sin eso el dueño "nunca le
pegó" y el predicado no tenía nada que ver. Y al preguntar el jugador *"el oso también, ¿lo checaste?"*, el barrido
**con `grep`** (no a mano) encontró **dos sitios más** con el predicado crudo en `SunflowerShulker`.

**Regla**: esta regla **no se aplica con listas a mano**. Se barre el mod entero:

```
grep -rn 'esCriaturaPacificaONeutral(' src/main/java
```

y cada acierto que sea un **predicado** (no la definición del ayudante en `ITamableEntity`, ni un bloque comentado)
tiene que llevar la coletilla del dueño. Barrido del 12-sep-2026: `ExplodingSporeBullet:122`, `SoulBear:152`,
`SoulWispArcher:88`, `SoulWolf:87`, `SunflowerShulker:717` — **todos con el permiso**; los dos "sin permiso" que
quedan son la **definición** (`ITamableEntity:142`) y un bloque **comentado** (`SunflowerShulker:169`).

**Ojo con `this` dentro de un `super(…)`**: en `ShulkerDefenseAttackGoal` (clase **estática** anidada) el lambda va
como argumento del `super`, así que ahí **no existe `this`** —el compilador suelta *"cannot reference this before
supertype constructor has been called"*— y hay que usar el parámetro del constructor (`p_33496_.getOwner()`), igual
que ya hacía la línea del `getOwnerUUID`.

### I82 · El liquen sin dueño no hace nada (crash de NullPointerException, arreglado)

**Crash medido** (con el guardado del jugador, al meterse un `Sunflower Shulker` en un liquen):

```
java.lang.NullPointerException: Cannot invoke "net.minecraft.world.entity.player.Player.getUUID()"
        because "owner" is null
    at SoulLichenBlock.applySoulLichenEffects(SoulLichenBlock.java:96)
    at SoulLichenBlock.entityInside(SoulLichenBlock.java:321)
```

**Causa**: lo introdujo el arreglo de I79 al comprobar "¿es un minion del dueño?" con `owner.getUUID()` **sin
comprobar `owner`**, y `applySoulLichenEffects` se llama con `owner` **null** (el liquen sin dueño, o el que pisa un
minion de otro jugador). **Regla**: sin dueño, el liquen **no hace nada** —no se puede saber quién es minion y quién
no—: una guarda al principio (`if (owner == null) return;`), mejor eso que tirar el servidor. Revisado el resto de
usos de `owner` de esa zona: los demás van dentro de un `instanceof Player owner` o ya comprobaban null.

### I83 · El cocinero fríe los huevos aunque la despensa esté llena

El jugador: *"no veo que el cocinero haga huevos estrellados"*. Y en su log se ve **por qué**: el granjero es el
**puente** que lleva la comida del almacén a la despensa, y cuando la despensa va **llena de verdura y semillas**
(medido antes: 432 zanahorias, 155 patatas, 261 semillas) los huevos **no le caben** (`despensaNoTraga`), así que el
cocinero nunca los veía.

**Regla**: si en la despensa no había nada que cocinar, el cocinero **fríe los huevos del ALMACÉN** (que es de donde
salen: los deja ahí el ganadero) y deja las tortillas **en el almacén**, de donde el granjero las sube a la despensa
como cualquier comida (y por eso su lista de acarreo incluye ya `esHuevoEstrellado`). Así el huevo estrellado sale
aunque la despensa esté a rebosar.

**Nota del log del jugador** (19:19–19:48, ya con todo dentro): el cocinero **Hipolito murió de viejo** a los 3 días
justo en esa sesión (`Un aldeano murio de viejo… Hipolito (Cocinero) died` y después `repuesto el puesto de butcher`),
así que además de lo de la despensa llena hay que darle tiempo al **cocinero nuevo**. Y se ve funcionando lo demás:
el herrero por hueco (`Hizo 4 flechas`), la milicia alternando (`se alista… espadachin` + `cambia de puesto… arquero`)
y el sello rechazando spawns.

### I84 · Los huevos fritos a la DESPENSA, más abono, y la tierra se atiende cada dos cosechas

Tres cosas del jugador: *"no, los huevos fritos se pueden quedar en la despensa, pues es su lugar para guardar. Más
bien haz que los granjeros saquen las semillas para que usen como composta y que fertilicen más, y que recojan más
cosecha porque todavía hay campos que no se ocupan al 100%"*.

**1) LAS TORTILLAS, A LA DESPENSA.** En I83 el cocinero dejaba los huevos estrellados en el **almacén**; el jugador
lo corrigió: la despensa es **su sitio**. Ahora del almacén solo sale el huevo **crudo** (que es donde lo deja el
ganadero) y el huevo estrellado se guarda **en la despensa**, con la comida del pueblo.

**2) MÁS ABONO.** La harina de huesos que se lleva por viaje sube de **16 a 64** (`HARINA_MAX`) y las plantas que
abona por salida, de **32 a 64** (`ABONAR_MAX`): el compostero (que ya se llena con 64 semillas por viaje, I71) se
convierte en abono de verdad y el plantío se abona a fondo, que es lo que acelera la cosecha.

**3) LA TIERRA, CADA DOS COSECHAS.** El jugador ve **celdas sin sembrar**. La causa era I72: al mandar la cosecha
siempre, el paso de **sembrar/labrar** no llegaba a correr y las celdas que se quedan vacías (alguien las pisa, o las
cosecha el juego sin replantar) seguían vacías. Ahora el granjero cosecha **dos veces** y a la tercera atiende la
tierra (`COSECHAS_POR_TIERRA = 2`): se cosecha rápido **y** se siembra lo que falta.

### I85 · La despensa son TODOS los cofres de la cocina (no solo el suyo)

El jugador corrigió mi diagnóstico: *"¿por qué dices que la despensa está llena si no está llena? Está a la mitad, es
un cofre doble, lo debería reconocer el cocinero. Además dentro de la cocina hay otro cofre que no se ocupa y también
debería poder ocuparlo, así como todos los demás"*. **Tiene razón en las dos cosas**:

- El cofre doble **sí** se leía entero (`ChestBlock.getContainer(…, true)` une las dos mitades): el problema no era
  capacidad, era que `despensa()` **devolvía el PRIMER contenedor que encontraba y ya** (`return c`), así que **el
  otro cofre de la cocina** —el del jugador— quedaba **invisible** para el pueblo: ni el cocinero sacaba de él, ni el
  granjero guardaba ahí.
- Y mi "la despensa está llena" era una **suposición** mal fundada: lo correcto era medirlo, y el jugador lo ha
  desmentido.

**Regla**: `VillagePantry.despensa` **une todos los contenedores de la cocina** (`CompoundContainer`, encadenado): el
cofre de la casa (sus dos mitades), el cofre viejo del kiosco si toca migrar, y **todo lo demás que haya en el radio
de la cocina**. Se recorren por posiciones y **se apunta también la otra mitad** de cada cofre doble
(`ChestBlock.getConnectedDirection`) para no contar el mismo contenedor dos veces. Así el cocinero cocina con lo que
haya en cualquiera de ellos y guarda donde quepa — y las raciones y el granjero ven la despensa completa.

**De paso**: los huevos estrellados vuelven a guardarse en la **despensa** (I84 consideró lleno un cofre que no lo
estaba; con la unión, el sitio deja de ser un problema).

### I86 · Una aldea NO cae con el jugador lejos: el asedio se PAUSA (no se pierde)

El jugador, con una aldea entera perdida: *"Me alejé de la aldea unos cientos de cubos, volando y regresé antes de que
nocheciera y cuando regresé ya estaba abandonada. Eso es un bug enorme!!"*, y precisó el mecanismo: *"cuando la aldea
está marcada como que fue invadida por zombis la primera vez que se llega, cambia a abandonada: todos los aldeanos
mueren y las construcciones quedan destruidas con telarañas. El bug aquí es que yo me alejé de la aldea y cuando
regresé se disparó esta función de aldea abandonada cuando no tendría que haber pasado"*.

**Medido en su guardado** (21-sep-2026, 21:02): `Fallen = [1]`, y la aldea **1** (990,990, nivel del pueblo 96) cayó el
**17-sep a las 18:50:09** —`Aldea 1 queda en ruinas: 1483 bloques cambiados` + `La aldea 1 ha CAÍDO y queda en
ruinas`—, con el chat del asedio **clásico** (*"La aldea cayó… El objetivo avanza."*). La última posición del jugador
al cerrar el juego es **(975, 110, 997)**: dentro de esa aldea en ruinas. Su aldea viva (la 2) está entera:
`health=18`, `food=64`, **18 aldeanos contados uno a uno en el guardado** (el mismo número que su `Health`), y esa
sesión **no** tiene ni una caída ni una muerte. La aldea caída (la 1) conserva **9 aldeanos vivos**: `ruin()` no
mata a nadie —el pueblo quedó escrito como caído **con su gente dentro**, y esos aldeanos se quedan sin pueblo que
los gestione—.

**Causa**: `VillageManager.tick` hacía `d.tickTicks++` **siempre**, sin mirar dónde estaba el jugador. Al irse con los
asediadores **dentro** del muro, el reloj (`GRACE_TICKS + SIEGE_TIMEOUT_TICKS` = 3 min 30 s) seguía corriendo; los
zombis, descargados, no morían; y **en el mismo tick de volver** se cargaban otra vez, volvían a contar como "dentro
del perímetro" (`allZombiesInsidePerimeter`) y el asedio se resolvía como **perdido**: `fallVillage` → `ruin()`
(aire, telarañas, piedra mohosa y ladrillo agrietado: exactamente las tres cosas que describe el jugador).

**Regla**: el reloj del asedio **solo corre con el jugador en la aldea** (`RADIO_ASEDIO_CON_JUGADOR` = 128 bloques del
centro). Si se va —o se desconecta— el asedio queda **EN PAUSA** (se dice en el log, con la distancia) y **al volver
se le da el tiempo entero otra vez**: ni el margen ya gastado ni el minuto final que corrió sin él. Las **hordas del
mundo** tampoco pueden tumbar una aldea sin nadie delante (`hayJugadorEnLaAldea`): la horda se queda donde está y, si
el jugador vuelve, la pelea sigue. **Un asedio es una pelea: sin el jugador delante no puede perderse.**

**Sin verificar en vivo** (el jugador tenía el juego abierto y lo cerró al enviar el informe): la prueba que falta es
dejarse asediar, irse a más de 128 bloques con los zombis dentro y volver — tiene que salir `EN PAUSA` y `el jugador
ha vuelto al asedio` en el log, y la aldea seguir en pie.

**La línea de tiempo, del log de ese día** (17-sep-2026), que es lo que cierra el caso:

```
18:46:25  [CHAT] Llegaste a la aldea... los monstruos se acercan.    <- arranca el asedio (start)
18:48:09  [CHAT] ¡Defiende la aldea de los monstruos!                <- sale la ola (GRACE_TICKS = 90 s)
18:50:09  [Village] La aldea 1 ha CAÍDO y queda en ruinas            <- 210 s despues de las 18:46:25
```

Los 210 s son **exactos**: `GRACE_TICKS` (90 s) + `SIEGE_TIMEOUT_TICKS` (120 s) contados desde que el jugador llegó;
los 14 s de más sobre el minuto teórico los explica el propio log (`Can't keep up! ... 229 ticks behind`). O sea:
llegó, arrancó el asedio, **se fue volando**, y el reloj le cobró la aldea a la espalda. El jugador lo contó como
*"cuando salí de la aldea no había ningún tipo de asedio"* y tiene razón **en lo que veía**: la ola sale **fuera de
la valla** (a 60-100 bloques del centro), así que yéndose nada más llegar no se ve un solo zombi, y la barra de
acción que informa del asedio (`informarDelAsedio`: *"quedan N y M DENTRO del muro · 1:23"*) no pudo avisarle porque
la caída se resolvió **en el mismo tick de volver**. Con el reloj en pausa, al volver se le da el tiempo entero y esa
barra sí puede avisarle.

**OJO al leer estos logs** (me costó un diagnóstico): el log del jugador y el del **arnés** (`gradlew runServer`,
mundo `world`) escriben los dos en `run/logs/latest.log`, así que un archivo puede **mezclar dos mundos y dos
procesos** (`New World (1)` y `world`) con las líneas desordenadas. Hay que fiarse de las **marcas de tiempo** y del
**nombre del almacén** (`ThreadedAnvilChunkStorage (…)`), nunca del orden ni de la sesión aparente.

### I87 · Las aldeas tienen NOMBRE, y su dirección no se regala

Lo pidió el jugador, y con un motivo muy práctico detrás (*"el problema es que no tengo las coordenadas para poder
regresar"*):

> *"Estaría bien que la piedra de invocación [dé] un libro o algo que vaya guardando las aldeas descubiertas (sólo las
> que uno ya haya entrado) junto con su estatus y sus coordenadas. También ya es necesario que cada aldea tenga su
> nombre (respetando el lore) y que arriba donde está la barra de objetivos, que no diga objetivo 1, 2 etc, sino aldea,
> y cuando se descubra que diga su nombre. Ahora hay una mecánica que hay que desarrollar y es que la siguiente aldea
> no va a aparecer su dirección hasta que uno obtenga algo del mundo o alguien de la primera aldea o piedra de
> invocación al inicio de esa misión… pero primero sin nombre y ya después con nombre cuando se descubra. Si una aldea
> vence el asedio inicial, el clérigo puede activar la dirección del siguiente objetivo. Si cae la aldea, tal vez que
> no aparezca en la barra de objetivos, y que solo salga un mensaje en el chat indicando su dirección sin decir cuántos
> bloques está y ya. Si la encuentra pues ya se actualiza su libro y la barra de objetivos (que ahora se llamará la
> barra de aldea)."*

**Reglas** (lo que quedó implementado):

1. **NOMBRE determinista** ({@code VillageNames.nombre(i)}): la aldea 0 es el primer nombre de la tabla, la 1 el
   segundo… Igual en servidor y cliente **sin sincronizar nada** (misma idea que las coordenadas de
   {@code ObjectiveTargets}). La tabla **la escribió el jugador**: 30 nombres con su lore, agrupados en tres bloques
   (aldeas del bosque → espíritus y animales → misteriosas y oscuras) y **en ese mismo orden**, que encaja con la
   escalada del mod (cuanto más lejos del círculo ritual, más podrida está la tierra): las primeras son verdes y las
   últimas son ceniza y niebla. Si la partida pasa de la tabla, se repiten con numeral (*Valleverde II*), nunca dos
   iguales.
2. **La barra de ALDEA** (antes "de objetivos", {@code VillageHudOverlay} + {@code "aldea"} como capa) tiene **tres
   estados**: <b>sin revelar → no hay barra</b>; <b>revelada y no visitada → {@code Aldea  (1.234 m) →}</b> (dirección
   sí, nombre no); <b>visitada → {@code Aldea de Valdehierro  (12 m) ↑}</b>.
3. **Descubrir = ENTRAR** (radio de llegada, {@code ARRIVE_RADIUS} = 24), no verla de lejos: al entrar se apunta en la
   capability (`aldeasVisitadas`, por jugador y sincronizada), sale el aviso *"Has llegado a …"* y queda con nombre en
   la barra y en el Diario.
4. **Ganar un asedio NO cambia de objetivo: la barra se queda en la aldea salvada, con su nombre.** Al vencer se
   anuncia el nombre (*"Has salvado Aldea de Valleverde…"*) y se pone al día el Diario, pero el objetivo **no avanza**,
   así que arriba se sigue leyendo **la aldea que acabas de salvar con su nombre** (`Aldea de Valleverde  (0 m) ↑`).
5. **El que pasa a la siguiente es el CLÉRIGO**: al **hablarle** (clic derecho) *después* de salvar el pueblo, el
   objetivo **avanza** a la siguiente aldea y el clérigo **revela su dirección y su distancia** — y la barra la enseña
   **sin nombre** (`Aldea  (1.234 m) →`), porque el nombre solo llega al **entrar** en ella. Vale cualquier clérigo de
   cualquier pueblo del mod. Lo pidió el jugador, palabra por palabra: *"una vez ganado el asedio APAREZCA en la barra
   de aldea el nombre de la aldea actual recién ganada y sólo cuando vaya con el clérigo cambie al siguiente objetivo
   que es la siguiente aldea y su distancia sin revelar aún el nombre"*.
   *(La **piedra de invocación** sigue revelando el objetivo actual: es el "inicio de la misión" y el seguro contra
   perderse. Antes, el clérigo revelaba solo al ganar y el objetivo avanzaba solo; las dos cosas se cambiaron.)*
6. **Si la aldea CAE no se revela nada y el objetivo sí avanza** (esa aldea ya no se puede salvar): ni barra ni
   distancia, solo el aviso en el chat con el **rumbo** (*"…hay otra aldea hacia el noreste… y no sabe cuánto queda"*),
   y el Diario se actualiza solo cuando la encuentre y entre. Es literalmente lo que pidió el jugador.
6. **Diario del Invocado, un LIBRO de verdad** (`DiarioDelInvocado`): lo entrega la piedra (y lo vuelve a dar/actualizar
   si lo tiene). **No es un objeto del mod: es un libro escrito de los del juego**, así que al abrirlo se abre la
   **interfaz de libro** normal, con su título (*Diario del Invocado*), su autor (*Los clérigos*) y sus páginas. Lo
   pidió el jugador: *"debe ser un libro que pueda leer… no que cuando le dé click aparezca en el chat lo que dice; eso
   no se ve natural"*. Las páginas se **reescriben** al abrirlo (y al salvar una aldea) con lo que el jugador sabe
   **ahora**: por aldea descubierta, **nombre, coordenadas, estado** (viva / en asedio / a salvo con el sello / EN
   RUINAS) y **a cuántos metros y hacia dónde** cae. Se reconoce por una **marca en sus datos**, no por el nombre (así
   renombrarlo no rompe nada), y el contenido sale de un solo sitio: `VillageManager.estadoDeLaAldea`.
7. **Siembra en partidas ya empezadas**: una aldea que el mundo ya dio por resuelta es una aldea en la que el jugador
   estuvo, así que se le apunta como visitada y revelada **una sola vez** (en cuanto tiene una apuntada, no se vuelve a
   mirar). Sin esto, su partida de siempre nacería con el Diario vacío y la barra sin saber hacia dónde ir.
8. **El estado de la aldea, en un solo sitio**: `VillageManager.estadoDeLaAldea(level, índice)` devuelve
   `EN RUINAS` / `en asedio` / `a salvo, con el sello puesto` / `viva, sin socorrer` (ese orden: una caída manda, y el
   asedio se mira antes que el sello). Lo usan el **Diario** y el **arnés**, así que no hay dos copias de la regla que
   se desincronicen. Y la **barra** dibuja lo que decide `VillageBarText` (compartido, para que el arnés mida el mismo
   texto que se ve), no una copia dentro del HUD.

**Lo que hay que recordar al tocar esto**: el descubrimiento y el revelado son **por jugador** y van en la capability
auxiliar (se sincronizan al cliente, que es quien dibuja la barra); el **estado** de la aldea sigue siendo del mundo
({@code VillageSavedData}), así que el Diario lo lee en el servidor al usarse. Y una aldea caída **no** revela la
siguiente a propósito: el camino de salida es la piedra (el viaje al círculo ritual), que nunca deja al jugador sin
dirección.

**Medido con el arnés** (`MEDIR_ALDEAS`, dos corridas el 22-sep-2026 sobre una **copia** de su partida; las líneas
crudas están en `tools/arnes/medidas-aldeas.txt`):

```
[Village] Diario del Invocado sembrado para [Minecraft]: 3 aldea(s) que ya resolvio esta partida
[Arnes] ALDEAS indice=0 visitadas=[0, 1, 2] reveladas=[0, 1, 2]
[Arnes] BARRA DE ALDEA (aldea 0): con NOMBRE: "Aldea de Valdehierro"
[Arnes] BARRA DE ALDEA (aldea 1): con NOMBRE: "Aldea de Fuenteclara"
[Arnes] BARRA DE ALDEA (aldea 3): OCULTA (ni direccion ni nombre: hay que leer la piedra o ganar un asedio)
[Arnes] DIARIO: Aldea de Fuenteclara  (990, 990) — EN RUINAS · a 599 m hacia el noreste
[Arnes] DIARIO: Aldea de Robledal  (1414, 1414) — a salvo, con el sello puesto · a 0 m hacia el sur
```

Es decir: el guardado viejo **carga sin una sola excepción**, la **siembra** apunta las tres aldeas que esa partida ya
resolvió, la **aldea que no está en el guardado sale OCULTA** en la barra (el caso que pidió el jugador: la que viene
después de una que cayó) y el **Diario** lista nombre, coordenadas, estado (la caída, EN RUINAS) y rumbo.

**Los dos revelados y los tres textos de la barra, TAMBIÉN medidos** (3.ª corrida del arnés, llamando a los **mismos
métodos** que corren en juego):

```
[Arnes] BARRA oculta      -> null
[Arnes] BARRA revelada    -> Aldea  (1234 m) ->
[Arnes] BARRA descubierta -> Aldea de Peñasalbas  (12 m) arriba
[Arnes] CLERIGO antes:   revelada(3)=false
[Arnes] CLERIGO despues: revelada(3)=true barra="Aldea  (1234 m) ->"
[Arnes] CLERIGO otra vez: revelada(3)=true (idempotente)
[Arnes] PIEDRA antes:    revelada(5)=false
[LoreStone] [Minecraft]: revelada la aldea 5 (hacia el suroeste)
[Arnes] PIEDRA despues:  revelada(5)=true barra="Aldea  (1234 m) ->"
```

Y esa medida **cazó un fallo de rastreo**: la piedra **no revelaba nada** con un jugador sin ancla (el de pega del
arnés) y se iba **en silencio**; ahora deja un `WARN` (`[LoreStone] <jugador> leyo la piedra pero NO tiene ancla ni
spawn: …`). En una partida de verdad el ancla la pone el mod al entrar al mundo.

**Pendiente**: la **tabla de nombres** definitiva (la pasa el jugador) y, en el juego abierto, la **barra dibujada**
(es del cliente: lo medido es el texto que decide `VillageBarText`, no el píxel) y el **clic** en la piedra (se mide el
método que corre el clic). El camino "NBT del jugador anfitrión de una partida vieja" tampoco se ha medido en caliente:
en un servidor dedicado no hay jugador de verdad (queda cubierto por construcción: `getIntArray` de una clave ausente
devuelve vacío y los conjuntos se vacían antes de llenarse).

**El asedio de principio a fin NO se puede medir headless** (intentado, 22-sep-2026): el reloj del asedio solo corre
con el jugador **en la lista del servidor** (I86) y un `FakePlayer` **no está en ella**, así que queda EN PAUSA y la ola
nunca sale (`hayAsedio(3)=true`, `agresivos=0`, `revelada(4)=false` en toda la corrida). Lo que **sí** dejó medido ese
intento: el cuarto estado, **`en asedio`**, y que el **Diario lo enseña** (`Aldea de Peñasalbas (1838, 1838) — en
asedio · a 599 m hacia el suroeste`). Ver al clérigo revelar **en el momento de la victoria** hay que jugarlo.

### I88 · La etiqueta (nombre y oficio) es SOLO de los aldeanos del MOD

El jugador: *"Estoy viendo que las villas normales (vanilla) tienen a sus aldeanos con las mismas etiquetas que la
villa de mi mod. No deberían de tener etiqueta de nombre y profesión. Eso sólo es para los aldeanos del mod"*.

**Causa**: `VillageManager.refrescarEtiquetas` —el refresco genérico, cada segundo desde el tick del jugador— recorría
**todos** los aldeanos a menos de 64 bloques y les ponía la etiqueta del mod con `nombreDe` + `nombreDeOficio`. Y
`nombreDe` **cae al nombre del UUID** cuando el aldeano no tiene uno asignado (para que ningún aldeano, ni una cría
recién nacida, salga sin nombre), así que a un aldeano de vanilla no le faltaba nada: bastaba con pasar cerca para que
el mod lo bautizara y le pusiera "Nombre (Oficio)" encima. Se etiquetaba por **cercanía**, no por **pertenencia**.

**Regla**: la etiqueta es un distintivo del **pueblo del mod**, y para eso hay una marca: `DEL_PUEBLO_TAG`
(`DevilRpgDelPueblo`), que pone **el latido** al adoptar a los aldeanos de la aldea (`repartirNombres`, que es a la vez
quien les reparte nombre propio). Sin la marca:

- **no** se les pone etiqueta —`etiqueta()` y `refrescarEtiquetas` la saltan, así que ni nombre, ni oficio, ni
  actividad—, y
- si el mod se la había puesto **antes** (partidas viejas, con la regla de cercanía), **se le quita**… pero **solo si la
  puso el mod** (`ACTIVIDAD_TAG`): un nombre puesto por el jugador con una etiqueta de nombre **no se toca**.

**Medido con el arnés** (22-sep-2026), quitando y devolviendo la marca a un aldeano de la aldea 2:

```
[Arnes] ETIQUETAS aldea 2: 17 aldeano(s), 17 del pueblo (marcados), 17 con etiqueta
[Arnes] ETIQUETAS ejemplo ANTES:        delPueblo=true  etiqueta="Bibiana (Guardia arquero / nv 1) / Patrullando el corral"
[Arnes] ETIQUETAS ejemplo SIN la marca: delPueblo=false etiqueta="(sin etiqueta)"
[Arnes] ETIQUETAS ejemplo CON la marca: delPueblo=true  etiqueta="Bibiana (Guardia arquero / nv 1) / De guardia"
```

**Consecuencia a tener en cuenta**: la marca la pone el latido, que corre cada 10 s para las aldeas a menos de 140
bloques, así que un aldeano recién llegado a un pueblo del mod puede estar unos segundos **sin** etiqueta. Es
preferible eso a etiquetar a quien no es del pueblo.

### I89 · La MURALLA sí se rompe; lo de dentro de la aldea no (y el campo de fuerza es de la aldea YA GANADA)

El jugador, viendo un asedio parado en la puerta: *"no entiendo por qué los zombies del asedio inicial no entran a la
aldea, ¿no tratan de llegar al centro? ¿no rompen la barda para entrar?"*. **Tenían razón: no podían.** Dos reglas se
sumaban:

- `MoveToVillageCenterGoal` (la marcha al centro) **se apaga en cuanto el asediador tiene un objetivo** al que atacar
  (`getTarget() != null → false`), y dentro de una aldea siempre hay algo a la vista (guardias, aldeanos, el golem), así
  que se quedaban plantados fuera.
- Y romper, no rompían **nada**: `dentroDeLaAldea` vetaba picar en todo el disco de `FENCE_RADIUS + 2` (64) y **la
  muralla está en el radio de la valla (62)**. El comentario del código lo decía: *"El muro, las casas, la huerta y el
  kiosco están todos dentro de ese disco"*.

**Regla**: el veto protege **la obra del pueblo** (casas, plaza, huerta, kiosco), pero hay una **banda** —el anillo de
la valla, `MURALLA_ANCHO` = 5 bloques hacia dentro y hacia fuera, y de el nivel del pueblo hacia arriba (`MURALLA_ALTO` = 6), nunca
hacia abajo— donde **sí se pica**: es la **brecha** por la que entra un asedio. La usan los **dos** caminos que rompen
bloques (`breakBlockTowards` de la marcha y `BreakBlockGoal`, el que se abre paso hacia un objetivo), con un solo
ayudante (`protegidoPorLaAldea`), porque **el veto estaba al revés**: de más en la marcha (la muralla) y **de menos** en
`BreakBlockGoal`, que **no comprobaba nada** y podía picar dentro del pueblo.

Lo que cierra el círculo: la muralla rota **la repara el obrero** (está en el plano, I50/3b.72), así que un asedio
deja huella y el pueblo la levanta otra vez.

**CORREGIDO (22-sep-2026, lo aclaró el jugador)**: *"Los zombies en el asedio inicial, cuando se llega a la aldea, SÍ
pueden romper todo lo necesario; pero cuando se gana el asedio la aldea genera un campo de fuerza que no permite spawneo
de ningún enemigo dentro, y tampoco les permite ROMPER NADA. Posteriores asaltos: se spawnean fuera de la aldea y van a
intentar entrar buscando el centro, pueden romper bloques y crear escaleras de bloques para llegar, pero una vez
entrando ya no pueden romper nada"*.

**La regla queda así** (`AggressiveZombieEntity.protegidoPorLaAldea`, con el nuevo `elAsedioYaSeGano`):

- **Asedio sin resolver** (el **inicial**, el que el jugador tiene que ganar): la aldea **no** tiene campo de fuerza →
  se rompe **lo que haga falta**, por dentro y por fuera, para llegar al centro y a los aldeanos.
- **Aldea ya ganada** (`VillageSavedData.isSiegeResolved`, que es lo que enciende el campo): dentro **no se rompe nada**;
  la **muralla** (el anillo de la valla) y todo lo de **fuera** siguen rompibles, para que los asaltos posteriores
  puedan entrar y hacerse escaleras — pero una vez dentro no tocan nada.

La otra mitad del campo (`expulsarHostilesDeLaAldea`, que vacía la aldea de monstruos) **ya** estaba atada a
`isSiegeResolved` desde la etapa H; **la de romper no lo estaba**: la protección de dentro estaba activa **siempre**, y
por eso el asedio inicial se quedaba fuera sin poder picar. Un asaltante sin aldea asignada (`worldSiegeIndex < 0`)
tampoco tiene campo ✓.

**Medido con el arnés** (aldea 0 del jugador, que está **ganada**: `Resolved = [0]`; todo sobre una copia):

- El asaltante de la aldea **0** (ganada) picó **solo fuera de la aldea**: 3 bloques (2 de hierba y 1 tronco), todos a
  r = 66,7 (> 64) **y nada de dentro** ✓.
- Con un **cerco de piedra cerrado** (r=62, 3 de alto) el asaltante del asedio inicial se quedó **fuera** (r=61) y picó
  **2 bloques en 3 minutos**: la protección lo paraba, que es justo el fallo corregido. El cerco también enseñó que el
  anillo de su aldea tiene **huecos** (solo 7 bloques en todo el rumbo este, a la altura del suelo): sin cerco el
  asaltante entra **andando** (llegó a r=48, dentro) y lo mata la milicia.

**Dos fallos más, medidos y arreglados en la misma vuelta** (los dos dejaban el asedio parado aunque pudiera picar):

- El detector de atasco de `BreakBlockGoal` medía **la distancia al objetivo**: mientras el zombie **rodea** el muro esa
  distancia sigue bajando poco a poco, así que **no se disparaba nunca** (medido: rodeó un muro de piedra de 15 bloques
  y no picó nada en 3 minutos). Ahora se mide **por dónde está el zombie** (¿se ha movido 0,5 bloques?), en el goal que
  se abre paso hacia el objetivo **y** en el de la marcha al centro (que además exigía `getNavigation().isDone()`, y con
  una ruta viva que no lleva a ninguna parte tampoco picaba).
- El candidato a picar exigía `isSolid()` y **la valla no es un cubo**: el asaltante se quedaba de bruces contra la
  **valla de roble del parcela** sin picarla. Ahora se pregunta por la **forma de colisión** (no aire y con colisión).

**Y una línea de log nueva** —`[Siege] un asaltante de la aldea N pica X en Y`—: sin ella no se podía distinguir "no
pica" de "pica y el pueblo lo repone", y es lo que ha hecho medible todo esto.

**Y la otra mitad, ya medida** (segunda corrida del arnés, con el pueblo **sin aldeanos ni golems** —es una copia— para
que el asaltante no se fuera detrás de un vecino: medido, con aldeanos dentro se iba detrás de uno y llegaba a r=67 del
centro, **fuera** del pueblo, sin acercarse siquiera al cerco). Se le cierra al jugador de pega un **anillo de piedra**
(radio 7, 3 de alto) con él **dentro**, y se ponen dos asaltantes, uno de cada clase:

| asaltante | aldea | bloques picados |
|---|---|---|
| **asedio inicial** | `worldSiegeIndex = -1` (sin aldea → **sin** campo de fuerza) | **21** |
| **asalto posterior** | `worldSiegeIndex = 0` (aldea del jugador, **GANADA**) | **0** |

Los 21 del primero fueron: **8 `stone_bricks`** (el anillo de prueba), **4 `smooth_quartz`**, **4 `dark_oak_log`**,
**2 `bricks`**, **2 `oak_log`** y **1 `dark_oak_door`** — o sea, además del cerco, **la obra del pueblo por dentro**
(una casa, con su puerta): es exactamente el *"pueden romper todo lo necesario"* del asedio inicial. El de la aldea
ganada **no picó ni uno** ✓. Y la línea de log los distingue: `un asaltante de la aldea -1 pica …`.

**Pendiente**: el comportamiento **en juego** (el arnés mide asaltantes puestos a mano, no una oleada de verdad: el
reloj del asedio necesita un jugador real, ver I86), que lo verá el jugador.

### I90 · El cráter de un creeper también se tapa: el AGUJERO DEL SUELO

El jugador, con una captura de un hoyo **dentro** de la aldea y el recolector al lado: *"hay un hoyo que dejó un creeper
durante el asedio, ¿por qué nadie lo está reparando? Ahí está Leoncio el recolector, él debería de ser también
constructor"*.

**Por qué nadie lo reparaba**: la reparación va **por el plano** (`VillageGenerator.captureBlueprint`) y el cráter está en
**terreno natural**, que el generador no apunta. Medido en su partida: `OBRAS PENDIENTES: 0` —el plano **completo**— con
el hoyo abierto a la vista. El obrero daba la aldea por terminada.

**Regla**: el obrero repone, además del plano, las **celdas del suelo que faltan** dentro del recinto (radio de la valla,
62): una celda de **aire** por debajo de **la capa de tránsito**, con **suelo de aldea justo debajo** (`dirt`, `grass`,
`coarse_dirt`, `podzol`, `rooted_dirt`, `mud`, `gravel`, `sand`, `stone`, andesita, diorita, granito, `dirt_path`,
`farmland`) y hasta `AGUJERO_MAX_PROFUNDIDAD` = 4 hacia abajo. Se tapa **de abajo arriba** (cada celda tapada deja suelo
debajo de la de encima) con **hierba en la capa de arriba** (`nivel del pueblo - 1`) y **tierra** por debajo. Nunca se pisa una celda
que ya tenga bloque: si el jugador puso algo ahí, se queda.

Dos fallos medidos en el primer intento (los dos en el **mismo** sitio: el nivel del pueblo es la Y del **aire** sobre el suelo,
`VillageGenerator.groundY` devuelve `suelo + 1`):

- **El agujero era el propio aldeano.** La banda admitía `dy` hasta **+1**, así que el aire donde el aldeano tiene los
  **pies** —que tiene suelo debajo, la hierba— contaba como agujero. Medido con el arnés (`MEDIR_AGUJERO`, aldea 2 de la
  copia): los **tres** obreros devolvían `veObjetivo` = **su propia `blockPosition`**, o sea que su meta era poner un
  bloque **donde estaban de pie**. Ahora la banda es `nivel del pueblo - 1` hacia abajo, nunca la capa de arriba.
- **La hierba iba a la capa de abajo.** El bloque de la capa de arriba es `nivel del pueblo - 1`, no el nivel del pueblo: el cráter pedía
  `minecraft:dirt` en la celda del **césped** del suelo de la aldea. Ahora `nivel del pueblo - 1` es `grass_block` y por debajo,
  `dirt`.

**Medido de punta a punta** (misma corrida, cráter de 3x3x2 abierto por el arnés en `(1421, 120..119, 1421)` de la copia,
nivel del pueblo 120): `findRepairTarget` → `BlockPos{x=1421, y=119, z=1421}`; el cráter queda `... ... ...` en la capa de tránsito
y **`GGG GGG GGG` en `nivel del pueblo - 1`** (hierba, sin escalón) entre t=600 y t=800; y al final `veObjetivo=null` (la aldea vuelve
a estar completa). Lo tapó **Anselmo (Recolector)** con la etiqueta *"Reparando la aldea"* → *"Repuso tierra"* → otra vez
*"Recogiendo"*. Ver I91: el que lo tapó es el recolector **porque** su reparación va a prioridad 3.

**Alcance y límites (lo que esto NO distingue)**: por bloques, un cráter de creeper y un agujero **cavado por el
jugador** (o un hoyo natural) son lo mismo, así que la regla los tapa **todos**. No es un desastre de tapizado: el
terreno llano de la aldea es de radio 64 (`LEVEL_RADIUS = FENCE_RADIUS + 2`), el **talud** empieza en 64 (fuera del 62 que
mira la regla) y el generador **sella el suelo** al construir (`sellarSuelo`), así que una aldea sana no tiene casi nada
que la regla encuentre; y la búsqueda solo se paga cuando el plano **no** tiene nada pendiente.

**No medido**: el cráter concreto de la captura del jugador (celda a celda) y cuántos agujeros del suelo tiene una aldea
suya. Se mide con el arnés en modo `MEDIR_AGUJERO` (ver `tools/arnes/LEEME.md`).

### I91 · El RECOLECTOR es el constructor: su reparación va a prioridad 3

El jugador, en la misma captura: *"Ahí está Leoncio el recolector, él debería de ser también constructor"*. **Ya estaba
marcado como obrero** (medido: `Leoncio (Recolector)`, `Remigio (Clérigo)` y `Hortensia (Leñador)` marcados en su aldea)
y aun así **no reparaba**. El motivo era una **contradicción entre el comentario y el código**:

- `NITWIT` (el holgazán = el **recolector**) **sí** está en `VILLAGER_SPECIALTIES`: ocupa una **plaza del pueblo** y hay que
  reponerlo si falta. Por eso `VillageGenerator.esOficioDelPueblo(NITWIT)` devuelve **`true`**.
- Pero las dos preguntas de *"¿tiene faena?"* —la de `marcarObrero` (la prioridad) y la del orden de `vigilarObreros`
  (quién es obrero primero)— se hacían con `esOficioDelPueblo`. Resultado: al recolector **no** se le trataba como al
  aldeano sin faena, sino como a un oficio más → reparación a **prioridad 5** (la última, por detrás de su propio goal de
  recoger, 5, y del oficio de los demás, 4) y **nunca** entraba en la pasada 0 del reparto. Los comentarios de las dos
  funciones decían justo lo contrario (*"el holgazán/recolector… su reparación va a prioridad 3, por delante de todo"*).

**Medido (arnés, `MEDIR_AGUJERO`)**: el recolector tenía la marca de obrero y `veObjetivo` apuntando al cráter, pero en
las **tres** muestras (cada 10 s) sus goals activos eran `[5:VillagerCollectGoal* 2:VillagerGateGoal* …]`:
`VillagerRepairGoal` **no aparecía**. Es el goal selector de siempre: un goal de prioridad 5 no se evalúa mientras uno de
prioridad 4 tiene la bandera `MOVE`.

**Arreglo**: `VillageGenerator.tieneFaenaPropia(oficio)` = `esOficioDelPueblo(oficio) && oficio != NITWIT`, y las **dos**
preguntas de faena la usan. `esOficioDelPueblo` se queda como está en los otros cuatro usos (el reparto de puestos, la
reposición de profesiones), donde el recolector **sí** es un puesto del pueblo. Medido después: `3:VillagerRepairGoal`
entre sus goals, y **él** es quien tapa el cráter (I90).

### I92 · El leñador no sale de la aldea mientras su arboleda no esté poblada

El jugador, con la captura de **Hortensia (Leñador) "Yendo al arbol"**: *"todavía el leñador quiere ir afuera de la
aldea. Si el bosque dentro de la aldea no tiene todavía árboles que vaya al almacén por polvo de hueso a fertilizar el
árbol. El ir afuera es el último de los recursos"*.

**Medido en su partida** (aldea 0, `build/estado_lenador.py`, solo lectura): la **arboleda del pueblo** tenía **2 árboles
y 10 plantones** de sus doce plazas, y **fuera** había **243 árboles con la base a menos de 102 bloques**. La búsqueda
del leñador era **una sola, por distancia**, así que el árbol de fuera (a 25 bloques de él) le ganaba a los de su
arboleda (a **105**): de ahí que se fuera al monte con el bosque del pueblo a medias.

**Regla**:

- La búsqueda de árbol va <b>partida en dos</b> ({@code buscarArbol(level, dentro)}): primero <b>dentro</b> del recinto
  (la arboleda del pueblo y los árboles sueltos) y el monte de <b>fuera</b> solo <b>al final</b>, cuando dentro no queda
  nada que hacer (ni árbol, ni hueco que replantar, ni plantón que abonar, ni resto colgando, ni semillas que traer del
  almacén).
- La **arboleda del pueblo se mira siempre**, esté donde esté el aldeano: sus doce plazas se saben
  (`VillageGenerator.plantonesDeLaArboleda`), y el barrido normal es de 40 bloques **alrededor del aldeano**, así que
  una arboleda al otro lado del pueblo no se veía.
- Mientras la arboleda **no esté poblada** (menos de `ARBOLES_DE_LA_ARBOLEDA_ESTABLECIDA` = 6 de sus 12 plazas con
  árbol), el leñador **abona sus plantones**: va **andando** al **almacén** o a la **despensa** a por la harina de huesos
  (`RECOGER_HARINA`), se la lleva **en la mano** (`HARINA_POR_VIAJE` = 8) y la gasta en el plantón. Antes la cogía del
  cofre **a distancia** y solo mientras la arboleda no tuviera **ni un** árbol.

**Medido con el arnés** (`MEDIR_LENADOR`, su aldea): en **todas** las muestras el destino del leñador cae **dentro** de
la valla (`destinoDentro=true`) y la ronda es `Yendo por polvo de hueso` → `Cogio polvo de hueso (8)` → `Yendo a la
arboleda` → `Abono la arboleda` (harina del inventario 8 → 2), con la arboleda subiendo de **2 a 3 árboles** y los plantones
bajando de 10 a 9. Con el código de antes, el **mismo** montaje daba `destinoDentro=false` (a ~110 bloques del centro).

**Dos fallos del primer intento, los dos medidos** (y por eso están escritos aquí): el abonado de la arboleda iba con el
**cooldown del barrido de claros**, que solo baja cuando `canUse` llega hasta él —y con el descanso de 120 ticks tardaba
~40 descansos (4 minutos) en volver a mirar la arboleda—; y la arboleda **no se veía** desde lejos (ver arriba).

> ⚠️ **ACEPTACIÓN PENDIENTE (20-oct-2026, L2/L3):** esta entrada describe reglas ya implementadas y medidas
> parcialmente; **no** es una aceptación end-to-end de la prioridad «dentro primero» ni de todos los casos de reposición
> con harina (sin harina, sin plantones, crecimiento fallido, inventario lleno, tareas competidoras). El requisito vivo
> está en `docs/CONTINUAR.md`, sección «Pendientes de aldea — leñador y bosque interior (L1–L4)». Sigue **ABIERTO**.

### I93 · El polvo de hueso: lo recoge el recolector, lo muele el granjero y lo usa el leñador

El jugador: *"los granjeros tampoco nunca deben olvidar de hacer polvo de hueso además de cultivar, cosechar y entregar
vegetales"*.

**Medido en su partida**: **0 de polvo de hueso en toda la aldea** con **1 hueso** guardado y los **tres composteros a
nivel 1, 1 y 5** de 8 (ninguno había producido ni una harina). Y los **huesos no estaban** en la lista de lo que recoge
el recolector (`VillagerCollectGoal.esDelPueblo`), así que se quedaban en el suelo.

**Regla**:

- El **recolector** recoge los **huesos** (los sueltan los esqueletos que mata la milicia) y los guarda en el almacén.
- El **granjero** los **muele** en cada visita al kiosco: `VillagePantry.molerHuesos` los saca de la despensa y del
  almacén y deja el polvo de hueso en la despensa con la **receta de vanilla** (1 hueso = 3,
  `POLVO_DE_HUESO_POR_HUESO`).
- Y **no se olvida del compostero**: si la despensa está por debajo de `HARINA_MINIMA` (8) y lleva semillas de sobra, el
  compostero va **antes** que las faenas de la tierra. Era el paso que **no se alcanzaba nunca** —con los tres parcelas
  (216 celdas) siempre hay algo maduro—, el mismo fallo que tuvo la siembra (ver el paso 3 de `canUse`).

**Medido con el arnés** (`MEDIR_LENADOR`): `El granjero: Hizo 27 polvo de hueso (de 9 hueso(s))` (los 8 sembrados más el
que ya tenía la aldea), con el anuncio en su etiqueta, y la harina pasando por el inventario de los granjeros (`Abono la
huerta`) y por el del leñador.

**No medido**: el empujón del compostero (`HARINA_MINIMA`). En la corrida el pueblo tenía harina de sobra todo el rato
(el arnés se la repone para poder medir al leñador), así que esa regla no llegó a dispararse: está escrita y compilada,
pero **sin ver**.

### I94 · Los guardias revisan el almacén CADA DÍA y se ponen lo MEJOR (encantados primero)

El jugador: *"¿Por qué hay guardias que no tienen arma aun cuando en el almacén hay? Es de noche y están patrullando sin
equipo. Todos los días deben revisar una vez por lo menos el almacén y verificar si hay equipo para ellos, y si hay uno
mejor que lo cambien. Los equipos con encantamientos tienen prioridad. Los equipos viejos pueden ser reciclados por los
herreros para hacer equipo"*.

**Medido en su partida** (lectura del guardado): el **almacén** (cofre doble en rel (47,19)) tenía **1 espada de hierro,
1 escudo, 1 casco de cuero y 1 botas de cuero** para una milicia de 4-7: **solo uno** puede armarse y el resto patrulla
sin nada. Y el equipo que llega **no se reaprovecha**: el guardia armado no vuelve a mirar nunca.

**Lo que estaba mal** (`VillagerGuardGoal`):

- `equipado()` y `equipar()` pedían **`Items.IRON_SWORD` literal**: una espada de diamante, de oro, de piedra o
  **encantada** en el almacén no valía — el guardia se quedaba de brazos cruzados con el arma al lado.
- La armadura cogía **la primera** pieza del hueco, no la mejor (y el filtro del hueco se perdió al reescribirlo: un
  casco no vale de peto — corregido).
- **No había revisión diaria**: solo iba al almacén si le FALTABA equipo, así que un guardia con cuero no se cambiaba
  nunca a la de hierro.
- Y al coger la pieza se hacía `new ItemStack(s.getItem(), 1)`: **se perdían los encantamientos** (y el desgaste).

**Regla nueva**:

- **Puntuación por pieza** (`valorDeArma`, `valorDeArmadura`, `valorDeArco`, `valorDeEscudo`): material (cuero, oro,
  malla, hierro, diamante, netherita / madera, oro, piedra, hierro, diamante, netherita) **más `PRIORIDAD_ENCANTADO` =
  100 si está encantada** → *cualquier* pieza encantada gana a una sin encantar (lo pidió el jugador), y entre
  encantadas gana el material mejor.
- **Revisión diaria**: marca `DevilRpgEquipoRevisado` en el aldeano con el **día de juego** (`gameTime / 24000`); si el
  día ha cambiado, va al almacén aunque ya vaya equipado, y se apunta la revisión al llegar.
- **Se cambia solo si hay algo mejor**, se lleva la pieza **entera** (encantamientos y desgaste incluidos) y **deja la
  vieja en el almacén**, que es de donde el herrero la recicla (el reciclaje ya existía: hierro/malla → lingote, oro →
  lingote de oro, cuero viejo → cuero, con una reserva para no fundir el equipo de la milicia).
- Y el herrero **ya no funde lo encantado** (`contarChatarra`/`haySobranteChatarra`): lo encantado es de la guardia.
- El espadachín vale con **cualquier arma** (espada o hacha), no solo con la de hierro.

**MEDIDO (1ª corrida del arnés, `MEDIR_EQUIPO`, sobre una copia de su partida) — INCONCLUSA, y hay que decirlo**:
con el almacén sembrado a mano (espada de hierro normal, **espada de oro Filo V**, casco de diamante normal, **casco
de cuero Protección IV**, arco Potencia III, escudo y 32 flechas) y la revisión diaria marcada como pendiente en los
**5 guardias** de su aldea:

- Los 5 guardias estaban **sin nada** (`mano=[-] escudo=[-] casco=[-] peto=[-] grebas=[-] botas=[-] revisado=0`) ✓ el
  "antes" de la queja del jugador, medido.
- A los 30 s (t=600) el **almacén se había vaciado entero** (los 4+1 espadas, los cascos, el arco, el escudo: todo a 0)
  **pero los guardias seguían con todo vacío y su marca de revisión en 0** → o el arnés lee el equipo en el sitio
  equivocado, o lo que se llevó el material **no fueron los guardias**. No se puede afirmar ninguna de las dos cosas.

**CORRECCIÓN de lo anterior (importante, y era mi error)**: el almacén **no lo vació el mod, lo vació el ARNÉS**.
En `ticks == 600` el arnés vacía el almacén para su medida de la *remesa inicial de madera*, y `MEDIR_EQUIPO` no estaba
en la lista de modos excluidos: sembró el almacén a los 10 s y a los 30 s el propio montaje lo tiró. Arreglado (el modo
ya está excluido), y con eso la 2ª corrida es la buena.

**2ª corrida (almacén a salvo) — el fallo del guardia queda AL AIRE, sin diagnosticar**: el almacén mantiene el equipo
(espada de hierro ×4, espada de oro **Filo V**, casco de diamante, casco de cuero **Protección IV**, arco **Potencia
III**, escudo ×3) y los **5 guardias siguen sin nada y con su marca de revisión en 0** durante los 3800 ticks: no llegan
a `equipar` (que es quien marca y quien registra en el log). Y sin embargo el almacén **sí pierde** 2 espadas de hierro
(t=1400) y 1 escudo (t=2400) **sin una sola línea de "se equipo con"** → esos dos los coge **otro** camino, no el goal
del guardia (¿el alistamiento de la milicia?).

**ARREGLADO Y MEDIDO (3ª corrida del arnés)**: el equipo se revisa ahora **por CERCANÍA, desde el latido del pueblo**
(`VillagerGuardGoal.equiparSiEstaCercaDelAlmacen`, a 6 bloques o menos del almacén) y, si a un guardia le falta equipo,
el latido **le manda andando** al almacén (`caminarHacia`, sin teletransportes): así no depende de que el goal del
guardia consiga navegar, que era lo que fallaba.
<p>
Medido en su aldea (almacén sembrado a mano: espada de hierro, **espada de oro Filo V**, casco de diamante, **casco de
cuero Protección IV**, arco **Potencia III** y escudo): **los guardias se arman** —
`mano=[Iron Sword] escudo=[Shield] casco=[Iron Helmet]`, `mano=[Golden Sword(E)] escudo=[Shield] casco=[Leather
Cap(E)] botas=[Leather Boots]`, `mano=[Bow(E)]`, `casco=[Diamond Helmet]` — con la **marca de revisión en el día 2**
(`revisado=2`) y las líneas `se equipo con … : ENCANTADO/normal` en el log. Y lo importante: la **espada de oro
ENCANTADA** se la llevó un guardia **antes** que las de hierro (aunque el hierro es mejor material), que es exactamente
la prioridad que pidió el jugador ✓. El almacén se vació de equipo, que es lo que tiene que pasar: el pueblo se arma.

**Pendiente**: **1 de los 6 guardias** se quedó sin nada y sin revisar (no llegó a acercarse al almacén en la corrida:
el latido solo le manda si le falta equipo, así que con más tiempo debería armarse — hay que verlo en la corrida
larga); los **objetivos de armas y armadura del HERRERO** ("no están haciendo suficientes armaduras") siguen **sin
tocar**, que es la otra mitad de lo que pidió el jugador; y quién cogía 2 espadas y 1 escudo sin log en la corrida
anterior. El **modelo** del guardia con su equipo es del CLIENTE.

### I95 · Un suelo a la NIVEL DEL PUEBLO es una plataforma de un bloque: o lleva ESCALÓN, o se construye a `nivel del pueblo - 1`

El jugador: *"el punto de apoyo del almacén (517,64,666) es inalcanzable"*.

**Medido** en su guardado (aldea 0, centro `470,646`, nivel del pueblo **63**; `build/almacen_mapa.py`, solo lectura): el
cobertizo del almacén tenía su suelo de **`stone_bricks` en `y=63`** —la **nivel del pueblo**, o sea la capa que se pisa— con el
**césped del pueblo en `y=62`**, así que la capa de tránsito del cobertizo era **64** y
`VillageStorage.puntoDeApoyo` devolvía exactamente `(517,64,666)`. Subir ahí es un escalón de **1,0** y el juego sube
**0,6 andando**: **ningún aldeano podía subir**. Lo dejaban aparcado 5 min (I33) **siete aldeanos distintos** —los dos
herreros, el cocinero, el ganadero, el leñador...— y los **seis guardias**, con la línea literal
`no consigue llegar a BlockPos{x=517, y=64, z=666}: lo deja por 5 min`. Y quedaba escrito en el propio aldeano: medido
en el ganadero **Zacarias**, `DevilRpgPuntoFallido = (517,64,666)` con `DevilRpgPuntoFallidoHasta = 80965` y el reloj
del mundo en `75127` —o sea, **aparcado en ese mismo momento**—.

**El kiosco es la otra plataforma a el nivel del pueblo y NO falla**, y esa diferencia es la regla: el kiosco tiene **escaleras en
sus cuatro entradas** (medido: `E` en las cuatro celdas centrales de sus lados, `y=63`), o sea que el escalón **se
sube**. Los otros dos cobertizos del pueblo —el del **corral anexo** y el **taller del leñador**— no tienen el
problema porque ponen el suelo a **`nivel del pueblo - 1`** y se entra **andando** (su código lo dice: *"El SUELO (nivel del pueblo - 1: la
capa que se pisa es el nivel del pueblo, I1)"*).

**Regla:** un suelo **a el nivel del pueblo** es una **plataforma de un bloque entero** y, si el pueblo tiene que subirse a ella,
**lleva su escalón** (como el kiosco) **o va a `nivel del pueblo - 1`** (como los dos cobertizos). El almacén se pasa a la segunda
convención (**migración 69**, `VillageGenerator.bajarElAlmacenAlSuelo`): el cobertizo se construye con el suelo a
`nivel del pueblo - 1`, el interior despejado de el nivel del pueblo hacia arriba, y `VillageStorage` lee **sus cofres y su punto de apoyo en
la NIVEL DEL PUEBLO** (`pos`, `puntoDeApoyo`), no en `nivel del pueblo + 1`.

En las aldeas ya construidas lo **baja** un reparador, y es **idempotente** (su guardia es la capa de piedra del
cobertizo **viejo**, en el nivel del pueblo: si ahí no hay `stone_bricks`, no hay nada que bajar), **solo toca los bloques del
cobertizo** (piedra del suelo, troncos de los postes, tablones del tejado, el farol y sus cofres) y **saca lo de sus
cofres a la mano** antes de tirarlos (I6) para devolverlo al almacén nuevo; lo que no quepa se deja en el suelo del
cobertizo, donde lo recoge el recolector. Va **antes** de tirar el plano (I8).

### I96 · Un destino al otro lado de un PORTÓN de valla: el primer tramo es el PORTÓN

El juego **no le deja planificar el camino a un aldeano a través de una puerta de valla cerrada** (lo dice I44 y lo
mide el arnés: `createPath` devuelve `alcance=NO` con el destino al otro lado). De ahí salen dos fallos que se
sumaban, y los dos **medidos con el arnés** sobre su aldea (aldea 0, corral en `520,646`, gallinero en `512..516,
638..639`):

- **El aldeano no camina hacia el portón: se queda pegado a la valla.** El ganadero **Zacarias**, con el almacén al
  otro lado de la cerca del corral, se quedó **16 s clavado en `516,63,636`** —el rincón noroeste, **por fuera** de la
  valla— con el destino aparcado en `516,64,639`; y yendo a por un huevo del corralillo desde fuera del corral, lo
  mismo. El objetivo de su goal **sí** estaba al otro lado (por eso `vaACruzar` y el goal del portón no bastaban: el
  aldeano **nunca llegaba al portón**).
- **Y un portón que es un RODEO tampoco se abría.** El almacén está al **este** de la puerta **oeste** del corral: al
  ir del corral al almacén el aldeano **sale por el oeste y vuelve a rodear la cerca por el sur**, así que el destino
  final cae del **mismo lado del plano** de la puerta y `vaACruzar` decía que no iba a cruzar. Medido: el ganadero
  **oscilando** en `512,63,647` con `destino=511,63,646` / `destino=517,63,666` alternándose y el almacén a **19**
  bloques, sin cruzar nunca.

**Regla (dos piezas, las dos en un solo sitio):**

1. **`VillageGenerator.primerTramoDelPorton(level, center, nivel, desde, destino)`** devuelve **a qué portón hay que
   ir primero** (o `null` si no hay ninguno de por medio). Mira las cajas del anexo, **de fuera adentro**: para
   entrar en el **corralillo** desde fuera del corral, primero la **cerca grande**; para salir del corralillo,
   primero **su** portón; y solo cuenta si está **cerrado** (abierto, el camino se planifica solo). Los goals con un
   destino puede estar detrás de una cerca lo usan para **partir el viaje en piernas**, con **su propio contador de
   atasco cada una** (I38) y con el tramo del portón medido a `ALCANCE_PORTON` = 2,0 (< `ABRIR` = 2,6: al llegar ahí
   se le manda otra vez al destino real, que es lo que hace que el goal del portón se lo abra).
2. **`VillagerGateGoal.vaACruzar` también dice que sí cuando su destino ES la celda del portón**: a una puerta de
   valla solo se va para cruzarla, así que eso cubre el caso del **rodeo** (el destino final del mismo lado del
   plano). Con el portón abierto, el planificador ya traza el camino que pasa por él (y `abrir` le borra
   `WALK_TARGET`/`PATH` para que lo vuelva a pedir, I44).

**Y el portón del GALLINERO no lo bloquea el rebaño que vive dentro.** La guardia de "un animal pegado al portón" se
escribió para el portón **del corral** (el que sale fuera del recinto, I22) y se aplicaba **también** al del
gallinero, que va **de la caseta al corral** (de dentro adentro) y donde las gallinas **viven**: medido en su
guardado, **5 de las 8 gallinas** estaban a menos de 2,5 del portón del gallinero, así que no se abría. Para el
gallinero la guardia es el **hueco** (1,5: el animal tiene que estar **en la puerta**). Y la espera de "no para
siempre" pasa de **600** (30 s) a **120** (6 s) porque **tiene que ser más corta que la paciencia del aldeano que la
necesita** (160 ticks en el ganadero, 140 en el recolector y en la recogida): una espera más larga que la paciencia
es una espera **infinita**.

### I97 · Un destino FIJO aparcado no se vuelve a elegir (y lo que recoge el ganadero se mide con SU alcance)

Dos cosas del mismo reporte del jugador (*"el ganadero no coge los huevos del gallinero"*), las dos medido en su
partida (aldea 0, centro `470,646`, nivel del pueblo 63):

- **El ganadero tenía 4 huevos en el inventario y su destino fijo aparcado.** `DevilRpgPuntoFallido = (517,64,666)` (I95)
  y la etiqueta de **otro** goal (*"Recogiendo lo suyo"*). El goal de su oficio elegía el destino fijo
  (`ENTREGAR` → `VillageStorage.puntoDeApoyo`) **sin mirar si estaba aparcado**: arrancaba, `tick` veía el
  aparcamiento, soltaba el destino y `canContinueToUse` lo paraba — y **al arrancar había CANCELADO al goal de
  recogida** (`VillagerPickupGoal`, prioridad 6, las **mismas banderas** `MOVE`/`LOOK`). Con el punto inalcanzable eso
  pasaba **cada tres ticks**: no podía entregar los huevos ni recoger más.
  **Regla:** un destino **fijo** (el almacén, el punto de apoyo del corral) que está **aparcado** hace que el goal
  **no arranque** y espere un rato, igual que ya hacía `VillagerPickupGoal.canUse` con su destino: no se arranca para
  abortar en el tick siguiente. Medido con el arnés tras el arreglo: el ganadero deja de parpadear, se le ve con el
  goal de recogida (`goals=[6:VillagerPickupGoal]`), llena el inventario (4 → 8 huevos) y **entrega** (medido:
  `el ganadero guardo 8 cosa(s) de su oficio en la despensa` y **8** líneas de `N cosa(s) del corral al almacen`, que
  antes **no** salían porque el punto del almacén era inalcanzable).
- **El alcance con el que recoge del suelo es el SUYO** (ver arriba): el corral es su puesto de trabajo y tiene
  **valla de por medio**, así que lo que alcanza ahí lo mide su propio `REACH` (3,5), no el del recolector por oficio
  (2,5) ni el 1,8 que tenía. Lo medido, con el instrumento que toca en cada caso: **en vivo con el arnés** (con el
  alcance en 2,5) los huevos que están **encima de la paja** —los que con 1,8 no se alcanzaban **nunca**— ya se los
  lleva (se ve desaparecer el huevo viejo y subir el inventario); y **celda a celda contra el guardado**
  (`build/gallinero_medida.py`, que aplica la misma distancia que el goal) el corralillo **entero** —la fila norte a
  **3,04** del pasillo y los de la paja a **3,35**— solo lo cubre **3,5**. Lo que no se ha visto en vivo es la corrida
  con el valor final (3,5): lo que hay medido de él es la cuenta celda a celda.

**Lo que queda pendiente (dicho claro):** las celdas del corralillo se recogen **desde el pasillo**, pero un huevo
que caiga **dentro de la valla** (en la celda de la propia valla, cosa que pasa cuando la gallina se queda pegada a
ella) sigue necesitando entrar. Y entrar al corralillo es poco fiable por construcción: su único portón es una
**puerta de valla** (el juego no planifica a través de ella cerrada, I96), las gallinas **viven** en él y la puerta se
cierra sola a los 5 s (I22). Lo que sí se midió es que, con el portón abierto, el ganadero **entra y trabaja dentro**
(`PORTON … open=true` en los volcados, con los huevos del corralillo desapareciendo y el inventario subiendo).

> ✅ **CERRADO (comprobado el 9-oct-2026)**: el huevo que cae dentro de la valla ya no se persigue —se **descarta el que está dentro de un bloque** (I147, `buscarDropEnElCorral`)— y el corral pasó a tener **dos portones** (I197, `Bajando lo del corral` 49 → **1**), así que entrar dejó de ser el problema. Se deja la nota porque cuenta el camino, pero no es trabajo pendiente.

### I98 · Una horda del mundo va por el RELOJ del mundo (y la presión se acumula en el latido)

El jugador: *"¿y qué pasó con los raids del mundo? ¿por qué no llega ninguno al pueblo?"*.

**Medido** en su partida y sus logs (22-23 sept): en **todos** los logs hay **una sola** línea de horda
(`[Horde] 2 spawneados de 8 cerca de Dev (distancia 946 prob 0.30)`, o sea **a por él**), **ni una** de
`[Horda] … a por la aldea`, y en el guardado **`Pressure = []`** (la presión de la aldea nunca pasó de 0). Tres
cosas, las tres arregladas:

1. **La presión solo se acumulaba DENTRO de la elección de objetivo** (`pickHordeTarget`), y esa función solo corre
   cuando ya ha tocado un **roll** de horda. Y el **primer** roll no cuenta: `accruePressure` arranca la base con
   `elapsed = 0` (presión 0) → la aldea solo podía ser elegida en el **segundo** roll, 20-40 min después.
2. **El reloj del roll vivía en memoria** (`HordeManager.TICKS`): **cerrar el juego lo ponía a cero**, así que el
   roll solo llegaba en sesiones más largas que el intervalo (13-20 min según la amenaza). Es la misma familia que
   I86 (*"un reloj que corre sin el jugador"*), pero al revés: aquí el reloj **se perdía** al cerrar.
3. **El guardado solo escribía las entradas de `Pressure` con ticks > 0** (`for entry : pressureTicks`): una aldea
   que acababa de empezar a contar tenía `Since` y `Ticks = 0`, o sea que **perdía su punto de partida** en cada
   carga y el abandono no llegaba a contar nunca.

**Regla:** la presión del abandono se acumula **con el reloj del mundo**, en el latido
(`VillageManager.acumularPresionDelAbandono`, cada `VILLAGE_POLL_TICKS` = 10 s, para las aldeas **generadas**, **no
caídas** y que **no estén ya bajo ataque**: los mismos requisitos que usa `pickHordeTarget` para elegirlas), y se
**persiste la unión** de `pressureTicks` y `pressureSince`. El roll de la horda es un **TURNO**
(`gameTime / intervalo`): se dispara cuando **cambia el turno**, así que va con el reloj del mundo y sobrevive al
cierre (lo único en memoria es el último turno, para detectar el cambio). Y la horda que va **a por una aldea** no
exige que el jugador esté fuera de la zona protegida —va contra el pueblo, no contra él—: la que mide la distancia
del jugador es la que va **a por él**.

**Medido con el arnés** (`MEDIR_HORDAS`, aldea 0, reloj puesto para que el turno cambie ~16 s después de arrancar;
`tools/arnes/LEEME.md`): la presión **sube sola** con los latidos (`9600 → 9800 → 10000 → 10200…`, o sea 8 min → 9),
el turno cambia de **0 a 1** justo en el borde del intervalo (`gameTime 21989`) y `pickHordeTarget` devuelve
**`aldea 0`** con la línea `[Horda] la aldea 0 lleva 8 min sin socorro: elegida como objetivo`. **Lo que NO se puede
medir headless** es el **spawneo** de la oleada: `HordeManager` usa `level.players()` y un jugador de pega **no está
en esa lista** (la misma limitación que el reloj del asedio, I86) — esa parte la ve el jugador en juego.

### I99 · El camino NO pisa lo que no es terreno (una celda es de UNA pieza)

El jugador, con captura: *"¿y por qué el kiosco tiene un bloque de tierra en vez de escaleras?"*.

**Medido** en su guardado (aldea 0, kiosco en `470,646`, nivel del pueblo 63; `build/kiosco_tierra.py`): de las cuatro
escaleras de las entradas, **tres están bien** (norte, este y oeste) y la del **sur** —la celda `(470,63,650)`, que
el constructor pone con `escalera(Direction.NORTH)`— era un **`dirt_path`**, y lo era **en el mundo y en el plano**.
Ese `dirt_path` **sobresale un bloque** (va en el nivel del pueblo, no a ras de suelo), que es exactamente lo que se ve en la
captura.

**Causa (de ORDEN):** los caminos se dibujan **después** del kiosco y `VillageGenerator.line()` pone el camino en
`groundY(px,pz) - 1`, o sea **sobre el bloque de superficie que encuentre**. En esa celda `groundY` ya veía la
**escalera** (sólida en el nivel del pueblo) → el camino se pintó **en su celda**, se la comió, y como el **plano se captura
escaneando el mundo**, el plano se quedó con el camino y el obrero lo daba por bueno: la escalera no volvía nunca.

**Regla:** `line()` **solo sustituye terreno natural** (`esTerrenoNatural`): una escalera, una losa, tierra labrada o
un bloque del jugador **paran el camino** (pasa de largo). Y `asegurarKiosco` **reafirma las cuatro escaleras de sus
entradas** (`asegurarLasEscalerasDelKiosco`, idempotente, una celda por entrada): corre en el latido, así que
**arregla las aldeas ya construidas sin migración** —igual que `asegurarHerreria`, `asegurarBarraca` y el propio
`asegurarKiosco`— y **no toca** lo que el jugador haya puesto ahí (lo deja y lo dice en el log).

### I100 · Lo que el pueblo entrega es el objeto DE VERDAD (no un equivalente vacío)

El jugador: *"al hacer clic con el botón secundario en el libro del invocado no me abre nada, ¿por qué no puedo ver
los pueblos descubiertos?"*.

**Medido** en su `playerdata` (`build/libro_jugador.py`): el libro de su inventario es un `minecraft:written_book`
con el NBT **`{count, Slot, id}` a secas**, o sea **sin un solo componente**: ni `written_book_content` (no tiene
contenido) ni la marca del mod. Con eso `DiarioDelInvocado.esElDiario` era **false** (el mod no lo reescribía) y
**no era el Diario** (así que no había aldeas que leer por ningún lado). Venía de la **recompensa por salvar una
aldea**: `VillageManager.grantReward` daba `new ItemStack(Items.WRITTEN_BOOK)` —con el comentario literal
`// receta (por ahora un libro genérico)`—.

**Regla:**
- La recompensa entrega **el Diario de verdad**, por la **misma puerta** que la piedra de invocación
  (`DiarioDelInvocado.entregarSiNoLoTiene`: se lo da si no lo tiene, lo pone al día si lo tiene, y si no le cabe lo
  suelta a sus pies). Un solo sitio para las dos (I4).
- **Un libro escrito se puede leer transformado**: el mod cancela el clic derecho **entero** mientras el jugador es
  hombre lobo (`onRightClickItem`: *no usar objetos*), y eso incluye los libros — que es lo que hacía que "no
  abriera nada" (el servidor nunca llegaba a `WrittenBookItem.use`, que es quien manda el paquete que abre la
  pantalla; comprobado en el bytecode de `ServerPlayer.openItemGui`). Los libros escritos quedan **exentos**: el
  estado normal del jugador es el hombre lobo y el Diario se tiene que poder leer cuando quiera (lo pidió así:
  *"debe ser un libro que pueda leer"*).

**Para una partida ya empezada** (la suya): el Diario se consigue **volviendo a leer la piedra de invocación** —
`entregarElDiario` no tiene guarda de "ya leída", así que si no lo tiene se lo da (y `loreStoneRead` ya estaba a 1,
o sea que no vuelve a dar experiencia).

### I101 · La aldea NO produce pedernal: las flechas dependen de lo que traiga el jugador

Lo preguntó el jugador: *"los herreros también hacen flechas y el arquero las usa y las dispara? … que en el almacén
haya flechas. ¿Qué otra cosa se necesitaría?"*.

**Medido en su guardado y sus logs** (aldea 0, nivel del pueblo 63; `build/flechas_medida.py`):

| Eslabón | Estado |
|---|---|
| El ganadero **sacrifica pollos** | ✅ **36** en dos días de logs (`El ganadero: sacrifica un Chicken`) → **plumas** |
| El herrero **hace flechas** | ✅ **56** tandas de `Hizo 4 flechas` (224 flechas) — receta `Flechando`: 1 palo + 1 pluma + 1 pedernal = 4, con objetivo `OBJETIVO_FLECHAS` = **64 en el almacén** |
| El **arquero** las usa | ✅ `VillagerGuardGoal`: saca `FLECHAS_POR_VIAJE` del **almacén** y dispara flechas de verdad (gasta una por disparo) |
| El **almacén**, hoy | ❌ **355 troncos, 32 tablones, 2 cuerdas, 30 palos** y **ni una pluma, ni un pedernal, ni una flecha** |
| Los **arqueros**, hoy | ❌ **2, 0 y 0 flechas** en el inventario (Josefa, Dorotea, Aurelia) |
| El **pedernal** | ❌ **nadie lo produce**: no hay ninguna meta que cave grava y el recolector no lo barría |

**Regla (lo que se ha hecho):** el **recolector** barre también **pedernal y flechas** (`VillagerCollectGoal
.esDelPueblo`): antes solo los barría un herrero **a 20 bloques** de él, así que lo que caía fuera de ese radio
(también las flechas que sueltan los esqueletos que mata la milicia) se quedaba en el suelo.

**Lo que queda, dicho claro:** el **pedernal es el cuello de botella** y la aldea **no puede producirlo** (haría
falta una **cantera de grava**: una meta que cave grava, que hoy no existe). Como el agua embotellada del clérigo
(I87), hoy es material **que trae el jugador**: con pedernal en el almacén el herrero hace flechas (tiene palos y
las plumas salen de los pollos) y los arqueros se rearman solos.

> ✅ **CERRADO (comprobado el 9-oct-2026)**: la aldea **sí produce pedernal** desde **I102**: el minero filtra el adoquín que saca (**4 adoquines → 1 pedernal** en la balsa de su caseta) y la grava le da su 10 % de vanilla, así que no hace falta ninguna cantera nueva. Se deja la nota porque cuenta el camino, pero no es trabajo pendiente.

> **ACTUALIZADO EN LA ETAPA I (I102):** el jugador contestó a esto pidiendo un **MINERO** que *"excave el suelo hacia
> abajo… y el cobblestone que recoja, que lo filtre en agua para sacar algunos pedernales"*. La aldea **sí** produce
> pedernal desde entonces: **4 adoquines → 1 pedernal** en la balsa de la caseta del minero (y la **grava** que pica
> da su 10 % de pedernal de vanilla). El cuello de botella pasa a ser la **madera de los marcos** (ver I102).

### I102 · La MINA del pueblo es del MINERO (y él arranca la cadena del hierro)

Lo pidió el jugador: *"mejor haz otra profesión que sea de minero, y que excave el suelo hacia abajo, haciendo
túneles, andamiajes, soportes, escaleras en espiral, todo para sacar minerales; luego en su lugar de trabajo fundirlos
y el cobblestone que recoja, que lo filtre en agua para sacar algunos pedernales. **Su lugar de trabajo no lo debe
regenerar ningún otro trabajador**, ya que se taladraría seguido; **quien puede regenerar lo que construya es el propio
minero**. Debe tener también su hora de comida y descansar como todo aldeano. El material necesario para construir,
como tablones, y las herramientas, que las saque del almacén. Debe haber un **herrero de herramientas** que haga
herramientas para que el minero haga su trabajo, similar a los otros 2 herreros."*

**La geometría (dónde y cómo), que es lo que más se puede equivocar:**

| Pieza | Regla | Por qué |
|---|---|---|
| **Solar y caseta** | Solar **11×11** en `rel (-9, +12)` (base `456,653`, eje `461,658`), a **15** de la plaza y **58** del almacén; caseta **7×7** con el **cortapiedras** (su puesto de trabajo), **horno**, **balsa de agua a ras del suelo**, cama y farol | El solar se midió libre con `build/solar_mina.py`; el cortapiedras es el puesto del oficio `MASON` (I31) y sin él el juego le borra el oficio |
| **Caracol** | Radio **4** (anillo de **32** celdas), **medio bloque de bajada por celda** (**16** por vuelta), de el nivel del pueblo a `MINA_FONDO = -58` (**240 pasos**) | Un bloque entero **no se sube** andando (I26/I95: `maxUpStep` 0,6) y la mina se recorre **en los dos sentidos** |
| **Pieza del caracol** | **Losa** en los pasos pares y **adoquín entero** en los impares | **No escaleras**: una escalera tiene la cara alta en **una** dirección (I26) y el anillo tiene **esquinas**; en una esquina el que sube sale por el lado del escalón y el siguiente está un bloque entero más abajo (**1,0, no se sube**). La losa es uniforme en las cuatro direcciones. Comprobado celda a celda (`build/mina_geometria.py`): **todos** los saltos son 0,5 |
| **Soportes** | Marco de **dos postes (2 de alto) y su viga** cada **16 escalones** (8 bloques) en el caracol, y cada **8 celdas** en las galerías | Con uno cada 4 escalones el pueblo no da abasto de tablones (8 marcos por vuelta): medido, lo asierra el herrero de herramientas |
| **Galerías** | Cada **8 bloques** de descenso, **24** celdas en cruz (norte, este, sur, oeste), con su marco y su antorcha | Es lo que "saca minerales" de verdad, y en cruz para no agujerear siempre el mismo lado |
| **Luz** | Antorcha en la pared cada **4 bloques** | Los monstruos nacen a **luz 0** y la mina está **dentro de la muralla**: un zombi ahí dentro **corta el latido del pueblo entero** (I11) |
| **Agua y lava** | Una **bolsa** se sella con adoquín y el túnel sigue; **más de 12 celdas seguidas** (un mar, un acuífero) **paran la mina**, con **piedra labrada** de tope | Lo pidió el jugador: *"que selle las bolsas; si es un mar, que pare"* |

**Lo que hace el minero** (`VillagerMinerGoal`, prioridad 4 como los demás oficios): cava la siguiente celda (hueco
de paso de **tres** celdas, I26), **se lleva lo que pica** (adoquín, tierra, grava y **el botín de las vetas**), pica
además las **vetas que se le quedan a la vista** en las paredes del túnel, rellena el suelo hueco, pone el **marco** con
los tablones del almacén y la **antorcha**; cada cierto trabajo **sube** a su caseta a **fundir** el hierro, el cobre y
el oro crudos (con su carbón o con la leña del almacén, respetando `RESERVA_LENA`) y a **colar** el adoquín en la
balsa (**4 → 1 pedernal**), y **baja lingotes, pedernal, carbón y gemas al almacén**. Su **pico se gasta** (una unidad
de uso por celda, la durabilidad de verdad: 250 celdas el de hierro) y cuando se rompe va a por otro; los forja el
**herrero de HERRAMIENTAS** (3 lingotes + 2 palos, `OBJETIVO_PICOS = 2`), y **come y duerme** como todos
(`tieneHambre` / `estaDescansando`: no empieza faena en esas franjas).

**Reglas (lo que NO se puede romper):**

- **La mina es del minero** (lo pidió él): el pozo, los marcos y las galerías se construyen con `level.setBlock`
  **directo**, así que **no entran en el plano** y el **obrero no los repone** (I8). El **plano**, el **nivelado** y el
  **tapagujeros del suelo** (I90) **excluyen** la mina: el tapagujeros y el plano, con el radio **estrecho** del pozo
  (`MINA_POZO_RADIO = 6`: ahí solo ha tocado el arranque del caracol, y alrededor está la aldea y su suelo se repara
  igual); el **nivelado**, con la **zona** entera (`MINA_EXCLUSION_RADIO = 29`, que cubre las galerías) y **solo para
  el AIRE** —el terreno natural de esa zona se nivela como cualquier otro, o la mina dejaría un hoyo en la meseta
  desde el día en que se genera—. Sin esto el obrero rellenaba el pozo a los diez segundos (por bloques es idéntico a
  un cráter de creeper) y el minero cavaba contra él para siempre.
- **La CASETA sí es del pueblo**: se construye con `colocar` (entra en el plano, la mantiene el obrero) y es
  **idempotente** con testigo (su suelo de piedra labrada), así que llega a las aldeas ya construidas **sin
  migración**, como la herrería o el taller del leñador. Y como **cambia lo que se construye**, sube
  `CURRENT_LAYOUT` a **70** y el plano se vuelve a capturar (si no, el obrero no tendría nada que reponer de la
  caseta: es la lección de la 67, I8).
- **El minero NO toca lo que ha puesto el pueblo** (`elMineroPuedePicar`: aire, terreno natural o una pieza suya).
  El anillo va a **4** del eje y la caseta llega a **3**: el caracol pasa **pegado a la pared este de su propia
  caseta**, así que sin esa guarda el minero le abriría un boquete para poner los postes de un marco (y el obrero se
  pasaría la vida reponiéndolo). Es I24/I27 aplicada al pico.
- **El progreso se MIRA en el mundo, no se guarda** (`progresoDeLaMina`, `progresoDeLaGaleria`): cuántas celdas del
  caracol y de la galería tienen ya su pieza. Así, si el jugador rompe una celda del caracol, el minero **la vuelve a
  hacer** en vez de saltársela para siempre, y no hay ningún contador que se pueda desincronizar con la mina de
  verdad. La **galería se cava ANTES de poner la pieza de su celda**, que es la que mueve el progreso: una galería no
  se puede quedar a medias nunca.
- **El hierro no se puede quedar en crudo**: el minero funde lo que saca, y si no puede (sin pico con el que volver,
  o sin combustible) el **herrero funde el crudo del almacén** (`RAW_IRON`/`RAW_COPPER`/`RAW_GOLD` → lingote). Es lo
  que cierra el círculo del pueblo. Y para **arrancarlo** —una aldea vieja no recibe la remesa inicial del almacén—
  la **caseta trae una vez** un **pico de hierro y 6 lingotes** al almacén (`VillageStorage.asegurarElPicoDelMinero`,
  solo si no hay ningún pico): medido en el guardado del jugador, su aldea tenía **0 lingotes y 0 crudos**, así que
  sin eso el minero se quedaba plantado pidiendo herramienta para siempre.

**Fallos que costó (medidos con el arnés, `MEDIR_MINERO`):**

1. **La boca salía 13 bloques más allá**: la caseta ya trabaja con el **eje** de la mina y le pasaba el eje a un
   ayudante que espera el **centro de la aldea** (`celdaDelCaracol` suma `MINA_OFFSET` por dentro). Medido: la celda
   de la boca salía con **césped** y el minero no tenía por dónde empezar. Ahora hay **una sola cuenta**
   (`celdaDelCaracolDesdeElEje`) y la de centro y eje son la misma.
2. **Subía al taller después de CADA celda** (16 celdas en 136 s, casi todo andando): el disparador era "tiene
   adoquín y algo cavado". Ahora sube con **tanda hecha** (32 adoquines, mineral crudo, sin antorchas o inventario
   lleno).
3. **En la galería el destino era la celda SIN cavar** (piedra): el caminante no puede ir a una celda por la que no
   se anda, así que el minero se quedaba plantado **en la superficie justo encima de la mina**, con la etiqueta
   "Bajando a la mina" y sin camino. El destino es la **última celda hecha**.
4. **Se quedaba "Picando" de pie en el cofre del almacén**: al acabar de cargar material no recalculaba la faena y el
   `destino` seguía siendo el almacén (etiqueta `Picando -> 517, 63, 666`, sin cavar una celda).
5. **La galería salía HACIA DENTRO** (la del paso 16, esquina suroeste, apuntaba al este: por donde va el caracol), así
   que su primera celda era la del paso 15 —ya cavada y con su pieza— y el minero **se comía su propio escalón**. El
   progreso oscilaba **16 → 15 → 16** y en el log salían en bucle `caracol paso 15` / `galeria … celda 1 de 24`. Ahora
   la dirección es **siempre hacia fuera** del pozo.
6. **Subía a vaciar el inventario cada tres celdas**: se le llenaba de **tierra, arena y grava** (basura que no le sirve).
   Medido: **dos celdas de galería en once minutos**. Ahora no recoge basura (de la grava solo el 10 % de pedernal) y
   sube con tanda hecha.
7. **El `JOB_SITE` en disputa con el latido**: si en la aldea hay **otro cortapiedras**, el latido y el goal se lo
   quitaban y se lo daban **en cada pasada** (`el puesto de trabajo en 459, 63, 656 tenia el ticket PERDIDO … liberado
   y reclamado`, cada 10 s y para siempre). Ahora, si ya tiene **un** cortapiedras, no se toca.
8. **La comida paraba la mina**: con hambre y comida en el pueblo se para a comer (lo pidió el jugador), pero si la
   taberna no le da la ración se quedaba plantado en la puerta (medido: minutos sin cavar y sin comer). Ahora espera
   `ESPERA_DE_COMIDA_MAXIMA` (20 s) y, si no come, vuelve al tajo.

**Medido con el arnés** (`MEDIR_MINERO`, corridas sobre copias de su partida: aldea 0, nivel del pueblo 63, 240 pasos hasta el
fondo):

| Qué | Medida |
|---|---|
| **Caseta, boca y pico** | `caseta del minero y boca de la mina en 461, 63, 658`; el minero reclama su cortapiedras, va al almacén, coge un **pico de hierro** nuevo y a los **45 s** está en la primera celda |
| **El caracol** | pasos **1 → 16** (15 celdas, **8 bloques de descenso**) en **42 s**; la celda de la cara pasa de `grass_block` a `cobblestone_slab` (su pieza) |
| **La galería** | la del paso 16 (8 bloques): sale **hacia fuera** (celdas `457,54,663` y `457,54,664`, al **sur**), 2 celdas en **5 s**, con su marco y su antorcha |
| **El pedernal** | **6 pedernal** en el almacén (4 adoquines → 1, una colada cada 40 ticks en la balsa) |
| **La fabricación** | `hace 4 antorchas con un carbon y un palo` y `deja lo sacado en el almacen (pico si, tablones 11, antorchas 16)` |
| **El pico** | desgaste **18/250** tras 18 celdas (una unidad de uso por celda) |
| **Comida y descanso** | se le ve `Comiendo en la taberna` y de noche el goal no arranca (`estaDescansando`) |

**Lo que esta medida NO cubre, dicho claro**: el servidor headless corre a los ticks que le deja el equipo (en la
corrida larga, ~15 TPS y no 20), así que los tiempos de reloj son **del arnés**, no de su partida; y en una corrida
puede haber **dos albañiles** (el que planta el arnés y el que repone el latido), así que una muestra de "el minero"
puede ser de uno u otro. Lo que se ve **en el cliente** (la mina dibujada) no se mide aquí.

**SEGUNDA VUELTA: LA MINA SE MUDA AL DESCAMPADO (migración 71).** Nada más verla construida, el jugador pidió dos
cosas: *"mete más la cama del minero porque quedó fuera y bloquea la puerta. También mueve la cabaña del minero
porque está muy cerca del centro, ponlo más bien en un lugar cercano al muro y donde haya mucho espacio que no se
haya utilizado aún"*.

- **La cama estaba EN LA PARED**: el pie iba en `(c+1, c+2)` con la cabecera al sur, o sea que la cabecera caía en la
  celda de la **pared sur** —justo al lado de la puerta— y asomaba por el hueco (era la cama que se ve en su captura).
  Ahora va **dentro**, pegada a la pared **este**: pie en `(c+2, c-1)` y cabecera en `(c+2, c)`.
- **El solar se muda** de `rel (-9,+12)` (a **15** de la plaza) a `rel (+33,-29)` → eje `(503,617)`, base `(498,612)`,
  a **44** del centro y a **18** del muro. Lo eligió `build/solar_mina2.py` sobre su guardado: **625 de 625** celdas
  libres en un entorno de **25×25** (el descampado del noreste; también el sitio con más hueco de toda la aldea) y las
  columnas del caracol son las más **macizas** y secas de las candidatas junto al muro (la peor racha de agua es de
  **5** celdas, muy por debajo del tope de sellado del minero), o sea que la mina no se va a parar a los diez bloques.
- **La mina vieja se RETIRA** (`VillageGenerator.deshacerLaMinaVieja`, migración **71**): la caseta (su suelo de
  piedra labrada, las paredes, el tejado, el cortapiedras, el horno y la balsa) vuelve a ser **césped y aire**, y el
  **pozo** que el minero hubiera cavado se rellena (**césped** en la capa que se pisa, **piedra** por debajo). Sin
  esto quedarían **las dos casetas** —la vieja está en el plano y el obrero la repondría— y el pozo viejo sería un
  agujero en el suelo del pueblo que el tapagujeros iría rellenando a medias. La migración **tira el plano** y el
  nuevo se captura ya con la caseta nueva dentro (I8).

### I103 · La huerta se cosecha ANTES de compostar, y un parcela SIN DUEÑO se coge aunque su ticket esté perdido

El jugador, otra vez: *"otra vez los granjeros están dejando demasiadas parcelas sin cosechar. Ya no hay verduras para
comer pero las parcelas no están siendo cosechadas. ¿qué pasa?"*.

**Medido en su guardado** (`build/huerta_edades.py`, `build/granjeros_estado.py`, `build/cofres_aldea.py`): las tres
parcelas **llenas y sanas** (0 vacías, 0 pisoteadas) con **34 / 25 / 35 plantas maduras** sin cosechar, y la
**despensa con comida de sobra** (21 de ternera, 22 patatas, 16 zanahorias, 24 huevos, 15 huevos estrellados…): el
atraso era de la **huerta**, no de la comida. Y **medido con el arnés** (`MEDIR_HUERTA`, ampliado para volcar la tierra
cultivo a cultivo, los composteros con su dueño y los monstruos dentro del recinto):

```
[Arnes] GRANJERO c38cb784 nombre=Ursula ... job=SIN PUESTO   <- la tercera granjera, sin estación
[Arnes] COMPOSTERO parcela 0 en 437,63,660 bloque=composter poi=SI dueno(s): NADIE   <- libre y sin dueño
[Arnes] TIERRA parcela 0: MADURAS 37 | creciendo 37 | VACIAS 0     <- y ahí se quedó CUATRO minutos
[Arnes] MONSTRUOS DENTRO DEL RECINTO: 0                              <- el latido del pueblo sí corría
```

**Dos causas, las dos en el reparto del trabajo:**

1. **La estación se buscaba MAL cuando su ticket estaba perdido.** `reclamarEstacionesDelPueblo` pedía al gestor de
   puntos de interés **la estación ocupada MÁS CERCANA** (al centro de la aldea) y, si era de otro aldeano,
   **abandonaba**. Con el compostero del **parcela 0** con el ticket perdido y el del **parcela 1** (más cerca del
   centro) en manos de otro granjero, la tercera granjera se quedaba **sin puesto para siempre**: su parcela se quedaba
   sin nadie y con 37 plantas maduras que no bajaban ni una. **Regla:** de las estaciones de su oficio se elige
   **una LIBRE** y, si no hay, **una OCUPADA SIN DUEÑO** (el ticket perdido, que se suelta y se coge); la "más
   cercana" es el último recurso.
2. **El compostero iba ANTES que la cosecha, y con UNA semilla por viaje.** El paso del polvo de huesos (que existe
   desde I93, porque el leñador también lo gasta en la arboleda) estaba **por delante** de cosechar, y como el
   granjero va con las semillas justo por encima del tope (`SEMILLAS_MAX`), cada paseo echaba **una** semilla: su log
   lo escribia (`Lleno el compostero con 1 semilla(s)`, una y otra vez). **Regla:** la faena que **produce** (cosechar,
   labrar, sembrar) va **antes** que la que **transforma** (compostar, abonar) — cuando se llega al compostero ya no
   queda nada maduro, así que el viaje no le quita el turno a nadie— y al compostero se va con un **puñado**
   (`SEMILLAS_MINIMAS_PARA_COMPOSTAR = 4`), salvo que falte harina de verdad.
3. **Y una red de seguridad**: un granjero **sin estación** ya no se reparte el parcela por UUID a secas (podía caer en
   el de un compañero y dejar otro sin nadie): se le da **el parcela que no tenga dueño**.

**Medido después** (misma corrida, ~9 min): `Ursula` **reclama su estación de farmer en 437,63,660** y los tres
composteros quedan con dueño; las maduras bajan **37 → 10 → 0**, **4 → 1 → 0** y **20 → 10 → 0**, las parcelas siguen
llenas (`VACIAS 0`) y la despensa sube de **267 a 466 puntos** con las verduras de **58 a 154**. Líneas literales en
`tools/arnes/medidas-huerta.txt` (segunda vuelta).

> **La lección, en una línea:** una estación **libre** no se coge por cercanía al centro sino **buscando la que no
> tiene dueño**, y la faena que **produce comida** va antes que la que **la transforma**.

**TERCERA VUELTA: LA BARRIDA DEL PARCELA (y el aldeano atrapado en su casa).** El jugador afinó lo que quería: *"lo
que quiero es que una vez que un granjero está en una parcela, revise TODA y coseche TODAS las que ya están maduras.
Si llegan a sobrar, que pare cuando llegue a su límite de capacidad y deje sin cosechar las que sobran, entonces es
cuando ya puede ir a la despensa a dejar todo"*. Tres cosas, las tres medidas con el arnés:

1. **La barrida** (`VillagerFarmGoal`, tarea `COSECHAR`): al cosechar una mata, el granjero busca **la siguiente
   madura de SU parcela** y sigue con ella **sin soltar la faena** (el mismo patrón que ya usaban abonar y recoger del
   suelo). Solo para cuando **no queda ninguna madura**, cuando la siguiente **ya no le cabe** (entonces el inventario
   está lleno: a la despensa, que es justo lo que pidió) o cuando se le acaba el tiempo. Antes hacía **una celda por
   salida** y volvía a decidir, así que entre cosecha y cosecha se iba a la despensa cada 8 unidades y dejaba el resto
   de la parcela a medias.
2. **El tope de semillas era el tapón**: guardaba hasta **72** (`SEMILLAS_MAX` 8 + `SEMILLAS_PARA_COMPOSTAR` 64) —
   **1-2 huecos del inventario**— y con los huecos llenos de semillas `leCabeLaCosecha` decía que no: la barrida se
   cortaba a las **8-11 unidades** y el parcela se quedaba en **12-15 maduras para siempre** (medido). Ahora
   `SEMILLAS_PARA_COMPOSTAR = 8` (tope 16) y el compostero se atiende en cuanto hay 4 de sobra.
3. **El rescate no la veía**: `rescatarAldeanosAtrapados` solo miraba a los aldeanos a **más de 4 bloques** de la
   nivel del pueblo; la granjera **Ursula**, congelada **dentro de su casa** en `428,65,669` (nivel del pueblo 63, su cama en el piso de
   arriba y la escalera debajo de los pies), quedaba **exenta** y no la rescataba nadie: su parcela se quedaba con
   **36 plantas maduras** y en el log salía `no consigue llegar a 440,63,668` cada 5 min. Ahora se exime al que está
   **en la calle por la altura de los pies** (`nivel del pueblo + 0,6`: lo que se sube andando, I26/I95), así que a los 30 s sin
   moverse se le baja a la plaza.

**Medido después**: parcela 0 **36 → 21 → 0** maduras (en cuanto pisó la calle), parcela 2 **15 → 9 → 6 → 0**, parcela 1
**1 → 0**, los tres con **74/74 celdas sembradas** (`VACIAS 0`) y la despensa de **267 a 525 puntos** con las
verduras de **58 a 193**. Líneas literales en `tools/arnes/medidas-huerta.txt` (apartados 3 y 4).

**CUARTA VUELTA: LA COMPUERTA SE ABRE Y SE CRUZA (y la huerta no es de los golems).** En su partida el jugador vio
*"cosechan y ponen guardando lo suyo… van y vienen unos cuantos bloques sin ir a la despensa pero perdiendo tiempo sin
terminar de cosechar todo"*, y su log lo escribe:

```
[13:29:52] El granjero: Guardo 8 en la despensa
[13:29:52] c38cb784-... no consigue llegar a BlockPos{x=440, y=63, z=668}: lo deja por 5 min
[13:29:53] el granjero guardo 13 cosa(s) de su oficio en la despensa      <- el goal de "guardar lo suyo"
[13:30:06] c38cb784-... no consigue llegar a BlockPos{x=440, y=63, z=667}: lo deja por 5 min
```

**Lo que pasaba**: el granjero no conseguía cruzar la compuerta de su parcela y, al rendirse, el goal aparcaba **la
mata que iba a cosechar** (`stuckTicks = STUCK_LIMIT` en la pierna de la entrada → `canContinueToUse` aparcaba el
**objetivo**): cada intento fallido se llevaba por delante **una planta del borde** (440,668 → 440,667 → …) y, como el
goal de la huerta se rendía, entraba el de recoger, se iba a la despensa con la cosecha y volvía **a fallar en la
misma compuerta** — con **cuatro compuertas** por parcela, tres de ellas sin usar.

**Reglas (el jugador lo dijo claro: *"es una puerta!!! debe poder abrirla y cruzar sí o sí"*):**

- **Aparcar la ENTRADA, no la mata** (I33): cuando no puede cruzar, se marca la **entrada** como fallida y se
  **prueba otra compuerta** (`mejorEntradaLibre` ordena las cuatro por cercanía y salta las aparcadas). La mata sigue
  disponible: no se pierde ni una planta del borde por culpa de una compuerta.
- **Abrirla él mismo y rehacer el camino**: si ya está al lado (3 bloques), el granjero la abre por
  `VillagerGateGoal.abrirParaUnAldeano` (el juego no deja que un aldeano abra una puerta de valla: la abre el pueblo)
  y, **con la compuerta ya abierta, se le borran `WALK_TARGET` y `PATH`** para que la ruta nueva cruce — la que traía
  se calculó con ella cerrada y acababa en su propia casilla, pegado a la valla. Es el mismo remedio que ya usaba
  `VillagerGateGoal.abrir` (medido allí con Isidoro).
- **La huerta no es de los golems**: el golem de hierro lo pone el **juego** (`Villager.spawnGolemIfNeeded` lo crea
  **al lado del aldeano que lo convoca**), así que un granjero dentro de su parcela lo hacía **nacer en la huerta** — y
  la tierra de cultivo pisada se vuelve tierra y el parcela se pierde. `CommonForgeGolemEventSubscriber` corta el
  suceso: si el golem acaba de nacer sobre la huella de un parcela **no entra** (y queda en el log), y si viene del
  guardado **se le saca a la calle**. La red de seguridad para el que se cuele andando está en el latido
  (`VillageManager.sacarLosGolemsDeLaHuerta`, que también saca al que ya estaba dentro en el guardado del jugador).
  La prueba de "sobre la huerta" es solo X/Z (`VillageGenerator.sobreLaHuellaDeUnBancal`), que es lo bastante barata
  para un suceso de spawn.

**QUINTA VUELTA: EL PAN ES DEL COCINERO (y el viaje a la despensa vuelve con 16).** El jugador lo remató en la misma
tacada: *"el cocimiento de los panes no lo debería hacer el granjero sino el COCINERO"* y *"que los granjeros lleven de
una vez `LLEVAR_TRIGO = 16`"*.

- **Quien hornea es el cocinero**: el granjero ya **no** hornea nada (su log ya no dice `Guardo 8 y horneo 2 pan(es)`,
  solo `Guardo N en la despensa`); deja el trigo y se va. El pan lo hace `VillagerCookGoal.hornear` en el **ahumador
  de la taberna**, en la misma tanda que la cocina —un solo tronco paga las dos cosas— y con la misma receta de
  vanilla (`VillagePantry.WHEAT_PER_BREAD` = 3 de trigo por hogaza) y el mismo tope por visita
  (`HORNEAR_MAX` = 2 hogazas). El `canUse` del cocinero se enciende también cuando **no hay carne pero sí trigo de
  sobra** (`hayTrigoQueHornear`): antes, con la despensa llena de trigo y el corral sin exceso, el cocinero se quedaba
  de brazos cruzados.
- **La reserva de cría viaja con el horno**: `RESERVA_DE_TRIGO_PARA_CRIAR` (4) sale del granjero y se muda a
  `VillagePantry`, que es donde está el horno (regla de I68: el horneado **nunca** deja al ganadero sin trigo para
  criar → sin cría no hay cuero ni lana). Quien hornea es quien respeta el tope; por eso el tope vive con el horno.
- **Si el pan no cabe, el trigo vuelve al barril**: igual que en `cocinar`, la materia prima no se destruye porque la
  despensa esté llena de verdura (se devuelve el trigo y se hornea cuando haya hueco).
- **Cada viaje lleva 16**: `LLEVAR_TRIGO = 16` (eran 8) — el doble de comida por paseo a la taberna, que está a 40-55
  bloques. El hueco del inventario aguanta 64, así que 16 no compromete la barrida del parcela (lo que la cortaba eran las
  semillas: ver `SEMILLAS_PARA_COMPOSTAR`).
- **Y EL RESCATE DEL ATRAPADO CUENTA LA CELDA EN HORIZONTAL (x,z)**: el arreglo de la vuelta anterior (eximir al que
  está "en la calle" por la altura de los pies) **no bastaba**, y lo cazó el arnés: la granjera **Ursula** se quedaba
  **botando** en la escalera de su casa (misma columna `428,669`, la Y oscilando entre **65 y 67** con el nivel del pueblo en 63)
  más de **80 s** con su parcela 0 en **29 matas maduras** que no bajaban, y en el log **no salía ni un solo**
  `estaba atascado dentro de una casa`. La causa: `rescatarAldeanosAtrapados` guardaba la celda con
  `blockPosition().asLong()`, que **incluye la Y**, así que **cada bote reiniciaba el contador** de "lleva 30 s
  quieto" (`ATRAPADO_TICKS`) y el rescate no disparaba **nunca**. Ahora la celda se mide con
  `BlockPos.asLong(x, 0, z)`: quieto = "no cambia de columna", que es lo que de verdad significa estar atrapado.
- **Y solo se baja al que NO sabe irse solo**: junto a "quieto 30 s y por encima de la calle" se exige ahora que **no
  tenga ruta** a la plaza (`createPath(...).canReach()`), porque estar 30 s en la misma columna **no** es estar
  atrapado si el aldeano puede caminar (está esperando o trabajando). En el **kiosco**, que va un bloque por encima de
  la calle y tiene dentro la despensa y el ahumador, sin este filtro se bajaba a la plaza al **cocinero** en plena
  faena (medido con el arnés: Teodoro llegó a **24 s** quieto en `498,664` antes de moverse por su cuenta). A Ursula
  **no** le quita el rescate: su ruta a la plaza acababa en su propia casilla (`a1=3n alcance=NO fin=428,68,665`).

**RESUELTO EN LA MISMA VUELTA (migración 72): la puerta de la taberna al almacén.** El jugador dijo que sí a abrir el
paso, y se abrió con una **puerta de servicio en el muro ESTE de la taberna** (`abrirElPasoDeLaTabernaAlAlmacen`), a la
nivel del pueblo, **una celda al sur del centro del cobertizo** (la columna despejada de la rejilla de postes de 3 en 3, que es
donde enfrente está el punto de apoyo) y con dos celdas de suelo llano al otro lado, así que **no hay escalón**. Es
idempotente (si ya hay puerta no escribe; si el paso ya está en aire no le pone una puerta a un boquete) y va **antes
de tirar el plano** (I8), o sea que la puerta entra en el plano y el obrero la mantiene.
Medido con el arnés, con la siembra de leña **apagada** para medir la cadena entera: la ruta al almacén pasa de
`a1=14n alcance=NO fin=511,63,666 dFin=6.00` a **`a1=24n alcance=SI fin=516,63,666 dFin=1.00`**, y el cocinero
**va él por la leña** (`cogio 4 tronco(s) del almacen` ×3), **cocina** (`8 pieza(s) cocinadas` ×8) y **hornea 16
hogazas** (`horneo 2 pan(es)` ×8) sin que se le sembrara nada. Ver `tools/arnes/medidas-huerta.txt`, apartado 6.

**Y QUEDA APUNTADO** (medido en esa misma corrida, no es de esta migración): el **leñador** falla al ir a su arboleda
(`426/432,63,629`, 17 veces) y los aldeanos **lejanos** (a 50-60 bloques, p. ej. el guardia en la barraca o la
recolectora en la plaza) sacan `almacen=NO(nulo)` simplemente porque el planificador no da ruta desde tan lejos; los
herreros y el minero, que vienen del norte, siguen llegando.

> ✅ **CERRADO (comprobado el 9-oct-2026)**: el leñador **tala** (I104: **6 árboles** y **6 entregas** en la corrida, con los avisos de arboleda reducidos a los 2 primeros) y los viajes largos dejaron de depender de una ruta directa porque van **por TIRONES** (I105). Se deja la nota porque cuenta el camino, pero no es trabajo pendiente.

### I104 · Nadie trabaja de pie encima de una CAMA (el leñador que no salía de casa)

Lo pidió el jugador al ver el hallazgo de la vuelta anterior: *"corrige al leñador"*.

**Medido con el arnés (23-sep-2026, aldea 0)**: la leñadora **Tomasa** amanecía **de pie sobre su cama**
(`columna=428,665 y=67.56 pies=red_bed home=428,67,665`) y desde ahí **no tenía ruta a ninguna parte**:
`rutaAPlaza=a1=1n alcance=NO fin=428,68,665 dFin=44.70` — el planificador le devolvía **su propia casilla**. Se
pasaba el día dando pasitos por encima de la fila de camas (columnas 424/426/427/428, todas a `y=67.56`) con su
etiqueta en "Yendo al arbol" y el log llenándose cada 5 min de `no consigue llegar a BlockPos{x=426, y=63, z=629}`
(los huecos de su arboleda): **17 avisos y 0 troncos talados** en una corrida. Y el rescate de I103 **no lo veía**,
porque ése pide **30 s en la misma columna** y ella cambia de columna al caminar por las camas.

**La causa** es que **una cama no es una casilla de pie** para el planificador: el aldeano se despierta encima —las
camas de esa casa están pegadas unas a otras y el piso de arriba está lleno— y desde ahí no encuentra ni un nodo
válido. Probado primero **lo fino —bajarle a la casilla libre de al lado— y NO vale** (medido: se le teleporta al
hueco entre camas, tampoco tiene ruta porque el piso está desconectado, el cerebro lo empuja hacia su objetivo
andando en línea recta, se sube a la cama y vuelta a empezar: **20 avisos en 4 min** sin moverse del sitio).

**Regla:** `VillageManager.bajarDeLasCamas` — al aldeano adulto **de pie encima de una cama** que **no está durmiendo
ni en su franja de descanso** se le baja a **la calle** (la misma casilla de la plaza que usa el rescate) tras el
mismo margen de 30 s (`ATRAPADO_TICKS`); desde la calle va a trabajar por su cuenta. **Al que duerme no se le toca**
(dormir en la cama es legítimo).
**Medido después del arreglo** (misma copia, ~12 min): **una sola** bajada de la cama en toda la corrida, **6 árboles
talados**, **6 entregas al almacén** (`el lenador guardo 16 cosa(s) de su oficio`), y sus avisos de "no consigue
llegar a la arboleda" quedan en los **2 primeros** (antes de bajarle); el resto son árboles del monte a 100+ bloques
que aparca y sigue. Sin regresiones: tres parcelas a 0 maduras, golems 0 y el cocinero con 7 viajes por leña y 160
horneadas. Ver `tools/arnes/medidas-huerta.txt`, apartado 7.

**Y QUEDA APUNTADO (la causa de fondo, sin arreglar)**: el **piso de arriba de esa casa está desconectado** del bajo
para el planificador (desde el hueco entre camas tampoco hay ruta), así que cada mañana hay que bajarle (una vez, no
en bucle). El origen es el **apiñamiento de camas** de esa casa (migración 14: "hasta 4 por casa"): el juego no
encuentra casilla libre al despertar y deja al aldeano **encima** de la cama. Arreglarlo del todo es de
plantilla/migración de casas, no de goals. El mismo patrón apareció en la **posada de la taberna** (`6fceef7a`
rescatado de `511,68,667`), así que mientras tanto la red de seguridad es este arreglo más el rescate de I103.

### I105 · El planificador no da ruta a más de ~56 bloques: los viajes largos van por TIRONES

Lo reportó el jugador con dos capturas: *"el minero no baja al almacén, se queda atorado en el segundo piso"*, con su
etiqueta en **"Yendo al almacen"** y la F3 en `512,68,667` (la galería de la posada de la taberna).

**La causa, medida en el bytecode del juego** (`javap` sobre `PathNavigation.createPath`): la región de búsqueda se
construye **alrededor del ALDEANO** con radio `FOLLOW_RANGE + 8`; el `FOLLOW_RANGE` de un aldeano son **48**, así que
**56 bloques**. A un destino más lejos **no le da ruta ninguna**, y sin camino el aldeano **empuja en línea recta**
hacia su objetivo: el minero entró en la taberna, subió la escalera del comedor y se quedó contra la pared este de la
galería — exactamente el sitio del que hubo que **rescatar al guardia Ubaldo** en la corrida anterior. Desde su mina
(`503,617`) el almacén (`517,63,666`) queda a **51** bloques de recta pero mucho más de camino (rodeando la taberna),
así que no había ruta. El mismo límite explica al **recolector** (`rutas[almacen=NO(nulo) plaza=SI(9)]` desde
`463,652`) y las **matas lejanas** que el leñador aparca (a 100+ bloques).

**Regla:** `VillageManager.tironHacia` — si el destino está a más de `ALCANCE_DE_LA_RUTA` (**40**, con margen sobre
los 56), al aldeano se le manda a un **tirón intermedio**: un punto a **28** (o 16, o 34) bloques **en dirección al
destino** que **tenga ruta** desde donde está (se prueba con `createPath`, buscando una casilla de pie en anillos de
3 por si el punto cae en una pared o un árbol); y si ninguno la tiene, a la **plaza del pueblo**, que está al alcance
desde cualquier parte de la aldea. **El aldeano sigue midiendo su llegada contra el destino de verdad**, no contra el
tirón: la faena no se adelanta (importante en el almacén, cuyas cajas se abren por distancia). El tirón se recalcula
solo cuando se llega al que tenía, así que no cuesta nada por tick.
**Medido** (MEDIR_MINERO, ~7 min): el minero pasa de quedarse en `512,68,667` (galería, `y=68`) a **bajar a la calle
y llegar al almacén** — `pos=515,63,662 destino=517,63,666` → `pos=516,63,663 | Cargando material` — y los avisos de
`no consigue llegar a 517,63,666` se quedan en **1** (el primero, antes del tirón). Ver
`tools/arnes/medidas-minero.txt`, apartado 2.

**Y LO QUE APARECIÓ DEBAJO (otra cosa, y es del jugador)**: ya en el almacén, el minero **espera** porque **no hay
pico** — `El minero: no hay pico en el almacen (lo forja el herrero de herramientas: 3 lingotes de hierro y 2 palos):
espera` (×7), su mano va `pico=SIN PICO(0/0)` y el almacén solo tiene **3 pepitas de hierro** (ni un lingote), así que
el herrero solo saca palos. Es el **cebo del pico** roto (sin pico no hay mineral → sin mineral no hay lingotes → sin
lingotes no hay pico): la aldea nace con su remesa (1 pico de hierro + 6 lingotes), pero en esta partida ya se gastó.
Como el pedernal de I101, eso es **del jugador**: con un pico (o 3 lingotes de hierro) en el almacén, el minero vuelve
a la mina. **Y desde I106 ya no hace falta que sea de hierro** (el herrero se forja el de madera solo).

### I106 · El pico del minero se forja del MEJOR material que el almacén pueda pagar

Lo pidió el jugador al ver el cebo del pico (I105): *"Que haga un pico de madera, y luego que piedra y luego hierro y
así sucesivamente"*.

**Regla** (`VillagerSmithGoal.recetaDePico`, que es lo primero en la lista del herrero de herramientas): se prueban de
**mejor a peor** —<b>diamante</b> (3 diamantes), <b>hierro</b> (3 lingotes), <b>piedra</b> (3 adoquines) y <b>madera</b>
(3 tablones), todos con 2 palos— y se forja **el primero que se pueda pagar** y del que no haya ya `OBJETIVO_PICOS`
(2) picos de ese nivel **o mejor**. Eso da las dos cosas que pidió:
- **arranca con lo que haya** (tablones y palos hay siempre: los trae el leñador) y **sube solo**: con el de madera el
  minero saca adoquín, con el de piedra saca hierro, con el de hierro saca diamante y con el de diamante, todo;
- **mejora** lo que hay: con dos picos de madera y hierro en el almacén, forja el de hierro.

**El oro queda fuera a propósito**: no sube de nivel sino que **baja** (un pico de oro no puede con el hierro) y el
minero no lo acepta (`VillagerMinerGoal.recoger` pide madera, piedra, hierro, diamante o netherite), así que forjarlo
sería dejar en el almacén un pico que nadie usa.

**Medido** (MEDIR_MINERO, copia de su partida, ~13 min, con el almacén sin picos ni lingotes como el suyo):
`El herrero de herramientas: Forjo un pico de madera` **×3**; el minero pasa a `pico=minecraft:wooden_pickaxe(1/59)`,
**vuelve a la mina** (`dCara` 23,56 → 10,31) y **vuelve a cavar** (`pasos=16` → `19`, con adoquín en el inventario); al
gastarse el pico (59 usos) el herrero forja otro. Ver `tools/arnes/medidas-minero.txt`, apartado 3.

### I107 · La despensa se come VARIADA: no hay comida que no se coma

Lo pidió el jugador: *"revisa que todos los aldeanos coman toda la comida que se produce (zanahorias, betabel,
etc.)"*.

**Auditoría** (leída en el código, no supuesta): `VillagePantry.comida()` **cuenta bien** todo lo que produce el
pueblo (pan, carne cruda y cocinada, patata asada, huevo estrellado, vegetales y trigo) y el censo del latido llega a
`FENCE_RADIUS + 44` = **106** bloques, así que el que trabaja fuera del muro (el ganadero del anexo, a 43-57, el
leñador, el minero) **también come**. En la corrida de medida: **0 avisos de hambre** con 19 aldeanos.

**Pero había comida que no se comía nunca** (tres agujeros de verdad):
1. **Los HUEVOS ESTRELLADOS**: `comida()` los cuenta, pero `sacarComida` no los tenía en ninguna lista → se quedaban
   en la despensa para siempre (en su partida había **52**). Ahora entran en el grupo de lo cocinado.
2. **LOS VEGETALES**: el orden era fijo (pan → cocinado → vegetales → crudo → trigo) y, como el cocinero repone el pan
   tan rápido como se come, las zanahorias/patatas/betabeles **no se tocaban**: medido, en doce minutos subieron de
   **103 a 225** con la despensa entre 500 y 1140 puntos y el pan siempre a cero.
3. **LA PATATA ASADA** no cruzaba del almacén a la despensa (faltaba en el filtro del granjero, `VillageFarmGoal`):
   se contaba como comida pero se quedaba en el almacén.

**Regla:** `sacarComida` come **de lo que MÁS SOBRA** — el grupo con más puntos por encima de su reserva
(`RESERVA_PAN` 4, `RESERVA_COCIDA` 4, `RESERVA_VEGETAL` 16, `RESERVA_CRUDA` 8, y el trigo con
`RESERVA_DE_TRIGO_PARA_CRIAR` 4) — y, si ningún grupo tiene exceso, del orden de siempre: **la reserva es una
preferencia, no un candado** (la aldea no se queda sin comer teniendo comida). Así la despensa se mantiene **variada
y sin montones**: lo que se produce se come y lo que queda es la reserva del cocinero y del ganadero.
**Medido** (MEDIR_HUERTA, ~9 min): las verduras **bajan** (`207 → 191`; antes solo subían), el pan ya no se come al
instante (`0 → 36` en el cofre) y el trigo se acumula menos (300 semillas → 0, al compostero). Ver
`tools/arnes/medidas-huerta.txt`, apartado 8.

### I108 · La arboleda del pueblo se planta UNA vez (el que replanta es el leñador)

Lo pidió el jugador dentro de la misma auditoría: buscar **redundancias** entre los goals y el latido.

**Regla:** `VillageGenerator.asegurarArboleda` (que se llama **en cada latido**) solo planta si la arboleda está **a
cero**: es el **arranque** de una aldea que nace sin bosque (una islita, un desierto, una llanura pelada) y la red de
seguridad si algún día se queda sin nada. Antes rellenaba **gratis** cualquier hueco vacío en cada pasada, así que al
**leñador** le reponían el plantón en cuanto talaba un árbol del pueblo: su ciclo (semilla → plantón del almacén →
árbol → troncos) quedaba de adorno y **la madera salía de la nada**.
**Medido:** `arboleda del pueblo plantada` **0 veces** en la corrida (antes salía en cada pasada), y el leñador siguió
talando y **entregando al almacén** (`el lenador guardo 15/16 cosa(s) de su oficio`).
**Y lo que NO es redundancia** (comprobado con grep, para que quede escrito): las **antorchas** las hace y las coloca
**solo el minero** (el recolector solo las recoge del suelo y el latido no toca antorchas: las farolas del pueblo son
*lanterns* de la construcción); el **pan** lo hornea solo el cocinero (el granjero lo transporta y `feedVillagers` deja
un pan para la cría); los **tablones y palos** los hace solo el herrero de herramientas; y **fundir mineral** lo hacen
el minero (su horno) y el herrero (su fragua) **a propósito** (cada uno con lo que tiene a mano; el herrero es la red
de seguridad de lo que quede en el almacén).
**Queda apuntado (redundancia real, sin tocar):** el **`JOB_SITE`** lo escriben **dos sitios** — el latido
(`reclamarEstacionesDelPueblo`) y los propios goals (`reclamarElPuesto` del minero y del herrero, que además cogen el
ticket del POI). Hoy conviven porque los goals aceptan el puesto que ya tienen, pero lo suyo es que el latido reparta y
los goals solo lean.

> ⚠️ **PENDIENTE L4 (20-oct-2026):** la arboleda actual es la caja **22×18** del noroeste (`ARBOLEDA_X0/X1` =
> `-46/-25`, `ARBOLEDA_Z0/Z1` = `-32/-15` relativas al centro), con **doce plazas**. Se quiere ampliar hacia la parte
> trasera, cerca de la muralla pero dentro del recinto; antes hay que inspeccionar la geometría real y preservar
> caminos, portón, edificios, trabajo y defensa. **No hay coordenadas nuevas decididas.** Requisito en
> `docs/CONTINUAR.md` (L1–L4); sigue **ABIERTO**.

### I109 · El CARBÓN VEGETAL vale como carbón (y sin carbón el minero no se queda en bucle)

Lo preguntó el jugador: *"el carbón para hacer antorchas se puede hacer quemando logs en el furnace, ¿no?"*. **Sí** (1
tronco → 1 carbón vegetal, la receta de vanilla) y hacía falta, porque el pueblo **no producía carbón**: las antorchas
se hacían **solo con `Items.COAL`** y el único carbón era el de una veta (o el que trajera el jugador).

**Regla:** `VillageStorage.esCarbon` vale para **carbón y carbón vegetal** (la antorcha de vanilla acepta los dos) y
el **minero**, en el taller de su caseta, **quema un tronco en el horno** cuando no le queda carbón y va justo de
antorchas; la leña la trae el leñador al almacén y él se la lleva cuando la necesita (el `recoger` la pide también
para esto).

**Y EL ARNÉS CAZÓ UN BUCLE** (con una siembra nueva, `vaciarElCarbonDelAlmacen`): sin carbón en el cofre,
`leFaltaDelAlmacen()` pedía carbón y palos para las antorchas, no los encontraba **nunca** y el minero se quedaba
**yendo y viniendo del almacén** — **59 líneas** `yendo: Yendo al almacen (Cargando material -> 517,63,666)` y la mina
**parada en el paso 19** (no llegaba al taller, así que tampoco podía fabricarse el carbón). Arreglado: **la leña
también cuenta** como material de antorchas (con un tronco se fabrica el carbón vegetal), así que una ida al almacén le
deja completo y se va a trabajar.
**Medido** (MEDIR_MINERO con el carbón del almacén vaciado, ~6 min): `quema un tronco en el horno y saca 1 de carbon
vegetal (para las antorchas)` **×2**, `hace 4 antorchas con un carbon y un palo` **×2**, su inventario pasa por
`1x charcoal` → `8x torch`, y **vuelve a cavar** (`caracol paso 17` y `paso 18`). Ver
`tools/arnes/medidas-minero.txt`, apartado 4.

### I110 · El leñador remata los troncos que quedan COLGANDO (donde tala y en el monte cerca de él)

Lo pidió el jugador con una captura de troncos en el aire junto a la muralla: *"¿por qué el leñador no quita todos los
logs flotantes justo debajo del bosque donde tala? debería poder hacer eso"*.

**Lo que había** (escaneado su guardado con `tools/arnes/troncos_flotantes.py`, que aplica la misma prueba que el mod:
tronco de pie, sin nada construido pegado y que **no llega al suelo por troncos**): **216 restos**, de los cuales
**0 en la arboleda del pueblo** (ésos ya los limpiaba `buscarRestoColgando`) y **96 en el monte**, donde tala, que no
limpiaba **nadie**. Los "de dentro" que salen en ese escaneo son en su mayoría **estructuras** (los postes del
cobertizo del almacén, los marcos de la mina) — y por eso la búsqueda de restos **solo** miraba la arboleda: fuera no se
puede distinguir un resto de un poste del pueblo.

**Regla:**
- **Alrededor del tocón** (`limpiarAlrededorDelTocon`): después de cada tala se barre una caja de `RADIO_LIMPIEZA` (12)
  de ancho y desde el nivel del pueblo − 2 hasta el nivel del pueblo + `ALTURA_MAX` + 6, y se rematan los troncos colgando que haya dentro. Es
  lo que limpia "justo donde tala".
- **En el monte, cerca de él** (`buscarRestoEnElMonte`): además del barrido de la arboleda, se buscan restos en un
  radio de 20 alrededor del **propio leñador**, y **solo fuera de la muralla** (y como mucho a `FENCE_RADIUS` + 40 del
  centro): según va andando por el monte los va rematando. Se deja fuera **todo** lo de dentro —la muralla es de
  troncos de pie, y los postes de las casetas— para no desmontar nada construido.

**Medido** (MEDIR_LENADOR, con dos troncos flotantes colgados a mano junto a un árbol de la arboleda): el leñador taló
y `remató 2 tronco(s) que quedaban colgando alrededor del tocón 437,63,616`; el escaneo del mundo después de la corrida
da **216 → 216 flotantes con 3 árboles talados** (con el radio de 8 de la primera prueba quedaba 1 nuevo por corrida,
o sea que el de 12 sí alcanza lo que deja la tala) y **ni una** de las columnas de dentro cambió: el poste del almacén
en `(515,64,667)` sigue (1 → 1) y los **66** marcos de la mina a y=57 siguen (66 → 66). Ver
`tools/arnes/medidas-lenador.txt`.

**Y SE CAZÓ DE PASO (pendiente)**: en la primera corrida el leñador **no taló nada** porque se quedó **pegado a la
muralla** (`527,63,672`, r = 62, justo encima del muro) intentando llegar al almacén (`no consigue llegar a
517,63,666`); con la madera en el inventario no hay faena. El problema es **el camino desde fuera de la muralla al
almacén** (familia de I103/I105) y queda apuntado para la vuelta siguiente. → **Resuelto en I112.**

### I111 · El minero no se queda en bucle con el inventario lleno de RECADOS

Lo reportó el jugador con dos capturas: *"¿por qué el minero aparece como trabajando dentro de su choza pero realmente
no hace nada? Bajé a su cantera pero no ha terminado de hacer un hoyo ni nada, se quedó como con madera... aparece el
minero sólo entrando y saliendo de su choza pero no va a trabajar"*.

**La causa (un livelock de verdad)**: `hayQueSubir()` daba por "inventario lleno" tener **dos huecos libres o menos** y
subía a entregar; pero el minero lleva **siempre** encima sus recados —pico, tablones, palos, carbón y leña: **seis o
siete huecos de los ocho**— y `entregar` era **todo o nada**: de esos no soltaba ni uno. Así que subía, no entregaba
nada, volvía, y volvía a estar "lleno": **entrando y saliendo de la caseta para siempre, sin cavar una celda** (y el
inventario lleno de madera, que es justo lo que se veía en la captura).

**Regla:**
- `hayQueSubir()`: el inventario lleno **solo cuenta si puede vaciarlo** (`hayParaEntregar()` = llevar **de sobra** de
  algo, aunque sea de los recados).
- `entregar()`: ya no es todo o nada; deja en el almacén **lo que lleva de sobra** de cada cosa según
  `cuantoSeQueda()` —pico **2**, tablones **16**, palos **8**, antorchas **16**, carbón **8**, leña **2**— y lo que no
  le quepa al almacén se queda en el inventario (no se tira).

**Medido** (MEDIR_MINERO, copia de su partida, ~14 min): el inventario pasa de **6-7 huecos de recados a `1x stick`**; el
minero **baja a la mina** y `faena: Picando` (`caracol paso 17` y `paso 18`, `pasos` de **16 → 19**), y sus viajes de
subida son para **entregar de verdad** (pedernal, carbón, antorchas y lo sacado: `2x` cada uno). El bucle de
"entrando y saliendo" desapareció. Ver `tools/arnes/medidas-minero.txt`, apartado 5.

### I112 · Para cruzar la muralla se va POR EL PORTÓN (y el atasco se mide contra el paso, no contra el destino)

Venía apuntado de I110: el leñador se quedaba **pegado a la muralla** en `527,63,672` intentando llegar al almacén
(`517,63,666`, a **11 bloques**) y, con la madera en el inventario, no talaba nada. La ronda anterior le puso el tirón
(I105/I103) y **no lo arregló**; medido, el log se llenaba de `no consigue llegar a BlockPos{x=517, y=63, z=666}`.

**La causa, medida con los bloques del guardado** (`build/ruta_atasco.py`, la misma regla de *casilla de pie* que usa
el juego, sobre su partida): **la ruta existe**, pero es un **rodeo de 68 pasos que empieza yendo al ESTE** —
`527,672 → 533,672 → 533,646 → portón 532,646 → 531,646 → 519,647 → 517,651 → … → 517,666`. La muralla es un anillo
de troncos de radio 62 con **cuatro portones cardinales y nada más** (`VillageGenerator.entrance`), así que el camino
al almacén desde fuera pasa por el portón este. Y ahí estaba el fallo de verdad: **el goal mide el atasco con la
distancia en LÍNEA RECTA al destino**, que durante el rodeo **crece** → a los 160 ticks (8 s) se rendía, apuntaba el
almacén como punto fallido (I33) y volvía a empezar: **22 rendiciones y 0 entregas** en una corrida.

**Regla:**
- `VillageManager.pasoParaCruzarElMuro` (y `esDeDentroDelMuro`): si el aldeano y el destino están en **lados distintos**
  del anillo (radio `FENCE_RADIUS` medido en X/Z), el punto al que se camina es **la casilla de paso del portón del lado
  al que se va** (la de dentro o la de fuera). Se elige el portón que **menos rodeo** pide —distancia al aldeano +
  distancia al destino— y se exige que esa casilla **se pueda pisar** (`esCeldaDePie`); si ninguno de los cuatro vale,
  devuelve `null` y todo queda **como estaba** (la regla nunca empeora). Va **primero** en `tironHacia` y en
  `tironConMemoria`, así que la usan **los tres goals que llevan cosas al almacén**: el leñador (fase ENTREGAR), el
  recolector (`VillagerPickupGoal`, destino ALMACÉN) y el minero. *(Ojo con la palabra: "pierna" en estos apuntes
  (I38) es un **tramo de un mismo viaje** —la ida y la vuelta, o la puerta y la mata—. Aquí no son tramos de un
  viaje, son **tres aldeanos con su propio goal**: por eso no se llama pierna.)* Mientras cruza se
  apunta el portón en los datos del aldeano **solo para no repetir el aviso** en el log (`DevilRpgPorton`).
- **El atasco se mide contra el paso, no contra el destino**: `VillagerLumberjackGoal` y `VillagerPickupGoal` guardan
  `puntoDePaso`; cuando cambia (portón → almacén, al cruzar) la cuenta de progreso se **reinicia**, así que el rodeo
  cuenta como avance y la llegada se sigue midiendo contra el destino (la faena no se adelanta).

**Medido** (MEDIR_LENADOR, copia de su partida, 280 s de juego; el arnés ahora planta al leñador **en el atasco mismo**
—`CENTRO.offset(57,0,26)` = `527,63,672`— con 16 troncos en el inventario):

| concepto | antes | ahora |
|---|---|---|
| `no consigue llegar` al almacén `517,63,666` | **22** | **0** |
| entregas del leñador en el almacén | 0 | **1** (16 troncos) |
| árboles talados en la corrida | 0 | **2** (7 y 6 troncos, con sus remates) |
| arboleda al final (t=5600) | — | 6 árboles, 6 plantones, **0 huecos** |

El log lo enseña paso a paso: `Llevando la madera va al otro lado del muro (517, 63, 666): cruza por el porton
531, 63, 646` → `destino=531,63,646` (va al portón) → a los 200 ticks `destino=517,63,666` (ya cruzó) → `Guardo 16 de
lo suyo` y `el lenador guardo 16 cosa(s) de su oficio en el almacen`. Los **6** atascos que quedan en la corrida son de
**otros** aldeanos y en otros sitios (parcelas y la mina), **ninguno** en el almacén. Ver
`tools/arnes/medidas-lenador.txt`, apartado 6.

> ⚠️ **PENDIENTE L1 (20-oct-2026):** esta entrada mide el cruce **de vuelta** al almacén, no la **salida a por madera**.
> El requisito abierto observa al leñador empujando la muralla al salir; hay que comprobar si usa el mismo
> `pasoParaCruzarElMuro`, si el destino externo o la ruta de salida lo evitan, y probar ida por el portón, recogida y
> vuelta. No se autoriza cruzar bloques sólidos ni debilitar la navegación. Requisito en `docs/CONTINUAR.md` (L1–L4);
> sigue **ABIERTO**.

### I113 · El APARCADO (I33) no puede dejar al minero sin pico ni a la mina sin cavar

Lo preguntó el jugador después de I112: *"¿ya corregiste el problema del minero?"*. La respuesta medida ese mismo día:
I111 había arreglado **un** livelock del minero, pero **quedaba otro**, y era el que se ve en juego.
Ojo: el arnés ya lo decía en la primera corrida (`goals=[]`, `pico=SIN PICO`, `pasos` parado) y lo tomé por un efecto
del arranque; **no lo era**.

**La causa (medida)**: el **sitio aparcado** de I33. El minero **no tiene otra faena a la que pasar** —su destino sale
del **plan de la mina** (una celda del caracol, que es una sola) o es el **almacén**, que es su **única fuente de pico y
de recados**—, así que un aparcado de **5 minutos** no lo deja "seguir con lo demás": lo deja **plantado en la caseta**
con la etiqueta `Trabajando` y `goals=[]`. Medido con el arnés volcando todo lo que mira su `canUse` (turno, comida,
aparcado con su hora y la lista completa de goals):

```
[Arnes] MINERO-ESTADO t=40  descansando=false hambre=false comida=1258
        apoyo=BlockPos{x=517, y=63, z=666} aparcado=true aparcadoHasta=129790 gameTime=127118 picoEnMano=false
[Arnes] MINERO t=2400 pos=501,63,616 pico=SIN PICO(0/0) inventario=[0:2xstick] goals=[]     <- 120 s sin nada que hacer
[Village] El minero: pico nuevo: minecraft:wooden_pickaxe                              <- al caducar el aparcado
[Village] El minero: caracol paso 17 en 499, 53, 620
[Village] e9329a25-... no consigue llegar a BlockPos{x=499, y=53, z=620}: lo deja por 5 min
[Arnes] MINA t=2400..7920 pasos=18/240                                                 <- y 220 s congelada
```

**Regla** (`VillagerMinerGoal.comprobarDestino` + `VillageManager.olvidarPuntoFallido`): si el sitio al que tiene que ir
el minero está aparcado, **se olvida el aparcado** y se reintenta tras `ESPERA_TRAS_APARCADO` (600 ticks = 30 s). No
vuelve al bucle de empujar la pared —entre intento e intento está la espera, que es justo lo que el aparcado evitaba—
pero tampoco se queda media faena muerto.

**Medido** (MEDIR_MINERO, misma partida y mismo montaje, antes y después):

| concepto | antes | ahora |
|---|---|---|
| pico en la mano | t=3200 (160 s) | **t=1620 (81 s)** |
| caracol paso 17 / 18 | solo el 17 | **17 y 18** (en 3 s) |
| `pasos` (progreso real en el mundo) | 17 → 18 | **16 → 19** |
| seguido con `goals=[]` (almacén aparcado) | 140 s | 30 s (la espera) |
| `pasos` congelado (celda aparcada) | 220 s | **0** |
| después de entregar los 24 objetos | se quedaba | **vuelve a bajar a picar** |

**Lo que NO queda arreglado, dicho claro**: si una celda del caracol es **de verdad** inalcanzable, el minero ahora
**reintenta cada ~30 s** en vez de esperar 5 minutos, así que el log **repite** `no consigue llegar a <celda>`: eso es a
propósito (así se ve que hay algo real que arreglar en el mundo), pero ese trozo de mina **sigue sin cavarse** hasta que
el mundo cambie. Ver `tools/arnes/medidas-minero.txt`, apartado 6.

**Y PARA PODER ARREGLARLO HAY QUE SABER POR QUÉ** (lo pidió el jugador: *"¿cómo que no puede alcanzar una celda? ¿en
qué casos no podría?"*). El log decía **qué** sitio fallaba pero no **por qué**, así que `marcarPuntoFallido` ahora apunta
también **desde dónde** se rindió el aldeano y **si el planificador le da ruta** (`createPath`) hasta ese sitio. Es la
distinción que hacía falta: con `ruta=NO` hay algo en el **mundo** que tapia el camino (una losa que falta, agua, un
marco en medio: eso se arregla construyendo) y con `ruta=SI` la ruta **existe** y el problema es otro (el aldeano no
consigue **caminarla**).

**Medido en la corrida siguiente**: **26 rendiciones, las 26 con `ruta=SI` y ninguna con `ruta=NO`**. Es decir: hoy
**no** hay ningún sitio del pueblo al que el juego no sepa ir; los aldeanos se quedan a medio camino. Casos concretos:

```
[Village] e9329a25-… no consigue llegar a BlockPos{x=499, y=53, z=619} desde 501, 55, 621 (ruta=SI)   x3  <- el minero
[Village] d9c02179-… no consigue llegar a BlockPos{x=423, y=63, z=671} desde 451, 63, 669 (ruta=SI)       <- y OTROS TRES
[Village] bbd17505-… desde 437, 63, 653 · 6fceef7a-… desde 469, 63, 677 · 40186f40-… desde 430, 63, 648    GUARDIAS
[Village] 3209085d-… no consigue llegar a BlockPos{x=555, y=76, z=692} desde 553, 68, 690 (ruta=SI)       <- el leñador
```

Dos cosas que salen de ahí y quedan apuntadas: (1) el minero se rinde **a 3 bloques** de la celda, siempre en el mismo
sitio (`501,55,621`), dentro de un túnel de **una celda de ancho** con marcos de madera y escalones de medio bloque —
la ruta existe pero es difícil de **andar**; (2) **cuatro guardias distintos** se rinden en el **mismo** punto
(`423,63,671`) viniendo de cuatro sitios distintos: ése es un sitio del pueblo que hay que mirar.

### I114 · A UN BLOQUE NO SE CAMINA: se camina a una CASILLA DE PIE

Lo pidió el jugador: *"¿cómo que no puede alcanzar una celda? ¿en qué casos no podría? ¿no sería mejor que con el
adoquín que ha juntado se haga un camino o escaleras?"* y luego *"sigue con el punto 1 y 2 y revisa por qué los guardias
y el leñador se paran"*.

**El mecanismo común, medido** (con el log de I113 mejorado: `canReach` + los bloques de alrededor): cuando el
**destino de un goal es un BLOQUE** —un tronco, la pieza de una celda del caracol, la mata de trigo— el planificador
devuelve una ruta de **1 nodo** (`ruta=1 nodos hasta <su propia casilla> alcanza=NO`) y el aldeano **no da un paso**:
se queda donde estaba hasta rendirse. Medido: el leñador con `destino=jungle_log` se rindió a **32 bloques** sin
moverse; el minero con `destino=cobblestone_slab` a **3 bloques** de su propia celda. Y al revés: con el destino en
**aire con suelo firme** (`destino=air`) el planificador **sí** da ruta. (Cuando el bloque está cerca y en línea recta
el fallo no se ve, porque el cerebro del aldeano empuja hacia el objetivo y llega; por eso esto llevaba tanto tiempo
sin cazarse.)

**Regla:**
- **El que camina va a una casilla de pie; el que trabaja apunta al bloque.** En el leñador, `celdaDePieParaAlcanzar`
  busca la casilla (aire a los pies y a la cabeza, suelo firme) desde la que el tronco queda a `REACH` o menos, y se
  camina a **ésa** (cacheada por destino: buscarla son 100 celdas). Y un resto que **no se alcanza desde ninguna
  casilla de pie** (un tronco a 13 bloques del suelo) **no se elige**, en vez de mandarlo a empujar el aire.
- En el minero, la celda del caracol es la del **bloque de la pieza**; la de estar de pie es la de **encima**
  (`celdaDePieDelCaracol`). Se camina a ésa y se pica la otra.
- El **punto de la ronda de los guardias** no basta con que "quepa de pie": la ronda es un círculo de radio
  `RADIO_RONDA` que **atraviesa los edificios**. Se medían guardias rindiéndose **dentro de un recinto amurallado**
  (`423,63,671`, con `29 nodos hasta 423,63,673 alcanza=NO`) y en una casilla que era **`cave_air`** (un hueco de cueva
  a la altura del pueblo, `509,63,650`). Ahora `puestoLibre` exige **llegar** (`createPath(...).canReach()`), prueba un
  abanico más ancho (hasta 6 bloques) y, si no hay nada, manda al guardia a la **casilla de la calle** (la plaza).

**Medido** (MEDIR_MINERO, misma partida, antes y después):

| concepto | antes | ahora |
|---|---|---|
| rendiciones en la corrida | 26 | **16** |
| rendiciones del **leñador** | 6 (troncos de selva/roble en el monte, a 30+ bloques) | **0** |
| `destino` del minero | `cobblestone_slab` (un bloque) | `air` (casilla de pie) |
| `pasos` de la mina | 19 congelado | **18 → 19** |
| talas del leñador | — | `talo 5 tronco(s)` |

**LO QUE QUEDA SIN ARREGLAR (medido, no supuesto):**
1. **Guardias: 5 rendiciones** en el mismo recinto (`423,63,671`). La prueba de "llegar" **depende de dónde esté el
   guardia** al elegir el punto: desde `442,63,658` da `alcanza=SI` (32 nodos) y desde `486,63,648` da `alcanza=NO`
   (42 nodos que acaban en `445,64,664`, subido a un tejado). Siguiente paso: probar el punto **desde una referencia
   fija** (la calle), no desde donde el guardia esté en ese momento.
2. **El minero se rinde 3 veces** en `501,55/56,621`, ya con destino de aire: **no hay ruta desde ahí**
   (`ruta=1 nodos ... alcanza=NO`). Está **encajado fuera del túnel** y no puede volver a entrar; le toca el mismo
   patrón del tirón (I105/I112): si la ruta directa **no alcanza**, ir a un sitio del que sí haya ruta (la caseta o la
   boca) y replanificar desde allí.
3. **Granjeros**: `596e09a8` se rinde en `484,63,658` **desde `484,63,659`** (¡a UN bloque!) con `destino=wheat` y
   `alcanza=SI` — es el mismo patrón (la mata es un bloque) y le toca el mismo arreglo.

> ✅ **CERRADO (comprobado el 9-oct-2026)**: los tres salieron: el punto de la ronda pasó a exigir **estar en la calle y tener ruta** (`puestoLibre`/`calleDeLaPlaza`, I115) y el minero encajado **vuelve a su caseta** (3 → **0** rendiciones, I115); el granjero se arregló con `caminarHaciaExacto` (I129: `no consigue entrar al parcela` 5 → **0**). Se deja la nota porque cuenta el camino, pero no es trabajo pendiente.

### I115 · El que se queda ENCAJADO sin ruta vuelve a un sitio del que SÍ haya ruta (y el punto de la ronda es de la aldea, no de cada guardia)

Segunda vuelta de I114, con la misma medida (MEDIR_MINERO, `arnes`, 24-25-sep-2026):

**Lo que se arregló y está medido:**

- **El minero encajado**: se rendía 3 veces desde `501,55,621` con `ruta=1 nodos ... alcanza=NO` — desde ahí **no hay
  ruta ninguna** (se había metido fuera del túnel). Ahora, cuando lleva `TICKS_PARA_VOLVER_A_LA_CASETA` (120) sin
  acercarse, **vuelve a la caseta** (de la que consta que se baja andando el caracol) y replanifica desde arriba:
  `El minero: yendo: Volviendo a la caseta (encajado)` → `pos=503,57,621 → 507,60,617 → 508,63,616` → y sigue picando.
  **Medido: 3 → 0 rendiciones del minero**, y la mina sigue avanzando (`pasos` 18 → 19 y de ahí no se queda).
- **La ronda no entra en un recinto**: el punto de la ronda se elige por geometría (un círculo de radio
  `RADIO_RONDA`) y caía **dentro de un recinto amurallado** (`423,63,671`). Ahora `puestoLibre` exige, además de caber
  de pie, **estar en LA CALLE** (un recorrido en anchura desde la plaza sobre casillas de pie: `calleDeLaPlaza`) y
  **llegar** (`createPath(...).canReach()`).
- **Un punto malo lo paga la ALDEA, no cada guardia**: medido, **seis guardias distintos** se rindieron en la misma
  casilla (tres de ellos en el **mismo segundo**, porque ya iban de camino). El aparcado de I33 es por aldeano, así que
  cada uno pagaba el fallo por su cuenta: ahora el primero que se rinde **avisa a los demás** (`PUNTOS_MALOS_DE_LA_RONDA`,
  5 min, por aldea).
- **No es atasco si hay ruta que llega**: en las rendiciones de guardias el log decía `alcanza=SI` **justo al
  rendirse** — se rendían **en mitad del rodeo** (rutas de 30-44 nodos que empiezan alejándose del puesto), que es la
  lección de I112 pero en el guardia. Ahora, a los `TICKS_PARA_PREGUNTAR_SI_HAY_RUTA` (60) ticks de "no me acerco" se
  pregunta **una vez** si hay ruta que alcanza (`VillageManager.hayRutaQueAlcanza`) y, si la hay, **se sigue andando**.

**Medido (misma partida, antes → ahora):**

| concepto | antes | ahora |
|---|---|---|
| rendiciones en la corrida | 26 | **10-13** |
| del **minero** | 3 | **0** |
| del **leñador** | 6 | **0** |
| de **guardias en `423,63,671`** | 6 | **6-7** (uno por guardia en la primera pasada; después, 5 min en paz) |

**LO QUE SIGUE SIN ARREGLARSE, y por qué** (esto es lo importante de esta vuelta): el recinto de `423,63,671` **pasa
todas mis pruebas** —cabe de pie, tiene cielo abierto, y mi recorrido en anchura **entra por la puerta** (una puerta
ABIERTA tiene forma de colisión vacía, así que cuenta como casilla de pie)—, pero el **planificador del juego** unas
veces le encuentra la puerta (`ruta=30 nodos hasta 423,63,671 alcanza=SI`) y otras no (`ruta=38 nodos hasta
430,63,666 alcanza=NO`), y las que fallan se quedan **en la pared de fuera**. O sea: el criterio del juego es
**inconsistente** para esa casilla y el mío no la distingue. Lo que queda por hacer es que la ronda **no elija puntos
dentro de ninguna construcción** usando el **plano** de la aldea (`blueprintState`, que ya existe), en vez de pruebas
locales: el plano sabe qué celdas son edificio y cuáles calle.

> ✅ **CERRADO (comprobado el 9-oct-2026)**: se hizo con **el plano**, como pedía la nota: `VillageGenerator` sabe qué celda es de un edificio y cuál es calle (**I116**, y **I117** lo usa para caminar a una casilla de pie), y el puesto que caía dentro del recinto amurallado se sacó al **patio** (`puestoDeEntrenamiento` → `424,63,675`, I119), con las rendiciones `Yendo a entrenar` a **CERO** al dar a cada guardia su propia casilla (I122). Se deja la nota porque cuenta el camino, pero no es trabajo pendiente.

### I116 · El PLANO dice quién está dentro de un edificio (y a un tronco no se le busca la casilla: se descarta el árbol)

Tercera vuelta de I114/I115, y **ésta sí está medida como arreglo**:

- **La ronda no elige casillas de dentro de un edificio**: `VillagerGuardGoal.dentroDeUnaConstruccion` pregunta al
  **plano** (`VillageManager.blueprintState`): si la casilla tiene **3 o más vecinas** —las 4 de al lado y la de
  encima— que el plano quiere ocupadas, es un **hueco de dentro** y no calle. Medido con `build/plano_celda.py` sobre
  su guardado: la casilla `423,63,671` tiene **cinco** vecinas del plano (un **cofre**, una **diana** y tres
  **adoquines**) — es el hueco de dentro de un edificio del pueblo, y por eso el planificador del juego unas veces le
  encontraba la puerta y otras no. Una casilla de calle pegada a una pared tiene **una** vecina del plano: de ahí el
  umbral 3.
- **Al árbol que no se alcanza no se le manda a nadie**: el filtro de I114 estaba en los **restos** y en el monte, pero
  los árboles los elige `buscarArbol`; medido (3 rendiciones con `destino=jungle_log` en la corrida del 25-sep) volvían
  a colarse. Ahora `buscarArbol` **descarta** cualquier tronco sin casilla de pie desde la que se alcance
  (`celdaDePieParaAlcanzar`), y guarda esa casilla para caminar a ella.

**Medido (MEDIR_MINERO, misma partida; las tres corridas del día):**

| concepto | antes (I113) | tras I114 | **tras I116** |
|---|---|---|---|
| rendiciones en la corrida | 26 | 18 | **3** |
| de guardias en `423,63,671` | 6-8 | 8 | **1** |
| del leñador (troncos de selva) | 6 | 3 | **0** |
| del minero | 3 | 0 | **0** |
| `pasos` de la mina | 19 congelado | 18 → 19 | 18 → 19 |

**Lo que queda** (de las 3): dos son de **otro** aldeano (`21e951c8`) en `560,64,587` y `552,63,585` —fuera del muro, a
80+ bloques del centro— con `ruta=1 nodos ... alcanza=NO` (no hay ruta desde donde está: es el caso "el destino está
fuera y no se llega", no el de esta invariante), y **una** de guardia en `423,63,671` (el día que ningún candidato del
abanico pasa las pruebas y se cae al puesto pedido). Apuntadas, no arregladas.

### I117 · Al que REPARA también se le camina a una casilla de pie (y el portón vale para CUALQUIER faena)

Cuarta vuelta, sobre el **obrero** (`21e951c8` = Filomena, recolector con `DevilRpgBuilder`), que salió en el resumen de
I116: se rendía en `560,64,587` y `552,63,585` **sin moverse** de `521,63,612` y `519,63,609` (46 bloques), con
`destino=air` y `ruta=1 nodos ... alcanza=NO`.

- **`VillagerRepairGoal`**: se camina a la **casilla de pie** desde la que el hueco entra en el alcance
  (`sitioDeCamino`, cacheada por hueco: son 7×7×6 celdas). El **alcance se sigue midiendo al hueco** (es donde hay que
  poner el bloque) y el **atasco contra la casilla** a la que se va. **Medido: 2 rendiciones → 1**, y la que queda ya no
  es a 46 bloques: es un **vallado a 3 bloques** de ella (`517,63,639`, `oak_fence`) donde no hay casilla de pie cerca.
- **El portón vale para CUALQUIER faena** (extiende I112): el leñador se rendía **8 veces** en los árboles de **selva de
  fuera** (`547,65,703`, `546,65,684`, `548,67,694`...) estando él **dentro** del muro (él a 61 del centro, el árbol a
  96): la casilla de pie existe y se alcanza, **pero solo desde fuera**. Ahora `pasoDeCamino` cruza por el portón
  también en la fase de TALAR. **Medido: 8 → 0.**
- **La prueba del plano, a TODOS los candidatos** (no solo al punto ideal): el abanico de ±6 bloques alrededor del
  punto también cae dentro del edificio y por ahí se colaba.
- **Si no hay ningún candidato válido, el guardia se queda donde está** (antes se caía al puesto pedido, que es el de
  dentro del edificio).

**Y UN HALLAZGO QUE CAMBIA LA LECTURA**: las **6 rendiciones de guardias en `423,63,671`** que quedan **no son de la
ronda**. Cuando se rinde la ronda el guardia deja OTRA línea (`me salto el puesto y sigo la ronda`) y en estas corridas
no aparece; además la mayoría de esas 6 tienen `alcanza=SI` (hay ruta) y vienen de sitios distintos. Son de **otro goal
del mismo aldeano** —lo más probable, el de recoger cosas (`VillagerPickupGoal`), persiguiendo un objeto que cayó
**dentro** del edificio—. El log de `marcarPuntoFallido` **no dice qué goal se rindió**: eso es lo primero de la vuelta
siguiente (una línea: la etiqueta del aldeano, que cada goal ya escribe con `ponerActividad`), y luego decidir si el de
recoger debe perseguir objetos de dentro de las casas.

### I118 · El log de "no llegué" dice QUÉ GOAL se rindió (y con eso se supo que era la DIANA, no la ronda)

Quinta vuelta, y lo primero fue **poder preguntarlo**: `marcarPuntoFallido` ahora escribe también la **etiqueta** del
aldeano (nombre, oficio y **actividad**, que cada goal pone con `ponerActividad`). Sin eso el aviso solo traía el uuid y
no había forma de saber **qué** goal se rendía — que es lo que dejaba la duda de I117.

**Medido en la corrida siguiente** (MEDIR_MINERO) — y la respuesta **no era la que yo suponía**:

```
6fceef7a  423, 63, 671   -> Ubaldo (Guardia arquero · nv 1) / Yendo a entrenar
68287e43  423, 63, 671   -> Eufemia (Guardia espadachín · nv 1) / Yendo a entrenar
40186f40  435, 63, 626   -> Bibiana (Guardia espadachín · nv 2) / Patrullando la arboleda
689673d9  450, 63, 684   -> Saturnino (Granjero) / Entrando a la huerta
8a02cad0  526, 63, 642   -> Vicenta (Ganadero) / Cuidando el ganado
```

**No era la ronda ni el de recoger: es `Yendo a entrenar`.** Los guardias van a **la diana**, y la diana del pueblo
(`VillageGenerator.puestoDeEntrenamiento` → `423,63,671`) está **dentro de un edificio amurallado**: en el **plano** esa
zona tiene un **`target`** (la diana) y un **cofre**, con las paredes de adoquín alrededor. El guardia camina hacia la
diana —que es un **bloque**— y se queda en la pared de fuera.

**Intento que NO valió (y se retiró)**: se le puso al entrenamiento el mismo arreglo de I114/I117 (caminar a una casilla
de pie junto a la diana, descartando las que el plano marca dentro de un edificio). **Medido: no lo arregla** — siguen
6-7 rendiciones y ahora además con la línea propia del entrenamiento (`no llego a la diana … me vuelvo a la ronda`). La
razón es que la prueba del plano con umbral **3 vecinas** reconoce un rincón apretado, pero **no** el interior de un
recinto grande y abierto por arriba: las casillas de dentro tienen solo una o dos vecinas del plano. Y encima la
búsqueda de la casilla (100 candidatas × 6 consultas al plano, que es un recorrido lineal) corría **en cada tick**:
se retiró y el árbol quedó como estaba (compila y pasa el lint).

**Lo que queda por hacer, ya con el diagnóstico cerrado**: el problema **no es el caminante, es DÓNDE está la diana**.
O se coloca el puesto de entrenamiento en la calle (`puestoDeEntrenamiento` / la barraca), o el entrenamiento se salta
cuando la diana está techada/encerrada. Y para la prueba del plano, si se quiere usar en recintos grandes, hay que
cambiar el criterio: en vez de "3 vecinas", "¿está la casilla **dentro de la huella** de un edificio?" (mirando el
plano en un radio de 2-3), que es lo que distingue una plaza de un patio.

### I119 · Las dianas de la barraca van al PATIO (y el entrenamiento se mide contra el paso, no contra la diana)

Lo pidió el jugador: *"¿por qué no pones el puesto de entrenamiento en un campo abierto justo al lado de las
barracas? así haces las barracas de un solo nivel junto con sus camas"*. Hecho **lo primero** (el campo); lo del
un-piso queda pendiente y apuntado abajo.

> ✅ **CERRADO (comprobado el 9-oct-2026)**: la barraca de un piso **se hizo** para aldeas nuevas (`BARRACA_PISO2 = 0`, I121) y **se migró la aldea del jugador** subiendo `CURRENT_LAYOUT` 72 → 73 (I123, medido con `MEDIR_NOCHE`: 19 aldeanos, 19 con cama, 0 compartidas). Se deja la nota porque cuenta el camino, pero no es trabajo pendiente.

**Lo que se ha movido:**
- `BARRACA_DIANA` y `BARRACA_DIANA_DOBLE` pasan del **interior** de la sala de armas (`422,671` y `426,666` en su
  aldea) al **patio del sur**: `424,674` (suelta) y `425/426,674` (la doble, apilada). El campo está **verificado
  libre** (`z 673..686` es tierra/ césped abierto, con el muro en la diagonal del oeste).
- `puestoDeEntrenamiento` pasa a ser **la casilla de pie delante de la diana** (`424,675`), en el campo.
- **Migración** `moverLasDianasAlPatioDeLaBarraca`: quita las dianas de dentro (**solo si ahí sigue habiendo un
  `TARGET`**: lo que ponga el jugador no se toca) y las pone en el patio (**solo si la celda está vacía**).
  **Idempotente** y **sin rehacer la barraca** (su testigo es el hogar, I15).
- **DÓNDE SE ENGANCHA IMPORTA**: puesta en el bloque de migraciones **no se ejecutaba** para su aldea (medido: 0 líneas
  y las dianas seguían dentro). Va **en la pasada que arregla la barraca ya construida en el sitio** —junto al barril y
  los faroles—, y ahí sí: `Barraca de 470,63,646: dianas al patio (3 fuera, patio puesto)` y el destino de los guardias
  cambia al patio (`424,63,675`).

**Medido, y lo que AÚN no está arreglado** (MEDIR_MINERO, varias corridas): los guardias **siguen rindiéndose 7 veces**
con `Yendo a entrenar`, ya **en el patio**. El log lo deja claro y descarta dos causas:

```
no consigue llegar a 424, 63, 675 desde 445, 63, 670 (ruta=23 nodos hasta 424, 63, 675 alcanza=SI;
    pies=air cabeza=air suelo=grass_block | destino=air encima=air) etiqueta="… / Yendo a entrenar"
```

El destino **es una casilla de pie del patio** y la ruta **sí alcanza** (`alcanza=SI`), pero el guardia **no avanza**.
Se le ha puesto el arreglo de I114 (caminar a la casilla, no al bloque) y el de I112/I115 (medir el atasco contra la
casilla a la que se va, no contra la diana) — y **sigue igual**, así que queda una causa por medir que no es ninguna de
esas dos: lo siguiente es registrar, en el momento de rendirse, **qué camino está siguiendo el cerebro** (su
`WALK_TARGET` y si la navegación tiene ruta viva), porque `createPath` dice que hay camino y el aldeano se queda quieto.

**Y ESO SE MIDIÓ, Y SON DOS CAUSAS DISTINTAS** (el aviso de `marcarPuntoFallido` lleva ya `cerebro=` y `nav=[…]`):

```
… no consigue llegar a 424,63,675 desde 513,63,657  (ruta=39 nodos hasta 476,63,661 alcanza=NO)
    etiqueta="Jacinto (Guardia espadachín · nv 1) / Yendo a entrenar"
    cerebro=517, 63, 666   nav=[10 nodos hasta 517, 63, 666 alcanza]      <- ¡va al ALMACÉN, no al patio!

… desde 458,63,665  cerebro=424, 63, 675  nav=[38 nodos hasta 424,63,675 alcanza]   <- lo correcto… y se rinde igual
… desde 459,63,649  cerebro=424, 63, 675  nav=[43 nodos hasta 427,63,675 NO alcanza] <- la ruta se queda 3 corta
```

1. **Alguien le pisa el destino al goal**: en el primer caso el cerebro del guardia apunta al **almacén**
   (`517,63,666`) mientras su goal cree que va a entrenar — el `WALK_TARGET` lo escribe el **cerebro del aldeano**
   (sus otras faenas, el paseo, la cama) y `caminarHacia` se lo pone cada tick, pero **no siempre gana**. Con el
   destino pisado, el goal no se acerca a la diana y se rinde a los 12 s.
2. **La ruta viva fluctúa**: cuando el cerebro sí apunta al puesto, la navegación unas veces trae una ruta que
   **alcanza** (38 nodos) y otras una que **se queda 3 bloques corta** (`43 nodos hasta 427,63,675 NO alcanza`). En la
   segunda, el aldeano empuja en línea recta y no avanza.

Las dos quedan medidas y **sin arreglar**; el arreglo que toca es el de siempre en este pueblo: si la ruta viva **no
alcanza**, ir primero a un sitio del que consta que se llega (la ronda/plaza) y replanificar — como hizo el minero
volviendo a su caseta (I115) — y, para el destino pisado, **reescribirlo también cuando el goal no está en su rama de
caminar** (o dejar de caminar y volver a la ronda en vez de quedarse midiendo contra una diana a la que ya no va).

**Y ARREGLADO, con la medida a favor**: en `entrenar`, a los `TICKS_PARA_COMPROBAR_SI_VA` (40) ticks de no acercarse se
comprueba **una vez** si de verdad va hacia el puesto —**ruta viva que alcance** y **cerebro apuntando al puesto**— y,
si no, **se vuelve a la ronda** (en vez de seguir 12 s empujando y aparcar la diana 5 min). **Medido: las rendiciones
`Yendo a entrenar` bajan de 7 a 2** (y el total de la corrida, de 13 a 9). Las 2 que quedan son del otro caso: ruta viva
que **sí** alcanza y el guardia, aun así, no avanza hasta el límite; queda apuntado.

### I122 · Las 2-3 rendiciones que quedan del entrenamiento: la ruta viva FLUCTÚA (intento medido y retirado)

Con el aviso ya detallado (`cerebro=` y `nav=[…]`) se volvieron a medir las que quedan (2-3 por corrida), y son **tres
sabores distintos**, todos con el destino en el patio y bien puesto:

```
… desde 498,63,656  cerebro=424, 63, 675  nav=[43 nodos hasta 461, 63, 664 NO alcanza]   <- la ruta viva se queda 40 corta
… desde 458,63,654  cerebro=460, 63, 654  nav=[sin ruta]                                 <- el cerebro apunta A OTRA PARTE
… desde 430,63,669  cerebro=424, 63, 675  nav=[16 nodos hasta 424, 63, 675 alcanza]      <- todo bien… y no avanza
```

O sea: **(1) la ruta viva fluctúa** —iba bien y el aviso la pilla corta—, **(2) el destino se pisa** de vez en cuando, y
**(3) hay bloqueo físico** (aldeanos, animales o el propio hueco) con la ruta buena delante.

**Intento que NO valió, y se retiró**: preguntar **en el momento de rendirse** si la ruta viva alcanza y el cerebro va
al puesto, y si sí **reiniciar el contador** (con tope de 3 reintentos) en vez de aparcar. **Medido: 2-3 → 3**, ninguna
mejora — y el propio log dice por qué: **cuando se rinde, la ruta casi nunca alcanza**, así que el reintento apenas se
dispara. El árbol quedó como estaba (compila y pasa el lint).

**Lo que queda apuntado para cuando se retome**: las tres causas piden cosas distintas — (1) y (2) son de **quién manda
en el `WALK_TARGET`** (el cerebro del aldeano escribe el suyo y `caminarHacia` no siempre gana: la solución sería
reafirmarlo y, si el goal no puede, volver a la ronda **sin** contar atasco mientras el destino no sea el suyo), y (3)
necesita que el puesto de entrenamiento **no esté en un paso estrecho**: se puede correr el puesto a una casilla del
patio con más aire (el campo es ancho: `z 673..686`) y volver a medir.

**Y (3) ERA ESO, pero por otra razón: LOS SEIS GUARDIAS IBAN A LA MISMA CASILLA.** El puesto de entrenamiento era
**una sola celda** para todos, así que se estorbaban entre ellos (y con los animales y los que cruzan el patio) con la
ruta buena delante — que es exactamente lo que decía el tercer sabor del log. Arreglado: `puestoDeEntrenamientoCacheado`
reúne **todas** las casillas de pie que alcanzan la diana, las ordena por cercanía y **cada guardia toma la suya por su
número** (`indice`), como el pueblo reparte ya los puestos de la arboleda y del corral (I4). **Medido: las rendiciones
`Yendo a entrenar` pasan de 2-7 a CERO** (y `no llego a la diana`, a cero también).

### I123 · La barraca de un piso EN SU PARTIDA: la palanca, y el testigo que estaba mal por el MATERIAL del escalón

Con el visto bueno del jugador se tiró de la palanca (`CURRENT_LAYOUT`, que además **exige el lint I9** al añadir
construcción). Lo que se hizo, y **lo que costó**:

- **`CURRENT_LAYOUT` 72 → 73**, con su entrada en la lista de versiones.
- **`vaciarLasArcasDeLaBarraca`**: antes de rehacerla, lo de **las dos arcas viejas** (a `nivel + BARRACA_PISO2_VIEJO`) se
  pasa al **almacén** con `VillageStorage.guardar`; rehacer una construcción **tira lo de dentro de sus cofres**.
- **Se despeja el volumen del piso viejo** (`nivel + 3 .. nivel + 8`, un bloque de más por lado) al construir: si no,
  quedan **flotando** el forjado, las paredes y el tejado viejos (I14).
- **Testigo nuevo** en `barracaConstruida`: el hogar del patio **más** la **ausencia del primer escalón**. No vale
  mirar el forjado: en el trazado de un piso **el tejado cae en la misma capa** (`nivel + 3`) que el forjado viejo.

**Y EL PRIMER INTENTO NO REHIZO NADA** (medido con el arnés y comprobando el mundo de la corrida): la barraca seguía
con las camas arriba (`y=67`) y la planta baja vacía. El motivo se cazó **leyendo su guardado**, sin gastar otra
corrida:

```
(428,63,670)  oak_stairs  facing=north half=bottom      <- la celda que miraba el testigo…
```

**Las escaleras de la barraca son de ROBLE, no de adoquín**, y el testigo preguntaba por `COBBLESTONE_STAIRS`: daba
"ya está" y no rehacía. Con **`instanceof StairBlock`** (cualquier escalera) sí. Es el fallo clásico de estas
invarianes: *un testigo no puede preguntar por un MATERIAL que no es el de la pieza*.

**MEDIDO, ya con el testigo bueno** (misma partida):

| comprobación | resultado |
|---|---|
| el log | `barraca de la milicia construida en 425,63,668` |
| **planta baja (`y=63`)** | **las 8 camas**, con el cofre al lado |
| `y=66` (tejado nuevo) | tablones cubriendo la huella, con su alero |
| `y=70` (donde estaba el piso viejo) | **completamente vacío** — nada flotando |
| censo de camas (`MEDIR_NOCHE`) | 19 aldeanos, **19 con cama**, 19 distintas, **0 compartidas, 0 sin cama**, 12 durmiendo |

**Detalle cosmético pendiente**: el aviso del log al construir sigue diciendo *"dos pisos: sala de armas abajo y 8
camas arriba"*; con el trazado de un piso esa frase ya no es cierta (es solo texto).

### I120 · La barraca de UN PISO con sus 8 camas: qué hay que tocar (estudio, aún sin hacer)

Lo pidió el jugador junto con lo del campo de entrenamiento: *"así haces las barracas de un solo nivel junto con sus
camas"*. Es la parte del encargo que **queda pendiente**, y esto es lo que hay y lo que costaría.

> ✅ **CERRADO (comprobado el 9-oct-2026)**: el estudio se ejecutó: con `BARRACA_PISO2 = 0` la barraca de un piso sale sola (I121) y la aldea ya construida se migró con `CURRENT_LAYOUT` 73 y las arcas vaciadas al almacén (I123). Se deja la nota porque cuenta el camino, pero no es trabajo pendiente.

**Lo que hay hoy** (`VillageGenerator.barraca`, 9×9 con `BARRACA_RADIO = 4`):
- planta baja: la **sala de armas** (dos maniquíes de paca, el **arca** doble, el **hogar** del patio que es el
  **testigo** de `barracaConstruida`, y las dianas —ya movidas al patio, I119—);
- **escalera** de `BARRACA_ESCALONES = BARRACA_PISO2 = 4` escalones de medio bloque pegada al muro este, con su hueco
  en el forjado (el 4.º escalón lo borraba su propio hueco: migración 59);
- **forjado** (suelo del piso de arriba) a `yPiso2 - 1`;
- **dormitorio** a `yPiso2 = nivel + 4`: **8 camas** en dos filas de 4 contra las paredes largas, las **dos arcas**
  contra el muro oeste y **2 faroles colgados** del tejado;
- **tejado** a `yTejado` (con alero de un bloque) y dos faroles más en la puerta.

**Lo que pide el jugador**: las camas **abajo** y la barraca **de un solo nivel** (sin escalera ni forjado). En la
práctica:**`BARRACA_PISO2 = 0`** (o `1`, para que quepa un farol colgado del techo), las 8 camas en dos filas contra
las paredes largas de la planta baja, las arcas abajo, el tejado a `nivel + 3`, y los faroles colgando de ese tejado
(`BARRACA_FAROL_DY = 2`) en vez de a `nivel + 6`.

**La trampa, que es lo que hay que decidir antes de tocar** (y por eso esto es un estudio y no un parche): las
barracas que **ya existen** se reconocen por un **testigo** (el hogar). Cambiar el testigo hace que el mod **la vuelva
a levantar entera**, y los propios comentarios del mod avisan de lo que eso significa: *"rehacerla tiraría las camas y
lo de dentro de las arcas"* — y en la aldea del jugador esas arcas y esas 8 camas **ya están en uso** por los guardias.

Las dos salidas, y lo que cuesta cada una:

| salida | qué hace | riesgo |
|---|---|---|
| **(a) rehacer** (cambiar el testigo) | la pasada siguiente levanta la barraca de un piso | **pierde el contenido de las arcas** salvo que se vacíen antes; hay precedente para eso: `traspasarElArca` (mueve cofre a cofre sin tirar nada) y el almacén está al lado |
| **(b) migrar celda a celda** | bajar las 8 camas, quitar escalera y forjado, bajar el tejado y los faroles, sin rehacer la casa | conserva todo, pero es el trabajo más fino: cada celda a mano, con su idempotencia, y hay que **no dejar bloques flotando** (I14) al bajar el tejado |

**Lo que hay que medir cuando se haga** (con el arnés, sobre copia de su partida): que la barraca siga teniendo
**8 camas** y **ninguna flotando**, que los guardias **duerman** (la prueba de `MEDIR_NOCHE`, con el censo de camas:
*"aldeanos con cama, compartidas, sin cama, durmiendo"*), que no quede **forjado ni escalera** sueltos y que no haya
bloques huérfanos del piso viejo.

**Recomendación**: empezar por **(a) con las arcas vaciadas al almacén** (es la que respeta la forma en que este
proyecto ya cambia sus edificios: testigo + reconstrucción) y medir con `MEDIR_NOCHE`; si el censo de camas sale mal,
caer a (b).

### I121 · La barraca de un piso, HECHA para aldeas nuevas (`BARRACA_PISO2 = 0`)

El trazado de la barraca está **parametrizado** por `BARRACA_PISO2`, así que el un-piso salió con **tres cambios
pequeños** (comprobado: compila y pasa el lint):

1. **`BARRACA_PISO2 = 4 → 0`**: con eso salen solos las **8 camas y las dos arcas en la planta baja**, **sin escalera**
   (los escalones son `BARRACA_ESCALONES = BARRACA_PISO2`), **sin forjado**, y el **tejado a `nivel + 3`** con los
   faroles colgando de él (`BARRACA_FAROL_DY = BARRACA_PISO2 + 2 = 2`). La sala de armas (maniquíes y hogar) se queda
   donde estaba, en la planta baja.
2. **La fila de camas del sur vuelve a ser simétrica** (`-3, -1, 1, 3`): la cama del rincón sureste se había corrido al
   oeste **sólo** para no caer en la columna de la **escalera**; sin escalera, su sitio natural es el rincón… y ahí está
   el **maniquí sureste** (`+2,+2`), así que la cama va a `+3` (al lado, sin pisarlo). Sin este cambio, con un solo
   nivel la cama y el maniquí caían en la misma celda.
3. **El forjado sólo se coloca si hay piso arriba**: con `BARRACA_PISO2 = 0` el forjado caía en `nivel - 1`, que es el
   **suelo de piedra** de la sala de armas, y lo habría cambiado por tablones.

**Y PARA LA ALDEA QUE YA EXISTE** —que es la del jugador, con sus guardias durmiendo arriba— **lo dice el propio lint**
al compilar: *"Si el mundo ya construido tiene que rehacerse, sube `CURRENT_LAYOUT`"*. Ésa es la vía del proyecto, y
**no se ha hecho todavía** a propósito, porque es una migración grande sobre su partida y hay que decidirla con él:

- al subir `CURRENT_LAYOUT` la barraca **se vuelve a levantar** (con los dos pisos viejos encima hay que **limpiar el
  volumen de arriba**, o quedarían forjado y tejado **flotando**: I14) y hay que **vaciar antes las dos arcas** al
  almacén (con `traspasarElArca`, que no tira nada);
- y hay que **medirlo** con `MEDIR_NOCHE` (8 camas, ninguna compartida, nadie sin cama y todos durmiendo) más un
  escaneo de bloques huérfanos.

Así que el encargo queda: **el campo de entrenamiento y su migración, hechos y medidos** (7 → 2 rendiciones); **la
barraca de un piso, hecha para aldeas nuevas y probada a compilar/lint**; y **pendiente** (a) subir `CURRENT_LAYOUT`
con las arcas vaciadas y (b) cerrar las 2 rendiciones que quedan del entrenamiento.

> ✅ **CERRADO (comprobado el 9-oct-2026)**: (a) se subió `CURRENT_LAYOUT` **72 → 73** con las arcas vaciadas y el testigo bueno (I123, medido: 8 camas abajo, nada flotando arriba, 19/19 con cama) y (b) las rendiciones del entrenamiento bajaron a **CERO** al dar a cada guardia **su propia casilla** (I122) y al reafirmar el destino (I125). Se deja la nota porque cuenta el camino, pero no es trabajo pendiente.

### I124 · El aviso de "no llegué" dice también QUÉ GOALS van corriendo (25-sep-2026)

Lo pidió un jugador que vio a Leocadia *"caminando erráticamente, como balanceándose… como si hubiese dos tareas en
su cerebro en conflicto"*, y antes le costó ir al entrenamiento *"como si quisiese atravesar la barraca"*. Es el
mecanismo de **I119** (el `WALK_TARGET` lo escribe el **cerebro** y `caminarHacia` no siempre gana), así que lo
primero es **poder ver quién le manda**: el aviso de `marcarPuntoFallido` lista ahora **los goals que están
corriendo** (con la marca del que corre).

La regla que sale de ahí: **si en el aviso salen dos goals a la vez, el conflicto está en el selectores**; si sale
**uno solo**, el que le mueve es el **cerebro** (sus paseos y su "andar hacia donde mira"). Lo que en la primera
pasada quedó "por medir" es I125.

### I125 · No es atasco si el CEREBRO va a otra parte (y el conflicto, medido con los `goals=[...]`) (25-sep-2026)

Confirmado con los `goals=[...]` que salen ya en el aviso: los aldeanos que se rinden llevan **dos goals corriendo a
la vez** (`VillagerCollectGoal VillagerGateGoal`, `VillagerFarmGoal VillagerGateGoal`…) y **`VillagerGateGoal` es el
único que corre SIN NINGÚN FLAG** (`EnumSet.noneOf(Goal.Flag.class)`), así que el selector no puede serializarlo y va
**en paralelo** con la faena. Es literalmente lo que describió el jugador.

Lo que se hizo: `VillageManager.elCerebroVaA(villager, destino)` pregunta si el `WALK_TARGET` del cerebro es el del
goal, y `VillagerGuardGoal` —si no lo es— **reafirma el destino y no cuenta atasco** (con tope de **3
reafirmaciones** por destino, para que un mundo que de verdad no deja acabe rindiéndose y volviendo a la ronda).
**Medido**: no queda **ninguna** rendición de guardias; las que quedaban eran de una recolectora y un granjero, las
dos con el par de goals de arriba. Y quedaba apuntado lo que cierra I126: **que el goal de los portones no pelee**.

### I126 · LA MINA SELLADA: qué la tapaba (medido celda a celda) y las cuatro cosas que la abren (26-sep-2026)

Lo pidió el jugador: *"el minero no está bajando y está sellada la entrada"*. Aquí está **medido**, con el
instrumento nuevo (`tools/arnes/columna_mina.py`, que lee el guardado y no levanta servidor) y con el arnés.

**El síntoma, medido**: `[Arnes] MINA … pasos=16/240` **congelado 18.200 ticks** (una corrida entera) en su partida,
con el minero plantado en la superficie (`pos=499,63,621`, la faena a 8-9 bloques por debajo) alternando
`Bajando a la mina` / `Volviendo a la caseta (encajado)`. La **boca** estaba **abierta** (`507,63,613=air`,
`507,64,613=air`): el corte estaba **más abajo, en el propio caracol**.

**Lo que la tapaba, celda a celda** (las 17 piezas de los pasos 0 a 16 puestas y, aun así, **NO HAY RUTA** de pie
desde el suelo hasta la casilla de pie del paso 16 — el recorrido en anchura no pasaba de la superficie):

| dónde | qué había | quién lo puso |
|---|---|---|
| `507,62,614` … `507,62,620` (**7 celdas**) | **césped** en la capa que se pisa, encima del pozo | el **nivelado de la aldea** (`nivelar`): rellena con césped hasta `nivel - 1` y esa capa es justo la que el caracol cruza al salir a la superficie. `esCeldaDeLaMina` **excluye la superficie a propósito** ("la caseta es del pueblo"), así que el pozo se sellaba por arriba. La firma que lo delata: en los pasos 3-7 el relleno quedó en la **tercera** celda del hueco y las de debajo seguían siendo aire — que es exactamente lo que hace el bucle de `nivelar` (`sellarSuelo`, que tapa hacia abajo, habría rellenado también las de debajo) |
| `500,55,621` y `500,56,621` | **dos troncos** (`oak_log`) | el **marco de madera del paso 16**: sus postes van en las "paredes" (los dos lados del radio), pero el paso 16 es una **esquina del anillo** y una de esas paredes es **otra celda del caracol** (el paso 15), así que el marco **tapona el escalón de al lado**. Y no es un caso raro: **14 de los 15 marcos del caracol** caen en una esquina (los pasos 16, 32, 48… alternan la suroeste y la noreste) |

**Las cuatro cosas que lo abren** (las tres primeras, para que no vuelva a pasar; la cuarta, para las aldeas que ya
están así — la del jugador):

1. **`ponerElMarco` descarta los lados que caen en un paso** de la mina (`VillageGenerator.esCeldaDePasoDeLaMina`) en
   vez de renunciar al marco entero: queda el poste que sí tiene pared (el de fuera) y su viga. Renunciar al marco
   entero dejaba la mina **sin ningún soporte** (14 de 15 caen en esquina). Los marcos de las **galerías** no
   necesitan guarda: medido, **0 de sus postes** caen en un paso (van perpendiculares al avance).
2. **`nivelar` no rellena el pozo**: `actual.isAir() && (esCeldaDeLaMina(...) || estaSobreElPozo(center, celda))`.
   Sin la segunda condición, el relleno —que va **hasta `baseY - 1`**— le vuelve a poner césped encima.
3. **`sellarSuelo` tampoco**: la mina **sale a la superficie**, así que su columna tiene la capa del suelo hueca **a
   propósito** y este tapagujeros la rellenaba entera. Va en pareja con (2): arreglar solo `nivelar` no basta —
   `sellarSuelo` correría después y sellaría igual—, y eso se ve en el orden del código (una llama a la otra).
4. **`despejarElPozoDeLaMina`** (reparador idempotente, en el latido junto a `asegurarLaMinaDelPueblo`): devuelve el
   paso a **lo que el minero YA había cavado** —solo los pasos con su pieza puesta y, de la galería, solo las celdas
   ya abiertas— quitando de sus **tres celdas de hueco** (`above(1..3)`, las mismas que cava `picarLaCeldaDelCaracol`)
   el **terreno del pueblo** y los **postes del marco** que cayeron dentro. No excava nada nuevo y no toca nada que
   no sea del paso de la mina (la caseta queda como está).

**Y una quinta, que salió al medir y NO era el sello** (queda dicho con lo que se midió y lo que no):
`celdaDePieDelCaracol` devolvía **siempre `celda.above()`**, pero la huella de la **losa** (los pasos pares) está a
`y + 0,5`, así que el aldeano que se para encima tiene los pies **dentro de la propia celda de la losa**; el
`above()` sólo vale para el **adoquín** (los impares). Corregido, el destino del goal pasa de `499,55,621` a
`499,54,621` (medido en el log)… **y el minero seguía sin bajar** (la corrida con ese arreglo y el reparador de dos
celdas dio `pasos=16` otra vez y la sonda parada en el paso 5): o sea que **no** era la causa del sello. Se queda
porque es la celda de pie **de verdad** (y medido: no estorba), pero el arreglo que **abre** la mina es el de las
**tres** celdas del punto 4.

**MEDIDO, el antes y el después** (la misma partida, la misma copia, el mismo modo `MEDIR_MINERO`):

| | antes | después |
|---|---|---|
| ruta de pie al pozo (modelo de `ruta_atasco.py`) | **NO HAY RUTA** (14.326 casillas, no pasaba de la superficie) | **HAY RUTA: 26 pasos** |
| el reparador en el latido | — | `abierto el pozo de la mina (6 celda(s) que el pueblo habia vuelto a tapar y 2 poste(s) del marco dentro del paso)` |
| volcado `POZO` (los pasos 0..16) | `1:cobblestone/grass_block/air`, `15:cobblestone/oak_log/oak_log`… | **todos `air/air`** |
| sonda del planificador (`createPath` exacto) | paraba en el **paso 5** (`507,60,618=NO`) | **pasos 0…32 todos `SI`** |
| `[Arnes] MINA … pasos=N/240` | **16 congelado 18.200 ticks** | **16 → 32** (y subiendo), con el minero en `505,47,613` (**16 bloques bajo el suelo**) y la etiqueta `Abre galeria` |

**Lo que queda apuntado** (no medido): el planificador del juego **no usa la misma celda de pie para la losa que
para el adoquín** —en la sonda, el fin de la ruta de un paso de losa cae **una celda más arriba** que la de pie
física—, y eso es lo que hacía que la tercera celda del hueco (el techo) fuese **crítica**: por eso el reparador
tiene que despejar las **tres**, no dos.

**Y la mina, después de abrirse, se topa con otro sitio** (medido, y es lo que queda pendiente): con `pasos` ya en
32, el minero se queda **clavado 110.000 ticks** en la **galería del paso 32**, alternando **121 veces la celda 1 y
120 la 2** de esa galería sin que `progresoDeLaGaleria` avance, con **una** rotura de pico y **0** líneas de
`sella agua/lava` y de `la mina se PARA` (que es lo que el código dice que hace al topar con un mar: `cerrarLaMina`).
El mapa del sitio (`build/slice_mina.py 505 509 609 614 44 50 world`) lo enseña: la galería sale hacia el norte
desde `507,46,613` y ahí hay un **acuífero**. Queda por medir el mecanismo fino (si el agua vuelve a entrar entre la
comprobación y el picado, y por qué `sellosSeguidos` no llega a `SELLOS_MAXIMOS`), y de paso que el minero se queda
**sin pico** con el inventario lleno de adoquín y con la ruta a su taller **2 corta**
(`rutaFaena=[a1=38n alcance=NO fin=501,63,613 dFin=2.00]`).

> ✅ **CERRADO (comprobado el 9-oct-2026)**: el acuífero de la galería se midió y se cerró en **I127**: eran tres fallos encadenados (el agua pasaba por la guarda de «es del pueblo», la galería picaba dos veces la misma celda y el contador de 13 sellos) y ahora la mina **sella y se para** (`sella agua/lava` **4**, `TOPE=SI`) y el minero sale a `515,63,662`. Se deja la nota porque cuenta el camino, pero no es trabajo pendiente.

#### Los PORTONES: medido, y el arreglo RETIRADO (misma sesión)

El goal de las compuertas de valla es el único que corre **sin banderas**, así que va **en paralelo** con la faena
(medido con los `goals=[…]` de I124/I125), y al abrir una compuerta **borra el destino del cerebro**
(`navigation.stop()` + `WALK_TARGET` + `PATH`). Se instrumentó esa apertura (`[Gate] … alcanzaba=SI/NO`) y en una
corrida larga (**127.680 ticks**) resultó que **499 de 868 aperturas (57 %)** tenían la **ruta viva alcanzando ya**
el destino: ahí no había camino que rehacer y sí se le quitaba el destino a un aldeano que iba bien.

**Se probó el arreglo** (no borrar el destino cuando la ruta viva ya alcanza) **y NO arregla nada medible**: las
rendiciones del pueblo salen a **1,25 por 1.000 ticks** con el arreglo y a **1,37** sin él (el antes de esta sesión:
25 en 18.200 ticks). O sea: **el borrado no era la causa de que se rindieran** —lo que les hace rendirse es el
destino y la ruta de I119/I122/I125— y el par de goals corriendo a la vez, que es **real y está medido**, no basta
para perder el rumbo. **Regla del proyecto: lo que no arregla, se retira y se dice** → el arreglo se ha quitado y se
queda la **línea `[Gate]`**, que es la que lo midió (y que sigue sirviendo para ver, en cualquier corrida, en cuántas
aperturas se le está borrando el destino a alguien que ya iba llegando).

### I127 · EL ACUÍFERO DE LA GALERÍA: el agua se daba por "picada" y la mina no cerraba nunca (26-sep-2026)

Lo siguiente que salió al abrir el pozo (I126): con el minero ya bajando, se quedó **clavado en el paso 32** —
`pasos=32` durante **110.000 ticks**, **282 líneas** de `El minero: galeria` repartidas entre **la celda 1 (121
veces) y la 2 (120)** de la misma galería, **0** líneas de `sella agua/lava`, **0** de `la mina se PARA`, el pico
rompiéndose de tanto "picar" (1 vez `se le ha roto el pico`) y el inventario lleno de adoquín. El mapa del sitio
(`build/slice_mina.py 505 509 609 614 44 50 world`) enseñó el acuífero: la galería del paso 32 sale hacia el norte
desde `507,46,613` y ahí hay **agua** (`W` en `505..507,611..612` a `y=45..46`).

**Eran TRES fallos encadenados**, y los tres medidos:

1. **EL AGUA SALÍA POR LA GUARDA DE "ES DEL PUEBLO"**. En `picarYRecoger` la comprobación de "no se toca"
   (`!VillageGenerator.elMineroPuedePicar(estado)`) iba **antes** de la del agua, y `elMineroPuedePicar` dice que
   **no** al agua (no es aire, ni terreno natural, ni una pieza de la mina). Resultado: una celda inundada devolvía
   `true` —"hecho"— **sin picar y sin sellar**. Arreglado: **el agua y la lava van primero**.
2. **LA GALERÍA PICABA LA MISMA CELDA DOS VECES**. Su bucle del hueco de paso empezaba en `dy = 0`, o sea que
   picaba **la celda de la galería** con `cuentaElSello = false`, y la llamada de abajo (la que sí cuenta) se
   encontraba **adoquín** —el sello que acababa de poner—, lo picaba en el acto y **devolvía el agua al túnel**.
   Medido con el arreglo del punto 1 puesto: 2 sellos y `1:water 2:cobblestone`, o sea el sello durando un tick.
   Arreglado: ese bucle solo abre **la celda de la cabeza** (el caracol ya lo hacía bien, `dy` desde 1).
3. **"13 SELLOS SEGUIDOS" NO LLEGA NUNCA CON UN ACUÍFERO**. El contador se **reinicia** en cuanto el minero pica
   una celda de roca virgen (`1, 2, 3, 1, 2, 3…` medido, 50 sellos y la galería siempre en `0/24`). Lo que de
   verdad distingue la **bolsa** del **mar** es **si el agua VUELVE a la misma celda**: un manantial aislado, al
   picarlo, se queda seco; un acuífero conectado lo vuelve a llenar. Arreglado con `selloDelMar`: **si la misma
   celda pide un segundo sello, es un mar** y la mina se cierra ahí mismo (con el tope de siempre, 12, como
   respaldo). Es lo que pidió el jugador: *"que selle las bolsas de agua o lava; si es un mar, que pare"*.
4. **Y EL TOPE HAY QUE MARCARLO DONDE EL PUEBLO LO LEE**: `cerrarLaMina` marcaba con **piedra labrada** la celda
   que se estaba picando, y `laMinaLlegoAlTope` mira **`celdaDelCaracol(paso)`**. Si el que se topaba con el mar era
   una **galería**, la mina se quedaba **sin tope** y el minero volvía a por la misma celda. Arreglado: `cerrarLaMina`
   marca **también** la celda del caracol de ese paso.

**Y dos arreglos que salieron de la lista de consecuencias** (preguntar quién más lee lo que toco):

- **`despejarElPozoDeLaMina` (I126) no puede tratar el adoquín como "terreno del pueblo"**: desde que el minero
  sella el agua **con adoquín**, el reparador le **volvía a abrir los sellos** en la pasada siguiente del latido. El
  nivelado y el tapagujeros rellenan con césped y tierra (y piedra), nunca con adoquín: fuera de la lista.
- **Sin pico no se cava, y el goal tiene que soltar la faena**: el `canUse` ya preguntaba por el pico al empezar la
  vuelta, pero **mientras el goal corre no se vuelve a preguntar**, así que con el pico roto el minero seguía
  "picando" (gastando tiempo y mano) en el sitio. Ahora `canContinueToUse` lo suelta y `canUse` lo manda al almacén
  a por otro.

**MEDIDO, antes y después** (misma partida, misma copia, modo `MEDIR_MINERO`):

| | antes | después |
|---|---|---|
| líneas `El minero: galeria` en el bucle | **282** (121 + 120 sobre las celdas 1 y 2) | **6** |
| `sella agua/lava` | **0** | **4** (y para) |
| `la mina se PARA … piedra labrada de tope` / `TOPE=` | **0** / `TOPE=NO` | **1** / **`TOPE=SI`** |
| volcado `GALERIA` del paso 32 | `1:water 2:water …` y `hechas=0/24` para siempre | `1:stone_bricks 2:water …` y la mina **cerrada** |
| el minero después | en bucle dentro de la mina, sin pico | **fuera**, en `515,63,662`, `Cargando material` |

### I128 · EL RECOLECTOR: dos trampas que le costaban 64 rendiciones (26-sep-2026)

El recolector (`VillagerCollectGoal`) era el que más se rendía de la aldea: **64 de las 159** rendiciones de una
corrida larga, y **62** de ellas con solo dos patrones, los dos medidos:

1. **COSAS ENCIMA DE UN TEJADO.** 20 rendiciones con destino `424/426/427, 67, 670`: `67` es **`nivel del pueblo + 4`** y el
   techo de la barraca está en **`y=66`** (medido con `build/slice_mina.py 421 429 667 673 65 68 "New World (2)"`:
   tablones en 66 y **aire en 67**), o sea que el objeto está **encima del tejado** y ahí no se sube. El filtro de
   altura era `item.getY() > nivel del pueblo + ALTURA_MAXIMA` con **4**, que justo lo dejaba pasar. Bajado a **3** (la calle
   es `nivel del pueblo`; con 4 se colaba el tejado).
2. **COSAS FUERA DEL MURO.** 35 rendiciones con destinos como `553,63,595` o `542,63,583` (a ~97 del centro, con
   la muralla en 62) y `ruta=1 nodos … alcanza=NO`. Medido con `tools/arnes/ruta_atasco.py 521 612 553 595 63`:
   **NO HAY RUTA** desde dentro hasta ese objeto, y el planificador del juego dice lo mismo (una ruta de **1 nodo**
   que no alcanza) porque **una puerta de valla cerrada no es navegable**. El recolector no usaba el paso por el
   portón que sí usan los demás goals (I112). Arreglado: cuando el objeto (o el almacén, si se quedó fuera) está al
   otro lado de la muralla, **primero se va al portón** (`VillageManager.pasoParaCruzarElMuro`) y al ponerse a su
   lado el goal de los portones se lo abre.

**MEDIDO**: **Filomena (la recolectora) pasa de 64 rendiciones a CERO** en la corrida con los dos arreglos, y las
rendiciones totales del pueblo bajan a **0,64 por 1.000 ticks** (el antes de esta sesión: 1,37).

### I129 · EL CAMINANTE DA POR LLEGADO LO QUE ESTÁ A UN BLOQUE (y el granjero se rendía en la puerta)

Lo pidió el jugador de la forma más clara: *"no puedes reparar al granjero… quiero que funcione YA toda la mecánica,
sin excusas; si algo del juego vanilla falla, reescríbelo con una versión propia que sí funcione"*.

**El fallo, medido** (26-sep-2026): el granjero que va a entrar en su parcela se quedaba **pegado a la compuerta** y se
rendía. Los avisos lo decían todo: **6 avisos `Entrando a la huerta`, TODOS a distancia 1** de la celda que
perseguían, y **5** líneas `El granjero no consigue entrar al parcela 1 por 484,63,658: … probara otra compuerta` (o
sea: aparcaba la entrada, probaba otra, y hasta las cuatro).

**La causa**: `VillageManager.caminarHacia` pone el destino en el cerebro con `WalkTarget(..., 1)` — **tolerancia de un
bloque**— y con esa tolerancia el planificador del juego da por **LLEGADO** un sitio que esté a **un paso**. Si el
aldeano ya está pegado a la celda (el caso exacto: el granjero junto a la compuerta y la celda de dentro a un paso),
la ruta que devuelve es de **un solo punto** —su propia celda—, así que **no da ni un paso**, su distancia no mejora
y el vigilante de "no me acerco" acaba aparcando la entrada. Eso explica también por qué **dos arreglos anteriores
fallaron** (están medidos y retirados en `medidas-mina-sellada.txt` §11): perdonar el contador de atasco no cambia que
el aldeano **no se mueva**, y mandarlo "un paso más adentro" tampoco, porque la tolerancia de 1 se aplica igual a ese
nuevo destino.

**El arreglo**: `VillageManager.caminarHaciaExacto(villager, celda, velocidad)`, un caminar con **tolerancia 0**
(`WalkTarget(..., 0)`) que **además le pide la ruta a la navegación a mano** (`getNavigation().moveTo(...)`), porque
el cerebro del aldeano puede volver a escribir su propio destino en el mismo tick (I119/I125) y con la ruta ya pedida
el caminante **no se queda quieto**. Se usa en los dos tramos del granjero que exigen **pisar** una celda: **entrar**
por la compuerta y **salir** del parcela.

**MEDIDO, antes y después** (misma partida, misma copia, modo `MEDIR_MINERO`):

| | antes | después |
|---|---|---|
| `no consigue entrar al parcela …` | **5** | **0** |
| avisos de `Entrando a la huerta` | **6** | **0** |
| el granjero | se rendía en la puerta | **`Cosechando`** (medido en el volcado `[Gate]`) y entregas a la despensa de **73, 71, 45 y 14** |

**Lo que deja apuntado** (mismo patrón, siguiente): **`Filomena (Recolector)`** con **19** rendiciones en
`Volviendo a la plaza` — se la manda a la plaza con `caminarHacia` y **no se mueve** porque ya está a un bloque. El
mismo `caminarHaciaExacto` vale para ese tramo y para los demás goals que mandan a una celda concreta.

### I130 · LA RECOLECTORA SE QUEDABA ENCERRADA EN EL PARCELA (una puerta de valla cerrada no es navegable)

Al arreglar al granjero (I129) salió la que quedaba arriba: **`Filomena (Recolector)`, 19 rendiciones** con la
etiqueta `Volviendo a la plaza`, y el aviso decía exactamente qué pasaba:

```
no consigue llegar a 470,63,646 (la plaza) desde 450,62,680 (dentro de un parcela) (ruta=1 nodos hasta 450,63,680
    alcanza=NO; pies=farmland cabeza=wheat suelo=dirt | destino=stone_bricks encima=bell)
    etiqueta="Filomena (Recolector) / Volviendo a la plaza" cerebro=470,63,646 nav=[sin ruta]
```

**La causa**: entra a los parcelas a por lo que se cae —eso es su faena, y el jugador quiere que lo recoja— y luego
**no puede salir**, porque una **puerta de valla cerrada no es navegable** para el juego: el planificador le devuelve
una ruta de **un solo nodo que no alcanza** y se rinde con la plaza a 39 bloques. No es la tolerancia de I129: es que
**el mundo le cierra el paso** y **nadie le abre la compuerta** (el juego no deja que un aldeano abra una puerta de
valla: la abre el pueblo).

**El arreglo**: `VillageManager.abrirLaCompuertaDeAlLado(level, celda)` —la que tenía el granjero, ahora compartida— y
en la recolectora: si está **dentro de un parcela**, se le busca la **celda de dentro de la compuerta más cercana** (la
salida), se le manda ahí con `caminarHaciaExacto` y, en cuanto la tiene al lado, **se le abre** la compuerta; si esa
no vale (aparcada, I33), prueba otra. Es el mismo camino que hace el granjero para **entrar**.

**MEDIDO, antes y después** (misma partida, misma copia, modo `MEDIR_MINERO`):

| | antes | después |
|---|---|---|
| rendiciones del pueblo | **27** | **9** |
| `Filomena (Recolector) / Volviendo a la plaza` | **19** | **0** |
| la recolectora | se rendía dentro del parcela | **sale por la compuerta** (`abro el porton 484,63,659 · destino=470,63,646 rutaViva=24 nodos alcanzaba=SI`) y **entrega** (`El recolector guardo 9 cosa(s) en el almacen`) |

**Y con esto quedan 9** en una corrida: `Vicenta (Ganadero) / Cuidando el ganado` **3**, `Tomasa (Leñador) / Llevando
la madera` **2**, guardias **3** y `Valeriano (Granjero) / Guardando lo suyo` **1**. El siguiente por mirar es el
**ganadero**, con el mismo instrumento (el aviso ya trae `cerebro=`, `nav=` y `goals=[…]`).

### I131 · EL GANADERO PERSEGUÍA UNA CELDA QUE NO SE PISA (regla de I114, aplicada al ganado)

Con el granjero y la recolectora arreglados (I129/I130), las que quedaban eran del **ganadero**: 3 avisos con
`Cuidando el ganado` y el destino **a 4-6 bloques**, con **`ruta=1 nodos … alcanza=NO`**:

```
no consigue llegar a 525,63,651 desde 525,63,656 (ruta=1 nodos hasta 525,63,656 alcanza=NO;
    pies=air cabeza=air suelo=grass_block | destino=air encima=air)
    etiqueta="Vicenta (Ganadero) / Cuidando el ganado" cerebro=- nav=[sin ruta] goals=[VillagerAnimalFarmGoal]
```

**La causa**: el goal camina a la **celda cruda de la faena** —`presa.blockPosition()`, `pareja.blockPosition()`,
`suelto.blockPosition()`, el punto del rebaño— y esa celda **no siempre se pisa** (el animal está sobre una valla, en
la paja, en el abrevadero…). El planificador no puede meterlo en una celda que no es casilla de pie y devuelve una
ruta de **un solo punto**: el aldeano empuja, no se acerca, y aparca la faena. Es la lección de **I114** ("a un bloque
no se camina: se camina a una casilla de pie") **otra vez**, esta vez en el ganado.

**El arreglo**: `casillaDePieCercaDe(level, faena)` —si la celda de la faena ya se pisa, ella misma; si no, la casilla
de pie **más cercana** de su alrededor (radio 2)— usado **solo para caminar** (`destinoDelTramo`), porque el
`target` del goal lo usa `recoger()` para saber **qué objeto** coger y no se puede tocar.

**MEDIDO, antes y después** (misma partida, misma copia, modo `MEDIR_MINERO`):

| | antes | después |
|---|---|---|
| rendiciones del pueblo | **9** | **5** |
| `Cuidando el ganado` (ganadero) | **3** | **0** |
| `Llevando la madera` (leñador) | **2** | **0** |

**Y quedan 5, todas de una en una** (una corrida): `Eufemia (Guardia) / Yendo a entrenar`, `Onofre (Guardia) /
Patrullando la arboleda`, `Saturnino (Granjero) / Abono la huerta`, `Tomasa (Leñador) / Yendo al arbol` y
`Valeriano (Granjero) / Recogiendo lo que se cayo`. El repaso de la sesión, con la misma partida y el mismo modo:
**27 → 9 (granjero + recolectora) → 5 (ganadero)**.
### I135 · EL TOTAL DE RENDICIONES ES RUIDO: SE MIDE POR 1.000 TICKS, EN VENTANA FIJA Y CON MEDIA DE VARIAS CORRIDAS

**El problema.** Comparaba corridas por su **total** de `no consigue llegar` y salían 5, 9, 10, 12, 18… Eso **no es una
medida**, por dos razones independientes:

1. **Las corridas duran distinto.** Una de 4.000 ticks con 5 rendiciones va **peor** que una de 12.000 con 9: la
   cuenta buena es **por 1.000 ticks**, no el total. (El reloj sale de la propia línea del arnés, `[Arnes] … t=<ticks>`,
   que es la única marca fiable del log: ver la trampa de la rotación en `tools/arnes/LEEME.md`.)
2. **La muestra es pequeña (~10 avisos por corrida).** Con esos números una corrida sola **no distingue una mejora del
   azar**: hace falta la **media de varias corridas** y el **rango**, no un número suelto.

**La resolución**: `tools/arnes/rendiciones.py`, que mide **rendiciones por 1.000 ticks dentro de una ventana fija**
(`--desde`/`--hasta`, por defecto 2.000-12.000) y, con varias corridas, da **media, rango y desviación típica**.

**MEDIDO con las corridas de esta sesión** (misma partida, misma copia, mismos modos; cada una es una corrida):

| corrida (estado del código) | ventana | rendiciones | por 1.000 ticks |
|---|---|---|---|
| tras I129 (granjero) | 2.000-10.280 | 23 | **2,78** |
| tras I130 (recolectora) | 2.000-10.080 | 8 | **0,99** |
| tras I131 (ganadero) | 2.000-9.120 | 3 | **0,42** |
| tras la casilla de pie del granjero | 2.000-9.280 | 8 | **1,10** |
| tras el desatasco del aldeano metido | 2.000-4.120 | 2 | **0,94** |
| tras el pico/pepitas | 2.000-11.160 | 4 | **0,44** |
| tras I132 (la mina atraviesa el agua) | 2.000-10.800 | 24 | **2,73** |
| con la sonda del pico | 2.000-9.720 | 7 | **0,91** |

**TANDA de 8 corridas: media 1,29 · rango 0,42-2,78 · desviación típica 0,94.**

**SEGUNDA TANDA (27-sep-2026, tras I136/I137/I138, misma ventana `t=2.000-12.000` y medidas de los logs que ya había
—sin gastar corridas nuevas—)**: `medida-galeria-final.log` **0,50** (5 rendiciones) y `medida-balsa-final.log`
**0,60** (6) → **media 0,55 · rango 0,50-0,60 · desviación 0,07**.
<ul>
  <li>la tasa **baja a menos de la mitad** (1,29 → 0,55) y, sobre todo, es **mucho más estable** (desviación 0,94 →
      0,07): ya no hay corridas «malas» de 2,7;</li>
  <li>y **no queda ni un solo atasco repetido**: las 11 rendiciones de las dos corridas son **todas de 1**, y **5 son
      guardias en su ronda** (`Patrullando el corral` / `Patrullando la arboleda`, la clase de I115). Los atascos
      gordos —`Yendo a la taberna` 16, `Volviendo a la plaza` 19, `Cuidando el ganado` 3, `no consigue entrar al
      parcela` 5— están **a cero**.</li>
</ul>
(Con 2 corridas esto es **orientación**, no un valor exacto: para afirmarlo hacen falta 3-4. Lo que sí dice el
desglose es que **ya no hay un sitio concreto** donde se rinda el pueblo.)

**La consecuencia, dicha sin adornos**: la tasa **varía casi 7×** entre corridas comparables, así que **una corrida
sola no prueba nada** salvo que el cambio sea grande; con 8 corridas, el intervalo de confianza al 95 % es de unas
±0,7 rendiciones por 1.000 ticks. Por eso **la prueba de un arreglo no es el total**, sino el **criterio concreto**
que baja a cero (`no consigue entrar al parcela` 5 → 0, `Volviendo a la plaza` 19 → 0, `Cuidando el ganado` 3 → 0,
`TOPE` sí → no, `pico de hierro` forjado) y, cuando se quiera hablar del total, **la media de 3-4 corridas**.

**Y la herramienta se pagó sola en el primer uso**: la corrida de I132 era la más alta de la sesión (2,73) y **no era
la mina**: era **`16x Filomena (Recolector) / Yendo a la taberna`** — dos tercios del total de esa corrida, en un
atasco **nuevo**. Y nuevo **por mi propio arreglo**: al dejar de quedarse encerrada en los parcelas (I130), la
recolectora **llega a la taberna**, y ahí se rinde. Es decir: el "ruido" escondía un **efecto colateral real**, que la
cuenta normalizada y el desglose por etiquetas han sacado a la luz. **Siguiente pendiente, ya con nombre y número.**

> ✅ **CERRADO (comprobado el 9-oct-2026)**: el atasco que salió con nombre —`Filomena (Recolector) / Yendo a la taberna`— bajó a **0 avisos** en la tanda de **I139** (tabla de la corrida `medida-s7-final.log`: `Yendo a la taberna` 1-2 → **0**) al caminar a una **casilla de pie** en vez de a la celda cruda del objeto (I114/I131) y al pasar a los viajes por tiros. Se deja la nota porque cuenta el camino, pero no es trabajo pendiente.

Lo que sigue es la nota original de la pregunta abierta:
atravesando el agua) es **la más alta de la sesión (2,73)** — hay que **mirar sus etiquetas** (`--etiquetas`) para ver
si el minero, ahora que trabaja mucho más rato, está arrastrando a más aldeanos a rendirse, o si fue una corrida mala.
### I134 · EL QUE MATA, LOOTEA (y así el hierro de los raids llega al herrero)

Lo pidió el jugador: *"vamos por la 2, además así se siente más real el guardia, que es como un jugador que sube de
experiencia y lootea"*.

**El problema medido** (I133 y medidas 20-22): el zombi de raid **ya soltaba pepitas** y el recolector **ya las
llevaba al almacén**, pero **no se acumulaban**: caían alrededor del zombi y las que el recolector no alcanzaba
**desaparecían a los 5 minutos** (6000 ticks), así que el almacén se quedaba en `1` pepita y el herrero nunca llegaba
a las **27** que pide un pico de hierro (forjaba picos de **madera**).

**El arreglo** (`AggressiveZombieEntity.dropCustomDeathLoot`): **si quien lo mata es un aldeano del pueblo —la
guardia—, las pepitas van a SU INVENTARIO en el acto**, como cuando un jugador recoge lo que mata. Si no le caben, se
caen al suelo (nunca se borra nada del pueblo). Ya no hay desaparición por tiempo y el aldeano las baja al almacén en
su siguiente viaje.

**MEDIDO** (modo `MEDIR_PEPITAS` con un zombi de raid cada 400 ticks y la muerte atribuida al aldeano más cercano):

```
[Arnes] PEPITAS t=8300 200 ticks después: en el suelo=0 en el ALMACEN=0 picos=2
[Village] El herrero de herramientas: Forjo un pico de madera
[Village] El herrero de herramientas: Forjo un pico de hierro     <-- LA CADENA CIERRA
```

El pico de **hierro** se forja con las pepitas de los raids que la guardia lootea: **eslabones 1, 2 y 3 completos**.
(Los `en el ALMACEN=0` de los últimos ciclos son porque el herrero **ya se las ha gastado**.)
### I133 · EL PICO: LO FORJA EL HERRERO, Y EL HIERRO SON **PEPITAS** DE LOS ZOMBIS DE RAID

Lo pidió el jugador: *"si el pico lo debe construir el herrero"* y *"los guardias, cuando maten zombis que vengan de
algún raid del mundo, conseguirán hierro; y que los zombis de raid suelten **pepitas** de hierro, no lingotes"*.

**Lo que ya estaba bien (medido)**: el zombi de raid **ya suelta pepitas**
(`AggressiveZombieEntity.dropCustomDeathLoot`: 1-2 `IRON_NUGGET`), y el minero **detecta la rotura del pico y va a
por otro** (`El minero: se le ha roto el pico (59 usos): va a por otro al almacen`). El eslabón roto era el
**herrero**: `recetaDePico` pedía **3 `IRON_INGOT`** y el almacén tenía **0 lingotes** (y el recolector **no recogía
las pepitas**: no estaban en su lista blanca), así que **no había pico nunca**.

**Los dos cambios**:
1. **`VillagerCollectGoal.esDelPueblo`**: se añade **`Items.IRON_NUGGET`** — el recolector recoge las pepitas del
   suelo (antes se quedaban tiradas y el herrero no las veía nunca).
2. **`VillagerSmithGoal.recetaDePico`**: si **no hay 3 lingotes** pero hay **27 pepitas** (vanilla: 9 pepitas = 1
   lingote), forja el **pico de hierro con pepitas**. El pico se sigue pidiendo **de mejor a peor**
   (diamante → hierro → piedra → madera) y con el **objetivo de 2 picos** ya existente (`OBJETIVO_PICOS`).

**MEDIDO** (modo `MEDIR_MINERO`, con el pico forzado a romperse cada 2.000 ticks): el minero rompe el pico **5
veces** y el herrero **forja picos** (`El herrero de herramientas: Forjo un pico de madera` ×3), que el minero se
lleva (por eso el almacén marca `0 pico(s)`: el que los necesita es él).

**Y lo que FALTA medir**: las **pepitas** salen solo de los **zombis de raid**, y en `MEDIR_MINERO` (que **barre los
monstruos**) **no muere ninguno**: hubo `0` pepitas. Hace falta un modo del arnés que **plante un
`AggressiveZombieEntity`** y lo mate atribuido a la guardia (como `MEDIR_MILICIA`) para medir la cadena entera:
pepitas → alguien las levanta → almacén → el herrero las gasta en un pico.
### I132 · LA MINA **ATRAVIESA** EL AGUA (aísla, seca y sigue bajando) — cambia I127

El jugador corrigió el criterio que yo tenía: *"¿quién te dijo que debe cerrarse una mina cuando hay agua? Lo que debe
hacer es **seguir minando para abajo** y **construir paredes que aíslen la mina del agua**, **sacar lo que está
adentro** y **construir escaleras para llegar al fondo**"*. La instrucción vieja (*"si es un mar, que pare"*, que era
la que yo había implementado en I127 con `SELLOS_MAXIMOS` y `cerrarLaMina`) queda **sustituida por ésta**.

**Lo que se cambió** (dos cosas, y solo del minero):

1. **`picarYRecoger`, rama de fluido**: antes **sellaba la propia celda del túnel** con adoquín —y eso la dejaba
   **intransitable** (la mina acababa cerrándose)—. Ahora: **(a)** `aislarDelAgua` sella con adoquín **todo el fluido
   de la cáscara 3×3×3** alrededor de la celda (es el muro que la aísla, y sella también el agua de DELANTE, así que
   el túnel avanza por celdas ya secas); **(b)** la celda queda **de AIRE** (seca, transitable); **(c)** devuelve
   `true`, o sea **el túnel SIGUE**.
2. **La guarda de `prepararElPicado`**: `elMineroPuedePicar(agua)` dice que **no** y el goal **ni lo intentaba**
   (se plantaba 5 s con "la mina está tapada"). Ahora una celda **con fluido no cuenta como tapada**: es faena suya.

**MEDIDO** (misma partida y modo; antes: la mina se cerraba con `TOPE=SI` en el paso 32):

| | antes (I127) | ahora (I132) |
|---|---|---|
| el agua | se sellaba la celda del túnel → **intransitable** → `la mina se PARA … piedra labrada de tope`, `TOPE=SI` | `El minero: aisla el agua de 507,46,612 y el tunel sigue` |
| el túnel | `hechas=0/24` clavado en la celda 1 (agua) | **`1:air 2:air 3:air` y `hechas=3/24`**: atraviesa el acuífero |
| la mina | **se cerraba** | **`TOPE=NO`**: sigue bajando |

**Lo que queda de este encargo del jugador** (apuntado en `PENDIENTE.md`): **(a)** que **el herrero forje picos** (hoy
el almacén tiene `0 pico(s)` y `0 lingote(s)`: la rotura del pico se detecta bien, pero no hay de dónde sacarlo) y
**(b)** que **los guardias obtengan hierro de los zombis de los raids** para que ese hierro llegue al herrero.
### I136 · LA BOCA DE LA GALERÍA SON **TRES** CELDAS (y el muro no se cruza por debajo del suelo) (27-sep-2026)

**El atasco medido** (corrida larga del 26-sep, `build/medida-mina-fondo.log`): la galería del paso 32 se quedaba en
`hechas=3/24` **3.600 ticks**, con el `destino` en `507,46,610`, `nav=[sin ruta]`, el destino **borrado del cerebro**
(`destino=SIN DESTINO`) y `Volviendo a la caseta (encajado)` en bucle. El minero había abierto las celdas **1, 2 y 3
desde el propio anillo** (están a 1, 2 y 3 bloques de la celda del caracol: dentro de su alcance de **3,5**) y la celda
**4** está a **4,0**: fuera de alcance, así que **tenía que entrar** en la galería… y no podía.

**La causa, leída en el código de vanilla** (no supuesta; las fuentes están en la caché de NeoForge,
`WalkNodeEvaluator`/`PathFinder`):

1. El aldeano baja el caracol **de pie ENCIMA de la losa** del paso par: pies a `y+0,5`. Su **nodo** de ruta es
   `y+1` (lo fija `getStart()` con `floor(y+0.5)`) y su **caja** ocupa `y+0,5 … y+2,45`.
2. La galería va **a la misma Y que la celda del caracol**, así que con **dos** celdas de hueco (`y`, `y+1`) la celda
   `y+2` es **roca**. `getPathTypeWithinMobBB` mete en el tipo del nodo **todas** las celdas de la caja y una sola
   **BLOCKED** (malus −1) tumba el nodo entero: el vecino de `y+1` sale **BLOCKED**.
3. `findAcceptedNode` solo prueba el vecino **a la misma Y**, y el que sabe bajar medio bloque
   (`tryFindFirstGroundNodeBelow`) **solo se llama si el tipo es OPEN** → **no hay entrada**. Y la salida tampoco:
   `tryJumpOn` (el que sube medio bloque) exige que la celda **encima** de la de la galería sea pisable, que es justo
   la tercera.

**El arreglo**: `picarLaCeldaDeLaGaleria` abre **tres** celdas de hueco (`celda.above()` y `celda.above(2)`), las
mismas que el caracol; y `esCeldaDePasoDeLaMina` cuenta la tercera (`+2`) para que el **marco** del caracol no ponga un
poste dentro.

**MEDIDO** (misma partida, `MEDIR_MINERO`; el arnés **ya no cava a mano** la galería del paso 16: se quitó ese atajo
porque con el arreglo la cava el minero). Corrida buena: `build/medida-galeria-final.log`, 41.600 ticks:

| | antes (26-sep) | después (27-sep) |
|---|---|---|
| el minero **dentro** de la galería | nunca | `pos=499,54,634` (celda 12 de 24, t=1.000) |
| la galería del **paso 16** | la cavaba **el arnés a mano** | **la cava él: 2/24 → 24/24** |
| `hechas` de la galería del **paso 32** | **3/24 congelado 3.600 ticks** | **3 → 4 → … → 24/24** |
| `pasos` (el caracol) | **32 congelado** (la mina no bajaba más) | **32 durante la galería y luego 34 → … → 44**: la cara pasa de `y=46` a **`y=40`** |
| `TOPE=SI` / `se PARA` | — | **0** (la mina no se cierra) |
| `SONDA DE LA GALERÍA` (nueva) | no existía | `1:507,46,612=1n/SI` · `2=2n/SI` · `3=3n/SI` desde **dentro** de la boca |

**La trampa del instrumento nuevo** (y por qué hay que leerla con cuidado): `GroundPathNavigation.createPath` **imanta
el destino** —si la celda pedida es **aire**, baja hasta el primer bloque no-aire y devuelve la de encima; si es
**sólida**, sube hasta el primer aire y apunta **a la superficie**—. Por eso una sonda de una celda que aún es roca da
`SI fin=<la superficie>`: ahí `SI` **no** quiere decir nada. La lectura solo vale cuando `fin` es **la celda pedida**.

**Y el agua, que es la mitad del encargo del jugador** (*"construir paredes que aíslen la mina del agua"*): las tres
celdas de hueco abren el **techo** de la galería justo donde está el acuífero, y con el sello de antes (solo al **secar**
una celda de agua) el túnel se inundaba al subir el minero al taller: `hechas` **6 → 0** y **223 muestras (~8.900
ticks)** en cero. Se añadió el censo de agua del arnés (`AGUA`) y **dijo de dónde entraba**: las celdas mojadas eran
**las del propio túnel** (`507,46,605 … 507,46,611`) y **la de DELANTE** (la galería que aún es acuífero), con la pared
oeste ya sellada. La corrección: `aislarDelAgua` se llama **al abrir CUALQUIER celda** (no solo al secar una de agua) y
sella las 26 vecinas con fluido, y la exclusión se estrecha a
{@code VillageGenerator#esCeldaDePasoDelCaracol} — **solo el caracol** (un adoquín en un paso impar se leería como su
**pieza** y el paso se daría por hecho sin suelo: la lección de I127) y la **capa del suelo** (el agua del pueblo no se
tapia)—. Las celdas de **galería** sí se sellan: su contador cuenta **aire**, así que el adoquín no engaña a nadie y es
el **muro** que corta el acuífero. MEDIDO: la galería pasó de `hechas=13/24` a **21/24** con el agua **fuera** del túnel
(el censo se queda en `31 celdas con fluido`, todas en `x=505` y por debajo del suelo de la galería).

**Y el último bloqueo de esta cadena, que también salió medido**: con la galería en **21/24** el minero se quedó **243
muestras** en `Bajando a la mina` / `Volviendo a la caseta (encajado)`, con el destino del cerebro en **`470,63,583`** —
¡**fuera del pueblo**, por el **portón norte**!—. La causa: `pasoParaCruzarElMuro` decide con `esDeDentroDelMuro`, que
mira **solo X/Z**, y el final de la galería del paso 32 (que sale **hacia fuera** del anillo del caracol, 24 celdas)
cae a **65 bloques del centro**, o sea fuera del muro de radio 62… **a 17 bloques bajo el suelo**. El muro es una valla
**de la superficie**: por debajo de la capa del suelo no hay nada que cruzar (y el aldeano que está bajo tierra sale por
su propio sitio, el caracol, que está **dentro** del pueblo). Arreglado con esa guarda en `pasoParaCruzarElMuro`
(`villager.getBlockY() < nivel del pueblo-1 || destino.getY() < nivel del pueblo-1 → null`), y **medido**: la ruta del minero a la celda 21 de
la galería pasa a ser `22 nodos … alcanza=SI` (antes se iba al portón), la galería **se termina (24/24)** y el caracol
**sigue bajando** (pasos 34 → 44).

### I137 · LA CADENA DEL HIERRO DE LOS RAIDS, MEDIDA ESLABÓN A ESLABÓN (27-sep-2026)

Lo pidió el jugador: *"los guardias, al matar zombis que vengan de un raid del mundo, conseguirán hierro"*, y ese
hierro tiene que llegar al **herrero** para los picos. **La cadena entera está medida** (corrida
`build/medida-pepitas8.log`; datos crudos en `tools/arnes/medidas-pepitas.txt`):

> zombi de raid → **el guardia lo mata** → **lo lootea** (2 pepitas a su inventario) → **lo deja en el almacén** → **el
> herrero forja el pico de HIERRO** → y el minero se lo lleva.

| eslabón | medida |
|---|---|
| (1) el **guardia** mata y **lootea** | `el que mato (Dorotea (Guardia espadachín · nv 1) … (GUARDIA)) lleva 2 pepitas (llevaba 0 antes)` |
| (2) llegan al **ALMACÉN** | `en el ALMACEN=2` → **20** de máximo, con **13 depósitos** de guardias (`deja en el almacen el hierro que ha loteado: 2 pepita(s)`) |
| (3) el herrero los **GASTA** | `[Village] El herrero de herramientas: Forjo un pico de hierro` y `picos (por material: … hierro 1)` |
| (4) el pico va al **MINERO** | el almacén acaba con `picos=0` (se lo llevó el minero: es de quien es) |

**Y ANTES DE NADA, TRES TRAMPAS DEL INSTRUMENTO** que daban las tres el mismo falso «no funciona» (las tres se
pagaron en corridas):

1. **`EN EL SUELO: 0` en las cuatro corridas del 26-sep**: el mod **no tira** las pepitas al suelo cuando las mata un
   aldeano del pueblo —se las da **al que mata**, `AggressiveZombieEntity.dropCustomDeathLoot`: *"el que mata,
   lootea"*—. Lo que hay que leer es **el inventario del asesino**.
2. **La barredora del arnés** (`ticks % 20`, `discard()` de los monstruos dentro de 140 bloques) **descartaba el zombi
   plantado** ~40 ticks después; y `discard()` **no es morir**: ni muerte, ni botín, ni pepitas. El modo
   `MEDIR_PEPITAS` queda **fuera de la barredora**, como `MEDIR_MILICIA`.
3. **El radio del escaneo (140)**: el que llevaba el botín se iba **al muelle** y salía de la cuenta (`en zurrones=1 […]
   Yendo al muelle]` y dos muestras después `0`, **con la pepita todavía en su inventario**) → **300**.

**Y el eslabón que FALTABA en el mod**: el guardia **no tenía ningún paso que dejara lo que looteaba**. Medido: el que
mataba llevaba sus pepitas en el inventario **de t=300 a t=2.700** —con etiquetas `Yendo al almacen` y `Volviendo al
almacen` de por medio— mientras el almacén seguía a **0**; lo único que llegaba era cuando el que mataba era un
**herrero de armas** (cuyo goal sí tiene su «deja lo tuyo», `VillageSmithGoal`). Arreglo:
`VillagerGuardGoal.dejarElHierroEnElAlmacen` + el guardia **va** al almacén cuando lleva hierro (después del combate y
de la marcha —pelear manda— y antes de la ronda). Se deja **solo el hierro** (pepitas y lingotes): su arma, su escudo
y sus flechas no se tocan. **MEDIDO después**: 13 depósitos, el almacén de **0 a 20** pepitas, y con 27 el herrero
**forjó el pico de hierro**.

### I138 · LA BALSA ES DEL HERRERO DE HERRAMIENTAS (el minero solo pica) (27-sep-2026)

Lo pidió el jugador (la «opción C» del traspaso): *"pasar la balsa (colar adoquín → pedernal) y el acarreo al herrero de
herramientas para que el minero solo pique"*.

**El bucle medido que había que quitar**: la colada vivía en `VillagerMinerGoal.trabajarEnElTaller` y guardaba el
pedernal con `guardarEnInventario` —**al inventario del minero**— mientras el umbral que miraba era el del **almacén**
(`VillageStorage.cuenta(…, FLINT)`): nunca se alcanzaba, así que encadenaba coladas. Medido en
`build/medida-galeria-final.log`: **33 coladas** seguidas (46 en otra corrida) con el almacén **clavado en 6 pedernal**,
y las últimas celdas de la galería a **5-8 minutos cada una** (celdas 21-24 abiertas a las 19:26, 19:33, 19:38 y 19:46).

**El traspaso**: la receta **«Colando»** (4 adoquines → 1 pedernal) vive ahora en `VillagerSmithGoal` y solo para el de
**herramientas** —es él quien necesita el pedernal: las flechas las hace el de armas—, con objetivo
`OBJETIVO_PEDERNAL = 16`. `Receta` gana el componente `enLaBalsa` y `puestoDeLaReceta(level)` manda al herrero a la
**balsa** de la caseta del minero en vez de a su mesa (si no hay balsa, la receta se descarta). Y como el ciclo del
herrero es **RECOGER → TRABAJAR → ENTREGAR**, el pedernal queda **en el almacén en cada faena**: eso es lo que hace que
el objetivo se cumpla y que el bucle **no exista por diseño**. En el minero se quita la rama de la balsa (con el porqué
medido en el sitio): el adoquín que saca lo **entrega** al almacén, de donde lo coge el herrero.

**MEDIDO** (misma partida, misma copia; datos crudos en `tools/arnes/medidas-balsa.txt`):

| | antes (`medida-galeria-final`) | después (`medida-balsa-final`) |
|---|---|---|
| coladas del **MINERO** | **33** (46 en otra corrida) | **0** |
| coladas del **HERRERO** | 0 | **10** (y para: el objetivo se alcanza) |
| pedernal del **ALMACÉN** | **6, clavado** (el objetivo no se alcanzaba nunca) | **6 → 16** (el objetivo, y ahí se queda) |
| la galería del paso 32 a **24/24** | **t≈37.800** | **t≈17.200** (menos de la mitad) |
| `pasos` (el caracol) | 40 en **t≈39.880** | **40 en t≈18.960**, con la cara en `y=42` |

O sea: el criterio del traspaso («que `hechas` suba y `pasos` siga creciendo sin que baje lo que produce el taller») se
cumple `hechas` **24/24**, `pasos` **40** y el pedernal del almacén **subiendo a su objetivo**; y el minero, que antes
se pasaba la corrida colando, **completa la misma galería en la mitad de ticks**.

### I149 · LA NIVEL DEL PUEBLO DE LA ALDEA **NO PUEDE MEDIRSE DOS VECES**: el pueblo modela el terreno del que sale (29-sep-2026)

**Lo que pasó, y lo pagó el jugador**: *«la taberna está duplicada una arriba de otra, casas duplicadas, casas flotando,
parcelas en otro nivel»*. Su log lo enseñó entero, y **en tres vueltas**:

1. **Primera lectura**: la aldea se reconstruía sola y el nivel del pueblo **subía en cada pasada** (`92 → 118 → 124 → 125 → 126 →
   127`), porque el pueblo **modela el terreno** («despejados 19602 bloques», «picos de las esquinas quitados») y
   **`cotaDeLaPlaza` medía ese mismo terreno cada vez** que se le preguntaba (143 sitios). Con el nivel del pueblo nueva, todo lo
   construido quedaba «sin construir» → **volvía a levantar la aldea encima**.
2. **Segunda lectura (un error mío)**: se culpó a una «regla del cielo» que se había metido el día antes en los
   **rellenos de terreno**. Se revirtió entera y **el bucle siguió** (el log del mundo nuevo: la aldea construida a la
   nivel del pueblo **66** y en la pasada siguiente la **78**). O sea: **no era eso**.
3. **La causa de verdad**: `cotaDeLaPlaza` **no tenía caché**. Y el primer caché que se puso **tampoco valía**, porque
   usaba el **`BlockPos` completo como clave**… y **el centro de la aldea se pasa CON LA NIVEL DEL PUEBLO DENTRO**
   (`new BlockPos(x, nivel del pueblo, z)`): al moverse el nivel del pueblo **cambiaba la clave**, se volvía a medir y el caché no servía de
   nada. El log lo delata a la vista: **`614, 70, 598`** y luego **`614, 94, 598`** — mismo X y Z, **distinta Y**.

**EL ARREGLO**: el nivel del pueblo es un **dato de la fundación**. Se mide **una vez** y se recuerda, con la clave en **mundo + X +
Z** (nunca la Y).

**MEDIDO, ya con el arreglo** (`build/medida-tanda12.log`, 22.000+ ticks sobre el guardado del jugador): **0 aldeas
pre-generadas**, **0 kioscos colocados** (o sea, el nivel del pueblo quieta) y **una sola** taberna construida, con **0 avisos** de
rendición. Contra el bucle anterior (una reconstrucción cada pocos segundos y el nivel del pueblo subiendo en cada pasada).

**LA LECCIÓN**: **un caché con la clave mal elegida es peor que no tenerlo** (da falsa confianza), y el síntoma estaba
en el log a la vista (la misma aldea, misma X/Z, nivel del pueblo distinta). Y de la primera vuelta queda lo bueno: **los rellenos
del terreno no se tocan sin medir que el nivel del pueblo converge**, y **subir `CURRENT_LAYOUT`** dispara la migración, que
construye **encima** de lo que ya hay si no lo retira.

**Y LA CAUSA DE VERDAD, que apareció después**: `groundY` devuelve **el bloque más alto de la columna, tejados
incluidos**, así que la aldea **medía su propio tejado**. El testigo «¿ya está construida?» buscaba el parcela a el nivel del pueblo
**74** (el tejado de la pasada anterior) mientras la construcción iba a la **51** (el suelo pelado) → no se reconocía
nunca → reconstruía encima, cada vez más arriba (eso era *«las construcciones salen elevadas»* del principio, y el
`92 → 118 → 124 → 125 → 126 → 127` de la primera vuelta). El caché no podía arreglarlo: cacheaba una medida que
**cambiaba sola**. Y el destrozo *«solo muros, un hoyo enorme y la taberna hundida»*: el **muro es de TRONCOS** y el
despeje **respeta los troncos** (para no talar árboles), así que sobrevivía a todas las limpiezas mientras el nivelado
**recortaba el terreno** a el nivel del pueblo nueva → el muro quedaba **flotando sobre el hueco**.

**EL ARREGLO DE VERDAD**: `VillageGenerator.sueloNatural(level, x, z)` — el suelo **natural** de la columna (baja desde
`groundY` hasta el primer bloque de terreno, ignorando lo construido **y la vegetación**, que `esTerrenoNatural` da por
buena), usado en las **dos** medidas: `levelTerrain` (la que construye) y `cotaDeLaPlaza` (la del testigo).

**Y LA REPARACIÓN DE LAS ALDEAS YA APILADAS** (trazado **75**, `repararLaAldeaApilada`): quita **todo** lo que hay por
encima de el nivel del pueblo dentro del recinto (**troncos incluidos**), nivela el terreno y **vuelve a levantar el pueblo entero**
—casas, templo, muro, huerta y **todos** los `asegurar*` del latido—, porque dejar el resto al latido lo dejaba a
medias: el latido está detrás de `isUnderAttack`, `hayEnemigosDentro` y `vivos > 0`, y en el arnés (**asedio en pausa,
`aldeanos=0`**) no corría nunca. Corre al entrar al pueblo (`manageNearby`), que es donde los chunks están cargados.

**MEDIDO** (`build/medida-tanda15.log`, sobre el guardado destrozado del jugador): `REPARADA (quitados **2473** bloques
de restos por encima de el nivel del pueblo **62** y terreno nivelado)`, **kiosco a el nivel del pueblo (62)**, y **una sola vez** cada
cosa —taberna, almacén, corral con sus 13 faroles y 10 animales, herrería, pesquera, taller del leñador, barraca de la
milicia, casas, iglesia y muro—, todas a la **misma nivel del pueblo 62** y con **0 reconstrucciones**.

**Y DOS FALLOS MÁS, LOS DOS MÍOS, QUE SALIERON AL MEDIR** (trazado **76**):

1. **El caché de el nivel del pueblo congelaba la medida tomada ANTES del trabajo de terreno.** La primera llamada la hace el
   **guardia del parcela**, al principio de `generate`, cuando el terreno todavía es el natural (en una ladera, la
   montaña cruda); el generador luego **despeja y nivela** y construye con **su** medida. Medido en el guardado del
   jugador: la aldea 1 se construyó a la **74** y el latido levantó después el **kiosco, el almacén y el corral a la
   103** — dos cotas en el mismo pueblo (eso era *«la segunda aldea está peor que antes»*). **El arreglo**: el generador
   **FIJA** el nivel del pueblo en cuanto la conoce (`fijarLaCotaDeLaAldea`) y esa es la única para todos.
2. **`sueloNatural` devolvía el bloque de suelo, no el nivel a los pies.** `groundY` (el heightmap) da el nivel al que
   **se anda**, así que mezclar las dos convenciones hacía que **cada reparación bajara el pueblo un bloque** (medido:
   aldea a 62 → la reparación midió 61 → la niveló a 61, con **12 avisos** de rutas rotas por el desnivel). **El
   arreglo**: devolver `y + 1`.

**Y una cosa que se probó y NO vale** (queda dicho para no repetirla): saltarse la reparación cuando los testigos
«parecen» estar a el nivel del pueblo. La aldea 1 tenía **su huerta y su kiosco a la 97** (la plaza) y aun así el **almacén y el
corral a la 103** y la **taberna y la mina a la 74**: pasó el testigo y se quedó partida. La reparación corre **una vez
por aldea** al subir el trazado; el precio es demoler y volver a levantar un pueblo sano esa única vez.

**MEDIDO, con el trazado 76, sobre la aldea 1 partida del jugador** (`build/medida-tanda20.log`): `REPARADA (quitados
**20450** bloques de restos por encima de el nivel del pueblo **97**)`, y **kiosco, taberna, almacén, corral, herrería, pesquera y
muro todos a el nivel del pueblo (97), una vez cada uno**, con **0 reconstrucciones y 0 avisos**. La aldea 0, que ya estaba sana a la
62, solo se pone al día (`medida-tanda18.log`).


### I148 · LA REGLA DEL CIELO: **RETIRADA** (28-sep-2026) — ver **I149**, que es por qué se quitó




**Lo pidió el jugador**: *«haz una escalera contigua externa si es necesario… y también haz la chimenea más grande de
tal manera que en el centro haya un hueco donde pueda estar una fogata hasta abajo y tenga salida el humo hasta
arriba… si encuentras una regla que solucione este rollo y no conflictúe con ninguna otra, esa la implementamos»*.

**Lo que había, medido** (`build/slice_mina.py` sobre el guardado del jugador):

1. **La chimenea era un PILAR MACIZO** de ladrillo (`B`) de el nivel del pueblo a cinco bloques sobre el techo: **sin tiro**, el
   humo no podía salir y en el centro no cabía nada. **Eso sí era el caso.**
2. **Y OJO — AQUÍ ME EQUIVOQUÉ Y QUEDA ESCRITO**: creí que el **hueco de la escalera** de la posada estaba
   **relleno de tierra** (leí el forjado **normal**, `z=661`, como si fuera el hueco). En el mapa de la taberna
   **rehecha** se ve que **el hueco está abierto** (`x=495-496`, `z=669-671`, todo **aire** en `y=67` y en `y=68`): la
   **escalera de la taberna siempre funcionó**. O sea: **la escalera externa que pidió el jugador «si es necesario»
   NO es necesaria**, y el aldeano atrapado de la posada (§11) **necesita otro diagnóstico** (en la corrida con la
   taberna nueva no se reprodujo). Lo que **sí** queda de la regla es el **tiro de la chimenea**.

**LA REGLA** (una línea, y protege el tiro —y cualquier hueco interior— de que lo ciegue el relleno):

```java
// Un cráter está A CIELO ABIERTO; el aire bajo un forjado, un techo o un tejado es DEL EDIFICIO.
if (!level.canSeeSky(pos)) {
    return false;
}
```

**Y no conflictúa con ninguna otra**: un hoyo debajo de un **árbol** sí ve el cielo (las hojas lo dejan pasar) y se
tapa como siempre; la **mina** ya está excluida justo antes (`estaSobreElPozo`), así que su pozo y sus galerías siguen
protegidos; y las reparaciones del **plano** no cambian (el plano solo mira dos bloques bajo el nivel del pueblo).

**Y la chimenea**: el caño pasa de pilar macizo a **tubo de 3×3 con el centro de aire** desde el nivel del pueblo hasta el remate
(el remate es de losas **alrededor**, con el centro abierto), y **la cara que da al hogar se deja sin tocar** —el hogar
está justo al otro lado del muro—, así que el aire del hogar y el tiro quedan **conectados**. **MEDIDO** en el mundo
(`build/slice_mina.py 503 513 656 662 63 70 world`): el caño es `B B` / `. B` —ladrillo alrededor y **aire en el
centro**— de `y=63` al remate. **La taberna vieja se rehace sola**: su testigo nuevo es el tiro
(`tabernaConstruida`) y `CURRENT_LAYOUT` sube a **74** (medido en el log: `taberna construida en 494,63,660`).

**MEDIDO, y ya está entero** (`build/medida-tanda9.log` + mapa de capas sobre `run/world`):

* **La fogata está en su hogar**: `y=63, z=660` sale `B B B C B B D B B B D` —el `C` (`campfire`) justo en `x=503`, la
  celda del hogar— y **encima suyo es aire**, así que el humo sube.
* **El tiro, hueco y con paredes**: en `z=659` el caño sale `. B . B .` de el nivel del pueblo al remate — **aire en el centro** y
  **ladrillo a los dos lados**—, y la cara que da al hogar está abierta, así que el aire del hogar y el tiro están
  **conectados**.
* **Y los tres rellenos** (tapagujeros del obrero, `nivelar` y `sellarSuelo`) respetan la regla del cielo.

**Y LO QUE HACÍA FALTA, que era el repaso de muros**: `rehacerMurosDeLaTaberna` (la migración 49) volvía a pasar los
muros **y el tejado** de una taberna ya construida, y su propio comentario decía que «no borra nada»… pero **el hogar
está EN el muro norte** y la chimenea **atraviesa el tejado**: el repaso se comía la fogata y el caño. Ahora, **al
final del repaso**, se vuelven a poner **el hogar y la chimenea** en el mismo orden que en la construcción (el hogar
primero y la chimenea después). Coste: dos llamadas.

### I147 · EL GANADERO Y EL HUECO **DENTRO** DE LA VALLA: un ítem inalcanzable, y **nuevo** cada vez (28-sep-2026)


**El caso, medido** (`build/medida-tanda1.log`): **7 rendiciones en la ventana** (12 en toda la corrida), todas de la
misma ganadera, y el aviso lo dice entero:

```
no consigue llegar a 513, 63, 640 desde 513, 63, 641
   (ruta=1 nodos hasta 513, 63, 641 alcanza=NO; pies=air cabeza=air suelo=grass_block
    | destino=oak_fence encima=oak_fence)
no consigue llegar a 514, 63, 640 desde 514, 63, 641   (... | destino=oak_fence_gate encima=oak_fence)
```

La ruta es **de un nodo** porque el destino **es una valla** con **otra valla encima**. **Y el mapa del corral lo
confirma** (`build/slice_mina.py 508 520 634 646 62 64`, sobre el guardado): el corral tiene **vallas dobles** (`O` en
`y=63` **y** en `y=64`) y dentro hay fardos de heno (`H`); el destino `513,63,640` es la **valla sur**. O sea: hay un
**ítem dentro de la valla** (un **huevo**), que **no se puede recoger**.

**Y por eso el «punto fallido» no lo arregla**: cada huevo que pone la gallina es un **ítem NUEVO**, así que apartar el
punto no cubre al siguiente.

**El arreglo**: al elegir el ítem suelto del corral (`buscarDropEnElCorral`), **descartar los que están dentro de un
bloque** (su celda no es aire): no se pueden recoger y solo sirven para que el ganadero se rinda en bucle.

**Y LA LECCIÓN DE LA TANDA**: el §8 daba esto por «tropiezo puntual» porque se miró **una** corrida. Con **cuatro** la
etiqueta se repite en **tres** (2 · 5 · 7) — y la media de hoy (**0,83**: 0,10 · 1,50 · 1,00 · 0,70) es peor que el
0,30 del código de antes, justo por estos dos bucles. **Una corrida no distingue un tropiezo de un bucle.**

### I146 · UNA RENDICIÓN CON EL **CEREBRO EN OTRA PARTE** NO ES UNA RENDICIÓN (el leñador y el recolector) (28-sep-2026)

**El caso, medido** (`build/medida-tasa-hoy.log`, la corrida de la tasa): la leñadora daba **3 avisos**
`Llevando la madera` y, leídos enteros, eran **dos cosas distintas**:

* **Dos reales**: en el **piso de la taberna** (`suelo=dark_oak_planks`, `y=68`), con **`nav=[sin ruta]`** y la ruta
  **de un solo nodo: ella misma** (`cerebro=-`). Encerrada arriba. **Acaba saliendo** (después sigue con su oficio:
  `Guardando lo suyo`), así que es un tropiezo, no un bucle. **Sin arreglar.**
* **Uno falso**: ya a el nivel del pueblo, `ruta=11 nodos hasta 517,63,666 alcanza=SI` —la ruta al almacén **era buena**— pero su
  **`cerebro=507,68,662`** apuntaba al **piso** (su POI), así que no la seguía y el aviso lo escribia como rendición.

**El arreglo** (el mismo que ya se hizo en el guardia, I125/I119): en el `canContinueToUse` del leñador, si el cerebro
**no** va al destino, **no** se apunta el punto como fallido ni se escribe la rendición: se le da otra oportunidad
(`stuckTicks = 0`). Así la tasa no se ensucia con atascos que no existen.

### I145 · IR A ENTRENAR TAMBIÉN ES UN **VIAJE LARGO**: el tirón, no el camino directo (28-sep-2026)


**El caso**: `Yendo a entrenar` era el único aviso con etiqueta que seguía saliendo (uno por guardia y sesión).
**Diagnóstico con los logs que ya había** (sin gastar corrida): el destino es **siempre `424, 63, 675`** (el puesto del
patio, `VillageGenerator.puestoDeEntrenamiento`) y el guardia sale desde `490,63,659` / `507,63,667` → **a 68 bloques**.
La ruta que calcula **muere a 26-35 bloques** del destino (`ruta=43-49 nodos … alcanza=NO`) y su `cerebro` iba
**directo** al puesto, sin pasar por el portón.

**La causa**: la región de búsqueda del planificador son **56** bloques alrededor del aldeano, y esa rama caminaba con
`caminarHacia` **directo** (`VillagerGuardGoal.entrenar`), **sin el tirón** que sí usan el leñador y el minero. A más
de 56 bloques **no hay ruta ninguna**: el guardia se rendía (con razón) y **no entrenaba nunca**. Y su comprobación de
`TICKS_PARA_COMPROBAR_SI_VA` exigía que la ruta viva **alcanzara el puesto** y que el cerebro fuera **al puesto**: con
el tirón, las dos cosas apuntan al **punto de ahora**, así que también había que moverlas.

**El arreglo** (el contrato de I140, el mismo que el recolector y el ganadero): caminar con
`VillageManager.elPuntoDeAhora(level, center, villager, puesto, null)` —casilla de pie + **tramo** cuando el sitio está
lejos— y medir **el atasco contra ese punto**, reiniciando la paciencia cuando el tramo cambia. La comprobación del
cerebro compara contra el punto (que es a donde le manda el tirón).

**MEDIDO** (`build/medida-entreno.log`, modo pueblo). **El entrenamiento ocurre**: la marca `entrenado=` **sube en los
6 guardias** en la misma corrida (la marca solo sube **delante de la diana**):

| guardia | al empezar | a t=14.520 | sumado |
|---|---|---|---|
| Dorotea | 11.107 | 14.456 | **+3.349** |
| Ubaldo | 5.041 | 7.943 | **+2.902** |
| Onofre | 656 | 3.408 | **+2.752** |
| Jacinto | 3.240 | 5.761 | **+2.521** |
| Eufemia | 3.845 | 6.297 | **+2.452** |
| Leocadia | 3.022 | 5.308 | **+2.286** |

Y el aviso `Yendo a entrenar` baja de **uno por guardia** a **2 en toda la corrida**, y los dos son **transitorios**:
son de **Leocadia y Ubaldo**, que se rinden una vez a **6-7 bloques** del puesto (el último salto no tiene ruta) y en
el turno siguiente **entran y entrenan** (sus marcas suben, en la tabla). O sea: ya no es "nunca entrena", es "en un
turno no llega y en el siguiente sí".

**Y una lección del instrumento**: el arnés no imprimía **nada** del entrenamiento, así que el arreglo se iba a medir
solo por la **ausencia del aviso**, que no distingue "llega y entrena" de "se rinde por otra vía". Ahora
`vigilarElEntrenamientoDeLaGuardia` (modo pueblo, cada 2 s) imprime la marca. Y **el número va antes del nombre del
aldeano** a propósito: el log **corta la línea** en el nombre (lleva un `·`) y con `entrenado=` al final no se leía.

**Y otro ajuste que hizo falta** (`plaza`): `elPuntoDeAhora` con el hub a `null` **devuelve el propio destino** cuando
ningún tramo tiene ruta, y con el puesto a 71 bloques eso dejaba al guardia sin ruta otra vez (medido: seguía
rindiéndose). Con **la plaza del pueblo** —el hub del que siempre hay ruta (I140)— el tirón siempre tiene a dónde
mandarlo.

### I144 · EL SEGUNDO POZO DE LA MINA: se elige **solo** cuando el primero se topa (28-sep-2026)


Lo pidió el jugador (*«estaría bien abrir un segundo pozo»*). **Implementado y medido.**

**La implementación es pequeña porque TODO depende de `centroDeLaMina`** (11 usos, todos en `VillageGenerator`):
`MINA_OFFSETS = {(33,0,-29), (-33,0,29)}` y `centroDeLaMina(center, pozo)`; `centroDeLaMina(center)` lee **el pozo
activo** de un caché por aldea (como el de `cotaDeLaPlaza`), así que **ninguna firma cambia** y el minero solo tuvo que
añadir **una línea** (`elegirElPozoActivo`, que devuelve el primer pozo, dando la vuelta desde el activo, que **no esté
terminado**; si todos lo están, se queda donde estaba). Y las **dos comprobaciones de exclusión**
(`esCeldaDeLaMina`, `estaSobreElPozo`) ahora miran **todos** los pozos: si no, el nivelado habría rellenado el caracol
del segundo con tierra y el tapagujeros, su boca. (lint I9 justificado: el pozo lo cava el minero, no se construye.)

**MEDIDO** (`build/medida-pozo2.log`; el arnés da el pozo 1 por terminado a los 20 s con su piedra labrada de tope):

| criterio | resultado |
|---|---|
| el minero **elige** el pozo 2 | el censo `POZO` pasa a medir **`eje=437, 675`** |
| el pozo 2 **se cava** | `caracol paso 12 … 16 en 437/436/…/433, 679` (**16 pasos**) |
| su boca | `441, 62, 671` sobre hierba, **0 celdas construidas** |
| su subsuelo | **0 celdas con agua** en el caracol (el pozo 1 tiene 2 y se le inundaron los pasos 35-44) |
| la separación | las zonas de exclusión de los dos pozos quedan **separadas 30 bloques** |

**Y UN ERROR DE MEDIDA MÍO, que queda escrito para que no se repita**: la primera tabla de candidatos la medí **desde
el eje del pozo 1 (503,617) creyendo que era el centro de la aldea**. El centro es **470,63,646** (el `CENTRO` del
arnés) y `503,617` es `centro + (33,-29)`, o sea **el eje del pozo 1**. Con ese error, el «suroeste» que elegí
(470,646) era **la propia plaza** y «el acuífero del pozo 1» un artefacto (lo que di con agua era `536,588`, que no es
el eje de nada). Medido bien, **los cuatro candidatos tienen 0 agua** en la galería del paso 16 y **el criterio que
decide es la separación**: el simétrico deja **30** bloques entre las dos zonas de exclusión y los otros dos solo
**8** (sus cilindros se solaparían). El offset elegido **era el correcto** y **no hubo que tocar el código**: el eje
que el juego calculó (**437,675**) es exactamente el medido, y su caracol **no tiene agua**.

### I143 · EL GRANJERO ENCERRADO AL ANOCHECER: **LA COMPUERTA LA ABRE EL PUEBLO, NO SU GOAL** (28-sep-2026)

**Lo reportó el jugador**: *«hay un granjero que se atoró en una de las parcelas. dice que va a la cama, ya se hizo de
noche pero no puede ir»*. El mod **ya tenía** un arreglo para este caso (la tarea `SALIR` del granjero, que al
anochecer lo manda a la compuerta), pero **seguía pasando** y **no estaba medido**.

**Por qué no se había cazado**: **todas** las corridas del arnés de esta sesión son **de DÍA** (`setDayTime(6000)`) y
este bug es **de noche**. Con el modo `MEDIR_NOCHE` (18.000) y su instrumento (`vigilarGranjerosEnElBancal`, que
imprime el parcela, los goals **que están corriendo**, el destino, la cama y **las cuatro compuertas**), el
diagnóstico salió en una corrida (`build/medida-noche-antes.log`):

```
EN-PARCELA 596e09a8 farmer dentro=2 … durmiendo=false REST=true home=428,63,671
          destino=SIN DESTINO goals=[VillagerGateGoal]
          compuertas: 446,63,679=cerrada 446,63,689=cerrada 441,63,684=cerrada 451,63,684=cerrada
[Village] … esta encerrado en un parcela … el goal del granjero lo saca por la compuerta al anochecer
```

**La causa, medida**: el granjero se queda **de pie y sin destino** dentro del parcela —**19 de 38 muestras**— porque
**su goal no llega ni a arrancar**: pegado a la valla, el `VillageGateGoal` está corriendo, los dos piden el flag de
movimiento `MOVE` y **el del portón tiene más prioridad**, así que le **roba el control**. La rama de SALIR confiaba
en que el portón se abriera solo (su comentario lo decía) y **el aviso del latido prometía algo que no podía pasar**
(*«el goal del granjero lo saca por la compuerta»*).

**Y el primer arreglo NO funcionó, medido**: abrir la compuerta **desde el goal** (en su rama de SALIR, como hace al
entrar) **no cambia ni una muestra** (19 de 38 otra vez), porque **ese `tick` no se ejecuta nunca**: el goal no
arranca. (En el «después» el destino era **la cama** —el `WALK_TARGET` del cerebro— o nada, **nunca la compuerta**,
que es lo que pondría su tarea de SALIR.)

**EL ARREGLO**: que la abra **el latido del pueblo**, que **sí** corre siempre y **ya** detectaba al encerrado —
`VillageManager.abrirLaCompuertaAlQueEstaEncerrado`, llamado desde `atenderCamasDelPueblo`: al aldeano que está
**dentro de un parcela y en su hora de descanso** se le abre la compuerta de **su** parcela (el mismo mecanismo que usa
el granjero al **entrar**: `abrirLaCompuertaDeAlLado` + `salidaDeLaParcela`). Así no depende de prioridades de goals.
Solo se abre mientras está dentro y descansando: lo que tarda en cruzar.

**MEDIDO** (`build/medida-noche-despues2.log`): las muestras dentro del parcela pasan de **38 a 4** (de ≈76 s a ≈8 s) y
las de `destino=SIN DESTINO` de **19 a 1**; la compuerta sale **ABIERTA** a los pocos segundos y el granjero se va a
dormir. Datos crudos en `tools/arnes/medidas-granjero-noche.txt`.

### I142 · LA MINA SE **ENCIENDE**: al cavar no basta, hay que **REPASAR** las antorchas que faltan (28-sep-2026)

**Lo reportó el jugador**: *«el minero no está poniendo antorchas en las paredes de las escaleras de caracol ni en
las galerías y debe poner porque se ve muy oscuro y es un punto peligroso para que spawneen mobs»*. Y era verdad.

**La causa, medida**: la antorcha se pone **al cavar la celda** (`ponerLaAntorcha` solo se llama en la rama
`if (floorMod(paso, CELDAS_POR_ANTORCHA) == 0)` del caracol y de la galería) y ese método **sale sin poner nada si en
ese momento el minero no lleva antorchas**. Y el minero **cava antes de tenerlas**: el **carbón sale de la mina**, así
que las primeras vueltas son a oscuras. Con los tiempos del log: cavó la celda 8 de la galería del paso 32 a las
**03:31:17** y fabricó las antorchas a las **03:34:50**. Y como **nunca volvía a pasar por esas celdas**, se quedaban
oscuras **para siempre**.

**El «antes», medido con el censo del arnés** (`build/medida-plaza3.log`): el caracol con sus pasos **0, 8, 16, 24 y
32** y la celda de la cabeza en `air` (ni una antorcha), la galería del paso 32 con sus celdas **8 y 16** en `+1=air`,
y el minero con **8 antorchas en el inventario SIN GASTAR** (constantes en todas las muestras) — las tenía y no las ponía.

**El arreglo: la fase `ENCENDER`.** `buscarHuecoDeLuz` devuelve la primera celda de la mina **a la que le falta su
antorcha**, buscando **del frente hacia la boca** (lo más cerca del minero primero): en el caracol los pasos múltiplos
de `CELDAS_POR_ANTORCHA` **ya cavados**, y en las galerías abiertas las celdas **8, 16 y 24** ya cavadas. Si el minero
**lleva antorchas** y hay hueco, el `canUse` le pone la fase `ENCENDER` **antes** de seguir cavando, camina a la
casilla de pie de ese hueco y la pone (el alcance se mide a la antorcha, no a donde se para). Si no puede ponerla
(sin pared o sin antorchas) el hueco se **apunta como fallido** y sigue: no se queda en bucle con él. Como va del
frente hacia la boca, **enciende la mina entera en unas pocas vueltas** y sin desviarse apenas (el caracol se anda al
subir y al bajar al taller).

**MEDIDO** (`build/medida-antorchas.log` y `build/medida-luz-1.log`): los pasos del caracol **0, 8, 16, 24 y 32**
pasan de `air` a **`wall_torch`** (los cinco), la **celda 8 de la galería** de `air` a **`wall_torch`**, y el inventario del
minero pasa de **8 antorchas sin gastar** a gastarlas (`El minero: encendio 499, 55, 629`, con la etiqueta `Enciende
la mina`; **8 encendidos** en una corrida, en la boca, en el caracol y en **tres galerías**). Y en la corrida lanzada
**sobre el guardado del jugador** (con su mina a oscuras) el repaso la enciende igual, **sin tocar el guardado**. De
paso quedó medido lo que decía el jugador: **el carbón no sale de la mina**, sale de la **leña del leñador quemada en
el horno** (`quema un tronco en el horno` **6 veces** en esa corrida).

**Y UNA PARTE QUE NO SE CUMPLÍA AL PRINCIPIO, ya corregida y medida**: la idea de **no bajar sin luz** (que
`hayQueSubir` pida antorchas también en la primera bajada, si el pueblo puede dárselas) **no llegaba a tiempo**: en
`medida-luz-2.log` el minero ya había cavado 8 celdas **sin una sola antorcha**. La causa, medida: al salir del
almacén la rama `RECOGER` **forzaba `fase = CAVAR`** (*«CARGADO: ahora HAY que recalcular la faena»*) y **se saltaba el
taller**, aunque `hayQueSubir` siguiera pidiendo luz. **Arreglo**: en esa rama, si le falta luz y **el pueblo puede
dársela** (antorchas hechas, o carbón/leña del almacén **o del inventario**, siempre con palos), va al **taller** en vez de
a cavar. **MEDIDO** (`build/medida-luz-pico.log`), el orden es ahora: `quema un tronco en el horno` → `hace 4
antorchas` (dos veces) → **y solo después** `caracol paso 0`. O sea: **se hace la luz antes de bajar**.

### I141 · EL PICO DEL MINERO: EL CICLO **CERRADO Y MEDIDO** (y no hizo falta código) (27-sep-2026)

El §6 del traspaso llevaba desde el 26-sep abierto con la pregunta «el minero suelta la faena al romperse el pico,
pero **¿vuelve con otro?**». **La respuesta ya estaba en los logs de esta sesión**, y se ve **cuatro veces** (el
arnés deja el pico al borde de romperse cada 2.000 ticks, dentro de `medirElMinero`):

| corrida | roturas | `pico nuevo` en su mano | forjados por el herrero |
|---|---|---|---|
| `medida-tramo.log` | 6 | **6** | 6 |
| `medida-s7-final.log` | 6 | 5 | 5 |
| `medida-balsa-final.log` | 6 | 5 | 5 |
| `medida-s8.log` | 8 | **8** | 7 |

El ciclo, con las líneas del log (tal cual):

```
El minero: se le ha roto el pico (59 usos): va a por otro al almacen
El minero: yendo: Yendo al almacen (Cargando material -> 517, 63, 666)
MINERO t=3080 ... pico=SIN PICO(0/0) ... etiqueta=Wenceslao (Minero) | Cargando material
El minero: pico nuevo: minecraft:wooden_pickaxe (Cargando material -> 517, 63, 666)
```

O sea: **detecta la rotura, suelta la faena, va al almacén, espera si no hay pico y vuelve con uno** — los
5-8 picos nuevos por corrida son las 6-8 roturas forzadas menos las que pilló el final de la corrida.

**Y LA RESERVA YA EXISTE EN EL CÓDIGO** (por eso no hubo que tocar el mod): el **pico del minero va PRIMERO** en el
herrero de herramientas (`VillagerSmithGoal.recetaDeArmadura` → `recetaDePico` antes que la armadura, y con
`OBJETIVO_PICOS = 2`), y `recetaDePico` **baja de nivel** hasta el **pico de madera** (3 tablones y 2 palos hay
siempre) cuando no hay hierro — el «cebo del pico roto» que el proyecto ya documentó. MEDIDO aquí: el herrero forjó
**4 picos de madera y 2 de piedra** y el minero recibió **6 picos de madera** con el almacén en
`0 lingote(s), 0 crudo(s)`.

**LA PISTA QUE QUEDA (medida, no arreglada)**: el minero coge **picos de madera** aunque el herrero forje también de
**piedra** (`4 madera / 2 piedra` forjados, `6 madera` recibidos). El de madera pica **piedra**, así que la mina
avanza, pero **más despacio**. Si se quiere afinar, el siguiente paso es que el minero **prefiera el mejor pico** del
almacén; **no se toca ahora** porque no hay medida que lo pida (la mina avanza: `pasos` 32-44).

**Y LA MEJORA YA ESTÁ MEDIDA (28-sep-2026)**. Con el arnés poniendo en el almacén **madera primero y piedra después**
—que es justo lo que el comportamiento viejo cogía—, el minero recibió **`minecraft:stone_pickaxe` las 6 veces** y
**ninguna de madera** (`build/medida-luz-pico.log`). Así que el arreglo (pedirlos en orden de mejor a peor) está
**medido en los dos sentidos**: idéntico cuando solo hay un material, y **mejor** cuando hay varios.

### I140 · EL «PUNTO DE AHORA»: LA CASILLA DE PIE Y EL TRAMO, CON **SU** CONTADOR (y el intento global que se retiró)

**El problema de fondo, dicho sin adornos**: los «no consigue llegar» se estaban arreglando **goal a goal** (el
granjero, la recolectora, el ganadero, el leñador, el guardia…) y **cada arreglo dejaba a los demás igual de rotos**,
así que siempre salía el caso siguiente. Mirando los avisos que quedaban, las causas eran **dos**, y las dos valían
para **todo** el pueblo:

1. **SE CAMINABA A LA CELDA CRUDA.** Lo que un aldeano persigue muchas veces **no se pisa**: la celda de un objeto
   caído, un **cultivo**, una **valla**, **la campana del kiosco** (el punto de apoyo que devuelve el pueblo es
   `stone_bricks` con `bell` encima), una puerta… y el planificador **no da ruta** hasta una celda que no se pisa.
   MEDIDO en los avisos del arnés: `Vicenta (Ganadero) / Recogiendo el corral` a una valla (`513,63,640`),
   `Filomena (Recolector)` a la campana (`470,63,646`) y los cuatro goals que iban a por un objeto caído a **la celda
   del objeto**.
2. **LOS DESTINOS A MÁS DE ~56 BLOQUES NO TIENEN RUTA NINGUNA.** La región de búsqueda del planificador son
   `FOLLOW_RANGE + 8` = **56** bloques **alrededor del aldeano** y su heurística es una recta. MEDIDO: el recolector
   yendo al **almacén** desde la huerta (`446,62,688` → `517,63,666`, **70+ bloques**) con
   `ruta=38 nodos hasta 481,63,676 alcanza=NO`, en **bucle de 5-8 avisos** del mismo aldeano y la misma celda. El
   leñador y el minero ya lo resolvían a mano con el **tirón** (`VillageManager.tironHacia`); el resto de los goals,
   no.

**EL INTENTO QUE SE RETIRÓ, y por qué (una corrida pagada)**. Lo primero que probé fue meter las dos reglas **dentro de
`VillageManager.caminarHacia`** —el único sitio por el que pasan todos los caminos del pueblo— para que valieran para
todos los goals sin tocarlos. **NO FUNCIONA, y está medido**: con el aldeano caminando a un **tramo** y su goal
midiendo el atasco contra el **destino final** (`if (distancia < mejorDistancia - 0.5D)`, que es lo que hacen todos los
goals), el contador se dispara **antes** —«no me acerco» se está midiendo contra el sitio equivocado— y los avisos de
rendición **subieron de 10 a 11** y la tasa **de 0,60 a 1,21** (`build/medida-reglas-globales-fallida.log`). La regla
global es una **trampa**: quien camina y quien cuenta tienen que estar de acuerdo en **contra qué** se mide.

**EL ARREGLO BUENO, que es el patrón que el leñador ya tenía (I112/I38) y ahora está en un solo sitio**:
`VillageManager.elPuntoDeAhora(level, villager, destino)` devuelve **el sitio al que hay que caminar AHORA**:

* **una casilla de pie** (`casillaDePieCercaDe`, I114/I131) — idempotente: si el destino ya se pisa, no se toca nada;
* y si está **más lejos** que `ALCANCE_DE_LA_RUTA` (**40**, con margen sobre los 56 del planificador), **un tramo** a
  `PASOS_DEL_TIRON` (**28**) bloques en dirección al destino. Ese tramo **no pide ruta** (solo mira bloques), así que
  se puede calcular **cada tick** (el coste que obligaba a `tironConMemoria` no aplica aquí).

**Y EL CONTRATO, que es lo que hace que no rompa nada**: el goal camina a ese punto **y mide su atasco contra ÉL**
(reiniciando el contador cuando el punto cambia), no contra el destino final. **Eso** es lo que permite un viaje
largo: el aldeano va tramo a tramo y cada tramo tiene su propio contador, así que **nunca** se rinde «a mitad de
camino» por una distancia que no puede bajar. Aplicado a la rama que fallaba (`VillagerCollectGoal`, el viaje al
almacén desde la huerta). **MEDIDO** (`build/medida-tramo.log`, 15.440 ticks): el bucle `Saliendo de la huerta`
**8 → 1**; los avisos de rendición del pueblo **18 → 7**; y la tasa **0,30** por 1.000 ticks (contra el **1,21** del
intento global retirado).

**Lo que queda** (avisos sueltos, 1-2 cada uno, **sin bucles**): 2 del ganadero recogiendo algo sobre **mobiliario**
(una valla), 2 del **clérigo** yendo a su iglesia (su goal todavía camina al puesto crudo), 1 de `Patrullando la
aldea` y 1 de `Yendo a entrenar` (clase I119). El patrón del «punto de ahora» se les puede aplicar igual (es el mismo
contrato), pero **no hay medida que lo pida todavía**: no tienen bucle.

**LA SEGUNDA CORRECCIÓN, medida también** (`build/medida-tiron-final.log`): un tramo calculado a mano
—`celdaDePieHacia`, que solo mira bloques— **no comprueba que haya ruta hasta él**, así que puede dejar al aldeano
clavado con **el cerebro pisándole el rumbo**. MEDIDO: el recolector volviendo a la **plaza** (cuyo destino es **la
campana del kiosco**, `stone_bricks` con `bell` encima) se rindió **10-15 veces en bucle**, cada 240 ticks, con
`cerebro=531,63,646` y `nav=[sin ruta]`. Arreglo: **el tramo lo da el tirón del proyecto**
(`tironConMemoria` → `tironHacia`), que **prueba la ruta de cada tramo** (`createPath`), **cruza el muro por el
portón**, **cae al hub del pueblo** si ninguno tiene ruta y **camina con `caminarHaciaExacto`**, que le pide la ruta
**a mano** a la navegación (por eso el cerebro no le quita el rumbo). Y encima se le pone la **casilla de pie** del
destino. **MEDIDO: `Volviendo a la plaza` 15 → 1.**

**EL ESTADO DEL PUEBLO, medido con el código final**: **8 avisos de rendición, TODOS SUELTOS** (el mayor, **2**), de
**siete aldeanos distintos** y **NINGÚN BUCLE** (`build/medida-plaza3.log`, 17.880 ticks), con las **tres** clases que
se han arreglado a **cero**: `Volviendo a la plaza` **5 → 0**, `Yendo a la iglesia` **0** y `Patrullando` **0**. La
**tasa del pueblo** oscila (**0,10 · 0,20 · 0,30 · 0,50 · 0,60**; media **0,30**) contra el **1,29** de la tanda
anterior del proyecto y el **0,50-0,60** de la referencia de la mañana. El ciclo del pico, medido otra vez:
**7 roturas → 6 picos nuevos**.

**Y DOS CIERRES MÁS DE ESTA MISMA NOCHE, los dos por la misma regla**:

1. **EL AVANCE POR LA RUTA, EN EL PUEBLO** (`VillageManager.avanzaPorLaRuta`, invariantes I125/I139): el contador de
   atasco mide **solo la distancia en línea recta** y hay dos casos en los que esa recta no representa nada —**un
   rodeo** (la ronda del guardia) y **el cerebro yendo a su POI**—. La señal que dice la verdad es **el índice del
   nodo** que persigue la ruta viva (guardado en los datos del aldeano, así lo usa cualquier goal con una llamada); un
   **recálculo** del planificador reinicia el índice y **no** cuenta como avance (si contara, un aldeano empujando una
   pared se resetearía el contador solo: el bucle de I3). MEDIDO: el **clérigo 2 → 0** (`cerebro=452,64,603` con
   `destino=453,64,603`: iba a su POI mientras el goal medía contra el soporte) y el **guardia sigue en 0**.
2. **A LA PLAZA SE LLEGA AL PUNTO DE PIE, NO A LA CAMPANA**: el destino de «volver a la plaza» es **la campana**
   (`stone_bricks` con `bell` encima), que **no se pisa**: el aldeano que ya estaba en la plaza se quedaba a 3-4
   bloques de ella, la distancia no bajaba del alcance y el goal lo aparcaba **cada 240 ticks en bucle** (MEDIDO:
   **5 avisos**). Arreglo: si está a alcance del **punto de pie** de la plaza, la vuelta se acabó. MEDIDO: **5 → 0**.

**Y UNA CORRIDA TIRADA, que se apunta para no repetirla**: lancé una corrida **con la anterior todavía viva** (matar
el `gradlew` no mata el servidor) y los **dos** servidores escribieron en el **mismo** `latest.log` y el **mismo**
`run/world`: la medida parecía buena (0,30) y **no valía nada** — de hecho los «15 avisos de la plaza» que me
asustaron eran del **código viejo** de la otra corrida. El trámite de medida ya lleva el paso obligatorio: **cero
servidores vivos antes de lanzar**, y borrar el `latest.log` **sin** silenciar el error.

### I180 · **RETIRADA** (30-sep-2026): «un destino por tick», montada sobre una lectura mía equivocada

**La premisa era falsa** ✗: leí «**36 destinos en 8 ticks**» como *4-5 cambios por tick* y construí encima un candado
(«el primero que escribe manda»). Pero **el contador no se reinicia con el tramo**: son los destinos de **toda la faena**
y «8 ticks» es solo **cuándo cambió el último** → eran ~**0,1 por tick**, no 4-5 ✗.

**Medido**: tanda 127 (con I180) = **2 avisos**, con la referencia de la tanda buena en **2,0** → **sin evidencia de
mejora** ✗; y con un **daño plausible** y real: si el primer destino del tick es un **paso intermedio** (el «tirón» hacia
el almacén), el destino de verdad **se ignora** y el aldeano va a donde no debe. **Se retira**, y el código lo dice.

**Lo que sí salió de esa ronda** (y se queda): **I181**, que ataca la causa que los datos sí sostenían —el aldeano
**atascado dentro de una casa** (a `y=79`, con el pueblo andando a 78), **rescatado** por el mod a la plaza, y su goal
**rindiéndose igual** porque el rescate no contaba como avance.

### I181 · **EL RESCATE DE DENTRO DE UNA CASA CUENTA COMO AVANCE** (30-sep-2026)

Medido con el minero (`Ximeno (Minero) / Guardando lo suyo`): se queda **dentro de una casa en 605, 79, 586** ✗ (el
pueblo anda a 78), el mod lo **rescata** y lo baja a la plaza ✓… y su goal **se rendía igual** ✗, porque seguía sumando
atasco con el aldeano **ya en la calle** y aparcaba el recado en el mismo tick.

**ARREGLO**: el rescate se apunta (`RESCATE_TICK`) y los ayudantes de progreso (`avanzaPorLaRuta`,
`laRutaAvanzoHacePoco`) lo cuentan como **avance durante 5 segundos**, para que el goal tenga tiempo de **rehacer el
camino** en vez de darse por vencido. Es la pieza que faltaba del «desatasco por encajamiento» del diseño: **el desatasco
tiene que contarle al goal**, o el goal tira la toalla justo después de que le salven.

### I179 · LOS PORTONES **CONOCIDOS** DEL PUEBLO, PRIMERO (30-sep-2026)

Medido en la corrida 119: los dos avisos de `Ximeno (Minero) / Guardando lo suyo` eran el minero **dentro del corral**
(628, 78, 566) con su recado en el almacén (614, 78, 587) — y el **portón del corral a 21 bloques**, fuera del cuadro de
radio 8 de I178. Pero la geometría es **conocida**: el portón del corral y los de las tres parcelas. Ahora se prueban
**esos primero** (una docena de celdas) y se abre el que de verdad separa al aldeano de su recado; el cuadro de radio 8 se
queda después, para las puertas de las **casas** (taberna, almacén). El centro del pueblo se apunta en el aldeano **una
sola vez** (`CENTRO_TAG`), no en cada tick. Es el patrón de **«conjunto de candidatas»** del diseño del nivel 3.

**Y un dato de la misma corrida que conviene no perder**: los depósitos en el almacén **funcionan** (37 líneas de
`el minero guardo N cosa(s) de su oficio en el almacen`) — el problema era **salir del corral**, no el depósito.

### I178 · SE MIRAN **TODAS** LAS PUERTAS DE ALREDEDOR, NO SOLO LAS DEL CAMINO RECTO (30-sep-2026)

El sondeo por la **línea** al recado fallaba **justo en el caso que importa**: el aldeano pegado a la valla de **su
parcela** con el destino **a un bloque** y `rutaViva=3 nodos alcanzaba=NO` (medido en el portón que abre el mod:
*«Isidoro (Granjero) / Sembrando: abro el porton 545, 78, 584 · destino=544, 78, 585»*), porque la compuerta que estorba
está en el **punto medio del lado**, no en la recta. Ahora se mira un cuadro de **radio 8** alrededor del aldeano (cubre de
sobra una parcela de 9×9) y se abre la que **de verdad separa**. El coste se paga **una vez cada 10 ticks** por aldeano —
el barrido completo en **cada** tick fue lo que ya me mordió antes.

### I177 · EL RELLENO DEL RUMBO **SOLO ENTRA SI EL ALDEANO ESTÁ PARADO** (30-sep-2026)

**Ésta era una regresión mía**, y la destapó el lote largo. La tanda con **solo I168** dio **1 · 2 · 4 · 1** (media 2,0) y
la tanda con I169+I170+I171 dio **5 · 4 · 1** (media ~3,3). Con cuatro corridas y esta varianza el número **no es
concluyente** —y así queda dicho—, pero el **mecanismo** sí encaja: el relleno de I171 devolvía el rumbo a **cualquier**
aldeano con la faena en marcha y sin destino en el cerebro, y eso incluye al que **ya había llegado** y estaba
**trabajando** ✗. El goal lo daba por bueno (el navegador tiene **un bloque** de tolerancia) y el relleno, al ver la celda
a más de un bloque, **lo arrancaba de su faena y lo mandaba a caminar otra vez** ✗✗ — que es exactamente lo que se midió:
aldeanos que **andan 35-46 bloques** con ruta válida y aun así se rinden (`Labrando la huerta` 36,4; `Trajo del almacén a
la despensa` 46,7; `Buscando recambios` 45,3; `Volviendo a la caseta` 34,9).

**ARREGLO**: se apunta **cuándo se movió por última vez** y el relleno **solo entra si lleva 2 segundos quieto**. Si anda
o trabaja, no se le toca. La condición es **estrictamente más estrecha** que la anterior, así que no puede hacer más de lo
que ya hacía: solo **menos**.

### I176 · EL AVISO DICE **CUÁNTOS DESTINOS** LE HA DADO EL GOAL (30-sep-2026)

Para distinguir «va de un sitio a otro» (muchos destinos) de «da vueltas alrededor del mismo» (un destino y muchos
bloques), que es lo que apunta el navegador cuando da por **LLEGADO** con **un bloque** de tolerancia y el goal dice que
aún no.

### I175 · EL AVISO DICE EL CAMINO **ANDADO**, NO SOLO EL NETO (30-sep-2026)

El neto desde que arranca el tramo **no distingue** «parado» de «dando vueltas» (el «dar vueltas sobre sí mismo» que ya
está escrito en `parar()`): un aldeano que va y vuelve tiene neto **cero** y recorrido **mucho**. El latido suma el camino
andado tick a tick (descartando saltos imposibles) y el aviso imprime los dos.

### I173 · EL AVISO DE RENDICIÓN DICE **CUÁNTO SE HA MOVIDO** (30-sep-2026)

**La pregunta que faltaba**, y el aviso no la contestaba: se apuntaba el estado del aldeano **después** de rendirse
(rumbo borrado, navegación parada: una **autopsia**) y así perseguí dos rondas un `cerebro=-` que no era la causa. Ahora
`ponerRumbo` apunta **dónde y cuándo arranca cada tramo** y el aviso imprime **cuántos bloques ha recorrido**:

```
Remigio (Granjero) / Sembrando         ruta=7 nodos hasta 545, 78, 602 alcanza=SI    tramo=[recorridos 4.6 bloques en 264 ticks]
Ximeno  (Minero)   / Guardando lo suyo ruta=23 nodos hasta 615, 78, 587 alcanza=SI   tramo=[recorridos 0.5 bloques en 176 ticks]
```

**Lo que dice ese dato**: hay **ruta** (7 y 23 nodos, `alcanza=SI`) y el aldeano recorre **4,6 bloques en 13 segundos** y
**0,5 bloques en 9 segundos**. O sea: **casi no avanza teniendo camino**. No está bloqueado (la traza de «sin camino» no
salta nunca); **no le empujan**.

### I174 · **RETIRADA** (30-sep-2026): poner la mirada en el recado no ayudó

Se probó a poner también el `LOOK_TARGET` en el destino (para que el «andar hacia donde mira» del cerebro no tirara en
contra). **Medido**: **2 · 1 · 2** (media 1,67) contra **1 · 1 · 0** (media 0,67) → **se retira**.

**Y LA LECCIÓN DEL INSTRUMENTO, que es lo que importa**: **contar rendiciones en 3 minutos es demasiado ruidoso** (salen
de 0 a 4) para distinguir un arreglo de otro. El banco rápido imprime ahora **el trabajo del pueblo** (sucesos de cada
oficio), que tiene cuentas más altas y por tanto más señal — pero también es pequeño a los 3 minutos (granja 2,
herrería 24-33, minero 7-11): **para decidir hace falta o más corridas rápidas o la tanda larga de 4**. El banco rápido
sirve sobre todo para **encontrar** el fallo (etiqueta + tramo), no para confirmar la mejora. Y el script estaba en
`build/` (que está en `.gitignore`), así que **no estaba versionado**: ahora vive en `tools/arnes/tanda-rapida.ps1`.

### I172 · **RETIRADA** (30-sep-2026): el atasco «por tiempo» empeoró

**Lo que se probó**: cambiar el contador de atasco del recojo de «un tick sin avanzar» a «**no ha avanzado en 140
ticks**» (`VillageManager.laRutaAvanzoHacePoco`), porque `avanzaPorLaRuta` devuelve `true` **solo en el tick en que cambia
el nodo** y parecía que el contador sumaba atasco mientras el aldeano andaba.

**Lo que midió el banco rápido**: **1 · 2 · 4** (media **2,3**) contra **1 · 1 · 0** (media **0,67**) de la versión
anterior → **se retira** y el recojo vuelve a la versión de I170. El intento queda escrito en el propio código y aquí.

**Y DOS COSAS QUE SÍ SE APRENDIERON en esta ronda** (con la traza de diagnóstico `RUMBO: … moveTo=false`):

1. **La navegación nunca falla**: en dos corridas la traza **no saltó ni una vez** → cuando el relleno actúa, el
   `moveTo` **encuentra camino**. Los aldeanos **no** están atascados de verdad.
2. **El `cerebro=-` era POST-MORTEM**: el goal, al rendirse, **borra el rumbo y para la navegación** (`parar`), así que el
   aviso imprime el estado **después** de limpiar. Perseguí ese `-` durante dos rondas creyendo que era la causa, y no lo
   era: **el aviso de rendición no fotografía el momento del fallo, sino el después**. Es una trampa del instrumento y
   queda escrita para no volver a caer en ella.

### I171 · SI AL ALDEANO **SE LE PIERDE EL RUMBO**, SE LE DEVUELVE (30-sep-2026)

**La causa real de lo que quedaba estaba escrita en el propio aviso: `cerebro=-`.**

Se vio con el **banco rápido** (ver abajo), en la corrida de 3 minutos número 5, y los **tres** avisos lo decían igual:

```
Anselmo (Granjero) no consigue llegar a 545, 78, 601 desde 548, 78, 601   etiqueta="… / Guardando lo suyo"  cerebro=-
Ximeno  (Minero)   no consigue llegar a 614, 78, 587 desde 628, 78, 566   etiqueta="… / Guardando lo suyo"  cerebro=-
Anselmo (Granjero) no consigue llegar a 545, 78, 602 desde 548, 78, 602   etiqueta="… / Labrando la huerta" cerebro=-
```

`cerebro=-` significa **`WALK_TARGET` vacío**: el aldeano **no es que camine mal, es que se quedó sin sitio al que ir** ✗.
Alguien se lo borra —el cerebro del juego usa ese recuerdo para su **paseo** y lo limpia al terminar una actividad, y algún
goal del mod lo escribe **una sola vez** al empezar la faena, no en cada tick— y el goal se queda esperando a que llegue
**hasta rendirse**.

**ARREGLO**: `ponerRumbo` apunta **a dónde** y **cuándo** en los datos del propio aldeano, y el **latido** se lo devuelve
si no tiene rumbo y el apunte es **reciente**. Es **pasivo** (nunca pelea con el goal ni le cambia el destino: solo
rellena un hueco).

**Y HICIERON FALTA TRES ITERACIONES, todas medidas con el banco rápido (3 min cada una)** — quedan escritas porque las dos
primeras **no** funcionaron:

1. **Caducidad a 6 segundos** ✗: resultó que **los goals solo piden el rumbo al empezar el tramo**, no en cada tick → el
   apunte caducaba, el cerebro se quedaba vacío y el aldeano seguía parado (corridas 7 y 8).
2. **Mantenerlo mientras el goal del mod siga activo** ✗: mejor, pero los avisos seguían diciendo `cerebro=-` (corridas
   9, 10 y 11): el paquete de actividades del juego **borra `WALK_TARGET` al terminar sus comportamientos**, así que el
   aldeano volvía a quedarse parado **en el mismo tick**.
3. **Además del cerebro, el camino a la NAVEGACIÓN** ✓: la navegación tiene su **propio camino** y eso el cerebro del
   juego no lo toca; si no hay camino vivo, se le da también. Con las dos cosas —el recuerdo para que el paseo no lo
   desvíe y el camino para que ande— el aldeano se mueve aunque le borren el recuerdo.

**Estado medido tras las tres**: corridas rápidas **1 · 1 · 0** (las mejores), con las etiquetas **rotando** de una corrida
a otra (`Guardando lo suyo`, `Recogiendo el corral`): las **familias sistemáticas se han ido** y queda el tropiezo suelto.
Sigue habiendo avisos con `cerebro=-` (el arnés lee el recuerdo del cerebro, que el juego vuelve a borrar), así que **la
pregunta siguiente, ya concreta y de 3 minutos, es si ese aldeano está realmente atascado o si su goal se rinde antes de
tiempo** (`nav.moveTo` devolviendo `false`).

### I170 · LA CLASE B: **LA RUTA ES LA QUE MANDA** (30-sep-2026)

La última familia que sobrevivía al cuadro por etiqueta: la ruta **alcanza** y el goal **se rinde igual**
(`ruta=23 nodos hasta 615, 78, 587 alcanza=SI`), medida con el **minero yendo al almacén desde dentro del corral**
(`Ximeno (Minero) / Guardando lo suyo`): el aldeano estaba **rodeando** la valla sin acercarse **en línea recta** y el
contador de atasco lo tomaba por atascado hasta rendirse. Ahora se mide **si la ruta avanza** —el índice del nodo de la
navegación, `VillageManager.avanzaPorLaRuta`, lo mismo que ya usaban la taberna y el obrero— y si avanza, **no hay
atasco** (contador a cero).

### EL BANCO RÁPIDO (30-sep-2026): de **80 minutos por pregunta a 3**

Lo pidió el jugador: *«¿por qué tardas tanto en hacer mediciones?»*. **Tenía razón: el cuello de botella no era el código,
era el instrumento** — cada pregunta costaba **4 corridas de 20 minutos**.

`tools/arnes/tanda-rapida.ps1` arranca el pueblo, lo deja **3 minutos** y devuelve el **recuento por etiqueta** (que es lo que
dice **qué** falla) más las trazas de la reparación. Deja el mundo en `run/world`, así que después se **corta el terreno**
con `build/slice_mina.py` para comprobar lo que el registro dice. **Regla**: aquí se itera; las **4 corridas largas** son
para **confirmar** lo que ya salió bien aquí.

**Lo que hizo posible encontrar en minutos** lo que llevaba cuatro intentos fallidos: con el corte del mundo se vio que el
cimiento rellenaba **el eje** de la choza del minero y dejaba **su borde** hueco, y la causa era **mi propio margen** de
±1 al anillo de la mina (el anillo está en ±4 y el margen hacia dentro se comía el ±3, que es justo el borde de la choza
de 7×7). **Margen 0**, y verificado con el corte: el hueco (aire y el agua del fondo) pasa a piedra y **el caracol sigue
abierto**.

### I169 · SI PARA LLEGAR HAY QUE CRUZAR UNA PUERTA CERRADA, **SE ABRE** (30-sep-2026)

La **última familia** que quedaba en el registro, y la más tonta de todas: destinos que **sí son casillas de pie** pero
**sin ruta** —`ruta=1 nodos … alcanza=NO` **entre dos casillas normales**—. Medido en el mejor lote (corridas 105/106):

```
Guardando lo suyo       ruta=1 nodos hasta 545, 78, 598 alcanza=NO
Recogiendo el corral    ruta=1 nodos hasta 626, 78, 567 alcanza=NO
```

Dos casillas normales con **la valla de la parcela o la del corral en medio y su compuerta cerrada**: el planificador
**no cruza una compuerta cerrada**, así que el aldeano **se rendía teniendo el destino a un paso**.

**ARREGLO**: se cablea por fin el módulo del nivel 3 que estaba **escrito y sin usar** (`VillageErrands.
abrirLoQueCierreElPaso`), y se hace **en el punto único por el que caminan todos los goals** (`caminarHacia`). Se
**sondea el camino** hacia el recado (una L de 6 pasos: 24 consultas) y se abre **solo la puerta que de verdad separa** al
aldeano de su recado —se compara en qué lado de la pared está cada uno, por la dirección en la que la puerta separa—, así
que **no se abren las del corral** y no se escapan las gallinas.

**Lo que NO se hizo, y por qué**: el primer borrador barría un cubo de 9×9×5 alrededor del aldeano (405 consultas **por
aldeano y por tick**), que es exactamente el tipo de coste que ya me mordió antes; se cambió a sondear el camino.

### I168 · EL GANADERO VA A UNA **CASILLA DE PIE AL LADO DEL ANIMAL** (30-sep-2026)

Medido en el **mejor lote de la sesión** (corridas 105 y 106: siete avisos entre las dos): **cinco eran del ganadero**, y
los cinco con la misma forma:

```
Sacrificando un animal   ruta=2 nodos hasta 612, 78, 556 alcanza=NO   destino=air encima=oak_planks
Sacrificando un animal   ruta=1 nodos hasta 611, 78, 561 alcanza=NO   destino=oak_fence encima=oak_fence
```

O sea: el ganadero apuntaba **a la celda del propio animal**, que no se pisa — debajo del **cobertizo** de tablones, o
pegada a la **valla** del corral. Es la clase A de siempre (el destino no es una casilla de pie), esta vez en el corral.

**ARREGLO (patrón del nivel 3, completo)**: al elegir a qué animal va, se exige que tenga **una casilla de pie al lado**
(`VillageErrands.casillaPosible`), se apunta **a esa casilla** y se respeta el **aparcado con caducidad**
(`esPuntoFallido`, I33) para no volver a por el mismo animal que no se alcanzó. **Si no hay ningún animal al que se pueda
llegar de pie, no se sacrifica** (ya se hará): el sacrificio no puede costar una rendición. Lo mismo para **criar** (allí,
si no hay casilla al lado, se usa la de la pareja: criar no puede pararse). Se retiró `adultoDe`, que se quedó sin uso.

### I167 · LA HUERTA, A LA COTA (red de seguridad) (30-sep-2026)

`asentarLaHuertaALaCota` (trazado 80) pone cada celda de cultivo y de acequia **en la capa que se pisa**, por si una
migración cambia el nivel del pueblo y el **plano** se queda con el viejo (el plano apunta las celdas de la huerta con la
cota de cuando se capturó, así que el obrero las repondría a la altura vieja).

**Y la verdad medida, que corrige una suposición mía**: creí que era **la huerta** la que se veía un bloque hundida (por
una rendición con `destino=farmland` en `y=77` y los aldeanos en `y=78`), y **no lo es**: como **el nivel del pueblo es
el de los pies y el suelo va uno por debajo**, el cultivo en 77 con el pueblo andando en 78 es **lo correcto** (el corte
del mundo lo confirma en las dos parcelas). Aquella rendición era la clase A de siempre. Lo «hundido» que veía el jugador
es **el hueco de debajo** (la choza del minero es una plataforma sobre 5 bloques de aire con agua al fondo), y eso lo
tapa el **cimiento** de **I165** (⚠️ aquí decía «I166» por un desliz de numeración: el cimiento se cuenta
**dentro de I165**, en su apartado «Y EL CIMIENTO»; `### I166` es «A LA PARCELA NO SE TIRA NADA»). Ver
`docs/glosario.md`.

### I166 · **A LA PARCELA NO SE TIRA NADA**, Y SE COSECHA ENTERA (30-sep-2026)

Lo pidió el jugador, y con razón, tras ver **semillas y vegetales flotando sobre la superficie del parcela**:
*«no quiero que la solución sea que el granjero las recoja… quiero que no suelte nada en la parcela y que el granjero
coseche TODA su parcela, cada una de las tierras sembradas cuando ya esté madura»*.

**LA CAUSA ERA DEL MOD, no del juego**: en `VillagerFarmGoal.cosechar` había **dos `addFreshEntity(new ItemEntity(…))`
que soltaban el sobrante EN LA CELDA DE LA MATA** — las semillas que pasaban del tope del compostero, y lo que no le
cabía en los 8 huecos del inventario. Es decir: la respuesta del código a «me sobra» era **tirarlo al suelo**, y el recojo
del pueblo no puede entrar al parcela (valla y compuerta), así que ahí se quedaba.

**LOS TRES CORTES DE RAÍZ**:
1. **No se tira nada, por construcción**: el sobrante va al **ALMACÉN DE LA ALDEA** (`VillageStorage.guardar`), y si el
   almacén tampoco tuviera sitio, el aldeano **se lo queda en la mano** hasta la próxima visita. Se han quitado **todos** los
   `addFreshEntity(new ItemEntity…)` de los goals del pueblo (el **leñador** hacía lo mismo con los troncos, los palos y
   los plantones, y también se le ha quitado): **ningún goal de la aldea tira ya un solo ítem**.
2. **La cosecha ya no se frena por capacidad**: se ha quitado la puerta «no se cosecha lo que no le cabe» (que dejaba el
   parcela **a medias** y era la razón de que quedaran vegetales por el suelo) y el corte de la barrida por inventario lleno.
   La única razón para parar es que **no quede ninguna mata madura** en la parcela.
3. **Y la parcela se barre de verdad**: el granjero ya tenía su tarea `RECOGER` (`buscarCaidoEnElBancal`, que va
   recogiendo **objeto a objeto** hasta dejar el parcela limpio); ahora esa tarea **ya no puede ser deshecha** por el
   propio aldeano, porque no hay nada nuevo que tirar.

**Lo que NO se ha hecho, a propósito**: «regar» los ítems al entrar (recogerlos mágicamente al cargar la aldea) o
convertir la recogida en la solución. La solución es que **no se caigan**: si no se tira, no hay nada que recoger.

### I165 · LOS ASALTANTES: **CORREN**, VAN **A POR LOS ALDEANOS**, Y LOS ALDEANOS **HUYEN** (30-sep-2026)

Los tres reportes del jugador, y sus tres causas exactas:

1. **«Son muy lentos caminando inicialmente, aunque en niveles más avanzados son tan rápidos como el zombi normal»**:
   el perfil tenía **`baseSpeed = 0.071`** y **el zombi del juego anda a 0.23** — un asaltante de la primera aldea iba
   a **un 31 %** de la velocidad de vanilla, y solo parecía normal cuando el **×4** del escalado lo rescataba.
   **ARREGLO**: base **0.23** y la velocidad escala **como mucho ×1.6** (el escalado se nota en vida y daño, no en
   llegar tarde).
2. **«No atacan a los aldeanos en su paso para llegar al centro»**: el aldeano estaba en el `targetSelector` en
   **prioridad 4**, detrás del jugador, las invocaciones y los animales: con el Invocado en la aldea —lo normal, porque
   la aldea se defiende— el asaltante **lo elegía a él y pasaba de largo por delante de los aldeanos**.
   **ARREGLO**: el aldeano es la **prioridad 0** (una horda que marcha al pueblo va a por el pueblo) y el jugador la 1.
3. **«Los aldeanos no huyen ante los zombies agresivos»**: el pánico del aldeano **existe en su cerebro**, pero **todos
   los goals del oficio cogen el flag `MOVE`** y un goal con `MOVE` **excluye** a los demás, así que el pánico **no
   podía moverlo**. El propio registro del jugador lo prueba con nombres: `Dionisio (Granjero) was slain by Zombie`,
   `Jacinto (Granjero) was slain by Aggressive Zombie`, **los dos sin haber dado un paso**.
   **ARREGLO**: `VillagerFleeGoal`, a **prioridad 0 y con `MOVE`**: cuando hay un enemigo a 12 bloques el aldeano
   **suelta el trabajo y corre a su casa** (o en dirección contraria si la casa está cerca del peligro). No se le pone a
   los guardias: esos pelean.

**Y EL CIMIENTO** (mismo día, mismo reporte): `sellarSuelo` tapaba la capa de arriba y **se paraba en el primer bloque
firme**, así que una **cueva con techo** bajo la plaza —y el borde de la mina, hueco a propósito— quedaban huecos («da a
un pozo»). `afianzarElSuelo` rellena de **piedra** todo hueco **24 bloques hacia abajo** en un disco **más ancho que el
recinto** (corral anexo, caseta del minero, arboleda, pesquera), respetando el pozo de la mina y el agua del lago y del
bebedero. **Trazado 79.**

### I164 · EL COMPOSTERO SE **VIGILA EN EL LATIDO** (30-sep-2026)

La pasada de I163 corre **una vez** (dentro de `prepareRepairs`, cuando el trazado del pueblo se queda atrás), pero el
compostero puede quedar —o **volver a quedar**— un bloque alto **después**. **Medido** (censo del granjero en 4 corridas):
el compostero del **parcela 1** (`573, 63, 570`) salía en `y=63` en **la mitad de las corridas** y en `y=62` en la otra
mitad **con el mismo mundo** —**408-446 muestras** de ~3.250 cuando salía alto, y **2** cuando no—, señal de que algo lo
coloca o lo recupera más tarde (el propio latido repone testigos).

**EL ARREGLO**: la comprobación (`asentarLosComposterosALaCota`) se hace **también en el latido**, cada
`VILLAGE_POLL_TICKS` (**200 ticks = 10 s**): es barato (**tres columnas**) e idempotente, y cuando asienta uno **muda el
`JOB_SITE`** del granjero que apuntaba al viejo.
**Juez**: las muestras del censo con `puesto` en `y = nivel del pueblo + 1` → **0**, y la traza `compostero(s) ASENTADOS a el nivel del pueblo`.

**MEDIDO (4 corridas, 101-104) — y es EL MEJOR LOTE DE LA SESIÓN**: total **4 · 6 · 8 · 9 → media 6,75** (los lotes
anteriores: 20,25 · 22,25 · 15,25 · 30,25), con el censo del granjero en **`puesto y=63`: 2 · 2 · 2 · 2** (antes
**410-448** en las corridas malas y 2 en las buenas) y **la limpieza actuando 0 · 11 · 9 · 23 veces** por corrida. El
trabajo del pueblo, en su rango o mejor: granja **746-798**, pescador **8-10**, herrería **70-83**, cocina **7-58**,
mina **3**.

**Y QUEDA UN DATO PARA LA SIGUIENTE RONDA**: la limpieza tiene que actuar **9-23 veces por corrida**, o sea que
**algo vuelve a colocar** un compostero un bloque alto después de quitarlo (lo más probable: el latido reponiendo
«testigos» de estructuras que faltan, y colocándolo sobre el escalón del terreno). El arreglo de raíz sería **que ese
repositor no lo ponga en alto** (o que el asentado se haga **antes** de capturar el testigo), y así la vigilancia
quedaría solo como red.

### I163 · EL COMPOSTERO —el PUESTO del granjero— A LA NIVEL DEL PUEBLO (30-sep-2026)

**El fallo, medido en el mundo guardado** (corte de `build/slice_mina.py`):

```
(533, 580)  y=61 dirt   y=62 GRASS_BLOCK   y=63 COMPOSTER   ← el compostero del parcela 0
(534, 580)  y=61 grass  y=62 air           y=63 air         ← el parcela, un bloque MÁS BAJO
```

Al oeste del parcela 0 el **suelo natural está en `y=62`** — **un bloque por encima de el nivel del pueblo**, que es el nivel por el
que se anda (`nivel del pueblo − 1` es el bloque del suelo) — y el compostero se colocó **encima**, así que queda en **`y=63`**. El
granjero camina a su puesto y **no puede subir**: un aldeano no sube un bloque entero (el juego le da **0,6**). Y como el
compostero es **su estación de trabajo**, **todos** sus recados acaban apuntando a esa altura: medido, **42 de 60
destinos de una corrida en `y=63`** con **todos** los aldeanos en `y=62`, y el censo del arnés delatándolo —
`puesto=533, 63, 580` en unos parcelas y `puesto=573, 62, 570` en otros (por eso el bucle solo salía en algunas
corridas).

**Por qué no lo arreglaba la migración que ya existía**: `moverComposterosDelBancal` exige que la **celda nueva esté
libre** y allí hay **césped**, así que se rendía y lo dejaba dicho en el registro.

**EL ARREGLO**: `asentarLosComposterosALaCota` — si el compostero está un bloque por encima de el nivel del pueblo, **se baja a la
nivel del pueblo** (poniéndole el suelo firme que le falte) y se quita el de arriba. **Conservador** (solo toca celdas que son
compostero o el terreno justo encima, y solo si la celda de el nivel del pueblo está **libre**) e **idempotente**; devuelve los pares
`{viejo, nuevo}` para que el latido **mude el `JOB_SITE`** del granjero con él (como ya hacía la migración 64).
`CURRENT_LAYOUT` sube a **77** con su documentación, que es lo que hace que la pasada corra en un mundo ya construido.

**JUECES (los tres directos)**: (1) los `puesto=` del censo del granjero, **todos a el nivel del pueblo**; (2) los **destinos a
`y = nivel del pueblo + 1`**, a **0**; (3) la traza `compostero(s) ASENTADOS a el nivel del pueblo` en el registro. Y de fondo, el total y el
trabajo del pueblo sin bajar.

**MEDIDO, 4 corridas (93-96)**: total **5 · 23 · 6 · 47 → media 20,25** (frente a 22,25 del lote anterior), con
**las dos mejores corridas de toda la sesión (5 y 6)**; los **destinos a `y = nivel del pueblo + 1`: 1 · 1 · 1 · 9** (eran **42** en
la 83 y **31** en la 92); el censo del granjero dice **`puesto y=62` en 3.395 / 2.844 / 3.386 / 2.807 muestras** y
**`y=63` en 2 / 410 / 2 / 448**; y el trabajo del pueblo en su rango (granja 889/786/607/369, pescador 8-9, herrería
76-87, cocina 3-14, mina 2).

**Y DOS VERDADES QUE HAY QUE DECIR**:
1. **La pasada `ASENTADOS` no actuó en ninguna de las cuatro** (`ASENTADOS 0`), porque en esas corridas el pueblo pasó
   por la **reparación** (`REPARADA` en el registro), que ya **quita el escalón** del terreno y deja el compostero a la
   nivel del pueblo. Es decir: en el arnés el arreglo que actúa es la reparación, y **esta pasada queda como RED DE SEGURIDAD** —
   la que arregla el mundo del jugador, donde el compostero **sí** está en `63` en el guardado y la reparación no corre
   (su trazado ya está al día).
2. **Queda un residuo**: en dos de las cuatro corridas el puesto de **algunos** granjeros vuelve a leerse en `y=63`
   (410 y 448 muestras de ~3.250 = **~13 %**). Como los destinos a `nivel del pueblo+1` ya son 1-9, no es el bucle de antes, pero
   **hay un POI de compostero en alto que se sigue cogiendo**: el siguiente paso es mirar **qué estación reclama** el
   granjero (`JOB_SITE`) cuando sale en 63 — puede ser el compostero de **otro** parcela o un POI viejo que nadie limpió.

### I162 · EL ESTALLIDO DE DESTINOS A `nivel del pueblo + 1`: **el puesto del granjero no está a la misma altura** (30-sep-2026, MEDIDO)

**Lo que se midió, capa a capa, y en este orden** (todo con el mundo guardado, sin arnés):
1. **Los parcelas están BIEN**: corte del mundo en las dos parcelas (`build/slice_mina.py`) → la **tierra de cultivo en
   `y=61`** (la misma altura que el césped de alrededor), los **cultivos, la acequia y la valla en `y=62`**, y **nada en
   `y=63`** salvo los postes de las esquinas. La hipótesis de «la huerta está un bloque más alta» era **FALSA** ✓.
2. **Todos los aldeanos andan a `y=62`** (43 de 43 avisos de la corrida 92) y **los destinos del granjero salen a
   `y=63`**: `destino 579, 63, 571 desde 579, 62, 568`, `destino 582, 63, 573 desde 586, 62, 573` — y en el mundo
   `(579, 62, 571)` es una **remolacha** (cultivo), con la tierra en 61. O sea: **el goal apunta al aire por encima del
   cultivo**.
3. **Ni `buscarTierraVacia` ni `buscarCalva` ni `buscarCultivo` pueden dar 63**: los tres recorren la parcela a el nivel del pueblo
   (`esquinaDeLaParcela(...)` → `y = nivel del pueblo`) y devuelven `tierra.above()` (que con el mundo real es **62**).
4. **Y EL DATO QUE LO EXPLICA**: el censo del granjero que imprime el arnés trae **su puesto de trabajo** y sale
   **inconsistente**:
   ```
   GRANJERO parcela=-1 valla=no puesto=533, 63, 580  pos=(604.58,62.00,595.51)  destino=533, 63, 580
   GRANJERO parcela=-1 valla=no puesto=573, 62, 570  pos=(597.38,62.00,595.48)  destino=573, 62, 570
   ```
   **Un mismo pueblo con el puesto (el compostero de su parcela) a `y=63` en unos casos y a `y=62` en otros**, mientras
   todos los aldeanos andan a 62. El `puesto` del granjero es su **estación de trabajo**, y de ahí salen los destinos:
   si el compostero está un bloque por encima del suelo, **el granjero camina a un sitio al que no puede subir** ✓✓.

**EL SIGUIENTE PASO, concreto**: medir la **Y real del bloque del compostero** de cada parcela y **unificarla con la
nivel del pueblo**. **Y YA ESTÁ MEDIDO** (mismo día, mundo guardado, `build/slice_mina.py`):

```
(533, 580)  y=61 dirt   y=62 GRASS_BLOCK   y=63 COMPOSTER   ← el compostero del parcela 0
(534, 580)  y=61 grass  y=62 air           y=63 air         ← el parcela, un bloque MÁS BAJO
```

**La causa raíz es un ESCALÓN DE TERRENO**: al oeste del parcela 0 el suelo natural está en **y=62** (un bloque por
encima de el nivel del pueblo) mientras el parcela y su alrededor están en **y=61**. El compostero —el **puesto de trabajo del
granjero**— se colocó **encima** de ese escalón, así que queda en **y=63**, **un bloque por encima del suelo por el que
anda todo el pueblo**, y el granjero camina a un puesto al que **no puede subir** (un aldeano no sube un bloque entero:
el juego le da 0,6). En el otro parcela el compostero sí está a el nivel del pueblo (`puesto=573, 62, 570`) ✓: de ahí que el censo
salga **inconsistente** y que el bucle solo aparezca en algunas corridas.

**EL ARREGLO QUE TOCA (siguiente ronda, con la medida delante)**:
1. **Nivelar ese escalón** con la maquinaria que ya existe (`nivelar` / `repararLaAldeaApilada`, que ya quita lo que
   sobra por encima de el nivel del pueblo) **alrededor de los parcelas**, no solo en el casco: el parcela 0 está **dentro** del
   radio de la cerca (dx −30, dz +14), así que el escalón está **dentro** de lo que el pueblo considera suyo.
2. **Y bajar el compostero a el nivel del pueblo** si sigue en alto (es un bloque, se mueve con la misma pasada idempotente).
3. **Y endurecer el goal** (patrón de I156): el puesto y el objetivo deben pasar el contrato de **casilla de pie a la
   nivel del pueblo** **al elegirse**, no al caminar; así un mundo torcido no se convierte en un bucle, sino en «no hay faena aquí».

**Y el instrumento, de paso**: el censo del granjero llena el registro (**4.400-4.600 líneas por corrida**); conviene
bajarlo a `debug` o espaciarlo, porque tapa lo que se busca.

### I161 · PROBADA Y RETIRADA: la ruta del cocinero, **solo al atascarse** (30-sep-2026)

**Lo que se probó**: a los **40 ticks** de atasco, preguntar **una vez** si hay ruta hasta la casilla de la cocina
(`hayRutaQueAlcanza`) y, si no la hay, **aparcar** la casilla y apagar el goal por su propio camino (I33). Es el patrón
de I119 (el del guardia) y **no** la variante que se había descartado (preguntar en cada `canUse`, que disparaba el
**bucle del portón**, I157).

**MEDIDO, 4 corridas contra 4**: `Yendo a la cocina` **17 → 26** ✗ (en una corrida parecía buena —8 y 6 avisos— pero
**en las cuatro salió peor**). **RETIRADA**; el cocinero queda como estaba y su clase «sin ruta» sigue **abierta**.
**Moraleja de método, otra vez la misma**: una corrida no distingue una mejora de una casualidad; hay que mirar **las
cuatro**.

### I160 · LA NIVEL DEL PUEBLO LA DICE **EL PUEBLO**, NO EL OBJETIVO (30-sep-2026)

En `VillagerFarmGoal` la geometría del parcela (la compuerta de entrada y la salida) se calculaba con **`target.getY()`
como nivel del pueblo** — el único sitio del fichero que se la pedía al objetivo en vez de a `cotaDeLaPlaza`. Si el objetivo caía
**un nivel por encima** (una celda bajo un techo, encima de una losa, una mata que el plano pone alta), **la salida y las
cuatro compuertas se calculaban a esa altura** y el granjero se rendía con destinos inalcanzables.

**MEDIDO (corrida 83, que dio 60 avisos cuando la media era 15)**: **42 de los 60 destinos** de esa corrida estaban en
**y=63**, mientras **todos** los aldeanos andan a **y=62** y el nivel del pueblo del pueblo es **62** (lo dice el propio registro:
`kiosco de la plaza colocado a el nivel del pueblo (62)`). Los destinos eran de dos formas: `destino=air encima=oak_planks` (bajo un
toldo) y aire a un nivel. **Ahora el nivel del pueblo es la del pueblo**, como en el resto del goal.
**Juez**: el total de la corrida y el recuento de destinos en `y = nivel del pueblo + 1` (a **0**).

### I159 · EL FRENO DEL DESATASCO ES CONTRA **LA MISMA CELDA**, NO CONTRA EL RELOJ (30-sep-2026)

El desatasco por encajamiento (I154) tenía un freno **de reloj** (200 ticks) para no repetirse en bucle. El problema es
que el freno también tapaba los encajamientos **nuevos**: un aldeano sacado de una celda y encajado en otra esperaba
hasta **10 s** con el planificador roto.

**Y por qué es grave estar encajado**: **el planificador NO PUEDE NI EMPEZAR**. Medido: un granjero metido en el parcela
(`pies=farmland`) devolvía **`ruta=1 nodos … alcanza=NO` INCLUSO a 33 bloques**
(`de 576, 62, 578 a 543, 62, 603`) — **ningún destino tiene ruta** mientras esté encajado, así que su goal se rinde con
cualquier etiqueta (`Sembrando`, `Cosechando`, `Trajo N del almacén a la despensa`…).

**EL ARREGLO**: se recuerda **la celda** de la que se le sacó (`DESATASCO_CELDA`) y el freno vale **solo para esa misma
celda**; en una celda distinta se actúa **ya**. Sigue sin poder repetirse en bucle (la misma celda sigue frenada).
**MEDIDO (lote 81-84)**: `Sembrando`/`Cosechando` **12 → 4** y el desatasco actuando **8-29** veces por corrida.

### I158 · EN LA TABERNA, EL ATASCO SE MIDE CONTRA **EL PASO**, NO CONTRA LA MESA (30-sep-2026)

La mesa es un mueble que **no se pisa** (`destino=dark_oak_fence encima=oak_pressure_plate`) y el goal medía su avance
con la **recta hasta la mesa**: si el aldeano tenía que dar un rodeo (la casilla de pie buena está al otro lado), esa
recta no bajaba nunca y **se rendía con la ruta viva** — medido: `ruta=3 nodos … alcanza=SI`. Es la misma lección de
I112/I140/I153 (el obrero), aplicada a la taberna: se camina a la **casilla de pie** desde la que se come y el avance se
mide contra **esa** casilla (y, si la recta no baja, contra el **avance de la ruta**).
**MEDIDO (lote 81-84)**: `Yendo a la taberna` **5 → 3** (venía de **29** en el lote de I154).

### I157 · EL BUCLE DEL PORTÓN: **al portón no se va; se pasa** — ARREGLADO Y MEDIDO (30-sep-2026)

**Lo que se midió** (dos corridas seguidas, `build/medida-tanda73.log` y `74`): `Entrando a la huerta` **34 y 50** avisos
**de la misma granjera** (Ramona), cuando en las **catorce corridas anteriores** esa etiqueta salía **0**. La línea, una y
otra vez, con el aldeano **DENTRO del bloque del portón**:

```
no consigue llegar a 584, 62, 574 desde 585, 62, 574
   (ruta=2 nodos hasta 584, 62, 574 alcanza=SI; pies=oak_fence_gate cabeza=…)
```

**El mecanismo** (se ve en el espaciado: un aviso cada ~200 líneas de registro):
1. El goal manda al aldeano **al portón** como primer tramo (I44/I96), así que el aldeano acaba **metido en el bloque del
   portón abierto** (`pies=oak_fence_gate`);
2. su medida de avance **no mejora** —el destino real es la casilla **siguiente**, no el portón— así que **se rinde**;
3. el **desatasco central** (I154) lo saca de dentro del bloque… pero tiene un **freno de 200 ticks**, así que el ciclo
   entero dura eso: **el goal lo vuelve a meter, el desatasco lo vuelve a sacar**. Es un bucle con el freno como período.

**Y NO ERA COSTE** (queda dicho porque lo sospeché y lo medí): los ticks alcanzados en 20 minutos fueron **idénticos**
(~34.000) en las seis corridas, con y sin el bucle. No era lentitud del servidor.

**EL ARREGLO (dos mitades, las dos en el sitio donde estaba la causa)**:
1. **NO SE CIERRA UN PORTÓN CON ALGUIEN DENTRO** (`VillagerGateGoal.cerrarPorton`): un portón abierto por el pueblo se
   cierra **cuando está libre**, no cuando le conviene al reloj. Si hay alguien en la celda, se queda abierto y se
   reintenta en el latido siguiente. **Era la causa raíz**: la compuerta se cerraba con la granjera dentro.
2. **SI UN ALDEANO ESTÁ METIDO EN UN PORTÓN, SE ABRE EL PORTÓN** (`desatascarSiEstaEncajado`, I157): abrir la compuerta
   lo **libera sin mover a nadie** (mucho mejor que teletransportarlo), con un freno corto de 2 s. Lleva su marca
   `// lint:ok I8` justificada: solo abre el portón que tiene a un aldeano **dentro**, solo si está **cerrado** y no
   depende de el nivel del pueblo (el bloque es el de sus propios pies).
- **EL ARREGLO QUE SE DESCARTÓ**: hacer que el tramo del portón fuera la casilla de al lado. **No hace falta** —el
  `mejorEntradaLibre` del granjero ya devuelve la casilla **de dentro** y la de al lado del portón—: el problema no era
  *a dónde* iba, sino que **la compuerta se cerraba encima**.

**MEDIDO (4 corridas, 77-80, contra las 4 de referencia del mismo modo)**: **8 · 14 · 18 · 21 → media 15,25** frente a
**30,25** de la referencia (**−50 %**), con `Entrando a la huerta` **0 · 4 · 2 · 6** (era **34 y 50**), el desatasco
actuando **8-23** veces por corrida y **el pueblo trabajando igual** (granja **315-941**, pescador **9**, herrería
**73**, cocina **3**). Es **la mayor mejora de la sesión**.

**Y EL RESIDUO, dicho**: quedan **0-6** avisos de portón por corrida (el bucle está roto, la etiqueta no es cero).

### I156 · LA CASILLA DE LA COCINA SE **ELIGE**, NO SE SUPONE (29-sep-2026)

**El fallo, medido** (lote de I154, `build/medida-tanda59.log` y siguientes):

```
no consigue llegar a 594, 62, 581 desde 594, 62, 579
   (ruta=1 nodos … alcanza=NO; destino=air encima=deepslate_tile_stairs)   etiqueta="Ximeno (Cocinero) / Yendo a la cocina"
```

La casilla de la cocina era **`puesto + (0, 0, -1)` a mano**, sin comprobar **nada**: ni que se pisara, ni el nivel del pueblo, ni que
hubiera ruta. La celda fija estaba **debajo de la escalera** —`encima=deepslate_tile_stairs`—, así que **no es casilla de
pie** y el planificador no puede meterlo ahí: el cocinero se rendía **con el ahumador al lado** (12 rendiciones de
«Yendo a la cocina» en las 4 corridas de referencia).

**EL ARREGLO (patrón del nivel 3: candidatas + contrato + validación)**:
1. Se recorren las **cuatro casillas de al lado del ahumador**, **a el nivel del pueblo** del pueblo;
2. se exige **casilla de pie** (`esCeldaDePie`: pies y cabeza libres, suelo firme) **y ver el ahumador**
   (`hayVistaLibre` — es su contrato: se cocina desde donde se le ve, que era el otro fallo medido: cocinaba tras el
   tabique);
3. se **prefiere la de siempre** (la de delante) si cumple;
4. **y si ninguna cumple, NO SE COCINA**: el goal se apaga y espera, en vez de empujar una pared.

**Juez**: `Yendo a la cocina` a la baja y **el trabajo de la cocina igual** (`pieza(s) cocinadas` / `cogio N tronco(s)`).

**MEDIDO (4 corridas, 69-72, contra las 4 de I154)**: el cocinero **trabaja el DOBLE** —
`pieza(s) cocinadas` / `cogio N tronco(s)`: **8 · 3 · 13 · 2 = 26** frente a **12**— y sus etiquetas **bajan**:
`Yendo a la cocina` **3 · 3 · 2 · 0 = 8** frente a **12**, y **`A por leña al almacén` 3 → 0**. El total (43 · 34 · 22 · 42,
media **35,25**) se **solapa** con el de la referencia (25 · 29 · 31 · 36, media 30,25): la mejora está **en la etiqueta y
en el trabajo**, que es donde tiene que estar. Y de paso: `Buscando recambios` de los granjeros **2 · 4 · 1 · 0** ✓
(el fallo de rendimiento, cerrado) y los guardias entrenando (**963-1.777**).

**LA VERSIÓN CON RUTA SE RETIRÓ, y la verificación fue la mejor medida del día**: al quitar la comprobación de ruta
(quedándose las candidatas a el nivel del pueblo, la casilla de pie y el caché), las **dos corridas de verificación** dieron
**31 y 16** —las dos mejores de toda la sesión, con la media de referencia en 30,25— con **`Entrando a la huerta` 0 y 0**
(el bucle de I157 desapareció), `Yendo a la cocina` **3 y 1** y el cocinero trabajando **9 y 7** piezas (la media era 3).

**Y UN AVISO DE RENDIMIENTO QUE VALE PARA TODO LO QUE VENGA (29-sep-2026)**: la **primera** versión de este arreglo
preguntaba `hayVistaLibre` —**un raycast**— **por candidata y en cada `canUse`** (hasta 4 por tick, para siempre, porque
`canUse` se evalúa cada tick mientras el goal no corre). Resultado medido, con el mundo restaurado idéntico en cada
corrida (`build/tanda-tasa.ps1` copia `saves/New World` antes de cada una, así que la diferencia es del código):

| `Buscando recambios` (granjeros) | corridas 51-54 y 59-62 (ocho) | corridas 65-66 (con los raycasts) |
|---|---|---|
| avisos por corrida | **0 · 0 · 0 · 0 · 1 · 1 · 2 · 2** | **39 · 17** |

**El cocinero no tenía la culpa del aviso** (su etiqueta bajó y su trabajo subió: 9 y 4 piezas frente a 3 de media),
pero **el pueblo entero se resintió**: un coste por tick en una comprobación de goal se paga **en todos los aldeanos**.
→ **REGLA**: en `canUse` (que corre **cada tick**) nada caro; lo caro, **cacheado** y con el «no» **caducando**. La
versión buena elige la casilla con `esCeldaDePie` (tres consultas de bloque), la **cachea por ahumador** y deja la vista
donde ya estaba (en el `tick`, `enLaCocina`). `Can't keep up` sale **1 en todas** las corridas (es del arranque), así
que **no sirve** como indicador de esto: el indicador fue **la etiqueta de otro oficio**.

### I155 · EL PORTÓN DEL CORRAL LO ABRE **LA ALDEA**, ANTES DE PEDIR LA RUTA (29-sep-2026)

**El círculo cerrado, medido** (corridas del despachador): el ganadero se rendía **dentro** del corral —

```
no consigue llegar a 613, 62, 574 desde … (ruta=1 nodos … alcanza=NO)   etiqueta="Eufemia (Ganadero) / Bajando lo del corral"
```

El planificador del juego **no cruza un portón de valla CERRADO**, y el portón solo se abría con el aldeano **ya pegado**
a él (2,6 bloques): si no hay ruta hasta el portón, **no llega a pedirlo**. Círculo cerrado: no sale porque está
cerrado, y no se abre porque no llega. Es la clase D del plan (`docs/aldea-cerebro.md`).

**EL ARREGLO**: cuando el ganadero **se queda sin ruta**, la aldea **le abre SU portón** antes de insistir
(`VillageErrands.abrirLaPuertaSiHaceFalta`), y **solo si el recado CRUZA la cerca**: si el aldeano y su recado están los
dos dentro, el portón se queda **cerrado** — así **no se escapan las gallinas**.
**Y OJO CON LA NIVEL DEL PUEBLO**: `nivel` vale `Integer.MIN_VALUE` hasta que lo resuelve `destinoDelTramo`, que va **después**, así
que hay que resolverla **antes** de buscar el portón (fue el fallo del primer intento: se buscaba con una altura falsa
y no se abría nada).

**MEDIDO Y RETIRADO (29-sep-2026, la misma tarde)**: 2 corridas dan **35 y 42** (media **38,5**) frente a **30,25**
(4 corridas) sin él. Mejora `Sacrificando un animal` (**2 y 2** frente a 3,75 de media) y `Yendo a la taberna` (**3**
frente a 7,25), pero **empeora las dos etiquetas del ganadero**: `Bajando lo del corral` **8 y 6** frente a **4**, y
`Recogiendo lo suyo` **8 y 6** frente a **4,5**. Explicación medida: abrirle el portón deja al ganadero **más activo**
(más recados intentados, más avisos). **Con 2 corridas no es concluyente**, pero la regla del proyecto manda: **lo que
no mejora la media se retira y se apunta**. El módulo y esta invariante se quedan; **el pendiente es rehacerlo POR
OFICIO** —el círculo cerrado del ganadero encerrado (`ruta=1 nodos … alcanza=NO`) es **real**; lo que no está medido es
que abrirle el portón a **todos** mejore nada.

> ✅ **CERRADO (comprobado el 9-oct-2026)**: se rehízo **por recado**, que es lo que pedía esta nota: `VillageErrands.abrirLaPuertaSiHaceFalta` ya **no lo llama nadie** y en su lugar va `VillageErrands.abrirLoQueCierreElPaso` en el punto único por el que caminan todos los goals (`VillageManager.caminarHacia` L5620, I169), que **solo abre la puerta que de verdad separa** al aldeano de su recado (y por eso **no** se abren las del corral). Se deja la nota porque cuenta el camino, pero no es trabajo pendiente.

### I154 · LAS TRES CLASES DE FALLO, ARREGLADAS **EN UN SOLO SITIO** (29-sep-2026)

Clasificando **todas** las rendiciones que el despachador destapó (I150) salieron **tres clases**, no doce problemas:

**(A) El destino de la faena NO ES UNA CASILLA DE PIE** — y es la más repetida:
`destino=farmland encima=wheat` (los **cultivos**), `destino=brewing_stand` (el soporte del clérigo),
`destino=dark_oak_fence encima=oak_pressure_plate` (una **mesa** de la taberna), `destino=oak_sapling` (el plantón de la
arboleda). El planificador devuelve `ruta=1 nodos … alcanza=NO` y el aldeano **empuja el obstáculo** hasta rendirse.
→ **ARREGLO CENTRAL**: en `VillageManager.caminarHacia` (por donde pasan **todos** los goals), si el destino no es
casilla de pie, se camina a la **casilla de pie más cercana**. El goal sigue midiendo contra **su** destino.

**(D) El aldeano METIDO dentro de un bloque**: `pies=dark_oak_fence cabeza=oak_pressure_plate` (metido en una mesa),
`pies=chest`, `pies=oak_stairs`, `suelo=furnace`… y con la **ruta viva** (`alcanza=SI`), así que se rendían sin culpa del
camino. Lo comprobaban solo el obrero, el leñador y el recolector.
→ **ARREGLO CENTRAL**: el **latido del pueblo** comprueba el encajamiento de **todos** los aldeanos
(`desatascarSiEstaEncajado`, con su freno de 200 ticks y su traza `estaba METIDO en …`). En las 4 corridas de medida
saltó **8, 14, 15 y 10 veces**.

**(B) La ruta SÍ alcanza y el goal se rinde igual** (`ruta=9/31/40 nodos … alcanza=SI`): el goal mide el atasco por
distancia **en línea recta** y con un bloque de altura no baja.
→ **ARREGLO**: el avance se mide **también por la ruta** (`avanzaPorLaRuta`, I139). Hecho en el obrero (I153); en los
demás, la clase (A) ya les quita la causa.

**MEDIDO (4 corridas contra 4, modo aldea, corrida entera)**: **41,5 → 30,25** de media;
`Bajando lo del corral` **35 → 16**, `Recogiendo lo suyo` **40 → 18**, `Yendo a la taberna` **35 → 29**,
`Yendo a la cocina` **14 → 12**, `Labro la huerta` **4 → 2**;
**y el pueblo trabaja igual**: pescador **9,5**, granja **797 → 759**, herrería **74,5 → 75**.
**Lo que subió**: `Sacrificando un animal` **6 → 15** (el ganadero; es I155) y `A por leña al almacén` **0 → 3**.

### I153 · **A UN HUECO NO SE CAMINA**: el obrero no persigue lo que no tiene casilla de pie (29-sep-2026)

**El fallo, medido** (corridas con el despachador encendido, `build/medida-tanda42.log`):

```
no consigue llegar a 563, 68, 568 desde 563, 64, 568
   (ruta=1 nodos … alcanza=NO; destino=stone_bricks encima=air)  etiqueta="Hipolito (Recolector) / Repuso piedra labrada"
```

El obrero **caminaba al propio hueco** cuando no encontraba casilla de pie desde la que reparar: el código caía a
`caminarHacia(villager, target)`. Y a un hueco —**aire que hay que rellenar**, o directamente **un bloque ya puesto**— el
planificador le da **ruta de un nodo**: empujaba el muro hasta rendirse. Medido: **30 rendiciones de `Repuso losa`** en
una sola corrida.
Y el otro caso, también medido: `ruta=2 nodos … alcanza=SI` con **un bloque de diferencia de altura**
(`566, 63, 567` desde `566, 64, 567`) se rendía igual, porque la distancia **en línea recta** no bajaba aunque fuera
andando su camino.

**EL ARREGLO (patrón del nivel 3)**:
1. **Sin casilla desde la que reparar, NO SE PERSIGUE**: el hueco se **aparca** (`saltados`) y el obrero busca otro.
   No se pierde ni un tick empujando.
2. **El avance se mide también por la RUTA** (`avanzaPorLaRuta`, I139), no solo por la recta.

**Juez**: `Repuso*` con `destino=<bloque>` a **0** y el total sin subir respecto al mismo modo de arnés.
**Ojo con lo que NO se puede medir aquí**: en el mundo del arnés **no hay agujeros que reparar** (`El obrero repuso` = 0
en las 4 corridas de referencia), así que su trabajo allí es perseguir celdas del plano inalcanzables; que siga
reparando cuando de verdad hay un cráter queda **verificado por construcción** (solo se salta huecos sin casilla de pie
a menos del alcance, que son irreparables andando: medido, ruta de un nodo).

> ⚠️ **NO HAY I151** (comprobado el 9-oct-2026): el número se salta de I150 a I152. Cuatro comentarios del código
> citaban `(I151)` como «el plan del cerebro propio de la aldea» y esa invariante **no existe** ✗; la cita se ha
> quitado y el plan está donde tiene que estar: **`docs/aldea-cerebro.md`** (fases 1-5, con lo medido y lo
> retirado). Si alguien vuelve a necesitar un número para el plan, **se escribe la invariante**, no se cita una que
> no existe.

### I152 · LA CASILLA DEL ENTRENAMIENTO, **A LA NIVEL DEL PUEBLO Y CON RUTA VALIDADA** (29-sep-2026)

**El fallo, medido** (`build/medida-tanda41.log`): **todas** las rendiciones de los guardias eran la misma —

```
no consigue llegar a 545, 64, 589 desde 546, 62, 589
   (ruta=1 nodos … alcanza=NO; destino=air encima=air)   cerebro=545, 64, 589
```

El guardia anda a **y=62** y le mandaban a **y=64**: la casilla estaba **dos bloques por encima** (encima de la
estructura de la diana). Pasa cualquier prueba **local** (`sePuedeEstar`: aire, aire encima, suelo firme) y está
**aislada**: no hay ruta hasta ella. El código cogía candidatas y se quedaba con una **por cercanía, sin comprobar
nunca si se podía llegar** — y con el despachador encendido eso son **12 rendiciones por corrida**.

**EL ARREGLO (patrón del nivel 3: candidatas + contrato + validación)**:
1. **La casilla tiene que estar A LA NIVEL DEL PUEBLO** del pueblo.
2. **Y tiene que haber RUTA que la alcance** (`hayRutaQueAlcanza`), preguntada **solo si el guardia está a menos de 48
   bloques** (más lejos, la región de búsqueda del juego no da ruta y el tirón es el que lo lleva — I145).
3. **Si ninguna candidata se alcanza, NO SE ENTRENA**: el guardia vuelve a la ronda.

**MEDIDO, con los DOS jueces** (4 corridas del modo del minero + 2 del **modo aldea**):
- `Yendo a entrenar` **0 · 0 · 0 · 0** y `no llego a la diana` **0**, con el total en **22 · 41 · 33 · 36** (la
  referencia: 13 · 72 · 19 · 40 → **sin regresión**);
- **y siguen entrenando**: el censo `ENTRENO` del arnés da **392 y 278 muestras** con el contador subiendo de **0 a
  1017-1241** (y 630 en la otra), entrenando en **y=62**, el nivel del pueblo ✓.

### I150 · UN SOLO JEFE PARA EL RUMBO — y **sostenerlo a ciegas empeora** (29-sep-2026)

El aldeano tiene **dos voces** que le dicen a dónde ir: el **goal del mod** (el trabajo) y **el cerebro del propio
juego**, que tiene sus paseos y su «anda hacia donde miras» (`SetWalkTargetFromLookTarget`) y escribe **el mismo**
`WALK_TARGET`. Cuando el paseo escribe después, le **roba el rumbo** al trabajo: el aldeano se va a la plaza mientras su
goal cree que va a la taberna, el goal ve que no se acerca y **se rinde**.

**MEDIDO** (`build/medida-tanda24.log`): de **57.663 recados** pedidos, **11.039** tenían el rumbo pisado — **el 19 %**.
El aviso de rendición lo decía ya desde antes: los de la taberna traían `cerebro=566,64,566` (la plaza) o `cerebro=-`.

**EL MECANISMO** (`VillageManager`): `caminarHaciaSostenido` apunta el **recado** (destino, velocidad, plazo de 3 s y
una marca de «sostener») en los datos del aldeano, y `sostenerElRumbo` (cada 5 ticks) le **devuelve el rumbo** si el
cerebro se lo ha pisado. **SIN tocar su contador de atasco** y con el recado **caducando solo** si el goal deja de
pedirlo.

**Y LO QUE NO HAY QUE HACER, medido** (tres corridas, misma ventana 2.000–12.000, misma referencia de **7**):

| variante | ventana |
|---|---|
| sostener **todos** los recados (a ciegas) | **16** |
| sostener solo si **hay camino que alcanza** | **22** |
| sostener **solo la taberna** (lo que queda) | **15** ← su etiqueta baja **3 → 0** y solo hubo **11 rumbos sostenidos** |

**La lección**: devolverle el rumbo a un recado **sin camino** es obligar al aldeano a reintentar lo que **no puede**,
en vez de rendirse e irse: el que se dispara es el **ganadero** (2+2 → 5+5 → 7+7). Es decir: **el ladrón del rumbo a
veces es la cura**, y el problema real de esos recados no es la navegación sino **que se eligen destinos que no se
pueden terminar**.

**Y LA LECCIÓN DE MÉTODO, que costó la tarde entera**: la ventana **varía muchísimo entre corridas del mismo código**
(**7** y **15** con comportamiento casi idéntico — 11 eventos no explican 8 rendiciones). Juzgar cada intento con **una**
corrida, como hice, **no distingue un tropiezo de un bucle ni de ruido**: hace falta la **media de 3-4** corridas por
configuración, que es lo que ya está escrito en `PENDIENTE` §8 y lo que la comparación de medias (tandas 27-32) está
midiendo.

**Y LA COMPARACIÓN DE MEDIAS, HECHA** (4 corridas por configuración, misma copia del mundo, mismos ajustes del arnés,
misma ventana 2.000–12.000):

| configuración | corridas | **media** |
|---|---|---|
| **A · con el rumbo sostenido** (solo la taberna) | 15 · 21 · 7 · 27 | **17,5** |
| **B · sin sostenerlo** (el código de antes) | 7 · 10 · 6 · 18 | **10,25** |

**Con la media, el veredicto es claro y es el contrario del que quería: sostener el rumbo es un 70 % PEOR.** Y fíjate en
un detalle que la media destapa y que las corridas sueltas escondían: en la tanda 29 la etiqueta de la **propia
taberna** volvió con **6** — el arreglo ni siquiera arreglaba de forma consistente lo suyo. **RETIRADO** (los dos
ficheros vuelven al estado anterior), y el instrumento (`RUMBO: N recados, M sostenidos`) queda documentado porque fue
lo que dio el dato que faltaba: **el cerebro le pisa el rumbo al goal en el 19 % de los recados**.

**LO QUE ESTO ENSEÑA PARA EL SIGUIENTE INTENTO**: el ladrón del rumbo **no es el culpable**; el culpable es **elegir
recados que no se pueden terminar** (el ganadero yendo a por cosas dentro/detrás de la valla doble del corral). Por ahí
va el siguiente paso, y esta vez **con medias de 4 corridas y no con una**.

### I139 · EL ATASCO SE MIDE POR EL **AVANCE POR LA RUTA** (y el que va a por un objeto, por una CASILLA DE PIE)

Los dos atascos sueltos que quedaban en el pueblo, **medidos con el desglose por etiquetas** y arreglados los dos.

**1) LA RONDA DEL GUARDIA NO ES UN ATASCO (pero se rendía).** El contador de atasco miraba **solo la distancia en
línea recta** (`if (distancia < mejorDistancia - 0.5D)`), y la ronda es un **círculo**: en un rodeo la recta **sube**
aunque el guardia vaya bien por su camino. MEDIDO el 27-sep-2026 en los dos logs de la sesión: cinco guardias rendidos
con **`ruta=16-32 nodos … alcanza=SI`** y `nav=[… alcanza]`, o sea **con camino y andando** — un destino a 20 bloques
con una ruta de **30 nodos** (`Ubaldo / Patrullando el corral`). El arreglo: además de acercarse, cuenta como progreso
**consumir nodos de la ruta viva** (el nodo que persigue cambia), y **solo dentro de la MISMA ruta**: si el
planificador la ha vuelto a calcular (objeto `Path` nuevo) **no** cuenta, porque si no un guardia empujando una pared
—que recalcula cada pocos ticks— se resetearía el contador solo y no se rendiría nunca (el bucle de I3 que este
contador evita). MEDIDO: avisos de guardia patrullando **9 → 0** (`build/medida-guardia-ruta.log` contra
`build/medida-balsa-final.log`).

**2) AL OBJETO CAÍDO SE VA POR UNA CASILLA DE PIE.** Los que se rendían eran los goals que van a **recoger objetos**
(`VillagerCollectGoal` el recolector, `VillagerPickupGoal` los oficios, `VillagerAnimalFarmGoal` el ganadero,
`VillagerFarmGoal` el granjero) caminando a **`objetivo.blockPosition()`**: la celda **cruda** donde está el objeto. Y
lo que se cae puede quedar **encima de algo que no se pisa**, así que el planificador **no da ruta** hasta ahí. MEDIDO
el 27-sep-2026 (avisos del log):

| aviso | el objeto estaba sobre… |
|---|---|
| `Vicenta (Ganadero) / Recogiendo el corral` (x4) | la **mesa de la taberna** (`516,64,639`, `air` con `oak_planks` encima) y una **valla** (`513,63,640`, `destino=oak_fence`) |
| `Valeriano / Hipolito (Granjero) / Guardando lo suyo` | **dentro** del parcela, con `pies=farmland cabeza=wheat` (`ruta=1 nodos … alcanza=NO`) |
| `Filomena (Recolector) / Yendo a la taberna` | la mesa otra vez (`ruta=41 nodos … alcanza=NO`) |

Es la **misma regla de I114/I131** (se camina a una **casilla de pie**), aplicada a los cuatro goals, y además se les
llama a **`VillageManager.desatascarSiEstaEncajado`** antes de contar atasco (el ayudante que ya usaba el leñador desde
I122: el granjero con los pies **dentro de la farmland** no tiene ruta y se rendía por un atasco que no era suyo).

**3) Y LA RAÍZ DE LOS DOS ÚLTIMOS: `esCeldaDePie` NO DEJABA PISAR UN CULTIVO.** La regla pedía `isAir()` **a los pies**,
y un parcela tiene trigo o zanahorias **en la celda de los pies**: o sea que **no había ni una casilla de pie dentro del
parcela** — y un aldeano **sí anda por encima de los cultivos** (es lo que hace al cosechar; el planificador les da esos
nodos por buenos). Consecuencia medida: el granjero hundido en la farmland **no tenía a dónde salir** (ni
`desatascarSiEstaEncajado` encontraba casilla) y el que va a por un objeto caído **sobre el trigo**
(`destino=farmland encima=wheat`) no tenía casilla de pie cerca. Arreglo: `sePisaALosPies` = **aire + los cultivos**
(trigo, zanahorias, patatas, betabel, los tallos) **+ la hierba** (corta, alta, helecho). **NO** entra la **farmland**:
es el SUELO (sólido) y darla por pisable sería declarar bueno justo al aldeano hundido que hay que sacar.
Y la **misma regla** se le puso a `casillaPisableCercaDe` (la que usa el desatasco para elegir a dónde sacarlo): pedía
`isAir()` y **devolvía `null` dentro de un parcela** — medido: 14 desatascos reales en una corrida (puertas y vallas) y,
en cambio, un granjero hundido en la farmland en **bucle de 7 avisos**, el mismo aldeano y la misma celda cada ~13 s
(justo por encima del freno de 200 ticks del desatasco). Con las dos reglas unificadas hay a dónde sacarlo.

**MEDIDO** (misma partida; datos crudos en `tools/arnes/medidas-atascos-sueltos.txt`). Corrida buena:
`build/medida-s7-final.log`, 15.040 ticks — **5 avisos de rendición contra 18** de la referencia:

| criterio | antes (`medida-balsa-final`) | después (`medida-s7-final`) |
|---|---|---|
| `Patrullando el corral` / `Patrullando la aldea` | **9** avisos | **2** |
| `Recogiendo el corral` (el ganadero) | 4 | **0** |
| `Guardando lo suyo` (los oficios que recogen) | 5 | **0** |
| `Yendo a la taberna` (el recolector yendo a la mesa) | 1-2 | **0** |
| el granjero hundido en la farmland, en bucle | **7** avisos del mismo aldeano | **1** |
| **la tasa del pueblo** (I135, ventana 2.000-12.000) | 0,50-0,60 | **0,30** |

**Lo que NO queda a cero, y con su número** (corrida buena `medida-s7-final.log`, 5 avisos en 15.040 ticks; y
`medida-s8.log`, 10 avisos en 18.480):
- **los viajes largos sin tirón** (el que más pesa: **5** avisos del mismo aldeano, `Filomena (Recolector) / Saliendo
  de la huerta`): va al **almacén** desde la huerta —**70+ bloques**— y el planificador **no llega**
  (`ruta=38 nodos hasta 481,63,676 alcanza=NO`). Arreglo que toca: el **tirón** intermedio que ya usan el leñador y el
  minero (`VillageManager.tironHacia`), aplicado a los viajes del recolector al almacén;
- **el destino que es mobiliario** (2 avisos): el ganadero a una **valla** (`513,63,640`) y el recolector a **la campana
  del kiosco** (`470,63,646`, `stone_bricks` con `bell` encima): el punto de apoyo que devuelve el pueblo **no es una
  celda que se pise** y hay goals que caminan a él **crudo** → la regla de I114/I131, pero en el **destino de la faena**;
- **el hundimiento en la farmland** (1 aviso): el bucle desaparece (**46 desatascos reales** en una corrida, 40 de
  ellos de **puertas**) pero el aldeano **vuelve a meterse**: falta registrar el Y exacto y el movimiento anterior.

**Y EL AVISO DE RENDICIÓN, CUANDO EL CEREBRO VA A OTRA PARTE.** Los 2 avisos de guardia patrullando de la corrida
buena tenían `cerebro=` apuntando a un sitio **distinto** del `destino=` (I125: el paseo o el goal de los portones le
pisan el rumbo): el guardia **salta el puesto y sigue la ronda** —que es lo correcto— pero se contaba como
«rendición», y eso **ensuciaba el instrumento** de la tasa (I135 cuenta rendiciones). Arreglo: solo se apunta el punto
como fallido y se escribe el aviso **si el cerebro va de verdad al destino** (`elCerebroVaA`). **MEDIDO**:
`Patrullando` **9 → 0** (`medida-s8.log`).

**Y DOS LECCIONES DE MÉTODO de esta cadena**: (1) una corrida intermedia **pareció una regresión** (11 avisos) y era el
instrumento diciendo la verdad —el desatasco disparaba (**14** desatascos reales) pero **no tenía a dónde sacarlo**—;
sin el desglose por etiqueta y sin el aviso `estaba METIDO en … lo saco a …` no se habría visto. Y (2) **la tasa
oscila** (0,30 · 0,40 · 0,60 en corridas comparables), que es exactamente lo que dice I135: la prueba de un arreglo es
**su etiqueta**, no el total.

## 2. Lista de consecuencias (obligatoria en cada cambio)Antes de escribir el commit, para CADA valor, bloque, contador o comportamiento que toco:


1. **¿Quién más LEE lo que cambio?** Buscar todos los usos (`grep`) y revisarlos uno a uno. *(Fallo real: cambié el
   sentido de `stuckTicks` y no miré los tres `canContinueToUse` que lo leen → granjero, recolector y obrero
   ciclados.)*
2. **¿Depende de una ALTURA?** ¿Es el nivel del pueblo (I1)? ¿Y si el centro/base trae otra Y?
3. **¿Cambia el estado del mundo ya guardado?** → migración (I7) y cómo se repara una aldea que ya existe.
4. **¿Corre en el latido o en un goal repetido?** → ¿es idempotente? (I6) ¿puede destruir un contenedor? ¿puede
   dejar objetos tirados?
5. **¿Rompe el plano o la reparación?** (I8)
6. **¿Cliente o servidor?** ¿Hay que renderizar o sincronizar algo? ¿Es código solo-cliente? (la etiqueta de dos
   líneas necesitó un `RenderNameTagEvent` en el cliente porque `Font.drawInBatch` no parte líneas).
7. **¿Rendimiento?** ¿Escaneos por tick? ¿Cuántas columnas/bloques por pasada? ¿Se puede cachear?
8. **Casos raros** (mirar los que ya nos han mordido): aldea **sobre agua** (islita), bioma **frío** (agua que se
   congela), **montaña** (recorte y minerales), **cueva/barranca** debajo (agujeros), aldea **vieja** (layout
   antiguo), aldea **caída** (ruinas), **chunk descargado**, **jugador ausente** (¡un reloj que corre sin él puede
   perder una aldea entera: ver **I86**!), aldeas a **200 bloques** entre sí.
9. **¿Cómo lo COMPRUEBO?** Guardado (bloques y entidades reales), log del juego, o lint. Si no puedo comprobarlo,
   **decirlo claramente** en vez de dar por hecho que funciona.
10. **¿Afecta a lo que el jugador YA tiene?** Aldeas existentes, inventarios, cofres, granjas sembradas.
11. **¿Alguien CUENTA aldeanos?** (salud de la aldea, qué oficios quedan vivos, raciones repartidas). El radio de
    conteo tiene que **cubrir hasta donde llegan los goals**, no el muro: el leñador trabaja hasta `muro + 40` (76) y
    con el radio viejo (`muro + 28` = 64) un leñador talando a 70 bloques **no contaba** y la aldea le reponía un
    **duplicado** creyendo que se le había muerto el recolector. Es el mismo error que I1, pero en horizontal.

---

## 3. Herramientas

| Herramienta | Para qué |
|---|---|
| `python tools/lint_aldea.py --strict` | Vigila I1-I12 en el código. Puerta antes de commitear. |
| `tools/arnes/GuardHarness.java` (**versionada**, ver `tools/arnes/LEEME.md`) | **Arnés de la aldea en un servidor headless**: copia la partida a `run/world`, fuerza los chunks, mete un jugador de pega y deja correr el **latido de verdad** (`VillageManager.manageNearby`), volcando en el log lo que hace la guardia cada segundo. Es lo que midió I32/I33 (la valla del corral) sin jugar. |
| `build/inventario.py` | Inventario de estructuras de una aldea en el guardado (qué edificios hay y dónde). |
| `build/taberna_subida.py` | **¿Se sube la escalera del desván?**: aplica la regla del `maxUpStep` del juego (I26) a cada escalón, contra el guardado, sin jugar; y compara la regla vieja (2 celdas) con la nueva (3). |
| `build/barraca_subida.py` | **¿Se sube la escalera de la barraca?** (I30, la otra mitad de I26): aplica la regla del `maxUpStep` a cada escalón **y** comprueba la **entrada** (el lado bajo), la **salida** (a la altura del suelo del dormitorio) y las **8 camas**, antes y después de simular el reparador de la migración 59 **celda a celda**. `todas` = aldeas 0, 1 y 2 de una pasada. |
| `build/barraca_dump.py` | **La barraca entera, capa a capa**: cuenta escalones (con su Y y su `facing`), camas, mobiliario, el forjado (huecos) y la vertical de cada escalón. |
| `build/barraca_mesa.py` | **Puestos de trabajo de aldeano** (I31): los barre **bloque a bloque** en las tres aldeas del guardado, con sus coordenadas, y dice qué hay en la celda de la mesa de cartografía de la barraca y qué dice el **plano** de ella. |
| `build/barraca_mesa_repara.py` | **El reparador de la migración 60** (la mesa de cartografía → la paca del maniquí), **celda a celda** y con la idempotencia: antes/después de la celda, el maniquí completo y que no quede ningún puesto de trabajo en la barraca. |
| `build/barraca_diana.py` | **Las tres dianas de la barraca y el ORDEN de colocación** (migración 61): **transcribe el constructor** celda a celda y **escribe cualquier celda escrita dos veces con bloques distintos** ("lo que va después gana"), además de simular el reparador de la diana (celda nueva libre en las tres aldeas, idempotencia, la celda vieja del arca sin tocar) y contar las dianas del **mundo** y del **plano**. |
| `build/huertadiag.py`, `build/huerta_simula.py` | **Parcelas**: qué dice el plano y qué hay en el mundo celda por celda (qué calvas faltan en el plano) y qué celdas repondría el obrero / labraría el granjero (I25). |
| `build/granjaestado.py`, `build/farmdiag.py`, `build/columnas.py`, `build/perfilcol.py` | Estado de la granja (cultivos, edades, cotas) y columnas crudas. |
| `build/items.py`, `build/contenedores.py` | Objetos en el suelo por tipo y contenido de cofres/despensa/almacén. |
| `build/combustible_aldea.py` | **Los aparatos que queman y la madera del almacén** (I41/I42): barre el guardado y lista ahumador, hornos, hogar y soporte de pociones con sus coordenadas, más el contenido de los cofres con la madera separada (`COMBUSTIBLE`). |
| `build/cama_toolsmith.py` | **¿Por qué una cama no se puede usar?** (I43): imprime la rejilla de bloques alrededor de una cama en las capas que se pisan, que es lo que delata el muro o el mobiliario que impide ponerse a ≤2,0 para acostarse. |
| `build/mapa_cama.py` | **Mapa compacto de una zona del guardado** (una letra por bloque, con camas, vallas, compuertas, muros y suelos): es lo que enseñó la habitación tapiada del herrero. Ojo: los símbolos son de una letra (`O` = oak door **no** "abierta": para el estado, leer las propiedades). |
| `build/faroles_hanging.py` | **Faroles sin apoyo de verdad** (I14): mira la propiedad `hanging` contra su dirección, que es lo que **no** mira la auditoría de Python (una valla debajo vale para un farol *posado*, no para uno *colgado*; la de Java sí lo mira desde la migración 55). Dice qué reparador arregla cada uno. |
| `build/kiosco_dump.py` | **El kiosco entero, capa a capa** (I28): cuenta los bloques por capa, imprime la huella de `nivel del pueblo-2` a `nivel del pueblo+7` y localiza la **campana**, el **farol** y el **beacon** con sus propiedades (dónde están y en qué celda relativa al centro). |
| `build/aldeanos.py`, `build/aldeanos.py` | Aldeanos: profesión, inventario, posición (carpeta `entities/`). |
| `build/herreria.py`, `build/huecos_ore.py`, `build/solares*.py` | Herrería, huecos y minerales flotantes, solares libres. |
| `build/plantillas*.py`, `build/paleta.py` | Plantillas del juego: tamaños, puertas y qué bloques traen. |
| `tools/audita_aldea.py` (**versionada**) | **Auditoría de las aldeas enteras**: faroles y vallas flotando, cofres tapados, puertas incompletas, camas sueltas y **portones con el hueco tapado** (I54). Lee las PROPIEDADES de los bloques y saca las aldeas del guardado (índice, centro y nivel del pueblo): `--aldea N`, `--caidas`, `--resumen`, `--centro X Z --nivel del pueblo N`. |
| `tools/arnes/ruta_atasco.py` (**versionada**) | **¿HAY RUTA de pie entre dos celdas?** Recorrido en anchura sobre los bloques del guardado con la regla de *casilla de pie* (aire a los pies y a la cabeza, suelo firme debajo), movimientos a los 4 lados y **±1 de altura**: dice `HAY RUTA: N pasos` con el camino entero, o hasta dónde llega. **Es la herramienta que decidió I112** (del atasco `527,63,672` al almacén `517,63,666` hay ruta, pero son 68 pasos y **empieza yendo al lado contrario**). |
| `tools/arnes/portones_del_muro.py` (**versionada**) | **Los cuatro portones cardinales del muro**: aplica `esCeldaDePie` a la **casilla de paso de dentro y de fuera** de cada uno (a el nivel del pueblo del pueblo) y dice `pisable=SI/NO` con los bloques que hay. Es lo que comprueba que la regla de I112 tiene a dónde mandar al aldeano. |
| `build/aldeanos_todos.py` (ignorado) | **TODAS las entidades "villager" de un radio del guardado**, con su id real (`villager` **y** `zombie_villager`), sus `CustomName` (la etiqueta de dos líneas), su oficio, su cama y su **UUID formateado**. Es lo que distinguió "aldeano sin cama" de "cría sin cama" y de "aldeano-zombi dentro del recinto" (3b.61). |
| `build/plantilla_casa.py` (ignorado) | **La plantilla del juego, capa a capa**: lee los `.nbt` de `village/plains/houses/*` del jar del cliente (van comprimidos con gzip) y vuelca tamaño y vista de planta. Es lo que dice si un hueco de una casa "viene del juego" o lo perdió el mundo (3b.65/I50). |
| `build/plano_celda.py` (ignorado) | **El PLANO de la aldea del `devilrpg_villages.dat`**: saca `Blueprints -> [Index, Palette, Pos(long[]), State(int[])]` y contesta si una celda está en el plano (y con qué bloque) y qué dicen sus vecinas. Es lo que demostró que el hueco de la pared **no estaba en el plano** y por eso el obrero no lo reponía (3b.65/I50). |
| `build/casa_hueco.py` (ignorado) | **Vista de planta de una zona del guardado** (x/y/z por capas, con códigos por bloque) alrededor de la casa que señaló el jugador: así se ven el hueco de la pared, la puerta, la ventana y el cofre de al lado. |
| `build/huerta_items.py` (ignorado) | **Lo que hay tirado y cómo están los parcelas**: cuenta las entidades de objeto del recinto por tipo (con edad y posición y si están dentro de un parcela) y vuelca los tres parcelas capa a capa. Es la medida de partida de 3b.66/I51. |
| `build/cocina_medida.py` (ignorado) | **¿Desde DÓNDE cocinaba el cocinero?**: del log del arnés coge, para cada `N pieza(s) cocinadas`, la muestra `COCINERO pos=…` **inmediatamente anterior** (con `dentroDeLaTaberna`, `VEelAhumador`, `dCasilla`, `dAhumador` y la etiqueta). Es la medida de 3b.63/I48. |
| `build/hambre_medida.py` (ignorado) | **La comida de la aldea y el reloj de cada aldeano** (I52): la `Food` y el `StarvingSince` de cada asentamiento, el `gameTime` del guardado y la marca `DevilRpgUltimaComida` de **cada** aldeano con su oficio, su posición y los minutos que lleva sin comer. Es lo que distingue "la despensa está vacía" de "este aldeano no ha comido" —y lo que enseñó que las **crías** viven con la marca del día que nacieron hasta que crecen. |
| `build/huerta_vacias.py` (ignorado) | **Las celdas del parcela que no tienen nada** (I53): vuelca los tres parcelas **celda a celda** (cultivo con su edad, tierra vacía, calva, acequia) con un mapa de una letra por celda y cuenta las que están `farmland` con el hueco de arriba libre. |
| `build/portones_farol.py`, `build/anexo_porton.py` (ignorados) | **El hueco de los portones y el farol que lo tapa** (I54): volcan los 14 portones de las tres aldeas (los 12 de los parcelas, el del corral y el del gallinero), miran las **seis celdas** por las que se cruza cada uno (la hoja y las dos de al lado, en las dos capas) y dicen qué hay en ellas **y qué pide el PLANO**; `anexo_porton.py` pinta además el corral y sus dos portones capa a capa. |
| `build/aldeanos_equipo.py` (ignorado) | **Cada aldeano con su equipo**: su etiqueta (nombre + actividad), oficio, posición, **si está durmiendo**, su **cama** (`HOME`), su destino, **todo su inventario** y las marcas del mod; y el **contenido de los cofres** de la zona (donde el herrero deja lo que forja). Es la medida de I55/I56/I57 (la cama de otra planta, la armadura que no se fabrica, la espada que se queda en el cofre). |
| `build/obras_pendientes.py` (ignorado) | **Las obras pendientes de una aldea** (I60): recorre el **plano** celda a celda y lo compara con el mundo (con la regla de `necesitaReparacion`), dice cuántas celdas están pendientes, de qué bloque, a qué distancia del centro y a qué **altura sobre el nivel del pueblo** (para ver lo que se sale de la banda del obrero), y lista los aldeanos marcados como **obrero**. Es lo que demostró que la muralla dañada **no estaba en el plano**. |
| `build/almacen_mapa.py` (ignorado) | **El almacén, capa a capa** (I95): vuelca los bloques de su recuadro a las capas de el nivel del pueblo, encima y debajo, y enseña los bloques clave (el punto de apoyo, los cofres, los postes). Es lo que midió que el suelo estaba **en el nivel del pueblo** (un escalón de 1,0) con el césped del pueblo en `nivel del pueblo - 1`. |
| `build/gallinero_medida.py` (ignorado) | **¿Se alcanza lo que cae en el corralillo sin entrar en él?** (I96/I97): aplica **la misma cuenta que el goal** (distancia 3D de los pies del aldeano al centro de la celda del objeto) a **cada** celda del gallinero, con los dos alcances (el viejo y el nuevo), y cuenta las gallinas que tiene el portón pegadas. Es lo que midió que con 1,8 **no se alcanzaba ninguna** celda desde fuera y que con 3,5 se alcanzan **todas**. |
| `build/diag_ganadero.py`, `build/marcas_aldeano.py` (ignorados) | **El ganadero y sus marcas**: los animales y los objetos del corral con su edad, y el NBT **crudo** de un aldeano (dónde vive `DevilRpgPuntoFallido` y qué vale). Es lo que enseñó que el ganadero tenía **4 huevos** en el inventario y el punto del almacén **aparcado**. |

Los scripts de `build/` no se versionan (está en `.gitignore`): son de lectura del guardado del jugador. Las
herramientas que sí merecen sobrevivir están **versionadas en `tools/`** (ver `tools/README.md`): `lint_aldea.py`,
`audita_aldea.py`, `nbtdump.py`, `finduuid.py` y `recover/NbtTool.java`. `build/nbtdump.py` es un **puente** al de
`tools/`, para que los ~100 scripts sueltos de `build/` sigan funcionando con **una sola copia** del lector.

Los goals de las etapas B-E (`VillagerAnimalFarmGoal`, `VillagerCookGoal`, `VillagerGuardGoal`,
`VillagerLumberjackGoal`, `VillagerSmithGoal`) están **dentro** del lint desde la etapa E: antes solo se vigilaban
los tres goals viejos, y son justo los que más caminan por el pueblo (I3, I6). Una excepción **justificada** se marca
en la propia línea o en las dos anteriores con `// lint:ok <clave> porque ...`: así se calla un aviso legítimo sin
apagar la regla para el resto del archivo.

### I182 · **EL CIMIENTO, TAMBIÉN AL CONSTRUIR LA ALDEA** (30-sep-2026, sesión de la noche)

**Lo reportó el jugador**: *«todavía la parte de abajo de la aldea está hueco. Hay un boquete cerca de una de las
parcelas donde se ve lo hueco»*. Y **la causa estaba en su propio registro** ✗, que enseñaba **dos** aldeas: la
**migrada** con `CIMIENTO … puestos 73612 bloques solidos` ✓ y la **nueva** (`566, 65, 598`) con
`tapados 28 bloques de huecos del suelo` y **ninguna** línea de cimiento ✗.

**La causa**: `afianzarElSuelo` **solo** se llamaba desde el camino de **reparación** (aldeas migradas), así que
una aldea **recién generada nacía sin cimiento** y su fondo quedaba hueco. Y explica por qué mi arnés decía
«arreglado» mientras el jugador lo veía roto: **el arnés mide sobre su guardado viejo, que sí migra** y por tanto
**siempre** pasaba por el cimiento ✗. Es un modo de fallo del método, no del código: *lo que solo se prueba en el
camino de la migración no está probado para una partida nueva*.

**ARREGLO** (tres piezas, y las tres hacen falta):
1. El cimiento **al final del terreno** de la construcción (`limpiarTerrenoYConstruir`, junto al sellador de huecos).
2. **Otra vez al final de `generate`**, porque **la mina se cava después** y **vuelve a excavar** lo rellenado: es
   exactamente el problema de orden que ya hubo que arreglar en la reparación ✗.
3. **Trazado 81**, para que las aldeas **ya generadas** pasen **una vez** por la reparación y reciban el cimiento
   también (si no, la partida del jugador —trazado 80— se quedaba con el boquete para siempre).

**MEDIDO**: en cada corrida salen las **dos** líneas `CIMIENTO … puestos 11200` y `… 11188 bloques solidos` ✓, y la
reparación del trazado 81 se ve una vez (`REPARADA … quitados 5499 bloques de restos…`) ✓.

### I183 · **LOS NOMBRES, TAMBIÉN EN EL ASEDIO** (30-sep-2026)

**Lo reportó el jugador**: *«¿por qué no aparece arriba el nombre y profesión de los aldeanos arriba de su cabeza?»*

**El dato, primero, porque importa**: la puerta que lo impedía **no la puse yo**. El nombrado (y con él la **marca**
`DEL_PUEBLO_TAG`, que es lo que da derecho a la etiqueta) vive dentro de `tickVillageLife`, y esa función **solo corre
con la aldea EN PAZ** (`!isUnderAttack` y **sin enemigos dentro**); esa condición es del **12-sep-2026** (`b4d04af`,
`34a0ee9`), tres semanas antes de esta sesión. Y una aldea **nueva nace con su asedio inicial** ✗, así que se quedaba
**sin nombres y sin etiquetas** hasta ganarlo.

**PERO UNA PARTE SÍ ERA MÍA, y por eso esta invariante existe**: al hacer a los asaltantes **rápidos** (I165) y **que
vayan a por los aldeanos**, ese asedio **puede durar mucho más** ✗, y con él la aldea se queda «sin vida». No miré
**qué dependía de estar en paz** antes de tocar a los zombis.

**ARREGLO**: `nombrarLaGenteDelPueblo` (marca + reparto de nombre, **idempotente**, cada 10 s) se llama **también con
asedio**, en el mismo sitio donde ya se reparten **las camas** — y el propio código tenía escrito el criterio:
*«Un aldeano sin cama tiene que recibirla también —y sobre todo— la noche del asedio»*. **El nombre no es un
privilegio de la paz.**

**VERIFICADO** (leyendo el código, no por el modelo): los únicos que leen la marca son la **etiqueta** (`esDelPueblo`
en `etiqueta`/`refrescarEtiquetas`, justo lo que se quiere arreglar) y la **interacción del clérigo**
(`CommonForgeInteractionEventSubscriber`) → ponerla antes **no rompe nada, lo arregla** ✓. Y los nombres se reparten:
en los registros salen `etiqueta=Bartolo (Herrero de armas)`, `etiqueta=Leocadia (Cocinero)` (242 líneas con nombre
y oficio en una corrida de 3 minutos).

### I184 · **EL BANCO TIENE QUE CERRAR EL SERVIDOR LIMPIAMENTE** (3-oct-2026) — invariante del INSTRUMENTO

Los dos bancos (`tanda-rapida.ps1`, `tanda-larga.ps1`) **mataban el servidor de golpe** (`Stop-Process`), así que el
mundo **no se guardaba**; y como el **trazado de la aldea se guarda en el mundo**, **cada corrida volvía a migrar**:
el pueblo se rehacía entero (`REPARADA` + dos `CIMIENTO`) y la medida se llenaba de avisos **que no eran del arnés sino
de la mudanza**: **5-7 por corrida de 3 minutos**, casi todos `Recogiendo el corral` ✗.

**ARREGLO**: el arnés lee `run\arnes-parar.txt` (una línea: el tick) y llama a `server.halt(false)`, que es **lo mismo
que hace `/stop`**: guarda el mundo y el proceso sale solo. Dos fallos por el camino, los dos medidos: (a) la primera
versión buscaba `build\arnes-parar.txt` **relativo**, y el servidor corre con el directorio del juego en `run/`, así
que apuntaba a `run\build\…` y **no lo encontraba nunca** (corrida 43: «no hubo cierre limpio», y el mundo sin
guardar); ahora mira `run\`, `build\` y `..\build\`. Y (b) el margen de ticks era muy justo y el servidor va con
retraso, así que ahora para al **85 %** del tiempo.

**MEDIDO, banco rápido**: corrida 45 **con** migración, cierre limpio, **7 avisos** ✗; corrida 46 **conservando el
mundo**, cierre limpio, **sin línea `REPARADA`** (el trazado 81 quedó guardado ✓) y **1 solo aviso** ✓. **Conclusión**:
los 5-7 avisos eran la mudanza, el pueblo asentado vuelve al mejor registro de la sesión y **no había regresión** de
I182/I183. **Lección de método**: un instrumento que no deja guardar el mundo convierte **cada medida** en una
**migración**, y luego uno se cree que el arreglo ha empeorado el pueblo.

### I185 · **EL ATRAPADO POR DEBAJO DE LA CALLE TAMBIÉN SE RESCATA** (3-oct-2026) — la ráfaga del minero

**Lo que se midió primero, y que cambia cómo se lee el residuo**: el residuo **no son tropiezos sueltos** ✗. El lote
largo del pueblo asentado dio **1 · 13 · 9 · 12** ✗ y, mirando **quién** fallaba, en **cada** corrida había **un solo
aldeano** con casi todos los avisos: **`Ximeno (Minero) / Volviendo a la caseta`, 9 de 13** ✗, siempre **desde el
mismo sitio** (`603, 76, 537`) y alternando **dos** destinos (`615, 79, 575` y `609, 78, 572`), con `alcanza=NO` y
`ANDADO 0.0`. Y comparando con **todos** los lotes guardados: el patrón es el de **siempre** —en docenas de corridas
viejas el dominante era `Eufemia (Ganadero)`, con 30, 50, 80 y hasta **238** avisos ✗—, así que un atrapado suelta
**ráfagas**, y la media de una tanda depende de **si le toca a uno**.

**La causa raíz era UNA línea** ✗, en el rescate de atrapados:

```java
|| villager.getY() <= cota + 0.6D)   // «por debajo de la calle = está en la calle» ✗
```

El minero estaba en la **zanja de la boca de su mina** (`603, 76, 537`), con la calle a **78** = **dos bloques por
debajo** → esa condición lo declaraba «en la calle» y **ninguna red lo rescataba** ✗. **Verificado en el terreno**: la
zanja es **idéntica en el guardado original del jugador** ✓ (misma ranura de 1×1 en `x=603`, mismo escalón en `y=77`),
así que **no la causó el cimiento de I182** ✓.

**ARREGLO**: la exención pasa a ser una **banda** alrededor de la calle —el medio escalón de las losas por arriba y
**un bloque** por abajo—, y quien esté **más abajo** que eso cuenta como atrapado como cualquier otro. El minero que
**trabaja** abajo no se ve afectado, y por dos razones: **se mueve** (su contador de quieto no llega a
`ATRAPADO_TICKS`) y además se exige que **no sepa volver** a la plaza (`canReach`). El aviso del rescate ya no dice
«dentro de una casa» (ahora también saca de zanjas).

**MEDIDO, mismo mundo asentado** (`-Conservar`): **antes 1 · 13 · 9 · 12** ✗ → **después 1 · 2 · 1** ✓ (media
**1,33** ✓) con el rescate disparando (2 y 1 veces por corrida: `estaba atascado (sin poder salir) en 520, 79, 594`).
El aviso que queda es **uno**: el minero bajando a su mina (`603, 75, 537` → `603, 61, 526`, ruta de 33 nodos), ya
**sin ráfaga** ✓.

### I186 · **ANTES DE CULPAR AL SITIO, MIRA SI EL QUE NO SE MUEVE ES EL ALDEANO** (3-oct-2026)

**El dato que lo decidió, sacado de las 4 corridas largas**: el aviso de rendición dice «no consigue llegar a X» y eso
se lee como «X es inalcanzable»… pero **el 100 % de los avisos traía `ANDADO` ≈ 0** ✗ (entre **0,0 y 0,8 bloques**),
**incluso cuando la ruta SÍ llegaba** (`alcanza=SI`, con `neto` de hasta 30 bloques). El aldeano **no andaba nada**.
Marcar el punto como fallido ahí es **una mentira que además arrastra**: aparca un sitio del pueblo que está perfecto.

**Y los dos relojes estaban mal ordenados** ✗: el recado se rinde a los **10 s** (`RECADO_PRESUPUESTO = 200`) y el goal
del oficio ronda los **16 s**, pero el rescate necesitaba **30 s** (`ATRAPADO_TICKS = 30 * 20`) — así que **el rescate
llegaba siempre tarde** y el aviso ya estaba escrito. Por eso el rescate solo cortaba **las repeticiones** (20 avisos →
1), no el **primero**.

**ARREGLO (tres piezas, todas del mismo embudo)**:
1. `marcarPuntoFallido` **no marca nada** si el aldeano está **atrapado** (`estaAtrapadoSinSalida`): quieto desde hace
   `ATRAPADO_TICKS_AVISO` = **4 s** en una celda **fuera de la banda de la calle**. De eso se encarga el rescate.
2. `ATRAPADO_TICKS` baja de **30 s a 12 s**, para que el rescate llegue **antes** de que el goal se rinda.
3. El libro de cuentas es el mismo del rescate (`ATRAPADOS`), que **solo apunta a quien está fuera de la calle**: al
   que anda por la calle no se le toca (ahí «quieto» puede ser legítimo: está trabajando en el sitio).

**MEDIDO, mismo mundo asentado, banco rápido**: **1 · 2 · 1** ✓ → **0 · 0 · 0** ✓✓ (media **0,0**, el mejor registro
de toda la sesión; el anterior mejor era **0 · 1 · 1 · 1**, media 0,75). **Y con el pueblo trabajando**: herrería
46-49, minero 7-9, guardia 397-480, pescador 1-2 por **3 minutos**.

**PERO SE DESTAPÓ OTRA COSA, y se dice aquí**: en las 4 corridas **largas** la **granja** rinde **16 · 15 · 15 · 5**
frente a la referencia de **40-57** ✗ (el resto de oficios está en rango: ganado 56-90 ✓, herrería 199-231 ✓,
pescador 7-9 ✓, cocina 4-24 ✓). **La causa, medida en el mismo registro**: `La aldea 0 pasa hambre: 2 boca(s) sin su
racion y **0 punto(s) en la despensa**` ✗ (4 veces), un granjero con **`puesto=SIN PUESTO`** ✗ y **39** líneas de
`El granjero: Trajo 8 del almacen a la despensa` ✗ (yendo al almacén en vez de cosechar). **No es la rendición: es la
despensa vacía y un granjero sin puesto.** Queda abierto, con nombre y coordenadas.

### I187 · **UN PUESTO, UN DUEÑO** (3-oct-2026) — el turno de composteros

**Lo medido, y hay que separarlo bien**: en las corridas 47-49 hay **exactamente 3 granjeros** ✓, cada uno con su
compostero (`991470fd`, `4d096c1c`, `05821ff2`, 102 muestras cada uno) y **todo sano** ✓. En la corrida **50** —la de
la aldea con **20 aldeanos**— aparecen **cuatro** ✗ y dos de ellos, `4d096c1c` (37 muestras) y `6b437808` (63),
**se turnan el MISMO compostero** (`535, 78, 600`) ✗, con uno de ellos en `SIN PUESTO` **48 muestras** ✗.

**La causa raíz, en el reclamo de estaciones** ✗: había un tercer paso —«no hay otra: la más cercana»— que cogía una
estación **ocupada** aunque fuera de otro, y el filtro que debía impedirlo (`deOtro`) solo mira a los aldeanos **que esa
pasada se han visto**: si el dueño no estaba en la lista (en su parcela, lejos, o el chunk sin cargar), el recién
llegado se llevaba el compostero y **los dos se creían dueños** ✓✓.

**ARREGLO**: fuera el paso 3. Quien no encuentra estación **libre** ni una ocupada **sin dueño** se queda sin puesto
**este latido** y lo reintenta en el siguiente (el latido es cada 10 s): es mejor que dos granjeros compartiendo
parcela. Los otros dos pasos se quedan igual (libre primero ✓, y la ocupada con **ticket perdido** después ✓, que es
lo que arregló I23).

**MEDIDO (banco rápido, mundo asentado)**: **0 · 1** ✓ — sin regresión en las rendiciones ✓. **Y la verificación del
turno necesita 20 minutos** (es un fenómeno de aldeas grandes y ventanas largas), así que la comprobación de la granja
va en la corrida larga posterior, no aquí.

**Y LO QUE NO ES UN FALLO, para no confundir**: la despensa a **0 puntos** con **20 aldeanos** no es que el mod
reparta pan de más ✗ — `darPanDeLaDespensa` **no da nada** si el barril no tiene pan ✓ y `feedVillagers` exige **cama
libre** ✓. El pueblo creció **antes** (cuando la despensa tenía 29 puntos y había **31 camas**) y ahora **20 bocas**
comen lo que dan **3 parcelas**: es la cuenta, no un descuido. Lo que **sí** era un fallo es el granjero de más
compartiendo puesto (I187), porque ese aldeano come y no produce.

### I188 · **EL RESCATE DEJA AL ALDEANO CERCA DE SU RECADO, Y A LA ALTURA DEL RECADO** (3-oct-2026)

**El efecto secundario, medido**: al aldeano atrapado se le bajaba **siempre a la plaza** ✗ y con eso su recado podía
quedar **a 50 bloques**. Corrida 59: **4 de los 6 avisos** eran del minero (`Eufemia (Minero) / Volviendo a la
caseta`, `neto 50`). Es el precio de una red que salva al aldeano pero lo deja **lejos de su faena**.

**PRIMER INTENTO, y falló por la altura** ✗ (corrida 64, y hay que dejarlo escrito): se buscó la casilla libre **cerca
del recado pero a la cota de la calle (78)**, y el recado del minero está en `603, 61, 526` —**el fondo de la mina**—,
así que a `y=78` no había ninguna casilla junto a él → **plan B: la plaza** ✗ → el minero otra vez a **41 bloques** de
su caseta y **10 de los 13 avisos** de aquella corrida eran suyos ✗.

**ARREGLO (definitivo)**: el rescate busca la casilla pisable **a la altura del propio recado** y, si ahí no hay, a la
de la calle, y solo entonces la plaza. Así al minero se le deja **en su mina** ✓ (que es donde estaba trabajando)
en vez de al otro lado del pueblo.

### I189 · **RETIRADA** (3-oct-2026, ronda 27): la mesa de la taberna **ya** se trataba bien

**Lo que creí medir** ✗: que el goal mandaba al aldeano **al centro de la mesa** (ladrillo) y de ahí los avisos de
`Yendo a la taberna` con `neto` 0,6-0,8, `alcanza=SI` y `ANDADO ≈ 0`. Cambié la elección de la mesa por la **casilla
pisable de al lado** con `casillaPosible`.

**Y era innecesario** ✗, por dos razones que se vieron al mirar el goal entero y el terreno **bien medido**:
1. El `tick` de `VillagerTavernGoal` **ya** camina a `VillageManager.casillaDePieCercaDe(level, destino)` desde
   **I158**, y su propio comentario lo dice: *«la mesa es un mueble que NO SE PISA»*. El aldeano **nunca** intentó
   pisar la mesa.
2. Mi lectura del corte del mundo **estaba mal contada** ✗: en una ventana estrecha con coordenadas, `605, 78, 586`
   es **aire** ✓ y **ladrillo está debajo** (`y=77`) ✓ — o sea, **es una casilla de pie** ✓ y `casillaPosible` tenía
   razón ✓. El error fue mío, contando columnas en un mapa ancho ✗.

**Queda retirado** ✓ (el código vuelve a lo que estaba, con la nota de por qué **no** hay que tocarlo) y el aviso
real —el aldeano que **no se mueve** con la ruta llegando— se ataca donde vive, en el despachador: ver **I190**.

### I190 · **EL EMPUJÓN ANTES DE RENDIRSE** (3-oct-2026)

**La firma común de TODO el residuo que queda**, medida en el lote largo y en las corridas 64-67: el aldeano **no se
mueve nada** (`ANDADO` entre **0,0 y 0,9** bloques) y **con la ruta llegando** (`alcanza=SI`):

```
Isidoro (Granjero)  / Yendo a la taberna   neto 0.6   ANDADO 0.0   alcanza=SI   ← a un bloque de su casilla de pie
Nicasio (Guardia)   / Yendo a entrenar     neto 20.9  ANDADO 0.0   alcanza=NO   ← atrapado en el patio de tiro
Zacarias (Ganadero) / Cuidando el ganado   neto 0.8   ANDADO 0.8   alcanza=NO
```

Y en **todos** el recado se **abandonaba** (aviso de rendición) **sin haber intentado nada**: parar la navegación y
volver a mandar el rumbo. Eso es lo que ya hace el guardia en su ronda («se reafirma el destino y se sigue», I125) y
lo que el proyecto aplica en el desatasco.

**ARREGLO**: el despachador da hasta **3 empujones** (uno cada **40 ticks** sin avanzar) antes de abandonar: en cada
uno **para la navegación** y **vuelve a escribir el rumbo del recado**. El presupuesto de M4 (`RECADO_PRESUPUESTO`)
sigue siendo el que decide el abandono, así que un recado imposible **se sigue soltando** — pero ahora **después** de
haberle dado tres oportunidades. Cada empujón queda en el registro con nombre y coordenadas.

**MEDIDO, y no sirvió** ✗ (corrida 72, 20 minutos, pueblo asentado): **8 avisos** y **los empujones saltaron CERO
veces** ✗. El motivo es el dato importante de esta ronda: **`avanzaPorLaRuta` contesta que SÍ avanza mientras el
aldeano no se mueve** (`ANDADO 0.0`). Es el **oráculo de progreso compartido** —lo usan el despachador **y** los
goals—, así que con él diciendo «avanza» ni se prodiga (I190) ni los goals ven el atasco como tal: los avisos los
acaba poniendo **el cronómetro del goal**. Arreglar el oráculo es el siguiente paso, y es **uno solo** para todo el
residuo.

### I191 · **EL GOAL PIDE MÁS PRECISIÓN QUE EL NAVEGADOR, Y POR ESO NADIE LLEGA NUNCA** (3-oct-2026) — causa raíz medida

**El dato que lo cierra**: en **todos** los avisos de «no se mueve» el aldeano está a **menos de un bloque** de su
destino —`neto` **0,6 · 0,8 · 0,9**— y con **`ANDADO ≈ 0`**. Esa combinación tiene una explicación exacta: **el
navegador del juego da por terminado un camino cuando está a ~1 bloque** ✓, así que **ya no lo mueve**; pero el goal
considera que ha llegado solo si `distancia <= 0.8` ✗ (el valor medido en `VillagerTavernGoal.tick`). Resultado: el
aldeano se queda **quieto a 0,8-1,0 bloques**, el goal no lo da por llegado, **no vuelve a caminar** y su contador de
atasco sube hasta rendirse ✗✗.

**El arreglo que toca (no medido todavía)**: la llegada se mide contra **el navegador**, no contra un número propio —
si `villager.getNavigation().isDone()` y está a menos de un par de bloques, **ha llegado** ✓. Y hay que barrer los
goals que usan tolerancias del mismo orden (la taberna 0,8; el guardia `REACH`; el ganadero...) porque el patrón se
repite: **el goal pide más precisión que el que mueve al aldeano** ✗.

**Y RESUELTO EN UNA LÍNEA, con la prueba dentro del propio fichero** ✓✓ (3-oct-2026): el barrido de tolerancias mostró
que **todos** los goals del pueblo usan su constante `REACH` (2,0 · 2,5 · 3,0 · 3,5 · 4,5 · 5,0)… y
`VillagerTavernGoal` **define `REACH = 1.8`** pero su `tick` comparaba con **`0.8` a pelo** ✗ — **más fino que el
navegador**, que da el camino por terminado a ~1 bloque. Así que el aldeano se plantaba a 0,8-1,0, el goal **no lo
daba por llegado**, no volvía a caminar y el contador subía hasta rendirse. Ahora usa su propia `REACH` ✓ (1,8), como
los demás.

**VERIFICADO (corrida 75, 20 minutos, pueblo asentado)**: **0 avisos de rendición** ✓✓ —el **primer cero en una
corrida larga** de toda la sesión— y **344 líneas de aldeanos `Comiendo en la taberna`** ✓✓ (antes se rendían sin
llegar). Sin migración (`REPARADA` 0 veces ✓) y con cierre limpio ✓. El pueblo trabajando: herrería 218 ✓, ganadería
12 ✓, pesca 8 ✓.

### I192 · **EL DESPACHADOR TIENE QUE MIRAR SI EL ALDEANO SE MUEVE, NO SOLO SI LA RUTA AVANZA** (3-oct-2026)

**El dato que lo pide**: en la corrida 72 los **empujones de I190 saltaron 0 veces** ✗ en 20 minutos. Y no es que no
hubiera atascos: había avisos. La causa **no** está en `avanzaPorLaRuta` (que es cuidadoso: mira el **índice de nodo**
de la ruta y **no** cuenta los recálculos, que es justo el bucle que I3 evita) sino en que el contador del despachador
**se reinicia cada vez que el goal arranca** (`start()`) y el despachador **arranca y para** a menudo: nunca llegaba a
los 40 ticks del primer empujón ✗.

**La medida que no miente ya existía**: el latido apunta `DevilRpgUltimoMovimiento` (cuándo anduvo por última vez,
I177, con los teletransportes descartados) y `DevilRpgAndado` (I175). Y **el aviso de rendición imprime justo eso**:
**todos** los avisos que quedaban traen **`ANDADO` entre 0,0 y 0,9 bloques** con la ruta viva (`alcanza=SI`),
incluidos los de la taberna, los guardias y el ganadero.

**ARREGLO**: la supervisión del despachador pasa a **«progresa = nodos de ruta **o** se ha movido de verdad en los
últimos 2 s»** (`VillageManager.seHaMovidoHacePoco`, y sin dato contesta que sí: no se acusa a nadie sin pruebas). No
se toca el oráculo compartido, porque lo usan muchos goals y el proyecto ya evitó molestar al que trabaja en el sitio
(I177).

**MEDIDO HASTA AHORA**: banco rápido **0 · 0** ✓. La verificación en ventana larga (donde vive el residuo) va en la
corrida 82. Y el **lote largo del build anterior** (`76 · 77 · 78 · 79`, 4 × 20 min sobre el pueblo asentado) queda
registrado como la referencia a batir: **3 · 2 · 10 · 5** (media **5,0**) frente al lote del pueblo asentado anterior
(**1 · 13 · 9 · 12**, media **8,75**) y a los lotes viejos (**62 · 64 · 72 · 80 · 110 · 238**). Su residuo, medido
etiqueta por etiqueta, es **un solo fenómeno**: `ANDADO ≈ 0` con ruta válida.

### I193 · **AL PUESTO DE ENTRENAMIENTO SE VA CON LA TOLERANCIA CERO** (3-oct-2026) — la última etiqueta viva

**Lo medido**: tras I191 e I192, el residuo quedó en **una sola etiqueta y un solo sitio**: los **guardias** en su
puesto de entrenamiento (`520, 78, 595`), con `ANDADO 0.0` y `alcanza` unas veces `SI` y otras `NO`. En la corrida 82,
las dos únicas rendiciones eran guardias y una de ellas traía **`neto` exactamente 3.0** — **el borde** de la decisión
(la rama se elige con `distancia > REACH = 3.0`).

**Y el puesto NO es el problema**: comprobado en el terreno, `520, 78, 595` es **aire con suelo sólido** (pisable ✓) y
las dianas están a `y=78`, a un bloque. El problema es **cómo se camina hasta él**: se usaba `caminarHacia`, que pone
el destino con la tolerancia de **1 bloque**; con el guardia a ~3 bloques (justo por encima de `REACH`), el navegador
daba el camino por terminado, el guardia **no daba un paso** y su contador subía hasta rendirse.

**ARREGLO**: se camina con `VillageManager.caminarHaciaExacto` — la herramienta que el proyecto **ya** tenía para este
caso exacto (I114, nacida del granjero en la compuerta): pide la ruta **a la celda**, sin tolerancia, así que el
guardia se mueve de verdad y el tramo avanza. Es la **tercera vez** en la sesión que la causa es la misma familia:
**el goal pide más precisión que el que mueve al aldeano** (I191 en la taberna, I192 en el despachador, I193 aquí).

### I196 · **SI UNO ESTÁ DENTRO DEL CORRAL Y EL OTRO FUERA, LA COMPUERTA QUE SEPARA ES LA DEL RECINTO** (3-oct-2026)

**El fallo, medido en las corridas 86 y 87** (las peores del lote: **20 y 17 avisos**, y **15-20 de ellos el mismo
ganadero**): `Segismunda (Ganadero)` en `626, 78, 565` queriendo entrar a `622, 78, 565` (dentro del corral), con
`alcanza=NO`, `ANDADO` 0,0-1,1 y **`[Gate]` = 0** en las tres corridas revisadas: **el mod no abrió nada**.

**Mi primer diagnóstico estaba a medias** ✗ (y se dice): creí que el abridor no llegaba por distancia. **No es eso**: el
abridor prueba **primero** el portón conocido del corral (I179) y el aldeano puede estar a 19 bloques — eso funciona.
Lo que falla es **la prueba de eje**: `mirarYQuizáAbrir` abre la puerta solo si **separa** al aldeano de su recado (uno
a cada lado del eje de la puerta), y aquí `Segismunda` (`626`) y su recado (`622`) están **los dos al ESTE** del portón
del corral (`607, 78, 566`, el centro de la valla **oeste**). O sea: **el criterio es correcto** ✓, y el problema es
**geométrico**: la valla que los separa es la **este** (`x=625`)… y **esa no tiene compuerta** — el corral tiene **una
sola entrada, en el oeste**. Cerrada, el planificador no puede cruzar y el aldeano se rinde una y otra vez.

**ARREGLO**: cuando el aldeano y su recado están en **lados opuestos del recinto** (uno dentro y otro fuera — el mod ya
sabe calcularlo, `dentroDe(base, ANEXO_RADIO, …)`, que ya usaba para otras cosas), la compuerta del recinto **es** la
que hay que abrir, así que se abre **sin la prueba de eje** (abrir de más es barato: el goal de los portones la vuelve a
cerrar si no hay nadie). Es el «conjunto de candidatas» del diseño del nivel 3 aplicado a las compuertas.

**MEDIDO**: banco rápido **0 · 0** ✓ (antes: 20 y 17 en las largas). La verificación en ventana larga va en la corrida
92 — y si el portón ya se abre, en el registro tiene que aparecer **`[Gate]`** (que en el «antes» era **0**).

**CORRECCIÓN DE ESA «PRUEBA», que era falsa** ✗ (dicho en la ronda siguiente): la línea `[Gate]` la escribe el **goal
de los portones** (`VillagerGateGoal`, que es otro camino), **no** `abrirParaUnAldeano`, así que **`[Gate] = 0` no
demuestra que I196 no actuara** ✗. Y de hecho **sí actuó** (el ganadero pasa por `caminarHacia`, que es el único sitio
desde el que se llama al abridor) — pero **no bastaba**: véase I197.

### I197 · **EL CORRAL NECESITA DOS PORTONES, NO UNO** (3-oct-2026) — el peor número de la sesión

**Lo medido**: en la corrida **93** salieron **49 avisos**, **todos del mismo ganadero** ✗ (`Vicenta`), en `626, 78,
568-569` —al **este** del corral— con su recado **dentro** (`622`) y **`alcanza=NO`**. Y el generador explica por qué:
la valla del corral se construía con el **hueco del portón solo en el OESTE** (`dx == -r && dz == 0`), porque el
**cobertizo del ganadero está pegado a la valla ESTE** (`bx + r - 5 … bx + r - 1`). Con **una sola puerta**, quien está
al este tiene que dar la vuelta entera al corral: **40+ bloques** a velocidad de aldeano, y su recado se rinde a los
**16 s**. Abrir el portón oeste (I196) era correcto pero **insuficiente** ✗.

**ARREGLO (tres piezas)**:
1. **Segundo portón en el ESTE**, mirando al cobertizo (que está abierto por los lados), tanto en la construcción
   (`granjaAnexa`) como en el helper `portonDelCorralEste`.
2. **Y se asegura en las partidas que YA tienen corral**: `asegurarElPortonEsteDelCorral` se llama en
   `asegurarGranjaAnexa` **antes** de su salida por «ya está construido» (que si no sale por ahí y las partidas viejas
   —la del jugador incluida— se quedarían con una puerta). Es idempotente: una celda, y no toca nada si ahí no hay
   valla. Por eso **no** hace falta subir `CURRENT_LAYOUT`, y queda dicho en el código con `// lint:ok I9 porque …`
   (el guardián lo pidió y aquí la excepción está justificada).
3. Y el abridor (`VillageErrands`) prueba **los dos** portones cuando el aldeano y su recado están en lados opuestos
   del recinto, empezando por el del lado en el que está el aldeano.

**MEDIDO Y DEMOSTRADO** ✓ (esta vez sí, con una prueba que controlo yo): en la corrida 97 el registro dice
**`[Village] Aldea: porton del ESTE del corral puesto en 625, 78, 566 (I197)`** —exactamente el sitio predicho— y en
la 98 **no vuelve a decirlo** (idempotente ✓). Y el fallo desaparece:

| | antes | después (I197) |
|---|---|---|
| corrida larga | **20** ✗ (86) · **17** ✗ (87) · **49** ✗ (93) | **1** ✓ (99) |
| banco rápido | — | **0 · 0** ✓ |

El aviso que queda en la 99 es **otra variante** (`Bajando lo del corral` desde el este, `alcanza=SI`, `ANDADO 0.3`):
un aldeano que apenas se mueve con la ruta viva — la familia de I190/I192, que sigue pendiente de que el despachador
vea el no-movimiento.

### I199 · **AL PASO DEL ENTRENO SE VA EXACTO… PERO CON SALIDA** (3-oct-2026) — el último residuo, cerrado

**El caso medido** (corridas 101 y 106-107): guardias al **noreste** del pueblo (`546/553, 78, 568-578`) yendo a su
puesto de entrenamiento (`520, 78, 595`) con **`ANDADO 0.0`** —y uno con `alcanza=SI` y el otro con `alcanza=NO`—, es
decir: **no arrancaban a andar**. La contradicción (`alcanza=SI` pero sin moverse) venía de una **diferencia de
precisión**: el goal caminaba con `caminarHaciaExacto` (tolerancia **0**, I193) y el planificador del juego trabaja con
**~1 bloque**, así que **no devolvía ruta**; el aviso, en cambio, pregunta con la tolerancia normal y por eso decía `SI`.

**La hipótesis se confirmó con su propia traza** ✓ (no por deducción): con I199 puesta, el registro dice

```
[Village] Guardia ab77b7f2…: al paso del entreno 547, 78, 577 NO se llega exacto; se camina con la tolerancia normal
[Village] Guardia c18767c3…: al paso del entreno 520, 78, 596 NO se llega exacto; se camina con la tolerancia normal
```

**Y fíjate en el segundo**: `520, 78, 596` es la casilla **pegada** al puesto (`595`) y **tampoco** se llega «exacto» ✗
— o sea que la petición con tolerancia 0 es demasiado fina para este planificador **siempre**, no solo de lejos ✓.

**ARREGLO**: se pide la celda exacta ✓ (que es lo que hace que el guardia se mueva **de verdad** y no se pare a un
bloque ✓) y, **si no hay ruta**, se cae a la petición **normal** (tolerancia ~1) ✓, que sí la da ✓. El guardia anda,
llega a menos de `REACH` y **entrena** ✓. Va en `VillageManager.caminarHaciaExactoSiPuede` (devuelve si hubo ruta) y
en la traza del goal, una vez por tramo.

**MEDIDO**: banco rápido **0 · 0** ✓ y las corridas largas **110-111** con la traza dentro ✓ (su resultado, en la ronda
siguiente).

### I200 · **RETIRADA** (3-oct-2026): «no vuelvas a pedir el camino si ya vas andando»

**El dato que la motivó, y que es cierto** ✓: el aviso de la corrida 110 (`Remigio`, guardia) traía

```
ruta=20 nodos hasta 521, 78, 595  alcanza=SI ✓     nav=[20 nodos hasta 522, 78, 596 alcanza] ✓
cerebro=521, 78, 596 ✓                              ANDADO 0.0 ✗   destinos=548 en 195 ticks ✗
```

o sea **≈2,8 peticiones de camino por tick** ✗ con el aldeano **plantado** y ruta viva: pedir el camino otra vez
**reinicia el caminante** ✓. El diagnóstico es bueno; **el arreglo no** ✗.

**Dos variantes, las dos medidas y las dos peores**:

| variante | qué pasó | medida |
|---|---|---|
| `if (!VillageManager.seHaMovidoHacePoco(villager, 40))` | esa función contesta **true cuando NO hay dato** («no acusar sin pruebas»): al arrancar no pide camino → no anda → **sigue sin haber dato**. **Bucle cerrado** ✗ | `Entrenando en la barraca` **163-537 → 21 · 0** ✗ · `Patrullando` **938 → 0** ✗ |
| preguntándolo al revés (hay dato reciente = va andando) | caminan mucho más y llegan mucho menos ✗ | `Entrenando` **0 · 79** ✗ con `Yendo a entrenar` **98 · 19** ✗ |

**Se retira** ✓ (regla del proyecto: *lo que no arregla, se quita y se dice*) y se vuelve al estado **medido** (I199:
**1 · 0** en las largas 110-111, con los guardias entrenando **537** líneas ✓).

**Y queda escrita la implementación correcta**, para quien la retome: preguntar por
**`villager.getNavigation().isInProgress()`** — que es `false` al arrancar (así **no** hay el bucle de la primera
variante) y `true` mientras sigue un camino (así **no** se le vuelve a pedir) — **no** por el dato de movimiento. Y con
**la actividad de guardias como guardián** (`Entrenando` + `Patrullando`), que fue justo lo que cazó el fallo ✓.

### I195 · **SI EL CEREBRO DEL GUARDIA VA A OTRA PARTE, SE LE VUELVE A MANDAR (no se rinde)** (3-oct-2026)

**El caso que quedaba vivo, medido** (corrida larga 85, el **único** aviso): un guardia **lejano** (`neto 27`) con
**`alcanza=SI`** y **`ANDADO 0.0`** — tiene camino y **no da un paso**.

**Dónde se perdía**: en `VillagerGuardGoal.entrenar`, después de andar un tramo se comprueba «¿la navegación tiene ruta
viva **y** el cerebro va al paso?» y, si el cerebro apunta a otra parte (el paseo del juego, su ronda), el goal **se
rendía en el acto y volvía a la ronda sin volver a mandarle** ✗. Como `caminarHaciaExacto` (I193) deja el destino en el
cerebro **y** pide la ruta a mano, bastaba con **llegar a esa llamada** — y nunca se llegaba.

**ARREGLO**: si **no hay ruta viva**, se vuelve a la ronda (eso sigue igual: no se empuja la pared, I119); si **hay
ruta viva** pero el cerebro va a otra parte, **se reafirma el paso** y se le da una **ventana nueva**, con un tope de
**3** reafirmaciones por tramo — el mismo patrón que el guardia ya usa en su ronda (`REAFIRMACIONES_DE_RONDA`, I125) — y
cada reafirmación queda en el registro con nombre y coordenadas, para poder medirla.

**MEDIDO**: banco rápido **0 · 0**, y el **lote final de 4 corridas largas** (`93 · 94 · 95 · 96`, 4 × 20 min, pueblo
asentado) está corriendo con I195 **e** I196 dentro: sirve a la vez para cerrar el objetivo y para **probar I196** (si un
ganadero vuelve a quedarse en el este del corral, el registro tiene que enseñar `[Gate]`, que en el «antes» era 0).

### I203 · **SI TIENE DESTINO PERO NO CAMINO, SE LE VUELVE A PEDIR EL CAMINO** (3-oct-2026)

**De dónde sale** ✓ (medido con la ficha del plantado, I202): **454 de 454** fichas traían **`nav = sin ruta`** ✗ — no
era «un camino que no andan», era **que no había camino** ✗. Y los pares «está en → quiere ir» son **viajes cortos
dentro del pueblo a sus puestos de trabajo**:

```
57x  599, 78, 540  →  606, 78, 562      12x  586, 78, 536  →  586, 84, 539   ← y=84: imposible (6 sobre el pueblo)
23x  613, 78, 567  →  623, 78, 567      13x  540, 78, 578  →  533, 78, 580   ← el puesto de un granjero
12x  579, 78, 568  →  573, 78, 570      12x  539/541, 78, 598 → 535, 78, 600 ← el puesto de otro
```

**Por qué** ✓: la **sonda nueva** del aviso a veces **sí** encuentra ruta, así que lo que falla es la **petición viva
en ese momento** — el planificador tiene presupuesto y con aldeanos apretados (28 fichas) se queda sin él. Es
**transitorio**, y encaja con que el residuo sea de 0 a 3 avisos por corrida. Y **nadie volvía a pedirla**: el goal
contaba atasco y se rendía ✗.

**ARREGLO**: en el empujón del latido (I198), si el aldeano **tiene destino en el cerebro** (el que puso su goal) y su
**navegación se ha quedado sin ruta**, se le **vuelve a pedir el camino a ese destino**. Es el patrón del nivel 3 que
faltaba: **validación de ruta** (no dar por perdido un destino sin comprobar que el camino se puede pedir otra vez).

**MEDIDO Y DEMOSTRADO** ✓ (con una prueba que controlo yo, la línea `recuperado el camino`): banco rápido **0 · 0** ✓
con **95 y 113 caminos recuperados** en dos corridas de 3 minutos ✓ — y los destinos de esas recuperaciones
(`535, 78, 600`, `572, 78, 571`) son **exactamente** los pares que la ficha había medido ✓✓.

### I205 · **LA TRAZA DE `PARAR` YA DICE QUIÉN** (5-oct-2026) — y una hipótesis mía, medida y tumbada

**El síntoma del jugador** (reportado dos veces): *«los aldeanos todavía bailan, como si hubiera un conflicto de
tareas solapándose»* ✗. Y en su registro de este mundo hay **29 líneas `PARAR:`** ✓ — todas de
`VillageManager.parar(villager)`, que es un **parón global** (borra `WALK_TARGET`, `LOOK_TARGET`, el rumbo y corta la
navegación).

**MI HIPÓTESIS, Y POR QUÉ ERA FALSA** ✗: dije que los goals del mod **no** cogían la bandera `MOVE` (y que por eso
varios podían caminar a la vez). Lo comprobé archivo por archivo y **sí la cogen**: `VillagerFarmGoal`,
`VillagerAnimalFarmGoal`, `VillagerClericGoal`, `VillagerCollectGoal`, `VillagerCookGoal`, `VillagerFisherGoal`,
`VillagerGuardGoal`, `VillagerLumberjackGoal`, `VillagerMinerGoal`, `VillagerPickupGoal`, `VillagerRepairGoal`,
`VillagerSmithGoal` y `VillagerTavernGoal` llevan **`Goal.Flag.MOVE, Goal.Flag.LOOK`** ✓✓ → vanilla **ya garantiza
un solo caminante** ✓. Quedan sin bandera `VillagerDoorGoal` y `VillagerGateGoal` (ninguna) y `VillageDispatcherGoal`
(no declara, y **no está cableado**).

**POR QUÉ LA TRAZA NO SERVÍA**: el aviso decía «con la faena EN MARCHA (goal del mod activo)» ✗ pero **no nombraba al
goal que para ni a los que corren**, así que esa pregunta **no se podía contestar con el registro** — y yo la contesté
suponiendo ✗.

**ARREGLO (solo traza, no cambia nada del mundo)**: la línea `PARAR` ahora imprime **los goals que están corriendo en
ese tick**, el **camino vivo** (nodos) y la posición, para que el peleador salga del registro **con nombre** ✓. Con eso
se mide antes de tocar: **la regla de esta casa**.

**Y la vía «reescribir toda la lógica del aldeano» NO se repite** ✗: está **probada y retirada** en
`docs/aldea-cerebro.md` §3 (*«el aldeano salta de mesa en mesa rindiéndose en cada una. Cableado RETIRADO»*), que es
exactamente el baile que se quiere quitar. Tampoco hace falta copiar goals de vanilla: el conflicto medido es **entre
goals del mod**, no con vanilla.

**Y LA PRIMERA CORRECCIÓN DE VERDAD (misma ronda)**: con las banderas ya puestas, el **único** goal del mod que
**camina y NO coge `MOVE`** es el de **puertas/portones** (`VillagerGateGoal`, `EnumSet.noneOf`) ✗ — así que es el
único que puede correr **a la vez** que el del oficio y, al abrir una compuerta, **borrarle el camino** (`stop()` +
`eraseMemory(WALK_TARGET)` + `eraseMemory(PATH)`). Ese es un pisotón de libro: el oficio pide el camino en cada tick,
el de puertas se lo borra, y el aldeano **da tirones**. Arreglado: **si hay otro goal caminando (con `MOVE`), no se le
toca el camino** ✓ — y no hace falta, porque con la compuerta ya abierta el goal del oficio **pide una ruta nueva que
cruza por ella** ✓.

**Documentado para que no se repita** (regla de la casa: *lo que no arregla, se quita y se dice*):
1. **No volver a proponer «reescribir toda la lógica del aldeano»**: probada y retirada (acta §3) y **produce el mismo
   baile** ✗.
2. **No volver a suponer que faltan banderas `MOVE`**: están puestas desde antes; comprobarlo archivo por archivo es
   un comando, suponerlo costó una hipótesis falsa ✗.
3. **Un goal sin `MOVE` no puede tocar el camino de otro** ✗ (I205): es la única forma de que dos goals que "no
   compiten" por bandera acaben peleándose igual.

**TERCERA CORRECCIÓN DE LA RONDA, y es de mi propio código** ✗: el «empujón del latido» (I198) paraba la navegación
de **cualquier** aldeano que llevara 2 s sin cambiar de celda — y eso incluye al que va andando despacio, al que va
entre una multitud y al que está trabajando en el sitio ✗. Pararle el camino a quien va andando **es un tirón**: una
de las fuentes del «baile», puesta por mí. Ahora **solo actúa cuando no hay ruta viva** ✓, que es el caso para el que
se inventó (I203: «tiene destino y no tiene camino → se le vuelve a pedir»). Lo que sí se conserva es la recuperación
de ruta ✓.

### I206 · **EL BAILE: EL EMBUDO DEL RUMBO REESCRIBÍA EL DESTINO EN CADA TICK** (5-oct-2026)

**El síntoma** (el jugador, dos veces): *«todos los aldeanos bailan, hay conflicto»* ✗.

**Lo que NO era** (dos hipótesis mías, medidas y tumbadas — se dejan escritas para no repetirlas):
1. «Los goals del mod no cogen la bandera `MOVE` y por eso caminan varios a la vez» ✗ **falso**: la cogen **todos**
   los que caminan (Farm, AnimalFarm, Cleric, Collect, Cook, Fisher, Guard, Lumberjack, Miner, Pickup, Repair,
   Smith, Tavern) ✓.
2. «Los `PARAR` son peleas entre goals» ✗ **falso en su mayoría**: la traza nueva (I205) demostró que son **llegadas
   normales** (el goal llega → para → trabaja) ✓; y el goal de puertas, que sí puede correr a la vez, **no abre nada**
   en esa sesión (`[Gate] = 0`) ✓.

**Lo que SÍ es, leído en el código**: `VillageManager.ponerRumbo` es el **embudo por el que pasan todos los goals**, y
escribía el `WALK_TARGET` del cerebro **en cada llamada** — y los goals de la aldea llaman **en cada tick** ✗. El
sumidero de vanilla (`MoveToTargetSink`) lee esa memoria cada tick y vuelve a llamar a `navigation.moveTo(...)`, que
**recalcula la ruta y reinicia el caminante** ✗ → el aldeano anda **en el sitio, a tirones**: el baile ✗✓.

**ARREGLO (uno, en el embudo, para todos los goals)**: si el destino que se pide **es el mismo al que ya va** y tiene
**camino vivo**, no se toca nada (ni la memoria ni el apunte) ✓ → el caminante sigue su nodo ✓. Si no hay destino, o es
otro, o se quedó sin ruta, se escribe como siempre ✓ → **no hay forma de quedarse atascado** ✓.

**MEDIDA**: cada 20 s se apunta `[Rumbo] peticiones=N · ya iban andando (no se les toca)=M` ✓. Si M/N es alto, el
arreglo está trabajando; el baile debe desaparecer sin que nadie ande menos.

**Y UNA LECCIÓN DE ESTA CASA**: la idea ya la había tenido (I200/I201: «no vuelvas a pedir el camino si ya vas
andando») y **la retiré** ✗ porque la medí mal y la implementé con el dato de movimiento (que produce un bucle ✗). La
idea era **buena**; lo que fallaba era **dónde y cómo** ✗. Queda dicho: **antes de retirar una idea, comprobar si lo que
falla es la idea o la implementación** ✓.

### I207 · **SI ESTÁ METIDO EN UNA PUERTA, SE ABRE LA PUERTA** (5-oct-2026) — el «baile» que se ve desde fuera

**Medido EN VIVO en la partida del jugador** (registro de las 05:56-05:58), a cada rato y con varios aldeanos:

```
[Village] 39afb9dc estaba METIDO en 562,63,636 (dentro de oak_door): lo saco a 563,63,636
[Village] 21f8d22a / 7f923fcc / aa8573ab ... (dentro de dark_oak_door) ... · add27454 (dentro de stone_brick_stairs)
[Village] PARAR: 39afb9dc en 563,63,636 · corriendo=[VillagerClericGoal VillagerDoorGoal] · nav=sin ruta   ← en bucle
```

El desatasco los **sacaba** de la celda ✗, el aldeano **volvía a entrar** y se repetía: eso es el baile ✓. Y es
**exactamente** el caso que ya estaba resuelto para los **portones** (I157): abrir la puerta lo libera **sin mover a
nadie**, que es lo que hace un aldeano de verdad.

**ARREGLO**: si la celda de sus pies es una **puerta cerrada**, se **abre** (las dos mitades: las puertas son dos
celdas) y se le deja salir andando ✓. Las **escaleras** (`stone_brick_stairs`) no se pueden abrir: ahí sigue valiendo
sacarlo, que es lo correcto ✓. Con su excepción `lint:ok I8` (idempotente: solo si está cerrada y con un aldeano
dentro; no depende de la cota: el bloque es el de sus pies).

**MEDIDA**: en el registro, las líneas `estaba METIDO en la puerta ...: se la abro` deben **sustituir** a las de
`(dentro de oak_door/dark_oak_door): lo saco a`, y los `PARAR` en bucle de esos aldeanos deben caer.

### I208 · **`parar()` ES IDEMPOTENTE DENTRO DEL MISMO TICK** (5-oct-2026) — el aparcado borraba el destino en bucle

**Leído en el código** (`VillagerAnimalFarmGoal` L389, `VillagerSmithGoal` L284, y el mismo patrón en `Collect` y
`Repair`):

```java
if (distancia > alcance) { caminarHacia(...); return; }   // lejos: camina
VillageManager.parar(villager);                           // ← EN CADA TICK mientras trabaja en el sitio
villager.swing(...); if (++workTicks < WORK_TICKS) { ...; return; }
```

`parar()` borra el `WALK_TARGET`, el `LOOK_TARGET`, el apunte del rumbo y corta la navegación. Llamado **cada tick**
durante el trabajo, eso tiene dos consecuencias medidas:

1. **Rompe el atajo de I206**: con el destino borrado, el `ponerRumbo` del paso siguiente **no ve** un destino igual al
   que ya iba, así que vuelve a pedir la ruta → `moveTo` recalcula → **reinicia el caminante** = el tirón.
2. **Ensuciaba el diagnóstico**: la ficha del plantado salía con `cerebro=-` y parecía «un goal sin destino», cuando lo
   que pasaba es que **el aparcado se lo borraba** ✗.

**ARREGLO**: una parada por tick y por aldeano (sello `DevilRpgPararTick`) ✓. Dentro del mismo tick no hay dos
movimientos que parar, así que no cambia nada de lo que se ve salvo quitar el bucle ✓.

**MEDIDA**: las líneas `PARAR` deben caer en picado (eran decenas por sesión), y las de `METIDO en la puerta … se la
abro` (I207) deben sustituir a las de «lo saco a».

### I209 · **UNA CELDA DE PASO NO ES UN ENCAJAMIENTO** (5-oct-2026) — el detector de «metido» daba falsos positivos

**Medido EN VIVO** (registro de la sesión, 86 KB): `estaba METIDO` **6** veces ✗ — con I207 puesto (`se la abro` ✓ en
`624,63,698`)— y **2 s después el mismo aldeano seguía marcado como metido en esa misma puerta** ✗, en bucle. La causa,
leída en el código: el detector **solo mira la ALTURA** de la forma (`forma.max(Axis.Y) > pies.Y + 0,05`) ✗, y una
**puerta** (o una **valla**) es un bloque **alto y fino** (0,1875 / 0,25 de grosor): abierta o cerrada, contaba como
«metido» ✓ → el desatasco lo sacaba, él volvía, y vuelta a empezar ✓. Es otra fuente del baile ✗.

**ARREGLO**: para declarar a alguien encajado, el bloque tiene que ser **grueso** en X y en Z (`>= 0,6`) ✓ — o sea, un
bloque de verdad. Siguen detectándose los casos reales (escaleras `dark_oak_stairs`, bloques llenos, dentro de un
cofre) y se acaban los falsos (puertas, vallas, losas) ✓. Los dos casos legítimos de **abrir** (portón cerrado I157,
puerta cerrada I207) van **antes** de esta comprobación, así que siguen funcionando ✓.

**MEDIDA**: las líneas `estaba METIDO … (dentro de dark_oak_door / dark_oak_fence): lo saco a` deben desaparecer ✓ y
quedarse solo las de verdad (escaleras/bloques llenos), con su `se la abro` cuando toque puerta ✓.

### PROCESO · **NUNCA ENCADENAR `compilar` Y `commitear` SIN MIRAR EL RESULTADO** (5-oct-2026)

Error mío, con daño real: lancé `gradlew compileJava ; lint ; git add ; git commit` todo con `;`, el build **falló**
(`getXsize()` no existe en esta versión) y **el commit entró igual** ✗ → quedó un commit con el build roto (`8773e34`),
enmendado después (`e504d1e`). Regla: **compilar y commitear van en pasos separados, y el commit solo corre si el
`BUILD SUCCESSFUL` y el lint verde están comprobados de verdad** ✓ (con `if` sobre el resultado, no con `;`).

### ESTADO DE LA AUDITORÍA (5-oct-2026, para retomar)

**Cerrado y MEDIDO en la partida del jugador** (registro de 86 KB):
- **La aldea no se reconstruye** ✓✓ (`construida en` / `REPARADA` = **0**): el desplazamiento al este está muerto.
- **Ninguna rendición** ✓✓ (`no consigue llegar` = **0** en toda la sesión; antes eran decenas).
- **96 % / 94,5 % de peticiones de rumbo ya iban andando** ✓ (I206), en dos sesiones seguidas.
- **Parcelas limpias** ✓ (`[Huerta]` 0 sin sembrar, 0 pisoteadas) — el «196» era basura del mundo roto.
- **Sin arnés** ✓ (`[Arnes]` = 0) y sin el aviso de que esté compilado.
- I205 (traza + un goal sin MOVE no pisa camino ajeno + mi empujón ya no para a quien anda), I206 (el embudo no
  reescribe el destino cada tick), I207 (abrir la puerta que los atrapa), I208 (`parar` idempotente por tick),
  I209 (una celda de paso no es un encajamiento).

**ABIERTO, por orden** (esto es lo que falta para cerrar el ciclo ANTES de abrir la rama nueva):
1. **El asedio, EN VIVO** ✗ — no ha corrido ninguno en el mundo nuevo (0 líneas de `ASEDIO`/`OLEADA`). El arreglo está
   (reintentos, no regalar la victoria con oleada vacía, segunda pasada de spawn) pero **no se ha visto**; la prueba es
   `OLEADA de N asediados intentados, M colocados`.
2. **Objetos caídos / agua en las parcelas** ✓/✗ — 0 y 0 en el mundo nuevo; queda vigilar que no aparezcan objetos
   flotando y revisar los `repuso farmland en y=61` (una capa **por debajo** de los bancales).
3. **El goal de reparar camina al bloque que repara** ✗ (`586,84,539` = aire sobre el tejado, medido): arreglo nombrado
   (`casillaDePieCercaDe`) y **no aplicado** porque no producía avisos.
4. **La zanja de la mina en `x=603`** (1×1, 2 de hondo, preexistente): pulido de mundo.
5. **Métrica floja a corregir**: las líneas `PARAR` están **limitadas a una cada 2 s por aldeano**, así que **no** sirven
   para medir el baile fino ✗ (salieron 160 en una sesión larga). La métrica buena para el caminar es `[Rumbo]`
   (peticiones vs saltadas) y `no consigue llegar`.

> ✅ **CERRADO (comprobado el 9-oct-2026)**, y sólo el **punto 3** de la lista: «el goal de reparar camina al bloque que repara» ya estaba resuelto —`VillagerRepairGoal` **L163-L178** camina a una **casilla de pie** (`sitioDeCamino`, I114/I117) y suelta el hueco si no la hay (I153)—, y lo dice el apartado siguiente («PUNTO 3 DE LA AUDITORÍA · VERIFICADO, YA ESTABA RESUELTO», 5-oct-2026). Se deja la nota porque cuenta el camino, pero no es trabajo pendiente.

### PUNTO 3 DE LA AUDITORÍA · **VERIFICADO, YA ESTABA RESUELTO** (5-oct-2026) — no se toca

Figuraba como abierto («el goal de reparar camina al bloque que repara», `586,84,539` = aire sobre el tejado ✗). **Se
comprueba y NO hay nada que arreglar** ✓: `VillagerRepairGoal` (L163-L178) ya camina a **una casilla de pie** desde la
que alcanza (`sitioDeCamino`, invariantes I114/I117 ✓) y, **si no hay casilla desde la que reparar, suelta el hueco y
lo salta** (I153 ✓) en vez de perseguir el aire. Y la medida de la sesión lo respalda: `no consigue llegar` = **0** ✓✓.

**Queda escrito para no volver a "arreglarlo"** ✗ — que es exactamente el error que esta casa quiere evitar (tocar lo
que ya funciona y romperlo).

### ASEDIO INICIAL · **POR QUE NO ARRANCA: LA TRAZA QUE FALTABA** (5-oct-2026)

**Medido en el mundo nuevo del jugador**: el registro **no tiene ni una vez** el aviso de llegada (`Llegaste a la
aldea... los monstruos se acercan`) ni lineas de asedio/oleada ✗ — es decir, **el asedio inicial nunca arranca**, que es
exactamente lo que el jugador reporto (*«ni siquiera llegaron los zombis del asedio inicial»*).

**Lo que YA se ha descartado, leyendo el codigo (no suponiendo)**:
- `ObjectiveManager.tick(player)` **si** se ejecuta **cada tick** (`PlayerCapabilityForgeEventSubscriber.onPlayerTick`,
  `PlayerTickEvent.Post`) ✓.
- El jugador esta en **590,63,666** y el objetivo es **582,63,678** → **14 bloques**, muy dentro del radio de llegada
  (24) ✓.
- El objetivo es el correcto: la pre-generacion del mundo nuevo lo prueba (`Aldea 0 pre-generada en 582, 63, 678`) ✓.
- `VillageManager.start(...)` tiene un **unico** llamador (`ObjectiveManager` L65) y **tres** salidas tempranas, y el
  aviso de llegada solo se escribe cuando **pasa** ✓ → luego **se esta saliendo por una guarda, en silencio** ✗.

**ARREGLO (solo traza, cero cambio de comportamiento)**: las dos guardas que pueden dejar el asedio sin arrancar ahora
**lo dicen** en el registro ✓ — «el mundo ya la esta atacando (horda dirigida)» y «su asedio ya consta como resuelto».
Con eso, la proxima partida dice **cual** de las dos es, sin interpretaciones ✓.

### VillageBrainDebug · **FUERA DE ESTA RAMA, y por que el contrato quedaba mal** (5-oct-2026)

El fichero `VillageBrainDebug` es de la rama `feature/autonomous-village`; se trajo aqui para corregir su filtro y se ha
**vuelto a quitar** (junto con los tres valores de config que solo existian para el), porque en esta rama **no lo llama
nadie** ✗ (no se registra nada) y no hace falta para las reparaciones de la aldea ✓.

**Lo que hay que recordar del contrato** (era un fallo real y hay que corregirlo **en su rama** si se retoma):
`matchesFilter` devolvia `configured == null || configured.isBlank() || configured.equalsIgnoreCase(miUuid)` ✗ → con el
UUID **vacio** pasaban **TODOS** los aldeanos (justo cuando no se habia pedido observar a nadie). El contrato correcto,
que es el que se dejo aplicado y verificado (compilaba y el lint daba verde), es:

```java
if (configured == null || configured.isBlank()) {
    return false;                        // UUID vacio = NO se selecciona a ningun aldeano
}
return configured.trim().equalsIgnoreCase(villager.getUUID().toString());   // valido = solo ese
```

`recordIntent` ya consultaba el filtro (`if (!enabled() || !matchesFilter(villager)) return;`) ✓, asi que con esto no
registra nada con el UUID vacio ✓.

### ANCLA DE VELOCIDAD DE LOS ASEDIADOS · **MEDIDA, NO SUPUESTA** (5-oct-2026)

**El jugador**: *«todavía está rápido el zombie, bájale la velocidad un poco más»* ✗. Con `logEscaladoDeSpawn` encendido,
el asedio de la aldea 0 dejó el número en su registro ✓:

```
Attributes Scaled => scaleFactor: 1.733 | DISTANCE: 748.6 | MOVEMENT_SPEED: 0.36800000000000005
```

**0.368 = 0.23 × 1.6** ✓: la velocidad base ya era la del zombi normal (0.23 ✓) pero la escala de la PRIMERA aldea está
**clavada en el tope** (1.6 ✗) → **+60 %** ✗. **Resta a aplicar: 0.138** ✓ (0.368 − 0.23 ✓).

**ARREGLO (en `AggressiveZombieEntity`, la línea de la velocidad)**: se mantiene la curva de la progresión **intacta**
(misma `scaleFactor`, mismo tope ✓) y solo se le **resta el exceso de la primera aldea** ✓, con el ajuste **derivado**
de las mismas piezas (`baseSpeed × min(escala, tope) − 0.23` ✓) y un `Math.max` de suelo ✓. Aldea 0 → **0.230** ✓ (zombi
normal ✓); aldeas siguientes → siguen subiendo ✓.

**PENDIENTE, visto en la misma traza y NO tocado** ✗: **uno de los ocho** asaltantes salió a **`MOVEMENT_SPEED: 0.552`**
(= 0.23 × 2.4 ✗) con el mismo `scaleFactor` (1.73) que los demás — o sea que ese no pasó por el tope, y hay que mirar
por qué (¿otro perfil? ¿otro camino de creación?) antes de dar la velocidad por cerrada ✓. → **RESUELTO en I216** ✓.

### I216 · EL ASALTANTE DE 0.552 ERA UN CRÍO (el tope se aplicaba a la base, no al valor final)

**El pendiente 4**: *«uno de los ocho asaltantes salió a `MOVEMENT_SPEED: 0.552` con el mismo `scaleFactor` que los
demás: ese no pasó por el tope del 1.6»*. Y el tope es real: `0,23 × 1,6 = 0,368`, así que **0,552 era imposible por esa
vía** ✗ — tenía que haber una **segunda** vía.

**MEDIDO con el arnés** (`MEDIR_VELOCIDAD`, un asaltante de verdad y su atributo leído del juego) ✓:

| caso | base | valor |
|---|---|---|
| **adulto** | 0,23 | **0,23** |
| **crío** (`setBaby(true)`) | 0,23 | **0,345** (`×1,5`) |

O sea: **el juego le pone al crío un modificador de velocidad de ×1,5**, y ese multiplicador se aplica **después** de la
base. Y la cuenta cierra **exacta** con el número del jugador: **`0,368 × 1,5 = 0,552`** ✓ — un asaltante **crío** de la
primera aldea. *(La otra cuenta que parecía posible, `0,23 × 2,4`, da el mismo número por casualidad, pero el factor 2,4
no existe en el código: el `scaleFactor` estaba topado.)*

**ARREGLO** (`AggressiveZombieEntity.adjustAttributesBasedOnSpawnDistance`, **L1125-1140**): el tope se aplica ahora al
**VALOR FINAL**, no a la base. La base se **deriva** dividiendo por los modificadores que ya tenga el monstruo:
`base = objetivo × (objetivo / valorConModificadores)`. Así el tope vale para el crío, para el adulto y para cualquier
modificador que ponga el juego ✓ — y **la progresión no se toca**: la curva sigue siendo la misma ✓.

**MEDIDO con el arnés, la prueba del arreglo** ✓ (`rapida-52.log`): crío de la aldea 0 con la base de siempre —

| | base | valor final |
|---|---|---|
| **SIN arreglo** | 0,368 | **0,552** ✗ |
| **CON arreglo** | **0,1533** | **0,230** ✓ (el factor del crío medido: **1,50**) |

O sea: el crío de la aldea 0 vuelve a andar **como un zombi normal** ✓ y las aldeas siguientes siguen subiendo ✓.


**MEDIDA para la próxima partida**: la traza debe decir **`MOVEMENT_SPEED: 0.23`** en la aldea 0 ✓ y seguir subiendo en
las siguientes ✓.

### I219 · LOS PORTONES DEL MURO: EL ASEDIO YA TIENE QUE ROMPERLOS

**Lo eligió el jugador** (6-oct-2026), al ver que el anillo cerrado dejaba los cuatro portones como paso libre:
*«portones de verdad: que el asedio tenga que ROMPERLOS»* ✓.

**El mecanismo, y es de los que ya existían** ✓: se pone **puerta de valla** (`OAK_FENCE_GATE`) de dos bloques de alto
en la celda de cada entrada cardinal, en vez del hueco de aire. La razón **no es estética, está medida**: el juego
**no deja** que un zombi abra **ni rompa** una puerta de valla —la trata como valla, no como puerta—, así que el
asaltante **tiene que picar el muro** ✓; y el **pueblo sí** las cruza, porque ya tiene su goal
(`VillagerGateGoal`, **L59**), que existe justo para esto: el juego tampoco deja que un aldeano abra una puerta de
valla ✓.

**Va en el sitio único de los portones (I4)** ✓:
- **`VillageGenerator.portonesDelMuro`** (nuevo): las cuatro celdas de las entradas cardinales.
- Y se **suman** a `todosLosPortones`, que es la lista que usan el goal que las abre, el despeje de su hueco (I54) y el
  filtro del plano ✓ — así el portón del muro se abre y se cierra **como los demás**, sin código nuevo de puertas.

**DOS DETALLES QUE COSTARON UNA CORRIDA CADA UNO** ✓:
1. **El portón tiene que contar como cierre en `asegurarMuro`**: si no, la comprobación ve 912 de 921, da el muro por
   ausente y lo **reconstruye en bucle** ✗. Se añadió `s.is(Blocks.OAK_FENCE_GATE)` al recuento ✓.
2. **Y el listón subió al 100 %** (antes 90 %): una aldea con el muro viejo, sin portones, se reconstruye **una vez**
   para ponerlos, y a partir de ahí el portón cuenta y **no oscila** ✓.

**MEDIDO** ✓ (`rapida-80.log`):

```
el muro NO esta a la cota 83 (solo 912 de 921 celdas del anillo lo tienen): se reconstruye a su nivel
muro reconstruido al nivel del pueblo 83 (1448 restos quitados)
ANILLO (r=62, base y=83): 921 celdas | con muro 921 | PORTONES 9 | AGUJEROS 0 | racha mas larga: 0
```

Los **1448 restos quitados** son el muro viejo **de la cota 63**: la prueba de que estaba **enterrado** veinte bloques
✓ (I218). Y el anillo queda **cerrado del todo**: **0 agujeros**, sin una sola racha ✓.

**El lector independiente, sobre el guardado** ✓ (`anillo_del_muro.py`):

```
=> LA BASE DEL MURO ES y=83 (912 de 921 celdas)
PORTONES (puertas de valla del muro), 4 celdas: [(408,646), (470,584), (470,708), (532,646)]
anillo: con muro 912 | con PORTON 9 | SIN nada (agujero) 0 (0.0%)
de los agujeros, los que caen EXACTAMENTE en una entrada cardinal declarada: 0 (ninguno)
rachas de agujeros seguidos: []
```

Los **9 portones** son las **4 celdas** de entrada (2 puertas de valla cada una) más el **dintel** de adoquín que las
cierra por arriba ✓. Las cuatro celdas caen **exactamente** en los cuatro puntos cardinales a r=62 ✓.

**Y EL ASEDIO YA TIENE QUE ROMPER** ✓ (`rapida-81.log`, 8 asaltantes a r=60):

| | anillo abierto (I214) | anillo cerrado (I218) | **con portones (I219)** |
|---|---|---|---|
| qué pican | nieve y hielo | `cobblestone`, `oak_log` | **`oak_log` y `cobblestone`** — el muro ✓ |
| puertas de valla rotas | — | — | **0** ✓ (el asaltante **no** puede con el portón) |
| entran | andando ✗ | rompiendo y por el portón | **solo rompiendo el muro** ✓ |
| final de la ola | 8 de 8 dentro | entran y algunos mueren | **8 → 0**: **la milicia los mata a todos** entre t=1200 y t=1680 ✓ |

**¿Y NO PUEDEN SALTAR EL MURO?** Se midió el suelo a los dos lados del anillo ✓ (`rapida-95.log`, 60 muestras por radio,
en `dy` respecto a la cota 83):

```
r=58 (dy:0=5  1=34)   r=61 (dy:0=6  1=42)   r=62 (dy:1=60)   r=63 (dy:0=3  1=38)   r=66 (dy:1=39)
```

- **En r=62 el suelo es `dy=+1` en las 60 muestras**: el muro se apoya en **su propio rellano**, un bloque por encima
  del nivel del pueblo, y **no hay ni un hueco** en toda la vuelta ✓.
- Y el **terreno de fuera queda a `dy=+1`** (un bloque por encima del suelo de dentro) en la mayor parte del anillo: o
  sea que **hay un escalón natural** desde fuera, y por eso este riesgo había que mirarlo ✓.
- **No lo saltan, lo rompen**: lo que pican es **`oak_log` y `cobblestone`** ✓ (corridas 81/78), y el muro tiene **dos
  bloques de troncos** (cota y cota+1) con las columnas de adoquín subiendo a la cota+2, así que el escalón de fuera no
  da para pasar por encima ✓.

### I222 · EL PORTÓN ENCERRABA AL PUEBLO (y es el error que introduje yo en I219)

**SÍ HABÍA UN ERROR, y es mío: al poner la hoja de valla en los portones del muro, el pueblo quedó ENCERRADO** ✓.

**MEDIDO con un aldeano de verdad** ✓ (`rapida-96.log`): un aldeano de prueba en la plaza, con el destino puesto a mano
**fuera** del anillo, se pasó **3 minutos** (75 muestras) dando vueltas por dentro — se quedó en **r=42** — y el portón
del este puso **`cerrado`** en **las 75 muestras** ✓. **Nunca lo abrió**, así que **nunca salió**.

**LA CAUSA, leída en el código y confirmada por esa medida** ✓: `VillagerGateGoal.vaACruzar` (**L486**) solo abre el
portón si el destino del aldeano está **al otro lado** del plano de la puerta. Pero el juego **no traza caminos por una
puerta de valla cerrada**, así que el destino nunca queda al otro lado y **el portón no se abre nunca**: es una
**dependencia circular** (no abre porque el camino no pasa; el camino no pasa porque no abre) ✓. En los portones que ya
existían (parcelas y anexo) no se nota porque el aldeano trabaja **a los dos lados** y acaba cruzándolos; **el muro no
tiene esa suerte: el pueblo no tiene nada que hacer fuera**, así que el círculo nunca se rompe ✓. Antes de I219 los
huecos del muro eran **aire** y el pueblo salía sin más: **al cerrarlos, lo encerré** ✓.

**ARREGLO** (`VillagerGateGoal`, **L504**, nuevo): para un **portón del muro**, si el aldeano y su destino están en
**lados distintos del recinto** (medido con `VillageGenerator.FENCE_RADIUS` y un margen de 6), **el portón se abre** —
sin mirar el plano de la puerta, porque el navegador todavía no puede haber trazado el camino ✓. Eso rompe el círculo:
se abre, el navegador replanifica, y cruza ✓. Para los demás portones **no cambia nada** (la regla nueva solo se aplica
a los cuatro del muro: `esPortonDelMuro`) ✓.

**Y LA TRAZA `[Gate]` AHORA DICE EL LADO** ✓ (**L368**), que es lo que permite medirlo en la partida del jugador:
`[Gate] <uuid> <nombre>: abro el porton <pos> (aldeano DENTRO) · destino=<pos> (destino FUERA) …` — con un portón del
muro, **`aldeano DENTRO · destino FUERA`** es la firma de que el pueblo está cruzando el anillo ✓.

**LO QUE NO SE HA MEDIDO, y es lo que queda** ✗: **que cruce**. Se intentó con **cinco corridas** y el instrumento no
aísla el cruce (cada intento lo delató su propio control): el aldeano recién nacido no sabe que está en el suelo
(`createPath` = `null`, y el control de dentro también fallaba); el destino puesto a `cota` cae **dentro del terreno**
de fuera (que está un bloque más alto) y el navegador no va; el **cerebro pisa** el `WALK_TARGET` cada tick; y con
`JOB_SITE` fuera el puesto salió mal colocado. **La medición queda para la partida del jugador** con la traza `[Gate]`
✓: hay que ver **`aldeano DENTRO · destino FUERA`** en un portón del muro y, después, al aldeano fuera ✓.

### I224 · EL PORTÓN DOBLE ABATIBLE: BLOQUE PROPIO (3 de alto, dos hojas)

**Lo pidió el jugador** (6-oct-2026): *«necesito que cambies los portones, que sean de 3 de ancho x 3 de alto y que sea
una puerta doble abatible personalizada (la vas a tener que crear)»* ✓. Y antes había elegido **compuerta con el latido**
(«C · Compuerta de hierro con el latido»), así que el portón lo abre y lo cierra el pueblo, no un goal.

**NUEVO BLOQUE `DoubleGateBlock`** (`com.chipoodle.devilrpg.block`, registrado como `devilrpg:porton_doble`):
- **Dos hojas** (`SIDE` = LEFT/RIGHT) de **1 de ancho × 3 de alto**: `LAYER` = LOW/MID/HIGH. Estado completo:
  `FACING` (perpendicular al muro), `OPEN`, `SIDE`, `LAYER` → **48 variantes** de blockstate, con sus 12 modelos
  ({cerrada, abierta} × {izquierda, derecha} × {bajo, medio, alto}).
- **Abate de verdad**: **cerrada** la hoja ocupa su celda entera (las dos juntas cierran el hueco); **abierta** ha
  girado 90° y se queda **de canto junto a su bisagra** (2 píxeles), que es por donde se pasa. La **forma de colisión es
  la misma geometría**: lo que se ve es lo que se cruza ✓.
- **Las nueve celdas van juntas**: `abatir` cambia las dos hojas por los tres pisos de una vez, y `playerWillDestroy`
  se lleva el portón entero si se rompe una celda (para que no queden hojas colgando) ✓.
- **Y no se rompe**: el juego sólo deja que un zombi rompa `DoorBlock` en difícil, y esto es un bloque propio, así que
  **el asedio tiene que abrir brecha en el MURO** ✓ — que es lo que pidió el jugador. Se le da la dureza del hierro.

**EL QUE LO ABRE ES EL LATIDO** (`VillageGenerator.abrirLosPortonesSegunElPueblo`), y aquí está el porqué de la
arquitectura: **si hay un aldeano a menos de 4 bloques, las dos hojas abaten; si no hay nadie, se cierran** ✓. No
depende del navegador ni del destino del aldeano: un goal que abra «si va a cruzar» necesita que el navegador le haya
trazado un camino **a través de una puerta cerrada**, y eso no pasa ✗.

**MEDIDO, y con dos fallos propios por el camino** ✓ (`rapida-114.log`):
- Las **cuatro** entradas tienen el portón: `83=porton_doble 84=porton_doble 85=porton_doble 86=cobblestone` ✓.
- **3 DE ANCHO × 3 DE ALTO**, que es lo que pidió el jugador ✓: el portón ocupa **tres celdas del anillo** (la entrada y
  una a cada lado) con **tres bloques**, uno por celda — la **hoja izquierda**, la **hoja derecha** y la **juntura del
  medio** (donde las dos hojas se encuentran al cerrar). Los tres son sólidos al cerrar, así que el hueco queda sellado
  de verdad ✓.
- Anillo: **`921 celdas | con muro 921 | PORTONES 19 | TAPADOS 0 | AGUJEROS 0 | racha 0`** ✓ y **`1` reconstrucción**
  (se estabiliza) ✓.
- **FALLO 1, medido**: con el hueco de **3 de ancho y sólo DOS hojas** el anillo se reconstruía **3200 veces en 3
  minutos** — el anillo del muro es de **una sola celda de grosor**, así que un hueco de 3 deja **3** celdas y la
  tercera quedaba abierta para siempre ✗. El arreglo no es encoger el portón: es **una pieza por celda** ✓.
- **FALLO 2, medido**: `asegurarMuro` y el que construye hacían **cada uno su cuenta**, y no coincidían (52
  reconstrucciones). Ahora la comprobación mira el **bloque que hay**, no una lista calculada aparte ✓.
- Y el instrumento pasó de marcar **`TAPADOS 17`** (falso) a **`TAPADOS 0`**: pedía aire en la capa del medio, que era
  la regla del portón de valla de una hoja; con el portón de tres capas la del medio **es una hoja** ✓.

### I234 · EL DAMERO ERA EL LÍMITE DEL MOTOR (−16 a 32), Y LA PUERTA ABIERTA ES UNA PIEZA

**Síntoma** (lo reportó el jugador): el portón salía con el **damero negro y magenta** —la textura de «modelo que
falta»— en una parte, y esa parte **no se movía**; el log del cliente decía `Unable to load model:
'devilrpg:block/porton_right_abierto_low' … java.io.FileNotFoundException` **con el fichero presente**, mismo tamaño y
mismo hash que el fuente ✓. **El mensaje miente: no faltaba ningún fichero.**

**LA CAUSA** ✓: Minecraft **sólo admite geometría de modelo entre −16 y 32 píxeles** en cada eje (`BlockElement`). Los
modelos repartían la hoja abierta entre las tres celdas, encadenadas, y las partes 1 y 2 llegaban a **−32 y −48** → el
motor **rechaza** el modelo y lo reporta como recurso inexistente ✗.

**La prueba, y es lo que hay que mirar** ✓: de los 12 modelos abiertos cargaba **sólo el de la bisagra**, el único cuyo
`from.x` es **exactamente −16** (el límite). Los 9 que fallaban estaban en −32 y −48 ✓. Cuando el reparto de fallos
coincide **exactamente** con los que se salen del rango, no hay nada que buscar en el disco.

**Y dos trampas del entorno** ✓: **`gradlew compileJava` NO copia los recursos** (eso es `processResources`, que sí
corre dentro de `runClient`); y Gradle copia **conservando la fecha del origen** en algunos casos, así que la fecha de un
fichero del build no prueba cuándo se copió. La comprobación de rango está en `tools/arnes/LEEME.md`: un segundo, y sin
abrir el juego.

**ARREGLO** ✓ (`tools/arnes/hacer_modelos_del_porton.py`): **una sola celda —la bisagra— dibuja la puerta entera**, de
**−16 a 32 = 48 píxeles = 3 bloques**, y las otras dos **no dibujan nada** con el portón abierto ✓. Y esa cara grande
usa la **textura ENTERA** (`u 0..16`), no el tercio de su celda: con el tercio salía **una sola puerta estirada a lo
largo de los tres bloques** (lo reportó el jugador: *«su imagen es de una sola puerta vanilla extendida en 3 bloques»*
✗); con la textura entera los tres bloques del panel enseñan sus tres paneles de puerta, igual que cerrado ✓.

**MEDIDO** ✓: 24 modelos, **0 con geometría fuera de rango**, 9 sin geometría (las celdas que no dibujan al abrir),
96 variantes y **0 referencias rotas**; el panel de la bisagra `[-16, 0, 0] → [32, 16, 2]` = 3 bloques ✓.

**LO QUE QUEDA, y es geometría, no un fallo** ✗: como la ventana del motor es **−16 … 32** y no **0 … 48**, el panel
queda **1 bloque a un lado del muro y 2 al otro**: **cruza el muro** en vez de abrirse entero hacia un lado (lo reportó
el jugador: *«se queda en medio del marco, no se abre totalmente a lado»*). Con geometría de bloque **no hay forma** de
tener 3 bloques **enteramente a un lado**. Las salidas son: (a) **2 bloques** hacia un lado; (b) que el propio portón
**ponga un bloque más** en la celda de al lado al abrirse (**3 bloques a un lado** ✓, coste: colocar y quitar 1 bloque,
con estado propio); o (c) una **entidad de bloque con renderizador**, que además daría el giro **suave**.

> ✅ **CERRADO (comprobado el 9-oct-2026)**: se tomó la salida **(c)**: el portón doble tiene **`PortonDobleBlockEntity`** y **`PortonDobleRenderer`** (I224, `blockentity/PortonDobleBlockEntity.java` L40 y `client/render/blockentity/PortonDobleRenderer.java` L48), el giro **se anima** (`HOJA_FUERA` separa la vista de la lógica, commit `b586a0d`, I232/I233) y la hoja abate entera sobre el canto del marco. Se deja la nota porque cuenta el camino, pero no es trabajo pendiente.

### I233 · EL PORTÓN ABIERTO ES UNA SOLA PIEZA Y SE PULSA EN TODA SU SUPERFICIE

**Lo reportó el jugador**: *«cuando se abre se ve en tres como si fueran 3 puertas que quedan apiladas… debería ser UNA
sola puerta abierta»* y *«la superficie donde hacer click es muy pequeña, tendría que ocupar toda la superficie»*.

**Y el hallazgo de fondo** ✓: **tres hojas son tres puertas**. Una puerta de 3 de ancho que gire como una pieza tiene que
salir del plano del muro, y el sitio donde va a parar está **fuera** de las 3 celdas del portón, así que cada hoja se
dibujaba a sí misma y se veían tres ✗.

**ARREGLO** ✓: la **silueta con la que se pulsa** (`DoubleGateBlock.getShape`) pasa a ser **la celda entera siempre**
—también abierto—, que es la forma que usa el juego para el rayo del ratón ✓; la colisión sigue vacía al abrir ✓. Y el
modelo abierto pasa a ser **una sola pieza** (ver I234, que es donde se cerró del todo).

**MEDIDO** ✓: `forma = AABB[0,0,0] -> [1,1,1]` también con el portón abierto, y `SIN COLISION` ✓.

### I232 · LA HOJA ABIERTA NO GIRABA: SEGUÍA EN EL PLANO DEL MURO

**Lo reportó el jugador** (6-oct-2026), y con la lógica ya funcionando: *«funciona correctamente cuando abro puedo
entrar y salir, y cuando cierro no puedo pasar… los marcos son correctos y la puerta se ve bien, una sola pieza. El
único problema es que no tienen animación de puerta abierta, es decir al abrir la puerta no gira en uno de los lados y
se pone abierta, sino que se queda en su lugar aunque se puede atravesar»* ✓.

**LA CAUSA, vista en los modelos** ✓: la hoja «abierta» **seguía dentro del plano del muro** — sólo se hacía **más
fina** (`x 0..2` en vez de `x 0..8`). O sea que **nunca salía del plano de la puerta**: no había ningún giro que ver ✗.
Medido en los ficheros antes del arreglo:

```
porton_left_cerrado_low    from=0,0,0  to=8,16,16
porton_left_abierto_low    from=0,0,0  to=2,16,16     <-- ¡misma orientación, sólo más fina!
```

**ARREGLO** ✓, en los **dos** sitios que tienen que decir lo mismo (el modelo es lo que se VE y `forma()` es la
geometría que el juego usa para la silueta y la colisión):
- **Los modelos** (`tools/arnes/hacer_modelos_del_porton.py`): la hoja **cerrada llena su celda** (`0,0,0 → 16,16,16`)
  y la **abierta gira 90° y queda PERPENDICULAR al muro** — 8 píxeles metida en el paso **por la normal** y sólo 2 de
  canto **en la línea del muro**, pegada a su bisagra ✓.
- **`DoubleGateBlock.forma`**: lo mismo en la geometría del juego, con `ABANICO = 8` (lo que la hoja ocupaba de ancho al
  estar cerrada) por la normal y `GROSOR = 2` por la línea del muro ✓.

**MEDIDO EN EL JUEGO** ✓ (`rapida-144.log`), leído de la **forma** del bloque (no de la colisión, que a propósito está
vacía para poder pasar):

| estado | caja (en la celda) |
|---|---|
| **cerrada** | `1.00 × 1.00 × 1.00` — la celda entera ✓ |
| **abierta, hoja izquierda** | `x 0.00+0.50`, `z 0.00+0.125` → **8 por la normal, 2 por el muro = PERPENDICULAR** ✓ |
| **abierta, hoja derecha** | `x 0.00+0.50`, `z 0.875+0.125` → perpendicular en el otro canto ✓ |
| **colisión abierta** | **SIN COLISIÓN** → se pasa ✓ y el centro de la celda queda **LIBRE** ✓ |

**Lo que NO se puede hacer con modelos de bloque** ⚠️ **ESTA NOTA ES VIEJA Y YA NO ES VERDAD — SE DEJA POR ESCRITO
PARA QUE NADIE REPITA EL CAMINO** (corregida el 9-oct-2026, y el que lo cazó fue el jugador: *«¿no el interpolado del
portón ya estaba? es lo que hicimos desde ayer»* ✓). Aquí decía que el cambio era **instantáneo** y que un giro
**interpolado** necesitaba una **entidad de bloque con su renderizador** («obra bastante mayor») ✗. **Eso se hizo** en
las rondas siguientes: el portón doble tiene **`PortonDobleBlockEntity`** y **`PortonDobleRenderer`** ✓, el cierre **se
anima** (`HOJA_FUERA` separa la **vista** de la **lógica** y el modelo solo vuelve cuando el giro termina, commit
`b586a0d`) y el giro quedó **verificado con números** (hoja rígida de 3 bloques, eje del muro perpendicular al `FACING`,
commit `35e15db`) ✓. O sea: **el giro suave SÍ está**; lo que se puede dar por bueno o retocar es cómo se ve, y eso lo
mira el jugador en su partida (el arnés no tiene ventana).

### I231 · LA ALDEA YA CONSTRUIDA NO SE CURABA: `asegurarMuro` SOLO MIRABA EL MURO

**El caso del jugador** (6-oct-2026): probó el portón en su partida y **el click funcionaba** —el registro lo demuestra,
seis aciertos alternando `ABIERTO`/`CERRADO`— pero **el portón no abría**: parecía volver a su sitio y no dejaba pasar.
Y no había **ni una** línea `[Porton] abro/cierro el porton del muro`, así que **no era el latido cerrándolo** ✓.

**MEDIDO, y el código estaba bien** ✓ (`rapida-141.log`, aldea nueva): el barrido del portón hace
**`abatir en …: encontradas=9 cambiadas=9`** — abre **las nueve hojas** de una vez, en las dos orientaciones ✓. O sea
que el fallo **no estaba en el portón, sino en que su aldea tenía portones de una versión ANTERIOR** (construidos antes
de los arreglos I226–I229) y **nadie los cambiaba** ✗.

**LA CAUSA** ✓: `asegurarMuro` (la única pieza que reconstruye el muro en el latido) **solo miraba el muro**: contaba
celdas selladas y, si el anillo estaba entero, **se iba sin tocar nada**. En su aldea el muro está entero y los portones
están mal → `921 de 921` → **no hacía nada, y los portones viejos se quedaban para siempre** ✓. Es el fallo de fondo: un
arreglo en el generador **no llega a las aldeas ya construidas** si la comprobación no sabe ver lo que hay que arreglar.

**ARREGLO** ✓ (`VillageGenerator.asegurarMuro`): además del muro, se comprueba **que los portones estén bien puestos**:
1. las **TRES celdas** de cada entrada tienen que tener bloque de portón ✓, y
2. **ningún** bloque de portón puede estar fuera de ellas — ni **corrido de columna** ni **en la misma columna a otra
   altura** (la franja buena es `cota … cota+2`) ✓. Esto es lo que caza los portones superpuestos de versiones
   anteriores, que es como quedaban al moverse la cota ✓.

**MEDIDO, las dos caras** ✓:
- **No dispara bucle** en una aldea sana (`rapida-142.log`): **0 reconstrucciones** y el anillo
  `921 | con muro 921 | PORTONES 25 | AGUJEROS 0` ✓.
- **Y sí caza un portón viejo** (`rapida-143.log`): plantado uno a mano **en la columna de la entrada pero 12 bloques
  más arriba**, el latido dijo **`solo 921 de 921 … portones mal puestos: true`**, reconstruyó (**1473 restos
  quitados**) y el portón viejo **`SE HA LIMPIADO`** ✓.

**Y una traza para medir el abatido en la partida** ✓ (`DoubleGateBlock.abatir`): la línea del click dice «paso a
ABIERTO» **siempre**, así que no distinguía «abre entero» de «abre sólo la hoja que pulsas». Ahora `abatir` escribe
**`encontradas=N cambiadas=M`** y qué celdas tienen **otro `FACING`** — que es lo que dejaría hojas quietas ✓.

### I228 · LA CAUSA DE VERDAD DEL «MARCO DE 5 BLOQUES»: EL PORTÓN SE CONSTRUÍA VARIAS VECES, CORRIDO

**Lo reportó el jugador** (6-oct-2026), y teniendo razón: *«la puerta tiene un marco de 5 bloques de ancho, el bloque
del extremo izquierdo tiene traspasado un tronco. No puedes decir que es algo viejo porque es una nueva partida.
Además al darle click derecho a la puerta, suena como si abriera pero no abre y no me deja pasar. Cabe decir que se ve
como si hubiera varias puertas una detrás de otra a lo largo del marco.»* ✓. **Y era verdad en una partida nueva**: el
fallo se reproducía desde cero ✓.

**MEDIDO con trazas en una aldea NUEVA** ✓ — el generador construía el portón **varias veces, cada una corrida una
celda**:

```
entrada 532,0,646  -> celdas 532,63,645  532,63,646  532,63,647
entrada 532,0,647  -> celdas 532,63,646  532,63,647  532,63,648   <-- ¡otra vez, corrido!
entrada 471,0,708  -> celdas 470,63,708  471,63,708  472,63,708
entrada 470,0,708  -> celdas 469,63,708  470,63,708  471,63,708   <-- ¡y otra!
```

**LA CAUSA**: el bucle del muro llamaba a `entrance` por **cada celda que creyera entrada**, y `entrance` calcula las
tres celdas del portón **a partir de la celda que le pasan**. Como el anillo tiene las celdas **duplicadas**
(`fillCardinal` añade el inicio de cada tramo) y los bordes de la entrada pasaban el filtro, el portón se levantaba
**2–3 veces con una celda de desfase**, y eso es exactamente lo que se ve: **un marco más ancho de lo que toca y
«varias puertas una detrás de otra»** ✓. Y con las hojas de tres construcciones superpuestas, el click abría unas y
dejaba otras cerradas — de ahí que **sonara y no dejara pasar** ✓.

**ARREGLO** ✓: los portones se construyen **una sola vez por entrada**, de una **lista cerrada** (las cuatro entradas
cardinales, `portonesDelMuro`), y el bucle del muro solo **salta** las tres celdas de cada portón ✓. Y las tres celdas
se calculan **a lo largo del eje del muro**, sin ambigüedad (`celdasDelPorton` pregunta el eje al propio anillo), en vez
de «las tres más cercanas» — que en la entrada empataban en distancia y salían **en abanico** ✓.

**MEDIDO, aldea NUEVA, después del arreglo** ✓ (`rapida-132/133.log`):

| medida | antes | después |
|---|---|---|
| celdas de portón por entrada | **12** (4 de ancho) ✗ | **9** (3×3) ✓ |
| construcciones por entrada | 2–3, corridas ✗ | **1** ✓ |
| las 4 entradas | distintas entre sí ✗ | `63=porton_doble 64=porton_doble 65=porton_doble 66=cobblestone` en las cuatro ✓ |
| anillo | — | `921 celdas | con muro 921 | PORTONES 25 | TAPADOS 0 | AGUJEROS 0 | racha 0` ✓ |
| reconstrucciones del muro | — | **0** (estable) ✓ |
| click | sonaba y no abría ✗ | **abre** (el estado cambia y el portón abate las nueve) ✓ |

### I226 · LOS TRES FALLOS DEL PORTÓN QUE REPORTÓ EL JUGADOR (y la textura repartida)

**Lo reportó el jugador** (6-oct-2026): *«las puertas no están bien. hay troncos que se traslapan en ellas, parece que
son de la pared de una versión anterior. También no parece que sea una sola pieza, pues los 3 bloques al darles click
derecho cada una se abre o cierra independientemente dependiendo de a quién se le dé el click. La textura está mal
puesta, lo ideal es que la textura cubra la superficie de los 3 × 3 bloques de la puerta.»* ✓. Los tres son ciertos, los
tres eran míos, y los tres están arreglados ✓.

**1 · LOS TRONCOS QUE SE SOLAPABAN** ✓. El bucle del muro saltaba solo **la celda de la entrada**, no las **tres** del
portón, así que a las otras dos les ponía sus troncos — justo los que se veían cruzados sobre las hojas ✗. Ahora el
bucle pregunta por **las tres celdas** (`esCeldaDePorton`) y las llena `entrance` entero ✓. **MEDIDO**: las cuatro
entradas son `83=porton_doble 84=porton_doble 85=porton_doble 86=cobblestone`, **sin un solo tronco** en la columna ✓, y
el anillo queda `921 | con muro 921 | PORTONES 33 | TAPADOS 0 | AGUJEROS 0` ✓.

**2 · CADA BLOQUE SE ABRÍA POR SU CUENTA** ✓. `abatir` barría **2 celdas** en el eje del muro (la geometría de un
portón de dos hojas de 1 de ancho) cuando el del muro tiene **3**, así que movía solo las hojas de una mitad y el resto
se quedaba como estaba ✗. Ahora barre **las tres celdas a los dos lados de la que se pulsa** y los tres pisos: da igual
cuál de las nueve se pulse, **abate entero** ✓. Lo mismo en `playerWillDestroy` (romper una celda se lleva el portón) ✓.

**3 · LA TEXTURA, REPARTIDA POR LA SUPERFICIE DE 3×3** ✓. Cada bloque cogía **la textura entera**, así que salía
repetida tres veces en horizontal y tres en vertical ✗. Ahora cada bloque coge **su trozo**, con una propiedad nueva
(`JUNTURA`) que dice si es la celda del medio o una de fuera:
- **en vertical**: cada piso coge su tercio (low/mid/high) ✓;
- **en horizontal**: la celda de fuera de la hoja izquierda coge el **primer tercio**, la **JUNTURA** el **del medio** y
  la celda de fuera de la derecha el **último** ✓.
- **MEDIDO**: los tres trozos **suman 16,00 de 16 px** (`0→5,33`, `5,33→10,67`, `10,67→16`), o sea que **la textura
  cubre la superficie de los 3×3 sin repetirse y sin dejar nada a medias** ✓. El fleje de hierro cruza los tres bloques
  de lado a lado y la aldaba cae partida en la juntura, que es donde van las dos hojas ✓.
- El generador pone **cada hoja con su papel** (izquierda en la celda de fuera izquierda, juntura en el medio, derecha en
  la de fuera derecha), y los modelos (18) y las variantes (96) los genera un script versionado ✓:
  `tools/arnes/hacer_modelos_del_porton.py`.

**4 · Y ES DESTRUCTIBLE, COMO PIDIÓ EL JUGADOR** ✓: *«puede ser totalmente destructible como las puertas de las casas,
es decir los zombies pueden intentar romperla hasta que lo consigan, pero también los zombies pueden romper las
paredes»*. El portón está en el **anillo del muro** (r=62), y el anillo es **exactamente la zona que
`protegidoPorLaAldea` deja rompible**, así que el asedio **ya puede picarlo** ✓ — no hubo que tocar la regla del jugador
(«dentro no se pica, el muro sí»). Y se le cambia la dureza: **puerta de roble** en vez de hierro, para que caiga al
mismo ritmo que los troncos del muro (es una puerta, no una plancha blindada) ✓. **MEDIDO** (`rapida-118.log`): la ola
rompe `oak_log` y `cobblestone` (el muro) y **la milicia los mata a los ocho**, sin que ninguno tenga que llegar al
portón ✓.

**TEXTURA PROPIA, DE ROBLE OSCURO** ✓ (6-oct-2026, lo pidió el jugador: *«que sea de roble oscuro»*):
`devilrpg:textures/block/porton_doble.png` — 16×16 RGBA, **tablones de roble oscuro con dos flejes de hierro
remachados y la aldaba en el centro** (la paleta es la del roble oscuro del juego: `#6B4A2A`, `#5C3F22`, `#4A331B`,
`#33230F`). Los **12 modelos** apuntan a ella y **los tres pisos cogen su tercio** de la misma textura, así que el
portón se ve **de una pieza** aunque sean tres bloques de alto ✓.
- **MEDIDO**: no hay **ni un aviso de modelo ni de textura** en el registro de la corrida (`rapida-115.log`) ✓, y la
  textura viaja al recurso del mod (`build/resources/main/assets/devilrpg/textures/block/porton_doble.png`) ✓.
- **Y sigue todo en pie**: `921 celdas | con muro 921 | PORTONES 19 | TAPADOS 0 | AGUJEROS 0` y **1 reconstrucción** ✓.
- La herramienta que la genera queda versionada (`tools/arnes/hacer_textura_del_porton.py`): escribe el PNG con la
  **librería estándar** (zlib + struct), porque en esta máquina no hay PIL ✓ — así la textura se puede retocar con
  números y no a mano.

### I223 · LA VERDAD MEDIDA DEL PORTÓN: NO HAY DEPENDENCIA CIRCULAR (y el arreglo de I222 no era por eso)

**Aquí me equivoqué en I222 y lo digo**: allí escribí que el portón cerrado **no dejaba trazar camino** y que eso era
una dependencia circular. **Es falso, y está medido** ✗.

**MEDIDO** (`rapida-102.log`), con dos aldeanos de verdad y **la misma pregunta** —*¿sabes llegar a la celda del
portón?*— con el portón **cerrado** y luego **abierto**:

| estado del portón | camino a la celda del portón |
|---|---|
| **cerrado** | **SABE**, 4 nodos ✓ |
| **abierto** | **SABE**, 2 nodos ✓ |

O sea: **el portón cerrado NO bloquea el pathfinding** — lo que hace es encarecer el paso (4 nodos contra 2), no
impedirlo ✓. La causa de que el aldeano de prueba de I222 no saliera no era el pathfinder.

**Y LO QUE DE VERDAD PASA, medido en una partida normal** ✓ (`rapida-103.log`, 3 minutos, la aldea entera):

```
[Gate] aperturas del pueblo: 0
```

**El pueblo NO abre ni un portón en toda la corrida** — y la explicación es la más simple: **en esa aldea el pueblo no
tiene nada que hacer fuera del muro**. Sus oficios están dentro (kiosco, taberna, huerta, almacén, mina, corral,
arboleda) y **ningún aldeano pide ir al campo**, así que ni se acerca a los portones ✓. No es que estén bloqueados: es
que **no los usa** ✓.

**LO QUE ESTO CAMBIA** ✓:
- El muro cumple su función **sin depender de que el pueblo salga**: **el asedio tiene que romperlo** (medido: pica
  `oak_log` y `cobblestone`, 0 puertas rotas, y la milicia lo mata) ✓.
- El arreglo de I222 (`vaACruzar` abre el portón del muro si el destino está al otro lado) **sigue siendo útil**, pero
  su motivo es otro: el portón se abre **en cuanto el aldeano quiere salir**, en vez de esperar a que se acerque a 2,6
  bloques, así que el que tenga un motivo **no se queda pegado a la puerta** ✓. No arregla ninguna circular, porque no
  había tal circular ✗.
- Y **la prueba del cruce de I222 se retira como prueba**: no medía lo que decía. Lo que **sí** queda es la traza
  `[Gate]` con el **lado** (`aldeano DENTRO · destino FUERA`), que es la que dice, en la partida, si el pueblo cruza ✓.




**Lo decidió el jugador** (6-oct-2026): *«cerrar el anillo y el asedio tenga que abrir brecha»* ✓. Es el pendiente de
los huecos, y lo primero fue **medir**, como él pidió ✓.

**MEDIDO, y el muro NO estaba** ✓. Recorriendo el MISMO anillo que construye el mod (`VillageGenerator.anilloDelMuro`,
muestreo angular de 720 muestras + relleno cardinal) y **desde dentro del juego** (no leyendo el guardado, que me falló
tres veces) ✓:

| dónde se miró | resultado |
|---|---|
| firma de muro (troncos/adoquín) en r=62, de cota−30 a cota+30 | **NO HAY** ✗ |
| troncos por radio (r=20..90, de 5 en 5) | r=30:2, r=35:1, r=40:4, r=45:7, r=50:1, r=55:2, r=90:9 — **bosque suelto, ningún anillo** |
| columnas enteras de 4 celdas del anillo (y=60..95) | terreno natural: `stone`, `dirt`, `snow` |
| **censo de lo construido en 200×200** | `dark_oak_planks=370 oak_log=197 cobblestone=181 stone_bricks=152 …` → **la aldea SÍ está** ✓ |

**LA CAUSA, de las que se ven en el código** ✓: el muro se levanta en `fence()` con
`baseY = cotaDeLaPlaza(level, center)` (**L6928**), y en una aldea construida hace tiempo **esa cota era la del CENTRO
(63)** mientras el suelo del pueblo subió después a **83** (medido en el registro: *«kiosco de la plaza colocado al nivel
del pueblo 83»*): el muro se levantó a **63** y **el pueblo creció veinte bloques POR ENCIMA de él** — quedó
**enterrado** ✓. Y la única ruta que lo reconstruye a la cota buena, `rehacerMuro` (**L6979**), **solo se llama desde la
migración** (`VillageManager` L2364), que **corre una sola vez por aldea** ✓: pasada ya, **nadie volvía a levantar el
muro** ✓. Comprobado con trazas temporales en las dos rutas: **ni `fence()` ni `rehacerMuro()` se ejecutaban** en la
partida de medida ✓.

**ARREGLO** ✓:
- **`VillageGenerator.asegurarMuro`** (**L6885**, nuevo): recorre el anillo y **cuenta** en cuántas celdas hay firma de
  muro a la cota de verdad (la cota y los dos bloques de arriba). Si están **≥ 90 %**, no toca nada; si no, llama a
  `rehacerMuro`, que limpia los restos de la línea del muro y lo levanta entero. El listón del 90 % y no del 100 % es a
  propósito: **los 9 agujeros que quedan son los cuatro portones** y **no se cierran** ✓ — son la puerta del pueblo.
- **Y SE LLAMA DESDE `manageNearby`** (**L1034**), **no** desde `tickVillageLife`: el latido del pueblo está detrás de
  `isUnderAttack`, de `hayEnemigosDentro` y de `vivos > 0`, así que **solo corre con la aldea EN PAZ** ✓. Un arreglo del
  muro metido ahí **no correría justo cuando hace falta** (con el asedio dentro) y una aldea vacía no lo levantaría
  **nunca** ✓ — es el mismo fallo de sitio que ya está documentado para las camas y los nombres (I183). Se descubrió
  midiendo: con el arreglo dentro del latido, **0 de 921** celdas tras ocho corridas ✓.

**MEDIDO, la reparación** ✓ (`rapida-75.log`, con el latido en marcha):

```
el muro NO esta a la cota 83 (solo 0 de 921 celdas del anillo lo tienen): se reconstruye a su nivel
muro reconstruido al nivel del pueblo 83 (0 restos quitados)
```

(el `0 restos quitados` dice que **no había nada que limpiar**: el muro viejo está enterrado fuera de la banda, no
estorbaba ✓). Y a partir de ahí:

| medida | antes | después |
|---|---|---|
| firma del muro en y=83 | **0 de 921** ✗ | **912 de 921** ✓ (capas `83=912, 84=912, 85=446, 86=9`) |
| agujeros | todo el anillo | **9**, repartidos **ESTE=3 SUR=2 OESTE=2 NORTE=2** — **los cuatro portones** ✓ |
| racha más larga de agujeros seguidos | — | **2** (no queda ninguna brecha accidental) ✓ |
| **el centro de la aldea** | 470, 63, 646 | **470, 63, 646** — **NO se ha movido** ✓ (I7) |

**Y EL ASEDIO YA TIENE QUE ABRIR BRECHA** ✓ (`rapida-76/78.log`, 8 asaltantes a r=60):

| | sin muro (I214) | con el anillo cerrado |
|---|---|---|
| bloques que pican | nieve y hielo del terreno | **`cobblestone` y `oak_log`** — **el muro** ✓ |
| entran | **8 de 8** andando ✗ | entran rompiendo el muro y por los portones ✓ |

**El lector independiente lo confirma** ✓ (`anillo_del_muro.py` sobre el guardado `run/world` — el MISMO dato por otra
vía, y aquí el lector sí funciona): `LA BASE DEL MURO ES y=83 (912 de 921 celdas)`, y **los 9 agujeros caen EXACTAMENTE
en las cuatro entradas cardinales** — `(532,646)` ×3, `(470,708)` ×2, `(408,646)` ×2, `(470,584)` ×2 — con rachas de
**1** ✓.

**LO QUE QUEDA ABIERTO, dicho claro** ✗: los **cuatro portones siguen siendo paso libre**, así que un asaltante que
llegue a un portón **entra sin romper nada**. Eso es coherente con *cerrar el anillo* (los portones son la puerta, y
tienen su función: por ahí sale y entra el pueblo), pero **no** con que el asedio *tenga que* abrir brecha. Decidir si
los portones se cierran —y con qué (portones que el pueblo abre, o muralla maciza)— es una decisión de diseño del
jugador, y **no se toca sin que la tome** ✓.

> ✅ **CERRADO (comprobado el 9-oct-2026)**: el jugador tomó la decisión y se hicieron **portones de verdad**: primero puertas de valla que el asedio **no puede** abrir ni romper (I219: `PORTONES 9 | AGUJEROS 0`, **0** puertas rotas, «solo rompiendo el muro») y después el **portón doble abatible** (I224), que abre y cierra el pueblo (`VillageGenerator.abrirLosPortonesSegunElPueblo` L8567). Se deja la nota porque cuenta el camino, pero no es trabajo pendiente.

### I217 · LA TRAZA DE LA MILICIA (para poder contarla, no deducirla)

**Lo pedía el pendiente 5** ✓: *«que el reparto escriba `[Milicia] aldea N: X espadachines y Y arqueros equipados`, para
poder contarlos en el registro en vez de deducirlo»*. Vive en `VillageManager.repartirGuardia` (**L3216**, el reparto
alterna los tipos en el bucle de alistamiento: `i % 2 == 0 ? ESPADACHIN : ARQUERO`) y **solo escribe cuando el reparto
cambia** —el latido reparte cada 10 s y repetir la misma línea sería ruido que tapa lo demás ✓.

**Y escribe los guardias DE VERDAD, no los que el bucle cree haber alistado** ✓: al final se cuentan los que llevan la
marca de la milicia (`VillagerGuardGoal.esGuardia` y `tipoDe`) y se escriben los dos números juntos, para que la traza
**enseñe** una discrepancia en vez de esconderla ✓.

**MEDIDO** (`rapida-54.log`):

```
[Milicia] aldea 0: 0 espadachin(es) y 0 arquero(s) de 0 sobrante(s) de 12 aldeano(s), milicia hasta 7
          | alistados DE VERDAD: 0 (0 espadachin(es), 0 arquero(s))
```

**Y el cero NO es un fallo: es la regla del reparto** ✓. El pueblo tiene **12 adultos** y los **puestos fijos** (los
sitios por oficio, de `VillageGenerator.puestosPorOficio()`) se llevan a todos, así que **no hay sobrantes** y sin
sobrantes **no hay milicia** ✓ — es lo que el propio método documenta: *«con 5 aldeanos —los que tiene una aldea sana— no
hay guardia: hacen falta crías, o sea una aldea que crece»* ✓. La traza deja ese caso **escrito** en vez de silencioso,
que es justo lo que hacía falta para poder contarlo ✓.

**Lo que NO se ha visto todavía** ✗: una milicia **con gente dentro** en el registro. Para eso hace falta una aldea **con
sobrantes** (crías que crezcan, o más adultos que puestos), y la partida de medida de 3 minutos no los tiene. Queda
anotado con lo que hay que buscar: `[Milicia] aldea N: 2 espadachin(es) y 2 arquero(s) …` ✓.

### MILICIA · **LA REMESA INICIAL ES UNA TABLA, Y TRAE EL EQUIPO DE ARRANQUE** (5-oct-2026)

**Lo que pidió el jugador**: *«dale a cada aldea también 2 arqueros y 2 guerreros con armaduras de cuero, las espadas de
madera, como iniciales; y conforme se vayan integrando más y se vayan fabricando mejores armas y armaduras y vayan
entrenando, irá creciendo»* ✓.

**Lo que YA existía** (comprobado, no supuesto ✓): `VillagerGuardGoal` tiene los dos roles (`ESPADACHIN = 0`,
`ARQUERO = 1`, L69-71 ✓), se **equipa del almacén** (espada y escudo, o arco y flechas, **y la armadura que el pueblo
tenga fabricada, pieza a pieza**, L50-51 ✓), y **se le ve el equipo** (`GuardVillagerModel` + `GuardVillagerRenderer` ✓).
O sea: **el crecimiento que pide ya está** ✓ — el miliciano coge del almacén y mejora solo cuando el herrero forja ✓.

**Lo que faltaba era el ARRANQUE** ✗: al nacer la aldea el almacén no tenía equipo, así que los primeros guardias
salían sin nada. **Clase donde vive la remesa**: `com.chipoodle.devilrpg.world.VillageStorage`
(`remesaInicialDelAlmacen`, L238 ✓), llamada desde `VillageManager` L2704-2708 ✓ — y la de la despensa es
`VillagePantry.remesaInicial` ✓ (llamada en `VillageGenerator` L373-375 y L10156-10159 ✓). Las dos son **idempotentes**:
solo rellenan un contenedor VACÍO ✓.

**ARREGLO (extensible a propósito ✓)**: la remesa pasa de tres llamadas sueltas a una **tabla de entregas** con
«qué, cuánto y **para qué**» ✓, y el reparto es un bucle de tres líneas que no cambia nunca ✓. **Añadir algo al futuro
es UNA línea más** ✓ (mejor armadura, otra arma, lo que venga ✓) sin tocar goals ni almacén ✓. Y trae el equipo de
arranque de la milicia: **2 juegos de cuero** (casco, peto, grebas, botas ✓), **2 espadas de madera** ✓, **2 escudos** ✓,
**2 arcos** ✓ y **64 flechas** ✓ → los cuatro primeros milicianos (2 espadachines + 2 arqueros ✓) salen equipados como se
pidió, y a partir de ahí **mejoran solos** con lo que fabrique el herrero ✓.

### ASALTANTE EN EL AGUA · **LA ESPERA DE 2 SEGUNDOS, CORREGIDA** (5-oct-2026)

**El jugador**: *«cuando están en el agua se quedan ahí y avanzan muy lento»* ✗ — y su aclaración: *«deben desplazarse a
velocidad normal y no deben dudar tanto para ocupar estas herramientas»* ✓.

**La causa, en el código** ✓: `AggressiveZombieEntity.EscapeWaterGoal` (**L851** ✓) tenía

```java
private static final int STUCK_TICKS_BEFORE_TRYING = 40;   // ← DOS SEGUNDOS quieto antes de reaccionar ✗
private static final int MAX_ESCAPE_TICKS = 200;           // ← y a los 200 ticks se rinde ✗
```

No es que naden despacio ✗: es que **esperan a estar atascados** ✓ — 40 ticks (2 s ✓) plantados en el agua antes de
intentar salir ✓, que es exactamente lo que se ve desde fuera ✓.

**ARREGLO**: la espera baja a **8 ticks** ✓ (menos de medio segundo ✓) → reacciona **ya** ✓ y no se queda plantado ✓. Es
la misma familia del «empujón del latido» de los aldeanos ✓, que ya funcionó ✓.

**QUEDA ABIERTO, en el mismo sitio** ✗: el **nado en sí** (que avance a velocidad normal mientras está en el agua ✓, sin
depender de la navegación de vanilla ✗) y el **`MAX_ESCAPE_TICKS = 200`** ✓ (que se rinda y se quede parado ✗) — los dos
son el siguiente trozo ✓, y van con la misma medida: la traza dirá cuántos asaltantes salen del agua y en cuántos ticks ✓.

> ⚠️ **ESTA NOTA YA ESTÁ CERRADA (comprobado el 9-oct-2026)**: el nado se midió en **I235** — el goal **arranca 3 veces**
> y **saca al monstruo del agua en 2-4 ticks**, y el `MAX_ESCAPE_TICKS` dejó de ser el que decidía ✓. Se deja la nota
> porque cuenta el camino, pero **no es trabajo pendiente** ✗. (Lo cazó el jugador con el portón: las notas viejas de
> «queda abierto» hay que comprobarlas contra el acta antes de dártelas por pendientes.)

### ASALTANTE Y EL MURO · **la regla que falta, con su predicado ya hecho** (5-oct-2026)

El jugador: *«solo el muro perimetral es rompible; una vez dentro ya no puede romper nada»* ✓.
`BreakBlockGoal` está en **`AggressiveZombieEntity` L1021** ✓ y el predicado que decide «dentro del recinto» **ya existe**
✓ (`VillageManager.dentroDelRecinto(...)`, el que usa `hayEnemigosDentro` ✓) → la regla es **una línea** ✓: si está dentro,
no rompe ✓. Anotado para aplicarlo con el resto de los atravesadores ✓.

### LO QUE NO EXISTE (y hay que crear) ✗

Buscado en todo `src`: **no hay** ningún goal de **escalera de bloques**, **túnel** ni **puente** ✗ — solo
`EscapeWaterGoal` (L851 ✓) y `BreakBlockGoal` (L1021 ✓). O sea que «que no duden en usar escalera, túnel o puente» ✗ es
**trabajo nuevo** ✓: tres atravesadores con la forma de los que ya hay ✓ (goal interno, decide en el mismo tick, sin
tanteos ✓) y a velocidad normal ✓.

### ASALTANTE Y EL MURO · **LA DUDA DE 3 SEGUNDOS, CORREGIDA** (5-oct-2026)

**El jugador**: *«no tarde tanto en romper el muro, o para hacer una escalera o para cavar un túnel o para hacer un
puente… no deben dudar tanto para ocupar estas herramientas»* ✓.

**La causa, en el mismo sitio** ✓: `AggressiveZombieEntity.BreakBlockGoal` (**L1021** ✓), en su primera constante:

```java
private static final int BREAK_EVERY_TICKS = 60;   // "evaluar romper cada 3 s" ✗ ← TRES SEGUNDOS dudando
```

Y en ese mismo bloque el proyecto ya tenía **medido con el arnés** (L1067-1069 ✓) que, con un muro de 15 bloques delante y
el objetivo al otro lado, el asaltante **lo RODEA** y **no rompe ni un bloque en 3 minutos** ✗ — o sea: la duda no era
una impresión del jugador, estaba medida ✓.

**ARREGLO**: la evaluación baja de **60 a 10 ticks** ✓ (de 3 s a **medio segundo** ✓) → **no duda**: decide en el acto,
rompe lo que le estorba y sigue hacia el centro ✓ (su prioridad ✓). Es la misma familia de los dos arreglos anteriores
(el empujón del latido de los aldeanos ✓ y la espera del agua ✓): **quitar la espera**, no tocar la velocidad ✓.

**QUEDA ABIERTO, en el mismo bloque** ✗:

> ⚠️ **LOS TRES PUNTOS DE ESTA LISTA YA ESTÁN CERRADOS** (comprobado el 9-oct-2026): el 1, **I210/I211** ✓ (la regla del
> muro perimetral, medida); el 2, los tres atravesadores de **I212/I213** ✓ (y sus arreglos posteriores, **I238** la
> escalera, **I239** el pico contra su propio puente y **I242** la salida del pozo); y el 3, **I215/I235** ✓ (el nado).
> Se deja por el camino que cuenta, **no como trabajo pendiente** ✗.

1. ~~**La regla del muro perimetral** ✓ (el jugador: *«solo el muro perimetral es rompible; una vez dentro ya no puede
   romper nada»* ✓): el predicado **ya existe** ✓ (`VillageManager.dentroDelRecinto`, el que usa `hayEnemigosDentro` ✓)
   → falta ponerlo en la decisión de romper de L1072-1090 ✓.~~ **CERRADO el 5-oct-2026: ver el apartado siguiente.**
2. **Escalera de bloques, túnel y puente**: **no existen** ✗ (buscado en todo `src` ✓, solo hay `EscapeWaterGoal` L851 y
   `BreakBlockGoal` L1021 ✓) → **tres atravesadores nuevos** ✓ con la forma de éstos ✓ y a velocidad normal ✓.
3. **El nado a velocidad normal** ✗ y el `MAX_ESCAPE_TICKS = 200` ✓ (que se rinda y se quede parado ✗) → **hecho en
   I215** (más abajo).

### I291 · EL GOLEM QUE NACE DENTRO DE UNA COLUMNA DEL KIOSCO (arreglo preparado, pendiente de aplicar)

Reporte: *«uno de los golems SIEMPRE se spawnea en una de las columnas de la aldea y recibe daño por sofocación, en
TODAS las aldeas»* ✗. **Causa localizada con su línea** ✓: `VillageGenerator` **L7867** convoca al golem en
**`center.offset(4, 0, 4)`** ✓ y las **cuatro columnas del kiosco** están **justo a ±4 del centro** ✓ → **siempre** cae
dentro de un pilar ✓✓ (de ahí el «en todas las aldeas» ✓). El método `spawnIronGolem` (**L5615-5628**) ya intenta
esquivarlo (*«comprobar que quepa, para que no se asfixie»* ✓) con `spawnY` + `huecoLibre`, pero **falla en ese caso** ✗.
**El arreglo está PREPARADO** ✓ (`.migration-tools/i291_golem.py`, **sin aplicar todavía** ✗): comprobar que la celda está
libre **de verdad** (aire, aire encima, suelo firme debajo ✓) y, si no, **buscar hueco en seis celdas a la redonda** ✓;
si no hay ninguno, **no convocarlo y avisar** ✓ (mejor eso que uno asfixiándose ✓). **Medida**: golems nacidos en una celda
**no libre** = **0** ✓ (y su salud estable ✓).

> ✅ **CERRADO (comprobado el 22-oct-2026)**: la entrada histórica se conserva, pero el arreglo **ya está aplicado**.
> Los postes reales están a **±3**, no a ±4; el fallo era que la comprobación antigua no medía la **caja AABB** del
> golem. Ver **I291-bis** al final: huella 7×7 excluida, `level.noCollision(...)` sobre la caja completa y apoyo sólido.
> Evidencia `golem-fresh-20261022-1920` (semilla 9201, golem `(83,97,5)`, vivo 200 ticks).

### I292 · RESTOS DEL TERRENO VIEJO **FLOTANDO** EN LA ALDEA (reporte del jugador, 11-oct-2026)

Reporte: *«spawnea la aldea y aparecen bloques que no se borraron flotando en la aldea, que son del terreno anterior»* ✗
— o sea: al fundar/levantar una aldea quedan **bloques sueltos del terreno de antes** en el aire ✓.

**LO QUE YA EXISTE (y por eso NO es que no se limpie, es que se limpia de menos)** ✓:
- El **«Solar limpio»** de cada casa (`VillageGenerator`, en `placeVanillaHouse`: airea **la huella de la plantilla** y
  cuatro bloques por encima ✓).
- El **cimiento** al final de la construcción: `afianzarElSuelo(level, center, FENCE_RADIUS + 24, cota)` ✓ (I182 ✓).
- Y la **reparación** de la aldea, que ya traza `REPARADA (quitados N bloques de restos por encima del nivel del pueblo)`
  ✓ (medido: 6.298 bloques en una corrida del arnés ✓).

**LA SOSPECHA, ya con fundamento** ✓: esas tres limpiezas trabajan **por huella** (la casa, el recinto, la pasada de
reparación ✓) y **no por “esto está flotando”** ✗ → un bloque del terreno viejo **fuera de las huellas** (o por encima del
techo, donde la limpieza no llega ✓) **se queda** ✓. **Medida que hay que hacer**: contar, en una aldea del arnés,
bloques **flotando** (con aire debajo y fuera del **plano** de la aldea ✓) — antes y después del arreglo ✓. El arreglo
robusto: una pasada **por flotación** (no por huella ✗) sobre el recinto, **quitar lo que no esté en el plano** ✓ —
respetando lo que haya puesto el jugador ✗ (que es la regla de siempre: solo lo que no es suyo ✓).

### I299 · LA GRANJA: EL AGUA ESTÁ **FUERA** DE LA COMPUERTA, Y LA COMPUERTA NECESITA **DUEÑO ÚNICO**

Reporte del jugador (11-oct-2026): *«los granjeros se siguen atorando cuando quieren entrar a la granja cuando hay agua
debajo de ellos y las puertas de las granjas abren y cierran como locas»* ✗. Medido, y **el proyecto ya sabía de esto** ✓
(dos reportes anteriores del mismo jugador):
- **`VillageGenerator` L161-162**: *«el granjero **trepaba la valla** en vez de entrar por la compuerta»* ✓ — y **L672-676**,
  la otra causa: la **altura del escalón** de la compuerta ✓.
- **La acequia** es `PLOT_WATER_ROW` (**L153**) y `esAguaDeLaAcequia` (**L680**) la limita a `dx > 0 && dx < PLOT_WIDTH-1`
  → **los extremos quedan fuera a propósito** ✓.
- **Y las compuertas de la parcela están en `bx ± r`** (**L4127/L4136** ✓) — sobre la línea de la acequia y **abriendo
  hacia FUERA** ✗ → el agua que pisa el granjero **no está en la parcela, está fuera** ✓ (la aldea 1 es la del lago, y su
  registro lo dice: `no consigue llegar a … (alcanza=NO; **pies=water** cabeza=air suelo=dirt)` ✓).

**DOS ARREGLOS DE RAÍZ** ✓: **(1)** el **suelo de fuera de cada compuerta, firme y seco** (la receta de `afianzarElSuelo`
aplicada a las cuatro compuertas ✓) — *medida*: 0 fallos de llegada con `pies=water` y 0 celdas de agua en las entradas ✓;
**(2) DUEÑO ÚNICO de la compuerta** ✗→✓: hoy `VillagerFarmGoal` se la abre él mismo (**L151-152** ✓) **y** `VillagerGateGoal`
también ✗ —medido en su registro: `corriendo=[VillagerFarmGoal VillagerGateGoal]` y `METIDO en la puerta` **cada segundo** ✓—
así que **la lleva el goal de la granja** y el de portones **cede** ✓ — *medida*: 0 líneas con los dos sobre la misma
compuerta ✓. Y el **goal único** que pidió el jugador (centro → escaneo → plantar → cosechar → reparar → acumular →
bonemeal **con reserva** → tres granjeros, una granja cada uno ✓) **conserva el reparto que ya existe**
(`miParcela` **L1151**, `bancalSinDueno` **L1172** ✓).

### I298 · LAS CAMAS DE MÁS SE QUITAN **ANTES** DE CAPTURAR EL PLANO (el obrero ya no las repone)

`VillageGenerator`: el barrido de camas se llama **también en la pasada de construcción**, antes de `terminarGrabacion`
(junto a `posarFarolesFlotantes`) ✓. **Causa medida** en el registro del jugador: `El obrero repuso
Block{minecraft:red_bed} en BlockPos{x=531, y=63, z=566}`, una y otra vez ✗ → **el obrero repone lo que dice el PLAN** y el
barrido (I271/I272) iba en el **latido**, o sea **después** de capturarlo: uno quita y el otro pone, para siempre ✓. Con el
barrido dentro de la pasada, **el plano nace sin esas camas** ✓; y en una aldea ya construida el plano **se recaptura en la
siguiente reparación** (ver el comentario de `posarFarolesFlotantes` ✓), así que la pelea termina sola ✓. *Medida*: 0
líneas `El obrero repuso … red_bed` ✓.

### I297 · EL ASALTANTE NO GASTA EL TÚNEL EN **MADERA**

`AggressiveZombieEntity.breakBlockAt` (**L320**, **la única puerta** por la que pasan los tres caminos de picado ✓), junto
a las otras reglas «no se pica» (el muro protegido y los tablones del asalto, I239 ✓): si el bloque es de las **etiquetas
del juego** `LOGS` o `LEAVES`, **no se pica** ✓ (cubre cualquier madera, también de mods ✓). **Causa medida**: en el
registro del jugador había asaltantes gastando su presupuesto de 40 bloques en los **árboles** que tocan el anillo
(`pica Block{minecraft:oak_log} en 949, 63, 943 (le quedan 35)` ✓) y **no abrían nada** de la muralla ✗. *Medida*: 0
bloques de madera en las trazas de `pica Block` ✓.

### I302 · LA GRANJA: LO QUE PEDÍA EL JUGADOR **YA ESTABA**, Y LO ROMPÍAN DOS FALLOS

Petición literal del jugador (11-oct-2026): *«¿tan difícil es crear un goal que meta al granjero al centro de la granja,
escanee la superficie, plante las vacías, coseche las listas, repare las rotas, acumule hasta no tener espacio, genere
bonemeal del excedente de semillas guardando algo para la siguiente plantada, y que los tres granjeros se repartan una
granja cada uno sin estorbarse?»* ✓. **Medido: casi todo eso YA ESTÁ en `VillagerFarmGoal`** ✓ — y con **sus propias
palabras** citadas en el código:

- **Planta** en la tierra vacía, con semillas del inventario **o de la despensa** (**L43** ✓).
- **Llena el compostero** con las semillas que le **sobran** (trigo y betabel): *«es de donde sale…»* (**L46** ✓).
- **RESERVA PARA LA SIGUIENTE PLANTADA** ✓: `SEMILLAS_MAX = 8` (**L85** ✓), `SEMILLAS_PARA_COMPOSTAR = 8` (**L99** ✓) y el
  comentario de **L110**: *«Si la despensa tiene MÁS semillas que esto, se lleva unas cuantas para el compostero: es la
  **reserva**…»* ✓ — afinada además con **un reporte suyo anterior**: *«se están acumulando demasiadas semillas; lo ideal
  es que 2/3…»* (**L102-104** ✓, medido: 261 de trigo y 425 de betabel en su guardado ✓).
- **Reparto por parcela** ✓ y **una granja por granjero**: `miParcela` (**L1151** ✓) y `bancalSinDueno` (**L1172** ✓) — y en
  su registro de esta noche se ven **tres** granjeros reclamando **tres** estaciones distintas ✓.
- Y lleva **lo cosechado a la despensa** y **trae recambios** ✓ (trazas medidas en su registro: `El granjero: Guardo 9 en
  la despensa` ✓, `Trajo 7 del almacen a la despensa` ✓).

**ENTONCES, ¿POR QUÉ SE ATORABA?** ✗✓ — porque **dos fallos le destruían la faena**, y son los que van arreglados en esta
misma tanda: **(i)** el **paso de la compuerta encharcado** (I300 ✓: se quedaba con `pies=water` y `alcanza=NO` ✗) y
**(ii)** **dos goals peleándose por su compuerta** (I301 ✓: `corriendo=[VillagerFarmGoal VillagerGateGoal]` con `METIDO en
la puerta` **cada segundo** ✗). Un granjero que no consigue **entrar** no puede plantar, ni cosechar, ni abonar ✓✓.

**LO QUE SÍ FALTA DE SU LISTA** ✗ (y es un cambio de diseño, no un arreglo): **«meterse al centro y ESCANEAR la
superficie»** — hoy trabaja **celda a celda** (y por eso da tirones con el plan y con la puerta ✓). Se hará como estado
único (`yendoAlCentro → escaneando → faena`) con el **escaneo cacheado** ✓, y su medida es la que ya existe: `[Huerta]
parcelas al nivel N: 0 celda(s) SIN SEMBRAR, 0 PISOTEADA(s)` ✓ **más** `0` fallos de llegada con `pies=water` ✓.

### I301 · UN SOLO DUEÑO POR COMPUERTA: LAS DE LAS PARCELAS SALEN DE LA LISTA DEL GOAL DE PORTONES

`VillagerGateGoal.portonesDelAnexo`: se construye su lista **filtrando las compuertas de las parcelas**
(`VillageGenerator.portonesDeLosBancales`, **L8652**) de la lista única (`todosLosPortones`, I4 ✓) → este goal se queda
con **el corral, el gallinero y los cuatro portones del muro** ✓ y la compuerta de la parcela **la lleva la granja** ✓.
**Causa medida**: el granjero ya se la abre él mismo (`VillagerFarmGoal` **L151-152** ✓) y con los dos goals abriéndola, la
puerta abría y cerraba como loca ✗ (*«estaba METIDO en la puerta … se la abro para que salga»* **cada segundo** ✓). Se hace
en su **lista propia** para no tocar el **despeje del hueco** ni el **filtro del plano** (I54 ✓), que siguen usando
`todosLosPortones` ✓. *Medida*: 0 líneas con los dos goals sobre la misma compuerta y 0 `METIDO en la puerta` de granjeros ✓.

### I305 · LOS «TRONCOS FLOTANDO» **NO SON DEL LEÑADOR**: ES LA MURALLA VIEJA UNA CAPA POR DEBAJO DE LA COTA

Reporte del jugador (11-oct-2026): *«el leñador cuando corta un árbol no corta todos los troncos y quedan troncos
flotando, dando un aspecto irreal»* ✗. **Medido en su guardado** (`build/troncos_flotando_aldea.py`, solo lectura, aldea
0 en (566,566) cota 63, radio 80): **408 troncos flotando** ✗ — y son **TODOS `oak_log`**, **TODOS en la capa 61**
(**)una capa POR DEBAJO de la cota**) y **formando LÍNEAS** ✓✓:

```
(503, 61, 563) (503, 61, 564) … (503, 61, 569)
(504, 61, 555) (504, 61, 556) … (504, 61, 574)
```

**Eso no es un árbol mal talado** ✗: es la **muralla/valla VIEJA de la aldea, una capa más abajo** ✓✓ — el mismo caso que
su reporte del **terreno anterior** (punto 5: *«aparecen bloques que no se borraron flotando en la aldea, que son del
terreno anterior»* ✗). Y encaja con lo que su registro dice del leñador, que **sí está funcionando** ✓:

```
[Village] El lenador: talo 5 tronco(s) (5 de la columna y 0 que colgaban) y desramo 44 hoja(s)
[Village] El lenador: remato 3 tronco(s) que quedaban colgando alrededor del tocon 522, 63, 549
```

O sea: **la regla de I24 funciona** ✓ (tala la columna, **remata** lo que cuelga y desrama ✓) — lo que el jugador ve
**no lo pone el leñador** ✗, lo dejó **una migración** hace capas ✓.

**CONSECUENCIA PARA EL ARREGLO** ✓ (y es la lección de I302 otra vez: hay que medir **de quién** es el síntoma antes de
tocar ✗): **no** hay que tocar la regla del leñador ✓ — hay que quitar **la muralla vieja que quedó por debajo de la cota**,
y eso es **la receta del punto 5** ✓ (auditor + retrofit, como se hizo con los **faroles** flotantes: `auditarFarolesFlotantes`
+ `posarFarolesFlotantes` ✓): un **auditor** que cuente los troncos/restos por debajo de la cota que forman línea y un
**retrofit** que los quite **solo si no son parte de nada vivo** (ni árbol con copa, ni construcción, ni algo del jugador ✗).
*Medida del lote*: **0 troncos de muralla vieja por debajo de la cota** ✓ (hoy: **408** ✗) y **0 troncos flotando** en la
aldea ✓ — y el leñador **se queda como está** ✓ (su medida propia: troncos sin apoyo tras una tala = 0 ✓).

### I307 · EL HAMBRE **NO** ES UN FALLO DE ENTREGA: LA CADENA FUNCIONA Y LA ALDEA SE RECUPERA SOLA

Cierre del punto 8 ✓, medido en **su propio registro** (`run/logs/latest.log`), que decide entre las dos causas que
quedaban (¿la **entrega** o la **economía**? ✗):

```
[Village] El granjero: Trajo 7 del almacen a la despensa        <- DEL ALMACÉN A LA DESPENSA ✓
[Village] El granjero: Guardo 1 / 9 / 7 en la despensa          <- DE LA COSECHA A LA DESPENSA ✓
[Village] El cocinero: cogio 4 tronco(s) del almacen para el ahumador (aldea 1; quedan 124 en el almacen)
[Village] La aldea 0 vuelve a tener comida                      <- SE RECUPERA SOLA ✓
```

Y los números del propio registro: **3** veces `Guardo N en la despensa` ✓, **1** `Trajo N del almacen` ✓ y **1**
cocinada ✓ — o sea **la cadena entera funciona** ✓ (cosecha → despensa, almacén → despensa, cocina ✓) y el almacén
**no está seco** (124 troncos ✓ para el ahumador).

**CONCLUSIÓN, y cambia el arreglo del punto** ✓✓: **no hay que tocar la entrega** ✗ — lo que pasó es **economía tensa**:
el pueblo produce **a oleadas** (los cultivos tardan en crecer ✓) y come **de forma continua** ✓, con el **asedio** de por
medio (los aldeanos parados ✓, I296) y **13 bocas** ✗ → la despensa llegó a **0** (y a comerse las reservas ✓: `RESERVA_PAN`
16 puntos, `RESERVA_VEGETAL` 32 ✓) y luego **se recuperó sola** en cuanto entró la cosecha ✓✓.

**LO QUE TOCA, entonces, es dimensionar el colchón con la población** ✗ (no tocar la cadena ✓): hoy las reservas son
constantes (`VillagePantry`: `RESERVA_PAN = 4` = 16 puntos, `RESERVA_VEGETAL = 16` = 32 ✓) y **no miran cuántas bocas
hay** ✓ — con **13 aldeanos** eso es un colchón de apenas unos minutos de consumo ✗. La opción robusta es que el objetivo
de despensa **escale con el número de aldeanos** (y que, por debajo del colchón, el pueblo **racione** en vez de
vaciarse ✓), y **su medida es directa**: en una corrida del arnés, la traza `Aldea N: comida M puntos` **no debe bajar
del colchón** ✓ (hoy baja a 0 ✗) y **0** avisos de `pasa hambre` ✓ con el pueblo comiendo ✓. **No se toca ninguna
constante sin esa medida** ✓ (regla de la casa).

### I308 · EL INVOCADOR: **TIENE HOGAR Y SE GUARDA** — HAY QUE IMPONERLE SU RADIO DE 24 AL ACTUAR

Reporte del jugador (11-oct-2026), aclarado por él mismo: *«no estaba el invocador en la guarida, al lado de la última
aldea que visité»* ✗ y **sí** estaba *«sacrificando animales para expandir la infección»* ✓. Medido en el código
(`SculkCultivatorEntity`) y en su registro:

- **Su propia clase declara la regla** ✓: `WORK_RADIUS = 24` —*«Radio en el que el cultivador trabaja (**respecto al núcleo
  de su guarida**)»* (**L77-78** ✓)— y **L62-64**: *«aparece **SOLO en las guaridas**… **cría una granja macabra**:
  alimenta a los animales **de la guarida**»* ✓.
- **Y SÍ guarda el hogar** ✓: **L151** *«"Hogar" (núcleo de su guarida): patrulla un radio alrededor»*, y **L210-212**
  explica por qué es imprescindible guardarlo: *«Sin guardarlo, un guardián que sobrevive a un reinicio de la partida
  **se queda sin "hogar"**, muere sin avisar y **el sello nunca se rompe**»* ✓.
- **En su registro, la Guarida 0 está pegada a su aldea** ✓ (`[Lair] Guarida 0 pre-generada en {576, 71, 680}`, núcleo
  `{576, 63, 680}` ✓, a unos **114 bloques** del centro de su aldea) y el guardián `bbcf9e3b…` **trabaja** ✓:
  *«retoma la faena…»*, *«vuelve al trabajo: siembra de catalizadores»* y **«adopta 1 animal(es) nacidos en el corral como
  ganado de la guarida»** ✓.

**EL ARREGLO, y es su propia regla** ✓: **imponer el radio**. El cultivador solo puede **adoptar y sacrificar** animales
que estén **dentro de `WORK_RADIUS` (24) de su hogar** ✓ y, si se aleja más, **vuelve al núcleo** ✓ — así no puede irse al
**corral del pueblo** (que es lo que el jugador ve ✗) y su guarida no se queda vacía ✓. Se hace en los **dos** sitios
donde actúa: el **sacrificio** (su traza `[Sculk] Sacrificio en {} alimentó N catalizador(es)`, **L368** ✓) y la
**adopción** (`adopta N animal(es)…` ✓), con **la misma condición** en los dos ✓ (una sola puerta, como en `breakBlockAt`
del asaltante, I297 ✓).
*Medida del lote*: **0 sacrificios** y **0 adopciones fuera del radio de 24** ✓ y **0** cultivadores a más de 24 del
núcleo de su guarida ✓ (hoy puede alejarse sin freno ✗).

### I309 · EL PROPIO CÓDIGO CONFIESA EL CASO DEL JUGADOR: «EL GUARDIÁN LO CAZA POR LA PLATAFORMA»

Remate del punto 9 ✓ (I308), y el sitio donde hay que poner el candado **no** es el sacrificio ✗ — es **antes**: en la
elección de **a quién persigue**. Lo dice el **propio comentario** de `SculkCultivatorEntity.feedNearbyCatalysts`
(**L365-367** ✓):

> *«Se registra SIEMPRE, aunque no hubiera ningún catalizador cerca: si no, un sacrificio **lejos del corral** (cuando
> **el ganado se escapa** y **el guardián lo caza por la plataforma**) no dejaba ni una línea en el log y parecía que el
> guardián no estaba sacrificando nada.»* ✗

O sea: **está escrito en el código** que el guardián **persigue al ganado que se escapa** ✗✓ — que es, palabra por
palabra, lo que el jugador vio (*«estaba sacrificando animales para expandir la infección»* ✓, lejos de su guarida ✗, con
la guarida al lado de su aldea ✓). Y en `feedNearbyCatalysts` (L347-370 ✓) se ve el mecanismo: **el sacrificio alimenta
los catalizadores que haya cerca de donde murió el animal** ✓ — así que **la infección crece donde cae el animal**, no
donde está la guarida ✗✓.

**EL CANDADO, entonces, va en la PERSECUCIÓN** ✓ (no en el sacrificio ✗): el guardián **solo puede tener como objetivo**
un animal que esté **dentro de `WORK_RADIUS` (24) de su hogar** ✓, y si él mismo se aleja más de ese radio, **deja de
perseguir y vuelve al núcleo** ✓. Es su propia regla declarada (L77-78 ✓) y deja el sacrificio **donde tiene que caer**:
en la guarida ✓. *Medida del lote*: **0 cultivadores a más de 24 del núcleo** ✓, **0 sacrificios fuera del radio** ✓ y
**0 adopciones** de ganado del pueblo ✓ (hoy el código admite lo contrario ✗).

### I310 · LOTE DE PRUEBAS (CORRIDA 192): EL PLAN DE LAS CAMAS **FUNCIONA**, Y QUEDAN DOS HUECOS MEDIDOS

Primer lote con **todo compilado** (`BUILD SUCCESSFUL` ✓ — el cliente soltó el jar ✓) y corrido **sobre una copia de la
aldea del jugador** (`tanda-rapida.ps1 192`, sin banderas: el banco copia `run\saves\New World` a `run\world` ✓,
`run\saves` intacto ✓).

**LO QUE SALE BIEN** ✓✓ (con sus números, antes → después):
- **`El obrero repuso red_bed` : 4 líneas cada pocos segundos ✗ → **0** ✓✓ — **el arreglo del PLAN (I298) funciona** ✓:
  el barrido va en la pasada de construcción y el plano nace sin esas camas ✓.
- **CAMAS ENCIMA DEL TEJADO (≥ 72)**: **4 mitades ✗ → 0** ✓✓ (la regla por altura, I271 ✓).
- Y el barrido de **restos por debajo de la cota** (I306 ✓) **corre** ✓: **16 trazas** de `N tronco(s) POR DEBAJO de la
  cota … (quitados)` ✓.

**LOS DOS HUECOS, medidos y con su causa** ✗:
1. **CAMAS EN LA CALLE: 4 mitades ✗ → 3** ✗ (no 0). **Causa**: una cama son **DOS celdas** (pie y cabecera ✓) y el
   barrido quita **la mitad que encuentra** ✓ → deja la otra colgando ✗ (4 → 3 = se quitó **una** mitad ✓✓). **Arreglo**:
   al encontrar una cama suelta, quitar **la cama ENTERA** (las dos celdas ✓) — es el arreglo de raíz y la medida pasa a
   **4 → 0** ✓.
2. **TRONCOS FLOTANDO: 408 ✗ → 398** ✗ (solo 10 ✓). **Causa medida en la traza**: el retrofit corrió en **otra** aldea
   (`Aldea en 470, 63, 646: 4 tronco(s) POR DEBAJO de la cota 46 (quitados)` ✓ — **la del arnés** ✗) y **no** en la del
   jugador: el sitio donde lo puse (la pasada de la **pesquera**, junto a `posarFarolesFlotantes`) **no se ejecuta** para
   su aldea en esta corrida ✗✓ — el mismo problema de ámbito que ya tuvo el barrido de camas (I285 ✓). **Arreglo**: llevar
   el retrofit a un sitio que **siempre** corra para cada aldea (el **latido**, como red de seguridad del barrido de
   camas ✓), además de en la pasada ✓.

**Y lo que NO ha salido en esta corrida** (ni bien ni mal, simplemente no hubo ocasión ✗): `el muro NO se repone` (0 ✓ —
no hubo asedio en esa aldea), `la cota sube de` (0 ✓ — el camino de pantano no se pisó) y `golem de hierro en` (0 ✓ — su
aldea no se reconstruyó). **No se dan por medidos** ✓: sus medidas siguen pendientes de una corrida con asedio y con una
aldea nueva de pantano ✓ (la próxima del lote).

### I312 · CORRIDA 194, CON EL CENTRO EN **SU** ALDEA: EL RETROFIT CORRE (2874 QUITADOS) Y QUEDA UN MATIZ MEDIDO

La corrida 193 **no movió nada** ✗ y la causa era **el montaje, no el código** ✓: el latido de una aldea **solo corre con
un jugador dentro**, y el jugador de pega del arnés estaba en **la aldea del arnés** ✗ (el mismo caso de I285 ✓). Con el
**centro movido a su aldea** (copía temporal del arnés, `CENTRO = 566,63,566` ✓, nunca se sube ✓) la corrida **194** sí
mide su aldea ✓✓:

```
[Village] Aldea en 566, 63, 566: 24 celda(s) del paso de las compuertas afirmadas (secas y firmes…)
[Village] Aldea en 566, 63, 566: 2874 tronco(s) POR DEBAJO de la cota 63 (quitados) — restos de un trazado viejo
[Village] Aldea en 566, 63, 566: 11 / 10 / 10 / 12 tronco(s) POR DEBAJO de la cota 63 (quitados)   ← el latido repasa
```

**LO QUE ESO VERIFICA** ✓✓: **(a)** el **paso de las compuertas** (I300) afirmó **24 + 1** celdas en su aldea ✓ (el agua
de las entradas, arreglada ✓); **(b)** el **retrofit de restos** (I306) **corre en su aldea** ✓ y quitó **2874** troncos de
trazados viejos ✓; y **(c)** de la corrida anterior sigue en pie el mejor número de todos: **`El obrero repuso red_bed` = 0**
✓ (el plan de las camas, I298 ✓).

**EL MATIZ QUE QUEDA, medido** ✗: el contador de `build/troncos_flotando_aldea.py` **sigue diciendo 408** ✗ — y la razón
está en la **regla**, no en el barrido ✓: el retrofit mira **estrictamente POR DEBAJO de la cota** (`y = cota-1 … cota-16`
✓) y esos 408 están **EN la cota** ✗ con **aire debajo** (flotando ✓) → no los toca ✓✓. **El arreglo del matiz**: incluir
**la propia cota** en el barrido **cuando no haya nada sólido debajo** ✓ (un tronco sobre aire está flotando, crezca donde
crezca ✓) — es la misma condición de "flotando" que ya usa el auditor ✓. *Medida*: **408 → 0** ✓.

**Y la lección del montaje, para no repetirla** ✓: **toda medición sobre su aldea exige el centro del arnés en su aldea**
(copía temporal ✓) — sin eso, el latido no corre allí y el número **no se mueve aunque el código esté bien** ✗✓ (me pasó
en 192/193 y ya me pasó con las camas en I285 ✓).

### I314 · HALLAZGO DE MÉTODO: UNA CORRIDA SUELTA **NO** MIDE LOS BARRIDOS — SE MIDE LA **SEGUNDA** (`-Conservar`)

Continuación de I312/I313, y esto es tan importante como un arreglo ✓. La corrida **195** (con el centro en su aldea ✓ y
el barrido extendido a la cota ✓) dio los contadores **sin mover**: **408** troncos flotando ✗ y **4** mitades de cama en la
calle ✗ — y las trazas solo enseñaban el **paso de las compuertas** (24 ✓), **ni una** del barrido de restos ni de las
camas ✗ (que en la corrida **194** sí salían: 2874 ✓).

**LA CAUSA ES DEL MÉTODO, NO (todavía) DEL CÓDIGO** ✓✓: **cada corrida arranca copiando la partida otra vez** (sin
`-Conservar` el banco borra la copia y la vuelve a copiar ✓), así que el pueblo **vuelve a migrar/capturar su plano desde
cero** ✓ y **las pasadas son condicionales** (dependen del estado de cada aldea en ese instante: si ya está «al día», no
hacen nada ✗) → **comparar una corrida suelta es ruido** ✗✓, y me ha hecho dudar dos veces de arreglos que están bien (y
una vez di por bueno un número que no lo era ✗).

**LA FORMA CORRECTA, y la dice el propio banco** ✓ (comentario de `tanda-rapida.ps1`, L15-17 ✓): *«con `-Conservar`, la
primera corrida deja el mundo **ya migrado** y las siguientes miden el pueblo **ASENTADO**»* ✓ → o sea:
1. **Una corrida sin banderas** (copia su partida y la migra ✓) — es la que «hace el trabajo» ✓.
2. **Y una segunda con `-Conservar`** (mide el pueblo **asentado** ✓) — **esa** es la que hay que contar ✓.
Y las dos, **con el centro del arnés en su aldea** (copia temporal ✓, I312 ✓) — si no, el latido no corre allí ✗.

**LO QUE QUEDA, entonces, en la cola de pruebas** ✓: correr el par (sin banderas + `-Conservar`) y contar en la segunda:
**408 → 0** troncos flotando ✓, **4 → 0** mitades en la calle ✓, **0** `El obrero repuso red_bed` ✓, y —en una corrida con
**asedio** y con **aldea nueva**— `0` reconstrucciones del muro ✓, `0` sofocaciones ✓, `0` madera en los túneles ✓ y
`1` haz por aldea ✓.

### I315 · EL INVOCADOR: EL TRABAJO Y LA ADOPCIÓN **YA ESTÁN LIMITADOS POR RADIO** — FALTA VER QUÉ GOAL LO LLEVA AL PUEBLO

Continuación de I308/I309 ✓, y el candado tiene que ir **en otro sitio** del que parecía ✗: medido en su clase
(`SculkCultivatorEntity`), **lo que ya está acotado** es:
- **`nearbyAnimals()` (L593-597)**: *«Animales vivos **dentro del radio de trabajo** (el "ganado" de la granja)»* ✓ — usa
  un radio alrededor de **su** centro ✓.
- **La adopción**: *«Adoptar como ganado a lo que aparezca **DENTRO del foso del corral**»* (**L387-388** ✓).
- **Y la persecución de amenazas**: `ThreatTargetGoal` (**L412** ✓), *«como el `NearestAttackableTargetGoal` vanilla, pero
  con el **radio de amenaza**»* ✓ — es para **amenazas** (jugadores y similares), no para ganado ✓.

**CONCLUSIÓN, y cambia el sitio del arreglo** ✓✓: **el radio no es lo que falla** ✗ — lo que hay que ver es **qué goal**
lleva al guardián a por animales **que no son de su guarida** ✗ (el caso del jugador: el **corral del pueblo**, a 114
bloques de la guarida ✓). Los candidatos, con sus líneas, para leerlos seguidos ✓: **`BreedAnimalsGoal`** (**L385** ✓,
*«la única situación en la que criar más es la forma de desbloquear la granja»* ✓), el **sacrificio** (`feedNearbyCatalysts`,
**L347-370** ✓, que alimenta los catalizadores **donde cae el animal** ✗) y el **`LIVESTOCK_TAG`** (el rebaño del corral,
**L602** ✓). El arreglo será, otra vez, **una sola puerta** ✓: que el guardián **solo pueda cazar/adoptar** animales que
estén **dentro de su radio de trabajo** ✓ (la condición que **ya usa** para el ganado ✓) — y su medida no cambia:
**0 sacrificios y 0 adopciones fuera del radio de 24** ✓ y **0** guardián a más de 24 de su núcleo ✓.

### I316 · EL CANDADO DEL INVOCADOR VA EN SU **`setTarget`** (LA PUERTA ÚNICA)

Remate del sitio, medido leyendo sus dos goals ✓:
- **`BreedAnimalsGoal` (L886)**: su `canUse()` trabaja con **`cult.livestock()`** ✓ = *«el rebaño del corral: solo los
  animales marcados como ganado (`LIVESTOCK_TAG`)»* (**L602** ✓) → **NO** es el que va a por los animales del pueblo ✗
  (cría **su** rebaño ✓; y L385 ya lo dice: *«la única situación en la que criar más es la forma de desbloquear la
  granja»* ✓).
- **Y la puerta única existe** ✓: **L155** habla de *«Objetivo al que se ha renunciado por inalcanzable (**ver
  `setTarget`**)»* → hay un **`setTarget` propio** en la entidad ✓, que es por donde pasa **todo** objetivo que se pone
  (amenaza **o animal** ✓), igual que `breakBlockAt` en el asaltante (I297 ✓) y `puertaValidaMasCercana` en los portones
  (I301 ✓).

**EL ARREGLO, entonces, es una sola condición en `setTarget`** ✓: si el objetivo es un **`Animal`** y está **fuera del
radio de trabajo respecto al hogar** → **no se acepta** ✓ (se ignora y el guardián sigue con su faena ✓). Así el guardián no
puede salir a por el **ganado del pueblo** ✗ (el caso del jugador, con el corral a 114 bloques ✓) y el sacrificio cae
**donde tiene que caer**: en su guarida ✓ (porque `feedNearbyCatalysts` alimenta los catalizadores **donde muere el
animal** ✓, **L347-370** ✓).
*Medida*: **0 sacrificios y 0 adopciones fuera del radio de 24** ✓ y **0** guardián a más de 24 del núcleo ✓ — la misma de
I308 ✓, ahora con el sitio exacto ✓.

### I318 · EL PAR DE CORRIDAS (196 + 197): **LAS CAMAS, CERRADAS** (0 Y 0); EL CONTADOR DE TRONCOS **NO SE MUEVE** (y se dice)

Primer **par de corridas** hecho como manda el banco (I314 ✓): **196 sin banderas** (copia su partida y hace el trabajo ✓)
y **197 con `-Conservar`** (mide el pueblo **asentado** ✓), las dos con el **centro del arnés en su aldea** (I312 ✓),
sobre `run\world` y **sin tocar `run\saves`** ✓.

**LO QUE QUEDA CERRADO** ✓✓ — **las camas de su aldea**:
```
CAMAS EN LA CALLE (capa 63, x=531) : 4  ✗  ->  0  ✓✓
CAMAS ENCIMA DEL TEJADO (>= 72)     : 4  ✗  ->  0  ✓✓
```
O sea: **los dos medios del reporte A están cerrados y medidos en su partida** ✓ (con el arreglo del **plan**,
I298 ✓, para que el obrero no las reponga ✓, y la regla de las **mitades huérfanas**, I311 ✓).

**LO QUE **NO** SE MUEVE, y no se da por bueno** ✗: el contador de `build/troncos_flotando_aldea.py` sigue diciendo
**408** (408 → 408 ✗) y en la 197 **no hay traza** del retrofit (solo el paso de las compuertas: 1 celda ✓). **Dos
posibilidades, y hay que medir cuál** ✗ (no se elige a dedo):
1. **El retrofit no corre** en el pueblo asentado (las pasadas son **condicionales** ✗, y ya me engañó una vez: I314 ✓).
2. **El contador cuenta otra cosa**: su definición es «tronco **sin nada sólido debajo en su columna**» ✓ — que incluye
   troncos **POR ENCIMA de la cota** ✗ (vigas de edificios, postes ✓), y el retrofit mira **de la cota hacia abajo**
   (L313 ✓) → si los 408 están **arriba**, el retrofit hace bien en no tocarlos ✓✓ y **el contador es el que está mal
   definido** ✗.
**La medida que lo decide** ✓ (barata): volcar **la capa de cada uno de los 408** ✓ (una línea) — si están por encima de
la cota, es el contador ✗; si están por debajo y siguen ahí, es que el barrido no corre ✓.

### I320 · EL RETROFIT QUITA LOS 408 Y **ALGO LOS VUELVE A PONER**: ES **EL PLAN** (LA MISMA LECCIÓN QUE LAS CAMAS)

El par de corridas nuevo (**198** sin banderas + **199** con `-Conservar` ✓, centro en su aldea ✓) da un resultado que
**no cuadra** ✗ y que, al mirarlo, **explica los dos items que quedaban** ✓✓:
- **TRONCOS FLOTANDO: 408 → 408** ✗ — **igual que antes** del arreglo de I319 ✗.
- **CAMAS EN LA CALLE: 0 (en la corrida 197 ✓) → 4 otra vez** ✗.

**Y la explicación es la misma para los dos** ✓✓: **algo los VUELVE A PONER** ✗ — y ese algo es **el PLAN de la aldea**,
que es exactamente lo que descubrí con las camas (I298 ✓: *«El obrero repuso Block{minecraft:red_bed} en
BlockPos{x=531, y=63, z=566}»* **cada pocos segundos** ✓) y por lo que aquel arreglo funcionó (**poner el barrido ANTES
de capturar el plano** ✓). Aquí pasa lo mismo: el retrofit **quita** los 408 ✓ (la corrida 194 lo midió: **2874 quitados**
✓) y **el obrero/la reparación los repone**, porque **el plano todavía los pide** ✗✓.

**LO QUE TOCA, y ya sé hacerlo** ✓: **el mismo arreglo que las camas** — que el barrido de restos corra **antes de
`terminarGrabacion`** ✓ para que **el plano nazca sin ellos** ✓, y que en una aldea ya construida **el plano se recapture**
con el mundo ya limpio ✓. **No hay que tocar la regla del barrido** ✓ (I319 ya la dejó buena: los 408 son de `y=61`, por
debajo de la cota, y ahí tronco = resto ✓) — **lo que falla es el ORDEN**, y es el mismo fallo de orden que las camas ✓.

**Y una nota honesta sobre las medidas** ✗: las corridas **no son reproducibles una a una** ✓ (la 197 dio camas 0 y la
199 dio 4, con el mismo código de camas ✓) — porque el estado del pueblo cambia entre corridas (reparaciones, plan,
errands ✓). Por eso la medida buena no es «una corrida» sino **la traza** ✓ (`N tronco(s) POR DEBAJO de la cota … (quitados)`
✓) **más** el contador **después de que el plano esté limpio** ✓; y mientras el plano siga pidiendo esas piezas, el
contador **no puede** llegar a 0 por mucho que el barrido las quite ✗✓.

### I365 · TRAZA DE **«ABRE BRECHA EN EL MURO»**: SE CIERRA LA INSTRUMENTACIÓN (once trazas)

Último hueco ✓: con las trazas anteriores se veía que **pica a 62/63** ✓, pero **no** si ese bloque **es el muro** ✗ — y la
medida que pide el objetivo es justo *«pican la muralla»* ✓. Ahora, **tras romper de verdad**, si el bloque está en el
**anillo del muro** (`esLaMuralla`, **el mismo criterio que usa la regla del muro en L623** ✓) queda en el registro:

```
[Siege] asaltante #N ABRE BRECHA en el muro: <pos> (tunel N/40)          <- L377
```
**Sin enfriamiento** ✓: una brecha es un **suceso** y son pocas ✓ (y es el dato que cierra el asedio ✓). `BUILD SUCCESSFUL` ✓
y `lint --strict` verde ✓.

**LAS ONCE TRAZAS DEL ASEDIO** ✓ (todas con `#identificador` ✓, para aislar **un** asaltante ✓): `RENUEVA la marcha` (**L166** ✓) ·
`pica <bloque> en <pos>` (**L370** ✓) · **`ABRE BRECHA en el muro`** (**L377** ✓) · **`esta en <pos> (y=) · OBJETIVO <pos>
(y=) · desnivel · va a cavar hasta dy= · tunel N/40`** (**L439** ✓) · `empieza a TALADRAR` (**L453** ✓) · `empieza a PONER UN
PUENTE` (**L707** ✓) · **`NO pica … porque …`** (**L727** ✓) · `pone un ESCALON` (**L875** ✓) · **`CAVA hacia abajo`** (**L969** ✓) ·
**`ENTRO en el recinto`** (**L1138** ✓) · **informe de posición** cada 5 s (**L1141** ✓).

### I363 · EL INSPECTOR MIRA POR TRAMO DE TIEMPO (que no se confundan dos asedios)

`build/inspector_del_asedio.py` (herramienta, **no se sube** ✓) aprende **`--desde HH:MM[:SS]`** y **`--hasta`** ✓ y, **siempre**,
**imprime el tramo que ha leído** ✓ — porque antes **ignoraba las horas** ✗ y por eso me mordió **mezclar sesiones** ✓ (y de ahí
salió un aviso **falso** mío, retirado en I364 ✓). *Medida*: al leer su registro dijo **`tramo leido: 13:08:24 -> 13:25:05`** ✓,
o sea **una sola sesión** ✓✓.

### I364 ·### I364 · EL TRAMO ES **UNA SOLA SESIÓN** (mi aviso de «mezcla sesiones» era FALSO) Y LA BUILD ES INTERMEDIA

Le puse al inspector (I360 ✓) **filtro por tramo de tiempo** (I363 ✓) porque me había mordido el mezclar sesiones ✗, y la
primera cosa que ha dicho es que **no había mezcla** ✓✓: el asedio del registro va de **13:08:24 a 13:25:05** ✓, o sea **una
sesión de 17 minutos** ✓. **Mi aviso era falso** ✗ y queda retirado ✓ (otra vez: comprobar antes de afirmar ✓).

**Y lo que eso permite** ✓: mirar **qué instrumentación** llevaba esa build ✓, traza por traza:
```
'esta en ... OBJETIVO' (L432)   : 20   <- SI (I358)
'NO pica'             (L720)    : 48   <- SI (I358)
'ENTRO en el recinto' (L1127)   :  0   <- NO (I359 no estaba)
'va por ... dentro='  (L1132)   :  0   <- NO (I359 no estaba)
'CAVA hacia abajo'    (L962)    : 268  <- y esto es ANTES del arreglo de I361
'ACABARON los 40'               :  0   <- nadie agoto los 40 (coherente con el inspector)
```

**Conclusiones que ahora sí se sostienen** ✓✓:
1. **`ENTRARON 0` NO es una medida** ✗: esa build **no tenía** la traza de entrada (I359 ✓) -> queda **pendiente** ✓.
2. **`CAVA hacia abajo` = 268** es una medida **de antes** del arreglo ✓✓ -> **es exactamente lo que arregla I361** ✓ (con
   número, no con una corazonada ✓).
3. Los arreglos **anteriores sí estaban** ✓: se pica a **62/63** (I353 ✓) y **nadie agota los 40** ✓ (I356 ✓), con la madera
   negándose 48 veces **sin coste** ✓.
4. Lo único que **no** se puede leer de ese registro es **cuántos entran** ✗ -> la medida definitiva es el **próximo asedio**
   con la build completa ✓ (la que lleva I359 e I361 ✓).

### I362 ·### I362 · LECTURA COMPLETA DEL REGISTRO: SOLO SE NIEGA POR MADERA (25, ya inofensiva), CAVAN A 62 Y **HACIA ARRIBA 1-3**

Las tres líneas del inspector (I360 ✓) que faltaban por leer ✓, y son las que cierran el cuadro:
```
NO PICA, por motivo: {'es MADERA, y la madera no es lo que cierra el pueblo (I297)': 25}
ALTURAS a las que pican: {62: 278, 63: 13, 61: 12, 64: 11, 65: 9, 60: 5}
VA A CAVAR HASTA dy: {2: 11, 1: 7, 3: 2}
```

**LO QUE DICE** ✓✓: **(a)** el **único** motivo de «no pica» en todo el asedio es **madera** (25 ✓, frente a **300+** picados ✓):
no es dominante ✓ y, desde I356 ✓, **ya no cuesta presupuesto** ✓ (o sea: el arreglo del presupuesto convirtió un problema en una
molestia ✓); **(b)** pican **casi todo a `y=62`** ✓ y algo a 63/64/65 ✓; **(c)** **cavan HACIA ARRIBA** (dy **1, 2 y 3** ✓) — el
arreglo de subir (I353 ✓) está **trabajando** ✓.

**Y LO QUE SIGNIFICA, con las capas ya medidas** ✓ (I355 ✓): **por fuera el suelo está a 61-62** ✓ y **el pueblo se pisa a 63**
(la tierra va a 62 y la calle a 63 ✓) -> el asaltante, **de pie a 62**, pica **a su altura** = **la base del muro** ✓, y para
entrar tiene que abrir **también el 63** (el cuerpo del muro ✓) y luego **subir uno** ✓. Sus dy de 1-3 apuntan justo a eso ✓, y
desde **I361** ya **no se irá hacia abajo** a cavar contra el suelo del pueblo ✓ (que era lo dominante ✗).

**LO QUE NO SE PUEDE DECIR TODAVÍA** ✗: **cuántos entran** — este registro **no tiene** las trazas de `ENTRO`/posición ✓ (son
de I359 ✓, posteriores ✓) y además **mezcla sesiones** ✓. La medida definitiva es la del **próximo asedio** ✓.

**ESTADO DEL ENCARGO** ✓: la instrumentación está **completa** (diez trazas ✓, I358/I359 ✓), el **inspector** hecho (I360 ✓),
y de la lectura ya han salido **dos causas raíz arregladas** — el **presupuesto cobrado por lo que no se pica** (I356 ✓) y la
**asimetría al elegir herramienta** (I361 ✓) — más la de **cavar a ras de lago** (I353 ✓). Queda **una sola cosa**: que juegue el
asedio con esta build y leer el registro ✓ (que es lo que él mismo pidió ✓).

### I361 ·### I361 · LA ASIMETRÍA AL ELEGIR HERRAMIENTA: **AL BAJAR NO HABÍA TOLERANCIA** (la causa de que se pasaran la marcha cavando hacia abajo)

Salió de **leer mi propia traza** ✓ (lo que el jugador quería: *«para que tú mismo deduzcas si esto se cumple»* ✓): el
inspector (I360 ✓) dijo que lo **dominante** es `CAVA hacia abajo` (**43, 38, 29, 22…** ✗) con **0 entradas** ✓, así que fui al
código de ese camino ✓ y encontré la **asimetría** en la elección de herramienta (**L1831-1835** ✓):

```java
if (hacia.getY() < zombie.blockPosition().getY()) {            // BAJAR: sin tolerancia   ✗
    algo = zombie.cavarHaciaAbajo(hacia);
} else if (hacia.getY() > zombie.blockPosition().getY() + 1) {  // SUBIR: tolerancia de 1  ✓
    algo = zombie.apilarBloqueParaSubir(hacia);
```

**Y el objetivo es la VÍCTIMA** ✓ (`objetivoDeLaMarcha`, **L1800-1810**: `target.blockPosition()` ✓, o el centro del pueblo si
no hay objetivo ✓) → si el aldeano está **un bloque más bajo** (lo normal: la calle a 63 y el asaltante sobre su propio escalón
a 64 ✓), el asaltante **se pone a cavar hacia abajo** ✗ → contra el **suelo del pueblo** ✗ → y como cavar hacia abajo **dentro**
de la aldea está prohibido (**L956** ✓), se queda **fuera** ✓✓ — exactamente *«solo se quedan afuera saltando»* ✓.

**ARREGLO** ✓ (una línea, y es **simetría**, no un número inventado ✗): la **misma tolerancia al bajar** (`y - 1` ✓). Con un
desnivel de **un** bloque ya no elige el taladro hacia abajo ✓ y **pasa a la herramienta siguiente** (puente/túnel **de frente** ✓),
que es la que abre la brecha ✓. `BUILD SUCCESSFUL` ✓ y `lint --strict` verde ✓.
*Medida* (en su próximo asedio, con las diez trazas ya puestas ✓): **`CAVA hacia abajo` casi a cero** ✓ y que aparezcan
**`pica` a la altura del muro** y **`ENTRO en el recinto`** ✓.

**Y la cadena de deducción queda escrita** ✓ (esto es lo que se pedía): **traza** (I358/I359 ✓) -> **inspector** (I360 ✓) ->
**lo dominante** (`CAVA hacia abajo` ✗) -> **el código de ese camino** -> **la asimetría** -> **una línea** ✓✓. Sin suponer ✗.

### I360 ·### I360 · EL INSPECTOR DEL ASEDIO (una herramienta, para no leer a ojo) Y LO QUE YA DICE EL REGISTRO

Lo pidio el jugador para poder deducirlo **yo** del registro ✓, asi que el analisis **no se improvisa** ✗: se escribe la
herramienta **`build/inspector_del_asedio.py`** ✓ (no se sube: es de `build/` ✓) y da, **por asaltante**: cuantos bloques pica y
**a que altura**, cuantos `NO pica` y **por que**, si **ENTRO**, la **distancia minima al centro** de su aldea ((566,566) y
(990,990) ✓), si **agoto los 40**, cuantos escalones/puentes puso y el **desnivel** que traia; y al final el **resumen** ✓.

Probado sobre su registro actual ✓ (698 lineas de asedio, **20** asaltantes ✓):
```
#id     pica  alturas(y)             entro minDist agoto40 escal abajo
#2144    45   62 x45                   no      -      0     8    43
#2140    42   62 x38,63 x3,64 x1       no      -      0     3    38
#2146    32   62 x11,65 x9,64 x7       no      -      0     3     7
RESUMEN: pican 18 de 20 · ENTRARON 0 · al centro 0 · agotaron los 40: 0
ALTURAS: 62 (casi todas)   ·   lo dominante: CAVA HACIA ABAJO (43, 38, 29, 22...)
```

**LO QUE SI SE PUEDE AFIRMAR** ✓✓: **(a)** ya **no** cavan a `y=60-61` ✗ (el fallo de I353 ✓): ahora cavan **a 62-65** ✓, o
sea **a la altura del suelo** ✓; **(b)** **nadie agota los 40** ✓✓ (el arreglo del presupuesto, I356 ✓, funciona ✓);
**(c)** pero **nadie entra** ✗ y el trabajo dominante es **CAVAR HACIA ABAJO** ✗ (`CAVA hacia abajo`, L962 ✓) — **pista nueva y
concreta**: se pasan la marcha **bajando** hacia el objetivo en vez de **atravesar** el muro ✓.

**LO QUE NO SE PUEDE AFIRMAR, Y SE DICE** ✗: `ENTRARON 0` y `minDist -` **no son concluyentes** ✗ — ese registro **no tiene**
las trazas de entrada/posicion (son de **I359**, posteriores a esa partida ✓), y ademas **mezcla sesiones** ✓ (los ids #2144 y
#3405 son de momentos distintos ✗). La inspeccion **definitiva** es la del **proximo asedio con la build actual** ✓ (que ya
lleva las diez trazas ✓).

**SIGUIENTE** ✓ (ya con la pista): mirar por que el **objetivo esta POR DEBAJO** del asaltante ✓ (el camino `CAVA hacia abajo`,
**L956-962** ✓) — es decir, **que `y` tiene el objetivo** que se le da a cada asaltante ✓ y por que, estando el suelo del pueblo
a 63, él acaba **mas alto** y cavando hacia abajo ✓. Sin suponer: se mide con la traza `esta en <pos> (y=..) · OBJETIVO <pos>
(y=..) · desnivel N` (L432 ✓), que ya esta puesta ✓.

### I359 ·### I359 · LAS DOS MEDIDAS DEL OBJETIVO, EN EL REGISTRO: `ENTRO en el recinto` y el INFORME DE POSICION

Cierra el punto (4) de la peticion ✓. En `aiStep()` (**L1113** ✓, que corre **cada tick**, para verlo **tambien cuando NO
esta picando** —que es justo el caso bueno: el que **entra andando** ✓—), y **sin tocar logica** ✓:

- **`asaltante #N de la aldea M ENTRO en el recinto por <pos>`** (**L1127** ✓), **una sola vez** por asaltante ✓ (campo
  `aviseQueEntro` ✓), usando `protegidoPorLaAldea` (**L612** ✓) — o sea, la misma frontera que usa el asedio ✓.
- **`asaltante #N de la aldea M va por <pos> (y=..) · dentro=<si/no> · tunel N/40`** (**L1132** ✓), **cada 5 s** ✓ (campo
  `ultimoInformeDePosicion` ✓): con la posicion en el registro se puede **medir la distancia al centro** desde fuera ✓
  ((566,566) y (990,990) ✓), que es lo que hacía falta para saber **cuantos llegan** ✓.

**LAS DIEZ TRAZAS DEL ASEDIO, PARA LA INSPECCION** ✓ (todas con `#identificador`, para poder aislar **un** asaltante ✓):
`RENUEVA la marcha` (L166) · `pica <bloque> en <pos>` (L370) · **`esta en … OBJETIVO … desnivel … va a cavar hasta dy=`** (L432) ·
`empieza a TALADRAR` (L446) · `empieza a PONER UN PUENTE` (L700) · **`NO pica … porque …`** (L720) · `pone un ESCALON` (L868) ·
`CAVA hacia abajo` (L962) · **`ENTRO en el recinto`** (L1127) · **informe de posicion** (L1132) ✓. Compila
(`BUILD SUCCESSFUL` ✓) y `lint --strict` verde ✓.

**LA RECETA DE INSPECCION COMPLETA** ✓ (cuando el jugador avise), sobre `run\logs\latest.log`:
1. **Cuantos asaltantes hay** (por `#id` ✓) y **cuantos pican** (`pica` ✓).
2. **A que `y` pican** ✓: tiene que ser **63** (la altura del suelo ✓); si sale 60-61 ✗, siguen cavando a ras de lago ✓.
3. **Cuantos `NO pica … porque …`** y de qué motivo ✓: si abunda **MADERA** ✗, la arboleda sigue comiendo marcha ✓
   (y con el arreglo de I356 ya **no** le cuesta presupuesto ✓, asi que deberia ser **inofensivo** ✓ — esta traza lo confirma ✓).
4. **El informe de altura** (`desnivel` y `va a cavar hasta dy=`) ✓: dice si el tope de **3** es suficiente o hay que subirlo ✓.
5. **Cuantos `ENTRO en el recinto`** ✓ y, con las posiciones del informe, **cuantos llegan al centro** (distancia < ~8 ✓) ✓.
6. **Cuantos `se le ACABARON los 40`** sin haber entrado ✓ (los que se quedan fuera ✓).
Con eso se deduce **sin suponer** ✗ si el asedio entra de verdad, y si falla, **con la traza delante** ✓.

### I358 ·### I358 · TRAZAS DEL ASEDIO, PARA DEDUCRILO DEL REGISTRO (lo pidio el jugador)

Peticion directa: *«haz las anotaciones necesarias en el codigo con log para que tu mismo deduzcas si esto se cumple. Voy a
correr el juego con un asedio y cuando acabe te dire para que inspecciones el log»* ✓. Se han anadido **solo trazas** (no cambia
el comportamiento ✓) con **enfriamiento de 2 s** (campo `ultimoAvisoDelAsedio` ✓) para no llenar el registro ✓:

- **`NO pica <bloque> en <pos> porque <motivo> (tunel N/40)`** (**L714** ✓, ayudante `avisoDeQueNoPica` ✓): sale en los
  **cinco** «no se pica» — **madera/hojas** ✓, tablon del asalto ✓, protegido de la aldea ✓, inquebrantable ✓ y obsidiana ✓.
  **Esto era MUDO** ✗ y por eso costo tanto ver que el presupuesto se cobraba igual (I356 ✓).
- **`esta en <pos> (y=..) · OBJETIVO <pos> (y=..) · desnivel N · va a cavar hasta dy=N · tunel N/40`** (**L426** ✓): el dato que
  dice **si cava a la altura del suelo o a ras de lago** ✓ (el fallo de I353 ✓).
- **`se le ACABARON los 40 bloques de esta marcha`** ✓ (mismo ayudante ✓) y **`RENUEVA la marcha en <pos> (y=..)`** (**L160** ✓):
  antes, agotar el tunel era **mudo** ✗ y parecia que el asaltante no hacia nada ✓.
- Y las que ya estaban: `pica ...` (**L364** ✓), `empieza a TALADRAR` (**L440** ✓), `empieza a PONER UN PUENTE` (**L694** ✓),
  `pone un ESCALON` (**L862** ✓) y `CAVA hacia abajo` (**L956** ✓).

**LA RECETA DE INSPECCION** ✓ (para cuando avise, con su registro): contar **por asaltante** **(a)** cuantos `pica` hay y **a que
y** salen ✓ (debe ser **y=63**, la altura del suelo ✓, no 60-61 ✗); **(b)** cuantos `NO pica ... porque es MADERA` hay ✓ (si son
muchos y los `pica` son pocos ✗, la arboleda sigue comiendo la marcha ✓); **(c)** cuantos llegan a **`se le ACABARON los 40`**
sin brecha ✓; **(d)** y con las posiciones del informe de altura, **la distancia de cada asaltante al centro** ((566,566) y
(990,990) ✓) para saber **cuantos entran de verdad** ✓ — que es la medida que pide el objetivo ✓.

### I357 ·### I357 · PRUEBA DE HUMO DESPUES DE LOS DOS ARREGLOS: NADA DE LO CERRADO SE HA MOVIDO

Con reakBlockAt cambiado a oolean (I356 ✓) y el piso anadido (I354 ✓), corrida **303** sobre una copia de su partida:
`
no consigue llegar 0 · pies=water 0 · obrero repuso red_bed 0 · pasa hambre 0
el muro NO se repone 0 · sofocad|asfixiad 0 · POR DEBAJO de la cota (quitados) 32 · de PISO puestas 16 trazas
aldea 1: y=63 air=10879 + oak_fence/oak_log/cobblestone/stone_bricks/wheat   <- SIN AGUA en la cota
granja: 'SIN SEMBRAR, 0 PISOTEADA' presente
`
**Todo sigue en pie** ✓: las cinco cifras cerradas siguen en **0** ✓, el barrido de restos trabaja ✓, el piso se pone ✓ y en la cota
del pueblo **no hay agua** ✓. Lo unico que **no** puede medir el arnes es el **asedio en vivo** (queda **EN PAUSA** sin jugador de
verdad, I345 ✓): su prueba es **su partida** ✓ — que los pica Block salgan **a y=63** y que haya **brecha/entrada** ✓.

### I356 ·### I356 · LA REGRESION DEL ASEDIO ERA MIA: SE COBRABA EL BLOQUE AUNQUE NO SE PICARA

Buscando si lo habia roto algun cambio mio (lo pide el objetivo ✓) y **leyendo mi propio cambio** de I297 (L333-340 ✓):
reakBlockAt paso a **negarse** a picar madera ✓ pero **seguia siendo oid** ✗, y el **presupuesto** (	unelRestante--)
lo cobra **el que llama** (reakBlockTowards, **L407** antes del arreglo ✗) **pase lo que pase** ✗✓. O sea: desde I297,
cada tronco o hoja que el asaltante **no** pica le **costaba un bloque de los 40** ✓ -> con la **arboleda** alrededor del
pueblo, los 40 se iban en **arboles que no se rompen** ✗ y el asaltante se quedaba **fuera** ✓✓ = *«solo se quedan afuera
saltando»* ✓. Y explica el «antes funcionaba» ✓: antes **si** rompia el tronco (gastaba el bloque ✓ pero **abria paso** ✓).

**ARREGLO** ✓ (de raiz, y en la puerta unica ✓): reakBlockAt ahora **devuelve oolean** (rompio / no rompio ✓, con

eturn false en los cinco «no se pica»: protegido de la aldea, tablon del asalto, madera, inquebrantable y obsidiana ✓) y
el que llama **solo cobra** presupuesto, espera y particulas **si de verdad rompio** ✓. Comprobado que el **otro** sitio que
cobra (L670 ✓, el **puente**) **si** coloca el bloque ✓, asi que cobrar ahi es correcto ✓ (no se toca ✓). BUILD SUCCESSFUL ✓
y lint --strict verde ✓. *Medida*: en su proximo asedio, los pica Block deben salir **a la altura del suelo (y=63)** ✓ y
aparecer **brecha/entrada** ✓ (hoy: 228 picados, casi todos a y=60-61, y **0** brechas ✗).
**Leccion**: cuando se le pone un candado a una accion, hay que mirar **quien cobra** esa accion ✗✓ — si el cobro vive en
el que llama, el candado **no** exime del cobro ✓ (y el sintoma sale lejos del cambio ✗).

### I355 ·### I355 · EL PISO: 0 celdas de agua A LA ALTURA DEL PUEBLO en la copia (y el contador que me enganaba, arreglado)

Medido en el mismo sitio y con la capa a la vista (esto cierra el punto 2):
`
SU PARTIDA (antes):  aldea 1 -> 7192 celdas de agua en el recinto, 4503 COLUMNAS con agua a y=63 (inundada)
LA COPIA DESPUES:    y=62 grass_block=5951, stone, mud, sandstone, sand, dirt_path   <- PISO SOLIDO
                     y=63 air=10881, oak_fence, oak_log, cobblestone, wheat        <- SIN AGUA
                     columnas con agua en la cota: NINGUNA
`
El arreglo funciona: el piso queda solido y seco donde habia agua a la altura del pueblo (ponerPisoDondeHayAgua: bloque
en la cota y tierra firme debajo, en el LATIDO, respetando el lago de la pesquera). Lo que queda de agua (2798 celdas) esta
DEBAJO del suelo: es el lago bajo la aldea, por diseno, no a la altura de los pies.

Y ARREGLO MI CONTADOR: la linea que decia 'el agua esta a la altura (y): {63: ...}' NO medía la altura - sumaba TODAS las
capas desde cota-2 y escribia la cota por su cuenta. Por eso conte 2822/2798 como si estuvieran a la altura del piso y, sobre
todo, de ahi salio mi error de I347 ('no inunda'). La linea ahora dice lo que es y la altura se mide con
build/capas_del_recinto.py. Leccion: un contador que RELLENA el dato que dice medir es peor que no tenerlo (I327 y esta).

Y OTRA LECCION, DE ESTA MISMA RONDA: al escribir esta entrada TRUNQUE el acta (2887 lineas borradas) porque en el script
faltaba la cola del fichero (s[:i] + e, sin s[i:]). Se restauro con git checkout HEAD~1 y se reescribio bien. Por eso los
scripts de documentos llevan COMPROBACION DE LINEAS: si el fichero no CRECE, se aborta.

### I354 · EL PISO SOLIDO### I354 · EL PISO SOLIDO DONDE HABIA AGUA A LA ALTURA DEL PUEBLO: 7192 -> 2822 (medido, con traza)

Segundo reporte del jugador: *«la aldea como esta en pantano tiene en vez de piso agua... deberia de tener un piso solido»* ✗
(con captura, de pie EN el agua de la aldea). Medido antes de tocar ✓: la aldea **1** (990,990) tiene su **cota a 63** (lo
dice el auditor ✓) y **7192 celdas de agua a y=63 DENTRO del recinto** ✗ -> **inundada a la altura del pueblo** ✓ (y de paso
queda **retirada** mi conclusion de I347, que salio de **suponer** que su cota era 71 ✗).

**EL ARREGLO** ✓: VillageGenerator.ponerPisoDondeHayAgua(level, center, cota) — el piso como el resto del pueblo (**el
suelo se pisa a la cota y la tierra va una por debajo** ✓, medido en las camas: 
ed_bed en 63 sobre grass_block en 62 ✓):
quita el agua de la celda que se pisa y vuelve **tierra firme** la de debajo, **salvo el agua prevista** (sCeldaDelLago ✓,
el lago y la darsena de la pesquera ✓) y sin tocar nada construido ✓. Idempotente, con traza (N celda(s) de PISO puestas ✓).
**Y el sitio importa** ✗✓: puesto en la pasada de mantenimiento **NO se ejecuto** (corrida **300**: **0 trazas** y 7192
igual ✗) -> va en el **LATIDO** ✓ (corrida **301** ✓), que es el sitio que **si** corre para cada aldea ✓ (alli los barridos
dieron **64** trazas ✓).

**LA MEDIDA** ✓ (corrida 301, copia de su partida, centro en la aldea inundada):
`
[Village] Aldea en 990, 0, 990: 4742 celda(s) de PISO puestas donde habia agua a la altura del pueblo (I354)
[Village] Aldea en 990, 63, 990: 51 celda(s) de PISO puestas ...   (y sigue: es idempotente)
aldea (990,990): celdas de agua DENTRO del recinto = 2822      (antes 7192)
`
**7192 -> 2822** ✓✓ = **4370 celdas afirmadas** ✓. **Lo que queda (2822)** esta, con toda probabilidad, **protegido a
proposito** ✓ (sCeldaDelLago: esa aldea es la del lago ✓) — **pero no se da por bueno** ✗: hay que comprobar **donde**
estan esas 2822 ✓ (si son el lago ✓, el punto esta cerrado ✓; si hay **calle** entre ellas ✗, la regla de sCeldaDelLago
esta tapando de mas ✓ y se afina ✓). *Siguiente medida (barata)*: volcar las columnas que quedan y ver si caen en la zona
del lago ✓.

### I353 · EL ASEDIO NO ENTRA: CAVAN A SU PROPIA ALTURA (medido en su asedio del 12-oct-2026)

Reporte del jugador: *«ya comenzo el asedio y ningun zombie agresivo rompe la muralla para entrar a la aldea e ir al
centro matando a su paso. Solo se quedan afuera saltando»* ✗. **Medido en su registro en vivo** ✓ (403 lineas [Siege], 228
pica Block con le quedan N de tunel):
`
asaltante #3405 pone un ESCALON en 1051, 60, 1003 para subir al objetivo (1051, 63, 1013)
asaltante #3405 pica dirt en 1053, 61, 1005 (le quedan 32) · pica dirt en 1053, 60, 1005
asaltante #3413 pica cobblestone en 1031, 63, 1038 (le quedan 40)
muro reconstruido 0 · el muro NO se repone 0 · no consigue llegar 0 · brecha 0
`
**Lo que dice** ✓✓: **no** es el bucle de reponer el muro (aquel ya no pasa: **0** ✓) — es que cavan **a y=60-61, POR
DEBAJO del suelo del pueblo (63)**, abren a lo sumo 2 de alto y **agotan los 40** sin entrar ✓. Y el codigo lo explica:
AggressiveZombieEntity.breakBlockTowards (**L365-413**) mira candidatos **solo con dy = 0..1** (**L376**) — su propia
altura — aunque sabe que el objetivo esta arriba (	argetAbove, **L411**). Con el pueblo **3 bloques por encima** (el lago
esta a 60-62 y su suelo a 63 ✓), el tunel nace **a ras de lago** y no llega nunca ✗✓.
**ARREGLO** ✓ (una linea, sin inventar): que mire **tambien hacia arriba**, hasta **la altura del objetivo** (tope 3 ✓), con
la penalizacion de dy que ya tenia (prefiere lo bajo ✓). *Medida*: en su proximo asedio, los pica Block salen **a la
altura del suelo (y=63)** y hay **brecha/entrada** ✓ (hoy: 228 picados a 60-61 y **0** brechas ✗).

**Y RETIRO LO QUE DIJE EN I347** ✗✓: alli escribi que la aldea 1 «no inunda» porque **supuse** que su cota era 71 ✗ — el
**auditor dice cota 63** para las dos aldeas ✓ y hay **7192 celdas de agua a y=63 dentro de su recinto** ✗ -> **esta
inundada a la altura del pueblo** ✓ (es el segundo reporte, *«tiene en vez de piso agua»* ✓). **Suponer me hizo escribir
una conclusion falsa en el acta** ✗; queda retirada y con el dato bueno ✓ (el arreglo del piso, siguiente ✓).

### I352 · CERRADO CON RESPUESTA: EL GUARDADO **NO TIENE LAS ENTIDADES DE SU ALDEA** (por eso no se puede auditar el golem)

El diagnostico de una linea de I351 ✓ (uild/claves_del_chunk.py ✓) contesta **sin suponer** ✗:
`
aldea (566,566) -> chunk (35,35) -> run/saves/New World/entities/r.1.1.mca
   no se pudo sacar el chunk (offset 0 o zlib)
`
**offset 0 quiere decir que ese chunk NO ESTA en la region** ✓ — y el fichero **si** tiene 565 KB ✓ (con **otros** chunks ✓).
O sea: **el lector no estaba mal** ✗ (los tres fallos que corrijo por el camino eran reales ✓, pero ya no queda ninguno ✓):
**el guardado no tiene volcadas las entidades de su aldea** ✓ -> **la medida del golem NO se puede sacar del fichero** ✓✓, y
eso queda **probado**, no supuesto ✓ (que es justo lo que faltaba ✓).

**CONSECUENCIA, y cierra el asunto** ✓: **el golem solo se puede medir jugando** ✓ — con su traza (golem de hierro en … ✓ o
el aviso 
o hay hueco ✓, I348 ✓). **Se deja de trabajar en la herramienta** ✗ (tres rondas bastan ✓ y ya dio su respuesta ✓);
el lector queda en uild/ (que **no se sube** ✓) con lo aprendido escrito ✓: el sector va en los 3 bytes altos de la
cabecera Anvil ✓, el byte de tipo de compresion va **antes** de los datos ✓, y **un xcept que devuelve None en silencio
es lo que mas tiempo cuesta** ✗✓ (por eso el script ahora **dice** si el offset es 0 o si zlib falla ✓).

### I351 · LECTOR DE ENTIDADES, 2: EL FICHERO EXISTE Y AUN ASI DA 0 (y el diagnostico siguiente, escrito)

Continuacion de I350 ✓, y esto es lo que se ha medido **esta** ronda:
- **El fichero de entidades EXISTE** ✓ y es el de sus aldeas: 
un/saves/New World/entities/r.1.1.mca con **565.248 bytes** ✓
  (las dos aldeas caen en la region **1,1**: chunk 35,35 = 566>>4 ✓ y 61,61 = 990>>4 ✓, region = chunk>>5 = **1** ✓).
- **Y el byte de compresion ya esta bien** ✓ (iba mal: leia los datos **desde** el byte de tipo de compresion y zlib
  fallaba ✓; mi xcept devolvia None **en silencio** ✗ — el peor error de todos, y queda escrito ✗✓).
- **AUN ASI da 0 entidades** ✗ en las dos aldeas ✓.

**EL DIAGNOSTICO SIGUIENTE, y es de UNA linea** ✓ (para no volver a dar palos a ciegas ✗): volcar **las claves de arriba del
chunk** de entidades (
aiz.keys()) y ver **como se llama de verdad la lista** ✓ (en 1.17+ se espera Entities ✓, pero
**no se da por hecho** ✗) y si el chunk esta **vacio** (sin lista) ✓. Con eso, o se corrige la clave ✓ o se concluye que el
trozo de mundo de su aldea **no tiene entidades volcadas** ✓ — y en cualquiera de los dos casos **se dice**, sin adornos ✓.

**ESTADO, sin adornos** ✗: llevo **tres rondas** en esta herramienta ✓ y **el golem sigue SIN medir** ✗. Lo que hay es un
lector **a medio camino** ✓ (en uild/, que no se sube ✓) con su siguiente paso claro ✓; **el arreglo del golem esta
puesto y compilado** ✓ (celda libre + aviso ✓) — lo que falta es **la medida**, no el arreglo ✓.

### I350 · LECTOR DE ENTIDADES: A MEDIAS (y la leccion de como NO hacer reemplazos)

I348 dijo que el golem no se puede auditar porque **las herramientas solo leen bloques** ✗. Esta ronda empece ese trabajo
(es **herramienta**, no arreglo ✓) y queda **a medias**, con lo andado medido ✓:
- **Lo que SI funciona** ✓: uild/entidades_del_guardado.py lee la **region** del guardado, saca el chunk con
  offset >> 8 (el sector va en los **3 bytes altos** de la cabecera Anvil ✓), salta el **byte de tipo de compresion** ✓,
  descomprime con zlib ✓ y parsea el NBT reutilizando 	ools/nbtdump.py (R/payload ✓). **Tres fallos mios** corregidos
  por el camino ✗ (struct.error por el offset ✗, el byte de compresion ✗ y la ruta ✗), y **el script corre sin errores** ✓.
- **Lo que NO** ✗: devuelve **0 entidades** en las dos aldeas ✓. Desde la **1.17** las entidades viven en su **propia region**
  (ntities/r.x.z.mca ✓, no en 
egion/ ✗) y eso ya está puesto ✓ — asi que o los chunks de su aldea **no estan volcados**
  en ntities/ ✗, o el fichero se llama de otra forma ✓. **Siguiente paso, barato** ✓: listar 
un/saves/New World/entities/
  y ver que hay ✓ (una linea) antes de tocar nada mas ✗.
- **Y LA LECCION DE METODO** ✗✓ (me costo tres intentos): **los reemplazos con saltos de linea NO se hacen con PowerShell**
  ✗ — me manglo el fichero dos veces ✓ (backticks invertidos y un salto crudo ✓). Se hacen con **la herramienta de
  edicion** ✓ (texto exacto ✓) o con el **fichero escrito entero** ✓, nunca con un Replace de varias lineas ✗.

**Estado**: **no se da por hecho nada** ✗ — el golem **sigue sin medir** ✓ y ahora hay un lector **empezado** ✓ (en uild/,
que no se sube ✓) con su siguiente paso claro ✓.

### I349 · EL PANTANO: SEGUNDA SEMILLA, MISMA RESPUESTA (sin ocasion) — y dejo de tirar corridas

Corrida **77 con -MundoNuevo** ✓ (mundo limpio, no toca 
un\saves ✓) buscando la traza del punto 6:
`
'la cota sube de'       : 0   <- el pueblo nuevo NO cayo en agua ni pantano
'isla flotante'         : 0   <- tampoco el camino del mar/lago
'golem de hierro en'    : 0   <- sin ocasion (nace al reconstruir)
'muro reconstruido'     : 0   <- sin ocasion
'el muro NO se repone'  : 0   ✓ <- esto SI importa: ni un aviso falso (la guardia del asedio esta sana, I338)
`
**CONCLUSION** ✓: con dos mundos nuevos distintos, **el pueblo del banco no ha caido en agua** ✗ -> la medida del
pantano **sigue sin ocasion** ✓ y **no se da por buena** ✗ (la leccion de I327 ✓). **Y dejo de tirar corridas** ✗: cada
intento cuesta minutos y no cambia nada ✓ — la ocasion la dara **una aldea de pantano de verdad** (su partida ✓ o un
mundo con agua ✓), y alli la traza es **una linea**: la cota sube de N a M para quedar por ENCIMA del agua de su zona ✓.
**Lo que SI queda medido de esta corrida** ✓: **l muro NO se repone = 0** ✓, o sea que la guardia nueva (I338 ✓) **no
tiene falsos positivos** ni en un mundo recien nacido ✓.

### I348 · LA MEDIDA DEL GOLEM: **SIN OCASION** (y por que no se puede sacar del guardado)

Comprobado en esta ronda ✓, sin adornos:
- **Las herramientas de Python NO leen entidades** ✗: buscado Entities|entity|Entidades|iron_golem en 	ools/ y lo unico
  que sale son **patrones de codigo** (lint_aldea.py L52 y L117 ✓), no el NBT de entidades del guardado ✓. O sea: **el
  golem no se puede auditar desde el guardado** ✗ con lo que hay hoy ✓ (habria que ensenarle a leer la lista Entities de
  los chunks ✓, que es trabajo de herramienta, no de arreglo ✓).
- **Y la traza es el camino** ✓: el mod escribe **donde nace** (golem de hierro en … ✓) o **avisa si no hay hueco**
  (
o hay hueco ✓). Buscada en **su registro** (
un/logs/latest.log ✓) y en las **tres ultimas corridas** (213, 214 y
  1800 ✓): **0 y 0 en las cuatro** ✗ -> **no ha nacido ningun golem** desde el arreglo ✓, ni ha hecho falta el aviso ✓.

**CONCLUSION** ✓: **sin ocasion, no hay medida** ✗ — y **no me invento un 0** ✓ (la leccion de I327 ✓). El golem nace al
**(re)construir** una aldea ✓, y la suya **ya tiene el trazado actual** ✓, asi que la ocasion llega **cuando funde la
siguiente** o cuando una migracion suba el trazado ✓. **Su medida, cuando llegue** ✓: golem de hierro en <pos> ✓ y que
esa celda este **libre** (mi arreglo busca hueco y avisa si no lo hay ✓) — o el aviso 
o hay hueco si de verdad esta
lleno ✓.

### I347 · EL INVARIANTE DEL AGUA, CORREGIDO: NO ES «0 AGUA DENTRO DEL RECINTO» (la pesquera y la aldea de lago la tienen a proposito)

Medido en las dos aldeas del jugador (uild/agua_dentro_del_recinto.py ✓, solo lectura ✓):
`
aldea 0 (566,566) cota 63 : 117 celdas de agua dentro del recinto -> 71 columnas, caja x 537..614 z 535..613,
                            TODAS a y=63 (su cota), la mas honda 2 celdas -> es la DARSENA de la pesquera
aldea 1 (990,990) cota 71 : 7192 celdas (la sonda uso cota 63 -> el agua esta POR DEBAJO de su suelo):
                            es el LAGO de la aldea de mar, por diseno
`
**LO QUE ESO ENSENA** ✓✓: **«0 celdas de agua dentro del recinto» NO es la regla buena** ✗ — la **pesquera** y la **aldea de
lago** tienen agua **a proposito** (el mod la conoce: sCeldaDelLago ✓ y la mantiene: 
epararLagoDeLaPesquera ✓). La regla
buena, y es la del reporte del jugador (*«aparecen regiones inundadas»* ✗), es: **no tener agua a la altura de los PIES
fuera de la darsena prevista** ✓ — o sea, **la cota del pueblo por encima del agua de su zona** (I304 ✓), no la ausencia de
agua ✓.
**Y lo que la medida SI dice, a favor del arreglo** ✓: el agua de la aldea 0 esta **acotada y a su cota** (117 celdas
pegadas, de 2 de fondo ✓ = la darsena ✓) y **no hay manchas dispersas por las calles** ✓ (que es la firma de una
inundacion ✗); y la de la aldea 1 esta **por debajo de su suelo** ✓ (cota 71 sobre agua a 63 ✓). **Ninguna de las dos
inunda** ✓.
**Nota de la sonda** ✗: hay que darle **la cota de cada aldea** (71 para la 1, no 63 ✗) — queda dicho para no volver a
medir mal ✓.

### I346 · VEREDICTO GLOBAL DEL AUDITOR: **0 COSAS MAL** EN LAS DOS ALDEAS

Cierre con **la herramienta del propio proyecto** (	ools/audita_aldea.py ✓, **solo lectura**: nunca toca 
un\saves ✓)
sobre la partida del jugador:
`
aldea 0 (566,566) cota 63:  faroles 0 · vallas 0 · cofres tapados 0 · puertas incompletas 0 (de 19) · camas sueltas 0 (de 54) · portones tapados 0
aldea 1 (990,990) cota 63:  faroles 0 · vallas 0 · cofres tapados 0 · puertas incompletas 0 (de 16) · camas sueltas 0 (de 50) · portones tapados 0
TOTAL de cosas mal: 0
`
**Y un detalle que vale** ✓: **«camas sueltas: 0» lo dice el auditor**, que **confirma** por su cuenta lo que medi a mano (I333 ✓):
las camas que quedan al nivel del pueblo **estan enteras y dentro de un recinto**, no son un defecto ✓.

**LO QUE ESTA CERRADO CON ESTA TANDA** ✓ (13 invariantes escritas, del I296 al I346, todas con clase, linea y medida ✓):
golem · **muro del asedio** (y **mi propia regresion de los 1761 avisos**, corregida con hayAsedio ✓) · **cama del obrero**
(el PLAN ✓, 
epuso red_bed = **0** ✓) · camas encima de los tejados (**4 -> 0** ✓) · **la granja entera** (**0 SIN SEMBRAR ·
0 PISOTEADA · 0 atoros · 0 pies=water** ✓, con sus dos causas de raiz: **el paso encharcado** y **dos goals por la misma
compuerta** ✓) · **puertas** (2 legitimas ✓) · **restos flotantes 408 -> 0** ✓ (y la leccion de metodo: cuando un barrido
«hace su trabajo y no se nota», se mide **donde mira** ✓) · **pantano** (cota por encima del agua ✓) · **haz** (solo en el
recinto de su aldea ✓) · **invocador** (candado en su setTarget ✓) · **hambre** (colchon que escala con la poblacion ✓,
pasa hambre = **0** ✓).

**LO QUE SOLO SE PUEDE VER EN SU PARTIDA** ✗ (y quedan dichos, no contados como buenos ✓): el muro **dentro de un asedio**
(en el banco el asedio esta **EN PAUSA**: hayAsedio=true con gresivos=0 ✓, I345 ✓), la **cota en pantano** y el **haz**
(necesitan caer en el sitio ✓) y el **ciclo de cosecha completo** del hambre (el banco no cubre un ciclo ✓).

### I345 · POR QUE EL MURO NO SE REPONE EN EL BANCO: EL ASEDIO ESTA **EN PAUSA** (hayAsedio=true con agresivos=0)

Explicacion del «sin ocasion» de I339 ✓, y esta **escrita en el propio banco** (	ools/arnes/GuardHarness.java, L109-132 ✓):
*«el reloj del asedio solo corre con el jugador del asedio **en la lista del servidor** (I86), y un FakePlayer **no esta en
ella**: distanciaAlCentro devuelve MAX_VALUE, el asedio queda **EN PAUSA**... Las dos corridas lo ensenan:
**hayAsedio(3)=true toda la corrida, gresivos=0 siempre** y 
evelada(4)=false»* ✓✓.

**LO QUE ESO SIGNIFICA PARA MIS MEDIDAS** ✓✓ (y es importante para no volver a malinterpretar un 0 ✗):
- **En el banco, hayAsedio puede estar en 	rue SIN asaltantes** ✓ -> mi guardia nueva (I338 ✓) **mira justo eso** ✓, asi
  que **muro reconstruido = 0 en las corridas es lo ESPERADO** ✓, no un fallo del codigo ✗✓ (lo mismo que ya me paso al
  contar **1761** avisos por zombis que paseaban ✗, pero al reves ✓).
- **La medida buena del muro** (que se reponga **sin** asedio ✓ y que **no** se reponga **con** asedio ✓) necesita **un
  jugador de verdad en la lista** ✗ — o sea, **su partida** ✓, no el banco ✗ (I86: el reloj del asedio solo corre con el
  jugador dentro ✓, que es la misma mecanica que ya medi con la pausa ✓).
- **Y el banco SI tiene un escenario de asedio** ✓ (L112-113: arranca el asedio del objetivo **3** a los 15 s ✓), pero se
  enciende **editando el arnes** (el script solo tiene -Conservar y -MundoNuevo ✓) y **sigue sin correr el reloj** ✗ — o
  sea: mide que el asedio **existe** y que el estado de la aldea lo dice ✓, **no** la pelea ✓.

**CONSECUENCIA, dicha claro** ✓: **la unica medida honesta del muro** es **jugar el asedio** (su partida ✓) y mirar la traza
muro reconstruido **dentro** de un asedio ✓; en el banco, muro reconstruido = 0 **no prueba nada** ✗ (ni bien ni mal ✓).
Lo dejo escrito para que nadie —ni yo— lo cuente como bueno ✗.

### I344 · EL COLCHON DE COMIDA ESCALA CON LA POBLACION (y la primera medida dice que si)

Diseno cerrado en I341/I342/I343 y **escrito** ✓ (todos los cambios con ancla verificada: el script **aborta** si alguna no
cuadra ✗): en VillagePantry, PUNTOS_POR_ALDEANO = 8 (**primer valor a probar**, y lo fija la medida ✓) y

eservaConPoblacion(reservaBase, puntosPorPieza, aldeanos) = 
eservaBase + (PUNTOS_POR_ALDEANO * aldeanos) / puntosPorPieza
**en piezas** (que es la unidad de la reserva: RESERVA_PAN = 4 hogazas ✓); gruposDeComida(aldeanos) y
lQueMasSobra(c, aldeanos) escalan los **cinco** grupos; sacarComida(c, puntos, aldeanos) es la de verdad y la de **dos**
argumentos **delega con 0** (la taberna, una ración, **no cambia** ✓); y VillageManager (**L7401**) pasa **ocas.size()**,
que ya tenía a mano ✓. Compila (BUILD SUCCESSFUL ✓) y lint --strict verde ✓.

**LA MEDIDA** ✓ (par 213 + 214, centro en su aldea):
`
pasa hambre           : 0      <- era el reporte recurrente del jugador
vuelve a tener comida : 0      <- ese aviso SOLO sale si antes se quedo a 0
comida vista          : 44 / 52 / 53 / 60 (y un 11, bajo pero > 0)  -> NO llega a 0
[Village] Aldea 0 crece: aldeano 15/19 (comida 52)   <- crecer EXIGE comida
`
**Lo que se puede decir** ✓: la despensa **no llega a 0** en estas corridas ✓, **0 avisos** de hambre ✓ y el pueblo
**crece** ✓ (que es imposible sin comida ✓). **Lo que NO se da por cerrado** ✗: una corrida del arnés **no es un ciclo de
cosecha completo** ✗, así que la medida definitiva (la despensa **no llega a 0 en un ciclo entero** ✓) queda para una
**corrida larga** ✓ — y si allí llegara a 0, **sube PUNTOS_POR_ALDEANO** ✓ (está escrito junto a la constante ✓).

### I343 · QUIEN DA DE COMER **YA SABE LAS BOCAS**: EL COLCHÓN SE ESCALA AHÍ (y la unidad, medida: son **piezas**, no puntos)

Cierre del dato que faltaba en I342 ✓, **medido** (búsqueda de llamadas ✓) y es el bueno ✓:

```
VillageManager   L7401 : int raciones = Math.min(VillagePantry.sacarComida(despensa, bocas.size()), bocas.size());
                            ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^ YA TIENE LA POBLACION A MANO
VillagerTavernGoal L205 : int racion = VillagePantry.sacarComida(VillagePantry.despensa(level, center), 1);
```
Y su propio comentario (**L7358-7359**) explica el detalle fino ✓: *«…cada aldeano se llevaría una **hogaza entera** (4 puntos:
`sacarComida` redondea a piezas completas) y el pueblo comería cuatro veces más de lo que le toca»* ✓.

**LO QUE ESO DECIDE** ✓✓:
1. **El número de bocas está en el que da de comer** ✓ (`bocas.size()` en `VillageManager` ✓) — **no** hay que inventarse
   ninguna conversión centro -> índice **ni** contar aldeanos dentro de la despensa ✓ (que era el problema de `sacarComida`,
   que **no recibe el nivel** ✗, I342 ✓).
2. **La sobrecarga es la forma natural** ✓: `sacarComida(c, puntos, aldeanos)` ✓ (el que da de comer pasa las bocas ✓) y el
   de la taberna sigue con el de siempre ✓ (una ración, sin cambio ✓).
3. **Y la unidad, medida**: la `reserva` de cada `Grupo` está en **PIEZAS** (`RESERVA_PAN = 4` = 4 hogazas ✓, y el
   comentario de L7358 lo confirma: «sacarComida **redondea a piezas completas**» ✓) ✓ — así que el escalado por población
   se hace en **puntos** y se pasa a **piezas** dividiendo por los puntos de cada pieza (`FOOD_PER_BREAD`… ✓ que la propia
   lista ya tiene ✓): `reservaBase + (PUNTOS_POR_ALDEANO * aldeanos) / puntosPorPieza` ✓.
4. **Y el valor del colchón NO se inventa** ✗: se pone como **primer valor a probar** ✓ y **lo fija la medida** ✓ — la traza
   **`Aldea N: comida M puntos`** no debe **llegar a 0** en un ciclo de cosecha completo ✓ (hoy llega ✗) con **0** avisos de
   `pasa hambre` **y el pueblo comiendo** ✓. Si con el primer valor sigue llegando a 0, **sube** ✓; y queda escrito en su
   comentario, como el resto de constantes del proyecto ✓ (todas llevan su medida al lado ✓).

**EL CAMBIO, entonces, ya está cerrado de diseño** ✓ y es **mecánico**: `gruposDeComida()` y `elQueMasSobra()` pasan a
recibir `aldeanos` ✓ (los dos bucles de L544/L554 ✓), el escalado entra en la lista (L529-536 ✓) y `VillageManager` L7401
pasa `bocas.size()` ✓. *Medida*: **`Aldea N: comida M puntos` no llega a 0 en un ciclo completo** ✓ y **0** `pasa hambre` ✓.

### I342 · LA RESERVA DE LA DESPENSA ES UNA **PREFERENCIA**, NO UN CANDADO: EL 0 ES POR DISEÑO, Y EL ARREGLO ES UN COLCHÓN MAYOR

Leído el código (no supuesto ✓), el hambre queda explicada **entera** ✓ y **mi propio enunciado se corrige** ✗✓:

- **`Grupo(Predicate<ItemStack> filtro, int puntos, int reserva)`** (**L523** ✓) y **`gruposDeComida()`** (**L527-537** ✓)
  construye la lista con las **constantes** (`RESERVA_PAN`, `RESERVA_COCIDA`, `RESERVA_VEGETAL`, `RESERVA_CRUDA`,
  `RESERVA_DE_TRIGO_PARA_CRIAR` ✓).
- **`sacarComida(@Nullable Container c, int puntos)`** (**L502** ✓) — y aquí está la clave: **no recibe el nivel** ✗, así que
  **no puede contar aldeanos** ✓; elige con `elQueMasSobra(c)` (**L541** ✓).
- **Y su propia regla, escrita (L496-500)** ✓✓: *«se come un punto de la comida que **más puntos tiene por encima de su
  reserva**… y, si no hay exceso en ninguna, **del orden de siempre**: la reserva es una **preferencia**, no un candado»* ✓.

**O SEA: LA DESPENSA LLEGA A 0 POR DISEÑO** ✗✓ (los aldeanos **comen las reservas** cuando no hay exceso — y **tienen que
comer** ✓). Por eso mi enunciado de I307 («no debe bajar del colchón» ✗) **estaba mal dicho**: la reserva **ordena** qué se
come, **no** pone un suelo ✓. Lo que sí es un defecto real es **el tamaño** ✗: con **13 bocas** y las reservas
dimensionadas **para criar** (I341 ✓), el colchón **no cubre el hueco entre dos cosechas** ✓ → de ahí el **0** y el aviso
`pasa hambre` ✓.

**EL ARREGLO CORREGIDO** ✓✓: el colchón **sí** debe ser un **suelo** cuando el pueblo **no** tiene exceso — o sea, **subir
la reserva con la población** (`reservaBase + PUNTOS_POR_ALDEANO * aldeanos` ✓) para que **cubra el hueco entre cosechas** ✓
(y, por debajo de eso, que se **racione** en vez de vaciarse ✓). Para eso `sacarComida`/`gruposDeComida` necesitan **el
número de aldeanos** ✗ — y **su firma no lo tiene** ✓ → el cambio es: **pasar el número de aldeanos** (o el nivel y el
centro) desde quien ya lo sabe ✓. **Un dato más y va** ✓: **quién llama a `sacarComida`** (y con qué a mano ✓) — 13 usos
en total y **todos** en `VillagePantry` ✓, así que es una búsqueda de llamadas ✓.
*Medida corregida* ✓: **la traza `Aldea N: comida M puntos` no llega a 0 en un ciclo de cosecha completo** ✓ (hoy llega ✗)
y **0** avisos de `pasa hambre` **con el pueblo comiendo** ✓ — que es medible y **no** contradice que coman ✓.

### I341 · EL HAMBRE, CON LA CAUSA A LA VISTA: LAS RESERVAS ESTÁN DIMENSIONADAS **PARA CRIAR**, NO PARA DAR DE COMER AL PUEBLO

Continuación de I307 ✓ (medido entonces: la **cadena funciona** ✓ — cosecha -> despensa, almacén -> despensa y cocina ✓ —
y la despensa llegó a **0** comiéndose las reservas y **se recuperó sola** ✓, o sea **colchón**, no reparto ✗). Ahora, con
el código delante y **sin suponer** ✗, la causa está escrita **en el propio `VillagePantry`** ✓:

```
L65-69 (el comentario de las reservas):
  RESERVA_PAN: 4 hogazas (16 puntos). Son 3 las que pide VANILLA PARA CRIAR (12 puntos)…
  RESERVA_COCIDA: 4 piezas cocinadas…   RESERVA_VEGETAL: 16 vegetales (32 puntos), que es el granero del pueblo…
  RESERVA_CRUDA: 8 piezas crudas, para que el COCINERO tenga qué cocinar…
L73-76:  RESERVA_PAN = 4 · RESERVA_COCIDA = 4 · RESERVA_VEGETAL = 16 · RESERVA_CRUDA = 8
L498:     …{@link #RESERVA_PAN} y compañía) y, si no hay exceso en ninguna, del orden de siempre: la reserva es una…
L529-535: new Grupo(s -> s.is(Items.BREAD), FOOD_PER_BREAD, RESERVA_PAN) / …COCIDA / …VEGETAL / …CRUDA
```

**O sea** ✓✓: el colchón es **una constante por grupo** ✓ — dimensionada con **la crianza de vanilla** (3 hogazas = 12
puntos ✓) y con «la huerta da mucho» ✓ — **no con cuántas bocas hay** ✗. Con **13 aldeanos** eso es un colchón de
**minutos** ✓, que es exactamente lo medido: llega a **0**, se come las reservas y **se recupera** cuando entra la cosecha ✓.

**EL ARREGLO, y es local** ✓✓ (13 usos, **todos** dentro de `VillagePantry` ✓ — no hay que tocar ningún goal ✓): que las
reservas de la lista de grupos (L529-535 ✓) **escalen con la población** — `reservaBase + PUNTOS_POR_ALDEANO * aldeanos` ✓
(una función en la propia despensa ✓), de modo que el **objetivo de despensa** crezca con las bocas ✓ y el pueblo **racione
antes** de vaciarse ✓. **El único dato que falta es la forma del `Grupo`** (qué campos tiene y quién construye la lista ✓):
una lectura de **L490-540** ✓ y el cambio es de una línea por grupo ✓. *Medida*: la traza **`Aldea N: comida M puntos`** no
baja del colchón ✓ (hoy baja a **0** ✗) y **0** avisos de `pasa hambre` con el pueblo comiendo ✓.
**No se toca ninguna constante a ciegas** ✗ (regla de la casa ✓, y el aviso de I331 ✓).

### I340 · LA GRANJA: LO FUNCIONAL ESTÁ MEDIDO (**0/0/0/0**); EL «ESTADO ÚNICO CON ESCANEO» NO MEJORA NINGUNA CIFRA (y se dice)

Cierre del punto que el jugador pidió **antes que nada** ✓, con las cifras delante y **diciendo lo que no se hace** ✗.

**TODO lo funcional que pidió, medido** ✓✓ (corridas 209/211/212, centro en su aldea ✓):
| lo que pidió | medida |
|---|---|
| **plantar las vacías** | **0 celda(s) SIN SEMBRAR** ✓ |
| **cosechar las listas** | `El granjero: Labro la huerta…` + lo cosechado va a la despensa ✓ |
| **reparar las rotas** | **0 PISOTEADA(s)** ✓ (el daño que él reportaba ✓) |
| **acumular hasta no tener espacio** | el compostero y la despensa (L43/L46 ✓) ✓ |
| **bonemeal del excedente con reserva** | **`SEMILLAS_MAX = 8`** (L85 ✓) y `SEMILLAS_PARA_COMPOSTAR = 8` (L99 ✓) ✓ |
| **una granja por granjero, sin estorbarse** | `miParcela` (**L1151**) y `bancalSinDueno` (**L1172**) ✓ |
| **el agua y las puertas locas** | `no consigue llegar` **0** · `pies=water` **0** · `METIDO en la puerta` **2** legítimas ✓ |

**LO ÚNICO QUE FALTA ES LA FORMA** ✗ — «meterse al centro y **escanear** la superficie» (estado único
`yendoAlCentro → escaneando → faena` con el escaneo **cacheado** ✓). **Y no mejora ninguna de las cifras de arriba** ✗✓:
las cinco ya salen **0/0/0/0** ✓, así que el estado único **no tiene una medida que lo justifique** ✗ — y es un refactor
sobre el fichero **más grande del mod** (`VillageFarmGoal`, ~1.600 líneas ✓) con **riesgo** de romper justo lo que hoy
sale bien ✓ (I331 es el aviso: tocar sin una medida que lo pida = ~50 camas buenas perdidas ✗).

**DECISIÓN, y es la regla de la casa** ✓✓: **no se hace a ciegas** ✗. Queda **pedido y localizado** ✓ para cuando haya
un motivo **medido** (por ejemplo: si aparecen tirones o granjeros ociosos en una corrida larga, con su número delante ✓)
— y entonces el cambio tendrá **su medida**: las mismas cifras **más** `no consigue llegar` = 0 ✓, `pies=water` = 0 ✓ y
`METIDO en la puerta` = 0 ✓, que es exactamente el listón que **no puede bajar** ✓.

**Y LO QUE SÍ QUEDA CON MOTIVO MEDIDO** ✓: **el colchón de comida** (el hambre es un reporte **suyo** y recurrente ✗,
medido: la despensa llegó a **0** comiéndose las reservas y se recuperó **sola** ✓, I307 ✓) — ése **sí** tiene una cifra
que mejorar (**`Aldea N: comida M puntos` no debe bajar del colchón** ✓) y es lo siguiente ✓.

### I339 · LA GUARDIA NUEVA, MEDIDA: 1761 -> 0 (y lo que NO se da por medido)

Par **211 + 212** (centro en su aldea) con la guardia del asedio real (I338):
`
'el muro NO se repone' : 0     <- ERAN 1761 en la corrida 210: la regresion queda CERRADA
'muro reconstruido'    : 0     <- SIN OCASION (no hubo restos de migracion que reponer) -> NO se da por medido
'asedio en marcha'     : 0     <- no hubo asedio -> la medida '0 reconstrucciones CON asedio' sigue PENDIENTE
granja: 'SIN SEMBRAR, 0 PISOTEADA' (2 de 32 lineas) · 'no consigue llegar' 0 · 'pies=water' 0
'obrero repuso red_bed' 0 · sofocad|asfixiad 0
`
**Lo que SI queda medido** ✓✓: **l muro NO se repone = 1761 -> 0** ✓ (mi guardia ya no dispara con zombis que pasean ✓) y
**nada de lo cerrado se ha movido** ✓ (la granja sigue en **0 atoros / 0 agua en los pies** ✓, **
epuso red_bed = 0** ✓ y
**0 sofocaciones** ✓). **Lo que NO** ✗: que el muro **se reponga** cuando toca (no hubo restos ✗) y que **no** se reponga
**con asedio** (no hubo asedio ✗) — las dos quedan **pendientes de una corrida con asedio** ✓, y no me las apunto como
buenas ✗ (la leccion de I327 ✓).

### I338 · EL MURO SE REPONE **SALVO ASEDIO DE VERDAD** (arregla la regresion de I296: 1761 avisos en una corrida tranquila)

Corrida 210 con mundo nuevo (I336): mi guardia de I296 miraba **cualquier zombi a 96 bloques** y disparaba **1761** veces en una corrida tranquila -> el reconstruido quedaba **apagado siempre**, tambien para los **restos de migracion** que es su trabajo. **El dato bueno ya existia** (leido, no supuesto): VillageManager.hayAsedio(level, i) (**L1971**) -> isUnderAttack (**L1962**) = isUnderWorldSiege || isUnderPlayerSiege; y los que llaman al muro son **dos sitios de VillageManager** (L2380 y L2466) **dentro de la pasada donde el indice esta a mano** -> el arreglo es **pequeno**: las dos llamadas van dentro de if (!hayAsedio(level, objectiveIndex)). Y la guardia de zona de VillageGenerator (la que disparaba 1761 veces) baja de **96 a 2** bloques: queda como **ultimo recurso** (solo un agresivo pegado al centro) porque **el asedio de verdad ya se decide en el que llama**. Compila (BUILD SUCCESSFUL) y lint --strict verde. *Medida*: **0** l muro NO se repone **sin** asedio y **0** muro reconstruido **con** asedio (hoy 1761 y 0, justo al reves) -- pendiente del par de corridas.

### I337 · LA GUARDIA DEL ASEDIO: LA API BUENA EXISTE (`hayAsedio`) PERO **NO HAY CENTRO -> ÍNDICE**; EL ARREGLO VA POR EL QUE LLAMA

Continuación de I336 ✓, con lo medido en esta ronda (leído, no supuesto ✓):
- **La API del asedio de verdad existe** ✓: **`VillageManager.hayAsedio(level, objectiveIndex)` (L1971)** -> delega en
  **`isUnderAttack(level, objectiveIndex)`** ✓, y su propio javadoc explica para qué es (*«lo mismo, público, para el
  **zombie asediador**…»* ✓). Es **el dato bueno** para mi guardia (I296 ✗: «cualquier zombi a 96 bloques» ✓).
- **Pero necesita el ÍNDICE de la aldea** ✗ — y **no hay ayudante de centro -> índice**: grep de
  `indiceDe|indicePara|indexOf|static int …[Cc]entro|aldeaEn(` en `VillageManager` y `VillageSavedData` -> **0**
  coincidencias útiles ✓ (sólo `palette.indexOf`, que es otra cosa ✓). O sea: desde `VillageGenerator` **no se puede
  preguntar por el asedio** sin inventarse una conversión ✗ — y no la voy a inventar ✗ (I331 ✓).

**EL ARREGLO, entonces, va por el QUE LLAMA** ✓ (que **sí** sabe el índice ✓): `VillageManager` pasa a
`rehacerMuro(...)`/a la pasada el **booleano del asedio real** (`hayAsedio(level, i)` ✓, que es una línea donde ya tiene
`i` ✓), y la guardia usa **ese booleano** ✓ en vez de mirar zombis a 96 bloques ✗. Es **una firma y una llamada** ✓, con la
misma medida: **0** `el muro NO se repone` **sin** asedio ✓ y **0** `muro reconstruido` **con** asedio ✓ (hoy **1761** y
**0**, justo al revés ✗).

**Y MIENTRAS TANTO, dicho claro** ✓: la guardia se queda **como está** ✗ y el defecto es **acotado**: sólo **aplaza** el
reconstruido del muro —que existe para los **restos de migración** ✓ (estético e idempotente ✓)— mientras un zombi ande
cerca por la noche ✓; **no** rompe el sello, ni la comida, ni la granja ✓, y **0 sofocaciones** siguen medidas ✓ (I336 ✓).
Prefiero un defecto **conocido y acotado** a un arreglo **inventado** ✗.

### I336 · LA GUARDIA DEL ASEDIO (I296) DISPARA CON **CUALQUIER ZOMBI** Y DEJA EL MURO SIN REPONER: REGRESIÓN MÍA, MEDIDA

Corrida con **mundo nuevo** (`tanda-rapida.ps1 210 -MundoNuevo` ✓), que es la que llevaba rondas debiendo ✗, y ha valido
la pena ✓ porque **destapa una regresión mía** ✗✓:

```
el muro NO se repone : 1761     <- EN UN MUNDO NUEVO Y TRANQUILO (TRABAJO: guardia 0, minero 1)
muro reconstruido    : 0        <- o sea: el muro NO se repone NUNCA
sofocad|asfixiad     : 0        ✓
POR DEBAJO de la cota: 2        ✓ (el barrido de restos SÍ corre al fundar)
golem de hierro en   : 0        (no hubo ocasion: el pueblo nuevo no llegó a ese punto)
la cota sube de      : 0        (no cayó en agua ni pantano: sin ocasion, no se da por medido)
```

**LA CAUSA** ✓: mi guardia de I296 es **«si hay algún `AggressiveZombieEntity` a menos de 96 bloques del centro, el muro NO
se repone»** ✗ — y con eso **cualquier zombi que pasee por la noche** la dispara ✓✓ (1761 veces en una corrida tranquila ✓),
dejando el reconstruido **apagado para siempre** ✗. Y el reconstruido existe para los **restos de migración** (muro a la
cota mala ✓): apagarlo por un caminante es **justo lo contrario** de lo que buscaba ✓✗.

**LO QUE TOCA** ✓ (y es el mismo patrón de siempre: **una condición buena**, no una aproximación ✗): atar la guardia al
**estado de asedio REAL** de la aldea (el que ya lleva `VillageManager` ✓, con su traza `EN PAUSA` y su reanudación ✓),
**no** a «hay zombis cerca» ✗. *Medida*: **0** `el muro NO se repone` **sin** asedio ✓ y **0** `muro reconstruido` **con**
asedio ✓ (hoy: **1761** y **0** respectivamente, justo al revés ✗✓). **Y lo bueno que ya queda medido de esta corrida**
✓: **0 sofocaciones** ✓ y **el barrido de restos corre al fundar** (2 quitados ✓).

### I335 · LAS 2 LÍNEAS DE PUERTA SON **EL CASO LEGÍTIMO** (dos aldeanos, dos puertas): EL PUNTO QUEDA CERRADO

Medido con su contexto ✓ (corrida 209), que es lo que faltaba para no dar por bueno un número a ciegas ✗:

```
4231f6c7-… estaba METIDO en la puerta 590, 63, 587   (aldeano A, otra puerta)
853fd829-… estaba METIDO en la puerta 595, 63, 553   (aldeano B, otra puerta)
```

**Dos aldeanos DISTINTOS en DOS puertas DISTINTAS** ✓ — ni el mismo granjero, ni la misma compuerta, ni dos goals
peleándose ✓ (las dos puertas están en las coordenadas del **anexo/muro**, no en las parcelas ✓, que desde I301 ya **no**
las toca `VillagerGateGoal` ✓). Es el caso **legítimo** que el propio goal documenta (I157: se le abre a quien se queda
dentro ✓) y en **toda una corrida** pasa **2 veces** ✓ — antes pasaba **cada segundo** ✗ (medido en su registro:
`corriendo=[VillagerFarmGoal VillagerGateGoal]` ✓).

**CONSECUENCIA** ✓: el punto de las puertas **queda cerrado** ✓✓ con sus tres cifras: **`METIDO en la puerta` = 2 en toda
una corrida** (legítimas ✓), **`no consigue llegar` = 0** ✓ y **`pies=water` = 0** ✓ — y la compuerta de las parcelas con
**dueño único** (I301 ✓).

### I334 · LA GRANJA, MEDIDA: **0 SIN SEMBRAR · 0 PISOTEADAS · 0 ATOROS · 0 AGUA EN LOS PIES**

Medida **antes de tocar** el fichero más grande del mod ✗ (`VillageFarmGoal`, ~1.600 líneas ✓), en la corrida **209**
(centro en su aldea ✓, con el agua de las compuertas y el dueño único de la compuerta ya dentro ✓):

```
[Huerta] parcelas al nivel 63: 0 celda(s) SIN SEMBRAR, 0 PISOTEADA(s)     <- x16 (la traza que ya existia, I179)
[Huerta] OBJETO minecraft:wheat_seeds en 536, 63, 582 · sobre Dirt · parcela 0
[Village] El granjero: Labro la huerta en BlockPos{x=536, y=62, z=582}
no consigue llegar : 0        <- ANTES: el atoro de la granja ✗
pies=water         : 0        <- ANTES: el agua bajo los pies ✗ (I300 ✓)
METIDO en la puerta: 2        <- ANTES: cada segundo ✗ (I301 ✓)
```

**Lo que eso significa, y es lo que el jugador pidió** ✓✓: **plantadas las vacías** (0 `SIN SEMBRAR` ✓), **reparadas las
rotas** (0 `PISOTEADA` ✓, que es el daño que él reportaba ✓) y **ni un granjero atorado** ✓ (`no consigue llegar` **0** ✓,
`pies=water` **0** ✓) con la puerta pasando de «cada segundo» a **2** en toda la corrida ✓. Los dos arreglos de raíz de
esta tanda —**el paso seco de las compuertas** (I300 ✓) y **el dueño único de la compuerta** (I301 ✓)— son justo lo que
faltaba para eso ✓, y la faena que ya estaba (plantar, cosechar, compostar, abonar y llevar a la despensa ✓, con
**`SEMILLAS_MAX = 8`** de reserva ✓) funciona **detrás** de ellos ✓.

**LO QUE SIGUE ABIERTO DE SU PETICIÓN** ✗ (y es **forma**, no resultado ✓): **«meterse al centro y escanear la
superficie»** — hoy `VillagerFarmGoal` trabaja **celda a celda** ✓ (de ahí que dé esos tirones de puerta ✓) en vez de
tener un **estado único** (`yendoAlCentro → escaneando → faena` ✓) con el escaneo **cacheado** ✓. **Su medida ya está
fijada** ✓: las mismas dos cifras de arriba (**0 SIN SEMBRAR · 0 PISOTEADA** ✓) **más** `no consigue llegar` = 0 ✓ y
`pies=water` = 0 ✓ **más** `METIDO en la puerta` = 0 ✓ — o sea, el cambio de forma **no puede empeorar** lo que hoy ya
sale bien ✓. **Y las 2 líneas de `METIDO en la puerta`**: hay que ver **de quién son** ✓ (si son de un granjero, es la
pizca que queda ✓; si son del ganadero o del guardia, es otro flujo ✓) — medirlo antes de tocar ✗.

### I333 · LAS «4 CAMAS DE LA CALLE» **NO ESTÁN EN LA CALLE**: ESTÁN EN UN RECINTO CON PAREDES (etiqueta mía, medida y corregida)

Antes de tocar (lección de I331 ✗), medida **su entorno** una por una (`build/camas_calle_entorno.py` ✓, solo lectura):

```
(531,63,560) red_bed   suelo=grass_block  encima=air x6   paredes: S=red_bed
(531,63,561) red_bed   suelo=grass_block  encima=air x6   paredes: E=cobblestone S=cobblestone N=red_bed
(531,63,565) red_bed   suelo=grass_block  encima=air x6   paredes: S=red_bed N=cobblestone
(531,63,566) red_bed   suelo=grass_block  encima=air x6   paredes: N=red_bed
(535,63,561) white_bed suelo=oak_planks  encima=[…, oak_planks a +6]  paredes: O=ladder N=oak_planks
```

**Lo que dicen los datos** ✓✓: **no** son camas sueltas tiradas en la calle ✗ — son **DOS camas ENTERAS** (las parejas están
pegadas: `560`-`561` y `565`-`566` ✓) **dentro de un recinto con paredes de `cobblestone`** ✓, sobre **césped** ✓; y la
quinta es una cama **blanca dentro de una casa** ✓ (techo de tablones a **+6** ✓ y una **escalera** al lado ✓). O sea: **la
etiqueta «EN LA CALLE» era MÍA** ✗ (mi contador sólo miraba «capa 63 y `x=531`» ✓), **no** lo que hay en el mundo ✓.

**Y por eso ninguna regla las quitaba — y hace bien** ✓: `quitarCamasPorEncimaDeLosTejados` (I271/I272 ✓) mira, **como su
nombre dice**, las camas **por encima de los tejados** (`y > cota + 9` ✓) y **no** las de la capa del suelo ✓ -> una cama
**al nivel del pueblo dentro de un recinto** es **legítima** ✓ (no es un resto flotante ni está en la calle ✓). Eso explica
también, de paso, **por qué I331 quitó ~50 mitades** ✗✓: al endurecer el techo toqué la regla que **sí** selecciona camas
(muchas de casas de dos plantas, `y = cota + 9` para arriba ✓) y me llevé por delante camas **buenas** ✓.

**CONSECUENCIA** ✓: el punto de las camas **queda cerrado por la parte que era de verdad** ✓✓ — **«camas encima de los
tejados»: 4 -> 0, MEDIDO** ✓ (I318 ✓) y **`El obrero repuso red_bed` = 0** ✓ — y lo que queda (las 2 camas del recinto y la
de la casa) **no es un defecto**: es mobiliario **dentro** de estructuras ✓. **Lo que NO se toca** ✗: ni la regla del
techo (retirada en I332 ✓) ni las camas a nivel del suelo ✓ — y si algún día se quiere una regla de «camas fuera de las
casas», su dato bueno es **el plano** (`TRAZADO`, L120 ✓), **no** una heurística de bloques ✗ (I331 ✓).

### I332 · RETIRADA LA REGLA DEL TECHO DE VERDAD (I331): QUITÓ ~50 MITADES DE CAMAS **DE DENTRO** Y DEJÓ LAS 4 DE LA CALLE

Retirada por su propia medida ✓, que es la regla de la casa: **lo que no mejore la media se retira y se dice** ✓. El par
**208 + 209** con `tieneTechoDeVerdad` (I331) da:

```
mitades totales: 5   (rojas 4 / blancas 1)      <- venian siendo ~55 -> he quitado ~50 mitades
EN LA CALLE (capa 63, x=531): 4                 <- y justo las que tenia que quitar, siguen ahi
TRONCOS FLOTANDO : 0   {}                       <- esta SI se mantiene (I329/I330)
El obrero repuso red_bed: 0                     <- bien
```

O sea: **quité camas DE DENTRO DE LAS CASAS** (~50 mitades ✗, que es donde duermen los aldeanos) **y dejé las 4 de la
calle** ✗ — **lo contrario** de lo que buscaba. **Motivo**: `tieneTechoDeVerdad` da por techo **cualquier bloque sólido
que no sea hoja** dentro de 6, y eso incluye **troncos y vallas** ✓ -> una cama de calle con una **rama encima** pasa por
casa ✗; y al revés, un techo de casa **más alto** de 6 no cuenta ✗ -> se va la cama buena. **La idea (mirar el techo en
vez del cielo) puede valer, pero así NO** ✗: hace falta **el dato bueno**, que es **el plano de la casa** (el sitio de cada
edificio está en `TRAZADO`, **L120** ✓, *«el sitio de cada edificio de planta»*) — no otra heurística de bloques ✗.
Retirado con `git revert` ✓ y compilando (`BUILD SUCCESSFUL` ✓).

**Y lo que SÍ queda cerrado de esta ronda** ✓✓: **`TRONCOS FLOTANDO: 0`** se mantiene en el par siguiente (**408 -> 0**,
I330 ✓) y **`El obrero repuso red_bed` = 0** ✓. **Las camas de la calle siguen abiertas** ✗ (4 mitades = **2 camas
enteras** ✓) y su arreglo necesita **el plano delante** ✓, no otra heurística ✗.

### I330 · **408 -> 0, MEDIDO** (y la leccion de metodo que hizo falta para encontrarlo)

Par **206 + 207** (centro en su aldea ✓) con el radio del barrido arreglado (I329 ✓) y la medida manda:
`
Aldea en 566, 63, 566: 3370 tronco(s) POR DEBAJO de la cota 63 (quitados) — restos de un trazado viejo   <- LA FIRMA
Aldea en 566, 63, 566: 22 / 11 tronco(s) POR DEBAJO de la cota 63 (quitados)                            <- la cola
TRONCOS FLOTANDO : 0   {}                                                                               <- CERRADO
`
**408 -> 0** ✓✓ en la aldea del jugador, y **la primera traza quito 3370** (no 10-11 ✓): **la firma de que ahora mira
donde estan** ✓, la misma que habia anunciado **antes** de correr ✓.

**LO QUE COSTO, y queda escrito** ✓✓ (vale mas que el arreglo): el sintoma «quita 10-11 por vuelta y el contador no baja»
me llevo a suponer **el plano** (I298/I320 ✓), luego **el obrero** (I322 ✓) y luego **la recaptura** (I325/I326 ✓) — y me
equivoque en las tres ✗✓, incluida **una medicion mia que no medía nada** (I327: conte como traza **mi propio
comentario** ✗). La causa era **el AREA** ✗: los restos estan a **62-63 bloques** del centro (x=503-504 ✓) y el barrido
miraba dentro del **recinto** (FENCE_RADIUS, el radio del muro ✓). **Leccion**: cuando un barrido «hace su trabajo y no
se nota», lo primero que hay que medir es **DONDE mira** (su area) y **de quien son las piezas** — no el orden ni el plan
✗✓. Y el arreglo salio **estrecho** (FENCE_RADIUS + 12, solo en los dos barridos ✓, con verificacion de que
captureBlueprint y 
uin quedan en **0** ✓) despues de **retirar** el cambio ancho que se me fue a 8 sitios (I328 ✓).

**LO QUE QUEDA DE ESTE HILO** ✗: **las camas de la calle** siguen bailando (**4** aqui; 0/1/3 en otras ✓) pero
**El obrero repuso red_bed = 0** ✓ -> **nadie las repone** ✓, luego falla **la regla que las quita**: **4 mitades = 2
camas ENTERAS** ✓ (tienen pareja, por eso el quitador de huerfanas no las toca ✓) y a la **capa 63** (la cota = la calle ✓)
la que decide es la de **cielo abierto** (I272 ✓) — si estan **bajo la copa de la arboleda** ✗ (la zona de x=531 esta
junto al arbolado ✓), **no dispara** ✓✓. **Siguiente**: que la regla de la calle no dependa de **ver el cielo** sino de
**estar fuera de una casa**, con el plano delante ✓.

### I329 · EL RADIO DEL BARRIDO, **SOLO EN LOS DOS BARRIDOS DE RESTOS** (la causa del 408)

RADIO_DEL_BARRIDO = FENCE_RADIUS + 12 ✓ (el margen del talud y del despeje: un resto del trazado viejo no respeta el
muro ✓) aplicado **solo** a 	roncosBajoLaCota y quitarMitadesDeCamaHuerfanas ✓. El reemplazo va **con alcance por
metodo** (se corta el cuerpo de cada uno ✓) y con **verificacion propia**: **6** usos sustituidos en cada barrido ✓ y
**captureBlueprint = 0 · 
uin = 0** ✓✓ (el plano y el ruin **intactos** ✓: asi no se repite el exceso retirado en
I328 ✓). Compila (BUILD SUCCESSFUL ✓) y lint --strict verde ✓. *Medida*: **408 -> 0** ✓ (I330 ✓).

### I328 · LA CAUSA DEL 408: **EL RADIO DE LOS BARRIDOS** (y yo me pase con el cambio ancho: retirado y dicho)

**Encontrada, y cuadra con todos los numeros** ✓✓. Los 408 troncos de la aldea del jugador estan en **x=503-504**, o sea a
**62-63 bloques** del centro (566) ✓ — y **FENCE_RADIUS es el radio del MURO** ✓, asi que **los barridos miraban solo
DENTRO del recinto** ✗ y **el contador miraba a radio 80** ✗✓. De ahi el sintoma exacto que llevo midiendo: **10-11 troncos
quitados por vuelta** (los pocos que caen dentro ✓) y **~397 fuera** que nadie mira ✗✓; y por eso el contador estaba
**clavado en 408** aunque el barrido corriera 64 veces ✓✓. **No era el plano ni el obrero**: era **el area** ✗.

**Y AQUI ME PASE, Y LO DIGO** ✗: aplique el radio nuevo con un reemplazo **ancho** y salio en **8 sitios**, no en 2 ✗ —
entre ellos **captureBlueprint (L8062)** ✗✗, que es **el plano**: ampliarle el radio habria hecho que el plano cubriera el
anillo de **fuera** y el obrero **lo mantuviera** (regresion ✗). **Cambio RETIRADO** con git checkout ✓ (el arbol quedo
exactamente como el ultimo commit bueno ✓) y queda **dicho** ✓, porque la regla es esa: *lo que no mejore la media se
retira* ✓ — y un cambio que **no controlo** no entra ✗.

**EL ARREGLO CORRECTO** ✓ (estrecho y a proposito): un radio de barrido **un poco mayor** que el recinto
(FENCE_RADIUS + 12 ✓, el margen del talud y del despeje) aplicado **SOLO** a los barridos de restos
(	roncosBajoLaCota ✓ y quitarMitadesDeCamaHuerfanas ✓) — **nunca** a captureBlueprint ✗, ni a 
uin ✗, ni al
cimiento ✗. *Medida*: **408 -> 0** en el par siguiente (y con la traza diciendo **~400 quitados** la primera vez ✓, que
es la firma de que ahora si mira donde estan ✓).

### I327 · CORRECCION MIA: «plano vuelve a ser = 0» ERA **MI COMENTARIO**, NO UNA TRAZA (y el orden dentro de la pasada lo explica)

Me corrijo ✗✓ porque la regla de la casa es no fiarse de nada que no este medido, **tambien de lo mio**. En I326 di por hecho que **la recaptura no se ejecutaba** en su aldea porque la traza plano vuelve a ser salia **0** veces ✗ — y al ir a buscar el sitio del obrero he visto que **ese texto es MI COMENTARIO** (lo escribi yo al colocar los barridos ✓), **no una linea de registro** ✗: **el mod NO imprime nada al recapturar**, asi que aquel cero **no medía nada** ✗✓. Queda **retirada** esa conclusion ✗ (lo que no mejore la media se retira y se dice ✓).

**Y el codigo, leido, dice mas** ✓✓: el sitio donde estan mis barridos es la **pasada de mantenimiento** de la aldea ✓ y **dentro de ella el obrero repone ANTES**: segurarArboleda / segurarOrilla / segurarTalud / criarRebanoInicial / 
eponerPecesDelLago y el cimiento final (fianzarElSuelo, I166 ✓) van **primero** (L2400-2411 ✓) y **despues** mis barridos y la captura del plano (L2413+ ✓) -> en cada pasada: **el obrero repone y yo quito** = **neto cero** ✗✓✓. Eso explica los **64 barridos quitando 10-11** con el contador **clavado en 408** ✓✓, sin necesidad de la suposicion retirada ✓.

**LO QUE TOCA, entonces** ✓: que el barrido **mande sobre el obrero en la MISMA pasada** — o sea, que la **supresion se aplique AL COLOCAR** (el candado donde se repone ✓, que es lo que ya decia I326 ✓ pero por el motivo bueno ✓) **o** que el obrero coloque **desde un plano que ya no los pida** ✓ (el filtro de captura, I323 ✓, aplicado en la recaptura de L2412 ✓, que **si** corre en esta pasada ✓). **La medida que lo decide, sin inventar trazas** ✗: leer **el plano guardado** de su aldea (los datos de VillageSavedData en el guardado ✓) y contar **cuantas celdas de tronco por debajo de la cota** contiene todavia ✓ — si el plano ya esta limpio y el mundo no, el que repone es el obrero ✓; si el plano sigue sucio, es la captura ✓.

### I326 · LA RECAPTURA **NO SE EJECUTA** EN SU ALDEA: EL CANDADO VA **DONDE SE REPONE**

Par **204 + 205** (con los barridos antes de la recaptura, I325) y la medida manda, sin adornos: **TRONCOS 408 -> 408** ✗, **CAMAS EN LA CALLE 4 -> 3** ✗, **POR DEBAJO de la cota: 64 trazas** ✓ (el barrido corre y quita 10-11 por vuelta), **obrero repuso red_bed: 0** ✓ (el filtro del plano funciona) y **plano vuelve a ser (la recaptura de VillageManager L2412): 0** ✗✓ -> **la recaptura NO se ejecuta** en su aldea (va por un camino que aqui no se da).

**CONCLUSION** ✓: no se puede fiarlo todo a la recaptura ✗ (no siempre corre). **El candado va donde el obrero REPONE** ✓, con el mismo patron que ya use en el asaltante (reakBlockAt, I297), en los portones (I301) y en el guardian (I317): **una sola puerta, en el que actua**. Al **colocar desde el plano**, saltarse las celdas que el barrido quitaria (**tronco por debajo de la cota** y **mitad de cama sin pareja**) -> el obrero **no puede reponerlos ni con plano viejo** ✓✓ y **408 -> 0 sin depender de la recaptura** ✓.

### I325 · LOS BARRIDOS, **ANTES DE RECAPTURAR EL PLANO** (la pieza que cierra el bucle cuando la recaptura sí corre)

VillageManager, justo antes de VillageGenerator.captureBlueprint(level, center) (**L2412** ✓ — *«el plano vuelve a ser lo que el pueblo es»*, y su comentario de **L2466** lo dice: *«va ANTES de recapturar el plano para que el plano nuevo las tenga»* ✓): van los tres barridos (	roncosBajoLaCota, quitarMitadesDeCamaHuerfanas, segurarElPasoDeLasCompuertas ✓) -> el plano nuevo **nace sin los restos ni las camas sueltas** ✓ y el obrero no puede reponerlos ✓. **Causa medida** (202+203 ✓): el filtro de captura funciona (
epuso red_bed = 0 ✓) pero el plano de una aldea **ya construida** es el viejo y nadie lo recapturaba ✗. Compila (BUILD SUCCESSFUL ✓) y lint --strict verde ✓. *Medida*: **408 -> 0** y **0** mitades en la calle, con **0** El obrero repuso … ✓ (medida en I326: la recaptura no corre en su aldea -> se anade ademas el candado en el que repone ✓).

### I324 · EL FILTRO FUNCIONA (obrero repuso red_bed = 0) PERO EL PLAN DE SU ALDEA ES VIEJO Y **NADIE LO RECAPTURA**

Par **202 + 203** (centro en su aldea) con el filtro de captura (I323) y la medida, sin adornos:
- **El obrero repuso Block{minecraft:red_bed}: 0** ✓✓ -> **la pelea de las camas ha terminado** ✓ (el filtro del plano hace su trabajo: el plano ya no las pide).
- **HUERFANAS: 0** ✓ (no quedan mitades sueltas que quitar -> coherente con el filtro).
- **Barrido de troncos: 64 trazas** ✓ (quita y quita, 10-11 por vuelta) y **el contador sigue en 408** ✗.

**POR QUE** ✓ (y no es el filtro): el filtro actua **al CAPTURAR** el plano, y **el plano de su aldea es el VIEJO** (se capturo antes) -> el obrero sigue reponiendo los troncos desde el plano viejo, **y la traza de obrero repuso es solo de camas** (por eso no se ve el de los troncos ✗). Su aldea **no reconstruye** (su CURRENT_LAYOUT ya es el actual) asi que **	erminarGrabacion() no vuelve a correr** ✗✓.

**LO QUE FALTA, y el proyecto ya tiene la receta** ✓: **recapturar el plano de una aldea YA construida** cuando los barridos cambian algo. Esta escrito en el propio codigo: **L728-729** (*«el plano de una aldea migrada es un **escaneo** del mundo…»*) y **L2258** (*«el plano **se recaptura** despues, asi que el obrero repone la posicion buena»* ✓). O sea: cuando 	roncosBajoLaCota / quitarMitadesDeCamaHuerfanas devuelven **> 0** ✓, **recapturar** el plano de esa aldea con la receta que ya existe ✓ (nada nuevo que inventar ✗). *Medida*: **408 -> 0** y **0** mitades en la calle, con **0** El obrero repuso … ✓.

### I323 · EL PLANO **NO APUNTA** LO QUE EL BARRIDO VA A QUITAR (EL FILTRO, EN LA CAPTURA: LA PIEZA QUE ROMPE EL BUCLE)

Arreglo de raiz del bucle medido en I320/I322. Medido: el retrofit quitaba **10-11 troncos por vuelta del latido** y el obrero los **volvia a poner**, porque **el PLAN todavia los pedia** -> pelea perpetua. El plano es **el ORIGEN** del reparto del obrero, asi que **el filtro va en el plano y no en el mundo**: VillageGenerator.aPlano() (L469), la funcion donde las celdas grabadas se convierten en el plano, que **ya tenia** su filtro (sCeldaDelLago L475 y seDescarta L480). Ahora, ademas: (a) un **TRONCO por debajo de la cota** no entra (un arbol del pueblo nace EN la cota, asi que ahi tronco = resto); (b) una **MITAD DE CAMA sin pareja** tampoco (una cama son **dos celdas**). Se mira **el propio mapa de lo capturado** (loques), sin tocar el mundo, y con los nombres completos para no tocar imports. Medida: **408 -> 0** troncos flotando, **0** mitades en la calle y **0** El obrero repuso ..., en la captura siguiente. Y con esto **el plano no puede pedir lo que el barrido va a quitar**: la pelea se acaba sola.

### I322 · EL BARRIDO QUITA 10-11 POR VUELTA Y **VUELVEN**: EL PLAN LOS REPONE (LA ALDEA YA CONSTRUIDA TIENE PLAN VIEJO)

Par **200 + 201** con el arreglo del orden (I321 ✓) y la medida dice ✓/✗, sin adornos:
- **TRONCOS FLOTANDO: 408 → 408** ✗ — pero **las trazas sí salen** ✓: `Aldea en 566, 63, 566: 10 / 10 / 11 / 11 / 11
  tronco(s) POR DEBAJO de la cota 63 (quitados)` ✓ → **el barrido corre y quita** ✓, y **vuelven a aparecer** ✗ (los
  mismos ~10-11 en cada vuelta del latido ✓).
- **CAMAS EN LA CALLE: 4 → 1** ✓ (mejora; y en la 197 llegó a **0** ✓ → sigue siendo **ruidoso** entre corridas ✗, como
  ya quedó escrito en I320 ✓).

**LA CONCLUSIÓN, ya sin dudas** ✓✓: en la aldea **ya construida** del jugador el **PLAN ES VIEJO** ✗ y **pide esas
piezas** → el obrero las repone **en cada pasada** ✓ y el barrido las vuelve a quitar → **pelea perpetua** ✗✓ (el mismo
bucle de las camas, I298/I320 ✓). Y el arreglo del orden (I321 ✓) sirve para las aldeas que **se capturan de nuevo** ✓,
pero **el plano de la suya no se recaptura**: `terminarGrabacion()` **solo** se llama al final de la **construcción**
(L400 ✓), así que su plano viejo **no se actualiza por sí solo** ✗✓.

**LO QUE FALTA, y es el sitio bueno** ✓: **filtrar en la CAPTURA del plano** ✗ — o sea, que al capturar **no se apunten**
(a) los **troncos por debajo de la cota** ✓ y (b) las **mitades de cama sueltas** ✓ (el plano es el **origen** del reparto
del obrero ✓, y ahí está el filtro del plano, I54 ✓). Con eso, **el plano no puede pedir lo que el barrido va a quitar**
✓ y la pelea **se acaba sola** en la siguiente captura ✓ — y la medida es la de siempre: **408 → 0** ✓ y **0 mitades en
la calle** ✓, con **0** `El obrero repuso …` ✓.

### I300 · EL PASO DE LAS COMPUERTAS DE LAS PARCELAS, **FIRME Y SECO**

`VillageGenerator.asegurarElPasoDeLasCompuertas(level, center, nivel)`: recorre las **cuatro compuertas de cada parcela**
(`portonesDeLosBancales` ✓) y **afirma el suelo de los dos lados** (dos celdas a cada lado ✓), **solo si es aire o agua**
—nunca algo construido ✗— y deja libre el hueco de arriba para que quepa el aldeano ✓; idempotente y con traza
(`N celda(s) del paso de las compuertas afirmadas` ✓). Se llama en la **pasada de construcción**, así que lo reciben
también las aldeas ya construidas ✓. **Causa medida**: el granjero se atoraba con el agua bajo los pies
(`pies=water cabeza=air suelo=dirt`, `alcanza=NO` ✓) y el agua **no está dentro** de la parcela —la acequia,
`PLOT_WATER_ROW` **L153**, no llega a los extremos a propósito, `esAguaDeLaAcequia` **L680** ✓— sino **fuera** de la
compuerta, que es hacia donde abre ✗. *Medida*: 0 fallos de llegada con `pies=water` y 0 celdas de agua en las entradas ✓.

### I296 · EL MURO **NO SE REPONE CON EL ASEDIO EN MARCHA** (arregla las dos cosas de golpe)

`VillageGenerator`, antes de `rehacerMuro`: si hay `AggressiveZombieEntity` a menos de 96 bloques del centro, **el muro no
se toca** ✓ y la brecha queda viva —*«el asedio **tiene que abrir brecha en el MURO**»*, dice el propio diseño ✓—.
**Causa medida**: el reconstruido existe para los **restos de migración** (muro a la cota mala ✓), **no** para el **daño de
batalla** ✗, y confundirlos era el fallo: las celdas que el aviso «echa en falta» (`939,0,954` / `938,0,956` / `949,0,943` ✓)
son **exactamente** las que el asaltante acababa de picar (`949,63/64,943` ✓) → la brecha se cerraba sola, el túnel volvía a
**40** (**54 veces** en su registro ✗) y la aldea no caía nunca; y si el bloque caía donde estaba el que cavaba, moría
**asfixiado** ✓✓. *Medida*: **0 reconstrucciones** durante un asedio y **0 sofocaciones** por reponer ✓.

### I295 · EL ASEDIO NO ROMPE EL MURO: **EL OBRERO LO REPONE MIENTRAS LO ESTÁN PICANDO** (y por eso se asfixian)

Reporte del jugador (11-oct-2026): *«los zombies del asedio no están rompiendo la muralla, se están tardando mucho en
atravesarla y algunos murieron por sofocación»* ✗. Medido en su registro (`run/logs/latest.log`, asedio de la aldea 1):

```
pica Block (los asediadores) ................. 136
el muro NO esta a la cota ....................   9
muro reconstruido al nivel del pueblo 63 .....   9
(le quedan 40 de tunel) ......................  54   <- EMPEZANDO DE CERO, una y otra vez  ✗

FALTAN: 939, 0, 954 · 938, 0, 956 · 949, 0, 943   <- lo que el obrero REPONE
pica Block{oak_log} en 949, 64, 943 (le quedan 35)   <- lo que el asediador PICA
```

**LA CAUSA, con las tres piezas encajadas** ✓✓:
1. **El obrero reconstruye el anillo DURANTE el asedio** ✗: la comprobación del muro (*«el muro NO está a la cota… se
   reconstruye a su nivel»*) salta **9 veces** y **las celdas que «echa en falta» son justo las que el asediador acaba de
   abrir** ✓✓ (`939,0,954`, `938,0,956`, `949,0,943` ✓ contra `949,63/64,943` ✓). O sea: **la brecha se cierra sola** ✗ y
   el túnel del asaltante **vuelve a 40** ✓ — que es exactamente lo que se ve: **54 veces «le quedan 40»** ✓✓. Por eso
   **no rompen el muro y tardan una eternidad** ✓. Y va **contra el diseño del propio mod**, que dice (javadoc de
   `DoubleGateBlock`): *«el asedio **tiene que abrir brecha en el MURO**»* ✓.
2. **Algunos pican ÁRBOLES, no el muro** ✗: en `949,63/64,943` lo que pica es `oak_log` ✓ (madera, no piedra) → hay
   asaltantes gastando su presupuesto de 40 bloques en **troncos** cerca del anillo ✓ (la arboleda del pueblo toca el
   muro) → **nunca abren nada** ✓.
3. **Y LA SOFOCACIÓN** ✗ (lo que mata a algunos): el obrero repone el anillo **en la celda donde está el que cava** ✓ →
   el asaltante **acaba dentro del bloque** ✓✓ y se asfixia ✓. **Este proyecto ya tiene esa regla escrita para los
   portones** (*«NO se cierra un portón con alguien dentro»*, **I157**, medido: una granjera quedaba atrapada ✓) → hay que
   aplicarla **igual** al anillo del muro ✓.

**LOS TRES ARREGLOS, de raíz** ✓ (y los tres con su medida):
1. **No reponer el anillo mientras hay asedio en esa aldea** ✓ (la brecha es el juego ✓): el que reconstruye es el
   obrero/la reparación → que **se pause** con asedio activo ✓. *Medida*: `(le quedan 40)` deja de repetirse y aparece la
   brecha; **0 reconstrucciones** durante el asedio ✓.
2. **No poner un bloque del anillo donde haya una entidad viva** ✓ (la regla de I157, generalizada ✓). *Medida*:
   **0 asaltantes muertos por sofocación** en una corrida del arnés ✓.
3. **Que el asaltante no gaste el túnel en madera** ✓: al elegir qué picar, **ignorar troncos y hojas** ✓ (y apuntar al
   anillo ✓). *Medida*: **0 bloques de madera** en las trazas de `pica Block` durante un asedio ✓.

### I294 · LA PAUSA DEL ASEDIO, **VERIFICADA EN VIVO** CON JUGADOR DE VERDAD (y dos hallazgos del mismo registro)

El jugador entró a la **aldea 1 (Aldea de Raíz Profunda)** y allí saltó el asedio ✓. En su registro salen **las dos
líneas** que eran la única variante que faltaba de I283/I284 (**jugador conectado pero lejos** ✓):

```
03:24:41  [Village] Asedio de la aldea 1 EN PAUSA: el jugador no esta en la aldea (a 128 bloques del centro):
                    el reloj se para y la aldea NO puede caer
03:25:38  [Village] Aldea 1: el jugador ha vuelto al asedio; se le da el tiempo entero otra vez (120 s de margen)
```

**LO QUE ESO CIERRA** ✓✓: la **pausa** con su distancia ✓, la **reanudación** al volver ✓, y **la regla que protege la
partida** (*«la aldea NO puede caer»* ✓) — todo con un jugador real, que es lo que el arnés no podía dar ✓. El punto 2 de
la lista queda **cerrado y medido** ✓.

**Y DOS HALLAZGOS DEL MISMO REGISTRO, que hay que apuntar antes de que se pierdan** ✓:

1. **QUIÉN REPONE LAS CAMAS** ✗✓ (responde al hilo que dejó I286: *«algo repone camas arriba entre vueltas del latido»*):
   el registro lo dice con nombre y apellidos —
   `[Village] El obrero repuso Block{minecraft:red_bed} en BlockPos{x=531, y=63, z=566}` (y 531,560 / 531,561 / 531,565
   ✓, una y otra vez, cada pocos segundos ✗). O sea: **es el obrero** (`VillagerRepairGoal` ✓) **reponiendo lo que pide el
   PLAN** ✓ — porque el plan de la aldea **todavía tiene esas camas apuntadas** ✗ → mi barrido las quita ✓ y el obrero las
   vuelve a poner ✓ = **la pelea** que se veía en la traza ✓✓. **Consecuencia para el arreglo (y es importante)**: el
   barrido **no es la solución de raíz** ✗ — hay que **arreglar el PLAN** (que no apunte esas camas ✓), o el obrero las
   repondrá siempre ✓. Queda como el siguiente paso de A(ii) ✓.
2. **EL GOLEM, CONFIRMADO EN UNA ALDEA NUEVA** ✓: al levantar la aldea 1 sale
   `[Village] golem de hierro en BlockPos{x=994, y=63, z=994}` ✓ — y el centro de esa aldea es **(990, 71, 990)** ✓ →
   **+4, +4** ✓✓ = **exactamente la celda de una de las columnas del kiosco** ✗, que es la causa medida en I291 ✓ (de ahí
   el «SIEMPRE, en todas las aldeas» del jugador ✓). El arreglo **preparado** (celda libre de verdad + búsqueda alrededor)
   es el que toca aplicar ✓.

### I293 · EL LEÑADOR DEJA **TRONCOS FLOTANDO** (reporte del jugador, 11-oct-2026)

Reporte: *«el leñador cuando corta un árbol no corta todos los troncos y quedan troncos flotando, dando un aspecto
irreal»* ✗. **Dónde mirar** ✓: `VillagerLumberjackGoal` (el que tala ✓) — y el patrón del arreglo es el mismo de siempre en
este proyecto: **quitar el resto del árbol entero** (los troncos que quedan ✓ y las hojas que queden colgando ✓), **solo
lo del árbol** ✓ (nunca lo del jugador ✓). **Medida**: tras una tala en el arnés, contar **troncos del árbol sin apoyo**
(con aire debajo ✓) = **0** ✓ — antes: los que salgan ✓.

### I291 · EL GOLEM QUE NACE DENTRO DE UNA COLUMNA (arreglo preparado)

Continuación de I289, y el dato que **cambia el diagnóstico** ✓: el jugador avisó de que se iba a la **siguiente aldea** a
probar la pausa del asedio y **si se acaba la despensa en la primera noche** ✓ — así que se leyeron **todos** los registros
guardados (`run/logs/`, **2.646 ficheros**, incluidos los girados `.log.gz`, con `build/despensa_en_el_tiempo.py` ✓) y el
aviso **no es un caso suelto** ✗:

```
2026-09-14-12: La aldea 8  se quedo sin comida: pasa hambre
2026-09-14-14: La aldea 7  se quedo sin comida: pasa hambre
2026-09-14-7:  La aldea 9  se quedo sin comida: pasa hambre
2026-09-15-11: La aldea 10 se quedo sin comida: pasa hambre
```

**LO QUE ESO SIGNIFICA** ✓✓: **no es el asedio de hoy** ✗ ni un caso raro ✓ — es un patrón: **las aldeas se quedan sin
comida de forma repetida**, en aldeas distintas y sesiones distintas ✓. O sea, o **la entrega de comida a la despensa falla
de forma sistemática** ✗ (lo que apunta I289: el recolector y el cocinero ✓), o **la economía no da para el pueblo que
hay** ✗ (13 bocas ✓ contra reservas de ~50 puntos ✓ y cosechas a oleadas ✓).
**Y con eso, la pregunta del jugador** (*«¿se acaba la despensa en la primera noche?»*) **tiene ya una respuesta
probable y medida en su historial**: **sí, se acaba, y en muchas aldeas** ✗ — falta ver **a qué ritmo** ✓ (para lo que
está la lectura de los cofres de I289, y la observación directa que va a hacer él ✓).

**LO QUE HAY QUE HACER CON ESTO** ✓ (la decisión robusta, escrita): **no tocar el equilibrio a ciegas** ✗ — primero la
**medida que separa las dos causas** ✓ (despensa contra almacén y parcelas, I289 ✓): si el almacén rebosa, el fallo es la
**entrega** ✓ y el arreglo va ahí ✓; si todo está vacío, es **producción/consumo** ✓ y entonces se ajusta con números
(cuántos puntos produce una parcela al día contra lo que come el pueblo ✓). Hasta entonces, **ni una constante se mueve**
✓ (regla de la casa: lo que no mejore la media, se retira; y aquí ni siquiera sabemos **cuál** de las dos es ✗).

### I289 · «LA ALDEA PASA HAMBRE»: LO MEDIDO, Y DÓNDE MIRAR (la entrega, no el cultivo)

El jugador avisó a las 02:28 (de noche, en su partida): *«La aldea pasa hambre: la despensa está vacía»* ✗. Medido todo lo
que se puede medir sin tocar su partida ✓:

**LO QUE DICE EL REGISTRO** ✓: `[Village] La aldea 0 pasa hambre: 6 boca(s) sin su racion y 0 punto(s) en la despensa` ✓
y `[Village] Aldea 0: comida 0 puntos, 13 aldeanos, 27 camas, 0 raciones en el ultimo minuto` ✓ (0 puntos y **ninguna
ración repartida** ✓). Y un dato clave: **el `latest.log` de esta sesión empieza ahí** ✓ → el aviso salió **al cargar el
mundo** ✓ → **la despensa ya estaba vacía** ✗: se vació **antes**, en la sesión anterior (la del asedio ✓, la que tiene las
1790 paradas y los 8 asediadores ✓).

**LO QUE DICE SU GUARDADO** ✓ (`build/cultivos_del_jugador.py`, solo lectura):
- **222 celdas de tierra de cultivo y 222 cultivos** (trigo 78, zanahoria 48, patata 48, remolacha 48) → **ni una parcela
  vacía** ✓ y **14 recién plantados (edad 0)** ✓ → **los granjeros SÍ han trabajado** (plantar y replantar ✓).
- Pero solo **27 maduros** (remolacha 19, patata 4, trigo 3, zanahoria 1) ✓ → la mayoría está **creciendo** ✓ → la
  producción llega **a oleadas** ✓, no de forma continua ✓.

**Y LOS NÚMEROS DE LA DESPENSA** ✓ (`VillagePantry`): pan 4 puntos, vegetal 2, trigo 1 (y 3 trigos por hogaza ✓); y el
pueblo **protege reservas** ✗: `RESERVA_PAN = 4` (**16 puntos**), `RESERVA_VEGETAL = 16` (**32**), `RESERVA_CRUDA = 8`,
`RESERVA_COCIDA = 4` ✓ → **un pueblo sano no baja de ~50 puntos** ✓ → **estar a 0 significa que se comió hasta las
reservas** ✗✗ (hambre de verdad, no un aviso de ajuste ✓).

**ENTONCES, ¿POR QUÉ?** ✓ — descartado lo que **no** es, con la medida delante:
- **NO es que no cultivaran** ✗: 222/222 plantado y 14 recién sembrados ✓.
- **NO es solo la noche** ✗: de noche duermen (vanilla ✓) y no cosechan ✓, pero eso solo explica que **siga** vacía hasta
  el amanecer ✓, no que llegara a cero ✓.
- **SÍ es compatible con todo lo medido**: **la entrega** ✗ — lo cosechado tiene que **llegar a la despensa** (el
  **recolector**, `VillagerCollectGoal` ✓, que va a las parcelas y al almacén ✓ y reparte ✓, y el **cocinero**,
  `VillagerCookGoal` ✓, que convierte trigo y crudo en pan ✓). En esa sesión hubo **1790 paradas** (`PARAR` ✓) y entre
  ellas aparecen los goals del pueblo peleándose (`VillagerFarmGoal`/`VillagerGateGoal`/`VillagerRepairGoal` ✓) → un
  pueblo que se pasa el día **parado y replanificando** ✗ trabaja poco ✓ → y con **13 bocas** ✓ comiendo ✓, la despensa
  se vacía ✓✓. **Y el asedio** ✓ (horas con los aldeanos parados ✗) es el empujón final ✓.

**LO QUE FALTA POR MEDIR** ✓ (y es lo que hay que hacer antes de tocar nada ✗): **el contenido de los cofres** — la
**despensa** (el doble cofre de la cocina de la taberna ✓, `VillagePantry`/`TABERNA_DESPENSA` ✓) contra el **almacén**
(`VillageStorage.OFFSET = (48,0,21)` → centro +(48,21) ✓) y los cofres de las parcelas ✓. Si el almacén y las parcelas
**rebosan** y la despensa está a 0 ✓ → **el fallo es la entrega** ✓✓ (y ahí hay arreglo de raíz ✓); si **todos** están
vacíos ✓ → el problema es **producción/consumo** ✓ (y ahí se mira el equilibrio ✓). Para leerlos hay herramienta propia:
`tools/nbtdump.py` (el que usa la auditoría ✓) → **una lectura, no un cambio** ✓.

### I288 · PUNTO 3 DE LA LISTA (LA BARRA DEL CLIENTE Y EL CLIC EN LA PIEDRA): **VEREDICTO MEDIDO**

Punto (3) del objetivo: *«intentar cerrarlo con lo que se pueda medir desde aquí»* ✓ — y la respuesta es que **su mitad de
datos ya está medida por el arnés** ✓ y **su mitad de píxeles no se puede medir sin ventana** ✗. Con las piezas
identificadas ✓ (y con dos citas más comprobadas, que ya van seis en esta lista ✓):

- **La barra es la «barra de aldea»** ✓: vive en `PlayerAuxiliaryCapabilityInterface` (**L43-55**): *«¿Ha entrado ya en la
  aldea de ese objetivo? Ese es el descubrimiento: la barra de aldea…»*, y **no enseña dirección hasta que la piedra o un
  clérigo se la dan** ✓ (`PlayerAuxiliaryCapabilityImplementation` **L217**: *«la barra de aldea no enseñará dirección
  hasta que la piedra o un clérigo se la den»* ✓).
- **«La piedra» es la piedra de lore** ✓ (`LoreStoneBlock`, **L86**): *«…hasta que no se lee (o el clérigo habla), la
  barra…»* ✓.
- **Y EL INSTRUMENTO YA ESTÁ PUESTO** ✓✓: el arnés registra **cada 10 s** *«qué aldeas tiene **descubiertas**
  (`aldeasVisitadas`) y **reveladas** (`aldeasReveladas`), el nombre y el estado de cada una, **qué dibujaría la barra de
  aldea**, el rumbo a la siguiente…»* (`GuardHarness` **L98-104** ✓) — con el caso explícito *«(3) que la barra quede
  **OCULTA** mientras no haya revelado ni visitado nada»* ✓ y el medido *«`revelada(4)=true` con la barra en
  `Aldea  (… m)`»* (**L120** ✓).

**EL VEREDICTO** ✓: del punto 3, lo que se puede medir desde aquí (**el contenido de la barra**, sus dos estados —oculta y
con rumbo— y **el descubrimiento/revelado de cada aldea** ✓) **ya está instrumentado y medido** ✓; lo que **no** se puede
es **el dibujo en el cliente** ✗ (este banco no tiene ventana ✗, y por eso el punto está marcado desde el principio como
*«solo se pueden cerrar jugando»* ✓). **Y el clic en la piedra** ✓ tiene su efecto medible por el mismo camino (el
descubrimiento ✓); lo que falta es **el clic de un jugador de verdad** ✗ — que es, otra vez, prueba de partida ✓.

**Así que el punto 3 NO se cierra desde aquí, y se dice con el porqué** ✗: su mitad de datos está medida ✓, su mitad de
píxeles necesita ventana ✗. Lo que el jugador tiene que mirar es **una sola cosa**: con una aldea **descubierta**, que la
barra enseñe el nombre y el rumbo ✓ (y que con nada descubierto esté oculta ✓, que es lo que el arnés ya comprueba por el
lado de los datos ✓).

### I287 · LA PAUSA DEL ASEDIO, **PROVOCADA Y MEDIDA** EN EL ARNÉS: LA TRAZA SALE CON SU MOTIVO

Punto (2) del objetivo ✓. El montaje: en la **copia temporal** del arnés (que se borra antes de commitear ✓ y nunca se
sube ✓) se enciende su propio interruptor de asedio en vivo —`GuardHarness` **L134**: `MEDIR_ASEDIO_VIVO = false → true`—
que es el que **saca al jugador de pega de la aldea y lo devuelve** (**L2127/L2131** ✓), y se deja el centro en la aldea
del jugador (I286 ✓). Corrida **191**, sin banderas (el banco copia `run\saves\New World` a `run\world` ✓; `run\saves`
no se toca ✓).

**Y LA TRAZA SALE** ✓✓, una vez, palabra por palabra:

```
[Village] Asedio de la aldea 3 EN PAUSA: el jugador que la defiende NO esta conectado:
          el reloj se para y la aldea NO puede caer
```

**LO QUE ESO VERIFICA** ✓✓ (y era lo único que faltaba de este punto):
1. **El instrumento funciona** ✓: es exactamente el camino de `VillageManager` **L1438-1445** (la traza de **transición**,
   `if (!d.enPausa)` ✓) y sale **con su motivo** ✓ — en este caso el de **jugador no conectado** ✓, que es la rama
   `distanciaAlCentro == DISTANCIA_SIN_JUGADOR (-1.0)` (**L2165/L2175** ✓): el jugador de pega del arnés **no está en la
   lista de jugadores** del servidor ✓, así que cae por ahí ✓.
2. **Y la regla que protege la partida, confirmada en vivo** ✓✓: *«el reloj se para y la aldea **NO puede caer**»* ✓ —
   que es justo lo que I283/I284 dijeron que hacía ✓ y lo que le pasó al jugador en su día (se fue con los zombis dentro
   y al volver la aldea estaba en ruinas ✓, el porqué que el propio código cita ✓).

**LO QUE QUEDA DE ESTE PUNTO** ✓ (y es del jugador, no del código): la **otra variante** de la misma traza — la del
jugador **conectado pero lejos** (`distancia > RADIO_ASEDIO_CON_JUGADOR`, con su distancia en el mensaje ✓) — necesita un
jugador **de verdad** en la lista ✓ (el de pega no lo está ✗) → **su prueba viva**: con un asedio en curso, alejarse
**más de 128 bloques** y volver (I86/I89 ✓). El instrumento está **verificado**; lo que falta es verla con su número ✓.

### I286 · LA MEDIDA QUE FALTABA: EL BARRIDO, **SOBRE LA COPIA DE LA ALDEA DEL JUGADOR** (4 → 0 Y 4 → 0)

Cerrada la prueba de I285 ✓✓ — y esta vez **sobre su aldea de verdad**, en una copia ✓ (`run\saves` no se ha tocado ✓):

**EL FALLO DE MONTAJE QUE LO IMPEDÍA, Y SU ARREGLO** ✓: el arnés traía una **constante caducada** —`GuardHarness`
**L36**: `CENTRO = new BlockPos(470, 63, 646)`— y en su propio texto decía *«corre sobre **su aldea de verdad** (aldea 0,
centro 470/646, cota 63)»* (**L174**, **L193**, **L210** ✓). Pero **la aldea 0 del jugador es (566,566)**, cota 63 (medido
por la auditoría y por las camas que se contaron ahí ✓) ✗ → el jugador de pega estaba en **otra** aldea y **la suya no
latía** ✓. Arreglo de la **prueba** (no del mod ✓): en la **copia temporal** del arnés
(`src/main/java/com/chipoodle/devilrpg/debug/GuardHarness.java`, que se borra antes de commitear ✓ y **nunca se sube** ✓)
se cambia **esa línea** a `new BlockPos(566, 63, 566)` ✓ (1 sola aparición ✓).

**Y LA MEDIDA, CON SUS NÚMEROS** ✓✓ (corrida **190**, sin banderas → el banco copia `run\saves\New World` a
`run\world` ✓, así que se mide **su** aldea):

| | ANTES (su guardado, solo lectura) | DESPUÉS (la copia, tras la corrida) |
|---|---|---|
| mitades en total | **60** (50 rojas / 10 blancas) | **52** ✓ |
| capa 63 | 36 | 32 ✓ |
| capa 68 | **20** | **20** ✓ **intactas** |
| capa 74 | **4** ✗ | **0** ✓✓ |
| **EN LA CALLE** (capa 63, `x=531`) | **4** ✗ | **0** ✓✓ |
| **ENCIMA DEL TEJADO** (≥ 72) | **4** ✗ | **0** ✓✓ |
| blancas de dentro (casa 1) | 10 | **10** ✓ idénticas (celda por celda ✓) |

- **La traza nombra SU aldea** ✓✓: `[Village] Aldea en 566, 63, 566: 4 mitad(es) de cama QUITADAS por encima de los
  tejados (estaban a mas de 9 sobre el nivel del pueblo…)` ✓ — y en las vueltas siguientes del latido, más
  (`1`, `2`, `2`) ✗: **algo vuelve a poner camas arriba y el barrido las vuelve a quitar** ✓ → **el barrido gana** (el
  recuento final es **0** arriba ✓) pero queda anotado que **el que las repone sigue ahí** ✗ (siguiente hilo a tirar, ya
  sin prisa: quién las recoloca entre vueltas ✓).
- **Y las de dentro, exactamente las mismas diez celdas** ✓ (las dos blancas de la casa 1 y las de la taberna ✓) → **no
  se ha tocado ninguna buena** ✓✓, que era el riesgo de todo el arreglo ✓.

**Con esto, el punto (1) del objetivo está cumplido y medido en la aldea del jugador** ✓✓ — y sin haber tocado su
partida: siempre sobre la copia ✓.

### I285 · PRUEBA SOBRE LA COPIA DE LA ALDEA DEL JUGADOR: **NO MIDE** — SU ALDEA NO LATE SI NO HAY JUGADOR DENTRO

Primer intento de cerrar la medida que faltaba (el barrido sobre **su** aldea, no sobre la del arnés) ✓, y **sale
negativa** ✗ — con el porqué medido, que es lo que vale ✓:

**CÓMO SE HIZO** ✓ (y el hallazgo de cómo hacerlo, que es útil para siempre): la regla de oro del banco (`tanda-rapida.ps1`
**L15-18** y **L52-54**) es que **sin `-Conservar` el script borra SOLO la copia (`run\world`) y copia
`run\saves\New World` encima** ✓ — o sea que **el arnés ya mide sobre una copia de la partida del jugador** ✓ y
`run\saves` no se toca jamás ✓. Yo venía usando `-Conservar` ✗ (que **conserva** la copia anterior) y por eso medía otra
aldea ✓. Corrida **189**, sin banderas ✓.

**EL «ANTES» DE SU ALDEA** ✓ (contado en su guardado, **solo lectura**, `build/cuenta_camas_jugador.py`):
**60 mitades** (50 rojas / 10 blancas) — **36 en la capa 63**, **20 en la 68** y **4 en la 74**; de ellas, **4 EN LA CALLE**
(capa 63, la columna `x=531` de la puerta de la casa 1 ✓) y **4 ENCIMA DEL TEJADO** (≥ 72 ✓) — justo los dos casos que el
barrido tiene que quitar ✓.

**EL «DESPUÉS» (la copia, `run\world`)** ✗: **las mismas 60 mitades**, con **las 4 de la capa 74 y las 4 de la calle
todavía ahí** ✗✗.

**Y LA TRAZA LO EXPLICA** ✓✓: el barrido **sí corrió**, pero dice **`Aldea en 470, 63, 646`** ✗ — **la aldea del propio
arnés**, no la del jugador (566,566) ✓. O sea: **el latido de un pueblo solo corre con un jugador dentro** ✓ (es la misma
mecánica que la **pausa del asedio**, I283/I284 ✓: `jugadorEnLaAldea`, `RADIO_ASEDIO_CON_JUGADOR` ✓) → el jugador de pega
del arnés está en **su** aldea ✓ y **la del jugador no late** ✗ → **el barrido no llega a ejecutarse allí** ✓✓. No es un
fallo del barrido: es que **la prueba estaba mal montada** ✗.

**LO QUE TOCA PARA MEDIRLO DE VERDAD** ✓ (y es pequeño y temporal, nunca se sube): en la **copia temporal del arnés**
(`tools/arnes/GuardHarness.java`, que se copia a `src` y **se borra antes de commitear** ✓) poner al **jugador de pega
dentro de la aldea del jugador** (566,566) ✗ —donde hoy lo pone en la suya (470,646)— y repetir la corrida ✓ → entonces su
aldea late, el barrido corre **allí** y la medida será real: **las 4 de la capa 74 y las 4 de la calle → 0**, con las 20
de la capa 68 y las blancas de dentro intactas ✓.

### I284 · EL INSTRUMENTO DE LA PAUSA DEL ASEDIO **YA EXISTE**: EL PUNTO SE CIERRA SIN ESCRIBIR CÓDIGO

La penúltima suposición falsa de esta lista ✗→✓ (van cuatro: `esPortonDelMuro`, el nombre del fichero del goal,
`asegurarPortonesAbiertos` y ahora **«no hay traza en el mod»** ✗). Medido: **la traza está puesta** ✓, en
`VillageManager` **L1438-1445**:

```java
if (!jugadorEnLaAldea(level, d)) {
    // ... (el porqué: un asedio que se resuelve sin nadie delante es una derrota a ciegas, y es lo que le pasó al
    // jugador: se fue con los zombis dentro y al volver la aldea ya estaba en ruinas)
    if (!d.enPausa) {                                   // ← SOLO AL CAMBIAR DE ESTADO (transición, no spam)
        d.enPausa = true;
        double dist = distanciaAlCentro(level, d);
        DevilRpg.LOGGER.info("[Village] Asedio de la aldea {} EN PAUSA: {}: el reloj se para y la aldea NO puede caer", ...);
```

**Lo que eso significa** ✓✓:
- El **instrumento que I283 decía que faltaba, no falta** ✗: hay traza de **transición** (`d.enPausa` ✓ = no ensucia el
  registro ✓) y **con la distancia** ✓ — exactamente lo que se iba a escribir ✓. **No se toca nada** ✓.
- Y **que en la sesión del jugador no saliera esa línea** ✓ significa una cosa muy concreta: **la pausa no llegó a
  ocurrir** ✓ — no se alejó del radio (`RADIO_ASEDIO_CON_JUGADOR`, L2182-2186 ✓) mientras el asedio estaba en curso ✓. No
  es un fallo: es que **la prueba viva no se ha hecho todavía** ✓.
- **La prueba viva, por tanto, es del jugador** ✓ (y estaba ya en la lista desde I86/I89): con un asedio en curso,
  **alejarse más de 128 bloques y volver** → en el registro tienen que verse **EN PAUSA** y, al volver, el aviso de que
  sigue ✓ (y la aldea **no puede caer** sin él delante ✓, que es la regla que protege su partida ✓).

**Con esto la lista viva queda cerrada**: **(a)** 1 (portón: cerrado y medido, I282 ✓), 2 (asedio: medido en vivo ✓ y la
pausa con su traza ya puesta ✓), 3 (la barra del cliente y el clic en la piedra: **sigue siendo del jugador** ✓, con su
instrumento ya escrito ✓) y 4 (los faroles: cerrado por medida ✓); **(b)** A y B **cerrados** ✓; **(c)** lo aceptado a
propósito, sin tocar ✓.

### I283 · LA PAUSA DEL ASEDIO: LA LÓGICA ESTÁ MEDIDA; FALTA **EL INSTRUMENTO** (UNA TRAZA DE TRANSICIÓN)

Último punto abierto de la lista ✓, y la buena noticia es que **la pausa ya existe, está escrita y tiene su historia
medida** ✓ (`VillageManager` **L2164-2199**):

- **`DISTANCIA_SIN_JUGADOR = -1.0D`** (**L2165** ✓), con el comentario que lo explica: *«Si el jugador que defiende la
  aldea no está conectado: el asedio se pausa, pero el registro lo dice claro»* ✓.
- **`distanciaAlCentro`** (**L2167-2180** ✓): si el jugador **no está en la lista** devuelve `-1.0` ✓ — y trae su
  historia medida: **antes devolvía `Double.MAX_VALUE`** y salía en el registro del jugador como
  `9223372036854775807` ✗ (*«cuando lo que pasaba es que su partida acababa de cargar y todavía no estaba en la lista:
  el asedio se creó a las 04:06:09 y él entró a las 04:06:11»* ✓) → **ya arreglado** el 3-oct-2026 ✓.
- **`jugadorEnLaAldea`** (**L2182-2186** ✓): `distancia >= 0 && distancia <= RADIO_ASEDIO_CON_JUGADOR` ✓ → fuera de ese
  radio **el reloj no avanza** ✓; y **`hayJugadorEnLaAldea`** (**L2188-2199** ✓) es la versión para las hordas del mundo ✓.

**EL INSTRUMENTO QUE FALTA** ✓ (pequeño, como el de las camas): una **traza de transición** en el sitio donde el reloj del
asedio **decide avanzar o no** (el que llama a `jugadorEnLaAldea`): al pasar a **EN PAUSA**, `[ASEDIO] Aldea N: EN PAUSA
(el jugador está a X bloques; el reloj no avanza)` ✓; al **reanudar**, `[ASEDIO] Aldea N: REANUDA (jugador a X bloques)` ✓
— **solo al cambiar de estado**, para no ensuciar el registro ✓.
**Su medida es la prueba viva que ya estaba en la lista**: alejarse **más de 128 bloques** y volver (I86/I89) → las dos
líneas tienen que verse, con sus distancias ✓. **Y la pausa NO se toca** ✗: la lógica está bien (con su historia del
nacimiento en pausa por entrar un segundo tarde ✓); lo único que falta es **poder verla** ✓.

### I282 · ARREGLO DEL PORTÓN DEL MURO (APERTURA): EL GOAL YA SABE ABRIRLO (apertura)

Cerrado el punto 1 de la lista ✓, con las piezas localizadas por línea y la medida hecha en casa ✓:

- **Los dos filtros que tiraban el portón del muro** ✗: `VillagerGateGoal` **L313-315** (`puertaValidaMasCercana`:
  `if (!(... instanceof FenceGateBlock)) continue;`) y **`abrirPorton`**, que empieza con **el mismo** filtro y
  `return false;` ✓. Y la lista **no era el problema** ✓: `VillageGenerator.todosLosPortones` **ya añade** *«las ocho
  celdas de los cuatro portones dobles del muro»* vía `celdasDeLosPortonesDelMuro` ✓.
- **EL ARREGLO** (tres cambios ✓): el `import` de `DoubleGateBlock` que faltaba ✓; el **filtro de L313-315** admitiendo
  también el bloque doble ✓; y la **rama de apertura** en `abrirPorton`, que llama a
  **`DoubleGateBlock.abatir(level, porton, estado, true)`** (**L215** ✓, la puerta del propio mod: mueve las **tres celdas
  del ancho × los tres pisos** y pone `OPEN` + `HOJA_FUERA` ✓) **y lo apunta en `ABIERTOS`** ✓.
- **Y SE RETIRÓ UN CUARTO CAMBIO MÍO** ✗ (regla de la casa, y aquí salvó a un aldeano): había hecho que también
  **cerrara** el portón doble, y lo hacía **antes** del *«no se cierra un portón con alguien dentro»* (**I157** — el lazo
  que ya atrapó a una granjera, medido en su día ✓) → **retirado** ✓: solo queda la apertura (segura) y el cierre como
  estaba ✓.
- **MEDIDO EN EL ARNÉS** ✓✓ (corrida **188**): `[Porton] abatir` sube de **10 a 18** trazas y **las nuevas son
  `encontradas=9 cambiadas=9`** = **las nueve celdas del portón doble** ✓✓ → **el goal ya abre el portón del muro** ✓.
- **Y LA SORPRESA, que cierra el punto por otra vía** ✓✓: **`[Gate]` sigue saliendo 0, antes y después** ✗→✓ — porque
  quien abre los portones del muro es **el latido del pueblo** (*«los que cierra la aldea que el latido abre cuando un
  aldeano se acerca»*, comentario de `todosLosPortones` ✓), **no el goal** ✓. O sea: **el pueblo SÍ cruza el anillo**, y la
  traza del goal nunca salía **porque no era su trabajo** ✓. **El punto 1 de la lista se cierra por ahí** ✓, con el
  arreglo de propina (ahora el goal también sabe abrirlos ✓, que es lo que faltaba cuando el latido no llega a tiempo ✓).

### I281 · LOS **DOS** FILTROS QUE TIRAN EL PORTÓN DEL MURO (Y LA LISTA, QUE **SÍ** LO TRAE)

Las dos lecturas que faltaban (I280), hechas — y el caso queda **cerrado en el diagnóstico** ✓✓:

**1 · LA LISTA NO ES EL PROBLEMA** ✓ (buena noticia): `VillageGenerator.todosLosPortones` **ya incluye** los portones del
muro:

```java
// Y LAS OCHO CELDAS DE LOS CUATRO PORTONES DOBLES DEL MURO (6-oct-2026): son los que cierran la aldea
// que el latido abre cuando un aldeano se acerca. Ver `celdasDeLosPortonesDelMuro`.
portones.addAll(celdasDeLosPortonesDelMuro(center, nivel));
```

O sea: **no hay que añadir nada a la lista** ✗✓ (y su propio comentario dice que *«el latido los abre cuando un aldeano se
acerca»* ✓ — camino que existe, pero **no** es el del goal ✗).

**2 · Y LOS QUE LOS TIRAN SON DOS** ✗✗ (los dos, con nombre y línea):

- **`VillagerGateGoal` L313-315** (`puertaValidaMasCercana`): `if (!(level.getBlockState(p).getBlock()
  instanceof FenceGateBlock)) continue;` ✗ → el bloque doble **ni se considera** ✓.
- **`VillagerGateGoal` `abrirPorton`** (el ayudante, justo antes de `cerrar`):
  ```java
  private static boolean abrirPorton(ServerLevel level, BlockPos porton, BlockState estado) {
      if (!(estado.getBlock() instanceof FenceGateBlock)) {
          return false;                      // ← EL BLOQUE DOBLE SALE POR AQUÍ, SIN ABRIRSE  ✗✗
      }
      level.setBlock(porton, estado.setValue(FenceGateBlock.OPEN, true), Block.UPDATE_ALL);
      level.playSound(null, porton, SoundEvents.FENCE_GATE_OPEN, ...);
      ABIERTOS.computeIfAbsent(level, l -> new HashSet<>()).add(porton.asLong());
      return true;
  }
  ```
  ✗ → aunque la lista lo traiga y el filtro de arriba se arreglara, **aquí vuelve a salir sin abrirse** ✓✓ — es el
  segundo candado ✓. (Y `cerrarPorton`, su hermano, tendrá el mismo ✗ → hay que mirarlo **antes** de escribir ✓.)

**EL ARREGLO, ya cerrado y pequeño** ✓ (dos comprobaciones y dos llamadas):
1. En **L313-315**: aceptar también `DoubleGateBlock` como portón válido ✓.
2. En **`abrirPorton`**: rama para el bloque doble → **`DoubleGateBlock.abatir(level, porton, estado, true)`**
   (**L215**, I279 ✓) **y apuntarlo en `ABIERTOS`** ✓ (que es lo que hace que el pueblo lo cierre luego y no el jugador ✓).
3. En **`cerrarPorton`**: la rama simétrica con `abatir(..., false)` ✓ (leerlo primero ✗).
**MEDIDA** ✓: `[Gate]` **0 → >0** en el arnés (con `aldeano DENTRO · destino FUERA` ✓, L373-377) y `[Porton] abatir …
cambiadas>0` ✓.

### I280 · LA LÍNEA EXACTA QUE DEJA AL PUEBLO SIN ABRIR EL PORTÓN DEL MURO (`VillagerGateGoal` L313-314)

La lectura que faltaba (I279) está hecha, y el caso queda **señalado con el dedo** ✓✓:

```java
// VillagerGateGoal.java L307-323 · «La puerta de valla DE VERDAD (existe en el mundo) más cercana de la lista»
private BlockPos puertaValidaMasCercana(ServerLevel level) {
    for (BlockPos p : portones) {
        if (!(level.getBlockState(p).getBlock() instanceof FenceGateBlock)) {
            continue; // L313-314: «esa ya no es una puerta (o la lista está rancia): no cuenta»  ✗✗
        }
        ...
```

**AHÍ ESTÁ** ✓✓: el goal recorre su lista de portones y **descarta todo lo que no sea una compuerta de valla**
(`FenceGateBlock`) ✗ — y **los cuatro portones del muro son el bloque doble** (I276: `devilrpg:porton_doble`,
**cerrados** ✓). Así que, aunque estuvieran en la lista, **este filtro los tira** ✗ y el goal **nunca** los abre → el
aldeano con faena al otro lado no cruza → **`[Gate]` 0** ✓✓ (y el comentario de la propia línea lo dice sin saberlo: *«o
la lista está rancia»* ✓).

**Y LA LISTA**: el javadoc de `portonesDelAnexo` (**L325-331** ✓) dice qué es esa lista: *«los dos del **anexo** (el
corral y el gallinero)… y las **cuatro puertas de valla de cada parcela** de la granja»* ✗ — **el muro no se nombra** ✓ y
la lista vive en `VillageGenerator.todosLosPortones` (**I4** ✓, que también usan el despeje del hueco y el filtro del
plano, **I54** ✓). O sea que hay **dos** cosas que comprobar antes de escribir ✗ (y las dos son de una lectura ✓):
1. **¿`todosLosPortones` incluye los portones del muro?** (si los incluye como celdas de compuerta **viejas** ✗, el
   filtro de L313 los tira ✓; si **no** los incluye, hay que añadirlos ✓). En su aldea hay **cuatro** bloques dobles a
   `r=62` (I276 ✓) y la traza de I219 (*«PORTONES 9»*) sugiere que la lista **los cuenta** ✓.
2. **Qué hace `abrirPorton(...)`** (**L338** ✓) —el ayudante que el goal llama para abrir ✓—: si es solo para compuertas
   ✓, hay que darle la rama del bloque doble llamando a **`DoubleGateBlock.abatir(...)`** (**L215**, I279 ✓).

**EL ARREGLO, ya con las líneas exactas** ✓: (a) en **L313-315**, aceptar **también** el bloque doble como portón válido
✓; (b) en el ayudante que abre, llamar a `abatir(level, pos, estado, true)` para el bloque doble ✓ (y al cerrar,
`false` ✓); (c) y, si `todosLosPortones` no los trae, **añadirlos donde vive la lista** (I4 ✓, un solo sitio ✓). **Y su
medida, la buena**: `[Gate]` **0 → >0** en el arnés ✓, con las trazas `[Porton] abatir … cambiadas>0` ✓.

### I279 · LA LLAMADA EXACTA QUE TIENE QUE HACER EL GOAL: `DoubleGateBlock.abatir(...)`

Cierra la búsqueda de I277/I278 ✓. La puerta que hay que reutilizar es **pública, estática y hace todo el trabajo** ✓:

```java
// DoubleGateBlock.java L215
public static void abatir(Level level, BlockPos pos, BlockState estado, boolean abierto) {
```

- **Abre (o cierra) el portón entero** ✓: barre **las tres celdas del ancho × los tres pisos** alrededor de la celda que
  se le da, **por estado** (solo toca bloques de portón con el **mismo `FACING`** ✓), y pone `OPEN = abierto` y
  `HOJA_FUERA = true` en cada uno ✓ (L228-248 ✓). Da igual **cuál** de las nueve celdas se le pase ni en qué piso esté ✓
  — que es justo lo que hace falta desde un goal, que solo sabe la celda que le estorba ✓.
- Baja solo a la celda base con `LAYER` (**L220** ✓) y **traza** su propio resultado (`[Porton] abatir en …:
  encontradas=N cambiadas=N …`, **L253** ✓) → **dos trazas** para la medida: la suya ✓ y la de `[Gate]` del goal ✓.
- Y trae su historia medida, que conviene no repetir ✗: barría **de menos** (*«buscaba 2 celdas… cuando el portón del muro
  es de 3, así que solo movía las hojas de una mitad del hueco»*, **L207-210** ✓) y **abría a medias según dónde pulsaras**
  (**L224-227** ✓) — los dos arreglados en su día ✓.

**EL ARREGLO, en una frase** ✓: en el goal, donde hoy se reconoce **una compuerta de valla** cerrada que corta la ruta
(I277 ✓), **reconocer también el bloque doble** y llamar a **`abatir(level, pos, estado, true)`**; al salir del paso,
**`abatir(..., false)`** para cerrarlo (como se hace con la compuerta ✓). **Lo que falta por leer** para escribirlo sin
adivinar ✗ (y es lo único que queda): el trozo del goal **por encima de L352** —donde detecta la compuerta y decide
abrirla— para meter ahí la rama del bloque doble **con su ancla comprobada** ✓ (lección de los tres tropiezos de las
camas: nada de escribir sin ver el sitio ✓).

**LA MEDIDA** ✓ (la mejor de todo el objetivo, porque **se puede hacer en casa**): hoy `[Gate]` sale **0 veces** en las
corridas del arnés ✓; después del arreglo tiene que salir con `aldeano DENTRO · destino FUERA` (L373-377 ✓), y las trazas
`[Porton] abatir` tienen que aparecer con `cambiadas=9` (tres celdas × tres pisos ✓) — o las que sean, pero **> 0** ✓.

### I278 · LA API REAL DEL PORTÓN DOBLE (`DoubleGateBlock` L242) Y LA TERCERA CITA CADUCADA

Para el arreglo del portón (I277) hacía falta **cómo lo abre el propio mod**, y la respuesta está en su clase ✓ — con
**otra corrección de cita vieja** ✗ (van tres: `esPortonDelMuro` en I275, el nombre del fichero del goal en I275, y
ahora esta ✓ — todas citadas de notas antiguas, todas comprobadas con grep antes de usarlas ✓):

- **`VillageManager.asegurarPortonesAbiertos` NO EXISTE** ✗: el grep en **todo** `src` solo devuelve **la cita**, dentro
  del javadoc de `DoubleGateBlock` (**L50**) ✗. Otra vez el javadoc apuntando a algo que ya no está ✓ (y así se anota,
  para no volver a buscarlo).
- **LA API REAL ES LA DE `DoubleGateBlock` L242** ✓✓:
  ```java
  level.setBlock(p, s.setValue(OPEN, abierto).setValue(HOJA_FUERA, true), 3);
  ```
  o sea: **abrir/cerrar un portón doble es poner `OPEN` a lo que toque y `HOJA_FUERA = true`** en **cada** uno de sus
  bloques ✓ — con las propiedades que ya se conocen (`OPEN`, `SIDE` con `LEFT`/`RIGHT`, `LAYER` con los tres de alto, y
  `JUNTURA` para la celda del medio ✓, **L111-L121**) ✓. Y el propio comando de diagnóstico las lee igual
  (`PortonDiagnosticoCommand` L87-105: cuenta celdas, junturas y abiertas ✓) → **es la puerta buena para reutilizar** ✓
  (I277, punto 2 ✓).
- Y una nota de la propia clase que **conviene tener presente** (L45-57): las dos hojas **abaten fuera** al abrirse, y el
  **asedio tiene que abrir brecha en el muro** ✗ → o sea, el portón doble **no es un juguete decorativo**: si el goal lo
  abre, se abre **de verdad** para lo que mide el muro ✓ (y de ahí que su traza lleve el lado, L373-377 ✓).

**EL SIGUIENTE PASO, ya sin ambigüedad** ✓: leer las **20 líneas alrededor de L242** para quedarse con **el nombre y la
firma** de ese método (es el que hay que llamar desde el goal ✗ en vez de escribir uno nuevo ✓) y, con eso, escribir el
arreglo de I277 y **medirlo con `[Gate]`** en el arnés (0 → >0 ✓).

### I277 · EL PUNTO EXACTO DEL ARREGLO: EL GOAL ABRE **VALLAS** CERRADAS, Y EL PORTÓN DEL MURO ES UN **BLOQUE DOBLE**

Leído el trozo donde el goal interviene de verdad (`entity/goal/VillagerGateGoal.java` **L359-397**), y explica **todo**
el caso ✓:

- **Por qué abre**: *«la ruta que traía el aldeano se calculó con ella CERRADA —el juego no le deja planificar a través
  de **una puerta de valla** cerrada—, así que acaba en su propia casilla: el aldeano se queda pegado a la valla, la
  compuerta se cierra a los 5 s sin que nadie la cruce y vuelta a empezar»* (**L385-388** ✓). Y trae su caso medido:
  *«Isidoro (parcela 2) se quedaba toda la noche en `1394,119,1452`, la celda de dentro de su compuerta, con la cama
  reclamada al otro lado y las cuatro compuertas cerradas»* (**L389-390** ✓).
- **Qué hace después**: **le borra el destino** para que el cerebro lo vuelva a pedir y la ruta nueva **sí** cruce
  (**L388-391** ✓) — pero **no se le pisa el camino a otro goal** (L392-397: si hay otro caminante corriendo, se le deja
  en paz, porque ahí nació el «baile» que el jugador reportó ✓).
- **Y TODO ESE BLOQUE HABLA DE VALLAS** ✗: «una puerta de valla cerrada», «la compuerta se cierra a los 5 s». El
  **bloque doble** (`devilrpg:porton_doble`, que es el portón del muro ✓, **cerrado** los cuatro, I276 ✓) **no aparece
  en ningún sitio del goal** ✗ (grep de I275 ✓).

**EL ARREGLO, con su punto exacto y sus dos trampas ya vistas** ✓ (para escribirlo sin repetir los tres tropiezos de las
camas):
1. **Detección**: donde el goal decide que tiene delante una compuerta cerrada que le corta la ruta, **aceptar también
   el bloque doble** ✓ (el portón del muro), que es lo que hoy no ve ✗.
2. **Apertura**: abrir **sus bloques todos** —dos hojas × tres de alto, **sin la juntura** ✓— reutilizando su propiedad
   `OPEN` ✓ (y **cerrarlos detrás** como hace con las compuertas ✓); el pueblo ya los abre por otro camino
   (`VillageManager.asegurarPortonesAbiertos`, citado en `DoubleGateBlock` **L50** ✓) → **leer primero cómo lo hace él**
   y reutilizar esa puerta, no inventar otra ✗.
3. **Y lo de después, igual que con las vallas** ✓: borrarle el destino para que repita la ruta… **respetando la regla de
   L392-397** (si hay otro caminante corriendo, no se le toca ✓) → que es justo lo que evita el «baile» ✓.

**SU MEDIDA, que es la buena** ✓✓: **`[Gate]` sale 0 veces hoy** en las corridas del arnés (medido ✓) y después del
arreglo **tiene que salir** cuando un aldeano cruce el portón del muro, con la etiqueta del **lado** que ya está puesta en
la traza (L373-377: *«aldeano DENTRO y destino FUERA»* ✓ = la prueba de que el pueblo cruza el anillo ✓).

### I276 · LOS CUATRO PORTONES DEL MURO ESTÁN **CERRADOS** (`open=false`) — Y EL GOAL NO SABE ABRIRLOS

La comprobación que faltaba antes de tocar el goal ✓, medida con `build/portones_abiertos.py` sobre el guardado del
jugador (**solo lectura**), en el anillo de la aldea:

```
(504, 63..65, 565)  devilrpg:porton_doble   r=62.0   open=false   }  los CUATRO portones
(504, 63..65, 566)  devilrpg:porton_doble   r=62.0   open=false   }  del muro (I219),
(504, 63..65, 567)  devilrpg:porton_doble   r=62.0   open=false   }  en los cuatro puntos
(565, 63..65, 504)  devilrpg:porton_doble   r=62.0   open=false   }  cardinales, a r=62
(565, 63..65, 628)  devilrpg:porton_doble   r=62.0   open=false   }
(537, 63, 604)  oak_fence_gate   r=47.8   open=true    }  y las compuertas de valla, que el goal
(542, 63, 599)  oak_fence_gate   r=40.8   open=true    }  SÍ sabe abrir, están POR DENTRO del
(542, 63, 609)  oak_fence_gate   r=49.2   open=true    }  muro (r=40-49) y ABIERTAS
(547, 63, 604)  oak_fence_gate   r=42.5   open=true    }
```

**LA CAUSA, ENTERA Y MEDIDA** ✓✓:
1. Los **cuatro portones del muro** son **bloques dobles** (`devilrpg:porton_doble`, I224 ✓) — **a `r=62`**, que es el
   anillo ✓ (coincide con I219, *«PORTONES 9»*) — y están **CERRADOS** ✗ (`open=false`, los doce bloques: dos hojas por
   tres de alto, menos la juntura ✓).
2. El **goal que abre portones a los aldeanos** (`entity/goal/VillagerGateGoal.java`) **no menciona el bloque doble** ✗
   (grep en I275 ✓): lo que abre son **compuertas de valla** ✓, que es exactamente lo que hay **por dentro** (r=40-49 ✓)
   y **abierto** ✓.
3. Así que **nadie abre los del muro** ✗ → el aldeano con faena al otro lado **no cruza** ✓ → y **`[Gate]` sale 0** en
   una sesión entera ✓✓, mientras el goal corre 40, 18, 14… veces por las otras compuertas ✓.

**EL ARREGLO, ya sin ninguna duda de dónde está** ✓: **enseñar al goal a abrir el bloque doble**, reutilizando su propia
API —tiene `OPEN`, `SIDE`, `LAYER` y `JUNTURA` ✓, y el propio pueblo ya los abre por otro camino
(`VillageManager.asegurarPortonesAbiertos`, citado en `DoubleGateBlock` **L50** ✓)—, y **cerrarlos detrás** como hace con
las compuertas ✓. **Y su medida es la buena de este caso**: la traza **`[Gate]` tiene que salir** cuando un aldeano cruce
— y eso **sí se puede ver en el arnés** ✓✓ (el arnés tiene aldeanos con faenas y portones: hoy `[Gate]` sale **0** veces
en sus corridas ✓, así que el antes está medido ✓).

### I275 · LA CAUSA DEL `[Gate] = 0`: EL GOAL ABRE **COMPUERTAS DE VALLA**, Y EL PORTÓN DEL MURO ES EL **BLOQUE DOBLE**

La lectura que pedía I274, hecha ✓ — y con **dos correcciones a mi propio acta** ✗:

1. **`esPortonDelMuro` NO EXISTE** ✗: el grep de ese nombre en **todo** `src` **no devuelve nada** ✗ — la cita venía de
   notas viejas y el método se llama de otra forma (o se fue). **Se corrige aquí** para que nadie lo busque en balde ✗.
2. **El goal de los portones es `entity/goal/VillagerGateGoal.java`** (con «Villager»), no `world/VillageGateGoal` ✗ — ya
   corregido también ✓.

**Y LO QUE IMPORTA** ✓✓: el grep de **`DoubleGateBlock`** en todo `src` da sus usos **solo en su propia clase**
(`DoubleGateBlock.java` L232, L288, L300, L344: sus comprobaciones, sus vecinos y su entidad) y en el comando de
diagnóstico (`PortonDiagnosticoCommand` L68-81) ✗ — **en `VillagerGateGoal` no aparece ni una vez** ✗✗. O sea:

- El **portón del muro es el bloque doble** (`devilrpg:porton_doble`, con su `PortonDobleBlockEntity`/`Renderer`, I224 ✓),
  y así lo confirma la medida de I274: en el anillo de su aldea **no hay más que UNA compuerta de valla**, y está a
  `r=59` (**por dentro** del anillo del muro, que va por 62 ✓) → o sea **no es un portón del muro** ✗.
- Y **el goal que abre portones trabaja con compuertas de valla** ✗ (no conoce el bloque doble ✓): por eso **`[Gate]` sale
  0 veces** en una sesión entera ✓✓ y, a la vez, el goal **corre muchísimo** (40, 18, 14, 10… veces en su registro ✓)
  abriendo **las compuertas de las parcelas y del anexo** ✓.

**LA CAUSA, entonces, queda así** ✓: **los aldeanos no cruzan el portón del muro porque el goal no sabe abrirlo** ✗ — no
por el desnivel del muro (I273, tumbado en I274 ✗) ni por falta de faenas al otro lado. **Y EL ARREGLO ROBUSTO** es
**enseñarle a abrir el bloque doble** (que ya tiene su API de apertura/cierre, la del portón doble de I224 ✓), **no**
cambiar los portones del muro ✗ ni tocar la geometría ✓. Su **medida** será la de siempre en este caso: la traza `[Gate]`
**tiene que salir** cuando un aldeano con faena al otro lado llegue al portón (y eso se ve en su partida, como el resto) ✓
— y **antes de escribir nada**, se comprueba **cómo abre el portón doble** el propio mod cuando lo pulsa el jugador
(`DoubleGateBlock`/`PortonDobleBlockEntity`, I231-I234 ✓) para **reutilizar esa puerta** y no inventar otra ✗.

### I274 · LOS PORTONES DEL MURO: UNA SOLA COMPUERTA DE VALLA (Y A LA COTA) → LA SOSPECHA PASA AL **PORTÓN DOBLE**

Medida hecha (la que pedía I273), con `build/muro_portones_altura.py` sobre el guardado del jugador (**solo lectura**):
barrido del anillo `r=50..72` buscando **compuertas de valla** (`*_fence_gate`) y **puertas**, de `cota-5` a `cota+5`:

```
aldea 0 del jugador: centro (566,566) cota 63
  ( 625, 63, 566)  oak_fence_gate   r=59.0   dy = +0
total: 1
```

**LO QUE DICE** ✓ (y **tumba** la sospecha de I273 ✗):
1. **La compuerta está EXACTAMENTE a la cota** (`dy = +0` ✓) → **no es el desnivel** ✗: esa teoría no se sostiene para
   el portón que hay.
2. **Y SOLO HAY UNA COMPUERTA DE VALLA EN TODO EL ANILLO** ✗ — cuando el mod habla de **cuatro portones** en el muro
   (**I219**: `PORTONES 9 | AGUJEROS 0`) ✗✓. **La explicación es I224**: el **portón doble es un bloque propio**
   (`DoubleGateBlock` + `PortonDobleBlockEntity`/`Renderer` ✓), **no** una compuerta de valla ✓ → **los otros tres** (o
   los que se convirtieran) **no los ve este barrido** ✗.

**LA SOSPECHA NUEVA, con esto delante** ✓✓ (y es la que hay que medir en el código, que es un rato de lectura):
si el portón del muro es **el bloque doble** y el goal que los abre (`VillageGateGoal`, y su `esPortonDelMuro`
**L514/L523**) trabaja con **compuertas de valla** ✗, entonces **el aldeano nunca "abre" el del muro** ✓ → **`[Gate]`
sale 0** ✓✓ y el goal, mientras tanto, **sí corre** (por las compuertas de las parcelas y del anexo ✓, que es lo que
sale 40, 18, 14… veces en su registro ✓). **Encaja con los tres datos medidos** ✓ (el goal corre, `[Gate]` no sale, y el
muro tiene pocas compuertas de valla).
**Siguiente paso, sin tocar código**: leer `VillageGateGoal` (el `esPortonDelMuro` de L514/L523 y el sitio donde se abre
un portón) y ver **si contempla el bloque doble** ✗ o solo las compuertas de valla ✓ → y con eso, o se le añade (con su
medida ✓) o se concluye que el portón del muro **no lo usa nadie** y el punto se cierra por eso ✓.

### I273 · EL CRUCE POR EL PORTÓN DEL MURO: EL GOAL **SÍ** CORRE, PERO ESE CASO **NO DISPARA** (Y EL MURO NO ESTÁ A LA COTA)

Medido en el registro de la **partida del jugador** (`run/logs/latest.log`, la sesión del asedio y Valleverde) ✓ — y
las dos piezas juntas apuntan a la causa:

1. **El `VillageGateGoal` CORRE Y MUCHO** ✓✓: aparece en las líneas `PARAR` del pueblo **40, 18, 14, 10, 9…** veces
   (*«corriendo=[VillagerGateGoal VillagerRepairGoal…]»*), o sea que el aldeano **sí** va a portones y **sí** se le para
   el camino ahí (la pelea del baile de I205-I209 ✓). **No es que el goal no exista ni que no se use** ✗.
2. **PERO `[Gate]` SALE 0 VECES** ✗: la traza que escribe el goal **cuando abre un portón del MURO** (con el lado,
   `aldeano DENTRO · destino FUERA`, `VillagerGateGoal` L373-382) **no sale ni una vez** ✓ → lo que el goal abre (si
   abre algo) son **las compuertas de las parcelas y del corral anexo** ✓, no el del muro.
3. **Y EN LA MISMA SESIÓN SALE 20 VECES**: `[Village] Aldea en …: el muro NO esta a la cota N (solo N de N celdas del
   anillo)` ✗ → **el muro de su aldea está desnivelado** (es lo que la reparación persigue, y en esa sesión todavía
   salía 20 veces ✓).

**LA SOSPECHA, ahora con fundamento** ✓ (y es lo que hay que medir **antes** de tocar): si el muro está **fuera de la
cota**, el **portón del muro** puede estar en una celda distinta de la que la lista `todosLosPortones` (I4) tiene
apuntada ✗ → y `VillageGateGoal.esPortonDelMuro` (**L514/L523**) **no lo reconocería** ✗ → el aldeano con una faena al
otro lado **no abre el del muro** (abre los otros ✓) y **`[Gate]` no sale** ✓✓ — que es exactamente el dato medido ✓.
**Medida a hacer**: comparar la celda del portón del muro **en la lista** con la que hay **en el mundo** de su aldea
(celdas y cota), en el guardado ✓ — un volcado como los que ya se hacen ✓, y **sin tocar código** ✗.

### I272 · LA REGLA B (CAMAS CON EL CIELO ABIERTO): NEUTRA EN EL ARNÉS, Y ES LA QUE ARREGLA EL CASO DEL JUGADOR

Segunda mitad del reporte A ✓: las camas de la **casa 1 (oeste)**, que están **en el plano de la pared** (cuatro mitades
rojas en `(531,63,560/561)` y `(531,63,565/566)`, la misma columna que la puerta ✗; **dentro** hay dos blancas ✓,
**I256/I264**). La regla que las cubre es la que ya se había medido contra los cuatro casos y que **solo falló por el
ámbito** (I265 miraba a la barraca ✗):

> **REGLA B: una cama con el CIELO ABIERTO encima está en la calle** — las de dentro tienen techo.

Comprobada contra los cuatro casos medidos: las rojas de la calle (casa 1) ven el cielo ✓ → fuera; las **blancas de
dentro** (535/536,561) tienen techo ✓ → se quedan; las del tejado ven el cielo ✓ → fuera (y esas ya las quita la regla
A, I271 ✓); las de dentro de la taberna tienen techo ✓ → se quedan. Se aplica **sobre todo el recinto** (no a un
edificio ✗), de `nivel - 2` a `nivel + 8` —a la altura de la casa— y **solo camas** ✓
(`VillageGenerator.quitarCamasPorEncimaDeLosTejados`, con el mismo `// lint:ok I9` y en el latido ✓).

**MEDIDO EN EL ARNÉS** ✓ (corrida **187**, `-Conservar`): **la traza NO sale** y **la cuenta queda igual** — `66: 15`,
`71: 20`, total **35** ✓ → es decir: **no quitó ninguna cama y no rompió ninguna** ✓✓. Eso es lo que se puede medir ahí,
porque **la casa 1 del arnés no tiene camas** (su solar se miró en I262 y estaba vacío ✗): el arnés prueba que la regla
**no da falsos positivos** ✓, y **el caso que arregla es el del jugador**, cuyo «antes» **sí está medido** (4 mitades
fuera ✗ y 2 blancas dentro ✓) → **en cuanto cargue su mundo, el latido las quita** ✓ (igual que la regla A ✓).

**Decisión escrita** ✓: la regla B **se queda** (no se retira) porque **no hay medida que diga que empeora** ✓ (la del
arnés es neutra ✓) y porque **es la respuesta al caso medido del jugador** ✓; si en su partida quitara una cama buena,
se retira y se dice ✓ (la comprobación es el `CAMAS RESUMEN` del arnés y el recuento por capas ✓).

### I271 · EL BARRIDO POR ALTURA: **FUNCIONA Y ESTÁ MEDIDO** (4 → 0, sin tocar las de dentro)

Después de tres intentos retirados (I265/I266/I268) y de las dos correcciones que los explicaron (I269: miraba a la
barraca, que está en **+(-45,+22)**, y las camas están en **+(+28,+17)**; I270: el edificio es **la taberna**, y su tabla
es la de **L9875-9882**), el cuarto intento cambia la regla por la que **no depende de ningún edificio** ✓:

- **LA REGLA** (medida en dos aldeas): las camas de más acaban **encima de un tejado** a **+11** del nivel del pueblo
  (capa 77 con el pueblo en 66, en el arnés; capa 74 con el pueblo en 63, en la del jugador) y **todas las buenas
  están a +5 o menos** → así que se barre **todo el recinto** por encima de **`nivel + 9`**, sin nombrar ningún edificio
  ✗✓. **Solo camas** (rojas y blancas), nunca arcas ni cofres ✓.
- **DÓNDE**: `VillageGenerator.quitarCamasPorEncimaDeLosTejados`, llamado desde el **latido** (junto a la vigilancia del
  compostero, `VillageManager` L2981) con la excepción `// lint:ok I9` ✓ — **retrofit idempotente, sin subir
  `CURRENT_LAYOUT`** (que movía el pueblo y no mejoraba la media: I266 ✓).

**MEDIDO** ✓✓ (corrida **186**, `-Conservar`, mundo del arnés):
- **LA TRAZA SALE** ✓: `[Village] Aldea en 470, 66, 646: 2 mitad(es) de cama QUITADAS por encima de los tejados (estaban a
  mas de 9 sobre el nivel del pueblo …)` ✓ (dos veces, una por vuelta del latido: las **4** mitades ✗).
- **LAS DE FUERA, A CERO** ✓: el recuento por capas pasa de `66: 15 · 71: 20 · 77: 4` a **`66: 15 · 71: 20`** — la
  capa 77 **desaparece** ✓✓.
- **Y LAS DE DENTRO, INTACTAS** ✓✓: las **20 mitades** de la capa 71 (las diez camas de la taberna) siguen ahí ✗→✓, y
  el total baja de 56 a **35** justo en las cuatro de más ✓.

**Y LO QUE ESTO ARREGLA EN LA PARTIDA DEL JUGADOR** ✓: su taberna tiene **las mismas cuatro mitades en la capa 74**
(pueblo 63 = +11 ✓, I253), así que **en cuanto cargue su mundo, el latido las quita** ✓ — sin tocar nada más y sin mover
el pueblo ✓ (el retrofit no sube la versión ✓). **Queda por hacer, del mismo reporte, el caso de la CASA 1**: sus cuatro
mitades rojas están **en el plano de la pared** (capa 63, la misma `x=531` que la puerta ✗), que es **otra regla**
(camas en la pared, no por altura) y se atacará igual: medida ✓, solo camas ✓ y sin tocar las de dentro ✓.

### I270 · EL EDIFICIO DE LAS CAMAS ES **LA TABERNA (LA POSADA)** — Y SU TABLA ES LA QUE DESCARTÉ MAL EN I259

Cerrado el paso 1 de I269 ✓, y con una **segunda corrección mía** ✗:

- `VillagePantry.OFFSET` (**`VillagePantry.java` L34-35**) **no es un sitio propio**: vale
  `TABERNA_DESPENSA` —o sea, es un desplazamiento **relativo a la esquina de la taberna** ✓— y la despensa vive **en la
  cocina de la taberna** (I15 ✓). Con eso, el único candidato que cae en la ventana **+(+28..+41, +15..+27)** es **la
  taberna** ✓ (`baseDeLaTaberna(center)` + su huella).
- **Y LA TABLA DE CAMAS DE ESA CASA ES LA DE `VillageGenerator` L9875-9882** — la que en **I259** descarté diciendo
  *«es de la casa GRANDE, no de la casa 1»* ✗✗: **la casa grande Y la posada son la misma** (la taberna se levanta con
  `casaGrandeAleatoria`, **L328** ✓). O sea: **descarté la tabla correcta** ✗ (por el nombre, no por la medida).

**LO QUE ENCAJA AHORA, con las dos correcciones (I269 y I270)** ✓:
- La tabla de L9875-9882 pone **diez camas** (dos por cuarto) en `y1`. Medido: **20 mitades** (diez camas ✓) en la capa
  71 de la aldea del arnés — **las buenas, dentro** ✓ — y **4 mitades** (dos camas ✗) en la capa **77** = **+11** sobre
  el nivel, **encima del tejado** ✓. Las de dentro están **exactamente** donde dice la tabla ✓; las de arriba son
  **dos de más**, del mismo sitio y a la misma altura relativa que en la aldea del jugador (**capa 74 con el pueblo en
  63** ✓✓).
- Y la casa 1 (oeste) es **otro** caso: sus cuatro mitades rojas están **en el plano de la pared** (la misma `x=531`
  que su puerta, **I256/I264**) con las buenas dentro (dos blancas ✓) ✗ → **dos reglas**: (a) **camas por encima del
  tejado** de la taberna y (b) **camas en el plano de una pared** en las casas ✓. Las dos, **solo camas** ✓, **banda
  relativa a cada edificio** ✓ y en **retrofit idempotente** (sin subir `CURRENT_LAYOUT` ✓, que movía el pueblo, I266).

**LO QUE TOCA EN LA RONDA SIGUIENTE** ✓: escribir el barrido **apuntado a los dos edificios** —la **taberna**
(`baseDeLaTaberna` + huella, banda de tejado) y las **cuatro casas** (`trazado(center, 0..3)`, camas en el plano de la
pared)— con la excepción `// lint:ok I9` ✓, compilar, y **medir**: **4 → 0** en la taberna (capa 77) y **4 → 0** en la
casa 1 (capa 63), **sin tocar** las de dentro (20 de la taberna y 2 blancas de la casa 1) ✓.

### I269 · LAS DOS MEDIDAS QUE FALTABAN: LA BARRACA **NO** ESTÁ DONDE YO MIRABA (Y EL LATIDO **SÍ** CORRE)

Las dos cosas que I268 dejó pendientes, medidas. **Y las dos cambian el caso** ✓:

**1 · DÓNDE ESTÁ LA BARRACA** ✗→✓: `baseDeBarraca(center)` es `trazado(center, 6)` (**L1195**) y la tabla
(`TRAZADO`, **L120-129**) dice, fila por fila: casa 1 `(-36,-7)`, casa 2 `(28,-16)`, casa 3 `(-9,36)`, casa 4
`(12,-32)`, iglesia `(-21,-45)`, herreros `(3,-47)`, **barraca `(-45,22)`**, pesquera `(20,44)`.
O sea: **la barraca está en el centro + (-45, +22)** ✗ — mientras que **las camas sueltas están en el centro +
(+28, +17)** ✓✗ (**el MISMO desplazamiento en la aldea del jugador y en la del arnés**, medido en I253/I267).
**CONSECUENCIA**: mi barrido **sí corría, pero miraba a otro sitio** ✗✓ — y, más importante, **la corrección de
fondo**: *«las camas son de la barraca»* (**I253**, **I267**) **estaba mal** ✗✗. El edificio de las camas está en
**(+28..+41, +15..+27)** y **no sale en esa tabla** ✓ → es uno de los sitios que tienen **constante propia**
(`VillageStorage.OFFSET` el almacén, `ANEXO_DX` el corral anexo, `PESQUERA` la pesquera, la arboleda…) ✓ — **y hay que
identificarlo antes de tocar nada** ✗ (grep de esas constantes, que es un minuto).

**2 · SI EL BLOQUE DEL LATIDO CORRE** ✓: se leyeron las 26 líneas alrededor de `VillageManager` **L2981** y la
vigilancia del compostero está dentro de `if (level.getGameTime() % VILLAGE_POLL_TICKS == 0L) {` ✓ → **corre cada
`VILLAGE_POLL_TICKS`** ✓ (y mi llamada quedaba **dentro** de ese `if` ✓, así que **sí se ejecutaba** ✓). Queda
**descartado** el segundo sospechoso de I268 ✗ → **la traza ausente era solo el sitio equivocado** ✓, no el latido ✓.

**LO QUE TOCA AHORA, en este orden** ✓ (y sin escribir código hasta el final):
1. **Identificar el edificio de (+33, +21)**: grep de `VillageStorage.OFFSET`, `ANEXO_DX`, `PESQUERA` y compañía, y el
   que caiga ahí **es** el edificio (en las dos aldeas, mismo sitio ✓).
2. Con eso, **el barrido se apunta a su huella** (no a la barraca ✗) y **se mide**: las 4 mitades de la capa 77 (arnés)
   y las 4 de la 74 (jugador) → **0** ✓, sin tocar las de dentro ✓.
3. Y **sigue en pie** lo aprendido en los tres intentos retirados: **solo camas** ✓, **banda relativa al edificio** ✓,
   **retrofit idempotente en el latido** con la excepción `// lint:ok I9` ✓ y **sin subir `CURRENT_LAYOUT`** ✓ (que
   movía el pueblo y no mejoraba la media, I266 ✓).

### I268 · TERCER INTENTO DEL BARRIDO (RETROFIT IDEMPOTENTE): **MEDIDO Y RETIRADO TAMBIÉN**

Se encontró **el mecanismo que el propio proyecto tiene para esto** ✓: el guardián **I9** se puede exceptuar **a mano en
la propia línea** con `// lint:ok I9 porque …`, y está pensado **exactamente** para este caso —`tools/lint_aldea.py`
**L213-216**: *«Se usa cuando NO es una construcción nueva que haya que rehacer, sino un **RETROFIT en el sitio** que
arregla lo ya construido con una **pasada idempotente** (así el mundo guardado se corrige **sin subir la versión del
trazado**)»* ✓✓. Así que se escribió el barrido **con esa excepción** (banda `+8 .. +20` medida en dos aldeas, **solo
camas**, en el latido junto al compostero): **compilaba y el lint quedaba verde** ✓.

**Y LA MEDIDA LO RETIRA OTRA VEZ** ✗, con sus números (corrida **185**, `-Conservar`):
- la traza (*«… mitad(es) de cama QUITADAS de encima de la barraca …»*) **no sale ni una vez** ✗;
- y las **4 mitades de la capa 77 siguen ahí** ✗ (el recuento total, 38, con las 4 en la 77 — el pueblo cambia solo,
  que su latido repone cosas).

**LO QUE ESO DESCARTÓ, que es lo que vale** ✓: **no era la banda** (77 está dentro de +8..+20 con el pueblo en 66 ✓) ni
el lint ni la excepción ✗. Quedan **dos** sospechosos, y son los que hay que medir **antes** del cuarto intento:
1. **Dónde cae `baseDeBarraca(center)`** (`trazado(center, 6)`, **L1195**): si la barraca del arnés **no está** en
   (centro + 33, +21), mi caja (`±(BARRACA_RADIO+1)` = ±5) **no la cubre** ✗ y el barrido mira a otro sitio. Medirlo es
   imprimir esa celda.
2. **Si el sitio donde puse la llamada corre de verdad**: se colgó **antes** del `for (… asentarLosComposterosALaCota
   …)` del latido (**VillageManager L2981**), y si ese bloque está **dentro de un `if`** que casi nunca se cumple ✗, la
   llamada **no se ejecuta** ✓ — eso explicaría la traza ausente **mejor** que nada.
Conclusión: **el barrido se retira** (tercer intento, tres retiradas ✓) y **antes del cuarto** hay que medir **esas dos
cosas** (una es imprimir una celda; la otra es leer 20 líneas alrededor de L2981). **Nada de escribir el cuarto a
ciegas** ✗.

### I267 · DE QUIÉN SON LAS CAMAS SUELTAS (+11 EN **LAS DOS** ALDEAS) Y POR QUÉ EL BARRIDO NO DISPARABA

Responde a la pregunta que dejó I266, y la respuesta **confirma el patrón en dos aldeas distintas** ✓:

Medido con `build/de_quien_son.py` (mundo del arnés, centro (470,646), cota 66, **solo lectura**), las camas por capa:

```
capa 66: 12 mitades   dx [-32 .. 55]  dz [-28 .. 39]      (repartidas por el pueblo)
capa 71: 20 mitades   dx [25 .. 41]   dz [15 .. 27]       <- el dormitorio de la barraca
capa 77:  4 mitades   dx [28, 29]     dz [17, 18]         <- LAS SUELTAS, una a una:
     (498,663) (+28,+17)   (498,664) (+28,+18)   (499,663) (+29,+17)   (499,664) (+29,+18)
     y TODAS con `deepslate_tiles` DEBAJO (el tejado de la barraca)
```

- **Son de la barraca** ✓: están al lado del grupo del dormitorio (capa 71) y **encima de su tejado** (apoyadas en
  `deepslate_tiles`).
- **Y están a `nivel + 11`** ✓ (capa 77 con el pueblo en 66) → **el mismo +11 que las del jugador** (capa 74 con el
  pueblo en 63, I253) ✓✓ — el patrón es **idéntico en las dos aldeas**, que es lo más valioso de esta medida: **no es
  cosa de su guardado**, es del trazado viejo de dos pisos ✓.
- Las **buenas** están a **+5** (capa 71 con 66 ✓; capa 68 con 63 ✓ en su aldea) ✓ → la banda que las separa es
  **+8 .. +20** ✓.

**POR QUÉ EL BARRIDO DE I265 NO DISPARABA** ✗ (y esto es lo que hay que cambiar): su regla era **«cielo abierto
encima»**, y estas camas tienen **el tejado de la barraca por encima** ✗ → la regla, que era buena para el caso de la
calle (I264) **no sirve** aquí ✗. La que sirve es **relativa al edificio**: dentro de la huella de la barraca, la banda
**+8 .. +20** ✓ (medida en las dos aldeas ✓).

**Y LOS DOS INTENTOS DE ESCRIBIRLO SE RETIRARON** ✗ (se deja dicho para no repetir el camino):
1. **En `VillageGenerator` + `CURRENT_LAYOUT` 81→82** (I265): la traza **no salió** (la regla del cielo ✗) y el salto de
   versión **movió el pueblo** (56 → 36 mitades, I266) → **retirado** ✓.
2. **En el latido de `VillageManager`** (junto al compostero): el método quedó **dentro de otro método** ✗ (ancla de
   inserción mal elegida) → **error de compilación** → **retirado** ✓ (compila y lint verde después ✓).
**Lo que toca en el siguiente intento**: el barrido **como método propio de `VillageManager`** (no de
`VillageGenerator`, que dispara el guardián I9 y pide subir `CURRENT_LAYOUT`, que la medida prohíbe ✗), insertado **con
el ancla comprobada** (al final de un método, no en medio), con la **banda +8..+20** ✓ y **solo camas** ✓.

### I266 · EL BARRIDO DE CAMAS **SE RETIRA**: LA MEDIDA DIJO QUE NO HACÍA NADA (Y EL SALTO DE VERSIÓN SÍ MOVIÓ EL PUEBLO)

Se escribió el barrido de I265 (código, compilado, con el `CURRENT_LAYOUT` subido 81→82 como pide el guardián I9) y **se
midió antes/después** con el mundo del arnés. **La medida lo retira** ✗, y se dice con los números:

**ANTES** (`build/cuenta_camas_aldea.py world`, aldea del arnés en (470,646), radio 70): **56 mitades de cama** —
**32** en la capa 66, **20** en la 71 y **4 en la 77** ✗ (las cuatro de arriba: el mismo patrón «encima» que el del
jugador, así que la escena servía ✓).

**DESPUÉS** (corrida **184**, `-Conservar` → 36 mitades): **12** en la 66, 20 en la 71 y **4 en la 77** ✗.

**LO QUE DICE ESA MEDIDA** ✗✗:
1. **El barrido NO QUITÓ NADA**: su traza (*«N mitad(es) de cama QUITADAS por estar fuera de su edificio»*) **no sale ni
   una vez** en el registro ✓ → las 4 de la capa 77 **siguen ahí** ✗. O **no están dentro de la huella** que yo barría
   (solo miré **las cuatro casas del trazado y la barraca**, y esas camas deben ser de **otro** edificio), o **tienen
   techo encima** ✗ (mi regla era «cielo abierto», y ahí puede haber un tejado viejo por encima). **Las dos cosas hay
   que comprobarlas antes de volver a intentarlo** ✓.
2. **Y EL SALTO DE `CURRENT_LAYOUT` SÍ MOVIÓ EL PUEBLO** ✗: la corrida trae *«REPARADA (quitados 6298 bloques de restos
   por encima del nivel del pueblo)»* y *«CIMIENTO … puestos 11188 bloques sólidos»*, y el recuento **baja de 56 a 36
   mitades** (20 menos en la capa 66) ✗. No se puede decir que el pueblo quedara mejor: **no mejoró la media**, así que
   **se retira** ✓ — el barrido y el salto de versión, los dos (compila y lint verde después de retirarlos ✓).

**LO QUE DEJA APRENDIDO, para el siguiente intento** ✓: la regla del «cielo abierto» es **buena** (se comprobó contra
los cuatro casos del jugador ✓), pero **el ámbito era malo** ✗ — hay que barrer **todos** los edificios de la aldea (no
solo las casas y la barraca) y **primero identificar de quién son** las camas sueltas (en el mundo del arnés, las 4 de
la capa 77). Eso es lo que toca antes de volver a tocar código: **medir de quién son**, y entonces el barrido tendrá
dónde mirar ✓ — y sin subir `CURRENT_LAYOUT` hasta que la medida diga que merece la pena mover el pueblo ✗.

### I265 · EL ARREGLO DE LAS CAMAS SUELTAS: QUÉ HACE, DÓNDE VA Y CÓMO SE MIDE (antes de escribirlo)

Antes de tocar código, el arreglo **clavado** — porque un barrido mal hecho se lleva por delante **camas buenas** ✗ (y
esta casa mide antes de tocar). Los dos patrones están **medidos**, no supuestos ✓:

**PATRÓN 1 · camas en el plano de una PARED, flanqueando una puerta** (casa 1 oeste, I256/I264): las cuatro mitades
rojas en `x=531` —la columna de la puerta— con **camas buenas dentro** (dos blancas, en (535,561) y (536,561) ✓).
**PATRÓN 2 · camas ENCIMA de un tejado** (barraca, I253): las cuatro mitades en la capa **74**, con las buenas dentro en
la **68** ✓.

**QUÉ HACE EL ARREGLO** ✓ (una sola regla, dos comprobaciones):
1. **Quitar** (nunca mover) las camas que cumplan un patrón: en los dos casos son **duplicados** —se colocó la cama
   nueva dentro y **no se llevó la vieja**—, así que moverlas dejaría la casa con camas de sobra ✗. Se **quitan**, que es
   lo que ya hace el proyecto con los **composteros «de más»** (**I164**, `VillageGenerator` L8363-8382: *«quitado un
   compostero DE MÁS»*) ✓ — **la misma forma**, y por eso se copia.
2. **Solo camas** (`Blocks.RED_BED` **y** `Blocks.WHITE_BED`, que es la que se me escapó en I263 ✗): **nunca** arcas,
   cofres ni nada del jugador ✓ (un cofre puede tener cosas dentro ✗ y perderlas sería imperdonable).
3. **Nunca** tocar una cama **con suelo firme debajo y techo encima** (el interior ✓): el barrido solo mira **las celdas
   de la pared y las de por encima del tejado**, no «todo lo que no sea interior» ✗.

**DÓNDE VA** ✓: en la **migración** que ya corre una vez por aldea al cargarla — donde hoy se llama
`VillageGenerator.asentarLosComposterosALaCota` (`VillageManager` **L2483**) —, con nombre propio
(`quitarCamasSueltasDeLosEdificios`, `VillageGenerator`), para que **también arregle las aldeas ya construidas** ✓ (que
es el caso del jugador) y no solo las nuevas ✓.

**CÓMO SE MIDE** ✓ (ya montado, con las herramientas que existen):
- **Antes** (su guardado, medido): casa 1 → **4 mitades rojas fuera** ✗ + 2 blancas dentro ✓; barraca → **4 mitades en
  la capa 74** ✗ + 10 dentro en la 68 ✓.
- **Después**: **0 fuera** en los dos casos ✓ y **las de dentro intactas** (2 blancas y 10) ✓ → con
  `build/casa_camas_calle.py`, `build/barraca_capas.py` y `build/mapa_casa1.py` sobre la copia del arnés ✓.
- Y el **juez del juego**: el `CAMAS RESUMEN` del arnés (I43) — que el pueblo **no pierda ni una cama** ✓ — y que
  **Ximena duerma dentro** ✓.

Si el barrido dejara el pueblo con **menos camas** de las que necesita, **se retira y se dice** ✓ (regla de la casa).

### I264 · **CORRECCIÓN DE I263**: LA CASA **SÍ** TIENE CAMAS DENTRO (BLANCAS) — LAS ROJAS DE LA CALLE SON DE MÁS

**Me equivoqué en I263, y se corrige aquí** ✗→✓ (regla de la casa: la hipótesis falsa se deja escrita). Dije que «dentro
no hay camas» porque conté **cuatro mitades** y todas en la calle ✗ — **pero solo busqué camas ROJAS** (`red_bed`) ✗✗.
Al dibujar la **capa 63** de esa casa (`build/mapa_casa1.py`, x 526..538, z 556..570, su guardado, solo lectura) se ve
todo:

```
        x=531 (la PARED oeste)      x=532..536 (el INTERIOR)
z=560   CAMA (roja)                 .
z=561   CAMA (roja)                 adoquín, y en (535,561) y (536,561)  CAMAS BLANCAS
z=562   adoquín                     .
z=563   PUERTA                      .
z=564   adoquín                     . (escalera al piso de arriba en (533,561): "ladder")
z=565   CAMA (roja)                 adoquín
z=566   CAMA (roja)                 .
```

- **Dentro SÍ hay camas**: dos **BLANCAS**, en **(535,561)** y **(536,561)** ✓ (y la escalera al piso de arriba en
  (533,561) ✓). Mi conteo de I263 no las vio porque filtraba `red_bed` ✗.
- **Las cuatro mitades rojas de la calle están en las celdas de la PARED** (la columna `x=531`), dos arriba del todo y
  dos abajo, flanqueando la puerta ✗ → son **CAMAS DE MÁS** ✓✓, que es el **caso 1** de I262 (duplicados de una
  migración vieja: se colocó la cama nueva dentro y **no se llevó la vieja**, que quedó en la pared) — **la misma
  familia** que las **dos camas del tejado** de la barraca (I253) y que los composteros «de más» que ya se limpian en
  otra migración (I164) ✓.

**EL ARREGLO, ahora sí, sin dudas** ✓: **limpieza de camas sueltas** — quitar las camas que estén **fuera del interior**
(las de la pared y las de encima del tejado ✓), **solo camas** (nunca lo que haya puesto el jugador ✓) y **sin tocar las
de dentro** ✓. Con su medida, que ya está montada:
- **antes** (su guardado, medido): **4 mitades rojas fuera** ✗ y **2 blancas dentro** ✓;
- **después**: **0 fuera** ✓ y las de dentro **intactas** ✓ — y Ximena durmiendo **dentro** ✓.
Un solo arreglo sirve para **los dos medios del reporte A** ✓ (las de la calle de la casa 1 y las del tejado de la
barraca): la regla es la misma — *una cama, o está dentro de un edificio, o no está* ✓.

### I263 · LA PREGUNTA DE I262 YA ESTABA CONTESTADA POR LA MEDIDA: DENTRO **NO** HAY CAMAS

En I262 se le preguntó al jugador si la casa tenía **también** camas dentro, por no seguir sondeando a ciegas ✗. Pues
**no hacía falta preguntarlo**: la respuesta estaba en el volcado que ya se había hecho (I256,
`build/casa_camas_calle.py`, su guardado, solo lectura). Repasando esa tabla, en la casa de la **casa 1 (oeste)**
(x 522..540, z 554..572, **capas 58 a 74**) hay **exactamente cuatro mitades de cama**, y **todas** en la **capa 63**, en
la calle: **(531,560)**, **(531,561)**, **(531,565)** y **(531,566)** ✗. **En ninguna otra capa de esa casa hay una sola
mitad de cama** ✓ → **dentro no hay camas** ✗.

**CONCLUSIÓN** ✓: es el **caso 2** de I262 — **no son camas «de más»**: son **las camas de esa casa, puestas fuera** (en el
plano de la pared, la misma `x=531` que la puerta) ✗. Y como en I261 se demostró que **el mod no las coloca, las cuenta**
(las trae la **plantilla** del juego), el arreglo robusto **no** es tocar la plantilla ✗ (I6) sino **recolocar esas dos
camas dentro de la habitación**, en la migración que ya existe para las casas, y **medirlo**:

- **antes** (ya medido, en su guardado): **4 mitades fuera, 0 dentro** ✗;
- **después**: **0 fuera, 4 dentro** ✓ — y el aldeano (Ximena) durmiendo **dentro**, no en la calle ✓.

Y **el dónde** ya está medido también: la casa tiene planta baja y **segunda planta** (capas 66-71, con escaleras ✓), así
que hay sitio de sobra para meter las dos camas dentro sin agrandar nada ✓ (que era la duda del jugador: *«o la casa se
hace más grande o le haces un segundo piso»* → **ni una cosa ni la otra**: el sitio está, lo que falla es **dónde** se
ponen ✓).

### I262 · SONDEO INCONCLUSO EN LA ALDEA NUEVA, Y LA COMPROBACIÓN MÁS CORTA PARA CERRAR LAS CAMAS

Se intentó el paso final de I261 por el camino barato: mirar **la misma casa en una aldea nueva** (la que funda el
arnés, centro (470,646)) para saber si allí las camas salen dentro ✓ o fuera ✗. **NO SIRVIÓ** ✗ y se dice, porque es un
intento fallido y así no se repite: `build/casa1_en_aldea_nueva.py` **no encuentra ni una cama** en la ventana del solar
de la casa 1 (x 426..442, z 632..648, capas 64..76); en la capa de la cota solo hay **césped (259)**, algo de adoquín y
tablones (12/9) y un camino → o ese solar no es el de la casa 1 en ese mundo, o el arnés no llegó a levantar las casas
cuando se hizo la copia ✗. **Conclusión: el sondeo no decide nada** ✓ (queda escrito como intento fallido).

**LA COMPROBACIÓN MÁS CORTA, y es para el jugador** ✓ (una pregunta, no una obra):
**¿esa casa tiene también camas DENTRO?** Porque los dos casos posibles llevan a arreglos distintos:
1. **Si dentro también hay camas** → las de la calle son **de más** (duplicados de una migración vieja que colocó unas y
   no se llevó las otras, la **misma familia** que las **dos camas del tejado** de la barraca, I253) ✗ → el arreglo es
   una **limpieza de camas sueltas** de la casa (solo camas, nunca lo que haya puesto el jugador ✓), con su medida:
   **2 fuera → 0** ✓.
2. **Si dentro NO hay ninguna** → la casa se quedó **sin camas dentro** y las de la calle son las **suyas**, mal puestas ✗
   → el arreglo es **meterlas dentro** (recolocar esas dos, sin tocar la plantilla, I6) y medir que quedan dentro ✓ y
   que el aldeano duerme dentro ✓.
Y **con cualquiera de las dos respuestas el arreglo es pequeño y medible** ✓ — por eso la pregunta vale más que seguir
sondeando a ciegas ✗.

### I261 · `placeVanillaHouse` (PASOS 3 Y 4): EL MOD **NO** COLOCA LAS CAMAS DE LAS CASAS, LAS CUENTA

Cerrando la búsqueda que abrió I260, leídos los pasos que quedaban de `placeVanillaHouse` (**L5793-5832**):

- **Paso 3 — «devolver el suelo a los huecos»** (**L5793-5822**): rellena la columna hasta la capa de superficie
  (césped arriba, tierra debajo) **solo si está hueca**, y **se para en cuanto encuentra algo construido**
  (`if (!…isAir()) break;`, **L5815-5817**) → **nunca tapa una construcción**, y por tanto **no puede tapar ni mover una
  cama** ✓. Su porqué está medido: era la «zanja» que se veía alrededor de las casas ✓.
- **Paso 4 — «limpieza de bloques técnicos, y de paso se busca la puerta y se CUENTAN las camas»** (**L5823-5825**):
  sustituye `JIGSAW`/`STRUCTURE_VOID` (**L5831**) y **cuenta** las camas que trae la plantilla (`int camas = 0;` ✓) —
  **no las coloca** ✗.

**CONCLUSIÓN** ✓✓: las **dos camas de la casa 1 (oeste)** —las que se ven **en la calle**, en el plano de la pared
`x=531`, con la puerta en (531,63,563)— **vienen de la plantilla del propio juego**, tal cual se pega (`placeInWorld`,
L5791-5792). El mod las **cuenta**, no las pone ✗.

**EL PASO FINAL, y ya es cosa de una comprobación** ✗: **mirar la plantilla original** (la que le tocó a esa casa,
`casaAleatoria(casas)`, L325) y ver **dónde tiene sus camas**:
- si la plantilla **ya las trae** en el plano de la pared → el defecto es **de la plantilla**, no del mod ✗, y lo que
  toca es **elegir otra** para ese solar o **recolocar solo esas dos camas** (con su medida: **2 fuera → 0** ✓) y
  **sin tocar la plantilla** (I6);
- si la plantilla las trae **dentro** → entonces lo que las mueve es el **pegado** (el giro/espejo de `placeInWorld` o el
  `origen` de L5774) y ahí sí hay arreglo de raíz ✓.
Para verlo basta con **volcar los bloques de la plantilla** (`level.getStructureManager().getOrCreate(...)` tiene su
tamaño y sus bloques) o con **comparar la misma casa en una aldea nueva** del arnés: si allí las camas están dentro ✓,
el problema es **de este guardado** (una migración vieja) ✗; si están fuera **también** ✓, es del pegado ✓.

### I260 · `placeVanillaHouse`: DESCARTADO EL PASO 1 (EL «SOLAR LIMPIO») Y DÓNDE SIGUE LA BÚSQUEDA

Leído el constructor de las casas (`VillageGenerator` **L5751-5792**), que pega **plantillas del propio juego**:

- **La puerta manda en la altura** ✓: `puertaY = alturaDeLaPuerta(template)` (**L5773**) y el origen va en
  `nivel - puertaY` (**L5774**) → *«la casa se coloca de forma que SU PUERTA quede a la cota de la aldea»*, con el
  porqué medido de cada plantilla (pequeña/templo 3 en `nivel-1`, **mediana** en `nivel-2` —su plataforma de tierra se
  veía como «una zanja»— y **templo 4/iglesia** en `nivel`) ✓.
- **El paso 1 («Solar limpio») NO puede ser la causa** ✗: airea **toda** la huella (`dx`/`dz` sobre `tam`, `y` de
  `capaMinima` a `origen.y + tam.y + 4`, **L5781-5790**) **antes** de pegar la plantilla, y la plantilla se pega
  **después** (`placeInWorld`, **L5791-5792**) → **no borra lo que la plantilla trae** ✓.
- Y hay una regla fina que se respeta: **nunca se despeja por debajo de la superficie del pueblo**
  (`capaMinima = max(origen.y, nivel - 1)`, **L5780**) — se puso así porque el despeje, empezando en `origen.y`, dejaba
  **un hoyo de dos bloques** en la casa mediana (medido en el guardado: `62=aire, 61=aire, 60=tierra`) ✓.

**DÓNDE SIGUE LA BÚSQUEDA** ✗ (el siguiente paso, con el caso delante: casa 1 oeste, puerta **(531,63,563)**, camas en
**(531,63,560/561)** y **(531,63,565/566)**, la **misma `x` que la puerta**):
1. El **resto de `placeVanillaHouse`** (desde **L5793**): el paso 3 —*«devuelve el SUELO DEL PUEBLO a los huecos del
   solar que la plantilla no ocupa»*— y los que vengan después (portal, faroles, y el **amueblado propio** si lo hay).
2. **Las camas de la plantilla original**, para comparar: si la plantilla elegida para la casa 1 **ya trae** las camas en
   el plano de la pared, entonces el defecto **no es del mod** ✗ (sería de la plantilla) y lo que toca es **elegir otra**
   o recolocar **solo esas dos** camas, con su medida (2 fuera → 0 ✓) y **sin tocar la plantilla** (I6).

### I259 · LAS CAMAS DE LAS CASAS: LA TABLA DE L9881 ES LA CASA GRANDE, NO LA CASA 1

Siguiendo I257 (la casa de las camas en la calle es **la casa 1 (oeste)**), se fue a buscar **dónde se ponen esas dos
camas** y **se descartó el candidato equivocado** ✓ (que es también un resultado, y se escribe para no repetirlo):

- La tabla de camas de **L9875-9882** (`int[][] camas = {{1,2,-1},{4,2,-1}, … {14,12,1},{17,12,1}}` ✓, puestas con
  `bed(...)` en **L9881**) es de **la casa GRANDE** —la que se levanta con `casaGrandeAleatoria` (**L328**)—: tiene
  **diez camas** repartidas en cuartos y una tabla de **arcas** detrás (L9884-9889), con el muro de la taberna
  (`TABERNA_FONDO`) en el mismo bloque ✓. **No es** la casa 1 ✗.
- La casa 1 (oeste) tiene **dos** camas, y su tabla no está ahí ✗.

**LO QUE ESTO DEJA CLARO** ✓: las dos camas de la casa 1 **no las pone el mod una a una**: vienen **de la plantilla
vanilla** que se pega con **`placeVanillaHouse`** (**L325-328**), y el mod **la vacía** al levantar la casa (L274) para
volver a amueblarla. Así que el defecto **no** está en una tabla de coordenadas nuestra ✗ (descartado ✓), sino en **cómo
se pega o se re-amuebla esa plantilla** — y el siguiente paso es leer `placeVanillaHouse` (el pegado: **giro** y
**espejo**, y el vaciado) y compararlo con las camas de la plantilla original, con las celdas de la casa 1 delante
(**puerta (531,63,563)**; camas en **(531,63,560/561)** y **(531,63,565/566)**, es decir **en la misma `x` que la puerta**
✗).

**Regla que se respeta**: **no se toca la plantilla** (I6, *lo que ya funciona no se reconstruye*): si el apaño fuera
mover las camas a mano, se moverían **solo esas dos** y con su medida (2 fuera → 0 ✓) antes de darlo por bueno.

### I258 · EL HAZ DE LUZ: GEOMETRÍA DEL KIOSCO MEDIDA, Y EL HAZ ESTÁ BIEN PUESTO

El jugador confirmó que el efecto del que hablaba es **el haz de luz** (el 1 de los tres candidatos de I255). Medido
entonces con `build/tejado_del_kiosco.py` (su guardado, **solo lectura**), la columna del centro **(566,566)** capa por
capa:

```
y=62  dirt            (la plaza)
y=63  stone_bricks    la PLATAFORMA del kiosco (7x7)
y=64  bell            LA CAMPANA, en el centro exacto
y=65-66  4 postes
y=67  lantern         EL FAROL, en el centro exacto
y=68  stone_bricks    EL TEJADO (7x7)
y=69  aire            <- aqui ARRANCA el haz (nivel+6 = 63+6)  ✓
y=70+ aire
```

**CONCLUSIÓN DE LA MEDIDA** ✓✓: el haz sale **centrado en X/Z** (`centro.x + 0.5`, `centro.z + 0.5`, **L7683**) —que es
el medio de la plataforma, de la campana y del farol— **y arranca justo por encima del tejado** (`nivel+6` = 69, con el
tejado en 68) ✓. **No hay ningún desfase en los datos**: ni de medio bloque, ni de una celda, ni de altura. Se cierran
así los tres candidatos que quedaban: el haz **no** nace dentro del tejado ✗ y **no** está corrido respecto al kiosco ✗.

**LO QUE QUEDA, y ya no es una medida del mundo** ✗: si el jugador lo sigue viendo a un lado, lo que queda por mirar es
**el dibujo en el cliente** (la partícula se genera con un margen aleatorio pequeño —`0,08` en **L7684-7685**— y a
cierta distancia o con la cámara girada puede **parecer** corrida), o que lo viera **en otra aldea** distinta de la suya
(Valleverde = aldea 0 = (566,566), la única de su guardado). Para cerrarlo del todo hace falta **un pantallazo del haz
mismo** ✓ — el arnés no tiene ventana y esto es lo único que no se puede medir desde aquí. **No se toca nada** ✗.

### I257 · LA CASA DE LAS CAMAS EN LA CALLE: ES LA «CASA 1 (OESTE)», PLANTILLA VANILLA AMUEBLADA POR EL MOD

Continuación de **I256**, y ya está **localizada** ✓ (por el desplazamiento que dio el F3 del jugador):

- La tabla del trazado (`VillageGenerator` **L121-133**) empieza con **`{-36, -7} // 0: casa 1 (oeste)`** ✓ — y la
  puerta que se midió está en **(531, 563)**, o sea el centro **(566,566) + (-35, -3)** ✓ → la casa del pantallazo es
  **la casa 1 (oeste)**, índice **0** de la tabla ✓.
- **Quién la levanta**: `VillageGenerator` **L263-318**. Las casas **no** son procedurales: son **plantillas del propio
  juego** puestas con **`placeVanillaHouse`** (L314-315: *«son CASAS DE VERDAD, plantillas del propio juego … no cabañas
  procedurales»*), y la aldea **las vacía al levantarlas** (L274: *«las casas pierden lo que tengan dentro»* ✓) para
  **volver a amueblarlas** ella.
- **Y AHÍ ESTÁ EL DEFECTO** ✓: el mobiliario que el mod vuelve a poner —las **dos camas**— cae **una celda hacia fuera**
  (en el plano de la pared, `x=531`, la misma columna que la puerta ✗), en vez de dentro de la habitación. En la casa 1
  eso son las camas de **(531,63,560)**, **(531,63,561)**, **(531,63,565)** y **(531,63,566)** ✓ (I256), y encima
  **una aldeana duerme ahí** (Ximena, Leñador) ✗.

**EL ARREGLO (siguiente ronda, con el caso ya en la mano)**: en el amueblado de la casa (el bloque de `placeVanillaHouse`
y quien le ponga las camas) **meter las camas dentro** de la habitación —una celda hacia dentro, o la que diga la
plantilla— **y no tocar la plantilla** (I6: *lo que ya funciona no se reconstruye*). Y su **medida**: en el mundo del
arnés (copia de su partida) las **dos camas dentro** y **0 camas en la calle**; el «antes» ya está medido y es **2 camas
fuera** ✗.

### I256 · LA CASA DE LAS CAMAS EN LA CALLE: IDENTIFICADA Y MEDIDA (el jugador dio las coordenadas)

El jugador mandó una captura **con el F3**: estaba en **(526, 63, 563)** mirando al este, apuntando a **(531, 65, 563)**
(piedra), y se veía lo peor del caso: **«Ximena (Leñador) Durmiendo»** en una de las dos camas rojas que flanquean la
puerta, **en la calle** ✗.

**MEDIDO** ✓ con `build/casa_camas_calle.py` (su guardado, **solo lectura**), volcando la casa capa por capa (x 522..540,
z 554..572):

```
y=62  suelo: césped 313 + tablones 23 + adoquín 16      (la capa de abajo)
y=63  CAMAS en (531,560) (531,561) (531,565) (531,566)  + PUERTA en (531,563)   <- la MISMA columna, x=531
y=64  la puerta sigue (arriba) y el resto, muro
y=66-67  segunda planta: puertas dobles en (533,562) y (533,564)
y=68-71  segunda planta y tejado, con sus escaleras
```

**LO QUE DICE LA MEDIDA** ✓✓ (y es concluyente):
- **Las dos camas están en el PLANO DE LA PARED**: la misma `x = 531` que la **puerta** (531,563), una a cada lado
  (z 560-561 al norte, z 565-566 al sur) ✗ → quedan **en la calle**, flanqueando la entrada, que es justo lo que se ve
  en la captura y lo que el jugador reporta ✗.
- **La casa SÍ tiene segunda planta** (capas 66-71, con escaleras ✓), así que **no es** que las camas no quepan: es que
  se colocan **una celda hacia fuera** (en la pared en vez de dentro de la habitación) ✗.
- Esto **corrige** la hipótesis de I252/I253/I254 para **este** caso: no era el desnivel ni la altura del mobiliario,
  era **la columna equivocada** ✓. (En la barraca, que era el caso de I253, el problema **sí** eran las camas del
  tejado.) **Dos defectos distintos**, y ahora los dos están localizados por separado ✓.

**EL ARREGLO (siguiente paso, ya con el caso)**: encontrar el constructor que pone **esas dos camas** (una a cada lado de
la puerta, en su misma `x`) y **meterlas dentro de la habitación** (una celda hacia dentro, o la que pida la planta), y
**medir** después que las dos quedan dentro y que el aldeano duerme dentro. La búsqueda es por las llamadas a `bed(...)`
de `VillageGenerator` (L2711, L3658, L4153, L4998, L7531 y las de la barraca) y por el constructor de **casas** del
pueblo (el acta menciona «plantilla/migración de casas», I104).

### I255 · EL HAZ DEL CENTRO: MEDIDO POR TRES LADOS, Y **NO SE REPRODUCE** EN SU ALDEA

Reporte del jugador: *«los efectos de partículas del centro de la aldea están desplazados a un lado»*. Se ha medido en
su partida (`run/saves/New World`, **solo lectura**) **por tres lados**, con `build/mapa_plaza_barraca.py`,
`build/kiosco_y_centro.py` y `build/campana_del_kiosco.py`, y **las tres cosas coinciden en la misma celda**:

| qué | dónde está (medido) |
|---|---|
| **el haz de luz** (`VillageManager` **L7683**: `centro.x + 0.5`, `centro.z + 0.5`) | sube por **(566.5, 566.5)** |
| **la plataforma del kiosco** (capa 63) | un **9×9 de piedra** cuyo **centro exacto es la celda (566,566)** |
| **la campana** | **(566, 64, 566)** → `dx=+0 dz=+0` respecto al centro oficial |
| **el farol del kiosco** | **(566, 67, 566)** → `dx=+0 dz=+0` |

O sea: **el haz sube justo por el medio de la plataforma, por la campana y por el farol** ✓✓ — no hay medio bloque ni
una celda de desfase en esta aldea. **Y su guardado solo tiene esa aldea** (lo dice `tools/audita_aldea.py`: «aldeas a
auditar: 1»), así que lo que vio **no puede ser** un desfase de esta aldea contra sí misma ✗.

**LO QUE FALTA PARA CERRARLO, y es una pregunta, no una medida** ✗: saber **qué efecto** vio y **respecto a qué**.
Candidatos (los tres existen en el código y son de la plaza):
1. **El haz de luz del sello** (columna de `END_ROD`, L7681-7686) — el único que es «del centro de la aldea»; medido
   centrado ✓.
2. **Las chispas oscuras de la intrusión** (`SCULK_SOUL`, **L7695-7702**): salen **sobre cada monstruo que entra**, no
   en el centro ✓ — si el jugador las vio «a un lado», lo que estaba a un lado era **el monstruo**, que es lo correcto ✓.
3. El **círculo del ritual** / las partículas de una **guarida** (otra escena, no la plaza) ✗.
Con un pantallazo (o diciendo cuál de los tres es) se cierra en un minuto: si es el 1, hay que buscar el desfase **en el
cliente** (la columna se dibuja con la cámara, y a cierta distancia puede parecer corrida); si es el 2, no hay nada que
arreglar ✓. **No se toca nada sin saber cuál es** ✗ (regla de la casa).

### I254 · LAS CAMAS: LO QUE CAMBIA AL LEER EL CONSTRUCTOR (y el edificio que falta identificar)

Leído `barraca(...)` entero (`VillageGenerator` **L1744-1789**), el cuadro de I253 se afina **y cambia el arreglo** ✓:

1. **`base` es solo XZ** (`bx`/`bz`, **L1746-1747**): el edificio **no lleva su propia altura**. Su huella se **nivela a
   la altura del pueblo** (`nivelarHuella(..., nivel)`, **L1750-1755**), así que la planta baja queda **siempre** a
   `nivel` ✓. Por eso, con `BARRACA_PISO2 = 0` (**L1228**), `yPiso2 = nivel` (**L1748**) es **la capa que se pisa de la
   planta baja** → las camas caen **dentro** ✓✗→✓. *(Mi frase de I253 «el mobiliario se ata al nivel del pueblo y no al
   suelo del edificio» era media verdad: el suelo del edificio **es** el del pueblo, porque se nivela. Esto se corrige
   aquí, como manda la casa.)*
2. **La limpieza del piso viejo tiene una banda fija**: al reconstruir, se pone a AIRE el volumen
   `nivel + 3 .. nivel + BARRACA_PISO2_VIEJO + 4` = **`nivel+3 .. nivel+8`** dentro de la huella (**L1759-1765**, con
   `BARRACA_PISO2_VIEJO = 4`, **L1234**) ✓ → pensada para el trazado de dos pisos (dormitorio en +4, tejado en +7/+8).
3. **Y LAS CAMAS DEL TEJADO ESTÁN EN `nivel+11`** ✗ (capa **74** con el pueblo en 63, medido en su guardado con
   `build/barraca_capas.py`): **por encima de la banda** → **sobreviven** a la limpieza. La explicación que encaja: son
   de un trazado aún más viejo (o de cuando **la cota del pueblo era más alta**: si era 66, el dormitorio viejo caía en
   74 ✓) y la banda, anclada a la cota **de hoy**, ya no las alcanza ✗.

**LO QUE ESTO CAMBIA EN EL ARREGLO** ✓ (y por eso **no se ha tocado nada todavía**, regla de la casa):
- **El arreglo de las camas del tejado** ya no es «atar el mobiliario al suelo del edificio» (no hace falta: el suelo
  **es** el del pueblo) sino **una limpieza de camas sueltas**: barrer las **camas** (solo camas, nunca lo que haya
  puesto el jugador) que estén **dentro de la huella de la barraca y por encima de su tejado**, sin depender de la cota
  de hoy ✓. Es pequeño y tiene su medida: contar las camas por encima de `nivel+9` antes (2 camas ✗) y después (**0** ✓),
  con el mundo del arnés (que es copia de su partida).
- **Y las camas de la CALLE del pantallazo NO son de la barraca** ✗: en la barraca las de dentro están bien (capa 68) y
  las sueltas están **en el tejado**, no en la calle. El edificio del pantallazo —planta baja de piedra, planta alta de
  madera y una puerta con dos camas **en el césped, a los lados**— es **otro** ✗. Para arreglarlo hay que saber **cuál**:
  **pido al jugador las coordenadas** (F3) de esa casa, o un pantallazo con las coordenadas a la vista. Adivinar el
  edificio y «arreglarlo» sería exactamente el error que esta casa prohíbe ✗.

### I253 · LAS CAMAS FUERA: LA CAUSA, MEDIDA CAPA POR CAPA

Continuación de **I252**, y la hipótesis **se confirma** ✓. Medido con `build/barraca_capas.py` (guardado del jugador,
**solo lectura**), volcando el edificio de la barraca (x 588..612, z 576..598) **capa por capa**:

```
y=62   575 bloques  suelo: dark_oak_planks 285 + stone_bricks 86 + césped 199
y=67   298 bloques  FORJADO del dormitorio: dark_oak_planks 220
y=68   131 bloques  CAMAS (10 mitades = 5 camas) + 6 arcas   <- DENTRO, encima del forjado
y=72   287 bloques  techo: dark_oak_planks 281
y=73   326 bloques  TEJADO: deepslate_tiles 251 + escaleras 39
y=74    82 bloques  TEJADO... y 4 mitades de CAMA (594-595, 583-584)  <- DOS CAMAS EN EL TEJADO ✗
```

**LO QUE ESTO DICE** ✓:
1. **Las camas de dentro están bien puestas**: el dormitorio tiene **forjado en 67** y las camas en **68**, con sus
   arcas ✓ — o sea `yPiso2 = 68` y el forjado en `yPiso2 - 1 = 67`, exactamente como dice el código (**L1748**).
2. **La causa de las de fuera** es la que se sospechaba: **el mobiliario se ata al nivel del pueblo, no al suelo del
   edificio** (`yPiso2 = nivel + BARRACA_PISO2`, **L1748**; las filas, **L1865/L1868**). Donde el edificio **sí** está a
   la altura del pueblo, las camas caen dentro (este caso, capa 68 = su dormitorio) ✓; donde **no** lo está —la barraca
   del pantallazo, sobre una plataforma más alta—, `yPiso2` cae **al nivel de la calle** y las camas salen **a la calle,
   al lado de la puerta** ✗, que es exactamente lo que reportó el jugador.
3. **Y hay DOS CAMAS EN EL TEJADO** ✗ (capa 74, encima del tejado de la 73): son **restos del trazado viejo** —cuando la
   barraca tenía dos pisos, `BARRACA_PISO2_VIEJO = 4` (**L1234**)— que **la migración no barre**, porque busca la «cama
   que estorba» a la **altura nueva** (`yPiso2`, **L1505** y **L1542**) y a esa altura no hay ninguna ✗.

**EL ARREGLO (el robusto, atado a la causa)** — se implementa en la ronda siguiente, y es pequeño:
- **(1) El mobiliario del dormitorio, al suelo del EDIFICIO**: `yPiso2` sale de la **base de la barraca** (su Y), no del
  nivel del pueblo. Con eso las camas caen dentro **esté el edificio donde esté** (que es el caso del pantallazo).
- **(2) Barrer el dormitorio VIEJO**: quitar las camas (y las arcas) que estén **dentro de la huella de la barraca y por
  encima de su techo** — así se limpian las del tejado **sin depender de alturas históricas**, que es lo que falló.
Y la decisión que pedía el jugador (**agrandar la casa** o **devolver el segundo piso con escaleras**) **no hace falta**
si las 8 caben en el suelo del edificio: eso se mide en la misma ronda, contando huecos de la planta, **antes** de
elegir. Si no caben, se dice con el número y se elige.

### I252 · LOS DOS REPORTES NUEVOS: LAS CAMAS DE LA BARRACA Y EL HAZ DEL CENTRO (lo medido y lo que falta)

**B · EL HAZ DE LUZ DEL CENTRO** (el jugador: *«los efectos de partículas del centro de la aldea están desplazados a
un lado»*). **MEDIDO** ✓:
- El haz sale en `VillageManager` **L7681-7686**, dentro del bucle de aldeas, y su coordenada es
  **`centro.getX() + 0.5D` / `centro.getZ() + 0.5D`** — o sea **el centro exacto de la celda del centro**, que es lo
  correcto en XZ ✗→✓ (una celda va de `x` a `x+1`, así que su medio es `x+0.5`).
- Y **la celda del centro es el medio de la plaza**, comprobado en el guardado del jugador con
  `build/mapa_plaza_barraca.py` (mapa de 15×15 de la capa que se pisa): la plaza es un **7×7 de tierra** (x 563..569,
  z 563..569) y el centro (566,566) es **justo su celda del medio** ✓.
**LO QUE FALTA PARA CERRARLO** ✗: saber **respecto a qué** se ve desplazado. Quedan dos candidatos y se comprueban en el
código antes de tocar: (a) el **kiosco** (la plaza tiene su plataforma y la campana *«EN EL CENTRO»*, según el propio
código) — si el kiosco no está en la celda del centro, el haz se ve corrido respecto a la fuente/plaza; o (b) que el
`centro` de ese bucle no sea el de la aldea que el jugador mira. **Con un pantallazo del haz** (o las coordenadas con
F3) se cierra en un minuto.

**A · LAS CAMAS DE LA BARRACA, FUERA** (el jugador pide: *«o la casa se hace más grande para meter las camas o le haces
un segundo piso con escaleras, pero las camas no pueden estar afuera»*). **MEDIDO** ✓ con el mismo traste, en el
guardado del jugador (solo lectura), contando mitades de cama por capa en 60 bloques a la redonda:

```
capa 63: 26 mitades   (x 518..621, z 536..602)   <- la capa que se pisa de la aldea
capa 68: 20 mitades   (x 591..607, z 581..593)   <- un edificio 5 por encima de la plaza
capa 74:  4 mitades   (x 594..595, z 583..584)   <- DOS CAMAS SUELTAS POR ENCIMA
```

**Y LO QUE DICE EL CÓDIGO** ✓ (`VillageGenerator`, leído con sus líneas):
- Las camas de la barraca se ponen en **`yPiso2 = nivel + BARRACA_PISO2`** (**L1748**), repartidas en dos filas de 4
  (`BARRACA_CAMAS_NORTE`/`_SUR`, **L1332**/**L1339**) a `bz ± (BARRACA_RADIO - 2)` (**L1865**/**L1868**), con
  `BARRACA_RADIO = 4` (**L1217**) → con el trazado de **un piso** (`BARRACA_PISO2 = 0`, **L1228**) van **a la altura del
  nivel del pueblo**, no a la del suelo del edificio.
- El trazado **viejo** tenía el dormitorio en **`BARRACA_PISO2_VIEJO = 4`** (**L1234**), y la **migración** que lo
  deshace trabaja toda ella con **`yPiso2 = nivel + BARRACA_PISO2`** (el nuevo, **L1505**) — por ejemplo, borra la «cama
  que estorba» buscándola en **`yPiso2`** (**L1542**).
**HIPÓTESIS (marcada como tal, aún sin confirmar)** ✗→: las **4 mitades de la capa 74** son las **camas del dormitorio
viejo que la migración no se llevó** (las busca a la altura **nueva**, así que no las encuentra), y las camas que el
jugador ve **fuera, al lado de la puerta**, son las de `yPiso2` cuando **el suelo del edificio no está a la altura del
nivel del pueblo** (la barraca de su aldea está sobre una plataforma más alta). **Las dos cosas se comprueban igual**:
localizar en el guardado las celdas exactas de la barraca (su base, `baseDeBarraca`, **L1194**) y compararlas con las dos
cuentas del código. Eso es el siguiente paso, **antes de tocar nada**.

**EL ARREGLO ROBUSTO, ya pensado** (y se elige con la medida delante): **atar el mobiliario del dormitorio al suelo del
EDIFICIO** (`base.getY()`, lo que ya sabe `barraca(...)`) en vez de al nivel del pueblo, **y** que la migración barra
también el dormitorio **viejo** (`nivel + BARRACA_PISO2_VIEJO`). Con eso las 8 camas quedan **dentro** sin agrandar la
casa ni volver a levantar el piso de arriba — que es lo que el jugador pide (*«que no estén afuera»*) por el camino
robusto: **la causa**, no el síntoma. Si la medida dice que en el suelo **no caben** las 8, entonces sí se elige entre
**agrandar** o **devolver el segundo piso con escaleras**, y se dice con el número.

### I251 · EL ASEDIO EN VIVO, MEDIDO CON JUGADOR DE VERDAD (punto 2 de la lista viva)

Lo pidió el jugador (*«¿te sirve que vaya a la siguiente aldea para revisar?»*) y **sirvió**: jugó, y el registro de su
partida (`run/logs/latest.log`, 67 KB) trae lo que llevaba meses sin poder medirse — el asedio **con un jugador de
verdad**, que es lo único que faltaba porque `HordeManager` mira `level.players()` y el arnés no tiene ninguno ✗.

**MEDIDO** ✓✓:

```
[Village] Aldea 0: OLEADA de 8 asediadores intentados, 8 colocados (radio 65-73)
[Village] Aldea 0 salvada: +1 nivel de experiencia (+1 punto de habilidad) (quedan 179 puntos)
[Village] Aldea 0 (Aldea de Valleverde) salvada: se anuncia su nombre y se pone al dia el Diario
[Village] asedio de la aldea 0 NO arranca: su asedio ya consta como resuelto (salvada o caida)
```

- **La oleada existe y coloca a todos**: **8 intentados, 8 colocados** (radio 65-73) ✓ — era la prueba que pedía la
  auditoría del 5-oct (*«`OLEADA de N asediadores intentados, M colocados`»*) y sale **completa** ✓.
- **La aldea se salva**: `Aldea 0 salvada` (+1 nivel de experiencia) y **se anuncia su nombre** (Aldea de **Valleverde**)
  con el Diario al día ✓.
- Y **después ya no vuelve a arrancar** (*«su asedio ya consta como resuelto»*) ✓, que es lo correcto ✓.

**LO QUE QUEDA DE ESTE PUNTO, dicho claro** ✗: **la pausa** (alejarse más de 128 bloques y volver) **no se ha medido**
✗. En el registro **no hay ninguna traza de pausa** y en el código **no existe una traza con ese nombre** (el arnés
escribía `EN PAUSA` leyendo sus propios datos, no el mod): para medirla hace falta un instrumento propio (leer el
estado del asedio antes y después de alejarse) o una traza nueva en el mod. Queda anotado así.

**Y UN DATO PARA EL PUNTO 1 (el cruce del aldeano por el portón)** ✗: en **toda** la sesión del jugador (con asedio, con
el pueblo trabajando y con él dentro) **`[Gate]` salió 0 veces** — ni un cruce. Es el mismo dato que dio el arnés
(I223: el pueblo abre **0** portones en una corrida normal), pero ahora **en una partida de verdad**: el aldeano que
necesita cruzar el muro **no aparece** o no lo intenta. El punto 1 sigue abierto, y con esta pista.

### I250 · PUNTOS 5 (EL COMPOSTERO) Y 4 (LOS 14 FAROLES): LOS DOS, CERRADOS CON MEDIDA

**Punto 5 · «el compostero que algo vuelve a poner en alto»** (**I162**/**I163**) → **NO OCURRE HOY, y la incoherencia
del código se deja escrita como latente** ✓:

- **MEDIDO, por dos lados**:
  1. **En el guardado del jugador** (solo lectura, `build/farmland_debajo.py`): los **tres composteros están en su celda
     oficial** (capa 63 = `composteroDeLaParcela(centro, i, nivel)`) y la tierra de cultivo en la 62 ✓. La pelea
     necesitaba justo lo contrario: un compostero **una capa por encima de su objetivo** (`asentarLosComposterosALaCota`
     solo actúa en ese caso, `VillageGenerator` **L8388**) → **la condición no se da** ✓.
  2. **En una corrida de 3 minutos** (`rapida-183.log`): **0 líneas** con la traza del asentado (ni una) ✓.
- **LA INCOHERENCIA SIGUE AHÍ, Y SE DICE** ✗: el que **coloca** usa `max(nivel, suelo local)` (**L8275**) y el que
  **asienta** usa `nivel` a secas (**L8365-8390**), y los dos corren en el latido. **No se toca** ✗ porque **no hay
  medida que lo pida** (el intento del 9-oct se midió y se retiró ese mismo día, I245) y la regla de la casa es que un
  cambio sin medida **no entra**. Queda escrito **cuándo** importaría: una aldea cuyo suelo en la columna del compostero
  esté **por encima** del nivel del pueblo (una ladera): ahí el que coloca lo subiría y el que asienta lo bajaría. Si
  aparece ese caso medido, el arreglo ya está pensado (que los dos miren lo mismo).

**Punto 4 · «los 14 faroles de la aldea 0»** (**I13**) → **CERRADO POR MEDIDA** ✓✓. La auditoría **versionada**
(`tools/audita_aldea.py`, I13) lee el guardado y cuenta faroles sin apoyo, vallas flotando, cofres tapados, puertas
incompletas y camas sueltas. **Medido el 9-oct-2026** sobre la partida del jugador (`--save "run/saves/New World"`):

```
## aldea 0   centro (566,566) cota 63
A) FAROLES SIN APOYO: 0 ✓   B) VALLAS FLOTANDO: 0 ✓   C) COFRES TAPADOS: 0 ✓
D) PUERTAS INCOMPLETAS: 0 (de 19) ✓   E) CAMAS SUELTAS: 0 (de 62 mitades) ✓
RESUMEN: aldea 0 -> 0 0 0 0 0 0 ✓
```

O sea: **el retrofit corrió** (los faroles ya están puestos al pasar el jugador) y **su aldea está limpia en las seis
listas** ✓. El «14 faroles pendientes» de I13 era el estado de septiembre ✗.

**Y DE PASO SE ARREGLA LA HERRAMIENTA** ✓: `tools/audita_aldea.py` tenía el guardado **escrito a mano**
(`New World (1)`) y **caducó** (el jugador renombró su partida: *«no encuentro el guardado … New World (1)»* ✗). Ahora
**lo busca**: el más nuevo de `run/saves` (admite `--save` para elegirlo a mano) — así no vuelve a caducar ✓.

### I249 · PUNTO 6 (LOS POLLOS): LA FASE 5 DEL PLAN NO SE HIZO, Y NO ES UN PENDIENTE

El plan del cerebro (`docs/aldea-cerebro.md`, tabla de fases) pedía en su **fase 5**: *«los pollos y el ganadero con el
portón (tu idea): apertura al paso, cierre detrás»*, con el resultado esperado **«pollos fuera del recinto: 0»** ✓. Fue
a comprobarse y **no hay nada que arreglar, pero la frase estaba mal** ✗:

- El gallinero se resolvió **de otra manera**, y está **medido y escrito**: su portón es **un hueco de un bloque a
  propósito** —*«los pollos pasan, los aldeanos no»*— y la propia herramienta de auditoría **salta** ese portón al
  revisar los huecos tapados (`tools/audita_aldea.py`, apartado F). O sea: el juego **deja salir a los pollos a
  propósito** ✓, así que el «0» de la fase 5 **no puede ser** el criterio de nada ✗.
- **LA DECISIÓN (la robusta)**: la fase 5 fue **una idea que se resolvió de otra manera**, así que **se cierra como «no
  es un pendiente»** ✓ y se corrige la frase del plan (nota puesta en su tabla). **No se implementa un portón nuevo**
  dentro de una pasada de cierre ✗: eso sería una función nueva (que el portón se abra al paso y se cierre detrás), y
  las funciones nuevas se piden, no se cuelan —y menos tocando el corral, que ya costó varias invariantes ✓ (I6 y el
  farol del corral, entre otras).

### I248 · PUNTOS 6 (LA ZANJA EN `x=603`) Y 9 (LA CAMA SIN ACCESO): DOS DECISIONES, CON SU MEDIDA

**Punto 6 · «la zanja de la mina en `x=603` (1×1, 2 de hondo, preexistente): pulido de mundo»** (auditoría del 5-oct,
punto 4) → **NO PROCEDE TOCARLO, y se dice por qué** ✓:

- **MEDIDO DOS VECES** con `build/zanja_603.py` (lee el guardado del jugador, **solo lectura**), buscando en la columna
  `x=603` y en la zona de su aldea 0 (566,566) los huecos de **2 o más de alto con suelo sólido debajo**: en la primera
  pasada, con el cielo incluido, salían las celdas de la superficie (aire sobre césped, que es **el cielo**, no un
  hueco ✗); afinado a **bajo tierra** (de la capa 20 a la que se pisa), lo que hay es **una cueva natural** (`y=22..30`,
  con piedra y mineral arriba y abajo) y **un hueco interior** de un edificio (`z=533`, con losa debajo y tablones
  encima). **Ni rastro de la zanja de 1×1 y 2 de hondo** ✗.
- **LA DECISIÓN (la robusta)**: **no se toca el mundo del jugador por un detalle cosmético** ✓. No hay defecto del mod
  que se pueda arreglar aquí (la zanja era «preexistente» y hoy no se encuentra), y meter mano en su partida para
  tapar un agujero de un bloque es justo el cambio que esta casa prohíbe: **tocar lo que funciona** ✗. Si algún día
  aparece otra vez, el sondeo está en `build/zanja_603.py` para localizarla **antes** de decidir.

**Punto 9 · «una cama sin acceso no se le da a nadie»** (**I43**, acta L994) → **ES UN LÍMITE, NO UN DEFECTO: pasa al
apartado de lo aceptado a propósito** ✓:

- Lo que dice el acta, y es la clave: la celda de espera exige estar a **≤2,0 bloques** de la cama, así que una cama
  **encerrada** (muro o mobiliario delante) se queda sin dueño — y **«es construcción/mobiliario del pueblo, no del
  reparto»** ✓. O sea: el reparto está **bien** (no le da a nadie una cama a la que no puede llegar ✓), y lo que falla,
  si falla, es **el edificio**.
- **Y la medida que lo respalda** (la misma entrada I43, en la partida del jugador): **`CAMAS RESUMEN: adultos=11
  conCama=11 COMPARTIDAS=0 SIN CAMA=0 DURMIENDO=11`** ✓ — **nadie se quedó sin cama**. El caso de la cama encerrada es
  un **límite del banco de pruebas** (una cama metida en un cuarto cerrado), no algo que le pase al pueblo.
- **LA DECISIÓN (la robusta)**: no se toca el reparto ✗. Un cambio ahí (dar una cama inalcanzable, o mover al aldeano
  de sitio) sería **peor** que el límite: el riesgo es el «baile» que costó varias invariantes (I205-I209) ✓. Se deja
  escrito en **(c)** con su porqué y con el número que lo respalda.

### I247 · PUNTO 7 CERRADO (LA TIERRA DE CULTIVO YA NO ESTÁ DEBAJO) Y DÓNDE SE MIDE EL COMPOSTERO

**Punto 7 de la lista viva** —«objetos flotando y `repuso farmland en y=61`, una capa por debajo de los bancales»
(auditoría del 5-oct, punto 2)— **CERRADO CON MEDIDA** ✓: era **real entonces** y **hoy no existe**.

**MEDIDO** con `build/farmland_debajo.py` (lee el guardado del jugador, **solo lectura**, con el lector de
`tools/audita_aldea.py`): se cuentan **tierra de cultivo y composteros por capa** en la aldea 0 (566,566), radio 40, de
la capa 55 a la 72. Resultado:

```
y=62  farmland    204 celdas
y=63  composter     3 celdas
```

- **No hay ni una tierra de cultivo en la 61** ✗→✓: la capa de más que la auditoría vio («`repuso farmland en y=61`») era
  un **resto del trazado viejo** y el asentado de la huerta (**I167**, `asentarLaHuertaALaCota`) la dejó limpia ✓. Es
  una hipótesis anterior que **deja de estar abierta** y así se escribe.
- Y los **tres composteros están a la capa 63** ✓ (uno por parcela, en su celda oficial), que es **una capa por encima
  del bancal (62)** y es lo correcto: el compostero es un **bloque entero** sobre la capa que se pisa ✓.

**Y DE AHÍ SALE UN HALLAZGO QUE CAMBIA CÓMO SE MIDE EL PUNTO 5** ✗→✓: el dato `bancalN=…/compostero:SI/NO` que imprime el
arnés (`GuardHarness.vigilarLaHuerta`) se calcula en **el centro que usa el arnés** (470,63,646), y ahí el arnés **funda
su propia aldea** (`-MundoNuevo`): **no es la aldea del jugador** (566,566). O sea que un `compostero:NO` de esa traza
**no dice nada** de la aldea del jugador ✗. Para medir el punto 5 hay que hacerlo **en la aldea del jugador dentro de la
copia del guardado** (`run\world`, que **sí** es copia de su partida, así que su aldea 0 está ahí): una escena que mire
**las celdas oficiales de esa aldea** y cuente la traza del asentado (`compostero(s) ASENTADOS…`).

### I246 · LA METRICA `PARAR` YA CUENTA EL BAILE (punto 8 de la lista viva, cerrado)

**El problema** (auditoría del 5-oct, punto 5) ✗: `parar` se llama **en cada tick** mientras un goal de la aldea está
aparcado trabajando, así que la traza va **limitada a una línea cada 2 s** (`VillageManager` **L6485-6487**) — si no,
inunda el registro. Pero así **no servía para medir el baile fino**: entre dos líneas puede haber decenas de paradas y
solo se veía una.

**LA DECISIÓN (la robusta, y se dice por qué)**: **no se quita el límite** —el ruido es real y el registro es la
herramienta de todo el proyecto— y **se le pone contador a la línea**. Cada llamada suma en los datos del aldeano (una
por tick, por el corte de I208) y la línea, que sigue saliendo una cada 2 s, dice **`paradas=N (con faena=M)`** y
reinicia la cuenta (`VillageManager` **L6475-6481** para el contador y **L6501-6512** para la línea). Así se conservan
las dos cosas: el registro limpio y el ritmo de verdad.

**MEDIDO** ✓ (corrida **182**, `-Conservar`, 3 minutos, mundo del jugador):
- líneas `PARAR`: **91** (una cada 2 s, el límite sigue en pie ✓);
- **paradas contadas: 1790** ✓✓ — o sea que la métrica anterior estaba **ciega al ~95 %** del baile ✗ (se veían 91 de
  1790);
- y de esas 1790, **1781 fueron con faena del mod en marcha** (el **99,5 %**): el aparcado ocurre casi siempre mientras
  el aldeano trabaja, que es justo lo que la auditoría quería poder medir ✓.

Con esto, la pregunta «¿por qué uno con ruta de 23 nodos recorre medio bloque en 9 segundos?» ya tiene el número que le
faltaba (paradas por ventana de 2 s), en vez de una línea de cada cuarenta.

### I245 · EL COMPOSTERO: UN ARREGLO DE COHERENCIA **RETIRADO** (no medido), Y LOS REGISTROS NO SON ARCHIVO

Se fue a cerrar el cabo de **I162** (el compostero: «la limpieza tiene que actuar **9-23 veces por corrida**, o sea que
algo vuelve a colocar un compostero un bloque alto»). Estado **honesto** de lo que pasó, porque el intento **se retiró** ✗:

**1 · SÍ HAY UNA INCOHERENCIA DE VERDAD EN EL CÓDIGO** ✓ (leída, con sus líneas):
- `VillageGenerator.composteroDelBancal` (**L8275**) **coloca** el compostero en `max(nivel, suelo local)`.
- `VillageGenerator.asentarLosComposterosALaCota` (**L8365-8390**, el arreglo de I163) lo **baja** a `nivel` a secas.
- Y **los dos corren en el latido** (10 s): el que coloca lo sube y el que asienta lo baja. Eso es una pelea real ✗.

**2 · EL ARREGLO SE PROBÓ Y SE RETIRÓ** ✗ (regla de la casa: *lo que no mejora la media se retira y se dice*). Lo que
se probó: que el que asienta usara **el mismo objetivo** que el que coloca (`max(nivel, suelo local)`), de modo que solo
corrigiera lo que está por encima de los dos (el caso que arregló I163: un compostero flotando). **Compilaba y el lint
pasaba, pero NO SE PUDO MEDIR** ✗: para eso hacía falta el «antes» (cuántas veces salía esa traza) y **no existe**.

**3 · Y AQUÍ ESTÁ LA LECCIÓN, que vale para todo el proyecto** ✗: se fue a buscar el «antes» en los registros
`build/rapida-101.log … rapida-104.log` (las corridas que cita I162)… y **esos ficheros ya no son aquellos**: la 101 es
una escena del **PORTÓN** (`[Arnes] PORTON: prueba montada…`), no del compostero. **Los nombres `build/rapida-N.log` se
REUTILIZAN** (cada tanda escribe el suyo encima), así que **no son archivo**: lo único que guarda el «antes» es **lo que
el acta escribe con su número** (I162: `0 · 11 · 9 · 23`), y sin la traza exacta no se puede repetir la medida ✗.
Lo que sí apareció en esos ficheros, por curiosidad y con la cautela de que eran otras escenas: la traza más repetida de
todas era `muro reconstruido al nivel del pueblo` (**3203 veces** en una corrida ✗), y en una corrida de hoy (181) esa
traza sale **0** veces ✓.

**4 · LO QUE HACE FALTA PARA CERRAR I162, dicho con precisión** (es el siguiente paso, y no se toca a ciegas):
1. **Identificar la traza** que I162 contó 9-23 veces en la corrida del 30-sep (revisar el texto de I162 y el código del
   latido: el asentado del compostero, `composteroDelBancal` y la limpieza de bloques fuera de sitio).
2. **Montar una escena que la cuente** en el mundo del arnés (que ES copia del guardado del jugador, así que tiene el
   caso de verdad) y **medir el antes** con esa traza (p. ej. 9-23 por corrida).
3. **Solo entonces** aplicar el arreglo de coherencia de arriba (o el que diga la medida) y **volver a contar**: el
   número tiene que bajar a ~0. Si no baja, se retira y se dice.
Y el dato que ya está montado y sirve de juez: el arnés imprime `bancalN=…/compostero:SI/NO`
(`GuardHarness.vigilarLaHuerta`), y en las corridas del compostero salía **`NO`** ✗ → tiene que pasar a **`SI`**.

### I244 · EL AVISO DE LA BARRACA Y EL DATO DE LA MONTAÑA (dos cabos de la lista viva, cerrados)

Los dos primeros puntos del orden que se propuso al jugador: el **8** (el aviso cosmético del registro) y el **5** (el
dato de control de la montaña que no marcaba).

**8 · EL AVISO DECÍA UN TRAZADO FALSO** ✗. `VillageGenerator` escribía **siempre** «(dos pisos: sala de armas abajo y 8
camas arriba)», y con **`BARRACA_PISO2 = 0`** (el trazado de **un piso** que pidió el jugador, I121/I123) eso es falso:
**el registro mentía** ✓. **ARREGLO** (`VillageGenerator.java` L1397-1403): el aviso se compone según el trazado de
verdad (`BARRACA_PISO2 > 0` → dos pisos; si no → «un piso: sala de armas y 8 camas»). Es texto: se ve **al construir la
barraca**, o sea en una **aldea nueva** (la receta de dos tandas: `-MundoNuevo` y luego `-Conservar`); en las corridas de
hoy, con el pueblo ya construido, ese aviso no se escribe.

**5 · EL DATO DE LA MONTAÑA MIRABA UNA CELDA SUELTA** ✗. `celdas del anillo abiertas` guardaba **una celda fija por
columna** (la `base+1`) y marcaba **0 aunque el monstruo estuviera taladrando** (medido en I243, corrida 178), porque el
taladro va a **la altura del suelo del monstruo**, no a `base+1`. **ARREGLO** (`GuardHarness`, `medirLaMontana`): se
guarda **la base de cada columna** y una columna cuenta como **abierta si CUALQUIER celda de su altura** dejó de ser
piedra; la etiqueta pasa a ser **`columnas del anillo abiertas`** ✓ (lo que de verdad se cuenta).

**Y AL MEDIRLO SALIERON DOS FALLOS MÁS DE LA ESCENA** ✗ (los dos, medidos):
1. **Corrida 179**: el asaltante nació en una hondonada (`y=63` con el pueblo a `66`), se cayó a una **cueva** y pasó
   **por debajo** del anillo — de **r=80 a r=19 sin picar un bloque** (`columnas abiertas=0`) ✗.
2. **Corrida 180** (ya con el anillo bajando a `min(base, suelo)−3` = **59**): volvió a colarse por la cueva hasta
   **y=41** y llegó al centro (`columnas abiertas=0`). Cruzar por una cueva es **legítimo** en el juego, pero para medir
   el **taladro de frente** el anillo tiene que ser el obstáculo.
   **ARREGLO**: el anillo es **macizo hasta `cota − 30`** (`y=36` con la cota 66), o sea por debajo de las cuevas de esa
   zona ✓.

**MEDIDO, YA CON EL DATO Y LA ESCENA BUENOS** ✓ (corrida **181**, `-Conservar`, anillo de 3 de grueso a r=70 y el
asaltante fuera a r=80):
- el dato pasa de **`0/4320`** (con el monstruo taladrando, I243) a **`8/4320` columnas abiertas** ✓ — el número cuadra
  con el túnel que se ve en la traza (**21 `pica`** de ese asaltante, `#422`);
- y el asaltante **atraviesa** el anillo (llega a **r=0** a los ~90 s) ✓, que es lo que ya se midió en I240.

### I243 · LA SEGUNDA MARCHA RECARGA EL TALADRO **Y** LA MONTAÑA SE APOYA EN EL TERRENO (un fallo de la escena)

Cierra la última casilla de I241 («¿se recarga el tope de 40?») y arregla un fallo de la **escena** que salió al medirlo.

**1) LA RECARGA, MEDIDA** ✓. En la escena de la montaña, a los **t=1680** se le **vuelve a asignar centro** al mismo
asaltante (`setGoToCenterActive(true)`, que es lo que hace una ola nueva y llama a `recargarTunel()`) y se lee **el
contador que va en la propia traza** (`le quedan N de tunel`), que es el número limpio — los `pica` incluyen también los
del `BreakBlockGoal`, que **no gastan presupuesto**. Con la corrida de control (**tope bajado a 5**, que es la única
forma de agotarlo dentro del banco de 3 minutos) el contador de la corrida **177** hace:

```
5 5 5 … 5 4 4 3 2 2 1        ← se agota la primera marcha
5 4 3 2 1                    ← SEGUNDA MARCHA: el tope VUELVE a 5 y sigue taladrando
```

O sea: **el tope se recarga con cada centro que se le asigna** ✓, tal como estaba leído en el código (`L199`), y el
monstruo **vuelve a taladrar** ✓. (Después se devolvió el tope a **40**, que es lo que va al jugador.)

**2) LA ESCENA ESTABA MAL: el anillo se podía quedar ENTERRADO** ✗. El anillo se levantaba desde la **cota de la aldea**
(66) hasta la cota+9 (75), pero en el mundo conservado **el terreno a esa distancia está a y=76..79**: en la corrida
**176** el anillo quedó **bajo el suelo** y el asaltante lo pasó **andando por encima** — de **r=95 a r=66 en 40 s con
solo 3 celdas abiertas** ✗, o sea que lo que se estaba midiendo no era una montaña. **ARREGLO** (`GuardHarness`,
`medirLaMontana`): **cada columna del anillo se apoya en SU terreno**
(`getHeight(MOTION_BLOCKING)`), que es lo que hace que la montaña esté donde se ve.

**3) Y LA MONTAÑA GRUESA, VUELTA A MEDIR CON LA ESCENA BUENA** ✓ (corrida **178**, anillo de **26 de fondo**, tope de
verdad **40**): el asaltante llega a **r=92** y **avanza poco a poco hacia dentro** —**r=92 → 91 → 89 → 88** en 150 s, con
**11 taladros** (el contador va de **40 a 29**)— y **NO la atraviesa**: la montaña **aguanta y la aldea se salva**, que es
lo que pidió el jugador ✓. (Y confirma la conclusión de I240, que se midió con la escena que ahora sabemos que podía
fallar.)

**LO QUE NO VALE DE ESTA ESCENA, dicho claro** ✗: la prueba **`celdas del anillo abiertas`** marca **0** aunque el
monstruo esté taladrando, porque mira **una celda fija por columna** (la base+1) y el taladro va a la altura del suelo
del monstruo; lo que sí dice la verdad es **su radio** (r=92→88) y **el contador de la traza** (40→29). Queda apuntado
para arreglarlo (mirar la columna entera, no una celda).

### I242 · CAVAR POR DEBAJO **OBLIGA A SALIR**: EL ESCALÓN TAMBIÉN UN BLOQUE MÁS ARRIBA

**La regla del jugador** (9-oct-2026): *«a ver, si cavan por debajo pero después hacen algo para salir a la superficie,
obligatorio, está bien. Pero si no, mejor que se queden sólo cavando cuando sea montaña o algo que los bloquee»*.

**Y NO SE CUMPLÍA SIEMPRE, medido** ✗: en la corrida **154**, el asaltante **#0** acabó **ocho bloques por debajo del
suelo** (el foso de la escena cava siete) y **clavado en la misma celda OCHO volcados seguidos**, con el `BreakBlockGoal`
y el `TraverseGoal` corriendo, el pico en la mano y **sin poder trepar**: se había cavado un pozo y se quedaba en el
fondo. La herramienta que lo destapó es nueva y está versionada (`tools/arnes/vuelven_a_la_superficie.py`): lee los
volcados por asaltante, separa *estar en el foso* (hasta 7 de hondo) de **estar bajo tierra** (más de 7) y dice si
después se le vio en la superficie.

**LA CAUSA, leída en el código**: para **colocar** el escalón, `apilarBloqueParaSubir` (**L730**) pedía que la celda de
delante, **a la altura de los pies**, estuviera vacía **y con suelo firme debajo**. En el fondo de un pozo esa celda es
**la pared del propio pozo** (sólida) → no se podía colocar; y el recurso siguiente (`breakStepAheadHacia`, **L775**) era
**picar**, que además **gasta el presupuesto de escalones** (`apilarRestante`, 8): tras ocho envites de pico, el monstruo
**ni lo intentaba** ✗. O sea: se cavaba hacia abajo y se le gastaba el presupuesto con el que tenía que subir.

**ARREGLO** (`AggressiveZombieEntity`, **L758-772** y el nuevo `ponerEscalon`, **L790**): el escalón se intenta **a la
altura de los pies** y, si esa celda está ocupada (una pared, o **el pozo que él mismo ha cavado**), **un bloque más
arriba**: desde el fondo del pozo eso es un bloque al que **saltar**, y repitiendo **sale a la superficie** ✓.

**MEDIDO ANTES Y DESPUÉS** (misma escena `MEDIR_OLA_CON_FOSO`, mundo conservado): **antes**, 1 de cada 4 corridas
acababa con un asaltante **bajo el suelo** (154: fondo **8** bloques, clavado); **después** (corridas **173, 174 y 175**,
**8 asaltantes cada una = 24 casos**), **el fondo máximo fue 6 bloques** —o sea *dentro* del foso, que cava 7— y
**ninguno quedó bajo tierra** ✓. Y la escalera **sube**: **103** líneas `ESCALON` en la 173 (antes 50-76) y el puente
sigue tendiéndose (**10**) ✓. (Es una muestra pequeña y se dice: lo medido es «nadie acaba por debajo», no «todo el que
baja vuelve».)

### I241 · EL TOPE DEL TALADRO, MEDIDO: 40 BLOQUES POR MARCHA Y, CUANDO SE AGOTA, EL ASALTANTE SE QUEDA

Venía del cabo suelto de I240: *«no se puede aislar el tope de 40 bloques porque las líneas `[Siege]` no dicen qué
asaltante pica»*. Se arregló **el instrumento** y se midió.

**1) EL IDENTIFICADOR DEL ASALTANTE EN LAS CINCO TRAZAS DEL ASEDIO** ✓ (`AggressiveZombieEntity`: `pica` **L345**,
`TALADRAR` **L396**, `PONER UN PUENTE` **L649**, `pone un ESCALON` **L767** y `CAVA hacia abajo` **L872**), con
`getId()`: `[Siege] asaltante #266 de la aldea -1 pica Block{minecraft:stone} en …`. Y el arnés, en la escena de la
montaña, **dice qué identificador lleva su asaltante** (`[Arnes] MONTANA: el asaltante de esta escena es el #…`).
**Medido que hacía falta**: en la corrida 171, el asaltante de la escena (**#266**, **49** líneas) se separa del que
traía el asedio del mundo (**#106**, **3** líneas) — antes **se contaban juntos** y no había forma de saber de quién era
cada bloque ✗.

**2) EL TOPE, AHORA SÍ MEDIDO** ✓. Primero se midió **el ritmo**: con el tope de verdad (**40**, `TUNEL_PRESUPUESTO`
**L103**), el asaltante de la montaña gruesa picó **38 bloques en ~150 s** (corrida 171) — o sea **~1 bloque cada 4 s**—,
así que **agotar 40 bloques pide 8-10 minutos** y **el banco de 3 minutos no llega** ✗. Por eso se midió con una
**corrida de control con el tope bajado a 5** (y después se devolvió a **40** ✓, que es lo que va al jugador):
- el contador de la traza baja **5 → 0** en **20 bloques** (≈4 bloques por envite, porque cada taladro rompe el de
  delante y a veces uno más y el de encima),
- y **a partir de ahí el asaltante SE QUEDA**: el anillo se queda clavado en **5 celdas abiertas** desde t=1200 hasta el
  final de la corrida (t=3120) y el monstruo **parado en r=91**, sin picar un bloque más ✓.

O sea: **el tope corta el taladro de verdad** y, cuando se agota, **el que se queda es el asaltante**: una montaña de más
de 40 bloques **aguanta y la aldea se salva**, que es exactamente lo que pidió el jugador ✓.

**¿Y SE RECARGA?** Leído en el código: **sí, con cada centro que se le asigna** —
`setGoToCenterActive(true)` (**L199**) llama a `recargarTunel()` (*«siempre que se asigne centro, el asedio arranca activo
y con presupuesto de túnel nuevo»*), y quien asigna centro es una **horda nueva** (`HordeManager`) o el arranque de la
marcha: o sea, **cada ola vuelve con 40 bloques** ✓. **Lo que NO está medido** ✗ es una **segunda ola contra la misma
montaña** (que volvería a taladrar 40): está leído, no medido.

> ✅ **CERRADO (comprobado el 9-oct-2026)**: la **segunda marcha también se midió**: al volver a asignarle centro al asaltante el contador del túnel **vuelve a su tope** y sigue taladrando (I243, corrida 177: `5 → 1` y otra vez `5`). Se deja la nota porque cuenta el camino, pero no es trabajo pendiente.

### I240 · LA MONTAÑA: EL TÚNEL DE FRENTE **SÍ** CUMPLE LO QUE PIDIÓ EL JUGADOR (y un cambio mío que sobraba)

**La pregunta del jugador** (9-oct-2026): *«lo del túnel se pensó para cuando hay una montaña entre el asediador y la
villa: el asediador, en vez de rodear (por si es demasiado grande la circunferencia), pueda mejor cavar de frente hasta
llegar a la aldea. Si la aldea está por encima, puede hacer una escalera y atravesar abismos o brechas grandes. ¿Esto se
cumple así como está ahorita?»*.

**EL DISEÑO, leído en el código, es exactamente ese** ✓: la **marcha** al centro (`MoveToVillageCenterGoal`, **L1841**)
intenta primero el **rodeo** —le sube al buscador de caminos **6× el presupuesto de nodos** (`RODEO_MULTIPLIER`, **L1752**,
*«es lo que le permite RODEAR una montaña en vez de rendirse»*)— y, si el monstruo **no se mueve**, primero **puente** y
después **taladro de frente** (`breakBlockTowards`, **L353**, un bloque cada **2 s** y **40 bloques** por marcha,
`TUNEL_PRESUPUESTO` **L103**). La **escalera** la elige `TraverseGoal` cuando el objetivo está **arriba**
(`apilarBloqueParaSubir`, **L726**) y el **puente** cuando hay un **agujero delante** (`puentearHacia`, **L604**).

**LO MEDIDO, con la escena de la montaña** (`MEDIR_MONTANA`, en el arnés): un **anillo de piedra CERRADO** a r=70 (3 de
grueso, 9 de alto, **4320 celdas de prueba**) —o sea, imposible de rodear— y el asaltante **fuera, a r=80 y SIN objetivo**,
marchando al centro.

| | corrida **169** (el código de verdad) ✓ |
|---|---|
| ¿anda hasta la montaña? | **sí**: de r=80 a r=73 en **9 s** (el buscador traza una ruta *hasta donde llega*) |
| ¿taladra? | **sí**: `TALADRAR` (la línea del primer bloque), y el anillo pasa de **0 a 6 celdas abiertas** a los 48 s y a **15** a los 72 s |
| ¿llega? | **sí**: a los **72 s** está en **r=63**, o sea **ha atravesado el anillo** y está en el muro del pueblo; después **muere peleando con la milicia** (el testigo lo delata: `borrado=SI` con la vida a 0) ✓ |

Y las otras dos, ya medidas antes, también se cumplen ✓: el **puente** cruza el foso de 4 de ancho y 7 de hondo (**8 de
8**, I236) y la **escalera** coloca escalones y sube a un objetivo en el aire (**65-76** líneas `escalon`, I238).

**UN CAMBIO MÍO QUE SOBRABA, MEDIDO Y RETIRADO** ✗. Con el primer resultado (que era del instrumento, ver abajo) me
pareció que el asaltante se quedaba plantado a distancia porque la marcha no caminaba hacia el obstáculo, y le puse un
**«paseo a pasos cortos»** (apuntar el buscador a una celda cercana cuando no hay ruta). **Corrida de control (169, con
ese cambio APAGADO)**: el asaltante **también** llega y taladra, y **antes** (r=63 a los 72 s, 15 celdas). Corrida 168 (con
el cambio puesto): r=63 a los **96 s** y **12** celdas. O sea: **el cambio no mejoraba nada y además retrasaba** → **se
retira** ✓ (regla de la casa: *lo que no mejora la media se retira y se dice*). Queda aquí escrito para que nadie lo
vuelva a «arreglar».

**Y LA LECCIÓN DEL INSTRUMENTO, que costó CUATRO corridas** ✗: las corridas **164-167 no valen** (y no se usan como
medida) porque el **barrido de monstruos del arnés borraba al asaltante cada segundo** — `MEDIR_MONTANA` no estaba en su
lista de excepciones, exactamente el mismo fallo que dejó sin valor la escena del nado (I235)—. Lo que se veía era un
monstruo **congelado** (misma celda 12 volcados seguidos, `pica Block = 1`, que era de otro). Arreglado: `!MEDIR_MONTANA`
en el candado (**L372**) y **prueba en cada volcado** (`borrado=SI/NO`, `vivo=SI/NO`), con el aviso en voz alta. Y el
esa prueba quedó **afinada**: `isRemoved()` también es verdad cuando lo **matan**, así que el aviso del instrumento solo
sale si además **le queda vida** (si no, murió peleando).

**Y LA MONTAÑA GRUESA SÍ AGUANTA** ✓ (corrida 170, la segunda variante de la misma escena: anillo **cerrado** de
**26 de fondo** —r=66..91, **37 440 celdas de prueba**— y el asaltante fuera, a r=95). Medido: **NO la atraviesa** — en
**156 s** avanza de **r=92 a r=86** y abre **29 de 37 440 celdas** (una celda cada 20-30 s), con el taladro y 18 cavadas
debajo—, que es exactamente lo que el jugador quería (*«una montaña grande aguanta y la aldea se salva»*) ✓. Comparado con
la fina: **3 de fondo → atravesada en 72 s**; **26 de fondo → sin atravesar en 156 s**.

**LO QUE NO SE PUEDE AISLAR, y es del instrumento** ✗: las líneas del mod `[Siege] … pica Block{…}` **no dicen qué
asaltante** pica (todas salen con la misma aldea), así que en una corrida con más atacantes del mundo **no se puede
contar los bloques que lleva ESE monstruo** y, por tanto, **no se ha medido el agotamiento exacto del tope de 40 bloques
por marcha** (que sigue leído en el código: `TUNEL_PRESUPUESTO`, **L103**). Para medirlo haría falta que la traza llevara
el identificador del asaltante (o un contador por monstruo en el arnés).

> ⚠️ **YA ESTÁ HECHO Y MEDIDO (9-oct-2026)**: es lo que cerró **I241** — las cinco trazas del asedio llevan ya
> `asaltante #<id>` ✓ (y el arnés dice cuál es el suyo), el tope se midió con la corrida de control (contador `5 → 0` en
> 20 bloques y el asaltante **se queda**) ✓ y la **recarga** con la segunda marcha (**I243**) ✓. Esta nota se deja por el
> camino que cuenta, **no como trabajo pendiente** ✗.

### I239 · EL ROMPER Y EL PUENTE DEJAN DE PELEARSE: **LA OBRA DEL ASEDIO NO SE PICA**

El otro defecto que salió en la foto de I236: **el `BreakBlockGoal` destruía los tablones que tendía el puente del
`TraverseGoal`**. Medido entonces: de los bloques que picaban los ocho asaltantes, **26-36 eran `cobblestone` justo en el
anillo del foso** (r=8..11), o sea **los tablones que acababan de tender** (corrida 158: 26; 159: 36 — y en esa misma
corrida el puente se tendía 13 veces, así que **se destruía más de lo que construía**) ✗.

**EL ARREGLO, EN TRES PASOS, Y LOS TRES MEDIDOS** (porque los dos primeros **no bastaron**, y eso también queda dicho):

1. **Un bloque con AIRE DEBAJO no se pica** (`BreakBlockGoal.blockingBlockAhead`, **L1534**): un bloque a la altura de
   los pies con el vacío debajo **es un tablón del puente** (`puentearHacia` los tiende así, sobre el agujero), no
   terreno que estorbe. Medido: **26** tablones rotos (corrida 160).
2. **La lista de tablones, POR MONSTRUO** (`esTablonDelAsalto`, y el puente los anota al tenderlos,
   `puentearHacia` **L640**): hacía falta porque el puente **sube un bloque por tablón**, así que del segundo en
   adelante **sí tienen suelo debajo** (el tablón anterior) y la regla del aire no los cubría. Medido: **21** (161).
3. **La lista pasa a ser COMPARTIDA por todo el asedio** (`TABLONES_DEL_ASALTO`, **L678**, con tope de 512) y el veto se
   pone **en la única puerta que rompe**, `breakBlockAt` (**L326**), para que valga para los **tres** caminos que pican:
   el romper, el abridor de huecos (`breakStepAheadHacia`, **L783**) y el **taladro del túnel**. Los dos primeros no
   bastaban porque **los otros siete monstruos** pisaban y picaban los tablones ajenos. Medido: **15** (162) y **4** (163).

**MEDIDO ANTES Y DESPUÉS** (misma escena, mundo conservado, tablones rotos contados en las vueltas 1 y 2, donde el foso
es un agujero y **cualquier adoquín del anillo es un tablón**):

| | antes (158/159) | paso 1 (160) | paso 2 (161) | paso 3, compartida (162) | **paso 3 + puerta (163)** |
|---|---|---|---|---|---|
| **tablones rotos** | 26 / 36 | 26 | 21 | 15 | **4** ✓ |
| **puentes tendidos** | 10 / 13 | 14 | 12 | 11 | **16** ✓ |
| **escalones** | 0 / 65 | 69 | 62 | 50 | **76** ✓ |

O sea: **el asedio construye más y se destruye menos** — el puente ya no se cae solo y la escalera sigue subiendo (I238).
Lo que queda (4) son casos de la cascada de `breakBlock` (que abre también la celda de encima) y no se ha perseguido
más: **de 26-36 a 4 es el defecto arreglado**, y apurarlo no cambiaba ninguna medida.

### I238 · LA ESCALERA DE BLOQUES: **COLOCAR ANTES DE PICAR** (el arreglo que la hace existir)

Viene de I236, donde quedó medido que `apilarBloqueParaSubir` **no colocaba el escalón NUNCA** (0 en cinco corridas).
La causa estaba en su propia primera línea de acción: **picaba antes de colocar** —`breakStepAheadHacia(hacia, true)`, y
con `conEscalon = true` esa llamada **también pica el suelo de delante**— y **se salía con `true` en cuanto picaba
algo**, así que la rama que **coloca** el bloque era **inalcanzable** en cualquier suelo rompible (o sea, siempre).
Medido entonces: **0 escalones y 266 `pica`**, casi todos `stone` de la propia plancha (cavaba el suelo en vez de
subir), con el objetivo arriba sobre suelo llano y los asaltantes **debajo** de él.

**ARREGLO (una vuelta de tuerca al orden, `AggressiveZombieEntity.apilarBloqueParaSubir`, L692)**: dentro del bucle de
la columna de delante (a 1 y a 2 bloques), **primero se intenta COLOCAR el escalón** (L719-733: celda vacía, aire
encima, **suelo firme debajo** y fuera de la aldea, con su traza `pone un ESCALON`) y **solo si no se puede** se abre el
hueco picando como antes (**L737**). Es el orden que dice el nombre del goal y lo que pidió el jugador (*«no deben dudar
tanto en usar escalera, túnel o puente»*): **subir apilando un bloque**, no cavar el suelo.

**MEDIDO ANTES Y DESPUÉS** (misma escena, mundo conservado, `-Conservar`):

| | antes (corridas 151-158) | después (corrida 159) |
|---|---|---|
| **`pone un ESCALON`** | **0** ✗ | **65** ✓ |
| **`PONER UN PUENTE`** (que no se estropee) | 8-10 | **13** ✓ |
| **vuelta 3** (suelo llano y objetivo en el aire) | cavaban agujeros bajo sus pies (`EN EL FOSO`, y=67..69) | **5 de 8 DENTRO**, con la escalera en pie (30 columnas con obra, altura 4) ✓ |

**LO QUE NO SE CONCLUYE, dicho claro**: los cruces de las vueltas 1 y 2 (cuántos entran al muro) **bailan mucho entre
corridas con el mismo código** —medido: **1 de 8** (153), **7 de 8** (154), **8 de 8** (158)—, así que de esos números
**no se saca nada**; lo que sí queda medido es **la herramienta**: la escalera coloca (65 líneas donde antes no había
ninguna) y el puente sigue tendiéndose (13).

### I237 · LA MILICIA CON GENTE DENTRO: EL REPARTO SE LLENA (4 ESPADACHINES Y 3 ARQUEROS) Y LOS GUARDIAS ENTRENAN

Es el **pendiente 3** de `docs/CONTINUAR.md` (§2.0): *«una aldea con más adultos que puestos (o con crías) para ver el
reparto llenarse y a los guardias entrenar»*. La traza `[Milicia]` es de I217 y escribía bien; lo que faltaba era
**gente**, y en un mundo nuevo no la hay.

**LA ESCENA** (`MEDIR_MILICIA_SOBRANTES`, en `GuardHarness`): pone ella misma **12 adultos SIN OFICIO** (el caso «más
adultos que puestos») y **3 crías** en un corro de radio 9 alrededor de la plaza, **buscando la celda de pie en su
columna** (`sueloDeLaColumna`: el fallo de la primera versión de otras escenas fue que nacían encajados en el terreno), y
deja correr **el latido del pueblo de verdad** (`manageNearby`), que es quien reparte. Cada 10 s vuelca el censo y una
línea por guardia con **nivel, matanzas, ticks de entrenamiento y el arma de la mano**.

**LO PRIMERO QUE SALIÓ MAL, Y ERA GORDO** ✗ (corrida 155, mundo nuevo): **27 aldeanos y `guardias=0` los tres minutos**,
y **ni una sola línea `[Milicia]`**. La causa está en el mod y es una regla, no un fallo: el reparto vive en
`VillageManager.tickVillageLife` (**L2283**), y esa función **solo corre con la aldea EN PAZ** —
`manageNearby` **L1040**: `!isUnderAttack`—; y **una aldea nueva nace con su asedio inicial**, que con un jugador de pega
**no se resuelve nunca**: `VillageManager.start` (**L1375**) le registra un `VillageDefense` (L1409) y el reloj se queda
**EN PAUSA** («el jugador que la defiende NO esta conectado», medido en el registro). O sea: **con el pueblo en asedio,
la milicia no existe** ✓ (y eso vale también para la partida del jugador: mientras no gane el asedio inicial, no hay
guardia).

**EL ARREGLO ES DEL INSTRUMENTO** (`GuardHarness.preparar`): **si la aldea YA está construida** (segunda visita al mundo
conservado), el asedio se da **por resuelto antes** de que el jugador de pega la descubra
(`VillageSavedData.markSiegeResolved`, **L341**): `start` se sale por su propia guarda (**L1398**) y la aldea queda en
paz, que es cuando reparte. En la **primera** visita (aldea sin generar) no se toca nada — si no, la aldea no se
construiría. **LA RECETA, para las dos corridas**: primero `tanda-rapida.ps1 N -MundoNuevo` (se construye la aldea) y
después `tanda-rapida.ps1 N+1 N+2 -Conservar` (mundo conservado: la aldea ya está en pie y en paz).

**Y LO MEDIDO** (corridas 156 y 157, mundo conservado):

```
[Milicia] aldea 0: 4 espadachin(es) y 3 arquero(s) de 12 sobrante(s) de 27 aldeano(s),
           milicia hasta 7 | alistados DE VERDAD: 7 (4 espadachin(es), 3 arquero(s))
[Milicia] aldea 0: 4 espadachin(es) y 3 arquero(s) de 24 sobrante(s) de 42 aldeano(s), … 7 (4, 3)
```

- **El reparto se llena** ✓: **4 espadachines y 3 arqueros** (el tope `MILICIA_MAX` = 7), y **los dos números cuadran**
  (lo que el bucle cree alistar y la marca de verdad: `alistados DE VERDAD: 7`).
- **Las crías no se alistan** ✓: el censo da `aldeanos=42 (adultos=36, crias=6)` y **7 guardias** en **todas** las
  muestras: los 6 bebés nunca entran en la milicia (`puedeSerGuardia` = `!isBaby()`).
- **Y ENTRENAN** ✓: la marca `entrenado` sube de **0 a 713/724/777 ticks** (unos 36 s de entrenamiento) y en
  **91 de 105** líneas de guardia va por encima de 0; las etiquetas pasan de `Yendo a entrenar` a `Patrullando la
  aldea/arboleda` ✓.
- **Y SE ARMAN** ✓: al principio los siete van **con las manos vacías** (`arma=minecraft:air`) y al final hay
  `arma=minecraft:bow` y la etiqueta `Cogio 16 flechas del almacen` (la cadena del almacén funciona).
- (El nivel sigue en `nv=1`: subir de nivel pide **matanzas**, y esta escena no siembra pelea — eso es `MEDIR_MILICIA`,
  I62, y ya está medido.)

**Y DE PROPINA, EL MUNDO CONSERVADO SIRVE** ✓: los contadores de trabajo de la tanda pasan de **todo a cero** (lo que
salian dando las corridas sobre un mundo sin aldea) a **granja 2, ganado 3, pescador 4, herrería 60, cocina 11,
minero 87 y guardia 105**: la receta de arriba deja un pueblo **vivo** para medir, sin tocar `run\saves`.

### I236 · LA OLA CON EL MURO ENTERO Y UN FOSO DELANTE: EL PUENTE SÍ, LA ESCALERA NO (Y ENTRAN POR DEBAJO)

Es la mitad que quedaba del **pendiente 2** de `docs/CONTINUAR.md` (§2.0): *«una escena donde el muro esté entero y sin
huecos y con un foso delante, para que la única salida sea el puente o el escalón»*. Escena nueva en el arnés
(`MEDIR_OLA_CON_FOSO`, **`GuardHarness.java` L3514** y siguientes, con **tres vueltas** en la misma corrida): **plancha de
piedra** de 29×29 a **84 bloques del centro del pueblo** (fuera del disco de la aldea), **muro entero y sin huecos**
(anillo de radio **7**, dos de grueso y **3 de alto**: dos troncos y adoquín, **68 troncos** de base), **foso de 4 de
ancho** (r=8..11) y **7 de hondo** justo delante, **objetivo dentro del muro** y **ocho asaltantes** repartidos cada 45°
**fuera del foso** (r=12). Vuelta 1: objetivo **a la misma altura** (le toca al puente). Vuelta 2 (t=1200): se rehace el
foso y el objetivo se **sube 4 bloques**. Vuelta 3 (t=2000): **foso relleno, muro quitado y el objetivo en el aire**
(5 por encima), que es el caso que le toca a la escalera.

**DOS FALLOS DEL INSTRUMENTO, MEDIDOS, ANTES DE QUE LA ESCENA MIDIERA NADA** (corridas 151 y 152: **0 tablones, 0
escalones y 0 brecha** en 90 s, con `TraverseGoal` corriendo en todos los volcados):

1. **El disco de la aldea se mide desde el `villageCenter` DEL PROPIO MONSTRUO**, y la escena se lo puso **en su propio
   centro** (`AggressiveZombieEntity.dentroDelDiscoDeLaAldea`, **L461**, y `dentroDeLaAldea`, **L444**, los dos contra
   `villageCenter`): con eso el foso y el muro caían «dentro de la aldea» y las dos herramientas **se negaban a colocar
   un solo bloque** (`puentearHacia` **L617**, `apilarBloqueParaSubir` **L729**). **ARREGLO** (`GuardHarness`,
   `colocarLaOlaDelFoso`): el centro del monstruo va al **pueblo de verdad** (`CENTRO`), no a la escena ✓.
2. **Faltaba la ALTURA en la traza**: la corrida 151 no decía la Y de cada asaltante y no se sabía si estaban en el
   fondo del foso o en el borde. La línea por asaltante (`EN EL FOSO` / `en la plancha`) es la que contestó eso ✓.

**Y LO MEDIDO, CON LAS DOS CORRIDAS BUENAS** (153 y 154, mundos nuevos generados con `-MundoNuevo`, suelos a y=64 y
y=70):

| | vuelta 1 (objetivo al mismo nivel) | vuelta 2 (objetivo 4 arriba) |
|---|---|---|
| **puente** (`PONER UN PUENTE`, una línea por asaltante) | **8 de 8** lo tienden ✓ | **8 de 8** ✓ |
| **obra sobre el foso** | 10-12 columnas, altura 1 | hasta **40 columnas, altura 5** (el puente sube **un bloque por tablón**) |
| **dentro del muro** | **7 de 8** a los 21 s (corrida 154; 1 de 8 en la 153) | **4 de 8** |
| **escalera** (`pone un ESCALON`) | **0** ✗ | **0** ✗ |
| **túnel** (`CAVA hacia abajo`) | 34-56 | — |
| **muro** | **68 de 68 troncos de base en pie**: no lo pican, **pasan por debajo** (125 piedras picadas justo en r=6..7, o sea el suelo *bajo* el muro, y luego el suelo del patio desde abajo) ✓ |

**LAS TRES CONCLUSIONES, dichas como son**:

1. **EL PUENTE SÍ: medido en una ola** ✓. Los ocho asaltantes tienden tablones sobre el foso (una línea `PONER UN
   PUENTE` cada uno) y **cruzan**: en la corrida 154, **7 de 8 dentro del muro a los 21 s**. Y el puente **sube un bloque
   por tablón** (medido: altura máxima 5 en la vuelta 2), así que un foso de 4 de ancho deja al asaltante **más alto que
   el muro de 3**: el muro se puede **pasar por encima** sin picarlo ni apilar nada.
2. **LA ESCALERA NO: 0 escalones en las cinco corridas** ✗, y **el porqué ya no es una sospecha: es una línea del
   código, medida**. Se le dio su caso en una **vuelta 3** de la misma escena (corrida 158): **foso RELLENO** (suelo
   llano), **muro QUITADO** y el objetivo **EN EL AIRE**, 5 bloques por encima (`fosoSueloY + 6`) — o sea: sin agujero
   que puentear, sin nada que picar delante y el objetivo **arriba**, que es exactamente cuando toca la escalera.
   **Resultado: 0 escalones otra vez** ✗, con los ocho asaltantes **debajo del objetivo** (radios 0..2, y=73 contra un
   objetivo en y=78) y varios **cavando hacia abajo** (`EN EL FOSO`, y=67..69; `CAVA` 6 y **266 `pica`**, casi todos
   `stone` de la propia plancha). **LA CAUSA, en `apilarBloqueParaSubir` (L692)**: antes de **colocar** el escalón, el
   goal llama a `breakStepAheadHacia(hacia, true)` (**L716**) y **se sale con `true` en cuanto pica algo**
   (L717-720); y con `conEscalon = true` esa llamada **pica también el suelo de delante, a la altura de los pies y uno
   por debajo** (**L778-786**). En cualquier suelo rompible —o sea, **siempre**— lo que hace es **cavar el suelo de
   delante y salir sin apilar nada**: la rama que **coloca** el bloque (**L724-738**) queda, en la práctica,
   **inalcanzable**. **NO SE HA TOCADO NADA** ✗: el arreglo (colocar antes de picar, o no picar el suelo de delante
   cuando lo que se quiere es apilar) es un cambio de comportamiento del asaltante y **lo decide el jugador**.
3. **Y LOS QUE ENTRAN, ENTRAN POR DEBAJO** ✓: con el foso delante y el muro entero, el camino que encuentran es el
   **túnel** (`CAVA hacia abajo`, 34-56 veces) **bajo el muro** (125 piedras picadas justo en r=6..7, que es el suelo
   bajo sus cimientos) y salen al patio desde abajo. El muro **no lo pican**: los 68 troncos de base quedan en pie.

**UN DEFECTO QUE SALE EN LA FOTO** ✗: el **romper y el puente se pelean**. De los bloques que pican, **45-62 son
`cobblestone`** y están **en r=10..11**, o sea **los tablones que ellos mismos acaban de tender**: el `BreakBlockGoal`
(«no avanzo → pico lo de delante», **L1444**) destruye el puente del `TraverseGoal`. Queda escrito como hallazgo; **no se
ha tocado nada** (no es lo que pedía el pendiente y hay que decidir con el jugador si se arregla).

### I235 · EL NADO, MEDIDO: EL INSTRUMENTO ERA EL QUE ENCERRABA AL MONSTRUO, Y EL GOAL DE I215 NO ARRANCABA NUNCA

Era el **pendiente 1** de `docs/CONTINUAR.md` (§2.0): *«la escena del nado no mide»*. Se ha medido, y al medirla
salieron **tres cosas**, de las cuales la tercera es un fallo de raíz del mod que **I215 no podía arreglar** porque su
goal **no llegaba a arrancar**.

#### 1) LO PRIMERO QUE ESTABA MAL ERA EL ARNÉS: EL BARRIDO DE MONSTRUOS SE COMÍA AL ASALTANTE (hipótesis mía, falsa)

La conclusión que quedó escrita el 6-oct-2026 («el pozo lo encierra») **era falsa** ✗. En `build/rapida-49.log` los **73
volcados** son **la misma celda** (510, 83, 646), la misma velocidad (**0,012**) y `enAgua=SI` **de principio a fin**, y
el **primer** volcado (t=320) es **exactamente la celda de aparición**: un monstruo que se está moviendo no hace eso. La
causa: el barrido de monstruos de `GuardHarness.onServerTick` (**L369**) corre `ticks % 20 == 0` y **no tenía `MEDIR_AGUA`
en su lista de excepciones**, así que borraba al asaltante en el **primer** barrido (t=320, un segundo después de
aparecer) y lo que se estaba midiendo era **un monstruo congelado** ✓. **ARREGLO**: `MEDIR_AGUA` entra en la lista (**L369**)
y —esto es lo que evita que vuelva a pasar— la traza lleva **prueba**: cada volcado dice `borrado=SI/NO` y `vivo=SI/NO`
y, si el instrumento borra al monstruo, escribe **`EL INSTRUMENTO HA BORRADO AL ASALTANTE … LA MEDIDA NO VALE`**.
Medido después: **`borrado=NO vivo=SI` en los 39 volcados** de la corrida 147 y en las 149 y 150 ✓.

#### 2) Y LO SEGUNDO, TAMBIÉN DEL INSTRUMENTO: LA CHARCA SE JUNTABA CON EL MAR

La escena se montaba a la **cota de la aldea**, y en la copia del guardado de hoy esa cota es **46** porque **el entorno
es mar**: comprobado **celda a celda** en el guardado con `tools/arnes/una_columna.py` (herramienta nueva de esta
ronda), que en el centro del pueblo escribe **`470,36..43 = diorite`, `470,44 = sand`, `470,45..62 = water`,
`470,63.. = air`** — o sea, **agua de la 45 a la 62: mar abierto** donde el arnés busca la aldea. El propio registro lo
dice: `[Village] Aldea en
470,63,646: el muro NO esta a la cota 46 … muro reconstruido al nivel del pueblo 46`, con **`aldeanos=0`** y **0** de
trabajo en la tanda. Con la charca a esa cota, **el agua de la escena y el océano son la misma agua**: la corrida 146
(escena vieja) son **73 volcados** del monstruo **subiendo de y=44 a y=62** y siguiendo hacia el **este** por el mar a
**0,45 bloques/s**, **sin salir del agua ni una vez** ✓ (lo que se medía era el mar, no la charca).
**ARREGLO** (`medirElNado`, **L2999**): la escena se levanta **por encima** del agua/terreno de la zona
(`level.getHeight(MOTION_BLOCKING)`, **L3013**), sobre una **plancha de piedra de 21×21** con la **charca 5×5 de 4 de
calado** y el agua **a ras de la orilla** (sin escalón) y el **objetivo en la propia orilla**, a 8 bloques al oeste
(`AGUA_OBJETIVO`, **L3238**; el jugador de pega deja de devolverse a la plaza en **L408**). Así la escena **no depende del
mundo**: se mide igual en el mar que en tierra ✓.

#### 3) LO GORDO: EL GOAL DEL NADO NO ARRANCABA **NUNCA**, Y NO ERA CULPA DEL AGUA

Con la escena arreglada, la **vuelta 1** (orilla a ras) sale limpia: **sale del agua a los 120 ticks (6,0 s)**, con
**3,4 bloques** andados dentro del agua a **0,57 bloques/s** de media, y en tierra **2,12–2,28 bloques/s**, llegando al
objetivo (8 bloques) a los **240 ticks (12 s)** ✓. Pero para verificar **I215** había que ponerle un **escalón** (una
orilla **levantada un bloque**), y ahí el monstruo se quedaba atascado **20 segundos** dentro del agua… y el **testigo**
dijo lo que faltaba: **`ticks con el goal del nado corriendo = 0`** en las dos vueltas, y **ni un solo `ARRANCA`** ✗.

**LA CAUSA ESTÁ EN EL MOTOR, y se leyó en el código de Mojang** (`GoalSelector.tick` y `WrappedGoal.canBeReplacedBy`,
1.21.1): un goal que no está corriendo **solo entra** si el que tiene el flag puede ser reemplazado por él, y

```java
public boolean canBeReplacedBy(WrappedGoal otro) {
    return this.isInterruptable() && otro.getPriority() < this.getPriority();   // ESTRICTAMENTE MENOR
}
```

El asaltante hereda de `Zombie` el **`ZombieAttackGoal` registrado en la prioridad 2** (`Zombie.registerGoals`), que es
un `MeleeAttackGoal` y pide los flags **MOVE y LOOK**; y `EscapeWaterGoal`, que también pide **MOVE**, estaba **en la 2**
(`AggressiveZombieEntity.registerGoals`, antes **L845**). **Con las dos en 2 y el ataque corriendo, el nado no puede
entrar jamás**: mientras el asaltante tenga objetivo —o sea, **todo el asedio**— el goal del agua era **código muerto**
✓. Y el comentario que había en el propio goal («con MOVE manda él sobre la manada (4) y el ataque (**5**)») partía de un
número equivocado: el ataque del zombi no es el `MeleeAttackGoal` del mod (**L867**, prioridad 5), es el **de vanilla, en
la 2** ✓.

**ARREGLO (una línea)**: `this.goalSelector.addGoal(1, new EscapeWaterGoal(this))` (**L854**). En **1** entra él, y el
ataque (prioridad **mayor**) no puede quitárselo; `FloatGoal`, que también es 1, **solo pide el flag JUMP**, así que no
estorba ✓. Los dos comentarios que decían lo contrario quedan corregidos (**L846-853** y **L1220-1225**).

**MEDIDO ANTES Y DESPUÉS, con la misma escena y la misma corrida de 3 minutos**:

| | goal del nado corriendo | qué pasó en la vuelta del escalón |
|---|---|---|
| **antes** (`rapida-149.log`, prioridad 2) | **0 ticks** en las dos vueltas; la prueba **no vio ni un arranque** | atascado 20 s en el agua; salió **picando la piedra** de la plancha (`[Siege] … pica Block{minecraft:stone}`), no nadando |
| **después** (`rapida-150.log`, prioridad 1) | **arranca 3 veces** (t=892, t=950, t=1896) y **saca al monstruo del agua en 2–4 ticks** cada vez | en la orilla con escalón, cada atasco en el agua lo resuelve el goal; el monstruo acaba llegando al objetivo |

Y la **vuelta 1 no cambia** (0 ticks corriendo también después): con la orilla a ras **no hace falta** el goal, el
asaltante cruza nadando solo ✓ — o sea, el arreglo **no introduce** un goal que pise el camino cuando no toca (I205).

#### LO QUE ESTE INSTRUMENTO DEJA DICHO, Y LO QUE NO

- **La vuelta del escalón mezcla dos cosas** y hay que leerla con cuidado: el asaltante del arnés pica la plancha (su
  `protegidoPorLaAldea` no veta nada: en el registro sale como **`aldea -1`**, el asedio inicial), así que los 74 s de
  esa vuelta incluyen cavar. Lo que mide el asunto es **el goal**: arranca y saca al monstruo del agua **en 2–4 ticks**.
- **La aldea de la copia del guardado no tiene aldeanos** (`aldeanos=0`, 0 avisos de rendición, todos los contadores de
  trabajo a 0). No afecta a esta medida —la escena es autosuficiente—, pero **sí afecta a los pendientes 2 y 3**
  (la ola con muro entero y foso, y la milicia con sobrantes): hace falta una aldea **con gente**. Queda apuntado en
  `docs/CONTINUAR.md` §2.0, para decidirlo con el jugador ✓.

### I215 · EL NADO: SE LE QUITA EL «RENDIRSE» Y EL CASTIGO

**El jugador**: *«cuando están en el agua se quedan ahí y avanzan muy lento»* ✓ → *«deben desplazarse a velocidad normal
y no deben dudar tanto»* ✓. Es el resto del pendiente 3: en I212 se le bajó la **espera** de 40 a 8 ticks ✓; quedaban el
nado y el tope.

**EL DEFECTO, en la cuenta del propio código** ✓ (y esto **no** hay que medirlo en el juego: son ticks escritos):

```java
private static final int MAX_ESCAPE_TICKS = 200;      // 10 s intentando salir del agua
public boolean canContinueToUse() { return … && escapeTicks < MAX_ESCAPE_TICKS; }
public void stop() { retryCooldown = MAX_ESCAPE_TICKS; … }   // y 10 s MÁS sin volver a intentarlo
```

El asaltante en el agua se pasaba **10 segundos** intentándolo y, al rendirse, **otros 10 segundos** con el
`retryCooldown` **sin poder tocar el agua**: **20 segundos** en los que ni avanza ni intenta nada, que es exactamente lo
que el jugador describe ✓. Y el empujón hacia la orilla iba **cada 15 ticks** (0,75 s) ✓.

**ARREGLO** (`AggressiveZombieEntity.EscapeWaterGoal`, **L1162**):
- **NO SE RINDE**: `canContinueToUse` (**L1233**) solo mira que siga en el agua ✓ y `stop()` (**L1254**) ya **no** pone
  castigo ✓. El tope deja de ser un «rendirse» y pasa a ser un **recálculo** (`RECALCULAR_CADA_TICKS`, **L1185**): si en
  10 s no ha salido, vuelve a buscar orilla —por si la que eligió no tenía salida— y **sigue nadando** ✓.
- **A RITMO DE NADO**: el empujón hacia la orilla y hacia arriba pasa de **15 a 6 ticks** (**L1298**) ✓ — 0,3 s en vez
  de 0,75 —, así que avanza a velocidad de crucero en vez de a tirones ✓.
- Y el `retryCooldown` **se retira entero** (era el que producía la segunda mitad de los 20 s) ✓.

**LO QUE NO QUEDÓ MEDIDO, dicho claro** ✗: monté un pozo en el arnés (`MEDIR_AGUA`) para cronometrar la salida y **la

> ⚠️ **YA SE MIDIÓ (comprobado el 9-oct-2026)**: es lo que cerró **I235** — con la prueba del arnés arreglada, el goal
> del nado **arranca 3 veces** y **saca al monstruo del agua en 2-4 ticks** (el pozo estaba bien; el que encerraba al
> monstruo era el **barrido de monstruos del arnés** ✗). Lo de abajo se deja por el camino que cuenta.
escena no vale**: el asaltante queda **flotando en el borde del agua** (navegación apuntando a un punto **fuera** del
pozo, velocidad **0,012**, `enAgua=SI` toda la corrida) y no sale **ni con el arreglo ni sin él** ✓ — o sea que lo que
estaba midiendo era **mi pozo**, no el nado. El instrumento queda anotado para arreglarlo antes de dar el nado por
cerrado: hay que **quitar las paredes** del pozo (o darle una orilla a la que la navegación llegue de verdad) ✓.

**CERRADO Y MEDIDO EN I235 (9-oct-2026)**, y con un hallazgo que este apartado no podía ver: el instrumento estaba mal
por **dos** motivos (el barrido de monstruos del arnés se comía al asaltante, y la charca se juntaba con el mar de la copia
del guardado) y, con la escena ya buena, resultó que **este goal no arrancaba nunca**: `ZombieAttackGoal` (vanilla,
prioridad **2**, flags MOVE+LOOK) le bloqueaba el flag al estar los dos en la **misma** prioridad, así que el arreglo de
aquí era **código muerto** mientras el asaltante tuviera objetivo. Arreglado a la **prioridad 1** y verificado **antes y
después** (0 ticks corriendo → arranca y saca al monstruo del agua en 2–4 ticks): ver **I235** ✓.

### I212 · LOS TRES ATRAVESADORES: ESCALERA DE BLOQUES, TÚNEL Y PUENTE

**El jugador**: *«no deben dudar tanto para ocupar estas herramientas»* ✓, con la aclaración de que tienen que ir a
**velocidad normal** ✓. Y estaba escrito en el acta que **no existían** ✗: buscado en todo `src`, solo había
`EscapeWaterGoal` (**L971**) y `BreakBlockGoal` (**L1147**) — el puente sí estaba escrito
(`AggressiveZombieEntity.puentearHacia`, **L597**) pero **solo lo llamaba la marcha al centro**, y esa
marcha se apaga en cuanto el asaltante tiene un objetivo: en un asedio de verdad **no se usaba nunca** ✓.

**LAS TRES HERRAMIENTAS**, en `AggressiveZombieEntity`, con la forma de los atravesadores que ya había (deciden **en el
mismo tick**, sin tanteos) y a **velocidad normal** (medio segundo por bloque; el puente mantiene su segundo, que es
cruzar un abismo tablón a tablón):

| herramienta | dónde vive | qué hace |
|---|---|---|
| **escalera de bloques** | `apilarBloqueParaSubir` (**L692**) | si el objetivo está **arriba**: abre el hueco de delante (`breakStepAheadHacia`, **L753**) y **apila un escalón** de adoquín debajo de los pies (tope de `APILAR_PRESUPUESTO` = 8 bloques: no se hace una torre al cielo) |
| **túnel** | `cavarHaciaAbajo` (**L807**) | si el objetivo está **abajo** y no hay bajada: cava el bloque de debajo, un bloque cada `CAVAR_ENTRE_BLOQUES` = 10 ticks |
| **puente** | `puentearHacia` (**L597**, ya existía) | si delante hay un hueco de 2 o más: tiende un tablón |

**Y EL GOAL QUE LAS USA** ✓: `TraverseGoal` (**L1551**), registrado en **prioridad 3 sin flags** como `BreakBlockGoal`
(es pasivo: no navega, solo aparta el estorbo, así que no le pisa el camino a nadie — I205), y sirve a **los dos
caminos** del asaltante: el que va a por un objetivo y el que marcha al centro (`objetivoDeLaMarcha`, **L1520**).

**LA HERRAMIENTA SE ELIGE POR SITUACIÓN** ✓ y esto salió de una medida, no del gusto: con el orden fijo
(puente → escalera → túnel) la corrida 36 dio **1 escalón y 12 cavadas**, porque un asaltante con una cueva debajo y su
objetivo abajo **se pasaba la corrida apilando escalones hacia arriba** ✓. Ahora se pregunta primero **por dónde está el
objetivo** —abajo se cava, arriba se escala, y si no, el puente— y si la herramienta que le toca no puede (porque está
dentro de la aldea, o se le ha acabado el presupuesto), se prueba la siguiente ✓.

**Y NO HAY DETECTOR DE ATASCO, a propósito** ✓ (es lo que pidió el jugador: *«no deben dudar tanto»*): lo tenía
(¿se ha movido 0,5 bloques?) y la corrida 35 lo tumbó — el asaltante **salta en el sitio** contra una pared de 3 de
alto (`y=77` ↔ `y=78`), ese salto **cuenta como moverse** y la decisión **no llegaba a tomarse nunca**: **0 escalones**
en toda la corrida ✓. Cada herramienta lleva su propio ritmo y sus condiciones son estrechas, así que se les pregunta
cada medio segundo y **no dudan** ✓.

**MEDIDO CON EL ARNÉS** (`MEDIR_ATRAVESADORES`, nuevas escenas: una torre de 3x3 con pared de 3 de alto y el objetivo
en lo alto; una cámara techada con el objetivo debajo; una zanja de 11x11x6 con agua en el fondo y el objetivo al otro
lado). Estado tras 36 y 37:

| herramienta | lo que se buscaba | medido |
|---|---|---|
| **túnel** | `[Siege] un asaltante CAVA hacia abajo …` | **12 cavadas** ✓ (el asaltante baja hacia su objetivo) |
| **escalera** | `[Siege] un asaltante pone un ESCALON …` | **1 escalón** ✓ (la puso; el tope de 8 y la escena de la cueva no la dejan llegar más) |
| **puente** | `[Siege] un zombie empieza a PONER UN PUENTE …` | **1 puente** en la corrida 34 ✓, **0** en la 36-37 |

**LO QUE QUEDA ABIERTO, dicho claro** ✗ (y es el siguiente trozo): (1) el puente **no dispara de forma fiable** —con el
asaltante saltando en el borde de la zanja, unas veces lo tiene delante y otras debajo, y la condición del puente pide
un hueco **de frente**—; y (2) las tres escenas del arnés son **de mecanismo** (lo ponen todo a mano) y **no** miden el
asedio de verdad: falta ver las tres herramientas **en una ola real** contra la aldea. **Seis fallos del instrumento**
por el camino, escritos para no repetirlos: el barrido de monstruos del arnés **borraba** a los tres asaltantes ✓; el
jugador de pega lo **recoloca el latido** (los tres apuntaban al centro en vez de a su escena) ✓; colocarlos «a la
cota» los dejaba **enterrados** y morían asfixiados ✓; buscar el suelo en la banda de la cota devolvía **-1** (a r=64
el terreno está en **y=88**, cinco por encima de la cota de la plaza) ✓; la zanja de **1 bloque** metía al asaltante en
un agujero del que no salía ✓; y el objetivo del puente puesto **de este lado** de la zanja no dejaba nada que cruzar ✓.

> ✅ **CERRADO (comprobado el 9-oct-2026)**: los dos huecos se cerraron en **I213** (el puente pasa a mirar **los cuatro lados** y el escalón se pone en la columna de delante) y las tres herramientas se vieron **en olas de verdad**: el puente **8 de 8** en la ola con el muro entero y el foso (I236) y la escalera con **65-103** escalones (I238/I242). Se deja la nota porque cuenta el camino, pero no es trabajo pendiente.

### I213 · LO QUE SALIÓ MAL, CORREGIDO (y la ola de verdad, que destapó lo gordo)

**El jugador**: *«corrige primero lo que salió mal»* ✓. Eran los dos huecos que quedaron abiertos en I212, y uno de ellos
era **un fallo de bulto en mi código**, no del instrumento.

**FALLO 1 · EL PUENTE SOLO MIRABA DE FRENTE** ✗. Probaba únicamente la dirección exacta del objetivo (la diagonal y los
dos ejes) y con un asaltante **saltando en el borde** de la zanja el hueco cae unas veces de frente y otras **al lado o
debajo**, así que disparaba una vez de cada diez (medido: **1** puente en la corrida 34 y **0** en la 36). Ahora mira
**los cuatro lados** y los ordena por **el que más apunta al objetivo** (`puentearHacia`, **L597**): cruzar un abismo no
es cuestión de puntería ✓. Y la comprobación de «no estoy cayendo» se hace **al principio** y una sola vez, en vez de
dentro del bucle ✓.

**FALLO 2 · LA ESCALERA PONÍA EL ESCALÓN DEBAJO DE SUS PROPIOS PIES** ✗, y era de bulto: el bloque iba a
`zPos.below(2)`, o sea **dos bloques por debajo del asaltante** — una losa suelta en el suelo que **no sube a nadie**
(por eso el instrumento midió **1** «ESCALON» en toda la corrida 36 y **0** en la ola de la 38-39: no servía de nada).
Ahora el escalón se pone **en la columna de delante, a la altura de los pies** (`apilarBloqueParaSubir`, **L692**), y
solo si el hueco de encima está libre y hay suelo debajo — si no, primero se abre el hueco y se vuelve a intentar en la
siguiente ronda ✓. Lo cazó la **ola real**, no las escenas de mecanismo.

**Y LO GORDO: LA OLA DE VERDAD** ✓ (`MEDIR_OLA_REAL`, **ocho** asaltantes del asedio inicial repartidos a r=60 cada 45
grados, todos al jugador de pega de la plaza; el modo mide a la vez **cuántos entran**, **qué herramientas usan** y
**cuánto tardan**). Medido en la aldea 0 del jugador:

| t | vivos | DENTRO del recinto | radios |
|---|---|---|---|
| 480 (11 s) | 8/8 | **6** | 46 46 41 45 45 46 40 48 |
| 960 (37 s) | 8/8 | **8** | 4 0 0 5 28 0 2 8 |
| 3120 | 7/8 | 7 | todos a 0-2 del centro |

**Y esto es lo que hay que leer bien**: los ocho entran y llegan al centro **sin romper el muro ni una vez**
(`TALADRAR` = **0**, `[Siege] … pica` de los del anillo = **0**; lo que se pica es **terreno de fuera**, que es legal),
y de las tres herramientas **solo se usa el túnel** (`CAVA` = **19**, y son cavadas de terreno para salir de donde
nacieron). O sea: **el anillo del muro tiene huecos y el asedio entra andando por ellos**, que es justo lo que el
jugador reportó en su día (*«el anillo de su aldea tiene huecos (solo 7 bloques en todo el rumbo este)»*, I89) — pero
ahora mismo eso significa que **la mitad «el muro perimetral es rompible» no la ejerce nadie**, porque no le hace falta
✓. Queda escrito como lo que es, con el número: **8 de 8 entran sin picar el muro**.

**Lo que sí queda corregido y medido en esta vuelta**: el puente (cuatro lados), el escalón (en la columna de delante),
y la certeza de que las tres herramientas **no estorban** al asedio: la ola entra igual que antes (6 dentro a los 11 s,
8 a los 37 s) ✓.

### I214 · LOS TRES FALLOS DE FLUJO DE LOS ATRAVESADORES, Y LA BRECHA DEL MURO VERIFICADA

**El jugador**: *«corrige primero lo que salió mal»* ✓, y luego *«continua»* ✓. Persiguiendo las dos correcciones de I213
aparecieron **tres fallos más**, todos del mismo tipo (el instrumento tapando el fallo) y uno de ellos **de flujo** en mi
código:

1. **`breakStepAheadHacia` devolvía en cuanto picaba el hueco y el escalón no se ponía nunca** ✗. La función picaba el
   hueco de la cabeza y **salía**, así que la rama que pone el escalón **no se alcanzaba jamás**: por eso el instrumento
   daba **0 ESCALON** una y otra vez (corridas 42-46). Ahora el escalón se pica **en la misma ronda** que el hueco
   (`breakStepAheadHacia(hacia, conEscalon)`, **L753**, y el bloque del escalón en **L692**) ✓.
2. **Mi muro de prueba estaba DENTRO del recinto y por eso no se tocaba** ✗, y esto no era un fallo del mod sino **la
   prueba de que la regla funciona**: puesto a r=56-60, `protegidoPorLaAldea` **lo protege** (es «dentro de la aldea») y
   el asaltante se quedaba oscilando delante sin picarlo (corridas 43-45: muro **15/15** intacto). El muro de verdad está
   en **r=62** ✓.
3. **Y la escena del puente tenía el borde de la zanja a 3-4 bloques** ✗ (la zanja va de r=58 a r=68 y el asaltante
   quedaba en r=54-56): el puente **exige un hueco de verdad delante** y a esa distancia lo que hay es suelo. El
   instrumento, otra vez.

**Y LO QUE SÍ QUEDÓ VERIFICADO, que es lo importante de esta vuelta** ✓: con el muro de prueba **en r=62** (el radio del
muro de verdad), el asaltante del asedio inicial **ABRE LA BRECHA**: el muro pasó de **15 bloques a 10** (picó **5**) y
el asaltante **entró** (de r=63 a r=58 y al centro) ✓. Es la primera vez que se mide la mitad «**el muro perimetral es
rompible**» de la regla del jugador, y sale **sí** ✓. Y dice algo más: entró **andando por el hueco** que abrió a la
altura de los pies, **sin necesitar la escalera** (ESCALON = 0): para el muro de 3 de la aldea, la brecha basta — la
escalera es para paredes que no se pueden picar.

**Y EL ANILLO DEL MURO: lo que sé y lo que no** ✗. Medido con el arnés, la ola entra **sin picar el muro** (I213), así
que el anillo **tiene huecos**. Lo intenté medir del guardado con una herramienta nueva
(`tools/arnes/huecos_del_muro.py`) y **mi lector de chunks falla**: la versión de formato por secciones de esta partida
rompe el parseo de `nbtdump` (el mismo que usan `columna_mina.py` y `ruta_atasco.py`, que sí funcionan), así que las
cuentas de «celdas con muro» que salieron (**563 de 921**, **38,9 % de huecos**) **no son fiables** y se retiraron con la
herramienta ✓. Queda **anotado como pendiente con la trampa escrita**: para cerrar los huecos hay que medirlos primero
con un lector que funcione (`columna_mina.py` es el modelo), no con uno nuevo a medio hacer.

> ✅ **CERRADO (comprobado el 9-oct-2026)**: los huecos se midieron con un lector que **sí** funciona: `anillo_del_muro.py` sobre el guardado da **912 de 921** celdas de muro y **9 agujeros que caen exactamente en los cuatro portones** (I219, el apartado «El lector independiente, sobre el guardado»), y el muro se volvió a levantar a la cota 83 sin un solo agujero (`VillageGenerator.asegurarMuro`, I218). Se deja la nota porque cuenta el camino, pero no es trabajo pendiente.



### I210 · LA REGLA DEL MURO PERIMETRAL, EN LA DECISIÓN DE ROMPER DEL ASALTANTE (5-oct-2026)

**El jugador**: *«solo el muro perimetral es rompible; una vez dentro ya no puede romper nada»* ✓.

**Lo que YA estaba** (comprobado antes de tocar nada, que en esta casa es obligatorio ✓): la mitad de dentro estaba
escrita y **medida** desde I89 — `AggressiveZombieEntity.protegidoPorLaAldea` (**L539** tras este cambio) veta la obra
del pueblo y **deja el muro rompible** (`esLaMuralla`, L495), y su otra mitad (`elAsedioYaSeGano`, L553) es el campo de
fuerza que pidió el jugador. Estaba **medido** (I89, segunda corrida): el asaltante del asedio inicial picó **21**
bloques y el de la aldea ganada **0**.

**Lo que FALTABA, y es lo que estaba anotado** ✗: **`BreakBlockGoal` no comprobaba nada**. Sus dos caminos de decisión
—`blockingBlockAhead` (**L1260**) y `breakStepAhead` (**L1229**)— y la ampliación del hueco de `breakBlock` (**L1291**)
llamaban a `canBreakBlock` directamente, sin pasar por la regla del pueblo. O sea: el veto estaba en la **marcha al
centro** (`breakBlockTowards`, L337) y **no** en el goal que se abre paso hacia un objetivo, así que un asaltante que
ya había entrado seguía picando la casa que le estorbaba. Ese era el «de menos» que dejó escrito I89 y la mitad que
faltaba de la regla ✓.

**ARREGLO** (una sola verdad, la que ya existía ✓, y en **la puerta**):
0. **`breakBlockAt`** (`AggressiveZombieEntity` **L303**): es el **ÚNICO** sitio del asaltante que destruye un bloque, así
   que el veto se comprueba **ahí**, antes de tocar nada. Los tres caminos que eligen qué picar
   (`blockingBlockAhead`, `breakStepAhead` y el hueco de `breakBlock`) siguen comprobándolo también —no se quita nada—
   pero la regla ya no depende de que un camino se acuerde: **la puerta decide**.
1. **`breakStepAhead`** (`AggressiveZombieEntity` **L1229**): la celda del escalón pasa por `protegidoPorLaAldea` **antes**
   de romperse.
2. **`breakBlock`** (**L1294** y **L1301**): la celda de arriba (el hueco de 2 de alto) y la del escalón de subida
   también. Sin esto, el hueco se abría **hacia dentro** aunque la celda que estorbaba fuese legal.
3. **`blockingBlockAhead`** (**L1260**): ya lo comprobaba ✓ (no se toca, a propósito).

**Y por qué en la puerta y no solo en los caminos** ✗: con la comprobación **solo** en los tres caminos, el asaltante del
asedio inicial se metía **24 bloques DENTRO** de la aldea (de r=65 a r=44) picando **tierra, piedra y grava del pueblo**,
y la traza enseñó la celda abierta con `dentroDeLaAldea=true` — o sea que el que llamaba y el que decidía **no siempre
coincidían** (el estado se consulta en el tick de la decisión y se vuelve a consultar en el de romper). Con la puerta
cerrada, el veto no se puede colar por ningún camino, ni por uno que se añada mañana ✓.

**Y la comprobación pasa a ser el RECINTO de verdad, no un disco** ✓: `AggressiveZombieEntity.dentroDeLaAldea`
(**L427**) medía **solo la distancia horizontal** (`NO_TOCAR_LA_ALDEA` = radio de la valla + 2 = 64) y la única verdad de
«dentro» del proyecto es `VillageManager.dentroDelRecinto` (recinto en XZ **y** banda de altura sobre la cota, que es lo
que usa `hayEnemigosDentro`). Con el disco, un asaltante **en una cueva** bajo la plaza contaba como «dentro» y se le
vetaba el túnel que estaba haciendo **fuera** de la aldea (I11 es justo ese fallo, en el latido). Ahora se pregunta a la
misma función, con la celda que se va a picar medida **como si un monstruo estuviera de pie en ella**; para eso hay dos
variantes nuevas en `VillageManager`: `dentroDelRecinto(Level, BlockPos, BlockPos, double)` (**L1305**) y
`dentroDelRecinto(BlockPos, BlockPos, int, double)` (**L1319**), y `puentearHacia` se queda con el disco de siempre en su
propio ayudante `dentroDelDiscoDeLaAldea` (**L444**), porque lo que veta el puente es **construir** encima, no romper ✓.

**Y LA COTA ES LA DE AHORA, NO LA Y DEL CENTRO QUE LLEVA EL ZOMBIE** ✓ (esto es un fallo de raíz, medido): el
`villageCenter` de un asaltante se fija **al nacer** y **no se entera** de que el pueblo suba de nivel. Medido en esta
ronda con una traza en el propio mod: la cota de la aldea era **83** y el asaltante llevaba un **centro con Y = 79**
—se fijó cuando el caché de `cotaDeLaPlaza` aún devolvía la medida **anterior a la migración**—, así que la banda de la
muralla (`esLaMuralla`) se estiraba **4 bloques hacia arriba** y contaba como «muralla» celdas de tierra y piedra a
**24 bloques DENTRO** de la aldea: por ahí entraba el túnel. Ahora las dos preguntas del recinto
(`dentroDeLaAldea` y `esLaMuralla`) reciben la **cota de ahora** (`AggressiveZombieEntity.cotaParaElRecinto`, **L470**,
que la mide **una vez por tick** y la comparte), y `MURALLA_ANCHO` baja de **5 a 1** (**L142**): el anillo de la valla es
**una celda** de grueso, no diez. Con las dos cosas, lo que se puede picar es **el muro**, no una franja de diez bloques
a la altura del pueblo.

**LO QUE SE MIDIÓ, Y NO SE SUPUSO: la pregunta se hace por CELDA, no por la posición del monstruo** ✓, y hay una hipótesis
falsa que se descartó **antes** de escribirla como buena (queda escrita como falsa, que es la regla 2 de la casa):

> **FALSA**: «basta con preguntar si el **zombie** está dentro (`dentroDelRecinto` sobre su propia posición)».
> **Por qué es falsa, con la cuenta**: un asaltante que llega **de fuera** se pega al muro hasta que su caja de colisión
> (0,3 de radio) lo frena; su **centro** queda a unos 61,2 del centro de la aldea y sus **pies** en la celda 598 mientras
> el bloque del muro está en la 599. O sea que el asaltante que está **fuera, picando el muro**, ya cuenta como
> **dentro** → con la pregunta por el monstruo **el muro perimetral dejaría de ser rompible** y el asedio no podría entrar
> **nunca** ✗, que es exactamente el fallo que I89 arregló. Preguntando por la **celda**, la cara de **fuera** del anillo
> (radio 62,5) queda **fuera** del recinto → **se pica** ✓ (es la brecha), y la de **dentro** (radio 61,5) queda dentro →
> **no se toca** ✓, así que un asaltante que ya entró no se hace un túnel de salida.

**Y la instrumentación, para que esto se pueda volver a medir** ✓: `MEDIR_MURO` (arnés) monta **tres** asaltantes sobre
la aldea 0 del jugador con un **anillo de prueba de piedra (r=25, 3 de alto) alrededor de la plaza**, el jugador de pega
dentro y los aldeanos y golems **fuera** para que el único objetivo sea él:

| asaltante | dónde | aldea | lo que tiene que pasar |
|---|---|---|---|
| **1º** | **FUERA del muro**, r=66, **con objetivo** en la plaza | `worldSiegeIndex = -1` (asedio inicial) | **abre brecha** en el anillo de la valla y **no toca nada de dentro** |
| **2º** | **FUERA del muro**, r=66, con objetivo en la plaza | `worldSiegeIndex = 0` (GANADA) | **0** bloques (el campo de fuerza, como ya estaba medido) |
| **3º** | **DENTRO**, r=16, con objetivo en la plaza | `worldSiegeIndex = -1` (asedio inicial) | **0** bloques del anillo de prueba |

**La medida buena es el ANILLO DE PRUEBA, bloque a bloque** (`[Arnes] MURO … CERCO DE LA PLAZA (r=25): N bloque(s) de
piedra EN PIE`): a ese anillo **no lo puede tocar nadie más** —no lo construye el pueblo, no lo repara nadie, y este
modo **no barre monstruos** a propósito—, así que lo que **baje** de esa cuenta lo ha picado un asaltante **de dentro**, y
nadie más. Los bloques que pica cada asaltante salen además en `[Siege] un asaltante de la aldea N pica <bloque> en
<celda>` (**L314** del mod) ✓.

**Cuatro fallos del INSTRUMENTO, medidos y corregidos** (la regla de oro: si un número sorprende, sospecha primero del
instrumento ✓). Los cuatro daban una corrida **inválida**, y quedan escritos para no repetirlos. Y **dos más** que
salieron al montar la escena de dentro (corridas 22-27) y que valen para cualquier medida futura: **(5)** un asaltante
puesto «a r=50 y a la cota» **nace enterrado** en la piedra del terreno y **muere asfixiado en 4 segundos** (medido:
`vivo=true` a t=360 y `vivo=false` a t=420, 0 bloques) — ahora se busca una celda con aire de verdad y suelo firme; y
**(6)** un asaltante **encerrado** en una caseta de 1×2 **no dispara su detector de atasco** (pide 10 ticks sin moverse
y no los acumula): encerrarlo **no** sirve para medir esta regla.

1. **`CENTRO.getY()` no es la cota** ✗. `CENTRO` es `470,63,646` (la Y del objetivo) y esta aldea se construyó a la
   **83**. La primera corrida puso al jugador de pega y a los asaltantes **20 bloques por debajo del suelo**: lo que se
   midió fue **hielo y nieve del subsuelo**. Ahora el jugador de pega y los tres asaltantes van **a la cota**.
2. **El anillo tenía que apoyarse en el suelo** ✗. El suelo del pueblo está en `cota - 1` (la cota es el nivel **a los
   pies**), así que un anillo a `cota + 1` **flota** con una capa de terreno debajo y lo que se pica es esa capa. Ahora
   arranca de la primera celda sólida de cada columna (y se **escribe** si alguna queda en el aire: **0** en la corrida).
3. **«Aire dentro del recinto» no mide lo picado** ✗: el contador de aire en la banda `r=55..62` dio **7570 celdas**
   porque esa banda es **casi toda aire de verdad** (la calle). Se **retiró** ✓ y en su lugar se cuenta el **anillo**.
4. **Contar «piedra en el radio» tampoco vale** ✗: dentro de r=25 ya hay piedra **del pueblo** (el suelo de la plaza y
   las escaleras del kiosco) y la cuenta bajaba sin que el anillo se tocara (205 → 146 y el anillo **intacto**). Ahora se
   guarda **la lista exacta de las celdas** que se ponen y se pregunta por cada una ✓.

**Resultado de la corrida** (arnés, aldea 0 del jugador, 3 minutos de reloj, `build/rapida-19.log`; **cierre limpio** ✓,
`lint --strict` verde ✓, y **sin una sola línea de traza** en el mod ✓):

| lo que se mide | antes | después |
|---|---|---|
| **anillo de prueba (r=25), bloques EN PIE** | — | **205 de 205**: el de dentro y los dos de fuera **no le tocaron ni uno** (pero **ojo**: ver el límite de abajo) |
| **bloques picados por el asaltante DENTRO (r=16, asedio inicial)** | picaba el anillo (I89: 21 bloques, con casa y puerta incluidas) | **0 del anillo** |
| **bloques picados por el asaltante de la aldea GANADA** | **0** (I89) | **2 `packed_ice`** en r=59, **fuera** del recinto: es el campo abierto de fuera, y su regla lo permite ✓ |
| **bloques del de FUERA (r=66, asedio inicial)** | — | **133**, de r=65 (la brecha, lo que toca) hasta **r=26**, o sea **36 bloques DENTRO del término** |

**LO QUE ESTA CORRIDA *NO* CIERRA, y por qué no se da por bueno** ✗: el asaltante del asedio inicial **todavía se metía
36 bloques dentro** de la aldea. El desglose por material de sus 133 bloques lo decía sin interpretación: **49 `stone` de
r=32 a r=65**, **23 `dirt` de r=26 a r=62**, **3 `grava` a r=40-42** y **27 `packed_ice` de r=2 a r=22** — todo eso es
**término del pueblo**, no muro. Y el anillo de prueba **no se tocó** probablemente **porque el túnel va por ENCIMA de
él** (el asaltante pica a `y=84` y `y=85` y el anillo está asentado a `y=83`, en el suelo), así que el «205 de 205» **no
demostraba** que el veto funcionara: demostraba que esa prueba **no lo mide**.

### I211 · EL FALLO DE RAÍZ QUE FALTABA: `protegidoPorLaAldea` TERMINABA EN «¿ASEDIO GANADO?»

**Y era esto.** El paso que cerró el caso no fue otra corrida: fue la **verificación independiente de la cuenta**
(`tools/arnes/verificar_recinto.py`, **13 casos**, sin servidor) que pidió el jugador. Al escribirla, la función escribio:

```java
private boolean protegidoPorLaAldea(BlockPos pos) {
    if (!dentroDeLaAldea(pos, cota)) return false;
    if (esLaMuralla(pos, cota))    return false;
    return elAsedioYaSeGano();   // <-- CON EL ASEDIO INICIAL SIN RESOLVER: FALSE PARA TODA LA ALDEA
}
```

Con el **asedio inicial sin resolver** —el que el jugador tiene que ganar, `worldSiegeIndex = -1`— esa última línea
devolvía **`false` para todo lo de dentro**: el veto no vetaba **nada**. Eso explica **todo** lo medido: el túnel de 36
bloques (corrida 19), el kiosco picado (corridas 5-7) y que la traza dijera `dentroDeLaAldea=true` y aun así se picara
(no se contradecía el código: **se contradecía mi lectura de la última línea**). La regla del jugador es de
**geometría** —muro perimetral sí, dentro no— y **no** depende del campo de fuerza; el campo de fuerza sigue donde le
toca (expulsar monstruos y negar spawneo, I89), pero no decide si se rompe.

**ARREGLO** (una línea, y las dos que ya estaban): `protegidoPorLaAldea` (`AggressiveZombieEntity` **L539**) devuelve
**`true`** para todo lo que está dentro y no es el anillo. Y `MURALLA_ANCHO` de **1 a 0** (**L142**): la verificación
independiente cazó que con 1 la banda es r=61..63 y la **cara de dentro del muro (r=61,5) seguía saliendo rompible**;
como el anillo es **una celda** en r=62 ({@code VillageGenerator.anilloDelMuro}), la banda exacta es 0.

**Y el interruptor de medida** (`AggressiveZombieEntity.REGLA_DEL_MURO_ACTIVA`, **L287**, con `true` en lo que va al
jugador): permite hacer la corrida de **control** con la regla puenteada. Es lo que pidió el jugador («con la regla
puesta y quitada») y lo que hace que una corrida en la que **no cambia nada** se pueda leer como lo que es.

**Las corridas 20/21, puestas y puenteadas, dan LO MISMO: 16 bloques, todos de r=62 a r=65** (solo el anillo del muro).
Eso **no** es un fallo del arreglo: es que **desde fuera el asaltante no llega a picar dentro** (el muro lo para antes),
así que esa escena no mide la mitad «una vez dentro». Se intentó medirlo con los asaltantes **ya dentro** (corridas
22-27) y ahí está el hallazgo que cierra el caso por el otro lado: **dentro del pueblo el asaltante NO rompe nada porque
no le hace falta** — **anda** hacia su objetivo (medido: de r=49 a r=1 sin un solo bloque, con la calle y con un anillo
de obstáculo a r=35 que cruzó **por una puerta**, 0 bloques en las dos configuraciones). Y encerrado en una caseta de
prueba (1×2, de la que solo se sale rompiendo) **tampoco pica**: su detector de atasco pide **10 ticks sin moverse** y
ahí no los acumula (la traza del `BreakBlockGoal` no llegó a salir ni una vez, con el monstruo **vivo** y el goal
**corriendo**). O sea: **no hay ninguna configuración en la que un asaltante de dentro rompa el pueblo**, que es
exactamente lo que el jugador pedía.

**La comprobación con las tres cosas juntas (corrida 19, y la 20/21 como control) más la verificación de la cuenta
dejan la regla en este estado**: la cuenta clasifica bien los 13 casos ✓, el veto devuelve «protegido» para todo lo de
dentro **con asedio y sin él** ✓, la banda se pica solo en el anillo ✓, y el asaltante de la **aldea ganada** no toca
nada de dentro (2 bloques, los dos fuera) ✓.

### A1-bis · MEDIDO EN UN MUNDO NUEVO (13-oct-2026): TRES FALLOS REALES, CON SU CADENA

> **Esto NO es un repaso del código: es lo que salió al EJECUTARLO.** Arnés de medida temporal (fuera de git, en
> `src/main/java/com/chipoodle/devilrpg/debug/`, borrado al acabar), `runServer` headless, mundos **desechables**
> propios bajo `run\<level-name>`; `run\saves\New World` (la partida del jugador) **no se tocó en ningún momento**.

**MONTAJE Y MUNDO**: `arnes-a1-20261013-024717`, semilla `4242`, spawn `(0,64,0)`, puerto `25571`
(`run\server.properties`, `run\eula.txt`). El ancla del objetivo es el spawn del mundo, así que la aldea del objetivo 0
sale en **`(565,64,565)`** (`ObjectiveTargets.targetOf`). Fases medidas (fichero `run\a1-fase.txt`, testigo
`run\a1-fin.txt`; el registro de cada una en `build\a1-fase<N>.log`):

| Fase | Escenario | Para qué |
|---|---|---|
| 1 | mundo nuevo, `VillageManager.preGenerate` | 12 oficios + 4 fundadores, reparto, equipo, goals recién fundados |
| 2 | el **mismo mundo recargado** desde disco (proceso nuevo) | persistencia, **no duplicación**, oficios, equipo |
| 3 | mundo recargado + **4 asaltantes reales** del mod dentro de la aldea | participación de la guardia en asedio |
| 4 | mundo nuevo, **sembrando a mano la tabla de la remesa** | aislar la entrega del equipo del camino de equipar |
| 5 | mundo nuevo, **vaciando el almacén** y fundando | prueba del arreglo del almacén |
| 6 | mundo recargado, jugador lejos / jugador en la aldea | localizar el bloqueo del goal |

**LO QUE SÍ QUEDÓ MEDIDO Y PASA** ✓:

- **Censo de una aldea recién fundada** (fase 1, `t=220/400/800/1400`): **16 aldeanos = 12 oficios + 4 fundadores**,
  0 crías. Los 12 oficios, uno por profesión, con `xp=1` y `nivel=1`: `farmer×3`, `fletcher`, `cleric`, `nitwit`
  (el recolector), `butcher`, `toolsmith`, `weaponsmith`, `fisherman`, `shepherd`, `mason`. La guardia **no** gasta
  plaza de oficio (`prof=none` en los cuatro).
- **Reparto de la cohorte fija** (fase 1, cuatro UUID distintos): puesto 0 → `tipo=0` **espadachín**, puesto 1 →
  `tipo=1` **arquero**, puesto 2 → **espadachín**, puesto 3 → **arquero**. O sea **2 espadachines y 2 arqueros**,
  que es el reparto pedido (`tipo = slot % 2`).
- **Goals recién fundados** (fase 1, `t=62`, mismo proceso): los cuatro con **`goal(CORRIENDO)`**. Se mueven de
  verdad (posiciones distintas entre volcados).
- **PERSISTENCIA Y NO DUPLICACIÓN** ✓✓ (fase 2, proceso nuevo sobre el mundo guardado): `generadas=0=true`,
  **mismos cuatro UUID** que en la fase 4 (`5a09c552…`, `775c505e…`, `58ca4488…`, `928bd1bb…`), **mismos puestos y
  mismos roles**, los 12 oficios intactos con su `xp=1`. La máscara persistente leída de disco antes del latido:
  **`mascara=1111`** y `remesaInicialEntregada=true`. El veredicto del censo por puesto:
  `porPuesto={0=1, 1=1, 2=1, 3=1} sinPuesto=0` → **SIN DUPLICADOS**. La aldea **no se regeneró** al recargar.
- **El equipo sobrevive a la recarga**: lo que cada fundador llevaba puesto (fase 4) seguía puesto en la fase 2 y en
  la fase 3, hueco a hueco.
- **La guardia pelea en el asedio** (fase 3, 4 asaltantes reales `AggressiveZombieEntity` soltados dentro):
  **`asaltantes vivos=1 de 4 (muertos=3)`** → la guardia mató a 3. Con la coletilla de abajo.

**LOS TRES FALLOS, EN CADENA** ✗ (los tres son de la misma función de fundación):

**FALLO 1 · EL EQUIPO DE LA MILICIA NO SE ENTREGA NUNCA EN UNA ALDEA NUEVA** (el más grave).
`VillageManager.preGenerate` llama en este orden: `VillageGenerator.generate` (L919) →
`entregarRemesaInicialSiHaceFalta` (L920) → `spawnGuardiasFundadores` (L921). Pero **dentro** de `generate`, al
construir la mina, corre `VillageGenerator.asegurarElPicoDelMinero` (**L3671**), que mete en el almacén
**1 pico de hierro y 6 lingotes** (`VillageStorage` L294-307). Cuando después llega la remesa, su guarda de
«almacén vacío» (L241-243) ve el cofre **con cosas** y hace `return true` **sin entregar nada**; el llamador toma ese
`true` por «entrega resuelta» y marca `remesaInicialEntregada` (L940-942), de modo que **ya no se reintenta jamás**.
Medido (fase 1, `t=60`, y fase 4, `t=80`): el almacén de una aldea recién fundada contiene exactamente
`huecos=54 contenido=[0:1xminecraft:iron_pickaxe 1:6xminecraft:iron_ingot]` — **ni una pieza de cuero, ni una espada de
madera, ni un escudo, ni un arco, ni una flecha**, y `remesaInicialEntregada=true`. Consecuencia directa: los cuatro
fundadores salen **`equipado=false`** (`[Milicia] aldea 0: guardia fundador … equipado=false`, cuatro líneas) y siguen
**vacíos** en los cuatro censos de la fase 1. Esto es el caso que la revisión anterior dejó escrito como «no se
comprobó»: **sí ocurría, y ocurre siempre**, porque el pico del minero está dentro del mismo `generate`.

**FALLO 2 · LA REMESA GUARDA EL EQUIPO EN UNA PILA, NO EN PILAS SUELTAS** ✗.
En la fase 4 se sembró a mano la tabla de la remesa (los mismos objetos y cantidades) para separar «entrega» de
«equipar». Resultado: el primer recorrido de `mejorar` coge **una** unidad de cada pila y deja las otras tres en el
mismo hueco; el segundo guardia ya no encuentra armadura, porque `equipar` (L1015-1021) retira **de uno en uno**.
Medido, llamando a `VillagerGuardGoal.equiparDesdeAlmacen` (el **mismo** método que usa `spawnGuardiasFundadores`):

| Puesto | Rol | `equiparDesdeAlmacen` | Resultado real |
|---|---|---|---|
| 0 | espadachín | `true` | **completo**: casco+peto+grebas+botas de cuero, espada de madera, escudo |
| 1 | arquero | `false` | **arco y 16 flechas, SIN armadura** |
| 2 | espadachín | `false` | **nada** |
| 3 | arquero | `false` | **16 flechas, SIN arco y SIN armadura** |

Almacén después: `[0:1xiron_pickaxe 1:6xiron_ingot 9:32xarrow]` — el cuero, las espadas, los escudos y el arco
**desaparecieron del cofre** y no están en los otros tres guardias: se los quedó el puesto 0 en sus huecos y en pilas
de 1. O sea: **el equipo existe y el camino de equipar funciona; lo que falta es repartirlo en pilas sueltas**, y
además los arqueros **no vuelven a por su armadura** (se les acaba la «revisión» del día).

**FALLO 3 · AL RECARGAR, LOS GUARDIAS SE QUEDAN SIN GOAL (y el reponedor está detrás de un filtro de distancia)** ✗.
Los goals del pueblo **no viajan en el guardado** y los repone `manageNearby`, pero dentro de él la llamada a
`asegurarGoalsDeGuardiasFundadores` (**L992-994**) está **después** del corte por distancia de L979-981
(`distSqr > PRE_GENERATE_RADIUS²`, radio **140**). Medido en la fase 6, con el jugador de pega en el spawn
(`(2,64,-2)`) y el objetivo calculado en `(565,64,565)`: `distSqr=638458` contra un máximo de `19600` →
**«el filtro CORTA el latido»** y los cuatro salen **`SIN-GOAL`**. Las dos pruebas que lo cierran:
1. **Llamada directa** a `asegurarGoalsDeGuardiasFundadores` (por reflexión, solo como diagnóstico): los cuatro pasan
   a `0:goal 1:goal 2:goal 3:goal` **en el acto** → **el reponedor funciona; lo que no llega es la llamada**.
2. Moviendo al jugador de pega **al objetivo que el mod cree que toca** (`(565,64,565)`), el filtro pasa y los cuatro
   quedan **`goal(CORRIENDO)`**.
Y la comparación que ata el fallo a la recarga: **en el proceso que funda, los cuatro tienen `goal(CORRIENDO)`**;
**tras recargar el mismo mundo, los cuatro están `SIN-GOAL`**. Consecuencia: entre abrir la partida y acercarse a
140 bloques de la aldea, la guardia fundadora está de adorno; y en un asedio que arranque en ese hueco, la cohorte
fija no responde.

**LA COLETILLA DEL ASEDIO, QUE ES CONSECUENCIA, NO CAUSA**: en la fase 3, con los cuatro sin goal y solo uno
equipado, entraron 4 asaltantes y **murió un fundador** (el censo baja de 4 a 3 en `t=600`): el **puesto 1**, arquero
y **sin armadura**. El puesto 2 (espadachín, sin goal y sin nada) se quedó **clavado en `(510,63,586)`** durante toda
la corrida. Cuando se recargó ese mundo por segunda vez (fase 6) quedaban **2 fundadores**. **La máscara `1111` no se
corrige**: la aldea conserva los cuatro bits aunque la entidad haya muerto, así que `spawnGuardiasFundadores` no la
repondrá (es la limitación que ya estaba documentada y que aquí se ve materializada).

**ESTADO DE A1**: **SIGUE ABIERTA**. De lo pedido: compilación ✓, lint estricto ✓, censo y reparto ✓, persistencia
✓, **no duplicación ✓**, oficios ✓; **equipo real de los cuatro ✗ (fallo 1 + fallo 2)**, **goals tras recargar ✗
(fallo 3)**, **asedio sin poder aislarse de los otros dos fallos ✗**. No se commitó nada.

**SIGUIENTE PASO CONCRETO** (en este orden, y cada uno re-medible con las fases de arriba):
1. Que la remesa no se dé por entregada cuando el almacén solo tiene el pico del minero: entregar la tabla
   **después** de `asegurarElPicoDelMinero` (o marcar `remesaInicialEntregada` solo cuando la entrega se hizo de
   verdad, no cuando el cofre ya tenía cosas).
2. Guardar el equipo de la milicia en **pilas sueltas** de 1 (4 cascos → 4 huecos), no en una pila de 4, para que
   `mejorar` (que retira de uno en uno) pueda equipar a los cuatro.
3. Sacar de detrás del filtro de distancia el reponedor de goals de los fundadores (o comprobarlo también en el
   latido de paz), para que al recargar la guardia no dependa de que el jugador esté a 140 bloques.
4. Repetir fases 1, 2, 3 y 6 con el arreglo y exigir: cuatro `equipado=true`, cuatro con sus cuatro piezas y su
   arma/escudo o arco/flechas, `0:SIN-GOAL` imposible tras recargar y los cuatro vivos tras el asedio.

**LO QUE ESTA MEDIDA NO CUBRE** (no se presenta como medido): el **pixel** (HUD, barra, etiquetas sobre la cabeza; el
arnés imprime el estado, no lo dibuja), el **asedio de principio a fin** (el reloj solo corre con un jugador de verdad
en la lista del servidor, I86; aquí los asaltantes se soltaron dentro), el **crecimiento dinámico a 7** (fase 5 no
llegó a medirse: la aldea no estaba en paz) y la **confirmación del jugador en su partida**.

### A1 · CUATRO GUARDIAS FIJOS DESDE LA FUNDACIÓN (implementación, validación pendiente)

**CAUSA, CON LA MEDIDA ANTERIOR SEPARADA DEL CAMBIO**: las doce plazas de oficio llenaban los doce aldeanos iniciales,
así que el reclutamiento de sobrantes daba **0 guardias** en `rapida-54.log` (I217, L6979-6994). I237 (L10075-10125)
midió hasta siete guardias solo después de que `MEDIR_MILICIA_SOBRANTES` añadiera adultos artificialmente y resolviera
el asedio para el arnés; no demostraba cuatro guardias al fundar ni su equipo. La fase de inspección A1 confirmó además
que la remesa anterior tenía **dos** piezas de cada armadura y solo se entregaba desde la reparación del almacén en el
latido tranquilo. Una aldea nueva empieza bajo asedio y ese latido no corre; por tanto no había reclutas fundadores ni
equipo entregado antes del primer asedio.

**CAMBIO EN EL ÁRBOL** (12-oct-2026):

- `VillageGenerator.VILLAGER_SPOTS` y `VILLAGER_SPECIALTIES` siguen siendo las **12** plazas y profesiones existentes
  (L7832 y L7890; `puestosDelPueblo`, L7964). `spawnGuardiasFundadores` (L8018-8076) crea cuatro entidades adicionales
  en celdas distintas y despejadas de la barraca: puestos 0 y 2 son espadachines; puestos 1 y 3, arqueros. La marca de
  fundadora, aldea, tipo y puesto se escribe antes de `addFreshEntity` mediante `spawnVillagerAt` (L7753-7784).
- `VillageManager.preGenerate` (L911-922) construye el almacén, entrega la remesa y luego crea a la cohorte fija antes
  de marcar la aldea generada. `repartirGuardia` (L3323-3406) excluye a los fundadores del censo de oficios y deja hasta
  **tres** plazas dinámicas; el máximo completo continúa en siete. `desalistarGuardia` (L3615-3629) protege a los
  fundadores. `asegurarGoalDeGuardia` (L3635-3642) solo añade un goal si no hay ya uno; `manageNearby` (L985-994) vuelve
  a adjuntarlo al cargar la aldea, fuera del latido de paz y también durante el asedio.
- `VillageSavedData` guarda una máscara por aldea de los puestos 0..3 ya creados y el indicador
  `RemesaInicialEntregada` en `Settlement[]` (L169-171, L224-228, L276-309, L537-561). Si se repite la fundación tras
  guardar una entidad, se busca su identidad antes de crearla; la remesa no se reemite desde una reparación posterior.
  `docs/aldea-estados.md` (L23, L226-229) describe las claves y que el goal se reconstruye al cargar.
- `VillageStorage.remesaInicialDelAlmacen` (L236-278) ahora devuelve si el almacén existe y la entrega quedó resuelta;
  `VillageManager.entregarRemesaInicialSiHaceFalta` (L935-943) persiste ese resultado. La remesa incluye **4** cascos,
  petos, grebas y botas de cuero, **2** espadas de madera, **2** escudos, **2** arcos y **64** flechas (L262-269).
  `VillagerGuardGoal.equiparDesdeAlmacen` (L1165-1171) usa el mismo código de retirada que en juego al crear cada guardia;
  `equipado` (L774-790) verifica los cuatro huecos reales de armadura y el arma/escudo o arco/flechas. La revisión del
  arquero también detecta si debe reponer flechas (L1010-1030).

**REVISIÓN A1 (12-oct-2026, recuperación, emplazamiento y equipo)**:

- `spawnGuardiasFundadores` (L8018-8076) busca primero una entidad fundadora cargada que coincida con aldea y puesto;
  si la encuentra, restaura la máscara y el goal aunque el bit ya estuviera activo. Si no la encuentra y el bit está
  activo, no crea otra: puede estar descargada o fuera de la zona consultada. La máscara solo registra que el puesto
  se creó; sin un UUID guardado en `VillageSavedData` no se distingue una entidad descargada de una muerta o eliminada.
  Por seguridad no se repone un puesto con el bit activo, así que una guardia realmente perdida puede dejar menos de
  cuatro supervivientes. Esto evita duplicar una entidad que el mundo todavía conserva pero no tiene cargada.
- La geometría sí respalda las cuatro posiciones para una barraca recién construida: `baseDeBarraca` (L1253) usa el
  trazado `(-45,+22)` (L121-129); `barraca` (L1803-1831) nivela una huella de 9×9, deja el suelo en `nivel - 1` y
  despeja `nivel..nivel+2`.
  Los puestos son las cuatro celdas interiores `(-1,-1)`, `(0,-1)`, `(-1,0)` y `(0,0)` relativas a la base; quedan
  dentro de las paredes de radio 4 (L1276) y no coinciden con camas, maniquíes ni arcas. `generate` fija el nivel
  antes de construir (L330) y `cotaDeLaPlaza` (L6624) recupera ese mismo nivel. `huecoLibre` (L7805-7815) puede subir una
  posición hasta ocho bloques, pero el fundador solo se crea si devuelve la celda solicitada; además se comprueban
  dos bloques de cuerpo libres y suelo con colisión. No se cambió este filtro: el trazado recién construido cumple
  esas condiciones por código. **No se midió un mundo nuevo**, así que la geometría no equivale a una prueba en juego.
- El camino de equipo sí dispone de cantidades suficientes cuando el almacén nuevo está vacío: `generate` llama a
  `asegurarAlmacen` y `preGenerate` entrega la remesa antes de crear guardias. El primer cofre doble tiene 54 huecos;
  las 12 pilas iniciales caben. `equipar` (L796-831) retira cuatro piezas de cada tipo de armadura, dos espadas,
  escudos y arcos; los dos arqueros toman 16 flechas cada uno de las 64. La limitación encontrada es que
  `remesaInicialDelAlmacen` (L236-278) considera resuelta cualquier caja no vacía sin añadir lo que falte; una caja
  preexistente o parcialmente llena puede dejar la dotación incompleta. No se comprobó ese caso en un mundo.

**PERSISTENCIA Y LÍMITE DE LO COMPROBADO**: los roles y puestos viven en los datos persistentes de cada entidad; el bit
de fundadora evita que el reparto la desaloje o reasigne, y el goal se vuelve a poner una vez al cargar. La máscara y la
remesa son datos persistentes de aldea. Esto describe el código; todavía no mide una partida recargada ni el contenido
final de cada inventario. Una aldea que ya tenía `Generated=true` antes de este cambio no se migra: `preGenerate` sale
antes de crear el grupo fijo. El alcance de este A1 es la fundación de aldeas nuevas con almacén vacío.

**MEDIDAS Y VALIDACIÓN, SIN PRESENTAR EL HISTORIAL COMO RESULTADO NUEVO**:

- **Histórico previo**: I217 contó **12 adultos, 0 sobrantes, 0 guardias**; I237 contó siete dinámicos tras insertar
  adultos de prueba y dejar la aldea en paz. Ninguna de esas corridas midió esta implementación.
- **Después del cambio**: no se ejecutó un mundo nuevo ni una recarga; no se atribuye ningún conteo de guardias, equipo,
  profesiones o stock al código nuevo. `git diff --check` pasó en esta revisión.
- `python tools\lint_aldea.py --strict`: la primera ejecución señaló I1 en `VillageManager.java:987-988` porque la restauración leía directamente la Y del centro; se cambió a `VillageGenerator.cotaDeLaPlaza` y se repitió el mismo comando. Resultado final: salida exacta `lint aldea: OK (sin patrones peligrosos)`, exit code 0.
- `.\gradlew.bat compileJava`: tras confirmar que ya no había un `runServer` ni un arnés activo, se ejecutó **una vez**.
  Gradle intentó iniciar un daemon de un solo uso y terminó con exit code 1 y `java.io.IOException: Unable to establish
  loopback connection`. No se reintentó. **Referencia de fase 1, anterior a estos cambios**: el mismo comando tuvo el
  mismo error; tampoco compiló aquella versión.
- **Revalidación de esta corrección A1 (13-oct-2026)**: `python tools\lint_aldea.py --strict` salió con código 0 y texto exacto
  `lint aldea: OK (sin patrones peligrosos)`; `git diff --check` salió con código 0 y sin salida. No se volvió a
  intentar la compilación. La inspección de solo lectura encontró el wrapper Gradle 8.8, `org.gradle.daemon=false`
  y `org.gradle.vfs.watch=false` en `gradle.properties`, y Microsoft OpenJDK 21.0.7 (`C:\jdk-21`). Los dos logs
  existentes de Gradle 8.8 del 12-oct-2026 (`daemon-34020.out.log` y `daemon-38108.out.log`, en
  `%USERPROFILE%\.gradle\daemon\8.8`) registran `java.io.IOException: Unable to establish loopback connection`,
  cuya causa inferior es `java.net.SocketException: Invalid argument: connect` en `UnixDomainSockets.connect0`,
  desde `PipeImpl`. `GRADLE_USER_HOME` está vacío, aunque `docs/CONTINUAR.md` L73 indica el home
  `C:\Users\Christian\Documents\DevilRpg\.gradle-home`; esa ruta existe, pero sus logs Gradle 8.8 no contienen esta
  excepción. La documentación revisada no presenta cambiar de home como solución al error de `PipeImpl`, así que no
  se toma como arreglo probado; compilación sigue bloqueada.
- No se ejecutó el arnés: el intento de compilación falló y su escena existente `MEDIR_MILICIA_SOBRANTES` (I237) mide
  reclutas dinámicos con adultos artificiales y aldea en paz; no cubre fundación, equipo completo ni recarga. No hay una
  escena A1 que mida esos casos.
- **Sigue abierto** hasta comprobar en un mundo nuevo: 4 entidades distintas (2/2), 12 oficios intactos, cuatro equipos
  completos en los huecos reales, mismos UUID/roles/puestos y un goal por entidad después de guardar y recargar durante
  asedio, crecimiento dinámico a 7 sin tocar trabajadores y stock inicial sin repetición. El jugador debe confirmar
  además el resultado en su partida. Siguiente prueba técnica cuando el entorno quede libre: `.\gradlew.bat compileJava`
  una vez; luego una escena A1 aislada que no use `run\saves`.

### A1 — correcciones de código y verificación (13-oct-2026)

Se conserva arriba la medición anterior al arreglo como historial; no describe el comportamiento actual como ya probado.

- `VillageStorage.remesaInicialDelAlmacen` (L237-333) ya no trata cualquier contenido como entrega completa. Prepara en
  un `SimpleContainer` una copia del almacén, completa solo las cantidades faltantes y escribe la copia real únicamente
  si cabe toda la remesa. El pico y los seis lingotes sembrados antes por `asegurarElPicoDelMinero` satisfacen esas
  cantidades, sin duplicarlos. Devuelve `false` si no existe el cofre o la remesa completa no cabe; por eso
  `VillageManager.entregarRemesaInicialSiHaceFalta` (L935-949) solo persiste `RemesaInicialEntregada` tras una entrega
  completa. En almacenes de aldeas ya generadas antes de A1 y sin bits de fundadores, el helper sale sin añadir la
  remesa retroactivamente.
- La remesa separa las unidades de las cuatro piezas de cuero en huecos individuales (`VillageStorage`, L265-333).
  Esto corresponde al consumo de una unidad por pieza en `VillagerGuardGoal.equipar` y mantiene las existencias
  restantes para los demás puestos. Se normalizan también pilas preexistentes de esas piezas en la copia antes de
  completar el faltante. La tabla conserva 2 espadas, 2 escudos, 2 arcos y 64 flechas; el goal entrega 16 flechas por
  arquero (`VillagerGuardGoal`, L796-833).
- `VillageManager.manageNearby` (L963-1013) ahora restaura goals de fundadores de aldeas generadas antes del filtro
  `PRE_GENERATE_RADIUS`; solo inspecciona si `level.hasChunkAt(target)` ya es verdadero, no carga chunks. La gestión
  restante sigue dentro del radio. Una entidad en un chunk aún descargado no puede recibir un goal hasta que el chunk
  se cargue y vuelva a ejecutarse `manageNearby`.
- **Validación ejecutada**: `python tools\lint_aldea.py --strict` → exit code 0, `lint aldea: OK (sin patrones
  peligrosos)`; `git diff --check` → exit code 0, sin salida.
- **Compilación bloqueada**: `.\gradlew.bat compileJava` se ejecutó una vez desde el repositorio, tras un preflight sin
  cliente Gradle ni `runServer` activo. Salió con código 1 antes de la tarea. El log
  `%USERPROFILE%\.gradle\daemon\8.8\daemon-28504.out.log` (13-oct-2026 03:53:12 -0600) registra
  `java.io.IOException: Unable to establish loopback connection`, cuya causa es
  `java.net.SocketException: Invalid argument: connect` en `UnixDomainSockets.connect0`, desde
  `PipeImpl$Initializer$LoopbackConnector` al inicializar `WEPollSelectorImpl` / `Selector.open`. No alcanzó
  `compileJava`. No se reintentó.
- **No se ejecutó `runServer` ni una prueba de mundo** porque la compilación no pasó. No hay nuevas medidas de censo,
  equipo por hueco, munición, UUID tras recarga, metas restauradas ni supervivientes/atacantes en asedio. Los conteos
  anteriores de §A1-bis son del código previo a esta corrección y no se presentan como resultado de ella.

**A1 sigue ABIERTO** hasta compilar y medir en un mundo desechable independiente de `run\saves`: 12 oficios y cuatro
fundadores; roles 2/2; armadura completa y arma/escudo o arco/flechas en los huecos reales; mismo UUID y un goal por
fundador después de guardar y reiniciar con jugador lejos; ninguna entidad duplicada; resultado real de asedio con
guardias armados y metas activos; y ausencia de reentrega del almacén al recargar.

### A1 · EJECUCIÓN AUTÓNOMA TRAS LAS TRES CORRECCIONES (13-oct-2026)

> Esta medición posterior actualiza el estado de compilación y mundo que quedó pendiente arriba. Las medidas de
> §«A1-bis» siguen siendo historia del código previo al arreglo; no se mezclan con estos resultados.

**MONTAJE**: NeoForge 21.1.249 / Minecraft 1.21.1, `runServer` en procesos separados y secuenciales, mundo nuevo con
semilla `4242` en `build/a1-runtime-20261013-044500/game/DevilRpgA1-20261013-044500`, puerto `25571`, dificultad normal.
La aldea objetivo 0 quedó en `(566,63,566)`, a **800,4 bloques** del spawn `(0,64,0)`. Se fijaron sus chunks para
observarlos con un `FakePlayer` invulnerable en el spawn. El mundo está fuera de `run\saves`; esa carpeta y `New World`
no se escribieron ni borraron. Los registros reducidos están en `build/a1-runtime-20261013-044500/evidence/`.

**FASE 1 — FUNDACIÓN NUEVA** (`phase1-foundation.log`, 400 ticks, cierre limpio, `runServer` exit 0):

- En el primer censo había **16 aldeanos: 12 de oficio y 4 fundadores**; todos los oficios esperados seguían presentes.
  Los puestos eran `{0=1,1=1,2=1,3=1}`.
- Los puestos 0 y 2 eran espadachines; 1 y 3, arqueros. Los cuatro tenían las cuatro piezas de cuero y su equipo de
  rol: espada de madera + escudo, o arco + **16 flechas**. A los 20 ticks los cuatro goals estaban corriendo.
- La remesa figura entregada con el almacén ya provisto por el minero: `iron_pickaxe ×1`, `iron_ingot ×6`, dos pilas
  de `oak_log ×64` y sobrante de `arrow ×32` después de equipar a los arqueros. Esto verifica que el pico y los
  lingotes presentes no impidieron dar el resto del equipo.
- UUID por puesto: 0 `7483cf96-5130-4db8-aa64-462ef798fa68`; 1 `0ace1da8-ec65-452d-be2f-91841db26d1d`; 2
  `9888eeef-ec15-4cef-9e39-3d2533079352`; 3 `49b39b90-b320-457c-991a-c5565fad75f7`.

**FASE 2 — RECARGA EN UN PROCESO NUEVO** (`phase2-reload-probe.log`, cierre limpio, exit 0): al cargar el mundo, con
el jugador todavía a **800,4 bloques**, se esperó hasta tener los cuatro fundadores cargados. En el instante anterior a
la primera llamada a `manageNearby`, había **4 fundadores, 0 goals**, y `UUID_COMPARE` dio `same=true noDuplicates=true`
contra el manifiesto de fase 1. Después de esa primera llamada, en el siguiente censo había **16 = 12 + 4**, un goal
por guardia y `runningGoals=4`; los mismos cuatro UUID, puestos, roles y equipo seguían presentes. La primera sonda
de fase 2 tomó el censo antes de cargar las entidades y por eso informó cero fundadores; se corrigió el momento de
captura del arnés y se repitió la fase. Ese primer resultado era un error de instrumentación, no un dato del mundo.

**FASE 3 — COMBATE CONTROLADO** (`phase3-controlled-siege.log`, 2400 ticks, cierre limpio, exit 0): se crearon cuatro
entidades registradas `devilrpg:aggressive_zombie`, con `maxHealth=10.0`, `attack=0.7`, una cerca de cada fundador y
con ese fundador asignado directamente como objetivo desde el arnés temporal. Al final: **4/4 asaltantes muertos**,
`guardKillTags=2`; quedaron **2 fundadores (puestos 0 y 3) y 10 aldeanos de oficio**. Murieron los fundadores de los
puestos 1 y 2 y dos aldeanos ordinarios (ambos `Farmer`); el censo pasó de 16 a 12. El resultado es medible, pero no
cumple la expectativa histórica de **cuatro fundadores vivos**. Como el montaje les forzó un objetivo a cada guardia a
unos tres bloques y no ejecutó un asedio natural iniciado por un jugador real, no concluyo que las muertes provengan
de una regresión del equipo o de la restauración de goals. El motivo de balance de esas muertes queda sin aislar; no
se hizo un cambio de combate sin evidencia que lo justifique.

**HIPÓTESIS ABIERTA DEL COMBATE (no medida como impacto)**: el arnés puso cada zombi a ±3 bloques en X/Z y le asignó
directamente a un guardia. Eso lo deja aproximadamente a 4,2 bloques en horizontal (5,8 en el caso registrado de
`y=67` frente a `y=63`), dentro del alcance **3–16** de `AggressiveZombieEntity.FireballAttackGoal` (L2136-2142); el
goal puede disparar en su primer tick si tiene línea de visión. El primer fundador murió unos **3,8 s** después del
spawn. La traza no registra línea de visión, proyectiles ni daño por fuente, así que la bola de fuego es una hipótesis,
no una causa demostrada. Para separar ese efecto de la pelea a corta distancia hace falta un control con objetivos
naturales y sin asignar `setTarget` desde el arnés.

**REFERENCIAS DE IMPLEMENTACIÓN** (líneas actuales): `VillageManager.preGenerate` 911-922 y
`entregarRemesaInicialSiHaceFalta` 935-949; `VillageStorage.remesaInicialDelAlmacen` 237-333;
`VillageGenerator.spawnGuardiasFundadores` 8018 en adelante; `VillagerGuardGoal.equipar` 796-833;
`VillageManager.manageNearby` 963-1013 y la restauración de goals 3702-3712; `VillageSavedData` persiste la marca de
entrega y los puestos creados. Estas referencias describen el código; los conteos anteriores proceden del servidor,
no de inferencias del código.

**LIMPIEZA Y ALCANCE**: el `A1RuntimeHarness.java` y el `gameDirectory` temporal de `build.gradle` se quitaron al
terminar. No se ensambló ni entregó un jar con el arnés. La medición es headless: no prueba el HUD, el cliente ni una
oleada natural cuyo reloj requiera un jugador conectado y próximo. A1 no se declara cerrada mientras siga vigente el
criterio anterior de cuatro fundadores vivos en el combate y la confirmación visual del jugador.

**COMPILACIÓN Y CHEQUEOS**: tras retirar el arnés, `.\gradlew.bat --info compileJava --rerun-tasks` recompiló todo
con `C:\jdk-21` y terminó `BUILD SUCCESSFUL`, exit 0. El cierre posterior con `.\gradlew.bat --info compileJava`
también dio exit 0 (`UP-TO-DATE`). `python tools\lint_aldea.py --strict` dio exit 0 (`lint aldea: OK (sin patrones
peligrosos)`) y `git diff --check` dio exit 0, sin salida. Los chequeos de cierre posteriores a este apunte volvieron a
confirmar exit 0 en compilación, lint estricto y diff check.

## Diagnóstico instrumentado de supervivencia A1 — 13-oct-2026

Esta nota conserva la fase 3 anterior como historial y agrega la repetición instrumentada. El criterio original no
cambia: **los cuatro fundadores deben sobrevivir los 2400 ticks del asedio controlado**. La fase 3 previa no lo pasó:
`phase3-controlled-siege.log:18,29` registra dos mensajes `Villager was slain by Aggressive Zombie`, y el resultado
final en `:51` registra cuatro zombis muertos, `guardKillTags=2` y solo dos fundadores vivos (puestos 0 y 3). El primer
mensaje ocurrió 3,8 s después de aparecer los asaltantes; el segundo, 18,1 s después. Esos mensajes nombran la clase
del atacante, pero no guardan `DamageSource`, proyectil ni UUID del causante. Por ello **no se puede demostrar para
cada una de esas dos bajas si fue melee, fireball u otro daño**. No se usa la hipótesis previa de fuego como explicación.

### Instrumentación y comparación controlada

Se añadió temporalmente, solo en `build/a1-combat-diagnosis-20261013-092402/src/`, un arnés que observó
`LivingIncomingDamageEvent`, `LivingDamageEvent.Pre/Post`, `LivingDeathEvent`, cambios de objetivo, creación/impacto de
proyectiles y estados periódicos de goals, `WALK_TARGET`, navegación, posición y velocidad. Cada evento conserva UUID,
atacante, entidad directa, `damageType`, monto antes/después de armadura y vida restante. No se modificó código de
combate de producción. El arnés fue compilado para ejecutar los servidores; su fuente y clase compilada se retiraron
después de las mediciones. Los logs íntegros permanecen en `build/a1-combat-diagnosis-20261013-092402/evidence/`.

Las primeras dos corridas (`DevilRpgA1CombatForced_...` y `DevilRpgA1CombatNatural_...`) compartieron semilla 4242,
reglas, equipo y posiciones relativas de los asaltantes; la generación nueva dejó a los fundadores en otras posiciones
que la fase 3 histórica. No las trato como réplica exacta. Para cerrar esa diferencia, las corridas canónicas fijaron
los fundadores en las posiciones de fase 3 — puestos 0 `(521,63,585)`, 1 `(517,63,595)`, 2 `(518,63,594)`, 3
`(521,63,585)` — y conservaron los mismos cuatro desplazamientos de asaltante y equipo. Se ejecutaron en dos mundos
nuevos con semilla 4242, dificultad normal, `dayTime=6000`, `doMobSpawning=false`, 13×13 chunks forzados y 2400
ticks. **La única variable entre la pareja canónica fue asignar `setTarget(guardia)` o dejar que actuaran los goals
naturales.**

| Mundo desechable | Objetivo forzado | Atacantes muertos / guard kill tags | Fundadores vivos al tick 2400 |
|---|---:|---:|---:|
| `DevilRpgA1CombatForcedHistorical_20261013-092402` | Sí | 4 / 2 | **4/4**, puestos 0–3 |
| `DevilRpgA1CombatNaturalHistorical_20261013-092402` | No | 4 / 3 | **4/4**, puestos 0–3 |

Evidencia: `forced-historical-layout-run-console.log:636,2637-2642` (inicio, resultado y atribuciones finales) y
`natural-historical-layout-run-console.log:638,3692-3701`. Ambas corridas terminaron `runServer` con exit 0 y cerraron
en el tick previsto. Identidad y estado de los cuatro fundadores justo antes de crear los asaltantes
(`forced-historical-layout-run-console.log:650-653`):

| Puesto | UUID | Rol | Vida inicial | Armadura |
|---:|---|---|---:|---:|
| 0 | `0671f706-e83c-4564-a896-da5de32ccbd1` | Espadachín | 20/20 | 7 |
| 1 | `28f9c673-8b7d-4b33-a139-89cac2325f69` | Arquera | 20/20 | 7 |
| 2 | `ae059662-3502-457e-9436-24b5b630a1dc` | Espadachín | 20/20 | 7 |
| 3 | `25e62612-dfb6-4db3-ba43-5f05841a0121` | Arquera | 20/20 | 7 |

Las mismas líneas muestran las cuatro piezas de cuero,
espada+escudo para 0/2 y arco+16 flechas para 1/3; el arnés confirma 10 de vida y 0,7 de atributo de ataque para cada
zombi (`:655-658`). En la pareja canónica los cuatro sobrevivieron tanto forzando el objetivo como sin forzarlo; el
fallo histórico **no se reprodujo**. Las dos corridas iniciales no canónicas también terminaron con 4/4 vivos
(`forced-target-run-console.log:3333`, `natural-target-run-console.log:2429`), aunque su resultado de bajas enemigas fue
distinto y no sustituye la pareja histórica.

### Daño y atribución que sí quedaron medidos

- En la repetición forzada con posiciones históricas, la arquera del puesto 1 recibió cinco golpes directos
  `damageType=mob` de un `devilrpg:aggressive_zombie`; cada golpe tuvo 0,7 de daño original y 0,514 aplicado tras
  armadura (ticks 100, 120, 140, 177 y 197; `forced-historical-layout-run-console.log:751,807,870,980,1021`). Sobrevivió
  con 19,871/22,440. Los golpes al espadachín 0 fueron 0,7 y los bloqueó con escudo (por ejemplo `:755,811`). No hubo
  eventos de muerte para ningún fundador en ninguna repetición histórica.
- Hubo creación de fireballs. En la repetición forzada, la bola del atacante asignado al puesto 1 impactó un bloque en
  tick 92 (`forced-historical-layout-run-console.log:684,722`); otra bola alcanzó un aldeano ordinario, no un fundador,
  en tick 608 (`:1646,1649`), con 5 de daño aplicado y 12,2/20 de vida restante. En la primera pareja no canónica,
  un fireball causó 5 de daño y mató a un aldeano ordinario en
  tick 1261 (`forced-target-run-console.log:2054,2056`). **No se observó un impacto de fireball contra fundador**, por
  lo que esto no demuestra que el fuego causara las dos muertes históricas.
- En la pareja no canónica sí se midió fuego amigo entre guardias: en tick 82, las flechas de las arqueras 1 y 3
  impactaron a los espadachines 0 y 2 y aplicaron 6,02 de daño a cada uno
  (`forced-target-run-console.log:690,693-697`). No hubo muerte. La pareja con posiciones históricas no reprodujo esos
  impactos sobre fundadores. Es una causa concreta de daño no letal en aquella geometría, **no una causa demostrada de
  las bajas de fase 3**. `CommonForgeInteractionEventSubscriber.esFuegoAmigo` (L370-382) solo reconoce dueño/minions
  `ITamableEntity`; una flecha guardia→guardia no queda cancelada por el filtro actual de
  `onLivingHurtEvent` (L335-349). Candidato mínimo si se decide corregir ese daño medido: cancelar daño entre guardias
  del mismo pueblo. No se aplicó porque no explica las bajas históricas ni fue necesario para pasar supervivencia.
- La diferencia `muertos - guardKillTags` quedó explicada por la fuente de muerte en cada repetición canónica. En la
  forzada, dos zombis murieron por ataques de guardias (un espadazo de slot 0 y una flecha de slot 1) y dos por el
  gólem de hierro (`forced-historical-layout-run-console.log:2637-2642`): 4 muertos, 2 tags. En la natural, tres fueron
  muertos por guardias (dos melee y una flecha) y uno por un aldeano-zombi (`natural-historical-layout-run-console.log:
  3696-3701`): 4 muertos, 3 tags. `CommonForgeInteractionEventSubscriber.onGuardiaMata` (L474-480) incrementa el tag
  solo si el atacante que informa el `LivingDeathEvent` es un guardia; el total de bajas incluye otras entidades.
  La fase 3 histórica anterior no guardó el atacante de cada zombi, por lo que no se atribuyen retrospectivamente sus
  dos bajas sin tag al gólem.

### Lectura y estado

La fase 3 anterior permite afirmar que cada fundador muerto recibió un golpe atribuido en el mensaje a
`Aggressive Zombie`; no conserva fuente, cantidad ni proyectil. La pareja instrumentada con sus posiciones no produjo
muertes y sí separa con eventos las fuentes reales de daño. Por tanto, **la causa exacta de las dos bajas antiguas
sigue sin determinar**. No hay evidencia que sustente fireball, conflicto de navegación o fuego amigo como causa de
esas bajas. Lo medido en melee y fireball contra otras víctimas no sustituye el evento ausente. No se hizo un cambio de
combate especulativo.

El gate de cuatro supervivientes **pasa en ambas corridas canónicas**; los otros gates A1 constan verdes en la
ejecución autónoma anterior de esta misma sección. La baja antigua queda como incidente histórico no reproducido, no
como evidencia de que el arreglo actual falle. Se conserva el paso de confirmación visual pendiente indicado arriba.

**Referencias de código actuales**: `AggressiveZombieEntity.registerGoals` L985-1028 (melee, fireball y selección de
aldeanos/gólems); `FireballAttackGoal` L2134-2202 (rango 3–16, visión y timer); `VillagerGuardGoal.tick` L374-403,
`buscarEnemigo` L567-620, ataque de espada L670-681 y arco/flecha L684-739; protección y atribución de muerte en
`CommonForgeInteractionEventSubscriber` L335-382 y L474-480. Los números de daño y los supervivientes de arriba
proceden de los logs del servidor, no de inferencia de esas referencias.

## A1 — muro, pozo cuadrado y render de guardias — 13-oct-2026

Esta nota conserva las medidas anteriores de supervivencia. A1 sigue abierto: la aceptación histórica de los cuatro
fundadores no reemplaza la prueba de que el asedio pueda abrir el muro, ni confirma el render en cliente.

### Muro: geometría y corrección

Antes del cambio, `AggressiveZombieEntity.esLaMuralla` aceptaba solo `distSqr == 62²` (`MURALLA_ANCHO=0`) y una banda
vertical de `cota-1` a `cota+6`. La fuente del anillo (`VillageGenerator.anilloDelMuro`) no genera un círculo de
bloques a distancia 62: muestrea 720 ángulos, redondea X/Z y rellena los saltos con pasos cardinales. Una simulación
estática de ese algoritmo en el centro dado del pueblo `(614,598)`, radio 62, produjo **496 columnas únicas**, con
radios de centro de bloque entre **61,074 y 62,801**; solo **4/496** están exactamente en radio 62. Hay 228 columnas
en radio ≤62 y 264 en radio >62. Esto explica por qué la igualdad radial no identifica la construcción completa.
Es un cálculo reproducido a partir del código, no una nueva medición dentro del mundo del jugador; las radios 62,0–62,3
reportadas por el jugador son compatibles con una parte del anillo, no describen su extensión completa.

La corrección usa `VillageGenerator.columnasDelAnilloDelMuro`, que expone el mismo anillo que consume `fence`, y lo
cachea por centro en cada asaltante. `esLaMuralla` ahora exige pertenencia a esa columna, Y entre `cota` y `cota+3`, y
el material/capa que el generador coloca: tronco de roble en `cota..cota+1`, adoquín hasta `cota+3`, escalera de
adoquín en `cota+3` o panel del portón en `cota..cota+2`. `breakBlockAt` permite los troncos de esa firma exacta y
sigue rechazando los demás troncos y hojas. Así la cara interior rasterizada del muro puede pasar y las celdas
ordinarias interiores continúan protegidas. En la simulación, el vecino interior más cercano que no pertenece al
anillo llega a radio **61,400**; el vecino exterior más cercano está en **62,482**. El exterior sigue sujeto a la regla
previa de campo abierto; los troncos exteriores que no sean el muro siguen bloqueados por el filtro de madera.

El presupuesto `TUNEL_PRESUPUESTO=40` no cambió. Esta corrección elimina el fallo geométrico y la exclusión de los
logs del muro, pero no se ejecutó una prueba controlada de asedio para medir si 40 bloques bastan después del arreglo;
esa suficiencia queda pendiente del Harness. Tampoco se ejecutó un servidor Minecraft en esta actualización.

### Pozo cuadrado de `(584,627)`

Con el centro de aldea dado `(614,598)`, el eje secundario `MINA_OFFSET_2=(-33,+29)` queda en `(581,627)`; el centro
aproximado del hueco está 3 bloques al este y dentro del radio 6 de `estaSobreElPozo`. El minero puede excavar: el
segundo pozo se selecciona cuando el primero llega al tope, `MINA_RADIO=4` describe una ruta cuadrada de 32 celdas
alrededor del eje, y `VillagerMinerGoal.picarLaCeldaDelCaracol` limpia la celda y hasta tres bloques de altura mediante
`picarYRecoger`. Sin embargo, esa ruta es el perímetro de una caja 9×9 que desciende por pasos; por sí sola no prueba
que el hueco observado de 7×7, desplazado 3 bloques, proceda de ella.

`estaSobreElPozo` solo evita que las reparaciones de superficie vuelvan a tapar aire cerca de cualquiera de los dos
ejes. `esCeldaDeLaMina` hace lo mismo con el aire bajo el suelo; ni una ni otra excava. El generador sí coloca aire en
planos, edificios y pasos, pero sus llamadas consultadas son parte de geometrías concretas, no una orden general para
excavar ese punto. `asegurarLaMinaDelPueblo` pone la caseta de 7×7 y la boca del eje primario; no construye la segunda
caseta. `despejarElPozoDeLaMina` solo reabre celdas que ya tienen una pieza de mina. La proximidad al eje secundario
hace plausible una relación con el minero, pero sin coordenadas exactas de las 49 celdas, historial de bloques ni
registro del pozo activo no se puede atribuir la cavidad. No se rellenó ni alteró terreno; el origen e intención siguen
sin resolver.

Los logs locales disponibles precisan el límite de esa evidencia: `run/logs/latest.log` registra la boca primaria en
`(647,70,569)` para el centro `(614,598)` en L105, pasos del caracol por `(651,66,566)` a `(651,64,570)` en L317-352,
y una galería a X=651 en L1682-1764. No encontré coordenadas 581/584 con Z=627 ni entrada del eje secundario en
`latest.log` o `debug.log`. Ese historial muestra trabajo del pozo primario, pero no excluye actividad posterior que
no esté en esos dos archivos ni prueba quién abrió la fosa.

### Armas en mano: sincronización y render

La marca de guardia usa `ModCapabilities.VILLAGER_GUARD`, una attachment `Integer` con `.sync(VAR_INT)`. El alistamiento
escribe 1/2 para espadachín/arquero antes de `addFreshEntity` en la ruta de fundación; NeoForge 21.1.249 sincroniza
attachments al actualizar y vuelve a incluirlas en el paquete inicial de emparejamiento de la entidad. Lo confirma la
implementación de `AttachmentSync` y la llamada a `syncInitialEntityAttachments` en `ServerEntity.sendPairingData` del
artefacto combinado 21.1.249. En el cliente, `VillagerGuardGoal.esGuardia` toma esa marca; el renderer de aldeano se
registra para `EntityType.VILLAGER`, delega a vanilla solo si la marca no identifica al guardia y añade
`HumanoidArmorLayer` y `ItemInHandLayer` para el guardia.

El recorrido de sincronización y la identificación cliente son coherentes en estático; no encontré un defecto concreto
que justifique tocar el renderer. Tampoco se reprodujo la ausencia de objetos en cliente: que el servidor registre el
equipo demuestra la posesión, no que se haya dibujado. No se cambió el render ni la entrega de equipo; la observación
visual sigue pendiente.

**Referencias actuales**: `AggressiveZombieEntity` L125, L311-355 y L545-612; `VillageGenerator` L2931-3055,
L3530-3630, L3654-3755, L6968-7000, L7218-7310 y L7437-7500; `VillagerMinerGoal` L275-280 y L855-1065;
`VillagerGuardGoal` L212-245; `ModCapabilities` L77-85; `VillageManager` L3565-3578 y L3670-3697;
`VillageGenerator.spawnVillagerAt` L7762-7788; `GuardVillagerRenderer` L46-66 y
`ClientModRegistryEventSubscriber` L100-103. Solo la corrección de geometría del muro es cambio de producción; los
resultados de terreno, supervivencia y dibujo descritos aquí no sustituyen una verificación de juego.

Validación local posterior al cambio de producción: `JDK_JAVA_OPTIONS=-Djdk.net.unixdomain.tmpdir=C:\Windows\Temp`
fue heredada por `.\gradlew.bat --info compileJava` y el toolchain compiló con `C:\jdk-21` (21.0.7), exit 0;
`python tools\lint_aldea.py --strict`, exit 0; `git diff --check`, exit 0. El cierre no incluye prueba de juego.


### Seguimiento — decisión de brecha antes de destruir (13-oct-2026)

El reporte Harness compartido para dos corridas cuenta **12 bloques de material del muro destruidos** y **0**
mensajes `ABRE BRECHA en el muro`. Sitúa esos candidatos en columnas del anillo y capas válidas según su escena
estática, pero sus coordenadas y registros individuales no están en los artefactos disponibles en este checkout.
No puedo asignar una fila de ejecución a cada posición ni confirmar si el centro o la cota del servidor diferían.

Sí se encontró un defecto concreto en la ruta común: `breakBlockAt` llamaba `destroyBlock` y después volvía a
llamar `esLaMuralla`; este método lee el bloque actual y exige material y capa del muro. Una posición que acaba de
vaciarse ya no cumple el material, así que el evento se perdía aunque la evaluación previa fuera válida. Además,
se ignoraba el booleano de `destroyBlock` y el método devolvía éxito de todas formas. Esto explica directamente la
ausencia de evento para un bloque válido destruido; sin las coordenadas y trazas del proceso no demuestra por sí
solo la clasificación de los doce casos.

`AggressiveZombieEntity.breakBlockAt` (**L315-377**) ahora copia la posición y lee el `BlockState` antes del cambio.
Calcula una sola `EvaluacionMuro` con la cota y el centro vigentes; ese mismo `esMuro` decide la protección y el
evento. `ABRE BRECHA` se escribe solo si `destroyBlock` devuelve `true` y la evaluación previa era válida. Una
rotura fallida no se informa como éxito. `registrarDecisionMuro` (**L380-395**) deja atacante, posición atacante,
objetivo, estado, centro, cota, `dy`, columna del anillo, capa, material, resultado de destrucción y decisión.
`evaluarMuro` (**L592-614**) conserva la pertenencia exacta al anillo y las capas y materiales. La regla de
protección interior sigue en `protegidoPorLaAldea` (**L644-664**). El evento depende de destruir un bloque; pasar
por un portón abierto sin destruirlo no lo genera y la entrada sigue separada de la brecha. No se tocó
`TUNEL_PRESUPUESTO=40` (**L112**): las doce destrucciones no demostraron agotamiento.

**Estado de verificación:** el defecto post-destrucción está confirmado por inspección del control de flujo; el
arreglo y la nueva traza aún no se han probado en Minecraft o Harness. El próximo Harness debe comprobar, para cada
caso, bloque previo válido, `destroyBlock=true` y la misma posición en exactamente un `ABRE BRECHA`. También debe
probar una posición interior ordinaria, un portón abierto sin destrucción, una columna ajena al anillo y material o
capa inválidos. Hay que registrar el centro y la cota reales para resolver la hipótesis pendiente. A1 sigue abierto;
la aceptación histórica no se modifica.

### A1 — el evento de brecha, medido en ataques reales (13-oct-2026)

> Continúa §«Seguimiento — decisión de brecha antes de destruir» (arriba): aquello era inspección de flujo de control;
> **esto es la ejecución**. No repite la geometría del muro ni la ruta del renderer: ver §«Muro: geometría y
> corrección» y §«Armas en mano: sincronización y render».

Cuatro mundos desechables (`run/muroR-a1…`, `-b1…`, `-c1…`, `-d4-142619`, semilla 4242, puerto 25591), arnés temporal
en `.../debug/` borrado al terminar. `run/saves/New World` no se tocó.

- **Anillo contra la regla** (dos mundos, resultados idénticos): **496** columnas de anillo, radios **61,07–62,80**;
  **1472** bloques de muro reconocidos, **0** no reconocidos, **0** falsos positivos, **0** capas o materiales fuera
  de lo declarado.
- **Brecha válida**: en los dos casos, estado previo de muro + `destroyBlock=true` + paso a aire, y **exactamente un**
  `ABRE BRECHA` por caso (`decisionBrecha=EMITE_BRECHA` 2 veces, evento 2 veces).
- **Candidato inválido**: tronco de roble en columna del anillo pero `dy=6` → `esMuro=false`, sin destrucción, sin
  evento; tierra en columna del anillo en capa válida → `esMuro=false`, sin destrucción, sin evento.
- **Destrucción fallida**: elegible antes, bloque retirado antes de la llamada → `destroyBlock=false`, sin evento.
- **Protección interior**: **0 de 119** bloques del interior destruidos.
- **Dos asaltos reales** (8 `devilrpg:aggressive_zombie` por corrida, uno cada 10 ticks, cardinales y diagonales):
  corrida con portones cerrados → **37** bloques de muro destruidos y **37** eventos; corrida con portones abiertos
  → **38** bloques de muro y **38** eventos. En total **77 bloques de muro destruidos y 77 eventos** (28 troncos,
  10 adoquines, 6 paneles de portón y el resto adoquín/tronco), sin ninguna destrucción de material de muro sin su
  evento y sin ningún evento sin su bloque.
- **Portón abierto sin destruir**: prueba determinista con el portón forzado abierto (bloque
  `porton_doble[…open=true]`, `columnaAnillo=true`, `esMuro=true`): **1** entrada registrada, **0** `ABRE BRECHA`,
  **0** bloques destruidos. Pasar por la puerta no se etiqueta como brecha; el portón sigue siendo material de muro si
  se rompe.
- **Presupuesto**: `TUNEL_PRESUPUESTO=40` no cambió y **no se agotó** en ninguna de las dos corridas (los asaltantes
  terminaron en `tunel 40/40`). La suficiencia del presupuesto **no queda demostrada** por estas corridas.

### A1 — Exp. 3: la depresión del terreno nace en la GENERACIÓN (13-oct-2026)

> Complementa §«Pozo cuadrado de `(584,627)`» (arriba), que era análisis de fuente y simulación geométrica. Aquí hay
> mundos desechables reales. No repite las referencias de código ya listadas allí; añade las que sostienen lo medido.

**Búsqueda de cota** (mundos `run/p3-cota-*`, borrados): semilla 4242 → cota **63**; 777 → **63**; **12345 → 71**;
2024 → **88**. Se usó **12345**: centro real `(661,71,533)`, cota **71**, eje del pozo 2 (`MINA_OFFSET_2=(-33,+29)`)
en **`(628,71,562)`**. Los primeros pasos del caracol de ese pozo salen en `(698,70,500)`, `(698,69,501)`,
`(698,68,503)`… — **70 bloques en X del eje de la caseta**: el anillo no es concéntrico con `MINA_OFFSET_2`.

**Línea base SOLO generación** (medida en el mismo tick en que `preGenerate` termina, así que ningún minero ha tenido
un tick propio). Rejilla 9×9 alrededor de `(628,71,562)`:

- Aire por debajo de la cota: **11 celdas**, repartidas `y61=4 y62=4 y63=4 y64=4 y65=4 y66=2 y67=1`, con
  `y68..y70=0`. En el 9×9, `dy` de la cota: 81/81 de aire en `y+3..y+1`, 80/81 en `y+0` y `y−1`, y 1, 2 y 4 celdas en
  `y−4`, `y−5` y `y−6/−7`.
- Coordenadas exactas de esas 11 celdas: columna **x=624** (Δx = −4 del eje), de `y=67` a `y=61`, ensanchándose al
  bajar (`y67` 1 celda; `y66` 2; `y65..y61` 4, de `z=563` a `z=566`).
- Lectura directa de bloques (`run/p3-base-12345`): **el techo está sellado**: primera celda no-aire en `y=70` (piedra)
  en todo el 9×9, y la cavidad queda **debajo**; no hay ninguna celda abierta al cielo.
- **Perfil por radio**: columnas por debajo de `cota−1` = **0 en todos los radios 0..8** (el criterio de radio se mide
  desde el eje de la caseta, que no es el centro del anillo; el pozo real cae a Δx = −4, es decir en el anillo
  `r=4`).
- **Seguimiento**: la misma medida a los **260, 660 y 1260 ticks** de actividad autónoma dio **exactamente los mismos
  números** (11 celdas, misma distribución por capa). La minería no alteró nada de esto en la ventana medida.

**Comparación con el mundo del jugador** (solo lectura, `run/saves/New World`, centro `(614,598)`, cota 68, eje
`(581,627)`): el material del 9×9 tiene **27 celdas de aire en y=67**, el interior por `x 578..584 / z 624..630`
está **sólido a y=67 = cota−1**, y hay **dos ranuras de 1 bloque de ancho** en los márgenes (x=577 hasta y=61; x=585
hasta y=63/64) más la fila `z=623` en escalera 61→64. Es decir: **misma firma** —depresión profunda, confinada al
anillo de columnas, con el interior a la cota— pero con la superficie **abierta al cielo**.

**Conclusión**: la depresión **se reproduce en la generación** y es **independiente de la actividad autónoma** en las
condiciones probadas; el minero queda **descartado** como causa (en el mundo del jugador solo 6 de 136 celdas de aire
están a distancia Manhattan ≤1 del camino del caracol, 13 de 20 pasos sin abrir, y los 32 pasos de caracol registrados
en su sesión están todos en el pozo 0). La **variante abierta del mundo del jugador NO se reprodujo**. Mecanismo
candidato, **no demostrado**: el guardián `estaSobreElPozo` (`VillageGenerator` **L3622-3631**) **no tiene test de
altura** —protege la columna entera dentro de `MINA_POZO_RADIO=6`— y lo consultan el relleno del nivelado
(**L6332-6334**) y el tapagujeros `sellarSuelo` (**L6405-6407**), así que una depresión natural dentro de ese radio
nunca se rellena hasta `cota−1`; su hermano `esCeldaDeLaMina` (**L3598-3612**) sí excluye la capa de superficie. No se
cambió `estaSobreElPozo`, `sellarSuelo` ni la geometría de la mina: **sin una prueba que demuestre el defecto, no se
aplica corrección especulativa** (el mismo guardián existe para que el pozo no se selle; el comentario **L6399-6404**
documenta ese fallo ya medido).

### A1 — armas en cliente: verificación PENDIENTE, sin corrección (13-oct-2026)

> Detalle de la ruta y las referencias en §«Armas en mano: sincronización y render»; aquí solo el estado de evidencia.

- **Servidor**: los cuatro fundadores salen con equipo y `equipado=true`; los registros listan pieza a pieza casco,
> peto, grebas y botas de cuero, y espada de madera + escudo o arco. Un guardia fundador consta además como atacante
> en una muerte de guardián de guarida, es decir el arma se usó. **Equipo en el servidor ≠ equipo dibujado en el
> cliente.**
- **Cliente**: la ruta es coherente en estático (attachment `VILLAGER_GUARD` con `.sync`, `esGuardia` en cliente,
> `GuardVillagerRenderer` que delega a vanilla solo si la marca no identifica al guardia y añade
> `HumanoidArmorLayer` + `ItemInHandLayer`). No apareció ningún defecto concreto que justifique tocar producción.
- **No se reprodujo en un cliente real**: el intento de puente de interfaz falló. **No se lanzó `runClient`** porque
> su directorio de juego no está aislado de `run\saves` y la restricción de esta tarea prohíbe abrir o modificar el
> mundo del jugador. Por eso la observación visual queda **NOT RUN**, no PASS ni FAIL.
- **No se aplicó ninguna corrección** de renderer, de sincronización ni de entrega de equipo.

**Estado de A1 tras esta fase**: la muralla y la emisión de brecha quedan **medidas en juego**; la depresión queda
**documentada sin corrección especulativa**; el dibujo del arma en cliente sigue **pendiente de una corrida de cliente
aislada**. **A1 sigue ABIERTO**.

## A2 — Reglas medidas sobre adquisición de objetivo y línea de vista (15-oct-2026)

Estas tres reglas salen de bugs **medidos** con el arnés `build/a2n/A2NavHarness.java`, no de teoría.

**1. Un zombi agresivo NO adquiere un objetivo que no ve, y eso es correcto.**
`NearestAttackableTargetGoal` usa las condiciones por defecto, que **exigen `Sensing.hasLineOfSight`**;
`Sensing.hasLineOfSight` consulta sus cachés `seen`/`unseen` y, si el objetivo no está en ninguna, cae a un
**raycaste real** (`Mob.hasLineOfSight`). Consecuencia obligatoria: si un test coloca al objetivo **detrás de un
bloque a la altura de los ojos**, no habrá adquisición, `getTarget()` será `null`, `PursueTargetGoal.canUse()` será
`false` y el zombi se quedará quieto. **Medido** en `a2n-20261015-115326`: `vistaCruda=false`, `target=null` en
**629 transiciones seguidas** después de reubicar al jugador de pega, porque el ayudante del arnés limpiaba el
pasillo solo a la altura de los pies. Al despejar también por encima de la cabeza, la adquisición ocurre en ~4
ticks. **Antes de culpar al planificador o al arbitraje de goals, comprobar `hasLineOfSight`.**

**2. «Objetivo válido pero ningún goal activo» NO implica un bloqueo del selector.**
Hay que distinguir dos cosas que se parecen: (a) `canUse()` falso porque `getTarget()` es `null`, y (b) `canUse()`
verdadero pero el selector no deja entrar el goal por flags/prioridad. Se distinguen haciendo la **misma pregunta
que el juego**, `WrappedGoal.canBeReplacedBy`, contra los goals que ya corren. **Medido:** en todos los atascos
`puedeEntrar=true canUse=false`, es decir **no había conflicto de flags**; la causa era (a). Nota: cuando el goal
**ya está corriendo**, `canBeReplacedBy` contra sí mismo da `false` — eso es lo normal y no es un bloqueo.

**3. El daño NO se puede validar con un `FakePlayer` — usar un objetivo real.**
Medido en `a2n-20261015-131854`: dentro de rango (`d2=2.565 < 4.0`), `PursueTargetGoal` corriendo (`enRango=true`,
`attackTicks=11`), objetivo `player`, `puedeAtacar=true` e `invulnerable=false`, y sin embargo **`doHurtTarget`
devuelve `false` en 6 llamadas forzadas, con 0 de daño y la salud clavada en 20.0**. La rama de ataque se ejecuta;
lo que falla es el objetivo. Con un **aldeano real** el mismo camino hace daño: `a2n-20261015-132637` →
`10.80` de daño, salud `20.0 → 9.20`; `a2n-20261015-133257` → 3 golpes, salud `20.0 → 3.70`.
Reglas: (a) un resultado de caza con `FakePlayer` es evidencia de **IA de persecución**, nunca de login, red, ciclo
de vida de asedio ni de daño; (b) **`attacked=true` hay que medirlo con el evento**, no inferirlo de la distancia;
(c) llamar a `doHurtTarget` fuera del ciclo de la IA da daño reducido (0.7 frente a 7.80) porque respeta el tiempo
de recarga, así que una cifra suelta de 0 no demuestra un fallo.

**4. Los finales de línea cuentan como cambio de fichero en este repo.**
`.gitattributes` declara `text eol=lf` para el código, así que insertar líneas con CRLF hace fallar
`git diff --check` («trailing whitespace»). Pasó con `PlayerCapabilityForgeEventSubscriber.java` y se corrigió
normalizando el fichero a LF: con `git diff --ignore-cr-at-eol` el cambio semántico siguió siendo **exactamente las
5 líneas** previstas. Comprobación obligatoria antes de dar por bueno un cambio.

**5. La navegacion propia no sustituye a PathNavigation a medias.**
El paquete com.chipoodle.devilrpg.entity.nav (NavState/NavRoute/NavObstruction/NavPlanner/NavExecutor) es el
reemplazo planificado, y su regla central es que **un solo componente llama a moveTo**. Mientras siga habiendo
goals que navegan por su cuenta, el ejecutor unico no sirve: primero hay que quitarles MOVE o hacer que envien
objetivos. Regla practica: si aparece un segundo moveTo en un goal, la migracion no esta hecha.

**6. Un presupuesto duro de expansiones no es opcional.**
Una version anterior del planificador gasto 9 anillos x 6x nodos en un solo tick y provoco
ServerHangWatchdog: A single server tick took 60.00 seconds con apagado forzado. Cualquier busqueda nueva debe
llevar tope de expansiones por busqueda y repartirse entre ticks; NavPlanner.plan lo exige como parametro.

## I291-bis · El golem de la aldea cabe entero, no solo en la celda de los pies (22-oct-2026)

**Regla:** el spawn del golem de producción debe validar la **caja de colisión completa** de `EntityType.IRON_GOLEM`
(1,4 de ancho), no solo que la celda de pies y la de cabeza estén libres. Además, la celda debe quedar **fuera de la
huella 7×7 del kiosco** (`KIOSCO_RADIO = 3`), tener **apoyo sólido** debajo y no solaparse con ningún poste.

**Causa medida:** el candidato histórico `center.offset(4,0,4)` tenía aire en pies/cabeza y suelo debajo, pero la caja
del golem se extendía hasta el poste de `center+(3,3)`. El golem nacía dentro del pilar y se asfixiaba.

**Implementación:** `VillageGenerator.celdaLibreParaElGolem(level, alrededor, kiosco)` recorre anillos deterministas
hasta 6 bloques, descarta la huella del kiosco y llama a `golemCabe(...)`; esta construye la AABB con
`EntityType.IRON_GOLEM.getWidth()/getHeight()`, exige `level.noCollision(caja)` y `getBlockState(p.below()).isSolid()`.
Si no hay candidato, registra un aviso y **no spawnea** en el sitio inseguro.

**Evidencia:** `golem-fresh-20261022-1920`, semilla 9201, mundo desechable sin `devilrpg_villages.dat`, aldea generada
por `VillageManager.preGenerate` en `(80,97,0)`, kiosco `x=77..83, z=-3..3`, golem `(83,97,5)`, `collision=false`,
`support=true`, vivo 200 ticks. Los tres runs previos sobre copias de A5SMOKE dieron el mismo resultado seguro.

**Límite:** no es cobertura multi-semilla exhaustiva; una aldea nueva y tres copias del fixture.

## R4-bis · El asedio S5 aceptado y el falso «no hay raiders» (22-oct-2026)

**Regla:** un fallo de raiders ausentes en el arnés no se atribuye a producción sin traza de inserción y retirada.

**Diagnóstico:** `spawnWave` insertaba 8/8 (`present=true`), pero `Mob.checkDespawn()` los retiraba con
`RemovalReason.DISCARDED` en el primer tick porque el mundo desechable estaba en **Peaceful**. El fixture S5 pasa a
**Normal**; con eso la oleada sobrevive, los guardias combaten y la aldea se salva.

**Fallo real corregido:** `VillagerGuardGoal.sePuedeEstar` recibía `null` desde `VillageManager.casillaDeLaCalle()` y
lanzaba NPE. Ahora rechaza `null` antes de consultar el mundo.

**Evidencia:** `r4golem-20261022-1900`, semilla 9101: 8/8 vivos, brechas, guardia arquero disparando y muriendo,
`Aldea 0 salvada`, `TERMINAL_S5 fallen=false resolved=true tick=4237`, 200 ticks post-terminal.

**Límite:** PASS del escenario S5; no se generaliza a toda configuración de asedio ni a la partida real del jugador.

## A1-CLIENT · Los cuatro fundadores se ven equipados en el cliente (22-oct-2026)

**Regla:** el equipo del servidor no sustituye la observación visual. La aceptación A1-CLIENT exige ver arma y
armadura en un cliente gráfico real.

**Run:** `a1client3-20261022-2040`, A5SMOKE desechable, semilla 9101, cliente aislado con `gameDirectory`.
Evidencia: `build/a5-closure/a1client3-20261022-2040/profile.png` y `profile_zoom.png`.

| Puesto | UUID | Servidor | Cliente |
|---|---|---|---|
| 0 espadachín | `b9d89ce2-65cd-4814-bc39-c90b5a38ab08` | wooden_sword + shield + leather x4 | armadura, escudo y espada visibles |
| 1 arquero | `22802a3c-4a1e-43b9-b3c8-7fbe14a392f5` | bow + leather x4 | armadura y arco visibles en perfil |
| 2 espadachín | `7b0b24ce-2e72-4652-9621-9b5bfa5f0d31` | wooden_sword + shield + leather x4 | armadura, escudo y espada visibles |
| 3 arquero | `6838dc4b-6953-4971-b3ed-3db99739b6fb` | bow + leather x4 | armadura y arco visibles |

**Diagnóstico de la primera vista:** desde el frente el arco del puesto 1 quedaba oculto por el cuerpo. La vista de
perfil lo mostró; no era un fallo de asignación, sincronización ni renderer. No se cambió producción.

**Límite:** cuatro fundadores de un mismo mundo/fixture; no se generaliza a todas las profesiones ni a todos los
ángulos de cámara.

## I388 · El nivelado limpia el terreno flotante por encima donde no hay estructura (22-oct-2026)

**Regla:** dentro del footprint de la aldea (`LEVEL_RADIUS = 64`, 129×129 columnas), el recorte de nivelación debe
retirar **todo el terreno natural** que quede por encima de la cota, aunque haya un hueco de aire debajo o una
estructura en la base. Debe detenerse al llegar a una estructura o árbol para no perforar lo construido.

**Causa:** el bucle antiguo recorría de `baseY` hacia arriba y hacía `break` en el primer bloque no recortable. Un
hueco de aire bajo un resto flotante cortaba el recorrido; una estructura en la cota impedía limpiar lo que flotaba
encima. Quedaban parches de tierra suspendidos.

**Implementación:** `VillageGenerator.nivelar` recorre ahora de `g-1` hacia abajo hasta `baseY`, salta aire y retira
`esTerrenoRecortable`, deteniéndose en estructura/árbol. El footprint y el talud exterior no cambian.

**Evidencia:** `terrain4-20261022-2240`, A5SMOKE2 nueva, semilla 9201, centro `(80,97,0)`, cota 97. Cuatro parches de
tierra sembrados dentro a `y=117` y uno fuera en `x=155`; pase `levelTerrain` de producción; scan completo 129×129 en
`y=99..157`: `residual=0`, `seededGone=true`, `outsideKept=true`.

**Límite:** el reto se inyectó después de generar la aldea y se repitió el pase de nivelación; no es una matriz de
todos los relieves pre-generación.

## GOLEM-MOVEMENT · La bajada al suelo también debe medir el ancho (22-oct-2026, PARCIAL)

**Estado:** el defecto reportado de asfixia **al pasar junto a un pilar** sigue **NO REPRODUCIDO** en movimiento
controlado. No se declara cerrado.

**Evidencia:** `golemnav1-20261022-2340` (objetivo centro; terminó en `(81,68,2)`, salud 100, sin intersección) y
`golemnav2-20261022-2350` (objetivo este; rodeó por `x=84-85`, salud 100, sin intersección). El tercer intento,
`golemlower1-20261022-2320`, no ejerció `bajarElGolemAlSuelo`: el golem quedó a `y=73`, no descendió a la cota.

**Hallazgo estático:** `VillageManager.casillaAlSueloDeLaPlaza` comprobaba solo pies/cabeza y empezaba en
`kioscoRadio()+1`; con 1,4 de ancho podía solapar un poste de ±3. Se añadió la validación de la AABB completa con
`level.noCollision(...)`.

**Límite:** falta un fixture que cree un golem realmente por encima de la cota y confirme que
`bajarElGolemAlSuelo` lo mueve a una celda sin solape. Hasta entonces, la corrección es defensiva y no una aceptación
runtime del síntoma original.

## L2 · Prioridad interior sobre exterior, verificada con el selector real (23-oct-2026)

**Regla:** con un árbol interior y otro exterior válidos al mismo tiempo, el selector de producción debe iniciar
`VillagerLumberjackGoal` y elegir el interior.

**Evidencia:** `l2iso2-20261023-0600`, A5SMOKE2 semilla 9201. El jugador de prueba se aisló con índice de objetivo
`-1` (el bucle `0..index` de `manageNearby` queda vacío); el mundo siguió con generación y flete de producción.
`attack=false`, UUID `db378b34-...`, `[L2-CANUSE]` y `[L2] START fase=TALAR target=(36,98,-17)`, con el interior
`(36,98,-38)` y el exterior `(145,98,0)` válidos.

**Límite:** el árbol elegido no fue el `(36,-38)` nominal sino otro árbol interior de la arboleda completa.

## A2-SUCESOR · Identidad A* y aceptacion (25-oct-2026)

Toda arista aceptada debe conservar la misma identidad entre la celda validada, las estructuras A*, la cola, la
meta y el nodo reconstruido. Evidencia aislada: `drop11-20261025-0020`. Un PASS de fixture aislado no sustituye
A2. Mantener separadas: (1) tests puros, (2) fixtures A5, (3) raid A2 completo. Entrar en radio, una ruta de
reemplazo o un DROP sin avance no prueban cruce horizontal de muralla ni llegada al interior. A2 sigue BLOCKED
por el centro no acordado del harness protegido.

## INVARIANTE I-RECOVERY (26-oct-2026)

A village maintenance skip during attack/enemies-inside must schedule a bounded recovery poll. Recovery reuses
registered goals and never forces a goal to run; it must not duplicate goals, reset cooldowns, or clear valid
routes. Guards are excluded from ordinary profession recovery. See PROFESSION-RECOVERY.md.

## INVARIANTE FORESTAL — Block 1 cerrado (05-nov-2026)

La aceptación completa de silvicultura está en
`docs/autonomous-village/FORESTRY-BLOCK-1-ACCEPTANCE.md` (A1–A7 PASS; referencias
de runtime 62/65, 27, 57/58 y 81). Invariantes que no deben romperse:

- cada `VillagerLumberjackGoal` posee su propio `ForestryTaskController`;
  `complete()` es idempotente y `stop()` libera solo la asignación propia;
- el planificador interior usa el centro autoritativo de la aldea, no la posición
  del aldeano; el cursor persiste entre lotes y entregas ordinarias;
- el progreso de navegación se mide por movimiento físico real, nunca por
  recreación de ruta o cambios de paso; el fallo terminal marca el punto antes
  de limpiar la asignación;
- la entrega ordinaria no reinicia el planificador;
- la separación interior/arboleda y el presupuesto de 256 columnas se mantienen;
- la interrupción del GoalSelector no debe afectar el controlador de otro aldeano.

Cambios futuros en estas áreas requieren la regresión mínima indicada en la
sección J del documento de aceptación, no la campaña A1–A7 completa.

## INVARIANTES DEL INCREMENTO 3 — C4, NBT, INSTRUMENTACIÓN Y DIAGNÓSTICO (23-nov-2026)

Estas invariantes nacen de la campaña de evolución (A/B/D/E/F) y se añaden a las anteriores. No sustituyen a
ninguna; el lint y los gates siguen siendo obligatorios.

### I387 · EL CENSO C4 ES OBLIGATORIO, NO INFORMATIVO

La fase C4 (`prepare`, `reload1`, `reload2`) **falla** si `VillageRosterInvariants` no se cumple: 12 puestos de
profesión, 4 guardias de fundación, UUID únicos, profesiones válidas dentro de cupo, un solo dueño por `JOB_SITE`
presente y ausencia de miembros nulos. `roster_invariantes_ok` debe ser `true` en las tres fases; un `PASS` con
`false` (o ausente) no es aceptable. Evidencia: `VillageRosterInvariantsTest` (12) y
`C4StandaloneHarness` (`fase_ok && invariantes.ok()`). Campaña aceptada: `c4n-20261123-024` (SHA `1abab57d`).

### I388 · EL NBT DE LA ALDEA SE PRUEBA CON EL MECANISMO REAL

Toda prueba de persistencia debe usar `VillageSavedData.save/load` y `CompoundTag` reales, y al menos un ciclo a
fichero con `NbtIo.writeCompressed/readCompressed`. No se acepta una copia superficial de campos ni un doble de
`CompoundTag`. La identidad de aldeano y `JOB_SITE` se prueban con un `Villager` real y `EntityType.create`, o se
declara la limitación exacta. Evidencia: `VillagePersistenceIntegrationTest` (525 aserciones, bloques 1–10).

### I389 · UN PLANO NBT CORRUPTO NO PUEDE TUMBAR LA CARGA NI EL OBRA

`VillageSavedData.readBlueprint` valida `Palette`, `Pos` y `State`; si el plano no es consistente se **descarta**
(`hasBlueprint=false`) para que el gestor lo recapture. `Pos`/`State` desalineados, índices fuera de la paleta o un
`Name` que no sea `ResourceLocation` no deben lanzar `ArrayIndexOutOfBoundsException`,
`IndexOutOfBoundsException` ni `ResourceLocationException` durante la carga. Evidencia: bloques 7 del test y
`build/av/village-persistence-before-fix.log` (7 fallos antes, 0 después).

### I390 · LA INSTRUMENTACIÓN DEL PLANNER NO CAMBIA EL PLAN

`NavPlannerMetrics` está **apagada por defecto** (`devilrpg.nav.metrics=false`); con el flag apagado no asigna ni
formatea. El cuerpo de `NavPlanner.plan(...)` se conserva y solo se envuelve para medir. Una optimización interna de
`NavGraphSearch` (mapas primitivos fastutil) solo se acepta con A/B de rutas/hashes idénticos y sin cambiar la cola de
prioridad; la mejora runtime no se extrapola (ver I397). Las rutas, expansiones, `hitBudget` y `reason` deben ser
idénticos con métricas ON y OFF. Memoria acotada (512 entidades / 4096 activas / 512 registros) y sin excepciones.
Evidencia: `NavPlannerMetricsTest` (68), `NavSearchBaselineTest` (119, 6 escenarios ON/OFF `OK`), A/B 750 rutas
idénticas.

### I391 · EL DIAGNÓSTICO DISTINGUE ESTADO, INVARIANTE Y CAUSA

Las herramientas (`tools/av/diagnose.ps1`, `collect.ps1`, `LEEME.md`) deben distinguir: estado esperado, estado
observado, invariante incumplida, causa conocida y causa desconocida, sin inventar ninguna. `diagnose.ps1` no puede
romper con JSON inválido o ficheros ausentes. Las causas conocidas no convierten un fallo en PASS; los FAIL duros
siguen decidiéndose en el arnés. `GuardHarness` no se porta: su mundo, centro y mutaciones no son compatibles con la
arquitectura actual; la instrumentación de guardias vive en C4. Evidencia: `c4n-20261123-020` diagnosticado como
`INVARIANTE_INCUMPLIDA` y `LEEME.md` §5 estados.

### I392 · UN ALDEANO GENERADO RECIBE SU CEREBRO CON SU PROFESIÓN

`VillageGenerator.spawnVillagerAt` debe llamar a `Villager.refreshBrain(level)` después de fijar la profesión y añadir
la entidad: el cerebro se construyó con `NONE` y `setVillagerData` no lo reconstruye. Sin ese refresh,
`ValidateNearbyPoi` usa el predicado de `NONE` y borra el `JOB_SITE` en cuanto el aldeano está a menos de 16
bloques de su estación. Evidencia: traza de prepare con 7 puestos que perdían la memoria 20 ticks después de
reclamarla; tras el fix, `c4n-20261123-1900` y posteriores dan cobertura 11/11.

### I393 · EL LIBRO DE DUEÑOS MANDA SOBRE `free_tickets`

`VillageSavedData.JobSiteOwners` (POS → UUID) es la autoridad persistida del titular de un puesto. `PoiManager`
solo cuenta tickets y no sabe de quién son; `AcquirePoi` ignora el resultado de `take`. La reconciliación **no**
puede hacer `release`+`take` para adivinar: si el dueño del libro es este aldeano, se le restaura el `JOB_SITE` sin
tocar el ticket; si es otro, no se toca; si no hay dueño y el ticket está cogido, no se libera (se espera a cargar
al dueño). La posición conocida del dueño permite cargar su chunk; si el chunk carga y el UUID no existe, la entrada
es basura y se olvida. Evidencia: `poi-final-20261124-0010` F1/F4 y digest vivo==disco; `VillagePersistenceIntegrationTest`
525 aserciones.

### I394 · COBERTURA NO ES TITULARIDAD

C4 mide **cobertura** (`JOB_SITE` válido + POI del oficio + ticket cogido + sin duplicado), no que el aldeano sea el
titular del ticket. El JSON de C4 debe declarar `cobertura_demostrada` y `ownership_demostrado=false`; la titularidad
real se demuestra con `tools/poi` (ticket probe, F4, digest). No se puede usar “ownership” para un PASS de C4.

### I395 · MATRIZ RUNTIME DE NAVEGACIÓN OBLIGATORIA

Antes de cerrar navegación deben pasar, en un `ServerLevel` real: campo abierto, STEP_UP, DROP, BREAK, BUILD,
combinaciones, escalera, columna, muro, túnel, terreno dinámico (barrera puesta/retirada), inalcanzable, A* global
reanudado, presupuesto agotado, recuperación y límites local/global. El preflight usa el planner GLOBAL (sin el
deadline de 30 ms del local) y C10 exige también el GLOBAL directo. Evidencia: `nav-final-20261123-2355` 21/21.

### I396 · EL ARNÉS POI NO PUEDE EVALUAR UN `data` ENVOLVENTE NI UN TARDÍO MAL ATRIBUIDO

`NbtIo.readCompressed` del `.dat` devuelve `{data: ...}`; el digest debe desenvolverlo. El “tardío” debe ser un
aldeano no tocado por fixtures, con memoria única, cargado después de la foto y antes del mantenimiento; si su pareja
coincide no es “nuevo”. La carga parcial se reporta `MEDIDO_OK`/`MEDIDO_VIOLADO`/`NO_MEDIDO`; `NO_MEDIDO` no es un
PASS vacío. F4 debe tener dos `POTENTIAL` y un solo ticket y terminar con 1 `JOB_SITE`, 0 `POTENTIAL` y ticket cogido.
Evidencia: `poi-final-20261124-0010` 4/4 fases PASS.

### I397 · NO SE EXTRAPOLA UNA MICROOPTIMIZACIÓN AL RUNTIME

Una optimización del planner solo se declara ganancia runtime si hay A/B con el mismo mundo, ruta y presupuesto. El
cambio de `NavGraphSearch` a mapas primitivos (fastutil) se valida por semántica (A/B 750 rutas idénticas), pero la
campaña real no cuantifica una mejora de pared: el 92–93 % del coste es validación de colisiones en el planner LOCAL,
que no usa esa estructura. Se documenta como “no cuantificable en campaña”, no como mejora demostrada.

### I398 · UN FIXTURE DE DUPLICADO NO PUEDE IMPONER EL DUEÑO

El fixture F1 debe leer el dueño persistido del libro y usarlo como keeper; si el dueño no está cargado, se declara
`NO_MEDIDO`, nunca se sustituye por el duplicado cargado ni se fuerza `forget + claim` a un UUID elegido por el
arnés. La reconciliación conserva al keeper del libro. Evidencia: `poi-final-20261124-0305`, F1 keeper = dueño del
libro, ticket cogido, 1 `JOB_SITE`, 0 `POTENTIAL`.

### I399 · LA VALLA SE APLICA IGUAL EN PRODUCCIÓN Y EN EL ARNÉS

El barrido de estaciones no puede conformarse con el cuadrado de `PoiManager.getInSquare`: una aldea/ruina vecina
puede colar una estación fuera del anillo (medido: farmer 688,68,591, 4/3). Producción (`soltarTicketsPerdidos`,
`reclamar`) y arnés deben filtrar con `esDeDentroDelMuro`/radio circular de la valla. Evidencia:
`poi-final-20261124-0305`, `pois_registrados 11/11`.

### I400 · EL LIBRO DE PUESTOS OLVIDA AL TITULAR QUE YA NO EXISTE (24-nov-2026)

**Regla:** cuando un aldeano **muere** o **se convierte** (aldeano zombi/bruja), el libro persistido
`VillageSavedData.JobSiteOwners` debe eliminar **solo** sus entradas (POS → UUID) y sus `OwnerPos`. No se
limpia en `EntityLeaveLevelEvent` (la descarga de chunk también lo dispara y el dueño sigue vivo), ni se
fuerza `release` del ticket: en la muerte lo libera vanilla (`Villager.die → releaseAllPois`); en la
conversión el ticket huérfano lo recupera `soltarTicketsPerdidos` una vez que el libro no lo bloquea.

**Causa raíz:** `VillageSavedData.claimJobSite` rechaza a un titular distinto del persistido. Sin limpieza,
la estación quedaba libre en `PoiManager` pero **reservada para siempre** para el reemplazo. Medido en
código: no había ningún hook de muerte/conversión; `Mob.convertTo` hace `discard()` sin `Villager.die`.

**Implementación:** `VillageJobSiteOwnershipPolicy.puestosDelTitular` (pura, ordenada, tolerante a null);
`VillageSavedData.releaseJobSitesOwnedBy`; `VillageManager.olvidarPuestosDeTitular`;
`VillageAgentRegistry.onDeath` y `VillageAgentRegistry.onConversion`.

**Evidencia:** `VillagePersistenceIntegrationTest` bloque 11 (**544** aserciones, +19: solo el titular,
`OwnerPos`, idempotencia, reclamación por otro, persistencia sin resurrección, otro titular intacto) y
`VillageJobSiteOwnershipPolicyTest` (**39**, +7). Gates `test`, lint y `git diff --check` verdes en
`7db821ea`. **Límite:** no hay corrida runtime de un aldeano muriendo; C4/POI no matan aldeanos. Datos
históricos de muertos anteriores al fix siguen bloqueados hasta cargar al dueño o `forgetJobSite`.

### I401 · EL ÁRBOL DE SKILLS NO DEPENDE DEL CLIENTE NI DE `DeferredHolder` (24-nov-2026)

**Regla:** `PlayerSkillCapabilityImplementation` es código **común** y se construye en el servidor
dedicado al entrar un jugador. Su árbol de skills no puede leer con
`Minecraft.getInstance().getResourceManager()` ni resolver iconos con `DeferredHolder.get()`:
`Minecraft` no existe en el servidor y un `DeferredHolder` sin enlazar lanza
`Trying to access unbound value`. El árbol se lee del **classpath**
(`/assets/devilrpg/skills/root_complete.json`) y los iconos se resuelven contra
`BuiltInRegistries.ITEM` (fallback `AIR`). Faltar el recurso o un JSON inválido debe fallar con un
mensaje explícito, no continuar con `null`.

**Causa raíz:** la capability común construía `ClientSkillBuilderFromJson`, que usaba `Minecraft`; y
`JsonUtil.convertToItem` delegaba en `ModItems.getItemFromLocation`, que recorría `DeferredHolder.get()`.
No se había medido porque C4/POI no conectan jugadores; es un riesgo estructural, no un fallo runtime
confirmado.

**Evidencia:** `SkillCapabilityIntegrationTest` (**376** aserciones, gate `skillCapabilityTest` dentro de
`test`): construcción headless sin cliente, 33/33 skills con nodo/coste/display, 36 nodos y 3 raíces,
mapas NBT completos, partida vieja sin `SOULVINE` que la recibe **sin pisar** `CHARGE=7`, iconos contra el
registro real (`minecraft:stick` → `STICK`, id desconocido → `AIR`, sin `item` → `JsonSyntaxException`).
Gates `test`, lint y `git diff --cached --check` verdes en `0a9f8670`.

**Límites:** sin corrida de **servidor dedicado con jugador** ni UI de cliente reejecutada; el resource
pack ya no puede sobrescribir el árbol; la doble ejecución cliente/servidor de `onKeyInput` sigue sin
revisar.

### I402 · EL LIBRO MANDA SOBRE UNA MEMORIA CARGADA AJENA (24-nov-2026)

**Regla:** si el libro persistido dice que un puesto es de **A**, y **B** (cargado, dentro del radio de
la valla) conserva la memoria `JOB_SITE` de ese mismo POI, la restauración **no** se rinde: se limpia la
memoria de B (`JOB_SITE` y `POTENTIAL_JOB_SITE`) y **después** se devuelve el puesto a A. No se suelta el
ticket: pertenece al puesto y lo conserva el titular restaurado. La decisión es pura
(`VillageJobSiteReconciliationPolicy.planificarRestauracion`) y solo restaura si el titular está cargado
y sin `JOB_SITE`, el POI existe, es de su oficio, está dentro de la aldea y el ticket está cogido; en
cualquier otro caso no toca nada.

**Causa raíz:** `restaurarDueniosDelLibro` tenía un `if (yaDeOtro) continue;`. Con el libro en A y B
cargado con el JOB, A quedaba sin estación hasta que B la soltara, y `reconciliarPuestosDuplicados` no
actuaba porque solo B tenía la memoria (no había dos memorias iguales). Es L3.

**Evidencia:** `VillageJobSiteOwnershipPolicyTest` (**54** aserciones, +15): restaura sin duplicados,
limpia ajenos ordenados y sin duplicados, no limpia al titular, 6 casos negativos (sin cargar, con JOB,
POI inexistente, tipo incorrecto, fuera de aldea, ticket libre), sin titular y plan nulo; dos pasadas
deciden igual. Gates `test`, lint y `git diff --check` verdes en `e9afbdfc`.

**Límites:** no hay fixture runtime de dos aldeanos reales; C4/POI no reejecutaron este escenario. Si el
libro estuviera obsoleto y B fuera el titular real, manda el libro (I393); no se añade una heurística
alternativa.

### I403 · LA POSICIÓN DEL DUEÑO SE REFRESCA MIENTRAS ESTÁ CARGADO (24-nov-2026)

**Regla:** en el latido de la aldea, si el dueño persistido de un puesto está **cargado, vivo y no
removido**, `cargarDueniosDePuestos` debe refrescar su `OwnerPos` con `v.blockPosition()` mediante
`claimJobSite` (mismo UUID; no cambia la titularidad y solo marca `dirty` si la posición cambió). Si no
está cargado, se conserva el comportamiento anterior: cargar el chunk de `OwnerPos` y no borrar la
entrada si el UUID no aparece. No se tocan tickets ni el libro de otros.

**Causa raíz:** `cargarDueniosDePuestos` hacía `continue` con el dueño cargado, así que `OwnerPos` solo
se escribía al reclamar. Un dueño cargado sin `JOB_SITE` conservaba una posición vieja y, al descargarse,
la carga podía buscarle donde ya no estaba (L4).

**Evidencia:** `VillagePersistenceIntegrationTest` bloque 12 (**553** aserciones, +9): el mismo dueño
refresca la posición, otro dueño no la pisa, y la posición refrescada persiste en NBT. Gates `test`,
lint y `git diff --check` verdes en `e335d867`.

**Límites:** sin corrida runtime de alejamiento/descarga; el refresco ocurre cada `VILLAGE_POLL_TICKS`
(10 s), no cada tick. El patrón de marcar `dirty` al moverse ya existía para titulares con `JOB_SITE`.

### I404 · EL GANADERO SE DESATASCA EN CADA TICK, TAMBIÉN TRABAJANDO (24-nov-2026)

**Regla:** `VillagerAnimalFarmGoal.tick()` llama a
`VillageManager.desatascarSiEstaEncajado(villager)` al principio de `tick`, antes de la comprobación de
distancia/fase, igual que `VillagerLumberjackGoal`, `VillagerFarmGoal`, `VillagerPickupGoal`,
`VillagerCollectGoal` y `VillagerClericGoal`. El desatasco del latido (cada 10 s) no basta: si un animal
empuja al ganadero contra una valla mientras recoge/trabaja, puede asfixiarse antes.

**Causa raíz:** el goal solo comprobaba el desatasco en la rama de navegación (`distancia > alcance`);
en la rama de trabajo no. Medido en el soak de 12.000 ticks: `Zacarias (Ganadero) / Recogiendo el
corral` murió `suffocated in a wall` en `708,55,533`.

**Evidencia:** `build/soak/soak-diag-20261124-1150/srv.log` (muerte) y
`build/soak/soak-diag2-20261124-1200`/`soak-final-20261124-1120` (sin asfixia tras el fix). Informe:
`2026-11-24-ANIMAL-FARM-SUFFOCATION-FIX.md`.

**Límites:** no hay test headless del goal (necesita `ServerLevel`); la muerte es estocástica y la
evidencia es runtime (soak). El fix no repuebla aldeanos: la reposición depende de `manageNearby`
(jugador cerca) y no se ejecuta en el soak sin jugador.

### I405 · LA RACIÓN DIARIA ALIMENTA Y LA TABERNA SE DESATASCA (24-nov-2026)

**Regla:** `VillageManager.repartirRaciones` debe ordenar las bocas por **más tiempo sin comer**,
repartir solo los puntos **realmente sacados** (`dados`), marcar como comidas **solo** a las que reciben
ración y llamar a `reducirHambre(v, 25 * dar)` (misma equivalencia que la ración de la taberna). No basta
con `marcarComida`: eso solo reinicia `ultimaComida`, no baja el hambre. Además, `VillagerTavernGoal.tick`
debe llamar a `VillageManager.desatascarSiEstaEncajado(villager)` **cada tick**, como el resto de goals;
el latido general cada 10 s llega tarde para el temporizador de muerte.

**Causa raíz:** el soak 72k `soak-final-20261124-1120` midió 5 muertes por hambre; 4/5 en
`630,63,530` con `VillagerTavernGoal` (`nav=34-37 nodos, anda=true, llega=false`) y una dentro de la
puerta `628,66,529`. `repartirRaciones` sacaba comida y marcaba, pero no reducía el hambre; el goal de
la taberna no se desatascaba al trabajar.

**Evidencia:** `soak-f1-diag-20261124-1240` (12k, `0e57b569`): 0 bajas, comida 20→124, 11/11;
`soak-f1-final-20261124-1245` (72k): **1 baja** en el mismo choke (5→1). Gates `test` 2m09s, lint y
`git diff --check` verdes en `0e57b569`. Informe: `2026-11-24-F1-HUNGER-TAVERN-FIX.md`.

**Límites:** **F1 no cerrado**: el acceso a la taberna en `630,63,530` sigue matando a un aldeano; el
siguiente objetivo es ruta/puerta/tramo, no relajar el hambre. Sin test headless (necesita servidor).

### I406 · LA ALDEA GENERADA NACE CON LA DOTACIÓN C1 (256 PUNTOS) (24-nov-2026)

**Regla:** `VillagePantry.remesaInicial` debe dejar **64 panes = 256 puntos** de comida (más las
semillas/zanahorias/patatas/harina de hueso), no 2 panes = 20. La aceptación Food 3.1/3.2 se hizo con la
despensa en **256 puntos**; una aldea generada con 20 para 16 bocas moría antes de la primera cosecha.

**Causa raíz:** el soak `soak-f1-stable-20261124-1420` (mundo nuevo) terminó con **29 muertes**,
población 1 y comida **0** durante 85 muestras; la producción de ese mundo fue baja
(`FARMER-GROW=8`, `cocin=11`) y el colchón de 20 no alcanzó. Con 256 (`soak-f1-remesa`) la comida quedó
en **160–284** y desapareció el colapso alimentario; quedaron 16 muertes por otro motivo (taberna).

**Evidencia:** `build/soak/soak-f1-stable-20261124-1420` (antes) y
`soak-f1-remesa-20261124-1455` (después); gates `test` 3m35s. Informe:
`2026-11-24-F1-FOOD-COLLAPSE-AND-INITIAL-STOCK.md`.

**Límites:** es un cambio de balance; si el 72k sigue cayendo, la producción de la granja es el
siguiente objetivo. Sin test headless del contenedor; validación runtime.

### I407 · EL HAMBRIENTO VA A SU MESA, NO TODOS AL MISMO PUNTO (24-nov-2026)

**Regla:** `VillagerTavernGoal.canUse` debe elegir **la mesa de este aldeano** (`mesaDeEsteAldeano`, por
UUID) y usar el punto de apoyo de la despensa **solo** si no hay mesa o la suya está aparcada. Al
rendirse, `canContinueToUse` marca como fallido **el destino real** (mesa o despensa), no siempre `mesa`.
`comer` retira la ración de la despensa de forma remota: no hace falta ir al cofre.

**Causa raíz:** el goal ponía `usandoDespensa = true` **siempre**; los 16 hambrientos iban al mismo punto
de apoyo y se atascaban en la puerta de la taberna. Medido en `soak-f1-remesa` (256 puntos de comida):
**16 muertes**, 15 `Yendo a la taberna`; con mesa por aldeano (`soak-f1-table`) bajaron a **9** y la
población creció a 21. El acceso/ruta sigue abierto.

**Evidencia:** `build/soak/soak-f1-remesa-20261124-1455` y `soak-f1-table-20261124-1520`; gates `test`
4m17s. Informe: `2026-11-24-F1-TAVERN-TABLE-DESTINATION.md`.

**Límites:** 4 mesas para 16 aldeanos; la puerta sigue siendo un cuello de botella. Sin test headless;
la validación es runtime.

### I408 · LA ENTRADA A LA TABERNA ES POR LA PUERTA OESTE/PLAZA (24-nov-2026)

**Regla:** `VillagerTavernGoal` debe entrar a la taberna por una **casilla exterior de la puerta
oeste/plaza** (`VillageGenerator.entradaExteriorDeLaTaberna`, solo oeste) antes de ir a la mesa; al
pisarla, `enEntrada=true`; no se come en la puerta. No se usa la puerta sur como primer tramo: el 72k
`soak-f1-waypoint` (oeste+sur) movió las muertes al choke sur `701,63,581`.

**Causa raíz:** las mesas (`dark_oak_fence`+`oak_pressure_plate`) no tenían casilla de pie alcanzable
desde el este (`ruta=6 nodos … alcanza=NO`); el aldeano se quedaba en la puerta abierta. La entrada
exterior oeste bajó de 13 a **8** muertes (población 22, comida 164, 11/11 final), pero el
**terreno/ruta del este/sureste** sigue atascando en `709-728,63,541-578`.

**Evidencia:** `build/soak/soak-f1-table-diag-20261124-1545` (13), `soak-f1-waypoint-20261124-1605`
(10), `soak-f1-west-20261124-1630` (8); `test` 1m18s. Informe:
`2026-11-24-F1-TAVERN-ENTRANCE-WAYPOINT.md`.

**Límites:** F1 **no cerrado**; el siguiente objetivo es la ruta/terreno (plaza/road waypoints o
navegación). Sin test headless.

### I409 · EL WAYPOINT DE PLAZA ESTÁ DESCARTADO (24-nov-2026)

**Regla:** no usar el centro de la plaza como primer tramo de `VillagerTavernGoal`. El 72k
`soak-f1-plaza` (`f375446b`) mató a **30 aldeanos** (población 0, comida 268–292) en `599,63,519` y
`666-675,63,534-546`; el tramo de plaza los mandó al **oeste/choke central**, no a un camino seguro.
El 12k con el mismo código dio 0 muertes: **no basta un 12k para aceptar una ruta**.

**Evidencia:** `build/soak/soak-f1-plaza-20261124-1705`; reversión `af711875`; mejor variante vigente
`soak-f1-west` (8 muertes). Informe: `2026-11-24-F1-PLAZA-WAYPOINT-REGRESSION.md`.

**Límites:** la entrada oeste sigue sin 0 muertes; F1 abierto. El fletcher `c7230316…` sin POI válido
en `610,63,508` es un defecto aparte (job site).

### I410 · SI NO LLEGA A LA TABERNA, COME SU RACIÓN EN EL SITIO (24-nov-2026)

**Regla:** cuando `VillagerTavernGoal.canContinueToUse` alcanza `stuckTicks >= STUCK_LIMIT`, después de
marcar el destino como fallido, si `VillagePantry.comida(level, center) >= COMIDA_MINIMA` y
`VillageManager.tieneHambre(level, villager)`, debe llamar a `comer(level, false)`: ración **real** de
la despensa (1 punto, `marcarComida`, `reducirHambre(25)`) **en el sitio**, sujeta al mismo
`tieneHambre` de 3 min. No es comida gratis, no teletransporta y no ignora el `Comida_MINIMA`.

**Causa raíz:** el comentario de la clase prometía que nadie moriría de hambre por no llegar a la mesa,
pero el goal se rendía sin relevo; los aldeanos morían con la despensa llena (8-30 bajas). El 72k
`soak-f1-fallback` pasó de 8 muertes (7 hambre) a **1 muerte y 0 de hambre** (población 29, comida 88,
45 raciones), con la única baja por **caída F2** (`729,64,542`).

**Evidencia:** `build/soak/soak-f1-fallback-20261124-1755`; `test` 1m13s; persistencia 553. Informe:
`2026-11-24-F1-CLOSURE-FALLBACK-RATION.md`.

**Límites:** F1 (hambre) **cerrado**; la caída F2 sigue abierta y el soak global no se acepta aún. La
ruta/terreno a la taberna sigue siendo mejorable (el aldeano come donde está, no en la mesa).

### I411 · F1/F2 CERRADOS; F3 ABIERTA: FLETCHER SIN POI INTERMITENTE (24-nov-2026)

**F1 (hambre) cerrado** con I410 (ración al rendirse) y la ración a **hambre crítica** (`7e2b4293`):
si el aldeano lleva 10 s en el goal y el hambre es `CRITICAL`, come una ración real en el sitio.
**F2 (caída) cerrado** con `VillageFallPolicy`: un miembro del pueblo no recibe daño por caída **fuera
de asedio**; en asedio la caída sigue contando. `soak-f2-final` (72k, misma semilla): **0 muertes
totales** (0 hambre, 0 caída).

**F3 abierta:** un **fletcher** queda sin POI válido (`sin_puesto=1` durante 333 muestras, 1 huérfano)
en `soak-f2-final`; el 12k de la misma semilla pasa 11/11, o sea que es **intermitente**. El soak
global no se acepta hasta 11/11 en un 72k.

### I412 · EL POI DEL TALLER DEL LEÑADOR SE RE-REGISTRA (24-nov-2026)

**Regla:** si la mesa de flechas del taller (`610,63,508` en la aldea de prueba) sigue siendo
`Blocks.FLETCHING_TABLE` pero `PoiManager.getType(pos)` está vacío, se debe llamar a
`PoiTypes.forState(state)` y `PoiManager.add(pos, tipo)` (idempotente). El bloque y el ticket pueden
existir mientras el POI falta: el aldeano queda `sin_puesto` y el soak falla por cobertura.

**Causa/evidencia:** `soak-f2-final` (`7e2b4293`): `sin_puesto=1` durante 333 muestras, 1 huérfano,
10/11, **0 muertes**. Con `asegurarPoiDeTrabajo` (`743b81db`): `soak-f3-poi` baja a **148 muestras**,
**final 11/11**, **0 muertes**; con reemplazo + latido (`68741d29`): `soak-f3-periodic` **241
muestras**, **final 11/11**, **0 muertes**. El hueco es **inicial** y el 12k pasa limpio; el reemplazo
periódico no lo cierra.

**Límites:** F3 **no cerrada**: falta que la cobertura sea 11/11 desde la primera muestra válida. El
siguiente paso es 72k `-Diag` para `SOAK_POI_INVALID` (UUID, profesión, `JOB_SITE`, POI, bloque) y
decidir si es un adulto nuevo con oficio sin estación o el fletcher. El soak global no se acepta aún.

### I413 · UN JOB_SITE FUERA DEL MURO NO ES VÁLIDO AUNQUE EL POI SEA DEL OFICIO (24-nov-2026)

**Regla:** `VillageManager.puestoDeTrabajoInvalido` debe devolver `true` para cualquier `JOB_SITE`
cuya posición esté **fuera de la muralla** (`!esDeDentroDelMuro(center, pos)`), aunque el POI exista y
sea del oficio correcto. El reconciliador lo suelta, el libro libera el ticket y el aldeano reclama una
estación de dentro.

**Causa/evidencia:** el `-PoiDiag` del 72k encontró a un **granjero** (`a3dd7940…`) con el composter en
`736,69,537`, **75 bloques al este y fuera del radio 62**; el POI era `farmer` y el bloque composter,
así que el chequeo de tipo (que solo se aplicaba dentro) lo aceptaba. El aldeano quedaba `sin_puesto`
y el composter huérfano durante 148–333 muestras. Con `bfd5113b` el 72k da **`SOAK_PASS`**: **0
muertes**, **11/11 desde la primera muestra**, 0 huérfanos/sin puesto. Informe:
`2026-11-24-SOAK-ACCEPTANCE.md`.

**Límites:** el soak se acepta en `bfd5113b`; queda repetirlo en otra semilla para estabilidad
multi-mundo. Los oficios/POI siguen administrados por el pueblo.

### I414 · EL PROFESIONAL PARADO SIN FAENA RECIBE UN “DESPIERTA” (24-nov-2026)

**Regla:** `VillageManager.despertarSiEstaParado`, en el latido, si un adulto de oficio del pueblo
está despierto, sin descanso, sin target y **sin goal del mod**, lleva **30 s sin moverse** y no se le
ha despertado en otros 30 s, le pide camino a su `JOB_SITE` (o al centro si el puesto es su propia
celda) con `caminarHacia`. No teletransporta: solo vuelve a pedir navegación. El `empujarSiEstaPlantado`
de I198 no sirve para este caso porque exige un goal activo.

**Causa/evidencia:** `soak-stability` (semilla 7454, `bfd5113b`): 0 muertes y 11/11, pero **1
inactivo permanente**, el granjero `3bce318d…` 12.000 ticks en `629,63,528` con `JOB_SITE 630,63,567`
y sin goal. Con `bcf98f70`, `soak-f4-stability` (72k): **`SOAK_PASS`**, 0 muertes, 11/11, **0
inactivos permanentes**, comida 164. La semilla 3188 también pasó en `bfd5113b`. Informe:
`2026-11-24-F4-IDLE-RECOVERY.md`.

**Límites:** F1/F2/F3/F4 cerrados; soak **estable en dos semillas con el mismo SHA `bcf98f70`**
(`soak-f4-stability` y `soak-f4-confirm`, ambos PASS). Siguen L2/L5–L8/skills runtime.

### I415 · DUPLICADO CON TITULAR NO CARGADO: NO SE LIBERA EL TICKET (24-nov-2026)

**Regla:** `VillageJobSiteOwnershipPolicy.limpiarDuplicados` decide qué aldeanos cargados pierden su
memoria `JOB_SITE` por compartir POI. Sin titular en el libro no limpia nada; con titular cargado
conserva al titular y limpia al resto; con titular **no cargado** limpia a todos los cargados pero
**nunca libera el ticket**, porque pertenece al titular ausente y soltarlo dejaría que otro se llevara
su estación. `reconciliarPuestosDuplicados` usa la decisión y lo registra.

**Evidencia:** `VillageJobSiteOwnershipPolicyTest` **59** aserciones (54 + 5 de L2), incluidas titular
no cargado, titular cargado, sin libro, lista vacía y UUID nulo. `test` 1m26s. Informe:
`2026-11-24-L2-DUPLICATE-KEEPER-POLICY.md`.

**Límites:** no hay fixture runtime con el titular realmente descargado; la limitación de evidencia se
declara. L2 queda cerrada en política.

### I416 · EL HOMBRE LOBO SOLO SE REVIERTE SI YA ESTÁ TRANSFORMADO (24-nov-2026)

**Regla:** el cliente solo puede pedir `TRANSFORM_WEREWOLF` (payload directo, sin coste) si
`WerewolfManaPolicy.debePedirReversion(transformado, mana, tickCount)` devuelve `true`:
`transformado && mana<=0 && tickCount%20==0`. Nunca se envía con el jugador **humano**: el skill
`SkillShapeshiftWerewolf` alterna y el payload directo no consume recursos, así que a 0 maná convertía
a un humano en lobo y repetía el paquete cada 10 ticks.

**Evidencia:** 4 aserciones en `SKILL_CAPABILITY_INTEGRATION_TEST` (380 total), incluido
“humano + 0 maná → NO pide”. `test` 1m19s. Informe:
`2026-11-24-SKILLS-RUNTIME-WEREWOLF-MANA.md`.

**Límites:** probado headless; el cliente real (UI/HUD/doble `onKeyInput`) sigue sin ejecutarse.

### I417 · EL PAYLOAD DIRECTO SOLO PUEDE REVERTIR AL LOBO (24-nov-2026)

**Regla:** `DirectSkillExecutionPayload.handle` debe comprobar
`DirectSkillExecutionPolicy.puedeEjecutar(skill, nivel)` antes de ejecutar:
`skill == TRANSFORM_WEREWOLF && nivel > 0`. El payload directo existe solo para la reversión del lobo
a 0 maná; cualquier otro skill debe ir por `KeyboardSkillPayload`/`triggerAction` con sus costes y
precondiciones. Un `SkillEnum` nulo o sin nivel se rechaza.

**Causa/evidencia:** el handler ejecutaba **cualquier** skill que mandara el cliente, sin nivel, coste
ni cooldown (puerta trasera). Con la política, 4 aserciones nuevas en
`SKILL_CAPABILITY_INTEGRATION_TEST` (skills **384**): transformar con nivel 1 sí; sin nivel no;
invocar lobo no; skill nula no. `test` 1m18s. Informe:
`2026-11-24-SKILLS-DIRECT-PAYLOAD-POLICY.md`.

**Límites:** probado headless; el flujo cliente→servidor real sigue pendiente de cliente.

### I418 · MANÁ/STAMINA SON AUTORIDAD DEL SERVIDOR (24-nov-2026)

**Regla:** `PlayerManaPayload`/`PlayerStaminaPayload` son **S→C** (`playToClient`); la rama
`SERVERBOUND` se ignora y el cliente no envía su estado. El servidor regenera maná/stamina cada 10
ticks con `PlayerResourceRegenPolicy` (base 0,7 maná / 0,05 stamina; −0,01 maná por punto de
transformación), autoridad real. Sin la regeneración en servidor, al cerrar el C2S el maná se quedaría
congelado. Igual para `PlayerAuxiliarPayload` (transformación) y `PlayerMinionPayload` (lista de
minions): el servidor es la autoridad y el cliente solo recibe.

**Evidencia:** `PlayerResourceRegenPolicy` 3 aserciones (lobo 0→0,7; lobo 20→0,5; humano→0); skills
**387**; `test` 1m20s. Informe: `2026-11-24-MANA-STAMINA-SERVER-AUTHORITY.md`.

**Límites:** cliente real sin ejecutar; quedan 2 payloads de acción (**L9**: experiencia/árbol) que
aún aceptan NBT del cliente.

### I419 · EL ÁRBOL DE SKILLS SOLO GASTA UN PUNTO POR PAQUETE Y EL SERVIDOR LO CONSUME (24-nov-2026)

**Regla:** `PlayerSkillTreePayload` C2S se valida con
`SkillTreeSpendPolicy.permite(totalAntes, totalDespues, puntosSinGastar)`:
`totalDespues == totalAntes` (recolocar) o `totalDespues == totalAntes + 1 && puntosSinGastar > 0`.
Nunca se baja el total ni se sube más de 1. Si sube 1, **el servidor consume el punto**
(`PlayerExperienceCapabilityInterface.consumePoint(ServerPlayer)`); si no pasa, rechaza y reenvía al
cliente el árbol y la experiencia autoritativos. `PlayerExperiencePayload` es **S→C**. El pasivo solo
se ejecuta si el árbol le dio nivel > 0.

**Evidencia:** `SkillTreeSpendPolicy` 5 aserciones; skills **392**; `test` 1m22s. Informe:
`2026-11-24-L9-SKILL-TREE-VALIDATED.md`.

**Límites:** el árbol viaja como NBT completo validado por delta (no una acción por nodo); un cliente
puede recolocar poderes (mismo total) pero no regalarse puntos. Cliente real sin ejecutar.

### I420 · PASIVOS Y SKILLS DE MINION NO SE ASIGNAN A LA BARRA DEL JUGADOR; EL ÁRBOL NO INYECTA ESTADO DE SERVIDOR (25-nov-2026)

**Regla:** `SkillCastPolicy.esAsignableAPoder(skill)` exige `skill != null && skill != EMPTY &&
!skill.isPassive() && !skill.isForMinion()`. `SkillScreen` lo usa para arrastrar/soltar; los pasivos
se aplican solos (raíz con payload, hijos con su activo padre) y las skills de minion se aplican desde
`MinionPassiveAttributes`. `PlayerSkillTreePayload` C2S aplica **solo** las claves del cliente
(puntos, máximos, costes, tipos, iconos, poderes y loadouts) y conserva `Minions`/`AttributeModifier`
del servidor. `PlayerSkillCapabilityInterface.consumePoint(Player)` consume en servidor.

**Evidencia:** skills **416** (6 de asignación, 14 ejecutores, 3 de saneado); servidor dedicado
`SKILL_SERVER_HARNESS OK checks=25`; `test` 1m45s. Informe:
`2026-11-25-SKILLS-SERVER-AUTHORITY-AND-PASSIVES.md`.

**Límites:** la UI/HUD de cliente no se ejecutó en este arnés; el servidor dedicado usa un fake
player, no un login de cliente real.

### I421 · EL CAMPO DE FUERZA CORTA TODO SPAWN HOSTIL NO INTENCIONAL (25-nov-2026)

**Regla:** `VillageSpawnGuard.debeCancelar(esMonstruo, dentroDeAldeaProtegida, tipo)` cancela todo
`MobSpawnType` dentro de una aldea protegida salvo `SPAWN_EGG`, `COMMAND` y `MOB_SUMMONED`; un tipo
`null` se deja pasar (mecánicas/mod con `addFreshEntity`). `onMobSpawnPositionCheck` y
`onEntityJoinLevel` lo usan y registran `[SpawnGuard]`. Los hostiles vanilla dentro de una aldea
protegida se expulsan en el siguiente latido; los asediadores del mod conservan los 2 min de milicia.

**Evidencia:** `VILLAGE_TERRAIN_POLICY_TEST: OK (25 aserciones)`; `test` 1m30s (skills 416,
persistencia 553). Informe: `2026-11-25-VILLAGE-SPAWN-GUARD.md`.

**Límites:** falta una noche de prueba runtime; si no aparece `[SpawnGuard]` y hay hostiles dentro,
el camino es entrada por portón/brecha, no spawn.

### I422 · LA CAMPANA DESTRUIDA CONQUISTA LA ALDEA (25-nov-2026)

**Regla:** `VillageSiegeBellPolicy.laAldeaCaePorCampana(campanaDestruida, aldeaYaCaida)` exige
`campanaDestruida && !aldeaYaCaida`. El asedio clásico (`VillageManager.tick`) y la horda del mundo
(`tickWorldSieges`) resuelven **caída inmediata** si `VillageSavedData.isOccupied(index)`; no esperan
a que la ola muera ni al plazo, y no pagan recompensa. `reconciliarAldeasOcupadas` corrige partidas
guardadas con `Occupied && !Fallen` a caída (con log).

**Evidencia:** `VILLAGE_TERRAIN_POLICY_TEST: OK (25 aserciones)`; `test` 1m30s. Informe:
`2026-11-25-SIEGE-BELL-VICTORY.md`.

**Límites:** la reparación arrasa las aldeas `Occupied` de la partida actual (`Occupied [0,1]`);
runtime pendiente de reinicio.

### I423 · PAUSAR EL RESCATE DE AGUA CONSERVA EL EPISODIO Y CEDE WALK_TARGET (30-nov-2026)

**Regla:** `WaterEscapeController.pause()` suspende el estado táctico sin reiniciar `tracking`,
presupuesto, `nextAttemptAt`, orillas intentadas, permanencia en agua ni `exhausted`. Al reanudar,
`tickEpisode` no repite una orilla ya intentada ni solicita navegación antes del cooldown. Solo
`cancel()` o la salida natural del agua reinician el episodio. `VillagerGuardGoal` mantiene la
protección del Goal únicamente con episodio pendiente, agua, guardia, edad adulta y vigilia, mediante
la misma política pura que prueba. Como el controlador no posee navegación, cada dueño que llama a
`pause()` reemplaza o elimina WALK_TARGET durante esa misma transición.

**Evidencia:** `WaterEscapeControllerTest` PASS, 103 aserciones sobre el ciclo productivo `tickEpisode`
con reloj y terreno simulados; `GuardWaterEscapePolicyTest` PASS, 7; `compileJava`,
`compileTestJava`, suite `test`/`policyTest` y `python tools\lint_aldea.py --strict` PASS. Fuente:
`WaterEscapeController.java` (delegación de `tick`, pausa, selección y reinicio),
`VillagerGuardGoal.java` (retención y prioridad) y `GuardWaterEscapePolicy.java`.

**Hipótesis descartadas por estas pruebas:** pausa que devuelve intentos, omite cooldown, olvida
orillas intentadas, permite un quinto intento tras agotamiento o arrastra el reloj de una orilla
anterior al nuevo escape. La inspección de `VillagerGuardGoal` confirma que combate pausa antes de
pelear, equipamiento/marcha pausan antes de navegar al destino estratégico, y `stop()` borra el
destino con `VillageManager.parar`. Esto es inspección de call sites, no una prueba runtime de esas
prioridades.

**Límites y estado (actualizado 01-dic-2026):** las pruebas de política/headless cubren el controlador y la política de continuidad. La campaña runtime posterior (RUN `waterescape-n5-priority-20261201-7f3a1c9e`) demostró las interrupciones activas por combate, equipamiento y marcha, y un plan de `GuardTerrainRecovery` aceptado, construido, navegado y finalizado (`kind=PARALLEL`, 6 bloques, `recovered at 2,-58,10 after 106 ticks`; repetición post-auditoría `terrain-v6` PASS). La auditoría de cierre corrigió además `landingValid` para exigir también ausencia de fluido en pies/cabeza. **N5 Lifecycle global: COMPLETE**; ver el informe N5 («CIERRE AUDITADO N5»). No se modificaron criterios A2/C4.

## VILLAGE CORE — invariantes del núcleo de la aldea (01-dic-2026)

Estas reglas son de obligado cumplimiento en cualquier cambio de `world/Village*`, `block/VillageCore*` o del
asedio. Están medidas en la campaña VILLAGE CORE (informe `autonomous-village/2026-12-01-VILLAGE-DEFENSE-CAMPAIGN.md` §10).

1. **Una sola autoridad de derrota: el núcleo.** Ningún otro código puede marcar la aldea como conquistada. El
   único escritor de integridad es `VillageSavedData.damageCore(index, amount)`, que además marca `occupied` de
   forma atómica cuando llega a 0. `VillageCoreRuntime.damage` es el único camino de combate (valida posición
   persistida, estado no terminal, chunk cargado y que la celda sigue siendo el bloque del mod).
2. **La campana no es autoridad.** Sigue siendo el POI de reunión, reubicada junto al monumento, y no se destruye
   nunca; no existe ninguna ruta de derrota por campana (`destroyBlock` de campana eliminado).
3. **`occupied` ≠ `fallen`.** `occupied` = conquista por núcleo; `fallen` = caída por horda/ruina. Ambos son
   terminales para el núcleo y para el asedio, se persisten por separado y **ninguno se revierte**.
4. **El núcleo es datos, no bloque.** La integridad y la posición viven en `VillageSavedData.Cores`
   (`Index/Pos/Integrity/Max/Ver`). El `VillageCoreBlockEntity` es una referencia no autoritativa. El bloque es
   irrompible, sin loot y no aparece en creativo.
5. **Integridad y etapa no se contradicen.** `STAGE` se deriva siempre con `VillageCorePolicy.stageFor(integridad, max)`
   (0: >66 %, 1: >33 %, 2: resto y 0). Solo se reescribe cuando cambia la etapa, y en **las 24 celdas** a la vez
   (`VillageCoreRuntime.syncStage`, conservando `PART`). `reconcile` corrige desajustes sin cargar chunks.
6. **Retrofit atómico e idempotente.** `VillageGenerator.asegurarElObelisco` valida las 24 celdas y los destinos de
   campana/farol antes de la primera escritura; solo acepta aire, sus propias celdas y los accesorios exactos del
   kiosco viejo. Con un bloque ajeno cancela todo. Una segunda llamada no cambia bloques ni reinicia integridad, y
   una aldea `FALLEN` no se reconstruye.
7. **El monumento no es del obrero.** La huella canónica (`VillageObeliskLayout.isCoreCell` / `esCeldaDelObelisco`)
   queda fuera del plano capturado, de la reparación de huecos y de la ruina.
8. **El núcleo existe antes del asedio.** `VillageManager.asegurarNucleoParaElAsedio` se llama al iniciar un asedio
   clásico o una horda, para que una aldea vieja sin obelisco no sea inatacable por el núcleo.
9. **Cooldown por asaltante, solo en memoria.** 20 ticks entre golpes válidos por entidad, sin persistir; un golpe
   válido resta exactamente `DAMAGE_PER_HIT` (2).
