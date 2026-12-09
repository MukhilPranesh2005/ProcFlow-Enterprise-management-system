package com.enterprise.procurement.approval;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Approval rule response payload")
public class ApprovalHierarchyResponse {

    private Long id;
    private Long departmentId;
    private String departmentName;
    private String departmentCode;
    private Long categoryId;
    private String categoryName;
    private String categoryCode;
    private Integer approvalTier;
    private String approverRole;
    private String approverEmail;
    private BigDecimal minThresholdAmount;
    private BigDecimal maxThresholdAmount;
    private boolean active;
    private boolean autoApprovalAllowed;
    private BigDecimal maxAutoApprovalAmount;
    private boolean requiresBudgetCheck;
    private boolean requiresCategoryLimitCheck;
    private com.enterprise.procurement.supplier.RiskTier maxSupplierRiskTier;
    private boolean allowSelfApproval;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static ApprovalHierarchyResponse fromEntity(ApprovalHierarchy rule) {
        if (rule == null) {
            return null;
        }
        return ApprovalHierarchyResponse.builder()
                .id(rule.getId())
                .departmentId(rule.getDepartment() != null ? rule.getDepartment().getId() : null)
                .departmentName(rule.getDepartment() != null ? rule.getDepartment().getName() : "ALL DEPARTMENTS")
                .departmentCode(rule.getDepartment() != null ? rule.getDepartment().getDeptCode() : "GLOBAL")
                .categoryId(rule.getCategory() != null ? rule.getCategory().getId() : null)
                .categoryName(rule.getCategory() != null ? rule.getCategory().getName() : "ALL CATEGORIES")
                .categoryCode(rule.getCategory() != null ? rule.getCategory().getCategoryCode() : "GLOBAL")
                .approvalTier(rule.getApprovalTier())
                .approverRole(rule.getApproverRole())
                .approverEmail(rule.getApproverEmail())
                .minThresholdAmount(rule.getMinThresholdAmount())
                .maxThresholdAmount(rule.getMaxThresholdAmount())
                .active(rule.isActive())
                .autoApprovalAllowed(rule.isAutoApprovalAllowed())
                .maxAutoApprovalAmount(rule.getMaxAutoApprovalAmount())
                .requiresBudgetCheck(rule.isRequiresBudgetCheck())
                .requiresCategoryLimitCheck(rule.isRequiresCategoryLimitCheck())
                .maxSupplierRiskTier(rule.getMaxSupplierRiskTier())
                .allowSelfApproval(rule.isAllowSelfApproval())
                .createdAt(rule.getCreatedAt())
                .updatedAt(rule.getUpdatedAt())
                .build();
    }
}
