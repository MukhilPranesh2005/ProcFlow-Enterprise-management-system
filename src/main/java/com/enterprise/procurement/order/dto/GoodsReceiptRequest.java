package com.enterprise.procurement.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GoodsReceiptRequest {

    private String deliveryNoteNumber;

    private String carrierName;

    private String trackingWaybill;

    private LocalDate receivedDate;

    @NotBlank(message = "Receiver name / ID is required")
    private String receivedBy;

    private String inspectionRemarks;

    @NotEmpty(message = "At least one received line item is required")
    @Valid
    private List<GoodsReceiptItemRequest> items;
}
