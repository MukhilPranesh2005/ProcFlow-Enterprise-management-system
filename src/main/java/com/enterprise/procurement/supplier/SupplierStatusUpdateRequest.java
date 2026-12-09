package com.enterprise.procurement.supplier;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request payload for transitioning a supplier's status.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Supplier status lifecycle update payload")
public class SupplierStatusUpdateRequest {

    @NotNull(message = "Target status is required")
    @Schema(example = "ACTIVE", requiredMode = Schema.RequiredMode.REQUIRED)
    private SupplierStatus targetStatus;

    @Size(max = 500, message = "Remarks cannot exceed 500 characters")
    @Schema(example = "All verification checks passed successfully.")
    private String remarks;
}
