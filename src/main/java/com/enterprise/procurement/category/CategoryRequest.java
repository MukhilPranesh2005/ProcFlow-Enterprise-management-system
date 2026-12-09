package com.enterprise.procurement.category;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Request payload for creating/updating a procurement category.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Category creation and update payload")
public class CategoryRequest {

    @NotBlank(message = "Category code is required")
    @Size(max = 50, message = "Category code must not exceed 50 characters")
    @Schema(example = "CAT-IT-HW", requiredMode = Schema.RequiredMode.REQUIRED)
    private String categoryCode;

    @NotBlank(message = "Category name is required")
    @Size(max = 100, message = "Category name must not exceed 100 characters")
    @Schema(example = "IT Hardware & Equipment", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    @Size(max = 500)
    @Schema(example = "Computers, servers, networking peripherals, and accessories")
    private String description;

    @Schema(description = "Parent category ID for hierarchical nesting (null for root categories)", example = "1")
    private Long parentCategoryId;

    @DecimalMin(value = "0.0", inclusive = true, message = "Spending limit must be non-negative")
    @Schema(example = "5000000.00")
    private BigDecimal spendingLimit;

    @Builder.Default
    private Boolean active = true;
}
