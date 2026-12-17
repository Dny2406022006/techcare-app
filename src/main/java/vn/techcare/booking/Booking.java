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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Entity
@Table(name = "bookings")
public class Booking {
    private static final String SERVICES_PREFIX = "[SERVICES:";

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
        this(customerId, deviceId, List.of(serviceId), requestedAt, faultDescription);
    }

    public Booking(Long customerId, Long deviceId, List<Long> serviceIds, LocalDateTime requestedAt, String faultDescription) {
        this.customerId = customerId;
        this.deviceId = deviceId;
        this.requestedAt = requestedAt;
        applyServicesAndFault(serviceIds, faultDescription);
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

    public List<Long> getServiceIds() {
        if (faultDescription != null && faultDescription.startsWith(SERVICES_PREFIX)) {
            int end = faultDescription.indexOf("]\n");
            if (end > SERVICES_PREFIX.length()) {
                Set<Long> ids = new LinkedHashSet<>();
                String raw = faultDescription.substring(SERVICES_PREFIX.length(), end);
                for (String part : raw.split(",")) {
                    String trimmed = part.trim();
                    if (!trimmed.isEmpty()) {
                        try {
                            ids.add(Long.parseLong(trimmed));
                        } catch (NumberFormatException ignored) {
                        }
                    }
                }
                if (serviceId != null) {
                    ids.add(serviceId);
                }
                if (!ids.isEmpty()) {
                    return List.copyOf(ids);
                }
            }
        }
        return serviceId != null ? List.of(serviceId) : List.of();
    }

    public LocalDateTime getRequestedAt() { return requestedAt; }
    public LocalDateTime getRequestedAtLocal() {
        return requestedAt.atZone(ZoneOffset.UTC)
                .withZoneSameInstant(ZoneId.of("Asia/Ho_Chi_Minh"))
                .toLocalDateTime();
    }

    public String getFaultDescription() {
        if (faultDescription != null && faultDescription.startsWith(SERVICES_PREFIX)) {
            int end = faultDescription.indexOf("]\n");
            if (end > 0) {
                return faultDescription.substring(end + 2);
            }
        }
        return faultDescription;
    }

    public BookingStatus getStatus() { return status; }
    public String getDecisionNote() { return decisionNote; }

    public void decide(BookingStatus status, String note, Long actorId, LocalDateTime at) {
        this.status = status;
        this.decisionNote = note;
        this.decidedBy = actorId;
        this.decidedAt = at;
    }

    public void updatePending(Long deviceId, List<Long> serviceIds, LocalDateTime requestedAt, String faultDescription) {
        this.deviceId = deviceId;
        this.requestedAt = requestedAt;
        applyServicesAndFault(serviceIds, faultDescription);
    }

    public void updateByAdmin(Long deviceId, List<Long> serviceIds, LocalDateTime requestedAt, String faultDescription,
                              BookingStatus newStatus, String note, Long actorId, LocalDateTime nowUtc) {
        this.deviceId = deviceId;
        this.requestedAt = requestedAt;
        applyServicesAndFault(serviceIds, faultDescription);
        this.status = newStatus;
        this.decisionNote = note;
        if (newStatus == BookingStatus.PENDING) {
            this.decidedBy = null;
            this.decidedAt = null;
        } else {
            if (this.decidedBy == null) this.decidedBy = actorId;
            if (this.decidedAt == null) this.decidedAt = nowUtc;
        }
    }

    private void applyServicesAndFault(List<Long> serviceIds, String cleanFault) {
        List<Long> distinctIds = serviceIds == null ? List.of() : serviceIds.stream().filter(Objects::nonNull).distinct().toList();
        if (distinctIds.isEmpty()) {
            throw new IllegalArgumentException("Hãy chọn ít nhất một dịch vụ.");
        }
        this.serviceId = distinctIds.getFirst();
        String fault = cleanFault == null ? "" : cleanFault;
        // shortcut: extra serviceIds encoded in fault_description header because DB user lacks CREATE/ALTER for a join table
        if (distinctIds.size() > 1 || fault.startsWith(SERVICES_PREFIX)) {
            String header = distinctIds.stream().map(String::valueOf).collect(Collectors.joining(","));
            this.faultDescription = SERVICES_PREFIX + header + "]\n" + fault;
        } else {
            this.faultDescription = fault;
        }
    }
}
