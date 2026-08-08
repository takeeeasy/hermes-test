import Link from "next/link";
import type { OverviewIndicator } from "@/lib/types";
import {
  changeArrow,
  changeClass,
  formatDate,
  formatNumber,
  unitLabel,
} from "@/lib/format";

type IndicatorCardProps = {
  indicator: OverviewIndicator;
};

export default function IndicatorCard({ indicator }: IndicatorCardProps) {
  const unit = unitLabel(indicator.unit);

  return (
    <Link
      href={`/indicators/${indicator.code}`}
      className="block rounded-xl border border-gray-200 bg-white p-5 shadow-sm transition-shadow hover:shadow-md"
    >
      <div className="flex items-start justify-between gap-2">
        <p
          className="min-w-0 truncate text-sm font-medium text-gray-600"
          title={indicator.name}
        >
          {indicator.name}
        </p>
        <span className="shrink-0 text-[11px] font-medium text-gray-400">
          {indicator.code}
        </span>
      </div>

      <p className="mt-2 text-3xl font-bold text-gray-900">
        {formatNumber(indicator.latestValue)}
        {unit && (
          <span className="ml-1 text-base font-medium text-gray-500">
            {unit}
          </span>
        )}
      </p>

      <div
        className={`mt-3 flex items-center gap-1 text-sm font-medium ${changeClass(
          indicator.change
        )}`}
      >
        <span aria-hidden="true">{changeArrow(indicator.change)}</span>
        <span>{formatNumber(indicator.change)}</span>
        <span className="text-xs opacity-80">
          ({formatNumber(indicator.changePct)}%)
        </span>
      </div>

      <p className="mt-2 text-xs text-gray-400">
        {formatDate(indicator.latestObservedAt)} 기준
      </p>
    </Link>
  );
}
