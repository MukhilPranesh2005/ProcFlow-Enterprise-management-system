package com.enterprise.procurement.performance;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Supplier performance evaluation response")
public class PerformanceRecordResponse {

    private Long id;
    private Long supplierId;
    private String supplierCode;
    private String supplierLegalName;
    private LocalDate evaluationDate;
    private BigDecimal qualityScore;
    private BigDecimal deliveryPunctualityScore;
    private BigDecimal responsivenessScore;
    private BigDecimal overallRating;
    private String remarks;
    private String evaluatedBy;
    private LocalDateTime createdAt;

    public static PerformanceRecordResponse fromEntity(SupplierPerformanceRecord record) {
        if (record == null) {
            return null;
        }
        return PerformanceRecordResponse.builder()
                .id(record.getId())
                .supplierId(record.getSupplier().getId())
                .supplierCode(record.getSupplier().getSupplierCode())
                .supplierLegalName(record.getSupplier().getLegalName())
                .evaluationDate(record.getEvaluationDate())
                .qualityScore(record.getQualityScore())
                .deliveryPunctualityScore(record.getDeliveryPunctualityScore())
                .responsivenessScore(record.getResponsivenessScore())
                .overallRating(record.getOverallRating())
                .remarks(record.getRemarks())
                .evaluatedBy(record.getEvaluatedBy())
                .createdAt(record.getCreatedAt())
                .build();
    }
}
