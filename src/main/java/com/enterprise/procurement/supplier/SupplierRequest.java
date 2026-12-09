package com.enterprise.procurement.supplier;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request payload for creating or updating a supplier.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Supplier creation and update request payload")
public class SupplierRequest {

    @NotBlank(message = "Legal name is required")
    @Size(max = 150, message = "Legal name must not exceed 150 characters")
    @Schema(example = "Apex Industrial Technologies Pvt Ltd", requiredMode = Schema.RequiredMode.REQUIRED)
    private String legalName;

    @Size(max = 150, message = "Trade name must not exceed 150 characters")
    @Schema(example = "Apex Tech")
    private String tradeName;

    @NotBlank(message = "Tax ID / GSTIN is required")
    @Size(max = 50, message = "Tax ID must not exceed 50 characters")
    @Schema(example = "29AAAAA0000A1Z5", requiredMode = Schema.RequiredMode.REQUIRED)
    private String taxId;

    @Size(max = 50, message = "Registration number must not exceed 50 characters")
    @Schema(example = "U72200KA2020PTC134567")
    private String registrationNumber;

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be a valid email address")
    @Size(max = 100, message = "Email must not exceed 100 characters")
    @Schema(example = "contact@apextech.com", requiredMode = Schema.RequiredMode.REQUIRED)
    private String email;

    @NotBlank(message = "Phone number is required")
    @Size(max = 25, message = "Phone must not exceed 25 characters")
    @Schema(example = "+91-9876543210", requiredMode = Schema.RequiredMode.REQUIRED)
    private String phone;

    @Size(max = 200)
    @Schema(example = "Plot 42, Electronic City Phase 1")
    private String addressLine1;

    @Size(max = 200)
    @Schema(example = "Hosur Road")
    private String addressLine2;

    @Size(max = 100)
    @Schema(example = "Bengaluru")
    private String city;

    @Size(max = 100)
    @Schema(example = "Karnataka")
    private String state;

    @Size(max = 100)
    @Schema(example = "India")
    private String country;

    @Size(max = 20)
    @Schema(example = "560100")
    private String postalCode;

    @Size(max = 100)
    @Schema(example = "Rajesh Sharma")
    private String contactPersonName;

    @Size(max = 25)
    @Schema(example = "+91-9876543211")
    private String contactPersonPhone;

    @Email(message = "Contact person email must be valid")
    @Size(max = 100)
    @Schema(example = "rajesh.s@apextech.com")
    private String contactPersonEmail;

    @Size(max = 50)
    @Schema(example = "919293949596")
    private String bankAccountNumber;

    @Size(max = 100)
    @Schema(example = "State Bank of India")
    private String bankName;

    @Size(max = 100)
    @Schema(example = "Electronic City Branch")
    private String bankBranch;

    @Size(max = 30)
    @Schema(example = "SBININBB123")
    private String bankSwiftBic;

    @NotNull(message = "Risk tier is required")
    @Schema(example = "LOW", requiredMode = Schema.RequiredMode.REQUIRED)
    private RiskTier riskTier;
}
