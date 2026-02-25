package com.donxfood.api.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReportResponse {
    private Long restaurantId;
    private String restaurantName;
    private String period;
    private Long totalOrders;
    private BigDecimal totalRevenue;
    private List<Map<String, Object>> topSellingProducts;
    private Map<String, Long> ordersByStatus;
}
