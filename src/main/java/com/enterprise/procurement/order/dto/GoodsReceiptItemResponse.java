package com.enterprise.procurement.order.dto;

import com.enterprise.procurement.order.GoodsReceiptItem;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GoodsReceiptItemResponse {

    private Long id;
    private Long orderItemId;
    private String itemDescription;
    private Integer quantityReceived;
    private Integer quantityRejected;
    private String rejectionReason;
    private String remarks;

    public static GoodsReceiptItemResponse fromEntity(GoodsReceiptItem item) {
        if (item == null) return null;
        return GoodsReceiptItemResponse.builder()
                .id(item.getId())
                .orderItemId(item.getOrderItem() != null ? item.getOrderItem().getId() : null)
                .itemDescription(item.getOrderItem() != null ? item.getOrderItem().getItemDescription() : null)
                .quantityReceived(item.getQuantityReceived())
                .quantityRejected(item.getQuantityRejected())
                .rejectionReason(item.getRejectionReason())
                .remarks(item.getRemarks())
                .build();
    }
}
