package com.enterprise.procurement.catalog;

import com.enterprise.procurement.catalog.dto.*;
import com.enterprise.procurement.common.response.ApiResponse;
import com.enterprise.procurement.requisition.dto.PurchaseRequisitionResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Product Catalog & Supplier Comparison", description = "Centralized product visibility, multi-supplier comparison, and requisition generation")
public class ProductController {

    private final ProductService productService;

    @PostMapping
    @Operation(summary = "Register a new catalog product")
    public ResponseEntity<ApiResponse<ProductResponse>> createProduct(@Valid @RequestBody ProductRequest request) {
        ProductResponse response = productService.createProduct(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Product registered successfully in central catalog"));
    }

    @GetMapping
    @Operation(summary = "Search and filter catalog products with pagination")
    public ResponseEntity<ApiResponse<Page<ProductResponse>>> searchProducts(
            @RequestParam(required = false) String searchTerm,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long supplierId,
            @RequestParam(required = false) AvailabilityStatus availabilityStatus,
            @RequestParam(required = false) Integer maxLeadDays,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Page<ProductResponse> result = productService.searchProducts(
                searchTerm, categoryId, supplierId, availabilityStatus, maxLeadDays, minPrice, maxPrice, active, page, size
        );
        return ResponseEntity.ok(ApiResponse.success(result, "Catalog products retrieved successfully"));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Retrieve product details and offerings by ID")
    public ResponseEntity<ApiResponse<ProductResponse>> getProductById(@PathVariable Long id) {
        ProductResponse response = productService.getProductById(id);
        return ResponseEntity.ok(ApiResponse.success(response, "Product retrieved successfully"));
    }

    @GetMapping("/code/{productCode}")
    @Operation(summary = "Retrieve product details by unique product code")
    public ResponseEntity<ApiResponse<ProductResponse>> getProductByCode(@PathVariable String productCode) {
        ProductResponse response = productService.getProductByCode(productCode);
        return ResponseEntity.ok(ApiResponse.success(response, "Product retrieved successfully"));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update product master details")
    public ResponseEntity<ApiResponse<ProductResponse>> updateProduct(
            @PathVariable Long id,
            @Valid @RequestBody ProductRequest request
    ) {
        ProductResponse response = productService.updateProduct(id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Product updated successfully"));
    }

    @PostMapping("/{id}/offerings")
    @Operation(summary = "Add a supplier offering with price, stock, and delivery terms")
    public ResponseEntity<ApiResponse<SupplierProductResponse>> addSupplierOffering(
            @PathVariable Long id,
            @Valid @RequestBody SupplierProductRequest request
    ) {
        SupplierProductResponse response = productService.addSupplierOffering(id, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Supplier offering added successfully"));
    }

    @PutMapping("/{id}/offerings/{supplierId}")
    @Operation(summary = "Update an existing supplier offering")
    public ResponseEntity<ApiResponse<SupplierProductResponse>> updateSupplierOffering(
            @PathVariable Long id,
            @PathVariable Long supplierId,
            @Valid @RequestBody SupplierProductRequest request
    ) {
        SupplierProductResponse response = productService.updateSupplierOffering(id, supplierId, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Supplier offering updated successfully"));
    }

    @DeleteMapping("/{id}/offerings/{supplierId}")
    @Operation(summary = "Deactivate a supplier offering")
    public ResponseEntity<ApiResponse<Void>> deleteSupplierOffering(
            @PathVariable Long id,
            @PathVariable Long supplierId
    ) {
        productService.deleteSupplierOffering(id, supplierId);
        return ResponseEntity.ok(ApiResponse.success(null, "Supplier offering deactivated successfully"));
    }

    @GetMapping("/{id}/compare-suppliers")
    @Operation(summary = "Compare eligible suppliers offering a product at a specified quantity with transparent recommendation")
    public ResponseEntity<ApiResponse<ProductSupplierComparisonResponse>> compareSuppliers(
            @PathVariable Long id,
            @RequestParam(defaultValue = "1") int quantity
    ) {
        ProductSupplierComparisonResponse response = productService.compareSuppliersForProduct(id, quantity);
        return ResponseEntity.ok(ApiResponse.success(response, "Supplier comparison analysis completed"));
    }

    @PostMapping("/create-requisition")
    @Operation(summary = "Create a purchase requisition directly from a selected catalog product and supplier")
    public ResponseEntity<ApiResponse<PurchaseRequisitionResponse>> createRequisitionFromProduct(
            @Valid @RequestBody RequisitionFromProductRequest request
    ) {
        PurchaseRequisitionResponse response = productService.createRequisitionFromProduct(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Purchase requisition created from catalog product"));
    }

    @GetMapping("/metrics")
    @Operation(summary = "Retrieve central product catalog visibility and inventory metrics")
    public ResponseEntity<ApiResponse<ProductCatalogMetricsResponse>> getCatalogMetrics() {
        ProductCatalogMetricsResponse response = productService.getCatalogMetrics();
        return ResponseEntity.ok(ApiResponse.success(response, "Catalog metrics retrieved successfully"));
    }
}
