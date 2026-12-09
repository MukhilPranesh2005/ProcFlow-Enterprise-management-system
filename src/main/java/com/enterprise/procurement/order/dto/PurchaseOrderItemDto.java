package com.enterprise.procurement.order.dto;

import com.enterprise.procurement.order.PurchaseOrderItem;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PurchaseOrderItemDto {

    private Long id;
    private Long requisitionItemId;

    @NotBlank(message = "Item description is required")
    private String itemDescription;

    @NotNull(message = "Ordered quantity is required")
    @Positive(message = "Ordered quantity must be greater than zero")
    private Integer orderedQuantity;

    private Integer receivedQuantity;
    private Integer rejectedQuantity;
    private Integer remainingQuantity;
    private Boolean fullyReceived;

    @NotNull(message = "Unit price is required")
    @Positive(message = "Unit price must be greater than zero")
    private BigDecimal unitPrice;

    private BigDecimal totalPrice;
    private String unitOfMeasure;
    private String specifications;

    public static PurchaseOrderItemDto fromEntity(PurchaseOrderItem item) {
        if (item == null) return null;
        return PurchaseOrderItemDto.builder()
                .id(item.getId())
                .requisitionItemId(item.getRequisitionItemId())
                .itemDescription(item.getItemDescription())
                .orderedQuantity(item.getOrderedQuantity())
                .receivedQuantity(item.getReceivedQuantity())
                .rejectedQuantity(item.getRejectedQuantity())
                .remainingQuantity(item.getRemainingQuantity())
                .fullyReceived(item.isFullyReceived())
                .unitPrice(item.getUnitPrice())
                .totalPrice(item.getTotalPrice())
                .unitOfMeasure(item.getUnitOfMeasure())
                .specifications(item.getSpecifications())
                .build();
    }
}
