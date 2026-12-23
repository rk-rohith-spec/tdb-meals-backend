package com.tdb.meals.controller;

import com.tdb.meals.dto.response.CollectionReportResponse;
import com.tdb.meals.service.CollectionReportService;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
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
@RequestMapping("/api/centres/{centreId}/reports")
public class CollectionReportController {

    private final CollectionReportService collectionReportService;

    public CollectionReportController(CollectionReportService collectionReportService) {
        this.collectionReportService = collectionReportService;
    }

    @GetMapping("/daily-collection")
    public CollectionReportResponse dailyExpectedCollection(
            @PathVariable @Positive Long centreId,
            @RequestParam @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return collectionReportService.dailyExpectedCollection(centreId, date);
    }
}