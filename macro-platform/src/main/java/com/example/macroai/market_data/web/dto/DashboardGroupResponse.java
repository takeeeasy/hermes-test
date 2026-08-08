package com.example.macroai.market_data.web.dto;

import java.util.List;

public record DashboardGroupResponse(
    String groupCode,
    String groupName,
    List<DashboardIndicatorResponse> indicators
) {
}
