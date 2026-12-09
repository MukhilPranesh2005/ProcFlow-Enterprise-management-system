package com.enterprise.procurement.order.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Request payload for generating a purchase order from an approved requisition.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GeneratePoFromRequisitionRequest {

    @NotNull(message = "Requisition ID is required")
    private Long requisitionId;

    private Long supplierId; // Optional override if requisition didn't designate vendor

    private LocalDate expectedDeliveryDate;

    private String deliveryAddress;

    private String billingAddress;

    private String paymentTerms; // e.g., Net 30 Days

    private BigDecimal taxRate; // Optional custom tax rate override (default: 18%)

    private BigDecimal shippingCost;

    private BigDecimal discountAmount;

    private String notes;
}
