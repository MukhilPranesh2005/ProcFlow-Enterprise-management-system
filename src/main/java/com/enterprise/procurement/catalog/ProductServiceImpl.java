package com.enterprise.procurement.catalog;

import com.enterprise.procurement.catalog.dto.*;
import com.enterprise.procurement.category.Category;
import com.enterprise.procurement.category.CategoryRepository;
import com.enterprise.procurement.common.exception.BusinessRuleException;
import com.enterprise.procurement.common.exception.DuplicateResourceException;
import com.enterprise.procurement.common.exception.ResourceNotFoundException;
import com.enterprise.procurement.compliance.ComplianceStatus;
import com.enterprise.procurement.compliance.SupplierComplianceRecord;
import com.enterprise.procurement.compliance.SupplierComplianceRepository;
import com.enterprise.procurement.performance.SupplierPerformanceService;
import com.enterprise.procurement.performance.SupplierPerformanceSummary;
import com.enterprise.procurement.requisition.RequisitionService;
import com.enterprise.procurement.requisition.dto.PurchaseRequisitionRequest;
import com.enterprise.procurement.requisition.dto.PurchaseRequisitionResponse;
import com.enterprise.procurement.requisition.dto.RequisitionItemRequest;
import com.enterprise.procurement.supplier.Supplier;
import com.enterprise.procurement.supplier.SupplierRepository;
import com.enterprise.procurement.supplier.SupplierStatus;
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
import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final SupplierProductRepository supplierProductRepository;
    private final CategoryRepository categoryRepository;
    private final SupplierRepository supplierRepository;
    private final SupplierComplianceRepository complianceRepository;
    private final SupplierPerformanceService performanceService;
    private final RequisitionService requisitionService;

    private final SecureRandom secureRandom = new SecureRandom();

    @Override
    public ProductResponse createProduct(ProductRequest request) {
        log.info("Creating product: {}", request.getName());

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category", "id", request.getCategoryId()));

        String code = request.getProductCode();
        if (code == null || code.isBlank()) {
            code = generateUniqueProductCode();
        } else {
            code = code.trim().toUpperCase();
            if (productRepository.existsByProductCode(code)) {
                throw new DuplicateResourceException("Product", "productCode", code);
            }
        }

        Product product = Product.builder()
                .productCode(code)
                .name(request.getName().trim())
                .description(request.getDescription())
                .category(category)
                .specifications(request.getSpecifications())
                .unitOfMeasure(request.getUnitOfMeasure() != null ? request.getUnitOfMeasure() : "UNITS")
                .active(true)
                .supplierOfferings(new ArrayList<>())
                .build();

        Product saved = productRepository.save(product);
        log.info("Product created with code: {} and ID: {}", saved.getProductCode(), saved.getId());
        return ProductResponse.fromEntity(saved);
    }

    @Override
    public ProductResponse updateProduct(Long id, ProductRequest request) {
        log.info("Updating product ID: {}", id);
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category", "id", request.getCategoryId()));

        if (request.getProductCode() != null && !request.getProductCode().isBlank()) {
            String newCode = request.getProductCode().trim().toUpperCase();
            if (!newCode.equalsIgnoreCase(product.getProductCode()) && productRepository.existsByProductCode(newCode)) {
                throw new DuplicateResourceException("Product", "productCode", newCode);
            }
            product.setProductCode(newCode);
        }

        product.setName(request.getName().trim());
        product.setDescription(request.getDescription());
        product.setCategory(category);
        product.setSpecifications(request.getSpecifications());
        if (request.getUnitOfMeasure() != null) {
            product.setUnitOfMeasure(request.getUnitOfMeasure());
        }

        Product updated = productRepository.save(product);
        return ProductResponse.fromEntity(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse getProductById(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));
        return ProductResponse.fromEntity(product);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse getProductByCode(String productCode) {
        Product product = productRepository.findByProductCode(productCode.trim().toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException("Product", "productCode", productCode));
        return ProductResponse.fromEntity(product);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductResponse> searchProducts(
            String searchTerm,
            Long categoryId,
            Long supplierId,
            AvailabilityStatus availabilityStatus,
            Integer maxLeadDays,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Boolean active,
            int page,
            int size
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("name").ascending());
        Boolean activeFilter = active != null ? active : Boolean.TRUE;
        return productRepository.searchProducts(
                searchTerm, categoryId, supplierId, availabilityStatus, maxLeadDays, minPrice, maxPrice, activeFilter, pageable
        ).map(ProductResponse::fromEntity);
    }

    @Override
    public SupplierProductResponse addSupplierOffering(Long productId, SupplierProductRequest request) {
        log.info("Adding supplier offering for product ID: {} from supplier ID: {}", productId, request.getSupplierId());
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", productId));

        Supplier supplier = supplierRepository.findById(request.getSupplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", "id", request.getSupplierId()));

        if (supplierProductRepository.findByProductIdAndSupplierId(productId, request.getSupplierId()).isPresent()) {
            throw new DuplicateResourceException("SupplierProduct", "supplierId", request.getSupplierId().toString());
        }

        SupplierProduct offering = SupplierProduct.builder()
                .product(product)
                .supplier(supplier)
                .unitPrice(request.getUnitPrice())
                .currency(request.getCurrency() != null ? request.getCurrency() : "INR")
                .minOrderQuantity(request.getMinOrderQuantity() != null ? request.getMinOrderQuantity() : 1)
                .availabilityStatus(request.getAvailabilityStatus() != null ? request.getAvailabilityStatus() : AvailabilityStatus.IN_STOCK)
                .availableStockQuantity(request.getAvailableStockQuantity())
                .estimatedLeadDays(request.getEstimatedLeadDays() != null ? request.getEstimatedLeadDays() : 5)
                .discountPercentage(request.getDiscountPercentage() != null ? request.getDiscountPercentage() : BigDecimal.ZERO)
                .estimatedShippingCost(request.getEstimatedShippingCost() != null ? request.getEstimatedShippingCost() : BigDecimal.ZERO)
                .taxRate(request.getTaxRate() != null ? request.getTaxRate() : new BigDecimal("18.00"))
                .active(true)
                .build();

        SupplierProduct saved = supplierProductRepository.save(offering);
        return SupplierProductResponse.fromEntity(saved);
    }

    @Override
    public SupplierProductResponse updateSupplierOffering(Long productId, Long supplierId, SupplierProductRequest request) {
        log.info("Updating supplier offering for product ID: {} and supplier ID: {}", productId, supplierId);
        SupplierProduct offering = supplierProductRepository.findByProductIdAndSupplierId(productId, supplierId)
                .orElseThrow(() -> new ResourceNotFoundException("SupplierProduct", "productId/supplierId", productId + "/" + supplierId));

        offering.setUnitPrice(request.getUnitPrice());
        if (request.getCurrency() != null) offering.setCurrency(request.getCurrency());
        if (request.getMinOrderQuantity() != null) offering.setMinOrderQuantity(request.getMinOrderQuantity());
        if (request.getAvailabilityStatus() != null) offering.setAvailabilityStatus(request.getAvailabilityStatus());
        offering.setAvailableStockQuantity(request.getAvailableStockQuantity());
        if (request.getEstimatedLeadDays() != null) offering.setEstimatedLeadDays(request.getEstimatedLeadDays());
        if (request.getDiscountPercentage() != null) offering.setDiscountPercentage(request.getDiscountPercentage());
        if (request.getEstimatedShippingCost() != null) offering.setEstimatedShippingCost(request.getEstimatedShippingCost());
        if (request.getTaxRate() != null) offering.setTaxRate(request.getTaxRate());

        SupplierProduct updated = supplierProductRepository.save(offering);
        return SupplierProductResponse.fromEntity(updated);
    }

    @Override
    public void deleteSupplierOffering(Long productId, Long supplierId) {
        log.info("Deactivating supplier offering for product ID: {} and supplier ID: {}", productId, supplierId);
        SupplierProduct offering = supplierProductRepository.findByProductIdAndSupplierId(productId, supplierId)
                .orElseThrow(() -> new ResourceNotFoundException("SupplierProduct", "productId/supplierId", productId + "/" + supplierId));
        offering.setActive(false);
        supplierProductRepository.save(offering);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductSupplierComparisonResponse compareSuppliersForProduct(Long productId, int quantity) {
        if (quantity < 1) {
            throw new BusinessRuleException("Comparison quantity must be at least 1");
        }

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", productId));

        List<SupplierProduct> offerings = supplierProductRepository.findByProductIdAndActiveTrueOrderByUnitPriceAsc(productId);

        if (offerings.isEmpty()) {
            return ProductSupplierComparisonResponse.builder()
                    .productId(product.getId())
                    .productCode(product.getProductCode())
                    .productName(product.getName())
                    .categoryName(product.getCategory().getName())
                    .specifications(product.getSpecifications())
                    .requestedQuantity(quantity)
                    .currency("INR")
                    .suppliers(Collections.emptyList())
                    .recommendationSummary("No active supplier offerings found for this product.")
                    .build();
        }

        // Check currency consistency
        String baseCurrency = offerings.get(0).getCurrency();
        boolean multipleCurrencies = offerings.stream()
                .anyMatch(sp -> !sp.getCurrency().equalsIgnoreCase(baseCurrency));

        if (multipleCurrencies) {
            log.warn("Multiple currencies detected in offerings for product {}. Conversion mechanism required.", product.getId());
        }

        // Calculate costs and gather evaluation info for each supplier
        List<SupplierComparisonItemResponse> comparisonItems = new ArrayList<>();
        BigDecimal lowestEligibleTotalCost = null;

        for (SupplierProduct sp : offerings) {
            Supplier supplier = sp.getSupplier();
            boolean isEligible = (supplier != null && supplier.getStatus() == SupplierStatus.ACTIVE && !supplier.isDeleted());
            String ineligibilityReason = null;
            if (!isEligible) {
                ineligibilityReason = supplier == null ? "Supplier data missing"
                        : "Supplier is in " + supplier.getStatus() + " status (must be ACTIVE)";
            }

            // Financial Calculations
            BigDecimal qty = BigDecimal.valueOf(quantity);
            BigDecimal subtotal = sp.getUnitPrice().multiply(qty);
            BigDecimal discountAmt = subtotal.multiply(sp.getDiscountPercentage().divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP));
            BigDecimal taxableAmount = subtotal.subtract(discountAmt);
            BigDecimal taxAmt = taxableAmount.multiply(sp.getTaxRate().divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP));
            BigDecimal shipping = sp.getEstimatedShippingCost() != null ? sp.getEstimatedShippingCost() : BigDecimal.ZERO;
            BigDecimal estimatedTotal = taxableAmount.add(taxAmt).add(shipping).setScale(2, RoundingMode.HALF_UP);

            boolean moqOk = quantity >= sp.getMinOrderQuantity();

            if (isEligible && moqOk && (lowestEligibleTotalCost == null || estimatedTotal.compareTo(lowestEligibleTotalCost) < 0)) {
                lowestEligibleTotalCost = estimatedTotal;
            }

            // Supplier Performance
            SupplierPerformanceSummary perfSummary = null;
            try {
                perfSummary = performanceService.getSupplierPerformanceSummary(supplier.getId());
            } catch (Exception e) {
                log.debug("No performance summary for supplier: {}", supplier.getId());
            }

            BigDecimal perfScore = (perfSummary != null && perfSummary.getAverageOverallRating() != null)
                    ? perfSummary.getAverageOverallRating() : null;
            String perfGrade = (perfSummary != null && perfSummary.getPerformanceGrade() != null)
                    ? perfSummary.getPerformanceGrade() : "UNRATED";

            // Compliance status check
            String complianceStatus = "COMPLIANT";
            List<SupplierComplianceRecord> compRecords = complianceRepository.findBySupplierIdOrderByValidUntilAsc(supplier.getId());
            LocalDate today = LocalDate.now();
            if (compRecords.isEmpty()) {
                complianceStatus = "NO_RECORDS";
            } else {
                for (SupplierComplianceRecord cr : compRecords) {
                    if (cr.getStatus() == ComplianceStatus.REVOKED || cr.getStatus() == ComplianceStatus.EXPIRED ||
                            (cr.getValidUntil() != null && cr.getValidUntil().isBefore(today))) {
                        complianceStatus = "EXPIRED";
                        if (isEligible) {
                            isEligible = false;
                            ineligibilityReason = "Supplier has expired or revoked compliance certificate (" + cr.getCertificateNumber() + ")";
                        }
                        break;
                    }
                }
            }

            SupplierComparisonItemResponse item = SupplierComparisonItemResponse.builder()
                    .supplierProductId(sp.getId())
                    .supplierId(supplier.getId())
                    .supplierCode(supplier.getSupplierCode())
                    .supplierLegalName(supplier.getLegalName())
                    .supplierStatus(supplier.getStatus())
                    .supplierRiskTier(supplier.getRiskTier())
                    .supplierEligible(isEligible)
                    .ineligibilityReason(ineligibilityReason)
                    .unitPrice(sp.getUnitPrice())
                    .requestedQuantity(quantity)
                    .subtotal(subtotal)
                    .discountPercentage(sp.getDiscountPercentage())
                    .discountAmount(discountAmt)
                    .taxRate(sp.getTaxRate())
                    .taxAmount(taxAmt)
                    .estimatedShippingCost(shipping)
                    .estimatedTotalCost(estimatedTotal)
                    .currency(sp.getCurrency())
                    .minOrderQuantity(sp.getMinOrderQuantity())
                    .moqSatisfied(moqOk)
                    .availabilityStatus(sp.getAvailabilityStatus())
                    .availableStockQuantity(sp.getAvailableStockQuantity())
                    .estimatedLeadDays(sp.getEstimatedLeadDays())
                    .performanceScore(perfScore)
                    .performanceGrade(perfGrade)
                    .complianceStatus(complianceStatus)
                    .build();

            comparisonItems.add(item);
        }

        // Calculate Transparent Recommendation Score
        SupplierComparisonItemResponse bestSupplier = null;
        double highestScore = -1.0;

        for (SupplierComparisonItemResponse item : comparisonItems) {
            if (!item.isSupplierEligible() || !item.isMoqSatisfied()) {
                item.setRecommendationScore(0.0);
                item.setRecommended(false);
                if (!item.isMoqSatisfied()) {
                    item.setRecommendationReason("Ineligible for recommendation: Requested quantity (" + quantity +
                            ") is below minimum order quantity (" + item.getMinOrderQuantity() + ").");
                } else {
                    item.setRecommendationReason("Ineligible for recommendation: " + item.getIneligibilityReason());
                }
                continue;
            }

            // 1. Price Score (40 pts)
            double priceScore = 0.0;
            if (lowestEligibleTotalCost != null && item.getEstimatedTotalCost().compareTo(BigDecimal.ZERO) > 0) {
                double ratio = lowestEligibleTotalCost.doubleValue() / item.getEstimatedTotalCost().doubleValue();
                priceScore = ratio * 40.0;
            }

            // 2. Performance Score (25 pts)
            double perfScore = 15.0; // Default neutral if unrated
            if (item.getPerformanceScore() != null) {
                perfScore = (item.getPerformanceScore().doubleValue() / 100.0) * 25.0;
            }

            // 3. Availability Score (20 pts)
            double availScore = switch (item.getAvailabilityStatus()) {
                case IN_STOCK -> 20.0;
                case LOW_STOCK -> 12.0;
                case UNKNOWN -> 10.0;
                case OUT_OF_STOCK -> 0.0;
            };

            // 4. Delivery Lead Time Score (15 pts)
            double leadScore = 10.0;
            if (item.getEstimatedLeadDays() != null) {
                int days = item.getEstimatedLeadDays();
                if (days <= 3) leadScore = 15.0;
                else if (days <= 7) leadScore = 12.0;
                else if (days <= 14) leadScore = 8.0;
                else leadScore = 4.0;
            }

            double totalScore = Math.round((priceScore + perfScore + availScore + leadScore) * 100.0) / 100.0;
            item.setRecommendationScore(totalScore);

            String reason = String.format(
                    "Score: %.1f/100 [Price: %.1f/40, Performance: %.1f/25 (%s), Stock: %.1f/20 (%s), Delivery: %.1f/15 (%d days)]. Total Cost: %s %s.",
                    totalScore, priceScore, perfScore, item.getPerformanceGrade(),
                    availScore, item.getAvailabilityStatus(),
                    leadScore, item.getEstimatedLeadDays() != null ? item.getEstimatedLeadDays() : 0,
                    item.getCurrency(), item.getEstimatedTotalCost()
            );
            item.setRecommendationReason(reason);

            if (totalScore > highestScore) {
                highestScore = totalScore;
                bestSupplier = item;
            }
        }

        String summary;
        if (bestSupplier != null && highestScore > 0.0) {
            bestSupplier.setRecommended(true);
            summary = String.format("Recommended: %s (%s) based on highest balanced score of %.1f/100. %s",
                    bestSupplier.getSupplierLegalName(), bestSupplier.getSupplierCode(), highestScore, bestSupplier.getRecommendationReason());
        } else {
            summary = "No eligible supplier meets all operational, compliance, and minimum order requirements for a definitive recommendation.";
        }

        return ProductSupplierComparisonResponse.builder()
                .productId(product.getId())
                .productCode(product.getProductCode())
                .productName(product.getName())
                .categoryName(product.getCategory().getName())
                .specifications(product.getSpecifications())
                .requestedQuantity(quantity)
                .currency(baseCurrency)
                .suppliers(comparisonItems)
                .recommendedSupplierId(bestSupplier != null ? bestSupplier.getSupplierId() : null)
                .recommendedSupplierName(bestSupplier != null ? bestSupplier.getSupplierLegalName() : null)
                .recommendationSummary(summary)
                .build();
    }

    @Override
    public PurchaseRequisitionResponse createRequisitionFromProduct(RequisitionFromProductRequest request) {
        log.info("Creating purchase requisition from catalog product ID: {}, supplier ID: {}, quantity: {}",
                request.getProductId(), request.getSupplierId(), request.getQuantity());

        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", request.getProductId()));

        SupplierProduct offering = supplierProductRepository.findByProductIdAndSupplierId(request.getProductId(), request.getSupplierId())
                .orElseThrow(() -> new BusinessRuleException("Selected supplier does not offer this product in the catalog."));

        if (!offering.isActive()) {
            throw new BusinessRuleException("This supplier offering is currently inactive.");
        }

        Supplier supplier = offering.getSupplier();
        if (supplier.getStatus() != SupplierStatus.ACTIVE || supplier.isDeleted()) {
            throw new BusinessRuleException("Cannot create requisition: Selected supplier is not ACTIVE.");
        }

        if (request.getQuantity() < offering.getMinOrderQuantity()) {
            throw new BusinessRuleException(String.format(
                    "Requested quantity (%d) is below the supplier's minimum order quantity (%d)",
                    request.getQuantity(), offering.getMinOrderQuantity()
            ));
        }

        String title = request.getTitle();
        if (title == null || title.isBlank()) {
            title = String.format("Procurement: %s (%s)", product.getName(), product.getProductCode());
        }

        String description = request.getDescription();
        if (description == null || description.isBlank()) {
            description = String.format("Catalog order for %s from supplier %s (%s). Estimated unit price: %s %s.",
                    product.getName(), supplier.getLegalName(), supplier.getSupplierCode(), offering.getCurrency(), offering.getUnitPrice());
        }

        // Delegate to existing RequisitionService to preserve all workflow and approval engine integration
        PurchaseRequisitionRequest prRequest = PurchaseRequisitionRequest.builder()
                .title(title)
                .description(description)
                .departmentId(request.getDepartmentId())
                .categoryId(product.getCategory().getId())
                .supplierId(supplier.getId())
                .requesterName(request.getRequesterName())
                .requesterEmail(request.getRequesterEmail())
                .priority(request.getPriority())
                .items(List.of(
                        RequisitionItemRequest.builder()
                                .itemDescription(String.format("%s [%s]", product.getName(), product.getProductCode()))
                                .quantity(request.getQuantity())
                                .unitPrice(offering.getUnitPrice())
                                .unitOfMeasure(product.getUnitOfMeasure())
                                .specifications(product.getSpecifications())
                                .requiredByDate(request.getRequiredByDate() != null
                                        ? request.getRequiredByDate()
                                        : LocalDate.now().plusDays(offering.getEstimatedLeadDays() != null ? offering.getEstimatedLeadDays() + 7 : 14))
                                .build()
                ))
                .build();

        return requisitionService.createRequisition(prRequest);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductCatalogMetricsResponse getCatalogMetrics() {
        long totalProducts = productRepository.count();
        long totalOfferings = supplierProductRepository.count();
        long inStockCount = supplierProductRepository.countByAvailabilityStatus(AvailabilityStatus.IN_STOCK);
        long outOfStockCount = supplierProductRepository.countByAvailabilityStatus(AvailabilityStatus.OUT_OF_STOCK);
        long withoutEligibleSuppliers = supplierProductRepository.findProductIdsWithoutEligibleSuppliers().size();

        Map<String, Long> byCategory = productRepository.findAll().stream()
                .collect(Collectors.groupingBy(p -> p.getCategory().getName(), Collectors.counting()));

        return ProductCatalogMetricsResponse.builder()
                .totalCatalogProducts(totalProducts)
                .totalSupplierOfferings(totalOfferings)
                .productsWithVerifiedAvailability(inStockCount)
                .productsWithoutEligibleSuppliers(withoutEligibleSuppliers)
                .outOfStockOfferings(outOfStockCount)
                .productsByCategory(byCategory)
                .build();
    }

    private String generateUniqueProductCode() {
        String code;
        do {
            int num = 1000 + secureRandom.nextInt(9000);
            code = "PRD-" + num;
        } while (productRepository.existsByProductCode(code));
        return code;
    }
}
