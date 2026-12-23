package com.tdb.meals.repository;

import com.tdb.meals.entity.MealType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface MealTypeRepository extends JpaRepository<MealType, Long> {

    List<MealType> findByCentreIdOrderByIdAsc(Long centreId);

    List<MealType> findByCentreIdAndIdIn(Long centreId, Collection<Long> ids);

    Optional<MealType> findByIdAndCentreId(Long id, Long centreId);
}