package com.enterprise.procurement.approval;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface ApprovalHierarchyRepository extends JpaRepository<ApprovalHierarchy, Long> {

    List<ApprovalHierarchy> findByDepartmentIdAndActiveTrueOrderByApprovalTierAsc(Long departmentId);

    List<ApprovalHierarchy> findByCategoryIdAndActiveTrueOrderByApprovalTierAsc(Long categoryId);

    /**
     * Finds the required approval chain for a given department, category, and monetary amount.
     * Considers both specific rules and global wildcard rules (null department/category).
     */
    @Query("SELECT h FROM ApprovalHierarchy h WHERE h.active = true " +
           "AND (:deptId IS NULL OR h.department IS NULL OR h.department.id = :deptId) " +
           "AND (:catId IS NULL OR h.category IS NULL OR h.category.id = :catId) " +
           "AND (h.minThresholdAmount <= :amount) " +
           "AND (h.maxThresholdAmount IS NULL OR h.maxThresholdAmount >= :amount) " +
           "ORDER BY h.approvalTier ASC")
    List<ApprovalHierarchy> resolveApprovalChain(
            @Param("deptId") Long deptId,
            @Param("catId") Long catId,
            @Param("amount") BigDecimal amount
    );

    @Query("SELECT h FROM ApprovalHierarchy h WHERE " +
           "(:deptId IS NULL OR h.department IS NULL OR h.department.id = :deptId) AND " +
           "(:catId IS NULL OR h.category IS NULL OR h.category.id = :catId) AND " +
           "(:active IS NULL OR h.active = :active)")
    Page<ApprovalHierarchy> searchApprovalHierarchies(
            @Param("deptId") Long deptId,
            @Param("catId") Long catId,
            @Param("active") Boolean active,
            Pageable pageable
    );
}
