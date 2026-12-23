package com.tdb.meals.dto.response;

import java.math.BigDecimal;

public record MealTypeResponse(
        Long id,
        Long centreId,
        String name,
        BigDecimal price,
        boolean active,
        Integer dailyLimit,
        boolean vegetarian
) {
}