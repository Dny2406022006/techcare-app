package vn.techcare.booking;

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

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

@Entity
@Table(name = "bookings")
public class Booking {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(name = "device_id", nullable = false)
    private Long deviceId;

    @Column(name = "service_id", nullable = false)
    private Long serviceId;

    @Column(name = "requested_at", nullable = false)
    private LocalDateTime requestedAt;

    @Column(name = "fault_description", nullable = false, columnDefinition = "text")
    private String faultDescription;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BookingStatus status = BookingStatus.PENDING;

    @Column(name = "decision_note", length = 1000)
    private String decisionNote;

    @Column(name = "decided_by")
    private Long decidedBy;

    @Column(name = "decided_at")
    private LocalDateTime decidedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected Booking() {}

    public Booking(Long customerId, Long deviceId, Long serviceId, LocalDateTime requestedAt, String faultDescription) {
        this.customerId = customerId;
        this.deviceId = deviceId;
        this.serviceId = serviceId;
        this.requestedAt = requestedAt;
        this.faultDescription = faultDescription;
    }

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() { updatedAt = LocalDateTime.now(ZoneOffset.UTC); }

    public Long getId() { return id; }
    public Long getCustomerId() { return customerId; }
    public Long getDeviceId() { return deviceId; }
    public Long getServiceId() { return serviceId; }
    public LocalDateTime getRequestedAt() { return requestedAt; }
    public LocalDateTime getRequestedAtLocal() {
        return requestedAt.atZone(ZoneOffset.UTC)
                .withZoneSameInstant(ZoneId.of("Asia/Ho_Chi_Minh"))
                .toLocalDateTime();
    }
    public String getFaultDescription() { return faultDescription; }
    public BookingStatus getStatus() { return status; }
    public String getDecisionNote() { return decisionNote; }

    public void decide(BookingStatus status, String note, Long actorId, LocalDateTime at) {
        this.status = status;
        this.decisionNote = note;
        this.decidedBy = actorId;
        this.decidedAt = at;
    }
}
