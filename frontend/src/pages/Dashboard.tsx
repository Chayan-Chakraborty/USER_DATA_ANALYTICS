import { useQuery } from "@tanstack/react-query";
import { analyticsApi, exportApi } from "../api";
import { useFilterStore } from "../store";
import {
    Bar, BarChart, CartesianGrid, Legend, Line, LineChart,
    ResponsiveContainer, Tooltip, XAxis, YAxis,
} from "recharts";

export default function Dashboard() {
    const filter = useFilterStore((s) => s.filter);
    const { data, isLoading, error } = useQuery({
        queryKey: ["overview", filter],
        queryFn: () => analyticsApi.overview(filter),
    });

    if (isLoading) return <p className="text-slate-500">Loading…</p>;
    if (error) return <p className="text-red-600">Failed to load.</p>;
    if (!data) return null;

    return (
        <div className="space-y-6">
            <div className="flex items-center justify-between">
                <h1 className="text-2xl font-bold">Dashboard</h1>
                <button className="px-3 py-1.5 text-sm rounded-md border bg-white hover:bg-slate-100"
                    onClick={() => exportApi.overview(filter)}>Export CSV</button>
            </div>

            <div className="grid grid-cols-2 md:grid-cols-5 gap-4">
                <Kpi label="DAU" value={data.dau} />
                <Kpi label="MAU" value={data.mau} />
                <Kpi label="Total events" value={data.totalEvents} />
                <Kpi label="Unique users" value={data.uniqueUsers} />
                <Kpi label="7d retention" value={`${(data.retention7d * 100).toFixed(1)}%`} />
            </div>

            <Card title="DAU over time">
                <ResponsiveContainer width="100%" height={260}>
                    <LineChart data={data.dauSeries}>
                        <CartesianGrid strokeDasharray="3 3" />
                        <XAxis dataKey="date" /><YAxis /><Tooltip /><Legend />
                        <Line type="monotone" dataKey="value" stroke="#0f172a" name="DAU" />
                    </LineChart>
                </ResponsiveContainer>
            </Card>

            <Card title="Events over time">
                <ResponsiveContainer width="100%" height={260}>
                    <LineChart data={data.eventsSeries}>
                        <CartesianGrid strokeDasharray="3 3" />
                        <XAxis dataKey="date" /><YAxis /><Tooltip /><Legend />
                        <Line type="monotone" dataKey="value" stroke="#2563eb" name="Events" />
                    </LineChart>
                </ResponsiveContainer>
            </Card>

            <Card title="Top events">
                <ResponsiveContainer width="100%" height={260}>
                    <BarChart data={data.topEvents}>
                        <CartesianGrid strokeDasharray="3 3" />
                        <XAxis dataKey="eventName" hide /><YAxis /><Tooltip />
                        <Bar dataKey="count" fill="#10b981" />
                    </BarChart>
                </ResponsiveContainer>
            </Card>
        </div>
    );
}

function Kpi({ label, value }: { label: string; value: number | string }) {
    return (
        <div className="bg-white rounded-lg shadow p-4">
            <p className="text-xs text-slate-500">{label}</p>
            <p className="text-2xl font-bold mt-1">{typeof value === "number" ? value.toLocaleString() : value}</p>
        </div>
    );
}

function Card({ title, children }: { title: string; children: React.ReactNode }) {
    return (
        <div className="bg-white rounded-lg shadow p-4">
            <h2 className="font-semibold mb-3">{title}</h2>
            {children}
        </div>
    );
}
