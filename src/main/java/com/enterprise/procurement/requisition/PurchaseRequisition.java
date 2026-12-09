package com.enterprise.procurement.requisition;

import com.enterprise.procurement.category.Category;
import com.enterprise.procurement.department.Department;
import com.enterprise.procurement.supplier.Supplier;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Core Purchase Requisition aggregate entity managing requisition lifecycle,
 * line items, dynamic multi-tier approval chains, and audit logs.
 */
@Entity
@Table(
        name = "purchase_requisitions",
        indexes = {
                @Index(name = "idx_pr_number", columnList = "requisition_number", unique = true),
                @Index(name = "idx_pr_status", columnList = "status"),
                @Index(name = "idx_pr_dept", columnList = "department_id"),
                @Index(name = "idx_pr_requester", columnList = "requester_email")
        }
)
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseRequisition {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "requisition_number", nullable = false, unique = true, length = 50)
    private String requisitionNumber;

    @Column(name = "title", nullable = false, length = 150)
    private String title;

    @Column(name = "description", length = 1000)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id")
    private Supplier supplier;

    @Column(name = "requester_name", nullable = false, length = 100)
    private String requesterName;

    @Column(name = "requester_email", nullable = false, length = 100)
    private String requesterEmail;

    @Column(name = "total_estimated_amount", nullable = false, precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal totalEstimatedAmount = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false, length = 20)
    @Builder.Default
    private RequisitionPriority priority = RequisitionPriority.MEDIUM;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    @Builder.Default
    private RequisitionStatus status = RequisitionStatus.DRAFT;

    @Column(name = "current_approval_tier")
    private Integer currentApprovalTier;

    @Column(name = "submission_date")
    private LocalDateTime submissionDate;

    @Column(name = "approval_date")
    private LocalDateTime approvalDate;

    @Column(name = "rejection_reason", length = 500)
    private String rejectionReason;

    // Foundation hook for Module 3: Purchase Order Management
    @Column(name = "associated_po_number", length = 50)
    private String associatedPoNumber;

    @OneToMany(mappedBy = "requisition", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<PurchaseRequisitionItem> items = new ArrayList<>();

    @OneToMany(mappedBy = "requisition", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("stepOrder ASC")
    @Builder.Default
    private List<RequisitionApprovalStep> approvalSteps = new ArrayList<>();

    @OneToMany(mappedBy = "requisition", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("timestamp ASC")
    @Builder.Default
    private List<RequisitionAuditLog> auditLogs = new ArrayList<>();

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Version
    @Column(name = "version")
    private Long version;

    public void addItem(PurchaseRequisitionItem item) {
        items.add(item);
        item.setRequisition(this);
        recalculateTotal();
    }

    public void removeItem(PurchaseRequisitionItem item) {
        items.remove(item);
        item.setRequisition(null);
        recalculateTotal();
    }

    public void addApprovalStep(RequisitionApprovalStep step) {
        approvalSteps.add(step);
        step.setRequisition(this);
    }

    public void addAuditLog(RequisitionAuditLog log) {
        auditLogs.add(log);
        log.setRequisition(this);
    }

    public void recalculateTotal() {
        this.totalEstimatedAmount = items.stream()
                .map(i -> i.getTotalPrice() != null ? i.getTotalPrice() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
