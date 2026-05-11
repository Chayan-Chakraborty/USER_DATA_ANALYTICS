import { create } from "zustand";
import { persist } from "zustand/middleware";
import type { EventFilter } from "./types";

const defaultFilter = (): EventFilter => {
    const end = new Date();
    const start = new Date(); start.setDate(end.getDate() - 29);
    const fmt = (d: Date) => d.toISOString().slice(0, 10);
    return { startDate: fmt(start), endDate: fmt(end) };
};

interface FilterState {
    filter: EventFilter;
    setFilter: (f: Partial<EventFilter>) => void;
    reset: () => void;
}

export const useFilterStore = create<FilterState>()(
    persist(
        (set) => ({
            filter: defaultFilter(),
            setFilter: (f) => set((s) => ({ filter: { ...s.filter, ...f } })),
            reset: () => set({ filter: defaultFilter() }),
        }),
        { name: "global-filter" }
    )
);

interface AuthState {
    token: string | null;
    username: string | null;
    roles: string[];
    setAuth: (t: string, u: string, r: string[]) => void;
    logout: () => void;
}

export const useAuthStore = create<AuthState>()(
    persist(
        (set) => ({
            token: null, username: null, roles: [],
            setAuth: (token, username, roles) => {
                localStorage.setItem("token", token);
                set({ token, username, roles });
            },
            logout: () => { localStorage.removeItem("token"); set({ token: null, username: null, roles: [] }); },
        }),
        { name: "auth" }
    )
);
