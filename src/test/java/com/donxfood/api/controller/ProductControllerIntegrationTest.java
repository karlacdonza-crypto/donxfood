package com.donxfood.api.controller;

import com.donxfood.api.dto.request.ProductRequest;
import com.donxfood.api.dto.request.RegisterRequest;
import com.donxfood.api.dto.request.RestaurantRequest;
import com.donxfood.api.dto.response.AuthResponse;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ProductControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String authToken;
    private Long restaurantId;

    @BeforeEach
    void setUp() throws Exception {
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
    }

    @Test
    void createProduct_Success() throws Exception {
        ProductRequest request = ProductRequest.builder()
                .name("X-Burger")
                .description("Hambúrguer artesanal")
                .price(new BigDecimal("25.90"))
                .stockQuantity(50)
                .category("Lanches")
                .restaurantId(restaurantId)
                .build();

        mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + authToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("X-Burger"))
                .andExpect(jsonPath("$.price").value(25.90))
                .andExpect(jsonPath("$.stockQuantity").value(50));
    }

    @Test
    void findProductsByRestaurant_Success() throws Exception {
        ProductRequest request = ProductRequest.builder()
                .name("Batata Frita")
                .price(new BigDecimal("12.00"))
                .stockQuantity(30)
                .category("Acompanhamentos")
                .restaurantId(restaurantId)
                .build();

        mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + authToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/products/restaurant/" + restaurantId)
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].name").value("Batata Frita"));
    }

    @Test
    void findProductsByCategory_Success() throws Exception {
        ProductRequest request = ProductRequest.builder()
                .name("Coca-Cola")
                .price(new BigDecimal("6.00"))
                .stockQuantity(100)
                .category("Bebidas")
                .restaurantId(restaurantId)
                .build();

        mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + authToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/products/restaurant/" + restaurantId + "?category=Bebidas")
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].category").value("Bebidas"));
    }

    @Test
    void updateProduct_Success() throws Exception {
        ProductRequest createRequest = ProductRequest.builder()
                .name("Original Product")
                .price(new BigDecimal("10.00"))
                .stockQuantity(20)
                .restaurantId(restaurantId)
                .build();

        MvcResult result = mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + authToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated())
                .andReturn();

        Long productId = objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();

        ProductRequest updateRequest = ProductRequest.builder()
                .name("Updated Product")
                .price(new BigDecimal("15.00"))
                .stockQuantity(40)
                .restaurantId(restaurantId)
                .build();

        mockMvc.perform(put("/api/products/" + productId)
                        .header("Authorization", "Bearer " + authToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Product"))
                .andExpect(jsonPath("$.price").value(15.00));
    }

    @Test
    void deleteProduct_Success() throws Exception {
        ProductRequest request = ProductRequest.builder()
                .name("To Delete")
                .price(new BigDecimal("5.00"))
                .stockQuantity(10)
                .restaurantId(restaurantId)
                .build();

        MvcResult result = mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + authToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        Long productId = objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(delete("/api/products/" + productId)
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void findLowStock_Success() throws Exception {
        ProductRequest request = ProductRequest.builder()
                .name("Low Stock Item")
                .price(new BigDecimal("5.00"))
                .stockQuantity(2)
                .restaurantId(restaurantId)
                .build();

        mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + authToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/products/low-stock?threshold=5")
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Low Stock Item"));
    }
}
