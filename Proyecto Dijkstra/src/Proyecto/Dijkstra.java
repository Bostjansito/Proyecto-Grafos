package Proyecto;

import java.util.*;

/**
 * Implementación de Dijkstra para encontrar el camino más corto
 * desde start hasta target en un grafo con pesos NO negativos.
 */
public class Dijkstra {

    /** Resultado del algoritmo */
    public static class Result {
        public final List<Integer> path; // nodos del camino
        public final long distance;      // distancia total del camino
        public final long victims;       // víctimas acumuladas en ese camino (1 vez por nodo)

        public Result(List<Integer> path, long distance, long victims) {
            this.path = path;
            this.distance = distance;
            this.victims = victims;
        }
    }

    /**
     * Ejecuta Dijkstra:
     * - Minimiza distancia total.
     * - Reconstruye el camino con parent[].
     */
    public static Result run(Graph g, int start, int target) {
        long[] dist = new long[g.n];         // dist[i] = menor distancia a i
        int[] parent = new int[g.n];         // parent[i] = nodo anterior en camino mínimo
        boolean[] visited = new boolean[g.n];

        Arrays.fill(dist, Long.MAX_VALUE);
        Arrays.fill(parent, -1);

        // Cola de prioridad por menor distancia (dist, nodo)
        PriorityQueue<long[]> pq = new PriorityQueue<>(Comparator.comparingLong(a -> a[0]));

        dist[start] = 0;
        pq.add(new long[]{0, start});

        while (!pq.isEmpty()) {
            long[] cur = pq.poll();
            long d = cur[0];
            int u = (int) cur[1];

            // Si ya fijamos u, saltamos
            if (visited[u]) {
                continue;
            }
            visited[u] = true;

            // Si llegamos al destino, podemos cortar
            if (u == target) {
                break;
            }

            // Relajación de vecinos
            for (Graph.Edge e : g.adj.get(u)) {
                int v = e.to;
                long nd = d + e.dist;

                if (nd < dist[v]) {
                    dist[v] = nd;
                    parent[v] = u;
                    pq.add(new long[]{nd, v});
                }
            }
        }

        List<Integer> path = reconstructPath(start, target, parent);
        if (path.isEmpty()) {
            return new Result(Collections.emptyList(), Long.MAX_VALUE, 0);
        }

        long victims = victimsOnPath(path, g.victims);
        return new Result(path, dist[target], victims);
    }

    /** Reconstruye el camino start->target con parent[] */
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

    /**
     * Suma víctimas del camino contando cada nodo solo una vez.
     * (por seguridad, si hubiera repetidos no los cuenta dos veces)
     */
    private static long victimsOnPath(List<Integer> path, long[] victims) {
        BitSet seen = new BitSet();
        long sum = 0;
        for (int node : path) {
            if (!seen.get(node)) {
                seen.set(node);
                sum += victims[node];
            }
        }
        return sum;
    }
}