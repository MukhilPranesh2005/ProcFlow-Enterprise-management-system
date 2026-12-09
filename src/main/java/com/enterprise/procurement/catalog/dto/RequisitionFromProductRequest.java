package com.enterprise.procurement.catalog.dto;

import com.enterprise.procurement.requisition.RequisitionPriority;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RequisitionFromProductRequest {

    @NotNull(message = "Product ID is required")
    private Long productId;

    @NotNull(message = "Selected supplier ID is required")
    private Long supplierId;

    @NotNull(message = "Quantity is required")
    @Min(value = 1, message = "Quantity must be at least 1")
    private Integer quantity;

    @NotNull(message = "Department ID is required")
    private Long departmentId;

    private String title;
    private String description;

    @NotBlank(message = "Requester name is required")
    private String requesterName;

    @NotBlank(message = "Requester email is required")
    private String requesterEmail;

    @Builder.Default
    private RequisitionPriority priority = RequisitionPriority.MEDIUM;

    private LocalDate requiredByDate;
}
