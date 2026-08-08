import {
  CartesianGrid,
  Line,
  LineChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import type { SeriesPoint } from "@/lib/types";
import {
  changeArrow,
  changeClass,
  formatDate,
  formatNumber,
  formatShortDate,
} from "@/lib/format";

type TimeSeriesChartProps = {
  points: SeriesPoint[];
};

type ChartTooltipProps = {
  active?: boolean;
  label?: string;
  payload?: Array<{ payload: SeriesPoint }>;
};

function ChartTooltip({ active, label, payload }: ChartTooltipProps) {
  if (!active || !payload || payload.length === 0) return null;
  const point = payload[0].payload;

  return (
    <div className="rounded-lg border border-gray-200 bg-white px-3 py-2 text-sm shadow-md">
      <p className="font-medium text-gray-900">
        {label ? formatDate(label) : formatDate(point.observedAt)}
      </p>
      <p className="mt-1 text-gray-700">값: {formatNumber(point.value)}</p>
      <p className={changeClass(point.change)}>
        {changeArrow(point.change)} {formatNumber(point.change)} (
        {formatNumber(point.changePct)}%)
      </p>
    </div>
  );
}

export default function TimeSeriesChart({ points }: TimeSeriesChartProps) {
  return (
    <div className="h-80 w-full">
      <ResponsiveContainer width="100%" height="100%">
        <LineChart
          data={points}
          margin={{ top: 8, right: 8, left: 0, bottom: 0 }}
        >
          <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" vertical={false} />
          <XAxis
            dataKey="observedAt"
            tickFormatter={(value: string) => formatShortDate(value)}
            minTickGap={32}
            tick={{ fontSize: 12, fill: "#6b7280" }}
            stroke="#d1d5db"
          />
          <YAxis
            domain={["auto", "auto"]}
            width={56}
            tick={{ fontSize: 12, fill: "#6b7280" }}
            stroke="#d1d5db"
          />
          <Tooltip content={<ChartTooltip />} />
          <Line
            type="monotone"
            dataKey="value"
            stroke="#2563eb"
            strokeWidth={2}
            dot={false}
            activeDot={{ r: 4 }}
            isAnimationActive={false}
          />
        </LineChart>
      </ResponsiveContainer>
    </div>
  );
}
