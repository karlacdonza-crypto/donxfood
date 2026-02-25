package com.donxfood.api.service;

import com.donxfood.api.dto.request.OrderItemRequest;
import com.donxfood.api.dto.request.OrderRequest;
import com.donxfood.api.dto.request.OrderStatusRequest;
import com.donxfood.api.dto.response.OrderResponse;
import com.donxfood.api.entity.Order;
import com.donxfood.api.entity.OrderItem;
import com.donxfood.api.entity.Product;
import com.donxfood.api.entity.Restaurant;
import com.donxfood.api.enums.OrderStatus;
import com.donxfood.api.exception.BusinessException;
import com.donxfood.api.exception.InsufficientStockException;
import com.donxfood.api.exception.ResourceNotFoundException;
import com.donxfood.api.repository.OrderRepository;
import com.donxfood.api.repository.ProductRepository;
import com.donxfood.api.repository.RestaurantRepository;
import com.donxfood.api.repository.StockMovementRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private RestaurantRepository restaurantRepository;

    @Mock
    private StockMovementRepository stockMovementRepository;

    @InjectMocks
    private OrderService orderService;

    private Restaurant restaurant;
    private Product product;
    private Order order;
    private OrderRequest orderRequest;

    @BeforeEach
    void setUp() {
        restaurant = Restaurant.builder()
                .id(1L)
                .name("Lanchonete do Zé")
                .address("Rua das Flores")
                .active(true)
                .createdAt(LocalDateTime.now())
                .build();

        product = Product.builder()
                .id(1L)
                .name("X-Burger")
                .price(new BigDecimal("25.00"))
                .stockQuantity(10)
                .restaurant(restaurant)
                .active(true)
                .createdAt(LocalDateTime.now())
                .build();

        OrderItem orderItem = OrderItem.builder()
                .id(1L)
                .product(product)
                .quantity(2)
                .unitPrice(new BigDecimal("25.00"))
                .subtotal(new BigDecimal("50.00"))
                .build();

        order = Order.builder()
                .id(1L)
                .customerName("João")
                .customerPhone("11999999999")
                .restaurant(restaurant)
                .items(new ArrayList<>(List.of(orderItem)))
                .status(OrderStatus.PENDING)
                .totalAmount(new BigDecimal("50.00"))
                .createdAt(LocalDateTime.now())
                .build();

        orderItem.setOrder(order);

        OrderItemRequest itemRequest = OrderItemRequest.builder()
                .productId(1L)
                .quantity(2)
                .build();

        orderRequest = OrderRequest.builder()
                .customerName("João")
                .customerPhone("11999999999")
                .restaurantId(1L)
                .items(List.of(itemRequest))
                .observations("Sem cebola")
                .build();
    }

    @Test
    void create_Success() {
        when(restaurantRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(restaurant));
        when(productRepository.findByIdWithLock(1L)).thenReturn(Optional.of(product));
        when(productRepository.save(any(Product.class))).thenReturn(product);
        when(stockMovementRepository.save(any())).thenReturn(null);
        when(orderRepository.save(any(Order.class))).thenReturn(order);

        OrderResponse response = orderService.create(orderRequest);

        assertThat(response).isNotNull();
        assertThat(response.getCustomerName()).isEqualTo("João");
        assertThat(response.getTotalAmount()).isEqualByComparingTo(new BigDecimal("50.00"));
        verify(orderRepository).save(any(Order.class));
    }

    @Test
    void create_RestaurantNotFound_ThrowsException() {
        when(restaurantRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.create(orderRequest))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void create_InsufficientStock_ThrowsException() {
        product.setStockQuantity(1); // Only 1 in stock, requesting 2
        when(restaurantRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(restaurant));
        when(productRepository.findByIdWithLock(1L)).thenReturn(Optional.of(product));

        assertThatThrownBy(() -> orderService.create(orderRequest))
                .isInstanceOf(InsufficientStockException.class);
    }

    @Test
    void create_InactiveProduct_ThrowsException() {
        product.setActive(false);
        when(restaurantRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(restaurant));
        when(productRepository.findByIdWithLock(1L)).thenReturn(Optional.of(product));

        assertThatThrownBy(() -> orderService.create(orderRequest))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("não está disponível");
    }

    @Test
    void create_StockDeduction_Correct() {
        when(restaurantRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(restaurant));
        when(productRepository.findByIdWithLock(1L)).thenReturn(Optional.of(product));
        when(productRepository.save(any(Product.class))).thenReturn(product);
        when(stockMovementRepository.save(any())).thenReturn(null);
        when(orderRepository.save(any(Order.class))).thenReturn(order);

        orderService.create(orderRequest);

        // Stock should be deducted: 10 - 2 = 8
        assertThat(product.getStockQuantity()).isEqualTo(8);
    }

    @Test
    void findById_Success() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        OrderResponse response = orderService.findById(1L);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
    }

    @Test
    void findById_NotFound_ThrowsException() {
        when(orderRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateStatus_Success() {
        OrderStatusRequest statusRequest = OrderStatusRequest.builder()
                .status(OrderStatus.CONFIRMED)
                .build();

        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenReturn(order);

        OrderResponse response = orderService.updateStatus(1L, statusRequest);

        assertThat(response).isNotNull();
        verify(orderRepository).save(any(Order.class));
    }

    @Test
    void updateStatus_CancelledOrder_ThrowsException() {
        order.setStatus(OrderStatus.CANCELLED);
        OrderStatusRequest statusRequest = OrderStatusRequest.builder()
                .status(OrderStatus.CONFIRMED)
                .build();

        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.updateStatus(1L, statusRequest))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("cancelado");
    }

    @Test
    void updateStatus_DeliveredOrder_ThrowsException() {
        order.setStatus(OrderStatus.DELIVERED);
        OrderStatusRequest statusRequest = OrderStatusRequest.builder()
                .status(OrderStatus.CANCELLED)
                .build();

        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.updateStatus(1L, statusRequest))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("entregue");
    }

    @Test
    void updateStatus_Cancel_RestoresStock() {
        OrderStatusRequest statusRequest = OrderStatusRequest.builder()
                .status(OrderStatus.CANCELLED)
                .build();

        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(productRepository.findByIdWithLock(1L)).thenReturn(Optional.of(product));
        when(productRepository.save(any(Product.class))).thenReturn(product);
        when(stockMovementRepository.save(any())).thenReturn(null);
        when(orderRepository.save(any(Order.class))).thenReturn(order);

        orderService.updateStatus(1L, statusRequest);

        // Stock should be restored: 10 + 2 = 12
        assertThat(product.getStockQuantity()).isEqualTo(12);
    }

    @Test
    void findByRestaurant_Success() {
        when(orderRepository.findByRestaurantId(1L)).thenReturn(List.of(order));

        List<OrderResponse> responses = orderService.findByRestaurant(1L);

        assertThat(responses).hasSize(1);
    }

    @Test
    void findByRestaurantAndStatus_Success() {
        when(orderRepository.findByRestaurantIdAndStatus(1L, OrderStatus.PENDING))
                .thenReturn(List.of(order));

        List<OrderResponse> responses = orderService.findByRestaurantAndStatus(1L, OrderStatus.PENDING);

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getStatus()).isEqualTo(OrderStatus.PENDING);
    }
}
