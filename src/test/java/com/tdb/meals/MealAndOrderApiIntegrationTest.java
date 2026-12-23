package com.tdb.meals;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tdb.meals.dto.request.CreateOrderRequest;
import com.tdb.meals.dto.request.MealTypeRequest;
import com.tdb.meals.dto.request.OrderItemRequest;
import com.tdb.meals.enums.OrderStatus;
import com.tdb.meals.repository.MealOrderRepository;
import com.tdb.meals.repository.MealTypeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import static org.hamcrest.Matchers.hasKey;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class MealAndOrderApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private MealTypeRepository mealTypeRepository;

    @Autowired
    private MealOrderRepository mealOrderRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void clearData() {
        jdbcTemplate.update("DELETE FROM daily_meal_usage");
        mealOrderRepository.deleteAll();
        mealTypeRepository.deleteAll();
    }

    @Test
    void createsListsAndUpdatesCentreMealTypes() throws Exception {
        long mealTypeId = createMealType(42, "Breakfast", new BigDecimal("40.00"), true, null);

        mockMvc.perform(get("/api/centres/42/meal-types"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(mealTypeId))
                .andExpect(jsonPath("$[0].name").value("Breakfast"))
                .andExpect(jsonPath("$[0].active").value(true))
                .andExpect(jsonPath("$[0].vegetarian").value(true));

        MealTypeRequest update = new MealTypeRequest("Breakfast Special", new BigDecimal("45.00"), false, 25, true);
        mockMvc.perform(put("/api/centres/42/meal-types/{mealTypeId}", mealTypeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Breakfast Special"))
                .andExpect(jsonPath("$.price").value(45.0))
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.dailyLimit").value(25))
                .andExpect(jsonPath("$.vegetarian").value(true));

        mockMvc.perform(get("/api/centres/43/meal-types"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        mockMvc.perform(put("/api/centres/43/meal-types/{mealTypeId}", mealTypeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.validationErrors").isEmpty());
    }

    @Test
    void rejectsNonVegetarianAndUnclassifiedMealTypes() throws Exception {
        mockMvc.perform(post("/api/centres/42/meal-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Non-vegetarian meal","price":100.00,"active":true,"vegetarian":false}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.validationErrors.request").value("One or more request parameters are invalid"));

        mockMvc.perform(post("/api/centres/42/meal-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Unclassified meal","price":100.00,"active":true}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.request").value("One or more request parameters are invalid"));

        long mealTypeId = createMealType(42, "Breakfast", new BigDecimal("40.00"), true, null);
        mockMvc.perform(put("/api/centres/42/meal-types/{mealTypeId}", mealTypeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Non-vegetarian meal","price":100.00,"active":true,"vegetarian":false}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.request").value("One or more request parameters are invalid"));
    }

    @Test
    void databaseConstraintRejectsNonVegetarianMealTypes() {
        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update("""
                INSERT INTO meal_types (centre_id, name, price, active, vegetarian)
                VALUES (42, 'Non-vegetarian meal', 100.00, TRUE, FALSE)
                """));
    }

    @Test
    void createsAndRetrievesOrderUsingServerCalculatedTotalAndPriceSnapshots() throws Exception {
        long lunchId = createMealType(42, "Veg Lunch Thali", new BigDecimal("760.00"), true, null);
        long breakfastId = createMealType(42, "Breakfast", new BigDecimal("40.00"), true, null);
        CreateOrderRequest request = new CreateOrderRequest(42L, LocalDate.of(2026, 12, 23),
                "A Pilgrim", "+91 98765-43210", "Main Dining Hall",
                List.of(new OrderItemRequest(lunchId, 2), new OrderItemRequest(breakfastId, 1)));

        MvcResult result = mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalAmount").value(1560.0))
                .andExpect(jsonPath("$.phone").value("+919876543210"))
                .andExpect(jsonPath("$.lines[0].unitPrice").value(760.0))
                .andExpect(jsonPath("$.lines[0].lineTotal").value(1520.0))
                .andReturn();

        JsonNode created = objectMapper.readTree(result.getResponse().getContentAsString());
        long orderId = created.get("id").asLong();
        MealTypeRequest updatedLunch = new MealTypeRequest("Updated Thali", new BigDecimal("999.00"), true, null,
                true);
        mockMvc.perform(put("/api/centres/42/meal-types/{mealTypeId}", lunchId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatedLunch)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/orders/{orderId}", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(orderId))
                .andExpect(jsonPath("$.serviceDate").value("2026-12-23"))
                .andExpect(jsonPath("$.status").value("PLACED"))
                .andExpect(jsonPath("$.totalAmount").value(1560.0))
                .andExpect(jsonPath("$.lines[0].mealTypeName").value("Veg Lunch Thali"))
                .andExpect(jsonPath("$.lines[0].unitPrice").value(760.0))
                .andExpect(jsonPath("$.lines.length()").value(2));
    }

    @Test
    void rejectsInactiveMealTypesWithTheSharedErrorShape() throws Exception {
        long inactiveMealId = createMealType(42, "Seasonal Meal", new BigDecimal("100.00"), false, null);
        CreateOrderRequest request = validOrder(42, inactiveMealId);

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.error").value("Unprocessable Entity"))
                .andExpect(jsonPath("$.message").value("Meal type " + inactiveMealId + " is inactive"))
                .andExpect(jsonPath("$.path").value("/api/orders"))
                .andExpect(jsonPath("$.validationErrors").isEmpty());
    }

    @Test
    void rejectsInvalidOrderInputWithFieldDetails() throws Exception {
        CreateOrderRequest invalidRequest = new CreateOrderRequest(42L, LocalDate.of(2026, 12, 23),
                "", "bad-phone", "", List.of());

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Request validation failed"))
                .andExpect(jsonPath("$.path").value("/api/orders"))
                .andExpect(jsonPath("$.validationErrors", hasKey("pilgrimName")))
                .andExpect(jsonPath("$.validationErrors", hasKey("phone")))
                .andExpect(jsonPath("$.validationErrors", hasKey("items")));
    }

    @Test
    void acceptsFormattedIndianNumbersAndNormalizesThemToE164() throws Exception {
        long mealTypeId = createMealType(42, "Breakfast", new BigDecimal("40.00"), true, null);
        LocalDate serviceDate = LocalDate.of(2026, 12, 23);
        CreateOrderRequest request = new CreateOrderRequest(42L, serviceDate, "A Pilgrim", "98765-43210",
                "Main Dining Hall", List.of(new OrderItemRequest(mealTypeId, 1)));

        MvcResult result = mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.phone").value("+919876543210"))
                .andReturn();
        long orderId = objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/centres/42/orders")
                        .param("date", serviceDate.toString())
                        .param("phone", "+91 (98765) 43210"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(orderId));

        CreateOrderRequest invalidRequest = new CreateOrderRequest(42L, serviceDate, "A Pilgrim", "1234567890",
                "Main Dining Hall", List.of(new OrderItemRequest(mealTypeId, 1)));
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors", hasKey("phone")));

        mockMvc.perform(get("/api/centres/42/orders")
                        .param("date", serviceDate.toString())
                        .param("phone", "+1 98765-43210"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors").exists());
    }

    @Test
    void mapsUnsupportedMethodToSharedMethodNotAllowedError() throws Exception {
        mockMvc.perform(put("/api/centres/42/meal-types"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.error").value("Method Not Allowed"))
                .andExpect(jsonPath("$.path").value("/api/centres/42/meal-types"));
    }

    @Test
    void mapsUnsupportedMediaTypeToSharedError() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("not-json"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415))
                .andExpect(jsonPath("$.error").value("Unsupported Media Type"))
                .andExpect(jsonPath("$.path").value("/api/orders"));
    }

    @Test
    void returnsBodylessNotAcceptableWhenJsonIsRejected() throws Exception {
        mockMvc.perform(get("/api/centres/42/meal-types").accept(MediaType.APPLICATION_XML))
                .andExpect(status().isNotAcceptable())
                .andExpect(content().string(""));
    }

    @Test
    void mapsUnmappedRouteToSharedNotFoundError() throws Exception {
        mockMvc.perform(get("/api/does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.path").value("/api/does-not-exist"));
    }

    @Test
    void rejectsMealTypesFromAnotherCentre() throws Exception {
        long mealTypeId = createMealType(43, "Other Centre Meal", new BigDecimal("100.00"), true, null);

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validOrder(42, mealTypeId))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.validationErrors").isEmpty());
    }

    @Test
    void rejectsDuplicateMealTypesInOneOrder() throws Exception {
        long mealTypeId = createMealType(42, "Breakfast", new BigDecimal("40.00"), true, null);
        CreateOrderRequest request = new CreateOrderRequest(42L, LocalDate.of(2026, 12, 23),
                "A Pilgrim", "9876543210", "Main Dining Hall",
                List.of(new OrderItemRequest(mealTypeId, 1), new OrderItemRequest(mealTypeId, 2)));

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("A meal type may only appear once in an order"))
                .andExpect(jsonPath("$.validationErrors").isEmpty());
    }

    @Test
    void returnsSharedErrorShapeForMissingOrder() throws Exception {
        mockMvc.perform(get("/api/orders/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.path").value("/api/orders/999999"))
                .andExpect(jsonPath("$.validationErrors").isEmpty());
    }

    @Test
    void returnsSharedErrorShapeForMalformedJson() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Malformed request body"))
                .andExpect(jsonPath("$.path").value("/api/orders"))
                .andExpect(jsonPath("$.validationErrors").isEmpty());
    }

    @Test
    void persistsOrderTotalsAtTheMaximumAcceptedPriceAndQuantity() throws Exception {
        BigDecimal unitPrice = new BigDecimal("99999999.99");
        BigDecimal expectedTotal = unitPrice.multiply(BigDecimal.valueOf(Integer.MAX_VALUE));
        long mealTypeId = createMealType(42, "High Value Meal", unitPrice, true, null);
        CreateOrderRequest request = new CreateOrderRequest(42L, LocalDate.of(2026, 12, 23),
                "A Pilgrim", "9876543210", "Main Dining Hall",
                List.of(new OrderItemRequest(mealTypeId, Integer.MAX_VALUE)));

        MvcResult createdResult = mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();
        long orderId = objectMapper.readTree(createdResult.getResponse().getContentAsString())
                .get("id").asLong();

        MvcResult retrievedResult = mockMvc.perform(get("/api/orders/{orderId}", orderId))
                .andExpect(status().isOk())
                .andReturn();

        String responseBody = retrievedResult.getResponse().getContentAsString();
        assertTrue(responseBody.contains("\"totalAmount\":" + expectedTotal.toPlainString()));
        assertEquals(expectedTotal, mealOrderRepository.findById(orderId).orElseThrow().getTotalAmount());
    }

    @Test
    void searchesOrdersByCentreDateStatusAndExactNormalizedPhone() throws Exception {
        long mealTypeId = createMealType(42, "Breakfast", new BigDecimal("40.00"), true, null);
        LocalDate serviceDate = LocalDate.of(2026, 12, 23);
        long matchingOrderId = createOrder(42, serviceDate, "+91 98765-43210", mealTypeId);
        createOrder(42, serviceDate, "+91 98765-43211", mealTypeId);
        createOrder(42, serviceDate.minusDays(1), "+91 98765-43210", mealTypeId);
        long otherCentreMealTypeId = createMealType(43, "Breakfast", new BigDecimal("40.00"), true, null);
        createOrder(43, serviceDate, "+91 98765-43210", otherCentreMealTypeId);
        long cancelledOrderId = createOrder(42, serviceDate, "+91 98765-43210", mealTypeId);
        jdbcTemplate.update("UPDATE meal_orders SET status = 'CANCELLED' WHERE id = ?", cancelledOrderId);

        mockMvc.perform(get("/api/centres/42/orders")
                        .param("date", serviceDate.toString())
                        .param("status", "PLACED")
                        .param("phone", "+91 (98765) 43210"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(matchingOrderId))
                .andExpect(jsonPath("$.content[0].phone").value("+919876543210"))
                .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(get("/api/centres/42/orders")
                        .param("date", serviceDate.toString())
                        .param("status", "CANCELLED")
                        .param("phone", "+919876543210"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(cancelledOrderId));
    }

    @Test
    void returnsDeterministicAdjacentPagesWithoutGapsOrDuplicates() throws Exception {
        long mealTypeId = createMealType(42, "Breakfast", new BigDecimal("40.00"), true, null);
        LocalDate serviceDate = LocalDate.of(2026, 12, 23);
        List<Long> insertedIds = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            long orderId = createOrder(42, serviceDate, "9876543210", mealTypeId);
            insertedIds.add(orderId);
            jdbcTemplate.update("UPDATE meal_orders SET created_at = "
                    + "TIMESTAMP WITH TIME ZONE '2026-12-23 09:00:00+00:00' WHERE id = ?", orderId);
        }

        List<Long> actualIds = new ArrayList<>();
        for (int page = 0; page < 3; page++) {
            MvcResult result = mockMvc.perform(get("/api/centres/42/orders")
                            .param("date", serviceDate.toString())
                            .param("page", String.valueOf(page))
                            .param("size", "2"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.page").value(page))
                    .andExpect(jsonPath("$.size").value(2))
                    .andExpect(jsonPath("$.totalElements").value(5))
                    .andExpect(jsonPath("$.totalPages").value(3))
                    .andReturn();
            JsonNode content = objectMapper.readTree(result.getResponse().getContentAsString()).get("content");
            for (JsonNode order : content) {
                actualIds.add(order.get("id").asLong());
            }
        }

        List<Long> expectedIds = new ArrayList<>(insertedIds);
        Collections.reverse(expectedIds);
        assertEquals(expectedIds, actualIds);
    }

    @Test
    void rejectsInvalidOrderSearchParametersWithSharedErrorShape() throws Exception {
        mockMvc.perform(get("/api/centres/42/orders").param("date", "not-a-date"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/api/centres/42/orders"));

        mockMvc.perform(get("/api/centres/42/orders")
                        .param("date", "2026-12-23")
                        .param("status", "UNKNOWN"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/api/centres/42/orders"));

        mockMvc.perform(get("/api/centres/42/orders")
                        .param("date", "2026-12-23")
                        .param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/api/centres/42/orders"));

        mockMvc.perform(get("/api/centres/42/orders"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.validationErrors.date").value("This parameter is required"));
    }

    @Test
    void enforcesDailyLimitAndAllowsRemainingCapacity() throws Exception {
        long mealTypeId = createMealType(42, "Breakfast", new BigDecimal("40.00"), true, 5);
        LocalDate serviceDate = LocalDate.of(2026, 12, 23);

        createOrder(42, serviceDate, "9876543210", mealTypeId, 4);

        CreateOrderRequest overLimitRequest = new CreateOrderRequest(42L, serviceDate, "A Pilgrim",
                "9876543211", "Main Dining Hall", List.of(new OrderItemRequest(mealTypeId, 2)));
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(overLimitRequest)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        createOrder(42, serviceDate, "9876543212", mealTypeId, 1);

        assertEquals(5L, jdbcTemplate.queryForObject("""
                SELECT reserved_quantity FROM daily_meal_usage
                WHERE centre_id = ? AND meal_type_id = ? AND service_date = ?
                """, Long.class, 42L, mealTypeId, serviceDate));
        assertEquals(2L, mealOrderRepository.count());
    }

    @Test
    void rollsBackEarlierMealReservationsWhenAnotherMealIsAtCapacity() throws Exception {
        long availableMealId = createMealType(42, "Breakfast", new BigDecimal("40.00"), true, 5);
        long fullMealId = createMealType(42, "Lunch", new BigDecimal("760.00"), true, 1);
        LocalDate serviceDate = LocalDate.of(2026, 12, 23);
        createOrder(42, serviceDate, "9876543210", fullMealId);

        CreateOrderRequest request = new CreateOrderRequest(42L, serviceDate, "A Pilgrim", "9876543211",
                "Main Dining Hall", List.of(new OrderItemRequest(availableMealId, 2),
                new OrderItemRequest(fullMealId, 1)));
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());

        assertEquals(0L, jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM daily_meal_usage
                WHERE centre_id = ? AND meal_type_id = ? AND service_date = ?
                """, Long.class, 42L, availableMealId, serviceDate));
        assertEquals(1L, mealOrderRepository.count());
    }

    @Test
    void snapshotsDailyLimitWhenUsageIsFirstInitialized() throws Exception {
        long mealTypeId = createMealType(42, "Breakfast", new BigDecimal("40.00"), true, 5);
        LocalDate serviceDate = LocalDate.of(2026, 12, 23);
        createOrder(42, serviceDate, "9876543210", mealTypeId, 4);

        MealTypeRequest updatedMeal = new MealTypeRequest("Breakfast", new BigDecimal("40.00"), true, 10, true);
        mockMvc.perform(put("/api/centres/42/meal-types/{mealTypeId}", mealTypeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatedMeal)))
                .andExpect(status().isOk());

        CreateOrderRequest existingDateRequest = new CreateOrderRequest(42L, serviceDate, "A Pilgrim",
                "9876543211", "Main Dining Hall", List.of(new OrderItemRequest(mealTypeId, 2)));
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(existingDateRequest)))
                .andExpect(status().isConflict());

        createOrder(42, serviceDate.plusDays(1), "9876543212", mealTypeId, 10);

        assertEquals(5, jdbcTemplate.queryForObject("""
                SELECT limit_quantity FROM daily_meal_usage
                WHERE centre_id = ? AND meal_type_id = ? AND service_date = ?
                """, Integer.class, 42L, mealTypeId, serviceDate));
        assertEquals(10, jdbcTemplate.queryForObject("""
                SELECT limit_quantity FROM daily_meal_usage
                WHERE centre_id = ? AND meal_type_id = ? AND service_date = ?
                """, Integer.class, 42L, mealTypeId, serviceDate.plusDays(1)));
    }

    @Test
    void limitsTwentyConcurrentOrdersToFiveReservations() throws Exception {
        long mealTypeId = createMealType(42, "Breakfast", new BigDecimal("40.00"), true, 5);
        LocalDate serviceDate = LocalDate.of(2026, 12, 23);
        CreateOrderRequest request = new CreateOrderRequest(42L, serviceDate, "A Pilgrim", "9876543210",
                "Main Dining Hall", List.of(new OrderItemRequest(mealTypeId, 1)));
        String requestBody = objectMapper.writeValueAsString(request);
        int requestCount = 20;
        ExecutorService executor = Executors.newFixedThreadPool(requestCount);
        CountDownLatch ready = new CountDownLatch(requestCount);
        CountDownLatch start = new CountDownLatch(1);

        try {
            List<Future<Integer>> responses = IntStream.range(0, requestCount)
                    .mapToObj(index -> executor.submit(() -> {
                        ready.countDown();
                        if (!start.await(10, TimeUnit.SECONDS)) {
                            throw new IllegalStateException("Timed out waiting to start concurrent requests");
                        }
                        return mockMvc.perform(post("/api/orders")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(requestBody))
                                .andReturn().getResponse().getStatus();
                    }))
                    .toList();

            assertTrue(ready.await(10, TimeUnit.SECONDS), "All requests should be ready before starting");
            start.countDown();

            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> response : responses) {
                statuses.add(response.get(30, TimeUnit.SECONDS));
            }

            assertEquals(requestCount, statuses.size());
            assertEquals(5L, statuses.stream().filter(statusCode -> statusCode == 201).count());
            assertEquals(15L, statuses.stream().filter(statusCode -> statusCode == 409).count());
        } finally {
            start.countDown();
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS), "Request workers should terminate");
        }

        assertEquals(5L, mealOrderRepository.count());
        assertEquals(5L, jdbcTemplate.queryForObject("""
                SELECT reserved_quantity FROM daily_meal_usage
                WHERE centre_id = ? AND meal_type_id = ? AND service_date = ?
                """, Long.class, 42L, mealTypeId, serviceDate));
    }

    @Test
    void cancelsOrderOnceAndReleasesCapacity() throws Exception {
        long mealTypeId = createMealType(42, "Breakfast", new BigDecimal("40.00"), true, 2);
        LocalDate serviceDate = LocalDate.of(2026, 12, 23);
        long orderId = createOrder(42, serviceDate, "9876543210", mealTypeId, 2);

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<Integer>> responses = IntStream.range(0, 2)
                    .mapToObj(index -> executor.submit(() -> {
                        ready.countDown();
                        if (!start.await(10, TimeUnit.SECONDS)) {
                            throw new IllegalStateException("Timed out waiting to start concurrent cancellations");
                        }
                        return mockMvc.perform(post("/api/orders/{orderId}/cancel", orderId))
                                .andReturn().getResponse().getStatus();
                    }))
                    .toList();

            assertTrue(ready.await(10, TimeUnit.SECONDS), "Both cancellation requests should be ready");
            start.countDown();
            for (Future<Integer> response : responses) {
                assertEquals(200, response.get(30, TimeUnit.SECONDS));
            }
        } finally {
            start.countDown();
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS), "Cancellation workers should terminate");
        }

        mockMvc.perform(get("/api/orders/{orderId}", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(orderId))
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        assertEquals(0L, jdbcTemplate.queryForObject("""
                SELECT reserved_quantity FROM daily_meal_usage
                WHERE centre_id = ? AND meal_type_id = ? AND service_date = ?
                """, Long.class, 42L, mealTypeId, serviceDate));
        createOrder(42, serviceDate, "9876543211", mealTypeId, 2);
        assertEquals(2L, mealOrderRepository.count());
        assertEquals(2L, jdbcTemplate.queryForObject("""
                SELECT reserved_quantity FROM daily_meal_usage
                WHERE centre_id = ? AND meal_type_id = ? AND service_date = ?
                """, Long.class, 42L, mealTypeId, serviceDate));
    }

    @Test
    void dailyCollectionReportExcludesCancelledOrdersAndUsesSavedPrices() throws Exception {
        long breakfastId = createMealType(42, "Breakfast", new BigDecimal("40.25"), true, null);
        long lunchId = createMealType(42, "Veg Lunch Thali", new BigDecimal("760.75"), true, null);
        LocalDate serviceDate = LocalDate.of(2026, 12, 23);
        long collectedOrderId = createOrder(42, serviceDate, "9876543210", breakfastId, 2);
        CreateOrderRequest mixedOrder = new CreateOrderRequest(42L, serviceDate, "A Pilgrim", "9876543211",
                "Main Dining Hall", List.of(new OrderItemRequest(breakfastId, 1),
                new OrderItemRequest(lunchId, 1)));
        MvcResult mixedOrderResult = mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(mixedOrder)))
                .andExpect(status().isCreated())
                .andReturn();
        long cancelledOrderId = objectMapper.readTree(mixedOrderResult.getResponse().getContentAsString())
                .get("id").asLong();
        mockMvc.perform(post("/api/orders/{orderId}/cancel", cancelledOrderId))
                .andExpect(status().isOk());
        createOrder(42, serviceDate, "9876543212", lunchId);

        mockMvc.perform(put("/api/centres/42/meal-types/{mealTypeId}", breakfastId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new MealTypeRequest("Updated Breakfast", new BigDecimal("50.00"), true, null, true))))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/centres/42/meal-types/{mealTypeId}", lunchId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new MealTypeRequest("Updated Veg Lunch Thali", new BigDecimal("900.00"), true,
                                        null, true))))
                .andExpect(status().isOk());

        MvcResult reportResult = mockMvc.perform(get("/api/centres/42/reports/daily-collection")
                        .param("date", serviceDate.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.centreId").value(42))
                .andExpect(jsonPath("$.serviceDate").value(serviceDate.toString()))
                .andExpect(jsonPath("$.expectedCollectionAmount").value(841.25))
                .andExpect(jsonPath("$.mealTypes.length()").value(2))
                .andExpect(jsonPath("$.mealTypes[0].mealTypeId").value(breakfastId))
                .andExpect(jsonPath("$.mealTypes[0].mealTypeName").value("Breakfast"))
                .andExpect(jsonPath("$.mealTypes[0].quantity").value(2))
                .andExpect(jsonPath("$.mealTypes[0].expectedCollectionAmount").value(80.5))
                .andExpect(jsonPath("$.mealTypes[1].mealTypeId").value(lunchId))
                .andExpect(jsonPath("$.mealTypes[1].mealTypeName").value("Veg Lunch Thali"))
                .andExpect(jsonPath("$.mealTypes[1].quantity").value(1))
                .andExpect(jsonPath("$.mealTypes[1].expectedCollectionAmount").value(760.75))
                .andReturn();

        JsonNode report = objectMapper.readTree(reportResult.getResponse().getContentAsString());
        BigDecimal mealTotals = BigDecimal.ZERO;
        for (JsonNode mealType : report.get("mealTypes")) {
            mealTotals = mealTotals.add(mealType.get("expectedCollectionAmount").decimalValue());
        }
        assertEquals(0, new BigDecimal("841.25").compareTo(mealTotals));
        assertEquals(OrderStatus.PLACED, mealOrderRepository.findById(collectedOrderId).orElseThrow().getStatus());
    }

    @Test
    void dailyExpectedCollectionSeparatesMealNameSnapshotsAfterRename() throws Exception {
        long mealTypeId = createMealType(42, "Breakfast", new BigDecimal("40.00"), true, null);
        LocalDate serviceDate = LocalDate.of(2026, 12, 23);
        createOrder(42, serviceDate, "9876543210", mealTypeId);

        MealTypeRequest renamedMeal = new MealTypeRequest("Morning Meal", new BigDecimal("50.00"), true, null,
                true);
        mockMvc.perform(put("/api/centres/42/meal-types/{mealTypeId}", mealTypeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(renamedMeal)))
                .andExpect(status().isOk());
        createOrder(42, serviceDate, "9876543211", mealTypeId);

        mockMvc.perform(get("/api/centres/42/reports/daily-collection")
                        .param("date", serviceDate.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expectedCollectionAmount").value(90.0))
                .andExpect(jsonPath("$.mealTypes.length()").value(2))
                .andExpect(jsonPath("$.mealTypes[0].mealTypeId").value(mealTypeId))
                .andExpect(jsonPath("$.mealTypes[0].mealTypeName").value("Breakfast"))
                .andExpect(jsonPath("$.mealTypes[0].expectedCollectionAmount").value(40.0))
                .andExpect(jsonPath("$.mealTypes[1].mealTypeId").value(mealTypeId))
                .andExpect(jsonPath("$.mealTypes[1].mealTypeName").value("Morning Meal"))
                .andExpect(jsonPath("$.mealTypes[1].expectedCollectionAmount").value(50.0));
    }

    @Test
    void dailyCollectionReportUsesServiceDateForAnOrderAt0015Ist() throws Exception {
        long mealTypeId = createMealType(42, "Breakfast", new BigDecimal("40.00"), true, null);
        LocalDate serviceDate = LocalDate.of(2026, 12, 23);
        long orderId = createOrder(42, serviceDate, "9876543210", mealTypeId);
        jdbcTemplate.update("UPDATE meal_orders SET created_at = ? WHERE id = ?",
                OffsetDateTime.parse("2026-12-23T00:15:00+05:30"), orderId);

        mockMvc.perform(get("/api/centres/42/reports/daily-collection")
                        .param("date", serviceDate.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expectedCollectionAmount").value(40.0))
                .andExpect(jsonPath("$.mealTypes[0].quantity").value(1));

        mockMvc.perform(get("/api/centres/43/reports/daily-collection")
                        .param("date", serviceDate.minusDays(1).toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expectedCollectionAmount").value(0.0))
                .andExpect(jsonPath("$.mealTypes").isEmpty());

        mockMvc.perform(get("/api/centres/43/reports/daily-collection")
                        .param("date", serviceDate.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expectedCollectionAmount").value(0.0))
                .andExpect(jsonPath("$.mealTypes").isEmpty());
    }

    @Test
    void validatesCancellationAndDailyReportRequestsWithSharedErrorShape() throws Exception {
        mockMvc.perform(post("/api/orders/{orderId}/cancel", 0L))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(post("/api/orders/{orderId}/cancel", 999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.validationErrors").isEmpty());

        mockMvc.perform(get("/api/centres/42/reports/daily-collection"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/api/centres/42/reports/daily-collection"));
    }

    private long createMealType(long centreId, String name, BigDecimal price, boolean active,
                                Integer dailyLimit) throws Exception {
        MealTypeRequest request = new MealTypeRequest(name, price, active, dailyLimit, true);
        MvcResult result = mockMvc.perform(post("/api/centres/{centreId}/meal-types", centreId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private long createOrder(long centreId, LocalDate serviceDate, String phone, long mealTypeId) throws Exception {
        return createOrder(centreId, serviceDate, phone, mealTypeId, 1);
    }

    private long createOrder(long centreId, LocalDate serviceDate, String phone, long mealTypeId, int quantity)
            throws Exception {
        CreateOrderRequest request = new CreateOrderRequest(centreId, serviceDate, "A Pilgrim", phone,
                "Main Dining Hall", List.of(new OrderItemRequest(mealTypeId, quantity)));
        MvcResult result = mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private static CreateOrderRequest validOrder(long centreId, long mealTypeId) {
        return new CreateOrderRequest(centreId, LocalDate.of(2026, 12, 23), "A Pilgrim",
                "9876543210", "Main Dining Hall", List.of(new OrderItemRequest(mealTypeId, 1)));
    }
}