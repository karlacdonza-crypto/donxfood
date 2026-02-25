package com.donxfood.api.controller;

import com.donxfood.api.dto.request.ProductRequest;
import com.donxfood.api.dto.request.RegisterRequest;
import com.donxfood.api.dto.request.RestaurantRequest;
import com.donxfood.api.dto.request.StockMovementRequest;
import com.donxfood.api.dto.response.AuthResponse;
import com.donxfood.api.enums.StockMovementType;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class StockControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String authToken;
    private Long productId;

    @BeforeEach
    void setUp() throws Exception {
        RegisterRequest registerRequest = RegisterRequest.builder()
                .username("admin")
                .password("password123")
                .name("Admin")
                .email("admin@donxfood.com")
                .role(UserRole.ADMIN)
                .build();

        MvcResult authResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isCreated())
                .andReturn();

        authToken = objectMapper.readValue(
                authResult.getResponse().getContentAsString(), AuthResponse.class).getToken();

        RestaurantRequest restaurantRequest = RestaurantRequest.builder()
                .name("Restaurant")
                .address("Address")
                .build();

        MvcResult restaurantResult = mockMvc.perform(post("/api/restaurants")
                        .header("Authorization", "Bearer " + authToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(restaurantRequest)))
                .andExpect(status().isCreated())
                .andReturn();

        Long restaurantId = objectMapper.readTree(restaurantResult.getResponse().getContentAsString()).get("id").asLong();

        ProductRequest productRequest = ProductRequest.builder()
                .name("Test Product")
                .price(new BigDecimal("10.00"))
                .stockQuantity(50)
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
    void addStockEntry_Success() throws Exception {
        StockMovementRequest request = StockMovementRequest.builder()
                .productId(productId)
                .type(StockMovementType.ENTRY)
                .quantity(20)
                .reason("Reposição de estoque")
                .build();

        mockMvc.perform(post("/api/stock/movement")
                        .header("Authorization", "Bearer " + authToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("ENTRY"))
                .andExpect(jsonPath("$.quantity").value(20));

        // Verify stock was updated (50 + 20 = 70)
        mockMvc.perform(get("/api/products/" + productId)
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stockQuantity").value(70));
    }

    @Test
    void addStockExit_Success() throws Exception {
        StockMovementRequest request = StockMovementRequest.builder()
                .productId(productId)
                .type(StockMovementType.EXIT)
                .quantity(10)
                .reason("Descarte")
                .build();

        mockMvc.perform(post("/api/stock/movement")
                        .header("Authorization", "Bearer " + authToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        // Verify stock was updated (50 - 10 = 40)
        mockMvc.perform(get("/api/products/" + productId)
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stockQuantity").value(40));
    }

    @Test
    void addStockExit_InsufficientStock_Returns409() throws Exception {
        StockMovementRequest request = StockMovementRequest.builder()
                .productId(productId)
                .type(StockMovementType.EXIT)
                .quantity(999)
                .reason("Big exit")
                .build();

        mockMvc.perform(post("/api/stock/movement")
                        .header("Authorization", "Bearer " + authToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());
    }

    @Test
    void getMovementsByProduct_Success() throws Exception {
        StockMovementRequest request = StockMovementRequest.builder()
                .productId(productId)
                .type(StockMovementType.ENTRY)
                .quantity(5)
                .reason("Test")
                .build();

        mockMvc.perform(post("/api/stock/movement")
                        .header("Authorization", "Bearer " + authToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/stock/movements/product/" + productId)
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].type").value("ENTRY"));
    }
}
