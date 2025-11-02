package com.aitu.graph.topo;

import java.util.ArrayList;
import java.util.List;

public class TopologicalSortResult {
    private final List<Integer> order;
    private final boolean isDAG;

    public TopologicalSortResult(List<Integer> order, boolean isDAG) {
        if (order == null) {
            throw new IllegalArgumentException("Order list cannot be null");
        }
        this.order = order;
        this.isDAG = isDAG;
    }

    public List<Integer> getOrder() {
        return new ArrayList<>(order);
    }

    public boolean isDAG() {
        return isDAG;
    }
}

