package com.aitu.utils;

import com.aitu.core.DirectedGraph;
import com.aitu.graph.scc.TarjanSCC;
import com.aitu.graph.scc.SCCResult;
import com.aitu.graph.topo.KahnTopologicalSort;
import com.aitu.graph.topo.TopologicalSortResult;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Parses JSON input files containing graph definitions.
 */
public class InputReader {

    /**
     * Loads all graphs from a JSON file with validation.
     * Supports two formats:
     * 1. Format with "graphs" array: {"graphs": [{"id": 1, "n": 10, ...}, ...]}
     * 2. Direct format: {"n": 10, "edges": [...], ...}
     */
    public static List<GraphData> loadAllGraphs(String filepath) throws IOException {
        Gson gson = new Gson();
        try (FileReader reader = new FileReader(filepath)) {
            JsonObject root = gson.fromJson(reader, JsonObject.class);
            if (root == null) throw new IOException("Invalid JSON format");

            List<GraphData> graphsList = new ArrayList<>();
            JsonArray graphsArray = null;

            // Check if file has "graphs" array (new format)
            if (root.has("graphs")) {
                graphsArray = root.getAsJsonArray("graphs");
            } else if (root.has("n")) {
                // Direct format - wrap single graph in array for processing
                graphsArray = new JsonArray();
                graphsArray.add(root);
            } else {
                throw new IOException("JSON must contain either 'graphs' array or direct graph definition with 'n' field");
            }

            // Parse each graph
            for (JsonElement element : graphsArray) {
                JsonObject graphJson = element.getAsJsonObject();

                int id = graphJson.has("id") ? graphJson.get("id").getAsInt() : 1;
                int n = graphJson.get("n").getAsInt();

                if (n <= 0) throw new IllegalArgumentException("Vertices must be > 0");

                int source = graphJson.has("source") ? graphJson.get("source").getAsInt() : 0;
                if (source < 0 || source >= n) {
                    throw new IllegalArgumentException("Source out of bounds");
                }

                DirectedGraph graph = new DirectedGraph(n);

                // Parse edges
                JsonArray edges = graphJson.getAsJsonArray("edges");
                int edgeCount = 0;
                if (edges != null) {
                    edgeCount = edges.size();
                    for (JsonElement edgeElem : edges) {
                        JsonObject edge = edgeElem.getAsJsonObject();
                        int u = edge.get("u").getAsInt();
                        int v = edge.get("v").getAsInt();
                        double w = edge.get("w").getAsDouble();

                        if (u < 0 || u >= n || v < 0 || v >= n) {
                            throw new IllegalArgumentException("Edge vertex out of bounds");
                        }

                        graph.addEdge(u, v, w);
                    }
                }

                // Determine density and variant if not provided
                String density = graphJson.has("density") ? graphJson.get("density").getAsString() : null;
                String variant = graphJson.has("variant") ? graphJson.get("variant").getAsString() : null;

                if (density == null || variant == null) {
                    String[] detected = detectGraphProperties(graph, n, edgeCount);
                    if (density == null) density = detected[0];
                    if (variant == null) variant = detected[1];
                }

                graphsList.add(new GraphData(id, graph, source, density, variant));
            }

            return graphsList;
        } catch (IOException e) {
            System.err.println("Error reading JSON: " + e.getMessage());
            throw e;
        }
    }

    /**
     * Automatically detects graph density and variant based on structure.
     * @param graph The graph to analyze
     * @param n Number of vertices
     * @param edgeCount Number of edges
     * @return Array with [density, variant]
     */
    private static String[] detectGraphProperties(DirectedGraph graph, int n, int edgeCount) {
        // Determine density: sparse if edges < n * 2.5, dense otherwise
        String density = (edgeCount < n * 2.5) ? "sparse" : "dense";

        // Determine variant by analyzing graph structure
        String variant = "mixed"; // default

        try {
            // Check if graph is DAG
            KahnTopologicalSort topoSort = new KahnTopologicalSort();
            TopologicalSortResult topoResult = topoSort.sort(graph);
            boolean isDAG = topoResult.isDAG();

            // Find SCCs
            TarjanSCC tarjan = new TarjanSCC();
            SCCResult sccResult = tarjan.findSCC(graph);
            int numSCCs = sccResult.getNumComponents();

            if (isDAG && numSCCs == n) {
                // Pure DAG: each vertex is its own SCC
                variant = "pure_dag";
            } else if (!isDAG && numSCCs == 1) {
                // Single cycle: one large SCC
                variant = "one_cycle";
            } else if (!isDAG && numSCCs == 2) {
                // Two cycles: two SCCs
                variant = "two_cycles";
            } else if (numSCCs >= 5) {
                // Many SCCs
                variant = "many_sccs";
            } else {
                // Mixed: several SCCs (3-4)
                variant = "mixed";
            }
        } catch (Exception e) {
            // If analysis fails, use default
            variant = "mixed";
        }

        return new String[]{density, variant};
    }

    /**
     * Inner class holding parsed graph metadata and structure.
     */
    public static class GraphData {
        private final int id;
        private final DirectedGraph graph;
        private final int source;
        private final String density;  // "sparse" or "dense"
        private final String variant;  // "pure_dag", "one_cycle", "two_cycles", "mixed", "many_sccs"

        public GraphData(int id, DirectedGraph graph, int source, String density, String variant) {
            this.id = id;
            this.graph = graph;
            this.source = source;
            this.density = density;
            this.variant = variant;
        }

        public int getId() {
            return id;
        }

        public DirectedGraph getGraph() {
            return graph;
        }

        public int getSource() {
            return source;
        }

        public String getDensity() {
            return density;
        }

        public String getVariant() {
            return variant;
        }
    }
}

