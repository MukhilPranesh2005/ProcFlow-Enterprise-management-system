package com.enterprise.procurement.performance;

import com.enterprise.procurement.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/suppliers")
@RequiredArgsConstructor
@Tag(name = "Supplier Performance Monitoring", description = "Endpoints for scoring quality, delivery punctuality, and responsiveness")
public class SupplierPerformanceController {

    private final SupplierPerformanceService performanceService;

    @PostMapping("/{supplierId}/performance")
    @Operation(summary = "Record a performance evaluation for a supplier")
    public ResponseEntity<ApiResponse<PerformanceRecordResponse>> recordEvaluation(
            @PathVariable Long supplierId,
            @Valid @RequestBody PerformanceRecordRequest request
    ) {
        PerformanceRecordResponse response = performanceService.recordEvaluation(supplierId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Supplier evaluation recorded successfully"));
    }

    @GetMapping("/{supplierId}/performance")
    @Operation(summary = "Get historical performance evaluations for a specific supplier")
    public ResponseEntity<ApiResponse<List<PerformanceRecordResponse>>> getSupplierEvaluations(@PathVariable Long supplierId) {
        List<PerformanceRecordResponse> response = performanceService.getSupplierEvaluations(supplierId);
        return ResponseEntity.ok(ApiResponse.success(response, "Evaluations retrieved successfully"));
    }

    @GetMapping("/{supplierId}/performance/summary")
    @Operation(summary = "Get aggregated scorecard and letter grade (A/B/C/D) for a supplier")
    public ResponseEntity<ApiResponse<SupplierPerformanceSummary>> getPerformanceSummary(@PathVariable Long supplierId) {
        SupplierPerformanceSummary response = performanceService.getSupplierPerformanceSummary(supplierId);
        return ResponseEntity.ok(ApiResponse.success(response, "Performance scorecard calculated successfully"));
    }

    @GetMapping("/performance")
    @Operation(summary = "Search evaluations across date ranges with pagination")
    public ResponseEntity<ApiResponse<Page<PerformanceRecordResponse>>> searchEvaluations(
            @RequestParam(required = false) Long supplierId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Page<PerformanceRecordResponse> response = performanceService.searchEvaluations(supplierId, startDate, endDate, page, size);
        return ResponseEntity.ok(ApiResponse.success(response, "Evaluations retrieved successfully"));
    }

    @DeleteMapping("/performance/{id}")
    @Operation(summary = "Delete an evaluation record")
    public ResponseEntity<ApiResponse<Void>> deleteEvaluation(@PathVariable Long id) {
        performanceService.deleteEvaluation(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Evaluation record deleted successfully"));
    }
}
