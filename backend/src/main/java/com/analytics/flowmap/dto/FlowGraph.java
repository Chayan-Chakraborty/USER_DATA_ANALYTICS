package com.analytics.flowmap.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class FlowGraph {
    /** Hierarchical tree (root-level nodes; each has children). */
    private List<FlowNode> tree;
    /** Flat list for React Flow. */
    private List<FlowGraphNode> nodes;
    /** Edges (source → target). */
    private List<FlowGraphEdge> edges;

    @Data
    @AllArgsConstructor
    public static class FlowGraphNode {
        private String id;
        private String label;
        private String module;
        private int depth;
    }

    @Data
    @AllArgsConstructor
    public static class FlowGraphEdge {
        private String id;
        private String source;
        private String target;
    }
}
