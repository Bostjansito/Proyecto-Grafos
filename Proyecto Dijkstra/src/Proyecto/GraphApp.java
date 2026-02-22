package Proyecto;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;

/**
 * ============================================================
 *   GraphApp (UNA SOLA CLASE) - GUI COMPLETA
 *   - Permite ingresar grafo desde la interfaz (texto)
 *   - Permite ingresar Start y Target
 *   - Ejecuta Dijkstra y BellmanFord
 *   - Dibuja el grafo
 *   - Resalta caminos resultantes
 *
 * FORMATO DE ENTRADA EN EL TEXTAREA:
 *
 *   n m
 *   u v d c
 *   u v d c
 *   ... (m lineas)
 *
 * Donde:
 *  - n: número de nodos
 *  - m: número de aristas
 *  - u->v: arista dirigida
 *  - d: distancia (peso)
 *  - c: víctimas asociadas al nodo v (se suman 1 vez si v se visita)
 *
 * Esta clase DEPENDE de estas clases tuyas:
 *  - Graph
 *  - Dijkstra (con Dijkstra.Result y Dijkstra.run(Graph,int,int))
 *  - BellmanFord (con BellmanFord.Result y BellmanFord.run(Graph,int,int))
 * ============================================================
 */
public class GraphApp extends JFrame {

    // ======= Componentes de entrada =======
    private final JTextArea inputArea = new JTextArea(18, 42);
    private final JTextField startField = new JTextField("0", 5);
    private final JTextField targetField = new JTextField("0", 5);

    // ======= Componentes de salida =======
    private final JTextArea outputArea = new JTextArea(10, 42);

    // ======= Panel de dibujo =======
    private final GraphPanel graphPanel = new GraphPanel();

    // ======= Datos actuales =======
    private Graph currentGraph = null;
    private List<Integer> pathDijkstra = Collections.emptyList();
    private List<Integer> pathBellman = Collections.emptyList();
    private int currentStart = 0;
    private int currentTarget = 0;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new GraphApp().setVisible(true));
    }

    public GraphApp() {
        super("Trabajo Grafos - Dijkstra & Bellman-Ford (GUI completa)");

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        // =================== PANEL IZQUIERDO: Entrada/Salida ===================
        JPanel left = new JPanel();
        left.setLayout(new BorderLayout(10, 10));
        left.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Area de entrada
        inputArea.setFont(new Font("Consolas", Font.PLAIN, 13));
        inputArea.setText(exampleInput()); // arrancamos con un ejemplo para probar
        JScrollPane inputScroll = new JScrollPane(inputArea);
        inputScroll.setBorder(BorderFactory.createTitledBorder("Entrada del grafo (pegue/escriba aquí)"));

        // Controles start/target + botones
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        controls.setBorder(BorderFactory.createTitledBorder("Controles"));

        controls.add(new JLabel("Start:"));
        controls.add(startField);
        controls.add(new JLabel("Target:"));
        controls.add(targetField);

        JButton btnLoad = new JButton("Cargar grafo");
        JButton btnRun = new JButton("Ejecutar algoritmos");
        JButton btnClear = new JButton("Limpiar");
        JButton btnExample = new JButton("Poner ejemplo");

        controls.add(btnLoad);
        controls.add(btnRun);
        controls.add(btnExample);
        controls.add(btnClear);

        // Area de salida
        outputArea.setEditable(false);
        outputArea.setFont(new Font("Consolas", Font.PLAIN, 13));
        JScrollPane outputScroll = new JScrollPane(outputArea);
        outputScroll.setBorder(BorderFactory.createTitledBorder("Salida / Resultados"));

        left.add(inputScroll, BorderLayout.CENTER);
        left.add(controls, BorderLayout.NORTH);
        left.add(outputScroll, BorderLayout.SOUTH);

        // =================== PANEL DERECHO: Dibujo ===================
        JPanel right = new JPanel(new BorderLayout());
        right.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 10));
        right.add(graphPanel, BorderLayout.CENTER);

        JLabel legend = new JLabel("Leyenda: Dijkstra=Rojo | Bellman=Azul | Start=Verde | Target=Naranja | Arrastra nodos con mouse");
        legend.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        right.add(legend, BorderLayout.SOUTH);

        // =================== Split Pane ===================
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right);
        split.setResizeWeight(0.42);
        add(split, BorderLayout.CENTER);

        setSize(1200, 760);
        setLocationRelativeTo(null);

        // =================== Acciones ===================
        btnExample.addActionListener(e -> inputArea.setText(exampleInput()));
        btnClear.addActionListener(e -> {
            inputArea.setText("");
            outputArea.setText("");
            currentGraph = null;
            pathDijkstra = Collections.emptyList();
            pathBellman = Collections.emptyList();
            graphPanel.setModel(null, Collections.emptyList(), Collections.emptyList(), 0, 0);
        });

        btnLoad.addActionListener(e -> {
            try {
                loadGraphFromUI();
                outputArea.setText("✅ Grafo cargado correctamente.\n" +
                        "Nodos: " + currentGraph.n + "\n" +
                        "Ahora presiona 'Ejecutar algoritmos'.\n");
            } catch (Exception ex) {
                showError("Error al cargar grafo", ex.getMessage());
            }
        });

        btnRun.addActionListener(e -> {
            try {
                // Si no hay grafo cargado, intentamos cargarlo
                if (currentGraph == null) loadGraphFromUI();

                runAlgorithmsAndUpdateUI();
            } catch (Exception ex) {
                showError("Error al ejecutar", ex.getMessage());
            }
        });

        // Cargar el ejemplo al inicio automáticamente (para que se vea el dibujo)
        try {
            loadGraphFromUI();
            runAlgorithmsAndUpdateUI();
        } catch (Exception ignored) {
        }
    }

    // ============================================================
    // 1) Parsear el texto y construir el Graph
    // ============================================================
    private void loadGraphFromUI() {
        String text = inputArea.getText().trim();
        if (text.isEmpty()) throw new IllegalArgumentException("El área de entrada está vacía.");

        // Parseo por tokens (espacios o saltos)
        String[] tokens = text.split("\\s+");
        int idx = 0;

        if (tokens.length < 2) throw new IllegalArgumentException("Falta 'n m' al inicio.");

        int n = parseInt(tokens[idx++], "n");
        int m = parseInt(tokens[idx++], "m");

        if (n <= 0) throw new IllegalArgumentException("n debe ser > 0.");
        if (m < 0) throw new IllegalArgumentException("m no puede ser negativo.");

        // Revisar que haya suficientes tokens para m líneas (u v d c)
        int needed = 2 + (m * 4);
        if (tokens.length < needed) {
            throw new IllegalArgumentException("Faltan datos: se esperaban " + m + " líneas de 'u v d c'.");
        }

        Graph g = new Graph(n);

        // Leemos m aristas
        for (int i = 0; i < m; i++) {
            int u = parseInt(tokens[idx++], "u");
            int v = parseInt(tokens[idx++], "v");
            long d = parseLong(tokens[idx++], "d");
            long c = parseLong(tokens[idx++], "c");

            // Validaciones mínimas
            if (u < 0 || u >= n || v < 0 || v >= n) {
                throw new IllegalArgumentException("Nodo fuera de rango en arista " + i + ": (" + u + " -> " + v + ")");
            }
            if (d < 0) {
                throw new IllegalArgumentException("Dijkstra requiere distancias no negativas. Arista " + u + "->" + v + " tiene d=" + d);
            }
            if (c < 0) {
                throw new IllegalArgumentException("Víctimas no puede ser negativo. Nodo " + v + " tiene c=" + c);
            }

            g.addEdge(u, v, d);

            // Víctimas del nodo v: si aparece varias veces, tomamos el máximo
            g.victims[v] = Math.max(g.victims[v], c);
        }

        // start/target del UI
        int start = parseInt(startField.getText().trim(), "start");
        int target = parseInt(targetField.getText().trim(), "target");

        if (start < 0 || start >= n) throw new IllegalArgumentException("start fuera de rango: " + start);
        if (target < 0 || target >= n) throw new IllegalArgumentException("target fuera de rango: " + target);

        // Guardar en estado
        currentGraph = g;
        currentStart = start;
        currentTarget = target;

        // Reset caminos hasta que se ejecute
        pathDijkstra = Collections.emptyList();
        pathBellman = Collections.emptyList();

        // Actualizar panel con el grafo (sin caminos aún)
        graphPanel.setModel(currentGraph, pathDijkstra, pathBellman, currentStart, currentTarget);
    }

    // ============================================================
    // 2) Ejecutar algoritmos y actualizar output + dibujo
    // ============================================================
    private void runAlgorithmsAndUpdateUI() {
        if (currentGraph == null) throw new IllegalStateException("Primero carga el grafo.");

        // Ejecutar algoritmos usando tus clases
        Dijkstra.Result escape = Dijkstra.run(currentGraph, currentStart, currentTarget);
        BellmanFord.Result hunt = BellmanFord.run(currentGraph, currentStart, currentTarget);

        pathDijkstra = escape.path;
        pathBellman = hunt.path;

        // Mostrar resultados en outputArea
        StringBuilder sb = new StringBuilder();
        sb.append("=== RESULTADOS ===\n\n");

        sb.append("1) RUTA DE ESCAPE (DIJKSTRA) - CAMINO MÁS CORTO\n");
        if (escape.path.isEmpty()) {
            sb.append("No existe camino desde ").append(currentStart).append(" hasta ").append(currentTarget).append("\n\n");
        } else {
            sb.append("Camino: ").append(escape.path).append("\n");
            sb.append("Distancia total: ").append(escape.distance == Long.MAX_VALUE ? "INF" : escape.distance).append("\n");
            sb.append("Víctimas en ese camino: ").append(escape.victims).append("\n\n");
        }

        sb.append("2) RUTA DE CACERÍA (BELLMAN-FORD) - MÁS VÍCTIMAS\n");
        if (hunt.path.isEmpty()) {
            sb.append("No existe camino desde ").append(currentStart).append(" hasta ").append(currentTarget).append("\n\n");
        } else {
            sb.append("Camino: ").append(hunt.path).append("\n");
            sb.append("Distancia total (desempate): ").append(hunt.distance == Long.MAX_VALUE ? "INF" : hunt.distance).append("\n");
            sb.append("Víctimas recolectadas: ").append(hunt.victims).append("\n\n");
        }

        sb.append("=== FIN ===\n");
        outputArea.setText(sb.toString());

        // Actualizar el dibujo con caminos resaltados
        graphPanel.setModel(currentGraph, pathDijkstra, pathBellman, currentStart, currentTarget);
    }

    // ============================================================
    // Helpers de parseo con errores claros
    // ============================================================
    private int parseInt(String s, String name) {
        try {
            return Integer.parseInt(s);
        } catch (Exception e) {
            throw new IllegalArgumentException("No se pudo parsear " + name + " como int: '" + s + "'");
        }
    }

    private long parseLong(String s, String name) {
        try {
            return Long.parseLong(s);
        } catch (Exception e) {
            throw new IllegalArgumentException("No se pudo parsear " + name + " como long: '" + s + "'");
        }
    }

    private void showError(String title, String msg) {
        JOptionPane.showMessageDialog(this, msg, title, JOptionPane.ERROR_MESSAGE);
    }

    // Ejemplo listo para pegar/probar
    private String exampleInput() {
        return """
                7 8
                0 1 4 3
                0 2 2 0
                1 3 5 5
                2 3 8 5
                2 4 10 1
                3 5 2 4
                5 6 3 0
                4 5 2 4
                """;
    }

    // ============================================================
    // PANEL DE DIBUJO (interno) - aún sigue siendo UNA sola clase
    // ============================================================
    private static class GraphPanel extends JPanel {

        private Graph g;
        private List<Integer> pathD = Collections.emptyList();
        private List<Integer> pathB = Collections.emptyList();
        private int start = 0;
        private int target = 0;

        // Sets para detectar aristas en caminos
        private final Set<Long> edgesD = new HashSet<>();
        private final Set<Long> edgesB = new HashSet<>();

        // Posiciones nodos
        private Point2D.Double[] pos = new Point2D.Double[0];

        // Drag
        private int draggingNode = -1;
        private double dragDx, dragDy;

        GraphPanel() {
            setBackground(Color.WHITE);

            // Drag & drop para reacomodar nodos
            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    int node = findNodeAt(e.getX(), e.getY());
                    if (node != -1) {
                        draggingNode = node;
                        dragDx = pos[node].x - e.getX();
                        dragDy = pos[node].y - e.getY();
                    }
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    draggingNode = -1;
                }
            });

            addMouseMotionListener(new MouseMotionAdapter() {
                @Override
                public void mouseDragged(MouseEvent e) {
                    if (draggingNode != -1) {
                        pos[draggingNode].x = e.getX() + dragDx;
                        pos[draggingNode].y = e.getY() + dragDy;
                        repaint();
                    }
                }
            });
        }

        void setModel(Graph g, List<Integer> pathD, List<Integer> pathB, int start, int target) {
            this.g = g;
            this.pathD = (pathD == null) ? Collections.emptyList() : pathD;
            this.pathB = (pathB == null) ? Collections.emptyList() : pathB;
            this.start = start;
            this.target = target;

            rebuildEdgeSets();
            rebuildLayout();
            repaint();
        }

        private void rebuildEdgeSets() {
            edgesD.clear();
            edgesB.clear();
            addEdgesFromPath(pathD, edgesD);
            addEdgesFromPath(pathB, edgesB);
        }

        private void addEdgesFromPath(List<Integer> path, Set<Long> set) {
            for (int i = 0; i + 1 < path.size(); i++) {
                int u = path.get(i);
                int v = path.get(i + 1);
                long key = (((long) u) << 32) | (v & 0xffffffffL);
                set.add(key);
            }
        }

        private void rebuildLayout() {
            if (g == null) {
                pos = new Point2D.Double[0];
                return;
            }

            // Si ya hay posiciones y coincide tamaño, no las reventamos (para no perder el drag),
            // pero si el grafo cambió de tamaño, recalculamos.
            if (pos.length != g.n) {
                pos = new Point2D.Double[g.n];
                initCircularLayout();
            } else {
                // Si hay n igual pero posiciones nulas, iniciamos
                for (int i = 0; i < pos.length; i++) {
                    if (pos[i] == null) {
                        initCircularLayout();
                        break;
                    }
                }
            }
        }

        private void initCircularLayout() {
            double cx = 380;
            double cy = 320;
            double r = 240;

            for (int i = 0; i < g.n; i++) {
                double angle = (2.0 * Math.PI * i) / g.n;
                pos[i] = new Point2D.Double(cx + r * Math.cos(angle), cy + r * Math.sin(angle));
            }
        }

        private int findNodeAt(int mx, int my) {
            if (g == null) return -1;
            int radius = 22;
            for (int i = 0; i < g.n; i++) {
                double dx = pos[i].x - mx;
                double dy = pos[i].y - my;
                if (dx * dx + dy * dy <= radius * radius) return i;
            }
            return -1;
        }

        @Override
        protected void paintComponent(Graphics gr) {
            super.paintComponent(gr);
            Graphics2D g2 = (Graphics2D) gr.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            if (g == null) {
                g2.setColor(Color.DARK_GRAY);
                g2.setFont(new Font("SansSerif", Font.PLAIN, 16));
                g2.drawString("Cargue un grafo y ejecute los algoritmos.", 30, 40);
                g2.dispose();
                return;
            }

            drawEdges(g2);
            drawNodes(g2);

            g2.dispose();
        }

        private void drawEdges(Graphics2D g2) {
            Stroke normal = new BasicStroke(1.2f);
            Stroke highlight = new BasicStroke(3.0f);

            for (int u = 0; u < g.n; u++) {
                for (Graph.Edge e : g.adj.get(u)) {
                    int v = e.to;

                    long key = (((long) u) << 32) | (v & 0xffffffffL);
                    boolean inD = edgesD.contains(key);
                    boolean inB = edgesB.contains(key);

                    // Colores:
                    // - ambos: morado
                    // - dijkstra: rojo
                    // - bellman: azul
                    // - normal: gris
                    if (inD && inB) {
                        g2.setColor(new Color(140, 0, 140));
                        g2.setStroke(highlight);
                    } else if (inD) {
                        g2.setColor(new Color(200, 0, 0));
                        g2.setStroke(highlight);
                    } else if (inB) {
                        g2.setColor(new Color(0, 80, 200));
                        g2.setStroke(highlight);
                    } else {
                        g2.setColor(new Color(160, 160, 160));
                        g2.setStroke(normal);
                    }

                    drawArrowLine(g2, pos[u], pos[v]);
                    drawEdgeLabel(g2, u, v, e.dist);
                }
            }
        }

        private void drawNodes(Graphics2D g2) {
            int r = 22;

            for (int i = 0; i < g.n; i++) {
                if (i == start) g2.setColor(new Color(0, 160, 0));
                else if (i == target) g2.setColor(new Color(230, 130, 0));
                else g2.setColor(new Color(245, 245, 245));

                double x = pos[i].x - r;
                double y = pos[i].y - r;

                g2.fill(new Ellipse2D.Double(x, y, 2 * r, 2 * r));

                g2.setColor(Color.DARK_GRAY);
                g2.setStroke(new BasicStroke(1.6f));
                g2.draw(new Ellipse2D.Double(x, y, 2 * r, 2 * r));

                // ID
                g2.setFont(new Font("SansSerif", Font.BOLD, 14));
                String text = String.valueOf(i);
                FontMetrics fm = g2.getFontMetrics();
                int tx = (int) (pos[i].x - fm.stringWidth(text) / 2.0);
                int ty = (int) (pos[i].y + fm.getAscent() / 2.8);
                g2.drawString(text, tx, ty);

                // víctimas
                if (g.victims[i] > 0) {
                    g2.setFont(new Font("SansSerif", Font.PLAIN, 12));
                    String vic = "v=" + g.victims[i];
                    int vx = (int) (pos[i].x - g2.getFontMetrics().stringWidth(vic) / 2.0);
                    int vy = (int) (pos[i].y + r + 14);
                    g2.drawString(vic, vx, vy);
                }
            }
        }

        private void drawArrowLine(Graphics2D g2, Point2D.Double A, Point2D.Double B) {
            double ax = A.x, ay = A.y;
            double bx = B.x, by = B.y;

            double dx = bx - ax;
            double dy = by - ay;
            double len = Math.hypot(dx, dy);
            if (len < 0.001) return;

            double r = 22;
            double ux = dx / len;
            double uy = dy / len;

            double startX = ax + ux * r;
            double startY = ay + uy * r;
            double endX = bx - ux * r;
            double endY = by - uy * r;

            g2.draw(new Line2D.Double(startX, startY, endX, endY));

            double arrowSize = 10;
            double angle = Math.atan2(endY - startY, endX - startX);

            double x1 = endX - arrowSize * Math.cos(angle - Math.PI / 6);
            double y1 = endY - arrowSize * Math.sin(angle - Math.PI / 6);
            double x2 = endX - arrowSize * Math.cos(angle + Math.PI / 6);
            double y2 = endY - arrowSize * Math.sin(angle + Math.PI / 6);

            Path2D.Double arrow = new Path2D.Double();
            arrow.moveTo(endX, endY);
            arrow.lineTo(x1, y1);
            arrow.lineTo(x2, y2);
            arrow.closePath();
            g2.fill(arrow);
        }

        private void drawEdgeLabel(Graphics2D g2, int u, int v, long dist) {
            double mx = (pos[u].x + pos[v].x) / 2.0;
            double my = (pos[u].y + pos[v].y) / 2.0;

            String label = String.valueOf(dist);
            g2.setFont(new Font("SansSerif", Font.PLAIN, 12));

            FontMetrics fm = g2.getFontMetrics();
            int w = fm.stringWidth(label);
            int h = fm.getHeight();

            int px = (int) (mx - w / 2.0);
            int py = (int) (my - h / 2.0);

            Color old = g2.getColor();
            g2.setColor(new Color(255, 255, 255, 210));
            g2.fillRoundRect(px - 4, py - fm.getAscent(), w + 8, h, 8, 8);

            g2.setColor(Color.BLACK);
            g2.drawString(label, px, py);
            g2.setColor(old);
        }
    }
}