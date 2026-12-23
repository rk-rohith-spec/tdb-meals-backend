package com.tdb.meals.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;

@Entity
@Table(name = "order_lines", uniqueConstraints = {
        @UniqueConstraint(name = "uq_order_lines_order_meal_type", columnNames = {"order_id", "meal_type_id"})
})
public class OrderLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private MealOrder order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "meal_type_id", nullable = false)
    private MealType mealType;

    @Column(name = "meal_type_name", nullable = false, length = 120)
    private String mealTypeName;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "unit_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    protected OrderLine() {
    }

    public OrderLine(MealType mealType, int quantity, BigDecimal unitPrice) {
        this.mealType = mealType;
        this.mealTypeName = mealType.getName();
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }

    void setOrder(MealOrder order) {
        this.order = order;
    }

    public Long getId() {
        return id;
    }

    public MealType getMealType() {
        return mealType;
    }

    public String getMealTypeName() {
        return mealTypeName;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public BigDecimal getLineTotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}