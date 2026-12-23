package com.tdb.meals.dto.request;

import com.tdb.meals.util.PhoneNumberNormalizer;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record CreateOrderRequest(
        @NotNull @Positive Long centreId,
        @NotNull LocalDate serviceDate,
        @NotBlank @Size(max = 150) String pilgrimName,
        @NotBlank @Size(max = 32) @Pattern(regexp = PhoneNumberNormalizer.INDIAN_MOBILE_PATTERN,
                message = "Phone must be a valid Indian mobile number") String phone,
        @NotBlank @Size(max = 150) String collectionHall,
        @NotEmpty @Size(max = 50) List<@NotNull @Valid OrderItemRequest> items
) {
}