package com.enterprise.procurement.approval;

import com.enterprise.procurement.category.Category;
import com.enterprise.procurement.department.Department;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Entity configuring tiered approval rules based on department, category, and monetary threshold.
 */
@Entity
@Table(
        name = "approval_hierarchies",
        indexes = {
                @Index(name = "idx_tier", columnList = "approval_tier"),
                @Index(name = "idx_appr_active", columnList = "is_active")
        }
)
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApprovalHierarchy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department department;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    @Column(name = "approval_tier", nullable = false)
    private Integer approvalTier; // 1 = First Level, 2 = Second Level, etc.

    @Column(name = "approver_role", nullable = false, length = 100)
    private String approverRole;

    @Column(name = "approver_email", nullable = false, length = 100)
    private String approverEmail;

    @Column(name = "min_threshold_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal minThresholdAmount;

    @Column(name = "max_threshold_amount", precision = 15, scale = 2)
    private BigDecimal maxThresholdAmount; // null indicates unbounded upper limit

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean active = true;

    @Column(name = "auto_approval_allowed", nullable = false)
    @Builder.Default
    private boolean autoApprovalAllowed = false;

    @Column(name = "max_auto_approval_amount", precision = 15, scale = 2)
    private BigDecimal maxAutoApprovalAmount;

    @Column(name = "requires_budget_check", nullable = false)
    @Builder.Default
    private boolean requiresBudgetCheck = true;

    @Column(name = "requires_category_limit_check", nullable = false)
    @Builder.Default
    private boolean requiresCategoryLimitCheck = true;

    @Enumerated(EnumType.STRING)
    @Column(name = "max_supplier_risk_tier", length = 20)
    @Builder.Default
    private com.enterprise.procurement.supplier.RiskTier maxSupplierRiskTier = com.enterprise.procurement.supplier.RiskTier.LOW;

    @Column(name = "allow_self_approval", nullable = false)
    @Builder.Default
    private boolean allowSelfApproval = false;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
