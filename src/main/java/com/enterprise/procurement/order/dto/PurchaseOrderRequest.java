package com.enterprise.procurement.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PurchaseOrderRequest {

    private Long requisitionId;

    @NotNull(message = "Supplier ID is required")
    private Long supplierId;

    @NotNull(message = "Department ID is required")
    private Long departmentId;

    @NotBlank(message = "Order title is required")
    private String title;

    private LocalDate expectedDeliveryDate;

    private String deliveryAddress;

    private String billingAddress;

    private String paymentTerms;

    private BigDecimal taxRate;

    private BigDecimal shippingCost;

    private BigDecimal discountAmount;

    private String notes;

    @NotEmpty(message = "At least one order item is required")
    @Valid
    private List<PurchaseOrderItemDto> items;
}
