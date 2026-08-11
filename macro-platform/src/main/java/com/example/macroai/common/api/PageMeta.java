package com.example.macroai.common.api;

public class PageMeta {

    private final int page;
    private final int size;
    private final long totalCount;
    private final int totalPages;
    private final boolean hasNext;

    public PageMeta(int page, int size, long totalCount) {
        this.page = page;
        this.size = size;
        this.totalCount = totalCount;
        int safeSize = size <= 0 ? 1 : size;
        this.totalPages = (int) Math.ceil((double) totalCount / safeSize);
        this.hasNext = page < this.totalPages;
    }

    public int getPage() {
        return page;
    }

    public int getSize() {
        return size;
    }

    public long getTotalCount() {
        return totalCount;
    }

    public int getTotalPages() {
        return totalPages;
    }

    public boolean isHasNext() {
        return hasNext;
    }
}
