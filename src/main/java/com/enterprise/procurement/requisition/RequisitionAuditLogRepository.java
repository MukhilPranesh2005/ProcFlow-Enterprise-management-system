package com.enterprise.procurement.requisition;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RequisitionAuditLogRepository extends JpaRepository<RequisitionAuditLog, Long> {

    List<RequisitionAuditLog> findByRequisitionIdOrderByTimestampAsc(Long requisitionId);
}
