package com.enterprise.procurement.requisition;

import com.enterprise.procurement.approval.ApprovalHierarchy;
import com.enterprise.procurement.approval.ApprovalHierarchyRepository;
import com.enterprise.procurement.category.Category;
import com.enterprise.procurement.category.CategoryRepository;
import com.enterprise.procurement.common.exception.BusinessRuleException;
import com.enterprise.procurement.common.exception.InvalidStatusTransitionException;
import com.enterprise.procurement.common.exception.ResourceNotFoundException;
import com.enterprise.procurement.compliance.ComplianceStatus;
import com.enterprise.procurement.compliance.SupplierComplianceRecord;
import com.enterprise.procurement.compliance.SupplierComplianceRepository;
import com.enterprise.procurement.department.Department;
import com.enterprise.procurement.department.DepartmentRepository;
import com.enterprise.procurement.requisition.dto.*;
import com.enterprise.procurement.supplier.Supplier;
import com.enterprise.procurement.supplier.SupplierRepository;
import com.enterprise.procurement.supplier.SupplierStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class RequisitionServiceImpl implements RequisitionService {

    private final PurchaseRequisitionRepository requisitionRepository;
    private final RequisitionApprovalStepRepository stepRepository;
    private final RequisitionAuditLogRepository auditLogRepository;
    private final DepartmentRepository departmentRepository;
    private final CategoryRepository categoryRepository;
    private final SupplierRepository supplierRepository;
    private final SupplierComplianceRepository complianceRepository;
    private final ApprovalHierarchyRepository approvalRepository;

    private final SecureRandom secureRandom = new SecureRandom();

    @Override
    public PurchaseRequisitionResponse createRequisition(PurchaseRequisitionRequest request) {
        log.info("Creating purchase requisition for department ID: {}, category ID: {}",
                request.getDepartmentId(), request.getCategoryId());

        Department department = departmentRepository.findById(request.getDepartmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department", "id", request.getDepartmentId()));

        if (!department.isActive()) {
            throw new BusinessRuleException("Cannot create requisition for inactive department: " + department.getName());
        }

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category", "id", request.getCategoryId()));

        if (!category.isActive()) {
            throw new BusinessRuleException("Cannot create requisition for inactive category: " + category.getName());
        }

        Supplier supplier = null;
        if (request.getSupplierId() != null) {
            supplier = supplierRepository.findById(request.getSupplierId())
                    .orElseThrow(() -> new ResourceNotFoundException("Supplier", "id", request.getSupplierId()));
            if (supplier.isDeleted()) {
                throw new BusinessRuleException("Selected supplier has been decommissioned / deleted");
            }
        }

        String prNumber = generateUniqueRequisitionNumber();

        PurchaseRequisition requisition = PurchaseRequisition.builder()
                .requisitionNumber(prNumber)
                .title(request.getTitle())
                .description(request.getDescription())
                .department(department)
                .category(category)
                .supplier(supplier)
                .requesterName(request.getRequesterName())
                .requesterEmail(request.getRequesterEmail())
                .priority(request.getPriority() != null ? request.getPriority() : RequisitionPriority.MEDIUM)
                .status(RequisitionStatus.DRAFT)
                .items(new ArrayList<>())
                .approvalSteps(new ArrayList<>())
                .auditLogs(new ArrayList<>())
                .build();

        // Add line items
        for (RequisitionItemRequest itemReq : request.getItems()) {
            BigDecimal lineTotal = itemReq.getUnitPrice().multiply(BigDecimal.valueOf(itemReq.getQuantity()));
            PurchaseRequisitionItem item = PurchaseRequisitionItem.builder()
                    .requisition(requisition)
                    .itemDescription(itemReq.getItemDescription())
                    .quantity(itemReq.getQuantity())
                    .unitPrice(itemReq.getUnitPrice())
                    .totalPrice(lineTotal)
                    .unitOfMeasure(itemReq.getUnitOfMeasure() != null ? itemReq.getUnitOfMeasure() : "UNITS")
                    .specifications(itemReq.getSpecifications())
                    .productId(itemReq.getProductId())
                    .supplierProductId(itemReq.getSupplierProductId())
                    .requiredByDate(itemReq.getRequiredByDate())
                    .build();
            requisition.addItem(item);
        }

        // Initial Audit Log
        RequisitionAuditLog audit = RequisitionAuditLog.builder()
                .requisition(requisition)
                .action("REQUISITION_CREATED")
                .performedBy(request.getRequesterEmail())
                .details(String.format("Requisition created in DRAFT with %d item(s), total estimated amount: %s",
                        requisition.getItems().size(), requisition.getTotalEstimatedAmount()))
                .timestamp(LocalDateTime.now())
                .build();
        requisition.addAuditLog(audit);

        PurchaseRequisition saved = requisitionRepository.save(requisition);
        log.info("Created requisition ID: {} with number: {}", saved.getId(), saved.getRequisitionNumber());
        return PurchaseRequisitionResponse.fromEntity(saved);
    }

    @Override
    public PurchaseRequisitionResponse updateRequisition(Long id, PurchaseRequisitionRequest request) {
        log.info("Updating requisition ID: {}", id);
        PurchaseRequisition requisition = requisitionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseRequisition", "id", id));

        if (requisition.getStatus() != RequisitionStatus.DRAFT && requisition.getStatus() != RequisitionStatus.REVISION_REQUIRED) {
            throw new InvalidStatusTransitionException(
                    String.format("Cannot edit requisition in status '%s'. Only DRAFT or REVISION_REQUIRED requisitions can be edited.",
                            requisition.getStatus())
            );
        }

        Department department = departmentRepository.findById(request.getDepartmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department", "id", request.getDepartmentId()));

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category", "id", request.getCategoryId()));

        Supplier supplier = null;
        if (request.getSupplierId() != null) {
            supplier = supplierRepository.findById(request.getSupplierId())
                    .orElseThrow(() -> new ResourceNotFoundException("Supplier", "id", request.getSupplierId()));
        }

        requisition.setTitle(request.getTitle());
        requisition.setDescription(request.getDescription());
        requisition.setDepartment(department);
        requisition.setCategory(category);
        requisition.setSupplier(supplier);
        requisition.setRequesterName(request.getRequesterName());
        requisition.setRequesterEmail(request.getRequesterEmail());
        if (request.getPriority() != null) {
            requisition.setPriority(request.getPriority());
        }

        // Replace items
        requisition.getItems().clear();
        for (RequisitionItemRequest itemReq : request.getItems()) {
            BigDecimal lineTotal = itemReq.getUnitPrice().multiply(BigDecimal.valueOf(itemReq.getQuantity()));
            PurchaseRequisitionItem item = PurchaseRequisitionItem.builder()
                    .requisition(requisition)
                    .itemDescription(itemReq.getItemDescription())
                    .quantity(itemReq.getQuantity())
                    .unitPrice(itemReq.getUnitPrice())
                    .totalPrice(lineTotal)
                    .unitOfMeasure(itemReq.getUnitOfMeasure() != null ? itemReq.getUnitOfMeasure() : "UNITS")
                    .specifications(itemReq.getSpecifications())
                    .productId(itemReq.getProductId())
                    .supplierProductId(itemReq.getSupplierProductId())
                    .requiredByDate(itemReq.getRequiredByDate())
                    .build();
            requisition.addItem(item);
        }

        RequisitionAuditLog audit = RequisitionAuditLog.builder()
                .requisition(requisition)
                .action("REQUISITION_UPDATED")
                .performedBy(request.getRequesterEmail())
                .details(String.format("Requisition updated. Items count: %d, New Total: %s",
                        requisition.getItems().size(), requisition.getTotalEstimatedAmount()))
                .timestamp(LocalDateTime.now())
                .build();
        requisition.addAuditLog(audit);

        PurchaseRequisition updated = requisitionRepository.save(requisition);
        return PurchaseRequisitionResponse.fromEntity(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public PurchaseRequisitionResponse getRequisitionById(Long id) {
        PurchaseRequisition requisition = requisitionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseRequisition", "id", id));
        return PurchaseRequisitionResponse.fromEntity(requisition);
    }

    @Override
    @Transactional(readOnly = true)
    public PurchaseRequisitionResponse getRequisitionByNumber(String requisitionNumber) {
        PurchaseRequisition requisition = requisitionRepository.findByRequisitionNumber(requisitionNumber)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseRequisition", "requisitionNumber", requisitionNumber));
        return PurchaseRequisitionResponse.fromEntity(requisition);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PurchaseRequisitionResponse> searchRequisitions(
            RequisitionStatus status,
            Long departmentId,
            Long supplierId,
            String requesterEmail,
            String searchTerm,
            int page,
            int size
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return requisitionRepository.searchRequisitions(status, departmentId, supplierId, requesterEmail, searchTerm, pageable)
                .map(PurchaseRequisitionResponse::fromEntity);
    }

    @Override
    public PurchaseRequisitionResponse submitRequisition(Long id, String submittedByEmail) {
        log.info("Submitting requisition ID: {} for workflow routing", id);
        PurchaseRequisition requisition = requisitionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseRequisition", "id", id));

        if (requisition.getStatus() != RequisitionStatus.DRAFT && requisition.getStatus() != RequisitionStatus.REVISION_REQUIRED) {
            throw new InvalidStatusTransitionException(
                    String.format("Requisition %s cannot be submitted from status '%s'", requisition.getRequisitionNumber(), requisition.getStatus())
            );
        }

        if (requisition.getItems().isEmpty()) {
            throw new BusinessRuleException("Cannot submit requisition without line items");
        }

        requisition.recalculateTotal();
        BigDecimal totalAmount = requisition.getTotalEstimatedAmount();

        // 1. Check department budget
        Department dept = requisition.getDepartment();
        if (dept.getBudgetAllocation() != null && totalAmount.compareTo(dept.getBudgetAllocation()) > 0) {
            log.warn("Requisition {} amount {} exceeds department budget {}",
                    requisition.getRequisitionNumber(), totalAmount, dept.getBudgetAllocation());
        }

        // 2. Automated Exception Handling: Compliance Check on designated Supplier
        Supplier supplier = requisition.getSupplier();
        if (supplier != null) {
            boolean complianceFlagged = false;
            String complianceReason = null;

            if (supplier.getStatus() != SupplierStatus.ACTIVE) {
                complianceFlagged = true;
                complianceReason = String.format("Designated supplier '%s' is not in ACTIVE status (current: %s)",
                        supplier.getLegalName(), supplier.getStatus());
            } else {
                // Check compliance documents
                List<SupplierComplianceRecord> records = complianceRepository.findBySupplierIdOrderByValidUntilAsc(supplier.getId());
                LocalDate today = LocalDate.now();
                for (SupplierComplianceRecord rec : records) {
                    if (rec.getStatus() == ComplianceStatus.REVOKED || rec.getStatus() == ComplianceStatus.EXPIRED ||
                            (rec.getValidUntil() != null && rec.getValidUntil().isBefore(today))) {
                        complianceFlagged = true;
                        complianceReason = String.format("Supplier '%s' has expired or revoked compliance certificate: %s",
                                supplier.getLegalName(), rec.getCertificateNumber());
                        break;
                    }
                }
            }

            if (complianceFlagged) {
                log.warn("Requisition {} flagged for compliance: {}", requisition.getRequisitionNumber(), complianceReason);
                requisition.setStatus(RequisitionStatus.FLAGGED_FOR_COMPLIANCE);
                requisition.setSubmissionDate(LocalDateTime.now());

                RequisitionAuditLog complianceAudit = RequisitionAuditLog.builder()
                        .requisition(requisition)
                        .action("FLAGGED_FOR_COMPLIANCE")
                        .performedBy(submittedByEmail != null ? submittedByEmail : requisition.getRequesterEmail())
                        .details("Requisition flagged for automated compliance exception: " + complianceReason)
                        .timestamp(LocalDateTime.now())
                        .build();
                requisition.addAuditLog(complianceAudit);

                PurchaseRequisition saved = requisitionRepository.save(requisition);
                return PurchaseRequisitionResponse.fromEntity(saved);
            }
        }

        // 3. Dynamic Rule-based Approval Chain Routing
        routeApprovalChain(requisition, submittedByEmail);

        PurchaseRequisition saved = requisitionRepository.save(requisition);
        return PurchaseRequisitionResponse.fromEntity(saved);
    }

    @Override
    public PurchaseRequisitionResponse processApprovalAction(Long id, ApprovalActionRequest request) {
        log.info("Processing approval action '{}' by '{}' on requisition ID: {}",
                request.getAction(), request.getApproverEmail(), id);

        PurchaseRequisition requisition = requisitionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseRequisition", "id", id));

        if (requisition.getStatus() != RequisitionStatus.PENDING_APPROVAL) {
            throw new InvalidStatusTransitionException(
                    String.format("Requisition %s is not currently awaiting approval (status: %s)",
                            requisition.getRequisitionNumber(), requisition.getStatus())
            );
        }

        // Find the current PENDING step
        RequisitionApprovalStep currentStep = requisition.getApprovalSteps().stream()
                .filter(step -> step.getStepStatus() == StepStatus.PENDING)
                .findFirst()
                .orElseThrow(() -> new BusinessRuleException("No active pending approval step found for requisition " + requisition.getRequisitionNumber()));

        // Authorization check
        if (!currentStep.getApproverEmail().equalsIgnoreCase(request.getApproverEmail().trim())) {
            throw new BusinessRuleException(
                    String.format("User '%s' is not authorized to act on Tier %d. Required approver is '%s' (%s)",
                            request.getApproverEmail(), currentStep.getApprovalTier(),
                            currentStep.getApproverEmail(), currentStep.getApproverRole())
            );
        }

        // Self-approval defense
        if (requisition.getRequesterEmail() != null &&
                requisition.getRequesterEmail().trim().equalsIgnoreCase(request.getApproverEmail().trim())) {
            throw new BusinessRuleException(String.format(
                    "Requester '%s' is not authorized to self-approve their own purchase requisition under enterprise segregation of duties governance policy.",
                    request.getApproverEmail()
            ));
        }

        LocalDateTime now = LocalDateTime.now();

        switch (request.getAction()) {
            case APPROVE -> {
                currentStep.setStepStatus(StepStatus.APPROVED);
                currentStep.setActionTimestamp(now);
                currentStep.setActionComments(request.getComments());

                RequisitionAuditLog stepAudit = RequisitionAuditLog.builder()
                        .requisition(requisition)
                        .action(String.format("TIER_%d_APPROVED", currentStep.getApprovalTier()))
                        .performedBy(request.getApproverEmail())
                        .details(String.format("Approved by %s (%s). Comments: %s",
                                currentStep.getApproverRole(), currentStep.getApproverEmail(),
                                request.getComments() != null ? request.getComments() : "None"))
                        .timestamp(now)
                        .build();
                requisition.addAuditLog(stepAudit);

                // Look for next WAITING step in sequence
                RequisitionApprovalStep nextStep = requisition.getApprovalSteps().stream()
                        .filter(step -> step.getStepStatus() == StepStatus.WAITING)
                        .findFirst()
                        .orElse(null);

                if (nextStep != null) {
                    // Advance to next tier
                    nextStep.setStepStatus(StepStatus.PENDING);
                    requisition.setCurrentApprovalTier(nextStep.getApprovalTier());

                    RequisitionAuditLog advanceAudit = RequisitionAuditLog.builder()
                            .requisition(requisition)
                            .action(String.format("ADVANCED_TO_TIER_%d", nextStep.getApprovalTier()))
                            .performedBy("SYSTEM")
                            .details(String.format("Awaiting approval from %s (%s)",
                                    nextStep.getApproverRole(), nextStep.getApproverEmail()))
                            .timestamp(now)
                            .build();
                    requisition.addAuditLog(advanceAudit);
                } else {
                    // Final tier approved -> Complete requisition approval
                    requisition.setStatus(RequisitionStatus.APPROVED);
                    requisition.setApprovalDate(now);
                    requisition.setCurrentApprovalTier(null);

                    RequisitionAuditLog completeAudit = RequisitionAuditLog.builder()
                            .requisition(requisition)
                            .action("REQUISITION_FULLY_APPROVED")
                            .performedBy("SYSTEM")
                            .details("All approval tiers satisfied. Requisition is now APPROVED and ready for Purchase Order generation.")
                            .timestamp(now)
                            .build();
                    requisition.addAuditLog(completeAudit);
                }
            }
            case REJECT -> {
                currentStep.setStepStatus(StepStatus.REJECTED);
                currentStep.setActionTimestamp(now);
                currentStep.setActionComments(request.getComments());

                requisition.setStatus(RequisitionStatus.REJECTED);
                requisition.setRejectionReason(request.getComments() != null ? request.getComments() : "Rejected by approver without comment");
                requisition.setCurrentApprovalTier(null);

                // Mark any remaining waiting steps as SKIPPED
                requisition.getApprovalSteps().stream()
                        .filter(step -> step.getStepStatus() == StepStatus.WAITING)
                        .forEach(step -> step.setStepStatus(StepStatus.SKIPPED));

                RequisitionAuditLog rejectAudit = RequisitionAuditLog.builder()
                        .requisition(requisition)
                        .action(String.format("REQUISITION_REJECTED_AT_TIER_%d", currentStep.getApprovalTier()))
                        .performedBy(request.getApproverEmail())
                        .details(String.format("Rejected by %s (%s). Reason: %s",
                                currentStep.getApproverRole(), currentStep.getApproverEmail(), requisition.getRejectionReason()))
                        .timestamp(now)
                        .build();
                requisition.addAuditLog(rejectAudit);
            }
            case REQUEST_REVISION -> {
                currentStep.setStepStatus(StepStatus.REVISED);
                currentStep.setActionTimestamp(now);
                currentStep.setActionComments(request.getComments());

                requisition.setStatus(RequisitionStatus.REVISION_REQUIRED);
                requisition.setRejectionReason(request.getComments() != null ? request.getComments() : "Sent back for revision");
                requisition.setCurrentApprovalTier(null);

                // Reset remaining waiting steps
                requisition.getApprovalSteps().stream()
                        .filter(step -> step.getStepStatus() == StepStatus.WAITING)
                        .forEach(step -> step.setStepStatus(StepStatus.SKIPPED));

                RequisitionAuditLog revisionAudit = RequisitionAuditLog.builder()
                        .requisition(requisition)
                        .action(String.format("REVISION_REQUESTED_AT_TIER_%d", currentStep.getApprovalTier()))
                        .performedBy(request.getApproverEmail())
                        .details(String.format("Revision requested by %s (%s). Notes: %s",
                                currentStep.getApproverRole(), currentStep.getApproverEmail(), requisition.getRejectionReason()))
                        .timestamp(now)
                        .build();
                requisition.addAuditLog(revisionAudit);
            }
        }

        PurchaseRequisition saved = requisitionRepository.save(requisition);
        return PurchaseRequisitionResponse.fromEntity(saved);
    }

    @Override
    public PurchaseRequisitionResponse cancelRequisition(Long id, String cancelledBy, String reason) {
        log.info("Cancelling requisition ID: {} by: {}", id, cancelledBy);
        PurchaseRequisition requisition = requisitionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseRequisition", "id", id));

        if (requisition.getStatus() == RequisitionStatus.APPROVED ||
            requisition.getStatus() == RequisitionStatus.PO_GENERATED ||
            requisition.getStatus() == RequisitionStatus.CANCELLED) {
            throw new InvalidStatusTransitionException(
                    String.format("Cannot cancel requisition %s in status '%s'", requisition.getRequisitionNumber(), requisition.getStatus())
            );
        }

        requisition.setStatus(RequisitionStatus.CANCELLED);
        requisition.setCurrentApprovalTier(null);

        // Cancel any pending/waiting steps
        requisition.getApprovalSteps().forEach(step -> {
            if (step.getStepStatus() == StepStatus.PENDING || step.getStepStatus() == StepStatus.WAITING) {
                step.setStepStatus(StepStatus.SKIPPED);
            }
        });

        RequisitionAuditLog cancelAudit = RequisitionAuditLog.builder()
                .requisition(requisition)
                .action("REQUISITION_CANCELLED")
                .performedBy(cancelledBy != null ? cancelledBy : requisition.getRequesterEmail())
                .details("Requisition cancelled. Reason: " + (reason != null ? reason : "Cancelled by user"))
                .timestamp(LocalDateTime.now())
                .build();
        requisition.addAuditLog(cancelAudit);

        PurchaseRequisition saved = requisitionRepository.save(requisition);
        return PurchaseRequisitionResponse.fromEntity(saved);
    }

    @Override
    public PurchaseRequisitionResponse resolveComplianceFlag(Long id, String resolvedBy, String resolutionNotes) {
        log.info("Resolving compliance flag for requisition ID: {} by: {}", id, resolvedBy);
        PurchaseRequisition requisition = requisitionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseRequisition", "id", id));

        if (requisition.getStatus() != RequisitionStatus.FLAGGED_FOR_COMPLIANCE) {
            throw new InvalidStatusTransitionException(
                    String.format("Requisition %s is not in FLAGGED_FOR_COMPLIANCE status (current: %s)",
                            requisition.getRequisitionNumber(), requisition.getStatus())
            );
        }

        RequisitionAuditLog audit = RequisitionAuditLog.builder()
                .requisition(requisition)
                .action("COMPLIANCE_FLAG_RESOLVED")
                .performedBy(resolvedBy)
                .details("Compliance exception reviewed and cleared by compliance officer. Notes: " + resolutionNotes)
                .timestamp(LocalDateTime.now())
                .build();
        requisition.addAuditLog(audit);

        // Route into approval chain
        routeApprovalChain(requisition, resolvedBy);

        PurchaseRequisition saved = requisitionRepository.save(requisition);
        return PurchaseRequisitionResponse.fromEntity(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public WorkflowProgressResponse getWorkflowProgress(Long id) {
        PurchaseRequisition requisition = requisitionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseRequisition", "id", id));

        List<RequisitionApprovalStep> steps = requisition.getApprovalSteps();
        int totalTiers = steps.size();
        int completedTiers = (int) steps.stream().filter(s -> s.getStepStatus() == StepStatus.APPROVED).count();

        double progressPercentage = 0.0;
        if (requisition.getStatus() == RequisitionStatus.APPROVED || requisition.getStatus() == RequisitionStatus.PO_GENERATED) {
            progressPercentage = 100.0;
        } else if (requisition.getStatus() == RequisitionStatus.REJECTED || requisition.getStatus() == RequisitionStatus.CANCELLED) {
            progressPercentage = 0.0;
        } else if (totalTiers > 0) {
            progressPercentage = Math.round(((double) completedTiers / totalTiers) * 10000.0) / 100.0;
        }

        RequisitionApprovalStep currentPendingStep = steps.stream()
                .filter(s -> s.getStepStatus() == StepStatus.PENDING)
                .findFirst()
                .orElse(null);

        String workflowMessage = switch (requisition.getStatus()) {
            case DRAFT -> "Draft requisition. Submit to initiate approval workflow.";
            case FLAGGED_FOR_COMPLIANCE -> "Flagged for compliance review. Awaiting compliance officer action.";
            case PENDING_APPROVAL -> currentPendingStep != null
                    ? String.format("Awaiting Tier %d approval from %s (%s)",
                    currentPendingStep.getApprovalTier(), currentPendingStep.getApproverRole(), currentPendingStep.getApproverEmail())
                    : "Pending approval.";
            case REVISION_REQUIRED -> String.format("Sent back for revision. Reason: %s", requisition.getRejectionReason());
            case REJECTED -> String.format("Requisition rejected. Reason: %s", requisition.getRejectionReason());
            case APPROVED -> "Requisition fully approved. Ready for Purchase Order generation.";
            case PO_GENERATED -> String.format("Purchase Order %s generated.", requisition.getAssociatedPoNumber());
            case CANCELLED -> "Requisition was cancelled.";
            case SUBMITTED -> "Submitted and awaiting routing.";
        };

        return WorkflowProgressResponse.builder()
                .requisitionId(requisition.getId())
                .requisitionNumber(requisition.getRequisitionNumber())
                .title(requisition.getTitle())
                .status(requisition.getStatus())
                .totalEstimatedAmount(requisition.getTotalEstimatedAmount())
                .totalApprovalTiers(totalTiers)
                .completedTiers(completedTiers)
                .progressPercentage(progressPercentage)
                .currentPendingTier(currentPendingStep != null ? currentPendingStep.getApprovalTier() : null)
                .currentPendingApproverRole(currentPendingStep != null ? currentPendingStep.getApproverRole() : null)
                .currentPendingApproverEmail(currentPendingStep != null ? currentPendingStep.getApproverEmail() : null)
                .complianceReviewRequired(requisition.getStatus() == RequisitionStatus.FLAGGED_FOR_COMPLIANCE)
                .workflowMessage(workflowMessage)
                .approvalSteps(steps.stream().map(ApprovalStepResponse::fromEntity).toList())
                .auditTrail(requisition.getAuditLogs().stream().map(AuditLogResponse::fromEntity).toList())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PurchaseRequisitionResponse> getPendingApprovalsForUser(String approverEmail, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("submissionDate").ascending());
        return requisitionRepository.findPendingApprovalsByApproverEmail(approverEmail, pageable)
                .map(PurchaseRequisitionResponse::fromEntity);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PurchaseRequisitionResponse> getRequisitionsReadyForPurchaseOrder(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("approvalDate").ascending());
        return requisitionRepository.findReadyForPurchaseOrder(RequisitionStatus.APPROVED, pageable)
                .map(PurchaseRequisitionResponse::fromEntity);
    }

    @Override
    public PurchaseRequisitionResponse markAsConvertedToPo(Long requisitionId, String poNumber) {
        log.info("Marking requisition ID: {} as converted to PO: {}", requisitionId, poNumber);
        PurchaseRequisition requisition = requisitionRepository.findById(requisitionId)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseRequisition", "id", requisitionId));

        if (requisition.getStatus() != RequisitionStatus.APPROVED) {
            throw new InvalidStatusTransitionException(
                    String.format("Cannot convert requisition %s in status '%s' to PO. Must be APPROVED.",
                            requisition.getRequisitionNumber(), requisition.getStatus())
            );
        }

        requisition.setStatus(RequisitionStatus.PO_GENERATED);
        requisition.setAssociatedPoNumber(poNumber);

        RequisitionAuditLog audit = RequisitionAuditLog.builder()
                .requisition(requisition)
                .action("PO_GENERATED")
                .performedBy("SYSTEM_MODULE_3")
                .details(String.format("Requisition converted to Purchase Order: %s", poNumber))
                .timestamp(LocalDateTime.now())
                .build();
        requisition.addAuditLog(audit);

        PurchaseRequisition saved = requisitionRepository.save(requisition);
        return PurchaseRequisitionResponse.fromEntity(saved);
    }

    /**
     * Helper: Resolves approval chain from ApprovalHierarchy configuration and generates sequential steps.
     */
    private void routeApprovalChain(PurchaseRequisition requisition, String actorEmail) {
        Long deptId = requisition.getDepartment().getId();
        Long catId = requisition.getCategory().getId();
        BigDecimal totalAmount = requisition.getTotalEstimatedAmount();

        Department dept = requisition.getDepartment();
        Category cat = requisition.getCategory();
        boolean budgetExceeded = (dept.getBudgetAllocation() != null && totalAmount.compareTo(dept.getBudgetAllocation()) > 0);
        boolean categoryLimitExceeded = (cat.getSpendingLimit() != null && totalAmount.compareTo(cat.getSpendingLimit()) > 0);

        List<ApprovalHierarchy> chain = approvalRepository.resolveApprovalChain(deptId, catId, totalAmount);

        // Clear any previous approval steps if resubmitted
        requisition.getApprovalSteps().clear();

        if (chain.isEmpty()) {
            log.warn("No matching approval hierarchy rule found for requisition {} (Dept: {}, Cat: {}, Amount: {})",
                    requisition.getRequisitionNumber(), dept.getName(), cat.getName(), totalAmount);
            throw new BusinessRuleException(String.format(
                    "No applicable approval hierarchy rule configured for department '%s', category '%s', and spend amount %s. Cannot route requisition without authorized governance rules.",
                    dept.getName(), cat.getName(), totalAmount
            ));
        }

        // Policy-Based Auto-Approval Evaluation on the lowest tier rule
        ApprovalHierarchy primaryRule = chain.get(0);
        Supplier supplier = requisition.getSupplier();
        boolean canAutoApprove = primaryRule.isAutoApprovalAllowed();
        String rejectionReasonForAutoApproval = null;

        if (canAutoApprove) {
            BigDecimal maxAutoAmount = primaryRule.getMaxAutoApprovalAmount() != null
                    ? primaryRule.getMaxAutoApprovalAmount()
                    : primaryRule.getMaxThresholdAmount();

            if (maxAutoAmount != null && totalAmount.compareTo(maxAutoAmount) > 0) {
                canAutoApprove = false;
                rejectionReasonForAutoApproval = String.format("Spend amount %s exceeds maximum auto-approval threshold of %s",
                        totalAmount, maxAutoAmount);
            } else if (budgetExceeded && primaryRule.isRequiresBudgetCheck()) {
                canAutoApprove = false;
                rejectionReasonForAutoApproval = String.format("Spend amount %s exceeds departmental budget allocation of %s",
                        totalAmount, dept.getBudgetAllocation());
            } else if (categoryLimitExceeded && primaryRule.isRequiresCategoryLimitCheck()) {
                canAutoApprove = false;
                rejectionReasonForAutoApproval = String.format("Spend amount %s exceeds category spending limit of %s",
                        totalAmount, cat.getSpendingLimit());
            } else if (supplier != null && supplier.getStatus() != SupplierStatus.ACTIVE) {
                canAutoApprove = false;
                rejectionReasonForAutoApproval = String.format("Designated supplier '%s' is not in ACTIVE status", supplier.getLegalName());
            } else if (supplier != null && supplier.getRiskTier() != null && primaryRule.getMaxSupplierRiskTier() != null &&
                    supplier.getRiskTier().ordinal() > primaryRule.getMaxSupplierRiskTier().ordinal()) {
                canAutoApprove = false;
                rejectionReasonForAutoApproval = String.format("Supplier risk tier '%s' exceeds policy-permitted risk tier '%s'",
                        supplier.getRiskTier(), primaryRule.getMaxSupplierRiskTier());
            }
        }

        LocalDateTime now = LocalDateTime.now();

        if (canAutoApprove) {
            log.info("Requisition {} eligible for policy-based automatic approval under Tier {} (Role: {}).",
                    requisition.getRequisitionNumber(), primaryRule.getApprovalTier(), primaryRule.getApproverRole());
            requisition.setStatus(RequisitionStatus.APPROVED);
            requisition.setSubmissionDate(now);
            requisition.setApprovalDate(now);
            requisition.setCurrentApprovalTier(null);

            BigDecimal policyCap = primaryRule.getMaxAutoApprovalAmount() != null
                    ? primaryRule.getMaxAutoApprovalAmount()
                    : primaryRule.getMaxThresholdAmount();

            RequisitionAuditLog autoApproveAudit = RequisitionAuditLog.builder()
                    .requisition(requisition)
                    .action("AUTO_APPROVED")
                    .performedBy("SYSTEM_POLICY_ENGINE")
                    .details(String.format("Policy-based automatic approval granted under %s (Tier %d). Spend amount %s is within policy threshold of %s, within department budget and category limits, and designated supplier '%s' is ACTIVE with acceptable risk tier (%s).",
                            primaryRule.getApproverRole(), primaryRule.getApprovalTier(), totalAmount,
                            policyCap != null ? policyCap : "unbounded",
                            supplier != null ? supplier.getLegalName() : "N/A",
                            supplier != null && supplier.getRiskTier() != null ? supplier.getRiskTier() : "LOW"))
                    .timestamp(now)
                    .build();
            requisition.addAuditLog(autoApproveAudit);
        } else {
            int order = 1;
            for (ApprovalHierarchy rule : chain) {
                RequisitionApprovalStep step = RequisitionApprovalStep.builder()
                        .requisition(requisition)
                        .approvalTier(rule.getApprovalTier())
                        .approverRole(rule.getApproverRole())
                        .approverEmail(rule.getApproverEmail())
                        .stepStatus(order == 1 ? StepStatus.PENDING : StepStatus.WAITING)
                        .stepOrder(order)
                        .build();
                requisition.addApprovalStep(step);
                order++;
            }

            requisition.setStatus(RequisitionStatus.PENDING_APPROVAL);
            requisition.setSubmissionDate(now);
            requisition.setCurrentApprovalTier(chain.get(0).getApprovalTier());

            String routeDetails = String.format("Generated %d-tier approval chain. Tier 1 (%s - %s) is now PENDING.",
                    chain.size(), chain.get(0).getApproverRole(), chain.get(0).getApproverEmail());
            if (rejectionReasonForAutoApproval != null) {
                routeDetails += " [Manual approval required: " + rejectionReasonForAutoApproval + "]";
            }

            RequisitionAuditLog routeAudit = RequisitionAuditLog.builder()
                    .requisition(requisition)
                    .action("ROUTED_FOR_APPROVAL")
                    .performedBy(actorEmail != null ? actorEmail : requisition.getRequesterEmail())
                    .details(routeDetails)
                    .timestamp(now)
                    .build();
            requisition.addAuditLog(routeAudit);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public ApprovalAutomationMetricsResponse getApprovalAutomationMetrics() {
        List<PurchaseRequisition> allReqs = requisitionRepository.findAll();
        long total = allReqs.size();
        long submitted = allReqs.stream().filter(r -> r.getStatus() != RequisitionStatus.DRAFT).count();
        long autoApproved = allReqs.stream()
                .filter(r -> r.getAuditLogs().stream().anyMatch(a -> "AUTO_APPROVED".equalsIgnoreCase(a.getAction())))
                .count();
        long pending = allReqs.stream().filter(r -> r.getStatus() == RequisitionStatus.PENDING_APPROVAL).count();
        long blocked = allReqs.stream().filter(r -> r.getStatus() == RequisitionStatus.FLAGGED_FOR_COMPLIANCE).count();

        long eligible = allReqs.stream()
                .filter(r -> r.getStatus() != RequisitionStatus.DRAFT)
                .filter(r -> r.getTotalEstimatedAmount() != null && r.getTotalEstimatedAmount().compareTo(new BigDecimal("25000.00")) <= 0)
                .count();

        double autoRate = eligible > 0 ? Math.round(((double) autoApproved / eligible) * 10000.0) / 100.0 : 0.0;

        List<Long> waitingMinutesList = allReqs.stream()
                .filter(r -> r.getSubmissionDate() != null && r.getApprovalDate() != null)
                .map(r -> java.time.temporal.ChronoUnit.MINUTES.between(r.getSubmissionDate(), r.getApprovalDate()))
                .toList();

        double avgWaitMinutes = waitingMinutesList.isEmpty() ? 0.0
                : Math.round(waitingMinutesList.stream().mapToLong(Long::longValue).average().orElse(0.0) * 10.0) / 10.0;

        String formattedWait = avgWaitMinutes < 60 ? String.format("%.0f mins", avgWaitMinutes)
                : String.format("%.1f hrs", avgWaitMinutes / 60.0);

        return ApprovalAutomationMetricsResponse.builder()
                .totalRequisitions(total)
                .totalSubmittedRequisitions(submitted)
                .automaticallyApprovedRequisitions(autoApproved)
                .awaitingHumanApprovalRequisitions(pending)
                .blockedByComplianceOrBudget(blocked)
                .totalEligibleForAutoApproval(eligible)
                .automaticApprovalRate(autoRate)
                .averageApprovalWaitingTimeMinutes(avgWaitMinutes)
                .averageApprovalWaitingTimeFormatted(formattedWait)
                .build();
    }

    private String generateUniqueRequisitionNumber() {
        int year = Year.now().getValue();
        String candidate;
        do {
            int randomNum = 10000 + secureRandom.nextInt(90000);
            candidate = String.format("PR-%d-%d", year, randomNum);
        } while (requisitionRepository.existsByRequisitionNumber(candidate));
        return candidate;
    }
}
