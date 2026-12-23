package com.tdb.meals.repository;

import com.tdb.meals.entity.DailyMealUsage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;

public interface DailyMealUsageRepository extends JpaRepository<DailyMealUsage, Long> {

    boolean existsByCentreIdAndMealTypeIdAndServiceDate(Long centreId, Long mealTypeId, LocalDate serviceDate);

    @Modifying
    @Query(value = """
            INSERT INTO daily_meal_usage (centre_id, meal_type_id, service_date, limit_quantity, reserved_quantity)
            SELECT meal_type.centre_id, meal_type.id, :serviceDate, meal_type.daily_limit, 0
            FROM meal_types meal_type
            WHERE meal_type.id = :mealTypeId AND meal_type.centre_id = :centreId
              AND NOT EXISTS (
                  SELECT 1 FROM daily_meal_usage usage
                  WHERE usage.centre_id = meal_type.centre_id
                    AND usage.meal_type_id = meal_type.id
                    AND usage.service_date = :serviceDate
              )
            """, nativeQuery = true)
    int createIfMissing(@Param("centreId") Long centreId, @Param("mealTypeId") Long mealTypeId,
                        @Param("serviceDate") LocalDate serviceDate);

    @Modifying
    @Query(value = """
            UPDATE daily_meal_usage
            SET reserved_quantity = reserved_quantity + :quantity
            WHERE centre_id = :centreId
              AND meal_type_id = :mealTypeId
              AND service_date = :serviceDate
              AND (limit_quantity IS NULL OR reserved_quantity + :quantity <= limit_quantity)
            """, nativeQuery = true)
    int reserve(@Param("centreId") Long centreId, @Param("mealTypeId") Long mealTypeId,
                @Param("serviceDate") LocalDate serviceDate, @Param("quantity") int quantity);

    @Modifying
    @Query(value = """
            UPDATE daily_meal_usage
            SET reserved_quantity = reserved_quantity - :quantity
            WHERE centre_id = :centreId
              AND meal_type_id = :mealTypeId
              AND service_date = :serviceDate
              AND reserved_quantity >= :quantity
            """, nativeQuery = true)
    int release(@Param("centreId") Long centreId, @Param("mealTypeId") Long mealTypeId,
                @Param("serviceDate") LocalDate serviceDate, @Param("quantity") int quantity);
}