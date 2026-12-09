package com.enterprise.procurement.compliance;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Supplier compliance certificate response payload")
public class ComplianceRecordResponse {

    private Long id;
    private Long supplierId;
    private String supplierCode;
    private String supplierLegalName;
    private ComplianceType complianceType;
    private String certificateNumber;
    private String issuingAuthority;
    private LocalDate validFrom;
    private LocalDate validUntil;
    private ComplianceStatus status;
    private boolean verified;
    private String verifiedBy;
    private String documentUrl;
    private String remarks;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static ComplianceRecordResponse fromEntity(SupplierComplianceRecord record) {
        if (record == null) {
            return null;
        }
        return ComplianceRecordResponse.builder()
                .id(record.getId())
                .supplierId(record.getSupplier().getId())
                .supplierCode(record.getSupplier().getSupplierCode())
                .supplierLegalName(record.getSupplier().getLegalName())
                .complianceType(record.getComplianceType())
                .certificateNumber(record.getCertificateNumber())
                .issuingAuthority(record.getIssuingAuthority())
                .validFrom(record.getValidFrom())
                .validUntil(record.getValidUntil())
                .status(record.getStatus())
                .verified(record.isVerified())
                .verifiedBy(record.getVerifiedBy())
                .documentUrl(record.getDocumentUrl())
                .remarks(record.getRemarks())
                .createdAt(record.getCreatedAt())
                .updatedAt(record.getUpdatedAt())
                .build();
    }

    /**
     * Same as {@link #fromEntity} but computes the effective status based on the
     * current date without mutating the JPA-managed entity. Use this from
     * read-only transactions.
     */
    public static ComplianceRecordResponse fromEntityWithRefreshedStatus(SupplierComplianceRecord record) {
        if (record == null) {
            return null;
        }
        ComplianceStatus effectiveStatus = record.getStatus();
        if (effectiveStatus != ComplianceStatus.REVOKED && record.getValidUntil() != null) {
            java.time.LocalDate today = java.time.LocalDate.now();
            if (record.getValidUntil().isBefore(today)) {
                effectiveStatus = ComplianceStatus.EXPIRED;
            } else if (record.getValidUntil().isBefore(today.plusDays(30))) {
                effectiveStatus = ComplianceStatus.EXPIRING_SOON;
            } else {
                effectiveStatus = ComplianceStatus.VALID;
            }
        }
        return ComplianceRecordResponse.builder()
                .id(record.getId())
                .supplierId(record.getSupplier().getId())
                .supplierCode(record.getSupplier().getSupplierCode())
                .supplierLegalName(record.getSupplier().getLegalName())
                .complianceType(record.getComplianceType())
                .certificateNumber(record.getCertificateNumber())
                .issuingAuthority(record.getIssuingAuthority())
                .validFrom(record.getValidFrom())
                .validUntil(record.getValidUntil())
                .status(effectiveStatus)
                .verified(record.isVerified())
                .verifiedBy(record.getVerifiedBy())
                .documentUrl(record.getDocumentUrl())
                .remarks(record.getRemarks())
                .createdAt(record.getCreatedAt())
                .updatedAt(record.getUpdatedAt())
                .build();
    }
}
