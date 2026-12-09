package com.enterprise.procurement.catalog;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SupplierProductRepository extends JpaRepository<SupplierProduct, Long> {

    List<SupplierProduct> findByProductIdAndActiveTrueOrderByUnitPriceAsc(Long productId);

    List<SupplierProduct> findByProductId(Long productId);

    Optional<SupplierProduct> findByProductIdAndSupplierId(Long productId, Long supplierId);

    List<SupplierProduct> findBySupplierIdAndActiveTrue(Long supplierId);

    @Query("SELECT COUNT(sp) FROM SupplierProduct sp WHERE sp.availabilityStatus = :status AND sp.active = true")
    long countByAvailabilityStatus(@Param("status") AvailabilityStatus status);

    @Query("SELECT p.id FROM Product p WHERE p.active = true AND NOT EXISTS (" +
           "  SELECT sp FROM SupplierProduct sp JOIN sp.supplier s " +
           "  WHERE sp.product = p AND sp.active = true AND s.status = 'ACTIVE' AND s.deleted = false)")
    List<Long> findProductIdsWithoutEligibleSuppliers();
}
