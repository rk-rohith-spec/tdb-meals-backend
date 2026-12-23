package com.tdb.meals.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record OrderItemRequest(
        @NotNull @Positive Long mealTypeId,
        @NotNull @Positive Integer quantity
) {
}