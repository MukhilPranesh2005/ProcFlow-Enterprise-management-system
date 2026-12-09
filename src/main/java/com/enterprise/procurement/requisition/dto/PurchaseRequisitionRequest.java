package com.enterprise.procurement.requisition.dto;

import com.enterprise.procurement.requisition.RequisitionPriority;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PurchaseRequisitionRequest {

    @NotBlank(message = "Requisition title is required")
    private String title;

    private String description;

    @NotNull(message = "Department ID is required")
    private Long departmentId;

    @NotNull(message = "Category ID is required")
    private Long categoryId;

    private Long supplierId; // Optional suggested/designated vendor

    @NotBlank(message = "Requester name is required")
    private String requesterName;

    @NotBlank(message = "Requester email is required")
    @Email(message = "Must be a valid email format")
    private String requesterEmail;

    @Builder.Default
    private RequisitionPriority priority = RequisitionPriority.MEDIUM;

    @NotEmpty(message = "At least one requisition item is required")
    @Valid
    private List<RequisitionItemRequest> items;
}
