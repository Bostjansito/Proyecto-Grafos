package Proyecto;

import java.util.*;

/**
 * Clase principal:
 * - Lee el grafo desde consola (sin hardcode)
 * - Ejecuta Dijkstra y Bellman-Ford adaptado
 * - Imprime resultados en consola (para la sustentación)
 *
 * Luego la GUI tomará:
 * - El grafo (Graph)
 * - Los caminos (List<Integer>) para resaltarlos visualmente
 */
public class Main {

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        // 1) Leer n y m
        if (!sc.hasNextInt()) {
            System.out.println("Entrada inválida: falta n.");
            return;
        }
        int n = sc.nextInt();

        if (!sc.hasNextInt()) {
            System.out.println("Entrada inválida: falta m.");
            return;
        }
        int m = sc.nextInt();

        Graph g = new Graph(n);

        // 2) Leer m líneas: u v d c
        // Guardamos:
        // - arista u -> v con distancia d
        // - victims[v] = max(victims[v], c)
        for (int i = 0; i < m; i++) {
            int u = sc.nextInt();
            int v = sc.nextInt();
            long d = sc.nextLong();
            long c = sc.nextLong();

            g.addEdge(u, v, d);

            // Víctimas del nodo v (si aparece varias veces, tomamos el máximo)
            g.victims[v] = Math.max(g.victims[v], c);
        }

        // 3) Leer start y target opcionales
        int start = 0;
        int target = n - 1;

        if (sc.hasNextInt()) start = sc.nextInt();
        if (sc.hasNextInt()) target = sc.nextInt();

        // 4) Ejecutar algoritmos
        Dijkstra.Result escape = Dijkstra.run(g, start, target);
        BellmanFord.Result hunt = BellmanFord.run(g, start, target);

        // 5) Imprimir resultados
        System.out.println("=== RESULTADOS ===");

        System.out.println("\n1) RUTA DE ESCAPE (DIJKSTRA) - CAMINO MÁS CORTO");
        if (escape.path.isEmpty()) {
            System.out.println("No existe camino desde " + start + " hasta " + target);
        } else {
            System.out.println("Camino: " + escape.path);
            System.out.println("Distancia total: " + (escape.distance == Long.MAX_VALUE ? "INF" : escape.distance));
            System.out.println("Víctimas en ese camino: " + escape.victims);
        }

        System.out.println("\n2) RUTA DE CACERÍA (BELLMAN-FORD ADAPTADO) - MÁS VÍCTIMAS");
        if (hunt.path.isEmpty()) {
            System.out.println("No existe camino desde " + start + " hasta " + target);
        } else {
            System.out.println("Camino: " + hunt.path);
            System.out.println("Distancia total (desempate): " + (hunt.distance == Long.MAX_VALUE ? "INF" : hunt.distance));
            System.out.println("Víctimas recolectadas: " + hunt.victims);
        }

        System.out.println("\n=== TABLA RESUMEN ===");
        System.out.println("Algoritmo | Camino | Distancia | Víctimas");
        System.out.println("---------|--------|-----------|---------");
        System.out.println("Dijkstra | " + escape.path + " | " +
                (escape.distance == Long.MAX_VALUE ? "INF" : escape.distance) + " | " + escape.victims);
        System.out.println("Bellman-Ford | " + hunt.path + " | " +
                (hunt.distance == Long.MAX_VALUE ? "INF" : hunt.distance) + " | " + hunt.victims);


    }
}
