package com.donxfood.api.service;

import com.donxfood.api.dto.request.ProductRequest;
import com.donxfood.api.dto.response.ProductResponse;
import com.donxfood.api.entity.Product;
import com.donxfood.api.entity.Restaurant;
import com.donxfood.api.exception.ResourceNotFoundException;
import com.donxfood.api.repository.ProductRepository;
import com.donxfood.api.repository.RestaurantRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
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
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private RestaurantRepository restaurantRepository;

    @InjectMocks
    private ProductService productService;

    private Restaurant restaurant;
    private Product product;
    private ProductRequest request;

    @BeforeEach
    void setUp() {
        restaurant = Restaurant.builder()
                .id(1L)
                .name("Lanchonete do Zé")
                .address("Rua das Flores, 123")
                .active(true)
                .createdAt(LocalDateTime.now())
                .build();

        product = Product.builder()
                .id(1L)
                .name("X-Burger")
                .description("Hambúrguer artesanal")
                .price(new BigDecimal("25.90"))
                .stockQuantity(50)
                .category("Lanches")
                .restaurant(restaurant)
                .active(true)
                .createdAt(LocalDateTime.now())
                .build();

        request = ProductRequest.builder()
                .name("X-Burger")
                .description("Hambúrguer artesanal")
                .price(new BigDecimal("25.90"))
                .stockQuantity(50)
                .category("Lanches")
                .restaurantId(1L)
                .build();
    }

    @Test
    void create_Success() {
        when(restaurantRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(restaurant));
        when(productRepository.save(any(Product.class))).thenReturn(product);

        ProductResponse response = productService.create(request);

        assertThat(response).isNotNull();
        assertThat(response.getName()).isEqualTo("X-Burger");
        assertThat(response.getPrice()).isEqualByComparingTo(new BigDecimal("25.90"));
        assertThat(response.getStockQuantity()).isEqualTo(50);
        verify(productRepository).save(any(Product.class));
    }

    @Test
    void create_RestaurantNotFound_ThrowsException() {
        when(restaurantRepository.findByIdAndActiveTrue(99L)).thenReturn(Optional.empty());
        request.setRestaurantId(99L);

        assertThatThrownBy(() -> productService.create(request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void findByRestaurant_Success() {
        Product product2 = Product.builder()
                .id(2L).name("Batata Frita").price(new BigDecimal("12.00"))
                .stockQuantity(30).restaurant(restaurant).active(true)
                .createdAt(LocalDateTime.now()).build();

        when(productRepository.findByRestaurantIdAndActiveTrue(1L))
                .thenReturn(Arrays.asList(product, product2));

        List<ProductResponse> responses = productService.findByRestaurant(1L);

        assertThat(responses).hasSize(2);
    }

    @Test
    void findById_Success() {
        when(productRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(product));

        ProductResponse response = productService.findById(1L);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
    }

    @Test
    void findById_NotFound_ThrowsException() {
        when(productRepository.findByIdAndActiveTrue(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void update_Success() {
        when(productRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(product));
        when(productRepository.save(any(Product.class))).thenReturn(product);

        ProductResponse response = productService.update(1L, request);

        assertThat(response).isNotNull();
        verify(productRepository).save(any(Product.class));
    }

    @Test
    void delete_Success() {
        when(productRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(product));

        productService.delete(1L);

        assertThat(product.getActive()).isFalse();
        verify(productRepository).save(product);
    }

    @Test
    void findLowStock_Success() {
        when(productRepository.findByStockQuantityLessThanAndActiveTrue(5))
                .thenReturn(List.of(product));

        List<ProductResponse> responses = productService.findLowStock(5);

        assertThat(responses).hasSize(1);
    }

    @Test
    void findByRestaurantAndCategory_Success() {
        when(productRepository.findByRestaurantIdAndCategoryAndActiveTrue(1L, "Lanches"))
                .thenReturn(List.of(product));

        List<ProductResponse> responses = productService.findByRestaurantAndCategory(1L, "Lanches");

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getCategory()).isEqualTo("Lanches");
    }
}
