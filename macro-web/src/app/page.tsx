const stats = [
  {
    label: "실행 중인 매크로",
    value: "3",
    icon: (
      <svg
        className="h-6 w-6"
        fill="none"
        viewBox="0 0 24 24"
        strokeWidth={1.5}
        stroke="currentColor"
        aria-hidden="true"
      >
        <path
          strokeLinecap="round"
          strokeLinejoin="round"
          d="M12 6v6h4.5m4.5 0a9 9 0 1 1-18 0 9 9 0 0 1 18 0Z"
        />
      </svg>
    ),
    iconBg: "bg-blue-100 text-blue-600",
  },
  {
    label: "오늘 완료",
    value: "24",
    icon: (
      <svg
        className="h-6 w-6"
        fill="none"
        viewBox="0 0 24 24"
        strokeWidth={1.5}
        stroke="currentColor"
        aria-hidden="true"
      >
        <path
          strokeLinecap="round"
          strokeLinejoin="round"
          d="M9 12.75 11.25 15 15 9.75M21 12a9 9 0 1 1-18 0 9 9 0 0 1 18 0Z"
        />
      </svg>
    ),
    iconBg: "bg-green-100 text-green-600",
  },
  {
    label: "실패",
    value: "2",
    icon: (
      <svg
        className="h-6 w-6"
        fill="none"
        viewBox="0 0 24 24"
        strokeWidth={1.5}
        stroke="currentColor"
        aria-hidden="true"
      >
        <path
          strokeLinecap="round"
          strokeLinejoin="round"
          d="M12 9v3.75m-9.303 3.376c-.866 1.5.217 3.374 1.948 3.374h14.71c1.73 0 2.813-1.874 1.948-3.374L13.949 3.378c-.866-1.5-3.032-1.5-3.898 0L2.697 16.126ZM12 15.75h.007v.008H12v-.008Z"
        />
      </svg>
    ),
    iconBg: "bg-red-100 text-red-600",
  },
  {
    label: "평균 실행 시간",
    value: "2.3s",
    icon: (
      <svg
        className="h-6 w-6"
        fill="none"
        viewBox="0 0 24 24"
        strokeWidth={1.5}
        stroke="currentColor"
        aria-hidden="true"
      >
        <path
          strokeLinecap="round"
          strokeLinejoin="round"
          d="M12 3v1.5M12 19.5V21M4.5 12H3m18 0h-1.5M5.636 5.636l-1.06-1.06m14.848 14.848-1.06-1.06M6.75 12a5.25 5.25 0 1 1 10.5 0 5.25 5.25 0 0 1-10.5 0Z"
        />
      </svg>
    ),
    iconBg: "bg-purple-100 text-purple-600",
  },
];

const recentRuns = [
  { name: "주식 데이터 수집", status: "성공", startedAt: "2026-08-07 09:12", duration: "1.8s" },
  { name: "시스템 백업 스크립트", status: "성공", startedAt: "2026-08-07 10:45", duration: "0.9s" },
  { name: "보고서 자동 생성", status: "실패", startedAt: "2026-08-07 11:20", duration: "3.4s" },
  { name: "메일 발송 작업", status: "성공", startedAt: "2026-08-07 12:05", duration: "2.1s" },
  { name: "로그 정리", status: "실패", startedAt: "2026-08-07 13:30", duration: "4.2s" },
];

const statusClass: Record<string, string> = {
  성공: "bg-green-100 text-green-700",
  실패: "bg-red-100 text-red-700",
};

export default function Home() {
  return (
    <div className="mx-auto w-full max-w-7xl space-y-6">
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
        {stats.map((stat) => (
          <div
            key={stat.label}
            className="flex items-center justify-between rounded-xl border border-gray-200 bg-white p-5 shadow-sm"
          >
            <div>
              <p className="text-sm font-medium text-gray-500">{stat.label}</p>
              <p className="mt-1 text-3xl font-bold text-gray-900">
                {stat.value}
              </p>
            </div>
            <div
              className={`flex h-12 w-12 items-center justify-center rounded-lg ${stat.iconBg}`}
            >
              {stat.icon}
            </div>
          </div>
        ))}
      </div>

      <section className="rounded-xl border border-gray-200 bg-white shadow-sm">
        <div className="flex items-center justify-between border-b border-gray-200 px-5 py-4">
          <h2 className="text-base font-semibold text-gray-900">최근 실행</h2>
          <span className="text-sm text-gray-500">오늘 24건</span>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead>
              <tr className="border-b border-gray-200 text-gray-500">
                <th className="px-5 py-3 font-medium">매크로 이름</th>
                <th className="px-5 py-3 font-medium">상태</th>
                <th className="px-5 py-3 font-medium">시작 시간</th>
                <th className="px-5 py-3 font-medium">소요 시간</th>
              </tr>
            </thead>
            <tbody>
              {recentRuns.map((run) => (
                <tr
                  key={run.name}
                  className="border-b border-gray-100 last:border-0 hover:bg-gray-50"
                >
                  <td className="px-5 py-3 font-medium text-gray-900">
                    {run.name}
                  </td>
                  <td className="px-5 py-3">
                    <span
                      className={`inline-flex rounded-full px-2 py-0.5 text-xs font-medium ${
                        statusClass[run.status]
                      }`}
                    >
                      {run.status}
                    </span>
                  </td>
                  <td className="px-5 py-3 text-gray-600">{run.startedAt}</td>
                  <td className="px-5 py-3 text-gray-600">{run.duration}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>
    </div>
  );
}
