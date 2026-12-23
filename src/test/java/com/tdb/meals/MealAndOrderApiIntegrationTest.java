package com.tdb.meals;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tdb.meals.dto.request.CreateOrderRequest;
import com.tdb.meals.dto.request.MealTypeRequest;
import com.tdb.meals.dto.request.OrderItemRequest;
import com.tdb.meals.repository.MealOrderRepository;
import com.tdb.meals.repository.MealTypeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.hasKey;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

    @BeforeEach
    void clearData() {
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
                .andExpect(jsonPath("$[0].active").value(true));

        MealTypeRequest update = new MealTypeRequest("Breakfast Special", new BigDecimal("45.00"), false, 25);
        mockMvc.perform(put("/api/centres/42/meal-types/{mealTypeId}", mealTypeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Breakfast Special"))
                .andExpect(jsonPath("$.price").value(45.0))
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.dailyLimit").value(25));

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
                .andExpect(jsonPath("$.total").value(1560.0))
                .andExpect(jsonPath("$.phone").value("+919876543210"))
                .andExpect(jsonPath("$.lines[0].unitPrice").value(760.0))
                .andExpect(jsonPath("$.lines[0].lineTotal").value(1520.0))
                .andReturn();

        JsonNode created = objectMapper.readTree(result.getResponse().getContentAsString());
        long orderId = created.get("id").asLong();
        MealTypeRequest updatedLunch = new MealTypeRequest("Updated Thali", new BigDecimal("999.00"), true, null);
        mockMvc.perform(put("/api/centres/42/meal-types/{mealTypeId}", lunchId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatedLunch)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/orders/{orderId}", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(orderId))
                .andExpect(jsonPath("$.serviceDate").value("2026-12-23"))
                .andExpect(jsonPath("$.status").value("PLACED"))
                .andExpect(jsonPath("$.total").value(1560.0))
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
        assertTrue(responseBody.contains("\"total\":" + expectedTotal.toPlainString()));
        assertEquals(expectedTotal, mealOrderRepository.findById(orderId).orElseThrow().getTotal());
    }

    private long createMealType(long centreId, String name, BigDecimal price, boolean active,
                                Integer dailyLimit) throws Exception {
        MealTypeRequest request = new MealTypeRequest(name, price, active, dailyLimit);
        MvcResult result = mockMvc.perform(post("/api/centres/{centreId}/meal-types", centreId)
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