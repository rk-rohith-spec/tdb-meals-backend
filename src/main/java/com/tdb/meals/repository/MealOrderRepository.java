package com.tdb.meals.repository;

import com.tdb.meals.entity.MealOrder;
import com.tdb.meals.enums.OrderStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MealOrderRepository extends JpaRepository<MealOrder, Long>, JpaSpecificationExecutor<MealOrder> {

    @Query("select distinct mealOrder from MealOrder mealOrder " +
            "left join fetch mealOrder.lines lines " +
            "left join fetch lines.mealType where mealOrder.id = :id")
    Optional<MealOrder> findByIdWithLines(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select mealOrder from MealOrder mealOrder where mealOrder.id = :id")
    Optional<MealOrder> findByIdForUpdate(@Param("id") Long id);

    @Query("select distinct mealOrder from MealOrder mealOrder " +
            "left join fetch mealOrder.lines lines " +
            "left join fetch lines.mealType where mealOrder.id in :ids")
    List<MealOrder> findAllByIdInWithLines(@Param("ids") List<Long> ids);

    @Query("""
            select line.mealType.id as mealTypeId,
                   line.mealTypeName as mealTypeName,
                   sum(line.quantity) as quantity,
                   sum(line.unitPrice * line.quantity) as expectedCollectionAmount
            from OrderLine line
            join line.order mealOrder
            where mealOrder.centreId = :centreId
              and mealOrder.serviceDate = :serviceDate
              and mealOrder.status = :status
            group by line.mealType.id, line.mealTypeName
            order by line.mealType.id, line.mealTypeName
            """)
    List<MealTypeCollectionProjection> findExpectedCollectionByCentreAndDateAndStatus(
            @Param("centreId") Long centreId, @Param("serviceDate") LocalDate serviceDate,
            @Param("status") OrderStatus status);
}