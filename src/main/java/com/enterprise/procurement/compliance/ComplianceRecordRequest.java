package com.enterprise.procurement.compliance;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Supplier compliance certificate registration payload")
public class ComplianceRecordRequest {

    @NotNull(message = "Compliance type is required")
    @Schema(example = "ISO_9001", requiredMode = Schema.RequiredMode.REQUIRED)
    private ComplianceType complianceType;

    @NotBlank(message = "Certificate number is required")
    @Size(max = 100)
    @Schema(example = "CERT-ISO9001-2024-8841", requiredMode = Schema.RequiredMode.REQUIRED)
    private String certificateNumber;

    @Size(max = 150)
    @Schema(example = "Bureau Veritas Certification")
    private String issuingAuthority;

    @Schema(example = "2024-01-01")
    private LocalDate validFrom;

    @NotNull(message = "Expiry date (valid until) is required")
    @Schema(example = "2027-12-31", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDate validUntil;

    @Builder.Default
    private Boolean verified = false;

    @Size(max = 100)
    @Schema(example = "Compliance Audit Officer")
    private String verifiedBy;

    @Size(max = 300)
    @Schema(example = "https://documents.enterprise.com/certs/iso9001-apex.pdf")
    private String documentUrl;

    @Size(max = 500)
    @Schema(example = "Annual audit completed without non-conformance.")
    private String remarks;
}
