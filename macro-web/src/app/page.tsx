"use client";

import { useCallback, useEffect, useState } from "react";
import { apiGet } from "@/lib/api-client";
import type { DashboardOverview } from "@/lib/types";
import { formatDate } from "@/lib/format";
import IndicatorGroup from "@/components/dashboard/IndicatorGroup";
import LoadingSpinner from "@/components/dashboard/LoadingSpinner";
import ErrorMessage from "@/components/dashboard/ErrorMessage";

export default function Home() {
  const [overview, setOverview] = useState<DashboardOverview | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await apiGet<DashboardOverview>("/api/v1/dashboard/overview");
      setOverview(data);
    } catch (err) {
      setOverview(null);
      setError(
        err instanceof Error
          ? err.message
          : "알 수 없는 오류가 발생했습니다."
      );
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  return (
    <div className="mx-auto w-full max-w-7xl space-y-8">
      <div className="flex flex-col gap-1">
        <h2 className="text-xl font-bold text-gray-900">경제 지표 대시보드</h2>
        {overview && (
          <p className="text-sm text-gray-500">
            {formatDate(overview.generatedAt)} 기준
          </p>
        )}
      </div>

      {loading && <LoadingSpinner label="경제 지표를 불러오는 중..." />}

      {!loading && error && (
        <ErrorMessage message={error} onRetry={load} />
      )}

      {!loading && !error && overview && (
        <>
          {overview.groups.length === 0 ? (
            <p className="py-16 text-center text-sm text-gray-500">
              표시할 지표가 없습니다.
            </p>
          ) : (
            overview.groups.map((group) => (
              <IndicatorGroup key={group.groupCode} group={group} />
            ))
          )}
        </>
      )}
    </div>
  );
}
