package com.donxfood.api.service;

import com.donxfood.api.dto.request.RestaurantRequest;
import com.donxfood.api.dto.response.RestaurantResponse;
import com.donxfood.api.entity.Restaurant;
import com.donxfood.api.exception.BusinessException;
import com.donxfood.api.exception.ResourceNotFoundException;
import com.donxfood.api.repository.RestaurantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class RestaurantService {

    private final RestaurantRepository restaurantRepository;

    public RestaurantService(RestaurantRepository restaurantRepository) {
        this.restaurantRepository = restaurantRepository;
    }

    @Transactional
    public RestaurantResponse create(RestaurantRequest request) {
        if (request.getCnpj() != null && restaurantRepository.existsByCnpj(request.getCnpj())) {
            throw new BusinessException("CNPJ já cadastrado");
        }

        Restaurant restaurant = Restaurant.builder()
                .name(request.getName())
                .address(request.getAddress())
                .phone(request.getPhone())
                .cnpj(request.getCnpj())
                .build();

        restaurant = restaurantRepository.save(restaurant);
        return toResponse(restaurant);
    }

    public List<RestaurantResponse> findAll() {
        return restaurantRepository.findByActiveTrue()
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public RestaurantResponse findById(Long id) {
        Restaurant restaurant = restaurantRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurante não encontrado com id: " + id));
        return toResponse(restaurant);
    }

    @Transactional
    public RestaurantResponse update(Long id, RestaurantRequest request) {
        Restaurant restaurant = restaurantRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurante não encontrado com id: " + id));

        restaurant.setName(request.getName());
        restaurant.setAddress(request.getAddress());
        restaurant.setPhone(request.getPhone());

        if (request.getCnpj() != null && !request.getCnpj().equals(restaurant.getCnpj())) {
            if (restaurantRepository.existsByCnpj(request.getCnpj())) {
                throw new BusinessException("CNPJ já cadastrado");
            }
            restaurant.setCnpj(request.getCnpj());
        }

        restaurant = restaurantRepository.save(restaurant);
        return toResponse(restaurant);
    }

    @Transactional
    public void delete(Long id) {
        Restaurant restaurant = restaurantRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurante não encontrado com id: " + id));
        restaurant.setActive(false);
        restaurantRepository.save(restaurant);
    }

    private RestaurantResponse toResponse(Restaurant restaurant) {
        return RestaurantResponse.builder()
                .id(restaurant.getId())
                .name(restaurant.getName())
                .address(restaurant.getAddress())
                .phone(restaurant.getPhone())
                .cnpj(restaurant.getCnpj())
                .active(restaurant.getActive())
                .createdAt(restaurant.getCreatedAt())
                .build();
    }
}
