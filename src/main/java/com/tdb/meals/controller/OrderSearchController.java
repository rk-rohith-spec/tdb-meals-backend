package com.tdb.meals.controller;

import com.tdb.meals.dto.response.OrderSearchResponse;
import com.tdb.meals.enums.OrderStatus;
import com.tdb.meals.service.OrderService;
import com.tdb.meals.util.PhoneNumberNormalizer;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@Validated
@RequestMapping("/api/centres/{centreId}/orders")
public class OrderSearchController {

    private final OrderService orderService;

    public OrderSearchController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public OrderSearchResponse search(@PathVariable @Positive Long centreId,
                                      @RequestParam @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                                      LocalDate date,
                                      @RequestParam(required = false) OrderStatus status,
                                      @RequestParam(required = false) @Size(max = 32)
                                      @Pattern(regexp = PhoneNumberNormalizer.INDIAN_MOBILE_PATTERN,
                                              message = "Phone must be a valid Indian mobile number") String phone,
                                      @RequestParam(defaultValue = "0") @Min(0) int page,
                                      @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return orderService.search(centreId, date, status, phone, page, size);
    }
}