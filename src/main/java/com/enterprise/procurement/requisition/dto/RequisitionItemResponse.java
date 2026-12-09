package com.enterprise.procurement.requisition.dto;

import com.enterprise.procurement.requisition.PurchaseRequisitionItem;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RequisitionItemResponse {

    private Long id;
    private String itemDescription;
    private Integer quantity;
    private BigDecimal unitPrice;
    private BigDecimal totalPrice;
    private String unitOfMeasure;
    private String specifications;
    private Long productId;
    private Long supplierProductId;
    private LocalDate requiredByDate;

    public static RequisitionItemResponse fromEntity(PurchaseRequisitionItem item) {
        if (item == null) return null;
        return RequisitionItemResponse.builder()
                .id(item.getId())
                .itemDescription(item.getItemDescription())
                .quantity(item.getQuantity())
                .unitPrice(item.getUnitPrice())
                .totalPrice(item.getTotalPrice())
                .unitOfMeasure(item.getUnitOfMeasure())
                .specifications(item.getSpecifications())
                .productId(item.getProductId())
                .supplierProductId(item.getSupplierProductId())
                .requiredByDate(item.getRequiredByDate())
                .build();
    }
}
