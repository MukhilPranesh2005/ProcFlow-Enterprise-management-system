package com.enterprise.procurement.catalog.dto;

import com.enterprise.procurement.catalog.AvailabilityStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SupplierProductRequest {

    @NotNull(message = "Supplier ID is required")
    private Long supplierId;

    @NotNull(message = "Unit price is required")
    @DecimalMin(value = "0.01", message = "Unit price must be greater than zero")
    private BigDecimal unitPrice;

    @Builder.Default
    private String currency = "INR";

    @Min(value = 1, message = "Minimum order quantity must be at least 1")
    @Builder.Default
    private Integer minOrderQuantity = 1;

    @Builder.Default
    private AvailabilityStatus availabilityStatus = AvailabilityStatus.IN_STOCK;

    private Integer availableStockQuantity;

    private Integer estimatedLeadDays;

    @Builder.Default
    private BigDecimal discountPercentage = BigDecimal.ZERO;

    @Builder.Default
    private BigDecimal estimatedShippingCost = BigDecimal.ZERO;

    @Builder.Default
    private BigDecimal taxRate = new BigDecimal("18.00");
}
