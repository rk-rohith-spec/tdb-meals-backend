package com.tdb.meals.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApiExceptionHandlerTest {

    @Test
    void returnsGenericErrorWithoutExposingUnexpectedExceptionDetails() {
        ApiExceptionHandler handler = new ApiExceptionHandler();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/orders");
        ResponseEntity<ApiError> response = handler.handleUnexpected(
                new IllegalStateException("sensitive database detail"), request);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        ApiError body = response.getBody();
        assertNotNull(body);
        assertEquals("Unexpected server error", body.message());
        assertFalse(body.message().contains("sensitive database detail"));
        assertEquals("/api/orders", body.path());
        assertTrue(body.validationErrors().isEmpty());
    }
}