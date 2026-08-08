package com.example.macroai.market_data.application;

import com.example.macroai.market_data.web.dto.PageMeta;

public record PagedResult<T>(T data, PageMeta meta) {
}
