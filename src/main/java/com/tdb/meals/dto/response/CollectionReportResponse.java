package com.tdb.meals.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record CollectionReportResponse(
        Long centreId,
        LocalDate serviceDate,
        BigDecimal expectedCollectionAmount,
        List<MealTypeCollectionResponse> mealTypes
) {
}