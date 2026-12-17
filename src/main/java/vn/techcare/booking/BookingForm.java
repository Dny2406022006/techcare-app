package vn.techcare.booking;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public class BookingForm {
    @NotBlank(message = "Hãy nhập tên thiết bị.")
    @Size(max = 100, message = "Tên thiết bị tối đa 100 ký tự.")
    private String deviceName;

    @Size(max = 120, message = "Model tối đa 120 ký tự.")
    private String model;

    @Size(max = 120, message = "Số serial tối đa 120 ký tự.")
    private String serialNumber;

    @NotEmpty(message = "Hãy chọn ít nhất một dịch vụ.")
    private List<Long> serviceIds;

    @NotNull(message = "Hãy chọn thời gian mong muốn.")
    private LocalDateTime requestedAt;

    @NotBlank(message = "Hãy mô tả sơ qua tình trạng máy.")
    @Size(max = 4000, message = "Mô tả tối đa 4.000 ký tự.")
    private String faultDescription;

    public String getDeviceName() { return deviceName; }
    public void setDeviceName(String deviceName) { this.deviceName = deviceName; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public String getSerialNumber() { return serialNumber; }
    public void setSerialNumber(String serialNumber) { this.serialNumber = serialNumber; }
    public List<Long> getServiceIds() { return serviceIds; }
    public void setServiceIds(List<Long> serviceIds) { this.serviceIds = serviceIds; }
    public LocalDateTime getRequestedAt() { return requestedAt; }
    public void setRequestedAt(LocalDateTime requestedAt) { this.requestedAt = requestedAt; }
    public String getFaultDescription() { return faultDescription; }
    public void setFaultDescription(String faultDescription) { this.faultDescription = faultDescription; }
}
