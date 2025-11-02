package com.aitu;

import com.aitu.core.DirectedGraph;
import com.aitu.graph.scc.*;
import com.aitu.graph.topo.*;
import com.aitu.graph.dagsp.*;
import com.aitu.utils.InputReader;
import com.aitu.utils.InputReader.GraphData;
import com.aitu.utils.Metrics;
import com.aitu.core.Edge;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class Main {

    public static void main(String[] args) {
        try {
            List<String[]> csvData = new ArrayList<>();

            warmupJIT();

            // List of all 9 dataset files (tasks_01.json - tasks_09.json)
            String[] inputFiles = {
                "data/tasks_01.json",
                "data/tasks_02.json",
                "data/tasks_03.json",
                "data/tasks_04.json",
                "data/tasks_05.json",
                "data/tasks_06.json",
                "data/tasks_07.json",
                "data/tasks_08.json",
                "data/tasks_09.json"
            };

            // Process each dataset and create separate output files
            for (int i = 0; i < inputFiles.length; i++) {
                String inputFile = inputFiles[i];
                int taskNumber = i + 1;
                String outputFile = "data/output_task" + taskNumber + ".json";
                JsonArray taskResults = new JsonArray();
                
                try {
                    List<GraphData> graphs = InputReader.loadAllGraphs(inputFile);
                    for (GraphData gd : graphs) {
                        JsonObject graphResult = processGraph(gd, csvData);
                        taskResults.add(graphResult);
                    }
                    
                    // Write individual output file for this task
                    writeJson(outputFile, taskResults);
                    System.out.println("Generated " + outputFile + " with " + taskResults.size() + " graph(s)");
                } catch (Exception e) {
                    System.err.println("Error processing " + inputFile + ": " + e.getMessage());
                    e.printStackTrace();
                }
            }

            // Write combined CSV with all results
            String[][] csvArray = csvData.toArray(new String[0][]);
            Metrics.writeCsv("data/output.csv", csvArray, false);
            
            System.out.println("Generated output.csv with " + csvData.size() + " total rows");
            System.out.println("Processed all 9 task datasets successfully");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static JsonObject processGraph(GraphData graphData, List<String[]> csvData) {
        DirectedGraph graph = graphData.getGraph();
        int id = graphData.getId();
        int source = graphData.getSource();

        GraphResults results = new GraphResults();
        results.id = id;
        results.graph = graph;
        results.graphData = graphData;
        results.source = source;

        cleanMemory();
        TarjanSCC tarjan = new TarjanSCC();
        results.sccResult = tarjan.findSCC(graph);
        results.tarjanMetrics = tarjan.getMetrics();

        cleanMemory();
        CondensationGraph condensation = new CondensationGraph(graph, results.sccResult);
        results.dag = condensation.getCondensation();

        cleanMemory();
        KahnTopologicalSort topoSort = new KahnTopologicalSort();
        results.topoResult = topoSort.sort(results.dag);
        results.topoMetrics = topoSort.getMetrics();

        cleanMemory();
        DAGShortestPath shortestPath = new DAGShortestPath();
        int dagSource = results.sccResult.getComponentId()[source];
        results.spResult = shortestPath.computeShortestPaths(results.dag, dagSource);
        results.spMetrics = shortestPath.getMetrics();

        cleanMemory();
        DAGLongestPath longestPath = new DAGLongestPath();
        results.cpResult = longestPath.findCriticalPath(results.dag);
        results.lpMetrics = longestPath.getMetrics();

        collectCsvData(csvData, results);
        return buildJsonResult(results);
    }

    private static void cleanMemory() {
        System.gc();
        try {
            Thread.sleep(10);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void warmupJIT() {
        try {
            // Use first dataset for warmup if it exists, otherwise skip
            try {
                List<GraphData> warmupGraphs = InputReader.loadAllGraphs("data/tasks_01.json");

                for (int iteration = 0; iteration < 3; iteration++) {

                    for (GraphData gd : warmupGraphs) {
                        DirectedGraph graph = gd.getGraph();
                        int source = gd.getSource();

                        TarjanSCC tarjan = new TarjanSCC();
                        SCCResult sccResult = tarjan.findSCC(graph);

                        CondensationGraph condensation = new CondensationGraph(graph, sccResult);
                        DirectedGraph dag = condensation.getCondensation();

                        KahnTopologicalSort topoSort = new KahnTopologicalSort();
                        topoSort.sort(dag);

                        DAGShortestPath shortestPath = new DAGShortestPath();
                        int dagSource = sccResult.getComponentId()[source];
                        shortestPath.computeShortestPaths(dag, dagSource);

                        DAGLongestPath longestPath = new DAGLongestPath();
                        longestPath.findCriticalPath(dag);
                    }
                }
            } catch (IOException e) {
                // Dataset files not generated yet, skip warmup
                System.out.println("Warmup skipped: datasets not found. Run InputJsonGenerator first.");
            }
        } catch (Exception e) {
            System.err.println("Warmup failed: " + e.getMessage());
        }
    }

    private static void collectCsvData(List<String[]> csvData, GraphResults r) {
        int id = r.id;

        int vertices = r.graph.getN();
        int edges = r.graph.getAllEdges().size();

        String density = r.graphData.getDensity();
        String variant = r.graphData.getVariant();

        long spTotalOps = r.tarjanMetrics.getTotalOperations() +
                r.topoMetrics.getTotalOperations() +
                r.spMetrics.getTotalOperations();
        double spTotalTime = r.tarjanMetrics.getExecutionTimeMs() +
                r.topoMetrics.getExecutionTimeMs() +
                r.spMetrics.getExecutionTimeMs();

        long lpTotalOps = r.tarjanMetrics.getTotalOperations() +
                r.topoMetrics.getTotalOperations() +
                r.lpMetrics.getTotalOperations();
        double lpTotalTime = r.tarjanMetrics.getExecutionTimeMs() +
                r.topoMetrics.getExecutionTimeMs() +
                r.lpMetrics.getExecutionTimeMs();

        if (r.spResult != null) {
            int dagSource = r.sccResult.getComponentId()[r.source];
            List<Integer> spPath = buildPathFromSource(r.spResult, dagSource);
            double spLength = calculatePathLength(r.dag, spPath);

            csvData.add(new String[]{
                    String.valueOf(id),
                    String.valueOf(vertices),
                    String.valueOf(edges),
                    density,
                    variant,
                    "DAG-ShortestPath",
                    String.valueOf(spTotalOps),
                    String.format("%.2f", spLength),
                    String.format("%.3f", spTotalTime)
            });
        }

        csvData.add(new String[]{
                String.valueOf(id),
                String.valueOf(vertices),
                String.valueOf(edges),
                density,
                variant,
                "DAG-LongestPath",
                String.valueOf(lpTotalOps),
                String.format("%.2f", r.cpResult.getLength()),
                String.format("%.3f", lpTotalTime)

        });
    }

    private static JsonObject buildJsonResult(GraphResults r) {
        JsonObject graphJson = new JsonObject();
        graphJson.addProperty("graph_id", r.id);

        JsonObject inputStats = new JsonObject();
        inputStats.addProperty("vertices", r.graph.getN());
        inputStats.addProperty("edges", r.graph.getAllEdges().size());
        inputStats.addProperty("density", r.graphData.getDensity());
        inputStats.addProperty("variant", r.graphData.getVariant());
        inputStats.addProperty("source", r.source);
        graphJson.add("input_stats", inputStats);

        JsonObject tarjanJson = new JsonObject();
        tarjanJson.addProperty("num_sccs", r.sccResult.getNumComponents());
        JsonArray sccsArray = new JsonArray();
        for (List<Integer> scc : r.sccResult.getComponents()) {
            JsonArray sccArray = new JsonArray();
            for (Integer v : scc) sccArray.add(v);
            sccsArray.add(sccArray);
        }
        tarjanJson.add("sccs", sccsArray);
        tarjanJson.addProperty("operations_count", r.tarjanMetrics.getTotalOperations());
        tarjanJson.addProperty("execution_time_ms", r.tarjanMetrics.getExecutionTimeMs());
        graphJson.add("tarjan_scc", tarjanJson);

        JsonObject condensationJson = new JsonObject();
        condensationJson.addProperty("vertices", r.dag.getN());
        condensationJson.addProperty("edges", r.dag.getAllEdges().size());
        graphJson.add("condensation_graph", condensationJson);

        JsonObject topoJson = new JsonObject();
        JsonArray topoOrder = new JsonArray();
        for (Integer v : r.topoResult.getOrder()) topoOrder.add(v);
        topoJson.add("topological_order", topoOrder);
        topoJson.addProperty("operations_count", r.topoMetrics.getTotalOperations());
        topoJson.addProperty("execution_time_ms", r.topoMetrics.getExecutionTimeMs());
        graphJson.add("topological_sort", topoJson);

        if (r.spResult != null) {
            JsonObject spJson = new JsonObject();
            spJson.addProperty("source", r.source);

            int dagSource = r.sccResult.getComponentId()[r.source];
            List<Integer> spPath = buildPathFromSource(r.spResult, dagSource);
            JsonArray spPathArray = new JsonArray();
            for (Integer v : spPath) spPathArray.add(v);
            spJson.add("path", spPathArray);

            double pathLength = 0;
            JsonArray spEdges = new JsonArray();
            for (int i = 0; i < spPath.size() - 1; i++) {
                int u = spPath.get(i);
                int v = spPath.get(i + 1);
                for (Edge e : r.dag.getAdjacent(u)) {
                    if (e.getTo() == v) {
                        JsonObject edgeObj = new JsonObject();
                        edgeObj.addProperty("u", u);
                        edgeObj.addProperty("v", v);
                        edgeObj.addProperty("w", e.getWeight());
                        spEdges.add(edgeObj);
                        pathLength += e.getWeight();
                        break;
                    }
                }
            }
            spJson.add("edges", spEdges);
            spJson.addProperty("path_length", pathLength);
            spJson.addProperty("operations_count", r.spMetrics.getTotalOperations());
            spJson.addProperty("execution_time_ms", r.spMetrics.getExecutionTimeMs());

            long totalOps = r.tarjanMetrics.getTotalOperations() +
                    r.topoMetrics.getTotalOperations() +
                    r.spMetrics.getTotalOperations();
            double totalTime = r.tarjanMetrics.getExecutionTimeMs() +
                    r.topoMetrics.getExecutionTimeMs() +
                    r.spMetrics.getExecutionTimeMs();
            spJson.addProperty("total_operations_count", totalOps);
            spJson.addProperty("total_execution_time_ms", totalTime);

            graphJson.add("shortest_path", spJson);
        }

        JsonObject lpJson = new JsonObject();
        lpJson.addProperty("critical_path_length", r.cpResult.getLength());

        List<Integer> cpPath = r.cpResult.getCriticalPath();
        if (cpPath != null) {
            JsonArray cpArray = new JsonArray();
            for (Integer v : cpPath) cpArray.add(v);
            lpJson.add("critical_path", cpArray);

            JsonArray lpEdges = new JsonArray();
            for (int i = 0; i < cpPath.size() - 1; i++) {
                int u = cpPath.get(i);
                int v = cpPath.get(i + 1);
                for (Edge e : r.dag.getAdjacent(u)) {
                    if (e.getTo() == v) {
                        JsonObject edgeObj = new JsonObject();
                        edgeObj.addProperty("u", u);
                        edgeObj.addProperty("v", v);
                        edgeObj.addProperty("w", e.getWeight());
                        lpEdges.add(edgeObj);
                        break;
                    }
                }
            }
            lpJson.add("edges", lpEdges);
        }

        lpJson.addProperty("operations_count", r.lpMetrics.getTotalOperations());
        lpJson.addProperty("execution_time_ms", r.lpMetrics.getExecutionTimeMs());

        long totalOps = r.tarjanMetrics.getTotalOperations() +
                r.topoMetrics.getTotalOperations() +
                r.lpMetrics.getTotalOperations();
        double totalTime = r.tarjanMetrics.getExecutionTimeMs() +
                r.topoMetrics.getExecutionTimeMs() +
                r.lpMetrics.getExecutionTimeMs();
        lpJson.addProperty("total_operations_count", totalOps);
        lpJson.addProperty("total_execution_time_ms", totalTime);

        graphJson.add("longest_path", lpJson);

        return graphJson;
    }

    private static List<Integer> buildPathFromSource(PathResult pathResult, int source) {
        List<Integer> path = new ArrayList<>();
        double[] distances = pathResult.getDistances();
        int[] parent = pathResult.getParent();

        for (int i = 0; i < distances.length; i++) {
            if (distances[i] != Double.POSITIVE_INFINITY && distances[i] != 0) {
                List<Integer> toVertex = new ArrayList<>();
                for (int v = i; v != -1; v = parent[v]) {
                    toVertex.add(v);
                }
                java.util.Collections.reverse(toVertex);
                if (toVertex.size() > path.size()) {
                    path = toVertex;
                }
            }
        }

        if (path.isEmpty()) {
            path.add(source);
        }

        return path;
    }

    private static double calculatePathLength(DirectedGraph dag, List<Integer> path) {
        double length = 0;
        for (int i = 0; i < path.size() - 1; i++) {
            int u = path.get(i);
            int v = path.get(i + 1);
            for (Edge e : dag.getAdjacent(u)) {
                if (e.getTo() == v) {
                    length += e.getWeight();
                    break;
                }
            }
        }
        return length;
    }

    private static void writeJson(String filepath, JsonArray results) throws IOException {
        JsonObject root = new JsonObject();
        root.add("results", results);
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        try (FileWriter writer = new FileWriter(filepath)) {
            gson.toJson(root, writer);
        }
    }

    private static class GraphResults {
        int id;
        DirectedGraph graph;
        GraphData graphData;
        int source;
        SCCResult sccResult;
        DirectedGraph dag;
        TopologicalSortResult topoResult;
        PathResult spResult;
        CriticalPathResult cpResult;
        Metrics tarjanMetrics;
        Metrics topoMetrics;
        Metrics spMetrics;
        Metrics lpMetrics;
    }
}