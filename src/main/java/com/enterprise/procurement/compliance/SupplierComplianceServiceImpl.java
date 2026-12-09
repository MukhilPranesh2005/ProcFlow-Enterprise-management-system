package com.enterprise.procurement.compliance;

import com.enterprise.procurement.common.exception.BusinessRuleException;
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

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class SupplierComplianceServiceImpl implements SupplierComplianceService {

    private final SupplierComplianceRepository complianceRepository;
    private final SupplierRepository supplierRepository;

    @Override
    public ComplianceRecordResponse registerCertificate(Long supplierId, ComplianceRecordRequest request) {
        log.info("Registering compliance certificate {} for supplier ID: {}", request.getCertificateNumber(), supplierId);

        Supplier supplier = supplierRepository.findByIdAndDeletedFalse(supplierId)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", "id", supplierId));

        if (request.getValidFrom() != null && request.getValidUntil().isBefore(request.getValidFrom())) {
            throw new BusinessRuleException("Certificate expiry date (validUntil) cannot precede validFrom date");
        }

        SupplierComplianceRecord record = SupplierComplianceRecord.builder()
                .supplier(supplier)
                .complianceType(request.getComplianceType())
                .certificateNumber(request.getCertificateNumber())
                .issuingAuthority(request.getIssuingAuthority())
                .validFrom(request.getValidFrom())
                .validUntil(request.getValidUntil())
                .verified(request.getVerified() != null ? request.getVerified() : false)
                .verifiedBy(request.getVerifiedBy())
                .documentUrl(request.getDocumentUrl())
                .remarks(request.getRemarks())
                .build();

        record.refreshStatus();
        SupplierComplianceRecord saved = complianceRepository.save(record);
        return ComplianceRecordResponse.fromEntity(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public ComplianceRecordResponse getCertificateById(Long id) {
        SupplierComplianceRecord record = complianceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ComplianceRecord", "id", id));
        // Do NOT call refreshStatus() on a managed entity inside readOnly tx;
        // derive the display status for the response without persisting it.
        return ComplianceRecordResponse.fromEntityWithRefreshedStatus(record);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ComplianceRecordResponse> getSupplierCertificates(Long supplierId) {
        if (!supplierRepository.existsById(supplierId)) {
            throw new ResourceNotFoundException("Supplier", "id", supplierId);
        }
        List<SupplierComplianceRecord> records = complianceRepository.findBySupplierIdOrderByValidUntilAsc(supplierId);
        return records.stream().map(ComplianceRecordResponse::fromEntityWithRefreshedStatus).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ComplianceRecordResponse> getExpiringCertificates(int daysThreshold) {
        LocalDate today = LocalDate.now();
        LocalDate threshold = today.plusDays(daysThreshold);
        List<SupplierComplianceRecord> records = complianceRepository.findExpiringCertificates(today, threshold);
        return records.stream().map(ComplianceRecordResponse::fromEntityWithRefreshedStatus).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ComplianceRecordResponse> searchCertificates(
            Long supplierId,
            ComplianceType complianceType,
            ComplianceStatus status,
            Boolean verified,
            int page,
            int size
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("validUntil").ascending());
        Page<SupplierComplianceRecord> records = complianceRepository.searchCompliance(supplierId, complianceType, status, verified, pageable);
        return records.map(ComplianceRecordResponse::fromEntityWithRefreshedStatus);
    }

    @Override
    public ComplianceRecordResponse verifyCertificate(Long id, String verifiedBy) {
        SupplierComplianceRecord record = complianceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ComplianceRecord", "id", id));

        record.setVerified(true);
        record.setVerifiedBy(verifiedBy != null ? verifiedBy : "System Auditor");
        record.refreshStatus();

        SupplierComplianceRecord updated = complianceRepository.save(record);
        return ComplianceRecordResponse.fromEntity(updated);
    }

    @Override
    public ComplianceRecordResponse revokeCertificate(Long id, String remarks) {
        SupplierComplianceRecord record = complianceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ComplianceRecord", "id", id));

        record.setStatus(ComplianceStatus.REVOKED);
        record.setRemarks(remarks);

        SupplierComplianceRecord updated = complianceRepository.save(record);
        return ComplianceRecordResponse.fromEntity(updated);
    }

    @Override
    public void deleteCertificate(Long id) {
        SupplierComplianceRecord record = complianceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ComplianceRecord", "id", id));
        complianceRepository.delete(record);
    }
}
