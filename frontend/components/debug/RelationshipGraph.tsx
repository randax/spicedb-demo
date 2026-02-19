"use client";

import { useCallback, useMemo } from "react";
import ReactFlow, {
  Background,
  Controls,
  type Node,
  type Edge,
  MarkerType,
  Position,
} from "reactflow";
import "reactflow/dist/style.css";

interface RelationshipNode {
  id: string;
  type: string;
  label: string;
  highlighted?: boolean;
}

interface RelationshipEdge {
  source: string;
  target: string;
  relation: string;
  highlighted?: boolean;
}

interface RelationshipGraphProps {
  nodes: RelationshipNode[];
  edges: RelationshipEdge[];
  highlightUserId?: string;
}

const nodeColors: Record<string, string> = {
  user: "#2563eb",
  team: "#7c3aed",
  organization: "#d97706",
  repository: "#059669",
  branch: "#dc2626",
  pull_request: "#0891b2",
};

export default function RelationshipGraph({ nodes, edges, highlightUserId }: RelationshipGraphProps) {
  const layout = useMemo(() => {
    const outgoing = new Map<string, string[]>();
    const incoming = new Map<string, string[]>();

    for (const node of nodes) {
      outgoing.set(node.id, []);
      incoming.set(node.id, []);
    }

    for (const edge of edges) {
      if (!outgoing.has(edge.source)) outgoing.set(edge.source, []);
      if (!incoming.has(edge.target)) incoming.set(edge.target, []);
      outgoing.get(edge.source)?.push(edge.target);
      incoming.get(edge.target)?.push(edge.source);
    }

    const sinkCandidates = nodes.filter((node) => (outgoing.get(node.id)?.length ?? 0) === 0);
    const highlightedSink = sinkCandidates.find((node) => node.highlighted);
    const rootNode = highlightedSink || sinkCandidates[0] || nodes[0];

    const distanceToRoot = new Map<string, number>();
    if (rootNode) {
      distanceToRoot.set(rootNode.id, 0);
      const queue: string[] = [rootNode.id];

      while (queue.length > 0) {
        const current = queue.shift();
        if (!current) continue;
        const baseDistance = distanceToRoot.get(current) ?? 0;
        const predecessors = incoming.get(current) ?? [];

        for (const predecessor of predecessors) {
          if (!distanceToRoot.has(predecessor)) {
            distanceToRoot.set(predecessor, baseDistance + 1);
            queue.push(predecessor);
          }
        }
      }
    }

    const maxKnownDistance = Math.max(
      0,
      ...Array.from(distanceToRoot.values())
    );
    const fallbackDistance = maxKnownDistance + 1;

    const levelBuckets = new Map<number, RelationshipNode[]>();
    for (const node of nodes) {
      const level = distanceToRoot.get(node.id) ?? fallbackDistance;
      if (!levelBuckets.has(level)) levelBuckets.set(level, []);
      levelBuckets.get(level)?.push(node);
    }

    for (const bucket of levelBuckets.values()) {
      bucket.sort((a, b) => {
        if (!!a.highlighted !== !!b.highlighted) {
          return a.highlighted ? -1 : 1;
        }
        if (a.type !== b.type) {
          return a.type.localeCompare(b.type);
        }
        return a.label.localeCompare(b.label);
      });
    }

    return {
      distanceToRoot,
      maxDistance: Math.max(maxKnownDistance, fallbackDistance),
      levelBuckets,
    };
  }, [nodes, edges]);

  const flowNodes: Node[] = useMemo(() => {
    const H_SPACING = 280;
    const V_SPACING = 95;
    const BASE_X = 80;
    const BASE_Y = 250;

    return nodes.map((node) => {
      const color = nodeColors[node.type] || "#6b7280";
      const distance = layout.distanceToRoot.get(node.id) ?? (layout.maxDistance + 1);
      const bucket = layout.levelBuckets.get(distance) ?? [node];
      const indexInBucket = Math.max(
        0,
        bucket.findIndex((entry) => entry.id === node.id)
      );
      const yOffset = (indexInBucket - (bucket.length - 1) / 2) * V_SPACING;

      return {
        id: node.id,
        position: {
          x: (layout.maxDistance - distance) * H_SPACING + BASE_X,
          y: BASE_Y + yOffset,
        },
        sourcePosition: Position.Right,
        targetPosition: Position.Left,
        data: {
          label: (
            <div className="text-left max-w-[280px]">
              <div className="mb-1 flex items-center gap-1.5 text-[10px] uppercase tracking-wide font-semibold">
                <span className="inline-block h-2 w-2 rounded-full" style={{ backgroundColor: color }} />
                <span style={{ color }}>{node.type}</span>
              </div>
              <div className="text-xs font-semibold leading-snug text-[var(--color-text)] break-words">
                {node.label}
              </div>
            </div>
          ),
        },
        style: {
          background: "var(--color-bg)",
          color: "var(--color-text)",
          border: node.highlighted || node.id === highlightUserId
            ? "2px solid #2563eb"
            : "1px solid var(--color-border)",
          borderRadius: "10px",
          padding: "8px 12px",
          minWidth: "180px",
          boxShadow: node.highlighted
            ? "0 0 0 3px rgba(37,99,235,0.15)"
            : "0 1px 2px rgba(0,0,0,0.05)",
        },
      };
    });
  }, [nodes, layout, highlightUserId]);

  const flowEdges: Edge[] = useMemo(() => {
    const showAllLabels = edges.length <= 14;

    return edges.map((edge, index) => ({
      id: `e${index}`,
      source: edge.source,
      target: edge.target,
      type: "smoothstep",
      label: edge.highlighted || showAllLabels ? edge.relation : undefined,
      labelStyle: {
        fontSize: "10px",
        fontWeight: 600,
        fill: edge.highlighted ? "#1d4ed8" : "#6b7280",
      },
      labelBgStyle: {
        fill: "var(--color-bg)",
        fillOpacity: 0.85,
      },
      labelBgPadding: [5, 3],
      labelBgBorderRadius: 4,
      markerEnd: {
        type: MarkerType.ArrowClosed,
        width: 16,
        height: 16,
        color: edge.highlighted ? "#1d4ed8" : "#94a3b8",
      },
      style: {
        strokeWidth: edge.highlighted ? 3 : 2,
        stroke: edge.highlighted ? "#1d4ed8" : "#94a3b8",
        opacity: edge.highlighted ? 1 : 0.7,
      },
      animated: !!edge.highlighted,
    }));
  }, [edges]);

  return (
    <div className="playground-graph relative h-[500px] w-full border border-[var(--color-border)] rounded-lg overflow-hidden bg-[var(--color-bg-inset)]">
      <ReactFlow
        nodes={flowNodes}
        edges={flowEdges}
        className="bg-[var(--color-bg-inset)]"
        style={{ background: "var(--color-bg-inset)", color: "var(--color-text)" }}
        fitView
        fitViewOptions={{ padding: 0.2 }}
        attributionPosition="bottom-left"
      >
        <Background color="var(--color-border)" gap={20} size={1} />
        <Controls />
      </ReactFlow>

    </div>
  );
}
