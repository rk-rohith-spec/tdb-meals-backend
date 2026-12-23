package com.tdb.meals.dto.response;

import java.math.BigDecimal;

public record MealTypeCollectionResponse(
        Long mealTypeId,
        String mealTypeName,
        Long quantity,
        BigDecimal expectedCollectionAmount
) {
}