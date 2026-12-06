package com.splitwise.dto.response;

import java.util.List;
import java.util.Map;

public record ListResponse<T>(
        SortInfo sort,
        FilterInfo filters,
        int statusCode,
        List<T> data,
        Metadata meta
) {
    public record SortInfo(List<String> supported, String field, String direction) {
    }

    public record FilterInfo(List<String> supported, Map<String, String> applied) {
    }

    public record Metadata(long totalElements, int page, int size, int totalPages) {
    }
}
