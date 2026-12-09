package com.enterprise.procurement.order;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, Long> {

    Optional<PurchaseOrder> findByOrderNumber(String orderNumber);

    boolean existsByOrderNumber(String orderNumber);

    Optional<PurchaseOrder> findByRequisitionId(Long requisitionId);

    @Query("SELECT po FROM PurchaseOrder po WHERE " +
           "(:status IS NULL OR po.status = :status) AND " +
           "(:supplierId IS NULL OR po.supplier.id = :supplierId) AND " +
           "(:deptId IS NULL OR po.department.id = :deptId) AND " +
           "(:searchTerm IS NULL OR " +
           "  LOWER(po.orderNumber) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "  LOWER(po.title) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "  LOWER(po.supplier.legalName) LIKE LOWER(CONCAT('%', :searchTerm, '%')))")
    Page<PurchaseOrder> searchPurchaseOrders(
            @Param("status") OrderStatus status,
            @Param("supplierId") Long supplierId,
            @Param("deptId") Long deptId,
            @Param("searchTerm") String searchTerm,
            Pageable pageable
    );

    @Query("SELECT po FROM PurchaseOrder po WHERE " +
           "po.expectedDeliveryDate < :today AND " +
           "po.status IN ('ISSUED', 'CONFIRMED', 'PARTIALLY_DELIVERED')")
    List<PurchaseOrder> findOverdueOrders(@Param("today") LocalDate today);

    long countByStatus(OrderStatus status);

    @Query("SELECT COALESCE(SUM(po.totalAmount), 0) FROM PurchaseOrder po WHERE po.status <> 'CANCELLED'")
    BigDecimal calculateTotalCommittedSpend();

    @Query("SELECT COALESCE(AVG(po.fulfillmentPercentage), 0.0) FROM PurchaseOrder po WHERE po.status <> 'CANCELLED'")
    Double calculateAverageFulfillmentPercentage();
}
