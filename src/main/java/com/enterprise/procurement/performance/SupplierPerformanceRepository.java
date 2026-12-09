package com.enterprise.procurement.performance;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface SupplierPerformanceRepository extends JpaRepository<SupplierPerformanceRecord, Long> {

    List<SupplierPerformanceRecord> findBySupplierIdOrderByEvaluationDateDesc(Long supplierId);

    Page<SupplierPerformanceRecord> findBySupplierId(Long supplierId, Pageable pageable);

    @Query("SELECT r FROM SupplierPerformanceRecord r WHERE " +
           "(:supplierId IS NULL OR r.supplier.id = :supplierId) AND " +
           "(:startDate IS NULL OR r.evaluationDate >= :startDate) AND " +
           "(:endDate IS NULL OR r.evaluationDate <= :endDate)")
    Page<SupplierPerformanceRecord> searchEvaluations(
            @Param("supplierId") Long supplierId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            Pageable pageable
    );
}
