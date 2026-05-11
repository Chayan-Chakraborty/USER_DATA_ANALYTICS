import { Link, NavLink, Outlet, useNavigate } from "react-router-dom";
import GlobalFilterBar from "./GlobalFilterBar";
import { useAuthStore } from "../store";

const navCls = ({ isActive }: { isActive: boolean }) =>
    `px-3 py-2 rounded-md text-sm ${isActive ? "bg-slate-900 text-white" : "text-slate-700 hover:bg-slate-200"}`;

export default function Layout() {
    const { username, roles, logout } = useAuthStore();
    const navigate = useNavigate();
    return (
        <div className="min-h-screen flex flex-col">
            <header className="bg-white border-b border-slate-200 px-6 py-3 flex items-center gap-6">
                <Link to="/" className="font-bold text-slate-900 text-lg">📈 Event Analytics</Link>
                <nav className="flex gap-1">
                    <NavLink to="/dashboard" className={navCls}>Dashboard</NavLink>
                    <NavLink to="/flow" className={navCls}>Flow Map</NavLink>
                    <NavLink to="/funnel" className={navCls}>Funnel</NavLink>
                    <NavLink to="/users" className={navCls}>Users</NavLink>
                </nav>
                <div className="ml-auto flex items-center gap-3 text-sm text-slate-600">
                    <span>{username} <span className="text-xs px-2 py-0.5 rounded bg-slate-100">{roles.join(",")}</span></span>
                    <button className="text-red-600 hover:underline" onClick={() => { logout(); navigate("/login"); }}>Logout</button>
                </div>
            </header>
            <GlobalFilterBar />
            <main className="flex-1 p-6"><Outlet /></main>
        </div>
    );
}
