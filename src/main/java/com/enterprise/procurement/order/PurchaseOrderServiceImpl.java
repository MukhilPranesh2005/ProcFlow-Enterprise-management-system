package com.enterprise.procurement.order;

import com.enterprise.procurement.common.exception.BusinessRuleException;
import com.enterprise.procurement.common.exception.InvalidStatusTransitionException;
import com.enterprise.procurement.common.exception.ResourceNotFoundException;
import com.enterprise.procurement.department.Department;
import com.enterprise.procurement.department.DepartmentRepository;
import com.enterprise.procurement.order.dto.*;
import com.enterprise.procurement.requisition.*;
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
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Year;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class PurchaseOrderServiceImpl implements PurchaseOrderService {

    private final PurchaseOrderRepository orderRepository;
    private final GoodsReceiptRepository receiptRepository;
    private final PurchaseRequisitionRepository requisitionRepository;
    private final RequisitionService requisitionService;
    private final SupplierRepository supplierRepository;
    private final DepartmentRepository departmentRepository;

    private final SecureRandom secureRandom = new SecureRandom();

    @Override
    public PurchaseOrderResponse generatePoFromRequisition(GeneratePoFromRequisitionRequest request, String createdBy) {
        log.info("Generating Purchase Order from Requisition ID: {}", request.getRequisitionId());

        PurchaseRequisition requisition = requisitionRepository.findById(request.getRequisitionId())
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseRequisition", "id", request.getRequisitionId()));

        if (requisition.getStatus() != RequisitionStatus.APPROVED) {
            throw new InvalidStatusTransitionException(
                    String.format("Cannot generate Purchase Order for requisition %s in status '%s'. Only APPROVED requisitions can be converted to PO.",
                            requisition.getRequisitionNumber(), requisition.getStatus())
            );
        }

        if (requisition.getAssociatedPoNumber() != null && !requisition.getAssociatedPoNumber().isBlank()) {
            throw new BusinessRuleException(
                    String.format("Requisition %s has already been converted to Purchase Order %s",
                            requisition.getRequisitionNumber(), requisition.getAssociatedPoNumber())
            );
        }

        // Determine Supplier (from request override or requisition)
        Supplier supplier = null;
        if (request.getSupplierId() != null) {
            supplier = supplierRepository.findById(request.getSupplierId())
                    .orElseThrow(() -> new ResourceNotFoundException("Supplier", "id", request.getSupplierId()));
        } else if (requisition.getSupplier() != null) {
            supplier = requisition.getSupplier();
        } else {
            throw new BusinessRuleException("A valid supplier must be designated to generate a Purchase Order.");
        }

        if (supplier.getStatus() != SupplierStatus.ACTIVE) {
            throw new BusinessRuleException(
                    String.format("Cannot issue PO to supplier '%s' in status '%s'. Supplier must be ACTIVE.",
                            supplier.getLegalName(), supplier.getStatus())
            );
        }

        String poNumber = generateUniqueOrderNumber();
        LocalDate expectedDelivery = request.getExpectedDeliveryDate() != null
                ? request.getExpectedDeliveryDate()
                : LocalDate.now().plusWeeks(3); // Default 3 weeks fulfillment SLA

        PurchaseOrder po = PurchaseOrder.builder()
                .orderNumber(poNumber)
                .requisition(requisition)
                .supplier(supplier)
                .department(requisition.getDepartment())
                .title("PO: " + requisition.getTitle())
                .status(OrderStatus.DRAFT)
                .expectedDeliveryDate(expectedDelivery)
                .deliveryAddress(request.getDeliveryAddress() != null ? request.getDeliveryAddress() : "Enterprise Central Logistics Warehouse, Bay 4")
                .billingAddress(request.getBillingAddress() != null ? request.getBillingAddress() : "Enterprise Corporate Finance, Accounts Payable")
                .paymentTerms(request.getPaymentTerms() != null ? request.getPaymentTerms() : "Net 30 Days")
                .taxRate(request.getTaxRate() != null ? request.getTaxRate() : new BigDecimal("18.00"))
                .shippingCost(request.getShippingCost() != null ? request.getShippingCost() : BigDecimal.ZERO)
                .discountAmount(request.getDiscountAmount() != null ? request.getDiscountAmount() : BigDecimal.ZERO)
                .notes(request.getNotes())
                .items(new ArrayList<>())
                .goodsReceipts(new ArrayList<>())
                .auditLogs(new ArrayList<>())
                .build();

        // Copy items from requisition
        for (PurchaseRequisitionItem reqItem : requisition.getItems()) {
            PurchaseOrderItem poItem = PurchaseOrderItem.builder()
                    .purchaseOrder(po)
                    .requisitionItemId(reqItem.getId())
                    .itemDescription(reqItem.getItemDescription())
                    .orderedQuantity(reqItem.getQuantity())
                    .receivedQuantity(0)
                    .rejectedQuantity(0)
                    .unitPrice(reqItem.getUnitPrice())
                    .totalPrice(reqItem.getTotalPrice())
                    .unitOfMeasure(reqItem.getUnitOfMeasure())
                    .specifications(reqItem.getSpecifications())
                    .build();
            po.addItem(poItem);
        }

        // Audit Log
        OrderAuditLog audit = OrderAuditLog.builder()
                .purchaseOrder(po)
                .action("ORDER_GENERATED_FROM_REQUISITION")
                .performedBy(createdBy != null ? createdBy : "SYSTEM")
                .details(String.format("Generated PO %s from approved Requisition %s. Subtotal: %s, Total: %s",
                        po.getOrderNumber(), requisition.getRequisitionNumber(), po.getSubtotalAmount(), po.getTotalAmount()))
                .timestamp(LocalDateTime.now())
                .build();
        po.addAuditLog(audit);

        PurchaseOrder savedPo = orderRepository.save(po);

        // Handoff: update Requisition state to PO_GENERATED
        requisitionService.markAsConvertedToPo(requisition.getId(), savedPo.getOrderNumber());

        log.info("Successfully generated Purchase Order: {} for Requisition: {}", savedPo.getOrderNumber(), requisition.getRequisitionNumber());
        return PurchaseOrderResponse.fromEntity(savedPo);
    }

    @Override
    public PurchaseOrderResponse createPurchaseOrder(PurchaseOrderRequest request, String createdBy) {
        log.info("Creating manual Purchase Order for supplier ID: {}, department ID: {}",
                request.getSupplierId(), request.getDepartmentId());

        Supplier supplier = supplierRepository.findById(request.getSupplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", "id", request.getSupplierId()));

        if (supplier.getStatus() != SupplierStatus.ACTIVE) {
            throw new BusinessRuleException(
                    String.format("Cannot issue PO to supplier '%s' in status '%s'. Supplier must be ACTIVE.",
                            supplier.getLegalName(), supplier.getStatus())
            );
        }

        Department department = departmentRepository.findById(request.getDepartmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department", "id", request.getDepartmentId()));

        String poNumber = generateUniqueOrderNumber();

        PurchaseOrder po = PurchaseOrder.builder()
                .orderNumber(poNumber)
                .supplier(supplier)
                .department(department)
                .title(request.getTitle())
                .status(OrderStatus.DRAFT)
                .expectedDeliveryDate(request.getExpectedDeliveryDate() != null ? request.getExpectedDeliveryDate() : LocalDate.now().plusWeeks(3))
                .deliveryAddress(request.getDeliveryAddress() != null ? request.getDeliveryAddress() : "Central Warehouse")
                .billingAddress(request.getBillingAddress() != null ? request.getBillingAddress() : "Corporate Accounts Payable")
                .paymentTerms(request.getPaymentTerms() != null ? request.getPaymentTerms() : "Net 30 Days")
                .taxRate(request.getTaxRate() != null ? request.getTaxRate() : new BigDecimal("18.00"))
                .shippingCost(request.getShippingCost() != null ? request.getShippingCost() : BigDecimal.ZERO)
                .discountAmount(request.getDiscountAmount() != null ? request.getDiscountAmount() : BigDecimal.ZERO)
                .notes(request.getNotes())
                .items(new ArrayList<>())
                .goodsReceipts(new ArrayList<>())
                .auditLogs(new ArrayList<>())
                .build();

        for (PurchaseOrderItemDto itemDto : request.getItems()) {
            BigDecimal lineTotal = itemDto.getUnitPrice().multiply(BigDecimal.valueOf(itemDto.getOrderedQuantity()));
            PurchaseOrderItem item = PurchaseOrderItem.builder()
                    .purchaseOrder(po)
                    .itemDescription(itemDto.getItemDescription())
                    .orderedQuantity(itemDto.getOrderedQuantity())
                    .receivedQuantity(0)
                    .rejectedQuantity(0)
                    .unitPrice(itemDto.getUnitPrice())
                    .totalPrice(lineTotal)
                    .unitOfMeasure(itemDto.getUnitOfMeasure() != null ? itemDto.getUnitOfMeasure() : "UNITS")
                    .specifications(itemDto.getSpecifications())
                    .build();
            po.addItem(item);
        }

        OrderAuditLog audit = OrderAuditLog.builder()
                .purchaseOrder(po)
                .action("ORDER_CREATED_MANUALLY")
                .performedBy(createdBy != null ? createdBy : "PROCUREMENT_OFFICER")
                .details(String.format("Manual Purchase Order created with %d item(s). Total: %s",
                        po.getItems().size(), po.getTotalAmount()))
                .timestamp(LocalDateTime.now())
                .build();
        po.addAuditLog(audit);

        PurchaseOrder saved = orderRepository.save(po);
        return PurchaseOrderResponse.fromEntity(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PurchaseOrderResponse getPurchaseOrderById(Long id) {
        PurchaseOrder po = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseOrder", "id", id));
        return PurchaseOrderResponse.fromEntity(po);
    }

    @Override
    @Transactional(readOnly = true)
    public PurchaseOrderResponse getPurchaseOrderByNumber(String orderNumber) {
        PurchaseOrder po = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseOrder", "orderNumber", orderNumber));
        return PurchaseOrderResponse.fromEntity(po);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PurchaseOrderResponse> searchPurchaseOrders(
            OrderStatus status,
            Long supplierId,
            Long departmentId,
            String searchTerm,
            int page,
            int size
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return orderRepository.searchPurchaseOrders(status, supplierId, departmentId, searchTerm, pageable)
                .map(PurchaseOrderResponse::fromEntity);
    }

    @Override
    public PurchaseOrderResponse issuePurchaseOrder(Long id, String issuedBy) {
        log.info("Issuing Purchase Order ID: {} by: {}", id, issuedBy);
        PurchaseOrder po = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseOrder", "id", id));

        if (po.getStatus() != OrderStatus.DRAFT) {
            throw new InvalidStatusTransitionException(
                    String.format("Cannot issue Purchase Order %s from status '%s'. Must be in DRAFT.",
                            po.getOrderNumber(), po.getStatus())
            );
        }

        LocalDateTime now = LocalDateTime.now();
        po.setStatus(OrderStatus.ISSUED);
        po.setIssueDate(now);

        OrderAuditLog audit = OrderAuditLog.builder()
                .purchaseOrder(po)
                .action("ORDER_ISSUED_TO_VENDOR")
                .performedBy(issuedBy != null ? issuedBy : "PROCUREMENT_DESK")
                .details(String.format("Order issued to vendor %s (%s). Expected delivery: %s",
                        po.getSupplier().getLegalName(), po.getSupplier().getEmail(), po.getExpectedDeliveryDate()))
                .timestamp(now)
                .build();
        po.addAuditLog(audit);

        PurchaseOrder saved = orderRepository.save(po);
        return PurchaseOrderResponse.fromEntity(saved);
    }

    @Override
    public PurchaseOrderResponse confirmPurchaseOrder(Long id, String confirmedBy, LocalDate confirmedDeliveryDate) {
        log.info("Vendor confirming Purchase Order ID: {}", id);
        PurchaseOrder po = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseOrder", "id", id));

        if (po.getStatus() != OrderStatus.ISSUED) {
            throw new InvalidStatusTransitionException(
                    String.format("Cannot confirm Purchase Order %s in status '%s'. Must be in ISSUED status.",
                            po.getOrderNumber(), po.getStatus())
            );
        }

        LocalDateTime now = LocalDateTime.now();
        po.setStatus(OrderStatus.CONFIRMED);
        po.setConfirmationDate(now);
        if (confirmedDeliveryDate != null) {
            po.setExpectedDeliveryDate(confirmedDeliveryDate);
        }

        OrderAuditLog audit = OrderAuditLog.builder()
                .purchaseOrder(po)
                .action("ORDER_CONFIRMED_BY_VENDOR")
                .performedBy(confirmedBy != null ? confirmedBy : po.getSupplier().getEmail())
                .details(String.format("Vendor acknowledged and confirmed order fulfillment. Delivery commitment date: %s",
                        po.getExpectedDeliveryDate()))
                .timestamp(now)
                .build();
        po.addAuditLog(audit);

        PurchaseOrder saved = orderRepository.save(po);
        return PurchaseOrderResponse.fromEntity(saved);
    }

    @Override
    public GoodsReceiptResponse recordGoodsReceipt(Long id, GoodsReceiptRequest request) {
        log.info("Recording Goods Receipt for Purchase Order ID: {}", id);
        PurchaseOrder po = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseOrder", "id", id));

        if (po.getStatus() != OrderStatus.ISSUED &&
            po.getStatus() != OrderStatus.CONFIRMED &&
            po.getStatus() != OrderStatus.PARTIALLY_DELIVERED) {
            throw new InvalidStatusTransitionException(
                    String.format("Cannot record goods receipt for Purchase Order %s in status '%s'. Must be active (ISSUED, CONFIRMED, or PARTIALLY_DELIVERED).",
                            po.getOrderNumber(), po.getStatus())
            );
        }

        LocalDate receivedDate = request.getReceivedDate() != null ? request.getReceivedDate() : LocalDate.now();
        String grnNumber = generateUniqueReceiptNumber();

        GoodsReceipt receipt = GoodsReceipt.builder()
                .purchaseOrder(po)
                .receiptNumber(grnNumber)
                .deliveryNoteNumber(request.getDeliveryNoteNumber())
                .carrierName(request.getCarrierName())
                .trackingWaybill(request.getTrackingWaybill())
                .receivedDate(receivedDate)
                .receivedBy(request.getReceivedBy())
                .inspectionRemarks(request.getInspectionRemarks())
                .items(new ArrayList<>())
                .build();

        // Process line items receipt
        int receiptTotalReceived = 0;
        for (GoodsReceiptItemRequest itemReq : request.getItems()) {
            PurchaseOrderItem orderItem = po.getItems().stream()
                    .filter(i -> i.getId().equals(itemReq.getOrderItemId()))
                    .findFirst()
                    .orElseThrow(() -> new BusinessRuleException(
                            String.format("Line item ID %d does not belong to Purchase Order %s",
                                    itemReq.getOrderItemId(), po.getOrderNumber())
                    ));

            int newReceived = orderItem.getReceivedQuantity() + itemReq.getQuantityReceived();
            if (newReceived > orderItem.getOrderedQuantity()) {
                throw new BusinessRuleException(
                        String.format("Over-receipt violation on '%s': Received quantity (%d) would exceed ordered quantity (%d)",
                                orderItem.getItemDescription(), newReceived, orderItem.getOrderedQuantity())
                );
            }

            orderItem.setReceivedQuantity(newReceived);
            if (itemReq.getQuantityRejected() != null && itemReq.getQuantityRejected() > 0) {
                orderItem.setRejectedQuantity(orderItem.getRejectedQuantity() + itemReq.getQuantityRejected());
            }

            GoodsReceiptItem receiptItem = GoodsReceiptItem.builder()
                    .goodsReceipt(receipt)
                    .orderItem(orderItem)
                    .quantityReceived(itemReq.getQuantityReceived())
                    .quantityRejected(itemReq.getQuantityRejected() != null ? itemReq.getQuantityRejected() : 0)
                    .rejectionReason(itemReq.getRejectionReason())
                    .remarks(itemReq.getRemarks())
                    .build();

            receipt.addItem(receiptItem);
            receiptTotalReceived += itemReq.getQuantityReceived();
        }

        // Recalculate fulfillment metrics
        po.recalculateFulfillmentMetrics();
        po.addGoodsReceipt(receipt);

        // Update overall PO status based on fulfillment
        boolean allFullyReceived = po.getItems().stream().allMatch(PurchaseOrderItem::isFullyReceived);
        if (allFullyReceived) {
            po.setStatus(OrderStatus.DELIVERED);
            po.setActualDeliveryDate(receivedDate);
        } else {
            po.setStatus(OrderStatus.PARTIALLY_DELIVERED);
        }

        OrderAuditLog audit = OrderAuditLog.builder()
                .purchaseOrder(po)
                .action("GOODS_RECEIPT_RECORDED")
                .performedBy(request.getReceivedBy())
                .details(String.format("Recorded GRN %s. Received %d units. Overall fulfillment: %.1f%%. New Status: %s",
                        receipt.getReceiptNumber(), receiptTotalReceived, po.getFulfillmentPercentage(), po.getStatus()))
                .timestamp(LocalDateTime.now())
                .build();
        po.addAuditLog(audit);

        GoodsReceipt savedReceipt = receiptRepository.save(receipt);
        orderRepository.save(po);

        return GoodsReceiptResponse.fromEntity(savedReceipt);
    }

    @Override
    @Transactional(readOnly = true)
    public List<GoodsReceiptResponse> getGoodsReceiptsForOrder(Long id) {
        return receiptRepository.findByPurchaseOrderIdOrderByReceivedDateDesc(id)
                .stream()
                .map(GoodsReceiptResponse::fromEntity)
                .toList();
    }

    @Override
    public PurchaseOrderResponse cancelPurchaseOrder(Long id, String cancelledBy, String reason) {
        log.info("Cancelling Purchase Order ID: {} by: {}", id, cancelledBy);
        PurchaseOrder po = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseOrder", "id", id));

        if (po.getStatus() == OrderStatus.DELIVERED || po.getStatus() == OrderStatus.CLOSED) {
            throw new InvalidStatusTransitionException(
                    String.format("Cannot cancel Purchase Order %s in status '%s'. Fulfillment has already concluded.",
                            po.getOrderNumber(), po.getStatus())
            );
        }

        po.setStatus(OrderStatus.CANCELLED);
        po.setCancellationReason(reason != null ? reason : "Cancelled by procurement administration");

        OrderAuditLog audit = OrderAuditLog.builder()
                .purchaseOrder(po)
                .action("ORDER_CANCELLED")
                .performedBy(cancelledBy != null ? cancelledBy : "SYSTEM")
                .details("Order cancelled. Reason: " + po.getCancellationReason())
                .timestamp(LocalDateTime.now())
                .build();
        po.addAuditLog(audit);

        PurchaseOrder saved = orderRepository.save(po);
        return PurchaseOrderResponse.fromEntity(saved);
    }

    @Override
    public PurchaseOrderResponse closePurchaseOrder(Long id, String closedBy, String remarks) {
        log.info("Closing Purchase Order ID: {}", id);
        PurchaseOrder po = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseOrder", "id", id));

        if (po.getStatus() != OrderStatus.DELIVERED) {
            throw new InvalidStatusTransitionException(
                    String.format("Cannot close Purchase Order %s in status '%s'. Only fully DELIVERED orders can be closed.",
                            po.getOrderNumber(), po.getStatus())
            );
        }

        po.setStatus(OrderStatus.CLOSED);

        OrderAuditLog audit = OrderAuditLog.builder()
                .purchaseOrder(po)
                .action("ORDER_CLOSED")
                .performedBy(closedBy != null ? closedBy : "PROCUREMENT_MANAGER")
                .details(String.format("Order closed after successful 100%% fulfillment. Remarks: %s",
                        remarks != null ? remarks : "Completed successfully"))
                .timestamp(LocalDateTime.now())
                .build();
        po.addAuditLog(audit);

        PurchaseOrder saved = orderRepository.save(po);
        return PurchaseOrderResponse.fromEntity(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderFulfillmentSummaryResponse getFulfillmentSummary(Long id) {
        PurchaseOrder po = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseOrder", "id", id));

        LocalDate today = LocalDate.now();
        boolean isOverdue = false;
        long daysOverdue = 0;

        if (po.getExpectedDeliveryDate() != null &&
            po.getStatus() != OrderStatus.DELIVERED &&
            po.getStatus() != OrderStatus.CLOSED &&
            po.getStatus() != OrderStatus.CANCELLED &&
            today.isAfter(po.getExpectedDeliveryDate())) {
            isOverdue = true;
            daysOverdue = ChronoUnit.DAYS.between(po.getExpectedDeliveryDate(), today);
        }

        int remainingQty = po.getItems().stream().mapToInt(PurchaseOrderItem::getRemainingQuantity).sum();

        String statusMessage = switch (po.getStatus()) {
            case DRAFT -> "Draft order. Ready to be issued to supplier.";
            case ISSUED -> isOverdue
                    ? String.format("ATTENTION: Order delivery is OVERDUE by %d day(s). Expected: %s", daysOverdue, po.getExpectedDeliveryDate())
                    : String.format("Issued to vendor. Expected delivery by %s", po.getExpectedDeliveryDate());
            case CONFIRMED -> isOverdue
                    ? String.format("ATTENTION: Confirmed order is OVERDUE by %d day(s). Expected: %s", daysOverdue, po.getExpectedDeliveryDate())
                    : String.format("Vendor confirmed fulfillment commitment for %s", po.getExpectedDeliveryDate());
            case PARTIALLY_DELIVERED -> String.format("Partially fulfilled (%.1f%%). %d unit(s) remaining.",
                    po.getFulfillmentPercentage(), remainingQty);
            case DELIVERED -> "All items delivered and verified in full. Ready for order closure.";
            case CLOSED -> "Order lifecycle concluded and closed.";
            case CANCELLED -> String.format("Order cancelled. Reason: %s", po.getCancellationReason());
        };

        List<GoodsReceiptResponse> receipts = po.getGoodsReceipts().stream()
                .map(GoodsReceiptResponse::fromEntity)
                .toList();

        return OrderFulfillmentSummaryResponse.builder()
                .purchaseOrderId(po.getId())
                .orderNumber(po.getOrderNumber())
                .title(po.getTitle())
                .supplierCode(po.getSupplier().getSupplierCode())
                .supplierName(po.getSupplier().getLegalName())
                .status(po.getStatus())
                .totalOrderedQuantity(po.getTotalOrderedQuantity())
                .totalReceivedQuantity(po.getTotalReceivedQuantity())
                .totalRemainingQuantity(remainingQty)
                .fulfillmentPercentage(po.getFulfillmentPercentage())
                .totalOrderAmount(po.getTotalAmount())
                .expectedDeliveryDate(po.getExpectedDeliveryDate())
                .actualDeliveryDate(po.getActualDeliveryDate())
                .isOverdue(isOverdue)
                .daysOverdue(daysOverdue)
                .fulfillmentStatusMessage(statusMessage)
                .lineItems(po.getItems().stream().map(PurchaseOrderItemDto::fromEntity).toList())
                .goodsReceiptHistory(receipts)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public ProcurementMetricsResponse getProcurementMetrics() {
        long totalOrders = orderRepository.count();
        long draft = orderRepository.countByStatus(OrderStatus.DRAFT);
        long issued = orderRepository.countByStatus(OrderStatus.ISSUED);
        long confirmed = orderRepository.countByStatus(OrderStatus.CONFIRMED);
        long partial = orderRepository.countByStatus(OrderStatus.PARTIALLY_DELIVERED);
        long delivered = orderRepository.countByStatus(OrderStatus.DELIVERED);
        long closed = orderRepository.countByStatus(OrderStatus.CLOSED);
        long cancelled = orderRepository.countByStatus(OrderStatus.CANCELLED);

        long activeOrders = issued + confirmed + partial;
        List<PurchaseOrder> overdue = orderRepository.findOverdueOrders(LocalDate.now());
        BigDecimal totalSpend = orderRepository.calculateTotalCommittedSpend();
        Double avgFulfillment = orderRepository.calculateAverageFulfillmentPercentage();

        Map<String, Long> statusMap = new HashMap<>();
        statusMap.put("DRAFT", draft);
        statusMap.put("ISSUED", issued);
        statusMap.put("CONFIRMED", confirmed);
        statusMap.put("PARTIALLY_DELIVERED", partial);
        statusMap.put("DELIVERED", delivered);
        statusMap.put("CLOSED", closed);
        statusMap.put("CANCELLED", cancelled);

        return ProcurementMetricsResponse.builder()
                .totalPurchaseOrders(totalOrders)
                .activeOrdersCount(activeOrders)
                .deliveredOrdersCount(delivered)
                .closedOrdersCount(closed)
                .cancelledOrdersCount(cancelled)
                .overdueOrdersCount(overdue.size())
                .totalCommittedSpend(totalSpend != null ? totalSpend : BigDecimal.ZERO)
                .overallFulfillmentPercentage(avgFulfillment != null ? Math.round(avgFulfillment * 100.0) / 100.0 : 0.0)
                .ordersByStatus(statusMap)
                .build();
    }

    private String generateUniqueOrderNumber() {
        int year = Year.now().getValue();
        String candidate;
        do {
            int randomNum = 10000 + secureRandom.nextInt(90000);
            candidate = String.format("PO-%d-%d", year, randomNum);
        } while (orderRepository.existsByOrderNumber(candidate));
        return candidate;
    }

    private String generateUniqueReceiptNumber() {
        int year = Year.now().getValue();
        String candidate;
        do {
            int randomNum = 10000 + secureRandom.nextInt(90000);
            candidate = String.format("GRN-%d-%d", year, randomNum);
        } while (receiptRepository.existsByReceiptNumber(candidate));
        return candidate;
    }
}
