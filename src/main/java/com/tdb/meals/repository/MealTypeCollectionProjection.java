package com.tdb.meals.repository;

import java.math.BigDecimal;

public interface MealTypeCollectionProjection {

    Long getMealTypeId();

    String getMealTypeName();

    Long getQuantity();

    BigDecimal getExpectedCollectionAmount();
}