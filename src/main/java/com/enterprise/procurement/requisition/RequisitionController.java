package com.enterprise.procurement.requisition;

import com.enterprise.procurement.common.response.ApiResponse;
import com.enterprise.procurement.requisition.dto.ApprovalActionRequest;
import com.enterprise.procurement.requisition.dto.PurchaseRequisitionRequest;
import com.enterprise.procurement.requisition.dto.PurchaseRequisitionResponse;
import com.enterprise.procurement.requisition.dto.WorkflowProgressResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/requisitions")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Module 2: Purchase Requisitions & Workflow Engine", description = "Endpoints for creating requisitions, multi-level authorization workflows, and real-time monitoring")
public class RequisitionController {

    private final RequisitionService requisitionService;

    @PostMapping
    @Operation(summary = "Create a new purchase requisition in DRAFT status with line items")
    public ResponseEntity<ApiResponse<PurchaseRequisitionResponse>> createRequisition(
            @Valid @RequestBody PurchaseRequisitionRequest request
    ) {
        PurchaseRequisitionResponse response = requisitionService.createRequisition(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Purchase requisition created successfully in DRAFT status"));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an existing requisition (Allowed only in DRAFT or REVISION_REQUIRED status)")
    public ResponseEntity<ApiResponse<PurchaseRequisitionResponse>> updateRequisition(
            @PathVariable Long id,
            @Valid @RequestBody PurchaseRequisitionRequest request
    ) {
        PurchaseRequisitionResponse response = requisitionService.updateRequisition(id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Purchase requisition updated successfully"));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Retrieve a purchase requisition by primary ID")
    public ResponseEntity<ApiResponse<PurchaseRequisitionResponse>> getRequisitionById(@PathVariable Long id) {
        PurchaseRequisitionResponse response = requisitionService.getRequisitionById(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/number/{requisitionNumber}")
    @Operation(summary = "Retrieve a purchase requisition by unique requisition number (e.g., PR-2026-10123)")
    public ResponseEntity<ApiResponse<PurchaseRequisitionResponse>> getRequisitionByNumber(@PathVariable String requisitionNumber) {
        PurchaseRequisitionResponse response = requisitionService.getRequisitionByNumber(requisitionNumber);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping
    @Operation(summary = "Search and filter purchase requisitions with pagination")
    public ResponseEntity<ApiResponse<Page<PurchaseRequisitionResponse>>> searchRequisitions(
            @RequestParam(required = false) RequisitionStatus status,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long supplierId,
            @RequestParam(required = false) String requesterEmail,
            @RequestParam(required = false) String searchTerm,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Page<PurchaseRequisitionResponse> results = requisitionService.searchRequisitions(
                status, departmentId, supplierId, requesterEmail, searchTerm, page, size
        );
        return ResponseEntity.ok(ApiResponse.success(results));
    }

    @PostMapping("/{id}/submit")
    @Operation(summary = "Submit a requisition to initiate automated routing and multi-level approval workflow")
    public ResponseEntity<ApiResponse<PurchaseRequisitionResponse>> submitRequisition(
            @PathVariable Long id,
            @RequestParam(required = false) String submittedByEmail
    ) {
        PurchaseRequisitionResponse response = requisitionService.submitRequisition(id, submittedByEmail);
        return ResponseEntity.ok(ApiResponse.success(response, "Requisition submitted into workflow engine successfully"));
    }

    @PostMapping("/{id}/approval")
    @Operation(summary = "Execute an approver action (APPROVE, REJECT, or REQUEST_REVISION) on a pending requisition tier")
    public ResponseEntity<ApiResponse<PurchaseRequisitionResponse>> processApprovalAction(
            @PathVariable Long id,
            @Valid @RequestBody ApprovalActionRequest request
    ) {
        PurchaseRequisitionResponse response = requisitionService.processApprovalAction(id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Approval action executed successfully"));
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel a requisition")
    public ResponseEntity<ApiResponse<PurchaseRequisitionResponse>> cancelRequisition(
            @PathVariable Long id,
            @RequestParam(required = false) String cancelledBy,
            @RequestParam(required = false) String reason
    ) {
        PurchaseRequisitionResponse response = requisitionService.cancelRequisition(id, cancelledBy, reason);
        return ResponseEntity.ok(ApiResponse.success(response, "Requisition cancelled successfully"));
    }

    @PostMapping("/{id}/resolve-compliance")
    @Operation(summary = "Resolve compliance flag on an exception requisition to continue approval routing")
    public ResponseEntity<ApiResponse<PurchaseRequisitionResponse>> resolveComplianceFlag(
            @PathVariable Long id,
            @RequestParam String resolvedBy,
            @RequestParam String resolutionNotes
    ) {
        PurchaseRequisitionResponse response = requisitionService.resolveComplianceFlag(id, resolvedBy, resolutionNotes);
        return ResponseEntity.ok(ApiResponse.success(response, "Compliance exception resolved; requisition routed for approval"));
    }

    @GetMapping("/{id}/workflow-progress")
    @Operation(summary = "Real-time workflow monitoring: tracking percentage, current pending tier, and audit trail")
    public ResponseEntity<ApiResponse<WorkflowProgressResponse>> getWorkflowProgress(@PathVariable Long id) {
        WorkflowProgressResponse progress = requisitionService.getWorkflowProgress(id);
        return ResponseEntity.ok(ApiResponse.success(progress));
    }

    @GetMapping("/pending-approvals")
    @Operation(summary = "Get pending approval tasks for a specific approver's inbox")
    public ResponseEntity<ApiResponse<Page<PurchaseRequisitionResponse>>> getPendingApprovals(
            @RequestParam String approverEmail,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Page<PurchaseRequisitionResponse> pending = requisitionService.getPendingApprovalsForUser(approverEmail, page, size);
        return ResponseEntity.ok(ApiResponse.success(pending));
    }

    // Foundation Endpoints for Module 3 (Purchase Order Management)
    @GetMapping("/ready-for-po")
    @Operation(summary = "Foundation for Module 3: List approved requisitions ready to be converted into Purchase Orders")
    public ResponseEntity<ApiResponse<Page<PurchaseRequisitionResponse>>> getRequisitionsReadyForPo(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Page<PurchaseRequisitionResponse> ready = requisitionService.getRequisitionsReadyForPurchaseOrder(page, size);
        return ResponseEntity.ok(ApiResponse.success(ready));
    }

    @PostMapping("/{id}/mark-po-converted")
    @Operation(summary = "Foundation for Module 3: Mark an approved requisition as converted to a Purchase Order")
    public ResponseEntity<ApiResponse<PurchaseRequisitionResponse>> markAsConvertedToPo(
            @PathVariable Long id,
            @RequestParam String poNumber
    ) {
        PurchaseRequisitionResponse response = requisitionService.markAsConvertedToPo(id, poNumber);
        return ResponseEntity.ok(ApiResponse.success(response, "Requisition marked as converted to Purchase Order"));
    }

    @GetMapping("/approval-automation-metrics")
    @Operation(summary = "Retrieve approval automation efficiency metrics and auto-approval rates")
    public ResponseEntity<ApiResponse<com.enterprise.procurement.requisition.dto.ApprovalAutomationMetricsResponse>> getApprovalAutomationMetrics() {
        com.enterprise.procurement.requisition.dto.ApprovalAutomationMetricsResponse response = requisitionService.getApprovalAutomationMetrics();
        return ResponseEntity.ok(ApiResponse.success(response, "Approval automation metrics retrieved successfully"));
    }
}
