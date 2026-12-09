package com.enterprise.procurement.supplier;

import org.springframework.data.domain.Page;

/**
 * Service interface for supplier operations.
 */
public interface SupplierService {

    SupplierResponse createSupplier(SupplierRequest request);

    SupplierResponse getSupplierById(Long id);

    SupplierResponse getSupplierByCode(String code);

    Page<SupplierResponse> getAllSuppliers(
            int page,
            int size,
            String sortBy,
            String sortDir,
            String search,
            SupplierStatus status,
            RiskTier riskTier
    );

    SupplierResponse updateSupplier(Long id, SupplierRequest request);

    SupplierResponse updateSupplierStatus(Long id, SupplierStatusUpdateRequest request);

    void deleteSupplier(Long id);
}
