package com.tdb.meals.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "daily_meal_usage")
public class DailyMealUsage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "centre_id", nullable = false)
    private Long centreId;

    @Column(name = "meal_type_id", nullable = false)
    private Long mealTypeId;

    @Column(name = "service_date", nullable = false)
    private LocalDate serviceDate;

    @Column(name = "limit_quantity")
    private Integer limitQuantity;

    @Column(name = "reserved_quantity", nullable = false)
    private Long reservedQuantity;

    protected DailyMealUsage() {
    }

    public Long getId() {
        return id;
    }

    public Long getCentreId() {
        return centreId;
    }

    public Long getMealTypeId() {
        return mealTypeId;
    }

    public LocalDate getServiceDate() {
        return serviceDate;
    }

    public Integer getLimitQuantity() {
        return limitQuantity;
    }

    public Long getReservedQuantity() {
        return reservedQuantity;
    }
}