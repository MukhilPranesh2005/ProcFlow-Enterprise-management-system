package com.enterprise.procurement.requisition;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * Entity representing an individual approval step in the multi-tier workflow chain.
 */
@Entity
@Table(
        name = "requisition_approval_steps",
        indexes = {
                @Index(name = "idx_step_approver_email", columnList = "approver_email"),
                @Index(name = "idx_step_status", columnList = "step_status")
        }
)
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RequisitionApprovalStep {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "requisition_id", nullable = false)
    private PurchaseRequisition requisition;

    @Column(name = "approval_tier", nullable = false)
    private Integer approvalTier;

    @Column(name = "approver_role", nullable = false, length = 100)
    private String approverRole;

    @Column(name = "approver_email", nullable = false, length = 100)
    private String approverEmail;

    @Enumerated(EnumType.STRING)
    @Column(name = "step_status", nullable = false, length = 30)
    @Builder.Default
    private StepStatus stepStatus = StepStatus.WAITING;

    @Column(name = "action_comments", length = 500)
    private String actionComments;

    @Column(name = "action_timestamp")
    private LocalDateTime actionTimestamp;

    @Column(name = "step_order", nullable = false)
    private Integer stepOrder;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
