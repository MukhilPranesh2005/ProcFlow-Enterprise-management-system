package com.enterprise.procurement.performance;

import com.enterprise.procurement.supplier.Supplier;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Entity tracking periodic performance evaluations for a supplier.
 */
@Entity
@Table(
        name = "supplier_performance_records",
        indexes = {
                @Index(name = "idx_perf_supplier", columnList = "supplier_id"),
                @Index(name = "idx_perf_date", columnList = "evaluation_date")
        }
)
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SupplierPerformanceRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id", nullable = false)
    private Supplier supplier;

    @Column(name = "evaluation_date", nullable = false)
    private LocalDate evaluationDate;

    @Column(name = "quality_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal qualityScore; // 0.00 to 100.00

    @Column(name = "delivery_punctuality_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal deliveryPunctualityScore; // 0.00 to 100.00

    @Column(name = "responsiveness_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal responsivenessScore; // 0.00 to 100.00

    @Column(name = "overall_rating", nullable = false, precision = 5, scale = 2)
    private BigDecimal overallRating; // 0.00 to 100.00 (Weighted: 40% quality + 35% delivery + 25% responsiveness)

    @Column(name = "remarks", length = 500)
    private String remarks;

    @Column(name = "evaluated_by", nullable = false, length = 100)
    private String evaluatedBy;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
