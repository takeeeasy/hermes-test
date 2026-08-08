import type { RangeKey } from "@/lib/types";

export const RANGE_OPTIONS: { key: RangeKey; label: string }[] = [
  { key: "1M", label: "1개월" },
  { key: "3M", label: "3개월" },
  { key: "6M", label: "6개월" },
  { key: "1Y", label: "1년" },
  { key: "5Y", label: "5년" },
];

type PeriodSelectorProps = {
  value: RangeKey;
  onChange: (range: RangeKey) => void;
};

export default function PeriodSelector({
  value,
  onChange,
}: PeriodSelectorProps) {
  return (
    <div
      className="inline-flex rounded-lg border border-gray-200 bg-gray-50 p-1"
      role="group"
      aria-label="기간 선택"
    >
      {RANGE_OPTIONS.map((option) => {
        const active = option.key === value;
        return (
          <button
            key={option.key}
            type="button"
            onClick={() => onChange(option.key)}
            aria-pressed={active}
            className={`rounded-md px-3 py-1.5 text-sm font-medium transition-colors ${
              active
                ? "bg-white text-blue-600 shadow-sm"
                : "text-gray-500 hover:text-gray-900"
            }`}
          >
            {option.label}
          </button>
        );
      })}
    </div>
  );
}
