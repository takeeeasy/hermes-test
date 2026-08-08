export type UnitCode = "PERCENT" | "PCT_CHG" | "INDEX" | "USD" | "NONE";

export type RangeKey = "1M" | "3M" | "6M" | "1Y" | "5Y";

export type ApiErrorDetail = {
  field: string;
  reason: string;
};

export type ApiError = {
  code: string;
  message: string;
  details: ApiErrorDetail[];
};

export type ApiResponse<T> = {
  success: boolean;
  data: T | null;
  error: ApiError | null;
  meta: Record<string, unknown>;
};

export type OverviewIndicator = {
  code: string;
  name: string;
  unit: UnitCode;
  latestValue: number;
  latestObservedAt: string;
  prevValue: number;
  change: number;
  changePct: number;
};

export type IndicatorGroup = {
  groupCode: string;
  groupName: string;
  indicators: OverviewIndicator[];
};

export type DashboardOverview = {
  generatedAt: string;
  groups: IndicatorGroup[];
};

export type SeriesPoint = {
  observedAt: string;
  value: number;
  prevValue: number;
  change: number;
  changePct: number;
};

export type TimeSeries = {
  code: string;
  name: string;
  unit: UnitCode;
  range: RangeKey;
  points: SeriesPoint[];
};

export type IndicatorLatest = {
  value: number;
  observedAt: string;
  prevValue: number;
  change: number;
  changePct: number;
  change1m: number | null;
  change3m: number | null;
  change6m: number | null;
  change1y: number | null;
  change5y: number | null;
};

export type IndicatorDetail = {
  code: string;
  name: string;
  groupCode: string;
  unit: UnitCode;
  sourceCode: string;
  isDerived: boolean;
  description: string;
  latest: IndicatorLatest;
};
