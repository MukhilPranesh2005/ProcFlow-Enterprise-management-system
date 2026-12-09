package com.enterprise.procurement.supplier;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Standard response projection DTO for supplier records.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Supplier response projection payload")
public class SupplierResponse {

    private Long id;
    private String supplierCode;
    private String legalName;
    private String tradeName;
    private String taxId;
    private String registrationNumber;
    private String email;
    private String phone;
    private String addressLine1;
    private String addressLine2;
    private String city;
    private String state;
    private String country;
    private String postalCode;
    private String contactPersonName;
    private String contactPersonPhone;
    private String contactPersonEmail;
    private String bankAccountNumber;
    private String bankName;
    private String bankBranch;
    private String bankSwiftBic;
    private SupplierStatus status;
    private RiskTier riskTier;
    private String statusRemarks;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static SupplierResponse fromEntity(Supplier supplier) {
        if (supplier == null) {
            return null;
        }
        return SupplierResponse.builder()
                .id(supplier.getId())
                .supplierCode(supplier.getSupplierCode())
                .legalName(supplier.getLegalName())
                .tradeName(supplier.getTradeName())
                .taxId(supplier.getTaxId())
                .registrationNumber(supplier.getRegistrationNumber())
                .email(supplier.getEmail())
                .phone(supplier.getPhone())
                .addressLine1(supplier.getAddressLine1())
                .addressLine2(supplier.getAddressLine2())
                .city(supplier.getCity())
                .state(supplier.getState())
                .country(supplier.getCountry())
                .postalCode(supplier.getPostalCode())
                .contactPersonName(supplier.getContactPersonName())
                .contactPersonPhone(supplier.getContactPersonPhone())
                .contactPersonEmail(supplier.getContactPersonEmail())
                .bankAccountNumber(supplier.getBankAccountNumber())
                .bankName(supplier.getBankName())
                .bankBranch(supplier.getBankBranch())
                .bankSwiftBic(supplier.getBankSwiftBic())
                .status(supplier.getStatus())
                .riskTier(supplier.getRiskTier())
                .statusRemarks(supplier.getStatusRemarks())
                .createdAt(supplier.getCreatedAt())
                .updatedAt(supplier.getUpdatedAt())
                .build();
    }
}
