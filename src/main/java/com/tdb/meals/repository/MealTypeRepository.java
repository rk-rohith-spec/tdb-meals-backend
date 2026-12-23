package com.tdb.meals.repository;

import com.tdb.meals.entity.MealType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface MealTypeRepository extends JpaRepository<MealType, Long> {

    List<MealType> findByCentreIdOrderByIdAsc(Long centreId);

    List<MealType> findByCentreIdAndIdIn(Long centreId, Collection<Long> ids);

    Optional<MealType> findByIdAndCentreId(Long id, Long centreId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select mealType from MealType mealType where mealType.id = :mealTypeId " +
            "and mealType.centreId = :centreId")
    Optional<MealType> findByIdAndCentreIdForUpdate(@Param("mealTypeId") Long mealTypeId,
                                                    @Param("centreId") Long centreId);
}