package com.enterprise.procurement.order;

import com.enterprise.procurement.common.response.ApiResponse;
import com.enterprise.procurement.order.dto.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/purchase-orders")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Module 3: Purchase Order Management System", description = "Endpoints for generating purchase orders, lifecycle transitions, goods receipts, and fulfillment monitoring")
public class PurchaseOrderController {

    private final PurchaseOrderService orderService;

    @PostMapping("/generate-from-requisition")
    @Operation(summary = "Generate a new Purchase Order from an approved Purchase Requisition")
    public ResponseEntity<ApiResponse<PurchaseOrderResponse>> generatePoFromRequisition(
            @Valid @RequestBody GeneratePoFromRequisitionRequest request,
            @RequestParam(required = false) String createdBy
    ) {
        PurchaseOrderResponse response = orderService.generatePoFromRequisition(request, createdBy);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Purchase Order successfully generated from Requisition"));
    }

    @PostMapping
    @Operation(summary = "Create a manual Purchase Order directly")
    public ResponseEntity<ApiResponse<PurchaseOrderResponse>> createPurchaseOrder(
            @Valid @RequestBody PurchaseOrderRequest request,
            @RequestParam(required = false) String createdBy
    ) {
        PurchaseOrderResponse response = orderService.createPurchaseOrder(request, createdBy);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Purchase Order created successfully in DRAFT status"));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Retrieve Purchase Order by primary ID")
    public ResponseEntity<ApiResponse<PurchaseOrderResponse>> getPurchaseOrderById(@PathVariable Long id) {
        PurchaseOrderResponse response = orderService.getPurchaseOrderById(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/number/{orderNumber}")
    @Operation(summary = "Retrieve Purchase Order by unique order number (e.g., PO-2026-12345)")
    public ResponseEntity<ApiResponse<PurchaseOrderResponse>> getPurchaseOrderByNumber(@PathVariable String orderNumber) {
        PurchaseOrderResponse response = orderService.getPurchaseOrderByNumber(orderNumber);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping
    @Operation(summary = "Search and filter Purchase Orders with pagination")
    public ResponseEntity<ApiResponse<Page<PurchaseOrderResponse>>> searchPurchaseOrders(
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) Long supplierId,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) String searchTerm,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Page<PurchaseOrderResponse> orders = orderService.searchPurchaseOrders(status, supplierId, departmentId, searchTerm, page, size);
        return ResponseEntity.ok(ApiResponse.success(orders));
    }

    @PatchMapping("/{id}/issue")
    @Operation(summary = "Issue a DRAFT Purchase Order to the vendor")
    public ResponseEntity<ApiResponse<PurchaseOrderResponse>> issuePurchaseOrder(
            @PathVariable Long id,
            @RequestParam(required = false) String issuedBy
    ) {
        PurchaseOrderResponse response = orderService.issuePurchaseOrder(id, issuedBy);
        return ResponseEntity.ok(ApiResponse.success(response, "Purchase Order issued to vendor successfully"));
    }

    @PatchMapping("/{id}/confirm")
    @Operation(summary = "Vendor acknowledges and confirms Purchase Order fulfillment commitment")
    public ResponseEntity<ApiResponse<PurchaseOrderResponse>> confirmPurchaseOrder(
            @PathVariable Long id,
            @RequestParam(required = false) String confirmedBy,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate confirmedDeliveryDate
    ) {
        PurchaseOrderResponse response = orderService.confirmPurchaseOrder(id, confirmedBy, confirmedDeliveryDate);
        return ResponseEntity.ok(ApiResponse.success(response, "Purchase Order confirmed by vendor"));
    }

    @PostMapping("/{id}/goods-receipts")
    @Operation(summary = "Record Goods Receipt Note (GRN) to update delivered quantities and fulfillment status")
    public ResponseEntity<ApiResponse<GoodsReceiptResponse>> recordGoodsReceipt(
            @PathVariable Long id,
            @Valid @RequestBody GoodsReceiptRequest request
    ) {
        GoodsReceiptResponse response = orderService.recordGoodsReceipt(id, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Goods Receipt Note recorded successfully"));
    }

    @GetMapping("/{id}/goods-receipts")
    @Operation(summary = "Retrieve all Goods Receipt Notes (GRN) for a Purchase Order")
    public ResponseEntity<ApiResponse<List<GoodsReceiptResponse>>> getGoodsReceiptsForOrder(@PathVariable Long id) {
        List<GoodsReceiptResponse> receipts = orderService.getGoodsReceiptsForOrder(id);
        return ResponseEntity.ok(ApiResponse.success(receipts));
    }

    @PatchMapping("/{id}/cancel")
    @Operation(summary = "Cancel a Purchase Order before fulfillment concludes")
    public ResponseEntity<ApiResponse<PurchaseOrderResponse>> cancelPurchaseOrder(
            @PathVariable Long id,
            @RequestParam(required = false) String cancelledBy,
            @RequestParam(required = false) String reason
    ) {
        PurchaseOrderResponse response = orderService.cancelPurchaseOrder(id, cancelledBy, reason);
        return ResponseEntity.ok(ApiResponse.success(response, "Purchase Order cancelled successfully"));
    }

    @PatchMapping("/{id}/close")
    @Operation(summary = "Close a fully DELIVERED Purchase Order")
    public ResponseEntity<ApiResponse<PurchaseOrderResponse>> closePurchaseOrder(
            @PathVariable Long id,
            @RequestParam(required = false) String closedBy,
            @RequestParam(required = false) String remarks
    ) {
        PurchaseOrderResponse response = orderService.closePurchaseOrder(id, closedBy, remarks);
        return ResponseEntity.ok(ApiResponse.success(response, "Purchase Order closed successfully"));
    }

    @GetMapping("/{id}/fulfillment-summary")
    @Operation(summary = "Real-time fulfillment visibility: progress %, remaining quantities, and overdue alerts")
    public ResponseEntity<ApiResponse<OrderFulfillmentSummaryResponse>> getFulfillmentSummary(@PathVariable Long id) {
        OrderFulfillmentSummaryResponse summary = orderService.getFulfillmentSummary(id);
        return ResponseEntity.ok(ApiResponse.success(summary));
    }

    @GetMapping("/metrics")
    @Operation(summary = "Enterprise procurement metrics: active orders, total spend committed, fulfillment rate")
    public ResponseEntity<ApiResponse<ProcurementMetricsResponse>> getProcurementMetrics() {
        ProcurementMetricsResponse metrics = orderService.getProcurementMetrics();
        return ResponseEntity.ok(ApiResponse.success(metrics));
    }
}
