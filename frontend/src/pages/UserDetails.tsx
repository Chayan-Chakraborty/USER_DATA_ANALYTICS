import { useState } from "react";
import { useParams } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { userApi } from "../api";

/**
 * "Single source of truth" page — every drill-down lands here.
 * Shows profile, full event timeline (paginated), session list (derived).
 */
export default function UserDetails() {
    const { id = "" } = useParams();
    const [page, setPage] = useState(0);

    const profileQ = useQuery({ queryKey: ["user", id], queryFn: () => userApi.profile(id) });
    const timelineQ = useQuery({ queryKey: ["timeline", id, page], queryFn: () => userApi.timeline(id, page, 50) });

    if (profileQ.isLoading) return <p>Loading…</p>;
    if (profileQ.error) return <p className="text-red-600">User not found.</p>;
    const p = profileQ.data!;

    const sessions = new Set((timelineQ.data?.data ?? []).map((e) => e.sessionId).filter(Boolean));

    return (
        <div className="space-y-6">
            <div className="bg-white rounded-lg shadow p-6">
                <h1 className="text-2xl font-bold">{p.userId}</h1>
                <div className="grid grid-cols-2 md:grid-cols-4 gap-4 mt-4 text-sm">
                    <Info label="Phone" value={p.phoneNumber} />
                    <Info label="City" value={p.city} />
                    <Info label="Device" value={p.deviceType} />
                    <Info label="OS" value={p.osVersion} />
                    <Info label="App" value={p.appVersion} />
                    <Info label="Total events" value={p.totalEvents.toLocaleString()} />
                    <Info label="First seen" value={p.firstSeen} />
                    <Info label="Last seen" value={p.lastSeen} />
                </div>
                <p className="mt-4 text-sm text-slate-500">Sessions in current page: <b>{sessions.size}</b></p>
            </div>

            <div className="bg-white rounded-lg shadow">
                <h2 className="font-semibold p-4 border-b">Event timeline</h2>
                <div className="overflow-x-auto">
                    <table className="w-full text-sm">
                        <thead className="bg-slate-50 text-slate-500 text-left">
                            <tr><th className="p-3">Time</th><th>Event</th><th>Session</th><th>Properties</th></tr>
                        </thead>
                        <tbody>
                            {timelineQ.data?.data.map((e, i) => (
                                <tr key={i} className="border-t">
                                    <td className="p-3 whitespace-nowrap">{new Date(e.eventTime).toLocaleString()}</td>
                                    <td>{e.eventName}</td>
                                    <td className="text-xs text-slate-500">{e.sessionId}</td>
                                    <td className="text-xs text-slate-500 max-w-md truncate" title={e.properties}>{e.properties}</td>
                                </tr>
                            ))}
                        </tbody>
                    </table>
                </div>
                <div className="flex gap-2 p-3 border-t">
                    <button className="px-3 py-1 border rounded" disabled={page === 0} onClick={() => setPage(page - 1)}>Prev</button>
                    <span className="text-sm text-slate-500 self-center">
                        Page {page + 1} of {Math.max(1, Math.ceil((timelineQ.data?.total ?? 0) / 50))}
                    </span>
                    <button className="px-3 py-1 border rounded" onClick={() => setPage(page + 1)}>Next</button>
                </div>
            </div>
        </div>
    );
}

function Info({ label, value }: { label: string; value: React.ReactNode }) {
    return (
        <div>
            <p className="text-xs text-slate-400">{label}</p>
            <p className="font-medium">{value}</p>
        </div>
    );
}
