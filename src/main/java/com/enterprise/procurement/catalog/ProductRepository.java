package com.enterprise.procurement.catalog;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    Optional<Product> findByProductCode(String productCode);

    boolean existsByProductCode(String productCode);

    @Query("SELECT DISTINCT p FROM Product p " +
           "LEFT JOIN p.supplierOfferings sp " +
           "WHERE (:active IS NULL OR p.active = :active) " +
           "AND (:categoryId IS NULL OR p.category.id = :categoryId OR p.category.parentCategory.id = :categoryId) " +
           "AND (:supplierId IS NULL OR (sp.supplier.id = :supplierId AND sp.active = true)) " +
           "AND (:availabilityStatus IS NULL OR (sp.availabilityStatus = :availabilityStatus AND sp.active = true)) " +
           "AND (:maxLeadDays IS NULL OR (sp.estimatedLeadDays <= :maxLeadDays AND sp.active = true)) " +
           "AND (:minPrice IS NULL OR (sp.unitPrice >= :minPrice AND sp.active = true)) " +
           "AND (:maxPrice IS NULL OR (sp.unitPrice <= :maxPrice AND sp.active = true)) " +
           "AND (:searchTerm IS NULL OR :searchTerm = '' OR " +
           "     LOWER(p.name) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "     LOWER(p.productCode) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "     LOWER(p.description) LIKE LOWER(CONCAT('%', :searchTerm, '%')))")
    Page<Product> searchProducts(
            @Param("searchTerm") String searchTerm,
            @Param("categoryId") Long categoryId,
            @Param("supplierId") Long supplierId,
            @Param("availabilityStatus") AvailabilityStatus availabilityStatus,
            @Param("maxLeadDays") Integer maxLeadDays,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice,
            @Param("active") Boolean active,
            Pageable pageable
    );
}
