package com.enterprise.procurement.catalog.dto;

import lombok.*;

import java.util.List;

/**
 * Multi-supplier comparison result for a product at a given quantity.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductSupplierComparisonResponse {

    private Long productId;
    private String productCode;
    private String productName;
    private String categoryName;
    private String specifications;
    private int requestedQuantity;
    private String currency;
    private List<SupplierComparisonItemResponse> suppliers;
    private Long recommendedSupplierId;
    private String recommendedSupplierName;
    private String recommendationSummary;
}
