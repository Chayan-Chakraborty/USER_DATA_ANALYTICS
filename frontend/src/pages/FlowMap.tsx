import { useQuery } from "@tanstack/react-query";
import { useMemo } from "react";
import ReactFlow, { Background, Controls, MiniMap, type Edge, type Node } from "reactflow";
import { useNavigate } from "react-router-dom";
import { flowApi } from "../api";

/**
 * Lays nodes out by depth (column) + index within depth (row) — simple but effective.
 * For very large graphs, swap in dagre or elkjs.
 */
export default function FlowMap() {
    const navigate = useNavigate();
    const { data, isLoading, error } = useQuery({ queryKey: ["flow"], queryFn: flowApi.graph });

    const { nodes, edges } = useMemo<{ nodes: Node[]; edges: Edge[] }>(() => {
        if (!data) return { nodes: [], edges: [] };
        const byDepth: Record<number, number> = {};
        const nodes: Node[] = data.nodes.map((n) => {
            const i = byDepth[n.depth] ?? 0;
            byDepth[n.depth] = i + 1;
            return {
                id: n.id,
                position: { x: n.depth * 260, y: i * 80 },
                data: { label: <NodeLabel label={n.label} module={n.module} /> },
                style: {
                    padding: 8, borderRadius: 8, border: "1px solid #cbd5e1", background: "white",
                    fontSize: 12, minWidth: 180,
                },
            };
        });
        const edges: Edge[] = data.edges.map((e) => ({
            id: e.id, source: e.source, target: e.target, animated: false, style: { stroke: "#94a3b8" },
        }));
        return { nodes, edges };
    }, [data]);

    if (isLoading) return <p>Loading…</p>;
    if (error) return <p className="text-red-600">Failed to load flow map.</p>;

    return (
        <div className="bg-white rounded-lg shadow" style={{ height: "calc(100vh - 230px)" }}>
            <ReactFlow
                nodes={nodes}
                edges={edges}
                fitView
                onNodeClick={(_, n) => {
                    // Drill-down: navigate to funnel pre-filled with this event.
                    navigate(`/funnel?seed=${encodeURIComponent(String(n.id))}`);
                }}
            >
                <Background />
                <Controls />
                <MiniMap pannable zoomable />
            </ReactFlow>
        </div>
    );
}

function NodeLabel({ label, module }: { label: string; module: string }) {
    return (
        <div>
            <div className="text-[10px] text-slate-400 uppercase">{module}</div>
            <div className="font-medium">{label}</div>
        </div>
    );
}
