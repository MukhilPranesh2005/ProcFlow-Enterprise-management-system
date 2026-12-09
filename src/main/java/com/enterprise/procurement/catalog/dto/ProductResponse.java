package com.enterprise.procurement.catalog.dto;

import com.enterprise.procurement.catalog.Product;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductResponse {

    private Long id;
    private String productCode;
    private String name;
    private String description;
    private Long categoryId;
    private String categoryCode;
    private String categoryName;
    private String specifications;
    private String unitOfMeasure;
    private boolean active;
    private int totalSupplierOfferings;
    private int eligibleSupplierOfferings;
    private BigDecimal startingPrice; // Lowest price among active offerings
    private String currency;
    private List<SupplierProductResponse> offerings;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static ProductResponse fromEntity(Product product) {
        return fromEntity(product, true);
    }

    public static ProductResponse fromEntity(Product product, boolean includeOfferings) {
        List<SupplierProductResponse> offeringDtos = product.getSupplierOfferings() != null
                ? product.getSupplierOfferings().stream()
                        .filter(sp -> sp.isActive())
                        .map(SupplierProductResponse::fromEntity)
                        .toList()
                : Collections.emptyList();

        int eligibleCount = (int) offeringDtos.stream().filter(SupplierProductResponse::isSupplierEligible).count();

        BigDecimal lowestPrice = offeringDtos.stream()
                .filter(SupplierProductResponse::isSupplierEligible)
                .map(SupplierProductResponse::getUnitPrice)
                .min(BigDecimal::compareTo)
                .orElse(null);

        String curr = offeringDtos.isEmpty() ? "INR" : offeringDtos.get(0).getCurrency();

        return ProductResponse.builder()
                .id(product.getId())
                .productCode(product.getProductCode())
                .name(product.getName())
                .description(product.getDescription())
                .categoryId(product.getCategory().getId())
                .categoryCode(product.getCategory().getCategoryCode())
                .categoryName(product.getCategory().getName())
                .specifications(product.getSpecifications())
                .unitOfMeasure(product.getUnitOfMeasure())
                .active(product.isActive())
                .totalSupplierOfferings(offeringDtos.size())
                .eligibleSupplierOfferings(eligibleCount)
                .startingPrice(lowestPrice)
                .currency(curr)
                .offerings(includeOfferings ? offeringDtos : null)
                .createdAt(product.getCreatedAt())
                .updatedAt(product.getUpdatedAt())
                .build();
    }
}
