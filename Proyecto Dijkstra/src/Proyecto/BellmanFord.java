package Proyecto;

import java.util.*;

/**
 * Bellman-Ford adaptado para maximizar víctimas recolectadas.
 *
 * Regla clave:
 * - Las víctimas de un nodo solo se suman la PRIMERA vez que se visita.
 *
 * Implementación:
 * - Guardamos un estado por nodo con:
 *   victims acumuladas, distancia acumulada (desempate), parent y un BitSet de visitados.
 * - Relajamos aristas hasta n-1 veces.
 * - No extendemos a un nodo ya visitado en esa ruta (evita ciclos y doble conteo).
 */
public class BellmanFord {

    /** Estado "mejor" para llegar a un nodo */
    private static class State {
        long victims;      // víctimas acumuladas
        long distance;     // distancia acumulada (solo para desempates)
        int parent;        // para reconstrucción de camino
        BitSet visited;    // nodos ya visitados en esta ruta

        State(long victims, long distance, int parent, BitSet visited) {
            this.victims = victims;
            this.distance = distance;
            this.parent = parent;
            this.visited = visited;
        }

        State copy() {
            return new State(victims, distance, parent, (BitSet) visited.clone());
        }
    }

    /** Resultado del algoritmo */
    public static class Result {
        public final List<Integer> path;
        public final long distance;
        public final long victims;

        public Result(List<Integer> path, long distance, long victims) {
            this.path = path;
            this.distance = distance;
            this.victims = victims;
        }
    }

    public static Result run(Graph g, int start, int target) {

        // best[v] = mejor estado conocido para llegar a v
        State[] best = new State[g.n];

        // Estado inicial: estamos en start (lo marcamos como visitado)
        BitSet init = new BitSet();
        init.set(start);
        best[start] = new State(g.victims[start], 0, -1, init);

        // Construimos lista plana de aristas: (u, v, w)
        List<int[]> edges = new ArrayList<>();
        List<Long> weights = new ArrayList<>();
        for (int u = 0; u < g.n; u++) {
            for (Graph.Edge e : g.adj.get(u)) {
                edges.add(new int[]{u, e.to});
                weights.add(e.dist);
            }
        }

        // Relajación n-1 veces
        for (int i = 0; i < g.n - 1; i++) {
            boolean changed = false;

            // next = copia de best para no mezclar mejoras en la misma iteración
            State[] next = new State[g.n];
            for (int v = 0; v < g.n; v++) {
                if (best[v] != null) {
                    next[v] = best[v].copy();
                }
            }

            // Recorremos todas las aristas
            for (int k = 0; k < edges.size(); k++) {
                int u = edges.get(k)[0];
                int v = edges.get(k)[1];
                long w = weights.get(k);

                // Si no sabemos llegar a u, no podemos relajar desde u
                if (best[u] == null) {
                    continue;
                }

                State su = best[u];

                // Si v ya fue visitado en esta ruta, no extendemos (evita doble conteo y ciclos)
                if (su.visited.get(v)) {
                    continue;
                }

                long newVictims = su.victims + g.victims[v];
                long newDist = su.distance + w;

                // Mejora si:
                // 1) más víctimas
                // 2) empate en víctimas -> menor distancia
                boolean improve = false;
                if (next[v] == null) {
                    improve = true;
                } else if (newVictims > next[v].victims) {
                    improve = true;
                } else if (newVictims == next[v].victims && newDist < next[v].distance) {
                    improve = true;
                }

                if (improve) {
                    State nv = su.copy();
                    nv.victims = newVictims;
                    nv.distance = newDist;
                    nv.parent = u;
                    nv.visited.set(v);
                    next[v] = nv;
                    changed = true;
                }
            }

            best = next;
            if (!changed){
                break; // si ya no mejora, paramos
            }
        }

        // Si nunca llegamos a target
        if (best[target] == null) {
            return new Result(Collections.emptyList(), Long.MAX_VALUE, 0);
        }

        // Construimos parent[] para reconstruir camino
        int[] parent = new int[g.n];
        Arrays.fill(parent, -1);
        for (int v = 0; v < g.n; v++) {
            if (best[v] != null) {
                parent[v] = best[v].parent;
            }
        }

        List<Integer> path = reconstructPath(start, target, parent);
        return new Result(path, best[target].distance, best[target].victims);
    }

    /** Reconstruye el camino start->target usando parent[] */
    private static List<Integer> reconstructPath(int start, int target, int[] parent) {
        List<Integer> path = new ArrayList<>();
        int cur = target;

        while (cur != -1) {
            path.add(cur);
            if (cur == start) break;
            cur = parent[cur];
        }

        Collections.reverse(path);
        if (path.isEmpty() || path.get(0) != start) {
            return Collections.emptyList();
        }
        return path;
    }
}