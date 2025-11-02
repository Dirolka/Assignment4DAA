# Graph Algorithms Analysis Project

## Executive Summary

This project implements and analyzes fundamental graph algorithms for processing directed graphs, including strongly connected components (SCC) detection, topological sorting, and path-finding algorithms. The system processes graphs of various sizes and structures, providing comprehensive performance metrics and detailed analysis results.

## 1. Project Overview

The project is a Java-based graph algorithm analysis system that processes weighted directed graphs through a pipeline of algorithms:

1. **Strongly Connected Components (SCC)** - Using Tarjan's algorithm
2. **Graph Condensation** - Converting graphs with cycles into DAGs
3. **Topological Sorting** - Using Kahn's algorithm
4. **Shortest Path in DAG** - Linear-time shortest path computation
5. **Longest Path (Critical Path)** - Finding the longest path in DAGs


## 2. Algorithms Implemented

### 2.1 Tarjan's Strongly Connected Components

**Algorithm:** Tarjan's DFS-based SCC detection  
**Time Complexity:** O(V + E)  
**Space Complexity:** O(V)

The algorithm uses depth-first search with low-link values to identify strongly connected components. Each SCC is a maximal set of vertices where every vertex can reach every other vertex.

**Key Features:**
- Detects all SCCs in a single DFS pass
- Tracks discovery time and low-link values
- Uses stack to maintain current SCC candidates
- Comprehensive metrics tracking (DFS visits, edge explorations, stack operations)

### 2.2 Graph Condensation

**Algorithm:** Builds DAG from original graph by collapsing SCCs  
**Time Complexity:** O(E)  
**Space Complexity:** O(V' + E') where V' = number of SCCs

The condensation graph transforms any directed graph into a DAG by:
- Each SCC becomes a single vertex
- Edges only connect different SCCs (self-loops removed)
- Duplicate edges between SCC pairs are removed

This step is crucial for enabling DAG-specific algorithms on graphs with cycles.

### 2.3 Kahn's Topological Sort

**Algorithm:** Kahn's in-degree-based topological sorting  
**Time Complexity:** O(V + E)  
**Space Complexity:** O(V)

Performs topological sorting and cycle detection simultaneously:
- Processes vertices with zero in-degree
- Updates in-degrees as vertices are processed
- If all vertices are sorted, graph is a DAG
- If some vertices remain, graph contains cycles

### 2.4 DAG Shortest Path

**Algorithm:** Topological sort + edge relaxation  
**Time Complexity:** O(V + E)  
**Space Complexity:** O(V)

Computes shortest paths from a source vertex in a DAG:
- Verifies graph is DAG using topological sort
- Relaxes edges in topological order (single pass)
- More efficient than general shortest path algorithms (Dijkstra/Bellman-Ford)

### 2.5 DAG Longest Path (Critical Path)

**Algorithm:** Topological sort + maximization  
**Time Complexity:** O(V × (V + E)) for critical path  
**Space Complexity:** O(V)

Finds the longest path in a DAG:
- Uses same approach as shortest path but maximizes
- Initializes distances to negative infinity
- For critical path: tries all vertices as sources
- Critical path = longest path among all source-sink pairs

## 3. Dataset Generation

The system generates **9 test datasets** covering different graph structures and sizes:

### Dataset Categories

| Category | Nodes | Description | Variants |
|----------|-------|-------------|----------|
| **Small** | 6-10 | Simple cases, 1-2 cycles or pure DAG | 3 |
| **Medium** | 10-20 | Mixed structures, several SCCs | 3 |
| **Large** | 20-50 | Performance and timing tests | 3 |

### Dataset Specifications

1. **tasks_01.json** - Small DAG (sparse): 6 nodes, pure DAG
2. **tasks_02.json** - Small cyclic (dense): 8 nodes, one cycle
3. **tasks_03.json** - Small two cycles (sparse): 10 nodes, two cycles
4. **tasks_04.json** - Medium mixed SCCs (sparse): 12 nodes, several SCCs
5. **tasks_05.json** - Medium DAG (dense): 15 nodes, pure DAG
6. **tasks_06.json** - Medium multiple SCCs (dense): 18 nodes, many SCCs
7. **tasks_07.json** - Large mixed SCCs (sparse): 25 nodes, several SCCs
8. **tasks_08.json** - Large many SCCs (dense): 35 nodes, many SCCs
9. **tasks_09.json** - Large cyclic (sparse): 45 nodes, multiple cycles

### Graph Variants

- **pure_dag**: Acyclic graph, each vertex is its own SCC
- **one_cycle**: Contains cycles, forms one large SCC
- **two_cycles**: Contains two separate cycles/SCCs
- **mixed**: Multiple SCCs (3-4 components)
- **many_sccs**: Five or more SCCs

### Density Levels

- **Sparse**: Edges < vertices × 2.5
- **Dense**: Edges ≥ vertices × 2.5

## 4. Features

### 4.1 Automatic Graph Property Detection

The `InputReader` automatically detects graph properties when not specified in input files:

- **Density**: Calculated based on edge-to-vertex ratio
- **Variant**: Determined through SCC analysis and DAG detection

This allows processing graphs with minimal metadata while maintaining accurate classification.

### 4.2 Performance Metrics

The system tracks comprehensive metrics for each algorithm:

**SCC Metrics (Tarjan):**
- DFS visits
- Edge explorations
- Stack operations
- Low-link updates

**Topological Sort Metrics (Kahn):**
- Queue operations
- In-degree updates

**Path Finding Metrics:**
- Edge relaxations
- Distance updates
- Comparisons

**General Metrics:**
- Total operations count
- Execution time (milliseconds)

### 4.3 Output Format

The system generates multiple output files:

- **Individual JSON outputs**: `output_task1.json` through `output_task9.json`
  - Detailed results for each dataset
  - Input statistics (vertices, edges, density, variant)
  - SCC analysis results
  - Condensation graph structure
  - Topological sort order
  - Shortest path results
  - Critical path analysis
  - Performance metrics for each algorithm

- **Combined CSV**: `output.csv`
  - Aggregated results from all datasets
  - Summary statistics
  - Performance comparisons

## 5. Usage

### 5.1 Generating Test Datasets

```bash
java com.aitu.utils.InputJsonGenerator
```

Generates 9 dataset files (`tasks_01.json` through `tasks_09.json`) in the `data/` directory.

### 5.2 Running the Analysis

```bash
java com.aitu.Main
```

Processes all 9 datasets and generates:
- Individual output JSON files for each task
- Combined CSV file with all results

### 5.3 Input File Format

The system supports two JSON formats:

**Format 1 - Direct Graph Definition:**
```json
{
  "directed": true,
  "n": 8,
  "source": 4,
  "edges": [
    {"u": 0, "v": 1, "w": 3.0},
    {"u": 1, "v": 2, "w": 2.0}
  ],
  "weight_model": "edge"
}
```

**Format 2 - Array of Graphs:**
```json
{
  "graphs": [
    {
      "id": 1,
      "n": 8,
      "source": 4,
      "density": "sparse",
      "variant": "one_cycle",
      "edges": [...]
    }
  ]
}
```

## 6. Technical Implementation Details

### 6.1 Graph Representation

- **Data Structure**: Adjacency list
- **Edge Storage**: Separate list for efficient iteration
- **Weight Type**: Double precision floating point
- **Vertex Indexing**: Zero-based (0 to n-1)

### 6.2 Memory Management

The pipeline includes memory cleanup between algorithm executions:
- Explicit garbage collection calls
- Short delays to allow GC to complete
- Ensures accurate performance measurements

### 6.3 JIT Warmup

The system performs JIT warmup before actual measurements:
- Runs 3 iterations of all algorithms on a sample graph
- Ensures consistent performance metrics
- Reduces variance in timing measurements

## 7. Results and Analysis

Each dataset produces:

1. **SCC Analysis:**
   - Number of strongly connected components
   - Component membership for each vertex
   - Execution time and operation counts

2. **Condensation Graph:**
   - Number of vertices (equal to number of SCCs)
   - Number of edges between SCCs
   - Guaranteed to be a DAG

3. **Topological Sort:**
   - Valid ordering if graph is DAG
   - Cycle detection results
   - Operation metrics

4. **Path Analysis:**
   - Shortest paths from source vertex
   - Critical path (longest path in graph)
   - Path lengths and vertex sequences
   - Comprehensive performance data

