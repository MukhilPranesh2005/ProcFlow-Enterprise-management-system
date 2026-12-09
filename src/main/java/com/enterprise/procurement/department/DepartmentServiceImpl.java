package com.enterprise.procurement.department;

import com.enterprise.procurement.common.exception.DuplicateResourceException;
import com.enterprise.procurement.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class DepartmentServiceImpl implements DepartmentService {

    private final DepartmentRepository departmentRepository;

    @Override
    public DepartmentResponse createDepartment(DepartmentRequest request) {
        log.info("Creating department with code: {}", request.getDeptCode());

        if (departmentRepository.existsByDeptCode(request.getDeptCode())) {
            throw new DuplicateResourceException("Department", "deptCode", request.getDeptCode());
        }
        if (departmentRepository.existsByCostCenterCode(request.getCostCenterCode())) {
            throw new DuplicateResourceException("Department", "costCenterCode", request.getCostCenterCode());
        }

        Department dept = Department.builder()
                .deptCode(request.getDeptCode().toUpperCase())
                .name(request.getName())
                .costCenterCode(request.getCostCenterCode().toUpperCase())
                .headOfDepartmentEmail(request.getHeadOfDepartmentEmail())
                .budgetAllocation(request.getBudgetAllocation())
                .active(request.getActive() != null ? request.getActive() : true)
                .build();

        Department saved = departmentRepository.save(dept);
        return DepartmentResponse.fromEntity(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public DepartmentResponse getDepartmentById(Long id) {
        Department dept = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department", "id", id));
        return DepartmentResponse.fromEntity(dept);
    }

    @Override
    @Transactional(readOnly = true)
    public DepartmentResponse getDepartmentByCode(String code) {
        Department dept = departmentRepository.findByDeptCode(code)
                .orElseThrow(() -> new ResourceNotFoundException("Department", "deptCode", code));
        return DepartmentResponse.fromEntity(dept);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DepartmentResponse> getAllActiveDepartments() {
        return departmentRepository.findByActiveTrue()
                .stream()
                .map(DepartmentResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<DepartmentResponse> getAllDepartments(int page, int size, String sortBy, String sortDir, String search, Boolean active) {
        Sort sort = sortDir.equalsIgnoreCase(Sort.Direction.ASC.name()) ?
                Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        String trimmed = (search != null && !search.trim().isEmpty()) ? search.trim() : null;
        return departmentRepository.searchDepartments(trimmed, active, pageable)
                .map(DepartmentResponse::fromEntity);
    }

    @Override
    public DepartmentResponse updateDepartment(Long id, DepartmentRequest request) {
        Department dept = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department", "id", id));

        if (departmentRepository.existsByDeptCodeAndIdNot(request.getDeptCode(), id)) {
            throw new DuplicateResourceException("Department", "deptCode", request.getDeptCode());
        }
        if (departmentRepository.existsByCostCenterCodeAndIdNot(request.getCostCenterCode(), id)) {
            throw new DuplicateResourceException("Department", "costCenterCode", request.getCostCenterCode());
        }

        dept.setDeptCode(request.getDeptCode().toUpperCase());
        dept.setName(request.getName());
        dept.setCostCenterCode(request.getCostCenterCode().toUpperCase());
        dept.setHeadOfDepartmentEmail(request.getHeadOfDepartmentEmail());
        dept.setBudgetAllocation(request.getBudgetAllocation());
        if (request.getActive() != null) {
            dept.setActive(request.getActive());
        }

        Department updated = departmentRepository.save(dept);
        return DepartmentResponse.fromEntity(updated);
    }

    @Override
    public void deleteDepartment(Long id) {
        Department dept = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department", "id", id));

        dept.setActive(false);
        departmentRepository.save(dept);
    }
}
