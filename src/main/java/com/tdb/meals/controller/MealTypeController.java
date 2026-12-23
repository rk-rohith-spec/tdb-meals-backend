package com.tdb.meals.controller;

import com.tdb.meals.dto.request.MealTypeRequest;
import com.tdb.meals.dto.response.MealTypeResponse;
import com.tdb.meals.service.MealTypeService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/centres/{centreId}/meal-types")
public class MealTypeController {

    private final MealTypeService mealTypeService;

    public MealTypeController(MealTypeService mealTypeService) {
        this.mealTypeService = mealTypeService;
    }

    @GetMapping
    public List<MealTypeResponse> list(@PathVariable @Positive Long centreId) {
        return mealTypeService.listByCentre(centreId);
    }

    @PostMapping
    public ResponseEntity<MealTypeResponse> create(@PathVariable @Positive Long centreId,
                                                   @Valid @RequestBody MealTypeRequest request) {
        MealTypeResponse response = mealTypeService.create(centreId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{mealTypeId}")
                .buildAndExpand(response.id())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    @PutMapping("/{mealTypeId}")
    public MealTypeResponse update(@PathVariable @Positive Long centreId,
                                   @PathVariable @Positive Long mealTypeId,
                                   @Valid @RequestBody MealTypeRequest request) {
        return mealTypeService.update(centreId, mealTypeId, request);
    }
}
