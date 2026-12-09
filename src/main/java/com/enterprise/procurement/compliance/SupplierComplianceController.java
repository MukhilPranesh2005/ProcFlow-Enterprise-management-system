package com.enterprise.procurement.compliance;

import com.enterprise.procurement.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/suppliers")
@RequiredArgsConstructor
@Tag(name = "Supplier Compliance Tracking", description = "Endpoints for managing certifications, regulatory compliance, and expiration alerts")
public class SupplierComplianceController {

    private final SupplierComplianceService complianceService;

    @PostMapping("/{supplierId}/compliance")
    @Operation(summary = "Register a compliance certificate for a supplier")
    public ResponseEntity<ApiResponse<ComplianceRecordResponse>> registerCertificate(
            @PathVariable Long supplierId,
            @Valid @RequestBody ComplianceRecordRequest request
    ) {
        ComplianceRecordResponse response = complianceService.registerCertificate(supplierId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Compliance certificate registered successfully"));
    }

    @GetMapping("/{supplierId}/compliance")
    @Operation(summary = "Get all certificates for a specific supplier")
    public ResponseEntity<ApiResponse<List<ComplianceRecordResponse>>> getSupplierCertificates(@PathVariable Long supplierId) {
        List<ComplianceRecordResponse> response = complianceService.getSupplierCertificates(supplierId);
        return ResponseEntity.ok(ApiResponse.success(response, "Supplier certificates retrieved successfully"));
    }

    @GetMapping("/compliance/expiring")
    @Operation(summary = "Alert endpoint: Get certificates expiring within the next N days (default: 30 days)")
    public ResponseEntity<ApiResponse<List<ComplianceRecordResponse>>> getExpiringCertificates(
            @RequestParam(defaultValue = "30") int daysThreshold
    ) {
        List<ComplianceRecordResponse> response = complianceService.getExpiringCertificates(daysThreshold);
        return ResponseEntity.ok(ApiResponse.success(response, "Expiring certificates retrieved successfully"));
    }

    @GetMapping("/compliance")
    @Operation(summary = "Search compliance certificates across suppliers with pagination and status filters")
    public ResponseEntity<ApiResponse<Page<ComplianceRecordResponse>>> searchCertificates(
            @RequestParam(required = false) Long supplierId,
            @RequestParam(required = false) ComplianceType complianceType,
            @RequestParam(required = false) ComplianceStatus status,
            @RequestParam(required = false) Boolean verified,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Page<ComplianceRecordResponse> response = complianceService.searchCertificates(supplierId, complianceType, status, verified, page, size);
        return ResponseEntity.ok(ApiResponse.success(response, "Compliance certificates retrieved successfully"));
    }

    @PatchMapping("/compliance/{id}/verify")
    @Operation(summary = "Mark a compliance certificate as verified by an auditor")
    public ResponseEntity<ApiResponse<ComplianceRecordResponse>> verifyCertificate(
            @PathVariable Long id,
            @RequestParam(required = false, defaultValue = "Compliance Officer") String verifiedBy
    ) {
        ComplianceRecordResponse response = complianceService.verifyCertificate(id, verifiedBy);
        return ResponseEntity.ok(ApiResponse.success(response, "Certificate marked as verified"));
    }

    @PatchMapping("/compliance/{id}/revoke")
    @Operation(summary = "Revoke a certificate (e.g., failed renewal or regulatory breach)")
    public ResponseEntity<ApiResponse<ComplianceRecordResponse>> revokeCertificate(
            @PathVariable Long id,
            @RequestParam(defaultValue = "Revoked due to non-compliance") String remarks
    ) {
        ComplianceRecordResponse response = complianceService.revokeCertificate(id, remarks);
        return ResponseEntity.ok(ApiResponse.success(response, "Certificate revoked successfully"));
    }

    @DeleteMapping("/compliance/{id}")
    @Operation(summary = "Delete a compliance record")
    public ResponseEntity<ApiResponse<Void>> deleteCertificate(@PathVariable Long id) {
        complianceService.deleteCertificate(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Compliance record deleted successfully"));
    }
}
