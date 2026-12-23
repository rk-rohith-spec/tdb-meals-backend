package com.tdb.meals.service;

import com.tdb.meals.entity.MealType;
import com.tdb.meals.exception.MealCapacityExceededException;
import com.tdb.meals.exception.ResourceNotFoundException;
import com.tdb.meals.repository.DailyMealUsageRepository;
import com.tdb.meals.repository.MealTypeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
public class DailyMealCapacityService {

    private final DailyMealUsageRepository dailyMealUsageRepository;
    private final MealTypeRepository mealTypeRepository;

    public DailyMealCapacityService(DailyMealUsageRepository dailyMealUsageRepository,
                                    MealTypeRepository mealTypeRepository) {
        this.dailyMealUsageRepository = dailyMealUsageRepository;
        this.mealTypeRepository = mealTypeRepository;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void reserve(MealType mealType, LocalDate serviceDate, int quantity) {
        Long centreId = mealType.getCentreId();
        Long mealTypeId = mealType.getId();
        if (!dailyMealUsageRepository.existsByCentreIdAndMealTypeIdAndServiceDate(
                centreId, mealTypeId, serviceDate)) {
            mealTypeRepository.findByIdAndCentreIdForUpdate(mealTypeId, centreId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Meal type " + mealTypeId + " was not found for centre " + centreId));
            dailyMealUsageRepository.createIfMissing(centreId, mealTypeId, serviceDate);
        }

        if (dailyMealUsageRepository.reserve(centreId, mealTypeId, serviceDate, quantity) == 0) {
            throw new MealCapacityExceededException(mealTypeId);
        }
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void release(Long centreId, Long mealTypeId, LocalDate serviceDate, int quantity) {
        if (dailyMealUsageRepository.release(centreId, mealTypeId, serviceDate, quantity) != 1) {
            throw new IllegalStateException("Daily meal capacity reservation could not be released");
        }
    }
}