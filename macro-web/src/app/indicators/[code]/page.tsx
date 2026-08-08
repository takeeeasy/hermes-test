"use client";

import { useCallback, useEffect, useState } from "react";
import Link from "next/link";
import { useParams } from "next/navigation";
import { apiGet } from "@/lib/api-client";
import type {
  IndicatorDetail,
  RangeKey,
  TimeSeries,
} from "@/lib/types";
import {
  changeArrow,
  changeClass,
  formatChange,
  formatChangePct,
  formatDate,
  formatNumber,
  unitLabel,
} from "@/lib/format";
import PeriodSelector from "@/components/dashboard/PeriodSelector";
import TimeSeriesChart from "@/components/dashboard/TimeSeriesChart";
import LoadingSpinner from "@/components/dashboard/LoadingSpinner";
import ErrorMessage from "@/components/dashboard/ErrorMessage";

function StatItem({
  label,
  value,
  className = "text-gray-900",
}: {
  label: string;
  value: string;
  className?: string;
}) {
  return (
    <div className="rounded-xl border border-gray-200 bg-white p-4 shadow-sm">
      <p className="text-xs font-medium text-gray-500">{label}</p>
      <p className={`mt-1 text-xl font-bold ${className}`}>{value}</p>
    </div>
  );
}

export default function IndicatorDetailPage() {
  const { code } = useParams() as { code: string };

  const [detail, setDetail] = useState<IndicatorDetail | null>(null);
  const [series, setSeries] = useState<TimeSeries | null>(null);
  const [range, setRange] = useState<RangeKey>("1Y");

  const [detailLoading, setDetailLoading] = useState(true);
  const [seriesLoading, setSeriesLoading] = useState(true);
  const [detailError, setDetailError] = useState<string | null>(null);
  const [seriesError, setSeriesError] = useState<string | null>(null);
  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    let cancelled = false;
    setDetailLoading(true);
    setDetailError(null);
    apiGet<IndicatorDetail>(`/api/v1/indicators/${code}`)
      .then((data) => {
        if (!cancelled) setDetail(data);
      })
      .catch((err) => {
        if (!cancelled)
          setDetailError(
            err instanceof Error ? err.message : "알 수 없는 오류가 발생했습니다."
          );
      })
      .finally(() => {
        if (!cancelled) setDetailLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [code, reloadKey]);

  useEffect(() => {
    let cancelled = false;
    setSeriesLoading(true);
    setSeriesError(null);
    apiGet<TimeSeries>(`/api/v1/indicators/${code}/series?range=${range}`)
      .then((data) => {
        if (!cancelled) setSeries(data);
      })
      .catch((err) => {
        if (!cancelled)
          setSeriesError(
            err instanceof Error ? err.message : "알 수 없는 오류가 발생했습니다."
          );
      })
      .finally(() => {
        if (!cancelled) setSeriesLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [code, range, reloadKey]);

  const retry = useCallback(() => setReloadKey((prev) => prev + 1), []);

  return (
    <div className="mx-auto w-full max-w-7xl space-y-6">
      <Link
        href="/"
        className="inline-flex items-center gap-1 text-sm font-medium text-gray-500 transition-colors hover:text-gray-900"
      >
        <span aria-hidden="true">←</span> 대시보드로 돌아가기
      </Link>

      {detailLoading && <LoadingSpinner label="지표 정보를 불러오는 중..." />}

      {!detailLoading && detailError && (
        <ErrorMessage
          title="지표 정보를 불러오지 못했습니다"
          message={detailError}
          onRetry={retry}
        />
      )}

      {!detailLoading && !detailError && detail && (
        <section className="space-y-6">
          <div>
            <div className="flex flex-wrap items-center gap-2">
              <h2 className="text-2xl font-bold text-gray-900">
                {detail.name}
              </h2>
              <span className="rounded-md bg-gray-100 px-2 py-0.5 text-xs font-medium text-gray-500">
                {detail.code}
              </span>
            </div>
            <p className="mt-1 text-sm text-gray-500">
              {detail.description || "설명이 없습니다."}
            </p>
            <div className="mt-3 flex flex-wrap gap-2 text-xs">
              <span className="rounded-full bg-blue-50 px-2.5 py-1 font-medium text-blue-700">
                {detail.groupCode}
              </span>
              <span className="rounded-full bg-purple-50 px-2.5 py-1 font-medium text-purple-700">
                {detail.sourceCode}
              </span>
              {detail.isDerived && (
                <span className="rounded-full bg-amber-50 px-2.5 py-1 font-medium text-amber-700">
                  파생 지표
                </span>
              )}
            </div>
          </div>

          <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
            <StatItem
              label="현재 값"
              value={`${formatNumber(detail.latest.value)}${
                unitLabel(detail.unit)
              }`}
            />
            <StatItem
              label="이전 값"
              value={`${formatNumber(detail.latest.prevValue)}${
                unitLabel(detail.unit)
              }`}
            />
            <StatItem
              label="변화"
              value={`${changeArrow(detail.latest.change)} ${formatChange(
                detail.latest.change
              )}${unitLabel(detail.unit)}`}
              className={changeClass(detail.latest.change)}
            />
            <StatItem
              label="변화율"
              value={`${changeArrow(detail.latest.changePct)} ${formatChangePct(
                detail.latest.changePct
              )}`}
              className={changeClass(detail.latest.changePct)}
            />
          </div>

          <div className="rounded-xl border border-gray-200 bg-white p-5 shadow-sm">
            <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
              <h3 className="text-base font-semibold text-gray-900">
                시계열 추이
              </h3>
              <PeriodSelector
                value={range}
                onChange={(next) => setRange(next)}
              />
            </div>

            {seriesLoading && (
              <LoadingSpinner label="시계열 데이터를 불러오는 중..." />
            )}

            {!seriesLoading && seriesError && (
              <ErrorMessage
                title="시계열 데이터를 불러오지 못했습니다"
                message={seriesError}
                onRetry={retry}
              />
            )}

            {!seriesLoading && !seriesError && series && (
              <>
                {series.points.length === 0 ? (
                  <p className="py-16 text-center text-sm text-gray-500">
                    표시할 시계열 데이터가 없습니다.
                  </p>
                ) : (
                  <TimeSeriesChart points={series.points} />
                )}
              </>
            )}
          </div>

          <p className="text-xs text-gray-400">
            최종 관측: {formatDate(detail.latest.observedAt)}
          </p>
        </section>
      )}
    </div>
  );
}
