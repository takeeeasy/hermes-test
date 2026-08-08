import IndicatorCard from "./IndicatorCard";
import type { IndicatorGroup as IndicatorGroupType } from "@/lib/types";

type IndicatorGroupProps = {
  group: IndicatorGroupType;
};

export default function IndicatorGroup({ group }: IndicatorGroupProps) {
  return (
    <section>
      <h2 className="mb-3 text-lg font-semibold text-gray-900">
        {group.groupName}
      </h2>
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4">
        {group.indicators.map((indicator) => (
          <IndicatorCard key={indicator.code} indicator={indicator} />
        ))}
      </div>
    </section>
  );
}
