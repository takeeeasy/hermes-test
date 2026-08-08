package com.example.macroai.market_data.web.dto;

public record PageMeta(int page, int size, long totalCount, int totalPages, boolean hasNext) {

    public static PageMeta of(org.springframework.data.domain.Page<?> springPage) {
        return new PageMeta(
            springPage.getNumber() + 1,
            springPage.getSize(),
            springPage.getTotalElements(),
            springPage.getTotalPages(),
            springPage.hasNext());
    }
}
