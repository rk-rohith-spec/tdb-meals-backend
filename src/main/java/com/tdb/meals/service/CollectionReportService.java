package com.tdb.meals.service;

import com.tdb.meals.dto.response.CollectionReportResponse;
import com.tdb.meals.dto.response.MealTypeCollectionResponse;
import com.tdb.meals.enums.OrderStatus;
import com.tdb.meals.repository.MealOrderRepository;
import com.tdb.meals.repository.MealTypeCollectionProjection;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class CollectionReportService {

    private final MealOrderRepository mealOrderRepository;

    public CollectionReportService(MealOrderRepository mealOrderRepository) {
        this.mealOrderRepository = mealOrderRepository;
    }

    @Transactional(readOnly = true)
    public CollectionReportResponse dailyExpectedCollection(Long centreId, LocalDate serviceDate) {
        List<MealTypeCollectionResponse> mealTypes = mealOrderRepository
                .findExpectedCollectionByCentreAndDateAndStatus(centreId, serviceDate, OrderStatus.PLACED)
                .stream()
                .map(CollectionReportService::toResponse)
                .toList();
        BigDecimal expectedCollectionAmount = mealTypes.stream()
                .map(MealTypeCollectionResponse::expectedCollectionAmount)
                .reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
        return new CollectionReportResponse(centreId, serviceDate, expectedCollectionAmount, mealTypes);
    }

    private static MealTypeCollectionResponse toResponse(MealTypeCollectionProjection projection) {
        return new MealTypeCollectionResponse(projection.getMealTypeId(), projection.getMealTypeName(),
                projection.getQuantity(), projection.getExpectedCollectionAmount());
    }
}