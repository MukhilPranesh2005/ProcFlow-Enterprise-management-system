package com.enterprise.procurement.order;

import com.enterprise.procurement.order.dto.*;
import org.springframework.data.domain.Page;

import java.time.LocalDate;
import java.util.List;

public interface PurchaseOrderService {

    PurchaseOrderResponse generatePoFromRequisition(GeneratePoFromRequisitionRequest request, String createdBy);

    PurchaseOrderResponse createPurchaseOrder(PurchaseOrderRequest request, String createdBy);

    PurchaseOrderResponse getPurchaseOrderById(Long id);

    PurchaseOrderResponse getPurchaseOrderByNumber(String orderNumber);

    Page<PurchaseOrderResponse> searchPurchaseOrders(
            OrderStatus status,
            Long supplierId,
            Long departmentId,
            String searchTerm,
            int page,
            int size
    );

    PurchaseOrderResponse issuePurchaseOrder(Long id, String issuedBy);

    PurchaseOrderResponse confirmPurchaseOrder(Long id, String confirmedBy, LocalDate confirmedDeliveryDate);

    GoodsReceiptResponse recordGoodsReceipt(Long id, GoodsReceiptRequest request);

    List<GoodsReceiptResponse> getGoodsReceiptsForOrder(Long id);

    PurchaseOrderResponse cancelPurchaseOrder(Long id, String cancelledBy, String reason);

    PurchaseOrderResponse closePurchaseOrder(Long id, String closedBy, String remarks);

    OrderFulfillmentSummaryResponse getFulfillmentSummary(Long id);

    ProcurementMetricsResponse getProcurementMetrics();
}
