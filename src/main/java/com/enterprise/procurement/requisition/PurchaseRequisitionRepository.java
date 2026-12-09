package com.enterprise.procurement.requisition;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PurchaseRequisitionRepository extends JpaRepository<PurchaseRequisition, Long> {

    Optional<PurchaseRequisition> findByRequisitionNumber(String requisitionNumber);

    boolean existsByRequisitionNumber(String requisitionNumber);

    @Query("SELECT r FROM PurchaseRequisition r WHERE " +
           "(:status IS NULL OR r.status = :status) AND " +
           "(:deptId IS NULL OR r.department.id = :deptId) AND " +
           "(:supplierId IS NULL OR (r.supplier IS NOT NULL AND r.supplier.id = :supplierId)) AND " +
           "(:requesterEmail IS NULL OR LOWER(r.requesterEmail) = LOWER(:requesterEmail)) AND " +
           "(:searchTerm IS NULL OR " +
           "  LOWER(r.requisitionNumber) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "  LOWER(r.title) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "  LOWER(r.description) LIKE LOWER(CONCAT('%', :searchTerm, '%')))")
    Page<PurchaseRequisition> searchRequisitions(
            @Param("status") RequisitionStatus status,
            @Param("deptId") Long deptId,
            @Param("supplierId") Long supplierId,
            @Param("requesterEmail") String requesterEmail,
            @Param("searchTerm") String searchTerm,
            Pageable pageable
    );

    /**
     * Finds requisitions ready for Purchase Order generation (status = APPROVED and no PO generated yet).
     * Foundation hook for Module 3.
     */
    @Query("SELECT r FROM PurchaseRequisition r WHERE r.status = :status AND (r.associatedPoNumber IS NULL OR r.associatedPoNumber = '')")
    Page<PurchaseRequisition> findReadyForPurchaseOrder(@Param("status") RequisitionStatus status, Pageable pageable);

    /**
     * Finds requisitions where the specified approver currently has an action pending.
     */
    @Query("SELECT DISTINCT r FROM PurchaseRequisition r JOIN r.approvalSteps s " +
           "WHERE r.status = 'PENDING_APPROVAL' " +
           "AND s.stepStatus = 'PENDING' " +
           "AND LOWER(s.approverEmail) = LOWER(:approverEmail)")
    Page<PurchaseRequisition> findPendingApprovalsByApproverEmail(@Param("approverEmail") String approverEmail, Pageable pageable);
}
