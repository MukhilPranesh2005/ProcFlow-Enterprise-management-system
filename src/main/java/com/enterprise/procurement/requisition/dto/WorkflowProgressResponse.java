package com.enterprise.procurement.requisition.dto;

import com.enterprise.procurement.requisition.RequisitionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * Real-time workflow progress monitoring projection.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkflowProgressResponse {

    private Long requisitionId;
    private String requisitionNumber;
    private String title;
    private RequisitionStatus status;
    private BigDecimal totalEstimatedAmount;

    private int totalApprovalTiers;
    private int completedTiers;
    private double progressPercentage;

    private Integer currentPendingTier;
    private String currentPendingApproverRole;
    private String currentPendingApproverEmail;

    private boolean complianceReviewRequired;
    private String workflowMessage;

    private List<ApprovalStepResponse> approvalSteps;
    private List<AuditLogResponse> auditTrail;
}
