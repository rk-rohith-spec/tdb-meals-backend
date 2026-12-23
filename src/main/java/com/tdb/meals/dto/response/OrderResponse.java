package com.tdb.meals.dto.response;

import com.tdb.meals.enums.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record OrderResponse(
        Long id,
        Long centreId,
        LocalDate serviceDate,
        String pilgrimName,
        String phone,
        String collectionHall,
        OrderStatus status,
        BigDecimal totalAmount,
        Instant createdAt,
        List<OrderLineResponse> lines
) {
}