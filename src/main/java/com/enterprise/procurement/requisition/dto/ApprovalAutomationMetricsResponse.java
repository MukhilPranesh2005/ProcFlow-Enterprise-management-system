package com.enterprise.procurement.requisition.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApprovalAutomationMetricsResponse {

    private long totalRequisitions;
    private long totalSubmittedRequisitions;
    private long automaticallyApprovedRequisitions;
    private long awaitingHumanApprovalRequisitions;
    private long blockedByComplianceOrBudget;
    private long totalEligibleForAutoApproval;
    private double automaticApprovalRate; // (autoApproved / eligible) * 100
    private double averageApprovalWaitingTimeMinutes;
    private String averageApprovalWaitingTimeFormatted;
}
