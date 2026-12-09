package com.enterprise.procurement.performance;

import com.enterprise.procurement.common.exception.ResourceNotFoundException;
import com.enterprise.procurement.supplier.Supplier;
import com.enterprise.procurement.supplier.SupplierRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class SupplierPerformanceServiceImpl implements SupplierPerformanceService {

    private final SupplierPerformanceRepository performanceRepository;
    private final SupplierRepository supplierRepository;

    @Override
    public PerformanceRecordResponse recordEvaluation(Long supplierId, PerformanceRecordRequest request) {
        log.info("Recording performance evaluation for supplier ID: {}", supplierId);

        Supplier supplier = supplierRepository.findByIdAndDeletedFalse(supplierId)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", "id", supplierId));

        BigDecimal overall = calculateOverallRating(
                request.getQualityScore(),
                request.getDeliveryPunctualityScore(),
                request.getResponsivenessScore()
        );

        SupplierPerformanceRecord record = SupplierPerformanceRecord.builder()
                .supplier(supplier)
                .evaluationDate(request.getEvaluationDate())
                .qualityScore(request.getQualityScore().setScale(2, RoundingMode.HALF_UP))
                .deliveryPunctualityScore(request.getDeliveryPunctualityScore().setScale(2, RoundingMode.HALF_UP))
                .responsivenessScore(request.getResponsivenessScore().setScale(2, RoundingMode.HALF_UP))
                .overallRating(overall)
                .remarks(request.getRemarks())
                .evaluatedBy(request.getEvaluatedBy())
                .build();

        SupplierPerformanceRecord saved = performanceRepository.save(record);
        return PerformanceRecordResponse.fromEntity(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PerformanceRecordResponse getEvaluationById(Long id) {
        SupplierPerformanceRecord record = performanceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PerformanceRecord", "id", id));
        return PerformanceRecordResponse.fromEntity(record);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PerformanceRecordResponse> getSupplierEvaluations(Long supplierId) {
        if (!supplierRepository.existsById(supplierId)) {
            throw new ResourceNotFoundException("Supplier", "id", supplierId);
        }
        return performanceRepository.findBySupplierIdOrderByEvaluationDateDesc(supplierId)
                .stream()
                .map(PerformanceRecordResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PerformanceRecordResponse> searchEvaluations(
            Long supplierId,
            LocalDate startDate,
            LocalDate endDate,
            int page,
            int size
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("evaluationDate").descending());
        return performanceRepository.searchEvaluations(supplierId, startDate, endDate, pageable)
                .map(PerformanceRecordResponse::fromEntity);
    }

    @Override
    @Transactional(readOnly = true)
    public SupplierPerformanceSummary getSupplierPerformanceSummary(Long supplierId) {
        Supplier supplier = supplierRepository.findByIdAndDeletedFalse(supplierId)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", "id", supplierId));

        List<SupplierPerformanceRecord> records = performanceRepository.findBySupplierIdOrderByEvaluationDateDesc(supplierId);

        if (records.isEmpty()) {
            return SupplierPerformanceSummary.builder()
                    .supplierId(supplier.getId())
                    .supplierCode(supplier.getSupplierCode())
                    .supplierLegalName(supplier.getLegalName())
                    .totalEvaluations(0)
                    .averageQualityScore(BigDecimal.ZERO)
                    .averageDeliveryScore(BigDecimal.ZERO)
                    .averageResponsivenessScore(BigDecimal.ZERO)
                    .averageOverallRating(BigDecimal.ZERO)
                    .performanceGrade("N/A - No Evaluations")
                    .build();
        }

        BigDecimal sumQuality = BigDecimal.ZERO;
        BigDecimal sumDelivery = BigDecimal.ZERO;
        BigDecimal sumResp = BigDecimal.ZERO;
        BigDecimal sumOverall = BigDecimal.ZERO;

        for (SupplierPerformanceRecord r : records) {
            sumQuality = sumQuality.add(r.getQualityScore());
            sumDelivery = sumDelivery.add(r.getDeliveryPunctualityScore());
            sumResp = sumResp.add(r.getResponsivenessScore());
            sumOverall = sumOverall.add(r.getOverallRating());
        }

        BigDecimal count = BigDecimal.valueOf(records.size());
        BigDecimal avgQuality = sumQuality.divide(count, 2, RoundingMode.HALF_UP);
        BigDecimal avgDelivery = sumDelivery.divide(count, 2, RoundingMode.HALF_UP);
        BigDecimal avgResp = sumResp.divide(count, 2, RoundingMode.HALF_UP);
        BigDecimal avgOverall = sumOverall.divide(count, 2, RoundingMode.HALF_UP);

        String grade;
        if (avgOverall.compareTo(BigDecimal.valueOf(90)) >= 0) {
            grade = "A - Excellent";
        } else if (avgOverall.compareTo(BigDecimal.valueOf(80)) >= 0) {
            grade = "B - Good";
        } else if (avgOverall.compareTo(BigDecimal.valueOf(70)) >= 0) {
            grade = "C - Satisfactory";
        } else {
            grade = "D - Needs Improvement";
        }

        return SupplierPerformanceSummary.builder()
                .supplierId(supplier.getId())
                .supplierCode(supplier.getSupplierCode())
                .supplierLegalName(supplier.getLegalName())
                .totalEvaluations(records.size())
                .averageQualityScore(avgQuality)
                .averageDeliveryScore(avgDelivery)
                .averageResponsivenessScore(avgResp)
                .averageOverallRating(avgOverall)
                .performanceGrade(grade)
                .build();
    }

    @Override
    public void deleteEvaluation(Long id) {
        SupplierPerformanceRecord record = performanceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PerformanceRecord", "id", id));
        performanceRepository.delete(record);
    }

    private BigDecimal calculateOverallRating(BigDecimal quality, BigDecimal delivery, BigDecimal responsiveness) {
        // Weighted formula: 40% Quality, 35% Delivery, 25% Responsiveness
        BigDecimal qWeight = quality.multiply(new BigDecimal("0.40"));
        BigDecimal dWeight = delivery.multiply(new BigDecimal("0.35"));
        BigDecimal rWeight = responsiveness.multiply(new BigDecimal("0.25"));
        return qWeight.add(dWeight).add(rWeight).setScale(2, RoundingMode.HALF_UP);
    }
}
