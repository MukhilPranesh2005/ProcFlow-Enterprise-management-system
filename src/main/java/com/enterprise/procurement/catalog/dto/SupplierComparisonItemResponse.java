package com.enterprise.procurement.catalog.dto;

import com.enterprise.procurement.catalog.AvailabilityStatus;
import com.enterprise.procurement.supplier.RiskTier;
import com.enterprise.procurement.supplier.SupplierStatus;
import lombok.*;

import java.math.BigDecimal;

/**
 * Detailed line-by-line comparison data for a supplier offering a product.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SupplierComparisonItemResponse {

    private Long supplierProductId;
    private Long supplierId;
    private String supplierCode;
    private String supplierLegalName;
    private SupplierStatus supplierStatus;
    private RiskTier supplierRiskTier;

    private boolean supplierEligible;
    private String ineligibilityReason;

    private BigDecimal unitPrice;
    private int requestedQuantity;
    private BigDecimal subtotal;
    private BigDecimal discountPercentage;
    private BigDecimal discountAmount;
    private BigDecimal taxRate;
    private BigDecimal taxAmount;
    private BigDecimal estimatedShippingCost;
    private BigDecimal estimatedTotalCost;
    private String currency;

    private int minOrderQuantity;
    private boolean moqSatisfied;

    private AvailabilityStatus availabilityStatus;
    private Integer availableStockQuantity;
    private Integer estimatedLeadDays;

    private BigDecimal performanceScore;
    private String performanceGrade;
    private String complianceStatus;

    private double recommendationScore;
    private boolean recommended;
    private String recommendationReason;
}
