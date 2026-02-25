package com.donxfood.api.controller;

import com.donxfood.api.dto.request.OrderItemRequest;
import com.donxfood.api.dto.request.OrderRequest;
import com.donxfood.api.dto.request.OrderStatusRequest;
import com.donxfood.api.dto.request.ProductRequest;
import com.donxfood.api.dto.request.RegisterRequest;
import com.donxfood.api.dto.request.RestaurantRequest;
import com.donxfood.api.dto.response.AuthResponse;
import com.donxfood.api.enums.OrderStatus;
import com.donxfood.api.enums.UserRole;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class OrderControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String authToken;
    private Long restaurantId;
    private Long productId;

    @BeforeEach
    void setUp() throws Exception {
        // Register user
        RegisterRequest registerRequest = RegisterRequest.builder()
                .username("admin")
                .password("password123")
                .name("Admin User")
                .email("admin@donxfood.com")
                .role(UserRole.ADMIN)
                .build();

        MvcResult authResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isCreated())
                .andReturn();

        AuthResponse authResponse = objectMapper.readValue(
                authResult.getResponse().getContentAsString(), AuthResponse.class);
        authToken = authResponse.getToken();

        // Create restaurant
        RestaurantRequest restaurantRequest = RestaurantRequest.builder()
                .name("Lanchonete Test")
                .address("Rua Test, 123")
                .build();

        MvcResult restaurantResult = mockMvc.perform(post("/api/restaurants")
                        .header("Authorization", "Bearer " + authToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(restaurantRequest)))
                .andExpect(status().isCreated())
                .andReturn();

        restaurantId = objectMapper.readTree(restaurantResult.getResponse().getContentAsString()).get("id").asLong();

        // Create product with stock
        ProductRequest productRequest = ProductRequest.builder()
                .name("X-Burger")
                .description("Delicious burger")
                .price(new BigDecimal("25.00"))
                .stockQuantity(100)
                .category("Lanches")
                .restaurantId(restaurantId)
                .build();

        MvcResult productResult = mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + authToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(productRequest)))
                .andExpect(status().isCreated())
                .andReturn();

        productId = objectMapper.readTree(productResult.getResponse().getContentAsString()).get("id").asLong();
    }

    @Test
    void createOrder_Success() throws Exception {
        OrderRequest orderRequest = OrderRequest.builder()
                .customerName("João Silva")
                .customerPhone("11999999999")
                .restaurantId(restaurantId)
                .items(List.of(OrderItemRequest.builder()
                        .productId(productId)
                        .quantity(2)
                        .build()))
                .observations("Sem cebola")
                .build();

        mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + authToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerName").value("João Silva"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.totalAmount").value(50.00))
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.items[0].quantity").value(2));
    }

    @Test
    void createOrder_InsufficientStock_Returns409() throws Exception {
        OrderRequest orderRequest = OrderRequest.builder()
                .customerName("Cliente")
                .restaurantId(restaurantId)
                .items(List.of(OrderItemRequest.builder()
                        .productId(productId)
                        .quantity(999)
                        .build()))
                .build();

        mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + authToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderRequest)))
                .andExpect(status().isConflict());
    }

    @Test
    void createOrder_NoAuth_Returns403() throws Exception {
        OrderRequest orderRequest = OrderRequest.builder()
                .customerName("Cliente")
                .restaurantId(restaurantId)
                .items(List.of(OrderItemRequest.builder()
                        .productId(productId)
                        .quantity(1)
                        .build()))
                .build();

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderRequest)))
                .andExpect(status().isForbidden());
    }

    @Test
    void updateOrderStatus_Success() throws Exception {
        // Create order
        OrderRequest orderRequest = OrderRequest.builder()
                .customerName("Maria")
                .restaurantId(restaurantId)
                .items(List.of(OrderItemRequest.builder()
                        .productId(productId)
                        .quantity(1)
                        .build()))
                .build();

        MvcResult orderResult = mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + authToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderRequest)))
                .andExpect(status().isCreated())
                .andReturn();

        Long orderId = objectMapper.readTree(orderResult.getResponse().getContentAsString()).get("id").asLong();

        // Update status to CONFIRMED
        OrderStatusRequest statusRequest = OrderStatusRequest.builder()
                .status(OrderStatus.CONFIRMED)
                .build();

        mockMvc.perform(patch("/api/orders/" + orderId + "/status")
                        .header("Authorization", "Bearer " + authToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(statusRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    @Test
    void findOrdersByRestaurant_Success() throws Exception {
        // Create an order
        OrderRequest orderRequest = OrderRequest.builder()
                .customerName("Pedro")
                .restaurantId(restaurantId)
                .items(List.of(OrderItemRequest.builder()
                        .productId(productId)
                        .quantity(1)
                        .build()))
                .build();

        mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + authToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderRequest)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/orders/restaurant/" + restaurantId)
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].customerName").value("Pedro"));
    }

    @Test
    void cancelOrder_RestoresStock() throws Exception {
        // Create order with 5 items
        OrderRequest orderRequest = OrderRequest.builder()
                .customerName("Ana")
                .restaurantId(restaurantId)
                .items(List.of(OrderItemRequest.builder()
                        .productId(productId)
                        .quantity(5)
                        .build()))
                .build();

        MvcResult orderResult = mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + authToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderRequest)))
                .andExpect(status().isCreated())
                .andReturn();

        Long orderId = objectMapper.readTree(orderResult.getResponse().getContentAsString()).get("id").asLong();

        // Cancel the order
        OrderStatusRequest cancelRequest = OrderStatusRequest.builder()
                .status(OrderStatus.CANCELLED)
                .build();

        mockMvc.perform(patch("/api/orders/" + orderId + "/status")
                        .header("Authorization", "Bearer " + authToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cancelRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        // Verify stock was restored (100 - 5 + 5 = 100)
        mockMvc.perform(get("/api/products/" + productId)
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stockQuantity").value(100));
    }
}
