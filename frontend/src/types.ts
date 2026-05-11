export interface EventFilter {
    startDate: string; // YYYY-MM-DD
    endDate: string;
    phoneNumber?: string;
    cities?: string[];
    eventNames?: string[];
    deviceTypes?: string[];
    osVersions?: string[];
    appVersions?: string[];
    propertyFilters?: Record<string, string[]>;
}

export interface TimeSeriesPoint { date: string; value: number }
export interface EventCount { eventName: string; count: number }

export interface AnalyticsOverview {
    dau: number; mau: number; totalEvents: number; uniqueUsers: number;
    retention7d: number;
    dauSeries: TimeSeriesPoint[];
    eventsSeries: TimeSeriesPoint[];
    topEvents: EventCount[];
}

export interface FlowGraphNode { id: string; label: string; module: string; depth: number }
export interface FlowGraphEdge { id: string; source: string; target: string }
export interface FlowNode extends FlowGraphNode { children: FlowNode[] }
export interface FlowGraph { tree: FlowNode[]; nodes: FlowGraphNode[]; edges: FlowGraphEdge[] }

export interface FunnelRequest {
    steps: string[];
    windowHours?: number | null;
    filter: EventFilter;
}
export interface FunnelStepResult {
    index: number; eventName: string; users: number;
    conversionFromPrev: number; conversionFromStart: number;
    dropOffRate: number; avgMinutesFromPrev: number | null;
}
export interface FunnelResult {
    steps: FunnelStepResult[];
    startUsers: number; endUsers: number; overallConversion: number;
}

export interface UserProfile {
    userId: string; phoneNumber: string; city: string;
    deviceType: string; osVersion: string; appVersion: string;
    totalEvents: number; firstSeen: string; lastSeen: string;
}
export interface UserEvent {
    eventName: string; eventTime: string; sessionId: string; properties: string;
}
export interface PageResponse<T> { data: T[]; total: number; page: number; size: number }

export interface SavedFunnel {
    id: number; name: string; owner: string; module: string;
    definitionJson: string; createdAt: string;
}

export interface FilterOptions {
    cities: string[]; eventNames: string[]; deviceTypes: string[];
    osVersions: string[]; appVersions: string[];
}
