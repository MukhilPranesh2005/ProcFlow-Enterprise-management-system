package com.enterprise.procurement.catalog.dto;

import com.enterprise.procurement.catalog.AvailabilityStatus;
import com.enterprise.procurement.catalog.SupplierProduct;
import com.enterprise.procurement.supplier.RiskTier;
import com.enterprise.procurement.supplier.SupplierStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SupplierProductResponse {

    private Long id;
    private Long productId;
    private String productCode;
    private String productName;
    private Long supplierId;
    private String supplierCode;
    private String supplierLegalName;
    private SupplierStatus supplierStatus;
    private RiskTier supplierRiskTier;
    private boolean supplierEligible;
    private BigDecimal unitPrice;
    private String currency;
    private Integer minOrderQuantity;
    private AvailabilityStatus availabilityStatus;
    private Integer availableStockQuantity;
    private Integer estimatedLeadDays;
    private BigDecimal discountPercentage;
    private BigDecimal estimatedShippingCost;
    private BigDecimal taxRate;
    private boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static SupplierProductResponse fromEntity(SupplierProduct sp) {
        boolean eligible = sp.getSupplier() != null &&
                sp.getSupplier().getStatus() == SupplierStatus.ACTIVE &&
                !sp.getSupplier().isDeleted();

        return SupplierProductResponse.builder()
                .id(sp.getId())
                .productId(sp.getProduct().getId())
                .productCode(sp.getProduct().getProductCode())
                .productName(sp.getProduct().getName())
                .supplierId(sp.getSupplier().getId())
                .supplierCode(sp.getSupplier().getSupplierCode())
                .supplierLegalName(sp.getSupplier().getLegalName())
                .supplierStatus(sp.getSupplier().getStatus())
                .supplierRiskTier(sp.getSupplier().getRiskTier())
                .supplierEligible(eligible)
                .unitPrice(sp.getUnitPrice())
                .currency(sp.getCurrency())
                .minOrderQuantity(sp.getMinOrderQuantity())
                .availabilityStatus(sp.getAvailabilityStatus())
                .availableStockQuantity(sp.getAvailableStockQuantity())
                .estimatedLeadDays(sp.getEstimatedLeadDays())
                .discountPercentage(sp.getDiscountPercentage())
                .estimatedShippingCost(sp.getEstimatedShippingCost())
                .taxRate(sp.getTaxRate())
                .active(sp.isActive())
                .createdAt(sp.getCreatedAt())
                .updatedAt(sp.getUpdatedAt())
                .build();
    }
}
