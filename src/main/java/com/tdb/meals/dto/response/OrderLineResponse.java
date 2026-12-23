package com.tdb.meals.dto.response;

import java.math.BigDecimal;

public record OrderLineResponse(
        Long mealTypeId,
        String mealTypeName,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal
) {
}