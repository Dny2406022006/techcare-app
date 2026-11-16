package vn.techcare.booking;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public class BookingForm {
    @NotNull(message = "Hãy chọn thiết bị.")
    private Long deviceId;

    @NotNull(message = "Hãy chọn dịch vụ.")
    private Long serviceId;

    @NotNull(message = "Hãy chọn thời gian mong muốn.")
    @Future(message = "Thời gian hẹn phải ở tương lai.")
    private LocalDateTime requestedAt;

    @NotBlank(message = "Hãy mô tả lỗi thiết bị.")
    @Size(max = 4000, message = "Mô tả tối đa 4.000 ký tự.")
    private String faultDescription;

    public Long getDeviceId() { return deviceId; }
    public void setDeviceId(Long deviceId) { this.deviceId = deviceId; }
    public Long getServiceId() { return serviceId; }
    public void setServiceId(Long serviceId) { this.serviceId = serviceId; }
    public LocalDateTime getRequestedAt() { return requestedAt; }
    public void setRequestedAt(LocalDateTime requestedAt) { this.requestedAt = requestedAt; }
    public String getFaultDescription() { return faultDescription; }
    public void setFaultDescription(String faultDescription) { this.faultDescription = faultDescription; }
}
