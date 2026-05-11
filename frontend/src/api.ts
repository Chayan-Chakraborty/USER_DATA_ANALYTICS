import axios from "axios";
import type {
    AnalyticsOverview, EventFilter, FilterOptions, FlowGraph,
    FunnelRequest, FunnelResult, PageResponse, SavedFunnel, UserEvent, UserProfile,
} from "./types";

const baseURL = import.meta.env.VITE_API_BASE_URL || "http://localhost:8080/api";
export const api = axios.create({ baseURL });

api.interceptors.request.use((cfg) => {
    const token = localStorage.getItem("token");
    if (token) cfg.headers.Authorization = `Bearer ${token}`;
    return cfg;
});

api.interceptors.response.use(
    (r) => r,
    (err) => {
        if (err.response?.status === 401) {
            localStorage.removeItem("token");
            if (!location.pathname.startsWith("/login")) location.href = "/login";
        }
        return Promise.reject(err);
    }
);

export const auth = {
    login: (username: string, password: string) =>
        api.post<{ token: string; username: string; roles: string[] }>("/auth/login", { username, password })
            .then((r) => r.data),
};

export const analyticsApi = {
    overview: (f: EventFilter) => api.post<AnalyticsOverview>("/analytics/overview", f).then((r) => r.data),
    filterOptions: () => api.get<FilterOptions>("/filters/options").then((r) => r.data),
};

export const flowApi = {
    graph: () => api.get<FlowGraph>("/events/flow").then((r) => r.data),
    reload: () => api.post<FlowGraph>("/events/flow/reload").then((r) => r.data),
};

export const funnelApi = {
    compute: (req: FunnelRequest) => api.post<FunnelResult>("/funnels/compute", req).then((r) => r.data),
    compare: (a: FunnelRequest, b: FunnelRequest) =>
        api.post<{ a: FunnelResult; b: FunnelResult }>("/funnels/compare", { a, b }).then((r) => r.data),
    list: () => api.get<SavedFunnel[]>("/funnels").then((r) => r.data),
    save: (name: string, module: string, definition: FunnelRequest) =>
        api.post<SavedFunnel>("/funnels", { name, module, definition }).then((r) => r.data),
    remove: (id: number) => api.delete(`/funnels/${id}`),
    insights: (req: FunnelRequest) =>
        api.post<{ funnel: FunnelResult; insights: string[] }>("/recommendations/funnel", req).then((r) => r.data),
};

export const userApi = {
    search: (params: { phone?: string; city?: string; page?: number; size?: number }) =>
        api.get<PageResponse<UserProfile>>("/users", { params }).then((r) => r.data),
    profile: (id: string) => api.get<UserProfile>(`/users/${id}`).then((r) => r.data),
    timeline: (id: string, page = 0, size = 50) =>
        api.get<PageResponse<UserEvent>>(`/users/${id}/timeline`, { params: { page, size } }).then((r) => r.data),
};

export const exportApi = {
    overview: (f: EventFilter) =>
        api.post("/export/overview.csv", f, { responseType: "blob" }).then((r) => downloadBlob(r.data, "overview.csv")),
    funnel: (req: FunnelRequest) =>
        api.post("/export/funnel.csv", req, { responseType: "blob" }).then((r) => downloadBlob(r.data, "funnel.csv")),
};

function downloadBlob(data: Blob, name: string) {
    const url = URL.createObjectURL(data);
    const a = document.createElement("a");
    a.href = url; a.download = name; a.click();
    URL.revokeObjectURL(url);
}
