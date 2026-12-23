package com.tdb.meals.exception;

public class InactiveMealTypeException extends RuntimeException {

    public InactiveMealTypeException(String message) {
        super(message);
    }
}