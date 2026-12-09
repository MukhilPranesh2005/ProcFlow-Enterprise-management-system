package com.enterprise.procurement.supplier;

import com.enterprise.procurement.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST Controller exposing Supplier Master Data operations.
 */
@RestController
@RequestMapping("/api/v1/suppliers")
@RequiredArgsConstructor
@Tag(name = "Supplier Management", description = "Endpoints for managing supplier registration, profiles, and lifecycle")
public class SupplierController {

    private final SupplierService supplierService;

    @PostMapping
    @Operation(summary = "Register a new supplier", description = "Creates a new supplier master record in DRAFT status with an auto-generated supplier code")
    public ResponseEntity<ApiResponse<SupplierResponse>> createSupplier(@Valid @RequestBody SupplierRequest request) {
        SupplierResponse response = supplierService.createSupplier(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Supplier registered successfully in DRAFT status"));
    }

    @GetMapping
    @Operation(summary = "Retrieve suppliers with pagination, filtering, and search")
    public ResponseEntity<ApiResponse<Page<SupplierResponse>>> getAllSuppliers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) SupplierStatus status,
            @RequestParam(required = false) RiskTier riskTier
    ) {
        Page<SupplierResponse> response = supplierService.getAllSuppliers(page, size, sortBy, sortDir, search, status, riskTier);
        return ResponseEntity.ok(ApiResponse.success(response, "Suppliers retrieved successfully"));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get supplier by primary ID")
    public ResponseEntity<ApiResponse<SupplierResponse>> getSupplierById(@PathVariable Long id) {
        SupplierResponse response = supplierService.getSupplierById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Supplier details retrieved successfully"));
    }

    @GetMapping("/code/{code}")
    @Operation(summary = "Get supplier by unique supplier code (e.g. SUP-00102)")
    public ResponseEntity<ApiResponse<SupplierResponse>> getSupplierByCode(@PathVariable String code) {
        SupplierResponse response = supplierService.getSupplierByCode(code);
        return ResponseEntity.ok(ApiResponse.success(response, "Supplier details retrieved successfully"));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update supplier profile details")
    public ResponseEntity<ApiResponse<SupplierResponse>> updateSupplier(
            @PathVariable Long id,
            @Valid @RequestBody SupplierRequest request
    ) {
        SupplierResponse response = supplierService.updateSupplier(id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Supplier profile updated successfully"));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Transition supplier lifecycle status (e.g., DRAFT -> PENDING_APPROVAL -> ACTIVE)")
    public ResponseEntity<ApiResponse<SupplierResponse>> updateSupplierStatus(
            @PathVariable Long id,
            @Valid @RequestBody SupplierStatusUpdateRequest request
    ) {
        SupplierResponse response = supplierService.updateSupplierStatus(id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Supplier status transitioned successfully to " + request.getTargetStatus()));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Decommission (soft-delete) a supplier")
    public ResponseEntity<ApiResponse<Void>> deleteSupplier(@PathVariable Long id) {
        supplierService.deleteSupplier(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Supplier decommissioned successfully"));
    }
}
