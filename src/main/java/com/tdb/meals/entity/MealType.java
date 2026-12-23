package com.tdb.meals.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "meal_types")
public class MealType {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "centre_id", nullable = false)
    private Long centreId;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private boolean active;

    @Column(nullable = false)
    private boolean vegetarian;

    @Column(name = "daily_limit")
    private Integer dailyLimit;

    protected MealType() {
    }

    public MealType(Long centreId, String name, BigDecimal price, boolean active, Integer dailyLimit,
                    boolean vegetarian) {
        this.centreId = centreId;
        this.name = name;
        this.price = price;
        this.active = active;
        this.dailyLimit = dailyLimit;
        this.vegetarian = vegetarian;
    }

    public void update(String name, BigDecimal price, boolean active, Integer dailyLimit, boolean vegetarian) {
        this.name = name;
        this.price = price;
        this.active = active;
        this.dailyLimit = dailyLimit;
        this.vegetarian = vegetarian;
    }

    public Long getId() {
        return id;
    }

    public Long getCentreId() {
        return centreId;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public boolean isActive() {
        return active;
    }

    public boolean isVegetarian() {
        return vegetarian;
    }

    public Integer getDailyLimit() {
        return dailyLimit;
    }
}