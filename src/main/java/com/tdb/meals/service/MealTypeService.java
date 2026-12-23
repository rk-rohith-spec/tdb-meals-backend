package com.tdb.meals.service;

import com.tdb.meals.dto.request.MealTypeRequest;
import com.tdb.meals.dto.response.MealTypeResponse;
import com.tdb.meals.entity.MealType;
import com.tdb.meals.exception.ResourceNotFoundException;
import com.tdb.meals.repository.MealTypeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MealTypeService {

    private final MealTypeRepository mealTypeRepository;

    public MealTypeService(MealTypeRepository mealTypeRepository) {
        this.mealTypeRepository = mealTypeRepository;
    }

    @Transactional(readOnly = true)
    public List<MealTypeResponse> listByCentre(Long centreId) {
        return mealTypeRepository.findByCentreIdOrderByIdAsc(centreId).stream()
                .map(MealTypeService::toResponse)
                .toList();
    }

    @Transactional
    public MealTypeResponse create(Long centreId, MealTypeRequest request) {
        MealType mealType = new MealType(centreId, request.name().trim(), request.price(),
                request.active(), request.dailyLimit(), request.vegetarian());
        return toResponse(mealTypeRepository.save(mealType));
    }

    @Transactional
    public MealTypeResponse update(Long centreId, Long mealTypeId, MealTypeRequest request) {
        MealType mealType = mealTypeRepository.findByIdAndCentreId(mealTypeId, centreId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Meal type " + mealTypeId + " was not found for centre " + centreId));
        mealType.update(request.name().trim(), request.price(), request.active(), request.dailyLimit(),
                request.vegetarian());
        return toResponse(mealType);
    }

    private static MealTypeResponse toResponse(MealType mealType) {
        return new MealTypeResponse(mealType.getId(), mealType.getCentreId(), mealType.getName(),
                mealType.getPrice(), mealType.isActive(), mealType.getDailyLimit(), mealType.isVegetarian());
    }
}