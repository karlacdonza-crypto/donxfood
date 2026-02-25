package com.donxfood.api.controller;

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
class RestaurantControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String authToken;

    @BeforeEach
    void setUp() throws Exception {
        RegisterRequest registerRequest = RegisterRequest.builder()
                .username("admin")
                .password("password123")
                .name("Admin User")
                .email("admin@donxfood.com")
                .role(UserRole.ADMIN)
                .build();

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isCreated())
                .andReturn();

        AuthResponse authResponse = objectMapper.readValue(
                result.getResponse().getContentAsString(), AuthResponse.class);
        authToken = authResponse.getToken();
    }

    @Test
    void createRestaurant_Success() throws Exception {
        RestaurantRequest request = RestaurantRequest.builder()
                .name("Lanchonete do Zé")
                .address("Rua das Flores, 123")
                .phone("11999999999")
                .cnpj("12.345.678/0001-90")
                .build();

        mockMvc.perform(post("/api/restaurants")
                        .header("Authorization", "Bearer " + authToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Lanchonete do Zé"))
                .andExpect(jsonPath("$.cnpj").value("12.345.678/0001-90"))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void createRestaurant_NoAuth_Returns403() throws Exception {
        RestaurantRequest request = RestaurantRequest.builder()
                .name("Lanchonete")
                .address("Rua A")
                .build();

        mockMvc.perform(post("/api/restaurants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    void findAllRestaurants_Success() throws Exception {
        // Create a restaurant first
        RestaurantRequest request = RestaurantRequest.builder()
                .name("Restaurante A")
                .address("Rua A, 100")
                .build();

        mockMvc.perform(post("/api/restaurants")
                        .header("Authorization", "Bearer " + authToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/restaurants")
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].name").value("Restaurante A"));
    }

    @Test
    void findRestaurantById_Success() throws Exception {
        RestaurantRequest request = RestaurantRequest.builder()
                .name("Restaurante B")
                .address("Rua B, 200")
                .build();

        MvcResult createResult = mockMvc.perform(post("/api/restaurants")
                        .header("Authorization", "Bearer " + authToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        String responseBody = createResult.getResponse().getContentAsString();
        Long id = objectMapper.readTree(responseBody).get("id").asLong();

        mockMvc.perform(get("/api/restaurants/" + id)
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Restaurante B"));
    }

    @Test
    void updateRestaurant_Success() throws Exception {
        RestaurantRequest createRequest = RestaurantRequest.builder()
                .name("Restaurante Original")
                .address("Rua Original")
                .build();

        MvcResult createResult = mockMvc.perform(post("/api/restaurants")
                        .header("Authorization", "Bearer " + authToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated())
                .andReturn();

        Long id = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asLong();

        RestaurantRequest updateRequest = RestaurantRequest.builder()
                .name("Restaurante Atualizado")
                .address("Rua Nova")
                .phone("11888888888")
                .build();

        mockMvc.perform(put("/api/restaurants/" + id)
                        .header("Authorization", "Bearer " + authToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Restaurante Atualizado"))
                .andExpect(jsonPath("$.address").value("Rua Nova"));
    }

    @Test
    void deleteRestaurant_Success() throws Exception {
        RestaurantRequest request = RestaurantRequest.builder()
                .name("Restaurante Para Deletar")
                .address("Rua Delete")
                .build();

        MvcResult createResult = mockMvc.perform(post("/api/restaurants")
                        .header("Authorization", "Bearer " + authToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        Long id = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(delete("/api/restaurants/" + id)
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isNoContent());

        // Verify it's soft-deleted (not found for active query)
        mockMvc.perform(get("/api/restaurants/" + id)
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isNotFound());
    }
}
