package com.enterprise.procurement.requisition.dto;

import com.enterprise.procurement.requisition.RequisitionApprovalStep;
import com.enterprise.procurement.requisition.StepStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApprovalStepResponse {

    private Long id;
    private Integer approvalTier;
    private String approverRole;
    private String approverEmail;
    private StepStatus stepStatus;
    private String actionComments;
    private LocalDateTime actionTimestamp;
    private Integer stepOrder;

    public static ApprovalStepResponse fromEntity(RequisitionApprovalStep step) {
        if (step == null) return null;
        return ApprovalStepResponse.builder()
                .id(step.getId())
                .approvalTier(step.getApprovalTier())
                .approverRole(step.getApproverRole())
                .approverEmail(step.getApproverEmail())
                .stepStatus(step.getStepStatus())
                .actionComments(step.getActionComments())
                .actionTimestamp(step.getActionTimestamp())
                .stepOrder(step.getStepOrder())
                .build();
    }
}
