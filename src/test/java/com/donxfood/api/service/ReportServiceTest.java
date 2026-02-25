package com.donxfood.api.service;

import com.donxfood.api.dto.response.ReportResponse;
import com.donxfood.api.entity.Restaurant;
import com.donxfood.api.enums.OrderStatus;
import com.donxfood.api.exception.ResourceNotFoundException;
import com.donxfood.api.repository.OrderItemRepository;
import com.donxfood.api.repository.OrderRepository;
import com.donxfood.api.repository.RestaurantRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    @Mock
    private RestaurantRepository restaurantRepository;

    @InjectMocks
    private ReportService reportService;

    private Restaurant restaurant;

    @BeforeEach
    void setUp() {
        restaurant = Restaurant.builder()
                .id(1L)
                .name("Lanchonete do Zé")
                .address("Rua das Flores")
                .active(true)
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Test
    void getDailyReport_Success() {
        when(restaurantRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(restaurant));
        when(orderRepository.countOrdersByRestaurantAndPeriod(eq(1L), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(10L);
        when(orderRepository.sumRevenueByRestaurantAndPeriod(eq(1L), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(new BigDecimal("500.00"));
        List<Object[]> topProducts = new java.util.ArrayList<>();
        topProducts.add(new Object[]{"X-Burger", 20L});
        when(orderItemRepository.findTopSellingProducts(eq(1L), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(topProducts);

        for (OrderStatus status : OrderStatus.values()) {
            when(orderRepository.findByRestaurantIdAndStatus(1L, status))
                    .thenReturn(Collections.emptyList());
        }

        ReportResponse response = reportService.getDailyReport(1L, LocalDate.now());

        assertThat(response).isNotNull();
        assertThat(response.getRestaurantName()).isEqualTo("Lanchonete do Zé");
        assertThat(response.getTotalOrders()).isEqualTo(10L);
        assertThat(response.getTotalRevenue()).isEqualByComparingTo(new BigDecimal("500.00"));
        assertThat(response.getTopSellingProducts()).hasSize(1);
    }

    @Test
    void getWeeklyReport_Success() {
        when(restaurantRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(restaurant));
        when(orderRepository.countOrdersByRestaurantAndPeriod(eq(1L), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(50L);
        when(orderRepository.sumRevenueByRestaurantAndPeriod(eq(1L), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(new BigDecimal("2500.00"));
        when(orderItemRepository.findTopSellingProducts(eq(1L), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(Collections.emptyList());

        for (OrderStatus status : OrderStatus.values()) {
            when(orderRepository.findByRestaurantIdAndStatus(1L, status))
                    .thenReturn(Collections.emptyList());
        }

        ReportResponse response = reportService.getWeeklyReport(1L, LocalDate.now());

        assertThat(response).isNotNull();
        assertThat(response.getTotalOrders()).isEqualTo(50L);
    }

    @Test
    void getMonthlyReport_Success() {
        when(restaurantRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(restaurant));
        when(orderRepository.countOrdersByRestaurantAndPeriod(eq(1L), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(200L);
        when(orderRepository.sumRevenueByRestaurantAndPeriod(eq(1L), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(new BigDecimal("10000.00"));
        when(orderItemRepository.findTopSellingProducts(eq(1L), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(Collections.emptyList());

        for (OrderStatus status : OrderStatus.values()) {
            when(orderRepository.findByRestaurantIdAndStatus(1L, status))
                    .thenReturn(Collections.emptyList());
        }

        ReportResponse response = reportService.getMonthlyReport(1L, 2026, 2);

        assertThat(response).isNotNull();
        assertThat(response.getTotalOrders()).isEqualTo(200L);
        assertThat(response.getTotalRevenue()).isEqualByComparingTo(new BigDecimal("10000.00"));
    }

    @Test
    void getDailyReport_RestaurantNotFound_ThrowsException() {
        when(restaurantRepository.findByIdAndActiveTrue(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reportService.getDailyReport(99L, LocalDate.now()))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
