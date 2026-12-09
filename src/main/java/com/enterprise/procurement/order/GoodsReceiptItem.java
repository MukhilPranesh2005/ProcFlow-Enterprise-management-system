package com.enterprise.procurement.order;

import jakarta.persistence.*;
import lombok.*;

/**
 * Line item in a Goods Receipt Note (GRN) capturing delivered and inspected quantities.
 */
@Entity
@Table(name = "goods_receipt_items")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GoodsReceiptItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "goods_receipt_id", nullable = false)
    private GoodsReceipt goodsReceipt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_item_id", nullable = false)
    private PurchaseOrderItem orderItem;

    @Column(name = "quantity_received", nullable = false)
    private Integer quantityReceived;

    @Column(name = "quantity_rejected", nullable = false)
    @Builder.Default
    private Integer quantityRejected = 0;

    @Column(name = "rejection_reason", length = 300)
    private String rejectionReason;

    @Column(name = "remarks", length = 300)
    private String remarks;
}
