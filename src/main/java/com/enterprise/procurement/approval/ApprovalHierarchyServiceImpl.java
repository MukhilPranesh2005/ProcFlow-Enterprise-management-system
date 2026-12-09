package com.enterprise.procurement.approval;

import com.enterprise.procurement.category.Category;
import com.enterprise.procurement.category.CategoryRepository;
import com.enterprise.procurement.common.exception.BusinessRuleException;
import com.enterprise.procurement.common.exception.ResourceNotFoundException;
import com.enterprise.procurement.department.Department;
import com.enterprise.procurement.department.DepartmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class ApprovalHierarchyServiceImpl implements ApprovalHierarchyService {

    private final ApprovalHierarchyRepository approvalRepository;
    private final DepartmentRepository departmentRepository;
    private final CategoryRepository categoryRepository;

    @Override
    public ApprovalHierarchyResponse createRule(ApprovalHierarchyRequest request) {
        log.info("Creating approval rule for Tier {} - {}", request.getApprovalTier(), request.getApproverRole());

        validateThresholds(request.getMinThresholdAmount(), request.getMaxThresholdAmount());

        Department department = null;
        if (request.getDepartmentId() != null) {
            department = departmentRepository.findById(request.getDepartmentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Department", "id", request.getDepartmentId()));
        }

        Category category = null;
        if (request.getCategoryId() != null) {
            category = categoryRepository.findById(request.getCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Category", "id", request.getCategoryId()));
        }

        ApprovalHierarchy rule = ApprovalHierarchy.builder()
                .department(department)
                .category(category)
                .approvalTier(request.getApprovalTier())
                .approverRole(request.getApproverRole())
                .approverEmail(request.getApproverEmail())
                .minThresholdAmount(request.getMinThresholdAmount())
                .maxThresholdAmount(request.getMaxThresholdAmount())
                .active(request.getActive() != null ? request.getActive() : true)
                .autoApprovalAllowed(Boolean.TRUE.equals(request.getAutoApprovalAllowed()))
                .maxAutoApprovalAmount(request.getMaxAutoApprovalAmount())
                .requiresBudgetCheck(!Boolean.FALSE.equals(request.getRequiresBudgetCheck()))
                .requiresCategoryLimitCheck(!Boolean.FALSE.equals(request.getRequiresCategoryLimitCheck()))
                .maxSupplierRiskTier(request.getMaxSupplierRiskTier() != null ? request.getMaxSupplierRiskTier() : com.enterprise.procurement.supplier.RiskTier.LOW)
                .allowSelfApproval(Boolean.TRUE.equals(request.getAllowSelfApproval()))
                .build();

        ApprovalHierarchy saved = approvalRepository.save(rule);
        return ApprovalHierarchyResponse.fromEntity(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public ApprovalHierarchyResponse getRuleById(Long id) {
        ApprovalHierarchy rule = approvalRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ApprovalHierarchy", "id", id));
        return ApprovalHierarchyResponse.fromEntity(rule);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ApprovalHierarchyResponse> resolveApprovalChain(Long departmentId, Long categoryId, BigDecimal amount) {
        log.info("Resolving approval chain for Dept ID: {}, Category ID: {}, Amount: {}", departmentId, categoryId, amount);
        if (amount == null || amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessRuleException("Evaluation amount must be non-negative");
        }

        List<ApprovalHierarchy> chain = approvalRepository.resolveApprovalChain(departmentId, categoryId, amount);
        return chain.stream()
                .map(ApprovalHierarchyResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ApprovalHierarchyResponse> getAllRules(int page, int size, Long departmentId, Long categoryId, Boolean active) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("approvalTier").ascending());
        return approvalRepository.searchApprovalHierarchies(departmentId, categoryId, active, pageable)
                .map(ApprovalHierarchyResponse::fromEntity);
    }

    @Override
    public ApprovalHierarchyResponse updateRule(Long id, ApprovalHierarchyRequest request) {
        ApprovalHierarchy rule = approvalRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ApprovalHierarchy", "id", id));

        validateThresholds(request.getMinThresholdAmount(), request.getMaxThresholdAmount());

        Department department = null;
        if (request.getDepartmentId() != null) {
            department = departmentRepository.findById(request.getDepartmentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Department", "id", request.getDepartmentId()));
        }

        Category category = null;
        if (request.getCategoryId() != null) {
            category = categoryRepository.findById(request.getCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Category", "id", request.getCategoryId()));
        }

        rule.setDepartment(department);
        rule.setCategory(category);
        rule.setApprovalTier(request.getApprovalTier());
        rule.setApproverRole(request.getApproverRole());
        rule.setApproverEmail(request.getApproverEmail());
        rule.setMinThresholdAmount(request.getMinThresholdAmount());
        rule.setMaxThresholdAmount(request.getMaxThresholdAmount());
        if (request.getActive() != null) {
            rule.setActive(request.getActive());
        }
        if (request.getAutoApprovalAllowed() != null) {
            rule.setAutoApprovalAllowed(request.getAutoApprovalAllowed());
        }
        rule.setMaxAutoApprovalAmount(request.getMaxAutoApprovalAmount());
        if (request.getRequiresBudgetCheck() != null) {
            rule.setRequiresBudgetCheck(request.getRequiresBudgetCheck());
        }
        if (request.getRequiresCategoryLimitCheck() != null) {
            rule.setRequiresCategoryLimitCheck(request.getRequiresCategoryLimitCheck());
        }
        if (request.getMaxSupplierRiskTier() != null) {
            rule.setMaxSupplierRiskTier(request.getMaxSupplierRiskTier());
        }
        if (request.getAllowSelfApproval() != null) {
            rule.setAllowSelfApproval(request.getAllowSelfApproval());
        }

        ApprovalHierarchy updated = approvalRepository.save(rule);
        return ApprovalHierarchyResponse.fromEntity(updated);
    }

    @Override
    public void deleteRule(Long id) {
        ApprovalHierarchy rule = approvalRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ApprovalHierarchy", "id", id));
        rule.setActive(false);
        approvalRepository.save(rule);
    }

    private void validateThresholds(BigDecimal min, BigDecimal max) {
        if (min != null && max != null && min.compareTo(max) > 0) {
            throw new BusinessRuleException(
                    String.format("Minimum threshold amount (%s) cannot exceed maximum threshold amount (%s)", min, max)
            );
        }
    }
}
