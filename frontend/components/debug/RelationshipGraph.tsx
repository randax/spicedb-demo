"use client";

import { useCallback, useMemo } from "react";
import ReactFlow, {
  Background,
  Controls,
  MiniMap,
  type Node,
  type Edge,
  MarkerType,
} from "reactflow";
import "reactflow/dist/style.css";

interface RelationshipNode {
  id: string;
  type: string;
  label: string;
}

interface RelationshipEdge {
  source: string;
  target: string;
  relation: string;
}

interface RelationshipGraphProps {
  nodes: RelationshipNode[];
  edges: RelationshipEdge[];
  highlightUserId?: string;
}

const nodeColors: Record<string, string> = {
  user: "#3b82f6",
  team: "#8b5cf6",
  organization: "#f59e0b",
  repository: "#22c55e",
  branch: "#ef4444",
};

export default function RelationshipGraph({ nodes, edges, highlightUserId }: RelationshipGraphProps) {
  const flowNodes: Node[] = useMemo(() => {
    return nodes.map((node, index) => ({
      id: node.id,
      position: {
        x: (index % 4) * 200 + 50,
        y: Math.floor(index / 4) * 150 + 50,
      },
      data: {
        label: (
          <div className="text-center">
            <div className="text-xs font-bold uppercase text-white/70">{node.type}</div>
            <div className="text-sm font-medium text-white">{node.label}</div>
          </div>
        ),
      },
      style: {
        background: nodeColors[node.type] || "#737373",
        color: "white",
        border: node.id === highlightUserId ? "3px solid #fbbf24" : "none",
        borderRadius: "8px",
        padding: "8px 16px",
        minWidth: "120px",
      },
    }));
  }, [nodes, highlightUserId]);

  const flowEdges: Edge[] = useMemo(() => {
    return edges.map((edge, index) => ({
      id: `e${index}`,
      source: edge.source,
      target: edge.target,
      label: edge.relation,
      labelStyle: { fontSize: "10px", fontWeight: "bold" },
      markerEnd: { type: MarkerType.ArrowClosed },
      style: { strokeWidth: 2 },
      animated: false,
    }));
  }, [edges]);

  return (
    <div className="h-[500px] w-full border border-[var(--color-border)] rounded-lg overflow-hidden">
      <ReactFlow
        nodes={flowNodes}
        edges={flowEdges}
        fitView
        attributionPosition="bottom-left"
      >
        <Background />
        <Controls />
        <MiniMap />
      </ReactFlow>

      {/* Legend */}
      <div className="absolute bottom-4 left-4 bg-white/90 border border-[var(--color-border)] rounded-md px-3 py-2 z-10">
        <div className="text-xs font-semibold mb-1">Legend</div>
        <div className="flex flex-wrap gap-2">
          {Object.entries(nodeColors).map(([type, color]) => (
            <div key={type} className="flex items-center gap-1">
              <div className="h-3 w-3 rounded" style={{ background: color }} />
              <span className="text-xs capitalize">{type}</span>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}
