package com.enterprise.procurement.department;

import org.springframework.data.domain.Page;

import java.util.List;

public interface DepartmentService {

    DepartmentResponse createDepartment(DepartmentRequest request);

    DepartmentResponse getDepartmentById(Long id);

    DepartmentResponse getDepartmentByCode(String code);

    List<DepartmentResponse> getAllActiveDepartments();

    Page<DepartmentResponse> getAllDepartments(int page, int size, String sortBy, String sortDir, String search, Boolean active);

    DepartmentResponse updateDepartment(Long id, DepartmentRequest request);

    void deleteDepartment(Long id);
}
