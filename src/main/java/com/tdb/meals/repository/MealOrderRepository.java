package com.tdb.meals.repository;

import com.tdb.meals.entity.MealOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MealOrderRepository extends JpaRepository<MealOrder, Long>, JpaSpecificationExecutor<MealOrder> {

    @Query("select distinct mealOrder from MealOrder mealOrder " +
            "left join fetch mealOrder.lines lines " +
            "left join fetch lines.mealType where mealOrder.id = :id")
    Optional<MealOrder> findByIdWithLines(@Param("id") Long id);

    @Query("select distinct mealOrder from MealOrder mealOrder " +
            "left join fetch mealOrder.lines lines " +
            "left join fetch lines.mealType where mealOrder.id in :ids")
    List<MealOrder> findAllByIdInWithLines(@Param("ids") List<Long> ids);
}