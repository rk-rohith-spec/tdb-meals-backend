package com.tdb.meals.dto.request;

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
        @NotBlank @Size(min = 6, max = 32) @Pattern(regexp = "\\+?[0-9](?:[0-9() .-]*[0-9])") String phone,
        @NotBlank @Size(max = 150) String collectionHall,
        @NotEmpty @Size(max = 50) List<@NotNull @Valid OrderItemRequest> items
) {
}