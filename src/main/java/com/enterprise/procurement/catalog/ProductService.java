package com.enterprise.procurement.catalog;

import com.enterprise.procurement.catalog.dto.*;
import com.enterprise.procurement.requisition.dto.PurchaseRequisitionResponse;
import org.springframework.data.domain.Page;

import java.math.BigDecimal;

public interface ProductService {

    ProductResponse createProduct(ProductRequest request);

    ProductResponse updateProduct(Long id, ProductRequest request);

    ProductResponse getProductById(Long id);

    ProductResponse getProductByCode(String productCode);

    Page<ProductResponse> searchProducts(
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
    );

    SupplierProductResponse addSupplierOffering(Long productId, SupplierProductRequest request);

    SupplierProductResponse updateSupplierOffering(Long productId, Long supplierId, SupplierProductRequest request);

    void deleteSupplierOffering(Long productId, Long supplierId);

    ProductSupplierComparisonResponse compareSuppliersForProduct(Long productId, int quantity);

    PurchaseRequisitionResponse createRequisitionFromProduct(RequisitionFromProductRequest request);

    ProductCatalogMetricsResponse getCatalogMetrics();
}
