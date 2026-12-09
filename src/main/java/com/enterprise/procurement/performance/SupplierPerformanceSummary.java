package com.enterprise.procurement.performance;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Aggregated performance score summary for a supplier")
public class SupplierPerformanceSummary {

    private Long supplierId;
    private String supplierCode;
    private String supplierLegalName;
    private long totalEvaluations;
    private BigDecimal averageQualityScore;
    private BigDecimal averageDeliveryScore;
    private BigDecimal averageResponsivenessScore;
    private BigDecimal averageOverallRating;
    private String performanceGrade; // 'A' (>=90), 'B' (80-89), 'C' (70-79), 'D' (<70)
}
