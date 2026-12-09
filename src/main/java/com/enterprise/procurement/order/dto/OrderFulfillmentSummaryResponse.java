package com.enterprise.procurement.order.dto;

import com.enterprise.procurement.order.OrderStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Real-time fulfillment tracking and status visibility projection.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderFulfillmentSummaryResponse {

    private Long purchaseOrderId;
    private String orderNumber;
    private String title;
    private String supplierCode;
    private String supplierName;
    private OrderStatus status;

    private Integer totalOrderedQuantity;
    private Integer totalReceivedQuantity;
    private Integer totalRemainingQuantity;
    private Double fulfillmentPercentage;

    private BigDecimal totalOrderAmount;
    private LocalDate expectedDeliveryDate;
    private LocalDate actualDeliveryDate;

    private boolean isOverdue;
    private long daysOverdue;
    private String fulfillmentStatusMessage;

    private List<PurchaseOrderItemDto> lineItems;
    private List<GoodsReceiptResponse> goodsReceiptHistory;
}
