package com.enterprise.procurement.order.dto;

import com.enterprise.procurement.order.OrderStatus;
import com.enterprise.procurement.order.PurchaseOrder;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PurchaseOrderResponse {

    private Long id;
    private String orderNumber;
    private String title;
    private OrderStatus status;

    // Associated Requisition
    private Long requisitionId;
    private String requisitionNumber;

    // Supplier Info
    private Long supplierId;
    private String supplierCode;
    private String supplierName;
    private String supplierEmail;
    private String supplierPhone;

    // Department Info
    private Long departmentId;
    private String departmentCode;
    private String departmentName;

    // Dates
    private LocalDateTime issueDate;
    private LocalDateTime confirmationDate;
    private LocalDate expectedDeliveryDate;
    private LocalDate actualDeliveryDate;

    // Financials
    private String currency;
    private BigDecimal subtotalAmount;
    private BigDecimal taxRate;
    private BigDecimal taxAmount;
    private BigDecimal shippingCost;
    private BigDecimal discountAmount;
    private BigDecimal totalAmount;

    // Delivery & Terms
    private String deliveryAddress;
    private String billingAddress;
    private String paymentTerms;
    private String notes;
    private String cancellationReason;

    // Fulfillment Metrics
    private Integer totalOrderedQuantity;
    private Integer totalReceivedQuantity;
    private Double fulfillmentPercentage;

    private List<PurchaseOrderItemDto> items;
    private int goodsReceiptCount;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static PurchaseOrderResponse fromEntity(PurchaseOrder entity) {
        if (entity == null) return null;

        return PurchaseOrderResponse.builder()
                .id(entity.getId())
                .orderNumber(entity.getOrderNumber())
                .title(entity.getTitle())
                .status(entity.getStatus())
                .requisitionId(entity.getRequisition() != null ? entity.getRequisition().getId() : null)
                .requisitionNumber(entity.getRequisition() != null ? entity.getRequisition().getRequisitionNumber() : null)
                .supplierId(entity.getSupplier() != null ? entity.getSupplier().getId() : null)
                .supplierCode(entity.getSupplier() != null ? entity.getSupplier().getSupplierCode() : null)
                .supplierName(entity.getSupplier() != null ? entity.getSupplier().getLegalName() : null)
                .supplierEmail(entity.getSupplier() != null ? entity.getSupplier().getEmail() : null)
                .supplierPhone(entity.getSupplier() != null ? entity.getSupplier().getPhone() : null)
                .departmentId(entity.getDepartment() != null ? entity.getDepartment().getId() : null)
                .departmentCode(entity.getDepartment() != null ? entity.getDepartment().getDeptCode() : null)
                .departmentName(entity.getDepartment() != null ? entity.getDepartment().getName() : null)
                .issueDate(entity.getIssueDate())
                .confirmationDate(entity.getConfirmationDate())
                .expectedDeliveryDate(entity.getExpectedDeliveryDate())
                .actualDeliveryDate(entity.getActualDeliveryDate())
                .currency(entity.getCurrency())
                .subtotalAmount(entity.getSubtotalAmount())
                .taxRate(entity.getTaxRate())
                .taxAmount(entity.getTaxAmount())
                .shippingCost(entity.getShippingCost())
                .discountAmount(entity.getDiscountAmount())
                .totalAmount(entity.getTotalAmount())
                .deliveryAddress(entity.getDeliveryAddress())
                .billingAddress(entity.getBillingAddress())
                .paymentTerms(entity.getPaymentTerms())
                .notes(entity.getNotes())
                .cancellationReason(entity.getCancellationReason())
                .totalOrderedQuantity(entity.getTotalOrderedQuantity())
                .totalReceivedQuantity(entity.getTotalReceivedQuantity())
                .fulfillmentPercentage(entity.getFulfillmentPercentage())
                .goodsReceiptCount(entity.getGoodsReceipts() != null ? entity.getGoodsReceipts().size() : 0)
                .items(entity.getItems() != null
                        ? entity.getItems().stream().map(PurchaseOrderItemDto::fromEntity).toList()
                        : Collections.emptyList())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
