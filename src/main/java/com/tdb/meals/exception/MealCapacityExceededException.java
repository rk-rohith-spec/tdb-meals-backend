package com.tdb.meals.exception;

public class MealCapacityExceededException extends RuntimeException {

    public MealCapacityExceededException(Long mealTypeId) {
        super("Daily capacity exceeded for meal type " + mealTypeId);
    }
}