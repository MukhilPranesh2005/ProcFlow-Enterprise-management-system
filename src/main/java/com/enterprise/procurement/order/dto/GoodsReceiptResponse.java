package com.enterprise.procurement.order.dto;

import com.enterprise.procurement.order.GoodsReceipt;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GoodsReceiptResponse {

    private Long id;
    private Long purchaseOrderId;
    private String orderNumber;
    private String receiptNumber;
    private String deliveryNoteNumber;
    private String carrierName;
    private String trackingWaybill;
    private LocalDate receivedDate;
    private String receivedBy;
    private String inspectionRemarks;
    private List<GoodsReceiptItemResponse> items;
    private LocalDateTime createdAt;

    public static GoodsReceiptResponse fromEntity(GoodsReceipt entity) {
        if (entity == null) return null;
        return GoodsReceiptResponse.builder()
                .id(entity.getId())
                .purchaseOrderId(entity.getPurchaseOrder() != null ? entity.getPurchaseOrder().getId() : null)
                .orderNumber(entity.getPurchaseOrder() != null ? entity.getPurchaseOrder().getOrderNumber() : null)
                .receiptNumber(entity.getReceiptNumber())
                .deliveryNoteNumber(entity.getDeliveryNoteNumber())
                .carrierName(entity.getCarrierName())
                .trackingWaybill(entity.getTrackingWaybill())
                .receivedDate(entity.getReceivedDate())
                .receivedBy(entity.getReceivedBy())
                .inspectionRemarks(entity.getInspectionRemarks())
                .items(entity.getItems() != null
                        ? entity.getItems().stream().map(GoodsReceiptItemResponse::fromEntity).toList()
                        : Collections.emptyList())
                .createdAt(entity.getCreatedAt())
                .build();
    }
}
