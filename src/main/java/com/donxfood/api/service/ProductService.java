package com.donxfood.api.service;

import com.donxfood.api.dto.request.ProductRequest;
import com.donxfood.api.dto.response.ProductResponse;
import com.donxfood.api.entity.Product;
import com.donxfood.api.entity.Restaurant;
import com.donxfood.api.exception.ResourceNotFoundException;
import com.donxfood.api.repository.ProductRepository;
import com.donxfood.api.repository.RestaurantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final RestaurantRepository restaurantRepository;

    public ProductService(ProductRepository productRepository, RestaurantRepository restaurantRepository) {
        this.productRepository = productRepository;
        this.restaurantRepository = restaurantRepository;
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        Restaurant restaurant = restaurantRepository.findByIdAndActiveTrue(request.getRestaurantId())
                .orElseThrow(() -> new ResourceNotFoundException("Restaurante não encontrado com id: " + request.getRestaurantId()));

        Product product = Product.builder()
                .name(request.getName())
                .description(request.getDescription())
                .price(request.getPrice())
                .stockQuantity(request.getStockQuantity() != null ? request.getStockQuantity() : 0)
                .category(request.getCategory())
                .restaurant(restaurant)
                .build();

        product = productRepository.save(product);
        return toResponse(product);
    }

    public List<ProductResponse> findByRestaurant(Long restaurantId) {
        return productRepository.findByRestaurantIdAndActiveTrue(restaurantId)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public List<ProductResponse> findByRestaurantAndCategory(Long restaurantId, String category) {
        return productRepository.findByRestaurantIdAndCategoryAndActiveTrue(restaurantId, category)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public ProductResponse findById(Long id) {
        Product product = productRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado com id: " + id));
        return toResponse(product);
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = productRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado com id: " + id));

        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setCategory(request.getCategory());

        if (request.getStockQuantity() != null) {
            product.setStockQuantity(request.getStockQuantity());
        }

        product = productRepository.save(product);
        return toResponse(product);
    }

    @Transactional
    public void delete(Long id) {
        Product product = productRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado com id: " + id));
        product.setActive(false);
        productRepository.save(product);
    }

    public List<ProductResponse> findLowStock(Integer threshold) {
        return productRepository.findByStockQuantityLessThanAndActiveTrue(threshold)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private ProductResponse toResponse(Product product) {
        return ProductResponse.builder()
                .id(product.getId())
                .name(product.getName())
                .description(product.getDescription())
                .price(product.getPrice())
                .stockQuantity(product.getStockQuantity())
                .category(product.getCategory())
                .restaurantId(product.getRestaurant().getId())
                .restaurantName(product.getRestaurant().getName())
                .active(product.getActive())
                .createdAt(product.getCreatedAt())
                .build();
    }
}
