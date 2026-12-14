package com.chipoodle.devilrpg.entity.nav;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.CollisionGetter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * A2 · <b>Planificador acotado propio</b> (A* sobre la rejilla, con transiciones de terreno explícitas).
 * <p>
 * Sustituye a {@code PathNavigation}/`WalkNodeEvaluator` como planificador PRINCIPAL de {@code AggressiveZombieEntity}.
 * Diferencias deliberadas frente al de vanilla, cada una atada a un fallo medido:
 * <ul>
 *   <li><b>Presupuesto duro</b> de expansiones por búsqueda: el cuelgue de 60 s del watchdog vino de gastar 9
 *       anillos × 6× nodos en un solo tick. Aquí nunca se pasa de {@code maxExpansions}.</li>
 *   <li><b>Costo por transición</b>: romper cuesta mucho más que caminar, así que el planificador solo rompe cuando
 *       no hay alternativa razonable — no convierte el túnel en la opción preferida.</li>
 *   <li><b>Rutas comparables</b> ({@link NavRoute#signature()}) para poder rechazar de verdad una ruta repetida.</li>
 *   <li><b>Descenso seguro</b>: una caída mayor que {@code maxSafeDrop} es intransitable, no un atajo.</li>
 * </ul>
 */
public final class NavPlanner {
    private static final boolean DIAG_DROP = Boolean.getBoolean("devilrpg.a2n.diagDrop");
    /** First-expansion/lifecycle diagnostics; requires traceNav to install the Harness sink. */
    private static final boolean TRACE_GLOBAL_SEARCH =
            Boolean.getBoolean("devilrpg.a2n.traceGlobalSearch");
    private static BlockPos DIAG_START;

    private static void traceGlobalSearch(String event, String detail) {
        if (TRACE_GLOBAL_SEARCH && NavTrace.on()) {
            NavTrace.ev(event, detail);
        }
    }

    /**
     * A3 · fuente del tick para las métricas. Devuelve {@code -1} cuando el nivel no expone reloj (arnés/test),
     * de modo que la instrumentación nunca obliga a que el llamador sea un {@code Level}.
     */
    private static long tickDeInstrumentacion(CollisionGetter level) {
        if (level instanceof net.minecraft.world.level.Level world) {
            net.minecraft.server.MinecraftServer server = world.getServer();
            return server == null ? -1L : server.getTickCount();
        }
        return -1L;
    }

    /** Coste base de caminar una celda. */
    private static final double COST_WALK = 1.0D;
    private static final double COST_STEP = 1.4D;
    private static final double COST_JUMP = 2.2D;
    private static final double COST_DROP = 1.8D;
    /** Romper es caro: solo cuando de verdad no hay paso. */
    private static final double COST_BREAK = 12.0D;
    /** A2 · coste extra de romper terreno cuando la meta está >6 bloques por debajo (descenso largo). */
    private static final double COST_BREAK_DESCENSO = 120.0D;
    private static final double COST_BRIDGE = 14.0D;
    /**
     * A2 Stage 4Q · Coste de CONSTRUIR un escalon. Caro a proposito: construir es la ultima opcion, nunca un atajo
     * preferido frente a caminar, saltar o rodear.
     */
    private static final double COST_BUILD = 16.0D;
    /** Penalización por cambio de dirección, para que las rutas no zigzagueen. */
    private static final double COST_TURN = 0.3D;
    /**
     * A2 · TOPE DE TIEMPO DE CPU POR PLAN LOCAL. Una búsqueda patológica (terreno enorme, reaperturas masivas)
     * no puede bloquear el hilo del servidor: al agotarse se devuelve el mismo resultado que un presupuesto
     * agotado (inconcluyente, con reintento). Medido en `a2n-20261121-223916`: el watchdog mató el servidor por
     * un tick de más de 60 s dentro del planificador local.
     */
    private static final long MAX_PLAN_MILLIS = 30L;

    /** Resultado de una planificación. */
    /**
     * Resultado de una planificacion, con resumen ACOTADO (una linea; nunca un log por nodo).
     * `clasif` desglosa los candidatos por categoria de obstruccion y `encolados` cuenta los aceptados.
     */
    public record Result(NavRoute route, int expansions, boolean hitBudget, boolean hitDeadline, String summary) {
        /** Compatibility constructor for results that are not wall-clock deadline aborts. */
        public Result(NavRoute route, int expansions, boolean hitBudget, String summary) {
            this(route, expansions, hitBudget, false, summary);
        }
    }

    // ================================================================================================
    // A2 Stage 7C · CAPA GLOBAL ACOTADA.
    // AUDITORIA (Stage 7C) de la busqueda LOCAL de arriba, dicha sin adornos: es una busqueda
    // best-first con estructura de A* — OPEN por `f`, `g` acumulado, conjunto cerrado, aristas
    // validadas y reconstruccion por `cameFrom` — pero NO es una A* CORRECTA:
    //   (a) la heuristica NO es admisible: cobra 1.2/bloque vertical cuando un salto de 2 bloques
    //       cuesta 2.2 (< 2.4), asi que puede sobreestimar y devolver rutas no optimas;
    //   (b) un nodo cerrado NO se reabre aunque luego se encuentre un `g` menor;
    //   (c) TERMINA al ENCOLAR la meta (`found = candidate`), no al extraerla, de modo que la ruta
    //       devuelta puede ser peor que la optima.
    // Nada de eso rompe la CORRECCION (toda ruta devuelta es ejecutable: cada arista paso la
    // validacion), pero invalida llamarla A*. Se deja INTACTA porque es la capa que ejecuta el
    // contrato local y ya esta medida. Para el tramo LARGO se anade abajo `planGlobal`, que SI es
    // una A* correcta sobre el MISMO grafo de movimientos validados (heuristica admisible,
    // reapertura de cerrados y terminacion al extraer la meta), acotada por radio y presupuesto.
    // ================================================================================================

    /** A2 Stage 7C · Tolerancia horizontal (al cuadrado) para dar por alcanzada la meta global. */
    private static final double RADIO_DE_LLEGADA_SQR = 2.25D;

    /**
     * A2 Stage 7C · Resultado de una planificacion GLOBAL.
     * {@code frente} es la celda de pie ALCANZADA mas cercana a la meta cuando no se llego a ella: es el
     * unico destino admisible para el siguiente tramo (no se elige por distancia, se elige porque se llego).
     */
    public record GlobalResult(NavRoute route, BlockPos frente, boolean alcanzoMision, int expansions,
                               boolean hitBudget, String reason, String summary, boolean pending) {
    }

    private static final int GLOBAL_EXPANSIONS_PER_TICK = NavGlobalSearchSlicePolicy.clamp(
            Integer.getInteger("devilrpg.nav.globalSlice",
                    NavGlobalSearchSlicePolicy.DEFAULT_EXPANSIONS_PER_TICK));
    /** Owner-held handle: the executor retains the search, with no static entity/session registry. */
    public static final class GlobalSearchHandle {
        private GlobalSearchState state;
        private long generation;

        /** Monotonically increases whenever this owner starts a new retained A* session. */
        public long generation() { return generation; }
    }

    private static final class GlobalSearchState {
        final CollisionGetter level;
        final BlockPos start;
        final BlockPos objective;
        final boolean exactGoal;
        final boolean allowBreak;
        final boolean exactRecoveryRules;
        final long terrainFingerprint;
        final int maxRadio;
        final int verticalRange;
        final int maxExpansions;
        final int[] counters;
        final NavGraphSearch.Session search;
        final String entityUuid;
        /** A3 · id de la búsqueda en {@link NavPlannerMetrics}; {@code 0} si la instrumentación está apagada. */
        final long metricsId;

        GlobalSearchState(CollisionGetter level, BlockPos start, BlockPos objective, boolean exactGoal,
                          boolean allowBreak, boolean exactRecoveryRules, long terrainFingerprint,
                          int maxRadio, int verticalRange,
                          int maxExpansions, int[] counters, NavGraphSearch.Session search,
                          String entityUuid, long metricsId) {
            this.level = level;
            this.start = start.immutable();
            this.objective = objective.immutable();
            this.exactGoal = exactGoal;
            this.allowBreak = allowBreak;
            this.exactRecoveryRules = exactRecoveryRules;
            this.terrainFingerprint = terrainFingerprint;
            this.maxRadio = maxRadio;
            this.verticalRange = verticalRange;
            this.maxExpansions = maxExpansions;
            this.counters = counters;
            this.search = search;
            this.entityUuid = entityUuid;
            this.metricsId = metricsId;
        }
    }

    /** Motivo por el que una arista NO es ejecutable (para no perder los contadores del diagnostico). */
    private enum Rechazo {
        NINGUNO, CAIDA_INSEGURA, DESNIVEL, NODO_NO_PISABLE, CLASIFICACION, FUERA_DE_CARGA
    }

    /** Una arista ya validada: coste, etiqueta y nivel de pies; o el motivo del rechazo. */
    private record Arista(NavObstruction.Kind kind, double coste, NavRoute.Transition transicion, int piesHasta,
                          Rechazo rechazo, BlockPos standPos, BlockPos actionPos) {
        Arista(NavObstruction.Kind kind, double coste, NavRoute.Transition transicion, int piesHasta,
               Rechazo rechazo) {
            this(kind, coste, transicion, piesHasta, rechazo, null, null);
        }

        boolean valida() {
            return rechazo == Rechazo.NINGUNO;
        }
    }

    /**
     * A2 Stage 7C · VALIDACION UNICA DE ARISTA, compartida por la busqueda local y la global.
     * Es exactamente el bloque que estaba en linea dentro del bucle local (Stage 4Q/6D FIX 2): mismas
     * reglas, mismo orden y mismos motivos de rechazo. Así el grafo de la capa global es el mismo que
     * el de la capa local y no hay dos verdades sobre que es un movimiento legal.
     */
    private static Arista validarArista(CollisionGetter level, Mob mob, BlockPos from, BlockPos candidate,
                                        int piesDesde, int goalY, NavObstruction.Policies policies,
                                        java.util.Set<BlockPos> construidas,
                                        NavBreakExclusionPolicy exclusionesBreak) {
        return validarArista(level, mob, from, candidate, piesDesde, goalY, policies,
                construidas, exclusionesBreak, true);
    }

    private static Arista validarArista(CollisionGetter level, Mob mob, BlockPos from, BlockPos candidate,
                                        int piesDesde, int goalY, NavObstruction.Policies policies,
                                        java.util.Set<BlockPos> construidas,
                                        NavBreakExclusionPolicy exclusionesBreak, boolean allowBreak) {
        // A2 · NUNCA SE PLANIFICA HACIA UN CHUNK SIN CARGAR. Evaluar colisiones en un chunk descargado dispara
        // su generación SÍNCRONA en el hilo del servidor: medido en `a2n-20261121-223916` como un tick de más
        // de 60 s que el watchdog mató (pila: NavExecutor.tryPlan -> NavPlanner.plan -> validarArista ->
        // NavObstruction.fits). El ejecutor ya exige `hasChunkAt` en sus propias celdas; el grafo también.
        if (level instanceof net.minecraft.world.level.Level world && !world.hasChunkAt(candidate)) {
            return new Arista(NavObstruction.Kind.BLOCKED, -1.0D, NavRoute.Transition.WALK,
                    PIES_NO_EJECUTABLE, Rechazo.FUERA_DE_CARGA);
        }
        NavObstruction.Kind kind = NavObstruction.classify(level, mob, candidate, policies);
        if (!allowBreak && kind == NavObstruction.Kind.BREAKABLE) {
            return new Arista(kind, -1.0D, NavRoute.Transition.BREAK, PIES_NO_EJECUTABLE,
                    Rechazo.CLASIFICACION);
        }
        boolean diagBorde = DIAG_DROP && DIAG_START != null && from.equals(DIAG_START);
        if (diagBorde) {
            com.chipoodle.devilrpg.DevilRpg.LOGGER.info(
                    "[DROPACCEPT] EDGE from={} cand={} piesDesde={} kind={} fits={} support={} feet={} head={} below={}",
                    from.toShortString(), candidate.toShortString(), piesDesde, kind,
                    NavObstruction.fits(level, mob, candidate), NavObstruction.hasSupport(level, candidate),
                    level.getBlockState(candidate), level.getBlockState(candidate.above()),
                    level.getBlockState(candidate.below()));
        }
        double cost = costOf(kind);
        // A2 · PENALIZACIÓN DE BREAK EN DESCENSO LARGO. Medido en `a2n-20261122-043133`: IDX4 taladraba la ladera
        // (BREAK casi en cada bloque) y llegaba al muro con `tunel 0/40`. Con la penalización el A* prefiere las
        // caídas/pasos de borde y conserva presupuesto para la muralla. Es un coste, no una prohibición.
        if (kind == NavObstruction.Kind.BREAKABLE && from.getY() - goalY > 6) {
            cost += COST_BREAK_DESCENSO;
        }
        NavRoute.Transition transicion = transitionOf(kind);
        int piesHasta = piesResultantes(kind, candidate, level, policies);
        if (cost < 0 && construidas != null && construidas.contains(candidate)) {
            cost = COST_WALK;
            transicion = NavRoute.Transition.WALK;
            piesHasta = candidate.getY();
        } else if (cost < 0) {
            int buildFeet = candidate.getY() + 1;
            if (NavBuildTransitionPolicy.canBuildStep(esConstruible(level, mob, candidate, policies),
                    buildFeet - piesDesde, policies.maxSafeDrop())) {
                cost = COST_BUILD;
                transicion = NavRoute.Transition.BUILD;
                piesHasta = buildFeet;
            }
        }
        if (cost > 0 && kind == NavObstruction.Kind.DROP) {
            int caida = NavObstruction.caidaReal(level, candidate, policies.maxSafeDrop() + 2);
            if (caida > policies.maxSafeDrop()) {
                int buildFeet = candidate.getY() + 1;
                if (NavBuildTransitionPolicy.canBuildStep(esConstruible(level, mob, candidate, policies),
                        buildFeet - piesDesde, policies.maxSafeDrop())) {
                    cost = COST_BUILD;
                    transicion = NavRoute.Transition.BUILD;
                    piesHasta = buildFeet;
                } else {
                    // Per-candidate rejection is extremely high-volume during global A*: keep it opt-in.
                    // Aggregate planner counters remain available in the route summary.
                    if (NavTrace.on() && Boolean.getBoolean("devilrpg.a2n.traceNav.verboseDrops")) {
                        NavTrace.ev("DROP_UNSAFE", "candidate=" + candidate.toShortString()
                                + " caida=" + caida + " maxSafeDrop=" + policies.maxSafeDrop()
                                + " constructible=false");
                    }
                    return new Arista(kind, -1.0D, transicion, PIES_NO_EJECUTABLE, Rechazo.CAIDA_INSEGURA);
                }
            }
        }
        if (cost < 0) {
            return new Arista(kind, -1.0D, transicion, PIES_NO_EJECUTABLE, Rechazo.CLASIFICACION);
        }
        // A DROP must end strictly below its source feet. A gap candidate can be classified as
        // DROP while its first supported landing is actually level with or above the current
        // take-off; accepting that edge creates an impossible route (executor later sees dy >= 0).
        if (transicion == NavRoute.Transition.DROP
                && !NavDropTransitionPolicy.descensoFisicoValido(piesDesde, piesHasta)) {
            if (NavTrace.on() && Boolean.getBoolean("devilrpg.a2n.traceNav.verboseDrops")) {
                NavTrace.ev("DROP_REJECTED_NON_DESCENDING", "from=" + from.toShortString()
                        + " takeoffFeet=" + piesDesde + " candidate=" + candidate.toShortString()
                        + " landingFeet=" + piesHasta);
            }
            return new Arista(kind, cost, transicion, piesHasta, Rechazo.DESNIVEL);
        }
        if (piesHasta == PIES_NO_EJECUTABLE
                || piesHasta - piesDesde > SUBIDA_MAXIMA
                || (transicion == NavRoute.Transition.BUILD
                    && !NavBuildTransitionPolicy.allowsEdgeDelta(piesHasta - piesDesde, policies.maxSafeDrop()))
                || piesDesde - piesHasta > policies.maxSafeDrop()) {
            return new Arista(kind, cost, transicion, piesHasta, Rechazo.DESNIVEL);
        }
        if (kind == NavObstruction.Kind.DROP && transicion == NavRoute.Transition.DROP) {
            BlockPos aterrizaje = new BlockPos(candidate.getX(), piesHasta, candidate.getZ());
            if (!NavObstruction.fits(level, mob, aterrizaje) || !NavObstruction.hasSupport(level, aterrizaje)) {
                return new Arista(kind, cost, transicion, piesHasta, Rechazo.DESNIVEL);
            }
            // High mountain descents: reject foliage corridors during planning instead of retrying them
            // at execution. Limited to high feet so low routes keep their previous graph topology.
            if (piesDesde >= 100) {
                for (int y = piesHasta; y < piesDesde; y++) {
                    BlockPos fall = new BlockPos(candidate.getX(), y, candidate.getZ());
                    var state = level.getBlockState(fall);
                    if (state.is(net.minecraft.tags.BlockTags.LEAVES)
                            || state.is(net.minecraft.tags.BlockTags.LOGS)) {
                        return new Arista(kind, cost, transicion, piesHasta, Rechazo.CAIDA_INSEGURA);
                    }
                }
            }
        }
        if (transicion != NavRoute.Transition.BUILD) {
            transicion = etiquetaDeMovimiento(kind, piesHasta - piesDesde);
            cost = costeDeTransicion(transicion);
        }
        // A2 REMEDIACIÓN 3 · NO CORTAR LA ESQUINA DEL MURO.
        // Medido en a2n-20261019-203508: el primer nodo local de idx8 era 690,70,604 desde 691,70,605;
        // ambos extremos son aire, pero las dos celdas laterales de la diagonal (691,604 y 690,605) son
        // del anillo del muro (radio 62) y estan bloqueadas a la altura del cuerpo. El planificador solo
        // miraba el destino, aceptaba el WALK diagonal y el movimiento vanilla no podia empezar; la
        // recuperacion chocaba con la guarda de ruta y terminaba en FAILED. Se rechaza la diagonal solo
        // cuando AMBOS laterales estan bloqueados: no se prohibe una diagonal valida junto a una pared.
        if (from != null && transicion != NavRoute.Transition.BREAK
                && transicion != NavRoute.Transition.BRIDGE
                && from.getX() != candidate.getX() && from.getZ() != candidate.getZ()) {
            BlockPos ladoX = new BlockPos(candidate.getX(), piesDesde, from.getZ());
            BlockPos ladoZ = new BlockPos(from.getX(), piesDesde, candidate.getZ());
            if (!NavObstruction.fits(level, mob, ladoX) && !NavObstruction.fits(level, mob, ladoZ)) {
                return new Arista(kind, cost, transicion, piesHasta, Rechazo.NODO_NO_PISABLE);
            }
        }
        BlockPos standPos = null;
        if (kind == NavObstruction.Kind.BREAKABLE) {
            // The post-break successor must remain supported. The action stand is a separate,
            // actually reachable neighbouring cell; it is never inferred from the solid target.
            if (!NavObstruction.hasSupport(level, candidate)) {
                return new Arista(kind, cost, transicion, piesHasta, Rechazo.NODO_NO_PISABLE);
            }
            standPos = buscarPosicionDeAtaque(level, mob, candidate, from, piesDesde, policies);
            if (standPos == null) {
                return new Arista(kind, cost, transicion, piesHasta, Rechazo.NODO_NO_PISABLE);
            }
            if (exclusionesBreak != null && exclusionesBreak.excluded(standPos, candidate,
                    huellaBreak(level, standPos, candidate))) {
                return new Arista(kind, cost, transicion, piesHasta, Rechazo.NODO_NO_PISABLE);
            }
        }
        boolean escalada = kind == NavObstruction.Kind.STEP_UP || kind == NavObstruction.Kind.JUMP_UP;
        if (escalada) {
            BlockPos pies = new BlockPos(candidate.getX(), piesHasta, candidate.getZ());
            if (!NavClimbPolicy.escaladaValida(NavObstruction.fits(level, mob, pies), NavObstruction.hasSupport(level, pies))) {
                return new Arista(kind, cost, transicion, piesHasta, Rechazo.NODO_NO_PISABLE);
            }
        }
        if (transicion == NavRoute.Transition.BUILD
                && !NavObstruction.fits(level, mob, NavBuildTransitionPolicy.successorFeet(candidate))) {
            return new Arista(kind, cost, transicion, piesHasta, Rechazo.NODO_NO_PISABLE);
        }
        boolean nodoEsPosicionDePie = piesHasta == candidate.getY() || escalada
                || transicion == NavRoute.Transition.BUILD;
        if (!nodoEsPosicionDePie && kind != NavObstruction.Kind.DROP
                && transicion != NavRoute.Transition.BUILD) {
            return new Arista(kind, cost, transicion, piesHasta, Rechazo.NODO_NO_PISABLE);
        }
        if (diagBorde) {
            com.chipoodle.devilrpg.DevilRpg.LOGGER.info(
                    "[DROPACCEPT] EDGE_OK from={} cand={} kind={} trans={} piesHasta={} fits={} support={}",
                    from.toShortString(), candidate.toShortString(), kind, transicion, piesHasta,
                    NavObstruction.fits(level, mob, candidate), NavObstruction.hasSupport(level, candidate));
        }
        return new Arista(kind, cost, transicion, piesHasta, Rechazo.NINGUNO, standPos,
                kind == NavObstruction.Kind.BREAKABLE || transicion == NavRoute.Transition.BUILD
                        ? candidate.immutable() : null);
    }

    /**
     * A2 · el nodo BREAK debe terminar en una celda de pie desde la que la accion sea realmente
     * ejecutable. No se acepta el bloque solido como destino de navegacion.
     */
    private static final java.util.Map<Mob, Integer> breakStandTraceEvents = new java.util.WeakHashMap<>();

    private static void traceBreakStandCandidate(Mob mob, BlockPos from, BlockPos actionPos,
                                                  BlockPos stand, String reason) {
        if (!NavTrace.on()) return;
        String uuid = mob == null ? "-" : mob.getUUID().toString();
        int emitted = breakStandTraceEvents.getOrDefault(mob, 0);
        if (emitted >= 128) return;
        breakStandTraceEvents.put(mob, emitted + 1);
        NavTrace.ev("BREAK_STAND_CANDIDATE", "uuid=" + uuid
                + " caller=NavPlanner#buscarPosicionDeAtaque"
                + " reason=" + reason
                + " from=" + from.toShortString()
                + " action=" + actionPos.toShortString()
                + " stand=" + stand.toShortString());
    }

    private static BlockPos buscarPosicionDeAtaque(CollisionGetter level, Mob mob, BlockPos actionPos,
                                                   BlockPos from, int piesDesde,
                                                   NavObstruction.Policies policies) {
        for (BlockPos stand : NavBreakAttackPositionPolicy.candidates(actionPos, from, piesDesde)) {
            if (!NavBreakAttackPositionPolicy.withinActionReach(stand, actionPos)) {
                traceBreakStandCandidate(mob, from, actionPos, stand, "OUT_OF_ACTION_REACH");
                continue;
            }
            if (!NavBreakAttackPositionPolicy.isSingleStepReachable(from, stand, piesDesde)) {
                traceBreakStandCandidate(mob, from, actionPos, stand, "NOT_SINGLE_STEP_REACHABLE");
                continue;
            }
            int dx = stand.getX() - from.getX();
            int dz = stand.getZ() - from.getZ();
            if (Math.abs(dx) == 1 && Math.abs(dz) == 1) {
                BlockPos sideX = new BlockPos(stand.getX(), piesDesde, from.getZ());
                BlockPos sideZ = new BlockPos(from.getX(), piesDesde, stand.getZ());
                if (!NavObstruction.fits(level, mob, sideX)
                        && !NavObstruction.fits(level, mob, sideZ)) {
                    traceBreakStandCandidate(mob, from, actionPos, stand, "DIAGONAL_PINCHED");
                    continue;
                }
            }
            if (policies.isProtected(stand)) {
                traceBreakStandCandidate(mob, from, actionPos, stand, "STAND_PROTECTED");
                continue;
            }
            if (!NavBreakActionPolicy.executable(level, mob, stand, actionPos, policies,
                    NavBreakActionPolicy.ACTION_REACH_SQR)) {
                traceBreakStandCandidate(mob, from, actionPos, stand, "ACTION_NOT_EXECUTABLE");
                continue;
            }
            traceBreakStandCandidate(mob, from, actionPos, stand, "ACCEPTED");
            return stand.immutable();
        }
        return null;
    }

    /**
     * A2 Stage 7C · PLANIFICACION GLOBAL ACOTADA: A* CORRECTA sobre el grafo de movimientos validados.
     * <p>
     * Diferencias deliberadas con {@link #plan}: (1) heuristica ADMISIBLE (solo distancia horizontal, que
     * es cota inferior porque ninguna arista cuesta menos que su desplazamiento horizontal); (2) un nodo
     * cerrado SE REABRE si aparece un `g` menor; (3) TERMINA al EXTRAER la meta, no al encolarla; (4)
     * acotada por radio horizontal y por presupuesto de expansiones, y si no llega devuelve el FRENTE
     * alcanzado mas cercano a la meta (nunca una celda elegida por distancia sin camino).
     * <p>
     * La usa {@code NavExecutor} para elegir el tramo siguiente cuando la mision esta fuera de la ventana
     * local: el objetivo local pasa a ser un waypoint DE LA RUTA GLOBAL, no una celda "mas cerca".
     */
    public static GlobalResult planGlobal(CollisionGetter level, Mob mob, BlockPos start, BlockPos objetivo,
                                          int maxRadio, int verticalRange, int maxExpansions,
                                          NavObstruction.Policies policies,
                                          java.util.Set<BlockPos> construidas) {
        return planGlobal(level, mob, start, objetivo, maxRadio, verticalRange, maxExpansions,
                policies, construidas, null);
    }

    public static GlobalResult planGlobal(CollisionGetter level, Mob mob, BlockPos start, BlockPos objetivo,
                                          int maxRadio, int verticalRange, int maxExpansions,
                                          NavObstruction.Policies policies,
                                          java.util.Set<BlockPos> construidas,
                                          NavDropExclusionPolicy exclusiones) {
        return planGlobal(level, mob, start, objetivo, maxRadio, verticalRange, maxExpansions,
                policies, construidas, exclusiones, null);
    }

    public static GlobalResult planGlobal(CollisionGetter level, Mob mob, BlockPos start, BlockPos objetivo,
                                          int maxRadio, int verticalRange, int maxExpansions,
                                          NavObstruction.Policies policies,
                                          java.util.Set<BlockPos> construidas,
                                          NavDropExclusionPolicy exclusiones,
                                          NavBreakExclusionPolicy exclusionesBreak) {
        return planGlobalInternal(level, mob, start, objetivo, maxRadio, verticalRange, maxExpansions,
                policies, construidas, exclusiones, exclusionesBreak, false, true, false, null);
    }

    /** Short-range tactical A* that shares the validated graph but never emits BREAK transitions. */
    public static GlobalResult planTacticalIncremental(CollisionGetter level, Mob mob, BlockPos start,
                                                        BlockPos objetivo, int maxRadio, int verticalRange,
                                                        int maxExpansions, NavObstruction.Policies policies,
                                                        java.util.Set<BlockPos> construidas,
                                                        NavDropExclusionPolicy exclusiones,
                                                        NavBreakExclusionPolicy exclusionesBreak,
                                                        GlobalSearchHandle handle) {
        if (handle == null) throw new IllegalArgumentException("GlobalSearchHandle is required");
        return planGlobalInternal(level, mob, start, objetivo, maxRadio, verticalRange, maxExpansions,
                policies, construidas, exclusiones, exclusionesBreak, false, false, false, handle);
    }

    private static String cancellationCaller() {
        for (StackTraceElement frame : Thread.currentThread().getStackTrace()) {
            if (!frame.getClassName().equals(NavPlanner.class.getName())
                    && !frame.getClassName().equals(Thread.class.getName())) {
                return frame.getClassName() + "#" + frame.getMethodName() + ":" + frame.getLineNumber();
            }
        }
        return "unknown";
    }

    /** Cancels a pending search when its owning mission is replaced or invalidated. */
    public static void cancelGlobalSearch(GlobalSearchHandle handle) {
        if (handle != null && handle.state != null) {
            GlobalSearchState state = handle.state;
            traceGlobalSearch("GLOBAL_SEARCH_CANCEL", "uuid=" + state.entityUuid
                    + " tick=" + (state.level instanceof net.minecraft.world.level.Level world
                            ? world.getGameTime() : -1L)
                    + " start=" + state.start.toShortString()
                    + " goal=" + state.objective.toShortString()
                    + " exp=" + state.search.expansions()
                    + " frontier=" + state.search.frontierSize()
                    + " pops=" + state.search.totalPops()
                    + " stalePops=" + state.search.totalStalePops()
                    + " closedSkips=" + state.search.totalClosedSkips()
                    + " reopens=" + state.search.totalReopens()
                    + " caller=" + cancellationCaller()
                    + " reason=owner_cancelled");
            NavPlannerMetrics.cancel(state.metricsId, "owner_cancelled");
            handle.state = null;
        }
    }

    /** Advances a retained strategic A* frontier by a bounded slice on each server tick. */
    public static GlobalResult planGlobalIncremental(CollisionGetter level, Mob mob, BlockPos start,
                                                       BlockPos objetivo, int maxRadio, int verticalRange,
                                                       int maxExpansions, NavObstruction.Policies policies,
                                                       java.util.Set<BlockPos> construidas,
                                                       NavDropExclusionPolicy exclusiones,
                                                       NavBreakExclusionPolicy exclusionesBreak,
                                                       GlobalSearchHandle handle) {
        if (handle == null) throw new IllegalArgumentException("GlobalSearchHandle is required");
        return planGlobalInternal(level, mob, start, objetivo, maxRadio, verticalRange, maxExpansions,
                policies, construidas, exclusiones, exclusionesBreak, false, true, false, handle);
    }

    /** Advances an exact-cell A* search in bounded per-tick slices. */
    public static GlobalResult planExactIncremental(CollisionGetter level, Mob mob, BlockPos start,
                                                     BlockPos objetivo, int maxRadio, int verticalRange,
                                                     int maxExpansions, NavObstruction.Policies policies,
                                                     java.util.Set<BlockPos> construidas,
                                                     NavDropExclusionPolicy exclusiones,
                                                     NavBreakExclusionPolicy exclusionesBreak,
                                                     GlobalSearchHandle handle) {
        if (handle == null) throw new IllegalArgumentException("GlobalSearchHandle is required");
        return planGlobalInternal(level, mob, start, objetivo, maxRadio, verticalRange, maxExpansions,
                policies, construidas, exclusiones, exclusionesBreak, true, true, true, handle);
    }

    /**
     * Resumable local-route search for siege navigation. The goal is the exact local waypoint,
     * but unlike physical DROP take-off recovery it retains the full validated action graph:
     * BREAK, BUILD and BRIDGE transitions remain eligible.
     */
    public static GlobalResult planLocalIncremental(CollisionGetter level, Mob mob, BlockPos start,
                                                     BlockPos objetivo, int maxRadio, int verticalRange,
                                                     int maxExpansions, NavObstruction.Policies policies,
                                                     java.util.Set<BlockPos> construidas,
                                                     NavDropExclusionPolicy exclusiones,
                                                     NavBreakExclusionPolicy exclusionesBreak,
                                                     GlobalSearchHandle handle) {
        if (handle == null) throw new IllegalArgumentException("GlobalSearchHandle is required");
        return planGlobalInternal(level, mob, start, objetivo, maxRadio, verticalRange, maxExpansions,
                policies, construidas, exclusiones, exclusionesBreak, true, true, false, handle);
    }

    /**
     * Exact-goal variant for short tactical recoveries. Unlike the strategic global planner's
     * arrival region, this search succeeds only when both the state cell and feet Y equal the
     * requested take-off. It uses the same validated movement graph and hard expansion budget.
     */
    public static GlobalResult planExact(CollisionGetter level, Mob mob, BlockPos start, BlockPos objetivo,
                                         int maxRadio, int verticalRange, int maxExpansions,
                                         NavObstruction.Policies policies,
                                         java.util.Set<BlockPos> construidas,
                                         NavDropExclusionPolicy exclusiones,
                                         NavBreakExclusionPolicy exclusionesBreak) {
        return planGlobalInternal(level, mob, start, objetivo, maxRadio, verticalRange, maxExpansions,
                policies, construidas, exclusiones, exclusionesBreak, true, true, true, null);
    }

    private static long fingerprintSearchTerrain(CollisionGetter level, BlockPos start, BlockPos objective,
                                                  int maxSafeDrop) {
        long hash = 0x9E3779B97F4A7C15L;
        BlockPos[] anchors = {start, objective};
        for (BlockPos anchor : anchors) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos cell = anchor.offset(dx, 0, dz);
                    if (level instanceof net.minecraft.world.level.Level world && !world.hasChunkAt(cell)) {
                        hash = hash * 31L + 0x5A5A5A5AL;
                    } else {
                        hash = hash * 31L + huellaTerreno(level, cell, maxSafeDrop);
                    }
                }
            }
        }
        return hash;
    }

    private static GlobalResult planGlobalInternal(CollisionGetter level, Mob mob, BlockPos start, BlockPos objetivo,
                                                    int maxRadio, int verticalRange, int maxExpansions,
                                                    NavObstruction.Policies policies,
                                                    java.util.Set<BlockPos> construidas,
                                                    NavDropExclusionPolicy exclusiones,
                                                    NavBreakExclusionPolicy exclusionesBreak,
                                                    boolean exactGoal, boolean allowBreak,
                                                    boolean exactRecoveryRules, GlobalSearchHandle handle) {
        long terrainFingerprint = fingerprintSearchTerrain(level, start, objetivo, policies.maxSafeDrop());
        GlobalSearchState retained = handle == null ? null : handle.state;
        if (retained != null && (!retained.start.equals(start) || !retained.objective.equals(objetivo)
                || retained.level != level || retained.exactGoal != exactGoal
                || retained.allowBreak != allowBreak || retained.exactRecoveryRules != exactRecoveryRules
                || retained.terrainFingerprint != terrainFingerprint
                || retained.maxRadio != maxRadio || retained.verticalRange != verticalRange
                || retained.maxExpansions != maxExpansions)) {
            traceGlobalSearch("GLOBAL_SEARCH_RESTART", "uuid=" + mob.getUUID()
                    + " oldStart=" + retained.start.toShortString()
                    + " oldGoal=" + retained.objective.toShortString()
                    + " newStart=" + start.toShortString()
                    + " newGoal=" + objetivo.toShortString()
                    + " startChanged=" + !retained.start.equals(start)
                    + " objectiveChanged=" + !retained.objective.equals(objetivo)
                    + " levelChanged=" + (retained.level != level)
                    + " terrainChanged=" + (retained.terrainFingerprint != terrainFingerprint)
                    + " oldTerrain=" + Long.toUnsignedString(retained.terrainFingerprint, 16)
                    + " newTerrain=" + Long.toUnsignedString(terrainFingerprint, 16)
                    + " oldMode=" + retained.exactGoal + "/" + retained.allowBreak + "/" + retained.exactRecoveryRules
                    + " newMode=" + exactGoal + "/" + allowBreak + "/" + exactRecoveryRules
                    + " oldLimits=" + retained.maxRadio + "/" + retained.verticalRange + "/" + retained.maxExpansions
                    + " newLimits=" + maxRadio + "/" + verticalRange + "/" + maxExpansions
                    + " oldExp=" + retained.search.expansions()
                    + " reason=search_parameters_changed");
            NavPlannerMetrics.cancel(retained.metricsId, "search_parameters_changed");
            if (handle != null) handle.state = null;
            retained = null;
        }
        if (retained != null) {
            return advanceGlobalSearch(mob, retained, handle);
        }
        if (start.equals(objetivo)) {
            return new GlobalResult(new NavRoute(List.of(new NavRoute.Node(objetivo, NavRoute.Transition.WALK)),
                    objetivo), objetivo, true, 0, false, "inicio==fin",
                    "global inicio==fin " + objetivo.toShortString(), false);
        }
        final double ox = objetivo.getX() + 0.5D;
        final double oy = objetivo.getY() + 0.5D;
        final double oz = objetivo.getZ() + 0.5D;
        final int[] contadores = new int[2]; // aristas, encolados
        final boolean[] firstExpansionTraced = {false};
        NavGraphSearch.Graph graph = new NavGraphSearch.Graph() {
            @Override
            public void expand(long state, int feet, java.util.function.Consumer<NavGraphSearch.Edge> out) {
                BlockPos pos = BlockPos.of(state);
                final boolean traceThisExpansion = TRACE_GLOBAL_SEARCH && NavTrace.on()
                        && !firstExpansionTraced[0];
                if (traceThisExpansion) {
                    firstExpansionTraced[0] = true;
                    traceGlobalSearch("GLOBAL_FIRST_EXPANSION_START", "uuid=" + mob.getUUID()
                            + " start=" + start.toShortString()
                            + " goal=" + objetivo.toShortString()
                            + " expanded=" + pos.toShortString()
                            + " feet=" + feet + " exactGoal=" + exactGoal
                            + " verticalRange=" + verticalRange + " maxRadio=" + maxRadio);
                }
                for (int[] off : OFFSETS) {
                    BlockPos next = new BlockPos(pos.getX() + off[0], pos.getY(), pos.getZ() + off[1]);
                    int[] niveles = NavVerticalSearchPolicy.levels(off[0] == 0 && off[1] == 0,
                            verticalRange, policies.maxSafeDrop());
                    for (int dy : niveles) {
                        BlockPos candidate = next.offset(0, dy, 0);
                        if (Math.abs(candidate.getX() - start.getX()) > maxRadio
                                || Math.abs(candidate.getZ() - start.getZ()) > maxRadio) {
                            continue;
                        }
                        Arista arista = validarArista(level, mob, pos, candidate, feet, objetivo.getY(), policies,
                                construidas, exclusionesBreak, allowBreak);
                        if (!allowBreak && arista.kind() == NavObstruction.Kind.BREAKABLE) {
                            continue;
                        }
                        if (traceThisExpansion) {
                            BlockPos feetCell = arista.piesHasta() == PIES_NO_EJECUTABLE
                                    ? candidate : new BlockPos(candidate.getX(), arista.piesHasta(), candidate.getZ());
                            boolean feetFits = arista.piesHasta() != PIES_NO_EJECUTABLE
                                    && NavObstruction.fits(level, mob, feetCell);
                            boolean feetSupport = arista.piesHasta() != PIES_NO_EJECUTABLE
                                    && NavObstruction.hasSupport(level, feetCell);
                            boolean chunkLoaded = level instanceof net.minecraft.world.level.LevelReader reader
                                    && reader.hasChunkAt(candidate);
                            traceGlobalSearch("GLOBAL_FIRST_EXPANSION_CANDIDATE", "uuid=" + mob.getUUID()
                                    + " from=" + pos.toShortString()
                                    + " candidate=" + candidate.toShortString()
                                    + " kind=" + arista.kind()
                                    + " rejection=" + arista.rechazo()
                                    + " edgeValid=" + arista.valida()
                                    + " transition=" + arista.transicion()
                                    + " feetFrom=" + feet + " feetResult=" + arista.piesHasta()
                                    + " cost=" + arista.coste()
                                    + " fits=" + NavObstruction.fits(level, mob, candidate)
                                    + " hasSupport=" + NavObstruction.hasSupport(level, candidate)
                                    + " headClear=" + NavObstruction.headClearOneUp(level, mob, candidate)
                                    + " protected=" + policies.isProtected(candidate)
                                    + " chunkLoaded=" + chunkLoaded
                                    + " blockState=" + level.getBlockState(candidate).toString().replace(' ', '_')
                                    + " feetFits=" + feetFits + " feetSupport=" + feetSupport
                                    + " action=" + (arista.actionPos() == null ? "-" : arista.actionPos().toShortString())
                                    + " stand=" + (arista.standPos() == null ? "-" : arista.standPos().toShortString()));
                        }
                        // Exact-recovery forensic: report only the one-block-below-goal candidate
                        // and its cardinal predecessor. This is deliberately sparse and read-only.
                        if (exactGoal && candidate.equals(objetivo.below())
                                && pos.getY() == candidate.getY()
                                && Math.abs(pos.getX() - candidate.getX())
                                        + Math.abs(pos.getZ() - candidate.getZ()) == 1
                                && NavTrace.on()) {
                            BlockPos feetCell = new BlockPos(candidate.getX(), arista.piesHasta(),
                                    candidate.getZ());
                            NavTrace.ev("DROP_TAKEOFF_EXACT_EDGE_DIAG", "from=" + pos.toShortString()
                                    + " candidate=" + candidate.toShortString()
                                    + " goal=" + objetivo.toShortString()
                                    + " kind=" + arista.kind()
                                    + " accepted=" + arista.valida()
                                    + " rejection=" + arista.rechazo()
                                    + " transition=" + arista.transicion()
                                    + " feetFrom=" + feet + " feetTo=" + arista.piesHasta()
                                    + " cost=" + arista.coste()
                                    + " protected=" + policies.isProtected(candidate)
                                    + " candidateFits=" + NavObstruction.fits(level, mob, candidate)
                                    + " candidateSupport=" + NavObstruction.hasSupport(level, candidate)
                                    + " candidateHeadClear=" + NavObstruction.headClearOneUp(level, mob, candidate)
                                    + " feetFits=" + (arista.piesHasta() != PIES_NO_EJECUTABLE
                                            && NavObstruction.fits(level, mob, feetCell))
                                    + " feetSupport=" + (arista.piesHasta() != PIES_NO_EJECUTABLE
                                            && NavObstruction.hasSupport(level, feetCell))
                                    + " snapshot={" + NavObstruction.snapshot(level, mob, candidate, policies) + "}");
                        }
                        contadores[0]++;
                        if (!arista.valida()) {
                            continue;
                        }
                        // Exact take-off recovery is confined to a bounded vertical envelope around
                        // its grounded source as well as the horizontal radius. Strategic global
                        // navigation retains its existing per-edge vertical semantics.
                        if (exactRecoveryRules) {
                            if (Math.abs(arista.piesHasta() - start.getY()) > verticalRange) {
                                continue;
                            }
                            if (!NavExactSearchTransitionPolicy.allows(arista.transicion(), feet,
                                    arista.piesHasta(), true)) {
                                continue; // physical take-off recovery allows only its narrow transition contract
                            }
                        }
                        if (exclusiones != null && arista.transicion() == NavRoute.Transition.DROP) {
                            BlockPos landing = sucesorCanonico(candidate, arista.kind(), arista.transicion(), arista.piesHasta());
                            long clave = NavDropExclusionPolicy.clave(pos.getX(), pos.getY(), pos.getZ(),
                                    landing.getX(), landing.getY(), landing.getZ());
                            long claveDestino = NavDropExclusionPolicy.claveDestino(
                                    landing.getX(), landing.getY(), landing.getZ());
                            boolean edgeRegistered = exclusiones.contiene(clave);
                            boolean destinationRegistered = exclusiones.contiene(claveDestino);
                            if (edgeRegistered || destinationRegistered) {
                                long huella = huellaTerreno(level, landing, policies.maxSafeDrop());
                                Long huellaDestinoRegistrada = exclusiones.huellaRegistrada(claveDestino);
                                if (destinationRegistered && huellaDestinoRegistrada != null
                                        && huellaDestinoRegistrada.longValue() != huella && NavTrace.on()) {
                                    NavTrace.ev("DROP_DESTINATION_EXCLUSION_STALE", "uuid=" + mob.getUUID()
                                            + " landing=" + landing.toShortString()
                                            + " stored=" + huellaDestinoRegistrada + " actual=" + huella);
                                }
                                boolean edgeExcluded = exclusiones.excluida(clave, huella);
                                boolean destinationExcluded = exclusiones.excluida(claveDestino, huella);
                                if (edgeExcluded || destinationExcluded) {
                                    if (destinationExcluded && NavTrace.on()) {
                                        NavTrace.ev("DROP_DESTINATION_EXCLUSION_HIT", "uuid=" + mob.getUUID()
                                                + " from=" + pos.toShortString()
                                                + " landing=" + landing.toShortString()
                                                + " fingerprint=" + huella);
                                    }
                                    continue;
                                }
                            }
                        }
                        double cost = arista.coste();
                        if (off[0] != 0 && off[1] != 0) {
                            cost *= 1.4142D;
                        }
                        // The search state is the cell that will become traversable after the action.
                        // BREAK's attack stand is carried separately on the route node; using it as
                        // the graph key collapses BREAK into a cheaper WALK edge to the same cell.
                        BlockPos estado = sucesorCanonico(candidate, arista.kind(),
                                arista.transicion(), arista.piesHasta());
                        contadores[1]++;
                        out.accept(new NavGraphSearch.Edge(estado.asLong(), cost,
                                arista.transicion(), arista.piesHasta(), arista.actionPos(),
                                arista.standPos()));
                    }
                }
                if (traceThisExpansion) {
                    traceGlobalSearch("GLOBAL_FIRST_EXPANSION_END", "uuid=" + mob.getUUID()
                            + " candidates=" + contadores[0] + " enqueued=" + contadores[1]);
                }
            }

            @Override
            public boolean goal(long state, int feet) {
                BlockPos position = BlockPos.of(state);
                return exactGoal
                        ? position.equals(objetivo) && feet == objetivo.getY()
                        : esMetaGlobal(position, feet, ox, oy, oz);
            }

            @Override
            public double heuristic(long state) {
                return heuristicaGlobal(BlockPos.of(state), objetivo, policies.maxSafeDrop());
            }

            @Override
            public double distance(long state) {
                return distanciaGlobal(BlockPos.of(state), objetivo);
            }
        };
        NavGraphSearch.Session search = NavGraphSearch.begin(start.asLong(), start.getY(), graph, maxExpansions);
        // A3 · instrumentación: el id se guarda en el estado retenido para medir cada avance y el cierre.
        final long metricsId = NavPlannerMetrics.enabled()
                ? NavPlannerMetrics.begin(exactRecoveryRules ? NavPlannerMetrics.Tipo.GLOBAL_EXACT
                        : exactGoal ? NavPlannerMetrics.Tipo.LOCAL : NavPlannerMetrics.Tipo.GLOBAL,
                        mob.getUUID(), tickDeInstrumentacion(level), maxExpansions)
                : NavPlannerMetrics.SIN_BUSQUEDA;
        GlobalSearchState created = new GlobalSearchState(level, start, objetivo, exactGoal, allowBreak,
                exactRecoveryRules, terrainFingerprint, maxRadio, verticalRange, maxExpansions, contadores, search,
                mob.getUUID().toString(), metricsId);
        traceGlobalSearch("GLOBAL_SEARCH_START", "uuid=" + created.entityUuid
                + " start=" + start.toShortString() + " goal=" + objetivo.toShortString()
                + " exactGoal=" + exactGoal + " exactRecoveryRules=" + exactRecoveryRules
                + " maxRadio=" + maxRadio + " verticalRange=" + verticalRange
                + " maxExpansions=" + maxExpansions);
        if (handle != null) {
            handle.generation++;
            handle.state = created;
        }
        return advanceGlobalSearch(mob, created, handle);
    }

    private static GlobalResult advanceGlobalSearch(Mob mob, GlobalSearchState state, GlobalSearchHandle handle) {
        // A3 · instrumentación: una medición por llamada (un avance lógico), con el delta de expansiones del slice.
        final long metricsT0 = state.metricsId != NavPlannerMetrics.SIN_BUSQUEDA ? System.nanoTime() : 0L;
        final int metricsExpansionesAntes = state.metricsId != NavPlannerMetrics.SIN_BUSQUEDA
                ? state.search.expansions() : 0;
        boolean complete;
        try {
            if (handle == null) {
                // Legacy callers remain synchronous even if stale OPEN entries require extra queue-pop slices.
                do {
                    complete = state.search.advance(state.maxExpansions);
                } while (!complete);
            } else {
                long gameTick = tickDeInstrumentacion(state.level);
                long sliceNanos = gameTick < 0L
                        ? NavPlanningTickBudget.MAX_EXECUTOR_SLICE_NANOS
                        : NavPlanningTickBudget.acquire(mob.getUUID(), gameTick);
                if (sliceNanos <= 0L) {
                    complete = state.search.complete();
                } else {
                    long sliceStarted = System.nanoTime();
                    complete = state.search.advance(GLOBAL_EXPANSIONS_PER_TICK, sliceNanos);
                    if (gameTick >= 0L) {
                        NavPlanningTickBudget.complete(mob.getUUID(), gameTick,
                                System.nanoTime() - sliceStarted);
                    }
                }
            }
        } catch (RuntimeException ex) {
            // A3 · una busqueda que lanza no debe quedar abierta en las metricas hasta el desalojo.
            NavPlannerMetrics.cancel(state.metricsId, "advance_exception");
            throw ex;
        }
        if (state.metricsId != NavPlannerMetrics.SIN_BUSQUEDA) {
            NavPlannerMetrics.advance(state.metricsId, state.search.expansions() - metricsExpansionesAntes,
                    System.nanoTime() - metricsT0);
        }
        if (!complete) {
            String summary = "global pendiente inicio=" + state.start.toShortString()
                    + " meta=" + state.objective.toShortString()
                    + " exp=" + state.search.expansions() + "/" + state.maxExpansions
                    + " slice=" + GLOBAL_EXPANSIONS_PER_TICK
                    + " frontera=" + state.search.frontierSize()
                    + " pops=" + state.search.totalPops()
                    + " stalePops=" + state.search.totalStalePops()
                    + " closedSkips=" + state.search.totalClosedSkips()
                    + " reopens=" + state.search.totalReopens()
                    + " lastSlice={exp=" + state.search.lastExpansions()
                    + ",pops=" + state.search.lastPops()
                    + ",stale=" + state.search.lastStalePops()
                    + ",closed=" + state.search.lastClosedSkips()
                    + ",reopens=" + state.search.lastReopens() + "}";
            return new GlobalResult(new NavRoute(List.of(), state.start), state.start, false,
                    state.search.expansions(), false, "planificación global pendiente", summary, true);
        }
        if (handle != null) handle.state = null;
        BlockPos start = state.start;
        BlockPos objetivo = state.objective;
        boolean exactGoal = state.exactGoal;
        int maxRadio = state.maxRadio;
        int verticalRange = state.verticalRange;
        int maxExpansions = state.maxExpansions;
        int[] contadores = state.counters;
        NavGraphSearch.Result resultado = state.search.result();
        // A3 · cierre de la instrumentación con el resultado REAL de la búsqueda (sin inferir nada).
        if (state.metricsId != NavPlannerMetrics.SIN_BUSQUEDA) {
            NavPlannerMetrics.end(state.metricsId, resultado.found(), resultado.hitBudget(),
                    resultado.route().size(), resultado.reason());
        }
        traceGlobalSearch("GLOBAL_SEARCH_COMPLETE", "uuid=" + state.entityUuid
                + " start=" + state.start.toShortString()
                + " goal=" + state.objective.toShortString()
                + " exp=" + resultado.expansions()
                + " frontier=" + state.search.frontierSize()
                + " found=" + resultado.found()
                + " hitBudget=" + resultado.hitBudget()
                + " pops=" + state.search.totalPops()
                + " stalePops=" + state.search.totalStalePops()
                + " closedSkips=" + state.search.totalClosedSkips()
                + " reopens=" + state.search.totalReopens()
                + " reason=" + resultado.reason().replace(' ', '_')
                + " routeNodes=" + resultado.route().size());
        int expansions = resultado.expansions();
        boolean hitBudget = resultado.hitBudget();
        BlockPos found = globalFoundPosition(resultado, start);
        BlockPos frente = BlockPos.of(resultado.front());
        double mejorDistFrente = distanciaGlobal(frente, objetivo);
        StringBuilder resumen = new StringBuilder();
        resumen.append("global exactGoal=").append(exactGoal)
                .append(" inicio=").append(start.toShortString())
                .append(" meta=").append(objetivo.toShortString())
                .append(" radio=").append(maxRadio).append(" V=").append(verticalRange)
                .append(" exp=").append(expansions).append("/").append(maxExpansions)
                .append(" presupuesto=").append(hitBudget)
                .append(" aristas=").append(contadores[0]).append(" encolados=").append(contadores[1]);
        if (!resultado.found()) {
            String motivo = hitBudget ? "presupuesto global agotado"
                    : "el frente alcanzable se agoto dentro del radio " + maxRadio;
            resumen.append(" frente=").append(frente.toShortString())
                    .append(" dFrente3D=").append(String.format(java.util.Locale.ROOT, "%.1f",
                            Math.sqrt(mejorDistFrente)))
                    .append(" dFrenteXZ=").append(String.format(java.util.Locale.ROOT, "%.1f",
                            Math.sqrt(horizontalAlCuadrado(frente, objetivo))))
                    .append(" dFrenteY=").append(Math.max(0, Math.abs(frente.getY() - objetivo.getY()) - 1))
                    .append(" motivo=").append(motivo);
            List<NavRoute.Node> nodosFrente = new ArrayList<>();
            for (NavGraphSearch.Step paso : resultado.route()) {
                BlockPos routeState = BlockPos.of(paso.state());
                BlockPos routePos = NavRouteNodePolicy.routePosition(routeState, paso.transition(),
                        paso.feet(), paso.standPos());
                nodosFrente.add(new NavRoute.Node(routePos, paso.transition(), paso.actionPos()));
            }
            resumen.append(" rutaFrente=").append(nodosFrente.size());
            return new GlobalResult(new NavRoute(nodosFrente, frente), frente, false, expansions, hitBudget,
                    motivo, resumen.toString(), false);
        }
        List<NavRoute.Node> nodes = new ArrayList<>();
        for (NavGraphSearch.Step paso : resultado.route()) {
            BlockPos routeState = BlockPos.of(paso.state());
            BlockPos routePos = NavRouteNodePolicy.routePosition(routeState, paso.transition(),
                    paso.feet(), paso.standPos());
            nodes.add(new NavRoute.Node(routePos, paso.transition(), paso.actionPos()));
        }
        resumen.append(" ruta=").append(nodes.size());
        return new GlobalResult(new NavRoute(nodes, objetivo), objetivo, true, expansions, hitBudget,
                "meta alcanzada", resumen.toString(), false);
    }

    /**
     * Resolves the terminal state of a successful global search. An empty route is valid when
     * the search start already satisfies the goal predicate; in that case the endpoint is start.
     * Never index the final route node without checking this contract.
     */
    static BlockPos globalFoundPosition(NavGraphSearch.Result resultado, BlockPos start) {
        if (resultado == null || !resultado.found()) {
            return null;
        }
        List<NavGraphSearch.Step> route = resultado.route();
        return route.isEmpty() ? start : BlockPos.of(route.get(route.size() - 1).state());
    }

    /** A2 Stage 7C · cota inferior admisible horizontal + vertical hacia la region de meta. */
    private static double heuristicaGlobal(BlockPos a, BlockPos b, int maxSafeDrop) {
        // A2 · si la meta está POR ENCIMA se usa la cota dirigida: prioriza subir en vez de drenarse a las cuevas.
        return NavGoalMetric.heuristicClimbing(a.getX(), a.getY(), a.getZ(), b.getX(), b.getY(), b.getZ(),
                RADIO_DE_LLEGADA_SQR, 1.0D, SUBIDA_MAXIMA, maxSafeDrop);
    }

    /** Distancia 3D al cuadrado de la region de meta para seleccionar un frente parcial util. */
    private static double distanciaGlobal(BlockPos a, BlockPos b) {
        return NavGoalMetric.frontDistanceSquared(a.getX(), a.getY(), a.getZ(),
                b.getX(), b.getY(), b.getZ(), RADIO_DE_LLEGADA_SQR, 1.0D);
    }

    private static double horizontalAlCuadrado(BlockPos a, BlockPos b) {
        double dx = a.getX() - b.getX();
        double dz = a.getZ() - b.getZ();
        return dx * dx + dz * dz;
    }

    /** A2 Stage 7C · ¿esta celda de pie alcanza la meta global (misma altura y a menos de 1.5 bloques)? */
    private static boolean esMetaGlobal(BlockPos pos, int pies, double ox, double oy, double oz) {
        double dx = (pos.getX() + 0.5D) - ox;
        double dz = (pos.getZ() + 0.5D) - oz;
        double dy = (pies + 0.5D) - oy;
        return dx * dx + dz * dz <= RADIO_DE_LLEGADA_SQR && Math.abs(dy) <= 1.0D;
    }

    /**
     * Eight horizontal neighbours plus a same-column vertical probe. Every resulting edge
     * still passes through validarArista; the extra direction does not bypass safe-drop,
     * support, collision, headroom, protection or physical landing validation.
     */
    private static final int[][] OFFSETS = NavNeighborPolicy.offsets();

    /** Ordinary movement may rise at most one block per edge; higher ascent requires sequential BUILD nodes. */
    private static final int SUBIDA_MAXIMA = NavVerticalTransitionPolicy.MAX_ORDINARY_ASCENT;

    /** Valle de "no es un movimiento ejecutable" para {@link #piesResultantes}. */
    private static final int PIES_NO_EJECUTABLE = Integer.MIN_VALUE;

    /**
     * A2 Stage 6D · FIX 2 · NIVEL DE PIES que resulta de ejecutar la transicion hacia {@code cell}.
     * <p>
     * Medido en `a2n-20261016-142948`: la ruta aceptada contenia la arista `JUMP_UP@129,85,-8 -> WALK@130,81,-8`,
     * es decir un desplazamiento VERTICAL de 4 bloques con etiqueta `WALK`, solo porque los dos extremos se
     * clasificaban por separado como transitables. La clasificacion de una celda NO es la validez de una arista:
     * esta funcion da la magnitud que sí lo decide.
     */
    /**
     * Fingerprint of the landing and its complete bounded fall corridor. Including blocks above the
     * landing is essential: a leaf/overhang at landing+2 must invalidate the exclusion when it changes.
     * The fixed height makes the fingerprint independent of which adjacent take-off cell found the landing.
     */
    static long huellaBreak(CollisionGetter level, BlockPos stand, BlockPos target) {
        long h = 17L;
        BlockPos[] cells = {stand, stand.above(), stand.below(), target, target.above(),
                new BlockPos((stand.getX() + target.getX()) / 2, (stand.getY() + target.getY()) / 2,
                        (stand.getZ() + target.getZ()) / 2)};
        for (BlockPos cell : cells) h = h * 31L + level.getBlockState(cell).hashCode();
        return h;
    }

    static long huellaTerreno(CollisionGetter level, BlockPos p, int maxSafeDrop) {
        long h = level.getBlockState(p).hashCode();
        h = h * 31L + level.getBlockState(p.above()).hashCode();
        for (int dy = 2; dy <= Math.max(1, maxSafeDrop); dy++) {
            h = h * 31L + level.getBlockState(p.above(dy)).hashCode();
        }
        h = h * 31L + level.getBlockState(p.below()).hashCode();
        return h;
    }

    static BlockPos estadoSucesor(BlockPos candidate, NavRoute.Transition transicion, int piesHasta) {
        // Every state key identifies the entity's validated feet cell. DROP used to retain the
        // raw unsupported candidate Y while carrying the landing Y separately in feetTo.
        return (transicion == NavRoute.Transition.STEP_UP
                || transicion == NavRoute.Transition.JUMP_UP
                || transicion == NavRoute.Transition.DROP)
                ? new BlockPos(candidate.getX(), piesHasta, candidate.getZ())
                : transicion == NavRoute.Transition.BUILD
                ? NavBuildTransitionPolicy.successorFeet(candidate) : candidate;
    }

    /**
     * Canonical successor: the A* state is always the resulting physical feet cell.
     * DROP, STEP_UP and BUILD must not retain a raw candidate Y that differs from validated feet.
     * Terrain action cells remain separate route metadata.
     */
    static BlockPos sucesorCanonico(BlockPos candidate, NavObstruction.Kind kind,
                                    NavRoute.Transition transicion, int piesHasta) {
        boolean usarPiesValidados = kind == NavObstruction.Kind.STEP_UP || kind == NavObstruction.Kind.JUMP_UP
                || transicion == NavRoute.Transition.DROP || transicion == NavRoute.Transition.BUILD;
        int[] s = NavSuccessorPolicy.sucesor(candidate.getX(), candidate.getY(), candidate.getZ(),
                usarPiesValidados, piesHasta);
        return new BlockPos(s[0], s[1], s[2]);
    }

    private static int piesResultantes(NavObstruction.Kind kind, BlockPos cell, CollisionGetter level,
                                       NavObstruction.Policies policies) {
        return switch (kind) {
            // La celda es la posicion de pie: se camina (o se rompe) hasta quedar en ella.
            case PASSABLE, BREAKABLE -> cell.getY();
            // Celda sin suelo: se cae hasta el primer suelo firme por debajo.
            case DROP -> cell.getY() - NavObstruction.caidaReal(level, cell, policies.maxSafeDrop() + 2);
            // Celda bloqueada a la altura de los pies con hueco encima: se sube 1.
            case STEP_UP -> cell.getY() + 1;
            // Legacy enum only; a two-block jump is not an executable planner result.
            case JUMP_UP -> PIES_NO_EJECUTABLE;
            // Intocable o infranqueable: no es un movimiento.
            case PROTECTED, BLOCKED -> PIES_NO_EJECUTABLE;
        };
    }

    private NavPlanner() {
    }

    private record Node(BlockPos pos, double g, double f, double dirX, double dirZ) {
    }

    private static double heuristic(BlockPos a, BlockPos b) {
        double dx = a.getX() - b.getX();
        double dz = a.getZ() - b.getZ();
        double dy = (a.getY() - b.getY()) * 1.2D;
        return Math.sqrt(dx * dx + dz * dz) + Math.abs(dy);
    }

    /**
     * Busca una ruta de {@code start} a {@code goal}.
     *
     * @param maxExpansions presupuesto DURO de expansiones; al agotarlo se devuelve lo mejor encontrado (o vacío),
     *                      nunca se sigue buscando.
     */
    public static Result plan(CollisionGetter level, Mob mob, BlockPos start, BlockPos goal,
                              int horizontalRange, int verticalRange, int maxExpansions,
                              NavObstruction.Policies policies) {
        return plan(level, mob, start, goal, horizontalRange, verticalRange, maxExpansions, policies, null);
    }

    /**
     * A2 Stage 4Q · Igual que {@link #plan} pero con la <b>geometria construida</b>: las celdas de
     * {@code construidas} se consideran pisables aunque el mundo aun no las tenga, de modo que un escalon
     * construido pasa a formar parte de la ruta aceptada en vez de ser un efecto secundario ciego.
     */
    public static Result plan(CollisionGetter level, Mob mob, BlockPos start, BlockPos goal,
                              int horizontalRange, int verticalRange, int maxExpansions,
                              NavObstruction.Policies policies,
                              java.util.Set<BlockPos> construidas) {
        return plan(level, mob, start, goal, horizontalRange, verticalRange, maxExpansions,
                policies, construidas, null);
    }

    public static Result plan(CollisionGetter level, Mob mob, BlockPos start, BlockPos goal,
                              int horizontalRange, int verticalRange, int maxExpansions,
                              NavObstruction.Policies policies,
                              java.util.Set<BlockPos> construidas,
                              NavDropExclusionPolicy exclusiones) {
        return plan(level, mob, start, goal, horizontalRange, verticalRange, maxExpansions,
                policies, construidas, exclusiones, null);
    }

    /**
     * A3 · <b>Instrumentación del plan LOCAL</b>: envuelve {@link #planImpl} (mismo cuerpo, mismas firmas y mismos
     * resultados) midiendo duración real y expansiones. Con el flag apagado no toca el reloj ni asigna nada.
     */
    public static Result plan(CollisionGetter level, Mob mob, BlockPos start, BlockPos goal,
                              int horizontalRange, int verticalRange, int maxExpansions,
                              NavObstruction.Policies policies,
                              java.util.Set<BlockPos> construidas,
                              NavDropExclusionPolicy exclusiones,
                              NavBreakExclusionPolicy exclusionesBreak) {
        final long metricsId = NavPlannerMetrics.enabled()
                ? NavPlannerMetrics.begin(NavPlannerMetrics.Tipo.LOCAL,
                        mob == null ? null : mob.getUUID(), tickDeInstrumentacion(level), maxExpansions)
                : NavPlannerMetrics.SIN_BUSQUEDA;
        final long metricsT0 = metricsId != NavPlannerMetrics.SIN_BUSQUEDA ? System.nanoTime() : 0L;
        Result resultado;
        try {
            resultado = planImpl(level, mob, start, goal, horizontalRange, verticalRange, maxExpansions,
                    policies, construidas, exclusiones, exclusionesBreak);
        } catch (RuntimeException ex) {
            // A3 · si el plan lanza, la busqueda medida no queda abierta para siempre. Se re-lanza la misma excepcion:
            // el comportamiento del planner NO cambia (el flag apagado hace que cancel sea no-op).
            NavPlannerMetrics.cancel(metricsId, "plan_exception");
            throw ex;
        }
        if (metricsId != NavPlannerMetrics.SIN_BUSQUEDA && resultado != null) {
            NavPlannerMetrics.advance(metricsId, resultado.expansions(), System.nanoTime() - metricsT0);
            NavRoute ruta = resultado.route();
            int longitud = ruta == null ? 0 : ruta.nodes().size();
            NavPlannerMetrics.end(metricsId, ruta != null && !ruta.isEmpty(), resultado.hitBudget(),
                    longitud, motivoLocal(resultado));
        }
        return resultado;
    }

    /** Motivo acotado para la métrica local; no influye en el plan. */
    private static String motivoLocal(Result resultado) {
        if (resultado.hitDeadline()) {
            return "deadline de reloj local agotado";
        }
        if (resultado.hitBudget()) {
            return "presupuesto local de expansiones agotado";
        }
        NavRoute ruta = resultado.route();
        return ruta == null || ruta.isEmpty() ? "sin ruta" : "meta alcanzada";
    }

    private static Result planImpl(CollisionGetter level, Mob mob, BlockPos start, BlockPos goal,
                                   int horizontalRange, int verticalRange, int maxExpansions,
                                   NavObstruction.Policies policies,
                                   java.util.Set<BlockPos> construidas,
                                   NavDropExclusionPolicy exclusiones,
                                   NavBreakExclusionPolicy exclusionesBreak) {
        DIAG_START = DIAG_DROP ? start.immutable() : null;
        if (start.equals(goal)) {
            return new Result(new NavRoute(List.of(new NavRoute.Node(goal, NavRoute.Transition.WALK)), goal), 0, false,
                    "inicio==fin: ya se esta en el destino");
        }
        PriorityQueue<Node> open = new PriorityQueue<>(Comparator.comparingDouble(Node::f));
        Map<BlockPos, Double> bestG = new HashMap<>();
        Map<BlockPos, BlockPos> cameFrom = new HashMap<>();
        Map<BlockPos, NavRoute.Transition> transitionTo = new HashMap<>();
        Map<BlockPos, BlockPos> actionTo = new HashMap<>();
        Map<BlockPos, BlockPos> standTo = new HashMap<>();
        /** A2 Stage 6D · FIX 2 · nivel de PIES con el que se llega a cada nodo (no siempre es `pos.getY()`). */
        Map<BlockPos, Integer> piesDe = new HashMap<>();
        Set<BlockPos> closed = new HashSet<>();

        open.add(new Node(start, 0.0D, heuristic(start, goal), 0.0D, 0.0D));
        bestG.put(start, 0.0D);
        piesDe.put(start, start.getY());

        int expansions = 0;
        boolean hitBudget = false;
        boolean hitDeadline = false;
        BlockPos found = null;
        // A2 diagnostico: desglose por categoria de obstruccion y candidatos realmente encolados.
        int[] porCategoria = new int[NavObstruction.Kind.values().length];
        int evaluados = 0;
        /** A2 Stage 4V · aristas rechazadas por superar la caida segura y no ser construibles. */
        final int[] porCategoriaRechazadasPorCaida = {0};
        /** A2 Stage 6D · FIX 2 · aristas rechazadas porque el desplazamiento vertical real no es ejecutable. */
        int aristasRechazadasPorDesnivel = 0;
        /** A2 Stage 6D · FIX 2 · aristas rechazadas porque su nodo NO es una posicion de pie real. */
        int aristasRechazadasPorNodoNoPisable = 0;
        int encolados = 0;
        boolean metaEncolada = false;
        final long planDeadlineNanos = System.nanoTime() + MAX_PLAN_MILLIS * 1_000_000L;

        while (!open.isEmpty()) {
            if (System.nanoTime() > planDeadlineNanos) {
                hitBudget = true;
                hitDeadline = true;
                break;
            }
            Node current = open.poll();
            BlockPos pos = current.pos();
            if (closed.contains(pos)) {
                continue;
            }
            if (!NavExpansionBudgetPolicy.canExpand(expansions, maxExpansions)) {
                hitBudget = true;
                break;
            }
            closed.add(pos);
            expansions++;
            if (pos.equals(goal)) {
                found = pos;
                break;
            }
            for (int[] off : OFFSETS) {
                BlockPos next = new BlockPos(pos.getX() + off[0], pos.getY(), pos.getZ() + off[1]);
                // Y se resuelve probando niveles cercanos: el planificador decide la altura, no la asume.
                int[] niveles = NavVerticalSearchPolicy.levels(off[0] == 0 && off[1] == 0,
                        verticalRange, policies.maxSafeDrop());
                for (int dy : niveles) {
                    BlockPos candidate = next.offset(0, dy, 0);
                    if (Math.abs(candidate.getX() - start.getX()) > horizontalRange
                            || Math.abs(candidate.getZ() - start.getZ()) > horizontalRange) {
                        continue;
                    }
                    // A2 Stage 7C · la validacion de arista vive en UN solo sitio (`validarArista`) y la comparten
                    // la busqueda local y la global: mismo grafo, mismas reglas, mismos contadores.
                    Arista arista = validarArista(level, mob, pos, candidate,
                            piesDe.getOrDefault(pos, pos.getY()), goal.getY(), policies, construidas, exclusionesBreak);
                    NavObstruction.Kind kind = arista.kind();
                    evaluados++;
                    porCategoria[kind.ordinal()]++;
                    switch (arista.rechazo()) {
                        case CAIDA_INSEGURA -> porCategoriaRechazadasPorCaida[0]++;
                        case DESNIVEL -> aristasRechazadasPorDesnivel++;
                        case NODO_NO_PISABLE -> aristasRechazadasPorNodoNoPisable++;
                        default -> { }
                    }
                    if (!arista.valida()) {
                        continue;
                    }
                    double cost = arista.coste();
                    NavRoute.Transition transicion = arista.transicion();
                    int piesHasta = arista.piesHasta();
                    // BREAK changes the graph state to the formerly solid action cell. The mob's
                    // physical stand position is route metadata, not the successor state.
                    BlockPos sucesor = sucesorCanonico(candidate, arista.kind(), transicion, piesHasta);
                    if (exclusiones != null && transicion == NavRoute.Transition.DROP) {
                        long clave = NavDropExclusionPolicy.clave(pos.getX(), pos.getY(), pos.getZ(),
                                sucesor.getX(), sucesor.getY(), sucesor.getZ());
                        long claveDestino = NavDropExclusionPolicy.claveDestino(
                                sucesor.getX(), sucesor.getY(), sucesor.getZ());
                        boolean edgeRegistered = exclusiones.contiene(clave);
                        boolean destinationRegistered = exclusiones.contiene(claveDestino);
                        if (edgeRegistered || destinationRegistered) {
                            long huella = huellaTerreno(level, sucesor, policies.maxSafeDrop());
                            Long huellaDestinoRegistrada = exclusiones.huellaRegistrada(claveDestino);
                            if (destinationRegistered && huellaDestinoRegistrada != null
                                    && huellaDestinoRegistrada.longValue() != huella && NavTrace.on()) {
                                NavTrace.ev("DROP_LOCAL_EXCLUSION_STALE", "uuid=" + mob.getUUID()
                                        + " landing=" + sucesor.toShortString()
                                        + " stored=" + huellaDestinoRegistrada + " actual=" + huella);
                            }
                            boolean edgeExcluded = exclusiones.excluida(clave, huella);
                            boolean destinationExcluded = exclusiones.excluida(claveDestino, huella);
                            if (edgeExcluded || destinationExcluded) {
                                if (destinationExcluded && NavTrace.on()) {
                                    NavTrace.ev("DROP_LOCAL_EXCLUSION_HIT", "uuid=" + mob.getUUID()
                                            + " from=" + pos.toShortString()
                                            + " landing=" + sucesor.toShortString()
                                            + " fingerprint=" + huella);
                                }
                                continue;
                            }
                        }
                    }
                    if (off[0] != 0 && off[1] != 0) {
                        cost *= 1.4142D; // diagonal
                    }
                    if (current.dirX() != 0.0D || current.dirZ() != 0.0D) {
                        boolean sameDir = Math.signum(off[0]) == Math.signum(current.dirX())
                                && Math.signum(off[1]) == Math.signum(current.dirZ());
                        if (!sameDir) {
                            cost += COST_TURN;
                        }
                    }
                    double tentative = current.g() + cost;
                    Double known = bestG.get(sucesor);
                    if (known != null && known <= tentative) {
                        continue;
                    }
                    bestG.put(sucesor, tentative);
                    // Search state is the post-transition traversable cell. For BREAK this is
                    // the solid action target after removal; standTo stores the physical attack cell.
                    piesDe.put(sucesor, piesHasta);
                    encolados++;
                    if (sucesor.equals(goal)) {
                        metaEncolada = true;
                    }
                    cameFrom.put(sucesor, pos);
                    transitionTo.put(sucesor, transicion);
                    actionTo.put(sucesor, arista.actionPos());
                    standTo.put(sucesor, arista.standPos());
                    open.add(new Node(sucesor, tentative, tentative + heuristic(sucesor, goal),
                            off[0], off[1]));
                    if (sucesor.equals(goal)) {
                        found = sucesor;
                    }
                }
            }
            if (found != null && found.equals(goal) && closed.contains(pos)) {
                break;
            }
        }

        // Resumen ACOTADO: una sola linea por plan. Nunca se registra nada por nodo.
        StringBuilder resumen = new StringBuilder();
        resumen.append("inicio=").append(start.toShortString())
                .append(" fin=").append(goal.toShortString())
                .append(" H=").append(horizontalRange).append(" V=").append(verticalRange)
                .append(" exp=").append(expansions).append("/").append(maxExpansions)
                .append(" presupuesto=").append(hitBudget)
                .append(" deadline=").append(hitDeadline)
                .append(" evaluados=").append(evaluados).append(" encolados=").append(encolados)
                .append(" metaEncolada=").append(metaEncolada).append(" alcanzada=").append(found != null)
                .append(" rechazadasPorCaida=").append(porCategoriaRechazadasPorCaida[0])
                .append(" rechazadasPorDesnivel=").append(aristasRechazadasPorDesnivel)
                .append(" rechazadasPorNodoNoPisable=").append(aristasRechazadasPorNodoNoPisable);
        for (NavObstruction.Kind k : NavObstruction.Kind.values()) {
            if (porCategoria[k.ordinal()] > 0) {
                resumen.append(' ').append(k.name()).append('=').append(porCategoria[k.ordinal()]);
            }
        }
        if (found == null) {
            return new Result(new NavRoute(List.of(), goal), expansions, hitBudget, hitDeadline, resumen.toString());
        }
        // Reconstrucción hacia atrás.
        List<NavRoute.Node> nodes = new ArrayList<>();
        BlockPos cursor = found;
        while (cursor != null && !cursor.equals(start)) {
            NavRoute.Transition t = transitionTo.getOrDefault(cursor, NavRoute.Transition.WALK);
            int feet = piesDe.getOrDefault(cursor, cursor.getY());
            BlockPos routePos = NavRouteNodePolicy.routePosition(cursor, t, feet, standTo.get(cursor));
            if (t == NavRoute.Transition.BREAK && (routePos == null || actionTo.get(cursor) == null)) {
                return new Result(new NavRoute(List.of(), goal), expansions, hitBudget, hitDeadline,
                        resumen + " contratoBREAKIncompleto=true");
            }
            nodes.add(new NavRoute.Node(routePos == null ? cursor : routePos, t, actionTo.get(cursor)));
            cursor = cameFrom.get(cursor);
        }
        java.util.Collections.reverse(nodes);
        resumen.append(" ruta=").append(nodes.size());
        return new Result(new NavRoute(nodes, goal), expansions, hitBudget, hitDeadline, resumen.toString());
    }

    /**
     * A2 Stage 4Q · ¿Se puede CONSTRUIR un escalon en esta celda? Espeja las precondiciones de la primitiva de
     * colocacion de la casa (`ponerEscalonConSoporteLateral`): celda vacia, dos huecos encima, apoyo con colision
     * debajo o en una cara horizontal, y fuera de la aldea. La proteccion NO se debilita.
     */
    private static boolean esConstruible(CollisionGetter level, Mob mob, BlockPos pos,
                                         NavObstruction.Policies policies) {
        if (policies.isProtected(pos) || !policies.canPlace(pos)) {
            return false;
        }
        if (!level.getBlockState(pos).isAir() || !level.getBlockState(pos.above()).isAir()
                || !level.getBlockState(pos.above(2)).isAir()) {
            return false;
        }
        return NavObstruction.hasSupportFace(level, pos);
    }

    /**
     * Labels a validated vertical edge: descending is {@code DROP}, +1 is {@code STEP_UP}, and level
     * movement is {@code WALK}. A positive delta above one is rejected before this normalization.
     */
    private static NavRoute.Transition etiquetaDeMovimiento(NavObstruction.Kind kind, int delta) {
        if (kind == NavObstruction.Kind.BREAKABLE) {
            return NavRoute.Transition.BREAK;
        }
        if (kind == NavObstruction.Kind.DROP) {
            return NavRoute.Transition.DROP;
        }
        if (delta < 0) {
            return NavRoute.Transition.DROP;
        }
        if (delta == 1) {
            return NavRoute.Transition.STEP_UP;
        }
        return NavVerticalTransitionPolicy.ordinaryTransition(delta);
    }

    /** A2 Stage 6D · FIX 2 · Coste de la accion EFECTIVA (coherente con la etiqueta ya corregida). */
    private static double costeDeTransicion(NavRoute.Transition t) {
        return switch (t) {
            case DROP -> COST_DROP;
            case STEP_UP -> COST_STEP;
            case JUMP_UP -> COST_JUMP;
            case BREAK -> COST_BREAK;
            case BRIDGE -> COST_BRIDGE;
            case BUILD -> COST_BUILD;
            default -> COST_WALK; // WALK, DOOR
        };
    }

    /** Coste de una transición, o negativo si es intransitable. */
    private static double costOf(NavObstruction.Kind kind) {
        return switch (kind) {
            case PASSABLE -> COST_WALK;
            case STEP_UP -> COST_STEP;
            case JUMP_UP -> COST_JUMP;
            case DROP -> COST_DROP;
            case BREAKABLE -> COST_BREAK;
            case PROTECTED, BLOCKED -> -1.0D;
        };
    }

    private static NavRoute.Transition transitionOf(NavObstruction.Kind kind) {
        return switch (kind) {
            case PASSABLE -> NavRoute.Transition.WALK;
            case STEP_UP -> NavRoute.Transition.STEP_UP;
            case JUMP_UP -> NavRoute.Transition.JUMP_UP;
            case DROP -> NavRoute.Transition.DROP;
            case BREAKABLE -> NavRoute.Transition.BREAK;
            case PROTECTED, BLOCKED -> NavRoute.Transition.WALK;
        };
    }
}
