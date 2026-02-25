package com.donxfood.api.service;

import com.donxfood.api.dto.response.ReportResponse;
import com.donxfood.api.entity.Restaurant;
import com.donxfood.api.enums.OrderStatus;
import com.donxfood.api.exception.ResourceNotFoundException;
import com.donxfood.api.repository.OrderItemRepository;
import com.donxfood.api.repository.OrderRepository;
import com.donxfood.api.repository.RestaurantRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReportService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final RestaurantRepository restaurantRepository;

    public ReportService(OrderRepository orderRepository, OrderItemRepository orderItemRepository,
                         RestaurantRepository restaurantRepository) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.restaurantRepository = restaurantRepository;
    }

    public ReportResponse getDailyReport(Long restaurantId, LocalDate date) {
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.atTime(LocalTime.MAX);
        return generateReport(restaurantId, start, end, "Diário - " + date);
    }

    public ReportResponse getWeeklyReport(Long restaurantId, LocalDate startDate) {
        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end = startDate.plusDays(7).atTime(LocalTime.MAX);
        return generateReport(restaurantId, start, end, "Semanal - " + startDate + " a " + startDate.plusDays(7));
    }

    public ReportResponse getMonthlyReport(Long restaurantId, int year, int month) {
        LocalDate startDate = LocalDate.of(year, month, 1);
        LocalDate endDate = startDate.plusMonths(1).minusDays(1);
        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end = endDate.atTime(LocalTime.MAX);
        return generateReport(restaurantId, start, end, "Mensal - " + month + "/" + year);
    }

    private ReportResponse generateReport(Long restaurantId, LocalDateTime start, LocalDateTime end, String period) {
        Restaurant restaurant = restaurantRepository.findByIdAndActiveTrue(restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurante não encontrado com id: " + restaurantId));

        Long totalOrders = orderRepository.countOrdersByRestaurantAndPeriod(restaurantId, start, end);
        BigDecimal totalRevenue = orderRepository.sumRevenueByRestaurantAndPeriod(restaurantId, start, end);

        List<Object[]> topProducts = orderItemRepository.findTopSellingProducts(restaurantId, start, end);
        List<Map<String, Object>> topSellingProducts = new ArrayList<>();
        for (Object[] row : topProducts) {
            Map<String, Object> product = new HashMap<>();
            product.put("productName", row[0]);
            product.put("totalQuantity", row[1]);
            topSellingProducts.add(product);
        }

        // Contagem por status
        Map<String, Long> ordersByStatus = new HashMap<>();
        for (OrderStatus status : OrderStatus.values()) {
            long count = orderRepository.findByRestaurantIdAndStatus(restaurantId, status)
                    .stream()
                    .filter(o -> !o.getCreatedAt().isBefore(start) && !o.getCreatedAt().isAfter(end))
                    .count();
            ordersByStatus.put(status.name(), count);
        }

        return ReportResponse.builder()
                .restaurantId(restaurantId)
                .restaurantName(restaurant.getName())
                .period(period)
                .totalOrders(totalOrders)
                .totalRevenue(totalRevenue)
                .topSellingProducts(topSellingProducts)
                .ordersByStatus(ordersByStatus)
                .build();
    }
}
