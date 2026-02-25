package com.donxfood.api.service;

import com.donxfood.api.dto.request.StockMovementRequest;
import com.donxfood.api.dto.response.StockMovementResponse;
import com.donxfood.api.entity.Product;
import com.donxfood.api.entity.Restaurant;
import com.donxfood.api.entity.StockMovement;
import com.donxfood.api.enums.StockMovementType;
import com.donxfood.api.exception.InsufficientStockException;
import com.donxfood.api.exception.ResourceNotFoundException;
import com.donxfood.api.repository.ProductRepository;
import com.donxfood.api.repository.StockMovementRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StockServiceTest {

    @Mock
    private StockMovementRepository stockMovementRepository;

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private StockService stockService;

    private Product product;
    private Restaurant restaurant;

    @BeforeEach
    void setUp() {
        restaurant = Restaurant.builder()
                .id(1L).name("Test Restaurant").address("Addr").active(true)
                .createdAt(LocalDateTime.now()).build();

        product = Product.builder()
                .id(1L)
                .name("X-Burger")
                .price(new BigDecimal("25.00"))
                .stockQuantity(10)
                .restaurant(restaurant)
                .active(true)
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Test
    void addMovement_Entry_Success() {
        StockMovementRequest request = StockMovementRequest.builder()
                .productId(1L)
                .type(StockMovementType.ENTRY)
                .quantity(5)
                .reason("Reposição")
                .build();

        StockMovement movement = StockMovement.builder()
                .id(1L)
                .product(product)
                .type(StockMovementType.ENTRY)
                .quantity(5)
                .reason("Reposição")
                .createdAt(LocalDateTime.now())
                .build();

        when(productRepository.findByIdWithLock(1L)).thenReturn(Optional.of(product));
        when(productRepository.save(any(Product.class))).thenReturn(product);
        when(stockMovementRepository.save(any(StockMovement.class))).thenReturn(movement);

        StockMovementResponse response = stockService.addMovement(request);

        assertThat(response).isNotNull();
        assertThat(response.getType()).isEqualTo(StockMovementType.ENTRY);
        assertThat(product.getStockQuantity()).isEqualTo(15); // 10 + 5
    }

    @Test
    void addMovement_Exit_Success() {
        StockMovementRequest request = StockMovementRequest.builder()
                .productId(1L)
                .type(StockMovementType.EXIT)
                .quantity(3)
                .reason("Descarte")
                .build();

        StockMovement movement = StockMovement.builder()
                .id(1L)
                .product(product)
                .type(StockMovementType.EXIT)
                .quantity(3)
                .reason("Descarte")
                .createdAt(LocalDateTime.now())
                .build();

        when(productRepository.findByIdWithLock(1L)).thenReturn(Optional.of(product));
        when(productRepository.save(any(Product.class))).thenReturn(product);
        when(stockMovementRepository.save(any(StockMovement.class))).thenReturn(movement);

        StockMovementResponse response = stockService.addMovement(request);

        assertThat(response).isNotNull();
        assertThat(product.getStockQuantity()).isEqualTo(7); // 10 - 3
    }

    @Test
    void addMovement_Exit_InsufficientStock_ThrowsException() {
        StockMovementRequest request = StockMovementRequest.builder()
                .productId(1L)
                .type(StockMovementType.EXIT)
                .quantity(20)
                .reason("Descarte")
                .build();

        when(productRepository.findByIdWithLock(1L)).thenReturn(Optional.of(product));

        assertThatThrownBy(() -> stockService.addMovement(request))
                .isInstanceOf(InsufficientStockException.class);
    }

    @Test
    void addMovement_Adjustment_Success() {
        StockMovementRequest request = StockMovementRequest.builder()
                .productId(1L)
                .type(StockMovementType.ADJUSTMENT)
                .quantity(25)
                .reason("Ajuste de inventário")
                .build();

        StockMovement movement = StockMovement.builder()
                .id(1L)
                .product(product)
                .type(StockMovementType.ADJUSTMENT)
                .quantity(25)
                .reason("Ajuste de inventário")
                .createdAt(LocalDateTime.now())
                .build();

        when(productRepository.findByIdWithLock(1L)).thenReturn(Optional.of(product));
        when(productRepository.save(any(Product.class))).thenReturn(product);
        when(stockMovementRepository.save(any(StockMovement.class))).thenReturn(movement);

        StockMovementResponse response = stockService.addMovement(request);

        assertThat(response).isNotNull();
        assertThat(product.getStockQuantity()).isEqualTo(25); // Adjusted to 25
    }

    @Test
    void addMovement_ProductNotFound_ThrowsException() {
        StockMovementRequest request = StockMovementRequest.builder()
                .productId(99L)
                .type(StockMovementType.ENTRY)
                .quantity(5)
                .build();

        when(productRepository.findByIdWithLock(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> stockService.addMovement(request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getMovementsByProduct_Success() {
        StockMovement movement = StockMovement.builder()
                .id(1L).product(product).type(StockMovementType.ENTRY)
                .quantity(5).reason("test").createdAt(LocalDateTime.now()).build();

        when(stockMovementRepository.findByProductIdOrderByCreatedAtDesc(1L))
                .thenReturn(List.of(movement));

        List<StockMovementResponse> responses = stockService.getMovementsByProduct(1L);

        assertThat(responses).hasSize(1);
    }
}
