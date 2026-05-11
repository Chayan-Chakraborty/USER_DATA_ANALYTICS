import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { auth } from "../api";
import { useAuthStore } from "../store";

export default function Login() {
    const [u, setU] = useState("admin");
    const [p, setP] = useState("admin123");
    const [err, setErr] = useState<string | null>(null);
    const setAuth = useAuthStore((s) => s.setAuth);
    const navigate = useNavigate();

    async function submit(e: React.FormEvent) {
        e.preventDefault();
        setErr(null);
        try {
            const r = await auth.login(u, p);
            setAuth(r.token, r.username, r.roles);
            navigate("/dashboard");
        } catch (e: any) {
            setErr(e.response?.data?.message || "Login failed");
        }
    }

    return (
        <div className="min-h-screen flex items-center justify-center">
            <form onSubmit={submit} className="bg-white p-8 rounded-lg shadow w-96 space-y-4">
                <h1 className="text-2xl font-bold">Sign in</h1>
                <input className="border rounded w-full p-2" value={u} onChange={(e) => setU(e.target.value)} placeholder="Username" />
                <input className="border rounded w-full p-2" type="password" value={p} onChange={(e) => setP(e.target.value)} placeholder="Password" />
                {err && <p className="text-red-600 text-sm">{err}</p>}
                <button className="w-full bg-slate-900 text-white py-2 rounded">Login</button>
                <p className="text-xs text-slate-400">admin/admin123 • analyst/pass123</p>
            </form>
        </div>
    );
}
