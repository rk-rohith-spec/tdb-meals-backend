package com.tdb.meals.service;

import com.tdb.meals.dto.request.CreateOrderRequest;
import com.tdb.meals.dto.request.OrderItemRequest;
import com.tdb.meals.dto.response.OrderLineResponse;
import com.tdb.meals.dto.response.OrderResponse;
import com.tdb.meals.dto.response.OrderSearchResponse;
import com.tdb.meals.entity.MealOrder;
import com.tdb.meals.entity.MealType;
import com.tdb.meals.entity.OrderLine;
import com.tdb.meals.enums.OrderStatus;
import com.tdb.meals.exception.InactiveMealTypeException;
import com.tdb.meals.exception.InvalidOrderException;
import com.tdb.meals.exception.ResourceNotFoundException;
import com.tdb.meals.repository.MealOrderRepository;
import com.tdb.meals.repository.MealTypeRepository;
import com.tdb.meals.util.PhoneNumberNormalizer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class OrderService {

    private final MealTypeRepository mealTypeRepository;
    private final MealOrderRepository mealOrderRepository;
    private final DailyMealCapacityService dailyMealCapacityService;

    public OrderService(MealTypeRepository mealTypeRepository, MealOrderRepository mealOrderRepository,
                        DailyMealCapacityService dailyMealCapacityService) {
        this.mealTypeRepository = mealTypeRepository;
        this.mealOrderRepository = mealOrderRepository;
        this.dailyMealCapacityService = dailyMealCapacityService;
    }

    @Transactional
    public OrderResponse create(CreateOrderRequest request) {
        Set<Long> mealTypeIds = new HashSet<>();
        for (OrderItemRequest item : request.items()) {
            if (!mealTypeIds.add(item.mealTypeId())) {
                throw new InvalidOrderException("A meal type may only appear once in an order");
            }
        }

        List<MealType> mealTypes = mealTypeRepository.findByCentreIdAndIdIn(request.centreId(), mealTypeIds);
        if (mealTypes.size() != mealTypeIds.size()) {
            throw new ResourceNotFoundException("One or more meal types were not found for the requested centre");
        }

        Map<Long, MealType> mealsById = new HashMap<>();
        mealTypes.forEach(mealType -> mealsById.put(mealType.getId(), mealType));

        BigDecimal total = BigDecimal.ZERO.setScale(2);
        for (OrderItemRequest item : request.items()) {
            MealType mealType = mealsById.get(item.mealTypeId());
            if (!mealType.isActive()) {
                throw new InactiveMealTypeException("Meal type " + mealType.getId() + " is inactive");
            }
            total = total.add(mealType.getPrice().multiply(BigDecimal.valueOf(item.quantity())));
        }

        Map<Long, Integer> quantitiesByMealId = new HashMap<>();
        request.items().forEach(item -> quantitiesByMealId.put(item.mealTypeId(), item.quantity()));
        mealTypes.stream()
                .sorted(Comparator.comparing(MealType::getId))
                .forEach(mealType -> dailyMealCapacityService.reserve(mealType, request.serviceDate(),
                        quantitiesByMealId.get(mealType.getId())));

        MealOrder order = new MealOrder(request.centreId(), request.serviceDate(), request.pilgrimName().trim(),
                PhoneNumberNormalizer.normalize(request.phone()), request.collectionHall().trim(), total);
        for (OrderItemRequest item : request.items()) {
            MealType mealType = mealsById.get(item.mealTypeId());
            order.addLine(new OrderLine(mealType, item.quantity(), mealType.getPrice()));
        }

        return toResponse(mealOrderRepository.save(order));
    }

    @Transactional(readOnly = true)
    public OrderResponse getById(Long orderId) {
        MealOrder order = mealOrderRepository.findByIdWithLines(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order " + orderId + " was not found"));
        return toResponse(order);
    }

    @Transactional
    public OrderResponse cancel(Long orderId) {
        MealOrder order = mealOrderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order " + orderId + " was not found"));
        if (order.getStatus() == OrderStatus.PLACED) {
            order.getLines().stream()
                    .sorted(Comparator.comparing(line -> line.getMealType().getId()))
                    .forEach(line -> dailyMealCapacityService.release(order.getCentreId(),
                            line.getMealType().getId(), order.getServiceDate(), line.getQuantity()));
            order.cancel();
        }
        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public OrderSearchResponse search(Long centreId, LocalDate serviceDate, OrderStatus status, String phone,
                                      int page, int size) {
        String normalizedPhone = phone == null || phone.isBlank() ? null : PhoneNumberNormalizer.normalize(phone);
        Specification<MealOrder> specification = (root, query, criteriaBuilder) -> criteriaBuilder.and(
                criteriaBuilder.equal(root.get("centreId"), centreId),
                criteriaBuilder.equal(root.get("serviceDate"), serviceDate),
                status == null ? criteriaBuilder.conjunction() : criteriaBuilder.equal(root.get("status"), status),
                normalizedPhone == null ? criteriaBuilder.conjunction()
                        : criteriaBuilder.equal(root.get("phone"), normalizedPhone));

        PageRequest pageRequest = PageRequest.of(page, size,
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        Page<MealOrder> orderPage = mealOrderRepository.findAll(specification, pageRequest);
        List<OrderResponse> content = List.of();
        if (orderPage.hasContent()) {
            List<Long> orderIds = orderPage.getContent().stream().map(MealOrder::getId).toList();
            Map<Long, MealOrder> ordersWithLines = new HashMap<>();
            mealOrderRepository.findAllByIdInWithLines(orderIds)
                    .forEach(order -> ordersWithLines.put(order.getId(), order));
            content = orderPage.getContent().stream()
                    .map(order -> toResponse(ordersWithLines.get(order.getId())))
                    .toList();
        }

        return new OrderSearchResponse(content, orderPage.getNumber(), orderPage.getSize(),
                orderPage.getTotalElements(), orderPage.getTotalPages(), orderPage.isFirst(), orderPage.isLast());
    }

    private static OrderResponse toResponse(MealOrder order) {
        List<OrderLineResponse> lines = order.getLines().stream()
                .map(line -> new OrderLineResponse(line.getMealType().getId(), line.getMealTypeName(),
                        line.getQuantity(), line.getUnitPrice(), line.getLineTotal()))
                .toList();
        return new OrderResponse(order.getId(), order.getCentreId(), order.getServiceDate(), order.getPilgrimName(),
                order.getPhone(), order.getCollectionHall(), order.getStatus(), order.getTotalAmount(),
                order.getCreatedAt(), lines);
    }
}