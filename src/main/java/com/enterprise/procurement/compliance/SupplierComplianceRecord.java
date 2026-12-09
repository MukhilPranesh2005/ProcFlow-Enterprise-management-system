package com.enterprise.procurement.compliance;

import com.enterprise.procurement.supplier.Supplier;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Domain entity tracking compliance certifications and regulatory documents.
 */
@Entity
@Table(
        name = "supplier_compliance_records",
        indexes = {
                @Index(name = "idx_comp_supplier", columnList = "supplier_id"),
                @Index(name = "idx_comp_status", columnList = "status"),
                @Index(name = "idx_comp_valid_until", columnList = "valid_until")
        }
)
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SupplierComplianceRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id", nullable = false)
    private Supplier supplier;

    @Enumerated(EnumType.STRING)
    @Column(name = "compliance_type", nullable = false, length = 50)
    private ComplianceType complianceType;

    @Column(name = "certificate_number", nullable = false, length = 100)
    private String certificateNumber;

    @Column(name = "issuing_authority", length = 150)
    private String issuingAuthority;

    @Column(name = "valid_from")
    private LocalDate validFrom;

    @Column(name = "valid_until", nullable = false)
    private LocalDate validUntil;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    @Builder.Default
    private ComplianceStatus status = ComplianceStatus.VALID;

    @Column(name = "is_verified", nullable = false)
    @Builder.Default
    private boolean verified = false;

    @Column(name = "verified_by", length = 100)
    private String verifiedBy;

    @Column(name = "document_url", length = 300)
    private String documentUrl;

    @Column(name = "remarks", length = 500)
    private String remarks;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    /**
     * Re-evaluates status based on the current date and expiration thresholds.
     */
    public void refreshStatus() {
        if (this.status == ComplianceStatus.REVOKED) {
            return;
        }
        LocalDate today = LocalDate.now();
        if (validUntil.isBefore(today)) {
            this.status = ComplianceStatus.EXPIRED;
        } else if (validUntil.isBefore(today.plusDays(30))) {
            this.status = ComplianceStatus.EXPIRING_SOON;
        } else {
            this.status = ComplianceStatus.VALID;
        }
    }
}
