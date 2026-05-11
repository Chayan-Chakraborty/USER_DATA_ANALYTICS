import { useQuery } from "@tanstack/react-query";
import { useFilterStore } from "../store";
import { analyticsApi } from "../api";

const inputCls = "border rounded-md px-2 py-1 text-sm";
const btnCls = "px-3 py-1.5 text-sm rounded-md border bg-white hover:bg-slate-100";

export default function GlobalFilterBar() {
    const { filter, setFilter, reset } = useFilterStore();
    const { data: opts } = useQuery({ queryKey: ["filterOptions"], queryFn: analyticsApi.filterOptions });

    return (
        <div className="bg-white border-b border-slate-200 px-6 py-3 flex flex-wrap gap-3 items-end">
            <Field label="Start">
                <input type="date" className={inputCls} value={filter.startDate}
                    onChange={(e) => setFilter({ startDate: e.target.value })} />
            </Field>
            <Field label="End">
                <input type="date" className={inputCls} value={filter.endDate}
                    onChange={(e) => setFilter({ endDate: e.target.value })} />
            </Field>
            <Field label="Phone">
                <input className={inputCls} placeholder="+91…" value={filter.phoneNumber || ""}
                    onChange={(e) => setFilter({ phoneNumber: e.target.value || undefined })} />
            </Field>
            <MultiField label="City" values={filter.cities || []} options={opts?.cities || []} onChange={(v) => setFilter({ cities: v })} />
            <MultiField label="Event" values={filter.eventNames || []} options={opts?.eventNames || []} onChange={(v) => setFilter({ eventNames: v })} />
            <MultiField label="Device" values={filter.deviceTypes || []} options={opts?.deviceTypes || []} onChange={(v) => setFilter({ deviceTypes: v })} />
            <MultiField label="OS" values={filter.osVersions || []} options={opts?.osVersions || []} onChange={(v) => setFilter({ osVersions: v })} />
            <MultiField label="App" values={filter.appVersions || []} options={opts?.appVersions || []} onChange={(v) => setFilter({ appVersions: v })} />
            <button className={btnCls} onClick={reset}>Reset</button>
        </div>
    );
}

function Field({ label, children }: { label: string; children: React.ReactNode }) {
    return (
        <label className="flex flex-col text-xs text-slate-500">
            <span className="mb-1">{label}</span>
            {children}
        </label>
    );
}

function MultiField({ label, values, options, onChange }:
    { label: string; values: string[]; options: string[]; onChange: (v: string[]) => void }) {
    return (
        <Field label={label}>
            <select multiple size={1} className={`${inputCls} min-w-[120px]`}
                value={values}
                onChange={(e) => onChange(Array.from(e.target.selectedOptions, (o) => o.value))}>
                {options.map((o) => <option key={o} value={o}>{o}</option>)}
            </select>
        </Field>
    );
}
