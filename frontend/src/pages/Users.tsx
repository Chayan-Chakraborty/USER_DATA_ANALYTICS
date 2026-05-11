import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { Link } from "react-router-dom";
import { userApi } from "../api";

export default function Users() {
    const [phone, setPhone] = useState("");
    const [city, setCity] = useState("");
    const [page, setPage] = useState(0);

    const { data, isFetching } = useQuery({
        queryKey: ["users", phone, city, page],
        queryFn: () => userApi.search({ phone, city, page, size: 20 }),
    });

    return (
        <div className="space-y-4">
            <h1 className="text-2xl font-bold">Users</h1>
            <div className="flex gap-2">
                <input className="border rounded px-3 py-2 text-sm" placeholder="Phone"
                    value={phone} onChange={(e) => { setPhone(e.target.value); setPage(0); }} />
                <input className="border rounded px-3 py-2 text-sm" placeholder="City"
                    value={city} onChange={(e) => { setCity(e.target.value); setPage(0); }} />
            </div>
            <div className="bg-white rounded-lg shadow overflow-x-auto">
                <table className="w-full text-sm">
                    <thead className="bg-slate-50 text-slate-500 text-left">
                        <tr><th className="p-3">User</th><th>Phone</th><th>City</th><th>Device</th><th>Events</th><th>Last seen</th></tr>
                    </thead>
                    <tbody>
                        {data?.data.map((u) => (
                            <tr key={u.userId} className="border-t hover:bg-slate-50">
                                <td className="p-3"><Link className="text-blue-600 hover:underline" to={`/users/${u.userId}`}>{u.userId}</Link></td>
                                <td>{u.phoneNumber}</td><td>{u.city}</td><td>{u.deviceType}</td>
                                <td>{u.totalEvents.toLocaleString()}</td><td>{u.lastSeen}</td>
                            </tr>
                        ))}
                        {!isFetching && data?.data.length === 0 && (
                            <tr><td colSpan={6} className="p-4 text-center text-slate-400">No users.</td></tr>
                        )}
                    </tbody>
                </table>
            </div>
            <div className="flex gap-2">
                <button className="px-3 py-1 border rounded" disabled={page === 0} onClick={() => setPage(page - 1)}>Prev</button>
                <span className="text-sm text-slate-500 self-center">Page {page + 1}</span>
                <button className="px-3 py-1 border rounded" onClick={() => setPage(page + 1)}>Next</button>
            </div>
        </div>
    );
}
