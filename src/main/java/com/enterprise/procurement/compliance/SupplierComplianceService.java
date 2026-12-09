package com.enterprise.procurement.compliance;

import org.springframework.data.domain.Page;

import java.util.List;

public interface SupplierComplianceService {

    ComplianceRecordResponse registerCertificate(Long supplierId, ComplianceRecordRequest request);

    ComplianceRecordResponse getCertificateById(Long id);

    List<ComplianceRecordResponse> getSupplierCertificates(Long supplierId);

    List<ComplianceRecordResponse> getExpiringCertificates(int daysThreshold);

    Page<ComplianceRecordResponse> searchCertificates(
            Long supplierId,
            ComplianceType complianceType,
            ComplianceStatus status,
            Boolean verified,
            int page,
            int size
    );

    ComplianceRecordResponse verifyCertificate(Long id, String verifiedBy);

    ComplianceRecordResponse revokeCertificate(Long id, String remarks);

    void deleteCertificate(Long id);
}
