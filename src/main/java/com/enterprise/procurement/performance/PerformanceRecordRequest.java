package com.enterprise.procurement.performance;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Supplier performance evaluation payload")
public class PerformanceRecordRequest {

    @NotNull(message = "Evaluation date is required")
    @PastOrPresent(message = "Evaluation date cannot be in the future")
    @Schema(example = "2026-10-10", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDate evaluationDate;

    @NotNull(message = "Quality score is required")
    @DecimalMin(value = "0.0", message = "Quality score must be between 0 and 100")
    @DecimalMax(value = "100.0", message = "Quality score must be between 0 and 100")
    @Schema(example = "92.50", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal qualityScore;

    @NotNull(message = "Delivery punctuality score is required")
    @DecimalMin(value = "0.0", message = "Delivery punctuality score must be between 0 and 100")
    @DecimalMax(value = "100.0", message = "Delivery punctuality score must be between 0 and 100")
    @Schema(example = "88.00", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal deliveryPunctualityScore;

    @NotNull(message = "Responsiveness score is required")
    @DecimalMin(value = "0.0", message = "Responsiveness score must be between 0 and 100")
    @DecimalMax(value = "100.0", message = "Responsiveness score must be between 0 and 100")
    @Schema(example = "95.00", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal responsivenessScore;

    @Size(max = 500)
    @Schema(example = "Consistent high quality hardware batches delivered on time.")
    private String remarks;

    @NotBlank(message = "Evaluator name / ID is required")
    @Size(max = 100)
    @Schema(example = "Priya Nair - QA Lead", requiredMode = Schema.RequiredMode.REQUIRED)
    private String evaluatedBy;
}
