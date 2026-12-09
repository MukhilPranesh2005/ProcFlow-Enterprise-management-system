package com.enterprise.procurement.supplier;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Spring Data JPA repository for Supplier entity.
 */
@Repository
public interface SupplierRepository extends JpaRepository<Supplier, Long> {

    Optional<Supplier> findByIdAndDeletedFalse(Long id);

    Optional<Supplier> findBySupplierCodeAndDeletedFalse(String supplierCode);

    boolean existsBySupplierCode(String supplierCode);

    boolean existsByTaxId(String taxId);

    boolean existsByTaxIdAndIdNot(String taxId, Long id);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    @Query("SELECT s FROM Supplier s WHERE s.deleted = false " +
           "AND (:status IS NULL OR s.status = :status) " +
           "AND (:riskTier IS NULL OR s.riskTier = :riskTier) " +
           "AND (:search IS NULL OR (" +
           "     LOWER(s.legalName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "     LOWER(s.tradeName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "     LOWER(s.supplierCode) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "     LOWER(s.taxId) LIKE LOWER(CONCAT('%', :search, '%'))))")
    Page<Supplier> searchSuppliers(
            @Param("search") String search,
            @Param("status") SupplierStatus status,
            @Param("riskTier") RiskTier riskTier,
            Pageable pageable
    );
}
