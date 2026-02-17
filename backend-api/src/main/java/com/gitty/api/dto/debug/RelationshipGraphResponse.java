package com.gitty.api.dto.debug;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RelationshipGraphResponse {

    private List<GraphNode> nodes;
    private List<GraphEdge> edges;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class GraphNode {
        private String id;
        private String type;
        private String label;
        private boolean highlighted;
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class GraphEdge {
        private String source;
        private String target;
        private String relation;
        private boolean highlighted;
    }
}
