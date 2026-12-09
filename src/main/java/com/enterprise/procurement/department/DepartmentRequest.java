package com.enterprise.procurement.department;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Department creation and update payload")
public class DepartmentRequest {

    @NotBlank(message = "Department code is required")
    @Size(max = 30, message = "Department code must not exceed 30 characters")
    @Schema(example = "DEP-IT", requiredMode = Schema.RequiredMode.REQUIRED)
    private String deptCode;

    @NotBlank(message = "Department name is required")
    @Size(max = 100, message = "Department name must not exceed 100 characters")
    @Schema(example = "Information Technology", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    @NotBlank(message = "Cost center code is required")
    @Size(max = 50, message = "Cost center code must not exceed 50 characters")
    @Schema(example = "CC-IT-901", requiredMode = Schema.RequiredMode.REQUIRED)
    private String costCenterCode;

    @NotBlank(message = "Head of department email is required")
    @Email(message = "Head of department email must be valid")
    @Size(max = 100)
    @Schema(example = "hod.it@enterprise.com", requiredMode = Schema.RequiredMode.REQUIRED)
    private String headOfDepartmentEmail;

    @DecimalMin(value = "0.0", inclusive = true, message = "Budget allocation must be non-negative")
    @Schema(example = "25000000.00")
    private BigDecimal budgetAllocation;

    @Builder.Default
    private Boolean active = true;
}
