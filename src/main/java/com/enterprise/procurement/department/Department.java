package com.enterprise.procurement.department;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Domain entity representing an internal organizational department.
 */
@Entity
@Table(
        name = "departments",
        indexes = {
                @Index(name = "idx_dept_code", columnList = "dept_code", unique = true),
                @Index(name = "idx_cost_center", columnList = "cost_center_code")
        }
)
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Department {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "dept_code", nullable = false, unique = true, length = 30)
    private String deptCode;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "cost_center_code", nullable = false, length = 50)
    private String costCenterCode;

    @Column(name = "head_of_department_email", nullable = false, length = 100)
    private String headOfDepartmentEmail;

    @Column(name = "budget_allocation", precision = 15, scale = 2)
    private BigDecimal budgetAllocation;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean active = true;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
