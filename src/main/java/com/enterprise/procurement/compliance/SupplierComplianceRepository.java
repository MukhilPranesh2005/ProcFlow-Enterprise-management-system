package com.enterprise.procurement.compliance;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface SupplierComplianceRepository extends JpaRepository<SupplierComplianceRecord, Long> {

    List<SupplierComplianceRecord> findBySupplierIdOrderByValidUntilAsc(Long supplierId);

    List<SupplierComplianceRecord> findByStatus(ComplianceStatus status);

    @Query("SELECT c FROM SupplierComplianceRecord c WHERE c.status <> 'REVOKED' " +
           "AND c.validUntil BETWEEN :today AND :thresholdDate " +
           "ORDER BY c.validUntil ASC")
    List<SupplierComplianceRecord> findExpiringCertificates(
            @Param("today") LocalDate today,
            @Param("thresholdDate") LocalDate thresholdDate
    );

    @Query("SELECT c FROM SupplierComplianceRecord c WHERE " +
           "(:supplierId IS NULL OR c.supplier.id = :supplierId) AND " +
           "(:complianceType IS NULL OR c.complianceType = :complianceType) AND " +
           "(:status IS NULL OR c.status = :status) AND " +
           "(:verified IS NULL OR c.verified = :verified)")
    Page<SupplierComplianceRecord> searchCompliance(
            @Param("supplierId") Long supplierId,
            @Param("complianceType") ComplianceType complianceType,
            @Param("status") ComplianceStatus status,
            @Param("verified") Boolean verified,
            Pageable pageable
    );
}
