import { Navigate, Route, Routes } from "react-router-dom";
import Layout from "./components/Layout";
import Login from "./pages/Login";
import Dashboard from "./pages/Dashboard";
import FlowMap from "./pages/FlowMap";
import Funnel from "./pages/Funnel";
import UserDetails from "./pages/UserDetails";
import Users from "./pages/Users";
import { useAuthStore } from "./store";

const Protected = ({ children }: { children: JSX.Element }) => {
    const token = useAuthStore((s) => s.token);
    return token ? children : <Navigate to="/login" replace />;
};

export default function App() {
    return (
        <Routes>
            <Route path="/login" element={<Login />} />
            <Route path="/" element={<Protected><Layout /></Protected>}>
                <Route index element={<Navigate to="/dashboard" replace />} />
                <Route path="dashboard" element={<Dashboard />} />
                <Route path="flow" element={<FlowMap />} />
                <Route path="funnel" element={<Funnel />} />
                <Route path="users" element={<Users />} />
                <Route path="users/:id" element={<UserDetails />} />
            </Route>
        </Routes>
    );
}
