package com.enterprise.procurement.order.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Enterprise-wide procurement metrics and status visibility.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcurementMetricsResponse {

    private long totalPurchaseOrders;
    private long activeOrdersCount;
    private long deliveredOrdersCount;
    private long closedOrdersCount;
    private long cancelledOrdersCount;
    private long overdueOrdersCount;

    private BigDecimal totalCommittedSpend;
    private Double overallFulfillmentPercentage;

    private Map<String, Long> ordersByStatus;
}
