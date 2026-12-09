package com.enterprise.procurement.requisition.dto;

import com.enterprise.procurement.requisition.PurchaseRequisition;
import com.enterprise.procurement.requisition.RequisitionPriority;
import com.enterprise.procurement.requisition.RequisitionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PurchaseRequisitionResponse {

    private Long id;
    private String requisitionNumber;
    private String title;
    private String description;

    // Department reference
    private Long departmentId;
    private String departmentName;
    private String departmentCode;

    // Category reference
    private Long categoryId;
    private String categoryName;
    private String categoryCode;

    // Supplier reference (if designated)
    private Long supplierId;
    private String supplierCode;
    private String supplierName;
    private String supplierStatus;

    private String requesterName;
    private String requesterEmail;
    private BigDecimal totalEstimatedAmount;
    private RequisitionPriority priority;
    private RequisitionStatus status;
    private Integer currentApprovalTier;

    private LocalDateTime submissionDate;
    private LocalDateTime approvalDate;
    private String rejectionReason;
    private String associatedPoNumber; // Module 3 hook

    private List<RequisitionItemResponse> items;
    private List<ApprovalStepResponse> approvalSteps;
    private List<AuditLogResponse> auditLogs;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static PurchaseRequisitionResponse fromEntity(PurchaseRequisition entity) {
        if (entity == null) return null;

        return PurchaseRequisitionResponse.builder()
                .id(entity.getId())
                .requisitionNumber(entity.getRequisitionNumber())
                .title(entity.getTitle())
                .description(entity.getDescription())
                .departmentId(entity.getDepartment() != null ? entity.getDepartment().getId() : null)
                .departmentName(entity.getDepartment() != null ? entity.getDepartment().getName() : null)
                .departmentCode(entity.getDepartment() != null ? entity.getDepartment().getDeptCode() : null)
                .categoryId(entity.getCategory() != null ? entity.getCategory().getId() : null)
                .categoryName(entity.getCategory() != null ? entity.getCategory().getName() : null)
                .categoryCode(entity.getCategory() != null ? entity.getCategory().getCategoryCode() : null)
                .supplierId(entity.getSupplier() != null ? entity.getSupplier().getId() : null)
                .supplierCode(entity.getSupplier() != null ? entity.getSupplier().getSupplierCode() : null)
                .supplierName(entity.getSupplier() != null ? entity.getSupplier().getLegalName() : null)
                .supplierStatus(entity.getSupplier() != null && entity.getSupplier().getStatus() != null ? entity.getSupplier().getStatus().name() : null)
                .requesterName(entity.getRequesterName())
                .requesterEmail(entity.getRequesterEmail())
                .totalEstimatedAmount(entity.getTotalEstimatedAmount())
                .priority(entity.getPriority())
                .status(entity.getStatus())
                .currentApprovalTier(entity.getCurrentApprovalTier())
                .submissionDate(entity.getSubmissionDate())
                .approvalDate(entity.getApprovalDate())
                .rejectionReason(entity.getRejectionReason())
                .associatedPoNumber(entity.getAssociatedPoNumber())
                .items(entity.getItems() != null
                        ? entity.getItems().stream().map(RequisitionItemResponse::fromEntity).toList()
                        : Collections.emptyList())
                .approvalSteps(entity.getApprovalSteps() != null
                        ? entity.getApprovalSteps().stream().map(ApprovalStepResponse::fromEntity).toList()
                        : Collections.emptyList())
                .auditLogs(entity.getAuditLogs() != null
                        ? entity.getAuditLogs().stream().map(AuditLogResponse::fromEntity).toList()
                        : Collections.emptyList())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
