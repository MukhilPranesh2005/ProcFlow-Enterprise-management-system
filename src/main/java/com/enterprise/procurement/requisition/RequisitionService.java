package com.enterprise.procurement.requisition;

import com.enterprise.procurement.requisition.dto.*;
import org.springframework.data.domain.Page;

import java.util.List;

public interface RequisitionService {

    PurchaseRequisitionResponse createRequisition(PurchaseRequisitionRequest request);

    PurchaseRequisitionResponse updateRequisition(Long id, PurchaseRequisitionRequest request);

    PurchaseRequisitionResponse getRequisitionById(Long id);

    PurchaseRequisitionResponse getRequisitionByNumber(String requisitionNumber);

    Page<PurchaseRequisitionResponse> searchRequisitions(
            RequisitionStatus status,
            Long departmentId,
            Long supplierId,
            String requesterEmail,
            String searchTerm,
            int page,
            int size
    );

    PurchaseRequisitionResponse submitRequisition(Long id, String submittedByEmail);

    PurchaseRequisitionResponse processApprovalAction(Long id, ApprovalActionRequest request);

    PurchaseRequisitionResponse cancelRequisition(Long id, String cancelledBy, String reason);

    PurchaseRequisitionResponse resolveComplianceFlag(Long id, String resolvedBy, String resolutionNotes);

    WorkflowProgressResponse getWorkflowProgress(Long id);

    Page<PurchaseRequisitionResponse> getPendingApprovalsForUser(String approverEmail, int page, int size);

    // Foundation hooks for Module 3 (Purchase Order Management)
    Page<PurchaseRequisitionResponse> getRequisitionsReadyForPurchaseOrder(int page, int size);

    PurchaseRequisitionResponse markAsConvertedToPo(Long requisitionId, String poNumber);

    ApprovalAutomationMetricsResponse getApprovalAutomationMetrics();
}
