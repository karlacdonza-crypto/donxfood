package com.donxfood.api.service;

import com.donxfood.api.dto.request.RestaurantRequest;
import com.donxfood.api.dto.response.RestaurantResponse;
import com.donxfood.api.entity.Restaurant;
import com.donxfood.api.exception.BusinessException;
import com.donxfood.api.exception.ResourceNotFoundException;
import com.donxfood.api.repository.RestaurantRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RestaurantServiceTest {

    @Mock
    private RestaurantRepository restaurantRepository;

    @InjectMocks
    private RestaurantService restaurantService;

    private RestaurantRequest request;
    private Restaurant restaurant;

    @BeforeEach
    void setUp() {
        request = RestaurantRequest.builder()
                .name("Lanchonete do Zé")
                .address("Rua das Flores, 123")
                .phone("11999999999")
                .cnpj("12.345.678/0001-90")
                .build();

        restaurant = Restaurant.builder()
                .id(1L)
                .name("Lanchonete do Zé")
                .address("Rua das Flores, 123")
                .phone("11999999999")
                .cnpj("12.345.678/0001-90")
                .active(true)
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Test
    void create_Success() {
        when(restaurantRepository.existsByCnpj(any())).thenReturn(false);
        when(restaurantRepository.save(any(Restaurant.class))).thenReturn(restaurant);

        RestaurantResponse response = restaurantService.create(request);

        assertThat(response).isNotNull();
        assertThat(response.getName()).isEqualTo("Lanchonete do Zé");
        assertThat(response.getCnpj()).isEqualTo("12.345.678/0001-90");
        verify(restaurantRepository).save(any(Restaurant.class));
    }

    @Test
    void create_DuplicateCnpj_ThrowsException() {
        when(restaurantRepository.existsByCnpj("12.345.678/0001-90")).thenReturn(true);

        assertThatThrownBy(() -> restaurantService.create(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("CNPJ já cadastrado");
    }

    @Test
    void findAll_Success() {
        Restaurant restaurant2 = Restaurant.builder()
                .id(2L).name("Restaurante B").address("Rua B").active(true)
                .createdAt(LocalDateTime.now()).build();

        when(restaurantRepository.findByActiveTrue()).thenReturn(Arrays.asList(restaurant, restaurant2));

        List<RestaurantResponse> responses = restaurantService.findAll();

        assertThat(responses).hasSize(2);
        assertThat(responses.get(0).getName()).isEqualTo("Lanchonete do Zé");
    }

    @Test
    void findById_Success() {
        when(restaurantRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(restaurant));

        RestaurantResponse response = restaurantService.findById(1L);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
    }

    @Test
    void findById_NotFound_ThrowsException() {
        when(restaurantRepository.findByIdAndActiveTrue(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> restaurantService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void update_Success() {
        RestaurantRequest updateRequest = RestaurantRequest.builder()
                .name("Lanchonete do Zé Atualizada")
                .address("Rua Nova, 456")
                .phone("11888888888")
                .cnpj("12.345.678/0001-90")
                .build();

        when(restaurantRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(restaurant));
        when(restaurantRepository.save(any(Restaurant.class))).thenReturn(restaurant);

        RestaurantResponse response = restaurantService.update(1L, updateRequest);

        assertThat(response).isNotNull();
        verify(restaurantRepository).save(any(Restaurant.class));
    }

    @Test
    void delete_Success() {
        when(restaurantRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(restaurant));

        restaurantService.delete(1L);

        assertThat(restaurant.getActive()).isFalse();
        verify(restaurantRepository).save(restaurant);
    }

    @Test
    void delete_NotFound_ThrowsException() {
        when(restaurantRepository.findByIdAndActiveTrue(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> restaurantService.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
