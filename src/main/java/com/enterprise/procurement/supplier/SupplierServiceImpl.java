package com.enterprise.procurement.supplier;

import com.enterprise.procurement.common.exception.DuplicateResourceException;
import com.enterprise.procurement.common.exception.InvalidStatusTransitionException;
import com.enterprise.procurement.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Implementation of SupplierService enforcing business validation, code generation,
 * and status transition rules.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class SupplierServiceImpl implements SupplierService {

    private final SupplierRepository supplierRepository;
    private final AtomicLong codeSequence = new AtomicLong(System.currentTimeMillis() % 100000);

    @Override
    public SupplierResponse createSupplier(SupplierRequest request) {
        log.info("Creating new supplier with Tax ID: {}", request.getTaxId());

        String normalizedEmail = request.getEmail().trim().toLowerCase();

        if (supplierRepository.existsByTaxId(request.getTaxId())) {
            throw new DuplicateResourceException("Supplier", "taxId", request.getTaxId());
        }

        if (supplierRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("Supplier", "email", normalizedEmail);
        }

        String supplierCode = generateSupplierCode();

        Supplier supplier = Supplier.builder()
                .supplierCode(supplierCode)
                .legalName(request.getLegalName())
                .tradeName(request.getTradeName())
                .taxId(request.getTaxId())
                .registrationNumber(request.getRegistrationNumber())
                .email(normalizedEmail)
                .phone(request.getPhone())
                .addressLine1(request.getAddressLine1())
                .addressLine2(request.getAddressLine2())
                .city(request.getCity())
                .state(request.getState())
                .country(request.getCountry())
                .postalCode(request.getPostalCode())
                .contactPersonName(request.getContactPersonName())
                .contactPersonPhone(request.getContactPersonPhone())
                .contactPersonEmail(request.getContactPersonEmail())
                .bankAccountNumber(request.getBankAccountNumber())
                .bankName(request.getBankName())
                .bankBranch(request.getBankBranch())
                .bankSwiftBic(request.getBankSwiftBic())
                .status(SupplierStatus.DRAFT)
                .riskTier(request.getRiskTier())
                .deleted(false)
                .build();

        Supplier saved = supplierRepository.save(supplier);
        log.info("Created supplier with ID: {} and Code: {}", saved.getId(), saved.getSupplierCode());
        return SupplierResponse.fromEntity(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public SupplierResponse getSupplierById(Long id) {
        Supplier supplier = supplierRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", "id", id));
        return SupplierResponse.fromEntity(supplier);
    }

    @Override
    @Transactional(readOnly = true)
    public SupplierResponse getSupplierByCode(String code) {
        Supplier supplier = supplierRepository.findBySupplierCodeAndDeletedFalse(code)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", "supplierCode", code));
        return SupplierResponse.fromEntity(supplier);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<SupplierResponse> getAllSuppliers(
            int page,
            int size,
            String sortBy,
            String sortDir,
            String search,
            SupplierStatus status,
            RiskTier riskTier
    ) {
        Sort sort = sortDir.equalsIgnoreCase(Sort.Direction.ASC.name()) ?
                Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        String trimmedSearch = (search != null && !search.trim().isEmpty()) ? search.trim() : null;
        Page<Supplier> supplierPage = supplierRepository.searchSuppliers(trimmedSearch, status, riskTier, pageable);

        return supplierPage.map(SupplierResponse::fromEntity);
    }

    @Override
    public SupplierResponse updateSupplier(Long id, SupplierRequest request) {
        log.info("Updating supplier ID: {}", id);
        Supplier supplier = supplierRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", "id", id));

        String normalizedEmail = request.getEmail().trim().toLowerCase();

        if (supplierRepository.existsByTaxIdAndIdNot(request.getTaxId(), id)) {
            throw new DuplicateResourceException("Supplier", "taxId", request.getTaxId());
        }

        if (supplierRepository.existsByEmailIgnoreCaseAndIdNot(normalizedEmail, id)) {
            throw new DuplicateResourceException("Supplier", "email", normalizedEmail);
        }

        supplier.setLegalName(request.getLegalName());
        supplier.setTradeName(request.getTradeName());
        supplier.setTaxId(request.getTaxId());
        supplier.setRegistrationNumber(request.getRegistrationNumber());
        supplier.setEmail(normalizedEmail);
        supplier.setPhone(request.getPhone());
        supplier.setAddressLine1(request.getAddressLine1());
        supplier.setAddressLine2(request.getAddressLine2());
        supplier.setCity(request.getCity());
        supplier.setState(request.getState());
        supplier.setCountry(request.getCountry());
        supplier.setPostalCode(request.getPostalCode());
        supplier.setContactPersonName(request.getContactPersonName());
        supplier.setContactPersonPhone(request.getContactPersonPhone());
        supplier.setContactPersonEmail(request.getContactPersonEmail());
        supplier.setBankAccountNumber(request.getBankAccountNumber());
        supplier.setBankName(request.getBankName());
        supplier.setBankBranch(request.getBankBranch());
        supplier.setBankSwiftBic(request.getBankSwiftBic());
        supplier.setRiskTier(request.getRiskTier());

        Supplier updated = supplierRepository.save(supplier);
        return SupplierResponse.fromEntity(updated);
    }

    @Override
    public SupplierResponse updateSupplierStatus(Long id, SupplierStatusUpdateRequest request) {
        log.info("Updating status for supplier ID: {} to {}", id, request.getTargetStatus());
        Supplier supplier = supplierRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", "id", id));

        SupplierStatus currentStatus = supplier.getStatus();
        SupplierStatus targetStatus = request.getTargetStatus();

        if (!currentStatus.canTransitionTo(targetStatus)) {
            throw new InvalidStatusTransitionException("Supplier", currentStatus, targetStatus);
        }

        supplier.setStatus(targetStatus);
        supplier.setStatusRemarks(request.getRemarks());

        Supplier updated = supplierRepository.save(supplier);
        log.info("Supplier ID: {} transitioned from {} to {}", id, currentStatus, targetStatus);
        return SupplierResponse.fromEntity(updated);
    }

    @Override
    public void deleteSupplier(Long id) {
        log.info("Decommissioning (soft-deleting) supplier ID: {}", id);
        Supplier supplier = supplierRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", "id", id));

        supplier.setDeleted(true);
        supplier.setStatus(SupplierStatus.INACTIVE);
        supplierRepository.save(supplier);
    }

    private synchronized String generateSupplierCode() {
        String code;
        do {
            long seq = codeSequence.incrementAndGet();
            code = String.format("SUP-%05d", seq % 100000);
        } while (supplierRepository.existsBySupplierCode(code));
        return code;
    }
}
