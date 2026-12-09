package com.enterprise.procurement.order.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GoodsReceiptItemRequest {

    @NotNull(message = "Order item ID is required")
    private Long orderItemId;

    @NotNull(message = "Quantity received is required")
    @Positive(message = "Quantity received must be positive")
    private Integer quantityReceived;

    @Builder.Default
    private Integer quantityRejected = 0;

    private String rejectionReason;

    private String remarks;
}
