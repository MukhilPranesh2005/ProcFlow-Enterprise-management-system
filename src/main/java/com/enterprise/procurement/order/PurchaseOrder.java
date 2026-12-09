package com.enterprise.procurement.order;

import com.enterprise.procurement.department.Department;
import com.enterprise.procurement.requisition.PurchaseRequisition;
import com.enterprise.procurement.supplier.Supplier;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Enterprise Purchase Order aggregate entity.
 */
@Entity
@Table(
        name = "purchase_orders",
        indexes = {
                @Index(name = "idx_po_number", columnList = "order_number", unique = true),
                @Index(name = "idx_po_status", columnList = "status"),
                @Index(name = "idx_po_supplier", columnList = "supplier_id"),
                @Index(name = "idx_po_dept", columnList = "department_id")
        }
)
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_number", nullable = false, unique = true, length = 50)
    private String orderNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "requisition_id")
    private PurchaseRequisition requisition;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id", nullable = false)
    private Supplier supplier;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @Column(name = "title", nullable = false, length = 150)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    @Builder.Default
    private OrderStatus status = OrderStatus.DRAFT;

    @Column(name = "issue_date")
    private LocalDateTime issueDate;

    @Column(name = "confirmation_date")
    private LocalDateTime confirmationDate;

    @Column(name = "expected_delivery_date")
    private LocalDate expectedDeliveryDate;

    @Column(name = "actual_delivery_date")
    private LocalDate actualDeliveryDate;

    @Column(name = "currency", nullable = false, length = 10)
    @Builder.Default
    private String currency = "INR";

    @Column(name = "subtotal_amount", nullable = false, precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal subtotalAmount = BigDecimal.ZERO;

    @Column(name = "tax_rate", precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal taxRate = new BigDecimal("18.00"); // Standard 18% GST default

    @Column(name = "tax_amount", nullable = false, precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal taxAmount = BigDecimal.ZERO;

    @Column(name = "shipping_cost", nullable = false, precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal shippingCost = BigDecimal.ZERO;

    @Column(name = "discount_amount", nullable = false, precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(name = "total_amount", nullable = false, precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(name = "delivery_address", length = 300)
    private String deliveryAddress;

    @Column(name = "billing_address", length = 300)
    private String billingAddress;

    @Column(name = "payment_terms", length = 100)
    @Builder.Default
    private String paymentTerms = "Net 30 Days";

    @Column(name = "notes", length = 500)
    private String notes;

    @Column(name = "cancellation_reason", length = 500)
    private String cancellationReason;

    // Fulfillment tracking metrics
    @Column(name = "total_ordered_quantity", nullable = false)
    @Builder.Default
    private Integer totalOrderedQuantity = 0;

    @Column(name = "total_received_quantity", nullable = false)
    @Builder.Default
    private Integer totalReceivedQuantity = 0;

    @Column(name = "fulfillment_percentage", nullable = false)
    @Builder.Default
    private Double fulfillmentPercentage = 0.0;

    @OneToMany(mappedBy = "purchaseOrder", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<PurchaseOrderItem> items = new ArrayList<>();

    @OneToMany(mappedBy = "purchaseOrder", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("receivedDate DESC")
    @Builder.Default
    private List<GoodsReceipt> goodsReceipts = new ArrayList<>();

    @OneToMany(mappedBy = "purchaseOrder", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("timestamp ASC")
    @Builder.Default
    private List<OrderAuditLog> auditLogs = new ArrayList<>();

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Version
    @Column(name = "version")
    private Long version;

    public void addItem(PurchaseOrderItem item) {
        items.add(item);
        item.setPurchaseOrder(this);
        recalculateTotals();
    }

    public void addGoodsReceipt(GoodsReceipt receipt) {
        goodsReceipts.add(receipt);
        receipt.setPurchaseOrder(this);
    }

    public void addAuditLog(OrderAuditLog log) {
        auditLogs.add(log);
        log.setPurchaseOrder(this);
    }

    public void recalculateTotals() {
        this.subtotalAmount = items.stream()
                .map(i -> i.getTotalPrice() != null ? i.getTotalPrice() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (taxRate != null && taxRate.compareTo(BigDecimal.ZERO) > 0) {
            this.taxAmount = subtotalAmount.multiply(taxRate)
                    .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        } else {
            this.taxAmount = BigDecimal.ZERO;
        }

        BigDecimal shipping = shippingCost != null ? shippingCost : BigDecimal.ZERO;
        BigDecimal discount = discountAmount != null ? discountAmount : BigDecimal.ZERO;

        this.totalAmount = subtotalAmount.add(taxAmount).add(shipping).subtract(discount);
        recalculateFulfillmentMetrics();
    }

    public void recalculateFulfillmentMetrics() {
        int ordered = items.stream()
                .mapToInt(i -> i.getOrderedQuantity() != null ? i.getOrderedQuantity() : 0)
                .sum();
        int received = items.stream()
                .mapToInt(i -> i.getReceivedQuantity() != null ? i.getReceivedQuantity() : 0)
                .sum();

        this.totalOrderedQuantity = ordered;
        this.totalReceivedQuantity = received;

        if (ordered > 0) {
            double raw = ((double) received / ordered) * 100.0;
            this.fulfillmentPercentage = Math.min(100.0, Math.round(raw * 100.0) / 100.0);
        } else {
            this.fulfillmentPercentage = 0.0;
        }
    }
}
