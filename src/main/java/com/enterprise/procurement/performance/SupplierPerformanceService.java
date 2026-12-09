package com.enterprise.procurement.performance;

import org.springframework.data.domain.Page;

import java.time.LocalDate;
import java.util.List;

public interface SupplierPerformanceService {

    PerformanceRecordResponse recordEvaluation(Long supplierId, PerformanceRecordRequest request);

    PerformanceRecordResponse getEvaluationById(Long id);

    List<PerformanceRecordResponse> getSupplierEvaluations(Long supplierId);

    Page<PerformanceRecordResponse> searchEvaluations(
            Long supplierId,
            LocalDate startDate,
            LocalDate endDate,
            int page,
            int size
    );

    SupplierPerformanceSummary getSupplierPerformanceSummary(Long supplierId);

    void deleteEvaluation(Long id);
}
