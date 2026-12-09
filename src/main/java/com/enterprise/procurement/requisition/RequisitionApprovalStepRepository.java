package com.enterprise.procurement.requisition;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RequisitionApprovalStepRepository extends JpaRepository<RequisitionApprovalStep, Long> {

    List<RequisitionApprovalStep> findByRequisitionIdOrderByStepOrderAsc(Long requisitionId);

    Optional<RequisitionApprovalStep> findFirstByRequisitionIdAndStepStatusOrderByStepOrderAsc(
            Long requisitionId,
            StepStatus stepStatus
    );

    List<RequisitionApprovalStep> findByApproverEmailAndStepStatus(String approverEmail, StepStatus stepStatus);
}
