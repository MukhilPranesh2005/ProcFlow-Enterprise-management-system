package com.enterprise.procurement.catalog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductRequest {

    @Size(max = 50, message = "Product code cannot exceed 50 characters")
    private String productCode; // Optional; auto-generated if null

    @NotBlank(message = "Product name is required")
    @Size(max = 150, message = "Product name cannot exceed 150 characters")
    private String name;

    @Size(max = 1000, message = "Description cannot exceed 1000 characters")
    private String description;

    @NotNull(message = "Category ID is required")
    private Long categoryId;

    @Size(max = 2000, message = "Specifications cannot exceed 2000 characters")
    private String specifications;

    @Size(max = 30, message = "Unit of measure cannot exceed 30 characters")
    @Builder.Default
    private String unitOfMeasure = "UNITS";
}
