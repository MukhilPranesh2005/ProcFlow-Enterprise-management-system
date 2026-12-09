package com.enterprise.procurement.catalog.dto;

import lombok.*;

import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductCatalogMetricsResponse {

    private long totalCatalogProducts;
    private long totalSupplierOfferings;
    private long productsWithVerifiedAvailability;
    private long productsWithoutEligibleSuppliers;
    private long outOfStockOfferings;
    private Map<String, Long> productsByCategory;
}
