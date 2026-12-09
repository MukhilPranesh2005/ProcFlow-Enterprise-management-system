package com.enterprise.procurement.approval;

import org.springframework.data.domain.Page;

import java.math.BigDecimal;
import java.util.List;

public interface ApprovalHierarchyService {

    ApprovalHierarchyResponse createRule(ApprovalHierarchyRequest request);

    ApprovalHierarchyResponse getRuleById(Long id);

    List<ApprovalHierarchyResponse> resolveApprovalChain(Long departmentId, Long categoryId, BigDecimal amount);

    Page<ApprovalHierarchyResponse> getAllRules(int page, int size, Long departmentId, Long categoryId, Boolean active);

    ApprovalHierarchyResponse updateRule(Long id, ApprovalHierarchyRequest request);

    void deleteRule(Long id);
}
