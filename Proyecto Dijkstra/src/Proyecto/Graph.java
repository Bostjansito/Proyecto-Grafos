package Proyecto;

import java.util.ArrayList;
import java.util.List;

/**
 * Clase que modela el grafo dirigido del mapa:
 * - Cada nodo representa una aldea/pueblo.
 * - Cada arista representa un camino u -> v con distancia d.
 * - Cada nodo tiene "victims[node]" (víctimas asociadas al nodo).
 */
public class Graph {

    /** Arista dirigida: u -> to con distancia dist */
    public static class Edge {
        public final int to;
        public final long dist;

        public Edge(int to, long dist) {
            this.to = to;
            this.dist = dist;
        }
    }

    public final int n;                  // número de nodos
    public final List<List<Edge>> adj;   // lista de adyacencia
    public final long[] victims;         // víctimas por nodo (peso de nodo)

    public Graph(int n) {
        this.n = n;
        this.adj = new ArrayList<>();
        for (int i = 0; i < n; i++) adj.add(new ArrayList<>());
        this.victims = new long[n];
    }

    /** Agrega una arista dirigida u -> v con distancia d */
    public void addEdge(int u, int v, long d) {
        adj.get(u).add(new Edge(v, d));
    }
}