package vn.techcare.repair;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "repair_orders")
public class RepairOrder {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "booking_id", nullable = false, unique = true)
    private Long bookingId;

    @Column(name = "technician_id")
    private Long technicianId;

    @Column(columnDefinition = "text")
    private String diagnosis;

    @Column(name = "repair_note", columnDefinition = "text")
    private String repairNote;

    @Column(name = "estimated_cost", precision = 12, scale = 0)
    private BigDecimal estimatedCost;

    @Column(name = "final_cost", precision = 12, scale = 0)
    private BigDecimal finalCost;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RepairStatus status = RepairStatus.CONFIRMED;

    @Enumerated(EnumType.STRING)
    @Column(name = "quote_status", length = 20)
    private QuoteStatus quoteStatus;

    @Column(name = "quote_decided_at")
    private LocalDateTime quoteDecidedAt;

    @Column(name = "quote_decided_by")
    private Long quoteDecidedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected RepairOrder() {}

    public RepairOrder(Long bookingId) { this.bookingId = bookingId; }

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() { updatedAt = LocalDateTime.now(ZoneOffset.UTC); }

    public Long getId() { return id; }
    public Long getBookingId() { return bookingId; }
    public Long getTechnicianId() { return technicianId; }
    public String getDiagnosis() { return diagnosis; }
    public String getRepairNote() { return repairNote; }
    public BigDecimal getEstimatedCost() { return estimatedCost; }
    public BigDecimal getFinalCost() { return finalCost; }
    public RepairStatus getStatus() { return status; }
    public QuoteStatus getQuoteStatus() { return quoteStatus; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    public void updateDiagnosis(String diagnosis, String repairNote, BigDecimal estimatedCost) {
        this.diagnosis = diagnosis;
        this.repairNote = repairNote;
        this.estimatedCost = estimatedCost;
        this.quoteStatus = QuoteStatus.PENDING;
        this.quoteDecidedAt = null;
        this.quoteDecidedBy = null;
    }

    public void decideQuote(QuoteStatus decision, Long actorId, LocalDateTime at) {
        this.quoteStatus = decision;
        this.quoteDecidedBy = actorId;
        this.quoteDecidedAt = at;
    }

    public void setTechnicianId(Long technicianId) { this.technicianId = technicianId; }
    public void setFinalCost(BigDecimal finalCost) { this.finalCost = finalCost; }
    public void transitionTo(RepairStatus status) { this.status = status; }

    public void updateByAdmin(Long technicianId, String diagnosis, String repairNote, BigDecimal estimatedCost,
                              BigDecimal finalCost, RepairStatus status, QuoteStatus quoteStatus,
                              Long actorId, LocalDateTime nowUtc) {
        this.technicianId = technicianId;
        this.diagnosis = diagnosis;
        this.repairNote = repairNote;
        this.estimatedCost = estimatedCost;
        this.finalCost = finalCost;
        this.status = status;
        this.quoteStatus = quoteStatus;
        if (quoteStatus == null || quoteStatus == QuoteStatus.PENDING) {
            this.quoteDecidedAt = null;
            this.quoteDecidedBy = null;
        } else {
            if (this.quoteDecidedAt == null) this.quoteDecidedAt = nowUtc;
            if (this.quoteDecidedBy == null) this.quoteDecidedBy = actorId;
        }
    }
}
