package vn.techcare.device;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "devices")
public class Device {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(name = "device_name", nullable = false, length = 100)
    private String deviceName;

    @Column(length = 120)
    private String model;

    @Column(name = "serial_number", length = 120)
    private String serialNumber;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected Device() {}

    public Device(Long customerId, String deviceName, String model, String serialNumber) {
        this.customerId = customerId;
        this.deviceName = deviceName;
        this.model = model;
        this.serialNumber = serialNumber;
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
    public String getDeviceName() { return deviceName; }
    public String getModel() { return model; }
    public String getSerialNumber() { return serialNumber; }

    public void update(String deviceName, String model, String serialNumber) {
        this.deviceName = deviceName;
        this.model = model;
        this.serialNumber = serialNumber;
    }
}
