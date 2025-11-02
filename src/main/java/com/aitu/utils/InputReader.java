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

public class InputReader {

    public static List<GraphData> loadAllGraphs(String filepath) throws IOException {
        Gson gson = new Gson();
        try (FileReader reader = new FileReader(filepath)) {
            JsonObject root = gson.fromJson(reader, JsonObject.class);
            if (root == null) throw new IOException("Invalid JSON format");

            List<GraphData> graphsList = new ArrayList<>();
            JsonArray graphsArray = null;

            if (root.has("graphs")) {
                graphsArray = root.getAsJsonArray("graphs");
            } else if (root.has("n")) {
                graphsArray = new JsonArray();
                graphsArray.add(root);
            } else {
                throw new IOException("JSON must contain either 'graphs' array or direct graph definition with 'n' field");
            }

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

    private static String[] detectGraphProperties(DirectedGraph graph, int n, int edgeCount) {
        String density = (edgeCount < n * 2.5) ? "sparse" : "dense";

        String variant = "mixed";

        try {
            KahnTopologicalSort topoSort = new KahnTopologicalSort();
            TopologicalSortResult topoResult = topoSort.sort(graph);
            boolean isDAG = topoResult.isDAG();

            TarjanSCC tarjan = new TarjanSCC();
            SCCResult sccResult = tarjan.findSCC(graph);
            int numSCCs = sccResult.getNumComponents();

            if (isDAG && numSCCs == n) {
                variant = "pure_dag";
            } else if (!isDAG && numSCCs == 1) {
                variant = "one_cycle";
            } else if (!isDAG && numSCCs == 2) {
                variant = "two_cycles";
            } else if (numSCCs >= 5) {
                variant = "many_sccs";
            } else {
                variant = "mixed";
            }
        } catch (Exception e) {
            variant = "mixed";
        }

        return new String[]{density, variant};
    }

    public static class GraphData {
        private final int id;
        private final DirectedGraph graph;
        private final int source;
        private final String density;
        private final String variant;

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

