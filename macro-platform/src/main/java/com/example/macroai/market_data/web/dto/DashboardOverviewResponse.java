package com.example.macroai.market_data.web.dto;

import java.time.OffsetDateTime;
import java.util.List;

public record DashboardOverviewResponse(OffsetDateTime generatedAt, List<DashboardGroupResponse> groups) {
}
