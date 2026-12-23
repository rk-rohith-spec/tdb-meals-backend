package com.tdb.meals.dto.response;

import java.util.List;

public record OrderSearchResponse(
        List<OrderResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
}