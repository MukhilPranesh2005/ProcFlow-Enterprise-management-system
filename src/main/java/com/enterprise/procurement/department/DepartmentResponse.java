package com.enterprise.procurement.department;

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
@Schema(description = "Department response payload")
public class DepartmentResponse {

    private Long id;
    private String deptCode;
    private String name;
    private String costCenterCode;
    private String headOfDepartmentEmail;
    private BigDecimal budgetAllocation;
    private boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static DepartmentResponse fromEntity(Department dept) {
        if (dept == null) {
            return null;
        }
        return DepartmentResponse.builder()
                .id(dept.getId())
                .deptCode(dept.getDeptCode())
                .name(dept.getName())
                .costCenterCode(dept.getCostCenterCode())
                .headOfDepartmentEmail(dept.getHeadOfDepartmentEmail())
                .budgetAllocation(dept.getBudgetAllocation())
                .active(dept.isActive())
                .createdAt(dept.getCreatedAt())
                .updatedAt(dept.getUpdatedAt())
                .build();
    }
}
