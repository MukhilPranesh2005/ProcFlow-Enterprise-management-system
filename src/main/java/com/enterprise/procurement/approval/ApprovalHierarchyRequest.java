package com.enterprise.procurement.approval;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Approval rule creation and update payload")
public class ApprovalHierarchyRequest {

    @Schema(description = "Optional Department ID (null applies across all departments)", example = "1")
    private Long departmentId;

    @Schema(description = "Optional Category ID (null applies across all categories)", example = "1")
    private Long categoryId;

    @NotNull(message = "Approval tier is required")
    @Min(value = 1, message = "Approval tier must be at least 1")
    @Schema(example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer approvalTier;

    @NotBlank(message = "Approver role is required")
    @Schema(example = "DEPARTMENT_HEAD", requiredMode = Schema.RequiredMode.REQUIRED)
    private String approverRole;

    @NotBlank(message = "Approver email is required")
    @Email(message = "Approver email must be valid")
    @Schema(example = "dept.head@enterprise.com", requiredMode = Schema.RequiredMode.REQUIRED)
    private String approverEmail;

    @NotNull(message = "Minimum threshold amount is required")
    @DecimalMin(value = "0.0", inclusive = true, message = "Minimum threshold must be non-negative")
    @Schema(example = "0.00", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal minThresholdAmount;

    @DecimalMin(value = "0.0", inclusive = true, message = "Maximum threshold must be non-negative")
    @Schema(example = "50000.00", description = "Null indicates unbounded maximum threshold")
    private BigDecimal maxThresholdAmount;

    @Builder.Default
    private Boolean active = true;

    @Builder.Default
    private Boolean autoApprovalAllowed = false;

    private BigDecimal maxAutoApprovalAmount;

    @Builder.Default
    private Boolean requiresBudgetCheck = true;

    @Builder.Default
    private Boolean requiresCategoryLimitCheck = true;

    @Builder.Default
    private com.enterprise.procurement.supplier.RiskTier maxSupplierRiskTier = com.enterprise.procurement.supplier.RiskTier.LOW;

    @Builder.Default
    private Boolean allowSelfApproval = false;
}
