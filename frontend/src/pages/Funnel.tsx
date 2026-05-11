import { useState } from "react";
import { useMutation, useQuery } from "@tanstack/react-query";
import { exportApi, funnelApi } from "../api";
import { useFilterStore } from "../store";
import type { FunnelRequest, FunnelResult } from "../types";
import {
    Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis, Cell,
} from "recharts";

export default function Funnel() {
    const filter = useFilterStore((s) => s.filter);
    const [steps, setSteps] = useState<string[]>(["app_launched", "viewed_product", "added_to_cart", "purchase"]);
    const [windowHours, setWindowHours] = useState<number | "">(24);
    const [name, setName] = useState("");
    const [insights, setInsights] = useState<string[]>([]);

    const { data: saved, refetch: refetchSaved } = useQuery({ queryKey: ["funnels"], queryFn: funnelApi.list });

    const computeM = useMutation({ mutationFn: (req: FunnelRequest) => funnelApi.compute(req) });
    const insightsM = useMutation({
        mutationFn: (req: FunnelRequest) => funnelApi.insights(req),
        onSuccess: (r) => setInsights(r.insights),
    });

    const buildReq = (): FunnelRequest => ({
        steps: steps.filter(Boolean),
        windowHours: windowHours === "" ? null : Number(windowHours),
        filter,
    });

    function run() {
        const req = buildReq();
        computeM.mutate(req);
        insightsM.mutate(req);
    }

    async function save() {
        if (!name.trim()) return;
        await funnelApi.save(name, "default", buildReq());
        setName(""); refetchSaved();
    }

    const result: FunnelResult | undefined = computeM.data;

    return (
        <div className="space-y-6">
            <h1 className="text-2xl font-bold">Funnel Analysis</h1>

            <div className="bg-white rounded-lg shadow p-4 space-y-3">
                <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
                    {steps.map((s, i) => (
                        <input key={i} className="border rounded px-3 py-2 text-sm" value={s}
                            placeholder={`Step ${i + 1} event_name`}
                            onChange={(e) => setSteps(steps.map((v, j) => j === i ? e.target.value : v))} />
                    ))}
                </div>
                <div className="flex gap-2">
                    <button className="text-sm text-blue-600" onClick={() => setSteps([...steps, ""])}>+ add step</button>
                    {steps.length > 2 && (
                        <button className="text-sm text-red-600" onClick={() => setSteps(steps.slice(0, -1))}>− remove last</button>
                    )}
                </div>
                <div className="flex gap-3 items-center">
                    <label className="text-sm text-slate-600">Window (hours):
                        <input type="number" min={0} className="ml-2 border rounded px-2 py-1 w-24"
                            value={windowHours} onChange={(e) => setWindowHours(e.target.value === "" ? "" : Number(e.target.value))} />
                    </label>
                    <button className="px-4 py-1.5 bg-slate-900 text-white text-sm rounded" onClick={run}
                        disabled={computeM.isPending}>
                        {computeM.isPending ? "Computing…" : "Run funnel"}
                    </button>
                    <button className="px-3 py-1.5 text-sm border rounded bg-white"
                        onClick={() => exportApi.funnel(buildReq())}>Export CSV</button>
                    <input className="border rounded px-3 py-1.5 text-sm" placeholder="Funnel name"
                        value={name} onChange={(e) => setName(e.target.value)} />
                    <button className="px-3 py-1.5 text-sm border rounded bg-white" onClick={save}>Save</button>
                </div>
            </div>

            {result && (
                <div className="bg-white rounded-lg shadow p-4">
                    <p className="text-sm text-slate-500 mb-2">
                        Overall conversion: <b>{(result.overallConversion * 100).toFixed(2)}%</b> ·
                        {" "}{result.startUsers.toLocaleString()} → {result.endUsers.toLocaleString()} users
                    </p>
                    <ResponsiveContainer width="100%" height={300}>
                        <BarChart data={result.steps}>
                            <CartesianGrid strokeDasharray="3 3" />
                            <XAxis dataKey="eventName" /><YAxis /><Tooltip />
                            <Bar dataKey="users">
                                {result.steps.map((_, i) => (
                                    <Cell key={i} fill={i === 0 ? "#0f172a" : "#3b82f6"} />
                                ))}
                            </Bar>
                        </BarChart>
                    </ResponsiveContainer>
                    <table className="w-full text-sm mt-4">
                        <thead className="text-slate-500 text-left">
                            <tr><th>#</th><th>Event</th><th>Users</th><th>Conv vs prev</th><th>Conv vs start</th><th>Drop-off</th><th>Avg min</th></tr>
                        </thead>
                        <tbody>
                            {result.steps.map((s) => (
                                <tr key={s.index} className="border-t">
                                    <td>{s.index + 1}</td>
                                    <td>{s.eventName}</td>
                                    <td>{s.users.toLocaleString()}</td>
                                    <td>{(s.conversionFromPrev * 100).toFixed(1)}%</td>
                                    <td>{(s.conversionFromStart * 100).toFixed(1)}%</td>
                                    <td>{(s.dropOffRate * 100).toFixed(1)}%</td>
                                    <td>{s.avgMinutesFromPrev?.toFixed(1) ?? "—"}</td>
                                </tr>
                            ))}
                        </tbody>
                    </table>
                </div>
            )}

            {insights.length > 0 && (
                <div className="bg-amber-50 border border-amber-200 rounded p-4">
                    <h3 className="font-semibold mb-2">💡 Insights</h3>
                    <ul className="list-disc ml-6 text-sm">{insights.map((i, k) => <li key={k}>{i}</li>)}</ul>
                </div>
            )}

            {saved && saved.length > 0 && (
                <div className="bg-white rounded-lg shadow p-4">
                    <h3 className="font-semibold mb-2">Saved funnels</h3>
                    <ul className="text-sm divide-y">
                        {saved.map((f) => (
                            <li key={f.id} className="py-2 flex items-center gap-3">
                                <span className="font-medium">{f.name}</span>
                                <span className="text-slate-400 text-xs">{new Date(f.createdAt).toLocaleString()}</span>
                                <button className="ml-auto text-blue-600 text-xs"
                                    onClick={() => {
                                        const def = JSON.parse(f.definitionJson) as FunnelRequest;
                                        setSteps(def.steps);
                                        setWindowHours(def.windowHours ?? "");
                                    }}>Load</button>
                                <button className="text-red-600 text-xs"
                                    onClick={async () => { await funnelApi.remove(f.id); refetchSaved(); }}>Delete</button>
                            </li>
                        ))}
                    </ul>
                </div>
            )}
        </div>
    );
}
