package com.enterprise.procurement.department;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DepartmentRepository extends JpaRepository<Department, Long> {

    Optional<Department> findByDeptCode(String deptCode);

    boolean existsByDeptCode(String deptCode);

    boolean existsByDeptCodeAndIdNot(String deptCode, Long id);

    boolean existsByCostCenterCode(String costCenterCode);

    boolean existsByCostCenterCodeAndIdNot(String costCenterCode, Long id);

    List<Department> findByActiveTrue();

    @Query("SELECT d FROM Department d WHERE " +
           "(:active IS NULL OR d.active = :active) AND " +
           "(:search IS NULL OR (" +
           " LOWER(d.name) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           " LOWER(d.deptCode) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           " LOWER(d.costCenterCode) LIKE LOWER(CONCAT('%', :search, '%'))))")
    Page<Department> searchDepartments(
            @Param("search") String search,
            @Param("active") Boolean active,
            Pageable pageable
    );
}
