package com.enterprise.procurement.approval;

import com.enterprise.procurement.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/approval-hierarchies")
@RequiredArgsConstructor
@Tag(name = "Approval Hierarchy Management", description = "Endpoints for defining tiered approval matrices and resolving approver chains")
public class ApprovalHierarchyController {

    private final ApprovalHierarchyService approvalService;

    @PostMapping
    @Operation(summary = "Create an approval matrix rule")
    public ResponseEntity<ApiResponse<ApprovalHierarchyResponse>> createRule(@Valid @RequestBody ApprovalHierarchyRequest request) {
        ApprovalHierarchyResponse response = approvalService.createRule(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Approval rule created successfully"));
    }

    @GetMapping
    @Operation(summary = "List approval rules with optional department, category, and active status filters")
    public ResponseEntity<ApiResponse<Page<ApprovalHierarchyResponse>>> getAllRules(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Boolean active
    ) {
        Page<ApprovalHierarchyResponse> response = approvalService.getAllRules(page, size, departmentId, categoryId, active);
        return ResponseEntity.ok(ApiResponse.success(response, "Approval rules retrieved successfully"));
    }

    @GetMapping("/resolve")
    @Operation(summary = "Dynamically resolve the required sequential approval chain for a given requisition amount")
    public ResponseEntity<ApiResponse<List<ApprovalHierarchyResponse>>> resolveApprovalChain(
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long categoryId,
            @RequestParam BigDecimal amount
    ) {
        List<ApprovalHierarchyResponse> response = approvalService.resolveApprovalChain(departmentId, categoryId, amount);
        return ResponseEntity.ok(ApiResponse.success(response, "Approval chain resolved successfully"));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get approval rule by ID")
    public ResponseEntity<ApiResponse<ApprovalHierarchyResponse>> getRuleById(@PathVariable Long id) {
        ApprovalHierarchyResponse response = approvalService.getRuleById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Approval rule retrieved successfully"));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an approval rule")
    public ResponseEntity<ApiResponse<ApprovalHierarchyResponse>> updateRule(
            @PathVariable Long id,
            @Valid @RequestBody ApprovalHierarchyRequest request
    ) {
        ApprovalHierarchyResponse response = approvalService.updateRule(id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Approval rule updated successfully"));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Deactivate an approval rule")
    public ResponseEntity<ApiResponse<Void>> deleteRule(@PathVariable Long id) {
        approvalService.deleteRule(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Approval rule deactivated successfully"));
    }
}
