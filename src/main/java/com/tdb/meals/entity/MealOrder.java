package com.tdb.meals.entity;

import com.tdb.meals.enums.OrderStatus;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "meal_orders")
public class MealOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "centre_id", nullable = false)
    private Long centreId;

    @Column(name = "service_date", nullable = false)
    private LocalDate serviceDate;

    @Column(name = "pilgrim_name", nullable = false, length = 150)
    private String pilgrimName;

    @Column(nullable = false, length = 32)
    private String phone;

    @Column(name = "collection_hall", nullable = false, length = 150)
    private String collectionHall;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private OrderStatus status = OrderStatus.PLACED;

    @Column(name = "total", nullable = false, precision = 22, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderLine> lines = new ArrayList<>();

    protected MealOrder() {
    }

    public MealOrder(Long centreId, LocalDate serviceDate, String pilgrimName, String phone,
                     String collectionHall, BigDecimal totalAmount) {
        this.centreId = centreId;
        this.serviceDate = serviceDate;
        this.pilgrimName = pilgrimName;
        this.phone = phone;
        this.collectionHall = collectionHall;
        this.totalAmount = totalAmount;
    }

    public void addLine(OrderLine line) {
        lines.add(line);
        line.setOrder(this);
    }

    public void cancel() {
        status = OrderStatus.CANCELLED;
    }

    @PrePersist
    void setCreatedAt() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public Long getCentreId() {
        return centreId;
    }

    public LocalDate getServiceDate() {
        return serviceDate;
    }

    public String getPilgrimName() {
        return pilgrimName;
    }

    public String getPhone() {
        return phone;
    }

    public String getCollectionHall() {
        return collectionHall;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public List<OrderLine> getLines() {
        return lines;
    }
}